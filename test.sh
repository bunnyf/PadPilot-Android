#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
export JAVA_HOME="${JAVA_HOME:-$PWD/../.pad-sdk/jdk/Contents/Home}"
mkdir -p build/test
"$JAVA_HOME/bin/javac" --release 8 -d build/test src/com/appleneo/padpilot/{AutoLink,Reports,Track,Keys,KeyboardLayout,Preview,PhoneActions,CustomKey,Macro,MacroRunner,Lang,LanguageChoice,CustomWords}.java tests/{ActionCheck,MacroCheck,LayoutCheck,LinkCheck,Check}.java
"$JAVA_HOME/bin/java" -cp build/test com.appleneo.padpilot.Check
