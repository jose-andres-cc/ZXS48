import javafx.application.Platform;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.scene.paint.ImagePattern;
import javafx.scene.shape.Rectangle;
import javafx.animation.AnimationTimer;
import javafx.scene.image.ImageView;
import java.util.concurrent.atomic.AtomicBoolean;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Arrays;

public class Spectrum extends BorderPane {

	private long millisPerFrame = 19;
	private int clockSpeed = Constants.CLOCK_SPEED_NORMAL;
	private boolean soundOn = true;

	private ConfigManager config;
	private Thread emulatorThread;
	private WritableImage emulatorScreen;
	private int[] screenData;
	private int pixelsPerScreenLine;
	private AtomicBoolean quitEmulation;
	private AnimationTimer renderTimer;

	// Components
	private static Z80Bus z80Bus;
	private static ROM rom;
	private static boolean systemRom;
	private static ULA ula; // + low RAM
	private static Z80BusComponent highRAM;
	private static Z80 cpu;

	WaveOutAudioManager audMgr;
	private TapeFile tape;

	public Spectrum() {
		this.emulatorScreen = null;
		this.quitEmulation = new AtomicBoolean(false);
		this.screenData = null;
		this.renderTimer = new AnimationTimer() {
			private long lastUpdate = 0;

			@Override
			public void handle(long now) {
				if (now - lastUpdate >= 20000000) {
					onRenderTick();
					lastUpdate = now;
				}

			}
		};
	}

	public void start() {
		if (emulatorThread != null && emulatorThread.isAlive()) {
			return; // Already running
		}

		quitEmulation.set(false);

		// Build the emulated screen and JavaFX render surface.
		if (emulatorScreen == null) {
			emulatorScreen = new WritableImage(320, 240);
			pixelsPerScreenLine = 320; // This can represent the number of pixels per line
			screenData = new int[320 * 240];
			for (int i = 0; i < screenData.length; i++) {
				screenData[i] = 0xFFC0C0C0;
			}
			updateScreen(); // Initial rendering

			ImageView imageView = new ImageView(emulatorScreen);
			imageView.setFitHeight(480);
			imageView.setFitWidth(640);
			imageView.setPreserveRatio(true);
			this.setCenter(imageView);
		}

		// Crear componentes
		emulatorAssemble();
		// Start the rendering timer
		renderTimer.start();

		// Start the emulator thread
		emulatorThread = new Thread(this::emulatorMain);
		emulatorThread.start();
	}

