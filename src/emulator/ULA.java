

import java.util.HashMap;


public class ULA extends Z80BusComponent {

	private int[] screenBitmapData = null;
	private int[] screenColorData = new int[32 * 24];
	private int screenArrayElementsPerRow = 0;
	private int frameTStates = 0;
	private int scanLineTStates = 0;
	private int scanLine = -1;
	private boolean screenDataDirty;
	private boolean blinkState;
	private int blinkingFrameCount = 0;
	private int borderRGBColor = 0x00000000;
	private int[] scanLineCurrentBorderColor = new int[240];

	private boolean borderHSyncDraw = true;
	private boolean borderBackSyncDraw = false;
	private boolean borderStartDraw = false;
	private	boolean borderLineRedraw = false;
	private	boolean borderRightStartDraw = false;
	private	boolean videoStart = false;
	private boolean frameBorderStart = false;
	private boolean frameBorderStartDraw = false;
	private int newColor = -1;
	private	int newColorStartPos = -1;
	private boolean debugBorder = false;

	private boolean irqRising = true;

	private int audioOutput = 0;
	private int dcAverage = 0;
	private short[] frameAudio = new short[SAMPLES_PER_FRAME];

	private boolean onWaveSampling = false;
	private int signalTStates = 0;
	private int previousSampleIndex = 0;
	private int	previousSample = 0;
	private int sample=0;
	private int cuentaSignals=0, cuentaUnos=0;
	private int lastSample=0;
	private boolean resetFrameAudio = false;

	private int ultimaMuestra = -1;

	private byte ULAIOData;
	private byte[] keyMatrix = new byte[8];
	private boolean autoKeyRelease;
	private static int colorTable[] = {
			0xFF000000,
			0xFF0000CD,
			0xFFCD0000,
			0xFFCD00CD,
			0xFF00CD00,
			0xFF00CDCD,
			0xFFCDCD00,
			0xFFCDCDCD,
			0xFF000000,
			0xFF0000FF,
			0xFFFF0000,
			0xFFFF00FF,
			0xFF00FF00,
			0xFF00FFFF,
			0xFFFFFF00,
			0xFFFFFFFF
	};


	private static final int TSTATES_PER_SCANLINE = (224);
	private static final int TVSCANLINES = (312);
	private static final int TSTATES_PER_FRAME = (TSTATES_PER_SCANLINE * TVSCANLINES);

	private static final int AUDIO_SAMPLE_RATE = (48000);
	private static final int SAMPLES_PER_FRAME = (AUDIO_SAMPLE_RATE / 50);
	private static final float TSTATES_PER_SAMPLE = 72.91666667f;

	
	public ULA() {
		super(16384, 16*1024,-1,0);
		HashMap<Integer, Integer> direccionesPares = new HashMap<Integer, Integer>();
		for(int i = 2; i < 256; i = i+2 ){
			direccionesPares.put(new Integer(i), new Integer(1));
		}
		setIORegionMap(direccionesPares);



		screenDataDirty = false;
		blinkState = false;
		for (int i = 0; i < keyMatrix.length; i++) {
			keyMatrix[i] = 0;
		}
		for (int i = 0; i < scanLineCurrentBorderColor.length; i++) {
			scanLineCurrentBorderColor[i] = 0;
		}

		for (int i = 0; i < frameAudio.length; i++) {
			frameAudio[i] = 0;
		}
	}


	@Override
	public void memWrite(int address, byte value) {
		super.memWrite(address, value);
		


		if (screenBitmapData == null) {
			System.out.println("NO BITMAP");
			return;
		}

		address = (short) (address & 0x3FFF);
		if (address > 0x1AFF)
			return;

		if (address < 0x1800)
		{
			short rowbase = (short) ((address >> 5) & 0x07FF);
			rowbase = (short) ((rowbase & 0xC0) | (((rowbase & 0x38) >> 3) & 0x1F) | ((rowbase & 0x07) << 3));

			int screenPointer = 0;
			screenPointer += (320 * 24);
			screenPointer += 32;
			screenPointer += (rowbase * screenArrayElementsPerRow);
			screenPointer += ((address & 0x001F) * 8);

			int attr = screenColorData[((rowbase / 8) * 32) + (address & 0x001F)];

			int inkColor;
			int paperColor;
			if (((attr & 0x80) != 0) && blinkState) {
				paperColor = colorTable[((attr & 0x40) >> 3) | (attr & 0x07)];
				inkColor = colorTable[(attr & 0x78) >> 3];
			} else {
				inkColor = colorTable[((attr & 0x40) >> 3) | (attr & 0x07)];
				paperColor = colorTable[(attr & 0x78) >> 3];
			}

			for (int dd = 7; dd >= 0; dd--) {
				screenBitmapData[screenPointer] = ((value & (1 << dd)) != 0) ? inkColor : paperColor;
				screenPointer++;
			}
			screenDataDirty = true;
		} else
		{
			int oldAttr = screenColorData[address - 0x1800];
			screenColorData[address - 0x1800] = (value & 0xFF);
			printChar(address - 0x1800, value & 0xFF);
		}

	}



