import java.io.*;
import java.nio.ByteBuffer;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;


/*
    Formato Raw Microdrive: https://github.com/chernandezba/zesarux/blob/main/src/storage/microdrive_raw.c

0       “RAWMDV” 6 bytes
6       -Version. byte. actual: 0
7       -Creator: 30 bytes. 0 del final opcional. Ejemplo “ZEsarUX 11.1-SN”
37      -Machine: para que máquina se está usando. 0 del final opcional. 20 bytes:
        “Spectrum”
        “QL”
57      19 bytes. 0 del final opcional
        -Fecha: 19 bytes. 0 del final opcional
        “DD/MM/AAAA HH:MM:SS”
76-79   Usage counter, times the microdrive has been full read (times the header position has passed position 0). Unsigned integer 32 bits, little endian
80-255  Reserved. Set to 0

After the header comes the data and then the type of all data. For example, for a 90 KB raw microdrive, here it comes:

90 KB of data: just the raw data
90 KB of type for all the data: every position of data can be: gap or data.
And also, every position can be marked as "bad position" (emulating a microdrive with sections of data that can't be written or read).
Every one of this data type is a mask of bits, currently only bits 0 and 1 are used:

Bit 0: Data or Gap. If set bit, it's a data. If not, it's a gap
Bit 1: Bad position. If set, it's a bad positiion. If not, it's a "good" position

For example if the first 5 bytes of data are: Gap, Gap, Data, Data, Data+Bad, the data types will be:

00, 00, 01, 01, 03


        Nota sobre el contenido en crudo del microdrive, no hay control de longitud del fichero: 
            longitud de los datos = (long. fichero - cabecera ) / 2
        
        Nota sobre la protección de escritura: no se contempla ese dato, es decir, no viene con el microdrive
        */


///////////////////////////////////////
// Gestión de datos para los ficheros de tipo RMD -> Raw Microdrive
class RawMicrodriveData {
    private byte[] headerData = new byte[256];
    private byte[] rawData;
    private int rawDataLength = 0;



    // Creación de bloque de cinta leyendo de fichero (LOAD)
    public RawMicrodriveData(DataInputStream stream, int dataLength) throws IOException {
        System.out.printf("longitud de datos: %d\n", dataLength);
        if (isValidRawMicrodriveFile(stream)) {
            rawData = new byte[dataLength * 2];
            rawDataLength = dataLength;
            stream.readFully(rawData);
        }
    }

    // Creación de bloque de cinta vacio (todo a GAP)
    public RawMicrodriveData(int dataLength) {
        // Un microdrive en crudo consiste en una cabecera y los datos en crudo
        // Inicializacion de cabecera a ceros
        for (int i = 0; i < 256; i++)
            headerData[i] = 0;
        // Inicialización del espacio para datos
        rawData = new byte[dataLength * 2];
        rawDataLength = dataLength;
        System.out.printf("longitud de datos: %d\n", dataLength);
        // Asignación de datos a los diferentes campos de la cabecera
        ByteBuffer headerBuffer = ByteBuffer.wrap(headerData);
        String rawmdvString = "RAWMDV";
        headerBuffer.position(0);
        headerBuffer.put(rawmdvString.getBytes());
        String creatorString = "ZXS emulator";
        headerBuffer.position(7);
        headerBuffer.put(creatorString.getBytes());
        String machineString = "Spectrum";
        headerBuffer.position(37);
        headerBuffer.put(machineString.getBytes());
        String dateString = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
        headerBuffer.position(57);
        headerBuffer.put(dateString.getBytes());
        // inicializamos los datos a GAP
        for (int i = 0; i < dataLength; i++) {
            rawData[i] = 0;
            rawData[i + dataLength] = 0;
        }

    }

    public int getData(int pos) {
        return ( (int) ( ( (rawData[rawDataLength + pos]<<8) & 0xFF00) | (rawData[pos] & 0xFF) ) );
    }

    public void setData(int pos, int data) {

        rawData[rawDataLength + pos] = (byte)((data>>8) & 0xFF);
        rawData[pos] = (byte)(data  & 0xFF);
    }

    public byte[] getRawData() {
        return rawData;
    }

    public byte[] getHeaderData() {
        return headerData;
    }

    private boolean isValidRawMicrodriveFile(DataInputStream stream) throws IOException {
/*
0       “RAWMDV” 6 bytes
6       -Version. byte. actual: 0
7       -Creator: 30 bytes. 0 del final opcional. Ejemplo “ZEsarUX 11.1-SN”
37      -Machine: para que máquina se está usando. 0 del final opcional. 20 bytes:
        “Spectrum”
        “QL”
57      19 bytes. 0 del final opcional
        -Fecha: 19 bytes. 0 del final opcional
        “DD/MM/AAAA HH:MM:SS”
76-79   Usage counter, times the microdrive has been full read (times the header position has passed position 0). Unsigned integer 32 bits, little endian
80-255  Reserved. Set to 0 */
		stream.read(headerData, 0, 256);
        String rawmdvString = new String(headerData, 0, 6);
        String creatorString = new String(headerData, 7, 30);
        String machineString = new String(headerData, 37, 20);
        String dateString = new String(headerData, 57, 19);
        System.out.printf("Microdrive file header: %s %s %s %s \n", rawmdvString, creatorString, machineString, dateString);
        return rawmdvString.equals("RAWMDV");
    }



}

