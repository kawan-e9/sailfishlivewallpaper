#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
TOOLCHAIN="${TOOLCHAIN_ROOT:-$HOME/workspace/.build-kawan}"
export JAVA_HOME="$TOOLCHAIN/jdk"; export PATH="$JAVA_HOME/bin:$PATH"
BT="$TOOLCHAIN/bt/android-15"; ANDROID_JAR="$TOOLCHAIN/plat/android-35/android.jar"
APP="$ROOT/app/src/main"; BUILD="$ROOT/build"; OUT="$ROOT/dist"
mkdir -p "$BUILD" "$OUT"
rm -rf "$BUILD/compiled" "$BUILD/gen" "$BUILD/classes" "$BUILD/dex"
mkdir -p "$BUILD/compiled" "$BUILD/gen" "$BUILD/classes" "$BUILD/dex"
"$BT/aapt2" compile --dir "$APP/res" -o "$BUILD/compiled/res.zip"
"$BT/aapt2" link -o "$BUILD/unsigned.apk" -I "$ANDROID_JAR" --manifest "$APP/AndroidManifest.xml" -R "$BUILD/compiled/res.zip" --java "$BUILD/gen" --min-sdk-version 26 --target-sdk-version 34 --version-code 16 --version-name "2.5" -A "$APP/assets" --auto-add-overlay
find "$BUILD/gen" "$APP/java" -name '*.java' > "$BUILD/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 -classpath "$ANDROID_JAR" -d "$BUILD/classes" @"$BUILD/sources.txt"
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output "$BUILD/dex" $(find "$BUILD/classes" -name '*.class')
python3 - "$BUILD/unsigned.apk" "$BUILD/dex/classes.dex" <<'PY'
import sys,zipfile
with zipfile.ZipFile(sys.argv[1],"a",compression=zipfile.ZIP_STORED) as z: z.write(sys.argv[2],"classes.dex")
PY
"$BT/zipalign" -f -p 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"
# Kunci tanda tangan yang sama dengan Sailfish Launcher (tetap, bisa ditimpa)
KEYSTORE="${KEYSTORE:-$ROOT/sailfish-release.keystore}"
PASS="${KEYSTORE_PASSWORD_FILE:-$ROOT/.keystore-password}"
FINAL="$OUT/Sailfish-Live-Wallpaper-v2.5.apk"
KS_PASS="$(cat "$PASS")" "$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias sailfish --ks-pass env:KS_PASS --key-pass env:KS_PASS --out "$FINAL" "$BUILD/aligned.apk"
"$BT/apksigner" verify --verbose "$FINAL"
"$BT/aapt2" dump badging "$FINAL" | head -5
ls -lh "$FINAL"
