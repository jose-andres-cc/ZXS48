//Interface2:
// Dos conectores de joystick (de los cuales solo puedo usar uno de momento)
// Soporte para cartuchos ROM
//
// Solo damos soporte de momento para el joystick 1 (teclas de 6 a 0) (IN 61438 -> EFFE)
//  EFFE -> 1110 1111 1111 1110
// https://worldofspectrum.org/faq/reference/48kreference.htm#PortFE
// JOYSTICK_RIGHT        key 7	-> bit 3
// JOYSTICK_LEFT         key 6	-> bit 4
// JOYSTICK_DOWN         key 8	-> bit 2
// JOYSTICK_UP           key 9	-> bit 1
// JOYSTICK_FIRE         key 0	-> bit 0

public class ZXInterface2 extends Z80BusComponent implements Joystick, ZX48ROMCS {

	private byte joystickData;

	private Integer[] buttonConverter;

	// Los siguientes elementos son estáticos, permanecen más allá de un RESET o un
	// RESTART
	private static boolean insertedCartridge = false;
	private static ZXInterface2Cartridge cartridge;
	private static int dataStartAddress = 0;
	private static int dataRegionSize = 0;

	public ZXInterface2() {
		// Inicialización en posición y espacio fijo
		super(dataStartAddress, dataRegionSize, 0xFE, 1);
		joystickData = 0;
		buttonConverter = new Integer[6]; // Valores de 1 a 5
		buttonConverter[Constants.JOYSTICK_RIGHT] = Integer.valueOf(0x08); // JOYSTICK_RIGHT key 7 -> bit 3
		buttonConverter[Constants.JOYSTICK_LEFT] = Integer.valueOf(0x10); // JOYSTICK_LEFT key 6 -> bit 4
		buttonConverter[Constants.JOYSTICK_DOWN] = Integer.valueOf(0x04); // JOYSTICK_DOWN key 8 -> bit 2
		buttonConverter[Constants.JOYSTICK_UP] = Integer.valueOf(0x02); // JOYSTICK_UP key 9 -> bit 1
		buttonConverter[Constants.JOYSTICK_FIRE] = Integer.valueOf(0x01); // JOYSTICK_FIRE key 0 -> bit 0

	}

	// Métodos de interface con la entrada real
	@Override
	public void setData(int joystickButton, boolean status) {
		int if2Button = buttonConverter[joystickButton];
		if (status) // click
		{
			joystickData |= (byte) if2Button;
		} else // release
		{
			joystickData &= (byte) ~if2Button;
		}
	}

	@Override
	public byte ioRead(int address) {
		// Solo hay que responder por la fila superior del teclado parte derecha
		byte row = (byte) ((address >> 8) ^ 0xFF);
		if ((row & 0x10) != 0) // selecciona la fila superior del teclado parte derecha
		{
			return ((byte) (~joystickData & 0xff)); // Negamos antes de devolver el dato
		}
		return ((byte) 0xFF);
	}

	@Override
	public void ioWrite(int address, byte value) {
		// Do nothing
	}

	public static void insertCartridge(ZXInterface2Cartridge c) {
		if (c != null) {
			// Insertar cartucho
			cartridge = c;
			insertedCartridge = true;
			dataStartAddress = 0;
			dataRegionSize = 16384;
			System.out.printf("insertCartridge type %s %d %d\n", ((ZXPlugInObject) cartridge).getZXType(),
					dataStartAddress, dataRegionSize);
		} else {
			// Extraer cartucho
			cartridge = null;
			insertedCartridge = false;
			dataStartAddress = 0;
			dataRegionSize = 0;
		}

	}

	public boolean isCartridgeInserted() {
		return insertedCartridge;
	}

	@Override
	public void memWrite(int address, byte value) {
		// Es ROM, no hacemos nada
	}

	// Método para leer un valor desde una dirección específica
	@Override
	public byte memRead(int address) {
		return cartridge.read(address & 0x3FFF);
	}

	@Override
	public byte memReadOpCode(int address) {
		return cartridge.read(address & 0x3FFF);
	}

	@Override
	public int getROMCSType() {
		return Constants.ROMCS_PERMANENT;
	}

	@Override
	public boolean isInternalROM() {
		return false;
	}

};