///////////////////////////////////////
// Gestión de un fichero de tipo Raw Micro Drive
// Cartuchos de microdrive en formato Raw para no estar limitado a las estructura del interface1

class MdvCartridgeRMD implements MdvCartridge {
    private String microdriveFileName = "";
    private RawMicrodriveData currentCartridge = null; // No tengo claro que merezca la pensa sacar los datos 'fuera del cartucho', pero hay que hacer otras 
    // cosas antes
    private int currentCartridgeIndex = 0;
    private int currentCartridgeLength = 0;

    @Override
    public void open(String fileName) {

        //Tenemos que obtener el tamaño del fichero
        File file = new File(fileName);
        long fileLenght = file.length();
        currentCartridgeLength = (int)((fileLenght - 256 ) / 2);

        try (FileInputStream fileInputStream = new FileInputStream(fileName);
                DataInputStream stream = new DataInputStream(fileInputStream)) {

            if (stream.available() > 0) {
                // Leemos datos del microdrive
                currentCartridge = new RawMicrodriveData(stream, currentCartridgeLength);
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
        microdriveFileName = fileName;
        currentCartridgeIndex = 0;
    }

    // create
    // String filename
    // int cartridgeType: 0 -> estandar; 1 -> custom Size; 2 -> customLength
    // int cartridgeLengthOrSize: longitud (en metros enteros -> PENDIENTE DE PASAR A PULGADAS) o tamaño en KB
    // boolean formatted: Si verdadero crea cartucho formateado
    // String cartridgeName -> nombre interno del cartucho (longitud máxima 10)
    @Override
    public void create(String fileName, int cartridgeType, int cartridgeLengthOrSize, boolean formatted, String cartridgeName) {

        // Espacio de datos
        switch (cartridgeType) {
            case Constants.MDV_CART_TYPE_STD:
                // Estandar: 88 kilobytes -> 176 sectores
                //  Bytes por sector => total 789
                //      GAP cabecera = 48 bytes
                //      SYNC cabecera = 12 bytes
                //      Cabecera = 15 bytes
                //      Cabecera extra = 3 bytes (luego pasan a ser GAP)
                //      GAP datos = 68 bytes
                //      SYNC datos = 12 bytes
                //      Datos = 528 bytes
                //      Datos extra = 101 (luego pasan a ser GAP)
                // Longitud estandar RMD
                // -> 88*2 = 176 sectores -> 176*789 + 1/2 sector (395 bytes) = 139.259
                currentCartridgeLength = 177 * 789 + 788 ;//139259;
                break;
            case Constants.MDV_CART_TYPE_CUSTOM_SIZE:
                // Tamaño a medida en Kilobytes: N kilobytes -> N*2 sectores -> N*2*789 + 395 -> RMD length
                currentCartridgeLength = cartridgeLengthOrSize * 2 * 789 + 395;
                break;
            case Constants.MDV_CART_TYPE_CUSTOM_LENGTH:
                // Tamaño a medida en pulgadas
                // por cada 40 pulgadas 27778 espacios de datos y 17,6 KBytes aprox. -> 35,21 sectores
                // Numero de sectores: ENTERO(longitud / 40 * 35,21)
                currentCartridgeLength = (int)(cartridgeLengthOrSize / 40 * 35.21 * 789 + 395);
                break;
            default:
                System.out.println("MDR create: tipo de cartucho no soportado.");
        }

        currentCartridge = new RawMicrodriveData(currentCartridgeLength);

        if (formatted) {
            // Calculamos el número de sectores
            int sectorsNumber = currentCartridgeLength / 789;
            // máximo 254 sectores
            // indices de 254 a 1
            // Si queremos 100 van de 100 a 1 (inclusives)
            // límite superior 100; inferior siempre 1
            // Obtenemos el PRIMER sector que vamos a generar

            // Creamos los sectores y los copiamos sobre currentCartridge
            MdvCartridgeSector sector;
            byte[] header;
            byte[] dataBlock;
            int cartridgeIndex = 0;
            //El formateado luego no lo lee, pero puede ser porque se lio con los espacios a ceros que hay despues de los GAPs
            for (int i = sectorsNumber; i > 0; i--) {
                cartridgeIndex = (sectorsNumber - i)*789;
                sector = new MdvCartridgeSector(i, cartridgeName);

                //      GAP cabecera = 49 bytes
                for(int g=0;g<49;g++){
                    currentCartridge.setData(cartridgeIndex, 0x0000); //((short)0x0000); //GAP
                    cartridgeIndex++;
                }
                //      SYNC cabecera = 12 bytes
                for(int s=0;s<10;s++){
                    currentCartridge.setData(cartridgeIndex, 0x0100);
                    cartridgeIndex++;
                }
                for(int s=0;s<2;s++){
                    currentCartridge.setData(cartridgeIndex, 0x01FF);
                    cartridgeIndex++;
                }
                //      Cabecera = 15 bytes
                header = sector.getHeader();
                for(int h=0;h<15;h++){
                    currentCartridge.setData(cartridgeIndex, (0x0100 | (0xFF & header[h]))); // Poner marca 0x100 para dato
                    cartridgeIndex++;
                }
                //      Cabecera bytes extra = 3 bytes
                for(int hx=0;hx<3;hx++){
                    currentCartridge.setData(cartridgeIndex, 0x0100);
                    cartridgeIndex++;
                }
                //      GAP datos = 61 bytes
                for(int g=0;g<61;g++){
                    currentCartridge.setData(cartridgeIndex, 0x0000); ////((short)0x0000); //GAP
                    cartridgeIndex++;
                }
                //      SYNC datos = 12 bytes
                for(int s=0;s<10;s++){
                    currentCartridge.setData(cartridgeIndex, 0x0100);
                    cartridgeIndex++;
                }
                for(int s=0;s<2;s++){
                    currentCartridge.setData(cartridgeIndex, 0x01FF);
                    cartridgeIndex++;
                }
                //      Datos = 528 bytes
                dataBlock = sector.getDataBlock();
                for(int h=0;h<528;h++){
                    currentCartridge.setData(cartridgeIndex, (0x0100 | (0xFF & dataBlock[h]))); // Poner marca 0x100 para dato
                    cartridgeIndex++;
                }
                //      Datos bytes extra = 109
                // 80 80 D0
                currentCartridge.setData(cartridgeIndex, 0x0180);
                cartridgeIndex++;
                currentCartridge.setData(cartridgeIndex, 0x0180);
                cartridgeIndex++;
                currentCartridge.setData(cartridgeIndex, 0x01D0);
                cartridgeIndex++;
                // GAP
                currentCartridge.setData(cartridgeIndex, 0x0000);
                cartridgeIndex++;
                // FC
                for(int hx=0;hx<105;hx++){
                    currentCartridge.setData(cartridgeIndex, 0x01FC);
                    cartridgeIndex++;
                }
                // GAP
                currentCartridge.setData(cartridgeIndex, 0x0000);
                cartridgeIndex++;
            }
            // Formateamos el resto a FC
            for (int resto = cartridgeIndex; resto < currentCartridgeLength; resto++) {
                currentCartridge.setData(cartridgeIndex, 0x01FC);
                cartridgeIndex++;
            }

        }

        save(fileName);

    }


    @Override
    public short dataReadRaw() {
        int data = currentCartridge.getData(currentCartridgeIndex);

        currentCartridgeIndex++;
        if (currentCartridgeIndex >= currentCartridgeLength)
            currentCartridgeIndex = 0;
        return (short) (data & 0xFFFF);
    }

    @Override
    public void dataWriteRaw(short data) {

        currentCartridge.setData(currentCartridgeIndex, data);
        currentCartridgeIndex++;
        if (currentCartridgeIndex >= currentCartridgeLength)
            currentCartridgeIndex = 0;
    }

    @Override
    public boolean onCartridge() {
        // Devuelve true o false dependiendo de si tenemos cinta cargada o no
        // No controlamos estar al final de la cinta
        if (currentCartridge != null)
            return true;
        return false;
    }

    @Override
    public void save(String fileName) {
        // Salvamos el contenido del microdrive
        try {
            FileOutputStream fileOutputStream = new FileOutputStream(fileName);
            DataOutputStream stream = new DataOutputStream(fileOutputStream);
            stream.write(currentCartridge.getHeaderData(), 0, 256);
            stream.write(currentCartridge.getRawData(), 0, currentCartridgeLength * 2);
            stream.flush();
            stream.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void save() {
        // Salvamos el contenido del microdrive
        save(microdriveFileName);
    }

    @Override
    public boolean writeProtection() {
        return false;
    }

    @Override 
    public boolean setWriteProtection(boolean wrProtected){
        // Este formato no soporta de momento protección de cartucho
        return false;
    }

    // Métodos de ZXPluginObject
	@Override
	public String getZXClass() {
		return "MicrodriveCartridge";
	}

	@Override
	public String getZXType() {
		return "RawMicrodrive";
	}

}
