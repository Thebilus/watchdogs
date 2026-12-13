#!/usr/bin/env bash
# Build wd.apk without Gradle.
#
# Needs a JDK 17 and Android SDK build-tools 34 + platform 34:
#   export JAVA_HOME=/path/to/jdk
#   export ANDROID_SDK=/path/to/sdk
#
# Output: wd.apk in the repo root.
#
# Signing: the build makes a private key on this machine on first use, in
# ~/.wd-android/ by default, and keeps it out of the repo. The password is
# random and saved next to the key. Change the folder with WD_KEYSTORE, or the
# password with WD_KEYSTORE_PASS.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SDK="${ANDROID_SDK:?set ANDROID_SDK}"
JAVA="${JAVA_HOME:?set JAVA_HOME}"
BT="$SDK/build-tools/34.0.0"
AJ="$SDK/platforms/android-34/android.jar"
OUT="$ROOT/build/apk"

KEYSTORE="${WD_KEYSTORE:-$HOME/.wd-android/wd-release.keystore}"
KEYSTORE_DIR="$(dirname "$KEYSTORE")"
PASSFILE="$KEYSTORE_DIR/wd-release.pass"
ALIAS="wd"

export PATH="$JAVA/bin:$BT:$PATH"

# Make the local signing key if it is not there yet.
if [ ! -f "$KEYSTORE" ]; then
  echo "== make local signing key: $KEYSTORE"
  mkdir -p "$KEYSTORE_DIR"
  chmod 700 "$KEYSTORE_DIR"
  PASS="${WD_KEYSTORE_PASS:-$(openssl rand -hex 24)}"
  printf '%s\n' "$PASS" > "$PASSFILE"
  chmod 600 "$PASSFILE" "$KEYSTORE" 2>/dev/null || true
  keytool -genkeypair \
    -keystore "$KEYSTORE" \
    -alias "$ALIAS" \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$PASS" -keypass "$PASS" \
    -dname "CN=WD, OU=WD, O=WD, L=Chicago, ST=Illinois, C=US"
  echo "   password saved in $PASSFILE"
  echo "   back up both files: a new key cannot update this app."
elif [ ! -f "$PASSFILE" ]; then
  if [ -z "${WD_KEYSTORE_PASS:-}" ]; then
    echo "error: $KEYSTORE exists but $PASSFILE is missing." >&2
    echo "       set WD_KEYSTORE_PASS to its store password and run again." >&2
    exit 1
  fi
  PASS="$WD_KEYSTORE_PASS"
else
  PASS="$(head -n 1 "$PASSFILE")"
fi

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

echo "== sign with $KEYSTORE"
apksigner sign \
  --ks "$KEYSTORE" \
  --ks-key-alias "$ALIAS" \
  --ks-pass "file:$PASSFILE" \
  --out "$ROOT/wd.apk" \
  "$OUT/aligned.apk"

apksigner verify --print-certs "$ROOT/wd.apk" | head -3
aapt2 dump badging "$ROOT/wd.apk" | head -3
ls -lh "$ROOT/wd.apk"
