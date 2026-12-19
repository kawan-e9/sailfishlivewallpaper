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


# Living Geographic Ambience

Live wallpaper Android **Living Geographic Ambience** yang benar-benar hidup:
dua lanskap berlapis (Korea dan Mercusuar Indonesia) yang mengikuti **waktu,
cuaca, musim, astronomi, hari libur, dan data live asli** — bukan gambar
konsep yang ditempel. Matahari dan bulan bergerak di posisi azimuth/elevasi
aslinya, vegetasi berubah per bulan mengikuti fenologi, salju menumpuk lalu
mencair, pesawat asli melintas mengikuti negara lanskap, dan panel simulasi
di aplikasi bisa memutar satu hari, satu tahun musim, sampai ramalan cuaca
24 jam.

> Proyek pribadi Wahyu untuk pemakaian sendiri. Nama tampil resmi
> **Living Geographic Ambience** (bukan Sailfish lagi); package internal
> tetap `id.wahyu.sailfishwallpaper` supaya update menimpa instalasi
> sebelumnya dan data tidak hilang.

## v4.0.51 — Langit gradien + pesawat 60 fps aman (APK dibuat atas perintah Wahyu)

Wahyu menerima arah v4.0.50 ~188 MB (Opsi A) dengan kompromi
Opsi C: layer langit/gradien tidak dikompres agresif. 38 plate
langit (sky-moon + cloud genus detail445/437) di-encode ulang
dari asli 2160 lossless ke 1080 q95 alpha_quality 100; plate
daratan tetap q88. Total aset 186.315.132 -> 192.412.490 byte
(perkiraan APK ~194 MB, tetap di bawah 200 MB), 361 file tetap.
Gradasi langit kode 129 stop kubik + deband noise statis tetap;
kunci cache plate langit lengkap (jam/cuaca/angin/bulan/skala/
tier, LiveLogic.skyPlateCacheKey451).

Pipeline ringan v4.0.50 dipertahankan (decode async 2 thread,
fade sekali, cache LRU 32) dengan dasar 30 fps rata; mode
60 fps aman (LiveLogic.frameTarget451): naik 60 hanya bila
draw EMA < 7 ms berkelanjutan 6 dtk + saver rendah + bukan
power-save + thermal di bawah MODERATE, turun halus ke 30 fps
rata saat battery saver / thermal SEVERE / draw EMA > 14 ms
berkelanjutan, hysteresis + dwell, deadline tidak direset
(tanpa judder/dim). Thermal dibaca maks 1x/5 dtk (API 29+).
Timing pesawat + contrail dipisah dari decode/crossfade plate:
jam pesawat sendiri maju dt ter-clamp <= 0,05 dtk per frame
(LiveLogic.aircraftClock451, resync drift > 2 dtk), kecepatan
sama di 30/60 fps, tetap di belakang Namsan. Gunung 3 lapis
tanpa outline, bendera opak, save/restore berpasangan, tanpa
saveLayer berlapis di onDraw (satu saveLayer hari libur lama
tetap, tidak berlapis, bukan jalur langit/pesawat).
Versi 182/4.0.51 konsisten panel/build script/README/manifest.
Tes 864/0, compile COMPILE_OK, aset 361/361 cocok manifest.
Preview `preview-v4.0.51-langit-pesawat60.jpg` (crop langit
malam gelap + kontras x3,2 tanpa kotak; pesawat melintas saat
jam berganti 18->19). APK/ZIP v4.0.51 dibuat 2026-12-19
atas perintah + persetujuan build eksplisit Wahyu, dan
README/CHANGELOG/index/HANDOVER diperbarui lalu diunggah
ke GitHub branch backup-v4.0.11 atas perintahnya.
Pengecilan aset v4.0.50 ikut masuk APK ini.

## v4.0.50 — Kecil 150-200 MB, anti flicker/dim (masuk APK v4.0.51)

Perintah Wahyu 2026-12-19: sesudah memakai v4.0.49 beberapa
menit terasa flicker + ngedim, efek file gede; minta dijadikan
150-an / maksimal 200 MB. Aset 361 file tetap semua, tidak ada
fitur/plate dibuang: total 759.507.653 -> 186.315.132 byte
(-75%), perkiraan APK ~188 MB. Plate detail437/detail445
2160x4800 WebP lossless -> 1080x2400 WebP q83 (di HP plate
hanya di-decode 400-512px, jadi kualitas tampil sama), ambience
1080x2400 q90, landscape/foreground 1440x3200 PNG, branch
sprite 1600px. Aset asli utuh di `rollback-v4049-assets`.
Anti flicker/dim: frame selalu 30 fps rata (dulu pacing adaptif
loncat 60<->30 di atas tumpukan 10-14 plate full-screen =
fill-rate dobel, throttle, terang tidak rata); fade-in plate
hanya pertama tampil (dulu berdenyut tiap decode ulang sesudah
evict); decode plate 2 thread + file 4x lebih kecil; bitmap
plate 400/512px, cache 32 plate. Versi 181/4.0.50 konsisten
panel/build script/README. Tes 860/0, compile COMPILE_OK,
aset 361/361 cocok manifest. Preview
`preview-v4.0.50-kecil-anti-flicker.jpg`. APK tersendiri
tidak dibuat; pengecilan ini masuk APK v4.0.51.

## v4.0.49 — Semu kotak langit + hapus API key (APK dibuat atas perintah Wahyu)

Dua perintah Wahyu 2026-12-19. (1) Semu kotak/blok samar di
langit screenshot v4.0.47 (154721/154720/154715): akarnya
plate detail437/445 dipotong clipOutRect/clipRect bertepi
keras (Korea rect menara + rect vegetasi/apartemen;
Mercusuar clip daratan y0,60 + dua rect landmark) sehingga
alpha plate berhenti mendadak di garis lurus. Clip keras
itu dibuang; mask feather smoothstep (LiveLogic
plateMask449/featherRect449) kini dibakar ke alpha plate
sekali saat decode async — alpha nol di zona landmark,
naik halus di pita feather 0,055 lebar/0,032 tinggi di
luarnya; plate langit/awan feather di semua tepi bitmap
supaya drift tidak membuka batas quad; detail vektor
foreground memakai feather alpha per elemen. Bounds/blend/
mask bucket lama-baru saat crossfade jam/cuaca identik,
tanpa saveLayer baru, save/restore berpasangan, battery
saver tidak memicu rebuild cache. Gunung 3 lapis, bendera
opak, pesawat di belakang Namsan, ranting magpie, meteor
Bezier, HUD, Korea+Mercusuar dipertahankan.

(2) Fitur API key opsional dihapus total: kartu panel,
adapter Visual Crossing/Tomorrow.io/WeatherAPI.com/
AccuWeather/AirLabs/AviationStack, URL proxy, konverter
kode provider itu, dan tesnya. Sumber tersisa gratis tanpa
key: cuaca Open-Meteo → MET Norway → NOAA (AS) → cache+
offline; pesawat OpenSky → adsb.fi → cache. Key/proxy lama
di prefs HP dibersihkan sekali saat panel dibuka
(purgeRemovedKeyProviders449).

Versi naik 180/4.0.49 konsisten panel/build script/README.
Preview: `preview-v4.0.49-semu-kotak-apikey.jpg` dan
`preview-v4.0.49-scrub-crossfade.gif` (komposit plate asli
+ mask rumus kode, bukan screenshot HP). Verifikasi: tes
859 pemeriksaan 0 gagal; compile semua Java platform-35
COMPILE_OK; aset tidak berubah 361/361 cocok manifest
(759.507.653 byte).
APK/ZIP v4.0.49 dibuat atas perintah + persetujuan
build eksplisit Wahyu 2026-12-19. Sesudahnya Wahyu
memerintahkan handover dibuat di GitHub dan file
terbaru diunggah: snapshot teks v4.0.49 + HANDOVER.md
di-push ke branch backup-v4.0.11 (aset biner, APK/ZIP,
keystore tidak ikut snapshot teks). Penghapusan Jepang
v4.0.48 ikut masuk APK ini. Hilangnya semu kotak
di HP hanya terbukti sesudah dipasang Wahyu.

## v4.0.48 — Hapus semua scene/tanggalan Jepang (masuk APK v4.0.49)

Perintah Wahyu 2026-12-19: karena jarang ke Jepang, semua
scene Jepang, tanggalan Jepang, dan yang berhubungan dengan
Jepang dihapus. Living Geographic Ambience sekarang dua
lanskap saja: Korea (Seoul/Namsan, empat musim, kalender
Korea) dan Mercusuar Indonesia (tropis, kalender Indonesia).

Dibuang: scene Fuji/torii/danau/lentera/pohon musiman,
kalender nasional+tradisional Jepang, preset/chip hari libur
Jepang, kasagumo, JMA, METAR Tokyo, pesawat Tokyo dan
callsign JAL/ANA/JNA, motif/greeting/flag hari Jepang,
chip scene/kunci/widget Jepang, serta 162 aset Jepang
(207.880.114 byte). Sprite bunga ceri Korea dipertahankan
dan diganti nama `sprites/cherry.png`; istilah hanabi
diganti kembang api/fireworks tanpa mengubah visual Korea.

Migrasi: kunci lama `JP` jatuh ke GPS asli/Mercusuar,
koordinat Jepang jatuh ke Mercusuar, snapshot lama
`countryKey=JP` dibaca `OTHER`, baris `kasagumo=` lama
diabaikan, dan chip cuaca lama tidak menghidupkan scene
Jepang. Korea dan Mercusuar, langit anti kotak-kotak,
horizon, gunung tiga lapis tanpa outline, bendera opak,
semua pesawat Korea di belakang Namsan, meteor Bezier,
serta perbaikan flicker/saver v4.0.47 dipertahankan.

Versi naik 179/4.0.48 konsisten panel/build script/README.
Preview: `preview-v4.0.48-hapus-jepang.jpg` dan
`preview-v4.0.48-rapid-switch.gif` (komposit, bukan
screenshot HP). Verifikasi: tes 866 pemeriksaan
0 gagal; compile semua Java platform-35 COMPILE_OK; aset
361/361 cocok manifest (759.507.653 byte), turun dari
523 file / 967.391.171 byte.
APK v4.0.48 tersendiri tidak dibuat; penghapusan ini
masuk APK v4.0.49 atas perintah Wahyu.

## v4.0.47 — Flicker/dim/freeze/penghemat baterai (APK dibuat atas perintah Wahyu)

Laporan Wahyu v4.0.45 (versi gede): flicker, ngedim,
kadang freeze, kurang smooth, bermasalah saat penghemat
baterai dihidupkan. Akar bertumpuk: (1) plate bucket
detail437/445 + sprite + lapisan lampu di-decode SINKRON
di thread gambar — bucket jam/cuaca/angin/scene berganti
= decode WebP 2160x4800 lossless di tengah frame
(freeze, makin parah CPU di-throttle saver), lalu plate
pop muncul (flicker); (2) cache LRU 16 untuk set
+-16 plate/frame = thrash decode ulang; (3) bucket
angin/genus tanpa hysteresis, berayun di batas = plate
ganti bolak-balik; (4) saver>0,65 target 15 fps +
transisi pacing reset deadline + EMA teracuni sampel
macet = judder terasa dim; (5) trim me-recycle bitmap
yang bisa masih di display list GPU; (6) frame gagal
ditutup sapuan biru gelap satu frame; (7) fallback
canvas software permanen; (8) pratinjau panel tidak
membaca penghemat baterai sama sekali (saver selalu 0).

Perbaikan: decode plate/sprite/lampu ASYNC latar
prioritas rendah + fade-in 700 ms (plateFade447), cache
26 plate/52 MiB (saver 20/40 MiB, evict tanpa recycle),
hysteresis angin +-0,05 + genus +-0,06, saver efektif
dihaluskan tau 1,2 dtk (saverSmooth447) + tier kualitas
(plate sekunder bulan/genus/angin/dekad/event fade-out
saver 0,30-0,45, jam+cuaca tetap, rumput/kilau/bunga
vektor diskala), frame saver min 30 fps rata tidak
pernah 15 (frameTargetSaver447), deadline pacing tidak
direset saat transisi 60<->30, EMA clamp 40 ms, trim
ringan diabaikan + trim nyata tanpa recycle, sapuan
gelap frame gagal dibuang (wallpaper+panel), fallback
hardware retry 30 dtk, panel membaca isPowerSaveMode
1x/detik. Gunung 3 lapis, horizon v4.0.46, langit anti
kotak-kotak, semua pesawat di belakang Namsan, bendera
opak, ranting puncak, meteor Bezier, package/signing/
Jepang/Mercusuar/kalender tidak dibongkar. Versi naik
178/4.0.47 konsisten panel/build script/README supaya
nanti menimpa v4.0.46.
Preview: preview-v4.0.47-flicker-saver.jpg (diagram
frame/kurva/tabel saver/hysteresis, bukan screenshot HP).
Verifikasi: tes 899 pemeriksaan 0 gagal (+7 fade plate,
saver smooth, target saver, hysteresis angin/genus, cap
cache+alpha sekunder, EMA clamp); compile semua Java
platform-35 COMPILE_OK (stub R hanya /tmp); aset tidak
berubah 523/523 (967.391.171 byte).
APK/ZIP v4.0.47 dibuat atas perintah + persetujuan
build eksplisit Wahyu 2026-12-19; commit/push GitHub
TIDAK dibuat atas perintahnya. Horizon v4.0.46 ikut
masuk APK ini. Smooth/flicker/dim/freeze asli hanya
terbukti di HP Wahyu sesudah dipasang.

## v4.0.46 — Horizon warna berbeda diperbaiki (masuk APK v4.0.47)

Screenshot HP Wahyu v4.0.45 (layar kunci dingin pagi +
panel gugur siang): warna horizon masih berbeda, ada
pita terang bertepi horizontal lurus di atas gunung.
Akarnya haze puncak gunung lama: persegi selebar layar
mulai 0,50h dengan alpha langsung penuh (255*crest)
dan menimpa langit di atas puncak, bukan hanya badan
gunung. Sampel piksel screenshot: lompatan warna
+13/+10/+11 per 2% tinggi tepat di 0,49h.

Perbaikan: haze puncak profil lonceng
alphaProfile438 shape 1 (alpha nol di kedua ujung
band 0,46-0,68h, puncak di tengah, crestHazeCap 0,22
tetap) dan diklip mask siluet gunung M0
(mtnMask446): haze hanya di badan gunung, langit di
atas horizon tidak disentuh. Gunung 3 lapis, semua
pesawat di belakang Namsan, bendera opak, ranting
puncak, meteor Bezier, langit anti kotak-kotak,
package/signing/Jepang/Mercusuar/kalender tidak
dibongkar. Versi naik 177/4.0.46 konsisten
panel/build script/README supaya nanti menimpa v4.0.45.
Preview: preview-v4.0.46-horizon.jpg (lama vs baru,
dingin pagi + gugur siang).
Verifikasi: tes 892 pemeriksaan 0 gagal (+1 profil
lonceng haze); compile semua Java platform-35
COMPILE_OK (stub R hanya /tmp); aset tidak berubah
523/523 (967.391.171 byte).
APK v4.0.46 tersendiri tidak dibuat; perbaikan ini
masuk APK v4.0.47 atas perintah Wahyu.

## v4.0.45 — Ekspansi vektor terukur menuju ~1 GB (APK dibuat atas perintah Wahyu)

Prompt Wahyu: maksimalisasi kualitas vector + ekspansi paket
terukur dari ~300 MB ke sekitar 1 GB secara fungsional, tanpa
padding sampah/file kosong/byte acak. Audit sebelum: APK
v4.0.44 325.326.434 byte = aset 183 file/324.518.599 byte
(detail437 137/243.305.204, ambiences 8/58.264.892, sprites
33/18.242.208, landscapes 4/4.135.794, foreground 570.501)
+ DEX 722.692 + res/manifest ~0,1 MB. Audit aset lama: 0 file
tak terpakai; duplikat hash hanya hold-frame animasi
magpie/blekok (sengaja, tidak dibuang).

Ekspansi: +340 plate vektor detail445 2160x4800 WebP lossless
transparan (642.872.572 byte), digambar perintah vektor
generate-detail445.py + generate-dekad445.py, BUKAN rendering
model: jam scene 3x24xmid/fg=144 (LUT cahaya per jam,
crossfade 10 menit sebelum jam berganti), cuaca 3x8=24,
angin 3x4=12, motif hari besar 3x8=24 (satu tema aktif dari
resolver lama), fenologi dekad 3x36=108 (warna berinterpolasi
antar musim 10 harian), fase bulan 8 (medan bintang/Bima
Sakti, makin purnama makin sedikit bintang), genus awan
5x4 waktu=20 (Jepang/Mercusuar; Korea tetap genus vektor kode
supaya tidak dobel). Semua dipilih drawExpansion445 dari data
asli (jam scene, kode WMO, windFactor, holidayName resolver,
fase bulan, tutupan/badai/kabut), alpha rendah + clip landmark
yang sama, di bawah pesawat/dahan/hari libur: pesawat Korea
tetap di belakang Namsan, bendera opak, ranting puncak,
meteor Bezier, gunung 3 lapis, langit anti kotak-kotak,
package/signing/Jepang/Mercusuar/kalender tidak dibongkar.
Bucket murni LiveLogic *445 + kunci cache lengkap termasuk
qualityTier; decode on-demand maks 480px, cache LRU 16
bersama detail437 (plate aktif ~2,0 MiB), prewarm jam aktif
scene saja. Sisa menuju 1 GB tidak diisi padding.

Sesudah: aset 523 file/967.391.171 byte (~0,97 GB). Versi
naik 176/4.0.45 konsisten panel/build script/README supaya
menimpa v4.0.44.
Preview: preview-v4.0.45-breakdown.jpg (tabel sebelum/sesudah),
preview-v4.0.45-plate-vektor.jpg (montage plate asli),
preview-v4.0.45-guard.jpg (gunung 4 musim/langit, bendera+
pesawat belakang Namsan, meteor, rapid switch+HUD).
Verifikasi: tes 891 pemeriksaan 0 gagal; compile semua Java
platform-35 COMPILE_OK (stub R hanya /tmp); aset 523/523
cocok manifest; 340/340 plate detail445 terdaftar renderer,
semua 2160x4800 RGBA, tidak ada file hilang/ekstra.
APK/ZIP v4.0.45 dibuat atas perintah + persetujuan build
eksplisit Wahyu (unduhan ~0,97 GB wajib Wi-Fi); commit/push
GitHub TIDAK dibuat atas perintah Wahyu.

## v4.0.44 — Langit anti kotak-kotak (APK dibuat atas perintah Wahyu)

Screenshot HP Wahyu v4.0.43: warna langit masih kelihatan
gradasi kotak-kotak/strata persegi panjang (siang cerah,
berawan, malam). Akarnya bukan gradasi utama saja:
sprite wisp awan lama berisi 5 baris segmen horizontal
sejajar, diregangkan selebar ~0,5 layar sehingga barisnya
terbaca pita persegi panjang bertumpuk; ditambah 5 pita
awan generik sejajar di Korea, lembar genus
cirrostratus/altostratus/stratus selebar 0,52-0,56 layar
beralpha cukup pekat, helai cirrus berbaris gelombang,
overlay zenith alpha 92, dan deband alpha 0..3 terlalu
lemah memecah banding 8-bit. Perbaikan: sprite wisp
dibangun ulang blob radial organik lunak tanpa baris/
segmen lurus + mask feather DST_IN dua sumbu
(LiveLogic.wispEdgeFade444) memaksa alpha nol di semua
tepi sprite; pita generik Korea dilewati total (Korea
cukup awan klasifikasi genus satu sistem); lembar genus
alpha dipotong ~separuh, panjang bervariasi lebih pendek,
jitter y; cirrus alpha 46->24; altocumulus/cirrocumulus
lebih tipis + jitter posisi anti grid titik; zenith
92->58; gradasi langit 65->129 stop kubik; deband
alpha 0..6 dan penuh sampai bawah (tepi 0,80h lama bisa
terbaca garis). Gunung v4.0.43, pesawat di belakang
Namsan, bendera opak, ranting puncak, meteor, Jepang/
Mercusuar, package/signing tidak dibongkar. Versi naik
175/4.0.44 supaya nanti menimpa v4.0.43.
Preview: `preview-v4.0.44-langit-anti-kotak.jpg`
(siang cerah/berawan/malam, lama vs baru).
Verifikasi: tes 885 pemeriksaan 0 gagal (jalan otomatis
di awal build), aset tidak berubah (183/183 cocok
manifest, juga di dalam APK, 324.518.599 byte).
APK/ZIP v4.0.44 dibuat 2026-12-19 atas perintah +
persetujuan build eksplisit Wahyu, sekalian push
GitHub branch backup-v4.0.11 (8 file teks; aset
biner/keystore/APK tidak ikut). APK
Living-Geographic-Ambience-v4.0.44.apk 325.326.434
byte, SHA256
f3c8e8983edd79c385752d0fcb78b896e28147fe191366873d84dc8b91fe475e,
package berdampingan .test 175/4.0.44, label tanpa
Tes/Test, sertifikat sama 6a0b7b6d…553f menimpa
v4.0.43, v4.0.11 berdampingan tidak disentuh.

## v4.0.43 — Gunung Korea wipe + rebuild vektor 3 lapis (APK dibuat atas perintah Wahyu)

Prompt Wahyu FULL_MOUNTAIN_WIPE_AND_VECTOR_REBUILD_WITH_GUARDS.
Layer gunung lama dicabut total (draw call, path, stroke rim
dalam, cache bitmap 421; grep sisa identifier gunung lama nol)
dan dibangun ulang pass mandiri di belakang Namsan Tower,
menara lattice, 5 apartemen, dan depth-band pesawat/contrail:
M0 back range lima puncak asimetris (tertinggi x0,475,
keseimbangan siluet lama), M1 mid range berlembah/celah,
M2 front foothill di atas garis atap apartemen + bukit
Namsan. Tekstur saja tanpa outline luar
(outerStrokeEnabled=false): bidang tertutup lit/mid/
shadow-crevice Path.cubicTo/quadTo, Paint
ANTI_ALIAS|FILTER_BITMAP|DITHER, batas faset dari pertemuan
fill. Warna 4 musim berlerp smoothstep kontinu dari
seasonProgress (mountainColor443: semi sage-biru keabuan,
panas zamrud, gugur terakota-russet-slate ungu, dingin
dongker-indigo-slate + bidang salju/es bersudut halus sisi
cahaya, rim perak-biru bulan malam), haze puncak dibatasi
crestHaze443 <= 0,22. Cache offscreen berkey lengkap
[sceneId,width,height,seasonBucket,timeBucket,eventBucket,
weatherBucket,densityBucket,resolutionScale]
(mountainCacheKey443), tanpa saveLayer, save/restore
berpasangan. Guard pendukung: langit anti-banding, ranting
puncak 3 musim satu pivot, bendera opak tanpa bayangan
menara, semua pesawat+contrail di belakang Namsan, meteor
sparkle Bezier dt<=0,05 (sudah v4.0.41, dipertahankan),
scrim HUD bawah lokal 0,86h alpha maks 100, battery saver
mengurangi sparkle meteor saja (meteorSparkleCount443).
Package/signing/Jepang/Mercusuar/kalender/hari besar/
windsock/jalur granit/5 apartemen+cerobong/ranting magpie/
HUD tidak dibongkar. Versi naik 174/4.0.43 supaya nanti
menimpa v4.0.42.
Preview: `preview-v4.0.43-gunung-4musim.jpg`,
`preview-v4.0.43-detail-bendera-pesawat.jpg`,
`preview-v4.0.43-meteor-sequence.jpg` + GIF,
`preview-v4.0.43-scrub-musim.jpg`,
`preview-v4.0.43-hud-bawah.jpg`,
`preview-v4.0.43-rapid-switch.jpg`.
Verifikasi: tes 884 pemeriksaan 0 gagal, compile semua
Java platform-35 COMPILE_OK, aset 183/183 cocok manifest
(324.518.599 byte, tidak berubah).
APK/ZIP v4.0.43 dibuat 2026-12-19 atas perintah +
persetujuan build eksplisit Wahyu (termasuk aset vektor
v4.0.42 yang sebelumnya tahap preview); commit/push
GitHub tidak dibuat.

## v4.0.42 — Aset vektor diperbesar + diperkaya (masuk APK v4.0.43)

Wahyu: "Aset udah diperbesar dan perkaya? Ingat vector
ya bukan rendering model" -> "Oke gas". Total aset
262.550.567 -> 324.518.599 byte (183 file, +49 plate
vektor 2160x4800 WebP lossless, +62,0 MB). Semua plate
baru digambar perintah vektor di
`generate-detail442.py`, BUKAN gambar hasil model, dan
semua benar-benar dirender SceneRenderer mengikuti
bulan/cuaca/waktu/angin asli: 36 plate aksen bulan
foreground (3 scene x 12, sebelumnya bulan hanya mid;
fg ikut sway angin berlawanan mid), 8 rim senja/malam
Korea+Jepang mid/fg (sebelumnya KR/JP hanya dawn;
rim terkuat saja per frame), 1 badai Mercusuar lapisan
tengah (sebelumnya hanya fg), 4 genus awan plate
altocumulus/stratocumulus/stratus/cumulonimbus untuk
Jepang/Mercusuar (satu genus terkuat per frame dari
tutupan/badai/kabut asli via cloudGenusPlate442; Korea
tetap awan genus vektor kode, tidak dobel). Plus detail
VEKTOR kode drawVectorRich442 tiap frame: ~260 helai
rumput foreground berayun angin asli, 110 kilau air
berkelip, 70 titik bunga aksen bulan fenologi/
flamboyan, posisi hash deterministik tanpa alokasi,
alpha rendah + clip landmark/pier/torii supaya
menyatu bukan tempelan, skala mengikuti layar (tajam
di resolusi berapa pun). Sisa ruang menuju 1 GB
sengaja tidak diisi padding/upscale kosong; decode
plate di HP tetap maks 640px (audit anti-OOM v4.0.37)
jadi file besar tidak berarti memori frame besar.
Versi naik 173/4.0.42 supaya nanti menimpa v4.0.41.
Preview: `preview-v4.0.42-aset-vektor.jpg` (Korea
Apr+senja, Jepang Apr+malam, Mercusuar Jan+badai),
`preview-v4.0.42-awan-genus.jpg`,
`preview-v4.0.42-inventaris.jpg`.
Verifikasi: tes 878 pemeriksaan 0 gagal, compile
semua Java platform-35 COMPILE_OK, aset 183/183 cocok
manifest (324.518.599 byte), 137 plate detail437
semua 2160x4800 RGBA.
APK v4.0.42 tersendiri tidak dibuat; isinya masuk
APK/ZIP v4.0.43 atas perintah Wahyu.

## v4.0.41 — Patch presisi Korea 6 bug (APK dibuat atas perintah Wahyu)

Wahyu mengirim screenshot v4.0.40 + prompt patch
presisi Scene Korea saja, tanpa bongkar yang sudah oke:
package/signing, Jepang/Mercusuar, hari besar, windsock,
jalur granit, 5 apartemen dipertahankan. Perbaikan:
(1) Langit: gradasi kubik 33->65 stop, kuantisasi
warna langkah-2 dibuang, deband noise mikro alpha
0..6 paritas papan catur -> 0..3 tanda hash, profil
overlay zenith/mendung/kabut 17->33 stop, lembar awan
genus cirrostratus/altostratus/stratus selebar
1,15-1,25w (kotak/pita panjang) dipecah helai pendek
tumpang-tindih, inti pita generik + helai super-sky
dilewati di Korea (dobel di atas awan genus), helai
kabut Korea dipecah pendek. Paint tetap
ANTI_ALIAS|FILTER_BITMAP|DITHER. (2) Ranting puncak:
branchPeak441 dari fase fenologi; puncak semi klaster
sakura berkelompok (utama+pendamping beda ukuran/tone)
memenuhi hampir seluruh percabangan, puncak panas
kanopi daun hijau berkelompok 3 sekipas berlapis tone,
puncak gugur daun merah bata/oranye/kuning
keemasan/russet lebat; klaster belakang 10->16 dan
depan 8->15 per dahan saat puncak, rentang u melebar
ke pangkal+ujung, semua tetap satu pivot goyang dan
area hinggap magpie kosong. (3) Bendera: redup malam
dulu alpha paint 0,66 sehingga menara lattice belakang
tembus kain (terbaca bayangan menara di bendera);
sekarang flagShade441 menggelapkan warna RGB, kain
mesh/bundel opak alpha 255, socket+kibaran angin sama.
(4) Pesawat: koreksi Wahyu, SEMUA pesawat Korea di
BELAKANG Namsan — pesawat utama/kedua/ketiga +
contrail + callsign, heli sesekali, dan formasi jet
Gwangbokjeol (bendera tarik + jejak asap) digambar
satu pintu drawKoreaAircraftBehindNamsan441 di
lapisan langit sebelum bitmap lanskap/gunung/
apartemen/menara kecil/Namsan Tower, jadi tertutup
siluet menara saat melintas; awan/presipitasi/
ranting foreground juga tetap di depan pesawat.
Urutan pesawat Jepang/Mercusuar tidak diubah.
(5) Meteor sparkle/Your Name: lintasan Bezier kubik,
ekor ribbon menirus mengikuti lintasan yang dilewati
+ inti Path.cubicTo sub-kurva, partikel sparkle mikro
lahir di lintasan lalu hanyut/berkelip/memudar,
ease-in-out meteorEase441/meteorFade441, jam meteor
deltaTime ter-clamp <=0,05 dtk (clampDtMs441) anti
lompat/pop-in; warna ekor magenta-biru-cyan-putih +
pecahan merah dipertahankan. (6) Gunung: tangga nilai
antar lapisan diperlebar (jauh 6FAE9C->5E9C8A, tengah
0E5A38->0F6240, depan 073D26->05301E), rim DALAM
punggungan terklip mask siluet (bukan outline di luar
siluet, larangan border line tetap), faset cache+per
frame ditegaskan, wash cahaya gunung dikurangi;
bentuk/posisi lima puncak tidak diubah.
Versi naik 172/4.0.41 supaya nanti menimpa v4.0.40.
Preview crop: `preview-v4.0.41-langit-gunung.jpg`,
`preview-v4.0.41-ranting-puncak.jpg`,
`preview-v4.0.41-bendera-pesawat.jpg` (bagian
pesawatnya digantikan koreksi berikut),
`preview-v4.0.41-pesawat-belakang-namsan.jpg`
(urutan masuk/tertutup/muncul lagi + jet
Gwangbokjeol), `preview-v4.0.41-meteor-sparkle.jpg`
(+GIF sequence).
Verifikasi: tes 876/0 (jalan otomatis di awal
build, termasuk koreksi z-order pesawat di belakang
Namsan), aset 134/134 cocok (262.550.567 byte,
tidak berubah — aset vektor/detail yang sudah ada,
bukan rendering model). APK v4.0.41 dibuat atas
perintah + persetujuan build eksplisit Wahyu:
263.341.635 byte, SHA256
db75790bca8e871de541d470a777cc66eba1267b2348048f9247eabde237b547,
package berdampingan .test 172/4.0.41, label tanpa
Tes/Test, sertifikat sama 6a0b7b6d…553f menimpa
v4.0.40, v4.0.11 berdampingan tidak disentuh.
Commit/push GitHub tidak dibuat.

## v4.0.40 — Ranting dalam, awan klasifikasi Korea, musim/JAL Mercusuar, anti-tempelan (APK dibuat atas perintah Wahyu)

Wahyu: ranting kiri atas diperdalam vektornya (gambar
ranting gundul), awan klasifikasi dimasukkan interaktif
di Korea, Mercusuar masih terdeteksi musim dua negara +
ada JAL + scene dingin/semi/gugur, dan semua yang masih
kaya tempelan/bertumpuk diperbaiki. Perbaikan: (1)
ranting anak rekursif 3 tingkat makin tipis bercabang
dua tidak simetris + kuncup ujung + lapisan belakang
gelap berkedalaman + mata kayu/lentisel, area hinggap
magpie tetap kosong, satu pivot goyang pelan yang sama.
(2) Awan Korea satu sistem klasifikasi vektor interaktif:
cirrus, cirrocumulus, cirrostratus, altocumulus,
altostratus, stratocumulus, cumulus, stratus,
cumulonimbus (landasan+tirai hujan), nimbus; bobot dari
lapisan awan asli tinggi/menengah/rendah + cuaca +
hujan/badai/kabut + kelembapan, hanyut angin asli per
ketinggian, warna elevasi matahari. (3) Mercusuar selalu
tropis Indonesia hujan Nov-Apr/kemarau Mei-Okt walau HP
di Korea; chip musim dinormalkan per scene; daun
semi/gugur beterbangan di Mercusuar dibuang; callsign
simulasi Mercusuar GIA/LNI/CTV dan callsign live negara
lain (JAL/KAL) tidak tampil di scene yang salah. (4)
Anti-tempelan/bertumpuk: plate awan detail437 tidak
digambar di Korea lagi, pita generik Korea jadi alas
tipis saja, plate detail Korea/Jepang ditipiskan
(mid 72->54, fg 84->64, bulan 40->30) + landmark
di-clipOut. Versi naik 171/4.0.40.
Preview: `preview-v4.0.40-ranting-awan-mercusuar.jpg`.
Audit semua sebelum build: tes 871/0, aset 134/134
(262.550.567 byte), manifest komponen lengkap,
widget tanpa <View> polos, sisa model/Picture/super
wallpaper nol; penjaga versi build diperbaiki
170->171. APK v4.0.40 dibuat atas perintah +
persetujuan build eksplisit Wahyu; commit/push
GitHub tidak dibuat. Bukti crash/dim/flicker di HP
menunggu instalasi Wahyu.

## v4.0.39 — Bug Mercusuar screenshot + ranting/gunung/aset bulanan (tahap preview, APK belum dibuat)

Wahyu mengirim screenshot Mercusuar v4.0.37 senja: scene
terlihat wash tembus, bunga menimpa tebing/laut, badan
mercusuar dan rumah tertutup tekstur, laut pita ungu
datar. Akarnya plate detail437 bertumpuk (dry+dusk+fg)
alpha 116-202 digambar di atas Mercusuar vektor tanpa
clip. Perbaikan: alpha plate dipotong sekitar sepertiga
(Korea/Jepang mid 168->72, fg 188->84; Mercusuar mid
178->58, fg 192->76, rim 116->38, glow 146->64), plate
Mercusuar hanya di daratan/foreground y>=0,60 layar dan
badan mercusuar+rumah di-clipOut supaya landmark tegas,
laut senja tidak lagi ungu datar (0xFF8A7E9E ->
0xFF5E7E9E). Ranting pojok kiri atas dipelankan lagi
(amplitudo maks 1,5 -> 0,75 derajat, periode 13,5-9,5
-> 17-12 detik; magpie tetap satu pivot). Tekstur/
siluet gunung Korea diperkuat (faset 34/38 -> 54/60,
vegetasi 700/950/1250 -> 1100/1500/1900 tajuk, alpha
naik, tanpa border line). Aset dimaksimalkan yang
benar kepakai: 36 plate aksen bulanan fenologi
Korea/Jepang + flamboyan Mercusuar 2160x4800 lossless
(alpha rendah 40-42, decode tetap maks 640px anti-OOM),
total aset 134 entri 262.550.567 byte; sisa menuju
1 GB sengaja tidak diisi padding/upscale kosong karena
tidak menambah visual dan hanya memperbesar unduhan/
risiko crash. Versi naik 170/4.0.39. Compile semua
Java platform-35 lolos; tes 867 pemeriksaan 0 gagal
(termasuk perbaikan error compile tes gradasi v4.0.38).
Preview: `preview-v4.0.39-mercusuar-bug.jpg`.
APK/ZIP/commit/push belum dibuat, menunggu penilaian
Wahyu.

## v4.0.38 — Gradasi langit halus (tahap preview, APK belum dibuat)

Wahyu mengirim video v4.0.37: gradasi langit terlihat
bertingkat/pita horizontal, paling jelas langit kelabu
mendung/berkabut dan teal cerah Korea. Akarnya
bertumpuk: (1) gradasi utama cuma 5 stop interpolasi
garis lurus — kemiringan warna patah di tiap stop dan
warna datar (CLAMP) di bawah stop terakhir 0,82 layar;
(2) overlay zenith/kabut/mendung/wash masing-masing
3-5 stop berprofil patah bertepi horizontal; (3)
Paint.DITHER_FLAG tidak berpengaruh di hardware
canvas, jadi banding 8-bit tidak terpecah; (4) plate
awan detail437 + 5 pita wisp terlalu pekat terbaca
strata di atas gradasi. Perbaikan: gradasi langit
disampel 33 stop kubik monoton Fritsch-Carlson
(turunan kontinu, tanpa overshoot, warna diteruskan
sesudah stop terakhir bukan datar), langit Mercusuar
25 stop kubik yang sama, profil alpha overlay
smoothstep 17 stop (zenith/mendung/kabut lonceng/
wash), lapisan deband noise statis +-1 LSB di atas
langit, alpha plate awan dan pita wisp diturunkan
sekitar sepertiga, peak pita kabut 86 -> 56. Versi
naik 169/4.0.38 supaya nanti menimpa v4.0.37. Compile
semua Java platform-35 lolos; tes gradasi kubik +
profil alpha ditambah (belum dijalankan, tahap
preview). Preview perbandingan lama/baru:
`preview-v4.0.38-gradasi-langit.jpg`. APK/ZIP/commit/
push belum dibuat, menunggu penilaian Wahyu.

## v4.0.37 — Audit crash v4.0.36 + aset maksimal (APK dibuat atas perintah Wahyu)

