// ZX Printer:
// Z80 I/O port, selected by A2 being at a low level
// OUT (FB),A - opcode D3 FB
// 		(D2) High level means stop the motor, low means start it.
// 		(D1) High level means put the motor on slow speed - this line is overridden by D2 being high.
// 		(D7) High level applies power to the stylus.
// 
// IN A, (FB) 
// 		(D6) Will be erased as low if the printer is there, high if it isn't, and is used solely to check the printer is connected.
// 		(D0) This line is the signal from the encoder disc.
// 		(D7) This line is high when the stylus hits the paper
// D0 and D7 are both latched so that they remain high until the computer writes something to the printer.
//
// The encoder disc produces 1024 pulses across the printing width of the paper; these are reduced to 256
// by the divide-by-four circuit to ensure that the register of each line of dots within the matrix is maintained
// to within a quarter of the width of a dot.
//
//	256 pulsos -> 1 línea
//	los pulsos se envían (o se ponen en el bus de IO) se reciba o no señal en el puerto FB
//	Ponemos a high 256 veces 
//	
//	https://www.timexsinclair.com/product/zx-printer/
//	Printing speed is 50 characters per second, with 32 characters per line and 9 lines per vertical inch.
//	
//	At full speed, each pen is on the paper for about 32ms, and off it for about 16ms.
//	Since the speed of printing can vary, an encoder disc is used to give 256 pulses across a 92mm print width (allowing 4mm margins). 
//	These pulses are synchronised with the stylus hitting the paper so that the printing is always vertical.
//	
//	https://rc2014.co.uk/modules/other-modules/zx-printer/
	
	


import java.io.*;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;


public class ZXPrinter extends Z80BusComponent {
	
	private boolean motorOn = false;
//  private boolean motorSpeedLow = false;  //No usado
	private boolean stylusPowered = false;
	private boolean encoderDiscSignal = false;
//  private int encoderDiscSignalCount = 0;  //Deprecado
	private long encoderDiscCount = 0;
	private int dotCount = 0;
	private boolean stylusHitsPaper = false;
	//Faltan las variables para simular el movimiento del stylus (su velocidad) y el avance de carro. Esto se hará por tiempo
//  private Thread encoderDiscThread; //Deprecado
	private Thread printingThread;
	private List<boolean[]> scansList = new ArrayList<>();
	private boolean[] currentScan = new boolean[256];
	private String outputDirectory = ""; // Directorio de salida de las impresiones
	private boolean outputModeAuto = true; // Forma de sacar la impresion, auto o manual
	private String lastOutputFileNameDT = ""; // Ultimo nombre de fichero salvado con fecha y hora (DT), si se repite se añade _nn.png
	private int lastOutputFileNameIndex = 0; // Si se repite nombre de fichero salvado con fecha y hora (DT), último índice añadido al nombre


	public ZXPrinter() {
		// Inicialización en posición y espacio fijo
		// Inicialización similar a la ULA: todas las direcciones con A2 = 0
		// Conflicto: la dirección 2 se solapa en ambos PERO SE ASUME, así es este
		// direccionamiento
		super(Constants.IO_COMPONENT, -1, 0);
		// Inicialización en posición y espacio con mapa de regiones
		// Regiones todas las direcciones con A2 = 0
		HashMap<Integer, Integer> direccionesA2_0 = new HashMap<Integer, Integer>();
		for (int i = 0; i < 32; i++) {
			direccionesA2_0.put(Integer.valueOf(i * 8), Integer.valueOf(4));
		}
		setIORegionMap(direccionesA2_0);
	}

	// 		(D6) Will be erased as low if the printer is there, high if it isn't, and is used solely to check the printer is connected.
	// 		(D0) This line is the signal from the encoder disc.
	// 		(D7) This line is high when the stylus hits the paper
	// D0 and D7 are both latched so that they remain high until the computer writes something to the printer.
	// NO PAPEL 8 pulsos, PAPEL 8 pulsos IMPRESION 256 pulsos NO PAPEL 8 pulsos PAPEL 8 pulsos 
	public byte ioRead(int address) {
		byte result = (byte) 0x00; // (D6) Will be erased as low if the printer is there
		if (motorOn) {
			// (D0) This line is the signal from the encoder disc.
			// Señal del encoder: cada 350 tStates tStates
			long pulseCount = ZXClock.getTimerDeltaTstates("ZXPRINTER") / 350;
			if (pulseCount > encoderDiscCount) {
				encoderDiscCount = pulseCount;
				// Emite señal
				if (pulseCount > 16 && pulseCount < 16 + 256) { 
					// Solo emitimos pulso si estamos sobre el papel
					encoderDiscSignal = true;
				}
				// Señal de papel ( es inestable durante la impresión, pero no se tiene en
				// cuenta)
				// (D7) This line is high when the stylus hits the paper
				if (pulseCount > 8 && pulseCount < 24 + 256) {
					stylusHitsPaper = true;
				}
			}
			// D0 and D7 are both latched so that they remain high until the computer writes
			// something to the printer.
			if (encoderDiscSignal) { 
				// Solo emitimos pulso si estamos sobre el papel
				result = (byte) (result | 0x01);
			}
			if (stylusHitsPaper) {
				result = (byte) (result | 0x80);
			}
			// Para el salto de línea hay que resetear el timer y el contador de pulsos del
			// disco
			if (pulseCount > 16 + 256 + 16) {
				ZXClock.resetTimer("ZXPRINTER");
				encoderDiscCount = 0;
			}
		} else {
			result = (byte) 0x00; // respuesta a motor parado, debería ser cero
		}
		return (result);
	}

