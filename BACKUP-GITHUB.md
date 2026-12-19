# Cadangan source Living Geographic Ambience v4.0.51

Branch `backup-v4.0.11` (nama branch lama dipertahankan) di
kawan-e9/sailfishlivewallpaper berisi source teks terbaru Living
Geographic Ambience **v4.0.51 (versionCode 182)**: Java, resource XML,
manifest, tests, build-apk.sh, run-tests.sh, README, CHANGELOG.md,
index.html, HANDOVER.md,
DATA-SOURCES.md/DATA_SOURCES.md, LICENSES aset, dan
ASSETS-MANIFEST.txt. Snapshot handover ini diunggah 2026-12-19 KST
atas perintah Wahyu. `main` tetap source lama + landing GitHub Pages,
bukan versi terbaru; jangan build dari `main`.

Dua lanskap saja: Korea dan Mercusuar Indonesia. Semua scene dan
tanggalan Jepang sudah dihapus di v4.0.48. Fitur API key opsional
sudah dihapus total di v4.0.51; semua sumber data gratis tanpa key.

Tidak ikut: keystore, password, APK/ZIP, preview, folder build/dist,
dan **361 aset biner (192.412.490 byte)** karena snapshot GitHub
hanya menerima teks UTF-8. Aset tercatat di ASSETS-MANIFEST.txt
(path, ukuran, SHA256) dan ada di APK/ZIP v4.0.51 yang dipegang
Wahyu (ZIP v4.0.51 219.770.810 byte, SHA256
`0ce9521a059a7792b96f4bb381d8d8232aa2534aab40d8debc0982e50579ded5`;
APK 193.196.948 byte).
Untuk build ulang persis, pulihkan `assets/` dari APK itu dan
cocokkan manifest 361/361; tanpa keystore persisten yang sama APK
hasil build tidak bisa menimpa instalasi berdampingan Wahyu.
Baca HANDOVER.md dulu sebelum melanjutkan.
