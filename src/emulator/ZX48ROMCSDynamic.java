//ZX48ROMCSDynamic 
// Toda clase que quiera funcionar como ROM dinámica debe implementar este interface para poder ser gestionado en ese espacio
public interface ZX48ROMCSDynamic {

    //ROMCS dinamico (ojo, estos métodos son solo para el ROMCS dinámico)
    public int[] getROMCSAddressMap(); //Deberá devolver el mapa de direcciones de memoria donde dinámicamente activa el ROMSelect
    public boolean ROMCSAddressListener(int address); //Se invocará esta cadena cuando se invoque alguna dirección de las anteriores
    public void setZX48BusROMCSAdapter(ZX48Bus setZX48BusROMCS); // -> Para poder hacer la llamada ROMChipSelect -> (0) => page out (index) => page in
    public void setROMIndex(int ROMIndex); // -> Asignación de índice para la ROM del dispositivo para que pueda paginar In(myIndex)/Out(void)
    public void setROMCSAddressListener(ZX48ROMCSDynamic nextZX48ROMCSDynamicComponent); // -> asignación del siguiente componente en la cadena de componentes 
    //                                                                                          que responden al ROMCS dinámico

//ROMCSAddressListener
// Algortimo del listener
// Me pasan una dirección
// El orden de la cadena tiene que importar (el último tiene preferencia)
// opciones:
// - soy fin de cadena. Opciones:
//      - quiero poner mi ROM
//          -> indico que quiero poner mi ROM
//          -> realizo el cambio de ROM
//      - NO quiero poner mi ROM -> no hago nada, retorno
//      - quiero QUITAR mi ROM
//          -> ¿Está mi ROM puesta?
//              -> Si: quito mi ROM
//              -> No: no hago nada
// - NO soy fin de cadena. Opciones:
//      - quiero poner mi ROM
//          -> indico que quiero poner mi ROM
//          -> corto la cadena, nadie detrás podrá poner su ROM
//          -> realizo el cambio de ROM
//      - quiero poner mi ROM SI Y SOLO SI me dejan
//          -> paso el testigo al siquiente de la cadena
//          -> a la vuelta:
//              - si puedo poner mi ROM
//                    -> realizo el cambio de ROM
//              - no puedo poner mi ROM
//                      -> no hago nada, retorno
//      - NO quiero poner mi ROM -> no hago nada, llamo al siguiente de la cadena
//      - quiero QUITAR mi ROM
//          -> ¿Está mi ROM puesta?
//              -> Si: quito mi ROM, que para eso es mía, retorno
//              -> No: no hago nada, llamo al siguiente de la cadena
};
