package id.wahyu.sailfishwallpaper;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.PowerManager;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** v3.5.4 mesin data live terpusat: satu pintu refresh untuk cuaca,
 *  matahari (terbit/terbenam), bintang/bulan (dihitung renderer dari
 *  lokasi+jam snapshot), dan pesawat. Renderer visual tidak diubah;
 *  yang dipusatkan adalah alur datanya:
 *  - single-flight: pemanggil bersamaan berbagi satu refresh;
 *  - hemat baterai layar mati: jaringan dilewati bila layar mati dan
 *    data masih segar (engine wallpaper refresh saat terlihat lagi);
 *  - backoff eksponensial bila fetch gagal beruntun (15->120 mnt);
 *  - sanitasi rentang nilai sesudah fetch;
 *  - cache cadangan terakhir-bagus (lastGood) dipulihkan bila prefs
 *    cuaca kosong dan fetch gagal total;
 *  - pengaturan pengguna (mode ambience, peneduh, kunci lanskap)
 *    dicadangkan ke file internal dan dipulihkan bila prefs kosong.
 *  Semua pemanggil lama tetap lewat Weather.refreshAsync. */
public final class LiveEngine {
    private LiveEngine(){}
    private static SharedPreferences prefs(Context c){
        return c.getSharedPreferences("sailfish_wallpaper",Context.MODE_PRIVATE); }

    private static boolean refreshing=false;
    private static final List<Runnable> waiters=new ArrayList<>();

    public static void refresh(final Context ctx,final Runnable done){
        final Context app=ctx.getApplicationContext();
        synchronized(LiveEngine.class){
            if(refreshing){ if(done!=null)waiters.add(done); return; }
            refreshing=true;
        }
        restoreSettingsIfNeeded(app);
        long now=System.currentTimeMillis();
        long weatherAge=LiveLogic.ageMinutes(prefs(app).getLong("at",0),now);
        long flightAge=LiveLogic.ageMinutes(prefs(app).getLong("flightTryAt",0),now);
        if(LiveLogic.shouldSkipNetwork(isScreenOn(app),weatherAge,flightAge)){
            finish(done);
            return;
        }
        Weather.doRefresh(app,()->{
            sanitize(app);
            if(prefs(app).getLong("at",0)>0)saveLastGood(app);
            else restoreLastGood(app);
            finish(done);
        });
    }
    private static void finish(Runnable done){
        List<Runnable> w;
        synchronized(LiveEngine.class){
            refreshing=false;
            w=new ArrayList<>(waiters); waiters.clear();
        }
        if(done!=null)done.run();
        for(Runnable r:w)r.run();
    }
    static boolean isScreenOn(Context ctx){
        try{
            PowerManager pm=(PowerManager)ctx.getSystemService(Context.POWER_SERVICE);
            return pm==null||pm.isInteractive();
        }catch(Throwable t){ return true; }
    }

    /** Snapshot keadaan live saat ini dari cache prefs. */
    public static LiveState snapshot(Context ctx){
        SharedPreferences p=prefs(ctx);
        return new LiveState(
            Weather.code(ctx),Weather.temp(ctx),Weather.cloudCover(ctx),
            Weather.cloudLow(ctx),Weather.cloudMid(ctx),Weather.cloudHigh(ctx),
            Weather.windSpeed(ctx),Weather.windDir(ctx),Weather.windGust(ctx),
            Weather.humidity(ctx),Weather.dewPoint(ctx),Weather.visibilityKm(ctx),
            Weather.uvIndex(ctx),Weather.aqi(ctx),Weather.seoulAqi(ctx),
            Weather.rainNextHour(ctx),Weather.kasagumoAlpha(ctx),
            Weather.minutesSinceRainEnd(ctx),
            Weather.sunriseMin(ctx),Weather.sunsetMin(ctx),Weather.isDay(ctx),
            Weather.lat(ctx),Weather.lon(ctx),Weather.place(ctx),
            Weather.countryKey(ctx),
            Weather.flightCallsign(ctx),Weather.flightHeading(ctx),
            Weather.flightAltitude(ctx),Weather.flightAt(ctx),
            p.getLong("at",0),Weather.weatherSource(ctx));
    }

