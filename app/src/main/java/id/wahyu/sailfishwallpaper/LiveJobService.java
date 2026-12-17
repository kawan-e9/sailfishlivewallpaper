package id.wahyu.sailfishwallpaper;
import android.app.job.*;

/** Lapis cadangan JobScheduler persisten 15 menit (hidup sesudah boot,
 *  tidak bergantung rantai alarm) — pola yang sama dengan Bus Radar. */
public final class LiveJobService extends JobService {
    private final android.os.Handler handler=
        new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable watchdog;
    private JobParameters current;
    private boolean finished;
    @Override public boolean onStartJob(JobParameters p){
        // v3.6.0 audit: jangan menggantung job tanpa batas bila
        // rantai jaringan lambat; 25 dtk lalu selesai (refresh
        // tetap jalan, job periodik berikutnya menutup).
        // v3.7.5: watchdog terikat JobParameters-nya sendiri, job
        // yang tumpang tindih tidak saling membatalkan.
        current=p; finished=false;
        final Runnable finish=()->{
            if(current!=p||finished)return;
            finished=true;
            handler.removeCallbacks(watchdog);
            try{jobFinished(p,false);}catch(Throwable ignored){}
        };
        watchdog=finish;
        handler.postDelayed(finish,25000);
        LiveScheduler.tick(this,finish);
        return true; // selesai async sesudah cuaca latar beres
    }
    @Override public boolean onStopJob(JobParameters p){
        // v3.8.7 stop job lama tidak membatalkan watchdog job baru
        if(current==p){
            if(watchdog!=null)handler.removeCallbacks(watchdog);
            finished=true;
        }
        // sistem menghentikan (mis. jaringan hilang): minta dijadwal
        // ulang dengan backoff bawaan JobScheduler, bukan hilang
        return true;
    }
}
