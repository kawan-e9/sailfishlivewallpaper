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
        return ("KR".equals(v)||"JP".equals(v)||"OTHER".equals(v))?v:null; }
    public static void setLockedLandscape(Context c,String key){
        prefs(c).edit().putString("lockedLandscape",key==null?"":key).apply();
        LiveEngine.backupSettings(c); }
    /** Kunci lanskap yang dipakai wallpaper: kunci manual bila ada,
     *  selain itu deteksi lokasi asli. */
    public static String countryKey(Context c){
        String lock=lockedLandscape(c);
        return lock!=null?lock:detectedCountryKey(c); }
    /** Deteksi lanskap khas setempat (v1.8). Kode negara geocoder didahulukan,
     *  cadangan kotak lintang/bujur. Indonesia dibedakan per wilayah Jawa
     *  yang diminta pengguna; wilayah lain lanskap gunung berapi + kelapa. */
    public static String detectedCountryKey(Context c){
        String code=countryCode(c);
        double la=lat(c), lo=lon(c);
        if("KR".equals(code)||"JP".equals(code))return code;
        if(!code.isEmpty())return "OTHER";
        if(la>=33.10&&la<=38.62&&lo>=124.60&&lo<=131.87)return "KR";
        if(la>=24.04&&la<=45.55&&lo>=122.93&&lo<=153.98)return "JP";
        return "OTHER";
    }
    public static String landscapeLabel(String key){
        if("KR".equals(key))return "Namsan Korea";
        if("JP".equals(key))return "Torii & Fuji Jepang";
        return "Mercusuar Sailfish";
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
    public static int aqi(Context c){ return prefs(c).getInt("aqi",-1); }
    /** v3.4.6 AQI Seoul khusus untuk warna lampu Namsan Tower. */
    public static int seoulAqi(Context c){ return prefs(c).getInt("seoulAqi",-1); }
    public static double pm25(Context c){ return prefs(c).getFloat("pm25",-1f); }
    public static double rainNextHour(Context c){ return prefs(c).getFloat("rainNextHour",0f); } // mm
    /** v3.4.3 kasagumo: target alpha awan topi Fuji dari riwayat hujan
     *  per jam (0..1) + kelembapan terakhir (%). */
    public static float kasagumoAlpha(Context c){ return prefs(c).getFloat("kasagumoAlpha",0f); }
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
        if(moved){ e.putLong("at",0); e.putLong("weatherTryAt",0); } // pindah: cuaca wajib dimuat ulang
        e.apply();
        // Geocoder hanya bila pindah cukup jauh, belum pernah, atau basi
        // >6 jam; dulu thread geocoder dibuat pada setiap refresh.
        long geoAt=prefs(ctx).getLong("geoAt",0);
        double geoLat=prefs(ctx).getFloat("geoLat",999f);
        double geoLon=prefs(ctx).getFloat("geoLon",999f);
        boolean needGeo=Math.abs(loc.getLatitude()-geoLat)>0.05
            ||Math.abs(loc.getLongitude()-geoLon)>0.05
            ||System.currentTimeMillis()-geoAt>6*60*60*1000L;
        if(!needGeo)return;
        prefs(ctx).edit().putLong("geoAt",System.currentTimeMillis())
            .putFloat("geoLat",(float)loc.getLatitude())
            .putFloat("geoLon",(float)loc.getLongitude()).apply();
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
    public static String flightCountry(Context c){
        return prefs(c).getString("flightCountry",""); }
    public static boolean flightFresh(Context c){
        return !flightCallsign(c).isEmpty()
            &&flightCountry(c).equals(countryKey(c))
            &&System.currentTimeMillis()-flightAt(c)<12*60*1000L; }

    /** v3.5.4 satu pintu lewat LiveEngine (single-flight, hemat
     *  baterai layar mati, backoff, cache cadangan, sanitasi). */
    public static void refreshAsync(final Context ctx,final Runnable done){
        LiveEngine.refresh(ctx,done);
    }
    static void doRefresh(final Context ctx,final Runnable done){
        updateLocationAsync(ctx,()->{
            long now=System.currentTimeMillis();
            // live seperti Bus Radar: cuaca segar sendiri tiap 10 menit,
            // radar pesawat tiap 5 menit, tanpa refresh manual
            boolean weatherDue=now-prefs(ctx).getLong("at",0)>=10*60*1000L
                &&now-prefs(ctx).getLong("weatherTryAt",0)
                    >=LiveLogic.backoffMinutes(
                        prefs(ctx).getInt("weatherFailStreak",0))*60*1000L;
            boolean flightDue=now-prefs(ctx).getLong("flightTryAt",0)>=5*60*1000L;
            if(!weatherDue&&!flightDue){ if(done!=null)done.run(); return; }
            new Thread(()->{
                if(weatherDue){
                    boolean ok=false;
                    try{ ok=fetchOpenMeteo(ctx); }catch(Throwable ignored){}
                    if(!ok){ try{ fetchMetNorway(ctx); ok=true; }catch(Throwable ignored){} }
                    // Offline/gagal: data tersimpan tetap dipakai (tahap 2.5),
                    // coba lagi paling cepat 15 menit agar tidak spam jaringan.
                    if(ok)prefs(ctx).edit().putInt("weatherFailStreak",0).apply();
                    else prefs(ctx).edit().putLong("weatherTryAt",
                        System.currentTimeMillis())
                        .putInt("weatherFailStreak",
                            prefs(ctx).getInt("weatherFailStreak",0)+1).apply();
                    // v3.4.4: kasagumo membaca ramalan cuaca Jepang
                    // (kawasan Fuji), bukan cuaca lokasi pengguna.
                    try{ fetchKasagumoJapan(ctx); }catch(Throwable ignored){}
                    // v3.4.6: AQI Seoul untuk warna lampu Namsan
                    try{ fetchSeoulAqi(ctx); }catch(Throwable ignored){}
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
            .putString("flightCountry",fc)
            .putLong("flightAt",System.currentTimeMillis())
            .apply();
    }
    private static double round2(double v){ return Math.round(v*100.0)/100.0; }
    private static String httpGet(String u,String userAgent)throws Exception{
        HttpURLConnection con=(HttpURLConnection)new URL(u).openConnection();
        con.setConnectTimeout(8000); con.setReadTimeout(8000);
        if(userAgent!=null)con.setRequestProperty("User-Agent",userAgent);
        if(con.getResponseCode()<200||con.getResponseCode()>=300)
            throw new IOException("HTTP "+con.getResponseCode());
        StringBuilder sb=new StringBuilder();
        try(BufferedReader r=new BufferedReader(new InputStreamReader(
                con.getInputStream(),StandardCharsets.UTF_8))){
            char[] buf=new char[8192]; int n;
            while((n=r.read(buf))!=-1){
                sb.append(buf,0,n);
                if(sb.length()>2_000_000)throw new IOException("respons terlalu besar");
            }
        }finally{ con.disconnect(); }
        return sb.toString();
    }
    /** Utama: Open-Meteo (tanpa API key) incl. cloud_cover + terbit/terbenam
     *  setempat persis endpoint spesifikasi. */
    private static boolean fetchOpenMeteo(Context ctx)throws Exception{
        String u="https://api.open-meteo.com/v1/forecast?latitude="+round2(lat(ctx))
            +"&longitude="+round2(lon(ctx))
            +"&current=temperature_2m,relative_humidity_2m,dew_point_2m,weather_code,is_day,cloud_cover,cloud_cover_low,cloud_cover_mid,cloud_cover_high,wind_speed_10m,wind_direction_10m,wind_gusts_10m"
            +"&hourly=precipitation,rain,weather_code,relative_humidity_2m,visibility,precipitation_probability"
            +"&daily=sunrise,sunset&minutely_15=precipitation&past_hours=6&forecast_days=1&timezone=auto";
        JSONObject root=new JSONObject(httpGet(u,null));
        JSONObject cur=root.getJSONObject("current");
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
            .putString("weatherSource","Open-Meteo")
            .putLong("at",System.currentTimeMillis());
        try{
            JSONObject daily=root.getJSONObject("daily");
            e.putInt("sunriseMin",parseMin(daily.getJSONArray("sunrise").getString(0)));
            e.putInt("sunsetMin",parseMin(daily.getJSONArray("sunset").getString(0)));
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
            int hum=cur.optInt("relative_humidity_2m",-1);
            int cloud=cur.optInt("cloud_cover",-1);
            float alpha=LiveLogic.kasagumoAlpha(minutes,rainingNow,hum,cloud,codeNow);
            e.putFloat("kasagumoAlpha",alpha)
             .putInt("minutesSinceRainEnd",minutes);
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
        if(now-prefs(ctx).getLong("kasagumoTryAt",0)<30*60*1000L)return;
        prefs(ctx).edit().putLong("kasagumoTryAt",now).apply();
        String u="https://api.open-meteo.com/v1/forecast?latitude=35.36&longitude=138.73"
            +"&current=relative_humidity_2m,weather_code,cloud_cover"
            +"&hourly=precipitation,rain,precipitation_probability,weather_code,relative_humidity_2m,cloud_cover"
            +"&past_hours=6&forecast_hours=12&timezone=Asia%2FTokyo";
        JSONObject root=new JSONObject(httpGet(u,null));
        JSONObject cur=root.getJSONObject("current");
        JSONObject hourly=root.getJSONObject("hourly");
        JSONArray times=hourly.getJSONArray("time");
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
        prefs(ctx).edit().putFloat("kasagumoAlpha",alpha)
            .putInt("minutesSinceRainEnd",minutes)
            .putString("kasagumoSource","Ramalan Fuji, Jepang")
            .putLong("kasagumoAt",now).apply();
    }
    /** v3.4.6 AQI Seoul (37,57/126,98) dari Open-Meteo Air Quality,
     *  throttle 30 menit; warna lampu dek Namsan mengikuti ini,
     *  bukan kualitas udara lokasi pengguna. */
    private static void fetchSeoulAqi(Context ctx)throws Exception{
        long now=System.currentTimeMillis();
        if(now-prefs(ctx).getLong("seoulAqiTryAt",0)<30*60*1000L)return;
        prefs(ctx).edit().putLong("seoulAqiTryAt",now).apply();
        String u="https://air-quality-api.open-meteo.com/v1/air-quality"
            +"?latitude=37.57&longitude=126.98"
            +"&current=us_aqi,pm2_5&timezone=Asia%2FSeoul";
        JSONObject cur=new JSONObject(httpGet(u,null)).getJSONObject("current");
        prefs(ctx).edit()
            .putInt("seoulAqi",cur.optInt("us_aqi",-1))
            .putFloat("seoulPm25",(float)cur.optDouble("pm2_5",-1))
            .putLong("seoulAqiAt",now).apply();
    }
    /** UV + PM2.5/AQI dari Open-Meteo Air Quality (tanpa API key). */
    private static void fetchAirQuality(Context ctx)throws Exception{
        String u="https://air-quality-api.open-meteo.com/v1/air-quality?latitude="
            +round2(lat(ctx))+"&longitude="+round2(lon(ctx))
            +"&current=pm2_5,us_aqi,uv_index&timezone=auto";
        JSONObject cur=new JSONObject(httpGet(u,null)).getJSONObject("current");
        prefs(ctx).edit()
            .putFloat("pm25",(float)cur.optDouble("pm2_5",-1))
            .putInt("aqi",cur.optInt("us_aqi",-1))
            .putFloat("uvIndex",(float)cur.optDouble("uv_index",-1))
            .apply();
    }
    /** Cadangan bila Open-Meteo timeout/gagal: MET Norway Locationforecast
     *  2.0 compact (User-Agent wajib). Terbit/terbenam tetap hitungan lokal
     *  lintang/bujur karena MET compact tidak menyediakannya. */
    private static void fetchMetNorway(Context ctx)throws Exception{
        String u="https://api.met.no/weatherapi/locationforecast/2.0/compact?lat="
            +round2(lat(ctx))+"&lon="+round2(lon(ctx));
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
            .putInt("humidity",(int)Math.round(details.optDouble("relative_humidity",-1)))
            .putInt("isDay",symbol.endsWith("_day")?1:(symbol.endsWith("_night")?0:(hour>=6&&hour<18?1:0)))
            .putString("weatherSource","MET Norway")
            .putLong("at",System.currentTimeMillis())
            .apply();
    }
    /** Simbol MET Norway -> kode WMO yang dipakai renderer. */
    static int metSymbolToWmo(String s){
        return LiveLogic.metSymbolToWmo(s); // v3.5.4 logika murni teruji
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
        int t=iso.indexOf('T'); if(t<0)return -1;
        String hm=iso.substring(t+1);
        return Integer.parseInt(hm.substring(0,2))*60+Integer.parseInt(hm.substring(3,5));
    }
}
