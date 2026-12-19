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

# Living Geographic Ambience v4.0.52 — kotak langit, meteor, HUD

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

# Living Geographic Ambience v4.0.51 — langit gradien + pesawat 60 fps aman

APK/ZIP dibuat 2026-12-19 atas perintah + persetujuan build
eksplisit Wahyu. versionCode 182, versionName 4.0.51,
package berdampingan id.wahyu.sailfishwallpaper.test,
label Living Geographic Ambience, minSdk 26, targetSdk 34.
Tes 864 pemeriksaan, 0 gagal. Aset 361/361 cocok manifest,
192.412.490 byte.

Ditambah / diperbaiki:
- 38 plate langit (sky-moon + cloud genus) 1080 q95
  alpha_quality 100 dari asli 2160 lossless (Opsi C Wahyu:
  langit/gradien tidak dikompres agresif, anti banding/kotak);
  plate daratan tetap q88. Gradasi langit 129 stop kubik +
  deband tetap, kunci cache langit lengkap.
- Mode 60 fps aman: naik hanya bila draw EMA < 7 ms
  berkelanjutan + saver rendah + thermal aman; turun halus
  ke 30 fps rata saat battery saver/thermal/frame-drop,
  tanpa judder/dim. Dasar tetap 30 fps rata.
- Timing pesawat + contrail dipisah dari decode/crossfade
  plate (dt ter-clamp <= 0,05 dtk); tetap di belakang Namsan.

Ikut masuk dari v4.0.50 (APK tersendiri tidak dibuat):
- Aset dikecilkan 759.507.653 -> 186.315.132 byte, lalu
  192.412.490 byte sesudah plate langit q95; 361 file tetap,
  tidak ada fitur/plate dibuang, kualitas tampil dipertahankan.
- Anti flicker/dim: 30 fps rata, fade plate sekali, decode
  async 2 thread, cache LRU 32.

Dibuang sebelumnya dan tetap tidak ada: scene/tanggalan
Jepang (v4.0.48), fitur API key/proxy (v4.0.49).
Dua lanskap saja: Korea + Mercusuar Indonesia.
Detail lengkap per versi ada di README.md dan HANDOVER.md.

---

# Living Geographic Ambience v4.0.49 — semu kotak langit + hapus API key

Mask feather plate menggantikan clip keras; API key opsional
dihapus total, sumber gratis tanpa key. Penghapusan Jepang
v4.0.48 ikut masuk. Tes 859/0, aset 361/361
(759.507.653 byte). Detail di README.md.

---

# Sailfish Live Wallpaper v2.5 — bangunan ala referensi + kapal berlayar sangat pelan

Kelanjutan v2.4 (kunci tanda tangan sama, langsung ditimpa;
versionName 2.5 / versionCode 16 di build-apk.sh — manifest memang
tidak memuat versi). Interaktif lain TIDAK diubah
(pesawat radar, bintang, bulan fase, cuaca, simulasi, lampu gedung
tetap persis v2.4): kapal/jung berlayar SANGAT pelan bolak-balik di
lanskap berair, digambar prosedural di SceneRenderer.drawBoat
(wallpaper + pratinjau/simulasi sama, posisi fungsi waktu sehingga
selalu sinkron dan selalu terlihat di rentangnya; berbalik arah
halus di ujung, badan menyempit sesaat seperti berputar, bobbing &
miring ombak kecil). Jenis per lanskap: jung layar krem Ha Long
(Vietnam), jung layar MERAH khas Victoria Harbour (Hong Kong),
kapal atap kanopi (Singapura), perahu layar persegi danau (Jepang),
perahu layar kecil (Korea), longtail berporos panjang (Thailand),
perahu dayung (moat Angkor Kamboja), perahu layar (mercusuar/OTHER).
Malaysia & Jakarta tidak diberi kapal (foreground darat/taman, tidak
ada air). Wake garis-V + riak haluan sekuat kecepatan, pantulan
badan/layar gepeng samar di air, malam lentera kapal menyala +
jendela kabin hangat + jejak cahaya lentera di permukaan (seirama
lampu gedung). Hujan deras/badai kapal berlindung (sama seperti
burung/pesawat), kabut samar. Periode bolak-balik 260-380 detik.
Art v2.5 (art-src/make-landscapes-v25.py): bangunan/landmark per
negara dibuat ala referensi flat pengguna dengan sentuhan Sailfish;
kapal statis di aset (jung Vietnam, jung merah Hong Kong, longtail
Thailand) dihapus agar hanya kapal bergerak renderer yang terlihat.
Pratinjau: preview-v2.5.jpg. Build final v2.5 (versionCode 16),
belum teruji di HP pengguna.

