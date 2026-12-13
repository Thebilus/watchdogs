#!/usr/bin/env bash
# Build wd.apk without Gradle.
#
# Needs a JDK 17 and Android SDK build-tools 34 + platform 34:
#   export JAVA_HOME=/path/to/jdk
#   export ANDROID_SDK=/path/to/sdk
#
# Output: wd.apk in the repo root. Signed with android/wd-demo.keystore, a demo
# key with a known password. Replace it before any public release.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SDK="${ANDROID_SDK:?set ANDROID_SDK}"
JAVA="${JAVA_HOME:?set JAVA_HOME}"
BT="$SDK/build-tools/34.0.0"
AJ="$SDK/platforms/android-34/android.jar"
OUT="$ROOT/build/apk"
KEYSTORE="$ROOT/android/wd-demo.keystore"

export PATH="$JAVA/bin:$BT:$PATH"

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

node "$ROOT/scripts/build-apk-assets.mjs"

echo "== compile resources"
aapt2 compile --dir "$ROOT/android/res" -o "$OUT/res.zip"

echo "== link resources"
aapt2 link \
  -o "$OUT/base-unsigned.apk" \
  -I "$AJ" \
  --manifest "$ROOT/android/AndroidManifest.xml" \
  -R "$OUT/res.zip" \
  --auto-add-overlay \
  -A "$ROOT/android/assets" \
  --java "$OUT/gen" \
  --min-sdk-version 24 \
  --target-sdk-version 34 \
  --version-code 1 \
  --version-name 1.0

echo "== compile java"
javac -classpath "$AJ" -source 8 -target 8 -d "$OUT/classes" \
  "$OUT/gen/com/wd/terminal/R.java" \
  "$ROOT/android/src/com/wd/terminal/MainActivity.java"

echo "== dex"
d8 --lib "$AJ" --min-api 24 --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')

echo "== package"
cp "$OUT/base-unsigned.apk" "$OUT/unaligned.apk"
(cd "$OUT" && zip -qj unaligned.apk dex/classes.dex)

echo "== align"
zipalign -f 4 "$OUT/unaligned.apk" "$OUT/aligned.apk"

if [ ! -f "$KEYSTORE" ]; then
  echo "== demo keystore"
  keytool -genkeypair \
    -keystore "$KEYSTORE" \
    -alias wd \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass wd-demo-pass -keypass wd-demo-pass \
    -dname "CN=WD Demo, OU=WD, O=WD, L=Chicago, ST=Illinois, C=US"
fi

echo "== sign"
apksigner sign \
  --ks "$KEYSTORE" \
  --ks-key-alias wd \
  --ks-pass pass:wd-demo-pass \
  --key-pass pass:wd-demo-pass \
  --out "$ROOT/wd.apk" \
  "$OUT/aligned.apk"

apksigner verify --print-certs "$ROOT/wd.apk" | head -3
aapt2 dump badging "$ROOT/wd.apk" | head -3
ls -lh "$ROOT/wd.apk"
