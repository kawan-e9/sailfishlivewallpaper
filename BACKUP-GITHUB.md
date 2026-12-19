# Cadangan source Living Geographic Ambience v4.0.49

Branch `backup-v4.0.11` (nama branch lama dipertahankan) di
kawan-e9/sailfishlivewallpaper berisi source teks terbaru Living
Geographic Ambience **v4.0.49 (versionCode 180)**: Java, resource XML,
manifest, tests, build-apk.sh, run-tests.sh, README, HANDOVER.md,
DATA-SOURCES.md/DATA_SOURCES.md, LICENSES aset, dan
ASSETS-MANIFEST.txt. Snapshot handover ini diunggah 2026-12-19 KST
atas perintah Wahyu. `main` tetap source lama + landing GitHub Pages,
bukan versi terbaru; jangan build dari `main`.

Dua lanskap saja: Korea dan Mercusuar Indonesia. Semua scene dan
tanggalan Jepang sudah dihapus di v4.0.48. Fitur API key opsional
sudah dihapus total di v4.0.49; semua sumber data gratis tanpa key.

Tidak ikut: keystore, password, APK/ZIP, preview, folder build/dist,
dan **361 aset biner (759.507.653 byte)** karena snapshot GitHub
hanya menerima teks UTF-8. Aset tercatat di ASSETS-MANIFEST.txt
(path, ukuran, SHA256) dan ada di APK/ZIP v4.0.49 yang dipegang
Wahyu (ZIP 786.551.092 byte, SHA256
`226b687b76e569491baf6da73fa9a6ea4e15532ffc203d10a3918e9e770dcb70`).
Untuk build ulang persis, pulihkan `assets/` dari APK itu dan
cocokkan manifest 361/361; tanpa keystore persisten yang sama APK
hasil build tidak bisa menimpa instalasi berdampingan Wahyu.
Baca HANDOVER.md dulu sebelum melanjutkan.
