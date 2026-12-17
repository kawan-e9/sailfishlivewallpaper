# Sumber data & fallback — Sailfish Live Wallpaper v3.5.9

Implementasi Prompt Implementasi 203 (benchmark Windy, Heavens-Above,
Timeanddate, Stellarium, ADS-B Exchange/Flightradar24). Visual
wallpaper tidak ditambah ramai: detail baru tampil di panel aplikasi,
bukan kartu info di wallpaper. Scheduler tetap inexact 15 menit +
JobScheduler (tanpa exact alarm boros).

## Urutan fallback berlapis

Cuaca: Open-Meteo → MET Norway → NOAA/NWS `api.weather.gov`
(wilayah AS saja, tanpa key) → Visual Crossing → Tomorrow.io →
WeatherAPI.com → AccuWeather → cache terakhir-bagus + astronomi
offline. Empat provider ber-key hanya dicoba bila provider tanpa key
gagal **dan** key/proxy pengguna terisi, paling sering 60 menit
sekali per provider (hemat kuota free tier).

Pesawat: OpenSky → adsb.fi → AirLabs → AviationStack → cache
pesawat segar terakhir. Provider ber-key paling sering 30 menit.

Langit: ISS dari `api.wheretheiss.at` (tanpa key, TTL 5 menit) +
alt/az dihitung lokal; twilight civil/nautical/astronomical,
matahari/bulan, planet, dan bintang dihitung offline
(`AstroOffline`, gaya SunCalc/Astronomy Engine ditulis sendiri;
katalog bintang terang subset Yale BSC — bintang-bintang terang yang
sama juga anggota Hipparcos/Gaia; JPL Horizons hanya referensi
efemeris, tidak dipanggil jaringan demi baterai/kuota).

Lapisan atmosfer ala Windy di panel: tutupan awan rendah/sedang/
tinggi, tekanan permukaan, angin 10/80/120 m, kelembapan, titik
embun, visibilitas, UV, AQI (Open-Meteo).

## Cache TTL

Cuaca 10 menit, pesawat 5 menit, ISS 5 menit, kasagumo/AQI
Seoul/JMA/METAR 30 menit, Kp 3 jam, hari libur 7 hari. Data statis
dan astronomi dasar selalu lokal. Gagal beruntun: backoff
15→30→60→120 menit; layar mati: jaringan dilewati bila data segar.

## API key & keamanan

Tidak ada API key rahasia di source, APK, atau GitHub. Key opsional
milik pengguna diisi di panel aplikasi ("API key opsional"), disimpan
di SharedPreferences `MODE_PRIVATE` HP itu saja, tidak ditampilkan
lagi sesudah disimpan, tidak ikut cadangan pengaturan/GitHub, dan
hanya dikirim ke providernya sendiri lewat HTTPS.

Alternatif proxy (disarankan untuk key berbayar): isi URL proxy
HTTPS milik sendiri di panel. Aplikasi lalu memanggil
`PROXY?provider=visualCrossing|tomorrow|weatherApi|accuWeather|airLabs|aviationStack&lat=..&lon=..`
**tanpa key**; proxy/backend ringan menyimpan key di environment
variable server (mis. `VISUAL_CROSSING_API_KEY=...`) dan meneruskan
ke provider, mengembalikan JSON provider apa adanya. Android native
tidak terkena CORS; bila proxy juga dipakai web/PWA, aktifkan CORS di
proxy untuk origin web tersebut saja. AviationStack free tier yang
HTTP-saja akan ditolak cleartext Android — proxy HTTPS menyelesaikan
itu.

## Performa

Adapter baru hanya berjalan di jalur refresh yang sudah ada
(single-flight, throttle, backoff, hemat layar mati); renderer tidak
menambah beban per frame. Respons dibatasi 2 MB, timeout 8 detik.

## Circuit breaker, skema, performa (lanjutan spesifikasi)

Tiap provider punya circuit breaker: 3 kegagalan beruntun membuka
breaker selama cooldown 30 menit yang berlipat (maks 4 jam), lalu
satu percobaan half-open; sukses menutup breaker. Selama terbuka
provider dilewati dan fallback berikutnya langsung dipakai.

Data dinormalisasi ke skema `LiveSchema.WeatherData`,
`AstronomyData`, `FlightData` dengan validasi rentang dan TTL.
Renderer: delta-time di-clamp 250 ms (zero-jank sesudah layar
mati), frame berhenti total saat wallpaper tidak terlihat
(offscreen), hot path tanpa alokasi per frame, elevasi matahari
NOAA, dead reckoning ISS di antara refresh, dan 30 fps saat mode
hemat baterai (low-power). Tanpa parallax sentuh dan tanpa kartu
info di wallpaper.