    /** Jepit nilai cache ke rentang wajar; nilai normal tidak berubah. */
    static void sanitize(Context ctx){
        SharedPreferences p=prefs(ctx);
        SharedPreferences.Editor e=p.edit();
        e.putFloat("temp",(float)LiveLogic.sanitizeTemp(p.getFloat("temp",5f)));
        e.putFloat("windSpeed",(float)LiveLogic.sanitizeWind(p.getFloat("windSpeed",0f)));
        e.putFloat("windGust",(float)LiveLogic.sanitizeWind(p.getFloat("windGust",0f)));
        e.putFloat("windDir",(float)LiveLogic.sanitizeWindDir(p.getFloat("windDir",270f)));
        e.putInt("cloudCover",LiveLogic.sanitizePercent(p.getInt("cloudCover",-1)));
        e.putInt("cloudLow",LiveLogic.sanitizePercent(p.getInt("cloudLow",-1)));
        e.putInt("cloudMid",LiveLogic.sanitizePercent(p.getInt("cloudMid",-1)));
        e.putInt("cloudHigh",LiveLogic.sanitizePercent(p.getInt("cloudHigh",-1)));
        e.putInt("humidity",LiveLogic.sanitizeHumidity(p.getInt("humidity",-1)));
        e.putInt("sunriseMin",LiveLogic.sanitizeMinuteOfDay(p.getInt("sunriseMin",-1)));
        e.putInt("sunsetMin",LiveLogic.sanitizeMinuteOfDay(p.getInt("sunsetMin",-1)));
        e.putFloat("lat",(float)LiveLogic.sanitizeLat(p.getFloat("lat",(float)Weather.DEF_LAT)));
        e.putFloat("lon",(float)LiveLogic.sanitizeLon(p.getFloat("lon",(float)Weather.DEF_LON)));
        e.apply();
    }

    private static void saveLastGood(Context ctx){
        try{
            prefs(ctx).edit()
                .putString("lastGoodState",snapshot(ctx).encode())
                .putLong("lastGoodAt",System.currentTimeMillis()).apply();
        }catch(Throwable ignored){}
    }
    /** Prefs cuaca kosong (mis. data dibersihkan) dan fetch gagal:
     *  pulihkan snapshot terakhir-bagus supaya wallpaper tidak
     *  kembali ke nilai tebakan. */
    private static void restoreLastGood(Context ctx){
        try{
            LiveState s=LiveState.decode(prefs(ctx).getString("lastGoodState",""));
            if(s==null||s.weatherAt<=0)return;
            prefs(ctx).edit()
                .putInt("code",s.code).putFloat("temp",(float)s.temp)
                .putInt("cloudCover",s.cloudCover)
                .putInt("cloudLow",s.cloudLow).putInt("cloudMid",s.cloudMid)
                .putInt("cloudHigh",s.cloudHigh)
                .putFloat("windSpeed",(float)s.windSpeed)
                .putFloat("windDir",(float)s.windDir)
                .putFloat("windGust",(float)s.windGust)
                .putInt("humidity",s.humidity)
                .putFloat("dewPoint",(float)s.dewPoint)
                .putFloat("visibilityKm",(float)s.visibilityKm)
                .putFloat("uvIndex",(float)s.uvIndex)
                .putInt("aqi",s.aqi).putInt("seoulAqi",s.seoulAqi)
                .putFloat("rainNextHour",(float)s.rainNextHour)
                .putFloat("kasagumoAlpha",s.kasagumoAlpha)
                .putInt("minutesSinceRainEnd",s.minutesSinceRainEnd)
                .putInt("sunriseMin",s.sunriseMin).putInt("sunsetMin",s.sunsetMin)
                .putInt("isDay",s.isDay?1:0)
                .putString("weatherSource",s.source)
                .putLong("at",s.weatherAt)
                .apply();
        }catch(Throwable ignored){}
    }

    // ===== Pengaturan pengguna: cadangan file internal =====
    private static File settingsFile(Context ctx){
        return new File(ctx.getFilesDir(),"settings-backup.txt"); }
    /** Dipanggil tiap pengaturan berubah (mode/peneduh/kunci). */
    public static void backupSettings(Context ctx){
        try{
            SharedPreferences p=prefs(ctx);
            String text="mode="+p.getString("mode","auto")+"\n"
                +"dimPercent="+p.getInt("dimPercent",0)+"\n"
                +"lockedLandscape="+p.getString("lockedLandscape","")+"\n";
            try(FileOutputStream out=new FileOutputStream(settingsFile(ctx))){
                out.write(text.getBytes(StandardCharsets.UTF_8));
            }
        }catch(Throwable ignored){}
    }
    /** Prefs pengaturan kosong tapi cadangan file ada: pulihkan.
     *  Sekali saja per proses, murah. */
    private static boolean settingsChecked=false;
    public static synchronized void restoreSettingsIfNeeded(Context ctx){
        if(settingsChecked)return;
        settingsChecked=true;
        try{
            SharedPreferences p=prefs(ctx);
            if(p.contains("mode")||p.contains("dimPercent")
                    ||p.contains("lockedLandscape"))return;
            File f=settingsFile(ctx);
            if(!f.exists())return;
            byte[] buf=new byte[(int)Math.min(f.length(),4096)];
            int n;
            try(FileInputStream in=new FileInputStream(f)){ n=in.read(buf); }
            if(n<=0)return;
            String text=new String(buf,0,n,StandardCharsets.UTF_8);
            SharedPreferences.Editor e=p.edit();
            for(String line:text.split("\n")){
                int eq=line.indexOf('=');
                if(eq<=0)continue;
                String k=line.substring(0,eq), v=line.substring(eq+1).trim();
                if(k.equals("mode")&&!v.isEmpty())e.putString("mode",v);
                else if(k.equals("dimPercent")){
                    try{ e.putInt("dimPercent",
                        LiveLogic.clampInt(Integer.parseInt(v),0,25)); }
                    catch(NumberFormatException ignored){}
                }
                else if(k.equals("lockedLandscape"))e.putString("lockedLandscape",v);
            }
            e.apply();
        }catch(Throwable ignored){}
    }