Wahyu memasang v4.0.36 dan melaporkan aplikasi tidak
bisa dibuka (crash). Audit statis: ini BUKAN crash
v4.0.32 terulang — manifest biner APK v4.0.36 identik
v4.0.33 selain versi, dex valid (checksum/signature
cocok), `MainActivity` dan semua komponen ada di dex,
isi APK hanya beda dex + manifest + tanda tangan +
aset `merc433/` yang memang dibuang, dan MainActivity
hanya beda teks versi dari v4.0.33 yang bisa dibuka.
Semua jalur gambar (pratinjau panel, wallpaper, tick)
sudah tertangkap try/catch, jadi crash saat dibuka
kemungkinan besar jalur native yang tidak tertangkap
Java atau jalur buka aplikasi tanpa pengaman.
Tersangka utama: cache `Picture` statis Mercusuar
(`beginRecording`/`drawPicture` ke canvas hardware)
yang belum pernah terbukti jalan di HP Wahyu — v4.0.32
crash manifest sebelum scene vektor prompt-detail
sempat tampil, v4.0.33 memakai aset gambar model.
Perbaikan v4.0.37 tahap preview: (1) cache Picture
Mercusuar dibuang total, bagian statis (tebing, rumput,
mercusuar, cottage) digambar langsung tiap frame
seperti scene lain; (2) `fill432` tidak lagi return
sebelum menyetel Paint (Paint basi ikut menggambar
path berikutnya); (3) `updateInfo()` yang dipanggil
langsung dari onCreate + callback refresh kini
berpengaman try/catch, begitu juga
`LiveScheduler.schedule` di onCreate/onResume.
Versi naik 168/4.0.37 supaya nanti menimpa v4.0.36
yang crash. Catatan jujur: penyebab pasti belum
terbukti tanpa logcat/screenshot crash dari HP Wahyu;
APK v4.0.37 dibuat atas perintah + persetujuan build
eksplisit Wahyu (tes 865/0); bukti HP menunggu
instalasi Wahyu. Preview:
`preview-v4.0.37-audit-crash.jpg`.

Aset dimaksimalkan atas izin Wahyu (boleh sampai
200 MB): ditambah **52 plate detail transparan
2160x4800 WebP lossless** di `assets/detail437/`
(87.723.140 byte), sehingga total aset menjadi
**168.936.535 byte / 98 entri manifest**. Plate-nya
bukan padding, bukan upscale kosong, dan bukan gambar
model pengganti scene: Korea/Jepang punya detail
mid+foreground empat musim plus hujan/salju/kabut/
fajar dan glow malam; Mercusuar punya kering/basah/
badai plus fajar/senja/malam dan glow; langit punya
kumulus/cirrus/badai/fajar/senja/malam. Semua benar
dirender `SceneRenderer.drawSceneDetail437`/
`drawCloudDetail437` dengan alpha mengikuti musim,
cuaca, waktu, dan angin asli, tint cahaya yang sama
dengan lanskap, sway kecil berlawanan mid/foreground,
dan zona bersih di jalur Korea, torii Jepang, serta
mercusuar/cottage. Elemen interaktif vektor/data asli
(sorot, bendera, windsock, perahu, asap, lampu,
magpie, pesawat, hari libur) tetap hidup. Cache plate
dibatasi 8 bitmap hasil sampling layar dan dilepas
saat trim/bucket berubah, jadi file besar tidak
berarti bitmap 2160x4800 mentah tertahan di memori.
Sisa ruang ke 200 MB sengaja tidak dihabiskan dengan
padding karena tidak menambah visual dan hanya
menambah risiko decode/memori. Generator:
`generate-detail437.py`; preview:
`preview-v4.0.37-aset-maksimal.jpg`.

Audit aset+crash lanjutan (preview): aset 98/98 cocok
manifest (168.936.535 byte), tetapi 64 plate 2160x4800
berbahaya di memori: cache detail lama 8 bitmap selebar
layar (79 MiB di 1080px) dan plate per frame bisa
11-17 (>cache: recycle tengah frame + decode ulang =
thrash/OOM/native crash), prewarm staging sampai 72 MiB,
ditambah cache lain dan dua renderer satu proses.
Diperbaiki: detail decode maks 640px (3,5 MiB/plate,
cache 12), hanya plate cuaca/rim waktu terkuat per
frame, evict tanpa recycle (aman display list GPU),
prewarm scene aktif saja cap 24-40 MiB, sprite cap
24 MiB, landscape/lamp cache 1. Crash v4.0.36 sendiri
terjadi sebelum detail437 ada, jadi bukan disebabkan
aset baru ini; bukti HP tetap menunggu APK atas
perintah Wahyu. Preview: `preview-v4.0.37-audit-aset-crash.jpg`.
Commit/push GitHub tetap belum dibuat.

## v4.0.36 — Meteor komet, cirrus halus, lampion Tahun Baru dibuang

Wahyu minta meteor seperti gambar kometnya, cirrus
diperhalus, dan bertanya kenapa Tahun Baru ada lampion.
v4.0.36 (APK dibuat atas perintah Wahyu, menimpa v4.0.33 terpasang; v4.0.34 Mercusuar kembali vektor + v4.0.35 cirrus/ranting/gunung ikut di dalamnya): (1) Meteor
didesain ulang jadi komet besar meluncur diagonal curam:
kepala terang berpijar feather, ekor panjang menirus
berlapis magenta-biru-cyan-putih, percik di sepanjang
ekor, pecahan kecil berkepala merah memisah di tengah
lintasan (`LiveLogic.meteorDurationMs436`/
`meteorCometScale436`/`meteorFragment436`). Tetap
interaktif asli: hanya malam cukup cerah, paling
besar+sering saat puncak hujan meteor asli (Perseid
12 Agu, Geminid 14 Des, dst), malam biasa sesekali
dan lebih kecil. (2) Cirrus diperhalus lagi: faktor
maks 0,4 -> 0,22, memudar lebih awal, digambar 5 lapis
sapuan feather makin lebar+transparan, bukan garis.
(3) Lampion Tahun Baru dibuang total: dahan sakura dan
jalur LowerPier tidak lagi berlampion di Malam/Tahun
Baru (termasuk jendela H-1/H+1), cukup drone countdown
+ hanabi; lampu jalur tetap menyala, lampion Seollal/
Buddha/Chuseok/Daeboreum/Dongji tidak berubah.
Preview: `preview-v4.0.36-meteor-cirrus-tahunbaru.jpg`
+ `preview-v4.0.36-meteor.gif`.

## v4.0.35 — Garis cirrus, ranting, siluet gunung Korea

Dari video HP Wahyu (v4.0.33 terpasang): garis-garis di
atas Namsan, ranting pojok kiri atas goyang kencang,
siluet gunung kurang tegas. v4.0.35 tahap preview (APK
belum dibuat): (1) Garis itu helai cirrus putih lapisan
awan tinggi yang tetap terang saat berawan/hujan/salju —
sekarang memudar hilang mengikuti tutupan awan +
presipitasi (`LiveLogic.cirrusStreak435`, maks 0,4),
lebih tipis, warna menyatu langit; cerah tinggal helai
sangat tipis. (2) Ayunan ranting dipotong separuh
(amplitudo 0,52+1,85 -> 0,24+1,02 derajat, batas 2,6 ->
1,5) dan diperlambat (periode 11-6,5 -> 13,5-9,5 detik);
anchor magpie tetap satu pivot yang sama. (3) Siluet
gunung dipertegas tanpa border line: tangga nilai antar
lapisan diperlebar (palet lebih dalam/jenuh), punggungan
tidak dicuci putih, faset lebih tegas, pita punggungan
bersih lebih lebar, kabut gunung ditipiskan supaya tidak
menenggelamkan siluet. Lima puncak kubah membulat dan
apartemen di depan gunung tidak berubah.

## v4.0.34 — Mercusuar kembali vektor (model dibuang)

Wahyu memasang v4.0.33 aset gambar model dan menolaknya:
"jelek kembalikan ke sebelum ini", kurang interaktif,
matahari nabrak gunung, awan tidak hilang. v4.0.34 tahap
preview (APK belum dibuat): lapisan gambar model
`assets/merc433/` + `drawMercusuar433` + tint-nya dibuang
total, scene Mercusuar kembali vektor prompt-detail
v4.0.32 yang interaktif penuh (sorot menyapu, bendera/
windsock angin asli, perahu, buih, asap, motif 21 hari
libur, Nyepi padam). Dua cacat yang ia sebut diperbaiki
di vektornya: (1) awan mengikuti tutupan awan asli
(`LiveLogic.mercCloud434`) — cerah kode 0/1 awan hilang,
berawan sebagian sebagian, mendung penuh — dan bank
awan benar-benar hanyut searah angin keluar layar lalu
masuk lagi dari sisi lain (dulu selalu 4-6 bank penuh,
drift cuma osilasi). (2) Matahari tidak nabrak gunung:
cakram memudar sebelum siluet bukit jauh
(`LiveLogic.mercSunDisc434`), pijar lembutnya digambar
menyatu di atas bukit, pantulan pita di laut tetap.
Perbaikan crash v4.0.32 di bawah tetap dipertahankan.

Koreksi 2026-12-19: (1) kanan bawah rumah-pulau kini menyatu ke tepi
kanan layar — strip rumput/tebing `island.png` diperpanjang cermin
tekstur di bawah rumah (hasil model terpotong+fade sebelum tepi) dan
lapisan digeser kanan (tepi kanan 1,02w). (2) Crash v4.0.32
diperbaiki: APK v4.0.32 mental saat dibuka karena manifest salinan
build mengganti package jadi `.test` sedangkan nama komponen relatif
`.MainActivity` ikut jadi `id.wahyu.sailfishwallpaper.test.MainActivity`
yang tidak ada di dex (ClassNotFound). Semua 14 nama komponen di
`AndroidManifest.xml` kini ditulis lengkap `id.wahyu.sailfishwallpaper.*`
dan `build-apk.sh` menggagalkan build bila launchable activity bukan
kelas asli atau ada nama komponen relatif.

## Versi terakhir

| Hal | Nilai |
|---|---|
| Versi | **v4.0.56** (split Korea/Mercusuar, magpie satu model, kotak malam ditutup; APK dibuat atas perintah Wahyu; sinkron GitHub+Drive 2026-12-19) |
| APK v4.0.45 | `Living-Geographic-Ambience-v4.0.45.apk` 968.284.257 byte, SHA256 `03bbdf980e0004592acb919bced9dd62fb2b0a1966f4923af3cd2008d8b641ca`, package berdampingan `id.wahyu.sailfishwallpaper.test` 176/4.0.45, label "Living Geographic Ambience" tanpa kata Tes/Test, sertifikat sama `6a0b7b6d…553f` menimpa instalasi v4.0.44, v4.0.11 lama berdampingan tidak disentuh; aset 523/523 (967.391.171 byte), tes 891/0 |
| APK v4.0.44 | `Living-Geographic-Ambience-v4.0.44.apk` 325.326.434 byte, SHA256 `f3c8e8983edd79c385752d0fcb78b896e28147fe191366873d84dc8b91fe475e`, package berdampingan `id.wahyu.sailfishwallpaper.test` 175/4.0.44, label "Living Geographic Ambience" tanpa kata Tes/Test, sertifikat sama `6a0b7b6d…553f` menimpa instalasi v4.0.43, v4.0.11 lama berdampingan tidak disentuh; aset 183/183 (324.518.599 byte), tes 885/0 |
| APK v4.0.43 | `Living-Geographic-Ambience-v4.0.43.apk` 325.326.434 byte, SHA256 `ef844a854a94cc7798e71d66f5a7b3174b06a2e8a1ec4ef9e608483c4068977c`, package berdampingan `id.wahyu.sailfishwallpaper.test` 174/4.0.43, label "Living Geographic Ambience" tanpa kata Tes/Test, sertifikat sama `6a0b7b6d…553f` menimpa instalasi v4.0.41, v4.0.11 lama berdampingan tidak disentuh; aset 183/183 (324.518.599 byte), tes 884/0 |
| APK v4.0.41 | `Living-Geographic-Ambience-v4.0.41.apk` 263.341.635 byte, SHA256 `db75790bca8e871de541d470a777cc66eba1267b2348048f9247eabde237b547`, package berdampingan `id.wahyu.sailfishwallpaper.test` 172/4.0.41, label "Living Geographic Ambience" tanpa kata Tes/Test, sertifikat sama `6a0b7b6d…553f` menimpa instalasi v4.0.40, v4.0.11 lama berdampingan tidak disentuh; aset 134/134 (262.550.567 byte), tes 876/0 |
| APK v4.0.40 | `Living-Geographic-Ambience-v4.0.40.apk` 263.333.443 byte, SHA256 `372246edef1e19101ffa158ebad91b67f5ce5be95da0542ad5bdf7620e67bad1`, package berdampingan `id.wahyu.sailfishwallpaper.test` 171/4.0.40, label "Living Geographic Ambience" tanpa kata Tes/Test, sertifikat sama `6a0b7b6d…553f` menimpa instalasi v4.0.37, v4.0.11 lama berdampingan tidak disentuh; aset 134/134 (262.550.567 byte), tes 871/0 |
| APK v4.0.37 | `Living-Geographic-Ambience-v4.0.37.apk` 169.699.898 byte, SHA256 `63775e35ddbc78fd64facef2ba8bcc73d47d51b09fccb9bd3c6aa93df37426c1`, package berdampingan `id.wahyu.sailfishwallpaper.test` 168/4.0.37, label "Living Geographic Ambience" tanpa kata Tes/Test, sertifikat sama `6a0b7b6d…553f` menimpa instalasi v4.0.36/v4.0.33, v4.0.11 lama berdampingan tidak disentuh; aset 98/98 (168.936.535 byte), tes 865/0 |
| APK v4.0.36 | `Living-Geographic-Ambience-v4.0.36.apk` 81.963.368 byte, SHA256 `04ab97d81f0b7a4792517c44f3e42a2237ab6a519441146d205e2e07c11a6b7d`, package berdampingan `id.wahyu.sailfishwallpaper.test` 167/4.0.36 — **crash saat dibuka di HP Wahyu**, jangan dipakai; perbaikan di v4.0.37 |
| APK v4.0.33 | `Living-Geographic-Ambience-v4.0.33.apk` 83.319.418 byte, SHA256 `7d776b3f70cea029736034e6237014d9614c9800ceb82a6b689db1ea518235a1`, package berdampingan `id.wahyu.sailfishwallpaper.test` 164/4.0.33, label "Living Geographic Ambience" tanpa kata Tes/Test, sertifikat sama `6a0b7b6d…553f` menimpa instalasi v4.0.32, v4.0.11 lama berdampingan tidak disentuh; launchable activity `id.wahyu.sailfishwallpaper.MainActivity` (crash v4.0.32 diperbaiki) |
| APK v4.0.32 | `Living-Geographic-Ambience-v4.0.32.apk` 81.959.272 byte, SHA256 `4f25d0c3fd62b8a37bbc34ee1430d1a18db750f7881469c9c0c4d45caee1fc5e`, package berdampingan `id.wahyu.sailfishwallpaper.test` 163/4.0.32, label "Living Geographic Ambience" tanpa kata Tes/Test, sertifikat sama `6a0b7b6d…553f` menimpa instalasi v4.0.31, v4.0.11 lama berdampingan tidak disentuh |
| versionCode | **188** |
| versionName | **4.0.56** |
| APK v4.0.31 | `Living-Geographic-Ambience-v4.0.31.apk` 81.942.888 byte, SHA256 `be1f487b24ccf5e60ed7d1e1c3d8acc7518350c504c218721e066946a94fde69`, package berdampingan `id.wahyu.sailfishwallpaper.test` 162/4.0.31, label "Living Geographic Ambience" tanpa kata Tes/Test, sertifikat sama `6a0b7b6d…553f` menimpa instalasi sebelumnya, v4.0.11 lama berdampingan tidak disentuh |
| APK v4.0.30 | `Living-Geographic-Ambience-v4.0.30.apk` 81.926.504 byte. SHA256 `67f297f62175dbd0c70b9d8e7cc7a8537d1be71d70d93bc803c4e31f32ee76fb`. package berdampingan `id.wahyu.sailfishwallpaper.test` 161/4.0.30. label "Living Geographic Ambience" tanpa kata Tes/Test. sertifikat sama `6a0b7b6d…553f` menimpa instalasi sebelumnya. v4.0.11 lama berdampingan tidak disentuh |
| APK v4.0.29 | `Living-Geographic-Ambience-v4.0.29.apk` 81.922.408 byte, SHA256 `21b58efd4b9abf4469de8d45d6ae27ff75c402733b905f896731e956993ed661`, package berdampingan `id.wahyu.sailfishwallpaper.test` 160/4.0.29, label "Living Geographic Ambience" tanpa kata Tes/Test, sertifikat sama `6a0b7b6d…553f` menimpa instalasi sebelumnya, v4.0.11 lama berdampingan tidak disentuh |
| APK v4.0.28 | `Sailfish-Live-Wallpaper-v4.0.28.apk` 81.953.174 byte, SHA256 `0e7f7da324f175d83260bc2668c3cc6d97d3bd011762991d21b8da548c34e54f`, package berdampingan `id.wahyu.sailfishwallpaper.test` 159/4.0.28, label "Sailfish Live Wallpaper" tanpa kata Tes/Test, sertifikat sama `6a0b7b6d…553f` menimpa instalasi sebelumnya, v4.0.11 lama berdampingan tidak disentuh |
| APK v4.0.27 | `Sailfish-Live-Wallpaper-v4.0.27.apk` 81.936.790 byte, SHA256 `7394fd043857518bf907489de5444b61d727e8387b8d6f6a675e6c12c224966e`, package berdampingan `id.wahyu.sailfishwallpaper.test` 158/4.0.27, label "Sailfish Live Wallpaper" tanpa kata Tes/Test, sertifikat sama `6a0b7b6d…553f` menimpa instalasi sebelumnya, v4.0.11 lama berdampingan tidak disentuh |
| APK v4.0.26 | `Sailfish-Live-Wallpaper-v4.0.26.apk` 81.928.598 byte, SHA256 `bab8471ce7c1d954d8daaf7f3995e7fbaa4c3dd5feb4649139f1508b632e7682`, package berdampingan `id.wahyu.sailfishwallpaper.test` 157/4.0.26, label "Sailfish Live Wallpaper" tanpa kata Tes/Test, sertifikat sama `6a0b7b6d…553f` menimpa instalasi sebelumnya, v4.0.11 lama berdampingan tidak disentuh |
| APK v4.0.25 | `Sailfish-Live-Wallpaper-v4.0.25.apk` 81.936.790 byte, SHA256 `cb6593f4de438d6df210bfde51b67d0b3660834b819859cf2508f6b08576dbfc`, package berdampingan `id.wahyu.sailfishwallpaper.test` 156/4.0.25, label "Sailfish Live Wallpaper" tanpa kata Tes/Test, sertifikat sama `6a0b7b6d…553f` menimpa instalasi sebelumnya, v4.0.11 lama berdampingan tidak disentuh |
| APK v4.0.24 | `Sailfish-Live-Wallpaper-v4.0.24.apk` 81.916.310 byte, SHA256 `bb0e58f440b39af38a27294c7b47ae737f3ea4ce0112b72e45cdf3ef47c81698`, package berdampingan `id.wahyu.sailfishwallpaper.test` 155/4.0.24, label "Sailfish Live Wallpaper" tanpa kata Tes/Test, sertifikat sama `6a0b7b6d…553f` menimpa instalasi sebelumnya, v4.0.11 lama berdampingan tidak disentuh |
| APK v4.0.23 | `Sailfish-Live-Wallpaper-v4.0.23.apk` 81.932.694 byte, SHA256 `8e0c1c20d6d29c36804d8e51f825048ecdac0f39cca5c213665e40a11bc5b748`, package berdampingan `id.wahyu.sailfishwallpaper.test` 154/4.0.23, label "Sailfish Live Wallpaper" tanpa kata Tes/Test, sertifikat sama `6a0b7b6d…553f` menimpa instalasi sebelumnya, v4.0.11 lama berdampingan tidak disentuh |
| APK v4.0.22 | `Sailfish-Live-Wallpaper-v4.0.22.apk` 81.899.926 byte, SHA256 `b5243d7a32bfae645e1092c50dedc9f4de08f4c715fed9281f0c5c259ed2b202`, package berdampingan `id.wahyu.sailfishwallpaper.test` 153/4.0.22, label "Sailfish Live Wallpaper" tanpa kata Tes/Test, sertifikat sama `6a0b7b6d…553f` menimpa instalasi sebelumnya, v4.0.11 lama berdampingan tidak disentuh |
| Package | `id.wahyu.sailfishwallpaper` (final); build berdampingan internal tetap `id.wahyu.sailfishwallpaper.test` supaya menimpa instalasi sebelumnya dan v4.0.11 tidak disentuh — nama file APK berikutnya `Living-Geographic-Ambience-v4.0.33.apk` dan label aplikasi TANPA kata Tes/Test |
| Platform | Android, Java murni + Canvas, minSdk 26, targetSdk 34 |
| Uji otomatis | **874 pemeriksaan, 0 gagal** pada v4.0.56; aset **361/361 cocok manifest** (192.525.048 byte) |
| ZIP/APK v4.0.21 | APK tes `id.wahyu.sailfishwallpaper.test` 152/4.0.21-test, menimpa APK tes sebelumnya, v4.0.11 lama berdampingan tidak disentuh |
| APK tes v4.0.21 | 81.875.350 byte. SHA256 `872d87341e8b40baf690212886cb2e019c160d683b9896b09dfc6bb7cb3c0f17`, sertifikat tes sama `6a0b7b6d…553f` |
| ZIP v4.0.11 | 80.455.049 byte. SHA256 `6529c660daa5be7527f5de86b4498b7b257e9366b5937b1472b656b814ba56c8` |
| APK v4.0.11 | 81.625.413 byte. SHA256 `13baa9d4c1e0b13fa53a927acb669085a5c64f0be138cd5ee7c9276d2c6293e4` |

ZIP v4.0.21 atas perintah Wahyu berisi APK tes + gambar preview +
README ini + `SHA256SUMS.txt`, tetapi APK tes v4.0.21 CRASH saat
dibuka di HP Wahyu (lihat v4.0.22). Final package asli tetap
ditahan sampai Wahyu eksplisit meminta final.

## Perubahan per versi (ditambah / diperbaiki / dibuang)

### v4.0.32 (163) — Mercusuar halus, rumah kampung Upin Ipin, chip Indonesia

- Koreksi Wahyu: desain Mercusuar v4.0.31 dinilai
  jelek/kaku sesudah dicoba di HP. Scene Mercusuar
  DESAIN ULANG HALUS TIDAK KAKU: semua bentuk utama
  kurva Bezier membulat, gradasi lembut, bayang kontak
  lunak, satu tanjung garis pantai melengkung, bukit
  jauh membulat, laut toska gradasi, perahu jukung
  layar bob+heel angin, pokok kelapa melambai, pohon
  waru tajuk gumpalan, setapak batu melengkung,
  mercusuar badan meruncing pita melengkung + kubah
  membulat + sorot dua berkas lembut berputar.
  Bitmap lama dan desain kaku v4.0.31 tidak digambar
  lagi di scene Mercusuar (aset tetap manifest 46/46);
  fungsi lama drawSuperLighthouse361/
  drawDetailLighthouse365/drawHolidayLighthouse421
  dibuang dari kode.
- RUMAH mengikuti referensi gambar Wahyu (rumah
  Opah Upin Ipin), digambar vektor menyatu tanah/
  cahaya scene, BUKAN tempel gambar: dinding papan
  HORIZONTAL hijau, atap seng pelana besar abu-abu
  gelombang vertikal + bubungan + penunjuk angin
  berputar ikut angin, serambi depan atap segitiga
  rangka + awning bergelombang, tingkap kuning-hijau
  dua daun + lubang angin, baluster bubut, tangga
  beton dinding pipi, semak bunga menumpang fondasi,
  pasu, jalan tanah tangga menyambung setapak
  mercusuar, bayang rumah ikut arah matahari, ayam
  kampung mematuk. Mercusuar interaktif: sorot dua
  berkas berputar + pantulan berkilau di laut saat
  menyapu, camar mengelilingi lentera mengepak
  (menjauh hujan lebat), bendera ikut angin asli,
  jendela tangga menyala malam. LAMPU TEPLOK di meja teras
  + PETROMAKS gantung tiang teras tetap, menyala
  senja/malam ikut angin (kedip teruji), siang padam
  bendanya terlihat, NYEPI semua lampu buatan padam
  termasuk teplok/petromaks/jendela dan sorot
  mercusuar redup sangat lembut.
- CHIP HARI BESAR INDONESIA di panel (sebelumnya
  belum ada): baris "Hari besar Indonesia
  (Mercusuar)" 21 chip + Asli di kelompok hari besar
  yang sama dengan Korea/Jepang. Memilih chip
  menyesuaikan scene Mercusuar, musim hujan/kemarau
  tropis, bulan, jam khas, angin, cuaca+suhu hangat,
  fase bulan khas otomatis (preset LiveLogic
  ID:...); chip Asli memulihkan snapshot sebelumnya;
  ganti negara membersihkan chip Indonesia. Motif
  hidup di tiang setapak halaman rumah ke mercusuar:
  lampion Ramadan/takbiran/Idul Fitri/Idul Adha/
  Tahun Baru Islam/Maulid/Isra Miraj, lampion merah
  Imlek, lampion lembut + lentera teratai di laut
  Waisak, lampion merah muda Kartini, barisan Merah
  Putih Kemerdekaan/Pancasila/Buruh/Sumpah Pemuda,
  setengah tiang Hari Pahlawan (termasuk tiang utama
  mercusuar), cemara lampu hangat Natal, kembang api
  malam terbatas takbiran/Imlek/17 Agustus/tahun
  baru, Wafat/Kenaikan tenang tanpa ornamen. Kalender
  Indonesia kini juga resolver resmi scene Mercusuar
  (panel/widget/badge menyebut hari yang sama),
  peringatan maritim di bawahnya, anti bocor KR/JP.
- Koreksi Wahyu berikutnya "masih kurang halus
  semuanya": SEMUA bidang Mercusuar+rumah
  dihaluskan lagi — palet desaturasi + kabut
  atmosfer, tepi gumpalan (tajuk/semak/karang/
  halaman) difeather tiga lapis alpha, semua
  kotak/oval/bukit/layar perahu/dinding bergradasi
  terang-atas teduh-bawah (bukan isian datar),
  laut+tanah gradasi empat stop, garis papan/
  gelombang seng/pagar/pasir/buih dilembutkan,
  kabut horizon + wash atmosfer menyatukan scene.
- Koreksi Wahyu berikutnya: Mercusuar DIHAPUS dan
  DESAIN ULANG dari 9 gambar inspirasi lukisan senja
  yang ia kirim (ditelaah satu-satu): langit hangat
  jenuh ungu-oranye saat matahari rendah + pijar
  konsentris lembut mengelilingi matahari, awan
  pusaran oranye hanyut ikut angin, camar besar
  siluet mengepak, bukit ungu + pinus siluet, laut
  biru dalam berpita gelombang + jalur pantulan
  cahaya matahari/bulan memanjang, perahu lambung
  merah + pantulan di air, dermaga kayu kecil
  menjorok ke laut, mercusuar merah-putih di atas
  karang cokelat membulat bersorot atas + buih ombak
  di kaki, bunga pink besar foreground, dahan siluet
  membingkai pojok kiri atas. Palet tidak lagi
  didesaturasi pucat (hambar). Rumah Upin Ipin,
  teplok+petromaks, motif 21 hari libur, chip
  Indonesia, Nyepi lampu padam semua tetap.
- Koreksi Wahyu berikutnya: desain burung MAGPIE
  LAMA dikembalikan — sprite hinggap magpie.png +
  12 frame kepakan terbang magpie-fly-0..11 (crossfade
  fase kontinu) seperti sebelum v4.0.28; magpie
  vektor v4.0.28 dibuang dari kode. Anchor hinggap,
  goyang ranting, flick ekor ikut angin, hop, dan
  tupai minggir tetap sama. Preview:
  `preview-v4.0.32-magpie-lama.jpg`.
- Gerakan magpie lama disempurnakan (sprite tidak
  diganti): hinggap napas + menoleh/flick/mematuk bulu
  sesekali, hop berpindah titik di dahan dengan
  ancang-ancang jongkok, putar badan di udara, dan
  squash saat mendarat; lepas landas jongkok condong
  lalu lintasan Bezier pitch mengikuti arah gerak;
  tempo kepakan kuat saat launch/flare dan meluncur
  di tengah; pulang menukik, flare hidung naik, putar
  badan, lalu settle pantulan teredam. Angin asli
  menggeser lintasan dan menaikkan tempo kepakan.
  Preview: `preview-v4.0.32-magpie-gerak.jpg` +
  `preview-v4.0.32-magpie-gerak.gif`.
- Koreksi Wahyu berikutnya: bentuk GUNUNG KOREA
  diperhalus (aslinya masih agak kaku) — lima puncak
  lapisan jauh kini kubah membulat dua titik datar
  berbahu landai (bukan kerucut runcing), pelana
  lembah dangkal (bukan V dalam), tangen kurva
  punggungan diturunkan, faset cahaya/bayangan
  melengkung mengikuti lereng dengan alpha + blur
  jauh lebih lembut, bidang batuan puncak lebih
  tipis. Lima puncak 일월오봉도 tetap terbaca,
  tertinggi tetap bergeser x0,475, tanpa border,
  apartemen tetap di depan gunung. Preview:
  `preview-v4.0.32-gunung-halus.jpg`.
- Tes 860 pemeriksaan, 0 gagal (+4: 21 preset chip
  Indonesia, preset khas, tier anti bocor, highlight
  chip); compile semua Java platform-35 OK.
- Koreksi Wahyu berikutnya: landscape Mercusuar masih
  aneh, minta seperti scene Korea. Komposisi DESAIN
  ULANG mengikuti bahasa scene Korea: gunung pulau jauh
  tiga lapisan perspektif udara, laut luas, tanjung
  miring bervegetasi berbaris kedalaman, rumah lebih
  kecil menyatu lereng, mercusuar ramping fokus kanan,
  setapak S batu berlampu amber menyusuri lereng,
  pelepah membingkai pojok kiri atas seperti dahan
  sakura Korea, palet harmonis desaturasi, awan
  kumulus lembut. Dibuang: cincin pijar konsentris,
  sapuan oranye penuh, awan oranye kartun, bunga pink
  foreground kartun, pagar halaman, dermaga tempelan.
  Motif hari libur mengikuti tiang setapak S baru.
- Koreksi Wahyu berikutnya: gunung, langit, mercusuar
  sudah ok, tinggal PULAU, RUMAH, VEGETASI, KAPAL
  diperbaiki (yang ok tidak disentuh). Pulau jauh
  asimetris kubah lebar landai tiga lapisan, tanjung
  dekat kiri+kanan celah laut tengah, kaki teduh garis
  air, tajuk hutan scallop mengikuti lereng (bintik
  melayang dibuang), pantulan pulau coretan putus.
  Rumah 3/4 menyatu: lereng atap sisi teduh + lis tepi
  + bayang tepi atap, serambi lebih kecil/tinggi
  supaya pintu+tingkap terbaca, daun jendela terbuka
  kuning-hijau, kaca siang teal berpantulan (malam
  hangat), muka dek papan + tiang dek ke halaman,
  halaman tanah dilembutkan (tidak seperti piring).
  Vegetasi: pohon batang menirus bercabang masuk tajuk
  lobus tidak simetris bawah gelap sorot atas + rumpun
  daun (bintik putih dibuang), kelapa batang segmen
  menirus + anak daun dua sisi pelepah + bayang kontak,
  semak tengah berbaris kedalaman, foreground gundukan
  gelap seperti genangan DIBUANG diganti rumpun rumput
  berkelompok + bunga. Kapal jukung pindah celah laut
  tengah (tidak menempel di atas atap rumah): lambung
  panjang melengkung, cadik menempel, layar tanja krem
  bertepi merah + tali, nelayan siluet, jejak V +
  pantulan putus, lampu malam, bob+heel angin asli.
- Rumah DIBUANG dan DESAIN ULANG lagi atas penilaian
  Wahyu (rumah masih jelek): pondok sederhana seperti
  gambar Wahyu — dinding krem, atap lereng muka cokelat
  hangat bubungan mendatar (rasa rumah Upin Ipin),
  serambi kecil di muka dua tiang, jendela hangat
  berpalang daun hijau, pintu gelap, fondasi batu,
  tangga muka tengah, teplok+petromaks tetap menyala
  senja/malam ikut angin (padam Nyepi). Rumah panggung
  limas + halaman piring + ayam dibuang: atapnya
  mendominasi dan badannya tenggelam. Vegetasi lama
  (pohon lobus bakso) dibuang total diganti ketapang
  payung bertingkat, flamboyan berbunga oranye-merah
  musim kemarau (penanda musim tropis, ikut wet asli),
  pisang daun dayung + jantung ungu, pandan pantai
  roset + buah merah. Tajuk kelapa pojok kiri atas
  DIPERBANYAK: 3 mahkota, 21 pelepah berlapis + anak
  daun rapat + tandan buah, ikut angin.
- Koreksi Wahyu berikutnya (2026-12-19): rumah +
  vegetasi lama DIHAPUS TOTAL dari kode (fungsi
  house432/palm432/ketapang432/flamboyan432/
  banana432/pandan432, setapak S + lampu jalur,
  rumpun foreground lama, kelapa pojok kiri atas —
  grep sisa nol), BUKAN diedit/ditempel lagi.
  Penggantinya persis gambar Wahyu: PONDOK PUTIH
  atap pelana HITAM curam + cerobong, dua jendela
  oranye berpalang, pintu gelap, menempel di kaki
  mercusuar; vegetasinya PADANG ASTER putih berinti
  kuning + titik bunga kuning + rumput olive
  bergoyang angin (makin besar ke foreground),
  tanjung olive ke tebing gelap, buih ombak
  membulat di kaki tanjung. Teplok di bangku kecil
  kiri pintu + petromaks gantung cucuran atap kanan
  pintu tetap hidup ikut angin/gust (kedip teruji),
  menyala senja/malam, padam Nyepi. Gunung, langit,
  matahari, laut, kapal, mercusuar yang sudah ok
  tidak disentuh. Motif hari libur kini di tiang
  padang kiri pondok; cemara Natal pindah padang
  kiri. Preview hari libur lama masih komposisi
  sebelumnya, belum dirender ulang.
- Koreksi Wahyu berikutnya: pondok terlalu mepet
  mercusuar — pondok digeser utuh 13,5% lebar layar
  ke kiri (celah atap ke karang kaki mercusuar
  ~9,5% lebar layar), dua jendela oranye kini
  mengapit pintu di dalam dinding (sebelumnya satu
  jendela keluar dinding tertutup karang), garis
  sirap atap mengikuti lereng atap, teplok kiri
  pintu + petromaks kanan pintu ikut bergeser,
  exclusion padang aster dan tiang motif hari libur
  diselaraskan supaya tidak menabrak pondok.
- Koreksi Wahyu berikutnya: pulau/daratan aneh tidak
  berlapis tidak bertekstur, minta dibikin PLEK
  JIPLEK gambarnya. Komposisi Mercusuar diganti total
  mengikuti gambar itu: langit teal gelap + titik
  oranye, laut datar horizon (pulau gunung jauh +
  perahu jukung besar DIBUANG), kapal kecil jauh di
  horizon kiri/kanan, camar putih besar mengepak,
  mercusuar dua warna oranye atas-putih bawah
  tengah-kanan (pita merah-putih + karang cokelat
  DIBUANG), pondok putih atap hitam menempel kanan
  kaki mercusuar, tanjung olive bertebing gelap
  berlapis strata + coretan tekstur, bunga titik
  oranye/aster putih di padang, buih ombak putih
  membulat berlapis di kaki tebing, aster besar
  foreground bawah. Tetap hidup: sorot berputar,
  teplok+petromaks angin, bendera Merah Putih padang
  kiri (setengah tiang Pahlawan), motif 21 hari libur
  Indonesia di tiang padang kiri, Nyepi lampu padam,
  pantulan matahari/bulan, cuaca/angin asli.
- Wahyu bilang "Nah begitu", lalu minta gunung yang
  sudah dibuat sebelumnya ditambahkan di belakangnya:
  gunung pulau tiga lapis perspektif udara (puncak
  kubah membulat, pelana dangkal, tekstur hutan
  scallop, kabut antar-lapis, tanpa border) kini
  berdiri di horizon di belakang komposisi plek,
  kakinya tertutup laut, pantulan putus-putus di
  bawah horizon, memudar saat kabut/hujan. Komposisi
  plek lain tidak disentuh.
- Koreksi Wahyu berikutnya: pulau kurang bertekstur
  berlapis + tambahkan windsock. Pulau/tanjung kini
  empat strata tebing berbatas gelombang warna beda
  (terpotong siluet) + garis sorot bibir strata, faset
  batu terang/gelap, retakan tegak, coretan sorot/
  teduh + bintik, lumut di batas strata, pita basah
  gelap di kaki tebing; permukaan padang tiga teras
  kontur + petak kering + batu kecil + rumput rapat
  dua nada + bibir tanah cokelat di tepi tebing.
  Windsock oranye-putih baru di padang kiri x0,245
  antara tiang motif dan tiang bendera: kerucut
  berkibar arah angin asli, panjang/tegak mengikuti
  kecepatan+gust asli/simulasi, tenang terkulai,
  badai lurus bergetar; tiang motif hari libur kiri
  digeser menjauh supaya tidak menabrak windsock.
- Koreksi Wahyu berikutnya (bertanda 1-2 + gunung +
  rumah): (1) buih ombak lama DIBUANG (pita putih
  padat + jambul oval + percik oranye + batu gelap)
  didesain ulang jadi renda buih tembus cahaya
  datang-pergi di kaki tebing: sapuan air tipis,
  tepi scallop putus-putus, jari buih menjulur,
  gugus gelembung, kabut percik tertiup angin;
  hidup mengikuti angin+cuaca (tenang tipis pelan,
  badai lebar cepat). (2) Pulau dimundurkan sedikit
  (0,955x + diangkat, aster foreground tetap di
  depan) supaya laut foreground di bawah kaki
  tebing kelihatan. Gunung belakang kiri digedein
  asimetris: puncak utama besar x0,13, lereng kiri
  curam, bahu kanan landai, puncak kanan rendah.
  Rumah pondok diperhalus (atap/gable melengkung,
  sudut membulat, papan dinding samar, fondasi
  batu, bayang kontak lunak) dan dibuat interaktif:
  asap cerobong hanyut angin asli (padam hujan
  deras), tetes hujan dari cucuran, tirai jendela
  bergoyang angin, kilau kaca siang bergerak,
  tanaman gantung berayun, tumpahan cahaya lampu
  berkedip di tanah; teplok+petromaks tetap.
