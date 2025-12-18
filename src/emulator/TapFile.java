import java.io.*;
import java.util.ArrayList;
import java.util.List;

///////////////////////
// TapeFile interface
// El objetivo es gestionar la carga, lectura y salvado en cinta
interface TapeFile {
    // Métodos abstractos que deben ser implementado por las subclases
    public boolean onLoad();

    public void open(String fileName);

    public byte[] tapeLoad(int bytesToLoad);

    public boolean onSave();

    public void save(String fileName);

    public void tapeSave(byte[] saveData);

}

///////////////////////////////////////
// Gestión de un bloque para los ficheros de tipo TAP
class TapBlock {
    private byte[] data;

    // Creación de bloque de cienta leyendo de fichero (LOAD)
    public TapBlock(DataInputStream stream) throws IOException {
        // Un bloque TAP consiste en un encabezado de dos bytes más datos.
        // Los datos son los datos sin procesar guardados por Spectrum, como los espera
        // las rutinas ROM que estamos reemplazando.
        int lowByte = stream.readUnsignedByte();
        int highByte = stream.readUnsignedByte();
        int size = highByte * 256 + lowByte;
        System.out.printf("longitud bloque: %04x\n", size);
        data = new byte[size];
        stream.readFully(data);
    }

    public byte[] getData() {
        return data;
    }

}

///////////////////////////////////////
// Gestión de un fichero de tipo TAP
class TapFile implements TapeFile {
    // Para lectura de cintas formato TAP
    private TapBlock[] currentTape;
    private int currentTapeBlock;

    // Para escritura de cintas formato TAP
    private FileOutputStream tapFileOutputStream;
    private boolean onSave = false;

    @Override
    public void open(String fileName) {
        List<TapBlock> blockList = new ArrayList<>();

        try (FileInputStream fileInputStream = new FileInputStream(fileName);
                DataInputStream stream = new DataInputStream(fileInputStream)) {

            while (stream.available() > 0) {
                TapBlock newBlock = new TapBlock(stream);
                blockList.add(newBlock);
            }

        } catch (IOException e) {
            e.printStackTrace();
        }

        currentTape = blockList.toArray(new TapBlock[0]);
        // Preparamos para leer el primer bloque
        currentTapeBlock = 0;
    }

    public TapBlock[] getBlocks() {
        return currentTape;
    }

    @Override
    public byte[] tapeLoad(int bytesToLoad) {
        TapBlock currentBlock = currentTape[currentTapeBlock++];

        return (currentBlock.getData());
    }

    @Override
    public boolean onLoad() {
        // Devuelve true o false dependiendo de si tenemos cinta cargada o no
        // No controlamos estar al final de la cinta
        if (currentTape.length > 0)
            return true;
        return false;
    }

    @Override
    public void save(String fileName) {
        // Solo abrimos el fichero y lo dejamos listo para escribir los bloques
        try {
            tapFileOutputStream = new FileOutputStream(fileName);
            onSave = true;
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void tapeSave(byte[] saveData) {
        // Datos de un bloque TAP según lo guarda el Spectrum con las rutinas de ROM
        int size = saveData.length;
        System.out.printf("longitud bloque a salvar: %04x\n", size);
        int lowByte = size & 0xFF;
        int highByte = (size >> 8) & 0xFF;
        // Escribimos en el fichero
        try {
            DataOutputStream stream = new DataOutputStream(tapFileOutputStream);
            stream.writeByte(lowByte);
            stream.writeByte(highByte);
            stream.write(saveData, 0, size);
            stream.flush();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public boolean onSave() {
        // Devuelve true o false dependiendo de si tenemos cinta en modo SAVE
        return onSave;
    }

    // Cerramos la cinta, equivalente a un EJECT, no usado de momento
    public void close() {
        onSave = false;
    }

}
