

//ZXClock
//	addTstates
//	createTimer
//	resetTimer -> asigna valor actual de Tstates al timer
//	getResetTimerDeltaTstates ->obtiene delta en Tstates desde el último resetTimer o getResetTimerDelta y asigna valor actual de Tstates al timer
//	(no implementado) getResetTimerDeltaMillis ->obtiene delta en milisegundos desde el último resetTimer o getResetTimerDelta y asigna valor actual de Tstates al timer
//	(no implementado) getResetTimerDeltaNanos ->obtiene delta en nanosegundos desde el último resetTimer o getResetTimerDelta y asigna valor actual de Tstates al timer	
//	getTimerDeltaTstates ->obtiene delta en Tstates desde el último resetTimer o getResetTimerDelta
//	(no implementado) getTimerDeltaMillis ->obtiene delta en milisegundos desde el último resetTimer o getResetTimerDelta
//	(no implementado) getTimerDeltaNanos ->obtiene delta en nanosegundos desde el último resetTimer o getResetTimerDelta
//	deleteTimer -> no creo que lo use pero por si acaso
	
import java.util.Map;
import java.util.HashMap;
import javafx.scene.control.Label;
import javafx.application.Platform; 

public final class ZXClock {
	
	private static long tStatesCount = 0;
	private static HashMap<String, Long> timersMap = new HashMap<String, Long>();
	private static long tStatesCountPreviousLap = 0;
	private static long previousLapTime = 0;
	/* private static Label etiqueta; */
	private static Label zxClockLabel;
	private static boolean zxClockLabelOn = false;

	
	private void ZXClock() {
	}

	public static void addTStates(long tStates){
		tStatesCount += tStates;
		long currentLapMillis = System.currentTimeMillis() - previousLapTime;
		//Refresco de hercios medidos cada 5 segundos
		if ( currentLapMillis > 5000) {
			long herz = (tStatesCount - tStatesCountPreviousLap) / 5;
			if (zxClockLabelOn) {
				Platform.runLater(() -> { zxClockLabel.setText("Hz: " + herz); });
			}
			else {
				System.out.printf("Hz:%10d \n", herz);
			}
			tStatesCountPreviousLap = tStatesCount;
			previousLapTime = previousLapTime + currentLapMillis;
		}
		if (tStatesCount > 3500000*60*5) {
			tStatesCount = tStatesCount - (3500000*60*5);
			tStatesCountPreviousLap = tStatesCountPreviousLap - (3500000*60*5);
		}
		//long now = System.currentTimeMillis();
		//long sleepTime = (millisPerFrame - (now - lastFrame));
	}
	
	public static void createTimer (String timer){
		timersMap.put(timer, tStatesCount);
	}

	public static void resetTimer (String timer){
		timersMap.replace(timer, tStatesCount);
	}

	public static long getResetTimerDeltaTstates(String timer){
		long lastTStatesCount;
		long result;
		
		lastTStatesCount = timersMap.get(timer);
		timersMap.replace(timer, tStatesCount);
		if (tStatesCount > lastTStatesCount){
			result = tStatesCount - lastTStatesCount;
		} else {
			result = tStatesCount - lastTStatesCount + (3500000*60*5);
		}
		return (result);
	}
	
	public static long getTimerDeltaTstates(String timer){
		long lastTStatesCount;
		long result;
		
		lastTStatesCount = timersMap.get(timer);
		if (tStatesCount > lastTStatesCount){
			result = tStatesCount - lastTStatesCount;
		} else {
			result = tStatesCount - lastTStatesCount + (3500000*60*5);
		}
		return (result);
	}

	public static void deleteTimer (String timer){
		timersMap.remove(timer);
	}
	
	public static void setZXClockLabel(Label label){
		zxClockLabel = label;
		//zxClockLabel.setText("Iniciado label");
		zxClockLabelOn = true;
	}
/* 
	// Para pruebas de acceso a etiquetas
	public static void setEtiqueta(Label eti){
		etiqueta = eti;
	}
	
	public static void testEtiqueta(String texto){
		etiqueta.setText(texto);
	} */
	
}
	