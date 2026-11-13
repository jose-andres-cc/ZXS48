import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

// Clase ZX48Bus que hereda de Z80Bus
// Soporte para el mecanismo de ROMCS_ del ZX Spectrum
// Experimental
// La parte de IO se mantedrá tal cual la de Z80Bus
// La parte de memoria del Z80 en los primeros 16 KB (ROM) es la que hay que modificar
class ZX48Bus extends Z80Bus {
    private Z80BusComponentBase[][] memROMPagedComponents; // Componentes a paginar en el espacio ROM
    private int ROMPagedIndex = 0; // Indice que apunta a la ROM activa, 0 es la ROM del sistema
    private boolean ROMCSPermanent = false; // Indica si algún componente ha activado ROMCS de forma permanente
    private boolean ROMCSDynamic = false; // Indica si algún componente ha activado ROMCS dinámico
    private ZX48ROMCSDynamic ZX48ROMCSDynamicFirstComponent = null;
    private List<Integer> ZX48ROMCSDynamicAddressesList = new ArrayList<Integer>(); // Lista de direcciones que aplican para ROMCS dinámico

    // Constructor para inicializar la lista de componentes
    public ZX48Bus() {
        super(); // Llamamos al padre: El bus siempre se inicializa a 64 kbytes sin reserva de
                 // espacio
    }

