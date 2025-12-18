
// Interface de joystick Kempston

public class Kempston extends Z80BusComponent implements Joystick {

	private byte kempstonData;
	private Integer[] buttonConverter;

	public Kempston() {
		// Inicialización en posición y espacio fijo de IO, sin dispositivo de memoria
		super(Constants.IO_COMPONENT, 0x1F, 1);
		kempstonData = 0;
		// Tabla de conversión de botones de joystick a bits de datos
		buttonConverter = new Integer[6]; // Valores de 1 a 5, reservamos 6 espacios
		buttonConverter[Constants.JOYSTICK_RIGHT] = Integer.valueOf(0x01); // KEMPSTON_RIGHT 0x01
		buttonConverter[Constants.JOYSTICK_LEFT] = Integer.valueOf(0x02); // KEMPSTON_LEFT 0x02
		buttonConverter[Constants.JOYSTICK_DOWN] = Integer.valueOf(0x04); // KEMPSTON_DOWN 0x04
		buttonConverter[Constants.JOYSTICK_UP] = Integer.valueOf(0x08); // KEMPSTON_UP 0x08
		buttonConverter[Constants.JOYSTICK_FIRE] = Integer.valueOf(0x10); // KEMPSTON_FIRE 0x10
	}

	// Métodos de interface con la entrada real
	public void setData(int joystickButton, boolean status) {
		int button = buttonConverter[joystickButton];

		if (status) {
			kempstonData |= (byte) button; // pulsar botón
		} else {
			kempstonData &= (byte) ~button; // liberar botón
		}
	}

	@Override
	public byte ioRead(int address) {
		return (kempstonData);
	}

	@Override
	public void ioWrite(int address, byte value) {
		// Do nothing
	}

};