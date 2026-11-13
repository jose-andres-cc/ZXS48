import java.util.HashMap;

// Clase ULA
// ULA sumario de funciones:
// - keyboard
// - video
// - IRQ (sincronismo del video, contador)
// - sound (buzzer)
// - ear/mic (casete): no implementado
//
// ULA funcion extra versión actual: 16KB LOW RAM
//
// Restricciones ULA:
// - tamaño ventana: 320 x 480 (es más pequeño que el area de TV PAL)
//

public class ULA extends Z80BusComponent {

	// Video
	protected int[] screenBitmapData = null;
	protected int[] screenColorData = new int[32 * 24]; // Tabla de atributos de color para evitar acceso a la memoria
	protected int screenArrayElementsPerRow = 0;
	private int frameTStates = 0; 		// Contador de TStates en el frame en curso, entre 1 y 70.000
	private int scanLineTStates = 0; 	// Contador de TStates en el scanline en curso
	private int scanLine = -1; // 0; 	// Contador de líneas de scan, -1 en estado Power On
	protected boolean screenDataDirty;
	protected boolean blinkState; // Control del estado actual del parpadeo
	private int blinkingFrameCount = 0; // Contador de frames para el parpadeo
	private int borderRGBColor = 0x00000000;
	private int[] scanLineCurrentBorderColor = new int[240]; // detección de líneas de borde que no necesitan redibujado
	/* 
	private boolean frameBorderStart = false;		// Indicador comienzo del borde
	private boolean borderHSyncDraw = true; 		// Saltar primer HSync
	private boolean borderBackSyncDraw = false;
	private boolean borderStartDraw = false;
	private boolean borderRightStartDraw = false;
	private boolean videoStart = false;
	private boolean frameBorderStartDraw = false;
	*/
	private int newColor = -1;						// Color a utilizar para pintar un trozo de borde, asignado cuando cambia el color o la línea
	//private int newColorStartPos = -1;				// Primera posición a pintar con el nuevo color
	private int screenPointerForBorder = -1;		//Puntero de pantalla para ir dibujando el borde
	private boolean debugBorder = false;
	// Nuevo video
	boolean vSyncStart = false;
	boolean topBorderStart = false;
	boolean middleBorderStart = false;
	boolean bottomBorderStart = false;
	boolean backPorchStart = false;
	boolean borderColorIsSolid = false;
	boolean currentBorderColorIsSolid = true;


	// IRQ
	private boolean irqRising = true; // Variable interruptor del IRQ

	// Audio
	private short[] frameAudio = new short[SAMPLES_PER_FRAME];
	private boolean onWaveSampling = false;
	private int signalTStates = 0;
	private int previousSampleIndex = 0; // en la version 1 esto es -1
	private int previousSample = 0;
	private int sample = 0;
	private int lastSample = 0;

	// Teclado
	private byte ULAIOData;
	private byte[] keyMatrix = new byte[8];
	private boolean debugKeyboard = false;

	// Tabla de colores del Spectrum en codificación ARGB para PixelWriter ->
	// PixelFormat.getIntArgbInstance()
	protected static int colorTable[] = {
			0xFF000000,
			0xFF0000CD,
			0xFFCD0000,
			0xFFCD00CD,
			0xFF00CD00,
			0xFF00CDCD,
			0xFFCDCD00,
			0xFFCDCDCD,
			0xFF000000,
			0xFF0000FF,
			0xFFFF0000,
			0xFFFF00FF,
			0xFF00FF00,
			0xFF00FFFF,
			0xFFFFFF00,
			0xFFFFFFFF
	};

	// Constantes de video
	// Temporización de la pantalla
	// 224 tStates per scanline x 312 scanlines x 50 frames per second
	// equals aproximately 3.494400 MHz
	private static final int TSTATES_PER_SCANLINE = (224);
	private static final int TVSCANLINES = (312);

	// Constantes de audio
	private static final int AUDIO_SAMPLE_RATE = (48000);
	private static final int SAMPLES_PER_FRAME = (AUDIO_SAMPLE_RATE / 50);
	private static final float TSTATES_PER_SAMPLE = 72.91666667f; // 73; // redondeado, 3500000/48000


	public ULA() {
		// Bus Component con memoria e IO
		// Inicialización en posición y espacio fijo
		// Memoria -> (16384, 16*1024);
		// IO  -> marcamos como que va a tener un mapa de regiones (-1, 0);
		super(16384, 16 * 1024, -1, 0);
		// IO -> Inicialización en posición y espacio con mapa de regiones
		// Regiones todas las direcciones pares
		HashMap<Integer, Integer> direccionesPares = new HashMap<Integer, Integer>();
		for (int i = 2; i < 256; i = i + 2) {
			direccionesPares.put(Integer.valueOf(i), Integer.valueOf(1));
		}
		setIORegionMap(direccionesPares);

		screenDataDirty = false;
		blinkState = false;
		// Inicialización matriz del teclado
		for (int i = 0; i < keyMatrix.length; i++) {
			keyMatrix[i] = 0;
		}
		// Inicialización detección de líneas de borde que no necesitan redibujado
		for (int i = 0; i < scanLineCurrentBorderColor.length; i++) {
			scanLineCurrentBorderColor[i] = 0;
		}

		// Inicialización del array de audio
		for (int i = 0; i < frameAudio.length; i++) {
			frameAudio[i] = 0;
		}
	}


