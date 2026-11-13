//Interface1:
// https://worldofspectrum.org/faq/reference/48kreference.htm
//
// ZX Interface I:
// The ZX Interface I uses three different I/O ports, and contains logic to page and unpage an 8K ROM if new commands are used. 

// The ROM is paged if the processor executes the instruction at ROM address 0x0008 or 0x1708, the error and close# routines. 
// It is inactivated when the Z80 executes the RET at address 0x0700.

// There are 3 subsections available: Port 0xe7, Port 0xef and Port 0xf7.

//     Port 0xe7
//     I/O Port 0xe7 is used to send or receive data to and from the microdrive. 
// Accessing this port will halt the Z80 until the Interface I has collected 8 bits from the microdrive head; therefore, 
// if the microdrive motor isn't running, or there is no formatted cartridge in the microdrive, the Spectrum hangs. This is the famous 'IN 0 crash'.

//     Port 0xef
//     Bits DTR and CTS are used by the RS232 interface. 
// The WAIT bit is used by the Network to synchronise, 
// GAP, SYNC, WR_PROT, ERASE, R/W, COMMS CLK and COMMS DATA are used by the microdrive system.
// | please note that the busy signal on Port 0xef is not used by software - just hardware. Thanks to Geoff Wearmouth for pointing this out |

//                Bit    7   6    5    4    3    2    1     0
//                     +---------------------------------------+
//                 READ|   |   |    |busy| dtr |gap| sync|write|
//                     |   |   |    |    |     |   |     |prot.|
//                     |---+---+----+----+-----+---+-----+-----|
//                WRITE|   |   |wait| cts|erase|r/w|comms|comms|
//                     |   |   |    |    |     |   | clk | data|
//                     +---------------------------------------+

//     Port 0xf7
//     If the microdrive is not being used, the COMMS DATA output selects the function of bit 0 of OUT-Port 0xf7:

//                Bit      7    6   5   4   3   2   1       0
//                     +------------------------------------------+
//                 READ|txdata|   |   |   |   |   |   |    net    |
//                     |      |   |   |   |   |   |   |   input   |
//                     |------+---+---+---+---+---+---+-----------|
//                WRITE|      |   |   |   |   |   |   |net output/|
//                     |      |   |   |   |   |   |   |   rxdata  |
//                     +------------------------------------------+

//     TXDATA and RXDATA are the input and output of the RS232 port. COMMS DATA determines whether bit 0 of 0xf7 is output for the RS232 or the network.

// Mas documentacion: sinclair.wiki.zxnet.co.uk/wiki/ZX_Interface_1
// Documentación de bits de GAP y SYNC: en ZesarUX
// - GAP: activado cuando se lee GAP, si se lee dato no hay GAP
// - SYNC: activado cuando se lee la cabecera SYNC, se desactiva al dejar de leer datos (se lee un GAP)

//     Port 0xef
//		Lectura de estado reales																		GAP		SYNC
//		Sin microdrives ni cartuchos:							F4	1111 0100							SI		NO
//		Con cinta, motor on y sin proteccion escritura			F1	1111 0001 +	o 	F5	1111 0101 -		SI_NO	NO		 posible cinta averiada
//		Con cinta, motor pasa a off y sin proteccion escritura	F6	1111 0110							SI		SI
//		Con cinta, motor on y con proteccion escritura			F0	1111 0000 + o 	F4	1111 0100 -		SI_NO	NO		 posible cinta averiada
//		Con cinta, motor pasa a off y con proteccion escritura	F6	1111 0110							SI		SI
//		SIN cinta, motor on										F4	1111 0100							SI		NO
// GAP y SYNC son activos con 1
// Según esto, como el SYNC no se detecta es porque en cuanto se activa ya se vuelve a desactivar o porque dura poco o porque la cinta 
// que utiliza para pruebas está mal (va a ser esto ultimo)
// Lo que me parece claro es por la cicuitería parece que al escribir GAP no es seguro pero SYNC es false
// Del Charles Ingley (vLA1):
// SYNC se activa con la secuencia SYNC y permanece hasta el siguiente GAP
//
//							Estados
//		GAP		SYNC		Motor	Microdrives	Cartucho	Escribir GAP	Escribir/Leer
//		ON		OFF			OFF		0			*			*				*			
//		ON		OFF			ON		0			*			*				*			
//		ON		OFF			ON		1+			NO			*				*			
//		ON		OFF			ON		1+			YES			YES				WRITE			
//		OFF		OFF			ON		1+			YES			NO				WRITE
//		ON_OFF	ON_OFF		ON		1+			YES			NO				READ
//	(*)	ON		ON			OFF		1+			YES			*				*			
// (*) Es la unica combinación que parece que se salta la norma: al apagar el motor parece que se activan GAP y SYNC ¿?¿?¿?
//


