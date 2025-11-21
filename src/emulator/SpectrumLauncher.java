import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.collections.ObservableList;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.layout.BorderPane;
import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.stage.Stage;
import javafx.stage.FileChooser;
import javafx.event.Event;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SpectrumLauncher extends Application {

	private static ConfigManager config;
	private static Spectrum Spectrum;
	private static SpectrumHandler SpectrumHandler;
	private Stage spectrumStage;
	private static Stage launcherStage;
	private static Parent launcherRoot;

	private static boolean keyboardSpectrumPlus;
	private static boolean joystickDeviceCursors;
	private static boolean joystickDeviceKeypad;

	@Override
	public void start(Stage stage) {
		spectrumStage = stage;

		stage.setOnCloseRequest(e -> Platform.exit());

		Spectrum = new Spectrum();

		Spectrum.setConfigData(config);

		SpectrumHandler = new SpectrumHandler(Spectrum, config);

		SpectrumHandler.start();

		launcherStage = new Stage();

		try {
			FXMLLoader loader = new FXMLLoader(getClass().getResource("SpectrumLauncherMenu.fxml"));
			launcherRoot = loader.load();

			launcherStage.setScene(new Scene(launcherRoot, 600, 400));
			launcherStage.show();
			Label zxClockLabelOnMenu = (Label) launcherRoot.lookup("#zxClockLabel");
			zxClockLabelOnMenu.setText("Hz: 0");
			ZXClock.setZXClockLabel(zxClockLabelOnMenu);

			MenuBar mainMenuBar = (MenuBar) launcherRoot.lookup("#mainMenuBar");
			setConfigOnMenuBar(mainMenuBar);

		} catch (Exception e) {
			e.printStackTrace();
		}

		Scene scene = new Scene(Spectrum);

		scene.setOnKeyPressed(event -> handleKeyPress(event.getCode().toString()));
		scene.setOnKeyReleased(event -> handleKeyRelease(event.getCode().toString()));

		stage.setTitle("Spectrum Example");

		stage.setScene(scene);

		stage.show();

		launcherStage.setX(0);
		launcherStage.setY(0);

	}

	@FXML
	private void handleMenuOption(Event evento) {
		MenuItem menuElem = (MenuItem) evento.getSource();
		switch (menuElem.getId()) {
			case "tapeLoad":
				onSelectTape();
				break;
			case "tapeSave":
				onSaveTape();
				break;
			case "reset":
				onReset();
				break;
			case "restart":
				onRestart();
				break;
			case "exit":
				Platform.exit();
				break;
			case "acelerar":
				Spectrum.setClockSpeed(Constants.CLOCK_SPEED_UNLIMITED);
				break;
			case "normal":
				Spectrum.setClockSpeed(Constants.CLOCK_SPEED_NORMAL);
				break;
			case "interfaceKempstonOnOff":
				onManageKempston((RadioMenuItem) menuElem);
				break;
			case "interfaceCursoresOnOff":
				onManageCursores((RadioMenuItem) menuElem);
				break;
			case "interface2OnOff":
				onManageZXInterface2((RadioMenuItem) menuElem);
				break;
			case "interface2Load":
				onSelectZXInterface2Rom(true);
				break;
			case "interface2Cartridge":
				onSelectZXInterface2Rom(false);
				break;
			case "joystickNone":
				onSelectJoystick("none");
				break;
			case "joystickCursors":
				onSelectJoystick("cursors");
				break;
			case "joystickKeypad":
				onSelectJoystick("keypad");
				break;
			case "joystickConnectKempston":
				onConnectJoystick("kempston");
				break;
			case "joystickConnectCursores":
				onConnectJoystick("cursores");
				break;
			case "joystickConnectSinclair":
				onConnectJoystick("sinclair");
				break;

		}
	}

	private void handleKeyPress(String key) {
		switch (key) {
			case "DIGIT1":
				Spectrum.pressKey(0, 0);
				break;
			case "DIGIT2":
				Spectrum.pressKey(0, 1);
				break;
			case "DIGIT3":
				Spectrum.pressKey(0, 2);
				break;
			case "DIGIT4":
				Spectrum.pressKey(0, 3);
				break;
			case "DIGIT5":
				Spectrum.pressKey(0, 4);
				break;
			case "DIGIT6":
				Spectrum.pressKey(0, 5);
				break;
			case "DIGIT7":
				Spectrum.pressKey(0, 6);
				break;
			case "DIGIT8":
				Spectrum.pressKey(0, 7);
				break;
			case "DIGIT9":
				Spectrum.pressKey(0, 8);
				break;
			case "DIGIT0":
				Spectrum.pressKey(0, 9);
				break;
			case "Q":
				Spectrum.pressKey(1, 0);
				break;
			case "W":
				Spectrum.pressKey(1, 1);
				break;
			case "E":
				Spectrum.pressKey(1, 2);
				break;
			case "R":
				Spectrum.pressKey(1, 3);
				break;
			case "T":
				Spectrum.pressKey(1, 4);
				break;
			case "Y":
				Spectrum.pressKey(1, 5);
				break;
			case "U":
				Spectrum.pressKey(1, 6);
				break;
			case "I":
				Spectrum.pressKey(1, 7);
				break;
			case "O":
				Spectrum.pressKey(1, 8);
				break;
			case "P":
				Spectrum.pressKey(1, 9);
				break;

			case "A":
				Spectrum.pressKey(2, 0);
				break;
			case "S":
				Spectrum.pressKey(2, 1);
				break;
			case "D":
				Spectrum.pressKey(2, 2);
				break;
			case "F":
				Spectrum.pressKey(2, 3);
				break;
			case "G":
				Spectrum.pressKey(2, 4);
				break;
			case "H":
				Spectrum.pressKey(2, 5);
				break;
			case "J":
				Spectrum.pressKey(2, 6);
				break;
			case "K":
				Spectrum.pressKey(2, 7);
				break;
			case "L":
				Spectrum.pressKey(2, 8);
				break;
			case "ENTER":
				Spectrum.pressKey(2, 9);
				break;
			case "SHIFT":
				Spectrum.pressKey(3, 0);
				break;
			case "Z":
				Spectrum.pressKey(3, 1);
				break;
			case "X":
				Spectrum.pressKey(3, 2);
				break;
			case "C":
				Spectrum.pressKey(3, 3);
				break;
			case "V":
				Spectrum.pressKey(3, 4);
				break;
			case "B":
				Spectrum.pressKey(3, 5);
				break;
			case "N":
				Spectrum.pressKey(3, 6);
				break;
			case "M":
				Spectrum.pressKey(3, 7);
				break;
			case "CONTROL":
				Spectrum.pressKey(3, 8);
				break;
			case "SPACE":
				Spectrum.pressKey(3, 9);
				break;

			case "BACK_SPACE":
				Spectrum.pressKey(3, 0);
				Spectrum.pressKey(0, 9);
				break;
			case "ESCAPE":
				Spectrum.pressKey(3, 0);
				Spectrum.pressKey(3, 9);
				break;

			case "COMMA":
				Spectrum.pressKey(3, 8);
				Spectrum.pressKey(3, 6);
				break;

			case "PERIOD":
				Spectrum.pressKey(3, 8);
				Spectrum.pressKey(3, 7);
				break;

			case "MINUS":
				Spectrum.pressKey(3, 8);
				Spectrum.pressKey(2, 6);
				break;

			case "LEFT":
				if (keyboardSpectrumPlus) {
					Spectrum.pressKey(3, 0);
					Spectrum.pressKey(0, 4);
				} else if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_LEFT, true);
				}
				break;
			case "DOWN":
				if (keyboardSpectrumPlus) {
					Spectrum.pressKey(3, 0);
					Spectrum.pressKey(0, 5);
				} else if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_DOWN, true);
				}
				break;
			case "UP":
				if (keyboardSpectrumPlus) {
					Spectrum.pressKey(3, 0);
					Spectrum.pressKey(0, 6);
				} else if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_UP, true);
				}
				break;
			case "RIGHT":
				if (keyboardSpectrumPlus) {
					Spectrum.pressKey(3, 0);
					Spectrum.pressKey(0, 7);
				} else if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_RIGHT, true);
				}
				break;

			case "ALT":
				if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_FIRE, true);
				}
				break;

			case "NUMPAD6":
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_RIGHT, true);
				}
				break;
			case "NUMPAD4":
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_LEFT, true);
				}
				break;
			case "NUMPAD2":
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_DOWN, true);
				}
				break;
			case "NUMPAD8":
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_UP, true);
				}
				break;
			case "NUMPAD0":
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_FIRE, true);
				}
				break;

		}

	}

	private void handleKeyRelease(String key) {

		switch (key) {
			case "DIGIT1":
				Spectrum.releaseKey(0, 0);
				break;
			case "DIGIT2":
				Spectrum.releaseKey(0, 1);
				break;
			case "DIGIT3":
				Spectrum.releaseKey(0, 2);
				break;
			case "DIGIT4":
				Spectrum.releaseKey(0, 3);
				break;
			case "DIGIT5":
				Spectrum.releaseKey(0, 4);
				break;
			case "DIGIT6":
				Spectrum.releaseKey(0, 5);
				break;
			case "DIGIT7":
				Spectrum.releaseKey(0, 6);
				break;
			case "DIGIT8":
				Spectrum.releaseKey(0, 7);
				break;
			case "DIGIT9":
				Spectrum.releaseKey(0, 8);
				break;
			case "DIGIT0":
				Spectrum.releaseKey(0, 9);
				break;
			case "Q":
				Spectrum.releaseKey(1, 0);
				break;
			case "W":
				Spectrum.releaseKey(1, 1);
				break;
			case "E":
				Spectrum.releaseKey(1, 2);
				break;
			case "R":
				Spectrum.releaseKey(1, 3);
				break;
			case "T":
				Spectrum.releaseKey(1, 4);
				break;
			case "Y":
				Spectrum.releaseKey(1, 5);
				break;
			case "U":
				Spectrum.releaseKey(1, 6);
				break;
			case "I":
				Spectrum.releaseKey(1, 7);
				break;
			case "O":
				Spectrum.releaseKey(1, 8);
				break;
			case "P":
				Spectrum.releaseKey(1, 9);
				break;
			case "A":
				Spectrum.releaseKey(2, 0);
				break;
			case "S":
				Spectrum.releaseKey(2, 1);
				break;
			case "D":
				Spectrum.releaseKey(2, 2);
				break;
			case "F":
				Spectrum.releaseKey(2, 3);
				break;
			case "G":
				Spectrum.releaseKey(2, 4);
				break;
			case "H":
				Spectrum.releaseKey(2, 5);
				break;
			case "J":
				Spectrum.releaseKey(2, 6);
				break;
			case "K":
				Spectrum.releaseKey(2, 7);
				break;
			case "L":
				Spectrum.releaseKey(2, 8);
				break;
			case "ENTER":
				Spectrum.releaseKey(2, 9);
				break;
			case "SHIFT":
				Spectrum.releaseKey(3, 0);
				break;
			case "Z":
				Spectrum.releaseKey(3, 1);
				break;
			case "X":
				Spectrum.releaseKey(3, 2);
				break;
			case "C":
				Spectrum.releaseKey(3, 3);
				break;
			case "V":
				Spectrum.releaseKey(3, 4);
				break;
			case "B":
				Spectrum.releaseKey(3, 5);
				break;
			case "N":
				Spectrum.releaseKey(3, 6);
				break;
			case "M":
				Spectrum.releaseKey(3, 7);
				break;
			case "CONTROL":
				Spectrum.releaseKey(3, 8);
				break;
			case "SPACE":
				Spectrum.releaseKey(3, 9);
				break;

			case "BACK_SPACE":
				Spectrum.releaseKey(3, 0);
				Spectrum.releaseKey(0, 9);
				break;
			case "ESCAPE":
				Spectrum.releaseKey(3, 0);
				Spectrum.releaseKey(3, 9);
				break;

			case "COMMA":
				Spectrum.releaseKey(3, 8);
				Spectrum.releaseKey(3, 6);
				break;
			case "PERIOD":
				Spectrum.releaseKey(3, 8);
				Spectrum.releaseKey(3, 7);
				break;
			case "MINUS":
				Spectrum.releaseKey(3, 8);
				Spectrum.releaseKey(2, 6);
				break;

			case "LEFT":
				if (keyboardSpectrumPlus) {
					Spectrum.releaseKey(3, 0);
					Spectrum.releaseKey(0, 4);
				} else if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_LEFT, false);
				}
				break;
			case "DOWN":
				if (keyboardSpectrumPlus) {
					Spectrum.releaseKey(3, 0);
					Spectrum.releaseKey(0, 5);
				} else if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_DOWN, false);
				}
				break;
			case "UP":
				if (keyboardSpectrumPlus) {
					Spectrum.releaseKey(3, 0);
					Spectrum.releaseKey(0, 6);
				} else if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_UP, false);
				}
				break;
			case "RIGHT":
				if (keyboardSpectrumPlus) {
					Spectrum.releaseKey(3, 0);
					Spectrum.releaseKey(0, 7);
				} else if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_RIGHT, false);
				}
				break;

			case "ALT":
				if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_FIRE, false);
				}
				break;

			case "NUMPAD6":
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_RIGHT, false);
				}
				break;
			case "NUMPAD4":
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_LEFT, false);
				}
				break;
			case "NUMPAD2":
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_DOWN, false);
				}
				break;
			case "NUMPAD8":
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_UP, false);
				}
				break;
			case "NUMPAD0":
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_FIRE, false);
				}
				break;

		}
	}

	private void onReset() {
		Spectrum.reset();
	}

	private void onRestart() {
		SpectrumHandler.restart();
	}

	private void onSelectTape() {
		String directorio;

		FileChooser fileChooser = new FileChooser();
		fileChooser.getExtensionFilters().addAll(new FileChooser.ExtensionFilter("Tap Files", "*.tap"),
				new FileChooser.ExtensionFilter("Tzx Files", "*.tzx"));
		directorio = config.get("SpectrumLauncher", "cassette_directory", "none");
		if (!directorio.equals("none"))
			fileChooser.setInitialDirectory(new File(directorio));
		File selectedFile = fileChooser.showOpenDialog(spectrumStage);
		if (selectedFile == null)
			return;

		String fileName = selectedFile.getAbsolutePath();
		System.out.printf("Cargando %s\n", fileName);
		try {
			TapeFile tape;
			tape = null;
			if (fileName.toLowerCase().endsWith(".tap"))
				tape = new TapFile();
			else if (fileName.toLowerCase().endsWith(".tzx"))
				tape = new TzxFile();
			if (tape != null) {
				tape.open(fileName);
				Spectrum.setTape(tape);
			}

			if (!directorio.equals(selectedFile.getParent())) {
				config.set("SpectrumLauncher", "cassette_directory", selectedFile.getParent());
			}
		} catch (Exception e) {
			System.out.println("Unable to load tape file");
		}
	}

	private void onSaveTape() {
		FileChooser fileChooser = new FileChooser();
		fileChooser.getExtensionFilters().addAll(new FileChooser.ExtensionFilter("Tap Files", "*.tap"),
				new FileChooser.ExtensionFilter("Tzx Files", "*.tzx"));
		File selectedFile = fileChooser.showSaveDialog(spectrumStage);
		if (selectedFile == null)
			return;

		String fileName = selectedFile.getAbsolutePath();
		System.out.printf("Salvando a %s\n", fileName);
		try {
			TapeFile tape;
			tape = null;
			if (fileName.toLowerCase().endsWith(".tap"))
				tape = new TapFile();
			else if (fileName.toLowerCase().endsWith(".tzx"))
				tape = new TzxFile();
			if (tape != null) {
				tape.save(fileName);
				Spectrum.setTape(tape);
			}

		} catch (Exception e) {
			System.out.println("Unable to load tape file");
		}
	}

	private void onSelectJoystick(String joystickDevice) {

		config.set("SpectrumLauncher", "joystick_device", joystickDevice);
		keyboardSpectrumPlus = false;
		joystickDeviceCursors = false;
		joystickDeviceKeypad = false;
		if (joystickDevice.equals("none") || joystickDevice.equals("keypad"))
			keyboardSpectrumPlus = true;
		if (joystickDevice.equals("cursors"))
			joystickDeviceCursors = true;
		if (joystickDevice.equals("keypad"))
			joystickDeviceKeypad = true;

	}

	private void onConnectJoystick(String joystickConnect) {
		switch (joystickConnect) {
			case "kempston":
				SpectrumHandler.plugInObject(Constants.KEMPSTON, Constants.JOYSTICK_DEVICE);
				break;
			case "sinclair":
				SpectrumHandler.plugInObject(Constants.ZXINTERFACE2, Constants.JOYSTICK_DEVICE);
				break;
			case "cursores":
				SpectrumHandler.plugInObject(Constants.CURSORESINTERFACE, Constants.JOYSTICK_DEVICE);
				break;
		}
		config.set("ZXSpectrum", "joystick_connect", joystickConnect);
	}

	private void onManageKempston(RadioMenuItem item) {
		if (dialogoContinuar()) {
			if (config.getBoolean("ZXSpectrum", "kempston", false)) {
				item.setSelected(false);
				config.set("ZXSpectrum", "kempston", false);
			} else {
				item.setSelected(true);
				config.set("ZXSpectrum", "kempston", true);
			}
			SpectrumHandler.restart();
		} else {
			item.setSelected(config.getBoolean("ZXSpectrum", "kempston", false));
		}

	}

	private void onManageCursores(RadioMenuItem item) {
		if (dialogoContinuar()) {
			if (config.getBoolean("ZXSpectrum", "cursores", false)) {
				item.setSelected(false);
				config.set("ZXSpectrum", "cursores", false);
			} else {
				item.setSelected(true);
				config.set("ZXSpectrum", "cursores", true);
			}
			SpectrumHandler.restart();
		} else {
			item.setSelected(config.getBoolean("ZXSpectrum", "cursores", false));
		}

	}

	private void onManageZXInterface2(RadioMenuItem item) {
		if (dialogoContinuar()) {
			if (config.getBoolean("ZXSpectrum", "zxinterface2", false)) {
				item.setSelected(false);
				config.set("ZXSpectrum", "zxinterface2", false);
			} else {
				item.setSelected(true);
				config.set("ZXSpectrum", "zxinterface2", true);
			}
			SpectrumHandler.restart();
		} else {
			item.setSelected(config.getBoolean("ZXSpectrum", "zxinterface2", false));
		}

	}

	@FXML
	private void onSelectZXInterface2Rom(boolean op) {

		if (!config.getBoolean("ZXSpectrum", "zxinterface2", false))
			return;

		if (op) {
			if (!dialogoContinuar())
				return;
			FileChooser fileChooser = new FileChooser();
			fileChooser.getExtensionFilters().addAll(new FileChooser.ExtensionFilter("ROM Files", "*.rom"));
			File selectedFile = fileChooser.showOpenDialog(launcherStage);
			if (selectedFile == null)
				return;

			String fileName = selectedFile.getAbsolutePath();
			try {
				RomFile rom;
				if (fileName.endsWith(".rom")) {
					rom = new RomFile();
					System.out.println(rom.load(fileName));

					ZXInterface2Cartridge cartucho = new ZXInterface2CartridgeStandard(rom);
					SpectrumHandler.plugInObject(Constants.ZXINTERFACE2, (ZXPlugInObject) cartucho);
					SpectrumHandler.restart();
					MenuBar mainMenuBar = (MenuBar) launcherStage.getScene().getRoot().lookup("#mainMenuBar");
					if (mainMenuBar == null)
						System.out.println("mainMenuBar es nulo");
					MenuItem menuItem = findMenuItemById(mainMenuBar, "interface2Cartridge");
					if (menuItem == null)
						System.out.println("menuItem es nulo");
					menuItem.setText("Cartucho " + selectedFile.getName());

				}

			} catch (Exception e) {
				System.out.println(e.toString());
				System.out.println("Unable to load rom file");
				e.printStackTrace();
			}
		} else {
			MenuBar mainMenuBar = (MenuBar) launcherStage.getScene().getRoot().lookup("#mainMenuBar");
			if (mainMenuBar == null)
				System.out.println("mainMenuBar es nulo");
			MenuItem menuItem = findMenuItemById(mainMenuBar, "interface2Cartridge");
			if (menuItem == null)
				System.out.println("menuItem es nulo");
			if (menuItem.getText().equals("No hay cartucho"))
				return;
			if (!dialogoContinuar())
				return;

			ZXInterface2Cartridge cartucho = null;
			SpectrumHandler.plugInObject(Constants.ZXINTERFACE2, (ZXPlugInObject) cartucho);
			SpectrumHandler.restart();
			menuItem.setText("No hay cartucho");

		}
	}

	private boolean dialogoContinuar() {
		Alert alert = new Alert(AlertType.WARNING,
				"La operacion solicitada requiere reiniciar la emulación. ¿Desea continuar? ",
				ButtonType.YES,
				ButtonType.NO);
		alert.setTitle("Aviso de reinicio");
		Optional<ButtonType> result = alert.showAndWait();

		if (result.get() == ButtonType.YES)
			return true;
		return false;
	}

	protected static void setConfigValues() {

		String joystickDevice = config.get("SpectrumLauncher", "joystick_device", "none");
		keyboardSpectrumPlus = false;
		joystickDeviceCursors = false;
		joystickDeviceKeypad = false;
		if (joystickDevice.equals("none") || joystickDevice.equals("keypad"))
			keyboardSpectrumPlus = true;
		if (joystickDevice.equals("cursors"))
			joystickDeviceCursors = true;
		if (joystickDevice.equals("keypad"))
			joystickDeviceKeypad = true;

	}

	private void setConfigOnMenuBar(MenuBar menu) {
		RadioMenuItem targetItem;

		targetItem = (RadioMenuItem) findMenuItemById(menu, "interface2OnOff");
		if (config.getBoolean("ZXSpectrum", "zxinterface2", false))
			targetItem.setSelected(true);
		else
			targetItem.setSelected(false);

		targetItem = (RadioMenuItem) findMenuItemById(menu, "interfaceKempstonOnOff");
		targetItem.setSelected(config.getBoolean("ZXSpectrum", "kempston", false));

		targetItem = (RadioMenuItem) findMenuItemById(menu, "interfaceCursoresOnOff");
		targetItem.setSelected(config.getBoolean("ZXSpectrum", "cursores", false));

		String joystickDevice = config.get("SpectrumLauncher", "joystick_device", "none");
		switch (joystickDevice) {
			case "none":
				targetItem = (RadioMenuItem) findMenuItemById(menu, "joystickNone");
				break;
			case "cursors":
				targetItem = (RadioMenuItem) findMenuItemById(menu, "joystickCursors");
				break;
			case "keypad":
				targetItem = (RadioMenuItem) findMenuItemById(menu, "joystickKeypad");
				break;
		}
		targetItem.setSelected(true);

		String joystickConnect = config.get("ZXSpectrum", "joystick_connect", "kempston");
		switch (joystickConnect) {
			case "kempston":
				targetItem = (RadioMenuItem) findMenuItemById(menu, "joystickConnectKempston");
				break;
			case "sinclair":
				targetItem = (RadioMenuItem) findMenuItemById(menu, "joystickConnectSinclair");
				break;
			case "cursores":
				targetItem = (RadioMenuItem) findMenuItemById(menu, "joystickConnectCursores");
				break;
		}
		targetItem.setSelected(true);

	}

	private MenuItem findMenuItemById(MenuBar menuBar, String id) {
		List<Menu> menusToCheck = new ArrayList<>(menuBar.getMenus());

		while (!menusToCheck.isEmpty()) {
			Menu currentMenu = menusToCheck.remove(0);

			for (MenuItem item : currentMenu.getItems()) {
				if (item instanceof MenuItem && id.equals(item.getId())) {
					return item;
				} else if (item instanceof Menu) {
					menusToCheck.add(0, (Menu) item);
				}
			}
		}

		return null;
	}

	public static void main(String[] args) {

		config = new ConfigManager("emulator.properties");
		setConfigValues();
		launch(args);
		config.saveToFile();
		System.exit(0);

	}

}