    /** v3.5.5 panel status data live lengkap untuk aplikasi (bukan
     *  wallpaper): sumber+umur+kesegaran, angin, lapisan awan,
     *  kelembapan/embun/visibilitas/UV/AQI, kasagumo Fuji, AQI Seoul,
     *  pesawat, matahari, cache cadangan. Tanpa koordinat presisi. */
    public static String statusPanel(Context ctx){
        long now=System.currentTimeMillis();
        LiveState s=snapshot(ctx);
        SharedPreferences p=prefs(ctx);
        int streak=p.getInt("weatherFailStreak",0);
        StringBuilder b=new StringBuilder();
        b.append("Cuaca: ").append(s.source.isEmpty()?"cache":s.source)
         .append(" \u00b7 ").append(LiveLogic.ageLabel(s.weatherAt,now))
         .append(" (").append(LiveLogic.freshnessLabel(s.weatherAt,now)).append(")");
        if(streak>0)b.append(" \u00b7 offline, coba lagi ")
            .append(LiveLogic.backoffMinutes(streak)).append(" mnt");
        b.append("\nAngin ").append(Math.round(s.windSpeed)).append(" km/jam dari ")
         .append(LiveLogic.compassLabel(s.windDir))
         .append(" \u00b7 hembusan ").append(Math.round(s.windGust)).append(" km/jam");
        if(s.cloudCover>=0){
            b.append("\nAwan ").append(s.cloudCover).append("%");
            if(s.cloudLow>=0)b.append(" (rendah ").append(s.cloudLow)
                .append(" \u00b7 sedang ").append(Math.max(0,s.cloudMid))
                .append(" \u00b7 tinggi ").append(Math.max(0,s.cloudHigh)).append(")");
        }
        if(s.humidity>=0)b.append("\nLembap ").append(s.humidity)
            .append("% \u00b7 titik embun ").append(Math.round(s.dewPoint)).append("\u00b0");
        if(s.visibilityKm>0)b.append(" \u00b7 visibilitas ")
            .append(Math.round(s.visibilityKm)).append(" km");
        if(s.uvIndex>=0)b.append("\nUV ").append(Math.round(s.uvIndex));
        if(s.aqi>=0)b.append(" \u00b7 AQI ").append(s.aqi);
        if(s.seoulAqi>=0)b.append(" \u00b7 AQI Seoul ").append(s.seoulAqi)
            .append(" (lampu Namsan)");
        b.append("\nKasagumo Fuji: ")
         .append(s.kasagumoAlpha>0.05f
            ?Math.round(s.kasagumoAlpha*100)+"% \u00b7 ramalan "
                +LiveLogic.ageLabel(p.getLong("kasagumoAt",0),now)
            :"tidak tampil")
         .append(" \u00b7 AQI Seoul ")
         .append(LiveLogic.ageLabel(p.getLong("seoulAqiAt",0),now));
        if(s.flightFresh(now))b.append("\nPesawat ").append(s.flightCallsign)
            .append(" \u00b7 arah ").append(Math.round(s.flightHeading))
            .append("\u00b0 \u00b7 ").append(Math.round(s.flightAltitude))
            .append(" m \u00b7 ").append(LiveLogic.ageLabel(s.flightAt,now));
        else b.append("\nPesawat: belum ada yang segar");
        b.append("\nMatahari terbit ").append(LiveLogic.minuteLabel(s.sunriseMin))
         .append(" \u00b7 terbenam ").append(LiveLogic.minuteLabel(s.sunsetMin))
         .append(s.isDay?" \u00b7 siang":" \u00b7 malam")
         .append(" \u00b7 ").append(s.place.isEmpty()?"lokasi cadangan":s.place);
        long lastGood=p.getLong("lastGoodAt",0);
        b.append("\nCache cadangan: ")
         .append(lastGood>0?"ada, "+LiveLogic.ageLabel(lastGood,now):"belum ada")
         .append(" \u00b7 pengaturan ")
         .append(settingsFile(ctx).exists()?"tercadangkan":"belum tercadangkan");
        return b.toString();
    }

    /** Baris status untuk panel aplikasi: sumber + umur data. */
    public static String statusLine(Context ctx){
        LiveState s=snapshot(ctx);
        long age=s.weatherAgeMinutes(System.currentTimeMillis());
        String ageStr=s.weatherAt<=0?"belum ada data"
            :age<1?"baru saja":age<60?age+" mnt lalu"
            :String.format(Locale.ROOT,"%.1f jam lalu",age/60.0);
        int streak=prefs(ctx).getInt("weatherFailStreak",0);
        return "Mesin live: "+(s.source.isEmpty()?"cache":s.source)
            +" · "+ageStr
            +(streak>0?" · offline, coba lagi "+LiveLogic.backoffMinutes(streak)+" mnt":"")
            +(s.flightFresh(System.currentTimeMillis())
                ?" · pesawat "+s.flightCallsign:"");
    }
}
