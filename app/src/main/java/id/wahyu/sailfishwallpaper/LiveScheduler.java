package id.wahyu.sailfishwallpaper;
import android.app.*;
import android.app.job.*;
import android.content.*;
import android.os.Build;
import java.util.Calendar;

/** Kerangka update latar belakang seperti Eumseong Bus Radar (live widget):
 *  alarm tepat tiap pergantian menit + heartbeat inexact 15 menit +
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
    public static boolean exactAlarmAllowed(Context c){
        if(Build.VERSION.SDK_INT<31)return true;
        AlarmManager a=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        return a!=null&&a.canScheduleExactAlarms();
    }
    public static void schedule(Context ctx){
        Context app=ctx.getApplicationContext();
        AlarmManager alarms=(AlarmManager)app.getSystemService(Context.ALARM_SERVICE);
        JobScheduler jobs=(JobScheduler)app.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if(alarms!=null){
            Calendar next=Calendar.getInstance();
            next.set(Calendar.SECOND,2); next.set(Calendar.MILLISECOND,0);
            next.add(Calendar.MINUTE,1);
            long at=next.getTimeInMillis();
            try{
                if(exactAlarmAllowed(app))
                    alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi(app,REQ_TICK));
                else
                    alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi(app,REQ_TICK));
            }catch(Throwable t){
                try{alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi(app,REQ_TICK));}
                catch(Throwable ignored){}
            }
            alarms.setInexactRepeating(AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis()+15*60_000L,
                AlarmManager.INTERVAL_FIFTEEN_MINUTES,pi(app,REQ_HEART));
        }
        if(jobs!=null&&jobs.getPendingJob(JOB_ID)==null){
            try{ jobs.schedule(new JobInfo.Builder(JOB_ID,
                    new ComponentName(app,LiveJobService.class))
                    .setPeriodic(15*60_000L).setPersisted(true)
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build());
            }catch(Throwable ignored){}
        }
    }
    /** Satu tick latar: segarkan data, catat waktu, minta wallpaper redraw. */
    public static void tick(final Context ctx){ tick(ctx,null); }
    /** Live seperti Bus Radar/Teman Saenghwal: tiap menit fase matahari
     *  dihitung ulang dan wallpaper digambar ulang; cuaca/lokasi setempat
     *  disegarkan sendiri di latar (cache 10 menit) lalu digambar ulang
     *  lagi begitu data baru tiba. Pengguna tidak perlu refresh manual. */
    public static void tick(final Context ctx,final Runnable done){
        final Context app=ctx.getApplicationContext();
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
