package id.wahyu.sailfishwallpaper;
import android.content.*;

/** Penerima tick per menit + boot/ganti jam/zona waktu (seperti Bus Radar). */
public final class LiveTickReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){
        // data cuaca/lokasi diperbarui di latar; goAsync agar proses
        // tidak dibunuh sebelum selesai. v3.6.0 audit: rantai
        // provider bisa jauh melewati batas broadcast (~10 dtk) ->
        // watchdog 9 dtk, refresh tetap jalan di thread-nya dan
        // tick berikutnya/job persisten menutup kesegarannya.
        final PendingResult pr=goAsync();
        final boolean[] done={false};
        final Runnable finish=()->{
            synchronized(done){ if(done[0])return; done[0]=true; }
            try{pr.finish();}catch(Throwable ignored){}
        };
        new android.os.Handler(android.os.Looper.getMainLooper())
            .postDelayed(finish,9000);
        LiveScheduler.tick(c,finish);
    }
}
