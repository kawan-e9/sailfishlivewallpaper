package id.wahyu.sailfishwallpaper;
import android.content.*;
import android.graphics.Canvas;
import android.hardware.*;
import android.os.*;
import android.service.wallpaper.WallpaperService;
import android.view.*;
import android.view.Choreographer;
import java.util.*;

public final class SailfishWallpaperService extends WallpaperService {
    private SailfishEngine engine;
    @Override public Engine onCreateEngine(){
        engine=new SailfishEngine(); return engine; }
    @Override public void onTrimMemory(int level){
        super.onTrimMemory(level);
        // v4.0.7 recycle bitmap di thread render, jangan
        // balapan dengan frame yang sedang menggambar
        if(engine!=null)engine.postTrimMemory();
    }
    private final class SailfishEngine extends Engine {
        private SceneRenderer renderer;
        private PowerManager powerManager; // di-cache, bukan per frame
        private Choreographer choreographer; // thread render saja
        // v4.0.7 MESIN LANCAR: frame loop + draw di thread
        // render khusus. Dulu di main thread: berebut dengan
        // UI launcher, GC, dan penulisan prefs refresh ->
        // frame telat tidak teratur (patah-patah), padahal
        // pratinjau aplikasi mulus.
        private HandlerThread renderThread;
        private Handler renderHandler;
        private void ensureRenderThread(){
            if(renderHandler!=null)return;
            renderThread=new HandlerThread("sailfish-render",
                android.os.Process.THREAD_PRIORITY_DISPLAY);
            renderThread.start();
            renderHandler=new Handler(renderThread.getLooper());
        }
        private void postRender(Runnable r){
            ensureRenderThread();
            renderHandler.post(r);
        }
        void postTrimMemory(){
            if(renderHandler==null){
                if(renderer!=null)renderer.trimMemory();
                return;
            }
            renderHandler.post(()->{
                if(renderer!=null)renderer.trimMemory();
            });
        }
        // pacing adaptif: EMA waktu draw + target 60/30 rata
        private double drawEmaMs=0;
        private long adaptiveTargetNs=16_666_667L;
        private long adaptiveSinceNs=0;
        private boolean hwCanvasOk=true;
        // v3.7.5 latar joss: visibilitas dan surface dipisah. Dulu
        // onSurfaceDestroyed ikut mengosongkan visible, jadi surface
        // yang dibuat lagi (rotasi/ganti launcher/split-screen) tidak
        // pernah menghidupkan loop sampai visibilitas berubah lagi.
        private volatile boolean visible, surfaceAlive, screenOn=true;
        private boolean loopRunning; // thread render saja
        private long lastRefreshCheck=0;
        private boolean powerSave=false; private long powerSaveCheckedNs=0;
        // v4.0.4 konteks perangkat: sensor cahaya ambient +
        // baterai lemah/hemat (frame diperlambat, partikel
        // dikurangi, ruangan gelap scene ikut redup)
        private SensorManager sensorManager;
        private float ambientLux=-1f; private long batteryCheckedNs=0;
        private float batterySaver=0f;
        private final SensorEventListener lightListener=
            new SensorEventListener(){
            public void onSensorChanged(SensorEvent e){
                if(e.values.length>0)ambientLux=e.values[0]; }
            public void onAccuracyChanged(Sensor s,int a){} };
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
                }else if(Intent.ACTION_SCREEN_ON.equals(a)){
                    screenOn=true;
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
                if(loopRunning||!visible||!surfaceAlive||!screenOn)
                    return;
                loopRunning=true; baseFrameNs=0; lastDrawNs=0;
                nextDrawNs=0; drawEmaMs=0;
                adaptiveTargetNs=16_666_667L; adaptiveSinceNs=0;
                choreographer().removeFrameCallback(frameCb);
                choreographer().postFrameCallback(frameCb);
            });
        }
        private void stopLoop(){
            if(renderHandler==null)return;
            renderHandler.post(()->{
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
            if(loopRunning)choreographer().postFrameCallback(this.frameCb);
        };
        @Override public void onCreate(SurfaceHolder h){
            super.onCreate(h); setTouchEventsEnabled(true);
            ensureRenderThread(); // v4.0.7 thread render khusus
            renderer=new SceneRenderer(SailfishWallpaperService.this);
            renderer.prewarmBitmaps(); // v3.9.0 decode latar
            // kerangka latar ala Bus Radar: tick per menit + heartbeat + job
            LiveScheduler.schedule(SailfishWallpaperService.this);
            lastRefreshCheck=System.currentTimeMillis();
            Weather.refreshAsync(SailfishWallpaperService.this,null);
            try{
                IntentFilter f=new IntentFilter(LiveScheduler.ACTION_REDRAW);
                f.addAction(Intent.ACTION_SCREEN_OFF);
                f.addAction(Intent.ACTION_SCREEN_ON);
                if(Build.VERSION.SDK_INT>=33)
                    registerReceiver(tickReceiver,f,
                        Context.RECEIVER_NOT_EXPORTED);
                else
                    registerReceiver(tickReceiver,f);
            }catch(Throwable ignored){}
            try{ getSharedPreferences("sailfish_wallpaper",MODE_PRIVATE)
                .registerOnSharedPreferenceChangeListener(prefListener);
            }catch(Throwable ignored){}
            try{ // sensor cahaya: ruangan gelap = scene redup
                sensorManager=(SensorManager)
                    getSystemService(SENSOR_SERVICE);
                Sensor light=sensorManager==null?null
                    :sensorManager.getDefaultSensor(
                        Sensor.TYPE_LIGHT);
                if(light!=null)sensorManager.registerListener(
                    lightListener,light,
                    SensorManager.SENSOR_DELAY_NORMAL);
            }catch(Throwable ignored){}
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
            if(v){ // v3.8.7 toggle visibilitas beruntun (buka-tutup
                   // panel/launcher) tidak memukul IPC+refresh tiap
                   // kali; loop frame tetap hidup seketika.
                   long nowV=System.currentTimeMillis();
                   if(nowV-lastVisibleRefreshMs>=10_000L){
                       lastVisibleRefreshMs=nowV;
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
            // v2.9.3: tanpa kartu info/riak/parallax di wallpaper.
            // v3.4.3 kasagumo + v4.0.6 sentuhan halus
            // berdenyut (magpie/Namsan/lentera/air/sky)
            if(e.getAction()==MotionEvent.ACTION_DOWN&&renderer!=null){
                android.graphics.Rect fr=getSurfaceHolder().getSurfaceFrame();
                renderer.touchScene(e.getX(),e.getY(),fr.width(),fr.height(),
                    System.currentTimeMillis());
            }
            super.onTouchEvent(e);
        }
        @Override public void onDestroy(){
            visible=false; surfaceAlive=false;
            try{ if(sensorManager!=null)
                sensorManager.unregisterListener(lightListener);
            }catch(Throwable ignored){}
            // v4.0.7 berhenti + release bitmap di thread
            // render, baru thread dimatikan (tidak balapan
            // recycle vs frame yang sedang menggambar)
            if(renderHandler!=null){
                renderHandler.post(()->{
                    loopRunning=false;
                    if(choreographer!=null)
                        choreographer.removeFrameCallback(frameCb);
                    if(renderer!=null)renderer.release();
                });
                renderThread.quitSafely();
                renderHandler=null; renderThread=null;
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
            if(!surfaceAlive)return;
            SurfaceHolder holder=getSurfaceHolder(); Canvas c=null;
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
                }
                if(c==null)c=holder.lockCanvas();
                if(c==null)return;
                if(renderer==null)return;
                // ruangan gelap (<15 lux) redup penuh, terang
                // (>120 lux) normal; transisi halus log-lux
                float amb=ambientLux<0?0f:ambientLux<15f?1f
                    :ambientLux>120f?0f
                    :(float)(1.0-Math.log(ambientLux/15.0)
                        /Math.log(8.0));
                renderer.setDeviceContext(amb,batterySaver);
                renderer.draw(c,c.getWidth(),c.getHeight(),now,
                    Weather.code(SailfishWallpaperService.this),
                    Weather.temp(SailfishWallpaperService.this),
                    Weather.place(SailfishWallpaperService.this),0.5f,null,false,Weather.mode(SailfishWallpaperService.this));
            }catch(Throwable ignored){}
            finally{ if(c!=null)try{holder.unlockCanvasAndPost(c);}catch(Throwable ignored){} }
        }
    }
}
