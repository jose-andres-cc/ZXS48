
// Clase base de un cartucho
// Clase ZXInterface2Cartridge de la que van a heredar los cartuchos que se inserten en el Interface2
abstract class ZXInterface2Cartridge {
	// Métodos que deben ser implementados en las clases derivadas
	public abstract byte read(int address);

}

// Cartucho con memoria de solo lectura
// No contemplamos cartuchos que NO sean de 16K
class ZXInterface2CartridgeStandard extends ZXInterface2Cartridge implements ZXPlugInObject {
	private byte[] cartridgeData;
	private int cartridgeSize;
	private byte addressMask;

	// Constructor para inicializar la memoria ROM
	public ZXInterface2CartridgeStandard(RomFile romData) {
		// Obtenemos el dato del tamaño del cartucho
		cartridgeSize = romData.getRomSize();
		cartridgeData = new byte[cartridgeSize];
		byte[] data = romData.getRomData();
		// No comprobamos el tamaño de la ROM
		for (int i = 0; i < cartridgeSize; i++)
			cartridgeData[i] = data[i];
		System.out.printf("Cartridge standard created.\n");
		// Generamos la máscara de acceso a la ROM
		addressMask = (byte) ((cartridgeSize -1)& 0xFFFF);
	}

	// Método para leer un valor desde una dirección específica
	@Override
	public byte read(int address) {
		return cartridgeData[(address & addressMask)];
	}

	@Override
	public String getZXClass() {
		return "ZXInterface2Cartridge";
	}

	@Override
	public String getZXType() {
		return "Standard";
	}

}