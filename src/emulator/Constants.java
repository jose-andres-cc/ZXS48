//Clase contenedora de datos constantes del emulador

public class Constants {

	// Constantes para identificar internamente interfaces (interfaceId)
	public static final int ZXINTERFACE1        = 1;
	public static final int ZXINTERFACE2        = 2;
	public static final int ZXPRINTER           = 3;
	public static final int KEMPSTON            = 4;
	public static final int CURSORESINTERFACE   = 5;

	// Constantes para identificar internamente objetos conectables (objectId)
	public static final int JOYSTICK_DEVICE	 	= 1;

	// Constantes para identificar internamente objetos devueltos por un interface (elementId)
	public static final int ZXPRINTER_OUTPUT    = 1;

	//Constantes para el dispositivo joystick
	public static final int JOYSTICK_RIGHT 	= 1;
	public static final int JOYSTICK_LEFT 	= 2;
	public static final int JOYSTICK_DOWN	= 3;
	public static final int JOYSTICK_UP		= 4;
	public static final int JOYSTICK_FIRE	= 5;

	// Constantes para la clase Bus y herederas
	// - Resultados de la llamada para añadir componente
    public static final int RESULT_OK                   = 0;
    public static final int RESULT_ERROR_ALREADY_EXISTS = 1;
    public static final int RESULT_ERROR_NOT_FOUND      = 2;
	// - Tipos de componente del bus
	public static final int MEM_COMPONENT   = 1;
	public static final int IO_COMPONENT    = 2;
	public static final int Z80_BUS         = 3;
	// - Tipos de gestion ROMCS
	public static final int ROMCS_PERMANENT = 1; //El componente (interface) activa ROMCS de forma permanente

	// Constantes para la velocidad del reloj
    public static final int CLOCK_SPEED_NORMAL      =  0;
    public static final int CLOCK_SPEED_UNLIMITED   = 99;

	 
}