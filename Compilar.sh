#!/usr/bin/bash

[[ -n $PATH_TO_FX ]] || { echo "ERROR: PATH_TO_FX not configured, configure with set PATH_TO_FX=/path/to/javafx/lib"; exit 1; }

MODULE_PATH="--module-path $PATH_TO_FX"

cp src/javafx/*.fxml target
javac $MODULE_PATH --add-modules javafx.controls,javafx.fxml -cp target -d target -encoding UTF-8 src/emulator/*.java