	// =============================================
	// Escritura en memoria de la ULA
	// Además de almacenar el dato, si procede, actualiza la parte de video con el dato escrito
	// 
	// Spectrum memory map
	// 4000 - 7FFF 16K RAM baja
	// ---- Desglose
	// 4000 - 57FF Memoria de pantalla (bitmap)
	// 5800 - 5AFF Memoria de pantalla (color)
	// 5B00 - 7FFF Resto de RAM baja (lectura y escritura sin ninguna operación)
	@Override
	public void memWrite(int address, byte value) {
		super.memWrite(address, value);

		// Implementar el comportamiento específico de ULA para escritura de memoria
		if (screenBitmapData == null) {
			System.err.println("NO BITMAP");
			return;
		}
		
		if (address > 0x5AFF) 
			return; // Fuera del área de video, no hacemos nada, como mucho contencion de memoria cuando se programe

		// Cambiamos la dirección a base 0 para el resto de operaciones
		// 0x0000->0x17FF bitmap, 0x1800->0x1AFF color
		address = (short) (address & 0x3FFF); 
		if (address < 0x1800)
		{
			// La escritura en memoria modifica el buffer de video
			short rowbase = (short) ((address >> 5) & 0x07FF);
			rowbase = (short) ((rowbase & 0xC0) | (((rowbase & 0x38) >> 3) & 0x1F) | ((rowbase & 0x07) << 3));

			// Acceso al elemento concreto del buffer
			// Centrar el video (256x192) dentro del bitmap utilizado (320x240) == offset 32 horz,
			// 24 vert
			int screenPointer = 32 + (320 * 24) + (rowbase * screenArrayElementsPerRow)
					+ ((address & 0x001F) * 8);

			// Datos de color: sustituimos el acceso a memoria por el acceso al array local
			int attr = screenColorData[((rowbase / 8) * 32) + (address & 0x001F)];

			int inkColor;
			int paperColor;
			if (((attr & 0x80) != 0) && blinkState) {
				paperColor = colorTable[((attr & 0x40) >> 3) | (attr & 0x07)];
				inkColor = colorTable[(attr & 0x78) >> 3];
			} else {
				inkColor = colorTable[((attr & 0x40) >> 3) | (attr & 0x07)];
				paperColor = colorTable[(attr & 0x78) >> 3];
			}

			for (int dd = 7; dd >= 0; dd--) {
				screenBitmapData[screenPointer] = ((value & (1 << dd)) != 0) ? inkColor : paperColor;
				screenPointer++;
			}
			screenDataDirty = true;
		} else // Attribute memory
		{
			// Actualizamos el contenido de screenColorData
			screenColorData[address - 0x1800] = (value & 0xFF);
			// Pintamos el caracter entero con el nuevo color
			printChar(address - 0x1800, value & 0xFF);
		}

	}

	// ==============================================================================================
	// Método para dibujar un carácter completo en la pantalla. Se invoca cuando 
	// cambia el atributo de un carácter o para hacer parpadear caracteres.
	protected void printChar(int charPos, int charAttr) {
		int memOffset = ((charPos & 0x300) << 3) | (charPos & 0xFF); // Posicion de memoria base para obtener los pixels
		// Centrar el video (256x192) dentro del bitmap (320x240) == offset 32 horz,
		// 24 vert????
		int screenPointer = 32 + (320 * 24) + (((charPos / 32) * 8) * screenArrayElementsPerRow)
				+ ((charPos & 0x001F) * 8);

		int inkColor;
		int paperColor;
		if (((charAttr & 0x80) != 0) && blinkState) {
			paperColor = colorTable[((charAttr & 0x40) >> 3) | (charAttr & 0x07)];
			inkColor = colorTable[(charAttr & 0x78) >> 3];
		} else {
			inkColor = colorTable[((charAttr & 0x40) >> 3) | (charAttr & 0x07)];
			paperColor = colorTable[(charAttr & 0x78) >> 3];
		}

		// Dibujar 8x8 pixels
		for (int yy = 0; yy < 8; yy++) {
			byte scanData = super.memRead(memOffset + 0x4000);
			int pixelPointer = screenPointer;
			for (int dd = 7; dd >= 0; dd--) {
				screenBitmapData[pixelPointer] = ((scanData & (1 << dd)) != 0) ? inkColor : paperColor;
				pixelPointer++;

			}
			memOffset += 256; // Siguiente línea del caracter en memoria
			screenPointer += screenArrayElementsPerRow; // Siguiente línea del caracter en el array de bitmap
		}
		screenDataDirty = true;
	}

