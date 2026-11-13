
///////////////////////////////////////
// Gestión de un fichero de tipo MDR
// Limitado a las estructura del interface1
// Nota: aquí voy a poder crear microdrives de tamaños menores 
// Estandar: 88 kilobytes -> 88*2 = 176 sectores -> 176*543 + 1 (WR_PROT) = 95.569 bytes
// A cartridge file contains 254 'sectors' of 543 bytes each, and a final byte flag which is non-zero is the cartridge is write protected, so 
// the total length is 137923 bytes. On the cartridge tape, after a GAP of some time the ZX Interface I writes 10 zeros and 2 FF bytes (the preamble), 
// and then a fifteen byte header-block-with-checksum. After another GAP, it writes a preamble again, with a 15-byte record-descriptor-with-checksum 
// (which has a structure very much like the header block), immediately followed by the data block of 512 bytes, and a final checksum of those 512 bytes. 
// The preamble is used by the ZX Interface I hardware to synchronise, and is not explicitly used by the software. The preamble is not saved to the microdrive file:

//     Offset Length Name    Contents
//     ------------------------------
//       0      1   HDFLAG   Value 1, to indicate header block  *See note.
//       1      1   HDNUMB   sector number (values 254 down to 1)
//       2      2            not used (and of undetermined value)
//       4     10   HDNAME   microdrive cartridge name (blank padded)
//      14      1   HDCHK    header checksum (of first 14 bytes)

//      15      1   RECFLG   - bit 0: always 0 to indicate record block
//                           - bit 1: set for the EOF block
//                           - bit 2: reset for a PRINT file
//                           - bits 3-7: not used (value 0)
                          
//      16      1   RECNUM   data block sequence number (value starts at 0)
//      17      2   RECLEN   data block length (<=512, LSB first)
//      19     10   RECNAM   filename (blank padded)
//      29      1   DESCHK   record descriptor checksum (of previous 14 bytes)
//      30    512            data block
//     542      1   DCHK     data block checksum (of all 512 bytes of data
//                           block, even when not all bytes are used)
//     ---------
//     254 times
// Hay un byte final que indica si tiene puesta la protección contra escritura


import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Arrays;


class MdvCartridgeMDR implements MdvCartridge {

    private byte[] mdrData;
    private int mdrDataLength = 0; // Sin incluir el byte de wr_prot
    private boolean fileWrProtByte; // Flag para indicar si el fichero tiene o no "protecction byte"
    private byte writeProtectionByte;


    // Datos extra no soportados en formato MDR
    private IntList[] extraHeaderData;
    private IntList[] extraDataBlockData;
    private int[][] extraDataMark;
    private boolean extraDataWriting = false;

    private String microdriveFileName = "";
    private int cartridgeIndex = 0;     // Indice para avanzar en el cartucho físico
    // Gestión de cartucho sin formatear (se leerá siempre GAP)
    private boolean cartridgeFormatted = false;


    // Mejor con:
    // un array bidimensional que me indique los límites y que hacer entre esos límites (GAP -> 1 ,SYNC_00 -> 2, SYNC_FF -> 3, DATA -> 4)
    // un índice de sector de 0 a ... que incluya los GAPS
    // private int[][] mdrSectorStructure = new int [10][2];
    // Tengo que diferencias SYNC header de SYNC data porque luego en escritura escribo en uno u otro
    // Status
    private static final int HEADER_GAP                         = 1;          
    private static final int HEADER_SYNC_00                     = 2;      
    private static final int HEADER_SYNC_FF                     = 3;      
    private static final int HEADER_DATA                        = 4;         
    private static final int HEADER_EXTRA_DATA_OR_DATABLOCK_GAP = 5;        // La numeracion tiene que ir de 1 en 1 por el truco del index 
    private static final int DATABLOCK_GAP                      = 6;       
    private static final int DATABLOCK_SYNC_00                  = 7;  
    private static final int DATABLOCK_SYNC_FF                  = 8;  
    private static final int DATABLOCK_DATA                     = 9;       
    private static final int DATABLOCK_EXTRA_DATA_OR_HEADER_GAP = 10; 
    // Data Type (para lectura)
    private static final int GAP = 1;
    private static final int SYNC_00 = 2;
    private static final int SYNC_FF = 3;
    private static final int DATA = 4;
    private static final int EXTRA_DATA_OR_GAP = 5;
    // {Start, End, DataType, Status}
    private int[][] mdrSectorStructure = {  {0,    46, GAP,     HEADER_GAP},        // GAP
                                            {47,   56, SYNC_00, HEADER_SYNC_00},    // SYNC_00
                                            {57,   58, SYNC_FF, HEADER_SYNC_FF},    // SYNC_FF
                                            {59,   73, DATA,    HEADER_DATA},       // DATA (header sector)
                                            {74,   74, EXTRA_DATA_OR_GAP,     HEADER_EXTRA_DATA_OR_DATABLOCK_GAP},       // EXTRA DATA (header sector) OR GAP
                                            {75,  143, GAP,     DATABLOCK_GAP},     // GAP
                                            {142, 151, SYNC_00, DATABLOCK_SYNC_00}, // SYNC_00
                                            {152, 153, SYNC_FF, DATABLOCK_SYNC_FF}, // SYNC_FF
                                            {154, 681, DATA,    DATABLOCK_DATA},   // DATA (data sector)
                                            {682, 682, EXTRA_DATA_OR_GAP,     DATABLOCK_EXTRA_DATA_OR_HEADER_GAP}};        // EXTRA DATA (data sector) OR GAP
    private int mdrSectorIndex = 0;     // Indice para avanzar en el sector virtual, inicialmente 0 (GAP, HEADER_GAP)
    private int status = 0;             // Estado del sector virtual
    private int pre_status = 0;

