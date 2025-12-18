// Clase principal del Spectrum
// Emula un Spectrum físico
// Spectrum: Z80 + ULA + ROM + RAM + Teclado + Bus de expansión + POWER_ON + POWER_OFF + RESET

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
//import javax.sound.sampled;

public class Spectrum extends BorderPane {

    // Control de velocidad de la CPU (temporal a la espera de mejoras)
    private long millisPerFrame = 19; // 20;
    private int clockSpeed = Constants.CLOCK_SPEED_NORMAL;
    private boolean soundOn = true;

    private Thread emulatorThread;
    private WritableImage emulatorScreen;
    private int[] screenData; // Equivalente a la salida de video (sintonizador, adaptador, etc.)
    // private boolean screenDataDirty;
    private int pixelsPerScreenLine;
    private AtomicBoolean quitEmulation;
    private AnimationTimer renderTimer;

    // Componentes
    private static ZX48Bus z80Bus;
    private static ROM rom; // Main system ROM 16 KB
    private static ULA ula; // Spectrum's ULA chip (including RAM)
    private static Z80BusComponent highRAM; // Remaining RAM (32KB)
    private static Z80 cpu; // CPU

    // Pseudo componentes
    WaveOutAudioManager audMgr; // Native audio driver

    private TapeFile tape;

    private boolean debugKeyboard = false;

    // Creación o inicialización del Spectrum
    // En el mundo ideal aquí se crea el Spectrum y luego se opera sobre el
    // Aquí por tanto se debería crear todo (sobraría el ASSEMBLE) y los componentes
    // tendrían un POWER_OFF/POWER_ON
    // Pero de momento solo es proyecto
    public Spectrum() {
        this.emulatorScreen = null;
        this.quitEmulation = new AtomicBoolean(false);
        this.screenData = null;
        // ula.screenDataDirty = false;

        // AnimationTimer para refrescar la pantalla
        // La pantalla se actualiza 50 veces por segundo
        // Pero el Spectrum en realidad actualiza 50 veces por segundo CADA LINEA (que
        // no es lo mismo aunque es parecido)
        // La pantalla se deberia actualizar a la vez que va ejecutando la CPU
        // Pero para eso la CPU se debe ejecutar ajustándose a tiempos reales
        // De momento lo dejamos como está con alguna que otra optimización
        this.renderTimer = new AnimationTimer() {
            private long lastUpdate = 0;

            @Override
            public void handle(long now) {
                // En este punto es donde se debe ajustar los FPS, de momento lo dejamos libre
                // 1 seg -> 1000 mseg -> 1000000 microseg -> 1000000000 nanoseg
                // 50 FPS -> 20000000 nanoseg
                // Tambien se puede ajustar con el IRQ que lanza la ULA, que es lo más lógico
                if (now - lastUpdate >= 20000000) {
                    onRenderTick();
                    lastUpdate = now;
                }

            }
        };

        // Inicialización del video
        // Pantalla emulada (screenData) y objeto de renderizacion (emulatorScreen)
        if (emulatorScreen == null) {
            // Emulator will draw on this image
            emulatorScreen = new WritableImage(320, 240);
            pixelsPerScreenLine = 320; // Pixeles por línea

            // Initialize the screen data
            screenData = new int[320 * 240];
            for (int i = 0; i < screenData.length; i++) {
                screenData[i] = 0xFFC0C0C0; // Light gray color --> color de pantalla apagada
            }
            updateScreen(); // Initial rendering

            // Set the image as the background of the control
            ImageView imageView = new ImageView(emulatorScreen);
            imageView.setFitHeight(480);
            imageView.setFitWidth(640);
            imageView.setPreserveRatio(true);
            this.setCenter(imageView);
        }

    }

    // Parte del API (conectores) del Spectrum: teclado
    public void pressKey(int keyRow, int keyCol) {
        if (debugKeyboard)
            System.out.printf("pressKey: keyRow:%02x keyCol:%02x\n", keyRow, keyCol);
        // Los conectores de teclado van directos a la ULA
        if (ula != null)
            ula.processKey(keyRow, keyCol, true);
    }

    public void releaseKey(int keyRow, int keyCol) {
        if (debugKeyboard)
            System.out.printf("releaseKey: keyRow:%02x keyCol:%02x\n", keyRow, keyCol);
        // Los conectores de teclado van directos a la ULA
        if (ula != null)
            ula.processKey(keyRow, keyCol, false);
    }

