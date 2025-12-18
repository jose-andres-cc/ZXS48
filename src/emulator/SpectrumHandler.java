
// Manejador, gestor o como lo queramos llamar del Spectrum. Funciones:
// - Conectar los periféricos al Spectrum
// - Hacer de pasarela de interacciones de usuario entre el host (SpectrumLauncher) y los periféricos
// - Operar sobre los periféricos (insertar ROMs, conectar cintas, discos, etc.)
// - Manejar las operaciones básicas del Spectrum: start, restart, reset

// Notas
// Connector de Cassete:La cinta debería pasar por aquí, pero al ser una trampa (trap) sería una de las excepciones.
// 		De hecho tiene sentido porque el Spectrum si tiene "conector de cintas", el jack correspondiente.
// 		Parte de las funcionalidades se pueden intentar pasar aquí

public class SpectrumHandler {

	private Spectrum spectrum;
	private ZX48Bus spectrumEdgeBus;
	private ConfigManager config;

	private static Kempston kempston; // Interface de joystick Kempston
	private static Cursor cursorInterface; // Interface de joystick con cursores
	private static ZXInterface2 zxIf2; // Interface 2 joystick + cartucho ROM
	private static Joystick joystickInterface; // Currrent connected Joystick, only one at the moment
	private static ZXPrinter zxPrinter; //ZXPrinter

	public SpectrumHandler(Spectrum spectrumHandled, ConfigManager spectrumConfig) {
		spectrum = spectrumHandled;
		config = spectrumConfig;
	}

	// Arrancar el Spectrum
	// - lo creamos (Z80 + ULA + memoria + salida de video)
	// - le conectamos los periféricos
	// - le damos 'tensión' -> POWER-ON
	public void start() {
		spectrum.ASSEMBLE();
		spectrumEdgeBus = spectrum.getZ80Bus();
		this.plugInInterfaces();
		spectrum.POWER_ON();

		// Comprobacion
		spectrumEdgeBus.outputComponentsList();
	}

	// Y el restart sería similar:
	// - le quitamos 'tensión'
	// - lo creamos (Z80 + ULA + memoria + salida de video)
	// - le conectamos los periféricos
	// - le damos 'tensión' -> POWER-ON
	public void restart() {
		spectrum.POWER_OFF();
		spectrum.ASSEMBLE();
		spectrumEdgeBus = spectrum.getZ80Bus();
		this.plugInInterfaces();
		spectrum.POWER_ON();

		// Comprobacion
		spectrumEdgeBus.outputComponentsList();
	}

	// --------------------------------------------------------------------------
	// setJoystickStatus
	// Transmite las pulsaciones del joystick simulado en teclado al interface que
	// esté conectado
	public void setJoystickStatus(int joystickButton, boolean status) {
		if (joystickInterface != null) {
			joystickInterface.setData(joystickButton, status);
		}
	}

	// Conecta los interfaces que se ayan elegido al bus del ZXSpectrum
	private void plugInInterfaces() {

		// Interface de joystick Kempston
		if (config.getBoolean("ZXSpectrum", "kempston", false)) {
			kempston = new Kempston(); // Kempston interface
			spectrumEdgeBus.addBusComponent(kempston);
			// Asignación de a que interface está conectado el joystick
			// Joystick connected to kempston
			if (config.get("ZXSpectrum", "joystick_connect", "kempston").equals("kempston"))
				joystickInterface = kempston;
		}

		// Interface de joystick Cursor (cursores) -> Protek/AGF/Cursor
		if (config.getBoolean("ZXSpectrum", "cursores", false)) {
			cursorInterface = new Cursor(); // Cursor interface
			spectrumEdgeBus.addBusComponent(cursorInterface);
			// Asignación de a que interface está conectado el joystick
			// Joystick connected to cursores
			if (config.get("ZXSpectrum", "joystick_connect", "kempston").equals("cursores"))
				joystickInterface = cursorInterface;
		}

		// ZX Interface2
		if (config.getBoolean("ZXSpectrum", "zxinterface2", false)) {
			zxIf2 = new ZXInterface2(); // ZX Interface 2
			spectrumEdgeBus.addBusComponent(zxIf2);
			// Joystick connected to Sinclair Interface2
			if (config.get("ZXSpectrum", "joystick_connect", "kempston").equals("sinclair"))
				joystickInterface = zxIf2;
		}

		// ZXPrinter
		if (config.getBoolean("ZXSpectrum", "zxprinter", false)) {
			zxPrinter = new ZXPrinter();
			spectrumEdgeBus.addBusComponent(zxPrinter);
			// ZX Printer directorio de salida
			String directorio = config.get("ZXSpectrum", "zx_printer_output_directory", "none");
			if (!directorio.equals("none"))
				zxPrinter.setConfiguration("zx_printer_output_directory", directorio);
			// ZX Printer output mode
			String outputMode = config.get("ZXSpectrum", "zx_printer_output_mode", "auto");
			zxPrinter.setConfiguration("zx_printer_output_mode", outputMode);
		}		

	}

	// SpectrumHandler
	// Gestión de la inserción de un objeto en un interface
	// interfaceId => identificador del interface
	// objectId => identificador del objeto
	// object => objeto a insertar en el interface
	public void plugInObject(int interfaceId, ZXPlugInObject object) {
		switch (interfaceId) {
			case Constants.ZXINTERFACE2:
				zxIf2.insertCartridge((ZXInterface2Cartridge) object);
				break;
		}
	};

	// Gestión de conectar "algo" a un interface
	// interfaceId => identificador del interface
	// objectId => identificador del objeto
	public void plugInObject(int interfaceId, int objectId) {
		switch (interfaceId) {
			case Constants.ZXINTERFACE2:
				if ((objectId == Constants.JOYSTICK_DEVICE) && config.getBoolean("ZXSpectrum", "zxinterface2", false))
					joystickInterface = zxIf2;
				break;
			case Constants.KEMPSTON:
				if ((objectId == Constants.JOYSTICK_DEVICE) && config.getBoolean("ZXSpectrum", "kempston", false))
					joystickInterface = kempston;
				break;
			case Constants.CURSORESINTERFACE:
				if ((objectId == Constants.JOYSTICK_DEVICE) && config.getBoolean("ZXSpectrum", "cursores", false))
					joystickInterface = cursorInterface;
				break;
		}
	};

	// Gestión de configurar "algo" en un interface, lo ampliamos a que sea "pulsar un boton"
	// interfaceId => identificador del interface
	// elemnt, data => datos de tipo string que se les pasa al interface
	public void pluggedObjectConfigure(int interfaceId, String element, String data) {
		switch (interfaceId) {
			case Constants.ZXPRINTER:
				if (config.getBoolean("ZXSpectrum", "zxprinter", false))
					zxPrinter.setConfiguration(element, data);
				break;
		}
	};

	// modelo SpectrumHandler.pluggedObjectGet(Constants.ZXPRINTER,
	// Constants.ZXPRINTER_OUTPUT);
	// Método get sobre objetos conectados al bus
	public Object pluggedObjectGet(int interfaceId, int elementId) {
		Object returnObject;
		returnObject = null;
		switch (interfaceId) {
			case Constants.ZXPRINTER:
				if (config.getBoolean("ZXSpectrum", "zxprinter", false))
					// No verificamos el elementId porque solo tenemos uno de momento
					returnObject = zxPrinter.getPrinterOutput();
				break;
		}
		return returnObject;
	}

}