---

# Sailfish Live Wallpaper v2.4 — kembali flat Sailfish v2.2 diperhalus, lampu live

Kelanjutan v2.3 (kunci tanda tangan sama, langsung ditimpa). Pengguna:
v2.3 painterly jatuhnya bukan Sailfish wallpaper, seperti gambar web
diedit, malam pucat tidak interaktif. v2.4 kembali ke gambar flat
Sailfish ala v2.2, dirender ulang per negara dan diperhalus
(art-src/make-landscapes-v24.py): bukit/gunung kurva mulus bergradasi
(tidak kotak/lancip), Fuji/Merapi/Mayon lereng cekung bertudung salju
mengikuti kontur, Tembok Besar mengalir mengikuti punggung bukit dengan
menara jaga beratap proporsional, Borobudur menapak dengan stupa duduk
di undakan, kelapa pelepah rimbun, Marina Bay tiga menara meruncing +
skypark melengkung + Supertree, hanok Korea menapak tanah desa (tidak
melayang) dan Menara Namsan berbadan menara kokoh (bukan tiang), sakura
Jepang di darat tepi danau (bukan di kolam). Aset resolusi tinggi
2160x4800 (ukuran besar 80-100 MB tidak masalah kata pengguna).

Lampu juga live: tiap negara punya lapisan lampu terpisah
(landscapes/KEY-lamps.webp). Siang cerah lampu mati (jendela kaca
pucat), senja menyala bertahap mengikuti elevasi matahari setempat,
malam menyala penuh (Singapura/Hong Kong/Jakarta jendela gedung,
hanok, pagoda, lampu jalan, Supertree), fajar padam lagi. Warna waktu
seperti Sailfish pertama: pagi hangat, siang cerah, malam pekat tidak
pucat dengan lampu menyala. Pesawat radar, bintang, bulan fase,
burung, cuaca slow, simulasi, dan kerangka latar Bus Radar tetap.
Pratinjau: preview-v2.4.jpg (17 negara siang + 6 malam lampu nyala).
Belum teruji di HP pengguna.

---

# Sailfish Live Wallpaper v2.3 — lanskap negara dibuat ulang realistis

Kelanjutan v2.2 (kunci tanda tangan sama, langsung ditimpa). Pengguna:
v2.2 sudah sesuai harapan, cuma gambar per negara aneh (gunung Jepang/
China/Thailand/Filipina/Korea, stupa Borobudur melayang, kelapa seperti
laba-laba, Marina Bay seperti payung). v2.3 mengganti 17 aset
landscapes/ (1440x3200) dari gambar flat segitiga-kotak prosedural
menjadi lukisan painterly realistis elegan ala ambience Sailfish,
proporsional: hanok + Namsan Korea, Fuji + torii + pagoda + sakura
Jepang, Borobudur berundak menapak sawah + Merapi Jateng, Monas
Jakarta, Gedung Sate Jabar, Tugu Yogya, Bromo + Semeru Jatim, gunung
api + kelapa Indonesia, Marina Bay Sands + Supertree Singapura,
Ha Long Vietnam, Angkor Kamboja, Wat Arun Thailand, Petronas
Malaysia, Victoria Harbour Hong Kong, Tembok Besar China, Taipei 101
Taiwan, Mayon + Chocolate Hills Filipina. Langit lukisan dipotong
transparan hybrid (kandidat langit + garis horizon per kolom, skrip
art-src/process-landscapes-v23.py) agar gunung berkabut tidak
terpotong/melayang dan matahari/bulan/bintang tetap berjalan di
belakang landmark; cahaya siang-malam, cuaca, burung, pesawat radar,
simulasi, dan kerangka latar Bus Radar v2.2 tidak berubah.
Pratinjau semua negara: preview-v2.3.jpg. Belum teruji di HP pengguna.