- Koreksi Wahyu berikutnya (foto referensi
  `154255_86_hw2a.jpg`, "kaya gini nih maksudku"):
  (1) Buih ombak didesain ulang lagi mengikuti foto:
  jambul putih TEBAL bergoresan kasar membulat naik
  di kaki tebing (gundukan tak rata berjeda, dasar
  menyatu air, bayang biru-abu + coretan cat kering
  + tepi bintik lepas), percik/bintik oranye-kuning
  tersebar di buih dan air sekitarnya, batu gelap
  kecil menyembul di tengah buih; renda tipis tembus
  sebelumnya dibuang, pita putih padat lama tetap
  tidak kembali. Hidup datang-pergi ikut angin+
  cuaca asli: tenang jambul rendah/tipis, kencang/
  badai lebih tinggi, lebar, percik tertiup angin.
  (2) Tekstur rumah seperti foto: dinding putih
  berbintik grain kasar cat kering, goresan pendek
  dinding, tepi cucuran sedikit kasar, atap hitam
  streak kuas vertikal samar, grain sangat tipis
  juga di badan mercusuar putih/oranye; bentuk rumah
  tetap halus dan interaktif penuh (asap, tetes
  hujan cucuran, tirai, kilau kaca, tanaman gantung,
  teplok+petromaks, padam Nyepi). (3) Lampu badai
  baru: lentera klasik rangka kawat + tabung kaca +
  api kecil + gagang melengkung, tergantung di
  cucuran kanan pondok (teplok kiri pintu dan
  petromaks kanan pintu tetap, ketiganya terbaca
  beda); berayun mengikuti angin asli, api berkedip
  ikut angin, tumpahan cahaya hangat di dinding/
  tanah, menyala senja/malam, padam siang dan padam
  total saat Nyepi.
- Koreksi bertanda Wahyu berikutnya: (1) tekstur
  grain badan mercusuar dikembalikan ke versi
  sebelumnya (badan oranye/putih halus bergradasi,
  tanpa bintik cat kering); (2) rumah juga kembali
  ke versi sebelumnya yang halus (dinding putih
  polos + papan samar, atap hitam garis sirap,
  tanpa grain/goresan/streak foto), tetap interaktif
  penuh. Buih foto, gunung kiri asimetris, pulau
  mundur, windsock, dan lampu badai dipertahankan.
- Koreksi bertanda Wahyu berikutnya: (1) rumah
  DIMUNDURKAN sampai titik tanda kanan (pusat
  x0,755->0,855, diperkecil 0,90x + diangkat
  sedikit rasa lebih jauh) dan TIDAK nempel
  mercusuar lagi — celah atap ke badan mercusuar
  ~0,076 lebar layar (sebelumnya tumpang tindih);
  isi interaktif rumah ikut utuh (asap cerobong
  angin, tetes hujan cucuran, tirai, teplok +
  petromaks + lampu badai, padam Nyepi), bunga
  padang bebas di kaki mercusuar + pondok baru.
  (2) Tiang bendera Merah Putih DITINGGIKAN
  (tinggi 0,106h->0,213h, puncak y0,622->0,515,
  bendera skala 1,4 + finial emas) dan interaktif
  sesuai angin asli: tiang melentur halus searah
  angin+gust (bendera menempel puncak), arah
  kibaran ikut windEast, bentangan + tempo
  gelombang + amplitudo mengikuti kecepatan
  angin+gust (tenang terkulai turun, badai lurus
  berkibar cepat), setengah tiang Hari Pahlawan
  lebih turun. Berlaku juga bendera motif hari
  libur (flag432 yang sama).
