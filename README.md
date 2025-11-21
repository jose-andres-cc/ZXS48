# ZXS48 emulator
Emulator for the Sinclair ZX Spectrum 48 written in Java

## Main questions
**Why another Spectrum emulator if there are already so many good ones?**  
Because I don't fully understand how they work internally and the best way to know how something works is to build it. If you are searching for a good Spectrum emulator written in Java you can find a fantastic one here: [JSpeccy](https://github.com/jsanchezv/JSpeccy).

**It is new from scratch?**  
The code has been build from scratch using Java 8. The project is based on the ideas proposed on [Hazte un Spectrum](https://efepuntomarcos.wordpress.com/2012/08/27/hazte-un-spectrum-1-parte/). The main goal is one component (CPU, memory, ULA) one class. When can be avoided there is no distributed logic between classes.

**Have you said Java 8?**  
Yes, it's coded in Java 8. Now almost obsolete. Also is used JavaFX, now not integrated with the last Java 8 versions.

**How accurate is the Z80 emulation?**  
You can find a list of Z80 tests and their results [here](Z80_tests.md).

**Current status**
The status is working in progress. You can find here the current status [here](LOG.md).

**How to start?**  
Now the emulator is functional. To bring it to life:
> Compilar.cmd  
> SpectrumLauncher.cmd  

_Sorry, scripts only for Windows._

**I want to know more about this development**  
See [status](LOG.md).

# Licensing
This project is under the GNU GPL license. Exceptions apply for some files. These files authors' and licenses can be seen in the source and documentation files (*.java & *.md files).