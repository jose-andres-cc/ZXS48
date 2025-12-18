
//ZX48ROMCS 
// Toda clase que quiera funcionar como ROM debe implementar este interface para poder ser gestionado en ese espacio
public interface ZX48ROMCS {

    // Métodos de interface a implementar
    public boolean isInternalROM();

    public int getROMCSType();

};