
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

    private static ZX48Bus z80Bus;
    private static ROM rom;
    private static ULA ula;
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

    }

    public void _start() {
        if (emulatorThread != null && emulatorThread.isAlive()) {
            return;
        }

        quitEmulation.set(false);

        if (emulatorScreen == null) {
            System.out.println("Creamos emulatorScreen");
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
            System.out.println("Despues de crear emulatorScreen");
        }

        emulatorAssemble();

        renderTimer.start();

        emulatorThread = new Thread(this::emulatorMain);
        emulatorThread.start();
    }

    public void _stop() {
        if (emulatorThread != null && emulatorThread.isAlive()) {
            quitEmulation.set(true);
            try {
                emulatorThread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            renderTimer.stop();
        }
    }

    public void pressKey(int keyRow, int keyCol) {
        System.err.printf("pressKey: keyRow:%02x keyCol:%02x\n", keyRow, keyCol);

        if (ula != null)
            ula.processKey(keyRow, keyCol, true);
    }

    public void releaseKey(int keyRow, int keyCol) {
        System.err.printf("releaseKey: keyRow:%02x keyCol:%02x\n", keyRow, keyCol);
        if (ula != null)
            ula.processKey(keyRow, keyCol, false);
    }

    private void emulatorMain() {

        Z80Registers regs = cpu.getRegisters();

        long lastFrame = System.currentTimeMillis();
        boolean[] irq = new boolean[1];
        boolean[] frameAudioReady = new boolean[1];

        while (!quitEmulation.get()) {

            if (((regs.getPC() & 0xffff) == 0x056B) && z80Bus.getInternalROM() && (tape != null) && (tape.onLoad())) {
                try {
                    loadTrap(regs);
                    regs.BC.setValue((short) 0xB001);
                    regs.altAF.setValue((short) 0x0145);
                    regs.setCF(true);
                } catch (Exception e) {
                    regs.setCF(false);
                }
                regs.setPC((short) 0x05e2);
            }

            if (((regs.getPC() & 0xffff) == 0x04C6) && z80Bus.getInternalROM() && (tape != null) && (tape.onSave())) {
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

            if (frameAudioReady[0]) {
                if (soundOn)
                    audMgr.queueAudio(ula.getFrameAudio());
            }

            if (irq[0]) {
                cpu.INT();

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

    private void emulatorAssemble() {
        z80Bus = new ZX48Bus();
        rom = new ROM(0, 16384);
        ula = new ULA();
        highRAM = new Z80BusComponent(Constants.MEM_COMPONENT, 32768, 32 * 1024);

        cpu = new Z80();

        audMgr = new WaveOutAudioManager();

        if (rom.Load("./roms/Sinclair/48.rom") != 0)
            System.out.println("Unable to load rom '48.ROM'");

        ula.setScreenDataAdapter(screenData, pixelsPerScreenLine);

        z80Bus.addBusComponent(rom);
        z80Bus.addBusComponent(ula);
        z80Bus.addBusComponent(highRAM);

        cpu.setDataBus(z80Bus);

        z80Bus.outputComponentsList();

        audMgr.open();

    }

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

    public void reset() {
        cpu.RESET();
    }

    private void loadTrap(Z80Registers regs) {
        System.out.println("LoadTrap");
        byte[] data;
        data = tape.tapeLoad(regs.DE.getValue16());

        int nBytes = data.length - 2;
        System.out.printf("DE: %04x nBytes: %04x \n", regs.DE.getValue16(), nBytes);
        if (regs.DE.getValue16() < nBytes)
            nBytes = regs.DE.getValue16();

        for (int dd = 0; dd < nBytes; dd++) {
            z80Bus.memWrite(regs.IX.getValue16(), data[dd + 1]);
            regs.IX.setValue((short) (regs.IX.getValue16() + 1));
            regs.DE.setValue((short) (regs.DE.getValue16() - 1));
        }
    }

    private void saveTrap(Z80Registers regs) {
        System.out.println("saveTrap");
        byte[] data = new byte[regs.DE.getValue16() + 2];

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

    public void _restart() {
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

        renderTimer.start();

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

    public void POWER_OFF() {
        if (emulatorThread != null && emulatorThread.isAlive()) {
            quitEmulation.set(true);
            try {
                emulatorThread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            renderTimer.stop();
        }

        for (int i = 0; i < screenData.length; i++) {
            screenData[i] = 0xFFC0C0C0;
        }
        updateScreen();
    }

    public void POWER_ON() {
        if (emulatorThread != null && emulatorThread.isAlive()) {
            return;
        }

        quitEmulation.set(false);

        if (emulatorScreen == null) {
            System.out.println("Algo anda mal");
        }

        renderTimer.start();

        emulatorThread = new Thread(this::emulatorMain);
        emulatorThread.start();
    }

    public void ASSEMBLE() {
        z80Bus = new ZX48Bus();
        rom = new ROM(0, 16384);
        ula = new ULA();
        highRAM = new Z80BusComponent(Constants.MEM_COMPONENT, 32768, 32 * 1024);
        cpu = new Z80();

        audMgr = new WaveOutAudioManager();

        if (rom.Load("./roms/Sinclair/48.rom") != 0)
            System.out.println("Unable to load rom '48.ROM'");

        ula.setScreenDataAdapter(screenData, pixelsPerScreenLine);

        z80Bus.addBusComponent(rom);
        z80Bus.addBusComponent(ula);
        z80Bus.addBusComponent(highRAM);

        cpu.setDataBus(z80Bus);

        audMgr.open();

    }

    public ZX48Bus getZ80Bus() {
        return z80Bus;
    }

}