	// Escritura IO de la ULA.
	// Actualmente actualiza el color del borde de la pantalla y guarda el dato para
	// poder procesar el audio.
	// Futuro: soporte para salida EAR al casete
	@Override
	public void ioWrite(int address, byte value) {
		// Implementar el comportamiento específico de ULA para escritura en IO
		// ULA seleccionada por A0 a nivel bajo
		if ((address & 0x01) == 1)
			return;

		// Salvamos el estado
		ULAIOData = value;
		// Actualizamos el dato del color del borde
		borderRGBColor = colorTable[value & 0x07];

	}

	// Lectura IO de la ULA. 
	// Actualmente devuelve el estado actual del teclado a partir de los datos guardados en un array
	// Futuro: soporte para entrada MIC del casete
	@Override
	public byte ioRead(int address) {
		// Implementar el comportamiento específico de ULA para lectura en IO
		// ULA seleccionada por A0 a nivel bajo
		if ((address & 0x01) == 0) {
			// Keyboard info:
			// http://www.users.globalnet.co.uk/~jg27paw4/yr01/yr01_58.htm
			byte keyData = (byte) 0xFF; // Pull ups
			keyData = (byte) 0xBF; // Pull up solo de los bits de teclado, el bit de ear va a cero
			byte row = (byte) ((address >> 8) ^ 0xFF);

			for (int dd = 0; dd < 8; dd++) {
				if ((row & (1 << dd)) != 0) 
				{
					keyData &= ~keyMatrix[dd]; // pull down para los bits de las líneas correspondientes a las teclas pulsadas
				}
			}

			return (keyData);
		}
		System.err.printf("ioRead AQUI NO SE DEBE LLEGAR NUNCA address:%04x \n", address);
		return ((byte) 0xFF); // Pull-up
	}

 	
	// ===============================================
	// Dibujar el borde de pantalla
	private void processVideoBorder() {

		// Para pintar el borde ahora hay que tener en cuenta donde está el beam,
		// qué color tiene que tener y de donde a donde hay que pintar
		// de hecho vamos pintando un numero de pixels de acuerdo a los tstates que
		// vamos avanzando
		//
		// ===============================================
		// PAL TV frame lines (312 lines)
		//  - Nota: Version actual 240 líneas visibles
		// scanLine < 8 VSync
		// scanLine >= 8 & < 16 Front porch
		// *** (1) scanLine >= 16 & < 64 Visible top border
		// *** (2) screenCutout -> scanLine >= 16 & < 40 Non visible top border
		// *** (2) screenCutout -> scanLine >= 40 & < 64 Visible top border
		// scanLine >= 64 & < 256 Visible video screen
		// *** (1) scanLine >= 256 & < 304 Visible bottom border
		// *** (2) screenCutout scanLine >= 256 & < 280 Visible bottom border
		// *** (2) screenCutout scanLine >= 280 & < 304 Non Visible bottom border
		// scanLine >= 304 & < 312 Back porch
		//
		// ===============================================
		// PAL line beam (Spectrum)
		//  - Nota: Version actual 320 pixels visibles
		// HSync + Blanking -> 48 TStates -> 0 pixeles -> scanLineTStates > <= 48 (no
		// pixels)
		// *** (1) Border -> 24 TStates -> 48 pixeles -> scanLineTStates > 48 & <= 72
		// (Full border left)
		// *** (2) BorderCutout -> 8 TStates -> 16 pixeles -> scanLineTStates > 48 & <=
		// 56 (Non visible)
		// *** (2) BorderCutout -> 16 TStates -> 32 pixeles -> scanLineTStates > 56 & <=
		// 72 (Visible)
		// Video -> 128 tStates -> 256 pixeles -> scanLineTStates > 72 & <= 200
		// *** (1) Border -> 24 TStates -> 48 pixeles -> scanLineTStates > 200 & <= 224
		// (Full border right)
		// *** (2) BorderCutout -> 16 TStates -> 32 pixeles -> scanLineTStates > 200 &
		// <= 216 (Visible)
		// *** (2) BorderCutout -> 8 TStates -> 16 pixeles -> scanLineTStates > 216 & <=
		// 224 (Non visible)
		// Total 224 tStates (176 tStates -> 352 pixeles => 1tState=2pixels)

		// Segun ZXDesign la línea del Spectrum es ligeramente diferente:
		// http://www.zxdesign.info/interrupts.shtml
		// Pero luego aquí vuelve a lo que ya tengo:
		// http://www.zxdesign.info/horiztiming.shtml


		// La versión actual pinta de forma continua el borde

		// Forzamos revisualizar (experimental)
		screenDataDirty = true;

		// VSYNC
		// PAL TV frame lines (312 lines)
		// scanLine < 8 VSync
		if (scanLine < 8) {
			// reseteo del frame
			if (!vSyncStart) {
				vSyncStart = true;
				topBorderStart = false;
				middleBorderStart = false;
				bottomBorderStart = false;
				backPorchStart = false;
				currentBorderColorIsSolid = true;

				//newColor = -1;
				//newColorStartPos = 0;
				screenPointerForBorder = 0;
			}
			return;
		}

		// FRONT PORCH
		// scanLine >= 8 & < 16 Front porch
		if ((scanLine >= 8) && (scanLine < 16)) {
			// nada
			return;
		}

		// TOP BORDER CUT OUT
		// *** (2) screenCutout -> scanLine >= 16 & < 40 Non visible top border
		if ((scanLine >= 16) && (scanLine < 40)) {
			// nada
			return;
		}

		// TOP BORDER 
		// *** (2) screenCutout -> scanLine >= 40 & < 64 Visible top border
		if ((scanLine >= 40) && (scanLine < 64)) {

			// Excluimos del topBorder Hsync+Blanking y los recortes de bordes
			//
			// HSync + Blanking -> 48 TStates -> 0 pixeles -> scanLineTStates > <= 48 (no
			// pixels)
			if (scanLineTStates <= 48) {
				return;
			}
			// *** (2) BorderCutout -> 8 TStates -> 16 pixeles -> scanLineTStates > 48 & <=
			// 56 (Non visible)
			if ((scanLineTStates > 48) && (scanLineTStates <= 56)) {
				return;
			}
			// *** (2) BorderCutout -> 8 TStates -> 16 pixeles -> scanLineTStates > 216 & <=
			// 224 (Non visible)
			if ((scanLineTStates > 216) && (scanLineTStates <= 224)) {
				return;
			}


			// Inicializacion del borde
			if (!topBorderStart) {
				if (debugBorder)
					System.out.printf("tBS scanLine:%5d \n", scanLine);
				topBorderStart = true;
				newColor = borderRGBColor;
				//newColorStartPos = 0;
				//borderStartDraw = false;
				return;
			}

			//Pintar borde si hay cambio de color
			//Pero solo si estamos dentro del area de pintado
			if (newColor != borderRGBColor) {
				//Ale, a pintar
				currentBorderColorIsSolid = false;
				// Sitio actual donde estamos
				// REVISAR ESTE CALCULO
				// bitmapLine = scanLine - 40;
				// newColorEndPos = (scanLineTStates - 56) * 2;
				// screenPointerEndPos = bitmapLine * 320 + newColorEndPos;
				int pixelCounter = ((scanLine - 40) * 320 + ((scanLineTStates - 56) * 2)) - screenPointerForBorder;
				if (debugBorder)
					System.out.printf("tBP scanLine:%5d bitmapLine:%5d pixelCounter:%5d\n",
							scanLine, scanLine - 40, pixelCounter);
				while (pixelCounter > 0) {
					// Area de video -> scanLine >= 64 y < 256 Y scanLineTStates > 72 & <= 200
					// Area de video traspuesta -> bitmapLine >= 64 y < 256 Y scanLineTStates > 72 & <= 200
					// Video -> 128 tStates -> 256 pixeles -> colorPos >= 32 & < 288
					if (screenPointerForBorder/320 >= 24 && screenPointerForBorder/320 <216  && screenPointerForBorder%320 >= 32 && screenPointerForBorder%320 < 288)
						System.out.printf("ERROR BP scanLine:%5d bitmapLine:%5d pixelCounter:%5d\n",
							scanLine, scanLine - 40, pixelCounter);
					screenBitmapData[screenPointerForBorder] = newColor;
					screenPointerForBorder++;
					pixelCounter--;
				}
				newColor = borderRGBColor;
			}
			return;
		}

		// MIDDLE BORDER
		// scanLine >= 64 & < 256 Visible video screen
		if ((scanLine >= 64) && (scanLine < 256)) {

			// Excluimos del middleBorder Hsync+Blanking y los recortes de bordes
			//
			// HSync + Blanking -> 48 TStates -> 0 pixeles -> scanLineTStates > <= 48 (no
			// pixels)
			if (scanLineTStates <= 48) {
				return;
			}
			// *** (2) BorderCutout -> 8 TStates -> 16 pixeles -> scanLineTStates > 48 & <=
			// 56 (Non visible)
			if ((scanLineTStates > 48) && (scanLineTStates <= 56)) {
				return;
			}
			// *** (2) BorderCutout -> 8 TStates -> 16 pixeles -> scanLineTStates > 216 & <=
			// 224 (Non visible)
			if ((scanLineTStates > 216) && (scanLineTStates <= 224)) {
				return;
			}

			if(!middleBorderStart){
				middleBorderStart = true;
				// Pintar lo que quede de BORDER TOP
				// scanline = 64
				// scanLineTStates = 224
				// equivale a 320 * 24 = 7680
				int pixelCounter = ((64 - 40) * 320 ) - screenPointerForBorder; // OK
				if (borderColorIsSolid && currentBorderColorIsSolid) {
					screenPointerForBorder += pixelCounter;
				}
				else {
					if (debugBorder)
						System.out.printf("mBS  scanLine:%5d \n", scanLine);
					while (pixelCounter > 0) {
						// Area de video -> scanLine >= 64 y < 256 Y scanLineTStates > 72 & <= 200
						// Area de video traspuesta -> bitmapLine >= 64 y < 256 Y scanLineTStates > 72 & <= 200
						// Video -> 128 tStates -> 256 pixeles -> colorPos >= 32 & < 288
						if (screenPointerForBorder/320 >= 24 && screenPointerForBorder/320 <216  && screenPointerForBorder%320 >= 32 && screenPointerForBorder%320 < 288)
							System.out.printf("ERROR BP scanLine:%5d bitmapLine:%5d pixelCounter:%5d\n",
								scanLine, 64 - 40, pixelCounter);
						screenBitmapData[screenPointerForBorder] = newColor;
						screenPointerForBorder++;
						pixelCounter--;
					}
				}
			}


			//Pintar borde si hay cambio de color
			//Pero solo si estamos dentro del area de pintado
			//Y hay que saltarse la parte del video
			// Video -> 128 tStates -> 256 pixeles -> scanLineTStates > 72 & <= 200
//			if ((scanLineTStates > 72) && (scanLineTStates <= 200)) {

			//
			if (newColor != borderRGBColor) {
				currentBorderColorIsSolid = false;
				//Ale, a pintar
				// Sitio actual donde estamos
				// REVISAR ESTE CALCULO
				// bitmapLine = scanLine - 40;
				// newColorEndPos = (scanLineTStates - 56) * 2;
				// screenPointerEndPos = bitmapLine * 320 + newColorEndPos;
				int pixelCounter = ((scanLine - 40) * 320 + ((scanLineTStates - 56) * 2)) - screenPointerForBorder;
				if (debugBorder)
					System.out.printf("mBP scanLine:%5d bitmapLine:%5d pixelCounter:%5d\n",
							scanLine, scanLine - 40, pixelCounter);
				while (pixelCounter > 0) {
					// Dibujamos solo si estamos fuera del area de video
					// Area de video -> scanLine >= 64 y < 256 Y scanLineTStates > 72 & <= 200
					// Area de video traspuesta -> bitmapLine >= 64 y < 256 Y scanLineTStates > 72 & <= 200
					// Video -> 128 tStates -> 256 pixeles -> colorPos >= 32 & < 288
					if (!(screenPointerForBorder%320 >= 32 && screenPointerForBorder%320 < 288))
						screenBitmapData[screenPointerForBorder] = newColor;
					screenPointerForBorder++;
					pixelCounter--;
				}
				newColor = borderRGBColor;
			}
			return;
		}

		// BOTTOM BORDER
		// *** (2) screenCutout scanLine >= 256 & < 280 Visible bottom border
		if ((scanLine >= 256) && (scanLine < 280)) {

			// Excluimos del bottomBorder Hsync+Blanking y los recortes de bordes
			//
			// HSync + Blanking -> 48 TStates -> 0 pixeles -> scanLineTStates > <= 48 (no
			// pixels)
			if (scanLineTStates <= 48) {
				return;
			}
			// *** (2) BorderCutout -> 8 TStates -> 16 pixeles -> scanLineTStates > 48 & <=
			// 56 (Non visible)
			if ((scanLineTStates > 48) && (scanLineTStates <= 56)) {
				return;
			}
			// *** (2) BorderCutout -> 8 TStates -> 16 pixeles -> scanLineTStates > 216 & <=
			// 224 (Non visible)
			if ((scanLineTStates > 216) && (scanLineTStates <= 224)) {
				return;
			}

			if (!bottomBorderStart) {
				bottomBorderStart = true;
				//Ale, a pintar lo que queda de lo anterior 
				// Pintar lo que quede de BORDER MIDDLE
				// scanline = 256
				// scanLineTStates = 224
				// equivale a 320 * 24 = 7680
				int pixelCounter = ((256 - 40) * 320 ) - screenPointerForBorder; // OK
				if (borderColorIsSolid && currentBorderColorIsSolid) {
					screenPointerForBorder += pixelCounter;
				}
				else {
					if (debugBorder)
						System.out.printf("bBS scanLine:%5d bitmapLine:%5d pixelCounter:%5d\n",
								scanLine, 256 - 40, pixelCounter);
					while (pixelCounter > 0) {
						// Dibujamos solo si estamos fuera del area de video
						// Area de video -> scanLine >= 64 y < 256 Y scanLineTStates > 72 & <= 200
						// Area de video traspuesta -> bitmapLine >= 64 y < 256 Y scanLineTStates > 72 & <= 200
						// Video -> 128 tStates -> 256 pixeles -> colorPos >= 32 & < 288
						if (!(screenPointerForBorder%320 >= 32 && screenPointerForBorder%320 < 288))
							screenBitmapData[screenPointerForBorder] = newColor;
						screenPointerForBorder++;
						pixelCounter--;
					}
				}
			}

			//Pintar borde si hay cambio de color
			//Pero solo si estamos dentro del area de pintado
			if (newColor != borderRGBColor) {
				currentBorderColorIsSolid = false;
				//Ale, a pintar
				// Sitio actual donde estamos
				// REVISAR ESTE CALCULO
				// bitmapLine = scanLine - 40;
				// newColorEndPos = (scanLineTStates - 56) * 2;
				// screenPointerEndPos = bitmapLine * 320 + newColorEndPos;
				int pixelCounter = ((scanLine - 40) * 320 + ((scanLineTStates - 56) * 2)) - screenPointerForBorder;
				if (debugBorder)
					System.out.printf("bBP scanLine:%5d bitmapLine:%5d pixelCounter:%5d\n",
							scanLine, scanLine - 40, pixelCounter);
				while (pixelCounter > 0) {
					// Area de video -> scanLine >= 64 y < 256 Y scanLineTStates > 72 & <= 200
					// Area de video traspuesta -> bitmapLine >= 64 y < 256 Y scanLineTStates > 72 & <= 200
					// Video -> 128 tStates -> 256 pixeles -> colorPos >= 32 & < 288
					if (screenPointerForBorder/320 >= 24 && screenPointerForBorder/320 <216  && screenPointerForBorder%320 >= 32 && screenPointerForBorder%320 < 288)
						System.out.printf("ERROR bBP scanLine:%5d bitmapLine:%5d pixelCounter:%5d\n",
							scanLine, scanLine - 40, pixelCounter);
					screenBitmapData[screenPointerForBorder] = newColor;
					screenPointerForBorder++;
					pixelCounter--;
				}
				newColor = borderRGBColor;
			}
			return;
		}

		// BOTTOM BORDER CUT OUT
		// *** (2) screenCutout scanLine >= 280 & < 304 Non Visible bottom border
		if ((scanLine >= 280) && (scanLine < 304)) {
			// nada
			return;
		}

		// BACK PORCH
		// scanLine >= 304 & < 312 Back porch
		if ((scanLine >= 304) && (scanLine < 312)) {
			if (!backPorchStart) {
				backPorchStart = true;
				// Pintar lo que quede de la última línea de borde
				// Pintar lo que quede de BOTTOM BORDER
				// scanline = 280
				// equivale a 320 * 240 = 76800
				int pixelCounter = ((280 - 40) * 320 ) - screenPointerForBorder; //OK
				if (borderColorIsSolid && currentBorderColorIsSolid) {
					screenPointerForBorder += pixelCounter;
				}
				else {
					if (debugBorder)
						System.out.printf("bPS  scanLine:%5d \n", scanLine);
					while (pixelCounter > 0) {
						// Area de video -> scanLine >= 64 y < 256 Y scanLineTStates > 72 & <= 200
						// Area de video traspuesta -> bitmapLine >= 64 y < 256 Y scanLineTStates > 72 & <= 200
						// Video -> 128 tStates -> 256 pixeles -> colorPos >= 32 & < 288
						if (screenPointerForBorder/320 >= 24 && screenPointerForBorder/320 <216  && screenPointerForBorder%320 >= 32 && screenPointerForBorder%320 < 288)
							System.out.printf("ERROR BP scanLine:%5d bitmapLine:%5d pixelCounter:%5d\n",
								scanLine, 64 - 279, pixelCounter);
						screenBitmapData[screenPointerForBorder] = newColor;
						screenPointerForBorder++;
						pixelCounter--;
					}
				}
				// Activamos el VSync
				vSyncStart = false;
				// Indicador de color de border solido
				borderColorIsSolid = currentBorderColorIsSolid;
			}
			return;
		}

	}


