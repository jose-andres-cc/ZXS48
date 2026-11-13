import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.collections.ObservableList;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.Label;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;
import javafx.scene.Parent;
import javafx.scene.Node;
import javafx.stage.Stage;
import javafx.stage.FileChooser;
import javafx.stage.DirectoryChooser;
import javafx.event.Event;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.imageio.ImageIO;

import java.awt.Graphics2D;
import java.awt.Color;
import java.awt.image.BufferedImage;

import javafx.scene.layout.TilePane;
import javafx.stage.Popup;
import javafx.event.EventHandler;
import javafx.event.ActionEvent;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ScrollPane.ScrollBarPolicy;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.geometry.Insets;




public class SpectrumLauncher extends Application {


	private static ConfigManager config;
	private static Spectrum Spectrum; // extiende BorderPane
	private static SpectrumHandler SpectrumHandler;
	// JavaFX jerarquia: Stage (ventana) -> Scene (elementos visuales) -> Nodes
	// (elementos individuales)
	private Stage spectrumStage;
	private static Stage launcherStage;
	private static Parent launcherRoot; // Clase base o raiz para todos los nodos

	// Variables de soporte de configuración
	private static boolean keyboardSpectrumPlus;
	private static boolean joystickDeviceCursors;
	private static boolean joystickDeviceKeypad;

	private static boolean debugKeyboard = false;

	// Gestión de los microdrives
	private static int microdriveSelected = 0;
	private boolean microdriveMain = false;
	private boolean mdvCartridgeManagement = true;
	private int mdvCartFormatType;
	private boolean mdvCartFormatted;
	private int mdvCartType;
	private int mdvCartLength;
	private int mdvCartSize;
	private static Stage mdvStage;


	// Método start que lanza la parte gráfica del Spectrum
	@Override
	public void start(Stage stage) {
		spectrumStage = stage;

		// Configurar el cierre ordenado de todos los stages y salir de la aplicación
		stage.setOnCloseRequest(e -> Platform.exit());


		// Crear instancia Spectrum como clase BorderPane
		Spectrum = new Spectrum();

		// Uso del nuevo SpectrumHandler
		SpectrumHandler = new SpectrumHandler(Spectrum, config);

		// Arrancamos el Spectrum
		SpectrumHandler.start();

		//////////////////////////////////////
		// El menú en ventana diferente al Spectrum
		//////////////////////////////////////
		launcherStage = new Stage();

		try {
			// Cargamos el menu desde fichero fxml y lo asignamos a la ventana
			FXMLLoader loader = new FXMLLoader(getClass().getResource("SpectrumLauncherMenu.fxml"));
			launcherRoot = loader.load();
			launcherStage.setScene(new Scene(launcherRoot, 600, 400));
			launcherStage.setTitle("ZXS48 - Emulator Menu");
			// Configurar igualmente el cierre ordenado de todos los stages y salir de la aplicación
			launcherStage.setOnCloseRequest(e -> Platform.exit());
			// Mostramos la ventana
			launcherStage.show();

			// Asignamos a ZXClock donde puede dejar el dato de los Hercios
			Label zxClockLabelOnMenu = (Label) launcherRoot.lookup("#zxClockLabel");
			zxClockLabelOnMenu.setText("Hz: 0");
			ZXClock.setZXClockLabel(zxClockLabelOnMenu);

			// Ajustamos los menus de acuerdo a lo que hay en el fichero de configuración
			MenuBar mainMenuBar = (MenuBar) launcherRoot.lookup("#mainMenuBar");
			setConfigOnMenuBar(mainMenuBar);

		} catch (Exception e) {
			e.printStackTrace();
		}

		// Captura de las pulsaciones usando la scene del Spectrum
		Scene scene = new Scene(Spectrum);
		scene.setOnKeyPressed(event -> handleKeyPress(event.getCode().toString()));
		scene.setOnKeyReleased(event -> handleKeyRelease(event.getCode().toString()));

		// Título de la ventana
		stage.setTitle("ZXS48 - ZX Spectrum 48K/+ emulator");

		stage.setScene(scene);

		// Mostramos la stage
		stage.show();

		////////////////////////////////////////////
		// Moviendo los stages
		launcherStage.setX(0);
		launcherStage.setY(0);

	}

	// Método que va a gestionar las opciones de menu
	@FXML
	private void handleMenuOption(Event evento) {
		MenuItem menuElem = (MenuItem) evento.getSource();
		System.out.println("Event name:" + menuElem.getText() + " Id:" + menuElem.getId());
		switch (menuElem.getId()) {
			case "tapeLoad":
				onSelectTape();
				break; // "Abrir cinta..."
			case "tapeSave":
				onSaveTape();
				break; // Seleccion de fichero para autosave de cinta
			case "reset":
				onReset();
				break;
			case "restart":
				onRestart();
				break;
			case "acelerar":
				Spectrum.setClockSpeed(Constants.CLOCK_SPEED_UNLIMITED);
				break;
			case "normal":
				Spectrum.setClockSpeed(Constants.CLOCK_SPEED_NORMAL);
				break;
			case "interfaceKempstonOnOff": // Interface Kempston "Conectar/Desconectar"
				onManageKempston((RadioMenuItem) menuElem);
				break;
			case "interfaceCursoresOnOff": // Interface Cursor/Protek/AGF "Conectar/Desconectar"
				onManageCursores((RadioMenuItem) menuElem);
				break;
			case "zxPrinterOnOff": // ZX Printer "Conectar/Desconectar"
				onManageInterface((RadioMenuItem) menuElem, "zxprinter");
				break;
			case "zxPrinterOutput": // ZX Printer cambiar directorio de salida
				onZXPrinterOutput();
				break;
			case "zxPrinterAuto": // ZX Printer salida automática al parar el motor
				onZXPrinterOutputMode("auto");
				break;
			case "zxPrinterManual": // ZX Printer salida manual cuando se le da a salvar
				onZXPrinterOutputMode("manual");
				break;
			case "zxPrinterManualSave": // ZX Printer mostrar el buffer con opción de salvar
				onZXPrinterPreviewSave();
				break;
			case "interface2OnOff": // Interface 2 "Conectar/Desconectar"
				onManageZXInterface2((RadioMenuItem) menuElem);
				break;
			case "interface2Load": // Interface 2 "Cargar cartucho..."
				onSelectZXInterface2Rom(true);
				break;
			case "interface2Cartridge": // Interface 2 "Sacar cartucho..."
				onSelectZXInterface2Rom(false);
				break;
			case "interface1OnOff": // Interface 1 "Conectar/Desconectar"
				onManageZXInterface1((RadioMenuItem) menuElem);
				break;
			case "microdriveManagement": // Microdrive gestión (manejador y utilidades)
				onZXInterface1Main();
				break;
				// Selección de joystick por menu
			case "joystickNone":
				onSelectJoystick("none");
				break;
			case "joystickCursors":
				onSelectJoystick("cursors");
				break;
			case "joystickKeypad":
				onSelectJoystick("keypad");
				break;
			// Selección de interface al que conectamos el joystick
			case "joystickConnectKempston":
				onConnectJoystick("kempston");
				break;
			case "joystickConnectCursores":
				onConnectJoystick("cursores");
				break;
			case "joystickConnectSinclair":
				onConnectJoystick("sinclair");
				break;
			// Opciones emulación
			case "exit":
				Platform.exit();
				break;
			case "printScreen":
				onPrintScreen();
				break;

		}
	}

