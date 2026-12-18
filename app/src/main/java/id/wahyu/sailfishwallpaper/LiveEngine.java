package id.wahyu.sailfishwallpaper;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.PowerManager;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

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
    private static long refreshStartedAt=0;
    private static int refreshGeneration=0;
    private static volatile Context appCtx407=null;
    private static final List<Runnable> waiters=new ArrayList<>();

    public static void refresh(final Context ctx,final Runnable done){
        final Context app=ctx.getApplicationContext();
        appCtx407=app; // v4.0.7 update widget saat refresh selesai
        final int gen;
        boolean waiterOverflow=false;
        synchronized(LiveEngine.class){
            long now0=System.currentTimeMillis();
            if(refreshing&&!LiveLogic.refreshStuck(refreshStartedAt,now0)){
                // v3.6.0 audit: antrean waiter dibatasi; pemanggil
                // berulang (frame/tick) tidak menumpuk tanpa batas
                if(done!=null){
                    // v4.0.22 callback tidak boleh hilang diam-
                    // diam: antrean penuh = panggil langsung
                    // (data cache dipakai, refresh berikutnya
                    // menutup), bukan menggantung pemanggil.
                    // v4.0.23 audit: callback di luar lock,
                    // callback yang memanggil refresh lagi /
                    // menunggu thread lain tidak deadlock.
                    if(waiters.size()<64)waiters.add(done);
                    else waiterOverflow=true;
                }
                gen=-1;
            }else{
            // v3.7.5 watchdog: refresh yang macet >120 dtk (rantai
            // provider menggantung) tidak mengunci refresh selamanya;
            // generasi baru mengambil alih, waiter lama tetap dilayani
            // dan finish() generasi lama diabaikan token generasi.
            refreshing=true; refreshStartedAt=now0;
            gen=++refreshGeneration;
            }
        }
        if(gen<0){
            if(waiterOverflow&&done!=null)
                try{done.run();}catch(Throwable ignored){}
            return;
        }
        // v3.6.0 audit: pengecualian apa pun di jalur ini dulu
        // membuat refreshing=true selamanya (refresh mati total
        // sampai proses dibunuh). Sekarang selalu finish().
        try{
            restoreSettingsIfNeeded(app);
            long now=System.currentTimeMillis();
            long weatherAge=LiveLogic.ageMinutes(prefs(app).getLong("at",0),now);
            long flightAge=LiveLogic.ageMinutes(prefs(app).getLong("flightTryAt",0),now);
            if(LiveLogic.shouldSkipNetwork(isScreenOn(app),weatherAge,flightAge)
                    ||isDeviceIdle(app)&&weatherAge<360){
                // layar mati data segar / doze dalam: jangan bangunkan
                // jaringan; refresh saat terlihat menutup kesegaran
                finish(gen,done);
                return;
            }
            // v3.8.7 offline (mode pesawat/tunnel/boot sebelum
            // Wi-Fi siap) TIDAK menghukum apa pun: dulu satu
            // refresh offline mengonsumsi backoff 30-120 mnt,
            // circuit breaker semua provider, dan throttle aux/
            // ber-key, jadi sesudah online lagi data tetap basi
            // berjam-jam. INTERNET (bukan VALIDATED) supaya
            // captive portal/VPN tidak salah dilewati.
            if(!hasInternet(app)){ finish(gen,done); return; }
            Weather.doRefresh(app,gen,()->{
                try{
                    // generasi lama yang selesai belakangan
                    // tidak menyentuh data generasi baru
                    if(Weather.isCurrentGeneration(gen)){
                        sanitize(app);
                        if(prefs(app).getLong("at",0)>0)saveLastGood(app);
                        else{ restoreLastGood(app); sanitize(app); }
                    }
                }catch(Throwable ignored){}
                finish(gen,done);
            });
        }catch(Throwable t){
            finish(gen,done);
        }
    }
    private static void finish(int gen,Runnable done){
        List<Runnable> w;
        synchronized(LiveEngine.class){
            if(gen!=refreshGeneration){
                // generasi lama yang baru selesai sesudah diambil alih:
                // layani callback-nya saja, jangan matikan refresh baru
                w=null;
            }else{
                refreshing=false; refreshStartedAt=0;
                w=new ArrayList<>(waiters); waiters.clear();
            }
        }
        if(w==null){
            if(done!=null)try{done.run();}catch(Throwable ignored){}
            return;
        }
        // v4.0.7 widget mengikuti data cuaca terbaru;
        // v4.0.22 force: update sesudah refresh tidak boleh
        // kena throttle update sebelum refresh.
        try{ SailfishWidgetProvider.updateAll(appCtx407,true); }
        catch(Throwable ignored){}
        // satu waiter yang melempar tidak boleh membatalkan sisanya
        if(done!=null)try{done.run();}catch(Throwable ignored){}
        for(Runnable r:w)try{r.run();}catch(Throwable ignored){}
    }
    static boolean hasInternet(Context ctx){
        try{
            ConnectivityManager cm=(ConnectivityManager)
                ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            if(cm==null)return true;
            Network n=cm.getActiveNetwork();
            if(n==null)return false;
            NetworkCapabilities cap=cm.getNetworkCapabilities(n);
            return cap!=null&&cap.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_INTERNET);
        }catch(Throwable t){ return true; }
    }
    static boolean isScreenOn(Context ctx){
        try{
            PowerManager pm=(PowerManager)ctx.getSystemService(Context.POWER_SERVICE);
            return pm==null||pm.isInteractive();
        }catch(Throwable t){ return true; }
    }
    /** Doze dalam (API 23+): jaringan latar memang ditahan sistem;
     *  melewatkannya sendiri menghemat percobaan sia-sia. */
    static boolean isDeviceIdle(Context ctx){
        try{
            PowerManager pm=(PowerManager)ctx.getSystemService(Context.POWER_SERVICE);
            return pm!=null&&pm.isDeviceIdleMode();
        }catch(Throwable t){ return false; }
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
        // v3.6.0 audit: field lain ikut dijepit (dulu lolos apa
        // adanya dari API/prefs korup ke renderer & panel)
        e.putFloat("uvIndex",(float)LiveLogic.clamp(p.getFloat("uvIndex",-1f),-1,20,-1));
        e.putInt("aqi",p.getInt("aqi",-1)<0?-1:LiveLogic.clampInt(p.getInt("aqi",-1),0,500));
        e.putInt("seoulAqi",p.getInt("seoulAqi",-1)<0?-1:LiveLogic.clampInt(p.getInt("seoulAqi",-1),0,500));
        e.putFloat("visibilityKm",(float)LiveLogic.clamp(p.getFloat("visibilityKm",-1f),-1,200,-1));
        // v3.8.7 sentinel -99 (belum ada data) jangan jadi -80
        // yang tampil di panel sebagai "embun -80°"
        float dew=p.getFloat("dewPoint",-99f);
        e.putFloat("dewPoint",dew<=-90f?-99f
            :(float)LiveLogic.clamp(dew,-80,60,-99));
        e.putFloat("kasagumoAlpha",(float)LiveLogic.clamp(p.getFloat("kasagumoAlpha",0f),0,1,0));
        e.putFloat("pressureHpa",(float)LiveLogic.clamp(p.getFloat("pressureHpa",-1f),-1,1200,-1));
        e.putFloat("rainNextHour",(float)LiveLogic.clamp(p.getFloat("rainNextHour",0f),0,500,0));
        e.putInt("precipProb",LiveLogic.sanitizePercent(p.getInt("precipProb",-1)));
        // v3.8.0 audit: field yang dulu lolos apa adanya dari
        // API/prefs korup ke renderer & panel ikut dijepit.
        // Sentinel -1 (belum ada data) dipertahankan.
        e.putFloat("pm25",(float)LiveLogic.clamp(p.getFloat("pm25",-1f),-1,500,-1));
        e.putFloat("pm10",(float)LiveLogic.clamp(p.getFloat("pm10",-1f),-1,1000,-1));
        e.putFloat("seoulPm25",(float)LiveLogic.clamp(p.getFloat("seoulPm25",-1f),-1,500,-1));
        e.putFloat("seoulPm10",(float)LiveLogic.clamp(p.getFloat("seoulPm10",-1f),-1,1000,-1));
        e.putFloat("metarVisKm406",(float)LiveLogic.clamp(
            p.getFloat("metarVisKm406",-1f),-1,200,-1));
        float pt=p.getFloat("pressureTrend3h",Float.NaN);
        e.putFloat("pressureTrend3h",Float.isFinite(pt)
            ?(float)Math.max(-30,Math.min(30,pt)):Float.NaN);
        float tm=p.getFloat("tempMean406",Float.NaN);
        e.putFloat("tempMean406",Float.isFinite(tm)
            ?(float)LiveLogic.sanitizeTemp(tm):Float.NaN);
        e.putFloat("flight2Heading",(float)LiveLogic.sanitizeWindDir(
            p.getFloat("flight2Heading",270f)));
        e.putFloat("flight2Altitude",(float)LiveLogic.clamp(
            p.getFloat("flight2Altitude",11000f),0,20000,11000));
        e.putFloat("flight3Heading",(float)LiveLogic.sanitizeWindDir(
            p.getFloat("flight3Heading",80f)));
        e.putFloat("flight3Altitude",(float)LiveLogic.clamp(
            p.getFloat("flight3Altitude",12200f),0,20000,12200));
        float w80=p.getFloat("wind80",-1f), w120=p.getFloat("wind120",-1f);
        e.putFloat("wind80",w80<0?-1f:(float)LiveLogic.sanitizeWind(w80));
        e.putFloat("wind120",w120<0?-1f:(float)LiveLogic.sanitizeWind(w120));
        float prs=p.getFloat("pressureHpa",-1f);
        e.putFloat("pressureHpa",prs<=0?-1f
            :(float)LiveLogic.clamp(prs,800,1100,-1));
        e.putFloat("flightHeading",(float)LiveLogic.sanitizeWindDir(
            p.getFloat("flightHeading",90f)));
        e.putFloat("flightAltitude",(float)LiveLogic.clamp(
            p.getFloat("flightAltitude",10000f),0,20000,10000));
        e.putInt("code",LiveLogic.clampInt(p.getInt("code",3),0,99));
        e.putInt("minutesSinceRainEnd",LiveLogic.clampInt(
            p.getInt("minutesSinceRainEnd",-1),-1,10080));
        e.putFloat("kpIndex",(float)LiveLogic.clamp(
            p.getFloat("kpIndex",-1f),-1,9,-1));
        e.apply();
    }

    private static void saveLastGood(Context ctx){
        try{
            // v3.8.4 audit: simpan hanya bila data cuaca benar-
            // benar baru (at berubah); dulu snapshot basi menimpa
            // yang bagus tiap refresh gagal dan panel bilang
            // "Cache: baru saja" padahal isinya tua.
            long at=prefs(ctx).getLong("at",0);
            if(at<=0||at==prefs(ctx).getLong("lastGoodWeatherAt",0))return;
            prefs(ctx).edit()
                .putString("lastGoodState",snapshot(ctx).encode())
                .putLong("lastGoodWeatherAt",at)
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
            // v3.8.7 at==0 juga berarti baru pindah kota: jangan
            // pulihkan cuaca kota lama ke lokasi baru
            double dLon=Math.abs(LiveLogic.sanitizeLon(s.lon)
                -Weather.lon(ctx));
            if(dLon>180)dLon=360-dLon;
            if(Math.abs(s.lat-Weather.lat(ctx))>0.18||dLon>0.18)return;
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
    // v3.8.1 cadangan pengaturan ditulis di thread latar
    // terkoalesi: dulu sinkron di main thread tiap tick slider
    // peneduh (tulis file per geseran = slider delay banget).
    // Nilai dibaca dari prefs saat tugas jalan, jadi panggilan
    // beruntun yang terkoalesi tetap menyimpan nilai terakhir.
    private static final ExecutorService backupExec=
        Executors.newSingleThreadExecutor(r->{
            Thread t=new Thread(r,"sailfish-settings-backup");
            t.setDaemon(true); return t; });
    private static final AtomicBoolean backupPending=new AtomicBoolean();
    /** Dipanggil tiap pengaturan berubah (mode/peneduh/kunci). */
    public static void backupSettings(Context ctx){
        final Context app=ctx.getApplicationContext();
        if(!backupPending.compareAndSet(false,true))return;
        backupExec.execute(()->{
            backupPending.set(false);
            try{
                SharedPreferences p=prefs(app);
                String text="mode="+p.getString("mode","auto")+"\n"
                    +"dimPercent="+p.getInt("dimPercent",0)+"\n"
                    +"lockedLandscape="+p.getString("lockedLandscape","")+"\n";
                // v3.8.7 tulis atomik temp+rename: proses terbunuh
                // di tengah tulis tidak memotong cadangan lama
                File tmp=new File(app.getFilesDir(),"settings-backup.tmp");
                try(FileOutputStream out=new FileOutputStream(tmp)){
                    out.write(text.getBytes(StandardCharsets.UTF_8));
                }
                if(!tmp.renameTo(settingsFile(app)))tmp.delete();
            }catch(Throwable ignored){}
        });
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
            int n=0;
            try(FileInputStream in=new FileInputStream(f)){
                int r; // read() tunggal bisa parsial; baca sampai penuh/EOF
                while(n<buf.length&&(r=in.read(buf,n,buf.length-n))>0)n+=r;
            }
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

    /** v3.7.6 panel status data live berkelompok berjudul pendek
     *  untuk aplikasi (bukan wallpaper). Dulu satu dinding teks
     *  ditutup paragraf changelog raksasa (keluhan Wahyu: "ini
     *  dirapihkan coba, jangan begitu") — sekarang grup Cuaca &
     *  udara / Scene / Pesawat & ISS / Sumber & cadangan, baris
     *  pendek, tanpa changelog, tanpa koordinat presisi. */
    public static String statusPanel(Context ctx){
        long now=System.currentTimeMillis();
        LiveState s=snapshot(ctx);
        SharedPreferences p=prefs(ctx);
        int streak=p.getInt("weatherFailStreak",0);
        StringBuilder b=new StringBuilder();
        b.append("Cuaca & udara");
        b.append("\n\u2022 ").append(s.source.isEmpty()?"cache":s.source)
         .append(" \u00b7 ").append(LiveLogic.ageLabel(s.weatherAt,now))
         .append(" (").append(LiveLogic.freshnessLabel(s.weatherAt,now)).append(")");
        if(streak>0)b.append(" \u00b7 offline, coba lagi ")
            .append(LiveLogic.backoffMinutes(streak)).append(" mnt");
        b.append("\n\u2022 Angin ").append(Math.round(s.windSpeed))
         .append(" km/jam dari ").append(LiveLogic.compassLabel(s.windDir))
         .append(" \u00b7 hembusan ").append(Math.round(s.windGust)).append(" km/jam");
        if(s.cloudCover>=0){
            b.append("\n\u2022 Awan ").append(s.cloudCover).append("%");
            // v3.8.0 audit: lapisan yang belum ada data (-1) tidak
            // ditampilkan sebagai 0% (dulu Math.max(0,-1)).
            if(s.cloudLow>=0)b.append(" \u00b7 rendah ").append(s.cloudLow);
            if(s.cloudMid>=0)b.append(" \u00b7 sedang ").append(s.cloudMid);
            if(s.cloudHigh>=0)b.append(" \u00b7 tinggi ").append(s.cloudHigh);
        }
        if(s.humidity>=0){
            b.append("\n\u2022 Lembap ").append(s.humidity).append("%");
            if(s.dewPoint>-90)b.append(" \u00b7 embun ")
                .append(Math.round(s.dewPoint)).append("\u00b0");
        }
        // visibilitas tepat 0 km = kabut pekat, tetap ditampilkan
        if(s.visibilityKm>=0)b.append(" \u00b7 visibilitas ")
            .append(Math.round(s.visibilityKm)).append(" km");
        if(s.uvIndex>=0)b.append("\n\u2022 UV ").append(Math.round(s.uvIndex));
        if(s.aqi>=0)b.append(" \u00b7 AQI ").append(s.aqi);
        if(s.seoulAqi>=0)b.append(" \u00b7 AQI Seoul ").append(s.seoulAqi)
            .append(" (lampu Namsan)");
        if(Weather.pressureHpa(ctx)>0||Weather.wind80(ctx)>=0){
            b.append("\n\u2022 Atmosfer:");
            if(Weather.pressureHpa(ctx)>0)b.append(" ")
                .append(Math.round(Weather.pressureHpa(ctx))).append(" hPa");
            if(Weather.wind80(ctx)>=0)b.append(" \u00b7 angin 80m ")
                .append(Math.round(Weather.wind80(ctx))).append(" km/jam");
            if(Weather.wind120(ctx)>=0)b.append(" \u00b7 120m ")
                .append(Math.round(Weather.wind120(ctx))).append(" km/jam");
        }
        b.append("\n\nScene");
        // v3.8.0 audit: kasagumo panel = alpha efektif musim JP +
        // salju/badai yang benar-benar digambar renderer, bukan
        // alpha mentah ramalan (musim dingin/salju = tidak tampil).
        float kasaEff=LiveLogic.kasagumoEffectiveAlpha(s.kasagumoAlpha,
            LiveLogic.sceneSeasonKey("JP",35.36,
                Weather.sceneCalendar("JP").get(java.util.Calendar.MONTH)+1),
            s.code);
        b.append("\n\u2022 Kasagumo Fuji: ")
         .append(kasaEff>0.05f
            ?Math.round(kasaEff*100)+"% \u00b7 ramalan "
                +LiveLogic.ageLabel(p.getLong("kasagumoAt",0),now)
            :"tidak tampil");
        b.append("\n\u2022 v3.9.0: hari libur Jepang nasional +")
         .append(" tradisional interaktif (koinobori/tanabata/obon")
         .append(" ikut angin-cuaca, Hinomaru, nama Jepang di")
         .append(" pesawat), prewarm bitmap, drawWisp hemat,")
         .append(" aset maksimal tidak pecah");
        b.append("\n\u2022 Audit v3.8.7: pacing 60 fps semua refresh")
         .append(" rate, slider/panel anti-lag, live/latar diaudit");
        b.append("\n\u2022 Hari libur Korea v3.8.3: nasional +")
         .append(" tradisional interaktif (bendera angin teras")
         .append(" Namsan, kembang api sblm jam 12, Sinterklas")
         .append(" malam Natal)");
        b.append("\n\u2022 Starlink train data asli TLE CelesTrak;")
         .append(" capung/layang-layang dibetulkan")
         .append(" (sekali per 2 jam, heli bergantian)");
        b.append("\n\u2022 Panel v3.8.1: pilih/slider tanpa lag")
         .append(" (pratinjau 30 fps, simpan peneduh ditunda)");
        int jma=p.getInt("jmaFujiCode",0);
        if(jma>0&&LiveLogic.ttlFresh(p.getLong("jmaFujiAt",0),now,
                3*60*60*1000L))
            b.append(" \u00b7 JMA Fuji ").append(LiveLogic.jmaClass(jma))
            .append(" (").append(jma).append(")");
        {
            String sceneKey=Weather.countryKey(ctx);
            java.util.Calendar sc=Weather.sceneCalendar(sceneKey);
            String hol=LiveLogic.resolveHolidayName(sceneKey,
                sc.get(java.util.Calendar.YEAR),
                sc.get(java.util.Calendar.MONTH)+1,
                sc.get(java.util.Calendar.DAY_OF_MONTH),
                Weather.holidayLiveName(ctx,sceneKey));
            String tz=LiveLogic.sceneTimeZoneId(sceneKey);
            b.append("\n\u2022 Kalender: ")
             .append(Weather.landscapeLabel(sceneKey)).append(" \u00b7 ")
             .append(Weather.sceneSeasonLabel(sceneKey,Weather.lat(ctx),
                 sc.get(java.util.Calendar.MONTH)+1))
             .append(" \u00b7 ").append(tz==null?"zona perangkat":tz)
             .append(" \u00b7 hari besar: ")
             .append(hol==null?"tidak ada hari ini":hol);
        }
        b.append("\n\u2022 Matahari terbit ")
         .append(LiveLogic.minuteLabel(s.sunriseMin))
         .append(" \u00b7 terbenam ").append(LiveLogic.minuteLabel(s.sunsetMin))
         .append(s.isDay?" \u00b7 siang":" \u00b7 malam")
         .append(" \u00b7 ").append(s.place.isEmpty()?"lokasi cadangan":s.place);
        b.append("\n\nPesawat & ISS");
        if(s.flightFresh(now))b.append("\n\u2022 ").append(s.flightCallsign)
            .append(" \u00b7 arah ").append(Math.round(s.flightHeading))
            .append("\u00b0 \u00b7 ").append(Math.round(s.flightAltitude))
            .append(" m \u00b7 ").append(LiveLogic.ageLabel(s.flightAt,now))
            .append(" \u00b7 ").append(p.getString("flightSource","OpenSky"));
        else b.append("\n\u2022 Pesawat: belum ada yang segar");
        String iss=Weather.issPanelLine(ctx);
        if(iss!=null)b.append("\n\u2022 ").append(iss);
        b.append("\n\nSumber & cadangan");
        String metar=p.getString("metarText","");
        if(!metar.isEmpty())b.append("\n\u2022 METAR ").append(metar)
            .append(" \u00b7 ").append(LiveLogic.ageLabel(p.getLong("metarAt",0),now));
        float kp=p.getFloat("kpIndex",-1f);
        if(kp>=0&&LiveLogic.ttlFresh(p.getLong("kpAt",0),now,
                6*60*60*1000L))
            b.append("\n\u2022 Indeks Kp NOAA ")
            .append(String.format(Locale.ROOT,"%.1f",kp))
            .append(kp>=5?" \u00b7 badai geomagnetik":" \u00b7 tenang");
        if(p.getLong("holidayAt",0)>0)b.append("\n\u2022 Hari libur KR/JP: Nager.Date \u00b7 ")
            .append(LiveLogic.ageLabel(p.getLong("holidayAt",0),now));
        b.append("\n\u2022 Cadangan cuaca: ").append(DataProviders.weatherChainLabel());
        b.append("\n\u2022 Cadangan pesawat: ").append(DataProviders.flightChainLabel());
        b.append("\n\u2022 Provider ber-key: ")
         .append(DataProviders.configuredKeyProviders(ctx))
         .append(" \u00b7 TTL cuaca 10 mnt, pesawat/ISS 5 mnt");
        long lastGood=p.getLong("lastGoodAt",0);
        b.append("\n\u2022 Cache: ")
         .append(lastGood>0?"ada, "+LiveLogic.ageLabel(lastGood,now):"belum ada")
         .append(" \u00b7 pengaturan ")
         .append(settingsFile(ctx).exists()?"tercadangkan":"belum tercadangkan");
        return b.toString();
    }

    /** Baris status untuk panel aplikasi: sumber + umur data. */
    public static String statusLine(Context ctx){
        LiveState s=snapshot(ctx);
        // v3.8.0 audit: satu label umur yang sama dengan panel
        // (timestamp masa depan tidak jadi jutaan jam lalu).
        String ageStr=LiveLogic.ageLabel(s.weatherAt,
            System.currentTimeMillis());
        int streak=prefs(ctx).getInt("weatherFailStreak",0);
        return "Mesin live: "+(s.source.isEmpty()?"cache":s.source)
            +" · "+ageStr
            +(streak>0?" · offline, coba lagi "+LiveLogic.backoffMinutes(streak)+" mnt":"")
            +(s.flightFresh(System.currentTimeMillis())
                ?" · pesawat "+s.flightCallsign:"");
    }
}