import java.util.HashMap;

public class ZXInterface1 extends Z80BusComponent implements ZX48ROMCS, ZX48ROMCSDynamic {

	// Los siguientes elementos son estáticos, permanecen más allá de un RESET o un
	// RESTART
	private static int dataStartAddress = 0;
	private static int dataRegionSize = 8*1024; //8 KBytes
	//private static String interface1RomName = "./roms/Sinclair/if1.rom";
	private static String interface1RomName = "./roms/Sinclair/if1v2.rom";

	// Mecanismo ZX48ROMCS dinámico
	private ZX48Bus ZX48BusROMCS = null;
	private ZX48ROMCSDynamic nextZX48ROMCSDynamicComponent = null;
	private int interface1RomIndex = -1;
	private static int[] ROMCSAddressMap = new int[3];
	private boolean interface1RomPagedIn = false;

	// Gestion de microdrives
	private ZXMicrodrive microdriveEdgeBus = null;
	private boolean motorStatus = false;
	private boolean microdriveWriteStatus = false;
	private boolean microdriveEraseStatus = false;
	private long microdriveEraseStart = 0;
	private boolean syncStatus = false;
	private boolean gapStatus = false;
	private boolean dentroSync = false;
	private int zeroesCount = 0;
	private int ffsCount = 0;
	private boolean writeProtected = false;


	// Gestión de trazas del Interface 1
	private String mensaje = ""; 
	private String mensajeAnterior = "";
	private boolean traza_read_status = false;
	private boolean traza_write_status = false;
	private int contador_traza = 0;
	private int contador_traza_write = 0;
	private boolean traza_read_raw = false;
	private boolean traza_write_raw = false;
	private String letra_read_ant = "";
	private boolean traza_read_data = false;
	private boolean traza_write_data = false;
	private boolean traza_data_start = false;
	private boolean traza_motor = false;
	private boolean traza_sync = false;
	private boolean traza_erase = false;

	public ZXInterface1(ZXMicrodrive firstMdv) {
		// Inicialización en posición y espacio fijo
		// Memoria 	-> reservamos 8 Kbytes
		// IO  		-> marcamos que va a tener un mapa de regiones (-1, 0);
		super(dataStartAddress, dataRegionSize, -1, 0);

		// IO -> Inicialización en posición y espacio con mapa de regiones
		// 0xe7, 0xef, 0xf7 -> bits 3 y 4
		// Regiones solo en una dirección para simplificar las cosas
		HashMap<Integer, Integer> direccionesIF1 = new HashMap<Integer, Integer>();
		direccionesIF1.put(Integer.valueOf(0xE7), Integer.valueOf(1));
		direccionesIF1.put(Integer.valueOf(0xEF), Integer.valueOf(1));
		direccionesIF1.put(Integer.valueOf(0xF7), Integer.valueOf(1));
		setIORegionMap(direccionesIF1);

   		// Carga de datos en ROM, muy basico
		RomFile interface1Rom = new RomFile();
        if (interface1Rom.load(interface1RomName) == 0) {
			// Lectura es correcta
			if (interface1Rom.getRomSize() == 8192) {
				// Tamaño es correcto
				byte[] romData = new byte[8192];
				romData = interface1Rom.getRomData();
				// Cargamos en la memoria del interface (no tenemos DMA)
		        for (int i = 0; i < 8192; i++) {
		            super.memWrite(i, romData[i]);
        		}
				System.out.printf("IF1 rom cargada size: %d", interface1Rom.getRomSize() );
			}
		}

		// Asignación de mapa de direcciones de memoria donde dinámicamente activa el ROMSelect
		// The ROM is paged if the processor executes the instruction at ROM address 0x0008 or 0x1708, the error and close# routines. 
		// It is inactivated when the Z80 executes the RET at address 0x0700.
		ROMCSAddressMap[0] = 0x0008; //IF1 ROM page IN
		ROMCSAddressMap[1] = 0x1708; //IF1 ROM page IN
		ROMCSAddressMap[2] = 0x0700; //IF1 ROM page OUT

		// Gestion de microdrives
		microdriveEdgeBus = firstMdv;

		// Reloj del IF1
		ZXClock.createTimer("if1timer");

	}


