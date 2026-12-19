# Cadangan source Living Geographic Ambience v4.0.56

Branch `backup-v4.0.11` (nama branch lama dipertahankan) di
kawan-e9/sailfishlivewallpaper berisi source teks terbaru Living
Geographic Ambience **v4.0.56 (versionCode 188)**, split dua APK
Korea dan Mercusuar. Snapshot disinkronkan 2026-12-19 KST atas
perintah Wahyu agar bisa dibuka di Muse akun lain. `main` tetap
source lama + landing GitHub Pages, bukan versi terbaru; jangan
build dari `main`. Baca HANDOVER.md dulu sebelum melanjutkan.

Korea: package `id.wahyu.sailfishwallpaper.test`, label Living
Geographic Ambience, scene terkunci Korea. Mercusuar: package
`id.wahyu.sailfishwallpaper.mercusuar.test`, label Living
Geographic Ambience Mercusuar, scene terkunci Mercusuar, aset
Korea distrip. Dua lanskap saja; Jepang dihapus total v4.0.48.
Fitur API key dihapus total; sumber data gratis tanpa key.
Magpie satu model sprite detail; magpie lama dibuang. Kotak
malam 18:00-pagi ditutup di kode; flicker/dim/freeze dan kotak
BELUM terbukti hilang di HP Wahyu. Tes 874 pemeriksaan, 0 gagal.

Tidak ikut GitHub: keystore, password, APK/ZIP, preview, folder
build/dist, dan **361 aset biner (192.525.048 byte)** karena
snapshot GitHub hanya menerima teks UTF-8. Aset tercatat di
ASSETS-MANIFEST.txt (path, ukuran, SHA256) dan ada di ZIP split
v4.0.56 di Google Drive Wahyu:
`Living-Geographic-Ambience-Split-Korea-Mercusuar-v4.0.56.zip`,
217.726.894 byte, SHA256
`c96b498587a7ac2b95d0d5b63296c035c6c4ace71082da32a37ca08f77141830`.
Untuk build ulang persis, pulihkan `assets/` dari kedua APK di ZIP
itu (aset bersama terduplikasi; gabungkan Korea+Mercusuar) dan
cocokkan manifest 361/361. Tanpa keystore persisten yang sama,
APK hasil build tidak bisa menimpa instalasi berdampingan Wahyu.
Jangan buat APK/commit/push berikutnya sebelum Wahyu eksplisit
menyuruh.
