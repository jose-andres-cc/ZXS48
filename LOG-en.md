# Emulator Status Log

## 26/10/2026 - Support for ZX Interface 1 and Microdrives
- This is the last version of the emulator.  
- New emulator features
  - Added support for the ZX Interface 1 and Microdrives. 
  - Added support for Microdrive cartridges in MDR and RMD ([ZesarUX](https://github.com/chernandezba/zesarux)) formats. 
  - Added support for creating and formatting Microdrive cartridges of various capacities in MDR and RMD (ZesarUX) formats. 
- Improvements
  - Improvements to screen border generation in the ULA. 
  - Added bash scripts for Linux environments.  
  - ZXPrinter: fixes to enable saving print output to a directory on Linux.  
- Documentation
  - Documentation will be written in Spanish and automatically translated into English where applicable. 
  - Added documentation for running the emulator in Linux environments.

## 22/12/2025 - Printer Output and Screen Capture
- Changes to Java classes
    - Code compatibility verified from Java 8 up to the current version, Java 25.
    - JavaFX is now handled as a separate module library.
- New features
    - Added the ZX Printer, with automatic or manual printing to a PNG file (printed content is stored in a buffer and can be reviewed before saving).
    - New option to save the screen to a PNG file (video area only).
- Improvements
    - Added support for 8 KB ROM cartridges via the Sinclair ZX Interface 2. - Documentation
    - Added results from running Mark Woodmass's "Z80 Test Suite."

## 21/11/2025 - Peripherals for the Spectrum 48k
- Changes to Java classes
    - Added a `SpectrumHandler` class to manage both the Spectrum and its peripherals.
    - Added a `Joystick` interface to handle the various joystick interfaces added to the emulator.
    - Created a new `ZX48Bus` class and a `ZX48TOMCS` interface to support the Spectrum 48k's `_ROMCS` functionality. 
- New emulator features
    - Added emulation for the Kempston joystick interface. 
    - Joystick buttons are emulated using the cursor keys or the numeric keypad. 
    - Added emulation for the Cursor interface (Protek or AGF).
    - Added emulation for the Sinclair ZX Interface 2, with support for a joystick and 16 KB ROM cartridges. 
- Documentation
    - Added results from running Frank Cringle's test, available at [Z80TestZex.md](src/aux_code/Z80TestZex.md).

## 01/10/2025 - Spectrum 48k Emulation
- First functional version of the emulator
    - ULA with video and sound (with limitations in the video implementation and significant room for improvement). 
    - Approximate CPU speed (with a considerable margin of error). 
    - Keyboard support. 
    - Loading of tapes in TAP format, with partial support for TZX. 
    - Saving of tapes in TAP format using the standard `SAVE` command. 
    - Options for RESET, RESTART, and CPU acceleration (runs as fast as possible, without sound).

## 29/09/2025 - Z80 Emulation and Initial Testing

- Z80 CPU emulation is now complete. 
- A test program is available that runs the Frank Cringle test. More information can be found in [Z80TestZex.md](src/aux_code/Z80TestZex.md).
- To run the test from the Windows command prompt, compile and execute the following:

>Compilar.cmd
>CompilarAux.cmd
>AuxLauncher.cmd Z80TestZex