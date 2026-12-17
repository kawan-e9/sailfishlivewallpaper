# Handover Sailfish Live Wallpaper v4.0.11 — untuk Muse akun lain

Dokumen ini dibuat 2026-12-18 KST atas permintaan Wahyu, supaya
pengembangan bisa dilanjutkan Muse di akun lain tanpa mengulang dari nol.
Baca dokumen ini dulu, lalu `README.md` (riwayat per versi sangat detail),
`BACKUP-GITHUB.md`, `DATA_SOURCES.md`, dan `ASSETS-MANIFEST.txt`.

## Keadaan terakhir

- Aplikasi: **Sailfish Live Wallpaper**, live wallpaper Android Java + Canvas
  gaya Sailfish OS ambience, pemakaian pribadi Wahyu (bukan publikasi Play Store).
- Package: `id.wahyu.sailfishwallpaper`. Nama tetap Sailfish Live Wallpaper
  (keputusan Wahyu, jangan diganti).
- Versi terakhir yang dikirim ke Wahyu: **v4.0.11, versionCode 142,
  versionName 4.0.11**, minSdk 26, targetSdk 34. Wahyu menyetujui
  previewnya ("Jos") dan ZIP sudah dikirim 2026-12-18 pagi KST.
- Repo publik: `kawan-e9/sailfishlivewallpaper`
  (https://github.com/kawan-e9/sailfishlivewallpaper).
- Branch source terbaru: **`backup-v4.0.11`** — 33 file teks source +
  dokumen ini. `main` masih source v2.5 + landing GitHub Pages; jangan
  menganggap `main` sebagai versi terbaru.
- ZIP v4.0.11 yang sudah dikirim ke Wahyu: 80.455.049 byte,
  SHA256 `6529c660daa5be7527f5de86b4498b7b257e9366b5937b1472b656b814ba56c8`,
  berisi APK + `SHA256SUMS.txt` saja.
- APK v4.0.11: 81.625.413 byte,
  SHA256 `13baa9d4c1e0b13fa53a927acb669085a5c64f0be138cd5ee7c9276d2c6293e4`.
- Uji otomatis terakhir: **511 pemeriksaan, 0 gagal**
  (`tests/LiveLogicTest.java`, dijalankan `run-tests.sh` dan otomatis
  di awal `build-apk.sh`; gagal = build berhenti).
- Wahyu memakai HP Samsung (One UI). Panduan baterai: Pengaturan >
  Aplikasi > Sailfish Live Wallpaper > Baterai > Tanpa batas.
  Ia juga pernah menguji di vivo (OriginOS): perlu auto-start +
  background running + kunci aplikasi di recent apps.

## Yang TIDAK ada di GitHub (penting)

Snapshot GitHub Muse hanya menerima teks UTF-8 (maks 16 MiB), jadi
branch ini **tidak** berisi:

1. **44 aset biner** (ambience WebP, landscape PNG, sprite; total
   ±81 MB, sengaja maksimal 50–100 MB atas izin Wahyu supaya tidak
   pecah/pixelated). Semua tercatat path + ukuran + SHA256 di
   `ASSETS-MANIFEST.txt`. Untuk build ulang persis, pulihkan aset dari
   APK/ZIP v4.0.11 yang dipegang Wahyu: ekstrak `assets/` dari APK ke
   `app/src/main/assets/`, lalu cocokkan SHA256 terhadap manifest.
   Jangan mengarang/mengganti aset dari nol tanpa persetujuan Wahyu —
   visualnya hasil iterasi panjang dan banyak yang sudah ia setujui.
2. **Keystore + password** — tidak pernah di-push dan jangan pernah
   diminta/dikirim lewat chat/GitHub. Build v2.6–v4.0.11 memakai kunci
   debug lokal yang sama sehingga bisa saling menimpa, tetapi tidak
   menimpa v2.5 asli. Sertifikat SHA-256 diawali `10b28b09…` dan
   diakhiri `…e27d0f`. Tanpa keystore yang sama, APK build baru tidak
   bisa menimpa instalasi Wahyu (harus uninstall dulu / Play Protect
   mungkin memperingatkan developer belum dikenal). Sampaikan ini jujur
   sebelum mengirim APK dari akun lain.
3. APK/ZIP hasil build dan folder `build/`/`dist/`.

## Cara melanjutkan

1. Ambil branch `backup-v4.0.11` langsung dari GitHub (Wahyu tidak mau
   download/upload manual bila bisa dihindari).
2. Pulihkan aset biner dari APK v4.0.11 seperti di atas; verifikasi
   terhadap `ASSETS-MANIFEST.txt`.
3. Toolchain yang dipakai: Temurin JDK 17, Android build-tools 35,
   platform android-35. `build-apk.sh` membaca `TOOLCHAIN_ROOT`
   (default `~/workspace/.build-kawan` dengan `jdk/`, `bt/android-15/`,
   `plat/android-35/android.jar`); sesuaikan env bila toolchain beda.
4. Build: `./build-apk.sh` → `dist/Sailfish-Live-Wallpaper-v<versi>.apk`.
   Naikkan versionCode di atas 142 untuk revisi apa pun (downgrade
   ditolak Android), dan samakan versionName, nama file output, judul
   panel di `MainActivity`, dan entri README.
5. **Aturan pengiriman Wahyu (wajib): preview dulu, tunggu persetujuan,
   baru kirim ZIP** — kecuali ia eksplisit meminta file langsung.
   Preview = beberapa lembar adegan krusial (panel, utama, topik yang
   dibahas, musim/gerak), komposit aset asli representatif renderer,
   dan sampaikan jujur bahwa itu bukan screenshot perangkat.
   ZIP berisi APK saja (+ `SHA256SUMS.txt` bila perlu), jangan
   menambahkan source/aset duplikat yang menggandakan ukuran.
6. Pola yang berhasil: **satu-dua hal penting per versi, preview dulu,
   cocok lanjut, tidak cocok balik ke versi sebelumnya.** Bundel besar
   pernah ditolak (v4.0.2). Wahyu berkomunikasi Bahasa Indonesia
   informal dan minta penjelasan **detail banget** saat membahas
   saran/perbaikan; istilah teknis dijelaskan dengan bahasa sederhana.
7. Jangan push ke `main`, merge branch cadangan, atau upload APK ke
   GitHub Release tanpa persetujuan eksplisit Wahyu. Branch cadangan
   teks mengikuti pola `backup-v<versi>`.

## Isi aplikasi (ringkas; detail di README)

Perubahan terakhir (pagi 2026-12-18, atas foto + referensi vector
Wahyu): v4.0.9 Namsan dirombak dari foto (tower lama dibuang dari aset
`KR.png`/`KR-lamps.png`, digambar vektor di renderer, menara transmisi
kedua ditambah), v4.0.10 detail diperhalus + menara samping dikecilkan
dari 66% ke ~48% Namsan, v4.0.11 gaya diganti **vector flat** — dek
teal jendela titik-titik, antena segmen merah-krem solid, tiang biru
muda polos, gedung dasar garis horizontal teal, dan **menara samping
satu gaya vector yang sama** ("Bentuk harus sama untuk Namsan dan
sampingnya"), lampu merah kedua menara berkelip malam, shaft malam
warna AQI Seoul. Hanya bentuk Namsan + menara samping yang berubah di
v4.0.11; semua fitur lain tetap persis v4.0.10. Gambar stok
ber-watermark dari referensi tidak ditempel, bentuk digambar ulang.

Tiga lanskap saja: **Korea** (Namsan Tower vector, apartemen Seoul, jalan
setapak switchback ke dermaga danau, dahan sakura kiri atas + magpie,
pegunungan asimetris lima puncak gaya 일월오봉도), **Jepang** (Fuji
lebar landai seperti referensi Wahyu, torii di danau, satu lentera batu
kasuga-doro, sakura musiman, kasagumo membaca ramalan kawasan Fuji),
**Mercusuar** (menara merah-putih, karang, kapal, camar, gunung
Hallasan/Bukhansan). Negara lain jatuh ke Mercusuar.

Mesin live: cuaca Open-Meteo + fallback berlapis multi-provider +
circuit breaker, angin/gust, nowcast, UV, PM2.5/PM10/AQI (Hwangsa
debu kuning dari PM10 Seoul), pollen, visibilitas, METAR RKSI/RJTT,
pesawat OpenSky/adsb.fi mengikuti negara lanskap (dua pesawat,
callsign + ucapan hari libur kecil di bawahnya), ISS live, hari libur
nasional + tradisional Korea dan Jepang (kalender Asia/Seoul /
Asia/Tokyo, Nager.Date live + tabel cadangan), astronomi offline
NOAA/Meeus dengan **azimuth/ketinggian matahari-bulan asli**,
golden/blue hour + landmark di panel GeoAstro, Bima Sakti mengikuti
LST, rasi sidereal alt/az asli, hujan meteor tanggal puncak asli,
gerhana bulan tanggal pasti + simulasi blood/strawberry/blue/red moon,
fenologi vegetasi 12 bulan kontinu digeser anomali suhu, akumulasi
salju menumpuk-bertahan-mencair persisten di disk, langit
mengantisipasi hujan dari tren tekanan, kebasahan mengering, sentuhan
halus berdenyut, widget layar utama (jam/tanggal/cuaca/hari besar),
panel simulasi lengkap (chip negara/cuaca/fase/musim/hari libur,
slider bulan, putar musim 1 tahun 60 detik, putar ramalan 24 jam
60 detik, bar navigasi melayang ↑ Atas / ◎ Simulasi / ↓ Bawah).

Mesin render v4.0.7+: canvas hardware GPU (`lockHardwareCanvas`,
fallback software permanen), thread render khusus, pacing adaptif
60↔30 fps rata dari EMA waktu draw, sprite fase bulan ter-cache,
0 fps saat layar mati/offscreen, sensor cahaya + baterai hemat
memperlambat frame. Simulasi hanya pratinjau di aplikasi; wallpaper
terpasang selalu data asli. Chip simulasi harus otoritatif dan langsung
terlihat (bug lama: pilihan simulasi tidak keluar).

## Keputusan Wahyu yang tidak boleh dilanggar

- Tanpa parallax sentuh, tanpa kartu info di wallpaper terpasang
  (panel hanya di aplikasi), tanpa efek bulat-bulat/riak lingkaran,
  tanpa genangan, tanpa kupu-kupu siang, tanpa scene/negara baru.
- **Aurora dan pasang surut ditolak** ("aneh banget", v4.0.2 dianggap
  belum dibuat) — jangan dikembalikan dalam bentuk apa pun.
  Salju Fuji musiman dan slider salju/Hwangsa juga ditolak.
  Hantu/obake tidak dibuat.
- Gunung Korea 일월오봉도 sudah ok, jangan dirombak. Bentuk/salju/
  tekstur Fuji seperti referensi Wahyu, jangan diubah. Asap pemanas
  apartemen Korea musim dingin dipertahankan persis. Apartemen tanpa
  balkon/AC. Salju di ranting sakura Korea dibuang (ranting gundul).
  Rim light bulan-Namsan dibuang. Gereja/salib merah Natal dibuang;
  Sinterklas kecil proporsional malam saja. Hanok dibuang; menara
  Jepang (Tokyo Tower/Skytree/pagoda) dibuang.
- Matahari dan bulan bergantian dengan jeda senja, tidak pernah
  tampil bersama. Bulan di bawah cakrawala memang tidak digambar
  (konsekuensi azimuth asli yang disetujui Wahyu).
- Data live mengikuti negara lanskap yang dipilih, bukan GPS Wahyu
  (pesawat, hari libur, musim, jam scene); cuaca utama data lokasi
  asli kecuali simulasi. Aset besar maksimal asal benar-benar dipakai,
  bukan padding. Fitur baru harus interaktif sungguhan, halus, tidak
  menumpuk ramai, bukan tempelan gambar konsep.
- API key rahasia tidak di-hardcode; adapter ber-key hanya aktif bila
  Wahyu mengisi key sendiri di panel atau URL proxy HTTPS. Exact
  alarm boros per menit tidak dikembalikan.

## Belum terkonfirmasi / langkah berikutnya

- Bentuk vector Namsan + kelip menara samping v4.0.11 (baru dikirim,
  belum dikonfirmasi Wahyu dari HP-nya), kelancaran GPU/thread render
  v4.0.7, widget, jalur cepat ramalan v4.0.8, dan banyak fitur live langka (gerhana, meteor puncak,
  Hwangsa pekat, flypast jet Gwangbokjeol 15 Agu 10.00–10.02 Seoul)
  belum terkonfirmasi tuntas di HP Wahyu — nilai dari laporan/screenshot
  dia, jangan mengklaim sudah terbukti di perangkat.
- Keputusan terbuka: push source ke `main` dan/atau APK GitHub
  Release — menunggu persetujuan Wahyu.
- Kalau Wahyu bilang "masih patah-patah" atau mengirim screenshot bug,
  perbaiki dari source versi terakhir, naikkan versionCode, preview
  dulu. Kalau ia bilang cocok, kirim ZIP yang sudah siap tanpa rebuild.