	public void stop() {
		if (emulatorThread != null && emulatorThread.isAlive()) {
			quitEmulation.set(true);
			try {
				emulatorThread.join(); // Wait for the emulator thread to finish
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
			renderTimer.stop(); // Stop the rendering timer
		}
	}

	void pressKey(int keyRow, int keyCol) {
		if (ula != null)
			ula.processKey(keyRow, keyCol, true);
	}

	public void releaseKey(int keyRow, int keyCol) {
		if (ula != null)
			ula.processKey(keyRow, keyCol, false);
	}

	private void emulatorMain() {

		Z80Registers regs = cpu.getRegisters();

		long lastFrame = System.currentTimeMillis();
		boolean[] irq = new boolean[1];
		boolean[] frameAudioReady = new boolean[1];

		while (!quitEmulation.get()) {

			if (systemRom && ((regs.getPC() & 0xffff) == 0x056B) && (tape != null) && (tape.onLoad())) {
				try {
					LoadTrap(regs);
					regs.BC.setValue((short) 0xB001);
					regs.altAF.setValue((short) 0x0145);
					regs.setCF(true);
				} catch (Exception e) {
					regs.setCF(false);
				}
				regs.setPC((short) 0x05e2);
			}

			if (systemRom && ((regs.getPC() & 0xffff) == 0x04C6) && (tape != null) && (tape.onSave())) {
				try {
					saveTrap(regs);
				} catch (Exception e) {
					regs.setCF(false);
				}
				regs.setPC((short) 0x053E);
			}

			cpu.setTStates(0);
			cpu.execInst();

			irq[0] = false;
			frameAudioReady[0] = false;
			ula.processAudioVideo(cpu.getTStates(), irq, frameAudioReady);

			ZXClock.addTStates(cpu.getTStates());

			// Audio
			if (frameAudioReady[0]) {
				if (soundOn)
					audMgr.queueAudio(ula.getFrameAudio());
			}

			if (irq[0]) // Ula signals a frame interrupt
			{
				cpu.INT(); // Generate system interrupt
				long now = System.currentTimeMillis();
				if ((now - lastFrame) < millisPerFrame) {
					long sleepTime = (millisPerFrame - (now - lastFrame));
					try {
						Thread.sleep(sleepTime);
					} catch (InterruptedException e) {
						Thread.currentThread().interrupt();
					}
				}
				lastFrame = System.currentTimeMillis();
				;
			}

		}

	}

	// Ensamblaje de los componentes del emulador: internos más interfaces externos
	private void emulatorAssemble() // throws IOException
	{
		z80Bus = new Z80Bus(); // Main Z80 data bus (mem + IO)
		rom = new ROM(0, 16384); // Main system ROM 16 KB
		systemRom = true; // //Indicador de ROM del sistema
		ula = new ULA(); // Spectrum's ULA chip (including RAM)
		highRAM = new Z80BusComponent(Constants.MEM_COMPONENT, 32768, 32 * 1024); // Remaining RAM (32KB)
		cpu = new Z80(); // and finally, the CPU core

		audMgr = new WaveOutAudioManager();

		if (rom.Load("./roms/Sinclair/48.rom") != 0) // JAC debería ir en configuración
			System.out.println("Unable to load rom '48.ROM'");
		ula.setScreenDataAdapter(screenData, pixelsPerScreenLine);
		z80Bus.addBusComponent(rom);
		z80Bus.addBusComponent(ula); // ULA + LOW RAM + IO
		z80Bus.addBusComponent(highRAM);

		cpu.setDataBus(z80Bus);

		// Debug
		z80Bus.outputComponentsList();

		audMgr.open();

	}

	// Tick
	protected void onRenderTick() {
		if (ula.getScreenDataDirty()) {
			updateScreen();
			ula.setScreenDataDirty(false);
		}
	}

	private void updateScreen() {
		if (emulatorScreen != null) {
			PixelWriter pixelWriter = emulatorScreen.getPixelWriter();
			pixelWriter.setPixels(0, 0, 320, 240, PixelFormat.getIntArgbInstance(), screenData, 0, pixelsPerScreenLine);
		}
	}

	// Reset del Z80
	void reset() {
		cpu.RESET();
	}

	void LoadTrap(Z80Registers regs) {
		byte[] data;
		data = tape.tapeLoad(regs.DE.getValue16());
		int nBytes = data.length - 2;
		if (regs.DE.getValue16() < nBytes)
			nBytes = regs.DE.getValue16();
		for (int dd = 0; dd < nBytes; dd++) {
			z80Bus.memWrite(regs.IX.getValue16(), data[dd + 1]);
			regs.IX.setValue((short) (regs.IX.getValue16() + 1));
			regs.DE.setValue((short) (regs.DE.getValue16() - 1));
		}
	}

	void saveTrap(Z80Registers regs) {
		System.out.println("saveTrap");
		byte[] data = new byte[regs.DE.getValue16() + 2]; // bytes+flag+checksum

		// Cabecera
		data[0] = regs.A.getValue();
		byte parityByte = regs.A.getValue();
		int nBytes = regs.DE.getValue16();
		for (int dd = 0; dd < nBytes; dd++) {
			data[dd + 1] = z80Bus.memRead(regs.IX.getValue16());
			parityByte = (byte) (parityByte ^ data[dd + 1]);
			regs.IX.setValue((short) (regs.IX.getValue16() + 1));
			regs.DE.setValue((short) (regs.DE.getValue16() - 1));
		}
		data[nBytes + 1] = parityByte;

		tape.tapeSave(data);

	}

	public void setTape(TapeFile t) {
		tape = t;
	}

	public void restart() {
		if (emulatorThread != null && emulatorThread.isAlive()) {
			quitEmulation.set(true);
			try {
				emulatorThread.join();
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
			renderTimer.stop();
		}

		emulatorAssemble();

		if (emulatorThread != null && emulatorThread.isAlive()) {
			return;
		}

		quitEmulation.set(false);

		if (emulatorScreen == null) {
			emulatorScreen = new WritableImage(320, 240);
			pixelsPerScreenLine = 320;

			screenData = new int[320 * 240];
			for (int i = 0; i < screenData.length; i++) {
				screenData[i] = 0xFFC0C0C0;
			}
			updateScreen();

			ImageView imageView = new ImageView(emulatorScreen);
			imageView.setFitHeight(480);
			imageView.setFitWidth(640);
			imageView.setPreserveRatio(true);
			this.setCenter(imageView);
		}

		// Start the rendering timer
		renderTimer.start();

		// Start the emulator thread
		emulatorThread = new Thread(this::emulatorMain);
		emulatorThread.start();
	}

	public void setConfigData(ConfigManager cm) {
		config = cm;
	}

	public void setClockSpeed(int speed) {
		switch (speed) {
			case Constants.CLOCK_SPEED_NORMAL:
				millisPerFrame = 20;
				clockSpeed = Constants.CLOCK_SPEED_NORMAL;
				soundOn = true;
				break;

			case Constants.CLOCK_SPEED_UNLIMITED:
				soundOn = false;
				millisPerFrame = 0;
				clockSpeed = Constants.CLOCK_SPEED_UNLIMITED;
				break;
		}

	}

}
