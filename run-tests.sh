#!/usr/bin/env bash
# Uji otomatis logika murni mesin live (v3.5.4). Dijalankan otomatis
# oleh build-apk.sh; bisa juga manual: bash run-tests.sh
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
TOOLCHAIN="${TOOLCHAIN_ROOT:-$HOME/workspace/.build-kawan}"
if [ -x "$TOOLCHAIN/jdk/bin/javac" ]; then
  JAVAC="$TOOLCHAIN/jdk/bin/javac"; JAVA="$TOOLCHAIN/jdk/bin/java"
else
  JAVAC=javac; JAVA=java
fi
OUT="$(mktemp -d)"
trap 'rm -rf "$OUT"' EXIT
SRC="$ROOT/app/src/main/java/id/wahyu/sailfishwallpaper"
"$JAVAC" -encoding UTF-8 -d "$OUT" \
  "$SRC/AppFlavor.java" "$SRC/LiveLogic.java" "$SRC/LiveState.java" "$SRC/AstroOffline.java" "$SRC/LiveSchema.java" "$ROOT/tests/LiveLogicTest.java"
"$JAVA" -cp "$OUT" LiveLogicTest
