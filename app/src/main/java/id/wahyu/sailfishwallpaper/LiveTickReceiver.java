package id.wahyu.sailfishwallpaper;
import android.content.*;

/** Penerima tick 15 menit + boot/ganti jam/zona waktu (seperti Bus Radar). */
public final class LiveTickReceiver extends BroadcastReceiver {
    private static final android.os.Handler HANDLER=
        new android.os.Handler(android.os.Looper.getMainLooper());
    @Override public void onReceive(Context c,Intent i){
        // data cuaca/lokasi diperbarui di latar; goAsync agar proses
        // tidak dibunuh sebelum selesai. v3.6.0 audit: rantai
        // provider bisa jauh melewati batas broadcast (~10 dtk) ->
        // watchdog 9 dtk, refresh tetap jalan di thread-nya dan
        // tick berikutnya/job persisten menutup kesegarannya.
        String a=i==null?null:i.getAction();
        boolean force=a!=null&&!LiveScheduler.ACTION_TICK.equals(a);
        if(force)LiveScheduler.schedule(c,true); // boot/paket/jam/zona
        final PendingResult pr=goAsync();
        final boolean[] done={false};
        final Runnable[] finishRef=new Runnable[1];
        final Runnable finish=()->{
            synchronized(done){ if(done[0])return; done[0]=true; }
            HANDLER.removeCallbacks(finishRef[0]); // jangan menahan receiver
            try{pr.finish();}catch(Throwable ignored){}
        };
        finishRef[0]=finish;
        HANDLER.postDelayed(finish,9000);
        // v4.0.22 JANGAN update widget sebelum refresh: itu
        // menampilkan data basi sekaligus menyalakan throttle
        // 60 dtk sehingga update data baru sesudah refresh
        // tertahan. Widget di-update force di LiveEngine
        // .finish() begitu refresh selesai.
        LiveScheduler.tick(c,finish);
    }
}
