#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
TOOLCHAIN="${TOOLCHAIN_ROOT:-$HOME/workspace/.build-kawan}"
export JAVA_HOME="$TOOLCHAIN/jdk"; export PATH="$JAVA_HOME/bin:$PATH"
BT="$TOOLCHAIN/bt/android-15"; ANDROID_JAR="$TOOLCHAIN/plat/android-35/android.jar"
APP="$ROOT/app/src/main"; BUILD="$ROOT/build"; OUT="$ROOT/dist"
mkdir -p "$BUILD" "$OUT"
# v3.9.0 uji otomatis logika murni; gagal = build berhenti
bash "$ROOT/run-tests.sh"
rm -rf "$BUILD/compiled" "$BUILD/gen" "$BUILD/classes" "$BUILD/dex"
mkdir -p "$BUILD/compiled" "$BUILD/gen" "$BUILD/classes" "$BUILD/dex"
"$BT/aapt2" compile --dir "$APP/res" -o "$BUILD/compiled/res.zip"
"$BT/aapt2" link -o "$BUILD/unsigned.apk" -I "$ANDROID_JAR" --manifest "$APP/AndroidManifest.xml" -R "$BUILD/compiled/res.zip" --java "$BUILD/gen" --min-sdk-version 26 --target-sdk-version 34 --version-code 142 --version-name "4.0.11" -A "$APP/assets" --auto-add-overlay
find "$BUILD/gen" "$APP/java" -name '*.java' > "$BUILD/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 -classpath "$ANDROID_JAR" -d "$BUILD/classes" @"$BUILD/sources.txt"
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output "$BUILD/dex" $(find "$BUILD/classes" -name '*.class')
python3 - "$BUILD/unsigned.apk" "$BUILD/dex/classes.dex" <<'PY'
import sys,zipfile
with zipfile.ZipFile(sys.argv[1],"a",compression=zipfile.ZIP_STORED) as z: z.write(sys.argv[2],"classes.dex")
PY
"$BT/zipalign" -f -p 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"
# Kunci tanda tangan yang sama dengan Sailfish Launcher (tetap, bisa ditimpa)
KEYSTORE="${KEYSTORE:-$ROOT/build/debug.keystore}"
PASS="${KEYSTORE_PASSWORD_FILE:-$ROOT/.keystore-password}"
FINAL="$OUT/Sailfish-Live-Wallpaper-v4.0.11.apk"
if [ -f "$KEYSTORE" ] && [ -f "$PASS" ]; then
  KS_PASS="android" "$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias androiddebugkey --ks-pass env:KS_PASS --key-pass env:KS_PASS --out "$FINAL" "$BUILD/aligned.apk"
else
  # Build bersih tanpa keystore rilis: kunci debug lokal. APK ini TIDAK
  # bisa menimpa instalasi bertanda tangan kunci rilis.
  echo "PERINGATAN: keystore rilis tidak ditemukan, memakai kunci debug lokal." >&2
  DEBUG_KS="$BUILD/debug.keystore"
  if [ ! -f "$DEBUG_KS" ]; then
    "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$DEBUG_KS" -storepass android \
      -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 \
      -validity 10000 -dname "CN=Android Debug,O=Sailfish,C=ID" >/dev/null 2>&1
  fi
  KS_PASS="android" "$BT/apksigner" sign --ks "$DEBUG_KS" --ks-key-alias androiddebugkey --ks-pass env:KS_PASS --key-pass env:KS_PASS --out "$FINAL" "$BUILD/aligned.apk"
fi
"$BT/apksigner" verify --verbose "$FINAL"
"$BT/aapt2" dump badging "$FINAL" > "$BUILD/badging.txt"
head -5 "$BUILD/badging.txt"
ls -lh "$FINAL"
