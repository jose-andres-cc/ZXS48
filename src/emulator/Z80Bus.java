import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

class Z80Bus extends Z80BusComponent {
    private List<Z80BusComponentBase> components;
    protected Z80BusComponentBase[] memPagedComponents;
    protected Z80BusComponentBase[][] ioPagedComponents;

    public Z80Bus() {
        super(Constants.Z80_BUS, 0, 0);
        components = new ArrayList<>();
        memPagedComponents = new Z80BusComponentBase[64];
        Arrays.fill(memPagedComponents, null);
        ioPagedComponents = new Z80BusComponentBase[256][];
        Arrays.fill(ioPagedComponents, null);

    }

    public int addBusComponent(Z80BusComponentBase newComponent) {
        for (Z80BusComponentBase component : components) {
            if (component == newComponent) {
                return Constants.RESULT_ERROR_ALREADY_EXISTS;
            }
        }
        components.add(newComponent);
        onComponentsUpdated();
        return Constants.RESULT_OK;
    }

    @Override
    public void memWrite(int address, byte value) {
        Z80BusComponentBase component = memPagedComponents[(address & 0xFFFF) / 1024];
        if (component != null) {
            component.memWrite(address, value);
        }
    }

    @Override
    public byte memRead(int address) {
        Z80BusComponentBase component = memPagedComponents[(address & 0xFFFF) / 1024];
        return (component != null) ? component.memRead(address) : (byte) 0xFF;
    }

    @Override
    public byte memReadOpCode(int address) {
        Z80BusComponentBase component = memPagedComponents[(address & 0xFFFF) / 1024];
        return (component != null) ? component.memRead(address) : (byte) 0xFF;
    }

    @Override
    public void ioWrite(int address, byte value) {
        if (ioPagedComponents[(address & 0x00FF)] != null) {
            for (Z80BusComponentBase component : ioPagedComponents[(address & 0x00FF)]) {
                component.ioWrite(address, value);
            }
            ;
        }
        ;
    }

    @Override
    public byte ioRead(int address) {
        byte returnValue = (byte) 0xFF;
        if (ioPagedComponents[(address & 0x00FF)] != null) {
            for (Z80BusComponentBase component : ioPagedComponents[(address & 0x00FF)]) {
                byte value = component.ioRead(address);
                returnValue &= value;
            }
            ;
        }
        ;
        return returnValue;
    }

    public int removeBusComponent(Z80BusComponentBase component) {
        for (int i = 0; i < components.size(); i++) {
            if (components.get(i) == component) {
                components.remove(i);
                onComponentsUpdated();
                return Constants.RESULT_OK;
            }
        }
        return Constants.RESULT_ERROR_NOT_FOUND;
    }

    protected void onComponentsUpdated() {

        Arrays.fill(memPagedComponents, null);
        Arrays.fill(ioPagedComponents, null);

        List<Z80BusComponentBase> components = getComponents();

        for (Z80BusComponentBase component : components) {
            if (component != null) {
                if (component.getMemStartAddress() != 0 || component.getMemRegionSize() != 0) {
                    int start = component.getMemStartAddress() / 1024;
                    int end = start + (component.getMemRegionSize() / 1024);
                    for (int i = start; i < end; i++) {
                        memPagedComponents[i] = component;
                    }
                }
                if (component.getIOStartAddress() != 0 || component.getIORegionSize() != 0) {
                    if (component.getIOStartAddress() != -1) {
                        ioPagedComponentsUpdate(component.getIOStartAddress(), component.getIORegionSize(), component);
                    } else {
                        HashMap<Integer, Integer> regionMap = component.getIORegionMap();
                        regionMap.forEach((start, size) -> {
                            ioPagedComponentsUpdate(start.intValue(), size.intValue(), component);
                        });
                    }
                }
            }
        }
    }

    private void ioPagedComponentsUpdate(int start, int size, Z80BusComponentBase component) {
        int address8Bits = start & 0x00FF;
        int endOf8BitsAddresses = address8Bits + size;
        Z80BusComponentBase[] arrayComponents;

        for (int i = address8Bits; i < endOf8BitsAddresses; i++) {
            if (ioPagedComponents[i] == null) {
                arrayComponents = new Z80BusComponentBase[1];
                arrayComponents[0] = component;
            } else {
                arrayComponents = new Z80BusComponentBase[ioPagedComponents[i].length + 1];
                int index = 0;
                for (Z80BusComponentBase componentCopy : ioPagedComponents[i]) {
                    arrayComponents[index] = componentCopy;
                    index++;
                }
                arrayComponents[index] = component;
            }
            ioPagedComponents[i] = arrayComponents;
        }

    }

    protected List<Z80BusComponentBase> getComponents() {
        return components;
    }

    public void outputComponentsList() {

        System.out.printf("MEM components list \n");
        for (int i = 0; i < 64; i++) {
            if (memPagedComponents[i] != null) {
                Z80BusComponentBase component = memPagedComponents[i];
                System.out.printf("Address space: %02x component: %s \n", i, component.getClass().getName());
            }
        }

        System.out.printf("IO components list \n");
        int j = 0;
        for (int i = 0; i < 256; i++) {
            if (ioPagedComponents[(i & 0x00FF)] != null) {
                for (Z80BusComponentBase component : ioPagedComponents[(i & 0x00FF)]) {
                    if (j == 0)
                        System.out.printf("Address: %02x ", i);
                    System.out.printf("component #%02x: %s ", j, component.getClass().getName());
                    j++;
                }
                j = 0;
                System.out.printf("\n");
            }
        }
    }

}
