package id.wahyu.sailfishwallpaper;
import android.app.KeyguardManager;
import android.content.*;
import android.graphics.Canvas;
import android.os.*;
import android.service.wallpaper.WallpaperService;
import android.view.*;
import android.view.Choreographer;
import java.util.*;

public final class SailfishWallpaperService extends WallpaperService {
    // v4.0.22 audit lanjutan: sistem bisa membuat beberapa
    // engine sekaligus (wallpaper aktif + pratinjau pemilih);
    // dulu hanya engine terakhir yang disimpan, trim memori
    // melewatkan engine lain. Sekarang semua engine hidup
    // disimpan, di-trim semua, dan dicabut saat destroy.
    private final Set<SailfishEngine> engines=
        Collections.synchronizedSet(new HashSet<>());
    @Override public Engine onCreateEngine(){
        SailfishEngine e=new SailfishEngine();
        engines.add(e); return e; }
    @Override public void onTrimMemory(int level){
        super.onTrimMemory(level);
        // v4.0.7 recycle bitmap di thread render, jangan
        // balapan dengan frame yang sedang menggambar
        List<SailfishEngine> copy;
        synchronized(engines){ copy=new ArrayList<>(engines); }
        for(SailfishEngine e:copy)e.postTrimMemory();
    }
    private final class SailfishEngine extends Engine {
        private volatile SceneRenderer renderer;
        private PowerManager powerManager; // di-cache, bukan per frame
        private Choreographer choreographer; // thread render saja
        // v4.0.7 MESIN LANCAR: frame loop + draw di thread
        // render khusus. Dulu di main thread: berebut dengan
        // UI launcher, GC, dan penulisan prefs refresh ->
        // frame telat tidak teratur (patah-patah), padahal
        // pratinjau aplikasi mulus.
        private HandlerThread renderThread;
        private Handler renderHandler;
        // v4.0.22 audit lanjutan: renderThread/renderHandler/
        // destroyed dijaga satu lock. Dulu ensureRenderThread/
        // postRender tanpa sinkronisasi: dua thread bisa membuat
        // dua thread render (satu bocor), dan postRender sesudah
        // onDestroy menghidupkan lagi thread render engine yang
        // sudah hancur (renderer sudah di-release).
        private final Object renderLock=new Object();
        private boolean destroyed=false; // dijaga renderLock
        private boolean isDestroyedEngine(){
            synchronized(renderLock){ return destroyed; }
        }
        private void ensureRenderThread(){
            synchronized(renderLock){
                if(destroyed||renderHandler!=null)return;
                renderThread=new HandlerThread("sailfish-render",
                    android.os.Process.THREAD_PRIORITY_DISPLAY);
                renderThread.start();
                renderHandler=new Handler(renderThread.getLooper());
            }
        }
        /** Post ke thread render; false bila engine sudah
         *  destroy (tidak menghidupkan thread lagi). Posting
         *  di dalam lock supaya tidak menyalip onDestroy:
         *  runnable yang diterima selalu antre sebelum
         *  runnable release di onDestroy. */
        private boolean postRender(Runnable r){
            synchronized(renderLock){
                if(destroyed)return false;
                if(renderHandler==null){
                    renderThread=new HandlerThread("sailfish-render",
                        android.os.Process.THREAD_PRIORITY_DISPLAY);
                    renderThread.start();
                    renderHandler=new Handler(
                        renderThread.getLooper());
                }
                return renderHandler.post(r);
            }
        }
        /** Seperti postRender tapi tidak membuat thread baru
         *  hanya untuk berhenti/trim. */
        private boolean postRenderIfAlive(Runnable r){
            synchronized(renderLock){
                if(destroyed||renderHandler==null)return false;
                return renderHandler.post(r);
            }
        }
        void postTrimMemory(){
            if(isDestroyedEngine())return;
            if(postRenderIfAlive(()->{
                if(renderer!=null)renderer.trimMemory();
            }))return;
            // Thread render belum pernah dibuat: tidak ada frame
            // yang balapan, trim langsung aman. Di dalam lock
            // yang sama dengan penanda destroyed onDestroy,
            // supaya trim tidak menyalip release renderer.
            synchronized(renderLock){
                if(!destroyed&&renderHandler==null&&renderer!=null)
                    renderer.trimMemory();
            }
        }
        // pacing adaptif: EMA waktu draw + target 60/30 rata
        private double drawEmaMs=0;
        private long adaptiveTargetNs=16_666_667L;
        private long adaptiveSinceNs=0;
        // ditulis onSurfaceCreated (main), dibaca/diubah draw (render)
        private volatile boolean hwCanvasOk=true;
        private volatile int hwNullStreak=0;
        private int drawFailStreak=0; // thread render saja
        // v3.7.5 latar joss: visibilitas dan surface dipisah. Dulu
        // onSurfaceDestroyed ikut mengosongkan visible, jadi surface
        // yang dibuat lagi (rotasi/ganti launcher/split-screen) tidak
        // pernah menghidupkan loop sampai visibilitas berubah lagi.
        private volatile boolean visible, surfaceAlive, screenOn=true;
        // v4.0.30 super wallpaper: keadaan kunci + awal
        // animasi buka kunci (monoton ms). unlockStart430=0
        // berarti tidak sedang beranimasi.
        private volatile boolean keyguardLocked430=false;
        private volatile long unlockStart430=0;
        private boolean isKeyguardLocked430(){
            try{ KeyguardManager km=(KeyguardManager)
                    getSystemService(KEYGUARD_SERVICE);
                return km!=null&&km.isKeyguardLocked();
            }catch(Throwable t){ return false; }
        }
        private void applySuperProgress430(long nowMs){
            if(renderer==null)return;
            if(isPreview()){ renderer.setSuperProgress(1f); return; }
            if(keyguardLocked430){ renderer.setSuperProgress(0f); return; }
            long start=unlockStart430;
            if(start<=0){ renderer.setSuperProgress(1f); return; }
            double pr=LiveLogic.superProgress430(nowMs-start,1200L);
            renderer.setSuperProgress((float)pr);
            if(pr>=1.0)unlockStart430=0;
        }
        private volatile boolean loopRunning; // dibaca thread lain
        // anti loop ganda: start/stop/frame semua diserialkan
        // di thread render + removeFrameCallback sebelum post,
        // jadi hanya satu rantai frame yang pernah hidup.
        private volatile long lastRefreshCheck=0;
        private boolean powerSave=false; private long powerSaveCheckedNs=0;
        // konteks perangkat: baterai lemah/hemat saja.
        // Sensor cahaya dibuang v4.0.21 (takut ngedim/flicker).
        private long batteryCheckedNs=0;
        private float batterySaver=0f;
        private final SharedPreferences.OnSharedPreferenceChangeListener prefListener=
            (sp,key)->{
                // Loop frame yang jalan menggambar data baru di frame
                // berikutnya (<33 mdtk); draw() ekstra per kunci prefs
                // yang ditulis refresh hanya membuang baterai. Hanya
                // hidupkan loop bila ia mati padahal harus jalan.
                if(visible&&surfaceAlive&&screenOn&&!loopRunning)startLoop();
            };
        private final BroadcastReceiver tickReceiver=new BroadcastReceiver(){
            @Override public void onReceive(Context c,Intent i){
                String a=i==null?null:i.getAction();
                if(Intent.ACTION_SCREEN_OFF.equals(a)){
                    screenOn=false; stopLoop(); // layar mati: nol frame
                    // v4.0.30 layar mati = kunci lagi: bangun
                    // berikutnya mulai close-up layar kunci
                    keyguardLocked430=true; unlockStart430=0;
                    if(renderer!=null&&!isPreview())
                        renderer.setSuperProgress(0f);
                }else if(Intent.ACTION_USER_PRESENT.equals(a)){
                    // v4.0.30 buka kunci: zoom-out ke home
                    keyguardLocked430=false;
                    unlockStart430=System.currentTimeMillis();
                    if(visible&&surfaceAlive&&screenOn)startLoop();
                }else if(Intent.ACTION_SCREEN_ON.equals(a)){
                    screenOn=true;
                    keyguardLocked430=isKeyguardLocked430();
                    if(visible&&surfaceAlive)startLoop();
                }else if(visible&&surfaceAlive&&screenOn&&!loopRunning){
                    startLoop(); // watchdog: tick menghidupkan loop mati
                }
            }
        };
        private Choreographer choreographer(){
            // hanya dipanggil di thread render (Looper sendiri)
            if(choreographer==null)choreographer=Choreographer.getInstance();
            return choreographer;
        }
        /** Idempoten, aman dari thread mana pun: pekerjaan
         *  loop selalu dieksekusi di thread render. */
        private void startLoop(){
            postRender(()->{
                if(isDestroyedEngine()||loopRunning||!visible
                        ||!surfaceAlive||!screenOn||renderer==null)
                    return;
                loopRunning=true;
                baseFrameNs=0; lastDrawNs=0;
                nextDrawNs=0; drawEmaMs=0;
                adaptiveTargetNs=16_666_667L; adaptiveSinceNs=0;
                choreographer().removeFrameCallback(frameCb);
                choreographer().postFrameCallback(frameCb);
            });
        }
        private void stopLoop(){
            // v4.0.22 lewat lock yang sama: dulu cek-null lalu
            // post bisa balapan onDestroy (NPE / post ke thread
            // yang sudah quit).
            postRenderIfAlive(()->{
                loopRunning=false;
                if(choreographer!=null)
                    choreographer.removeFrameCallback(frameCb);
            });
        }
        // v3.0.7: frame mengikuti vsync layar (Choreographer) dan
        // waktu animasi monoton dari frameTimeNanos dipetakan ke
        // wall-clock, jadi gerak kecepatan konstan tidak patah-patah
        // oleh jitter Handler.
        private long baseWallMs=0, baseFrameNs=0;
        // v3.4.9 frame pacing: ukur periode vsync layar (60/90/120Hz)
        // dengan EMA, target 60fps rata dengan toleransi setengah
        // vsync supaya gerak tidak patah-patah di semua refresh rate,
        // dan jam animasi disinkron ulang ke wall-clock bila meleset
        // (mis. sesudah deep sleep) agar matahari/bulan tidak loncat.
        private long lastFrameNs=0, lastDrawNs=0, nextDrawNs=0;
        private long lastVisibleRefreshMs=0;
        private double vsyncNs=16_666_667.0;
        private final Choreographer.FrameCallback frameCb=frameTimeNs->{
            // v4.0.22 audit lanjutan: try/catch/finally. Dulu
            // exception di tengah frame (mis. refreshAsync)
            // membunuh rantai frame permanen padahal
            // loopRunning tetap true, jadi watchdog tidak
            // pernah menghidupkannya lagi. Sekarang exception
            // ditelan dan rantai diposting ulang di finally
            // selama loop memang harus jalan; bila keadaan
            // berhenti, loopRunning dikosongkan konsisten.
            try{
                if(!visible||!surfaceAlive||!screenOn){ loopRunning=false; return; }
                if(baseFrameNs==0){ baseFrameNs=frameTimeNs;
                    baseWallMs=System.currentTimeMillis();
                    lastFrameNs=0; lastDrawNs=0; }
                if(lastFrameNs>0){
                    long d=frameTimeNs-lastFrameNs;
                    // v3.8.7 sampel delta frame panjang (jank/lewat
                    // slot) bukan periode vsync; jangan cemari EMA.
                    if(d>4_000_000L&&d<40_000_000L&&d<vsyncNs*1.5)
                        vsyncNs=vsyncNs*0.85+d*0.15;
                }
                lastFrameNs=frameTimeNs;
                long nowMs=baseWallMs+(frameTimeNs-baseFrameNs)/1_000_000L;
                long wall=System.currentTimeMillis();
                if(Math.abs(wall-nowMs)>500L){
                    baseFrameNs=frameTimeNs; baseWallMs=wall; nowMs=wall;
                }
                // v3.5.9 low-power: mode hemat baterai = 30fps, gerak
                // tetap halus karena delta ter-clamp; offscreen frame
                // berhenti total di onVisibilityChanged.
                float saver=deviceSaver(frameTimeNs);
                // v4.0.7 pacing adaptif: baterai hemat tetap
                // membatasi, selain itu 60 fps bila draw muat,
                // 30 fps RATA bila draw berat berkelanjutan.
                long targetNs=saver>0.65f?66_666_667L
                    :saver>0.3f||isPowerSave(frameTimeNs)
                    ?33_333_333L:adaptiveTargetNs;
                // v3.8.7 accumulator deadline: rata 60 fps di layar
                // 60/90/120/144/165 Hz (dulu 90 Hz -> 45 fps patah,
                // 144 Hz -> ~72 fps boros baterai).
                if(nextDrawNs==0)nextDrawNs=frameTimeNs;
                boolean due=frameTimeNs>=nextDrawNs-(long)(vsyncNs/2);
                if(due){
                    lastDrawNs=frameTimeNs;
                    nextDrawNs=LiveLogic.advanceFrameDeadline(
                        nextDrawNs,frameTimeNs,targetNs,(long)vsyncNs);
                    long drawStartNs=System.nanoTime();
                    draw(nowMs);
                    double drawMs=(System.nanoTime()-drawStartNs)
                        /1_000_000.0;
                    drawEmaMs=LiveLogic.drawEmaUpdate(drawEmaMs,drawMs);
                    if(adaptiveSinceNs==0)adaptiveSinceNs=frameTimeNs;
                    long nextTarget=LiveLogic.adaptiveFrameTargetNs(
                        adaptiveTargetNs,drawEmaMs,
                        (frameTimeNs-adaptiveSinceNs)/1_000_000L);
                    if(nextTarget!=adaptiveTargetNs){
                        adaptiveTargetNs=nextTarget;
                        adaptiveSinceNs=frameTimeNs;
                        nextDrawNs=frameTimeNs+nextTarget;
                    }
                    if(nowMs-lastRefreshCheck>=60_000L){
                        lastRefreshCheck=nowMs;
                        Weather.refreshAsync(SailfishWallpaperService.this,null);
                    }
                }
            }catch(Throwable ignored){
                // satu frame gagal tidak mematikan loop
            }finally{
                if(loopRunning&&visible&&surfaceAlive&&screenOn
                        &&!isDestroyedEngine()){
                    // satu rantai frame saja: callback basi dari
                    // transisi Terapkan/onSurfaceChanged tidak
                    // memposting loop kedua
                    try{ choreographer().postFrameCallback(
                        this.frameCb); }
                    catch(Throwable t){ loopRunning=false; }
                }else loopRunning=false;
            }
        };
        @Override public void onCreate(SurfaceHolder h){
            super.onCreate(h); setTouchEventsEnabled(false); // v4.0.23 sentuh dibuang
            try{
                PowerManager pm=(PowerManager)getSystemService(POWER_SERVICE);
                screenOn=pm==null||pm.isInteractive();
            }catch(Throwable ignored){ screenOn=true; }
            ensureRenderThread(); // v4.0.7 thread render khusus
            renderer=new SceneRenderer(SailfishWallpaperService.this);
            // v4.0.30 mulai dari keadaan kunci sebenarnya
            keyguardLocked430=!isPreview()&&isKeyguardLocked430();
            renderer.setSuperProgress(keyguardLocked430?0f:1f);
            renderer.prewarmBitmaps(); // v3.9.0 decode latar
            // kerangka latar ala Bus Radar: tick per menit + heartbeat + job
            // v4.0.22 engine pratinjau (pemilih wallpaper) tidak
            // boleh memasang/membatalkan scheduler: schedule()
            // membatalkan alarm/job bila wallpaper belum aktif,
            // jadi sekadar membuka pratinjau bisa mematikan
            // update latar wallpaper yang sedang terpasang.
            if(!isPreview())
                LiveScheduler.schedule(SailfishWallpaperService.this);
            lastRefreshCheck=System.currentTimeMillis();
            // visibilitas pertama sesudah ini tidak mengulang
            // schedule+refresh yang baru saja dilakukan onCreate
            lastVisibleRefreshMs=lastRefreshCheck;
            Weather.refreshAsync(SailfishWallpaperService.this,null);
            try{
                IntentFilter f=new IntentFilter(LiveScheduler.ACTION_REDRAW);
                f.addAction(Intent.ACTION_SCREEN_OFF);
                f.addAction(Intent.ACTION_SCREEN_ON);
                f.addAction(Intent.ACTION_USER_PRESENT);
                if(Build.VERSION.SDK_INT>=33)
                    registerReceiver(tickReceiver,f,
                        Context.RECEIVER_NOT_EXPORTED);
                else
                    registerReceiver(tickReceiver,f);
            }catch(Throwable ignored){}
            try{ getSharedPreferences("sailfish_wallpaper",MODE_PRIVATE)
                .registerOnSharedPreferenceChangeListener(prefListener);
            }catch(Throwable ignored){}
            if(visible&&surfaceAlive&&screenOn)startLoop();
        }
        /** Faktor hemat perangkat, dicek maks 1x/10 dtk:
         *  baterai lemah tidak charging / mode hemat. */
        private float deviceSaver(long frameTimeNs){
            if(batteryCheckedNs!=0
                    &&frameTimeNs-batteryCheckedNs<10_000_000_000L)
                return batterySaver;
            batteryCheckedNs=frameTimeNs;
            try{
                Intent bi=registerReceiver(null,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                int level=-1; boolean charging=false;
                if(bi!=null){
                    int lv=bi.getIntExtra(
                        BatteryManager.EXTRA_LEVEL,-1);
                    int sc=bi.getIntExtra(
                        BatteryManager.EXTRA_SCALE,100);
                    if(lv>=0&&sc>0)level=lv*100/sc;
                    int st=bi.getIntExtra(
                        BatteryManager.EXTRA_STATUS,-1);
                    charging=st==BatteryManager.BATTERY_STATUS_CHARGING
                        ||st==BatteryManager.BATTERY_STATUS_FULL;
                }
                batterySaver=LiveLogic.batterySaverFactor(level,
                    charging,isPowerSave(frameTimeNs));
            }catch(Throwable t){ batterySaver=0f; }
            return batterySaver;
        }
        @Override public void onVisibilityChanged(boolean v){
            visible=v;
            if(v&&!isPreview()){
                // v4.0.30 kembali ke layar kunci = close-up;
                // terlihat tanpa kunci sesudah close-up tanpa
                // USER_PRESENT (OEM tertentu) = mulai zoom-out
                boolean locked=isKeyguardLocked430();
                if(locked){ keyguardLocked430=true;
                    unlockStart430=0;
                    if(renderer!=null)renderer.setSuperProgress(0f);
                }else if(keyguardLocked430){
                    keyguardLocked430=false;
                    unlockStart430=System.currentTimeMillis();
                }
            }
            if(v){ // v3.8.7 toggle visibilitas beruntun (buka-tutup
                   // panel/launcher) tidak memukul IPC+refresh tiap
                   // kali; loop frame tetap hidup seketika.
                   long nowV=System.currentTimeMillis();
                   if(nowV-lastVisibleRefreshMs>=10_000L){
                       lastVisibleRefreshMs=nowV;
                       if(!isPreview()) // pratinjau: jangan sentuh scheduler
                           LiveScheduler.schedule(SailfishWallpaperService.this);
                       lastRefreshCheck=nowV;
                       Weather.refreshAsync(SailfishWallpaperService.this,null);
                   }
                   startLoop(); }
            else stopLoop(); // offscreen: frame berhenti total
        }
        // v3.6.0 audit: surface hancur lalu dibuat lagi (rotasi,
        // ganti launcher, split-screen) dulu mematikan loop frame
        // permanen sampai visibilitas berubah. Sekarang hidup lagi.
        @Override public void onSurfaceCreated(SurfaceHolder h){
            super.onSurfaceCreated(h);
            surfaceAlive=true;
            hwCanvasOk=true; hwNullStreak=0;
            startLoop(); // watchdog: surface baru = loop hidup lagi
        }
        @Override public void onSurfaceChanged(SurfaceHolder h,int f,int w,int ht){
            super.onSurfaceChanged(h,f,w,ht);
            surfaceAlive=true;
            // v4.0.7 ukuran surface diterapkan di thread
            // render (draw juga menerapkannya tiap frame)
            if(renderer!=null)postRender(
                ()->renderer.setSurfaceSize(w,ht));
            // v3.8.7 loop yang jalan menggambar ukuran baru di
            // frame berikutnya; draw() langsung di sini dulu
            // membuat frame dobel di luar pacing.
            if(visible&&screenOn&&!loopRunning)startLoop();
        }
        @Override public void onOffsetsChanged(float x,float y,float xs,float ys,int xp,int yp){
            // v2.7.3: parallax geser halaman dibuang total, wallpaper diam
        }
        @Override public void onTouchEvent(MotionEvent e){
            // v4.0.23 efek sentuh/parallax DIBUANG total.
            super.onTouchEvent(e);
        }
        @Override public void onDestroy(){
            visible=false; surfaceAlive=false; loopRunning=false;
            engines.remove(this);
            // v4.0.22 tandai destroyed + cabut handler/thread
            // di dalam lock dulu: postRender/startLoop yang
            // balapan sesudah ini ditolak, tidak menghidupkan
            // thread render engine mati.
            Handler h; HandlerThread t;
            synchronized(renderLock){
                if(destroyed){ super.onDestroy(); return; }
                destroyed=true;
                h=renderHandler; t=renderThread;
                renderHandler=null; renderThread=null;
            }
            // v4.0.7 berhenti + release bitmap di thread
            // render, baru thread dimatikan (tidak balapan
            // recycle vs frame yang sedang menggambar).
            // Runnable yang sudah antre sebelum destroy tetap
            // jalan sebelum release ini (urutan antrean sama).
            if(h!=null){
                h.post(()->{
                    loopRunning=false;
                    if(choreographer!=null)
                        choreographer.removeFrameCallback(frameCb);
                    if(renderer!=null)renderer.release();
                });
                if(t!=null)t.quitSafely();
            }else if(renderer!=null)renderer.release();
            try{ unregisterReceiver(tickReceiver); }catch(Throwable ignored){}
            try{ getSharedPreferences("sailfish_wallpaper",MODE_PRIVATE)
                .unregisterOnSharedPreferenceChangeListener(prefListener); }catch(Throwable ignored){}
            super.onDestroy();
        }
        @Override public void onSurfaceDestroyed(SurfaceHolder h){
            // visible TIDAK dikosongkan: itu keadaan wallpaper, bukan
            // surface. Surface berikutnya menghidupkan loop lagi.
            surfaceAlive=false;
            stopLoop(); super.onSurfaceDestroyed(h);
        }
        /** Cek mode hemat baterai adalah IPC ke system server; dulu
         *  dipanggil tiap frame. Sekarang maks 1x per 5 dtk. */
        private boolean isPowerSave(long frameTimeNs){
            if(powerSaveCheckedNs!=0
                    &&frameTimeNs-powerSaveCheckedNs<5_000_000_000L)
                return powerSave;
            powerSaveCheckedNs=frameTimeNs;
            try{
                if(powerManager==null)
                    powerManager=(PowerManager)getSystemService(POWER_SERVICE);
                powerSave=powerManager!=null&&powerManager.isPowerSaveMode();
            }catch(Throwable t){ powerSave=false; }
            return powerSave;
        }
        private void draw(){ draw(System.currentTimeMillis()); }
        private void draw(long now){
            // jangan lock+post buffer kosong bila belum ada
            // renderer: itu kedip hitam 60x/detik
            if(!surfaceAlive||renderer==null)return;
            SurfaceHolder holder=null; Canvas c=null;
            try{ holder=getSurfaceHolder(); }catch(Throwable t){ return; }
            if(holder==null)return;
            try{
                // v4.0.7 canvas HARDWARE (GPU): penyebab utama
                // patah-patah wallpaper terpasang adalah
                // lockCanvas() software CPU full-screen,
                // sedangkan pratinjau aplikasi sudah GPU.
                // minSdk 26 = lockHardwareCanvas tersedia;
                // gagal sekali -> fallback software permanen.
                if(hwCanvasOk){
                    try{ c=holder.lockHardwareCanvas(); }
                    catch(Throwable t){ hwCanvasOk=false; c=null; }
                    // v4.0.21 canvas hardware sesekali null
                    // (surface transisi) jangan langsung campur
                    // software frame itu juga: pergantian jalur
                    // render antar-frame terlihat flicker.
                    // Lewati frame; 3x beruntun baru fallback
                    // software permanen.
                    if(c==null&&hwCanvasOk){
                        if(++hwNullStreak<3)return;
                        hwCanvasOk=false;
                    }else hwNullStreak=0;
                }
                if(c==null)c=holder.lockCanvas();
                if(c==null)return;
                renderer.setDeviceContext(batterySaver);
                applySuperProgress430(now); // v4.0.30 zoom kunci->home
                renderer.draw(c,c.getWidth(),c.getHeight(),now,
                    Weather.code(SailfishWallpaperService.this),
                    Weather.temp(SailfishWallpaperService.this),
                    Weather.place(SailfishWallpaperService.this),0.5f,null,false,Weather.mode(SailfishWallpaperService.this));
                drawFailStreak=0;
            }catch(Throwable ignored){
                // Frame gagal sesekali: unlock apa adanya, frame
                // berikutnya (16 mdtk) menggambar utuh lagi.
                // Menutupnya warna gelap penuh justru kedip
                // (flicker) yang terlihat. Hanya kegagalan
                // beruntun yang ditutup warna langit stabil.
                if(c!=null&&++drawFailStreak>=3)try{
                    android.graphics.Paint fp=
                        new android.graphics.Paint();
                    fp.setColor(0xFF1D3464);
                    c.drawRect(0,0,c.getWidth(),c.getHeight(),fp);
                }catch(Throwable ignored2){}
            }
            finally{ if(c!=null)try{holder.unlockCanvasAndPost(c);}catch(Throwable ignored){} }
        }
    }
}