	// Procesado del parpadeo. Cada 16 frames, se actualizan los caracteres que
	// tienen el atributo de blinking activado
	private void processBlinking() {
		// Si algún carácter tiene el atributo de blinking activado le aplicamos el
		// parpadeo
		for (int charPos = 0; charPos < (32 * 24); charPos++) {
			int value = screenColorData[charPos]; // Obtenemos el dato del color
			if ((value & 0x80) != 0)
				printChar(charPos, value);
		}
	}

	// ================================================
	// Generación de salida de audio
	// Digitalización del sonido:
	// - 48000 muestras por segundo
	// - A 50 FPS son 960 muestras por frame
	// - la señal está basada en 16 bits un canal de -32768 a +32768
	// - En el Spectrum 50 frames no es un segundo (los frames son más cortos). Hay
	// desfases
	// Opciones:
	// - ajustar mejor el audio al video con audio frames de longitud
	// variable
	// - que el audio vaya por su lado <- escogemos esta opción
	//

	// Digitalización generateAudioNoFiltersFAS
	// - NoFilters -> no se aplican filtros
	// - FAS -> Fast Audio Sampling -> se copia el estado del bit de sonido al array
	// de digitalización sin cambios al comienzo de la muestra
	// Simplifica mucho el sampling, suena muy a chicharra
	// Incluye control de tStates para audio: generación y emisión de frame de audio
	//
	private void generateAudioNoFiltersFAS(int tStates, boolean[] frameAudioReady) {

		// Reinicio de frameTStates si procede
		if (frameTStates >= 3500000 / 50) {
			frameTStates %= 3500000 / 50;
			// Reseteamos el array del audio
			for (int i = 0; i < frameAudio.length; i++) {
				frameAudio[i] = 0;
			}
		}

		// Vamos a ver si hay que generar muestra
		// 50 frames x 312 scanlines x 224 tStates por scanline es ... 3.494.400
		// tstates, es decir, 5600 tstates menos
		// Cambiamos a 50 frames exactos, 1 frame cada 3500000/50 = 70000 tStates
		int sampleIndex = (frameTStates * SAMPLES_PER_FRAME) / (3500000 / 50);
		if (sampleIndex == previousSampleIndex)
			return; // si es la misma muestra de momento no hay que hacer nada

		if (sampleIndex >= SAMPLES_PER_FRAME - 1) {
			// Disparamos el frameAudioReady
			frameAudioReady[0] = true;
		}
		// ???? POR QUE ESTO ?????
		// Por ser una aproximación, los relojes de generación de video y audio NO están
		// sincronizados y en la aproximación se utiliza solo el reloj de video
		// Necesitamos generar una sincronización del audio aparte
		if (sampleIndex >= SAMPLES_PER_FRAME) {
			return;
		}

		// Sampleo del 1 o el 0
		int sample = 0;
		// Samples siempre positivos
		sample = ((ULAIOData & 0x10) != 0) ? +8192 : 0; // volumen corregido
		sample += ((ULAIOData & 0x08) != 0) ? +4095 : 0;

		// Si necesitamos un sample necesitamos saber si estamos en onda
		if (onWaveSampling) {
			if (previousSample < 0 && sample > 0) {
				// Pasamos a señal UP
				signalTStates = 0;
				frameAudio[sampleIndex] = (short) sample;
			} else if (previousSample > 0 && sample > 0) {
				// Continuamos con la señal UP
				signalTStates += tStates;
				frameAudio[sampleIndex] = (short) sample;
			} else if (previousSample > 0 && sample < 0) {
				// Pasamos de señal UP a DOWN
				signalTStates -= tStates;
				frameAudio[sampleIndex] = (short) sample;
			} else if (previousSample < 0 && sample < 0 && signalTStates > 0) {
				// Continuamos señal DOWN
				signalTStates -= tStates;
				frameAudio[sampleIndex] = (short) sample;
			} else if ((previousSample < 0) && (sample < 0) && (signalTStates <= 0)) {
				// Nos vamos a reposo
				signalTStates = 0;
				frameAudio[sampleIndex] = 0;
				onWaveSampling = false;
			}
		} else {
			// No estamos en onda
			if (sample > 0) {
				// Iniciamos onda
				signalTStates = 0;
				frameAudio[sampleIndex] = (short) sample;
				onWaveSampling = true;
			} else {
				// Reposo...
				frameAudio[sampleIndex] = 0;
			}
		}
		previousSampleIndex = sampleIndex;
		previousSample = sample;
	}

