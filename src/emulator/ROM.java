import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;

// Clase ROM que hereda de Z80BusComponent
// Implementa memoria de solo lectura
// Se apoya en el almacenamiento para componentes de memoria de Z80BusComponent
class ROM extends Z80BusComponent implements ZX48ROMCS {

    // Constructor para inicializar la memoria ROM
    public ROM(int startAddress, int regionSize) {
        super(Constants.MEM_COMPONENT, startAddress, regionSize);
    }

    // Carga de datos en ROM, muy basico
    public int Load(String romName) {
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

    // Método para escribir un valor en una dirección específica
    // Intercepción de memWrite para que no haga nada
    @Override
    public void memWrite(int address, byte value) {
        // Es ROM, no hacemos nada
    }

    @Override
    public int getROMCSType() {
        // La ROM interna no aplica ningún tipo de _ROMCS
        return 0;
    }

    @Override
    public boolean isInternalROM() {
        // ROM interna
        return true;
    }
}
