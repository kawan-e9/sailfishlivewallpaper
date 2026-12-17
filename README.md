# Sailfish Live Wallpaper v3.0.8

Tiga lanskap Sailfish OS: Korea (Namsan Tower), Jepang (Fuji, torii,
Tokyo Tower, Skytree), Mercusuar. Cuaca/angin/astronomi/pesawat live,
musim, hari besar Korea/Jepang, panel koordinat astronomi.



## v3.5.5 — panel status data live + cadangan source GitHub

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

## v3.5.4 — struktur solid, visual sama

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

## v3.5.3 — awan & riak ikut angin asli, lampu kota bertahap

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

## v3.5.2 — musim sakura tanpa salju

Wahyu melihat titik putih jatuh di panel musim semi dan bertanya
apakah musim sakura masih ada salju. Betul, itu salah: preview
menggambar salju di panel semi, dan renderer bisa menampilkan
butir salju/nuansa dingin di musim semi bila kode cuaca salju
atau suhu <=0. Sekarang musim semi (sakura) tidak ada salju
jatuh sama sekali apa pun kode cuaca/suhunya; yang jatuh hanya
kelopak sakura merah muda sesekali pelan. Salju hanya musim
dingin. Tudung salju puncak Fuji tetap (itu gunungnya).
Lainnya persis v3.5.1. versionCode 85, versionName 3.5.2.

## v3.5.1 — jalan setapak Korea lebih berkelok, pohon samping utuh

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

## v3.5.0 — jalan setapak Korea tidak kena Namsan Tower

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

## v3.4.8 — empat fitur halus (dari v3.4.6, bukan v3.4.7)

Wahyu menolak 20 fitur v3.4.7 (terlalu ramai), kembali ke v3.4.6,
lalu memilih saran halus: bayangan awan tipis melintas di lanskap
siang mengikuti angin + tutupan awan; genangan sesudah hujan reda
(0-4 jam, mengering bertahap, pantulan langit + riak cincin tipis
di jalan setapak Korea/tepi danau Jepang/karang mercusuar); embun
pagi berkilau di vegetasi saat lembap (fajar-08.30); halo bulan
tipis 22 derajat malam lembap/berawan tipis bila bulan cukup
terang. Chip simulasi cuaca baru "Sesudah hujan". Lainnya persis
v3.4.6. versionCode 81, versionName 3.4.8.

## v3.4.6 — pantulan riak, kabut pagi, kunang-kunang, AQI Seoul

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

## v3.4.5 — garis lereng Fuji di belakang torii

Garis alur lereng Gunung Fuji tidak lagi menembus gerbang torii:
torii dikembalikan sebagai lapisan depan persis di mask-nya, jadi
garis berhenti di tepi kasagi/shimaki/nuki/tiang dan hanya terlihat
lewat bukaan gerbang. Sisanya dipertahankan persis v3.4.4
(kasagumo ramalan Fuji, salju asimetris alami, tanpa pagoda, jalan
setapak Korea bagus, danau Korea bersih). versionCode 78,
versionName 3.4.5.

## v3.4.4 — kasagumo, salju Fuji asimetris, pagoda, jalan Korea utuh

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

## v3.4.2 — pohon musim panas Jepang daun per helai

Pohon musim panas Jepang digambar ulang: daun per helai yang jelas
(bentuk daun sakura oval runcing bergerigi, lipatan dua sisi beda
terang, tulang daun + tangkai) berkelompok di ujung ranting kerangka
pohon yang sama dengan musim semi/gugur/dingin, kanopi tidak
beraturan mengikuti siluet musim semi dengan celah antar kelompok
daun. Tidak lagi gumpalan oval dari lingkaran bertumpuk. Sisanya
dipertahankan persis v3.4.1.

## v3.3 — Fuji & bukit Namsan lebih tinggi, ambience dipangkas

Ranting Korea digeser ke kiri (magpie tetap di tengah ranting),
bukit Namsan + tower dinaikkan lagi, Gunung Fuji ditinggikan dan
dilebarkan dengan punggungan jauh berlapis, pohon pinggir Fuji dan
lentera tradisional digambar ulang alami, pulau pinus + batu
loncatan di danau Jepang agar tidak sepi, wake/riak kapal
mercusuar diperhalus. Variasi ambience Indigo Rain, Snow Light,
Lagoon, Nordic Pine, Ocean Glass, Violet Mist, Amber Dusk, Ember
Night, Copper Night, Mint Frost, Baltic Ice, Graphite dibuang
dari UI dan APK (pilihan lama jatuh ke Hidup Otomatis).

## v2.9.8 — aset SVG lisensi terbuka

Ranting sakura, Skytree, torii, magpie, bangau, camar, mercusuar,
kapal layar, dan kuntum sakura memakai vektor CC0 dari
FreeSVG/OpenClipart; Tokyo Tower dan Gunung Fuji memakai Fluent Emoji
(MIT, Microsoft). Warna disamakan ke palet Sailfish, animasi dan efek
live tetap dari renderer sendiri. Namsan Tower tetap gambar sendiri.
Detail sumber dan lisensi: `app/src/main/assets/sprites/LICENSES.txt`
dan katalog `~/workspace/sailfish/svg-candidates/KATALOG-SVG.md`.

## v3.0.0 — Tokyo Tower, lampu Namsan, cuaca

Tokyo Tower digambar ulang proporsional (kaki melengkung, dek utama,
dek atas, antena merah-putih); 15 jendela kotak gedung dasar Namsan
menyala semua saat senja/malam. Pohon sakura di belakang torii
ditipiskan, lentera batu CC0 j4p4n ditambah di tepi danau (menyala
malam). Mendung: matahari/bulan tertutup bank awan, bukan cuma
redup. Hujan lebat/badai: kilat guntur difus di langit, tanpa
sambaran garis.