	@Override
	public byte ioRead(int address) {
//     Port 0xef
//     Bits DTR and CTS are used by the RS232 interface. 
// The WAIT bit is used by the Network to synchronise, 
// GAP, SYNC, WR_PROT, ERASE, R/W, COMMS CLK and COMMS DATA are used by the microdrive system.
// | please note that the busy signal on Port 0xef is not used by software - just hardware. Thanks to Geoff Wearmouth for pointing this out |

//                Bit    7   6    5    4    3    2    1     0
//                     +---------------------------------------+
//                 READ|   |   |    |busy| dtr |gap| sync|write|
//                     |   |   |    |    |     |   |     |prot.|
		byte data = (byte)0xFF;
		if ((address & 0xFF) == 0xEF) {
			// Lectura del estado
			// Si estamos en modo lectura vale
			// Si estamos en modo escritura ??????
			// Igual necesita otra vuelta
			if (microdriveEraseStatus && !microdriveWriteStatus) {
				// Estamos en modo erase
				// GAP siempre a true
				// SYNC siempre a false
				data = 0;
				data = (byte)(data | 0x04 );
				//write prot. 0 -> protegido, 1 -> se puede escribir
				writeProtected = microdriveEdgeBus.controlRead();
				data = (byte)(data | (writeProtected ? 0x00 : 0x01 ));
				traza_read_status(address, data, true, false);
				// mensaje = String.format("if1_ioRead 0x%04x:0x%02x gap true  sync false \n", address&0xFFFF, data&0xFF);
				// if (!mensaje.contentEquals(mensajeAnterior)) {
				// 	mensajeAnterior = mensaje;
				// 	if(traza_read_status || traza_write_status) System.out.println("");
				// 	System.out.printf(mensaje);
				// } else {
				// 	//System.out.printf(".");
				// }
			} else {
				// Estamos en modo read o write
				// Antes de devolver el estado hay que 'mover' el cabezal del microdrive
				updateIF1MicrodriveControl();
				//Asumimos de momento no invertido 0 detectado 1 no
				data = 0;
				//busy -> no aplica, lo dejamos a cero de momento
				//dtr -> lo dejamos a cero de momento
				//gap lo que indique gapStatus
				
				data = (byte)(data | (gapStatus ? 0x04 : 0 ));
				//sync
				data = (byte)(data | (syncStatus ? 0x02 : 0 ));
				traza_read_status(address, data, gapStatus, syncStatus);
				//write prot. 0 -> protegido, 1 -> se puede escribir
				writeProtected = microdriveEdgeBus.controlRead();
				data = (byte)(data | (writeProtected ? 0x00 : 0x01 ));
			}
		} else if ((address & 0xFF) == 0xE7) {
			//     Port 0xe7
			//     I/O Port 0xe7 is used to send or receive data to and from the microdrive. 
			// Accessing this port will halt the Z80 until the Interface I has collected 8 bits from the microdrive head; therefore, 
			// if the microdrive motor isn't running, or there is no formatted cartridge in the microdrive, the Spectrum hangs. This is the famous 'IN 0 crash'.
			// Esto quiere decir que leer del microdrive no es lo mismo que leer del interface1
			// - leer del microdrive: devuelve lo que esté pasando por delante de la cabecera de lectura (puntero)
			// - leer del interface1: devuelve un dato del area de datos, avanzando lo que necesite y saltando GAPs y SYNCs, puede suponer varios leer de microdrive
			// Leer del interface1: 
			// - devuelve un dato del area de datos, avanzando lo que necesite y saltando GAPs y SYNCs, 
			// ------ Si no estamos en SYNC: buscamos un SYNC y devolvemos el dato, supone leer de microdrive hasta encontrar un SYNC y leer el dato
			// ------ Si estamos en SYNC: pedimos un dato al microdrive
			// ------------- Si es dato lo devolvemos y listo
			// ------------- Si es GAP, buscamos SYNC y devolvemos el dato, supone leer de microdrive hasta encontrar un SYNC y leer el dato
			// EXCEPCIONES: cuelgue del ordenador
			// - Si el motor está apagado, no va a leer nunca nada
			// - Si no se encuentra ningún SYNC es que hemos metido una cinta virgen y hemos pedido leer sin verificar un primer SYNC
			// - Si estamos escribiendo o borrando e intentamos leer tampoco va a conseguir obtener dato del microdrive
			// JAC: de momento no se gestiona ninguna de las excepciones anteriores
			ZXClock.resetTimer("if1timer"); //Lectura y escritura de dato lo resetea
			short rawData;
			if (syncStatus) {
				rawData = microdriveEdgeBus.dataRead();
				traza_read_raw(rawData);
				if ((rawData & 0x0100)!= 0) {
					// Es un dato y seguimos en SYNC
					data = (byte)(rawData & 0xFF);
				} else {
					// Hemos entrado en GAP
					syncStatus = false;
					gapStatus = true;
					// A buscar sync
					if (nextSync()) {
						// De momento damos por supuesto que esto va bien
						rawData = microdriveEdgeBus.dataRead();
						traza_read_raw(rawData);
						data = (byte)(rawData & 0xFF);
					}
				}
			} else {
					// A buscar sync
					// Si no hay sync esto entra en bucle y no sale nunca: se está leyendo dato de una cinta en blanco
					if (nextSync()) {
						// De momento damos por supuesto que esto va bien
						rawData = microdriveEdgeBus.dataRead();
						traza_read_raw(rawData);
						data = (byte)(rawData & 0xFF);
					}
					// else -> JAC gestion del cuelgue del Spectrum
			}
			// traza de leer de la cinta
			traza_read_data(data);
		}
		//return ((byte) 0xFF);
		return data;
	}

