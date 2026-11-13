# ZXS48 Emulator
Emulador del Sinclair ZX Spectrum escrito en Java

## FAQ

**Versión de la documentación en inglés**  
La versión en inglés de la documentación puede encontrarse aquí: [README-en.md](README-en.md). La documentación de referencia es la escrita en español, salvo que la citada versión no esté disponible.  

**¿Por qué crear otro emulador de Spectrum si ya existen muchos buenos?**  
Porque no comprendo del todo cómo funcionan internamente, y la mejor forma de entender el funcionamiento de algo es construyéndolo. Si buscas un buen emulador de Spectrum escrito en Java, puedes encontrar uno fantástico aquí: [JSpeccy](https://github.com/jsanchezv/JSpeccy).

**¿Está desarrollado desde cero?**  
El código se ha desarrollado desde cero utilizando Java. El proyecto se basa en algunas ideas propuestas en [Hazte un Spectrum](https://efepuntomarcos.wordpress.com/2012/08/27/hazte-un-spectrum-1-parte/). El objetivo principal es que cada componente (CPU, memoria, ULA) corresponda a una clase específica. Siempre que es posible, la lógica de un componente no se encuentra dispersa entre varias clases. En algunas ocasiones parte de la lógica o definiciones se trasladan a otras clases para evitar crear clases demasiado grandes.

**¿Cuáles son los requisitos de Java?**  
El código requiere Java 8 (o una versión posterior) y JavaFX. Actualmente, JavaFX no suele venir integrado en Java, por lo que es necesario indicar la ruta de su directorio de instalación para compilar y ejecutar el emulador. Los scripts proporcionados y las instrucciones asumen que JavaFX no está integrado en Java JDK. Otras opciones requerirán modificar los scripts.  

**¿Qué nivel de precisión tiene la emulación del Z80?**  
Puedes consultar una lista de pruebas del Z80 y sus resultados [aquí](Z80_tests.md).

**Estado actual**  
El proyecto se da por finalizado y este emulador ya no recibirá mejoras o correcciones. Puedes consultar su registro de estado [aquí](LOG.md).

**¿Qué funcionalidades tiene este emulador?**  
Incluye lo siguiente:
- Emulación básica de un ZX Spectrum/ZX Spectrum+ (son idénticos excepto el teclado) en su configuración habitual de 48K.
- Emulación de carga y grabación de cintas TAP/TZX. Solo carga y grabación instantáneas y solo formato estandar de la ROM.
- Emulación de ZX Interface 1 (solo microdrives), ZX Interface 2, ZX Printer, Kempston y Cursor.
- Emulación de joystick con el teclado y posibilidad de conectarlo a los interfaces emulados (ZX Interface 2, Kempston y Cursor).
- Opciones de salvar pantalla, reset, reinicio y acelerar o frenar la ejecución del Z80.

**¿Cómo empezar?**  
El emulador ya es funcional. Para ponerlo en marcha:
- Asegúrate de cumplir los requisitos: tener instalados Java y una versión compatible de JavaFX.
- Sobre **Windows**
  - Configura la variable de entorno `PATH_TO_FX` apuntando a la ruta de la carpeta `lib` de los módulos de JavaFX. Ejemplo:
  > set PATH_TO_FX="C:\ruta\a\javafx\lib"
  - Ejecuta lo siguiente:
  > Compilar.cmd  
  > SpectrumLauncher.cmd
- Sobre **Linux**
  - Configura la variable de entorno `PATH_TO_FX` apuntando a la ruta de la carpeta `lib` de los módulos de JavaFX. Ejemplo:
  > export PATH_TO_FX="/ruta/a/javafx/lib"
  - Ejecuta lo siguiente:
  > bash Compilar.sh  
  > bash SpectrumLauncher.sh  
  
**Quiero saber más sobre este desarrollo**  
Consulta el [estado](LOG.md).

# Licencia  
Este proyecto se encuentra bajo la licencia GNU GPL. Se aplican excepciones a algunos archivos; los autores y las licencias correspondientes a dichos archivos pueden consultarse en el código fuente y en la documentación (archivos *.java y *.md).