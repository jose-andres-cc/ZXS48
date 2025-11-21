
public class Kempston extends Z80BusComponent implements Joystick {

	private byte kempstonData;
	private Integer[] buttonConverter;

	public Kempston() {
		super(Constants.IO_COMPONENT, 0x1F, 1);
		kempstonData = 0;
		buttonConverter = new Integer[6];
		buttonConverter[Constants.JOYSTICK_RIGHT] = new Integer(0x01);
		buttonConverter[Constants.JOYSTICK_LEFT] = new Integer(0x02);
		buttonConverter[Constants.JOYSTICK_DOWN] = new Integer(0x04);
		buttonConverter[Constants.JOYSTICK_UP] = new Integer(0x08);
		buttonConverter[Constants.JOYSTICK_FIRE] = new Integer(0x10);
	}

	public void setData(int joystickButton, boolean status) {
		int button = buttonConverter[joystickButton];

		if (status) {
			kempstonData |= (byte) button;
		} else {
			kempstonData &= (byte) ~button;
		}
	}

	@Override
	public byte ioRead(int address) {
		return (kempstonData);
	}

	@Override
	public void ioWrite(int address, byte value) {
	}

};