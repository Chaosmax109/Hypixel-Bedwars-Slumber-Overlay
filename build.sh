#!/usr/bin/env bash
# Baut das Laby-Addon mit dem Java 21 und der API, die Laby selbst mitbringt.
set -euo pipefail
cd "$(dirname "$0")"
JDK="$APPDATA/LabyMod/runtime/java-runtime-delta/bin"
API="$(cygpath -m "$APPDATA/LabyMod/libraries/net/labymod/LabyMod/4-snapshot/LabyMod-4-snapshot.jar")"
LIB="$APPDATA/LabyMod/libraries"
API="$API;$(cygpath -m "$(ls "$LIB"/net/labymod/laby3d-api/*/*.jar | sort -V | tail -1)");$(cygpath -m "$(ls "$LIB"/org/joml/joml/*/*.jar | sort -V | tail -1)")"
rm -rf build && mkdir -p build/classes build/test
"$JDK/javac" -encoding UTF-8 --release 21 -proc:none -cp "$API" -d build/classes src/main/java/de/slumberoverlay/*.java
cp -r src/main/resources/* build/classes/
"$JDK/jar" cf build/SlumberOverlay-3.4.0.jar -C build/classes .
"$JDK/javac" -encoding UTF-8 -cp build/classes -d build/test src/test/java/de/slumberoverlay/*.java
"$JDK/java" -cp "build/classes;build/test" de.slumberoverlay.TrackerTest "$@"
"$JDK/java" -cp "build/classes;build/test" de.slumberoverlay.GameTrackerTest
"$JDK/java" -cp "build/classes;build/test" de.slumberoverlay.HistoryTest
"$JDK/java" -cp "build/classes;build/test" de.slumberoverlay.HotelRulesTest
