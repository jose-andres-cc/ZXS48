# ZXS48 emulator
Emulator for the Sinclair ZX Spectrum 48 written in Java

## Main questions
**Why another Spectrum emulator if there are already so many good ones?**  
Because I don't fully understand how they work internally and the best way to know how something works is to build it. If you are searching for a good Spectrum emulator written in Java you can find a fantastic one here: [JSpeccy](https://github.com/jsanchezv/JSpeccy).

**It is new from scratch?**  
The code has been build from scratch using Java. The project is based on some ideas proposed in [Hazte un Spectrum](https://efepuntomarcos.wordpress.com/2012/08/27/hazte-un-spectrum-1-parte/). The main goal is one component (CPU, memory, ULA) per class. When possible, there is no distributed logic for a component across classes.

**What are the Java requirements?**  
The code requires Java 8 or later and JavaFX. JavaFX now is not usually integrated with Java and requires pointing to the installation directory to compile and run the emulator.

**How accurate is the Z80 emulation?**  
You can find a list of Z80 tests and their results [here](Z80_tests.md).

**Current status**  
The status is working in progress. You can find here the current status [here](LOG.md).

**How to start?**  
Now the emulator is functional. To bring it to life:  
- Meet the requirements: Java and compatible JavaFX installed.  
- Configure the environment variable PATH_TO_FX with the lib path for JavaFX modules. Example:  
> set PATH_TO_FX="C:\path\to\javafx\lib"  
- Execute the following:  
> Compilar.cmd  
> SpectrumLauncher.cmd  

_Sorry, scripts only for Windows._

**I want to know more about this development**  
See [status](LOG.md).

# Licensing
This project is under the GNU GPL license. Exceptions apply for some files. These files authors' and licenses can be seen in the source and documentation files (*.java & *.md files).