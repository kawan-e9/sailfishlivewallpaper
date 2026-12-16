# Sailfish Live Wallpaper

Live wallpaper Android terinspirasi **Sailfish OS Ambience**: satu
pemandangan flat yang hidup mengikuti tempat, waktu, cuaca, dan musim
pengguna — bukan sekadar gambar yang berganti. Matahari terbit dan
tenggelam mengikuti jam setempat, malam digantikan bulan yang bentuknya
mengikuti fase aslinya, bintang bergeser mengikuti langit, lampu gedung
menyala saat senja, dan kapal berlayar sangat pelan di lanskap berair.

Versi saat ini: **v2.5** (versionCode 16) · package
`id.wahyu.sailfishwallpaper` · minSdk 26 · targetSdk 34 · Java murni
tanpa dependensi eksternal.

> Proyek pribadi untuk pemakaian sendiri. Terinspirasi bahasa desain
> Sailfish OS (Ambience, pulley, tipografi ringan); bukan produk Jolla
> dan tidak memakai aset proprietary Sailfish UI/Silica.

---

## Fitur lengkap

### Langit hidup mengikuti waktu setempat
- **Matahari berjalan** di busur terbit–terbenam lokasi pengguna:
  pagi muncul sedikit di balik bukit dengan cahaya oranye, naik perlahan,
  siang tinggi kuning pucat, sore turun, senja tenggelam di balik
  landmark. Pantulan di air mengikuti posisinya.
- **Warna hari berubah halus**: fajar hangat, pagi warna pagi, siang
  cerah, sore menghangat, senja ungu-amber, malam pekat (tidak pucat).
  Perpindahan warna mengikuti elevasi matahari asli, bukan jadwal kaku.
- **Bulan berjalan semalaman** menggantikan matahari, dengan **fase asli**
  (baru, sabit awal, kuartal pertama, cembung awal, purnama, cembung
  akhir, kuartal akhir, sabit akhir) dihitung offline dari jangkar bulan
  baru 6 Jan 2000 18:14 UTC + bulan sinodis rata-rata 29,53058867 hari
  (Meeus, *Astronomical Algorithms*), lengkap dengan persen terang.
- **Bintang katalog nyata** (subset Yale Bright Star Catalogue: RA,
  deklinasi, magnitudo, warna) diproyeksikan dengan Local Sidereal Time
  + lintang/bujur pengguna, sehingga rasi bergeser timur→barat
  15° per jam seperti langit asli; kelip sangat pelan, Bima Sakti tipis,
  garis rasi Biduk & Orion, paralaks mengikuti geseran layar.
- **Burung** 5–7 ekor formasi V melintas sangat pelan 2–3 menit, pagi
  keluar dan sore pulang (jendela 06:00–08:30 & 16:30–18:30 digabung
  jendela terbit/terbenam asli); hilang saat hujan deras/badai.
- **Radar pesawat OpenSky (ADS-B)**: pesawat mengudara terdekat dalam
  ±40 km (ketinggian >1.500 m, ada callsign) sesekali melintas
  ±35 detik tiap ±2,5 menit, arah sesuai kompas aslinya, posisi vertikal
  sesuai altitude, contrail tipis memudar, malam strobe merah berkedip
  pelan; disembunyikan saat hujan deras/badai atau tidak ada pesawat.
  Callsign tampil di info pratinjau (✈ …).

### Cuaca & musim live (tanpa refresh manual)
- Cuaca lokasi saat ini dari **Open-Meteo** (`cloud_cover`): tutupan
  awan >75% menyembunyikan matahari/bulan tinggal pendaran di balik
  awan; di bawahnya visibilitas diskalakan. Cadangan **MET Norway**
  Locationforecast 2.0 bila Open-Meteo gagal/timeout.
- Efek cuaca sangat slow: gerimis/hujan tipis 25–28 garis opasitas
  ~30%, salju 28 butir jatuh pelan + tanah bersalju, kabut, awan helai
  tipis melayang per menit, suhu ≤0°C memberi nuansa salju dingin samar.
