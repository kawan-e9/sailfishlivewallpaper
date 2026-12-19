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
    /** Kerja latar hanya bila wallpaper ini benar-benar terpasang,
     *  supaya HP tidak dibangunkan selamanya setelah pengguna
     *  mengganti wallpaper lain. */
    public static boolean isWallpaperActive(Context c){
        try{
            WallpaperManager wm=(WallpaperManager)c.getSystemService(Context.WALLPAPER_SERVICE);
            if(wm!=null){
                // v4.0.22 cocokkan PACKAGE + class: instalasi
                // berdampingan (v4.0.11 / .test) class-nya sama,
                // dulu tick paket ini hidup padahal wallpaper
                // aktif milik paket sebelah.
                if(matches(c,wm.getWallpaperInfo()))return true;
                // wallpaper layar kunci saja juga dihitung
                if(Build.VERSION.SDK_INT>=27
                        &&matches(c,wm.getWallpaperInfo(
                            WallpaperManager.FLAG_LOCK)))return true;
            }
            // widget saja (tanpa wallpaper): data widget tetap
            // harus segar, jadi tick latar tetap jalan.
            // v4.0.29 sepuluh varian widget: varian mana
            // pun terpasang menjaga data tetap segar.
            return SailfishWidgetProvider.anyInstalled429(c);
        }catch(Throwable t){ return false; }
    }
    private static boolean matches(Context c,WallpaperInfo info){
        return info!=null&&info.getComponent()!=null
            &&c.getPackageName().equals(
                info.getComponent().getPackageName())
            &&SailfishWallpaperService.class.getName()
                .equals(info.getComponent().getClassName());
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
            .remove("lastScheduleAt").remove("nextAlarmAt").apply(); }catch(Throwable ignored){}
    }
    public static void schedule(Context ctx){ schedule(ctx,false); }
    // v4.0.53 schedule/tick async terkoalesi: IPC
    // WallpaperManager/Alarm/Job + scan widget dulu sinkron
    // di main thread (onResume/visibility/boot) = hang
    // sesaat saat panel dibuka, apalagi saver OriginOS.
    private static boolean schedPending453=false;
    private static boolean schedForce453=false;
    /** v3.7.5: pemasangan alarm/job di-throttle (lihat
     *  LiveLogic.shouldReschedule). force=true hanya untuk
     *  boot/ganti paket/ganti jam/zona waktu. */
    public static void schedule(Context ctx,boolean force){
        final Context app=ctx.getApplicationContext();
        synchronized(LiveScheduler.class){
            schedForce453|=force;
            if(schedPending453)return;
            schedPending453=true;
        }
        LiveEngine.postBackground453(()->{
            boolean f;
            synchronized(LiveScheduler.class){
                f=schedForce453;
                schedForce453=false;
                schedPending453=false;
            }
            try{ scheduleInternal(app,f); }
            catch(Throwable ignored){}
        });
    }
    private static void scheduleInternal(Context ctx,boolean force){
        Context app=ctx.getApplicationContext();
        if(!isWallpaperActive(app)){ cancelAll(app); return; }
        long now=System.currentTimeMillis();
        AlarmManager alarms=(AlarmManager)app.getSystemService(Context.ALARM_SERVICE);
        JobScheduler jobs=(JobScheduler)app.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if(!LiveLogic.shouldReschedule(app.getSharedPreferences(
                "sailfish_wallpaper",Context.MODE_PRIVATE)
                .getLong("lastScheduleAt",0),now,force)){
            // v4.0.22 audit: jalur throttle TIDAK memasang
            // ulang alarm tiap panggilan (dulu alarm terus
            // dimundurkan 15 mnt dan tidak pernah jatuh
            // tempo). Pasang ulang hanya bila waktu alarm
            // tercatat sudah lewat (hilang/terlewat).
            try{
                if(alarms!=null)alarms.cancel(pi(app,REQ_HEART));
                long nextAlarm=app.getSharedPreferences(
                    "sailfish_wallpaper",Context.MODE_PRIVATE)
                    .getLong("nextAlarmAt",0);
                // Hanya pasang ulang bila alarm benar-benar
                // hilang (lewat satu siklus penuh). Memasang
                // ulang tiap nextAlarm lewat membuat tick job /
                // visibilitas terus memundurkan alarm 15 menit
                // sehingga alarm tidak pernah jatuh tempo.
                if(alarms!=null&&(nextAlarm==0
                        ||nextAlarm<=now-15*60_000L)){
                    alarms.setInexactRepeating(AlarmManager.RTC,
                        now+15*60_000L,
                        AlarmManager.INTERVAL_FIFTEEN_MINUTES,
                        pi(app,REQ_TICK));
                    app.getSharedPreferences("sailfish_wallpaper",
                        Context.MODE_PRIVATE).edit()
                        .putLong("nextAlarmAt",now+15*60_000L).apply();
                }
            }catch(Throwable ignored){}
            // v3.8.7 job hilang di tengah jalan (OEM killer)
            // dipasang ulang saja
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
        try{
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
        }catch(Throwable ignored){}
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
                .edit().putLong("lastScheduleAt",now)
                .putLong("nextAlarmAt",now+15*60_000L).apply();
    }
    /** Satu tick latar: segarkan data, catat waktu, minta wallpaper redraw. */
    public static void tick(final Context ctx){ tick(ctx,null); }
    /** Live seperti Bus Radar/Teman Saenghwal: tiap menit fase matahari
     *  dihitung ulang dan wallpaper digambar ulang; cuaca/lokasi setempat
     *  disegarkan sendiri di latar (cache 10 menit) lalu digambar ulang
     *  lagi begitu data baru tiba. Pengguna tidak perlu refresh manual. */
    public static void tick(final Context ctx,final Runnable done){
        // v4.0.53 tick di latar (IPC aktif/schedule/broadcast
        // tidak lagi memblokir main thread receiver/job)
        LiveEngine.postBackground453(()->tickInternal453(ctx,done));
    }
    private static void tickInternal453(
            final Context ctx,final Runnable done){
        final Context app=ctx.getApplicationContext();
        if(!isWallpaperActive(app)){
            // wallpaper sudah diganti: jangan bangunkan HP selamanya
            cancelAll(app);
            if(done!=null)done.run();
            return;
        }
        try{ app.getSharedPreferences("sailfish_wallpaper",Context.MODE_PRIVATE)
            .edit().putLong("lastTick",System.currentTimeMillis()).apply();
        }catch(Throwable ignored){}
        try{ schedule(app); }catch(Throwable ignored){}
        try{ redraw(app); }catch(Throwable ignored){}
        try{
            Weather.refreshAsync(app,()->{
                try{ redraw(app); }catch(Throwable ignored){}
                if(done!=null)done.run();
            });
        }catch(Throwable t){ if(done!=null)done.run(); }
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