	@Override
	public void ioWrite(int address, byte value) {
		// Escritura de IO, todo pendiente
		if ((address & 0xFF) == 0xEF) {
			traza_data_start = true;
//                Bit    7   6    5    4    3    2    1     0
//                     |---+---+----+----+-----+---+-----+-----|
//                WRITE|   |   |wait| cts|erase|r/w|comms|comms|
//                     |   |   |    |    |     |   | clk | data|
//                     +---------------------------------------+		
			// comms clk: transicion a cero significa desplazar el comms data de unidad en unidad
			// comms data: 0 activa unidad, 1 no
			// la unidad 8 es la más lejana, se carga un 0 y se le desplaza 8 veces
			// El código pone a 1 el reloj durante 3 ioWrite, supongo que para asegurarse 
			// de que los flip-flops (que son físicos) tengan una señal clara
			// para parar el motor mete de forma continua 1 a comm data durante un par de ciclos de 8 comm clocks,
			// con lo que ningún microdrive estará en marcha
			// Puedo emular esto aquí o pasarselo al microdrive y que se lo gestionen ellos, juas juas
			// r/w: 1 lectura; 0 escritura
			// erase: 0 borrar/escribir; 1 nada
			// read:  erase: 1 r/w: 1 
			// gap:   erase: 0 r/w: 1 
			// write: erase: 0 r/w: 0
			// no se: erase: 1 r/w: 0
			traza_write_status(address, value);
			microdriveEraseStatus = ((value & 0x08)==0);
			microdriveWriteStatus = ((value & 0x04)==0);
			if(microdriveEdgeBus != null) {
				int motorReturnedStatus = microdriveEdgeBus.controlWrite(microdriveEraseStatus,microdriveWriteStatus,(byte)(((value & 0x02)==0) ? 0 : 1 ), ((value & 0x01)==0));
				if (motorReturnedStatus == 1) {
					ZXClock.resetTimer("if1timer");
					traza_motor(true);
				}
				motorStatus = ( (motorReturnedStatus != 0) ? true : false);
				if (!motorStatus) traza_motor(false);
			}
			eraseMicrodriveProcess();
		} else if ((address & 0xFF) == 0xF7) {
//     Port 0xf7
//                Bit      7    6   5   4   3   2   1       0
//                     |------+---+---+---+---+---+---+-----------|
//                WRITE|      |   |   |   |   |   |   |net output/|
//                     |      |   |   |   |   |   |   |   rxdata  |
//                     +------------------------------------------+
			traza_write_status(address, value);
		} else if ((address & 0xFF) == 0xE7) {
			ZXClock.resetTimer("if1timer"); //Lectura y escritura de dato lo resetea
			microdriveEdgeBus.dataWrite( (short)((value & 0xFF) | 0x0100)); //Lo marcamos como dato
			traza_write_raw((short)((value & 0xFF) | 0x0100));
			traza_write_data(value);
		}
	}