- **Musim mengikuti belahan bumi & lintang**: semi kelopak, panas motes,
  gugur daun, dingin salju; tropis perkiraan hujan/kemarau.
- Jalan di latar belakang pola *Eumseong Bus Radar*: alarm tepat tiap
  menit + heartbeat + JobScheduler persisten 15 menit, boot/quickboot/
  update aplikasi menghidupkan lagi jadwal; cuaca & lokasi menyegar
  sendiri tiap ±10 menit. Render 30 FPS hanya saat terlihat, 0 FPS
  saat layar mati/tertutup; thread render tidak melakukan HTTP/GPS.
- Sentuh untuk riak air + paralaks; onboarding izin OriginOS/vivo
  berstatus ✓/○: lokasi selalu, baterai tanpa batas, auto-start/
  background running, alarm tepat, lalu terapkan jadi wallpaper hidup.

### Lampu gedung live
Tiap lanskap punya lapisan lampu terpisah (`landscapes/KEY-lamps.webp`):
**siang cerah lampu mati** (jendela kaca pucat), **senja menyala
bertahap** mengikuti elevasi matahari setempat, **malam menyala penuh**
(jendela gedung, hanok, pagoda, lampu jalan, Supertree, Menara Namsan),
fajar padam lagi. Lentera kapal malam menyala seirama lampu gedung.

### Kapal berlayar sangat pelan
Di lanskap berair kapal bolak-balik 260–380 detik, berbalik halus di
ujung, bobbing & miring ombak kecil, wake garis-V, pantulan samar:
jung layar krem Ha Long, **jung layar merah khas Victoria Harbour**,
kapal atap kanopi Singapura, perahu danau Jepang/Korea, longtail
Thailand, perahu dayung moat Angkor, perahu mercusuar. Hujan
deras/badai kapal berlindung.

### Lanskap mengikuti lokasi + kunci manual + simulasi
- Lanskap khas negara/wilayah terdeteksi dari geocoder + bounding box
  offline; di luar daftar dipakai mercusuar Sailfish. **Kunci lanskap
  manual** tersedia: cuaca, matahari, bulan, bintang, dan pesawat tetap
  asli mengikuti tempat pengguna.
- **Simulasi pratinjau**: chip negara/lanskap, cuaca (cerah, berawan,
  mendung, gerimis, hujan, salju, kabut, badai), bulan (baru sampai
  purnama terang), waktu (fajar–tengah malam), pesawat (radar asli /
  simulasi melintas / tidak ada), slider waktu pratinjau, dan tombol
  ▶ putar gerak matahari · bulan · bintang mengikuti pergerakan asli
  (1 hari = 60 detik). Simulasi hanya pratinjau — wallpaper tetap
  mengikuti lokasi, cuaca, dan fase bulan asli.
- Galeri 24 Ambience (Water, Earth, Air, Fire + varian) dan mode
  Hidup Otomatis.

---

## Lanskap per negara / kota

Bangunan flat landmark detail dengan sentuhan Sailfish, proporsional,
dirender resolusi tinggi 2160×4800 (`art-src/make-landscapes-v25.py`).

