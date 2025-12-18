
@echo off
if "%PATH_TO_FX%" == "" goto error_msg
set MODULE_PATH=--module-path %PATH_TO_FX%

@echo on
copy src\javafx\SpectrumLauncherMenu.fxml target\
javac %MODULE_PATH% --add-modules javafx.controls,javafx.fxml -cp target -d target -encoding UTF-8 src\emulator\*.java
@echo off
goto end

:error_msg
echo ERROR: PATH_TO_FX not configured, configure with set PATH_TO_FX="C:\path\to\javafx\lib"

:end