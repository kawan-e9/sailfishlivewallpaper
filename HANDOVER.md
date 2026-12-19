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