	// Métodos auxiliares para gestionar el microdrive
	// Avanza la cinta hasta el siguiente SYNC
	// Tiene que saltar el GAP actual o buscar un GAP
	// Devuelve true si lo encuentra o false en caso contrario
	// Si lo encuentra asigna valores a GAP y SYNC
	private boolean nextSync() {
		int readCounter = 0;
		//int zeroesCount = 0;
		//int ffsCount = 0;
		traza_sync("\nif1_ nextSync\n");
		// Mientras SYNC no sea true y contador lecturas sea menor que 250000 (un cartucho muy grande)							
		while(!syncStatus && readCounter < 250000) {
			// leer microdrive
			// highByte controlData; lowByte data
			short rawData = microdriveEdgeBus.dataRead();
			traza_read_raw(rawData);
			readCounter++;
			if((rawData & 0x0100) == 0) {
				// 	Es GAP					
				// activamos GAP, desactivamos dentroSYNC, contador ceros = 0, contador FFs = 0
				gapStatus = true;
				dentroSync = false;
				zeroesCount = 0;
				ffsCount = 0;
			} else if ((rawData & 0x0100) != 0) {
				// 	Es DATA
				if (gapStatus) {
					// 		Activado GAP				
					// 			desactivamos GAP
					gapStatus = false;
					// 			Verificamos data			
					if ((rawData & 0x00FF) == 0) {
						// 				Data es 0		
						// 					Activamos dentroSYNC	, contador ceros = 1	
						dentroSync = true;
						zeroesCount = 1;
					}
				} else {
					// 		No activado GAP
					if (dentroSync) {
						// 	activado dentroSYNC			
						// 		Verificamos data
						if (((rawData & 0x00FF) == 0) && zeroesCount >= 1 && ffsCount == 0) {
							// 	Data es cero, contador ceros >= 1 y menor que 10, contador FFs es 0	
							// 		contador ceros ++
							zeroesCount++;
						} else if (((rawData & 0x00FF) == 0xFF) && zeroesCount >= 6 && ffsCount == 0) {
							// 	Data es FF, contador ceros >= 6 y <= 10, contador FFs es <2	
							// 		contador FFs ++
							ffsCount = 1;
						} else if (((rawData & 0x00FF) == 0xFF) && zeroesCount >= 6 && ffsCount == 1) {
							// 	Data es FF, contador ceros >= 6 y <= 10, contador FFs es =2	
							// 		BINGO SYNC ENCONTRADO --> activamos SYNC, desactivamos dentroSYNC
							syncStatus = true;
							dentroSync = false;
							traza_sync("\nSYNC ENCONTRADO\n");
						} else {
							// 			Cualquier otro caso	
							// 				desactivamos dentroSYNC
							dentroSync = false;
						}
					}
				}
			};
		}
		return syncStatus;
	}

