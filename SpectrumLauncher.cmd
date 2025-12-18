@echo off
if "%PATH_TO_FX%" == "" goto error_msg
set MODULE_PATH=--module-path %PATH_TO_FX%

@REM java --module-path %PATH_TO_FX% --add-modules javafx.controls,javafx.fxml -cp target --enable-native-access=javafx.graphics SpectrumLauncher
java --module-path %PATH_TO_FX% --add-modules javafx.controls,javafx.fxml -cp target SpectrumLauncher
goto end

:error_msg
echo ERROR: PATH_TO_FX not configured, configure with set PATH_TO_FX="C:\path\to\javafx\lib"

:end