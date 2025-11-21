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
	private Stage spectrumStage;
	private static Stage launcherStage;
	private static Parent launcherRoot;

	// Variables de soporte de configuración
	private static boolean keyboardSpectrumPlus;
	private static boolean joystickDeviceCursors;
	private static boolean joystickDeviceKeypad;

	@Override
	public void start(Stage stage) {
		spectrumStage = stage;
		stage.setOnCloseRequest(e -> Platform.exit());
		Spectrum = new Spectrum();
		Spectrum.setConfigData(config);
		Spectrum.start();

		//////////////////////////////////////
		// Menu en OTRA ventana
		//////////////////////////////////////
		launcherStage = new Stage();

		try {
			FXMLLoader loader = new FXMLLoader(getClass().getResource("SpectrumLauncherMenu.fxml"));
			launcherRoot = loader.load();
			launcherStage.setScene(new Scene(launcherRoot, 600, 400));
			launcherStage.show();
			Label zxClockLabelOnMenu = (Label) launcherRoot.lookup("#zxClockLabel");
			zxClockLabelOnMenu.setText("Hz: 0");
			ZXClock.setZXClockLabel(zxClockLabelOnMenu);
		} catch (Exception e) {
			e.printStackTrace();
		}

		// Teclado
		Scene scene = new Scene(Spectrum);
		scene.setOnKeyPressed(event -> handleKeyPress(event.getCode().toString()));
		scene.setOnKeyReleased(event -> handleKeyRelease(event.getCode().toString()));

		stage.setTitle("Spectrum Example");
		stage.setScene(scene);
		stage.show();

		launcherStage.setX(0);
		launcherStage.setY(0);

	}

	// Método que va a manejar las opciones de menu
	@FXML
	private void handleMenuOption(Event evento) {
		MenuItem menuElem = (MenuItem) evento.getSource();
		System.out.println("Event name:" + menuElem.getText());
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
			case "exit":
				Platform.exit();
				break;
			case "acelerar":
				Spectrum.setClockSpeed(Constants.CLOCK_SPEED_UNLIMITED);
				break;
			case "normal":
				Spectrum.setClockSpeed(Constants.CLOCK_SPEED_NORMAL);
				break;
		}
	}

	// Método que va a manejar el teclado, parte de key press
	private void handleKeyPress(String key) {
		// Manejar la tecla presionada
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

			// Atajos de teclado:
			// DELETE
			case "BACK_SPACE":
				Spectrum.pressKey(3, 0); // Shift -> Caps Shift
				Spectrum.pressKey(0, 9);
				break; // '0'
			// BREAK
			case "ESCAPE":
				Spectrum.pressKey(3, 0); // Shift -> Caps Shift
				Spectrum.pressKey(3, 9);
				break; // Space

			// Simbolos teclado en español
			// Solo puedo asignar atajos a las teclas que no necesitan de Shift porque es
			// una tecla que ya utilizo
			// Coma: COMMA
			case "COMMA":
				Spectrum.pressKey(3, 8); // Control -> Symbol Shift
				Spectrum.pressKey(3, 6);
				break; // N

			// Punto: PERIOD
			case "PERIOD":
				Spectrum.pressKey(3, 8); // Control -> Symbol Shift
				Spectrum.pressKey(3, 7);
				break; // M

			// Guion: MINUS (no esta en Spectrum +)
			case "MINUS":
				Spectrum.pressKey(3, 8); // Control -> Symbol Shift
				Spectrum.pressKey(2, 6);
				break; // J


		}

	}

	// Método que va a manejar el teclado, parte de key release
	private void handleKeyRelease(String key) {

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

			// Atajos de teclado:
			case "BACK_SPACE":
				Spectrum.releaseKey(3, 0); // Shift -> Caps Shift
				Spectrum.releaseKey(0, 9);
				break; // '0'
			// BREAK
			case "ESCAPE":
				Spectrum.releaseKey(3, 0); // Shift
				Spectrum.releaseKey(3, 9);
				break; // Space

			// Coma: COMMA
			case "COMMA":
				Spectrum.releaseKey(3, 8); // Symbol Shift
				Spectrum.releaseKey(3, 6);
				break; // N
			// Punto: PERIOD
			case "PERIOD":
				Spectrum.releaseKey(3, 8); // Control -> Symbol Shift
				Spectrum.releaseKey(3, 7);
				break; // M
			// Guion: MINUS (no esta en Spectrum +)
			case "MINUS":
				Spectrum.releaseKey(3, 8); // Control -> Symbol Shift
				Spectrum.releaseKey(2, 6);
				break; // J


		}
	}

	// Reset del ZX Spectrum
	private void onReset() {
		Spectrum.reset();
	}

	// Restart del ZX Spectrum, equivalente a apagar y encender
	private void onRestart() {
		Spectrum.restart();
	}


	// Selección de la cinta de la que leer bloques
	private void onSelectTape() 
	{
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

			// Si ha cambiado el directorio actualizamos el fichero de configuracion
			if (!directorio.equals(selectedFile.getParent())) {
				config.set("SpectrumLauncher", "cassette_directory", selectedFile.getParent());
			}
		} catch (Exception e) {
			System.out.println("Unable to load tape file");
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
				Spectrum.setTape(tape);
			}

		} catch (Exception e) {
			System.out.println("Unable to load tape file");
		}
	}


	protected static void setConfigValues() {
	}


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
		return null;
	}

	// El Spectrum necesita un main
	public static void main(String[] args) {

		config = new ConfigManager("emulator.properties");
		setConfigValues(); // De momento esta llamada no hace nada
		launch(args);
		config.saveToFile(); 
		System.exit(0);

	}

}