| Kode | Wilayah | Isi lanskap |
|---|---|---|
| KR | Korea Selatan — Seoul | Gwanghwamun + desa hanok menapak tanah + Menara Namsan berbadan menara di bukit, pinus Korea, perahu danau; lampu hanok & Namsan malam |
| JP | Jepang — Tokyo | Gunung Fuji bertudung salju, Tokyo Skytree, torii di air, pagoda menapak, sakura di darat tepi danau + kelopak berserakan, jalan sakura; perahu layar danau |
| CN | China | Tembok Besar detail mengalir mengikuti punggung bukit berkabut, menara jaga besar beratap melengkung + bendera, pegunungan berlapis |
| HK | Hong Kong | Victoria Harbour, skyline + Bank of China, bukit hijau, **jung layar merah berlayar pelan**; jendela gedung menyala malam |
| TW | Taiwan — Taipei | Taipei 101 delapan ruas + menara jarum, skyline kota, pegunungan pastel berlapis |
| SG | Singapura | Marina Bay Sands tiga menara + skypark kapal, Supertree, ArtScience Museum, kapal kanopi berlayar; lampu siang mati, malam menyala penuh |
| MY | Malaysia — Kuala Lumpur | Menara Kembar Petronas + skybridge, skyline senja, pantulan air |
| TH | Thailand — Bangkok | Wat Arun utuh di tepi Chao Phraya, stupa berlapis, longtail berporos panjang berlayar pelan |
| KH | Kamboja — Siem Reap | Angkor Wat lima menara lotus, moat dengan pantulan, pohon palem gula, perahu dayung |
| VN | Vietnam — Ha Long | Karst batu kapur bervegetasi di teluk, jung layar krem berlayar sangat pelan |
| PH | Filipina — Albay | Gunung Mayon kerucut sempurna, Chocolate Hills, kelapa pelepah rimbun |
| ID-JTG | Indonesia — Jawa Tengah | Borobudur berundak menapak + stupa lonceng duduk di undakan, Prambanan kecil, sawah terasering, Merapi jauh |
| ID-JKT | Indonesia — Jakarta | Monas + lidah api emas, Patung Dirgantara/Pancoran, skyline + kereta layang |
| ID-JBR | Indonesia — Jawa Barat (Bandung) | Gedung Sate beratap tusuk sate, kebun teh berundak |
| ID-YGY | Indonesia — Yogyakarta | Tugu Yogyakarta, lampu jalan Malioboro, bangku & penunjuk arah, skyline hangat |
| ID-JTM | Indonesia — Jawa Timur (Surabaya) | Patung Suro-Boyo hiu-buaya, Tugu Pahlawan, Bromo + Semeru |
| ID | Indonesia (umum) | Gunung api, kelapa rimbun, joglo |
| OTHER | Di luar daftar | Mercusuar Sailfish di tepi danau, hutan pinus, perahu layar |

Catatan wilayah: Yogyakarta (DIY) dipisah dari Jawa Tengah (Borobudur);
negara spesifik (MY/PH/TH) didahulukan dari kotak Indonesia umum agar
Kuala Lumpur tidak terbaca Indonesia.

---

## Bedanya dengan wallpaper sejenis di Play Store

Dicek 16 Desember 2026. Wallpaper live cuaca/waktu memang sudah ada,
dan beberapa cukup dekat:

- [CycleScreen](https://play.google.com/store/apps/details?id=com.cyclescreen.app)
  — pegunungan low-poly yang digambar sendiri, matahari/bulan fase asli,
  cuaca live, musim, sesekali pesawat/bintang jatuh; lanskapnya satu
  pegunungan generik, bukan landmark negara tempat pengguna berada.
- [Weatherd](https://play.google.com/store/apps/details?id=xyz.attacktive.weatherd)
  — adegan prosedural dari cuaca asli, fase bulan, burung, pesawat jauh;
  tanpa lanskap landmark per negara dan tanpa kapal/lampu gedung.
- [Weather Live Wallpaper](https://play.google.com/store/apps/details?id=ru.bastion7.livewallpapers&hl=en)
  — koleksi adegan realistis (London, Paris dengan kapal kecil dan lampu
  menyala malam, mercusuar, pondok) yang dipilih manual; bukan lanskap
  yang berganti sendiri mengikuti negara pengguna, dan gayanya realistis,
  bukan flat Sailfish.
- [Sky Live](https://play.google.com/store/apps/details?id=com.ejs.realtimewallpaper&hl=en_IN)
  — fokus astronomi: posisi matahari/bulan, fase, gerhana; tanpa cuaca
  live, kapal, dan landmark setempat.

Yang belum ditemukan dalam pengecekan itu adalah gabungannya dalam satu
wallpaper: **lanskap flat landmark yang berganti sendiri mengikuti
negara/wilayah pengguna** (17 lanskap Asia, termasuk lima wilayah
Indonesia), **lampu gedung live** siang mati–malam menyala, **kapal
berlayar pelan**, **bintang katalog nyata** bergeser dengan sidereal
time, **radar pesawat ADS-B asli** (bukan pesawat hiasan), burung
pagi/sore, cuaca + musim setempat, dan simulasi negara/cuaca/bulan/
waktu — semuanya dalam bahasa desain Sailfish Ambience. Itu celah yang
diisi proyek ini; klaimnya sebatas hasil pengecekan tanggal di atas,
bukan jaminan tidak ada aplikasi lain di seluruh Play Store.

---

## Struktur proyek

```
app/src/main/java/id/wahyu/sailfishwallpaper/
  MainActivity.java            pratinjau, simulasi, galeri Ambience, onboarding izin
  SailfishWallpaperService.java engine live wallpaper
  SceneRenderer.java           renderer langit, lanskap, lampu, kapal, cuaca
  Weather.java                 Open-Meteo + MET Norway + OpenSky, lokasi, fase bulan
  LiveScheduler.java           alarm menit + heartbeat + JobScheduler
  LiveTickReceiver.java        boot/quickboot/update/jam/zona
  LiveJobService.java          job persisten latar belakang
app/src/main/AndroidManifest.xml
app/src/main/res/              strings, styles, wallpaper.xml, ikon adaptif
app/src/main/assets/           ambiences/, landscapes/ (+ -lamps), scene-foreground
art-src/                       generator aset (Python): landscapes v2.5, scene, preview
build-apk.sh                   build manual aapt2/javac/d8/zipalign/apksigner
CHANGELOG.md                   riwayat versi v1.0–v2.5
```

Aset gambar biner besar (ambience, lanskap 2160×4800, lapisan lampu,
APK ±95 MB) tidak ikut snapshot teks GitHub; aset lanskap dapat
dirender ulang dari `art-src/make-landscapes-v25.py`, dan APK final
dibagikan terpisah sebagai ZIP. Keystore dan password tanda tangan
**tidak** ada di repo ini (lihat `.gitignore`).

## Build

Butuh JDK + Android build-tools (aapt2, d8, zipalign, apksigner) dan
`android.jar` platform 35; sesuaikan `TOOLCHAIN_ROOT` di `build-apk.sh`.

```bash
export KEYSTORE=/path/ke/keystore-anda.keystore
export KEYSTORE_PASSWORD_FILE=/path/ke/file-password
./build-apk.sh
```

Hasil: `dist/Sailfish-Live-Wallpaper-v2.5.apk`. Tanpa keystore sendiri,
ganti langkah `apksigner` dengan kunci debug untuk uji lokal.

## Izin

Live wallpaper, internet, lokasi kasar/presisi/latar (untuk cuaca,
matahari, lanskap setempat), boot completed, baterai tanpa batas
(opsional, agar update latar tidak dimatikan OriginOS), alarm tepat,
notifikasi/getar seperlunya. Koordinat pesawat dibulatkan; tidak ada
akun, iklan, atau pelacakan.

## Sumber data

- Cuaca & terbit/terbenam: [Open-Meteo](https://open-meteo.com/),
  cadangan [MET Norway](https://api.met.no/).
- Pesawat: [OpenSky Network](https://opensky-network.org/) ADS-B.
- Fase bulan: algoritme Meeus offline. Bintang: subset Yale BSC.

## Riwayat singkat

v1.x ambience empat elemen + lokasi/cuaca setempat → v2.0 lanskap
17 negara + simulasi → v2.1 radar pesawat + kunci lanskap → v2.2
spesifikasi tahap 1–5 → v2.4 flat Sailfish diperhalus + lampu live →
**v2.5 bangunan ala referensi flat landmark + kapal berlayar pelan**.
Detail per versi di [CHANGELOG.md](CHANGELOG.md).
