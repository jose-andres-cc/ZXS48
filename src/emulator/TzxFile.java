import java.io.*;
import java.util.ArrayList;
import java.util.List;

////////////////////////////////////
// Gestión de bloques de datos TZX
// La gestión es parcial
class TzxBlock {
	private byte[] data;

	public TzxBlock(DataInputStream stream) throws IOException {
		// Un bloque TZX consiste en un encabezado de un byte indicando el ID Type. Cada
		// ID Type tiene su propia estructura.
		int blockID;
		int blockLength;
		int textLength;
		String text;

		blockID = stream.readUnsignedByte();
		System.out.printf("Bloque detectado: 0x%02X\n", blockID);

		// Manejar diferentes tipos de bloque (simplificado)
		switch (blockID) {
			case 0x10: // Bloque estándar
						// http://k1.spdns.de/Develop/Projects/zasm/Info/TZX%20format.html#STDSPEED
				int pauseAfter = endianToInt(stream.readUnsignedByte(), stream.readUnsignedByte());
				blockLength = endianToInt(stream.readUnsignedByte(), stream.readUnsignedByte());
				System.out.println("  Bloque estándar, tamaño: " + blockLength + " bytes, pausa: " + pauseAfter + ".");
				data = new byte[blockLength];
				stream.readFully(data);
				break;

			case 0x30: // Bloque de texto
						// http://k1.spdns.de/Develop/Projects/zasm/Info/TZX%20format.html#TEXTDESCR
				textLength = stream.readUnsignedByte();
				data = new byte[textLength];
				stream.readFully(data);
				text = new String(data, 0, textLength);
				System.out.println("  Texto: " + text);
				break;

			case 0x32: // ID 32 - Archive info
						// http://k1.spdns.de/Develop/Projects/zasm/Info/TZX%20format.html#ARCHINFO
				blockLength = endianToInt(stream.readUnsignedByte(), stream.readUnsignedByte());
				int numberOfStrings = stream.readUnsignedByte();
				for (int i = 0; i < numberOfStrings; i++) {
					int idText = stream.readUnsignedByte();
					textLength = stream.readUnsignedByte();
					data = new byte[textLength];
					stream.readFully(data);
					text = new String(data, 0, textLength);
					System.out.println("  Texto-> ID: " + idText + " " + text + ".");
				}
				break;

			default:
				System.out.println("  Tipo de bloque desconocido, saltando el resto del fichero...");
				stream.skip(stream.available());
				// El diseño de tzx no permite saltarse bloques si no sabemos su estructura (la
				// longitud del bloque depende del ID
				break;
		}
	}

	private int endianToInt(int lowByte, int highByte) { // Para todo tipo de indios
		return (highByte * 256 + lowByte);
	}

	public byte[] getData() {
		return data;
	}
}

////////////////////////////////////
// Gestión de ficheros de cintas en formato TZX
// Limitaciones:
// - Solo se gestionan los tipos de bloque x10, x30 y x32
// - Solo lee, no graba
class TzxFile implements TapeFile {
	// The file is identified with the first 8 bytes being 'ZXTape!' plus the 'end
	// of file' byte 26 (1A hex).
	// This is followed by two bytes containing the major and minor version numbers.
	//
	// Then the main body of the file follows. It consists of a mixture of blocks,
	// each identified by an ID byte.

	private TzxBlock[] currentTape;
	private int currentTapeBlock;

	@Override
	public void open(String fileName) {
		List<TzxBlock> blockList = new ArrayList<>();

		try (FileInputStream fileInputStream = new FileInputStream(fileName);
				DataInputStream stream = new DataInputStream(fileInputStream)) {

			if (isValidTzxFile(stream)) {
				int majorRevision = stream.readUnsignedByte();
				int minorRevision = stream.readUnsignedByte();

				while (stream.available() > 0) {
					TzxBlock newBlock = new TzxBlock(stream);
					blockList.add(newBlock);
				}
			}

		} catch (IOException e) {
			e.printStackTrace();
		}

		currentTape = blockList.toArray(new TzxBlock[0]);
		// Preparamos para leer el primer bloque
		currentTapeBlock = 0;
	}

	// Verificar encabezado del archivo TZX
	private static boolean isValidTzxFile(DataInputStream stream) throws IOException {
		// TZX Header es "ZXTape!" seguido de 0x1A
		byte[] headerBytes = new byte[8];
		stream.read(headerBytes, 0, 8);
		String header = new String(headerBytes, 0, 7);
		return header.equals("ZXTape!") && headerBytes[7] == 0x1A;
	}

	public TzxBlock[] getBlocks() {
		return currentTape;
	}

	@Override
	public byte[] tapeLoad(int bytesToLoad) {
		TzxBlock currentBlock = currentTape[currentTapeBlock++];

		return (currentBlock.getData());
	}

	@Override
	public boolean onLoad() {
		// Devuelve true o false dependiendo de si tenemos cinta cargada o no
		// No controlamos estar al final de la cinta
		if (currentTape.length > 0)
			return true;
		return false;
	}

	// No implementado
	@Override
	public void save(String fileName) {
	}

	// No implementado
	@Override
	public boolean onSave() {
		return false;
	}

	// No implementado
	@Override
	public void tapeSave(byte[] saveData) {
	}

}
