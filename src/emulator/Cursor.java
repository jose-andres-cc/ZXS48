//Interface Cursor/Protek/AGF:
// Un interface de joystick
// asociado a los cursores del teclado:
// - https://www.retroisle.com/general/spectrum_joysticks.php
// - https://retroinvaders.com/index.php/es/138115/protek-joystick-interface-para-zx-spectrum-1983
// Hay que responder a dos puertos diferentes
//  F7FE -> 1111 0111 1111 1110 => teclas 1 al 5
//  EFFE -> 1110 1111 1111 1110 => teclas 6 al 0
// https://worldofspectrum.org/faq/reference/48kreference.htm#PortFE
//  JOYSTICK_RIGHT        key 8	-> bit 2 & A12 low
//  JOYSTICK_LEFT         key 5 -> bit 4 & A11 low
//  JOYSTICK_DOWN         key 6	-> bit 4 & A12 low
//  JOYSTICK_UP           key 7	-> bit 3 & A12 low
//  JOYSTICK_FIRE         key 0	-> bit 0 & A12 low

public class Cursor extends Z80BusComponent implements Joystick {

	private byte joystickData1; // puerto F7
	private byte joystickData2; // puerto EF

	private Integer[][] buttonConverter;

	public Cursor() {
		// Inicialización en posición y espacio fijo
		super(Constants.IO_COMPONENT, 0xFE, 1);
		joystickData1 = 0;
		joystickData2 = 0;
		buttonConverter = new Integer[6][2]; // Valores de 1 a 5, contienen dato [0] y su máscara [1]
		buttonConverter[Constants.JOYSTICK_RIGHT][0] = Integer.valueOf(0x04); // JOYSTICK_RIGHT key 8 -> bit 2 & A12 low
		buttonConverter[Constants.JOYSTICK_RIGHT][1] = Integer.valueOf(0xEF);
		buttonConverter[Constants.JOYSTICK_LEFT][0] = Integer.valueOf(0x10); // JOYSTICK_LEFT key 5 -> bit 4 & A11 low
		buttonConverter[Constants.JOYSTICK_LEFT][1] = Integer.valueOf(0xF7);
		buttonConverter[Constants.JOYSTICK_DOWN][0] = Integer.valueOf(0x10); // JOYSTICK_DOWN key 6 -> bit 4 & A12 low
		buttonConverter[Constants.JOYSTICK_DOWN][1] = Integer.valueOf(0xEF);
		buttonConverter[Constants.JOYSTICK_UP][0] = Integer.valueOf(0x08); // JOYSTICK_UP key 7 -> bit 3 & A12 low
		buttonConverter[Constants.JOYSTICK_UP][1] = Integer.valueOf(0xEF);
		buttonConverter[Constants.JOYSTICK_FIRE][0] = Integer.valueOf(0x01); // JOYSTICK_FIRE key 0 -> bit 0 & A12 low
		buttonConverter[Constants.JOYSTICK_FIRE][1] = Integer.valueOf(0xEF);

	}

	// Métodos de interface con la entrada real
	// Para el interface de joystick con cursores
	// Hay que responder a dos puertos diferentes
	public void setData(int joystickButton, boolean status) {
		// Dato del boton
		int buttonData = buttonConverter[joystickButton][0];
		int buttonMask = buttonConverter[joystickButton][1];
		if (status) // click
		{
			switch (buttonMask) {
				case 0xF7:
					joystickData1 |= (byte) buttonData;
					break;
				case 0xEF:
					joystickData2 |= (byte) buttonData;
					break;
			}
		} else // release
		{
			switch (buttonMask) {
				case 0xF7:
					joystickData1 &= (byte) ~buttonData;
					break;
				case 0xEF:
					joystickData2 &= (byte) ~buttonData;
					break;
			}
		}
	}

	@Override
	public byte ioRead(int address) {
		byte returnIoRead = (byte) 0xff;
		// Solo hay que responder por la fila superior del teclado parte derecha
		byte row = (byte) ((address >> 8) ^ 0xFF);
		if ((row & 0x10) != 0) // selecciona la fila superior del teclado parte derecha
		{
			returnIoRead = (byte) (~joystickData2 & returnIoRead); // Negamos antes de devolver el dato
		}
		if ((row & 0x08) != 0) // selecciona la fila superior del teclado parte izquierda
		{
			returnIoRead = (byte) (~joystickData1 & returnIoRead); // Negamos antes de devolver el dato
		}
		return (returnIoRead);
	}

	@Override
	public void ioWrite(int address, byte value) {
		// Do nothing
	}

};