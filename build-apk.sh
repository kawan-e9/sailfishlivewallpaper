#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
TOOLCHAIN="${TOOLCHAIN_ROOT:-$HOME/workspace/.build-kawan}"
export JAVA_HOME="$TOOLCHAIN/jdk"; export PATH="$JAVA_HOME/bin:$PATH"
BT="$TOOLCHAIN/bt/android-15"; ANDROID_JAR="$TOOLCHAIN/plat/android-35/android.jar"
APP="$ROOT/app/src/main"; BUILD="$ROOT/build"; OUT="$ROOT/dist"
mkdir -p "$BUILD" "$OUT"
FINAL="$OUT/Living-Geographic-Ambience-v4.0.56.apk"
rm -f "$FINAL" "$FINAL.idsig"
# verifikasi aset vs manifest sebelum build panjang
python3 - "$ROOT" <<'PYEOF'
import hashlib,pathlib,sys
root=pathlib.Path(sys.argv[1]); bad=[]
for line in (root/'ASSETS-MANIFEST.txt').read_text().splitlines():
    if line.startswith('#') or not line.strip(): continue
    path,size,sha=line.split('\t')
    size=int(size)
    f=root/path
    if not f.exists() or f.stat().st_size!=size or hashlib.sha256(f.read_bytes()).hexdigest()!=sha:
        bad.append(path)
if bad:
    print('GAGAL aset tidak cocok:',bad,file=sys.stderr); sys.exit(1)
print('Aset manifest OK')
PYEOF
# v4.0.22 gagal cepat sebelum build panjang bila kunci hilang
if [ ! -f "${KEYSTORE:-$ROOT/build/debug.keystore}" ] || [ ! -f "${KEYSTORE_PASSWORD_FILE:-$ROOT/.keystore-password}" ]; then
  echo "GAGAL: keystore rilis / file password tidak ditemukan; APK tidak dibuat." >&2
  exit 1
fi
# v3.9.0 uji otomatis logika murni; gagal = build berhenti
# v4.0.30 widget: RemoteViews melarang kelas <View> polos
# (launcher: "Tidak dapat menambahkan widget") - gagal cepat
if grep -q '<View[ >]' "$APP"/res/layout/widget_*.xml; then
  echo "GAGAL: layout widget memakai <View> polos (dilarang RemoteViews)." >&2
  exit 1
fi
bash "$ROOT/run-tests.sh"
rm -rf "$BUILD/compiled" "$BUILD/gen" "$BUILD/classes" "$BUILD/dex"
mkdir -p "$BUILD/compiled" "$BUILD/gen" "$BUILD/classes" "$BUILD/dex"
"$BT/aapt2" compile --dir "$APP/res" -o "$BUILD/compiled/res.zip"
"$BT/aapt2" link -o "$BUILD/unsigned.apk" -I "$ANDROID_JAR" --manifest "$APP/AndroidManifest.xml" -R "$BUILD/compiled/res.zip" --java "$BUILD/gen" --min-sdk-version 26 --target-sdk-version 34 --version-code 188 --version-name "4.0.56" -A "$APP/assets" --auto-add-overlay --rename-manifest-package id.wahyu.sailfishwallpaper.test --custom-package id.wahyu.sailfishwallpaper
find "$BUILD/gen" "$APP/java" -name '*.java' > "$BUILD/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 -classpath "$ANDROID_JAR" -d "$BUILD/classes" @"$BUILD/sources.txt"
# daftar kelas sebagai array: path ber-spasi tidak pecah
mapfile -d '' CLASSES < <(find "$BUILD/classes" -name '*.class' -print0)
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output "$BUILD/dex" "${CLASSES[@]}"
python3 - "$BUILD/unsigned.apk" "$BUILD/dex/classes.dex" <<'PY'
import sys,zipfile
with zipfile.ZipFile(sys.argv[1],"a",compression=zipfile.ZIP_STORED) as z: z.write(sys.argv[2],"classes.dex")
PY
"$BT/zipalign" -f -p 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"
# Kunci tanda tangan yang sama dengan instalasi sebelumnya (tetap, bisa ditimpa)
# v4.0.22 audit: TIDAK ada fallback kunci debug dan TIDAK ada
# password hardcoded. Keystore/file password hilang = build
# GAGAL JELAS, bukan APK bertanda tangan salah yang tidak bisa
# menimpa instalasi Wahyu. Password dibaca dari file, tidak
# pernah dicetak.
KEYSTORE="${KEYSTORE:-$ROOT/build/debug.keystore}"
PASS_FILE="${KEYSTORE_PASSWORD_FILE:-$ROOT/.keystore-password}"
KEY_ALIAS="${KEY_ALIAS:-androiddebugkey}"
if [ ! -f "$KEYSTORE" ] || [ ! -f "$PASS_FILE" ]; then
  echo "GAGAL: keystore rilis / file password tidak ditemukan." >&2
  echo "Set KEYSTORE dan KEYSTORE_PASSWORD_FILE ke lokasi yang benar." >&2
  echo "APK tidak dibuat (tanpa fallback tanda tangan debug)." >&2
  exit 1
fi
KS_PASS="$(tr -d '\r\n' < "$PASS_FILE")"
if [ -z "$KS_PASS" ]; then
  echo "GAGAL: file password keystore kosong." >&2
  exit 1
fi
export KS_PASS
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" --ks-pass env:KS_PASS --key-pass env:KS_PASS --out "$FINAL" "$BUILD/aligned.apk"
unset KS_PASS
"$BT/apksigner" verify --verbose "$FINAL"
"$BT/aapt2" dump badging "$FINAL" > "$BUILD/badging.txt"
grep -q "versionCode='188'" "$BUILD/badging.txt"
grep -q "versionName='4.0.56'" "$BUILD/badging.txt"
grep -q "application-label:'Living Geographic Ambience'" "$BUILD/badging.txt"
# v4.0.54 penjaga package berdampingan: skrip repo dulu
# menghasilkan package ASLI (risiko menimpa v4.0.11);
# sekarang rename .test eksplisit + gagal keras bila meleset
grep -q "package: name='id.wahyu.sailfishwallpaper.test'" "$BUILD/badging.txt" || {
  echo "GAGAL: package bukan .test berdampingan." >&2; exit 1; }
grep -q "launchable-activity: name='id.wahyu.sailfishwallpaper.MainActivity'  label='Living Geographic Ambience'" "$BUILD/badging.txt" || {
  echo "GAGAL: label launcher kosong/bukan Living Geographic Ambience." >&2; exit 1; }
# v4.0.33 penjaga crash v4.0.32: launchable activity harus kelas
# asli di dex, bukan ikut paket berdampingan .test
grep -q "launchable-activity: name='id.wahyu.sailfishwallpaper.MainActivity'" "$BUILD/badging.txt" || {
  echo "GAGAL: launchable activity bukan id.wahyu.sailfishwallpaper.MainActivity (crash ClassNotFound)." >&2; exit 1; }
if grep -q 'android:name="\.' "$APP/AndroidManifest.xml"; then
  echo "GAGAL: nama komponen manifest relatif (rawan crash paket .test)." >&2; exit 1
fi
head -5 "$BUILD/badging.txt"
ls -lh "$FINAL"