	// Digitalización generateAudioNoFiltersAWS
	// - NoFilters -> no se aplican filtros
	// - AWS -> Analog Wave Sampling -> el muestreo se realiza emulando el sampleo
	// analógio de un bit mezclado con la duración del bit
	// Incluye control de tStates para audio: generación y emisión de frame de audio
	//
	// El 1 es señal el 0 no es señal
	// Los dos bits de audio se cambia su porcentaje que es 96% - 4% según JSpeccy
	// y según una página de voltajes de la ULA
	// Se hace un muestreo de unos y ceros dentro de cada sample antes de dar con
	// el level del sample
	// Cada sample sube o baja un 50% del muestreo realizado durante el sample
	// El muestreo tiene en cuenta los tstates
	// No necesitamos indicador de onda porque salimos de 0 y volvemos a 0
	private void generateAudioNoFiltersAWS(int tStates, boolean[] frameAudioReady) {

		// Reinicio de frameTStates si procede
		if (frameTStates >= (3500000 / 50)) {
			frameTStates %= (3500000 / 50);
		}

		// Vamos a ver si hay que generar muestra
		// 50 frames x 312 scanlines x 224 tStates por scanline es ... 3.494.400
		// tstates, es decir, 5600 tstates menos
		// Cambiamos a 50 frames exactos, 1 frame cada 3500000/50 = 70000 tStates
		int sampleIndex = (frameTStates * SAMPLES_PER_FRAME) / (3500000 / 50);

		// Nueva forma de calcular el sample, que ahora es signal, el sample es
		// ponderado
		int signal = 0;
		switch ((ULAIOData >> 3) & 0x03) {
			case 0:
				signal = 0;
				break;
			case 1:
				signal = (int) (16384 * 0.04);
				break; // volt ???
			case 2:
				signal = (int) (16384 * 0.96);
				break; // volt ???
			case 3:
				signal = (int) (16384 * 1);
				break; // volt ???
		}

		// Empezamos sample
		if (sampleIndex != previousSampleIndex) {

			int tStatesResto;
			// Completamos el sample anterior
			if (signal > 0) {
				tStatesResto = tStates - (frameTStates - (int) ((float) sampleIndex * TSTATES_PER_SAMPLE));
				sample += (tStatesResto / TSTATES_PER_SAMPLE) * signal;
			}
			// Generamos el nivel del sample anterior que va al array
			lastSample += (sample - lastSample) / 2;
			// Lo metemos al array
			frameAudio[previousSampleIndex] = (short) lastSample;
			// Iniciamos sample
			sample = 0;
			if (signal > 0) {
				tStatesResto = frameTStates - (int) ((float) sampleIndex * TSTATES_PER_SAMPLE);
				sample += (tStatesResto / TSTATES_PER_SAMPLE) * signal;
			}
			// Ahora vemos si hemos acabado un frame de audio
			if (sampleIndex < previousSampleIndex) {
				// Disparamos el frameAudioReady
				frameAudioReady[0] = true;
			}

		}
		// En medio del sample
		if (sampleIndex == previousSampleIndex) {
			// Ponderamos la señal dentro del sample
			if (signal > 0) {
				sample += ((float) tStates / TSTATES_PER_SAMPLE) * signal;
			}
		}
		previousSampleIndex = sampleIndex;
	}

