# Cadangan source v3.6.5

Branch `backup-v3.6.5` di kawan-e9/sailfishlivewallpaper berisi
source teks terbaru: Java, resource XML, manifest, tests,
build-apk.sh, run-tests.sh, README, DATA_SOURCES.md,
.env.example, LICENSES aset, dan ASSETS-MANIFEST.txt.

Tidak ikut: keystore, password, API key, APK, folder build/dist,
dan aset biner (webp/png/jpg) karena snapshot GitHub Muse hanya
menerima teks UTF-8. Aset biner tercatat di ASSETS-MANIFEST.txt
(path, ukuran, SHA256) dan tetap ada di APK/ZIP v3.6.5 serta
komputer Muse. Untuk build ulang persis, aset itu harus
dipulihkan dulu; tanpa keystore yang sama APK hasil build tidak
bisa menimpa instalasi Wahyu.
