# Sumber data & fallback — Living Geographic Ambience v4.0.49

Implementasi Prompt Implementasi 203 (benchmark Windy, Heavens-Above,
Timeanddate, Stellarium, ADS-B Exchange/Flightradar24). Visual
wallpaper tidak ditambah ramai: detail baru tampil di panel aplikasi,
bukan kartu info di wallpaper. Scheduler tetap inexact 15 menit +
JobScheduler (tanpa exact alarm boros).

## Urutan fallback berlapis

Cuaca: Open-Meteo → MET Norway → NOAA/NWS `api.weather.gov`
(wilayah AS saja) → cache terakhir-bagus + astronomi offline.
Semua sumber gratis tanpa key.

Pesawat: OpenSky → adsb.fi → cache pesawat segar terakhir.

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

Cuaca 10 menit, pesawat 5 menit, ISS 5 menit, AQI
Seoul/METAR 30 menit, Kp 3 jam, hari libur 7 hari. Data statis
dan astronomi dasar selalu lokal. Gagal beruntun: backoff
15→30→60→120 menit; layar mati: jaringan dilewati bila data segar.

## Tanpa API key

v4.0.49 perintah Wahyu: fitur API key opsional dihapus total
(panel, adapter provider ber-key, dan URL proxy). Tidak ada
key yang diminta, disimpan, atau dikirim; key/proxy lama di
prefs HP dibersihkan sekali saat panel dibuka.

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