	//////////////////////////////////////
	/// LEER ESTADO MICRODRIVE GAP/SYNC			Se lee del interface 1 y tiene que utilizar datos leidos del microdrive	
	private void updateIF1MicrodriveControl(){

		if(!motorStatus || microdriveWriteStatus){							
			//Motor parado o estamos en escritura										
			// Según pruebas reales no es así pero lo dejamos así
			//	no GAP			, no SYNC			, no dentroSYNC
			gapStatus=false;
			syncStatus=false;
			dentroSync= false;				
		}
		else {
	//Motor en marcha y estamos en lectura										
		//Miramos el reloj		
			long deltaTstates = ZXClock.getTimerDeltaTstates("if1timer");
			if(deltaTstates < 168){				
			//No han pasado 168 tstates --> no hacer nada								
			//	Seguimos en lo que hubiese de GAP, SYNC o dentroSYNC		
				;
			} else {
			//Han pasado 168 tstates								
				//Por cada 168 tstates que hayan pasado --> ciclo hasta obtener el estado actual vengamos de donde vengamos							
				for(int step = 168; step < deltaTstates; step=step+168) {
					//leer microdrive
					// highByte controlData; lowByte data
					short rawData = microdriveEdgeBus.dataRead();
					traza_read_raw(rawData);
					if((rawData & 0x0100) == 0) {
						//Es GAP					
						// activamos GAP, desactivamos dentroSYNC, desactivamos SYNC, contador ceros = 0, contador FFs = 0
						gapStatus = true;
						dentroSync = false;
						if(syncStatus) traza_sync("UPDATECONTROL GAP ENCONTRADO\n"); //System.out.printf("UPDATECONTROL GAP ENCONTRADO\n");
						syncStatus = false;
						zeroesCount = 0;
						ffsCount = 0;
					} else if ((rawData & 0x0100) != 0) {
						//Es DATA
						if (gapStatus) {					
							//Activado GAP				
								//desactivamos GAP
							gapStatus= false;
								//Verificamos data			
							if ((rawData & 0x00FF) == 0) {
						// 				Data es 0		
						// 					Activamos dentroSYNC	, contador ceros = 1	
								dentroSync = true;
								zeroesCount = 1;
							}
						} else {
							// 		No activado GAP
							if (dentroSync) {
								//System.out.printf("ceros %d ffs %d ", zeroesCount, ffsCount);
								// 	activado dentroSYNC			
								// 		Verificamos data
								if (((rawData & 0x00FF) == 0) && zeroesCount >= 1 && ffsCount == 0) {
									// 	Data es cero, contador ceros >= 1 y menor que 10, contador FFs es 0	
									// 		contador ceros ++
									zeroesCount++;
								} else if (((rawData & 0x00FF) == 0xFF) && zeroesCount >= 6 && ffsCount == 0) {
									// 	Data es FF, contador ceros >= 6 y <= 10, contador FFs es <2	
									// 		contador FFs ++
									ffsCount = 1;
								} else if (((rawData & 0x00FF) == 0xFF) && zeroesCount >= 6 && ffsCount == 1) {
									// 	Data es FF, contador ceros >= 6 y <= 10, contador FFs es =2	
									// 		BINGO SYNC ENCONTRADO --> activamos SYNC
									syncStatus = true;
									dentroSync = false;
									traza_sync("\nUPDATECONTROL SYNC ENCONTRADO\n");
								} else {
									// 			Cualquier otro caso	
									// 				desactivamos dentroSYNC
									dentroSync = false;
								}
							}
						}
					}
				}
				//reiniciar reloj IF1 a - (contadorTstates modulo 168)							
				ZXClock.resetTimerDelta("if1timer", -1 * (deltaTstates % 168));
			}
		}
	}


        // Gestion de erase y read_write
        // ...
        // erase y write se activaran a la vez para escribir dato, solo erase para gap
        // Si el motor está activado los valores de erase y read_write afectarán a lo que hace 
        // Esto vuelve a ser una máquina de estados: o write o read o erase
        // commsStatus == true -> motor ON
        // lo siguiente temporal para pruebas
	private void eraseMicrodriveProcess() {
        if (motorStatus) {
            if (microdriveEraseStatus && microdriveWriteStatus) {
                // va borrando y escribiendo el dato
                // if( tapeEraseStart != 0) --> estabamos generando un GAP, lo salvamos al array
                if( microdriveEraseStart != 0) {
					long deltaTstates = ZXClock.getTimerDeltaTstates("if1timer") - microdriveEraseStart;
					traza_erase(false, true, ZXClock.getTimerDeltaTstates("if1timer"), deltaTstates % 168, deltaTstates);
					for(int step = 0; step < deltaTstates; step=step+168) {
						microdriveEdgeBus.dataWrite((short)0x0000); //GAP
						traza_write_raw((short)0x0000);
					}
					traza_erase(false, false, 0, 0, 0);
					microdriveEraseStart = 0;
					ZXClock.resetTimerDelta("if1timer", (deltaTstates % 168) * -1);
                }
            } else if (microdriveEraseStatus && !microdriveWriteStatus) {
                // vamos a borrar o estamos borrando una parte de la cinta
				if (microdriveEraseStart == 0)
                	microdriveEraseStart = ZXClock.getTimerDeltaTstates("if1timer");
				traza_erase(true, false, ZXClock.getTimerDeltaTstates("if1timer"), 0, 0);
            } else if (!microdriveEraseStatus && !microdriveWriteStatus) {
                // pasamos a lectura
                // if( tapeEraseStart != 0) --> estabamos generando un GAP, lo salvamos al array
                if( microdriveEraseStart != 0) {
					long deltaTstates = ZXClock.getTimerDeltaTstates("if1timer")  - microdriveEraseStart;
					traza_erase(false, true, ZXClock.getTimerDeltaTstates("if1timer"), deltaTstates % 168, deltaTstates);
					for(int step = 0; step < deltaTstates; step=step+168) {
						microdriveEdgeBus.dataWrite((short)0); //GAP
						traza_write_raw((short)0x0000);
					}
					traza_erase(false, false, 0, 0, 0);

					microdriveEraseStart = 0;
					ZXClock.resetTimerDelta("if1timer", (deltaTstates % 168) * -1);
                }
            }
        }
	}



