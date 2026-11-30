#!/usr/bin/env bash
# Tick -- Gradle-free Android build. Run from the project root (relative paths only:
# the project path contains non-ASCII characters that native aapt2 mishandles,
# and the sandbox only allows writes inside the workspace).
set -euo pipefail

JH="toolchain/jdk/jdk-17.0.21.1+2/bin"
BT="./toolchain/bt/android-15"
AJAR="toolchain/plat/android-35/android.jar"
B="build"
KS="tick-release.jks"
VER_CODE=2
VER_NAME="2.0"
OUT="../Tick-2.0.apk"

rm -rf "$B"
mkdir -p "$B/classes/com/tick/app" "$B/dex" "$B/gen"

echo "== javac"
"$JH/javac.exe" -encoding UTF-8 -source 8 -target 8 -nowarn -classpath "$AJAR" \
  -d "$B/classes" app/src/com/tick/app/*.java

echo "== aapt2 compile"
"$BT/aapt2.exe" compile --dir app/res -o "$B/res.zip"

echo "== aapt2 link"
"$BT/aapt2.exe" link -o "$B/base.apk" -I "$AJAR" --manifest app/AndroidManifest.xml \
  --min-sdk-version 24 --target-sdk-version 34 --version-code "$VER_CODE" --version-name "$VER_NAME" \
  -A app/assets --java "$B/gen" "$B/res.zip"

echo "== d8"
"$JH/java.exe" -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 --release --min-api 24 \
  --lib "$AJAR" --output "$B/dex" "$B"/classes/com/tick/app/*.class

echo "== package"
cp "$B/base.apk" "$B/unsigned.apk"
"$JH/jar.exe" --update --file "$B/unsigned.apk" -C "$B/dex" classes.dex

echo "== zipalign"
"$BT/zipalign.exe" -f -p 4 "$B/unsigned.apk" "$B/aligned.apk"

echo "== sign"
if [ ! -f "$KS" ]; then
  "$JH/keytool.exe" -genkeypair -keystore "$KS" -alias tick -keyalg RSA -keysize 2048 \
    -validity 10950 -storepass tick123456 -keypass tick123456 \
    -dname "CN=Tick, O=Tick, C=CN" -noprompt >/dev/null 2>&1
fi
"$JH/java.exe" -jar "$BT/lib/apksigner.jar" sign --ks "$KS" --ks-pass pass:tick123456 \
  --key-pass pass:tick123456 --min-sdk-version 24 --v1-signing-enabled true \
  --v2-signing-enabled true --out "$OUT" "$B/aligned.apk"

echo "== verify"
"$JH/java.exe" -jar "$BT/lib/apksigner.jar" verify --print-certs "$OUT" | head -6
"$BT/aapt2.exe" dump badging "$OUT" | head -4
"$JH/jar.exe" tf "$OUT" | grep -E "classes.dex|resources.arsc|AndroidManifest" || true
ls -l "$OUT"
