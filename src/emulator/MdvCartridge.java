///////////////////////
// MicrodriveCartridge interface
// El objetivo es gestionar la carga, lectura, salvado y creación de imágenes de cartucho de microdrive

public interface MdvCartridge extends ZXPlugInObject {
    // Variables a utilizar en la lectura y escritura de cartuchos cuando utilizamos el dato crudo (raw)
    public static final short GAP = (short) 0x0000;
    public static final short SYNC_00 = (short) 0x0100;
    public static final short SYNC_FF = (short) 0x01FF;
    public static final int DATA_BIT9 = 0x0100;  // Bit indicador de datos (1) o GAP (0)
                                                // para comparar: data & DATA_BIT9 => != 0 -> data; == 0 -> gap
                                                 // crear data raw a partir de byte:    ((DATA_BIT9 | (data & 0xFF)) & 0xFFFF)
    

    // Métodos abstractos que deben ser implementados por las subclases

    // Indicador de si tenemos los datos de un cartucho cargados. Creo que no tiene sentido
    public boolean onCartridge();

    ///////////////////////////////////////////////////
    // Inicializa cartucho con el contenido del fichero
    public void open(String fileName);

    ///////////////////////////////////////////////////
    /// Crear un cartucho en disco con el nombre del fichero fileName
    /// 
    // Argumentos
    // String filename
    // int cartridgeType: 0 -> estandar; 1 -> custom Size; 2 -> customLength
    // int cartridgeLengthOrSize: longitud (en metros enteros -> PENDIENTE DE PASAR A PULGADAS) o tamaño en KB
    // boolean formatted: Si verdadero crea cartucho formateado
    // String cartridgeName -> nombre interno del cartucho (longitud máxima 10)
    // 
    // tapeLength -> 
    // La cinta real parece que es de 200 pulgadas a 30 pulg/seg -> 138889 espacios de datos
    // Capacidad: 138889 espacios de datos -> 176 sectores (y una parte sin utilizar) -> 88 KBytes
    // En metros son 5,08 metros a 76,2 cms/seg
    // Si utilizamos como medida metros los calculos para 5 metros son:
    //  - por cada metro 27340 espacios de datos y 17,33 KBytes aprox. -> 34,65 sectores
    //  - los cartuchos tendrán 86,5 KB como máximo: 5*34,65 = 173,25 sectores => 86,5 KBytes
    // Si utilizamos pulgadas sale correcto
    //  - por cada 40 pulgadas 27778 espacios de datos y 17,6 KBytes aprox. -> 35,21 sectores
    //  - los cartuchos tendran: 200/40*35,21 = 176,05 sectores => 88 KBytes
    // Si lo real son 200 pulgadas hay que crearlos en pulgadas
    // Podemos crear cartuchos de 160, 200, 240 o 280 pulgadas en RMD o MDR
    // En metros serían 4,064 ; 5,08; 6,096 y 7,112
    // De momento solo metros y el cartucho de 5 metros le va a faltar un poco para llegar a los 88 KBytes
    // maximo en crudo estimado 200406 espacios 127 KBytes
    public void create(String fileName, int cartridgeType, int cartridgeLengthOrSize, boolean formatted, String cartridgeName);

    // Salvar el cartucho con el nombre indicado. Equivalente a un SaveAs
    // Generamos una copia del estado actual
    // No implica cambiar le nombre del fichero cargado como cartucho
    public void save(String fileName);

    // Consolidar a disco el cartucho con el nombre de fichero con el que se abrió
    public void save();

    // Leer o escribir en el cartucho con avance de la cinta un espacio de dato
    // Leemos y escribimos en crudo porque si no no podemos distinguir el dato del GAP
    // por lo tanto dataReadRaw / dataWriteRaw
    // GAP      => (short) 0x0000
    // RAW DATA => (short) (0x100 | DATA)
    public short dataReadRaw();
    public void dataWriteRaw(short data);

    // Estado de la protección de escritura
    public boolean writeProtection();

    // Cambiar estado de la protección de escritura
    // Devuelve true si se ha podido cambiar la protección, false si el formato no lo soporta
    public boolean setWriteProtection(boolean wrProtected);
    
}