	@Override
	public void memWrite(int address, byte value) {
		// Es ROM, no hacemos nada
	}

	@Override
	public int getROMCSType() {
		return Constants.ROMCS_DYNAMIC;
	}

	@Override
	public boolean isInternalROM() {
		return false;
	}

	//////////////////////////////////////////
	// Gestión del ROMCS dinámico
	//

	// Devolvemos las direcciones de memoria que gestiona la paginacion
	@Override
    public int[] getROMCSAddressMap() {
		return ROMCSAddressMap;
	} 

	// Se invocará esta cadena cuando se invoque alguna dirección de las indicadas con getROMCSAddressMap
	// Devuelve true si alguien ha paginado sobre la ROM (activado ROMCS)
	// false si hay que hacer pageOut
	@Override
    public boolean ROMCSAddressListener(int address) {
		boolean listenerStatus = false;
		// Y aquí empieza la lógica de ROMCS que va en los dispositivos
		switch (address&0xFFFF) {
			// 0x0008; //IF1 ROM page IN
			// 0x1708; //IF1 ROM page IN
			case 0x0008:
			case 0x1708:
				//Listener IF1 ROM page IN
				if(this.nextZX48ROMCSDynamicComponent == null) {
					//tengo el camino libre
					ZX48BusROMCS.ROMCS(this.interface1RomIndex); // //IF1 ROM page IN
					interface1RomPagedIn = true;
				} else {
					// - NO soy fin de cadena. Opciones:
					// -> paso el testigo al siquiente de la cadena
					if (!this.nextZX48ROMCSDynamicComponent.ROMCSAddressListener(address)){
						// si puedo poner mi ROM		
						ZX48BusROMCS.ROMCS(this.interface1RomIndex); // //IF1 ROM page IN
						interface1RomPagedIn = true;
					} 
				}
				// Siempre devuelvo true, o se ha puesto la ROM del IF1 o la de algún otro dispositivo
				listenerStatus = true;
				break;
			// 0x0700; //IF1 ROM page OUT
			case 0x0700:
//      - quiero QUITAR mi ROM
//          -> ¿Está mi ROM puesta?
//              -> Si: quito mi ROM
//              -> No: no hago nada
				if (interface1RomPagedIn) {
					// ZX48BusROMCS.ROMCS(0); // //IF1 ROM page OUT
					interface1RomPagedIn = false;
					listenerStatus = false; // vamos a hace un pageOut
				} else {
					if(this.nextZX48ROMCSDynamicComponent != null)
						listenerStatus = this.nextZX48ROMCSDynamicComponent.ROMCSAddressListener(address);
					else
						listenerStatus = false; // No se ha hecho nada
				}
				break;
			
		}
		return listenerStatus;

	} 

	// Asignación de Bus de datos al que esta conectado
	// Para poder hacer la llamada ROMChipSelect -> (0) => page out (index) => page in
	@Override
	public void setZX48BusROMCSAdapter(ZX48Bus setZX48BusROMCS) {
		ZX48BusROMCS = setZX48BusROMCS;
	}

	// -> Asignación de índice para la ROM del dispositivo para que pueda paginar In(myIndex)/Out(void)
	@Override
    public void setROMIndex(int ROMIndex) {
		interface1RomIndex = ROMIndex;
	}; 