	// 		(D2) High level means stop the motor, low means start it.
	// 		(D1) High level means put the motor on slow speed - this line is overridden by D2 being high.
	// 		(D7) High level applies power to the stylus.
	// De momento no consideramos la velocidad de impresión
	public void ioWrite(int address, byte value) {
		// (D2) High level means stop the motor, low means start it.
		// (D1) High level means put the motor on slow speed - this line is overridden
		// by D2 being high.
		if ((value & 0x04) != 0 && motorOn) {
			// stop motor
			motorOn = false;
			ZXClock.deleteTimer("ZXPRINTER");
			if (outputModeAuto)
				paperCut();
		}
		if ((value & 0x04) == 0 && !motorOn) {
			// start motor
			motorOn = true;
			ZXClock.createTimer("ZXPRINTER");
		}

		// (D7) High level applies power to the stylus.
		if ((value & 0x80) != 0) {
			stylusPowered = true;
			if (encoderDiscSignal) {
				currentScan[dotCount] = true;
				dotCount++;
			}
		} else {
			stylusPowered = false;
			if (encoderDiscSignal) {
				currentScan[dotCount] = false;
				dotCount++;
			}
		}
		if (dotCount >= 256) {
			dotCount = 0;
			scansList.add(currentScan);
			currentScan = new boolean[256];
		}

		// D0 (encoder disc) and D7 (stylus hits the paper) are both latched so that
		// they remain high until the computer writes something to the printer.
		encoderDiscSignal = false;
		stylusHitsPaper = false;
	}


	private void paperCut(){
		//Habria que codificar que el hilo no esté arrancado pero de momento no
		printingThread = new Thread(this::printBufferPng);
		printingThread.start();
	}

	
	// Impresión del buffer y a un fichero de tipo PNG en el directorio que se indique y con formato de nombre  "ZXPrinter_<fecha>T<hora>.png"
	private void printBufferPng() {
		// Método para generar una imagen a partir de un mapa de puntos
		int height = scansList.size();
		BufferedImage image = new BufferedImage(256, height, BufferedImage.TYPE_INT_RGB);
		Graphics2D g2d = image.createGraphics();
		g2d.setColor(Color.WHITE);
		g2d.fillRect(0, 0, 256, height);
		g2d.setColor(Color.BLACK);
		for (int y = 0; y < height; y++) {
			boolean scan[] = scansList.get(y);
			for (int x = 0; x < 256; x++) {
				if (scan[x]) {
					g2d.fillRect(x, y, 1, 1);
				}
			}
		}
		scansList.clear();
		currentScan = new boolean[256];
		g2d.dispose();

		// lo sacamos a un fichero de nombre "ZXPrinter_<fecha-hora>.png"
		String outputFileName;
		if (outputDirectory != "")
			outputFileName = outputDirectory + "\\" + "ZXPrinter_"
					+ LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH-mm-ss")) + ".png";
		else
			outputFileName = "ZXPrinter_"
					+ LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH-mm-ss")) + ".png";
		// Control para nomachacar el último fichero 'imprimido'
		if (outputFileName.equals(lastOutputFileNameDT)) {
			lastOutputFileNameIndex++;
			outputFileName = outputFileName.replace(".png", "_" + String.format("%02d",lastOutputFileNameIndex) + ".png");
		}
		else {
			lastOutputFileNameDT = outputFileName;
			lastOutputFileNameIndex = 0;
		}
		File file = new File(outputFileName);
		try {
			ImageIO.write(image, "png", file);
		} catch (IOException e) {
			System.err.println("Error al guardar la impresion: " + e.getMessage());
		}
	}

	// Método público para acceder a las opciones de configuración de la impresora:
	// - directorio de salida de la impresión
	// - modo de impresion auto o manual
	// - cortar papel y resetear el buffer de impresión en modo manual
	public void setConfiguration(String element, String data){
		switch (element){
			case "zx_printer_output_directory":
				outputDirectory = data;
				break;
			case "zx_printer_output_mode":
				if (data.equals( "auto"))
					outputModeAuto = true;
				else
					outputModeAuto = false;
				break;
			// De momento ponemos aquí la impresion manual
			case "zx_printer_manual_save":
				if (!outputModeAuto) paperCut();
				break;
		}
	}


	// Método público que devuelve el arrayList que contiene los puntos de impresión
	// Permite hacer una previsualización de la impresión en modo manual
	public List<boolean[]> getPrinterOutput() {
		return scansList;
	}

};