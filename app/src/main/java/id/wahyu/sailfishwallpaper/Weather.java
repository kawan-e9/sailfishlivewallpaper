package id.wahyu.sailfishwallpaper;
import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Lokasi saat ini + cuaca negara setempat (Open-Meteo cloud_cover,
 *  cadangan MET Norway, timezone=auto).
 *  Di tempat mana pun wallpaper mengikuti GPS terakhir,
 *  nama tempat & negara dari geocoder, cuaca dan jam setempat. Bila izin
 *  lokasi belum diberikan, cadangan Daeso · Eumseong (Korea). */
public final class Weather {
    public static final double DEF_LAT=36.97, DEF_LON=127.54; // dibulatkan
    // v3.7.5 hot path: SharedPreferences di-cache sekali (renderer
    // membaca puluhan nilai per frame; getSharedPreferences berulang
    // hanya lookup map + sinkronisasi sia-sia). File yang sama,
    // listener perubahan tetap bekerja pada instance ini.
    private static volatile SharedPreferences cachedPrefs;
    // v4.0.22 anti-race generasi refresh: watchdog LiveEngine
    // bisa mengambil alih refresh macet >120 dtk, tetapi thread
    // lama dulu tetap menulis prefs dan menimpa data generasi
    // baru. Sekarang semua tulis lewat prefs() di thread refresh
    // generasi lama dibuang di Editor.apply()/commit().
    private static final java.util.concurrent.atomic.AtomicInteger
        refreshGenLatest=new java.util.concurrent.atomic.AtomicInteger(0);
    private static final ThreadLocal<Integer> refreshGenMine=
        new ThreadLocal<>();
    static void beginGeneration(int gen){
        refreshGenLatest.accumulateAndGet(gen,Math::max);
    }
    public static boolean isCurrentGeneration(int gen){
        return gen>=refreshGenLatest.get();
    }
    private static boolean staleGeneration(){
        Integer mine=refreshGenMine.get();
        return mine!=null&&mine.intValue()<refreshGenLatest.get();
    }
    private static SharedPreferences prefs(Context c){
        SharedPreferences p=cachedPrefs;
        if(p==null){
            p=new GenGuardPrefs(c.getApplicationContext()
                .getSharedPreferences(
                    "sailfish_wallpaper",Context.MODE_PRIVATE));
            cachedPrefs=p;
        }
        return p;
    }
    /** Delegasi SharedPreferences; hanya apply/commit di thread
     *  refresh generasi lama yang dibuang. Thread lain (UI,
     *  geocoder, renderer) tidak terpengaruh. */
    private static final class GenGuardPrefs
            implements SharedPreferences{
        private final SharedPreferences d;
        GenGuardPrefs(SharedPreferences d){ this.d=d; }
        public Map<String,?> getAll(){ return d.getAll(); }
        public String getString(String k,String def){
            String v=d.getString(k,def); return v==null?def:v; }
        public Set<String> getStringSet(String k,Set<String> def){
            return d.getStringSet(k,def); }
        public int getInt(String k,int def){ return d.getInt(k,def); }
        public long getLong(String k,long def){ return d.getLong(k,def); }
        public float getFloat(String k,float def){ return d.getFloat(k,def); }
        public boolean getBoolean(String k,boolean def){
            return d.getBoolean(k,def); }
        public boolean contains(String k){ return d.contains(k); }
        public Editor edit(){ return new GenGuardEditor(d.edit()); }
        public void registerOnSharedPreferenceChangeListener(
                OnSharedPreferenceChangeListener l){
            d.registerOnSharedPreferenceChangeListener(l); }
        public void unregisterOnSharedPreferenceChangeListener(
                OnSharedPreferenceChangeListener l){
            d.unregisterOnSharedPreferenceChangeListener(l); }
    }
    private static final class GenGuardEditor
            implements SharedPreferences.Editor{
        private final SharedPreferences.Editor d;
        GenGuardEditor(SharedPreferences.Editor d){ this.d=d; }
        public SharedPreferences.Editor putString(String k,String v){
            d.putString(k,v); return this; }
        public SharedPreferences.Editor putStringSet(String k,Set<String> v){
            d.putStringSet(k,v); return this; }
        public SharedPreferences.Editor putInt(String k,int v){
            d.putInt(k,v); return this; }
        public SharedPreferences.Editor putLong(String k,long v){
            d.putLong(k,v); return this; }
        public SharedPreferences.Editor putFloat(String k,float v){
            d.putFloat(k,v); return this; }
        public SharedPreferences.Editor putBoolean(String k,boolean v){
            d.putBoolean(k,v); return this; }
        public SharedPreferences.Editor remove(String k){
            d.remove(k); return this; }
        public SharedPreferences.Editor clear(){ d.clear(); return this; }
        public boolean commit(){
            return !staleGeneration()&&d.commit(); }
        public void apply(){ if(!staleGeneration())d.apply(); }
    }
    public static double lat(Context c){ return prefs(c).getFloat("lat",(float)DEF_LAT); }
    public static double lon(Context c){ return prefs(c).getFloat("lon",(float)DEF_LON); }
    public static boolean hasFix(Context c){ return prefs(c).getBoolean("hasFix",false); }
    public static long weatherAt(Context c){
        return prefs(c).getLong("at",0); }
    public static String place(Context c){
        return prefs(c).getString("place", hasFix(c)?"Lokasiku":"Daeso · Eumseong"); }
    public static String country(Context c){
        return prefs(c).getString("country", hasFix(c)?"":"Korea Selatan"); }
    public static String countryCode(Context c){
        return prefs(c).getString("countryCode", hasFix(c)?"":"KR"); }
    public static String adminArea(Context c){
        return prefs(c).getString("adminArea",""); }

    /** Kunci lanskap manual (spesifikasi v2.0 §4): pengguna dapat mengunci
     *  lanskap negara tertentu di pengaturan, di samping mode GPS otomatis.
     *  null = otomatis mengikuti lokasi asli. */
    public static String lockedLandscape(Context c){
        String v=prefs(c).getString("lockedLandscape","");
        return ("KR".equals(v)||"JP".equals(v)||"OTHER".equals(v))?v:null; }
    public static void setLockedLandscape(Context c,String key){
        // v3.8.7 ganti scene: pesawat negara lama jangan menahan
        // fetch negara baru sampai gerbang 5/25 menit lewat
        prefs(c).edit().putString("lockedLandscape",key==null?"":key)
            .putLong("flightTryAt",0).putLong("flightRetryAfter",0)
            .apply();
        LiveEngine.backupSettings(c);
        // v4.0.7 widget; v4.0.22 force: perubahan kunci oleh
        // pengguna harus tampil, jangan tertahan throttle
        SailfishWidgetProvider.updateAll(c,true);
    }
    /** Kunci lanskap yang dipakai wallpaper: kunci manual bila ada,
     *  selain itu deteksi lokasi asli. */
    public static String countryKey(Context c){
        String lock=lockedLandscape(c);
        return lock!=null?lock:detectedCountryKey(c); }
    /** Deteksi lanskap khas setempat (v1.8). Kode negara geocoder didahulukan,
     *  cadangan kotak lintang/bujur. Indonesia dibedakan per wilayah Jawa
     *  yang diminta pengguna; wilayah lain lanskap gunung berapi + kelapa. */
    public static String detectedCountryKey(Context c){
        // v3.8.0 audit: logika murni teruji di LiveLogic (kotak
        // wilayah diperketat; Fukuoka bukan Korea, Vladivostok/
        // Taipei/Shanghai bukan Jepang, kode negara tetap utama).
        return LiveLogic.detectedCountryKey(countryCode(c),lat(c),lon(c));
    }
    public static String landscapeLabel(String key){
        if("KR".equals(key))return "Namsan Korea";
        if("JP".equals(key))return "Torii & Fuji Jepang";
        return "Pesisir Mercusuar";
    }
    public static int code(Context c){ return prefs(c).getInt("code",3); }
    /** Tutupan awan 0-100% (Open-Meteo cloud_cover / MET cloud_area_fraction).
     *  >75%: matahari & bulan disembunyikan di balik awan (spesifikasi). */
    public static int cloudCover(Context c){ return prefs(c).getInt("cloudCover",-1); }
    public static String weatherSource(Context c){
        return prefs(c).getString("weatherSource","Open-Meteo"); }
    public static boolean hasBackgroundLocation(Context c){
        return Build.VERSION.SDK_INT<29
            || c.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
               ==PackageManager.PERMISSION_GRANTED; }
    public static double temp(Context c){ return prefs(c).getFloat("temp",5f); }
    public static boolean isDay(Context c){ return prefs(c).getInt("isDay",1)==1; }
    public static int sunriseMin(Context c){ return prefs(c).getInt("sunriseMin",-1); }
    public static int sunsetMin(Context c){ return prefs(c).getInt("sunsetMin",-1); }
    public static String mode(Context c){ String m=prefs(c).getString("mode","auto");
        // v3.3: variasi ambience lama dibuang, pilihan lama jatuh ke auto
        if(m!=null&&(m.equals("indigo-rain.jpg")||m.equals("snow-light.jpg")
            ||m.equals("lagoon.jpg")||m.equals("nordic-pine.jpg")
            ||m.equals("ocean-glass.jpg")||m.equals("violet-mist.jpg")
            ||m.equals("amber-dusk.jpg")||m.equals("ember-night.jpg")
            ||m.equals("copper-night.jpg")||m.equals("mint-frost.jpg")
            ||m.equals("baltic-ice.jpg")||m.equals("graphite.jpg")
            // v3.4.9: variasi ambience tambahan dibuang semua
            ||m.equals("aurora.jpg")||m.equals("baltic-sunset.jpg")
            ||m.equals("sailfish-deep.jpg")||m.equals("midnight-fjord.jpg")))return "auto";
        return m; }
    /** Peneduh keterbacaan ikon 0-25% (v2.6). */
    // ===== v2.7 Live Jos: angin, UV, kualitas udara, hujan nowcast =====
    public static double windSpeed(Context c){ return prefs(c).getFloat("windSpeed",0f); } // km/jam
    public static double windDir(Context c){ return prefs(c).getFloat("windDir",270f); }   // dari arah mana
    public static double windGust(Context c){ return prefs(c).getFloat("windGust",0f); }
    public static double uvIndex(Context c){ return prefs(c).getFloat("uvIndex",-1f); }
    public static int aqi(Context c){
        // v4.0.23 audit: PM/AQI basi tidak tampil segar
        // selamanya bila endpoint air-quality mati.
        if(!LiveLogic.ttlFresh(prefs(c).getLong("airQualityAt",0),
                System.currentTimeMillis(),3*60*60*1000L))return -1;
        return prefs(c).getInt("aqi",-1); }
    /** v3.4.6 AQI Seoul khusus untuk warna lampu Namsan Tower. */
    public static int seoulAqi(Context c){
        if(!LiveLogic.ttlFresh(prefs(c).getLong("seoulAqiAt",0),
                System.currentTimeMillis(),6*60*60*1000L))return -1;
        return prefs(c).getInt("seoulAqi",-1); }
    public static double pm25(Context c){
        if(!LiveLogic.ttlFresh(prefs(c).getLong("airQualityAt",0),
                System.currentTimeMillis(),3*60*60*1000L))return -1;
        return prefs(c).getFloat("pm25",-1f); }
    /** v4.0.0 PM10 untuk Hwangsa Baram (debu kuning). */
    public static double pm10(Context c){
        if(!LiveLogic.ttlFresh(prefs(c).getLong("airQualityAt",0),
                System.currentTimeMillis(),3*60*60*1000L))return -1;
        return prefs(c).getFloat("pm10",-1f); }
    public static double seoulPm10(Context c){
        if(!LiveLogic.ttlFresh(prefs(c).getLong("seoulAqiAt",0),
                System.currentTimeMillis(),6*60*60*1000L))return -1;
        return prefs(c).getFloat("seoulPm10",-1f); }
    public static double seoulPm25(Context c){
        if(!LiveLogic.ttlFresh(prefs(c).getLong("seoulAqiAt",0),
                System.currentTimeMillis(),6*60*60*1000L))return -1;
        return prefs(c).getFloat("seoulPm25",-1f); }
    public static double rainNextHour(Context c){ return prefs(c).getFloat("rainNextHour",0f); } // mm
    /** v3.4.3 kasagumo: target alpha awan topi Fuji dari riwayat hujan
     *  per jam (0..1) + kelembapan terakhir (%). */
    public static float kasagumoAlpha(Context c){
        if(!LiveLogic.ttlFresh(prefs(c).getLong("kasagumoAt",0),
                System.currentTimeMillis(),3*60*60*1000L))return 0f;
        return prefs(c).getFloat("kasagumoAlpha",0f); }
    public static int humidity(Context c){ return prefs(c).getInt("humidity",-1); }
    /** v3.4.9 mesin cuaca kompleks: lapisan awan rendah/sedang/tinggi
     *  (Open-Meteo cloud_cover_low/mid/high), visibilitas km, titik
     *  embun, peluang hujan jam ini. -1 = belum ada data. */
    public static int cloudLow(Context c){ return prefs(c).getInt("cloudLow",-1); }
    public static int cloudMid(Context c){ return prefs(c).getInt("cloudMid",-1); }
    public static int cloudHigh(Context c){ return prefs(c).getInt("cloudHigh",-1); }
    public static double visibilityKm(Context c){ return prefs(c).getFloat("visibilityKm",-1f); }
    public static double dewPoint(Context c){ return prefs(c).getFloat("dewPoint",-99f); }
    public static int precipProb(Context c){ return prefs(c).getInt("precipProb",-1); }
    public static int minutesSinceRainEnd(Context c){ return prefs(c).getInt("minutesSinceRainEnd",-1); }
    /** v3.5.9 lapisan atmosfer ala Windy: tekanan permukaan +
     *  angin ketinggian 80/120 m (Open-Meteo). -1 = belum ada. */
    public static double pressureHpa(Context c){ return prefs(c).getFloat("pressureHpa",-1f); }
    /** v4.0.4 tren tekanan 3 jam (hPa, negatif = turun) dari
     *  hourly pressure_msl Open-Meteo; NaN = belum ada. */
    public static double pressureTrend3h(Context c){
        if(!LiveLogic.ttlFresh(prefs(c).getLong(
                "pressureTrendAt",0),System.currentTimeMillis(),
                3*60*60*1000L))return Double.NaN;
        return prefs(c).getFloat("pressureTrend3h",Float.NaN); }
    /** v4.0.6 ramalan 24 jam tersimpan "code,cloud,temp;.."
     *  dari jam berjalan, untuk putar ramalan panel. */
    public static String forecastCsv406(Context c){
        return prefs(c).getString("forecastCsv406",""); }
    public static long forecastAt406(Context c){
        return prefs(c).getLong("forecastAt406",0); }
    // v4.0.8 jalur cepat ramalan: dulu tombol putar ramalan
    // memanggil refreshAsync ter-throttle TTL cuaca 10 mnt/
    // backoff; cuaca segar tapi csv kosong (baru update dari
    // <v4.0.6 / fallback MET) = tidak ada yang diambil dan
    // toast "mengambil data dulu" berulang lama. Sekarang
    // permintaan hourly ringan khusus ramalan, bypass throttle
    // cuaca, single-flight, callback selalu dipanggil.
    private static final java.util.concurrent.atomic.AtomicBoolean
        forecastFetching408=
            new java.util.concurrent.atomic.AtomicBoolean(false);
    private static final java.util.List<Runnable>
        forecastWaiters408=java.util.Collections.synchronizedList(
            new java.util.ArrayList<Runnable>());
    /** Pastikan ramalan 24 jam tersimpan; done dipanggil di
     *  thread latar (atau langsung bila sudah layak). Layak tapi
     *  basi (>3 jam): done langsung, penyegaran jalan di latar. */
    public static void ensureForecast408(final Context ctx,
            final Runnable done){
        String csv=forecastCsv406(ctx);
        boolean usable=LiveLogic.forecastUsable(csv);
        boolean stale=LiveLogic.forecastStale(
            forecastAt406(ctx),System.currentTimeMillis());
        if(usable&&!stale){ if(done!=null)done.run(); return; }
        if(!usable&&done!=null)forecastWaiters408.add(done);
        if(!forecastFetching408.compareAndSet(false,true)){
            if(usable&&done!=null)done.run();
            return;
        }
        // gagal barusan: jangan spam jaringan tiap ketuk
        long lastTry=prefs(ctx).getLong("forecastTry408",0);
        // v4.0.23 audit: lastTry masa depan jauh (jam mundur)
        // dulu mengunci fetch ramalan sampai jam itu lewat.
        if(!usable&&lastTry>0&&!LiveLogic.throttleDue(
                lastTry,System.currentTimeMillis(),15_000L)){
            forecastFetching408.set(false);
            runForecastWaiters408();
            return;
        }
        prefs(ctx).edit().putLong("forecastTry408",
            System.currentTimeMillis()).apply();
        if(usable&&done!=null)done.run(); // putar dulu, segarkan latar
        new Thread(()->{
            try{ fetchForecastOnly408(ctx); }
            catch(Throwable ignored){}
            forecastFetching408.set(false);
            runForecastWaiters408();
        }).start();
    }
    private static void runForecastWaiters408(){
        java.util.List<Runnable> copy;
        synchronized(forecastWaiters408){
            copy=new java.util.ArrayList<Runnable>(
                forecastWaiters408);
            forecastWaiters408.clear();
        }
        for(Runnable r:copy)try{ r.run(); }catch(Throwable ignored){}
    }
    /** Permintaan ringan: 3 variabel hourly saja, 2 hari. */
    private static void fetchForecastOnly408(Context ctx)
            throws Exception{
        final double reqLat=round2(lat(ctx)),reqLon=round2(lon(ctx));
        String u="https://api.open-meteo.com/v1/forecast?latitude="
            +reqLat+"&longitude="+reqLon
            +"&current=weather_code"
            +"&hourly=weather_code,cloud_cover,temperature_2m"
            +"&forecast_days=2&timezone=auto";
        JSONObject root=new JSONObject(httpGet(u,null));
        JSONObject hourly=root.getJSONObject("hourly");
        JSONArray times=hourly.getJSONArray("time");
        JSONArray codes=hourly.getJSONArray("weather_code");
        JSONArray clouds=hourly.getJSONArray("cloud_cover");
        JSONArray temps=hourly.getJSONArray("temperature_2m");
        String curTime=root.getJSONObject("current")
            .optString("time","");
        int idx=0;
        for(int i=0;i<times.length();i++)
            if(times.getString(i).compareTo(curTime)<=0)idx=i;
        StringBuilder csv=new StringBuilder();
        double sum=0; int n=0;
        for(int i=idx;i<Math.min(idx+25,codes.length());i++){
            if(csv.length()>0)csv.append(';');
            csv.append(codes.optInt(i,3)).append(',')
               .append(clouds.isNull(i)?50:clouds.optInt(i,50))
               .append(',')
               .append(String.format(Locale.US,"%.1f",
                   temps.isNull(i)?15:temps.optDouble(i,15)));
            if(!temps.isNull(i)){ sum+=temps.optDouble(i,15); n++; }
        }
        if(!LiveLogic.forecastUsable(csv.toString()))
            throw new IOException("ramalan tidak cukup baris");
        if(round2(lat(ctx))!=reqLat||round2(lon(ctx))!=reqLon)
            throw new IOException("lokasi berubah");
        SharedPreferences.Editor e=prefs(ctx).edit()
            .putString("forecastCsv406",csv.toString())
            .putLong("forecastAt406",System.currentTimeMillis());
        if(n>0)e.putFloat("tempMean406",(float)(sum/n))
            .putLong("tempMeanAt",System.currentTimeMillis());
        e.apply();
    }
    /** v4.0.6 suhu rata-rata hourly tersimpan (fenologi suhu). */
    public static double tempMean406(Context c){
        if(!LiveLogic.ttlFresh(prefs(c).getLong("tempMeanAt",0),
                System.currentTimeMillis(),24*60*60*1000L))
            return Double.NaN;
        return prefs(c).getFloat("tempMean406",Float.NaN); }
    /** v4.0.6 METAR jadi visual: visibilitas km, cover, wx,
     *  stasiun (RKSI/RJTT), umur. -1/kosong = belum ada. */
    public static double metarVisKm406(Context c){
        return prefs(c).getFloat("metarVisKm406",-1f); }
    public static String metarCover406(Context c){
        return prefs(c).getString("metarCover406",""); }
    public static String metarWx406(Context c){
        return prefs(c).getString("metarWx406",""); }
    public static String metarStation406(Context c){
        return prefs(c).getString("metarStation406",""); }
    public static long metarAt406(Context c){
        return prefs(c).getLong("metarAt",0); }
    /** v4.0.6 pesawat kedua (terdekat kedua, callsign beda). */
    public static String flight2Callsign(Context c){
        return prefs(c).getString("flight2Callsign",""); }
    public static float flight2Heading(Context c){
        return prefs(c).getFloat("flight2Heading",270f); }
    public static float flight2Altitude(Context c){
        return prefs(c).getFloat("flight2Altitude",11000f); }
    // v4.0.23 tipe/kategori/flag militer ADS-B (adsb.fi
    // t/category/dbFlags bit0=militer) untuk bedakan jenis
    // pesawat; OpenSky tanpa tipe -> kosong (fallback callsign).
    public static String flightType(Context c){
        return prefs(c).getString("flightType",""); }
    public static String flightCategory(Context c){
        return prefs(c).getString("flightCategory",""); }
    public static boolean flightMilitary(Context c){
        return prefs(c).getBoolean("flightMilitary",false); }
    public static String flight2Type(Context c){
        return prefs(c).getString("flight2Type",""); }
    public static String flight2Category(Context c){
        return prefs(c).getString("flight2Category",""); }
    public static boolean flight2Military(Context c){
        return prefs(c).getBoolean("flight2Military",false); }
    /** v4.0.25 pesawat ketiga (terdekat ketiga, lebih kecil/jauh). */
    public static String flight3Callsign(Context c){
        return prefs(c).getString("flight3Callsign",""); }
    public static float flight3Heading(Context c){
        return prefs(c).getFloat("flight3Heading",80f); }
    public static float flight3Altitude(Context c){
        return prefs(c).getFloat("flight3Altitude",12200f); }
    public static String flight3Type(Context c){
        return prefs(c).getString("flight3Type",""); }
    public static String flight3Category(Context c){
        return prefs(c).getString("flight3Category",""); }
    public static boolean flight3Military(Context c){
        return prefs(c).getBoolean("flight3Military",false); }
    /** v4.0.4 tumpukan salju persisten antar-restart proses:
     *  1 float + timestamp disimpan renderer berkala. */
    public static float snowAccumSaved(Context c){
        return prefs(c).getFloat("snowAccumSaved",-1f); }
    public static long snowAccumSavedAt(Context c){
        return prefs(c).getLong("snowAccumSavedAt",0); }
    public static void saveSnowAccum(Context c,float v,long at){
        prefs(c).edit().putFloat("snowAccumSaved",v)
            .putLong("snowAccumSavedAt",at).apply(); }
    public static double wind80(Context c){ return prefs(c).getFloat("wind80",-1f); }
    public static double wind120(Context c){ return prefs(c).getFloat("wind120",-1f); }
    public static int dimPercent(Context c){
        return Math.max(0,Math.min(25,prefs(c).getInt("dimPercent",0))); }
    public static void setDimPercent(Context c,int v){
        prefs(c).edit().putInt("dimPercent",Math.max(0,Math.min(25,v))).apply();
        LiveEngine.backupSettings(c); }
    public static void setMode(Context c,String m){
        prefs(c).edit().putString("mode",m).apply();
        LiveEngine.backupSettings(c); }
    public static boolean hasLocationPermission(Context c){
        return c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED
            || c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED; }