- Koreksi Wahyu berikutnya ("mercusuarnya masih
  pakai desain baru, warna rumah banyak bocor keluar
  garis"): (1) tekstur mercusuar benar-benar kembali
  ke versi sebelumnya — badan oranye/putih DATAR
  POLOS, gradasi + pita sorot/teduh samping desain
  baru dibuang total; (2) warna rumah tidak bocor
  lagi — garis sirap dipotong (clip) mengikuti
  siluet atap, garis papan + batu fondasi dipotong
  di dalam dinding/fondasi, gable tidak menyembul
  keluar dinding, pijar/tirai/kilau jendela dipotong
  di bingkai jendela, pijar teplok/petromaks/lampu
  badai diperkecil supaya tetap di dinding/tanah.
- Koreksi Wahyu berikutnya ("desainnya gak simetris",
  "nih ada tekstur shadenya"): (1) TEKSTUR SHADE
  mercusuar dikembalikan — badan silinder terang di
  tengah, teduh simetris di dua tepi kiri-kanan,
  dipotong siluet badan (bukan datar polos, bukan
  grain foto); jendela oval dua-duanya di sumbu
  tengah mercusuar. (2) Rumah dibuat SIMETRIS sumbu
  tengah x0,755: atap titik kiri dicerminkan persis
  ke kanan + shade atap terang tengah teduh tepi,
  gable tengah, cerobong di sumbu bubungan, dua
  jendela sama jarak dari pintu tengah, tirai
  dicerminkan, batu fondasi simetris, teplok kiri
  dan petromaks kanan sama jarak, tanaman gantung
  kiri dan lampu badai kanan sama jarak, shade
  dinding terang tengah teduh dua tepi di dalam
  garis. Rumah tetap interaktif penuh + tidak
  nempel mercusuar.
- Koreksi Wahyu berikutnya ("ini tinggal dipoles
  dikit, cuma versi ini awalnya aku gak suka bawah
  dan gunungnya", "masih banyak kaya tempelan,
  dibuat menyatu ngeblend halus"): desain mercusuar
  + rumah yang sudah cocok DIPERTAHANKAN, hanya
  dipoles — shade badan mercusuar/dinding/atap
  rumah gradasi horizontal mulus (pita vertikal
  dibuang), jahitan oranye/putih berbayang tipis,
  bayang cucuran atap ke dinding, bayang kontak +
  rumpun rumput/bunga menumpang kaki mercusuar,
  pondok, tiang bendera, windsock. Gunung ngeblend:
  punggungan feather, puncak berkabut langit, kaki
  memudar larut ke horizon, kabut lembah antar-
  lapis, garis horizon keras dibuang, kapal
  berpantulan+jejak. Bawah ngeblend: ujung kiri
  tanjung tirus masuk laut, strata tebing + teras
  padang gradasi antar-band, bibir tanah larut +
  rumput menjuntai melewati tepi padang, dasar
  jambul buih larut ke air + jari buih + dasar
  gundukan tak segaris, aster foreground siluet
  rumput bergelombang bergradasi (pita rect keras
  dibuang).
- Preview: `preview-v4.0.32-mercusuar-plek.jpg`
  (pagi/siang/sore/malam) +
  `preview-v4.0.32-mercusuar-plek-crop.jpg` (malam),
  komposit representatif bukan screenshot HP.
- **Mercusuar KONSEP SENJA (Wahyu 2026-12-19: ubah
  semua konsep, hapus desain lama, seperti gambar
  senjanya)**: mercusuar putih ramping kubah+trim
  biru, galeri railing, lentera kuning, jendela
  berpedimen, pintu penjaga, di karang cokelat
  berfaset + rumput, dermaga kayu papan perspektif
  + tiang + tangga turun + pagar, perahu layar
  merah bob+heel angin (berlindung badai), awan
  oranye-mauve berlapis membingkai hanyut angin,
  langit siang biru/senja oranye/malam indigo,
  matahari/bulan posisi asli menyatu langit +
  pantulan di laut, buih percik foreground +
  karang bawah, camar kecil. **Dibuang total dari
  kode**: pondok putih atap hitam, padang aster,
  aster foreground, gunung belakang, mercusuar
  oranye-putih (grep sisa fungsi lama nol).
  Tetap interaktif: sorot berputar (Nyepi redup),
  tiang bendera tinggi melentur + Merah Putih
  angin asli (setengah tiang Hari Pahlawan),
  windsock dermaga kanan, teplok+petromaks+lampu
  badai tergantung pagar dermaga dekat pintu
  (api kedip+miring angin, senja/malam, padam
  Nyepi), motif 21 hari libur Indonesia kini di
  tiang dermaga, cemara Natal di rumput kanan,
  lentera Waisak di laut, chip Indonesia panel.
- Prompt detail Wahyu 2026-12-19 (154360, ganti
  render kasar 154354): scene Mercusuar dirombak
  8 layer — langit lerp pagi/siang/sore/malam,
  matahari/bulan/bintang posisi asli paritas Korea,
  bukit jauh haze + 2 mercusuar kecil, laut +
  foam ribbon halus (confetti dibuang) + perahu
  layar putih-biru bob/heel angin, tebing slate
  berfaset + rumput 3 tone + daisy organik,
  mercusuar putih bawah/merah-terakota atas +
  galeri hitam + kubah lancip hitam + sorot dua
  berkas volumetric berputar malam, cottage putih
  atap abu gelap + asap cerobong ikut angin +
  jendela hangat + teplok/petromaks/lampu badai,
  bendera + windsock merah-putih kiri mercusuar,
  foreground daisy sway angin + kunang-kunang +
  camar. Paint anti-alias/filter/dither, kurva
  Bezier, cache Picture statis per bucket
  (w,h,cahaya,basah,lampu), Choreographer existing,
  event Indonesia satu resolver maks 1 motif,
  Nyepi lampu padam. Konsep senja kubah biru/
  dermaga/perahu merah dibuang. Preview:
  `preview-v4.0.32-mercusuar-prompt.jpg` (4 waktu)
  + `-prompt-crop.jpg` (malam) +
  `-prompt-event.jpg` (event + 2 time-scrub).
- Preview konsep senja (arsip desain dibuang):
  `preview-v4.0.32-mercusuar-senja.jpg`
  (pagi/siang/sore/malam) +
  `preview-v4.0.32-mercusuar-senja-crop.jpg`
  (sore penuh), komposit representatif bukan
  screenshot HP. Preview plek sebelumnya kini
  arsip desain yang sudah dibuang.
- Preview lama: `preview-v4.0.32-mercusuar-korea.jpg`
  (pagi/siang/sore/malam) +
  `preview-v4.0.32-mercusuar-korea-crop.jpg` +
  `preview-v4.0.32-hari-libur-indonesia.jpg` (21 hari
  libur) + `preview-v4.0.32-rumah-panel-chip.jpg`
  (crop rumah malam + panel chip), komposit
  representatif bukan screenshot HP.
- Koreksi total prompt Wahyu berikutnya (cacat
  154366): awan sore+malam ditipiskan/dikurangi
  (bank bawah dibuang saat tipis, alpha+tebal
  turun) supaya langit/bintang tidak tertutup;
  oval bulan penuh duplikat di Mercusuar DIBUANG
  (fase bulan global saja, glow sepusat disc, tanpa
  bercak orphan di samping sabit); pantulan laut
  jadi pita horizontal lebar menyebar (bukan kolom
  vertikal putus-putus), riak dilembutkan; sorot
  malam dua berkas volumetric digambar sesudah
  cache statis, lebih terang + tilt menyapu
  kiri-kanan; foam ribbon ditipiskan ber-celah
  (bukan slab putih); daisy foreground 64->34 dan
  titik bunga rumput 90->48 (bukan confetti);
  cache Picture key kini memuat bucket waktu,
  cuaca, dan event. Preview 4 waktu + malam +
  event/time-scrub kini TANPA label. Matahari/
  bulan tetap gradasi menyatu langit (keputusan
  terkunci), parallax tidak dikembalikan, AGSL
  tidak dipakai (fallback Canvas murni).
- APK/ZIP/commit/push v4.0.32 BELUM dibuat, menunggu
  penilaian Wahyu dan perintah eksplisit buat APK.
  Belum dikerjakan: countdown drone Tahun Baru
  Bahasa Indonesia, drone 17 Agustus.

### v4.0.31 (162) — Mercusuar desain ulang menyatu, super wallpaper dibuang

- SUPER WALLPAPER ala Xiaomi DIBUANG TOTAL atas
  perintah Wahyu (ada bug, tidak jadi dipakai):
  close-up layar kunci, zoom-out buka kunci,
  kedalaman lapisan, veil layar kunci/aman-jam,
  sapuan cahaya, drift kamera, deteksi
  KeyguardManager/USER_PRESENT, tombol simulasi
  panel, logika LiveLogic super*430, dan tesnya
  semua dihapus dari kode. Wallpaper selalu tampil
  lebar penuh seperti sebelum v4.0.30; perbaikan
  widget v4.0.30 tetap dipertahankan.
- Koreksi Wahyu: konsep Mercusuar sebelumnya (bitmap
  lama + rumah ditempel di atasnya) dinilai kaya
  tempelan, DIBUANG TOTAL. Mercusuar DESAIN ULANG
  SEMUA menyatu: SATU komposisi vektor utuh, satu
  daratan tanjung dengan satu garis pantai induk,
  rumah masa kecil dan mercusuar merah-putih berdiri
  di tanah yang sama, setapak S menyambung tangga
  teras rumah ke kaki mercusuar, bayang matahari +
  semak foreground menumpang kaki bangunan. Bitmap
  scene-foreground, gunung/pinus/salju lama, sorot
  satu berkas lama, dan perahu lama tidak digambar
  lagi di scene Mercusuar (aset tetap di manifest
  46/46, tidak dihapus).
- Pesisir tropis hidup satu z-order: pulau jauh
  berlapis aerial perspective, laut gradasi toska
  horizon ke pantai, kilau matahari/bulan hanya di
  laut, riak angin + cincin hujan di laut, perahu
  nelayan jukung layar merah-putih bob+heel ikut
  angin (badai berlindung, lampu malam), pasir basah
  + buih scallop mengikuti garis pantai, karang
  faset, waru/ketapang membulat, kelapa miring
  melambai satu pivot angin, alang-alang foreground,
  kunang-kunang malam lembap, kabut laut wisp
  (cerah kabut nol), musim hujan/kemarau tropis
  kontinu LiveLogic.tropicalWet431. Langit
  matahari/bulan gradasi menyatu langit mesin yang
  sama dengan Korea, cuaca+angin live asli.
- RUMAH MASA KECIL Wahyu di tanah yang sama: dinding
  papan krem + sisi samping, atap genting limas,
  jendela hangat, pintu, TERAS papan bertiang
  menghadap laut dengan bangku kayu. LAMPU TEPLOK di
  meja kecil (api miring tertiup angin, asap tipis)
  dan PETROMAKS menggantung balok teras (kap, kaca,
  kaos lampu putih hangat, tangki, pompa; berayun
  ikut angin), menyala senja/malam, pendaran jatuh
  ke lantai teras; siang padam bendanya terlihat.
  Kedip teruji LiveLogic.oilLampFlicker431.
- Mercusuar: badan meruncing 5 pita merah-putih +
  sisi bayang, fondasi batu tertanam, pintu +
  jendela tangga menyala malam, galeri berailing,
  ruang lentera kaca, atap kerucut, bendera Merah
  Putih berkibar angin asli (terkulai saat tenang),
  sorot DUA berkas berputar berlawanan malam
  (kabut/hujan memendekkan jangkauan).
- Kalender + motif SEMUA hari libur Indonesia:
  resolver satu event LiveLogic.indonesiaHoliday431
  (Masehi tetap, Hijriyah hisab tabular cocok tanggal
  resmi 2025, Wafat/Kenaikan dari computus Paskah,
  Imlek mesin lunisolar, Nyepi bulan baru dekat
  ekuinoks Maret, Waisak purnama Mei; Imlek/Nyepi/
  Waisak/Hijriyah bisa beda +-1 hari dari resmi).
  Motif hidup di tiang setapak rumah ke mercusuar:
  lampion hangat Ramadan/takbiran/Idul Fitri/Idul
  Adha/Tahun Baru Islam/Maulid/Isra Miraj, lampion
  merah Imlek, lampion lembut + lentera teratai di
  laut Waisak, lampion merah muda Kartini, barisan
  Merah Putih Kemerdekaan/Pancasila/Buruh/Sumpah
  Pemuda, setengah tiang Hari Pahlawan, cemara lampu
  hangat Natal di tanah samping setapak, kembang api
  malam terbatas takbiran/Imlek/17 Agustus/tahun
  baru, Wafat/Kenaikan tenang, hari biasa lampu
  pendar temaram. NYEPI: semua lampu buatan padam
  termasuk teplok+petromaks teras, sorot mercusuar
  redup sangat lembut, bintang paling jelas. Hujan
  deras/badai meredupkan motif.
- Tes 845 pemeriksaan, 0 gagal; compile semua Java
  platform-35 OK; aset 46/46 cocok.
- Preview: `preview-v4.0.31-mercusuar-baru.jpg`
  (pagi/siang/sore/malam) +
  `preview-v4.0.31-hari-libur-indonesia.jpg` (21 hari
  libur, waktu pagi/siang/sore/malam dan cuaca
  cerah/mendung/hujan/kabut berganti) +
  `preview-v4.0.31-rumah-crop.jpg` (crop rumah+teras
  malam), komposit representatif bukan screenshot HP.

### v4.0.30 (161)

- SUPER WALLPAPER ala Xiaomi: layar kunci close-up
  1,38x (aset dimaksimalkan, izin Wahyu) fokus menara/gunung kanan-atas + veil gelap
  tipis; buka kunci (USER_PRESENT) zoom-out halus
  1.200 ms ease-out ke home lebar penuh, fokus kembali
  tengah, veil terangkat. Layar mati = kunci lagi
  (bangun berikutnya close-up). Kembali ke layar kunci
  terdeteksi KeyguardManager di visibilitas; OEM tanpa
  USER_PRESENT tetap zoom-out dari visibilitas.
- TANPA parallax sentuh: sentuh tetap dibuang total
  (setTouchEventsEnabled(false), onOffsetsChanged
  diam); gerakan kamera hanya dari buka kunci.
- Satu transform kamera di SceneRenderer.draw()
  (zoom+geser fokus seluruh adegan, dipulihkan
  restoreToCount), logika murni teruji
  LiveLogic.superProgress430/superZoom430/
  superFocus430/superVeilAlpha430. Pratinjau pemilih
  wallpaper selalu home lebar (progres 1).
- DETAIL ala Xiaomi: kedalaman lapisan (ranting+
  magpie latar depan zoom ekstra +18% (lanskap tengah +9%) saat terkunci,
  menyatu di home = zoom-out berlapis 3D), sapuan
  cahaya diagonal melintasi layar di tengah transisi,
  veil gradasi atas aman-jam layar kunci (jam/tanggal
  terbaca), drift kamera hidup sangat pelan saat
  terkunci (periode 24 dtk, 0,4% lebar). Logika murni
  superDepthZoom430/superSweepAlpha430/superSweepX430/
  superLockDrift430/superClockVeil430 teruji.
- Panel: tombol "Super Wallpaper: kunci -> home"
  memutar transisi 1,4 dtk di pratinjau.
- PERBAIKAN WIDGET "Tidak dapat menambahkan widget"
  (screenshot HP Wahyu): 6 layout widget memakai kelas
  <View> polos yang DILARANG RemoteViews; diganti
  TextView kosong (spacer/pembatas sama persis).
  Bitmap langit/sparkline widget dikecilkan
  (360x225 / 360x90) agar aman batas transaksi
  RemoteViews. Penjaga di build-apk.sh gagal cepat
  bila <View> polos kembali ke layout widget.
- Preview: `preview-v4.0.30-super-wallpaper.jpg`
  (komposit representatif 4 tahap, bukan screenshot HP;
  rasa akhir transisi hanya terbukti di HP Wahyu
  sesudah ia menyuruh buat APK).

### v4.0.29 (160)

- NAMA BARU: label aplikasi, wallpaper, dan widget menjadi
  **Living Geographic Ambience** (bukan Sailfish lagi);
  nama file APK
  `Living-Geographic-Ambience-v4.0.29.apk`. Package internal
  tetap `id.wahyu.sailfishwallpaper` (+ berdampingan `.test`)
  supaya menimpa instalasi sebelumnya, data/pengaturan tidak
  hilang, v4.0.11 lama tidak disentuh.
- PANEL didesain ulang: hero nama + pil versi, bingkai
  pratinjau membulat bertepi cahaya, kartu kaca bergradasi
  beraksen garis cahaya, judul kelompok simulasi, chip
  terpilih gradasi teal, tombol/slider/field kaca, bar
  navigasi melayang senada, baris changelog lama di panel
  data live dibuang.
- WIDGET didesain ulang: kartu kaca gradasi, merek kecil di
  atas, jam ringan + tanggal kiri, garis pemisah, tempat/
  cuaca + scene/hari besar kanan (aksen hangat).
- WIDGET SEPULUH VARIAN (permintaan Wahyu: dulu cuma 1):
  Klasik 4x2 (provider lama, widget terpasang tidak
  berubah), Jam Mini 1x1, Suhu Mini 1x1, Jam + Cuaca 2x1,
  Angin 2x1 (kecepatan/arah/hembusan live), Cuaca Detail
  2x2 (lembap/UV/AQI/peluang hujan/jarak pandang),
  Matahari + Bulan 2x2 (terbit/tenggelam + fase), Bar
  Tipis 4x1, Hari Besar 4x2 (hari besar/musim/lanskap),
  Dashboard 4x3 (semua sekaligus). Satu mesin update
  bersama, jam TextClock hidup, data cache live yang sama,
  belum ada data = jujur "memuat"; scheduler mengenali
  varian mana pun; previewLayout untuk pemilih widget
  Android baru. Logika murni kompas/angin/terbit/AQI
  teruji, tes 731/0 (+13).
- WIDGET INTERAKTIF (permintaan Wahyu "lebih interaktif
  dan josss"): latar LANGIT HIDUP bitmap mengikuti fase
  jam asli (malam berbintang/fajar/siang/senja) + cuaca
  (hujan bergaris, salju berbintik, kabut, badai),
  pendaran matahari bergerak mengikuti progres
  terbit->tenggelam; tombol refresh paksa data live
  dengan keadaan memperbarui terlihat; chip scene
  GPS/Korea/Jepang/Mercusuar (Klasik/Hari Besar/
  Dashboard) ketuk langsung mengunci lanskap wallpaper;
  tombol halaman menggilir info per widget terpasang
  (ringkas/angin-detail/langit/ramalan, titik halaman);
  panah windsock bitmap arah tiup + warna kategori
  kecepatan, ketuk Angin menggilir satuan
  km/jam-m/detik-knot; ketuk Suhu Mini/Jam+Cuaca
  menggilir °C/°F; gambar fase bulan asli + bar
  perjalanan matahari + hitung mundur terbit/tenggelam;
  sparkline suhu ramalan 12 jam data hourly asli; ketuk
  jam membuka panel simulasi aplikasi. Subclass widget
  jadi nested public static (manifest receiver harus
  bisa diinstansiasi sistem). Logika murni fase
  langit/progres/hitung mundur/satuan/halaman/
  sparkline/chip teruji, tes 766/0 (+35).
- IKON didesain ulang VEKTOR murni (adaptive icon latar +
  depan XML): langit gradasi, matahari gradasi + sabit
  bulan, gunung berlapis, danau, Namsan gemuk, dahan
  sakura + magpie, bendera kecil. PNG mercusuar lama
  dibuang — ikon kini ikut repo, tidak lagi hanya lokal.
- MESIN DATA refresh/cache/provider didesain ulang: satu
  rencana refresh murni teruji `refreshPlan429` (kanal
  cuaca/pesawat/ISS/aux, offline/layar-mati/doze tidak
  menghukum throttle/backoff/breaker), kanal aux + pesawat
  jalan PARALEL dengan rantai cuaca di executor berbatas 3
  thread (dulu berurutan satu thread), urutan fallback
  cuaca mengikuti skor kesehatan provider (EWMA sukses +
  latensi persisten, provider utama dipin, breaker tetap
  gerbang keras), cache HTTP bersyarat ETag/Last-Modified
  untuk aux kecil (JMA/METAR/Kp/hari libur/terbit-terbenam,
  304 = badan cache, hemat data), keadaan cache
  stale-while-revalidate eksplisit, panel menampilkan
  kesehatan provider + refresh terakhir. User-Agent nama
  baru. Tes 718/0 (+15 tes mesin data).
- GUNUNG LIMA PUNCAK (일월오봉도) didesain ulang: lapisan
  jauh lima puncak asimetris lebar, tertinggi bergeser dari
  tengah (x0,475), pelana lembah di antaranya, faset
  cahaya/bayangan per puncak, palet pigmen mineral
  azurit-sage/malakit/cheongnok dilembutkan aerial
  perspective. Tanpa border line/outline, siluet tegas
  beda warna bidang, cache statis + z-order apartemen di
  depan gunung + windsock puncak depan tidak berubah.
- RANTING MENEMPEL (koreksi Wahyu: ranting tidak
  menempel kaya mengambang): batang induk tebal masuk
  dari pojok kiri atas keluar layar, semua dahan
  berangkat dari simpul/collar di batang itu, bunga/
  daun/kuncup bertangkai ke titik dahan/ranting, lapisan
  daun acak + kuncup acak + sprite sakura acak dibuang,
  daun mengarah keluar mengikuti tangkai, area hinggap
  dikosongkan dan dahan hinggap persis di bawah kaki
  magpie; tupai, lampion dahan, dan bokjumeoni
  diselaraskan ke dahan baru.
- Preview: `preview-v4.0.29-panel-widget-ikon.jpg` +
  `preview-v4.0.29-gunung-lima-puncak.jpg` +
  `preview-v4.0.29-ranting-menempel.jpg` +
  `preview-v4.0.29-ranting-crop.jpg` +
  `preview-v4.0.29-widget-10-varian.jpg` +
  `preview-v4.0.29-widget-interaktif.jpg` (komposit
  representatif, bukan screenshot HP). APK/ZIP/commit/push
  TIDAK dibuat, menunggu perintah Wahyu.

### v4.0.28 (159)

- DESAIN ULANG enam elemen (Wahyu: terapkan desain ulang,
  jelek balik versi sebelumnya; cadangan v4.0.27 disimpan
  di rollback-v4027): menara kecil lattice empat kaki
  kokoh menyatu bukit (kaki belakang gelap, X ganda +
  K-bracing, gusset berbaut, tangga panjat, platform
  berailing, mast empat chord + antena panel/parabola,
  fondasi beton tertanam + semak kaki + bayang bukit);
  pondasi gedung dasar Namsan (plinth batu, pilaster,
  tangga masuk + lampu, taman atap); kepala Namsan
  (rusuk radial underside, band peralatan berventilasi,
  ring jendela mahkota; lebar gemuk tidak berubah);
  teras pondasi dua tingkat (undakan apron, sambungan
  batu berselang, railing kayu, planter bunga musiman,
  tangga berdinding, lampu tanah malam); ranting sakura
  vektor kerangka dahan hidup menggantikan sprite cabang
  (magpie tetap hinggap 0,252/0,086, fenologi kontinu,
  gundul bersih); danau (pantulan streak beriak, buih
  scallop, teratai musim panas, keping es musim dingin);
  jalan setapak lempeng granit berselang celah rumput
  (dermaga tetap dek papan v4.0.27, kurva/pagar/anchor
  13 tiang tidak berubah); langit kedalaman atmosfer
  (zenith dalam, sabuk anti-senja + Belt of Venus, haze
  horizon, sinar krepuskular samar); awan kumulus
  berstruktur dasar datar + menara gumpalan + silver
  lining senja dan cirrus helai melengkung lapisan
  tinggi; magpie vektor kilau iridescent berbulu primer
  (sprite diganti, hinggap/terbang/flick tetap); ikon
  bergerak diperinci (layang-layang garis bulu+mata,
  capung kilau ruas, angsa pipi putih+jari sayap,
  pesawat punuk antena+APU, layangan bangpaeyeon segi
  empat berlubang taegeuk mini).

### v4.0.27 (158)

- DESAIN ULANG dermaga dari nol menyatu (saran Muse,
  Wahyu: coba buatin): pita cokelat rata lama dibuang.
  Dek papan individual bernada beda + celah + jalur
  tengah aus + stringer + balok tepi; fascia muka dek
  sambungan vertikal + baut; platform pandang melebar
  halus di tiang utama dengan 2 bangku menghadap danau,
  bollard tambat, gulungan tali, pelampung cincin
  oranye-putih di pagar; tiang pancang berpasangan
  bracing X + balok wale + pita basah garis air +
  streak pantulan + pantulan dermaga di air + pantulan
  lampu malam; abutment batu di sambungan pantai;
  pagar dua sisi di porsi dermaga, satu sisi jalur S;
  batu tepi + fringe rumput jalur menyatu vegetasi +
  bayang kontak lereng. Kurva induk, 13 tiang barisan
  anchor pagar, mode bendera/lampion/lampu kalender
  tidak berubah; bagian statis tetap cache bitmap.

- Diperbaiki (Wahyu: desain ulang v4.0.26 bagus, tinggal
  dibereskan/dirapihkan dekat danau): baris pohon depan
  diperkecil dan pangkalnya naik di atas garis danau
  supaya tidak menjorok berantakan ke air; semak tepi
  danau lebih lebar tapi lebih jarang (11+13), tekstur
  daun ditipiskan, tanggul lobus lebih halus, riak dan
  alang-alang dikurangi + dipendekkan, rumput foreground
  dikurangi, semua menjauhi jalur/dermaga lebih jauh.
- Ditambah: bawah apartemen dirimbunkan lagi — baris
  pohon atas jauh lebih rapat dan sedikit lebih besar,
  semak bawah (understory) 3 lobus lebar di pangkal
  tiap pohon baris atas mengisi celah antar batang,
  clearance jendela apartemen/jalur/pondasi tetap.
- Dibuang (audit bug): fungsi mati vegClear421;
  alokasi RectF baru per bilah alang-alang diganti
  tmpRect pakai ulang (anti jank/alokasi per frame).

### v4.0.26 (157)

- DESAIN ULANG TOTAL (Wahyu: tambalan sebelumnya masih
  kurang/malah aneh): apartemen crop bitmap pendek +
  semak oval tambalan + vegetasi pita horizontal/detail
  oval DIBUANG. Apartemen baru vektor detail dari nol:
  5 blok lebih tinggi bervariasi, muka gradasi + sisi
  samping, bay aksen, grid jendela berbingkai (malam
  sebagian menyala), parapet + kotak atap, pintu
  berkanopi, cerobong/salju/asap/twinkle selaras
  koordinat baru; rect jendela acak melayang di
  vegetasi dibuang. Vegetasi baru hutan pohon individu
  berlapis kedalaman di satu lereng gradasi kontinu:
  pinus bertingkat scallop + pohon gugur bercabang
  tajuk multi-lobus, palet per pohon musim kontinu,
  clearance jalur/pondasi/jendela apartemen, cache
  statis tetap.

- Diperbaiki (screenshot Wahyu titik 1): gradasi vegetasi
  depan aneh/pita horizontal — ramp warna kontinu antar
  lapis (bawah lapis = atas lapis berikut, semua musim +
  malam), kabut antar lapis ditipiskan separuh, detail
  tajuk membulat alpha diturunkan.
- Dibuang (titik 2 + audit semua musim): vektor pinus
  kerucut lama depan apartemen (dari crop aset KR.png,
  muncul semua musim) ditutup muka gedung + semak
  membulat dua baris kaki gedung; segitiga pinus tekstur
  gunung/bukit Namsan, detail pinus hutan, dan detail
  segitiga bawah Namsan dibuang total jadi tajuk/lobus
  membulat; fungsi mati wispBlur dibuang. Audit fungsi
  privat: tidak ada yang mati tersisa.
- Diperbaiki (titik 3): gradasi/siluet gunung tengah
  kurang tegas — tangga nilai antar lapis diperlebar
  (jauh sage terang, tengah hijau dalam, depan paling
  gelap), gradasi mulai di punggungan tiap lapis,
  tanpa border line/outline.
- APK v4.0.26 dibangun atas perintah Wahyu (kalau jelek
  kembali ke sebelumnya), ZIP berisi APK + README +
  preview + SHA256SUMS, GitHub di-update.

### v4.0.25 (156)

- Diperbaiki (video Wahyu): putar perpindahan musim 1 tahun =
  60 detik ikut memutar jam siang-malam jadi strobe. Geser
  tanggal simulasi sekarang hari utuh, jam dikunci, hanya
  tanggal/musim/fenologi yang maju.
- Diperbaiki: pinus musim dingin kerucut kurus identik dan
  pita vegetasi bawah abu — pinus lebih lebar/pendek undakan
  scallop melengkung, tajuk membulat lebih banyak, palet
  dingin hijau-teal tua bukan abu-biru; faset gunung
  dilembutkan tidak piramida lurus.
- Diperbaiki (video mendung): bulan sabit + bintang/rasi
  tembus mendung — mendung visibilitas bintang nyaris nol,
  pendaran bulan di balik awan sangat samar; bulan siang
  jauh lebih tipis menyatu langit.
- Diperbaiki: Sinterklas sprite statis terpotong diganti
  vektor kode hidup — tiga rusa kaki berderap fase beda,
  kepala mengangguk, tanduk, lonceng, hidung depan merah,
  kereta + runner utuh tidak terpotong, jejak salju
  kepulan + percik + kilau emas di belakang kereta tertiup
  angin. Sprite CC0 tetap di aset/manifest, tidak digambar.
- Diperbaiki (screenshot ngedim): overlay dim bertumpuk
  diringankan — veil mendung dobel dibuang, gradasi mendung,
  grain bawah, vignette malam, haze AQI, basah bawah semua
  diturunkan. Sensor cahaya tetap dibuang total.
- Diperbaiki: ranting kiri atas goyang kecepatan aneh —
  periode 11 detik tenang sampai 6,5 detik badai, komponen
  getar cepat dibuang, daun/magpie ikut pelan halus.
- Ditambah: simulasi angin panel Asli/Tenang 2/Sepoi 14/
  Kencang 30/Badai 48 km/jam, sepakat di ranting, bendera,
  lampion, awan, riak, windsock; ikut snapshot/reset chip.
- Ditambah: windsock oranye-putih di puncak gunung
  depan di atas apartemen nomor 3 (ralat Wahyu, bukan
  atap apartemen nomor 2; tiang x0,345 pangkal y0,646
  tertanam di punggungan), arah
  kibar mengikuti angin asli (timur kanan, barat kiri,
  utara/selatan foreshorten), tenang terkulai, badai lurus
  penuh, gelombang menjalar + gust.
- Ditambah: balon Hari Anak sore (15.00-19.00 memudar
  halus, hujan/badai ditahan) naik pelan siklus 80-115
  detik fase beda, hanyut mengikuti arah + kecepatan
  angin asli/simulasi, mengecil saat menjauh, tali
  melengkung; simulasi Hari Anak kini jam 16.30.
- Diperbaiki: drone keluar bertahap lebih lebar, kelip tiap
  titik frekuensi/fase sendiri tidak bareng seperti
  pertunjukan asli; hanabi raksasa tahun baru digeser
  kanan-bawah dan digambar di belakang tulisan drone,
  tidak menutupi tulisan.
- Diperbaiki (audit bug gede dim/flicker/berkedip hebat
  sebelum APK): snap smoothing gap>4 detik dibuang (interval
  draw idle rutin dulu mematikan semua smoothing permanen,
  tiap refresh melompat ke data mentah); target
  celestial/lampu/Hwangsa biner jadi lereng kontinu;
  tebing awan 75% jadi lereng 65-90% dan semua gerbang
  langit membaca persen awan ter-smoothing satu sumber;
  target awan kontinu; anticip/clear/wet dismoothing;
  winterClear/snowSky/lantai bintang tidak memotong
  seketika; redup motif libur hanya faktor ter-smoothing;
  anggaran dim overlay (mendung/AQI/basah mengecil saat
  gloom/malam sudah gelap); smoother dt eksponensial
  terbatas 0,75 detik tidak snap.
- Ditambah: preset simulasi hari libur satu sumber
  (`LiveLogic.holidayPreset`) — memilih chip hari libur
  Korea/Jepang di panel simulasi pengaturan menyesuaikan
  scene, musim, bulan daun, jam khas, angin (tenang 2 /
  sepoi 14), cuaca+suhu musiman, dan fase bulan khas
  otomatis; chip angin/cuaca/musim/bulan ikut menyala;
  "Asli" memulihkan keadaan sebelum hari libur utuh;
  pilihan manual sesudahnya tetap menang.
- Ditambah: simulasi Bima Sakti tombol panel (chip
  Asli/Bima Sakti sesudah Gerhana bulan) — preset Korea
  musim panas Agustus 22.00 malam cerah awan 5% angin
  tenang 2 km/jam tanpa bulan (cakram/cahaya langit/
  pantulan bulan dimatikan total), pita Bima Sakti
  dipertegas + 420 bintang padat sepanjang pita bergeser
  LST; "Asli" memulihkan keadaan sebelumnya utuh.
- Ditambah: pesawat ketiga lebih kecil jauh (terdekat
  ketiga ADS-B OpenSky/adsb.fi, callsign beda dari
  pesawat 1-2, dibersihkan saat pindah lokasi/provider
  satu pesawat) — skala 0,034w, lebih tinggi di layar,
  contrail lebih samar, fase lintasan beda; simulasi
  contoh sendiri. Sekalian bug adsb.fi best2Alt
  self-assign diperbaiki.
- Dibuang/diganti: roket ilustrasi (Korea belakang
  gunung + scene lain, badan/api/asap) dibuang total,
  diganti Starlink train DATA ASLI — TLE grup starlink
  CelesTrak (gratis tanpa API key, cache 12 jam hemat
  data), dipilih satu peluncuran yang masih berderet
  (sebaran mean anomaly <=45 derajat, >=6 satelit),
  propagasi Kepler dari elemen TLE, deret titik terang
  mengikuti alt/az asli + label kecil "Starlink".
  Hanya malam/senja + awan <=55% + tanpa hujan/badai;
  data >36 jam atau train di bawah cakrawala tidak
  digambar (bukan karangan). Chip panel kini
  "Starlink & heli" (simulasi train contoh + heli
  bergantian). Roket hanabi/countdown Tahun Baru tetap.
  Catatan jujur: propagasi Kepler sederhana, bukan
  SGP4 penuh — posisi visual cukup akurat untuk train
  segar, elemen diperbarui <=12 jam.
- Ditambah: Morning Calm pagi Korea — kabut tipis
  berlapis feather di kaki gunung (di belakang
  apartemen, tidak menutupi garis apartemen) + cahaya
  fajar lembut dari timur + danau kaca tenang (gradasi
  lembut, kilau memanjang, kabut tipis di atas air).
  Faktor kontinu dari alt matahari asli (puncak
  -1..+6 derajat, hilang <-7/>+16) + awan
  ter-smoothing <=65% + angin tenang; hujan/salju/
  badai/kabut pekat tidak menumpuk. Drift pelan
  mengikuti arah angin.
- Verifikasi: tes 703 pemeriksaan 0 gagal (tes roket
  ilustrasi diganti tes Morning Calm/Starlink), compile
  semua Java platform-35 OK, aset 46/46. APK/ZIP/
  commit/push BELUM dibuat, menunggu perintah Wahyu.

### v4.0.24 (155) — APK berdampingan dibuat atas perintah Wahyu

- Diperbaiki (screenshot HP Wahyu): semak belukar bawah tidak
  jelas — pita abu bergerigi + garis salju putus-putus terbaca
  batu/artefak. Vektor semak lama dihapus total, diganti
  vegetasi tepi danau bersih `shorelineVeg424`: tanggul tanah
  gelap bertepi lobus halus, dua baris semak tajuk membulat
  tumpang-tindih (dingin biru-hijau tua, bukan abu pucat),
  tudung salju lembut hanya di puncak tajuk, rumpun
  alang-alang di garis air bergoyang angin + kepala biji,
  bayangan semak menyatu di tepi air, danau + riak di bawah.
- Diperbaiki lagi (koreksi Wahyu "vegetasi kaya pocong"):
  elips semak lama lebih tinggi dari lebar + tudung salju
  pucat di tengah terbaca sosok putih tegak. Semak diganti
  gundukan lebar menyatu — lima lobus mendatar tumpang-tindih
  jadi pagar semak kontinu, dasar tenggelam di tanggul,
  tekstur daun kecil hijau gelap/terang, salju hanya bercak
  tipis tak beraturan di bibir atas lobus.
- Dibuang (audit vektor lama tak terpakai, atas perintah
  Wahyu termasuk vektor lawas belakang menara kecil): 15
  fungsi mati dihapus total dari `SceneRenderer` —
  `lattice409` (lattice lawas menara kecil), `forestBand413`,
  `pine413`, `deciduous413`, `drawDetailKorea365`,
  `drawLandmark`, `drawMoonLight`, `drawPlaneShape`,
  `drawCanopyLeaves`, `drawTouchPulse406`, `touchPulse406`,
  `foregroundBmp`, `palm`, `poly`, `rect`. Audit ulang sesudah
  penghapusan: tidak ada fungsi privat mati tersisa, konstanta/
  field mati tidak ditemukan.
- Verifikasi: tes 699 pemeriksaan 0 gagal, compile semua Java
  platform-35 OK, aset 46/46 cocok manifest dan di dalam APK.
  Preview hemat data tepi danau full + crop + pagi/malam.
  APK berdampingan 81.916.310 byte SHA256
  `bb0e58f440b39af38a27294c7b47ae737f3ea4ce0112b72e45cdf3ef47c81698`
  dibuat atas perintah Wahyu, ZIP berisi APK + README +
  preview + SHA256SUMS, GitHub branch backup-v4.0.11
  diperbarui (aset biner/keystore/APK tidak ikut).

### v4.0.23 (154) — APK berdampingan dibuat atas perintah Wahyu
- Gradasi langit + wash musim kontinu (audit langkah/
  pop): (a) kuantisasi warna langit untuk cache gradien
  diperhalus dari 5-bit langkah 8 potong-bawah (kelima
  stop senja bisa menyeberangi bucket berdekatan =
  langit melangkah 1 frame, selalu lebih gelap s/d 7)
  menjadi langkah 2 dengan pembulatan (galat <=1/kanal,
  monoton, palet praktis persis hitungan; cache tetap
  kepakai, gradien dibangun ulang paling sering
  ~1x/menit saat senja waktu asli). (b) wash/tint/
  filter/palet langit musim tidak lagi membaca string
  musim diskrit yang berganti tengah malam batas bulan:
  bobot crossfade smoothstep +-7 hari dari tanggal
  pecahan (50/50 tepat di batas, murni seminggu
  sebelum/sesudah, tabel warna/alpha per musim sama
  persis; chip musim eksplisit tetap murni). Wash layar
  penuh, tanah salju, pollen, daun semi/gugur ikut
  memudar-masuk bertahap. Logika murni LiveLogic
  (seasonWashWeights/seasonTintParams/seasonFilterParams/
  seasonWashColorAlpha/seasonSkyBlend) + tes kontinuitas
  sapuan tahun semua rezim (utara/selatan/tropis);
  cermin preview-v4023.py disamakan.
- Pesawat diperbagus + dibedakan jenis terdeteksi
  (koreksi Wahyu): siluet vektor ORISINAL digambar kode
  (bukan ikon internet, tanpa beban lisensi). Jenis dari
  data ADS-B adsb.fi (kode tipe ICAO t + kategori +
  dbFlags militer), fallback prefix callsign OpenSky:
  compact pendek-gemuk, widebody panjang 13 jendela,
  cargo berbonggol TANPA jendela penumpang + pintu
  kargo, pesawat ulang alik delta hidung/perut hitam
  (simulasi/NASA), drone militer MQ-9 sayap lurus ekor
  V prop belakang bola sensor, helikopter militer olive
  stub wing sensor roda (heli sipil teal skid), kargo
  militer C-17 sayap tinggi ekor T, jet tempur delta
  kanopi, satelit/ISS panel surya biru bergrid + modul
  (data ISS asli segar, bukan titik lagi). Satelit
  selain ISS dibedakan: Tiangong 48274 modul T panel
  miring + Hubble 20580 tabung aperture, keduanya live
  wheretheiss.at + label kecil; Starlink train panel
  datar berderet, satelit cuaca polar dish besar, GPS
  antena bentuknya siap (tanpa data live segar tidak
  digambar sebagai satelit asli). Heli/drone
  rendah (<1.500 m) kini ikut terdeteksi, contrail
  hanya jet tinggi, simulasi pesawat bergilir semua
  jenis. Klasifikasi LiveLogic.aircraftKind teruji.
- Gerhana bulan tembaga dua bug -> SATU bulan: (1)
  preview menggambar bulan tembaga kedua di tengah
  langit di samping bulan scene; kini bulan scene yang
  sama berubah tembaga. (2) Java: bayangan gelap
  menutupi tembaga saat totalitas + cahaya bulan tetap
  putih terang; kini cakram sama bertint tembaga,
  cahaya/sky-light meredup kemerahan, gigitan bayangan
  hanya fase parsial, totalitas tembaga merata, fase
  dipaksa purnama.
- Bug screenshot HP Wahyu: kabut gunung + cahaya gunung
  digambar sesudah apartemen/Namsan sehingga apartemen
  ketutupan lapisan translusen dan garisnya pudar.
  Z-order baru: gunung -> kabut -> apartemen digambar
  ulang utuh sampai y0,742 dengan garis tepi/atap tegas
  -> menara kecil -> lampu -> Namsan. Haze sabuk
  apartemen dibuang.
- Lampu kepala Namsan bocor hijau: overlay dek lama 7
  persegi tinggi koordinat sebelum kepala digeser naik
  menumpuk grid jadi pil hijau. Dibuang total + glow
  kepala/tiang atas dibuang; lampu kepala HANYA grid
  jendela vDeck411 warna AQI.
- Outline gunung dibuang (spur/strata/rim punggungan);
  palet gunung dipertegas lebih jenuh/dalam antar lapisan.
- Koreksi lanjutan Wahyu: siluet gunung terbaca hilang
  sesudah outline dibuang, lalu border line gambar utama
  dibuang diganti warna sama dalamnya. Siluet dikembalikan
  tegas TANPA garis border: kontras warna antar lapisan
  diperlebar (jauh terang, tengah gelap, depan paling
  gelap) + faset terang/bayangan puncak diperkuat, tepi
  punggungan diisi gradasi warna dalam lapisan sampai
  mask siluet.
- Koreksi berikutnya Wahyu (siluet diperjelas lagi):
  tangga nilai diperlebar lebih jauh (jauh sage terang
  8CC7A4, tengah 1E7A4C, depan 083D26), tone vegetasi
  gunung per lapisan (dulu sama semua lapisan sehingga
  batas punggungan kabur), vegetasi mulai di bawah
  pita puncak bersih, blur faset diperkecil. Tetap
  tanpa border line.
- Titik 3 Wahyu ("ini apa ya") = pola chevron ^ salju di
  puncak pinus hutan (dua garis putih membentuk panah),
  sisa di vegLayer421 + namsanBaseVeg422. Dibuang total,
  diganti tudung salju pipih lembut alpha rendah.
- Lampu gedung dasar Namsan terlalu abstrak: grid kolom
  rata berbingkai mullion, garis lantai/tepi tegas, pola
  menyala teratur, wash glow dibuang, pintu diperkecil.
- Roket: api panjang berlapis di bawah nosel berkedip
  (oranye/kuning/inti putih + pendaran), asap kepulan
  ekor lebih jelas tertiup angin.
- Kabut kotak panjang dihaluskan: gradasi landai alpha
  rendah + pita wisp panjang feather. Cerah (kode 0/1)
  kabut NOL mutlak walau visibilitas/METAR rendah, haze
  AQI + kabut pagi mati saat cerah, sisa kabut hilang
  seketika.
- Efek sentuh/parallax dibuang total (wallpaper tidak
  menerima sentuh, pratinjau ketuk tidak mengubah scene,
  parallax bintang nol; ketuk ganda reset waktu tetap).
- Koreksi Wahyu titik tradisional mayor: daljip Daeboreum
  dibuat ulang di lapangan tepi danau kanan x0,825 (dulu
  x0,13 menabrak pier/dermaga), 5 lidah api+asap+bara
  condong/menjalar mengikuti arah+kecepatan angin/gust.
  Lentera teratai Buddha/Baekjung hanya air terbuka kanan
  x>=0,46, lentera jalur dihapus, tidak nabrak pier.
  3 lampion lama jalan setapak dibuang total (dead code
  drawChuseokLanterns385/drawPathLanterns383 dihapus);
  cheongsachorong merah-biru kini berderet di semua tiang
  LowerPier dari awal dermaga sampai pintu masuk Namsan.
- Ucapan drone Tahun Baru diganti Korea (Wahyu): kedua
  titik (00.00 ucapan + roket/hanabi raksasa) kini
  새해 복 많이 받으세요 / [tahun]년 (2027년), bukan
  Happy New Year; huruf baris pertama dikecilkan agar
  tidak kepotong.
- Ornamen Ipchun plum disesuaikan: bunga menempel ranting
  dahan kiri atas + semak plum tepi danau kanan x0,80,
  kelopak beterbangan hanya zona langit atas; tidak ada
  ornamen plum di dermaga/jalan setapak.
- Pinus Natal dibuat lebih bagus: pendek lebar tepi danau
  kanan x0,855 (dulu x0,125 di atas pier), 5 tingkat cabang
  scallop melengkung turun organik, garland swag emas,
  ornamen+lampu hangat berkelip, salju ujung cabang, kado
  kaki pohon, bintang emas puncak. Tanpa gereja/salib.
- Ngedim diringankan: lapisan gelap mendung alpha
  46->26, haze AQI maks 88->42; peneduh manual tetap
  pilihan pengguna, sensor cahaya tetap dibuang.
- Jalur bawah diringankan (cache bitmap statis
  LowerPier): dek/pagar/tiang pancang/socket/dudukan
  yang dulu +-1.630 draw call digambar ulang tiap frame
  (1.799 saat salju) kini dirender sekali ke strip
  bitmap y0,76h..h per resolusi + kunci keadaan yang
  benar-benar mengubah gambar statis terkuantisasi
  halus (t siang-malam 1/32, siluet senja 1/24, kabut/
  basah 1/12, salju 1/16, winter); per frame tinggal
  1 drawBitmap untuk bagian statis itu. Riak kaki
  tiang, bendera kibar angin, lampion goyang, lampu
  kedip/pendar + tiang/lengannya tetap dinamis per
  frame di atas cache, urutan tumpuk sama, tampilan
  tidak berubah (selisih warna kuantisasi <=+-4/255).
  Mode hari libur/angin/jam tidak ikut kunci sehingga
  tidak memicu rebuild; transisi t 0->1 hanya +-33
  rebuild, bukan tiap frame. Guard OOM/recycled
  (gagal alokasi = gambar langsung cara lama, tidak
  coba alokasi tiap frame di ukuran sama), cache
  dibuang di trim/release, tanpa saveLayer. Hitungan
  analitis per frame: mode biasa malam 1.913->284
  draw call, mode nasional 1.705->76.

### v4.0.22 (153)
- Vegetasi bawah Namsan diperbagus lagi (koreksi Wahyu titik
  x0,38 y0,44 lembar barisan = lereng bawah gedung dasar):
  jujur tidak terhapus dari kode, tetapi clearance pondasi
  menekan pohon kanan jadi pita gelap kosong. Lapisan khusus
  namsanBaseVeg422 mengembalikan hutan rimbun 3 baris pinus
  bertingkat + tajuk gugur multi-lobus di bawah teras, warna
  musim kontinu, puncak selalu di bawah y0,826 sehingga
  slab/muka pondasi/railing/jendela gedung dasar utuh.
- LowerPierAndTrailLayer dibuat ulang dari nol (koreksi Wahyu): purge pier/road/lampPos lama, satu kurva induk dermaga→jalan S→gerbang, cache geometri per resolusi, tanpa saveLayer berlapis. Koreksi lanjutan: bendera+tiang DIBANYAKIN jadi 13 tiang rapat sepanjang dermaga-jalan-gerbang (nasional bendera semua tiang / tradisional lampion semua tiang / biasa lampu+lampion semua tiang, anti-tabrakan, Hyeonchungil setengah tiang), PAGAR rel atas+tengah kontinu + baluster berirama di tepi depan dek menyatu sampai gerbang, semua tiang sebelah kiri di-anchor persis di pos pagar dermaga (socket menempel), proporsi tiang-bendera diseimbangkan (tiang utama lebih tinggi, kain tidak kebesaran). Preview barisan bendera + crop nasional/biasa.
- Diperbaiki CRASH startup v4.0.21: c.restore() liar sisa
  copy-paste drawNamsan di drawSecondTower409 (menara samping)
  membuat restore underflow IllegalStateException tiap frame
  Korea — aplikasi mental saat dibuka, wallpaper biru polos.
  Restore liar dibuang; harness stub Android menjalankan
  renderer.draw 1.744 kombinasi scene/musim/cuaca/jam/hari
  libur, semua lolos saveCount seimbang.
- Diperbaiki pertahanan: PreviewView.onDraw kini menangkap
  Throwable seperti wallpaper service, frame gagal ditutup
  warna langit, aplikasi tidak mental lagi karena satu bug
  renderer.
- Audit profesional semua scene (Korea/Jepang/Mercusuar),
  panel, widget, scheduler, data — bug PASTI diperbaiki:
  race generasi refresh (thread lama yang diambil alih
  watchdog tidak lagi menimpa data baru: semua tulis prefs
  generasi lama dibuang, budget aux/pesawat dicek ulang
  sebelum tiap tahap, callback selalu dipanggil via
  finally, waiter penuh tidak hilang diam-diam);
  fetchHolidays batas tahun per kalender perangkat/Seoul/
  Tokyo (bukan year/month maksimum terpisah); kasagumo
  Fuji tidak lagi menimpa minutesSinceRainEnd lokal;
  deadReckon cap 3.000 -> 30.000 km/jam (ISS 27.600);
  flight2 basi dibersihkan provider ber-key satu pesawat;
  AccuWeather/provider ber-key/NOAA respons kosong bukan
  sukses palsu (field wajib divalidasi); isWallpaperActive
  cocokkan package+class (instalasi berdampingan) +
  wallpaper layar kunci + widget saja; SceneRenderer.
  release() melepas moonSprite405/flakeSprites/vegCache421,
  cache vegetasi+gunung guard OOM/recycled; NaN ditolak
  di fetchIss/alt+heading pesawat; LiveState.decode
  validasi+sanitasi snapshot korup; sceneContext epoch
  membungkus batas hari/tahun; tests near() NaN kini
  GAGAL; build-apk.sh tanpa fallback kunci debug/password
  hardcoded — keystore/file password hilang = build gagal
  jelas, password dibaca dari file dan tidak dicetak.
- Dermaga desain ulang inspirasi foto Wahyu: kayu cokelat
  perspektif dari kiri depan masuk tepi layar, dek papan
  melintang berperspektif + alur memanjang, sisi dek
  gelap, tiang pancang tegak berpasangan masuk air ujung
  menonjol, pangkal menyatu jalur/tembok (apron tanah +
  rumput). TANPA riak lingkaran keras (referensi tidak
  ditiru): riak lembut memanjang berdenyut di kaki tiang.
  Siang/senja/malam/salju hidup (salju selimut dek +
  topi tiang, pantulan hangat temaram senja/malam).
- Koreksi Wahyu atas preview audit: tembok parapet
  DIBUANG (aneh), kembali jalan setapak berbentuk S
  landai dari tangga teras menyambung pangkal dermaga,
  papan kayu WARNA SAMA dermaga (sisi gelap, sambungan
  melintang, tepi terang, salju tipis). Lampu pinggir
  dermaga menyambung terus mengikuti jalan S sampai
  pelataran Namsan (11 lampu taman hangat satu warna
  seperti sebelumnya, perspektif mengecil ke pelataran,
  cahaya temaram; lampion perayaan menempel tiang).
  Lampu Namsan tidak warna-warni: magenta gedung dasar
  dibuang (semua jendela hangat amber), tiang satu rona
  AQI lembut memudar putih, glow dikecilkan. Menara
  kecil diperkokoh (kaki/mast/bracing lebih lebar dan
  tebal) dan komposisi warna merah-putih dipertegas.
- Barisan tiang dermaga->pelataran berganti rupa mengikuti
  hari (koreksi Wahyu): hari nasional/bendera seperti
  Gwangbokjeol = barisan Taegeukgi dari ujung bawah kiri
  samping dermaga sampai gerbang/pelataran Namsan sebelah
  tiang bendera gede, ukuran perspektif jarak sebenarnya
  (foreground besar, pelataran kecil), kibar mengikuti
  angin live+gust (tenang terkulai, kencang berkibar
  penuh, arah ikut angin, Hyeonchungil setengah tiang);
  tanpa bendera (semua scene/panel) = tiang lampu cahaya
  pendar temaram DAN lampion hangat menempel tiang;
  Seollal/Chuseok = lampion KOTAK interaktif
  (atap, hanji hangat, dancheong, goyang angin, glow
  temaram) menggantikan lampion oval di barisan itu.
  Perayaan lampion lain tetap lampion lamanya.
- Sisa vektor setapak sebelumnya DIBUANG total (tepi
  tanah, warna tanah/batu, apron tanah pucat pangkal
  dermaga, fungsi jalan mati, tabel posisi tiang bebas):
  sambungan dermaga->jembatan papan langsung tanpa
  bercak tanah. Posisi 11 tiang diturunkan dari geometri
  dermaga+jembatan S yang sama sampai tangga gerbang
  pondasi Namsan, jarak rata panjang busur, pangkal
  menancap di tepi dek dengan dudukan + bayangan kontak,
  tidak ngasal/melanyang di vegetasi atau air.
- Koreksi lingkar hijau 153576: anchor pangkal tiang
  barisan di permukaan dek dermaga/papan jembatan (geometri
  pier422/ROAD413 yang sama) dengan socket/flensa + collar
  + baut + bayangan kontak, kain bendera diperkecil agar
  tidak memotong tiang tetangga/masuk air; pondasi tiang
  bendera utama diperkecil simetris + pot mugunghwa
  mendekat/mengecil, tidak menindih jalur/pagar bawah;
  artefak vektor lama lereng dibersihkan (clearance
  dekorasi vegetasi terhadap jembatan diperlebar, rumpun
  diperkecil/dilembutkan, detail preview di-composite
  benar bukan alpha menimpa piksel); saveLayerAlpha
  bendera utama dibuang (redup malam lewat alpha paint)
  agar tidak ada saveLayer berlapis di dalam layer hari
  libur, audit save/restore SceneRenderer 72/72 berpasangan.
- Nama APK/label/file tanpa kata Tes/Test di belakang:
  output `Sailfish-Live-Wallpaper-v4.0.22.apk`, label
  "Sailfish Live Wallpaper". Package berdampingan
  `.test` boleh tetap internal agar menimpa instalasi
  sebelumnya dan v4.0.11 tidak disentuh.
- Backlog dicatat (bukan bug): tabel hari libur lunar/
  ekuinoks bawaan 2026-2028; 2029+ mengandalkan
  Nager.Date live (cache 7 hari) sampai tabel diperbarui.
  Selesai di v4.0.23: tabel dibuang, tanggal lunar Korea
  (bulan baru Meeus + junggi + bulan kabisat, zona KST),
  ekuinoks/Tsukimi/Setsubun Jepang, dan Ipchun/Hansik/
  Dongji dihitung astronomi tanpa kedaluwarsa; sekaligus
  membetulkan tanggal Tiongkok lama (Seollal 2027 7 Feb,
  2028 27 Jan) dan Yudu 2028 sesudah bulan kabisat ke-5
  (5 Agu). Tes naik ke 699 pemeriksaan, 0 gagal.
- Audit lanjutan v4.0.22 (bug pasti sisa, tanpa mengubah
  visual dermaga/tembok): race thread render sesudah
  onDestroy ditutup lock + flag destroyed (postRender
  ditolak, tidak menghidupkan thread engine mati), service
  menyimpan SEMUA engine (trim semua, dicabut saat
  destroy), frameCb try/catch/finally agar exception satu
  frame tidak mematikan loop permanen, engine pratinjau
  tidak memasang/membatalkan scheduler; widget tidak lagi
  di-update sebelum refresh lalu update data barunya kena
  throttle (update sesudah refresh sekarang force, kunci
  lanskap manual juga force); PreviewView.onDraw utuh
  dalam try anti-crash, callback async dijaga
  isFinishing/isDestroyed, izin lokasi latar Android 11+
  diarahkan jujur ke Pengaturan (dialog aplikasi tidak
  bisa memintanya), izin lokasi yang ditolak permanen
  tidak diminta + toast berulang tiap aplikasi dibuka;
  LiveJobService finish/onStop diserialkan di main thread
  dengan AtomicBoolean per job (reschedule hanya job aktif
  belum selesai); alarm 15 menit yang hilang dipasang
  ulang di jalur throttle scheduler (setInexactRepeating
  idempoten); SceneRenderer.draw memulihkan saveCount di
  finally, executor prewarm ditangkap variabel lokal,
  key drone Tahun Baru/Gwangbokjeol ditulis sesudah
  sampling sukses (gagal alokasi tidak mengunci teks
  kosong), band cache gunung minimal 1.
- Ikon foreground `app/src/main/res/drawable-nodpi/
  ic_launcher_foreground.png` (432x432, 88.546 byte,
  dirujuk kedua adaptive-icon) saat ini UNTRACKED di git:
  file ini WAJIB ikut paket sumber/commit berikutnya,
  kalau tidak build dari clone bersih gagal (referensi
  @drawable/ic_launcher_foreground tidak ditemukan).
  Sengaja TIDAK dimasukkan .gitignore.
- Verifikasi audit lanjutan: tes 635/0, aset 46/46 cocok
  manifest, aapt2 compile res + javac semua sumber lolos
  (tanpa membuat APK).
- APK/ZIP v4.0.22 dibangun 2026-12-18 atas perintah Wahyu
  (aturan Wahyu: preview dulu, APK hanya bila disuruh);
  ZIP berisi APK + README + gambar preview + SHA256SUMS.

### v4.0.21 (152)
- Ditambah: countdown drone Tahun Baru 23.59.50 angka 10 ke 1,
  00.00 drone 새해 복 많이 받으세요 [tahun]년, lalu hanabi raksasa
  meluncur dan meledak (interval hanabi 23.00-01.00 tetap);
  drone Gwangbokjeol 20.00-22.00 tulisan dua baris
  je[tahun-1945]junyeon/Gwangbokjeol + mugunghwa, variasi
  bendera Korsel/Gyeongbokgung/mugunghwa/Namsan, muncul
  bertahap; Hanyangdoseong tembok berundak + jalur + bollard
  lampu/lampion tepi luar tembok sebelah kiri cahaya temaram;
  vegetasi hutan siluet 4 lapis musim kontinu; resolver event
  multi-scene satu event anti-tabrakan; Sinterklas sprite CC0
  FreeSVG #140065 (lisensi di assets/sprites/LICENSES.txt).
- Diperbaiki: anti-flicker/ngedim (cache layer statis, frame
  gagal tidak ditampilkan, loop satu rantai, pacing dwell);
  kepala Namsan gemuk mirip foto, hanya tiang ditinggikan;
  bendera Taegeukgi persis geometri resmi di tiang berkibar
  angin asli, pondasi simetris, setengah tiang hanya
  Hyeonchungil; blok gelap penutup jendela/kaca dibuang;
  lampion dahan + lampion kotak Cheongwadae + lampion danau
  Waisak diperbagus; api daljip Daeboreum interaktif; tupai
  sepasang buah ek Chuseok/gugur; pohon Natal pendek lebar;
  ikon pesawat/jet/roket/layangan/capung/pinus Natal
  diperhalus detail vector flat.
- Dibuang: sensor cahaya (perintah Wahyu, takut flicker);
  tulisan Hangul hari libur besar di langit tengah (tersisa
  kecil di bawah kode penerbangan pesawat); jalan batu
  stepping-stone diganti Hanyangdoseong; gunung vektor
  Irwolobongdo dan overlay gunung polos (dinilai jelek);
  gambar Sinterklas tangan lama; warna vegetasi dingin
  cokelat tua diganti biru pucat abu.

### v4.0.20 (151)
- Ditambah/diperbaiki: bulan + bintang benar bergerak
  astronomi (satu effectiveTimeMs, tanpa clamp ketinggian),
  ranting + magpie hidup ikut angin, 5 cerobong apartemen
  pindah tepi kiri atap sepanjang tahun.
- Dibuang: gunung vektor Irwolobongdo sesudah dinilai jelek
  di HP (diganti arah v4.0.21).

### v4.0.19 (150)
- Diperbaiki: bulan halus menyatu langit, langit mengikuti
  bulan, bintang menghindar glow, clip kabut gunung kanan,
  glow dek diklip ketat.
- Dibuang: kawah/rim/cincin halo bulan, aturan matahari-bulan
  tidak pernah tampil bersama menjadi tidak pernah bertumpuk.

### v4.0.18 (149)
- Diperbaiki: satu konteks scene (Korea Seoul utuh, Jepang
  Tokyo utuh, Mercusuar lokasi asli), reset chip Asli
  memulihkan snapshot utuh, chip jam ter-highlight.

### v4.0.17 (148)
- Diperbaiki: bug matahari muncul malam (efemeris musim),
  lampu hijau Namsan bocor, magpie terpotong ranting,
  layangan menutupi matahari, pita kabut horizontal,
  kepala Namsan flatten 2D tetap berisi, cerobong ramping
  menyatu atap, batu jalan renggang pipih.
- Ditambah: matahari gradasi menyatu langit (disetujui
  Wahyu), bulan putih keperakan awal.

### v4.0.16 (147)
- Ditambah/diperbaiki: pondasi/teras Namsan utuh, cerobong
  apartemen sepanjang tahun, pinus depan apartemen tegas,
  kepala Namsan berisi berundak, menara kecil lattice
  X-bracing, jalan stepping-stone muted.
- Dibuang: overlay pegunungan 3 lapisan membulat (dinilai
  jelek, gunung kembali aset v4.0.15 saat itu).

### v4.0.15 (146, hanya preview, tanpa APK)
- Diperbaiki: jalan ramping taper muted, hutan low-contrast,
  lampu taman lebih kecil, lentera teratai membulat lembut.

### v4.0.14 (145)
- Diperbaiki: pohon gugur siluet multi-lobus, jalan
  dirampingkan, senja dihaluskan, hari libur Korea
  anti-numpuk satu tema + redup cuaca.
- Dibuang: pola salju chevron.

### v4.0.13 (144)
- Ditambah: hutan berlapis, pohon gugur fenologi, jalan
  switchback + lampu, dermaga + danau Korea.

### v4.0.12 (143)
- Diperbaiki: proporsi/detail Namsan vector flat + menara
  samping satu gaya, gaya v4.0.11 dipertahankan.


Iterasi Korea v4.0.21 lanjutan 3 (preview tersimpan, APK
belum dibuat): Taegeukgi diperhalus di tiang teras
(mesh rapat, tekstur supersample, tiang digeser tidak
menembus menara kecil), berkibar sesuai angin asli
(<=2 km/jam terkulai rapat tiang, sepoi terangkat
smoothstep, kencang berkibar penuh), setengah tiang
HANYA Hyeonchungil 6 Juni; interval kembang api
23.00-01.00 puncak 00.00 dipertahankan; tupai sepasang
di ranting bawa buah ek Chuseok + musim gugur (magpie
minggir, interval 3 jam); tulisan nama hari libur
Hangul kecil di bawah kode penerbangan pesawat
(tulisan besar langit tengah kemudian dibuang);
malam Gwangbokjeol 20.00-22.00 pertunjukan drone di
langit samping Namsan membentuk tulisan
je [tahun-1945]junyeon Gwangbokjeol + hiasan bunga
mugunghwa titik drone; kepala Namsan GEMUK seperti
sebelum ini (tanpa skala tarik), hanya tiang
ditinggikan (kepala+antena geser naik utuh); kontur
vegetasi kanan menurun miring mengikuti lereng, bukan
pita datar gelap di bawah pondasi. Checklist elemen
tidak dibuang: bendera tiang, Natal pinus+Sinterklas,
hanabi, tupai buah ek, Hangul bawah pesawat, gerhana
bulan, lampion kotak Cheongwadae Seollal, jet bawa
bendera Gwangbokjeol, lampion dahan, ranting magpie.
Tes 623/0.

Iterasi Korea v4.0.21 lanjutan 2 (preview tersimpan, APK
belum dibuat): lampion dahan sakura dikembalikan untuk
semua perayaan lampion (Seollal kotak khas, Daeboreum,
Buddha/Yeondeunghoe, Chuseok, Dongji, Tahun Baru;
menempel ranting magpie, hari biasa mati, jendela
crossfade ikut); preview full semua hari libur nasional
(Tahun Baru, Samiljeol, Hari Anak, Hyeonchungil,
Gwangbokjeol, Gaecheonjeol, Hangul, Natal) + tradisional
mayor/lain (Ipchun, Samjinnal, Hansik, Dano, Yudu,
Chilseok, Baekjung, Jungyangjeol) untuk ditandai Wahyu;
gedung dasar Namsan detail rapi (beton hangat berundak,
grid jendela per lantai, parapet, pintu+kanopi, semak
kaki) bukan kotak bergaris; bollard+lampion jalur di
tepi luar tembok Hanyangdoseong; dermaga ramping natural
menyatu air/jalur; Namsan ditinggikan ujung ~y0,15
layar proporsi melengkung alami; semua elemen menyatu
atmosfer/cahaya/bayangan kontak/feather anti-tempelan.
Tes 619/0.

Iterasi Korea v4.0.21 lanjutan (preview tersimpan, APK
belum dibuat): vegetasi+gunung belakang apartemen warna
sama keluarga bukit samping Namsan, rimbun menyatu
(700/950/1250 pinus-tajuk per lapis mengikuti kontur);
dermaga desain ulang pier landai papan memanjang, tiang
pancang, pagar tali tepi belakang; bollard+lampion di
tepi dalam jalur (bukan tengah); cahaya menara glow
gradasi radial feather 7 stop; pondasi menyatu alam
(sambungan batu, semak tepi slab/kaki, gundukan tanah,
lumut) + kabut atmosfer anti-tempelan di sambungan;
menara kecil diperkokoh elegan (kaki/bracing lebih
tegas, tegak dalam, bantalan batu, merah dimuted);
musim seragam: panas hijau berlapis jauh pucat ke depan
gelap, transisi berangsur kuning teal lembut, gugur
merah-oranye-kuning berlapis, dingin biru agak gelap/
biru pucat abu berlapis, turun salju putih abu ke
abu-abu biru; tembok batu abu merlon tegas seperti foto
Hanyangdoseong; mendung kumulus putih berlapis bergerak
angin; lampu AQI malam tiang biru-putih, dek jendela
hangat, gedung dasar magenta.

Detail Korea v4.0.21 (7 keluhan preview full): dermaga
platform lebar menyatu jalur; vegetasi+bukit belakang
Namsan musim dingin kecoklatan kusam+salju; vegetasi
malam gelap biru-hijau tua; gedung dasar sejajar menara
kecil (kaki di garis teras sama); lampu Namsan asli
(tiang biru-putih AQI, dek AQI, dasar magenta/hangat,
beacon merah); lampion event Korea terbaca menempel
tiang bollard. Preview full + detail-korea-1/2.

Prompt Final v4.0.21 (preview tersimpan, APK belum dibuat
sesuai aturan Wahyu): vegetasi digambar ulang hutan
siluet 4 lapis biru-teal-hutan rapat (puncak pinus
bertingkat bervariasi + tajuk gugur menyatu, kabut antar
lapis, musim kontinu, warna hidup); tembok/jalur
Hanyangdoseong dirampingkan dan dimundurkan ke lereng
(tidak menjorok), berakhir di dermaga/jembatan kayu
danau yang dikembalikan menyatu di bawah lereng
(riak + tiang + pagar tali). Kurva satu lengkung C
landai dari tangga teras ke dermaga (bukan S ekstrem),
tembok merlon top cap terang + bayangan flat + celah
panah, jalur/tangga sisi dalam, bollard emissive gate
jendela, lampion terbaca menempel tiang dan padam saat
hari biasa/cuaca ekstrem. Vegetasi 3-4 lapis organik
di-cache offscreen per (width,height,bucketKey), musim
lerp kontinu, cloudCover desaturasi + haze. Resolver
event multi-scene Korea/Jepang/Mercusuar/Langit:
EXACT_HOLIDAY/WINDOW_TRANSITION/NORMAL_DAY, tier
MAJOR/MINOR, satu event per scene anti bocor antar
negara, panel uji override Auto/Off/Major/Minor preset
per scene. Gunung, Namsan, pondasi, 5 cerobong kiri,
dan aset hari nasional dipertahankan. Iterasi lanjutan
atas penilaian Wahyu ("agak mendingan"): vegetasi
mundur total dari pondasi/teras (clearance kanan,
pohon menyusut jadi semak rendah di bawah muka teras)
sehingga gedung dasar + pondasi Namsan utuh terlihat;
tembok Hanyangdoseong satu lintasan kontinu dari teras
ke dermaga tanpa putus (clip dua lintasan lama dibuang,
kurva jalur mulai di tepi slab teras); dermaga/jembatan
kayu digambar ulang proporsional (papan melintang
berperspektif, balok sisi, tiang pancang berpasangan
masuk air + bayangan, pagar tali melengkung dua
tingkat); bukit/gunung belakang Namsan dibuat rimbun
rapat (hutan pinus bertingkat + tajuk membulat
mengikuti kontur kubah bukit di cache gunung).

## v4.0.21 — gunung gambar ulang flat berlapis + anti flicker/ngedim (preview)

Wahyu: "gambar ulang aja, daripada dibetulin susah",
dengan referensi gunung flat berlapis bersih. Gunung
Korea kini digambar ulang vektor utuh dari nol (bukan
tambal/inpaint aset, bukan Irworobongdo): siluet
pegunungan Korea alami berkarakter (puncak/bahu/lembah
asimetris bervariasi), warna kaya biru-teal-hijau hutan
3 lapisan kedalaman, faset lereng + lipatan spur +
strata + vegetasi lereng + batuan puncak, tekstur
lembut kontinu tidak polos. Pencahayaan siluet/faset
mengikuti sinar matahari dan bulan: sisi menghadap
sumber cahaya (azimut asli) terang hangat senja/perak
malam, sisi lawan gelap, rim punggungan menyala saat
sumber rendah, bergerak kontinu; overlay path faset
dari cache, ringan per frame. Punggungan belakang tiang satu Path kontinu,
tidak bolong. Dirender sekali ke cache statis per
ukuran layar; per frame satu drawBitmap bertint scene
(atmosfer siang/senja/malam/dingin interaktif).
Apartemen dipulihkan dari bitmap klip ketat di cache.
Aset lain dipertahankan semua (bulan/bintang gerak,
magpie hidup, matahari gradasi, cerobong kiri).

Flicker + ngedim: cache statis (tanpa gambar ulang
per frame/saveLayer), pacing 60<->30 dwell panjang,
frame gagal ditutup langit penuh tidak posting
parsial, fallback software hanya sesudah 3x canvas
hardware null, loop satu rantai guard generasi.
Blok 1-3 (prompt Wahyu): vegetasi segitiga seragam
dibuang menjadi 3-4 lapis organik vector flat (jauh
siluet berkabut perspektif, tengah tajuk asimetris
shading 2-3 tone, depan semak+rumput sway anchor),
warna lapis di-lerp kontinu antar musim
(vegetationSeasonMix: semi hijau muda, panas pekat,
gugur merah bata/oranye/kuning russet, dingin meredup
+ salju rapi). Jalan batu oval/kerikil dibuang,
diganti Hanyangdoseong: tembok batu berundak merlon+
top cap mengikuti lereng kontinu (clip save/restore,
tidak memotong pondasi), jalur setapak+anak tangga
pipih sisi dalam, bollard lampu teratur (siang mati,
malam hangat), lampion perayaan menempel tiang jalur
(lanternAttachMode, core+glow, mati bukan perayaan).
Hari libur Korea satu resolver solar+lunar
berprioritas (Seollal>Chuseok>Buddha/Yeondeunghoe>
Daeboreum>nasional>Dongji), 1 event aktif
activeHolidayId untuk lampion jalur+motif langit+
badge panel, crossfade H-1 0,65/H 1/H+1 0,45/H+2
perayaan besar 0,30, layangan ditahan saat lampion
jalur aktif. Tes 599/0.
Sensor cahaya DIBUANG total atas permintaan Wahyu
(takut ngebug ngedim/flicker): tidak ada dim dari lux.
Iterasi terakhir (referensi foto Namsan Wahyu):
komposisi Korea seperti foto — bukit Namsan landai
melengkung lebar berlapis hutan di bawah menara,
gunung latar landai, Namsan lebih pendek/gemuk
melengkung alami (skala 1,20x0,80 dari pangkal,
ujung antena 0,218->0,334h, dek ~0,52h, sisi tiang
cekung halus), menara kecil dekat di samping
(cx 0,715, skala 1,16x0,84). Warna kaya hidup:
palet gunung lebih jenuh, teal menara lebih hidup,
siang biru jernih, senja oranye jenuh, malam biru
tua lampu hangat. Efek matahari/bulan berjalan
diperkuat: wash cahaya lebar dari azimut asli,
faset/rim gunung+bukit lebih kuat, rim menara
hangat senja dan perak bulan. Overlay jendela dek/
glow/beacon/touch diselaraskan ke geometri baru.
Cache statis anti-flicker dan sensor cahaya dibuang
tetap. Tes 583/0, aset 45/45.
Menara samping dibagusin kaya foto referensi:
lattice ramping kaki lebar segitiga melengkung,
X-bracing jelas 8 tingkat, mast antena bertingkat
merah-putih + lengan silang, oranye-merah siang,
siluet rim hangat senja, beacon merah malam
berkedip halus berhalo, ujung di bawah dek Namsan,
dekat kiri Namsan di atas bukit.

## v4.0.20 — gunung tiga lapisan belakang Namsan (preview)

Screenshot HP Wahyu membuktikan gunung di belakang tiang Namsan
masih patah, dan siluet aset berupa deretan puncak kerucut/
segitiga berulang. Sabuk gunung kini digambar renderer sebagai
tiga lapisan kedalaman (jauh/tengah/bukit depan): puncak
tumpul/landai berbahu lebar, punggungan memanjang, lembah
asimetris, transisi belakang tiang satu Path kontinu tanpa
celah/seam, lipatan punggungan sekunder + faset lembut + grain
deterministik, haze bertingkat (jauh paling tebal). Atmosfer
empat waktu interaktif mengikuti elevasi matahari, musim,
awan, kabut, hujan/badai, dan AQI Seoul: siang hijau-kebiruan,
senja hangat-keunguan (bukan blok hitam), malam biru tua
berlapis, dingin berkabut siluet tetap terbaca. Setiap clip
lapisan save/restore terpisah; apartemen dipulihkan dari bitmap
terklip ketat sesudahnya. Namsan, menara kecil, apartemen,
pondasi, dan jalan tidak diubah; aset 45/45 cocok manifest.
Preview crop gunung + belakang tiang dulu, menunggu persetujuan
Wahyu sebelum APK/ZIP.

Lanjutan v4.0.20 — bulan + bintang bergerak astronomi: satu
sumber waktu aktif `effectiveTimeMs = realNow + scrubOffset`
(offset 0 saat simulasi mati; offset dijangkar saat target
scrub berubah lalu waktu efektif terus maju mengikuti dt,
tidak membeku di jam pilihan — akar bulan/bintang "jalan di
tempat"). Posisi bulan az/el Meeus murni di
`LiveLogic.moonAltAzDeg` dari effectiveTimeMs + koordinat
scene, tanpa clamp ketinggian chip fase yang dulu mengunci
bulan di dekat dek/tiang; di bawah horizon alpha 0. Bintang/
rasi terikat LST effectiveTimeMs + parallax pan/scroll sangat
tipis. Panel menampilkan waktu efektif yang sama dengan
renderer. Kelima cerobong apartemen dipindah ke sisi kiri
atap tiap blok (asap/bibir salju musiman ikut). Bukti preview
bulan 18:30 vs 22:30 + bintang dua jam malam; tes 572/0.

Lanjutan v4.0.20 — ranting + magpie hidup ikut angin: ayunan
satu pivot pangkal kiri atas untuk sprite ranting, daun, dan
anchor magpie (menempel persis, tidak melayang). Amplitudo
dari kecepatan+gust+badai asli/simulasi chip cuaca (tenang
~0,6 derajat, kencang ~2,2, badai maks 2,6); arah angin hanya
memodulasi tanda/kekuatan, tidak lagi menolkan gerak saat angin
utara/selatan. Daun bergetar/flutter per daun, magpie bob +
flick ekor/menoleh + napas ikut angin, sesekali terbang-
mendarat tetap, fenologi 4 musim dipertahankan. Bukti strip
angin lemah vs kencang; tes 581/0.

## v4.0.19 — gunung kanan tidak patah + bulan menyatu langit (preview)

Gunung kanan belakang Namsan: bentuk/tekstur aset asli 일월오봉도
v4.0.15 utuh, penyebab clipping patah diperbaiki (alpha kabut
gunung turun ke nol sebelum batas clip, kabut di belakang
pondasi/hutan/jalan, glow dek Namsan diklip ketat ke badan dek).
Bulan kini gradasi bergerak menyatu langit seperti matahari:
moonTint/moonAlpha/glowAlpha dari elevasi matahari + cloudCover
(smoothstep antar-stop, dihaluskan lerp/dt antar-frame, scrub
tanpa snap) — siang biru-keperakan tipis, senja krem-persik,
blue hour/malam krem-perak; permukaan 3 lapis vector flat lembut
tanpa kawah/bercak kasar, clip fase Path bersih, tanpa cincin
halo/rim tajam, soft cloud occlusion di depan cakram, gerbang
separasi sudut agar tidak bertumpuk matahari (18:31/19:22 aman),
z-order di belakang tiang/dek/gunung, save/restore berpasangan.
Fase Meeus offline + posisi alt/az asli dipertahankan. Preview
hemat data dulu, menunggu persetujuan Wahyu sebelum APK/ZIP.

## v4.0.18 — konteks scene satu suara + reset chip otoritatif (preview)

Dua bug krusial audit: (1) konteks scene tunggal di LiveLogic
(negara, koordinat, zona waktu, jam, tanggal, terbit/tenggelam,
saat efemeris) dipakai terang langit, lampu, matahari gradasi,
bulan, bintang, dan planet — chip Korea/Jepang saja mengubah
semuanya ke Seoul/Tokyo, tidak campur lokasi perangkat; putar
tahun menggeser efemeris kontinu tanpa lompat batas bulan.
(2) Chip yang memaksa konteks (Kasagumo/Hwangsa/Embun pagi,
bulan istimewa/gerhana, hari libur) menyimpan keadaan sebelum
paksa dan pilihan "Asli" memulihkannya utuh; chip negara
membersihkan bulan lama, bulan Asli membersihkan musim, Salju
lalu Semi tidak salju di semi, Kasagumo lalu Korea statusnya
jujur, chip jam ter-highlight. Visual v4.0.17 yang disetujui
tidak diubah. Preview hemat data dulu, menunggu persetujuan
Wahyu sebelum APK/ZIP.

## v4.0.17 — audit bug langit/Namsan/area bawah (preview)

Perbaikan dari screenshot HP Wahyu: matahari berupa gradasi cahaya menyatu langit (tanpa wujud cakram bulat) dan tidak
muncul malam/bertumpuk bulan (terbit-tenggelam simulasi sinkron tanggal wakil
musim), bulan core glow tanpa cincin halo lebar, gradasi langit lebih hidup,
kepala Namsan 2D vector flat berisi berundak dengan lampu hanya di grid
jendela (tanpa balok hijau bocor/cincin kaku), ring tengah tiang menyatu,
menara kecil lattice lebih jelas, kabut gunung full-width (gunung kanan tidak
terpotong, gunung aset asli v4.0.15 tetap), pita kabut/salju horizontal
dilembutkan, cerobong trapesium menyatu atap + asap lembut, batu pijakan
renggang natural, magpie di celah ranting, layangan menghindari matahari.
Preview hemat data dulu, menunggu persetujuan Wahyu sebelum APK/ZIP.

## v4.0.16 — pondasi Namsan + cerobong apartemen + batu pijakan (preview)

Living Geographic Ambience, aset 100%, atas/tengah Namsan +
menara samping v4.0.12 tidak diubah, hari libur anti-numpuk
v4.0.15 dipertahankan. Pondasi/teras dasar Namsan dikembalikan
utuh seperti v4.0.11 (slab, muka pondasi, railing tipis tepi
depan, tangga sisi) digambar di atas overlay lereng agar tidak
terpotong. Lima blok apartemen: cerobong gelap tengah atap +
kepulan asap pemanas musim dingin ikut angin asli (mekanisme
lama dipertahankan), bibir salju atap mengikuti akumulasi
0..1 tanpa menimpa cerobong, barisan pinus tegas dua baris di
depan kaki apartemen. Pita hijau datar horizontal di bawah
apartemen dihilangkan: tepi atas hutan feather gradasi
vertikal halus, warna band jauh diselaraskan, batang pinus
tersembunyi di balik tajuk (nol serpihan cokelat vertikal).
Jalan switchback bukan pita krem rata lagi: badan tanah
menyatu lereng + batu pijakan oval muted berpasangan/
berirama mengecil ke jauh (depth taper) + tepi vegetasi semak
halus ikut fenologi, warna siang/senja/malam/dingin/hujan
tetap kalem, ujung atas menyatu teras, bawah menyambung
dermaga. Sapuan cahaya hangat senja/pagi di lereng, lembah
bergradasi atmosferik. Status: **preview hemat data menunggu
persetujuan Wahyu** — APK/ZIP belum dibuat.

## v4.0.15 — jalan ramping taper + hutan low-contrast (preview)

Living Geographic Ambience, aset 100%, Namsan/menara samping
tidak diubah. Jalan switchback dipangkas lagi menjadi lebar
efektif ~60% v4.0.13 (walking trail) dengan depth taper
ramping di atas dekat teras, sedikit lebar di bawah dekat
dermaga, kurva landai, warna warm muted stone/earth siang,
tint senja biru-ungu, slate/taupe malam hanya terang di pool
lampu, muted snow-slate dingin (salju tepi tebal, tengah
terinjak tipis), lembap hujan tanpa genangan, curb sangat
tipis, ujung atas tuck-in landing teras dan ujung bawah
menyatu papan dermaga + bayangan kontak. Tajuk pohon gugur
tanpa lingkaran/oval/titik berulang: siluet organik
multi-cluster pipih melebar low-contrast terintegrasi lereng,
klaster terbatas tepi koridor/pantai, fenologi kontinu sinkron
ranting + panel, mekar alpha terkendali. Salju pinus nol
chevron, tudung lembut sebagian tajuk pudar ke belakang.
Senja shadow indigo lembah + rim hangat sangat tipis punggung
bukit; malam gradasi biru-hijau siluet berlapis. Radius
pendaran 6 lampu dikecilkan fokus pool of light, siang mati.
Hari libur Korea anti-numpuk jalan baru/lampu/dermaga/jendela,
satu tema aktif (+transisi pendahulu), redup alpha+saturasi
cuaca; lentera teratai kelopak membulat lebih kecil saturasi
turun soft glow, hanji Seollal luminansi lembut, hanabi garis/
alpha dikurangi ringan elegan + pantulan terpecah, Sinterklas
hanya `nightF > 0.45`. Status: **preview hemat data menunggu
persetujuan Wahyu** — APK/ZIP belum dibuat.

## v4.0.14 — koreksi area bawah + hari libur Korea anti-numpuk (preview)

Konsep resmi **Living Geographic Ambience** (nama/package tetap):
aset biner dipertahankan 100%, Namsan/menara samping v4.0.12
tidak diubah. Koreksi preview v4.0.13: kanopi pohon gugur
bola/bakso diganti multi-lobus lembut sedikit meruncing tidak
simetris berskala proporsional (fenologi kontinu tetap sinkron
ranting kiri atas + panel simulasi, mekar/gugur alpha
terkendali); jalan switchback dirampingkan ~21% dengan warna
warm muted stone/sand kalem + curb tipis, 6 lampu digeser
mengikuti tepi luar koridor baru tetap soft falloff; pola salju
chevron `^` dibuang total diganti tudung/sapuan salju lembut
gradasi alpha rendah di sebagian tajuk pinus; senja ambient
bergradasi hangat di atas lereng ke biru-ungu lembut di
bayangan (bukan blok gelap datar); dermaga/danau dipertahankan.
Semua motif hari libur Korea diaudit anti-numpuk: lampion
Seollal/bangpaeyeon, cheongsachorong + Harvest Moon + tupai
Chuseok, lentera teratai Buddha/Baekjung, Taegeukgi teras,
flypast Gwangbokjeol, pinus Natal + Sinterklas malam, hanabi
Tahun Baru, motif pendahulu, dan bunga tepi danau digeser/
diverifikasi tidak menutupi badan jalan, tiang lampu, papan
dermaga, atau jendela apartemen; pendaran hanji soft falloff,
lentera teratai mengapung ikut riak + pantulan samar, pantulan
hanabi terpecah riak, dan semua motif meredup mengikuti hujan
deras/badai/kabut pekat. Hanya satu tema hari besar aktif
kalender Asia/Seoul. Status: **preview hemat data menunggu
persetujuan Wahyu** — APK/ZIP belum dibuat.

## v4.0.13 — hutan berlapis, pohon gugur fenologi, jalan & danau Korea (preview)

Namsan + menara samping v4.0.12 tidak diubah. Area bawah scene
Korea digambar ulang sebagai overlay vektor di renderer di atas
aset KR asli (aset biner tidak dirender ulang/diubah): hutan tiga
lapisan kedalaman (jauh kecil pudar di celah apartemen, tengah
klaster bervariasi dengan celah bayangan, depan tegas dengan
jarak aman dari koridor jalan/dermaga) campuran pinus evergreen
dan pohon gugur maple/ginkgo/sakura bukit. Pohon gugur mengikuti
fenologi tahunan kontinu yang sama dengan ranting kiri atas
(`LiveLogic.phenology`/`lushFactor`/`yellowingFactor`/
`autumnPeakFactor`/`canopyScale` lewat `effDoy()`): gundul
Des–Jan, kuncup Feb–awal Mar, mekar blush akhir Mar–Apr, hijau
muda Mei–Jun, rimbun Jul–Agu, menguning Sep, merah-oranye-emas
Okt–pertengahan Nov, menipis akhir Nov — sinkron slider bulan,
chip vegetasi, dan putar musim panel simulasi. Jalan switchback
permukaan pasir/batu hangat bersih bergradasi lembut + curb rapi
(tanpa coretan lama), lembap saat hujan, salju tipis mengikuti
akumulasi persisten; 6 lampu taman persis tepi luar tikungan
dengan pendaran radial soft falloff memudar ke alpha 0 (halo
lingkaran bertepi keras dibuang) + pool of light di jalan.
Dermaga kayu gradasi hangat, tiang masuk air dengan riak kontak.
Danau gradasi kedalaman, garis pantai semak/batu tidak rata +
bayangan tebing, riak bervariasi mengikuti angin, pantulan
malam vertikal samar terpecah riak dan pantulan langit/matahari
siang-senja. Status: **preview hemat data menunggu persetujuan
Wahyu** — APK/ZIP belum dibuat.

## v4.0.12 — penyempurnaan proporsi/detail Namsan vector flat (preview)

Penyempurnaan saja, gaya vector flat v4.0.11 dipertahankan persis dan
fitur/aset lain tidak disentuh. Gedung dasar sekarang berundak (sayap
kiri lebih rendah, blok utama lebih tinggi) dengan rim atap bersih dan
drum kaca teal gelap proporsional di kaki tiang; tiang biru muda
highlight kiri bertahap + strip bayangan tipis tepi kanan; cincin
platform menjadi sepasang cincin tipis + railing halus; dek bawah
jelas lebih lebar dari dek atas dengan rim pembatas tipis dan mahkota
putih tipis; antena segmen merah-krem meruncing mulus simetris ujung
tajam. Menara samping satu gaya yang sama (~48% Namsan) dengan
garis/outline lebih tipis dari Namsan dan kaki memudar menyatu di
balik bukit. Pencahayaan dihaluskan: siang bersih, senja siluet +
rim matahari halus (termasuk antena/gedung/menara samping), malam
shaft + titik dek bawah warna AQI Seoul, dek atas hangat, gedung
pendaran hangat tipis, lampu merah kelip tidak kebesaran; salju tipis
hanya di slab dek/mahkota/atap/cincin; kabut membuat kontras kedua
menara memudar mengikuti `smoothFogF`. Status: **preview menunggu
persetujuan Wahyu** — APK/ZIP final belum dibuat, aset biner belum
dipulihkan/diverifikasi dari ZIP/APK v4.0.11.

## v4.0.11 — Namsan versi vector flat

Atas referensi vector Wahyu ("Nih versi vectornya kurang lebih
begini") + "Bentuk harus sama untuk Namsan dan sampingnya": Namsan
digambar ulang gaya **ikon vector flat bersih** — dek teal dua
tingkat dengan **jendela titik-titik** grid, antena **segmen
merah-krem solid meruncing** (bukan lattice), tiang biru muda polos
dengan highlight kiri, cincin platform kecil gelap, gedung dasar
**garis-garis horizontal** teal, outline halus di semua bentuk.
**Menara samping satu gaya vector yang sama**: mast segmen
merah-putih solid, badan lattice flat garis bersih pita warna
bergantian, cincin kecil, tetap kecil proporsional ~48% Namsan.
Malam shaft warna AQI Seoul + titik jendela menyala (bawah AQI,
atas hangat) + lampu merah antena; senja siluet oranye; musim
dingin salju tipis di slab dek/mahkota/atap/cincin. Bentuk digambar
ulang sendiri sebagai inspirasi, gambar stok ber-watermark tidak
ditempel. Aset identik v4.0.10; diff SceneRenderer + build script +
README.

## v4.0.10 — Namsan lebih detail + menara samping dikecilkan

Revisi atas kata Wahyu sesudah preview v4.0.9 ("Masih kurang detail.
Pokoknya kudu kaya gini bentuknya proporsional juga. Menara samping
namsan tower yang kecil itu juga jangan kegedean") dengan 8 foto
referensi baru. Dek observasi sekarang **dua baris jendela per tingkat**
(bawah lebar, atas sempit) dengan rim cakram atas/bawah, mullion rapat
14 kolom, dan gradasi silinder; teras mahkota putih berrailing dengan
kotak alat/kubah kecil; antena lattice merah pangkal lebar + panel
putih bertitik + mast 5 segmen merah-putih + 3 palang silang; cincin
platform **ganda** berkandang tegak dengan dua piringan satelit; tiang
lebih ramping dengan highlight/bayangan/sambungan panel; gedung dasar
**sirip perunggu tegak** di depan pita kaca 4 lantai, railing teras
atap, drum kaca teal melingkari kaki tiang, sayap kiri bertangga.
Malam rim cyan di bawah dek + antena terfloodlight hangat, shaft tetap
warna AQI Seoul. **Menara transmisi samping dikecilkan proporsional**:
puncak setinggi dek bawah Namsan, tinggi ~48% Namsan (v4.0.9 66%
kegedean), kaki sempit, garis tipis, cincin kecil + piringan kaki,
lampu merah 3 tingkat. Aset identik v4.0.9; diff SceneRenderer +
LiveLogic (rasio menara) + tests + build script + README.

## v4.0.9 — Namsan Tower rombak persis referensi foto

Atas permintaan Wahyu 2026-12-18 pagi dengan 10 foto referensi Namsan:
tower lama (dek kerucut merah) dibuang dari aset `KR.png`/`KR-lamps.png`
dan digambar ulang vektor Sailfish flat di renderer
(`drawNamsan409`/`drawSecondTower409`), menyatu scene Korea, bukan
tempelan foto. Tiang putih ramping silinder dengan highlight/bayangan
sisi dan sambungan panel, dek observasi silinder bertingkat (tingkat
bawah lebih lebar dengan pita jendela keliling + mullion, balkon rim,
tingkat atas lebih sempit berjendela hangat malam), mahkota putih
bertingkat, antena lattice merah-putih dua tingkat + mast bersegmen
dengan palang silang dan lampu merah titik kelap-kelip di beberapa
tingkat malam, cincin platform railing + kaca di 3/4 turun tiang,
gedung dasar multi-lantai 4 lantai jendela berbaris + kanopi pintu +
kotak atap. Menara transmisi lattice kedua yang lebih pendek
(~56% tinggi Namsan) di kiri belakang apartemen, merah-putih siang,
lampu merah malam, kaki tertutup gunung/apartemen. Malam shaft
menyala gradasi warna AQI Seoul (biru baik, hijau sedang, kuning
buruk, merah sangat buruk) + dek AQI + gedung dasar lampu
hangat/merah muda samar; senja/fajar matahari di horizon jadi siluet
oranye dengan rim hangat sisi matahari (`LiveLogic.namsanSilhouette409`);
musim dingin kelabu-biru + salju tipis rim dek/atap/cincin. Gunung
일월오봉도, jalan switchback + lampu jalur, apartemen tanpa balkon/AC,
asap pemanas, sakura satu dahan, bendera teras hari libur, denyut
sentuh Namsan, dan azimuth asli dipertahankan; aurora/pasang surut
tidak dikembalikan. Uji otomatis 511 pemeriksaan, 0 gagal.

## Status repo — baca ini dulu

- Branch **`backup-v4.0.11`** adalah source teks terbaru (33 file teks:
  15 Java, manifest, resource XML, tests, script build, dokumen) plus
  [`HANDOVER.md`](https://github.com/kawan-e9/sailfishlivewallpaper/blob/backup-v4.0.11/HANDOVER.md)
  untuk melanjutkan pengembangan di akun Muse lain tanpa render ulang:
  <https://github.com/kawan-e9/sailfishlivewallpaper/tree/backup-v4.0.11>
- Branch `main` masih memuat source lama **v2.5** + landing GitHub Pages.
  README di `main` sudah diperbarui ke keadaan v4.0.11, tetapi source di
  `main` **bukan** versi terbaru — jangan build dari `main` untuk v4.0.11.
- Snapshot GitHub hanya menerima teks UTF-8, jadi branch cadangan **tidak**
  berisi 44 aset biner (±81 MB, sengaja maksimal 50–100 MB supaya tidak
  pixelated), APK/ZIP hasil build, dan keystore/password (tidak pernah
  di-push, jangan pernah diminta/dikirim lewat chat atau GitHub).
- Untuk build ulang persis: ambil branch `backup-v4.0.11`, pulihkan aset
  biner dari APK/ZIP v4.0.11 (ekstrak `assets/` ke `app/src/main/assets/`),
  lalu cocokkan SHA256 terhadap
  [`ASSETS-MANIFEST.txt`](https://github.com/kawan-e9/sailfishlivewallpaper/blob/backup-v4.0.11/ASSETS-MANIFEST.txt).
  Tanpa keystore yang sama, APK hasil build tidak bisa menimpa instalasi
  yang sudah ada (harus uninstall dulu; Play Protect mungkin memperingatkan
  developer belum dikenal karena kunci debug lokal).

## Tiga lanskap

Hanya tiga lanskap final. Data live (pesawat, hari libur, kalender musim,
jam scene) mengikuti **negara lanskap yang dipilih**, bukan GPS pengguna;
cuaca utama mengikuti lokasi asli kecuali simulasi dipilih. Negara lain
jatuh ke Mercusuar.

### Korea — Namsan Tower, Seoul

- Namsan Tower gaya vector flat (v4.0.11): dek teal dua tingkat jendela
  titik-titik menyala mengikuti kualitas udara Seoul live (biru baik,
  hijau sedang, kuning buruk, merah sangat buruk), antena segmen
  merah-krem solid, tiang biru muda polos, gedung dasar garis horizontal
  teal, plus menara samping satu gaya vector yang sama, kecil
  proporsional ~48% Namsan, lampu merah kedua menara berkelip malam.
- Pegunungan asimetris lima puncak gaya 일월오봉도 (Irwolobongdo); kabut
  gunung hanya muncul saat berkabut/visibilitas rendah, puncak tetap terbaca.
- Apartemen Seoul tanpa balkon/AC; jendela menyala satu-satu saat senja dan
  mati satu-satu lewat tengah malam Seoul; asap pemanas musim dingin naik
  pelan tertiup angin.
- Jalan setapak switchback berwarna merata dari teras Namsan ke dermaga
  danau, enam lampu taman persis di tepi jalan, tidak menyentuh gedung/tower.
- Satu dahan sakura yang sama di pojok kiri atas berubah semua musim:
  kuncup → mekar → daun muda → rimbun → warna gugur → gundul, per bulan
  secara kontinu. Magpie bertengger di tengah ranting, menoleh, melompat
  kecil, lalu sesekali terbang ke atas menghilang.
- Binatang musiman: layang-layang (semi), capung (panas), angsa migran
  formasi V (gugur); musim dingin tanpa binatang tambahan.
- Hwangsa (debu kuning) live dari PM10 Seoul: langit kekuningan kusam,
  partikel debu ikut angin, matahari/bulan kusam; hujan membilasnya.
- Hari libur nasional + tradisional Korea interaktif: Taegeukgi di teras
  Namsan mengikuti angin asli (setengah tiang Hyeonchungil), lampion kotak
  Seollal digantung dahan kiri atas, bangpaeyeon, lentera teratai Hari
  Buddha, flypast 3 jet mungil menarik Taegeukgi Gwangbokjeol 15 Agustus
  10.00–10.02 Seoul (pesawat komersil di-skip 09.59–10.03), Harvest Moon +
  tupai Chuseok, dancheong Hangeul malam, Sinterklas kecil malam Natal
  (tanpa gereja/salib), kembang api tahun baru memuncak tepat 00.00.
  Motif hari libur dipasang bertahap 2 hari sebelum dan dibongkar sesudahnya.

### Jepang — Fuji, torii, danau

- Gunung Fuji lebar landai seperti referensi Wahyu: lereng cekung, kawah
  dangkal kecil, tudung salju besar kiri putih/kanan biru muda, garis salju
  bergerigi asimetris, badan biru slate. Garis lereng tidak menembus torii.
- Torii asli sejajar sumbu Fuji, kaki utuh masuk danau, pantulan mengikuti
  riak angin; kabut sangat tipis di atas air.
- Satu lentera batu kasuga-doro kanan bawah, api berkelip mengikuti angin.
- Sakura musiman satu kerangka yang sama (bunga/daun/momiji per helai,
  dingin gundul); blekok terbang halus. Tanpa menara Jepang (tidak ada
  Tokyo Tower/Skytree/pagoda) dan tanpa pulau pinus.
- Kasagumo (awan topi Fuji) interaktif membaca ramalan cuaca kawasan Fuji
  disilang-periksa JMA Shizuoka; tidak semua musim, tidak saat salju/badai.
- Hari libur nasional + tradisional Jepang interaktif: kadomatsu Shogatsu,
  koinobori Golden Week ikut angin, toro nagashi Obon, Tanabata dengan
  Bima Sakti/Vega/Altair, hanabi Omisoka lanjut Shogatsu, Hinomaru hanya
  hari libur nasional, dan lain-lain. Kalender Asia/Tokyo.

### Mercusuar

- Menara ramping pita merah-putih rapi, sorot halus memudar ke laut,
  gunung gaya Hallasan/Bukhansan berfaset, hutan pinus dua baris, karang
  berfaset + buih berdenyut, kapal berlayar pelan dengan wake, camar
  formasi longgar. Langit/kalender mengikuti lokasi asli pengguna.

## Yang baru di versi terakhir

### v4.0.8 — ramalan tidak lama mengambil data

Tombol "Putar ramalan cuaca asli 24 jam" dulu bisa lama sekali di toast
"Ramalan belum tersimpan · mengambil data dulu": ramalan hanya ditulis
fetch utama, tetapi tombolnya memanggil refresh yang ter-throttle TTL cuaca
10 menit, jadi cuaca segar tapi csv kosong = tidak mengambil apa-apa sampai
TTL lewat. Sekarang ada jalur cepat khusus ramalan (permintaan hourly ringan
2 hari, bypass throttle, single-flight), prefetch saat aplikasi dibuka,
data datang putaran langsung mulai sendiri, ramalan basi tetap diputar
sambil disegarkan, dan csv selalu utuh 25 baris. Gagal internet = pesan
jelas, bukan toast menggantung.

### v4.0.7 — mesin lancar + widget

Penyebab wallpaper terpasang patah-patah ketemu: canvas software CPU
full-screen, sedangkan pratinjau aplikasi sudah GPU. Sekarang canvas
hardware GPU (`lockHardwareCanvas`, fallback software permanen bila gagal),
thread render khusus (frame loop tidak berebut main thread/UI/GC), pacing
adaptif 60↔30 fps **rata** dari EMA waktu draw (30 rata lebih mulus daripada
60 tidak teratur), sprite fase bulan ter-cache, alokasi per frame dipotong.
Ditambah **widget layar utama**: jam + tanggal hidup, tempat + suhu +
kondisi cuaca live, lanskap + musim + hari besar/fase bulan; ketuk widget
membuka aplikasi. Pasang: tekan lama layar utama → Widget → Sailfish Live
Wallpaper.

### v4.0.6 — fenologi suhu, ramalan, meteor, ekologi, sentuhan

Fenologi digeser anomali suhu asli (semi hangat mekar lebih awal, gugur
hangat tertunda, maks ±7 hari), putar ramalan cuaca asli 24 jam dalam
60 detik, hujan meteor tanggal puncak asli (Perseid 12 Agu, Geminid 14 Des,
Quadrantid, Lyrid, Eta Aquariid, Orionid, Leonid, Ursid), hari libur
bertahap, binatang ekologi (capung tidak keluar pagi dingin, berteduh siang
terik, fatamorgana panas samar), METAR RKSI/RJTT jadi visual kabut,
pesawat kedua lebih jauh/kecil dengan heading/ketinggian asli, rasi
sidereal alt/az asli (Cassiopeia, Segitiga Musim Panas, Gemini, Leo selain
Biduk/Orion), dan sentuhan halus berdenyut (ketuk magpie melompat, Namsan
denyut warna AQI, lentera pendaran hangat, air glitter) — tanpa parallax,
tanpa kartu info, tanpa lingkaran riak.

### v4.0.5 — tekstur bulan

Maria oval keras "kaya kuki cookies" diganti sprite luminansi sekali-render:
maria asli bergerombol bercak kecil berblur, speckle dataran tinggi, kawah
Tycho/Copernicus/Kepler/Aristarchus samar, limb darkening, terminator
bergradasi lembut tanpa lingkaran sisi gelap. Warna biasa/harvest/blood/
strawberry/blue/red moon memakai tekstur halus yang sama.

### v4.0.4 — antisipasi hujan, gerhana, bulan istimewa, panel Sunlitt

Langit mengantisipasi hujan dari tren tekanan 3 jam + peluang hujan 2 jam
(awan menebal, lampu senja awal; tekanan naik = membersih bertahap),
kebasahan permukaan mengering ±2,5 jam sesudah hujan (bukan genangan),
tumpukan salju persisten di disk antar-restart, sensor cahaya dibuang total, tidak ada dim lux
+ baterai lemah memperlambat frame. Gerhana bulan total asli 3 Maret 2026
dan 31 Desember 2028 + chip simulasi gerhana. Simulasi Blood Moon,
Strawberry Moon, Blue Moon, Red Moon di panel. Panel GeoAstro gaya
Sunlitt/Solar Watch/Sun Seeker: golden hour, blue hour, elevasi + azimuth
sekarang, azimuth terbit/tenggelam bergeser musim, keselarasan landmark.

### v4.0.3 — azimuth asli

Posisi matahari dan bulan dari alt/az efemeris asli NOAA/Meeus di koordinat
scene (Korea Seoul, Jepang Tokyo, Mercusuar lokasi asli). Titik
terbit/tenggelam bergeser musim, ketinggian tengah hari ikut asli, bulan di
bawah cakrawala memang tidak digambar. Matahari/bulan tetap bergantian
dengan jeda senja, tidak pernah tampil bersama.

### v4.0.1 — putar perpindahan musim

Tombol "Putar perpindahan musim 1 tahun (60 detik)": fenologi pecahan maju
kontinu dari puncak gugur → gundul → kuncup → mekar → rimbun → gugur lagi,
berputar terus, bisa dijeda di tanggal yang sama. Hanya pratinjau aplikasi.

### v4.0.0 — suplemen cuaca, smoothing, performa

Hwangsa live PM10, hujan membilas debu, badai membuat burung/magpie/
pesawat/kapal berlindung, mendung hitam meredupkan matahari/bulan dan
menyalakan lampu siang hari, kilat difus di balik lanskap, smoothing cuaca
berbasis dt, batas partikel performa, badge panel MODE SIMULASI AKTIF /
DATA CUACA ASLI.

> Catatan: **v4.0.2 dianggap belum dibuat** atas permintaan Wahyu — aurora
> dan pasang surut ditolak ("aneh banget") dan tidak dikembalikan dalam
> bentuk apa pun. Salju Fuji musiman, slider salju/Hwangsa, dan hantu/obake
> juga ditolak/tidak dibuat.

## Fitur lengkap

### Langit dan astronomi

- Azimuth/elevasi matahari-bulan asli per scene; warna langit per musim dan
  per jam berubah halus; lampu kota menyala bertahap mengikuti elevasi.
- Fase bulan asli dengan tekstur maria halus dan terminator bergradasi;
  bulan baru kosong tanpa outline; warna keemasan dekat horizon; Harvest
  Moon Chuseok lebih besar dan emas.
- Bintang katalog RA/deklinasi diproyeksikan alt/az sidereal asli, hanya
  malam cerah; Bima Sakti mengikuti LST; rasi Cassiopeia, Segitiga Musim
  Panas, Gemini, Leo, Biduk, Orion tampil berganti musim/jam.
- Planet Venus/Mars/Jupiter/Saturnus steady; ISS visual mengikuti alt/az
  live malam cerah (tanpa data segar tidak digambar); bintang jatuh
  sesekali, memuncak di tanggal hujan meteor asli; gerhana bulan tanggal
  pasti; golden/blue hour + landmark di panel GeoAstro.

### Cuaca live

- Open-Meteo (cadangan MET Norway dan fallback berlapis multi-provider +
  circuit breaker): kode cuaca, awan berlapis rendah/sedang/tinggi, angin/
  arah/gust, nowcast hujan, UV, PM2.5/PM10/AQI, pollen, kelembapan,
  visibilitas, titik embun, peluang hujan, tekanan, angin 80/120 m.
- Hujan/salju/kabut/badai/Hwangsa digambar mengikuti intensitas asli;
  salju menumpuk kontinu di atap/teras/jalur/pucuk pinus/tanah (Jepang:
  kasagi torii), bertahan saat beku, mencair saat hangat; ranting sakura
  Korea tetap tanpa salju. Kilat hanya kelep difus, bukan sambaran garis.
- Langit mengantisipasi hujan, kebasahan mengering, embun pagi, bayangan
  awan tipis, kabut gunung saat visibilitas rendah, METAR bandara
  RKSI/RJTT menyilang-periksa kabut scene Korea/Jepang.
- Smoothing cuaca berbasis dt supaya transisi natural, tidak ngejeglak;
  chip simulasi otoritatif dan langsung terlihat.

### Pesawat, roket, helikopter, kapal

- Pesawat asli OpenSky/adsb.fi mengikuti negara lanskap: dua pesawat
  (utama + kedua lebih jauh), callsign kecil + ucapan hari libur pendek
  Hangul/kanji-kana di bawahnya, contrail memudar ikut angin, lampu
  navigasi malam, lintasan dikunci per pass supaya tidak teleport.
- Roket kecil meluncur dari belakang pegunungan Korea dan helikopter,
  bergantian tiap 2 jam; kapal Mercusuar berlayar pelan dengan wake.
  Badai/hujan deras: burung, magpie, pesawat radar, dan kapal berlindung.

### Panel aplikasi dan simulasi

Panel hanya di aplikasi — **tidak ada kartu info di wallpaper terpasang**.
Isi panel: status data live, GeoAstro (koordinat, azimuth/elevasi,
golden/blue hour, sidereal, purnama/bulan baru), dan simulasi lengkap
dalam 4 grup bernomor dengan bar navigasi melayang ↑ Atas / ◎ Simulasi /
↓ Bawah:

- Chip negara/lanskap, cuaca (termasuk Hwangsa, kasagumo), fase bulan,
  bulan istimewa, gerhana, musim, hari libur Korea/Jepang.
- Slider jam, slider bulan, chip vegetasi 12 bulan, slider peneduh ikon.
- Putar gerak 1 hari (60 detik), putar perpindahan musim 1 tahun
  (60 detik), putar ramalan cuaca asli 24 jam (60 detik), Reset.
- Badge MODE SIMULASI AKTIF / DATA CUACA ASLI. Simulasi hanya pratinjau
  aplikasi; wallpaper terpasang selalu data asli.
- Pratinjau anti-lag maks 30 fps, berhenti saat panel ditutup.

### Widget

Widget layar utama terpisah: jam + tanggal hidup sendiri, tempat + suhu +
kondisi cuaca live, lanskap + musim + hari besar scene (atau fase bulan),
ketuk membuka aplikasi. Update dari refresh cuaca + tick 15 menit + periode
sistem 30 menit. Pasang: tekan lama layar utama → Widget → Sailfish Live
Wallpaper.

### Mesin render dan latar belakang

- Canvas hardware GPU + thread render khusus + pacing adaptif 60↔30 fps
  rata; pratinjau aplikasi maks 30 fps; 0 fps saat layar mati/offscreen.
- Sensor cahaya membuat scene ikut redup di ruangan gelap; baterai lemah/
  hemat menurunkan frame bertahap dan mengurangi partikel.
- Scheduler hemat: alarm inexact 15 menit + JobScheduler persisten +
  receiver boot/package-replaced + refresh saat wallpaper terlihat.
  Tanpa exact alarm boros per menit. Cache TTL cuaca 10 menit,
  pesawat/ISS 5 menit, backoff, skip jaringan saat layar mati/doze.
- Prewarm bitmap async, decode langsung lebar target, sprite per lebar
  tampil, release/onTrimMemory; aset maksimal tetapi decode diskalakan
  layar sehingga memori terbatas.

### Sumber data

Sumber gratis tanpa API key: Open-Meteo, MET Norway, adsb.fi, OpenSky,
Nager.Date, JMA Shizuoka, METAR aviationweather.gov, sunrise-sunset.org,
wheretheiss.at, NOAA SWPC. Adapter ber-key bersifat opsional dan hanya
aktif bila pengguna mengisi key sendiri di panel atau URL proxy HTTPS;
tidak ada API key rahasia di source/APK/GitHub. Detail di
[`DATA_SOURCES.md`](https://github.com/kawan-e9/sailfishlivewallpaper/blob/backup-v4.0.11/DATA_SOURCES.md).

## Cara pakai

1. Pasang APK v4.0.11, lalu tetapkan sebagai live wallpaper
   (Pengaturan → Wallpaper → Sailfish Live Wallpaper, atau dari aplikasi).
2. Buka aplikasi untuk memilih lanskap Korea/Jepang/Mercusuar, melihat
   panel data live, dan mencoba simulasi. Wallpaper terpasang selalu
   mengikuti data asli; simulasi hanya pratinjau.
3. Widget (opsional): tekan lama layar utama → Widget → Sailfish Live
   Wallpaper.
4. Baterai: di Samsung One UI, Pengaturan → Aplikasi → Sailfish Live
   Wallpaper → Baterai → **Tanpa batas**. Di vivo OriginOS, izinkan
   auto-start + background running dan kunci aplikasi di recent apps.
   Tanpa itu sistem bisa membunuh wallpaper dan data live berhenti segar.
5. Sesudah update, buka aplikasi sebentar supaya ramalan 24 jam ter-prefetch;
   sesudah itu tombol putar ramalan langsung jalan.

## Build dari source

```bash
# Ambil branch source terbaru
git clone -b backup-v4.0.11 https://github.com/kawan-e9/sailfishlivewallpaper.git
cd sailfishlivewallpaper

# Pulihkan 44 aset biner dari APK/ZIP v4.0.11 ke app/src/main/assets/,
# lalu verifikasi SHA256 terhadap ASSETS-MANIFEST.txt

./run-tests.sh    # 511 pemeriksaan logika
./build-apk.sh    # -> dist/Sailfish-Live-Wallpaper-v4.0.11.apk
```

Toolchain yang dipakai: Temurin JDK 17, Android build-tools 35, platform
android-35. `build-apk.sh` membaca `TOOLCHAIN_ROOT` (default
`~/workspace/.build-kawan` dengan `jdk/`, `bt/android-15/`,
`plat/android-35/android.jar`); sesuaikan env bila toolchain berbeda.
Untuk revisi apa pun naikkan versionCode di atas 142 dan samakan
versionName, nama file output, judul panel, dan entri README.

Struktur source di branch `backup-v4.0.11`:

```text
app/src/main/java/id/wahyu/sailfishwallpaper/
  MainActivity.java            panel aplikasi + simulasi
  SailfishWallpaperService.java  engine wallpaper (GPU, thread render)
  SceneRenderer.java           renderer tiga lanskap
  LiveEngine.java / LiveState.java  mesin data live + snapshot
  Weather.java                 cuaca, ramalan, Hwangsa, METAR
  DataProviders.java           provider live + fallback + circuit breaker
  AstroOffline.java / GeoAstro.java  astronomi NOAA/Meeus, panel GeoAstro
  LiveLogic.java               logika murni (diuji otomatis)
  LiveScheduler.java / LiveJobService.java / LiveTickReceiver.java
  SailfishWidgetProvider.java  widget layar utama
tests/LiveLogicTest.java       511 pemeriksaan
build-apk.sh / run-tests.sh
HANDOVER.md                    catatan lanjut pengembangan akun lain
ASSETS-MANIFEST.txt            daftar 44 aset biner + SHA256
DATA_SOURCES.md                sumber data live
BACKUP-GITHUB.md               catatan cadangan branch ini
```

## Keputusan desain yang dipertahankan

- Nama tetap **Sailfish Live Wallpaper**, package tetap
  `id.wahyu.sailfishwallpaper`, hanya tiga lanskap Korea/Jepang/Mercusuar.
- Tanpa parallax sentuh, tanpa kartu info di wallpaper, tanpa efek
  bulat-bulat/riak lingkaran, tanpa genangan, tanpa kupu-kupu siang.
- Aurora dan pasang surut ditolak dan tidak dikembalikan; v4.0.2 dianggap
  belum dibuat. Salju Fuji musiman dan slider salju/Hwangsa ditolak.
- Gunung Korea 일월오봉도 dan bentuk/salju/tekstur Fuji seperti referensi
  Wahyu tidak dirombak. Apartemen Korea tanpa balkon/AC, asap pemanas
  musim dingin dipertahankan, salju ranting sakura dibuang, rim light
  bulan-Namsan dibuang, gereja/salib merah Natal dibuang, hanok dan menara
  Jepang dibuang.
- Matahari/bulan bergantian dengan jeda senja; aset besar maksimal asal
  benar-benar dipakai, bukan padding; fitur baru harus interaktif sungguhan,
  halus, dan tidak menumpuk ramai.
- Aturan rilis Wahyu: **preview dulu, tunggu persetujuan, baru ZIP** —
  satu-dua hal penting per versi, cocok lanjut, tidak cocok balik.

## Catatan jujur

- Preview yang dikirim ke Wahyu adalah komposit aset asli representatif
  renderer, bukan screenshot perangkat.
- Banyak fitur live langka (gerhana, puncak hujan meteor, Hwangsa pekat,
  flypast jet Gwangbokjeol, ISS) hanya tampil pada kondisi aslinya dan
  belum semuanya terkonfirmasi tuntas di HP; kelancaran GPU v4.0.7, widget,
  jalur cepat ramalan v4.0.8, dan bentuk vector Namsan v4.0.11 dinilai
  dari uji di HP Wahyu.
- Adapter ber-key belum teruji live tanpa key pengguna — itu by design.
- Aset biner dan keystore tidak ada di GitHub (lihat Status repo di atas).

## Riwayat versi lengkap

Catatan per versi di bawah ini adalah riwayat pengembangan apa adanya,
diurutkan dari yang terbaru. Versi yang ditolak Wahyu (misalnya v4.0.2,
v3.4.7) tetap dicatat sebagai riwayat, bukan sebagai fitur yang berlaku.

### v4.0.8 — ramalan tidak lama mengambil data

- Penyebab: `forecastCsv406` hanya ditulis `fetchOpenMeteo`, tapi tombol
  putar ramalan memanggil `refreshAsync` yang ter-throttle TTL cuaca
  10 menit/backoff. Cuaca segar tapi csv kosong (baru update dari
  <v4.0.6 / fallback MET Norway) = refresh tidak mengambil apa-apa,
  callback tidak memulai putaran, toast "mengambil data dulu" berulang
  sampai TTL lewat. `forecast_days=1` juga membuat csv pendek malam hari.
- `Weather.ensureForecast408`: permintaan hourly ringan khusus ramalan
  (3 variabel, 2 hari) bypass throttle cuaca, single-flight, callback
  selalu dipanggil, anti-spam gagal 15 detik. Data datang = putaran
  langsung mulai sendiri; gagal = pesan periksa internet + ketuk lagi.
- Prefetch ramalan saat aplikasi dibuka; ramalan basi >3 jam tetap
  diputar seketika sambil disegarkan di latar. Fetch utama
  `forecast_days=2` supaya csv selalu 25 baris.

### v4.0.7 (versionCode 138)

Mesin lancar tidak patah-patah + fitur widget, dari
v4.0.6 (preview dulu, cocok lanjut; visual scene tidak
diubah). Penyebab patah di wallpaper terpasang:
lockCanvas() canvas SOFTWARE CPU full-screen, sedangkan
pratinjau aplikasi sudah GPU. Perbaikan: canvas
hardware GPU (lockHardwareCanvas, fallback software
permanen bila gagal), thread render khusus (frame loop
tidak lagi berebut main thread/UI/GC), pacing adaptif
60<->30 fps RATA dari EMA waktu draw (30 rata lebih
mulus daripada 60 tidak teratur; baterai hemat tetap
membatasi), sprite fase bulan ter-cache (saveLayer +
blur terminator per frame dibuang, blur dirender sekali
di sprite jadi terminator tetap halus di GPU), alokasi
gradien/path/RectF per frame dipotong, warna langit
terkuantisasi supaya cache shader kepakai. Widget layar
utama baru: TextClock jam+tanggal hidup, tempat + suhu
+ kondisi cuaca live, lanskap + musim + hari besar /
fase bulan scene, ketuk buka aplikasi; update dari
refresh cuaca + tick 15 menit + periode sistem 30
menit, throttle 60 detik. Pasang widget: tekan lama
layar utama -> Widget -> Sailfish Live Wallpaper.

### v4.0.6 (versionCode 137)

Paket lanjutan dari v4.0.5 (preview dulu, cocok lanjut):
fenologi suhu (semi hangat mekar lebih awal, gugur hangat
tertunda, maks +-7 hari dari anomali suhu rata-rata
hourly; simulasi bulan/musim persis pilihan), putar
ramalan cuaca asli 24 jam dalam 60 detik dari hourly
Open-Meteo tersimpan (kode/awan/suhu terinterpolasi, jam
pratinjau ikut maju; belum ada data = ambil dulu),
hujan meteor tanggal puncak asli (Perseid 12 Agu,
Geminid 14 Des, Quadrantid, Lyrid, Eta Aquariid,
Orionid, Leonid, Ursid; siklus ~70 detik di puncak vs
~7 menit malam biasa), hari libur bertahap (motif
pendahulu lampion dipasang 2 hari sebelum 35% -> 1 hari
65% -> hari H penuh -> 1 hari sesudah dibongkar 45%,
hari tetap-tanggal KR/JP), binatang ekologi (capung
pagi dingin tidak keluar, siang terik berteduh,
layang-layang gerbang suhu, aktivitas fajar/senja,
fatamorgana panas samar >31C), METAR jadi visual
(visibilitas/cover/wx RKSI/RJTT silang-periksa kabut
scene, METAR segar <90 menit), pesawat kedua lebih
jauh/kecil dengan heading/ketinggian asli + skala
ketinggian pesawat utama, rasi sidereal alt/az asli
(Cassiopeia, Segitiga Musim Panas, Gemini, Leo selain
Biduk/Orion), sentuhan halus berdenyut (ketuk magpie
lompat kecil, Namsan denyut warna AQI, lentera batu/
lampion/mercusuar pendaran hangat, air glitter
mengumpul, langit kilau sesaat; tanpa parallax/kartu
info/lingkaran riak). Salju Fuji musiman dan slider
salju/Hwangsa TIDAK dimasukkan (Wahyu menolak), aurora/
pasang surut tetap tidak dikembalikan. Aset identik
v4.0.5, gunung tidak disentuh.

### v4.0.5 (versionCode 136)

- Tekstur bulan diperhalus (Wahyu 2026-12-18 01:02 KST:
  "vector bulannya kaya kuki cookies wkwkwk perhalus
  perbagus dong"): maria oval keras diganti sprite luminansi
  sekali-render 512px — maria asli bergerombol bercak kecil
  berblur alpha rendah, speckle dataran tinggi, kawah
  Tycho/Copernicus/Kepler/Aristarchus samar, limb darkening;
  tint multiply menjaga warna biasa/harvest/blood/strawberry/
  blue/red. Terminator bergradasi lembut (bayangan sisi gelap
  DST_OUT berblur + rona hangat tipis), tanpa lingkaran sisi
  gelap. Gerhana/blood moon gradasi radial tanpa garis rim.
- 494 pemeriksaan otomatis, 0 gagal.

### v4.0.4 (versionCode 135)

- Paket kecil dari v4.0.3 (Wahyu "Coba. Sama gerhana yaaa"
  2026-12-18 00:55 KST), tanpa aurora/pasang surut v4.0.2
  yang ditolak: langit mengantisipasi hujan (tren tekanan
  3 jam + peluang hujan 2 jam + nowcast Open-Meteo jadi
  awan menebal/lampu senja awal, tekanan naik = membersih),
  kebasahan mengering ~2,5 jam sesudah hujan (bukan
  genangan), tumpukan salju persisten di disk antar-restart,
  sensor cahaya dibuang total, tidak ada dim lux
  frame diperlambat dan partikel dikurangi.
- Gerhana bulan total asli 3 Mar 2026 dan 31 Des 2028
  (bayangan terklip cakram, rona merah bata) + chip
  simulasi gerhana di panel.
- Simulasi bulan istimewa: Blood Moon, Strawberry Moon,
  Blue Moon, Red Moon (chip panel, purnama malam Korea).
- Panel GeoAstro gaya Sunlitt/Solar Watch/Sun Seeker:
  golden hour (-4..+6) dan blue hour (-6..-4) pagi/petang,
  elevasi + azimuth sekarang, azimuth terbit/tenggelam
  bergeser musim, keselarasan landmark mata angin.
- 493 pemeriksaan otomatis, 0 gagal.

### v4.0.3 (versionCode 134)

Azimuth asli saja (permintaan Wahyu 2026-12-18
00:48 KST, sesudah menolak audit besar: aurora dan
pasang surut aneh, Korea jarang gerhana, sementara
pakai v4.0.1; v4.0.2 dianggap belum dibuat, basis
salinan bersih v4.0.1). Posisi matahari dan bulan
sekarang dari alt/az efemeris asli (NOAA/Meeus yang
sudah ada untuk panel) di koordinat scene: Korea
Seoul, Jepang Tokyo, Mercusuar lokasi asli. Dulu
busur jam tetap (terbit selalu x=0,13, puncak selalu
y=0,16, tenggelam selalu x=0,87); sekarang titik
terbit/tenggelam bergeser musim (Seoul musim panas
terbit az~62 jauh kiri tenggelam az~297 jauh kanan,
musim dingin terbit az~122 tenggelam az~238 lebih
ke tengah) dan ketinggian tengah hari ikut asli
(panas alt~76 tinggi, dingin alt~29 rendah). Bulan
di posisi aslinya: sabit muda rendah di barat,
purnama tinggi tengah malam, di bawah cakrawala
tidak digambar; jeda senja lama dipertahankan
(matahari/bulan bergantian, tidak pernah bareng).
Chip fase bulan simulasi tetap memaksa bulan
terlihat di pratinjau dengan azimuth asli; slider
bulan/chip musim menggeser tanggal efemeris ke
tanggal wakilnya supaya azimuth musim pilihan bisa
dibandingkan, putar tahun tidak menggeser tanggal
efemeris. Tanpa fitur lain. Aset identik v4.0.1,
gunung tidak disentuh. Uji 486 pemeriksaan.

### v4.0.1 (versionCode 132)

Putar perpindahan musim 1 tahun (permintaan Wahyu
2026-12-18 00:31 KST: simulasi gugur -> dingin -> kuncup
-> semi -> tumbuh yang langsung jalan seperti simulasi
1 hari). Tombol baru di panel simulasi grup Musim &
bulan, di bawah slider bulan: "Putar perpindahan musim
1 tahun (60 detik)". Satu tahun penuh diputar 60 detik
(sama seperti putar gerak 1 hari = 60 detik), tanggal
fenologi pecahan maju kontinu ~6,08 hari/detik sehingga
crossfade daun mengalir, bukan lompat antar chip bulan.
Mulai dari puncak gugur 28 Okt (atau tengah bulan yang
sedang dipilih bila chip/slider bulan aktif): puncak
gugur rimbun -> akhir Nov berguguran deras -> Desember-
Januari ranting gundul dingin -> Februari kuncup keluar
-> April mekar semi -> Mei kelopak gugur + daun muda
tumbuh -> Juli-Agustus rimbun puncak panas -> September
menipis menguning -> Oktober puncak gugur lagi, berputar
terus sampai dijeda. Ketuk lagi = jeda di tanggal itu
(tombol menampilkan tanggal), ketuk lagi = lanjut dari
tanggal yang sama. Label "Putar musim: 28 Okt - ...",
slider bulan, chip vegetasi/musim, label musim di
pratinjau, dan status simulasi ikut bergerak sinkron.
Pilihan manual (chip musim, chip/slider bulan, Reset)
menghentikan putaran dan menang. Hanya pratinjau di
aplikasi; wallpaper tetap tanggal asli. Aset identik
v4.0.0, gunung tidak disentuh. Uji 466 pemeriksaan.

### v4.0.0 (versionCode 131)

Suplemen ultra-detail prioritas cuaca, smoothing, dan
performa (Bagian D/E/F) dibaca dan diterapkan semuanya,
plus Hwangsa Baram (debu kuning) yang dirujuk suplemen
dari dokumen sebelumnya tapi belum pernah ada di kode.
Matriks prioritas dihitung sekali per frame sebelum
gambar: hujan membilas Hwangsa (penuh <=0,25, ditekan
linear 0,25-0,70, mati >=0,70/badai>=0,45); badai/hujan
deras burung, magpie, pesawat radar, dan kapal
berlindung, jet Gwangbokjeol ditahan saat badai asli tapi
preset simulasi paksa tampil; mendung hitam/badai
matahari-bulan redup ke 0,08 dan Hwangsa pekat membuat
cakram kusam #E6B87A + dust halo; lampu gedung/jalur/
lampion/Namsan menyala otomatis siang mendung hitam
(0,45-0,70), badai (0,70), Hwangsa pekat (0,32).
WeatherSmoother interpolasi per-frame berbasis dt
(cuaca ~2 dtk, angin ~2,5-3 dtk, cahaya ~1,5 dtk;
simulasi lebih cepat supaya chip langsung terasa),
Reset simulasi seketika ke data asli. Hwangsa live dari
PM10 Seoul/lokal Open-Meteo Air Quality (cadangan
PM2.5/AQI), chip simulasi Hwangsa, kabut debu kekuningan
+ partikel debu maks 60 ikut angin. Pengaman performa:
hujan maks 95 garis (dulu 360), riak maks 12, tetesan
ranting maks 6 (baru, saat/setelah hujan), kilat petir
pindah ke balik gunung alpha maks 38%, cooldown jeda
>=15 dtk, tunda 5 dtk sesudah layar nyala. Badge panel
MODE SIMULASI AKTIF / DATA CUACA ASLI. Simulasi pesawat
melintas tetap tampil saat badai untuk diuji (keputusan
v3.9.3). Aset identik v3.9.9, gunung tidak disentuh.
Uji 445 pemeriksaan.

### v3.9.9 (versionCode 130)

Master polish Korea spesifikasi Wahyu + Modul 5 salju
interaktif intensitas akumulasi. Salju: intensitas jatuh
per kode WMO dan tumpukan kontinu 0..1 di atap apartemen,
pelataran Namsan, tepi jalur, pucuk pinus, tanah (Jepang:
kasagi torii) yang menebal selama salju turun di suhu beku
(deras ~16 dtk konstanta waktu, ringan lebih lambat),
bertahan sesudah salju berhenti selama beku (termasuk
selama layar mati, dt dibatasi 6 jam), mencair bertahap
saat suhu naik/hujan; salju deras ada hembusan menyapu.
Ranting Korea tetap tanpa salju (koreksi v3.8.4). Scrim
bawah halus untuk teks info. Bulan: perak hangat tinggi,
keemasan pucat dekat horizon, Harvest Moon Chuseok 1,22x
emas #F7D78C. Bangpaeyeon Seollal siang cerah 09-17
(2 layang-layang perisai berlubang tengah, ekor pita,
tali ke pelataran). Eoksae ilalang perak tepi foreground
puncak gugur. Dancheong emas pudar Hangeul malam di
bingkai pelataran. Dongji pendaran oranye hangat ekstra
jendela/jalur. Menu simulasi dikelompokkan 4 grup
bernomor. Koreksi terakhir dipertahankan: lampion kotak
Seollal tetap digantung dahan kiri atas (bukan di jalur),
jet Gwangbokjeol 3 mungil + komersil di-skip, gunung
tidak disentuh. Aset identik v3.9.8. Uji 432 pemeriksaan.

### v3.9.8 (versionCode 129)

Dua koreksi Wahyu dari screenshot HP v3.9.7. (1) Bug jet
Gwangbokjeol: formasi 5 jet kegedean (tiap jet ~11,6%
lebar layar, lebih besar dari pesawat komersil) + bendera
34% lebar mendominasi langit sampai terlihat menabrak
pesawat komersil yang lewat. Sekarang cukup 3 jet mungil
(pemimpin + 2 sayap, panjang badan ~6% lebar), bendera
ramping 19% lebar, jejak asap lebih tipis/pendek, dan
pesawat komersil DI-SKIP khusus jendela flypast: wallpaper
asli 15 Agustus 09.59-10.03 waktu Seoul, simulasi chip
Gwangbokjeol selama jam pratinjau di sekitar 10.00
(berlaku radar asli maupun simulasi melintas). Di luar
jendela itu pesawat komersil jalan seperti biasa.
(2) Lampion Seollal: tiga lampion kotak bertiang di jalan
setapak kegedean tidak proporsional seperti gondola,
sekarang diperkecil (badan ~4,4% lebar layar) dan
DIGANTUNG di dahan kiri atas dengan tali dari ranting
(ikut goyangan dahan + ayunan pendulum angin, fase beda
tiap lampion, menghindari magpie hinggap dan bokjumeoni),
keluar cahaya hangat dari badan hanji (pendaran berlapis
+ inti berkelip tertiup angin, makin terasa senja/malam).
Bokjumeoni tetap. Aset file identik v3.9.7. Uji otomatis
bertambah (jet 3 mungil + skip komersil).

### v3.9.7 (versionCode 128)

Tiga koreksi Wahyu dari screenshot HP. (1) Daun Oktober:
akhir Oktober sampai pertengahan November sekarang PUNCAK
musim gugur yang sedang cantik-cantiknya -- warna gugur
penuh pertengahan Okt bertahan sampai pertengahan Nov,
lapisan daun merah maple/oranye/emas ginkgo berlapis rimbun
(autumnPeakFactor) + tajuk membesar, daun jatuh sedikit
saja; guguran deras baru sesudah pertengahan Nov, gundul
Desember. Label slider bulan Okt/Nov disesuaikan.
(2) Lampion Seollal diganti yang KOTAK khas Cheongwadae
Sarangchae, tepat 3 buah di tikungan jalan setapak: badan
kotak kertas hanji krem berbingkai kayu berkisi, atap
penutup, rumbai merah-emas, digantung dari lengan tiang
kayu dan bergoyang dikit kena angin live (rotasi di titik
gantung, miring mengikuti arah angin, fase beda tiap
lampion) + cahaya hangat berkelip. Cheongsachorong bulat
di Seollal dibuang (Chuseok tetap 3 cheongsachorong).
(3) Menu tidak kepanjangan lagi: bar navigasi melayang
tetap di bawah layar (Atas / Simulasi / Bawah), sekali
ketuk langsung melompat ke panel simulasi dari posisi
scroll mana pun. (4) Spesifikasi Wahyu: Gwangbokjeol
15 Agustus jam 10.00 flypast 5 jet tempur formasi V
melintas di langit Namsan, jet pemimpin menarik bendera
Korea (Taegeukgi) besar berkibar angin, jejak asap warna
taegeuk merah/biru/putih; wallpaper asli melintas
10.00-10.02 waktu Seoul (badai/hujan deras = batal),
chip simulasi Gwangbokjeol menggeser jam pratinjau ke
10.00 dan flypast berputar supaya bisa dilihat berulang.
Aset file identik v3.9.6. Uji otomatis bertambah (puncak
gugur + goyangan lampion + jadwal flypast).

### v3.9.6 (versionCode 127)

Rombak efek salju, gerimis, hujan, badai jadi natural atas
koreksi Wahyu (video HP: salju seperti kunang-kunang, hujan
tidak natural, badai kurang gloomy). Salju: sprite serpihan
lembut gradasi radial gumpalan tak beraturan, 3 lapisan
kedalaman, matte kelabu-putih alpha rendah, flutter +
hembusan, selubung whiteout — bukan lingkaran putih terang
bertepi keras. Gerimis: tetes sangat halus hampir tegak +
selubung kabut lembap. Hujan: garis gerak sejajar vektor
kecepatan miring angin+hembusan, panjang/alpha per kedalaman,
rain shaft menyapu, kepala tetes dekat lebih terang, cipratan
hanya di permukaan air. Badai: langit slate gelap mendung
banget walau siang, dek awan gelap rendah bergerak cepat,
lanskap ikut muram (lampu kota makin kontras), bintang hilang
total saat presipitasi, kelep guntur difus tak beraturan
(slot hash: kadang jeda, kedip ganda/tripel, posisi/kuat
bervariasi; bukan periodik 5 detik) menerangi perut awan +
lanskap sesaat. Intensitas per kode WMO; chip simulasi
kode ringan dinaikkan supaya terasa. Uji otomatis 387
pemeriksaan, 0 gagal.

### v3.9.5 (versionCode 126)

Koreksi Wahyu dari preview v3.9.4: garis rim kiri/kanan
menara Namsan DIBUANG seluruhnya (mengganggu estetika) —
bulan melewati Namsan tampil apa adanya, cakram tertutup
menara, lampu dek tetap warna AQI Seoul tanpa garis
tambahan. Warna bulan dibetulkan: ivory hangat pucat
dengan bercak maria samar asimetris di bagian terang,
glow/halo/pantulan ikut hangat dan lebih lembut (dulu
putih-biru dingin, di preview terlihat lingkaran
konsentris seperti target). Daun puncak panas dibuat
rimbun dan beda September: jendela fenologi digeser
(dulu pertengahan September masih 86% sprite panas),
LiveLogic.lushFactor/yellowingFactor/canopyScale —
Jul-Agu tajuk/ranting membesar + lapisan daun hijau
pekat per helai mengisi celah, September daun menipis
menguning kuning-olive + mulai berguguran, Oktober
warna gugur jelas. Berlaku ranting Korea + pohon Jepang.
Panel simulasi: chip eksplisit "Simulasi vegetasi
12 bulan" Asli/Jan-Des tersinkron slider bulan + label
fase + chip musim/hari libur/reset. 381 pemeriksaan, 0 gagal.

### v3.9.4 (versionCode 125)

Audit bug video Wahyu (v3.9.2 di HP) + pencahayaan bulan
melewati Namsan + daun interaktif per bulan. Fenologi kontinu
per tanggal scene Korea/Jepang (LiveLogic.phenology): kuncup
kecil Feb-Mar, mekar akhir Mar-Apr, kelopak gugur Apr-Mei,
daun muda Mei-Jun, hijau pekat + bintik cahaya puncak panas
Jul-Agu, warna gugur sedikit demi sedikit Sep-Nov, daun
berguguran Nov-Des, gundul Des-Feb; crossfade sprite ranting
Korea + pohon Jepang berbobot tanggal, tidak lompat di batas
musim. Panel simulasi: slider bulan daun 1-12 berlabel fase,
chip musim menyelaraskan slider, chip hari libur memakai
bulan khasnya (Seollal Februari gundul+kuncup, bukan sakura
mekar penuh). Bulan melewati Namsan: rim light biru-putih di
sisi tiang/dek/antena yang menghadap bulan, spill glow saat
cakram tepat di belakang menara, pendaran dek menguat
sebanding terang bulan, warna lampu dek tetap AQI Seoul,
cakram tetap tertutup menara. Bug video lain: label musim
info mengikuti simulasi/slider (dulu tetap "Musim dingin"
padahal ranting gugur/semi tampil), matahari siang berawan
lebih hangat/jenuh (dulu pucat kelabu seperti bulan), pinus
Natal diperkecil digeser tepi danau + deterministik tanpa
Random per frame, simulasi cuaca otoritatif di renderer
(chip Salju/Hujan/Kabut/Badai menang atas cuaca asli, hari
libur tidak menimpa pilihan cuaca pengguna, salju simulasi
130 butir lebih jelas).

### v3.9.3 (versionCode 124)

Audit bug simulasi cuaca (video HP Wahyu: chip Salju/Hujan/
Kabut/Badai dipilih tapi tidak keluar) + pegunungan Korea
asimetris gaya 일월오봉도 (lima puncak, tengah tertinggi,
pendamping kiri/kanan tidak sama tinggi, guratan kontur
Joseon, kabut antar-puncak; apartemen/pinus/Namsan/hutan/
jalan/danau persis). Penyebab utama presipitasi membeku:
posisi hujan/salju dihitung nowMs*float dalam float32,
epoch ms membuat ulp ribuan px sehingga butir diam puluhan
detik lalu meloncat — sekarang LiveLogic.fallPos double.
Salju 95 butir lebih besar/jelas, hujan lebih rapat/jelas,
kabut pita+wisp lebih tebal, kelep badai siklus 5 dtk,
transisi smoothing simulasi 0,35 dtk (cuaca asli tetap
2,5 dtk), simTemp chip dipakai. Bug pilihan lain: chip
Kasagumo memaksa Jepang+semi, Salju menang atas musim semi,
Embun pagi jam fajar, pesawat simulasi langsung tampil
(tidak menunggu siklus), roket/heli simulasi tidak dimatikan
chip cuaca, lapisan awan ikut chip bukan live, kabut gunung
tidak dikontaminasi visibilitas live saat simulasi, musim/
jam/putar tidak ditelan ambience, chip bulan menggeser ke
malam, musim hujan terasa hujan, hari libur pratinjau cuaca
cerah + flag bocor dibersihkan (Tsukimi purnama tidak
menempel), Milky Way Chilseok/Tanabata cast int diperbaiki,
highlight chip cuaca persis (Kasagumo/Embun tidak lagi
terbaca Berawan), slider waktu init jam sekarang, ketuk dua
kali + chip jam menghentikan putar gerak.

### v3.9.2 (versionCode 123)

Roket Korea meluncur dari belakang pegunungan + pegunungan
Korea render baru (video HP Wahyu: roket aneh mulai di gedung
dasar Namsan miring menyilang; pegunungan lama deretan puncak
runcing seragam). Pegunungan umum berlapis 4 lapis massif
lebar berundulasi (jauh pucat, tengah, dekat, kaki semak),
faset lereng, kabut antar-lapis, grain ambience — di aset
KR.png 2160x4800 lossless; apartemen/pinus/Namsan/hutan/
jalan/danau dipertahankan persis, kabut gunung hidup tetap.
Roket scene Korea digambar sebelum bitmap lanskap: pendaran +
kolom asap samar muncul di celah punggungan, hidung menyusul
di atas gunung, naik hampir vertikal lalu melengkung halus
maks miring 20 derajat, asap tertiup angin; interval sama
(sekali per 2 jam, simulasi 18 dtk), heli tetap di depan
langit, roket Jepang/Mercusuar tidak berubah. Logika lintasan
murni LiveLogic + uji otomatis. Pesawat & magpie smooth:
fase lintasan pesawat berjangkar siklus jam dinding stabil +
data radar di-snapshot sekali per lintasan lalu dikunci (dulu
refresh data membuat pesawat teleport dan heading/altitude/
callsign berubah di tengah lintasan), drift vertikal sangat
halus; kepakan magpie crossfade dua frame berurutan berbobot
fase kontinu (dulu berganti diskret tiap 70 ms), crossfade
hinggap-terbang lepas landas/mendarat, ukuran membesar/
mengecil bertahap, hop sin kuadrat tanpa sentakan.

### v3.9.1 (versionCode 122)

Audit aset maksimal memori + hari libur Jepang live (visual
hampir persis v3.9.0, Hinomaru digeser dari tiang koinobori).
Memori: prewarm dulu menahan ~194 MiB staging per renderer
(20 aset ukuran default sebelum surface diketahui, tanpa cap);
sekarang menunggu ukuran surface nyata, prioritas scene aktif,
cap staging 40-72 MiB, orphan/generasi basi dibuang atomik.
Decode langsung ke lebar target (ImageDecoder API 28+,
density-scaling fallback) — puncak transient 57 MiB per aset
full-screen hilang; needW sprite per lebar tampil (frame
magpie-fly 5,7 MiB -> ~0,4 MiB, set frame muat LRU 40 MiB);
invalidasi bucket lebar+tinggi lengkap (sprite/missing/
antrean), cache ambience cap 2 access-order, release()/
onTrimMemory, OOM retry separuh lebar bukan missing permanen.
Jepang live: furikae kyujitsu + kokumin no kyujitsu dihitung
kalender (6 Mei 2026 Kenpo Kinenbi, 22 Sep 2026 Kokumin no
Kyujitsu motif higanbana+chochin, 22 Mar 2027 Shunbun);
hanabi Shogatsu 00.00-01.00 tidak terpotong di puncak;
Golden Week dipisah Kenpo Kinenbi/Midori no Hi/Kodomo no Hi
(greeting pesawat tidak lagi Hari Anak pada 3-4 Mei);
resolveHolidayName satu aturan renderer+panel; fetch Nager
saring types Public + prioritas nama dikenal + tahun scene;
Setsubun 2029 2 Feb; greeting penuh maks 6 aksara; gerbang
basah termasuk salju; state simulasi panel dibersihkan
(Asli memulihkan, Tsukimi bulan purnama, callsign JAL516).
Aset file identik byte-per-byte v3.9.0. 346 pemeriksaan, 0 gagal.

### v3.9.0 (versionCode 121)

Hari libur Jepang interaktif + prewarm bitmap + drawWisp hemat +
aset maksimal tidak pecah (pilihan Wahyu 2026-12-17). Jepang:
nasional (Shogatsu, Seijin, Kenkoku Kinen, Tenno Tanjobi,
Shunbun, Showa, Golden Week koinobori, Umi, Yama, Keiro, Shubun,
Supotsu, Bunka, Kinro Kansha) + tradisional (Omisoka, Setsubun,
Hinamatsuri, Hanami, Tanabata, Obon toro nagashi, Tsukimi,
Shichi-Go-San, Natal illumination) — motif kecil foreground tepi
danau/lentera batu/sakura, ikut angin live/jam Tokyo/cuaca,
Hinomaru hanya hari nasional, nama pendek kanji/kana di bawah
kode penerbangan pesawat, chip simulasi panel. Tali lampion
melintang langit lama dibuang; Fuji/torii/kasagumo tidak
disentuh. Prewarm bitmap: decode lanskap/lampu/foreground/
sprite musim/ambience di thread latar ke staging, diadopsi
thread gambar — ketuk chip tidak freeze decode sinkron.
drawWisp hemat: 4 tekstur helai patah-patah pre-render, per
frame 1 drawBitmap bertint (dulu ~40 drawLine ber-blur/helai).
Aset maksimal (boleh 50-100 MB asal benar dipakai): ambience
2160x4800 WebP lossless, landscape/lamps/foreground 2160x4800
PNG lossless, sprite 2x PNG; total aset 80.007.233 byte, semua
dipakai renderer tanpa padding. Decode diskalakan persis lebar
layar supaya tajam tidak pecah tapi memori bitmap sebatas
layar. 330 pemeriksaan otomatis, 0 gagal.

### v3.8.7 (versionCode 120)

Audit develop dua jalur (visual persis v3.8.6). Renderer/panel:
pacing accumulator wallpaper rata 60 fps di layar 60/90/120/144/
165 Hz (dulu 90 Hz jatuh 45 fps, 144 Hz ~72 fps boros), EMA
vsync tidak dicemari frame panjang, tick pratinjau hemat (cek
jatuh tempo dari frameTimeNanos dulu, visibilitas maks 30x/dtk),
slider waktu maks 20 fps selama drag + panel hanya saat jari
lepas + gerak putar tidak melawan thumb, nilai peneduh di-flush
di onPause, array konstan/scratch posisi/filter musim cache
(mengurangi alokasi per frame), guard NaN/ukuran surface nol,
tanpa frame dobel saat surface berubah, toggle visibilitas
tidak memukul IPC beruntun. Live/latar: offline tidak lagi
menghukum backoff/circuit breaker/throttle (cek konektivitas
INTERNET sebelum refresh), anggaran 75 dtk aux+pesawat supaya
single-flight tidak diambil alih di tengah rantai sah, aux+ISS
keluar gerbang cuaca/backoff (TTL ISS 5 mnt ditegakkan, throttle
sun-fallback 6 jam, retry aux gagal ~10 mnt), jeda 429 OpenSky
tidak memblokir fallback pesawat, MET Norway lewat saveWeather
+ sentinel lengkap (field basi tidak tampil sebagai kini),
validasi respons kosong Open-Meteo/MET/ISS, ganti API key/proxy
mereset throttle+breaker, proxy fragment ditolak/skema huruf
besar diterima, sentinel embun tidak jadi -80, cache lastGood
tidak memulihkan cuaca kota lama, cadangan pengaturan atomik,
alarm/job hanya distempel bila benar terpasang + job hilang
dipasang ulang, onStopJob cek kepemilikan, callsign dibersihkan,
nama hari libur di-strip, kunci lanskap mereset gerbang pesawat.
319 pemeriksaan otomatis, 0 gagal.

### v3.8.6 (versionCode 119)

Koreksi Wahyu dari preview v3.8.5: kartu/inset ucapan dibuang
(inset zoom di lembar preview gerak; di wallpaper memang tidak
ada kartu), ucapan hari libur BUKAN kalimat panjang — cukup
nama pendek harinya dalam huruf Korea (크리스마스날, 광복절,
추석, 설날, dst untuk semua hari nasional + tradisional),
font + warna PUDAR disesuaikan tulisan penerbangan (ukuran
sama persis kode penerbangan, putih pudar alpha rendah, di
bawah asap + kode penerbangan mengikuti pesawat). Hanabi
kembang api jam 00.00 dibetulkan lebih estetik: peony merah
bola bersih jari-jari seragam, jejak garis halus bergradasi
memudar ke ekor, ujung kecil sewarna, glow tipis, senrin
kecil rapi, willow emas menjuntai lembut, ledakan pastel
kanan, ledakan biasa memakai cangkang estetik yang sama.
Sisanya persis v3.8.5.

### v3.8.5 (versionCode 118)

- Tupai Chuseok: jantan+betina keduanya membawa kenari, keluar
  interval 3 jam (tampil 10 menit, fade halus; simulasi panel
  selalu tampil), magpie disembunyikan selama tupai tampil
  supaya tidak bertabrakan di ranting yang sama.
- Tupai berjalan bolak-balik pelan di sepanjang ranting (kaki
  melangkah, badan mengikuti kemiringan+goyangan ranting, arah
  hadap mengikuti arah jalan). Buah ek sesekali lepas dan
  jatuh lurus ke bawah dipercepat gravitasi, bukan terbang.
- Kereta Sinterklas + rusa diperkecil (skala 0.55 -> 0.40,
  bentang total ~22% lebar layar).
- Ucapan hari libur nasional + tradisional Korea huruf Korea
  semua di bawah asap/contrail pesawat, tepat di bawah kode
  penerbangan, mengikuti pesawat; tetap tampil walau callsign
  live kosong. Semua 22 hari dikenal punya ucapan Hangul.
- Chuseok tepat 3 lampion cheongsachorong khas Korea
  (merah-biru berusuk sutera, tutup kayu, rumbai emas).
- Hanabi besar jam 00.00 digambar ulang seperti referensi
  Wahyu (orisinal gaya flat): peony merah raksasa berjejak
  garis panjang menjuntai gravitasi, senrin hijau/biru di
  dalamnya, willow emas besar di bawah, ledakan warna-warni
  kanan + kolom peluncuran; interval 23.00-01.00 tetap.
- 312 pemeriksaan otomatis, 0 gagal.

### v3.8.4 — audit develop + koreksi Natal + tambahan Wahyu

Audit hot path renderer (visual persis v3.8.3 kecuali Natal):
nama hari libur di-cache (dulu 2 Calendar + split daftar setahun
tiap frame), blur helai awan/kabut di-cache terkuantisasi (dulu
BlurMaskFilter baru puluhan/frame), angin/negara/awan dibaca
sekali per frame (dulu baca SharedPreferences di dalam loop
bintang/hujan), seasonFilter tidak dialokasi di mode auto,
gradien grain/vignette di-cache, sanitasi NaN di titik baca
(lat/lon/angin/suhu; NaN dulu merusak smoothing permanen),
cache bitmap dibuang saat ukuran surface berubah (dulu buram
sampai restart), sprite LRU berbatas 24 MB, seed pesawat
Integer.MIN_VALUE aman, DMS detik 60 carry, panjang siang
bukan "12j 60m", plus code/kompas/UTM/label ISS anti-NaN.
Koreksi Natal dari screenshot HP Wahyu: lampion jalan dibuang
di Natal (cukup pinus lampu), Sinterklas MALAM saja tidak
sampai pagi (simulasi digeser ke pagi pun tidak tampil,
LiveLogic.santaVisible nightF>0,45), bentuk rusa digambar
ulang (badan meruncing, leher/kepala wedge bermoncong,
telinga/mata, tanduk bercabang krem kecokelatan, kaki dua
ruas berderap berkuku) dan Sinterklas diperbaiki (perut
bulat, janggut penuh, topi terkulai, lengan ke tali kekang).
Audit live/latar: backoff 429 OpenSky benar-benar jeda 25 mnt
(dulu timestamp masa depan justru memicu pukul API tiap menit),
kasagumo Fuji tidak lagi ditimpa cuaca lokal, pasang ulang
wallpaper memasang lagi alarm/job, gagal hari libur/geocoder
retry 30 mnt (bukan kunci 7 hari/6 jam), throttle provider
ber-key anti jam mundur, httpGet deadline total 15 dtk anti
slow-drip, OpenSky kosong tidak menghapus pesawat fallback,
snapshot last-good hanya data baru + sanitasi sesudah restore,
layar mati tidak bangun jaringan demi pesawat, field basi
provider fallback direset.
Tambahan Wahyu: salju ranting dibuang; kembang api interval
23.00 31 Des-01.00 1 Jan dengan hanabi BESAR tepat 00.00
(dua cincin + willow emas + pantulan danau); ucapan hari
libur Korea huruf Hangul di bawah asap/kode penerbangan
pesawat yang lewat; Chuseok dua tupai di ranting magpie
membawa buah ek + kenari, ikut goyang ranting, mengunyah
berkala. Uji otomatis 298 pemeriksaan. Aset identik.

### v3.8.3 — hari libur nasional + tradisional Korea interaktif

Semua yang dibahas Wahyu diterapkan, interaktif bukan tempelan:
bendera Taegeukgi tiang tinggi teras Namsan (plinth batu, finial
emas, pot mugunghwa) untuk Samiljeol, Hyeonchungil setengah
tiang, Gwangbokjeol, Gaecheonjeol, Hangeulnal dikibarkan +
huruf Hangeul melayang; kain mesh mengikuti kecepatan+arah
angin live — tenang jatuh rapat tiang seperti referensi foto
Wahyu (lambang terlipat terklip siluet, tidak keluar kain,
lipatan putih kiri tiang hanya saat benar-benar tenang), sepoi
terangkat pelan, berangin berkibar. Seollal lentera
cheongsachorong + bokjumeoni, Chuseok lentera hangat, Hari
Buddha lentera teratai jalan+danau mengapung riak, Hari Anak
layang-layang ikut angin, Tahun Baru lentera + matahari terbit,
Natal pinus lampu hangat + Sinterklas kereta rusa proporsional
sesekali malam Natal dengan bekas jejak kilau memudar lalu
hilang, tanpa gereja. Malam tahun baru kembang api dinyalakan
SEBELUM jam 12 malam (23.00 pertama, makin ramai, 23.59 puncak):
roket naik tepi danau, partikel jatuh gravitasi, asap helai
tertiup angin, pantulan danau. Tradisional: Ipchun bunga plum,
Daeboreum api daljip condong angin, Samjinnal burung kembali,
Hansik forsythia, Dano iris changpo, Yudu kunang-kunang,
Chilseok Bima Sakti + sepasang magpie terbang, Baekjung
teratai danau, Jungyangjeol krisan, Dongji lentera merah malam
terpanjang. Kalender Asia/Seoul, live Nager.Date didahulukan,
tabel cadangan 2026-2028, panel nama hari besar, chip simulasi
"Hari libur Korea" di panel (pratinjau saja, musim/jam khas
hari itu). Jepang/Mercusuar tidak berubah, aset tidak disentuh.
Tanpa push GitHub baru.
versionCode 116, versionName 3.8.3.

### v3.8.2 — roket kecil rapi; capung & layang-layang dibetulkan

Wahyu (screenshot preview lengkap pesawat/roket/heli): roketnya
aneh, yang putih kegedean. Yang putih itu jejak asapnya:
kepulan bertumpuk jadi gumpalan solid lebih besar dari badan
roket, dan badannya sendiri besar. Perbaikan: roket
diperkecil (skala 3,0% lebar layar, sebanding pesawat flat),
asap kepulan kecil keabu-abuan sangat samar dan pendek di
belakang ekor saja, api dipendekkan, sirip dirapikan. Ukuran
roket/asap jadi logika murni LiveLogic + uji otomatis.
Sekalian bug audit: drawSkyVehicles tidak pernah dipanggil
dari render dan baris pertamanya rekursi ke dirinya sendiri,
jadi roket/heli sesekali sebenarnya tidak pernah keluar di
wallpaper asli — sekarang dipanggil sesudah pesawat, roket
sekali per 2 jam dan heli bergantian seperti semula, simulasi
"Roket & heli" eksklusif tanpa pesawat radar menumpuk.
Lanjutan Wahyu: capung terbang aneh dan layang-layang seperti
kelelawar. Layang-layang digambar ulang profil samping (badan
ramping berkepala/paruh, tenggorokan karat, perut putih, sayap
sabit menyapu ke belakang, ekor dua streamer), bukan dua sayap
simetris dari atas. Capung sayapnya sempit tembus cahaya
berurat, badannya mengikuti arah gerak sebenarnya, patrol
hover pelan dan dart pendek halus. Visual lain persis v3.8.1,
aset tidak disentuh.
Tanpa push GitHub baru.
versionCode 115, versionName 3.8.2.

### v3.8.1 — panel tidak ngelag, slider peneduh tanpa delay

Wahyu (screenshot v3.8.0): memilih di panel agak ngelag/lemot,
peneduh keterbacaan ikon digeser delay banget, padahal RAM
16 GB. Penyebabnya main thread jenuh, bukan RAM: pratinjau
render scene penuh tiap vsync (120x/detik di layar 120 Hz),
slider peneduh menulis file cadangan sinkron + render pratinjau
tiap tick geseran, updateInfo penuh + toast antre tiap ketuk
chip. Perbaikan: pratinjau maks 30 fps berbasis jam dan
berhenti saat scroll/geser slider/lewat layar; panel 1x/detik,
panel live 5 dtk, panduan 10 dtk, cek refresh 30 dtk berbasis
jam; gerak putar delta waktu asli (1 hari = 60 detik); slider
peneduh label langsung, simpan dikoalesi 250 ms/jari lepas;
cadangan pengaturan async terkoalesi; ketuk chip updateInfo
dikoalesi 120 ms tanpa toast antre; ambience hanya teks yang
berubah. Visual scene persis v3.8.0, aset tidak disentuh.
Tanpa push GitHub baru.
versionCode 114, versionName 3.8.1.

### v3.8.0 — audit perbaikan Korea/Jepang/Mercusuar/live/panel/latar

Wahyu memilih "Buatkan audit perbaikan itu". Visual scene persis
v3.7.9 (gunung Korea berkabut dipoles, Fuji referensi + torii,
efek gunung mercusuar, lentera kasuga, panel rapi + scroll
mulus, latar belakang joss — semua tetap; aset KR/JP/mercusuar
tidak disentuh). Yang diperbaiki hasil audit:
- Korea: gradien kabut gunung di-cache (dulu shader+array baru
  tiap frame); deteksi scene dari koordinat diperketat.
- Jepang: alpha kasagumo satu sumber LiveLogic untuk renderer
  DAN panel (semi/gugur penuh, panas tipis, dingin/salju tidak
  tampil — panel tidak lagi bilang tampil saat visual sembunyi);
  path/blur lensa kasagumo + RectF lentera dipakai ulang.
- Mercusuar: sorot 26 lapis tidak lagi membuat 26 Path +
  26 LinearGradient tiap frame (path/blur/gradien di-cache,
  alpha lapisan lewat paint alpha, visual sama).
- Live: throttle kasagumo/AQI Seoul/JMA/METAR/Kp/hari libur/
  geocoder/lokasi tidak terkunci timestamp masa depan (jam HP
  mundur/zona berubah); deteksi KR/JP/OTHER tanpa kode geocoder
  diperketat (Fukuoka bukan Korea, Vladivostok/Taipei/Shanghai
  bukan Jepang, Seoul/Tokyo/Sapporo/Fukuoka/Naha benar); alpha
  kasagumo lokal hilang saat salju; sanitasi pm25, angin
  80/120 m, tekanan, heading/altitude pesawat, kode cuaca, Kp.
- Panel: label umur data masa depan jujur "basi (jam berubah)"
  (dulu jutaan jam), lapisan awan/embun tanpa data tidak
  ditampilkan 0%/-99, visibilitas 0 km kabut pekat ditampilkan,
  baris audit v3.8.0 di grup Scene.
- Aset: 3 sprite pesawat CC0 lama tak terpakai (sejak pesawat
  flat Sailfish) dibuang dari APK; ASSETS-MANIFEST diregenerasi
  v3.8.0 (sebelumnya basi sejak v3.6.5). Tanpa push GitHub baru.
versionCode 113, versionName 3.8.0.

### v3.7.9 — gunung Korea dipoles dikit lagi

Wahyu: "Oke joss gunungnya di scene korea dipoles dikit lagi."
Polesan hanya di gunung Korea (aset KR.webp, prosedural
orisinal): siluet punggungan kini kurva Catmull-Rom mulus
bukan segmen lurus patah-patah, puncak membulat alami lereng
cekung, tinggi puncak lebih asimetris dengan dua puncak
dominan lapis depan dan lembah beda-beda dalam, lapis keempat
paling jauh sangat pucat untuk kedalaman, faset lereng kiri
terang/kanan gelap lebih lembut + garis sorot tipis mengikuti
punggungan, guratan cuci melengkung samar + bintik tekstur
kertas sangat tipis, pita kabut antar-lapis bergradasi dan
kaki gunung memudar lebih panjang hilang ke kabut. Rumpun
pinus lereng dicoba lagi lalu dibuang (sebagian tertutup
apartemen, sisanya terbaca nangkring di atap). Hanya
gunungnya: apartemen v3.6.4 tanpa balkon/AC, asap pemanas,
lampu apartemen satu-satu, Namsan, hutan, jalan S + lampu
tikungan, danau — semua persis v3.7.8 (terverifikasi piksel
di luar sabuk gunung tidak berubah). Efek kabut gunung saat
berkabut (v3.7.8), musim dingin kelabu-biru, dingin cerah
tanpa awan, panel rapi + scroll mulus, latar belakang joss,
Fuji referensi + torii, mercusuar, lentera kasuga, kalender
per scene, fallback berlapis, izin vivo/Samsung, tanpa kartu
info wallpaper, tanpa parallax sentuh, tanpa exact alarm
boros — semua tetap.
versionCode 112, versionName 3.7.9.

### v3.7.8 — gunung Korea pegunungan berkabut + efek kabut

Wahyu menilai tebing batu v3.7.7 "kurang cocok" dan mengirim
referensi pegunungan berkabut: "Coba pakai ini. Nanti bisa kalau
berkabut itu ada efek kabutnya." Gunung Korea diganti
pegunungan tinta berlapis seperti referensi itu, digambar
prosedural orisinal (gambar referensi ber-watermark tidak
ditempel): punggungan jauh pucat biru-kelabu, tengah teal,
depan teal gelap, puncak membulat lereng cekung, faset lereng
terang/gelap samar, kaki memudar hilang ke kabut tipis. Hanya
gunungnya: apartemen v3.6.4 tanpa balkon/AC, asap pemanas,
lampu apartemen satu-satu, Namsan, hutan, jalan S + lampu
tikungan, danau — semua persis sebelumnya (terverifikasi piksel
di luar sabuk gunung tidak berubah; sisa garis faset/salju
gunung lama semi-transparan ikut dibersihkan). Musim dingin
gunung ikut kelabu-biru bersalju lewat tint musim yang sama;
dingin cerah tetap tanpa awan.

Efek kabut hidup (drawKoreaMountainFog): hanya saat cuaca
berkabut — kode 45/48 termasuk chip simulasi Kabut, atau
visibilitas live rendah (LiveLogic.koreaFogFactor, di luar kode
kabut dibatasi 0,55). Pita kabut helai patah-patah melayang
pelan di antara punggungan mengikuti arah + kecepatan angin
asli, makin tebal ke kaki gunung, puncak tetap terbaca;
terklip sabuk gunung kiri Namsan, tidak menutupi jalan/danau.
Faktor dismoothing, masuk/keluar halus. Cuaca cerah tidak ada
kabut sama sekali. Panel rapi + scroll mulus, latar belakang
joss, Fuji referensi + torii, mercusuar, lentera kasuga,
kalender per scene, fallback berlapis, izin vivo/Samsung,
tanpa kartu info wallpaper, tanpa parallax sentuh, tanpa
exact alarm boros — semua tetap.
versionCode 111, versionName 3.7.8.

### v3.7.7 — gunung Korea tebing batu seperti referensi

Wahyu mengirim referensi tebing batu: "Coba gunung di scene korea
diganti ini coba". Gunung Korea (siluet Bukhansan lama) diganti
tebing batu seperti referensi itu, digambar prosedural orisinal
(gambar referensi ber-watermark tidak ditempel): spire batu krem
vertikal berfaset slab + guratan tegak, celah lumut hijau
menjalar, pinus payung kecil di puncak/langkan, punggungan
biru-kelabu jauh di belakang untuk kedalaman. Hanya gunungnya:
apartemen v3.6.4 tanpa balkon/AC, asap pemanas, lampu apartemen
satu-satu, Namsan, hutan, jalan S + lampu tikungan, danau —
semua persis v3.7.6 (terverifikasi piksel di luar sabuk gunung
tidak berubah). Musim dingin tebing ikut kelabu-biru bersalju
lewat tint musim yang sama; dingin cerah tetap tanpa awan.
Panel rapi + scroll mulus v3.7.6, latar belakang joss, Fuji
referensi + torii, mercusuar, lentera kasuga, kalender per
scene, fallback berlapis, izin vivo/Samsung, tanpa kartu info
wallpaper, tanpa parallax sentuh, tanpa exact alarm boros —
semua tetap.
versionCode 110, versionName 3.7.7.

### v3.7.6 — panel rapi + scroll mulus

Wahyu mengirim screenshot panel v3.7.5 di HP: "Ini dirapihkan
coba, jangan begitu. Terus ini kalau discroll agak ngelag ya
kebawah." Visual wallpaper persis v3.7.5 (aset tidak disentuh);
yang dirapihkan panel aplikasi + scroll-nya:
- Panel berkelompok kartu berjudul pendek: Sekarang, Langit &
  koordinat, Data live, Panel simulasi, Kunci lanskap & peneduh,
  Ambience, Pasang & perbarui, API key opsional, Panduan izin.
  Judul/subjudul dipendekkan, kredit aset pindah ke bawah.
- Panel Data live berkelompok (Cuaca & udara / Scene / Pesawat &
  ISS / Sumber & cadangan) baris pendek berbullet; paragraf
  changelog raksasa di akhir panel DIBUANG. Panel langit
  berlabel pendek per baris.
- Scroll mulus, penyebab lag dibereskan: pratinjau hardware
  layer (tekstur GPU), render pratinjau berhenti saat scroll
  (termasuk fling) dan saat pratinjau lewat layar, update panel
  ditunda sampai scroll berhenti 180 mdtk, setText hanya bila
  teks berubah (tidak layout ulang sehalaman tiap detik), panel
  live 5 dtk sekali, geo per menit/koordinat berubah, panduan
  (IPC baterai) 10 dtk sekali, background chip hanya dibuat
  ulang bila status pilih berubah, overscroll dimatikan.
- Latar belakang joss v3.7.5, Fuji referensi, torii, Bukhansan
  v3.6.7, mercusuar, lentera kasuga, lampu apartemen satu-satu,
  kalender per scene, fallback berlapis, izin vivo/Samsung,
  tanpa kartu info wallpaper, tanpa parallax sentuh, tanpa
  exact alarm boros — semua tetap.
versionCode 109, versionName 3.7.6.

### v3.7.5 — latar belakang joss

Wahyu: "Tambahkan apa biar dilatar belakang josss" lalu
"Buatkan latar belakang joss". Visual persis v3.7.4 (Fuji
referensi, torii, Bukhansan v3.6.7, mercusuar, lentera kasuga,
lampu apartemen satu-satu); yang diperbaiki mesin latarnya:
- Frame berhenti total offscreen DAN layar mati (receiver
  SCREEN_OFF/ON); loop frame idempoten (startLoop/stopLoop)
  dengan watchdog: surface dibuat ulang / tick latar
  menghidupkan loop yang mati. Dulu onSurfaceDestroyed ikut
  mengosongkan visible sehingga loop bisa mati permanen.
- Cek mode hemat baterai (IPC) ter-throttle maks 1x/5 dtk
  (dulu tiap frame); Choreographer/PowerManager di-cache;
  draw ekstra per kunci prefs dibuang (frame berikutnya
  sudah menggambar data baru).
- Scheduler: alarm inexact RTC 15 mnt + JobScheduler
  persisten 15 mnt jendela flex 5 mnt, pemasangan
  di-throttle 6 jam (dulu di-reset tiap wallpaper terlihat
  sehingga tick bisa tidak pernah jatuh tempo); force hanya
  boot/ganti paket/jam/zona. Tick berhenti + membatalkan
  jadwal bila wallpaper sudah diganti. Tanpa exact alarm,
  tanpa wakeup CPU layar mati.
- Refresh hemat: single-flight + watchdog macet 120 dtk
  token generasi, skip jaringan layar mati data segar dan
  doze dalam, TTL cuaca 10 mnt / pesawat-ISS 5 mnt, backoff
  15-120 mnt, circuit breaker provider, cache terakhir-bagus.
- JobService watchdog terikat parameternya, onStopJob minta
  jadwal ulang; receiver tick handler statis + watchdog
  dibersihkan.
- Preview aplikasi: tick langsung vsync tanpa Handler.post
  per frame, panel info maks 1x/dtk, cek refresh 1x/30 dtk,
  loop berhenti total onPause/onStop/onDestroy.
- Hot path: SharedPreferences di-cache, kalender renderer
  dipakai ulang (maks dibuat ulang 1x/menit), sunTimesInto
  tanpa alokasi array per frame.
- Panduan vivo OriginOS (termasuk China ROM) / Samsung One
  UI tetap di aplikasi. Uji otomatis bertambah pemeriksaan
  watchdog/throttle scheduler.
versionCode 108, versionName 3.7.5.

### v3.7.4 — bentuk gunung, salju, tekstur Fuji seperti referensi Wahyu

Wahyu mengirim ilustrasi referensi: "Kaya gini loh yg aku mau
bentuk gunung, saljunya, teksturnya."
- Fuji digambar ulang di aset JP seperti referensi: kerucut
  lebar lereng cekung, puncak sempit terpotong kecil dengan
  kawah dangkal kecil, tudung salju besar, sisi kiri putih
  sisi kanan faset biru muda, garis salju bergerigi
  asimetris dengan lidah salju menjuntai beda-beda panjang
  ke badan biru slate gelap, tekstur flat bersih alur samar.
- Torii, bukit, pinus, danau tidak disentuh (mask terlindungi,
  terverifikasi). Pagoda/bangunan di referensi TIDAK ditambah
  (semua menara/pagoda Jepang sudah dibuang atas permintaan
  Wahyu sebelumnya).
Sisanya persis v3.7.3: efek gunung mercusuar, pohon Jepang
4 musim organik per helai tidak tempelan, siluet Bukhansan
v3.6.7, garis miring dekat apartemen Korea tetap dibuang,
stone lantern kasuga-doro efek lampu berkelip angin + uap,
warna pohon/langit tiap musim pekat, dingin cerah tanpa
awan, apartemen seperti v3.6.4 tanpa balkon/AC, asap
pemanas persis, lampu apartemen nyala satu-satu senja mati
satu-satu lewat 12 malam Seoul, tanpa burung gereja salju,
tanpa awan lonjong/kabut lembah, kalender per scene,
fallback berlapis, izin vivo/Samsung, tanpa kartu info
wallpaper, tanpa parallax sentuh, tanpa exact alarm boros.
versionCode 107, versionName 3.7.4.

### v3.7.3 — hanya tekstur Fuji, bentuk Fuji + torii tidak diubah

Wahyu: bentuk Fuji + gerbang torii v3.7.2 ikut berubah;
hanya tekstur Fuji, bentuk Fuji/torii jangan diubah.
- Aset JP dikembalikan persis v3.7.1 (bentuk Fuji + torii
  yang lainnya sudah oke), TANPA warp/geometri: alpha/siluet
  Fuji persis, torii persis (bbox merah sama, y>=3920 tidak
  disentuh), kawah persis.
- Hanya warna tekstur interior Fuji yang dicat ulang: garis
  salju tekstur asimetris halus (kiri turun sedikit, kanan
  naik sedikit, gelombang kecil, feather), lidah salju
  segitiga tajam menakutkan v3.7.1 hilang, guratan/alur
  hanya 7 jarak tidak rata sangat samar.
Sisanya persis v3.7.2: efek gunung mercusuar, pohon Jepang
4 musim organik per helai tidak tempelan, siluet Bukhansan
v3.6.7, garis miring dekat apartemen Korea tetap dibuang,
stone lantern kasuga-doro efek lampu berkelip angin + uap,
warna pohon/langit tiap musim pekat, dingin cerah tanpa
awan, apartemen seperti v3.6.4 tanpa balkon/AC, asap
pemanas persis, lampu apartemen nyala satu-satu senja mati
satu-satu lewat 12 malam Seoul, tanpa burung gereja salju,
tanpa awan lonjong/kabut lembah, kalender per scene,
fallback berlapis, izin vivo/Samsung, tanpa kartu info
wallpaper, tanpa parallax sentuh, tanpa exact alarm boros.
versionCode 106, versionName 3.7.3.

### v3.7.2 — salju Fuji asimetris halus, tidak menakutkan

Wahyu: efek salju Fuji v3.7.1 terlalu menakutkan, inginnya
yang asimetris efeknya, tidak seperti itu.
- Aset JP digambar ulang dari siluet bersih v3.7.0: garis
  salju digeser per kolom (warp halus) — sisi kiri salju
  turun lebih rendah, sisi kanan lebih tinggi/pendek, tengah
  bergelombang kecil; warna/gradasi asli utuh.
- Lidah salju segitiga tajam seperti gigi DIBUANG total.
- Faset tudung salju 5 guratan melengkung samar; alur lereng
  hanya 7, jarak tidak rata, alpha sangat rendah, panjang
  beda-beda (aset + renderer, bukan kipas simetris kuat).
- Kawah dangkal jelas tetap, sorot bibir/dinding dalam
  dilembutkan; siluet tidak pleot, tidak datar.
Sisanya persis v3.7.1: efek gunung mercusuar (faset
Hallasan/Bukhansan + salju kawah), pohon Jepang 4 musim
organik per helai tidak tempelan, siluet Bukhansan v3.6.7,
garis miring dekat apartemen Korea tetap dibuang, stone
lantern kasuga-doro efek lampu berkelip angin + uap, warna
pohon/langit tiap musim pekat, dingin cerah tanpa awan,
apartemen seperti v3.6.4 tanpa balkon/AC, asap pemanas
persis, lampu apartemen nyala satu-satu senja mati satu-satu
lewat 12 malam Seoul, tanpa burung gereja salju, tanpa awan
lonjong/kabut lembah, kalender per scene, fallback berlapis,
izin vivo/Samsung, tanpa kartu info wallpaper, tanpa
parallax sentuh, tanpa exact alarm boros.
versionCode 105, versionName 3.7.2.

### v3.7.1 — efek gunung mercusuar + detail Fuji dikembalikan

Wahyu: v3.7.0 bagus, tapi efek gunung di mercusuar hilang dan
detail Fuji hilang.
- Mercusuar: aset scene-foreground dikembalikan dari v3.6.8
  (faset gunung Hallasan/Bukhansan + isian salju lembut kawah
  Hallasan, berlian salju sudah dibersihkan) dan faset batu
  renderer (rockFacets) khusus scene mercusuar dihidupkan lagi.
  Garis miring dekat apartemen Korea tetap dibuang, siluet
  Bukhansan v3.6.7 tetap.
- Fuji: siluet jelas v3.7.0 dipertahankan (kerucut lebar landai,
  kawah dangkal jelas, tidak pleot, tidak datar), detailnya
  dikembalikan jelas di aset + renderer: alur erosi/aliran
  memancar dari bawah tudung salju menyebar ke kaki (gelap +
  terang bergantian), faset tudung salju, lidah salju menjuntai
  di alur, bibir kawah terang sisi matahari + dinding dalam
  kawah. Bukan bayangan sisi besar.
Sisanya persis v3.7.0: pohon Jepang 4 musim organik per helai
tidak tempelan, stone lantern kasuga-doro efek lampu berkelip
angin + uap, warna pohon/langit tiap musim pekat, dingin cerah
tanpa awan, apartemen seperti v3.6.4 tanpa balkon/AC, asap
pemanas persis, lampu apartemen nyala satu-satu senja mati
satu-satu lewat 12 malam Seoul, tanpa burung gereja salju,
tanpa awan lonjong/kabut lembah, kalender per scene, fallback
berlapis, izin vivo/Samsung, tanpa kartu info wallpaper, tanpa
parallax sentuh, tanpa exact alarm boros.
versionCode 104, versionName 3.7.1.

### v3.7.0 — Fuji jelas, pohon organik, Bukhansan v3.6.7, lentera kasuga

Wahyu: Fuji pleot-pleot tidak jelas, pohon Jepang kayak tempelan,
bayangan/garis miring Korea belum hilang, stone lantern belum
diganti; lalu siluet Bukhansan v3.6.7 sudah bagus kembalikan.
- Fuji digambar ulang satu siluet kerucut lebar landai mulus
  (Catmull-Rom): lereng cekung, bibir kawah kiri-kanan dengan
  cekungan kawah dangkal jelas di tengah (tidak datar, tidak
  pleot), tudung salju garis bawah satu lengkung halus + lidah
  sangat halus, badan satu gradasi vertikal, tanpa bayangan
  sisi/garis lereng (garis aliran renderer juga dibuang).
- Pohon Jepang 4 musim digambar ulang prosedural: batang +
  cabang bercabang terlihat masuk tajuk, tajuk multi-lobus tepi
  organik, bunga/daun/momiji per helai berlapis gelap-dalam ke
  terang-atas, dingin ranting gundul bersalju sisi atas; tidak
  kotak, tidak payung datar, tidak tempelan.
- Siluet Bukhansan v3.6.7 dikembalikan persis di aset KR
  (faset + kantong salju) hanya di sabuk gunung; apartemen,
  pinus, tower, danau tidak disentuh. Garis miring faset
  renderer dekat apartemen (rockFacets) + gunung mercusuar
  DIBUANG total.
- Stone lantern diganti kasuga-doro ramping seperti referensi
  Wahyu: mustika, atap melengkung ujung terangkat, kotak api
  jendela tegak hangat berkisi, platform, tiang berpinggang
  meruncing, alas bertingkat, tekstur batu + lumut tipis;
  efek lampu berkelip mengikuti angin + uap tertiup tetap,
  pusat jendela api diselaraskan (oy 0,889).
Sisanya persis v3.6.9: warna pohon/langit tiap musim pekat,
dingin cerah tanpa awan, apartemen seperti v3.6.4 tanpa
balkon/AC, asap pemanas persis, lampu apartemen nyala
satu-satu senja mati satu-satu lewat 12 malam Seoul, tanpa
burung gereja salju, tanpa awan lonjong/kabut lembah,
kalender per scene, fallback berlapis, izin vivo/Samsung,
tanpa kartu info wallpaper, tanpa parallax sentuh, tanpa
exact alarm boros.
versionCode 103, versionName 3.7.0.

Tiga lanskap Sailfish OS: Korea (Namsan Tower), Jepang (Fuji, torii,
satu lentera batu, tanpa menara), Mercusuar. Cuaca/angin/astronomi/
pesawat live, musim, hari besar Korea/Jepang, panel koordinat astronomi.

### v3.6.9 (versionCode 102)

- Bayangan gunung DIBUANG: sisi bayangan semi-transparan Fuji, garis
  alur lereng Fuji, faset/garis miring Bukhansan di belakang/dekat
  apartemen Korea, faset Hallasan mercusuar — gunung bersih satu
  warna bergradasi vertikal halus gaya Sailfish.
- Puncak Fuji TIDAK datar lagi: bibir kawah kiri lebih tinggi, bibir
  kanan sedikit lebih rendah, cekungan kawah dangkal di tengah,
  tudung salju mengikuti siluet dengan lidah pendek asimetris.
- Pohon Jepang semi/panas/gugur/dingin: tajuk atas yang datar/
  kepotong dibulatkan kubah natural bertepi daun tak beraturan.
- Stone lantern kasuga-doro seperti referensi: atap melengkung ujung
  terangkat, mustika, kotak api jendela hangat berkisi, platform,
  tiang bercincin, alas bertingkat, tekstur batu + lumut tipis;
  efek lampu berkelip mengikuti angin tetap persis di jendelanya.
- Lampu apartemen Korea interaktif: 24 jendela asli menyala satu-satu
  saat senja, mulai jam 12 malam Seoul mati satu-satu tersebar
  00.00-01.20 (segelintir tetap redup), fajar padam alami.
Build: `./build-apk.sh` (versionCode 102, versionName 3.6.9).

### v3.6.8 — salju aneh dibersihkan, pinus berdetail, danau + Fuji dibetulkan

Wahyu melingkari hijau Korea dingin di preview jam v3.6.7 dan
berkata "Aneh iyaaa", lalu: pinus diperdetail warnanya jangan
begitu, sekitar danau Korea masih aneh, kawah Fuji masih aneh
tidak seperti Fuji. Dikerjakan di aset KR/JP (script
build_v368_assets.py, dari aset v3.6.7) + renderer:
- Kantong salju Bukhansan bentuk berlian putih (6) DIBUANG,
  diganti isian salju sangat lembut di lekukan bawah puncak.
- Pola salju hutan chevron ^^^ berulang DIBUANG dari renderer,
  diganti usapan salju lembut tak beraturan yang jarang di tajuk
  (semua scene); Korea dingin tetap kelabu-biru semua jam.
- Pinus depan apartemen + samping gedung dasar diberi detail
  warna berlapis: sisi kiri terang, kanan gelap, pita tingkat
  tajuk, bintik sorot daun — siluet rapi tidak berubah, tidak
  lagi hijau gelap datar. Tone hutan divariasi sangat halus.
- Sekitar danau Korea: garis putih lurus tepi air dibuang,
  pantai semak bergerigi + tanah tipis + batu pantai rapi,
  air diteruskan sampai tepi kiri (blok hijau gelap dibuang),
  dermaga kayu digambar ulang (papan bergradasi, tiang masuk
  air, riak kecil), tanpa jejak salju/danau membeku.
- Kawah Fuji digambar ulang seperti Fuji asli di dalam siluet
  kerucut lama: kawah dangkal kecil menyatu (cekungan bayangan
  lembut + lantai terang + bibir tipis tak rata), tudung salju
  mengikuti lereng dengan garis salju halus asimetris dan lidah
  memanjang di alur — bukan lubang trapesium, bukan taplak
  bergelombang; garis goresan lereng + garis rim lurus renderer
  dilembutkan/dibuang.
Sisanya persis v3.6.7: warna pohon/langit tiap musim pekat,
dingin cerah tanpa awan, apartemen seperti v3.6.4 tanpa
balkon/AC, asap pemanas persis, tanpa burung gereja salju,
tanpa awan lonjong/kabut lembah, kalender per scene, fallback
berlapis, izin vivo/Samsung, tanpa kartu info wallpaper,
tanpa parallax sentuh, tanpa exact alarm boros.
versionCode 101, versionName 3.6.8.

### v3.6.7 — detail aneh dibuang, warna musim dibedakan pekat

Wahyu melingkari hijau detail Korea di preview jam v3.6.6 dan
berkata "Iya aneh banget jadinya": bayangan lereng Bukhansan
(garis miring), batu tepi jalan S, dan rumput kering di sela
batu DIBUANG total — gunung dan tepi jalan bersih seperti
v3.6.4. Warna pohon/lanskap tiap musim dibedakan jelas: semi
hijau muda segar, panas hijau pekat dalam, gugur hijau
kekuningan keemasan, dingin kelabu-biru bersalju (Korea semua
jam, seperti v3.6.6). Langit tiap musim warna beda pekat,
menguat mengikuti terang siang dan memudar ke malam: semi
biru segar horizon blush sakura, panas biru dalam pekat,
gugur biru keemasan horizon jingga, dingin baja kelabu-biru
pucat; mendung/kabut/badai dan pita senja kontinu tetap
membaur di atasnya. Musim dingin cerah tidak ada awan sama sekali (helai awan, bank awan, bayangan awan, dan selubung mendung mati total). Sisanya persis v3.6.6: apartemen seperti
v3.6.4 tanpa balkon/AC, batu pantai danau, ekor magpie
bergoyang, Fuji rim kawah/alur lereng, torii mata kayu,
lentera bintik batu/uap angin, blekok formasi bernapas,
karang + buih mercusuar, planet steady, ISS melintas live,
bintang jatuh, panel simulasi rapi, tanpa burung gereja
salju, asap pemanas persis, tanpa awan lonjong/kabut lembah,
Fuji berkawah, kalender per scene, fallback berlapis, izin
vivo/Samsung, tanpa kartu info wallpaper, tanpa parallax
sentuh, tanpa exact alarm boros.
versionCode 100, versionName 3.6.7.

### v3.6.6 — balkon/AC dibuang, apartemen seperti v3.6.4

Wahyu: "Untuk balkon ac dibuang aja jadi apartemennya kaya
v3.6.4." Blok detail apartemen v3.6.5 (balkon kecil berel, unit
AC outdoor berkisi, dan lampu tangga kolom hangat) dihapus dari
renderer, jadi fasad apartemen Seoul kembali persis seperti
v3.6.4 (jendela menyala bertahap senja, atap salju tipis +
cerobong asap pemanas musim dingin tetap). Sisanya persis v3.6.5:
bayangan lereng Bukhansan pagi/sore, batu tepi jalan S, rumput
kering gugur/dingin, batu pantai danau, ekor magpie bergoyang,
Fuji rim kawah/alur lereng, torii mata kayu, lentera bintik
batu/uap angin, blekok formasi bernapas, karang + buih
mercusuar, planet steady, ISS melintas live, bintang jatuh,
transisi senja kontinu, panel simulasi rapi, tanpa burung gereja
salju, asap pemanas persis, tanpa awan lonjong/kabut lembah,
Fuji berkawah, kalender per scene, fallback berlapis, izin
vivo/Samsung, tanpa kartu info wallpaper, tanpa parallax
sentuh, tanpa exact alarm boros. Visual Korea musim dingin juga
dibuat benar-benar bersalju kelabu-biru di semua jam
(pagi/siang/senja/malam): tint lanskap khusus KR musim dingin
desaturasi jauh lebih kuat (saturasi x0,32) + angkat biru-putih,
dan lapisan salju hutan Korea diperkuat/diperluas ke sabuk gunung
dan tidak melemah habis di malam hari, jadi hutan/gunung tidak
lagi terbaca hijau.
versionCode 99, versionName 3.6.6.

### v3.6.5 — detail halus + panel simulasi rapi + cadangan GitHub

Korea: bayangan lereng Bukhansan berbalik pagi/sore, balkon
kecil + unit AC outdoor + lampu tangga apartemen menyala acak
malam, batu tepi jalan S, rumput kering gugur/dingin tertiup
angin, batu pantai danau + riak tepi, ekor magpie hinggap
bergoyang halus. Jepang: rim kawah Fuji terang sisi matahari +
dinding dalam gelap + alur erosi lereng, mata kayu torii +
ujung kasagi, lentera bintik batu/lumut kaki + uap tertiup
angin, formasi blekok bernapas (skala mengembang-menyusut
pelan, fase tiap burung beda). Mercusuar: karang kaki menara
berfaset + buih laut kena karang berdenyut + buih garis
pantai (sorot debu cahaya, wake kapal, camar glide tetap).
Langit: planet Venus/Mars/Jupiter/Saturnus steady hampir tidak
berkelip, ISS melintas visual mengikuti alt/az live
(wheretheiss.at + dead reckoning, hanya malam cukup cerah di
atas cakrawala), bintang jatuh sesekali malam cerah tetap,
transisi senja kontinu (pita horizon hangat memuncak saat
elevasi matahari ~0, zenith/horizon bergradasi halus).
Panel simulasi di aplikasi dirapikan jadi kartu berkelompok
dengan ringkasan pilihan aktif (negara/cuaca/bulan/musim/
pesawat/jam) di atas chip-nya. Cadangan source teks terbaru ke
GitHub branch `backup-v3.6.5` tanpa keystore/password/API key
(aset biner di ASSETS-MANIFEST.txt). Sisanya persis v3.6.4
(tanpa burung gereja salju, asap pemanas persis, tanpa awan
lonjong/kabut lembah, Fuji berkawah, kalender per scene,
fallback berlapis, izin vivo/Samsung, tanpa kartu info
wallpaper, tanpa parallax sentuh, tanpa exact alarm boros).
versionCode 98, versionName 3.6.5.

### v3.6.4 — burung gereja salju dibuang, gerakan hewan halus natural

Wahyu: "Burung gereja di salju dibuang aja. Aneh soalnya. Terus
coba lihat pergerakan hewan lainnya." Burung gereja musim dingin
v3.6.3 dihapus total (scene Korea musim dingin tanpa binatang
tambahan; penanda dingin tetap magpie ranting, asap pemanas
apartemen — cerobong asap pemanas v3.6.3 yang kata Wahyu
"bagus banget" dipertahankan PERSIS, tidak diubah — dan pohon
bersalju tidak hijau). Detail salju tipis
ditambah: lapisan tak rata di atap tiap apartemen Seoul, di
permukaan teras batu Namsan + anak tangga sisi + tepi atap
gedung dasar, dan di sisi atas cabang-cabang atas ranting
sakura Korea (segmen pendek + gumpalan percabangan, ikut sway
ranting). Sengaja TANPA jejak kaki salju di jalan, TANPA danau
membeku, TANPA jendela berembun, TANPA pantulan lampu salju.
Pergerakan hewan lain
dihaluskan natural: layang-layang semi menyambar swoop dengan
banking mengikuti kemiringan lintasan, kepakan berburst lalu
meluncur sayap menyapu, sayap dua segmen ujung tertinggal fase,
fade tepi; capung panas hover-dart Lissajous pelan + sambaran
pendek mulus, badan miring arah gerak, sayap blur stabil tanpa
kedip alias, perut melengkung tertinggal; angsa migran gugur
formasi V bernapas, kepakan berfase meluncur bergeser dari
pemimpin, badan naik-turun seirama kepakan, leher menjulur
halus, fade tepi; magpie lepas landas akselerasi dan mendarat
deselerasi (bukan linear kaku); camar mercusuar glide envelope
mulus tanpa cusp. Sisanya persis v3.6.3 (tanpa awan lonjong/
kabut lembah, Fuji berkawah, kalender per scene, fallback
berlapis, izin vivo/Samsung, tanpa kartu info wallpaper, tanpa
parallax sentuh, tanpa exact alarm boros).
versionCode 97, versionName 3.6.4.

### v3.6.3 — pohon musim dingin bersalju + asap pemanas apartemen

Wahyu melihat preview Korea musim dingin salju v3.6.2: pohon
landscape masih hijau dan meminta efek asap pemanas keluar
cerobong apartemen sebagai penanda musim dingin. Tint lanskap
musim dingin diperkuat (saturasi scene 0,90 -> 0,58, filter musim
0,62 -> 0,36) sehingga hutan tidak lagi hijau pekat, ditambah
lapisan salju pohon di semua scene (Korea/Jepang/Mercusuar):
selubung biru-putih di sabuk hutan + tudung salju chevron di
ujung tajuk pinus makin rapat ke depan. Apartemen Seoul mendapat
cerobong kecil berbibir salju di atap tiap gedung dengan kepulan
asap/uap pemanas naik pelan membesar memudar, tertiup angin asli
+ hembusan (helai patah-patah, bukan oval lonjong), hanya musim
dingin. Binatang scene Korea juga berganti tiap musim menggambarkan
musimnya (selain magpie ranting sepanjang tahun): semi burung
layang-layang menyambar berputar, panas capung melayang di atas
danau/jalan, gugur angsa migran formasi V melintas pelan
(~45 detik tiap 3 menit), dingin burung gereja melompat-lompat
dan mematuk di salju tepi jalan berkelok.
Sisanya persis v3.6.2 (tanpa awan lonjong/kabut lembah,
Fuji berkawah, detail super, kalender per scene, fallback
berlapis, izin vivo/Samsung). versionCode 96, versionName 3.6.3.

### v3.6.2 — tanpa awan lonjong & kabut lembah, Fuji berkawah

Wahyu menilai visual v3.6.0 oke; dari perubahan visual v3.6.1 dua
hal jangan diterapkan: (1) awan lonjong oval terlihat aneh,
(2) kabut lembah. Keduanya dibuang di v3.6.2, sisanya detail
v3.6.1 dipertahankan semua. Awan sekarang helai patah-patah tak
beraturan (segmen pendek mendatar, panjang/celah/geseran beda-beda,
ujung memudar, diburamkan) di semua lapisan rendah/sedang/tinggi
mengikuti angin asli — tidak ada kapsul oval utuh; bank awan
penutup matahari/bulan, bayangan awan, dan pendaran guntur memakai
helai yang sama. Kabut lembah v3.6.1 dihapus total; kabut pagi
hanya sangat tipis tepat di atas permukaan air (danau/laut), tidak
menyusuri bukit/hutan Korea. Puncak Fuji tidak lagi datar seperti
meja (tudung salju rata y=0,700): aset JP.webp digambar ulang
berkawah umumnya gunung — lereng naik ke bibir kawah kiri/kanan
(y~0,694, tidak rata), cekung ke lantai kawah, bayangan dinding
dalam, salju asimetris berfaset halus, lidah salju tidak rata;
kasagumo naik mengikuti rim, garis lereng tidak menyentuh torii.
Detail Korea/Jepang/Mercusuar/langit/cuaca/struktur lain persis
v3.6.1 (batu granit, pantulan lampu air, bintang dalam, transisi
natural, riak mikro, bayangan matahari, lentera angin, jalan
berkelok, pinus, apartemen bertahap, Namsan AQI, torii serat kayu,
danau, sorot mercusuar, wake kapal, contrail wind shear, panel +
kalender per scene, fallback berlapis, izin vivo/Samsung).
versionCode 95, versionName 3.6.2.

### v3.6.1 — super wallpaper: 20 perbaikan detail halus

Tekstur batu gunung Korea, pantulan lampu di air, awan berlapis
rendah/sedang/tinggi, kabut lembah, bintang lebih dalam, transisi
cuaca natural, riak air mikro, bayangan kontak mengikuti matahari,
lentera berbingkai dengan inti api, tekstur batu jalan Korea,
detail cabang pinus, jendela apartemen hidup, rim/napas lampu
Namsan, aliran lereng Fuji, serat kayu torii, pantulan danau
mikro, debu cahaya sorot mercusuar, buih wake kapal, contrail
pesawat dengan wind shear, dan panel aplikasi lebih rapi
(judul + baris ringkasan super detail). Semua alpha rendah dan
mengikuti elevasi matahari/angin/lapisan awan live yang sudah
dismoothing — halus, tidak ramai, tanpa kartu info wallpaper,
tanpa parallax sentuh, tanpa exact alarm boros.
Kalender per scene dipastikan: musim Korea/Jepang mengikuti bulan
kalender negaranya (semi Mar-Mei, panas Jun-Agu, gugur Sep-Nov,
dingin Des-Feb) walau HP di tropis/belahan selatan atau lanskap
dikunci; hari besar mengikuti tanggal Asia/Seoul (KR) / Asia/Tokyo
(JP), live Nager.Date per negara didahulukan dengan nama visual per
scene (Children's Day JP=Golden Week, KR=Hari Anak), tabel cadangan
per scene; Mercusuar mengikuti musim/zona lokasi asli dan tanpa
hari besar KR/JP. Panel menampilkan kalender scene + hari besar
hari ini. Uji kalender scene ditambah.
versionCode 94, versionName 3.6.1.

### v3.6.0 — audit total & perbaikan bug (file 198/203/204/205)

Audit menyeluruh basis kode v3.5.9, perbaikan langsung, visual
wallpaper tidak diubah, kartu info wallpaper tetap tidak ada,
tanpa exact alarm boros, tanpa parallax sentuh, versionCode naik
93 (bukan downgrade seperti tertulis di file 198).
Bug nyata yang dibetulkan: timestamp masa depan (jam HP mundur)
terbaca segar selamanya sehingga refresh membeku; single-flight
LiveEngine bisa macet permanen bila ada pengecualian dan antrean
waiter tanpa batas; surface wallpaper dibuat ulang mematikan loop
frame; rantai tick pratinjau MainActivity jalan terus sesudah
onPause dan berlipat tiap onResume; goAsync receiver dan job
persisten bisa menggantung melewati batas broadcast/job (watchdog
9/25 dtk); httpGet menerima http polos, timeout 8+8 dtk, status
dibaca tiga kali, error stream bocor (sekarang HTTPS saja, 6 dtk,
cap 2 MB); URL proxy tanpa validasi host/userinfo; offset DST
terbit/terbenam memakai offset hari ini; fix lokasi korup/NaN dan
penyeberangan date line; asin tanpa clamp dan NaN di astronomi/
dead reckoning/bujur; sanitasi field cache belum lengkap; baca
file cadangan pengaturan bisa parsial; alokasi per frame gradien
langit/tint/filter sprite/RectF di-cache; PowerManager diambil
per frame; kredit aset basi (Skytree/bangau) dan judul README.
Uji otomatis 147 pemeriksaan, 0 gagal (15 uji audit baru).
versionCode 93, versionName 3.6.0.

### v3.5.9 (versionCode 92)

- Prompt Implementasi 203: fallback berlapis multi-provider +
  circuit breaker per provider (3 gagal = cooldown 30 mnt berlipat),
  cache TTL (cuaca 10 mnt, pesawat/ISS 5 mnt), skema ternormalisasi
  Weather/Astronomy/Flight (LiveSchema).
- Adapter opsional ber-key pengguna/proxy: Visual Crossing,
  Tomorrow.io, WeatherAPI.com, AccuWeather, AirLabs, AviationStack.
  Tanpa key rahasia di source/APK; NOAA/NWS (AS) + ISS
  wheretheiss.at tanpa key. Dokumentasi DATA_SOURCES.md +
  .env.example (proxy backend).
- Benchmark panel aplikasi: lapisan atmosfer ala Windy (tekanan,
  angin 80/120 m), ISS ala Heavens-Above, twilight tiga tingkat ala
  Timeanddate, kubah langit/LST ala Stellarium, detail pesawat
  ala ADS-B Exchange/Flightradar24. Astronomi offline AstroOffline
  gaya SunCalc/Astronomy Engine.
- Performa: delta-time clamp 250 ms (zero-jank), frame berhenti
  total saat offscreen, zero-alloc hot path (RectF/array statis,
  tanpa lambda per frame), elevasi matahari NOAA dicampur busur,
  dead reckoning ISS, low-power 30 fps saat hemat baterai.
  Tanpa parallax sentuh, tanpa kartu info wallpaper, tanpa exact
  alarm boros. Uji otomatis 132 pemeriksaan.
Build: `./build-apk.sh` (versionCode 92, versionName 3.5.9).

### v3.5.8 — ranting/magpie, gunung Korea, salju & kelep difus

Bug dari screenshot Wahyu dibetulkan. Ranting Korea tidak lagi
goyang aneh: sway sangat halus maks ~0,35 derajat periode 9-14
detik mengikuti angin+hembusan (branchSwayDeg), dan magpie
hinggap memakai sway yang sama persis jadi ikut rantingnya,
ditambah gerak hidup menoleh halus + lompat kecil sesekali di
ranting yang sama (tiap ~47 detik) — burungnya tidak membeku.
Mercusuar: gunung digambar ulang gaya pegunungan Korea selain
Fuji — Hallasan lebar berkawah di tengah, puncak granit
Bukhansan bergerigi berfaset batu di kiri/kanan, kantong salju
BERISI di lekukan (garis salju segaris lama dibuang); hutan
pinus dua baris berjarak, tiap pohon utuh terpisah dan berhenti
sebelum badan menara (pohon bertumpuk yang dilingkari hijau
dibersihkan, kaki menara tanah karang rapi). Korea: kantong
salju berisi di 3 puncak Bukhansan. Salju turun: matahari
tidak bersinar sama sekali (tanpa cakram/pendaran/pantulan),
tertutup bank awan salju; bulan sama. Hujan intensitas tinggi
(63/81 sebagian, 65/67/82/95 penuh): cahaya guntur KELEP
DIFUS sheet-lightning dari balik awan, bukan sambaran petir
garis seperti kabel PLN. Uji otomatis 90 pemeriksaan, 0 gagal.
versionCode 91, versionName 3.5.8.

### v3.5.7 — detail interaktif: riak hujan, bayangan pohon, lentera angin

Tiga detail interaktif pilihan Wahyu. Riak air kena hujan: cincin
elips mengembang + cincin kedua + percik di permukaan danau
Jepang/Korea dan laut mercusuar, jumlah/ukuran mengikuti derasnya
hujan (gerimis sedikit kecil, lebat/badai banyak), bergeser
tertiup angin, masuk-keluar halus. Bayangan pohon Jepang mengikuti
matahari: pagi memanjang ke kanan, siang pendek di bawah kanopi,
sore memanjang ke kiri, memudar saat mendung/hujan, hilang malam,
lebih tipis saat pohon gundul musim dingin. Api lentera batu
berkelip ikut angin asli: tenang napas halus, berangin kedip
makin cepat/dalam mengikuti hembusan, pendaran bergeser tertiup
angin, uap onsen ikut tertiup makin ke atas.
Sumber tambahan selain Open-Meteo/MET Norway/OpenSky/Meeus/Yale BSC
(semua gratis tanpa API key, terverifikasi hidup 2026-12-17):
pesawat cadangan adsb.fi bila OpenSky kosong/429; hari libur live
Nager.Date KR/JP (Seollal/Chuseok bergerak akurat, cache 7 hari,
tabel bawaan cadangan); JMA Shizuoka silang-periksa kasagumo
(hujan/salju menurut JMA meredam topi awan); METAR
aviationweather.gov RKSI/RJTT dan indeks Kp NOAA SWPC di panel;
terbit/terbenam cadangan sunrise-sunset.org. airplanes.live kini
butuh API key dan adsb.one terblokir, keduanya dilewati.
Izin/panduan per merek: deteksi vivo/Samsung, panduan OriginOS
(termasuk China ROM: iManager autostart, baterai latar, kunci
aplikasi terbaru) dan Samsung One UI (Device Care, aplikasi
tidur/tidak pernah tidur, baterai tanpa batas) dengan tombol
pengaturan per merek; izin ACCESS_NETWORK_STATE ditambah.
Uji otomatis 90 pemeriksaan, 0 gagal. versionCode 90,
versionName 3.5.7.

### v3.5.6 — keterangan preview gerak dibetulkan

Wahyu melingkari preview gerak v3.5.5: keterangan bagian bawah
"Angin: awan + riak; lampu senja bertahap" tetapi gambarnya pohon
Jepang 4 musim. Keterangan dibetulkan menjadi "Pohon Jepang 4
musim: semi/panas/gugur/dingin" dengan label semi/panas/gugur/
dingin di bawah tiap pohon, dan keterangan pesawat dilengkapi
"+ roket & heli 2 jam sekali" karena gambarnya memuat keduanya.
Gambar roket juga dibagusin jelas roket (Wahyu: "Gambar roket
aneh"): badan diperbesar, jejak asap tipis keabu-abuan di
belakang ekor saja (dulu gumpalan putih besar menelan badan),
sirip merah besar bertepi gelap, badan putih bertepi gelap,
jendela lebih besar, nosel gelap, api oranye berinti kuning —
di renderer dan preview gerak. Selain roket dan judul versi di
aplikasi, visual wallpaper identik v3.5.5. versionCode 89,
versionName 3.5.6.

### v3.5.5 — panel status data live + cadangan source GitHub

Saran Muse yang dipilih Wahyu (visual cukup dulu): panel status
data live di aplikasi (bukan di wallpaper; kartu info wallpaper
tetap tidak ada) — sumber cuaca + umur + kesegaran, angin +
hembusan + arah, lapisan awan rendah/sedang/tinggi, kelembapan,
titik embun, visibilitas, UV, AQI, AQI Seoul (lampu Namsan),
kasagumo Fuji + umur ramalannya, pesawat (callsign, arah,
ketinggian, umur), terbit/terbenam matahari, cache cadangan dan
cadangan pengaturan. Label panel murni di LiveLogic
(ageLabel/freshnessLabel/compassLabel/minuteLabel) teruji:
77 pemeriksaan, 0 gagal. Koordinat cadangan dibulatkan
36,97/127,54. Source teks dicadangkan ke GitHub
kawan-e9/sailfishlivewallpaper branch backup-v3.5.5 tanpa
keystore/password; aset biner tidak ikut snapshot teks, daftar
+ SHA256-nya di ASSETS-MANIFEST.txt. Visual wallpaper identik
v3.5.4. versionCode 88, versionName 3.5.5.

### v3.5.4 — struktur solid, visual sama

Wahyu: visual cukup dulu, tambahkan yang lain — struktur aplikasi
solid, benar-benar mengikuti cuaca semuanya (matahari, bulan,
bintang, pesawat), uji otomatis, hemat baterai layar mati,
pengaturan tersimpan. Mesin data live dipusatkan: LiveEngine satu
pintu refresh (single-flight, backoff gagal 15->120 menit, sanitasi
rentang nilai, cache cadangan snapshot terakhir-bagus LiveState
dipulihkan bila prefs kosong dan fetch gagal), LiveLogic logika
murni teruji (musim, simbol MET, kasagumo, backoff, kesegaran,
sanitasi), tests/LiveLogicTest.java 62 pemeriksaan dijalankan
otomatis oleh build-apk.sh (gagal = build berhenti). Hemat baterai:
jaringan dilewati saat layar mati bila data masih segar, alarm tick
RTC tidak lagi membangunkan CPU. Pengaturan pengguna (mode
ambience, peneduh, kunci lanskap) dicadangkan ke file internal dan
dipulihkan bila prefs kosong. Panel aplikasi menampilkan baris
status mesin live (sumber + umur data), judul versi dibetulkan.
Visual wallpaper identik v3.5.3: SceneRenderer dan aset tidak
berubah (diff app/ hanya LiveEngine/LiveLogic/LiveState baru +
Weather/LiveScheduler/MainActivity). versionCode 87,
versionName 3.5.4.

### v3.5.3 — awan & riak ikut angin asli, lampu kota bertahap

Tiga saran halus yang dipilih Wahyu. Awan bergerak ikut angin
ASLI: posisi tiap lapisan awan (tinggi/sedang/rendah) diintegrasikan
tiap frame dari vektor angin live Open-Meteo (km/jam + arah +
hembusan, lapisan tinggi lebih cepat), bukan fase fungsi waktu —
refresh data atau angin berbelok tidak membuat awan melompat, dan
bayangan awan bergerak seirama lapisan tengah. Riak danau Jepang,
danau Korea, dan laut mercusuar ikut angin: segmen riak teradvaksi
searah angin, tenang = sedikit/panjang/samar, berangin =
banyak/pendek/terang/cepat, baris dekat kamera lebih cepat;
goyang pantulan Fuji/torii dan matahari/bulan juga dari km/jam
asli. Lampu kota menyala BERTAHAP saat senja mengikuti elevasi
matahari: lampu jalan tikungan Korea dan lentera Jepang paling
awal, jendela apartemen satu-satu (ambang tiap jendela beda),
lapisan lampu penuh menyusul, jendela dek Namsan berurutan, sorot
mercusuar paling akhir; fajar padam urutan terbalik. Lainnya persis
v3.5.2. versionCode 86, versionName 3.5.3.

### v3.5.2 — musim sakura tanpa salju

Wahyu melihat titik putih jatuh di panel musim semi dan bertanya
apakah musim sakura masih ada salju. Betul, itu salah: preview
menggambar salju di panel semi, dan renderer bisa menampilkan
butir salju/nuansa dingin di musim semi bila kode cuaca salju
atau suhu <=0. Sekarang musim semi (sakura) tidak ada salju
jatuh sama sekali apa pun kode cuaca/suhunya; yang jatuh hanya
kelopak sakura merah muda sesekali pelan. Salju hanya musim
dingin. Tudung salju puncak Fuji tetap (itu gunungnya).
Lainnya persis v3.5.1. versionCode 85, versionName 3.5.2.

### v3.5.1 — jalan setapak Korea lebih berkelok, pohon samping utuh

Wahyu: jalan setapak dibuat lebih berkelok, pohon sampingnya diaudit
takut kepotong. Jalan v3.5.0 yang nyaris lurus diagonal diganti
switchback berkelok dari tangga teras Namsan: turun ke kiri,
menikung balik ke kanan, menikung lagi ke kiri ke dermaga danau,
lebar merata, tidak menyentuh gedung/tower. Koridor jalan lama dan
baru dibersihkan dan ditanami ulang; setiap pinus/semak samping
jalan ditempatkan dengan jarak aman penuh (tepi kanopi + setengah
lebar jalan + margin) sehingga tidak ada kanopi teriris tepi jalan,
batang melayang, atau pohon menembus jalan. Lampu taman 6 titik di
tikungan bergantian sisi; KR-lamps + koordinat renderer
diselaraskan. Lainnya persis v3.5.0. versionCode 84, versionName
3.5.1.

### v3.5.0 — jalan setapak Korea tidak kena Namsan Tower

Wahyu melingkari jalan setapak v3.4.9: ramp diagonal tipis ujung
runcing menusuk sudut gedung dasar Namsan. Jalan lama + halo +
lampu lama dihapus total, koridor ditanami pinus lagi, sudut gedung
dipulihkan. Teras batu mendatar di depan (bawah) gedung dasar
dengan pelataran, pagar rendah, pot semak, dinding penahan, dan
tangga turun di sisi kiri. Jalan baru landai berbentuk S, lebar
merata, ujung atas rata menyambung tangga teras (tidak menyentuh
gedung/tower), ujung bawah ke dermaga danau. Lampu taman 5 titik
rata di tepi jalan baru; KR-lamps + koordinat renderer diselaraskan.
Lainnya persis v3.4.9. versionCode 83, versionName 3.5.0.

### v3.4.9 (versionCode 82)

- Genangan dibuang (embun pagi dipertahankan, kini mengikuti titik embun).
- Variasi ambience tambahan dibuang: Aurora, Baltic Sunset, Sailfish Deep,
  Midnight Fjord (sisa elemen Water/Earth/Air/Fire + varian senja/pagi/malam).
- Pesawat digambar sendiri gaya flat Sailfish: bagus, tidak realistis,
  nyambung; jejak + callsign kecil tetap.
- Roket dan helikopter sesekali, masing-masing sekali per 2 jam
  (simulasi "Roket & heli" di aplikasi).
- Daun/kelopak jatuh sangat pelan, hanya jendela 3 menit tiap 4 jam.
- Magpie interval lama: siklus terbang 24 menit, mayoritas hinggap.
- Bintang jatuh sesekali malam cerah (~7 menit sekali, 1,2 dtk).
- Kunang-kunang samar sesekali mengikuti cuaca (hangat, lembap, tenang).
- Jalan setapak + pohon sekitarnya Korea diaudit: jalan menyambung ke
  dermaga danau, lampu persis tepi jalan, hutan tidak kotak/menembus jalan.
- Mesin render diperkokoh: frame pacing vsync 60fps rata di 60/90/120Hz,
  sinkron ulang jam animasi, smoothing semua parameter cuaca live,
  lapisan awan rendah/sedang/tinggi + visibilitas + titik embun +
  peluang hujan (Open-Meteo), ekstingsi atmosfer + scintillation bintang,
  ukuran sudut matahari/bulan musiman-anomalistik, hembusan angin natural.

### v3.4.8 — empat fitur halus (dari v3.4.6, bukan v3.4.7)

Wahyu menolak 20 fitur v3.4.7 (terlalu ramai), kembali ke v3.4.6,
lalu memilih saran halus: bayangan awan tipis melintas di lanskap
siang mengikuti angin + tutupan awan; genangan sesudah hujan reda
(0-4 jam, mengering bertahap, pantulan langit + riak cincin tipis
di jalan setapak Korea/tepi danau Jepang/karang mercusuar); embun
pagi berkilau di vegetasi saat lembap (fajar-08.30); halo bulan
tipis 22 derajat malam lembap/berawan tipis bila bulan cukup
terang. Chip simulasi cuaca baru "Sesudah hujan". Lainnya persis
v3.4.6. versionCode 81, versionName 3.4.8.

### v3.4.6 — pantulan riak, kabut pagi, kunang-kunang, AQI Seoul

Saran Muse yang dipilih Wahyu: pantulan Gunung Fuji + gerbang
torii di danau Jepang tersegmentasi garis riak mendatar bergeser
sinus mengikuti angin (makin bawah makin goyang & pudar, terklip
permukaan danau); kabut pagi berlapis di atas danau Jepang dan
menyusuri bukit Korea 04.30-08.30 melayang mengikuti angin;
kunang-kunang 14 ekor malam musim panas saja (19.00-23.30,
kedip terang sebentar gelap lama, hilang saat hujan); warna
lampu dek Namsan mengikuti AQI Seoul live Open-Meteo Air Quality
(37,57/126,98, throttle 30 mnt): biru baik, hijau sedang, kuning
buruk, merah sangat buruk (titik merah ujung antena tetap kelip
sendiri). Jalan setapak Korea dipercantik diperhalus lagi:
permukaan bergradasi lembut + sorotan tengah, batu loncatan
bergradasi tanpa outline keras, kerikil tepi rapi, pendaran
hangat lampu taman. versionCode 79, versionName 3.4.6.

### v3.4.5 — garis lereng Fuji di belakang torii

Garis alur lereng Gunung Fuji tidak lagi menembus gerbang torii:
torii dikembalikan sebagai lapisan depan persis di mask-nya, jadi
garis berhenti di tepi kasagi/shimaki/nuki/tiang dan hanya terlihat
lewat bukaan gerbang. Sisanya dipertahankan persis v3.4.4
(kasagumo ramalan Fuji, salju asimetris alami, tanpa pagoda, jalan
setapak Korea bagus, danau Korea bersih). versionCode 78,
versionName 3.4.5.

### v3.4.4 — kasagumo, salju Fuji asimetris, pagoda, jalan Korea utuh

Master Prompt 193 diterapkan sejauh tidak bertabrakan keputusan
sebelumnya: kasagumo awan topi lentikular di puncak Fuji berbasis
riwayat hujan per jam Open-Meteo (0-120 mnt sesudah hujan reda penuh,
121-180 memudar, pemicu sekunder kelembapan >=75% + awan 50-92%,
hilang saat badai/hujan deras), napas sin(t*0,45), geser angin live,
sentuh puncak Fuji berpendar sesaat, chip simulasi "Kasagumo Fuji".
Tudung salju Fuji asimetris 5 lidah diagonal beda panjang +
bayangan biru es sisi kanan terklip lereng (anti sikat-gigi).
Pagoda Chureito 5 tingkat kecil di kaki bukit kanan torii, pantulan
redup merah kaki torii di danau, kelopak semi oval merah muda.
Jalan setapak Korea digambar utuh di atas pinus menyambung gedung
dasar Namsan sampai jembatan bawah + lampu taman. Kartu info
wallpaper tetap tidak ada, exact alarm boros tidak dikembalikan,
3 lanskap, tanpa menara Jepang, satu lentera, surup bergantian.
versionCode 76 (naik, bukan turun ke 36 di file), versionName 3.4.4.

### v3.4.2 — pohon musim panas Jepang daun per helai

Pohon musim panas Jepang digambar ulang: daun per helai yang jelas
(bentuk daun sakura oval runcing bergerigi, lipatan dua sisi beda
terang, tulang daun + tangkai) berkelompok di ujung ranting kerangka
pohon yang sama dengan musim semi/gugur/dingin, kanopi tidak
beraturan mengikuti siluet musim semi dengan celah antar kelompok
daun. Tidak lagi gumpalan oval dari lingkaran bertumpuk. Sisanya
dipertahankan persis v3.4.1.

### v3.4.1 — Fuji lebih lebar landai, lentera rapi, pohon rimbun

- Gunung Fuji jauh lebih lebar & landai seperti referensi Wahyu:
  kaki melebar melewati tepi layar, lereng cekung landai, puncak
  rata lebar, tudung salju lebar dangkal bergerigi menjuntai tidak
  beraturan, bukit kaki berlapis. Torii tetap sejajar sumbu tengah.
- Stone lantern digambar ulang rapi proporsional gaya flat Sailfish:
  atap melengkung secukupnya tidak kepotong tepi layar, kotak api
  besar jendela melengkung hangat berkisi (pusat kelip tetap pas),
  tiang tebal bercincin, platform & alas batu bertingkat, tanpa
  bintik kotor. Satu lentera kanan bawah.
- Pohon Jepang musim panas rimbun hijau berlapis (kanopi penuh
  gelap-terang + helai daun), digeser masuk agar tidak kepotong tepi.
- Jalan setapak Korea warnanya diratakan satu warna pasir merata
  (garis-garis melintang dibuang), pohon pinus & lampu jalan tetap.
- Dahan Korea: bunga musim semi ditambah 300 kuntum dan daun musim
  panas ditambah 430 helai, satu pohon sakura yang sama, titik
  hinggap magpie tetap terbuka.
Build: `./build-apk.sh` (versionCode 74, versionName 3.4.1).

### v3.3 — Fuji & bukit Namsan lebih tinggi, ambience dipangkas

Ranting Korea digeser ke kiri (magpie tetap di tengah ranting),
bukit Namsan + tower dinaikkan lagi, Gunung Fuji ditinggikan dan
dilebarkan dengan punggungan jauh berlapis, pohon pinggir Fuji dan
lentera tradisional digambar ulang alami, pulau pinus + batu
loncatan di danau Jepang agar tidak sepi, wake/riak kapal
mercusuar diperhalus. Variasi ambience Indigo Rain, Snow Light,
Lagoon, Nordic Pine, Ocean Glass, Violet Mist, Amber Dusk, Ember
Night, Copper Night, Mint Frost, Baltic Ice, Graphite dibuang
dari UI dan APK (pilihan lama jatuh ke Hidup Otomatis).

### v3.2.4 — magpie tengah ranting, dahan alami, torii asli

Magpie bertengger di tengah ranting (bukan ujung). Dahan sakura Korea
digambar ulang alami: satu kerangka pohon yang sama 4 musim, bunga
per kuntum 5 petal dan daun runcing per helai (tidak menggumpal kotak).
Torii Jepang seperti asli: kasagi hitam melengkung ujung terangkat,
shimaki merah, gakuzuka tengah, nuki balok bawah menembus tiang.

### v3.2.3 — lengkung torii tegas, mercusuar utuh, gunung berlapis

- Kasagi torii diperpanjang (722..1438) dan ujungnya terangkat tegas
  melengkung, shimaki merah mengikuti lengkungnya, sejajar sumbu Fuji.
- Badan mercusuar digambar ulang utuh: pita merah-putih taper tanpa
  coak di sisi kanan, jendela kuning dan pintu coklat tetap.
- Gunung mercusuar berlapis tiga punggungan: jauh terang, Hallasan
  tengah berlekuk kawah + debu salju, depan gelap; hutan pinus di kaki.
Build: `./build-apk.sh` (versionCode 70, versionName 3.2.3).

### v3.2.2 — dahan utuh, matahari natural, pesawat kecil, surup bergantian

- Sprite dahan Korea 4 musim di-feather tepi bawah/kanan + padding
  transparan: daun tidak kepotong garis kotak lagi, satu pohon sama.
- Matahari cakram bersih pendaran RadialGradient mulus, tanpa sinar
  garis (berlaku semua lanskap).
- Ikon pesawat dikecilkan lagi (jet 8%, jumbo 9,5%, kecil 5,5%
  lebar layar), jejak contrail dua garis memudar, callsign diperkecil.
- Matahari/bulan bergantian surup: matahari tenggelam dulu, jeda
  senja 0,6 jam (simulasi ~1,5 detik), baru bulan terbit; fajar
  kebalikannya. Tidak nongol dua-duanya.
- Gerakan diperhalus: goyang dahan/pohon lambat, kepakan magpie
  70ms/frame, pitch pesawat landai, blekok wobble lambat.
Build: `./build-apk.sh` (versionCode 69, versionName 3.2.2).

### v3.2.1

- Namsan Tower dinaikkan 430px ke atas bukit: gedung dasar duduk di
  puncak bukit dua nada + teras batu, jalan berlampu disambung naik
  ke gedung dasar, lampu dek/jendela gedung dasar ikut naik.
- Matahari natural Sailfish: cakram bersih + pendaran difus
  bergradasi, sinar garis (anak TK) dihapus dari drawDisc.
Build: `./build-apk.sh` (versionCode 68, versionName 3.2.1).

### v3.2

- Melanjutkan v3.1.1: kaki torii utuh, pohon Namsan bersih,
  sorot mercusuar halus. Keputusan Wahyu terbaru dipertahankan:
  Jepang tanpa menara (Fuji tengah, torii sejajar, satu lentera
  kanan bawah), Korea satu pohon sakura semua musim + magpie
  hinggap ranting terbang ke atas, kawanan blekok, pesawat ikon
  asli diperkecil, mercusuar Hallasan + wake kapal, kartu info
  tidak ada di wallpaper.
Build: `./build-apk.sh` (versionCode 67, versionName 3.2).

### v3.1.1 — kaki torii, pohon Namsan, sorot mercusuar

- Kaki kiri torii diperpanjang masuk air sama panjang kaki kanan
  (sebelumnya kepotong berhenti di strip pantai).
- Pohon kerender aneh di Namsan dibersihkan: barisan pinus tepi
  hutan tidak lagi menimpa batang tower, gundukan oval di alas
  gedung diganti siluet bukit berombak rendah + pinus sudut saja.
- Sorot mercusuar dihaluskan: 26 lapisan tipis bergradasi memudar
  ke ujung + blur tepi + ujung membulat ke laut, tidak lagi
  segitiga kuning padat bertepi keras.
Build: `./build-apk.sh` (versionCode 67, versionName 3.1.1).

### v3.1 — koreksi detail (file koreksi Wahyu)

- Jepang tanpa menara: Fuji utuh, torii, sakura musiman, danau,
  satu lentera batu kanan bawah di depan pohon (z-order dikunci:
  pohon -> lentera foreground -> burung), glow lentera diperkecil.
- Bangau diganti kawanan blekok 7 ekor formasi V kepakan halus.
- Korea satu pohon sakura yang sama 4 musim; magpie hinggap di
  ranting kiri atas (sesekali menoleh), mengepak terbang ke atas
  menghilang, tidak diagonal. Namsan/Bukhansan referensi Wahyu.
- Mercusuar Hallasan Jeju + wake garis-V & riak haluan kapal.
- Pesawat ikon asli CC0 dipertahankan, jenis dari prefix callsign
  (kargo/widebody/turboprop/kecil/jet), ukuran diperkecil
  proporsional (jet 10,5%, jumbo 12,5%, kecil 7% lebar layar).
- Kartu info double-tap tidak dikembalikan (sudah dihapus Wahyu).
Build: `./build-apk.sh` (versionCode 66, versionName 3.1).
- Fuji digeser ke tengah, torii sejajar sumbu tengah Fuji.
- Belakang Namsan: tepi hutan pinus bervariasi + gundukan hutan
  di alas gedung, tidak kotak melayang.
- Sayap magpie halus 12 frame kepakan.

### v3.0.7 — Jepang tanpa menara, blekok, magpie ranting

- Gunung Fuji utuh tidak kepotong; Tokyo Tower & Skytree dihapus,
  sisa Fuji, torii, pohon sakura musiman, danau, lentera.
  Lentera onsen kanan digambar di depan pohon interaktif.
- Bangau Jepang dibuang, diganti kawanan blekok/kuntul 9 ekor
  frame kepakan, kecepatan konstan.
- Magpie Korea hinggap di ranting kiri atas saja, terbang ke atas
  menghilang, turun lagi ke ranting; sayap mengepak frame animasi.
- Dahan Korea satu pohon sakura yang sama semua musim, diperbagus.
- Bukhansan tiga puncak granit + Namsan Tower diperbagus.
- Gunung mercusuar siluet Hallasan ala Jeju + hutan pinus.
- Kapal mercusuar wake/riak air kena lambung & busa haluan.
- Pesawat ikon banyak variasi (jet, widebody, turboprop, pesawat
  kecil, kargo) mengikuti callsign/ketinggian pesawat yang lewat.
- Frame timing vsync Choreographer + waktu monoton, gerak
  kecepatan konstan tidak patah-patah.
Build: `./build-apk.sh` (versionCode 64, versionName 3.0.7).

### v3.0.6 — Tokyo Skytree utuh

Skytree sebelumnya terpotong rata di tengah dan melayang di atas
danau. Sekarang memakai aset jadi "Tokyo Skytree Tower Silhouette"
oleh Tokyoship (CC0/Public Domain, FreeSVG) yang dirender utuh dari
ujung antena sampai kaki di tepi danau, proporsional di belakang
lentera onsen. Lampu kelip ujung antena disesuaikan ke posisi baru.

### v3.0.4 — Fuji satu warna, sakura Jepang musiman, Korea bersih

Lereng Fuji satu warna gradasi mulus tanpa faset; area bawah
torii/lentera dibersihkan menyatu danau (strip hijau lurus dan
lentera ganda hilang). Sakura Jepang musiman lewat sprite
tree-spring/summer/autumn/winter: dingin ranting gundul bersalju
tanpa bunga, semi mekar, panas daun hijau, gugur momiji; bunga
merah muda statis lama dihapus dari JP.webp. Korea: garis
melengkung belakang Bukhansan/dek Namsan dibuang, bawah gedung
dasar Namsan dirapikan menyatu hutan pinus.

Build: `./build-apk.sh` (versionCode 61, versionName 3.0.4).

### v3.0.3 — Fuji utuh, toro flat, Bukhansan, efek Sailfish

Lereng kanan Fuji di belakang Tokyo Tower diisi utuh (tidak coak).
Lentera onsen kanan bawah dan lentera kecil tepi danau digambar ulang
flat gaya Sailfish (berdasarkan toro CC0 j4p4n), jendela api berkelip
+ uap onsen. Bukit belakang Korea jadi siluet Bukhansan tiga puncak
granit (digambar ulang dari referensi foto CC0 Jo Hanshin, Wikimedia
Commons); gunung mercusuar jadi punggungan granit berlapis, bukan
kerucut salju runcing. Efek Sailfish diperkuat: ambience wash,
vignette radial halus, grain film deterministik.

### v3.0.0 — Tokyo Tower, lampu Namsan, cuaca

Tokyo Tower digambar ulang proporsional (kaki melengkung, dek utama,
dek atas, antena merah-putih); 15 jendela kotak gedung dasar Namsan
menyala semua saat senja/malam. Pohon sakura di belakang torii
ditipiskan, lentera batu CC0 j4p4n ditambah di tepi danau (menyala
malam). Mendung: matahari/bulan tertutup bank awan, bukan cuma
redup. Hujan lebat/badai: kilat guntur difus di langit, tanpa
sambaran garis.

### v2.9.8 — aset SVG lisensi terbuka

Ranting sakura, Skytree, torii, magpie, bangau, camar, mercusuar,
kapal layar, dan kuntum sakura memakai vektor CC0 dari
FreeSVG/OpenClipart; Tokyo Tower dan Gunung Fuji memakai Fluent Emoji
(MIT, Microsoft). Warna disamakan ke palet Sailfish, animasi dan efek
live tetap dari renderer sendiri. Namsan Tower tetap gambar sendiri.
Detail sumber dan lisensi: `app/src/main/assets/sprites/LICENSES.txt`
dan katalog `~/workspace/sailfish/svg-candidates/KATALOG-SVG.md`.