	// ===================================================
	// Método principal de procesado de la ULA
	// Funciones:
	// - generación del audio con control de tStates para audio
	// - generación del borde de la pantalla
	// - control de tStates para el disparo de IRQ
	// - control de tStates para el parpadeo de caracteres
	// - control de tStates para actualizar el color del borde del video
	public void processAudioVideo(int cycles, boolean[] IRQ, boolean[] frameAudioReady) {

		frameTStates += cycles; // AUDIO
		scanLineTStates += cycles;

		// Generación del audio
		// generateAudioNoFiltersFAS(cycles, frameAudioReady);
		generateAudioNoFiltersAWS(cycles, frameAudioReady);

		/// Reseteo de scanLineTStates, scanLine y procesado del blinking
		if (scanLineTStates > TSTATES_PER_SCANLINE) {
			scanLineTStates %= TSTATES_PER_SCANLINE;
			scanLine++;
			if (scanLine >= TVSCANLINES) // 312
			{
				scanLine = 0;
				// cada 16 frames completos aplicamos el parpadeo a los caracteres en pantalla que lo tengan
				if (++blinkingFrameCount > 16) 
				{
					blinkingFrameCount = 0; 
					blinkState = !blinkState; 
					processBlinking();
				}
			}
		}

		// =====================================
		// Nuevo
		// El IRQ se lanza cuando el VScan alcanza el comienzo del área de video, que
		// son 64 tstates o 72 tstates dependiendo de donde se mire
		/// Ver referencias
		// Pendiente: gestión mejorada del IRQ, lo disparamos cuando nosotros queremos
		if (scanLine == 16) {
			if (scanLineTStates > 0 && scanLineTStates <= 100 && !irqRising) {
				irqRising = true;
				IRQ[0] = true;
			}
			if (scanLineTStates > 100 && irqRising) {
				irqRising = false;
			}
		}

		processVideoBorder();

	}