	// Método que va a manejar pulsaciones de teclado
	private void handleKeyPress(String key) {
		if (debugKeyboard)
			System.out.println("Key press:" + key);
		// Manejar la tecla presionada y se lo transmitimos al Spectrum
		switch (key) {
			// Fila 0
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
			// Fila 1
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

			// Fila 2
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
			// Fila 3
			case "SHIFT":
				Spectrum.pressKey(3, 0);
				break; // Caps Shift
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
				break; // Symbol Shift
			case "SPACE":
				Spectrum.pressKey(3, 9);
				break;

			////////////////////////
			// Atajos de teclado: similar al teclado del Spectrum +
			// Teclas especiales + simbolos teclado en español
			// Solo puedo asignar atajos a las teclas que no necesitan de Shift en el
			// teclado de PC porque es una tecla que ya utilizo
			//
			// DELETE
			case "BACK_SPACE":
				Spectrum.pressKey(3, 0); // Shift -> Caps Shift
				Spectrum.pressKey(0, 9); // '0'
				break;
			// BREAK
			case "ESCAPE":
				Spectrum.pressKey(3, 0); // Shift -> Caps Shift
				Spectrum.pressKey(3, 9); // Space
				break;
			// Coma: COMMA
			case "COMMA":
				Spectrum.pressKey(3, 8); // Control -> Symbol Shift
				Spectrum.pressKey(3, 6); // N
				break;
			// Punto: PERIOD
			case "PERIOD":
				Spectrum.pressKey(3, 8); // Control -> Symbol Shift
				Spectrum.pressKey(3, 7); // M
				break;
			// Guion: MINUS (no esta en Spectrum +)
			case "MINUS":
				Spectrum.pressKey(3, 8); // Control -> Symbol Shift
				Spectrum.pressKey(2, 6); // J
				break;

			// Símbolos no utilizados
			// : DEAD_GRAVE
			// : PLUS -> Este es el + del teclado normal
			// : DEAD_ACUTE
			// : QUOTE
			// : INVERTED_EXCLAMATION_MARK
			// : DIVIDE
			// : MULTIPLY
			// : SUBTRACT
			// : ADD -> este es el + del teclado extendido

			/////////////////////////////////////////////
			// Gestión de soporte para entrada al joystick por teclas de cursor o teclas de
			// keypad o ninguno
			// Esto es el joystick_device del fichero de configuración
			// config.get("SpectrumLauncher", "joystick_device", "none")
			// opciones: "cursors", "keypad", "none"
			// - "cursors" -> los cursores como joystick
			// - "keypad" -> los cursores del keypad como joystick, los cursores se
			///////////////////////////////////////////// comportan
			// como los del Spectrum Plus
			// - "none" -> ninguno, los cursores se comportan como los del Spectrum Plus
			//
			/////////////////////////////
			// Opciones de cursores del teclado como Spectrum Plus o como joystick
			// >> Opción cursores del teclado como Spectrum Plus
			// config.get("SpectrumLauncher", "joystick_device", "none") == "none" ||
			// config.get("SpectrumLauncher", "joystick_device", "none") == "keypad")
			// ---> keyboardSpectrumPlus
			// Teclas de cursor como Spectrum Plus
			// Left -> Caps Shift + 5
			// Down -> Caps Shift + 6
			// Up -> Caps Shift + 7
			// Right -> Caps Shift + 8
			// >> Opción cursores del teclado como joystick
			// config.get("SpectrumLauncher", "joystick_device", "none") == "cursors"
			// ---> joystickDeviceCursors
			// Teclado como joystick usando cursores
			// ALT disparo + UP, DOWN, LEFT, RIGHT

			case "LEFT":
				if (keyboardSpectrumPlus) {
					Spectrum.pressKey(3, 0);
					Spectrum.pressKey(0, 4);
				} // Shift -> Caps Shift + 5
				else if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_LEFT, true);
				}
				break;
			case "DOWN":
				if (keyboardSpectrumPlus) {
					Spectrum.pressKey(3, 0);
					Spectrum.pressKey(0, 5);
				} // Shift -> Caps Shift + 6
				else if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_DOWN, true);
				}
				break;
			case "UP":
				if (keyboardSpectrumPlus) {
					Spectrum.pressKey(3, 0);
					Spectrum.pressKey(0, 6);
				} // Shift -> Caps Shift + 7
				else if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_UP, true);
				}
				break;
			case "RIGHT":
				if (keyboardSpectrumPlus) {
					Spectrum.pressKey(3, 0);
					Spectrum.pressKey(0, 7);
				} // Shift -> Caps Shift + 8
				else if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_RIGHT, true);
				}
				break;

			case "ALT": // Joystick fire
				if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_FIRE, true);
				} // JOYSTICK_FIRE
				break;

			/////////////////////////////
			// Opciones de keypad del teclado como joystick
			// config.get("SpectrumLauncher", "joystick_device", "none") == "keypad"
			// ---> joystickDeviceKeypad
			// Entrada del joystick usando el keypad
			// NUMPAD0 disparo + NUMPAD8 arriba, NUMPAD2 abajo, NUMPAD4 izquierda, NUMPAD6
			// derecha

			case "NUMPAD6": // JOYSTICK_RIGHT
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_RIGHT, true);
				}
				break;
			case "NUMPAD4": // JOYSTICK_LEFT
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_LEFT, true);
				}
				break;
			case "NUMPAD2": // JOYSTICK_DOWN
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_DOWN, true);
				}
				break;
			case "NUMPAD8": // JOYSTICK_UP
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_UP, true);
				}
				break;
			case "NUMPAD0": // JOYSTICK_FIRE
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_FIRE, true);
				}
				break;

		}

	}

	// Método que va a manejar el teclado, parte de key release
	private void handleKeyRelease(String key) {
		if (debugKeyboard)
			System.out.println("Key release:" + key);

		// Manejar la tecla soltada
		switch (key) {
			// Fila 0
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
			// Fila 1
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
			// Fila 2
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
			// Fila 3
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

			////////////////////////
			// Atajos de teclado: similar al teclado del Spectrum +
			// Teclas especiales + simbolos teclado en español
			// Solo puedo asignar atajos a las teclas que no necesitan de Shift en el
			// teclado de PC porque es una tecla que ya utilizo
			//
			// DELETE
			case "BACK_SPACE":
				Spectrum.releaseKey(3, 0); // Shift -> Caps Shift
				Spectrum.releaseKey(0, 9); // '0'
				break;
			// BREAK
			case "ESCAPE":
				Spectrum.releaseKey(3, 0); // Shift
				Spectrum.releaseKey(3, 9); // Space
				break;

			// Coma: COMMA
			case "COMMA":
				Spectrum.releaseKey(3, 8); // Symbol Shift
				Spectrum.releaseKey(3, 6); // N
				break;
			// Punto: PERIOD
			case "PERIOD":
				Spectrum.releaseKey(3, 8); // Control -> Symbol Shift
				Spectrum.releaseKey(3, 7); // M
				break;
			// Guion: MINUS (no esta en Spectrum +)
			case "MINUS":
				Spectrum.releaseKey(3, 8); // Control -> Symbol Shift
				Spectrum.releaseKey(2, 6); // J
				break;

			// Símbolos no utilizados
			// : DEAD_GRAVE
			// : PLUS -> Este es el + del teclado normal
			// : DEAD_ACUTE
			// : QUOTE
			// : INVERTED_EXCLAMATION_MARK
			// : DIVIDE
			// : MULTIPLY
			// : SUBTRACT
			// : ADD -> este es el + del teclado extendido

			/////////////////////////////////////////////
			// Gestión de soporte para entrada al joystick por teclas de cursor o teclas de
			// keypad o ninguno
			// Esto es el joystick_device del fichero de configuración
			// config.get("SpectrumLauncher", "joystick_device", "none")
			// opciones: "cursors", "keypad", "none"
			// - "cursors" -> los cursores como joystick
			// - "keypad" -> los cursores del keypad como joystick, los cursores se
			///////////////////////////////////////////// comportan
			// como los del Spectrum Plus
			// - "none" -> ninguno, los cursores se comportan como los del Spectrum Plus
			//
			/////////////////////////////
			// Opciones de cursores del teclado como Spectrum Plus o como joystick
			// >> Opción cursores del teclado como Spectrum Plus
			// config.get("SpectrumLauncher", "joystick_device", "none") == "none" ||
			// config.get("SpectrumLauncher", "joystick_device", "none") == "keypad")
			// ---> keyboardSpectrumPlus
			// Teclas de cursor como Spectrum Plus
			// Left -> Caps Shift + 5
			// Down -> Caps Shift + 6
			// Up -> Caps Shift + 7
			// Right -> Caps Shift + 8
			// >> Opción cursores del teclado como joystick
			// config.get("SpectrumLauncher", "joystick_device", "none") == "cursors"
			// ---> joystickDeviceCursors
			// Teclado como joystick usando cursores
			// ALT disparo + UP, DOWN, LEFT, RIGHT

			case "LEFT":
				if (keyboardSpectrumPlus) {
					Spectrum.releaseKey(3, 0);
					Spectrum.releaseKey(0, 4);
				} // Shift -> Caps Shift + 5
				else if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_LEFT, false);
				}
				break;
			case "DOWN":
				if (keyboardSpectrumPlus) {
					Spectrum.releaseKey(3, 0);
					Spectrum.releaseKey(0, 5);
				} // Shift -> Caps Shift + 6
				else if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_DOWN, false);
				}
				break;
			case "UP":
				if (keyboardSpectrumPlus) {
					Spectrum.releaseKey(3, 0);
					Spectrum.releaseKey(0, 6);
				} // Shift -> Caps Shift + 7
				else if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_UP, false);
				}
				break;
			case "RIGHT":
				if (keyboardSpectrumPlus) {
					Spectrum.releaseKey(3, 0);
					Spectrum.releaseKey(0, 7);
				} // Shift -> Caps Shift + 8
				else if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_RIGHT, false);
				}
				break;

			case "ALT": // Joystick fire
				if (joystickDeviceCursors) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_FIRE, false);
				} // JOYSTICK_FIRE
				break;

			/////////////////////////////
			// Opciones de keypad del teclado como joystick
			// config.get("SpectrumLauncher", "joystick_device", "none") == "keypad"
			// ---> joystickDeviceKeypad
			// Entrada del joystick usando el keypad
			// NUMPAD0 disparo + NUMPAD8 arriba, NUMPAD2 abajo, NUMPAD4 izquierda, NUMPAD6
			// derecha

			case "NUMPAD6": // JOYSTICK_RIGHT
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_RIGHT, false);
				}
				break;
			case "NUMPAD4": // JOYSTICK_LEFT
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_LEFT, false);
				}
				break;
			case "NUMPAD2": // JOYSTICK_DOWN
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_DOWN, false);
				}
				break;
			case "NUMPAD8": // JOYSTICK_UP
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_UP, false);
				}
				break;
			case "NUMPAD0": // JOYSTICK_FIRE
				if (joystickDeviceKeypad) {
					SpectrumHandler.setJoystickStatus(Constants.JOYSTICK_FIRE, false);
				}
				break;

		}
	}

	// Reset del ZX Spectrum
	private void onReset() {
		// De momento sin confirmación
		Spectrum.reset();
	}

	// Restart del ZX Spectrum, equivalente a apagar y encender
	private void onRestart() {
		// De momento sin confirmación
		SpectrumHandler.restart();
	}

	// Selección de la cinta de la que leer bloques
	// Esta parte igual debe ir fuera, quizás en una clase "AudioCasete" y
	// gestionada desde SpectrumHandler
	private void onSelectTape() {
		// Seleccion de fichero
		String directorio;

		// Seleccion de fichero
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
				// Asignamos la cinta al Spectrum
				Spectrum.setTape(tape);
			}

			// Si ha cambiado el directorio actualizamos el fichero de configuracion
			if (!directorio.equals(selectedFile.getParent())) {
				config.set("SpectrumLauncher", "cassette_directory", selectedFile.getParent());
			}
		} catch (Exception e) {
			System.err.println("Unable to load tape file");
		}
	}

	// Selección de la cinta en la que escribir bloques
	private void onSaveTape() {
		// Seleccion de fichero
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
				// Asignamos la cinta al Spectrum
				Spectrum.setTape(tape);
			}
		} catch (Exception e) {
			System.err.println("Unable to save tape file");
		}
	}

	// Selección de que utilizar como joystick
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

	// A que interface se conecta el joystick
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


	// Gestión genérica de interface on/off
	private void onManageInterface(RadioMenuItem item, String interfaceText) {
		// Indicamos que la operación requiere reinicio, si no se quiere no hacemos nada
		if (dialogoContinuar()) {
			// Aplicamos el nuevo estado dependiendo de como esté la configuracion
			if (config.getBoolean("ZXSpectrum", interfaceText, false)) {
				item.setSelected(false);
				config.set("ZXSpectrum", interfaceText, false);
			} else {
				item.setSelected(true);
				config.set("ZXSpectrum", interfaceText, true);
			}
			SpectrumHandler.restart();
		} else {
			// Dejamos la opcion de acuerdo a la configuración existente y no cambia nada
			item.setSelected(config.getBoolean("ZXSpectrum", interfaceText, false));
		}

	}



	// Gestión de Interface kempston on/off
	private void onManageKempston(RadioMenuItem item) {
		// Indicamos que la operación requiere reinicio, si no se quiere no hacemos nada
		if (dialogoContinuar()) {
			// Aplicamos el nuevo estado dependiendo de como esté la configuracion
			if (config.getBoolean("ZXSpectrum", "kempston", false)) {
				item.setSelected(false);
				config.set("ZXSpectrum", "kempston", false);
			} else {
				item.setSelected(true);
				config.set("ZXSpectrum", "kempston", true);
			}
			// Spectrum.restart();
			SpectrumHandler.restart();
		} else {
			// Dejamos la opcion de acuerdo a la configuración existente y no cambia nada
			item.setSelected(config.getBoolean("ZXSpectrum", "kempston", false));
		}

	}

	// Gestión de Interface Cursor/AGF/Protek on/off
	private void onManageCursores(RadioMenuItem item) {
		// Indicamos que la operación requiere reinicio, si no se quiere no hacemos nada
		if (dialogoContinuar()) {
			// Aplicamos el nuevo estado dependiendo de como esté la configuracion
			if (config.getBoolean("ZXSpectrum", "cursores", false)) {
				item.setSelected(false);
				config.set("ZXSpectrum", "cursores", false);
			} else {
				item.setSelected(true);
				config.set("ZXSpectrum", "cursores", true);
			}
			SpectrumHandler.restart();
		} else {
			// Dejamos la opcion de acuerdo a la configuración existente y no cambia nada
			item.setSelected(config.getBoolean("ZXSpectrum", "cursores", false));
		}

	}

	// Gestión de Interface2 on/off
	private void onManageZXInterface2(RadioMenuItem item) {
		// Indicamos que la operación requiere reinicio, si no se quiere no hacemos nada
		if (dialogoContinuar()) {
			// Aplicamos el nuevo estado dependiendo de como esté la configuracion
			if (config.getBoolean("ZXSpectrum", "zxinterface2", false)) {
				item.setSelected(false);
				config.set("ZXSpectrum", "zxinterface2", false);
			} else {
				item.setSelected(true);
				config.set("ZXSpectrum", "zxinterface2", true);
			}
			SpectrumHandler.restart();
		} else {
			// Dejamos la opcion de acuerdo a la configuración existente y no cambia nada
			item.setSelected(config.getBoolean("ZXSpectrum", "zxinterface2", false));
		}

	}

	// La ROM va en el cartucho
	// El cartucho puede ser estandar (pendiente o de tipo custom ZXC1, ZXC2, ZXC3,
	// ZXC4)
	// Lo que le mandamos al (insertamos en el) Interface2 es el cartucho
	// op: true -> cargar cartucho; false -> sacar cartucho
	@FXML
	private void onSelectZXInterface2Rom(boolean op) {
		// Seleccion de fichero de ROM para el ZXInterface2

		// Primero verificamos que esté conectado el IF2, si no es así no hacemos nada
		if (!config.getBoolean("ZXSpectrum", "zxinterface2", false))
			return;

		// Diferenciamos entre insertar y sacar cartucho
		// true -> insertar cartucho
		if (op) {
			// Avisamos del reinicio
			if (!dialogoContinuar())
				return;
			// Seleccion de fichero
			FileChooser fileChooser = new FileChooser();
			fileChooser.getExtensionFilters().addAll(new FileChooser.ExtensionFilter("ROM Files", "*.rom", "*.bin"));
			String directorio = config.get("SpectrumLauncher", "rom_cartridges_directory", "none");
			if (!directorio.equals("none"))
				fileChooser.setInitialDirectory(new File(directorio));
			File selectedFile = fileChooser.showOpenDialog(launcherStage);
			if (selectedFile == null)
				return;

			String fileName = selectedFile.getAbsolutePath();
			// Creamos un objeto RomFile que encapsule las ROM y así el interface2 no tiene
			// que pelear con apertura de ficheros
			// Faltaría encapsular la ROM en un cartucho e insertarlo en el ZXInterface2
			try {
				RomFile rom;
				if (fileName.endsWith(".rom") || fileName.endsWith(".bin")) {
					rom = new RomFile();
					System.out.println(rom.load(fileName)); // load, burn, write, son los verbos utilizados normalmente
															// para una ROM
					// Verificamos la longitud de los cartuchos de ROM, solo de 8k o de 16k
					if(rom.getRomSize() == 16384 || rom.getRomSize() == 8192) {
						// Aquí es donde en vez de insertar una ROM se debe insertar un cartucho
						// Creamos el cartucho, de momento solo estandar
						ZXInterface2Cartridge cartucho = new ZXInterface2CartridgeStandard(rom);
						// Spectrum.setZXInterface2Rom(rom);
						SpectrumHandler.plugInObject(Constants.ZXINTERFACE2, (ZXPlugInObject) cartucho);
						// Hacemos un restart del Spectrum (power-off, power-on)
						SpectrumHandler.restart();
						// Ponemos en el menu el nombre del cartucho cargado
						// interface2Cartridge
						MenuBar mainMenuBar = (MenuBar) launcherStage.getScene().getRoot().lookup("#mainMenuBar");
						if (mainMenuBar == null)
							System.err.println("mainMenuBar es nulo");
						MenuItem menuItem = findMenuItemById(mainMenuBar, "interface2Cartridge");
						if (menuItem == null)
							System.err.println("menuItem es nulo");
						menuItem.setText("Cartucho " + selectedFile.getName());
						// Si ha cambiado el directorio actualizamos el fichero de configuracion
						if (!directorio.equals(selectedFile.getParent())) {
							config.set("SpectrumLauncher", "rom_cartridges_directory", selectedFile.getParent());
						}
					}
				}

			} catch (Exception e) {
				System.out.println(e.toString());
				System.out.println("Unable to load rom file");
				e.printStackTrace();
			}
		}
		// op false extraer cartucho si está
		else {
			MenuBar mainMenuBar = (MenuBar) launcherStage.getScene().getRoot().lookup("#mainMenuBar");
			if (mainMenuBar == null)
				System.out.println("mainMenuBar es nulo");
			MenuItem menuItem = findMenuItemById(mainMenuBar, "interface2Cartridge");
			if (menuItem == null)
				System.out.println("menuItem es nulo");
			// Si no hay cartucho no hay que hacer nada
			if (menuItem.getText().equals("No hay cartucho"))
				return;
			// Hay cartucho: pedir confirmación, sacarlo, restart y reiniciar opcion de menu
			// Avisamos del reinicio
			if (!dialogoContinuar())
				return;

			// Sacamos el cartucho
			ZXInterface2Cartridge cartucho = null;
			SpectrumHandler.plugInObject(Constants.ZXINTERFACE2, (ZXPlugInObject) cartucho);
			// Hacemos un restart del Spectrum (power-off, power-on)
			SpectrumHandler.restart();
			// Menu sin cartucho
			menuItem.setText("No hay cartucho");

		}
	}


	// Gestión de Interface1 on/off
	private void onManageZXInterface1(RadioMenuItem item) {
		// Indicamos que la operación requiere reinicio, si no se quiere no hacemos nada
		if (dialogoContinuar()) {
			// Aplicamos el nuevo estado dependiendo de como esté la configuracion
			if (config.getBoolean("ZXSpectrum", "zxinterface1", false)) {
				item.setSelected(false);
				config.set("ZXSpectrum", "zxinterface1", false);
			} else {
				item.setSelected(true);
				config.set("ZXSpectrum", "zxinterface1", true);
			}
			SpectrumHandler.restart();
		} else {
			// Dejamos la opcion de acuerdo a la configuración existente y no cambia nada
			item.setSelected(config.getBoolean("ZXSpectrum", "zxinterface1", false));
		}

	}



	// Volcado de la pantalla a un fichero PNG
	// Imprimimos desde el video descartando el borde, que es más sencillo
	private void onPrintScreen() {
		// Acceso a la memoria de video
		int[] screenData = Spectrum.getScreenDataAdapter();

		// Generar imagen
		// Método para generar una imagen a partir de un mapa de puntos
		BufferedImage image = new BufferedImage(256, 192, BufferedImage.TYPE_INT_RGB);
		Graphics2D g2d = image.createGraphics();
		// Tamaño del bitmap utilizado -> screenData = new int[320 * 240]; -> ancho *
		// alto
		// Tamaño del video -> ancho: 256 ; alto: 192 -> recorte ancho 32 pixeles;
		// recorte alto 24 pixeles
		for (int y = 0; y < 240; y++) {
			for (int x = 0; x < 320; x++) {
				// Recorte
				if (y >= 24 && y <= 216 && x >= 32 && x <= 288) {
					//
					g2d.setColor(new Color(screenData[y * 320 + x], true));
					g2d.fillRect(x - 32, y - 24, 1, 1);
				}
			}
		}
		g2d.dispose();

		// Salvar
		// Seleccion de fichero de salida
		FileChooser fileChooser = new FileChooser();
		String directorio = config.get("SpectrumLauncher", "print_screen_directory", "none");
		if (!directorio.equals("none"))
			fileChooser.setInitialDirectory(new File(directorio));
		fileChooser.getExtensionFilters().addAll(new FileChooser.ExtensionFilter("PNG Files", "*.png"));
		File selectedFile = fileChooser.showSaveDialog(spectrumStage);
		if (selectedFile == null)
			return;
		String fileName = selectedFile.getAbsolutePath();
		// Salvamos
		System.out.printf("Salvando a %s\n", fileName);
		File file = new File(fileName);
		try {
			ImageIO.write(image, "png", file);
			// Si ha cambiado el directorio actualizamos el fichero de configuracion
			if (!directorio.equals(selectedFile.getParent())) {
				config.set("SpectrumLauncher", "print_screen_directory", selectedFile.getParent());
			}
		} catch (IOException e) {
			System.err.println("Error al guardar la impresion: " + e.getMessage());
		}
	}

	// Selección del directorio de salida
	private void onZXPrinterOutput() {
		// Seleccion de fichero de salida
		DirectoryChooser directoryChooser = new DirectoryChooser();
		String directorio = config.get("ZXSpectrum", "zx_printer_output_directory", "none");
		if (!directorio.equals("none"))
			directoryChooser.setInitialDirectory(new File(directorio));
		File selectedDir = directoryChooser.showDialog(spectrumStage);
		if (selectedDir == null)
			return;
		String dirName = selectedDir.getAbsolutePath();
		config.set("ZXSpectrum", "zx_printer_output_directory", dirName);
		// Asignar el nuevo directorio de salida
		SpectrumHandler.pluggedObjectConfigure(Constants.ZXPRINTER, "zx_printer_output_directory", dirName);
		System.out.printf("Salvar impresion en %s\n", dirName);
	}

	// Seleccion del modo de impresión de ZX Printer
	private void onZXPrinterOutputMode(String outputMode) {
		switch (outputMode) {
			case "auto":
				SpectrumHandler.pluggedObjectConfigure(Constants.ZXPRINTER, "zx_printer_output_mode", "auto");
				break;
			case "manual":
				SpectrumHandler.pluggedObjectConfigure(Constants.ZXPRINTER, "zx_printer_output_mode", "manual");
				break;
		}
		config.set("ZXSpectrum", "zx_printer_output_mode", outputMode);
	}

	// Método para visualizar el buffer de impresión de la ZX Printer
	// Se dispondrá de la opción de continuar sin salvar o salvarlo a png
	@FXML
	private void onZXPrinterPreviewSave() {
		int aspectRatio = 2;
		String outputMode = config.get("ZXSpectrum", "zx_printer_output_mode", "auto");
		// Si estamos en automático esta opción no procede
		if (outputMode == "auto")
			return;

		// Obtenemos la salida de la impresora
		@SuppressWarnings("unchecked")
		List<boolean[]> zxprinterOutput = (List<boolean[]>) SpectrumHandler.pluggedObjectGet(Constants.ZXPRINTER,
				Constants.ZXPRINTER_OUTPUT);

		// Y ahora la popup con una imagen incrustada y ahí lo dibujamos

		// Nueva stage (ventana) para visualizar la impresión
		Stage popupStage = new Stage();

		// Botones de accion
		Button buttonSave = new Button("Salvar impresión");
		Button buttonContinue = new Button("Continuar");
		// Agrupar botones en un TilePane
		TilePane buttonsPane = new TilePane();
		buttonsPane.getChildren().add(buttonSave);
		buttonsPane.getChildren().add(buttonContinue);

		// Evento salvar
		EventHandler<ActionEvent> saveEvent = new EventHandler<ActionEvent>() {
			public void handle(ActionEvent e) {
				SpectrumHandler.pluggedObjectConfigure(Constants.ZXPRINTER, "zx_printer_manual_save", "save");
				System.out.printf("Salvando impresion en %s\n", config.get("ZXSpectrum", "zx_printer_output_directory", "none"));
				popupStage.close();
			}
		};
		// Evento continuar
		EventHandler<ActionEvent> continueEvent = new EventHandler<ActionEvent>() {
			public void handle(ActionEvent e) {
				popupStage.close();
			}
		};

		// Asignación de eventos a los botones
		buttonSave.setOnAction(saveEvent);
		buttonContinue.setOnAction(continueEvent);

		// Creamos un canvas donde dibujar lo que se va a imprimir
		int height = zxprinterOutput.size();
		Canvas canvas = new Canvas(256 * aspectRatio, height * aspectRatio);
		// Get the graphics context of the canvas
		GraphicsContext gc = canvas.getGraphicsContext2D();
		// Relleno del fondo
		gc.setFill(javafx.scene.paint.Color.LIGHTGREY);
		gc.fillRect(0, 0, 256 * aspectRatio, height* aspectRatio);
		// Relleno de la 'tinta'
		gc.setFill(javafx.scene.paint.Color.BLACK);
		for (int y = 0; y < height; y++) {
			boolean scan[] = zxprinterOutput.get(y);
			for (int x = 0; x < 256; x++) {
				if (scan[x]) {
					gc.fillRect(x * aspectRatio, y * aspectRatio, 1 * aspectRatio, 1 * aspectRatio);
				}
			}
		}

		// Creamos un ScrollPane para contener la visualización de la impresion
		ScrollPane scrollPane = new ScrollPane();
		scrollPane.hbarPolicyProperty().setValue(ScrollPane.ScrollBarPolicy.NEVER);
		scrollPane.vbarPolicyProperty().setValue(ScrollPane.ScrollBarPolicy.AS_NEEDED);
		scrollPane.setContent(canvas);

		// Crear un panel de tipo BorderPane para contener todo
		BorderPane borderPane = new BorderPane();
		// visualización de la impresión en el centro
		borderPane.setCenter(scrollPane);
		// botones abajo
		borderPane.setBottom(buttonsPane);

		// Creamos escena con el borderPane, la asignamos al stage y visualizamos
		Scene scene = new Scene(borderPane, 256 * aspectRatio, 192 * aspectRatio);
		popupStage.setScene(scene);
		popupStage.show();
	}



	////////////////////////////////////////////////////////////////
	/// Métodos de Gestión de Microdrives y Cartuchos de microdrive
	/// 
	/// Listado de métodos:
	/// - onZXInterface1Main: abrir ventana de gestión
	/// - showMdvCartridgeHandler(BorderPane borderPane)
	/// - handleMicrodriveOptions(Event evento) 
	/// - insertMicrodriveCartridge(int mdvIndex, boolean op) 
	/// - showMdvCartridgeUtils(BorderPane borderPane)
	/// - handleMicrodriveUtils(Event evento)
	/// - mdvCartridgeCreate(String cartridgeName)
	/// 
	////////////////////////////////////////////////////////////////


	// Método para visualizar la ventana de gestión de Gestión de Microdrives y Cartuchos de microdrive
	// Mostrará en el top los botones para pasar de gestión a utils y salir
	// 
	@FXML
	private void onZXInterface1Main() {

		// Pendiente: control de si está abierta o no
		if (microdriveMain)
			return;
		microdriveMain = true;

		// Nueva stage (ventana) para visualizar el dialogo
		mdvStage = new Stage();
		mdvStage.setOnCloseRequest(e -> {microdriveMain = false;});

		// Utilizamos el BorderPane
		BorderPane borderPane = new BorderPane();

		// Botones de accion
		Button buttonMdvManager = new Button("Gestión Microdrives");
		Button buttonMdvCartridgeUtils = new Button("Gestión Cartuchos");
		Button buttonContinue = new Button("Salir");

		// Agrupar botones en un TilePane
		TilePane buttonsPane = new TilePane();
		buttonsPane.getChildren().add(buttonMdvManager);
		buttonsPane.getChildren().add(buttonMdvCartridgeUtils);
		buttonsPane.getChildren().add(buttonContinue);
		buttonsPane.setStyle("-fx-border-color: black; -fx-border-width: 2px;");
		buttonsPane.setPadding(new Insets(20));


		// El Tilepane al top
		borderPane.setTop(buttonsPane);

		// Evento de mostrar MdvManager
		EventHandler<ActionEvent> mdvManagerEvent = new EventHandler<ActionEvent>() {
			public void handle(ActionEvent e) {
				System.out.println("onZXInterface1Main " + (mdvCartridgeManagement?"true":"false"));
				// Abriría las opciones de gestión de microdrives (gestión del cartucho y utilidades)
				// Al llamarlo abrimos la gestión de cartuchos
				// Si volvemos a pinchar y está abierto no hacemos nada
				// Necesitamos un indicador de si ya está abierto o no
				// Se cerraría al cerrar cualquiera de las dos opciones: gestión del cartucho y utilidades
				if (!mdvCartridgeManagement) {
					mdvCartridgeManagement = true;
					showMdvCartridgeHandler(borderPane);
				}
			}
		};

		// Evento de mostrar mdvCartridgeUtils
		EventHandler<ActionEvent> mdvCartridgeUtilsEvent = new EventHandler<ActionEvent>() {
			public void handle(ActionEvent e) {
				System.out.println("onZXInterface1Main " + (mdvCartridgeManagement?"true":"false"));
				// Abriría las opciones de gestión de microdrives (gestión del cartucho y utilidades)
				// Al llamarlo abrimos la gestión de cartuchos
				// Si volvemos a pinchar y está abierto no hacemos nada
				// Necesitamos un indicador de si ya está abierto o no
				// Se cerraría al cerrar cualquiera de las dos opciones: gestión del cartucho y utilidades
				if (mdvCartridgeManagement) {
					mdvCartridgeManagement = false;
					showMdvCartridgeUtils(borderPane);
				}
			}
		};

		// Evento salir
		EventHandler<ActionEvent> continueEvent = new EventHandler<ActionEvent>() {
			public void handle(ActionEvent e) {
				mdvStage.close();
				microdriveMain = false;
			}
		};

		// Asignación de eventos a los botones
		buttonMdvManager.setOnAction(mdvManagerEvent);
		buttonMdvCartridgeUtils.setOnAction(mdvCartridgeUtilsEvent);
		buttonContinue.setOnAction(continueEvent);

		// Creamos escena con el borderPane, la asignamos al stage y visualizamos
		Scene scene = new Scene(borderPane, 600, 700);
		mdvStage.setScene(scene);
		mdvStage.setTitle("ZX Interface 1  - Gestion Microdrives y Cartuchos");
		mdvStage.show();

		// Mostramos lo último que estuviese activo
		if (mdvCartridgeManagement) {
			showMdvCartridgeHandler(borderPane);
		}
		else {
			showMdvCartridgeUtils(borderPane);
		}

	}


	// Método para mostrar la ventana de gestión de cartuchos de midrodrive
	// - Insertar cartucho
	// - Extraer cartucho
	// - Guardar cartucho (forzar el guardado)
	// - Guardar cartucho como (cambiar el nombre del fichero del cartucho)
	// - Ir a utilidades de cartuchos (esta opción se eliminará)
	@FXML
	private void showMdvCartridgeHandler(BorderPane borderPane) {

		// Por defecto no hay  ningun microdrive seleccionado
		microdriveSelected = 0;

		// Nueva stage (ventana) para visualizar la impresión
		//Stage popupStage = new Stage();

		// Vamos a crear la ventana con un FXML
		try {
			FXMLLoader loader = new FXMLLoader(getClass().getResource("MicrodrivesHandlerCenter.fxml"));
			Node centerRoot = loader.load();
			borderPane.setCenter(centerRoot);
			// Rellenamos la información de los cartuchos
			MenuBar mainMenuBar = (MenuBar) launcherStage.getScene().getRoot().lookup("#mainMenuBar");
			if (mainMenuBar == null)
				System.out.println("mainMenuBar es nulo");
			for(int i= 1;i <= 8; i++) {
				String itemId = "microdrive" + String.valueOf(i);
				MenuItem menuItem = findMenuItemById(mainMenuBar, itemId);
				if (menuItem == null)
					System.out.println("menuItem es nulo");
				// Si no hay cartucho no hay que hacer nada
				String texto = (menuItem.getText());
				RadioButton radioButton = (RadioButton)borderPane.getCenter().lookup("#" + itemId);
				if (radioButton == null) {
					System.out.println("No encontrado");
				} else {
					radioButton.setText(texto);
				}
			}

		} catch (Exception e) {
			e.printStackTrace();
		}

	}


	// Gestión de opciones de menú de MicrodrivesHandlerCenter.fxml
	// - Insertar cartucho
	// - Extraer cartucho
	// - Guardar cartucho (forzar el guardado)
	// - Guardar cartucho como (cambiar el nombre del fichero del cartucho)
	// - Ir a utilidades de cartuchos
	@FXML
	private void handleMicrodriveOptions(Event evento) {
		String elemId = "";
		System.out.println("handleMicrodriveOptions:" + evento.toString() + " - " + evento.getSource().toString() + " - " + evento.getClass().getName());
		if (evento.toString().contains("source=Button")) {
			elemId = ((Button) evento.getSource()).getId();
		} else if (evento.toString().contains("source=RadioButton")) {
			elemId = ((RadioButton) evento.getSource()).getId();
		}
		System.out.println("handleMicrodriveOptions:" + evento.toString() + " - " + elemId);

		// Seleccioón de microdrives
		if (elemId.startsWith("microdrive")) {
			microdriveSelected = Integer.parseInt(elemId.substring(10));
		}
		if (microdriveSelected == 0) return; //No podemos operar
		// Realizar operacion
		String radioButtonId = "microdrive" +String.valueOf(microdriveSelected);

		switch (elemId) {
			case "cartridgeInsert":
				String cartridgeFileName = insertMicrodriveCartridge(microdriveSelected, true);

				if (mdvStage.getScene().getRoot() != null && !cartridgeFileName.isEmpty()) {
    				RadioButton radioButton = (RadioButton)((BorderPane)mdvStage.getScene().getRoot()).getCenter().lookup("#" + radioButtonId);
					if (radioButton == null) {
						System.out.println("No encontrado");
					} else {
						radioButton.setText(String.valueOf(microdriveSelected) + ": Cartucho " + cartridgeFileName);
					}
				}
				break;
			case "cartridgeExtract":
				insertMicrodriveCartridge(microdriveSelected, false);
				if (mdvStage.getScene().getRoot() != null) {
					RadioButton radioButton = (RadioButton)((BorderPane)mdvStage.getScene().getRoot()).getCenter().lookup("#" + radioButtonId);
					if (radioButton == null) {
					System.out.println("No encontrado");
					} else {
						radioButton.setText("Microdrive " + String.valueOf(microdriveSelected) + " vacio");
					}
				}
				break;

		}

	}


	// Inserta o extrae un cartucho en un microdrive
	// Devuelve el nombre del fichero que contiene el cartucho o un string vacio (en caso de expulsion o error)
	private String insertMicrodriveCartridge(int mdvIndex, boolean op) {
		String returnValue = "";

		// Primero verificamos que esté conectado el IF1, si no es así no hacemos nada
		if (!config.getBoolean("ZXSpectrum", "zxinterface1", false))
			return "";


		if (op) {
			// Insertar cartucho
			// Seleccion de fichero
			FileChooser fileChooser = new FileChooser();
			fileChooser.getExtensionFilters().addAll(new FileChooser.ExtensionFilter("RMD Files", "*.rmd"), 
													new FileChooser.ExtensionFilter("MDR Files", "*.mdr"));
			String directorio = config.get("SpectrumLauncher", "microdrive_cartridges_directory", "none");
			if (!directorio.equals("none"))
				fileChooser.setInitialDirectory(new File(directorio));
			File selectedFile = fileChooser.showOpenDialog(mdvStage);
			if (selectedFile == null)
				return "";

			String fileName = selectedFile.getAbsolutePath();
			System.err.println("filename " + fileName);
			try {
				MdvCartridge mdv;
				if (fileName.endsWith(".rmd") || fileName.endsWith(".mdr")) {
					if (fileName.endsWith(".rmd") ) {
						mdv = new MdvCartridgeRMD();
					} else {
						mdv = new MdvCartridgeMDR();
					}
					System.err.println("cartucho microdrive creado ");
					mdv.open(fileName); 
					System.err.println("Antes de SpectrumHandler.plugInObject");
					SpectrumHandler.plugInObject(Constants.ZXMICRODRIVE1 + mdvIndex - 1, (ZXPlugInObject) mdv);
					System.err.println("SpectrumHandler.plugInObject");
					// Ponemos en el menu el nombre del cartucho cargado
					// interface2Cartridge
					MenuBar mainMenuBar = (MenuBar) launcherStage.getScene().getRoot().lookup("#mainMenuBar");
					if (mainMenuBar == null)
						System.err.println("mainMenuBar es nulo");
					String menuItemId = "microdrive" + String.valueOf(mdvIndex);
					MenuItem menuItem = findMenuItemById(mainMenuBar, menuItemId);
					if (menuItem == null)
						System.err.println("menuItem es nulo");
					menuItem.setText(String.valueOf(mdvIndex) + ": Cartucho " + selectedFile.getName());
					// Si ha cambiado el directorio actualizamos el fichero de configuracion
					if (!directorio.equals(selectedFile.getParent())) {
						config.set("SpectrumLauncher", "microdrive_cartridges_directory", selectedFile.getParent());
					}
					returnValue = selectedFile.getName();
				}

			} catch (Exception e) {
				System.out.println(e.toString());
				System.out.println("Unable to load mdv file");
				e.printStackTrace();
			}
		}
		// op false extraer cartucho si está
		else {
			MenuBar mainMenuBar = (MenuBar) launcherStage.getScene().getRoot().lookup("#mainMenuBar");
			if (mainMenuBar == null)
				System.out.println("mainMenuBar es nulo");
			String menuItemId = "microdrive" +String.valueOf(mdvIndex);
			MenuItem menuItem = findMenuItemById(mainMenuBar, menuItemId);
			if (menuItem == null)
				System.out.println("menuItem es nulo");
			// Si no hay cartucho no hay que hacer nada
			String textoVacio = "Microdrive " + String.valueOf(mdvIndex) + " vacio";
			if (menuItem.getText().equals(textoVacio))
				return "";
			// Hay cartucho: sacarlo y reiniciar opcion de menu

			// Sacamos el cartucho
			MdvCartridge mdv = null;
			SpectrumHandler.plugInObject(Constants.ZXMICRODRIVE1 + mdvIndex - 1, (ZXPlugInObject) mdv);
			// Menu sin cartucho
			menuItem.setText(textoVacio);

		}
		return returnValue;
	}


	// Método para gestionar las utilidades de los microdrives
	// Basicamente crear microdrives en diferentes formatos y longitudes de cinta
	@FXML
	private void showMdvCartridgeUtils(BorderPane borderPane) { 

		// Vamos a crear la ventana con un FXML
		try {
			FXMLLoader loader = new FXMLLoader(getClass().getResource("MicrodriveUtilsCenter.fxml"));
			Node centerRoot = loader.load();
			borderPane.setCenter(centerRoot);
			// Inicializamos las variables de recogida de configuracion
			mdvCartFormatType = -1;
			mdvCartFormatted = false;
			mdvCartType = -1;


		} catch (Exception e) {
			e.printStackTrace();
		}

	}


	// Gestor de opciones de MicrodriveUtilsCenter.fxml
	// Para cada evento va recogiendo los datos para la creación del cartucho
	// - cartridgeCreate lanza la creación del cartucho
	// Opciones de utilidades de microdrive
	// Crear cartucho de microdrive. Parametros:
	// - Formato
	// - Tamaño
	@FXML
	private void handleMicrodriveUtils(Event evento) {
		String elemId = "";
		System.out.println("handleMicrodriveUtils:" + evento.toString() + " - " + evento.getSource().toString() + " - " + evento.getClass().getName());
		if (evento.toString().contains("source=Button")) {
			elemId = ((Button) evento.getSource()).getId();
		} else if (evento.toString().contains("source=RadioButton")) {
			elemId = ((RadioButton) evento.getSource()).getId();
		} else if (evento.toString().contains("source=ComboBox")) {
			elemId = ((ComboBox) evento.getSource()).getId();
		}
		System.out.println("handleMicrodriveUtils:" + evento.toString() + " - " + elemId);
		
		// Realizar operacion o recoger configuracion
		switch (elemId) {
			// Operacion cartridgeCreate
			case "cartridgeCreate":
				// Obtenemos el nombre del cartucho
				String cartridgeName = ((TextField)((BorderPane)mdvStage.getScene().getRoot()).getCenter().lookup("#txtCartridgeName")).getText();
				if (mdvCartType == Constants.MDV_CART_TYPE_CUSTOM_SIZE && mdvCartSize != 128) {
					//@SuppressWarnings("unchecked")
					mdvCartSize = ((Spinner<Integer>)((BorderPane)mdvStage.getScene().getRoot()).getCenter().lookup("#spinnerValor")).getValue();
					System.out.printf("handleMicrodriveUtils: mdvCartSize %d \n", mdvCartSize);
				}
				mdvCartridgeCreate(cartridgeName);
				break;
			case "cartridgeReadOnly":
				mdvCartridgeWriteProtected(true);
				break;
			case "cartridgeWriteEnable":
				mdvCartridgeWriteProtected(false);
				break;
			// Configuración de operaciones para cartridgeCreate
			case "MDR":
				mdvCartFormatType = Constants.MDV_CART_FMT_TYPE_MDR;
				break;
			case "RMD":
				mdvCartFormatType = Constants.MDV_CART_FMT_TYPE_RMD;
				break;
			case "preformated":
				mdvCartFormatted = true;
				break;
			case "unformated":
				mdvCartFormatted = false;
				break;
			case "standard":
				mdvCartType = Constants.MDV_CART_TYPE_STD;
				break;
			case "maximum":
				mdvCartType = Constants.MDV_CART_TYPE_CUSTOM_SIZE; // Custom size
				mdvCartSize = 128;
				break;
			case "customLength":
				mdvCartType = Constants.MDV_CART_TYPE_CUSTOM_LENGTH;
				System.out.printf("handleMicrodriveUtils: mdvCartLength %d \n", mdvCartLength);
				break;
			case "customCapacity":
				mdvCartType = Constants.MDV_CART_TYPE_CUSTOM_SIZE;
				mdvCartSize = ((Spinner<Integer>)((BorderPane)mdvStage.getScene().getRoot()).getCenter().lookup("#spinnerValor")).getValue();
				break;
			case "comboOpciones":
				String comboOpcion = ((ComboBox<String>) evento.getSource()).getValue();
				mdvCartLength = Integer.parseInt(comboOpcion.substring(0,3));
				System.out.printf("handleMicrodriveUtils: mdvCartLength %d \n", mdvCartLength);
				break;
		}

	}


	// Creación del cartucho
	// cartridgeName: nombre interno del cartucho
	//
	private void mdvCartridgeCreate(String cartridgeName) {
		// Gestión de la creación de cartucho lanzada desde Utils
		System.out.println("mdvCartridgeCreate");
		// Validación de que hemos seleccionado los elementos adecuados para la creación
		// JAC de momento no lo hacemos
		MdvCartridge mdr = null;
		FileChooser fileChooser = new FileChooser();
		String directorio = config.get("SpectrumLauncher", "microdrive_cartridges_directory", "none");
		if (!directorio.equals("none"))
			fileChooser.setInitialDirectory(new File(directorio));
		switch (mdvCartFormatType) {
			case Constants.MDV_CART_FMT_TYPE_MDR:
				mdr = new MdvCartridgeMDR();
				fileChooser.getExtensionFilters().addAll(new FileChooser.ExtensionFilter("MDR Files", "*.mdr"));
				break;
			case  Constants.MDV_CART_FMT_TYPE_RMD:
				mdr = new MdvCartridgeRMD();
				fileChooser.getExtensionFilters().addAll(new FileChooser.ExtensionFilter("RMD Files", "*.rmd"));
				break;
		}

		File selectedFile = fileChooser.showSaveDialog(mdvStage);
		if (selectedFile == null)
			return;
		String fileName = selectedFile.getAbsolutePath();
		// Si ha cambiado el directorio actualizamos el fichero de configuracion
		if (!directorio.equals(selectedFile.getParent())) {
			config.set("SpectrumLauncher", "microdrive_cartridges_directory", selectedFile.getParent());
		}

		// Verificamos si tiene extensión y si no la tiene o no es la estandar se la asignamos
		String nameOfFile = selectedFile.getName();
		String extensionOfFile = "";
		int indiceExtension = nameOfFile.lastIndexOf(".");
		if (indiceExtension >= 0) {
			extensionOfFile = nameOfFile.substring(indiceExtension + 1);
		}
		if (indiceExtension == 0 || (!extensionOfFile.equalsIgnoreCase("mdr") && !extensionOfFile.equalsIgnoreCase("rmd")) ) {
			// No tiene extension o no es mdr o rmd, le forzamos la extension
			switch (mdvCartFormatType) {
				case Constants.MDV_CART_FMT_TYPE_MDR:
					fileName = fileName  + ".mdr";
					break;
				case  Constants.MDV_CART_FMT_TYPE_RMD:
					fileName = fileName  + ".rmd";
					break;
			}
		}

		// Obtención del dato de longitud o tamaño
		int cartridgeLengthOrSize = 0;
		switch (mdvCartType) {
			case Constants.MDV_CART_TYPE_CUSTOM_SIZE:
				cartridgeLengthOrSize = (mdvCartSize>127?127:mdvCartSize); // Si es 128 queremos el máximo
				break;
			case Constants.MDV_CART_TYPE_CUSTOM_LENGTH:
				cartridgeLengthOrSize = mdvCartLength;
				break;
		}

		System.out.printf("create(filename %s, mdvCartType %d, cartridgeLengthOrSize %d, mdvCartFormatted %b, cartridgeName %s)\n", fileName, mdvCartType, cartridgeLengthOrSize, mdvCartFormatted, cartridgeName );
		mdr.create(fileName, mdvCartType, cartridgeLengthOrSize, mdvCartFormatted, cartridgeName);

	}

	// Protección/desprotección de cartucho
	private void mdvCartridgeWriteProtected(boolean writeProtected) {
		System.out.printf("mdvCartridgeWriteProtected %b\n", writeProtected);

		// Seleccion de fichero
		FileChooser fileChooser = new FileChooser();
		fileChooser.getExtensionFilters().addAll(new FileChooser.ExtensionFilter("RMD Files", "*.rmd"), 
												new FileChooser.ExtensionFilter("MDR Files", "*.mdr"));
		String directorio = config.get("SpectrumLauncher", "microdrive_cartridges_directory", "none");
		if (!directorio.equals("none"))
			fileChooser.setInitialDirectory(new File(directorio));
		File selectedFile = fileChooser.showOpenDialog(mdvStage);
		if (selectedFile == null)
			return;

		String fileName = selectedFile.getAbsolutePath();
		System.err.println("filename " + fileName);

		try {
			MdvCartridge mdv;
			if (fileName.endsWith(".rmd") || fileName.endsWith(".mdr")) {
				if (fileName.endsWith(".rmd") ) {
					mdv = new MdvCartridgeRMD();
				} else {
					mdv = new MdvCartridgeMDR();
				}
				mdv.open(fileName); 
				System.err.println("cartucho microdrive abierto ");
				boolean resultado = mdv.setWriteProtection(writeProtected);
				System.err.printf("cartucho microdrive resultado %b\n", resultado);
				if (resultado) {
					mdv.save();
					System.err.printf("cartucho microdrive salvado\n");
				}
				// Si ha cambiado el directorio actualizamos el fichero de configuracion
				if (!directorio.equals(selectedFile.getParent())) {
					config.set("SpectrumLauncher", "microdrive_cartridges_directory", selectedFile.getParent());
				}
			}
		} catch (Exception e) {
			System.out.println(e.toString());
			System.out.println("Unable to change writeProtected");
			e.printStackTrace();
		}
	}



	////////////////////////////////////////////////////////////////
	/// Fin de Métodos de Gestión de Microdrives y Cartuchos de microdrive
	////////////////////////////////////////////////////////////////



	private boolean dialogoContinuar() {
		Alert alert = new Alert(AlertType.WARNING,
				"La operacion solicitada requiere reiniciar la emulación. ¿Desea continuar? ",
				ButtonType.YES,
				ButtonType.NO);
		alert.setTitle("Aviso de reinicio");
		alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
		Optional<ButtonType> result = alert.showAndWait();

		if (result.get() == ButtonType.YES)
			return true;
		return false;
	}




	// Método para asignar a variables de la clase los valores obtenidos del fichero
	// de propiedades
	// El beneficio de esta operación es la rapidez en el acceso a los datos de
	// configuración (variable local contra llamada a método)
	protected static void setConfigValues() {

		// Gestión de variables de soporte para entrada al joystick por teclas de cursor
		// o teclas de keypad o ninguno
		// Realmente esto es el Joystick device
		// opciones: "cursors", "keypad", "none"
		// "cursors" -> los cursores
		// "keypad" -> los cursores del keypad, los cursores se comportan como los del
		// Spectrum Plus
		// "none" -> ninguno, los cursores se comportan como los del Spectrum Plus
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

	// Método para configurar el menú de acuerdo a lo que hay en el fichero de
	// configuración
	private void setConfigOnMenuBar(MenuBar menu) {
		RadioMenuItem targetItem;

		// ZXInterface1 on/off
		targetItem = (RadioMenuItem) findMenuItemById(menu, "interface1OnOff");
		if (config.getBoolean("ZXSpectrum", "zxinterface1", false))
			targetItem.setSelected(true);
		else
			targetItem.setSelected(false);

		// ZXInterface2 on/off
		targetItem = (RadioMenuItem) findMenuItemById(menu, "interface2OnOff");
		if (config.getBoolean("ZXSpectrum", "zxinterface2", false))
			targetItem.setSelected(true);
		else
			targetItem.setSelected(false);

		// Kempston interface
		targetItem = (RadioMenuItem) findMenuItemById(menu, "interfaceKempstonOnOff");
		targetItem.setSelected(config.getBoolean("ZXSpectrum", "kempston", false));

		// Cursores interface
		targetItem = (RadioMenuItem) findMenuItemById(menu, "interfaceCursoresOnOff");
		targetItem.setSelected(config.getBoolean("ZXSpectrum", "cursores", false));

		// ZX Printer
		targetItem = (RadioMenuItem) findMenuItemById(menu, "zxPrinterOnOff");
		targetItem.setSelected(config.getBoolean("ZXSpectrum", "zxprinter", false));

		// ZX Printer output mode
		String outputMode = config.get("ZXSpectrum", "zx_printer_output_mode", "auto");
		switch (outputMode) {
			case "auto":
				targetItem = (RadioMenuItem) findMenuItemById(menu, "zxPrinterAuto");
				break;
			case "manual":
				targetItem = (RadioMenuItem) findMenuItemById(menu, "zxPrinterManual");
				break;
		}
		targetItem.setSelected(true);

		// Joystick de entrada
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

		// Conexión de Joystick a Interface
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

	// Método auxiliar para buscar un MenuItem por fx:id
	private MenuItem findMenuItemById(MenuBar menuBar, String id) {
		List<Menu> menusToCheck = new ArrayList<>(menuBar.getMenus());

		while (!menusToCheck.isEmpty()) {
			Menu currentMenu = menusToCheck.remove(0); // pop

			for (MenuItem item : currentMenu.getItems()) {
				if (item instanceof MenuItem && id.equals(item.getId())) {
					return item;
				} else if (item instanceof Menu) {
					menusToCheck.add(0, (Menu) item); // push
				}
			}
		}
		return null; // no encontrado
	}

	/////////////////////////////////////////////////////////
	// El Spectrum necesita un main
	/////////////////////////////////////////////////////////
	public static void main(String[] args) {

		// Cargamos la configuración
		config = new ConfigManager("emulator.properties");
		setConfigValues();
		// Lanzamos el entorno de la emulación
		launch(args);
		// Salvamos posibles cambios de configuración
		config.saveToFile();
		System.exit(0);

	}

}