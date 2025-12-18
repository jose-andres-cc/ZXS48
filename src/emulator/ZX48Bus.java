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

        // Indice que cuenta el numero de componentes de tipo ROM inicializados
        int ROMComponentsIndex = 0;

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
                                int index = 0;
                                for (Z80BusComponentBase componentsCopy : arrayROMPaged) {
                                    memPagedComponents[index] = arrayROMPaged[index];
                                    index++;
                                }
                            }
                        }
                        if (!ROMCSComponent.isInternalROM()) {
                            ROMComponentsIndex++;
                            ROMPos = ROMComponentsIndex;
                            if (ROMCSComponent.getROMCSType() == Constants.ROMCS_PERMANENT) {
                                // Utilizamos como ROM la que acabamos de cargar
                                ROMPagedIndex = ROMComponentsIndex;
                                // Activamos esta ROM de forma permanente
                                int index = 0;
                                for (Z80BusComponentBase componentsCopy : arrayROMPaged) {
                                    memPagedComponents[index] = arrayROMPaged[index];
                                    index++;
                                }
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

}
