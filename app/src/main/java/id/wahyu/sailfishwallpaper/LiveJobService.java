package id.wahyu.sailfishwallpaper;
import android.app.job.*;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/** Lapis cadangan JobScheduler persisten 15 menit (hidup sesudah boot,
 *  tidak bergantung rantai alarm) — pola yang sama dengan Bus Radar. */
public final class LiveJobService extends JobService {
    private final android.os.Handler handler=
        new android.os.Handler(android.os.Looper.getMainLooper());
    /** Keadaan satu job: flag selesai atomik + watchdog-nya. */
    private static final class JobState {
        final AtomicBoolean finished=new AtomicBoolean(false);
        Runnable watchdog;
    }
    // v4.0.22 audit lanjutan: semua transisi job diserialkan
    // di main thread. Dulu finish dipanggil dari thread
    // refresh latar dan balapan dengan watchdog/onStopJob di
    // main: jobFinished bisa dobel, dan onStopJob selalu
    // minta reschedule walau job sudah selesai. Sekarang
    // finish diposting ke main, flag per job atomik, dan
    // reschedule hanya untuk job yang masih aktif dan belum
    // selesai. Map hanya disentuh di main thread.
    private final Map<JobParameters,JobState> active=
        new IdentityHashMap<>();
    @Override public boolean onStartJob(JobParameters p){
        // v3.6.0 audit: jangan menggantung job tanpa batas bila
        // rantai jaringan lambat; 25 dtk lalu selesai (refresh
        // tetap jalan, job periodik berikutnya menutup).
        // v3.7.5: watchdog terikat JobParameters-nya sendiri, job
        // yang tumpang tindih tidak saling membatalkan.
        final JobState state=new JobState();
        active.put(p,state);
        final Runnable finish=()->handler.post(()->{
            if(!state.finished.compareAndSet(false,true))return;
            active.remove(p);
            if(state.watchdog!=null)
                handler.removeCallbacks(state.watchdog);
            try{jobFinished(p,false);}catch(Throwable ignored){}
        });
        state.watchdog=finish;
        handler.postDelayed(finish,25000);
        LiveScheduler.tick(this,finish);
        return true; // selesai async sesudah cuaca latar beres
    }
    @Override public boolean onStopJob(JobParameters p){
        // Hanya job yang masih aktif dan belum selesai yang
        // minta dijadwal ulang (backoff bawaan JobScheduler).
        // Job yang sudah finish / tidak dikenal: jangan
        // reschedule, dan finish telat dari refresh tidak
        // boleh memanggil jobFinished sesudah stop.
        JobState state=active.remove(p);
        if(state==null||!state.finished.compareAndSet(false,true))
            return false;
        if(state.watchdog!=null)
            handler.removeCallbacks(state.watchdog);
        return true;
    }
}
