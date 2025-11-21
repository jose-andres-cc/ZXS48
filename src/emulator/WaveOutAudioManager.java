import javax.sound.sampled.*;

// Salida de audio del ZX Spectrum
// Admite mejoras, lo dejamos en algo básico de momento
public class WaveOutAudioManager {
    private static final int SAMPLE_RATE = 48000; // Frecuencia de muestreo
    private static final int BLOCK_SIZE = SAMPLE_RATE / 50; // 20ms de audio
    private SourceDataLine line;
	
	private AudioBlock audioBlock;

    public WaveOutAudioManager() {
		audioBlock = new AudioBlock(BLOCK_SIZE);
    }

    public int open() {
        try {
			
			//Constructs an AudioFormat with a linear PCM encoding and the given parameters.
            AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
            DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);

            if (!AudioSystem.isLineSupported(info)) {
                System.err.println("Audio line not supported");
                return -1; // ERROR_INVALID_STATE
            }

            line = (SourceDataLine) AudioSystem.getLine(info);
            line.open(format);
            line.start();
            return 0; // Everything ready
        } catch (Exception e) {
            e.printStackTrace();
            return -1; // Error
        }
    }

    public void close() {
        if (line != null) {
            line.stop();
            line.close();
            line = null;
        }
    }
    public boolean queueAudio(short[] audioData) {
       // Escribir datos al sistema de audio
	   // Nos dejamos de tonterías y escritura directa
	   audioBlock.fill(audioData);
        try {
            line.write(audioBlock.getAudioData(), 0, audioBlock.getAudioData().length);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
		
    }

    private static class AudioBlock {
        private final byte[] audioData;

        public AudioBlock(int size) {
            audioData = new byte[size * 2]; // Cada muestra es de 16 bits (2 bytes)
        }

        public void fill(short[] data) {
            for (int i = 0; i < data.length; i++) {
                audioData[i * 2] = (byte) (data[i] & 0xFF);
                audioData[i * 2 + 1] = (byte) ((data[i] >> 8) & 0xFF);
            }
        }

        public byte[] getAudioData() {
            return audioData;
        }
    }
}