    /////////////////////////////////////////////
    // Método que se llama cuando los componentes se actualizan
    // Implementación específica puede ser sobreescrita en subclases
    @Override
    protected void onComponentsUpdated() {

        // Construir la tabla de búsqueda rápida para cada componente.
        // El espacio de direcciones se divide en segmentos de 1 Kilobyte (64 entradas).
        memROMPagedComponents = new Z80BusComponentBase[1][]; // Esto reserva espacio para la ROM interna
        Arrays.fill(memPagedComponents, null); // Resetea la tabla de paginación
        Arrays.fill(ioPagedComponents, null); // Resetea la tabla de paginación

        // ROMCS
        int ROMComponentsIndex = 0; // Indice que cuenta el numero de componentes de tipo ROM inicializados
        ZX48ROMCSDynamicAddressesList.clear(); // Vaciamos la lista de direcciones que aplican para ROMCS dinámico
        List<ZX48ROMCSDynamic> ZX48ROMCSDynamicComponentsList = new ArrayList<ZX48ROMCSDynamic>(); // Esta lista no la necesitamos guardar después del update
        ROMCSPermanent = false;
        ROMCSDynamic = false;

        List<Z80BusComponentBase> components = getComponents();

        for (Z80BusComponentBase component : components) {
            if (component != null) {
                // El tipo de componente puede ser de AMBOS (memoria/io)
                // Añadir un componente aquí implica averiguar sus direcciones de memoria e IO
                // para ver si opera o no en el espacio de memoria y/o io
                // - Asignación del dispositivo de memoria al bus de datos
                if (component.getMemStartAddress() != 0 || component.getMemRegionSize() != 0) {
                    // Nota: no se contempla el mecanismo de _ROMCS
                    int start = component.getMemStartAddress() / 1024;
                    int end = start + (component.getMemRegionSize() / 1024);
                    if (start >= 16) {
                        // RAM: paginamos sobre el array de RAM
                        for (int i = start; i < end; i++) {
                            memPagedComponents[i] = component;
                        }
                    } else {
                        // Mecanismo _ROMCS
                        // Utilizará los métodos proporcionados por el interface ZX48ROMCS
                        // Método isInternalROM() -> boolean
                        // Cuando asignamos el espacio de la ROM tenemos que saber si la ROM es interna
                        // (puede ser deshabilitada) o externa
                        // Método getROMCSType
                        // Devuelve el mecanismo de paginación y _ROMCS de cada ROM
                        // configuración actual única: _ROMCS estática
                        // Cada dispositivo que pagine en ROM tendrá un identificador -> busROMid
                        // 0 -> ROM interna
                        // n -> ROM externa, cada ROM externa tendrá un identificador único que es el
                        // que nos permitirá paginaciones dinámicas (pendiente de implementar)
                        // El bus mantendrá la tabla de correspondencia entre el busROMId y el
                        // externalROMId
                        // getExtenalROMId -> identificador único por interface (no implementado)

                        // El componente ROM se debe poder acceder como ZX48ROMCS
                        // De momento sin control de errores
                        ZX48ROMCS ROMCSComponent = (ZX48ROMCS) component;

                        // Lo primero es preparar el array que es bidimensional
                        Z80BusComponentBase[] arrayROMPaged = new Z80BusComponentBase[16]; // Array auxiliar
                        Arrays.fill(arrayROMPaged, null); // Resetea la tabla de paginación auxiliar
                        // Despues rellenarlo con lo que hay
                        // Para cada índice del array se completa con lo que haya, y si quedan slots
                        // libres pues libres quedan
                        for (int i = start; i < end; i++) {
                            arrayROMPaged[i] = component;
                        }
                        ////////////////////////
                        /// Aquí es donde tenemos que ver si es la ROM interna, que irá en el 0 o no lo
                        //////////////////////// es y hay otros tratamientos
                        ///
                        /// if component.internalROM() -> Se lo asignamos al 0.... pero como no sabemos
                        //////////////////////// cuantos componentes ROMs vamos a tener no sabemos el
                        //////////////////////// total de índices
                        int ROMPos = 0;
                        if (ROMCSComponent.isInternalROM()) {
                            ROMPos = 0; // ROM interna al slot 0
                            if (ROMPagedIndex == 0) {
                                // La ROM que hay que activar es la interna
                                for (int index = 0; index < 16; index++) {
                                    memPagedComponents[index] = arrayROMPaged[index];
                                }
                            }
                        }
                        // OJO: Si algún dispositivo invoca ROMCS_PERMANENT toda la configuración dinámica debería estar vacía porque no se va a usar
                        // Opciones: a) vaciar la estructura b) utilizar ROMCSPermanent como flag del mecanismo dinámico (de momento esto)
                        //
                        //
                        if (!ROMCSComponent.isInternalROM()) {
                            ROMComponentsIndex++;
                            ROMPos = ROMComponentsIndex;
                            if (ROMCSComponent.getROMCSType() == Constants.ROMCS_PERMANENT) {
                                // Utilizamos como ROM la que acabamos de cargar
                                ROMPagedIndex = ROMComponentsIndex;
                                // Activamos esta ROM de forma permanente
                                for (int index = 0; index < 16; index++) {
                                    memPagedComponents[index] = arrayROMPaged[index];
                                }
                                // Indicamos ROMCS activado de forma permanente y desactivamos si fuese necesario el dinámico
                                ROMCSPermanent = true;
                                ROMCSDynamic = false;
                                //
                            } else if (ROMCSComponent.getROMCSType() == Constants.ROMCS_DYNAMIC) {
                                //Gestión dinámica
                                // Indicamos ROMCS dinámico solo si no está activado el permanente
                                if (!ROMCSPermanent) ROMCSDynamic = true;
                                ZX48ROMCSDynamic ROMCSComponentDynamic = (ZX48ROMCSDynamic) component;
                                // Primero lo básico
                                // -> Para poder hacer la llamada ROMChipSelect -> (0) => page out (index) => page in
                                ROMCSComponentDynamic.setZX48BusROMCSAdapter(this);
                                // -> Asignación de índice para la ROM del dispositivo para que pueda paginar In(myIndex)/Out(void)
                                ROMCSComponentDynamic.setROMIndex(ROMPos); 

                                // Obtenemos el mapa de direcciones de memoria donde dinámicamente activa el ROMSelect
                                // La lista de direcciones puede estar vacía si es paginación por IO
                                int[] addressList = ROMCSComponentDynamic.getROMCSAddressMap();
                                // Actualizamos la lista de direcciones que activan ROMCS
                                for (int i = 0; i < addressList.length; i++) {
                                    if (!ZX48ROMCSDynamicAddressesList.contains(addressList[i]))
                                        ZX48ROMCSDynamicAddressesList.add(addressList[i]);
                                }
                                // -> asignación del siguiente componente en la cadena de componentes 
                                // Vamos de delante a atrás, hay que asignárselo al anterior
                                // Podremos hacerlo direccion a direccion con hashmap pero lo simplificamos
                                // - Lista de direcciones que hacen paginación (para lanzar el listener)
                                // - Lista de dispositivos que hacen paginación (y que ellos repartan)
                                // Al acceder si tenemos ROMCS y la dirección está en la lista llamamos al primer dispositivo y listo
                                if (ZX48ROMCSDynamicComponentsList.size() == 0) {
                                    ZX48ROMCSDynamicFirstComponent = ROMCSComponentDynamic;
                                } else {
                                    ZX48ROMCSDynamicComponentsList.get(ROMPos - 1).setROMCSAddressListener(ROMCSComponentDynamic); 
                                }
                                // Asignamos este componente a la lista de componentes
                                ZX48ROMCSDynamicComponentsList.add(ROMCSComponentDynamic);
                            }
                        }

                        // Ampliación de memROMPagedComponents: en el caso de paginación de ROM temporal
                        // permitirá el page in/out
                        Z80BusComponentBase[][] newMemROMPagedComponents = new Z80BusComponentBase[ROMPos + 1][16];
                        // Copiamos lo que hay hasta ahora, pero solo si ROMPos > 1
                        if (ROMPos >= 1) {
                            int index = 0;
                            for (Z80BusComponentBase[] pagedComponentsCopy : memROMPagedComponents) {
                                newMemROMPagedComponents[index] = pagedComponentsCopy;
                                index++;
                            }
                        }

                        // El array auxiliar lo asignamos al array de ROMs
                        newMemROMPagedComponents[ROMPos] = arrayROMPaged;
                        memROMPagedComponents = newMemROMPagedComponents;
                    }
                }
                // - Adaptador de IO
                if (component.getIOStartAddress() != 0 || component.getIORegionSize() != 0) {
                    if (component.getIOStartAddress() != -1) {
                        // Se trata de un componente sin mapa de regiones
                        ioPagedComponentsUpdate(component.getIOStartAddress(), component.getIORegionSize(), component);
                    } else {
                        // Aquí tenemos el mapa de regiones
                        HashMap<Integer, Integer> regionMap = component.getIORegionMap();
                        regionMap.forEach((start, size) -> {
                            ioPagedComponentsUpdate(start.intValue(), size.intValue(), component);
                        });
                    }
                }
            }
        }
    }

