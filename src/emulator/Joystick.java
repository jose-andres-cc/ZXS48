
//Joystick 
// Toda clase que defina un interface y quiera recibir datos de jystick debe implementar este interface
public interface Joystick {

//Métodos de interface a implementar con la entrada real
public  void setData(int joystickButton, boolean status);
};