## v3.0.3 — Fuji utuh, toro flat, Bukhansan, efek Sailfish

Lereng kanan Fuji di belakang Tokyo Tower diisi utuh (tidak coak).
Lentera onsen kanan bawah dan lentera kecil tepi danau digambar ulang
flat gaya Sailfish (berdasarkan toro CC0 j4p4n), jendela api berkelip
+ uap onsen. Bukit belakang Korea jadi siluet Bukhansan tiga puncak
granit (digambar ulang dari referensi foto CC0 Jo Hanshin, Wikimedia
Commons); gunung mercusuar jadi punggungan granit berlapis, bukan
kerucut salju runcing. Efek Sailfish diperkuat: ambience wash,
vignette radial halus, grain film deterministik.

## v3.0.4 — Fuji satu warna, sakura Jepang musiman, Korea bersih

Lereng Fuji satu warna gradasi mulus tanpa faset; area bawah
torii/lentera dibersihkan menyatu danau (strip hijau lurus dan
lentera ganda hilang). Sakura Jepang musiman lewat sprite
tree-spring/summer/autumn/winter: dingin ranting gundul bersalju
tanpa bunga, semi mekar, panas daun hijau, gugur momiji; bunga
merah muda statis lama dihapus dari JP.webp. Korea: garis
melengkung belakang Bukhansan/dek Namsan dibuang, bawah gedung
dasar Namsan dirapikan menyatu hutan pinus.

Build: `./build-apk.sh` (versionCode 61, versionName 3.0.4).

## v3.0.6 — Tokyo Skytree utuh

Skytree sebelumnya terpotong rata di tengah dan melayang di atas
danau. Sekarang memakai aset jadi "Tokyo Skytree Tower Silhouette"
oleh Tokyoship (CC0/Public Domain, FreeSVG) yang dirender utuh dari
ujung antena sampai kaki di tepi danau, proporsional di belakang
lentera onsen. Lampu kelip ujung antena disesuaikan ke posisi baru.


## v3.0.7 — Jepang tanpa menara, blekok, magpie ranting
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

## v3.1 — koreksi detail (file koreksi Wahyu)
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

## v3.1.1 — kaki torii, pohon Namsan, sorot mercusuar
- Kaki kiri torii diperpanjang masuk air sama panjang kaki kanan
  (sebelumnya kepotong berhenti di strip pantai).
- Pohon kerender aneh di Namsan dibersihkan: barisan pinus tepi
  hutan tidak lagi menimpa batang tower, gundukan oval di alas
  gedung diganti siluet bukit berombak rendah + pinus sudut saja.
- Sorot mercusuar dihaluskan: 26 lapisan tipis bergradasi memudar
  ke ujung + blur tepi + ujung membulat ke laut, tidak lagi
  segitiga kuning padat bertepi keras.
Build: `./build-apk.sh` (versionCode 67, versionName 3.1.1).

## v3.2
- Melanjutkan v3.1.1: kaki torii utuh, pohon Namsan bersih,
  sorot mercusuar halus. Keputusan Wahyu terbaru dipertahankan:
  Jepang tanpa menara (Fuji tengah, torii sejajar, satu lentera
  kanan bawah), Korea satu pohon sakura semua musim + magpie
  hinggap ranting terbang ke atas, kawanan blekok, pesawat ikon
  asli diperkecil, mercusuar Hallasan + wake kapal, kartu info
  tidak ada di wallpaper.
Build: `./build-apk.sh` (versionCode 67, versionName 3.2).

## v3.2.1
- Namsan Tower dinaikkan 430px ke atas bukit: gedung dasar duduk di
  puncak bukit dua nada + teras batu, jalan berlampu disambung naik
  ke gedung dasar, lampu dek/jendela gedung dasar ikut naik.
- Matahari natural Sailfish: cakram bersih + pendaran difus
  bergradasi, sinar garis (anak TK) dihapus dari drawDisc.
Build: `./build-apk.sh` (versionCode 68, versionName 3.2.1).

## v3.2.2 — dahan utuh, matahari natural, pesawat kecil, surup bergantian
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

## v3.2.3 — lengkung torii tegas, mercusuar utuh, gunung berlapis
- Kasagi torii diperpanjang (722..1438) dan ujungnya terangkat tegas
  melengkung, shimaki merah mengikuti lengkungnya, sejajar sumbu Fuji.
- Badan mercusuar digambar ulang utuh: pita merah-putih taper tanpa
  coak di sisi kanan, jendela kuning dan pintu coklat tetap.
- Gunung mercusuar berlapis tiga punggungan: jauh terang, Hallasan
  tengah berlekuk kawah + debu salju, depan gelap; hutan pinus di kaki.
Build: `./build-apk.sh` (versionCode 70, versionName 3.2.3).

## v3.2.4 — magpie tengah ranting, dahan alami, torii asli

Magpie bertengger di tengah ranting (bukan ujung). Dahan sakura Korea
digambar ulang alami: satu kerangka pohon yang sama 4 musim, bunga
per kuntum 5 petal dan daun runcing per helai (tidak menggumpal kotak).
Torii Jepang seperti asli: kasagi hitam melengkung ujung terangkat,
shimaki merah, gakuzuka tengah, nuki balok bawah menembus tiang.

## v3.4.1 — Fuji lebih lebar landai, lentera rapi, pohon rimbun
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

## v3.4.9 (versionCode 82)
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
