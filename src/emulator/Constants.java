//Clase contenedora de datos constantes del emulador

public class Constants {

	// Constantes para identificar internamente interfaces o dispositivos (deviceId)
	public static final int ZXINTERFACE1        = 1;
	public static final int ZXINTERFACE2        = 2;
	public static final int ZXPRINTER           = 3;
	public static final int KEMPSTON            = 4;
	public static final int CURSORESINTERFACE   = 5;
	public static final int ZXMICRODRIVE1       = 6;
	public static final int ZXMICRODRIVE2       = 7;
	public static final int ZXMICRODRIVE3       = 8;
	public static final int ZXMICRODRIVE4       = 9;
	public static final int ZXMICRODRIVE5       = 10;
	public static final int ZXMICRODRIVE6       = 11;
	public static final int ZXMICRODRIVE7       = 12;
	public static final int ZXMICRODRIVE8       = 13;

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
	public static final int ROMCS_DYNAMIC   = 2; //El componente (interface) activa ROMCS de forma dinámica

	// Constantes para la velocidad del reloj
    public static final int CLOCK_SPEED_NORMAL      =  0;
    public static final int CLOCK_SPEED_UNLIMITED   = 99;

	// Constantes para las utilidades de los cartuchos de microdrive
	// - Tipo de formato de fichero que soporte el cartucho
    public static final int MDV_CART_FMT_TYPE_MDR      =  1;
    public static final int MDV_CART_FMT_TYPE_RMD      =  2;
	// - Tipo de cartucho: estandar, longitud a medida, tamaño a medida
	public static final int MDV_CART_TYPE_STD           =  0;
	public static final int MDV_CART_TYPE_CUSTOM_SIZE   =  1;
	public static final int MDV_CART_TYPE_CUSTOM_LENGTH =  2;

	
}