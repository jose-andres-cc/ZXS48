# Registro de estado del emulador

## 29/09/2025 - Emulación de Z80 y primer test

 - La emulación de la CPU Z80 ya está completa.
 - Se dispone de un programa de pruebas que ejecuta el test de Frank Cringle. Más información en [Z80TestZex.md](src/aux_code/Z80TestZex.md)
 - Para ejecutar el test en el símbolo del sistema de Windows compilar y ejecutar:

 >Compilar.cmd  
 >Compilar Aux.cmd  
 >AuxLauncher.cmd Z80TestZex
 
 ## 01/10/2025 - Emulación de Spectrum 48k
 - Primera versión funcional del emulador
   - ULA con video y sonido (con limitaciones en video y bastante trabajo de mejora pendiente).
   - Velocidad de CPU aproximada (con bastante margen de error).
   - Teclado.
   - Carga de cintas en formato TAP y soporte parcial para TZX.
   - Salvado de cintas en formato TAP con el SAVE estándar.
   - Opciones de RESET, RESTART, Acelerar la CPU (ejecuta lo más rápido que pueda, sin sonido).

