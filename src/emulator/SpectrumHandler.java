
public class SpectrumHandler {

	private Spectrum spectrum;
	private ZX48Bus spectrumEdgeBus;
	private ConfigManager config;

	private static Kempston kempston;
	private static Cursor cursorInterface;
	private static ZXInterface2 zxIf2;
	private static Joystick joystickInterface;

	public SpectrumHandler(Spectrum spectrumHandled, ConfigManager spectrumConfig) {
		spectrum = spectrumHandled;
		config = spectrumConfig;
	}

	public void start() {
		spectrum.ASSEMBLE();
		spectrumEdgeBus = spectrum.getZ80Bus();
		this.plugInInterfaces();
		spectrum.POWER_ON();

		spectrumEdgeBus.outputComponentsList();

	}

	public void restart() {
		spectrum.POWER_OFF();
		spectrum.ASSEMBLE();
		spectrumEdgeBus = spectrum.getZ80Bus();
		this.plugInInterfaces();
		spectrum.POWER_ON();

		spectrumEdgeBus.outputComponentsList();
	}

	public void setJoystickStatus(int joystickButton, boolean status) {
		if (joystickInterface != null) {
			joystickInterface.setData(joystickButton, status);
		}
	}

	private void plugInInterfaces() {

		if (config.getBoolean("ZXSpectrum", "kempston", false)) {
			kempston = new Kempston();
			spectrumEdgeBus.addBusComponent(kempston);
			if (config.get("ZXSpectrum", "joystick_connect", "kempston").equals("kempston"))
				joystickInterface = kempston;
		}

		if (config.getBoolean("ZXSpectrum", "cursores", false)) {
			cursorInterface = new Cursor();
			spectrumEdgeBus.addBusComponent(cursorInterface);
			if (config.get("ZXSpectrum", "joystick_connect", "kempston").equals("cursores"))
				joystickInterface = cursorInterface;
		}

		if (config.getBoolean("ZXSpectrum", "zxinterface2", false)) {
			zxIf2 = new ZXInterface2();
			spectrumEdgeBus.addBusComponent(zxIf2);
			if (config.get("ZXSpectrum", "joystick_connect", "kempston").equals("sinclair"))
				joystickInterface = zxIf2;
		}

	}

	public void plugInObject(int interfaceId, ZXPlugInObject object) {
		switch (interfaceId) {
			case Constants.ZXINTERFACE2:
				zxIf2.insertCartridge((ZXInterface2Cartridge) object);
				break;
		}
	};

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

}