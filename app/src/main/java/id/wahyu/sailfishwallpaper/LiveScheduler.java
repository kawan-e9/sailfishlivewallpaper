package id.wahyu.sailfishwallpaper;
import android.app.*;
import android.app.job.*;
import android.content.*;
import android.os.Build;
import android.app.WallpaperManager;
import android.app.WallpaperInfo;
import java.util.Calendar;

/** Kerangka update latar belakang seperti Eumseong Bus Radar (live widget):
 *  alarm inexact 15 menit +
 *  JobScheduler periodik persisten 15 menit (hidup sesudah boot).
 *  Tiap tick: hitung ulang fase matahari setempat, perbarui lokasi/cuaca
 *  bila basi, lalu beri tahu wallpaper untuk menggambar ulang. Jadi warna
 *  siklus pagi->10->12->15->16->19->tengah malam selalu segar walau
 *  aplikasi tidak dibuka, dan vivo membunuh proses tidak membuatnya basi.
 *  Cuaca live tanpa refresh manual, pola Bus Radar/Teman Saenghwal. */
public final class LiveScheduler {
    public static final String ACTION_TICK="id.wahyu.sailfishwallpaper.LIVE_TICK";
    public static final String ACTION_REDRAW="id.wahyu.sailfishwallpaper.LIVE_REDRAW";
    private static final int REQ_TICK=8051, REQ_HEART=8052, JOB_ID=8053;
    private LiveScheduler(){}
    private static PendingIntent pi(Context c,int req){
        Intent i=new Intent(c,LiveTickReceiver.class); i.setAction(ACTION_TICK);
        return PendingIntent.getBroadcast(c,req,i,
            PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    /** Alarm tepat tidak lagi dipakai: tick latar cukup 15 menit,
     *  kesegaran saat wallpaper terlihat dijaga loop frame engine. */
    public static boolean exactAlarmAllowed(Context c){ return true; }
    /** Kerja latar hanya bila wallpaper ini benar-benar terpasang,
     *  supaya HP tidak dibangunkan selamanya setelah pengguna
     *  mengganti wallpaper lain. */
    public static boolean isWallpaperActive(Context c){
        try{
            WallpaperManager wm=(WallpaperManager)c.getSystemService(Context.WALLPAPER_SERVICE);
            WallpaperInfo info=wm==null?null:wm.getWallpaperInfo();
            return info!=null&&info.getComponent()!=null
                &&SailfishWallpaperService.class.getName()
                    .equals(info.getComponent().getClassName());
        }catch(Throwable t){ return false; }
    }
    private static void cancelAll(Context app){
        try{
            AlarmManager alarms=(AlarmManager)app.getSystemService(Context.ALARM_SERVICE);
            if(alarms!=null){ alarms.cancel(pi(app,REQ_TICK)); alarms.cancel(pi(app,REQ_HEART)); }
            JobScheduler jobs=(JobScheduler)app.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if(jobs!=null)jobs.cancel(JOB_ID);
        }catch(Throwable ignored){}
        // v3.8.4 audit: pasang ulang wallpaper dalam 6 jam dulu
        // kena throttle shouldReschedule sehingga alarm/job tidak
        // pernah dipasang lagi; reset penanda pemasangan.
        try{ app.getSharedPreferences("sailfish_wallpaper",
                Context.MODE_PRIVATE).edit()
            .remove("lastScheduleAt").apply(); }catch(Throwable ignored){}
    }
    public static void schedule(Context ctx){ schedule(ctx,false); }
    /** v3.7.5: pemasangan alarm/job di-throttle (lihat
     *  LiveLogic.shouldReschedule). force=true hanya untuk
     *  boot/ganti paket/ganti jam/zona waktu. */
    public static void schedule(Context ctx,boolean force){
        Context app=ctx.getApplicationContext();
        if(!isWallpaperActive(app)){ cancelAll(app); return; }
        long now=System.currentTimeMillis();
        AlarmManager alarms=(AlarmManager)app.getSystemService(Context.ALARM_SERVICE);
        JobScheduler jobs=(JobScheduler)app.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if(!LiveLogic.shouldReschedule(app.getSharedPreferences(
                "sailfish_wallpaper",Context.MODE_PRIVATE)
                .getLong("lastScheduleAt",0),now,force)){
            // v3.8.7 job hilang di tengah jalan (OEM killer)
            // dipasang ulang saja, alarm repeating tidak di-reset
            try{
                if(jobs!=null&&jobs.getPendingJob(JOB_ID)==null)
                    jobs.schedule(new JobInfo.Builder(JOB_ID,
                            new ComponentName(app,LiveJobService.class))
                            .setPeriodic(15*60_000L,5*60_000L)
                            .setPersisted(true)
                            .setRequiredNetworkType(
                                JobInfo.NETWORK_TYPE_ANY).build());
            }catch(Throwable ignored){}
            return;
        }
        boolean installed=false;
        if(alarms!=null){
            // Satu alarm inexact 15 menit saja (dulu: exact tiap menit +
            // heartbeat). Fase matahari saat terlihat digambar loop frame
            // 30fps, jadi tick latar hanya untuk cuaca/lokasi berkala.
            // v3.5.4 RTC (bukan RTC_WAKEUP): tick tidak membangunkan
            // CPU saat layar mati; job persisten + refresh saat
            // wallpaper terlihat menutup kesegarannya.
            alarms.setInexactRepeating(AlarmManager.RTC,
                now+15*60_000L,
                AlarmManager.INTERVAL_FIFTEEN_MINUTES,pi(app,REQ_TICK));
            alarms.cancel(pi(app,REQ_HEART));
            installed=true;
        }
        if(jobs!=null&&(force||jobs.getPendingJob(JOB_ID)==null)){
            try{ int r=jobs.schedule(new JobInfo.Builder(JOB_ID,
                    new ComponentName(app,LiveJobService.class))
                    // jendela flex 5 mnt: sistem boleh mengelompokkan
                    // job dengan kerja latar lain (hemat baterai)
                    .setPeriodic(15*60_000L,5*60_000L).setPersisted(true)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build());
                if(r==JobScheduler.RESULT_SUCCESS)installed=true;
            }catch(Throwable ignored){}
        }else if(jobs!=null)installed=true;
        // v3.8.7 stempel sukses hanya bila benar terpasang;
        // gagal tidak terkunci throttle 6 jam
        if(installed)
            app.getSharedPreferences("sailfish_wallpaper",Context.MODE_PRIVATE)
                .edit().putLong("lastScheduleAt",now).apply();
    }
    /** Satu tick latar: segarkan data, catat waktu, minta wallpaper redraw. */
    public static void tick(final Context ctx){ tick(ctx,null); }
    /** Live seperti Bus Radar/Teman Saenghwal: tiap menit fase matahari
     *  dihitung ulang dan wallpaper digambar ulang; cuaca/lokasi setempat
     *  disegarkan sendiri di latar (cache 10 menit) lalu digambar ulang
     *  lagi begitu data baru tiba. Pengguna tidak perlu refresh manual. */
    public static void tick(final Context ctx,final Runnable done){
        final Context app=ctx.getApplicationContext();
        if(!isWallpaperActive(app)){
            // wallpaper sudah diganti: jangan bangunkan HP selamanya
            cancelAll(app);
            if(done!=null)done.run();
            return;
        }
        app.getSharedPreferences("sailfish_wallpaper",Context.MODE_PRIVATE)
            .edit().putLong("lastTick",System.currentTimeMillis()).apply();
        schedule(app);
        redraw(app); // fase matahari menit ini langsung tampil
        Weather.refreshAsync(app,()->{ redraw(app); if(done!=null)done.run(); });
    }
    private static void redraw(Context app){
        Intent i=new Intent(ACTION_REDRAW); i.setPackage(app.getPackageName());
        app.sendBroadcast(i);
    }
    public static long lastTick(Context c){
        return c.getSharedPreferences("sailfish_wallpaper",Context.MODE_PRIVATE)
            .getLong("lastTick",0);
    }
}