    /** Musim menurut lintang & bulan setempat. Tropis: hujan/kemarau (perkiraan). */
    public static String seasonKey(double lat,int month){ // month 1-12
        return LiveLogic.seasonKey(lat,month); // v3.5.4 logika murni teruji
    }
    /** v3.6.1 musim per scene (KR/JP 4 musim negaranya, Mercusuar
     *  lokasi asli) + labelnya, untuk renderer dan panel. */
    public static String sceneSeasonKey(String key,double lat,int month){
        return LiveLogic.sceneSeasonKey(key,lat,month);
    }
    public static String sceneSeasonLabel(String key,double lat,int month){
        switch(sceneSeasonKey(key,lat,month)){
            case "spring": return "Musim semi";
            case "summer": return "Musim panas";
            case "autumn": return "Musim gugur";
            case "winter": return "Musim dingin";
            case "rainy": return "Musim hujan";
            default: return "Musim kemarau";
        }
    }
    /** Kalender scene: KR Asia/Seoul, JP Asia/Tokyo, Mercusuar zona
     *  perangkat. Tanggal hari besar & bulan musim mengikuti ini,
     *  bukan zona HP bila lanskap dikunci dari negara lain. */
    public static java.util.Calendar sceneCalendar(String key){
        String tz=LiveLogic.sceneTimeZoneId(key);
        return tz==null?java.util.Calendar.getInstance()
            :java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(tz));
    }
    public static String seasonLabel(double lat,int month){
        switch(seasonKey(lat,month)){
            case "spring": return "Musim semi";
            case "summer": return "Musim panas";
            case "autumn": return "Musim gugur";
            case "winter": return "Musim dingin";
            case "rainy": return "Musim hujan";
            default: return "Musim kemarau";
        }
    }

    private static final java.util.concurrent.atomic.AtomicLong
        geoTokenSeq=new java.util.concurrent.atomic.AtomicLong(0);
    private static void saveLocation(Context ctx0,Location loc){
        if(loc==null)return;
        final Context ctx=ctx0.getApplicationContext(); // thread geocoder
        double la0=loc.getLatitude(), lo0=loc.getLongitude();
        if(Double.isNaN(la0)||Double.isInfinite(la0)
            ||Double.isNaN(lo0)||Double.isInfinite(lo0)
            ||la0<-90||la0>90)return; // fix korup tidak disimpan
        double oldLat=lat(ctx), oldLon=lon(ctx);
        double dLon=Math.abs(LiveLogic.sanitizeLon(lo0)-oldLon);
        if(dLon>180)dLon=360-dLon; // menyeberang date line bukan pindah jauh
        boolean moved=Math.abs(la0-oldLat)>0.18||dLon>0.18;
        SharedPreferences.Editor e=prefs(ctx).edit()
            .putFloat("lat",(float)loc.getLatitude())
            .putFloat("lon",(float)loc.getLongitude())
            .putBoolean("hasFix",true)
            .putLong("locAt",loc.getTime()>0?loc.getTime()
                    :System.currentTimeMillis());
        if(moved){
            e.putLong("at",0); e.putLong("weatherTryAt",0);
            e.remove("forecastCsv406").putLong("forecastAt406",0)
             .remove("tempMean406").remove("pm10").remove("pm25")
             .remove("aqi").remove("uvIndex").remove("sunriseMin")
             .remove("sunsetMin").remove("kasagumoAlpha")
             .remove("kasagumoAt").remove("metarText")
             .remove("metarVisKm406").remove("metarCover406")
             .remove("metarWx406").remove("metarStation406")
             .remove("metarAt")
             // pesawat kota lama (negara sama pun) jangan
             // melintas di langit kota baru sampai 12 mnt
             .putString("flightCallsign","")
             .putString("flight2Callsign","").putString("flight3Callsign","")
             .putString("flightType","")
             .putString("flightCategory","")
             .putBoolean("flightMilitary",false)
             .putString("flight2Type","")
             .putString("flight2Category","")
             .putBoolean("flight2Military",false)
             .putLong("flightAt",0)
             .putLong("flightTryAt",0).putLong("flightRetryAfter",0);
        }
        e.apply();
        // Geocoder hanya bila pindah cukup jauh, belum pernah, atau basi
        // >6 jam; dulu thread geocoder dibuat pada setiap refresh.
        long geoAt=prefs(ctx).getLong("geoAt",0);
        double geoLat=prefs(ctx).getFloat("geoLat",999f);
        double geoLon=prefs(ctx).getFloat("geoLon",999f);
        boolean needGeo=Math.abs(loc.getLatitude()-geoLat)>0.05
            ||Math.abs(loc.getLongitude()-geoLon)>0.05
            ||LiveLogic.throttleDue(geoAt,System.currentTimeMillis(),
                6*60*60*1000L); // v3.8.0 anti kunci timestamp masa depan
        if(!needGeo)return;
        // v3.8.4 audit: geoAt dimundurkan (retry ~30 mnt bila
        // geocode gagal/kosong); sukses menulis geoAt penuh.
        // Dulu gagal sesudah pindah negara = scene salah negara
        // sampai 6 jam.
        final long geoToken;
        synchronized(geoTokenSeq){
            geoToken=geoTokenSeq.incrementAndGet();
            prefs(ctx).edit().putLong("geoAt",
                    System.currentTimeMillis()-6L*60*60*1000L+30L*60*1000L)
                .putFloat("geoLat",(float)loc.getLatitude())
                .putFloat("geoLon",(float)loc.getLongitude()).apply();
        }
        final double la=loc.getLatitude(), lo=loc.getLongitude();
        new Thread(()->{
            try{
                Geocoder g=new Geocoder(ctx,Locale.getDefault());
                List<Address> list=g.getFromLocation(la,lo,1);
                if(list!=null&&!list.isEmpty()){
                    Address a=list.get(0);
                    String city=a.getLocality();
                    if(city==null)city=a.getSubAdminArea();
                    if(city==null)city=a.getAdminArea();
                    if(city==null)city="Lokasiku";
                    // v4.0.23 audit: cek token + tulis harus
                    // atomik; dulu thread geocode lama bisa
                    // menimpa hasil lokasi baru sesudah cek.
                    synchronized(geoTokenSeq){
                        if(geoToken!=geoTokenSeq.get())return;
                        prefs(ctx).edit().putLong("geoAt",
                                System.currentTimeMillis())
                            .putString("place",city)
                            .putString("country",a.getCountryName()==null?"":a.getCountryName())
                            .putString("countryCode",a.getCountryCode()==null?"":a.getCountryCode())
                            .putString("adminArea",a.getAdminArea()==null?"":a.getAdminArea())
                            .apply();
                    }
                }
            }catch(Throwable ignored){}
        }).start();
    }

    private static long nowLocBestAge(Context c,Location l){
        long age=System.currentTimeMillis()-l.getTime();
        return age<0?Long.MAX_VALUE:age;
    }
    private static boolean isBetterLocation(Location l,Location best){
        if(best==null)return true;
        long dt=l.getTime()-best.getTime();
        if(dt>2*60*1000L)return true;          // jauh lebih baru
        if(dt<-2*60*1000L)return false;        // jauh lebih lama
        float acc=l.hasAccuracy()?l.getAccuracy():9999f;
        float bestAcc=best.hasAccuracy()?best.getAccuracy():9999f;
        return acc<bestAcc;                    // seumuran: yang lebih akurat
    }
    /** Ambil lokasi terakhir + minta satu pembaruan GPS/jaringan bila diizinkan. */
    public static void updateLocationAsync(final Context ctx,final Runnable done){
        if(!hasLocationPermission(ctx)){ if(done!=null)done.run(); return; }
        try{
            LocationManager lm=(LocationManager)ctx.getSystemService(Context.LOCATION_SERVICE);
            if(lm==null){ if(done!=null)done.run(); return; }
            Location best=null;
            for(String prov:new String[]{LocationManager.GPS_PROVIDER,
                    LocationManager.NETWORK_PROVIDER,LocationManager.PASSIVE_PROVIDER}){
                try{
                    Location l=lm.getLastKnownLocation(prov);
                    if(l!=null&&isBetterLocation(l,best))best=l;
                }catch(Throwable ignored){}
            }
            if(best!=null&&(nowLocBestAge(ctx,best)<6*60*60*1000L
                    ||!hasFix(ctx)))saveLocation(ctx,best);
            long lastTry=prefs(ctx).getLong("locTryAt",0);
            long nowLoc=System.currentTimeMillis();
            boolean stale=(best==null||nowLoc-best.getTime()>15*60*1000L
                    ||best.getTime()-nowLoc>5*60*1000L)
                &&LiveLogic.throttleDue(lastTry,nowLoc,10*60*1000L);
            if(stale)prefs(ctx).edit().putLong("locTryAt",System.currentTimeMillis()).apply();
            if(stale){
                // Akurasi seimbang tingkat kota (tahap 3): jaringan dulu,
                // GPS hanya bila jaringan mati.
                String prov=lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                    ?LocationManager.NETWORK_PROVIDER:LocationManager.GPS_PROVIDER;
                final boolean[] finished={false};
                LocationListener listener=new LocationListener(){
                    public void onLocationChanged(Location l){
                        saveLocation(ctx,l);
                        try{lm.removeUpdates(this);}catch(Throwable ignored){}
                        if(!finished[0]){finished[0]=true; if(done!=null)done.run();}
                    }
                    public void onProviderDisabled(String p){}
                    public void onProviderEnabled(String p){}
                    public void onStatusChanged(String p,int s,Bundle b){}
                };
                try{
                    lm.requestLocationUpdates(prov,0,0,listener,Looper.getMainLooper());
                    new Handler(Looper.getMainLooper()).postDelayed(()->{
                        try{lm.removeUpdates(listener);}catch(Throwable ignored){}
                        if(!finished[0]){finished[0]=true; if(done!=null)done.run();}
                    },12000);
                    return;
                }catch(Throwable ignored){}
            }
        }catch(Throwable ignored){}
        if(done!=null)done.run();
    }

    // ===== Radar pesawat melintas asli (spesifikasi v2.0 §5, OpenSky ADS-B) =====
    public static String flightCallsign(Context c){
        return prefs(c).getString("flightCallsign",""); }
    public static float flightHeading(Context c){
        return prefs(c).getFloat("flightHeading",90f); }
    public static float flightAltitude(Context c){
        return prefs(c).getFloat("flightAltitude",10000f); }
    public static long flightAt(Context c){ return prefs(c).getLong("flightAt",0); }
    /** Pesawat terdeteksi masih segar (<12 menit) untuk dilintaskan sesekali. */
    public static String flightCountry(Context c){
        return prefs(c).getString("flightCountry",""); }
    public static String flightSource(Context c){
        return prefs(c).getString("flightSource","OpenSky"); }
    /** v3.5.7 hari libur live Nager.Date (KR/JP): nama hari ini
     *  atau null. Tabel bawaan renderer tetap cadangan. */
    /** v3.8.4 string mentah hari libur live (kunci cache renderer). */
    public static String holidaysRaw(Context c,String key){
        return prefs(c).getString("holidays"+key,"");
    }
    public static String holidayLiveName(Context c,String key){
        java.util.Calendar cal=sceneCalendar(key);
        return holidayLiveNameForDate(c,key,cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH)+1,cal.get(Calendar.DAY_OF_MONTH));
    }
    /** v4.0.22 audit: nama libur live untuk TANGGAL EFEKTIF
     *  (scrub/pratinjau), bukan selalu hari ini. */
    public static String holidayLiveNameForDate(Context c,String key,
            int year,int month,int day){
        if(!"KR".equals(key)&&!"JP".equals(key))return null;
        String data=prefs(c).getString("holidays"+key,"");
        if(data.isEmpty())return null;
        String today=String.format(Locale.ROOT,"%04d-%02d-%02d",
            year,month,day);
        String first=null,best=null; int bestPri=-1;
        for(String line:data.split("\n")){
            int bar=line.indexOf('|');
            if(bar>0&&line.substring(0,bar).equals(today)){
                String visual=LiveLogic.holidayVisualNameFor(key,
                    line.substring(bar+1));
                if(first==null)first=visual;
                // v4.0.23 audit: dua libur dikenal hari yang
                // sama (mis. Chuseok vs Gaecheonjeol) dipilih
                // berprioritas, bukan urutan baris Nager.
                if("KR".equals(key)
                        &&LiveLogic.isKoreaHolidayName(visual)){
                    int pri=LiveLogic.koreaHolidayPriority(visual);
                    if(pri>bestPri){ bestPri=pri; best=visual; }
                }else if("JP".equals(key)
                        &&LiveLogic.isJapanHolidayName(visual)
                        &&best==null)best=visual;
            }
        }
        return best!=null?best:first;
    }
    public static boolean flightFresh(Context c){
        long age=System.currentTimeMillis()-flightAt(c);
        return !flightCallsign(c).isEmpty()
            &&flightCountry(c).equals(countryKey(c))
            &&age>=-5*60*1000L&&age<12*60*1000L; }

    /** v3.5.4 satu pintu lewat LiveEngine (single-flight, hemat
     *  baterai layar mati, backoff, cache cadangan, sanitasi). */
    public static void refreshAsync(final Context ctx,final Runnable done){
        LiveEngine.refresh(ctx,done);
    }
    /** v3.8.7 throttle aux gagal sesaat: mundurkan tryAt
     *  supaya retry ~10 menit lagi, bukan terkunci penuh. */
    private static void auxRetry(Context ctx,String key,int intervalMin){
        try{ prefs(ctx).edit().putLong(key,
            System.currentTimeMillis()
                -(intervalMin-10L)*60_000L).apply();
        }catch(Throwable ignored){}
    }
    /** v3.8.7 callsign dari API dibersihkan + dibatasi sebelum
     *  digambar renderer/panel. */
    private static String cleanCallsign(String s){
        if(s==null)return "";
        StringBuilder b=new StringBuilder();
        for(char ch:s.trim().toUpperCase(Locale.ROOT).toCharArray()){
            if(Character.isLetterOrDigit(ch))b.append(ch);
            if(b.length()>=12)break;
        }
        return b.toString();
    }
    /** v4.0.29 desain ulang pipeline refresh: rencana kanal
     *  dari LiveLogic.refreshPlan429 (satu pintu teruji),
     *  kanal cuaca (rantai fallback berurutan) jalan PARALEL
     *  dengan kanal aux + pesawat di executor berbatas 3
     *  thread — dulu semuanya berurutan satu thread, satu
     *  aux lambat (kasagumo/JMA blackhole) menahan pesawat
     *  dan cuaca sampai anggaran 75 dtk habis. Tulis prefs
     *  generasi lama tetap dibuang GenGuardPrefs (ThreadLocal
     *  generasi dipasang di tiap worker), anggaran deadline
     *  yang sama untuk semua kanal, callback selalu dipanggil. */
    private static final java.util.concurrent.ExecutorService
        refreshExec429=java.util.concurrent.Executors
            .newFixedThreadPool(3,r->{
                Thread t=new Thread(r,"ambience-refresh");
                t.setDaemon(true); return t; });
    static void doRefresh(final Context ctx,final int gen,
            final Runnable done){
        beginGeneration(gen);
        // callback lokasi bisa datang sesudah generasi diambil
        // alih: jangan mulai rantai jaringan generasi lama.
        updateLocationAsync(ctx,()->{
            if(!isCurrentGeneration(gen)){
                if(done!=null)done.run(); return; }
            long now=System.currentTimeMillis();
            SharedPreferences pr=prefs(ctx);
            int plan=LiveLogic.refreshPlan429(now,
                pr.getLong("at",0),pr.getLong("weatherTryAt",0),
                pr.getInt("weatherFailStreak",0),
                pr.getLong("flightTryAt",0),
                pr.getLong("flightRetryAfter",0),
                pr.getLong("issTryAt",0),
                LiveEngine.isScreenOn(ctx),
                LiveEngine.isDeviceIdle(ctx),true);
            if(plan==0){ if(done!=null)done.run(); return; }
            final boolean openSkyDue=LiveLogic.flightDue(
                pr.getLong("flightTryAt",0),
                pr.getLong("flightRetryAfter",0),now,
                DataProviders.TTL_FLIGHT_MS);
            new Thread(()->{
              refreshGenMine.set(gen);
              long threadStart=System.currentTimeMillis();
              refreshStartMs.set(threadStart);
              java.util.function.BooleanSupplier budget=
                  ()->isCurrentGeneration(gen)
                      &&System.currentTimeMillis()-threadStart
                          <=75_000L;
              java.util.concurrent.CountDownLatch side=
                  new java.util.concurrent.CountDownLatch(2);
              try{
                // kanal samping: aux (self-throttle) + pesawat,
                // paralel dengan rantai cuaca di thread ini
                refreshExec429.execute(()->{
                    refreshGenMine.set(gen);
                    refreshStartMs.set(threadStart);
                    try{
                        if((plan&LiveLogic.CH_AUX)!=0
                                &&budget.getAsBoolean()){
                            if(budget.getAsBoolean())
                            try{ fetchKasagumoJapan(ctx); }
                            catch(Throwable t){ auxRetry(ctx,"kasagumoTryAt",30); }
                            if(budget.getAsBoolean())
                            try{ fetchSeoulAqi(ctx); }
                            catch(Throwable t){ auxRetry(ctx,"seoulAqiTryAt",30); }
                            if(budget.getAsBoolean())
                            try{ fetchJmaFuji(ctx); }
                            catch(Throwable t){ auxRetry(ctx,"jmaTryAt",30); }
                            if(budget.getAsBoolean())
                            try{ fetchMetar(ctx); }
                            catch(Throwable t){ auxRetry(ctx,"metarTryAt",30); }
                            if(budget.getAsBoolean())
                            try{ fetchKp(ctx); }
                            catch(Throwable t){ auxRetry(ctx,"kpTryAt",180); }
                            if(budget.getAsBoolean())
                                try{ fetchHolidays(ctx); }catch(Throwable ignored){}
                            if(budget.getAsBoolean()
                                    &&(sunriseMin(ctx)<=0
                                        ||sunsetMin(ctx)<=sunriseMin(ctx)))
                                try{ fetchSunFallback(ctx); }catch(Throwable ignored){}
                            if(budget.getAsBoolean())
                                try{ fetchIss(ctx); }catch(Throwable ignored){}
                            if(budget.getAsBoolean())
                                try{ fetchStarlinkTrain(ctx); }
                                catch(Throwable t){ auxRetry(ctx,"starlinkTryAt",180); }
                        }
                    }finally{ side.countDown();
                        refreshGenMine.remove(); }
                });
                refreshExec429.execute(()->{
                    refreshGenMine.set(gen);
                    refreshStartMs.set(threadStart);
                    try{
                        if((plan&LiveLogic.CH_FLIGHT)!=0
                                &&budget.getAsBoolean()){
                            prefs(ctx).edit().putLong("flightTryAt",
                                System.currentTimeMillis()).apply();
                            long flightAtBefore=flightAt(ctx);
                            if(openSkyDue)
                                try{ fetchFlight(ctx); }catch(Throwable ignored){}
                            // fallback bila siklus ini tidak
                            // menghasilkan pesawat baru (OpenSky
                            // kosong/gagal/kena jeda 429)
                            if(flightAt(ctx)==flightAtBefore
                                    &&budget.getAsBoolean()){
                                try{ fetchFlightAdsbFi(ctx); }catch(Throwable ignored){}
                                if(flightAt(ctx)==flightAtBefore)
                                    try{ fetchFlightAirLabs(ctx); }catch(Throwable ignored){}
                                if(flightAt(ctx)==flightAtBefore)
                                    try{ fetchFlightAviationStack(ctx); }catch(Throwable ignored){}
                            }
                        }
                    }finally{ side.countDown();
                        refreshGenMine.remove(); }
                });
                if((plan&LiveLogic.CH_WEATHER)!=0){
                    // provider utama dipin; fallback diurutkan
                    // skor kesehatan (sukses EWMA + latensi),
                    // breaker tetap gerbang keras per provider
                    boolean ok=tryProvider(ctx,"openMeteo",
                        ()->fetchOpenMeteo(ctx));
                    if(!ok){
                        java.util.List<String> fb=new java.util.ArrayList<>(
                            java.util.Arrays.asList("metNorway","noaa",
                                "visualCrossing","tomorrow",
                                "weatherApi","accuWeather"));
                        fb.sort((a,b)->Double.compare(
                            DataProviders.healthScore429(ctx,b),
                            DataProviders.healthScore429(ctx,a)));
                        for(String id:fb){
                            if(ok||!budget.getAsBoolean())break;
                            if("noaa".equals(id)
                                    &&!LiveLogic.inNoaaArea(
                                        lat(ctx),lon(ctx)))continue;
                            ok=tryProvider(ctx,id,
                                ()->fetchWeatherById429(ctx,id));
                        }
                    }
                    if(ok)prefs(ctx).edit()
                        .putInt("weatherFailStreak",0).apply();
                    else if(isCurrentGeneration(gen))
                        prefs(ctx).edit().putLong("weatherTryAt",
                            System.currentTimeMillis())
                            .putInt("weatherFailStreak",
                                prefs(ctx).getInt(
                                    "weatherFailStreak",0)+1).apply();
                }
                // tunggu kanal samping sampai deadline yang sama
                long remain=80_000L
                    -(System.currentTimeMillis()-threadStart);
                if(remain>0)try{ side.await(remain,
                    java.util.concurrent.TimeUnit.MILLISECONDS); }
                    catch(InterruptedException ignored){}
                if(isCurrentGeneration(gen))
                    prefs(ctx).edit()
                        .putLong("lastRefreshAt429",
                            System.currentTimeMillis())
                        .putLong("lastRefreshMs429",
                            System.currentTimeMillis()-threadStart)
                        .putInt("lastRefreshPlan429",plan).apply();
              }finally{
                refreshGenMine.remove();
                if(done!=null)try{done.run();}
                    catch(Throwable ignored){}
              }
            }).start();
        });
    }
    private static boolean fetchWeatherById429(Context ctx,String id)
            throws Exception{
        switch(id){
            case "metNorway": fetchMetNorway(ctx); return true;
            case "noaa": return fetchNoaa(ctx);
            case "visualCrossing": return fetchVisualCrossing(ctx);
            case "tomorrow": return fetchTomorrow(ctx);
            case "weatherApi": return fetchWeatherApi(ctx);
            case "accuWeather": return fetchAccuWeather(ctx);
            default: return false;
        }
    }

    /** v4.0.25 Starlink train DATA ASLI: TLE grup starlink
     *  CelesTrak (gratis, tanpa API key), cache 12 jam
     *  (hemat data; file ~1-2 MB sekali), dipilih satu
     *  peluncuran yang masih berderet, hanya elemen train
     *  itu yang disimpan. Gagal = train lama tetap dipakai
     *  maks 36 jam, sesudah itu tidak digambar. */
    private static void fetchStarlinkTrain(Context ctx)throws Exception{
        long now=System.currentTimeMillis();
        if(!LiveLogic.throttleDue(prefs(ctx).getLong(
                "starlinkTryAt",0),now,12L*60*60*1000L))return;
        prefs(ctx).edit().putLong("starlinkTryAt",now).apply();
        String body=httpGet(
            "https://celestrak.org/NORAD/elements/gp.php?GROUP=starlink&FORMAT=tle",
            "LivingGeographicAmbience/4.0.25",4_000_000);
        String[] lines=body.split("\n");
        java.util.List<double[]> all=new java.util.ArrayList<>();
        for(int i=0;i+2<lines.length;i++){
            if(lines[i].startsWith("1 ")||lines[i].startsWith("2 "))
                continue;
            double[] e=LiveLogic.parseTle425(
                lines[i+1].trim(),lines[i+2].trim());
            if(e!=null)all.add(e);
            i+=2;
        }
        java.util.List<double[]> train=
            LiveLogic.selectStarlinkTrain425(all,now);
        if(train.size()<6)return; // tidak ada train layak
        prefs(ctx).edit()
            .putString("starlinkTrainCsv",
                LiveLogic.encodeTrain425(train))
            .putLong("starlinkTrainAt",now)
            .putInt("starlinkTrainCount",train.size())
            .apply();
    }
    public static int starlinkTrainCount(Context c){
        return prefs(c).getInt("starlinkTrainCount",0); }
    /** Alt/az tiap satelit train asli di atas cakrawala
     *  pengamat scene; kosong bila data >36 jam/tidak ada. */
    public static java.util.List<double[]> starlinkTrainAltAz(
            Context c,double obsLat,double obsLon,long nowMs){
        java.util.List<double[]> out=new java.util.ArrayList<>();
        long at=prefs(c).getLong("starlinkTrainAt",0);
        if(at<=0||nowMs-at>36L*60*60*1000L||nowMs<at)return out;
        for(double[] e:LiveLogic.decodeTrain425(
                prefs(c).getString("starlinkTrainCsv",""))){
            double[] pos=LiveLogic.propagateTle425(e,nowMs);
            if(pos==null)continue;
            double[] aa=AstroOffline.satelliteAltAz(
                obsLat,obsLon,pos[0],pos[1],pos[2]);
            if(aa[0]>4.0)out.add(aa);
        }
        return out;
    }
    /** OpenSky Network states/all dalam kotak ±0,38° (~40 km) dari lokasi.
     *  Koordinat kotak dibulatkan 2 desimal. Ambil pesawat mengudara
     *  terdekat (>1.500 m, ada callsign); gagal/429 = diam + jeda panjang,
     *  wallpaper tetap jalan. Tanpa API key. */
    private static void fetchFlight(Context ctx)throws Exception{
        prefs(ctx).edit().putLong("flightTryAt",System.currentTimeMillis()).apply();
        // Pesawat mengikuti negara lanskap: KR=langit Seoul, JP=langit Tokyo,
        // Mercusuar=langit lokasi asli pengguna.
        String fc=countryKey(ctx);
        double la="KR".equals(fc)?37.5665:"JP".equals(fc)?35.6762:lat(ctx);
        double lo="KR".equals(fc)?126.9780:"JP".equals(fc)?139.6503:lon(ctx);
        double d=0.38;
        String u=String.format(Locale.US,
            "https://opensky-network.org/api/states/all?lamin=%.2f&lomin=%.2f&lamax=%.2f&lomax=%.2f",
            la-d,lo-d,la+d,lo+d);
        String body;
        try{ body=httpGet(u,"LivingGeographicAmbience/4.0.29"); }
        catch(IOException e){
            if(e.getMessage()!=null&&e.getMessage().contains("429"))
                prefs(ctx).edit().putLong("flightRetryAfter",
                    System.currentTimeMillis()+25*60*1000L).apply();
            throw e;
        }
        JSONArray states=new JSONObject(body).optJSONArray("states");
        String bestCall=""; float bestHeading=90f, bestAlt=10000f;
        double bestDist=Double.MAX_VALUE;
        String best2Call=""; float best2Heading=270f, best2Alt=11000f;
        double best2Dist=Double.MAX_VALUE; // v4.0.6 pesawat kedua
        String bestCat="",best2Cat=""; // v4.0.23 states[17]
        String best3Call="",best3Cat=""; float best3Heading=80f,best3Alt=12200f;
        double best3Dist=Double.MAX_VALUE; // v4.0.25 pesawat ketiga
        if(states!=null)for(int i=0;i<states.length();i++){
            JSONArray s=states.optJSONArray(i); if(s==null)continue;
            String call=s.optString(1,"").trim();
            double fLon=s.optDouble(5,Double.NaN), fLat=s.optDouble(6,Double.NaN);
            double alt=s.optDouble(7,-1);
            if(alt<0)alt=s.optDouble(13,-1); // geo_altitude cadangan
            boolean onGround=s.optBoolean(8,true);
            if(onGround||call.isEmpty()||!(alt>1500&&alt<=20000)
                    ||!Double.isFinite(fLat)||!Double.isFinite(fLon)
                    ||fLat<-90||fLat>90||fLon<-180||fLon>180)continue;
            double dx=(fLon-lo)*Math.cos(Math.toRadians(la)), dy=fLat-la;
            double dist=dx*dx+dy*dy;
            String cat=LiveLogic.openSkyCategoryToAdsB(
                s.optInt(17,0));
            if(dist<bestDist){
                if(!bestCall.equals(call)){
                    if(!best2Call.isEmpty()&&!best2Call.equals(call)
                            &&!best2Call.equals(bestCall)){
                        best3Dist=best2Dist; best3Call=best2Call;
                        best3Heading=best2Heading; best3Alt=best2Alt;
                        best3Cat=best2Cat;
                    }
                    best2Dist=bestDist; best2Call=bestCall;
                    best2Heading=bestHeading; best2Alt=bestAlt;
                    best2Cat=bestCat;
                }
                bestDist=dist; bestCall=call; bestCat=cat;
                bestHeading=(float)LiveLogic.sanitizeWindDir(s.optDouble(10,90));
                bestAlt=(float)alt;
            }else if(dist<best2Dist&&!call.equals(bestCall)){
                if(!best2Call.isEmpty()&&!best2Call.equals(call)){
                    best3Dist=best2Dist; best3Call=best2Call;
                    best3Heading=best2Heading; best3Alt=best2Alt;
                    best3Cat=best2Cat;
                }
                best2Dist=dist; best2Call=call; best2Cat=cat;
                best2Heading=(float)LiveLogic.sanitizeWindDir(s.optDouble(10,270));
                best2Alt=(float)alt;
            }else if(dist<best3Dist&&!call.equals(bestCall)
                    &&!call.equals(best2Call)){
                best3Dist=dist; best3Call=call; best3Cat=cat;
                best3Heading=(float)LiveLogic.sanitizeWindDir(s.optDouble(10,80));
                best3Alt=(float)alt;
            }
        }
        if(bestCall.isEmpty())return; // v3.8.4: jangan hapus pesawat
        // segar dari fallback adsb.fi siklus sebelumnya
        prefs(ctx).edit()
            .putString("flightCallsign",cleanCallsign(bestCall))
            .putFloat("flightHeading",bestHeading)
            .putFloat("flightAltitude",bestAlt)
            .putString("flightCountry",fc)
            .putString("flightSource","OpenSky")
            .putLong("flightAt",System.currentTimeMillis())
            .putString("flight2Callsign",cleanCallsign(best2Call))
            .putFloat("flight2Heading",best2Heading)
            .putFloat("flight2Altitude",best2Alt)
            .putString("flightType","")
            .putString("flightCategory",bestCat)
            .putBoolean("flightMilitary",false)
            .putString("flight2Type","")
            .putString("flight2Category",best2Cat)
            .putBoolean("flight2Military",false)
            .putString("flight3Callsign",cleanCallsign(best3Call))
            .putFloat("flight3Heading",best3Heading)
            .putFloat("flight3Altitude",best3Alt)
            .putString("flight3Type","")
            .putString("flight3Category",best3Cat)
            .putBoolean("flight3Military",false)
            .apply();
    }
    /** v3.5.7 cadangan pesawat adsb.fi (opendata.adsb.fi, tanpa
     *  API key): pesawat mengudara terdekat dalam 50 nm dari langit
     *  negara lanskap, sama seperti OpenSky. alt_baro kaki -> m. */
    private static void fetchFlightAdsbFi(Context ctx)throws Exception{
        String fc=countryKey(ctx);
        double la="KR".equals(fc)?37.57:"JP".equals(fc)?35.68:round2(lat(ctx));
        double lo="KR".equals(fc)?126.98:"JP".equals(fc)?139.65:round2(lon(ctx));
        String u=String.format(Locale.US,
            "https://opendata.adsb.fi/api/v2/lat/%.2f/lon/%.2f/dist/50",la,lo);
        JSONArray ac=new JSONObject(httpGet(u,"LivingGeographicAmbience/3.5.7"))
            .optJSONArray("aircraft");
        String bestCall=""; float bestHeading=90f, bestAlt=10000f;
        double bestDist=Double.MAX_VALUE;
        String best2Call=""; float best2Heading=270f, best2Alt=11000f;
        double best2Dist=Double.MAX_VALUE; // v4.0.6 pesawat kedua
        String bestType="",bestCat="",best2Type="",best2Cat="";
        boolean bestMil=false,best2Mil=false; // v4.0.23
        String best3Call="",best3Type="",best3Cat="";
        float best3Heading=80f,best3Alt=12200f;
        double best3Dist=Double.MAX_VALUE; boolean best3Mil=false;
        if(ac!=null)for(int i=0;i<ac.length();i++){
            JSONObject a=ac.optJSONObject(i); if(a==null)continue;
            String call=a.optString("flight","").trim();
            // v4.0.23 audit: heli/drone/militer sering tanpa
            // callsign; registrasi dipakai supaya tetap
            // terdeteksi (dulu selalu dilewati).
            if(call.isEmpty())call=a.optString("r","").trim();
            double fLat=a.optDouble("lat",Double.NaN);
            double fLon=a.optDouble("lon",Double.NaN);
            double altFt=a.optDouble("alt_baro",-1); // "ground" -> -1
            float altM=LiveLogic.feetToMeters(altFt);
            String cat0=a.optString("category","").trim();
            String type0=a.optString("t","").trim();
            boolean mil0=(a.optInt("dbFlags",0)&1)!=0;
            double minAlt=("A7".equals(cat0)||"B6".equals(cat0))
                ?120:1500; // v4.0.23 heli/drone rendah tetap terdeteksi
            if(call.isEmpty()||altM<=minAlt||altM>20000
                    ||!Double.isFinite(fLat)||!Double.isFinite(fLon)
                    ||fLat<-90||fLat>90||fLon<-180||fLon>180)continue;
            double dx=(fLon-lo)*Math.cos(Math.toRadians(la)), dy=fLat-la;
            double dist=dx*dx+dy*dy;
            // v4.0.23 audit BUG: bestType/bestCat/bestMil dulu
            // tidak pernah diisi di loop, klasifikasi jenis
            // pesawat selalu fallback callsign.
            if(dist<bestDist){
                if(!bestCall.equals(call)){
                    if(!best2Call.isEmpty()&&!best2Call.equals(call)
                            &&!best2Call.equals(bestCall)){
                        best3Dist=best2Dist; best3Call=best2Call;
                        best3Heading=best2Heading; best3Alt=best2Alt;
                        best3Type=best2Type; best3Cat=best2Cat;
                        best3Mil=best2Mil;
                    }
                    best2Dist=bestDist; best2Call=bestCall;
                    best2Heading=bestHeading; best2Alt=bestAlt;
                    best2Type=bestType; best2Cat=bestCat;
                    best2Mil=bestMil;
                }
                bestDist=dist; bestCall=call;
                bestType=type0; bestCat=cat0; bestMil=mil0;
                bestHeading=(float)LiveLogic.sanitizeWindDir(a.optDouble("track",90));
                bestAlt=altM;
            }else if(dist<best2Dist&&!call.equals(bestCall)){
                if(!best2Call.isEmpty()&&!best2Call.equals(call)){
                    best3Dist=best2Dist; best3Call=best2Call;
                    best3Heading=best2Heading; best3Alt=best2Alt;
                    best3Type=best2Type; best3Cat=best2Cat;
                    best3Mil=best2Mil;
                }
                best2Dist=dist; best2Call=call;
                best2Type=type0; best2Cat=cat0; best2Mil=mil0;
                best2Heading=(float)LiveLogic.sanitizeWindDir(a.optDouble("track",270));
                best2Alt=altM;
            }else if(dist<best3Dist&&!call.equals(bestCall)
                    &&!call.equals(best2Call)){
                best3Dist=dist; best3Call=call;
                best3Type=type0; best3Cat=cat0; best3Mil=mil0;
                best3Heading=(float)LiveLogic.sanitizeWindDir(a.optDouble("track",80));
                best3Alt=altM;
            }
        }
        if(bestCall.isEmpty())return; // tetap kosong, jangan timpa segar
        prefs(ctx).edit()
            .putString("flightCallsign",cleanCallsign(bestCall))
            .putFloat("flightHeading",bestHeading)
            .putFloat("flightAltitude",bestAlt)
            .putString("flightCountry",fc)
            .putString("flightSource","adsb.fi")
            .putLong("flightAt",System.currentTimeMillis())
            .putString("flight2Callsign",cleanCallsign(best2Call))
            .putFloat("flight2Heading",best2Heading)
            .putFloat("flight2Altitude",best2Alt)
            .putString("flightType",bestType)
            .putString("flightCategory",bestCat)
            .putBoolean("flightMilitary",bestMil)
            .putString("flight2Type",best2Type)
            .putString("flight2Category",best2Cat)
            .putBoolean("flight2Military",best2Mil)
            .putString("flight3Callsign",cleanCallsign(best3Call))
            .putFloat("flight3Heading",best3Heading)
            .putFloat("flight3Altitude",best3Alt)
            .putString("flight3Type",best3Type)
            .putString("flight3Category",best3Cat)
            .putBoolean("flight3Military",best3Mil)
            .apply();
    }
    /** v3.5.7 JMA (Japan Meteorological Agency, bosai, tanpa key):
     *  ramalan Shizuoka kawasan Fuji silang-periksa kasagumo —
     *  JMA bilang hujan/salju sekarang = kasagumo diredam. */
    private static void fetchJmaFuji(Context ctx)throws Exception{
        long now=System.currentTimeMillis();
        if(!LiveLogic.throttleDue(prefs(ctx).getLong("jmaTryAt",0),now,30*60*1000L))return;
        prefs(ctx).edit().putLong("jmaTryAt",now).apply();
        JSONArray root=new JSONArray(httpGetCached429(ctx,
            "https://www.jma.go.jp/bosai/forecast/data/forecast/220000.json",
            "LivingGeographicAmbience/3.5.7"));
        int code=root.getJSONObject(0).getJSONArray("timeSeries")
            .getJSONObject(0).getJSONArray("areas").getJSONObject(0)
            .getJSONArray("weatherCodes").optInt(0,0);
        if(code<=0)return;
        SharedPreferences.Editor e=prefs(ctx).edit()
            .putInt("jmaFujiCode",code).putLong("jmaFujiAt",now);
        if(code>=300) // hujan/salju menurut JMA: topi awan tidak wajar
            e.putFloat("kasagumoAlpha",
                prefs(ctx).getFloat("kasagumoAlpha",0f)*0.25f);
        e.apply();
    }
    /** v3.5.7 METAR aviationweather.gov (tanpa key): observasi
     *  bandara Seoul Incheon / Tokyo Haneda sebagai silang-periksa
     *  cuaca panel, tidak menimpa cuaca utama. */
    private static void fetchMetar(Context ctx)throws Exception{
        long now=System.currentTimeMillis();
        if(!LiveLogic.throttleDue(prefs(ctx).getLong("metarTryAt",0),now,30*60*1000L))return;
        String fc=countryKey(ctx);
        String station="KR".equals(fc)?"RKSI":"JP".equals(fc)?"RJTT":null;
        if(station==null)return;
        prefs(ctx).edit().putLong("metarTryAt",now).apply();
        JSONArray arr=new JSONArray(httpGetCached429(ctx,
            "https://aviationweather.gov/api/data/metar?ids="+station
            +"&format=json","LivingGeographicAmbience/3.5.7"));
        if(arr.length()==0)throw new IOException("METAR kosong");
        JSONObject m=arr.getJSONObject(0);
        if(!m.has("temp")||m.isNull("temp"))
            throw new IOException("METAR tanpa suhu");
        String wdir=m.optString("wdir","");
        String text=station+" "+Math.round(m.optDouble("temp",0))+"\u00b0"
            +" angin "+("VRB".equalsIgnoreCase(wdir)?"VRB"
                :Math.round(m.optDouble("wdir",0))+"\u00b0")+"/"
            +Math.round(m.optDouble("wspd",0))+"kt"
            +" "+m.optString("cover","");
        // v4.0.6 METAR jadi visual: visibilitas (statute mile,
        // bisa "10+", "1/2", "M1/4"), cover, wxString kabut
        double visKm=LiveLogic.metarVisKm(m.optString("visib",""));
        // v4.0.23 audit: umur METAR dari waktu observasi
        // (obsTime epoch detik), bukan waktu fetch; observasi
        // basi tidak lagi tampil segar.
        long obsMs=now;
        long obsSec=m.optLong("obsTime",0);
        if(obsSec>0&&obsSec*1000L<=now+5*60_000L
                &&obsSec*1000L>now-24L*3600_000L)
            obsMs=obsSec*1000L;
        prefs(ctx).edit().putString("metarText",text.trim())
            .putLong("metarAt",obsMs)
            .putFloat("metarVisKm406",(float)visKm)
            .putString("metarCover406",m.optString("cover",""))
            .putString("metarWx406",m.optString("wxString",""))
            .putString("metarStation406",station).apply();
    }
    /** v3.5.7 indeks Kp NOAA SWPC (tanpa key) untuk panel langit
     *  malam; visual aurora tidak ditambah (terlalu ramai). */
    private static void fetchKp(Context ctx)throws Exception{
        long now=System.currentTimeMillis();
        if(!LiveLogic.throttleDue(prefs(ctx).getLong("kpTryAt",0),now,3*60*60*1000L))return;
        prefs(ctx).edit().putLong("kpTryAt",now).apply();
        JSONArray arr=new JSONArray(httpGetCached429(ctx,
            "https://services.swpc.noaa.gov/products/noaa-planetary-k-index.json",
            "LivingGeographicAmbience/3.5.7"));
        if(arr.length()==0)throw new IOException("Kp kosong");
        JSONObject last=arr.getJSONObject(arr.length()-1);
        double kp=last.optDouble("Kp",-1);
        if(kp<0||kp>9)throw new IOException("Kp tidak sah");
        // umur dari time_tag observasi (UTC), bukan fetch
        long kpAt=now;
        try{
            java.text.SimpleDateFormat f=
                new java.text.SimpleDateFormat(
                    "yyyy-MM-dd HH:mm:ss",Locale.ROOT);
            f.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            long t=f.parse(last.optString("time_tag","")
                .substring(0,19)).getTime();
            if(t<=now+5*60_000L&&t>now-7L*24*3600_000L)kpAt=t;
        }catch(Throwable ignored){}
        prefs(ctx).edit().putFloat("kpIndex",(float)kp)
            .putLong("kpAt",kpAt).apply();
    }
    /** v3.5.7 hari libur live Nager.Date (tanpa key) KR + JP tahun
     *  berjalan (dan tahun depan di November-Desember), cache
     *  7 hari; Seollal/Chuseok bergerak tidak lagi hanya tabel. */
    private static void fetchHolidays(Context ctx)throws Exception{
        long now=System.currentTimeMillis();
        if(!LiveLogic.throttleDue(prefs(ctx).getLong("holidayTryAt",0),now,7*24*60*60*1000L))return;
        // v3.8.4 audit: tryAt dimundurkan supaya satu gagal sesaat
        // retry ~30 mnt lagi, bukan terkunci 7 hari; sukses di
        // akhir menulis tryAt=now penuh.
        prefs(ctx).edit().putLong("holidayTryAt",
            now-7L*24*60*60*1000L+30L*60*1000L).apply();
        // v4.0.22 tahun diambil PER kalender (perangkat/Seoul/
        // Tokyo), bukan year/month maksimum terpisah: di batas
        // tahun (perangkat 31 Des 2026, Tokyo 1 Jan 2027) cara
        // lama mengambil 2027+2028 dan libur 2026 yang masih
        // berlaku di perangkat hilang dari cache. November-
        // Desember kalender mana pun ikut mengambil tahun
        // berikutnya kalender itu.
        java.util.TreeSet<Integer> yearSet=new java.util.TreeSet<>();
        Calendar[] cals={Calendar.getInstance(),
            sceneCalendar("KR"),sceneCalendar("JP")};
        for(Calendar cal:cals){
            int y=cal.get(Calendar.YEAR);
            yearSet.add(y);
            if(cal.get(Calendar.MONTH)>=10)yearSet.add(y+1);
        }
        int[] years=new int[yearSet.size()];
        int yi=0; for(int y:yearSet)years[yi++]=y;
        boolean anyHoliday=false;
        for(String key:new String[]{"KR","JP"}){
            StringBuilder sb=new StringBuilder();
            for(int y:years){
                JSONArray arr=new JSONArray(httpGetCached429(ctx,
                    "https://date.nager.at/api/v3/PublicHolidays/"+y+"/"+key,
                    "LivingGeographicAmbience/3.5.7"));
                for(int i=0;i<arr.length();i++){
                    JSONObject h=arr.getJSONObject(i);
                    if(!h.optBoolean("global",true))continue;
                    JSONArray types=h.optJSONArray("types");
                    if(types!=null){
                        boolean pub=false;
                        for(int t=0;t<types.length();t++)
                            if("Public".equals(types.optString(t)))
                                pub=true;
                        if(!pub)continue;
                    }
                    sb.append(h.optString("date")).append('|')
                      .append(h.optString("name")
                          .replace('|',' ').replace('\n',' ')
                          .replace('\r',' ')).append('\n');
                }
            }
            if(sb.length()>0){ anyHoliday=true;
                prefs(ctx).edit()
                .putString("holidays"+key,sb.toString()).apply(); }
        }
        if(!anyHoliday)throw new IOException("libur kosong");
        prefs(ctx).edit().putLong("holidayAt",now)
            .putLong("holidayTryAt",now).apply();
    }
    /** v3.5.7 cadangan terbit/terbenam sunrise-sunset.org (tanpa
     *  key) bila Open-Meteo tidak memberi jam matahari. */
    private static void fetchSunFallback(Context ctx)throws Exception{
        // v3.8.7 satu-satunya aux tanpa throttle dulu: gagal/
        // polar dicoba tiap siklus selamanya; sekarang 6 jam.
        long now=System.currentTimeMillis();
        if(!LiveLogic.throttleDue(prefs(ctx).getLong("sunFallbackTryAt",0),
                now,6*60*60*1000L))return;
        prefs(ctx).edit().putLong("sunFallbackTryAt",now).apply();
        String u=String.format(Locale.US,
            "https://api.sunrise-sunset.org/json?lat=%.2f&lng=%.2f&formatted=0",
            round2(lat(ctx)),round2(lon(ctx)));
        JSONObject res=new JSONObject(httpGetCached429(ctx,u,"LivingGeographicAmbience/4.0.29"))
            .getJSONObject("results");
        int sr=isoUtcToLocalMin(res.getString("sunrise"));
        int ss=isoUtcToLocalMin(res.getString("sunset"));
        if(sr>=0&&ss>sr)prefs(ctx).edit()
            .putInt("sunriseMin",sr).putInt("sunsetMin",ss).apply();
    }
    private static int isoUtcToLocalMin(String iso){
        try{
            // offset pada tanggal kejadian, bukan offset hari ini (DST)
            java.time.ZonedDateTime t=java.time.OffsetDateTime.parse(iso)
                .atZoneSameInstant(java.time.ZoneId.systemDefault());
            return t.getHour()*60+t.getMinute();
        }catch(Throwable e){ return -1; }
    }
    private static double round2(double v){ return Math.round(v*100.0)/100.0; }
    private static String httpGet(String u,String userAgent)throws Exception{
        return httpGet(u,userAgent,2_000_000);
    }
    private static String httpGet(String u,String userAgent,
            int maxBytes)throws Exception{
        return httpGetRaw429(u,userAgent,maxBytes,null,null)[0];
    }
    /** v4.0.29 cache HTTP bersyarat untuk data aux kecil
     *  (JMA/METAR/Kp/hari libur/terbit-terbenam): ETag +
     *  Last-Modified disimpan, permintaan berikut mengirim
     *  If-None-Match/If-Modified-Since, 304 = badan cache
     *  dipakai tanpa unduh ulang (hemat data Wahyu). Cuaca
     *  utama/pesawat/ISS TIDAK memakai ini: data kini tidak
     *  boleh disajikan dari badan lama seolah segar. */
    private static String httpGetCached429(Context ctx,String u,
            String userAgent)throws Exception{
        String key;
        try{
            byte[] d=java.security.MessageDigest.getInstance("SHA-256")
                .digest(u.getBytes(StandardCharsets.UTF_8));
            StringBuilder hb=new StringBuilder();
            for(int i=0;i<8;i++)hb.append(String.format(
                Locale.ROOT,"%02x",d[i]));
            key=hb.toString();
        }catch(Exception e){ return httpGet(u,userAgent); }
        SharedPreferences pr=prefs(ctx);
        String etag=pr.getString("httpEtag_"+key,"");
        String mod=pr.getString("httpMod_"+key,"");
        String[] r=httpGetRaw429(u,userAgent,2_000_000,
            etag.isEmpty()?null:etag,mod.isEmpty()?null:mod);
        if(r[0]==null){ // 304 tidak berubah
            String body=pr.getString("httpBody_"+key,"");
            if(body==null||body.isEmpty())
                throw new IOException("304 tanpa badan cache");
            return body;
        }
        if(r[0].length()<=200_000){
            SharedPreferences.Editor e=pr.edit()
                .putString("httpBody_"+key,r[0]);
            if(r[1]!=null)e.putString("httpEtag_"+key,r[1]);
            if(r[2]!=null)e.putString("httpMod_"+key,r[2]);
            e.apply();
        }
        return r[0];
    }
    /** {badan|null bila 304, ETag, Last-Modified}. HTTPS saja,
     *  timeout 6 dtk, deadline total 15 dtk anti slow-drip,
     *  cap ukuran, gzip diterima. */
    private static String[] httpGetRaw429(String u,String userAgent,
            int maxBytes,String etag,String lastMod)throws Exception{
        URL url=new URL(u);
        if(!"https".equalsIgnoreCase(url.getProtocol()))
            throw new IOException("hanya https");
        HttpURLConnection con=(HttpURLConnection)url.openConnection();
        con.setConnectTimeout(6000); con.setReadTimeout(6000);
        con.setInstanceFollowRedirects(true);
        con.setRequestProperty("Accept-Encoding","gzip");
        if(userAgent!=null)con.setRequestProperty("User-Agent",userAgent);
        if(etag!=null)con.setRequestProperty("If-None-Match",etag);
        if(lastMod!=null)
            con.setRequestProperty("If-Modified-Since",lastMod);
        try{
            int code=con.getResponseCode();
            if(code==304)return new String[]{null,etag,lastMod};
            if(code<200||code>=300){
                try{ InputStream es=con.getErrorStream();
                     if(es!=null)es.close(); }catch(Throwable ignored){}
                throw new IOException("HTTP "+code);
            }
            InputStream in=con.getInputStream();
            if("gzip".equalsIgnoreCase(con.getContentEncoding()))
                in=new java.util.zip.GZIPInputStream(in);
            StringBuilder sb=new StringBuilder();
            long deadline=System.currentTimeMillis()+15000L;
            try(BufferedReader r=new BufferedReader(new InputStreamReader(
                    in,StandardCharsets.UTF_8))){
                char[] buf=new char[8192]; int n;
                while((n=r.read(buf))!=-1){
                    if(System.currentTimeMillis()>deadline)
                        throw new IOException("deadline total");
                    sb.append(buf,0,n);
                    if(sb.length()>maxBytes)
                        throw new IOException("respons terlalu besar");
                }
            }
            return new String[]{sb.toString(),
                con.getHeaderField("ETag"),
                con.getHeaderField("Last-Modified")};
        }finally{ con.disconnect(); }
    }
    /** Utama: Open-Meteo (tanpa API key) incl. cloud_cover + terbit/terbenam
     *  setempat persis endpoint spesifikasi. */
    private static boolean fetchOpenMeteo(Context ctx)throws Exception{
        String u="https://api.open-meteo.com/v1/forecast?latitude="+round2(lat(ctx))
            +"&longitude="+round2(lon(ctx))
            +"&current=temperature_2m,relative_humidity_2m,dew_point_2m,weather_code,is_day,cloud_cover,cloud_cover_low,cloud_cover_mid,cloud_cover_high,wind_speed_10m,wind_direction_10m,wind_gusts_10m,pressure_msl,wind_speed_80m,wind_speed_120m"
            +"&hourly=precipitation,rain,weather_code,relative_humidity_2m,visibility,precipitation_probability,pressure_msl,temperature_2m,cloud_cover"
            +"&daily=sunrise,sunset&minutely_15=precipitation&past_hours=6&forecast_days=2&timezone=auto";
        JSONObject root=new JSONObject(httpGet(u,null));
        JSONObject cur=root.getJSONObject("current");
        // v3.8.7 respons 200 kosong/sebagian bukan sukses:
        // dulu menulis code 3/temp 5/at=now, memblokir fallback
        // dan meracuni cache lastGood.
        if(!cur.has("temperature_2m")||cur.isNull("temperature_2m")
                ||!cur.has("weather_code")||cur.isNull("weather_code"))
            throw new IOException("Open-Meteo current kosong");
        SharedPreferences.Editor e=prefs(ctx).edit()
            .putInt("code",cur.optInt("weather_code",3))
            .putFloat("temp",(float)cur.optDouble("temperature_2m",5))
            .putInt("isDay",cur.optInt("is_day",1))
            .putInt("cloudCover",cur.optInt("cloud_cover",-1))
            .putInt("humidity",cur.optInt("relative_humidity_2m",-1))
            .putInt("cloudLow",cur.optInt("cloud_cover_low",-1))
            .putInt("cloudMid",cur.optInt("cloud_cover_mid",-1))
            .putInt("cloudHigh",cur.optInt("cloud_cover_high",-1))
            .putFloat("dewPoint",(float)cur.optDouble("dew_point_2m",-99))
            .putFloat("windSpeed",(float)cur.optDouble("wind_speed_10m",0))
            .putFloat("windDir",(float)cur.optDouble("wind_direction_10m",270))
            .putFloat("windGust",(float)cur.optDouble("wind_gusts_10m",0))
            .putFloat("pressureHpa",(float)cur.optDouble("pressure_msl",-1))
            .putFloat("wind80",(float)cur.optDouble("wind_speed_80m",-1))
            .putFloat("wind120",(float)cur.optDouble("wind_speed_120m",-1))
            .putString("weatherSource","Open-Meteo")
            .putLong("at",System.currentTimeMillis());
        try{
            JSONObject daily=root.getJSONObject("daily");
            int sr=parseMin(daily.getJSONArray("sunrise").getString(0));
            int ss=parseMin(daily.getJSONArray("sunset").getString(0));
            if(sr>=0)e.putInt("sunriseMin",sr);
            if(ss>=0)e.putInt("sunsetMin",ss);
        }catch(Throwable ignored){}
        try{ // nowcast hujan 60 menit ke depan (4 x 15 menit)
            JSONObject m15=root.getJSONObject("minutely_15");
            JSONArray times=m15.getJSONArray("time");
            JSONArray prec=m15.getJSONArray("precipitation");
            String curTime=cur.optString("time","");
            double sum=0; int taken=0;
            for(int i=0;i<times.length()&&taken<4;i++){
                if(times.getString(i).compareTo(curTime)>=0){
                    sum+=prec.optDouble(i,0); taken++;
                }
            }
            e.putFloat("rainNextHour",(float)sum);
        }catch(Throwable ignored){}
        try{ // v3.4.3 kasagumo dari riwayat hujan hourly (Master Prompt 193)
            JSONObject hourly=root.getJSONObject("hourly");
            JSONArray times=hourly.getJSONArray("time");
            JSONArray prec=hourly.optJSONArray("precipitation");
            JSONArray rain=hourly.optJSONArray("rain");
            JSONArray codes=hourly.optJSONArray("weather_code");
            String curTime=cur.optString("time","");
            int codeNow=cur.optInt("weather_code",3);
            boolean rainingNow=(codeNow>=51&&codeNow<=67)||(codeNow>=80&&codeNow<=82)||codeNow>=95;
            long curMs=parseIsoMin(curTime);
            int minutes=-1;
            for(int i=times.length()-1;i>=0;i--){
                String t=times.getString(i);
                if(t.compareTo(curTime)>0)continue;
                double pr=prec!=null?prec.optDouble(i,0):0;
                double rn=rain!=null?rain.optDouble(i,0):0;
                int cd=codes!=null?codes.optInt(i,0):0;
                boolean wet=pr>0.05||rn>0.05||(cd>=51&&cd<=67)||(cd>=80&&cd<=82);
                if(wet){ long d=curMs-parseIsoMin(t);
                    minutes=(int)Math.max(0,d-60); break; } // jam hujan berakhir ~60 mnt sesudah cap waktu
            }
            // v3.8.4 audit: kasagumoAlpha HANYA ditulis
            // fetchKasagumoJapan/JMA (ramalan Fuji); cuaca lokasi
            // pengguna tiap 10 mnt dulu menimpa data Fuji yang
            // ter-throttle 30 mnt. minutesSinceRainEnd lokal tetap.
            e.putInt("minutesSinceRainEnd",minutes);
        }catch(Throwable ignored){}
        try{ // v3.4.9 visibilitas + peluang hujan jam berjalan
            JSONObject hourly=root.getJSONObject("hourly");
            JSONArray times=hourly.getJSONArray("time");
            JSONArray vis=hourly.optJSONArray("visibility");
            JSONArray pp=hourly.optJSONArray("precipitation_probability");
            String curTime=cur.optString("time","");
            int idx=0;
            for(int i=0;i<times.length();i++)
                if(times.getString(i).compareTo(curTime)<=0)idx=i;
            if(vis!=null&&!vis.isNull(idx))
                e.putFloat("visibilityKm",(float)(vis.optDouble(idx,-1000)/1000.0));
            if(pp!=null&&!pp.isNull(idx))
                e.putInt("precipProb",pp.optInt(idx,-1));
            // v4.0.4 peluang hujan 2 jam ke depan (antisipasi)
            int pp2=-1;
            if(pp!=null)for(int i=idx;i<Math.min(pp.length(),idx+3);i++)
                if(!pp.isNull(i))pp2=Math.max(pp2,pp.optInt(i,-1));
            if(pp2>=0)e.putInt("precipProb",pp2);
            // v4.0.4 tren tekanan 3 jam dari hourly pressure_msl
            JSONArray prs=hourly.optJSONArray("pressure_msl");
            if(prs!=null&&idx>=3&&!prs.isNull(idx)&&!prs.isNull(idx-3))
                e.putFloat("pressureTrend3h",(float)(
                    prs.optDouble(idx,0)-prs.optDouble(idx-3,0)))
                 .putLong("pressureTrendAt",
                    System.currentTimeMillis());
            // v4.0.6 ramalan 24 jam + suhu rata-rata hourly
            // (putar ramalan panel + fenologi suhu)
            JSONArray temps=hourly.optJSONArray("temperature_2m");
            JSONArray cloudsH=hourly.optJSONArray("cloud_cover");
            JSONArray codesH=hourly.optJSONArray("weather_code");
            if(temps!=null){
                double sum=0; int n=0;
                for(int i=0;i<temps.length();i++)
                    if(!temps.isNull(i)){ sum+=temps.optDouble(i,0); n++; }
                if(n>0)e.putFloat("tempMean406",(float)(sum/n))
                    .putLong("tempMeanAt",
                        System.currentTimeMillis());
            }
            if(codesH!=null&&temps!=null&&cloudsH!=null){
                StringBuilder csv=new StringBuilder();
                for(int i=idx;i<Math.min(idx+25,codesH.length());i++){
                    if(csv.length()>0)csv.append(';');
                    csv.append(codesH.optInt(i,3)).append(',')
                       .append(cloudsH.isNull(i)?50:cloudsH.optInt(i,50))
                       .append(',')
                       .append(String.format(Locale.US,"%.1f",
                           temps.isNull(i)?15:temps.optDouble(i,15)));
                }
                // v4.0.23 audit: csv pendek/rusak tidak
                // menimpa ramalan bagus sebelumnya.
                if(LiveLogic.forecastUsable(csv.toString()))
                    e.putString("forecastCsv406",csv.toString())
                    .putLong("forecastAt406",System.currentTimeMillis());
            }
        }catch(Throwable ignored){}
        e.apply();
        try{ fetchAirQuality(ctx); }catch(Throwable ignored){}
        return true;
    }

    /** v3.4.4 kasagumo interaktif dari RAMALAN cuaca Jepang kawasan
     *  Fuji (35,36/138,73): Open-Meteo hourly masa lalu 6 jam +
     *  ramalan 12 jam (hujan, peluang hujan, kelembapan, awan, kode).
     *  Alpha penuh 0-120 mnt sesudah hujan reda di Fuji, memudar
     *  121-180 mnt; ramalan lembap berawan sesudah hujan menahan
     *  alpha; hujan deras/badai/salju di Fuji = hilang. */
    private static void fetchKasagumoJapan(Context ctx)throws Exception{
        long now=System.currentTimeMillis();
        if(!LiveLogic.throttleDue(prefs(ctx).getLong("kasagumoTryAt",0),now,30*60*1000L))return;
        prefs(ctx).edit().putLong("kasagumoTryAt",now).apply();
        String u="https://api.open-meteo.com/v1/forecast?latitude=35.36&longitude=138.73"
            +"&current=relative_humidity_2m,weather_code,cloud_cover"
            +"&hourly=precipitation,rain,precipitation_probability,weather_code,relative_humidity_2m,cloud_cover"
            +"&past_hours=6&forecast_hours=12&timezone=Asia%2FTokyo";
        JSONObject root=new JSONObject(httpGet(u,null));
        JSONObject cur=root.getJSONObject("current");
        JSONObject hourly=root.getJSONObject("hourly");
        JSONArray times=hourly.getJSONArray("time");
        if(cur.optString("time","").isEmpty()||!cur.has("weather_code")
                ||times.length()<4)
            throw new IOException("kasagumo kosong");
        JSONArray prec=hourly.optJSONArray("precipitation");
        JSONArray rain=hourly.optJSONArray("rain");
        JSONArray prob=hourly.optJSONArray("precipitation_probability");
        JSONArray codes=hourly.optJSONArray("weather_code");
        JSONArray hums=hourly.optJSONArray("relative_humidity_2m");
        JSONArray clouds=hourly.optJSONArray("cloud_cover");
        String curTime=cur.optString("time","");
        int codeNow=cur.optInt("weather_code",3);
        boolean snowNow=codeNow==71||codeNow==73||codeNow==75||codeNow==77
            ||codeNow==85||codeNow==86;
        boolean rainingNow=(codeNow>=51&&codeNow<=67)||(codeNow>=80&&codeNow<=82)||codeNow>=95;
        long curMs=parseIsoMin(curTime); int minutes=-1; int idxNow=-1;
        for(int i=times.length()-1;i>=0;i--){
            String t=times.getString(i);
            if(t.compareTo(curTime)>0)continue;
            if(idxNow<0)idxNow=i;
            double pr=prec!=null?prec.optDouble(i,0):0;
            double rn=rain!=null?rain.optDouble(i,0):0;
            int cd=codes!=null?codes.optInt(i,0):0;
            boolean wet=pr>0.05||rn>0.05||(cd>=51&&cd<=67)||(cd>=80&&cd<=82);
            if(wet){ minutes=(int)Math.max(0,curMs-parseIsoMin(t)-60); break; }
        }
        float alpha=0f;
        if(!rainingNow&&minutes>=0){
            if(minutes<=120)alpha=1f;
            else if(minutes<=180)alpha=1f-(minutes-120)/60f*0.65f;
        }
        // ramalan 3 jam ke depan di Fuji: lembap + berawan sedang +
        // peluang hujan menurun = kasagumo bertahan/terbentuk tipis
        if(idxNow>=0&&!rainingNow){
            double humF=0,cloudF=0,probF=0; int n=0;
            for(int i=idxNow+1;i<Math.min(times.length(),idxNow+4);i++){
                humF+=hums!=null?hums.optDouble(i,0):0;
                cloudF+=clouds!=null?clouds.optDouble(i,0):0;
                probF+=prob!=null?prob.optDouble(i,0):0; n++;
            }
            if(n>0){ humF/=n; cloudF/=n; probF/=n;
                if(humF>=80&&cloudF>=40&&cloudF<=92&&probF<=60)
                    alpha=Math.max(alpha,minutes>=0&&minutes<=360?0.8f:0.55f);
                else if(humF>=75&&cloudF>=50&&cloudF<=92)
                    alpha=Math.max(alpha,0.45f);
            }
        }
        int hum=cur.optInt("relative_humidity_2m",-1);
        int cloud=cur.optInt("cloud_cover",-1);
        if(!rainingNow&&hum>=78&&cloud>=45&&cloud<=92)
            alpha=Math.max(alpha,0.65f);
        if(snowNow||codeNow>=95||codeNow==65||codeNow==67||codeNow==82)alpha=0f;
        // v4.0.22 minutesSinceRainEnd adalah data LOKAL
        // pengguna (tanah basah scene); data Fuji disimpan di
        // kunci sendiri, tidak menimpanya.
        prefs(ctx).edit().putFloat("kasagumoAlpha",alpha)
            .putInt("kasagumoMinutesSinceRainEnd",minutes)
            .putString("kasagumoSource","Ramalan Fuji, Jepang")
            .putLong("kasagumoAt",now).apply();
    }
    /** v3.4.6 AQI Seoul (37,57/126,98) dari Open-Meteo Air Quality,
     *  throttle 30 menit; warna lampu dek Namsan mengikuti ini,
     *  bukan kualitas udara lokasi pengguna. */
    private static void fetchSeoulAqi(Context ctx)throws Exception{
        long now=System.currentTimeMillis();
        if(!LiveLogic.throttleDue(prefs(ctx).getLong("seoulAqiTryAt",0),now,30*60*1000L))return;
        prefs(ctx).edit().putLong("seoulAqiTryAt",now).apply();
        String u="https://air-quality-api.open-meteo.com/v1/air-quality"
            +"?latitude=37.57&longitude=126.98"
            +"&current=us_aqi,pm2_5,pm10&timezone=Asia%2FSeoul";
        JSONObject cur=new JSONObject(httpGet(u,null)).getJSONObject("current");
        if(!cur.has("us_aqi")&&!cur.has("pm2_5")&&!cur.has("pm10"))
            throw new IOException("AQI Seoul kosong");
        // field hilang direset sentinel: nilai lama tidak
        // tampil segar hanya karena seoulAqiAt diperbarui
        SharedPreferences.Editor e=prefs(ctx).edit()
            .putLong("seoulAqiAt",now)
            .putInt("seoulAqi",cur.has("us_aqi")
                &&!cur.isNull("us_aqi")?cur.optInt("us_aqi",-1):-1)
            .putFloat("seoulPm25",cur.has("pm2_5")
                &&!cur.isNull("pm2_5")
                ?(float)cur.optDouble("pm2_5",-1):-1f)
            .putFloat("seoulPm10",cur.has("pm10")
                &&!cur.isNull("pm10")
                ?(float)cur.optDouble("pm10",-1):-1f);
        e.apply();
    }
    /** UV + PM2.5/AQI dari Open-Meteo Air Quality (tanpa API key). */
    private static void fetchAirQuality(Context ctx)throws Exception{
        String u="https://air-quality-api.open-meteo.com/v1/air-quality?latitude="
            +round2(lat(ctx))+"&longitude="+round2(lon(ctx))
            +"&current=pm2_5,pm10,us_aqi,uv_index&timezone=auto";
        JSONObject cur=new JSONObject(httpGet(u,null)).getJSONObject("current");
        if(!cur.has("pm2_5")&&!cur.has("pm10")&&!cur.has("us_aqi")
                &&!cur.has("uv_index"))
            throw new IOException("kualitas udara kosong");
        SharedPreferences.Editor e=prefs(ctx).edit()
            .putLong("airQualityAt",System.currentTimeMillis())
            .putFloat("pm25",cur.has("pm2_5")&&!cur.isNull("pm2_5")
                ?(float)cur.optDouble("pm2_5",-1):-1f)
            .putFloat("pm10",cur.has("pm10")&&!cur.isNull("pm10")
                ?(float)cur.optDouble("pm10",-1):-1f)
            .putInt("aqi",cur.has("us_aqi")&&!cur.isNull("us_aqi")
                ?cur.optInt("us_aqi",-1):-1)
            .putFloat("uvIndex",cur.has("uv_index")
                &&!cur.isNull("uv_index")
                ?(float)cur.optDouble("uv_index",-1):-1f);
        e.apply();
    }
    /** Cadangan bila Open-Meteo timeout/gagal: MET Norway Locationforecast
     *  2.0 compact (User-Agent wajib). Terbit/terbenam tetap hitungan lokal
     *  lintang/bujur karena MET compact tidak menyediakannya. */
    private static void fetchMetNorway(Context ctx)throws Exception{
        String u="https://api.met.no/weatherapi/locationforecast/2.0/compact?lat="
            +round2(lat(ctx))+"&lon="+round2(lon(ctx));
        JSONObject root=new JSONObject(httpGet(u,"LivingGeographicAmbience/4.0.29"));
        JSONArray ts=root.getJSONObject("properties").getJSONArray("timeseries");
        JSONObject first=ts.getJSONObject(0).getJSONObject("data");
        JSONObject details=first.getJSONObject("instant").getJSONObject("details");
        String symbol="";
        try{ symbol=first.getJSONObject("next_1_hours").getJSONObject("summary")
                .optString("symbol_code",""); }catch(Throwable ignored){}
        if(symbol.isEmpty())try{ symbol=first.getJSONObject("next_6_hours")
                .getJSONObject("summary").optString("symbol_code",""); }
            catch(Throwable ignored){}
        int hour=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        // v3.8.7 MET lewat saveWeather: field yang tidak diisi
        // MET direset sentinel (dulu angin/UV/visibilitas basi
        // Open-Meteo tampil sebagai data MET kini), angin asli
        // dari details (m/s -> km/jam), respons kosong = gagal
        // supaya fallback berikutnya jalan.
        if(symbol.isEmpty()||!details.has("air_temperature")
                ||details.isNull("air_temperature"))
            throw new IOException("MET Norway kosong");
        double windKmh=details.optDouble("wind_speed",0)*3.6;
        saveWeather(ctx,"MET Norway",metSymbolToWmo(symbol),
            details.optDouble("air_temperature",5),
            symbol.endsWith("_day")?1:(symbol.endsWith("_night")?0
                :(hour>=6&&hour<18?1:0)),
            (int)Math.round(details.optDouble("cloud_area_fraction",-1)),
            (int)Math.round(details.optDouble("relative_humidity",-1)),
            windKmh,details.optDouble("wind_from_direction",270),
            windKmh);
    }
    /** Simbol MET Norway -> kode WMO yang dipakai renderer. */
    static int metSymbolToWmo(String s){
        return LiveLogic.metSymbolToWmo(s); // v3.5.4 logika murni teruji
    }

    private interface ProviderCall{ boolean run()throws Exception; }
    /** Satu percobaan provider lewat circuit breaker-nya. */
    private static final ThreadLocal<Long> refreshStartMs=
        new ThreadLocal<>();
    static boolean budgetExceeded422(){
        Long t=refreshStartMs.get();
        return t!=null&&System.currentTimeMillis()-t>75_000L;
    }
    private static boolean tryProvider(Context ctx,String id,ProviderCall call){
        if(staleGeneration()||budgetExceeded422())return false;
        if(!DataProviders.breakerAllows(ctx,id))return false;
        long t0=System.currentTimeMillis();
        try{
            boolean ok=call.run();
            if(!staleGeneration()){
                DataProviders.recordHealth429(ctx,id,ok,
                    System.currentTimeMillis()-t0);
                if(ok)DataProviders.breakerSuccess(ctx,id);
            }
            return ok;
        }catch(Throwable t){
            if(!staleGeneration()){
                DataProviders.recordHealth429(ctx,id,false,
                    System.currentTimeMillis()-t0);
                DataProviders.breakerFailure(ctx,id);
            }
            return false;
        }
    }
    // ===== v3.5.9 adapter provider alternatif (Prompt 203) =====
    /** Gerbang provider ber-key: hanya jalan bila key/proxy pengguna
     *  terisi dan throttle TTL-nya lewat (hemat kuota free tier). */
    private static boolean keyProviderDue(Context ctx,String id,long ttlMs){
        if(!DataProviders.hasKey(ctx,id))return false;
        long now=System.currentTimeMillis();
        String k="try_"+id;
        if(!LiveLogic.throttleDue(prefs(ctx).getLong(k,0),now,ttlMs))
            return false; // v3.8.4: jam mundur tidak mengunci provider
        prefs(ctx).edit().putLong(k,now).apply();
        return true;
    }
    private static void saveWeather(Context ctx,String source,int code,double temp,
            int isDay,int cloud,int humidity,double wind,double windDir,double gust){
        prefs(ctx).edit().putInt("code",code).putFloat("temp",(float)temp)
            .putInt("isDay",isDay).putInt("cloudCover",cloud)
            .putInt("humidity",humidity).putFloat("windSpeed",(float)wind)
            .putFloat("windDir",(float)windDir).putFloat("windGust",(float)gust)
            .putString("weatherSource",source)
            // v3.8.4 audit: field yang tidak diisi provider ini
            // direset sentinel, bukan menampilkan data basi
            // Open-Meteo lama sebagai data kini.
            .putInt("cloudLow",-1).putInt("cloudMid",-1)
            .putInt("cloudHigh",-1).putFloat("visibilityKm",-1f)
            .putFloat("uvIndex",-1f).putInt("precipProb",-1)
            .putFloat("rainNextHour",0f)
            // v3.8.7 sentinel lengkap: dew/tekanan/AQI/PM/wind80/120
            // basi provider sebelumnya tidak tampil sebagai kini
            // (provider yang punya datanya menimpa sesudahnya)
            .putFloat("dewPoint",-99f).putFloat("pressureHpa",-1f)
            .putInt("aqi",-1).putFloat("pm25",-1f)
            .putFloat("pm10",-1f) // v4.0.23 dulu pm10 basi lolos
            .putFloat("pressureTrend3h",Float.NaN)
            .putInt("minutesSinceRainEnd",-1)
            .putFloat("tempMean406",Float.NaN)
            .putFloat("wind80",-1f).putFloat("wind120",-1f)
            .putLong("at",System.currentTimeMillis()).apply();
    }
    /** NOAA/NWS api.weather.gov (tanpa key, wilayah AS saja):
     *  points -> forecastHourly, User-Agent deskriptif wajib. */
    private static boolean fetchNoaa(Context ctx)throws Exception{
        String ua="LivingGeographicAmbience/3.5.9 (personal wallpaper)";
        String pt=String.format(Locale.US,
            "https://api.weather.gov/points/%.2f,%.2f",round2(lat(ctx)),round2(lon(ctx)));
        JSONObject props=new JSONObject(httpGet(pt,ua)).getJSONObject("properties");
        String hourly=props.optString("forecastHourly","");
        if(hourly.isEmpty())return false;
        JSONArray periods=new JSONObject(httpGet(hourly,ua))
            .getJSONObject("properties").getJSONArray("periods");
        if(periods.length()==0)return false;
        JSONObject p=periods.getJSONObject(0);
        if(!p.has("temperature")||p.isNull("temperature"))
            return false;
        double tempF=p.optDouble("temperature",50);
        String unit=p.optString("temperatureUnit","F");
        double temp="C".equals(unit)?tempF:(tempF-32)*5.0/9.0;
        double windMph=parseLeadingNumber(p.optString("windSpeed","0"));
        int hum=-1; double dew=-99;
        try{ hum=p.getJSONObject("relativeHumidity").optInt("value",-1); }catch(Throwable ignored){}
        try{ dew=p.getJSONObject("dewpoint").optDouble("value",-99); }catch(Throwable ignored){}
        int code=LiveLogic.noaaTextToWmo(p.optString("shortForecast",""));
        saveWeather(ctx,"NOAA/NWS",code,temp,p.optBoolean("isDaytime",true)?1:0,
            code==0?5:code==1?25:code==2?50:85,hum,windMph*1.60934,
            compassDeg(p.optString("windDirection","")),windMph*1.60934);
        if(dew>-90)prefs(ctx).edit().putFloat("dewPoint",(float)dew).apply();
        return true;
    }
    private static double parseLeadingNumber(String s){
        try{
            StringBuilder b=new StringBuilder();
            for(char ch:s.toCharArray()){
                if(Character.isDigit(ch)||ch=='.')b.append(ch);
                else if(b.length()>0)break;
            }
            return b.length()==0?0:Double.parseDouble(b.toString());
        }catch(Throwable e){ return 0; }
    }
    private static double compassDeg(String s){
        return LiveLogic.compassPointDeg(s);
    }
    /** Visual Crossing Timeline (key pengguna / proxy). */
    private static boolean fetchVisualCrossing(Context ctx)throws Exception{
        if(!keyProviderDue(ctx,"visualCrossing",DataProviders.TTL_KEY_WEATHER_TRY_MS))return false;
        String proxy=DataProviders.proxyUrl(ctx,"visualCrossing",lat(ctx),lon(ctx));
        String u=proxy!=null?proxy:String.format(Locale.US,
            "https://weather.visualcrossing.com/VisualCrossingWebServices/rest/services/timeline/%.2f,%.2f/today?unitGroup=metric&include=current,days&key=%s&contentType=json",
            round2(lat(ctx)),round2(lon(ctx)),
            DataProviders.enc(DataProviders.apiKey(ctx,"visualCrossing")));
        JSONObject root=new JSONObject(httpGet(u,"LivingGeographicAmbience/3.5.9"));
        JSONObject cur=root.getJSONObject("currentConditions");
        if(!cur.has("temp")||cur.isNull("temp"))
            throw new IOException("Visual Crossing kosong");
        int code=LiveLogic.visualCrossingIconToWmo(cur.optString("icon",""));
        saveWeather(ctx,"Visual Crossing",code,cur.optDouble("temp",5),
            cur.optDouble("solarradiation",0)>0?1:0,
            (int)Math.round(cur.optDouble("cloudcover",-1)),
            (int)Math.round(cur.optDouble("humidity",-1)),
            cur.optDouble("windspeed",0),cur.optDouble("winddir",270),
            cur.optDouble("windgust",0));
        SharedPreferences.Editor e=prefs(ctx).edit()
            .putFloat("dewPoint",(float)cur.optDouble("dew",-99))
            .putFloat("visibilityKm",(float)cur.optDouble("visibility",-1))
            .putFloat("pressureHpa",(float)cur.optDouble("pressure",-1));
        try{
            JSONObject day=root.getJSONArray("days").getJSONObject(0);
            int sr=parseClock(day.optString("sunrise",""));
            int ss=parseClock(day.optString("sunset",""));
            if(sr>=0)e.putInt("sunriseMin",sr);
            if(ss>=0)e.putInt("sunsetMin",ss);
            e.putFloat("moonPhaseProvider",(float)day.optDouble("moonphase",-1));
        }catch(Throwable ignored){}
        e.apply(); return true;
    }
    private static int parseClock(String hhmmss){
        try{ return Integer.parseInt(hhmmss.substring(0,2))*60
                +Integer.parseInt(hhmmss.substring(3,5)); }
        catch(Throwable e){ return -1; }
    }
    /** Tomorrow.io realtime (key pengguna / proxy); angin m/s -> km/jam. */
    private static boolean fetchTomorrow(Context ctx)throws Exception{
        if(!keyProviderDue(ctx,"tomorrow",DataProviders.TTL_KEY_WEATHER_TRY_MS))return false;
        String proxy=DataProviders.proxyUrl(ctx,"tomorrow",lat(ctx),lon(ctx));
        String u=proxy!=null?proxy:String.format(Locale.US,
            "https://api.tomorrow.io/v4/weather/realtime?location=%.2f,%.2f&units=metric&apikey=%s",
            round2(lat(ctx)),round2(lon(ctx)),
            DataProviders.enc(DataProviders.apiKey(ctx,"tomorrow")));
        JSONObject v=new JSONObject(httpGet(u,"LivingGeographicAmbience/3.5.9"))
            .getJSONObject("data").getJSONObject("values");
        if(!v.has("temperature")||v.isNull("temperature"))
            throw new IOException("Tomorrow.io kosong");
        int code=LiveLogic.tomorrowCodeToWmo(v.optInt("weatherCode",1001));
        int hour=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        saveWeather(ctx,"Tomorrow.io",code,v.optDouble("temperature",5),
            hour>=6&&hour<18?1:0,(int)Math.round(v.optDouble("cloudCover",-1)),
            (int)Math.round(v.optDouble("humidity",-1)),
            v.optDouble("windSpeed",0)*3.6,v.optDouble("windDirection",270),
            v.optDouble("windGust",0)*3.6);
        prefs(ctx).edit()
            .putFloat("dewPoint",(float)v.optDouble("dewPoint",-99))
            .putFloat("visibilityKm",(float)v.optDouble("visibility",-1))
            .putFloat("pressureHpa",(float)v.optDouble("pressureSurfaceLevel",-1))
            .putFloat("uvIndex",(float)v.optDouble("uvIndex",-1))
            .putInt("precipProb",(int)Math.round(v.optDouble("precipitationProbability",-1)))
            .apply();
        return true;
    }
    /** WeatherAPI.com forecast 1 hari (key pengguna / proxy):
     *  current + astro terbit/terbenam/bulan dalam satu panggilan. */
    private static boolean fetchWeatherApi(Context ctx)throws Exception{
        if(!keyProviderDue(ctx,"weatherApi",DataProviders.TTL_KEY_WEATHER_TRY_MS))return false;
        String proxy=DataProviders.proxyUrl(ctx,"weatherApi",lat(ctx),lon(ctx));
        String u=proxy!=null?proxy:String.format(Locale.US,
            "https://api.weatherapi.com/v1/forecast.json?key=%s&q=%.2f,%.2f&days=1&aqi=yes",
            DataProviders.enc(DataProviders.apiKey(ctx,"weatherApi")),
            round2(lat(ctx)),round2(lon(ctx)));
        JSONObject root=new JSONObject(httpGet(u,"LivingGeographicAmbience/3.5.9"));
        JSONObject cur=root.getJSONObject("current");
        if(!cur.has("temp_c")||cur.isNull("temp_c"))
            throw new IOException("WeatherAPI kosong");
        int code=LiveLogic.weatherApiCodeToWmo(
            cur.getJSONObject("condition").optInt("code",1006));
        saveWeather(ctx,"WeatherAPI.com",code,cur.optDouble("temp_c",5),
            cur.optInt("is_day",1),cur.optInt("cloud",-1),cur.optInt("humidity",-1),
            cur.optDouble("wind_kph",0),cur.optDouble("wind_degree",270),
            cur.optDouble("gust_kph",0));
        SharedPreferences.Editor e=prefs(ctx).edit()
            .putFloat("dewPoint",(float)cur.optDouble("dewpoint_c",-99))
            .putFloat("visibilityKm",(float)cur.optDouble("vis_km",-1))
            .putFloat("pressureHpa",(float)cur.optDouble("pressure_mb",-1))
            .putFloat("uvIndex",(float)cur.optDouble("uv",-1));
        try{
            JSONObject astro=root.getJSONObject("forecast")
                .getJSONArray("forecastday").getJSONObject(0)
                .getJSONObject("astro");
            int sr=parseAmPm(astro.optString("sunrise",""));
            int ss=parseAmPm(astro.optString("sunset",""));
            if(sr>=0)e.putInt("sunriseMin",sr);
            if(ss>=0)e.putInt("sunsetMin",ss);
            e.putString("moonPhaseProviderName",astro.optString("moon_phase",""));
        }catch(Throwable ignored){}
        e.apply(); return true;
    }
    private static int parseAmPm(String s){
        try{
            String[] f=s.trim().split("[: ]");
            int h=Integer.parseInt(f[0])%12, m=Integer.parseInt(f[1]);
            if(s.toUpperCase(Locale.ROOT).contains("PM"))h+=12;
            return h*60+m;
        }catch(Throwable e){ return -1; }
    }
    /** AccuWeather (key pengguna / proxy): geoposition -> current. */
    private static boolean fetchAccuWeather(Context ctx)throws Exception{
        if(!keyProviderDue(ctx,"accuWeather",DataProviders.TTL_KEY_WEATHER_TRY_MS))return false;
        String proxy=DataProviders.proxyUrl(ctx,"accuWeather",lat(ctx),lon(ctx));
        JSONObject cur;
        if(proxy!=null){
            cur=new JSONObject(httpGet(proxy,"LivingGeographicAmbience/3.5.9"));
        }else{
            String key=DataProviders.enc(DataProviders.apiKey(ctx,"accuWeather"));
            String locU=String.format(Locale.US,
                "https://dataservice.accuweather.com/locations/v1/cities/geoposition/search?apikey=%s&q=%.2f,%.2f",
                key,round2(lat(ctx)),round2(lon(ctx)));
            String locKey=new JSONObject(httpGet(locU,"LivingGeographicAmbience/3.5.9"))
                .optString("Key","");
            if(locKey.isEmpty())return false;
            JSONArray arr=new JSONArray(httpGet(
                "https://dataservice.accuweather.com/currentconditions/v1/"
                +DataProviders.enc(locKey)+"?apikey="+key+"&details=true",
                "LivingGeographicAmbience/3.5.9"));
            if(arr.length()==0)return false;
            cur=arr.getJSONObject(0);
        }
        // v4.0.22 respons kosong/sebagian (proxy mengembalikan
        // {}) bukan sukses: dulu menulis temp 5/code cerah
        // sebagai data kini dan memblokir fallback.
        if(!cur.has("WeatherIcon")||cur.isNull("WeatherIcon")
                ||!cur.has("Temperature")
                ||cur.optJSONObject("Temperature")==null
                ||cur.optJSONObject("Temperature")
                    .optJSONObject("Metric")==null
                ||!cur.optJSONObject("Temperature")
                    .optJSONObject("Metric").has("Value"))
            throw new IOException("AccuWeather kosong");
        int code=LiveLogic.accuWeatherIconToWmo(cur.optInt("WeatherIcon",7));
        double temp=5,wind=0,windDir=270,gust=0,pressure=-1,vis=-1;
        int hum=-1;
        try{ temp=cur.getJSONObject("Temperature").getJSONObject("Metric").optDouble("Value",5); }catch(Throwable ignored){}
        try{ JSONObject w=cur.getJSONObject("Wind");
             wind=w.getJSONObject("Speed").getJSONObject("Metric").optDouble("Value",0);
             windDir=w.getJSONObject("Direction").optDouble("Degrees",270); }catch(Throwable ignored){}
        try{ gust=cur.getJSONObject("WindGust").getJSONObject("Speed")
                .getJSONObject("Metric").optDouble("Value",0); }catch(Throwable ignored){}
        try{ pressure=cur.getJSONObject("Pressure").getJSONObject("Metric").optDouble("Value",-1); }catch(Throwable ignored){}
        try{ vis=cur.getJSONObject("Visibility").getJSONObject("Metric").optDouble("Value",-1); }catch(Throwable ignored){}
        hum=cur.optInt("RelativeHumidity",-1);
        saveWeather(ctx,"AccuWeather",code,temp,cur.optBoolean("IsDayTime",true)?1:0,
            code==0?5:code==1?25:code==3?85:55,hum,wind,windDir,gust);
        prefs(ctx).edit().putFloat("pressureHpa",(float)pressure)
            .putFloat("visibilityKm",(float)vis).apply();
        return true;
    }
    /** ISS wheretheiss.at (tanpa key, TTL 5 mnt): posisi sub-satelit
     *  untuk panel alt/az AstroOffline. */
    private static void fetchIss(Context ctx)throws Exception{
        long now=System.currentTimeMillis();
        if(LiveLogic.ttlFresh(prefs(ctx).getLong("issTryAt",0),now,
                DataProviders.TTL_ISS_MS))return;
        prefs(ctx).edit().putLong("issTryAt",now).apply();
        // v4.0.23 satelit selain ISS: Tiangong 48274 +
        // Hubble 20580 dari endpoint yang sama, dibedakan
        // bentuknya di renderer. Gagal satu tidak menggagalkan
        // yang lain; tanpa data segar tidak digambar.
        int[] ids={25544,48274,20580};
        Exception last=null; boolean any=false;
        for(int id:ids){
            try{
                JSONObject o=new JSONObject(httpGet(
                    "https://api.wheretheiss.at/v1/satellites/"+id,
                    "LivingGeographicAmbience/3.5.9"));
                double la=o.optDouble("latitude",999),
                    lo=o.optDouble("longitude",999);
                double alt=o.optDouble("altitude",0),
                    vel=o.optDouble("velocity",0);
                if(!Double.isFinite(la)||!Double.isFinite(lo)
                        ||!Double.isFinite(alt)||!Double.isFinite(vel)
                        ||la<-90||la>90||lo<-180||lo>180
                        ||alt<300||alt>700
                        ||vel<20000||vel>32000)continue;
                // v4.0.23 audit: waktu fix dari API (timestamp
                // epoch detik), bukan waktu fetch; heading
                // orbit dari fix sebelumnya supaya dead
                // reckoning tidak selalu ke timur.
                long fixMs=now;
                long tsSec=o.optLong("timestamp",0);
                if(tsSec>0&&tsSec*1000L<=now+5*60_000L
                        &&tsSec*1000L>now-3600_000L)
                    fixMs=tsSec*1000L;
                SharedPreferences pp=prefs(ctx);
                double heading=pp.getFloat("sat"+id+"Heading",90f);
                long prevAt=pp.getLong("sat"+id+"At",0);
                if(prevAt>0&&fixMs>prevAt
                        &&fixMs-prevAt<=30*60_000L)
                    heading=LiveLogic.satelliteHeadingDeg(
                        pp.getFloat("sat"+id+"Lat",0),
                        pp.getFloat("sat"+id+"Lon",0),
                        la,lo,heading);
                SharedPreferences.Editor e=prefs(ctx).edit()
                    .putFloat("sat"+id+"Lat",(float)la)
                    .putFloat("sat"+id+"Lon",(float)lo)
                    .putFloat("sat"+id+"AltKm",(float)alt)
                    .putFloat("sat"+id+"VelKmh",(float)vel)
                    .putFloat("sat"+id+"Heading",(float)heading)
                    .putLong("sat"+id+"At",fixMs);
                if(id==25544)e.putFloat("issLat",(float)la)
                    .putFloat("issLon",(float)lo)
                    .putFloat("issAltKm",(float)alt)
                    .putFloat("issVelKmh",(float)vel)
                    .putFloat("issHeading",(float)heading)
                    .putString("issVisibility",
                        o.optString("visibility",""))
                    .putLong("issAt",fixMs);
                e.apply(); any=true;
            }catch(Exception ex){ last=ex; }
        }
        if(!any&&last!=null)throw last;
    }
    /** Alt/az satelit live per NORAD id (null bila basi). */
    public static double[] satelliteAltAz(Context ctx,int noradId){
        SharedPreferences p=prefs(ctx);
        long at=p.getLong("sat"+noradId+"At",0);
        long nowMs=System.currentTimeMillis();
        // v4.0.23 audit: timestamp masa depan jauh (jam
        // mundur) dulu tampil segar selamanya; visual hanya
        // fix <=10 mnt (ekstrapolasi lebih lama meleset jauh).
        if(at<=0||nowMs-at>10*60000L||at-nowMs>5*60000L)
            return null;
        double ageSec=Math.max(0,(nowMs-at)/1000.0);
        double[] dr=LiveLogic.deadReckon(
            p.getFloat("sat"+noradId+"Lat",0),
            p.getFloat("sat"+noradId+"Lon",0),
            p.getFloat("sat"+noradId+"Heading",90f),
            p.getFloat("sat"+noradId+"VelKmh",0),
            Math.min(ageSec,600));
        // pengamat = langit scene (Seoul/Tokyo/lokasi asli),
        // sama seperti pesawat radar per negara lanskap
        String fc=countryKey(ctx);
        return AstroOffline.satelliteAltAz(
            LiveLogic.sceneLat(fc,lat(ctx)),
            LiveLogic.sceneLon(fc,lon(ctx)),
            dr[0],dr[1],p.getFloat("sat"+noradId+"AltKm",0));
    }
    /** Alt/az ISS live untuk renderer (null bila data basi). */
    public static double[] issAltAz(Context ctx){
        return satelliteAltAz(ctx,25544);
    }
    public static String issPanelLine(Context ctx){
        SharedPreferences p=prefs(ctx);
        long at=p.getLong("issAt",0);
        long nowMs=System.currentTimeMillis();
        // v3.8.7 panel tidak mengekstrapolasi ISS berjam-jam
        if(at<=0||nowMs-at>15*60000L||at-nowMs>5*60000L)
            return null;
        // dead reckoning searah heading orbit dari dua fix
        double ageSec=Math.max(0,(nowMs-at)/1000.0);
        double[] dr=LiveLogic.deadReckon(p.getFloat("issLat",0),
            p.getFloat("issLon",0),
            p.getFloat("issHeading",90f),
            p.getFloat("issVelKmh",0),
            Math.min(ageSec,600));
        return AstroOffline.issLabel(lat(ctx),lon(ctx),
            dr[0],dr[1],p.getFloat("issAltKm",0),p.getFloat("issVelKmh",0))
            +" \u00b7 "+p.getString("issVisibility","")
            +" \u00b7 "+LiveLogic.ageLabel(at,System.currentTimeMillis());
    }
    /** AirLabs flights bbox (key pengguna / proxy). */
    private static void fetchFlightAirLabs(Context ctx)throws Exception{
        if(!keyProviderDue(ctx,"airLabs",DataProviders.TTL_KEY_FLIGHT_TRY_MS))return;
        String fc=countryKey(ctx);
        double la="KR".equals(fc)?37.57:"JP".equals(fc)?35.68:round2(lat(ctx));
        double lo="KR".equals(fc)?126.98:"JP".equals(fc)?139.65:round2(lon(ctx));
        String proxy=DataProviders.proxyUrl(ctx,"airLabs",la,lo);
        String u=proxy!=null?proxy:String.format(Locale.US,
            "https://airlabs.co/api/v9/flights?bbox=%.2f,%.2f,%.2f,%.2f&_fields=flight_iata,flight_icao,lat,lng,alt,dir&api_key=%s",
            la-0.38,lo-0.38,la+0.38,lo+0.38,
            DataProviders.enc(DataProviders.apiKey(ctx,"airLabs")));
        JSONArray arr=new JSONObject(httpGet(u,"LivingGeographicAmbience/3.5.9"))
            .optJSONArray("response");
        saveNearestFlight(ctx,fc,la,lo,arr,"flight_icao","flight_iata",
            "lat","lng","alt","dir","AirLabs");
    }
    /** AviationStack flights live (key pengguna / proxy; free tier
     *  HTTP saja mungkin ditolak Android cleartext = diam, cache
     *  tetap dipakai; proxy https menyelesaikan ini). */
    private static void fetchFlightAviationStack(Context ctx)throws Exception{
        if(!keyProviderDue(ctx,"aviationStack",DataProviders.TTL_KEY_FLIGHT_TRY_MS))return;
        String fc=countryKey(ctx);
        double la="KR".equals(fc)?37.57:"JP".equals(fc)?35.68:round2(lat(ctx));
        double lo="KR".equals(fc)?126.98:"JP".equals(fc)?139.65:round2(lon(ctx));
        String proxy=DataProviders.proxyUrl(ctx,"aviationStack",la,lo);
        String u=proxy!=null?proxy:
            "https://api.aviationstack.com/v1/flights?access_key="
            +DataProviders.enc(DataProviders.apiKey(ctx,"aviationStack"))
            +"&flight_status=active&limit=100";
        JSONArray arr=new JSONObject(httpGet(u,"LivingGeographicAmbience/3.5.9"))
            .optJSONArray("data");
        if(arr==null)return;
        String bestCall=""; float bestHeading=90f,bestAlt=10000f;
        double bestDist=Double.MAX_VALUE;
        for(int i=0;i<arr.length();i++){
            JSONObject f=arr.optJSONObject(i); if(f==null)continue;
            JSONObject live=f.optJSONObject("live"); if(live==null)continue;
            if(live.optBoolean("is_ground",true))continue;
            String call="";
            try{ call=f.getJSONObject("flight").optString("icao",""); }catch(Throwable ignored){}
            if(call.isEmpty())try{ call=f.getJSONObject("flight").optString("iata",""); }catch(Throwable ignored){}
            double fLat=live.optDouble("latitude",Double.NaN);
            double fLon=live.optDouble("longitude",Double.NaN);
            double alt=live.optDouble("altitude",-1);
            if(call.isEmpty()||!(alt>1500&&alt<=20000)||Double.isNaN(fLat)||Double.isNaN(fLon))continue;
            double dx=(fLon-lo)*Math.cos(Math.toRadians(la)),dy=fLat-la;
            double dist=dx*dx+dy*dy;
            if(dist<0.38*0.38&&dist<bestDist){
                bestDist=dist;bestCall=call;
                bestHeading=(float)LiveLogic.sanitizeWindDir(live.optDouble("direction",90));bestAlt=(float)alt;
            }
        }
        if(bestCall.isEmpty())return;
        // v4.0.22 provider satu pesawat: flight2 lama dari
        // provider lain dibersihkan, bukan tampil basi
        // berdampingan pesawat baru ini.
        prefs(ctx).edit().putString("flightCallsign",cleanCallsign(bestCall))
            .putFloat("flightHeading",bestHeading).putFloat("flightAltitude",bestAlt)
            .putString("flight2Callsign","").putString("flight3Callsign","")
            // tipe/kategori provider sebelumnya jangan menempel
            .putString("flightType","").putString("flightCategory","")
            .putBoolean("flightMilitary",false)
            .putString("flight2Type","").putString("flight2Category","")
            .putBoolean("flight2Military",false)
            .putString("flight3Type","").putString("flight3Category","")
            .putBoolean("flight3Military",false)
            .putString("flightCountry",fc).putString("flightSource","AviationStack")
            .putLong("flightAt",System.currentTimeMillis()).apply();
    }
    private static void saveNearestFlight(Context ctx,String fc,double la,double lo,
            JSONArray arr,String callKey,String callKey2,String latKey,String lonKey,
            String altKey,String dirKey,String source){
        if(arr==null)return;
        String bestCall=""; float bestHeading=90f,bestAlt=10000f;
        double bestDist=Double.MAX_VALUE;
        for(int i=0;i<arr.length();i++){
            JSONObject a=arr.optJSONObject(i); if(a==null)continue;
            String call=a.optString(callKey,"").trim();
            if(call.isEmpty())call=a.optString(callKey2,"").trim();
            double fLat=a.optDouble(latKey,Double.NaN);
            double fLon=a.optDouble(lonKey,Double.NaN);
            double alt=a.optDouble(altKey,-1);
            if(call.isEmpty()||!(alt>1500&&alt<=20000)||Double.isNaN(fLat)||Double.isNaN(fLon))continue;
            double dx=(fLon-lo)*Math.cos(Math.toRadians(la)),dy=fLat-la;
            double dist=dx*dx+dy*dy;
            if(dist<bestDist){
                bestDist=dist;bestCall=call;
                bestHeading=(float)LiveLogic.sanitizeWindDir(a.optDouble(dirKey,90));bestAlt=(float)alt;
            }
        }
        if(bestCall.isEmpty())return;
        prefs(ctx).edit().putString("flightCallsign",cleanCallsign(bestCall))
            .putFloat("flightHeading",bestHeading).putFloat("flightAltitude",bestAlt)
            .putString("flight2Callsign","").putString("flight3Callsign","")
            .putString("flightType","").putString("flightCategory","")
            .putBoolean("flightMilitary",false)
            .putString("flight2Type","").putString("flight2Category","")
            .putBoolean("flight2Military",false)
            .putString("flight3Type","").putString("flight3Category","")
            .putBoolean("flight3Military",false)
            .putString("flightCountry",fc).putString("flightSource",source)
            .putLong("flightAt",System.currentTimeMillis()).apply();
    }
    /** "2026-12-17T10:15" -> menit epoch kasar (untuk selisih saja). */
    private static long parseIsoMin(String iso){
        try{
            int y=Integer.parseInt(iso.substring(0,4));
            int mo=Integer.parseInt(iso.substring(5,7));
            int da=Integer.parseInt(iso.substring(8,10));
            int hh=Integer.parseInt(iso.substring(11,13));
            int mm=Integer.parseInt(iso.substring(14,16));
            java.util.Calendar c=java.util.Calendar.getInstance();
            c.set(y,mo-1,da,hh,mm,0); c.set(java.util.Calendar.MILLISECOND,0);
            return c.getTimeInMillis()/60000L;
        }catch(Throwable t){ return 0; }
    }
    private static int parseMin(String iso){ // 2026-12-16T07:15 waktu setempat
        try{
            int t=iso.indexOf('T'); if(t<0)return -1;
            String hm=iso.substring(t+1);
            int m=Integer.parseInt(hm.substring(0,2))*60
                +Integer.parseInt(hm.substring(3,5));
            return (m<0||m>=1440)?-1:m;
        }catch(Throwable e){ return -1; }
    }
}
