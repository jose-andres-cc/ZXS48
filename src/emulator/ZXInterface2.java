
public class ZXInterface2 extends Z80BusComponent implements Joystick, ZX48ROMCS {

	private byte joystickData;

	private Integer[] buttonConverter;

	private static boolean insertedCartridge = false;
	private static ZXInterface2Cartridge cartridge;

	private static int dataStartAddress = 0;
	private static int dataRegionSize = 0;

	public ZXInterface2() {
		super(dataStartAddress, dataRegionSize, 0xFE, 1);
		joystickData = 0;
		buttonConverter = new Integer[6];
		buttonConverter[Constants.JOYSTICK_RIGHT] = new Integer(0x08);
		buttonConverter[Constants.JOYSTICK_LEFT] = new Integer(0x10);
		buttonConverter[Constants.JOYSTICK_DOWN] = new Integer(0x04);
		buttonConverter[Constants.JOYSTICK_UP] = new Integer(0x02);
		buttonConverter[Constants.JOYSTICK_FIRE] = new Integer(0x01);

	}

	@Override
	public void setData(int joystickButton, boolean status) {
		int if2Button = buttonConverter[joystickButton];
		if (status) {
			joystickData |= (byte) if2Button;
		} else {
			joystickData &= (byte) ~if2Button;
		}
	}

	@Override
	public byte ioRead(int address) {
		byte row = (byte) ((address >> 8) ^ 0xFF);
		if ((row & 0x10) != 0) {
			return ((byte) (~joystickData & 0xff));
		}
		return ((byte) 0xFF);
	}

	@Override
	public void ioWrite(int address, byte value) {
	}

	public static void insertCartridge(ZXInterface2Cartridge c) {
		if (c != null) {
			cartridge = c;
			insertedCartridge = true;
			dataStartAddress = 0;
			dataRegionSize = 16384;
		} else {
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
	}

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