import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

class ROM extends Z80BusComponent {

    public ROM(int startAddress, int regionSize) {
        super(Constants.MEM_COMPONENT, startAddress, regionSize);
    }

    // Carga de datos en ROM, muy basico
    public int Load(String romName) 
    {
        File file = new File(romName);
        if (!file.exists()) {
            return 1;
        }
        long fileSize = file.length();
        if (fileSize > 16384) {
            return 2;
        }

        byte[] romData = new byte[getMemRegionSize()];
        try (FileInputStream fis = new FileInputStream(file)) {
            int bytesRead = fis.read(romData, 0, (int) fileSize);
            if (bytesRead != fileSize) {
                return 3;
            }
        } catch (IOException ex) {
            return 4;
        }

        // Transferimos los datos leidos a la memoria del componente (no tenemos DMA)
        for (int i = 0; i < romData.length; i++) {
            super.memWrite(getMemStartAddress() + i, romData[i]);
        }
        return 0;

    };

	@Override
    public void memWrite(int address, byte value) {
        // Es ROM, no hacemos nada
    }

}
