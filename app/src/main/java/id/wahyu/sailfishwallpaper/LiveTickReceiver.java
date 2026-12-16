package id.wahyu.sailfishwallpaper;
import android.content.*;

/** Penerima tick per menit + boot/ganti jam/zona waktu (seperti Bus Radar). */
public final class LiveTickReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){
        // data cuaca/lokasi diperbarui di latar; goAsync agar proses tidak
        // dibunuh sebelum selesai (dibatasi Weather sendiri).
        final PendingResult pr=goAsync();
        LiveScheduler.tick(c,()->{ try{pr.finish();}catch(Throwable ignored){} });
    }
}