    // Para control de escritura en sectores
    private int syncZeroesCount = 0;
    private int syncFFsCount = 0;
    private int gapCount = 0;






    @Override
    public void open(String fileName) {

        //Tenemos que obtener el tamaño del fichero
        File file = new File(fileName);
        long fileLength = file.length();
        System.out.printf("longitud de datos: %d\n", fileLength);
        // fileLength debería ser divisible por 254
        // ... continuará
        if (fileLength%543 == 1) {
            // Tiene marca de WR_PROT
            fileWrProtByte = true;
            mdrDataLength = (int)fileLength - 1;
        } else if (fileLength%543 == 0) {
            // Sin marca de WR_PROT pero longitud válida
            fileWrProtByte = false;
            mdrDataLength = (int)fileLength;
        }


        try (FileInputStream fileInputStream = new FileInputStream(fileName);
                DataInputStream stream = new DataInputStream(fileInputStream)) {

            if (stream.available() > 0) {
                // Leemos datos del microdrive
                mdrData = new byte[mdrDataLength];
                stream.read(mdrData, 0, mdrDataLength);
                if (fileWrProtByte) {
                    writeProtectionByte = stream.readByte();
                } else {
                    writeProtectionByte = 0;
                }
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
        microdriveFileName = fileName;
        cartridgeIndex = 0;
        // Si el cartucho está vacío (todo a cero) activamos el indicador de no formateado
        cartridgeFormatted = false;
        for (int i = 0; i < mdrDataLength; i++) {
            if (mdrData[i] != 0) cartridgeFormatted = true;
        }

        // Creamos las estructura que van a permitir el formateo
        int nSectors = mdrDataLength / 543;
        extraDataMark = new int[nSectors][2];
        extraHeaderData = new IntList[nSectors];
        extraDataBlockData = new IntList[nSectors];
        for (int i = 0 ; i < nSectors; i++){
            extraHeaderData[i] = new IntList(3);
            extraDataBlockData[i] = new IntList(15); //Las pruebas indican 101 !!!! Eso daría un header GAP bastante más grande
            extraDataMark[i][0] = 0; // Marca de datos extra en la cabecera
            extraDataMark[i][1] = 0; // Marca de datos extra en el bloque de datos
        }

    }


    // create
    // String filename
    // int cartridgeType: 0 -> estandar; 1 -> custom Size; 2 -> customLength
    // int cartridgeLengthOrSize: longitud (en metros enteros -> PENDIENTE DE PASAR A PULGADAS) o tamaño en KB
    // boolean formatted: Si verdadero crea cartucho formateado
    // String cartridgeName -> nombre interno del cartucho (longitud máxima 10)
    @Override
    public void create(String fileName, int cartridgeType, int cartridgeLengthOrSize, boolean formatted, String cartridgeName) {
    //public void create(String fileName, int tapeLength) {

        // Los cartuchos se crean desprotegidos y con byte de WR_PROT
        // El byte de WR_PROT no lo almacenamos en el array porque no siempre va a existir
        writeProtectionByte = 0; // WR_PROT = false
        fileWrProtByte = true; // Si tiene byte de proteccion

        int nSectors = 0;
        switch (cartridgeType) {
            case Constants.MDV_CART_TYPE_STD:
                // Estandar: 88 kilobytes -> 88*2 = 176 sectores -> 176*543 = 95.568 bytes
                nSectors = 176;
                break;
            case Constants.MDV_CART_TYPE_CUSTOM_SIZE:
                // Tamaño a medida en Kilobytes: N kilobytes -> N*2 sectores -> N*2*543 bytes
                nSectors = cartridgeLengthOrSize * 2;
                break;
            case Constants.MDV_CART_TYPE_CUSTOM_LENGTH:
                // Tamaño a medida en pulgadas
                // por cada 40 pulgadas 27778 espacios de datos y 17,6 KBytes aprox. -> 35,21 sectores
                // Numero de sectores: ENTERO(longitud / 40 * 35,21)
                nSectors = (int)(cartridgeLengthOrSize / 40 * 35.21);
                break;
            default:
                System.out.println("MDR create: tipo de cartucho no soportado.");
        }
        System.out.printf("MDR create: sectores %d. ", nSectors);
        mdrDataLength = nSectors * 543;
        mdrData = new byte[mdrDataLength];

        if (formatted) {
            // Calculamos el número de sectores
            //int sectorsNumber = mdrDataLength / 543;
            // máximo 254 sectores
            // indices de 254 a 1 (se graban de mayor a menor)
            // Si queremos 100 van de 100 a 1 (inclusives)
            // límite superior -> numero sectores
            // int sectorIndexLowerBound = 254 - sectorsNumber;
            // Creamos los sectores y los copiamos sobre mdrData
            MdvCartridgeSector sector;
            byte[] sectorData;
            for (int i = nSectors; i > 0; i--) {
                sector = new MdvCartridgeSector(i, cartridgeName);
                sectorData = sector.getSector();
                System.arraycopy(sectorData, 0, mdrData, (nSectors - i) * 543, 543);
            }
            
        } else {
            // inicializamos los datos a 0x00
            for (int i = 0; i < mdrDataLength; i++) {
                mdrData[i] = 0;
            }
        }

        save(fileName);

    }


    @Override
    public short dataReadRaw() {
        short data = (short)0x3F3F; // Indicativo de error ????

        // Si el cartucho no está formateado siempre será GAP
        // JAC esto es demasiado sencillo, no puede ser así
        if (!cartridgeFormatted) {
            return MdvCartridge.GAP;
        }
        
        int elementTypeToGet = 0;
        for(int idx = 0; idx < DATABLOCK_EXTRA_DATA_OR_HEADER_GAP && elementTypeToGet == 0; idx++){
            if (mdrSectorIndex <= mdrSectorStructure[idx][1]){
                elementTypeToGet = mdrSectorStructure[idx][2]; //Espera que me lo pienso mejor, ¿es el comienzo del espacio o el final? lo logico es el final
            }
        };
        switch (elementTypeToGet) {
            case GAP: 
                data = MdvCartridge.GAP;
                break;
            case SYNC_00:
                data = MdvCartridge.SYNC_00;
                break;
            case SYNC_FF:
                data = MdvCartridge.SYNC_FF;
                break;
            case DATA: //DATA --> puede ser normal o DATA EXTENDED como en el formateo
                data = (short)( (mdrData[cartridgeIndex] & 0xFFFF) | MdvCartridge.DATA_BIT9);
                cartridgeIndex++;
                if (cartridgeIndex >= mdrDataLength)
                    cartridgeIndex = 0;
                break;
            case EXTRA_DATA_OR_GAP:
                int currentSector = cartridgeIndex / 543;
                // Por defecto GAP hasta que se examinen las estructuras extraData*
                data = MdvCartridge.GAP;
                // Cabecera o bloque de datos
                // int currentSectorIndex = cartridgeIndex % 543;
                // 0 -> vamos a leer cabecera, serían datos extra del bloque de datos
                // 15 -> vamos a leer bloque de datos, serían datos extra de la cabecera
                // Tambien podemos utilizar mdrSectorIndex
                // 0 -> bloque de datos 75 -> cabecera
                if (mdrSectorIndex == mdrSectorStructure[DATABLOCK_EXTRA_DATA_OR_HEADER_GAP - 1][1] &&
                            extraDataMark[currentSector][1] != 0) {
                    // Bloque de datos
                    data = (short)((MdvCartridge.DATA_BIT9 | extraDataBlockData[currentSector].get()) & 0xffff);
                    // Verificamos el índice del último leido
                    if (extraDataBlockData[currentSector].getLastReadIndex() < (extraDataMark[currentSector][1] - 1)) {
                        //Tenemos que seguir aquí
                        mdrSectorIndex--;
                    } else {
                        // Hemos acabado, reseteamos el lector de datos
                        extraDataBlockData[currentSector].rewind();
                    }
                } else if (mdrSectorIndex == mdrSectorStructure[HEADER_EXTRA_DATA_OR_DATABLOCK_GAP - 1][1] &&
                            extraDataMark[currentSector][0] != 0) {
                    // Cabecera
                    data = (short)((MdvCartridge.DATA_BIT9 | extraHeaderData[currentSector].get()) & 0xffff);
                    // Verificamos el índice del último leido
                    if (extraHeaderData[currentSector].getLastReadIndex() < (extraDataMark[currentSector][0] - 1)) {
                        //Tenemos que seguir aquí
                        mdrSectorIndex--;
                    } else {
                        // Hemos acabado, reseteamos el lector de datos
                        extraHeaderData[currentSector].rewind();
                    }
                }
                break;
        }
        mdrSectorIndex++;
        if (mdrSectorIndex > mdrSectorStructure[DATABLOCK_EXTRA_DATA_OR_HEADER_GAP - 1][1])
            mdrSectorIndex = 0;
        // Actualizamos el status
        status = 0;
        for(int idx = 0; idx < DATABLOCK_EXTRA_DATA_OR_HEADER_GAP && status == 0; idx++){
            if (mdrSectorIndex <= mdrSectorStructure[idx][1]){
                status = mdrSectorStructure[idx][3];
            }
        };

        return data;


    }


 
    @Override
    public void dataWriteRaw(short data) {
        // Aquí hay que darle inteligencia: tiene que ignorar los GAP y los SYNC
        // A la hora de escribir también tiene que saber si estamos en HEADER o DATA porque escribe datos extras
        // tanto al final del header como del data
        // El cartridgeIndex me dice si estamos en Header o Data
        // cartridgeIndex % xxxx <= 15 Header -> headerWriting; headerCount
        // cartridgeIndex % xxxx > 15 Data -> dataWriting; dataCount
        // Se activará en el SYNC
        // Lo anterior no funciona al formatear porque "tira" la cabecera y los datos cuando le da la gana después de leer
        // Solo nos queda el bit 0 del primer byte: 1 -> header; 0 -> data
        // En el caso de la escritura puede haber varios "no entiendo lo que escribes"
        int currentSector = 0;

        int value = data & 0xFFFF;


        // Gestión de cartucho en blanco
        // Si no formateado y estamos escribiendo primero tenemos que evaluar el status al que debemos cambiar:
        // el cartridgeIndex y el mdrSectorIndex no avanza cuando se lee de una cinta sin formato, tiene sentido que al escribir tampoco avance
        // luego estaríamos siempre sobre el area de cabecera
        // Si estamos grabando GAP nos quedamos como estamos, sería como un HEADER_GAP
        // Si estamos grabando SYNC también nos quedamos como estamos, sería como HEADER_SYNC_00 o HEADER_SYNC_FF
        // Si estamos grabando el primer dato ahí si salimos del format (la cinta al menos dará un byte al leerla)
        // Y si estamos en un pre_status == HEADER_SYNC_FF saltariamos a:
        //          -> status = HEADER_DATA
        //          -> cartridgeIndex = 0 (empezamos a escribir el primer byte)
        //          -> mdrSectorIndex = 60 (indice del primer byte de HEADER_DATA)
        if(!cartridgeFormatted) {
            //cartridgeFormatted = (status==0? false: true);
            if (value == 0x0000) {
                // Es un GAP nos quedamos como estamos
                return;
            }
            // Si estamos aquí es un dato, vamos a ver como vamos

            // De momento usamos una variable diferente, pre_status
            if (pre_status == 0) {
                // Es data y empezamos por el principio
                pre_status = HEADER_SYNC_00;
            }
            switch(pre_status) {

                case HEADER_SYNC_00:
                    if (value == 0x0100) {
                        // Si seguimos en SYNC nos vale
                        syncZeroesCount++;
                        //nextMdrSectorIndex(HEADER_SYNC_00); no aplica aqui y ahora
                    } 
                    else if (value == 0x01FF && syncZeroesCount >= 6) {
                        pre_status = HEADER_SYNC_FF;
                        syncFFsCount = 1;
                        // nextMdrSectorIndex(HEADER_SYNC_FF);no aplica aqui y ahora
                    } else {
                        // SYNC fallido, reiniciamos
                        syncZeroesCount = 0;
                        // mdrSectorIndex = mdrSectorStructure[HEADER_SYNC_00 - 1][0]; no aplica aquí y ahora
                    }
                    return;
                    //break;
                case HEADER_SYNC_FF:
                    if (value == 0x01FF && syncFFsCount == 1) {
                        // Damos paso libre al DATA
                        pre_status = HEADER_DATA;
                        syncZeroesCount = 0;
                        syncFFsCount = 0;
                        cartridgeIndex = 0;

                    } else {
                        // SYNC fallido, reiniciamos y nos vamos al principio
                        pre_status = 0;
                        syncZeroesCount = 0;
                        syncFFsCount = 0;
                        // mdrSectorIndex = mdrSectorStructure[HEADER_SYNC_00 - 1][0];  no aplica aquí y ahora
                    }
                    return;
                    //break;
                case HEADER_DATA:
                    if ((value & 0x100) == 0) { 
                        // Si es un GAP, sería un HEADER_DATA fallido, reiniciamos y nos vamos al principio
                        pre_status = 0;
                        syncZeroesCount = 0;
                        syncFFsCount = 0;
                        return;
                    } else {
                        //Al fin, un dato, el que sea, vamos a procesarlo
                        pre_status = 0;
                        cartridgeFormatted = true;
                        // mdrSectorIndex = 60 (indice del primer byte de HEADER_DATA)
                        mdrSectorIndex = mdrSectorStructure[HEADER_DATA - 1][0];
                        status = HEADER_DATA;
                        // Esta es la única opción en la que no hacemos return
                    }
                }
        }


        switch(status) {

            case HEADER_GAP:
                // Despues de un GAP podemos pasar a SYNC despues del primer GAP, cualquier otro data se ignora
                if (value == 0x0000) {
                    gapCount = 1;
                    nextMdrSectorIndex(HEADER_GAP);
                } else if (value == 0x0100 && gapCount > 0) {
                    //Esto es un comienzo SYNC
                    status = HEADER_SYNC_00;
                    syncZeroesCount = 1;
                    gapCount = 0;
                    nextMdrSectorIndex(HEADER_SYNC_00);
                }
                break;
            case HEADER_SYNC_00:
                if (value == 0x0100) {
                    // Si seguimos en SYNC nos vale
                    syncZeroesCount++;
                    nextMdrSectorIndex(HEADER_SYNC_00);
                } 
                else if (value == 0x01FF && syncZeroesCount >= 6) {
                    status = HEADER_SYNC_FF;
                    syncFFsCount = 1;
                    nextMdrSectorIndex(HEADER_SYNC_FF);
                } else {
                    // SYNC fallido, reiniciamos y empezamos por HEADER_GAP
                    status = HEADER_GAP;
                    syncZeroesCount = 0;
                    mdrSectorIndex = mdrSectorStructure[HEADER_SYNC_00 - 1][0];
                }
                break;
            case HEADER_SYNC_FF:
                if (value == 0x01FF && syncFFsCount == 1) {
                    // Damos paso libre al DATA
                    status = HEADER_DATA;
                    syncZeroesCount = 0;
                    syncFFsCount = 0;
                    nextMdrSectorIndex(HEADER_DATA);
                } else {
                    // SYNC fallido, reiniciamos y empezamos por HEADER_GAP
                    status = HEADER_GAP;
                    syncZeroesCount = 0;
                    syncFFsCount = 0;
                    mdrSectorIndex = mdrSectorStructure[HEADER_SYNC_00 - 1][0];
                }
                break;
            case HEADER_DATA:
                if ((value & 0x100) == 0) { 
                    // Estamos en header y recibimos un GAP ¿que hacemos?
                    // Equivale a machacar un sector, pero el MDR no lo soporta
                    // Lo convertimos a cero y tiramos millas
                    value = 0x100;
                }
                // A partir de aquí, todo es data
                // Verificamos que seguimos en la cabecera, si no se obvia el dato
                if ( ( cartridgeIndex % 543) < 15) {
                    mdrData[cartridgeIndex] = (byte) (value & 0xFF);
                    cartridgeIndex++;
                    if (cartridgeIndex >= mdrDataLength) //eSTO NO deberia ocurrir aqui nunca
                        cartridgeIndex = 0;
                    nextMdrSectorIndex(HEADER_DATA);
                } 
                if ( ( cartridgeIndex % 543) == 15) {
                    //No leemos ese dato pero tenemos que indicar quien lo va a procesar, asignamos status y mdrSectorIndex
                    status = HEADER_EXTRA_DATA_OR_DATABLOCK_GAP;
                    mdrSectorIndex = mdrSectorStructure[HEADER_EXTRA_DATA_OR_DATABLOCK_GAP - 1][0];
                }
                break;

            case HEADER_EXTRA_DATA_OR_DATABLOCK_GAP:
                currentSector = cartridgeIndex / 543;
                if (value == 0x0000 && !extraDataWriting) {
                    // Es un GAP podemos pasar al GAP y no se está grabando nada extra
                    status = DATABLOCK_GAP;
                    nextMdrSectorIndex(DATABLOCK_GAP);
                    // Neutralizamos un posible dato extra de anteriores escrituras
                    extraDataMark[currentSector][0] = 0;
                    extraHeaderData[currentSector].clear();
                } else if (value == 0x0000 && extraDataWriting) {
                    // Es un GAP podemos pasar al GAP y pero se está grabando algo extra, mantenemos las marcas
                    status = DATABLOCK_GAP;
                    nextMdrSectorIndex(DATABLOCK_GAP);
                    // Finalizamos la escritura de datos extra
                    extraDataWriting = false;
                    //System.out.printf("FIN HEADER_EXTRA_DATA_OR_DATABLOCK_GAP Sector fisico:%3d Sector logico:%2x Mark H:%3d B:%3d EHDl:%3d EDBDl:%3d \n"
                    //    ,currentSector, mdrData[currentSector*543+1], extraDataMark[currentSector][0], extraDataMark[currentSector][1], extraHeaderData[currentSector].getHighestIndex(), extraDataBlockData[currentSector].getHighestIndex() );
                } else {
                    // Es un dato, luego es extra
                    //mdrSectorIndex no avanza
                    // Verificamos si es el primer dato extra
                    if (!extraDataWriting) {
                        //  neutralizamos datos extras de anteriores escrituras
                        extraDataMark[currentSector][0] = 0;
                        extraHeaderData[currentSector].clear();
                        // indicamos que estamos grabando datos extra
                        extraDataWriting = true;
                    }
                    // Grabamos los datos donde toque
                    extraHeaderData[currentSector].set(extraDataMark[currentSector][0], value & 0xFF);
                    extraDataMark[currentSector][0] = extraDataMark[currentSector][0] + 1;
                }

            case DATABLOCK_GAP:
                // Despues de un GAP podemos pasar a SYNC despues del primer GAP, cualquier otro data se ignora
                if (value == 0x0000) {
                     gapCount = 1;
                     nextMdrSectorIndex(DATABLOCK_GAP);
                } else if (value == 0x0100 && gapCount > 0) {
                    //Esto es un comienzo SYNC
                    status = DATABLOCK_SYNC_00;
                    mdrSectorIndex = mdrSectorStructure[4][0];
                    syncZeroesCount = 1;
                    gapCount = 0;
                    nextMdrSectorIndex(DATABLOCK_SYNC_00);
                }
                // Cualquier otra cosa no hacemos nada, sea GAP o data
                break;
            case DATABLOCK_SYNC_00:
                if (value == 0x0100) {
                    // Si seguimos en SYNC nos vale
                    syncZeroesCount++;
                    nextMdrSectorIndex(DATABLOCK_SYNC_00);
                } 
                else if (value == 0x01FF && syncZeroesCount >= 6) {
                    status = DATABLOCK_SYNC_FF;
                    syncFFsCount = 1;
                    nextMdrSectorIndex(DATABLOCK_SYNC_FF);
                } else {
                    // SYNC fallido, reiniciamos y empezamos por DATABLOCK_GAP
                    status = DATABLOCK_GAP;
                    syncZeroesCount = 0;
                    mdrSectorIndex = mdrSectorStructure[DATABLOCK_SYNC_00 - 1][0];
                }
                break;
            case DATABLOCK_SYNC_FF:
                if (value == 0x01FF && syncFFsCount == 1) {
                    // Damos paso libre al DATA
                    status = DATABLOCK_DATA;
                    syncZeroesCount = 0;
                    syncFFsCount = 0;
                    nextMdrSectorIndex(DATABLOCK_DATA);
                } else {
                    // SYNC fallido, reiniciamos y empezamos por DATABLOCK_GAP
                    status = DATABLOCK_GAP;
                    syncZeroesCount = 0;
                    syncFFsCount = 0;
                    mdrSectorIndex = mdrSectorStructure[DATABLOCK_SYNC_00 - 1][0];
                }
                break;
            case DATABLOCK_DATA:
                if ((value & 0x100) == 0) { 
                    // Estamos en header y recibimos un GAP ¿que hacemos?
                    // Equivale a machacar un sector, pero el MDR no lo soporta
                    // Lo convertimos a cero y tiramos millas
                    value = 0x100;
                }
                // A partir de aquí, todo es data
                // Verificamos que seguimos en el bloque de datos, si no se obvia el dato
                mdrData[cartridgeIndex] = (byte) (value & 0xFF);
                cartridgeIndex++;
                nextMdrSectorIndex(DATABLOCK_DATA);
                if (cartridgeIndex >= mdrDataLength) 
                    cartridgeIndex = 0;
                if ( ( cartridgeIndex % 543) == 0) {
                    // Ya hemos escrito todo el bloque de datos, lo siguiente es el HEADER_GAP
                    status = DATABLOCK_EXTRA_DATA_OR_HEADER_GAP;
                    mdrSectorIndex = mdrSectorStructure[DATABLOCK_EXTRA_DATA_OR_HEADER_GAP - 1][0];
                }
                break;
            case DATABLOCK_EXTRA_DATA_OR_HEADER_GAP:
                currentSector = cartridgeIndex / 543;
                // Recalculamos el numero del sector en curso porque el indice ya está en el siguiente sector
                currentSector--;
                if (currentSector == -1) currentSector = ( mdrDataLength / 543 ) - 1;
                if (value == 0x0000 && !extraDataWriting) {
                    // Es un GAP podemos pasar al GAP y no se está grabando nada extra
                    status = HEADER_GAP;
                    nextMdrSectorIndex(HEADER_GAP);
                    // Neutralizamos un dato extra de anteriores escrituras
                    extraDataMark[currentSector][1] = 0;
                    extraDataBlockData[currentSector].clear();
                } else if (value == 0x0000 && extraDataWriting) {
                    // Es un GAP podemos pasar al GAP y pero se está grabando algo extra, mantenemos las marcas
                    status = HEADER_GAP;
                    nextMdrSectorIndex(HEADER_GAP);
                    // Finalizamos la escritura de datos extra
                    extraDataWriting = false;
                    //System.out.printf("FIN DATABLOCK_EXTRA_DATA_OR_HEADER_GAP Sector fisico:%3d Sector logico:%2x Mark H:%3d B:%3d EHDl:%3d EDBDl:%3d \n"
                    //    ,currentSector, mdrData[currentSector*543+1], extraDataMark[currentSector][0], extraDataMark[currentSector][1], extraHeaderData[currentSector].getHighestIndex(), extraDataBlockData[currentSector].getHighestIndex() );
                } else {
                    // Es un dato, luego es extra
                    //mdrSectorIndex no avanza
                    // Hay que indicar que estamos grabando datos extra
                    if (!extraDataWriting) {
                        //  neutralizamos datos extras de anteriores escrituras
                        extraDataMark[currentSector][1] = 0;
                        extraDataBlockData[currentSector].clear();
                        // indicamos que estamos grabando datos extra
                        extraDataWriting = true;
                    }
                    // Grabamos los datos donde toque
                    extraDataBlockData[currentSector].set(extraDataMark[currentSector][1], value & 0xFF);
                    extraDataMark[currentSector][1] = extraDataMark[currentSector][1] + 1;
                }
            default:

        }


     }

    // Metodo auxiliar dataWriteRaw
    private void nextMdrSectorIndex(int currentStatus) {
        // Indice del array: currentStatus - 1
        // Esta operación no vale para los EXTRA_*
        int arrayIndex = currentStatus - 1;
        mdrSectorIndex = (mdrSectorIndex < mdrSectorStructure[arrayIndex][1]? mdrSectorIndex + 1: mdrSectorStructure[arrayIndex][1]);
    }

    @Override
    public boolean onCartridge() {
        // Devuelve true o false dependiendo de si tenemos cinta cargada o no
        // ¿Tiene sentido esto en el caso de los cartuchos? bueno, igual sí
        //if (currentCartridge != null)
            return true;
        //return false;
    }

    @Override
    public void save(String fileName) {
        // Salvamos el contenido del microdrive
        System.out.printf("save " + fileName);
        try {
            FileOutputStream fileOutputStream = new FileOutputStream(fileName);
            DataOutputStream stream = new DataOutputStream(fileOutputStream);
            stream.write(mdrData, 0, mdrDataLength);
            // Byte de WR_PROT
            if (fileWrProtByte) {
                // Escribimos el byte al final
                stream.writeByte(writeProtectionByte & 0xff);
            }
            stream.flush();
            stream.close();
        } catch (IOException e) {
            e.printStackTrace();
        }

        //JAC volcado de contenido de estructura extras
        // int nSectors = mdrDataLength /543; // Esto ya debe ser como el data length
        // if (extraDataMark != null) {
        //     for (int i = 0 ; i < nSectors; i++){
        //         System.out.printf("Sector fisico:%3d Sector logico:%2x Mark H:%3d B:%3d EHDl:%3d EDBDl:%3d \n",i, mdrData[i*543+1], extraDataMark[i][0], extraDataMark[i][1], extraHeaderData[i].getHighestIndex(), extraDataBlockData[i].getHighestIndex() );
        //     }
        // }


    }

    @Override
    public void save() {
        // Salvamos el contenido del microdrive
        save(microdriveFileName);
    }


    @Override
    public boolean writeProtection() {
        if (writeProtectionByte != 0) {
            return true;
        } else {
            return false;
        }
    }

    @Override 
    public boolean setWriteProtection(boolean wrProtected){
        // Indicamos que si tiene byte de protección
        fileWrProtByte = true;
        // Asignamos el byte de protección según se indique
        if (wrProtected) {
            writeProtectionByte = (byte) 0xFF;
        } else {
            writeProtectionByte = (byte) 0x0;
        }
        return true;
    }

    // Métodos de ZXPluginObject
	@Override
	public String getZXClass() {
		return "MicrodriveCartridge";
	}

	@Override
	public String getZXType() {
		return "MDRMicrodrive";
	}

}


// Clases auxiliares

// Específica, hay que darle un repaso final
// Me falta un reset, aunque creo que no lo necesita
class IntList {

    /** Tamaño del bloque de crecimiento */
    private final int blockSize;

    /** Array de datos */
    private int[] data;

    /** Índice más alto utilizado (-1 = vacío) */
    private int highestIndex = -1;

    /** Índice utilizado por la lectura secuencial */
    private int readIndex = 0;

    /**
     * Constructor.
     *
     * @param blockSize tamaño del bloque de crecimiento.
     */
    public IntList(int blockSize) {
        if (blockSize <= 0) {
            throw new IllegalArgumentException("El tamaño del bloque debe ser mayor que cero.");
        }

        this.blockSize = blockSize;
    }

    /**
     * Asigna un valor.
     */
    public void set(int index, int value) {

        if (index < 0) {
            throw new IndexOutOfBoundsException();
        }

        ensureCapacity(index);

        data[index] = value;

        if (index > highestIndex) {
            highestIndex = index;
        }
    }

    /**
     * Obtiene un valor.
     */
    public int get(int index) {

        if (index < 0 || index > highestIndex) {
            throw new IndexOutOfBoundsException();
        }

        return data[index];
    }

    /**
     * Lee el siguiente elemento.
     *
     * @return siguiente valor.
     * @throws IndexOutOfBoundsException si no quedan más elementos.
     */
    public int get() {

        if (readIndex > highestIndex) {
            throw new IndexOutOfBoundsException("No quedan más elementos.");
        }

        return data[readIndex++];
    }
    
    /**
     * Índice más alto utilizado.
     */
    public int getHighestIndex() {
        return highestIndex;
    }

    /**
     * Devuelve el índice del último elemento leído mediante get().
     *
     * @return índice del último elemento leído o -1 si aún no se ha leído ninguno.
     */
    public int getLastReadIndex() {
        return readIndex - 1;
    }

    /**
     * Invalida todos los elementos.
     */
    public void clear() {
        highestIndex = -1;
        readIndex = 0;
    }

    /**
     * Capacidad actual.
     */
    public int capacity() {
        return data == null ? 0 : data.length;
    }

    /**
     * Garantiza que exista espacio suficiente.
     */
    private void ensureCapacity(int index) {

        if (data == null) {

            int blocks = (index / blockSize) + 1;
            data = new int[blocks * blockSize];
            return;
        }

        if (index >= data.length) {

            int blocks = (index / blockSize) + 1;
            int newSize = blocks * blockSize;

            data = Arrays.copyOf(data, newSize);
        }
    }

    /**
     * Reinicia la lectura secuencial.
     */
    public void rewind() {
        readIndex = 0;
    }

}