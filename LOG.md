# Registro de estado del emulador

## 11/11/2026 - Soporte para ZX Interface1 y microdrives
 - Es la última versión del emulador  
 - Nuevas funcionalidades del emulador
   - Se añade soporte para el ZX Interface1 y los microdrives.
   - Se añade soporte para cartuchos de microdrive en formato MDR y RMD ([ZesarUX](https://github.com/chernandezba/zesarux)).
   - Soporte para la creación y formateado de cartuchos de microdrives de varias capacidades en formato MDR y RMD (ZesarUX).
 - Mejoras
   - Mejoras en la generación del borde de pantalla en la ULA.
   - Añadidos scripts de bash para entornos Linux.
   - ZXPrinter: correciones para salvar la impresión en directorio en Linux.
 - Documentación
   - La documentación se escribirá en español y se traducirá de forma automática a inglés si procede.
   - Se documenta la ejecución del emulador en entornos Linux.

## 22/12/2025 - Salida de impresora y copia de pantalla
 - Cambios en las clases java
   - Se verifica la compatibilidad del código desde Java 8 hasta la última versión en curso Java 25
   - JavaFX se gestiona como librería de módulos separada
 - Nuevas funcionalidades
   - Se añade la ZX Printer con impresión a fichero PNG automática o manual (lo imprimido se deja en un buffer y se puede revisar antes de salvar)
   - Nueva opción para salvar la pantalla a fichero PNG (solo parte de vídeo)
 - Mejoras
   - Se añade en el interface Sinclair ZX Interface2 soporte para cartuchos ROM de 8 KB.
 - Documentación
   - Se añaden los resultados de la ejecución del test "Z80 Test Suite" de Mark Woodmass

## 21/11/2025 - Periféricos para el Spectrum 48k
 - Cambios en las clases java
   - Se añade una clase adicional SpectrumHandler con la función de manejar tanto el Spectrum como sus periféricos
   - Se añade interface Joystick para gestionar los diferentes interfaces de joystick que se añadan al emulador
   - Se crea nueva clase ZX48Bus e interface ZX48TOMCS para soportar la funcionalidad _ROMCS del Spectrum 48k.
 - Nuevas funcionalidades del emulador
   - Se añade emulación de interface Kempston para joystick.
   - Los botones del joystick se emulan con los cursores o el teclado numérico.
   - Se añade emulación de interface Cursor (Protek o AGF)
   - Se añade emulación de interface Sinclair ZX Interface2 con soporte para Joystick y cartuchos ROM de 16 KB.
 - Documentación
   - Se añaden los resultados de la ejecución del test de Frank Cringle con [Z80TestZex.md](src/aux_code/Z80TestZex.md).

## 01/10/2025 - Emulación de Spectrum 48k
 - Primera versión funcional del emulador
   - ULA con video y sonido (con limitaciones en video y bastante trabajo de mejora pendiente).
   - Velocidad de CPU aproximada (con bastante margen de error).
   - Teclado.
   - Carga de cintas en formato TAP y soporte parcial para TZX.
   - Salvado de cintas en formato TAP con el SAVE estándar.
   - Opciones de RESET, RESTART, Acelerar la CPU (ejecuta lo más rápido que pueda, sin sonido).

## 29/09/2025 - Emulación de Z80 y primer test

 - La emulación de la CPU Z80 ya está completa.
 - Se dispone de un programa de pruebas que ejecuta el test de Frank Cringle. Más información en [Z80TestZex.md](src/aux_code/Z80TestZex.md)
 - Para ejecutar el test en el símbolo del sistema de Windows compilar y ejecutar:

 >Compilar.cmd  
 >CompilarAux.cmd  
 >AuxLauncher.cmd Z80TestZex
 
