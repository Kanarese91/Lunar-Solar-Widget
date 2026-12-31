#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
SDK="${ANDROID_HOME:-/opt/android-sdk}"
BUILD_TOOLS="$SDK/build-tools/35.0.0"
ANDROID_JAR="$SDK/platforms/android-35/android.jar"

SRC_DIR="$PROJECT_DIR/app/src/main"
BUILD_DIR="$PROJECT_DIR/build"
GEN_DIR="$BUILD_DIR/gen"
CLASSES_DIR="$BUILD_DIR/classes"
DEX_DIR="$BUILD_DIR/dex"
RES_ZIP="$BUILD_DIR/res.zip"
UNALIGNED_APK="$BUILD_DIR/unaligned.apk"
ALIGNED_APK="$BUILD_DIR/aligned.apk"
KEYSTORE="$BUILD_DIR/debug.keystore"
FINAL_APK="$PROJECT_DIR/LunarSolarWidget.apk"

rm -rf "$GEN_DIR" "$CLASSES_DIR" "$DEX_DIR" "$RES_ZIP" "$UNALIGNED_APK" "$ALIGNED_APK" "$FINAL_APK"
mkdir -p "$GEN_DIR" "$CLASSES_DIR" "$DEX_DIR"

echo "==> 1. Compiling Android resources with aapt2..."
"$BUILD_TOOLS/aapt2" compile --dir "$SRC_DIR/res" -o "$RES_ZIP"

echo "==> 2. Linking resources & generating R.java..."
"$BUILD_TOOLS/aapt2" link \
  -o "$UNALIGNED_APK" \
  -I "$ANDROID_JAR" \
  --manifest "$SRC_DIR/AndroidManifest.xml" \
  --java "$GEN_DIR" \
  --min-sdk-version 26 \
  --target-sdk-version 35 \
  "$RES_ZIP"

echo "==> 3. Compiling Java sources..."
mapfile -t JAVA_FILES < <(find "$SRC_DIR/java" "$GEN_DIR" -name '*.java')
javac -source 11 -target 11 \
  -Xlint:all -Xlint:-deprecation -Xlint:-options \
  -classpath "$ANDROID_JAR" \
  -d "$CLASSES_DIR" \
  "${JAVA_FILES[@]}"

echo "==> 4. Converting bytecode to DEX with d8..."
mapfile -t CLASS_FILES < <(find "$CLASSES_DIR" -name '*.class')
"$BUILD_TOOLS/d8" \
  --min-api 26 \
  --lib "$ANDROID_JAR" \
  --output "$DEX_DIR" \
  "${CLASS_FILES[@]}"

echo "==> 5. Packaging classes.dex into APK..."
(
  cd "$DEX_DIR"
  zip -u "$UNALIGNED_APK" classes.dex
)

echo "==> 6. Zipaligning APK..."
"$BUILD_TOOLS/zipalign" -f -p 4 "$UNALIGNED_APK" "$ALIGNED_APK"

echo "==> 7. Generating keystore & signing APK..."
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair \
    -keystore "$KEYSTORE" \
    -storepass android \
    -alias androiddebugkey \
    -keypass android \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -dname "CN=Lunar Solar Widget,OU=Dev,O=LunarSolar,L=Bengaluru,ST=KA,C=IN"
fi

"$BUILD_TOOLS/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-pass pass:android \
  --key-pass pass:android \
  --ks-key-alias androiddebugkey \
  --out "$FINAL_APK" \
  "$ALIGNED_APK"

echo "==> 8. Verifying signed APK..."
"$BUILD_TOOLS/apksigner" verify --print-certs "$FINAL_APK"
ls -lh "$FINAL_APK"
echo "BUILD SUCCESS: $FINAL_APK"
