import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

class ZX48Bus extends Z80Bus {
    private Z80BusComponentBase[][] memROMPagedComponents;
    private int ROMPagedIndex = 0;

    public ZX48Bus() {
        super();
    }

    @Override
    protected void onComponentsUpdated() {

        memROMPagedComponents = new Z80BusComponentBase[1][];
        Arrays.fill(memPagedComponents, null);
        Arrays.fill(ioPagedComponents, null);

        int ROMComponentsIndex = 0;

        List<Z80BusComponentBase> components = getComponents();

        for (Z80BusComponentBase component : components) {
            if (component != null) {
                if (component.getMemStartAddress() != 0 || component.getMemRegionSize() != 0) {
                    int start = component.getMemStartAddress() / 1024;
                    int end = start + (component.getMemRegionSize() / 1024);
                    if (start >= 16) {
                        for (int i = start; i < end; i++) {
                            memPagedComponents[i] = component;
                        }
                    } else {
                        ZX48ROMCS ROMCSComponent = (ZX48ROMCS) component;

                        Z80BusComponentBase[] arrayROMPaged = new Z80BusComponentBase[16];
                        Arrays.fill(arrayROMPaged, null);
                        for (int i = start; i < end; i++) {
                            arrayROMPaged[i] = component;
                        }
                        int ROMPos = 0;
                        if (ROMCSComponent.isInternalROM()) {
                            ROMPos = 0;
                            if (ROMPagedIndex == 0) {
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
                                ROMPagedIndex = ROMComponentsIndex;
                                int index = 0;
                                for (Z80BusComponentBase componentsCopy : arrayROMPaged) {
                                    memPagedComponents[index] = arrayROMPaged[index];
                                    index++;
                                }
                            }
                        }

                        Z80BusComponentBase[][] newMemROMPagedComponents = new Z80BusComponentBase[ROMPos + 1][16];
                        if (ROMPos >= 1) {
                            int index = 0;
                            for (Z80BusComponentBase[] pagedComponentsCopy : memROMPagedComponents) {
                                newMemROMPagedComponents[index] = pagedComponentsCopy;
                                index++;
                            }
                        }

                        newMemROMPagedComponents[ROMPos] = arrayROMPaged;
                        memROMPagedComponents = newMemROMPagedComponents;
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

    public boolean getInternalROM() {
        return (ROMPagedIndex == 0);
    }

}
