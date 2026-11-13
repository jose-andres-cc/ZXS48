// Clase que emula una unidad lectora/escritora de ZX Microdrive
// Se conecta al ZX Interface 1
// En la unidad es donde se insertan y extraen los cartuchos de microdrive
// Las unidades se conectan entre sí en un bus serie: todas las operaciones se transmiten al siguiente microdrive de la cadena

// Microdrive control signals
//
//Signal Function IC Pin No.
// ERASE Control of erase current to microdrive.
// R/W Instructs microdrive to either read or write.
// COMMS OUT Microdrive selection. Also selects NET/RS232 when microdrive not in use.
// COMMS CLK Microdrive clock.
// WR PROT Input which informs IC1 of the status of the write protect switch on the selected
//microdrive.
// DATA 1 Data to/from microdrive track number 1.
// DATA 2 Data to/from microdrive track number 2.

// Métodos de clase Microdrive
// Leemos en crudo: DATA1+DATA2+NO_DATA(GAP) dataReadRaw ( short )
// Escribimos en crudo: DATA1+DATA2+NO_DATA(GAP) dataWriteRaw ( short )
// Señades de control escribir: .... -> controlWrite
// Señal de control leer: WR PROT -> controlRead
//
// Importante: al microdrive NO le llega señal de reloj, no puede contar estados

public class ZXMicrodrive {

    // Almacen estático de los cartuchos cargados
    private static MdvCartridge[] mdvCartridgeArray = new MdvCartridge[8];

    private ZXMicrodrive nextMicrodrive = null;   // Siguiente microdrive en la cadena de microdrives
    private boolean motorStatus = false;        // Estado del motor del microdrive
    private boolean writeProtStatus = false;    // Estado por defecto de protección del cartucho de microdrive insertado. Protección por software
    private byte commsClockFlipFlop = 1;
    private String label = "";
    private int index;
    private MdvCartridge microdriveCartridge = null;     // Gestión del cartucho de microdrive
    private boolean saveToCartridge = false;    // Gestión de la operación de salvar a cartucho


    public ZXMicrodrive (ZXMicrodrive nextMdv, int index) {
        if(nextMdv != null) {
            this.nextMicrodrive = nextMdv;
        }
        this.label = "microdrive" + String.valueOf(index + 1);
        this.index = index;
        if (mdvCartridgeArray[index] != null) {
            microdriveCartridge = mdvCartridgeArray[index];
        }
    }

    // Escribir señal de control
    // boolean erase => true estamos borrando
    // boolean write => true estamos en escritura, false en lectura
    // byte commsClock => valores 0 o 1; la transición de 1 a 0 carga CommsData
    // boolean commsData => true activar motor; false parar motor
    // Devuelve:
    // 0 -> el motor está parado en todos los microdrives
    // 1 -> el motor ha sido arrancado en algún microdrive
    // 2 -> el motor ya está arrancado en algún microdrive
    //
    // Nota: erase y write luego no se utilizan para nada, el control lo hace el interface1
    public int controlWrite(boolean erase, boolean write, byte commsClock, boolean commsData) {
        // Transferencia de los datos de control a lo largo de la cadena de microdrives
        // Transferimos el estado actual del motor al siguiente microdrive
        int returnMotorStatus = 0; // estado motor de este microdrive
        int returnedMotorStatus = 0; // estado motor devuelto en la cadena de microdrives
        if (nextMicrodrive!= null)
            returnedMotorStatus = nextMicrodrive.controlWrite(erase, write, commsClock, motorStatus);

        // commsClock -> byte
        // commsData boolean lógica positiva
        // Escritura en puerto de control			
        // 	Si Comms Clock == 0 && commsClockFlipFlop == 1 transición de estado de motor
         if (commsClock == 0 && commsClockFlipFlop == 1) {
            if (motorStatus == commsData) {
                //En este caso sería o un 0 -> motor parado o un 2 -> motor iniciado
                returnMotorStatus = (motorStatus ? 2 : 0);
            }
            else {
                motorStatus = commsData;
                //Estamos arrancando el motor (1) o parándolo (0)
                returnMotorStatus = (motorStatus ? 1 : 0);
            }
        } else {
            // Si no hay transición devolvemos el estado del motor
            returnMotorStatus = (motorStatus ? 2 : 0);
        }
        commsClockFlipFlop = commsClock;
        // El dato final a devolver dependerá tambien del resto de microdrives
        // La precedencia de mayor a menor prioridad es 1, 2, 0
        if (returnMotorStatus == 1 || returnedMotorStatus == 1) {
            returnMotorStatus = 1;
        } else if (returnMotorStatus == 2 || returnedMotorStatus == 2) {
            returnMotorStatus = 2;
        } else {
            // Va a estar ya a cero pero lo ponemos por claridad
            returnMotorStatus = 0;
        }

        // Hay que repensar las cosas porque hay varios elementos
        // - Ver si se ha arrancado un motor
        // - ver si hay arrancado un motor
        // - Ver si se reinicia el relog de IF1
        // Puede que:
        // - el motor este arrancado ( y el IF1 tiene que saber si está arrancado o no)
        // - pero una llamada al control NO supone reiniciar el reloj
        // - el IF1 tiene que manejar tres opciones (arrancar, parar, nada)
        // - el microdrive solo dos (arrancar, parar)


        //if (motorStatus) System.out.printf("Microdrive %-6s estado %-5b erase %-5b read_write %-5b \n", label, motorStatus, erase, write);

        // Si hay que salvar y el motor está parado salvamos
        if (saveToCartridge && !motorStatus && microdriveCartridge != null) {
            saveToCartridge = false;
            microdriveCartridge.save();
        }

        return returnMotorStatus;
    }

