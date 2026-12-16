package id.wahyu.sailfishwallpaper;
import android.app.job.*;

/** Lapis cadangan JobScheduler persisten 15 menit (hidup sesudah boot,
 *  tidak bergantung rantai alarm) — pola yang sama dengan Bus Radar. */
public final class LiveJobService extends JobService {
    @Override public boolean onStartJob(JobParameters p){
        LiveScheduler.tick(this,()->jobFinished(p,false));
        return true; // selesai async sesudah cuaca latar beres
    }
    @Override public boolean onStopJob(JobParameters p){ return false; }
}
