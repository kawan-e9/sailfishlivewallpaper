package id.wahyu.sailfishwallpaper;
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
        // v4.0.47 trim ringan (RUNNING_MODERATE ke bawah,
        // sering dipicu penghemat baterai OriginOS) jangan
        // membuang cache plate: decode ulang beruntun =
        // freeze+flicker. Hanya tekanan memori nyata.
        if(level<ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)
            return;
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
        private long adaptiveTargetNs=33_333_333L; // v4.0.51 dasar 30
        private long adaptiveSinceNs=0;
        // ditulis onSurfaceCreated (main), dibaca/diubah draw (render)
        private volatile boolean hwCanvasOk=true;
        private volatile int hwNullStreak=0;
        private volatile long hwRetryAtMs=0;
        private int drawFailStreak=0; // thread render saja
        // v3.7.5 latar joss: visibilitas dan surface dipisah. Dulu
        // onSurfaceDestroyed ikut mengosongkan visible, jadi surface
        // yang dibuat lagi (rotasi/ganti launcher/split-screen) tidak
        // pernah menghidupkan loop sampai visibilitas berubah lagi.
        private volatile boolean visible, surfaceAlive, screenOn=true;
        private volatile boolean loopRunning; // dibaca thread lain
        // anti loop ganda: start/stop/frame semua diserialkan
        // di thread render + removeFrameCallback sebelum post,
        // jadi hanya satu rantai frame yang pernah hidup.
        private volatile long lastRefreshCheck=0;
        // v4.0.53 watchdog rantai frame + token surface +
        // vote frame-rate (anti LTPO hunting/dim)
        private volatile long lastFrameCbNs453=0;
        private volatile int surfaceGen453=0;
        private volatile float votedFps453=0f;
        private long voteHardSinceMs454=0, voteClearSinceMs454=0;
        private int demoteCount454=0; private long promoteCooldownUntilMs454=0;
        private int vsyncBigStreak453=0; // thread render saja
        private long lowEmaSinceNs453=0, highEmaSinceNs453=0;
        private boolean powerSave=false; private long powerSaveCheckedNs=0;
        // v4.0.51 thermal status (THERMAL_STATUS_*), dicek
        // maks 1x/5 dtk seperti power-save; -1 = tidak tahu
        private int thermalStatus451=-1;
        private long thermalCheckedNs451=0;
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
                if(visible&&surfaceAlive&&screenOn)ensureLoopAlive453();
            };
        private final BroadcastReceiver tickReceiver=new BroadcastReceiver(){
            @Override public void onReceive(Context c,Intent i){
                String a=i==null?null:i.getAction();
                if(Intent.ACTION_SCREEN_OFF.equals(a)){
                    screenOn=false; stopLoop(); // layar mati: nol frame
                }else if(Intent.ACTION_SCREEN_ON.equals(a)){
                    screenOn=true;
                    if(visible&&surfaceAlive)startLoop();
                }else if(visible&&surfaceAlive&&screenOn){
                    ensureLoopAlive453(); // watchdog loop mati/basi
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
                // v4.0.53 EMA vsync direset: nilai basi 120 Hz
                // tidak boleh bertahan sesudah saver menurunkan
                // refresh-rate (akar celah frame sporadis)
                vsyncNs=16_666_667.0; vsyncBigStreak453=0;
                lowEmaSinceNs453=0; highEmaSinceNs453=0;
                lastFrameCbNs453=System.nanoTime();
                // v4.0.51 mulai dari dasar aman 30 fps rata;
                // naik 60 hanya sesudah draw terbukti muat
                adaptiveTargetNs=33_333_333L; adaptiveSinceNs=0;
                demoteCount454=0; promoteCooldownUntilMs454=0; // latch reset per surface/visibilitas
                voteHardSinceMs454=0; voteClearSinceMs454=0;
                // v4.0.55 surface baru belum menerima vote:
                // reset supaya setFrameRate benar-benar
                // diterapkan lagi (dulu want==voted lama
                // membuat vote tidak pernah dikirim ke
                // surface baru sesudah Terapkan/rotasi).
                votedFps453=0f;
                choreographer().removeFrameCallback(frameCb);
                choreographer().postFrameCallback(frameCb);
            });
        }
        /** v4.0.53 loopRunning bukan bukti rantai frame hidup:
         *  bila callback terakhir >2 dtk padahal harus jalan,
         *  paksa rantai baru (flag basi = freeze permanen). */
        private void ensureLoopAlive453(){
            if(!loopRunning){ startLoop(); return; }
            long last=lastFrameCbNs453;
            if(last>0&&System.nanoTime()-last<2_000_000_000L)
                return;
            postRender(()->{
                if(isDestroyedEngine()||!visible||!surfaceAlive
                        ||!screenOn||renderer==null)return;
                loopRunning=true;
                baseFrameNs=0; nextDrawNs=0;
                lastFrameCbNs453=System.nanoTime();
                choreographer().removeFrameCallback(frameCb);
                choreographer().postFrameCallback(frameCb);
            });
        }
        /** v4.0.53 vote frame-rate surface (API 30+): panel
         *  LTPO vivo berburu refresh-rate mengikuti laju
         *  presentasi 30<->60 = brightness melangkah (dim/
         *  flicker) walau isi frame sama. Vote tetap 60 saat
         *  normal (gambar 30 di dalamnya rata), 30 hanya saat
         *  saver/thermal keras supaya penghemat benar bekerja.
         *  Vote hanya berubah pada transisi saver, bukan tiap
         *  transisi fps adaptif. */
        private void voteFrameRate453(boolean hardSaver){
            if(Build.VERSION.SDK_INT<30)return;
            // v4.0.54 hysteresis waktu: saver/thermal berayun
            // di ambang tidak mengganti vote berulang (LTPO
            // ganti refresh = dim melangkah)
            long nowV=System.currentTimeMillis();
            if(hardSaver){ if(voteHardSinceMs454==0)
                    voteHardSinceMs454=nowV; voteClearSinceMs454=0; }
            else { if(voteClearSinceMs454==0)
                    voteClearSinceMs454=nowV; voteHardSinceMs454=0; }
            float want=LiveLogic.voteFps454(votedFps453,hardSaver,
                voteHardSinceMs454==0?0:nowV-voteHardSinceMs454,
                voteClearSinceMs454==0?0:nowV-voteClearSinceMs454);
            if(votedFps453==want)return;
            try{
                Surface s=getSurfaceHolder().getSurface();
                if(s!=null&&s.isValid()){
                    s.setFrameRate(want,
                        Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE);
                    votedFps453=want;
                }
            }catch(Throwable ignored){}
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
                lastFrameCbNs453=frameTimeNs;
                if(baseFrameNs==0){ baseFrameNs=frameTimeNs;
                    baseWallMs=System.currentTimeMillis();
                    lastFrameNs=0; lastDrawNs=0; }
                if(lastFrameNs>0){
                    long d=frameTimeNs-lastFrameNs;
                    // v4.0.53 EMA vsync tidak macet saat refresh
                    // turun 120->60 (saver): delta besar konsisten
                    // 4x = snap; jank tunggal tetap ditolak.
                    if(d>vsyncNs*1.5&&d<40_000_000L)
                        vsyncBigStreak453++;
                    else vsyncBigStreak453=0;
                    vsyncNs=LiveLogic.vsyncEma453(vsyncNs,d,
                        vsyncBigStreak453);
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
                // v4.0.47 saver tidak pernah 15 fps (patah
                // terasa flicker/dim); hemat dari tier
                // kualitas renderer, frame tetap 30 rata
                // v4.0.51: 30 fps rata dasar anti-dim/flicker,
                // 60 fps hanya bila draw terbukti muat dan
                // saver/thermal aman; turun halus ke 30 saat
                // battery saver / thermal / frame-drop, tanpa
                // reset deadline (tanpa judder/dim melangkah)
                boolean ps453=isPowerSave(frameTimeNs);
                int th453=thermalStatus451(frameTimeNs);
                voteFrameRate453(ps453||saver>=0.45f||th453>=3);
                // v4.0.53 dwell = lama EMA rendah/tinggi
                // BERKELANJUTAN (dulu lama di target: EMA baru
                // turun langsung promosi 60 karena dwell lama)
                if(drawEmaMs>0&&drawEmaMs<4.5){ // v4.0.54 sama ambang frameTarget
                    if(lowEmaSinceNs453==0)
                        lowEmaSinceNs453=frameTimeNs;
                }else lowEmaSinceNs453=0;
                if(drawEmaMs>11.0){
                    if(highEmaSinceNs453==0)
                        highEmaSinceNs453=frameTimeNs;
                }else highEmaSinceNs453=0;
                boolean at60_453=adaptiveTargetNs<=16_666_667L;
                long dwell451=at60_453
                    ?Math.max(highEmaSinceNs453==0?0
                        :(frameTimeNs-highEmaSinceNs453)/1_000_000L,
                        (saver>=0.30f||th453==2)
                            &&adaptiveSinceNs!=0
                            ?(frameTimeNs-adaptiveSinceNs)
                                /1_000_000L:0)
                    :(lowEmaSinceNs453==0?0
                        :(frameTimeNs-lowEmaSinceNs453)
                            /1_000_000L);
                long targetNs=LiveLogic.frameTarget451(
                    adaptiveTargetNs,saver,ps453,th453,drawEmaMs,
                    dwell451);
                // v4.0.54 anti ping-pong promosi: sesudah
                // demosi EMA, promosi ditahan cooldown/latch
                if(!at60_453&&targetNs<adaptiveTargetNs
                        &&(promoteCooldownUntilMs454<0
                            ||wall<promoteCooldownUntilMs454))
                    targetNs=adaptiveTargetNs;
                if(at60_453&&targetNs>adaptiveTargetNs
                        &&drawEmaMs>11.0){
                    demoteCount454++;
                    long cd=LiveLogic.promoteCooldown454(
                        demoteCount454);
                    promoteCooldownUntilMs454=cd<0?-1L:wall+cd;
                }
                // v4.0.53 target dikuantisasi kelipatan vsync:
                // interval rata (90/144 Hz tidak judder pola)
                long paceNs=LiveLogic.quantizeFrameTarget453(
                    targetNs,(long)vsyncNs);
                if(nextDrawNs==0)nextDrawNs=frameTimeNs;
                boolean due=frameTimeNs>=nextDrawNs-(long)(vsyncNs/2);
                if(due){
                    lastDrawNs=frameTimeNs;
                    nextDrawNs=LiveLogic.advanceFrameDeadline(
                        nextDrawNs,frameTimeNs,paceNs,(long)vsyncNs);
                    long drawStartNs=System.nanoTime();
                    boolean ok453=draw(nowMs);
                    double drawMs=(System.nanoTime()-drawStartNs)
                        /1_000_000.0;
                    // frame gagal/null bukan sampel murah: penalti
                    // supaya surface bermasalah tidak promosi 60
                    drawEmaMs=LiveLogic.drawEmaUpdate(drawEmaMs,
                        ok453?drawMs:25.0);
                    if(adaptiveSinceNs==0)adaptiveSinceNs=frameTimeNs;
                    // v4.0.51 target frame ini menjadi target
                    // adaptif berikutnya; dwell dari perubahan
                    // terakhir, deadline TIDAK direset (reset
                    // fase = judder/dim tiap transisi 60<->30)
                    if(targetNs!=adaptiveTargetNs){
                        adaptiveTargetNs=targetNs;
                        adaptiveSinceNs=frameTimeNs;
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
            surfaceGen453++; votedFps453=0f;
            hwCanvasOk=true; hwNullStreak=0; hwRetryAtMs=0;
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
            surfaceAlive=false; surfaceGen453++; votedFps453=0f;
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
        /** Status thermal perangkat (API 29+), maks 1x/5 dtk.
         *  Dipakai frameTarget451: SEVERE ke atas = turun
         *  30 fps rata sebelum throttle memicu flicker/dim. */
        private int thermalStatus451(long frameTimeNs){
            if(thermalCheckedNs451!=0
                    &&frameTimeNs-thermalCheckedNs451
                        <5_000_000_000L)
                return thermalStatus451;
            thermalCheckedNs451=frameTimeNs;
            try{
                if(android.os.Build.VERSION.SDK_INT>=29){
                    if(powerManager==null)powerManager=(PowerManager)
                        getSystemService(POWER_SERVICE);
                    thermalStatus451=powerManager==null?-1
                        :powerManager.getCurrentThermalStatus();
                }else thermalStatus451=-1;
            }catch(Throwable t){ thermalStatus451=-1; }
            return thermalStatus451;
        }
        private boolean draw(long now){
            // jangan lock+post buffer kosong bila belum ada
            // renderer: itu kedip hitam 60x/detik
            if(!surfaceAlive||renderer==null)return false;
            SurfaceHolder holder=null; Canvas c=null;
            int gen453=surfaceGen453;
            try{ holder=getSurfaceHolder(); }
            catch(Throwable t){ return false; }
            if(holder==null)return false;
            try{
                // v4.0.53 audit: satu exception lockHardwareCanvas
                // dulu = fallback software PERMANEN (hwRetryAtMs
                // tidak diset di jalur exception): CPU full-screen
                // selamanya = freeze+panas+dim. Jalur null dulu
                // menahan frame 9x (~300 ms freeze) lalu campur
                // software, retry tiap 30 dtk = flicker berkala.
                // Sekarang exception/null diperlakukan sama:
                // tahan buffer lama maks 2 frame, lalu software
                // sementara + retry hardware 30 dtk.
                if(!hwCanvasOk&&hwRetryAtMs>0
                        &&System.currentTimeMillis()>=hwRetryAtMs){
                    hwCanvasOk=true; hwNullStreak=0; hwRetryAtMs=0;
                }
                if(hwCanvasOk){
                    try{ c=holder.lockHardwareCanvas(); }
                    catch(Throwable t){ c=null; }
                    if(c==null){
                        if(++hwNullStreak<3)return false;
                        hwCanvasOk=false;
                        hwRetryAtMs=System.currentTimeMillis()
                            +30_000L;
                    }else hwNullStreak=0;
                }
                if(c==null)c=holder.lockCanvas();
                if(c==null)return false;
                // surface berganti di tengah lock: jangan gambar
                // frame basi ke surface baru
                if(gen453!=surfaceGen453||!surfaceAlive)
                    return false;
                // thermal/power-save ikut tier kualitas renderer
                renderer.setDeviceContext(
                    LiveLogic.effectiveSaver453(batterySaver,
                        thermalStatus451,powerSave));
                renderer.draw(c,c.getWidth(),c.getHeight(),now,
                    Weather.code(SailfishWallpaperService.this),
                    Weather.temp(SailfishWallpaperService.this),
                    Weather.place(SailfishWallpaperService.this),0.5f,null,false,Weather.mode(SailfishWallpaperService.this));
                drawFailStreak=0;
                return true;
            }catch(Throwable ignored){
                // v4.0.47 frame gagal TIDAK ditutup warna gelap
                // penuh: sapuan biru gelap satu frame persis
                // flicker+dim yang dilaporkan Wahyu. Frame
                // parsial diposting apa adanya, frame berikut
                // menggambar utuh lagi.
                drawFailStreak++;
                return false;
            }
            finally{ if(c!=null)try{holder.unlockCanvasAndPost(c);}catch(Throwable ignored){} }
        }
    }
}