    // Método principal de ejecución del emulador
    private void emulatorMain() {

        // Acceso a los registros para depuracion/traps
        Z80Registers regs = cpu.getRegisters();

        long lastFrame = System.currentTimeMillis();
        boolean[] irq = new boolean[1];
        boolean[] frameAudioReady = new boolean[1];

        // Ready to roll!!
        while (!quitEmulation.get()) {

            // Nota: Al entrar en la carga de cintas deja de responder al teclado, no hace
            // caso al break
            // Carga de cintas: dirección 0x056B(1387)
            if (((regs.getPC() & 0xffff) == 0x056B) && z80Bus.getInternalROM() && (tape != null) && (tape.onLoad())) {
                try {
                    loadTrap(regs);
                    regs.BC.setValue((short) 0xB001);
                    regs.altAF.setValue((short) 0x0145);
                    regs.setCF(true); // Carry flag set: Success
                } catch (Exception e) {
                    regs.setCF(false); // Carry flag reset: Failure
                }
                regs.setPC((short) 0x05e2); // "Return" from the "tape block load" routine 0x05e2-> 1506
            }

            // Salvar a cinta: dirección 0x04C6
            if (((regs.getPC() & 0xffff) == 0x04C6) && z80Bus.getInternalROM() && (tape != null) && (tape.onSave())) {
                try {
                    saveTrap(regs);
                } catch (Exception e) {
                    regs.setCF(false); // Carry flag reset: Failure
                }
                regs.setPC((short) 0x053E); // "Return" from the "tape block save" routine 053E
            }

            // Emular siguiente instruccion
            cpu.setTStates(0);
            cpu.execInst();

            // Procesado de la ULA
            irq[0] = false;
            frameAudioReady[0] = false;
            ula.processAudioVideo(cpu.getTStates(), irq, frameAudioReady);

            ZXClock.addTStates(cpu.getTStates());

            // Audio
            if (frameAudioReady[0]) {
                if (soundOn)
                    audMgr.queueAudio(ula.getFrameAudio());
            }

            // Video + IRQ
            // La ULA will genera un IRQ en cada frame.
            if (irq[0]) // Frame interrupt
            {
                cpu.INT(); // Generate system interrupt
                // De momento no acompasamos el video con nada

                // Control de la velocidad de la CPU (PENDIENTE DE REVISAR)
                // 1 frame cada 20 milisegundos
                // 2 frame cada 10 milesegundos -> 7 MHhz
                // 3 frames cada 6.66 -> 7 milisegundos -> 10,5 MHz
                // 4 frames cada 5 milisegundows -> 14 MHz
                // A lo bruto, variable publica
                // millisPerFrame
                // Como tenemos todo desconectado ajustamos los tiempos a pelo
                // Una parada cada 20 milisegundos
                long now = System.currentTimeMillis();
                if ((now - lastFrame) < millisPerFrame) {
                    long sleepTime = (millisPerFrame - (now - lastFrame));
                    try {
                        Thread.sleep(sleepTime);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
                // asignamos el lastFrame siempre, tenga que haber o no sleep
                lastFrame = System.currentTimeMillis();
            }
        }
    }

    // Tick
    protected void onRenderTick() {
        if (ula.getScreenDataDirty()) {
            updateScreen();
            ula.setScreenDataDirty(false);
        }
    }

    // Esta función es bastante trivial
    private void updateScreen() {
        // Update the WritableImage with the data from screenData
        if (emulatorScreen != null) {
            PixelWriter pixelWriter = emulatorScreen.getPixelWriter();
            pixelWriter.setPixels(0, 0, 320, 240, PixelFormat.getIntArgbInstance(), screenData, 0, pixelsPerScreenLine);
        }
    }

    // Reset del Spectrum que aplica un reset del Z80
    public void reset() {
        cpu.RESET();
    }

    //////////////////////////////////////////////////////////////////////////////////////////////
    // loadTrap
    // Cuando esté activo (se disponga de cinta cargada en tape) aquí se realizará
    // la transferencia de los bloques de cinta a memoria
    private void loadTrap(Z80Registers regs) {
        System.out.println("LoadTrap");
        byte[] data;
        data = tape.tapeLoad(regs.DE.getValue16());

        // Los primeros dos bytes es la longitud del bloque
        int nBytes = data.length - 2;
        System.out.printf("DE: %04x nBytes: %04x \n", regs.DE.getValue16(), nBytes);
        if (regs.DE.getValue16() < nBytes)
            nBytes = regs.DE.getValue16();

        // Leemos los datos del blqoque de cinta y los depositamos en memoria.
        // IX dirección base
        // DE numero de bytes a leer
        for (int dd = 0; dd < nBytes; dd++) {
            z80Bus.memWrite(regs.IX.getValue16(), data[dd + 1]);
            regs.IX.setValue((short) (regs.IX.getValue16() + 1));
            regs.DE.setValue((short) (regs.DE.getValue16() - 1));
        }
    }

    ///////////////////////////////////////////////////////////////////////////////////////
    // saveTrap
    // Cuando esté activo (se disponga de cinta cargada para salvar) aquí se realizará
    // la transferencia de memoria al bloque de cinta
    // Funcion "Save Block" de la ROM del Spectrum:
    // +00 (header block) +FF (data block)
    // DE Longitud del bloque
    // IX dirección base
    private void saveTrap(Z80Registers regs) {
        System.out.println("saveTrap");
        byte[] data = new byte[regs.DE.getValue16() + 2]; // bytes+flag+checksum

        // Cabecera
        data[0] = regs.A.getValue();
        // Recogemos los datos de memoria y lo ponemos en data
        // DE is the number of bytes to read, IX increments with each byte read.
        // The last byte is the parity byte. This is an 8-bit XOR of all previous bytes,
        // including the flag byte.
        byte parityByte = regs.A.getValue(); // Parte del cálculo del byte de paridad
        int nBytes = regs.DE.getValue16();
        System.out.printf("DE: %04x A: %02x \n", regs.DE.getValue16(), regs.A.getValue());
        for (int dd = 0; dd < nBytes; dd++) {
            // Leer la memoria y dejarlo en el array de bytes (sin DMA de momento)
            data[dd + 1] = z80Bus.memRead(regs.IX.getValue16());
            parityByte = (byte) (parityByte ^ data[dd + 1]);
            regs.IX.setValue((short) (regs.IX.getValue16() + 1));
            regs.DE.setValue((short) (regs.DE.getValue16() - 1));
        }
        data[nBytes + 1] = parityByte;

        // Al fichero
        tape.tapeSave(data);

    }

    // Inserción de la cinta tanto para leer como para salvar
    public void setTape(TapeFile t) {
        tape = t;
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
        // Paramos la emulación, equivale a quitar la alimentación
        if (emulatorThread != null && emulatorThread.isAlive()) {
            quitEmulation.set(true);
            try {
                emulatorThread.join(); // Wait for the emulator thread to finish
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            renderTimer.stop(); // Stop the rendering timer
        }

        // Ponemos la pantalla en gris justo antes del POWER_ON
        for (int i = 0; i < screenData.length; i++) {
            screenData[i] = 0xFFC0C0C0; // Light gray color
        }
        updateScreen(); // Initial rendering
    }

    public void POWER_ON() {
        // Iniciamos la emulación, equivale a poner la alimentación
        if (emulatorThread != null && emulatorThread.isAlive()) {
            return; // Already running
        }

        quitEmulation.set(false);

        // Build the emulated screen and JavaFX render surface.
        if (emulatorScreen == null) {
            System.err.println("Algo anda mal");
        }

        // Start the rendering timer
        renderTimer.start();

        // Start the emulator thread
        emulatorThread = new Thread(this::emulatorMain);
        emulatorThread.start();
    }

    // Ensamblaje de los componentes del emulador: internos más interfaces externos
    public void ASSEMBLE() 
    {
        z80Bus = new ZX48Bus(); // Main Z80 data bus (mem + IO)
        rom = new ROM(0, 16384); // Main system ROM 16 KB
        ula = new ULA(); // Spectrum's ULA chip (including RAM)
        highRAM = new Z80BusComponent(Constants.MEM_COMPONENT, 32768, 32 * 1024); // RAM (32KB high)
        cpu = new Z80(); // CPU core

        // Sonido, lo creamos cada vez aunque creo que no sería necesario, con un reset
        // sería suficiente
        audMgr = new WaveOutAudioManager();

        // Load ROM contents
        if (rom.Load("./roms/Sinclair/48.rom") != 0) // JAC debería ir en configuración
            System.err.println("Unable to load rom '48.ROM'");

        // Salida de video
        ula.setScreenDataAdapter(screenData, pixelsPerScreenLine);

        // Conectar componentes al bus
        z80Bus.addBusComponent(rom);
        z80Bus.addBusComponent(ula); // ULA + LOW RAM + IO
        z80Bus.addBusComponent(highRAM);
        cpu.setDataBus(z80Bus);

        // Debug
        // z80Bus.outputComponentsList();

        // Initialize audio subsystem
        audMgr.open();

    }

    // Acceso al bus para conectar periféricos externos
    public ZX48Bus getZ80Bus() {
        return z80Bus;
    }

    // Acceso al adaptador de datos de pantalla que en este caso es un array
    public int[] getScreenDataAdapter() {
        return screenData;
    };

}