    // Indica si el bus tiene paginada la ROM de sistema o no. A utilizar en los
    // traps
    public boolean getInternalROM() {
        return (ROMPagedIndex == 0);
    }

    // Cambio de la ROM para el mecanismo _ROMCS
    public void ROMCS(int romIndex) {
        // Activamos la ROM que se indique
        //System.out.printf("ROMCS romIndex:%d\n", romIndex);
        ROMPagedIndex = romIndex;
        for (int i = 0; i<16; i++) {
            memPagedComponents[i] = memROMPagedComponents[romIndex][i];
        }
    }

    // Método para leer un valor desde una dirección específica una operación
    // Modificado para ROMCS dinámica
    @Override
    public byte memReadOpCode(int address) {
        boolean ROMCSResult = true;
        int memSlot = (address & 0xFFFF) / 1024;
        if ((memSlot<16) && ROMCSDynamic && ZX48ROMCSDynamicAddressesList.contains(address)){
            ROMCSResult = ZX48ROMCSDynamicFirstComponent.ROMCSAddressListener(address);
        }
        Z80BusComponentBase component = memPagedComponents[memSlot];
     	// if ( (address & 0xFFFF) == 0x0008 || (address & 0xFFFF) == 0x0700 || (address & 0xFFFF) == 0x1708   ) {
        //     System.out.printf("memReadOpCode romIndex:%d address:%04x data:%02x \n", ROMPagedIndex, address & 0xFFFF, component.memReadOpCode(address) );
        //     System.out.printf("memReadOpCodeROM romIndex:%d address:%04x data:%02x \n", 0, address & 0xFFFF, memROMPagedComponents[0][memSlot].memReadOpCode(address) );
        //     System.out.printf("memReadOpCodeif1ROM romIndex:%d address:%04x data:%02x \n", 0, address & 0xFFFF, memROMPagedComponents[1][memSlot].memReadOpCode(address) );
        // }
        byte data = (component != null) ? component.memRead(address) : (byte) 0xFF;
        if (  (memSlot<16) && ROMCSDynamic && !ROMCSResult && ROMPagedIndex != 0) {
            // Devolvemos la ROM a su sitio
            this.ROMCS(0);
        } 
        return data;
    }


}