	private void printChar(int charPos, int charAttr) {
		int memOffset = ((charPos & 0x300) << 3) | (charPos & 0xFF);


		int screenPointer = 32 + (320 * 24) + (((charPos / 32) * 8) * screenArrayElementsPerRow) + ((charPos & 0x001F) * 8);

		int inkColor;
		int paperColor;
		if (((charAttr & 0x80) != 0) && blinkState) {
			paperColor = colorTable[((charAttr & 0x40) >> 3) | (charAttr & 0x07)];
			inkColor = colorTable[(charAttr & 0x78) >> 3];
		} else {
			inkColor = colorTable[((charAttr & 0x40) >> 3) | (charAttr & 0x07)];
			paperColor = colorTable[(charAttr & 0x78) >> 3];
		}


		for (int yy = 0; yy < 8; yy++) {
			byte scanData = super.memRead(memOffset + 0x4000);
			int pixelPointer = screenPointer;
			for (int dd = 7; dd >= 0; dd--) {
				screenBitmapData[pixelPointer] = ((scanData & (1 << dd)) != 0) ? inkColor : paperColor;
				pixelPointer++;

			}
			memOffset += 256;
			screenPointer += screenArrayElementsPerRow;
		}
		screenDataDirty = true;
	}

	@Override
	public void ioWrite(int address, byte value) {
		if ((address & 0x01) == 1)
			return;

		ULAIOData = value;
		borderRGBColor = colorTable[value & 0x07];

	}

	@Override
	public byte ioRead(int address) {
		if ((address & 0x01) == 0) {
			byte keyData = (byte) 0xFF;
			keyData = (byte) 0xBF;
			byte row = (byte) ((address >> 8) ^ 0xFF);

			for (int dd = 0; dd < 8; dd++) {
				if ((row & (1 << dd)) != 0)
				{
					keyData &= ~keyMatrix[dd];
					if (autoKeyRelease)
						keyMatrix[dd] = 0x00;
				}
			}

			return (keyData);
		}
		System.out.printf("ioRead AQUI NO SE DEBE LLEGAR NUNCA address:%04x \n", address);
		return ((byte) 0xFF);
	}


	private void scanLine(boolean[] IRQ) {
		scanLineTStates %= TSTATES_PER_SCANLINE;
		scanLine++;
		if (scanLine >= TVSCANLINES)
		{
			IRQ[0] = true;
			scanLine = 0;
			if (++blinkingFrameCount > 16)
			{
				blinkingFrameCount = 0;
				blinkState = !blinkState;
				processBlinking();
			}
		}


		if ((scanLine < 24) || (scanLine > (263)))
			return;

		int bitmapLine = scanLine - 24;
		if (scanLineCurrentBorderColor[bitmapLine] == borderRGBColor)
			return;

		int screenPointer = 0;
		screenPointer += (bitmapLine * 320);

		if ((bitmapLine < 24) || (bitmapLine > 24 + 191)) {
			int pixelCounter = 320;
			do {
				screenBitmapData[screenPointer] = borderRGBColor;
				screenPointer++;
				pixelCounter--;
			} while (pixelCounter > 0);
		} else
		{
			int pixelCounter = 32;
			do {
				screenBitmapData[screenPointer] = borderRGBColor;
				screenPointer++;
				pixelCounter--;
			} while (pixelCounter > 0);

			screenPointer += 256;
			pixelCounter = 32;
			do {
				screenBitmapData[screenPointer] = borderRGBColor;
				screenPointer++;
				pixelCounter--;
			} while (pixelCounter > 0);
		}

		scanLineCurrentBorderColor[bitmapLine] = borderRGBColor;
		screenDataDirty = true;
	}




