#!/bin/bash

if [ $# -eq 0 ] ; then
    echo ERROR: Main class to execute needed as argument.
    echo Valid classes: Z80TestZex
    exit 1
fi
java -cp target:target/aux_classes $1

