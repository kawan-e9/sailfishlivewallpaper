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
