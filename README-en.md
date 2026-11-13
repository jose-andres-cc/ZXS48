# ZXS48 emulator
Emulator for the Sinclair ZX Spectrum written in Java

## Main questions
**Spanish version of the documentation**  
The Spanish version of the documentation can be found here: [README.md](README.md). The reference documentation is the one written in Spanish, unless the aforementioned version is not available.  

**Why another Spectrum emulator if there are already so many good ones?**  
Because I don't fully understand how they work internally and the best way to know how something works is to build it. If you are searching for a good Spectrum emulator written in Java you can find a fantastic one here: [JSpeccy](https://github.com/jsanchezv/JSpeccy).

**It is new from scratch?**  
The code has been build from scratch using Java. The project is based on some ideas proposed in [Hazte un Spectrum](https://efepuntomarcos.wordpress.com/2012/08/27/hazte-un-spectrum-1-parte/). The main goal is one component (CPU, memory, ULA) per class. When possible, there is no distributed logic for a component across classes. Sometimes, some of the logic or definitions are moved to other classes to avoid creating classes that are too large.

**What are the Java requirements?**  
The code requires Java 8 (or a later version) and JavaFX. Currently, JavaFX is generally not included with Java, so you must specify the path to its installation directory in order to compile and run the emulator. The provided scripts and instructions assume that JavaFX is not integrated into the Java JDK. Other configurations will require modifying the scripts.  

**How accurate is the Z80 emulation?**  
You can find a list of Z80 tests and their results [here](Z80_tests.md).

**Current status**  
The project is now complete and this emulator will no longer receive updates or fixes. You can check its status log [here](LOG-en.md).

**What features does this emulator have?**  
It includes the following:
- Basic emulation of a ZX Spectrum/ZX Spectrum+ (they are identical, except for the keyboard) in its standard 48K configuration..
- Emulation of loading and saving TAP/TZX tapes (supports instant loading/saving and standard ROM format only).
- Emulation of the ZX Interface 1 (microdrives only), ZX Interface 2, ZX Printer, Kempston, and Cursor interfaces.
- Joystick emulation via the keyboard, with the option to connect it to the emulated interfaces (ZX Interface 2, Kempston, and Cursor).
- Options for saving the screen, resetting, restarting, and accelerating or slowing down the execution of the Z80 processor.

**How to start?**  
Now the emulator is functional. To bring it to life:  
- Meet the requirements: Java and compatible JavaFX installed.  
- **Windows**  
  - Configure the environment variable PATH_TO_FX with the lib path for JavaFX modules. Example:  
  > set PATH_TO_FX="C:\path\to\javafx\lib"  
  - Execute the following:  
  > Compilar.cmd  
  > SpectrumLauncher.cmd  
- **Linux**
  - Configure the environment variable PATH_TO_FX with the lib path for JavaFX modules. Example:  
  > export PATH_TO_FX="/path/to/javafx/lib"  
  - Execute the following:  
  > bash Compilar.sh  
  > bash SpectrumLauncher.sh  


**I want to know more about this development**  
See [status](LOG-en.md).

# Licensing
This project is under the GNU GPL license. Exceptions apply for some files. These files authors' and licenses can be seen in the source and documentation files (*.java & *.md files).