	private void processVideoBorder() {








		screenDataDirty=true;

		if (scanLine < 8){
			if(!frameBorderStart){
				frameBorderStart = true;
				frameBorderStartDraw = false;
				borderHSyncDraw = true;
				borderBackSyncDraw = false;
				newColor = -1;
				newColorStartPos = 0;
			}
			return;
		 }
			
		if ((scanLine >=8) && (scanLine <16)) {
			return;
		}

		if ((scanLine >=16) && (scanLine <40)) {
			return;
		}

		if ((scanLine >=40) && (scanLine <64)) {

			if (scanLineTStates <= 48){
				if (!frameBorderStartDraw) {
					if (debugBorder) System.out.printf("H1 newColorStartPos:%05d scanLine:%5d \n", newColorStartPos, scanLine);
					frameBorderStartDraw = true;
					newColor = borderRGBColor;
					newColorStartPos=0;
					borderStartDraw=false;
					return;
				}
				if (!borderHSyncDraw) {
					borderHSyncDraw = true;
					int bitmapLine = scanLine - 40 - 1;
					int screenPointer = bitmapLine * 320 + newColorStartPos;
					int pixelCounter = 320 - newColorStartPos;
					if (debugBorder) System.out.printf("H2 newColorStartPos:%05d scanLine:%5d bitmapLine:%5d pixelCounter:%5d\n", newColorStartPos, scanLine, bitmapLine, pixelCounter);
					do {
						screenBitmapData[screenPointer] = newColor;
						screenPointer++;
						pixelCounter--;
					} while (pixelCounter > 0);
					newColorStartPos=0;
					borderStartDraw=false;
					return;
				}
				return;
			}

			if ((scanLineTStates > 48) && (scanLineTStates <=56 )) {
				return;
			}

			if ((scanLineTStates > 56) && (scanLineTStates <=216 )) {
				if (!borderStartDraw) {
					if (debugBorder) System.out.printf("BS newColorStartPos:%05d scanLine:%5d \n", newColorStartPos, scanLine);
					borderStartDraw=true;
					newColor=borderRGBColor;
					borderHSyncDraw = false;
					newColorStartPos=0;
					return;
				}
				if (newColor != borderRGBColor) {
					int bitmapLine = scanLine - 40;
					int screenPointer = bitmapLine * 320 + newColorStartPos;
					int pixelCounter = 320 - newColorStartPos;
					if (debugBorder) System.out.printf("BP newColorStartPos:%05d scanLine:%5d bitmapLine:%5d pixelCounter:%5d\n", newColorStartPos, scanLine, bitmapLine, pixelCounter);
					do {
						screenBitmapData[screenPointer] = newColor;
						screenPointer++;
						pixelCounter--;
					} while (pixelCounter > 0);
					newColor = borderRGBColor;
					newColorStartPos = (scanLineTStates - 56) * 2;
					return;
				}
				return;
			}
			if ((scanLineTStates > 48) && (scanLineTStates <=56 )) {
				return;
			}


		}



		if ((scanLine >=64) && (scanLine <256)) {
			if (scanLineTStates <= 48){
				if (!frameBorderStartDraw) {
					if (debugBorder) System.out.printf("H1  newColorStartPos:%05d scanLine:%5d \n", newColorStartPos, scanLine);
					frameBorderStartDraw = true;
					newColor = borderRGBColor;
					newColorStartPos=0;
					borderStartDraw=false;
					borderRightStartDraw=false;
					return;
				}
				if (!borderHSyncDraw) {
					borderHSyncDraw = true;
					int bitmapLine = scanLine - 40 - 1;
					int screenPointer = bitmapLine * 320 + newColorStartPos;
					int pixelCounter = 320 - newColorStartPos;
					if (debugBorder) System.out.printf("H2  newColorStartPos:%05d scanLine:%5d bitmapLine:%5d pixelCounter:%5d\n", newColorStartPos, scanLine, bitmapLine, pixelCounter);
					do {
						screenBitmapData[screenPointer] = newColor;
						screenPointer++;
						pixelCounter--;
					} while (pixelCounter > 0);
					newColorStartPos=0;
					borderStartDraw=false;
					borderRightStartDraw = false;
					videoStart = false;
					return;
				}
				return;
			}

			if ((scanLineTStates > 48) && (scanLineTStates <=56 )) {
				return;
			}

			if ((scanLineTStates > 56) && (scanLineTStates <=72 )) {
				if (!borderStartDraw) {
					if (debugBorder) System.out.printf("BLS newColorStartPos:%05d scanLine:%5d \n", newColorStartPos, scanLine);
					borderStartDraw=true;
					newColor=borderRGBColor;
					borderHSyncDraw = false;
					newColorStartPos=0;
					return;
				}
				if (newColor != borderRGBColor) {
					int bitmapLine = scanLine - 40;
					int screenPointer = bitmapLine * 320 + newColorStartPos;
					int pixelCounter = 32 - newColorStartPos;
					if (debugBorder) System.out.printf("BLP newColorStartPos:%05d scanLine:%5d bitmapLine:%5d pixelCounter:%5d\n", newColorStartPos, scanLine, bitmapLine, pixelCounter);
					do {
						screenBitmapData[screenPointer] = newColor;
						screenPointer++;
						pixelCounter--;
					} while (pixelCounter > 0);
					newColor = borderRGBColor;
					newColorStartPos = (scanLineTStates - 56) * 2;
					return;
				}
				return;
			}
			if ((scanLineTStates > 72) && (scanLineTStates <=200 )) {
				if(!videoStart) {
					videoStart = true;
					int bitmapLine = scanLine - 40; 
					int screenPointer = bitmapLine * 320 + newColorStartPos;
					int pixelCounter = 32 - newColorStartPos;
					if (debugBorder) System.out.printf("VS  newColorStartPos:%05d scanLine:%5d bitmapLine:%5d pixelCounter:%5d\n", newColorStartPos, scanLine, bitmapLine, pixelCounter);
					do {
						screenBitmapData[screenPointer] = newColor;
						screenPointer++;
						pixelCounter--;
					} while (pixelCounter > 0);
					newColor = borderRGBColor;
					newColorStartPos = 32+256;
				}
				return;
			}

			if ((scanLineTStates > 200) && (scanLineTStates <=216 )) {
				if (!borderRightStartDraw) {
					if (debugBorder) System.out.printf("BRS newColorStartPos:%05d scanLine:%5d \n", newColorStartPos, scanLine);
					borderRightStartDraw=true;
					videoStart = false;
					newColor=borderRGBColor;
					borderHSyncDraw = false;
					newColorStartPos=32+256;
					return;
				}
				if (newColor != borderRGBColor) {
					int bitmapLine = scanLine - 40;
					int screenPointer = bitmapLine * 320 + newColorStartPos;
					int pixelCounter = 320 - newColorStartPos;
					if (debugBorder) System.out.printf("BRP newColorStartPos:%05d scanLine:%5d bitmapLine:%5d pixelCounter:%5d\n", newColorStartPos, scanLine, bitmapLine, pixelCounter);
					do {
						screenBitmapData[screenPointer] = newColor;
						screenPointer++;
						pixelCounter--;
					} while (pixelCounter > 0);
					newColor = borderRGBColor;
					newColorStartPos = (scanLineTStates - 56) * 2;
					return;
				}
				return;
			}



			if ((scanLineTStates > 216) && (scanLineTStates <=216 )) {
				return;
			}


		}

		if ((scanLine >=256) && (scanLine <280)) {

			if (scanLineTStates <= 48){
				if (!frameBorderStartDraw) {
					if (debugBorder) System.out.printf("H1 newColorStartPos:%05d scanLine:%5d \n", newColorStartPos, scanLine);
					frameBorderStartDraw = true;
					newColor = borderRGBColor;
					newColorStartPos=0;
					borderStartDraw=false;
					return;
				}
				if (!borderHSyncDraw) {
					borderHSyncDraw = true;
					int bitmapLine = scanLine - 40 - 1;
					int screenPointer = bitmapLine * 320 + newColorStartPos;
					int pixelCounter = 320 - newColorStartPos;
					if (debugBorder) System.out.printf("H2 newColorStartPos:%05d scanLine:%5d bitmapLine:%5d pixelCounter:%5d\n", newColorStartPos, scanLine, bitmapLine, pixelCounter);
					do {
						screenBitmapData[screenPointer] = newColor;
						screenPointer++;
						pixelCounter--;
					} while (pixelCounter > 0);
					newColorStartPos=0;
					borderStartDraw=false;
					return;
				}
				return;
			}

			if ((scanLineTStates > 48) && (scanLineTStates <=56 )) {
				return;
			}

			if ((scanLineTStates > 56) && (scanLineTStates <=216 )) {
				if (!borderStartDraw) {
					if (debugBorder) System.out.printf("BS newColorStartPos:%05d scanLine:%5d \n", newColorStartPos, scanLine);
					borderStartDraw=true;
					newColor=borderRGBColor;
					borderHSyncDraw = false;
					newColorStartPos=0;
					return;
				}
				if (newColor != borderRGBColor) {
					int bitmapLine = scanLine - 40;
					int screenPointer = bitmapLine * 320 + newColorStartPos;
					int pixelCounter = 320 - newColorStartPos;
					if (debugBorder) System.out.printf("BP newColorStartPos:%05d scanLine:%5d bitmapLine:%5d pixelCounter:%5d\n", newColorStartPos, scanLine, bitmapLine, pixelCounter);
					do {
						screenBitmapData[screenPointer] = newColor;
						screenPointer++;
						pixelCounter--;
					} while (pixelCounter > 0);
					newColor = borderRGBColor;
					newColorStartPos = (scanLineTStates - 56) * 2;
					return;
				}
				return;
			}


		}


		if ((scanLine >=280) && (scanLine <304)) {
			return;
		}

		if ((scanLine >=304) && (scanLine <312)) {
			if (!borderBackSyncDraw) {
				borderBackSyncDraw = true;
					int bitmapLine = 279 - 40;
					int screenPointer = bitmapLine * 320 + newColorStartPos;
					int pixelCounter = 320 - newColorStartPos;
					if (debugBorder) System.out.printf("BkP newColorStartPos:%05d scanLine:%5d bitmapLine:%5d pixelCounter:%5d\n", newColorStartPos, scanLine, bitmapLine, pixelCounter);
					do {
						screenBitmapData[screenPointer] = newColor;
						screenPointer++;
						pixelCounter--;
					} while (pixelCounter > 0);
				frameBorderStart = false;
				}
			return;
		}








	
	
	
	}



