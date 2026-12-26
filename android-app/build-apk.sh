#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"

SDK="${ANDROID_HOME:-/opt/android-sdk}"
BT="$SDK/build-tools/35.0.0"
PLATFORM="$SDK/platforms/android-35/android.jar"
OUT="build"

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/obj" "$OUT/res-compiled" "$OUT/apk"

echo "1/6 Compiling Android resources..."
"$BT/aapt2" compile --dir src/main/res -o "$OUT/res-compiled/res.zip"

echo "2/6 Linking resources & generating R.java..."
"$BT/aapt2" link \
  -o "$OUT/apk/unsigned.apk" \
  -I "$PLATFORM" \
  --manifest src/main/AndroidManifest.xml \
  --java "$OUT/gen" \
  "$OUT/res-compiled/res.zip"

echo "3/6 Compiling Java sources..."
javac -source 8 -target 8 -bootclasspath "$PLATFORM" \
  -classpath "$PLATFORM" \
  -d "$OUT/obj" \
  $(find src/main/java "$OUT/gen" -name "*.java")

echo "4/6 Converting bytecode to DEX (d8)..."
"$BT/d8" --lib "$PLATFORM" --output "$OUT/apk" $(find "$OUT/obj" -name "*.class")

echo "5/6 Packaging classes.dex & aligning APK..."
zip -q -j "$OUT/apk/unsigned.apk" "$OUT/apk/classes.dex"
"$BT/zipalign" -f 4 "$OUT/apk/unsigned.apk" "$OUT/apk/aligned.apk"

echo "6/6 Signing Raksha.apk..."
KEYSTORE="$OUT/raksha-debug.jks"
keytool -genkeypair -v -keystore "$KEYSTORE" -storepass android -keypass android \
  -alias raksha -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Raksha, O=Annu Gill, C=IN" >/dev/null 2>&1

"$BT/apksigner" sign \
  --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android \
  --out "$OUT/Raksha.apk" "$OUT/apk/aligned.apk"

"$BT/apksigner" verify "$OUT/Raksha.apk"
ls -lh "$OUT/Raksha.apk"
echo "SUCCESS: $PWD/$OUT/Raksha.apk"
