# Cadangan source v4.0.11

Branch `backup-v4.0.11` di kawan-e9/sailfishlivewallpaper berisi
source teks terbaru Sailfish Live Wallpaper v4.0.11 (versionCode 142):
15 Java, resource XML, manifest, tests, build-apk.sh, run-tests.sh,
README, HANDOVER.md, DATA_SOURCES.md, LICENSES aset, dan
ASSETS-MANIFEST.txt. README yang sama juga ada di `main` (source di
`main` tetap v2.5 + landing, bukan versi terbaru).

Tidak ikut: keystore, password, API key, APK/ZIP, folder build/dist,
dan 44 aset biner (webp/png) karena snapshot GitHub Muse hanya
menerima teks UTF-8. Aset biner tercatat di ASSETS-MANIFEST.txt
(path, ukuran, SHA256) dan tetap ada di APK/ZIP v4.0.11 yang dipegang
Wahyu. Untuk build ulang persis, aset itu harus dipulihkan dulu dari
APK; tanpa keystore yang sama APK hasil build tidak bisa menimpa
instalasi Wahyu. Baca HANDOVER.md dulu sebelum melanjutkan.
