import java.io.*;

class RomFile {
    private byte[] romData;
    private long romSize;

    public int load(String romFileName) {

        File file = new File(romFileName);
        if (!file.exists()) {
            return 1;
        }
        romSize = file.length();
        if (romSize > 256 * 1024 && romSize > 0) {
            // Solo soportamos ROM de 256 Kbytes (que ya es decir)
            return 2;
        }
        romData = new byte[(int) romSize];
        try (FileInputStream fis = new FileInputStream(file)) {
            int bytesRead = fis.read(romData, 0, (int) romSize);
            // JAC para leer las roms hay que montar algún mecanismo de DMA, pero de momento
            // lo dejamos como está y vamos byte a byte
            if (bytesRead != romSize) {
                return 3;
            }
        } catch (IOException ex) {
            System.err.println(ex.toString());
            return 4;
        }

        return 0;

    }

    public byte[] getRomData() {
        return romData;
    }

    public int getRomSize() {
        return (int) romSize;
    }

    public boolean romLoaded() {
        // Devuelve true o false dependiendo de si tenemos una ROM cargada o no
        if (romData.length > 0)
            return true;
        return false;
    }

}
