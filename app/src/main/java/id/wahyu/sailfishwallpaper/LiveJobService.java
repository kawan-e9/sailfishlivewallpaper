package id.wahyu.sailfishwallpaper;
import android.app.job.*;

/** Lapis cadangan JobScheduler persisten 15 menit (hidup sesudah boot,
 *  tidak bergantung rantai alarm) — pola yang sama dengan Bus Radar. */
public final class LiveJobService extends JobService {
    private final android.os.Handler handler=
        new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable watchdog;
    @Override public boolean onStartJob(JobParameters p){
        // v3.6.0 audit: jangan menggantung job tanpa batas bila
        // rantai jaringan lambat; 25 dtk lalu selesai (refresh
        // tetap jalan, job periodik berikutnya menutup).
        final boolean[] done={false};
        final Runnable finish=()->{
            synchronized(done){ if(done[0])return; done[0]=true; }
            if(watchdog!=null)handler.removeCallbacks(watchdog);
            try{jobFinished(p,false);}catch(Throwable ignored){}
        };
        watchdog=finish;
        handler.postDelayed(finish,25000);
        LiveScheduler.tick(this,finish);
        return true; // selesai async sesudah cuaca latar beres
    }
    @Override public boolean onStopJob(JobParameters p){
        if(watchdog!=null)handler.removeCallbacks(watchdog);
        return false;
    }
}
