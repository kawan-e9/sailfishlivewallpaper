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
    public static final double DEF_LAT=36.9685, DEF_LON=127.5417;
    private static SharedPreferences prefs(Context c){
        return c.getSharedPreferences("sailfish_wallpaper",Context.MODE_PRIVATE); }
    public static double lat(Context c){ return prefs(c).getFloat("lat",(float)DEF_LAT); }
    public static double lon(Context c){ return prefs(c).getFloat("lon",(float)DEF_LON); }
    public static boolean hasFix(Context c){ return prefs(c).getBoolean("hasFix",false); }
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
        return v==null||v.isEmpty()?null:v; }
    public static void setLockedLandscape(Context c,String key){
        prefs(c).edit().putString("lockedLandscape",key==null?"":key).apply(); }
    /** Kunci lanskap yang dipakai wallpaper: kunci manual bila ada,
     *  selain itu deteksi lokasi asli. */
    public static String countryKey(Context c){
        String lock=lockedLandscape(c);
        return lock!=null?lock:detectedCountryKey(c); }
    /** Deteksi lanskap khas setempat (v1.8). Kode negara geocoder didahulukan,
     *  cadangan kotak lintang/bujur. Indonesia dibedakan per wilayah Jawa
     *  yang diminta pengguna; wilayah lain lanskap gunung berapi + kelapa. */
    public static String detectedCountryKey(Context c){
        String code=countryCode(c), admin=(adminArea(c)+" "+place(c)).toLowerCase(Locale.ROOT);
        double la=lat(c), lo=lon(c);
        // 1) Geocoder didahulukan (hybrid geo-resolver spesifikasi v1.9)
        if(!code.isEmpty()&&!code.equals("ID"))return code;
        if(code.equals("ID"))return indonesiaKey(admin,la,lo);
        // 2) Fallback bounding box persis tabel spesifikasi bila geocoder offline
        if(la>=33.10&&la<=38.62&&lo>=124.60&&lo<=131.87)return "KR";
        if(la>=1.15&&la<=1.48&&lo>=103.60&&lo<=104.05)return "SG";
        if(la>=22.15&&la<=22.56&&lo>=113.83&&lo<=114.44)return "HK";
        if(la>=21.89&&la<=25.30&&lo>=120.03&&lo<=122.01)return "TW";
        String idk=indonesiaKey(admin,la,lo);
        if(idk!=null&&!idk.equals("ID"))return idk;
        // Kotak ID umum tumpang tindih MY/PH/TH selatan: negara spesifik
        // didahulukan agar Kuala Lumpur/Manila tidak terbaca Indonesia.
        if(la>=10.40&&la<=14.69&&lo>=102.33&&lo<=107.63)return "KH";
        if(la>=8.40&&la<=23.39&&lo>=102.14&&lo<=109.46)return "VN";
        if(la>=5.61&&la<=20.46&&lo>=97.34&&lo<=105.64)return "TH";
        if(la>=0.85&&la<=7.36&&lo>=99.64&&lo<=119.27)return "MY";
        if(la>=4.58&&la<=21.12&&lo>=116.92&&lo<=126.60)return "PH";
        if(idk!=null)return idk;
        if(la>=24.04&&la<=45.55&&lo>=122.93&&lo<=153.98)return "JP";
        if(la>=18.15&&la<=53.56&&lo>=73.50&&lo<=134.77)return "CN";
        return "OTHER";
    }
    /** Wilayah Indonesia: nama provinsi geocoder, lalu bounding box spec.
     *  DIY dipisah dari Jateng (Tugu Yogyakarta) atas permintaan pengguna. */
    private static String indonesiaKey(String admin,double la,double lo){
        if(admin.contains("jakarta"))return "ID-JKT";
        if(admin.contains("yogyakarta")||admin.contains("jogja"))return "ID-YGY";
        if(admin.contains("jawa barat")||admin.contains("west java")||admin.contains("bandung")
                ||admin.contains("bogor")||admin.contains("banten"))return "ID-JBR";
        if(admin.contains("jawa timur")||admin.contains("east java")||admin.contains("surabaya")
                ||admin.contains("malang")||admin.contains("probolinggo"))return "ID-JTM";
        if(admin.contains("jawa tengah")||admin.contains("central java")||admin.contains("semarang")
                ||admin.contains("surakarta")||admin.contains("magelang"))return "ID-JTG";
        if(la>=-6.38&&la<=-6.08&&lo>=106.68&&lo<=106.98)return "ID-JKT";   // DKI Jakarta
        if(la>=-7.82&&la<=-5.91&&lo>=106.37&&lo<=108.84)return "ID-JBR";   // Jawa Barat
        if(la>=-8.22&&la<=-7.45&&lo>=110.00&&lo<=110.95)return "ID-YGY";   // DIY (di dalam kotak Jateng&DIY)
        if(la>=-8.22&&la<=-6.40&&lo>=108.55&&lo<=111.65)return "ID-JTG";   // Jateng & DIY
        if(la>=-8.78&&la<=-6.85&&lo>=111.00&&lo<=114.65)return "ID-JTM";   // Jawa Timur
        if(la>=-11.00&&la<=6.08&&lo>=95.01&&lo<=141.02)return "ID";
        return null;
    }
    public static String landscapeLabel(String key){
        switch(key){
            case "KR": return "Hanok & Namsan Korea";
            case "JP": return "Torii & Fuji Jepang";
            case "ID-JTG": return "Borobudur Jawa Tengah";
            case "ID-JKT": return "Monas Jakarta";
            case "ID-JBR": return "Gedung Sate Jawa Barat";
            case "ID-YGY": return "Tugu Yogyakarta";
            case "ID-JTM": return "Bromo Jawa Timur";
            case "ID": return "Gunung & kelapa Indonesia";
            case "SG": return "Marina Bay Singapura";
            case "VN": return "Ha Long Vietnam";
            case "KH": return "Angkor Kamboja";
            case "TH": return "Wat Arun Thailand";
            case "MY": return "Petronas Malaysia";
            case "HK": return "Skyline Hong Kong";
            case "CN": return "Tembok Besar China";
            case "TW": return "Taipei 101 Taiwan";
            case "PH": return "Mayon Filipina";
            default: return "Mercusuar Sailfish";
        }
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
    public static String mode(Context c){ return prefs(c).getString("mode","auto"); }
    public static void setMode(Context c,String m){ prefs(c).edit().putString("mode",m).apply(); }
    public static boolean hasLocationPermission(Context c){
        return c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED
            || c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED; }

    /** Musim menurut lintang & bulan setempat. Tropis: hujan/kemarau (perkiraan). */
    public static String seasonKey(double lat,int month){ // month 1-12
        if(Math.abs(lat)<=23.5){
            // tropis belahan utara: hujan ~Nov-Apr; selatan kebalikannya
            boolean rainy = lat>=0 ? (month>=11||month<=4) : (month>=5&&month<=10);
            return rainy?"rainy":"dry";
        }
        int m = lat<0 ? ((month+5)%12)+1 : month; // belahan selatan digeser 6 bulan
        if(m>=3&&m<=5)return "spring";
        if(m>=6&&m<=8)return "summer";
        if(m>=9&&m<=11)return "autumn";
        return "winter";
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

    private static void saveLocation(Context ctx,Location loc){
        if(loc==null)return;
        double oldLat=lat(ctx), oldLon=lon(ctx);
        boolean moved=Math.abs(loc.getLatitude()-oldLat)>0.18||Math.abs(loc.getLongitude()-oldLon)>0.18;
        SharedPreferences.Editor e=prefs(ctx).edit()
            .putFloat("lat",(float)loc.getLatitude())
            .putFloat("lon",(float)loc.getLongitude())
            .putBoolean("hasFix",true)
            .putLong("locAt",System.currentTimeMillis());
        if(moved)e.putLong("at",0); // pindah negara/kota: cuaca wajib dimuat ulang
        e.apply();
        // nama tempat & negara setempat (geocoder, di latar)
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
                    prefs(ctx).edit().putString("place",city)
                        .putString("country",a.getCountryName()==null?"":a.getCountryName())
                        .putString("countryCode",a.getCountryCode()==null?"":a.getCountryCode())
                        .putString("adminArea",a.getAdminArea()==null?"":a.getAdminArea())
                        .apply();
                }
            }catch(Throwable ignored){}
        }).start();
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
                    if(l!=null&&(best==null||l.getTime()>best.getTime()))best=l;
                }catch(Throwable ignored){}
            }
            if(best!=null)saveLocation(ctx,best);
            long lastTry=prefs(ctx).getLong("locTryAt",0);
            boolean stale=(best==null||System.currentTimeMillis()-best.getTime()>15*60*1000L)
                &&System.currentTimeMillis()-lastTry>10*60*1000L;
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
    public static boolean flightFresh(Context c){
        return !flightCallsign(c).isEmpty()
            &&System.currentTimeMillis()-flightAt(c)<12*60*1000L; }

    public static void refreshAsync(final Context ctx,final Runnable done){
        updateLocationAsync(ctx,()->{
            long now=System.currentTimeMillis();
            // live seperti Bus Radar: cuaca segar sendiri tiap 10 menit,
            // radar pesawat tiap 5 menit, tanpa refresh manual
            boolean weatherDue=now-prefs(ctx).getLong("at",0)>=10*60*1000L
                &&now-prefs(ctx).getLong("weatherTryAt",0)>=15*60*1000L;
            boolean flightDue=now-prefs(ctx).getLong("flightTryAt",0)>=5*60*1000L;
            if(!weatherDue&&!flightDue){ if(done!=null)done.run(); return; }
            new Thread(()->{
                if(weatherDue){
                    boolean ok=false;
                    try{ ok=fetchOpenMeteo(ctx); }catch(Throwable ignored){}
                    if(!ok){ try{ fetchMetNorway(ctx); ok=true; }catch(Throwable ignored){} }
                    // Offline/gagal: data tersimpan tetap dipakai (tahap 2.5),
                    // coba lagi paling cepat 15 menit agar tidak spam jaringan.
                    if(!ok)prefs(ctx).edit().putLong("weatherTryAt",
                        System.currentTimeMillis()).apply();
                }
                if(flightDue){ try{ fetchFlight(ctx); }catch(Throwable ignored){} }
                if(done!=null)done.run();
            }).start();
        });
    }
    /** OpenSky Network states/all dalam kotak ±0,38° (~40 km) dari lokasi.
     *  Koordinat kotak dibulatkan 2 desimal. Ambil pesawat mengudara
     *  terdekat (>1.500 m, ada callsign); gagal/429 = diam + jeda panjang,
     *  wallpaper tetap jalan. Tanpa API key. */
    private static void fetchFlight(Context ctx)throws Exception{
        prefs(ctx).edit().putLong("flightTryAt",System.currentTimeMillis()).apply();
        double la=lat(ctx), lo=lon(ctx), d=0.38;
        String u=String.format(Locale.US,
            "https://opensky-network.org/api/states/all?lamin=%.2f&lomin=%.2f&lamax=%.2f&lomax=%.2f",
            la-d,lo-d,la+d,lo+d);
        String body;
        try{ body=httpGet(u,"ScenicAmbientWallpaper/2.2"); }
        catch(IOException e){
            if(e.getMessage()!=null&&e.getMessage().contains("429"))
                prefs(ctx).edit().putLong("flightTryAt",
                    System.currentTimeMillis()+25*60*1000L).apply();
            throw e;
        }
        JSONArray states=new JSONObject(body).optJSONArray("states");
        String bestCall=""; float bestHeading=90f, bestAlt=10000f;
        double bestDist=Double.MAX_VALUE;
        if(states!=null)for(int i=0;i<states.length();i++){
            JSONArray s=states.optJSONArray(i); if(s==null)continue;
            String call=s.optString(1,"").trim();
            double fLon=s.optDouble(5,Double.NaN), fLat=s.optDouble(6,Double.NaN);
            double alt=s.optDouble(7,-1);
            if(alt<0)alt=s.optDouble(13,-1); // geo_altitude cadangan
            boolean onGround=s.optBoolean(8,true);
            if(onGround||call.isEmpty()||alt<=1500
                    ||Double.isNaN(fLat)||Double.isNaN(fLon))continue;
            double dx=(fLon-lo)*Math.cos(Math.toRadians(la)), dy=fLat-la;
            double dist=dx*dx+dy*dy;
            if(dist<bestDist){
                bestDist=dist; bestCall=call;
                bestHeading=(float)s.optDouble(10,90);
                bestAlt=(float)alt;
            }
        }
        prefs(ctx).edit()
            .putString("flightCallsign",bestCall)
            .putFloat("flightHeading",bestHeading)
            .putFloat("flightAltitude",bestAlt)
            .putLong("flightAt",System.currentTimeMillis())
            .apply();
    }
    private static String httpGet(String u,String userAgent)throws Exception{
        HttpURLConnection con=(HttpURLConnection)new URL(u).openConnection();
        con.setConnectTimeout(8000); con.setReadTimeout(8000);
        if(userAgent!=null)con.setRequestProperty("User-Agent",userAgent);
        if(con.getResponseCode()<200||con.getResponseCode()>=300)
            throw new IOException("HTTP "+con.getResponseCode());
        StringBuilder sb=new StringBuilder();
        try(BufferedReader r=new BufferedReader(new InputStreamReader(
                con.getInputStream(),StandardCharsets.UTF_8))){
            String line; while((line=r.readLine())!=null)sb.append(line);
        }
        return sb.toString();
    }
    /** Utama: Open-Meteo (tanpa API key) incl. cloud_cover + terbit/terbenam
     *  setempat persis endpoint spesifikasi. */
    private static boolean fetchOpenMeteo(Context ctx)throws Exception{
        String u="https://api.open-meteo.com/v1/forecast?latitude="+lat(ctx)
            +"&longitude="+lon(ctx)
            +"&current=temperature_2m,weather_code,is_day,cloud_cover"
            +"&daily=sunrise,sunset&forecast_days=1&timezone=auto";
        JSONObject root=new JSONObject(httpGet(u,null));
        JSONObject cur=root.getJSONObject("current");
        SharedPreferences.Editor e=prefs(ctx).edit()
            .putInt("code",cur.optInt("weather_code",3))
            .putFloat("temp",(float)cur.optDouble("temperature_2m",5))
            .putInt("isDay",cur.optInt("is_day",1))
            .putInt("cloudCover",cur.optInt("cloud_cover",-1))
            .putString("weatherSource","Open-Meteo")
            .putLong("at",System.currentTimeMillis());
        try{
            JSONObject daily=root.getJSONObject("daily");
            e.putInt("sunriseMin",parseMin(daily.getJSONArray("sunrise").getString(0)));
            e.putInt("sunsetMin",parseMin(daily.getJSONArray("sunset").getString(0)));
        }catch(Throwable ignored){}
        e.apply();
        return true;
    }
    /** Cadangan bila Open-Meteo timeout/gagal: MET Norway Locationforecast
     *  2.0 compact (User-Agent wajib). Terbit/terbenam tetap hitungan lokal
     *  lintang/bujur karena MET compact tidak menyediakannya. */
    private static void fetchMetNorway(Context ctx)throws Exception{
        String u="https://api.met.no/weatherapi/locationforecast/2.0/compact?lat="
            +lat(ctx)+"&lon="+lon(ctx);
        JSONObject root=new JSONObject(httpGet(u,"ScenicWallpaperApp/1.0"));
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
        prefs(ctx).edit()
            .putInt("code",metSymbolToWmo(symbol))
            .putFloat("temp",(float)details.optDouble("air_temperature",5))
            .putInt("cloudCover",(int)Math.round(details.optDouble("cloud_area_fraction",-1)))
            .putInt("isDay",symbol.endsWith("_day")?1:(symbol.endsWith("_night")?0:(hour>=6&&hour<18?1:0)))
            .putString("weatherSource","MET Norway")
            .putLong("at",System.currentTimeMillis())
            .apply();
    }
    /** Simbol MET Norway -> kode WMO yang dipakai renderer. */
    static int metSymbolToWmo(String s){
        if(s==null)return 3;
        String b=s.replace("_day","").replace("_night","").replace("_polartwilight","");
        if(b.equals("clearsky"))return 0;
        if(b.equals("fair"))return 1;
        if(b.equals("partlycloudy"))return 2;
        if(b.equals("cloudy"))return 3;
        if(b.equals("fog"))return 45;
        if(b.contains("thunder"))return 95;
        if(b.contains("snow"))return b.contains("heavy")?75:73;
        if(b.contains("sleet"))return 71;
        if(b.contains("drizzle"))return 53;
        if(b.contains("rain"))return b.contains("heavy")?82:(b.contains("light")?61:63);
        return 3;
    }
    private static int parseMin(String iso){ // 2026-12-16T07:15 waktu setempat
        int t=iso.indexOf('T'); if(t<0)return -1;
        String hm=iso.substring(t+1);
        return Integer.parseInt(hm.substring(0,2))*60+Integer.parseInt(hm.substring(3,5));
    }
}
