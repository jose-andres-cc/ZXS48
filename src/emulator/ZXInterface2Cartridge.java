
// Clase base de un cartucho
// Clase ZXInterface2Cartridge de la que van a heredar los cartuchos que se inserten en el Interface2
abstract class ZXInterface2Cartridge {
    // Métodos que deben ser implementados en las clases derivadas
	public abstract byte read(int address);

}

//Cartucho con memoria de solo lectura
//No contemplamos cartuchos que NO sean de 16K
class ZXInterface2CartridgeStandard  extends ZXInterface2Cartridge implements ZXPlugInObject {
    private byte[] cartridgeData = new byte[16384];

    // Constructor para inicializar la memoria ROM
    public ZXInterface2CartridgeStandard(RomFile romData) {
 		byte[] data = romData.getRomData();
		for (int i = 0; i<16384; i++) cartridgeData[i] = data[i];
    }


    // Método para leer un valor desde una dirección específica
    public byte read(int address) {
        return cartridgeData[(address & 0xFFFF)];
    }

	public  String getZXClass(){
		return "ZXInterface2Cartridge";
	}
	
	public  String getZXType(){
		return "Standard";
	}


}