	// Asignación del siguiente componente en la cadena de componentes 
	@Override
	public void setROMCSAddressListener(ZX48ROMCSDynamic nextZX48ROMCSDynamicComponent) {
		this.nextZX48ROMCSDynamicComponent = nextZX48ROMCSDynamicComponent;
	}; 


// Metodos auxiliares de traza
	private void traza_read_raw( short valor) {
		if (!traza_read_raw) return;
		String letra= "";
		if ((valor & 0x0100) !=0 ) {letra = "D";}
		else {letra = "G"; }
		if (letra != letra_read_ant) System.out.println("");
		letra_read_ant = letra;
		System.out.printf("[%s%02x]", letra, valor & 0xFF );

            //contador_traza++;
            if (contador_traza >50) {
                contador_traza = 0;
                System.out.println("");
            }
	}

	private void traza_write_raw (short valor) {
		if (!traza_write_raw) return;
		String letra= "";
		if ((valor & 0x0100) !=0 ) {letra = "D";}
		else {letra = "G"; }
		if (letra != letra_read_ant) System.out.println("");
		letra_read_ant = letra;
		System.out.printf("w%s%02x_", letra, valor & 0xFF );

            //contador_traza++;
            if (contador_traza_write >50) {
                contador_traza_write = 0;
                System.out.println("");
            }
	}

	// private boolean traza_read_data = true;
	// private boolean traza_write_data = true;
	// private boolean traza_data_start = true;

	private void traza_read_data(byte data){
		if (!traza_read_data) return;
		if(traza_data_start) System.out.println("");
		traza_data_start = false;
		System.out.printf("[%02x]", data & 0xFF );
	}

	private void traza_write_data(byte data){
		if (!traza_write_data) return;
		if(traza_data_start) System.out.println("");
		traza_data_start = false;
		System.out.printf("w%02x_", data & 0xFF );
	}

	private void traza_read_status(int address, byte data, boolean gapStatus, boolean syncStatus){
		if(!traza_read_status) return;
		mensaje = String.format("if1_ioRead 0x%04x:0x%02x gap %-5b sync %-5b \n", address&0xFFFF, data&0xFF, gapStatus, syncStatus);
		if (!mensaje.contentEquals(mensajeAnterior)) {
			mensajeAnterior = mensaje;
			if(traza_read_raw || traza_write_raw || traza_read_data || traza_write_data ) System.out.println("");
			System.out.printf(mensaje);
		} else {
			//System.out.printf(".");
		}
	}

	private void traza_write_status(int address, byte value){
		if(!traza_write_status) return;
		// Hay que combinar los dos puertos de estado/network
		if ((address & 0xFF) == 0xEF) {
			System.out.printf("if1_ioWrite 0xEF:0x%04x ", value);
			System.out.printf("wait: %d ", (((value & 0x20)==0) ? 0 : 1 ) );
			System.out.printf("cts: %d ", (((value & 0x10)==0) ? 0 : 1 ) );
			System.out.printf("erase: %d ", (((value & 0x08)==0) ? 0 : 1 ) );
			System.out.printf("r/w: %d ", (((value & 0x04)==0) ? 0 : 1 ) );
			System.out.printf("comms clk: %d ", (((value & 0x02)==0) ? 0 : 1 ) );
			System.out.printf("comms data: %d \n", (((value & 0x01)==0) ? 0 : 1 ) );
		} else if ((address & 0xFF) == 0xF7) {
			System.out.printf("if1_ioWrite 0xF7:0x%04x ", value);
			System.out.printf("net output/rx data: %d \n", (((value & 0x01)==0) ? 0 : 1 ) );
		}
	}

	private void traza_motor(boolean estado){
		if (!traza_motor) return;
		if (estado) {
			System.out.printf("motor on resetTimer: %d \n",  ZXClock.getTimerDeltaTstates("if1timer"));
		} else {
			System.out.printf("motor off\n");
		}
	}

	private void traza_sync(String cadena){
		if (!traza_sync) return;
		System.out.printf("%s", cadena);
	}

	private void traza_erase(boolean estado_gap, boolean estado_erase, long timer_delta_tstates, long resto_delta_tstates, long delta_tstates){
		if (!traza_erase) return;
		if (estado_gap && !estado_erase) {
			System.out.printf("INICIO GAP %d \n", timer_delta_tstates);
		}
		if (!estado_gap && estado_erase){
			System.out.printf("FIN GAP %d resto %d  deltaTstates %d \n", timer_delta_tstates, resto_delta_tstates, delta_tstates);
		}
		if (!estado_gap && !estado_erase) {
			// Ha finalizado el borrado y la grabación de GAPs
			System.out.printf("FIN erase GAP\n");
		}
	}


};