    // Leer señal de control
    // Estado de WR PROT: true protegido false se puede escribir
    public boolean controlRead() {
        boolean returnedWriteProtStatus = false;
        if (nextMicrodrive!= null)
            returnedWriteProtStatus = nextMicrodrive.controlRead();
        if (returnedWriteProtStatus || writeProtStatus)
            returnedWriteProtStatus = true;
        return returnedWriteProtStatus;
    }



    // Leer/escribir del microdrive no es lo mismo que leer/escribir del interface1:
    // - Leer/escribir del microdrive: devuelve/escribe donde esté pasando por delante de 
    //      la cabecera de lectura (puntero del cartucho). Avanza puntero automaticamente.
    // - Leer/escribir del interface1: devuelve/escribe un dato del/en el 'canal' de datos, 
    //      avanzando lo que necesite y saltando GAPs y SYNCs, puede suponer 
    //      varios leer/escribir de microdrive

    // Escribir en el canal de datos del microdrive
    public void dataWrite(short rawData){
        // Aquí lo mismo, es un serial bus
        if (nextMicrodrive!= null)
            nextMicrodrive.dataWrite(rawData);
        // Si el motor está activo y tenemos un microdrive escribimos en el
        // La escritura avanza un byte
        if (motorStatus) {
            if (microdriveCartridge != null) {
                microdriveCartridge.dataWriteRaw(rawData);
                saveToCartridge = true;
            }
        }
    }

    // Leer del canal de datos del microdrive
    // Al leer podemos leer:
    // - un dato (los datos de SYNC se devuelven como datos igualmente)
    // - GAP
    public short dataRead(){
        // Aquí lo mismo, es un serial bus
        short returnedDataRead = (short)0xFFFF;
        short readedData = (short)0xFFFF;
        if (nextMicrodrive!= null)
            returnedDataRead = nextMicrodrive.dataRead();
        // Si el motor está activo y tenemos un microdrive leemos de el
        // La lectura avanza un byte
        if (motorStatus) {
            if (microdriveCartridge != null) {
                readedData = microdriveCartridge.dataReadRaw();
            } else {
                readedData = 0; //GAP
            }
        }

        return ((short)(readedData & returnedDataRead)); //
    }


	// ¿Cuando se puede insertar un microdrive?
	public void insertCartridge(MdvCartridge mdvc) {
        System.err.println("insertCartridge");
 		if (mdvc != null) {
			// Insertar cartucho
			microdriveCartridge = mdvc;
            mdvCartridgeArray[index] = mdvc;
            writeProtStatus = microdriveCartridge.writeProtection();
			System.out.printf("microdrive %s insertMicrodriveCartridge type %s\n", label, ((ZXPlugInObject) microdriveCartridge).getZXType());
		} else {
			// Extraer cartucho
			microdriveCartridge = null;
            mdvCartridgeArray[index] = null;
            writeProtStatus = false;
            System.out.printf("extractMicrodriveCartridge \n");
		} 

	}


 }