	private void processBlinking() {
		for (int charPos = 0; charPos < (32 * 24); charPos++) {
			int value = screenColorData[charPos];
			if ((value & 0x80) != 0)
				printChar(charPos, value);

		}
	}



	private void generateAudioNoFiltersFAS(int tStates, boolean[] frameAudioReady){

		if (frameTStates >= 3500000 / 50) {
			frameTStates %= 3500000 / 50;
			for (int i = 0; i < frameAudio.length; i++) {
				frameAudio[i] = 0;
			}
		}

		int sampleIndex = (frameTStates * SAMPLES_PER_FRAME) / (3500000/50);
		if (sampleIndex == previousSampleIndex) return;

		if (sampleIndex >= SAMPLES_PER_FRAME -1) {
			frameAudioReady[0] = true;
		}
		if (sampleIndex >= SAMPLES_PER_FRAME) {
			return;
		}

		int sample = 0;
		sample = ((ULAIOData & 0x10) != 0) ? +8192 : 0;
		sample += ((ULAIOData & 0x08) != 0) ? +4095 : 0;

		if (onWaveSampling) {
			if ( previousSample < 0 && sample > 0) {
				signalTStates = 0;
				frameAudio[sampleIndex] = (short)sample;
			} else if (previousSample > 0 && sample > 0) {
				signalTStates += tStates;
				frameAudio[sampleIndex] = (short)sample;
			} else if (previousSample > 0 && sample < 0) {
				signalTStates -= tStates;
				frameAudio[sampleIndex] = (short)sample;
			} else if (previousSample < 0 && sample < 0 && signalTStates > 0) {
				signalTStates -= tStates;
				frameAudio[sampleIndex] = (short)sample;
			} else if ( (previousSample < 0) && (sample < 0) && (signalTStates <= 0)) {
				signalTStates = 0;
				frameAudio[sampleIndex] = 0;
				onWaveSampling = false;
			}
		} else {
			if (sample > 0) {
				signalTStates = 0;
				frameAudio[sampleIndex] = (short)sample;
				onWaveSampling = true;
			} else {
				frameAudio[sampleIndex] = 0;
			}
		}

		previousSampleIndex = sampleIndex;
		previousSample = sample;



	}


