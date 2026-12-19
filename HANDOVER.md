# Sinkronisasi v4.0.56 untuk Muse akun lain — 2026-12-19

Atas perintah Wahyu ("Perbarui ini; aku mau buka di Muse akun
lain, sinkronkan") + persetujuan eksplisit memproses repo lokal,
keadaan Living Geographic Ambience v4.0.56 (188) disinkronkan ke
GitHub branch `backup-v4.0.11` dan Google Drive Wahyu.
GitHub berisi snapshot source teks UTF-8 terbaru (Java, XML,
manifest, tests, script teks, README, CHANGELOG, HANDOVER,
BACKUP-GITHUB, index, ASSETS-MANIFEST). Aset biner 361 file /
192.525.048 byte, APK/ZIP, preview, keystore, dan password TIDAK
ikut GitHub. ZIP split v4.0.56 dan HANDOVER sinkron diunggah ke
Google Drive Wahyu (tidak dibagikan ke siapa pun oleh Muse).
ZIP: Living-Geographic-Ambience-Split-Korea-Mercusuar-v4.0.56.zip,
217.726.894 byte, SHA256
c96b498587a7ac2b95d0d5b63296c035c6c4ace71082da32a37ca08f77141830.
Isi ZIP: APK Korea 110.793.753 byte + APK Mercusuar 108.232.264
byte + README-SPLIT + README + CHANGELOG + HANDOVER + 2 preview +
telemetri + SHA256SUMS. Untuk membuka di Muse akun lain: hubungkan
GitHub repo kawan-e9/sailfishlivewallpaper branch backup-v4.0.11,
baca HANDOVER.md + BACKUP-GITHUB.md dulu, unduh ZIP v4.0.56 dari
Drive Wahyu untuk memulihkan assets/ dari APK dan cocokkan
ASSETS-MANIFEST.txt 361/361. Jangan build dari main (source lama).
Jangan buat APK/commit/push berikutnya sebelum Wahyu eksplisit
menyuruh. Flicker/dim/freeze dan kotak malam v4.0.56 BELUM
terbukti hilang di HP; menunggu cek Wahyu.

---

# Living Geographic Ambience v4.0.56 — split Korea/Mercusuar (APK)

Dua APK dibuat 2026-12-19 atas perintah Wahyu ("Hasilnya jadikan
apk") + persetujuan build repo lokal eksplisit. versionCode 188,
versionName 4.0.56, minSdk 26, targetSdk 34, signing key sama.
Korea: package id.wahyu.sailfishwallpaper.test (menimpa instalasi
.test sebelumnya, v4.0.11 asli tidak disentuh), label Living
Geographic Ambience, ikon Namsan tematik, scene terkunci Korea.
Mercusuar: package id.wahyu.sailfishwallpaper.mercusuar.test,
label Living Geographic Ambience Mercusuar, ikon mercusuar,
scene terkunci Mercusuar, aset Korea distrip (Korea juga tanpa
aset Mercusuar). Aset gabungan 361/361, 192.525.048 byte, kualitas
tidak diturunkan; aset bersama terduplikasi di kedua APK.
Isi perbaikan v4.0.55+v4.0.56: magpie SATU model sprite detail
yang Wahyu bilang bagus (frame terbang turunan sprite sama;
magpie lama/fallback vektor/poligon pasangan dibuang total);
drift awan dalam overscan; vote LTPO tetap 60, gambar 30 FPS
rata saat saver; kotak/kolom malam 18:00-pagi ditutup (mask
plate Korea profil vertikal murni tanpa kolom x, offset tint
tidak bocor ke piksel transparan, feather tepi plate langit
di dalam overscan). Debug outline sementara TEMP456 sudah
dihapus total sebelum build (grep nol). Tes 874 pemeriksaan,
0 gagal. Commit/push GitHub dan upload Drive TIDAK dibuat.
JUJUR: build bersih bukan bukti HP. Menunggu cek Wahyu: hemat
baterai beberapa menit, scroll menu cepat, simulasi
18:00->07:00 (kotak belakang Namsan sampai atas, meteor, HUD),
magpie satu model, flicker/dim/freeze, switch Korea-Mercusuar,
widget, App Info + folder Alat, aplikasi tidak mental.

---

# Living Geographic Ambience v4.0.56 — kotak malam saja (preview)

Tahap preview 2026-12-19 atas persetujuan eksplisit Wahyu
("Saya paham repo lokal bisa menjalankan kode di dalamnya
dan tetap setuju lanjut perbaikan kotak malam"). Fokus
HANYA kotak/kolom transparan malam 18:00-pagi dari belakang
Namsan sampai atas. Magpie TIDAK disentuh (v4.0.55 disimpan).
APK/ZIP/commit/push/upload TIDAK dibuat; menunggu
koreksi/ok Wahyu + perintah eksplisit buat APK.
versionCode 188, versionName 4.0.56.
Tes 874 pemeriksaan, 0 gagal. Aset 361/361,
192.525.048 byte, tidak diubah.

Audit: debug outline sementara bounds semua layer/plate
aktif 18:00-08:00 (fg/grain/deband full, mountain cache
y0,485-0,80, land plate dst y0,496-1,004, mask rect lama,
sky plate dst, fog clip, crest haze) dibuat, dibuktikan di
preview-v4.0.56-kotak-malam.jpg panel 1, lalu DIHAPUS TOTAL
dari kode (grep TEMP456 = nol) sebelum build apa pun.
Tidak ada draw call malam lain berbatas vertikal tetap
x0,66/x0,94 sampai atas: awan genus wisp feather bergerak,
glow menara radial pendek, bulan radial, scrim selebar
layar, MainActivity preview bersih.

Tiga akar yang ditutup:
- Mask plate Korea lama rect landmark x0,66-0,94,y0,55-0,84
  + rect vegetasi = satu-satunya bounds persis kolom Wahyu;
  strip kanan x0,94-1,0 wash lebih terang. Sekarang profil
  vertikal murni plateMask449 kind 1, TIDAK bergantung x:
  penuh v<=0,50, lantai 0,30 pada v0,62-0,84, penuh lagi
  v>=0,90. Batas kolom tidak bisa terbentuk.
- Offset RGB color-matrix sceneTint (musim dingin malam
  R4/G7/B12) bocor ke piksel transparan = wash persegi
  sebesar dst bitmap bertint (gunung, plate, landscape).
  Sekarang offset lewat kolom alpha: piksel opak hasil
  sama persis, transparan tetap nol, semi sebanding alpha.
  Langit malam dingin bisa sedikit lebih dalam.
- Feather tepi plate langit kind 3 sebesar 0,10/0,06
  menggambar gradien kolom/pita di tepi layar padahal
  overscan dst 0,018w. Sekarang 0,02 di dalam overscan;
  feather bawah nol 0,535-0,645 tetap.

JUJUR: preview komposit replika aset asli (crop bersih
19:30 + 01:30 belakang Namsan sampai atas), bukan
screenshot HP. Kotak + tidak ada regresi flicker/dim/
freeze hanya terbukti sesudah APK berikutnya (atas
perintah Wahyu) dipasang dan simulasi 18:00->07:00
hemat baterai 30 FPS dicek Wahyu di HP.

---

# Living Geographic Ambience v4.0.55 — magpie satu model + flicker/kotak (preview)

Tahap preview 2026-12-19 atas konfirmasi Wahyu sesudah
v4.0.54-rc1 terpasang: magpie baru oke, magpie lama jelek
buang, flicker/dim masih, kotak malam masih keluar.
APK/ZIP/commit/push/upload TIDAK dibuat; menunggu
koreksi/ok Wahyu + perintah eksplisit buat APK.
versionCode 187, versionName 4.0.55.
Tes 873 pemeriksaan, 0 gagal. Aset 361/361,
192.525.048 byte (frame magpie baru +112.558 byte).

Magpie SATU model (single-source):
- Dikunci: sprite hinggap detail sprites/magpie.png yang
  Wahyu bilang bagus. Frame terbang magpie-fly-0..11
  diganti turunan sprite yang sama (badan/kepala/ekor/
  perut persis, hanya sayap berputar di bahu), dibuat
  generate-magpie-fly455.py.
- Dibuang total: frame terbang lama flat kepala-bulat
  ekor-teal, fallback vektor drawMagpie (dulu tampil
  opak mengabaikan alpha saat sprite async-miss),
  poligon pasangan Chilseok/Samjinnal (sekarang sprite
  yang sama). Frame lama di rollback-magpie-lama lokal.
- Satu gambar per frame: lepas landas/mendarat hinggap
  ATAU terbang (dulu dua bentuk alpha-silang bersamaan
  = ghost dua model), kepakan satu frame terdekat alpha
  penuh (tanpa sayap ghost/semi-transparan), landing
  meluncur ke anchor hinggap persis, memudar masuk
  malam 0,55-0,62 bukan pop. Sprite belum siap = tidak
  digambar; 12 frame dipanaskan di awal, prewarm sprite
  branch mati dibuang. Plate/landscape/branch terbukti
  tidak menyimpan magpie baked (alpha nol y<0,40).

Kotak/kolom malam + flicker/dim:
- Drift plate awan/genus dulu menyapu -0,25w..+1,25w
  padahal overscan plate 0,018w: tepi quad+feather
  mask masuk layar sebagai kolom transparan berjalan.
  Sekarang ayunan pelan di dalam overscan mengikuti
  angin; gerak awan besar tetap helai vektor ter-tile.
- Mask plate langit: alpha nol smoothstep 0,535-0,645
  sebelum tepi konten y0,629 (dulu mask masih 1,0 di
  sana, alpha berhenti mendadak = seam horizontal).
- Mask Korea: plateau skyF v4.0.52 dibuang; langit
  utuh selebar layar, feather hanya rect daratan.
- Vote frame-rate LTPO di-reset per surface baru
  supaya setFrameRate benar-benar diterapkan lagi
  sesudah Terapkan/rotasi (dulu want==voted lama).
- Audit lanjutan: lantai mask 0,30 di zona landmark
  (wash ~10 plate malam tidak putus di kolom menara),
  feather dx 0,16, vote panel tetap 60 selalu (turun
  vote saat saver = panel LTPO ganti refresh = dim
  melangkah; gambar tetap 30 rata), promosi 60 hanya
  saver ~0 + thermal 0, prefetch bucket jam berikut
  sejak frac>0,5, wash sky-moon lantai alpha saver
  0,4, plate muncul dari alpha 3 bukan pop di 6.
Guard utuh: split Korea/Mercusuar, Jepang/API key
terhapus, pesawat belakang Namsan, gunung 3 lapis
tanpa outline, 30 FPS stabil saver, tanpa saveLayer
baru. Jujur: preview bukan bukti HP; flicker/kotak
hanya terbukti sesudah APK berikutnya dipasang dan
dicek hemat baterai + scroll menu cepat + simulasi
18:00-07:00. Builder split masih v4.0.54-rc1, naikkan
versi saat Wahyu menyuruh buat APK.

---

# Living Geographic Ambience v4.0.54-rc1 — split Korea/Mercusuar (APK uji)

Dua APK uji dibuat 2026-12-19 atas perintah + persetujuan build Wahyu.
Korea: package id.wahyu.sailfishwallpaper.test, label Living Geographic
Ambience, ikon Namsan tematik, 110.683.161 byte, aset 217 file.
Mercusuar: package id.wahyu.sailfishwallpaper.mercusuar.test, label
Living Geographic Ambience Mercusuar, ikon mercusuar, 108.236.360 byte,
aset 191 file (aset Korea distrip; Korea juga tanpa aset Mercusuar).
versionCode 186, versionName 4.0.54-rc1, signing sama 6a0b7b6d...553f.
Scene terkunci AppFlavor (GPS/prefs/chip/widget/preset seberang tidak
menyeberang), crop plate margin aman y0,50/y0,68, saver baseline 30 FPS.
ZIP split 216 MB berisi 2 APK + README-SPLIT + preview + SHA256SUMS.
Tes 872/0. Commit/push/Drive tidak dibuat. Bukti HP menunggu Wahyu:
scroll menu cepat + hemat baterai, simulasi 18:00->07:00, App Info +
folder Alat (cache launcher lama mungkin perlu seret ulang ikon).

---

# Living Geographic Ambience v4.0.54 — audit lanjutan (preview)

Tahap preview 2026-12-19 atas prompt Wahyu sesudah v4.0.53
masih flicker di HP + persetujuan audit. APK/ZIP/commit/
push/upload TIDAK dibuat; menunggu koreksi/ok Wahyu +
perintah eksplisit buat APK. versionCode 185,
versionName 4.0.54, package berdampingan .test.
Tes 872 pemeriksaan, 0 gagal. Aset 361/361,
192.412.490 byte (tidak berubah, kualitas utuh).

Status 10 item audit v4.0.53 (Lulus Kode vs Terbukti HP):
1 refresh latar, 2 EMA vsync snap, 3 hardware canvas
retry, 6 thermal tier, 8 cache gunung musim, 10
watchdog: lulus kode sejak v4.0.53, BELUM terbukti HP
(flicker masih dilaporkan Wahyu). Diperkuat v4.0.54:
4 vote LTPO hysteresis waktu (turun saver keras 3 dtk,
naik bebas 10 dtk; dulu berubah seketika tiap saver
berayun = panel ganti refresh berulang);
5 promosi 60 fps EMA<4,5 ms + dwell 15 dtk +
cooldown demosi 60 dtk/5 mnt/latch 30 (anti ping-pong
60<->30 periodik, tersangka utama flicker sisa);
7/9 crossfade bucket plate cuaca/bulan/genus/angin/
dekad/event 1,4 dtk, bucket lama ditahan penuh sampai
bitmap baru siap (dulu lama hilang, baru fade-in
sendirian = denyut terang-redup).

Akar beban tersisa yang diperbaiki: 12-25 blend plate
full-screen/frame padahal audit alpha 328 plate
membuktikan plate daratan nol di atas y0,547 dan plate
langit nol di bawah y0,629. Sekarang crop zona
alpha-nol (daratan dari 0,52, langit s.d. 0,66), fill
GPU turun ~45% per plate, piksel terlihat identik.

Scroll menu: gate invalidatePreview terpusat (callback
refresh dulu menembus gate = render scene di tengah
fling), deteksi sentuhan (jari menahan panel tidak lagi
dianggap idle), hardware layer pratinjau dibuang,
putar simulasi jeda saat scroll, refreshSimChips
sekali di onCreate (dulu 15x re-bind).

Identitas launcher: app_name eksplisit, label+icon di
MainActivity (badging launchable dulu label/icon
kosong), ikon diganti nama ic_launcher_living
(cache-bust OriginOS), ikon monokrom tematik baru.
Folder Alat: bila ikon lama itu shortcut v4.0.11 asli,
seret ikon Living dari daftar aplikasi masuk folder;
bila .test basi, nama resource baru memaksa resolve
ulang. Bukti screenshot HP menunggu install.

Temuan sampingan: build-apk.sh repo dulu menghasilkan
package ASLI; sekarang rename .test eksplisit +
penjaga badging package/label gagal keras.
Guard utuh: Korea+Mercusuar, Jepang/API key terhapus,
gunung 3 lapis tanpa outline, pesawat belakang Namsan,
tanpa saveLayer baru. Jujur: preview bukan bukti HP.

---

# Living Geographic Ambience v4.0.53 — audit flicker/dim/freeze

APK/ZIP dibuat 2026-12-19 atas perintah Wahyu (audit menyeluruh
flicker/dim/freeze/hang, hasil langsung APK) + persetujuan build
eksplisit. versionCode 184, versionName 4.0.53, package
berdampingan id.wahyu.sailfishwallpaper.test menimpa v4.0.52,
v4.0.11 tidak disentuh. Tes 868 pemeriksaan, 0 gagal.
Aset 361/361, 192.412.490 byte (tidak berubah).

Akar yang ditemukan audit kode (bukan klaim terbukti di HP):
- Refresh ternyata sinkron di thread pemanggil: preamble
  LiveEngine (baca file, IPC) + finish()->updateAll widget force
  memblokir render thread tiap 60 dtk / main thread panel.
  Sekarang refresh, scheduler, tick, dan update widget semua
  di executor latar terkoalesi.
- EMA vsync macet sesudah refresh-rate turun 120->60 Hz
  (penghemat baterai): syarat delta<ema*1,5 menolak delta baru
  selamanya. Sekarang delta besar konsisten snap, EMA direset
  tiap loop mulai.
- Satu exception lockHardwareCanvas = fallback software
  permanen; jalur null menahan frame ~300 ms lalu retry tiap
  30 dtk. Sekarang exception/null sama: tahan maks 2 frame,
  software sementara, retry hardware 30 dtk.
- Tanpa vote frame-rate: presentasi 30<->60 membuat panel LTPO
  berburu refresh-rate (brightness melangkah = dim/flicker).
  Vote surface tetap 60 normal, 30 saat saver/thermal keras.
- Promosi 60 fps terlalu mudah (EMA CPU tidak mengukur antrean
  GPU plate; dwell lama di target). Sekarang naik hanya EMA
  <5,5 ms berkelanjutan 10 dtk + saver rendah; turun EMA>11 ms
  1,2 dtk; frame gagal kena penalti EMA; target dikuantisasi
  kelipatan vsync (interval rata di 90/144 Hz).
- Thermal hanya menurunkan fps, beban per frame tetap penuh.
  Sekarang thermal/power-save ikut tier kualitas renderer
  (plate sekunder, rich, cache) di wallpaper dan panel.
- Decode sinkron foreground/ambience full-screen di thread
  gambar/main. Sekarang async + fade-in seperti plate.
- Cache gunung dibangun ulang identik saat bucket waktu/cuaca/
  event berubah + full-res software; vegetasi full-res.
  Sekarang kunci hanya musim/ukuran, cache setengah resolusi,
  bitmap yang pernah tampil tidak di-recycle (display list GPU).
- Plate alpha <=5 tetap membayar pass full-screen; bucket
  berikut tidak di-prefetch; antrean decode basi scrub dibakar
  CPU saver. Sekarang alpha tipis dilewati tapi di-prefetch,
  alpha 0 tidak decode, tugas basi >800 ms dibuang, mask plate
  tanpa sqrt untuk piksel jauh.
- Cache plate menyusut saat saver (32/52 MiB -> 24/40 MiB)
  padahal working set Mercusuar malam ~23 plate/46 MiB:
  evict plate yang masih dipakai + decode ulang churn
  permanen saat CPU di-throttle. Cache sekarang tetap
  32/52 MiB; prewarm tidak lagi decode scene-foreground
  tak terpakai; tekstur plate di-upload di thread decode
  (prepareToDraw), bukan hitch frame pertama.
- Watchdog rantai frame (flag basi = freeze permanen), token
  generasi surface, pacing preview accumulator, guard trim
  panel sama service, draw call vektor foreground dikurangi.
Guard utuh: Korea+Mercusuar (Jepang tetap terhapus), API key
tetap terhapus, gunung 3 lapis tanpa outline, pesawat di
belakang Namsan, meteor Bezier dt<=0,05, pipeline ~193 MB,
tanpa saveLayer baru, package/signing/service sama.
Jujur: build bersih bukan bukti HP; flicker/dim/freeze hanya
terbukti hilang sesudah Wahyu memasang dan memakai beberapa
menit, termasuk penghemat baterai hidup.

---

## v4.0.52 — kotak langit/meteor/HUD (APK final atas perintah Wahyu)

APK final dibuat 2026-12-19 atas perintah + persetujuan build
eksplisit Wahyu. versionCode 183, versionName 4.0.52,
package berdampingan id.wahyu.sailfishwallpaper.test.
Tes 864 pemeriksaan, 0 gagal. Aset 361/361, 192.412.490 byte.

Diperbaiki dari screenshot/video HP v4.0.51 Wahyu:
- Kotak putih transparan naik dari belakang Namsan ke atas
  langit: akar mask plate Korea mengosongkan kolom
  x0,50-0,76 dari y=0. Langit kini tidak dimask; perlindungan
  landmark hanya di bawah horizon, feather diperlebar.
- Meteor: ekor lebih tipis/pendek/melengkung, alpha menirus
  kubik, inti putih tidak lagi garis panjang, kepala pijar.
- Sinar krepuskular dilembutkan (alpha 13->5, lebih ramping).
- Gunung musim dingin didesaturasi biru-keunguan; lerp musim
  smoothstep.
- Bar navigasi panel opak: teks scroll tidak tembus/bertumpuk.
Guard utuh: Korea+Mercusuar (Jepang tetap terhapus), pesawat
di belakang Namsan, 30 fps dasar/60 aman, tanpa saveLayer baru.

---


# Handover Living Geographic Ambience v4.0.51

Dokumen ini diperbarui 2026-12-19 KST atas permintaan Wahyu untuk
serah-terima pengembangan. Baca dokumen ini dulu, lalu `README.md`
(riwayat per versi sangat detail), `BACKUP-GITHUB.md`,
`DATA-SOURCES.md`/`DATA_SOURCES.md`, dan `ASSETS-MANIFEST.txt`.

## Keadaan terakhir

- Aplikasi: **Living Geographic Ambience**, live wallpaper Android
  Java murni + Canvas, pemakaian pribadi Wahyu (bukan Play Store).
  Nama lama Sailfish tidak lagi dipakai sebagai nama tampil sejak
  v4.0.29.
- Versi terakhir: **v4.0.51, versionCode 182, versionName 4.0.51**,
  minSdk 26, targetSdk 34. APK/ZIP dibuat 2026-12-19 atas perintah
  + persetujuan build eksplisit Wahyu; README/CHANGELOG/index/
  HANDOVER diperbarui dan diunggah ke GitHub atas perintahnya.
- ZIP v4.0.51: **219.770.810 byte** (~210 MiB), SHA256
  `0ce9521a059a7792b96f4bb381d8d8232aa2534aab40d8debc0982e50579ded5`.
  Isi 127 file: APK + README + CHANGELOG + 123 preview +
  `SHA256SUMS.txt` (126 entri, semua cocok).
- APK v4.0.51: **193.196.948 byte**, SHA256
  `7083125df01fb1fcab61e91c675f9d5abe44c75953556651855ae4ded8f7e773`.
- ZIP v4.0.49 sebelumnya: 786.551.092 byte, SHA256
  `226b687b76e569491baf6da73fa9a6ea4e15532ffc203d10a3918e9e770dcb70`.
- Package APK yang dikirim berdampingan:
  `id.wahyu.sailfishwallpaper.test`, label “Living Geographic
  Ambience” tanpa Tes/Test. Package internal source tetap
  `id.wahyu.sailfishwallpaper`; salinan build mengganti package
  manifest menjadi `.test` dengan `--custom-package` kelas asli.
  Tujuannya menimpa instalasi tes sebelumnya tanpa menyentuh
  v4.0.11 lama. Final package asli masih ditahan sampai Wahyu
  eksplisit meminta final.
- Sertifikat APK berdampingan SHA-256:
  `6a0b7b6da99eb84b4fe3aa4859c36ae97ab0a1842daefd765cdb55b5d405553f`.
  Keystore/password tidak pernah masuk GitHub/chat dan jangan diminta.
- Uji otomatis terakhir: **864 pemeriksaan, 0 gagal**
  (`tests/LiveLogicTest.java`, otomatis di awal `build-apk.sh`).
  Compile semua Java platform-35 COMPILE_OK. Aset **361/361 cocok**
  manifest, total **192.412.490 byte** (dikecilkan di v4.0.50,
  plate langit q95 di v4.0.51; aset asli v4.0.49 utuh di
  `rollback-v4049-assets` lokal Wahyu/Muse, tidak di GitHub).
- Repo publik: `kawan-e9/sailfishlivewallpaper`
  (https://github.com/kawan-e9/sailfishlivewallpaper).
- Branch source terbaru: **`backup-v4.0.11`** (nama branch lama
  dipertahankan). Snapshot handover ini mengunggah file teks terbaru
  v4.0.51 ke branch itu atas perintah Wahyu 2026-12-19. `main` masih
  source lama + landing GitHub Pages; jangan build dari `main` dan
  jangan push/merge ke `main` tanpa perintah baru Wahyu.

## Dua lanskap saja — Jepang sudah dihapus

Atas perintah Wahyu 2026-12-19 (jarang ke Jepang), **semua scene,
tanggalan, dan hal berhubungan Jepang dihapus total di v4.0.48**
dan masuk APK v4.0.49. Jangan kembalikan tanpa perintah baru.

Tersisa:

1. **Korea** — Seoul/Namsan, apartemen full kaca, gunung vektor
   3 lapis lima puncak 일월오봉도 tanpa outline, dermaga + jalur
   granit S, dahan sakura kiri atas + magpie sprite lama, empat
   musim, kalender Korea Solar+Lunar, hari libur Korea, windsock di
   atas gunung di atas apartemen nomor 3, semua pesawat Korea di
   belakang Namsan.
2. **Mercusuar Indonesia** — pesisir tropis, rumah masa kecil teras
   teplok + petromaks + lampu badai, sorot berputar, bendera Merah
   Putih + windsock mengikuti angin, musim hujan Nov–Apr/kemarau
   Mei–Okt apa pun lintang HP, kalender Masehi+Hijriyah dan 21 hari
   libur Indonesia, chip hari besar Indonesia di panel.

Negara lain jatuh ke Mercusuar. Migrasi lama: kunci `JP` dan
koordinat Jepang jatuh ke GPS asli/Mercusuar, snapshot lama
`countryKey=JP` dibaca `OTHER`, baris `kasagumo=` lama diabaikan,
chip cuaca lama tidak menghidupkan Jepang. 162 aset Jepang
(207.880.114 byte) dibuang; aset turun 523 file/967.391.171 byte
menjadi 361 file/759.507.653 byte.

## Perubahan terbaru v4.0.45–v4.0.51

- **v4.0.45 (176)** ekspansi vektor terukur menuju 1 GB:
  +340 plate `detail445` 2160×4800 WebP lossless transparan
  (jam 144, cuaca 24, angin 12, event 24, dekad fenologi 108,
  fase bulan 8, genus awan 20), digambar perintah vektor, bukan
  rendering model dan bukan padding. Total saat itu 523 file /
  967.391.171 byte. ZIP 990.908.025 byte terkirim, tidak di-push
  saat itu atas perintah Wahyu.
- **v4.0.46 (177)** horizon warna berbeda diperbaiki: haze puncak
  gunung profil lonceng alpha nol di tepi, diklip mask siluet M0,
  tidak menimpa langit di atas horizon. Masuk APK v4.0.47.
- **v4.0.47 (178)** flicker/dim/freeze/smooth/penghemat baterai:
  decode plate/sprite/lampu async + fade-in 700 ms, cache
  26 plate/52 MiB (saver 20/40 MiB, evict tanpa recycle),
  hysteresis angin/genus, saver dihaluskan + tier kualitas,
  frame saver minimum 30 fps (tidak pernah 15), trim tanpa
  recycle, sapuan gelap frame gagal dibuang, panel membaca
  `isPowerSaveMode`. ZIP 972.535.604 byte terkirim, tidak di-push
  saat itu.
- **v4.0.48 (179)** hapus Jepang total (lihat di atas). APK
  tersendiri tidak dibuat; masuk v4.0.49.
- **v4.0.50 (181)** aset dikecilkan 759.507.653 -> 186.315.132
  byte (361 file tetap, plate 1080 q83/q88, kualitas tampil sama
  karena decode HP 400-512px) + anti flicker/dim: 30 fps rata,
  fade plate sekali, decode async 2 thread, cache LRU 32.
  APK tersendiri tidak dibuat; masuk v4.0.51.
- **v4.0.51 (182)** langit gradien Opsi C + pesawat 60 fps aman:
  38 plate langit 1080 q95 alpha_quality 100 dari asli 2160
  lossless (total aset 192.412.490 byte, APK ~193 MB), gradasi
  129 stop + deband, kunci cache langit lengkap; mode 60 fps
  naik hanya bila draw EMA < 7 ms berkelanjutan + saver rendah
  + thermal aman, turun halus ke 30 fps rata saat battery
  saver/thermal/frame-drop tanpa judder/dim; timing pesawat
  terpisah dt ter-clamp <= 0,05 dtk, tetap di belakang Namsan.
  ZIP 219.770.810 byte dibuat atas perintah Wahyu.
- **v4.0.49 (180)** semu kotak langit + hapus API key:
  clip keras plate `clipOutRect`/`clipRect` dibuang, mask feather
  smoothstep `plateMask449`/`featherRect449` dibakar ke alpha plate
  sekali saat decode async; plate langit/awan feather semua tepi;
  crossfade bucket memakai bounds/blend/mask identik; tanpa
  saveLayer baru. Fitur API key opsional dihapus total (kartu panel,
  adapter Visual Crossing/Tomorrow.io/WeatherAPI.com/AccuWeather/
  AirLabs/AviationStack, URL proxy, konverter, tesnya); key/proxy
  lama di prefs dibersihkan sekali saat panel dibuka.

## Yang tidak ada di GitHub

Snapshot GitHub hanya menerima teks UTF-8 (maks 16 MiB), jadi branch
ini tidak berisi:

1. **361 aset biner** total 192.412.490 byte: plate
   `detail437/`+`detail445/` 1080×2400 WebP transparan (daratan
   q88, 38 plate langit q95), ambience q90, landscape/foreground
   1440×3200 PNG, sprite. Semua tercatat
   path + ukuran + SHA256 di `ASSETS-MANIFEST.txt`. Untuk build
   ulang persis, pulihkan `assets/` dari APK/ZIP v4.0.51 yang
   dipegang Wahyu, lalu cocokkan manifest 361/361. Jangan render
   ulang/mengganti aset sembarangan; plate benar-benar dirender
   renderer dan dipilih dari data asli (jam/cuaca/angin/event/
   dekad/fase bulan/genus awan), decode on-demand 400-512px,
   cache LRU, bukan padding.
2. **Keystore + password** — tidak pernah di-push. Tanpa keystore
   persisten yang sama, APK baru tidak bisa menimpa instalasi
   berdampingan Wahyu; perlu uninstall sekali dan Play Protect
   mungkin memperingatkan developer belum dikenal.
3. APK/ZIP hasil build, preview, folder build/dist, dan salinan
   build lokal.

## Mesin live dan sumber data

Semua sumber gratis **tanpa API key** sejak v4.0.49:

- Cuaca: Open-Meteo → MET Norway → NOAA/NWS (AS) → cache+offline.
- Pesawat: OpenSky → adsb.fi → cache segar. Callsign per scene;
  JAL tidak muncul di Mercusuar.
- ISS/Tiangong/Hubble/Starlink train data asli bila segar; tanpa
  data segar tidak digambar sebagai satelit asli.
- Astronomi offline NOAA/Meeus: azimuth/elevasi matahari-bulan asli,
  fase bulan, planet, bintang sidereal, Bima Sakti, hujan meteor
  tanggal puncak, gerhana bulan satu bulan tembaga.
- Kalender offline Solar+Lunar resolver, tier MAJOR/MINOR, status
  EXACT_HOLIDAY/WINDOW_TRANSITION/NORMAL_DAY, priority, crossfade,
  mutual exclusion: satu tema hari besar aktif, anti-numpuk.
- Panel simulasi + 10 varian widget interaktif. Simulasi hanya
  pratinjau aplikasi; wallpaper terpasang selalu data asli.
- Render hardware canvas, thread khusus, pacing adaptif, 0 fps
  layar mati, deltaTime ter-clamp, save/restore berpasangan, tanpa
  saveLayer berlapis di onDraw (satu saveLayer hari libur lama
  tetap, tidak berlapis dan bukan jalur plate/langit).

## Keputusan Wahyu yang tidak boleh dilanggar

- **Aturan APK:** jangan buat APK/ZIP sebelum Wahyu eksplisit
  menyuruh buat APK. Preview hemat data dulu, tunggu koreksi
  bertanda/bernomor atau ok; bila ok, simpan perubahan saja karena
  ia akan menambah perbaikan. Push GitHub juga hanya atas perintah.
- Bahasa Indonesia informal; penjelasan detail dengan istilah teknis
  sederhana. Jangan minta Wahyu menulis prompt panjang lagi.
- Elemen harus menyatu cahaya/lanskap, interaktif mengikuti data
  asli, bukan tempelan. Bila tambalan aneh/kaku/hambar, hapus lalu
  desain ulang dari nol menyatu; bila jelek, kembali versi sebelum.
  Jangan mengganti bagian yang sudah Wahyu bilang cocok/ok.
- Jangan kembalikan: Jepang, API key/proxy, aurora, pasang surut,
  parallax/efek sentuh, Super Wallpaper Xiaomi, sensor cahaya,
  kartu info wallpaper, lingkaran keras/genangan cermin, kupu-kupu
  siang, gereja/salib merah, hanok, salju ranting sakura, balkon/AC
  apartemen, overlay gunung polos/outline gunung, kabut kotak saat
  cerah, lampion Tahun Baru Korea, lampu warna-warni jalur/Namsan
  (amber satu warna; AQI hanya grid jendela dek), lapisan gambar
  model Mercusuar v4.0.33 (`merc433`).
- Matahari dan bulan menyatu langit sebagai gradasi bergerak tanpa
  tepi keras; tidak pernah bertumpuk; bulan siang/senja tipis boleh.
- Semua pesawat Korea di belakang Namsan (utama/kedua/ketiga,
  contrail, callsign, heli, jet Gwangbokjeol), tertutup menara.
- Magpie desain sprite lama dipertahankan, gerakannya sudah
  disempurnakan; ranting satu pivot, puncak semi/panas/gugur lebat,
  goyang pelan. Barisan bendera/lampion dobel adalah keputusan
  Wahyu sendiri. Bendera berkibar angin asli, setengah tiang Korea
  hanya Hyeonchungil 6 Juni, Mercusuar Hari Pahlawan.
- Kembang api Korea hanya 31 Des 23.00–1 Jan 01.00, puncak 00.00;
  countdown drone 23:59:50 lalu 새해 복 많이 받으세요 [tahun]년.
  Drone Gwangbokjeol 20.00–22.00, jet bendera 10.00–10.02.
- Mercusuar halus tidak kaku/hambar, rumah teplok+petromaks tetap,
  Nyepi semua lampu buatan padam dan sorot redup sangat lembut.
- Aset/file maksimal 1 GB tidak masalah asal vektor kepakai, halus,
  tidak jomplang/tempelan; sisa tidak diisi padding/upscale kosong.
  Perkaya aset = vektor, bukan rendering model. Sesudah v4.0.49
  terasa flicker/dim karena file gede, Wahyu memilih arah
  150-200 MB kualitas tampil dipertahankan (v4.0.50-51, ~193 MB);
  jangan gembungkan lagi tanpa perintah baru.

## Cara melanjutkan

1. Ambil branch `backup-v4.0.11`; pulihkan aset dari APK/ZIP
   v4.0.51 dan verifikasi `ASSETS-MANIFEST.txt` 361/361.
2. Toolchain: Temurin JDK 17, Android build-tools 35, platform
   android-35. `build-apk.sh` membaca `TOOLCHAIN_ROOT` (default
   `~/workspace/.build-kawan` dengan `jdk/`, `bt/android-15/`,
   `plat/android-35/android.jar`).
3. Revisi apa pun naikkan versionCode di atas 182 dan samakan
   versionName, judul panel, nama output, README, manifest aset,
   penjaga versi build script. Semua nama komponen manifest harus
   lengkap (komponen relatif pernah menyebabkan crash v4.0.32);
   launchable activity harus
   `id.wahyu.sailfishwallpaper.MainActivity`.
4. Preview dulu; APK hanya atas perintah eksplisit Wahyu +
   persetujuan build repo lokal. ZIP pola: APK + README changelog
   ditambah/diperbaiki/dibuang + preview + `SHA256SUMS.txt`.
   Laporkan ukuran + SHA256, ingatkan unduh besar saat Wi-Fi,
   baterai Tanpa batas/background OriginOS, Play Protect wajar.

## Belum terbukti di HP / langkah berikutnya

Preview adalah komposit replika rumus/plate asli, bukan screenshot
HP. Menunggu hasil cek HP Wahyu untuk v4.0.51, terutama:
flicker/dim/freeze sesudah beberapa menit + penghemat baterai
vivo/OriginOS dan Samsung hidup, rasa 60 fps dan turunnya ke
30 fps, semu kotak/banding langit hilang (siang/berawan/malam
bulan/scrub), aplikasi tidak mental/crash, Jepang benar-benar
hilang dan switch Korea↔Mercusuar mulus, kartu API key hilang,
horizon menyatu, gunung 4 musim, pesawat tertutup Namsan dan
halus saat jam berganti, bendera bersih, meteor sparkle, HUD
bawah, magpie lama, Mercusuar tropis tanpa JAL, chip hari
besar Indonesia, widget 10 varian.

Belum dikerjakan: countdown drone Tahun Baru Bahasa Indonesia dan
drone 17 Agustus Mercusuar. Final package asli tetap ditahan.