---

# Sailfish Live Wallpaper v2.2 — spesifikasi tahap 1-5 diterapkan

Kelanjutan v2.1 (kunci tanda tangan sama, langsung ditimpa), menerapkan
dua berkas spesifikasi pengguna: tahap 1-3 (langit, cuaca, lanskap)
dan tahap 4-5 (radar pesawat, izin latar belakang). Sebagian besar
sudah ada di v2.1; celah yang ditutup di v2.2:

- **Tahap 3**: lanskap Korea kini ada Menara Namsan Seoul di bukit jauh
  + desa hanok; Jawa Tengah ada Borobudur + Prambanan kecil. Label
  "Hanok & Namsan Korea". Deteksi lokasi akurasi seimbang tingkat kota
  (jaringan dulu, GPS cadangan), geocoder + bounding box 16 wilayah,
  kunci lanskap manual tetap.
- **Tahap 1**: burung memakai jendela jam spesifikasi 06:00-08:30 &
  16:30-18:30 digabung jendela terbit/terbenam asli (diredam saat
  masih gelap), dan tidak muncul saat hujan deras/badai.
- **Tahap 2**: hujan 25-28 garis tipis sangat pelan (~30% opasitas);
  salju 28 butir, dan suhu <=0°C memberi nuansa salju dingin sangat
  samar walau cerah. Gagal/offline: data cuaca tersimpan tetap dipakai,
  percobaan ulang berjeda 15 menit (tidak spam jaringan).
- **Tahap 4**: radar pesawat OpenSky tetap (kotak ±0,38°, >1.500 m,
  melintas sesekali arah kompas asli, contrail, strobe malam,
  disembunyikan hujan deras/badai).
- **Tahap 5**: BootReceiver kini juga QUICKBOOT_POWERON dan
  MY_PACKAGE_REPLACED (jadwal latar hidup lagi sesudah restart/update);
  onboarding OriginOS ditambah langkah 5 "Terapkan jadi wallpaper
  hidup" (ACTION_CHANGE_LIVE_WALLPAPER) dan ringkasan tahap 1-5 di
  aplikasi. WorkManager/DataStore/Kotlin tetap diganti kerangka Bus
  Radar Java terbukti di vivo (alarm per menit + heartbeat +
  JobScheduler persisten 15 menit, render tanpa HTTP/GPS, 30 FPS saat
  terlihat, 0 FPS layar mati); bintang tetap lebih jelas dari
  spesifikasi atas keluhan pengguna sebelumnya. Belum teruji di HP
  pengguna.

---

# Sailfish Live Wallpaper v2.1 — radar pesawat asli + kunci lanskap

Kelanjutan v2.0 (kunci tanda tangan sama, langsung ditimpa), menerapkan
spesifikasi lanjutan Wallpaper v2.0 dari pengguna. Sebagian besar
spesifikasi sudah ada di v2.0 (astronomi matahari/bulan Meeus/bintang
LST jelas, burung pagi-sore, cuaca Open-Meteo `cloud_cover` + cadangan
MET Norway sangat slow, lanskap 17 negara penuh + bounding box,
simulasi negara/cuaca/bulan/waktu, render 30 FPS saat terlihat dan
0 FPS saat layar mati/tertutup, thread render tanpa HTTP/GPS, jalan
di latar pola Bus Radar tanpa refresh, onboarding OriginOS).
Yang baru di v2.1 dari spesifikasi itu:

- **Radar pesawat melintas real-time (OpenSky Network ADS-B, §5)**:
  di latar tiap 5 menit (menyatu siklus cuaca 10 menit) mengambil
  pesawat mengudara terdekat dalam kotak ±0,38° (~40 km, koordinat
  kotak dibulatkan 2 desimal) dari lokasi, ketinggian >1.500 m.
  Pesawat hanya melintas sesekali (±35 detik tiap ±2,5 menit) di
  langit atas, arah kiri-kanan sesuai kompas aslinya, posisi vertikal
  sesuai altitude, contrail tipis memudar, malam strobe merah
  berkedip pelan; disembunyikan saat hujan deras/badai atau tidak
  ada pesawat. Callsign tampil di info pratinjau. Gagal/rate-limit
  OpenSky = diam dengan jeda panjang, wallpaper tetap jalan.
  Simulasi pesawat ditambahkan (Radar asli / Simulasi melintas /
  Tidak ada) agar bisa diuji kapan pun.
- **Kunci lanskap manual (§4)**: chip "Kunci lanskap wallpaper"
  (GPS asli + 17 negara + Mercusuar) mengunci lanskap wallpaper;
  cuaca, matahari, bulan, bintang, dan pesawat tetap asli mengikuti
  tempat pengguna. Simulasi pratinjau tidak mengubah kunci.
- Status panduan OriginOS kini menyegarkan sendiri di aplikasi.

Catatan jujur: WorkManager/DataStore/Kotlin di spesifikasi tetap
diganti kerangka Bus Radar Java yang sudah terbukti di vivo pengguna
(alarm per menit + heartbeat + JobScheduler persisten); bintang
tetap lebih jelas dari 60-80 titik spesifikasi atas keluhan pengguna
sebelumnya. Belum teruji di HP pengguna.

---

APK terpisah dari Sailfish Launcher: wallpaper hidup untuk sistem UI/launcher
bawaan vivo, tanpa harus jadi launcher utama. Langsung timpa v1.9 (kunci
tanda tangan sama). File lebih besar tidak apa-apa kata pengguna:
aset resolusi tinggi detail elegan. Satu gambar yang sama siang & malam
(matahari terbit sedikit, naik, turun; malam bulan berjalan), slider
"Waktu pratinjau" tetap bisa digeser, tanpa tombol jam contoh.

Baru di v2.0 dari tanda lingkaran hijau pengguna di v1.8/v1.9
("ini apa wkwkw"): awan oval besar bertepi keras dibuang, diganti
helai awan tipis pipih bertepi pudar total yang melayang sangat
perlahan; hanok Korea tidak lagi kotak samar — atap giwa melengkung
berujung terangkat, dinding plester krem, jendela hanji berpendar
berkisi kayu, pintu kayu, pilar, fondasi batu, onggi, dan pinus
Korea berumpun. Aset scene utama dibuat ulang native 2160x4800
detail (pegunungan berlapis bersalju tipis, ratusan pinus berlapis,
lahan terbuka tepi danau, mercusuar berpagar dan bertekstur batu,
danau berkilau rapat), 24 ambience dinaikkan ke 1440x3200 tajam.
Semua fitur slow v1.9 tetap:

Dari v1.9, spesifikasi Dynamic Scenic Live Wallpaper pengguna:
- Cuaca Open-Meteo persis endpoint spesifikasi, termasuk `cloud_cover`:
  tutupan awan di atas 75% menyembunyikan matahari/bulan di balik awan
  (tinggal pendaran), di bawahnya visibilitas diskalakan tutupan awan.
  Persen awan tampil di pratinjau.
- Cadangan MET Norway Locationforecast 2.0 compact (User-Agent
  `ScenicWallpaperApp/1.0`) bila Open-Meteo timeout/gagal: suhu, tutupan
  awan, dan simbol cuaca dipetakan ke kode WMO. Sumber cuaca aktif tampil
  di pratinjau (Open-Meteo / MET Norway).
- Bintang katalog nyata: 82 bintang terang (subset Yale Bright Star
  Catalog: RA, deklinasi, magnitudo, warna) diproyeksikan dari Local
  Sidereal Time + lintang/bujur pengguna, jadi rasi bergeser timur ke
  barat seiring jam; kelip sangat pelan, paralaks halus saat geser layar,
  slider pratinjau ikut menggeser langit. Mendung/hujan nyaris hilang.