	private void generateAudioNoFiltersAWS(int tStates, boolean[] frameAudioReady){

		
		if (frameTStates >= (3500000 / 50)) {
			frameTStates %= (3500000 / 50);
		}


		int sampleIndex = (frameTStates * SAMPLES_PER_FRAME) / (3500000/50);



		int signal=0;
 		switch( (ULAIOData >> 3 ) & 0x03  ){
			case 0: signal = 0; break;
			case 1: signal = (int) (16384*0.04); break;
			case 2: signal = (int) (16384*0.96); break;
			case 3: signal = (int) (16384*1); break;
		}


		if (sampleIndex != previousSampleIndex) {

			int tStatesResto;
			if (signal > 0){
				tStatesResto = tStates - (frameTStates - (int)((float)sampleIndex * TSTATES_PER_SAMPLE)) ;
				sample += (tStatesResto / TSTATES_PER_SAMPLE) * signal;
			}
			lastSample += (sample - lastSample) / 2 ; 
			frameAudio[previousSampleIndex] = (short)lastSample;
			sample = 0;
			if (signal > 0){
				tStatesResto = frameTStates - (int)((float)sampleIndex * TSTATES_PER_SAMPLE) ;
				sample += (tStatesResto / TSTATES_PER_SAMPLE) * signal;
			}
			if (sampleIndex < previousSampleIndex){
				frameAudioReady[0] = true;
			}

			

		}
		if (sampleIndex == previousSampleIndex) {
			if (signal > 0){
				sample += ((float)tStates / TSTATES_PER_SAMPLE) * signal;
			}
		}


			previousSampleIndex = sampleIndex;


		



	}



	