	// ========================================================
	// API de emulación de ULA
	// Equivalente al conector de teclado real. Permite que se configure el estado
	// del teclado.
	// keyRow y keyCol corresponden a la distribución física del teclado (4 filas
	// por 10 columnas).
	// Distribución del teclado Spectrum
	// ----- D0 D1 D2 D3 D4 D4 D3 D2 D1 D0
	// A11 - ROW3 --------- ROW4 --------- A12
	// A10 - ROW2 --------- ROW5 --------- A13
	// A9 -- ROW1 --------- ROW6 --------- A14
	// A8 -- ROW0 --------- ROW7 --------- A15

	public void processKey(int keyRow, int keyCol, boolean down) {
		if ((keyCol > 9) || (keyRow > 3))
			return;

		int rowIndex;
		int bitMask;
		if (keyCol < 5) // Left bank
		{
			rowIndex = 3 - keyRow;
			bitMask = 0x01 << keyCol;
		} else // Right bank
		{
			rowIndex = 4 + keyRow;
			bitMask = 0x200 >> keyCol;
		}

		if (down)
			keyMatrix[rowIndex] |= bitMask;
		else
			keyMatrix[rowIndex] &= ~bitMask;

		if (debugKeyboard)
			System.out.printf("pressKey: keyRow:%02x keyCol:%02x bitMask:%02x \n", keyRow, keyCol, bitMask);
	}

	// Funciones set y get

	// Configurar el adaptador de datos de pantalla que en este caso es un array
	public void setScreenDataAdapter(int[] screenData, int pixelsPerScreenLine) {
		screenBitmapData = screenData;
		screenArrayElementsPerRow = pixelsPerScreenLine;

	};

	public boolean getScreenDataDirty() {
		return screenDataDirty;
	}

	public void setScreenDataDirty(boolean dataDirty) {
		screenDataDirty = dataDirty;
	}

	public short[] getFrameAudio() {
		return frameAudio;
	}

}