- Fase bulan Meeus offline persis spesifikasi: Julian Day - JD 2451550.1
  dibagi bulan sinodis 29,53058867 hari, rentang nama fase sesuai tabel
  (baru/sabit/kuartal/cembung/purnama), persen terang di pratinjau.
- Geo bounding box persis tabel spesifikasi untuk 16 negara/wilayah
  (KR, JP, ID-JT/DIY, ID-JK, ID-JB, ID-JI, ID, SG, VN, KH, TH, MY, HK,
  CN, TW, PH) sebagai cadangan bila geocoder offline; geocoder tetap
  didahulukan. DIY tetap dipisah (Tugu Yogyakarta) dari Jawa Tengah
  (Borobudur) atas permintaan pengguna sebelumnya.
- Izin lokasi latar (`ACCESS_BACKGROUND_LOCATION`) + onboarding OriginOS
  di aplikasi: panduan 4 langkah berstatus (lokasi selalu, baterai tanpa
  batas, auto-start/background running vivo, alarm tepat) dengan tombol
  langsung ke pengaturan masing-masing.
- Partikel cuaca sangat slow sesuai spesifikasi: hujan maks 35 garis
  opasitas ~30% jatuh sangat pelan, salju maks 30 butir melayang sinus,
  burung 5-7 ekor hanya 150 menit sesudah terbit dan 90 menit sebelum
  sampai 30 menit sesudah terbenam.
- Arsitektur latar pola Eumseong Bus Radar dipertahankan (pengganti
  WorkManager/DataStore/Kotlin di spesifikasi, tanpa dependensi baru):
  alarm tepat tiap menit + heartbeat 15 menit + JobScheduler persisten
  15 menit, cuaca/lokasi disegarkan sendiri tiap 10 menit, render 30 FPS
  hanya saat terlihat dan berhenti total saat layar mati/tertutup.
  Wallpaper tidak melakukan HTTP/GPS di thread render; membaca state
  tersimpan terakhir.

Pasang: buka aplikasi -> ikuti "Panduan latar OriginOS" 1-4 ->
"Pasang jadi wallpaper hidup" -> Terapkan untuk Layar utama (dan Layar
kunci bila mau). Paket id.wahyu.sailfishwallpaper, kunci tanda tangan sama
dengan launcher dan versi sebelumnya.

Tambahan v2.0 lanjutan dari keluhan pengguna berikutnya:
- Bintang malam JELAS elegan: sebelumnya nyaris tidak kelihatan karena
  visibilitas cuaca mengalikan sampai ~4%. Sekarang lantai visibilitas
  35% (cuaca hanya meredupkan), bintang katalog nyata lebih besar
  berpendaran + kilau silang tipis, medan 190 bintang latar, Bima
  Sakti tipis diagonal, garis rasi Biduk & Orion; semuanya bergeser
  mengikuti Local Sidereal Time/jam asli.
- Lanskap khas tiap negara PENUH satu layar (tidak harus gunung
  danau): 17 aset landscapes/ 1440x3200 — desa hanok Korea, Fuji +
  torii + sakura Jepang, Borobudur + sawah Jateng, Monas Jakarta,
  Gedung Sate Jabar, Tugu Yogya, Bromo Jatim, gunung-kelapa
  Indonesia, Marina Bay Singapura, Ha Long Vietnam, Angkor Kamboja,
  Wat Arun Thailand, Petronas Malaysia, Victoria Harbour Hong Kong,
  Tembok Besar China, Taipei 101 Taiwan, Mayon Filipina. Di luar
  daftar: mercusuar Sailfish. Pindah negara = lanskap berganti
  sendiri dari lokasi asli.
- Simulasi di aplikasi: chip negara/lanskap, cuaca (cerah, berawan,
  mendung, gerimis, hujan, salju, kabut, badai), fase bulan (baru,
  sabit awal, kuartal, cembung, purnama terang, sabit akhir), chip
  waktu (fajar sampai tengah malam), tombol putar gerak matahari,
  bulan, dan bintang mengikuti pergerakan aslinya (1 hari = 60
  detik), dan reset. Simulasi hanya pratinjau; wallpaper tetap
  mengikuti lokasi, cuaca, dan fase bulan asli.