	public void processAudioVideo(int cycles, boolean[] IRQ, boolean[] frameAudioReady) {
		frameTStates += cycles;
		scanLineTStates += cycles;

		generateAudioNoFiltersAWS(cycles, frameAudioReady);


		
		if (scanLineTStates > TSTATES_PER_SCANLINE) {
			scanLineTStates %= TSTATES_PER_SCANLINE;
			scanLine++;
			if (scanLine >= TVSCANLINES)
			{
				scanLine = 0;
				if (++blinkingFrameCount > 16)
				{
					blinkingFrameCount = 0;
					blinkState = !blinkState;
					processBlinking();
				}
			}
		}
		if (scanLine == 0) {
			if (scanLineTStates> 72 && scanLineTStates<= 100 && !irqRising) {
				irqRising = true;
				IRQ[0] = true;
			}
			if (scanLineTStates> 100 && irqRising){
				irqRising = false;
			}
		}


		processVideoBorder();
		



	}


	public void processKey(int keyRow, int keyCol, boolean down) {
		if ((keyCol > 9) ||	(keyRow > 3))
			return;

		int rowIndex;
		int bitMask;
		if (keyCol < 5)
		{
			rowIndex = 3 - keyRow;
			bitMask = 0x01 << keyCol;
		} else
		{
			rowIndex = 4 + keyRow;
			bitMask = 0x01 << (9 - keyCol);
		}

		if (down)
			keyMatrix[rowIndex] |= bitMask;
		else
			keyMatrix[rowIndex] &= ~bitMask;

		System.out.printf("pressKey: keyRow:%02x keyCol:%02x bitMask:%02x \n", keyRow, keyCol, bitMask);
	}


	public void setScreenDataAdapter(int[] screenData, int pixelsPerScreenLine) {
		screenBitmapData = screenData;
		screenArrayElementsPerRow = pixelsPerScreenLine;

	};



	public boolean getScreenDataDirty() {
		return screenDataDirty;
	}

	public void setScreenDataDirty(boolean dataDirty) {
		screenDataDirty = dataDirty;
	}

	public short[] getFrameAudio() {
		return frameAudio;
	}

}
