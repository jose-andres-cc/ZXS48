
public class Cursor extends Z80BusComponent implements Joystick {

	private byte joystickData1;
	private byte joystickData2;

	private Integer[][] buttonConverter;

	public Cursor() {
		super(Constants.IO_COMPONENT, 0xFE, 1);
		joystickData1 = 0;
		joystickData2 = 0;
		buttonConverter = new Integer[6][2];
		buttonConverter[Constants.JOYSTICK_RIGHT][0] = new Integer(0x04);
		buttonConverter[Constants.JOYSTICK_RIGHT][1] = new Integer(0xEF);
		buttonConverter[Constants.JOYSTICK_LEFT][0] = new Integer(0x10);
		buttonConverter[Constants.JOYSTICK_LEFT][1] = new Integer(0xF7);
		buttonConverter[Constants.JOYSTICK_DOWN][0] = new Integer(0x10);
		buttonConverter[Constants.JOYSTICK_DOWN][1] = new Integer(0xEF);
		buttonConverter[Constants.JOYSTICK_UP][0] = new Integer(0x08);
		buttonConverter[Constants.JOYSTICK_UP][1] = new Integer(0xEF);
		buttonConverter[Constants.JOYSTICK_FIRE][0] = new Integer(0x01);
		buttonConverter[Constants.JOYSTICK_FIRE][1] = new Integer(0xEF);

	}

	public void setData(int joystickButton, boolean status) {
		int buttonData = buttonConverter[joystickButton][0];
		int buttonMask = buttonConverter[joystickButton][1];
		if (status) {
			switch (buttonMask) {
				case 0xF7:
					joystickData1 |= (byte) buttonData;
					break;
				case 0xEF:
					joystickData2 |= (byte) buttonData;
					break;
			}
		} else {
			switch (buttonMask) {
				case 0xF7:
					joystickData1 &= (byte) ~buttonData;
					break;
				case 0xEF:
					joystickData2 &= (byte) ~buttonData;
					break;
			}
		}
		System.out.printf("Cursores.setData button:%02x mask:%02x status:%b joystickData1: %02x joystickData2: %02x\n",
				buttonData, buttonMask, status, joystickData1, joystickData2);
	}

	@Override
	public byte ioRead(int address) {
		byte returnIoRead = (byte) 0xff;
		byte row = (byte) ((address >> 8) ^ 0xFF);
		if ((row & 0x10) != 0) {
			returnIoRead = (byte) (~joystickData2 & returnIoRead);
		}
		if ((row & 0x08) != 0) {
			returnIoRead = (byte) (~joystickData1 & returnIoRead);
		}
		return (returnIoRead);
	}

	@Override
	public void ioWrite(int address, byte value) {
	}

};