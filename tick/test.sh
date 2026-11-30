#!/usr/bin/env bash
# Desktop-JVM checks for Parse and Store (no Android device needed).
# Run from the project root: bash test.sh
set -euo pipefail

JH="toolchain/jdk/jdk-17.0.21.1+2/bin"
AJAR="toolchain/plat/android-35/android.jar"
JSON="toolchain/lib/json-20240303.jar"
B="build/test-classes"

rm -rf "$B" "build/test-tmp"
mkdir -p "$B/com/tick/app" "build/test-tmp"

echo "== javac (tests)"
"$JH/javac.exe" -encoding UTF-8 -nowarn -classpath "$AJAR;$JSON" -d "$B" \
  app/src/com/tick/app/Model.java \
  app/src/com/tick/app/Py.java \
  app/src/com/tick/app/Parse.java \
  test/com/tick/app/TickTest.java

echo "== run"
"$JH/java.exe" -Dfile.encoding=UTF-8 -Dsun.stdout.encoding=UTF-8 \
  -cp "$B;$JSON;$AJAR" com.tick.app.TickTest build/test-tmp
