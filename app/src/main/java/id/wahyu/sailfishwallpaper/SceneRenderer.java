package id.wahyu.sailfishwallpaper;
import android.content.Context;
import android.graphics.*;
import java.io.InputStream;
import java.util.*;

/** Sailfish Ambience hidup v2.0 — SATU gambar yang sama siang & malam.
 *  v2.0: aset scene dibuat ulang native 2160x4800 detail (ambience
 *  1440x3200), awan oval besar v1.8/v1.9 diganti helai awan tipis
 *  elegan bertepi pudar, hanok Korea digambar jelas, bintang malam
 *  JELAS elegan (katalog nyata + medan bintang + Bima Sakti tipis +
 *  garis rasi, cuaca hanya meredupkan tidak menghapus), lanskap
 *  khas tiap negara PENUH satu layar (17 aset 1440x3200: hanok
 *  Korea, Fuji-torii Jepang, Borobudur, Monas, Gedung Sate, Tugu,
 *  Bromo, Marina Bay, Ha Long, Angkor, Wat Arun, Petronas, Hong
 *  Kong, Tembok Besar, Taipei 101, Mayon, dll; tidak harus gunung
 *  danau), dan simulasi di aplikasi (negara/cuaca/fase bulan +
 *  gerak matahari-bulan-bintang asli). Ukuran besar boleh kata
 *  pengguna. Semua fitur slow v1.9 tetap.
 *  v1.9 menyempurnakan spesifikasi Dynamic Scenic: cloud_cover Open-Meteo
 *  (>75% matahari/bulan tersembunyi), katalog bintang terang nyata yang
 *  bergeser menurut Local Sidereal Time, fase bulan Meeus, partikel cuaca
 *  sangat slow (hujan maks 35, salju maks 30).
 *  Keluhan v1.6: siang gambar hutan (Earth), malam gambar danau (Water),
 *  jadi terasa ganti gambar, dan matahari tidak jalan karena lingkarannya
 *  menyatu di lukisan. v1.7: satu pemandangan tetap (pegunungan, hutan
 *  pinus, mercusuar, danau) sepanjang hari; yang berubah hanya cahaya
 *  langitnya. Matahari adalah cakram yang benar-benar BERGERAK di busur
 *  terbit->terbenam setempat: pagi baru kelihatan sedikit di balik bukit,
 *  berangsur naik, siang tinggi, sore turun, senja tenggelam; malam
 *  diganti bulan yang juga berjalan di busurnya. Cuaca/musim setempat
 *  halus di atasnya, live tanpa refresh (kerangka Bus Radar). */
public final class SceneRenderer {
    public static final class Ripple { public float x,y; public long at; }
    private final Context ctx;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG|Paint.DITHER_FLAG);
    // typeface di-cache: dulu Typeface.create tiap frame
    // saat pesawat/ISS/info tampil
    private static final Typeface TF_MEDIUM423=
        Typeface.create("sans-serif-medium",Typeface.NORMAL);
    private static final Typeface TF_LIGHT423=
        Typeface.create("sans-serif-light",Typeface.NORMAL);
    private static final Typeface TF_SANS423=
        Typeface.create("sans-serif",Typeface.NORMAL);
    private final Path path = new Path();
    private final Map<String,Bitmap> cache =
        new LinkedHashMap<String,Bitmap>(8,0.75f,true);
    private final java.util.Set<String> missingAssets = new java.util.HashSet<>();
    // v2.4: aset 2160x4800; decode disampling mengikuti ukuran layar
    // agar bitmap tidak membengkak (2160x4800 ARGB = ~41 MB) dan tidak
    // OOM/jank di vivo, sambil tetap >= lebar layar agar tajam.
    // v3.9.1 audit memori aset maksimal: prewarm dulu menahan
    // ~194 MiB staging per renderer (20 aset ukuran default
    // 1440x3200 tanpa cap/TTL, sebelum ukuran surface diketahui),
    // decode-then-scale memuncak 57 MiB per aset full-screen, dan
    // semua sprite di-decode selebar branch sehingga frame burung
    // menembus LRU 40 MiB (thrash decode/recycle tiap frame).
    // Sekarang: prewarm menunggu ukuran surface nyata, daftar
    // prioritas scene aktif + cap byte staging, decode langsung
    // ke lebar target (ImageDecoder API 28+, density-scaling
    // fallback), needW per sprite sesuai lebar tampil, invalidasi
    // bucket lengkap (sprite/missing/antrean ikut), release/trim.
    private volatile int targetW=1440, targetH=3200;
    private volatile boolean sizeKnown=false;
    private final java.util.concurrent.ConcurrentHashMap<String,Bitmap>
        prewarmed=new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.Set<String> prewarmQueued=
        java.util.Collections.newSetFromMap(
            new java.util.concurrent.ConcurrentHashMap<String,Boolean>());
    private final java.util.Set<String> syncDecoded=
        java.util.Collections.newSetFromMap(
            new java.util.concurrent.ConcurrentHashMap<String,Boolean>());
    private java.util.concurrent.ExecutorService prewarmExec=null;
    private volatile int prewarmGen=0;
    private volatile boolean prewarmPending=false;
    private final Object prewarmLock=new Object();
    private long prewarmBytes=0; // dijaga prewarmLock
    /** Ukuran surface nyata diketahui (draw/onSurfaceChanged):
     *  prewarm yang tertunda baru jalan dengan ukuran ini. */
    public void setSurfaceSize(int w,int h){
        if(w<=0||h<=0)return;
        targetW=w; targetH=h; sizeKnown=true;
        if(prewarmPending){ prewarmPending=false; prewarmBitmaps(); }
    }
    public void prewarmBitmaps(){
        if(!sizeKnown){ prewarmPending=true; return; }
        // v4.0.22 executor ditangkap ke variabel lokal di
        // dalam lock: trim/release/checkDecodeBucket bisa
        // mengosongkan field prewarmExec (atau prewarm baru
        // membuat executor lain) di tengah pengisian antrean
        // di bawah — dulu itu NPE, atau shutdown() mematikan
        // executor baru yang bukan milik pemanggilan ini.
        final java.util.concurrent.ExecutorService exec422;
        synchronized(prewarmLock){
            if(prewarmExec!=null)return;
            prewarmExec=java.util.concurrent.Executors
                .newSingleThreadExecutor(r->{
                    Thread t=new Thread(r,"sailfish-prewarm");
                    t.setDaemon(true);
                    t.setPriority(Thread.MIN_PRIORITY+1);
                    return t;
                });
            exec422=prewarmExec;
        }
        // Prioritas: scene aktif dulu, sisanya hanya bila cap
        // staging masih muat (decode sinkron saat dipilih).
        String key=Weather.countryKey(ctx);
        if(!"KR".equals(key)&&!"JP".equals(key))key="OTHER";
        String other="KR".equals(key)?"JP":"KR";
        int month=Calendar.getInstance().get(Calendar.MONTH)+1;
        String season=month>=3&&month<=5?"spring"
            :month>=6&&month<=8?"summer"
            :month>=9&&month<=11?"autumn":"winter";
        java.util.List<String> paths=new java.util.ArrayList<>();
        paths.add("scene-foreground.png");
        if(!key.equals("OTHER")){
            paths.add("landscapes/"+key+".png");
            paths.add("landscapes/"+key+"-lamps.png");
        }
        if(key.equals("KR")){
            paths.add("sprites/branch"
                +(season.equals("spring")?"":"-"+season)+".png");
            paths.add("sprites/magpie.png");
            paths.add("sprites/sakura.png");
            // v4.0.37 plate detail scene aktif dipanaskan
            // lebih dulu; varian cuaca/waktu decode saat perlu.
            paths.add("detail437/korea-"+season+"-mid.webp");
            paths.add("detail437/korea-"+season+"-fg.webp");
        }else if(key.equals("JP")){
            paths.add("sprites/tree-"+season+".png");
            paths.add("sprites/toro-foreground.png");
            paths.add("sprites/sakura.png");
            paths.add("detail437/japan-"+season+"-mid.webp");
            paths.add("detail437/japan-"+season+"-fg.webp");
        }else{
            paths.add("sprites/sailboat.png");
            paths.add("sprites/gull.png");
            paths.add("detail437/mercusuar-dry-mid.webp");
            paths.add("detail437/mercusuar-dry-fg.webp");
            paths.add("detail437/mercusuar-wet-mid.webp");
            paths.add("detail437/mercusuar-wet-fg.webp");
        }
        final long cap=LiveLogic.stagingCapBytes(targetW);
        final int gen=prewarmGen;
        for(String path:paths){
            if(!prewarmQueued.add(path))continue;
            exec422.execute(()->{
                try{
                    Bitmap b=decodeAssetRaw(path);
                    if(b==null)return;
                    long bytes=(long)b.getWidth()*b.getHeight()*4L;
                    synchronized(prewarmLock){
                        // Orphan: sudah di-decode sinkron / generasi
                        // basi / cap penuh -> buang, jangan ditahan.
                        if(gen!=prewarmGen||syncDecoded.contains(path)
                                ||prewarmed.containsKey(path)
                                ||prewarmBytes+bytes>cap){
                            if(!b.isRecycled())b.recycle();
                            return;
                        }
                        prewarmed.put(path,b);
                        prewarmBytes+=bytes;
                    }
                }catch(Throwable ignored){}
            });
        }
        exec422.shutdown();
    }
    private Bitmap adoptPrewarmed(String path){
        synchronized(prewarmLock){
            Bitmap pre=prewarmed.remove(path);
            if(pre!=null){
                prewarmBytes=Math.max(0,prewarmBytes
                    -(long)pre.getWidth()*pre.getHeight()*4L);
                if(!pre.isRecycled())return pre;
            }
            return null;
        }
    }
    private Bitmap decodeAsset(String path){
        Bitmap pre=adoptPrewarmed(path);
        if(pre!=null)return pre;
        if(missingAssets.contains(path))return null;
        syncDecoded.add(path);
        Bitmap b=decodeAssetRaw(path);
        if(b==null&&!lastDecodeOom)missingAssets.add(path);
        return b;
    }
    private volatile boolean lastDecodeOom=false;
    /** Lebar decode aset full-screen: lebar layar, ter-clamp
     *  360..1600 (foldable lebar tidak memaksa 2160). */
    private int fullNeedW(){ return LiveLogic.decodeNeedW(targetW); }
    private Bitmap decodeAssetRaw(String path){
        int needW;
        if(path.startsWith("sprites/"))
            needW=LiveLogic.spriteNeedW(path,targetW);
        else if(path.startsWith("detail437/"))
            // v4.0.37 audit aset: plate detail hanya overlay
            // alpha lembut; decode selebar layar (1080x2400
            // =9,9 MiB/plate, cache 8=79 MiB) membahayakan
            // OOM/native crash, apalagi preview+wallpaper
            // dua renderer satu proses. 640px tetap halus
            // untuk overlay dan memotong memori ~65%.
            needW=Math.max(360,Math.min(640,targetW*3/5));
        else if(path.contains("-lamps."))
            needW=Math.max(360,Math.min(720,targetW*2/3));
        else needW=fullNeedW();
        return decodeScaled(path,needW);
    }
    /** Decode langsung ke lebar target tanpa bitmap penuh
     *  2160x4800 sesaat: ImageDecoder.setTargetSize (API 28+),
     *  fallback sampling + density-scaling (API 26-27). OOM
     *  dicoba sekali lagi separuh lebar, bukan ditandai missing
     *  permanen. */
    private Bitmap decodeScaled(String path,int needW){
        lastDecodeOom=false;
        for(int attempt=0;attempt<2;attempt++){
            int want=Math.max(180,needW>>attempt);
            try{
                BitmapFactory.Options bounds=new BitmapFactory.Options();
                bounds.inJustDecodeBounds=true;
                try(InputStream in=ctx.getAssets().open(path)){
                    BitmapFactory.decodeStream(in,null,bounds);
                }
                if(bounds.outWidth<=0)return null;
                if(bounds.outWidth<=want){
                    BitmapFactory.Options o=new BitmapFactory.Options();
                    o.inPreferredConfig=Bitmap.Config.ARGB_8888;
                    try(InputStream in=ctx.getAssets().open(path)){
                        return BitmapFactory.decodeStream(in,null,o);
                    }
                }
                int nh=Math.max(1,Math.round(
                    bounds.outHeight*(float)want/bounds.outWidth));
                Bitmap b=null;
                if(android.os.Build.VERSION.SDK_INT>=28){
                    try{
                        android.graphics.ImageDecoder.Source src=
                            android.graphics.ImageDecoder.createSource(
                                ctx.getAssets(),path);
                        b=android.graphics.ImageDecoder.decodeBitmap(src,
                            (dec,info,src2)->{
                                dec.setTargetSize(want,nh);
                                dec.setAllocator(android.graphics
                                    .ImageDecoder.ALLOCATOR_SOFTWARE);
                            });
                    }catch(Throwable ignored){ b=null; }
                }
                if(b==null){
                    int sample=1;
                    while(bounds.outWidth/(sample*2)>=want)sample*=2;
                    BitmapFactory.Options o=new BitmapFactory.Options();
                    o.inPreferredConfig=Bitmap.Config.ARGB_8888;
                    o.inSampleSize=sample;
                    int sampledW=Math.max(1,bounds.outWidth/sample);
                    if(sampledW>want){
                        o.inScaled=true;
                        o.inDensity=sampledW;
                        o.inTargetDensity=want;
                    }
                    try(InputStream in=ctx.getAssets().open(path)){
                        b=BitmapFactory.decodeStream(in,null,o);
                    }
                    if(b!=null&&b.getWidth()>want*1.12f){
                        Bitmap scaled=Bitmap.createScaledBitmap(
                            b,want,Math.max(1,Math.round(
                                b.getHeight()*(float)want/b.getWidth())),
                            true);
                        if(scaled!=b)b.recycle();
                        b=scaled;
                    }
                }
                return b;
            }catch(OutOfMemoryError oom){
                lastDecodeOom=true;
                if(attempt==1)return null;
            }catch(Throwable t){ return null; }
        }
        return null;
    }

    // ===== v2.9.8: sprite SVG lisensi terbuka (CC0/MIT, lihat
    // assets/sprites/LICENSES.txt), animasi tetap dari renderer =====
    // v3.8.4 audit: sprite LRU berbatas byte (dulu tanpa cap,
    // semua frame/musim bisa tertahan ~54 MB ARGB).
    // v3.9.1: needW per sprite (LiveLogic.spriteNeedW) supaya
    // frame burung kecil dan seluruh set muat di LRU.
    private final Map<String,Bitmap> sprites=
        new LinkedHashMap<String,Bitmap>(32,0.75f,true);
    private long spriteBytes=0;
    private Bitmap sprite(String name){
        Bitmap hit=sprites.get(name);
        if(hit!=null){
            if(!hit.isRecycled())return hit;
            sprites.remove(name);
            spriteBytes=Math.max(0,spriteBytes
                -(long)hit.getWidth()*hit.getHeight()*4L);
        }
        String path="sprites/"+name+".png";
        Bitmap b=adoptPrewarmed(path);
        if(b==null){
            if(missingAssets.contains(path))return null;
            syncDecoded.add(path);
            b=decodeScaled(path,LiveLogic.spriteNeedW(path,targetW));
            if(b==null){
                if(!lastDecodeOom)missingAssets.add(path);
                return null;
            }
        }
        sprites.put(name,b);
        spriteBytes+=(long)b.getWidth()*b.getHeight()*4L;
        while(spriteBytes>24L*1024*1024&&sprites.size()>1){
            Iterator<Map.Entry<String,Bitmap>> it=
                sprites.entrySet().iterator();
            Map.Entry<String,Bitmap> e=it.next(); it.remove();
            Bitmap old=e.getValue();
            if(old!=null){
                spriteBytes-=(long)old.getWidth()*old.getHeight()*4L;
                // tanpa recycle: bisa masih di display list
            }
        }
        return b;
    }
    /** v3.8.4 audit: surface membesar (unfold/rotasi/split) dulu
     *  tetap memakai bitmap sampling ukuran lama (buram) sampai
     *  proses restart. v3.9.1: kunci bucket lebar+tinggi, dan
     *  invalidasi lengkap termasuk sprite/missing/antrean
     *  prewarm (dulu sprite ukuran lama tertahan/buram dan
     *  prewarm tidak pernah bisa jalan lagi). */
    private int decodeBucket=-1;
    private void checkDecodeBucket(){
        int bucket=LiveLogic.decodeBucket(targetW,targetH);
        if(decodeBucket<0){ decodeBucket=bucket; return; }
        if(bucket==decodeBucket)return;
        decodeBucket=bucket;
        synchronized(prewarmLock){
            prewarmGen++;
            for(Bitmap b:prewarmed.values())
                if(b!=null&&!b.isRecycled())b.recycle();
            prewarmed.clear(); prewarmBytes=0;
            prewarmQueued.clear(); syncDecoded.clear();
            if(prewarmExec!=null)prewarmExec.shutdownNow();
            prewarmExec=null;
        }
        for(Bitmap b:cache.values())if(b!=null&&!b.isRecycled())b.recycle();
        cache.clear();
        for(Bitmap b:landscapeCache.values())
            if(b!=null&&!b.isRecycled())b.recycle();
        landscapeCache.clear();
        for(Bitmap b:lampCache.values())
            if(b!=null&&!b.isRecycled())b.recycle();
        lampCache.clear();
        for(Bitmap b:detailCache437.values())
            if(b!=null&&!b.isRecycled())b.recycle();
        detailCache437.clear();
        for(Bitmap b:sprites.values())
            if(b!=null&&!b.isRecycled())b.recycle();
        sprites.clear(); spriteBytes=0;
        missingAssets.clear();
        if(foreground!=null&&!foreground.isRecycled())foreground.recycle();
        foreground=null;
        if(sizeKnown)prewarmBitmaps();
    }
    /** v3.9.1 lepas staging (trim memori): cache aktif tetap.
     *  v4.0.23 cache bitmap statis LowerPier ikut dibuang di
     *  trim/release (dibangun ulang frame berikutnya bila
     *  masih tampil); penanda gagal-alokasi ikut direset
     *  supaya sesudah trim boleh mencoba alokasi lagi. */
    public void trimMemory(){
        synchronized(prewarmLock){
            prewarmGen++;
            for(Bitmap b:prewarmed.values())
                if(b!=null&&!b.isRecycled())b.recycle();
            prewarmed.clear(); prewarmBytes=0;
            prewarmQueued.clear();
            if(prewarmExec!=null)prewarmExec.shutdownNow();
            prewarmExec=null;
        }
        if(lowerCache423!=null&&!lowerCache423.isRecycled())
            lowerCache423.recycle();
        lowerCache423=null; lowerCacheKey423=Long.MIN_VALUE;
        lowerCacheW423=0; lowerCacheH423=0;
        lowerCacheFailW423=0; lowerCacheFailH423=0;
        // v4.0.37 plate detail besar di file, tetapi cache
        // bitmap-nya dilepas saat trim; frame berikutnya
        // decode ulang hanya plate scene/cuaca aktif.
        for(Bitmap b:detailCache437.values())
            if(b!=null&&!b.isRecycled())b.recycle();
        detailCache437.clear();
    }
    /** v3.9.1 lepas semua bitmap (onDestroy engine/activity). */
    public void release(){
        trimMemory();
        for(Bitmap b:cache.values())if(b!=null&&!b.isRecycled())b.recycle();
        cache.clear();
        for(Bitmap b:landscapeCache.values())
            if(b!=null&&!b.isRecycled())b.recycle();
        landscapeCache.clear();
        for(Bitmap b:lampCache.values())
            if(b!=null&&!b.isRecycled())b.recycle();
        lampCache.clear();
        for(Bitmap b:sprites.values())
            if(b!=null&&!b.isRecycled())b.recycle();
        sprites.clear(); spriteBytes=0;
        if(foreground!=null&&!foreground.isRecycled())foreground.recycle();
        foreground=null;
        for(int i=0;i<wispSprites.length;i++){
            if(wispSprites[i]!=null&&!wispSprites[i].isRecycled())
                wispSprites[i].recycle();
            wispSprites[i]=null;
        }
        if(flagTex!=null&&!flagTex.isRecycled())flagTex.recycle();
        flagTex=null;
        if(moonPhaseSprite407!=null
                &&!moonPhaseSprite407.isRecycled())
            moonPhaseSprite407.recycle();
        moonPhaseSprite407=null;
        moonPhaseKey407=Integer.MIN_VALUE;
        if(mountainCache443!=null&&!mountainCache443.isRecycled())
            mountainCache443.recycle();
        mountainCache443=null; mountainKey443=Long.MIN_VALUE;
        mountainFailKey443=Long.MIN_VALUE;
        mtnFacetLit443=null; mtnFacetShadow443=null;
        mtnHill443=null;
        missingAssets.clear(); syncDecoded.clear();
        // v4.0.22 tiga cache yang dulu bocor tiap release():
        // sprite bulan, serpihan salju, cache vegetasi.
        if(moonSprite405!=null&&!moonSprite405.isRecycled())
            moonSprite405.recycle();
        moonSprite405=null;
        for(int i=0;i<flakeSprites.length;i++){
            if(flakeSprites[i]!=null&&!flakeSprites[i].isRecycled())
                flakeSprites[i].recycle();
            flakeSprites[i]=null;
        }
        if(vegCache421!=null&&!vegCache421.isRecycled())
            vegCache421.recycle();
        vegCache421=null; vegCacheKey421=Long.MIN_VALUE;
        if(grainBmp423!=null&&!grainBmp423.isRecycled())
            grainBmp423.recycle();
        grainBmp423=null; grainBmpW423=0; grainBmpH423=0;
        hillClip443=null; hillClipKey443=Long.MIN_VALUE;
        lowerCx=null; lowerPoleIdx=null; lowerGeomW=0; lowerGeomH=0;
    }
    private boolean drawSprite(Canvas c,String name,float cx,float cy,float width,
                               boolean flipX,float rot,int alpha,int tint,float scaleY){
        return drawSprite(c,name,cx,cy,width,flipX,rot,alpha,tint,1f,scaleY);
    }
    private boolean drawSprite(Canvas c,String name,float cx,float cy,float width,
                               boolean flipX,float rot,int alpha,int tint,
                               float scaleX,float scaleY){
        Bitmap b=sprite(name); if(b==null)return false;
        float hgt=width*b.getHeight()/Math.max(1,b.getWidth());
        c.save(); c.translate(cx,cy); c.rotate(rot);
        c.scale((flipX?-1f:1f)*scaleX,scaleY);
        p.setStyle(Paint.Style.FILL); p.setShader(null);
        p.setAlpha(Math.max(0,Math.min(255,alpha)));
        if(tint!=0)p.setColorFilter(tintFilter(tint));
        tmpRect.set(-width/2f,-hgt/2f,width/2f,hgt/2f); c.drawBitmap(b,null,tmpRect,p);
        p.setColorFilter(null); p.setAlpha(255); c.restore();
        return true;
    }
    private int cachedTint=0; private ColorFilter cachedTintFilter=null;
    private ColorFilter tintFilter(int tint){
        if(cachedTintFilter==null||cachedTint!=tint){
            cachedTint=tint;
            cachedTintFilter=new PorterDuffColorFilter(tint,PorterDuff.Mode.SRC_IN);
        }
        return cachedTintFilter;
    }
    private static void evict(Map<String,Bitmap> map,int cap,Bitmap keep){
        while(map.size()>=cap){
            Iterator<Map.Entry<String,Bitmap>> it=map.entrySet().iterator();
            if(!it.hasNext())break;
            Map.Entry<String,Bitmap> e=it.next(); it.remove();
            // v4.0.37 audit: JANGAN recycle bitmap yang baru
            // digambar frame ini; display list hardware
            // canvas bisa masih memegangnya (native crash
            // "trying to use a recycled bitmap"). Lepas
            // referensi saja, GC/native reclaim yang urus.
        }
    }
    private double sunProg=0.5; private boolean sunIsDay=true;
    private double curSceneHour=12; // jam scene (KR=Seoul) utk lampu apartemen
    public SceneRenderer(Context c){ ctx=c.getApplicationContext(); }
    // ===== v2.0 simulasi pratinjau di aplikasi =====
    // null/-999/-1 = asli (lokasi, cuaca, fase bulan sebenarnya).
    // Wallpaper tidak memakai simulasi; hanya pratinjau MainActivity.
    private String simCountry=null; private int simCloud=-999; private double simMoon=-1;
    private int simPlane=0; // 0=radar asli, 1=simulasi melintas, 2=tidak ada
    // v3.9.2 snapshot pesawat per lintasan (smooth, tidak loncat
    // saat data radar diperbarui di tengah lintasan)
    private long planeSnapId=Long.MIN_VALUE; private boolean planeSnapSim=false;
    private boolean planeSnapValid=false;
    private float planeSnapHeading=90f, planeSnapAltitude=10000f;
    private String planeSnapCall="";
    private int planeSnapKind=0; // v4.0.23 jenis terdeteksi
    private String simSeason=null; // simulasi musim pratinjau v2.6
    private int simMonth=0; // v3.9.4 slider bulan 1-12, 0=asli
    public void setSimMonth(int m){ simMonth=m; }
    // v4.0.1 putar perpindahan musim 1 tahun: tanggal
    // fenologi pecahan 1..365 dari panel (pratinjau saja),
    // -1 = tidak diputar. Paling otoritatif supaya daun
    // mengalir kontinu, bukan lompat tengah bulan.
    private double simDoy=-1;
    public void setSimDoy(double doy){ simDoy=doy; }
    private int simWeatherCode=-999; // v3.9.4 chip cuaca otoritatif
    public void setSimWeatherCode(int code){ simWeatherCode=code; }
    private int curDoy=15; // hari-dalam-tahun scene (kalender negara)
    // v3.9.9 Modul 5: tumpukan salju kontinu 0..1 + warna bulan
    // efektif frame ini (horizon hangat / Harvest Moon Chuseok)
    private float snowAccum=-1f; private long snowAccumLastMs=0;
    // v4.0.0 Suplemen D/E/F: WeatherSmoother + hasil matriks
    // prioritas frame ini (dihitung sekali di draw() sebelum
    // draw...() apa pun, sesuai Bagian D).
    private final LiveLogic.WeatherSmoother smoother400=
        new LiveLogic.WeatherSmoother();
    private float frameEffHwangsa=0f, frameLampBoost=0f;
    private float frameCelestial=1f;
    // v4.0.3 azimuth asli: saat + koordinat scene frame
    // ini (KR=Seoul, JP=Tokyo, Mercusuar=lokasi asli),
    // dihitung sekali di draw() sebelum drawOneScene.
    private long frameAzMs=0;
    private double frameAzLat=37.5665, frameAzLon=126.9780;
    // v4.0.20 satu sumber waktu aktif: effectiveTimeMs =
    // realNow + scrubOffset (0 bila simulasi waktu mati).
    // Offset dijangkar saat target scrub berubah, sesudah
    // itu waktu efektif terus maju mengikuti dt frame —
    // bulan/bintang tidak lagi membeku di jam pilihan.
    private long scrubOffsetMs420=0, prevTargetEpoch420=0;
    private long effectiveTimeMs420=0;
    private float frameOffsetX420=0.5f;
    /** Waktu efektif frame terakhir (sama dengan yang
     *  dipakai renderer langit/matahari/bulan/bintang),
     *  untuk ditampilkan UI/debug panel. */
    public long effectiveTimeMs(){ return effectiveTimeMs420; }
    private LiveLogic.SceneContext frameScene=null; // v4.0.18 satu suara
    private final double[] sunAA403=new double[2];
    private final double[] moonAA403=new double[2];
    private boolean frameHideWild=false;
    private boolean simHwangsa=false; // chip simulasi Hwangsa
    public void setSimHwangsa(boolean v){ simHwangsa=v; }
    // v4.0.25 simulasi angin panel: -1=asli, km/jam paksa
    // (tenang 2, sepoi 14, badai 48) pratinjau saja;
    // ranting/bendera/lampion/awan/riak semua membaca
    // smoothWindKmh yang sama, jadi sepakat.
    private double simWindKmh425=-1;
    public void setSimWind(double kmh){ simWindKmh425=kmh; }
    // v4.0.4 paket kecil: antisipasi hujan, kebasahan
    // mengering, salju persisten, sensor/baterai, gerhana,
    // bulan istimewa (blood/strawberry/blue/red)
    private boolean simEclipse404=false;
    public void setSimEclipse(boolean v){ simEclipse404=v; }
    private String simMoonKind404=null;
    public void setSimMoonKind(String v){ simMoonKind404=v; }
    private boolean simMilkyWay425=false;
    public void setSimMilkyWay(boolean v){ simMilkyWay425=v; }
    private volatile float batterySaver404=0f;
    public void setDeviceContext(float saver){
        batterySaver404=Math.max(0f,Math.min(1f,saver)); }
    private float frameAnticip404=0f, frameClear404=0f;
    private float frameWet404=0f, frameEclipse404=0f;
    private long snowSaveAt404=0;
    private boolean snapSmoother400=false;
    /** Bagian F.3: tombol Reset -> pratinjau seketika asli. */
    public void snapWeatherSmoother(){ snapSmoother400=true; }
    private long lastDrawMs400=0, visibleSinceMs400=0;
    private int curMoonCol=0xFFF4EBD4;
    // v4.0.19 bulan menyatu langit: moonAlpha/glowAlpha/
    // moonTint target dari LiveLogic (elevasi matahari +
    // awan) dihaluskan lerp/dt antar-frame, scrub waktu
    // berubah gradual tanpa snap.
    private float smoothMoonAlpha419=-1f,smoothMoonGlow419=0f;
    private float smoothMoonR419=244f,smoothMoonG419=235f,
        smoothMoonB419=212f;
    private long lastMoonSmoothMs419=0;
    // v4.0.19b posisi+terang langit bulan frame ini,
    // dipakai bintang agar menghindar glow bulan
    private float frameMoonX419=-9f,frameMoonY419=-9f;
    private float frameMoonR419=0f,frameMoonLight419=0f;
    private float frameMoonStrength421=0f; // v4.0.21 cahaya gunung
    // v4.0.23 audit jank: effDoy di-cache per frame (di-reset
    // di awal draw()); dulu baca prefs + hitung geser suhu
    // di tiap panggilan (~10x/frame).
    private double frameEffDoy423=Double.NaN;
    // v4.0.23 bobot wash musim kontinu frame ini (crossfade
    // +-7 hari di batas bulan, dihitung sekali di draw());
    // langit/tint/filter/wash membaca bobot yang sama,
    // bukan string musim diskrit yang pop tengah malam
    // batas bulan. Array dipakai ulang, tanpa alokasi.
    private final float[] frameSeasonWash423=new float[6];
    private final int[] seasonSkyCols423=new int[3];
    /** Tanggal fenologi efektif: putar tahun (pecahan) >
     *  slider bulan > chip musim > kalender scene asli. */
    private double effDoy(){
        if(!Double.isNaN(frameEffDoy423))return frameEffDoy423;
        double v;
        if(simDoy>=1&&simDoy<=365)v=simDoy;
        else if(simMonth>=1&&simMonth<=12)
            v=LiveLogic.monthMidDoy(simMonth);
        else{
            int sd=LiveLogic.seasonDoy(simSeason);
            if(sd>0)v=sd;
            else{
                // v4.0.6 fenologi suhu: wallpaper asli digeser
                // anomali suhu rata-rata (semi hangat mekar
                // awal, gugur hangat tertunda); simulasi di
                // atas persis pilihan Wahyu, tidak digeser.
                double mean=Weather.tempMean406(ctx);
                if(Double.isNaN(mean))mean=Weather.temp(ctx);
                v=curDoy+LiveLogic.phenologyShiftDays(curDoy,mean);
            }
        }
        frameEffDoy423=v;
        return v;
    }
    // campuran musim vegetasi + fenologi di-cache per nilai
    // effDoy (array hanya dibaca pemanggil, tidak diubah)
    private float[] vegMixCache423=null;
    private double vegMixDoy423=Double.NaN;
    private float[] vegMix423(){
        double d=effDoy();
        if(vegMixCache423==null||d!=vegMixDoy423){
            vegMixDoy423=d;
            vegMixCache423=LiveLogic.vegetationSeasonMix(d);
        }
        return vegMixCache423;
    }
    private float[] phenoCache423=null, phenoWeights423=null;
    private double phenoDoy423=Double.NaN;
    // v4.0.6 sentuhan halus berdenyut (tanpa parallax,
    // tanpa kartu info, tanpa lingkaran riak)
    // v4.0.7 volatile: sentuhan ditulis main thread,
    // dibaca thread render wallpaper
    private volatile String touchZone406="sky";
    private volatile long touchAt406=0;
    private volatile float touchXFrac406=0.5f, touchYFrac406=0.5f;
    public void touchScene(float x,float y,int w,int h,long nowMs){
        // v4.0.23 efek sentuh/parallax DIBUANG: ketukan
        // tidak mengubah wallpaper sama sekali.
    }
    private float[] curPheno(){
        double d=effDoy();
        if(phenoCache423==null||d!=phenoDoy423){
            phenoDoy423=d;
            phenoCache423=LiveLogic.phenology(d);
            phenoWeights423=null;
        }
        return phenoCache423;
    }
    private float[] curPhenoWeights(){
        curPheno();
        if(phenoWeights423==null)
            phenoWeights423=LiveLogic.phenologyWeights(phenoCache423);
        return phenoWeights423;
    }
    private boolean simKasagumo=false; // v3.4.3 paksa tampil kasagumo (simulasi)
    private boolean simDew=false; // v3.4.9 paksa embun pagi (simulasi), genangan dibuang
    public void setSimAfterRain(boolean v){ simDew=v; }
    private float kasagumoF=-1f; private long kasagumoAt=0;
    private volatile long kasagumoTouchAt=0; // v4.0.7 main->render
    public void setSimKasagumo(boolean v){ simKasagumo=v; }
    /** Sentuhan di area puncak Fuji: pendaran/geseran kasagumo sesaat. */
    public void touchKasagumo(float x,float y,int w,int h,long nowMs){
        if(w>0&&h>0&&x>w*0.22f&&x<w*0.78f&&y>h*0.58f&&y<h*0.78f)
            kasagumoTouchAt=nowMs;
    }
    public void setSimulation(String country,int cloudCover,double moonPhase){
        setSimulation(country,cloudCover,moonPhase,0);
    }
    public void setSimulation(String country,int cloudCover,double moonPhase,int plane){
        setSimulation(country,cloudCover,moonPhase,plane,null);
    }
    public void setSimulation(String country,int cloudCover,double moonPhase,int plane,String season){
        simCountry=country; simCloud=cloudCover; simMoon=moonPhase; simPlane=plane;
        simSeason=season;
    }
    // Angin live v2.7: faktor 0..1 dari kecepatan, komponen timur -1..1
    // v2.7.12: transisi cuaca bertahap (mendung/hujan/badai masuk-keluar halus)
    private float smoothCloudF=-1f, smoothRainF=0f, smoothStormF=0f, smoothFogF=0f;
    private float koreaFogF=-1f; private long koreaFogAt=0; // v3.7.8
    // v3.8.0 audit hot path: gradien kabut Korea, path/blur lensa
    // kasagumo, path/blur/gradien sorot mercusuar di-cache/dipakai
    // ulang; dulu dialokasi ulang tiap frame (26 gradien sorot!).
    private Shader cachedKoreaFogShader=null;
    private int cachedKoreaFogH=-1,cachedKoreaFogCol=0,cachedKoreaFogQ=-1;
    private static final float[] KOREA_FOG_BAND_Y=
        {0.612f,0.648f,0.684f,0.720f,0.752f};
    private final Path lensPath=new Path(), beamPath=new Path();
    // v4.0.26 audit: wispBlur mati dibuang (blurFilter dipakai).
    // v3.8.4 audit: nilai per-frame dihitung sekali di draw(),
    // bukan baca SharedPreferences di dalam loop elemen.
    private float frameWindFactor=Float.NaN, frameWindEast=Float.NaN;
    private volatile String frameCountry=null; // v4.0.7 sentuh main
    private int frameCloud=0;
    private boolean frameCloudSet=false;
    private BlurMaskFilter cachedBlur=null; private int cachedBlurQ=-1;
    private BlurMaskFilter blurFilter(float radius){
        int q=Math.round(radius*2f);
        if(cachedBlur==null||cachedBlurQ!=q){
            cachedBlurQ=q;
            cachedBlur=new BlurMaskFilter(Math.max(1f,q/2f),
                BlurMaskFilter.Blur.NORMAL);
        }
        return cachedBlur;
    }
    private Shader cachedBeamShader=null;
    private int cachedBeamKey=0;
    private long lastSmoothMs=0L;
    // v3.4.9 smoothing semua parameter cuaca live (anti lompat saat
    // data refresh): angin+arah vektor, suhu, kelembapan, visibilitas,
    // lapisan awan rendah/sedang/tinggi.
    private float smoothWindKmh=-1f, smoothWindX=0f, smoothWindY=0f;
    private float smoothTempF=999f, smoothHumidF=-1f, smoothVisKm=-1f;
    private float smoothCloudLow=-1f, smoothCloudMid=-1f, smoothCloudHigh=-1f;
    // v3.5.3 awan bergerak ikut angin ASLI: posisi tiap lapisan awan
    // diintegrasikan dari vektor angin live (km/jam + arah + hembusan)
    // tiap frame, bukan fase fungsi waktu. Refresh data / angin
    // berubah arah tidak membuat awan melompat; ia berbelok halus.
    // Satuan: lebar layar, periode tiling 1,5. Riak danau sama.
    private final float[] cloudDrift={0.12f,0.47f,0.78f,0.31f,0.64f};
    private static final double[] LAYER_SPD={1.45,1.22,1.0,0.8,0.62};
    private final RectF tmpRect=new RectF(); // zero-alloc hot path
    // v3.7.5 hot path: kalender dipakai ulang antarframe (dibuat
    // ulang maks 1x/menit supaya ganti zona waktu tetap tertangkap),
    // hasil sunTimes ditulis ke array tetap, bukan alokasi per frame.
    private Calendar calCache, sceneCalCache;
    private String sceneCalKey; private long calMinute=-1;
    private final double[] sunTimesOut=new double[2];
    private float rippleDrift=0f;
    private float windKmh(){
        return smoothWindKmh>=0?smoothWindKmh
            :(float)Weather.windSpeed(ctx); }
    /** v3.5.3 lampu kota menyala BERTAHAP saat senja: tiap kelompok
     *  lampu punya ambang elevasi matahari sendiri (start) dan rentang
     *  menyala (span). Fajar: padam dengan urutan terbalik alami. */
    private float duskF(double elev,double start,double span){
        float f=clamp01((start-elev)/span);
        return f*f*(3f-2f*f); }
    private float windFactor(){
        if(!Float.isNaN(frameWindFactor))return frameWindFactor;
        double v=smoothWindKmh>=0?smoothWindKmh:Weather.windSpeed(ctx);
        double gust=simWindKmh425>=0?v*0.45
            :Math.max(0,Weather.windGust(ctx)-v);
        return frameWindFactor=clamp01((v+gust*0.35)/32.0); }
    private float windEast(){
        if(!Float.isNaN(frameWindEast))return frameWindEast;
        if(smoothWindKmh>=0&&(smoothWindX!=0f||smoothWindY!=0f))
            return frameWindEast=Math.max(-1f,Math.min(1f,smoothWindX));
        return frameWindEast=(float)-Math.sin(Math.toRadians(
            LiveLogic.sanitizeWindDir(Weather.windDir(ctx)))); }
    /** Hembusan angin natural: jumlah sinus tak selaras, -1..1. */
    /** v4.0.20 goyang ranting Korea hidup: amplitudo dari
     *  kecepatan+gust+badai asli/simulasi (tenang ~0,6
     *  derajat, badai ~2,3), arah angin hanya memodulasi
     *  tanda/kekuatan — dulu dikali windEast mentah maks
     *  0,32 derajat sehingga angin utara/selatan membuat
     *  ranting+magpie membeku. Satu pivot di pangkal kiri
     *  atas dipakai sprite, daun, dan anchor magpie. */
    private float branchSwayDeg(long nowMs){
        double v=windKmh();
        double gust=(simWeatherCode!=-999||simWindKmh425>=0)
            ?v*0.45:Math.max(0,Weather.windGust(ctx)-v);
        return (float)LiveLogic.branchSwayDeg420(nowMs,v,gust,
            windEast(),smoothStormF);
    }
    private double branchGustKmh(){
        double v=windKmh();
        return (simWeatherCode!=-999||simWindKmh425>=0)
            ?v*0.45:Math.max(0,Weather.windGust(ctx)-v);
    }
    // pivot pangkal ranting kiri atas (fraksi w/h)
    private static final float BR_PIVOT_X=-0.03f,BR_PIVOT_Y=0.005f;
    private final float[] branchOff420=new float[2];
    private final float[] magpiePose432=new float[6];
    private final float[] magpieFlight432=new float[5];
    private float gustNoise(long nowMs,double seed){
        double t=nowMs/1000.0+seed*37.0;
        return (float)(0.55*Math.sin(t*0.31)+0.30*Math.sin(t*0.83+1.7)
                     +0.15*Math.sin(t*2.17+4.1)); }
    /** v3.4.9 daun/kelopak jatuh HANYA sesekali: jendela 3 menit
     *  pertama tiap 4 jam, tiap daun jatuh sangat pelan 95-131 dtk.
     *  Simulasi musim di aplikasi selalu tampil (loop 3 menit).
     *  Fase 0..1, atau -1 bila tidak aktif. */
    private float leafFallPhase(long nowMs,int i){
        long cyc;
        if(simSeason!=null)cyc=nowMs%180_000L;
        else{
            long m=nowMs%14_400_000L; // 4 jam sekali
            if(m>=180_000L)return -1f;
            cyc=m;
        }
        double ph=(cyc-(i%7)*9_000.0)/(95_000.0+(i%5)*9_000.0);
        return (ph<0||ph>1)?-1f:(float)ph;
    }
    private String effCountry(){
        if(frameCountry!=null)return frameCountry;
        String k=simCountry!=null?simCountry:Weather.countryKey(ctx);
        return frameCountry=("KR".equals(k)||"JP".equals(k))?k:"OTHER"; }
    private int effCloud(){
        if(frameCloudSet)return frameCloud;
        frameCloudSet=true;
        return frameCloud=simCloud!=-999?simCloud:Weather.cloudCover(ctx); }
    // v4.0.25 audit berkedip: persen awan TER-smoothing
    // (smoother400.cloudCover) satu sumber untuk semua
    // gerbang langit; data mentah berosilasi di ambang 75%
    // dulu membuat matahari/bulan/bintang/planet berkedip
    // tampil-hilang tiap refresh. -1 = belum ada frame.
    private float frameCloudPct425=-1f;
    private float smoothAnticip425=-1f,smoothClear425=0f,
        smoothWet425=0f;
    private float smoothCloudPct(){
        return frameCloudPct425>=0?frameCloudPct425:effCloud(); }
    /** Faktor mendung kontinu 0..1 dari smoothCloudF untuk
     *  tint/dim: 0 cerah-berawan sebagian, 1 mendung penuh. */
    private float cloudyF423(){
        float cf=smoothCloudF<0?0f:Math.min(1f,smoothCloudF);
        return clamp01((cf-0.45f)/0.55f); }
    private double effMoonFraction(long nowMs){
        // v4.0.23 gerhana/blood: purnama penuh (gerhana bulan
        // hanya saat purnama), bukan fase sabit + tembaga
        if(simEclipse404||"blood".equals(simMoonKind404))return 0.5;
        return simMoon>=0?simMoon:moonPhaseFraction(nowMs);
    }
    /** Katalog bintang terang nyata (subset Yale Bright Star Catalog):
     *  {RA jam, Deklinasi derajat, magnitudo, kelas warna 0=biru-putih
     *  1=putih 2=putih-hangat 3=kuning}. Posisi di layar dihitung dari
     *  Local Sidereal Time + lintang pengguna, jadi rasi benar-benar
     *  bergeser timur->barat seiring jam (spesifikasi v1.9). */
    static final double[][] STARS={
        {6.75,-16.72,-1.46,0},{6.40,-52.70,-0.74,1},{14.26,19.18,-0.05,3},
        {5.28,45.99,0.08,2},{18.62,38.78,0.03,0},{5.24,-8.20,0.13,0},
        {7.66,5.22,0.34,2},{5.92,7.41,0.42,3},{19.85,8.87,0.76,1},
        {4.60,16.51,0.86,3},{16.49,-26.43,0.96,3},{13.42,-11.16,0.97,0},
        {7.76,28.03,1.14,3},{22.96,-29.62,1.16,1},{20.69,45.28,1.25,1},
        {10.14,11.97,1.35,0},{7.58,31.89,1.58,1},{5.42,6.35,1.64,0},
        {5.60,-1.20,1.69,0},{5.68,-1.94,1.74,0},{5.53,-0.30,2.23,0},
        {11.06,61.75,1.79,3},{11.03,56.38,2.37,1},{11.90,53.69,2.44,1},
        {12.26,57.03,3.31,1},{12.90,55.96,1.77,1},{13.40,54.93,2.27,1},
        {13.79,49.31,1.86,0},{2.53,89.26,1.98,2},{14.85,74.16,2.08,3},
        {0.68,56.54,2.24,3},{0.15,59.15,2.27,1},{0.94,60.72,2.15,0},
        {1.43,60.24,2.68,1},{1.90,63.67,3.38,0},{3.41,49.86,1.79,2},
        {3.14,40.96,2.09,0},{0.14,29.09,2.06,0},{1.16,35.62,2.05,3},
        {2.07,42.33,2.26,3},{2.12,23.46,2.00,3},{0.73,-17.99,2.04,3},
        {9.46,-8.66,1.98,3},{11.82,14.57,2.11,1},{10.33,19.84,2.08,3},
        {17.59,12.56,2.07,1},{18.92,-26.30,2.02,0},{18.40,-34.38,1.85,0},
        {17.56,-37.10,1.62,0},{17.62,-42.99,1.86,2},{20.43,-56.73,1.94,0},
        {22.14,-46.96,1.74,0},{23.08,15.21,2.49,0},{23.06,28.08,2.42,3},
        {0.22,15.18,2.83,0},{21.74,9.88,2.39,3},{21.53,-5.57,2.91,2},
        {19.51,27.96,3.18,3},{20.37,40.26,2.20,2},{19.77,10.61,2.72,2},
        {17.94,51.49,2.24,3},{21.31,62.59,2.44,1},{5.99,44.95,1.90,1},
        {6.63,16.40,1.92,1},{7.45,8.29,2.89,0},{7.14,-26.39,1.84,2},
        {6.98,-28.97,1.50,0},{8.38,-59.51,1.86,0},{9.22,-69.72,1.68,1},
        {12.44,-63.10,0.76,0},{12.80,-59.69,1.25,0},{12.52,-57.11,1.63,3},
        {14.06,-60.37,0.61,0},{14.66,-60.83,-0.27,2},{16.81,-69.03,1.86,0},
        {17.24,14.39,3.35,3},{23.66,77.63,3.23,2},{3.04,4.09,2.54,3},
        {11.24,20.52,2.56,1},{17.17,-15.72,2.43,3},{19.92,6.41,2.72,2}};
    private static final int[] STAR_COLORS={0xFFCFE4FF,0xFFFFFFFF,0xFFFFF1DC,0xFFFFE3A8};
    private final float[] starX423=new float[STARS.length];
    private final float[] starY423=new float[STARS.length];
    private final boolean[] starOn423=new boolean[STARS.length];
    private static final int[][] CONSTEL423=
        {{21,22},{22,23},{23,24},{24,21},{24,25},{25,26},{26,27},
        {7,17},{17,18},{18,19},{19,20},{20,5},{7,18},{20,17},
        {31,30},{30,32},{32,33},{33,34},
        {4,14},{14,8},{8,4},
        {12,16},{15,43},{43,42},{15,42}};
    private Bitmap bmp(String name,int w){
        Bitmap b=cache.get(name); if(b!=null&&!b.isRecycled())return b;
        b=decodeAsset("ambiences/"+name);
        if(b!=null){ evict(cache,2,b); cache.put(name,b); }
        return b;
    }
    private static int alpha(int c,int a){return (Math.max(0,Math.min(255,a))<<24)|(c&0xFFFFFF);}
    private static float clamp01(double v){
        // v4.0.23 audit: NaN tidak boleh lolos jadi alpha/warna
        // hitam permanen; Math.min/max meneruskan NaN.
        return Double.isNaN(v)?0f:(float)Math.max(0,Math.min(1,v)); }
    private static float smooth(double v){v=clamp01(v);return (float)(v*v*(3-2*v));}
    /** Terbit/terbenam (jam lokal setempat) dari lintang/bujur lokasi saat ini. */
    public static double[] sunTimes(Calendar cal,double lat,double lon){
        double[] out=new double[2];
        sunTimesInto(cal,lat,lon,out);
        return out;
    }
    public static void sunTimesInto(Calendar cal,double lat,double lon,
            double[] out){
        int doy=cal.get(Calendar.DAY_OF_YEAR);
        double decl=-23.44*Math.cos(Math.toRadians(360.0/365.0*(doy+10)));
        double cosH=Math.max(-1,Math.min(1,
            -Math.tan(Math.toRadians(lat))*Math.tan(Math.toRadians(decl))));
        double half=Math.toDegrees(Math.acos(cosH))/15.0;
        double tzHours=cal.getTimeZone().getOffset(cal.getTimeInMillis())/3600000.0;
        double b=Math.toRadians(360.0/365.0*(doy-81));
        double eqMin=9.87*Math.sin(2*b)-7.53*Math.cos(b)-1.5*Math.sin(b);
        double noon=12.0-(lon-tzHours*15.0)/15.0-eqMin/60.0;
        out[0]=noon-half; out[1]=noon+half;
    }
    public static double[] sunTimes(Calendar cal){ return sunTimes(cal,36.97,127.54); }
    /** Lukisan ambience memenuhi layar dan DIAM seperti wallpaper
     *  Sailfish asli: tanpa drift, tanpa parallax, tanpa digeser mengikuti
     *  matahari (keluhan v1.5 "diputer-puter"). Yang hidup hanya cahaya,
     *  cuaca, dan musim yang sangat halus di atasnya. */
    private void drawAmbience(Canvas c,Bitmap b,int w,int h,float par,long nowMs,int a,ColorFilter cf){
        drawAmbience(c,b,w,h,par,nowMs,a,cf,null);
    }
    private void drawAmbience(Canvas c,Bitmap b,int w,int h,float par,long nowMs,int a,ColorFilter cf,String name){
        if(b==null||a<=0)return;
        float scale=Math.max((float)w/b.getWidth(),(float)h/b.getHeight());
        float dw=b.getWidth()*scale, dh=b.getHeight()*scale;
        float dx=(w-dw)/2f, dy=(h-dh)/2f;
        p.setAlpha(a); p.setShader(null); p.setColorFilter(cf);
        tmpRect.set(dx,dy,dx+dw,dy+dh);
        c.drawBitmap(b,null,tmpRect,p); p.setAlpha(255); p.setColorFilter(null);
    }

    private static int lerpColor(int a,int b,float t){
        if(Float.isNaN(t))t=0f; // v4.0.23 audit anti-NaN
        int r=(int)(Color.red(a)+(Color.red(b)-Color.red(a))*t);
        int g=(int)(Color.green(a)+(Color.green(b)-Color.green(a))*t);
        int bl=(int)(Color.blue(a)+(Color.blue(b)-Color.blue(a))*t);
        return Color.rgb(r,g,bl);
    }
    /** Nama fase hari menurut matahari setempat (untuk pratinjau/info). */
    public static String phaseName(double hour,double sr,double ss){
        if(hour<sr-0.6||hour>=ss+0.6)return "Malam · bulan berjalan";
        if(hour<sr+0.6)return "Fajar · matahari terbit";
        if(hour<(sr+ss)/2-1.5)return "Pagi · matahari naik";
        if(hour<(sr+ss)/2+1.5)return "Siang · matahari tinggi";
        if(hour<ss-0.6)return "Sore · matahari turun";
        return "Senja · matahari tenggelam";
    }
    // ===== v1.7: satu pemandangan, matahari & bulan berjalan =====
    private Bitmap foreground;
    private final Map<String,Bitmap> landscapeCache=
        new LinkedHashMap<String,Bitmap>(4,0.75f,true);
    private final Map<String,Bitmap> lampCache=
        new LinkedHashMap<String,Bitmap>(4,0.75f,true);
    /** Lanskap khas negara PENUH satu layar (aset landscapes/KEY.webp
     *  flat Sailfish v2.4 diperhalus, decode disampling ke layar);
     *  OTHER = Mercusuar halus v4.0.32 (bitmap hanya cadangan KR/JP). */
    private Bitmap foregroundBmpFor(String key){
        if(key==null||key.equals("OTHER")){
            if(foreground!=null&&!foreground.isRecycled())return foreground;
            foreground=decodeAsset("scene-foreground.png");
            return foreground;
        }
        Bitmap b=landscapeCache.get(key);
        if(b!=null&&!b.isRecycled())return b;
        b=decodeAsset("landscapes/"+key+".png");
        if(b==null)return foregroundBmpFor("OTHER");
        evict(landscapeCache,1,b);
        landscapeCache.put(key,b);
        return b;
    }
    /** Lapisan lampu negara (jendela/lampu jalan): siang mati (kaca pucat
     *  di aset utama), senja mulai menyala, malam menyala penuh. */
    private Bitmap lampBmpFor(String key){
        if(key==null||key.equals("OTHER"))return null;
        Bitmap b=lampCache.get(key);
        if(b!=null&&!b.isRecycled())return b;
        b=decodeAsset("landscapes/"+key+"-lamps.png");
        if(b==null)return null;
        evict(lampCache,1,b);
        lampCache.put(key,b);
        return b;
    }
    // ===== v4.0.37 paket aset detail maksimal (preview) =====
    // Wahyu mengizinkan aset sampai 200 MB supaya jos. Ruang itu
    // dipakai untuk plate detail transparan 2160x4800 lossless
    // yang BENAR dirender: musim Korea/Jepang, kering/basah/
    // badai Mercusuar, cuaca, fajar/senja/malam, glow malam, dan
    // awan. Ini bukan padding/upscale kosong dan bukan gambar
    // model yang menggantikan scene: semua elemen interaktif
    // vektor/data asli tetap hidup; plate hanya memperkaya
    // vegetasi, tepi air, tebing, buih, dan awan dengan alpha
    // mengikuti musim/cuaca/waktu/angin asli. Cache dibatasi
    // 8 bitmap hasil sampling layar (bukan 2160x4800 mentah),
    // jadi ukuran file besar tidak berarti memori frame besar.
    private final Map<String,Bitmap> detailCache437=
        new LinkedHashMap<String,Bitmap>(12,0.75f,true);
    private Bitmap detailBmp437(String name){
        Bitmap b=detailCache437.get(name);
        if(b!=null&&!b.isRecycled())return b;
        if(b!=null)detailCache437.remove(name);
        b=decodeAsset("detail437/"+name+".webp");
        if(b==null)return null;
        evict(detailCache437,12,b);
        detailCache437.put(name,b);
        return b;
    }
    private void drawDetail437(Canvas c,int w,int h,String name,
            int alpha,float dx,float dy,ColorFilter cf){
        if(alpha<=2)return;
        Bitmap b=detailBmp437(name);
        if(b==null)return;
        p.setStyle(Paint.Style.FILL); p.setShader(null);
        p.setAlpha(Math.max(0,Math.min(255,alpha)));
        p.setColorFilter(cf);
        // Sedikit overscan supaya sway angin tidak membuka tepi.
        tmpRect.set(-w*0.018f+dx,-h*0.004f+dy,
            w*1.018f+dx,h*1.004f+dy);
        c.drawBitmap(b,null,tmpRect,p);
        p.setColorFilter(null); p.setAlpha(255);
    }
    private void drawSceneDetail437(Canvas c,int w,int h,long nowMs,
            double hour,double elev,int weatherCode,String countryKey,
            ColorFilter cf){
        float sway=windEast()*windFactor()*w*0.0038f
            *(float)Math.sin(nowMs/7300.0);
        float swayFg=-windEast()*windFactor()*w*0.0028f
            *(float)Math.sin(nowMs/6100.0+1.3);
        float nightF=clamp01((0.10-elev)/0.30);
        nightF=nightF*nightF*(3f-2f*nightF);
        float dawnF=(hour<12.0?1f:0f)
            *clamp01(1.0-Math.abs(elev-0.02)/0.30);
        dawnF*=dawnF*(3f-2f*dawnF);
        float duskF=(hour>=12.0?1f:0f)
            *clamp01(1.0-Math.abs(elev-0.02)/0.30);
        duskF*=duskF*(3f-2f*duskF);
        if(countryKey.equals("KR")||countryKey.equals("JP")){
            String scene=countryKey.equals("KR")?"korea":"japan";
            String[] names={"winter","spring","summer","autumn"};
            int[] idx={LiveLogic.SEASON_WINTER,LiveLogic.SEASON_SPRING,
                LiveLogic.SEASON_SUMMER,LiveLogic.SEASON_AUTUMN};
            int best=0; float bestW=-1f;
            for(int i=0;i<idx.length;i++){
                float v=frameSeasonWash423[idx[i]];
                if(v>bestW){ bestW=v; best=i; }
            }
            // Di batas musim plate memudar, lalu plate musim
            // berikutnya masuk; tidak pop tengah malam.
            float seasonFade=0.38f+0.62f*smooth((bestW-0.42f)/0.58f);
            // v4.0.40 plate Korea/Jepang ditipiskan lagi +
            // landmark di-clipOut: detail menyatu di vegetasi,
            // tidak menimpa menara/apartemen/torii (tempelan)
            c.save();
            if(countryKey.equals("KR")){
                c.clipOutRect(w*0.50f,0f,w*0.76f,h*0.72f);
                c.clipOutRect(0f,h*0.58f,w*0.46f,h*0.80f);
            }else{
                c.clipOutRect(w*0.55f,h*0.30f,w*0.92f,h*0.78f);
            }
            drawDetail437(c,w,h,scene+"-"+names[best]+"-mid",
                (int)(54*seasonFade),sway,0f,cf);
            boolean snowCode=(weatherCode>=71&&weatherCode<=77)
                ||weatherCode==85||weatherCode==86;
            float snowF=Math.max(snowCode?0.78f:0f,
                Math.max(0f,Math.min(1f,snowAccum))*0.55f);
            // v4.0.37 audit: hanya plate cuaca TERKUAT
            // per frame (dulu hujan+salju+kabut+fajar bisa
            // 8 plate mid/fg + awan 6 > cache 8: evict+
            // recycle tengah frame lalu decode ulang frame
            // berikut = thrash/OOM/native crash).
            String wx=null; float wxF=0.03f; int wxA=64;
            if(smoothRainF>wxF){wx="rain";wxF=smoothRainF;wxA=64;}
            if(snowF>wxF){wx="snow";wxF=snowF;wxA=68;}
            if(smoothFogF>wxF){wx="fog";wxF=smoothFogF;wxA=56;}
            // v4.0.42 rim waktu KR/JP lengkap: dawn/dusk/night
            // (dulu hanya dawn; plate dusk/night baru vektor)
            if(wx==null){
                if(dawnF>0.03f){wx="dawn";wxF=dawnF;wxA=50;}
                if(duskF>wxF){wx="dusk";wxF=duskF;wxA=52;}
                if(nightF>wxF){wx="night";wxF=nightF;wxA=46;}
            }
            if(wx!=null)drawDetail437(c,w,h,scene+"-"+wx+"-mid",
                (int)(wxA*wxF),sway,0f,cf);
            drawDetail437(c,w,h,scene+"-"+names[best]+"-fg",
                (int)(64*seasonFade),swayFg,0f,cf);
            if(wx!=null)drawDetail437(c,w,h,scene+"-"+wx+"-fg",
                (int)((wxA+8)*wxF),swayFg,0f,cf);
            if(nightF>0.03f)
                drawDetail437(c,w,h,scene+"-night-glow",
                    (int)(64*nightF),0f,0f,null);
            int month442=sceneCalCache!=null
                ?sceneCalCache.get(Calendar.MONTH)+1:1;
            drawDetail437(c,w,h,scene+"-month"+month442+"-mid",
                30,sway,0f,cf);
            // v4.0.42 aksen bulan foreground (plate vektor
            // baru) ikut sway fg berlawanan mid
            drawDetail437(c,w,h,scene+"-month"+month442+"-fg",
                LiveLogic.monthFgAlpha442(false),swayFg,0f,cf);
            c.restore();
            return;
        }
        // Mercusuar: kering <-> basah mengikuti hujan asli,
        // badai menambah buih, fajar/senja/malam menambah rim
        // cahaya. Sorot/bendera/windsock/perahu/asap/lampu
        // vektor interaktif tetap digambar di drawMercusuarHalus432.
        // v4.0.39 BUG screenshot Wahyu: plate detail
        // bertumpuk (dry+dusk+fg) alpha 116-202 di atas
        // mercusuar/rumah/laut jadi wash tembus + bunga
        // menimpa tebing. Sekarang alpha dipotong ~1/3,
        // plate hanya di daratan/foreground (y>=0,60h),
        // dan badan mercusuar+rumah di-clipOut supaya
        // landmark tetap tegas, bukan tertutup tekstur.
        c.save();
        c.clipRect(0,h*0.60f,w,h);
        c.clipOutRect(w*0.495f,h*0.60f,w*0.670f,h*0.715f);
        c.clipOutRect(w*0.635f,h*0.555f,w*0.850f,h*0.680f);
        boolean rainCode=(weatherCode>=51&&weatherCode<=67)
            ||(weatherCode>=80&&weatherCode<=82)||weatherCode>=95;
        float wetF=clamp01(smoothRainF*1.25f+(rainCode?0.30f:0f)
            +smoothStormF*0.35f);
        if(wetF<0.97f){
            int a=(int)(58*(1f-wetF*0.72f));
            drawDetail437(c,w,h,"mercusuar-dry-mid",a,sway,0f,cf);
        }
        if(wetF>0.03f){
            int a=(int)(66*wetF);
            drawDetail437(c,w,h,"mercusuar-wet-mid",a,sway,0f,cf);
        }
        // satu rim waktu terkuat saja (audit cache)
        String tm=null; float tmF=0.03f;
        if(dawnF>tmF){tm="dawn";tmF=dawnF;}
        if(duskF>tmF){tm="dusk";tmF=duskF;}
        if(nightF>tmF){tm="night";tmF=nightF;}
        if(tm!=null)drawDetail437(c,w,h,"mercusuar-"+tm+"-mid",
            (int)(38*tmF),sway,0f,cf);
        if(wetF<0.97f){
            int a=(int)(76*(1f-wetF*0.72f));
            drawDetail437(c,w,h,"mercusuar-dry-fg",a,swayFg,0f,cf);
        }
        if(wetF>0.03f){
            int a=(int)(84*wetF);
            drawDetail437(c,w,h,"mercusuar-wet-fg",a,swayFg,0f,cf);
        }
        // satu rim waktu terkuat saja (audit cache)
        tm=null; tmF=0.03f;
        if(dawnF>tmF){tm="dawn";tmF=dawnF;}
        if(duskF>tmF){tm="dusk";tmF=duskF;}
        if(nightF>tmF){tm="night";tmF=nightF;}
        if(tm!=null)drawDetail437(c,w,h,"mercusuar-"+tm+"-fg",
            (int)(38*tmF),swayFg,0f,cf);
        if(smoothStormF>0.03f){
            // v4.0.42 badai lapisan tengah (dulu hanya fg)
            drawDetail437(c,w,h,"mercusuar-storm-mid",
                (int)(70*smoothStormF),sway*1.4f,0f,cf);
            drawDetail437(c,w,h,"mercusuar-storm-fg",
                (int)(90*smoothStormF),swayFg*1.8f,0f,cf);
        }
        if(nightF>0.03f)
            drawDetail437(c,w,h,"mercusuar-night-glow",
                (int)(64*nightF),0f,0f,null);
        // v4.0.39 plate aksen bulanan (fenologi/flamboyan)
        // + v4.0.42 foreground bulanan ikut sway fg
        int month442m=sceneCalCache!=null
            ?sceneCalCache.get(Calendar.MONTH)+1:1;
        drawDetail437(c,w,h,"mercusuar-month"+month442m+"-mid",
            42,sway,0f,cf);
        drawDetail437(c,w,h,"mercusuar-month"+month442m+"-fg",
            LiveLogic.monthFgAlpha442(true),swayFg,0f,cf);
        c.restore();
    }
    /** Awan plate detail: hanyut kontinu searah angin asli dan
     *  alpha mengikuti lapisan awan/cuaca; cerah = hilang. */
    private void drawCloudDetail437(Canvas c,int w,int h,long nowMs,
            double hour,double elev,int weatherCode){
        float cloudF=Math.max(0f,Math.min(1f,smoothCloudF));
        if(cloudF<=0.03f&&smoothStormF<=0.03f)return;
        float drift=(cloudDrift[2]-0.25f)*w
            +windEast()*windFactor()*w*0.018f
                *(float)Math.sin(nowMs/19000.0);
        float nightF=clamp01((0.10-elev)/0.30);
        nightF=nightF*nightF*(3f-2f*nightF);
        float dawnF=(hour<12.0?1f:0f)
            *clamp01(1.0-Math.abs(elev-0.02)/0.30);
        float duskF=(hour>=12.0?1f:0f)
            *clamp01(1.0-Math.abs(elev-0.02)/0.30);
        boolean precip=(weatherCode>=51&&weatherCode<=67)
            ||(weatherCode>=71&&weatherCode<=77)
            ||(weatherCode>=80&&weatherCode<=86)||weatherCode>=95;
        float cirrusF=cloudF*(precip?0f:1f)
            *(1f-Math.max(smoothRainF,smoothStormF));
        if(cirrusF>0.03f&&cloudF<0.55f)
            drawDetail437(c,w,h,"cloud-cirrus",
                (int)(62*cirrusF),drift*0.72f,0f,null);
        float cumulusF=cloudF*(1f-smoothStormF*0.72f);
        if(cumulusF>0.03f)
            drawDetail437(c,w,h,"cloud-cumulus",
                (int)(82*cumulusF),drift,0f,null);
        String ct=null; float ctF=0.03f;
        if(dawnF>ctF){ct="dawn";ctF=dawnF;}
        if(duskF>ctF){ct="dusk";ctF=duskF;}
        if(nightF>ctF){ct="night";ctF=nightF;}
        if(ct!=null&&cloudF>0.03f)
            drawDetail437(c,w,h,"cloud-"+ct,
                (int)(74*cloudF*ctF),drift*0.9f,0f,null);
        if(smoothStormF>0.03f)
            drawDetail437(c,w,h,"cloud-storm",
                (int)(118*smoothStormF),drift*1.25f,0f,null);
        // v4.0.42 genus awan plate (vektor, bukan model):
        // satu genus terkuat per frame dari data asli
        int genus442=LiveLogic.cloudGenusPlate442(
            cloudF,smoothStormF,smoothFogF);
        if(genus442>0){
            String[] gn={"","cloud-altocumulus",
                "cloud-stratocumulus","cloud-stratus",
                "cloud-cumulonimbus"};
            int ga=genus442==4?(int)(96*smoothStormF)
                :(int)(72*cloudF);
            drawDetail437(c,w,h,gn[genus442],ga,
                drift*(genus442==1?0.8f:1.05f),0f,null);
        }
    }
    /** v4.0.42 detail VEKTOR kode foreground (bukan plate,
     *  bukan model): rumput berayun angin asli, kilau air
     *  berkelip, titik bunga aksen bulan. Posisi deterministik
     *  hash indeks (tanpa RNG/alokasi per frame), alpha rendah
     *  + clip landmark supaya menyatu, bukan tempelan.
     *  ~420 elemen kecil; skala mengikuti w/h jadi tajam di
     *  layar berapa pun (vektor sejati). */
    private void drawVectorRich442(Canvas c,int w,int h,
            long nowMs,double elev,String countryKey){
        boolean merc=countryKey.equals("OTHER");
        boolean kr=countryKey.equals("KR");
        float nightF=clamp01((0.10-elev)/0.30);
        float dayA=1f-0.55f*nightF;
        float lean=windEast()*windFactor()*w*0.010f;
        int month=sceneCalCache!=null
            ?sceneCalCache.get(Calendar.MONTH)+1:1;
        int accent=LiveLogic.monthAccent442(merc,month);
        c.save();
        if(kr)c.clipOutRect(0f,h*0.925f,w*0.30f,h);
        else if(merc){
            c.clipRect(0,h*0.80f,w,h);
            c.clipOutRect(w*0.495f,h*0.80f,w*0.670f,h*0.90f);
        }else c.clipOutRect(w*0.34f,h*0.82f,w*0.66f,h*0.96f);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        // rumput foreground berayun (fase per helai)
        int blades=260;
        for(int i=0;i<blades;i++){
            float u=hash442(i,1);
            float v=hash442(i,2);
            float x=u*w;
            float baseY=h*(0.945f+0.055f*v);
            float len=h*(0.016f+0.030f*v);
            float sway=(float)Math.sin(nowMs/1600.0+i*1.71)
                *w*0.0022f*(0.4f+windFactor());
            p.setStrokeWidth(Math.max(1.1f,w*0.0016f*(0.6f+v)));
            int gc=merc?0xFF3E7A3A:kr?0xFF2E6E42:0xFF356E46;
            p.setColor(alpha(gc,(int)((46+64*v)*dayA)));
            float tipX=x+lean*(0.4f+v)+sway;
            c.drawLine(x,baseY,(x+tipX)/2f,baseY-len*0.55f,p);
            c.drawLine((x+tipX)/2f,baseY-len*0.55f,tipX,baseY-len,p);
        }
        // kilau air: garis pendek berkelip fase beda
        float waterY0=merc?0.865f:0.952f;
        int glints=110;
        for(int i=0;i<glints;i++){
            float u=hash442(i,3);
            float v=hash442(i,4);
            float tw=0.5f+0.5f*(float)Math.sin(
                nowMs/900.0+i*2.39);
            if(tw<0.25f)continue;
            float x=u*w, y=h*(waterY0+(0.995f-waterY0)*v);
            float len=w*(0.012f+0.030f*v)*tw;
            p.setStrokeWidth(Math.max(1f,w*0.0018f));
            p.setColor(alpha(0xFFDFF2F8,
                (int)(70*tw*dayA*(1f-smoothRainF*0.7f))));
            c.drawLine(x-len/2f,y,x+len/2f,y,p);
        }
        // titik bunga aksen bulan di rumput foreground
        p.setStyle(Paint.Style.FILL);
        int dots=70;
        for(int i=0;i<dots;i++){
            float u=hash442(i,5);
            float v=hash442(i,6);
            float x=u*w, y=h*(0.935f+0.060f*v);
            float r=w*(0.0022f+0.0032f*v);
            float sway=(float)Math.sin(nowMs/1600.0+i*2.13)
                *w*0.0016f*(0.4f+windFactor());
            p.setColor(alpha(accent,(int)(120*dayA)));
            c.drawCircle(x+sway,y,r,p);
            p.setColor(alpha(0xFFF6B834,(int)(150*dayA)));
            c.drawCircle(x+sway,y,r*0.42f,p);
        }
        c.restore();
        p.setAlpha(255);
    }
    private static float hash442(int i,int salt){
        double x=Math.sin(i*127.1+salt*311.7)*43758.5453;
        return (float)(x-Math.floor(x));
    }
    private static float lerpF(float a,float b,float t){return a+(b-a)*t;}
    /** Interpolasi warna dari keyframe t=0..1 (malam->fajar->pagi->siang). */
    private static int keyColor(int[] cols,float[] ts,float t){
        if(t<=ts[0])return cols[0];
        for(int i=1;i<ts.length;i++)if(t<=ts[i]){
            float u=(t-ts[i-1])/(ts[i]-ts[i-1]);
            u=(float)(0.5-0.5*Math.cos(Math.PI*u)); // v2.9.0 cosine halus
            return lerpColor(cols[i-1],cols[i],u);
        }
        return cols[cols.length-1];
    }
    /** v2.9.0: pendaran difus matahari/bulan tertutup awan tebal —
     *  helai mendatar bertepi pudar, bukan lingkaran translusen kasar. */
    private void drawSoftGlow(Canvas c,float x,float y,float r,int col,float strength){
        if(strength<=0.01f)return;
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        for(int i=-7;i<=7;i++){
            float fy=i/7f;
            float len=r*2.6f*(float)Math.sqrt(Math.max(0,1-fy*fy));
            p.setStrokeWidth(Math.max(1.5f,r*0.16f));
            p.setColor(alpha(col,(int)(34*strength*(1-Math.abs(fy)*0.75f))));
            c.drawLine(x-len/2f,y+fy*r*1.35f,x+len/2f,y+fy*r*1.35f,p);
        }
        p.setStyle(Paint.Style.FILL);
    }
    /** v4.0.21 glow cahaya menara HALUS: gradasi radial
     *  7 stop feather ke nol, dither, tanpa garis bertingkat
     *  dan tanpa tepi lingkaran (keluhan cahaya tidak halus). */
    private void drawFeatherGlow(Canvas c,float x,float y,float r,
                                 int col,float strength){
        if(strength<=0.01f||r<=1f)return;
        float st=Math.min(1.6f,strength);
        p.setStyle(Paint.Style.FILL); p.setDither(true);
        gradCols7[0]=alpha(col,(int)(52*st));
        gradCols7[1]=alpha(col,(int)(40*st));
        gradCols7[2]=alpha(col,(int)(29*st));
        gradCols7[3]=alpha(col,(int)(19*st));
        gradCols7[4]=alpha(col,(int)(11*st));
        gradCols7[5]=alpha(col,(int)(5*st));
        gradCols7[6]=alpha(col,0);
        p.setShader(new RadialGradient(x,y,r,gradCols7,
            GRAD_POS_FEATHER,Shader.TileMode.CLAMP));
        c.drawCircle(x,y,r,p);
        p.setShader(null); p.setDither(false);
    }
    /** v3.0.0: bank awan tebal berlapis menutupi cakram matahari/bulan
     *  saat mendung — gumpalan blur abu-putih/slate yang melayang pelan
     *  mengikuti angin, tepinya pudar, tengahnya cukup pekat untuk
     *  menyembunyikan cakram di belakangnya. */

    /** v4.0.40 AWAN KLASIFIKASI KOREA interaktif (gambar
     *  klasifikasi Wahyu): cirrus, cirrocumulus, cirrostratus
     *  (tinggi), altocumulus, altostratus (menengah),
     *  stratocumulus, cumulus, stratus, cumulonimbus, nimbus
     *  (rendah). Bobot dari lapisan awan asli tinggi/
     *  menengah/rendah + cuaca + hujan/badai/kabut +
     *  kelembapan (LiveLogic.cloudGenus440), hanyut mengikuti
     *  angin asli (tinggi lebih cepat), warna mengikuti
     *  elevasi matahari. Satu sistem bentuk, tidak bertumpuk
     *  dengan plate/generik. */
    private void drawCloudGenus440(Canvas c,int w,int h,long nowMs,
            double elev,int weatherCode,boolean day){
        if(smoothCloudF<=0.03f&&smoothStormF<=0.03f
                &&smoothFogF<=0.03f)return;
        float hum=smoothHumidF>=0?smoothHumidF/100f:0.65f;
        float[] g=LiveLogic.cloudGenus440(
            Math.max(0f,smoothCloudHigh),Math.max(0f,smoothCloudMid),
            Math.max(0f,smoothCloudLow),Math.max(0f,smoothCloudF),
            weatherCode,smoothRainF,smoothStormF,smoothFogF,hum);
        float nightF=clamp01((0.10-elev)/0.30);
        int lit=day?0xFFFFFFFF:0xFF9FB4C6;
        int mid=day?0xFFDCE8F0:0xFF6E8296;
        int shade=day?0xFFA8BCC9:0xFF46586A;
        int dark=day?0xFF5E6E7C:0xFF2E3A47;
        float sunSide=sunProg<0.5f?-1f:1f;
        // posisi hanyut per ketinggian dari drift angin asli
        float driftHi=(cloudDrift[0]-0.25f)*w;
        float driftMd=(cloudDrift[2]-0.25f)*w;
        float driftLo=(cloudDrift[4]-0.25f)*w;
        // --- TINGGI ---
        if(g[0]>0.04f){ // cirrus: helai kait feather
            int a=(int)(24*g[0]*LiveLogic.cirrusStreak435(
                Math.max(0f,smoothCloudF),
                Math.max(smoothRainF,smoothStormF))/0.22f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            for(int i=0;i<5;i++){
                float cx=driftHi+w*(0.18f+0.17f*i);
                float cy=h*(0.06f+0.028f*i)
                    +(float)Math.sin(i*2.39)*h*0.011f;
                for(float copy=0f;copy>=-1.5f;copy-=1.5f){
                    float ccx=cx+copy*w;
                    if(ccx<-0.4f*w||ccx>1.4f*w)continue;
                    for(int q=0;q<3;q++){
                        p.setStrokeWidth(Math.max(1f,
                            h*0.006f*(1f-q*0.28f)));
                        p.setColor(alpha(lit,
                            Math.max(0,(int)(a*(0.35f+0.3f*q)))));
                        lowerPath413.reset();
                        lowerPath413.moveTo(ccx-w*0.16f,
                            cy+q*h*0.008f);
                        lowerPath413.quadTo(ccx,
                            cy-h*0.020f+q*h*0.008f,
                            ccx+w*0.13f,cy-h*0.006f+q*h*0.008f);
                        lowerPath413.quadTo(ccx+w*0.17f,
                            cy-h*0.016f+q*h*0.008f,
                            ccx+w*0.19f,cy-h*0.002f+q*h*0.008f);
                        c.drawPath(lowerPath413,p);
                    }
                }
            }
            p.setStyle(Paint.Style.FILL);
        }
        if(g[1]>0.04f){ // cirrocumulus: sisik kecil beriak
            int a=(int)(40*g[1]);
            for(int r=0;r<4;r++)for(int i=0;i<9;i++){
                float cx=driftHi+w*(0.10f+0.10f*i
                    +(r%2)*0.045f);
                float cy=h*(0.10f+0.030f*r)
                    +(float)Math.sin(i*1.3+r)*h*0.010f;
                for(float copy=0f;copy>=-1.5f;copy-=1.5f){
                    float ccx=cx+copy*w;
                    if(ccx<-0.2f*w||ccx>1.2f*w)continue;
                    drawWisp(c,ccx,cy,w*0.075f,h*0.011f,lit,
                        Math.max(0,a-(r+i)%3*9));
                }
            }
        }
        if(g[2]>0.04f){ // cirrostratus: selubung tipis merata
            // v4.0.41 lembar selebar layar (1,15w) DIBUANG:
            // terbaca kotak/pita panjang (screenshot Wahyu);
            // dipecah helai pendek tumpang-tindih bergeser y
            int a=(int)(17*g[2]);
            for(int i=0;i<3;i++)for(int k=0;k<3;k++){
                float cx=driftHi*0.4f+w*(0.20f+0.30f*k
                    +(i%2)*0.11f);
                for(float copy=0f;copy>=-1.5f;copy-=1.5f){
                    float ccx=cx+copy*w;
                    if(ccx<-0.35f*w||ccx>1.35f*w)continue;
                    drawWisp(c,ccx,h*(0.12f+0.055f*i)
                        +(k-1)*h*0.016f
                        +(float)Math.sin(i*3.1+k*1.7)*h*0.010f,
                        w*(0.34f+0.09f*((i+k)%3)),h*0.024f,
                        lit,Math.max(0,a-i*7-k*3));
                }
            }
        }
        // --- MENENGAH ---
        if(g[3]>0.04f){ // altocumulus: baris gumpalan sedang
            int a=(int)(52*g[3]);
            for(int r=0;r<3;r++)for(int i=0;i<6;i++){
                // v4.0.44 jitter posisi+alpha: baris grid
                // rapi terbaca titik-titik beraturan
                float cx=driftMd+w*(0.08f+0.16f*i+(r%2)*0.07f)
                    +(float)Math.sin(i*2.71+r*4.13)*w*0.030f;
                float cy=h*(0.24f+0.045f*r)
                    +(float)Math.sin(i*1.93+r*2.87)*h*0.012f;
                for(float copy=0f;copy>=-1.5f;copy-=1.5f){
                    float ccx=cx+copy*w;
                    if(ccx<-0.25f*w||ccx>1.25f*w)continue;
                    drawWisp(c,ccx,cy+h*0.008f,w*0.13f,
                        h*0.016f,shade,Math.max(0,a*2/3));
                    drawWisp(c,ccx+sunSide*w*0.012f,cy,
                        w*0.11f,h*0.018f,mid,a);
                    drawWisp(c,ccx+sunSide*w*0.02f,
                        cy-h*0.010f,w*0.07f,h*0.013f,lit,
                        Math.max(0,a*3/4));
                }
            }
        }
        if(g[4]>0.04f){ // altostratus: lembar abu halus
            // v4.0.41 dipecah helai pendek (bukan 1,2w lurus)
            int a=(int)(27*g[4]);
            for(int i=0;i<3;i++)for(int k=0;k<3;k++){
                float cx=driftMd*0.5f+w*(0.18f+0.32f*k
                    +(i%2)*0.13f);
                for(float copy=0f;copy>=-1.5f;copy-=1.5f){
                    float ccx=cx+copy*w;
                    if(ccx<-0.35f*w||ccx>1.35f*w)continue;
                    drawWisp(c,ccx,h*(0.26f+0.06f*i)
                        +(k-1)*h*0.018f
                        +(float)Math.sin(i*2.7+k*2.3)*h*0.011f,
                        w*(0.36f+0.10f*((i+2*k)%3)),h*0.030f,
                        i==1?shade:mid,Math.max(0,a-i*9-k*4));
                }
            }
        }
        // --- RENDAH ---
        if(g[5]>0.04f){ // stratocumulus: gulungan lumpy
            int a=(int)(88*g[5]);
            for(int i=0;i<5;i++){
                float cx=driftLo+w*(0.12f+0.20f*i);
                float cy=h*0.40f+(i%2)*h*0.025f;
                for(float copy=0f;copy>=-1.5f;copy-=1.5f){
                    float ccx=cx+copy*w;
                    if(ccx<-0.3f*w||ccx>1.3f*w)continue;
                    drawWisp(c,ccx,cy+h*0.014f,w*0.24f,
                        h*0.022f,shade,Math.max(0,a*3/4));
                    for(int q=0;q<3;q++)
                        drawWisp(c,ccx+(q-1)*w*0.07f,
                            cy-h*0.008f-Math.abs(q-1)*-h*0.004f,
                            w*0.13f,h*0.024f,mid,a);
                    drawWisp(c,ccx+sunSide*w*0.03f,
                        cy-h*0.020f,w*0.12f,h*0.016f,lit,
                        Math.max(0,a*2/3));
                }
            }
        }
        if(g[6]>0.04f){ // cumulus: menara dasar datar
            int a=(int)(96*g[6]);
            for(int i=0;i<3;i++){
                float cx=driftLo+w*(0.22f+0.30f*i);
                float cy=h*(0.36f+0.03f*(i%2));
                for(float copy=0f;copy>=-1.5f;copy-=1.5f){
                    float ccx=cx+copy*w;
                    if(ccx<-0.3f*w||ccx>1.3f*w)continue;
                    drawWisp(c,ccx,cy+h*0.030f,w*0.26f,
                        h*0.020f,shade,Math.max(0,a*2/3));
                    for(int q=0;q<5;q++){
                        float u=q/4f;
                        float dome=(float)Math.sin(Math.PI*u);
                        drawWisp(c,ccx+(u-0.5f)*w*0.18f,
                            cy-h*(0.01f+0.045f*dome),
                            w*(0.10f+0.07f*dome),h*0.030f,mid,a);
                    }
                    drawWisp(c,ccx+sunSide*w*0.025f,
                        cy-h*0.058f,w*0.11f,h*0.026f,lit,
                        Math.max(0,a*3/4));
                }
            }
        }
        if(g[7]>0.04f){ // stratus: lembar datar rendah
            // v4.0.41 dipecah helai pendek (bukan 1,25w lurus)
            int a=(int)(25*g[7]);
            for(int i=0;i<3;i++)for(int k=0;k<3;k++){
                float cx=driftLo*0.3f+w*(0.20f+0.30f*k
                    +(i%2)*0.10f);
                for(float copy=0f;copy>=-1.5f;copy-=1.5f){
                    float ccx=cx+copy*w;
                    if(ccx<-0.35f*w||ccx>1.35f*w)continue;
                    drawWisp(c,ccx,h*(0.44f+0.035f*i)
                        +(k-1)*h*0.015f
                        +(float)Math.sin(i*3.7+k*1.3)*h*0.009f,
                        w*(0.35f+0.09f*((2*i+k)%3)),h*0.022f,
                        i==0?mid:shade,Math.max(0,a-i*10-k*4));
                }
            }
        }
        if(g[8]>0.04f){ // cumulonimbus: menara badai + landasan
            int a=(int)(130*g[8]);
            float cx=w*0.68f+driftLo*0.5f;
            drawWisp(c,cx,h*0.13f,w*0.52f,h*0.035f,mid,
                Math.max(0,a*3/4)); // landasan anvil
            for(int q=0;q<6;q++){
                float u=q/5f;
                drawWisp(c,cx+(u-0.5f)*w*0.16f
                    +(float)Math.sin(nowMs/9000.0+q)*w*0.006f,
                    h*(0.40f-0.045f*q),w*(0.30f-0.025f*q),
                    h*0.045f,q<2?dark:shade,a);
            }
            drawWisp(c,cx+sunSide*w*0.05f,h*0.17f,w*0.20f,
                h*0.035f,lit,Math.max(0,a/2));
            // tirai hujan di bawah dasar gelap
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            for(int i=0;i<14;i++){
                float rx=cx-w*0.13f+i*w*0.02f;
                p.setStrokeWidth(Math.max(1f,w*0.0022f));
                p.setColor(alpha(shade,
                    Math.max(0,(int)(a*0.35f))));
                c.drawLine(rx,h*0.43f,
                    rx+windEast()*w*0.02f,h*0.52f,p);
            }
            p.setStyle(Paint.Style.FILL);
        }
        if(g[9]>0.04f){ // nimbus: gelap compang-camping hujan
            int a=(int)(118*g[9]);
            for(int i=0;i<4;i++){
                float cx=driftLo+w*(0.16f+0.24f*i);
                float cy=h*(0.38f+0.02f*(i%2));
                for(float copy=0f;copy>=-1.5f;copy-=1.5f){
                    float ccx=cx+copy*w;
                    if(ccx<-0.3f*w||ccx>1.3f*w)continue;
                    drawWisp(c,ccx,cy,w*0.30f,h*0.034f,dark,a);
                    drawWisp(c,ccx-w*0.05f,cy+h*0.022f,
                        w*0.20f,h*0.022f,dark,
                        Math.max(0,a*3/4));
                    drawWisp(c,ccx+sunSide*w*0.04f,
                        cy-h*0.018f,w*0.16f,h*0.020f,shade,
                        Math.max(0,a/2));
                }
            }
        }
    }
    private void drawCloudBank(Canvas c,float x,float y,float r,long nowMs,
                               float cf,boolean day){
        float drift=(float)Math.sin(nowMs/26000.0)*r*0.55f
            +(float)Math.sin(nowMs/9000.0)*r*0.12f;
        int base=day?0xFFD7DEE4:0xFF5E6E80;
        int dark=day?0xFF9AA9B5:0xFF424F5E;
        float cover=Math.max(0.55f,cf);
        // lapisan gelap bawah, lalu gumpalan terang di atasnya
        drawWisp(c,x+drift,y+r*0.55f,r*5.2f,r*0.85f,dark,(int)(150*cover));
        drawWisp(c,x+drift-r*0.4f,y+r*0.10f,r*4.6f,r*1.05f,base,(int)(185*cover));
        drawWisp(c,x+drift+r*0.9f,y-r*0.35f,r*3.4f,r*0.85f,base,(int)(165*cover));
        drawWisp(c,x+drift-r*1.3f,y-r*0.15f,r*2.8f,r*0.75f,base,(int)(150*cover));
        drawWisp(c,x+drift+r*0.2f,y+r*0.75f,r*3.8f,r*0.65f,dark,(int)(120*cover));
    }
    private static float keyFloat(float[] vals,float[] ts,float t){
        if(t<=ts[0])return vals[0];
        for(int i=1;i<ts.length;i++)if(t<=ts[i])
            return lerpF(vals[i-1],vals[i],(t-ts[i-1])/(ts[i]-ts[i-1]));
        return vals[vals.length-1];
    }
    /** Tint cahaya untuk foreground yang sama: malam biru gelap, fajar/
     *  senja hangat, siang terang. Gambarnya tidak pernah berganti. */
    // v3.6.0 audit hot loop: gradien langit & tint adegan di-cache;
    // warna berubah sangat pelan, kebanyakan frame memakai ulang
    // shader/filter yang sama (tanpa alokasi array/ColorMatrix).
    private Shader cachedSkyShader=null; private int cachedSkyH=-1;
    private final int[] cachedSkyCols=new int[5];
    private final int[] cachedSkyColsArr=new int[5];
    private static final float[] SKY_GRAD_POS=
        {0f,0.24f,0.46f,0.64f,0.82f};
    // v4.0.38 gradasi langit 33 stop kubik monoton
    // (dulu 5 stop garis lurus: kemiringan patah di tiap
    // stop + datar CLAMP di bawah 0,82 = pita horizontal
    // di video Wahyu). Posisi stop merata 0..1.
    // v4.0.44 129 stop (dulu 65): langkah warna antar-stop
    // <1 LSB, tidak ada tangga yang bisa terbaca mata
    private static final float[] SKY_GRAD_POS438=
        LiveLogic.evenStops438(129);
    // v4.0.7 array gradien dipakai ulang (gerhana/kilat):
    // dulu new int[]/float[] + Path + RectF tiap frame
    private final int[] gradCols3=new int[3];
    private final int[] gradCols4=new int[4];
    // v4.0.23 audit jank: array warna gradien matahari/
    // bulan dipakai ulang (shader menyalin isinya, pola
    // yang sama dengan gradCols3/4 di atas); dulu 6-9
    // array baru tiap frame saat matahari/bulan tampil.
    private final int[] gradCols5=new int[5];
    private final int[] gradCols7=new int[7];
    private final int[] gradCols8=new int[8];
    private static final float[] GRAD_POS_SUNWASH=
        {0f,0.30f,0.58f,0.82f,1f};
    private static final float[] GRAD_POS_SUNMAIN=
        {0f,0.055f,0.13f,0.24f,0.42f,0.64f,0.84f,1f};
    private static final float[] GRAD_POS_SUNCORE=
        {0f,0.34f,0.68f,1f};
    private static final float[] GRAD_POS_MOONSKY=
        {0f,0.14f,0.28f,0.44f,0.62f,0.80f,0.92f,1f};
    private static final float[] GRAD_POS_MOONNEAR=
        {0f,0.36f,0.70f,1f};
    private static final float[] GRAD_POS_MOONHOR=
        {0f,0.38f,0.72f,1f};
    private static final float[] GRAD_POS_FEATHER=
        {0f,0.22f,0.42f,0.60f,0.76f,0.90f,1f};
    private static final float[] GRAD_POS_MOONGLOW=
        {0f,0.22f,0.40f,0.58f,0.76f,0.90f,1f};
    private static final float[] GRAD_POS3={0f,0.72f,1f};
    private static final float[] GRAD_POS3B={0f,0.68f,1f};
    private static final float[] GRAD_POS3C={0f,0.55f,1f};
    private static final float[] GRAD_POS4={0f,0.34f,0.64f,1f};
    private final Path clipPath407=new Path();
    private Shader skyGradient(int h,int c0,int c1,int c2,int c3,int c4){
        // v4.0.7 cache gradien langit; v4.0.23 kuantisasi
        // diperhalus langkah 2 + pembulatan (dulu 5-bit
        // langkah 8 potong-bawah: langit senja melangkah
        // 1 frame saat stop menyeberangi bucket)
        // v4.0.41 kuantisasi langkah-2 DIBUANG: warna anchor
        // persis apa adanya (kuantisasi ikut menyumbang
        // tangga banding); cache tetap per warna persis,
        // warna langit asli berubah sangat pelan
        if(cachedSkyShader==null||cachedSkyH!=h
            ||cachedSkyCols[0]!=c0||cachedSkyCols[1]!=c1
            ||cachedSkyCols[2]!=c2||cachedSkyCols[3]!=c3
            ||cachedSkyCols[4]!=c4){
            cachedSkyH=h;
            cachedSkyCols[0]=c0; cachedSkyCols[1]=c1; cachedSkyCols[2]=c2;
            cachedSkyCols[3]=c3; cachedSkyCols[4]=c4;
            cachedSkyColsArr[0]=c0; cachedSkyColsArr[1]=c1;
            cachedSkyColsArr[2]=c2; cachedSkyColsArr[3]=c3;
            cachedSkyColsArr[4]=c4;
            cachedSkyShader=new LinearGradient(0,0,0,h,
                LiveLogic.smoothGradientStops438(
                    cachedSkyColsArr,SKY_GRAD_POS,129),
                SKY_GRAD_POS438,Shader.TileMode.CLAMP);
        }
        return cachedSkyShader;
    }
    // v4.0.38 deband langit: Paint.DITHER_FLAG tidak
    // berpengaruh di hardware canvas, jadi banding 8-bit
    // di daerah gradasi pelan dipecah noise statis
    // +-1 LSB (alpha <=6, tidak berkedip antar-frame,
    // tidak terbaca sebagai grain). Tile 384px diulang
    // BitmapShader REPEAT di atas langit saja.
    private Bitmap debandBmp438=null;
    private Shader debandShader438=null;
    private void drawSkyDeband438(Canvas c,int w,int h){
        if(debandShader438==null){
            try{
                int n=384;
                Bitmap b=Bitmap.createBitmap(n,n,
                    Bitmap.Config.ARGB_8888);
                int[] px=new int[n*n];
                for(int y=0;y<n;y++)for(int x=0;x<n;x++){
                    int hash=(x*374761393+y*668265263);
                    hash=(hash^(hash>>13))*1274126177;
                    hash^=hash>>16;
                    int v=hash&0xFF;
                    // v4.0.44 noise mikro alpha 0..6 (0..3 terlalu
                    // lemah: banding masih terbaca di HP Wahyu),
                    // tanda dari bit hash
                    // (bukan paritas papan catur (x+y)&1 yang
                    // bisa terbaca pola kotak halus)
                    px[y*n+x]=((hash>>>8)&1)==0
                        ?(((v%7)<<24)|0x00FFFFFF)
                        :(((v%7)<<24)|0x00000000);
                }
                b.setPixels(px,0,n,0,0,n,n);
                debandBmp438=b;
                debandShader438=new BitmapShader(b,
                    Shader.TileMode.REPEAT,
                    Shader.TileMode.REPEAT);
            }catch(Throwable oom){
                debandShader438=null; return;
            }
        }
        p.setStyle(Paint.Style.FILL);
        p.setShader(debandShader438);
        p.setAlpha(255); p.setColorFilter(null);
        // v4.0.44 penuh sampai bawah: tepi 0,80h lama
        // bisa terbaca garis horizontal; lanskap di
        // atasnya menutup bagian bawah apa adanya
        c.drawRect(0,0,w,h,p);
        p.setShader(null);
    }
    private ColorFilter cachedSceneTint=null;
    private long cachedTintKey=Long.MIN_VALUE;
    // kunci bobot wash terkuantisasi 1/128 per musim:
    // langkah tint antar-kunci <=0,01 saturasi (tidak
    // terlihat), filter dibangun ulang paling sering
    // beberapa jam sekali selama crossfade batas bulan
    private static long seasonWashKey423(float[] w){
        long k=0;
        for(int i=0;i<6;i++)k=(k<<7)
            |Math.round(Math.max(0f,Math.min(1f,w[i]))*127f);
        return k;
    }
    private ColorFilter sceneTintCached(float t,float[] washW,
            float cloudyF,String countryKey,float gloom){
        int gq=(int)(Math.max(0f,Math.min(1f,gloom))*24f);
        int cq=(int)(Math.max(0f,Math.min(1f,cloudyF))*16f);
        long key=(seasonWashKey423(washW)<<20)
            |((long)(t*500f)<<11)|(cq<<6)
            |("KR".equals(countryKey)?32:0)|gq;
        if(cachedSceneTint==null||cachedTintKey!=key){
            cachedTintKey=key;
            cachedSceneTint=sceneTint(t,washW,cloudyF,countryKey,gloom);
        }
        return cachedSceneTint;
    }
    private static ColorFilter sceneTint(float t,float[] washW,
            float cloudyF,String countryKey,float gloom){
        float r=keyFloat(TINT_R,TINT_TS,t);
        float g=keyFloat(TINT_G,TINT_TS,t);
        float b=keyFloat(TINT_B,TINT_TS,t);
        float sat=keyFloat(TINT_S,TINT_TS,t);
        // v4.0.23 parameter musim terbobot kontinu (tabel
        // persis cabang diskrit lama: dingin Korea kelabu-
        // biru v3.6.6, semi/panas/gugur v3.6.7); menyeberangi
        // batas bulan tint mengalir, tidak pop 1 frame.
        float[] sp=LiveLogic.seasonTintParams(washW,
            "KR".equals(countryKey),t);
        sat*=sp[0]; r*=sp[1]; g*=sp[2]; b*=sp[3];
        float offR=sp[4],offG=sp[5],offB=sp[6];
        // v4.0.23 audit dim: dulu flag boolean — kode cuaca
        // 2->3 / awan 75->76% menggelapkan lanskap ~10%
        // seketika 1 frame. Sekarang faktor kontinu dari
        // smoothCloudF (ujung sama persis: 0=tanpa, 1=penuh).
        if(cloudyF>0f){ float cf2=Math.min(1f,cloudyF);
            sat*=1f-0.15f*cf2;r*=1f-0.12f*cf2;
            g*=1f-0.10f*cf2;b*=1f-0.06f*cf2; }
        // v3.9.6 lanskap ikut muram saat hujan/badai: gelap +
        // desaturasi kebiruan; lapisan lampu digambar sesudahnya
        // tanpa tint, jadi lampu kota makin kontras menyala.
        if(gloom>0.01f){ float gg=Math.min(1f,gloom);
            sat*=1f-0.48f*gg; r*=1f-0.42f*gg;
            g*=1f-0.38f*gg; b*=1f-0.26f*gg; }
        ColorMatrix m=new ColorMatrix(); m.setSaturation(sat);
        ColorMatrix scale=new ColorMatrix(new float[]{
            r,0,0,0,offR, 0,g,0,0,offG, 0,0,b,0,offB, 0,0,0,1,0});
        m.postConcat(scale);
        return new ColorMatrixColorFilter(m);
    }
    /** Posisi cakram di busur langit. prog 0=terbit (baru kelihatan
     *  sedikit di balik bukit), 0.5=tertinggi, 1=tenggelam. prog di luar
     *  0..1 = di bawah cakrawala (fajar/petang), tetap bergerak halus. */
    // v3.8.7 array konstan + scratch posisi: hot path tanpa
    // alokasi array baru per frame (nilai persis sama).
    private static final float[] SKY_TS={0f,0.20f,0.42f,0.72f,1f};
    private static final int[] SKY_TOP_COLS=
        {0xFF071633,0xFF1D3464,0xFF2E6B9E,0xFF1278AC,0xFF0B74B8};
    private static final int[] SKY_MID_COLS=
        {0xFF0D2A52,0xFF6B4470,0xFF8ABED4,0xFF45ACC2,0xFF4FC0CC};
    private static final int[] SKY_HOR_COLS=
        {0xFF1D4A6E,0xFFF08A4E,0xFFF6C98A,0xFFC4EAD9,0xFFDCF2DE};
    private static final float[] TINT_TS={0f,0.22f,0.45f,1f};
    private static final float[] TINT_R={0.30f,1.02f,1.02f,1.05f};
    private static final float[] TINT_G={0.40f,0.80f,0.99f,1.02f};
    private static final float[] TINT_B={0.72f,0.66f,0.98f,1.05f};
    private static final float[] TINT_S={0.96f,1.04f,1.03f,1.04f};
    private final float[] sunPosArr=new float[2];
    private float frameSunX=-9f,frameSunY=-9f,frameSunR=0f,frameSunStrength=0f; // v4.0.17 hindari layangan
    private final float[] moonPosArr=new float[2];
    /** v4.0.3 posisi cakram dari alt/az asli (dulu busur
     *  jam tetap arcPos: terbit selalu x=0,13, puncak
     *  selalu y=0,16, tenggelam selalu x=0,87). Sekarang
     *  x dari azimuth, y dari ketinggian, jadi titik
     *  terbit/tenggelam dan tinggi tengah hari bergeser
     *  mengikuti musim dan tanggal sebenarnya. */
    private float[] altAzPos(double[] aa,int w,int h,float[] out){
        out[0]=(float)LiveLogic.azimuthScreenX(aa[1],frameAzLat)*w;
        out[1]=(float)LiveLogic.altitudeScreenY(aa[0])*h;
        return out;
    }
    private void drawDisc(Canvas c,float x,float y,float r,int core,int glowCol,float glowA,float low){
        // v4.0.17c matahari menyatu langit: TIDAK ada cakram
        // bulat, rim, atau tepi lingkaran. Yang digambar hanya
        // gradasi cahaya radial berpusat di posisi matahari:
        // inti hampir putih memudar kontinu ke kuning/oranye,
        // lalu transparan menyatu warna langit. Saat rendah,
        // gradasi melebar mendatar menyapu horizon; saat siang
        // lebih tegak dan bersih. Kekuatan dari pemanggil tetap
        // live mengikuti elevasi, awan, kabut, hujan, dan AQI.
        float ga=Math.max(0f,Math.min(1f,glowA));
        float coreF=((core>>>24)&0xFF)/255f;
        float strength=ga*coreF;
        if(strength<=0.01f)return;
        int inner=lerpColor(core,0xFFFFFFFF,0.96f);
        int warmWhite=lerpColor(core,0xFFFFFFFF,0.78f);
        int yellow=lerpColor(core,0xFFFFE58A,0.55f);
        int orange=lerpColor(core,glowCol,0.72f);
        p.setStyle(Paint.Style.FILL); p.setDither(true);
        c.save();
        // Sapuan horizon: elips sangat lembut, makin lebar saat
        // matahari rendah; tidak membentuk batas bentuk apa pun.
        c.translate(x,y);
        c.scale(1f+0.72f*low,1f-0.20f*low);
        c.translate(-x,-y);
        float washR=r*(7.2f+3.0f*low);
        gradCols5[0]=alpha(glowCol,(int)((58+54*low)*strength));
        gradCols5[1]=alpha(glowCol,(int)((34+42*low)*strength));
        gradCols5[2]=alpha(glowCol,(int)((15+24*low)*strength));
        gradCols5[3]=alpha(glowCol,(int)(5*strength));
        gradCols5[4]=alpha(glowCol,0);
        p.setShader(new RadialGradient(x,y,washR,
            gradCols5,
            GRAD_POS_SUNWASH,Shader.TileMode.CLAMP));
        c.drawCircle(x,y,washR,p);
        c.restore();

        // Gradasi utama: alpha turun terus sejak pusat, tanpa
        // plateau padat, sehingga tidak terbaca sebagai bulatan.
        float mainR=r*(4.7f+2.1f*low);
        gradCols8[0]=alpha(inner,(int)(238*strength));
        gradCols8[1]=alpha(warmWhite,(int)(204*strength));
        gradCols8[2]=alpha(yellow,(int)(158*strength));
        gradCols8[3]=alpha(orange,(int)(104*strength));
        gradCols8[4]=alpha(glowCol,(int)(58*strength));
        gradCols8[5]=alpha(glowCol,(int)(25*strength));
        gradCols8[6]=alpha(glowCol,(int)(8*strength));
        gradCols8[7]=alpha(glowCol,0);
        p.setShader(new RadialGradient(x,y,mainR,gradCols8,
            GRAD_POS_SUNMAIN,Shader.TileMode.CLAMP));
        c.drawCircle(x,y,mainR,p);

        // Inti cahaya kecil, juga gradasi penuh ke transparan.
        float coreR=r*(1.55f+0.55f*low);
        gradCols4[0]=alpha(0xFFFFFFFF,(int)(150*strength));
        gradCols4[1]=alpha(warmWhite,(int)(92*strength));
        gradCols4[2]=alpha(yellow,(int)(38*strength));
        gradCols4[3]=alpha(yellow,0);
        p.setShader(new RadialGradient(x,y,coreR,gradCols4,
            GRAD_POS_SUNCORE,Shader.TileMode.CLAMP));
        c.drawCircle(x,y,coreR,p);
        p.setShader(null); p.setDither(false);
    }
    /** Pantulan matahari/bulan di danau, mengikuti posisi cakramnya. */
    private void drawReflection(Canvas c,int w,int h,float x,int col,float strength,long nowMs,String key){
        float waterY=key.equals("OTHER")?0.858f:0.912f; // v2.9.5: garis air asli aset (laut 0.855, danau 0.905)
        if(strength<=0.02f)return;
        float wf=windFactor();
        c.save(); c.clipRect(0,h*waterY,w,h); // hanya permukaan danau/laut
        p.setStrokeCap(Paint.Cap.ROUND); p.setStyle(Paint.Style.STROKE);
        for(int i=0;i<26;i++){
            float fy=i/25f;
            float y=h*(waterY+(0.985f-waterY)*fy);
            float spread=w*(0.035f+0.10f*fy);
            // v3.5.3 goyang pantulan makin cepat & lebar ikut angin
            float wob=(float)Math.sin(nowMs/(1900.0-900.0*wf)+i*2.39)
                *w*0.012f*(0.5f+wf)+windEast()*wf*w*0.006f*fy;
            float len=spread*(0.45f+0.55f*(float)Math.abs(Math.sin(i*12.9898)));
            p.setStrokeWidth(Math.max(1.5f,w*0.0035f));
            p.setColor(alpha(col,(int)(110*strength*(1f-fy*0.55f))));
            c.drawLine(x+wob-len/2f,y,x+wob+len/2f,y,p);
        }
        // glitter path v2.6: titik kilau berkedip halus di kolom pantulan
        for(int i=0;i<34;i++){
            float fy=(float)((i*0.61803)%1.0);
            float gx=x+(float)Math.sin(i*12.9898)*w*(0.02f+0.09f*fy)
                +(float)Math.sin(nowMs/1300.0+i*2.7)*w*0.006f;
            float gy=h*(waterY+0.005f+(0.975f-waterY)*fy);
            float tw=0.35f+0.65f*(float)Math.abs(Math.sin(nowMs/900.0+i*1.93));
            p.setColor(alpha(col,(int)(150*strength*tw*(1f-fy*0.5f))));
            c.drawCircle(gx,gy,Math.max(1.2f,w*0.0022f*(0.6f+fy)),p);
        }
        p.setStyle(Paint.Style.FILL);
        c.restore();
    }

    // ===== v1.8: fase bulan menurut tanggal =====
    /** Umur bulan (hari sejak bulan baru). Jangkar bulan baru
     *  6 Jan 2000 18:14 UTC, bulan sinodis rata-rata 29,53058867 hari
     *  (Meeus, Astronomical Algorithms; katalog fase bulan NASA).
     *  Hasil perkiraan rata-rata, meleset paling sekitar setengah hari. */
    public static double moonAgeDays(long nowMs){
        return moonPhaseFraction(nowMs)*29.53058867;
    }
    /** Fase bulan Meeus (offline): Julian Day - JD 2451550.1 dibagi bulan
     *  sinodis 29,53058867 hari. 0=baru, 0.25=kuartal pertama, 0.5=purnama. */
    public static double moonPhaseFraction(long nowMs){
        double jd=nowMs/86400000.0+2440587.5;
        double f=((jd-2451550.1)/29.53058867)%1.0;
        return f<0?f+1.0:f;
    }
    public static double moonIllumination(long nowMs){
        double f=moonPhaseFraction(nowMs);
        return (1-Math.cos(2*Math.PI*f))/2;
    }
    public static String moonPhaseName(long nowMs){
        return moonPhaseNameFrac(moonPhaseFraction(nowMs));
    }
    public static String moonPhaseNameFrac(double f){ // rentang persis spesifikasi
        if(f<0.04||f>=0.97)return "Bulan baru";
        if(f<0.22)return "Bulan sabit awal";
        if(f<0.29)return "Kuartal pertama";
        if(f<0.47)return "Bulan cembung awal";
        if(f<0.54)return "Bulan purnama";
        if(f<0.72)return "Bulan cembung akhir";
        if(f<0.79)return "Kuartal akhir";
        return "Bulan sabit akhir";
    }
    /** Seberapa matahari/bulan terlihat menembus cuaca: mendung & hujan
     *  menyembunyikan cakramnya, tinggal pendaran sangat samar. */
    private float skyVisibility(int code){
        return skyVisibility(code,Math.round(smoothCloudPct())); }
    // v3.6.7 musim dingin CERAH: tidak ada awan sama sekali
    // (helai awan, bank awan, bayangan awan, selubung mendung mati).
    private static boolean winterClear(String season,int code){
        return "winter".equals(season)&&(code==0||code==1);
    }
    /** cloud_cover >75% (spesifikasi): matahari/bulan disembunyikan di balik
     *  awan, tinggal pendaran. Di bawahnya visibilitas diskalakan tutupan. */
    static float skyVisibility(int code,int cloudCover){
        float v;
        if(code==0)v=1f; else if(code==1)v=0.82f; else if(code==2)v=0.42f;
        else if(code==3)v=0.05f;                    // mendung: tidak kelihatan
        else if(code==45||code==48)v=0.04f;         // kabut
        else if(code>=51&&code<=57)v=0.07f;         // gerimis
        else if((code>=61&&code<=67)||(code>=80&&code<=82))v=0.02f; // hujan
        else if((code>=71&&code<=77)||code==85||code==86)v=0f;      // v3.5.8 salju turun: matahari/bulan tertutup awan, tidak bersinar
        else if(code>=95)v=0f;                      // badai
        else v=0.5f;
        if(cloudCover>=0){
            v*=1f-0.65f*(cloudCover/100f);
            // v4.0.25 tebing 75% -> lereng 65-90%: dulu
            // 75->76% visibilitas jatuh 7-17x dalam 1 frame
            v*=1f-0.92f*LiveLogic.ramp01(cloudCover,65f,90f);
        }
        return v;
    }
    /** v4.0.19 permukaan bulan vector flat lembut
     *  sekali-render: tekstur kawah foto/bercak kontras
     *  tinggi + speckle + sinar kawah DIHAPUS (terasa
     *  kasar kata Wahyu). Tinggal 3 lapis shading lembut:
     *  (1) gradasi dasar terang, (2) lima bidang maria
     *  sangat samar berblur lebar alpha 14-22, (3) sheen
     *  + limb memudar halus. Warna akhir dari tint
     *  multiply curMoonCol (moonTint v4.0.19 mengikuti
     *  langit), jadi bulan siang/senja/malam dan bulan
     *  istimewa memakai permukaan halus yang sama. */
    private Bitmap moonSprite405;
    private Bitmap moonSprite(){
        Bitmap b=moonSprite405;
        if(b!=null&&!b.isRecycled())return b;
        int S=512; float cx=S/2f, cy=S/2f, R=S/2f-2f;
        try{ b=Bitmap.createBitmap(S,S,Bitmap.Config.ARGB_8888); }
        catch(Throwable t){ return null; }
        Canvas g=new Canvas(b);
        Paint gp=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.DITHER_FLAG);
        // v4.0.19b permukaan HAMPIR POLOS BERSIH: semua
        // bercak/maria dihapus total (masih berbecak kata
        // Wahyu). Hanya gradasi radial sangat halus terang
        // ke tepi, dan alpha tepi FEATHER memudar ke nol
        // di 12% terluar: tidak ada outline/rim/limb keras,
        // tepi bulan menyatu langit.
        gp.setStyle(Paint.Style.FILL);
        gp.setShader(new RadialGradient(cx-R*0.14f,cy-R*0.18f,
            R*1.22f,
            new int[]{0xFFFFFFFF,0xFFFFFEF8,0xFFFFF8E8,
                0xF8FFF3DC,0xC8FFF0D2,0x00FFF0D2},
            new float[]{0f,0.45f,0.72f,0.86f,0.95f,1f},
            Shader.TileMode.CLAMP));
        g.drawCircle(cx,cy,R,gp);
        gp.setShader(null);
        moonSprite405=b;
        return b;
    }

    /** Bulan fase hari ini: sabit, kuartal, cembung, purnama.
     *  v4.0.5 sprite tekstur halus di-tint curMoonCol, sisi
     *  gelap dihapus dengan bayangan berblur sehingga
     *  terminator bergradasi lembut, bukan garis keras dan
     *  bukan lingkaran sisi gelap. */
    // v4.0.7 sprite fase bulan ter-cache: dulu tiap frame
    // saveLayer + clipPath + 2 path BlurMaskFilter DST_OUT
    // (mahal di CPU, dan BlurMaskFilter TIDAK didukung
    // canvas hardware GPU -> terminator jadi keras).
    // Sekarang fase+warna dirender SEKALI ke sprite
    // software 256px (blur terminator tetap halus persis),
    // tiap frame cukup 1 drawBitmap. Kunci terkuantisasi:
    // render ulang hanya saat fase/warna benar-benar geser.
    private Bitmap moonPhaseSprite407=null;
    private int moonPhaseKey407=Integer.MIN_VALUE;
    private Bitmap moonPhaseSprite(double k,boolean waxing){
        int key=LiveLogic.moonPhaseCacheKey(k,waxing,curMoonCol);
        Bitmap b=moonPhaseSprite407;
        if(b!=null&&!b.isRecycled()&&key==moonPhaseKey407)
            return b;
        Bitmap tex=moonSprite();
        if(tex==null)return null;
        int S=256; float cx=S/2f, cy=S/2f, R=S/2f-3f;
        if(b==null||b.isRecycled()){
            try{ b=Bitmap.createBitmap(S,S,
                Bitmap.Config.ARGB_8888); }
            catch(Throwable t){ return null; }
        }
        Canvas g=new Canvas(b);
        g.drawColor(0,PorterDuff.Mode.CLEAR);
        Paint gp=new Paint(Paint.ANTI_ALIAS_FLAG
            |Paint.DITHER_FLAG|Paint.FILTER_BITMAP_FLAG);
        Path disc=new Path();
        disc.addCircle(cx,cy,R,Path.Direction.CW);
        g.save(); g.clipPath(disc);
        gp.setStyle(Paint.Style.FILL);
        gp.setColorFilter(new PorterDuffColorFilter(
            curMoonCol,PorterDuff.Mode.MULTIPLY));
        g.drawBitmap(tex,null,new RectF(cx-R,cy-R,cx+R,cy+R),gp);
        gp.setColorFilter(null);
        double illum=(1-k)/2;
        if(illum<0.985){
            float trx=Math.max(R*0.012f,(float)Math.abs(k)*R);
            Path shadow=new Path();
            shadow.moveTo(cx,cy-R);
            shadow.arcTo(new RectF(cx-R,cy-R,cx+R,cy+R),
                -90f,waxing?-180f:180f,false);
            shadow.arcTo(new RectF(cx-trx,cy-R,cx+trx,cy+R),
                90f,(waxing==(k>0))?-180f:180f,false);
            shadow.close();
            float soft=LiveLogic.moonShadowSoftness(R);
            gp.setMaskFilter(new BlurMaskFilter(soft*1.9f,
                BlurMaskFilter.Blur.NORMAL));
            gp.setColor(alpha(0xFF8A94A4,34)); // v4.0.19 terminator netral lembut
            g.drawPath(shadow,gp);
            gp.setMaskFilter(new BlurMaskFilter(soft,
                BlurMaskFilter.Blur.NORMAL));
            gp.setXfermode(new PorterDuffXfermode(
                PorterDuff.Mode.DST_OUT));
            gp.setColor(0xFFFFFFFF);
            g.drawPath(shadow,gp);
            gp.setXfermode(null); gp.setMaskFilter(null);
        }
        g.restore();
        moonPhaseSprite407=b; moonPhaseKey407=key;
        return b;
    }
    /** v4.0.19b LANGIT MENGIKUTI BULAN BERJALAN seperti
     *  matahari: gradasi terang luas berpusat di posisi
     *  bulan asli, bergerak bersamanya; langit sekitar
     *  bulan lebih terang berwarna tint bulan, memudar
     *  jauh menyatu langit. Bulan rendah: horizon di
     *  sekitarnya ikut menyala lembut (wash elips).
     *  Banyak stop + dither: tanpa banding/tepi. */
    private void drawMoonSkyLight(Canvas c,int w,int h,
            float x,float y,float r,float strength){
        if(strength<=0.015f)return;
        p.setStyle(Paint.Style.FILL); p.setDither(true);
        c.save();
        float skyR=Math.max(w*0.92f,r*11f);
        gradCols8[0]=alpha(curMoonCol,(int)(54*strength));
        gradCols8[1]=alpha(curMoonCol,(int)(42*strength));
        gradCols8[2]=alpha(curMoonCol,(int)(30*strength));
        gradCols8[3]=alpha(curMoonCol,(int)(20*strength));
        gradCols8[4]=alpha(curMoonCol,(int)(12*strength));
        gradCols8[5]=alpha(curMoonCol,(int)(6*strength));
        gradCols8[6]=alpha(curMoonCol,(int)(2*strength));
        gradCols8[7]=alpha(curMoonCol,0);
        p.setShader(new RadialGradient(x,y,skyR,gradCols8,
            GRAD_POS_MOONSKY,Shader.TileMode.CLAMP));
        c.drawCircle(x,y,skyR,p);
        // inti langit dekat bulan sedikit lebih bercahaya
        float nearR=r*5.2f;
        gradCols4[0]=alpha(0xFFFFFCF0,(int)(34*strength));
        gradCols4[1]=alpha(curMoonCol,(int)(20*strength));
        gradCols4[2]=alpha(curMoonCol,(int)(9*strength));
        gradCols4[3]=alpha(curMoonCol,0);
        p.setShader(new RadialGradient(x,y,nearR,gradCols4,
            GRAD_POS_MOONNEAR,Shader.TileMode.CLAMP));
        c.drawCircle(x,y,nearR,p);
        p.setShader(null); p.setDither(false);
        c.restore();
        // bulan rendah: horizon sekitar menyala lembut
        float low=clamp01((h*0.62f-y)/(h*0.34f));
        if(low>0.03f){
            c.save(); c.translate(x,h*0.66f); c.scale(1f,0.34f);
            p.setDither(true);
            float horR=w*0.78f;
            gradCols4[0]=alpha(curMoonCol,
                (int)(40*strength*low));
            gradCols4[1]=alpha(curMoonCol,
                (int)(20*strength*low));
            gradCols4[2]=alpha(curMoonCol,
                (int)(7*strength*low));
            gradCols4[3]=alpha(curMoonCol,0);
            p.setShader(new RadialGradient(0,0,horR,gradCols4,
                GRAD_POS_MOONHOR,Shader.TileMode.CLAMP));
            c.drawCircle(0,0,horR,p);
            p.setShader(null); p.setDither(false);
            c.restore();
        }
    }
    private float starMoonDim419(float sx,float sy){
        if(frameMoonLight419<=0.015f||frameMoonR419<=0)
            return 1f;
        double dx=sx-frameMoonX419, dy=sy-frameMoonY419;
        return LiveLogic.starMoonDim(
            Math.sqrt(dx*dx+dy*dy)/frameMoonR419,
            frameMoonLight419);
    }
    /** v4.0.19 bulan menyatu langit gradasi bergerak:
     *  moonAlpha/glowAlpha dari elevasi matahari + awan
     *  (sudah dihaluskan lerp/dt pemanggil). Glow radial
     *  memudar monoton dari sisi terang — tanpa cincin
     *  halo kaku, tanpa rim/garis tepi tajam, siang
     *  tipis biru-keperakan, malam krem-perak jelas.
     *  Setiap lapis clip/tint/glow dibungkus pasangan
     *  canvas.save()/restore() sendiri. Fase dari
     *  Meeus offline (effMoonFraction), posisi alt/az
     *  asli, digambar sebelum lanskap sehingga selalu
     *  di belakang tiang/dek/gunung. */
    private void drawMoonPhase(Canvas c,float x,float y,float r,
            long nowMs,float moonAlpha,float glowAlpha){
        double f=effMoonFraction(nowMs); // simulasi fase bila dipilih
        double illum=(1-Math.cos(2*Math.PI*f))/2;
        double k=Math.cos(2*Math.PI*f); // 1=baru, 0=kuartal, -1=purnama
        boolean waxing=f<0.5;
        if(illum<0.03)return; // bulan baru: kosong
        float a=Math.max(0f,Math.min(1f,moonAlpha));
        if(a<=0.01f)return;
        float glowI=Math.max(0f,Math.min(1f,glowAlpha))
            *(0.35f+0.65f*(float)illum);
        float gx=x+(waxing?r*0.30f:-r*0.30f)*(float)illum;
        p.setStyle(Paint.Style.FILL);
        // pendaran luar: alpha turun terus sejak pusat,
        // tidak ada puncak cincin di tepi mana pun
        if(glowI>0.01f){
            c.save();
            p.setDither(true);
            float glowR=r*(3.6f+1.2f*glowI);
            gradCols7[0]=alpha(curMoonCol,(int)(40*glowI));
            gradCols7[1]=alpha(curMoonCol,(int)(30*glowI));
            gradCols7[2]=alpha(curMoonCol,(int)(20*glowI));
            gradCols7[3]=alpha(curMoonCol,(int)(12*glowI));
            gradCols7[4]=alpha(curMoonCol,(int)(6*glowI));
            gradCols7[5]=alpha(curMoonCol,(int)(2*glowI));
            gradCols7[6]=alpha(curMoonCol,0);
            p.setShader(new RadialGradient(gx,y,glowR,gradCols7,
                GRAD_POS_MOONGLOW,Shader.TileMode.CLAMP));
            c.drawCircle(gx,y,glowR,p);
            p.setShader(null); p.setDither(false);
            c.restore();
        }
        Bitmap spr=moonPhaseSprite(k,waxing);
        if(spr==null){ // cadangan: cakram polos lembut
            c.save();
            p.setColor(alpha(curMoonCol,(int)(255*a)));
            c.drawCircle(x,y,r,p);
            c.restore();
            return;
        }
        // core glow rapat diklip Path fase sisi terang agar
        // sisi gelap tidak terbaca cakram abu
        if(glowI>0.01f){
            c.save();
            clipPath407.reset();
            float trx=Math.max(r*0.012f,(float)Math.abs(k)*r);
            clipPath407.moveTo(x,y-r);
            tmpRect.set(x-r,y-r,x+r,y+r);
            clipPath407.arcTo(tmpRect,
                -90f,waxing?180f:-180f,false);
            tmpRect.set(x-trx,y-r,x+trx,y+r);
            clipPath407.arcTo(tmpRect,
                90f,(waxing==(k>0))?-180f:180f,false);
            clipPath407.close();
            c.clipPath(clipPath407);
            p.setDither(true);
            p.setShader(new RadialGradient(gx,y-r*0.08f,r*1.65f,
                new int[]{alpha(0xFFFFFFFF,(int)(72*glowI)),
                    alpha(curMoonCol,(int)(34*glowI)),
                    alpha(curMoonCol,0)},
                new float[]{0f,0.52f,1f},Shader.TileMode.CLAMP));
            c.drawCircle(gx,y-r*0.08f,r*1.65f,p);
            p.setShader(null); p.setDither(false);
            c.restore();
        }
        // cakram fase: alpha menyatu langit dari moonAlpha
        c.save();
        p.setColorFilter(null);
        p.setAlpha((int)(255*a));
        tmpRect.set(x-r,y-r,x+r,y+r);
        c.drawBitmap(spr,null,tmpRect,p);
        p.setAlpha(255);
        c.restore();
        // sheen permukaan sangat lembut di dalam cakram,
        // kekuatan mengikuti glow (siang nyaris nol)
        if(glowI>0.02f){
            c.save();
            clipPath407.reset();
            clipPath407.addCircle(x,y,r,Path.Direction.CW);
            c.clipPath(clipPath407);
            p.setDither(true);
            p.setShader(new RadialGradient(gx-r*0.10f,
                y-r*0.34f,r*1.18f,
                new int[]{alpha(0xFFFFFFFF,(int)(40*glowI*illum)),
                    alpha(curMoonCol,(int)(14*glowI*illum)),
                    alpha(curMoonCol,0)},
                new float[]{0f,0.52f,1f},Shader.TileMode.CLAMP));
            c.drawCircle(x,y,r,p);
            p.setShader(null); p.setDither(false);
            c.restore();
        }
        p.setStyle(Paint.Style.FILL);
    }

    /** v3.6.2 helai awan/kabut TIDAK lonjong: segmen patah-patah
     *  tak beraturan, ujung memudar. v3.9.0 drawWisp HEMAT:
     *  dulu tiap helai ~40 drawLine ber-BlurMaskFilter per frame
     *  (beban render terbesar, puluhan wisp/frame). Sekarang 4
     *  varian tekstur helai di-render SEKALI (segmen+blur sama),
     *  tiap frame cukup 1 drawBitmap bertint warna + alpha.
     *  Bentuk helai patah-patahnya sama, bukan oval lonjong. */
    private final Bitmap[] wispSprites=new Bitmap[4];
    private final Map<Integer,ColorFilter> wispTints=new HashMap<>();
    private Bitmap wispSprite(int variant){
        Bitmap b=wispSprites[variant];
        if(b!=null&&!b.isRecycled())return b;
        int W=512,H=192;
        try{ b=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888); }
        catch(Throwable t){ return null; }
        Canvas g=new Canvas(b);
        // v4.0.44 sprite wisp DIBANGUN ULANG organik
        // (screenshot Wahyu v4.0.43: langit kotak-kotak/
        // strata persegi panjang). Akarnya sprite lama
        // 5 baris segmen horizontal sejajar: diregangkan
        // selebar 0,5 layar, baris-barisnya terbaca pita
        // persegi panjang bertumpuk. Sekarang gumpalan
        // blob radial lunak tak beraturan (tanpa baris,
        // tanpa segmen lurus), lalu alpha dipaksa nol di
        // SEMUA tepi sprite (mask DST_IN dua sumbu dari
        // LiveLogic.wispEdgeFade444) jadi tidak ada batas
        // persegi yang bisa terbaca di langit.
        Paint gp=new Paint(Paint.ANTI_ALIAS_FLAG
            |Paint.FILTER_BITMAP_FLAG|Paint.DITHER_FLAG);
        double seed=0.13+variant*0.29;
        for(int i=0;i<52;i++){
            double h1=Math.abs(Math.sin(
                seed*173.0+i*17.31)*43758.5453)%1.0;
            double h2=Math.abs(Math.sin(
                seed*269.0+i*11.73)*12543.123)%1.0;
            double h3=Math.abs(Math.sin(
                seed*91.0+i*7.97)*24634.634)%1.0;
            // pusat menyebar gaussian-ish ke tengah sprite
            float bx=(float)(W*(0.5+((h1+h3)*0.5-0.5)*0.94));
            float by=(float)(H*(0.5+((h2+h1)*0.5-0.5)*0.74));
            float rx=(float)(W*(0.11+0.21*h3));
            float ry=rx*(float)(0.30+0.22*h2);
            float dist=Math.abs(bx/W-0.5f)*2f;
            int aa=Math.max(0,(int)(50*(1f-dist*0.55f)
                *(0.45+0.55*h2)));
            if(aa<=2)continue;
            gp.setShader(new RadialGradient(0,0,rx,
                new int[]{alpha(0xFFFFFFFF,aa),
                    alpha(0xFFFFFFFF,(int)(aa*0.45f)),
                    alpha(0xFFFFFFFF,0)},
                new float[]{0f,0.55f,1f},
                Shader.TileMode.CLAMP));
            g.save(); g.translate(bx,by);
            g.scale(1f,ry/rx);
            g.drawCircle(0,0,rx,gp);
            g.restore();
        }
        gp.setShader(null);
        // feather tepi: alpha -> 0 di keempat sisi sprite
        int mn=17;
        int[] maskCols=new int[mn];
        for(int k=0;k<mn;k++){
            float u=(float)k/(mn-1);
            maskCols[k]=alpha(0xFFFFFFFF,
                Math.round(255f*LiveLogic.wispEdgeFade444(u)));
        }
        gp.setXfermode(new PorterDuffXfermode(
            PorterDuff.Mode.DST_IN));
        gp.setShader(new LinearGradient(0,0,W,0,maskCols,
            LiveLogic.evenStops438(mn),Shader.TileMode.CLAMP));
        g.drawRect(0,0,W,H,gp);
        gp.setShader(new LinearGradient(0,0,0,H,maskCols,
            LiveLogic.evenStops438(mn),Shader.TileMode.CLAMP));
        g.drawRect(0,0,W,H,gp);
        gp.setShader(null); gp.setXfermode(null);
        wispSprites[variant]=b;
        return b;
    }
    private void drawWisp(Canvas c,float cx,float cy,float len,
            float thick,int col,int a){
        if(a<=2||len<=0)return;
        // v4.0.23 audit flicker: varian/flip dulu dari
        // round(cy/24) — helai awan/kabut yang melayang pelan
        // berganti tekstur+flip mendadak tiap melewati batas
        // 12px (pop terlihat). Sekarang benih kasar dari pita
        // y lebar + kelas panjang: stabil selama helai hidup,
        // tetap beda antar-pita/ukuran.
        int wispSeed=Math.round(cy/192f)*31+Math.round(len/160f);
        int variant=(int)(Math.abs(Math.sin(
            wispSeed*12.9898)*43758.5453)%4.0);
        Bitmap b=wispSprite(variant); if(b==null)return;
        int tintKey=col|0xFF000000;
        ColorFilter cf=wispTints.get(tintKey);
        if(cf==null){
            if(wispTints.size()>24)wispTints.clear();
            cf=new PorterDuffColorFilter(tintKey,
                PorterDuff.Mode.SRC_IN);
            wispTints.put(tintKey,cf);
        }
        boolean flip=(wispSeed&1)==0;
        p.setStyle(Paint.Style.FILL); p.setShader(null);
        p.setMaskFilter(null); p.setColorFilter(cf);
        p.setAlpha(Math.max(0,Math.min(255,a)));
        float hh=Math.max(thick*2.4f,len*0.16f);
        tmpRect.set(cx-len/2f,cy-hh/2f,cx+len/2f,cy+hh/2f);
        if(flip){
            c.save(); c.scale(-1f,1f,cx,cy);
            c.drawBitmap(b,null,tmpRect,p); c.restore();
        }else c.drawBitmap(b,null,tmpRect,p);
        p.setColorFilter(null); p.setAlpha(255);
    }
    /** Burung pagi & sore: kawanan kecil formasi V melintas SANGAT
     *  perlahan (sekitar dua menit menyeberang), sayap mengepak pelan.
     *  Pagi terbang keluar, sore kembali. Hujan/mendung: hampir hilang. */
    private void drawBirds(Canvas c,int w,int h,long nowMs,double hour,
                           double sunrise,double sunset,int weatherCode){
        if(frameHideWild||weatherCode==65||weatherCode==67
                ||weatherCode==82||weatherCode>=95)
            return; // v4.0.0 D.2 badai/hujan deras: burung berlindung
        double dawn=hour>=sunrise&&hour<=sunrise+2.5
            ?Math.sin(Math.PI*(hour-sunrise)/2.5):0;      // 150 mnt sesudah terbit
        double dusk=hour>=sunset-1.5&&hour<=sunset+0.5
            ?Math.sin(Math.PI*(hour-(sunset-1.5))/2.0):0; // 90 mnt sebelum..30 sesudah
        // Jendela jam spesifikasi tahap 1 (06:00-08:30 & 16:30-18:30),
        // diredam bila masih gelap agar musim dingin tidak aneh.
        double specAm=hour>=6.0&&hour<=8.5?Math.sin(Math.PI*(hour-6.0)/2.5):0;
        double specPm=hour>=16.5&&hour<=18.5?Math.sin(Math.PI*(hour-16.5)/2.0):0;
        double daylight=hour>=sunrise-0.5&&hour<=sunset+0.5?1.0:0.0;
        double win=Math.max(Math.max(dawn,dusk),
            Math.max(specAm,specPm)*daylight);
        if(win<=0.03)return;
        float vis=skyVisibility(weatherCode);
        float a=(float)(win*(0.25+0.75*vis));
        boolean morning=dawn>=dusk;
        for(int flock=0;flock<2;flock++){
            double period=flock==0?130000.0:175000.0; // sangat slow
            double prog=((nowMs+flock*61000L)%(long)period)/period;
            float cx=(float)((morning?-0.08+1.16*prog:1.08-1.16*prog))*w;
            float cy=h*(flock==0?0.30f:0.38f)
                +(float)Math.sin(nowMs/9000.0+flock*2.1)*h*0.008f;
            int n=flock==0?7:5; // 5-7 siluet per kawanan (spesifikasi)
            float dir=morning?1f:-1f;
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            // v2.7.10: formasi longgar alami, bukan garis V kaku
            float[][] off=BIRD_OFF423;
            for(int i=0;i<n;i++){
                float bx=cx+dir*off[i][0]*w
                    +(float)Math.sin(nowMs/3100.0+i*1.93)*w*0.004f;
                float by=cy+off[i][1]*h
                    +(float)Math.sin(nowMs/2600.0+i*1.31)*h*0.0022f;
                float s=w*(flock==0?0.016f:0.012f)*off[i][2];
                float flap=(float)Math.sin(nowMs/340.0+i*0.9)*s*0.55f;
                p.setStrokeWidth(Math.max(1.4f,w*0.0022f));
                p.setColor(alpha(0xFF14222E,(int)(165*a)));
                Path bp=polyPath423; bp.reset();
                bp.moveTo(bx-s,by-flap);
                bp.quadTo(bx-s*0.45f,by+s*0.28f,bx,by);
                bp.quadTo(bx+s*0.45f,by+s*0.28f,bx+s,by-flap);
                c.drawPath(bp,p);
            }
            p.setStyle(Paint.Style.FILL);
        }
    }
    /** v4.0.22 audit z-order: bintang/Bima Sakti/rasi di
     *  lapis langit SEBELUM lanskap (dulu sesudah drawOneScene
     *  sehingga menimpa gunung/Namsan/foreground). Mode
     *  ambience non-auto tetap memanggilnya dari draw(). */
    private void drawStars422(Canvas c,int w,int h,long nowMs,
            double elev,int weatherCode,double lat,double lon){
// Bintang malam JELAS elegan (keluhan pengguna: tidak kelihatan).
// Cuaca hanya meredupkan, tidak menghapus: lantai visibilitas
// 0.35, jadi gerimis/mendung pun bintang tetap terbaca lembut.
float starVis;
if(weatherCode==0)starVis=1f; else if(weatherCode==1)starVis=0.9f;
else if(weatherCode==2)starVis=0.55f; else if(weatherCode==3)starVis=0.03f; // v4.0.25 mendung: bintang tertutup awan, bukan tembus jelas
// v3.9.6 kabut/gerimis/hujan/salju/badai: bintang HILANG
// (dulu lantai 0,35 membuat bintang tembus badai, tidak
// natural). Lantai visibilitas hanya langit cerah-berawan.
else if(weatherCode>=45){
    // v4.0.23 audit flicker: dulu bintang hilang seketika
    // saat kode berganti ke kabut/hujan/badai. Sekarang
    // memudar mengikuti faktor cuaca terhaluskan yang
    // sama (penuh = tetap hilang total seperti semula).
    // cloudyF ikut: smoothRainF tidak mencakup salju,
    // padahal bintang harus hilang juga saat salju turun.
    float wxF=Math.max(cloudyF423(),
        Math.max(Math.max(0f,Math.min(1f,smoothFogF)),
        Math.max(Math.max(0f,Math.min(1f,smoothRainF)),
                 Math.max(0f,Math.min(1f,smoothStormF)))));
    starVis=0.52f*(1f-wxF);
}
else starVis=0.6f;
int ccStar=Math.round(smoothCloudPct());
// kontinu: dulu tangga awan >75% memotong visibilitas
// bintang seketika; lereng 0,30 ini sama di titik 100%.
// v4.0.25 tutupan awan menutup bintang sungguhan:
// 92% (chip Mendung) tinggal ~8% visibilitas, dan
// lantai 0,35 hanya langit cerah/berawan sebagian
// (kode <=2), tidak lagi mengangkat mendung.
if(ccStar>=0){float ccf=ccStar/100f;
    starVis*=1f-0.92f*ccf*ccf;}
// v4.0.25 lantai bintang memudar mengikuti faktor
// cuaca terhaluskan, bukan potong kode 2->3 seketika
float starFloor=0.35f*(1f-cloudyF423())
    *(1f-Math.max(0f,Math.min(1f,smoothRainF)))
    *(1f-Math.max(0f,Math.min(1f,smoothStormF)));
float starA=clamp01((-elev-0.03)/0.28)
    *Math.max(starFloor,starVis); // siang 0%
if(starA>0.02f){
    // v4.0.18 bintang dari konteks scene yang sama
    double lst=LiveLogic.lstHours(frameAzMs,lon);
    double latR=Math.toRadians(lat);
    float parX=0f; // v4.0.23 parallax DIBUANG total
    // Bima Sakti tipis diagonal, bergeser pelan mengikuti LST
    float mwShift=(float)(-Math.cos(2*Math.PI*(lst%24.0)/24.0))*w*0.175f; // kontinu saat LST wrap
    // v4.0.25 simulasi Bima Sakti: pita diagonal dipertegas
    // + bintang padat deterministik di sepanjang pita
    // (tanpa Random/alokasi per frame), bergeser LST sama
    float mwBoost=simMilkyWay425?2.8f:1f;
    for(int i=0;i<7;i++){
        float fx=i/6f;
        drawWisp(c,w*(0.08f+0.84f*fx)+mwShift,h*(0.46f-0.34f*fx),
                 w*0.42f,h*0.030f,0xFFDCE9F8,(int)(17*mwBoost*starA
            *starMoonDim419(w*(0.08f+0.84f*fx)+mwShift,
                h*(0.46f-0.34f*fx))));
    }
    if(simMilkyWay425){
        for(int i=0;i<420;i++){
            double h1=LiveLogic.hash01(4250,i);
            double h2=LiveLogic.hash01(4260,i);
            double h3=LiveLogic.hash01(4270,i);
            double spread=(h2+h2-1.0)*0.055;
            float sx=(float)(w*(0.04+0.88*h1)+mwShift
                +spread*w*0.35);
            float sy=(float)(h*(0.475-0.36*h1)+spread*h);
            if(sx<-8||sx>w+8||sy<0||sy>h*0.62f)continue;
            float core=1f-(float)Math.min(1.0,Math.abs(spread)/0.055);
            float tw=0.82f+0.18f*(float)Math.sin(nowMs/2600.0+i*1.7);
            int a=(int)((36+150*h3)*core*core*starA*tw);
            if(a<=3)continue;
            p.setColor(alpha(0xFFEBF2FF,Math.min(220,a)));
            c.drawCircle(sx,sy,Math.max(0.7f,
                (float)(0.7+1.6*h3)*(w/1080f)),p);
        }
    }
    // medan bintang latar deterministik, berputar mengikuti jam
    float fieldShift=(float)(((lst%24.0)/24.0)*(w+24)); // periodik persis lebar tiling
    for(int i=0;i<190;i++){
        double h1=Math.abs(Math.sin(i*127.1)*43758.5453)%1.0;
        double h2=Math.abs(Math.sin(i*311.7)*12543.123)%1.0;
        double h3=Math.abs(Math.sin(i*74.7)*9876.543)%1.0;
        float sx=(float)(((h1*(w+24)+fieldShift)%(w+24))-12)+parX;
        float sy=(float)(h2*h*0.60f);
        // v3.4.9 scintillation: kelip lebih kuat dekat horizon
        // & saat angin kencang, tenang di zenit
        float horiz=1f-(sy/(h*0.60f));
        float twAmp=0.10f+0.30f*horiz*(0.5f+windFactor());
        float tw=1f-twAmp+twAmp*(float)Math.sin(
            nowMs/(1500.0+3200.0*(1f-horiz))+i*2.17)
            +0.06f*gustNoise(nowMs,i);
        int col=STAR_COLORS[i%4];
        p.setColor(alpha(col,(int)((46+118*h3)*starA*tw
            *starMoonDim419(sx,sy))));
        float rr=(float)(0.9+1.5*h3)*(w/1080f);
        c.drawCircle(sx,sy,Math.max(0.9f,rr),p);
    }
    // bintang katalog nyata (RA/Deklinasi) menurut LST + lintang
    // array dipakai ulang: dulu 3 array + tabel rasi
    // (25 array) dialokasi tiap frame malam
    float[] starX=starX423, starY=starY423;
    boolean[] starOn=starOn423;
    java.util.Arrays.fill(starOn,false);
    for(int i=0;i<STARS.length;i++){
        // v4.0.6 rasi sidereal alt/az asli (dulu x dari
        // sudut jam linear): posisi dari RA/deklinasi
        // + LST + lintang, x dari azimuth asli
        double[] aa=LiveLogic.starAltAz(STARS[i][0],
            STARS[i][1],lat,lst);
        double alt=aa[0];
        if(alt<1.0)continue;
        float sx=(float)LiveLogic.azimuthScreenX(aa[1],lat)*w+parX;
        float sy=(float)LiveLogic.altitudeScreenY(alt)*h; // proyeksi sama matahari/bulan
        if(sx<-10||sx>w+10||sy<-10||sy>h*0.64f)continue;
        starX[i]=sx; starY[i]=sy; starOn[i]=true;
        double mag=STARS[i][2];
        // v3.4.9 ekstingsi atmosfer: massa udara ~1/sin(alt),
        // bintang rendah meredup & memerah alami
        double airmass=1.0/Math.max(0.08,Math.sin(Math.toRadians(alt)));
        float extinct=(float)Math.pow(0.82,Math.min(6.0,airmass-1.0));
        float visF=smoothVisKm>0?clamp01(smoothVisKm/18.0):1f;
        float bright=(float)Math.max(0.20,Math.min(1.0,1.08-mag*0.20))
            *extinct*(0.55f+0.45f*visF);
        float twAmp2=0.06f+0.26f*(float)Math.min(1.0,(airmass-1.0)/4.0)
            *(0.5f+windFactor());
        float tw=1f-twAmp2+twAmp2*(float)Math.sin(
            nowMs/(1700.0+2600.0*Math.min(1.0,alt/60.0))+i*1.93);
        int col=STAR_COLORS[(int)STARS[i][3]];
        float rr=(float)(3.7-mag*0.68)*(w/1080f);
        rr=Math.max(1.4f,rr);
        float moonDim=starMoonDim419(sx,sy);
        p.setColor(alpha(col,(int)(245*starA*bright*tw*moonDim)));
        c.drawCircle(sx,sy,rr,p);
        if(mag<0.6){ // kilau silang tipis elegan
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(Math.max(1f,w*0.0012f));
            p.setColor(alpha(col,(int)(110*starA*tw*moonDim)));
            float arm=rr*3.4f;
            c.drawLine(sx-arm,sy,sx+arm,sy,p);
            c.drawLine(sx,sy-arm,sx,sy+arm,p);
            p.setStyle(Paint.Style.FILL);
        }
    }
    // garis rasi tipis sidereal: Biduk + Orion +
    // Cassiopeia W + Segitiga Musim Panas (Vega-Deneb-
    // Altair) + Gemini + Leo; hanya bila kedua bintang
    // di atas cakrawala, jadi rasi berganti musim/jam
    int[][] constel=CONSTEL423;
    p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
    p.setStrokeWidth(Math.max(1f,w*0.0011f));
    for(int[] e:constel){
        if(starOn[e[0]]&&starOn[e[1]]){
            float md=starMoonDim419(
                (starX[e[0]]+starX[e[1]])/2f,
                (starY[e[0]]+starY[e[1]])/2f);
            p.setColor(alpha(0xFFBFD6F2,
                (int)(52*starA*md)));
            c.drawLine(starX[e[0]],starY[e[0]],starX[e[1]],starY[e[1]],p);
        }
    }
    p.setStyle(Paint.Style.FILL);
    drawShootingStar(c,w,h,nowMs,starA,weatherCode);
}
    }
    /** Satu gambar yang sama: langit berubah warna, matahari naik-turun,
     *  malam bulan berjalan, foreground (hutan+mercusuar+danau) tetap. */
    private void drawOneScene(Canvas c,int w,int h,long nowMs,double hour,
                              double sunrise,double sunset,String season,boolean cloudy,
                              int weatherCode,long effMs){
        double dayLen=Math.max(0.5,sunset-sunrise);
        double sunProgRaw=(hour-sunrise)/dayLen;             // 0 terbit, 1 tenggelam
        double nightLen=Math.max(0.5,24.0-dayLen);
        double sinceSet=hour>=sunset?hour-sunset:hour+(24.0-sunset);
        double moonProgRaw=sinceSet/nightLen;                // 0 bulan terbit, 1 tenggelam
        double elevArc=Math.sin(Math.PI*Math.max(-0.2,Math.min(1.2,sunProgRaw)));
        // v3.5.9 elevasi matahari sungguhan (NOAA) dicampur busur
        // terbit-terbenam: terang/lampu mengikuti ketinggian asli
        double elev=0.55*elevArc+0.45*Math.sin(Math.toRadians(
            LiveLogic.solarAltitudeDeg(effMs,frameAzLat,frameAzLon)));
        float t=clamp01((elev+0.22)/1.22);                  // 0 malam .. 1 siang
        int skyTop=keyColor(SKY_TOP_COLS,SKY_TS,t);
        int skyMid=keyColor(SKY_MID_COLS,SKY_TS,t);
        int skyHor=keyColor(SKY_HOR_COLS,SKY_TS,t);
        // v3.6.7 langit tiap musim warna beda pekat: semi biru segar
        // horizon blush sakura, panas biru dalam pekat, gugur biru
        // keemasan horizon jingga, dingin baja kelabu-biru pucat.
        {
            // v4.0.23 palet langit musim terbobot kontinu
            // (dulu ganti mendadak di batas bulan); palet
            // per musim + kekuatan siang sama persis.
            float skyW=LiveLogic.seasonSkyBlend(
                frameSeasonWash423,seasonSkyCols423);
            if(skyW>0f){
                float sf2=0.62f*t*skyW; // pekat siang, pudar malam
                skyTop=lerpColor(skyTop,seasonSkyCols423[0],sf2);
                skyMid=lerpColor(skyMid,seasonSkyCols423[1],sf2);
                skyHor=lerpColor(skyHor,seasonSkyCols423[2],sf2);
            }
        }
        // v2.9.0: mendung slate / kabut / badai dibaur mengikuti faktor
        // cuaca yang dismoothing — tidak ada lompatan blok warna kaku.
        float cf=Math.max(0f,Math.min(1f,smoothCloudF<0?(cloudy?1f:0f):smoothCloudF));
        // v4.0.4 antisipasi: tekanan turun/peluang hujan tinggi
        // = awan menebal SEBELUM hujan tiba; tekanan naik
        // sesudah badai = langit membersih bertahap
        cf=clamp01(cf+frameAnticip404*0.38f*(1f-cf)
            -frameClear404*0.30f*cf);
        boolean wc367=winterClear(season,weatherCode);
        // v4.0.25 dingin cerah langit bersih, tapi cf
        // mengikuti smoothing (dulu cf=0 paksa: kode 2->1
        // langit mendung penuh bersih total 1 frame)
        if(wc367)cf*=1f-LiveLogic.ramp01(
            1f-Math.max(0f,Math.min(1f,smoothCloudF)),0.55f,0.95f);
        // faktor mendung kontinu utk tint lanskap: 0 di
        // cerah/berawan sebagian (smooth 0,45), 1 di mendung
        // penuh; transisi mengikuti smoothing cuaca.
        float cloudyF=clamp01((cf-0.45f)/0.55f);
        float ff=Math.max(0f,Math.min(1f,smoothFogF));
        float sf=Math.max(0f,Math.min(1f,smoothStormF));
        // v3.9.6 gloomy presipitasi: badai langitnya benar-benar
        // gelap mendung banget walau siang (dulu cuma lerp 0,6
        // jadi masih biru cerah), hujan kelabu muram, gerimis
        // cuma selubung tipis, salju putih kelabu terang muram.
        float gf=clamp01(Math.max(sf,LiveLogic.gloomFactor(weatherCode)
            *Math.max(smoothRainF,sf)));
        boolean snowSky=(weatherCode>=71&&weatherCode<=77)
            ||weatherCode==85||weatherCode==86;
        skyTop=lerpColor(skyTop,0xFF35424F,0.55f*cf);
        skyMid=lerpColor(skyMid,0xFF5B6B78,0.55f*cf);
        skyHor=lerpColor(skyHor,0xFF93A3AD,0.50f*cf);
        skyTop=lerpColor(skyTop,0xFF6E7E89,0.45f*ff);
        skyMid=lerpColor(skyMid,0xFF9FB0B8,0.50f*ff);
        skyHor=lerpColor(skyHor,0xFFC3CED2,0.55f*ff);
        if(snowSky){ // langit salju: putih kelabu, bukan gelap
            // v4.0.25 offset konstan +0,26..0,30 dulu hilang
            // seketika saat kode salju<->hujan; skala gf
            float snowK=0.30f+0.70f*gf;
            skyTop=lerpColor(skyTop,0xFF5E7182,(0.62f*gf+0.30f)*snowK);
            skyMid=lerpColor(skyMid,0xFF8FA2B0,(0.60f*gf+0.28f)*snowK);
            skyHor=lerpColor(skyHor,0xFFC9D5DC,(0.58f*gf+0.26f)*snowK);
        }else{       // hujan/badai: slate gelap muram
            skyTop=lerpColor(skyTop,0xFF131B25,0.86f*gf);
            skyMid=lerpColor(skyMid,0xFF27333F,0.82f*gf);
            skyHor=lerpColor(skyHor,0xFF4C585F,0.68f*gf);
        }
        // v3.6.5 transisi senja kontinu: pita horizon hangat
        // memuncak saat elevasi matahari ~0 dan memudar halus ke
        // dua arah (zenith tetap dari gradasi utama di atas).
        // v4.0.0 Hwangsa: langit kekuningan kusam berdebu
        // (siang terasa, malam nyaris tidak), sesudah gloomy
        // hujan/badai karena debu sudah dibilas di prioritas.
        if(frameEffHwangsa>0.02f){
            float hf=frameEffHwangsa*(0.25f+0.75f*t);
            skyTop=lerpColor(skyTop,0xFF7A6242,0.55f*hf);
            skyMid=lerpColor(skyMid,0xFFB08D55,0.52f*hf);
            skyHor=lerpColor(skyHor,0xFFD9B36A,0.58f*hf);
        }
        float twilightBand=clamp01(1.0-Math.abs(elev)/0.30)
            *(1f-0.65f*cf)*(1f-0.88f*gf); // badai: senja tertelan
        // v4.0.17b senja jenuh seperti foto referensi: horizon
        // oranye menyala, tengah peach-oranye, atas tetap dalam.
        skyHor=lerpColor(skyHor,0xFFFF7A26,0.78f*twilightBand);
        skyMid=lerpColor(skyMid,0xFFF08A3C,0.52f*twilightBand);
        skyTop=lerpColor(skyTop,0xFF6E3A52,0.30f*twilightBand);
        int skyQ1=lerpColor(skyTop,skyMid,0.55f);
        int skyQ3=lerpColor(skyMid,skyHor,0.55f);
        p.setDither(true);
        p.setShader(skyGradient(h,skyTop,skyQ1,skyMid,skyQ3,skyHor));
        c.drawRect(0,0,w,h,p); p.setShader(null); p.setDither(false);
        // v4.0.28 DESAIN ULANG langit: kedalaman atmosfer
        // berlapis di atas gradasi utama — zenith diperdalam,
        // sabuk anti-senja (bayangan bumi biru-abu + pita
        // merah muda Belt of Venus di sisi berlawanan
        // matahari saat twilight), haze horizon feather,
        // sinar krepuskular sangat samar saat matahari
        // rendah + cerah. Semua kontinu mengikuti elevasi/
        // awan/gloomy, tanpa ambang keras (anti berkedip).
        {
            float clearF=(1f-cf)*(1f-gf);
            // zenith dalam: v4.0.38 profil alpha smooth-
            // step 17 stop (dulu 3 stop patah di 0,30h =
            // garis pita) dan lebih tipis
            p.setDither(true);
            p.setShader(new LinearGradient(0,0,0,h*0.46f,
                LiveLogic.alphaProfile438(
                    lerpColor(skyTop,0xFF0E2A4A,0.55f),
                    (int)(58*(0.35f+0.65f*clearF)),33,0),
                LiveLogic.evenStops438(33),
                Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h*0.46f,p);
            p.setShader(null); p.setDither(false);
            // sabuk anti-senja + Belt of Venus
            if(twilightBand>0.03f){
                float antiX=sunProg<0.5f?0.82f:0.18f;
                drawWisp(c,w*antiX,h*0.60f,w*1.15f,h*0.055f,
                    0xFF3E5A78,(int)(72*twilightBand*clearF));
                drawWisp(c,w*antiX,h*0.545f,w*1.05f,h*0.038f,
                    0xFFF2A8B8,(int)(58*twilightBand*clearF));
                drawWisp(c,w*antiX,h*0.505f,w*0.90f,h*0.026f,
                    0xFFFFC9A8,(int)(40*twilightBand*clearF));
            }
            // haze horizon menyatu gunung (bukan pita kotak)
            drawWisp(c,w*0.5f,h*0.665f,w*1.30f,h*0.045f,
                lerpColor(skyHor,0xFFFFFFFF,0.35f),
                (int)(30+34*ff+22*cf));
            // sinar krepuskular samar dari arah matahari
            float rayF=twilightBand*clearF
                *clamp01((float)(elev+0.22)/0.30f);
            if(rayF>0.04f){
                float sx2=sunProg<0.5f?w*0.16f:w*0.84f;
                for(int i=0;i<5;i++){
                    float spread=(i-2)*w*0.16f;
                    polyQuad423(c,sx2,h*0.62f,
                        sx2+spread*0.25f,h*0.60f,
                        sx2+spread,h*0.10f,
                        sx2+spread-w*0.045f,h*0.10f,
                        0xFFFFD9A8,(int)(13*rayF));
                }
            }
        }

        // v4.0.38 deband di atas gradasi+overlay langit
        // (sebelum matahari/bulan/bintang digambar)
        drawSkyDeband438(c,w,h);
        // v3.4.9 ukuran sudut nyata: matahari ±1,7% perihelion/
        // aphelion tahunan, bulan ±7% perigee/apogee (bulan anomalistik)
        double sunDistF=1.0+0.0167*Math.cos(2*Math.PI*
            ((effMs/86400000.0)%365.25-3.0)/365.25);
        double moonDistF=1.0+0.055*Math.cos(2*Math.PI*
            ((effMs/86400000.0)%27.55455)/27.55455);
        float sunLowF=clamp01(1.0-elev*1.6);
        float sunR=(float)(w*0.082f*sunDistF*(1.0f+0.48f*sunLowF));
        // v3.9.9 Harvest Moon Chuseok (Korea): 1,22x keemasan
        boolean harvest="KR".equals(effCountry())
            &&"Chuseok".equals(holidayName());
        float moonR=(float)(w*0.078f*moonDistF
            *LiveLogic.harvestMoonScale(harvest?"Chuseok":null));
        float[] sunPos=null, moonPos=null;
        float sunStrength=0f, moonStrength=0f;
        // v4.0.19: matahari gradasi + bulan gradasi sama-sama
        // menyatu langit mengikuti elevasi asli; bulan siang
        // tipis, senja krem-persik, malam krem-perak. Keduanya
        // tidak pernah BERTUMPUK: gerbang separasi sudut +
        // sunDiscFade (matahari hilang di alt <= -0,8).
        // v4.0.3 alt/az asli matahari + bulan di koordinat
        // scene pada saat frameAzMs (jam pratinjau/tanggal
        // wakil simulasi sudah diperhitungkan di draw()).
        GeoAstro.sunAltAzInto(frameAzMs,frameAzLat,frameAzLon,sunAA403);
        moonAltAzInto(frameAzMs,frameAzLat,frameAzLon,moonAA403);
        float sunFade=LiveLogic.sunDiscFade(sunAA403[0]); // v4.0.17 gerbang horizon
        frameSunX=-9f; frameMoonLight419=0f; frameSunStrength=0f;
        frameMoonStrength421=0f;
        if(sunFade>0.01f){
            sunPos=altAzPos(sunAA403,w,h,sunPosArr);
            frameSunX=sunPos[0]; frameSunY=sunPos[1]; frameSunR=sunR;
            float low=clamp01(1.0-elev*1.6);                 // dekat cakrawala = oranye
            // v3.9.4 cakram matahari lebih hangat/jenuh: di video
            // matahari siang berawan tampak pucat kelabu seperti
            // bulan; sekarang tetap kuning-oranye terbaca matahari
            int core=lerpColor(0xFFFFD94D,0xFFFF6A2C,low);
            // v4.0.0 D.3 Hwangsa pekat: matahari kusam
            // kuning-oranye #E6B87A + dust halo lebar rendah
            // kontras; mendung hitam/badai celestialAlpha
            // meredupkan cakram+halo (tidak tembus awan hitam)
            float dustF=clamp01((frameEffHwangsa-0.35f)/0.4f);
            if(dustF>0)core=lerpColor(core,0xFFE6B87A,0.75f*dustF);
            // mendung/hujan: matahari tidak kelihatan, hanya pendaran samar
            float vis=skyVisibility(weatherCode);
            boolean snowing=(weatherCode>=71&&weatherCode<=77)
                    ||weatherCode==85||weatherCode==86;
            // v3.5.8 salju turun: matahari TIDAK bersinar sama sekali
            // (tanpa cakram, tanpa pendaran, tanpa pantulan di air),
            // hanya bank awan salju yang menutupi posisinya.
            // v4.0.17b interaktif live: glow mengikuti elevasi
            // asli, awan (vis+celestialAlpha halus), kabut, hujan,
            // dan AQI Seoul — semua kontinu tanpa lompat.
            int sunAqi=Weather.seoulAqi(ctx);
            // v4.0.23 audit dim: dulu tangga keras AQI
            // 100/150 (matahari meredup 18-20% seketika saat
            // data refresh melewati ambang). Sekarang lereng
            // kontinu, titik ujung sama (100->1, 150->0,82,
            // 200->0,66, di atasnya tetap 0,66).
            float aqiDim=sunAqi<0||sunAqi<=100?1f
                :sunAqi<=150?1f-0.18f*(sunAqi-100)/50f
                :Math.max(0.66f,0.82f-0.16f*(sunAqi-150)/50f);
            sunStrength=clamp01((elev+0.18)/0.5)*vis*sunFade
                *frameCelestial*(1f-0.50f*smoothFogF)
                *(1f-0.45f*smoothRainF)*aqiDim;
            frameSunStrength=sunStrength;
            if(snowing){
                drawCloudBank(c,sunPos[0],sunPos[1],sunR,nowMs,
                        Math.max(cf,0.85f),true);
            }else if(vis>0.10f){
                if(dustF>0.02f)drawSoftGlow(c,sunPos[0],sunPos[1],
                    sunR*2.6f,0xFFE6B87A,0.20f*dustF*frameCelestial);
                drawDisc(c,sunPos[0],sunPos[1],sunR,
                     alpha(core,(int)(255*Math.min(1f,vis+0.45f)
                         *sunFade*frameCelestial)),
                     lerpColor(0xFFFFC46B,0xFFFF7A1A,low),
                     Math.max(0.10f,sunStrength)
                         *(1f+0.35f*clamp01(
                             (Weather.uvIndex(ctx)-6.0)/1.5)),low);
                     // UV dulu tangga >6 = glow +35% seketika
            }
            else if(!wc367&&(sunStrength>0.005f||smoothCloudPct()>75)){
                // v3.0.0 mendung: matahari BENAR-BENAR tertutup bank awan
                // (bukan cuma redup) — pendaran samar di balik awan tebal
                // yang melayang pelan menutupi posisi cakramnya.
                drawSoftGlow(c,sunPos[0],sunPos[1],sunR,0xFFFFC98A,
                    Math.max(sunStrength,0.16f*clamp01((elev+0.18)/0.5))*sunFade);
                drawCloudBank(c,sunPos[0],sunPos[1],sunR,nowMs,cf,true);
            }
        }
        // v4.0.19 bulan menyatu langit gradasi bergerak
        // seperti matahari: siang biru-keperakan tipis,
        // senja krem-persik, blue hour/malam krem-perak,
        // posisi alt/az asli, fase Meeus offline. Gerbang
        // anti-bertumpuk: bulan disembunyikan hanya bila
        // separasi sudutnya dekat gradasi matahari yang
        // masih terlihat; matahari sendiri hilang total
        // di alt <= -0,8 (sunDiscFade), jadi kasus senja
        // 18:31/19:22 tidak pernah bertumpuk. v4.0.20:
        // TIDAK ada lagi clamp ketinggian chip fase (dulu
        // alt dipaksa >=16 derajat sehingga bulan terkunci
        // mengambang di dekat dek/tiang Namsan). Posisi
        // selalu az/el astronomi dari effectiveTimeMs +
        // koordinat scene; di bawah horizon alpha 0 lewat
        // celestialAltFade (transisi twilight singkat saja).
        // Chip fase hanya mengganti bentuk fase, bukan posisi.
        // Digambar di sini, sebelum lanskap: selalu di
        // belakang tiang/dek/gunung, tidak bocor foreground.
        double moonAltEff=moonAA403[0];
        double moonSep=LiveLogic.celestialSeparationDeg(
            sunAA403[0],sunAA403[1],moonAA403[0],moonAA403[1]);
        float moonFade=LiveLogic.moonSkyFade(sunAA403[0],
            moonAA403[0],moonSep);
        // v4.0.25 simulasi Bima Sakti tanpa bulan: cakram,
        // cahaya langit, dan pantulan bulan dimatikan total
        if(!simMilkyWay425&&moonFade>0.01f){
            moonAA403[0]=moonAltEff;
            altAzPos(moonAA403,w,h,moonPosArr);
            float mx=moonPosArr[0], my=moonPosArr[1];
            moonPos=moonPosArr;
            float cloud01=Math.max(0f,Math.min(1f,
                smoothCloudPct()/100f));
            boolean snowingM=(weatherCode>=71&&weatherCode<=77)
                    ||weatherCode==85||weatherCode==86;
            // visibilitas kode cuaca tanpa tutupan awan
            // (awan sudah dihitung moonSkyAlpha/Glow)
            float visW=snowingM?0f
                :Math.max(0.04f,skyVisibility(weatherCode,-1));
            float altW=clamp01((float)(moonAltEff+2.0)/14f);
            float targetAlpha=LiveLogic.moonSkyAlpha(
                sunAA403[0],cloud01)*moonFade*frameCelestial
                *Math.min(1f,visW*1.2f)*Math.max(0.35f,altW);
            float targetGlow=LiveLogic.moonSkyGlow(
                sunAA403[0],cloud01)*moonFade*frameCelestial
                *Math.min(1f,visW*1.2f);
            // moonTint langit; Harvest/kind/dust menimpa
            int targetTint=LiveLogic.moonSkyTint(sunAA403[0]);
            float lowM=clamp01(1.0-moonAltEff/18.0);
            if(harvest)targetTint=lerpColor(targetTint,
                0xFFF7D78C,0.65f);
            else if(lowM>0&&sunAA403[0]<-4)
                targetTint=lerpColor(targetTint,0xFFF2DFC4,
                    0.45f*lowM);
            float dustM=clamp01((frameEffHwangsa-0.35f)/0.4f);
            if(dustM>0&&!harvest)
                targetTint=lerpColor(targetTint,0xFFE6B87A,
                    0.7f*dustM);
            int kindCol=LiveLogic.moonKindColor(simMoonKind404);
            if(kindCol!=0)targetTint=kindCol;
            // v4.0.23 SATU bulan gerhana: cakram yang sama
            // berubah tembaga + cahayanya meredup kemerahan,
            // bukan bulan putih terang + bayangan gelap kedua
            float eclTint=Math.max(frameEclipse404,
                "blood".equals(simMoonKind404)?0.85f:0f);
            if(eclTint>0.02f){
                targetTint=lerpColor(targetTint,0xFFC46A4A,
                    Math.min(1f,eclTint*1.15f));
                targetGlow*=1f-0.72f*eclTint;
            }
            // lerp/dt antar-frame: scrub/chip berubah
            // gradual ~0,85 dtk, tidak snap; layar baru
            // nyala (gap besar) langsung ke target
            long moonGap=lastMoonSmoothMs419==0?0
                :nowMs-lastMoonSmoothMs419;
            if(smoothMoonAlpha419<0){ // v4.0.25 gap besar tidak snap
                smoothMoonAlpha419=targetAlpha;
                smoothMoonGlow419=targetGlow;
                smoothMoonR419=(targetTint>>16)&0xFF;
                smoothMoonG419=(targetTint>>8)&0xFF;
                smoothMoonB419=targetTint&0xFF;
            }else{
                float mk=(float)(1.0-Math.exp(
                    -Math.min(750,Math.max(0,moonGap))/850.0));
                smoothMoonAlpha419+=(targetAlpha
                    -smoothMoonAlpha419)*mk;
                smoothMoonGlow419+=(targetGlow
                    -smoothMoonGlow419)*mk;
                smoothMoonR419+=(((targetTint>>16)&0xFF)
                    -smoothMoonR419)*mk;
                smoothMoonG419+=(((targetTint>>8)&0xFF)
                    -smoothMoonG419)*mk;
                smoothMoonB419+=((targetTint&0xFF)
                    -smoothMoonB419)*mk;
            }
            lastMoonSmoothMs419=nowMs;
            curMoonCol=0xFF000000
                |(Math.round(smoothMoonR419)<<16)
                |(Math.round(smoothMoonG419)<<8)
                |Math.round(smoothMoonB419);
            float moonR404=moonR
                *LiveLogic.moonKindScale(simMoonKind404);
            // kekuatan pantulan/cahaya: malam penuh, siang
            // nyaris nol supaya danau tidak berpendar aneh
            moonStrength=smoothMoonGlow419
                *clamp01((8.0-sunAA403[0])/20.0)*altW;
            frameMoonStrength421=moonStrength;
            if(!wc367&&(smoothCloudPct()>75||visW<=0.10f)){
                // tertutup awan/salju: pantulan + cahaya gunung
                // ikut nol, bukan tetap berpendar dari bulan
                // yang tidak terlihat.
                moonStrength=0f; frameMoonStrength421=0f;
                // v4.0.25 mendung: tinggal pendaran sangat
                // samar di balik awan, cakram/sabit bulan
                // tidak terbaca tembus (video Wahyu)
                if(!snowingM)drawSoftGlow(c,mx,my,moonR,
                    curMoonCol,0.10f*smoothMoonGlow419);
                drawCloudBank(c,mx,my,moonR,nowMs,cf,
                    sunAA403[0]>-2); // bulan tertutup awan
            }else{
                double illumM=(1-Math.cos(2*Math.PI
                    *effMoonFraction(effMs)))/2; // v4.0.20 fase dari effectiveTimeMs
                float skyLight=LiveLogic.moonSkyLight(
                    sunAA403[0],cloud01,illumM,moonAltEff)
                    *(1f-0.75f*Math.max(frameEclipse404,
                        "blood".equals(simMoonKind404)?0.85f:0f))
                    *moonFade*frameCelestial
                    *Math.min(1f,visW*1.2f)
                    *(1f-0.55f*smoothFogF);
                frameMoonX419=mx; frameMoonY419=my;
                frameMoonR419=moonR404;
                frameMoonLight419=skyLight;
                drawMoonSkyLight(c,w,h,mx,my,moonR404,skyLight);
                drawMoonHalo(c,mx,my,moonR404,effMs,
                    weatherCode,moonFade);
                drawMoonPhase(c,mx,my,moonR404,effMs, // v4.0.20 fase effectiveTimeMs
                    smoothMoonAlpha419,smoothMoonGlow419);
                // soft cloud occlusion: helai awan lembut
                // melintas DI DEPAN bulan sesuai cloudCover,
                // tepi pudar (wisp sprite), bukan potongan
                // garis lurus; drift ikut lapisan awan asli
                if(cloud01>0.16f&&!snowingM){
                    float occ=(cloud01-0.16f)/0.84f;
                    int occCol=lerpColor(0xFF46566A,0xFFE8EEF2,
                        clamp01((sunAA403[0]+6.0)/18.0));
                    float drift=(float)((cloudDrift[1]%1.5)-0.75)
                        *moonR404*2.2f;
                    drawWisp(c,mx+drift,my-moonR404*0.42f,
                        moonR404*4.6f,moonR404*0.62f,occCol,
                        (int)(120*occ*smoothMoonAlpha419+30*occ));
                    drawWisp(c,mx-drift*0.7f,my+moonR404*0.30f,
                        moonR404*5.2f,moonR404*0.72f,occCol,
                        (int)(150*occ*smoothMoonAlpha419+36*occ));
                    drawWisp(c,mx+drift*0.4f,my+moonR404*0.78f,
                        moonR404*3.8f,moonR404*0.50f,occCol,
                        (int)(100*occ*smoothMoonAlpha419+24*occ));
                }
                // v4.0.4 gerhana bulan + blood moon: bayangan
                // bumi memakan cakram, rona merah bata halus
                float ecl404=Math.max(frameEclipse404,
                    "blood".equals(simMoonKind404)?0.85f:0f);
                if(ecl404>0.02f){
                    c.save();
                    clipPath407.reset();
                    clipPath407.addCircle(mx,my,moonR404,
                        Path.Direction.CW);
                    c.clipPath(clipPath407);
                    p.setStyle(Paint.Style.FILL); p.setDither(true);
                    gradCols3[0]=alpha(0xFFB85A3C,
                        (int)(165*ecl404*moonFade));
                    gradCols3[1]=alpha(0xFF9A4630,
                        (int)(95*ecl404*moonFade));
                    gradCols3[2]=alpha(0xFF8A3A28,0);
                    p.setShader(new RadialGradient(mx,my,moonR404,
                        gradCols3,GRAD_POS3,
                        Shader.TileMode.CLAMP));
                    c.drawCircle(mx,my,moonR404,p);
                    // gigitan bayangan hanya fase parsial;
                    // totalitas = tembaga merata satu cakram,
                    // bayangan gelap memudar (dulu menutupi
                    // tembaga jadi bulan gelap kedua)
                    float bite=ecl404*(1f-ecl404)*4f; // puncak parsial
                    float shx=mx+moonR404*(1.55f-1.25f*ecl404);
                    float shy=my-moonR404*0.16f;
                    gradCols3[0]=alpha(0xFF241418,
                        (int)(175*bite*moonFade));
                    gradCols3[1]=alpha(0xFF2E1A20,
                        (int)(85*bite*moonFade));
                    gradCols3[2]=alpha(0xFF2E1A20,0);
                    p.setShader(new RadialGradient(shx,shy,
                        moonR404*1.02f,gradCols3,GRAD_POS3B,
                        Shader.TileMode.CLAMP));
                    c.drawCircle(shx,shy,moonR404*1.02f,p);
                    p.setShader(null); p.setDither(false);
                    c.restore();
                }
            }
        }
        // v4.0.0 D.5 lapis 3 + F.2: kilat petir jarak jauh
        // HANYA di balik gunung/awan (digambar sebelum bitmap
        // lanskap), alpha puncak 38% (~95), tunda 5 dtk
        // sesudah layar nyala, cooldown di LiveLogic.
        if(smoothStormF>0.04f&&nowMs-visibleSinceMs400>=5000){
            double env=LiveLogic.lightningFlash(nowMs)*smoothStormF;
            if(env>0.02){
                float fx=(float)LiveLogic.lightningX(nowMs)*w;
                float fy=h*0.14f;
                int fa=(int)Math.min(95,95*env);
                p.setDither(true);
                gradCols4[0]=alpha(0xFFE6E2F4,(int)(fa*0.62f));
                gradCols4[1]=alpha(0xFFD8E2F0,(int)(fa*0.34f));
                gradCols4[2]=alpha(0xFFD8E2F0,(int)(fa*0.13f));
                gradCols4[3]=alpha(0xFFD8E2F0,0);
                p.setShader(new LinearGradient(fx,fy,fx,h*0.82f,
                    gradCols4,GRAD_POS4,Shader.TileMode.CLAMP));
                c.drawRect(0,0,w,h*0.82f,p);
                p.setShader(null); p.setDither(false);
                c.save(); c.translate(fx,fy); c.scale(1f,0.30f);
                gradCols3[0]=alpha(0xFFF4F1FF,fa);
                gradCols3[1]=alpha(0xFFDCD4F4,(int)(fa*0.55f));
                gradCols3[2]=alpha(0xFFDCD4F4,0);
                p.setShader(new RadialGradient(0,0,w*0.48f,
                    gradCols3,GRAD_POS3C,Shader.TileMode.CLAMP));
                c.drawCircle(0,0,w*0.48f,p);
                p.setShader(null); c.restore();
            }
        }
        // lanskap khas negara penuh satu layar; cahayanya berubah
        String countryKey=effCountry();
        drawSuperSky361(c,w,h,nowMs,t,elev,weatherCode,countryKey,season);
        // v4.0.22 audit z-order langit: bintang/planet/ISS
        // sebelum bitmap lanskap, tertutup gunung/menara/
        // ranting secara alami.
        drawStars422(c,w,h,nowMs,elev,weatherCode,frameAzLat,frameAzLon);
        {
            float nightSkyF=clamp01((0.10-elev)/0.30);
            nightSkyF=nightSkyF*nightSkyF*(3f-2f*nightSkyF);
            drawPlanets(c,w,h,nowMs,frameAzMs,nightSkyF);
            drawIssPass365(c,w,h,nowMs,nightSkyF,weatherCode);
        }
        // v4.0.25 roket ilustrasi DIBUANG, diganti Starlink
        // train data asli (TLE CelesTrak) di lapisan langit
        // sebelum bitmap lanskap: tertutup gunung/menara
        // secara alami. Tanpa data segar tidak digambar.
        {
            float nightSkyF2=clamp01((0.10-elev)/0.30);
            drawStarlinkTrain425(c,w,h,nowMs,nightSkyF2,weatherCode);
        }
        // v4.0.41 koreksi Wahyu: SEMUA pesawat Korea di
        // BELAKANG Namsan. Digambar di lapisan langit ini,
        // sebelum bitmap lanskap/gunung/apartemen/menara
        // kecil/Namsan Tower, jadi badan pesawat, contrail,
        // callsign, pesawat kedua/ketiga, heli, dan formasi
        // jet Gwangbokjeol tertutup siluet menara secara
        // alami saat melintas. Awan/presipitasi/ranting
        // foreground yang digambar sesudahnya juga tetap
        // berada di depan pesawat.
        if(countryKey.equals("KR"))
            drawKoreaAircraftBehindNamsan441(c,w,h,nowMs,
                hour>=sunrise&&hour<=sunset,weatherCode);
        // v4.0.32 Mercusuar desain ulang HALUS tidak kaku:
        // bitmap lama tidak digambar lagi di OTHER (aset
        // tetap di manifest), scene vektor melengkung
        // drawMercusuarHalus432 di bawah.
        Bitmap fg=countryKey.equals("OTHER")?null
            :foregroundBmpFor(countryKey);
        if(fg!=null){
            p.setAlpha(255); p.setShader(null);
            p.setColorFilter(sceneTintCached(t,frameSeasonWash423,cloudyF,countryKey,gf));
            tmpRect.set(0,0,w,h); c.drawBitmap(fg,null,tmpRect,p);
            p.setColorFilter(null);
            // v3.5.3 lampu kota menyala BERTAHAP saat senja: lampu
            // jalan & sebagian jendela lebih dulu (drawKoreaTwinkle /
            // lentera JP, ambang elevasi lebih tinggi), lapisan lampu
            // bitmap penuh menyusul belakangan, dek Namsan dan sorot
            // mercusuar paling akhir. Fajar padam urutan terbalik.
            // v4.0.0 D.4 siang mendung hitam/badai/Hwangsa
            // pekat: lampu menyala otomatis (frameLampBoost)
            if(countryKey.equals("KR")){
                drawKoreaMountains443(c,w,h,fg,
                    sceneTintCached(t,frameSeasonWash423,cloudyF,countryKey,gf),
                    elev,weatherCode,cf);
                // v4.0.23 BUG screenshot Wahyu: kabut gunung +
                // cahaya gunung dulu digambar SESUDAH apartemen/
                // Namsan sehingga apartemen ketutupan lapisan
                // translusen dan garisnya pudar. Sekarang kabut
                // di BELAKANG apartemen: gunung -> kabut ->
                // apartemen digambar ulang tegas -> menara
                // kecil -> lampu -> Namsan.
                drawKoreaMountainFog(c,w,h,nowMs,t,weatherCode);
                drawMorningCalm425(c,w,h,nowMs,weatherCode);
                drawKoreaApartments423(c,w,h,fg,
                    sceneTintCached(t,frameSeasonWash423,cloudyF,countryKey,gf),t);
                // v4.0.21 menara kecil lebih dekat Namsan:
                // digambar sesudah gunung supaya lattice
                // terbaca dan terasa dekat; kaki kanan tetap
                // tertutup gedung dasar Namsan sesudahnya
                drawSecondTower428(c,w,h,nowMs,t,elev,season);
            }
            float lampF=Math.max(duskF(elev,0.02,0.26),
                frameLampBoost*0.85f);
            if(lampF>0.02f){
                Bitmap lamps=lampBmpFor(countryKey);
                if(lamps!=null){
                    p.setAlpha((int)(255*lampF));
                    tmpRect.set(0,0,w,h); c.drawBitmap(lamps,null,tmpRect,p);
                    p.setAlpha(255);
                }
            }
            // v4.0.43 gunung vektor 3 lapis di cache
            // berbucket (buildMountainLayers443), per frame
            // satu drawBitmap bertint di belakang Namsan.
            // v4.0.9 Namsan vektor persis referensi foto Wahyu
            if(countryKey.equals("KR")){
                drawNamsan409(c,w,h,nowMs,t,elev,season);
            }
        }else if(!countryKey.equals("OTHER")){
            // cadangan bila aset gagal dimuat
            drawAmbience(c,bmp("element-earth.webp",w),w,h,0f,nowMs,255,null,"element-earth.webp");
        }
        // v4.0.23 kabut gunung Korea kini digambar di dalam
        // blok lanskap di atas, sebelum apartemen/Namsan
        // (z-order belakang apartemen), bukan di sini lagi.
        if(!countryKey.equals("OTHER"))
            drawSuperGround361(c,w,h,nowMs,t,elev,weatherCode,countryKey,season);
        if(countryKey.equals("OTHER"))
            drawMercusuarHalus432(c,w,h,nowMs,t,elev,hour,weatherCode);
        // v4.0.37 plate detail aset maksimal di atas lanskap/
        // Mercusuar vektor, di bawah bayangan awan/embun/cuaca/
        // pesawat/dahan/hari libur. Tint cahaya yang sama dengan
        // lanskap supaya menyatu siang-senja-malam, bukan tempelan.
        drawSceneDetail437(c,w,h,nowMs,hour,elev,weatherCode,countryKey,
            sceneTintCached(t,frameSeasonWash423,cloudyF,countryKey,gf));
        // v4.0.42 detail vektor kode di atas plate, di bawah
        // bayangan awan/cuaca/pesawat/dahan/hari libur
        drawVectorRich442(c,w,h,nowMs,elev,countryKey);
        // v3.4.9 fitur halus: bayangan awan tipis + embun pagi
        // (genangan dibuang).
        if(!winterClear(season,weatherCode)
                &&!countryKey.equals("OTHER"))
            drawCloudShadow(c,w,h,nowMs,t,elev,weatherCode,countryKey);
        if(!countryKey.equals("OTHER"))
            drawMorningDew(c,w,h,nowMs,hour,t,weatherCode,countryKey);
        // v3.4.3: kasagumo awan topi lentikular di puncak Fuji (JP)
        if(countryKey.equals("JP"))
            drawKasagumo(c,w,h,nowMs,t,cf,weatherCode,season);
        // v2.9.6: lampu merah di ujung Namsan sendiri yang kelap-kelip
        // (titik merah aset persis, tanpa efek silang/pendaran tambahan
        // di atasnya); lampu dek persis di 5 jendela dek aset
        // (x .777-.889, y .503-.516 dari deteksi piksel KR.webp).
        if(countryKey.equals("KR")){
            // gerbang kelompok paling awal: lampu jalan tikungan
            float lampF2=Math.max(duskF(elev,0.14,0.30),
                frameLampBoost);
            if(lampF2>0.02f){
                double pulse=0.5+0.5*Math.sin(nowMs/900.0);
                double blink=pulse*pulse*(3-2*pulse);
                p.setStyle(Paint.Style.FILL);
                // titik merah ujung antena: pusat & ukuran persis aset,
                // menyala sesudah lampu jalan (bertahap)
                p.setColor(alpha(0xFFFF4A3C,
                    (int)(255*Math.max(duskF(elev,0.06,0.20),
                        frameLampBoost*0.8f)*(0.25+0.75*blink))));
                c.drawCircle(w*0.8333f,h*0.163f,Math.max(2.2f,w*0.0062f),p);
                // v4.0.23 BUG lampu kepala: overlay dek lama
                // 7 persegi tinggi di y0,404-0,427 (koordinat
                // sebelum kepala digeser naik 0,055h) menumpuk
                // grid vDeck411 jadi pil hijau tinggi bocor
                // keluar jendela. DIBUANG total: lampu kepala
                // HANYA grid jendela vDeck411 (AQI di situ).
                drawKoreaTwinkle(c,w,h,nowMs,elev);
            }
            // v3.9.5 garis rim kiri/kanan menara DIBUANG (koreksi
            // Wahyu: mengganggu estetika). Bulan melewati Namsan
            // tampil apa adanya: cakram tertutup menara karena
            // digambar sebelum lanskap, lampu dek tetap warna
            // AQI Seoul tanpa garis tambahan apa pun.
        }
        // v2.9.3: sapuan cahaya diagonal dihapus — bias cahaya hanya
        // sebagai pantulan di permukaan air (drawReflection terklip).
        // burung pagi/sore (sangat slow); landmark sudah penuh di aset
        drawBirds(c,w,h,nowMs,hour,sunrise,sunset,weatherCode);
        // pantulan di air mengikuti matahari/bulan (negara berair saja)
        boolean waterCountry=countryKey.equals("JP"); // v4.0.32 pantulan laut Mercusuar di drawMercusuarHalus432
        if(waterCountry&&sunPos!=null&&sunStrength>=moonStrength)
            drawReflection(c,w,h,sunPos[0],0xFFFFC978,sunStrength,nowMs,countryKey);
        else if(waterCountry&&moonPos!=null)
            drawReflection(c,w,h,moonPos[0],0xFFF0E6CC,moonStrength*0.8f,nowMs,countryKey);
        // v3.5.3 riak permukaan danau/laut ikut angin asli
        if(!countryKey.equals("OTHER"))
            drawWindRipples(c,w,h,nowMs,t,countryKey,weatherCode);
        if(countryKey.equals("KR"))
            drawMorningCalmLake425(c,w,h,nowMs,weatherCode);
        // v3.5.7 riak cincin di permukaan air kena tetes hujan
        if(!countryKey.equals("OTHER"))
            drawRainRipples(c,w,h,nowMs,t,countryKey,weatherCode);
        // v2.5: kapal/jung berlayar sangat pelan bolak-balik di lanskap
        // berair (di atas pantulan matahari/bulan, di bawah cuaca/pesawat
        // yang digambar sesudahnya di draw()).
        drawBoat(c,w,h,nowMs,t,elev,weatherCode,countryKey);
        // v2.9.5: lampu ujung Tokyo Tower & Skytree kelap-kelip halus
        // bergantian fase (aviation beacon), senja/malam.
        if(countryKey.equals("JP")){
            float lampF3=Math.max(duskF(elev,0.14,0.30),
                frameLampBoost); // lentera awal senja / siang mendung
            // v3.0.2: lentera onsen foreground kanan bawah (toro CC0) —
            // jendela api berkelip halus senja/malam + uap onsen naik
            // berputar pelan di sekitarnya, interaktif mengikuti waktu.
            float ox=w*0.884f, oy=h*0.889f; // v3.7.0 jendela api kasuga-doro
            if(lampF3>0.02f){
                // v3.5.7 api lentera berkelip ikut angin asli: tenang =
                // napas api halus seperti semula; berangin = kedip
                // makin cepat & dalam mengikuti hembusan, pendaran
                // bergeser tertiup searah angin.
                float wfL=windFactor();
                double gustL=gustNoise(nowMs,11.0); // -1..1 hembusan
                double fl=(0.78+0.14*Math.sin(nowMs/340.0)
                        +0.08*Math.sin(nowMs/127.0+1.3))*(1.0-0.45*wfL)
                        +wfL*(0.22*Math.sin(nowMs/175.0+gustL*3.1)
                             +0.14*gustL);
                fl=Math.max(0.42,Math.min(1.15,fl));
                float glowX=ox+windEast()*wfL*w*0.007f
                        *(0.6f+0.4f*(float)gustL);
                drawSoftGlow(c,glowX,oy,w*0.038f*(0.9f+0.2f*(float)fl),
                        0xFFFFC98A,
                        (float)(lampF3*fl*0.85f)); // v3.1 glow lentera kecil
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(0xFFFFDCA0,(int)(235*lampF3*fl)));
                tmpRect.set(ox-w*0.020f,oy-h*0.011f,
                        ox+w*0.020f,oy+h*0.011f);
                c.drawRoundRect(tmpRect,w*0.004f,w*0.004f,p);
            }
            // v3.4.6: pantulan torii + Fuji di danau mengikuti riak
            drawLakeReflectionJP(c,w,h,nowMs,t);
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            for(int i=0;i<3;i++){
                double ph=((nowMs/5200.0)+i/3.0)%1.0;
                float sx=ox+(i-1)*w*0.045f
                        +(float)Math.sin(ph*6.28+i*2.1)*w*0.012f
                        // v3.5.7 uap onsen tertiup angin makin ke atas
                        +windEast()*windFactor()*w*0.055f*(float)ph;
                float sy=h*0.985f-(float)ph*h*0.115f;
                float sr=w*(0.016f+0.030f*(float)ph);
                p.setStrokeWidth(Math.max(1.6f,w*0.006f*(1f-(float)ph*0.5f)));
                p.setColor(alpha(0xFFFFFFFF,
                        (int)(52*Math.sin(Math.PI*ph))));
                tmpRect.set(sx-sr,sy-sr*0.62f,sx+sr,sy+sr*0.62f);
                c.drawArc(tmpRect,200f,140f,false,p);
            }
            p.setStyle(Paint.Style.FILL);
        }
        // v4.0.32 sorot mercusuar lama dibuang: sorot dua
        // berkas lembut kini di lighthouse432.
    }
    /** Filter musim: musim dingin benar-benar dingin (desaturasi + biru),
     *  bukan coklat musim gugur; musim lain segar/hangat. */
    // v3.8.7 filter musim ambience di-cache terkuantisasi elevasi
    // (dulu 2 ColorMatrix + float[20] baru tiap frame mode ambience).
    private ColorFilter cachedSeasonFilter=null;
    private long cachedSeasonKey=Long.MIN_VALUE;
    private ColorFilter seasonFilterCached(float[] washW,
            float cloudyF,double elev){
        long key=(seasonWashKey423(washW)<<12)
            |((long)(Math.max(0f,Math.min(1f,cloudyF))*16f)<<7)
            |(int)Math.round(Math.max(-1,Math.min(1,elev))*64+64);
        if(cachedSeasonFilter==null||cachedSeasonKey!=key){
            cachedSeasonKey=key;
            cachedSeasonFilter=seasonFilter(washW,cloudyF,elev);
        }
        return cachedSeasonFilter;
    }
    private static ColorFilter seasonFilter(float[] washW,
            float cloudyF,double elev){
        // v4.0.23 terbobot kontinu, tabel persis lama
        float[] fp=LiveLogic.seasonFilterParams(washW);
        float sat=fp[0],rB=fp[1],gB=fp[2],bB=fp[3];
        if(cloudyF>0f)sat*=1f-0.15f*Math.min(1f,cloudyF); // kontinu, lihat sceneTint
        float bright=(float)(0.84+0.24*Math.max(0,Math.min(1,(elev+0.25)/1.1)));
        ColorMatrix m=new ColorMatrix();
        m.setSaturation(sat);
        ColorMatrix scale=new ColorMatrix(new float[]{
            rB*bright,0,0,0,0, 0,gB*bright,0,0,0, 0,0,bB*bright,0,0, 0,0,0,1,0});
        m.postConcat(scale);
        return new ColorMatrixColorFilter(m);
    }
    /** v4.0.41 koreksi Wahyu: satu pintu semua pesawat
     *  Korea supaya tidak ada yang tertinggal di depan
     *  Namsan — pesawat utama/kedua/ketiga + contrail +
     *  callsign (drawPlane), heli sesekali
     *  (drawSkyVehicles), dan formasi jet Gwangbokjeol
     *  beserta bendera tarik + jejak asapnya. Dipanggil
     *  hanya dari lapisan langit drawOneScene sebelum
     *  bitmap lanskap dan Namsan Tower digambar. */
    private void drawKoreaAircraftBehindNamsan441(Canvas c,int w,int h,
            long nowMs,boolean day,int weatherCode){
        drawPlane(c,w,h,nowMs,day,weatherCode);
        drawSkyVehicles(c,w,h,nowMs,day,weatherCode,"KR");
        // Flypast jet Gwangbokjeol: syarat tampil sama
        // persis seperti sebelumnya di drawHoliday
        // (simulasi chip, atau badai asli menahan flypast),
        // hanya lapisan gambarnya yang pindah ke belakang
        // menara. Drone Gwangbokjeol bukan pesawat dan
        // tetap di lapisan hari libur seperti semula.
        if(!"Gwangbokjeol".equals(activeHolidayId()))return;
        boolean sim=simHoliday!=null;
        if(!sim&&LiveLogic.stormIntensityOf(weatherCode)>=0.45f)
            return;
        double jp=LiveLogic.gwangbokJetProgress(
            sceneCalCache!=null
                ?sceneCalCache.get(Calendar.MONTH)+1:8,
            sceneCalCache!=null
                ?sceneCalCache.get(Calendar.DAY_OF_MONTH):15,
            curSceneHour,sim,nowMs);
        if(jp>=0)drawGwangbokJets397(c,w,h,nowMs,jp);
    }
    /** Pesawat melintas sesekali dari radar asli OpenSky ADS-B
     *  (spesifikasi v2.0 §5): hanya bila ada pesawat mengudara terdeteksi
     *  di sekitar lokasi, melintas ±35 detik tiap ±2,5 menit, arah sesuai
     *  kompas aslinya, ketinggian layar sesuai altitude, contrail tipis
     *  memudar, malam lampu navigasi merah berkedip pelan. Hujan deras /
     *  badai disembunyikan. Simulasi: melintas berulang agar bisa diuji. */
    private void drawPlane(Canvas c,int w,int h,long nowMs,boolean day,int weatherCode){
        // v3.8.2 simulasi "Starlink & heli" (3) eksklusif, pesawat
        // radar tidak ikut melintas menumpuk train/heli
        if(simPlane==2||simPlane==3)return;
        // v4.0.0 D.2 pesawat radar berlindung saat badai/hujan
        // deras; simulasi melintas tetap tampil untuk diuji
        // (keputusan Wahyu v3.9.3 dipertahankan)
        if(simPlane!=1&&(frameHideWild||weatherCode==65
                ||weatherCode==67||weatherCode==82
                ||weatherCode>=95))return;
        // v3.9.8 koreksi Wahyu: khusus jendela flypast jet
        // Gwangbokjeol (15 Agustus jam 10.00 Seoul / chip
        // simulasi Gwangbokjeol jam 10.00) pesawat komersil
        // DI-SKIP, jangan sampai nabrak formasi jet seperti
        // screenshot HP v3.9.7. Berlaku radar asli maupun
        // simulasi melintas.
        if("KR".equals(effCountry())){
            boolean simHol="Gwangbokjeol".equals(simHoliday);
            if(simHol||simHoliday==null){
                // kalender scene frame ini (waktu efektif),
                // dulu Calendar+TimeZone baru tiap frame
                Calendar pc=sceneCalCache;
                if(pc!=null&&LiveLogic.gwangbokCommercialSkipped(
                        pc.get(Calendar.MONTH)+1,
                        pc.get(Calendar.DAY_OF_MONTH),
                        curSceneHour,simHol))return;
            }
        }
        // v3.9.2 smooth: fase lintasan berjangkar siklus jam
        // dinding stabil + data live di-snapshot sekali per
        // lintasan lalu dikunci. Dulu fase terikat flightAt
        // (refresh data = pesawat teleport) dan heading/
        // altitude/callsign berubah di tengah lintasan (arah
        // berbalik, ketinggian/tipe/ukuran loncat seketika).
        boolean sim=simPlane==1;
        drawThirdPlane425(c,w,h,nowMs,day,sim); // v4.0.25 lebih kecil/jauh
        drawSecondPlane406(c,w,h,nowMs,day,sim); // v4.0.6
        double prog=LiveLogic.planePassProgress(nowMs,sim);
        if(prog<0)return; // jeda antar lintasan
        long passId=LiveLogic.planePassId(nowMs,sim);
        if(passId!=planeSnapId||sim!=planeSnapSim){
            if(sim||(prog<=0.25&&Weather.flightFresh(ctx))){ // v3.9.3 sim langsung tampil
                planeSnapId=passId; planeSnapSim=sim;
                planeSnapValid=true;
                planeSnapHeading=sim?90f:Weather.flightHeading(ctx);
                planeSnapAltitude=sim?10000f:Weather.flightAltitude(ctx);
                planeSnapCall=sim?LiveLogic.simCallsign440(
                        effCountry(),0)
                    :Weather.flightCallsign(ctx).trim();
                // v4.0.40 maskapai negara lain tidak tampil di
                // scene ini (JAL tidak muncul di Mercusuar)
                if(!sim&&!LiveLogic.callsignAllowed440(
                        effCountry(),planeSnapCall)){
                    planeSnapValid=false; return;
                }
                // v4.0.23 simulasi bergilir semua jenis agar
                // Wahyu bisa menilai; asli dari ADS-B terdeteksi
                int[] simKinds={0,1,4,5,6,7,9,10,2,3,11};
                planeSnapKind=sim?simKinds[(int)Math.floorMod(
                        passId,simKinds.length)]
                    :LiveLogic.aircraftKind(planeSnapCall,
                        Weather.flightType(ctx),
                        Weather.flightCategory(ctx),
                        Weather.flightMilitary(ctx),planeSnapAltitude);
            }else if(prog>0.25){
                // data baru datang di tengah lintasan: lewati
                // lintasan ini, jangan muncul tiba-tiba di
                // tengah layar; lintasan berikut tampil utuh.
                planeSnapId=passId; planeSnapSim=sim;
                planeSnapValid=false;
                return;
            }else return; // menunggu data segar di awal lintasan
        }
        if(!planeSnapValid)return;
        float heading=planeSnapHeading, altitude=planeSnapAltitude;
        boolean east=heading>=0&&heading<=180;
        float dir=east?1f:-1f;
        // v2.9.3: kecepatan konstan murni (tanpa easing) — posisi
        // linear terhadap waktu, tidak ngejeglak antarframe.
        float x=(float)(east?-0.12+1.24*prog:1.12-1.24*prog)*w;
        float altF=clamp01((altitude-2000f)/10000f);
        // lurus konstan + drift vertikal sangat halus (periode
        // 9 dtk, amplitudo 0,16% tinggi) supaya tidak kaku,
        // tetap kontinu antarframe.
        float y=h*(0.30f-0.14f*altF)-(float)prog*h*0.03f
            +(float)Math.sin(nowMs/9000.0*Math.PI*2)*h*0.0016f;
        int kind423=planeSnapKind; // v4.0.23
        boolean contrail423=LiveLogic.aircraftContrail(kind423)
            &&altitude>6000f;
        if(kind423==LiveLogic.AC_MIL_HELI||kind423==LiveLogic.AC_HELI
                ||kind423==LiveLogic.AC_MIL_DRONE)
            y=Math.max(y,h*0.30f); // heli/drone terbang lebih rendah
        // v3.2.2: jejak pesawat (contrail) dua garis sejajar dari
        // mesin, memudar halus memanjang ke belakang — bukan ghosting.
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        float tailX=x-dir*w*0.045f; // mulai tepat di ekor pesawat kecil
        if(contrail423)for(int lane=-1;lane<=1;lane+=2){
            for(int i=0;i<22;i++){
                float d0=i/22f, d1=(i+1)/22f;
                float x1=tailX-dir*w*0.34f*d0, x2=tailX-dir*w*0.34f*d1;
                float spread=w*0.006f+w*0.020f*d0; // melebar ke belakang
                float y1=y+lane*spread*0.5f+h*0.004f*d0;
                float y2=y+lane*(w*0.006f+w*0.020f*d1)*0.5f+h*0.004f*d1;
                float fade=(1f-d0)*(1f-d0);
                p.setStrokeWidth(Math.max(0.8f,w*(0.0022f+0.0045f*d0)));
                p.setColor(alpha(day?0xFFFFFFFF:0xFFC8DCFF,
                    (int)((day?88:48)*fade)));
                c.drawLine(x1,y1,x2,y2,p);
            }
        }
        // v3.6.1 contrail lebih halus: uap tengah sangat samar yang
        // bergeser tertiup angin (wind shear) di antara dua garis mesin.
        p.setStrokeWidth(Math.max(0.8f,w*0.0032f));
        if(contrail423)for(int i=0;i<18;i++){
            float d0=i/18f, d1=(i+1)/18f;
            float shear=windEast()*windFactor()*w*0.030f;
            p.setColor(alpha(day?0xFFFFFFFF:0xFFC8DCFF,
                (int)((day?34:20)*(1f-d0)*(1f-d0))));
            c.drawLine(tailX-dir*w*0.30f*d0+shear*d0*d0,
                y+h*0.005f*d0,
                tailX-dir*w*0.30f*d1+shear*d1*d1,
                y+h*0.005f*d1,p);
        }
        p.setStyle(Paint.Style.FILL);
        // v3.0.7: ikon pesawat banyak variasi mengikuti pesawat yang
        // lewat — jenis & warna ekor deterministik dari callsign live
        // (simulasi bergilir tiap lintasan): 0 jet narrowbody,
        // 1 widebody 4 mesin, 2 turboprop baling-baling, 3 pesawat
        // kecil baling-baling, 4 kargo berbonggol.
        String call0=planeSnapCall;
        int seed=sim?(int)passId
            :Math.floorMod(call0.hashCode(),100000);
        int type=kind423; // v4.0.23 jenis terdeteksi ADS-B
        float pw=w*(type==1||type==4||type==9?0.105f
                :type==5?0.095f:type==6?0.090f
                :type==7||type==11?0.085f:type==10?0.075f
                :type==2||type==3?0.060f:0.088f)
            *(0.82f+0.18f*LiveLogic.planeScaleForAltitude(altitude));
                drawPlaneFlat(c,x,y,pw*0.5f,dir,type,seed,day,nowMs);
        // v2.9.9: kode penerbangan kecil di belakang pesawat,
        // mengikuti callsign live OpenSky (simulasi: contoh tetap)
        String call=planeSnapCall; // v3.9.2 snapshot per lintasan
        // v3.8.5: kode penerbangan + nama hari libur Korea
        // huruf Korea (Hangul) di bawah asap belakang pesawat,
        // tepat di bawah kode penerbangan, keduanya mengikuti
        // jalannya pesawat. Berlaku semua hari libur nasional +
        // tradisional Korea. Ucapan tetap tampil walau callsign
        // live kosong. v3.8.6 koreksi Wahyu: nama PENDEK saja
        // (\ud06c\ub9ac\uc2a4\ub9c8\uc2a4\ub0a0, \uad11\ubcf5\uc808, \ucd94\uc11d, \uc124\ub0a0),
        // font + warna PUDAR disesuaikan tulisan penerbangan:
        // ukuran sama persis callsign, putih pudar alpha rendah,
        // tanpa kartu/inset apa pun.
        float fadeIn=(float)Math.min(1.0,Math.min(prog,1.0-prog)/0.08);
        if(fadeIn>0f){
            p.setTypeface(TF_MEDIUM423);
            p.setTextAlign(dir>0?Paint.Align.RIGHT:Paint.Align.LEFT);
            float lx=x-dir*(pw*0.58f+w*0.010f), ly=y-h*0.010f;
            if(!call.isEmpty()){
                p.setTextSize(w*0.017f); // v3.2.2 callsign diperkecil
                p.setColor(alpha(0xFF10202E,(int)((day?120:150)*fadeIn)));
                c.drawText(call,lx+1.5f,ly+1.5f,p); // bayangan tipis
                p.setColor(alpha(day?0xFFFFFFFF:0xFFDCE9FF,(int)(225*fadeIn)));
                c.drawText(call,lx,ly,p);
            }
            if("KR".equals(effCountry())
                    ||"JP".equals(effCountry())){
                String greet="JP".equals(effCountry())
                    ?LiveLogic.japaneseGreeting(holidayName())
                    :LiveLogic.koreanGreeting(holidayName());
                if(greet!=null){
                    // pudar, seukuran kode penerbangan persis
                    p.setTextSize(w*0.017f);
                    float gy=ly+h*0.021f; // di bawah kode penerbangan
                    p.setColor(alpha(0xFF10202E,
                        (int)((day?80:100)*fadeIn)));
                    c.drawText(greet,lx+1.5f,gy+1.5f,p);
                    p.setColor(alpha(day?0xFFFFFFFF:0xFFDCE9FF,
                        (int)(165*fadeIn)));
                    c.drawText(greet,lx,gy,p);
                }
            }
            p.setTextAlign(Paint.Align.LEFT);
        }
    }

    /** v4.0.25 Morning Calm Korea: kabut tipis berlapis
     *  feather (tanpa tepi kotak/pita keras) di kaki gunung
     *  + cahaya fajar lembut dari timur, digambar di
     *  BELAKANG apartemen/Namsan (tidak menutupi garis
     *  apartemen). Faktor kontinu LiveLogic dari alt
     *  matahari asli + awan ter-smoothing + angin asli/
     *  simulasi; cerah berkabut tipis hanya pagi, hilang
     *  halus menjelang alt +16 derajat. Drift sangat
     *  pelan mengikuti arah angin. */
    private float morningCalm425(int weatherCode){
        return (float)LiveLogic.morningCalmFactor(sunAA403[0],
            weatherCode,smoothCloudPct(),windKmh());
    }
    private void drawMorningCalm425(Canvas c,int w,int h,long nowMs,
                                    int weatherCode){
        float f=morningCalm425(weatherCode);
        if(f<=0.01f)return;
        // cahaya lembut fajar di timur (kanan), menyatu langit
        drawSoftGlow(c,w*0.86f,h*0.52f,w*0.55f,0xFFFFD9A8,0.20f*f);
        drawSoftGlow(c,w*0.72f,h*0.60f,w*0.42f,0xFFFFE7C4,0.14f*f);
        // tiga lapis kabut tipis kaki gunung, elips feather
        float drift=windEast()*(float)Math.sin(nowMs/90000.0)*w*0.012f;
        float[][] layers={{0.50f,0.615f,0.62f,0.030f,46f},
            {0.38f,0.665f,0.72f,0.036f,58f},
            {0.58f,0.715f,0.66f,0.032f,40f}};
        for(int i=0;i<layers.length;i++){
            float[] L=layers[i];
            float cx=(L[0]+(i-1)*0.03f)*w+drift*(1f+i*0.4f);
            c.save(); c.translate(cx,L[1]*h); c.scale(1f,L[3]/L[2]);
            p.setDither(true);
            gradCols3[0]=alpha(0xFFF6E9D8,(int)(L[4]*f));
            gradCols3[1]=alpha(0xFFF1E4D2,(int)(L[4]*0.45f*f));
            gradCols3[2]=alpha(0xFFF1E4D2,0);
            p.setShader(new RadialGradient(0,0,L[2]*w,
                gradCols3,GRAD_POS3,Shader.TileMode.CLAMP));
            c.drawCircle(0,0,L[2]*w,p);
            p.setShader(null); p.setDither(false); c.restore();
        }
    }
    /** Danau tenang Morning Calm: permukaan kaca gradasi
     *  lembut + kilau cahaya pagi memanjang horizontal +
     *  kabut tipis melayang di atas air. Di atas riak
     *  angin (meredam visualnya), di bawah dermaga/hari
     *  libur yang digambar sesudahnya. */
    private void drawMorningCalmLake425(Canvas c,int w,int h,
            long nowMs,int weatherCode){
        float f=morningCalm425(weatherCode);
        if(f<=0.01f)return;
        p.setDither(true);
        gradCols3[0]=alpha(0xFFFFE3BC,(int)(52*f));
        gradCols3[1]=alpha(0xFFF6E9D8,(int)(30*f));
        gradCols3[2]=alpha(0xFFF6E9D8,0);
        p.setShader(new LinearGradient(0,h*0.925f,0,h,
            gradCols3,GRAD_POS3,Shader.TileMode.CLAMP));
        c.drawRect(0,h*0.925f,w,h,p);
        p.setShader(null); p.setDither(false);
        // kilau memanjang tenang (bukan riak lingkaran)
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<14;i++){
            double ph=LiveLogic.hash01(425,i*17+5);
            float y=h*(0.938f+0.052f*(float)ph);
            float len=w*(0.05f+0.13f*(float)LiveLogic.hash01(425,i*31+2));
            float x=w*(0.08f+0.80f*(float)LiveLogic.hash01(425,i*13+7))
                +(float)Math.sin(nowMs/14000.0+i*1.9)*w*0.004f;
            p.setStrokeWidth(Math.max(0.8f,w*0.0016f));
            p.setColor(alpha(0xFFFFEBC8,
                (int)((26+40*ph)*f)));
            c.drawLine(x-len/2,y,x+len/2,y,p);
        }
        p.setStyle(Paint.Style.FILL);
        // kabut tipis di atas air, feather penuh
        float drift=windEast()*(float)Math.sin(nowMs/110000.0)*w*0.010f;
        c.save(); c.translate(w*0.55f+drift,h*0.945f);
        c.scale(1f,0.045f);
        p.setDither(true);
        gradCols3[0]=alpha(0xFFF8EDDC,(int)(64*f));
        gradCols3[1]=alpha(0xFFF8EDDC,(int)(28*f));
        gradCols3[2]=alpha(0xFFF8EDDC,0);
        p.setShader(new RadialGradient(0,0,w*0.62f,
            gradCols3,GRAD_POS3,Shader.TileMode.CLAMP));
        c.drawCircle(0,0,w*0.62f,p);
        p.setShader(null); p.setDither(false); c.restore();
    }

    /** v4.0.6 pesawat kedua: lebih jauh/kecil, fase lintasan
     *  digeser, heading/ketinggian asli pesawat terdekat kedua
     *  (simulasi: contoh berlawanan arah). Skala + ketinggian
     *  layar + contrail mengikuti altitude asli. Tanpa
     *  callsign besar, hanya siluet mungil + jejak samar. */
    private void drawSecondPlane406(Canvas c,int w,int h,long nowMs,
                                    boolean day,boolean sim){
        String call2=sim?LiveLogic.simCallsign440(effCountry(),1)
            :Weather.flight2Callsign(ctx);
        if(!sim&&(call2.isEmpty()||!Weather.flightFresh(ctx)
                ||!LiveLogic.callsignAllowed440(effCountry(),call2)))
            return;
        float heading=sim?270f:Weather.flight2Heading(ctx);
        float altitude=sim?11500f:Weather.flight2Altitude(ctx);
        double prog=LiveLogic.planePassProgress(nowMs+173000L,sim);
        if(prog<0)return;
        boolean east=heading>=0&&heading<=180;
        float dir=east?1f:-1f;
        float x=(float)(east?-0.10+1.20*prog:1.10-1.20*prog)*w;
        float altF=clamp01((altitude-2000f)/10000f);
        float y=h*(0.24f-0.11f*altF)-(float)prog*h*0.02f
            +(float)Math.sin(nowMs/11000.0*Math.PI*2)*h*0.0012f;
        float scale=LiveLogic.planeScaleForAltitude(altitude);
        float pw=w*0.052f*scale;
        // contrail samar sebanding ketinggian (tinggi = lebih
        // panjang tipis, rendah = hampir tidak ada)
        float contrail=clamp01((altitude-6000f)/6000f);
        if(contrail>0.05f){
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            for(int i=0;i<14;i++){
                float d0=i/14f, d1=(i+1)/14f;
                p.setStrokeWidth(Math.max(0.7f,w*0.0016f*(1f-d0)));
                p.setColor(alpha(day?0xFFFFFFFF:0xFFC8DCFF,
                    (int)((day?52:30)*contrail*(1f-d0)*(1f-d0))));
                c.drawLine(x-dir*pw*0.55f-dir*w*0.20f*d0,
                    y+h*0.003f*d0,
                    x-dir*pw*0.55f-dir*w*0.20f*d1,
                    y+h*0.003f*d1,p);
            }
            p.setStyle(Paint.Style.FILL);
        }
        int seed2=Math.floorMod(call2.hashCode(),100000);
        int kind2=sim?(seed2%2==0?LiveLogic.AC_WIDE:LiveLogic.AC_COMPACT)
            :LiveLogic.aircraftKind(call2,Weather.flight2Type(ctx),
                Weather.flight2Category(ctx),
                Weather.flight2Military(ctx),altitude);
        drawPlaneFlat(c,x,y,pw*0.5f,dir,kind2,seed2,day,nowMs);
    }


    /** v4.0.25 pesawat ketiga: terdekat ketiga ADS-B,
     *  jauh lebih kecil (0,034w) + lebih tinggi di layar +
     *  contrail lebih samar dari pesawat kedua, fase beda
     *  supaya tidak berbarengan. Simulasi contoh sendiri. */
    private void drawThirdPlane425(Canvas c,int w,int h,long nowMs,
                                    boolean day,boolean sim){
        String call3=sim?LiveLogic.simCallsign440(effCountry(),2)
            :Weather.flight3Callsign(ctx);
        if(!sim&&(call3.isEmpty()||!Weather.flightFresh(ctx)
                ||!LiveLogic.callsignAllowed440(effCountry(),call3)))
            return;
        float heading=sim?80f:Weather.flight3Heading(ctx);
        float altitude=sim?12200f:Weather.flight3Altitude(ctx);
        double prog=LiveLogic.planePassProgress(nowMs+341000L,sim);
        if(prog<0)return;
        boolean east=heading>=0&&heading<=180;
        float dir=east?1f:-1f;
        float x=(float)(east?-0.08+1.16*prog:1.08-1.16*prog)*w;
        float altF=clamp01((altitude-2000f)/10000f);
        float y=h*(0.19f-0.09f*altF)-(float)prog*h*0.015f
            +(float)Math.sin(nowMs/13000.0*Math.PI*2)*h*0.001f;
        float pw=w*0.034f*LiveLogic.planeScaleForAltitude(altitude);
        float contrail=clamp01((altitude-6000f)/6000f);
        if(contrail>0.05f){
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            for(int i=0;i<10;i++){
                float d0=i/10f, d1=(i+1)/10f;
                p.setStrokeWidth(Math.max(0.6f,w*0.0011f*(1f-d0)));
                p.setColor(alpha(day?0xFFFFFFFF:0xFFC8DCFF,
                    (int)((day?34:20)*contrail*(1f-d0)*(1f-d0))));
                c.drawLine(x-dir*pw*0.55f-dir*w*0.13f*d0,
                    y+h*0.002f*d0,
                    x-dir*pw*0.55f-dir*w*0.13f*d1,
                    y+h*0.002f*d1,p);
            }
            p.setStyle(Paint.Style.FILL);
        }
        int seed3=Math.floorMod(call3.hashCode(),100000);
        int kind3=sim?LiveLogic.AC_COMPACT
            :LiveLogic.aircraftKind(call3,Weather.flight3Type(ctx),
                Weather.flight3Category(ctx),
                Weather.flight3Military(ctx),altitude);
        drawPlaneFlat(c,x,y,pw*0.5f,dir,kind3,seed3,day,nowMs);
    }

    /** v4.0.23 siluet khusus vektor orisinal (bukan ikon
     *  internet, tanpa beban lisensi): ulang alik, drone
     *  militer, heli militer/sipil, kargo militer, jet tempur,
     *  satelit. Masing-masing bentuknya beda tegas. */
    private void drawAircraftSpecial423(Canvas c,float x,float y,
            float s,float dir,int type,int seed,boolean day,long nowMs){
        drawSoftGlow(c,x,y,s*1.15f,day?0xFFFFFFFF:0xFFBFD6F2,
            day?0.14f:0.20f);
        c.save(); c.translate(x,y); c.scale(dir,1f);
        c.rotate((float)Math.sin(nowMs/4200.0+seed)*0.8f);
        p.setStyle(Paint.Style.FILL);
        int grey=day?0xFF8FA3B5:0xFF6E8296, dark=0xFF2A3644;
        int olive=day?0xFF5A6B4A:0xFF46543C;
        if(type==LiveLogic.AC_SHUTTLE){
            // orbiter: sayap delta, hidung/perut hitam, OMS pods
            Path delta=new Path();
            delta.moveTo(s*0.15f,s*0.05f); delta.lineTo(-s*0.75f,s*0.62f);
            delta.lineTo(-s*1.0f,s*0.62f); delta.lineTo(-s*0.95f,s*0.05f);
            delta.close(); p.setColor(day?0xFFE8EEF4:0xFFB9C9DA);
            c.drawPath(delta,p);
            Path fin=new Path();
            fin.moveTo(-s*0.82f,-s*0.05f); fin.lineTo(-s*1.02f,-s*0.55f);
            fin.lineTo(-s*0.78f,-s*0.55f); fin.lineTo(-s*0.58f,-s*0.08f);
            fin.close(); p.setColor(0xFFD63A2F); c.drawPath(fin,p);
            Path body=new Path();
            body.moveTo(s*1.15f,s*0.02f);
            body.quadTo(s*1.0f,-s*0.24f,s*0.55f,-s*0.26f);
            body.lineTo(-s*0.85f,-s*0.20f);
            body.quadTo(-s*1.02f,-s*0.05f,-s*0.95f,s*0.14f);
            body.lineTo(s*0.55f,s*0.20f);
            body.quadTo(s*1.0f,s*0.18f,s*1.15f,s*0.02f);
            body.close();
            p.setShader(new LinearGradient(0,-s*0.3f,0,s*0.25f,
                0xFFFFFFFF,0xFFB9CFE4,Shader.TileMode.CLAMP));
            c.drawPath(body,p); p.setShader(null);
            p.setColor(dark); // hidung + perut hitam ubin panas
            Path nose=new Path();
            nose.moveTo(s*1.15f,s*0.02f);
            nose.quadTo(s*1.02f,-s*0.18f,s*0.82f,-s*0.22f);
            nose.lineTo(s*0.82f,s*0.16f);
            nose.quadTo(s*1.02f,s*0.16f,s*1.15f,s*0.02f);
            nose.close(); c.drawPath(nose,p);
            c.drawRect(-s*0.9f,s*0.12f,s*0.6f,s*0.20f,p);
            p.setColor(grey); // OMS pods + mesin utama
            c.drawOval(new RectF(-s*1.02f,-s*0.34f,-s*0.62f,-s*0.12f),p);
            p.setColor(dark);
            c.drawCircle(-s*1.0f,s*0.02f,s*0.09f,p);
            p.setColor(0xFF12384A); // jendela kokpit
            c.drawCircle(s*0.72f,-s*0.12f,s*0.045f,p);
            c.drawCircle(s*0.60f,-s*0.13f,s*0.04f,p);
            p.setColor(0xFF1F6FD6); c.drawRect(-s*0.2f,-s*0.16f,s*0.25f,-s*0.09f,p);
        }else if(type==LiveLogic.AC_MIL_DRONE){
            // MQ-9: sayap lurus panjang, ekor V terbalik,
            // baling-baling belakang, bola sensor dagu
            p.setColor(grey);
            Path wing=new Path();
            wing.moveTo(s*0.05f,s*0.02f); wing.lineTo(-s*0.18f,s*0.78f);
            wing.lineTo(-s*0.34f,s*0.78f); wing.lineTo(-s*0.28f,s*0.04f);
            wing.close(); c.drawPath(wing,p);
            Path wing2=new Path();
            wing2.moveTo(s*0.05f,-s*0.06f); wing2.lineTo(-s*0.20f,-s*0.62f);
            wing2.lineTo(-s*0.34f,-s*0.62f); wing2.lineTo(-s*0.28f,-s*0.04f);
            wing2.close(); p.setColor(alpha(grey,220)); c.drawPath(wing2,p);
            p.setColor(grey); // ekor V
            Path v1=new Path();
            v1.moveTo(-s*0.85f,0f); v1.lineTo(-s*1.15f,-s*0.42f);
            v1.lineTo(-s*1.02f,-s*0.46f); v1.lineTo(-s*0.72f,-s*0.05f);
            v1.close(); c.drawPath(v1,p);
            Path v2=new Path();
            v2.moveTo(-s*0.85f,s*0.05f); v2.lineTo(-s*1.12f,s*0.40f);
            v2.lineTo(-s*0.98f,s*0.44f); v2.lineTo(-s*0.72f,s*0.08f);
            v2.close(); c.drawPath(v2,p);
            Path body=new Path();
            body.moveTo(s*1.05f,s*0.02f);
            body.quadTo(s*0.95f,-s*0.20f,s*0.55f,-s*0.20f);
            body.quadTo(s*0.35f,-s*0.34f,s*0.05f,-s*0.26f); // kubah satcom
            body.lineTo(-s*0.85f,-s*0.10f);
            body.quadTo(-s*0.98f,0f,-s*0.85f,s*0.10f);
            body.lineTo(s*0.55f,s*0.16f);
            body.quadTo(s*0.95f,s*0.14f,s*1.05f,s*0.02f);
            body.close();
            p.setShader(new LinearGradient(0,-s*0.3f,0,s*0.2f,
                day?0xFFB9C9DA:0xFF8FA3B5,grey,Shader.TileMode.CLAMP));
            c.drawPath(body,p); p.setShader(null);
            p.setColor(dark); // bola sensor
            c.drawCircle(s*0.72f,s*0.20f,s*0.11f,p);
            p.setColor(0xFF9FE8F2); c.drawCircle(s*0.76f,s*0.17f,s*0.04f,p);
            double ang=nowMs/24.0; // prop belakang berputar
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.2f,s*0.04f));
            p.setColor(alpha(dark,200));
            c.drawLine(-s*1.02f,0f,-s*1.02f+(float)Math.sin(ang)*s*0.05f,
                -(float)Math.cos(ang)*s*0.42f,p);
            c.drawLine(-s*1.02f,0f,-s*1.02f-(float)Math.sin(ang)*s*0.05f,
                (float)Math.cos(ang)*s*0.42f,p);
            p.setStyle(Paint.Style.FILL);
            if(!day&&Math.sin(nowMs/700.0)>0.6){
                p.setColor(0xFFFF4A3C);
                c.drawCircle(-s*0.3f,s*0.76f,Math.max(1.5f,s*0.05f),p); }
        }else if(type==LiveLogic.AC_MIL_HELI||type==LiveLogic.AC_HELI){
            boolean mil=type==LiveLogic.AC_MIL_HELI;
            int hull=mil?olive:(day?0xFF2E7E8C:0xFF2E5E74);
            p.setColor(hull); // boom + fin
            Path boom=new Path();
            boom.moveTo(-s*0.45f,-s*0.12f); boom.lineTo(-s*1.65f,-s*0.36f);
            boom.lineTo(-s*1.65f,-s*0.14f); boom.lineTo(-s*0.45f,s*0.16f);
            boom.close(); c.drawPath(boom,p);
            Path fin=new Path();
            fin.moveTo(-s*1.68f,-s*0.34f); fin.lineTo(-s*1.88f,-s*0.78f);
            fin.lineTo(-s*1.52f,-s*0.76f); fin.lineTo(-s*1.48f,-s*0.30f);
            fin.close(); c.drawPath(fin,p);
            double ta=nowMs/20.0; // rotor ekor
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.2f,s*0.05f));
            p.setColor(alpha(dark,210));
            c.drawLine(-s*1.70f,-s*0.52f,
                -s*1.70f+(float)Math.cos(ta)*s*0.30f,
                -s*0.52f+(float)Math.sin(ta)*s*0.30f,p);
            c.drawLine(-s*1.70f,-s*0.52f,
                -s*1.70f-(float)Math.cos(ta)*s*0.30f,
                -s*0.52f-(float)Math.sin(ta)*s*0.30f,p);
            p.setStyle(Paint.Style.FILL);
            Path cab=new Path(); // kabin angular militer
            cab.moveTo(s*1.0f,s*0.10f);
            cab.lineTo(s*0.82f,-s*0.42f); cab.lineTo(s*0.25f,-s*0.58f);
            cab.lineTo(-s*0.55f,-s*0.50f); cab.lineTo(-s*0.78f,-s*0.05f);
            cab.lineTo(-s*0.55f,s*0.38f); cab.lineTo(s*0.55f,s*0.44f);
            cab.close();
            p.setShader(new LinearGradient(0,-s*0.6f,0,s*0.5f,
                mil?0xFF72855E:0xFF37B8A8,hull,Shader.TileMode.CLAMP));
            c.drawPath(cab,p); p.setShader(null);
            p.setColor(alpha(day?0xFFBFE8F2:0xFFFFD98A,245)); // kaca
            Path glass=new Path();
            glass.moveTo(s*0.92f,s*0.02f); glass.lineTo(s*0.76f,-s*0.38f);
            glass.lineTo(s*0.32f,-s*0.50f); glass.lineTo(s*0.30f,s*0.02f);
            glass.close(); c.drawPath(glass,p);
            c.drawRoundRect(new RectF(-s*0.30f,-s*0.44f,s*0.12f,-s*0.04f),
                s*0.07f,s*0.07f,p);
            if(mil){ // sayap stub + sensor hidung + roda
                p.setColor(olive);
                Path stub=new Path();
                stub.moveTo(s*0.05f,s*0.22f); stub.lineTo(-s*0.35f,s*0.52f);
                stub.lineTo(-s*0.52f,s*0.50f); stub.lineTo(-s*0.25f,s*0.20f);
                stub.close(); c.drawPath(stub,p);
                p.setColor(dark);
                c.drawCircle(s*0.95f,s*0.28f,s*0.11f,p);
                c.drawCircle(s*0.45f,s*0.58f,s*0.11f,p);
                c.drawCircle(-s*0.55f,s*0.52f,s*0.09f,p);
                p.setColor(alpha(0xFFFFFFFF,200));
                c.drawCircle(-s*0.05f,-s*0.18f,s*0.07f,p); // roundel samar
            }else{
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(1.4f,s*0.07f));
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(dark);
                c.drawLine(-s*0.45f,s*0.70f,s*0.65f,s*0.70f,p);
                c.drawLine(-s*0.28f,s*0.42f,-s*0.36f,s*0.70f,p);
                c.drawLine(s*0.42f,s*0.44f,s*0.50f,s*0.70f,p);
                p.setStyle(Paint.Style.FILL);
            }
            p.setStyle(Paint.Style.STROKE); // rotor utama
            p.setStrokeWidth(Math.max(1.4f,s*0.06f));
            p.setColor(dark);
            c.drawLine(-s*0.02f,-s*0.56f,-s*0.02f,-s*0.84f,p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(dark,65));
            c.drawOval(new RectF(-s*1.85f,-s*0.94f,s*1.85f,-s*0.76f),p);
            double ra=nowMs/28.0;
            p.setStyle(Paint.Style.STROKE);
            p.setColor(alpha(dark,195));
            float rx=(float)Math.cos(ra)*s*1.85f;
            float ry=(float)Math.sin(ra)*s*0.09f;
            c.drawLine(-s*0.02f-rx,-s*0.85f-ry,-s*0.02f+rx,-s*0.85f+ry,p);
            p.setStyle(Paint.Style.FILL);
            if(!day&&Math.sin(nowMs/800.0)>0.6){
                p.setColor(0xFFFF4A3C);
                c.drawCircle(-s*1.72f,-s*0.78f,Math.max(1.5f,s*0.06f),p); }
        }else if(type==LiveLogic.AC_MIL_CARGO){
            // C-17/C-130: sayap tinggi, ekor T, badan gemuk abu
            p.setColor(grey);
            Path fin=new Path();
            fin.moveTo(-s*0.82f,-s*0.18f); fin.lineTo(-s*1.0f,-s*0.72f);
            fin.lineTo(-s*0.74f,-s*0.72f); fin.lineTo(-s*0.52f,-s*0.20f);
            fin.close(); c.drawPath(fin,p);
            c.drawRect(-s*1.12f,-s*0.80f,-s*0.62f,-s*0.68f,p); // T-tail
            Path body=new Path();
            body.moveTo(s*1.08f,s*0.05f);
            body.quadTo(s*0.95f,-s*0.30f,s*0.45f,-s*0.34f);
            body.lineTo(-s*0.65f,-s*0.28f);
            body.quadTo(-s*0.95f,-s*0.18f,-s*0.92f,s*0.10f);
            body.quadTo(-s*0.55f,s*0.32f,s*0.25f,s*0.32f);
            body.quadTo(s*0.9f,s*0.30f,s*1.08f,s*0.05f);
            body.close();
            p.setShader(new LinearGradient(0,-s*0.35f,0,s*0.35f,
                day?0xFFB9C9DA:0xFF8FA3B5,grey,Shader.TileMode.CLAMP));
            c.drawPath(body,p); p.setShader(null);
            Path wing=new Path(); // sayap tinggi menyapu
            wing.moveTo(s*0.25f,-s*0.28f); wing.lineTo(-s*0.30f,s*0.38f);
            wing.lineTo(-s*0.50f,s*0.38f); wing.lineTo(-s*0.15f,-s*0.26f);
            wing.close(); p.setColor(alpha(grey,245)); c.drawPath(wing,p);
            p.setColor(dark);
            for(int i=0;i<2;i++){ float ex=-s*(0.02f+i*0.24f),
                    ey=s*(0.10f+i*0.13f);
                c.drawRoundRect(new RectF(ex-s*0.15f,ey-s*0.08f,
                    ex+s*0.13f,ey+s*0.09f),s*0.07f,s*0.07f,p); }
            p.setColor(alpha(0xFF12384A,245));
            c.drawCircle(s*0.82f,-s*0.16f,s*0.045f,p);
            c.drawCircle(s*0.68f,-s*0.18f,s*0.04f,p);
            p.setColor(alpha(0xFFFFFFFF,190));
            c.drawCircle(-s*0.25f,-s*0.05f,s*0.08f,p);
        }else if(type==LiveLogic.AC_FIGHTER){
            // jet tempur: delta, kanopi gelembung, ekor ganda
            p.setColor(grey);
            Path delta=new Path();
            delta.moveTo(s*0.25f,s*0.05f); delta.lineTo(-s*0.55f,s*0.58f);
            delta.lineTo(-s*0.92f,s*0.58f); delta.lineTo(-s*0.85f,s*0.05f);
            delta.close(); c.drawPath(delta,p);
            for(int i=0;i<2;i++){ Path fin=new Path();
                float fx=-s*(0.68f+i*0.18f);
                fin.moveTo(fx,-s*0.08f); fin.lineTo(fx-s*0.16f,-s*0.52f);
                fin.lineTo(fx+s*0.10f,-s*0.52f); fin.lineTo(fx+s*0.18f,-s*0.08f);
                fin.close(); p.setColor(alpha(grey,235)); c.drawPath(fin,p); }
            Path body=new Path();
            body.moveTo(s*1.25f,s*0.02f);
            body.quadTo(s*0.85f,-s*0.16f,s*0.35f,-s*0.18f);
            body.lineTo(-s*0.88f,-s*0.12f);
            body.lineTo(-s*0.92f,s*0.14f); body.lineTo(s*0.45f,s*0.18f);
            body.quadTo(s*0.95f,s*0.14f,s*1.25f,s*0.02f);
            body.close();
            p.setShader(new LinearGradient(0,-s*0.2f,0,s*0.2f,
                day?0xFFC9D8E6:0xFF93A9BC,grey,Shader.TileMode.CLAMP));
            c.drawPath(body,p); p.setShader(null);
            p.setColor(alpha(0xFF7FC4E8,245)); // kanopi
            c.drawOval(new RectF(s*0.30f,-s*0.34f,s*0.78f,-s*0.10f),p);
            p.setColor(dark); c.drawCircle(-s*0.94f,s*0.02f,s*0.08f,p);
            if(!day){ p.setColor(alpha(0xFFFF9A4D,220));
                c.drawCircle(-s*1.04f,s*0.02f,s*0.06f,p); }
        }else if(type==LiveLogic.AC_SATELLITE){
            drawSatellite423(c,s,day,nowMs,LiveLogic.SAT_ISS);
        }
        c.restore();
    }
    /** v4.0.23 satelit dibedakan bentuknya: ISS truss +
     *  4 pasang panel, Tiangong modul T + panel miring,
     *  Hubble tabung + 2 panel + pintu aperture, Starlink
     *  panel datar berderet, cuaca polar dish besar, GPS
     *  panel + antena. Live: ISS/Tiangong/Hubble asli. */
    private void drawSatellite423(Canvas c,float s,boolean day,
            long nowMs,int kind){
        p.setStyle(Paint.Style.FILL);
        int panel=day?0xFF2A5FA8:0xFF3A74C4;
        if(kind==LiveLogic.SAT_STARLINK){
            // deretan panel datar kecil berjejer (train)
            for(int i=0;i<6;i++){
                float cx=-s*1.5f+i*s*0.6f, cy=(i%2)*s*0.10f;
                p.setColor(panel);
                c.drawRoundRect(new RectF(cx-s*0.22f,cy-s*0.30f,
                    cx+s*0.22f,cy+s*0.05f),s*0.04f,s*0.04f,p);
                p.setColor(0xFFE8EEF4);
                c.drawRect(cx-s*0.22f,cy+s*0.05f,cx+s*0.22f,cy+s*0.13f,p);
            }
            return;
        }
        if(kind==LiveLogic.SAT_HUBBLE){
            for(int side=-1;side<=1;side+=2){ // 2 panel saja
                float x0=side<0?-s*1.35f:s*0.55f;
                p.setColor(panel);
                c.drawRoundRect(new RectF(x0,-s*0.34f,x0+s*0.80f,s*0.34f),
                    s*0.05f,s*0.05f,p);
            }
            p.setColor(0xFFD8C27A); // tabung emas-perak
            c.drawRoundRect(new RectF(-s*0.55f,-s*0.30f,s*0.55f,s*0.30f),
                s*0.28f,s*0.28f,p);
            p.setColor(0xFF2A3644); // aperture gelap
            c.drawOval(new RectF(s*0.38f,-s*0.22f,s*0.62f,s*0.22f),p);
            p.setColor(0xFF8FA3B5);
            c.drawRect(-s*0.55f,-s*0.08f,s*0.38f,s*0.08f,p);
            return;
        }
        if(kind==LiveLogic.SAT_TIANGONG){
            for(int side=-1;side<=1;side+=2){ // panel miring T
                c.save(); c.rotate(side*18f);
                float x0=side<0?-s*1.45f:s*0.45f;
                p.setColor(panel);
                c.drawRoundRect(new RectF(x0,-s*0.30f,x0+s*1.0f,s*0.30f),
                    s*0.05f,s*0.05f,p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(0.8f,s*0.03f));
                p.setColor(alpha(0xFFBFE0FF,200));
                for(int i=1;i<4;i++)c.drawLine(x0+s*i/4f,-s*0.30f,
                    x0+s*i/4f,s*0.30f,p);
                p.setStyle(Paint.Style.FILL); c.restore();
            }
            p.setColor(0xFFE8EEF4); // modul inti + cabang T
            c.drawRoundRect(new RectF(-s*0.18f,-s*0.55f,s*0.18f,s*0.55f),
                s*0.14f,s*0.14f,p);
            c.drawRoundRect(new RectF(-s*0.55f,-s*0.18f,s*0.55f,s*0.18f),
                s*0.14f,s*0.14f,p);
            p.setColor(0xFFD63A2F);
            c.drawRect(-s*0.18f,-s*0.12f,s*0.18f,s*0.12f,p);
            return;
        }
        if(kind==LiveLogic.SAT_WEATHER||kind==LiveLogic.SAT_GPS){
            for(int side=-1;side<=1;side+=2){
                float x0=side<0?-s*1.30f:s*0.40f;
                p.setColor(panel);
                c.drawRoundRect(new RectF(x0,-s*0.28f,x0+s*0.90f,s*0.28f),
                    s*0.05f,s*0.05f,p);
            }
            p.setColor(0xFFC9A44A); // badan kotak emas
            c.drawRoundRect(new RectF(-s*0.40f,-s*0.34f,s*0.40f,s*0.34f),
                s*0.08f,s*0.08f,p);
            if(kind==LiveLogic.SAT_WEATHER){
                p.setColor(0xFFE8EEF4); // dish cuaca besar
                c.drawOval(new RectF(-s*0.30f,s*0.30f,s*0.30f,s*0.72f),p);
                p.setColor(0xFF2A3644);
                c.drawCircle(0f,s*0.48f,s*0.07f,p);
            }else{
                p.setStyle(Paint.Style.STROKE); // antena GPS
                p.setStrokeWidth(Math.max(1f,s*0.05f));
                p.setColor(0xFFE8EEF4);
                c.drawLine(0f,s*0.34f,0f,s*0.75f,p);
                c.drawLine(-s*0.25f,s*0.62f,s*0.25f,s*0.62f,p);
                p.setStyle(Paint.Style.FILL);
            }
            return;
        }
        // ISS: truss panjang + panel surya kiri-kanan bergrid
        for(int side=-1;side<=1;side+=2){
            float x0=side<0?-s*1.55f:s*0.45f;
            p.setColor(panel);
            c.drawRoundRect(new RectF(x0,-s*0.42f,x0+s*1.10f,s*0.42f),
                s*0.05f,s*0.05f,p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(0.8f,s*0.03f));
            p.setColor(alpha(0xFFBFE0FF,200));
            for(int i=1;i<4;i++)c.drawLine(x0+s*1.10f*i/4f,-s*0.42f,
                x0+s*1.10f*i/4f,s*0.42f,p);
            c.drawLine(x0,0f,x0+s*1.10f,0f,p);
            p.setStyle(Paint.Style.FILL);
        }
        p.setColor(0xFFD8C27A); c.drawRect(-s*0.48f,-s*0.07f,s*0.48f,s*0.07f,p);
        p.setColor(day?0xFFFFFFFF:0xFFE8EEF4);
        c.drawRoundRect(new RectF(-s*0.42f,-s*0.20f,s*0.42f,s*0.20f),
            s*0.16f,s*0.16f,p);
        p.setColor(0xFFC9A44A);
        c.drawRoundRect(new RectF(-s*0.16f,-s*0.30f,s*0.16f,s*0.30f),
            s*0.08f,s*0.08f,p);
        p.setColor(0xFF8FA3B5);
        c.drawOval(new RectF(s*0.30f,s*0.18f,s*0.62f,s*0.46f),p);
        if(Math.sin(nowMs/900.0)>0.55){
            p.setColor(0xFFFFFFFF);
            c.drawCircle(0f,-s*0.34f,Math.max(1.5f,s*0.06f),p); }
    }
    /** v3.4.9 pesawat flat Sailfish sangat bagus tidak realistis tapi
     *  nyambung: badan gradasi, sayap jauh/dekat menyapu, ekor aksen,
     *  jendela, garis perut, mesin, kokpit, pendaran lembut. */
    private void drawPlaneFlat(Canvas c,float x,float y,float s,float dir,
            int type,int seed,boolean day,long nowMs){
        int[] tails={0xFFD63A2F,0xFF1F6FD6,0xFF0E9A8B,0xFFF28C28,0xFF7A4FD0};
        int tail=tails[Math.floorMod(seed,tails.length)];
        int bodyTop=day?0xFFFFFFFF:0xFFD7E4F4;
        int bodyBot=day?0xFFB9CFE4:0xFF7E97B8;
        float pitch=(float)Math.sin(nowMs/4200.0)*0.9f
            +gustNoise(nowMs,seed)*0.35f; // goyang hembusan sangat halus
        float bob=(float)Math.sin(nowMs/3100.0+seed)*s*0.05f;
        if(type>=5){ drawAircraftSpecial423(c,x,y+bob,s,dir,type,
                seed,day,nowMs); return; } // v4.0.23
        drawSoftGlow(c,x,y+bob,s*1.15f,day?0xFFFFFFFF:0xFFBFD6F2,
            day?0.16f:0.22f);
        c.save(); c.translate(x,y+bob);
        // v4.0.23 proporsi beda nyata: compact pendek-gemuk,
        // widebody panjang-besar, cargo berbonggol tanpa jendela
        float sx=type==0?0.84f:type==1?1.14f:type==4?1.08f:0.92f;
        float sy=type==0?1.14f:type==1?1.10f:type==4?1.16f:1f;
        c.scale(dir*sx,sy); c.rotate(pitch);
        p.setStyle(Paint.Style.FILL);
        // sayap jauh (di belakang badan, lebih gelap)
        Path far=new Path();
        far.moveTo(s*0.10f,-s*0.10f); far.lineTo(-s*0.30f,-s*0.52f);
        far.lineTo(-s*0.46f,-s*0.52f); far.lineTo(-s*0.24f,-s*0.08f);
        far.close(); p.setColor(alpha(bodyBot,235)); c.drawPath(far,p);
        // ekor tegak aksen warna + logo titik Sailfish
        Path fin=new Path();
        fin.moveTo(-s*0.80f,-s*0.08f);
        fin.quadTo(-s*1.02f,-s*0.48f,-s*0.96f,-s*0.58f);
        fin.lineTo(-s*0.70f,-s*0.58f);
        fin.quadTo(-s*0.60f,-s*0.30f,-s*0.50f,-s*0.10f);
        fin.close(); p.setColor(tail); c.drawPath(fin,p);
        p.setColor(alpha(0xFFFFFFFF,235));
        c.drawCircle(-s*0.80f,-s*0.40f,s*0.075f,p);
        // ekor mendatar
        Path stab=new Path();
        stab.moveTo(-s*0.78f,s*0.00f); stab.lineTo(-s*1.04f,s*0.30f);
        stab.lineTo(-s*0.84f,s*0.32f); stab.lineTo(-s*0.58f,s*0.08f);
        stab.close(); p.setColor(alpha(bodyBot,245)); c.drawPath(stab,p);
        // badan gradasi membulat
        Path fus=new Path();
        fus.moveTo(s*1.14f,s*0.01f);
        fus.quadTo(s*0.98f,-s*0.22f,s*0.48f,-s*0.23f);
        if(type==4)fus.quadTo(s*0.34f,-s*0.44f,s*0.02f,-s*0.37f);
        fus.lineTo(-s*0.68f,-s*0.18f);
        fus.quadTo(-s*0.98f,-s*0.12f,-s*0.96f,s*0.03f);
        fus.quadTo(-s*0.62f,s*0.22f,s*0.12f,s*0.23f);
        fus.quadTo(s*0.84f,s*0.22f,s*1.14f,s*0.01f);
        fus.close();
        p.setShader(new LinearGradient(0,-s*0.3f,0,s*0.28f,
            bodyTop,bodyBot,Shader.TileMode.CLAMP));
        c.drawPath(fus,p); p.setShader(null);
        // v4.0.23 garis tepi halus agar siluet terbaca di langit
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(0.9f,s*0.022f));
        p.setColor(alpha(day?0xFF46657F:0xFF2A4058,170));
        c.drawPath(fus,p); p.setStyle(Paint.Style.FILL);
        if(type==4){ // pintu kargo samping + garis muatan
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(0.9f,s*0.025f));
            p.setColor(alpha(0xFF46657F,200));
            c.drawRoundRect(new RectF(-s*0.55f,-s*0.20f,
                s*0.45f,s*0.14f),s*0.05f,s*0.05f,p);
            c.drawLine(-s*0.55f,-s*0.03f,s*0.45f,-s*0.03f,p);
            p.setStyle(Paint.Style.FILL);
        }
        // garis aksen perut mengikuti warna ekor
        p.setColor(alpha(tail,235));
        Path belly=new Path();
        belly.moveTo(-s*0.70f,s*0.10f);
        belly.quadTo(s*0.10f,s*0.20f,s*0.78f,s*0.13f);
        belly.lineTo(s*0.70f,s*0.20f);
        belly.quadTo(s*0.05f,s*0.26f,-s*0.62f,s*0.18f);
        belly.close(); c.drawPath(belly,p);
        // kokpit + jendela penumpang (malam menyala hangat)
        p.setColor(alpha(day?0xFF2E4A66:0xFFFFD98A,245));
        Path cock=new Path();
        cock.moveTo(s*1.02f,-s*0.06f);
        cock.quadTo(s*0.92f,-s*0.17f,s*0.76f,-s*0.18f);
        cock.lineTo(s*0.78f,-s*0.05f); cock.close(); c.drawPath(cock,p);
        int winN=type==4?0:type==1?13:type==2||type==3?4:8; // cargo tanpa jendela penumpang
        for(int i=0;i<winN;i++)
            c.drawCircle(s*(0.60f-i*(1.05f/Math.max(1,winN))),-s*0.08f,
                Math.max(1.1f,s*0.030f),p);
        // sayap dekat menyapu + winglet aksen
        Path wing=new Path();
        wing.moveTo(s*0.22f,s*0.08f);
        wing.quadTo(-s*0.10f,s*0.42f,-s*0.36f,s*0.66f);
        wing.lineTo(-s*0.54f,s*0.66f);
        wing.quadTo(-s*0.30f,s*0.34f,-s*0.20f,s*0.12f);
        wing.close();
        p.setShader(new LinearGradient(0,0,0,s*0.7f,
            bodyTop,bodyBot,Shader.TileMode.CLAMP));
        c.drawPath(wing,p); p.setShader(null);
        p.setColor(tail);
        Path wl=new Path();
        wl.moveTo(-s*0.36f,s*0.66f); wl.lineTo(-s*0.30f,s*0.50f);
        wl.lineTo(-s*0.44f,s*0.50f); wl.lineTo(-s*0.54f,s*0.66f);
        wl.close(); c.drawPath(wl,p);
        if(type==2||type==3){ // baling-baling kabur gerak
            float bx=type==3?s*1.18f:s*0.02f, by=type==3?0f:s*0.36f;
            p.setColor(alpha(0xFF2A3644,120));
            c.drawOval(new RectF(bx-s*0.05f,by-s*0.46f,
                                 bx+s*0.05f,by+s*0.46f),p);
            double ang=nowMs/28.0;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.2f,s*0.035f));
            p.setColor(alpha(0xFF2A3644,210));
            c.drawLine(bx,by,bx+(float)Math.sin(ang)*s*0.04f,
                       by-(float)Math.cos(ang)*s*0.44f,p);
            c.drawLine(bx,by,bx-(float)Math.sin(ang)*s*0.04f,
                       by+(float)Math.cos(ang)*s*0.44f,p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(tail);
            c.drawCircle(bx,by,Math.max(1.5f,s*0.06f),p);
        }else{ // mesin di bawah sayap
            int engines=(type==1||type==4)?2:1;
            for(int i=0;i<engines;i++){
                float ex=-s*(0.02f+i*0.26f), ey=s*(0.36f+i*0.15f);
                p.setShader(new LinearGradient(0,ey-s*0.1f,0,ey+s*0.12f,
                    bodyTop,bodyBot,Shader.TileMode.CLAMP));
                c.drawRoundRect(new RectF(ex-s*0.16f,ey-s*0.09f,
                    ex+s*0.14f,ey+s*0.10f),s*0.08f,s*0.08f,p);
                p.setShader(null);
                p.setColor(alpha(0xFF2A3644,255));
                c.drawCircle(ex+s*0.14f,ey,Math.max(1.2f,s*0.05f),p);
                p.setColor(alpha(tail,200));
                c.drawRect(ex-s*0.16f,ey+s*0.05f,ex+s*0.10f,ey+s*0.09f,p);
            }
        }
        // detail halus: pintu, garis panel sayap, pylon mesin
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(0.8f,s*0.018f));
        p.setColor(alpha(0xFF5A7A96,150));
        c.drawRoundRect(new RectF(s*0.66f,-s*0.16f,s*0.76f,s*0.12f),
            s*0.04f,s*0.04f,p);
        c.drawRoundRect(new RectF(-s*0.62f,-s*0.14f,-s*0.52f,s*0.12f),
            s*0.04f,s*0.04f,p);
        c.drawLine(-s*0.08f,s*0.20f,-s*0.42f,s*0.60f,p);
        c.drawLine(s*0.08f,s*0.16f,-s*0.28f,s*0.58f,p);
        // v4.0.28 ikon bergerak: punuk antena satelit,
        // APU ekor, garis flex sayap
        p.setColor(alpha(bodyBot,240));
        tmpRect.set(s*0.18f,-s*0.34f,s*0.52f,-s*0.20f);
        c.drawOval(tmpRect,p);
        p.setColor(alpha(0xFF2A3644,220));
        c.drawCircle(-s*0.94f,s*0.02f,Math.max(1.1f,s*0.035f),p);
        p.setStyle(Paint.Style.FILL);
        if(!day){ // lampu navigasi + strobe + beacon
            p.setColor(0xFFFF4A3C);
            c.drawCircle(-s*0.45f,s*0.64f,Math.max(1.6f,s*0.05f),p);
            if(Math.sin(nowMs/650.0)>0.88){
                p.setColor(0xFFFFFFFF);
                c.drawCircle(-s*0.97f,-s*0.02f,Math.max(1.8f,s*0.06f),p);
            }
            if(Math.sin(nowMs/1100.0)>0.55){
                p.setColor(alpha(0xFFFF4A3C,225));
                c.drawCircle(0f,-s*0.26f,Math.max(1.6f,s*0.05f),p);
            }
        }
        c.restore();
    }

    /** v4.0.25 heli sesekali (roket ilustrasi dibuang,
     *  diganti Starlink train data asli di lapisan langit).
     *  Simulasi chip 3 = train simulasi + heli bergantian. */
    private void drawSkyVehicles(Canvas c,int w,int h,long nowMs,
                                 boolean day,int weatherCode,String key){
        if(simPlane==2)return;
        boolean storm=weatherCode>=95||weatherCode==65
            ||weatherCode==67||weatherCode==82;
        boolean sim=simPlane==3;
        if(storm&&!sim)return;
        double heliP=LiveLogic.heliProgress(nowMs,sim);
        boolean flip=LiveLogic.skyVehicleFlip(nowMs,sim);
        if(heliP>=0&&(sim||weatherCode<51))
            drawHelicopter(c,w,h,nowMs,heliP,flip,day);
    }
    /** v4.0.25 Starlink train: deret titik terang berurutan
     *  mengikuti alt/az asli tiap satelit satu peluncuran
     *  (TLE CelesTrak, propagasi Kepler LiveLogic), label
     *  kecil "Starlink" sekali. Hanya malam/senja cukup
     *  gelap + awan <=55% + tanpa hujan/badai; data >36 jam
     *  atau train di bawah cakrawala = tidak digambar
     *  (bukan karangan). Chip simulasi 3 menampilkan train
     *  contoh melintas agar bisa dinilai di panel. */
    private void drawStarlinkTrain425(Canvas c,int w,int h,long nowMs,
            float nightF,int weatherCode){
        if(simPlane==2)return;
        boolean sim=simPlane==3;
        if(!sim&&(nightF<0.35f||weatherCode>=45||effCloud()>55))
            return;
        p.setStyle(Paint.Style.FILL);
        float labelX=-1,labelY=-1;
        if(sim){
            double prog=LiveLogic.starlinkSimProgress(nowMs,true);
            if(prog<0)return;
            boolean flip=LiveLogic.skyVehicleFlip(nowMs,true);
            float dir=flip?-1f:1f;
            float cx=(float)(flip?1.05-1.10*prog:-0.05+1.10*prog)*w;
            float cy=h*(0.30f-0.10f*(float)prog);
            for(int i=0;i<16;i++){
                float x=cx-dir*i*w*0.016f;
                float y=cy+i*h*0.0045f;
                if(x<-w*0.02f||x>w*1.02f)continue;
                float tw=0.75f+0.25f*(float)Math.sin(nowMs/700.0+i*1.3);
                drawSoftGlow(c,x,y,w*0.010f,0xFFDCE9FF,0.35f*tw);
                p.setColor(alpha(0xFFFFFFFF,(int)(235*tw)));
                c.drawCircle(x,y,Math.max(1.4f,w*0.0022f),p);
                if(i==0){labelX=x;labelY=y;}
            }
        }else{
            java.util.List<double[]> pts=Weather.starlinkTrainAltAz(
                ctx,frameAzLat,frameAzLon,System.currentTimeMillis());
            if(pts.size()<3)return; // train belum/lewat cakrawala
            float[] pp=new float[2];
            for(int i=0;i<pts.size();i++){
                altAzPos(pts.get(i),w,h,pp);
                float x=pp[0],y=pp[1];
                if(x<-w*0.02f||x>w*1.02f||y<0||y>h*0.72f)continue;
                float tw=0.80f+0.20f*(float)Math.sin(nowMs/800.0+i*1.7);
                drawSoftGlow(c,x,y,w*0.010f,0xFFDCE9FF,
                    0.38f*tw*nightF);
                p.setColor(alpha(0xFFFFFFFF,
                    (int)(240*tw*Math.min(1f,nightF+0.25f))));
                c.drawCircle(x,y,Math.max(1.4f,w*0.0022f),p);
                if(labelX<0){labelX=x;labelY=y;}
            }
            if(labelX<0)return;
        }
        if(labelX>=0){
            p.setTypeface(TF_MEDIUM423);
            p.setTextSize(w*0.016f);
            p.setTextAlign(Paint.Align.LEFT);
            p.setColor(alpha(0xFF10202E,120));
            c.drawText("Starlink",labelX+w*0.012f+1.5f,
                labelY-h*0.008f+1.5f,p);
            p.setColor(alpha(0xFFDCE9FF,210));
            c.drawText("Starlink",labelX+w*0.012f,labelY-h*0.008f,p);
        }
    }
    private void drawHelicopter(Canvas c,int w,int h,long nowMs,double prog,
                                boolean flip,boolean day){
        float dir=flip?-1f:1f;
        float x=(float)(flip?1.14-1.28*prog:-0.14+1.28*prog)*w;
        float y=h*0.34f+(float)Math.sin(nowMs/2600.0)*h*0.006f
               +gustNoise(nowMs,7)*h*0.003f; // bobbing natural
        float s=w*0.034f;
        drawSoftGlow(c,x,y,s*1.2f,day?0xFFFFFFFF:0xFFBFD6F2,0.14f);
        c.save(); c.translate(x,y); c.scale(dir,1f);
        c.rotate((float)Math.sin(nowMs/3400.0)*1.6f);
        p.setStyle(Paint.Style.FILL);
        // boom ekor + sirip + rotor ekor
        p.setColor(day?0xFF2E7E8C:0xFF4A7E96);
        Path boom=new Path();
        boom.moveTo(-s*0.55f,-s*0.10f); boom.lineTo(-s*1.75f,-s*0.34f);
        boom.lineTo(-s*1.75f,-s*0.16f); boom.lineTo(-s*0.55f,s*0.14f);
        boom.close(); c.drawPath(boom,p);
        p.setColor(0xFFF28C28);
        Path fin=new Path();
        fin.moveTo(-s*1.78f,-s*0.30f); fin.lineTo(-s*1.95f,-s*0.72f);
        fin.lineTo(-s*1.62f,-s*0.70f); fin.lineTo(-s*1.58f,-s*0.28f);
        fin.close(); c.drawPath(fin,p);
        double ta=nowMs/22.0;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.2f,s*0.05f));
        p.setColor(alpha(0xFF2A3644,200));
        c.drawLine(-s*1.80f,-s*0.48f,
            -s*1.80f+(float)Math.cos(ta)*s*0.30f,
            -s*0.48f+(float)Math.sin(ta)*s*0.30f,p);
        c.drawLine(-s*1.80f,-s*0.48f,
            -s*1.80f-(float)Math.cos(ta)*s*0.30f,
            -s*0.48f-(float)Math.sin(ta)*s*0.30f,p);
        p.setStyle(Paint.Style.FILL);
        // kabin membulat gradasi teal-putih
        Path cab=new Path();
        cab.moveTo(s*0.95f,s*0.05f);
        cab.quadTo(s*0.95f,-s*0.55f,s*0.30f,-s*0.62f);
        cab.lineTo(-s*0.55f,-s*0.55f);
        cab.quadTo(-s*0.85f,-s*0.30f,-s*0.80f,s*0.18f);
        cab.quadTo(-s*0.40f,s*0.48f,s*0.25f,s*0.46f);
        cab.quadTo(s*0.90f,s*0.42f,s*0.95f,s*0.05f);
        cab.close();
        p.setShader(new LinearGradient(0,-s*0.7f,0,s*0.55f,
            day?0xFF37B8A8:0xFF2E7E8C,day?0xFF177E8C:0xFF1C4A66,
            Shader.TileMode.CLAMP));
        c.drawPath(cab,p); p.setShader(null);
        // kaca kokpit besar + jendela
        p.setColor(alpha(day?0xFFBFE8F2:0xFFFFD98A,240));
        Path glass=new Path();
        glass.moveTo(s*0.88f,-s*0.02f);
        glass.quadTo(s*0.86f,-s*0.48f,s*0.34f,-s*0.54f);
        glass.lineTo(s*0.30f,-s*0.02f); glass.close(); c.drawPath(glass,p);
        c.drawRoundRect(new RectF(-s*0.28f,-s*0.48f,s*0.10f,-s*0.06f),
            s*0.08f,s*0.08f,p);
        // garis aksen oranye + skid
        p.setColor(0xFFF28C28);
        c.drawRect(-s*0.78f,s*0.28f,s*0.72f,s*0.38f,p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.4f,s*0.07f));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(day?0xFF2A3644:0xFF9FB6CC);
        c.drawLine(-s*0.45f,s*0.72f,s*0.65f,s*0.72f,p);
        c.drawLine(-s*0.30f,s*0.44f,-s*0.38f,s*0.72f,p);
        c.drawLine(s*0.40f,s*0.44f,s*0.48f,s*0.72f,p);
        // tiang + rotor utama kabur gerak + garis berputar
        c.drawLine(-s*0.05f,-s*0.58f,-s*0.05f,-s*0.86f,p);
        p.setColor(alpha(0xFF2A3644,70));
        p.setStyle(Paint.Style.FILL);
        c.drawOval(new RectF(-s*1.85f,-s*0.96f,s*1.85f,-s*0.78f),p);
        double ra=nowMs/30.0;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.4f,s*0.06f));
        p.setColor(alpha(0xFF2A3644,190));
        float rx=(float)Math.cos(ra)*s*1.85f;
        float ry=(float)Math.sin(ra)*s*0.09f;
        c.drawLine(-s*0.05f-rx,-s*0.87f-ry,-s*0.05f+rx,-s*0.87f+ry,p);
        p.setStyle(Paint.Style.FILL);
        if(!day&&Math.sin(nowMs/800.0)>0.6){
            p.setColor(alpha(0xFFFF4A3C,230));
            c.drawCircle(-s*1.80f,-s*0.72f,Math.max(1.6f,s*0.07f),p);
        }
        c.restore();
    }
    // ===== v2.5: kapal/jung berlayar sangat pelan di lanskap berair =====
    // Hanya tambahan kapal; interaktif lain (pesawat, bintang, bulan,
    // cuaca, simulasi, lampu) tidak diubah. Posisi murni fungsi nowMs
    // (deterministik, tanpa state): wallpaper & pratinjau selalu sinkron,
    // kapal selalu terlihat di rentangnya, berbalik arah sangat halus
    // (kecepatan nol di ujung, badan menyempit sesaat seperti berputar).
    // MY (Petronas) & ID-JKT (Monas) tidak diberi kapal: foreground-nya
    // darat/taman, tidak ada air. Jenis: 0=jung Ha Long, 1=jung layar
    // merah Victoria Harbour Hong Kong, 2=kapal atap Singapura,
    // 3=perahu danau Jepang, 4=perahu layar Korea, 5=longtail Thailand,
    // 6=perahu dayung moat Kamboja, 7=perahu layar mercusuar (OTHER).
    // {jenis, garisAirY, xMin, xMax, panjang/w, periodeDetik bolak-balik}
    private static float[] boatSpec(String key){
        switch(key){
            case "JP":    return null; // v2.7.11 kapal Jepang dibuang
            case "KR":    return null; // v2.7.11 kapal Korea dibuang
            case "OTHER": return null; // v4.0.32 kapal kecil jauh digambar menyatu di drawMercusuarHalus432
            default:      return null;
        }
    }
    private void drawBoat(Canvas c,int w,int h,long nowMs,float t,double elev,
                          int weatherCode,String key){
        float[] sp=boatSpec(key);
        if(sp==null)return;
        // v4.0.0 D.2 hujan deras/badai: kapal berlindung
        if(frameHideWild||weatherCode==65||weatherCode==67
                ||weatherCode==82||weatherCode>=95)return;
        int type=(int)sp[0];
        float fade=1f;
        if(weatherCode==45||weatherCode==48)fade=0.45f;       // kabut: samar
        else if(weatherCode>=51)fade=0.85f;                    // hujan/salju ringan
        double periodMs=sp[5]*1000.0;
        double offset=(Math.abs(key.hashCode())%997)/997.0;    // fase beda tiap negara
        double phase=((nowMs/periodMs)+offset)%1.0;
        // v2.6: jeda diam 10 detik di tiap ujung sebelum berbalik arah,
        // supaya kapal tidak terlihat memantul. Siklus: diam -> pergi ->
        // diam -> pulang, gerak smoothstep di tiap lintasan.
        double dwell=10_000.0/periodMs;
        double travel=0.5-dwell;
        double ease, vel;
        if(phase<dwell){ ease=0; vel=0; }
        else if(phase<dwell+travel){
            double u=(phase-dwell)/travel;
            ease=u*u*(3-2*u); vel=Math.sin(Math.PI*u);
        }else if(phase<0.5+dwell){ ease=1; vel=0; }
        else{
            double u=(phase-0.5-dwell)/travel;
            ease=1-u*u*(3-2*u); vel=-Math.sin(Math.PI*u);
        }
        float x=(float)(sp[2]+(sp[3]-sp[2])*ease)*w;
        float s=sp[4]*w;                                       // panjang kapal (px)
        float bob=(float)Math.sin(nowMs/(2900.0-1200.0*windFactor())+offset*6.28)*h*(0.0013f+0.0022f*windFactor());
        float y=sp[1]*h+bob;
        // v2.9.5: arah hadap berputar mulus selama jeda diam di ujung
        // (cosinus +1 -> -1), bukan flip dari kecepatan yang membuat
        // kapal gepeng jadi garis/hilang saat diam.
        float flip;
        if(phase<dwell){ double u=phase/dwell; flip=(float)-Math.cos(Math.PI*u); }
        else if(phase<dwell+travel)flip=1f;
        else if(phase<0.5+dwell){ double u=(phase-0.5)/dwell; flip=(float)Math.cos(Math.PI*u); }
        else flip=-1f;
        float speed=(float)Math.abs(vel);
        float nightF=clamp01((0.10-elev)/0.30);
        nightF=nightF*nightF*(3f-2f*nightF);                   // seirama lampu gedung
        // pantulan badan/layar di air: cermin gepeng, sangat samar, bergoyang
        c.save();
        c.translate(x+(float)Math.sin(nowMs/1700.0)*w*0.004f,y+h*0.004f);
        c.scale(flip,-0.40f);
        drawBoatShape(c,type,s,t,nightF,0.15f*fade,nowMs,true);
        c.restore();
        if(Math.abs(flip)<0.45f) // buritan menghadap kamera saat berputar
            drawBoatStern(c,x,y,s,t,fade*(1f-Math.abs(flip)/0.45f),false);
        // v3.3 wake & riak kapal diperhalus: busur tipis memudar di
        // lambung, gelombang V melengkung bersegmen pudar, busa titik
        // halus di haluan — tidak lagi garis menyilang kasar.
        {
            float dir=vel>=0?1f:-1f;
            float wakeA=fade*(0.25f+0.75f*speed);
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            for(int i=0;i<5;i++){
                double ph=((nowMs/3400.0)+i/5.0)%1.0;
                float rw=s*(0.30f+0.55f*(float)ph);
                float rh=s*(0.022f+0.050f*(float)ph);
                float rx=x-dir*s*0.16f*(float)ph;
                p.setStrokeWidth(Math.max(1f,w*0.0018f*(1f-(float)ph*0.6f)));
                p.setColor(alpha(0xFFEAF6FF,
                    (int)(58*wakeA*Math.sin(Math.PI*ph))));
                c.drawArc(new RectF(rx-rw,y+s*0.030f-rh,rx+rw,y+s*0.030f+rh),
                          18f,144f,false,p);
            }
            if(speed>0.04f){
                // gelombang V melengkung: segmen pendek makin pudar
                for(int side=-1;side<=1;side+=2){
                    for(int i=0;i<9;i++){
                        double ph=((nowMs/2600.0)+i/9.0)%1.0;
                        float bx=x-dir*s*(0.40f+1.05f*(float)ph);
                        float by=y+s*0.035f+side*s*(0.02f+0.30f*(float)ph*(float)ph)
                            *(side>0?1f:0.55f);
                        float seg=s*0.09f;
                        p.setStrokeWidth(Math.max(1f,w*(0.0022f-0.0012f*(float)ph)));
                        p.setColor(alpha(0xFFEAF6FF,
                            (int)(72*fade*speed*(1f-(float)ph)*(1f-(float)ph))));
                        c.drawLine(bx,by,bx-dir*seg,
                            by+side*seg*0.35f*(side>0?1f:0.55f),p);
                    }
                }
                // busa haluan: titik-titik halus membelah air
                float bowX=x+dir*s*0.48f;
                p.setStyle(Paint.Style.FILL);
                for(int i=0;i<14;i++){
                    double ph=((nowMs/1800.0)+i/14.0)%1.0;
                    double hsh=Math.abs(Math.sin(i*91.7)*43758.5)%1.0;
                    float fx=bowX-dir*s*0.30f*(float)ph;
                    float fy=y+s*0.030f+(float)(hsh-0.5)*s*0.07f*(0.4f+(float)ph);
                    p.setColor(alpha(0xFFFFFFFF,
                        (int)(80*fade*speed*Math.sin(Math.PI*ph))));
                    c.drawCircle(fx,fy,Math.max(1f,w*0.0016f*(1f+(float)ph)),p);
                }
            }
            // v3.6.1 wake lebih natural: buih kecil tertinggal di
            // belakang buritan, makin menyebar dan pudar.
            if(speed>0.04f){
                p.setStyle(Paint.Style.FILL);
                for(int i=0;i<16;i++){
                    double ph=((nowMs/4200.0)+i/16.0)%1.0;
                    double hsh=Math.abs(Math.sin(i*57.3)*24634.6)%1.0;
                    float fx=x-dir*s*(0.42f+1.25f*(float)ph);
                    float fy=y+s*0.040f+(float)(hsh-0.5)*s*0.20f*(float)ph;
                    p.setColor(alpha(0xFFFFFFFF,
                        (int)(46*fade*speed*(1f-(float)ph))));
                    c.drawCircle(fx,fy,Math.max(0.8f,w*0.0013f*(1f+(float)ph)),p);
                }
            }
            p.setStyle(Paint.Style.FILL);
        }
        // badan kapal: miring sangat halus mengikuti ombak kecil
        c.save();
        c.translate(x,y);
        c.rotate((float)Math.sin(nowMs/3400.0+offset*6.28)*1.1f*(flip>=0?1f:-1f));
        c.scale(flip,1f);
        drawBoatShape(c,type,s,t,nightF,fade,nowMs,false);
        c.restore();
        if(Math.abs(flip)<0.45f)
            drawBoatStern(c,x,y,s,t,fade*(1f-Math.abs(flip)/0.45f),true);
        // lampu kapal malam: pendaran lentera + jejak cahaya di air
        if(nightF>0.03f){
            float lx=x+boatLampX(type)*s*flip; // lentera ikut putaran badan
            float ly=y-boatLampY(type)*s+bob*0.4f;
            float flick=0.92f+0.08f*(float)Math.sin(nowMs/2300.0);
            float lr=s*0.16f;
            p.setColor(alpha(0xFFFFE3A8,(int)(235*nightF*fade)));
            c.drawCircle(lx,ly,Math.max(2f,w*0.0042f),p);
            // jejak lentera di permukaan air, ruas makin lebar & pudar
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            for(int i=0;i<7;i++){
                float fy=i/6f;
                float yy=y+s*(0.06f+0.30f*fy);
                float len=s*(0.05f+0.11f*fy)
                    *(0.55f+0.45f*(float)Math.abs(Math.sin(i*7.31+nowMs/1900.0)));
                float wob=(float)Math.sin(nowMs/1600.0+i*2.2)*s*0.02f;
                p.setStrokeWidth(Math.max(1.4f,w*0.0032f));
                p.setColor(alpha(0xFFFFC978,(int)(105*nightF*fade*(1f-fy*0.65f))));
                c.drawLine(lx+wob-len/2f,yy,lx+wob+len/2f,yy,p);
            }
            p.setStyle(Paint.Style.FILL);
        }
        p.setAlpha(255); p.setShader(null); p.setStyle(Paint.Style.FILL);
    }
    /** v2.9.5: buritan kapal saat berputar menghadap kamera —
     *  lambung trapesium sempit + tiang tengah + tepi layar. */
    private void drawBoatStern(Canvas c,float x,float y,float s,float t,
                               float a,boolean solid){
        if(a<=0.02f)return;
        int hull=lerpColor(0xFF14222B,0xFF5D4037,t);
        int sail=lerpColor(0xFF93A5B4,0xFFF7F3E8,t);
        float aa=solid?a:a*0.35f;
        p.setStyle(Paint.Style.FILL);
        // tepi layar segitiga sempit di belakang tiang
        Path sl=new Path();
        sl.moveTo(x,y-0.50f*s); sl.lineTo(x+0.10f*s,y-0.12f*s);
        sl.lineTo(x-0.10f*s,y-0.12f*s); sl.close();
        p.setColor(alpha(sail,(int)(235*aa))); c.drawPath(sl,p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(1.6f,s*0.014f));
        p.setColor(alpha(hull,(int)(248*aa)));
        c.drawLine(x,y-0.05f*s,x,y-0.50f*s,p);
        p.setStyle(Paint.Style.FILL);
        Path hb=new Path();
        hb.moveTo(x-0.17f*s,y-0.07f*s); hb.lineTo(x+0.17f*s,y-0.07f*s);
        hb.lineTo(x+0.11f*s,y+0.045f*s); hb.lineTo(x-0.11f*s,y+0.045f*s);
        hb.close();
        p.setColor(alpha(hull,(int)(250*aa))); c.drawPath(hb,p);
    }
    private static float boatLampX(int type){ // posisi lentera (satuan panjang, +haluan)
        switch(type){case 0:return -0.30f;case 1:return 0.34f;case 2:return 0.30f;
            case 5:return -0.34f;case 6:return 0.30f;default:return -0.28f;}
    }
    private static float boatLampY(int type){ // tinggi lentera di atas garis air
        switch(type){case 0:return 0.30f;case 1:return 0.34f;case 2:return 0.24f;
            case 5:return 0.20f;case 6:return 0.13f;default:return 0.22f;}
    }
    /** Bentuk kapal dalam koordinat lokal: asal di garis air tengah,
     *  +x = haluan, satuan = panjang kapal s. a = pengali opasitas
     *  (pantulan memakai a kecil). Warna mengikuti cahaya hari t. */
    private void drawBoatShape(Canvas c,int type,float s,float t,float nightF,
                               float a,long nowMs,boolean reflection){
        int hull,accent,sail,cabin;
        switch(type){
            case 1: // jung Hong Kong: layar merah khas Victoria Harbour
                hull=lerpColor(0xFF1A1210,0xFF3E2723,t);
                accent=lerpColor(0xFF6E1F1A,0xFFB03A2E,t);
                sail=lerpColor(0xFF7E2118,0xFFC0392B,t);
                cabin=lerpColor(0xFF2A1D16,0xFF5D4037,t); break;
            case 0: // jung Ha Long: layar krem kecoklatan
                hull=lerpColor(0xFF141E24,0xFF4E342E,t);
                accent=lerpColor(0xFF5D4037,0xFF8D6E63,t);
                sail=lerpColor(0xFF8A7A5F,0xFFF0DFC0,t);
                cabin=lerpColor(0xFF241A12,0xFF6D4C41,t); break;
            case 2: // kapal atap Singapura
                hull=lerpColor(0xFF10202A,0xFF27536B,t);
                accent=lerpColor(0xFF7A4A21,0xFFD98E4A,t);
                sail=lerpColor(0xFF8A7A5F,0xFFF2E3C2,t);
                cabin=lerpColor(0xFF3A4652,0xFFF5EFE2,t); break;
            case 5: // longtail Thailand
                hull=lerpColor(0xFF16181C,0xFF6D4C41,t);
                accent=lerpColor(0xFF14532D,0xFF2E7D52,t);
                sail=lerpColor(0xFF6E5A3E,0xFFE8C98A,t);
                cabin=lerpColor(0xFF2A2118,0xFF8D6E63,t); break;
            default: // perahu danau/dayung/layar kecil
                hull=lerpColor(0xFF14222B,0xFF5D4037,t);
                accent=lerpColor(0xFF7A2E22,0xFFC4533A,t);
                sail=lerpColor(0xFF93A5B4,0xFFF7F3E8,t);
                cabin=lerpColor(0xFF2A2118,0xFF8D6E63,t); break;
        }
        p.setShader(null); p.setStyle(Paint.Style.FILL);
        // v2.9.8: kapal layar SVG CC0 untuk perahu mercusuar (type 7);
        // putaran/pantulan/lampu tetap dari drawBoat.
        if(type==7&&drawSprite(c,"sailboat",0,-s*0.46f,s*0.66f,false,0f,
                (int)(255*a*(0.45f+0.55f*t)),0,1f))return;
        // tiang + layar dulu (di belakang lambung)
        if(type==0||type==1){ // jung: dua layar berpalang (batten)
            float sway=(float)Math.sin(nowMs/4200.0)*0.012f*s;
            boatMast(c,-0.04f*s,-0.54f*s,s,hull,a);
            boatMast(c,0.30f*s,-0.40f*s,s,hull,a);
            // layar utama: trapesium miring khas jung + garis palang
            Path main=new Path();
            main.moveTo(-0.04f*s,-0.54f*s);
            main.lineTo((0.30f*s)+sway,-0.47f*s);
            main.lineTo(0.24f*s,-0.10f*s);
            main.lineTo(-0.10f*s,-0.12f*s);
            main.close();
            p.setColor(alpha(sail,(int)(242*a))); c.drawPath(main,p);
            Path fore=new Path();
            fore.moveTo(0.30f*s,-0.40f*s);
            fore.lineTo(0.52f*s+sway,-0.33f*s);
            fore.lineTo(0.46f*s,-0.10f*s);
            fore.lineTo(0.26f*s,-0.11f*s);
            fore.close();
            p.setColor(alpha(sail,(int)(228*a))); c.drawPath(fore,p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(Math.max(1.2f,s*0.008f));
            p.setColor(alpha(accent,(int)(170*a)));
            for(int i=1;i<=4;i++){ // palang bambu mendatar
                float fy=i/5f;
                float y1=(-0.54f+0.42f*fy)*s, y2=(-0.47f+0.37f*fy)*s;
                float x1=(-0.04f-0.06f*fy)*s, x2=(0.30f-0.06f*fy)*s+sway*(1f-fy);
                c.drawLine(x1,y1,x2,y2,p);
                float fy2=i/5f;
                c.drawLine((0.30f-0.04f*fy2)*s,(-0.40f+0.29f*fy2)*s,
                           (0.52f-0.06f*fy2)*s+sway*(1f-fy2),(-0.33f+0.23f*fy2)*s,p);
            }
            p.setStyle(Paint.Style.FILL);
        }else if(type==3||type==4||type==7){ // layar segitiga/persegi kecil
            float mastX=type==7?0.02f*s:-0.02f*s, mastTop=type==4?-0.46f*s:-0.50f*s;
            boatMast(c,mastX,mastTop,s,hull,a);
            float sway=(float)Math.sin(nowMs/4600.0)*0.010f*s;
            Path sailP=new Path();
            if(type==3){ // wasen Jepang: layar persegi krem
                sailP.moveTo(mastX,mastTop);
                sailP.lineTo(mastX+0.30f*s+sway,mastTop+0.05f*s);
                sailP.lineTo(mastX+0.20f*s,-0.13f*s);
                sailP.lineTo(mastX-0.03f*s,-0.13f*s);
            }else{ // segitiga: Korea / mercusuar
                sailP.moveTo(mastX,mastTop);
                sailP.lineTo(mastX-0.30f*s+sway,-0.12f*s);
                sailP.lineTo(mastX+0.03f*s,-0.12f*s);
                sailP.close(); c.drawPath(sailP,p0(sail,a));
                sailP.reset();
                sailP.moveTo(mastX,mastTop+0.06f*s);
                sailP.lineTo(mastX+0.24f*s+sway,-0.12f*s);
                sailP.lineTo(mastX+0.04f*s,-0.12f*s);
            }
            sailP.close();
            p.setColor(alpha(sail,(int)(238*a))); c.drawPath(sailP,p);
            if(type==3){ // garis layar wasen
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(1.1f,s*0.007f));
                p.setColor(alpha(accent,(int)(130*a)));
                for(int i=1;i<=3;i++){
                    float fy=i/4f;
                    c.drawLine(mastX-0.03f*s+0.0f,lerpF(mastTop,-0.13f*s,fy),
                               mastX+lerpF(0.30f,0.27f,fy)*s+sway*(1f-fy),
                               lerpF(mastTop+0.05f*s,-0.13f*s,fy),p);
                }
                p.setStyle(Paint.Style.FILL);
            }
        }
        // lambung: haluan terangkat, buritan melengkung (jung lebih tinggi)
        float bowLift=(type==0||type==1)?0.13f:0.075f;
        float sternLift=(type==0||type==1)?0.11f:(type==5?0.05f:0.07f);
        Path hullP=new Path();
        hullP.moveTo(-0.50f*s,-sternLift*s);
        hullP.quadTo(-0.46f*s,0.015f*s,-0.34f*s,0.045f*s);
        hullP.lineTo(0.30f*s,0.045f*s);
        hullP.quadTo(0.45f*s,0.02f*s,0.52f*s,-bowLift*s);
        hullP.quadTo(0.30f*s,-0.055f*s,0f,-0.05f*s);
        hullP.quadTo(-0.32f*s,-0.05f*s,-0.50f*s,-sternLift*s);
        hullP.close();
        p.setColor(alpha(hull,(int)(250*a))); c.drawPath(hullP,p);
        // garis aksen di bibir lambung
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(1.4f,s*0.014f));
        p.setColor(alpha(accent,(int)(235*a)));
        Path rim=new Path();
        rim.moveTo(-0.50f*s,-sternLift*s);
        rim.quadTo(0f,-0.035f*s,0.52f*s,-bowLift*s);
        c.drawPath(rim,p);
        p.setStyle(Paint.Style.FILL);
        // kabin/atap per jenis + jendela menyala malam
        if(type==0||type==1){ // kabin kayu rendah di tengah jung
            p.setColor(alpha(cabin,(int)(248*a)));
            c.drawRoundRect(new RectF(-0.20f*s,-0.16f*s,0.16f*s,-0.05f*s),
                            s*0.02f,s*0.02f,p);
            boatWindows(c,-0.15f*s,0.11f*s,-0.135f*s,s,nightF,a,reflection,4);
        }else if(type==2){ // atap kanopi + kabin putih Singapura
            p.setColor(alpha(cabin,(int)(248*a)));
            c.drawRoundRect(new RectF(-0.26f*s,-0.17f*s,0.20f*s,-0.05f*s),
                            s*0.02f,s*0.02f,p);
            boatWindows(c,-0.20f*s,0.14f*s,-0.145f*s,s,nightF,a,reflection,5);
            p.setColor(alpha(accent,(int)(248*a))); // atap melengkung
            Path roof=new Path();
            roof.moveTo(-0.34f*s,-0.19f*s);
            roof.quadTo(-0.03f*s,-0.20f*s,0.28f*s,-0.19f*s);
            roof.lineTo(0.24f*s,-0.165f*s);
            roof.quadTo(-0.03f*s,-0.225f*s,-0.30f*s,-0.165f*s);
            roof.close(); c.drawPath(roof,p);
        }else if(type==5){ // longtail: kanopi + mesin & poros panjang ke air
            p.setColor(alpha(cabin,(int)(248*a)));
            c.drawRoundRect(new RectF(-0.16f*s,-0.15f*s,0.18f*s,-0.05f*s),
                            s*0.02f,s*0.02f,p);
            boatWindows(c,-0.11f*s,0.13f*s,-0.125f*s,s,nightF,a,reflection,4);
            p.setColor(alpha(accent,(int)(248*a)));
            Path roof=new Path();
            roof.moveTo(-0.24f*s,-0.17f*s);
            roof.quadTo(0.01f*s,-0.235f*s,0.26f*s,-0.17f*s);
            roof.lineTo(0.22f*s,-0.15f*s);
            roof.quadTo(0.01f*s,-0.20f*s,-0.20f*s,-0.15f*s);
            roof.close(); c.drawPath(roof,p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(Math.max(1.6f,s*0.016f));
            p.setColor(alpha(hull,(int)(248*a)));
            c.drawLine(-0.44f*s,-0.10f*s,-0.72f*s,0.06f*s,p); // poros ekor panjang
            p.setStyle(Paint.Style.FILL);
            c.drawRoundRect(new RectF(-0.50f*s,-0.16f*s,-0.40f*s,-0.07f*s),
                            s*0.015f,s*0.015f,p); // blok mesin
        }else if(type==6){ // perahu dayung moat: dayung + siluet pendayung
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(Math.max(1.5f,s*0.018f));
            p.setColor(alpha(cabin,(int)(248*a)));
            float stroke=(float)Math.sin(nowMs/2600.0)*0.05f*s; // dayung sangat pelan
            c.drawLine(-0.02f*s,-0.16f*s,-0.30f*s+stroke,0.05f*s,p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(hull,(int)(248*a)));
            c.drawCircle(-0.02f*s,-0.20f*s,s*0.045f,p);       // kepala
            Path body=new Path();
            body.moveTo(-0.07f*s,-0.05f*s);
            body.quadTo(-0.06f*s,-0.17f*s,0.01f*s,-0.17f*s);
            body.quadTo(0.05f*s,-0.12f*s,0.04f*s,-0.05f*s);
            body.close(); c.drawPath(body,p);
        }
        // tiang lentera buritan/haluan (titik cahayanya digambar di drawBoat)
        if(!reflection){
            float lx=boatLampX(type)*s, ly=-boatLampY(type)*s;
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(Math.max(1.2f,s*0.010f));
            p.setColor(alpha(hull,(int)(235*a)));
            c.drawLine(lx,-0.05f*s,lx,ly,p);
            p.setStyle(Paint.Style.FILL);
            int lampCol=lerpColor(0xFFFFC978,0xFF8A6A3A,1f-nightF);
            p.setColor(alpha(lampCol,(int)((90+165*nightF)*a)));
            c.drawCircle(lx,ly,Math.max(1.8f,s*0.020f),p);
        }
    }
    private Paint p0(int col,float a){ p.setColor(alpha(col,(int)(238*a))); return p; }
    private void boatMast(Canvas c,float x,float top,float s,int col,float a){
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(1.6f,s*0.014f));
        p.setColor(alpha(col,(int)(248*a)));
        c.drawLine(x,-0.05f*s,x,top,p);
        p.setStyle(Paint.Style.FILL);
    }
    private void boatWindows(Canvas c,float x1,float x2,float y,float s,
                             float nightF,float a,boolean reflection,int n){
        // siang: kaca pucat; malam: jendela hangat menyala (seirama lampu kota)
        int col=lerpColor(0xFFBFD3DE,0xFFFFC978,nightF);
        p.setColor(alpha(col,(int)((reflection?120:150+105*nightF)*a)));
        float ww=(x2-x1)/n;
        for(int i=0;i<n;i++){
            float wx=x1+i*ww+ww*0.18f;
            c.drawRoundRect(new RectF(wx,y,wx+ww*0.64f,y+s*0.055f),
                            s*0.008f,s*0.008f,p);
        }
    }

    // ===== v3.9.6 mesin presipitasi natural =====
    // Salju: sprite serpihan LEMBUT (gradasi radial, gumpalan
    // tak beraturan) 3 lapisan kedalaman, matte kelabu-putih,
    // alpha rendah — bukan lingkaran putih terang bertepi keras
    // yang terbaca kunang-kunang. Hujan/gerimis: garis gerak
    // sejajar vektor kecepatan (miring ikut angin+hembusan),
    // panjang/alpha per kedalaman, rain shaft menyapu, cipratan
    // di permukaan. Badai: dek awan gelap rendah bergerak cepat
    // + kelep guntur difus tak beraturan menerangi awan dan
    // lanskap sesaat (tetap sheet lightning, bukan sambaran
    // garis bercabang seperti kabel PLN).
    private final Bitmap[] flakeSprites=new Bitmap[3];
    private Bitmap flakeSprite(int variant){
        Bitmap b=flakeSprites[variant];
        if(b!=null&&!b.isRecycled())return b;
        int S=64;
        try{ b=Bitmap.createBitmap(S,S,Bitmap.Config.ARGB_8888); }
        catch(Throwable t){ return null; }
        Canvas g=new Canvas(b);
        Paint gp=new Paint(Paint.ANTI_ALIAS_FLAG);
        // gumpalan serpihan: beberapa lobus lembut tak sepusat
        double[][] lobes={{0.50,0.50,0.34},{0.36,0.42,0.20},
            {0.63,0.44,0.18},{0.44,0.62,0.17},{0.60,0.60,0.15}};
        for(int i=0;i<lobes.length;i++){
            double a=LiveLogic.hash01(variant*7L+3,i)*6.283;
            float cx=(float)(S*(lobes[i][0]+0.05*Math.cos(a)));
            float cy=(float)(S*(lobes[i][1]+0.05*Math.sin(a)));
            float rr=(float)(S*lobes[i][2]);
            gp.setShader(new RadialGradient(cx,cy,rr,
                new int[]{alpha(0xFFFFFFFF,i==0?235:170),
                          alpha(0xFFFFFFFF,90),alpha(0xFFFFFFFF,0)},
                new float[]{0f,0.55f,1f},Shader.TileMode.CLAMP));
            g.drawCircle(cx,cy,rr,gp);
        }
        gp.setShader(null);
        flakeSprites[variant]=b;
        return b;
    }

    /** v4.0.0 Hwangsa Baram (debu kuning): selubung kabut
     *  kekuningan berlapis + partikel debu kering maks 60
     *  melayang ikut angin. Intensitas sudah efektif (dibilas
     *  hujan/badai di matriks prioritas). Tanpa alokasi baru:
     *  Paint/tmpRect dipakai ulang, hash deterministik. */
    private void drawHwangsa400(Canvas c,int w,int h,long nowMs,
                                float nightF){
        float eff=frameEffHwangsa;
        float dayF=1f-0.65f*nightF;
        // kabut debu: makin pekat ke horizon/tanah
        p.setDither(true);
        p.setShader(new LinearGradient(0,h*0.18f,0,h,
            new int[]{alpha(0xFFC9A35C,(int)(26*eff*dayF)),
                alpha(0xFFB98F4A,(int)(52*eff*dayF)),
                alpha(0xFFA67C3E,(int)(74*eff*dayF))},
            new float[]{0f,0.55f,1f},Shader.TileMode.CLAMP));
        c.drawRect(0,h*0.18f,w,h,p);
        p.setShader(null); p.setDither(false);
        for(int i=0;i<3;i++){
            float y=h*(0.42f+i*0.16f)
                +(float)Math.sin(nowMs/15000.0+i*2.0)*h*0.006f;
            drawWisp(c,w*0.5f,y,w*1.02f,h*0.034f,0xFFD9B36A,
                (int)(30*eff*dayF));
        }
        // partikel debu kering melayang menyamping ikut angin
        int n=Math.min(LiveLogic.MAX_DUST_POINTS,
            (int)(LiveLogic.MAX_DUST_POINTS*eff)+2);
        float s=w/1080f;
        float wf=windFactor(), we=windEast();
        if(Math.abs(we)<0.15f)we=0.7f;
        double gust=gustNoise(nowMs,13.0);
        p.setStyle(Paint.Style.FILL); p.setShader(null);
        for(int i=0;i<n;i++){
            double ha=LiveLogic.hash01(909,i);
            double hb=LiveLogic.hash01(1010,i);
            double hc=LiveLogic.hash01(1111,i);
            double depth=Math.pow(hc,1.5);
            // hanyut mendatar ikut angin + jatuh sangat pelan
            double vx=we*(0.000012+0.00005*wf)*(0.5+depth);
            double x=LiveLogic.fallPos(nowMs,vx,1.0,ha);
            double vy=0.000004+0.000010*depth;
            double y=LiveLogic.fallPos(nowMs,vy,0.92,hb);
            float px=(float)(x*w+gust*w*0.010*(0.3+depth));
            float py=(float)(h*(0.06+y)
                +Math.sin(nowMs/(1400.0+1600.0*hb)+ha*31.0)
                 *h*0.006*(0.4+depth));
            float rr=(float)((0.9+1.9*depth)*(0.8+0.5*ha))*s;
            int a=(int)((26+86*depth)*eff*dayF);
            if(a<=3)continue;
            p.setColor(alpha(0xFFE3C078,Math.min(150,a)));
            c.drawCircle(px,py,Math.max(0.8f,rr),p);
        }
    }
    /** v4.0.0 tetesan air dari ujung ranting Korea (drip,
     *  maks 6) saat hujan / baru selesai hujan: tetes membesar
     *  di ujung ranting lalu jatuh pendek dan hilang. */
    private void drawBranchDrip400(Canvas c,int w,int h,long nowMs){
        int since=Weather.minutesSinceRainEnd(ctx);
        boolean wet=smoothRainF>0.04f||simDew
            ||(since>=0&&since<30&&simCloud==-999);
        if(!wet)return;
        float s=w/1080f;
        float[][] tips={{0.16f,0.105f},{0.30f,0.085f},
            {0.42f,0.115f},{0.52f,0.095f},{0.24f,0.135f},
            {0.46f,0.145f}};
        p.setStyle(Paint.Style.FILL); p.setShader(null);
        for(int i=0;i<LiveLogic.MAX_DRIPS;i++){
            double hb=LiveLogic.hash01(1212,i);
            double period=2600+2400*hb;
            double ph=((nowMs+hb*period*5)%period)/period;
            float x=w*tips[i][0], y=h*tips[i][1];
            if(ph<0.55){ // membesar menggantung
                float rr=(float)(1.2+2.6*(ph/0.55))*s;
                p.setColor(alpha(0xFFD8ECF8,150));
                tmpRect.set(x-rr*0.7f,y,x+rr*0.7f,y+rr*1.7f);
                c.drawOval(tmpRect,p);
            }else{ // jatuh memanjang lalu hilang
                double u=(ph-0.55)/0.45;
                float fy=y+(float)(u*u)*h*0.055f;
                float len=(float)(7+13*u)*s;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(Math.max(1f,1.7f*s));
                p.setColor(alpha(0xFFD8ECF8,(int)(165*(1-u))));
                c.drawLine(x,fy-len,x,fy,p);
                p.setStyle(Paint.Style.FILL);
            }
        }
    }
    private void drawPrecipitation396(Canvas c,int w,int h,long nowMs,
            int weatherCode,String season,float nightF,boolean day){
        boolean drizzle=weatherCode>=51&&weatherCode<=57;
        boolean rainCode=(weatherCode>=61&&weatherCode<=67)
            ||(weatherCode>=80&&weatherCode<=82)||weatherCode>=95;
        boolean snowCode=(weatherCode>=71&&weatherCode<=77)
            ||weatherCode==85||weatherCode==86;
        boolean storm=weatherCode>=95;
        float inten=LiveLogic.precipIntensity(weatherCode);
        // simulasi chip memakai kode ringan (51/61/71): naikkan
        // supaya efeknya benar-benar terasa saat diuji Wahyu
        if(simWeatherCode!=-999&&inten>0)
            inten=Math.max(inten,storm?0.96f:drizzle?0.55f:0.78f);
        float s=w/1080f;
        double gust=gustNoise(nowMs,5.0); // -1..1 hembusan
        float wf=windFactor(), we=windEast();
        if(Math.abs(we)<0.15f)we=0.7f; // arah bawaan bila tenang
        // angin efektif presipitasi: badai selalu berangin kencang
        float effWf=Math.max(wf,storm?0.62f:rainCode?0.20f:0.08f);
        float slant=we*(0.06f+0.42f*effWf*(float)(1.0+0.35*gust));
        if(drizzle)slant*=0.45f; // gerimis hampir tegak, melayang
        if(snowCode)slant*=0.55f;

        // ---- dek awan badai/hujan rendah gelap bergerak ----
        if(smoothStormF>0.03f||smoothRainF>0.35f){
            float deck=Math.max(smoothStormF,smoothRainF*0.7f);
            int deckCol=day?0xFF2E3844:0xFF1B242F;
            int bellyCol=day?0xFF454F5B:0xFF2A3540;
            float drift=(float)((nowMs/1000.0)
                *(0.010+0.030*effWf)*we)%1.5f;
            for(int i=0;i<3;i++){
                float y=h*(0.055f+i*0.075f)
                    +(float)Math.sin(nowMs/9000.0+i*2.1)*h*0.006f;
                for(int k=0;k<3;k++){
                    float cx=w*(((k*0.42f+i*0.17f+drift)%1.5f)-0.25f);
                    drawWisp(c,cx,y,w*(0.72f+0.14f*((i+k)%3)),
                        h*(0.030f+0.010f*i),deckCol,
                        (int)((118-i*22)*deck));
                    drawWisp(c,cx+w*0.05f,y+h*0.028f,w*0.58f,
                        h*0.022f,bellyCol,(int)((84-i*16)*deck));
                }
            }
        }
        // ---- selubung kabut gerimis / whiteout salju ----
        if(drizzle&&smoothRainF>0.03f){
            for(int i=0;i<4;i++){
                float y=h*(0.30f+i*0.17f)
                    +(float)Math.sin(nowMs/11000.0+i*1.9)*h*0.008f;
                drawWisp(c,w*0.5f,y,w*1.05f,h*0.034f,0xFFB9C9D4,
                    (int)((34*inten+10)*smoothRainF)); // tanpa pop +10
            }
        }
        if(snowCode){
            // selubung putih kelabu: jarak pandang menurun
            // lembut. v4.0.23 audit: alpha dulu langsung
            // penuh saat kode salju tiba (pop selubung);
            // sekarang mengikuti smoother hujan (mencakup
            // salju), ujung menetap sama persis.
            float snowFade=clamp01(smoother400.rain/0.5f);
            p.setDither(true);
            p.setShader(new LinearGradient(0,0,0,h,
                new int[]{alpha(0xFFD5DFE6,
                              (int)(30*inten*snowFade)),
                          alpha(0xFFD5DFE6,
                              (int)(16*inten*snowFade)),
                          alpha(0xFFE2EAF0,
                              (int)(36*inten*snowFade))},
                new float[]{0f,0.55f,1f},Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h,p); p.setShader(null); p.setDither(false);
            for(int i=0;i<3;i++){
                float y=h*(0.52f+i*0.13f)
                    +(float)Math.sin(nowMs/13000.0+i*2.3)*h*0.007f;
                drawWisp(c,w*0.5f,y,w*1.02f,h*0.030f,0xFFDFE8EE,
                    (int)(40*inten*snowFade));
            }
        }
        // ---- hujan / gerimis berlapis kedalaman ----
        boolean rain=smoothRainF>0.03f&&(drizzle||rainCode);
        double rainMm=Weather.rainNextHour(ctx);
        boolean nowcast=!rain&&rainMm>0.05&&simCloud==-999
            &&!snowCode;
        if(rain||nowcast){
            float ri=nowcast?0.30f:inten;
            float fade=nowcast?0.55f:smoothRainF;
            // v4.0.0 F.1 batas keras 95 garis hujan (dulu
            // sampai 360); kerapatan terasa dari panjang,
            // alpha kedalaman, dan rain shaft yang sama.
            int n=Math.min(LiveLogic.MAX_RAIN_LINES,
                (int)((drizzle?210:storm?360:280)*ri*fade
                    *(1f-0.45f*batterySaver404))+8);
            int dropCol=day?0xFFD3E6F2:0xFFAFCBDE;
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStyle(Paint.Style.STROKE);
            float span=h+90f*s, margin=Math.abs(slant)*span+40f*s;
            for(int i=0;i<n;i++){
                double ha=LiveLogic.hash01(101,i);
                double hb=LiveLogic.hash01(202,i);
                double hc=LiveLogic.hash01(303,i);
                // kedalaman: 0 jauh .. 1 dekat (skew ke jauh)
                double depth=Math.pow(hc,1.6);
                double vy=h*(drizzle?(0.00013+0.00013*depth)
                                    :(0.00052+0.00058*depth))
                          *(0.85+0.3*hb); // px per ms
                double u=LiveLogic.fallPos(nowMs,vy/span,1.0,hb);
                float y=(float)(-45f*s+u*span);
                float x=(float)(ha*(w+2*margin)-margin
                    +slant*(y+45f*s));
                x=((x+margin)%(w+2*margin)+(w+2*margin))
                    %(w+2*margin)-margin;
                double shaft=LiveLogic.rainShaft(x/(double)w,nowMs,we);
                float lenY=(float)((drizzle?(5+9*depth)
                    :(15+52*depth))*(0.8+0.4*hb))*s;
                int a=(int)((drizzle?(16+34*depth)
                    :(30+105*depth))*fade*shaft
                    *(storm?1.12f:1f));
                if(a<=3)continue;
                p.setStrokeWidth(Math.max(0.8f,
                    (float)(drizzle?(0.7+0.7*depth)
                                   :(0.8+1.1*depth))*s));
                p.setColor(alpha(dropCol,Math.min(190,a)));
                c.drawLine(x,y,x-slant*lenY,y-lenY,p);
                // kepala tetes dekat sedikit lebih terang
                if(depth>0.62&&!drizzle){
                    p.setColor(alpha(0xFFEAF6FF,
                        Math.min(210,(int)(a*1.35f))));
                    c.drawLine(x,y,x-slant*lenY*0.32f,
                        y-lenY*0.32f,p);
                }
            }
            p.setStyle(Paint.Style.FILL);
            // cipratan permukaan: cincin pipih kecil memudar
            if(!drizzle||ri>0.4f){
                int ns=Math.min(LiveLogic.MAX_RIPPLES,
                    (int)((storm?64:44)*ri*fade)); // F.1 maks 12
                p.setStyle(Paint.Style.STROKE);
                for(int i=0;i<ns;i++){
                    double ha=LiveLogic.hash01(404,i);
                    double hb=LiveLogic.hash01(505,i);
                    double period=340+260*hb;
                    double ph=((nowMs+hb*period*7)%period)/period;
                    float x=(float)(ha*w);
                    float y=h*(0.918f+0.068f*(float)hb);
                    float rr=(float)((2.0+5.5*ph)*s);
                    int a=(int)(62*(1-ph)*fade);
                    if(a<=3)continue;
                    p.setStrokeWidth(Math.max(0.8f,1.1f*s));
                    p.setColor(alpha(dropCol,a));
                    tmpRect.set(x-rr,y-rr*0.32f,x+rr,y+rr*0.32f);
                    c.drawOval(tmpRect,p);
                }
                p.setStyle(Paint.Style.FILL);
            }
        }
        // ---- salju lembut berlapis (bukan kunang-kunang) ----
        // musim sakura semi tanpa salju jatuh, kecuali pilihan
        // simulasi eksplisit (keputusan lama Wahyu tetap)
        boolean snow=snowCode&&(simCloud!=-999
            ||!season.equals("spring"));
        boolean coldNuance=!snow&&simCloud==-999&&!rain
            &&smoothTempF<=0f&&!season.equals("spring");
        if(snow||coldNuance){
            float si=snow?inten:0.22f;
            int n=(int)((snow?300:56)*si
                *(1f-0.45f*batterySaver404))+6;
            // matte kelabu-putih; malam lebih redup, tidak berpendar
            int flakeCol=day?0xFFF2F5F7:0xFFC7D3DE;
            ColorFilter tint=new PorterDuffColorFilter(
                flakeCol|0xFF000000,PorterDuff.Mode.SRC_IN);
            p.setStyle(Paint.Style.FILL); p.setShader(null);
            p.setColorFilter(tint);
            float span=h+70f*s;
            for(int i=0;i<n;i++){
                double ha=LiveLogic.hash01(606,i);
                double hb=LiveLogic.hash01(707,i);
                double hc=LiveLogic.hash01(808,i);
                double depth=Math.pow(hc,1.8); // kebanyakan jauh
                double vy=h*(0.000030+0.000062*depth)
                          *(0.8+0.45*hb);
                double u=LiveLogic.fallPos(nowMs,vy/span,1.0,hb);
                float y=(float)(-35f*s+u*span);
                // goyang melayang (flutter) + dorongan hembusan
                float flutter=(float)Math.sin(
                    nowMs/(850.0+1300.0*hb)+ha*39.0)
                    *(5f+17f*(float)depth)*s;
                float x=(float)(ha*(w+80f*s)-40f*s
                    +slant*(y+35f*s)*0.55f+flutter
                    +gust*w*0.014*(0.3+depth));
                x=((x+50f*s)%(w+100f*s)+(w+100f*s))
                    %(w+100f*s)-50f*s;
                float size=(float)((3.2+12.5*depth)
                    *(0.75+0.5*ha))*s; // diameter serpihan
                int a=(int)((snow?(34+78*depth):(14+30*depth))
                    *(day?1f:0.82f));
                Bitmap b=flakeSprite(i%3);
                if(b==null)continue;
                p.setAlpha(Math.max(0,Math.min(200,a)));
                tmpRect.set(x-size/2f,y-size/2f,
                            x+size/2f,y+size/2f);
                c.drawBitmap(b,null,tmpRect,p);
            }
            p.setColorFilter(null); p.setAlpha(255);
        }
        // v3.9.9 salju deras (75/86): hembusan menyapu miring
        // terasa, bukan cuma butir jatuh tegak
        if(snow&&inten>0.82f){
            float gustA=(float)Math.max(0,gust)*inten;
            for(int i=0;i<7;i++){
                float y=h*(0.16f+i*0.11f)
                    +(float)Math.sin(nowMs/2600.0+i*1.7)*h*0.012f;
                drawWisp(c,w*0.5f+we*w*0.08f*gustA,y,w*1.02f,
                    h*0.020f,0xFFE6EEF4,
                    (int)(26*inten+34*gustA));
            }
        }
        if(smoothFogF>0.03f){
            for(int i=0;i<5;i++){
                float y=h*(0.48f+i*0.10f)
                    +(float)Math.sin(nowMs/7000.0+i)*h*0.006f;
                drawWisp(c,w*0.5f,y,w*0.95f,h*0.030f,0xFFDCE8F0,
                    (int)(58*smoothFogF));
            }
        }
        // v4.0.0 kelep guntur pindah ke drawOneScene lapis 3
        // (di balik gunung, alpha maks 38%, cooldown 15 dtk);
        // dulu di sini di depan lanskap alpha 168 terlalu
        // menyilaukan dan berkilat terlalu sering.
    }
    // Keyframe elemen dibangun dari terbit/terbenam setempat di draw().
    public void draw(Canvas c,int w,int h,long nowMs,int weatherCode,double tempC,
                     String place,float offsetX,List<Ripple> ripples,boolean showInfo,String mode){
        draw(c,w,h,nowMs,weatherCode,tempC,place,offsetX,ripples,showInfo,mode,-1);
    }
    /** overrideHour >=0 hanya untuk pratinjau interaktif (geser waktu);
     *  wallpaper selalu memakai jam asli setempat. */
    public void draw(Canvas c,int w,int h,long nowMs,int weatherCode,double tempC,
                     String place,float offsetX,List<Ripple> ripples,boolean showInfo,String mode,
                     double overrideHour){
        if(w<=0||h<=0)return; // v3.8.7 surface nol: jangan gambar NaN
        // v4.0.22 audit lanjutan: saveCount awal dipulihkan
        // di finally. Save/clip yang bocor dari sub-draw mana
        // pun (atau exception di tengah frame) tidak lagi
        // mengotori frame berikutnya / unlock canvas.
        int saveCount422=c.getSaveCount();
        try{
        // v3.9.4 simulasi cuaca TIDAK terkunci cuaca asli: chip
        // Salju/Hujan/Kabut/Badai menang atas kode live apa pun
        // yang diteruskan pemanggil (screenshot Wahyu: salju
        // simulasi tidak keluar, preview tetap cuaca asli)
        if(simWeatherCode!=-999)weatherCode=simWeatherCode;
        setSurfaceSize(w,h); // v3.9.1 ukuran nyata + prewarm tertunda
        checkDecodeBucket(); // v3.8.4 audit cache basi ukuran surface
        // v2.9.5 anti-ghosting: Paint dipakai ulang antarframe; alpha/
        // shader/mask sisa frame lalu membuat langit tidak opak dan
        // frame lama tembus (jejak magpie/pesawat/awan berderet).
        frameWindFactor=Float.NaN; frameWindEast=Float.NaN;
        frameCountry=null; frameCloudSet=false;
        frameEffDoy423=Double.NaN; // cache fenologi per frame
        p.reset(); p.setAntiAlias(true); p.setFilterBitmap(true);
        p.setAlpha(255); p.setStyle(Paint.Style.FILL);
        c.drawColor(0xFF0A1626); // bersihkan surface opak tiap frame
        long minuteBucket=nowMs/60000L;
        if(calCache==null||minuteBucket!=calMinute){
            calCache=Calendar.getInstance(); // zona setempat perangkat
            calMinute=minuteBucket;
        }
        Calendar cal=calCache;
        cal.setTimeInMillis(nowMs);
        tempC=LiveLogic.sanitizeTemp(tempC);
        double deviceLat=LiveLogic.sanitizeLat(Weather.lat(ctx));
        double deviceLon=LiveLogic.sanitizeLon(Weather.lon(ctx));
        // v4.0.18 KONTEKS SCENE SATU SUARA: negara, koordinat,
        // zona, jam, tanggal, terbit/tenggelam, dan saat
        // efemeris dihitung sekali di LiveLogic. Chip Korea/
        // Jepang saja mengubah semuanya ke Seoul/Tokyo; terang
        // langit, lampu, matahari, bulan, bintang, dan planet
        // membaca konteks yang sama. Putar tahun pecahan ikut
        // menggeser efemeris kontinu (tanpa lompat batas bulan).
        String effKey=effCountry();
        if(sceneCalCache==null||!effKey.equals(sceneCalKey)){
            sceneCalCache=Weather.sceneCalendar(effKey);
            sceneCalKey=effKey;
        }
        java.util.Calendar sceneCal=sceneCalCache;
        sceneCal.setTimeInMillis(nowMs);
        double sceneRealHour=sceneCal.get(Calendar.HOUR_OF_DAY)
            +sceneCal.get(Calendar.MINUTE)/60.0
            +sceneCal.get(Calendar.SECOND)/3600.0;
        curDoy=sceneCal.get(Calendar.DAY_OF_YEAR);
        double deviceTz=cal.getTimeZone()
            .getOffset(nowMs)/3600000.0;
        frameScene=LiveLogic.sceneContext(effKey,deviceLat,
            deviceLon,deviceTz,nowMs,sceneRealHour,curDoy,
            overrideHour,simDoy,simMonth,simSeason);
        // v4.0.20 SATU SUMBER WAKTU AKTIF: epoch target
        // sceneContext membeku saat jam pratinjau tetap;
        // jangkar offset-nya sekali, lalu effectiveTimeMs
        // maju mengikuti waktu asli. Semua efemeris (matahari,
        // bulan, bintang, planet), jam scene, musim, fase,
        // dan lampu membaca effectiveTimeMs yang sama.
        boolean simTimeActive=overrideHour>=0
            ||(simDoy>=1&&simDoy<=365)||simMonth>0
            ||simSeason!=null;
        scrubOffsetMs420=LiveLogic.resolveScrubOffsetMs(
            scrubOffsetMs420,prevTargetEpoch420,
            frameScene.epochMs,nowMs,simTimeActive);
        prevTargetEpoch420=frameScene.epochMs;
        effectiveTimeMs420=LiveLogic.effectiveTimeMs(nowMs,
            scrubOffsetMs420,simTimeActive);
        frameOffsetX420=offsetX;
        sceneCal.setTimeInMillis(effectiveTimeMs420);
        double hour=sceneCal.get(Calendar.HOUR_OF_DAY)
            +sceneCal.get(Calendar.MINUTE)/60.0
            +sceneCal.get(Calendar.SECOND)/3600.0
            +sceneCal.get(Calendar.MILLISECOND)/3600000.0;
        curDoy=sceneCal.get(Calendar.DAY_OF_YEAR);
        curSceneHour=hour;
        double lat=frameScene.lat, lon=frameScene.lon;
        frameAzLat=lat; frameAzLon=lon;
        frameAzMs=effectiveTimeMs420;
        double[] sunTimesEff=LiveLogic.sunTimesForDoy(
            curDoy+hour/24.0,lat,lon,frameScene.tzOffsetHours);
        double sunrise=sunTimesEff[0];
        double sunset=sunTimesEff[1];
        // Mercusuar tanpa simulasi tanggal: terbit/tenggelam
        // provider lokasi asli tetap dipakai (lebih presisi);
        // Korea/Jepang selalu konteks scene Seoul/Tokyo.
        if(effKey.equals("OTHER")&&simDoy<1&&simMonth==0
                &&simSeason==null){
            int srMin=Weather.sunriseMin(ctx);
            int ssMin=Weather.sunsetMin(ctx);
            if(srMin>0&&ssMin>srMin){
                sunrise=srMin/60.0; sunset=ssMin/60.0;
            }
        }
        // v4.0.40 musim satu negara scene: Mercusuar selalu
        // hujan/kemarau tropis Indonesia walau HP di Korea
        // (chip semi/gugur/dingin dinormalkan), KR/JP selalu
        // empat musim. Tidak ada lagi dua negara sekaligus.
        String effSimSeason=LiveLogic.normalizeSeasonForScene440(
            effKey,simSeason);
        String season=effSimSeason!=null?effSimSeason
            :Weather.sceneSeasonKey(effKey,lat,
                LiveLogic.monthOfDoy(curDoy+hour/24.0));
        // v4.0.23 bobot wash musim kontinu frame ini: chip
        // musim eksplisit = murni musim itu; putar tahun/
        // slider bulan = tanggal pecahan simulasi; asli =
        // tanggal kalender scene pecahan (hari + jam/24),
        // crossfade +-7 hari di batas bulan.
        if(effSimSeason!=null)LiveLogic.seasonWashWeightsForKeyInto(
            effSimSeason,frameSeasonWash423);
        else{
            double washDoy=((simDoy>=1&&simDoy<=365)
                ||simMonth>0)?effDoy():curDoy+hour/24.0;
            // Mercusuar: lintang tropis 0 supaya wash hanya
            // hujan/kemarau, bukan semi/gugur lintang HP
            LiveLogic.seasonWashWeightsInto(washDoy,
                effKey.equals("KR")||effKey.equals("JP")?lat:0.0,
                effKey.equals("KR")||effKey.equals("JP"),
                frameSeasonWash423);
        }
        boolean day=hour>=sunrise&&hour<=sunset;
        sunIsDay=day;
        if(day)sunProg=(hour-sunrise)/Math.max(0.5,sunset-sunrise);
        else{ double nl=(24.0-sunset)+sunrise;
              double since=hour>=sunset?hour-sunset:hour+(24.0-sunset);
              sunProg=since/Math.max(0.5,nl); }
        sunProg=Math.max(0,Math.min(1,sunProg));
        float nightF=smooth((sunrise-0.4-hour)/1.2)+smooth((hour-(sunset+0.4))/1.2);
        nightF=Math.min(1f,nightF);
        boolean cloudy=weatherCode==3||weatherCode==45||weatherCode==48||weatherCode>=51
                ||effCloud()>75;
        // v4.0.0 matriks prioritas (Bagian D) + smoothing (E):
        // target hujan/badai/Hwangsa/awan/angin dihaluskan
        // per-frame, lalu resolusi bentrokan dihitung sekali.
        {
            float tRain=LiveLogic.rainIntensityOf(weatherCode);
            // salju juga membilas debu (seperti hujan)
            boolean snowC=(weatherCode>=71&&weatherCode<=77)
                ||weatherCode==85||weatherCode==86;
            if(snowC)tRain=Math.max(tRain,
                LiveLogic.precipIntensity(weatherCode)*0.8f);
            float tStorm=LiveLogic.stormIntensityOf(weatherCode);
            float tHwangsa;
            if(simHwangsa)tHwangsa=0.88f;
            else if(effKey.equals("KR"))
                tHwangsa=LiveLogic.hwangsaIntensity(
                    Weather.seoulPm10(ctx),Weather.seoulPm25(ctx),
                    Weather.seoulAqi(ctx));
            else tHwangsa=LiveLogic.hwangsaIntensity(
                    Weather.pm10(ctx),Weather.pm25(ctx),
                    Weather.aqi(ctx));
            float tCloud=effCloud()>=0?effCloud()/100f
                :(cloudy?0.9f:0.2f);
            long gap=lastDrawMs400==0?0:nowMs-lastDrawMs400;
            // v4.0.25 audit berkedip hebat: dulu gap>4 dtk =
            // snap smoothing 100% tiap frame; bila interval
            // draw idle rutin >4 dtk semua smoothing mati
            // permanen dan tiap refresh melompat ke data
            // mentah. Sekarang hanya frame pertama/reset
            // eksplisit yang snap; gap besar mengejar lewat
            // dt terbatas di WeatherSmoother. visibleSince
            // hanya reset sesudah jeda panjang (layar mati).
            if(gap>60000)visibleSinceMs400=nowMs;
            boolean instant=snapSmoother400||lastDrawMs400==0;
            snapSmoother400=false;
            smoother400.update(tRain,tStorm,tHwangsa,tCloud,
                (float)(Weather.windSpeed(ctx)/3.6),windEast(),
                nightF,gap/1000.0,instant,
                simCloud!=-999?4f:1f); // sim: chip langsung terasa
            lastDrawMs400=nowMs;
            frameEffHwangsa=smoother400.getEffectiveHwangsa();
            frameHideWild=smoother400.shouldHideWildlifeAndAircraft();
            frameCelestial=smoother400.celestialAlpha;
            frameCloudPct425=smoother400.cloudCover*100f;
            frameLampBoost=Math.max(0f,
                Math.min(1f,smoother400.lampGlow-nightF));
            // v4.0.4 faktor paket kecil sekali per frame
            boolean simWx404=simWeatherCode!=-999;
            frameAnticip404=simWx404?0f:LiveLogic.anticipationFactor(
                Weather.pressureTrend3h(ctx),
                Weather.precipProb(ctx),Weather.rainNextHour(ctx));
            frameClear404=simWx404?0f:LiveLogic.clearingFactor(
                Weather.pressureTrend3h(ctx),Weather.precipProb(ctx));
            if(weatherCode>=51)frameAnticip404=0f; // sudah hujan
            float wetT=LiveLogic.wetnessFactor(weatherCode,
                simDew?20:Weather.minutesSinceRainEnd(ctx),
                tempC,Weather.uvIndex(ctx),Weather.windSpeed(ctx));
            // v4.0.25 anticip/clear/wet dismoothing seperti
            // faktor lain (dulu mentah per refresh: cf geser
            // +-0,38 dan overlay basah muncul/hilang seketika)
            if(smoothAnticip425<0){
                smoothAnticip425=frameAnticip404;
                smoothClear425=frameClear404;
                smoothWet425=wetT;
            }else{
                float kk=(float)(1.0-Math.exp(
                    -Math.min(750,Math.max(0,gap))/1800.0));
                smoothAnticip425+=(frameAnticip404-smoothAnticip425)*kk;
                smoothClear425+=(frameClear404-smoothClear425)*kk;
                smoothWet425+=(wetT-smoothWet425)*kk;
            }
            frameAnticip404=smoothAnticip425;
            frameClear404=smoothClear425;
            frameWet404=smoothWet425;
            frameEclipse404=simEclipse404?1f
                :LiveLogic.lunarEclipseFactor(effectiveTimeMs420);
            // lampu menyala sedikit lebih awal saat langit
            // mengancam hujan di senja (antisipasi halus)
            if(frameAnticip404>0.25f&&nightF<0.6f)
                frameLampBoost=Math.max(frameLampBoost,
                    frameAnticip404*0.22f*(1f-nightF));
        }
        // v2.7.12: faktor cuaca dismoothing eksponensial ~2,5 dtk agar
        // awan gelap/hujan/petir masuk-keluar bertahap, tidak mendadak.
        {
            // v4.0.25 target awan kontinu satu sumber persen
            // awan (dulu biner cloudy>75% vs celestial kontinu
            // bergerak berlawanan = denyut)
            float tCloud=effCloud()>=0
                ?LiveLogic.ramp01(effCloud(),25f,92f)
                :(cloudy?1f:weatherCode==2?0.45f:0f);
            if(weatherCode==3||weatherCode==45||weatherCode==48
                    ||weatherCode>=51)
                tCloud=Math.max(tCloud,0.85f);
            float tRain=((weatherCode>=51&&weatherCode<=67)||(weatherCode>=80&&weatherCode<=82)||weatherCode>=95)?1f
                    :("rainy".equals(simSeason)?0.7f:0f); // v3.9.3 musim hujan terasa
                // v3.5.8 hujan intensitas tinggi (63/81 sedang-tinggi
                // sebagian, 65/67/82/95 penuh) -> kelep guntur difus
                float tStorm=(weatherCode>=95||weatherCode==65||weatherCode==67||weatherCode==82)?1f
                        :(weatherCode==63||weatherCode==81)?0.55f:0f;
            float tFog=(weatherCode==45||weatherCode==48)?1f:0f;
            // v3.8.7 smooth cuaca NaN diinisialisasi ulang seperti
            // angin (dulu sekali NaN = permanen sampai proses mati)
            if(smoothCloudF<0||Float.isNaN(smoothCloudF)||Float.isNaN(smoothRainF)
                    ||Float.isNaN(smoothStormF)||Float.isNaN(smoothFogF)){
                smoothCloudF=tCloud; smoothRainF=tRain; smoothStormF=tStorm; smoothFogF=tFog; }
            else{
                // v4.0.25 dt dibatasi 750 ms: gap 4 dtk dulu
                // k=0,80 nyaris snap ke target biner
                double dt=Math.max(0,Math.min(750,nowMs-lastSmoothMs));
                // v3.9.3 simulasi pratinjau: transisi 0,35 dtk
                // supaya pilihan chip langsung keluar; cuaca
                // asli tetap bertahap 2,5 dtk anti lompat.
                double k=1.0-Math.exp(-dt/(simCloud!=-999?350.0:2500.0));
                smoothCloudF+=(tCloud-smoothCloudF)*(float)k;
                smoothRainF+=(tRain-smoothRainF)*(float)k;
                smoothStormF+=(tStorm-smoothStormF)*(float)k;
                smoothFogF+=(tFog-smoothFogF)*(float)k;
            }
            // v3.4.9 parameter cuaca lain dismoothing konstanta waktu
            // berbeda (angin 1,4 dtk, arah 2,2 dtk, suhu/lembap 6 dtk,
            // visibilitas 4 dtk, lapisan awan 3 dtk): refresh data
            // tidak pernah membuat gerak/warna melompat.
            {
                // v3.5.9 delta-time clamp (zero-jank sesudah layar
                // mati) + tanpa alokasi lambda/array per frame
                double dtS=lastSmoothMs==0?0.016
                    :LiveLogic.clampDeltaSeconds(nowMs-lastSmoothMs);
                double wKmh=LiveLogic.sanitizeWind(Weather.windSpeed(ctx));
                double wDir=Math.toRadians(
                    LiveLogic.sanitizeWindDir(Weather.windDir(ctx)));
                float tx=(float)-Math.sin(wDir), ty=(float)Math.cos(wDir);
                if(simWeatherCode!=-999){ // v4.0.20 chip cuaca
                    // otoritatif juga untuk angin: badai/hujan
                    // deras terasa di ranting, daun, awan
                    wKmh=LiveLogic.simWindKmhForCode420(simWeatherCode);
                    tx=0.72f; ty=0.69f;
                }
                if(simWindKmh425>=0){ // v4.0.25 chip angin
                    // menang atas angin chip cuaca/asli
                    wKmh=simWindKmh425; tx=0.72f; ty=0.69f;
                }
                double tTemp=LiveLogic.sanitizeTemp(Weather.temp(ctx));
                if(Float.isNaN(smoothWindKmh)||Float.isNaN(smoothWindX)
                        ||Float.isNaN(smoothWindY)||Float.isNaN(smoothTempF)
                        ||Float.isNaN(rippleDrift))
                    smoothWindKmh=-1f; // inisialisasi ulang di bawah
                int tHum=Weather.humidity(ctx);
                double tVis=Weather.visibilityKm(ctx);
                // v4.0.6 METAR bandara silang-periksa kabut
                // scene KR/JP (bukan simulasi chip)
                if(simCloud==-999&&(effKey.equals("KR")
                        ||effKey.equals("JP")))
                    tVis=LiveLogic.effectiveVisibilityKm(tVis,
                        Weather.metarVisKm406(ctx),
                        nowMs-Weather.metarAt406(ctx));
                int cl=Weather.cloudLow(ctx), cm=Weather.cloudMid(ctx),
                    ch=Weather.cloudHigh(ctx);
                if(simCloud!=-999){ // v3.9.3 lapisan ikut chip, bukan live
                    cl=simCloud; cm=(int)(simCloud*0.8); ch=(int)(simCloud*0.5);
                }
                if(smoothWindKmh<0){
                    for(int i=0;i<cloudDrift.length;i++)
                        if(Float.isNaN(cloudDrift[i]))cloudDrift[i]=0.12f+i*0.2f;
                    if(Float.isNaN(rippleDrift))rippleDrift=0f;
                    smoothWindKmh=(float)wKmh; smoothWindX=tx; smoothWindY=ty;
                    smoothTempF=(float)tTemp;
                    smoothHumidF=tHum>=0?tHum:65f;
                    smoothVisKm=tVis>0?(float)tVis:20f;
                    smoothCloudLow=cl>=0?cl/100f:Math.max(0f,smoothCloudF);
                    smoothCloudMid=cm>=0?cm/100f:Math.max(0f,smoothCloudF)*0.7f;
                    smoothCloudHigh=ch>=0?ch/100f:Math.max(0f,smoothCloudF)*0.4f;
                }else{
                    smoothWindKmh+=(float)((wKmh-smoothWindKmh)*(1.0-Math.exp(-dtS/(simWeatherCode!=-999?0.45:1.4))));
                    smoothWindX+=(float)((tx-smoothWindX)*(1.0-Math.exp(-dtS/2.2)));
                    smoothWindY+=(float)((ty-smoothWindY)*(1.0-Math.exp(-dtS/2.2)));
                    smoothTempF+=(float)((tTemp-smoothTempF)*(1.0-Math.exp(-dtS/6.0)));
                    if(tHum>=0)smoothHumidF+=(float)((tHum-smoothHumidF)*(1.0-Math.exp(-dtS/6.0)));
                    if(tVis>0)smoothVisKm+=(float)((tVis-smoothVisKm)*(1.0-Math.exp(-dtS/4.0)));
                    if(cl>=0)smoothCloudLow+=(float)((cl/100.0-smoothCloudLow)*(1.0-Math.exp(-dtS/3.0)));
                    if(cm>=0)smoothCloudMid+=(float)((cm/100.0-smoothCloudMid)*(1.0-Math.exp(-dtS/3.0)));
                    if(ch>=0)smoothCloudHigh+=(float)((ch/100.0-smoothCloudHigh)*(1.0-Math.exp(-dtS/3.0)));
                }
                // v3.5.3 integrasi gerak awan + riak dari angin asli:
                // kecepatan sebanding km/jam (dibatasi 42), arah dari
                // vektor angin terhaluskan, hembusan memodulasi +-28%.
                // Lapisan tinggi bergerak lebih cepat dari lapisan
                // rendah. dt dibatasi 0,25 dtk di atas, jadi sesudah
                // layar mati lama awan tidak melompat.
                double gustMul=1.0+0.28*gustNoise(nowMs,3.0);
                double kmh=Math.max(0,smoothWindKmh);
                double base=(0.00045+Math.min(kmh,42.0)*0.00021)*gustMul;
                
                for(int i=0;i<cloudDrift.length;i++){
                    cloudDrift[i]+=(float)(smoothWindX*base
                        *LAYER_SPD[i]*dtS);
                    cloudDrift[i]=(float)((cloudDrift[i]%1.5+1.5)%1.5);
                }
                rippleDrift+=(float)(smoothWindX
                    *(0.004+Math.min(kmh,42.0)*0.0016)*gustMul*dtS);
                rippleDrift=(rippleDrift%1f+1f)%1f;
            }
            lastSmoothMs=nowMs;
        }
        float par=0f; // tanpa parallax: lukisan diam
        String shown;
        float waterWeight=0f;
        double noon=(sunrise+sunset)/2.0;
        double elev=day?Math.sin(Math.PI*sunProg):-Math.sin(Math.PI*sunProg)*0.7;
        if(mode!=null&&!mode.equals("auto")){
            shown=mode;
            drawAmbience(c,bmp(mode,w),w,h,par,nowMs,255,
                seasonFilterCached(frameSeasonWash423,cloudyF423(),elev),mode);
            if(mode.startsWith("element-water"))waterWeight=1f;
            if(nightF>0&&!mode.startsWith("element-water")){
                p.setColor(alpha(0xFF0A1E3C,(int)(52*nightF))); c.drawRect(0,0,w,h,p);}
        }else{
            // v1.7 SATU gambar yang sama siang & malam: pemandangan tetap,
            // matahari berjalan naik-turun, malam diganti bulan berjalan.
            // Tidak ada lagi siang hutan / malam danau berganti gambar.
            shown="scene";
            // v3.9.9 Modul 5: akumulasi salju mengikuti
            // intensitas + suhu efektif (chip simulasi memakai
            // suhu simulasinya); dt nyata termasuk layar mati
            // (dibatasi 6 jam di LiveLogic) supaya bangun tidur
            // tumpukan sudah sesuai cuaca selama itu.
            {
                float tgt=LiveLogic.snowAccumTarget(weatherCode,tempC);
                if(snowAccum<0||snowAccumLastMs==0){
                    // v4.0.4 tumpukan persisten: proses dibunuh
                    // sistem lalu mulai lagi, riwayat dilanjutkan
                    // dari simpanan + langkah waktu selama mati
                    float saved=Weather.snowAccumSaved(ctx);
                    long savedAt=Weather.snowAccumSavedAt(ctx);
                    if(simWeatherCode==-999&&saved>=0&&savedAt>0
                            &&nowMs>savedAt)
                        snowAccum=LiveLogic.snowAccumStep(saved,tgt,
                            (nowMs-savedAt)/1000.0,tempC,weatherCode);
                    else snowAccum=simWeatherCode!=-999?tgt*0.35f:tgt;
                }else snowAccum=LiveLogic.snowAccumStep(snowAccum,tgt,
                    (nowMs-snowAccumLastMs)/1000.0,tempC,weatherCode);
                snowAccumLastMs=nowMs;
                if(simWeatherCode==-999
                        &&nowMs-snowSaveAt404>60000L){
                    snowSaveAt404=nowMs;
                    Weather.saveSnowAccum(ctx,snowAccum,nowMs);
                }
            }
            drawOneScene(c,w,h,nowMs,hour,sunrise,sunset,season,cloudy,weatherCode,frameAzMs);
            waterWeight=nightF; // bintang hanya saat malam
        }
        if(smoothCloudF>0.02f){ // v2.9.0 gelapan mendung bergradasi 5-stop + dither
            // v4.0.25 anggaran dim total: overlay mendung
            // mengecil saat badai/hujan (tint gloom langit +
            // lanskap sudah menggelapkan, jangan ditumpuk)
            int ca=(int)(15*smoothCloudF
                *(1f-0.55f*Math.max(smoothStormF,smoothRainF)));
            // v4.0.38 profil alpha smoothstep (dulu 5 stop
            // garis lurus bertepi pita horizontal)
            p.setDither(true);
            p.setShader(new LinearGradient(0,0,0,h,
                LiveLogic.alphaProfile438(0xFF35434F,ca,33,0),
                LiveLogic.evenStops438(33),
                Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h,p); p.setShader(null); p.setDither(false);
        }
        if(smoothFogF>0.02f){ // v2.9.0 kabut 3 pita, alpha fade atas-bawah
            float[] bandY={0.44f,0.60f,0.76f};
            for(int i=0;i<3;i++){
                float y0=h*(bandY[i]-0.13f), y1=h*(bandY[i]+0.13f);
                // v4.0.38 profil lonceng smoothstep + peak
                // diturunkan (dulu 86: pita kabut terbaca
                // strata horizontal di langit kelabu)
                int fa=(int)((56-i*9)*smoothFogF);
                p.setDither(true);
                p.setShader(new LinearGradient(0,y0,0,y1,
                    LiveLogic.alphaProfile438(0xFFE0E8EB,fa,33,1),
                    LiveLogic.evenStops438(33),
                    Shader.TileMode.CLAMP));
                c.drawRect(0,y0,w,y1,p); p.setShader(null); p.setDither(false);
                // v4.0.41 Korea helai kabut dipecah pendek
                // bergeser (bukan satu pita 0,98w lurus)
                if(effKey.equals("KR")){
                    for(int k=0;k<3;k++)
                        drawWisp(c,w*(0.22f+0.28f*k),
                            h*bandY[i]+(k-1)*h*0.010f,w*0.46f,
                            h*0.022f,0xFFEAF2F4,
                            (int)(40*smoothFogF));
                }else drawWisp(c,w*0.5f,h*bandY[i],w*0.98f,
                    h*0.026f,0xFFEAF2F4,(int)(52*smoothFogF));
            }
        }
        if(mode!=null&&!mode.equals("auto"))
            drawStars422(c,w,h,nowMs,elev,weatherCode,lat,lon);
        // Terang mengikuti tinggi matahari setempat secara halus;
        // tanpa cakram/glow yang berjalan melintasi layar.
        if(mode!=null&&!mode.equals("auto")){
            float dim=1f-0.6f*cloudyF423(); // kontinu, dulu lompat 1->0,4
            int a=(int)(30*dim*Math.max(0.15,Math.min(1,(elev+0.3)/1.2)));
            int col=sunIsDay?0xFFFFE3A3:0xFFDCE9FF;
            p.setShader(new LinearGradient(0,0,0,h*0.6f,
                new int[]{alpha(col,a),alpha(col,0)},null,Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h*0.6f,p); p.setShader(null);
        }
        // musim setempat: partikel & wash halus.
        // v4.0.23 semua terbobot kontinu frameSeasonWash423
        // (crossfade +-7 hari di batas bulan): wash layar
        // penuh, tanah salju, pollen, dan daun gugur/semi
        // memudar-masuk bertahap, tidak pop tengah malam
        // batas bulan. Nilai murni per musim sama persis.
        boolean fourSeason=effKey.equals("KR")||effKey.equals("JP");
        float washSpring=frameSeasonWash423[LiveLogic.SEASON_SPRING];
        float washAutumn=frameSeasonWash423[LiveLogic.SEASON_AUTUMN];
        float washSummerDry=frameSeasonWash423[LiveLogic.SEASON_SUMMER]
            +frameSeasonWash423[LiveLogic.SEASON_DRY];
        float washWinter=frameSeasonWash423[LiveLogic.SEASON_WINTER];
        // v4.0.40 daun semi/gugur beterbangan di Mercusuar
        // DIBUANG (sisa musim lintang HP Korea); tropis hanya
        // pollen kemarau + wash hujan di bawah ini.
        int seasonWash=LiveLogic.seasonWashColorAlpha(
            frameSeasonWash423);
        if((seasonWash>>>24)>0){
            p.setColor(seasonWash); c.drawRect(0,0,w,h,p);
        }
        if(washSummerDry>0.01f){
            // v3.9.6 pollen hilang saat hujan/badai (dulu tetap
            // beterbangan di tengah hujan seperti kunang-kunang)
            for(int i=0;smoothRainF<0.05f&&i<36;i++){
                float x=LiveLogic.fallPos(nowMs,0.006,w+40,i*97.1)-20;
                float y=((i*71.9f+(float)Math.sin(nowMs/1500.0+i)*18)%h);
                p.setColor(alpha(0xFFFFF2C4,(int)((36+(i%4)*14)
                    *(1f-nightF)*washSummerDry))); // pollen siang saja
                c.drawCircle(x,y,(1.1f+(i%3)*0.7f)*(w/1080f),p);
            }
        }
        if(washWinter>0.01f&&fourSeason){
            // tanah bersalju musim dingin: hanya darat KR/JP, mulai
            // rendah & tipis agar tidak mencuci laut/pohon (audit v2.9.5)
            p.setShader(new LinearGradient(0,h*0.84f,0,h,
                new int[]{alpha(0xFFE8F2FA,0),
                    alpha(0xFFE8F2FA,
                        (int)((day?58:34)*washWinter))},
                null,Shader.TileMode.CLAMP));
            c.drawRect(0,h*0.84f,w,h,p); p.setShader(null);
        }
        // awan tipis elegan: helai pipih bertepi pudar, melayang
        // sangat perlahan (menit). v2.0 membuang oval besar bertepi
        // keras v1.8/v1.9 yang ditandai pengguna ("ini apa wkwkw").
        int cloudPct=effCloud();
        if(smoothCloudF>0.03f){
            int bands=5;
            // v3.9.6 dek awan badai/hujan: slate gelap tebal,
            // bukan helai putih cerah di atas langit gloomy
            int col=smoothStormF>0.25f?(day?0xFF39434E:0xFF222C37)
                :smoothRainF>0.25f?(day?0xFF67737F:0xFF3D4A57)
                :day?(smoothCloudF>0.6f?0xFFC3CED6:0xFFFFFFFF):0xFF8FA2B5;
            // v3.4.9 lapisan awan nyata: tinggi=tipis cepat di atas,
            // sedang di tengah, rendah=tebal lambat di bawah
            float[] layerW={Math.max(0f,smoothCloudHigh),
                            Math.max(0f,smoothCloudHigh)*0.8f
                                +Math.max(0f,smoothCloudMid)*0.4f,
                            Math.max(0f,smoothCloudMid),
                            Math.max(0f,smoothCloudMid)*0.5f
                                +Math.max(0f,smoothCloudLow)*0.6f,
                            Math.max(0f,smoothCloudLow)};
            for(int i=0;i<bands;i++){
                float lw=layerW[i];
                if(lw<0.04f&&smoothCloudF<0.5f)continue;
                // v3.5.3 posisi awan dari drift terintegrasi angin
                // asli (kecepatan km/jam, arah vektor, hembusan);
                // komponen utara-selatan menggeser pita sedikit.
                float y=h*(0.09f+i*0.105f)
                    +(float)Math.sin(nowMs/24000.0+i*1.7)*h*0.004f
                    +smoothWindY*h*0.010f*(i<2?1f:0.6f);
                float drift=(cloudDrift[i]-0.25f)*w;
                // v4.0.38 alpha pita awan diturunkan ~1/3:
                // 5 pita sejajar terlalu pekat terbaca
                // strata horizontal di atas gradasi langit
                int a=(int)((6+56*Math.max(lw,smoothCloudF*0.55f)
                    +46*smoothStormF+22*smoothRainF)
                    *(1f-i*0.10f)); // v3.4.9 alpha per lapisan awan
                for(int k=0;k<3;k++){
                    float cx=drift+w*(k*0.27f+((i*37+k*13)%10)*0.011f);
                    float len=w*(0.36f+0.09f*((i+k)%3));
                    float thick=h*((0.009f+0.020f*lw
                        +0.016f*smoothStormF+0.007f*smoothRainF)
                        +0.004f*((i+2*k)%3));
                    float cy=y+(k-1)*h*0.017f;
                    // salinan tiling -1,5w: wrap mulus tanpa pop
                    for(float copy=0f;copy>=-1.5f;copy-=1.5f){
                        float ccx=cx+copy*w;
                        if(ccx<-0.55f*w||ccx>1.55f*w)continue;
                        // v4.0.40 Korea: pita generik hanya alas
                        // sangat tipis; bentuk awan dari sistem
                        // klasifikasi genus di bawah (tidak lagi
                        // wisp+cirrus+kumulus+plate bertumpuk)
                        // v4.0.44 Korea pita generik DILEWATI
                        // total (dulu alas 30%): 5 pita sejajar
                        // ini ikut membentuk strata kotak di
                        // screenshot Wahyu; Korea cukup awan
                        // klasifikasi genus satu sistem
                        if(!effKey.equals("KR"))
                            drawWisp(c,ccx,cy,len*1.25f,thick,col,
                                     Math.max(0,a-k*4));
                        // v4.0.28 DESAIN ULANG awan: kumulus
                        // berstruktur — dasar datar abu teduh,
                        // menara gumpalan bertumpuk makin kecil
                        // ke atas, puncak kena cahaya sisi
                        // matahari, tepi perak (silver lining)
                        // saat senja. Lapisan tinggi = cirrus
                        // helai melengkung tipis. Ikut drift
                        // angin asli, alpha kontinu per lapisan.
                        if(i<2&&!effKey.equals("KR")){ // cirrus (non-Korea; Korea genus)
                            // v4.0.35 garis-garis di atas Namsan
                            // (video Wahyu): helai putih ini dulu
                            // tetap terang saat berawan/hujan/
                            // salju. Sekarang memudar hilang
                            // mengikuti tutupan awan+presipitasi,
                            // lebih tipis, warna menyatu langit.
                            float precip435=Math.max(smoothRainF,
                                Math.max(smoothStormF,
                                (weatherCode>=71&&weatherCode<=77)
                                ||weatherCode==85||weatherCode==86
                                ?1f:0f));
                            int ca3=Math.max(0,(int)(a
                                *LiveLogic.cirrusStreak435(
                                    smoothCloudF,precip435)));
                            // v4.0.36 diperhalus: helai feather
                            // 5 lapis sapuan makin lebar+transparan
                            // (bukan 2 garis tegas), inti sangat
                            // tipis, warna menyatu langit
                            if(ca3>0){
                                int cirCol=day?0xFFF2F7F9:0xFFAFC3D4;
                                float[] cw436={0.34f,0.25f,0.17f,
                                    0.10f,0.05f};
                                float[] ca436={0.16f,0.24f,0.36f,
                                    0.55f,0.80f};
                                p.setStyle(Paint.Style.STROKE);
                                p.setStrokeCap(Paint.Cap.ROUND);
                                for(int q=0;q<5;q++){
                                    float yy=cy+(q-2)*thick*0.10f;
                                    p.setStrokeWidth(Math.max(1f,
                                        thick*cw436[q]));
                                    p.setColor(alpha(cirCol,
                                        Math.max(0,(int)(ca3
                                            *ca436[q]))));
                                    lowerPath413.reset();
                                    lowerPath413.moveTo(
                                        ccx-len*0.5f,yy);
                                    lowerPath413.quadTo(ccx,
                                        yy-thick*0.55f,
                                        ccx+len*0.5f,
                                        yy+thick*0.18f);
                                    c.drawPath(lowerPath413,p);
                                }
                            }
                            p.setStyle(Paint.Style.FILL);
                        }else if(!effKey.equals("KR")&&smoothStormF<=0.25f){
                            int ca2=Math.max(0,(int)(a*1.15f));
                            float sunSide=sunProg<0.5f?-1f:1f;
                            int baseCol=day?0xFFA8BCC9:0xFF46586A;
                            int midCol=day?0xFFDCE8F0:0xFF6E8296;
                            int topCol=day?0xFFFFFFFF:0xFF9FB4C6;
                            // dasar datar teduh
                            drawWisp(c,ccx,cy+thick*0.62f,
                                len*0.88f,thick*0.80f,baseCol,
                                ca2*2/3);
                            // gumpalan bertumpuk deterministik
                            for(int q=0;q<6;q++){
                                float u=q/5f;
                                float px=ccx+(u-0.5f)*len*0.72f;
                                float dome=(float)Math.sin(
                                    Math.PI*u);
                                float py=cy-thick*(0.15f
                                    +0.85f*dome);
                                float pr=len*(0.16f+0.13f*dome);
                                drawWisp(c,px,py,pr,thick*1.25f,
                                    midCol,ca2);
                                drawWisp(c,px+sunSide*pr*0.22f,
                                    py-thick*0.38f,pr*0.72f,
                                    thick*0.95f,topCol,ca2);
                            }
                            // menara puncak tengah
                            drawWisp(c,ccx,cy-thick*1.05f,
                                len*0.30f,thick*1.05f,topCol,
                                ca2*3/4);
                            // silver lining senja sisi matahari
                            float silC=(float)LiveLogic
                                .namsanSilhouette409(elev);
                            if(silC>0.03f)
                                drawWisp(c,ccx+sunSide*len*0.30f,
                                    cy-thick*0.55f,len*0.42f,
                                    thick*0.55f,0xFFFFB878,
                                    (int)(ca2*0.55f*silC));
                        }
                        // inti helai sedikit lebih terang, tetap
                        // tipis; v4.0.41 Korea dilewati: inti
                        // panjang ini ikut membentuk pita/kotak
                        // horizontal di atas awan genus
                        if(!effKey.equals("KR"))
                            drawWisp(c,ccx,cy-h*0.003f,len*0.7f,
                                thick*0.55f,col,
                                Math.max(0,a-k*4)/2);
                    }
                }
            }
        }
        // v3.9.6 presipitasi natural (rombak atas koreksi Wahyu:
        // salju seperti kunang-kunang, hujan tidak natural,
        // badai kurang gloomy): mesin berlapis kedalaman di
        // drawPrecipitation396 — salju lembut matte, gerimis
        // berkabut, hujan rain-shaft + cipratan, badai dek awan
        // gelap + kelep guntur tak beraturan.
        // v4.0.37 awan plate detail di atas helai/kumulus
        // vektor, di bawah presipitasi/pesawat/dahan/hari libur.
        // v4.0.40 Korea awan klasifikasi interaktif vektor;
        // plate awan detail437 tidak digambar di Korea lagi
        // (dobel tempelan di atas awan vektor)
        if(effKey.equals("KR"))
            drawCloudGenus440(c,w,h,nowMs,elev,weatherCode,day);
        else drawCloudDetail437(c,w,h,nowMs,hour,elev,weatherCode);
        drawPrecipitation396(c,w,h,nowMs,weatherCode,season,nightF,day);
        // v4.0.0 Hwangsa Baram: kabut debu + partikel debu
        // kering (maks 60), sudah dibilas hujan di prioritas
        if(frameEffHwangsa>0.02f)
            drawHwangsa400(c,w,h,nowMs,nightF);
        // v4.0.0 tetesan ranting (drip, maks 6) saat/setelah hujan
        if(effKey.equals("KR"))drawBranchDrip400(c,w,h,nowMs);
        // v3.9.9 tumpukan salju di permukaan (di atas lanskap,
        // di bawah dahan/hari libur) + ilalang eoksae puncak gugur
        if(effKey.equals("KR")||effKey.equals("JP"))
            drawSnowAccumulation399(c,w,h,effKey,nightF);
        if(effKey.equals("KR"))drawEoksae399(c,w,h,nowMs,nightF);
        // Pesawat radar asli melintas sesekali di langit
        // atas. Korea sudah digambar di lapisan langit
        // drawOneScene SEBELUM lanskap/Namsan (semua pesawat
        // di belakang menara, koreksi Wahyu v4.0.41), jadi
        // di sini hanya Jepang/Mercusuar yang urutannya
        // tidak diubah.
        if(!effKey.equals("KR")){
            drawPlane(c,w,h,nowMs,day,weatherCode);
            // v4.0.25 heli sesekali
            drawSkyVehicles(c,w,h,nowMs,day,weatherCode,effKey);
        }
        // v3.1 z-order koreksi: pohon interaktif dulu, lentera batu
        // kanan foreground DI DEPAN pohon (di dalam drawJapanTrees),
        // baru magpie/blekok paling depan. Tanpa kartu info.
        if(effKey.equals("KR"))drawKoreaBranch(c,w,h,nowMs,season,nightF); // dahan hanya pojok kiri atas
        if(effKey.equals("JP"))drawJapanTrees(c,w,h,nowMs,season,nightF); // sakura musiman + lentera depan
        drawMagpieCrane(c,w,h,nowMs,hour,weatherCode,nightF);
        drawV26Extras(c,w,h,nowMs,hour,weatherCode,season,nightF);
        int aqiNow=Weather.aqi(ctx);
        if(aqiNow>80&&frameEffHwangsa<=0.25f
                &&weatherCode!=0&&weatherCode!=1){ // cerah: tanpa haze kotak
            // kabut asap kota AQI live; saat Hwangsa pekat
            // kabut debunya sendiri yang tampil (tidak dobel)
            // memudar mengikuti smoothCloudF: dulu gerbang
            // kode 0/1 membuat haze muncul/hilang seketika
            // (alpha s.d. 42) saat kode cuaca berganti.
            int ha=(int)(Math.min(26,(aqiNow-80)*0.30) // v4.0.25 anti tumpuk dim
                *clamp01((smoothCloudF-0.05f)/0.40f)
                *(1f-0.6f*Math.max(smoothStormF,smoothRainF)));
            p.setShader(new LinearGradient(0,h*0.25f,0,h,
                new int[]{alpha(0xFF9A8F7A,0),alpha(0xFF9A8F7A,ha)},
                null,Shader.TileMode.CLAMP));
            c.drawRect(0,h*0.25f,w,h,p); p.setShader(null);
        }
        drawSailfishGrain(c,w,h,nowMs,nightF);
        drawHoliday(c,w,h,nowMs,hour,nightF,weatherCode);
        // v4.0.23 efek sentuh DIBUANG (permintaan Wahyu)
        drawWet404(c,w,h,nowMs,nightF);
        int dim=Weather.dimPercent(ctx);
        // sensor cahaya dibuang v4.0.21: tidak ada dim lux;
        // hanya peneduh manual dimPercent pilihan pengguna.
        if(dim>0){ p.setColor(alpha(0xFF000000,(int)(255*dim/100.0)));
            c.drawRect(0,0,w,h,p); }
        // v2.9.3: kartu info di wallpaper dihapus (panel aplikasi tetap)
        if(showInfo){
            String hh=String.format(Locale.ROOT,"%02d:%02d",
                (int)hour,(int)((hour%1)*60));
            String shortPlace=place==null?"":place;
            int comma=shortPlace.indexOf(',');
            if(comma>0)shortPlace=shortPlace.substring(0,comma).trim();
            if(shortPlace.length()>22)shortPlace=shortPlace.substring(0,22).trim()+"…";
            int cc=effCloud();
            String l1=hh+" · "+shortPlace+" · "+Math.round(tempC)+"° "+label(weatherCode)
                +(cc>=0?" · awan "+cc+"%":"")
                +(simPlane==1?" · ✈ simulasi"
                    :simPlane==0&&Weather.flightFresh(ctx)
                        ?" · ✈ "+Weather.flightCallsign(ctx):"");
            double mf=effMoonFraction(frameAzMs);
            // v3.9.4 label musim mengikuti simulasi/slider bulan
            // (di video Wahyu label tetap "Musim dingin" padahal
            // ranting gugur/sakura semi yang tampil)
            String l2=(simDoy>=1&&simDoy<=365)
                ?Weather.sceneSeasonLabel(effCountry(),lat,
                    LiveLogic.monthOfDoy(simDoy))
                :(simMonth>=1&&simMonth<=12)
                ?Weather.sceneSeasonLabel(effCountry(),lat,simMonth)
                :simSeason!=null
                ?Weather.sceneSeasonLabel(effCountry(),lat,
                    simSeason.equals("spring")?4:simSeason.equals("summer")?7
                    :simSeason.equals("autumn")?10:simSeason.equals("winter")?1
                    :sceneCal.get(Calendar.MONTH)+1)
                :Weather.sceneSeasonLabel(effCountry(),lat,sceneCal.get(Calendar.MONTH)+1);
            l2=l2+" · "+moonPhaseNameFrac(mf)+" "
                +Math.round((1-Math.cos(2*Math.PI*mf))/2*100)+"%"
                +" · "+Weather.landscapeLabel(effCountry());
            // v4.0.43 scrim bawah LOKAL saja di area teks
            // info (0,86h ke bawah, alpha maks 100): bukan
            // wash abu-abu global, HUD tetap terbaca.
            p.setDither(true);
            p.setShader(new LinearGradient(0,h*0.86f,0,h,
                new int[]{alpha(0xFF0A0F19,0),alpha(0xFF0A0F19,100)},
                null,Shader.TileMode.CLAMP));
            c.drawRect(0,h*0.86f,w,h,p); p.setShader(null);
            p.setDither(false);
            p.setTypeface(TF_LIGHT423);
            p.setShadowLayer(8,0,2,0x99000000);
            p.setColor(alpha(0xFFFFFFFF,228));
            float size=w*0.034f;
            p.setTextSize(size);
            float avail=w*0.86f; // margin kiri+kanan: teks tidak pernah kepotong tepi
            float maxW=Math.max(p.measureText(l1),p.measureText(l2));
            if(maxW>avail)p.setTextSize(Math.max(w*0.020f,size*(avail/maxW)));
            float x=w*0.07f, y2=h*0.965f;
            c.drawText(l2,x,y2,p);
            c.drawText(l1,x,y2-p.getTextSize()*1.45f,p);
            p.clearShadowLayer();
        }
        }finally{
            // flagDim383 global: exception di tengah bendera
            // tidak boleh meredupkan line383/poly383 frame
            // berikutnya (dipakai apartemen/Namsan/dermaga).
            flagDim383=1f;
            try{ c.restoreToCount(saveCount422); }
            catch(Throwable ignored422){}
        }
    }


    /** v3.4.8 halo bulan TIPIS: cincin 22 derajat sangat samar di
     *  langit malam lembap/berawan tipis (kristal es cirrus), hanya
     *  bila bulan cukup terang; hujan/badai/mendung pekat = hilang.
     *  Bukan lingkaran translusen kasar: pita radial bergradasi. */

    /** v4.0.4 kebasahan sesudah hujan yang mengering
     *  bertahap: permukaan bawah lebih gelap + kilap halus
     *  di jalur/tanah. BUKAN genangan (sudah ditolak). */
    private void drawWet404(Canvas c,int w,int h,long nowMs,
            float nightF){
        if(frameWet404<=0.03f)return;
        float dayF=1f-nightF;
        p.setDither(true);
        p.setShader(new LinearGradient(0,h*0.72f,0,h,
            new int[]{alpha(0xFF14202C,0),
                alpha(0xFF14202C,(int)(30*frameWet404
                    *(1f-0.45f*nightF)))}, // v4.0.25 anti tumpuk dim malam
            null,Shader.TileMode.CLAMP));
        c.drawRect(0,h*0.72f,w,h,p);
        p.setShader(null); p.setDither(false);
        for(int i=0;i<18;i++){
            double h1=LiveLogic.hash01(4020,i);
            double h2=LiveLogic.hash01(4030,i);
            float x=w*(0.05f+0.90f*(float)h1);
            float y=h*(0.905f+0.075f*(float)h2);
            float tw=0.4f+0.6f*(float)Math.abs(
                Math.sin(nowMs/1600.0+i*2.3));
            superLine(c,x-w*0.016f,y,x+w*0.016f,y,
                0xFFDFF2FA,(int)(28*frameWet404*tw
                *(0.35f+0.65f*dayF)),Math.max(1f,h*0.0016f));
        }
        p.setShader(null); p.setStyle(Paint.Style.FILL);
        p.setAlpha(255);
    }

    // ===== v3.6.1 super wallpaper, v3.6.2 tanpa awan lonjong
    // & tanpa kabut lembah; detail lain dipertahankan =====
    // Semua lapisan alpha rendah, deterministik, tanpa alokasi besar
    // per frame, tanpa kartu info dan tanpa parallax sentuh. Detail
    // mengikuti elevasi matahari, lapisan awan/angin live yang sudah
    // dismoothing, dan musim; tidak menumpuk ramai di satu titik.
    private void superLine(Canvas c,float x1,float y1,float x2,float y2,
                           int col,int a,float width){
        if(a<=2)return;
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(0.8f,width));
        p.setColor(alpha(col,a)); c.drawLine(x1,y1,x2,y2,p);
        p.setStyle(Paint.Style.FILL);
    }
    private void drawSuperSky361(Canvas c,int w,int h,long nowMs,float t,
                                 double elev,int weatherCode,String key,
                                 String season){
        // (3) awan berlapis rendah/sedang/tinggi: helai patah-patah
        // tak beraturan per lapisan (v3.6.2 tanpa bentuk lonjong),
        // kecepatan drift mengikuti lapisan live.
        boolean wc367=winterClear(season,weatherCode);
        float[] layer=wc367?new float[]{0f,0f,0f}
            :new float[]{Math.max(0f,smoothCloudHigh),
                       Math.max(0f,smoothCloudMid),
                       Math.max(0f,smoothCloudLow)};
        float[] bandY={0.13f,0.27f,0.43f};
        int cloudCol=t>0.45f?0xFFFFFFFF:0xFFAFC4D8;
        // v4.0.41 Korea: helai super-sky dilewati, awan
        // Korea satu sistem klasifikasi genus saja
        // (dobel helai = pita panjang bertumpuk)
        for(int i=0;!key.equals("KR")&&i<3;i++){
            if(layer[i]<0.05f)continue;
            for(int k=0;k<2;k++){
                float drift=(cloudDrift[i*2>4?4:i*2]-0.25f)*w;
                float cx=drift+w*(0.22f+k*0.52f+i*0.07f);
                for(float copy=0f;copy>=-1.5f;copy-=1.5f){
                    float ccx=cx+copy*w;
                    if(ccx<-0.5f*w||ccx>1.5f*w)continue;
                    drawWisp(c,ccx,h*bandY[i]+(k-0.5f)*h*0.018f,
                        w*(0.34f+0.10f*i),h*(0.008f+0.006f*i),
                        cloudCol,(int)(30*layer[i]));
                }
            }
        }
        // (5) bintang lebih dalam: medan sangat redup di antara bintang
        // katalog, hanya malam cukup cerah (siang tetap 0%).
        float starDeep=clamp01((-elev-0.10)/0.30)
            *(1f-0.97f*Math.max(0f,Math.min(1f,smoothCloudF))); // v4.0.25 mendung menutup bintang dalam juga
        if(starDeep>0.03f){
            for(int i=0;i<26;i++){
                double h1=Math.abs(Math.sin(i*149.3)*43758.5453)%1.0;
                double h2=Math.abs(Math.sin(i*271.9)*12543.123)%1.0;
                double h3=Math.abs(Math.sin(i*83.1)*9876.543)%1.0;
                float tw=0.72f+0.28f*(float)Math.sin(nowMs/2600.0+i*2.39);
                p.setColor(alpha(STAR_COLORS[i%4],
                    (int)((18+44*h3)*starDeep*tw
                        *starMoonDim419((float)h1*w,
                            (float)h2*h*0.58f))));
                c.drawCircle((float)h1*w,(float)h2*h*0.58f,
                    Math.max(0.7f,(0.7f+0.9f*(float)h3)*(w/1080f)),p);
            }
        }
        // (6) transisi cuaca lebih natural: selubung gradasi sangat
        // tipis mengikuti faktor mendung/kabut/badai terhaluskan.
        // v4.0.25 ngedim bertumpuk (screenshot Wahyu):
        // veil mendung di sini DOBEL dengan gradasi
        // mendung layar penuh di draw() + tint langit
        // mendung, jadi komponen awan dibuang; sisa
        // kabut/badai saja dan lebih tipis.
        float veil=wc367?0f:Math.max(smoothFogF*0.45f,
                    smoothStormF*0.5f);
        if(veil>0.04f){
            int va=(int)(16*veil);
            p.setDither(true);
            p.setShader(new LinearGradient(0,0,0,h*0.82f,
                new int[]{alpha(0xFF8FA6B8,va),alpha(0xFFB9C9D4,va/2),
                          alpha(0xFFB9C9D4,0)},
                new float[]{0f,0.55f,1f},Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h*0.82f,p); p.setShader(null); p.setDither(false);
        }
    }
    private void drawSuperGround361(Canvas c,int w,int h,long nowMs,float t,
                                    double elev,int weatherCode,String key,
                                    String season){
        float night=duskF(elev,0.10,0.30);
        float dayF=0.35f+0.65f*t;
        float wf=windFactor();
        // (4) kabut lembah v3.6.1 DIBUANG di v3.6.2 atas
        // permintaan Wahyu — tidak diterapkan lagi.
        // (7) riak air lebih halus: garis mikro pendek di permukaan,
        // fase mengikuti drift angin yang sama dengan riak utama.
        // Korea tanpa strip air: riak/pantulan air hanya JP/OTHER
        float waterY=key.equals("JP")?0.912f:0.858f;
        if(!key.equals("KR")){
        c.save(); c.clipRect(0,h*waterY,w,h);
        for(int i=0;i<42;i++){
            double h1=Math.abs(Math.sin(i*127.1)*43758.5453)%1.0;
            double h2=Math.abs(Math.sin(i*311.7)*12543.123)%1.0;
            float fy=(float)h2;
            float x=(float)(((h1+rippleDrift*(0.4+0.7*fy))%1.0+1.0)%1.0)*w;
            float y=h*(waterY+(0.992f-waterY)*fy);
            float len=w*(0.010f+0.018f*fy);
            float tw=0.35f+0.65f*(float)Math.abs(
                Math.sin(nowMs/1700.0+i*2.11));
            superLine(c,x-len/2f,y,x+len/2f,y,0xFFEAF6FF,
                (int)(34*dayF*tw),h*0.0012f*(0.7f+fy));
        }
        // (2) pantulan lampu di air: ruas cahaya vertikal terputus
        // riak di bawah sumber lampu tiap lanskap, malam saja.
        if(night>0.03f){
            float[] lx=key.equals("JP")?new float[]{0.884f,0.407f,0.593f}
                      :key.equals("KR")?new float[]{0.833f,0.30f,0.55f}
                      :new float[]{0.806f,0.884f};
            int[] lc=key.equals("JP")?new int[]{0xFFFFC978,0xFFD65A4A,0xFFD65A4A}
                    :new int[]{0xFFFFD98A,0xFFFFE3A8,0xFFFFE3A8};
            for(int j=0;j<lx.length;j++){
                for(int i=0;i<9;i++){
                    float fy=i/8f;
                    float y=h*(waterY+0.004f+(0.985f-waterY)*fy);
                    float wob=(float)Math.sin(nowMs/1500.0+i*2.3+j*1.7)
                        *w*(0.003f+0.010f*fy)*(0.5f+wf);
                    float len=w*(0.012f+0.026f*fy)
                        *(0.55f+0.45f*(float)Math.abs(
                            Math.sin(i*7.31+nowMs/1900.0+j)));
                    superLine(c,w*lx[j]+wob-len/2f,y,w*lx[j]+wob+len/2f,y,
                        lc[j],(int)(72*night*(1f-fy*0.68f)),
                        Math.max(1.2f,h*0.0022f));
                }
            }
        }
        c.restore();
        }
        if(key.equals("KR"))drawSuperKorea361(c,w,h,nowMs,t,elev,night,season,weatherCode);
        else if(key.equals("JP"))drawSuperJapan361(c,w,h,nowMs,t,elev,night,season);
        // OTHER: drawMercusuarHalus432 (desain ulang halus)
    }
    private void rockFacets(Canvas c,int w,int h,float x0,float x1,
                            float y0,float y1,int n,float dayF,int seed){
        // (1) tekstur batu: faset miring pendek mengikuti lereng,
        // terang/gelap bergantian sangat samar.
        for(int i=0;i<n;i++){
            double h1=Math.abs(Math.sin((i+seed)*127.1)*43758.5453)%1.0;
            double h2=Math.abs(Math.sin((i+seed)*311.7)*12543.123)%1.0;
            float x=w*(x0+(x1-x0)*(float)h1);
            float y=h*(y0+(y1-y0)*(float)h2);
            float len=w*(0.018f+0.030f*(float)h2);
            float slope=(h1<0.5?-1f:1f)*h*0.010f;
            superLine(c,x-len/2f,y-slope,x+len/2f,y+slope,
                (i%2==0)?0xFFE8F0F4:0xFF20313E,
                (int)((i%2==0?30:26)*dayF),Math.max(0.9f,w*0.0016f));
        }
    }
    private void pineDetail(Canvas c,int w,int h,float x0,float x1,
                            float y0,float y1,int n,float dayF,int seed){
        // (11) pinus lebih detail: goresan cabang pendek miring ke
        // bawah di sabuk hutan, tidak mengubah siluet pohon utuh.
        for(int i=0;i<n;i++){
            double h1=Math.abs(Math.sin((i+seed)*149.3)*43758.5453)%1.0;
            double h2=Math.abs(Math.sin((i+seed)*271.9)*12543.123)%1.0;
            float x=w*(x0+(x1-x0)*(float)h1);
            float y=h*(y0+(y1-y0)*(float)h2);
            float len=w*(0.010f+0.014f*(float)h2);
            superLine(c,x,y,x-len,y+h*0.006f,0xFFBFE3C8,
                (int)(24*dayF),Math.max(0.8f,w*0.0013f));
            superLine(c,x,y,x+len,y+h*0.006f,0xFF0E2A20,
                (int)(22*dayF),Math.max(0.8f,w*0.0013f));
        }
    }

    // ===== v4.0.9 Namsan Tower rombak persis referensi foto Wahyu =====
    // Tiang putih ramping silinder, dek observasi silinder bertingkat
    // (bawah lebar, atas sempit), mahkota putih, antena lattice
    // merah-putih bertingkat, cincin platform 3/4 turun, gedung
    // dasar multi-lantai; menara transmisi lattice kedua lebih
    // pendek di kiri belakang apartemen. Malam shaft warna AQI
    // Seoul, senja siluet oranye, musim dingin kelabu-biru bersalju.
    private int namsanShade409(int dayCol,int nightCol,float t,
                               float sil,String season){
        int col=lerpColor(nightCol,dayCol,clamp01(0.12f+0.88f*t));
        if("winter".equals(season))
            col=lerpColor(col,0xFFB9C9D6,0.38f);
        if(sil>0.01f)col=lerpColor(col,0xFF38222E,0.82f*sil);
        // v4.0.12 kabut: kontras kedua menara memudar halus
        // mengikuti smoothFogF yang sama dengan kabut gunung
        // v4.0.21 cloudCover menurunkan saturasi vegetasi/
        // tanah secara tipis (haze atmosfer, bukan pita kotak)
        float cloudF=smoothCloudF<0?0f:
            Math.max(0f,Math.min(1f,smoothCloudF));
        if(cloudF>0.02f){
            int gray=lerpColor(0xFF3E4A52,0xFF9FB2B8,
                clamp01(0.10f+0.90f*t));
            col=lerpColor(col,gray,0.26f*cloudF);
        }
        float fogF=Math.max(0f,Math.min(1f,smoothFogF));
        if(fogF>0.02f){
            int fogCol=lerpColor(0xFF5A6B78,0xFFCBD8DC,
                clamp01(0.12f+0.88f*t));
            col=lerpColor(col,fogCol,0.42f*fogF);
        }
        return col;
    }
    // ===== v4.0.11 Namsan versi VECTOR (referensi Wahyu) =====
    // Flat bersih seperti ikon vector: dek teal dua tingkat jendela
    // titik-titik, antena segmen merah-putih SOLID meruncing (bukan
    // lattice), tiang biru muda polos, cincin platform kecil gelap,
    // gedung dasar garis-garis horizontal. Menara samping SATU GAYA
    // vector yang sama: flat, outline halus, segmen merah-putih,
    // tetap kecil proporsional. Malam shaft AQI + titik jendela
    // menyala, senja siluet oranye, dingin salju tipis di slab.
    private void vRect411(Canvas c,float x0,float y0,float x1,float y1,
                          int fill,int outline,float ow){
        p.setStyle(Paint.Style.FILL); p.setColor(alpha(fill,255));
        c.drawRect(x0,y0,x1,y1,p);
        if(ow>0){
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(ow);
            p.setColor(alpha(outline,215));
            c.drawRect(x0,y0,x1,y1,p);
            p.setStyle(Paint.Style.FILL);
        }
    }
    private void vDeck411(Canvas c,int w,int h,float cx,float hw,
                          float y0,float y1,int teal,int tealDk,
                          int outline,int dot,int lit,float night,
                          int rows,int cols){
        float ow=Math.max(1f,w*0.002f);
        // v4.0.17 kepala 2D vector flat selaras lanskap:
        // bidang warna rata + aksen bayangan 2D tipis satu
        // sisi (bukan gradasi silinder 3D beda dunia).
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(teal,255));
        tmpRect.set(cx-hw,y0,cx+hw,y1); c.drawRect(tmpRect,p);
        boolean lightLeft=sunProg<0.5;
        int shade=lerpColor(teal,outline,0.30f);
        int hiC=lerpColor(teal,0xFFDFF2F6,0.20f);
        p.setColor(alpha(shade,150));
        if(lightLeft)tmpRect.set(cx+hw*0.72f,y0,cx+hw,y1);
        else tmpRect.set(cx-hw,y0,cx-hw*0.72f,y1);
        c.drawRect(tmpRect,p);
        p.setColor(alpha(hiC,110));
        if(lightLeft)tmpRect.set(cx-hw,y0,cx-hw*0.88f,y1);
        else tmpRect.set(cx+hw*0.88f,y0,cx+hw,y1);
        c.drawRect(tmpRect,p);
        tmpRect.set(cx-hw,y0,cx+hw,y1);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(ow);
        p.setColor(alpha(outline,215)); c.drawRect(tmpRect,p);
        p.setStyle(Paint.Style.FILL);
        // slab atas/bawah lebih gelap (lis/overhang tipis)
        vRect411(c,cx-hw*1.03f,y0-h*0.0032f,cx+hw*1.03f,y0+h*0.0016f,
            tealDk,outline,ow*0.7f);
        vRect411(c,cx-hw*1.03f,y1-h*0.0016f,cx+hw*1.03f,y1+h*0.0032f,
            tealDk,outline,ow*0.7f);
        // v4.0.16 jendela kaca vertikal + mullion melingkar:
        // posisi x = sin(u) sehingga jendela makin rapat di
        // tepi kiri-kanan (perspektif silinder foto asli).
        float gy0=y0+h*0.005f, gy1=y1-h*0.005f;
        float bandH=(gy1-gy0)/rows;
        for(int row=0;row<rows;row++){
            float py0=gy0+bandH*row+bandH*0.18f;
            float py1=gy0+bandH*(row+1)-bandH*0.18f;
            for(int i=0;i<cols;i++){
                float u=cols==1?0f:-1f+2f*i/(cols-1f);
                float x=cx+(float)Math.sin(u*Math.PI/2.0)*hw*0.90f;
                float pw=hw*0.082f*(1f-0.40f*Math.abs(u));
                int col=dot;
                if(night>0.03f&&(i*5+row*3)%3!=0)
                    col=lerpColor(dot,lit,night*0.78f);
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(col,242));
                tmpRect.set(x-pw/2f,py0,x+pw/2f,py1);
                c.drawRect(tmpRect,p);
            }
            // rel horizontal antar baris jendela
            if(row<rows-1)
                line383(c,cx-hw*0.97f,gy0+bandH*(row+1),
                    cx+hw*0.97f,gy0+bandH*(row+1),tealDk,200,
                    Math.max(0.9f,w*0.0018f));
        }
        // mullion vertikal di antara jendela, rapat di tepi
        for(int i=0;i<=cols;i++){
            float u=-1f+2f*i/cols;
            float x=cx+(float)Math.sin(u*Math.PI/2.0)*hw*0.955f;
            line383(c,x,gy0,x,gy1,outline,205,
                Math.max(0.9f,w*0.0018f));
        }
    }
    private void drawSecondTower428(Canvas c,int w,int h,long nowMs,
                                    float t,double elev,String season){
        // v4.0.28 DESAIN ULANG menara kecil dari nol (Wahyu:
        // coba; saran Muse lattice masih terasa tempelan).
        // Bukan lagi segitiga garis rata: menara transmisi
        // empat kaki (kaki belakang lebih gelap/ramping
        // bergeser ke dalam = kedalaman), profil melengkung
        // kokoh, ring horizontal + pelat gusset berbaut di
        // tiap sambungan, X-bracing ganda + K-bracing band
        // bawah, tangga panjat + kabel conduit, platform
        // berailing + kabinet peralatan, mast lattice empat
        // chord dengan lengan silang + antena panel/parabola
        // kecil, fondasi beton bertrapesium tertanam lereng
        // dengan semak/rumput menumpang kaki + bayang kontak
        // dan bayang matahari di bukit (menyatu, bukan
        // tempelan). Posisi/tinggi sama: dekat kiri Namsan,
        // ujung di bawah dek Namsan, kaki segaris teras.
        // Beacon merah malam + rim senja + salju platform
        // tetap. Tanpa saveLayer, tanpa alokasi per frame.
        float sil=(float)LiveLogic.namsanSilhouette409(elev);
        float night=duskF(elev,0.02,0.26);
        float fogDim=1f-0.45f*Math.max(0f,Math.min(1f,smoothFogF));
        float cx=w*0.688f;
        int red=namsanShade409(0xFFE0532F,0xFF7A3038,t,sil,season);
        int redDk=namsanShade409(0xFFB03A20,0xFF52242E,t,sil,season);
        int redBk=namsanShade409(0xFF8E3A2E,0xFF3E2430,t,sil,season);
        int white=namsanShade409(0xFFFFF6E8,0xFF54687E,t,sil,season);
        int steel=namsanShade409(0xFF5E6E78,0xFF2C3A48,t,sil,season);
        int conc=namsanShade409(0xFFB9B2A2,0xFF3E4652,t,sil,season);
        int concDk=namsanShade409(0xFF8E8878,0xFF2C333E,t,sil,season);
        int shrub=namsanShade409(0xFF2E6B4E,0xFF14382C,t,sil,season);
        int shrubLt=namsanShade409(0xFF4E8A62,0xFF1E4636,t,sil,season);
        if("winter".equals(season)){
            shrub=namsanShade409(0xFF33566B,0xFF16283C,t,sil,season);
            shrubLt=namsanShade409(0xFF46687E,0xFF1E3448,t,sil,season);
        }
        float ow=Math.max(0.9f,w*0.0017f);
        float y0=0.578f, y1=0.796f; int bands=8;
        // --- menyatu bukit: bayang matahari memanjang di
        // lereng + gundukan tanah/rumput di pangkal ---
        float shDir=sunProg<0.5f?1f:-1f;
        if(t>0.08f){
            polyQuad423(c,cx-w*0.062f,h*0.798f,cx+w*0.062f,h*0.798f,
                cx+shDir*w*0.150f,h*0.828f,cx+shDir*w*0.030f,
                h*0.828f,0xFF0A1A14,(int)(52*t*fogDim));
        }
        drawWisp(c,cx,h*0.801f,w*0.210f,h*0.014f,shrub,105);
        drawWisp(c,cx-w*0.055f,h*0.806f,w*0.110f,h*0.010f,shrubLt,80);
        drawWisp(c,cx+w*0.058f,h*0.806f,w*0.110f,h*0.010f,shrub,85);
        // semak belakang kaki (sebelum lattice)
        for(int i=0;i<7;i++){
            float fx=cx+w*(-0.075f+0.025f*i);
            float r=w*(0.011f+0.005f*((i*37)%3)/2f);
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(i%2==0?shrub:shrubLt,225));
            tmpRect.set(fx-r,h*0.798f-r*0.52f,fx+r,h*0.798f+r*0.30f);
            c.drawOval(tmpRect,p);
        }
        // --- badan lattice empat kaki ---
        for(int i=0;i<bands;i++){
            float f0=(float)i/bands, f1=(float)(i+1)/bands;
            float ya=h*(y0+(y1-y0)*f0), yb=h*(y0+(y1-y0)*f1);
            float ha=w*(0.0125f+0.0510f*f0*f0);
            float hb=w*(0.0125f+0.0510f*f1*f1);
            float da=w*0.0075f*(0.35f+0.65f*f0); // geser kaki belakang
            float db=w*0.0075f*(0.35f+0.65f*f1);
            int aLeg=i<6?250:(i==6?232:205);
            int bandCol=(i%2==0)?red:white;
            // kaki belakang (gelap, ramping, ke dalam+naik)
            line383(c,cx-ha+da,ya-h*0.004f,cx-hb+db,yb-h*0.004f,
                redBk,(int)(aLeg*0.92f),Math.max(1.8f,w*0.0052f));
            line383(c,cx+ha-da,ya-h*0.004f,cx+hb-db,yb-h*0.004f,
                redBk,(int)(aLeg*0.92f),Math.max(1.8f,w*0.0052f));
            // bracing sisi (kedalaman): depan-belakang
            line383(c,cx-ha,ya,cx-hb+db,yb-h*0.004f,redBk,
                (int)(aLeg*0.75f),Math.max(1.1f,w*0.0028f));
            line383(c,cx+ha,ya,cx+hb-db,yb-h*0.004f,redBk,
                (int)(aLeg*0.75f),Math.max(1.1f,w*0.0028f));
            // X-bracing muka ganda
            line383(c,cx-ha,ya,cx+hb,yb,redDk,(int)(aLeg*0.95f),
                Math.max(1.9f,w*0.0048f));
            line383(c,cx+ha,ya,cx-hb,yb,redDk,(int)(aLeg*0.95f),
                Math.max(1.9f,w*0.0048f));
            float ym=(ya+yb)/2f, hm=(ha+hb)/2f;
            line383(c,cx-hm,ym,cx+hm,ym,redDk,(int)(aLeg*0.80f),
                Math.max(1.2f,w*0.0030f));
            if(i>=4){ // K-bracing + tegak dalam band bawah kokoh
                line383(c,cx,ym,cx-hb,yb,redDk,(int)(aLeg*0.85f),
                    Math.max(1.5f,w*0.0038f));
                line383(c,cx,ym,cx+hb,yb,redDk,(int)(aLeg*0.85f),
                    Math.max(1.5f,w*0.0038f));
                line383(c,cx-ha*0.5f,ya,cx-hb*0.5f,yb,redDk,
                    (int)(aLeg*0.85f),Math.max(1.5f,w*0.0038f));
                line383(c,cx+ha*0.5f,ya,cx+hb*0.5f,yb,redDk,
                    (int)(aLeg*0.85f),Math.max(1.5f,w*0.0038f));
            }
            // ring horizontal merah/putih bergantian
            line383(c,cx-ha,ya,cx+ha,ya,bandCol,aLeg,
                Math.max(1.6f,w*0.0040f));
            // kaki depan utama: pita warna band, kokoh menirus
            float legW=Math.max(3.0f,w*(0.0072f+0.0032f*f0));
            line383(c,cx-ha,ya,cx-hb,yb,bandCol,aLeg,legW);
            line383(c,cx+ha,ya,cx+hb,yb,bandCol,aLeg,legW);
            // highlight tipis sisi luar kaki depan
            line383(c,cx-ha-legW*0.30f,ya,cx-hb-legW*0.30f,yb,
                white,(int)(aLeg*0.35f),Math.max(0.8f,w*0.0016f));
            line383(c,cx+ha+legW*0.30f,ya,cx+hb+legW*0.30f,yb,
                redDk,(int)(aLeg*0.45f),Math.max(0.8f,w*0.0016f));
            // pelat gusset + baut di sambungan ring
            for(int sd=-1;sd<=1;sd+=2){
                float gx=cx+sd*ha;
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(steel,aLeg));
                float gr=Math.max(2.0f,w*0.0042f);
                tmpRect.set(gx-gr,ya-gr*0.8f,gx+gr,ya+gr*0.8f);
                c.drawOval(tmpRect,p);
                p.setColor(alpha(0xFF2A343C,aLeg));
                c.drawCircle(gx,ya,Math.max(0.8f,w*0.0015f),p);
            }
        }
        // ring penutup pangkal + tulang tengah + kabel conduit
        line383(c,cx-w*0.0635f,h*y1,cx+w*0.0635f,h*y1,red,215,
            Math.max(1.8f,w*0.0044f));
        line383(c,cx,h*0.578f,cx,h*0.792f,redDk,215,
            Math.max(1.5f,w*0.0034f));
        line383(c,cx+w*0.006f,h*0.582f,cx+w*0.010f,h*0.790f,
            steel,190,Math.max(1f,w*0.0022f));
        // tangga panjat di kaki kiri dalam + anak tangga
        line383(c,cx-w*0.016f,h*0.584f,cx-w*0.052f,h*0.790f,
            steel,205,Math.max(1.1f,w*0.0026f));
        line383(c,cx-w*0.008f,h*0.584f,cx-w*0.044f,h*0.790f,
            steel,205,Math.max(1.1f,w*0.0026f));
        for(int i=0;i<14;i++){
            float f=i/13f;
            float ly=h*(0.592f+0.190f*f);
            float lx1=cx-w*(0.0175f+0.034f*f);
            line383(c,lx1,ly,lx1+w*0.008f,ly,steel,195,
                Math.max(0.9f,w*0.0020f));
        }
        // fondasi beton trapesium tertanam lereng + cap + baut
        for(int sd=-1;sd<=1;sd+=2){
            float fx=cx+sd*w*0.0635f;
            polyQuad423(c,fx-w*0.013f,h*0.812f,fx+w*0.013f,h*0.812f,
                fx+w*0.009f,h*0.788f,fx-w*0.009f,h*0.788f,conc,255);
            polyQuad423(c,fx+w*0.003f,h*0.812f,fx+w*0.013f,h*0.812f,
                fx+w*0.009f,h*0.788f,fx+w*0.002f,h*0.788f,concDk,255);
            vRect411(c,fx-w*0.0105f,h*0.786f,fx+w*0.0105f,
                h*0.7895f,concDk,steel,ow*0.6f);
            line383(c,fx-w*0.011f,h*0.800f,fx+w*0.011f,h*0.800f,
                concDk,170,Math.max(0.9f,w*0.002f));
            p.setStyle(Paint.Style.FILL); p.setColor(alpha(steel,255));
            c.drawCircle(fx-w*0.005f,h*0.7875f,Math.max(1f,w*0.0018f),p);
            c.drawCircle(fx+w*0.005f,h*0.7875f,Math.max(1f,w*0.0018f),p);
        }
        // kabinet peralatan di pangkal tengah + pintu + lampu
        vRect411(c,cx-w*0.016f,h*0.766f,cx+w*0.016f,h*0.796f,
            steel,concDk,ow*0.7f);
        line383(c,cx,h*0.768f,cx,h*0.794f,concDk,200,
            Math.max(0.9f,w*0.002f));
        for(int i=0;i<3;i++)
            line383(c,cx-w*0.012f,h*(0.772f+i*0.005f),
                cx-w*0.004f,h*(0.772f+i*0.005f),concDk,180,
                Math.max(0.8f,w*0.0018f));
        if(night>0.03f){
            drawFeatherGlow(c,cx+w*0.009f,h*0.774f,w*0.016f,
                0xFF7FE08A,0.8f*night*fogDim);
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFF9FF0A8,(int)(255*night*fogDim)));
            c.drawCircle(cx+w*0.009f,h*0.774f,
                Math.max(1f,w*0.0018f),p);
        }
        // semak/rumput depan kaki menumpang fondasi (menyatu)
        for(int i=0;i<9;i++){
            float fx=cx+w*(-0.082f+0.0205f*i);
            if(Math.abs(fx-cx)<w*0.020f)continue;
            float r=w*(0.009f+0.005f*((i*53)%3)/2f);
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(i%2==0?shrubLt:shrub,235));
            tmpRect.set(fx-r,h*0.810f-r*0.50f,fx+r,h*0.810f+r*0.28f);
            c.drawOval(tmpRect,p);
        }
        // --- platform sambungan berailing di leher menara ---
        vRect411(c,cx-w*0.024f,h*0.570f,cx+w*0.024f,h*0.579f,
            redDk,steel,ow*0.7f);
        line383(c,cx-w*0.024f,h*0.561f,cx+w*0.024f,h*0.561f,
            steel,235,Math.max(1f,w*0.0024f));
        for(int i=-4;i<=4;i++){
            float vx=cx+i*w*0.0055f;
            line383(c,vx,h*0.561f,vx,h*0.570f,steel,225,
                Math.max(0.9f,w*0.002f));
        }
        // --- mast lattice empat chord merah-putih ---
        line383(c,cx,h*0.474f,cx,h*0.500f,red,248,
            Math.max(1.2f,w*0.0024f)); // whip penangkal petir
        p.setStyle(Paint.Style.FILL); p.setColor(alpha(steel,255));
        c.drawCircle(cx,h*0.474f,Math.max(1.2f,w*0.0022f),p);
        float mastY0=0.500f, mastY1=0.570f; int mastBands=5;
        for(int i=0;i<mastBands;i++){
            float f0=(float)i/mastBands, f1=(float)(i+1)/mastBands;
            float ya=h*(mastY0+(mastY1-mastY0)*f0);
            float yb=h*(mastY0+(mastY1-mastY0)*f1);
            float ha=w*(0.0036f+0.0082f*f0);
            float hb=w*(0.0036f+0.0082f*f1);
            int col=(i%2==0)?red:white;
            // chord belakang gelap
            line383(c,cx-ha*0.55f,ya,cx-hb*0.55f,yb,redBk,225,
                Math.max(1.2f,w*0.0028f));
            line383(c,cx+ha*0.55f,ya,cx+hb*0.55f,yb,redBk,225,
                Math.max(1.2f,w*0.0028f));
            line383(c,cx-ha,ya,cx+hb,yb,col,215,
                Math.max(1f,w*0.0022f));
            line383(c,cx+ha,ya,cx-hb,yb,col,215,
                Math.max(1f,w*0.0022f));
            line383(c,cx-ha,ya,cx+ha,ya,col,245,
                Math.max(1.2f,w*0.0028f));
            line383(c,cx-ha,ya,cx-hb,yb,col,252,
                Math.max(2.2f,w*0.0052f));
            line383(c,cx+ha,ya,cx+hb,yb,col,252,
                Math.max(2.2f,w*0.0052f));
        }
        // lengan silang + antena panel + parabola kecil
        line383(c,cx-w*0.016f,h*0.520f,cx+w*0.016f,h*0.520f,
            redDk,240,Math.max(1.2f,w*0.0030f));
        line383(c,cx-w*0.018f,h*0.548f,cx+w*0.018f,h*0.548f,
            redDk,240,Math.max(1.2f,w*0.0030f));
        for(int sd=-1;sd<=1;sd+=2){
            vRect411(c,cx+sd*w*0.016f-w*0.0035f,h*0.512f,
                cx+sd*w*0.016f+w*0.0035f,h*0.530f,white,steel,
                ow*0.6f);
            line383(c,cx+sd*w*0.018f,h*0.548f,cx+sd*w*0.024f,
                h*0.556f,steel,235,Math.max(1f,w*0.0024f));
            p.setStyle(Paint.Style.FILL); p.setColor(alpha(white,255));
            tmpRect.set(cx+sd*w*0.024f-w*0.006f,h*0.550f,
                cx+sd*w*0.024f+w*0.006f,h*0.562f);
            c.drawOval(tmpRect,p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(0.9f,w*0.0018f));
            p.setColor(alpha(steel,210)); c.drawOval(tmpRect,p);
            p.setStyle(Paint.Style.FILL);
        }
        // rim senja sisi menghadap matahari
        if(sil>0.03f){
            float dir=sunProg<0.5f?-1f:1f;
            line383(c,cx+dir*w*0.002f,h*0.476f,
                cx+dir*w*0.034f,h*0.700f,0xFFFF9A4D,
                (int)(170*sil*fogDim),Math.max(1f,w*0.0022f));
            line383(c,cx+dir*w*0.0635f,h*0.700f,
                cx+dir*w*0.0635f,h*0.792f,0xFFFF9A4D,
                (int)(130*sil*fogDim),Math.max(1f,w*0.0022f));
        }
        if("winter".equals(season)){
            float sf=(0.35f+0.65f*t)*fogDim;
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFF4FAFF,(int)(175*sf)));
            c.drawRect(cx-w*0.024f,h*0.567f,cx+w*0.024f,h*0.570f,p);
            c.drawRect(cx-w*0.016f,h*0.518f,cx+w*0.016f,h*0.520f,p);
            c.drawRect(cx-w*0.074f,h*0.784f,cx-w*0.053f,h*0.786f,p);
            c.drawRect(cx+w*0.053f,h*0.784f,cx+w*0.074f,h*0.786f,p);
        }
        // beacon merah malam berkedip halus bergantian
        if(night>0.03f){
            float[] by={0.476f,0.520f,0.570f,0.660f};
            for(int i=0;i<by.length;i++){
                double bl=0.5+0.5*Math.sin(nowMs/1150.0+i*1.7);
                float a=night*(0.25f+0.75f*(float)bl)*fogDim;
                drawFeatherGlow(c,cx,h*by[i],w*0.030f,0xFFFF3B30,
                    1.15f*a);
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(0xFFFF4A3C,(int)(255*a)));
                c.drawCircle(cx,h*by[i],Math.max(1.4f,w*0.0030f),p);
                p.setColor(alpha(0xFFFFD9D2,(int)(200*a)));
                c.drawCircle(cx,h*by[i],Math.max(0.7f,w*0.0014f),p);
            }
        }
    }
    private void drawNamsan409(Canvas c,int w,int h,long nowMs,float t,
                               double elev,String season){
        // v4.0.12 penyempurnaan proporsi/detail vector flat v4.0.11:
        // gedung dasar berundak, tiang gradasi halus, cincin
        // sepasang tipis, rasio dek jelas, antena meruncing mulus.
        float sil=(float)LiveLogic.namsanSilhouette409(elev);
        float night=Math.max(duskF(elev,0.02,0.26),frameLampBoost);
        float fogDim=1f-0.45f*Math.max(0f,Math.min(1f,smoothFogF));
        float cx=w*0.8333f;
        // v4.0.21 koreksi Wahyu: kepala GEMUK seperti sebelum
        // ini, jangan ditarik memanjang. Hanya TIANG yang
        // ditinggikan: kepala+antena digeser naik utuh
        // (translate, tanpa skala), tiang memanjang ke atas.
        c.save();
        int shaft=namsanShade409(0xFFF4F8F7,0xFF35597A,t,sil,season);
        int shaftHi=namsanShade409(0xFFFFFFFF,0xFF4A7196,t,sil,season);
        int shaftSh=namsanShade409(0xFFB9CBD2,0xFF27455E,t,sil,season);
        int teal=namsanShade409(0xFF1593B8,0xFF1E4E66,t,sil,season);
        int tealDk=namsanShade409(0xFF0F6484,0xFF183C52,t,sil,season);
        int tealLt=namsanShade409(0xFF3FB6CC,0xFF2E6278,t,sil,season);
        int outline=namsanShade409(0xFF274B57,0xFF16283C,t,sil,season);
        int dot=namsanShade409(0xFF14404F,0xFF0E2233,t,sil,season);
        int red=namsanShade409(0xFFD95336,0xFF5A2E38,t,sil,season);
        int cream=namsanShade409(0xFFF6E8D8,0xFF46586E,t,sil,season);
        int aqiCol=0xFF6EC6FF;
        if(night>0.03f){
            int sAqi=Weather.seoulAqi(ctx);
            aqiCol=sAqi<0?0xFF6EC6FF:sAqi<=50?0xFF6EC6FF
                :sAqi<=100?0xFF7FE08A:sAqi<=150?0xFFFFD24D:0xFFFF6A55;
        }
        float ow=Math.max(1f,w*0.002f);
        // ---- gedung dasar berundak detail rapi menyatu alam
        // (Wahyu: "detail gedung di bawah Namsan kok begitu"):
        // bukan lagi kotak bergaris horizontal teal. Badan
        // beton hangat berundak dua tingkat, grid jendela per
        // lantai (siang kaca teal pucat, malam hangat +
        // magenta lantai bawah seperti foto), parapet atap,
        // bayangan sisi, pintu masuk, semak di kaki gedung.
        float bx0=w*0.722f,bx1=w*0.944f,by1=h*0.799f;
        float wingX1=w*0.792f,wingY0=h*0.730f;
        float mainX0=w*0.786f,mainY0=h*0.716f;
        int wall=namsanShade409(0xFFD8DEDA,0xFF3A4A5C,t,sil,season);
        int wallSh=namsanShade409(0xFFB9C4C2,0xFF2C3A4C,t,sil,season);
        int glass=namsanShade409(0xFF7FB8C4,0xFF27455E,t,sil,season);
        // sayap kiri lebih rendah + blok utama, sisi kanan gelap
        vRect411(c,bx0,wingY0,wingX1,by1,wall,outline,ow);
        vRect411(c,wingX1-w*0.014f,wingY0,wingX1,by1,wallSh,outline,0);
        vRect411(c,mainX0,mainY0,bx1,by1,wall,outline,ow);
        vRect411(c,bx1-w*0.020f,mainY0,bx1,by1,wallSh,outline,0);
        // v4.0.23 grid jendela gedung dasar JELAS (koreksi
        // Wahyu: lampu dasar terlalu abstrak): kolom rata
        // berjarak tetap, tiap jendela berbingkai mullion,
        // garis lantai tegas, pola menyala teratur (bukan
        // acak menyatu), ukuran seragam semua lantai.
        float[][] blocks={{bx0,wingY0,wingX1},{mainX0,mainY0,bx1}};
        for(float[] bl:blocks){
            int floors=4;
            int cols=Math.max(3,Math.round((bl[2]-bl[0])/(w*0.019f)));
            float cellW=(bl[2]-bl[0]-w*0.014f)/cols;
            for(int fl=0;fl<floors;fl++){
                float fy=bl[1]+(by1-bl[1])*(0.09f+fl*0.225f);
                float fh=(by1-bl[1])*0.125f;
                line383(c,bl[0]+w*0.003f,fy+fh+h*0.0035f,
                    bl[2]-w*0.003f,fy+fh+h*0.0035f,outline,190,
                    Math.max(1f,w*0.002f));
                for(int ci=0;ci<cols;ci++){
                    float wx=bl[0]+w*0.007f+cellW*ci+cellW*0.22f;
                    float ww=cellW*0.56f;
                    int wc=glass;
                    if(night>0.03f){
                        boolean lit=((ci+fl*2)%4)!=3;
                        wc=lit?lerpColor(glass,0xFFFFC978,
                            night*0.85f*fogDim):glass;
                    }
                    vRect411(c,wx,fy,wx+ww,fy+fh,wc,outline,
                        Math.max(0.9f,w*0.0018f));
                }
            }
            // garis tepi blok tegas kiri/kanan
            line383(c,bl[0],bl[1],bl[0],by1,outline,225,
                Math.max(1.2f,w*0.0024f));
            line383(c,bl[2],bl[1],bl[2],by1,outline,225,
                Math.max(1.2f,w*0.0024f));
        }
        // parapet atap + lisplang tipis kedua tingkat
        vRect411(c,mainX0-w*0.004f,mainY0-h*0.0045f,bx1+w*0.004f,
            mainY0+h*0.0012f,wallSh,outline,ow*0.8f);
        vRect411(c,bx0-w*0.004f,wingY0-h*0.0045f,wingX1+w*0.003f,
            wingY0+h*0.0012f,wallSh,outline,ow*0.8f);
        // pintu masuk tengah + kanopi kecil
        vRect411(c,cx-w*0.011f,by1-h*0.021f,cx+w*0.011f,by1,
            night>0.03f?lerpColor(dot,0xFFFFD98A,night*fogDim):dot,
            outline,ow*0.6f);
        vRect411(c,cx-w*0.016f,by1-h*0.025f,cx+w*0.016f,
            by1-h*0.021f,tealDk,outline,ow*0.6f);
        // semak menumpang kaki gedung menyatu bukit
        int bush=namsanShade409(0xFF2E6B4E,0xFF14382C,t,sil,season);
        for(int i=0;i<9;i++){
            float fx=bx0+(bx1-bx0)*(i/8f);
            float r=w*(0.014f+0.006f*((i*37)%3)/2f);
            p.setColor(alpha(bush,215));
            c.drawCircle(fx,by1-r*0.25f,r,p);
        }
        // v4.0.28 DESAIN ULANG pondasi gedung dasar: plinth
        // batu bertingkat di kaki, pilaster vertikal antar
        // kolom jendela, tangga masuk lebar + lampu tangga,
        // taman atap semak di parapet, lis lantai menonjol.
        // Lebar/tinggi blok TIDAK berubah, pondasi tetap utuh.
        int plinth=namsanShade409(0xFF9A8F7C,0xFF3A4048,t,sil,season);
        int plinthDk=namsanShade409(0xFF7E7462,0xFF2C323A,t,sil,season);
        vRect411(c,bx0-w*0.006f,by1-h*0.010f,bx1+w*0.006f,by1,
            plinth,outline,ow*0.7f);
        vRect411(c,bx0-w*0.009f,by1-h*0.004f,bx1+w*0.009f,by1,
            plinthDk,outline,ow*0.6f);
        for(int i=0;i<12;i++){ // sambungan batu plinth
            float x=bx0+(bx1-bx0)*i/11f;
            line383(c,x,by1-h*0.010f,x,by1,plinthDk,150,
                Math.max(0.9f,w*0.0018f));
        }
        for(float[] bl:blocks){ // pilaster antar kolom
            int cols=Math.max(3,Math.round((bl[2]-bl[0])/(w*0.019f)));
            float cellW=(bl[2]-bl[0]-w*0.014f)/cols;
            for(int ci=0;ci<=cols;ci++){
                float x=bl[0]+w*0.007f+cellW*ci;
                vRect411(c,x-w*0.0018f,bl[1]+h*0.004f,
                    x+w*0.0018f,by1-h*0.010f,wallSh,outline,0);
            }
        }
        // tangga masuk lebar tiga undak di depan pintu
        for(int i=0;i<3;i++){
            float sw2=w*(0.020f+0.008f*i);
            vRect411(c,cx-sw2,by1-h*(0.006f-0.002f*i),
                cx+sw2,by1-h*(0.004f-0.002f*i),
                i%2==0?plinth:plinthDk,outline,ow*0.5f);
        }
        if(night>0.03f){ // lampu tangga + pintu hangat
            for(int sd=-1;sd<=1;sd+=2){
                drawFeatherGlow(c,cx+sd*w*0.020f,by1-h*0.016f,
                    w*0.020f,0xFFFFD98A,0.9f*night*fogDim);
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(0xFFFFE9B8,(int)(255*night*fogDim)));
                c.drawCircle(cx+sd*w*0.020f,by1-h*0.016f,
                    Math.max(1.2f,w*0.0026f),p);
            }
        }
        // taman atap: semak membulat di parapet kedua tingkat
        for(int i=0;i<10;i++){
            float fx=mainX0+(bx1-mainX0)*(i/9f);
            if(Math.abs(fx-cx)<w*0.042f)continue;
            float r=w*(0.008f+0.004f*((i*37)%3)/2f);
            p.setStyle(Paint.Style.FILL); p.setColor(alpha(bush,230));
            tmpRect.set(fx-r,mainY0-h*0.0045f-r*0.55f,fx+r,
                mainY0-h*0.0045f+r*0.25f);
            c.drawOval(tmpRect,p);
        }
        for(int i=0;i<4;i++){
            float fx=bx0+(wingX1-bx0)*(i/3f);
            float r=w*0.008f;
            p.setStyle(Paint.Style.FILL); p.setColor(alpha(bush,230));
            tmpRect.set(fx-r,wingY0-h*0.0045f-r*0.55f,fx+r,
                wingY0-h*0.0045f+r*0.25f);
            c.drawOval(tmpRect,p);
        }
        // v4.0.23 wash glow gedung dasar DIBUANG: grid
        // jendela harus terbaca jelas, bukan abstrak.
        // drum kaca teal gelap proporsional di kaki tiang
        vRect411(c,cx-w*0.034f,mainY0-h*0.014f,cx+w*0.034f,
            mainY0+h*0.003f,tealDk,outline,ow*0.8f);
        vRect411(c,cx-w*0.034f,mainY0-h*0.014f,cx-w*0.020f,
            mainY0+h*0.003f,teal,outline,0);
        vRect411(c,cx-w*0.036f,mainY0-h*0.0165f,cx+w*0.036f,
            mainY0-h*0.0135f,teal,outline,ow*0.7f);
        // ---- tiang biru muda: highlight kiri bertahap + strip
        // bayangan tipis tepi kanan, silinder terasa lebih halus ----
        float shTop=h*0.437f, shBot=h*0.716f; // tiang lebih tinggi
        float hwT=w*0.0175f, hwB=w*0.0200f;
        poly383(c,new float[]{cx-hwB,shBot,cx-hwT,shTop,
            cx+hwT,shTop,cx+hwB,shBot},shaft,255);
        poly383(c,new float[]{cx-hwT,shTop,cx-hwT*0.38f,shTop,
            cx-hwB*0.38f,shBot,cx-hwB,shBot},shaftHi,255);
        poly383(c,new float[]{cx-hwT*0.38f,shTop,cx-hwT*0.05f,shTop,
            cx-hwB*0.05f,shBot,cx-hwB*0.38f,shBot},shaftHi,105);
        poly383(c,new float[]{cx+hwT*0.58f,shTop,cx+hwT,shTop,
            cx+hwB,shBot,cx+hwB*0.58f,shBot},shaftSh,165);
        // sisi tiang melengkung cekung halus seperti foto
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(ow);
        p.setColor(alpha(outline,195));
        path.reset(); path.moveTo(cx-hwT,shTop);
        path.quadTo(cx-hwT*0.72f,(shTop+shBot)/2f,cx-hwB,shBot);
        c.drawPath(path,p);
        path.reset(); path.moveTo(cx+hwT,shTop);
        path.quadTo(cx+hwT*0.72f,(shTop+shBot)/2f,cx+hwB,shBot);
        c.drawPath(path,p); p.setStyle(Paint.Style.FILL);
        if(night>0.03f){
            p.setStyle(Paint.Style.FILL); p.setDither(true);
            // satu rona AQI saja memudar ke putih, lembut
            gradCols3[0]=alpha(aqiCol,(int)(105*night*fogDim));
            gradCols3[1]=alpha(lerpColor(aqiCol,0xFFFFFFFF,0.45f),(int)(80*night*fogDim));
            gradCols3[2]=alpha(0xFFF2F7FA,(int)(55*night*fogDim));
            p.setShader(new LinearGradient(0,shTop,0,shBot,
                gradCols3,GRAD_POS3,Shader.TileMode.CLAMP));
            Path sh=new Path();
            sh.moveTo(cx-hwB,shBot); sh.lineTo(cx-hwT,shTop);
            sh.lineTo(cx+hwT,shTop); sh.lineTo(cx+hwB,shBot); sh.close();
            c.drawPath(sh,p); p.setShader(null); p.setDither(false);
            // v4.0.23 glow kepala/tiang atas DIBUANG: lampu
            // kepala hanya grid jendela, tidak bocor keluar.
        }
        // ---- cincin platform sepasang tipis + railing halus ----
        float ryT=h*0.642f, ryB=h*0.660f;
        // v4.0.17 badan ring tengah menyatu tiang (tidak patah)
        vRect411(c,cx-w*0.021f,ryT,cx+w*0.021f,ryB,tealDk,outline,0);
        vRect411(c,cx-w*0.029f,ryT-h*0.0032f,cx+w*0.029f,
            ryT+h*0.0004f,tealDk,outline,ow*0.7f);
        vRect411(c,cx-w*0.029f,ryB-h*0.0004f,cx+w*0.029f,
            ryB+h*0.0032f,tealDk,outline,ow*0.7f);
        line383(c,cx-w*0.029f,(ryT+ryB)/2f,cx+w*0.029f,
            (ryT+ryB)/2f,tealDk,175,Math.max(0.9f,w*0.0018f));
        for(int i=-4;i<=4;i++){
            float vx=cx+i*w*0.0058f;
            line383(c,vx,ryT,vx,ryB,tealDk,235,
                Math.max(1f,w*0.002f));
        }
        c.save(); c.translate(0,-h*0.055f); // kepala utuh naik
        // ---- v4.0.16 kepala berisi berundak (foto 152581):
        // under-deck trapesium terbalik + underside gelap
        // melengkung, dek bawah silinder lebar 3 baris jendela,
        // dek atas lebih kecil 2 baris, piringan overhang putih
        // lebar, mahkota silinder putih, piringan antena tipis.
        // Lebar terhadap diameter tiang (~0,031w): dek bawah
        // ~4,3x, dek atas ~3,4x, piringan ~3,0x, mahkota ~2,2x.
        poly383(c,new float[]{cx-w*0.022f,h*0.496f,cx-w*0.076f,h*0.482f,
            cx+w*0.076f,h*0.482f,cx+w*0.022f,h*0.496f},tealDk,255);
        // underside shadow melengkung di bawah dek bawah
        path.reset();
        path.moveTo(cx-w*0.076f,h*0.482f);
        path.quadTo(cx,h*0.502f,cx+w*0.076f,h*0.482f);
        path.quadTo(cx,h*0.491f,cx-w*0.076f,h*0.482f);
        path.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(lerpColor(tealDk,0xFF0A1E2A,0.55f),235));
        c.drawPath(path,p);
        line383(c,cx-w*0.050f,h*0.486f,cx+w*0.050f,h*0.486f,
            outline,120,Math.max(0.9f,w*0.0018f));
        // v4.0.28 DESAIN ULANG kepala: rusuk radial underside
        // dek bawah (struktur penopang terbaca), lebar kepala
        // GEMUK tidak berubah sama sekali.
        for(int i=-6;i<=6;i++){
            float u=i/6f;
            line383(c,cx+u*w*0.020f,h*0.494f,
                cx+u*w*0.074f,h*(0.484f+0.004f*Math.abs(u)),
                outline,150,Math.max(1f,w*0.0022f));
        }
        vDeck411(c,w,h,cx,w*0.078f,h*0.434f,h*0.482f,
            teal,tealDk,outline,dot,aqiCol,night*fogDim,3,15);
        // lis gelap pembatas antar dek (band peralatan foto)
        vRect411(c,cx-w*0.068f,h*0.428f,cx+w*0.068f,h*0.434f,
            tealDk,outline,ow*0.7f);
        // v4.0.28 band peralatan: ventilasi + panel berderet,
        // lampu kecil malam hanya di band (tidak bocor keluar)
        for(int i=0;i<11;i++){
            float x=cx-w*0.060f+i*w*0.012f;
            vRect411(c,x,h*0.4295f,x+w*0.007f,h*0.4325f,
                outline,outline,0);
        }
        if(night>0.03f){
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFFFD98A,(int)(220*night*fogDim)));
            for(int i=0;i<6;i++)
                c.drawCircle(cx-w*0.050f+i*w*0.020f,h*0.431f,
                    Math.max(0.9f,w*0.0018f),p);
        }
        vDeck411(c,w,h,cx,w*0.064f,h*0.396f,h*0.428f,
            tealLt,teal,outline,dot,0xFFFFD98A,night*fogDim,2,13);
        // piringan overhang putih lebar + bayangan bawahnya
        path.reset();
        path.moveTo(cx-w*0.056f,h*0.392f);
        path.quadTo(cx,h*0.400f,cx+w*0.056f,h*0.392f);
        path.lineTo(cx+w*0.056f,h*0.388f);
        path.quadTo(cx,h*0.384f,cx-w*0.056f,h*0.388f);
        path.close();
        p.setStyle(Paint.Style.FILL); p.setColor(alpha(cream,255));
        c.drawPath(path,p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(ow*0.7f);
        p.setColor(alpha(outline,200)); c.drawPath(path,p);
        p.setStyle(Paint.Style.FILL);
        // mahkota silinder putih berisi + piringan antena tipis
        vRect411(c,cx-w*0.042f,h*0.372f,cx+w*0.042f,h*0.389f,
            cream,outline,ow*0.7f);
        vRect411(c,cx-w*0.042f,h*0.372f,cx-w*0.025f,h*0.389f,
            lerpColor(cream,0xFFFFFFFF,0.45f),outline,0);
        // v4.0.28 mahkota: ring jendela kecil melingkar +
        // lis atas/bawah, silinder terbaca berisi bukan polos
        for(int i=0;i<9;i++){
            float u=-1f+2f*i/8f;
            float x=cx+(float)Math.sin(u*Math.PI/2.0)*w*0.038f;
            int wc=night>0.03f?lerpColor(tealDk,0xFFFFC978,
                night*0.8f*fogDim):tealDk;
            vRect411(c,x-w*0.0032f,h*0.376f,x+w*0.0032f,
                h*0.385f,wc,outline,Math.max(0.8f,w*0.0016f));
        }
        line383(c,cx-w*0.042f,h*0.374f,cx+w*0.042f,h*0.374f,
            outline,170,Math.max(0.9f,w*0.0018f));
        line383(c,cx-w*0.042f,h*0.387f,cx+w*0.042f,h*0.387f,
            outline,170,Math.max(0.9f,w*0.0018f));
        vRect411(c,cx-w*0.032f,h*0.366f,cx+w*0.032f,h*0.372f,
            tealDk,outline,ow*0.7f);
        // dua piringan parabola putih kecil di dasar antena
        for(int i=-1;i<=1;i+=2){
            p.setStyle(Paint.Style.FILL); p.setColor(alpha(cream,255));
            c.drawCircle(cx+i*w*0.021f,h*0.359f,w*0.0068f,p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(0.9f,w*0.0018f));
            p.setColor(alpha(outline,190));
            c.drawCircle(cx+i*w*0.021f,h*0.359f,w*0.0068f,p);
        }
        p.setStyle(Paint.Style.FILL);
        // ---- antena segmen SOLID merah-krem: lebar meruncing
        // mulus simetris (kontinu antar segmen), ujung tajam ----
        float[] segY={0.230f,0.247f,0.264f,0.283f,0.302f,0.322f,
                      0.342f,0.358f,0.368f};
        for(int i=0;i<segY.length-1;i++){
            float f0=(segY[i]-0.230f)/0.138f;
            float f1=(segY[i+1]-0.230f)/0.138f;
            float hw0=w*(0.0010f+0.0108f*(float)Math.pow(f0,1.15));
            float hw1=w*(0.0010f+0.0108f*(float)Math.pow(f1,1.15));
            poly383(c,new float[]{cx-hw1,h*segY[i+1],cx-hw0,h*segY[i],
                cx+hw0,h*segY[i],cx+hw1,h*segY[i+1]},
                (i%2==0)?red:cream,255);
            line383(c,cx-hw0,h*segY[i],cx-hw1,h*segY[i+1],
                outline,150,ow*0.65f);
            line383(c,cx+hw0,h*segY[i],cx+hw1,h*segY[i+1],
                outline,150,ow*0.65f);
        }
        poly383(c,new float[]{cx,h*0.218f,cx-w*0.0013f,h*0.231f,
            cx+w*0.0013f,h*0.231f},red,255);
        if(night>0.03f){
            float[] by={0.232f,0.282f,0.330f,0.362f};
            for(int i=0;i<by.length;i++){
                double bl=0.5+0.5*Math.sin(nowMs/950.0+i*1.7);
                p.setStyle(Paint.Style.FILL);
                drawFeatherGlow(c,cx,h*by[i],w*0.026f,0xFFFF3B30,
                    night*(0.25f+0.75f*(float)bl)*fogDim);
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(0xFFFF4A3C,
                    (int)(255*night*(0.30+0.70*bl)*fogDim)));
                c.drawCircle(cx,h*by[i],Math.max(1.4f,w*0.003f),p);
            }
        }
        c.restore(); // selesai kepala+antena geser naik
        if(sil>0.03f){
            float dir=sunProg<0.5f?-1f:1f;
            int rim=0xFFFF9A4D;
            float sunNear=frameSunX>-1f?clamp01(1.0-Math.abs(
                frameSunX/w-0.79f)/0.28f):0f;
            int ra=(int)(235*sil*fogDim*(0.65f+0.85f*sunNear
                *Math.max(0.25f,frameSunStrength)));
            float rw=Math.max(1.1f,w*0.0028f);
            line383(c,cx+dir*w*0.080f,h*0.381f,cx+dir*w*0.080f,
                h*0.425f,rim,ra,rw);
            line383(c,cx+dir*w*0.066f,h*0.343f,cx+dir*w*0.066f,
                h*0.371f,rim,ra,rw*0.9f);
            line383(c,cx+dir*hwT,shTop,cx+dir*hwB,shBot,rim,ra,rw);
            line383(c,cx+dir*w*0.0012f,h*0.177f,cx+dir*w*0.0115f,
                h*0.311f,rim,(int)(ra*0.85f),rw*0.8f);
            line383(c,dir>0?bx1:bx0,dir>0?mainY0:wingY0,
                dir>0?bx1:bx0,by1,rim,(int)(ra*0.8f),rw*0.85f);
        }
        if("winter".equals(season)){
            float sf=(0.35f+0.65f*t)*fogDim;
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFF4FAFF,(int)(185*sf)));
            // salju tipis hanya slab dek bawah, mahkota, atap
            // gedung (kedua tingkat), dan cincin platform
            c.drawRect(cx-w*0.080f,h*0.3755f,cx+w*0.080f,h*0.379f,p);
            c.drawRect(cx-w*0.035f,h*0.314f,cx+w*0.035f,h*0.317f,p);
            c.drawRect(mainX0-w*0.002f,mainY0-h*0.0062f,
                bx1+w*0.002f,mainY0-h*0.0032f,p);
            c.drawRect(bx0-w*0.002f,wingY0-h*0.0062f,
                wingX1+w*0.001f,wingY0-h*0.0032f,p);
            c.drawRect(cx-w*0.029f,ryT-h*0.006f,cx+w*0.0255f,
                ryT-h*0.0032f,p);
        }
        if(night>0.03f&&frameMoonStrength421>0.02f){
            // rim perak bulan di sisi tiang/dek menghadap bulan
            float mdir=moonAA403[1]<180?-1f:1f;
            int ma=(int)(150*night*frameMoonStrength421*fogDim);
            line383(c,cx+mdir*w*0.080f,h*0.381f,cx+mdir*w*0.080f,
                h*0.425f,0xFFE8F1FA,ma,Math.max(1.1f,w*0.0026f));
            line383(c,cx+mdir*hwT,shTop,cx+mdir*hwB,shBot,
                0xFFE8F1FA,ma,Math.max(1.1f,w*0.0026f));
        }
        c.restore();
    }
    // ===== v4.0.13 area bawah Korea: hutan berlapis + pohon
    // gugur fenologi + jalan bersih + lampu soft + dermaga +
    // danau. Overlay vektor di atas aset KR (aset tidak diubah),
    // menutup pola lama yang dikeluhkan Wahyu: pinus bertumpuk
    // jadi blok datar, coretan di badan jalan, halo lampu
    // lingkaran bertepi keras dari lapisan KR-lamps, dan garis
    // danau putus seragam. Namsan/menara samping/gunung/
    // apartemen/asap/ranting kiri atas/magpie/bendera TIDAK
    // disentuh: overlay hanya y>=0,752 dan berhenti di kiri
    // teras/gedung dasar (x<0,69 di atas y 0,805). Posisi pohon
    // deterministik (hash seed tetap), tanpa alokasi per frame
    // selain gradien lampu/danau. Fenologi memakai effDoy()
    // yang sama dengan ranting kiri atas: putar tahun > slider
    // bulan > chip musim > kalender asli + geser anomali suhu,
    // jadi panel simulasi menggerakkan hutan ini serentak.
    // v4.0.15 kurva switchback lebih landai, ujung atas
    // tuck-in landing teras, ujung bawah ke papan dermaga.
    // v4.0.21 Prompt Final: SATU lengkung C landai dari
    // tangga teras turun menyusuri lereng ke foreground kiri
    // bawah (seperti foto Hanyangdoseong), BUKAN lekukan S
    // ekstrem lama yang berakhir di kotak dermaga.
    // v4.0.22 koreksi Wahyu: tembok parapet DIBUANG, kembali
    // jalan setapak berbentuk S landai (lekuk berbalik arah
    // di tengah) dari tangga teras menyambung pangkal
    // dermaga, warna kayu sama dengan dermaga.
    // ===== LowerPierAndTrailLayer (dibuat ulang dari nol,
    // v4.0.22 koreksi Wahyu): SATU kurva induk dari pojok
    // kiri bawah dermaga, kontinu tanpa seam ke jalan
    // setapak S menanjak sampai gerbang Namsan. Seluruh
    // geometri lama (pier/road/lampPos terpisah, tembok
    // nyangkut, pondasi raksasa, poligon orphan lereng)
    // DIPURGE; tidak ada fallback draw lama yang terpanggil.
    // Titik kontrol {x,y,halfWidth(w),sideDepth(h)}:
    private static final float[][] LOWER_CTRL={
        {-0.050f,0.968f,0.048f,0.016f},{0.060f,0.962f,0.046f,0.015f},
        {0.180f,0.955f,0.040f,0.013f},{0.280f,0.949f,0.032f,0.011f},
        {0.335f,0.944f,0.024f,0.009f},{0.400f,0.930f,0.018f,0.007f},
        {0.462f,0.898f,0.015f,0.006f},{0.475f,0.866f,0.013f,0.005f},
        {0.505f,0.840f,0.011f,0.005f},{0.565f,0.820f,0.0095f,0.004f},
        {0.635f,0.806f,0.0085f,0.004f},{0.692f,0.799f,0.008f,0.004f}};
    private static final int LOWER_N=160;
    // cache geometri per resolusi (anti-flicker OriginOS):
    // dibangun sekali per ukuran surface, dibuang saat
    // ukuran berubah/release/trim; per frame hanya membaca.
    private int lowerGeomW=0,lowerGeomH=0;
    private float[] lowerCx,lowerCy,lowerNx,lowerNy,lowerHalf,lowerDepth;
    // v4.0.23 cache bitmap STATIS LowerPier (dek/pagar/tiang
    // pancang/socket/dudukan): dulu +-1.630 draw call/frame
    // digambar ulang walau gambarnya diam; kini strip bawah
    // (y 0,76h..h) dirender sekali per kunci keadaan lalu
    // per frame cukup 1 drawBitmap. Elemen dinamis (riak
    // kaki tiang, bendera kibar, lampion goyang, lampu
    // kedip/pendar + tiang/lengannya) tetap per frame di
    // atas cache. Dibuang di trimMemory()/release().
    private Bitmap lowerCache423=null;
    private long lowerCacheKey423=Long.MIN_VALUE;
    private int lowerCacheW423=0,lowerCacheH423=0;
    private int lowerCacheFailW423=0,lowerCacheFailH423=0;
    private int lowerMainIdx=0; private int[] lowerPoleIdx=null;
    private final float[] lowerFlagVerts=new float[17*9*2];
    private final int[] lowerFlagColors=new int[17*9];
    private void lowerGeom(int w,int h){
        if(lowerCx!=null&&lowerGeomW==w&&lowerGeomH==h)return;
        lowerGeomW=w; lowerGeomH=h;
        lowerCx=new float[LOWER_N]; lowerCy=new float[LOWER_N];
        lowerNx=new float[LOWER_N]; lowerNy=new float[LOWER_N];
        lowerHalf=new float[LOWER_N]; lowerDepth=new float[LOWER_N];
        int m=LOWER_CTRL.length;
        for(int i=0;i<LOWER_N;i++){
            float u=i/(float)(LOWER_N-1)*(m-1);
            int seg=Math.min(m-2,(int)u); float f=u-seg;
            float[] p0=LOWER_CTRL[Math.max(0,seg-1)],p1=LOWER_CTRL[seg];
            float[] p2=LOWER_CTRL[seg+1],p3=LOWER_CTRL[Math.min(m-1,seg+2)];
            for(int k=0;k<2;k++){
                float v=0.5f*((2f*p1[k])+(-p0[k]+p2[k])*f
                    +(2f*p0[k]-5f*p1[k]+4f*p2[k]-p3[k])*f*f
                    +(-p0[k]+3f*p1[k]-3f*p2[k]+p3[k])*f*f*f);
                if(k==0)lowerCx[i]=v*w; else lowerCy[i]=v*h;
            }
            lowerHalf[i]=(p1[2]+(p2[2]-p1[2])*f)*w;
            lowerDepth[i]=(p1[3]+(p2[3]-p1[3])*f)*h;
        }
        for(int i=0;i<LOWER_N;i++){
            int a=Math.max(0,i-1),b=Math.min(LOWER_N-1,i+1);
            float tx=lowerCx[b]-lowerCx[a],ty=lowerCy[b]-lowerCy[a];
            float tl=(float)Math.sqrt(tx*tx+ty*ty);
            // normal sisi depan (ke air/penonton); sisi belakang=-n
            lowerNx[i]=tl>0?-ty/tl:0f; lowerNy[i]=tl>0?tx/tl:1f;
        }
        // tiang utama: sisi KANAN dermaga (dekat join jalan)
        lowerMainIdx=0;
        for(int i=0;i<LOWER_N;i++)
            if(Math.abs(lowerCx[i]-0.305f*w)
                <Math.abs(lowerCx[lowerMainIdx]-0.305f*w))lowerMainIdx=i;
        // v4.0.22 koreksi Wahyu: bendera+tiang DIBANYAKIN.
        // 13 tiang rapat sepanjang dermaga->jalan S->gerbang
        // (termasuk tiang utama kanan dermaga di fr 0,32),
        // semua terikat kurva induk yang sama, skala perspektif
        // dari lebar dek setempat.
        lowerPoleIdx=new int[13];
        float[] fr={0.045f,0.115f,0.185f,0.255f,0.32f,0.395f,
            0.47f,0.545f,0.62f,0.695f,0.775f,0.865f,0.955f};
        for(int j=0;j<13;j++)lowerPoleIdx[j]=(int)(fr[j]*(LOWER_N-1));
    }
    private final Path lowerPath413=new Path();
    private int lowerShade413(int dayCol,int nightCol,float t,
                              double elev,String season){
        return lowerShadeSil423(dayCol,nightCol,t,
            (float)LiveLogic.namsanSilhouette409(elev),
            Math.max(0f,Math.min(1f,smoothFogF)),
            "winter".equals(season));
    }
    /** Inti lowerShade413 dengan siluet/kabut/musim eksplisit
     *  supaya cache statis LowerPier bisa menggambar dengan
     *  nilai TERKUANTISASI yang sama persis dengan kuncinya
     *  (gambar tidak bergantung arah masuk bucket). */
    private int lowerShadeSil423(int dayCol,int nightCol,float t,
                                 float sil,float fogF,boolean winter){
        int col=lerpColor(nightCol,dayCol,clamp01(0.10f+0.90f*t));
        if(winter)
            col=lerpColor(col,0xFFB8B8AC,0.16f);
        if(sil>0.01f)col=lerpColor(col,0xFF3E3A5E,0.30f*sil); // v4.0.15 senja indigo lembut
        fogF=Math.max(0f,Math.min(1f,fogF));
        if(fogF>0.02f){
            int fogCol=lerpColor(0xFF54626E,0xFFCBD8DC,
                clamp01(0.10f+0.90f*t));
            col=lerpColor(col,fogCol,0.40f*fogF);
        }
        return col;
    }
    private float lowerTrailDist(float x,float y){
        float best=9f;
        for(int i=0;i<LOWER_CTRL.length-1;i++){
            float ax=LOWER_CTRL[i][0],ay=LOWER_CTRL[i][1];
            float bx=LOWER_CTRL[i+1][0],by=LOWER_CTRL[i+1][1];
            float dx=bx-ax,dy=(by-ay)*2.1f;
            float px=x-ax,py=(y-ay)*2.1f;
            float len2=dx*dx+dy*dy;
            float u=len2<=0f?0f:Math.max(0f,Math.min(1f,
                (px*dx+py*dy)/len2));
            float ex=px-dx*u,ey=py-dy*u;
            float d=(float)Math.sqrt(ex*ex+ey*ey);
            if(d<best)best=d;
        }
        return best;
    }
    // v4.0.21 Prompt Final: vegetasi statis di-cache offscreen
    // per (width,height,bucketKey musim/cahaya/salju/awan);
    // per frame hanya drawBitmap + foreground sway + jalur.
    private Bitmap vegCache421=null;
    private long vegCacheKey421=Long.MIN_VALUE;
    private void forest413(Canvas c,int w,int h,long nowMs,float t,
                           double elev,String season,float snowF){
        long key=((long)w<<48)|((long)h<<32)
            |((long)Math.round(t*16f)<<27)
            |((long)(effDoy()/5.0)<<18)
            |((long)Math.round(snowF*10f)<<14)
            |((long)Math.round(Math.max(0f,smoothFogF)*10f)<<10)
            // smoothCloudF TIDAK dipakai forestStatic421;
            // dulu ikut kunci sehingga cache vegetasi dibangun
            // ulang berkali-kali selama transisi mendung.
            |(season==null?0:season.hashCode()&0x3f);
        int y0=(int)(h*0.70f), ch=h-y0;
        // v4.0.22 guard OOM/recycled: createBitmap tanpa
        // try/catch dulu bisa crash frame; bitmap recycled
        // (release di tengah) tidak boleh digambar. Gagal
        // alokasi = gambar langsung tanpa cache frame ini.
        if(vegCache421!=null&&(vegCache421.isRecycled()
                ||vegCache421.getWidth()!=w
                ||vegCache421.getHeight()!=ch)){
            if(!vegCache421.isRecycled())vegCache421.recycle();
            vegCache421=null; vegCacheKey421=Long.MIN_VALUE;
        lowerCx=null; lowerPoleIdx=null; lowerGeomW=0; lowerGeomH=0;
        }
        if(vegCache421==null){
            try{ vegCache421=Bitmap.createBitmap(w,ch,
                    Bitmap.Config.ARGB_8888); }
            catch(Throwable oom){ vegCache421=null; }
            vegCacheKey421=Long.MIN_VALUE;
        }
        if(vegCache421==null){
            forestStatic421(c,w,h,t,elev,season,snowF);
            foregroundVeg421(c,w,h,nowMs,t,elev,season,snowF);
            return;
        }
        if(key!=vegCacheKey421){
            vegCacheKey421=key;
            vegCache421.eraseColor(0);
            Canvas cc=new Canvas(vegCache421);
            cc.translate(0,-y0);
            forestStatic421(cc,w,h,t,elev,season,snowF);
        }
        p.setStyle(Paint.Style.FILL); p.setAlpha(255);
        p.setShader(null);
        c.drawBitmap(vegCache421,0,y0,p);
        foregroundVeg421(c,w,h,nowMs,t,elev,season,snowF);
    }
    // v4.0.21 revisi vegetasi: hutan SILUET BERLAPIS rapat
    // seperti referensi Wahyu (153197/153196/153195) — 4 lapis
    // kedalaman biru-teal-hutan, tepi atas tiap lapis adalah
    // deretan puncak pinus bertingkat bervariasi ukuran/tinggi
    // + tajuk gugur membulat menyatu, kabut antar lapis, musim
    // kontinu. Bukan pohon individu di atas pita datar, bukan
    // segitiga seragam, bukan blob oval.
    private float vegContour421(float x,float top,float dip,int seed){
        float y=top-0.020f*x
            +0.005f*(float)Math.sin(x*9.0+seed*1.7)
            +0.003f*(float)Math.sin(x*23.0+seed);
        if(x>0.60f){ // clearance pondasi/teras kanan: vegetasi
            // mundur total ke bawah muka teras (y>=0,838) supaya
            // gedung dasar + pondasi Namsan utuh terlihat
            float f=Math.min(1f,(x-0.60f)/0.08f);
            f=f*f*(3f-2f*f);
            y+=dip*f;
            // lantai clearance MENURUN miring ke kanan
            // mengikuti lereng, bukan pita datar gelap
            float floor=0.838f+0.055f*Math.max(0f,x-0.68f);
            if(y<floor)y=y+(floor-y)*f;
        }
        return y;
    }
    // faktor tinggi pohon di zona clearance pondasi: pohon
    // menyusut jadi semak rendah di kanan, tidak menutup
    // gedung dasar/teras (puncak selalu di bawah y 0,824)
    // tepi atas lereng tanah: mengikuti kontur vegetasi di
    // kiri (di bawah jendela apartemen y>=0,728) dan turun
    // ke bawah muka teras di kanan (y>=0,822), BUKAN blok
    // persegi y0,75 yang menutup jendela/kaca gedung dasar
    // + apartemen (koreksi Wahyu titik bendera-angin).
    private float slopeTop421(float x){
        float y=vegContour421(x,0.762f,0.045f,42101)+0.020f;
        if(x>0.60f){
            float f=Math.min(1f,(x-0.60f)/0.10f);
            f=f*f*(3f-2f*f);
            float terr=0.822f+0.028f*Math.max(0f,x-0.68f);
            y=y*(1f-f)+terr*f;
        }
        return y;
    }
    private void slopePath421(int w,int h){
        lowerPath413.reset();
        lowerPath413.moveTo(-0.02f*w,h*slopeTop421(-0.02f));
        for(float x=0f;x<=1.02f;x+=0.02f)
            lowerPath413.lineTo(w*x,h*slopeTop421(x));
        lowerPath413.lineTo(1.02f*w,h*0.97f);
        lowerPath413.lineTo(-0.02f*w,h*0.97f);
        lowerPath413.close();
    }
    // ===== v4.0.26 DESAIN ULANG TOTAL vegetasi (Wahyu:
    // "masih kurang, malah jadi aneh, desain ulang detail
    // dari nol"). Pita horizontal 4 lapis + detail oval +
    // semak tambalan DIBUANG. Pengganti: hutan pohon
    // INDIVIDU berlapis kedalaman di atas satu lereng
    // gradasi kontinu: baris belakang kecil pudar, baris
    // depan besar detail (batang, cabang, tajuk multi-
    // lobus / pinus bertingkat scallop), palet per pohon
    // mengikuti musim kontinu, sorot sisi matahari.
    // Di-cache statis (forest413), per frame 1 bitmap.
    private int vegPal426(int row,float aut,float spr,float win,
                          float t,double elev,String season,int seed,int i){
        // palet dasar per kedalaman: jauh terang pudar -> depan gelap
        int[] base={0xFF5E9478,0xFF47805F,0xFF356B4C,0xFF26543C,0xFF1A4230};
        int[] night={0xFF1C3440,0xFF162C34,0xFF12242C,0xFF0E1E26,0xFF0A1820};
        int day=base[Math.min(4,row)];
        float v=(float)LiveLogic.hash01(seed+71,i);
        day=lerpColor(day,v<0.5f?0xFF7FB069:0xFF1E4D38,Math.abs(v-0.5f)*0.55f);
        if(spr>0.03f){ // semi: hijau muda + sebagian sakura
            day=lerpColor(day,0xFF8FC97A,0.45f*spr);
            if(LiveLogic.hash01(seed+72,i)<0.10f*spr+0.01f)
                day=lerpColor(day,0xFFE8A8BC,0.52f*spr);
        }
        if(aut>0.03f){ // gugur: tiap pohon warna sendiri
            int[] ap={0xFFC73E2E,0xFFE86A3C,0xFFF2C14E,0xFFB85A30,0xFF8A6A3A};
            int pick=ap[(int)(LiveLogic.hash01(seed+73,i)*5)%5];
            day=lerpColor(day,pick,(0.45f+0.5f*(float)LiveLogic.hash01(seed+74,i))*aut);
        }
        if(win>0.03f) // dingin: teal tua, bukan abu/pita pucat
            day=lerpColor(day,row<2?0xFF3E6E62:0xFF2A5248,0.80f*win);
        return lowerShade413(day,night[Math.min(4,row)],t,elev,season);
    }
    private void tree426(Canvas c,int w,int h,float cx,float baseY,
                         float th,int row,int col,float snowF,
                         int seed,int i,boolean pine){
        float asp=(float)w/h;
        int dark=lerpColor(col,0xFF06150E,0.38f);
        int lite=lerpColor(col,0xFFE8F2C8,0.20f);
        int trunk=lerpColor(col,0xFF3A2A20,0.72f);
        float lean=((float)LiveLogic.hash01(seed+81,i)-0.5f)*th*0.10f;
        // bayangan kontak
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(0xFF06120C,70));
        tmpRect.set(w*(cx-th*0.34f),h*(baseY-0.002f),
            w*(cx+th*0.34f),h*(baseY+0.004f));
        c.drawOval(tmpRect,p);
        if(pine){
            // batang pendek + 4 tingkat cabang scallop melengkung
            float tw=Math.max(1.1f,w*th*0.045f);
            line383(c,w*cx,h*baseY,w*(cx+lean*0.4f),
                h*(baseY-th*0.30f),trunk,255,tw);
            for(int k=0;k<4;k++){
                float f=k/4f;
                float cy=baseY-th*(0.16f+0.21f*k);
                float hw=th*(0.40f-0.085f*k)
                    *(0.88f+0.24f*(float)LiveLogic.hash01(seed+82,i*4+k));
                float ccx=cx+lean*f;
                int cc=k%2==0?col:lerpColor(col,dark,0.35f);
                p.setColor(alpha(cc,255));
                lowerPath413.reset();
                lowerPath413.moveTo(w*(ccx-hw),h*cy);
                // tepi bawah scallop: 4 lengkung gantung
                for(int q=1;q<=4;q++){
                    float fx=ccx-hw+2f*hw*q/4f;
                    float mx=ccx-hw+2f*hw*(q-0.5f)/4f;
                    lowerPath413.quadTo(w*mx,h*(cy+th*0.075f),
                        w*fx,h*(cy-th*0.012f));
                }
                lowerPath413.quadTo(w*(ccx+hw*0.55f),h*(cy-th*0.17f),
                    w*(ccx+lean*0.25f),h*(cy-th*0.235f));
                lowerPath413.quadTo(w*(ccx-hw*0.55f),h*(cy-th*0.17f),
                    w*(ccx-hw),h*cy);
                lowerPath413.close();
                c.drawPath(lowerPath413,p);
                // sorot atas tingkat
                p.setColor(alpha(lite,66));
                tmpRect.set(w*(ccx-hw*0.55f),h*(cy-th*0.20f),
                    w*(ccx+hw*0.30f),h*(cy-th*0.10f));
                c.drawOval(tmpRect,p);
            }
            if(snowF>0.03f){
                p.setColor(alpha(0xFFEAF3F8,(int)(120*snowF)));
                tmpRect.set(w*(cx+lean-th*0.10f),h*(baseY-th*1.005f),
                    w*(cx+lean+th*0.10f),h*(baseY-th*0.955f));
                c.drawOval(tmpRect,p);
            }
        }else{
            // pohon gugur: batang bercabang + tajuk 6 lobus
            float tw=Math.max(1.2f,w*th*0.055f);
            float topY=baseY-th*0.52f;
            line383(c,w*cx,h*baseY,w*(cx+lean),h*topY,trunk,255,tw);
            for(int b=0;b<3;b++){
                float dir=b==0?-1f:b==1?1f:0.25f;
                line383(c,w*(cx+lean*0.6f),h*(baseY-th*0.34f),
                    w*(cx+lean+dir*th*0.26f),h*(topY-th*0.10f),
                    trunk,235,tw*0.55f);
            }
            float cr=th*0.30f; // jari-jari tajuk (satuan h)
            float ccx=cx+lean, ccy=baseY-th*0.72f;
            for(int q=0;q<7;q++){
                double a=q/7.0*Math.PI*2+LiveLogic.hash01(seed+83,i)*2.0;
                float rr=q==0?0f:cr*(0.52f+0.20f*(float)LiveLogic.hash01(seed+84,i*7+q));
                float lx=ccx+(float)Math.cos(a)*rr/asp;
                float ly=ccy+(float)Math.sin(a)*rr*0.78f;
                float lr=cr*(q==0?0.68f:0.44f+0.18f*(float)LiveLogic.hash01(seed+85,i*7+q));
                int cc=q%3==0?lerpColor(col,dark,0.30f):col;
                p.setColor(alpha(cc,255));
                tmpRect.set(w*lx-w*lr/asp,h*(ly-lr*0.82f),
                    w*lx+w*lr/asp,h*(ly+lr*0.82f));
                c.drawOval(tmpRect,p);
            }
            // sorot matahari kiri-atas tajuk + bintik daun
            p.setColor(alpha(lite,74));
            tmpRect.set(w*(ccx-cr*0.62f/asp),h*(ccy-cr*0.72f),
                w*(ccx+cr*0.05f/asp),h*(ccy-cr*0.05f));
            c.drawOval(tmpRect,p);
            for(int q=0;q<6;q++){
                float lx=ccx+((float)LiveLogic.hash01(seed+86,i*6+q)-0.5f)*cr*1.5f/asp;
                float ly=ccy+((float)LiveLogic.hash01(seed+87,i*6+q)-0.5f)*cr*1.15f;
                p.setColor(alpha(q%2==0?lite:dark,q%2==0?58:66));
                float rr=w*cr*0.10f/asp;
                tmpRect.set(w*lx-rr,h*ly-rr*0.7f,w*lx+rr,h*ly+rr*0.7f);
                c.drawOval(tmpRect,p);
            }
            if(snowF>0.03f){
                p.setColor(alpha(0xFFEAF3F8,(int)(105*snowF)));
                tmpRect.set(w*(ccx-cr*0.55f/asp),h*(ccy-cr*0.92f),
                    w*(ccx+cr*0.45f/asp),h*(ccy-cr*0.62f));
                c.drawOval(tmpRect,p);
            }
        }
    }
    private void forestStatic421(Canvas c,int w,int h,float t,
                           double elev,String season,float snowF){
        float[] mix=vegMix423();
        float aut=mix[3], spr=mix[1], win=mix[0];
        // satu lereng tanah gradasi kontinu (tanpa pita)
        int gTop=lowerShade413(lerpColor(lerpColor(0xFF3E7A54,
            0xFF7A5638,aut*0.55f),0xFF35685A,win*0.85f),
            0xFF10242E,t,elev,season);
        int gBot=lowerShade413(lerpColor(lerpColor(0xFF14382A,
            0xFF4A3222,aut*0.55f),0xFF1E4238,win*0.85f),
            0xFF060F16,t,elev,season);
        p.setStyle(Paint.Style.FILL); p.setDither(true);
        gradCols3[0]=alpha(gTop,255);
        gradCols3[1]=alpha(lerpColor(gTop,gBot,0.55f),255);
        gradCols3[2]=alpha(gBot,255);
        p.setShader(new LinearGradient(0,h*0.74f,0,h*1.0f,
            gradCols3,GRAD_POS3,Shader.TileMode.CLAMP));
        slopePath421(w,h);
        c.drawPath(lowerPath413,p);
        p.setShader(null); p.setDither(false);
        // baris pohon belakang -> depan {baseY,treeH,seed,jarak}
        // v4.0.27: baris atas (bawah apartemen) jauh lebih
        // rapat + pohon sedikit lebih besar supaya rimbun
        // menutup celah lereng; baris depan diperkecil dan
        // pangkalnya naik di atas garis danau (0,960)
        // supaya tidak menjorok berantakan ke air.
        float[][] rows={{0.792f,0.046f,46101f,0.016f},
                        {0.828f,0.054f,46202f,0.019f},
                        {0.868f,0.060f,46303f,0.025f},
                        {0.912f,0.064f,46404f,0.034f},
                        {0.952f,0.066f,46505f,0.044f}};
        for(int r=0;r<rows.length;r++){
            float baseY=rows[r][0], th0=rows[r][1];
            int seed=(int)rows[r][2];
            float step=rows[r][3];
            int i=0;
            for(float x=-0.03f;x<1.04f;x+=step,i++){
                float cx=x+step*(0.25f+0.5f*(float)LiveLogic.hash01(seed,i));
                float by=baseY+0.010f*(cx-0.5f)
                    +((float)LiveLogic.hash01(seed+1,i)-0.5f)*0.012f;
                float th=th0*(0.72f+0.55f*(float)LiveLogic.hash01(seed+2,i));
                // clearance pondasi/teras Namsan: pohon kanan
                // menyusut, puncak selalu di bawah y0,826
                if(cx>0.62f){
                    float f=Math.min(1f,(cx-0.62f)/0.10f);
                    th*=1f-0.45f*f;
                    if(by-th<0.826f)th=Math.max(0.016f,by-0.826f);
                }
                // clearance jalur/dermaga: jangan menelan jalan
                float td=lowerTrailDist(cx,by-th*0.45f);
                if(td<0.028f)continue;
                if(td<0.055f)th*=0.62f;
                // depan apartemen: puncak tidak menutup jendela
                if(r==0&&cx<0.70f&&by-th<0.732f)th=by-0.732f;
                boolean pine=LiveLogic.hash01(seed+3,i)
                    <0.52f+0.22f*win-0.10f*aut;
                int col=vegPal426(r,aut,spr,win,t,elev,season,seed,i);
                // v4.0.27 semak bawah (understory) rimbun di
                // bawah apartemen: 3 lobus lebar di pangkal
                // tiap pohon baris atas mengisi celah antar
                // batang, warna sekeluarga pohonnya.
                if(r<3&&cx<0.72f){
                    int sc=lerpColor(col,0xFF06150E,0.18f);
                    p.setStyle(Paint.Style.FILL);
                    for(int q=-1;q<=1;q++){
                        float sx=cx+q*step*0.42f;
                        float sr=step*(0.34f+0.10f*(float)
                            LiveLogic.hash01(seed+91,i*3+q+1));
                        float sy=by-0.006f-0.004f*Math.abs(q);
                        p.setColor(alpha(sc,235));
                        tmpRect.set(w*(sx-sr),h*(sy-sr*0.55f),
                            w*(sx+sr),h*(sy+sr*0.30f));
                        c.drawOval(tmpRect,p);
                    }
                }
                tree426(c,w,h,cx,by,th,r,col,snowF,seed,i,pine);
            }
        }
    }
    /** Rumput foreground sway anchor pangkal di atas siluet
     *  semak tepi danau; magpie tidak disentuh. */
    private void foregroundVeg421(Canvas c,int w,int h,long nowMs,
                                  float t,double elev,String season,
                                  float snowF){
        float[] mix=vegMix423();
        float aut=mix[3], win=mix[0];
        int grass=lowerShade413(lerpColor(lerpColor(0xFF6FA85A,
            0xFFE0AA4E,aut*0.85f),0xFF5E7A8E,win*0.80f),
            0xFF16241E,t,elev,season);
        float sway=windFactor();
        for(int i=0;i<55;i++){
            float x=(float)LiveLogic.hash01(4250,i);
            float baseY=0.938f+0.016f
                *(float)LiveLogic.hash01(4251,i);
            if(lowerTrailDist(x,baseY)<0.055f)continue;
            float gh=h*(0.005f+0.006f
                *(float)LiveLogic.hash01(4252,i));
            float tip=(float)Math.sin(nowMs/900.0+i*1.7)
                *w*0.0035f*(0.35f+sway);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(0.9f,w*0.0017f));
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(alpha(grass,92));
            lowerPath413.reset();
            lowerPath413.moveTo(w*x,h*baseY);
            lowerPath413.quadTo(w*x+tip*0.3f,h*baseY-gh*0.6f,
                w*x+tip,h*baseY-gh);
            c.drawPath(lowerPath413,p);
        }
        p.setStyle(Paint.Style.FILL);
    }

    /** v4.0.24 koreksi Wahyu: semak belukar bawah tidak
     *  jelas (pita abu bergerigi + garis salju putus-putus
     *  terbaca batu/artefak). Vektor semak lama
     *  DIHAPUS TOTAL (gundukan segitiga, rumpun poligon,
     *  dash salju, pemutihan salju sebadan pita). Pengganti
     *  vegetasi tepi danau bersih: tanggul tanah gelap
     *  bertepi lobus halus, dua baris semak tajuk membulat
     *  tumpang-tindih (belakang lebih terang, depan paling
     *  gelap), tudung salju lembut hanya di puncak tajuk,
     *  rumpun alang-alang di garis air bergoyang angin.
     *  Danau + riak di bawahnya. Tanpa saveLayer. */
    private void shorelineVeg424(Canvas c,int w,int h,long nowMs,
                                 float t,double elev,String season,
                                 float snowF){
        float[] mix=vegMix423();
        float aut=mix[3], spr=mix[1], win=mix[0];
        // palet semak: hijau-teal hidup; dingin biru-hijau
        // tua (BUKAN abu pucat), malam gelap terbaca semak
        int backTop=lowerShade413(lerpColor(lerpColor(lerpColor(
            0xFF3E8A5A,0xFF5E9A62,spr*0.4f),0xFFB06A3A,aut*0.55f),
            0xFF33566B,win*0.75f),0xFF14302A,t,elev,season);
        int backBot=lowerShade413(lerpColor(lerpColor(
            0xFF22603E,0xFF6E3A28,aut*0.55f),0xFF243F52,win*0.75f),
            0xFF0C201C,t,elev,season);
        int frontTop=lowerShade413(lerpColor(lerpColor(lerpColor(
            0xFF2A6B44,0xFF47854E,spr*0.35f),0xFF8A4630,aut*0.55f),
            0xFF2A4A5E,win*0.75f),0xFF0E2820,t,elev,season);
        int frontBot=lowerShade413(lerpColor(lerpColor(
            0xFF143C28,0xFF4E2C1E,aut*0.55f),0xFF1C3448,win*0.75f),
            0xFF071812,t,elev,season);
        int bankTop=lowerShade413(lerpColor(0xFF2C4A38,
            0xFF31485A,win*0.7f),0xFF0E1E1A,t,elev,season);
        int bankBot=lowerShade413(0xFF16281E,0xFF081410,t,elev,season);
        // tanggul: tepi atas lobus halus (quad), bukan gerigi
        lowerPath413.reset();
        lowerPath413.moveTo(-0.02f*w,h*0.966f);
        lowerPath413.lineTo(-0.02f*w,h*0.940f);
        float x=-0.02f; int i=0;
        while(x<1.02f&&i<40){
            float seg=0.070f+0.040f*(float)LiveLogic.hash01(42401,i);
            float y0=0.940f-0.004f*(float)LiveLogic.hash01(42402,i);
            float y1=0.940f-0.004f*(float)LiveLogic.hash01(42402,i+1);
            float ym=Math.min(y0,y1)-0.003f
                -0.002f*(float)LiveLogic.hash01(42403,i);
            lowerPath413.quadTo(w*(x+seg*0.5f),h*ym,w*(x+seg),h*y1);
            x+=seg; i++;
        }
        lowerPath413.lineTo(1.02f*w,h*0.966f);
        lowerPath413.close();
        p.setStyle(Paint.Style.FILL); p.setDither(true);
        gradCols3[0]=alpha(bankTop,255);
        gradCols3[1]=alpha(lerpColor(bankTop,bankBot,0.55f),255);
        gradCols3[2]=alpha(bankBot,255);
        p.setShader(new LinearGradient(0,h*0.928f,0,h*0.966f,
            gradCols3,GRAD_POS3,Shader.TileMode.CLAMP));
        c.drawPath(lowerPath413,p);
        p.setShader(null); p.setDither(false);
        // dua baris semak: GUNDUKAN LEBAR menyatu (koreksi
        // Wahyu "kaya pocong": elips lama lebih tinggi dari
        // lebar + tudung salju pucat di tengah terbaca sosok
        // putih tegak). Sekarang tiap semak jauh lebih lebar
        // dari tinggi, lobus-lobus mendatar tumpang-tindih
        // jadi pagar semak kontinu, dasar tenggelam di
        // tanggul, tekstur daun kecil hijau gelap/terang,
        // salju hanya bercak tipis di bibir atas lobus.
        float asp=(float)w/Math.max(1,h);
        for(int row=0;row<2;row++){
            int top=row==0?backTop:frontTop;
            int bot=row==0?backBot:frontBot;
            float baseY=row==0?0.952f:0.964f;
            float rBase=row==0?0.046f:0.038f;
            int n=row==0?11:13;
            for(int k=0;k<n;k++){
                float fx=-0.015f+1.03f*(k+(float)LiveLogic
                    .hash01(42410+row,k)*0.6f)/n;
                if(lowerTrailDist(fx,baseY)<0.065f)continue;
                float r=rBase*(0.80f+0.50f
                    *(float)LiveLogic.hash01(42420+row,k));
                float hh=r*1.18f*asp; // tinggi semak (fraksi h)
                // bayangan dasar menyatu tanggul
                p.setColor(alpha(bot,150));
                tmpRect.set(w*(fx-r*1.05f),h*(baseY-hh*0.22f),
                    w*(fx+r*1.05f),h*(baseY+hh*0.16f));
                c.drawOval(tmpRect,p);
                // badan: 5 lobus mendatar, puncak tak rata
                for(int q=0;q<5;q++){
                    float ox=(q-2)*r*0.40f
                        +((float)LiveLogic.hash01(42480+row,k*5+q)-0.5f)*r*0.14f;
                    float lift=0.45f+0.55f*(float)LiveLogic
                        .hash01(42481+row,k*5+q)
                        *(q==2?1.0f:0.72f);
                    float rx=r*(0.34f+0.13f*(float)LiveLogic
                        .hash01(42482+row,k*5+q));
                    float ry=rx*0.78f*asp;
                    float cy=baseY-hh*lift;
                    int col=lerpColor(top,bot,0.18f+0.42f*(1f-lift));
                    p.setColor(alpha(col,255));
                    tmpRect.set(w*(fx+ox-rx),h*(cy-ry),
                        w*(fx+ox+rx),h*(cy+ry));
                    c.drawOval(tmpRect,p);
                }
                // tekstur daun: rumpun kecil hijau, bukan pucat
                int lt=lerpColor(top,0xFF9CCB7E,0.38f);
                int dk=lerpColor(bot,0xFF06150E,0.35f);
                for(int q=0;q<8;q++){
                    float ox=((float)LiveLogic.hash01(42430+row,k*16+q)-0.5f)*r*1.75f;
                    float oy=-hh*(0.25f+0.75f*(float)LiveLogic
                        .hash01(42440+row,k*16+q));
                    float rr=w*r*(0.055f+0.06f
                        *(float)LiveLogic.hash01(42450+row,k*16+q));
                    p.setColor(alpha(q%3==0?dk:lt,q%3==0?78:72));
                    tmpRect.set(w*(fx+ox)-rr,h*(baseY+oy)-rr*0.55f,
                        w*(fx+ox)+rr,h*(baseY+oy)+rr*0.55f);
                    c.drawOval(tmpRect,p);
                }
                // salju: bercak tipis tak beraturan di bibir
                // atas dua lobus, bukan tudung oval di tengah
                if(snowF>0.03f){
                    p.setColor(alpha(0xFFDCE9F0,(int)(64*snowF)));
                    for(int q=0;q<2;q++){
                        float ox=(q==0?-0.42f:0.36f)*r
                            +((float)LiveLogic.hash01(42483+row,k*2+q)-0.5f)*r*0.2f;
                        float rx=r*(0.30f+0.12f*(float)LiveLogic
                            .hash01(42484+row,k*2+q));
                        float topY=baseY-hh*(0.92f+0.18f*(float)LiveLogic
                            .hash01(42485+row,k*2+q));
                        tmpRect.set(w*(fx+ox-rx),h*topY,
                            w*(fx+ox+rx),h*(topY+rx*0.20f*asp));
                        c.drawOval(tmpRect,p);
                    }
                }
            }
        }
        // v4.0.28 DESAIN ULANG danau: gradasi kedalaman tiga
        // lapis + pantulan gunung/apartemen/Namsan berupa
        // streak vertikal beriak angin (bukan cermin keras),
        // buih scallop lembut di garis air, daun teratai
        // musim panas + bunga kecil, keping es musim dingin
        // mengikuti akumulasi salju, riak memanjang mengikuti
        // angin. Tanpa lingkaran keras/genangan cermin.
        int lakeTop=lowerShade413(0xFF4E9AB8,0xFF1A3048,t,elev,season);
        int lakeMid=lowerShade413(0xFF2E7498,0xFF12263C,t,elev,season);
        int lakeBot=lowerShade413(0xFF1A4E72,0xFF0A1A2C,t,elev,season);
        if(snowF>0.03f){
            lakeTop=lerpColor(lakeTop,0xFFAFC8D4,0.30f*snowF);
            lakeMid=lerpColor(lakeMid,0xFF8FA8B8,0.22f*snowF);
        }
        p.setStyle(Paint.Style.FILL); p.setDither(true);
        gradCols3[0]=alpha(lakeTop,255);
        gradCols3[1]=alpha(lakeMid,255);
        gradCols3[2]=alpha(lakeBot,255);
        p.setShader(new LinearGradient(0,h*0.958f,0,h,gradCols3,
            GRAD_POS3,Shader.TileMode.CLAMP));
        lowerPath413.reset();
        lowerPath413.moveTo(0,h);
        lowerPath413.lineTo(0,h*0.960f);
        lowerPath413.quadTo(w*0.5f,h*0.955f,w,h*0.960f);
        lowerPath413.lineTo(w,h); lowerPath413.close();
        c.drawPath(lowerPath413,p);
        p.setShader(null); p.setDither(false);
        // bayangan semak + pantulan lereng hijau di tepi air
        p.setColor(alpha(frontBot,52));
        c.drawRect(0,h*0.959f,w,h*0.967f,p);
        drawWisp(c,w*0.34f,h*0.972f,w*0.72f,h*0.010f,
            lowerShade413(0xFF2E6B4E,0xFF0E2A22,t,elev,season),42);
        // streak pantulan: apartemen (kiri-tengah), menara
        // kecil merah, Namsan teal + jendela hangat malam
        float rip=0.5f+windFactor();
        for(int k=0;k<46;k++){
            float fx=(float)LiveLogic.hash01(42871,k);
            float fy=0.964f+0.030f*(float)LiveLogic.hash01(42872,k);
            float len=0.010f+0.026f*(float)LiveLogic.hash01(42873,k);
            float wob=(float)Math.sin(nowMs/1300.0+k*1.9)
                *0.004f*rip;
            int col=0xFFD8EEF6; int a=(int)(24+46*t);
            if(fx>0.66f&&fx<0.72f){col=0xFFE0532F;a=44;}
            else if(fx>=0.72f){col=t<0.35f?0xFFFFC978:0xFF3FB6CC;
                a=t<0.35f?58:44;}
            else if(fx<0.62f&&t<0.35f&&(k%3==0)){col=0xFFFFD98A;a=46;}
            superLine(c,w*(fx+wob),h*fy,w*(fx+wob+len),h*fy,col,a,
                Math.max(0.9f,h*0.0017f));
        }
        // buih scallop lembut garis air (elips pipih alpha
        // rendah, bukan riak lingkaran keras)
        for(int k=0;k<18;k++){
            float fx=0.02f+0.96f*k/17f
                +0.012f*(float)Math.sin(nowMs/2100.0+k*2.2);
            if(lowerTrailDist(fx,0.960f)<0.055f)continue;
            float r=w*(0.012f+0.010f
                *(float)LiveLogic.hash01(42874,k));
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFEAF6FA,(int)(34+30*t)));
            tmpRect.set(w*fx-r,h*0.9595f,w*fx+r,h*0.9625f);
            c.drawOval(tmpRect,p);
        }
        // daun teratai musim panas (fenologi panas) + bunga
        float[] mixL=vegMix423();
        if(mixL[2]>0.25f&&snowF<0.05f){
            int pad=lowerShade413(0xFF2E7A4E,0xFF14382C,t,elev,season);
            int padLt=lowerShade413(0xFF4E9A62,0xFF1E4636,t,elev,season);
            for(int k=0;k<9;k++){
                float fx=0.06f+0.88f*(float)LiveLogic.hash01(42875,k);
                if(lowerTrailDist(fx,0.975f)<0.07f)continue;
                float fy=0.970f+0.022f*(float)LiveLogic.hash01(42876,k);
                float r=w*(0.014f+0.012f
                    *(float)LiveLogic.hash01(42877,k));
                float bob=(float)Math.sin(nowMs/2400.0+k*1.7)
                    *h*0.0008f;
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(pad,(int)(235*mixL[2])));
                tmpRect.set(w*fx-r,h*fy-r*0.30f+bob,w*fx+r,
                    h*fy+r*0.30f+bob);
                c.drawOval(tmpRect,p);
                p.setColor(alpha(padLt,(int)(170*mixL[2])));
                tmpRect.set(w*fx-r*0.7f,h*fy-r*0.26f+bob,
                    w*fx+r*0.25f,h*fy+r*0.05f+bob);
                c.drawOval(tmpRect,p);
                if(k%3==0){ // bunga teratai merah muda kecil
                    p.setColor(alpha(0xFFF2AECB,
                        (int)(240*mixL[2])));
                    c.drawCircle(w*fx,h*fy-r*0.34f+bob,
                        Math.max(1.6f,w*0.0042f),p);
                    p.setColor(alpha(0xFFFFE9A8,
                        (int)(240*mixL[2])));
                    c.drawCircle(w*fx,h*fy-r*0.34f+bob,
                        Math.max(0.9f,w*0.0020f),p);
                }
            }
        }
        // keping es musim dingin mengikuti akumulasi
        if(snowF>0.08f){
            for(int k=0;k<10;k++){
                float fx=(float)LiveLogic.hash01(42878,k);
                float fy=0.966f+0.026f*(float)LiveLogic.hash01(42879,k);
                float r=w*(0.030f+0.045f
                    *(float)LiveLogic.hash01(42880,k));
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(0xFFDCE9F0,(int)(54*snowF)));
                tmpRect.set(w*fx-r,h*fy-r*0.16f,w*fx+r,
                    h*fy+r*0.16f);
                c.drawOval(tmpRect,p);
                p.setColor(alpha(0xFFF4FAFF,(int)(64*snowF)));
                tmpRect.set(w*fx-r*0.7f,h*fy-r*0.13f,
                    w*fx+r*0.3f,h*fy+r*0.02f);
                c.drawOval(tmpRect,p);
            }
        }
        // alang-alang garis air: rumpun bilah melengkung
        // bergoyang angin + kepala biji kecil
        int reed=lowerShade413(lerpColor(lerpColor(0xFF5E9A52,
            0xFFC9A44E,aut*0.8f),0xFF6E8296,win*0.7f),
            0xFF1C3028,t,elev,season);
        float sway=windFactor();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        for(int k=0;k<14;k++){
            float fx=0.015f+0.97f*(float)LiveLogic.hash01(42470,k);
            if(lowerTrailDist(fx,0.958f)<0.065f)continue;
            int blades=3+(int)(LiveLogic.hash01(42471,k)*2);
            for(int b=0;b<blades;b++){
                float bx=fx+(b-blades/2f)*0.0035f;
                float bh=0.013f+0.009f
                    *(float)LiveLogic.hash01(42472,k*7+b);
                float tip=(float)Math.sin(nowMs/1100.0+k*1.3+b)
                    *0.004f*(0.3f+sway)
                    +(float)(LiveLogic.hash01(42473,k*7+b)-0.5f)*0.006f;
                p.setStrokeWidth(Math.max(0.9f,w*0.0016f));
                p.setColor(alpha(reed,140));
                lowerPath413.reset();
                lowerPath413.moveTo(w*bx,h*0.962f);
                lowerPath413.quadTo(w*(bx+tip*0.3f),h*(0.962f-bh*0.6f),
                    w*(bx+tip),h*(0.962f-bh));
                c.drawPath(lowerPath413,p);
                if(b%3==0){ // kepala biji
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(alpha(lerpColor(reed,0xFF8A6A3A,0.6f),200));
                    float rr=w*0.0022f;
                    tmpRect.set(w*(bx+tip)-rr,h*(0.962f-bh)-rr*2.2f,
                        w*(bx+tip)+rr,h*(0.962f-bh)+rr*0.6f);
                    c.drawOval(tmpRect,p);
                    p.setStyle(Paint.Style.STROKE);
                }
            }
        }
        p.setStyle(Paint.Style.FILL);
    }
    /** LowerPierAndTrailLayer: dermaga+jln S satu ribbon
     *  kontinu dari kurva induk; tiang utama sisi kanan
     *  dermaga (pasak kecil), tiang jalur seragam terikat
     *  kurva. Mode kalender anti-tabrakan (LiveLogic.
     *  lowerPierMode): 1 nasional=bendera SEMUA tiang
     *  barisan dermaga-jalan-gerbang, 2 tradisional=
     *  lampion semua tiang, 0 biasa=lampu+lampion semua
     *  tiang. Pagar rel kontinu tepi depan menyatu.
     *  Tanpa saveLayer;
     *  save/restore berpasangan; geometri cache/resolusi.
     *  v4.0.23 bagian STATIS (dek/pagar/tiang pancang/
     *  socket/dudukan, +-1.630 draw call) di-cache bitmap
     *  per resolusi+kunci keadaan terkuantisasi halus;
     *  per frame tinggal riak kaki tiang + 1 drawBitmap +
     *  elemen dinamis (bendera/lampion/lampu/tiang). */
    private void lowerPierAndTrailLayer(Canvas c,int w,int h,
            long nowMs,float t,double elev,String season,
            float snowF,int weatherCode){
        lowerGeom(w,h);
        int save=c.save();
        try{
        // mode kalender: satu event aktif, anti-tabrakan
        String active=activeHolidayId(); String winName=active;
        float eventF=active!=null?1f:0f;
        if(active==null&&simEventOverride==null&&sceneCalCache!=null){
            int y=sceneCalCache.get(Calendar.YEAR);
            int mo=sceneCalCache.get(Calendar.MONTH)+1;
            int d=sceneCalCache.get(Calendar.DAY_OF_MONTH);
            winName=LiveLogic.sceneEventWindowName("KR",y,mo,d);
            eventF=LiveLogic.sceneEventCrossfade("KR",y,mo,d);
        }
        int mode=eventF>0.02f?LiveLogic.lowerPierMode(winName):0;
        boolean lanternGateOff=!LiveLogic.lanternAllowed(
            mode==2?winName:"Seollal",weatherCode,
            smoothFogF,smoothRainF,smoothStormF);
        if(mode==2&&lanternGateOff)mode=0;
        float lampF=Math.max(duskF(elev,0.14,0.26),frameLampBoost);
        int pole=lowerShade413(0xFF3A4046,0xFF161A20,t,elev,season);
        // riak berdenyut kaki tiang pancang = DINAMIS, digambar
        // SEBELUM cache statis supaya dek/sisi ribbon di cache
        // tetap menutupi riak persis urutan lama (riak dulu
        // sesudah tiang pancang, sebelum sisi/dek).
        for(int i=4;i<lowerMainIdx+8;i+=13){
            for(int sd=-1;sd<=1;sd+=2){
                float px=lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*0.78f*sd;
                float py=lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*0.78f*sd;
                float bot=py+lowerDepth[i]+h*0.026f;
                float ph=0.5f+0.5f*(float)Math.sin(nowMs/1400.0+i*0.7+sd);
                drawWisp(c,px,bot-h*0.004f,w*0.07f*(0.85f+0.3f*ph),
                    h*0.0038f,0xFFD8EEF6,(int)((26+44*t)*(0.6f+0.4f*ph)));
            }
        }
        lowerStatic423(c,w,h,t,elev,season,snowF);
        // BARISAN TIANG sepanjang dermaga-jalan-gerbang.
        // Mode anti-tabrakan: 1 nasional=bendera di SEMUA
        // tiang, 2 tradisional=lampion kotak di semua tiang,
        // 0 biasa=tiang lampu + lampion di semua tiang.
        // Socket/dudukan sudah di cache statis; tiang+lengan
        // tetap dinamis supaya urutan tumpuk bendera (tiang di
        // depan kain) dan pendar lampu tidak berubah.
        float wind=(float)LiveLogic.flagWindFactor(windKmh()
            +Math.max(0,Weather.windGust(ctx)-windKmh())*0.35);
        float flagDir=windEast()>=0?1f:-1f;
        for(int j=0;j<lowerPoleIdx.length;j++){
            int i=lowerPoleIdx[j];
            boolean main=Math.abs(i-lowerMainIdx)<=2;
            // tiang sebelah kiri SEMUA di-anchor di pagar
            // dermaga: pangkal persis tiang pagar tepi depan
            // (offset sama 0,90), socket menempel pos pagar
            float x=lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*0.90f;
            float y=lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*0.90f;
            float sc=Math.max(0.42f,Math.min(1.35f,
                lowerHalf[i]/(w*0.032f)));
            if(mode==1){
                float ph=main?h*0.098f:h*0.060f*sc;
                float fw=main?w*0.108f:w*0.056f*sc;
                float fh=fw*0.667f;
                float fy=y-ph+(LiveLogic.flagHalfMast(winName)
                    ?ph*0.34f:h*0.003f);
                lowerFlag(c,x,fy,fw,fh,flagDir,wind,nowMs,
                    eventF,lampF,j);
                superLine(c,x,y,x,y-ph,0xFFD8DEE4,255,
                    Math.max(1.6f,w*0.0042f*(main?1f:sc)));
                superLine(c,x-w*0.004f*sc,y-ph+h*0.004f,
                    x-w*0.004f*sc,y-h*0.010f,0xFF9AA6B2,150,
                    Math.max(0.8f,w*0.0014f));
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(0xFFF2B740,255));
                c.drawCircle(x,y-ph-w*0.002f,
                    w*0.0045f*(main?1f:sc),p);
            }else if(mode==2){
                float ph=main?h*0.080f:h*0.056f*sc;
                superLine(c,x,y,x,y-ph,pole,255,
                    Math.max(2f,w*0.005f*(main?1f:sc)));
                float arm=w*0.038f*sc;
                superLine(c,x,y-ph,x+arm,y-ph,pole,255,
                    Math.max(1.6f,w*0.0036f*sc));
                lowerLantern(c,w,h,x+arm,y-ph,main?1.9f:1.15f*sc,
                    nowMs,eventF,lampF,winName,pole);
            }else{
                float ph=main?h*0.072f:h*0.052f*sc;
                lowerLamp(c,w,h,x,y,ph,main?1.55f:sc,lampF,
                    nowMs,j,pole);
                // pantulan lampu dermaga di air (menyatu danau)
                if(lampF>0.03f&&j<5)
                    drawWisp(c,x,h*0.978f,w*0.045f*sc,h*0.006f,
                        0xFFFFD98A,(int)(34*lampF));
                // lampion kecil menempel lengan tiang yang sama;
                // v4.0.22 audit: cuaca ekstrem gerbang lampion
                // berlaku juga mode biasa (dulu tetap menyala).
                if(!lanternGateOff
                        &&!LiveLogic.newYearLanternSuppressed436(
                            winName)){
                    float arm=w*0.030f*sc;
                    float ay=y-ph*0.80f;
                    superLine(c,x,ay,x+arm,ay,pole,235,
                        Math.max(1.2f,w*0.0028f*sc));
                    lowerLantern(c,w,h,x+arm,ay,0.72f*sc,nowMs,1f,
                        lampF,"Seollal",pole);
                }
            }
        }
        }finally{c.restoreToCount(save);}
    }
    /** Kunci cache statis LowerPier: HANYA keadaan yang benar-
     *  benar mengubah gambar statis, terkuantisasi halus
     *  supaya transisi siang-malam/kabut/basah/salju tidak
     *  membangun ulang tiap frame (t 1/32, siluet senja 1/24,
     *  kabut/basah 1/12, salju 1/16; selisih warna per langkah
     *  <=+-4/255). Mode bendera/lampion/lampu, angin, jam, dan
     *  musim selain winter TIDAK mengubah bagian statis,
     *  jadi tidak ikut kunci. Resolusi dijaga ukuran bitmap. */
    static long lowerCacheKey423(float t,float sil,float fog,
            float wet,float snow,boolean winter){
        long k=Math.round(clamp01(t)*32f);
        k=k*25+Math.round(clamp01(sil)*24f);
        k=k*13+Math.round(clamp01(fog)*12f);
        k=k*13+Math.round(clamp01(wet)*12f);
        k=k*17+Math.round(clamp01(snow)*16f);
        return k*2+(winter?1:0);
    }
    private static float lowerBucket423(float v,int steps){
        return Math.round(clamp01(v)*steps)/(float)steps;
    }
    /** Gambar bagian statis LowerPier lewat cache bitmap
     *  strip bawah (y0=0,76h..h, selebar surface). Gagal
     *  alokasi (OOM) = gambar langsung cara lama dan jangan
     *  coba alokasi lagi di ukuran yang sama sampai trim/
     *  release/ukuran berubah; bitmap recycled tidak pernah
     *  digambar. Tanpa saveLayer. */
    private void lowerStatic423(Canvas c,int w,int h,float t,
            double elev,String season,float snowF){
        float wet=clamp01(Math.max(frameWet404,smoothRainF*0.8f));
        float sil=(float)LiveLogic.namsanSilhouette409(elev);
        float fog=Math.max(0f,Math.min(1f,smoothFogF));
        boolean winter="winter".equals(season);
        // gambar dengan nilai terkuantisasi yang sama dengan
        // kunci: isi cache deterministik per bucket
        float tQ=lowerBucket423(t,32), silQ=lowerBucket423(sil,24);
        float fogQ=lowerBucket423(fog,12), wetQ=lowerBucket423(wet,12);
        float snowQ=lowerBucket423(snowF,16);
        long key=lowerCacheKey423(t,sil,fog,wet,snowF,winter);
        int y0=(int)(h*0.76f), ch=h-y0;
        if(w<=0||ch<=0){
            lowerStaticDraw423(c,w,h,tQ,silQ,fogQ,wetQ,snowQ,winter);
            return;
        }
        // dimensi surface ikut dijaga eksplisit: h berubah
        // bisa menghasilkan tinggi strip ch yang sama
        if(lowerCache423!=null&&(lowerCache423.isRecycled()
                ||lowerCacheW423!=w||lowerCacheH423!=h
                ||lowerCache423.getWidth()!=w
                ||lowerCache423.getHeight()!=ch)){
            if(!lowerCache423.isRecycled())lowerCache423.recycle();
            lowerCache423=null; lowerCacheKey423=Long.MIN_VALUE;
            lowerCacheW423=0; lowerCacheH423=0;
        }
        if(lowerCache423==null){
            if(lowerCacheFailW423==w&&lowerCacheFailH423==h){
                lowerStaticDraw423(c,w,h,tQ,silQ,fogQ,wetQ,snowQ,winter);
                return;
            }
            try{ lowerCache423=Bitmap.createBitmap(w,ch,
                    Bitmap.Config.ARGB_8888); }
            catch(Throwable oom){
                lowerCache423=null;
                lowerCacheFailW423=w; lowerCacheFailH423=h;
                lowerStaticDraw423(c,w,h,tQ,silQ,fogQ,wetQ,snowQ,winter);
                return;
            }
            lowerCacheFailW423=0; lowerCacheFailH423=0;
            lowerCacheKey423=Long.MIN_VALUE;
            lowerCacheW423=w; lowerCacheH423=h;
        }
        if(key!=lowerCacheKey423){
            lowerCacheKey423=key;
            lowerCache423.eraseColor(0);
            Canvas cc=new Canvas(lowerCache423);
            cc.translate(0,-y0);
            lowerStaticDraw423(cc,w,h,tQ,silQ,fogQ,wetQ,snowQ,winter);
        }
        p.setStyle(Paint.Style.FILL); p.setAlpha(255);
        p.setShader(null); p.setColorFilter(null);
        p.setMaskFilter(null); p.setDither(false);
        c.drawBitmap(lowerCache423,0,y0,p);
    }
    /** v4.0.27 DESAIN ULANG dermaga dari nol: lebar dek
     *  setempat = lebar kurva induk + platform pandang
     *  melebar halus di sekitar tiang utama (gaussian),
     *  jadi dermaga punya ujung platform sungguhan, bukan
     *  pita rata. Dipakai dek/pagar/socket/anchor tiang/
     *  riak supaya semua sepakat satu geometri. */
    private float lowerDeckHalf427(int i){
        float d=(i-lowerMainIdx)/15f;
        return lowerHalf[i]*(1f+0.62f*(float)Math.exp(-d*d));
    }
    /** Isi statis LowerPier desain ulang v4.0.27 (urutan sama):
     *  tiang pancang, sisi ribbon, dek papan+salju, sambungan/
     *  alur/tepi, pagar baluster+rel+tiang pagar, socket/
     *  dudukan semua tiang barisan. Riak/bendera/lampion/
     *  lampu/tiang TIDAK di sini (dinamis per frame). */
    private void lowerStaticDraw423(Canvas c,int w,int h,float t,
            float sil,float fog,float wet,float snowF,boolean winter){
        // v4.0.27 DESAIN ULANG dermaga dari nol (Wahyu: coba
        // buatin; saran Muse dermaga paling terasa tempelan).
        // Pita cokelat rata lama DIBUANG. Sekarang: dek papan
        // individual bernada beda + balok tepi + fascia
        // berbaut, platform pandang melebar di tiang utama
        // dengan bangku menghadap danau + bollard + pelampung
        // cincin, tiang pancang berpasangan dengan bracing X
        // + balok wale + pita basah garis air, pantulan/bayang
        // di air, abutment batu+rumput di sambungan pantai,
        // pagar dua sisi di porsi dermaga (satu sisi di jalur
        // S), batu tepi + fringe rumput menyatu vegetasi di
        // jalur. Kurva induk/13 tiang/mode kalender/anchor
        // pagar TIDAK berubah. Tanpa saveLayer.
        float dim=flagDim383; flagDim383=1f;
        try{
        int deck=lowerShadeSil423(0xFF9A7350,0xFF463322,t,sil,fog,winter);
        int deckLt=lowerShadeSil423(0xFFB98F62,0xFF5A4230,t,sil,fog,winter);
        int deckDk=lowerShadeSil423(0xFF75522F,0xFF33241A,t,sil,fog,winter);
        int side=lowerShadeSil423(0xFF5E4028,0xFF2A1E14,t,sil,fog,winter);
        int pile=lowerShadeSil423(0xFF6E4E33,0xFF33261C,t,sil,fog,winter);
        int pileLt=lowerShadeSil423(0xFF8F6A45,0xFF463322,t,sil,fog,winter);
        int fence=lowerShadeSil423(0xFF6E4A2E,0xFF2E2118,t,sil,fog,winter);
        int fenceLt=lowerShadeSil423(0xFF9A6C42,0xFF463322,t,sil,fog,winter);
        int stone=lowerShadeSil423(0xFF8A9296,0xFF3A4248,t,sil,fog,winter);
        int stoneDk=lowerShadeSil423(0xFF5E686E,0xFF2A3036,t,sil,fog,winter);
        int grass=lowerShadeSil423(winter?0xFF4E7A6A:0xFF4E8A52,
            0xFF1E3628,t,sil,fog,winter);
        if(sil>0.02f){deck=lerpColor(deck,0xFFB87A52,0.35f*sil);
            deckLt=lerpColor(deckLt,0xFFD89A68,0.35f*sil);}
        if(wet>0.03f)deck=lerpColor(deck,0xFF6E4E34,wet*0.4f);
        int pierEnd=Math.min(LOWER_N-2,lowerMainIdx+24);
        float waterY=h*0.960f;
        // 1) bayang kontak jalur di lereng + pantulan dermaga
        //    di air (lapis alpha menurun, tanpa tepi keras)
        for(int i=pierEnd;i<LOWER_N-1;i++){
            float fx0=lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i);
            float fy0=lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i);
            float fx1=lowerCx[i+1]+lowerNx[i+1]*lowerDeckHalf427(i+1);
            float fy1=lowerCy[i+1]+lowerNy[i+1]*lowerDeckHalf427(i+1);
            polyQuad423(c,fx0,fy0,fx1,fy1,fx1+w*0.006f,fy1+h*0.007f,
                fx0+w*0.006f,fy0+h*0.007f,0xFF0A1810,64);
        }
        for(int lay=0;lay<3;lay++){
            float ext=h*(0.010f+0.012f*lay);
            for(int i=0;i<pierEnd;i++){
                float fx0=lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i);
                float fy0=Math.max(lowerCy[i]
                    +lowerNy[i]*lowerDeckHalf427(i),waterY-h*0.004f);
                float fx1=lowerCx[i+1]+lowerNx[i+1]*lowerDeckHalf427(i+1);
                float fy1=Math.max(lowerCy[i+1]
                    +lowerNy[i+1]*lowerDeckHalf427(i+1),waterY-h*0.004f);
                polyQuad423(c,fx0,fy0+ext*0.4f,fx1,fy1+ext*0.4f,
                    fx1,fy1+ext,fx0,fy0+ext,0xFF10222E,30-lay*8);
            }
        }
        // 2) abutment batu + batu pantai di sambungan
        //    dermaga->jalur dan pangkal dermaga (menyatu tepi)
        for(int k=0;k<9;k++){
            int i=pierEnd-6+k*2;
            float fx=lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*1.02f;
            float fy=lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*1.02f;
            float r=w*(0.012f+0.010f*(float)LiveLogic.hash01(42711,k));
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(k%2==0?stone:stoneDk,255));
            tmpRect.set(fx-r,fy-r*0.42f,fx+r,fy+r*0.42f);
            c.drawOval(tmpRect,p);
            p.setColor(alpha(0xFFF2F6F8,70));
            tmpRect.set(fx-r*0.7f,fy-r*0.42f,fx+r*0.2f,fy-r*0.05f);
            c.drawOval(tmpRect,p);
        }
        // 3) tiang pancang berpasangan + wale + bracing X +
        //    pita basah garis air + streak pantulan
        float prevFx=0,prevFy=0,prevBot=0; boolean havePrev=false;
        for(int i=4;i<=pierEnd;i+=11){
            float pw=w*(0.017f-0.009f*i/(float)LOWER_N);
            for(int sd=-1;sd<=1;sd+=2){
                float px=lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*0.78f*sd;
                float py=lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*0.78f*sd;
                float top=py-h*0.006f,bot=py+lowerDepth[i]+h*0.030f;
                superLine(c,px,top,px,bot,pile,255,pw);
                superLine(c,px-pw*0.22f,top+h*0.004f,px-pw*0.22f,bot,
                    pileLt,150,Math.max(1f,pw*0.3f));
                // pita basah/alga di garis air
                if(bot>waterY)
                    superLine(c,px,Math.max(top,waterY-h*0.003f),px,bot,
                        0xFF2E4A3E,170,pw*0.92f);
                p.setStyle(Paint.Style.FILL);p.setColor(alpha(pileLt,255));
                c.drawCircle(px,top,pw*0.52f,p);
                if(snowF>0.03f){p.setColor(alpha(0xFFE8F0F4,
                    (int)(170*snowF)));c.drawCircle(px,top-h*0.0015f,pw*0.46f,p);}
                if(sd>0){ // streak pantulan tiang depan di air
                    superLine(c,px,waterY,px,Math.min(h,bot+h*0.012f),
                        0xFF9FC4D4,52,Math.max(1f,pw*0.55f));
                    if(havePrev){ // bracing X antar tiang depan
                        superLine(c,prevFx,prevFy,px,bot,pile,220,
                            Math.max(1.2f,pw*0.42f));
                        superLine(c,prevFx,prevBot,px,top+h*0.010f,
                            pile,220,Math.max(1.2f,pw*0.42f));
                    }
                    prevFx=px; prevFy=top+h*0.010f; prevBot=bot;
                    havePrev=true;
                }
            }
        }
        // balok wale memanjang pengikat kepala tiang depan
        for(int i=2;i<pierEnd;i++){
            float fx0=lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*0.78f;
            float fy0=lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*0.78f
                +lowerDepth[i]*0.55f;
            float fx1=lowerCx[i+1]+lowerNx[i+1]*lowerDeckHalf427(i+1)*0.78f;
            float fy1=lowerCy[i+1]+lowerNy[i+1]*lowerDeckHalf427(i+1)*0.78f
                +lowerDepth[i+1]*0.55f;
            superLine(c,fx0,fy0,fx1,fy1,side,255,
                Math.max(1.4f,w*0.005f));
        }
        // 4) fascia muka dek kontinu + sambungan papan vertikal
        //    + baut berderet
        for(int i=0;i<LOWER_N-1;i++){
            float fx0=lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i);
            float fy0=lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i);
            float fx1=lowerCx[i+1]+lowerNx[i+1]*lowerDeckHalf427(i+1);
            float fy1=lowerCy[i+1]+lowerNy[i+1]*lowerDeckHalf427(i+1);
            polyQuad423(c,fx0,fy0,fx1,fy1,
                fx1,fy1+lowerDepth[i+1],fx0,fy0+lowerDepth[i],
                i<pierEnd?side:stoneDk,255); // v4.0.28 jalur: penahan batu
        }
        for(int i=3;i<LOWER_N-2;i+=4){
            float fx=lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i);
            float fy=lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i);
            superLine(c,fx,fy,fx,fy+lowerDepth[i],deckDk,150,
                Math.max(0.8f,w*0.0018f));
        }
        p.setStyle(Paint.Style.FILL);
        for(int i=6;i<LOWER_N-2;i+=8){
            float fx=lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i);
            float fy=lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)
                +lowerDepth[i]*0.5f;
            p.setColor(alpha(0xFF2E2620,220));
            c.drawCircle(fx,fy,Math.max(0.9f,w*0.0016f),p);
        }
        // 5) dek papan individual: nada tiap papan beda (hash
        //    deterministik), celah gelap, jalur tengah aus
        //    lebih terang, stringer memanjang, balok tepi
        // v4.0.28 DESAIN ULANG jalan setapak: porsi jalur S
        // bukan lagi papan kayu sewarna dermaga, melainkan
        // lempeng granit besar berselang di atas tanah/rumput
        // (celah rumput antar lempeng, nada batu beda tiap
        // lempeng, tepi curb batu, basah menggelap, salju di
        // celah). Dermaga tetap dek papan v4.0.27. Kurva/
        // pagar/anchor 13 tiang tidak berubah.
        int soil=lowerShadeSil423(0xFF5E6B4A,0xFF243028,t,sil,fog,winter);
        int slabA=lowerShadeSil423(0xFFBDB6A4,0xFF505A66,t,sil,fog,winter);
        int slabB=lowerShadeSil423(0xFF8E8A7C,0xFF38414A,t,sil,fog,winter);
        if(wet>0.03f){slabA=lerpColor(slabA,0xFF5E6660,wet*0.45f);
            slabB=lerpColor(slabB,0xFF4A524E,wet*0.45f);}
        for(int i=pierEnd;i<LOWER_N-2;i+=2){
            float bx0=lowerCx[i]-lowerNx[i]*lowerDeckHalf427(i);
            float by0=lowerCy[i]-lowerNy[i]*lowerDeckHalf427(i);
            float bx1=lowerCx[i+2]-lowerNx[i+2]*lowerDeckHalf427(i+2);
            float by1=lowerCy[i+2]-lowerNy[i+2]*lowerDeckHalf427(i+2);
            float fx0=lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i);
            float fy0=lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i);
            float fx1=lowerCx[i+2]+lowerNx[i+2]*lowerDeckHalf427(i+2);
            float fy1=lowerCy[i+2]+lowerNy[i+2]*lowerDeckHalf427(i+2);
            polyQuad423(c,bx0,by0,bx1,by1,fx1,fy1,fx0,fy0,soil,255);
            float hv=(float)LiveLogic.hash01(42801,i/2);
            float inset=0.10f+0.06f*hv; // celah rumput antar lempeng
            float off=((i/2)%2==0?-1f:1f)*0.05f; // selang lempeng
            polyQuad423(c,
                lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*(-1f+inset+off),
                lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*(-1f+inset+off),
                lowerCx[i+2]+lowerNx[i+2]*lowerDeckHalf427(i+2)*(-1f+inset+off),
                lowerCy[i+2]+lowerNy[i+2]*lowerDeckHalf427(i+2)*(-1f+inset+off),
                lowerCx[i+2]+lowerNx[i+2]*lowerDeckHalf427(i+2)*(1f-inset+off),
                lowerCy[i+2]+lowerNy[i+2]*lowerDeckHalf427(i+2)*(1f-inset+off),
                lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*(1f-inset+off),
                lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*(1f-inset+off),
                hv<0.5f?slabA:slabB,255);
            // sorot tengah lempeng aus + bintik batu
            polyQuad423(c,
                lowerCx[i]-lowerNx[i]*lowerDeckHalf427(i)*0.30f,
                lowerCy[i]-lowerNy[i]*lowerDeckHalf427(i)*0.30f,
                lowerCx[i+2]-lowerNx[i+2]*lowerDeckHalf427(i+2)*0.30f,
                lowerCy[i+2]-lowerNy[i+2]*lowerDeckHalf427(i+2)*0.30f,
                lowerCx[i+2]+lowerNx[i+2]*lowerDeckHalf427(i+2)*0.30f,
                lowerCy[i+2]+lowerNy[i+2]*lowerDeckHalf427(i+2)*0.30f,
                lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*0.30f,
                lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*0.30f,
                slabA,46);
            if(snowF>0.03f)polyQuad423(c,bx0,by0,bx1,by1,fx1,fy1,
                fx0,fy0,0xFFE8F0F4,(int)(52*snowF));
        }
        for(int i=0;i<pierEnd;i+=2){
            float hv=(float)LiveLogic.hash01(42701,i/2);
            int col=hv<0.33f?lerpColor(deck,deckDk,0.45f)
                :hv<0.72f?deck:lerpColor(deck,deckLt,0.55f);
            float bx0=lowerCx[i]-lowerNx[i]*lowerDeckHalf427(i);
            float by0=lowerCy[i]-lowerNy[i]*lowerDeckHalf427(i);
            float bx1=lowerCx[i+2]-lowerNx[i+2]*lowerDeckHalf427(i+2);
            float by1=lowerCy[i+2]-lowerNy[i+2]*lowerDeckHalf427(i+2);
            float fx0=lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i);
            float fy0=lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i);
            float fx1=lowerCx[i+2]+lowerNx[i+2]*lowerDeckHalf427(i+2);
            float fy1=lowerCy[i+2]+lowerNy[i+2]*lowerDeckHalf427(i+2);
            polyQuad423(c,bx0,by0,bx1,by1,fx1,fy1,fx0,fy0,col,255);
            // jalur tengah aus kena cahaya
            polyQuad423(c,
                lowerCx[i]-lowerNx[i]*lowerDeckHalf427(i)*0.34f,
                lowerCy[i]-lowerNy[i]*lowerDeckHalf427(i)*0.34f,
                lowerCx[i+2]-lowerNx[i+2]*lowerDeckHalf427(i+2)*0.34f,
                lowerCy[i+2]-lowerNy[i+2]*lowerDeckHalf427(i+2)*0.34f,
                lowerCx[i+2]+lowerNx[i+2]*lowerDeckHalf427(i+2)*0.34f,
                lowerCy[i+2]+lowerNy[i+2]*lowerDeckHalf427(i+2)*0.34f,
                lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*0.34f,
                lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*0.34f,
                deckLt,52);
            if(snowF>0.03f)polyQuad423(c,
                lowerCx[i]-lowerNx[i]*lowerDeckHalf427(i)*0.7f,
                lowerCy[i]-lowerNy[i]*lowerDeckHalf427(i)*0.7f,
                lowerCx[i+2]-lowerNx[i+2]*lowerDeckHalf427(i+2)*0.7f,
                lowerCy[i+2]-lowerNy[i+2]*lowerDeckHalf427(i+2)*0.7f,
                lowerCx[i+2]+lowerNx[i+2]*lowerDeckHalf427(i+2)*0.7f,
                lowerCy[i+2]+lowerNy[i+2]*lowerDeckHalf427(i+2)*0.7f,
                lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*0.7f,
                lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*0.7f,
                0xFFE8F0F4,(int)(66*snowF));
        }
        for(int i=2;i<pierEnd;i+=2){ // celah antar papan dermaga
            superLine(c,lowerCx[i]-lowerNx[i]*lowerDeckHalf427(i),
                lowerCy[i]-lowerNy[i]*lowerDeckHalf427(i),
                lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i),
                lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i),deckDk,170,
                Math.max(0.8f,w*0.0022f));
        }
        for(int oi=0;oi<2;oi++){float o=oi==0?-0.62f:0.62f;
            for(int i=0;i<pierEnd;i++)
                superLine(c,lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*o,
                    lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*o,
                    lowerCx[i+1]+lowerNx[i+1]*lowerDeckHalf427(i+1)*o,
                    lowerCy[i+1]+lowerNy[i+1]*lowerDeckHalf427(i+1)*o,
                    deckDk,72,Math.max(0.7f,w*0.0013f));
        }
        for(int sd=-1;sd<=1;sd+=2) // balok tepi kena cahaya
            for(int i=0;i<LOWER_N-1;i++)
                superLine(c,lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*sd,
                    lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*sd,
                    lowerCx[i+1]+lowerNx[i+1]*lowerDeckHalf427(i+1)*sd,
                    lowerCy[i+1]+lowerNy[i+1]*lowerDeckHalf427(i+1)*sd,
                    i>=pierEnd?stone:(sd<0?deckLt
                        :(sil>0.02f?0xFFFFB878:deckLt)), // curb batu jalur
                    sd<0?175:(sil>0.02f?(int)(165*sil):150),
                    Math.max(1.1f,w*0.0030f));
        // 6) batu tepi + fringe rumput jalur S menyatu vegetasi
        for(int i=pierEnd;i<LOWER_N-3;i+=3){
            for(int sd=-1;sd<=1;sd+=2){
                float ex=lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*1.04f*sd;
                float ey=lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*1.04f*sd;
                float hv=(float)LiveLogic.hash01(42721,i*2+sd+1);
                if(i%6==0){
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(alpha(hv<0.5f?stone:stoneDk,235));
                    float r=w*(0.005f+0.004f*hv);
                    tmpRect.set(ex-r,ey-r*0.4f,ex+r,ey+r*0.4f);
                    c.drawOval(tmpRect,p);
                }
                for(int b=-1;b<=1;b++)
                    superLine(c,ex,ey,ex+b*w*0.003f,
                        ey-h*(0.006f+0.005f*hv),grass,190,
                        Math.max(0.8f,w*0.0015f));
            }
        }
        // 7) pagar: depan kontinu dermaga->gerbang (disetujui
        //    Wahyu), belakang HANYA porsi dermaga (dermaga
        //    sungguhan berpagar dua sisi, jalur satu sisi)
        for(int sideI=0;sideI<2;sideI++){
            float sd=sideI==0?1f:-1f;
            int iEnd=sideI==0?LOWER_N-2:pierEnd;
            for(int i=2;i<iEnd;i+=4){
                float fx=lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*0.90f*sd;
                float fy=lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*0.90f*sd;
                float fh=Math.max(h*0.009f,Math.min(h*0.024f,
                    lowerHalf[i]*0.78f));
                superLine(c,fx,fy,fx,fy-fh,fence,235,
                    Math.max(1f,w*0.0026f));
            }
            for(int rl=0;rl<2;rl++){
                float rf=rl==0?1f:0.52f;
                for(int i=0;i<iEnd;i++){
                    float fh0=Math.max(h*0.009f,Math.min(h*0.024f,
                        lowerHalf[i]*0.78f))*rf;
                    float fh1=Math.max(h*0.009f,Math.min(h*0.024f,
                        lowerHalf[i+1]*0.78f))*rf;
                    superLine(c,
                        lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*0.90f*sd,
                        lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*0.90f*sd-fh0,
                        lowerCx[i+1]+lowerNx[i+1]*lowerDeckHalf427(i+1)*0.90f*sd,
                        lowerCy[i+1]+lowerNy[i+1]*lowerDeckHalf427(i+1)*0.90f*sd-fh1,
                        rl==0?fenceLt:fence,rl==0?245:225,
                        Math.max(1.1f,w*(rl==0?0.0034f:0.0024f)));
                }
            }
        }
        for(int j=0;j<lowerPoleIdx.length;j++){
            int i=lowerPoleIdx[j];
            float fx=lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*0.90f;
            float fy=lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*0.90f;
            float fh=Math.max(h*0.009f,Math.min(h*0.024f,
                lowerHalf[i]*0.78f));
            superLine(c,fx,fy,fx,fy-fh*1.06f,fence,255,
                Math.max(1.6f,w*0.0042f));
            p.setStyle(Paint.Style.FILL);p.setColor(alpha(fenceLt,255));
            c.drawCircle(fx,fy-fh*1.06f,Math.max(1.4f,w*0.0032f),p);
        }
        // 8) bangku platform menghadap danau + bollard tambat
        //    + gulungan tali + pelampung cincin di pagar
        for(int benchK=0;benchK<2;benchK++){
            int benchI=benchK==0?lowerMainIdx-19:lowerMainIdx+15;
            int i=Math.max(4,Math.min(LOWER_N-5,benchI));
            float cx=lowerCx[i]-lowerNx[i]*lowerDeckHalf427(i)*0.30f;
            float cy=lowerCy[i]-lowerNy[i]*lowerDeckHalf427(i)*0.30f;
            float ang=(float)Math.toDegrees(Math.atan2(
                lowerCy[i+2]-lowerCy[i-2],lowerCx[i+2]-lowerCx[i-2]));
            int sv=c.save();
            try{
            c.translate(cx,cy); c.rotate(ang);
            float bl=w*0.082f,bd=h*0.011f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFF0A1810,80));
            tmpRect.set(-bl/2,bd*0.7f,bl/2,bd*1.5f); c.drawOval(tmpRect,p);
            for(int sl=0;sl<3;sl++){ // sandaran
                p.setColor(alpha(sl%2==0?fenceLt:fence,255));
                tmpRect.set(-bl/2,-bd*(1.55f-sl*0.42f),
                    bl/2,-bd*(1.25f-sl*0.42f));
                c.drawRect(tmpRect,p);
            }
            for(int sl=0;sl<3;sl++){ // dudukan papan
                p.setColor(alpha(sl%2==0?deckLt:deck,255));
                tmpRect.set(-bl/2,-bd*0.25f+sl*bd*0.42f,
                    bl/2,bd*0.08f+sl*bd*0.42f);
                c.drawRect(tmpRect,p);
            }
            p.setColor(alpha(side,255)); // kaki
            tmpRect.set(-bl*0.42f,bd*0.9f,-bl*0.34f,bd*1.7f);
            c.drawRect(tmpRect,p);
            tmpRect.set(bl*0.34f,bd*0.9f,bl*0.42f,bd*1.7f);
            c.drawRect(tmpRect,p);
            }finally{c.restoreToCount(sv);}
        }
        for(int i=10;i<=pierEnd;i+=16){ // bollard tambat
            float fx=lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*0.80f;
            float fy=lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*0.80f;
            float bw2=w*0.0075f,bh2=h*0.013f;
            polyQuad423(c,fx-bw2,fy,fx+bw2,fy,fx+bw2*0.72f,fy-bh2,
                fx-bw2*0.72f,fy-bh2,side,255);
            p.setStyle(Paint.Style.FILL);p.setColor(alpha(fenceLt,255));
            tmpRect.set(fx-bw2*0.85f,fy-bh2-h*0.002f,
                fx+bw2*0.85f,fy-bh2+h*0.002f);
            c.drawOval(tmpRect,p);
        }
        { // gulungan tali di dek dekat bollard platform
            int i=lowerMainIdx-8;
            float fx=lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*0.62f;
            float fy=lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*0.62f;
            p.setStyle(Paint.Style.STROKE);
            for(int rI=0;rI<3;rI++){
                float r=w*(0.013f-rI*0.0035f);
                p.setStrokeWidth(Math.max(1f,w*0.0022f));
                p.setColor(alpha(0xFFC9B18A,235));
                tmpRect.set(fx-r,fy-r*0.36f,fx+r,fy+r*0.36f);
                c.drawOval(tmpRect,p);
            }
            p.setStyle(Paint.Style.FILL);
        }
        { // pelampung cincin oranye-putih menggantung di pagar
            int i=lowerMainIdx+8;
            float fx=lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*0.90f;
            float fy=lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*0.90f
                -h*0.016f;
            float r=w*0.0125f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFF4F1E8,255)); c.drawCircle(fx,fy,r,p);
            p.setColor(alpha(0xFFE86A2E,255));
            for(int q=0;q<4;q++){
                tmpRect.set(fx-r,fy-r,fx+r,fy+r);
                c.drawArc(tmpRect,q*90+18,54,true,p);
            }
            p.setColor(alpha(deck,255)); c.drawCircle(fx,fy,r*0.52f,p);
            superLine(c,fx,fy-r,fx,fy-r-h*0.006f,fence,235,
                Math.max(0.9f,w*0.0018f));
        }
        // socket/dudukan semua tiang barisan (anchor pagar)
        for(int j=0;j<lowerPoleIdx.length;j++){
            int i=lowerPoleIdx[j];
            boolean main=Math.abs(i-lowerMainIdx)<=2;
            float x=lowerCx[i]+lowerNx[i]*lowerDeckHalf427(i)*0.90f;
            float y=lowerCy[i]+lowerNy[i]*lowerDeckHalf427(i)*0.90f;
            float sc=Math.max(0.42f,Math.min(1.35f,
                lowerHalf[i]/(w*0.032f)));
            lowerPoleBase(c,x,y,main?1.25f:sc);
        }
        }finally{flagDim383=dim;}
    }
    private void lowerPoleBase(Canvas c,float x,float y,float sc){
        // pasak/socket kecil proporsional dek, bayangan kontak
        drawWisp(c,x,y+2f,26f*sc,5f*sc,0xFF0A1410,100);
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(0xFF2E343A,255));
        tmpRect.set(x-7f*sc,y-1.5f*sc,x+7f*sc,y+3.5f*sc);
        c.drawOval(tmpRect,p);
        p.setColor(alpha(0xFF59636C,255));
        tmpRect.set(x-6.2f*sc,y-3f*sc,x+6.2f*sc,y+1.2f*sc);
        c.drawOval(tmpRect,p);
        p.setColor(alpha(0xFF394149,255));
        tmpRect.set(x-3f*sc,y-8f*sc,x+3f*sc,y+0.5f*sc);
        c.drawRect(tmpRect,p);
        p.setColor(alpha(0xFF7A858F,255));
        tmpRect.set(x-3.6f*sc,y-9.5f*sc,x+3.6f*sc,y-7f*sc);
        c.drawOval(tmpRect,p);
    }
    private void lowerGlow(Canvas c,float x,float y,float r,
            float strength){
        if(strength<=0.02f||r<=0)return;
        p.setDither(true);
        gradCols4[0]=alpha(0xFFFFD98A,(int)(52*strength));
        gradCols4[1]=alpha(0xFFFFCD82,(int)(38*strength));
        gradCols4[2]=alpha(0xFFFFC978,(int)(14*strength));
        gradCols4[3]=alpha(0xFFFFC978,0);
        p.setShader(new RadialGradient(x,y,r,gradCols4,GRAD_POS4,
            Shader.TileMode.CLAMP));
        c.drawCircle(x,y,r,p);
        p.setShader(null);p.setDither(false);
    }
    private void lowerLamp(Canvas c,int w,int h,float x,float y,
            float ph,float sc,float lampF,long nowMs,int idx,int pole){
        // kedip halus subtle + emissive gate siang-malam
        double tw=0.88+0.12*Math.sin(nowMs/2400.0+idx*1.31)
            +0.04*Math.sin(nowMs/317.0+idx*2.7);
        float strength=lampF*(float)Math.max(0.7,Math.min(1.05,tw));
        lowerGlow(c,x,y-ph,w*0.050f*sc,strength);
        superLine(c,x,y,x,y-ph,pole,255,Math.max(2f,w*0.0045f*sc));
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(pole,255));
        tmpRect.set(x-w*0.007f*sc,y-ph-h*0.003f*sc,
            x+w*0.007f*sc,y-ph);
        c.drawRect(tmpRect,p);
        p.setColor(alpha(lampF>0.02f?0xFFFFE9B8:0xFFE8E2D2,255));
        tmpRect.set(x-w*0.005f*sc,y-ph,x+w*0.005f*sc,
            y-ph+h*0.007f*sc);
        c.drawRect(tmpRect,p);
        if(lampF>0.02f)drawWisp(c,x,y+h*0.004f,w*0.06f*sc,
            h*0.007f,0xFFFFD98A,(int)(30*strength));
    }
    private void lowerFlag(Canvas c,float px,float fy,float fw,
            float fh,float dir,float wind,long nowMs,float fade,
            float lampF,int idx){
        Bitmap bm=flagTexture383();
        if(bm==null||fade<=0.02f)return;
        int cols=16,rows=8;
        double phase=nowMs/(420.0-220*wind)+idx*0.85;
        float fly=fw*(0.30f+0.70f*wind);
        for(int j=0;j<=rows;j++){double v=j/(double)rows;
            for(int i=0;i<=cols;i++){double u=i/(double)cols;
                double droop=(1-wind)*fh*0.95*u*u;
                double lift=wind*fh*0.16*u;
                double wave=Math.sin(u*5.0-phase+v*0.7)*fh*0.11*wind*u;
                double belly=(1-wind)*fw*0.05
                    *Math.sin(Math.PI*v)*Math.sin(Math.PI*u);
                int vi=(j*(cols+1)+i)*2;
                lowerFlagVerts[vi]=(float)(px+dir*(fly*u+belly));
                lowerFlagVerts[vi+1]=(float)(fy-lift+droop+wave
                    +v*fh*(1-0.15*wind*u)
                    +Math.sin(u*5.0+0.6-phase)*fh*0.05*wind*u*v);
                int shade=(int)(24*Math.sin(u*19.0-phase)*wind);
                int base=255-Math.max(0,shade);
                lowerFlagColors[j*(cols+1)+i]=0xFF000000
                    |(base<<16)|(base<<8)|Math.min(255,base+6);
            }}
        p.setStyle(Paint.Style.FILL);
        p.setAlpha((int)(255*fade*(1f-0.30f*lampF)));
        c.drawBitmapMesh(bm,cols,rows,lowerFlagVerts,0,
            lowerFlagColors,0,p);
        p.setAlpha(255);
        superLine(c,px,fy,px,fy+fh,0xFFE9EDF1,(int)(235*fade),
            Math.max(1f,fw*0.02f));
    }
    private void lowerLantern(Canvas c,int w,int h,float hx,
            float hy,float sc,long nowMs,float fade,float lampF,
            String name,int pole){
        // goyang pivot gantung mengikuti angin, tidak melayang
        float sway=(float)Math.sin(nowMs/1250.0)*(0.4f+windFactor());
        float lx=hx+sway*w*0.004f, ly=hy+h*0.026f*sc;
        float hw=w*0.0135f*sc,hh=hw*1.25f;
        superLine(c,hx,hy,lx,ly-hh-h*0.004f*sc,pole,235,
            Math.max(0.9f,w*0.0018f));
        lowerGlow(c,lx,ly,hw*3.6f,lampF*fade);
        if("Chuseok".equals(name)){
            // cheongsachorong bulat merah-biru berderet semua
            // tiang dermaga->pintu Namsan (pengganti 3 lama)
            float r=hw*1.18f;
            int sv=c.save();
            try{
            c.rotate(sway*2.6f,lx,ly-r);
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFD64545,(int)(248*fade)));
            c.drawArc(new RectF(lx-r,ly-r*1.08f,lx+r,ly+r*1.08f),180,180,true,p);
            p.setColor(alpha(0xFF1F6FD6,(int)(248*fade)));
            c.drawArc(new RectF(lx-r,ly-r*1.08f,lx+r,ly+r*1.08f),0,180,true,p);
            p.setColor(alpha(0xFFFFEBC8,(int)(95*fade)));
            c.drawOval(new RectF(lx-r*0.42f,ly-r,lx+r*0.42f,ly+r),p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(0.8f,w*0.0014f*sc));
            p.setColor(alpha(0xFF7A2A20,(int)(90*fade)));
            for(int k=-2;k<=2;k++){
                float rx=lx+k*r*0.38f;
                float ry=(float)Math.sqrt(Math.max(0,1-Math.pow(k*0.38,2)))*r*1.08f;
                c.drawLine(rx,ly-ry,rx,ly+ry,p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFF342822,(int)(255*fade)));
            c.drawRect(lx-r*0.48f,ly-r*1.08f-3f*sc,lx+r*0.48f,ly-r*1.08f+1,p);
            c.drawRect(lx-r*0.48f,ly+r*1.08f-1,lx+r*0.48f,ly+r*1.08f+3f*sc,p);
            for(int k=-1;k<=1;k++)
                superLine(c,lx+k*4f*sc,ly+r*1.08f+3f*sc,
                    lx+k*4f*sc+sway*w*0.0015f,ly+r*1.08f+12f*sc,
                    0xFFF2B740,(int)(230*fade),Math.max(0.8f,w*0.0016f*sc));
            }finally{c.restoreToCount(sv);}
            return;
        }
        int save=c.save();
        try{
        c.rotate(sway*2.6f,lx,ly-hh);
        int accent="Chuseok".equals(name)?0xFF3E6FB8:0xFF2E7D5B;
        lowerPath413.reset();
        lowerPath413.moveTo(lx-hw*1.25f,ly-hh);
        lowerPath413.lineTo(lx-hw*0.55f,ly-hh-h*0.007f*sc);
        lowerPath413.lineTo(lx+hw*0.55f,ly-hh-h*0.007f*sc);
        lowerPath413.lineTo(lx+hw*1.25f,ly-hh);
        lowerPath413.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(0xFF3A3436,(int)(245*fade)));
        c.drawPath(lowerPath413,p);
        int body=lerpColor(0xFFF3E6C8,0xFFFFD98A,
            Math.max(0f,Math.min(1f,lampF)));
        p.setColor(alpha(body,(int)(245*fade)));
        tmpRect.set(lx-hw,ly-hh,lx+hw,ly+hh);c.drawRect(tmpRect,p);
        p.setColor(alpha(0xFFFFF3D0,(int)((110+130*lampF)*fade)));
        tmpRect.set(lx-hw*0.55f,ly-hh*0.62f,lx+hw*0.55f,ly+hh*0.62f);
        c.drawRect(tmpRect,p);
        p.setColor(alpha(0xFFD64545,(int)(240*fade)));
        tmpRect.set(lx-hw,ly-hh,lx+hw,ly-hh*0.78f);c.drawRect(tmpRect,p);
        p.setColor(alpha(accent,(int)(240*fade)));
        tmpRect.set(lx-hw,ly+hh*0.78f,lx+hw,ly+hh);c.drawRect(tmpRect,p);
        float lw=Math.max(0.8f,w*0.0016f*sc);
        superLine(c,lx-hw,ly-hh,lx-hw,ly+hh,0xFF4A3A30,
            (int)(235*fade),lw);
        superLine(c,lx+hw,ly-hh,lx+hw,ly+hh,0xFF4A3A30,
            (int)(235*fade),lw);
        superLine(c,lx,ly-hh*0.78f,lx,ly+hh*0.78f,0xFF6E5640,
            (int)(170*fade),lw*0.8f);
        superLine(c,lx-hw,ly,lx+hw,ly,0xFF6E5640,
            (int)(150*fade),lw*0.8f);
        for(int k=-1;k<=1;k++)
            superLine(c,lx+k*hw*0.5f,ly+hh,
                lx+k*hw*0.5f+sway*w*0.0015f,
                ly+hh+h*0.006f*sc,0xFFD64545,(int)(220*fade),lw);
        }finally{c.restoreToCount(save);}
    }
    private void namsanTerrace428(Canvas c,int w,int h,float t,
                                  double elev,String season,
                                  float snowF){
        // v4.0.28 DESAIN ULANG pondasi/teras Namsan: dua
        // tingkat undakan batu (teras atas + apron bawah),
        // sambungan batu berselang, coping menonjol, railing
        // tiang+rel kayu, planter semak/bunga musiman di tepi,
        // tangga kiri berdinding samping menyambung jalan
        // setapak, lampu tanah malam, lumut+gundukan kaki
        // menyatu lereng. Batas sama (x0,684-0,972,
        // y0,794-0,826): pondasi utuh, tidak ketutupan
        // vegetasi, bendera teras tidak disentuh.
        int slab=lowerShade413(0xFF9A8F7C,0xFF3A4048,t,elev,season);
        int slabLt=lowerShade413(0xFFB4A992,0xFF4A525E,t,elev,season);
        int face=lowerShade413(0xFF7E7462,0xFF2C323A,t,elev,season);
        int faceDk=lowerShade413(0xFF655C4C,0xFF22282F,t,elev,season);
        int rail=lowerShade413(0xFF6E4A2E,0xFF2E2118,t,elev,season);
        int railLt=lowerShade413(0xFF9A6C42,0xFF463322,t,elev,season);
        float night=duskF(elev,0.02,0.26);
        float fogDim=1f-0.45f*Math.max(0f,Math.min(1f,smoothFogF));
        drawWisp(c,w*0.828f,h*0.828f,w*0.32f,h*0.011f,
            0xFF0A1A14,85);
        // apron bawah (undakan kedua) lebih lebar, tenggelam
        // di lereng
        polyQuad423(c,w*0.678f,h*0.814f,w*0.978f,h*0.814f,
            w*0.972f,h*0.826f,w*0.684f,h*0.826f,faceDk,255);
        polyQuad423(c,w*0.678f,h*0.814f,w*0.978f,h*0.814f,
            w*0.976f,h*0.817f,w*0.680f,h*0.817f,slab,255);
        // muka pondasi utama + permukaan slab + coping
        polyQuad423(c,w*0.688f,h*0.798f,w*0.968f,h*0.798f,
            w*0.968f,h*0.815f,w*0.688f,h*0.815f,face,255);
        polyQuad423(c,w*0.684f,h*0.793f,w*0.972f,h*0.793f,
            w*0.968f,h*0.799f,w*0.688f,h*0.799f,slabLt,255);
        superLine(c,w*0.684f,h*0.793f,w*0.972f,h*0.793f,slabLt,
            240,Math.max(1.3f,w*0.0032f));
        // sambungan batu berselang dua baris muka pondasi
        for(int row=0;row<2;row++){
            float yTop=row==0?0.800f:0.8075f;
            float yBot=row==0?0.8075f:0.814f;
            superLine(c,w*0.688f,h*yBot,w*0.968f,h*yBot,faceDk,
                170,Math.max(1f,w*0.0024f));
            for(int i=0;i<10;i++){
                float x=0.694f+i*0.028f+(row%2)*0.014f;
                if(x>0.964f)continue;
                superLine(c,w*x,h*yTop,w*x,h*yBot,faceDk,150,
                    Math.max(0.9f,w*0.0022f));
                // sorot batu bergantian nada
                if((i+row)%2==0)
                    polyQuad423(c,w*x,h*yTop,w*(x+0.026f),h*yTop,
                        w*(x+0.026f),h*yBot,w*x,h*yBot,slab,52);
            }
        }
        // railing tepi depan: tiang kayu + rel atas tebal +
        // rel tengah, di depan kaki gedung dasar
        superLine(c,w*0.692f,h*0.8025f,w*0.964f,h*0.8025f,railLt,
            245,Math.max(1.6f,w*0.0040f));
        superLine(c,w*0.692f,h*0.8085f,w*0.964f,h*0.8085f,rail,
            225,Math.max(1.1f,w*0.0026f));
        for(int i=0;i<=17;i++){
            float x=0.692f+i*(0.272f/17f);
            superLine(c,w*x,h*0.8015f,w*x,h*0.8125f,rail,240,
                Math.max(1.3f,w*0.0032f));
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(railLt,255));
            c.drawCircle(w*x,h*0.8015f,Math.max(1.2f,w*0.0026f),p);
        }
        // tangga kiri berdinding samping turun ke jalan setapak
        for(int i=0;i<5;i++){
            float sx0=0.688f-0.013f*(i+1), sy=0.799f+0.0052f*i;
            polyQuad423(c,w*sx0,h*sy,w*(sx0+0.015f),h*sy,
                w*(sx0+0.015f),h*(sy+0.0048f),w*sx0,h*(sy+0.0048f),
                i%2==0?slabLt:slab,255);
            superLine(c,w*sx0,h*sy,w*(sx0+0.015f),h*sy,faceDk,
                180,Math.max(0.9f,w*0.0022f));
        }
        polyQuad423(c,w*0.622f,h*0.826f,w*0.688f,h*0.826f,
            w*0.688f,h*0.796f,w*0.660f,h*0.796f,faceDk,120);
        superLine(c,w*0.660f,h*0.796f,w*0.624f,h*0.824f,railLt,
            235,Math.max(1.4f,w*0.0034f)); // pegangan tangga
        float[] mixT=vegMix423();
        int shrub=lowerShade413(lerpColor(lerpColor(0xFF2E6B4E,
            0xFFB85E32,mixT[3]*0.6f),0xFF2E4A5E,mixT[0]*0.8f),
            0xFF0E241C,t,elev,season);
        int shrubLt=lowerShade413(lerpColor(0xFF4E8A62,
            0xFF3E5A72,mixT[0]*0.8f),0xFF162E24,t,elev,season);
        // planter batu di tepi slab: semak + bunga musiman
        for(int i=0;i<6;i++){
            float fx=0.706f+i*0.046f;
            if(fx>0.80f&&fx<0.87f)continue; // depan pintu bebas
            polyQuad423(c,w*(fx-0.016f),h*0.799f,w*(fx+0.016f),
                h*0.799f,w*(fx+0.013f),h*0.806f,w*(fx-0.013f),
                h*0.806f,faceDk,255);
            for(int q=-1;q<=1;q++){
                float r=w*(0.009f+0.003f*((i+q+3)%3)/2f);
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(q==0?shrubLt:shrub,240));
                tmpRect.set(w*(fx+q*0.010f)-r,h*0.799f-r*0.62f,
                    w*(fx+q*0.010f)+r,h*0.799f+r*0.22f);
                c.drawOval(tmpRect,p);
            }
            if(mixT[1]>0.25f||mixT[2]>0.25f){ // bunga semi/panas
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(mixT[1]>mixT[2]?0xFFF2AECB
                    :0xFFFFD24D,225));
                for(int q=0;q<5;q++){
                    float bx=fx-0.012f+0.006f*q;
                    c.drawCircle(w*bx,h*(0.7945f-0.002f*(q%2)),
                        Math.max(1f,w*0.0020f),p);
                }
            }
        }
        // lampu tanah malam di apron (temaram, satu warna)
        if(night>0.03f){
            for(int i=0;i<5;i++){
                float fx=0.712f+i*0.058f;
                drawFeatherGlow(c,w*fx,h*0.818f,w*0.022f,
                    0xFFFFD98A,0.85f*night*fogDim);
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(0xFFFFE9B8,(int)(255*night*fogDim)));
                c.drawCircle(w*fx,h*0.818f,Math.max(1.2f,w*0.0026f),p);
                vRect411(c,w*fx-w*0.002f,h*0.818f,w*fx+w*0.002f,
                    h*0.823f,faceDk,faceDk,0);
            }
        }
        // gundukan tanah + semak kaki + lumut menyatu lereng
        for(int i=0;i<9;i++){
            float fx=0.682f+i*0.037f;
            drawWisp(c,w*fx,h*0.827f,w*0.080f,h*0.010f,shrub,95);
        }
        for(int i=0;i<22;i++){
            float fx=0.682f+0.296f*(float)LiveLogic.hash01(4340,i);
            float fy=0.8245f+0.003f*(float)LiveLogic.hash01(4341,i);
            float r=w*(0.006f+0.008f*(float)LiveLogic.hash01(4342,i));
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(i%2==0?shrub:shrubLt,220));
            tmpRect.set(w*fx-r,h*fy-r*0.42f,w*fx+r,h*fy+r*0.42f);
            c.drawOval(tmpRect,p);
        }
        for(int i=0;i<12;i++){
            float fx=0.695f+0.265f*(float)LiveLogic.hash01(4343,i);
            drawWisp(c,w*fx,h*0.812f,w*0.030f,h*0.004f,shrub,65);
        }
        if(snowF>0.03f){
            int sa=(int)(150*snowF);
            superLine(c,w*0.686f,h*0.792f,w*0.970f,h*0.792f,
                0xFFDCE8EE,sa,Math.max(1.2f,h*0.0026f));
            superLine(c,w*0.692f,h*0.8012f,w*0.964f,h*0.8012f,
                0xFFDCE8EE,(int)(sa*0.8f),Math.max(1f,h*0.002f));
            superLine(c,w*0.680f,h*0.813f,w*0.976f,h*0.813f,
                0xFFDCE8EE,(int)(sa*0.7f),Math.max(1f,h*0.002f));
        }
    }
    private void drawKoreaLower413(Canvas c,int w,int h,long nowMs,
                                   float t,double elev,String season,
                                   int weatherCode){
        float snowF=clamp01(Math.max(snowAccum<0f?0f:snowAccum,
            "winter".equals(season)?0.45f:0f));
        forest413(c,w,h,nowMs,t,elev,season,snowF);
        // v4.0.14 ambient senja bergradasi: hangat di atas
        // lereng, biru-ungu lembut di bayangan bawah, bukan
        // blok hitam/cokelat datar.
        float silD=(float)LiveLogic.namsanSilhouette409(elev);
        if(silD>0.02f){
            p.setDither(true);
            gradCols3[0]=alpha(0xFFE8A878,(int)(38*silD));
            gradCols3[1]=alpha(0xFF6E5E8E,(int)(42*silD));
            gradCols3[2]=alpha(0xFF343E6E,(int)(68*silD));
            p.setShader(new LinearGradient(0,h*0.752f,0,h*0.958f,
                gradCols3,GRAD_POS3,Shader.TileMode.CLAMP));
            // wash senja hanya di lereng, tidak menimpa
            // jendela/kaca gedung dasar + apartemen
            c.save(); slopePath421(w,h);
            c.clipPath(lowerPath413);
            c.drawRect(0,h*0.752f,w,h*0.958f,p);
            c.restore();
            p.setShader(null); p.setDither(false);
            // rim hangat sangat tipis punggung bukit senja
            drawWisp(c,w*0.34f,h*0.762f,w*0.62f,h*0.006f,
                0xFFFFB878,(int)(54*silD));
            drawWisp(c,w*0.30f,h*0.818f,w*0.55f,h*0.005f,
                0xFFFFA878,(int)(34*silD));
        }
        // v4.0.16 sapuan cahaya hangat senja/pagi menyapu
        // lereng dari sisi matahari + lembah tetap bergradasi
        float warm=(float)LiveLogic.namsanSilhouette409(elev);
        if(warm>0.02f){
            float wx=sunProg<0.5f?0.22f:0.78f;
            drawWisp(c,w*wx,h*0.800f,w*0.85f,h*0.030f,
                0xFFFFB878,(int)(58*warm));
            drawWisp(c,w*wx,h*0.880f,w*0.70f,h*0.024f,
                0xFFFFA878,(int)(38*warm));
        }
        namsanTerrace428(c,w,h,t,elev,season,snowF);
        // anti-tempelan: kabut atmosfer feather di sambungan
        // apartemen-vegetasi & pondasi-lereng, semua elemen
        // tenggelam di udara yang sama
        int hazeCol=lowerShade413(0xFFBFD8DE,0xFF2A3E55,t,elev,season);
        // v4.0.23 haze di sabuk apartemen DIBUANG (garis apartemen tegas)
        drawWisp(c,w*0.50f,h*0.806f,w*1.05f,h*0.016f,hazeCol,26);
        drawWisp(c,w*0.42f,h*0.900f,w*0.95f,h*0.018f,hazeCol,20);
        shorelineVeg424(c,w,h,nowMs,t,elev,season,snowF);
        lowerPierAndTrailLayer(c,w,h,nowMs,t,elev,season,snowF,weatherCode);
    }
    private void drawSuperKorea361(Canvas c,int w,int h,long nowMs,float t,
                                   double elev,float night,String season,
                                   int weatherCode){
        float dayF=0.35f+0.65f*t;
        // v3.9.2 pegunungan Korea RENDER BARU atas permintaan
        // Wahyu (video HP: deretan puncak lama aneh): pegunungan
        // umum berlapis 4 lapis massif lebar berundulasi, faset
        // lereng, kabut antar-lapis, kaki semak (di aset KR.png,
        // render_korea_mountains_v392.py); apartemen/Namsan/
        // hutan/jalan dipertahankan persis. Efek kabut hidup di
        // drawKoreaMountainFog (v3.7.8, tetap).
        // v4.0.13 area bawah digambar ulang vektor: hutan
        // 3 lapis + pohon gugur fenologi, jalan bersih, lampu
        // soft, dermaga, danau (menggantikan goresan pinus +
        // titik kerikil jalan lama yang berantakan).
        drawKoreaLower413(c,w,h,nowMs,t,elev,season,weatherCode);
        // (12) v4.0.26 jendela apartemen menyala di grid
        // gedungnya sendiri (drawKoreaApartments423 +
        // drawKoreaTwinkle); rect acak melayang di vegetasi
        // lama DIBUANG.
        // (13) Namsan lampu lebih detail: rim dek + napas antena halus
        // (titik merah ujung tetap kelap-kelip sendiri seperti semula).
        if(night>0.03f){
            superLine(c,w*0.772f,h*0.441f,w*0.895f,h*0.441f,
                0xFFFFE3A8,(int)(64*night),Math.max(1.1f,h*0.0018f));
            superLine(c,w*0.8333f,h*0.184f,w*0.8333f,h*0.341f,
                0xFFFFF2DC,(int)(26*night),Math.max(0.9f,w*0.0016f));
            // v4.0.17 tanpa glow dek eksternal (bocor hijau)
        }
        // (8) bayangan pohon/hutan lebih natural: kontak gelap tipis
        // di kaki hutan mengikuti arah matahari.
        if(elev>0.04){
            float dir=sunProg<0.5?1f:-1f;
            drawWisp(c,w*(0.50f+dir*0.03f),h*0.952f,w*0.92f,h*0.014f,
                0xFF10222E,(int)(30*dayF*(1f-Math.max(0f,smoothCloudF))));
        }
        // v4.0.16 cerobong apartemen = struktur fisik, tampil
        // SEPANJANG TAHUN semua musim/waktu/cuaca; yang musiman
        // hanya asap pemanas + bibir salju atap (blok winter).
        drawApartmentChimneys416(c,w,h,t,elev);
        if(season.equals("winter")){
            drawWinterTrees363(c,w,h,dayF,0.640f,0.962f,29,1.7f); // KR dingin kelabu-biru semua jam
            drawWinterSnow364(c,w,h,dayF);
            drawHeatingSmoke363(c,w,h,nowMs,dayF);
        }
        drawWindsock425(c,w,h,nowMs); // puncak gunung di atas apartemen no.3
        drawKoreaAnimals364(c,w,h,nowMs,dayF,night,season);
        drawHeatShimmer406(c,w,h,nowMs,season);
        // v4.0.13 garis pantai/batu/riak tepi ada di overlay
        // danau; detail pantai lama tidak digambar lagi.
    }
    /** v3.6.4 binatang scene Korea berganti tiap musim, menggambarkan
     *  musimnya (selain magpie ranting yang ada sepanjang tahun):
     *  semi burung layang-layang menyambar berputar, panas capung
     *  melayang di atas danau/jalan, gugur angsa migran formasi V
     *  melintas pelan. Musim dingin TANPA binatang tambahan: burung
     *  gereja di salju v3.6.3 dibuang atas kata Wahyu (aneh);
     *  penanda dingin tetap magpie ranting + asap pemanas + salju.
     *  Pergerakan dihaluskan natural (v3.6.4): lintasan C1 kontinu,
     *  banking/pitch dari turunan lintasan, kepakan berfase meluncur
     *  (glide envelope naik-turun pelan, bukan mengepak terus),
     *  sayap dua segmen dengan ujung tertinggal fase, bob badan
     *  seirama kepakan, fade masuk/keluar tepi layar. Halus, kecil,
     *  siang/senja; malam memudar. */
    private void drawKoreaAnimals364(Canvas c,int w,int h,long nowMs,
                                     float dayF,float night,String season){
        float vis=dayF*(1f-0.75f*night);
        // v4.0.6 binatang ekologi: aktivitas fajar/senja +
        // gerbang suhu (capung pagi dingin tidak keluar,
        // siang terik berteduh). Simulasi musim panel tetap
        // tampil penuh supaya bisa diuji Wahyu.
        if(simSeason==null){
            double tempEco=smoothTempF<900?smoothTempF
                :Weather.temp(ctx);
            String kindEco=season.equals("summer")||season.equals("dry")
                ?"dragonfly":season.equals("spring")?"swallow"
                :season.equals("autumn")?"geese":"other";
            vis*=0.15f+0.85f*LiveLogic.animalActivity(kindEco,
                curSceneHour,tempEco);
        }
        if(vis<0.05f)return;
        p.setStyle(Paint.Style.FILL);
        if(season.equals("spring")){
            // v3.8.2 layang-layang PROFIL SAMPING (Wahyu: yang lama
            // seperti kelelawar — dua sayap garis simetris dari atas
            // + badan oval). Sekarang badan ramping berkepala/paruh,
            // tenggorokan karat, perut putih, sayap dekat sabit
            // panjang menyapu ke belakang, sayap jauh lebih kecil
            // di belakang badan, ekor bercabang dua streamer
            // panjang. Swoop/tilt/kepakan dilembutkan.
            for(int i=0;i<3;i++){
                double ph=(nowMs/16000.0+i/3.0)%1.0;
                double mph=ph+0.022*Math.sin(ph*Math.PI*2+i*1.7);
                float x=w*(0.05f+0.84f*(float)mph);
                double swoop=Math.sin(mph*Math.PI*4+i*2.1);
                double swoopD=Math.cos(mph*Math.PI*4+i*2.1);
                float y=h*(0.29f+0.10f*i)+(float)swoop*h*0.026f
                    +(float)Math.sin(mph*Math.PI*10+i)*h*0.004f;
                float tilt=(float)Math.max(-14,Math.min(14,swoopD*12));
                float edge=(float)Math.pow(Math.sin(Math.PI*ph),0.55);
                double genv=0.5-0.5*Math.cos(nowMs/2300.0+i*2.4);
                float env=(float)(0.15+0.85*genv*genv);
                float flap=(float)Math.sin(nowMs/150.0+i*2.4)*env;
                float flapTip=(float)Math.sin(nowMs/150.0+i*2.4-0.7)*env;
                float s=w*0.027f;
                int a=(int)(225*vis*edge);
                if(a<=4)continue;
                c.save(); c.translate(x,y); c.rotate(tilt);
                // sayap jauh: sabit kecil di belakang badan
                Path far=new Path();
                far.moveTo(s*0.20f,-s*0.10f);
                far.quadTo(-s*0.55f,-s*(0.55f+0.45f*flap),
                    -s*1.35f,-s*(0.30f+0.60f*flapTip));
                far.quadTo(-s*0.60f,-s*(0.02f+0.25f*flap),
                    -s*0.20f,s*0.10f);
                far.close();
                p.setColor(alpha(0xFF1D3049,(int)(a*0.72f)));
                c.drawPath(far,p);
                // ekor bercabang: dua streamer panjang ke belakang
                float tailLag=(float)Math.sin(nowMs/150.0+i*2.4-1.2)*env;
                superLine(c,-s*0.70f,s*0.02f,-s*1.95f,
                    s*(0.34f+0.10f*tailLag),0xFF24384E,a,
                    Math.max(1.3f,w*0.0032f));
                superLine(c,-s*0.70f,-s*0.02f,-s*1.80f,
                    -s*(0.16f+0.08f*tailLag),0xFF24384E,a,
                    Math.max(1.3f,w*0.0032f));
                // badan ramping: dada membulat, ekor meruncing
                Path body=new Path();
                body.moveTo(s*0.98f,0f);
                body.quadTo(s*0.55f,-s*0.36f,-s*0.10f,-s*0.24f);
                body.quadTo(-s*0.70f,-s*0.10f,-s*0.88f,s*0.04f);
                body.quadTo(-s*0.30f,s*0.30f,s*0.40f,s*0.30f);
                body.quadTo(s*0.88f,s*0.22f,s*0.98f,0f);
                body.close();
                p.setColor(alpha(0xFF2E4A66,a)); c.drawPath(body,p);
                // perut putih
                p.setColor(alpha(0xFFF6EFE2,a));
                tmpRect.set(-s*0.45f,s*0.02f,s*0.62f,s*0.30f);
                c.drawOval(tmpRect,p);
                // kepala + tenggorokan karat + paruh kecil
                p.setColor(alpha(0xFF24384E,a));
                c.drawCircle(s*0.74f,-s*0.10f,s*0.27f,p);
                p.setColor(alpha(0xFFB2543A,a));
                c.drawCircle(s*0.82f,s*0.06f,Math.max(1.3f,s*0.16f),p);
                Path beak=new Path();
                beak.moveTo(s*0.96f,-s*0.14f); beak.lineTo(s*1.22f,-s*0.04f);
                beak.lineTo(s*0.96f,s*0.04f); beak.close();
                p.setColor(alpha(0xFF2A3644,a)); c.drawPath(beak,p);
                // sayap dekat: sabit panjang menyapu ke belakang,
                // ujung tertinggal fase; meluncur = sayap datar
                Path near=new Path();
                near.moveTo(s*0.30f,-s*0.06f);
                near.quadTo(-s*0.70f,-s*(0.45f+0.55f*flap),
                    -s*1.95f,-s*(0.18f+0.80f*flapTip));
                near.quadTo(-s*0.75f,s*(0.10f-0.30f*flap),
                    -s*0.25f,s*0.16f);
                near.close();
                p.setColor(alpha(0xFF24384E,a)); c.drawPath(near,p);
                // v4.0.28 ikon bergerak: garis bulu sayap +
                // kilau biru punggung + mata layang-layang
                for(int q=1;q<=3;q++)
                    superLine(c,-s*0.30f*q,-s*(0.10f+0.10f*flap)*q,
                        -s*(0.55f+0.42f*q),
                        -s*(0.14f+0.22f*flapTip)*q,0xFF3E6484,
                        (int)(a*0.7f),Math.max(0.8f,w*0.0016f));
                p.setColor(alpha(0xFF3E7EA6,(int)(a*0.55f)));
                tmpRect.set(-s*0.30f,-s*0.30f,s*0.62f,-s*0.06f);
                c.drawOval(tmpRect,p);
                p.setColor(alpha(0xFFFFFFFF,a));
                c.drawCircle(s*0.80f,-s*0.16f,
                    Math.max(1f,s*0.055f),p);
                c.restore();
            }
        }else if(season.equals("summer")||season.equals("dry")){
            // v3.8.2 capung dibetulkan (Wahyu: terbangnya aneh):
            // sayap sempit memanjang tembus cahaya berurat (dulu
            // empat oval besar simetris, bentang jauh melebihi
            // badan), badan lebih kecil berkepala mata dua + perut
            // beruas meruncing, dan ARAH BADAN MENGIKUTI ARAH
            // GERAK sebenarnya (dulu selalu menghadap kanan walau
            // mundur). Patrol hover pelan, dart pendek halus.
            for(int i=0;i<3;i++){
                float[] pos=new float[4];
                for(int k=0;k<2;k++){
                    long tt=nowMs+k*160L;
                    double t1=tt/3400.0+i*2.6, t2=tt/2100.0+i*1.3;
                    double dartPh=(tt/8200.0+i*0.37)%1.0;
                    double dart=Math.sin(Math.PI*Math.min(1.0,dartPh*2.0));
                    dart=dartPh<0.5?dart*dart:0.0;
                    pos[k*2]=w*(0.24f+0.24f*i)
                        +(float)(Math.sin(t1)*0.021+Math.sin(t2)*0.008)*w
                        +(float)dart*w*0.030f*(i%2==0?1f:-1f);
                    pos[k*2+1]=h*(0.918f+0.015f*i)
                        +(float)(Math.sin(tt/2600.0+i*3.1)*0.0035
                                +Math.sin(tt/1400.0+i)*0.0012)*h
                        -(float)dart*h*0.006f;
                }
                float bx=pos[0], by=pos[1];
                float vx=pos[2]-pos[0], vy=pos[3]-pos[1];
                float face=vx<-0.15f?-1f:1f;
                float pitch=(float)LiveLogic.headingPitchDeg(
                    Math.abs(vx),vy);
                float s=w*0.020f;
                int a=(int)(215*vis);
                float shim=0.85f+0.15f*(float)Math.sin(nowMs/700.0+i*2.0);
                c.save(); c.translate(bx,by); c.scale(face,1f);
                c.rotate(pitch);
                // sayap sempit memanjang miring ke belakang, berurat:
                // depan lebih panjang dari belakang, alpha rendah
                for(int sg=-1;sg<=1;sg+=2){
                    for(int wr=0;wr<2;wr++){
                        float len=s*(wr==0?1.45f:1.20f);
                        float ang=sg*(wr==0?48f:68f);
                        c.save(); c.translate(s*0.28f,-s*0.06f);
                        c.rotate(ang);
                        p.setColor(alpha(0xFFDFF2FA,
                            (int)(72*vis*shim)));
                        tmpRect.set(0,-s*0.13f,len,s*0.13f);
                        c.drawOval(tmpRect,p);
                        superLine(c,0,0,len*0.96f,0,0xFF9FC8DC,
                            (int)(95*vis*shim),
                            Math.max(0.8f,w*0.0016f));
                        for(int vn=1;vn<=3;vn++)
                            superLine(c,len*0.25f*vn,0,
                                len*(0.25f*vn+0.18f),
                                (vn%2==0?1:-1)*s*0.10f,0xFF9FC8DC,
                                (int)(60*vis*shim),
                                Math.max(0.6f,w*0.0011f));
                        c.restore();
                    }
                }
                // perut beruas meruncing lurus ke belakang badan
                int abdomen=i%2==0?0xFF1E7E8C:0xFFC2543A;
                for(int seg=0;seg<5;seg++){
                    float x0=s*(0.30f-seg*0.48f);
                    float x1=s*(0.30f-(seg+1)*0.48f);
                    superLine(c,x0,0,x1,s*0.015f*seg,abdomen,a,
                        Math.max(1.2f,w*(0.0046f-seg*0.0007f)));
                }
                // v4.0.28 ikon bergerak: kilau ruas perut +
                // sayap iridescent kebiruan
                superLine(c,s*0.28f,-s*0.07f,-s*2.05f,-s*0.02f,
                    0xFFBFE8F2,(int)(a*0.55f),
                    Math.max(0.8f,w*0.0018f));
                // toraks + kepala mata dua
                p.setColor(alpha(abdomen,a));
                tmpRect.set(s*0.12f,-s*0.30f,s*0.72f,s*0.30f);
                c.drawOval(tmpRect,p);
                p.setColor(alpha(0xFF24384E,a));
                c.drawCircle(s*0.78f,-s*0.17f,Math.max(1.5f,s*0.21f),p);
                c.drawCircle(s*0.78f,s*0.17f,Math.max(1.5f,s*0.21f),p);
                p.setColor(alpha(0xFFBFE8F2,a));
                c.drawCircle(s*0.85f,-s*0.20f,Math.max(0.8f,s*0.07f),p);
                c.drawCircle(s*0.85f,s*0.14f,Math.max(0.8f,s*0.07f),p);
                c.restore();
            }
        }else if(season.equals("autumn")){
            // Angsa migran: formasi V bernapas (jarak antar ekor
            // mengembang-mengempis sangat pelan), tiap ekor kepakan
            // berfase meluncur bergeser dari pemimpin, sayap dua
            // segmen ujung lag, badan naik-turun seirama kepakan,
            // leher menjulur-mengendur halus, fade tepi.
            double cyc=(nowMs%180000L)/180000.0; // melintas ~45 dtk/3 mnt
            if(cyc<0.25){
                float prog=(float)(cyc/0.25);
                float cx=w*(-0.14f+1.28f*prog);
                float cy=h*(0.24f+0.045f*(float)Math.sin(prog*Math.PI));
                float edge=(float)Math.pow(Math.sin(Math.PI*prog),0.4);
                float breathe=1f+0.045f*(float)Math.sin(nowMs/5200.0);
                for(int i=0;i<7;i++){
                    int side=i==0?0:(i%2==1?1:-1);
                    int rank=(i+1)/2;
                    float x=cx-(side*rank*w*0.052f+rank*w*0.030f)*breathe;
                    double genv=0.5-0.5*Math.cos(nowMs/3400.0+i*1.15);
                    float env=(float)(0.22+0.78*genv);
                    float fph=(float)(nowMs/305.0+i*1.35);
                    float flap=(float)Math.sin(fph)*env;
                    float flapTip=(float)Math.sin(fph-0.95)*env;
                    float bob=(float)Math.sin(fph-0.9)*env*h*0.0042f;
                    float y=cy+rank*h*0.026f*breathe+bob
                        +(float)Math.sin(nowMs/2600.0+i*1.7)*h*0.0016f;
                    float s=w*0.028f;
                    int a=(int)(215*vis*edge);
                    if(a<=4)continue;
                    float pitch=(float)Math.sin(fph-0.9)*env*3.2f;
                    c.save(); c.translate(x,y); c.rotate(pitch);
                    for(int sg=-1;sg<=1;sg+=2){
                        float ex=sg*s*0.82f, ey=-s*(0.18f+0.66f*flap);
                        float tx=sg*s*1.62f, ty=-s*(0.14f+0.92f*flapTip);
                        superLine(c,0,0,ex,ey,0xFF4A4038,a,
                            Math.max(1.9f,w*0.0048f));
                        superLine(c,ex,ey,tx,ty,0xFF4A4038,a,
                            Math.max(1.5f,w*0.0038f));
                    }
                    p.setColor(alpha(0xFF6B5B49,a));
                    tmpRect.set(-s*0.85f,-s*0.32f,s*0.95f,s*0.32f);
                    c.drawOval(tmpRect,p);
                    p.setColor(alpha(0xFF96866E,a)); // perut pucat
                    tmpRect.set(-s*0.55f,s*0.04f,s*0.70f,s*0.32f);
                    c.drawOval(tmpRect,p);
                    float neck=(float)Math.sin(fph-1.25)*env*s*0.10f;
                    superLine(c,s*0.8f,-s*0.1f,s*1.55f+neck,-s*0.62f,
                        0xFF4A4038,a,Math.max(1.8f,w*0.0045f));
                    p.setColor(alpha(0xFF3A322A,a));
                    c.drawCircle(s*1.62f+neck,-s*0.66f,
                        Math.max(1.7f,w*0.004f),p);
                    // v4.0.28 ikon bergerak: bercak pipi putih
                    // angsa Kanada + jari bulu ujung sayap
                    p.setColor(alpha(0xFFF6EFE2,a));
                    tmpRect.set(s*1.48f+neck,-s*0.74f,
                        s*1.72f+neck,-s*0.52f);
                    c.drawOval(tmpRect,p);
                    for(int sg=-1;sg<=1;sg+=2)
                        for(int q=0;q<3;q++)
                            superLine(c,sg*s*1.30f,
                                -s*(0.16f+0.80f*flapTip),
                                sg*s*(1.62f+0.10f*q),
                                -s*(0.10f+0.92f*flapTip)+q*s*0.09f,
                                0xFF3A322A,a,
                                Math.max(1.1f,w*0.0028f));
                    c.restore();
                }
            }
        }
        // winter: sengaja tanpa binatang tambahan (gereja dibuang).
    }
    /** v4.0.6 fatamorgana panas sangat samar di atas jalur
     *  setapak + atap saat >31C siang kering: helai gelombang
     *  naik berayun, alpha rendah, bukan oval. */
    private void drawHeatShimmer406(Canvas c,int w,int h,long nowMs,
                                    String season){
        if(!(season.equals("summer")||season.equals("dry")))return;
        double temp=smoothTempF<900?smoothTempF:Weather.temp(ctx);
        float f=simSeason!=null?0.7f
            :LiveLogic.heatShimmerFactor(temp,curSceneHour,0);
        if(f<0.05f)return;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<14;i++){
            double h1=Math.abs(Math.sin(i*127.1)*43758.5453)%1.0;
            float bx=w*(0.16f+0.62f*(float)h1);
            float by=h*(0.80f+0.13f*((i*37)%10)/10f);
            float len=h*0.035f;
            float sway=(float)Math.sin(nowMs/420.0+i*1.9)*w*0.004f;
            p.setStrokeWidth(Math.max(1f,w*0.0016f));
            p.setColor(alpha(0xFFFFF6E0,(int)(34*f)));
            Path wave=new Path();
            wave.moveTo(bx,by);
            wave.quadTo(bx+sway,by-len*0.5f,bx-sway,by-len);
            c.drawPath(wave,p);
        }
        p.setStyle(Paint.Style.FILL);
    }
    /** v3.6.3 pohon landscape musim dingin TIDAK hijau: selubung
     *  salju biru-putih di sabuk hutan + usapan salju lembut tak beraturan di tajuk
     *  pinus (v3.6.8 pola chevron dibuang, aneh),
     *  makin rapat ke depan. Berlaku Korea/Jepang/Mercusuar. */
    private void drawWinterTrees363(Canvas c,int w,int h,float dayF,
                                    float y0,float y1,int seed,float strength){
        // Korea (strength>1): salju kelabu-biru tetap terbaca di semua
        // jam, termasuk malam (dayF kecil tidak melemahkannya habis).
        float df=strength>1.2f?Math.max(dayF,0.62f):dayF;
        p.setDither(true);
        p.setShader(new LinearGradient(0,h*y0,0,h*y1,
            new int[]{alpha(0xFFDCEBF6,0),
                      alpha(0xFFDCEBF6,Math.min(255,(int)(18*df*strength))),
                      alpha(0xFFEAF4FB,Math.min(255,(int)(52*df*strength)))},
            new float[]{0f,0.30f,1f},Shader.TileMode.CLAMP));
        c.drawRect(0,h*y0,w,h*y1,p); p.setShader(null); p.setDither(false);
        for(int row=0;row<7;row++){
            float fy=row/6f;
            float y=h*(y0+(y1-y0)*(0.10f+0.86f*fy));
            int n=14+row*5;
            for(int i=0;i<n;i++){
                double h1=Math.abs(Math.sin((i*31+row*17+seed)*127.1)
                    *43758.5453)%1.0;
                double h2=Math.abs(Math.sin((i*13+row*29+seed)*311.7)
                    *12543.123)%1.0;
                float x=w*((i+0.5f)/n+(float)(h1-0.5)*0.030f);
                float tw=w*(0.016f+0.030f*fy)*(0.75f+0.5f*(float)h2);
                float th=h*(0.008f+0.016f*fy);
                if(h2<0.48f/strength)continue; // salju jarang, tak di semua tajuk
                int a=Math.min(255,(int)((20+30*fy)*df*strength*(0.65+0.35*h2)));
                // v3.6.8 pola chevron ^^^ DIBUANG (aneh): usapan salju
                // lembut tak beraturan di tajuk, ukuran/posisi acak
                // deterministik, tanpa garis miring berulang.
                drawWisp(c,x+(float)(h1-0.5)*tw*0.7f,y+th*0.8f,
                    tw*(0.8f+0.6f*(float)h2),th*0.9f,0xFFF4FAFF,a);
            }
        }
    }
    /** v4.0.25 windsock oranye-putih di PUNCAK GUNUNG
     *  DEPAN DI ATAS APARTEMEN NOMOR 3 (ralat Wahyu,
     *  bukan atap apartemen nomor 2): blok ketiga
     *  x0,325-0,425, puncak M2 depan MTN_M2_443
     *  x0,340 y0,647; tiang x0,345 pangkal y0,646
     *  tertanam sedikit di punggungan. Kerucut berkibar
     *  ARAH ANGIN ASLI (windEast: ke timur kanan, ke
     *  barat kiri; utara/selatan foreshorten), panjang+
     *  tegak mengikuti kecepatan+gust asli/simulasi
     *  angin, tenang terkulai turun, badai lurus penuh
     *  bergetar. Gelombang menjalar di badan windsock. */
    private void drawWindsock425(Canvas c,int w,int h,long nowMs){
        float x=w*0.345f, y=h*0.646f; // puncak gunung di atas apartemen no.3
        float ph=h*0.052f;
        int pole=0xFF3A4046;
        // socket + pelat pangkal tertanam di punggungan gunung
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(0xFF2A2E34,255));
        tmpRect.set(x-w*0.011f,y-h*0.0035f,x+w*0.011f,y+h*0.0025f);
        c.drawOval(tmpRect,p);
        superLine(c,x-w*0.009f,y+h*0.001f,x,y-ph*0.30f,pole,200,
            Math.max(1f,w*0.0022f));
        superLine(c,x+w*0.009f,y+h*0.001f,x,y-ph*0.30f,pole,200,
            Math.max(1f,w*0.0022f));
        superLine(c,x,y,x,y-ph,pole,255,
            Math.max(2f,w*0.0042f));
        float kmh=windKmh()+(float)Math.max(0,
            (simWindKmh425>=0?windKmh()*0.45
            :Weather.windGust(ctx)-windKmh()))*0.35f;
        float wf=clamp01(kmh/42f); // 0 tenang..1 badai
        float east=windEast();
        float dir=east>=0?1f:-1f;
        float fore=0.35f+0.65f*Math.abs(east);
        float len=w*(0.026f+0.056f*wf)*fore;
        float droop=(1f-wf)*(1f-wf)*h*0.027f;
        float mx=x, my=y-ph;
        int seg=5;
        float px=mx, py=my;
        for(int k=0;k<seg;k++){
            float f0=k/(float)seg, f1=(k+1)/(float)seg;
            float wave0=(float)Math.sin(nowMs/420.0
                -f0*5.2)*(1.2f+4.2f*wf)*f0;
            float wave1=(float)Math.sin(nowMs/420.0
                -f1*5.2)*(1.2f+4.2f*wf)*f1;
            float nx2=mx+dir*len*f1;
            float ny2=my+droop*f1*f1+wave1;
            float r0=h*(0.0080f-0.0052f*f0);
            float r1=h*(0.0080f-0.0052f*f1);
            float py0=my+droop*f0*f0+wave0;
            poly383(c,new float[]{px,py0-r0,nx2,ny2-r1,
                nx2,ny2+r1,px,py0+r0},
                k%2==0?0xFFF2762E:0xFFF6F2EA,255);
            px=nx2; py=ny2;
        }
        // mulut windsock: cincin + finial emas di ujung tiang
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.2f,w*0.0026f));
        p.setColor(alpha(pole,255));
        tmpRect.set(mx-w*0.0036f,my-h*0.0080f,
            mx+w*0.0036f,my+h*0.0080f);
        c.drawOval(tmpRect,p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(0xFFF2B740,255));
        c.drawCircle(x,y-ph-h*0.0028f,w*0.0034f,p);
    }
    /** v4.0.16 cerobong asap 5 blok apartemen Seoul: bangunan
     *  fisik di tengah atap tiap blok, digambar sepanjang tahun
     *  (sebelumnya badan cerobong ikut di dalam fungsi asap
     *  musim dingin sehingga hilang di musim lain). Warna
     *  mengikuti cahaya: siang slate terang, senja rim hangat
     *  tipis, malam biru-abu tidak hitam pekat, kabut memudarkan
     *  kontras. Z-order sesudah overlay area bawah (di atas
     *  atap), sebelum salju/asap musim dingin yang menutupinya
     *  sebagian secara wajar. */
    private void drawApartmentChimneys416(Canvas c,int w,int h,
                                          float t,double elev){
        // v4.0.21 kelima cerobong di tepi KIRI ujung atap tiap
        // blok (permintaan Wahyu), bukan di tengah atap
        float[][] roofs={{0.030f,0.633f},{0.184f,0.613f},
                         {0.340f,0.647f},{0.462f,0.621f},
                         {0.610f,0.649f}};
        float sil=(float)LiveLogic.namsanSilhouette409(elev);
        float fogF=Math.max(0f,Math.min(1f,smoothFogF));
        int body=lerpColor(0xFF36434F,0xFF5A6B78,clamp01(t)); // v4.0.17 menyatu atap/langit
        body=lerpColor(body,0xFF5E4A52,0.45f*sil);
        body=lerpColor(body,0xFF9FB0B8,0.45f*fogF);
        int cap=lerpColor(0xFF222C38,0xFF3E4A58,clamp01(t));
        cap=lerpColor(cap,0xFF8A9AA6,0.45f*fogF);
        int hi=lerpColor(0xFF4A5A6E,0xFF7E8FA0,clamp01(t));
        hi=lerpColor(hi,0xFFFFB878,0.55f*sil);
        for(float[] r:roofs){
            float bx=w*r[0], by=h*r[1];
            // v4.0.17 cerobong menyatu: badan trapesium ramping
            // ke atas, pangkal melebar menyatu garis atap,
            // bayangan kontak lembut, cap membulat tipis,
            // highlight satu sisi sangat halus (bukan kotak
            // tempelan kasar).
            drawWisp(c,bx,by+h*0.0015f,w*0.026f,h*0.0035f,
                0xFF101A24,90);
            poly383(c,new float[]{bx-w*0.0068f,by,bx-w*0.0048f,
                by-h*0.0105f,bx+w*0.0048f,by-h*0.0105f,
                bx+w*0.0068f,by},body,238);
            poly383(c,new float[]{bx-w*0.0068f,by,bx-w*0.0048f,
                by-h*0.0105f,bx-w*0.0028f,by-h*0.0105f,
                bx-w*0.0042f,by},hi,120);
            poly383(c,new float[]{bx+w*0.0032f,by-h*0.0105f,
                bx+w*0.0048f,by-h*0.0105f,bx+w*0.0068f,by,
                bx+w*0.0046f,by},cap,110);
            // cap tipis membulat + lubang gelap kecil menyatu
            p.setStyle(Paint.Style.FILL); p.setColor(alpha(cap,242));
            tmpRect.set(bx-w*0.0062f,by-h*0.0126f,bx+w*0.0062f,
                by-h*0.0098f);
            c.drawRoundRect(tmpRect,w*0.0028f,h*0.0016f,p);
            p.setColor(alpha(0xFF141C26,205));
            tmpRect.set(bx-w*0.0032f,by-h*0.0124f,bx+w*0.0032f,
                by-h*0.0112f);
            c.drawRoundRect(tmpRect,w*0.0016f,h*0.0008f,p);
            // garis pangkal menyatu atap
            superLine(c,bx-w*0.0085f,by,bx+w*0.0085f,by,cap,150,
                Math.max(1f,h*0.0016f));
        }
    }
    /** v3.6.4 salju tipis Korea musim dingin: lapisan putih tipis
     *  tak rata di atap tiap apartemen Seoul (di bawah cerobong asap
     *  pemanas yang dipertahankan persis), di permukaan teras batu
     *  Namsan + anak tangga sisi, dan (di drawKoreaBranch) di sisi
     *  atas cabang-cabang atas ranting sakura. Sengaja TANPA jejak
     *  kaki salju di jalan, TANPA danau membeku, TANPA jendela
     *  berembun, TANPA pantulan lampu salju. Posisi atap/teras dari
     *  aset KR.webp, alpha mengikuti siang/malam (dayF). */
    private void drawWinterSnow364(Canvas c,int w,int h,float dayF){
        // atap apartemen: x0,x1,y atap (cerobong di sisi kiri, v4.0.20)
        float[][] roofs={{0.016f,0.152f,0.6335f},{0.170f,0.308f,0.6135f},
                         {0.326f,0.430f,0.6475f},{0.448f,0.578f,0.6215f},
                         {0.596f,0.700f,0.6495f}};
        // v4.0.16 bibir salju atap mengikuti akumulasi 0..1
        float accum=clamp01(Math.max(snowAccum<0f?0f:snowAccum,
            0.45f));
        for(int b=0;b<roofs.length;b++){
            float x0=w*roofs[b][0], x1=w*roofs[b][1], y=h*roofs[b][2];
            // lapisan tipis tak rata: segmen-segmen dengan tebal
            // beda; segmen kiri dilewati agar tidak menimpa
            // cerobong asap di sisi kiri atap (v4.0.20)
            int n=9;
            for(int i=0;i<n;i++){
                if(i==0)continue;
                double h1=Math.abs(Math.sin((b*17+i*31)*127.1)
                    *43758.5453)%1.0;
                float sx0=x0+(x1-x0)*i/n, sx1=x0+(x1-x0)*(i+1)/n;
                float th=h*(0.0012f+0.0034f*accum*(float)(0.5+h1));
                p.setColor(alpha(0xFFF4FAFF,
                    (int)((42+118*accum*h1)*dayF)));
                tmpRect.set(sx0,y-th,sx1+1f,y+h*0.0008f);
                c.drawRect(tmpRect,p);
            }
            // garis terang tepi atap + tetesan salju kecil di sudut
            superLine(c,x0,y-h*0.0042f,x0+(x1-x0)*0.10f-w*0.009f,
                y-h*0.0042f,0xFFFFFFFF,
                (int)(130*accum*dayF),Math.max(1f,h*0.0016f));
            superLine(c,x0+(x1-x0)*0.10f+w*0.009f,y-h*0.0042f,x1,
                y-h*0.0042f,0xFFFFFFFF,
                (int)(130*accum*dayF),Math.max(1f,h*0.0016f));
            superLine(c,x0+w*0.004f,y,x0+w*0.004f,y+h*0.006f,
                0xFFEAF4FB,(int)(90*dayF),Math.max(1f,w*0.0022f));
            superLine(c,x1-w*0.004f,y,x1-w*0.004f,y+h*0.005f,
                0xFFEAF4FB,(int)(80*dayF),Math.max(1f,w*0.0022f));
        }
        // teras batu Namsan: salju tipis di permukaan datar teras
        // (slab di bawah gedung dasar) + bibir depan teras
        float tx0=w*0.688f, tx1=w*0.968f, ty=h*0.798f;
        int n=14;
        for(int i=0;i<n;i++){
            double h1=Math.abs(Math.sin((i*41+7)*311.7)*12543.123)%1.0;
            float sx0=tx0+(tx1-tx0)*i/n, sx1=tx0+(tx1-tx0)*(i+1)/n;
            float th=h*(0.0026f+0.0030f*(float)h1);
            p.setColor(alpha(0xFFF4FAFF,(int)((140+75*h1)*dayF)));
            tmpRect.set(sx0,ty-th,sx1+1f,ty+h*0.001f);
            c.drawRect(tmpRect,p);
        }
        superLine(c,tx0,ty-h*0.0052f,tx1,ty-h*0.0052f,0xFFFFFFFF,
            (int)(110*dayF),Math.max(1f,h*0.0016f));
        // anak tangga sisi kiri teras: salju di tiap pijakan
        for(int i=0;i<4;i++){
            float sx=w*(0.688f-0.016f*i), sy=h*(0.798f+0.011f*i);
            superLine(c,sx-w*0.015f,sy-h*0.0035f,sx,sy-h*0.0035f,
                0xFFF4FAFF,(int)(150*dayF),Math.max(1.1f,h*0.0022f));
        }
        // atap gedung dasar Namsan: garis salju tipis di tepi atas
        superLine(c,w*0.728f,h*0.7145f,w*0.940f,h*0.7145f,0xFFF4FAFF,
            (int)(130*dayF),Math.max(1.1f,h*0.0024f));
    }
    /** v3.6.3 asap pemanas apartemen Korea musim dingin: cerobong
     *  kecil di atap tiap gedung apartemen Seoul, kepulan uap/asap
     *  putih keabu-abuan naik pelan, membesar & memudar, tertiup
     *  angin asli (windEast + hembusan) — penanda musim dingin,
     *  halus tidak ramai. Posisi atap dari aset KR.webp. */
    private void drawHeatingSmoke363(Canvas c,int w,int h,long nowMs,
                                     float dayF){
        // v4.0.21 kelima cerobong di tepi KIRI ujung atap tiap
        // blok (permintaan Wahyu), bukan di tengah atap
        float[][] roofs={{0.030f,0.633f},{0.184f,0.613f},
                         {0.340f,0.647f},{0.462f,0.621f},
                         {0.610f,0.649f}};
        float drift=windEast()*(0.35f+0.65f*windFactor());
        for(int b=0;b<roofs.length;b++){
            float bx=w*roofs[b][0], by=h*roofs[b][1];
            // badan cerobong digambar sepanjang tahun oleh
            // drawApartmentChimneys416; di sini hanya bibir
            // salju musiman di atas cap + kepulan asap pemanas
            p.setColor(alpha(0xFFF4FAFF,(int)(165*dayF)));
            tmpRect.set(bx-w*0.0062f,by-h*0.0132f,bx+w*0.0062f,by-h*0.0110f);
            c.drawRoundRect(tmpRect,w*0.0028f,h*0.0012f,p);
            for(int i=0;i<7;i++){
                double ph=((nowMs/9000.0)+i/7.0+b*0.37)%1.0;
                float rise=(float)ph*h*0.085f;
                float sway=(float)Math.sin(nowMs/2400.0+i*1.9+b*2.7)
                    *w*0.006f*(float)ph;
                float x=bx+drift*w*0.075f*(float)ph+sway;
                float y=by-h*0.014f-rise;
                float r=w*(0.006f+0.024f*(float)ph);
                int a=(int)(38*dayF*(1.0-ph)*(0.35+0.65*Math.min(1.0,ph*4))); // v4.0.17 kepulan lembut
                if(a<=3)continue;
                // kepulan helai patah-patah (bukan oval lonjong utuh)
                drawWisp(c,x,y,r*2.6f,r*0.85f,0xFFF2F6FA,a);
                drawWisp(c,x+r*0.5f,y-r*0.35f,r*1.8f,r*0.65f,
                         0xFFDCE6F0,(int)(a*0.7f));
            }
        }
    }
    private void drawSuperJapan361(Canvas c,int w,int h,long nowMs,float t,
                                   double elev,float night,String season){
        float dayF=0.35f+0.65f*t;
        // v3.7.4 bentuk+salju+tekstur Fuji seperti referensi
        // Wahyu: kerucut lebar puncak sempit terpotong kecil,
        // tudung salju besar putih sisi kiri / biru muda sisi
        // kanan, garis salju bergerigi asimetris lidah menjuntai
        // ke badan biru gelap; alur lereng hanya 6, jarak tidak
        // rata, alpha sangat rendah. Torii tidak diubah.
        float[][] gully={{0.285f,0.150f,0.840f,1},{0.360f,0.245f,0.888f,0},
            {0.440f,0.360f,0.862f,1},{0.525f,0.545f,0.892f,0},
            {0.585f,0.645f,0.848f,1},{0.660f,0.770f,0.880f,0},
            {0.730f,0.875f,0.836f,1}};
        for(float[] g:gully){
            float yTop=h*(g[0]<0.5f?0.782f:0.764f);
            superLine(c,w*g[0],yTop,w*g[1],h*g[2],
                g[3]==0?0xFFE8F0F6:0xFF24384C,
                (int)((g[3]==0?13:15)*dayF),Math.max(1f,w*0.0016f));
        }
        // (15) torii kayu lebih detail: serat vertikal tipis di tiang
        // + tepi terang kasagi, mengikuti posisi torii aset.
        for(float fx:new float[]{0.407f,0.593f}){
            for(int i=-1;i<=1;i++)
                superLine(c,w*fx+i*w*0.008f,h*0.815f,
                    w*fx+i*w*0.009f,h*0.905f,0xFF7E1F18,
                    (int)(44*dayF),Math.max(0.9f,w*0.0015f));
        }
        superLine(c,w*0.330f,h*0.782f,w*0.670f,h*0.782f,
            0xFFFFD9C4,(int)(36*dayF),Math.max(1f,h*0.0016f));
        // (16) danau pantulan lebih halus: segmen mikro tambahan di
        // bawah torii/Fuji (pantulan utama tetap drawLakeReflectionJP).
        c.save(); c.clipRect(0,h*0.912f,w,h);
        for(int i=0;i<26;i++){
            double h1=Math.abs(Math.sin(i*127.1)*43758.5453)%1.0;
            float fy=(float)(Math.abs(Math.sin(i*311.7)*12543.123)%1.0);
            float x=w*(0.18f+0.64f*(float)h1)
                +(float)Math.sin(nowMs/1600.0+i*2.3)*w*0.006f;
            float y=h*(0.918f+0.070f*fy);
            float len=w*(0.014f+0.030f*fy);
            superLine(c,x-len/2f,y,x+len/2f,y,
                i%3==0?0xFFD65A4A:0xFFDFF2FA,
                (int)(36*dayF*(1f-fy*0.5f)),Math.max(1f,h*0.0016f));
        }
        c.restore();
        // (8) bayangan pohon lebih natural: kontak + arah matahari.
        if(elev>0.04){
            float dir=sunProg<0.5?1f:-1f;
            drawWisp(c,w*(0.145f+dir*0.035f),h*0.905f,w*0.24f,h*0.011f,
                0xFF10222E,(int)(42*dayF*(1f-Math.max(0f,smoothCloudF))));
        }
        // (9) lentera lebih hidup: bingkai jendela + inti api kecil
        // (kedip angin utama tetap di drawOneScene).
        if(night>0.03f){
            float ox=w*0.884f, oy=h*0.889f;
            float fl=0.82f+0.18f*(float)Math.sin(nowMs/420.0)
                +0.10f*gustNoise(nowMs,11.0)*windFactor();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f,w*0.0022f));
            p.setColor(alpha(0xFF3A2E22,(int)(150*night)));
            tmpRect.set(ox-w*0.020f,oy-h*0.011f,ox+w*0.020f,oy+h*0.011f);
            c.drawRoundRect(tmpRect,w*0.004f,w*0.004f,p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFFFF2DC,(int)(210*night*fl)));
            c.drawCircle(ox,oy,Math.max(1.6f,w*0.0045f*fl),p);
        }
        pineDetail(c,w,h,0.02f,0.98f,0.855f,0.905f,26,dayF,37);      // 11
        drawDetailJapan365(c,w,h,nowMs,t,elev,night,season);
        if(season.equals("winter"))
            drawWinterTrees363(c,w,h,dayF,0.845f,0.912f,43,1.0f);
    }
    // ===== v4.0.32 Mercusuar KONSEP SENJA =====
    // Wahyu 2026-12-19: ubah semua konsep Mercusuar,
    // hapus desain lama, seperti gambar senjanya:
    // mercusuar putih kubah biru di karang cokelat,
    // dermaga kayu, perahu layar merah, awan oranye
    // berlapis. Pondok/padang aster/gunung belakang/
    // mercusuar oranye-putih DIBUANG TOTAL dari kode.
    // Bendera tinggi, windsock, teplok+petromaks+
    // lampu badai di dermaga, motif 21 hari libur
    // Indonesia tetap interaktif; Nyepi lampu padam.
    private final Path mercPath432=new Path();
    // v4.0.37 audit crash v4.0.36: cache Picture statis
    // Mercusuar DIBUANG. Jalur beginRecording/drawPicture
    // itu belum pernah terbukti jalan di HP Wahyu (v4.0.32
    // crash manifest sebelum scene ini sempat tampil,
    // v4.0.33 memakai aset model), dan menggambar Picture
    // ke canvas hardware pratinjau/wallpaper adalah jalur
    // native yang tidak tertangkap try/catch Java. Bagian
    // statis kini digambar langsung tiap frame seperti
    // scene lain; elemen hidup tidak berubah.
    private int shade432(int col,float night,float wet){
        // v4.0.32 halus-2: palet dilembutkan semua — jenuh
        // diturunkan ke abu luminance + kabut atmosfer hangat,
        // supaya tidak ada bidang warna mentah/kartun.
        int lum=(int)(0.30f*Color.red(col)+0.59f*Color.green(col)
            +0.11f*Color.blue(col));
        // palet harmonis ala scene Korea: jenuh diturunkan
        // supaya bidang menyatu cahaya, tidak kartun
        int c=lerpColor(col,Color.rgb(lum,lum,lum),0.24f);
        c=lerpColor(c,0xFFFFE2C4,0.04f*(1f-night));
        c=lerpColor(c,0xFF7E8B8C,wet*0.18f);
        return lerpColor(c,0xFF0E1D2A,night*0.60f);
    }
    /** Bidang lembut bergradasi vertikal (terang atas ->
     *  teduh bawah), pengganti isian datar satu warna. */
    private void grad432(Canvas c,float y0,float y1,int col,int a){
        p.setStyle(Paint.Style.FILL); p.setDither(true);
        p.setShader(new LinearGradient(0,y0,0,Math.max(y0+1f,y1),
            new int[]{alpha(lerpColor(col,0xFFFFFFFF,0.16f),a),
                alpha(col,a),
                alpha(lerpColor(col,0xFF14242E,0.20f),a)},
            new float[]{0f,0.45f,1f},Shader.TileMode.CLAMP));
    }
    private void fill432(Canvas c,int col,int a){
        // v4.0.37: JANGAN return sebelum menyetel Paint —
        // pemanggil langsung drawPath sesudahnya, Paint basi
        // (style stroke/shader sisa) ikut menggambar.
        p.setStyle(Paint.Style.FILL); p.setShader(null);
        p.setColor(alpha(col,Math.max(0,Math.min(255,a))));
    }
    /** Gumpalan organik halus (tajuk/semak/karang): kurva
     *  tertutup lewat titik tengah, tanpa sudut kaku. */
    private void blob432(Canvas c,float cx,float cy,float rx,
                         float ry,int col,int a,float seed){
        if(a<=2)return;
        // v4.0.32 halus-2: tepi difeather tiga lapis alpha
        // menurun + inti bergradasi, tidak ada siluet keras.
        for(int layer=0;layer<3;layer++){
            float sc=layer==0?1.14f:layer==1?1.06f:1f;
            int la=layer==0?(int)(a*0.22f)
                :layer==1?(int)(a*0.42f):a;
            int n=14; float[] xs=new float[n], ys=new float[n];
            for(int i=0;i<n;i++){
                double ang=i/(double)n*2.0*Math.PI;
                double r=1.0+0.11*Math.sin(ang*3+seed)
                    +0.055*Math.sin(ang*5+seed*1.7)
                    +0.03*Math.sin(ang*8+seed*2.3);
                xs[i]=cx+(float)(Math.cos(ang)*rx*sc*r);
                ys[i]=cy+(float)(Math.sin(ang)*ry*sc*r);
            }
            mercPath432.reset();
            mercPath432.moveTo((xs[n-1]+xs[0])/2f,
                (ys[n-1]+ys[0])/2f);
            for(int i=0;i<n;i++){
                int j=(i+1)%n;
                mercPath432.quadTo(xs[i],ys[i],
                    (xs[i]+xs[j])/2f,(ys[i]+ys[j])/2f);
            }
            mercPath432.close();
            if(layer==2)grad432(c,cy-ry,cy+ry,col,la);
            else fill432(c,col,la);
            c.drawPath(mercPath432,p);
            p.setShader(null); p.setDither(false);
        }
    }
    private void rr432(Canvas c,float x0,float y0,float x1,
                       float y1,float rad,int col,int a){
        if(a<=2)return;
        if(y1-y0>7f)grad432(c,y0,y1,col,a); else fill432(c,col,a);
        tmpRect.set(x0,y0,x1,y1);
        c.drawRoundRect(tmpRect,rad,rad,p);
        p.setShader(null); p.setDither(false);
    }
    private void oval432(Canvas c,float cx,float cy,float rx,
                         float ry,int col,int a){
        if(a<=2)return;
        if(ry>5f)grad432(c,cy-ry,cy+ry,col,a);
        else fill432(c,col,a);
        tmpRect.set(cx-rx,cy-ry,cx+rx,cy+ry);
        c.drawOval(tmpRect,p);
        p.setShader(null); p.setDither(false);
    }
    /** Awan berlapis membingkai langit (gambar senja
     *  Wahyu): tiga lapis gumpalan scallop bergeser,
     *  belakang gelap mauve, muka oranye, bibir bawah
     *  kena cahaya. Hanyut ikut angin asli. */
    private void cloudBank432(Canvas c,int w,int h,
            float cx,float cy,float sx,float sy,
            int col,int hi,float night,float seed,int alpha){
        if(alpha<=2)return;
        for(int layer=0;layer<3;layer++){
            float scale=layer==0?1f:layer==1?0.94f:0.80f;
            float dy=(layer==0?-0.18f:layer==1?0.10f:0.34f)*sy;
            int cc=layer==0?lerpColor(col,0xFF2E223E,0.38f)
                :layer==1?col:lerpColor(col,hi,0.45f);
            int a=layer==0?(int)(alpha*0.55f):layer==1?alpha:(int)(alpha*0.7f);
            for(int i=0;i<7;i++){
                float f=i/6f;
                double hh=Math.abs(Math.sin(seed*37.7+i*91.7)
                    *43758.5453)%1.0;
                float x=cx+(f-0.5f)*2f*sx*scale;
                float y=cy+dy+(float)Math.sin(f*Math.PI)
                    *-sy*0.55f+(float)(hh-0.5)*sy*0.20f;
                float r=sx*(0.36f-0.15f*Math.abs(f-0.5f)*2f)
                    +(float)hh*sx*0.05f;
                oval432(c,x,y,r,r*0.46f,cc,a);
            }
        }
        // ekor wispy menyamping
        for(int sgn=-1;sgn<=1;sgn+=2)
            poly383(c,new float[]{cx+sgn*sx*0.82f,cy+sy*0.18f,
                cx+sgn*sx*1.28f,cy+sy*0.34f,
                cx+sgn*sx*0.80f,cy+sy*0.48f},
                lerpColor(col,hi,0.3f),(int)(alpha*0.8f));
    }
    /** Tebing batu berfaset slate (prompt detail Wahyu
     *  2026-12-19): sudut ditumpulkan kurva quad, bidang
     *  sorot/teduh besar, tanpa poligon bergerigi. */
    private void rock432(Canvas c,int w,int h,float[][] pts,
            int base,float night,float wet,float seed){
        int n=pts.length; float cx=0,cy=0;
        for(int i=0;i<n;i++){cx+=pts[i][0];cy+=pts[i][1];}
        cx=cx/n*w; cy=cy/n*h;
        mercPath432.reset();
        for(int i=0;i<n;i++){
            float[] p0=pts[i],p1=pts[(i+1)%n];
            float ax=w*(p0[0]*0.82f+p1[0]*0.18f);
            float ay=h*(p0[1]*0.82f+p1[1]*0.18f);
            float bx=w*(p0[0]*0.18f+p1[0]*0.82f);
            float by=h*(p0[1]*0.18f+p1[1]*0.82f);
            if(i==0)mercPath432.moveTo(ax,ay);
            else mercPath432.quadTo(w*p0[0],h*p0[1],ax,ay);
            mercPath432.lineTo(bx,by);
        }
        mercPath432.close();
        grad432(c,cy-h*0.06f,cy+h*0.06f,
            shade432(base,night,wet),255);
        c.drawPath(mercPath432,p);
        p.setShader(null); p.setDither(false);
        c.save(); c.clipPath(mercPath432);
        poly383(c,new float[]{w*pts[0][0],h*pts[0][1],
            w*pts[1][0],h*pts[1][1],cx,cy},
            shade432(lerpColor(base,0xFFE8F0E2,0.30f),
            night,wet),110);
        int m=n/2;
        poly383(c,new float[]{cx,cy,w*pts[m][0],h*pts[m][1],
            w*pts[(m+1)%n][0],h*pts[(m+1)%n][1],
            w*pts[n-1][0],h*pts[n-1][1]},
            shade432(lerpColor(base,0xFF10181E,0.34f),
            night,wet),115);
        c.restore();
        superLine(c,w*pts[0][0],h*pts[0][1],
            w*pts[1][0],h*pts[1][1],
            shade432(lerpColor(base,0xFFF2F6E8,0.45f),
            night,wet),170,Math.max(1.4f,w*0.0034f));
    }
    /** Foam ribbon halus (prompt detail Wahyu): pita
     *  buih putih menyatu menghantam kaki tebing, tepi
     *  scallop kurva quad datang-pergi ikut angin+cuaca.
     *  Titik confetti/percik berbintik DIBUANG. */
    private void foam432(Canvas c,int w,int h,long nowMs,
            float cx,float cy,float sx,float sy,
            float night,float wet,float seed,int alpha){
        float wf=windFactor();
        float surge=(float)Math.sin(nowMs/(3000.0-1500.0*wf)
            +seed*2.1)*(0.35f+wf);
        float reach=sx*(0.92f+0.10f*surge);
        int col=shade432(0xFFF4FAF8,night*0.5f,wet);
        int shd=shade432(0xFF9FC4D2,night*0.5f,wet);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        for(int layer=0;layer<3;layer++){
            float f=layer/2f;
            float topY=cy-sy*(0.55f-0.55f*f)
                +surge*sy*0.18f;
            mercPath432.reset();
            int seg=9;
            for(int i2=0;i2<=seg;i2++){
                float fx=i2/(float)seg;
                float x=cx-reach+2f*reach*fx;
                float y=topY+(float)Math.sin(fx*Math.PI*3f
                    +seed+nowMs/(2400.0-1000.0*wf))
                    *sy*0.22f
                    -(float)Math.sin(fx*Math.PI)*sy*0.30f;
                if(i2==0)mercPath432.moveTo(x,y);
                else{
                    float px=cx-reach+2f*reach*(fx-0.5f/seg);
                    mercPath432.quadTo(px,y-sy*0.30f,x,y);
                }
            }
            p.setStrokeWidth(Math.max(1.6f,
                h*(0.0052f-0.0016f*f)));
            p.setColor(alpha(layer==0?col:shd,
                (int)(alpha*(layer==0?0.62f:0.30f-0.10f*f))));
            c.drawPath(mercPath432,p);
        }
        // bibir scallop terang di garis hantaman
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(1.5f,h*0.0034f));
        p.setColor(alpha(col,(int)(alpha*0.8f)));
        for(int i=0;i<7;i++){
            if(i==2||i==5)continue; // celah, bukan pita padat
            float fx=i/6f;
            float x=cx-reach*0.92f+reach*1.84f*fx;
            float y=cy-sy*0.42f+surge*sy*0.18f
                -(float)Math.sin(fx*Math.PI)*sy*0.30f;
            float r=sx*0.13f;
            tmpRect.set(x-r,y-r*0.42f,x+r,y+r*0.42f);
            c.drawArc(tmpRect,195f,150f,false,p);
        }
        p.setStyle(Paint.Style.FILL);
    }
    /** Teplok + petromaks + lampu badai tergantung di
     *  cottage penjaga: api miring +
     *  kedip ikut angin asli, menyala senja/malam,
     *  padam siang dan padam total Nyepi (lampF=0). */
    private void pierLamps432(Canvas c,int w,int h,
            long nowMs,float night,float wet,float lampF){
        float wf=windFactor();
        float gust=(float)gustNoise(nowMs,7.7);
        float[][] lamps={{0.695f,0.672f},{0.845f,0.672f},
            {0.770f,0.640f}};
        for(int i=0;i<lamps.length;i++){
            float lx=w*lamps[i][0]
                +(float)Math.sin(nowMs/2100.0+i*1.7)
                    *w*0.0022f*(0.3f+wf)
                +windEast()*wf*w*0.002f;
            float ly=h*lamps[i][1];
            float fl=(float)LiveLogic.oilLampFlicker431(
                nowMs,i,wf,gust);
            if(lampF>0.03f)
                drawFeatherGlow(c,lx,ly,w*0.035f,0xFFFFBE6E,
                    lampF*fl);
            superLine(c,lx,ly-h*0.016f,lx,ly-h*0.006f,
                shade432(0xFF282420,night,wet),255,
                Math.max(1.2f,w*0.0028f));
            rr432(c,lx-w*0.008f,ly-h*0.006f,lx+w*0.008f,
                ly+h*0.010f,w*0.002f,
                shade432(lampF>0.2f?0xFFFFBE64:0xFF5A6064,
                night*0.3f,wet),255);
            if(lampF>0.03f){
                float lean=windEast()*wf*w*0.003f;
                oval432(c,lx+lean,ly+h*0.001f,w*0.0032f,
                    h*0.0045f*fl,0xFFFFE6AA,
                    (int)(245*lampF));
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.1f,w*0.0024f));
            p.setColor(alpha(shade432(0xFF282420,night,wet),
                255));
            tmpRect.set(lx-w*0.008f,ly-h*0.006f,
                lx+w*0.008f,ly+h*0.010f);
            c.drawRoundRect(tmpRect,w*0.002f,w*0.002f,p);
            p.setStyle(Paint.Style.FILL);
        }
    }
    private void flag432(Canvas c,int w,int h,float x,float topY,
            float scale,long nowMs,float night,float dim,
            boolean half){
        float wf=windFactor();
        float gust=gustNoise(nowMs,7.7);
        float fy=topY+(half?h*0.050f*scale:h*0.005f*scale);
        float dir=windEast()>=0?1f:-1f;
        float amp=Math.min(1f,0.18f+0.82f*wf
            +Math.abs(gust)*0.14f*wf);
        double waveT=nowMs/(760.0-430.0*wf);
        float waveA=h*0.0045f*scale*(0.55f+0.75f*wf);
        for(int half2=0;half2<2;half2++){
            mercPath432.reset();
            for(int si=0;si<=10;si++){
                float sf=si/10f;
                float px=x+dir*w*0.052f*scale*sf*amp;
                float py=fy+half2*h*0.015f*scale
                    +(float)Math.sin(waveT-sf*5.4+x*8f)
                        *waveA*sf*amp
                    +(1f-amp)*h*0.020f*scale*sf*sf;
                if(si==0)mercPath432.moveTo(px,py);
                else mercPath432.lineTo(px,py);
            }
            for(int si=10;si>=0;si--){
                float sf=si/10f;
                float px=x+dir*w*0.052f*scale*sf*amp;
                float py=fy+(half2+1)*h*0.015f*scale
                    +(float)Math.sin(waveT-sf*5.4+x*8f+0.5)
                        *waveA*sf*amp
                    +(1f-amp)*h*0.020f*scale*sf*sf;
                mercPath432.lineTo(px,py);
            }
            mercPath432.close();
            fill432(c,shade432(half2==0?0xFFD63A32:0xFFF6F2E8,
                night,0f),(int)(255*dim));
            c.drawPath(mercPath432,p);
        }
    }
    /** Windsock merah-putih Mercusuar (prompt detail
     *  Wahyu 2026-12-19) kiri mercusuar x0,485: kerucut
     *  berkibar ARAH ANGIN ASLI (windEast), panjang+
     *  tegak mengikuti kecepatan+gust asli/simulasi,
     *  tenang terkulai, badai lurus bergetar, gelombang
     *  menjalar di badan kerucut. */
    private void windsock432(Canvas c,int w,int h,long nowMs,
            float night,float wet){
        float x=w*0.485f, baseY=h*0.708f, topY=h*0.580f;
        int pole=shade432(0xFF3A4046,night,wet);
        oval432(c,x,baseY+h*0.003f,w*0.020f,h*0.005f,
            0xFF10222E,(int)(70*(1f-night*0.4f)));
        superLine(c,x-w*0.016f,baseY,x,baseY-h*0.034f,pole,
            210,Math.max(1.2f,w*0.0028f));
        superLine(c,x+w*0.016f,baseY,x,baseY-h*0.034f,pole,
            210,Math.max(1.2f,w*0.0028f));
        superLine(c,x,baseY,x,topY,pole,255,
            Math.max(2f,w*0.0045f));
        float kmh=windKmh()+(float)Math.max(0,
            (simWindKmh425>=0?windKmh()*0.45
            :Weather.windGust(ctx)-windKmh()))*0.35f;
        float wf=clamp01(kmh/42f);
        float east=windEast();
        float dir=east>=0?1f:-1f;
        float fore=0.35f+0.65f*Math.abs(east);
        float len=w*(0.036f+0.042f*wf)*fore;
        float droop=(1f-wf)*(1f-wf)*h*0.030f;
        int seg=5;
        float px=x, py=topY;
        for(int k=0;k<seg;k++){
            float f0=k/(float)seg, f1=(k+1)/(float)seg;
            float wave0=(float)Math.sin(nowMs/420.0
                -f0*5.2)*(1.2f+4.2f*wf)*f0;
            float wave1=(float)Math.sin(nowMs/420.0
                -f1*5.2)*(1.2f+4.2f*wf)*f1;
            float nx2=x+dir*len*f1;
            float ny2=topY+droop*f1*f1+wave1;
            float r0=h*(0.0115f-0.0078f*f0);
            float r1=h*(0.0115f-0.0078f*f1);
            float py0=topY+droop*f0*f0+wave0;
            poly383(c,new float[]{px,py0-r0,nx2,ny2-r1,
                nx2,ny2+r1,px,py0+r0},
                shade432(k%2==0?0xFFD63A32:0xFFF6F2EA,
                    night*0.55f,wet),255);
            px=nx2; py=ny2;
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.4f,w*0.003f));
        p.setColor(alpha(pole,255));
        tmpRect.set(x-w*0.004f,topY-h*0.0115f,
            x+w*0.004f,topY+h*0.0115f);
        c.drawOval(tmpRect,p);
        p.setStyle(Paint.Style.FILL);
        oval432(c,x,topY-h*0.013f,w*0.004f,h*0.0035f,
            shade432(0xFFF2B740,night*0.4f,wet),255);
    }
    /** Mercusuar prompt detail Wahyu 2026-12-19
     *  (154360): bawah putih bersih, atas merah-
     *  terakota, 2 jendela kecil vertikal, galeri
     *  balkon hitam tegas, kubah lancip hitam, ruang
     *  lentera kaca. Sorot: redup pagi/sore, dua
     *  berkas volumetric berputar halus malam
     *  (Nyepi redup sangat lembut). */
    /** Sorot dua berkas volumetric berputar halus
     *  per frame (di luar cache statis). */
    private void beam432(Canvas c,int w,int h,long nowMs,
            float lampF){
        float cx=w*0.600f;
        if(lampF>0.02f){
            double rot=LiveLogic.lighthouseBeam431(nowMs);
            float ly=h*0.352f;
            for(int side=0;side<2;side++){
                float dir=side==0?-1f:1f;
                float str=side==0?(float)rot:1f-(float)rot;
                float len=w*0.58f*(0.45f+0.55f*str);
                float ex=cx+dir*len;
                float tilt=(float)Math.sin(nowMs/9000.0)
                    *h*0.035f*dir;
                for(int i=0;i<10;i++){
                    float f=i/9f;
                    float spread=h*(0.008f+0.040f*f)
                        *(0.5f+0.5f*str);
                    mercPath432.reset();
                    mercPath432.moveTo(cx,ly);
                    mercPath432.quadTo(cx+dir*len*0.55f,
                        ly+h*0.012f-spread*0.55f,
                        ex,ly+tilt+h*0.016f-spread);
                    mercPath432.lineTo(ex,ly+tilt+h*0.016f+spread);
                    mercPath432.quadTo(cx+dir*len*0.55f,
                        ly+h*0.012f+spread*0.55f,cx,ly);
                    mercPath432.close();
                    fill432(c,0xFFFFE9A8,(int)((4+11*f)*lampF
                        *(0.2f+0.8f*str)));
                    c.drawPath(mercPath432,p);
                }
            }
        }
    }
    private void lighthouse432(Canvas c,int w,int h,long nowMs,
            float night,float wet,float lampF,String code){
        float cx=w*0.600f;
        // badan menirus: putih bawah, terakota atas
        float[][] bands={{0.400f,0.530f,0xFFC4502E},
            {0.530f,0.712f,0xFFF6F3EC}};
        for(int b=0;b<2;b++){
            float y0=bands[b][0],y1=bands[b][1];
            float hw0=w*(0.052f+0.024f*(y0-0.400f)/0.312f);
            float hw1=w*(0.052f+0.024f*(y1-0.400f)/0.312f);
            mercPath432.reset();
            mercPath432.moveTo(cx-hw0,h*y0);
            mercPath432.lineTo(cx+hw0,h*y0);
            mercPath432.quadTo(cx+hw1*1.01f,h*(y0+y1)/2f,
                cx+hw1,h*y1);
            mercPath432.lineTo(cx-hw1,h*y1);
            mercPath432.quadTo(cx-hw1*1.01f,h*(y0+y1)/2f,
                cx-hw0,h*y0);
            mercPath432.close();
            grad432(c,h*y0,h*y1,shade432((int)bands[b][2],
                night*0.62f,wet),255);
            c.drawPath(mercPath432,p);
            p.setShader(null); p.setDither(false);
            c.save(); c.clipPath(mercPath432);
            polyQuad423(c,cx+hw0*0.35f,h*y0,cx+hw0,h*y0,
                cx+hw1,h*y1,cx+hw1*0.45f,h*y1,
                0xFF2A3444,64);
            polyQuad423(c,cx-hw0,h*y0,cx-hw0*0.62f,h*y0,
                cx-hw1*0.62f,h*y1,cx-hw1,h*y1,
                0xFFFFFFFF,52);
            c.restore();
        }
        // jahitan terakota/putih berbayang tipis
        superLine(c,cx-w*0.062f,h*0.530f,cx+w*0.062f,
            h*0.530f,shade432(0xFF8A4A34,night,wet),150,
            Math.max(1.4f,h*0.003f));
        // 2 jendela kecil vertikal oval gelap
        float[] wins={0.462f,0.600f};
        for(int i=0;i<wins.length;i++)
            oval432(c,cx,h*wins[i],w*0.010f,h*0.013f,
                shade432(lampF>0.45f?0xFFFFC46E:0xFF2E2A26,
                night*0.3f,wet),255);
        // galeri balkon hitam tegas + railing
        oval432(c,cx,h*0.398f,w*0.084f,h*0.014f,
            shade432(0xFF1E2226,night,wet),255);
        for(int i=0;i<15;i++){
            float f=i/14f;
            float x=cx-w*0.080f+w*0.160f*f;
            float y=h*0.392f-(float)Math.sin(f*Math.PI)
                *h*0.004f;
            superLine(c,x,y,x,y-h*0.024f,
                shade432(0xFF1E2226,night,wet),255,
                Math.max(1.4f,w*0.0032f));
        }
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.8f,w*0.004f));
        p.setColor(alpha(shade432(0xFF1E2226,night,wet),255));
        tmpRect.set(cx-w*0.082f,h*0.352f,cx+w*0.082f,
            h*0.392f);
        c.drawArc(tmpRect,180f,180f,false,p);
        p.setStyle(Paint.Style.FILL);
        // ruang lentera kaca menyala hangat
        if(lampF>0.03f)
            drawFeatherGlow(c,cx,h*0.352f,w*0.11f,
                0xFFFFCE78,lampF*1.05f);
        rr432(c,cx-w*0.042f,h*0.330f,cx+w*0.042f,h*0.376f,
            w*0.002f,shade432(lampF>0.2f?0xFFFFDC82
            :0xFFD8E4E2,night*0.3f,wet),255);
        for(int i=-2;i<=2;i++)
            superLine(c,cx+i*w*0.017f,h*0.330f,
                cx+i*w*0.017f,h*0.376f,
                shade432(0xFF1E2226,night,wet),255,
                Math.max(1.4f,w*0.0032f));
        // kubah lancip hitam + finial
        mercPath432.reset();
        mercPath432.moveTo(cx-w*0.056f,h*0.334f);
        mercPath432.quadTo(cx-w*0.030f,h*0.296f,
            cx,h*0.282f);
        mercPath432.quadTo(cx+w*0.030f,h*0.296f,
            cx+w*0.056f,h*0.334f);
        mercPath432.close();
        grad432(c,h*0.282f,h*0.334f,
            shade432(0xFF26262A,night,wet),255);
        c.drawPath(mercPath432,p);
        p.setShader(null); p.setDither(false);
        superLine(c,cx,h*0.282f,cx,h*0.262f,
            shade432(0xFF1E2226,night,wet),255,
            Math.max(1.8f,w*0.004f));
        oval432(c,cx,h*0.282f,w*0.006f,h*0.006f,
            shade432(0xFF1E2226,night,wet),255);
    }
    /** Cottage penjaga (prompt detail Wahyu): dinding
     *  putih, atap pelana abu gelap, cerobong asap
     *  tipis ikut angin, jendela hangat pagi/sore/
     *  malam, teplok+petromaks+lampu badai tetap. */
    private void cottage432(Canvas c,int w,int h,long nowMs,
            float night,float wet,float lampF){
        float x0=w*0.685f,x1=w*0.865f,baseY=h*0.712f;
        float wallTop=h*0.648f;
        // bayang kontak + dinding putih membulat
        oval432(c,(x0+x1)/2f,baseY+h*0.004f,w*0.098f,
            h*0.008f,0xFF10222E,(int)(80*(1f-night*0.4f)));
        rr432(c,x0,wallTop,x1,baseY,w*0.006f,
            shade432(0xFFF6F1E6,night*0.62f,wet),255);
        c.save(); tmpRect.set(x0,wallTop,x1,baseY);
        c.clipRect(tmpRect);
        polyQuad423(c,x1-w*0.045f,wallTop,x1,wallTop,
            x1,baseY,x1-w*0.045f,baseY,0xFF46546A,58);
        for(int i=1;i<4;i++)
            superLine(c,x0,wallTop+(baseY-wallTop)*i/4f,
                x1,wallTop+(baseY-wallTop)*i/4f,
                shade432(0xFFC8BCA4,night,wet),90,
                Math.max(1f,h*0.0018f));
        c.restore();
        // atap pelana abu gelap, cucuran membulat
        mercPath432.reset();
        mercPath432.moveTo(x0-w*0.018f,wallTop+h*0.004f);
        mercPath432.quadTo(x0+w*0.030f,h*0.606f,
            w*0.775f,h*0.600f);
        mercPath432.quadTo(x1-w*0.030f,h*0.606f,
            x1+w*0.018f,wallTop+h*0.004f);
        mercPath432.quadTo((x0+x1)/2f,wallTop+h*0.016f,
            x0-w*0.018f,wallTop+h*0.004f);
        mercPath432.close();
        grad432(c,h*0.600f,wallTop+h*0.010f,
            shade432(0xFF34343A,night,wet),255);
        c.drawPath(mercPath432,p);
        p.setShader(null); p.setDither(false);
        // cerobong + asap tipis ikut angin asli
        rr432(c,w*0.820f,h*0.588f,w*0.842f,h*0.620f,
            w*0.002f,shade432(0xFF4A4038,night,wet),255);
        // asap hidup: cottageSmoke432 per frame
        // pintu + 2 jendela hangat berpalang
        rr432(c,w*0.762f,h*0.668f,w*0.788f,baseY,w*0.002f,
            shade432(0xFF2E2A26,night,wet),255);
        float[][] wins={{0.706f},{0.820f}};
        for(int i=0;i<wins.length;i++){
            float wx=w*wins[i][0];
            if(lampF>0.05f)
                drawFeatherGlow(c,wx,h*0.676f,w*0.045f,
                    0xFFFFBE6E,lampF*0.9f);
            rr432(c,wx-w*0.016f,h*0.662f,wx+w*0.016f,
                h*0.690f,w*0.002f,
                shade432(lampF>0.2f?0xFFFFB84E:0xFF7E96A4,
                night*0.3f,wet),255);
            superLine(c,wx,h*0.662f,wx,h*0.690f,
                shade432(0xFF3A342C,night,wet),255,
                Math.max(1.2f,w*0.0028f));
            superLine(c,wx-w*0.016f,h*0.676f,
                wx+w*0.016f,h*0.676f,
                shade432(0xFF3A342C,night,wet),255,
                Math.max(1.2f,w*0.0028f));
        }
    }
    /** Foreground daisy organik (prompt detail Wahyu):
     *  deretan daisy putih-kuning + rumput sway angin
     *  terikat anchor bawah, kunang-kunang malam.
     *  Bunga kotak/bulat acak lama DIBUANG. */
    private void daisy432(Canvas c,int w,int h,long nowMs,
            float night,float wet,float lampF){
        float wf=windFactor();
        // pita rumput foreground bergelombang
        mercPath432.reset();
        mercPath432.moveTo(0,h);
        mercPath432.lineTo(0,h*0.945f);
        for(int i=0;i<=8;i++){
            float fx=i/8f;
            mercPath432.quadTo(w*(fx-0.0625f),
                h*(0.932f+0.010f*(float)Math.sin(fx*9.0)),
                w*fx,h*0.945f);
        }
        mercPath432.lineTo(w,h); mercPath432.close();
        grad432(c,h*0.932f,h,shade432(0xFF4E6034,
            night,wet),255);
        c.drawPath(mercPath432,p);
        p.setShader(null); p.setDither(false);
        for(int i=0;i<34;i++){
            double h1=Math.abs(Math.sin(i*149.3+71)
                *43758.5453)%1.0;
            double h2=Math.abs(Math.sin(i*271.9+73)
                *12543.123)%1.0;
            float x=w*(float)h1;
            float baseY=h*(0.958f+0.040f*(float)h2);
            float stemH=h*(0.020f+0.026f*(float)h2);
            float sway=(float)Math.sin(nowMs/1700.0+i*1.37)
                *w*0.004f*(0.3f+wf)
                +windEast()*wf*w*0.005f;
            float tx=x+sway, ty=baseY-stemH;
            superLine(c,x,baseY,tx,ty,
                shade432(0xFF3E5A30,night,wet),230,
                Math.max(1.1f,w*0.0026f));
            float r=w*(0.008f+0.007f*(float)h2);
            for(int k=0;k<8;k++){
                double a=k/8.0*2.0*Math.PI+h1;
                oval432(c,tx+(float)Math.cos(a)*r,
                    ty+(float)Math.sin(a)*r*0.72f,
                    r*0.62f,r*0.42f,
                    shade432(0xFFFBF8EE,night*0.55f,wet),245);
            }
            oval432(c,tx,ty,r*0.55f,r*0.5f,
                shade432(0xFFF2A81E,night*0.4f,wet),255);
        }
        if(lampF>0.25f) // kunang-kunang malam
            for(int i=0;i<14;i++){
                double ph=((nowMs/14000.0)+i/14.0)%1.0;
                float x=w*(0.06f+0.88f*(float)(
                    Math.abs(Math.sin(i*91.7)*43758.5)%1.0))
                    +(float)Math.sin(nowMs/2600.0+i*2.2)
                        *w*0.012f;
                float y=h*(0.900f-0.05f*(float)ph);
                float tw=0.5f+0.5f*(float)Math.sin(
                    nowMs/900.0+i*2.7);
                drawFeatherGlow(c,x,y,w*0.016f,0xFFFFE28A,
                    lampF*tw*0.8f);
            }
    }
    /** Motif hari libur Indonesia di tiang setapak halaman
     *  rumah ke mercusuar: satu event, hidup ikut angin/
     *  cahaya/cuaca. Nyepi tanpa motif. */
    private void motifIndonesia432(Canvas c,int w,int h,
            long nowMs,double hour,float night,float wet,
            int weatherCode,String code){
        if(code==null||"NYEPI".equals(code))return;
        float wf=windFactor();
        float dim=weatherCode>=95?0.35f:weatherCode>=65?0.5f
            :weatherCode>=51?0.7f:1f;
        boolean flagDay=code.equals("KEMERDEKAAN")
            ||code.equals("PANCASILA")||code.equals("BURUH")
            ||code.equals("PAHLAWAN")
            ||code.equals("SUMPAH_PEMUDA");
        boolean lanternDay=code.equals("RAMADAN")
            ||code.equals("TAKBIRAN")||code.equals("IDUL_FITRI")
            ||code.equals("IDUL_ADHA")
            ||code.equals("TAHUN_BARU_ISLAM")
            ||code.equals("MAULID")||code.equals("ISRA_MIRAJ")
            ||code.equals("IMLEK")||code.equals("WAISAK")
            ||code.equals("NATAL")||code.equals("KARTINI")
            ||code.equals("MARITIM");
        // tiang motif menjauhi pondok + windsock x0,245:
        // dua di padang kiri jauh, dua di celah menuju
        // mercusuar
        float[][] poles={{0.150f,0.712f},{0.255f,0.706f},
            {0.335f,0.702f},{0.925f,0.714f}};
        if(flagDay||lanternDay){
            for(int i=0;i<poles.length;i++){
                float x=w*poles[i][0], baseY=h*poles[i][1];
                float topY=baseY-h*0.072f;
                superLine(c,x,baseY,x,topY,
                    shade432(0xFF5E4630,night,wet),
                    (int)(235*dim),Math.max(1.8f,w*0.0045f));
                oval432(c,x,baseY+h*0.003f,w*0.016f,h*0.004f,
                    0xFF10222E,(int)(60*dim));
                if(flagDay){
                    flag432(c,w,h,x,topY,0.92f,nowMs+i*300L,
                        night,dim,code.equals("PAHLAWAN"));
                }else{
                    float sway=windEast()*wf*w*0.008f
                        +(float)Math.sin(nowMs/2100.0+i*1.4)
                            *w*0.003f*(0.3f+wf);
                    float lx=x+sway, ly=topY+h*0.020f;
                    superLine(c,x,topY,lx,ly-h*0.013f,0xFF2E2620,
                        (int)(220*dim),Math.max(1f,w*0.0024f));
                    int col=code.equals("IMLEK")?0xFFD63A32
                        :code.equals("WAISAK")?0xFFFFE8C8
                        :code.equals("KARTINI")?0xFFF2B8C6
                        :0xFFFFC978;
                    if(night>0.03f)
                        drawFeatherGlow(c,lx,ly,w*0.055f,col,
                            night*dim*0.95f);
                    oval432(c,lx,ly,w*0.017f,h*0.015f,
                        shade432(col,night*0.25f,wet),
                        (int)(255*dim));
                    superLine(c,lx-w*0.017f,ly,lx+w*0.017f,ly,
                        0xFF8A5A2E,(int)(150*dim),
                        Math.max(0.9f,w*0.0018f));
                    rr432(c,lx-w*0.006f,ly-h*0.019f,lx+w*0.006f,
                        ly-h*0.013f,w*0.003f,
                        shade432(0xFF8A5A2E,night,wet),
                        (int)(255*dim));
                    superLine(c,lx,ly+h*0.015f,
                        lx+sway*0.7f,ly+h*0.030f,0xFFD6453C,
                        (int)(200*dim),Math.max(1.2f,w*0.003f));
                }
            }
        }
        if(code.equals("WAISAK")){
            for(int i=0;i<7;i++){
                double h1=Math.abs(Math.sin(i*127.1)
                    *43758.5453)%1.0;
                float fx=0.08f+0.30f*(float)h1;
                float x=w*fx+(float)Math.sin(nowMs/8000.0+i*2.1)
                    *w*0.008f*(0.3f+wf);
                float y=h*(0.590f+0.030f*(float)(
                    Math.abs(Math.sin(i*311.7)*12543.123)%1.0));
                if(night>0.03f)
                    drawFeatherGlow(c,x,y,w*0.040f,0xFFFFD98A,
                        night*dim*0.85f);
                for(int k=-2;k<=2;k++)
                    oval432(c,x+k*w*0.009f,
                        y-h*(0.006f-Math.abs(k)*0.0015f),
                        w*0.008f,h*(0.007f-Math.abs(k)*0.0015f),
                        shade432(k==0?0xFFFFE8C8:0xFFF2B8C6,
                            night*0.3f,wet),(int)(240*dim));
            }
        }
        if(code.equals("NATAL")){
            float bx=w*0.925f, baseY=h*0.720f;
            for(int i=0;i<4;i++){
                float f=i/3f;
                float halfW=w*(0.046f-0.028f*f);
                float y0=baseY-h*0.034f*i;
                blob432(c,bx,y0-h*0.026f,halfW,h*0.032f,
                    shade432(0xFF2E5E42,night,wet),
                    (int)(255*dim),1.9f+i);
            }
            if(night>0.03f){
                for(int i=0;i<16;i++){
                    double h1=Math.abs(Math.sin(i*149.3)
                        *43758.5453)%1.0;
                    float f=(float)h1;
                    float x=bx+(float)Math.sin(i*2.7)
                        *w*0.038f*(1f-f*0.7f);
                    float y=baseY-h*(0.015f+0.125f*f);
                    float tw=0.5f+0.5f*(float)Math.sin(
                        nowMs/700.0+i*2.3);
                    drawFeatherGlow(c,x,y,w*0.020f,0xFFFFC978,
                        night*dim*(0.4f+0.6f*tw));
                }
                drawFeatherGlow(c,bx,baseY-h*0.152f,w*0.042f,
                    0xFFFFE9A8,night*dim);
            }
        }
        boolean fwDay=code.equals("TAKBIRAN")
            ||code.equals("IMLEK")||code.equals("KEMERDEKAAN")
            ||code.equals("MALAM_TAHUN_BARU")
            ||code.equals("TAHUN_BARU");
        if(fwDay&&night>0.35f&&weatherCode<51
                &&(hour>=19.0||hour<1.0))
            drawFireworks383(c,w,h,nowMs,0.5*dim);
    }
    /** Kode motif Indonesia aktif: chip simulasi ID: menang,
     *  simulasi negara lain = tanpa motif, selain itu
     *  kalender Indonesia tanggal scene. */
    private String indonesiaCode432(){
        if("OFF".equals(simEventOverride))return null;
        if(simHoliday!=null){
            if(simHoliday.startsWith("ID:"))
                return simHoliday.substring(3);
            return null;
        }
        if(simEventOverride!=null)return "MARITIM";
        if(sceneCalCache==null)return null;
        return LiveLogic.indonesiaHoliday431(
            sceneCalCache.get(Calendar.YEAR),
            sceneCalCache.get(Calendar.MONTH)+1,
            sceneCalCache.get(Calendar.DAY_OF_MONTH));
    }
    /** Mercusuar prompt detail Wahyu 2026-12-19
     *  (154360, ganti render kasar 154354): 8 layer —
     *  langit lerp pagi/siang/sore/malam, matahari/
     *  bulan/bintang paritas Korea (posisi asli),
     *  bukit jauh + 2 mercusuar kecil, laut + foam
     *  ribbon + perahu layar putih-biru, tebing slate
     *  + rumput + daisy, mercusuar terakota/putih +
     *  cottage, bendera + windsock merah-putih kiri,
     *  foreground daisy + camar. Scene Korea/Jepang
     *  tidak disentuh. Event Indonesia satu resolver
     *  yang sama, maks 1 motif aktif, Nyepi padam. */
    private void drawMercusuarHalus432(Canvas c,int w,int h,
            long nowMs,float t,double elev,double hour,
            int weatherCode){
        String code=indonesiaCode432();
        float night=Math.max(duskF(elev,0.02,0.26),
            frameLampBoost*0.85f);
        boolean nyepi="NYEPI".equals(code);
        float lampF=nyepi?0f:night;
        float wf=windFactor();
        int month=sceneCalCache!=null
            ?sceneCalCache.get(Calendar.MONTH)+1:1;
        float wet=(float)LiveLogic.tropicalWet431(month,
            weatherCode);
        wet=Math.max(wet,Math.max(0f,Math.min(1f,smoothRainF)));
        float warmF=clamp01(1.0-Math.max(0.0,elev)*2.4)
            *(elev>-0.06?1f:0f)
            *(weatherCode<=2?1f:weatherCode<=3?0.35f:0.12f);
        boolean morning=hour<12.0;
        // Layer 0 langit: pagi biru pucat-krem persik,
        // siang biru cerah, sore ungu-mawar-oranye-emas,
        // malam dongker (lerp kontinu elevasi+awan)
        int warmTop=morning?0xFF7FA8CC:0xFF9A4E62;
        int warmMid=morning?0xFFF2C29A:0xFFE87448;
        int warmBot=morning?0xFFFFDEA8:0xFFFFC66A;
        int skyTop=lerpColor(lerpColor(0xFF4E94D8,warmTop,
            warmF),0xFF101E38,night);
        int skyMid=lerpColor(lerpColor(0xFF96C8E8,warmMid,
            warmF),0xFF1E3454,night);
        int skyBot=lerpColor(lerpColor(0xFFD6EEF4,warmBot,
            warmF),0xFF2E4A68,night);
        if(weatherCode>=3){
            skyTop=lerpColor(skyTop,0xFF7E8A9A,0.45f);
            skyMid=lerpColor(skyMid,0xFF96A2B2,0.45f);
            skyBot=lerpColor(skyBot,0xFFB4BEC6,0.45f);
        }
        int skyA=(int)(236-40*night);
        p.setStyle(Paint.Style.FILL); p.setDither(true);
        // v4.0.38 kubik monoton 25 stop (dulu 3 stop
        // garis lurus patah di tengah langit)
        int[] mercSky=LiveLogic.smoothGradientStops438(
            new int[]{skyTop,skyMid,skyBot},
            new float[]{0f,0.55f,1f},25);
        for(int i=0;i<mercSky.length;i++)
            mercSky[i]=alpha(mercSky[i],skyA);
        p.setShader(new LinearGradient(0,0,0,h*0.55f,
            mercSky,LiveLogic.evenStops438(25),
            Shader.TileMode.CLAMP));
        c.drawRect(0,0,w,h*0.55f,p);
        p.setShader(null); p.setDither(false);
        drawSkyDeband438(c,w,h);
        // Layer 1 matahari/bulan posisi asli menyatu
        // langit (gradasi lembut, tanpa tepi keras;
        // bintang sidereal digambar drawStars422)
        if(frameSunX>-1f&&frameSunY<h*0.55f
                &&frameSunStrength>0.02f){
            int sunCol=lerpColor(0xFFFFF6C8,0xFFFFE8B0,warmF);
            drawFeatherGlow(c,frameSunX,frameSunY,w*0.40f,
                sunCol,0.50f*frameSunStrength);
            drawFeatherGlow(c,frameSunX,frameSunY,w*0.17f,
                sunCol,0.85f*frameSunStrength);
            // v4.0.34 matahari tidak nabrak gunung: cakram
            // memudar sebelum menyentuh siluet bukit jauh
            // (puncak ~0,50h), tinggal pijar lembut yang
            // menyatu di atas gunung (digambar ulang sesudah
            // bukit di bawah), bukan potongan keras.
            float discF=LiveLogic.mercSunDisc434(
                frameSunY/h);
            if(discF>0.02f)
                oval432(c,frameSunX,frameSunY,
                    w*0.030f*(0.55f+0.45f*discF),
                    w*0.030f*(0.55f+0.45f*discF),sunCol,
                    (int)(235*frameSunStrength*discF));
        }else if(frameMoonX419>-1f&&frameMoonY419<h*0.55f
                &&frameMoonStrength421>0.02f){
            // glow tepat sepusat disc/fase bulan global
            // (drawMoonPhase); oval penuh duplikat DIBUANG
            // supaya tidak ada bercak/lingkaran orphan di
            // samping sabit.
            drawFeatherGlow(c,frameMoonX419,frameMoonY419,
                w*0.18f,0xFFF0EEDC,0.7f*frameMoonStrength421);
        }
        // awan cumulus berlapis lembut hanyut angin
        int cloudCol=lerpColor(lerpColor(0xFFF2F8FC,
            morning?0xFFF6D8C2:0xFFC45C5C,warmF),
            0xFF2A3A58,night);
        int cloudCol2=lerpColor(lerpColor(0xFFFFFFFF,
            morning?0xFFFFE4C4:0xFFEE804A,warmF),
            0xFF3E4E72,night);
        int cloudHi=lerpColor(lerpColor(0xFFFFF4D6,
            0xFFFFB854,warmF),0xFF7E6A7E,night);
        if(weatherCode>=3){
            cloudCol=lerpColor(cloudCol,0xFF7E8A9A,0.55f);
            cloudCol2=lerpColor(cloudCol2,0xFF96A2B2,0.55f);
        }
        float[][] banks={{0.18f,0.10f,0.26f,0.055f},
            {0.78f,0.08f,0.28f,0.058f},
            {0.08f,0.26f,0.22f,0.048f},
            {0.94f,0.28f,0.24f,0.050f},
            {0.30f,0.40f,0.20f,0.040f},
            {0.88f,0.44f,0.20f,0.040f}};
        // sore+malam awan ditipiskan & dikurangi supaya
        // langit/bintang tidak tertutup tumpukan kaku
        float thin=Math.max(night,morning?0f:warmF);
        // v4.0.34 awan mengikuti tutupan awan asli dan
        // benar-benar hanyut keluar layar: cerah (kode
        // 0/1) awan hilang, berawan sebagian sebagian,
        // mendung penuh. Dulu 4-6 bank selalu digambar
        // penuh dan drift cuma osilasi sin, jadi awan
        // tidak pernah pergi (keluhan Wahyu di v4.0.33).
        float cloudAmt=LiveLogic.mercCloud434(
            smoothCloudF,weatherCode);
        float dir=windEast()>=0f?1f:-1f;
        double travel=nowMs/1000.0*(0.0035+0.020*wf)*dir;
        for(int i=0;i<banks.length;i++){
            if(thin>0.35f&&i>=4)continue;
            float vis=clamp01(cloudAmt*6f-i);
            if(vis<=0.02f)continue;
            double ph=(banks[i][0]+travel+i*0.29)%1.7;
            if(ph<0)ph+=1.7;
            float cx=w*(float)(ph-0.35);
            cloudBank432(c,w,h,cx,
                h*banks[i][1],w*banks[i][2]*(1f-0.18f*thin),
                h*banks[i][3]*(1f-0.48f*thin),
                i%2==0?cloudCol:cloudCol2,cloudHi,night,
                11f+i,(int)(225*(1f-0.55f*thin)*vis));
        }
        // Layer 2 bukit jauh dua lapis haze + 2
        // mercusuar kecil kejauhan kiri/kanan
        for(int layer=0;layer<2;layer++){
            float baseY=h*(0.545f-layer*0.012f);
            int col=shade432(layer==0?0xFF6E7E72:0xFF93A894,
                night,wet);
            mercPath432.reset();
            mercPath432.moveTo(0,baseY);
            mercPath432.quadTo(w*0.10f,baseY-h*0.045f,
                w*0.24f,baseY-h*0.012f);
            mercPath432.quadTo(w*0.40f,baseY+h*0.004f,
                w*0.58f,baseY-h*0.008f);
            mercPath432.quadTo(w*0.78f,baseY-h*0.038f,
                w*0.92f,baseY-h*0.010f);
            mercPath432.quadTo(w*0.97f,baseY,w,baseY);
            mercPath432.lineTo(w,h*0.555f);
            mercPath432.lineTo(0,h*0.555f);
            mercPath432.close();
            fill432(c,col,layer==0?215:150);
            c.drawPath(mercPath432,p);
        }
        float[][] distant={{0.075f},{0.935f}};
        for(int i=0;i<distant.length;i++){
            float dx=w*distant[i][0], dy=h*0.545f;
            poly383(c,new float[]{dx-w*0.008f,dy,
                dx+w*0.008f,dy,dx+w*0.005f,dy-h*0.045f,
                dx-w*0.005f,dy-h*0.045f},
                shade432(0xFFF0ECE2,night,wet),220);
            poly383(c,new float[]{dx-w*0.006f,dy-h*0.045f,
                dx+w*0.006f,dy-h*0.045f,dx,dy-h*0.058f},
                shade432(0xFF8A4030,night,wet),220);
            if(lampF>0.1f)
                drawFeatherGlow(c,dx,dy-h*0.048f,w*0.018f,
                    0xFFFFD282,lampF*0.8f);
        }
        // pijar matahari/bulan menyatu DI ATAS bukit jauh:
        // cahaya atmosfer meluber halus melewati siluet
        // gunung, cakramnya sendiri sudah memudar di atas
        // jadi tidak ada tabrakan tepi keras.
        if(frameSunX>-1f&&frameSunY<h*0.58f
                &&frameSunStrength>0.02f){
            int sunCol2=lerpColor(0xFFFFF6C8,0xFFFFE8B0,warmF);
            drawFeatherGlow(c,frameSunX,frameSunY,w*0.34f,
                sunCol2,0.30f*frameSunStrength);
        }else if(frameMoonX419>-1f&&frameMoonY419<h*0.58f
                &&frameMoonStrength421>0.02f){
            drawFeatherGlow(c,frameMoonX419,frameMoonY419,
                w*0.15f,0xFFF0EEDC,0.35f*frameMoonStrength421);
        }
        // Layer 3 laut gradasi + pantulan pita cahaya
        int seaTop=lerpColor(lerpColor(0xFF5696BA,
            0xFF5E7E9E,warmF),0xFF24405E,night);
        int seaBot=lerpColor(lerpColor(0xFF28608C,
            0xFF3A4E72,warmF),0xFF12263E,night);
        p.setStyle(Paint.Style.FILL); p.setDither(true);
        p.setShader(new LinearGradient(0,h*0.545f,0,h,
            new int[]{shade432(seaTop,night*0.3f,wet),
                shade432(seaBot,night*0.3f,wet)},
            null,Shader.TileMode.CLAMP));
        c.drawRect(0,h*0.545f,w,h,p);
        p.setShader(null); p.setDither(false);
        float glitX=-1f,glitS=0f; int glitCol=0xFFFFDCA0;
        if(frameSunStrength>=frameMoonStrength421
                &&frameSunX>-1f){
            glitX=frameSunX; glitS=frameSunStrength;
        }else if(frameMoonX419>-1f){
            glitX=frameMoonX419; glitS=frameMoonStrength421;
            glitCol=0xFFF0E6CC;
        }
        if(glitX>-1f&&glitS>0.02f)
            for(int i=0;i<18;i++){
                float fy=i/17f;
                double h1=Math.abs(Math.sin(i*127.1+41)
                    *43758.5453)%1.0;
                float y=h*(0.555f+0.30f*fy);
                float len=w*(0.05f+0.17f*fy)
                    *(0.45f+0.55f*(float)h1);
                float x=glitX+(float)(h1-0.5)*w*0.12f
                    +(float)Math.sin(
                    nowMs/(1900.0-900.0*wf)+i*2.39)
                    *w*0.008f*(0.5f+wf);
                superLine(c,x-len/2f,y,x+len/2f,y,glitCol,
                    (int)(120*glitS*(1f-fy*0.55f)),
                    Math.max(1.2f,h*0.0022f));
            }
        // riak kurva halus ikut angin
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<42;i++){
            double h1=Math.abs(Math.sin(i*149.3+43)
                *43758.5453)%1.0;
            double h2=Math.abs(Math.sin(i*271.9+47)
                *12543.123)%1.0;
            float x=w*(float)h1+(float)Math.sin(
                nowMs/4200.0+i*1.7)*w*0.006f*(0.3f+wf);
            float y=h*(0.565f+0.36f*(float)h2);
            float len=w*(0.03f+0.09f*(float)h2);
            p.setStrokeWidth(Math.max(1.1f,h*0.0024f));
            p.setColor(alpha(shade432(0xFFBED8E8,
                night*0.5f,wet),52));
            mercPath432.reset();
            mercPath432.moveTo(x,y);
            mercPath432.quadTo(x+len/2f,
                y-h*0.004f*(0.5f+wf),x+len,y);
            c.drawPath(mercPath432,p);
        }
        p.setStyle(Paint.Style.FILL);
        // perahu layar putih-biru bob+heel angin,
        // berlindung badai
        if(weatherCode<95){
            float bx=w*(0.200f+0.012f*(float)Math.sin(
                nowMs/120000.0));
            float bob=(float)Math.sin(nowMs/3400.0)
                *h*0.0022f*(0.5f+wf);
            float by=h*0.640f+bob;
            float heel=windEast()*wf*w*0.012f;
            oval432(c,bx,by+h*0.020f,w*0.058f,h*0.003f,
                shade432(0xFFBED8E8,night*0.5f,wet),80);
            mercPath432.reset();
            mercPath432.moveTo(bx-w*0.052f,by);
            mercPath432.quadTo(bx,by+h*0.020f,
                bx+w*0.056f,by);
            mercPath432.lineTo(bx+w*0.040f,by+h*0.014f);
            mercPath432.quadTo(bx,by+h*0.022f,
                bx-w*0.038f,by+h*0.014f);
            mercPath432.close();
            grad432(c,by,by+h*0.02f,shade432(0xFF3E5E7E,
                night,wet),255);
            c.drawPath(mercPath432,p);
            p.setShader(null); p.setDither(false);
            superLine(c,bx,by,bx+heel,by-h*0.082f,
                shade432(0xFF4A3A2C,night,wet),255,
                Math.max(2f,w*0.004f));
            mercPath432.reset();
            mercPath432.moveTo(bx+heel+w*0.004f,by-h*0.080f);
            mercPath432.quadTo(bx+w*0.030f,by-h*0.045f,
                bx+w*0.046f,by-h*0.006f);
            mercPath432.lineTo(bx+w*0.004f,by-h*0.006f);
            mercPath432.close();
            grad432(c,by-h*0.08f,by,shade432(0xFFFBF6EA,
                night*0.6f,wet),255);
            c.drawPath(mercPath432,p);
            p.setShader(null); p.setDither(false);
            mercPath432.reset();
            mercPath432.moveTo(bx+heel-w*0.004f,by-h*0.076f);
            mercPath432.quadTo(bx-w*0.026f,by-h*0.042f,
                bx-w*0.038f,by-h*0.006f);
            mercPath432.lineTo(bx-w*0.004f,by-h*0.006f);
            mercPath432.close();
            grad432(c,by-h*0.076f,by,shade432(0xFF9CC4DC,
                night*0.6f,wet),255);
            c.drawPath(mercPath432,p);
            p.setShader(null); p.setDither(false);
            if(lampF>0.1f)
                drawFeatherGlow(c,bx+heel,by-h*0.088f,
                    w*0.020f,0xFFFFD282,lampF);
        }
        // Layer 4+5: tebing slate, rumput, mercusuar,
        // cottage — digambar langsung (v4.0.37 cache
        // Picture dibuang, lihat catatan di mercPath432)
        drawMercStatic432(c,w,h,nowMs,night,wet,lampF,code);
        // sorot digambar sesudah bagian statis supaya dua
        // berkas malam benar-benar menyapu terlihat
        beam432(c,w,h,nowMs,nyepi?night*0.10f:lampF);
        // asap cottage + lampu hidup per frame
        cottageSmoke432(c,w,h,nowMs,night,wet);
        pierLamps432(c,w,h,nowMs,night,wet,lampF);
        // Layer 6 bendera + windsock merah-putih kiri
        float fx=w*0.415f;
        float poleBaseY=h*0.708f,poleTopY=h*0.522f;
        float poleLean=windEast()*wf*w*0.010f
            +(float)Math.sin(nowMs/2600.0)*w*0.002f
                *(0.3f+wf)
            +(float)gustNoise(nowMs,7.7)*wf*w*0.003f;
        oval432(c,fx,poleBaseY+h*0.003f,w*0.018f,h*0.004f,
            0xFF10222E,80);
        for(int segI=0;segI<8;segI++){
            float f0=segI/8f,f1=(segI+1)/8f;
            superLine(c,fx+poleLean*f0*f0,
                poleBaseY+(poleTopY-poleBaseY)*f0,
                fx+poleLean*f1*f1,
                poleBaseY+(poleTopY-poleBaseY)*f1,
                shade432(0xFF504030,night,wet),255,
                Math.max(1.8f,w*0.0045f)*(1f-0.35f*f0));
        }
        oval432(c,fx+poleLean,poleTopY-h*0.006f,w*0.005f,
            h*0.004f,shade432(0xFFF2B740,night*0.4f,wet),255);
        flag432(c,w,h,fx+poleLean,poleTopY,1.15f,nowMs,
            night,1f,"PAHLAWAN".equals(code));
        windsock432(c,w,h,nowMs,night,wet);
        // foam ribbon kaki tebing + foreground
        foam432(c,w,h,nowMs,w*0.42f,h*0.845f,w*0.34f,
            h*0.017f,night,wet,41f,225);
        foam432(c,w,h,nowMs,w*0.82f,h*0.855f,w*0.26f,
            h*0.016f,night,wet,42f,215);
        // Layer 7 camar + daisy foreground
        if(weatherCode<51){
            float[][] gulls={{0.20f,0.24f,1f},
                {0.34f,0.19f,0.8f},{0.82f,0.22f,0.85f},
                {0.14f,0.34f,0.7f}};
            for(int i=0;i<gulls.length;i++){
                float gx=w*gulls[i][0]
                    +(float)Math.sin(nowMs/11000.0+i*2.1)
                        *w*0.014f*(0.4f+wf);
                float gy=h*gulls[i][1]
                    +(float)Math.sin(nowMs/6200.0+i*1.7)
                        *h*0.006f;
                float gs=w*0.030f*gulls[i][2];
                float flap=(float)Math.sin(nowMs/560.0+i*1.9)
                    *gs*0.3f;
                int col=shade432(warmF>0.45f&&night<0.5f
                    ?0xFF4A3E3A:0xFFFAFAF8,night*0.3f,wet);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(Math.max(1.8f,gs*0.14f));
                p.setColor(alpha(col,230));
                mercPath432.reset();
                mercPath432.moveTo(gx-gs,gy-flap*0.4f);
                mercPath432.quadTo(gx-gs*0.55f,
                    gy-gs*0.34f-flap,gx,gy);
                mercPath432.quadTo(gx+gs*0.55f,
                    gy-gs*0.34f-flap,gx+gs,gy-flap*0.4f);
                c.drawPath(mercPath432,p);
                p.setStyle(Paint.Style.FILL);
            }
        }
        daisy432(c,w,h,nowMs,night,wet,lampF);
        fill432(c,0xFFFFBE82,(int)(14*(1f-night)));
        c.drawRect(0,0,w,h,p);
        motifIndonesia432(c,w,h,nowMs,hour,night,wet,
            weatherCode,code);
        p.setStyle(Paint.Style.FILL); p.setShader(null);
        p.setAlpha(255);
    }
    /** Bagian statis Mercusuar (v4.0.37 digambar langsung
     *  tiap frame, cache Picture dibuang): tebing slate
     *  berfaset, rumput 3 tone + klaster daisy organik,
     *  mercusuar, cottage. Bendera/windsock/buih/asap
     *  hidup per frame di pemanggil. */
    private void drawMercStatic432(Canvas c,int w,int h,
            long nowMs,float night,float wet,float lampF,
            String code){
        // tebing slate vertikal berfaset
        rock432(c,w,h,new float[][]{{0.10f,0.780f},
            {0.24f,0.712f},{0.48f,0.700f},{0.52f,0.790f},
            {0.40f,0.862f},{0.16f,0.862f}},
            0xFF46525A,night,wet,21f);
        rock432(c,w,h,new float[][]{{0.46f,0.800f},
            {0.58f,0.706f},{0.86f,0.700f},{0.98f,0.760f},
            {0.94f,0.862f},{0.56f,0.868f}},
            0xFF525E64,night,wet,22f);
        rock432(c,w,h,new float[][]{{0.84f,0.820f},
            {0.96f,0.760f},{1.02f,0.800f},{1.0f,0.868f},
            {0.88f,0.868f}},0xFF3E4A52,night,wet,23f);
        // rumput melengkung 3 tone di atas tebing
        int[] grass={0xFF7A8A4A,0xFF5E743E,0xFF93A45C};
        for(int layer=0;layer<3;layer++){
            float topY=h*(0.688f+layer*0.012f);
            mercPath432.reset();
            mercPath432.moveTo(w*0.06f,h*0.740f);
            mercPath432.quadTo(w*0.20f,topY,w*0.42f,
                topY+h*0.006f);
            mercPath432.quadTo(w*0.68f,topY-h*0.004f,
                w*0.90f,topY+h*0.008f);
            mercPath432.quadTo(w*0.99f,topY+h*0.014f,
                w,h*0.742f);
            mercPath432.lineTo(w,h*0.755f);
            mercPath432.quadTo(w*0.72f,h*0.762f,
                w*0.38f,h*0.758f);
            mercPath432.quadTo(w*0.10f,h*0.762f,
                w*0.035f,h*0.740f);
            mercPath432.close();
            grad432(c,topY,h*0.77f,shade432(grass[layer],
                night,wet),layer==0?255:170);
            c.drawPath(mercPath432,p);
            p.setShader(null); p.setDither(false);
        }
        // klaster daisy organik di rumput (statis)
        for(int i=0;i<48;i++){
            double h1=Math.abs(Math.sin(i*149.3+83)
                *43758.5453)%1.0;
            double h2=Math.abs(Math.sin(i*271.9+89)
                *12543.123)%1.0;
            float x=w*(0.08f+0.88f*(float)h1);
            float y=h*(0.700f+0.045f*(float)h2);
            float r=w*(0.0035f+0.0035f*(float)h2);
            oval432(c,x,y,r,r*0.8f,
                shade432(i%3==0?0xFFF2A81E:0xFFFBF8EE,
                night*0.5f,wet),235);
            if(i%3!=0)oval432(c,x,y,r*0.45f,r*0.4f,
                shade432(0xFFF2A81E,night*0.4f,wet),255);
        }
        lighthouse432(c,w,h,nowMs,night,wet,
            "NYEPI".equals(code)?night*0.10f:lampF,code);
        cottage432(c,w,h,nowMs,night,wet,lampF);
    }
    /** Asap cerobong cottage hidup per frame (di luar
     *  cache statis), hanyut arah angin asli. */
    private void cottageSmoke432(Canvas c,int w,int h,
            long nowMs,float night,float wet){
        if(wet>=0.75f)return;
        float wf=windFactor();
        for(int i=0;i<6;i++){
            double ph=((nowMs/9000.0)+i/6.0)%1.0;
            float sx=w*0.831f+windEast()*wf*w*0.055f
                *(float)ph
                +(float)Math.sin(ph*7.0+i)*w*0.004f;
            float sy=h*0.584f-(float)ph*h*0.055f;
            float r=w*(0.006f+0.016f*(float)ph);
            oval432(c,sx,sy,r,r*0.62f,
                shade432(0xFFF2EDE2,night*0.4f,wet),
                (int)(70*(1.0-ph)));
        }
    }

    private void drawDetailJapan365(Canvas c,int w,int h,long nowMs,float t,
                                    double elev,float night,String season){
        float dayF=0.35f+0.65f*t;
        float clear=1f-Math.max(0f,smoothCloudF);
        // v3.7.4 kawah Fuji kecil lembut: sorot bibir sisi matahari +
        // dinding dalam sangat samar (kawah dangkal jelas di
        // aset, tidak datar, tidak pleot, tidak menakutkan).
        if(elev>0.02){
            float dir=sunProg<0.5?1f:-1f;
            drawWisp(c,w*(0.50f+dir*0.030f),h*0.697f,w*0.075f,h*0.0042f,
                0xFFFFFFFF,(int)(44*dayF*clear));
            drawWisp(c,w*(0.50f-dir*0.018f),h*0.706f,w*0.060f,h*0.0036f,
                0xFF5E7890,(int)(36*dayF*clear));
        }
        // Torii: mata kayu + ujung kasagi gelap
        for(float fx:new float[]{0.407f,0.593f})
            for(int i=0;i<3;i++){
                p.setColor(alpha(0xFF6E1A12,(int)(70*dayF)));
                c.drawCircle(w*fx+(i-1)*w*0.007f,h*(0.835f+i*0.026f),
                    Math.max(1f,w*0.0022f),p);
            }
        superLine(c,w*0.330f,h*0.778f,w*0.352f,h*0.786f,0xFF2A2018,
            (int)(90*dayF),Math.max(1.2f,h*0.0026f));
        superLine(c,w*0.670f,h*0.778f,w*0.648f,h*0.786f,0xFF2A2018,
            (int)(90*dayF),Math.max(1.2f,h*0.0026f));
        // Lentera batu: bintik batu + lumut tipis di kaki
        float ox=w*0.884f, oy=h*0.889f;
        for(int i=0;i<14;i++){
            double h1=Math.abs(Math.sin(i*149.3)*43758.5)%1.0;
            double h2=Math.abs(Math.sin(i*271.9)*12543.1)%1.0;
            p.setColor(alpha(i%3==0?0xFF7FA37A:0xFF9AA6AE,
                (int)(56*dayF)));
            c.drawCircle(ox+(float)(h1-0.5)*w*0.055f,
                oy+h*0.012f+(float)h2*h*0.045f,
                Math.max(0.8f,w*0.0018f),p);
        }
        // uap lentera tertiup angin (helai, bukan oval)
        if(night>0.05f){
            float drift=windEast()*(0.35f+0.65f*windFactor());
            for(int i=0;i<4;i++){
                double ph=((nowMs/7000.0)+i/4.0)%1.0;
                drawWisp(c,ox+drift*w*0.045f*(float)ph,
                    oy-h*(0.030f+0.055f*(float)ph),
                    w*(0.030f+0.045f*(float)ph),h*0.006f,0xFFF2F6FA,
                    (int)(34*night*(1.0-ph)));
            }
        }
    }
    private void drawIssPass365(Canvas c,int w,int h,long nowMs,
                                float nightF,int weatherCode){
        if(nightF<0.45f||weatherCode>=45)return;
        if(effCloud()>55)return;
        // v4.0.23 ISS + Tiangong + Hubble asli, bentuk beda
        // + label kecil; tanpa data segar tidak digambar
        int[] ids={25544,48274,20580};
        for(int id:ids){
            double[] aa=Weather.satelliteAltAz(ctx,id);
            if(aa==null||aa[0]<6.0)continue;
            int satKind=LiveLogic.satelliteKind(id);
            float[] pp=altAzPos(aa,w,h,new float[2]);
            float x=pp[0], y=pp[1];
            if(x<w*0.04f||x>w*0.96f)continue;
            float fade=clamp01((float)(aa[0]-6.0)/10f)*nightF;
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            for(int i=0;i<8;i++){
                float d0=i/8f, d1=(i+1)/8f;
                p.setStrokeWidth(Math.max(0.7f,w*0.0026f*(1f-d0)));
                p.setColor(alpha(0xFFFFFFFF,(int)(80*fade*(1f-d0))));
                c.drawLine(x-w*0.055f*d0,y+h*0.006f*d0,
                           x-w*0.055f*d1,y+h*0.006f*d1,p);
            }
            p.setStyle(Paint.Style.FILL);
            drawSoftGlow(c,x,y,w*0.022f,0xFFFFFFFF,0.60f*fade);
            c.save(); c.translate(x,y);
            c.rotate((float)Math.sin(nowMs/20000.0+id)*6f);
            drawSatellite423(c,w*(satKind==LiveLogic.SAT_ISS?0.020f:0.016f),false,nowMs,satKind);
            c.restore();
            p.setTypeface(TF_MEDIUM423);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(w*0.015f);
            p.setColor(alpha(0xFFDCE9FF,(int)(200*fade)));
            c.drawText(LiveLogic.satelliteName(satKind),
                x,y+h*0.022f,p);
            p.setTextAlign(Paint.Align.LEFT);
        }
    }
    private void drawMoonHalo(Canvas c,float x,float y,float r,long nowMs,
                              int weatherCode,float moonFade){
        double f=effMoonFraction(nowMs);
        double illum=(1-Math.cos(2*Math.PI*f))/2;
        if(illum<0.25)return; // sabit tipis tidak berhalo
        boolean wet=(weatherCode>=51&&weatherCode<=67)
            ||(weatherCode>=80&&weatherCode<=82)||weatherCode>=95
            ||weatherCode==3||weatherCode==45||weatherCode==48;
        if(wet)return;
        int cloud=effCloud(); int hum=Weather.humidity(ctx);
        float cirrus=0f;
        if(cloud>=15&&cloud<=80)cirrus=(float)Math.sin(Math.PI*(cloud-15)/65.0);
        if(hum>=70)cirrus=Math.max(cirrus,Math.min(1f,(hum-70)/25f)*0.8f);
        if(simCloud!=-999&&cloud>=15&&cloud<=80)cirrus=Math.max(cirrus,0.7f);
        float a=(float)illum*moonFade*cirrus;
        if(a<=0.03f)return;
        // v4.0.19 halo cirrus difus monoton memudar dari
        // pusat, cincin puncak di 0,855r dihapus total
        float haloR=r*3.1f;
        float breath=0.92f+0.08f*(float)Math.sin(nowMs/9000.0);
        c.save();
        p.setStyle(Paint.Style.FILL); p.setDither(true);
        p.setShader(new RadialGradient(x,y,haloR,
            new int[]{alpha(curMoonCol,(int)(11*a*breath)),
                alpha(curMoonCol,(int)(6*a*breath)),
                alpha(curMoonCol,(int)(2*a*breath)),
                alpha(curMoonCol,0)},
            new float[]{0f,0.45f,0.75f,1f},Shader.TileMode.CLAMP));
        c.drawCircle(x,y,haloR,p);
        p.setShader(null); p.setDither(false);
        c.restore();
    }
    /** v3.4.8 bayangan awan TIPIS: bercak gelap sangat lembut
     *  melintas pelan di lanskap siang mengikuti arah/kecepatan
     *  angin live dan tutupan awan (paling terasa awan sebagian,
     *  hilang saat cerah total/mendung pekat/hujan/malam). */
    private void drawCloudShadow(Canvas c,int w,int h,long nowMs,float t,
                                 double elev,int weatherCode,String key){
        if(t<0.45f||elev<0.12)return; // siang saja
        boolean wet=(weatherCode>=51&&weatherCode<=67)
            ||(weatherCode>=80&&weatherCode<=82)||weatherCode>=95;
        if(wet)return;
        int cloud=effCloud();
        float cover=cloud>=0?cloud/100f:Math.max(0f,smoothCloudF);
        if(cover<0.12f||cover>0.88f)return;
        float strength=(float)Math.sin(Math.PI*(cover-0.12)/0.76)
            *clamp01((elev-0.12)/0.35);
        if(strength<=0.03f)return;
        float baseY=key.equals("KR")?0.80f:key.equals("JP")?0.82f:0.78f;
        for(int i=0;i<3;i++){
            // v3.5.3 bayangan bergerak seirama awan lapisan tengah
            // (drift terintegrasi yang sama), bukan fase terpisah.
            double ph=(cloudDrift[2]+i*0.37+0.13)%1.5;
            float cx=(float)(ph-0.30)*w;
            float cy=h*(baseY+((i*37)%10)*0.011f)
                +(float)Math.sin(nowMs/30000.0+i*2.3)*h*0.006f;
            int a=(int)(30*strength*(1f-i*0.22f));
            for(float copy=0f;copy>=-1.5f;copy-=1.5f){
                float ccx=cx+copy*w;
                if(ccx<-0.55f*w||ccx>1.55f*w)continue;
                // dua lapis: inti sedikit lebih gelap, tepi pudar total
                drawWisp(c,ccx,cy,w*(0.62f+0.10f*(i%2)),h*0.052f,
                         0xFF1C2E3E,a);
                drawWisp(c,ccx+w*0.06f,cy+h*0.012f,w*0.44f,h*0.036f,
                         0xFF16242F,(int)(a*0.8f));
            }
        }
    }
    /** v4.0.36 meteor seperti gambar Wahyu: komet besar
     *  berekor magenta-biru-cyan-putih + pecahan merah,
     *  hanya malam cukup cerah, besar+sering saat puncak
     *  hujan meteor asli.
     *  v4.0.41 gaya sparkle/Your Name (Wahyu: lebih smooth
     *  tidak kaku): lintasan kepala kurva Bezier kubik
     *  (cubicTo), ekor ribbon menirus mengikuti lintasan
     *  yang sudah dilewati (bukan garis lurus kaku),
     *  partikel sparkle mikro lahir di sepanjang lintasan
     *  lalu memudar+berkelip, ease-in-out muncul/hilang
     *  (meteorEase441/meteorFade441), jam meteor maju
     *  dengan deltaTime ter-clamp <=0,05 dtk
     *  (clampDtMs441) jadi sesudah layar mati/frame macet
     *  tidak melompat/pop-in. */
    private long meteorClock441=-1L, meteorLastMs441=0L;
    private void drawShootingStar(Canvas c,int w,int h,long nowMs,
                                  float starA,int weatherCode){
        // jam meteor ter-clamp, maju tiap frame digambar
        if(meteorClock441<0){ meteorClock441=nowMs; }
        else meteorClock441+=LiveLogic.clampDtMs441(
            nowMs-meteorLastMs441);
        meteorLastMs441=nowMs;
        if(starA<0.45f)return;
        if(weatherCode>=45)return; // kabut/hujan/badai: tidak
        int cloud=effCloud();
        if(cloud>45)return;        // hanya malam cukup cerah
        float shower=0f;
        if(sceneCalCache!=null)shower=LiveLogic.meteorShowerFactor(
            sceneCalCache.get(Calendar.MONTH)+1,
            sceneCalCache.get(Calendar.DAY_OF_MONTH));
        long cycleMs=LiveLogic.meteorCycleMs(shower);
        long durMs=LiveLogic.meteorDurationMs436(shower);
        long cyc=meteorClock441%cycleMs;
        long seed=meteorClock441/cycleMs;
        if(cyc>durMs){
            // puncak: meteor kedua menyusul setengah siklus
            if(shower>0.6f){
                long cyc2=(meteorClock441+cycleMs/2)%cycleMs;
                if(cyc2<=durMs){ cyc=cyc2; seed=seed*7+3; }
                else return;
            }else return;
        }
        double u=cyc/(double)durMs;
        double h1=Math.abs(Math.sin(seed*127.1)*43758.5453)%1.0;
        double h2=Math.abs(Math.sin(seed*311.7)*12543.123)%1.0;
        float dir=(seed%2L)==0L?1f:-1f;
        float scale=LiveLogic.meteorCometScale436(shower);
        float fade=LiveLogic.meteorFade441(u);
        float amp=starA*fade;
        if(amp<=0.02f)return;
        // titik kontrol Bezier kubik lintasan kepala:
        // masuk dari atas, melengkung halus, keluar bawah
        float x0=(float)(0.30+0.34*h1)*w;
        float y0=(float)(0.03+0.09*h2)*h;
        float x3=x0+dir*w*0.24f*scale, y3=y0+h*0.40f*scale;
        float x1=x0+dir*w*0.05f*scale, y1=y0+h*0.16f*scale;
        float x2=x3-dir*w*0.10f*scale, y2=y3-h*0.14f*scale;
        // posisi+tangen di parameter lintasan q (0..1)
        // dievaluasi dari ease, bukan u mentah
        double e=LiveLogic.meteorEase441(u);
        float[] head=meteorPoint441(x0,y0,x1,y1,x2,y2,x3,y3,e);
        float hx=head[0], hy=head[1];
        float tx=head[2], ty=head[3]; // tangen ternormalisasi
        float px=-ty, py=tx;
        // ekor ribbon: sampel lintasan yang sudah dilewati
        // (q dari e mundur sejauh rentang ekor), lebar
        // menirus ke ujung, alpha memudar kubik
        double tailSpan=0.62*Math.min(1.0,u*1.6);
        int[] cols441={0xFFFF5FD2,0xFF4D7DFF,0xFF62E6FF,0xFFFFFFFF};
        float[] wid441={0.040f,0.030f,0.019f,0.008f};
        float[] alp441={92f,120f,185f,255f};
        float[] off441={0.010f,-0.007f,0.003f,0f};
        int seg=28;
        float[][] pts441=new float[seg+1][];
        for(int i=0;i<=seg;i++){
            double d=i/(double)seg;
            double q=Math.max(0.0,e-tailSpan*d);
            pts441[i]=meteorPoint441(x0,y0,x1,y1,x2,y2,x3,y3,q);
        }
        p.setStyle(Paint.Style.FILL);
        for(int layer=0;layer<4;layer++){
            for(int i=0;i<seg;i++){
                double d0=i/(double)seg, d1=(i+1)/(double)seg;
                float taper0=(float)Math.pow(1.0-d0,1.35);
                float taper1=(float)Math.pow(1.0-d1,1.35);
                float w0=w*wid441[layer]*scale*taper0*0.5f;
                float w1=w*wid441[layer]*scale*taper1*0.5f;
                float ox0=-pts441[i][3]*w*off441[layer]*scale*taper0;
                float oy0=pts441[i][2]*w*off441[layer]*scale*taper0;
                float ox1=-pts441[i+1][3]*w*off441[layer]*scale*taper1;
                float oy1=pts441[i+1][2]*w*off441[layer]*scale*taper1;
                float a0=pts441[i][0]+ox0, b0=pts441[i][1]+oy0;
                float a1=pts441[i+1][0]+ox1, b1=pts441[i+1][1]+oy1;
                float nx0=-pts441[i][3], ny0=pts441[i][2];
                float nx1=-pts441[i+1][3], ny1=pts441[i+1][2];
                int alpha=(int)(alp441[layer]*amp
                    *Math.pow(1.0-d0,1.6));
                if(alpha<=2)continue;
                p.setColor(alpha(cols441[layer],alpha));
                lowerPath413.reset();
                lowerPath413.moveTo(a0+nx0*w0,b0+ny0*w0);
                lowerPath413.lineTo(a1+nx1*w1,b1+ny1*w1);
                lowerPath413.lineTo(a1-nx1*w1,b1-ny1*w1);
                lowerPath413.lineTo(a0-nx0*w0,b0-ny0*w0);
                lowerPath413.close();
                c.drawPath(lowerPath413,p);
            }
        }
        // inti putih ekor digambar Path.cubicTo persis
        // sub-kurva Bezier yang sudah dilewati kepala
        {
            double q0=Math.max(0.0,e-tailSpan);
            float[] sub=meteorSub441(x0,y0,x1,y1,x2,y2,x3,y3,q0,e);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(Math.max(1f,w*0.0035f*scale));
            p.setColor(alpha(0xFFFFFFFF,(int)(190*amp)));
            lowerPath413.reset();
            lowerPath413.moveTo(sub[0],sub[1]);
            lowerPath413.cubicTo(sub[2],sub[3],sub[4],sub[5],
                sub[6],sub[7]);
            c.drawPath(lowerPath413,p);
            p.setStyle(Paint.Style.FILL);
        }
        // partikel sparkle mikro: lahir di titik lintasan
        // saat kepala lewat, lalu hanyut tegak lurus,
        // berkelip, dan memudar (bukan titik diam di ekor)
        int sparkN443=LiveLogic.meteorSparkleCount443(26,
            batterySaver404); // saver: sparkle turun, kurva tetap
        for(int i=0;i<sparkN443;i++){
            double r1=Math.abs(Math.sin(seed*91.7+i*127.1)
                *43758.5453)%1.0;
            double r2=Math.abs(Math.sin(seed*57.3+i*311.7)
                *12543.123)%1.0;
            double birth=r1*0.82;
            double age=(u-birth)/0.30;
            if(age<0.0||age>1.0)continue;
            float[] bp=meteorPoint441(x0,y0,x1,y1,x2,y2,x3,y3,
                LiveLogic.meteorEase441(birth));
            float drift=(float)age*w*0.030f*scale;
            float sxp=bp[0]-bp[3]*drift*(float)(r2-0.5)*2f
                -bp[2]*drift*0.35f;
            float syp=bp[1]+bp[2]*drift*(float)(r2-0.5)*2f
                -bp[3]*drift*0.35f;
            float tw=0.55f+0.45f*(float)Math.sin(
                meteorClock441/130.0+i*2.39);
            float life=(float)Math.sin(Math.PI*age);
            int a=(int)(200*amp*life*tw);
            if(a<=3)continue;
            float rr=Math.max(0.8f,
                w*0.0022f*scale*(0.6f+0.4f*(float)r2)*life);
            p.setColor(alpha(i%4==0?0xFFFFB7EC:0xFFCFF4FF,a));
            c.drawCircle(sxp,syp,rr,p);
            if(i%5==0){ // kilau silang sparkle 4 arah
                float arm=rr*3.2f*tw;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(Math.max(0.7f,rr*0.45f));
                p.setColor(alpha(0xFFFFFFFF,(int)(a*0.75f)));
                c.drawLine(sxp-arm,syp,sxp+arm,syp,p);
                c.drawLine(sxp,syp-arm,sxp,syp+arm,p);
                p.setStyle(Paint.Style.FILL);
            }
        }
        // pecahan kecil memisah halus dari sisi ekor:
        // ekor biru tipis mengikuti tangen, kepala merah
        float frag=LiveLogic.meteorFragment436(u,shower);
        if(frag>0.02f){
            double fu=(u-0.35)/0.65;
            float sep=(float)(fu*fu*(3-2*fu));
            float fx=hx-tx*h*0.055f*scale
                +px*w*0.060f*scale*sep;
            float fy=hy-ty*h*0.055f*scale
                +py*w*0.060f*scale*sep+h*0.035f*sep;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            for(int i=0;i<12;i++){
                float d0=i/12f, d1=(i+1)/12f;
                float taper=1f-d0;
                p.setStrokeWidth(Math.max(0.7f,
                    w*0.006f*scale*taper));
                p.setColor(alpha(0xFF7D9DFF,
                    (int)(150*amp*frag*taper)));
                c.drawLine(fx-tx*h*0.11f*scale*d0,
                    fy-ty*h*0.11f*scale*d0,
                    fx-tx*h*0.11f*scale*d1,
                    fy-ty*h*0.11f*scale*d1,p);
            }
            p.setStyle(Paint.Style.FILL);
            drawFeatherGlow(c,fx,fy,w*0.020f*scale,0xFFFF6A4D,
                0.9f*amp*frag);
            p.setColor(alpha(0xFFFF8A5C,(int)(255*amp*frag)));
            c.drawCircle(fx,fy,Math.max(1.4f,w*0.0032f*scale),p);
        }
        // kepala: pijar cyan-putih menyatu langit, inti terang
        drawFeatherGlow(c,hx,hy,w*0.055f*scale,0xFF9DEBFF,
            1.1f*amp);
        drawFeatherGlow(c,hx,hy,w*0.026f*scale,0xFFFFFFFF,
            1.2f*amp);
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(0xFFFFFFFF,(int)(255*amp)));
        c.drawCircle(hx,hy,Math.max(2f,w*0.0048f*scale),p);
    }
    /** Sub-kurva Bezier kubik antara parameter a..b
     *  (de Casteljau dua kali): 4 titik kontrol untuk
     *  Path.cubicTo inti ekor meteor. */
    private float[] meteorSub441(float x0,float y0,
            float x1,float y1,float x2,float y2,
            float x3,float y3,double a,double b){
        // potong di b: ambil bagian kiri
        double[] lx=new double[4], ly=new double[4];
        double[] xs={x0,x1,x2,x3}, ys={y0,y1,y2,y3};
        lx[0]=xs[0]; ly[0]=ys[0];
        double[] tx=xs.clone(), ty=ys.clone();
        for(int k=1;k<4;k++){
            for(int i=0;i<4-k;i++){
                tx[i]=tx[i]+(tx[i+1]-tx[i])*b;
                ty[i]=ty[i]+(ty[i+1]-ty[i])*b;
            }
            lx[k]=tx[0]; ly[k]=ty[0];
        }
        if(a<=0.0)return new float[]{(float)lx[0],(float)ly[0],
            (float)lx[1],(float)ly[1],(float)lx[2],(float)ly[2],
            (float)lx[3],(float)ly[3]};
        // potong bagian kiri di a/b: ambil bagian kanan
        double t=a/Math.max(1e-9,b);
        double[] rx=new double[4], ry=new double[4];
        rx[3]=lx[3]; ry[3]=ly[3];
        tx=lx.clone(); ty=ly.clone();
        for(int k=1;k<4;k++){
            for(int i=3;i>=k;i--){
                tx[i]=tx[i-1]+(tx[i]-tx[i-1])*t;
                ty[i]=ty[i-1]+(ty[i]-ty[i-1])*t;
            }
            rx[3-k]=tx[3]; ry[3-k]=ty[3];
        }
        return new float[]{(float)rx[0],(float)ry[0],
            (float)rx[1],(float)ry[1],(float)rx[2],(float)ry[2],
            (float)rx[3],(float)ry[3]};
    }
    /** Titik + tangen ternormalisasi kurva Bezier kubik
     *  lintasan meteor di parameter q: {x,y,tx,ty}. */
    private float[] meteorPoint441(float x0,float y0,
            float x1,float y1,float x2,float y2,
            float x3,float y3,double q){
        double t=Math.max(0.0,Math.min(1.0,q));
        double v=1.0-t;
        double x=v*v*v*x0+3*v*v*t*x1+3*v*t*t*x2+t*t*t*x3;
        double y=v*v*v*y0+3*v*v*t*y1+3*v*t*t*y2+t*t*t*y3;
        double dx=3*v*v*(x1-x0)+6*v*t*(x2-x1)+3*t*t*(x3-x2);
        double dy=3*v*v*(y1-y0)+6*v*t*(y2-y1)+3*t*t*(y3-y2);
        double len=Math.max(1e-6,Math.hypot(dx,dy));
        return new float[]{(float)x,(float)y,
            (float)(dx/len),(float)(dy/len)};
    }
    /** v3.4.9 embun pagi saja (genangan DIBUANG atas permintaan):
     *  titik kilau kecil di vegetasi pagi lembap, kuat bila suhu
     *  mendekati titik embun (dew point Open-Meteo), memudar
     *  menjelang pukul 08.30. */
    private void drawMorningDew(Canvas c,int w,int h,long nowMs,double hour,
                                float t,int weatherCode,String key){
        boolean wetNow=(weatherCode>=51&&weatherCode<=67)
            ||(weatherCode>=80&&weatherCode<=82)||weatherCode>=95;
        float hum=smoothHumidF>=0?smoothHumidF:Weather.humidity(ctx);
        double dew=Weather.dewPoint(ctx);
        double temp=smoothTempF<900?smoothTempF:Weather.temp(ctx);
        float spreadF=dew>-90?clamp01((3.5-(temp-dew))/3.5):0f;
        float dawn=0f;
        if(hour>=4.5&&hour<=8.5)dawn=(float)Math.sin(Math.PI*(hour-4.5)/4.0);
        float dewF=dawn*Math.max(spreadF,
            (hum>=70||simDew)?1f:hum>=55?0.45f:0f);
        if(simDew)dewF=Math.max(dewF,0.85f);
        if(wetNow)dewF*=0.3f;
        if(dewF>0.03f){
            float baseY=key.equals("JP")?0.895f:key.equals("KR")?0.845f:0.835f;
            for(int i=0;i<42;i++){
                double h1=Math.abs(Math.sin(i*127.1)*43758.5453)%1.0;
                double h2=Math.abs(Math.sin(i*311.7)*12543.123)%1.0;
                float x=(float)(0.04+0.92*h1)*w;
                float y=h*(baseY-0.075f*(float)h2);
                float tw=0.35f+0.65f*(float)Math.pow(
                    0.5+0.5*Math.sin(nowMs/(1500.0+(i%5)*260)+i*2.39),3);
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(0xFFEAF6FF,(int)(150*dewF*tw)));
                c.drawCircle(x,y,Math.max(1.1f,w*0.0016f*(1f+(i%3)*0.5f)),p);
                if(tw>0.75f){
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(Math.max(1f,w*0.0009f));
                    p.setColor(alpha(0xFFFFFFFF,(int)(90*dewF*tw)));
                    float arm=w*0.006f;
                    c.drawLine(x-arm,y,x+arm,y,p);
                    c.drawLine(x,y-arm*0.7f,x,y+arm*0.7f,p);
                    p.setStyle(Paint.Style.FILL);
                }
            }
        }
    }
    /** v2.9.6: lampu apartemen & jalan Korea persis di jendela/titik
     *  aset (deteksi piksel KR.webp/KR-lamps.webp), dikurangi, ukuran
     *  wajar, tidak ada titik melayang di bukit/pohon/langit. Napas
     *  cahaya sangat halus per jendela. */
    private void drawKoreaTwinkle(Canvas c,int w,int h,long nowMs,double elev){
        // v3.6.9 jendela apartemen asli terdeteksi piksel KR.webp
        // (26 jendela, persegi persis jendelanya): INTERAKTIF nyala
        // satu-satu saat senja (ambang elevasi beda tiap jendela),
        // lalu mulai jam 12 malam Seoul mati satu-satu bergantian
        // (tiap jendela jam matinya beda, tersebar 00.00-01.20,
        // segelintir tetap menyala redup semalaman seperti penghuni
        // begadang), fajar padam alami mengikuti elevasi.
        // v4.0.26 jendela apartemen desain ulang: titik nyala
        // diturunkan dari grid APT_BLOCKS423 (bukan koordinat
        // aset lama yang sudah tidak selaras)
        java.util.ArrayList<float[]> winList=new java.util.ArrayList<>();
        for(int b=0;b<APT_BLOCKS423.length;b++){
            float x0=APT_BLOCKS423[b][0],x1=APT_BLOCKS423[b][1];
            float roof=APT_BLOCKS423[b][2];
            int cols=b==1||b==3?7:6;
            int floors=Math.max(6,Math.round((APT_BASE426-roof)/0.0165f));
            float cw=(x1-x0)/cols, fh=(APT_BASE426-roof)/floors;
            for(int f=0;f<floors;f++)for(int ci=0;ci<cols;ci++)
                if(LiveLogic.hash01(42700+b*131,f*cols+ci)<0.30)
                    winList.add(new float[]{x0+cw*(ci+0.20f),
                        roof+fh*(f+0.22f),cw*0.60f,fh*0.52f});
        }
        float[][] win=winList.toArray(new float[0][]);
        p.setStyle(Paint.Style.FILL);
        for(int i=0;i<win.length;i++){
            float wf2=duskF(elev,0.075-((i*37)%12)*0.010,0.13);
            if(wf2<=0.02f)continue;
            float late=1f;
            if(curSceneHour<5.0){
                double offAt=((i*53)%80)/60.0;
                if(i%9==4)late=0.35f;
                else late=1f-smooth((curSceneHour-offAt)/0.10);
            }
            if(late<=0.02f)continue;
            double tw=0.82+0.18*Math.sin(nowMs/(3200.0+(i%4)*650)+i*2.17);
            int warm=i%4==3?0xFFCFE4FF:0xFFFFD98A;
            p.setColor(alpha(warm,(int)(215*wf2*late*tw)));
            c.drawRect(win[i][0]*w,win[i][1]*h,
                       (win[i][0]+win[i][2])*w,(win[i][1]+win[i][3])*h,p);
        }
        // lampu jalan: pusat persis titik lampu jalan di KR-lamps.webp
        // v3.5.1 persis lampu taman tikungan jalan switchback berkelok
        float[][] road={{0.5980f,0.8018f},{0.5113f,0.8434f},
            {0.4880f,0.8798f},{0.5784f,0.9081f},{0.4313f,0.9146f},
            {0.3758f,0.9479f}};
        for(int i=0;i<road.length;i++){
            // lampu jalan menyala paling awal, berurutan menyusuri
            // tikungan jalan setapak saat senja
            float rf=duskF(elev,0.14-i*0.014,0.12);
            if(rf<=0.02f)continue;
            double tw=0.80+0.20*Math.sin(nowMs/2400.0+i*1.31);
            p.setColor(alpha(0xFFFFE3A8,(int)(225*rf*tw)));
            c.drawCircle(road[i][0]*w,road[i][1]*h,Math.max(1.6f,w*0.0028f),p);
        }
    }
    /** v3.5.3 riak permukaan danau/laut ikut angin ASLI: segmen
     *  riak pendek teradvaksi searah angin (rippleDrift terintegrasi
     *  dari km/jam + arah + hembusan). Tenang: sedikit, panjang,
     *  samar. Berangin: banyak, pendek-pendek (choppy), lebih
     *  terang dan cepat. Baris dekat kamera bergerak lebih cepat
     *  (paralaks). Terklip hanya permukaan air tiap lanskap. */
    private void drawWindRipples(Canvas c,int w,int h,long nowMs,float t,
                                 String key,int weatherCode){
        if(key.equals("KR"))return; // lereng, bukan air
        float waterY=key.equals("JP")?0.912f:0.858f;
        float wf=windFactor();
        float gust=0.75f+0.25f*gustNoise(nowMs,7.0);
        // v4.0.13 danau Korea sudah punya riak bervariasi di
        // overlay; riak angin umum di KR dikurangi supaya
        // tidak kembali jadi garis putus seragam yang ramai
        int n=(int)(26+70*wf);
        float dayF=0.35f+0.65f*t; // malam lebih redup
        boolean rain=(weatherCode>=51&&weatherCode<=67)
                    ||(weatherCode>=80&&weatherCode<=82);
        if(rain)dayF*=0.7f;
        c.save(); c.clipRect(0,h*waterY,w,h);
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<n;i++){
            double h1=Math.abs(Math.sin(i*127.1)*43758.5453)%1.0;
            double h2=Math.abs(Math.sin(i*311.7)*12543.123)%1.0;
            float fy=(float)((h2+i*0.61803)%1.0); // 0 garis air, 1 dekat
            float y=h*(waterY+(0.992f-waterY)*fy)
                +(float)Math.sin(nowMs/(900.0-400.0*wf)+i*2.3)
                 *h*0.0008f*(0.5f+wf);
            double adv=h1+rippleDrift*(0.55+0.65*fy);
            float x=(float)(((adv%1.0)+1.0)%1.0)*w;
            float len=w*(0.018f+0.030f*fy)*(1.15f-0.45f*wf);
            float tw=0.35f+0.65f*(float)Math.abs(
                Math.sin(nowMs/(1400.0-700.0*wf)+i*1.97));
            int a=(int)((26+74*wf)*dayF*tw*gust*(1f-fy*0.35f));
            if(a<=2)continue;
            p.setStrokeWidth(Math.max(1.2f,h*0.0018f*(0.7f+fy)));
            p.setColor(alpha(0xFFDFF2FA,a));
            c.drawLine(x-len/2f,y,x+len/2f,y,p);
            if(x<len)c.drawLine(x+w-len/2f,y,x+w+len/2f,y,p);
            if(x>w-len)c.drawLine(x-w-len/2f,y,x-w+len/2f,y,p);
        }
        p.setStyle(Paint.Style.FILL);
        c.restore();
    }
    /** v3.5.7 riak air kena hujan: tiap tetes yang menyentuh
     *  permukaan danau/laut membuat cincin elips mengembang lalu
     *  memudar (cincin kedua menyusul), percik kecil di awal.
     *  Jumlah & ukuran mengikuti derasnya hujan (gerimis sedikit
     *  kecil, hujan lebat/badai banyak), posisi deterministik,
     *  cincin bergeser sedikit tertiup angin. Terklip permukaan
     *  air tiap lanskap, masuk-keluar halus lewat smoothRainF. */
    private void drawRainRipples(Canvas c,int w,int h,long nowMs,float t,
                                 String key,int weatherCode){
        if(smoothRainF<=0.03f||key.equals("KR"))return;
        float waterY=key.equals("JP")?0.912f:0.858f;
        boolean drizzle=weatherCode>=51&&weatherCode<=57;
        boolean heavy=weatherCode==65||weatherCode==67
                    ||weatherCode==82||weatherCode>=95;
        int n=Math.max(4,(int)((drizzle?16:heavy?52:32)*smoothRainF));
        float dayF=0.40f+0.60f*t; // malam lebih redup
        float wf=windFactor();
        c.save(); c.clipRect(0,h*waterY,w,h);
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<n;i++){
            double h1=Math.abs(Math.sin(i*127.1)*43758.5453)%1.0;
            double h2=Math.abs(Math.sin(i*311.7)*12543.123)%1.0;
            double h3=Math.abs(Math.sin(i*74.7)*24634.634)%1.0;
            double period=drizzle?1500.0:heavy?850.0:1150.0;
            double ph=((nowMs/(period*(0.8+0.45*h3)))+h1*7.31)%1.0;
            float fy=(float)h2; // 0 garis air, 1 dekat kamera
            float x=w*(0.02f+0.96f*(float)h1)
                    +windEast()*wf*w*0.012f*(float)ph;
            float y=h*(waterY+(0.990f-waterY)*fy);
            float grow=(float)ph;
            float rx=w*(0.004f+0.021f*grow)*(0.65f+0.65f*fy)
                    *(drizzle?0.75f:heavy?1.15f:1f);
            float fade=(float)Math.pow(1.0-ph,1.5);
            int a=(int)(150*fade*dayF*smoothRainF);
            if(a>2){
                p.setStrokeWidth(Math.max(1.1f,h*0.0016f*(0.7f+fy)));
                p.setColor(alpha(0xFFE4F2FA,a));
                c.drawOval(new RectF(x-rx,y-rx*0.32f,x+rx,y+rx*0.32f),p);
            }
            // cincin kedua menyusul di belakangnya
            double ph2=ph-0.38;
            if(ph2>0){
                float rx2=rx*0.55f;
                int a2=(int)(95*Math.pow(1.0-ph2,1.5)*dayF*smoothRainF);
                if(a2>2){
                    p.setColor(alpha(0xFFD8ECF8,a2));
                    c.drawOval(new RectF(x-rx2,y-rx2*0.32f,
                                         x+rx2,y+rx2*0.32f),p);
                }
            }
            // percik tetes di awal sentuhan
            if(ph<0.16){
                float sp=1f-(float)(ph/0.16);
                p.setStrokeWidth(Math.max(1.1f,w*0.0018f));
                p.setColor(alpha(0xFFF2FAFF,
                        (int)(170*sp*dayF*smoothRainF)));
                float sh=h*(0.004f+0.006f*fy)*sp;
                c.drawLine(x,y,x+windEast()*wf*w*0.004f,y-sh,p);
            }
        }
        p.setStyle(Paint.Style.FILL);
        c.restore();
    }
    /** v3.5.7 bayangan pohon mengikuti matahari: arah berlawanan
     *  posisi matahari di busurnya (pagi bayangan ke kanan,
     *  sore ke kiri), panjang mengikuti ketinggian matahari
     *  (rendah = panjang, siang = pendek di bawah kanopi),
     *  ketajaman memudar saat mendung/hujan dan hilang malam.
     *  Pohon gundul musim dingin bayangannya lebih tipis. */
    private void drawTreeShadow(Canvas c,int w,int h,float baseX,
                                float baseY,float canopyW,String season){
        if(!sunIsDay)return;
        double elev=Math.sin(Math.PI*Math.max(0,Math.min(1,sunProg)));
        if(elev<0.04)return;
        float clear=1f-0.78f*Math.max(0f,Math.min(1f,smoothCloudF));
        clear*=1f-0.85f*smoothRainF;
        if(clear<=0.04f)return;
        float dir=sunProg<0.5?1f:-1f; // berlawanan matahari
        float len=canopyW*(0.30f+1.25f*(float)(1.0-elev));
        float cx=baseX+dir*len*0.42f;
        float rx=len*0.55f, ry=h*(0.008f+0.010f*(float)(1.0-elev));
        float seasonF=season.equals("winter")?0.45f
                    :season.equals("autumn")?0.80f:1f;
        float strength=clear*seasonF
                *(0.35f+0.65f*(float)Math.min(1,elev*1.6));
        // berlapis memudar ke tepi, bukan elips padat bertepi keras
        p.setStyle(Paint.Style.FILL);
        for(int i=0;i<4;i++){
            float f=i/3f;
            float shrink=1f-0.30f*f;
            int a=(int)(64*strength*(0.30f+0.24f*f));
            if(a<=1)continue;
            p.setColor(alpha(0xFF10222E,a));
            c.drawOval(new RectF(cx-rx*shrink,baseY-ry*shrink,
                                 cx+rx*shrink,baseY+ry*shrink),p);
        }
    }
    /** v3.4.6 pantulan Gunung Fuji + gerbang torii di permukaan
     *  danau Jepang: siluet cermin gepeng tersegmentasi garis riak
     *  mendatar yang bergeser sinus mengikuti angin — makin ke
     *  bawah makin lebar goyangnya dan makin pudar, seperti air
     *  sungguhan. Terklip hanya permukaan danau (y>=0,912). */
    private void drawLakeReflectionJP(Canvas c,int w,int h,long nowMs,float t){
        float waterY=0.912f;
        float dayF=0.30f+0.70f*Math.max(0.15f,t); // malam lebih redup
        // v3.5.3 kecepatan riak pantulan dari km/jam angin asli
        float ripple=0.45f+Math.min(windKmh(),36f)/16f;
        float wobAmp=0.55f+0.75f*windFactor();
        c.save(); c.clipRect(0,h*waterY,w,h);
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        // Fuji: segitiga lebar cermin, puncak salju paling dekat garis air
        for(int i=0;i<22;i++){
            float fy=i/21f;                        // 0 garis air, 1 bawah
            float y=h*(waterY+0.004f+0.072f*fy);
            float half=w*(0.055f+0.30f*fy);        // melebar ke bawah
            float wob=(float)Math.sin(nowMs/1400.0*ripple+i*1.93)
                      *w*(0.004f+0.016f*fy)*wobAmp
                      +windEast()*windFactor()*w*0.008f*fy;
            boolean snow=fy<0.30f;
            int col=snow?0xFFE8F0F6:0xFF7E97A8;
            int a=(int)((snow?86:64)*dayF*(1f-fy*0.72f));
            // segmen putus-putus riak, bukan garis padat
            for(int sgm=0;sgm<5;sgm++){
                float fx0=-1f+sgm*0.4f, fx1=fx0+0.30f;
                float ph=(float)Math.abs(Math.sin(i*7.31+sgm*3.17
                        +nowMs/2100.0*ripple));
                if(ph<0.22f)continue;
                p.setStrokeWidth(Math.max(1.4f,h*0.0022f));
                p.setColor(alpha(col,(int)(a*ph)));
                c.drawLine(w*0.5f+wob+fx0*half,y,
                           w*0.5f+wob+fx1*half,y,p);
            }
        }
        // Torii: dua tiang merah cermin + balok nuki, bergoyang riak
        for(float fx:new float[]{0.407f,0.593f}){
            for(int i=0;i<16;i++){
                float fy=i/15f;
                float y=h*(waterY+0.003f+0.058f*fy);
                float wob=(float)Math.sin(nowMs/1150.0*ripple+i*2.41
                          +(fx<0.5f?0:1.7))*w*(0.003f+0.013f*fy)*wobAmp;
                float len=w*(0.030f+0.020f*fy);
                float ph=0.45f+0.55f*(float)Math.abs(
                        Math.sin(i*5.73+nowMs/1700.0*ripple));
                p.setStrokeWidth(Math.max(1.6f,h*0.0028f));
                p.setColor(alpha(0xFFC83A2E,
                        (int)(118*dayF*ph*(1f-fy*0.65f))));
                c.drawLine(w*fx+wob-len/2f,y,w*fx+wob+len/2f,y,p);
            }
        }
        // balok atas torii: pita merah lebar sangat redup dekat garis air
        for(int i=0;i<4;i++){
            float fy=i/3f;
            float y=h*(waterY+0.002f+0.014f*fy);
            float wob=(float)Math.sin(nowMs/1300.0*ripple+i*2.9)
                      *w*0.006f;
            p.setStrokeWidth(Math.max(1.6f,h*0.0030f));
            p.setColor(alpha(0xFFB03328,(int)(62*dayF*(1f-fy*0.6f))));
            c.drawLine(w*0.365f+wob,y,w*0.635f+wob,y,p);
        }
        p.setStyle(Paint.Style.FILL);
        c.restore();
    }
    /** v3.7.8 efek kabut gunung Korea, atas permintaan Wahyu:
     *  "Nanti bisa kalau berkabut itu ada efek kabutnya."
     *  HANYA saat cuaca berkabut (kode 45/48, termasuk chip
     *  simulasi Kabut) atau visibilitas live rendah — faktor
     *  LiveLogic.koreaFogFactor, dismoothing supaya masuk/
     *  keluar halus. Pita kabut helai patah-patah (bukan oval
     *  lonjong) melayang pelan di antara punggungan gunung
     *  mengikuti arah + kecepatan angin asli, makin tebal ke
     *  kaki gunung; puncak tetap terbaca di atas kabut.
     *  Terklip sabuk gunung kiri Namsan, tidak menutupi jalan/
     *  danau di bawahnya. Cuaca cerah = tidak ada kabut sama
     *  sekali (kabut lembah permanen tetap dibuang). */

    /** v4.0.43 FULL MOUNTAIN WIPE + VECTOR REBUILD
     *  (prompt Wahyu): seluruh layer gunung lama dicabut
     *  (draw call, path, stroke rim, cache bitmap 421)
     *  dan dibangun ulang sebagai pass mandiri 3 lapis
     *  vektor di belakang Namsan Tower, menara lattice,
     *  5 apartemen, dan depth-band pesawat/contrail:
     *  M0 back range lima puncak asimetris (keseimbangan
     *  siluet lama dipertahankan, tertinggi x0,475),
     *  M1 mid range berlembah/celah, M2 front foothill
     *  tepat di atas garis atap apartemen + bukit Namsan.
     *  Tekstur saja, TANPA outline luar
     *  (outerStrokeEnabled=false): permukaan tiap lapis
     *  dipecah bidang tertutup lit/mid/shadow-crevice
     *  Path.cubicTo/quadTo, batas faset dari pertemuan
     *  fill antar-bidang. Warna 4 musim berlerp kontinu
     *  dari seasonProgress (LiveLogic.mountainColor443),
     *  salju/es bidang bersudut halus di sisi cahaya saat
     *  dingin, haze puncak dibatasi crestHazeCap 0,22.
     *  Cache offscreen berkey lengkap [sceneId,width,
     *  height,seasonBucket,timeBucket,eventBucket,
     *  weatherBucket,densityBucket,resolutionScale];
     *  entry lama tanpa bucket tidak pernah cocok.
     *  Tanpa saveLayer, save/restore berpasangan. */
    private static final boolean MTN_OUTER_STROKE443=false;
    private Bitmap mountainCache443=null;
    private long mountainKey443=Long.MIN_VALUE;
    private long mountainFailKey443=Long.MIN_VALUE;
    private static final float MTN_TOP443=.485f;
    private static final float MTN_BASE443=.718f;
    // M0: lima puncak kubah membulat asimetris, pelana
    // dangkal; M1/M2 bahu berlembah menurun ke tepi.
    private static final float[][] MTN_M0_443={
        {-.030f,.602f},{.018f,.580f},{.050f,.562f},{.072f,.552f},
        {.098f,.552f},{.120f,.562f},{.156f,.572f},{.204f,.576f},
        {.224f,.560f},{.244f,.546f},{.268f,.546f},{.290f,.558f},
        {.336f,.570f},{.386f,.574f},{.420f,.556f},{.442f,.536f},
        {.462f,.524f},{.490f,.524f},{.512f,.534f},{.536f,.552f},
        {.590f,.568f},{.644f,.556f},{.676f,.546f},{.692f,.540f},
        {.718f,.540f},{.734f,.550f},{.776f,.562f},{.820f,.568f},
        {.848f,.558f},{.864f,.553f},{.888f,.553f},{.904f,.562f},
        {.946f,.576f},{1.030f,.598f}};
    private static final float[][] MTN_M1_443={
        {-.030f,.652f},{.078f,.636f},{.168f,.614f},{.234f,.598f},
        {.280f,.590f},{.326f,.600f},{.400f,.620f},{.470f,.640f},
        {.560f,.614f},{.614f,.592f},{.660f,.583f},{.706f,.594f},
        {.780f,.616f},{.880f,.642f},{1.030f,.654f}};
    private static final float[][] MTN_M2_443={
        {-.030f,.698f},{.118f,.688f},{.218f,.668f},{.290f,.654f},
        {.340f,.647f},{.396f,.656f},{.480f,.674f},{.580f,.690f},
        {.690f,.668f},{.764f,.651f},{.820f,.643f},{.876f,.652f},
        {.946f,.670f},{1.030f,.694f}};
    // puncak faset per lapis: x,y puncak, x kaki kiri/kanan
    private static final float[][][] MTN_PEAKS443={
        {{.085f,.550f,-.030f,.204f},{.256f,.542f,.204f,.386f},
         {.475f,.520f,.386f,.590f},{.705f,.537f,.590f,.820f},
         {.876f,.550f,.820f,1.030f}},
        {{.280f,.590f,-.030f,.470f},{.660f,.583f,.470f,1.030f}},
        {{.340f,.647f,-.030f,.580f},{.820f,.643f,.580f,1.030f}}};
    private Path[][] mtnFacetLit443,mtnFacetShadow443;
    private Path mtnHill443;
    /** Punggungan kurva kubik mulus (Catmull-Rom -> Bezier
     *  cubicTo), bukan polyline patah. */
    private Path mountainRidgePath443(float[][] pts,int w,int h){
        Path path=new Path();
        path.moveTo(pts[0][0]*w,pts[0][1]*h);
        for(int i=0;i<pts.length-1;i++){
            float[] p0=pts[Math.max(0,i-1)],p1=pts[i];
            float[] p2=pts[i+1];
            float[] p3=pts[Math.min(pts.length-1,i+2)];
            float c1x=p1[0]+(p2[0]-p0[0])/6f;
            float c1y=p1[1]+(p2[1]-p0[1])/6f;
            float c2x=p2[0]-(p3[0]-p1[0])/6f;
            float c2y=p2[1]-(p3[1]-p1[1])/6f;
            path.cubicTo(c1x*w,c1y*h,c2x*w,c2y*h,
                p2[0]*w,p2[1]*h);
        }
        return path;
    }
    private float mountainRidgeY443(float[][] pts,float fx){
        for(int q=0;q<pts.length-1;q++){
            if(fx>=pts[q][0]&&fx<=pts[q+1][0]){
                float u=(fx-pts[q][0])
                    /Math.max(1e-6f,pts[q+1][0]-pts[q][0]);
                u=u*u*(3f-2f*u);
                return pts[q][1]+(pts[q+1][1]-pts[q][1])*u;
            }
        }
        return pts[pts.length-1][1];
    }
    private Bitmap buildMountainLayers443(int w,int h,Bitmap fg,
            double seasonProgress,int densityBucket){
        int top=(int)(h*MTN_TOP443);
        int band=Math.max(1,(int)(h*0.80f)-top);
        Bitmap bmp=Bitmap.createBitmap(w,band,
            Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(bmp);
        c.translate(0,-top);
        Paint mp=new Paint(Paint.ANTI_ALIAS_FLAG
            |Paint.FILTER_BITMAP_FLAG|Paint.DITHER_FLAG);
        mp.setStyle(Paint.Style.FILL); // outerStrokeEnabled=false
        float[][][] layers={MTN_M0_443,MTN_M1_443,MTN_M2_443};
        mtnFacetLit443=new Path[3][];
        mtnFacetShadow443=new Path[3][];
        float snow=LiveLogic.mountainSnow443(seasonProgress);
        for(int li=0;li<3;li++){
            Path ridge=mountainRidgePath443(layers[li],w,h);
            Path mask=new Path(ridge);
            mask.lineTo(1.03f*w,MTN_BASE443*h);
            mask.lineTo(-.03f*w,MTN_BASE443*h);
            mask.close();
            int lit=LiveLogic.mountainColor443(seasonProgress,li,0);
            int mid=LiveLogic.mountainColor443(seasonProgress,li,1);
            int shadow=LiveLogic.mountainColor443(seasonProgress,li,2);
            int snowCol=LiveLogic.mountainColor443(seasonProgress,li,3);
            int np=MTN_PEAKS443[li].length;
            mtnFacetLit443[li]=new Path[np];
            mtnFacetShadow443[li]=new Path[np];
            for(int pi=0;pi<np;pi++){
                float[] pk=MTN_PEAKS443[li][pi];
                float sx=pk[0]+(pi%2==0?.014f:-.011f);
                float midY=(pk[1]+MTN_BASE443)*.5f;
                // bidang lit: lereng kiri ke spur tengah
                Path litP=new Path();
                litP.moveTo(pk[0]*w,pk[1]*h);
                litP.cubicTo(((pk[0]+pk[2])*.5f-.014f)*w,
                    (pk[1]+.045f)*h,
                    ((pk[0]+pk[2])*.5f-.006f)*w,midY*h,
                    pk[2]*w,MTN_BASE443*h);
                litP.lineTo(sx*w,MTN_BASE443*h);
                litP.quadTo((sx+.011f)*w,midY*h,
                    (pk[0]+.004f)*w,(pk[1]+.072f)*h);
                litP.quadTo((pk[0]-.006f)*w,(pk[1]+.030f)*h,
                    pk[0]*w,pk[1]*h);
                litP.close();
                mtnFacetLit443[li][pi]=litP;
                // bidang shadow/crevice: spur ke lereng kanan
                Path shP=new Path();
                shP.moveTo(pk[0]*w,pk[1]*h);
                shP.quadTo((pk[0]+.015f)*w,(pk[1]+.042f)*h,
                    (pk[0]+.004f)*w,(pk[1]+.072f)*h);
                shP.quadTo((sx+.011f)*w,midY*h,
                    sx*w,MTN_BASE443*h);
                shP.lineTo(pk[3]*w,MTN_BASE443*h);
                shP.cubicTo(((pk[0]+pk[3])*.5f+.008f)*w,midY*h,
                    ((pk[0]+pk[3])*.5f+.016f)*w,(pk[1]+.048f)*h,
                    pk[0]*w,pk[1]*h);
                shP.close();
                mtnFacetShadow443[li][pi]=shP;
            }
            c.save(); c.clipPath(mask);
            // bidang mid dasar: gradasi punggungan->kaki
            float gradTop=li==0?.500f:li==1?.580f:.640f;
            mp.setShader(new LinearGradient(0,h*gradTop,0,
                MTN_BASE443*h,new int[]{lit,mid,shadow},
                new float[]{0f,.38f,1f},Shader.TileMode.CLAMP));
            c.drawRect(0,h*MTN_TOP443,w,MTN_BASE443*h,mp);
            mp.setShader(null);
            float depth=.50f+.25f*li;
            // faset lit/shadow tegas-halus, tepi feather tipis
            mp.setMaskFilter(new BlurMaskFilter(
                Math.max(1f,w*.0035f),BlurMaskFilter.Blur.NORMAL));
            for(int pi=0;pi<np;pi++){
                mp.setColor(alpha(lit,(int)(86*depth)));
                c.drawPath(mtnFacetLit443[li][pi],mp);
                mp.setColor(alpha(shadow,(int)(92*depth)));
                c.drawPath(mtnFacetShadow443[li][pi],mp);
            }
            // crevice faset sekunder deterministik per puncak
            // (2 bidang sempit melengkung, bukan noise/wash)
            for(int pi=0;pi<np;pi++){
                float[] pk=MTN_PEAKS443[li][pi];
                for(int k=0;k<2;k++){
                    float fx=pk[0]+(k==0?-.055f:.048f)
                        +(float)LiveLogic.hash01(4430+li*17+pi,k)*.02f;
                    float fy=mountainRidgeY443(layers[li],fx)+.028f;
                    Path cr=new Path();
                    cr.moveTo(fx*w,fy*h);
                    cr.quadTo((fx+.012f)*w,(fy+.055f)*h,
                        (fx+.004f)*w,(fy+.115f)*h);
                    cr.quadTo((fx-.010f)*w,(fy+.060f)*h,
                        (fx-.016f)*w,(fy+.018f)*h);
                    cr.close();
                    mp.setColor(alpha(k==0?shadow:lit,
                        (int)((k==0?44:34)*depth)));
                    c.drawPath(cr,mp);
                }
            }
            mp.setMaskFilter(null);
            // tekstur hutan scallop mengikuti kontur, di bawah
            // pita puncak bersih; tone faset musim yang sama
            int veg=(int)((li==0?420:li==1?560:700)
                *(0.7f+0.15f*Math.max(1,Math.min(8,densityBucket))));
            for(int i=0;i<veg;i++){
                float fx=-0.01f+1.02f
                    *(float)LiveLogic.hash01(4440+li*101,i);
                float topY=mountainRidgeY443(layers[li],fx);
                float vd=(float)LiveLogic.hash01(4450+li*103,i);
                float fy=topY+0.020f+vd*vd
                    *Math.max(0.01f,MTN_BASE443-topY-0.016f);
                float sz=w*(0.0034f+0.0020f*li+0.0042f*vd)
                    *(0.7f+0.7f*(float)LiveLogic.hash01(4460+li,i));
                int vc=i%3==0?lit:i%3==1?mid:shadow;
                mp.setColor(alpha(vc,
                    (int)((52+58*vd)*depth)));
                Path sc=new Path();
                sc.addOval(new RectF(fx*w-sz*1.35f,fy*h-sz*1.6f,
                    fx*w+sz*1.35f,fy*h),Path.Direction.CW);
                c.drawPath(sc,mp);
            }
            // salju/es: bidang bersudut tegas-halus di sisi
            // menghadap cahaya dekat puncak, bukan blob rata
            if(snow>0.03f){
                for(int pi=0;pi<np;pi++){
                    float[] pk=MTN_PEAKS443[li][pi];
                    float sw=.052f-.008f*li;
                    Path cap=new Path();
                    cap.moveTo((pk[0]-sw)*w,(pk[1]+.030f)*h);
                    cap.quadTo((pk[0]-sw*.45f)*w,(pk[1]+.004f)*h,
                        pk[0]*w,pk[1]*h);
                    cap.quadTo((pk[0]+sw*.30f)*w,(pk[1]+.010f)*h,
                        (pk[0]+sw*.55f)*w,(pk[1]+.034f)*h);
                    cap.quadTo((pk[0]+sw*.10f)*w,(pk[1]+.026f)*h,
                        (pk[0]-sw*.25f)*w,(pk[1]+.040f)*h);
                    cap.close();
                    mp.setColor(alpha(snowCol,
                        (int)(210*snow*(1f-.18f*li))));
                    c.drawPath(cap,mp);
                }
            }
            c.restore();
        }
        // bukit Namsan (bagian M2): kubah hutan menyatu
        // lereng di bawah menara, palet depan musim sama
        {
            float[][] hill={{.360f,.718f},{.500f,.692f},
                {.640f,.662f},{.760f,.642f},{.850f,.638f},
                {.950f,.656f},{1.030f,.692f}};
            Path hp=mountainRidgePath443(hill,w,h);
            mtnHill443=new Path(hp);
            Path hm=new Path(hp);
            hm.lineTo(1.03f*w,MTN_BASE443*h);
            hm.lineTo(.360f*w,MTN_BASE443*h); hm.close();
            int lit=LiveLogic.mountainColor443(seasonProgress,2,0);
            int mid=LiveLogic.mountainColor443(seasonProgress,2,1);
            int shadow=LiveLogic.mountainColor443(seasonProgress,2,2);
            c.save(); c.clipPath(hm);
            mp.setShader(new LinearGradient(0,h*.63f,0,
                MTN_BASE443*h,new int[]{lit,mid,shadow},
                new float[]{0f,.55f,1f},Shader.TileMode.CLAMP));
            c.drawRect(0,h*.63f,w,MTN_BASE443*h,mp);
            mp.setShader(null);
            for(int i=0;i<520;i++){
                float fx=.365f+.655f
                    *(float)LiveLogic.hash01(4470,i);
                float topY=mountainRidgeY443(hill,fx);
                float vd=(float)LiveLogic.hash01(4480,i);
                float fy=topY+0.006f+vd*vd
                    *Math.max(0.01f,MTN_BASE443-topY-0.008f);
                float sz=w*(.0035f+.0060f*vd)
                    *(0.7f+0.7f*(float)LiveLogic.hash01(4490,i));
                int vc=i%3==0?lit:i%3==1?mid:shadow;
                mp.setColor(alpha(vc,(int)(60+70*vd)));
                Path sc=new Path();
                sc.addOval(new RectF(fx*w-sz*1.35f,fy*h-sz*1.6f,
                    fx*w+sz*1.35f,fy*h),Path.Direction.CW);
                c.drawPath(sc,mp);
            }
            mp.setColor(alpha(0xFFFFD98A,140));
            for(int i=0;i<26;i++){
                float fx=.55f+.42f*(float)LiveLogic.hash01(4500,i);
                float fy=.655f+.055f*(float)Math.abs(Math.sin(i*2.3));
                c.drawCircle(fx*w,fy*h,Math.max(1f,w*.0016f),mp);
            }
            c.restore();
        }
        // pulihkan 5 apartemen dari bitmap fg, klip ketat
        // (apartemen tetap di depan gunung, tidak diubah)
        if(fg!=null){
            float[][] keep={{.022f,.666f,.138f},{.187f,.656f,.298f},
                {.332f,.672f,.423f},{.457f,.663f,.568f},
                {.607f,.680f,.693f}};
            for(float[] k:keep){
                Rect src=new Rect((int)(k[0]*fg.getWidth()),
                    (int)(k[1]*fg.getHeight()),
                    (int)(k[2]*fg.getWidth()),
                    (int)(MTN_BASE443*fg.getHeight()));
                RectF dst=new RectF(k[0]*w,k[1]*h,k[2]*w,
                    MTN_BASE443*h);
                c.drawBitmap(fg,src,dst,mp);
            }
        }
        mp.setShader(new LinearGradient(0,h*0.76f,0,h*0.80f,
            new int[]{0x00000000,0xFF000000},null,
            Shader.TileMode.CLAMP));
        mp.setXfermode(new PorterDuffXfermode(
            PorterDuff.Mode.DST_OUT));
        c.drawRect(0,h*0.76f,w,h*0.80f,mp);
        mp.setXfermode(null); mp.setShader(null);
        return bmp;
    }
    /** Cahaya faset mengikuti azimut matahari/bulan asli:
     *  sisi menghadap sumber terang (hangat senja, rim
     *  perak-biru malam dingin), sisi lawan gelap.
     *  Hanya bidang faset, tanpa garis tepi/rim stroke. */
    private void drawKoreaMountainLight443(Canvas c,int w,int h){
        if(mtnFacetLit443==null)return;
        boolean useSun=frameSunStrength>=frameMoonStrength421
            &&frameSunStrength>0.02f;
        boolean useMoon=!useSun&&frameMoonStrength421>0.02f;
        if(!useSun&&!useMoon)return;
        double az=useSun?sunAA403[1]:moonAA403[1];
        double alt=useSun?sunAA403[0]:moonAA403[0];
        float lx=(float)LiveLogic.azimuthScreenX(az,frameAzLat);
        float dir=Math.max(-1f,Math.min(1f,(lx-.5f)*2.2f));
        float str=useSun?frameSunStrength:frameMoonStrength421;
        float low=clamp01(1.0-alt/28.0);
        int lightCol=useSun?lerpColor(0xFFFFF3D6,0xFFFF9A4D,low)
            :0xFFDCE9F5;
        drawSoftGlow(c,lx*w,h*(useSun?0.60f:0.58f),w*0.62f,
            lightCol,str*(useSun?0.20f:0.16f));
        c.save(); c.clipRect(0,h*MTN_TOP443,w,MTN_BASE443*h);
        p.setShader(null); p.setColorFilter(null);
        p.setStyle(Paint.Style.FILL);
        for(int li=0;li<3;li++){
            float depth=.50f+.25f*li;
            float aL=str*depth*(0.30f+0.70f*Math.max(0f,-dir));
            float aR=str*depth*(0.30f+0.70f*Math.max(0f,dir));
            float sL=str*depth*(0.25f+0.75f*Math.max(0f,dir));
            float sR=str*depth*(0.25f+0.75f*Math.max(0f,-dir));
            for(int pi=0;pi<mtnFacetLit443[li].length;pi++){
                p.setColor(alpha(lightCol,(int)(58*aL)));
                c.drawPath(mtnFacetLit443[li][pi],p);
                p.setColor(alpha(0xFF04141E,(int)(46*sL)));
                c.drawPath(mtnFacetLit443[li][pi],p);
                p.setColor(alpha(lightCol,(int)(58*aR)));
                c.drawPath(mtnFacetShadow443[li][pi],p);
                p.setColor(alpha(0xFF04141E,(int)(46*sR)));
                c.drawPath(mtnFacetShadow443[li][pi],p);
            }
        }
        p.setStyle(Paint.Style.FILL);
        c.restore();
    }
    private Path hillClip443=null;
    private long hillClipKey443=Long.MIN_VALUE;
    private void drawKoreaMountains443(Canvas c,int w,int h,
            Bitmap fg,ColorFilter tint,double elev,
            int weatherCode,float cloudF){
        double progress=LiveLogic.mountainSeasonProgress443(effDoy());
        int seasonBucket=LiveLogic.mountainSeasonBucket443(progress);
        int timeBucket=Math.max(0,Math.min(7,
            (int)Math.floor((elev+0.25)/0.16)));
        String hol=holidayName();
        int eventBucket=hol==null?0:(hol.hashCode()&1023)+1;
        boolean precip=(weatherCode>=51&&weatherCode<=67)
            ||(weatherCode>=71&&weatherCode<=77)
            ||(weatherCode>=80&&weatherCode<=86)||weatherCode>=95;
        int weatherBucket=weatherCode>=95?4
            :(weatherCode==45||weatherCode==48)?3
            :precip?2:cloudF>0.55f?1:0;
        int densityBucket=Math.max(1,Math.min(8,w/180));
        int resolutionScaleQ=Math.max(1,Math.round(w/1080f*4f));
        long key=LiveLogic.mountainCacheKey443(1,w,h,
            seasonBucket,timeBucket,eventBucket,weatherBucket,
            densityBucket,resolutionScaleQ);
        if(mountainCache443!=null&&mountainCache443.isRecycled()){
            mountainCache443=null; mountainKey443=Long.MIN_VALUE;
        }
        if(mountainCache443==null||mountainKey443!=key){
            if(mountainFailKey443==key&&mountainCache443==null)
                return;
            Bitmap old=mountainCache443;
            try{
                mountainCache443=buildMountainLayers443(w,h,fg,
                    progress,densityBucket);
                mountainKey443=key; mountainFailKey443=Long.MIN_VALUE;
                hillClip443=null; hillClipKey443=Long.MIN_VALUE;
                if(old!=null&&old!=mountainCache443
                        &&!old.isRecycled())old.recycle();
            }catch(Throwable t){
                mountainCache443=old;
                mountainFailKey443=key;
                if(old==null)return;
            }
        }
        p.setAlpha(255); p.setShader(null); p.setColorFilter(tint);
        p.setStyle(Paint.Style.FILL);
        c.drawBitmap(mountainCache443,0,h*MTN_TOP443,p);
        p.setColorFilter(null);
        // haze puncak dibatasi crestHazeCap 0,22: awan/
        // hujan/salju menurunkan saturasi lewat selubung
        // terpisah, siluet puncak tetap terbaca
        float crest=LiveLogic.crestHaze443(cloudF,
            precip?1f:0f,smoothFogF);
        if(crest>0.01f){
            p.setDither(true);
            p.setShader(new LinearGradient(0,h*0.50f,0,h*0.66f,
                new int[]{alpha(0xFFB9CBD2,(int)(255*crest)),
                    alpha(0xFFB9CBD2,(int)(255*crest*0.45f)),
                    alpha(0xFFB9CBD2,0)},
                new float[]{0f,0.55f,1f},Shader.TileMode.CLAMP));
            c.save(); c.clipRect(0,h*MTN_TOP443,w,MTN_BASE443*h);
            c.drawRect(0,h*0.50f,w,h*0.66f,p);
            c.restore();
            p.setShader(null); p.setDither(false);
        }
        // bukit belakang Namsan ikut musim: dingin salju
        // tipis, gugur hangat (di atas cache, terklip bukit)
        if(mtnHill443!=null){
            float[] smix=vegMix423();
            float win=smix[0], aut=smix[3];
            if(win>0.03f||aut>0.03f){
                if(hillClip443==null||hillClipKey443!=key){
                    hillClip443=new Path(mtnHill443);
                    hillClip443.lineTo(1.03f*w,MTN_BASE443*h);
                    hillClip443.lineTo(.360f*w,MTN_BASE443*h);
                    hillClip443.close();
                    hillClipKey443=key;
                }
                c.save(); c.clipPath(hillClip443);
                p.setStyle(Paint.Style.FILL);
                if(win>0.03f){
                    p.setColor(alpha(0xFFE8F0F4,(int)(52*win)));
                    for(int i=0;i<70;i++){
                        float fx=0.38f+0.60f
                            *(float)LiveLogic.hash01(4330,i);
                        float fy=0.645f+0.065f
                            *(float)LiveLogic.hash01(4331,i);
                        c.drawCircle(w*fx,h*fy,
                            Math.max(1f,w*0.0022f),p);
                    }
                }
                if(aut>0.03f){
                    p.setColor(alpha(0xFFC25E30,(int)(44*aut)));
                    c.drawRect(0,h*0.63f,w,MTN_BASE443*h,p);
                }
                c.restore();
            }
        }
        drawKoreaMountainLight443(c,w,h);
    }
    // x0,x1,yAtap per blok apartemen DESAIN ULANG v4.0.26:
    // lebih tinggi & bervariasi (dulu crop bitmap pendek
    // 0,67-0,742 ditambal semak oval = aneh kata Wahyu).
    private static final float[][] APT_BLOCKS423=
        {{0.016f,0.152f,0.638f},{0.170f,0.308f,0.618f},
         {0.326f,0.430f,0.652f},{0.448f,0.578f,0.626f},
         {0.596f,0.700f,0.654f}};
    private static final float APT_BASE426=0.762f;
    /** v4.0.26 apartemen Seoul DESAIN ULANG dari nol vektor
     *  detail: 5 blok tinggi bervariasi, muka gradasi +
     *  sisi samping gelap (kedalaman), bay vertikal, grid
     *  jendela berbingkai (siang kaca teal, malam sebagian
     *  menyala hangat), garis lantai, parapet + kotak atap,
     *  pintu masuk berkanopi, bayangan kontak. Tanpa
     *  balkon/AC (larangan Wahyu). Cerobong tepi kiri atap
     *  + salju atap + asap mengikuti koordinat baru ini. */
    private void drawKoreaApartments423(Canvas c,int w,int h,
            Bitmap fg,ColorFilter tint,float t){
        float fogF=Math.max(0f,Math.min(1f,smoothFogF));
        boolean winter=vegMix423()[0]>0.5f;
        int[] faceDay={0xFFCFC8B8,0xFFB9C2C6,0xFFD8CDB4,
                       0xFFAEBBC2,0xFFC6BBA6};
        int[] accentDay={0xFF7A8A96,0xFF5E7A8A,0xFF9A7A5E,
                         0xFF66788A,0xFF8A7460};
        for(int b=0;b<APT_BLOCKS423.length;b++){
            float x0=APT_BLOCKS423[b][0],x1=APT_BLOCKS423[b][1];
            float roof=APT_BLOCKS423[b][2],base=APT_BASE426;
            float bw=x1-x0,bh=base-roof;
            int face=lowerShadeSil423(faceDay[b],0xFF2A3442,t,0f,fogF,winter);
            int faceBot=lerpColor(face,0xFF101820,0.30f);
            int side=lerpColor(face,0xFF0C141E,0.42f);
            int accent=lowerShadeSil423(accentDay[b],0xFF1E2834,t,0f,fogF,winter);
            // bayangan kontak di kaki gedung
            drawWisp(c,w*(x0+bw/2f),h*(base+0.002f),w*bw*1.06f,
                h*0.008f,0xFF08120E,110);
            // sisi samping kanan (kedalaman)
            float sd=0.013f;
            poly383(c,new float[]{w*x1,h*roof,w*(x1+sd),h*(roof+0.009f),
                w*(x1+sd),h*base,w*x1,h*base},side,255);
            // muka utama gradasi vertikal
            p.setStyle(Paint.Style.FILL); p.setDither(true);
            gradCols3[0]=alpha(lerpColor(face,0xFFFFFFFF,0.10f),255);
            gradCols3[1]=alpha(face,255);
            gradCols3[2]=alpha(faceBot,255);
            p.setShader(new LinearGradient(0,h*roof,0,h*base,
                gradCols3,GRAD_POS3,Shader.TileMode.CLAMP));
            c.drawRect(w*x0,h*roof,w*x1,h*base,p);
            p.setShader(null); p.setDither(false);
            // bay vertikal aksen (2 strip) + garis lantai
            int cols=b==1||b==3?7:6;
            int floors=Math.max(6,Math.round(bh/0.0165f));
            p.setColor(alpha(accent,150));
            c.drawRect(w*(x0+bw*0.315f),h*roof,w*(x0+bw*0.345f),h*base,p);
            c.drawRect(w*(x0+bw*0.655f),h*roof,w*(x0+bw*0.685f),h*base,p);
            float fh=bh/floors;
            for(int f=1;f<floors;f++)
                line383(c,w*x0,h*(roof+fh*f),w*x1,h*(roof+fh*f),
                    lerpColor(face,0xFF0C141E,0.35f),90,
                    Math.max(0.8f,h*0.0011f));
            // grid jendela berbingkai
            float cw=bw/cols;
            for(int f=0;f<floors;f++)for(int colI=0;colI<cols;colI++){
                float wx=x0+cw*(colI+0.20f),wy=roof+fh*(f+0.22f);
                float ww=cw*0.60f,wh=fh*0.52f;
                float hv=(float)LiveLogic.hash01(42600+b*97,f*cols+colI);
                // bingkai
                p.setColor(alpha(lerpColor(face,0xFF0C141E,0.45f),255));
                c.drawRect(w*(wx-0.0016f),h*(wy-0.0016f),
                    w*(wx+ww+0.0016f),h*(wy+wh+0.0016f),p);
                int glass;
                if(t<0.42f&&hv<0.42f) // malam: sebagian menyala
                    glass=hv<0.10f?0xFFCFE4FF:0xFFFFD98A;
                else glass=lerpColor(0xFF2E4A5A,0xFF7FA8B8,
                    clamp01(t)*(0.35f+0.55f*hv));
                glass=lowerShadeSil423(glass,glass,t,0f,fogF,false);
                p.setColor(alpha(glass,255));
                c.drawRect(w*wx,h*wy,w*(wx+ww),h*(wy+wh),p);
                // mullion tengah + sorot kaca siang
                line383(c,w*(wx+ww/2f),h*wy,w*(wx+ww/2f),h*(wy+wh),
                    lerpColor(face,0xFF0C141E,0.40f),160,
                    Math.max(0.7f,w*0.0012f));
                if(t>0.5f){
                    p.setColor(alpha(0xFFFFFFFF,42));
                    c.drawRect(w*wx,h*wy,w*(wx+ww*0.42f),h*(wy+wh*0.55f),p);
                }
            }
            // parapet atap + lis terang + kotak atap (tangga lift)
            p.setColor(alpha(accent,255));
            c.drawRect(w*(x0-0.002f),h*(roof-0.0045f),
                w*(x1+0.002f),h*roof,p);
            line383(c,w*(x0-0.002f),h*(roof-0.0045f),w*(x1+0.002f),
                h*(roof-0.0045f),0xFFF2EDE0,150,Math.max(0.9f,h*0.0014f));
            float bx0=x0+bw*0.58f;
            p.setColor(alpha(lerpColor(face,0xFF0C141E,0.22f),255));
            c.drawRect(w*bx0,h*(roof-0.016f),w*(bx0+bw*0.24f),
                h*(roof-0.0045f),p);
            p.setColor(alpha(accent,255));
            c.drawRect(w*(bx0-0.002f),h*(roof-0.019f),
                w*(bx0+bw*0.24f+0.002f),h*(roof-0.016f),p);
            // pintu masuk + kanopi di kaki tengah
            float dx=x0+bw*0.44f;
            p.setColor(alpha(0xFF1C2A34,255));
            c.drawRect(w*dx,h*(base-0.020f),w*(dx+bw*0.12f),h*base,p);
            p.setColor(alpha(accent,255));
            c.drawRect(w*(dx-0.006f),h*(base-0.024f),
                w*(dx+bw*0.12f+0.006f),h*(base-0.020f),p);
            if(t<0.42f){ // lampu pintu malam
                p.setColor(alpha(0xFFFFE3A8,190));
                c.drawCircle(w*(dx+bw*0.06f),h*(base-0.026f),
                    Math.max(1.4f,w*0.0026f),p);
            }
            // tepi kiri terang / kanan gelap tegas
            line383(c,w*x0,h*roof,w*x0,h*base,0xFFF2EDE0,110,
                Math.max(0.9f,w*0.0016f));
            line383(c,w*x1,h*roof,w*x1,h*base,0xFF0C141E,170,
                Math.max(0.9f,w*0.0018f));
        }
    }
    private void drawKoreaMountainFog(Canvas c,int w,int h,long nowMs,
                                      float t,int weatherCode){
        double effVis=simCloud!=-999?20.0
            :LiveLogic.effectiveVisibilityKm(
                Weather.visibilityKm(ctx),
                Weather.metarVisKm406(ctx),
                nowMs-Weather.metarAt406(ctx)); // v4.0.6 METAR
        float target=(float)LiveLogic.koreaFogFactor(weatherCode,
            effVis); // v3.9.3
        boolean clear423=weatherCode==0||weatherCode==1;
        if(!clear423&&simCloud==-999
                &&nowMs-Weather.metarAt406(ctx)<90L*60*1000)
            target=Math.max(target,LiveLogic.metarFogFactor(
                Weather.metarVisKm406(ctx),
                Weather.metarCover406(ctx),
                Weather.metarWx406(ctx))*0.85f);
        if(clear423)target=0f; // cerah: target nol mutlak
        if(koreaFogF<0){ koreaFogF=target; koreaFogAt=nowMs; }
        else{
            double dt=Math.max(0,Math.min(4000,nowMs-koreaFogAt));
            // v4.0.23 audit flicker: dulu cerah memaksa
            // koreaFogF=0 seketika (pita kabut alpha s.d. ~74
            // hilang 1 frame saat kode berganti). Sekarang
            // memudar cepat tau 450ms menuju nol; keadaan
            // cerah menetap tetap kabut nol persis.
            double tau=simCloud!=-999?350.0:clear423?450.0:2600.0;
            double k=1.0-Math.exp(-dt/tau);
            koreaFogF+=(target-koreaFogF)*(float)k; koreaFogAt=nowMs;
            if(clear423&&koreaFogF<0.01f)koreaFogF=0f;
        }
        float f=clear423?koreaFogF
            :Math.max(koreaFogF,Math.min(1f,smoothFogF));
        if(f<=0.03f)return;
        int fogCol=lerpColor(0xFF93A9B8,0xFFF0F5F7,t);
        // v4.0.19 clip diperpanjang ke 0,86h dan alpha gradasi
        // turun ke NOL sebelum batas bawah: dulu alpha masih
        // ~40 di tepi clip 0,805h sehingga tekstur gunung kanan
        // di belakang Namsan terlihat patah/clipping horizontal.
        c.save(); c.clipRect(0,h*0.545f,w,h*0.86f);
        // selubung gradasi: tipis di puncak, tebal di kaki gunung.
        // v3.8.0 gradien di-cache per tinggi+warna+faktor kabut
        // terkuantisasi 1/32 (perubahan alpha antarlangkah <=2,
        // tidak terlihat); dulu shader+array baru tiap frame.
        int fogQ=Math.round(f*32f);
        if(cachedKoreaFogShader==null||cachedKoreaFogH!=h
                ||cachedKoreaFogCol!=fogCol||cachedKoreaFogQ!=fogQ){
            cachedKoreaFogH=h; cachedKoreaFogCol=fogCol;
            cachedKoreaFogQ=fogQ;
            float fq=fogQ/32f;
            // v4.0.23 kabut kotak panjang DIHALUSKAN: gradasi
            // sangat landai tanpa tepi kotak, puncak alpha
            // diturunkan, pita wisp panjang feather di bawah.
            cachedKoreaFogShader=new LinearGradient(0,h*0.54f,0,h*0.86f,
                new int[]{alpha(fogCol,0),alpha(fogCol,(int)(8*fq)),
                    alpha(fogCol,(int)(24*fq)),alpha(fogCol,(int)(12*fq)), // v4.0.35 kabut tidak menenggelamkan siluet
                    alpha(fogCol,0)},
                new float[]{0f,0.30f,0.58f,0.84f,1f},
                Shader.TileMode.CLAMP);
        }
        p.setDither(true);
        p.setShader(cachedKoreaFogShader);
        c.drawRect(0,h*0.54f,w,h*0.86f,p);
        p.setShader(null); p.setDither(false);
        // pita kabut melayang antar-punggungan, drift ikut angin
        float dir=windEast()>=0?1f:-1f;
        float speed=0.55f+windFactor()*1.7f;
        float[] bandY=KOREA_FOG_BAND_Y;
        for(int i=0;i<bandY.length;i++){
            float fy=i/(bandY.length-1f);
            double ph=((nowMs/130000.0*speed*(0.75+0.16*i))
                +i*0.37)%1.5-0.25;
            float cx=(float)(dir>0?ph:1.0-ph)*w;
            float cy=h*bandY[i]
                +(float)Math.sin(nowMs/9000.0+i*1.9)*h*0.004f;
            int a=(int)((20+26*fy)*(1f-0.45f*fy*fy)*f); // v4.0.35 pita kabut ditipiskan, siluet tetap terbaca
            drawWisp(c,cx,cy,w*(0.95f+0.35f*fy),h*(0.030f+0.016f*fy),
                     fogCol,a);
            drawWisp(c,cx+w*0.34f,cy+h*0.016f,w*0.80f,
                     h*(0.024f+0.012f*fy),fogCol,(int)(a*0.65f));
            drawWisp(c,cx-w*0.36f,cy-h*0.014f,w*0.70f,
                     h*(0.022f+0.010f*fy),fogCol,(int)(a*0.5f));
        }
        c.restore();
    }
    /** Kabut pagi SANGAT tipis hanya di atas permukaan air (danau
     *  Jepang/Korea, laut mercusuar) menjelang & sesudah matahari
     *  terbit. v3.6.2: kabut lembah yang menyusuri bukit/hutan
     *  dibuang atas permintaan Wahyu. */
    private float morningFogF423=-1f;
    private long morningFogAt423=0;
    private void drawMorningFog(Canvas c,int w,int h,long nowMs,
                                double hour,int weatherCode,String key){
        boolean rainy=(weatherCode>=51&&weatherCode<=67)
                    ||(weatherCode>=80&&weatherCode<=82);
        boolean fogCode=weatherCode==45||weatherCode==48;
        float dawn=0f;
        if(hour>=4.5&&hour<=8.5)
            dawn=(float)Math.sin(Math.PI*(hour-4.5)/4.0);
        // cerah menetap = nol persis; transisi kode cuaca
        // memudar tau 600ms, bukan hilang/muncul seketika
        float target423=(weatherCode==0||weatherCode==1)?0f
            :Math.max(dawn,fogCode?0.85f:rainy?0.30f:0f);
        if(morningFogF423<0){ morningFogF423=target423;
            morningFogAt423=nowMs; }
        else{
            double dt423=Math.max(0,Math.min(4000,
                nowMs-morningFogAt423));
            morningFogF423+=(target423-morningFogF423)
                *(float)(1.0-Math.exp(-dt423/600.0));
            morningFogAt423=nowMs;
        }
        float strength=morningFogF423;
        if(strength<=0.03f)return;
        // selalu tepat di atas air: JP danau 0,900; KR danau 0,950;
        // OTHER laut 0,845 — tidak naik ke lembah/bukit/hutan.
        float baseY=key.equals("JP")?0.900f:key.equals("KR")?0.950f:0.845f;
        float spanY=0.014f;
        float driftDir=windEast()>=0?1f:-1f;
        for(int i=0;i<5;i++){
            float fy=i/4f;
            float speed=(0.5f+windFactor()*1.6f)*(0.7f+0.3f*fy);
            double ph=((nowMs/90000.0*speed)+i*0.27)%1.6-0.3;
            float cx=(float)(driftDir>0?ph:1.0-ph)*w;
            float cy=h*(baseY-spanY*fy)
                    +(float)Math.sin(nowMs/7000.0+i*1.9)*h*0.004f;
            int a=(int)(34*strength*(1f-fy*0.55f));
            drawWisp(c,cx,cy,w*(0.72f+0.30f*fy),h*(0.020f+0.010f*fy),
                     0xFFEAF3F8,a);
            drawWisp(c,cx+w*0.18f,cy+h*0.010f,w*0.55f,h*0.016f,
                     0xFFF4F8FA,(int)(a*0.7f));
        }
    }
    /** v3.4.3 kasagumo: awan topi lentikular berlapis tepat di atas
     *  puncak Fuji berkawah (rim y~0,694 layar), napas lembut sin(t*0,45), geser
     *  mengikuti angin live, alpha dari riwayat hujan per jam
     *  (Weather.kasagumoAlpha) / simulasi paksa / sentuhan puncak.
     *  Badai & hujan deras: hilang diganti awan badai. */
    private void drawKasagumo(Canvas c,int w,int h,long nowMs,float t,
                              float cf,int weatherCode,String season){
        // v3.4.4 + v3.8.0 audit: alpha efektif satu sumber di
        // LiveLogic (semi/gugur penuh, panas tipis, dingin tidak
        // ada, salju/badai/hujan deras hilang) — panel memakai
        // fungsi yang sama persis.
        float seasonF=season.equals("spring")||season.equals("autumn")?1f
            :season.equals("summer")?0.35f:0f;
        boolean snowCode=LiveLogic.isSnowCode(weatherCode);
        float target=LiveLogic.kasagumoEffectiveAlpha(
            simKasagumo?1f:Weather.kasagumoAlpha(ctx),season,weatherCode);
        if(kasagumoF<0){ kasagumoF=target; kasagumoAt=nowMs; }
        else{
            double dt=Math.max(0,Math.min(4000,nowMs-kasagumoAt));
            double k=1.0-Math.exp(-dt/2200.0); // memudar halus antar target
            kasagumoF+=(target-kasagumoF)*(float)k; kasagumoAt=nowMs;
        }
        float boost=0f; // v4.0.23 sentuh dibuang
        float a=Math.min(1f,kasagumoF+0.45f*boost*seasonF*(snowCode?0f:1f));
        if(a<=0.02f)return;
        double breath=Math.sin(nowMs/1000.0*0.45);
        float cx=w*0.5f+windEast()*windFactor()*w*0.012f
                +(float)Math.sin(nowMs/17000.0)*w*0.004f+boost*w*0.010f;
        float cy=h*0.684f+(float)breath*h*0.0016f;
        float scale=(float)(1.0+0.022*breath+0.05*boost);
        int top=lerpColor(0xFF93A7BC,0xFFFFFFFF,t);
        int mid=lerpColor(0xFF7E93A9,0xFFF2F6FA,t);
        int under=lerpColor(0xFF54687E,0xFFB9C9D6,Math.min(1f,t+0.25f));
        if(cf>0.5f){ top=lerpColor(top,0xFFC3CED6,0.4f);
                     under=lerpColor(under,0xFF8A99A6,0.4f); }
        // tiga lensa bertumpuk makin kecil ke atas (topi lentikular)
        drawLens(c,cx,cy+h*0.004f,w*0.58f*scale,h*0.016f,under,(int)(120*a));
        drawLens(c,cx-w*0.006f,cy-h*0.005f,w*0.52f*scale,h*0.018f,mid,(int)(185*a));
        drawLens(c,cx+w*0.004f,cy-h*0.015f,w*0.40f*scale,h*0.015f,top,(int)(205*a));
        drawLens(c,cx,cy-h*0.023f,w*0.20f*scale,h*0.011f,top,(int)(170*a));
        if(boost>0.03f) // pendaran sentuh halus di tepi atas topi
            drawWisp(c,cx,cy-h*0.034f,w*0.40f*scale,h*0.012f,
                     0xFFFFE9C4,(int)(90*boost));
    }
    /** Lensa lentikular: ujung runcing kiri-kanan, tepi blur pudar. */
    private void drawLens(Canvas c,float cx,float cy,float len,float thick,
                          int col,int alphaV){
        if(alphaV<=2)return;
        p.setStyle(Paint.Style.FILL);
        p.setMaskFilter(blurFilter(Math.max(5f,thick*0.42f)));
        for(int i=0;i<3;i++){
            float f=1f-i*0.22f;
            lensPath.reset();
            lensPath.moveTo(cx-len/2f*f,cy);
            lensPath.quadTo(cx,cy-thick*f,cx+len/2f*f,cy);
            lensPath.quadTo(cx,cy+thick*0.72f*f,cx-len/2f*f,cy);
            lensPath.close();
            p.setColor(alpha(col,(int)(alphaV*(0.45f+0.20f*i))));
            c.drawPath(lensPath,p);
        }
        p.setMaskFilter(null);
    }
    // ===== v2.6: musim 4 negara, kabut lembah, asap kawah, beacon,
    // kunang-kunang, kartu double-tap =====
    private void drawV26Extras(Canvas c,int w,int h,long nowMs,double hour,
                               int weatherCode,String season,float nightF){
        String key=effCountry();
        boolean fourSeason=key.equals("KR")||key.equals("JP");
        // Musim semi: 14 kelopak sakura/bunga sangat pelan (JP & KR)
        if(fourSeason&&season.equals("spring")&&(key.equals("JP")||key.equals("KR"))){
            for(int i=0;i<6;i++){ // v3.4.9 sesekali 4 jam, jatuh pelan banget
                float ph=leafFallPhase(nowMs,i);
                if(ph<0)continue;
                float x=w*(0.06f+0.82f*((i*37)%10)/10f)
                    +(float)Math.sin(nowMs/5200.0+i*1.7)*w*0.035f
                    +windEast()*windFactor()*ph*w*0.10f;
                float y=h*(0.10f+0.72f*ph);
                float fd=(float)Math.sin(Math.PI*Math.min(1f,ph*1.05f));
                p.setColor(alpha(i%3==0?0xFFFDE2E8:0xFFF7B7C8,
                    (int)((110+(i%4)*26)*fd)));
                c.save(); c.translate(x,y);
                c.rotate((nowMs/160f+i*41)%360); // putaran sangat pelan
                Path petal=new Path(); // oval/tetesan tipis kelopak sakura
                petal.moveTo(0,-w*0.009f);
                petal.quadTo(w*0.006f,-w*0.002f,0,w*0.010f);
                petal.quadTo(-w*0.006f,-w*0.002f,0,-w*0.009f);
                petal.close(); c.drawPath(petal,p);
                c.restore();
            }
        }
        // Musim gugur: 12 helai daun hangat melayang pelan
        if(fourSeason&&season.equals("autumn")){
            int[] cols={0xFFFF9A4D,0xFFE86A3C,0xFFF2C14E};
            for(int i=0;i<5;i++){ // v3.4.9 sesekali 4 jam, pelan banget
                float ph=leafFallPhase(nowMs,i+3);
                if(ph<0)continue;
                float x=w*(0.08f+0.80f*((i*41)%10)/10f)
                    +(float)Math.sin(nowMs/4800.0+i*2.1)*w*0.032f
                    +windEast()*windFactor()*ph*w*0.11f;
                float y=h*(0.12f+0.70f*ph);
                float fd=(float)Math.sin(Math.PI*Math.min(1f,ph*1.05f));
                p.setColor(alpha(cols[i%3],(int)((66+(i%4)*20)*fd)));
                c.save(); c.translate(x,y);
                c.rotate((nowMs/150f+i*53)%360);
                c.drawOval(new RectF(-w*0.008f,-w*0.0045f,w*0.008f,w*0.0045f),p);
                c.restore();
            }
        }
        // Musim dingin: salju tipis di puncak & atap tradisional, meski cerah
        if(fourSeason&&season.equals("winter")){
            float[][] caps;
            if(key.equals("JP")){
                // v2.9.0 tudung salju Fuji sudah menyatu di aset baru
                caps=new float[][]{};
            }
            else if(key.equals("KR"))caps=new float[][]{{0.72f,0.40f,0.12f},{0.30f,0.64f,0.13f},{0.55f,0.68f,0.10f}};
            else caps=new float[][]{{0.50f,0.34f,0.16f}};
            // v2.7.11: kotak persegi salju dibuang total
        }
        // v3.4.6 kabut pagi khusus: danau Jepang / bukit Korea
        drawMorningFog(c,w,h,nowMs,hour,weatherCode,key);
        // Asap kawah tipis: Merapi (Jateng), Bromo/Semeru (Jatim), Mayon (PH)
        float[] volcano=null;
        volcano=null;
        if(volcano!=null){
            for(int i=0;i<5;i++){
                double u=((nowMs/26000.0)+i*0.2)%1.0; // naik sangat lambat
                float sx=volcano[0]*w+(float)(u*w*(0.02+0.10*windFactor()*windEast()))
                    +(float)Math.sin(nowMs/5000.0+i*1.9)*w*0.006f;
                float sy=volcano[1]*h-(float)(u*h*0.085);
                drawWisp(c,sx,sy,w*(0.05f+0.10f*(float)u),h*0.016f,
                         0xFFF0F2F4,(int)(52*(1-u)));
            }
        }
        // Aviation beacon merah berkedip pelan di puncak menara (malam)
        if(nightF>0.3f){
            float[][] beacons=null;
            // v2.9.4: ujung Namsan ditangani lampu AQI berkelip, bukan beacon merah
            if(beacons!=null){
                double blink=Math.sin(nowMs/1100.0);
                if(blink>0.25){
                    int a=(int)(220*nightF*Math.min(1,(blink-0.25)/0.5));
                    for(float[] b:beacons){
                        p.setColor(alpha(0xFFFF6666,a));
                        c.drawCircle(b[0]*w,b[1]*h,Math.max(2f,w*0.0035f),p);
                    }
                }
            }
        }
        // v3.4.9 kunang-kunang SAMAR sesekali mengikuti cuaca:
        // 9 ekor, hanya malam hangat (>=17C) lembap (>=55%) angin
        // tenang (<=18 km/jam) tidak hujan; aktif jendela 100 dtk
        // tiap 12 menit (simulasi musim selalu tampil untuk uji).
        boolean wetNow=(weatherCode>=51&&weatherCode<=67)
                    ||(weatherCode>=80&&weatherCode<=82)||weatherCode>=95;
        double ffTemp=smoothTempF<900?smoothTempF:Weather.temp(ctx);
        float ffHum=smoothHumidF>=0?smoothHumidF:Weather.humidity(ctx);
        double ffWind=smoothWindKmh>=0?smoothWindKmh:Weather.windSpeed(ctx);
        boolean ffWeather=simSeason!=null
            ||(ffTemp>=17.0&&(ffHum<0||ffHum>=55)&&ffWind<=18.0);
        boolean ffWindow=simSeason!=null||(nowMs%720_000L)<100_000L;
        if((season.equals("summer")||season.equals("spring")
                ||season.equals("autumn"))
                &&nightF>0.35f&&!wetNow&&ffWeather&&ffWindow
                &&hour>=19.0&&hour<=23.5){
            float win=(float)Math.sin(Math.PI*(hour-19.0)/4.5);
            float baseY=key.equals("JP")?0.885f:key.equals("KR")?0.860f:0.835f;
            for(int i=0;i<9;i++){
                double sd=i*2.399963; // sudut emas: sebaran merata
                float fx=w*(0.08f+0.84f*(float)((i*0.61803)%1.0))
                    +(float)Math.sin(nowMs/(3400.0+i*137)+sd)*w*0.045f
                    +(float)Math.sin(nowMs/910.0+sd*3)*w*0.008f;
                float fy=h*(baseY-0.055f*(float)((i*0.38197)%1.0))
                    +(float)Math.cos(nowMs/(2900.0+i*113)+sd*2)*h*0.016f;
                // kedip khas kunang-kunang: terang sebentar, gelap lama
                double blink=Math.sin(nowMs/(2600.0+i*97)+sd*5);
                float tw=blink>0.68?(float)((blink-0.68)/0.32):0f;
                if(tw<=0.02f)continue;
                float a=win*nightF*tw*0.55f; // samar-samar
                drawSoftGlow(c,fx,fy,w*0.013f,0xFFD8F79A,a*0.7f);
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(0xFFF2FFB8,(int)(170*a)));
                c.drawCircle(fx,fy,Math.max(1.8f,w*0.0032f),p);
            }
        }
    }


    private void drawMagpieCrane(Canvas c,int w,int h,long nowMs,double hour,
                                 int weatherCode,float nightF){
        if(nightF>0.62f)return;                       // malam: istirahat
        if(frameHideWild||weatherCode==65||weatherCode==67
                ||weatherCode==82||weatherCode>=95)return; // D.2 magpie berlindung
        String key=effCountry();
        if(key.equals("KR")){
            // v3.8.5: tupai Chuseok keluar interval 3 jam di
            // ranting magpie; selama tupai tampil magpie tidak
            // ditampilkan supaya tidak bertabrakan di ranting.
            if(squirrelsActive421(nowMs)){
                drawSquirrels383(c,w,h,nowMs,nightF);
                return; // magpie minggir selama tupai tampil
            }
            // v3.0.7: magpie HINGGAP di ranting pojok kiri atas saja,
            // lalu terbang KE ATAS menghilang, jeda, turun lagi ke
            // ranting yang sama. Tidak menyilang layar. v3.6.4 easing
            // akselerasi/deselerasi halus agar natural, tidak patah-patah.
            // v3.4.9 interval LAMA: siklus 24 menit wallpaper asli
            // (mayoritas hinggap, terbang jarang), simulasi negara
            // di aplikasi 72 dtk supaya bisa dilihat.
            double cycLen=simCountry!=null?72.0:1440.0;
            double cycle=(nowMs%(long)(cycLen*1000.0))/1000.0;
            double flyAt=cycLen-20.0;
            float perchX=w*0.252f, perchY=h*0.086f; // v4.0.17 celah ranting   // tengah ranting
            // v3.9.2 posisi hinggap (sway+bob) dihitung sekali,
            // dipakai juga crossfade lepas landas/mendarat.
            float sway0=branchSwayDeg(nowMs);
            LiveLogic.branchAnchorOffset420(sway0,
                (0.252-BR_PIVOT_X)*w,(0.086-BR_PIVOT_Y)*h,
                branchOff420);
            float perchDx=branchOff420[0],perchDy=branchOff420[1];
            // v4.0.32 pose hinggap dihitung sekali dan dipakai
            // juga crossfade, supaya kaki tidak meloncat saat
            // sprite hinggap berganti frame kepakan.
            double toTakeoff=cycle<flyAt?flyAt-cycle:-1;
            double sinceLanding=cycle<1.35?cycle:-1;
            LiveLogic.magpiePerchPose432(nowMs,toTakeoff,
                sinceLanding,windKmh(),branchGustKmh(),
                smoothStormF,magpiePose432);
            if(cycle<flyAt){                          // hinggap sangat lama
                drawMagpie(c,
                    perchX+perchDx+magpiePose432[0]*w,
                    perchY+perchDy+magpiePose432[1]*h,
                    w*0.036f,magpiePose432[5],nowMs,false,255,
                    magpiePose432[2],magpiePose432[3],
                    magpiePose432[4],Double.NaN);
            }else if(cycle<flyAt+6.0){                // terbang ke atas hilang
                double u=(cycle-flyAt)/6.0;
                LiveLogic.magpieFlightPose432(u,false,windEast(),
                    windKmh(),branchGustKmh(),smoothStormF,
                    magpieFlight432);
                double blend=LiveLogic.smooth01(u/0.08);
                if(blend<1){
                    // Pose ancang-ancang terakhir, sejajar titik
                    // awal lintasan terbang.
                    LiveLogic.magpiePerchPose432(nowMs,0,-1,
                        windKmh(),branchGustKmh(),smoothStormF,
                        magpiePose432);
                    drawMagpie(c,
                        perchX+perchDx+magpiePose432[0]*w,
                        perchY+perchDy+magpiePose432[1]*h,
                        w*0.036f,1f,nowMs,false,
                        (int)(255*(1-blend)),magpiePose432[2],
                        magpiePose432[3],magpiePose432[4],
                        Double.NaN);
                }
                drawMagpie(c,magpieFlight432[0]*w,
                    magpieFlight432[1]*h,w*magpieFlight432[3],
                    1f,nowMs,true,(int)(255*blend),
                    magpieFlight432[2],1f,1f,magpieFlight432[4]);
            }else if(cycle<flyAt+14.0){               // di luar layar atas
            }else{                                    // turun kembali
                double u=(cycle-flyAt-14.0)/6.0;
                LiveLogic.magpieFlightPose432(u,true,windEast(),
                    windKmh(),branchGustKmh(),smoothStormF,
                    magpieFlight432);
                double blend=LiveLogic.smooth01((u-0.92)/0.08);
                // Putar badan saat flare akhir: sprite terbang
                // menyempit, sprite hinggap melebar menghadap
                // kanan; bukan flip + ghost dua arah sekaligus.
                float turnFly=(float)Math.max(0.16,
                    Math.abs(Math.cos(Math.PI*blend/2)));
                float turnPerch=(float)Math.max(0.16,
                    Math.sin(Math.PI*blend/2));
                drawMagpie(c,magpieFlight432[0]*w,
                    magpieFlight432[1]*h,w*magpieFlight432[3],
                    -1f,nowMs,true,(int)(255*(1-blend)),
                    magpieFlight432[2],turnFly,1f,
                    magpieFlight432[4]);
                if(blend>0){
                    LiveLogic.magpiePerchPose432(nowMs,-1,0,
                        windKmh(),branchGustKmh(),smoothStormF,
                        magpiePose432);
                    drawMagpie(c,
                        perchX+perchDx+magpiePose432[0]*w,
                        perchY+perchDy+magpiePose432[1]*h,
                        w*0.036f,1f,nowMs,false,
                        (int)(255*blend),magpiePose432[2],
                        turnPerch,magpiePose432[4],Double.NaN);
                }
            }
        }else if(key.equals("JP")){
            // v3.0.7: bangau dibuang, diganti KAWANAN BLEKOK (kuntul)
            // 7 ekor formasi longgar, kecepatan konstan linear,
            // kepakan tiap burung beda fase.
            double cycle=(nowMs%58000L)/1000.0;
            if(cycle<20.0){
                double u=cycle/20.0;                  // linear, tanpa easing
                boolean ltr=((nowMs/58000L)%2L)==0L;
                float dir=ltr?1f:-1f;
                float cx=(float)(ltr?-0.16+1.32*u:1.16-1.32*u)*w;
                float cy=h*(0.24f-0.045f*(float)Math.sin(Math.PI*u));
                // v3.1: 7 ekor formasi V longgar (koreksi: 5-8 ekor)
                float[][] flock={{0f,0f,1f},{-0.062f,0.020f,0.94f},
                    {-0.070f,-0.024f,0.92f},{-0.130f,0.042f,0.88f},
                    {-0.122f,-0.050f,0.90f},{-0.196f,0.016f,0.84f},
                    {-0.188f,-0.030f,0.86f}};
                for(int i=0;i<flock.length;i++){
                    // v3.6.5 formasi blekok bernapas: skala formasi
                    // mengembang-menyusut sangat pelan, tiap burung
                    // bergeser fase sendiri (tidak kaku segaris).
                    float breathe=1f+0.10f*(float)Math.sin(nowMs/9000.0);
                    float bx=cx+dir*flock[i][0]*w*breathe
                        +(float)Math.sin(nowMs/3400.0+i*2.1)*w*0.004f;
                    float by=cy+flock[i][1]*h*breathe
                        +(float)Math.sin(nowMs/2600.0+i*1.6)*h*0.0030f;
                    drawBlekok(c,bx,by,w*0.030f*flock[i][2],dir,nowMs+i*190L);
                }
            }
        }else if(key.equals("OTHER")){
            // v2.7.9: kawanan camar mercusuar, agak banyak (11 ekor),
            // sesekali melintas siang/senja cuaca baik saja.
            if(weatherCode>=51)return;            // hujan/kabut/salju/badai: tidak
            double cycle=(nowMs%58000L)/1000.0;   // siklus 58 dtk
            if(cycle<20.0){                       // melintas 20 dtk
                double u=cycle/20.0; u=u*u*(3-2*u);
                boolean ltr=((nowMs/58000L)%2L)==0L;
                float dir=ltr?1f:-1f;
                float cx=(float)(ltr?-0.14+1.28*u:1.14-1.28*u)*w;
                float cy=h*(0.24f-0.05f*(float)Math.sin(Math.PI*u));
                // v2.7.10: kawanan longgar alami — offset tidak segaris,
                // ukuran konsisten menurut kedalaman, arah terbang sama.
                float[][] gull={{0f,0f,1f},{-0.058f,0.016f,0.95f},{-0.066f,-0.020f,0.92f},
                    {-0.124f,0.034f,0.88f},{-0.112f,-0.042f,0.90f},{-0.186f,0.018f,0.84f},
                    {-0.172f,-0.026f,0.86f},{-0.248f,0.044f,0.79f},{-0.232f,-0.052f,0.81f},
                    {-0.310f,0.008f,0.75f},{-0.296f,-0.034f,0.77f}};
                for(int i=0;i<11;i++){
                    float gx=cx+dir*gull[i][0]*w
                        +(float)Math.sin(nowMs/2100.0+i*2.3)*w*0.005f;
                    float gy=cy+gull[i][1]*h
                        +(float)Math.sin(nowMs/1600.0+i*1.7)*h*0.0035f;
                    float gs=w*0.026f*gull[i][2];
                    drawSeagull(c,gx,gy,gs,dir,nowMs+i*260L);
                }
            }
        }
    }
    private void drawSeagull(Canvas c,float x,float y,float s,float dir,long nowMs){
        // v2.9.8: camar siluet SVG CC0 ditint putih, kepakan meluncur
        double glideS=0.35+0.65*(0.5-0.5*Math.cos(nowMs/2600.0)); // v3.6.4 mulus
        float flapG=(float)(Math.sin(nowMs/300.0)*glideS);
        if(drawSprite(c,"gull",x,y,s*2.7f,dir>0,flapG*4f,250,0xFFF6F8F8,
                0.82f+0.18f*Math.abs(flapG)))return;
        // kepakan bergantian meluncur: amplitudo naik-turun pelan
        double glide=0.35+0.65*(0.5-0.5*Math.cos(nowMs/2600.0));
        float flap=(float)(Math.sin(nowMs/300.0)*glide);
        // sayap jauh abu, sayap dekat putih, ujung hitam
        for(int k=0;k<2;k++){
            float lift=(k==0?0.7f:1f)*(0.25f+0.75f*flap);
            p.setColor(k==0?0xFFC9D4DA:0xFFF6F8F8);
            Path wing=new Path();
            wing.moveTo(x,y);
            wing.quadTo(x-dir*s*0.25f,y-s*lift,x-dir*s*1.25f,y-s*(lift*0.62f));
            wing.quadTo(x-dir*s*0.45f,y-s*0.08f,x+dir*s*0.30f,y+s*0.10f);
            wing.close(); c.drawPath(wing,p);
            p.setColor(0xFF2A3036);
            Path tip=new Path();
            tip.moveTo(x-dir*s*1.25f,y-s*(lift*0.62f));
            tip.lineTo(x-dir*s*0.92f,y-s*(lift*0.50f));
            tip.lineTo(x-dir*s*0.80f,y-s*0.06f); tip.close(); c.drawPath(tip,p);
        }
        // ekor kipas, badan putih, kepala, paruh oranye
        p.setColor(0xFFE8EEF0);
        Path tail=new Path();
        tail.moveTo(x-dir*s*0.55f,y);
        tail.lineTo(x-dir*s*1.15f,y-s*0.16f);
        tail.lineTo(x-dir*s*1.18f,y+s*0.18f);
        tail.lineTo(x-dir*s*0.55f,y+s*0.16f); tail.close(); c.drawPath(tail,p);
        p.setColor(0xFFF8FAFA);
        c.drawOval(new RectF(x-s*0.62f,y-s*0.24f,x+s*0.62f,y+s*0.26f),p);
        c.drawCircle(x+dir*s*0.66f,y-s*0.24f,s*0.22f,p);
        p.setColor(0xFFF29A2E);
        Path beak=new Path();
        beak.moveTo(x+dir*s*0.84f,y-s*0.30f);
        beak.lineTo(x+dir*s*1.22f,y-s*0.16f);
        beak.lineTo(x+dir*s*0.82f,y-s*0.10f); beak.close(); c.drawPath(beak,p);
    }
    private void drawMagpie(Canvas c,float x,float y,float s,float dir,
            long nowMs,boolean flying,int alpha,float rotDeg,
            float scaleX,float scaleY,double flapPhase){
        // v4.0.32: desain magpie LAMA dikembalikan atas
        // permintaan Wahyu (sprite hinggap + frame kepakan
        // magpie-fly-0..11); vektor v4.0.28 dibuang.
        // Gerakannya disempurnakan: pitch mengikuti lintasan,
        // tempo kepakan berubah (kuat saat lepas landas/flare,
        // meluncur di tengah), hinggap menoleh/flick/hop
        // berpindah titik dengan ancang-ancang dan squash.
        if(flying){
            double ph=Double.isNaN(flapPhase)
                ?LiveLogic.magpieFlapPhase(nowMs):flapPhase;
            int fr0=((int)ph%12+12)%12, fr1=(fr0+1)%12;
            double frac=ph-Math.floor(ph);
            float bob=(float)Math.sin(ph/12.0*Math.PI*2-0.8)
                *s*0.045f;
            int a0=(int)(alpha*(1-frac)), a1=(int)(alpha*frac);
            boolean ok=false;
            if(a0>=4)ok=drawSprite(c,"magpie-fly-"+fr0,x,y+bob,
                    s*3.6f,dir<0,rotDeg,a0,0,scaleX,scaleY);
            if(a1>=4)ok=drawSprite(c,"magpie-fly-"+fr1,x,y+bob,
                    s*3.6f,dir<0,rotDeg,a1,0,scaleX,scaleY)||ok;
            if(ok)return;
        }else if(drawSprite(c,"magpie",x,y,s*3.5f,dir>0,
                // Kaki mengikuti dahan, badan hanya ikut
                // sebagian sway supaya tetap seimbang tegak.
                branchSwayDeg(nowMs)*0.28f+rotDeg,
                alpha,0,scaleX,scaleY))return;
        // Fallback vektor lama mengikuti pose yang sama.
        c.save(); c.translate(x,y); c.rotate(rotDeg);
        c.scale(scaleX,scaleY); c.translate(-x,-y);
        // v2.7.12: magpie hitam-putih ekor panjang bergradasi, sayap
        // dua segmen kepakan wajar (naik cepat, turun meluncur), perut
        // dan bercak sayap putih, kilau biru-hijau di ekor/sayap.
        double ph=nowMs/310.0; // v2.9.6 kepakan lebih halus
        float flap=flying?(float)(Math.sin(ph)+0.35*Math.sin(2*ph+0.6))/1.35f:0f;
        float bob=flying?(float)Math.sin(ph-0.7)*s*0.055f:0f;
        y+=bob;
        // ekor sangat panjang bergradasi, sedikit melengkung mengikuti kepakan
        float tailLift=flying?0.42f-0.18f*flap
            :1.05f+0.07f*(float)Math.sin(nowMs/620.0); // v3.6.5 ekor bergoyang
        p.setColor(0xFF12283E);
        Path tail=new Path();
        tail.moveTo(x-dir*s*0.35f,y+s*0.05f);
        tail.quadTo(x-dir*s*1.35f,y+s*tailLift*0.55f,x-dir*s*2.25f,y+s*tailLift);
        tail.lineTo(x-dir*s*2.05f,y+s*(tailLift+0.20f));
        tail.quadTo(x-dir*s*1.15f,y+s*(tailLift*0.55f+0.22f),x-dir*s*0.05f,y+s*0.34f);
        tail.close(); c.drawPath(tail,p);
        p.setColor(0xFF1E5A6E); // kilau ekor
        Path sheen=new Path();
        sheen.moveTo(x-dir*s*0.5f,y+s*0.14f);
        sheen.quadTo(x-dir*s*1.4f,y+s*tailLift*0.6f,x-dir*s*2.1f,y+s*(tailLift+0.06f));
        sheen.lineTo(x-dir*s*1.95f,y+s*(tailLift+0.16f));
        sheen.quadTo(x-dir*s*1.2f,y+s*(tailLift*0.6f+0.16f),x-dir*s*0.4f,y+s*0.28f);
        sheen.close(); c.drawPath(sheen,p);
        // sayap jauh (lebih gelap, di belakang badan)
        if(flying){
            float lift=0.30f+0.85f*flap;
            p.setColor(0xFF0E1622);
            Path wf=new Path();
            wf.moveTo(x-dir*s*0.10f,y-s*0.12f);
            wf.quadTo(x-dir*s*0.55f,y-s*lift,x-dir*s*1.30f,y-s*(lift*0.78f));
            wf.quadTo(x-dir*s*0.55f,y-s*0.02f,x+dir*s*0.30f,y+s*0.12f);
            wf.close(); c.drawPath(wf,p);
        }
        // badan hitam ramping, perut putih
        p.setColor(0xFF12161E);
        Path body=new Path();
        body.moveTo(x-dir*s*0.62f,y+s*0.02f);
        body.quadTo(x-dir*s*0.10f,y-s*0.46f,x+dir*s*0.52f,y-s*0.34f);
        body.quadTo(x+dir*s*0.78f,y-s*0.05f,x+dir*s*0.48f,y+s*0.24f);
        body.quadTo(x,y+s*0.42f,x-dir*s*0.62f,y+s*0.02f);
        body.close(); c.drawPath(body,p);
        p.setColor(0xFFF2F5F7);
        Path belly=new Path();
        belly.moveTo(x-dir*s*0.30f,y+s*0.16f);
        belly.quadTo(x+dir*s*0.10f,y-s*0.02f,x+dir*s*0.52f,y+s*0.02f);
        belly.quadTo(x+dir*s*0.46f,y+s*0.28f,x+dir*s*0.05f,y+s*0.38f);
        belly.quadTo(x-dir*s*0.22f,y+s*0.34f,x-dir*s*0.30f,y+s*0.16f);
        belly.close(); c.drawPath(belly,p);
        // sayap dekat: hitam kilau biru + bercak putih khas magpie
        float lift2=flying?0.38f+0.95f*flap:0.10f;
        p.setColor(0xFF18324E);
        Path wing=new Path();
        wing.moveTo(x-dir*s*0.05f,y-s*0.16f);
        wing.quadTo(x-dir*s*0.62f,y-s*lift2,x-dir*s*1.48f,y-s*(lift2*0.80f));
        wing.quadTo(x-dir*s*0.70f,y+s*0.02f,x+dir*s*0.38f,y+s*0.16f);
        wing.close(); c.drawPath(wing,p);
        p.setColor(0xFFF2F5F7);
        Path patch=new Path();
        patch.moveTo(x-dir*s*0.55f,y-s*(lift2*0.42f));
        patch.quadTo(x-dir*s*0.95f,y-s*(lift2*0.62f),x-dir*s*1.28f,y-s*(lift2*0.72f));
        patch.quadTo(x-dir*s*0.90f,y-s*(lift2*0.30f),x-dir*s*0.45f,y-s*0.02f);
        patch.close(); c.drawPath(patch,p);
        // kepala hitam, mata, paruh runcing
        p.setColor(0xFF10141C);
        c.drawCircle(x+dir*s*0.66f,y-s*0.42f,s*0.30f,p);
        p.setColor(0xFFFFFFFF);
        c.drawCircle(x+dir*s*0.74f,y-s*0.50f,Math.max(1.2f,s*0.045f),p);
        p.setColor(0xFF232830);
        Path beak=new Path();
        beak.moveTo(x+dir*s*0.90f,y-s*0.52f);
        beak.lineTo(x+dir*s*1.38f,y-s*0.38f);
        beak.lineTo(x+dir*s*0.88f,y-s*0.28f); beak.close(); c.drawPath(beak,p);
        if(!flying){ // kaki bertengger
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(Math.max(1.2f,s*0.05f)); p.setColor(0xFF232830);
            c.drawLine(x,y+s*0.36f,x-s*0.06f,y+s*0.62f,p);
            c.drawLine(x+dir*s*0.22f,y+s*0.34f,x+dir*s*0.18f,y+s*0.62f,p);
            p.setStyle(Paint.Style.FILL);
        }
        c.restore();
    }
    /** v2.9.6: ranting alami bercabang rekursif — batang menirus,
     *  cabang kecil menyebar deterministik, kuncup di ujung, salju
     *  halus hanya di sisi atas batang tebal & gumpalan kecil di
     *  percabangan (bukan garis putih kurus sepanjang ranting). */
    private void drawNaturalBranch(Canvas c,float x,float y,double ang,
                                   float len,float wid,int depth,long seed,
                                   float dim){
        if(depth<=0||len<4f||wid<0.6f){
            // kuncup ujung ranting
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFF5A4030,(int)(225*dim)));
            c.drawCircle(x,y,Math.max(1.3f,wid*1.5f),p);
            return;
        }
        double bend=Math.sin(seed*12.9898)*0.16;
        float mx=x+(float)Math.cos(ang+bend*0.5)*len*0.52f;
        float my=y+(float)Math.sin(ang+bend*0.5)*len*0.52f;
        float ex=x+(float)Math.cos(ang+bend)*len;
        float ey=y+(float)Math.sin(ang+bend)*len;
        // batang menirus: poligon segmen dari pangkal ke ujung
        float px=(float)-Math.sin(ang), py=(float)Math.cos(ang);
        float w0=wid, w1=wid*0.62f;
        Path seg=new Path();
        seg.moveTo(x+px*w0,y+py*w0);
        seg.quadTo(mx+px*(w0+w1)/2f,my+py*(w0+w1)/2f,ex+px*w1,ey+py*w1);
        seg.lineTo(ex-px*w1,ey-py*w1);
        seg.quadTo(mx-px*(w0+w1)/2f,my-py*(w0+w1)/2f,x-px*w0,y-py*w0);
        seg.close();
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(depth>=4?0xFF43301F:0xFF4E3826,(int)(242*dim)));
        c.drawPath(seg,p);
        // v3.8.4: salju ranting dibuang atas koreksi Wahyu.
        // cabang anak: 2-3, menyebar wajar, deterministik dari seed
        int kids=depth>=4?3:2;
        for(int i=0;i<kids;i++){
            double r1=Math.abs(Math.sin((seed+i*7)*78.233)*43758.5453)%1.0;
            double spread=(i-(kids-1)/2.0)*(0.42+0.30*r1)
                          +(Math.sin(seed*3.7+i)*0.10);
            float cl=len*(0.62f+0.16f*(float)r1);
            drawNaturalBranch(c,ex,ey,ang+bend+spread,cl,wid*0.60f,
                              depth-1,seed*3+i+1,dim);
        }
        // ranting samping kecil dari tengah batang
        if(depth>=3){
            double r2=Math.abs(Math.sin(seed*39.7)*24634.6)%1.0;
            double side=r2>0.5?1:-1;
            drawNaturalBranch(c,mx,my,ang+bend+side*(0.55+0.35*r2),
                              len*0.42f,wid*0.42f,depth-2,seed*5+2,dim);
        }
    }


    /** v4.0.20 daun bergetar/flutter ikut angin+gust; bila
     *  swayDeg != 0 posisi daun dirotasi mengelilingi pivot
     *  ranting yang sama dengan sprite+magpie. */
    private void drawCanopyLeaves420(Canvas c,int w,int h,float lush,
            float yellow,float peak,float x0,float x1,float y0,float y1,
            int maxLeaves,float dim,long seed,long nowMs,
            float swayDeg,float pivotXf,float pivotYf){
        if(lush<=0.03f&&yellow<=0.03f&&peak<=0.03f)return;
        int[] greens={0xFF1E7A3C,0xFF2E9E4F,0xFF57B84A,
            0xFF176B34,0xFF7CC95E,0xFF2F8F5B};
        int[] yellows={0xFFC9A227,0xFFD9B83C,0xFFA8A83A,
            0xFFB8862E,0xFF8FA33C};
        // v3.9.7 puncak gugur: merah maple, oranye, emas ginkgo
        // berlapis rimbun (akhir Okt-pertengahan Nov cantiknya)
        int[] peaks={0xFFC73E2E,0xFFD94F30,0xFFE86A3C,
            0xFFF2994A,0xFFF2C14E,0xFFA83226,0xFFE4572E};
        int nLush=(int)(maxLeaves*lush);
        int nYel=(int)(maxLeaves*0.55f*yellow);
        int nPeak=(int)(maxLeaves*1.25f*peak);
        p.setStyle(Paint.Style.FILL);
        for(int i=0;i<nLush+nYel+nPeak;i++){
            boolean pk=i>=nLush+nYel;
            boolean yel=!pk&&i>=nLush;
            double h1=Math.abs(Math.sin((seed+i)*127.1)*43758.5453)%1.0;
            double h2=Math.abs(Math.sin((seed+i)*311.7)*12543.123)%1.0;
            double h3=Math.abs(Math.sin((seed+i)*74.7)*24634.6)%1.0;
            float x=w*(x0+(x1-x0)*(float)h1);
            float y=h*(y0+(y1-y0)*(float)h2);
            float len=w*(0.016f+0.014f*(float)h3)
                *(yel?0.85f:pk?1.12f:1f);
            float rot=(float)(h1*360.0);
            if(nowMs!=0L){
                double fl=LiveLogic.leafFlutter420(nowMs,seed+i,
                    windKmh(),branchGustKmh(),smoothStormF);
                if(swayDeg!=0f){
                    LiveLogic.branchAnchorOffset420(swayDeg,
                        x-pivotXf*w,y-pivotYf*h,branchOff420);
                    x+=branchOff420[0]; y+=branchOff420[1];
                }
                x+=(float)fl*len*0.38f;
                y+=(float)Math.abs(fl)*len*0.16f;
                rot+=(float)fl*20f+swayDeg;
                len*=1f+0.08f*(float)fl;
            }
            c.save(); c.translate(x,y); c.rotate(rot);
            p.setColor(alpha(pk?peaks[i%peaks.length]
                :yel?yellows[i%yellows.length]
                :greens[i%greens.length],
                (int)((yel?205:228)*dim)));
            tmpRect.set(-len/2f,-len*0.20f,len/2f,len*0.20f);
            c.drawOval(tmpRect,p);
            c.restore();
        }
    }
    /** v3.0.4: pohon sakura Jepang musiman — dingin ranting gundul
     *  bersalju tanpa bunga, semi mekar, panas daun hijau, gugur
     *  momiji. Bunga statis lama sudah dihapus dari JP.webp. */
    private void drawJapanTrees(Canvas c,int w,int h,long nowMs,String season,float nightF){
        // v3.9.4 pohon Jepang fenologi per bulan sama seperti
        // ranting Korea: crossfade sprite berbobot tanggal
        float[] ph=curPheno();
        float[] pw=curPhenoWeights();
        String[] names={"tree-winter","tree-spring","tree-summer",
                        "tree-autumn"};
        int top=0,second=-1;
        for(int i=1;i<4;i++)if(pw[i]>pw[top])top=i;
        for(int i=0;i<4;i++)if(i!=top&&(second<0||pw[i]>pw[second]))
            second=i;
        String name=names[top];
        float wind=windFactor();
        float sway=(float)Math.sin(nowMs/(3600.0-1200.0*wind))*(0.28f+0.7f*wind)*windEast(); // v3.2.2
        int alpha=(int)(255*(1f-0.45f*nightF));
        // v3.5.7 bayangan pohon di tanah/tepi danau mengikuti
        // matahari: pagi memanjang ke kanan, siang pendek di bawah
        // kanopi, sore memanjang ke kiri; mendung/hujan memudarkan.
        drawTreeShadow(c,w,h,w*0.185f,h*0.908f,w*0.42f,season);
        drawTreeShadow(c,w,h,w*1.015f,h*0.918f,w*0.24f,season);
        // v3.9.5 tajuk membesar saat rimbun puncak panas,
        // menyusut sedikit saat menguning September
        float cs=LiveLogic.canopyScale(effDoy());
        float lush=LiveLogic.lushFactor(effDoy());
        float yel=LiveLogic.yellowingFactor(effDoy());
        float peak=LiveLogic.autumnPeakFactor(effDoy());
        // pohon kiri tepi danau + pohon kanan digeser ke tepi layar
        // dan diperkecil agar tidak menutupi lentera onsen
        drawSprite(c,name,w*0.185f+sway*w*0.004f,h*0.845f,w*0.42f*cs,false,sway*0.5f,alpha,0,1f);
        drawSprite(c,name,w*1.015f+sway*w*0.003f,h*0.868f,w*0.24f*cs,true,sway*0.5f,alpha,0,1f);
        if(second>=0&&pw[second]>0.04f){
            int a2=(int)(alpha*Math.min(1f,pw[second]*1.25f));
            drawSprite(c,names[second],w*0.185f+sway*w*0.004f,
                h*0.845f,w*0.42f*cs,false,sway*0.5f,a2,0,1f);
            drawSprite(c,names[second],w*1.015f+sway*w*0.003f,
                h*0.868f,w*0.24f*cs,true,sway*0.5f,a2,0,1f);
        }
        // lapisan daun ekstra rimbun / menguning di tajuk
        drawCanopyLeaves420(c,w,h,lush,yel,peak,0.005f,0.375f,
            0.795f,0.890f,110,1f-0.45f*nightF,31,nowMs,0f,0f,0f);
        drawCanopyLeaves420(c,w,h,lush,yel,peak,0.905f,1.0f,
            0.835f,0.900f,40,1f-0.45f*nightF,77,nowMs,0f,0f,0f);
        // kuncup di tajuk akhir dingin + bintik cahaya puncak panas
        if(ph[0]>0.05f){
            int nb=(int)(30*ph[0]);
            for(int i=0;i<nb;i++){
                double h1=Math.abs(Math.sin(i*173.1)*43758.5453)%1.0;
                double h2=Math.abs(Math.sin(i*97.7)*12543.123)%1.0;
                float x=w*(0.02f+0.34f*(float)h1);
                float y=h*(0.755f+0.115f*(float)h2);
                float r=w*(0.0038f+0.0032f*ph[0]);
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(0xFFB85C70,
                    (int)(210*(1f-0.45f*nightF)*Math.min(1f,ph[0]*1.5f))));
                c.drawOval(new RectF(x-r*0.7f,y-r,x+r*0.7f,y+r),p);
            }
        }
        if(ph[5]>0.05f&&nightF<0.4f){
            for(int i=0;i<12;i++){
                double h1=Math.abs(Math.sin(i*211.9)*43758.5453)%1.0;
                double h2=Math.abs(Math.sin(i*131.3)*12543.123)%1.0;
                float tw=0.5f+0.5f*(float)Math.sin(nowMs/1800.0+i*2.1);
                drawSoftGlow(c,w*(0.03f+0.32f*(float)h1),
                    h*(0.765f+0.105f*(float)h2),w*0.015f,0xFFFFE9A8,
                    0.28f*ph[5]*tw*(1f-nightF));
            }
        }
        // v3.0.7: lentera onsen foreground digambar ulang DI DEPAN
        // pohon interaktif, jadi lampunya tidak ketutupan pohon.
        drawSprite(c,"toro-foreground",w*0.884f,h*0.898f,w*0.287f,false,0f,
                (int)(255*(1f-0.35f*nightF)),0,1f);
    }
    /** v4.0.28 DESAIN ULANG ranting sakura kiri atas dari
     *  nol (Wahyu: terapkan desain ulang): sprite cabang
     *  lama diganti kerangka dahan vektor hidup — batang
     *  utama menirus melengkung masuk dari pojok, empat
     *  dahan besar (satu persis lewat titik hinggap magpie
     *  0,252/0,086), ranting kecil bercabang deterministik,
     *  kulit kayu bayang+sorot, gumpalan bunga/daun di
     *  sepanjang dahan mengikuti fenologi kontinu (mekar
     *  merah muda, daun muda, hijau pekat, warna gugur,
     *  gundul bersih tanpa salju di ranting). Satu pivot
     *  goyang yang sama dengan anchor magpie/daun/lampion.
     *  Tanpa saveLayer.
     *  v4.0.29 koreksi Wahyu (ranting tidak menempel kaya
     *  mengambang): batang induk tebal masuk dari pojok
     *  kiri atas keluar layar, SEMUA dahan berangkat dari
     *  simpul di batang itu, bunga/daun/kuncup bertangkai
     *  ke titik dahan/ranting (tidak disebar acak), dahan
     *  hinggap persis di bawah kaki magpie (0,252/0,097),
     *  tupai/lampion/bokjumeoni diselaraskan ke dahan baru. */

    /** v4.0.40 ranting diperdalam vektornya (gambar ranting
     *  gundul Wahyu): cabang anak rekursif 3 tingkat makin
     *  tipis bercabang dua tidak simetris, ujung berkuncup,
     *  semua menempel pangkalnya. Area hinggap magpie
     *  dikosongkan. Deterministik dari seed. */
    private void twig440(Canvas c,int w,int h,float x,float y,
            float ang,float len,float wid,int depth,int seed,
            float dim,float budAmt){
        if(depth<=0||len<0.006f)return;
        float hv=(float)LiveLogic.hash01(44010+seed,depth*17);
        float ex=x+(float)Math.cos(ang)*len;
        float ey=y+(float)Math.sin(ang)*len*0.72f;
        if(ex>0.17f&&ex<0.34f&&ey>0.060f&&ey<0.130f)return;
        float mx=(x+ex)/2f, my=(y+ey)/2f-h*0f
            +(hv-0.5f)*0.006f;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(alpha(0xFF33241C,(int)(225*dim)));
        p.setStrokeWidth(Math.max(0.7f,w*wid));
        lowerPath413.reset();
        lowerPath413.moveTo(x*w,y*h);
        lowerPath413.quadTo(mx*w,my*h,ex*w,ey*h);
        c.drawPath(lowerPath413,p);
        p.setColor(alpha(0xFF6E5040,(int)(120*dim)));
        p.setStrokeWidth(Math.max(0.5f,w*wid*0.4f));
        lowerPath413.reset();
        lowerPath413.moveTo(x*w,(y-0.0012f)*h);
        lowerPath413.quadTo(mx*w,(my-0.0012f)*h,ex*w,(ey-0.0012f)*h);
        c.drawPath(lowerPath413,p);
        p.setStyle(Paint.Style.FILL);
        if(depth==1){
            // kuncup ujung ranting
            float r=w*0.0032f*(0.7f+0.6f*budAmt);
            p.setColor(alpha(budAmt>0.3f?0xFFB85C70:0xFF5A4030,
                (int)(215*dim)));
            tmpRect.set(ex*w-r*0.7f,ey*h-r,ex*w+r*0.7f,ey*h+r);
            c.drawOval(tmpRect,p);
            return;
        }
        float spread=0.38f+0.30f*hv;
        twig440(c,w,h,ex,ey,ang-spread,len*(0.62f+0.16f*hv),
            wid*0.62f,depth-1,seed*3+1,dim,budAmt);
        twig440(c,w,h,ex,ey,ang+spread*0.82f,
            len*(0.58f+0.20f*(1f-hv)),wid*0.58f,depth-1,
            seed*3+2,dim,budAmt);
        if(hv>0.55f) // cabang tengah sesekali, tidak simetris
            twig440(c,w,h,mx,my,ang+(hv-0.5f)*0.5f,
                len*0.5f,wid*0.5f,depth-1,seed*3+3,dim,budAmt);
    }
    private void drawKoreaBranch428(Canvas c,int w,int h,long nowMs,
                                    float[] ph,float dim,float sway){
        // dahan: {x0,y0,x1,y1,x2,y2,lebar pangkal} kurva quad
        // pangkal tiap dahan = simpul di batang induk
        // (batang digambar di bawah, masuk dari pojok)
        float[][] limbs={
            {-0.010f,-0.005f,0.16f,0.008f,0.40f,0.030f,0.013f},
            {0.025f,0.018f,0.24f,0.022f,0.52f,0.052f,0.010f},
            {0.045f,0.040f,0.235f,0.118f,0.47f,0.122f,0.012f},
            {0.065f,0.062f,0.21f,0.125f,0.40f,0.160f,0.009f},
            {0.085f,0.080f,0.26f,0.145f,0.46f,0.175f,0.007f}};
        int bark=0xFF4A3428, barkDk=0xFF33241C, barkLt=0xFF6E5040;
        float bloom=ph[1], young=ph[3], green=Math.max(ph[4],ph[5]);
        float aut=Math.max(ph[6],ph[7]*0.7f);
        float leafAmt=Math.max(young,Math.max(green,aut));
        // v4.0.41 puncak musiman (Wahyu): semi sakura /
        // panas daun hijau / gugur daun warna memenuhi
        // hampir seluruh percabangan, bukan menggumpal di
        // ujung/tengah. peak441 0 di luar puncak (tampilan
        // lama persis), 1 di puncak penuh.
        float peak441=LiveLogic.branchPeak441(bloom,green,aut);
        int sv=c.save();
        try{
        c.rotate(sway,BR_PIVOT_X*w,BR_PIVOT_Y*h);
        // gumpalan daun/bunga belakang dahan (kedalaman)
        int backN441=10+Math.round(6*peak441);
        for(int li=0;li<limbs.length;li++){
            float[] L=limbs[li];
            for(int i=0;i<backN441;i++){
                float u=(0.18f-0.12f*peak441)
                    +(0.82f+0.11f*peak441)*i/(backN441-1f);
                float hv=(float)LiveLogic.hash01(42810+li,i);
                float ax=quad428(L[0],L[2],L[4],u);
                float ay=quad428(L[1],L[3],L[5],u);
                if(ax>0.18f&&ax<0.33f&&ay>0.065f&&ay<0.125f)
                    continue; // area hinggap magpie kosong
                float dir=i%2==0?-1f:1f;
                float x=ax+(hv-0.5f)*0.014f;
                float y=ay+dir*(0.007f+0.006f*hv);
                branchCluster428(c,w,h,x,y,ax,ay,li*16+i,bloom,
                    young,green,aut,dim,0.75f+0.30f*peak441);
            }
        }
        // v4.0.40 lapisan ranting belakang lebih gelap/tipis
        // bergeser: kedalaman, bukan satu bidang datar
        for(int li=0;li<limbs.length;li++){
            float[] L=limbs[li];
            for(int i=0;i<12;i++){
                float u0=i/12f,u1=(i+1)/12f;
                line383(c,(quad428(L[0],L[2],L[4],u0)+0.006f)*w,
                    (quad428(L[1],L[3],L[5],u0)-0.010f)*h,
                    (quad428(L[0],L[2],L[4],u1)+0.006f)*w,
                    (quad428(L[1],L[3],L[5],u1)-0.010f)*h,
                    0xFF2A1D16,(int)(150*dim),
                    Math.max(0.8f,w*L[6]*0.55f*(1f-0.8f*u0)));
            }
            for(int i=0;i<5;i++){
                float u=0.35f+0.6f*i/4f;
                float bx=quad428(L[0],L[2],L[4],u)+0.006f;
                float by=quad428(L[1],L[3],L[5],u)-0.010f;
                twig440(c,w,h,bx,by,(i%2==0?-0.85f:0.55f),
                    0.045f,0.0022f,3,700+li*11+i,dim*0.8f,ph[0]);
            }
        }
        // BATANG INDUK: massa tebal masuk dari pojok kiri
        // atas keluar layar, semua pangkal dahan menempel
        // di badannya (tidak ada dahan mulai di udara)
        {
            Path trunk=new Path();
            trunk.moveTo(-0.10f*w,-0.035f*h);
            trunk.lineTo(0.004f*w,-0.030f*h);
            trunk.quadTo(0.048f*w,0.010f*h,0.092f*w,0.072f*h);
            trunk.quadTo(0.108f*w,0.092f*h,0.088f*w,0.098f*h);
            trunk.quadTo(0.040f*w,0.062f*h,-0.010f*w,0.038f*h);
            trunk.lineTo(-0.10f*w,0.030f*h);
            trunk.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(barkDk,(int)(255*dim)));
            c.drawPath(trunk,p);
            Path trunkFace=new Path();
            trunkFace.moveTo(-0.10f*w,-0.035f*h);
            trunkFace.lineTo(-0.004f*w,-0.030f*h);
            trunkFace.quadTo(0.040f*w,0.008f*h,0.082f*w,0.068f*h);
            trunkFace.quadTo(0.092f*w,0.086f*h,0.076f*w,0.090f*h);
            trunkFace.quadTo(0.032f*w,0.054f*h,-0.016f*w,0.032f*h);
            trunkFace.lineTo(-0.10f*w,0.024f*h);
            trunkFace.close();
            p.setColor(alpha(bark,(int)(255*dim)));
            c.drawPath(trunkFace,p);
            // alur kulit memanjang mengikuti batang + sorot tepi
            for(int i=0;i<4;i++){
                float t=i/3f;
                line383(c,(-0.06f+0.05f*t)*w,(-0.012f+0.030f*t)*h,
                    (0.045f+0.038f*t)*w,(0.045f+0.040f*t)*h,
                    i%2==0?barkDk:barkLt,(int)(150*dim),
                    Math.max(1f,w*0.0022f));
            }
            line383(c,0.012f*w,-0.028f*h,0.090f*w,0.072f*h,
                barkLt,(int)(170*dim),Math.max(1.2f,w*0.003f));
            // simpul/collar di pangkal tiap dahan
            for(float[] L:limbs){
                p.setColor(alpha(barkDk,(int)(240*dim)));
                float nr=w*L[6]*0.85f;
                tmpRect.set(L[0]*w-nr,L[1]*h-nr*0.72f,
                    L[0]*w+nr,L[1]*h+nr*0.72f);
                c.drawOval(tmpRect,p);
            }
        }
        // dahan utama menirus: segmen bayang lalu badan+sorot
        for(int li=0;li<limbs.length;li++){
            float[] L=limbs[li];
            int seg=18;
            for(int i=0;i<seg;i++){
                float u0=(float)i/seg, u1=(float)(i+1)/seg;
                float x0=quad428(L[0],L[2],L[4],u0)*w;
                float y0=quad428(L[1],L[3],L[5],u0)*h;
                float x1=quad428(L[0],L[2],L[4],u1)*w;
                float y1=quad428(L[1],L[3],L[5],u1)*h;
                float wd=Math.max(1.1f,w*L[6]*(1f-0.78f*u0));
                line383(c,x0,y0+wd*0.28f,x1,y1+wd*0.28f,barkDk,
                    (int)(235*dim),wd);
                line383(c,x0,y0,x1,y1,bark,(int)(250*dim),wd*0.86f);
                line383(c,x0,y0-wd*0.30f,x1,y1-wd*0.30f,barkLt,
                    (int)(150*dim),Math.max(0.8f,wd*0.30f));
            }
            // v4.0.40 mata kayu + lentisel di sepanjang dahan
            for(int i=0;i<6;i++){
                float u=0.15f+0.8f*i/5f;
                float kx=quad428(L[0],L[2],L[4],u)*w;
                float ky=quad428(L[1],L[3],L[5],u)*h;
                float kr=w*L[6]*(1f-0.78f*u)*0.42f;
                p.setStyle(Paint.Style.FILL);
                p.setColor(alpha(barkDk,(int)(190*dim)));
                tmpRect.set(kx-kr,ky-kr*0.6f,kx+kr,ky+kr*0.6f);
                c.drawOval(tmpRect,p);
                p.setColor(alpha(barkLt,(int)(150*dim)));
                c.drawCircle(kx-kr*0.3f,ky-kr*0.25f,
                    Math.max(0.6f,kr*0.35f),p);
            }
            // ranting kecil bercabang dari dahan
            for(int i=0;i<11;i++){
                float u=0.24f+0.72f*i/10f;
                float hv=(float)LiveLogic.hash01(42830+li,i);
                float bx=quad428(L[0],L[2],L[4],u);
                float by=quad428(L[1],L[3],L[5],u);
                float dir=(i%2==0?-1f:1f);
                float len=0.035f+0.045f*hv;
                float ex=bx+len*(0.55f+0.45f*hv);
                float ey=by+dir*len*0.42f;
                float mx=(bx+ex)/2f, my=(by+ey)/2f-dir*0.008f;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(alpha(bark,(int)(240*dim)));
                p.setStrokeWidth(Math.max(1f,w*0.0038f*(1f-u*0.5f)));
                lowerPath413.reset();
                lowerPath413.moveTo(bx*w,by*h);
                lowerPath413.quadTo(mx*w,my*h,ex*w,ey*h);
                c.drawPath(lowerPath413,p);
                p.setStyle(Paint.Style.FILL);
                // v4.0.40 anak ranting rekursif dari tengah
                // dan ujung cabang kecil ini
                float ang440=(float)Math.atan2((ey-by)*h,(ex-bx)*w);
                twig440(c,w,h,mx,my,ang440+(dir>0?-0.55f:0.55f),
                    len*0.55f,0.0026f,3,300+li*31+i,dim,ph[0]);
                twig440(c,w,h,ex,ey,ang440-0.42f,len*0.48f,
                    0.0022f,3,400+li*31+i,dim,ph[0]);
                twig440(c,w,h,ex,ey,ang440+0.42f,len*0.44f,
                    0.0020f,3,500+li*31+i,dim,ph[0]);
                // ujung ranting: kuncup/bunga/daun kecil
                branchCluster428(c,w,h,
                    ex+(ex-bx)*0.10f,ey+(ey-by)*0.10f,ex,ey,
                    900+li*7+i,bloom,young,green,aut,dim,
                    0.55f+0.35f*peak441);
            }
        }
        // gumpalan depan lebih terang di sepanjang dahan
        int frontN441=8+Math.round(7*peak441);
        for(int li=0;li<limbs.length;li++){
            float[] L=limbs[li];
            for(int i=0;i<frontN441;i++){
                float u=(0.24f-0.16f*peak441)
                    +(0.76f+0.17f*peak441)*i/(frontN441-1f);
                float hv=(float)LiveLogic.hash01(42840+li,i);
                if(hv>0.25f+0.75f*Math.max(bloom,leafAmt)
                        +0.25f*peak441)continue;
                float ax=quad428(L[0],L[2],L[4],u);
                float ay=quad428(L[1],L[3],L[5],u);
                // area hinggap magpie dikosongkan: kaki dan
                // dahan terlihat jelas menempel
                if(ax>0.18f&&ax<0.33f&&ay>0.065f&&ay<0.125f)
                    continue;
                float dir=i%2==0?1f:-1f;
                float x=ax+(hv-0.5f)*0.012f;
                float y=ay+dir*(0.008f+0.006f*hv);
                branchCluster428(c,w,h,x,y,ax,ay,500+li*13+i,
                    bloom,young,green,aut,dim,1f+0.25f*peak441);
            }
        }
        // kuncup akhir dingin: menempel bertangkai pendek
        // di sepanjang dahan, bukan titik acak mengambang
        if(ph[0]>0.05f){
            for(int li=0;li<limbs.length;li++){
                float[] L=limbs[li];
                int nb=(int)(7*ph[0]);
                for(int i=0;i<nb;i++){
                    float u=0.22f+0.72f*(i+0.5f)/Math.max(1,nb);
                    float ax=quad428(L[0],L[2],L[4],u);
                    float ay=quad428(L[1],L[3],L[5],u);
                    float dir=i%2==0?-1f:1f;
                    float x=ax+0.004f, y=ay+dir*0.009f;
                    line383(c,ax*w,ay*h,x*w,y*h,0xFF5A4030,
                        (int)(220*dim),Math.max(0.8f,w*0.0016f));
                    float r=w*(0.0045f+0.004f*ph[0]);
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(alpha(0xFFB85C70,
                        (int)(220*dim*Math.min(1f,ph[0]*1.5f))));
                    tmpRect.set(x*w-r*0.7f,y*h-r,x*w+r*0.7f,y*h+r);
                    c.drawOval(tmpRect,p);
                    p.setColor(alpha(0xFFF2AECB,
                        (int)(160*dim*ph[0])));
                    c.drawCircle(x*w,y*h-r*0.45f,r*0.42f,p);
                }
            }
        }
        }finally{c.restoreToCount(sv);}
    }
    private float quad428(float a,float b,float cc,float u){
        float v=1f-u; return v*v*a+2f*v*u*b+u*u*cc;
    }
    /** Satu gumpalan bunga sakura / daun di ranting 428. */
    private void branchCluster428(Canvas c,int w,int h,float fx,
            float fy,float ax,float ay,int seed,float bloom,
            float young,float green,float aut,float dim,float scale){
        float hv=(float)LiveLogic.hash01(42860,seed);
        float x=fx*w, y=fy*h;
        // tangkai/petiole dari titik dahan ke gumpalan:
        // bunga/daun selalu terlihat menempel, tidak
        // mengambang di udara
        line383(c,ax*w,ay*h,x,y,0xFF5A4632,(int)(215*dim),
            Math.max(0.8f,w*0.0018f));
        if(bloom>0.04f&&hv<bloom+0.25f){
            float r=w*(0.013f+0.009f*hv)*scale
                *(0.55f+0.45f*bloom);
            // v4.0.41 klaster sakura berkelompok: bunga
            // utama + pendamping beda ukuran/tone/kedalaman
            // (plum lebih pekat di belakang, pucat di depan)
            drawBlossom(c,x-r*0.55f,y+r*0.30f,r*0.78f,
                hv*200f,dim*0.92f,true);
            drawBlossom(c,x,y,r,hv*360f,dim,seed%3==0);
            drawBlossom(c,x+r*0.95f,y+r*0.40f,r*0.70f,
                hv*270f,dim,false);
            if(bloom>0.8f&&scale>0.9f)
                drawBlossom(c,x+r*0.35f,y-r*0.75f,r*0.58f,
                    hv*140f,dim,seed%2==0);
            return;
        }
        float amt=Math.max(young,Math.max(green,aut));
        if(amt<=0.04f||hv>0.30f+0.70f*amt)return;
        // v4.0.41 palet daun lebih kaya: gugur merah bata/
        // oranye/kuning keemasan/russet, panas hijau
        // berlapis kedalaman (gelap belakang, terang depan)
        int[] pal441;
        if(aut>=green&&aut>=young)
            pal441=new int[]{0xFFB84A2E,0xFFE86A3C,0xFFF2C14E,
                0xFFD94F30,0xFF9A5A30};
        else if(young>green)
            pal441=new int[]{0xFF8FC97A,0xFF6FA85A,0xFFA8D88A};
        else pal441=new int[]{0xFF2E6038,0xFF3C7444,
            0xFF4E8A4E,0xFF67A85C,0xFF7FB86A};
        int col=pal441[Math.floorMod(seed,pal441.length)];
        float r=w*(0.014f+0.010f*hv)*scale*(0.6f+0.4f*amt);
        int sv=c.save();
        try{
        // daun mengarah keluar mengikuti tangkainya;
        // v4.0.41 berkelompok 3 daun sekipas (tengah +
        // dua sisi lebih kecil/gelap) supaya kanopi
        // puncak rimbun bervolume, bukan daun tunggal
        float ang=(float)Math.toDegrees(Math.atan2(
            y-ay*h,x-ax*w))+90f+(hv-0.5f)*36f;
        c.translate(x,y); c.rotate(ang);
        for(int lf=-1;lf<=1;lf++){
        int sv2=c.save();
        try{
        c.rotate(lf*34f);
        float rr=r*(lf==0?1f:0.74f);
        int cc=lf==0?col:pal441[Math.floorMod(
            seed+lf+2,pal441.length)];
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(cc,(int)((lf==0?232:205)*dim)));
        Path leaf=new Path();
        leaf.moveTo(0,rr*0.55f);
        leaf.quadTo(rr*0.62f,-rr*0.10f,0,-rr*1.15f);
        leaf.quadTo(-rr*0.62f,-rr*0.10f,0,rr*0.55f);
        leaf.close(); c.drawPath(leaf,p);
        if(lf==0){
            p.setColor(alpha(lerpColor(cc,0xFFFFFFFF,0.28f),
                (int)(150*dim)));
            Path leafLt=new Path();
            leafLt.moveTo(0,rr*0.30f);
            leafLt.quadTo(rr*0.34f,-rr*0.16f,0,-rr*0.92f);
            leafLt.quadTo(-rr*0.10f,-rr*0.16f,0,rr*0.30f);
            leafLt.close(); c.drawPath(leafLt,p);
            line383(c,0,rr*0.5f,0,-rr*1.05f,
                lerpColor(cc,0xFF1E3A24,0.45f),(int)(170*dim),
                Math.max(0.8f,w*0.0016f));
        }
        }finally{c.restoreToCount(sv2);}
        }
        }finally{c.restoreToCount(sv);}
    }
    /** v2.7.12: ranting pohon pojok kiri atas Korea, interaktif musim:
     *  semi sakura mekar + kelopak jatuh, panas daun hijau, gugur
     *  maple/ginkgo, dingin ranting gundul bersalju. Goyang angin live. */
    private void drawKoreaBranch(Canvas c,int w,int h,long nowMs,String season,float nightF){
        // v2.9.8: ranting sakura siluet SVG CC0 satu di pojok kiri atas,
        // warna mengikuti musim, goyang angin live; kelopak kuntum CC0.
        float wind=windFactor();
        float sway=branchSwayDeg(nowMs); // v3.5.8 halus, sama dgn magpie
        float dim=1f-0.45f*nightF;
        // v2.9.9: bentuk dahan benar per musim, bukan cuma ganti warna:
        // semi bunga sakura, panas berdaun hijau, gugur maple/ginkgo
        // jarang sisa ranting, dingin ranting gundul bersalju.
        // v3.9.4 fenologi per bulan: crossfade dua sprite musim
        // berbobot tanggal (kuncup->mekar->daun muda->hijau pekat
        // ->warna gugur->guguran->gundul), tidak lompat di batas
        // musim. Musim hujan/kemarau mercusuar tidak lewat sini.
        float[] ph=curPheno();
        float[] pw=curPhenoWeights();
        String[] names={"branch-winter","branch","branch-summer",
                        "branch-autumn"};
        int top=0,second=-1;
        for(int i=1;i<4;i++)if(pw[i]>pw[top])top=i;
        for(int i=0;i<4;i++)if(i!=top&&(second<0||pw[i]>pw[second]))
            second=i;
        // v3.9.5 dahan membesar + berlapis daun saat rimbun
        // puncak panas, menyusut + menguning September
        float lush=LiveLogic.lushFactor(effDoy());
        float yel=LiveLogic.yellowingFactor(effDoy());
        float peak=LiveLogic.autumnPeakFactor(effDoy());
        float bw=w*0.85f*LiveLogic.canopyScale(effDoy());
        // v4.0.20 pusat sprite dirotasi mengelilingi pivot
        // pangkal ranting yang sama dengan anchor magpie
        LiveLogic.branchAnchorOffset420(sway,
            (0.295f-BR_PIVOT_X)*w,(0.055f-BR_PIVOT_Y)*h,branchOff420);
        float bcx=w*0.295f+branchOff420[0];
        float bcy=h*0.055f+branchOff420[1];
        // v4.0.28 ranting vektor desain ulang menggantikan
        // sprite cabang lama (aset sprite tetap di manifest)
        drawKoreaBranch428(c,w,h,nowMs,ph,dim,sway);
        boolean drew=true;
        // v4.0.29: lapisan daun acak persegi + kuncup acak +
        // sprite sakura acak DIBUANG (sumber kesan mengambang
        // tidak menempel, koreksi Wahyu); semua bunga/daun/
        // kuncup kini bertangkai ke dahan di drawKoreaBranch428
        if(drew){
            // puncak panas: bintik cahaya matahari menembus daun
            // berdenyut pelan (ciri khas musim panas, halus)
            if(ph[5]>0.05f&&nightF<0.4f){
                for(int i=0;i<14;i++){
                    double h1=Math.abs(Math.sin(i*157.9)*43758.5453)%1.0;
                    double h2=Math.abs(Math.sin(i*271.3)*12543.123)%1.0;
                    float x=w*(0.02f+0.50f*(float)h1);
                    float y=h*(0.015f+0.115f*(float)h2);
                    float tw=0.5f+0.5f*(float)Math.sin(
                        nowMs/1700.0+i*2.3);
                    drawSoftGlow(c,x,y,w*0.016f,0xFFFFE9A8,
                        0.30f*ph[5]*tw*(1f-nightF));
                }
            }
            // v3.8.4 koreksi Wahyu: salju di ranting DIBUANG
            // (segmen putih + gumpalan percabangan v3.6.4 dihapus);
            // ranting dingin gundul bersih.
            // kelopak/daun jatuh sebanding fase: kelopak sesudah
            // mekar, daun berguguran menjelang dingin; hujan
            // mempercepat gugur kelopak/daun (interaktif cuaca)
            // v3.9.7 puncak gugur daun jatuh sedikit saja
            // (tajuk tetap rimbun cantik); derasnya sesudah
            // pertengahan Nov lewat ph[7].
            float fallAmt=Math.max(ph[2],Math.max(ph[7],
                Math.max(ph[5]*0.25f,Math.max(yel*0.55f,peak*0.38f))));
            if(fallAmt>0.04f){
                boolean petalFall=ph[2]>=ph[7]&&ph[2]>=peak*0.38f
                    &&ph[2]>=ph[5]*0.25f;
                boolean leafFall=!petalFall&&(ph[7]>=ph[5]*0.25f
                    ||peak>0.05f);
                int n=Math.max(1,(int)(7*fallAmt));
                int[] fallCols={0xFFE86A3C,0xFFF2C14E,0xFFD94F30};
                for(int i=0;i<n;i++){
                    float fall=leafFallPhase(nowMs,i+1); // 4 jam sekali
                    if(fall<0)continue;
                    float x=w*(0.01f+0.46f*((i*37)%10)/10f)
                        +(float)Math.sin(nowMs/5600.0+i*2.1)*w*0.028f
                        +windEast()*wind*fall*w*0.14f;
                    float y=h*(0.07f+0.58f*fall);
                    float rot=(nowMs/170f+i*47)%360; // pelan banget
                    float fd=(float)((1-fall*0.55)*dim);
                    if(petalFall){
                        drawSprite(c,"sakura",x,y,w*0.030f,false,rot,
                            (int)(215*fd),0,1f);
                    }else if(leafFall&&i%3==1){
                        // ginkgo kipas kuning jatuh berputar
                        p.setStyle(Paint.Style.FILL);
                        p.setColor(alpha(0xFFF2C14E,(int)(215*fd)));
                        float r=w*0.013f;
                        c.save(); c.translate(x,y); c.rotate(rot);
                        c.drawArc(new RectF(-r,-r,r,r),200,140,true,p);
                        c.restore();
                    }else if(leafFall){
                        drawMapleLeaf(c,x,y,w*0.014f,rot,fallCols[i%3],fd);
                    }else{ // daun hijau sesekali jatuh musim panas
                        p.setStyle(Paint.Style.FILL);
                        p.setColor(alpha(0xFF5C9A5C,(int)(200*fd)));
                        float r=w*0.011f;
                        c.save(); c.translate(x,y); c.rotate(rot);
                        Path lf=new Path();
                        lf.moveTo(0,-r*1.25f);
                        lf.quadTo(r*0.72f,-r*0.25f,0,r*1.05f);
                        lf.quadTo(-r*0.72f,-r*0.25f,0,-r*1.25f);
                        lf.close(); c.drawPath(lf,p); c.restore();
                    }
                }
            }
            return;
        }

        sway=sway*w*0.01f;
        int bark=alpha(0xFF4A3428,(int)(235*dim+20));
        if(season.equals("winter")){
            // v2.9.6: pohon musim dingin alami dari pojok kiri atas —
            // batang tebal menirus bercabang kecil, salju halus di atasnya
            float sw=sway*0.6f;
            drawNaturalBranch(c,-w*0.03f,h*0.008f,0.40,w*0.30f,w*0.014f,4,11,dim);
            drawNaturalBranch(c,-w*0.02f,-h*0.015f,0.82,w*0.25f,w*0.011f,4,23,dim);
            if(sw!=0f){ /* goyangan angin halus lewat sway di musim lain */ }
            return;
        }
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        // ranting utama masuk dari pojok kiri atas, bercabang
        float[][] twigs={
            {-0.02f,0.015f,0.34f,0.085f,0.016f},
            {0.10f,0.045f,0.40f,0.030f,0.010f},
            {0.16f,0.060f,0.36f,0.135f,0.009f},
            {0.05f,0.030f,0.22f,0.145f,0.008f},
            {0.24f,0.072f,0.44f,0.110f,0.006f}};
        for(float[] t:twigs){
            float x1=t[0]*w, y1=t[1]*h;
            float x2=t[2]*w+sway, y2=t[3]*h+sway*0.35f;
            p.setColor(bark); p.setStrokeWidth(Math.max(2f,w*t[4]));
            Path br=new Path(); br.moveTo(x1,y1);
            br.quadTo((x1+x2)/2f,(y1+y2)/2f-h*0.018f,x2,y2);
            c.drawPath(br,p);
        }
        p.setStyle(Paint.Style.FILL);
        int[] cols;
        if(season.equals("spring"))cols=new int[]{0xFFF7C8DA,0xFFF2AECB,0xFFFBE3EE};
        else if(season.equals("autumn"))cols=new int[]{0xFFE86A3C,0xFFF2C14E,0xFFD94F30};
        else cols=new int[]{0xFF4E8A4E,0xFF67A85C,0xFF3C7444}; // panas hijau
        // gumpalan bunga/daun di sepanjang ranting, ikut bergoyang
        for(int i=0;i<34;i++){
            double h1=Math.abs(Math.sin(i*127.1)*43758.5453)%1.0;
            double h2=Math.abs(Math.sin(i*311.7)*12543.123)%1.0;
            float[] t=twigs[i%twigs.length];
            float u=0.25f+0.75f*(float)h1;
            float x=(t[0]+(t[2]-t[0])*u)*w+sway*u+(float)(h2-0.5)*w*0.05f;
            float y=(t[1]+(t[3]-t[1])*u)*h+sway*0.35f*u+(float)(h1-0.5)*h*0.035f;
            float r=w*(0.013f+0.011f*(float)h2);
            if(season.equals("spring")){
                // v2.9.5: kuntum sakura/plum 5 petal jelas, bukan gumpalan
                drawBlossom(c,x,y,r*1.25f,(float)(h1*360),dim,i%3==0);
            }else if(season.equals("autumn")&&i%3==1){ // ginkgo kipas kuning
                p.setColor(alpha(cols[i%3],(int)((205+40*h1)*dim)));
                c.drawArc(new RectF(x-r,y-r,x+r,y+r),200,140,true,p);
            }else if(season.equals("autumn")){
                drawMapleLeaf(c,x,y,r*1.15f,(float)(h1*360),cols[i%3],dim);
            }else{ // daun hijau runcing musim panas
                p.setColor(alpha(cols[i%3],(int)((205+40*h1)*dim)));
                c.save(); c.translate(x,y); c.rotate((float)(h1*360));
                Path leaf=new Path();
                leaf.moveTo(0,-r*1.25f);
                leaf.quadTo(r*0.72f,-r*0.25f,0,r*1.05f);
                leaf.quadTo(-r*0.72f,-r*0.25f,0,-r*1.25f);
                leaf.close(); c.drawPath(leaf,p); c.restore();
            }
        }
        // kelopak/daun jatuh dari ranting: semi sakura, gugur maple/ginkgo
        if(season.equals("spring")||season.equals("autumn")){
            int n=season.equals("spring")?16:12;
            for(int i=0;i<n;i++){
                double fall=((nowMs/(9000.0+i*700.0))+i*0.37)%1.0;
                float x=w*(0.01f+0.46f*((i*37)%10)/10f)
                    +(float)Math.sin(nowMs/1400.0+i*2.1)*w*0.02f
                    +windEast()*wind*(float)fall*w*0.16f;
                float y=h*(0.07f+0.55f*(float)fall);
                float r=w*0.009f;
                p.setColor(alpha(cols[i%3],(int)(190*(1-fall*0.55)*dim)));
                c.save(); c.translate(x,y); c.rotate((nowMs/24f+i*47)%360);
                Path petal=new Path(); // petal sakura berlekuk di ujung
                petal.moveTo(0,r);
                petal.quadTo(r*0.95f,r*0.25f,r*0.62f,-r*0.72f);
                petal.lineTo(0,-r*0.38f); petal.lineTo(-r*0.62f,-r*0.72f);
                petal.quadTo(-r*0.95f,r*0.25f,0,r);
                petal.close(); c.drawPath(petal,p);
                c.restore();
            }
        }
    }
    /** v2.9.5: kuntum sakura/plum realistis — 5 petal berlekuk
     *  (sakura) / membulat (plum), gradasi merah muda ke putih,
     *  benang sari kuning di tengah. */
    private void drawBlossom(Canvas c,float x,float y,float r,float rot,
                             float dim,boolean plum){
        c.save(); c.translate(x,y); c.rotate(rot);
        int petalCol=plum?0xFFF6B8C8:0xFFF9CDDC;
        int edgeCol=plum?0xFFE98AA8:0xFFF0A9C4;
        for(int k=0;k<5;k++){
            c.save(); c.rotate(k*72f);
            Path pt=new Path();
            pt.moveTo(0,0);
            pt.quadTo(r*0.58f,-r*0.30f,r*0.62f,-r*0.92f);
            if(plum)pt.quadTo(0,-r*1.22f,-r*0.62f,-r*0.92f);
            else{ pt.lineTo(r*0.16f,-r*0.78f); pt.lineTo(0,-r*0.98f);
                   pt.lineTo(-r*0.16f,-r*0.78f); pt.lineTo(-r*0.62f,-r*0.92f); }
            pt.quadTo(-r*0.58f,-r*0.30f,0,0);
            pt.close();
            p.setColor(alpha(edgeCol,(int)(235*dim))); c.drawPath(pt,p);
            c.save(); c.scale(0.78f,0.82f);
            p.setColor(alpha(petalCol,(int)(245*dim))); c.drawPath(pt,p);
            c.restore(); c.restore();
        }
        p.setColor(alpha(0xFFFFE9A8,(int)(245*dim)));
        for(int k=0;k<7;k++){
            double a=k*Math.PI*2/7;
            c.drawCircle((float)Math.cos(a)*r*0.20f,(float)Math.sin(a)*r*0.20f,
                         Math.max(1f,r*0.07f),p);
        }
        p.setColor(alpha(0xFFD96C8C,(int)(245*dim)));
        c.drawCircle(0,0,Math.max(1.2f,r*0.11f),p);
        c.restore();
    }
    /** Daun maple bergerigi 5 lobus. */
    private void drawMapleLeaf(Canvas c,float x,float y,float r,float rot,
                               int col,float dim){
        c.save(); c.translate(x,y); c.rotate(rot);
        Path lf=new Path();
        float[][] pts={{0,-1.25f},{0.22f,-0.55f},{0.85f,-0.85f},{0.55f,-0.25f},
            {1.05f,0.05f},{0.45f,0.28f},{0.55f,0.85f},{0.12f,0.45f},
            {0,1.0f},{-0.12f,0.45f},{-0.55f,0.85f},{-0.45f,0.28f},
            {-1.05f,0.05f},{-0.55f,-0.25f},{-0.85f,-0.85f},{-0.22f,-0.55f}};
        lf.moveTo(pts[0][0]*r,pts[0][1]*r);
        for(int i=1;i<pts.length;i++)lf.lineTo(pts[i][0]*r,pts[i][1]*r);
        lf.close();
        p.setColor(alpha(col,(int)(232*dim))); c.drawPath(lf,p);
        c.restore();
    }
    private void drawBlekok(Canvas c,float x,float y,float s,float dir,long nowMs){
        // v3.0.7: blekok/kuntul frame kepakan blekok-fly-0..5,
        // siklus kepak-meluncur: kepakan kuat lalu meluncur sebentar.
        double ph=(nowMs%1500L)/1500.0;
        int fr;
        if(ph<0.62)fr=(int)(ph/0.62*6)%6;             // mengepak
        else fr=0;                                    // meluncur sayap datar
        float bob=(float)Math.sin(nowMs/1500.0*Math.PI*2)*s*0.08f;
        drawSprite(c,"blekok-fly-"+fr,x,y+bob,s*2.9f,dir<0,0f,248,0,1f);
    }
    /** Bahasa visual Sailfish OS: grain halus deterministik + vignette siluet,
     *  palet ambience Water/Earth/Air/Fire mengikuti elevasi matahari. */
    private Shader grainWashShader=null, grainVigShader=null;
    private Bitmap grainBmp423=null;
    private int grainBmpW423=0,grainBmpH423=0;
    private long grainKey=-1;
    private void drawSailfishGrain(Canvas c,int w,int h,long nowMs,float nightF){
        // v3.0.3 efek Sailfish: ambience wash + vignette halus + grain.
        // v3.8.4 audit: dua gradien ini dulu dibuat baru tiap frame
        // di semua scene; sekarang di-cache (nightF kuantisasi 1/32).
        long key=((long)w<<42)|((long)h<<21)|Math.round(nightF*32f);
        if(grainWashShader==null||key!=grainKey){
            grainKey=key;
            float nf=Math.round(nightF*32f)/32f;
            // dulu warna wash berganti keras di nightF 0,5
            // (pop warna 1 frame saat senja); sekarang lerp.
            int wash=lerpColor(0xFF0E4A5A,0xFF0A1E3C,nf);
            // v4.0.38 profil wash smoothstep 17 stop
            // (dulu 3 stop patah di 0,45h)
            int[] washCols=new int[17];
            int[] topHalf=LiveLogic.alphaProfile438(wash,
                (int)(7+10*nf),9,0);
            int[] botHalf=LiveLogic.alphaProfile438(
                0xFF02101E,(int)(10+16*nf),9,2);
            System.arraycopy(topHalf,0,washCols,0,9);
            System.arraycopy(botHalf,1,washCols,9,8);
            grainWashShader=new LinearGradient(0,0,0,h,
                washCols,LiveLogic.evenStops438(17),
                Shader.TileMode.CLAMP);
            grainVigShader=new RadialGradient(w*0.5f,h*0.46f,h*0.72f,
                new int[]{alpha(0xFF010A14,0),alpha(0xFF010A14,0),
                          alpha(0xFF010A14,(int)(14+22*nf))},
                new float[]{0f,0.62f,1f},Shader.TileMode.CLAMP);
        }
        p.setShader(grainWashShader);
        c.drawRect(0,0,w,h,p); p.setShader(null);
        p.setShader(grainVigShader);
        c.drawRect(0,0,w,h,p); p.setShader(null);
        // grain film halus deterministik (tidak berkedip
        // antar-frame). v4.0.23 audit jank: pola statis ini
        // dulu 420 drawRect tiap frame; sekarang dirender
        // SEKALI ke bitmap per ukuran layar, per frame cukup
        // 1 drawBitmap (hasil piksel sama persis).
        if(grainBmp423==null||grainBmp423.isRecycled()
                ||grainBmpW423!=w||grainBmpH423!=h){
            if(grainBmp423!=null&&!grainBmp423.isRecycled())
                grainBmp423.recycle();
            grainBmp423=null;
            try{
                Bitmap gb=Bitmap.createBitmap(w,h,
                    Bitmap.Config.ARGB_8888);
                Canvas gc=new Canvas(gb);
                Paint gp=new Paint();
                int n=420;
                for(int i=0;i<n;i++){
                    int seed=i*1103515245+12345;
                    float x=((seed>>>8)%10000)/10000f*w;
                    float y=((seed>>>18)%10000)/10000f*h;
                    int a=4+(i%5)*3;
                    gp.setColor(alpha(
                        i%2==0?0xFFFFFFFF:0xFF000000,a));
                    gc.drawRect(x,y,
                        x+Math.max(1f,w*0.0011f),
                        y+Math.max(1f,w*0.0011f),gp);
                }
                grainBmp423=gb; grainBmpW423=w; grainBmpH423=h;
            }catch(Throwable oom){ grainBmp423=null; }
        }
        if(grainBmp423!=null){
            p.setShader(null); p.setAlpha(255);
            p.setColorFilter(null); p.setMaskFilter(null);
            c.drawBitmap(grainBmp423,0,0,p);
        }
    }
    // ===== v3.8.3 hari libur nasional + tradisional Korea =====
    // Interaktif, bukan tempelan: bendera kain mesh mengikuti
    // kecepatan+arah angin live (tenang jatuh rapat tiang seperti
    // referensi Wahyu, sepoi terangkat, berangin berkibar),
    // lentera berkelip tertiup angin, teratai mengapung mengikuti
    // riak, api daljip condong angin, layang-layang Hari Anak ikut
    // angin, kembang api malam tahun baru SEBELUM jam 12 makin
    // ramai menjelang tengah malam, Sinterklas proporsional
    // sesekali malam Natal dengan bekas jejak kilau yang memudar
    // lalu hilang (tanpa gereja). Tanggal kalender Asia/Seoul,
    // hari libur live Nager.Date didahulukan, tabel cadangan
    // LiveLogic (termasuk tradisional). Simulasi panel: chip
    // "Hari libur Korea" hanya pratinjau aplikasi.
    private String simHoliday=null;
    // v4.0.21 Prompt Final panel uji: null=Auto, "OFF"=
    // NORMAL_DAY paksa, "MAJOR"/"MINOR"=preset scene aktif
    private String simEventOverride=null;
    public void setSimEventOverride(String v){ simEventOverride=v; }
    private final Paint holPaint415=new Paint(); // v4.0.15 redup alpha+saturasi motif libur
    private int holPaintQ423=Integer.MIN_VALUE;
    /** Filter redup motif libur di-cache terkuantisasi 1/32:
     *  dulu ColorMatrix+filter baru tiap frame hari libur,
     *  bahkan saat saveLayer tidak dipakai (holDim=1). */
    private void applyHolPaint423(float holDim){
        holPaint415.setAlpha((int)(255*holDim));
        int q=Math.round(holDim*32f);
        if(q==holPaintQ423)return;
        holPaintQ423=q;
        android.graphics.ColorMatrix cm=
            new android.graphics.ColorMatrix();
        cm.setSaturation(0.55f+0.45f*(q/32f));
        holPaint415.setColorFilter(
            new android.graphics.ColorMatrixColorFilter(cm));
    }
    public void setSimHoliday(String v){ simHoliday=v; }
    private Bitmap flagTex=null;
    private final float[] flagVerts=new float[33*13*2];
    private final int[] flagColors=new int[33*13];

    private String holidayCacheName=null, holidayCacheKey=null;
    /** v4.0.21 Blok 3 satu sumber kebenaran hari libur
     *  aktif: dipakai lampion jalur Hanyangdoseong, motif
     *  langit drawHoliday, dan badge panel (resolver yang
     *  sama di LiveLogic.resolveHolidayName). */
    private String activeHolidayId(){ return holidayName(); }
    private String holidayName(){
        String key=effCountry();
        if("OFF".equals(simEventOverride))return null;
        if(simEventOverride!=null)
            return LiveLogic.eventOverridePreset(key,simEventOverride);
        if(simHoliday!=null){
            if(simHoliday.startsWith("JP:"))
                return key.equals("JP")?simHoliday.substring(3):null;
            if(simHoliday.startsWith("ID:"))
                return key.equals("OTHER")
                    ?LiveLogic.indonesiaHolidayName431(
                        simHoliday.substring(3)):null;
            return key.equals("KR")?simHoliday:null;
        }
        // v3.8.4 audit: dulu fungsi ini membuat 2 Calendar +
        // String.format + split daftar hari libur setahun TIAP
        // frame. Hasilnya hanya berubah saat tanggal scene atau
        // data live berganti, jadi di-cache dengan kunci itu.
        Calendar sc=sceneCalCache;
        String ck=key+"|"+(sc==null?"":sc.get(Calendar.YEAR)+"-"
            +(sc.get(Calendar.MONTH)+1)+"-"+sc.get(Calendar.DAY_OF_MONTH))
            +"|"+Weather.holidaysRaw(ctx,key).hashCode();
        if(ck.equals(holidayCacheKey))return holidayCacheName;
        holidayCacheKey=ck;
        holidayCacheName=holidayNameUncached(key);
        return holidayCacheName;
    }
    private String holidayNameUncached(String key){
        // v4.0.22 audit: tanggal EFEKTIF sceneCalCache
        // (scrub/pratinjau), bukan tanggal asli hari ini;
        // dulu motif exact dan jendela H-1/H+1 bisa beda hari.
        Calendar cal=sceneCalCache!=null?sceneCalCache
            :Weather.sceneCalendar(key);
        int y=cal.get(Calendar.YEAR), mo=cal.get(Calendar.MONTH)+1,
            d=cal.get(Calendar.DAY_OF_MONTH);
        return LiveLogic.resolveSceneEvent(key,y,mo,d,
            Weather.holidayLiveNameForDate(ctx,key,y,mo,d));
    }
    private void drawHoliday(Canvas c,int w,int h,long nowMs,double hour,float nightF,int weatherCode){
        String name=activeHolidayId();
        String key=effCountry();
        // v4.0.6 hari libur bertahap: 2 hari sebelum motif
        // pendahulu samar dipasang, 1 hari sebelum makin
        // jelas, hari H motif penuh di bawah, 1 hari sesudah
        // dibongkar. Simulasi chip = hari H persis.
        // v4.0.14 motif libur meredup ikut atmosfer: hujan
        // deras/badai/kabut pekat tidak menyala seperti stiker.
        float holDim=LiveLogic.holidayWeatherDim(weatherCode,
            smoothFogF,smoothRainF,smoothStormF);
        if(name==null&&simHoliday==null&&simEventOverride==null
                &&(key.equals("KR")||key.equals("JP"))
                &&sceneCalCache!=null){
            float approach=LiveLogic.holidayApproachFactor(key,
                sceneCalCache.get(Calendar.MONTH)+1,
                sceneCalCache.get(Calendar.DAY_OF_MONTH));
            // v4.0.21 jendela crossfade perayaan lampion:
            // lampionnya menempel tiang jalur (LowerPierAndTrailLayer),
            // motif pendahulu melayang tidak digambar dobel
            String winName=key.equals("KR")
                ?LiveLogic.koreaHolidayWindowName(
                    sceneCalCache.get(Calendar.YEAR),
                    sceneCalCache.get(Calendar.MONTH)+1,
                    sceneCalCache.get(Calendar.DAY_OF_MONTH)):null;
            if(key.equals("KR")&&LiveLogic.lanternAttachMode(winName)){
                // jendela H-1/H+1: lampion tiang jalur +
                // lampion dahan sakura ikut crossfade, motif
                // pendahulu melayang tidak digambar dobel
                float wf2=LiveLogic.sceneEventCrossfade("KR",
                    sceneCalCache.get(Calendar.YEAR),
                    sceneCalCache.get(Calendar.MONTH)+1,
                    sceneCalCache.get(Calendar.DAY_OF_MONTH));
                if(LiveLogic.lanternAllowed(winName,weatherCode,
                        smoothFogF,smoothRainF,smoothStormF)){
                    if("Seollal".equals(winName))
                        drawSeollalSquareLanterns397(c,w,h,nowMs,nightF);
                    else drawBranchLanterns421(c,w,h,nowMs,nightF,
                        winName,wf2*holDim);
                }
                return;
            }
            // v4.0.22 audit anti-tabrakan: jendela bendera/
            // lampion LowerPier aktif = approach melayang
            // tidak ikut (dulu bendera + lampion bersama).
            if(approach>0.01f
                    &&LiveLogic.lowerPierMode(winName)==0){
                applyHolPaint423(holDim);
                // anti flicker: saveLayer layar penuh hanya
                // bila motif benar-benar diredupkan cuaca
                if(holDim<0.98f){
                    int layer=c.saveLayer(null,holPaint415);
                    drawHolidayApproach406(c,w,h,nowMs,nightF,
                        approach,key);
                    c.restoreToCount(layer);
                }else drawHolidayApproach406(c,w,h,nowMs,nightF,
                    approach,key);
            }
            return;
        }
        if(name==null)return;
        if(key.equals("OTHER")){
            // v4.0.32 motif Indonesia/maritim digambar menyatu
            // di drawMercusuarHalus432 (tiang setapak), bukan
            // untaian melayang lama di sini.
            return;
        }
        if(key.equals("JP")){
            drawHolidayJapan(c,w,h,nowMs,name,nightF,
                simHoliday!=null,weatherCode); return;
        }
        if(!key.equals("KR"))return;
        double sceneHour=curSceneHour;
        boolean sim=simHoliday!=null;
        // satu tema aktif: holidayName() satu nama (live dikenal
        // > tabel nasional > tradisional), switch satu case.
        applyHolPaint423(holDim);
        int holLayer=holDim<0.98f
            ?c.saveLayer(null,holPaint415):c.save();
        switch(name){
            case "Malam Tahun Baru":
                // v4.0.36 lampion Tahun Baru DIBUANG (Wahyu)
                // interval 23.00-01.00; 23.59.50 countdown
                // drone 10..1 (hanabi biasa jeda), simulasi
                // siklus 20 detik urutan lengkap
                if(!LiveLogic.newYearFireworksPaused(12,31,
                        sceneHour,sim,nowMs))
                    drawFireworks383(c,w,h,nowMs,sim?0.55
                        :LiveLogic.fireworksIntensity(12,31,sceneHour));
                drawNewYearSequence421(c,w,h,nowMs,sceneHour,sim,true);
                break;
            case "Tahun Baru":
                // v4.0.36 lampion Tahun Baru DIBUANG (Wahyu)
                // 00.00 drone 새해 복 많이 받으세요 [tahun]년, lalu
                // hanabi raksasa meluncur meledak; sesudahnya
                // interval mereda sampai 01.00 berhenti
                if(nightF>0.35f
                        &&!LiveLogic.newYearFireworksPaused(1,1,
                            sceneHour,sim,nowMs)
                        &&LiveLogic.newYearGrandProgress(1,1,
                            sceneHour,sim,nowMs)<0)
                    drawFireworks383(c,w,h,nowMs,sim?0.55
                        :LiveLogic.fireworksIntensity(1,1,sceneHour));
                if(nightF>0.35f)drawNewYearSequence421(c,w,h,nowMs,
                    sceneHour,sim,false);
                break;
            case "Seollal":
                // v3.9.7 lampion KOTAK khas Cheongwadae
                // Sarangchae tepat 3 buah bergoyang angin.
                // v3.9.8 koreksi Wahyu: tiga lampion di jalan
                // setapak kegedean tidak proporsional (seperti
                // gondola), sekarang diperkecil dan DIGANTUNG
                // di dahan kiri atas, keluar cahaya hangat.
                drawSeollalSquareLanterns397(c,w,h,nowMs,nightF);
                drawBokjumeoni383(c,w,h,nowMs);
                // v3.9.9 bangpaeyeon siang cerah Seollal
                if(LiveLogic.bangpaeyeonVisible(sceneHour,weatherCode)
                        &&!LiveLogic.kiteSuppressedByLanterns(name))
                    drawBangpaeyeon399(c,w,h,nowMs);
                break;
            case "Samiljeol": case "Gaecheonjeol": case "Hangeul":
                if(name.equals("Hangeul")){
                    drawHangul383(c,w,h,nowMs,nightF);
                    drawDancheong399(c,w,h,nowMs,nightF);
                }
                drawFlagTerrace383(c,w,h,nowMs,false,nightF);
                break;
            case "Gwangbokjeol":
                drawFlagTerrace383(c,w,h,nowMs,false,nightF);
                // v3.9.7 spesifikasi Wahyu: 15 Agustus jam
                // 10.00 flypast jet tempur formasi membawa
                // bendera Korea (Taegeukgi) melintas di langit
                // Namsan; simulasi chip = jam 10.00 berputar.
                // v4.0.0 D.2 badai asli = flypast ditahan;
                // preset simulasi Gwangbokjeol paksa tampil
                // agar tetap bisa diuji Wahyu.
                if(LiveLogic.gwangbokDroneVisible(sceneHour,sim)
                        &&(sim||nightF>0.35f)){
                    drawGwangbokDrone421(c,w,h,nowMs,
                        sceneCalCache!=null
                            ?sceneCalCache.get(Calendar.YEAR):2026,
                        sceneHour,sim);
                }
                // v4.0.41 koreksi Wahyu: formasi jet TIDAK
                // digambar di lapisan hari libur ini lagi
                // (di depan Namsan); jet + bendera tarik +
                // jejak asap digambar di lapisan langit
                // drawKoreaAircraftBehindNamsan441 sebelum
                // lanskap/menara, syarat tampilnya sama.
                break;
            case "Hyeonchungil":
                drawFlagTerrace383(c,w,h,nowMs,LiveLogic.flagHalfMast(name),nightF);
                break;
            case "Hari Anak":
                if(!LiveLogic.kiteSuppressedByLanterns(name))
                    drawKites383(c,w,h,nowMs);
                // v4.0.25 balon sore naik pelan mengikuti angin
                drawChildrensDayBalloons425(c,w,h,nowMs,
                    sceneHour,weatherCode);
                break;
            case "Buddha": case "Yeondeunghoe":
                drawBranchLanterns421(c,w,h,nowMs,nightF,name,1f);
                // lentera teratai hanya di air terbuka kanan, tidak di jalur/pier
                drawLotusPond383(c,w,h,nowMs,nightF);
                break;
            case "Chuseok":
                // v4.0.23 koreksi Wahyu: 3 lampion lama jalan
                // setapak DIBUANG; cheongsachorong merah-biru
                // berderet di semua tiang LowerPier dari awal
                // dermaga sampai pintu masuk Namsan.
                // v3.8.5: dua tupai jantan+betina di ranting
                // magpie, keduanya membawa kenari, keluar
                // interval 3 jam, berjalan di ranting, buah
                // ek jatuh lurus ke bawah.
                drawBranchLanterns421(c,w,h,nowMs,nightF,name,1f);
                // tupai satu pemilik: drawMagpieCrane (interval
                // 3 jam + magpie minggir); dulu digambar dobel.
                break;
            case "Natal":
                // v3.8.4 koreksi Wahyu: lampion jalan dibuang di
                // Natal (cukup pinus lampu), Sinterklas MALAM saja
                // tidak sampai pagi — simulasi digeser ke pagi pun
                // tidak tampil.
                drawChristmasPine383(c,w,h,nowMs,nightF);
                if(LiveLogic.santaVisible(nightF))
                    drawSanta383(c,w,h,nowMs,sim);
                break;
            case "Ipchun": drawPlum383(c,w,h,nowMs); break;
            case "Daeboreum":
                drawBranchLanterns421(c,w,h,nowMs,nightF,name,1f);
                drawDaljip383(c,w,h,nowMs,nightF); break;
            case "Samjinnal": drawReturningBirds383(c,w,h,nowMs,false); break;
            case "Hansik": drawForsythia383(c,w,h,nowMs); break;
            case "Dano": drawIris383(c,w,h,nowMs); break;
            case "Yudu": drawFireflies383(c,w,h,nowMs,nightF); break;
            case "Chilseok":
                drawMilkyWay383(c,w,h,nowMs,nightF);
                drawReturningBirds383(c,w,h,nowMs,true);
                break;
            case "Baekjung": drawLotusPond383(c,w,h,nowMs,nightF); break;
            case "Jungyangjeol": drawChrysanthemum383(c,w,h,nowMs); break;
            case "Dongji":
                drawBranchLanterns421(c,w,h,nowMs,nightF,name,1f);
                // lampion menempel tiang jalur (LowerPierAndTrailLayer)
                drawDongjiWarm399(c,w,h,nowMs,nightF);
                break;
            default: break;
        }
        c.restoreToCount(holLayer);
        p.setShader(null); p.setStyle(Paint.Style.FILL); p.setAlpha(255);
        // tulisan Hangul besar di langit DIBUANG (mengganggu,
        // koreksi Wahyu): nama hari hanya kecil di bawah pesawat
    }
    /** Tupai Chuseok/gugur di ranting sakura Korea. */
    private boolean squirrelsActive421(long nowMs){
        if(!"KR".equals(effCountry()))return false;
        boolean autumn=vegMix423()[3]>0.45f;
        if(!autumn&&!"Chuseok".equals(holidayName()))return false;
        return LiveLogic.squirrelFade(nowMs/1000.0,
            simHoliday!=null)>0.01;
    }
    private int droneYear421=-1;
    private float[] dronePts421=null;
    private float droneFade421=1f;
    private int droneSeed421=0;
    /** Satu titik drone: muncul bertahap terstagger per titik
     *  (hash urutan), berkelip halus, glow temaram. */
    private void droneDot421(Canvas c,int w,int h,float x,float y,
                             int col){
        int i=droneSeed421++;
        double hash=Math.abs(Math.sin(i*127.1)*43758.5453)%1.0;
        // v4.0.25 muncul bertahap lebar + kelip per titik
        // frekuensi/fase sendiri, tidak bareng seperti
        // pertunjukan drone asli
        float emerge=(float)Math.max(0,Math.min(1,
            (droneFade421*1.75-hash*0.75)/0.45));
        if(emerge<=0.01f)return;
        double hash2=Math.abs(Math.sin(i*311.7)*28001.8)%1.0;
        double twPh=System.currentTimeMillis()
            /(280.0+hash2*620.0)+i*2.399963;
        float tw=0.58f+0.42f*(float)Math.sin(twPh);
        if(Math.sin(twPh*0.37+i)>0.965)tw*=0.25f; // kedip sesekali
        float a=emerge*tw;
        p.setColor(alpha(col,(int)(64*a)));
        c.drawCircle(x,y,w*0.0062f,p);
        p.setColor(alpha(0xFFFFFFFF,(int)(235*a)));
        c.drawCircle(x,y,w*0.0021f,p);
    }
    private void droneLine421(Canvas c,int w,int h,float x0,float y0,
                              float x1,float y1,int col,int n){
        for(int i=0;i<=n;i++){
            float f=n==0?0:i/(float)n;
            droneDot421(c,w,h,x0+(x1-x0)*f,y0+(y1-y0)*f,col);
        }
    }
    private void droneFlower421(Canvas c,int w,int h,float fx,float fy,
                                float fr){
        // mugunghwa drone: 5 kelopak merah muda berlapis titik
        // + pusat merah-kuning + daun hijau kecil
        for(int k=0;k<5;k++){
            double a=k*Math.PI*2/5-Math.PI/2;
            float cx=fx+(float)Math.cos(a)*fr*0.62f;
            float cy=fy+(float)Math.sin(a)*fr*0.62f;
            for(int ring=0;ring<3;ring++){
                int n=6+ring*4; float rr=fr*(0.20f+0.13f*ring);
                for(int j=0;j<n;j++){
                    double aa=j*Math.PI*2/n+ring*0.4;
                    droneDot421(c,w,h,cx+(float)Math.cos(aa)*rr,
                        cy+(float)Math.sin(aa)*rr,
                        ring==0?0xFFFFD3E6:0xFFF4A9C8);
                }
            }
        }
        for(int j=0;j<8;j++){
            double aa=j*Math.PI*2/8;
            droneDot421(c,w,h,fx+(float)Math.cos(aa)*fr*0.20f,
                fy+(float)Math.sin(aa)*fr*0.20f,0xFFFF8FA8);
        }
        droneDot421(c,w,h,fx,fy,0xFFFFE9A8);
        droneLine421(c,w,h,fx,fy+fr*0.9f,fx-fr*0.5f,fy+fr*1.5f,
            0xFF7FC88A,5);
        droneLine421(c,w,h,fx,fy+fr*0.9f,fx+fr*0.55f,fy+fr*1.45f,
            0xFF7FC88A,5);
    }
    private String nyDroneKey421=null;
    private float[] nyDronePts421=null;
    private double grandU421=-1;
    /** Tulisan titik drone generik (countdown / ucapan tahun baru Korea): teks disampel sekali per isi, titik berkelip
     *  dan muncul bertahap seperti drone Gwangbokjeol. */
    private void drawDroneText421(Canvas c,int w,int h,String key,
            String line1,String line2,float x0,float y0,
            float tw,float th,float fade,int seed){
        if(fade<=0.01f)return;
        if(nyDronePts421==null||!key.equals(nyDroneKey421)){
            // v4.0.22 key ditulis SESUDAH sampling sukses:
            // dulu key ditulis dulu, jadi gagal alokasi bitmap
            // mengunci teks kosong permanen untuk key itu.
            int bw=640,bh=440; Bitmap bm=null;
            try{ bm=Bitmap.createBitmap(bw,bh,
                Bitmap.Config.ARGB_8888); }catch(Throwable t){}
            if(bm==null)return; // coba lagi frame berikutnya
            Canvas tc=new Canvas(bm);
            Paint tp=new Paint(Paint.ANTI_ALIAS_FLAG);
            tp.setTypeface(android.graphics.Typeface.create(
                "sans-serif",android.graphics.Typeface.BOLD));
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setColor(0xFFFFFFFF);
            if(line2==null){
                tp.setTextSize(320f);
                tc.drawText(line1,bw/2f,bh*0.80f,tp);
            }else{
                tp.setTextSize(line1.length()>10?56f:76f);
                tc.drawText(line1,bw/2f,bh*0.32f,tp);
                tp.setTextSize(150f);
                tc.drawText(line2,bw/2f,bh*0.82f,tp);
            }
            int[] px=new int[bw*bh];
            bm.getPixels(px,0,bw,0,0,bw,bh); bm.recycle();
            java.util.ArrayList<Float> pts=new java.util.ArrayList<>();
            for(int y=0;y<bh;y+=6)for(int x=0;x<bw;x+=6)
                if((px[y*bw+x]>>>24)>110){
                    pts.add(x/(float)bw); pts.add(y/(float)bh);
                }
            float[] sampled422=new float[pts.size()];
            for(int i=0;i<pts.size();i++)sampled422[i]=pts.get(i);
            nyDronePts421=sampled422; nyDroneKey421=key;
        }
        droneFade421=fade; droneSeed421=seed;
        for(int i=0;i+1<nyDronePts421.length;i+=2)
            droneDot421(c,w,h,x0+nyDronePts421[i]*tw,
                y0+nyDronePts421[i+1]*th,
                (i/2)%7==0?0xFFFFD98A:0xFFBFE3FF);
    }
    /** Urutan pergantian tahun Korea: countdown drone
     *  23.59.50 angka 10..1, 00.00 drone 새해 복 많이 받으세요
     *  [tahun]년, lalu hanabi raksasa meluncur meledak.
     *  Hanabi biasa jeda selama countdown + ucapan awal;
     *  interval 23.00-01.00 tetap. Simulasi siklus 20 detik. */
    private void drawNewYearSequence421(Canvas c,int w,int h,
            long nowMs,double sceneHour,boolean sim,boolean eve){
        int month=eve?12:1, day=eve?31:1;
        int cd=LiveLogic.newYearCountdown(month,day,sceneHour,sim,nowMs);
        if(cd>0){
            double frac=sim?((nowMs%1000L)/1000.0)
                :((sceneHour*3600.0)%1.0);
            float fade=(float)Math.min(1,Math.min(frac/0.18,
                (1-frac)/0.18));
            drawDroneText421(c,w,h,"cd"+cd,""+cd,null,
                w*0.08f,h*0.10f,w*0.48f,h*0.20f,
                Math.max(0.15f,fade),cd*100000);
            droneFade421=Math.max(0.15f,fade);
            droneSeed421=cd*100000+50000;
            droneFlower421(c,w,h,w*0.60f,h*0.20f,w*0.026f);
            droneFlower421(c,w,h,w*0.66f,h*0.30f,w*0.020f);
            return;
        }
        double happy=LiveLogic.newYearHappyFade(month,day,sceneHour,
            sim,nowMs);
        double grand=LiveLogic.newYearGrandProgress(month,day,
            sceneHour,sim,nowMs);
        if(grand>=0){
            grandU421=Math.min(0.97,grand*0.97);
            drawFireworks383(c,w,h,nowMs,1.0);
            grandU421=-1;
        }
        if(happy>0.01){ // tulisan di atas hanabi
            int year=(sceneCalCache!=null
                ?sceneCalCache.get(Calendar.YEAR)
                :Weather.sceneCalendar("KR").get(Calendar.YEAR))
                +(eve?1:0);
            drawDroneText421(c,w,h,"happy"+year,
                "새해 복 많이 받으세요",year+"년",
                w*0.03f,h*0.13f,w*0.62f,h*0.22f,
                (float)happy,777000);
            droneFade421=(float)happy; droneSeed421=888000;
            droneFlower421(c,w,h,w*0.70f,h*0.20f,w*0.028f);
            droneFlower421(c,w,h,w*0.65f,h*0.32f,w*0.021f);
            droneFlower421(c,w,h,w*0.74f,h*0.31f,w*0.017f);
        }
    }
    /** Pertunjukan drone malam Gwangbokjeol 20.00-22.00,
     *  variasi berganti tiap 6 menit (simulasi 12 detik):
     *  tulisan dua baris, bendera Korea, Gyeongbokgung,
     *  mugunghwa, Namsan. Cahaya muncul bertahap. */
    private void drawGwangbokDrone421(Canvas c,int w,int h,
                                      long nowMs,int year,
                                      double sceneHour,boolean sim){
        int var=LiveLogic.gwangbokDroneVariation(sceneHour,sim,nowMs);
        if(var<0)return;
        droneFade421=(float)LiveLogic.gwangbokDroneFade(
            sceneHour,sim,nowMs);
        if(droneFade421<=0.01f)return;
        droneSeed421=var*100000;
        float cx=w*0.34f, cy=h*0.30f;
        if(var==0){
            // tulisan DUA BARIS: je[tahun]junyeon di atas,
            // Gwangbokjeol di bawah, tidak kepanjangan
            if(dronePts421==null||droneYear421!=year){
                // v4.0.22 droneYear421 ditulis sesudah sampling
                // sukses (di bawah), bukan di sini: gagal
                // alokasi dulu mengunci tulisan kosong setahun.
                int bw=560,bh=320; Bitmap bm=null;
                try{ bm=Bitmap.createBitmap(bw,bh,
                    Bitmap.Config.ARGB_8888); }catch(Throwable t){}
                if(bm==null)return; // coba lagi frame berikutnya
                Canvas tc=new Canvas(bm);
                Paint tp=new Paint(Paint.ANTI_ALIAS_FLAG);
                tp.setTypeface(android.graphics.Typeface.create(
                    "sans-serif",android.graphics.Typeface.BOLD));
                tp.setTextAlign(Paint.Align.CENTER);
                tp.setTextSize(118f); tp.setColor(0xFFFFFFFF);
                tc.drawText("\uc81c"+LiveLogic.gwangbokYears(year)
                    +"\uc8fc\ub144",bw/2f,bh*0.40f,tp);
                tc.drawText("\uad11\ubcf5\uc808",bw/2f,bh*0.84f,tp);
                int[] px=new int[bw*bh];
                bm.getPixels(px,0,bw,0,0,bw,bh); bm.recycle();
                java.util.ArrayList<Float> pts=
                    new java.util.ArrayList<>();
                for(int y=0;y<bh;y+=7)for(int x=0;x<bw;x+=7)
                    if((px[y*bw+x]>>>24)>110){
                        pts.add(x/(float)bw); pts.add(y/(float)bh);
                    }
                float[] sampled422=new float[pts.size()];
                for(int i=0;i<pts.size();i++)sampled422[i]=pts.get(i);
                dronePts421=sampled422; droneYear421=year;
            }
            float x0=w*0.06f,y0=h*0.20f,tw=w*0.52f,th=h*0.17f;
            for(int i=0;i+1<dronePts421.length;i+=2)
                droneDot421(c,w,h,x0+dronePts421[i]*tw,
                    y0+dronePts421[i+1]*th,
                    (i/2)%7==0?0xFFFFD98A:0xFFBFE3FF);
            droneFlower421(c,w,h,w*0.64f,h*0.24f,w*0.030f);
            droneFlower421(c,w,h,w*0.60f,h*0.34f,w*0.022f);
            droneFlower421(c,w,h,w*0.68f,h*0.33f,w*0.018f);
        }else if(var==1){
            // bendera Korea Selatan dari titik drone
            float fw=w*0.50f, fh=fw*2/3, x0=cx-fw/2, y0=cy-fh/2;
            for(int i=0;i<=36;i++){
                float x=x0+fw*i/36f;
                float wave=(float)Math.sin(i/36.0*5.2
                    -nowMs/700.0)*h*0.006f*i/36f;
                droneDot421(c,w,h,x,y0+wave,0xFFFFFFFF);
                droneDot421(c,w,h,x,y0+fh+wave,0xFFFFFFFF);
            }
            for(int j=0;j<=24;j++){
                float y=y0+fh*j/24f;
                droneDot421(c,w,h,x0,y,0xFFFFFFFF);
                float wave=(float)Math.sin(5.2-nowMs/700.0)*h*0.006f;
                droneDot421(c,w,h,x0+fw,y+wave,0xFFFFFFFF);
            }
            float r=fh/4f;
            for(int gy=-6;gy<=6;gy++)for(int gx=-6;gx<=6;gx++){
                float dx=gx*r/6f, dy=gy*r/6f;
                if(dx*dx+dy*dy>r*r*0.92f)continue;
                double ux=0.83205,uy=0.55470;
                double u=dx*ux+dy*uy, v=-dx*uy+dy*ux;
                boolean red=(u+r/2)*(u+r/2)+v*v<=(r/2)*(r/2)
                    ||(v<0&&(u-r/2)*(u-r/2)+v*v>(r/2)*(r/2));
                droneDot421(c,w,h,cx+dx,cy+dy,
                    red?0xFFFF6A6A:0xFF6AB4FF);
            }
            int[][] groups={{-1,-1,1,1,1},{1,-1,0,1,0},
                            {-1,1,1,0,1},{1,1,0,0,0}};
            for(int[] g:groups){
                float gx=cx+g[0]*fw*0.34f, gy=cy+g[1]*fh*0.30f;
                for(int i=0;i<3;i++){
                    float yy=gy+(i-1)*fh*0.09f;
                    if(g[2+i]==1)droneLine421(c,w,h,gx-fw*0.055f,yy,
                        gx+fw*0.055f,yy,0xFFDCE9FF,7);
                    else{
                        droneLine421(c,w,h,gx-fw*0.055f,yy,
                            gx-fw*0.008f,yy,0xFFDCE9FF,3);
                        droneLine421(c,w,h,gx+fw*0.008f,yy,
                            gx+fw*0.055f,yy,0xFFDCE9FF,3);
                    }
                }
            }
        }else if(var==2){
            // Istana Gyeongbokgung (Gwanghwamun): atap dua
            // tingkat melengkung, dinding, gerbang lengkung
            float bw=w*0.46f, base=cy+h*0.085f;
            int roof=0xFF7FE0D0, wall=0xFFFFD98A, stone=0xFFBFE3FF;
            for(int tier=0;tier<2;tier++){
                float tw2=bw*(tier==0?0.62f:1.0f);
                float ty=cy-h*0.075f+tier*h*0.045f;
                for(int i=0;i<=30;i++){
                    float f=i/30f, x=cx-tw2/2+tw2*f;
                    float lift=(float)Math.pow(Math.abs(f-0.5)*2,2)
                        *h*0.016f;
                    droneDot421(c,w,h,x,ty-lift,roof);
                    droneDot421(c,w,h,x,ty+h*0.014f-lift*0.6f,roof);
                }
            }
            droneLine421(c,w,h,cx-bw*0.30f,cy-h*0.028f,
                cx-bw*0.30f,cy+h*0.018f,wall,7);
            droneLine421(c,w,h,cx+bw*0.30f,cy-h*0.028f,
                cx+bw*0.30f,cy+h*0.018f,wall,7);
            droneLine421(c,w,h,cx-bw*0.30f,cy+h*0.018f,
                cx+bw*0.30f,cy+h*0.018f,wall,22);
            for(int i=-3;i<=3;i++)
                droneLine421(c,w,h,cx+i*bw*0.085f,cy-h*0.028f,
                    cx+i*bw*0.085f,cy+h*0.018f,wall,6);
            droneLine421(c,w,h,cx-bw/2,base,cx+bw/2,base,stone,30);
            droneLine421(c,w,h,cx-bw/2,cy+h*0.018f,cx-bw/2,base,stone,9);
            droneLine421(c,w,h,cx+bw/2,cy+h*0.018f,cx+bw/2,base,stone,9);
            for(int i=0;i<=16;i++){
                double a=Math.PI*i/16.0;
                droneDot421(c,w,h,cx+(float)Math.cos(a)*bw*0.13f,
                    base-(float)Math.sin(a)*h*0.045f,0xFFFF9AB0);
            }
            droneLine421(c,w,h,cx-bw*0.13f,base,cx-bw*0.13f,
                base-h*0.01f,stone,2);
            droneLine421(c,w,h,cx+bw*0.13f,base,cx+bw*0.13f,
                base-h*0.01f,stone,2);
        }else if(var==3){
            // mugunghwa diperbagus: lima bunga berukuran beda
            droneFlower421(c,w,h,cx,cy,w*0.075f);
            droneFlower421(c,w,h,cx-w*0.20f,cy+h*0.045f,w*0.048f);
            droneFlower421(c,w,h,cx+w*0.21f,cy+h*0.04f,w*0.052f);
            droneFlower421(c,w,h,cx-w*0.13f,cy-h*0.075f,w*0.034f);
            droneFlower421(c,w,h,cx+w*0.14f,cy-h*0.08f,w*0.030f);
        }else{
            // Namsan Tower dari titik drone + lereng bukit
            float tx=cx, top=cy-h*0.13f, base=cy+h*0.10f;
            droneLine421(c,w,h,tx,top,tx,top+h*0.045f,0xFFFF8A7A,7);
            droneDot421(c,w,h,tx,top,0xFFFF5C5C);
            for(int tier=0;tier<2;tier++){
                float hw=w*(tier==0?0.045f:0.062f);
                float y0=top+h*(0.045f+tier*0.035f);
                float y1=y0+h*0.028f;
                droneLine421(c,w,h,tx-hw,y0,tx+hw,y0,0xFF8CDCFF,10);
                droneLine421(c,w,h,tx-hw,y1,tx+hw,y1,0xFF8CDCFF,10);
                droneLine421(c,w,h,tx-hw,y0,tx-hw,y1,0xFF8CDCFF,4);
                droneLine421(c,w,h,tx+hw,y0,tx+hw,y1,0xFF8CDCFF,4);
            }
            droneLine421(c,w,h,tx-w*0.014f,top+h*0.115f,
                tx-w*0.020f,base-h*0.03f,0xFFBFE3FF,16);
            droneLine421(c,w,h,tx+w*0.014f,top+h*0.115f,
                tx+w*0.020f,base-h*0.03f,0xFFBFE3FF,16);
            droneLine421(c,w,h,tx-w*0.09f,base-h*0.03f,
                tx+w*0.09f,base-h*0.03f,0xFFFFD98A,14);
            droneLine421(c,w,h,tx-w*0.09f,base,tx+w*0.09f,base,
                0xFFFFD98A,14);
            droneLine421(c,w,h,tx-w*0.09f,base-h*0.03f,
                tx-w*0.09f,base,0xFFFFD98A,4);
            droneLine421(c,w,h,tx+w*0.09f,base-h*0.03f,
                tx+w*0.09f,base,0xFFFFD98A,4);
            for(int i=0;i<=36;i++){
                float f=i/36f, x=w*0.04f+w*0.60f*f;
                float y=base+h*0.035f
                    -(float)Math.sin(f*Math.PI)*h*0.030f;
                droneDot421(c,w,h,x,y,0xFF7FC88A);
            }
            droneFlower421(c,w,h,tx+w*0.17f,cy+h*0.05f,w*0.026f);
        }
    }
    private void drawHolidayApproach406(Canvas c,int w,int h,
            long nowMs,float nightF,float approach,String key){
        int count=approach<0.5f?3:5;
        // v4.0.14 di tepi luar koridor jalan baru, tidak di
        // badan jalan / tiang lampu / dermaga
        float[][] krPos={{0.462f,0.930f},{0.535f,0.888f},
            {0.508f,0.832f},{0.580f,0.812f},{0.662f,0.796f}};
        float[][] jpPos={{0.16f,0.885f},{0.30f,0.905f},
            {0.46f,0.918f},{0.62f,0.905f},{0.76f,0.885f}};
        float[][] pos=key.equals("JP")?jpPos:krPos;
        for(int i=0;i<count;i++){
            float sway=(float)Math.sin(nowMs/1600.0+i*1.7)
                *(0.4f+windFactor())*w*0.0035f;
            float x=pos[i][0]*w+sway, y=pos[i][1]*h;
            float s=w*0.016f*(0.7f+0.3f*approach);
            int a=(int)(255*(0.35f+0.65f*approach));
            // tali + badan lampion kotak kecil + rumbai
            superLine(c,x,y-s*1.5f,x,y-s*0.55f,0xFF3A2A1E,a,
                Math.max(1f,w*0.0014f));
            if(nightF>0.15f)drawSoftGlow(c,x,y,s*2.6f,
                0xFFFFC98A,nightF*approach*0.55f);
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(i%2==0?0xFFF5E6C8:0xFFD64545,a));
            tmpRect.set(x-s*0.55f,y-s*0.55f,x+s*0.55f,y+s*0.55f);
            c.drawRoundRect(tmpRect,s*0.16f,s*0.16f,p);
            p.setColor(alpha(0xFF2B2118,a));
            tmpRect.set(x-s*0.62f,y-s*0.68f,x+s*0.62f,y-s*0.52f);
            c.drawRoundRect(tmpRect,s*0.08f,s*0.08f,p);
            superLine(c,x,y+s*0.55f,x,y+s*1.05f,0xFFD4A017,a,
                Math.max(1f,w*0.0016f));
        }
        p.setStyle(Paint.Style.FILL); p.setAlpha(255);
    }
    // ===== v3.9.0 hari libur nasional + tradisional Jepang =====
    // Interaktif, bukan tempelan: satu motif kecil per hari di
    // foreground tepi danau/lentera batu/sakura, tidak menyentuh
    // Fuji, torii, kasagumo, aset sakura. Koinobori/Hinomaru/
    // tanzaku mengikuti kecepatan+arah angin live (tenang
    // menjuntai, berangin berkibar), chochin/toro nagashi
    // berkelip tertiup angin dan hanya menyala senja-malam,
    // hanabi Omisoka memakai mesin hanabi estetik yang sama,
    // illumination Natal hanya malam. Tali lampion melintang
    // langit lama (sama untuk semua hari) dibuang total.
    // Tanggal kalender Asia/Tokyo, live Nager.Date didahulukan,
    // tabel cadangan LiveLogic. Simulasi panel chip
    // "Hari libur Jepang" hanya pratinjau aplikasi.
    private void drawHolidayJapan(Canvas c,int w,int h,long nowMs,
            String name,float nightF,boolean sim,int weatherCode){
        float dim=1f-0.45f*nightF;
        boolean wet=weatherCode>=51&&weatherCode<=67
            ||weatherCode>=71&&weatherCode<=77
            ||weatherCode>=80&&weatherCode<=82
            ||weatherCode==85||weatherCode==86||weatherCode>=95;
        if(LiveLogic.isJapanFlagDay(name))
            drawHinomaru390(c,w,h,nowMs,nightF);
        switch(name){
            case "Omisoka":
                drawChochinRow390(c,w,h,nowMs,nightF);
                if(!wet)drawFireworks383(c,w,h,nowMs,
                    sim?1.0:LiveLogic.fireworksIntensity(12,31,
                        curSceneHour));
                break;
            case "Shogatsu":
                drawKadomatsu390(c,w*0.335f,h*0.958f,w/540f,nowMs,dim);
                drawKadomatsu390(c,w*0.665f,h*0.958f,w/540f,nowMs,dim);
                // v3.9.1 hanabi tidak terpotong di puncak 00.00:
                // paruh 00.00-01.00 1 Jan tetap digambar mereda.
                if(!wet&&nightF>0.35f)drawFireworks383(c,w,h,nowMs,
                    sim?0:LiveLogic.fireworksIntensity(1,1,
                        curSceneHour));
                break;
            case "Seijin no Hi":
                drawTemari390(c,w,h,nowMs,dim); break;
            case "Setsubun":
                drawHiiragi390(c,w,h,nowMs,dim); break;
            case "Kenkoku Kinen":
                drawChochin390(c,w*0.884f,h*0.862f,w/540f,0xFFF6F2E8,
                    nowMs,nightF,3); break;
            case "Tenno Tanjobi":
                drawKikuPot390(c,w,h,nowMs,dim,0xFFF2C14E); break;
            case "Shunbun no Hi":
                drawSprout390(c,w,h,nowMs,dim);
                drawChochin390(c,w*0.884f,h*0.862f,w/540f,0xFFF7C8DA,
                    nowMs,nightF,5); break;
            case "Hinamatsuri":
                drawHina390(c,w,h,nowMs,dim); break;
            case "Hanami":
                drawHanami390(c,w,h,nowMs,nightF,dim); break;
            case "Showa no Hi":
                drawIris390(c,w,h,nowMs,dim); break;
            case "Golden Week": case "Kenpo Kinenbi":
            case "Midori no Hi": case "Kodomo no Hi":
                drawKoinobori390(c,w,h,nowMs,dim); break;
            case "Kokumin no Kyujitsu":
                drawHiganbana390(c,w,h,nowMs,dim);
                drawChochin390(c,w*0.884f,h*0.862f,w/540f,0xFFF6F2E8,
                    nowMs,nightF,11); break;
            case "Umi no Hi":
                drawUmiGulls390(c,w,h,nowMs,dim); break;
            case "Tanabata":
                drawTanabata390(c,w,h,nowMs,nightF,dim,wet); break;
            case "Yama no Hi":
                drawPineSapling390(c,w,h,nowMs,dim); break;
            case "Obon":
                drawChochinRow390(c,w,h,nowMs,nightF);
                drawToroNagashi390(c,w,h,nowMs,nightF,wet);
                if(nightF>0.25f&&!wet)
                    drawFireflies383(c,w,h,nowMs,nightF);
                break;
            case "Keiro no Hi":
                drawKikuPot390(c,w,h,nowMs,dim,0xFF9A6FD0);
                drawChochin390(c,w*0.884f,h*0.862f,w/540f,0xFFB79AE0,
                    nowMs,nightF,7); break;
            case "Shubun no Hi":
                drawHiganbana390(c,w,h,nowMs,dim); break;
            case "Tsukimi":
                drawTsukimi390(c,w,h,nowMs,dim); break;
            case "Supotsu no Hi":
                drawPennants390(c,w,h,nowMs,dim); break;
            case "Bunka no Hi":
                drawKikuPot390(c,w,h,nowMs,dim,0xFFF6F2E8);
                drawChochin390(c,w*0.884f,h*0.862f,w/540f,0xFFF28C28,
                    nowMs,nightF,9); break;
            case "Shichi-Go-San":
                drawChitose390(c,w,h,nowMs,dim); break;
            case "Kinro Kansha":
                drawInaho390(c,w,h,nowMs,dim); break;
            case "Natal":
                drawIllumination390(c,w,h,nowMs,nightF,dim); break;
            default: break;
        }
        p.setShader(null); p.setStyle(Paint.Style.FILL); p.setAlpha(255);
        p.setMaskFilter(null);
    }
    /** Chochin kertas Jepang: badan oval berusuk mendatar, tutup
     *  kayu, rumbai bawah, bergoyang + berkelip tertiup angin,
     *  menyala mengikuti gelap (siang pucat tidak menyala). */
    private void drawChochin390(Canvas c,float x,float y,float s,
            int col,long nowMs,float nightF,int seed){
        float sway=(float)(Math.sin(nowMs/1600.0+seed*1.7)
            *(2.0+5.0*windFactor())*windEast()
            +gustNoise(nowMs,seed)*2.0*windFactor())*s;
        float cx=x+sway, r=13*s;
        float flick=0.82f+0.18f*(float)Math.sin(nowMs/310.0+seed*2.9)
            *(0.4f+0.6f*windFactor());
        if(nightF>0.05f)glow383(c,cx,y,34*s,0xFFFFCD82,
            (int)(58*nightF*flick));
        line383(c,x,y-r*1.55f,cx,y-r*0.95f,0xFF342822,220,2*s);
        p.setColor(alpha(col,(int)(150+105*nightF)));
        c.drawOval(new RectF(cx-r*0.82f,y-r,cx+r*0.82f,y+r),p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(0.8f,1.1f*s));
        for(int i=-2;i<=2;i++){
            float yy=y+i*r*0.36f;
            float ww=r*0.82f*(float)Math.sqrt(Math.max(0.1,
                1-Math.pow(i*0.36,2)));
            p.setColor(alpha(0xFF8A5A3A,(int)(90+70*nightF)));
            c.drawLine(cx-ww,yy,cx+ww,yy,p);
        }
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(0xFF3A2A20,255));
        c.drawRect(cx-r*0.42f,y-r*1.18f,cx+r*0.42f,y-r*0.94f,p);
        c.drawRect(cx-r*0.42f,y+r*0.94f,cx+r*0.42f,y+r*1.14f,p);
        line383(c,cx,y+r*1.14f,cx+sway*0.4f,y+r*1.62f,
            0xFFD64545,235,2.2f*s);
    }
    private void drawChochinRow390(Canvas c,int w,int h,long nowMs,
            float nightF){
        float s=w/540f;
        int[] cols={0xFFF28C28,0xFFF6F2E8,0xFFD64545};
        float[] fx={0.30f,0.50f,0.70f};
        for(int i=0;i<3;i++)
            drawChochin390(c,w*fx[i],h*0.892f,s,cols[i],nowMs,
                nightF,i*2+1);
    }
    /** Kadomatsu Shogatsu: 3 bambu potong diagonal beda tinggi,
     *  pinus, beri merah nanten, tali jerami; ujung pinus
     *  bergoyang angin. Sepasang mengapit sumbu torii. */
    private void drawKadomatsu390(Canvas c,float x,float baseY,
            float s,long nowMs,float dim){
        float sway=(float)Math.sin(nowMs/2100.0+x*0.01)
            *(1.5f+4f*windFactor())*windEast()*s;
        p.setColor(alpha(0xFF6B4A2E,(int)(255*dim)));
        c.drawRect(x-17*s,baseY-16*s,x+17*s,baseY,p);
        p.setColor(alpha(0xFF8A6238,(int)(255*dim)));
        c.drawRect(x-17*s,baseY-16*s,x+17*s,baseY-11*s,p);
        float[] bx={-9,0,9}, bh={52,66,46};
        for(int i=0;i<3;i++){
            float xx=x+bx[i]*s, top=baseY-(16+bh[i])*s;
            p.setColor(alpha(i==1?0xFF7FA84E:0xFF6E9A44,
                (int)(255*dim)));
            c.drawRect(xx-4.5f*s,top,xx+4.5f*s,baseY-14*s,p);
            poly383(c,new float[]{xx-4.5f*s,top+7*s,xx+4.5f*s,top,
                xx+4.5f*s,top+7*s,xx-4.5f*s,top+14*s},
                0xFFD8E8B0,(int)(255*dim));
            line383(c,xx-4.5f*s,top+24*s,xx+4.5f*s,top+24*s,
                0xFF4E7038,(int)(200*dim),1.6f*s);
        }
        for(int i=0;i<7;i++){
            double a=i*2.4;
            float px=x+(float)Math.cos(a)*20*s+sway;
            float py=baseY-(float)(58+12*Math.sin(a*1.3))*s;
            line383(c,x,baseY-52*s,px,py,0xFF2E6B42,
                (int)(235*dim),3*s);
            p.setColor(alpha(0xFF3E8A54,(int)(235*dim)));
            c.drawCircle(px,py,6*s,p);
        }
        for(int i=0;i<6;i++){
            float px=x+((i*37)%29-14)*s+sway*0.7f;
            float py=baseY-(44+(i*23)%26)*s;
            p.setColor(alpha(0xFFD64545,(int)(255*dim)));
            c.drawCircle(px,py,2.8f*s,p);
        }
        line383(c,x-17*s,baseY-24*s,x+17*s,baseY-24*s,
            0xFFD8B878,(int)(255*dim),3*s);
    }
    /** Hinomaru tiang kecil foreground: kain strip bergelombang
     *  mengikuti angin live; tenang menjuntai rapat tiang,
     *  sepoi terangkat, berangin berkibar penuh. Cakram merah
     *  diklip siluet kain, tidak keluar bendera. */
    private void drawHinomaru390(Canvas c,int w,int h,long nowMs,
            float nightF){
        float s=w/540f, px=w*0.20f, baseY=h*0.962f, topY=h*0.818f;
        float wind=(float)LiveLogic.flagWindFactor(windKmh()
            +Math.max(0,Weather.windGust(ctx)-windKmh())*0.35);
        float dir=windEast()>=0?1f:-1f;
        float fy=topY+4*s, fly=58*s, hoist=39*s;
        int seg=14;
        float[] top=new float[(seg+1)*2], bot=new float[(seg+1)*2];
        double phase=nowMs/(460.0-240*wind);
        for(int i=0;i<=seg;i++){
            double u=i/(double)seg;
            double reach=0.16+0.84*wind;
            double droop=(1-wind)*(1-wind)*46*s*Math.pow(u,1.4);
            double wave=Math.sin(u*5.2-phase)*3.2f*s*wind*u;
            float xx=px+dir*(float)(fly*reach*u
                +(1-wind)*4*s*Math.sin(u*9.0)*u);
            top[i*2]=xx;
            top[i*2+1]=fy+(float)(droop+wave);
            bot[i*2]=xx-dir*(float)((1-wind)*7*s*u);
            bot[i*2+1]=fy+hoist*(float)(1-0.25*(1-wind)*u)
                +(float)(droop*1.12+wave*1.15);
        }
        Path cloth=new Path();
        cloth.moveTo(top[0],top[1]);
        for(int i=1;i<=seg;i++)cloth.lineTo(top[i*2],top[i*2+1]);
        for(int i=seg;i>=0;i--)cloth.lineTo(bot[i*2],bot[i*2+1]);
        cloth.close();
        int shade=(int)(235-55*nightF);
        p.setColor(alpha(0xFFF6F4EE,shade)); c.drawPath(cloth,p);
        c.save(); c.clipPath(cloth);
        float cx=(top[seg]+bot[seg])/2f, cy=(top[seg+1]+bot[seg+1])/2f;
        float rr=hoist*0.30f*(0.45f+0.55f*wind);
        p.setColor(alpha(0xFFBC002D,shade));
        c.drawCircle(cx,cy,rr,p);
        for(int i=1;i<seg;i+=3){
            line383(c,top[i*2],top[i*2+1],bot[i*2],bot[i*2+1],
                0xFFB8C0C8,(int)(70+60*(1-wind)),1.2f*s);
        }
        c.restore();
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.2f*s);
        p.setColor(alpha(0xFF8492A0,190)); c.drawPath(cloth,p);
        p.setStyle(Paint.Style.FILL);
        poly383(c,new float[]{px-2.4f*s,baseY,px+2.4f*s,baseY,
            px+1.2f*s,topY,px-1.2f*s,topY},0xFFD8DEE4,255);
        p.setColor(alpha(0xFFF2B740,255));
        c.drawCircle(px,topY-4*s,4*s,p);
        poly383(c,new float[]{px-13*s,baseY+5*s,px+13*s,baseY+5*s,
            px+9*s,baseY-3*s,px-9*s,baseY-3*s},0xFF949CA4,255);
    }
    /** Koinobori Golden Week: tiang + 3 karper bersegmen
     *  gelombang berjalan; tenang menjuntai ke bawah, berangin
     *  mendatar berkibar mengikuti arah+kecepatan angin. */
    private void drawKoinobori390(Canvas c,int w,int h,long nowMs,
            float dim){
        float s=w/540f, px=w*0.72f, baseY=h*0.962f, topY=h*0.700f;
        float wind=(float)LiveLogic.flagWindFactor(windKmh()
            +Math.max(0,Weather.windGust(ctx)-windKmh())*0.35);
        float dir=windEast()>=0?1f:-1f;
        int[] cols={0xFF2E3440,0xFFD64545,0xFF1F6FD6};
        float[] lens={92,76,60}, ys={0,34,64};
        for(int f=0;f<3;f++){
            float len=lens[f]*s, mouthY=topY+(8+ys[f])*s;
            int seg=12;
            float[] up=new float[(seg+1)*2], dn=new float[(seg+1)*2];
            double phase=nowMs/(380.0-180*wind)+f*1.4;
            for(int i=0;i<=seg;i++){
                double u=i/(double)seg;
                double reach=0.14+0.86*wind;
                double droop=(1-wind)*(1-wind)*len*0.78*Math.pow(u,1.5);
                double wave=Math.sin(u*6.0-phase)*5*s*(0.25+wind)*u;
                float xx=px+dir*(float)(len*reach*u);
                float yy=mouthY+(float)(droop+wave);
                float thick=(13-7*(float)u)*s*(f==0?1f:0.88f);
                up[i*2]=xx; up[i*2+1]=yy-thick;
                dn[i*2]=xx; dn[i*2+1]=yy+thick;
            }
            Path body=new Path();
            body.moveTo(up[0],up[1]);
            for(int i=1;i<=seg;i++)body.lineTo(up[i*2],up[i*2+1]);
            // ekor bercabang
            body.lineTo(up[seg*2]+dir*12*s,up[seg*2+1]-5*s);
            body.lineTo(up[seg*2]+dir*6*s,(up[seg*2+1]+dn[seg*2+1])/2f);
            body.lineTo(dn[seg*2]+dir*12*s,dn[seg*2+1]+5*s);
            for(int i=seg;i>=0;i--)body.lineTo(dn[i*2],dn[i*2+1]);
            body.close();
            p.setColor(alpha(cols[f],(int)(242*dim)));
            c.drawPath(body,p);
            c.save(); c.clipPath(body);
            for(int i=2;i<seg;i+=2){
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(1.6f*s);
                p.setColor(alpha(0xFFFFFFFF,(int)(72*dim)));
                float mx=(up[i*2]+dn[i*2])/2f;
                c.drawArc(new RectF(mx-7*s,up[i*2+1],mx+7*s,
                    dn[i*2+1]),90,180,false,p);
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFFFFFFF,(int)(200*dim)));
            c.drawRect(px+dir*2*s,mouthY-13*s,px+dir*8*s,
                mouthY+13*s,p);
            c.restore();
            p.setColor(alpha(0xFFFFFFFF,(int)(255*dim)));
            c.drawCircle(px+dir*13*s,mouthY-4*s,3.6f*s,p);
            p.setColor(alpha(0xFF1E2228,(int)(255*dim)));
            c.drawCircle(px+dir*13*s,mouthY-4*s,1.8f*s,p);
        }
        poly383(c,new float[]{px-2.6f*s,baseY,px+2.6f*s,baseY,
            px+1.3f*s,topY,px-1.3f*s,topY},0xFFC8D0D8,255);
        p.setColor(alpha(0xFFF2B740,255));
        c.drawCircle(px,topY-5*s,4.5f*s,p);
        // kabuto mungil + iris di kaki tiang
        float kx=px-24*s, ky=baseY-6*s;
        p.setColor(alpha(0xFF8A4A2E,(int)(255*dim)));
        c.drawArc(new RectF(kx-13*s,ky-15*s,kx+13*s,ky+9*s),
            180,180,true,p);
        line383(c,kx-13*s,ky-8*s,kx-20*s,ky-20*s,0xFFF2B740,
            (int)(255*dim),3*s);
        line383(c,kx+13*s,ky-8*s,kx+20*s,ky-20*s,0xFFF2B740,
            (int)(255*dim),3*s);
        drawIrisAt390(c,px+22*s,baseY,s,dim,nowMs);
    }
    private void drawIrisAt390(Canvas c,float x,float baseY,float s,
            float dim,long nowMs){
        for(int k=-2;k<=2;k++){
            float lean=k*6*s+(float)Math.sin(nowMs/1900.0+k)
                *(2+5*windFactor())*windEast()*s;
            line383(c,x,baseY,x+lean,baseY-(34-Math.abs(k)*4)*s,
                0xFF3E7A4E,(int)(240*dim),2.6f*s);
            if(k%2==0){
                float bx=x+lean, by=baseY-(38-Math.abs(k)*4)*s;
                for(int q=-1;q<=1;q++)
                    poly383(c,new float[]{bx,by,bx+q*7*s,by-11*s,
                        bx+q*3*s,by+3*s},0xFF7A5FD0,(int)(245*dim));
                p.setColor(alpha(0xFFF2C14E,(int)(245*dim)));
                c.drawCircle(bx,by-3*s,2.2f*s,p);
            }
        }
    }
    private void drawIris390(Canvas c,int w,int h,long nowMs,float dim){
        float s=w/540f;
        drawIrisAt390(c,w*0.30f,h*0.962f,s,dim,nowMs);
        drawIrisAt390(c,w*0.68f,h*0.962f,s*0.9f,dim,nowMs+900);
    }
    /** Tanabata: sasa bambu foreground + 5 tanzaku berkibar
     *  angin; malam Milky Way + Vega/Altair berseberangan. */
    private void drawTanabata390(Canvas c,int w,int h,long nowMs,
            float nightF,float dim,boolean wet){
        if(nightF>0.30f&&!wet)drawMilkyWay383(c,w,h,nowMs,nightF);
        float s=w/540f, x=w*0.78f, baseY=h*0.962f, topY=h*0.760f;
        float sway=(float)Math.sin(nowMs/2300.0)
            *(2+6*windFactor())*windEast()*s;
        line383(c,x,baseY,x+sway,topY,0xFF4E8A4E,
            (int)(250*dim),4*s);
        int[] cols={0xFFD64545,0xFFF2C14E,0xFF1F6FD6,0xFFF7C8DA,
            0xFF2E9E8B};
        for(int i=0;i<5;i++){
            float u=0.18f+i*0.17f;
            float bx=x+sway*u, by=baseY+(topY-baseY)*u;
            float dir=(i%2==0?1:-1);
            float ex=bx+dir*(22+8*windFactor())*s
                +(float)Math.sin(nowMs/900.0+i*1.8)*3*s*windFactor();
            float ey=by-12*s;
            line383(c,bx,by,ex,ey,0xFF4E8A4E,(int)(235*dim),2.2f*s);
            for(int q=0;q<3;q++)
                line383(c,ex,ey,ex+dir*(8+q*4)*s,ey-(6-q*5)*s,
                    0xFF5CA85C,(int)(220*dim),2*s);
            float tw=(float)Math.sin(nowMs/620.0+i*2.1)
                *(3+7*windFactor())*windEast()*s;
            poly383(c,new float[]{ex-4*s,ey,ex+4*s,ey,
                ex+4*s+tw,ey+26*s,ex-4*s+tw,ey+26*s},
                cols[i],(int)((wet?170:245)*dim));
            line383(c,ex-2*s+tw*0.5f,ey+7*s,ex+2*s+tw*0.5f,ey+7*s,
                0xFF342822,(int)(150*dim),1.2f*s);
            line383(c,ex-2*s+tw*0.8f,ey+14*s,ex+2*s+tw*0.8f,ey+14*s,
                0xFF342822,(int)(130*dim),1.2f*s);
        }
        if(nightF>0.35f&&!wet){
            glow383(c,w*0.30f,h*0.20f,16*s,0xFFDCE9FF,
                (int)(90*nightF));
            glow383(c,w*0.72f,h*0.30f,16*s,0xFFFFE9B0,
                (int)(90*nightF));
            p.setColor(alpha(0xFFFFFFFF,(int)(235*nightF)));
            c.drawCircle(w*0.30f,h*0.20f,2.6f*s,p);
            c.drawCircle(w*0.72f,h*0.30f,2.6f*s,p);
        }
    }
    /** Obon toro nagashi: lentera kertas mengapung di danau,
     *  hanyut angin, bob riak, pantulan cahaya; malam menyala. */
    private void drawToroNagashi390(Canvas c,int w,int h,long nowMs,
            float nightF,boolean wet){
        float s=w/540f;
        float[] fx={0.18f,0.34f,0.52f,0.66f,0.82f};
        for(int i=0;i<fx.length;i++){
            double drift=((nowMs/90000.0*(0.4+windFactor())
                *windEast()+i*0.37)%1.0+1.0)%1.0;
            float x=w*(0.06f+0.88f*(float)((fx[i]+drift*0.12)%1.0));
            float y=h*(0.932f+(i%3)*0.018f)
                +(float)Math.sin(nowMs/1400.0+i*1.9)*2.2f*s;
            float flick=0.8f+0.2f*(float)Math.sin(nowMs/360.0+i*2.7);
            if(nightF>0.05f&&!wet){
                glow383(c,x,y,26*s,0xFFFFCD82,
                    (int)(64*nightF*flick));
                line383(c,x-12*s,y+12*s,x+12*s,y+12*s,0xFFFFCD82,
                    (int)(90*nightF*flick),2*s);
                line383(c,x-7*s,y+17*s,x+7*s,y+17*s,0xFFFFCD82,
                    (int)(55*nightF*flick),1.6f*s);
            }
            poly383(c,new float[]{x-11*s,y+8*s,x+11*s,y+8*s,
                x+8*s,y+13*s,x-8*s,y+13*s},0xFF6B4A2E,240);
            p.setColor(alpha(0xFFF6E8C8,(int)(150+105*nightF)));
            c.drawRect(x-8*s,y-9*s,x+8*s,y+8*s,p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.3f*s);
            p.setColor(alpha(0xFF8A5A3A,220));
            c.drawRect(x-8*s,y-9*s,x+8*s,y+8*s,p);
            c.drawLine(x,y-9*s,x,y+8*s,p);
            p.setStyle(Paint.Style.FILL);
            if(nightF>0.05f){
                p.setColor(alpha(0xFFFFB84E,(int)(230*nightF*flick)));
                c.drawCircle(x,y,2.6f*s,p);
            }
        }
    }
    /** Hinamatsuri: platform kain merah, dua figur hina stilasi
     *  tanpa wajah, hishimochi, ranting persik bergoyang. */
    private void drawHina390(Canvas c,int w,int h,long nowMs,float dim){
        float s=w/540f, x=w*0.30f, baseY=h*0.962f;
        poly383(c,new float[]{x-52*s,baseY,x+52*s,baseY,
            x+42*s,baseY-14*s,x-42*s,baseY-14*s},0xFFB2222C,
            (int)(250*dim));
        poly383(c,new float[]{x-42*s,baseY-14*s,x+42*s,baseY-14*s,
            x+34*s,baseY-26*s,x-34*s,baseY-26*s},0xFFD64545,
            (int)(250*dim));
        int[] robe={0xFF2E4A7A,0xFFD6456B};
        for(int i=0;i<2;i++){
            float fx=x+(i==0?-22:22)*s, fy=baseY-26*s;
            poly383(c,new float[]{fx-15*s,fy,fx+15*s,fy,
                fx+8*s,fy-34*s,fx-8*s,fy-34*s},robe[i],
                (int)(255*dim));
            poly383(c,new float[]{fx-15*s,fy,fx+15*s,fy,
                fx,fy-12*s},0xFFF6F2E8,(int)(200*dim));
            p.setColor(alpha(0xFFF2D8C0,(int)(255*dim)));
            c.drawCircle(fx,fy-41*s,7.5f*s,p);
            p.setColor(alpha(0xFF1E2228,(int)(255*dim)));
            c.drawArc(new RectF(fx-8*s,fy-50*s,fx+8*s,fy-34*s),
                180,180,true,p);
            if(i==0)poly383(c,new float[]{fx-3*s,fy-50*s,fx+3*s,
                fy-50*s,fx+2*s,fy-58*s,fx-2*s,fy-58*s},
                0xFF1E2228,(int)(255*dim));
            else for(int q=-1;q<=1;q++){
                p.setColor(alpha(0xFFF2B740,(int)(255*dim)));
                c.drawCircle(fx+q*6*s,fy-52*s,2.4f*s,p);
            }
        }
        float mx=x, my=baseY-26*s;
        int[] mochi={0xFFF7C8DA,0xFFF6F2E8,0xFF9ACD8A};
        for(int i=0;i<3;i++)
            poly383(c,new float[]{mx-11*s,my-i*7*s,mx,my-(i*7+8)*s,
                mx+11*s,my-i*7*s,mx,my-(i*7-4)*s},mochi[i],
                (int)(255*dim));
        float sway=(float)Math.sin(nowMs/2000.0)
            *(2+5*windFactor())*windEast()*s;
        line383(c,x+58*s,baseY,x+44*s+sway,baseY-64*s,0xFF5A3A28,
            (int)(240*dim),3*s);
        for(int i=0;i<6;i++){
            float u=i/5f;
            drawBlossom(c,x+(58-14*u)*s+sway*u
                +((i*29)%13-6)*s,baseY-(18+46*u)*s,6*s,
                i*47f,dim,true);
        }
    }
    /** Hanami: kelopak ekstra jatuh dari sakura kiri hanyut
     *  angin + kelopak mengapung danau; malam chochin pink. */
    private void drawHanami390(Canvas c,int w,int h,long nowMs,
            float nightF,float dim){
        float s=w/540f;
        for(int i=0;i<16;i++){
            double ph=((nowMs/(26000.0+i*1700)+i*0.618)%1.0+1)%1;
            float x=w*(0.05f+0.34f*((i*37)%10)/10f)
                +(float)Math.sin(nowMs/2400.0+i*2.0)*w*0.02f
                +windEast()*windFactor()*(float)ph*w*0.16f;
            float y=h*(0.72f+0.20f*(float)ph);
            drawBlossom(c,x,y,5.5f*s,(float)(nowMs/90.0+i*53)%360,
                dim*(1f-(float)ph*0.4f),false);
        }
        for(int i=0;i<12;i++){
            float x=w*(0.08f+0.84f*((i*53)%12)/12f)
                +(float)Math.sin(nowMs/5200.0+i*1.7)*w*0.008f
                +windEast()*windFactor()*w*0.01f;
            float y=h*(0.925f+((i*29)%5)*0.013f);
            p.setColor(alpha(0xFFF7C8DA,(int)(190*dim)));
            c.drawOval(new RectF(x-6*s,y-2*s,x+6*s,y+2*s),p);
        }
        if(nightF>0.15f){
            drawChochin390(c,w*0.30f,h*0.892f,s,0xFFF7C8DA,nowMs,
                nightF,11);
            drawChochin390(c,w*0.70f,h*0.892f,s,0xFFF7C8DA,nowMs,
                nightF,13);
        }
    }
    /** Seijin: temari + pita pastel di ranting sakura kiri. */
    private void drawTemari390(Canvas c,int w,int h,long nowMs,float dim){
        float s=w/540f, x=w*0.20f, y=h*0.760f;
        float sway=(float)Math.sin(nowMs/1500.0)
            *(3+7*windFactor())*windEast()*s;
        line383(c,x,y-46*s,x+sway,y-14*s,0xFF8A5A3A,
            (int)(220*dim),2*s);
        p.setColor(alpha(0xFFD6456B,(int)(250*dim)));
        c.drawCircle(x+sway,y,15*s,p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2*s);
        int[] cols={0xFFF6F2E8,0xFFF2C14E,0xFF1F6FD6};
        for(int i=0;i<3;i++){
            p.setColor(alpha(cols[i],(int)(235*dim)));
            c.drawArc(new RectF(x+sway-15*s,y-15*s,x+sway+15*s,
                y+15*s),i*60,180,false,p);
            c.drawArc(new RectF(x+sway-15*s,y-15*s,x+sway+15*s,
                y+15*s),i*60+180,180,false,p);
        }
        p.setStyle(Paint.Style.FILL);
        for(int i=0;i<2;i++){
            float tw=(float)Math.sin(nowMs/700.0+i*2.4)
                *(4+8*windFactor())*windEast()*s;
            poly383(c,new float[]{x+sway,y+14*s,
                x+sway+(i==0?-10:10)*s+tw,y+44*s,
                x+sway+(i==0?-2:2)*s+tw,y+40*s},
                i==0?0xFFF7C8DA:0xFFBFE3F2,(int)(240*dim));
        }
    }
    /** Setsubun: hiiragi berduri + beri merah di lentera batu,
     *  kacang kedelai sesekali terlempar lengkung kecil. */
    private void drawHiiragi390(Canvas c,int w,int h,long nowMs,float dim){
        float s=w/540f, x=w*0.884f, y=h*0.845f;
        float sway=(float)Math.sin(nowMs/1900.0)
            *(2+5*windFactor())*windEast()*s;
        line383(c,x,y+22*s,x+sway,y-24*s,0xFF3E6B34,
            (int)(245*dim),3*s);
        for(int i=0;i<7;i++){
            float u=i/6f, lx=x+sway*u, ly=y+18*s-42*u*s;
            float dir=i%2==0?1:-1;
            poly383(c,new float[]{lx,ly,lx+dir*16*s,ly-7*s,
                lx+dir*11*s,ly+2*s,lx+dir*17*s,ly+6*s,lx,ly+8*s},
                0xFF2E6B42,(int)(245*dim));
        }
        for(int i=0;i<5;i++){
            p.setColor(alpha(0xFFD64545,(int)(255*dim)));
            c.drawCircle(x+sway*0.7f+((i*23)%17-8)*s,
                y-8*s+((i*31)%19-9)*s,3*s,p);
        }
        double ph=((nowMs%9000L)/9000.0);
        if(ph<0.22){
            double t=ph/0.22;
            for(int i=0;i<4;i++){
                double tt=Math.max(0,Math.min(1,t-i*0.06));
                float bx=w*0.62f+(float)(tt*w*0.20f)
                    +windEast()*windFactor()*(float)tt*w*0.03f;
                float by=h*0.985f-(float)(Math.sin(tt*Math.PI)
                    *h*0.075f);
                p.setColor(alpha(0xFFE8D8A8,(int)(240*dim)));
                c.drawOval(new RectF(bx-4*s,by-3*s,bx+4*s,by+3*s),p);
            }
        }
    }
    private void drawSprout390(Canvas c,int w,int h,long nowMs,float dim){
        float s=w/540f;
        for(int i=0;i<5;i++){
            float x=w*(0.24f+i*0.13f), baseY=h*0.962f;
            float lean=(float)Math.sin(nowMs/1800.0+i*1.6)
                *(2+5*windFactor())*windEast()*s;
            line383(c,x,baseY,x+lean,baseY-22*s,0xFF5CA85C,
                (int)(245*dim),2.6f*s);
            poly383(c,new float[]{x+lean,baseY-22*s,
                x+lean-11*s,baseY-32*s,x+lean-2*s,baseY-26*s},
                0xFF8AD08A,(int)(245*dim));
            poly383(c,new float[]{x+lean,baseY-22*s,
                x+lean+11*s,baseY-32*s,x+lean+2*s,baseY-26*s},
                0xFF6EBE6E,(int)(245*dim));
        }
    }
    private void drawKikuPot390(Canvas c,int w,int h,long nowMs,
            float dim,int col){
        float s=w/540f, x=w*0.80f, baseY=h*0.962f;
        poly383(c,new float[]{x-16*s,baseY,x+16*s,baseY,
            x+12*s,baseY-20*s,x-12*s,baseY-20*s},0xFF8A5A3A,
            (int)(255*dim));
        p.setColor(alpha(0xFF3E7A4E,(int)(245*dim)));
        c.drawOval(new RectF(x-22*s,baseY-44*s,x+22*s,baseY-14*s),p);
        float sway=(float)Math.sin(nowMs/2200.0)
            *(1.5f+3.5f*windFactor())*windEast()*s;
        float[][] fl={{-12,-38},{0,-48},{12,-38},{-6,-30},{7,-30}};
        for(float[] f:fl){
            float fx=x+f[0]*s+sway, fy=baseY+f[1]*s;
            for(int k=0;k<10;k++){
                double a=k*Math.PI/5;
                p.setColor(alpha(col,(int)(250*dim)));
                c.drawCircle(fx+(float)Math.cos(a)*6*s,
                    fy+(float)Math.sin(a)*6*s,4*s,p);
            }
            p.setColor(alpha(0xFFC87828,(int)(255*dim)));
            c.drawCircle(fx,fy,3*s,p);
        }
    }
    private void drawUmiGulls390(Canvas c,int w,int h,long nowMs,float dim){
        float s=w/540f;
        for(int i=0;i<3;i++){
            double a=nowMs/(9000.0+i*2600)+i*2.1;
            float x=w*0.50f+(float)Math.cos(a)*w*(0.16f+i*0.05f)
                +windEast()*windFactor()*w*0.02f;
            float y=h*(0.34f+i*0.045f)+(float)Math.sin(a)*h*0.018f;
            float flap=(float)Math.sin(nowMs/420.0+i*1.7)*7*s;
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(Math.max(1.4f,2.4f*s));
            p.setColor(alpha(0xFFF6FAFF,(int)(235*dim)));
            Path g=new Path();
            g.moveTo(x-16*s,y-flap);
            g.quadTo(x-7*s,y+5*s,x,y);
            g.quadTo(x+7*s,y+5*s,x+16*s,y-flap);
            c.drawPath(g,p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFF2B740,(int)(240*dim)));
            c.drawCircle(x+3*s,y+1*s,1.8f*s,p);
        }
    }
    private void drawPineSapling390(Canvas c,int w,int h,long nowMs,
            float dim){
        float s=w/540f, x=w*0.30f, baseY=h*0.962f;
        float sway=(float)Math.sin(nowMs/2100.0)
            *(2+5*windFactor())*windEast()*s;
        line383(c,x,baseY,x+sway,baseY-52*s,0xFF5A3A28,
            (int)(250*dim),4*s);
        float[][] cl={{-16,-46,20},{16,-52,22},{0,-68,24}};
        for(float[] q:cl){
            p.setColor(alpha(0xFF2E6B42,(int)(240*dim)));
            c.drawOval(new RectF(x+(q[0]-q[2])*s+sway,
                baseY+(q[1]-9)*s,x+(q[0]+q[2])*s+sway,
                baseY+(q[1]+9)*s),p);
            p.setColor(alpha(0xFF3E8A54,(int)(200*dim)));
            c.drawOval(new RectF(x+(q[0]-q[2]*0.7f)*s+sway,
                baseY+(q[1]-11)*s,x+(q[0]+q[2]*0.7f)*s+sway,
                baseY+(q[1]+2)*s),p);
        }
    }
    private void drawHiganbana390(Canvas c,int w,int h,long nowMs,
            float dim){
        float s=w/540f;
        for(int i=0;i<6;i++){
            float x=w*(0.16f+i*0.13f), baseY=h*0.962f;
            float lean=(float)Math.sin(nowMs/1900.0+i*1.4)
                *(2+6*windFactor())*windEast()*s;
            float topY=baseY-(34+(i%3)*7)*s;
            line383(c,x,baseY,x+lean,topY,0xFF3E7A4E,
                (int)(240*dim),2.4f*s);
            float fx=x+lean;
            for(int k=0;k<6;k++){
                double a=k*Math.PI/3+0.4;
                float ex=fx+(float)Math.cos(a)*13*s;
                float ey=topY+(float)Math.sin(a)*7*s-4*s;
                line383(c,fx,topY,ex,ey,0xFFD64545,
                    (int)(250*dim),2.2f*s);
                p.setColor(alpha(0xFFF28C28,(int)(250*dim)));
                c.drawCircle(ex,ey,2*s,p);
            }
        }
    }
    /** Tsukimi: susuki bergoyang angin + dango di stand. */
    private void drawTsukimi390(Canvas c,int w,int h,long nowMs,float dim){
        float s=w/540f, x=w*0.16f, baseY=h*0.962f;
        for(int i=-3;i<=3;i++){
            float lean=i*7*s+(float)Math.sin(nowMs/1700.0+i)
                *(3+8*windFactor())*windEast()*s;
            float topY=baseY-(64-Math.abs(i)*6)*s;
            Path q=new Path();
            q.moveTo(x+i*4*s,baseY);
            q.quadTo(x+i*4*s+lean*0.3f,(baseY+topY)/2,
                x+i*4*s+lean,topY);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.2f,2.2f*s));
            p.setColor(alpha(0xFF8A9A5A,(int)(240*dim)));
            c.drawPath(q,p); p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFF2E4C8,(int)(235*dim)));
            c.save(); c.translate(x+i*4*s+lean,topY-8*s);
            c.rotate(lean*0.6f);
            c.drawOval(new RectF(-4*s,-14*s,4*s,14*s),p);
            c.restore();
        }
        float dx=w*0.80f, dy=h*0.962f;
        poly383(c,new float[]{dx-20*s,dy,dx+20*s,dy,dx+14*s,dy-8*s,
            dx-14*s,dy-8*s},0xFF6B4A2E,(int)(255*dim));
        line383(c,dx,dy-8*s,dx,dy-18*s,0xFF6B4A2E,
            (int)(255*dim),4*s);
        float[][] dg={{-11,-24},{0,-27},{11,-24},{-6,-36},{6,-36},
            {0,-46}};
        for(float[] q:dg){
            p.setColor(alpha(0xFFF6F2E8,(int)(255*dim)));
            c.drawCircle(dx+q[0]*s,dy+q[1]*s,7*s,p);
            p.setColor(alpha(0xFFE8DCC8,(int)(160*dim)));
            c.drawCircle(dx+q[0]*s+2*s,dy+q[1]*s+2*s,4*s,p);
        }
    }
    private void drawPennants390(Canvas c,int w,int h,long nowMs,
            float dim){
        float s=w/540f;
        int[] cols={0xFFD64545,0xFFF6F2E8,0xFF1F6FD6};
        float wind=(float)LiveLogic.flagWindFactor(windKmh());
        float dir=windEast()>=0?1f:-1f;
        for(int i=0;i<3;i++){
            float px=w*(0.34f+i*0.16f), baseY=h*0.962f,
                topY=h*0.862f;
            line383(c,px,baseY,px,topY,0xFFC8D0D8,240,2.6f*s);
            float len=(16+22*wind)*s;
            float droop=(1-wind)*16*s;
            float wave=(float)Math.sin(nowMs/520.0+i*1.9)
                *4*s*wind;
            poly383(c,new float[]{px,topY+3*s,
                px+dir*len,topY+10*s+droop+wave,
                px,topY+19*s},cols[i],(int)(245*dim));
        }
    }
    /** Shichi-Go-San: chitose-ame + kincir kertas berputar
     *  sebanding kecepatan angin di lentera batu. */
    private void drawChitose390(Canvas c,int w,int h,long nowMs,float dim){
        float s=w/540f, x=w*0.80f, baseY=h*0.962f;
        float sway=(float)Math.sin(nowMs/1800.0)
            *(2+5*windFactor())*windEast()*s;
        poly383(c,new float[]{x-9*s+sway,baseY-72*s,x+9*s+sway,
            baseY-72*s,x+7*s,baseY,x-7*s,baseY},0xFFF6F2E8,
            (int)(250*dim));
        poly383(c,new float[]{x-9*s+sway,baseY-72*s,x+9*s+sway,
            baseY-72*s,x+8*s+sway*0.8f,baseY-54*s,
            x-8*s+sway*0.8f,baseY-54*s},0xFFD64545,(int)(250*dim));
        drawBlossom(c,x+sway,baseY-63*s,6*s,20f,dim,false);
        float kx=w*0.884f, ky=h*0.838f;
        line383(c,kx,ky+30*s,kx,ky,0xFF8A5A3A,(int)(240*dim),2.4f*s);
        double rot=nowMs/(900.0-650*windFactor());
        int[] cols={0xFFD64545,0xFFF2C14E,0xFF1F6FD6,0xFF2E9E8B};
        for(int i=0;i<4;i++){
            double a=rot+i*Math.PI/2;
            float ex=kx+(float)Math.cos(a)*15*s;
            float ey=ky+(float)Math.sin(a)*15*s;
            poly383(c,new float[]{kx,ky,ex,ey,
                kx+(float)Math.cos(a+0.7)*9*s,
                ky+(float)Math.sin(a+0.7)*9*s},cols[i],
                (int)(245*dim));
        }
        p.setColor(alpha(0xFFF6F2E8,(int)(255*dim)));
        c.drawCircle(kx,ky,3*s,p);
    }
    private void drawInaho390(Canvas c,int w,int h,long nowMs,float dim){
        float s=w/540f, x=w*0.30f, baseY=h*0.962f;
        for(int i=-3;i<=3;i++){
            float lean=i*8*s+(float)Math.sin(nowMs/2000.0+i*1.2)
                *(2+6*windFactor())*windEast()*s;
            float topY=baseY-(52-Math.abs(i)*5)*s;
            Path q=new Path();
            q.moveTo(x+i*3*s,baseY);
            q.quadTo(x+i*3*s+lean*0.2f,(baseY+topY)/2,
                x+i*3*s+lean,topY);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.2f,2.2f*s));
            p.setColor(alpha(0xFFC8A84E,(int)(245*dim)));
            c.drawPath(q,p); p.setStyle(Paint.Style.FILL);
            for(int k=0;k<5;k++){
                float u=k/4f;
                float gx=x+i*3*s+lean*(0.75f+0.25f*u)
                    +(k%2==0?-4:4)*s;
                float gy=topY+u*20*s;
                p.setColor(alpha(0xFFF2C14E,(int)(250*dim)));
                c.save(); c.translate(gx,gy); c.rotate(lean*0.5f);
                c.drawOval(new RectF(-3*s,-6*s,3*s,6*s),p);
                c.restore();
            }
        }
        line383(c,x-12*s,baseY-18*s,x+12*s,baseY-18*s,0xFF8A5A3A,
            (int)(250*dim),4*s);
    }
    /** Natal Jepang: illumination lampu mungil di sakura gundul
     *  kiri + wreath lentera batu; kelap-kelip hanya malam,
     *  tanpa pohon Natal/Sinterklas (beda dari Korea). */
    private void drawIllumination390(Canvas c,int w,int h,long nowMs,
            float nightF,float dim){
        float s=w/540f;
        int[] cols={0xFFFFE9B0,0xFFBFE3F2,0xFFFFE9B0,0xFFF7C8DA};
        for(int i=0;i<34;i++){
            double h1=Math.abs(Math.sin(i*127.1)*43758.5453)%1.0;
            double h2=Math.abs(Math.sin(i*311.7)*12543.123)%1.0;
            float x=w*(0.02f+0.34f*(float)h1);
            float y=h*(0.745f+0.15f*(float)h2);
            float tw=0.55f+0.45f*(float)Math.sin(nowMs/640.0+i*2.3);
            if(nightF>0.08f){
                glow383(c,x,y,11*s,cols[i%4],
                    (int)(70*nightF*tw));
                p.setColor(alpha(cols[i%4],
                    (int)(255*nightF*tw)));
                c.drawCircle(x,y,2.4f*s,p);
            }else{
                p.setColor(alpha(cols[i%4],(int)(120*dim)));
                c.drawCircle(x,y,1.8f*s,p);
            }
        }
        float x=w*0.884f, y=h*0.852f;
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(7*s);
        p.setColor(alpha(0xFF2E6B42,(int)(250*dim)));
        c.drawCircle(x,y,17*s,p); p.setStyle(Paint.Style.FILL);
        for(int i=0;i<8;i++){
            double a=i*Math.PI/4;
            float bx=x+(float)Math.cos(a)*17*s;
            float by=y+(float)Math.sin(a)*17*s;
            float tw=0.6f+0.4f*(float)Math.sin(nowMs/580.0+i*1.9);
            if(nightF>0.08f)glow383(c,bx,by,9*s,0xFFFFE9B0,
                (int)(60*nightF*tw));
            p.setColor(alpha(i%2==0?0xFFD64545:0xFFF2B740,
                (int)((nightF>0.08f?255*tw:200)*dim)));
            c.drawCircle(bx,by,2.8f*s,p);
        }
        poly383(c,new float[]{x,y+17*s,x-9*s,y+28*s,x-2*s,y+24*s},
            0xFFD64545,(int)(250*dim));
        poly383(c,new float[]{x,y+17*s,x+9*s,y+28*s,x+2*s,y+24*s},
            0xFFD64545,(int)(250*dim));
    }
    private void glow383(Canvas c,float x,float y,float r,int col,int a){
        if(a<=2)return;
        p.setShader(new RadialGradient(x,y,r,
            new int[]{alpha(col,a),alpha(col,a/3),alpha(col,0)},
            new float[]{0f,0.55f,1f},Shader.TileMode.CLAMP));
        c.drawCircle(x,y,r,p); p.setShader(null);
    }
    private float flagDim383=1f; // redup bendera utama tanpa saveLayer
    private final Path polyPath423=new Path();
    private static final float[][] BIRD_OFF423=
        {{0f,0f,1f},{-0.052f,0.014f,0.94f},{-0.061f,-0.017f,0.90f},
        {-0.118f,0.030f,0.86f},{-0.104f,-0.036f,0.88f},
        {-0.171f,0.012f,0.80f},{-0.158f,-0.020f,0.83f}};
    private void poly383(Canvas c,float[] pts,int col,int a){
        // v4.0.41 redup bendera = warna digelapkan opak,
        // BUKAN alpha diturunkan (menara belakang tembus
        // kain terbaca bayangan menara di bendera)
        if(flagDim383<0.999f)col=LiveLogic.flagShade441(col,flagDim383);
        // v4.0.23 audit jank: Path dipakai ulang (dulu new
        // Path tiap panggilan; dermaga bawah saja ~477/frame).
        Path q=polyPath423; q.reset(); q.moveTo(pts[0],pts[1]);
        for(int i=2;i<pts.length;i+=2)q.lineTo(pts[i],pts[i+1]);
        q.close(); p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(col,a)); c.drawPath(q,p);
    }
    /** Segiempat tanpa alokasi float[]/Path untuk loop panas. */
    private void polyQuad423(Canvas c,float x1,float y1,float x2,float y2,
            float x3,float y3,float x4,float y4,int col,int a){
        if(flagDim383<0.999f)col=LiveLogic.flagShade441(col,flagDim383);
        Path q=polyPath423; q.reset(); q.moveTo(x1,y1);
        q.lineTo(x2,y2); q.lineTo(x3,y3); q.lineTo(x4,y4);
        q.close(); p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(col,a)); c.drawPath(q,p);
    }
    private void line383(Canvas c,float x1,float y1,float x2,float y2,
                         int col,int a,float width){
        if(flagDim383<0.999f)col=LiveLogic.flagShade441(col,flagDim383);
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(0.8f,width));
        p.setColor(alpha(col,a)); c.drawLine(x1,y1,x2,y2,p);
        p.setStyle(Paint.Style.FILL);
    }
    private void drawBokjumeoni383(Canvas c,int w,int h,long nowMs){
        float s=1.35f*(w/540f);
        float sway=(float)Math.sin(nowMs/1600.0)*3f*s*(0.4f+windFactor())
            +windEast()*windFactor()*4f*s;
        float x=w*0.205f+sway, y=h*0.139f, r=17*s; // v4.0.29 tali menempel dahan hinggap
        line383(c,w*0.205f,y-r*2.6f,x,y-r*0.75f,0xFF783C28,255,2*s);
        poly383(c,new float[]{x-r*0.42f,y-r*0.55f,x+r*0.42f,y-r*0.55f,
            x+r*0.2f,y-r,x-r*0.2f,y-r},0xFFD63A2F,255);
        p.setColor(alpha(0xFFC62C3E,255));
        c.drawOval(new RectF(x-r,y-r*0.62f,x+r,y+r*0.95f),p);
        p.setColor(alpha(0xFFDE4A58,255));
        c.drawOval(new RectF(x-r*0.62f,y-r*0.3f,x+r*0.62f,y+r*0.68f),p);
        p.setColor(alpha(0xFFF2B740,255));
        c.drawOval(new RectF(x-6*s,y-2*s,x+6*s,y+10*s),p);
        line383(c,x-4*s,y+r*0.95f,x-6*s+sway*0.5f,y+r*1.5f,0xFFF2B740,255,3*s);
        line383(c,x+4*s,y+r*0.95f,x+6*s+sway*0.5f,y+r*1.5f,0xFFF2B740,255,3*s);
    }

    /** v3.9.9 Modul 5: tumpukan salju di permukaan mengikuti
     *  snowAccum 0..1 (intensitas + lama turun + suhu). Korea:
     *  atap apartemen, pelataran kaki Namsan, tepi jalur
     *  berkelok, pucuk hutan pinus, tanah foreground. Jepang:
     *  kasagi torii + tanah tepi danau. Ranting Korea TIDAK
     *  diberi salju (koreksi Wahyu v3.8.4 tetap). Ketebalan dan
     *  alpha sebanding akumulasi: baru turun tipis samar,
     *  lama deras tebal jelas, mencair menipis lagi. */
    private void drawSnowAccumulation399(Canvas c,int w,int h,
            String key,float nightF){
        float a=snowAccum;
        if(a<=0.02f)return;
        int col=nightF>0.5f?0xFFC2D2DC:0xFFDCE7EC; // v4.0.15 muted snow-slate
        float s=w/540f;
        p.setStyle(Paint.Style.FILL); p.setShader(null);
        if(key.equals("KR")){
            // atap apartemen (segmen atap aset KR)
            float[][] roofs={{0.016f,0.152f,0.6335f},{0.170f,0.308f,0.6135f},
                {0.326f,0.430f,0.6475f},{0.448f,0.578f,0.6215f},
                {0.596f,0.700f,0.6495f}}; // v4.0.26 atap desain ulang
            for(float[] r:roofs){
                float th=(1.5f+4.5f*a)*s;
                p.setColor(alpha(col,(int)(46+104*a)));
                tmpRect.set(w*r[0],h*r[2]-th,w*r[1],h*r[2]+th*0.35f);
                c.drawRoundRect(tmpRect,th*0.6f,th*0.6f,p);
            }
            // pelataran kaki Namsan (lembut, bukan pita)
            p.setColor(alpha(col,(int)(34+78*a)));
            tmpRect.set(w*0.615f,h*0.782f,w*0.925f,
                h*0.782f+(3f+7f*a)*s);
            c.drawRoundRect(tmpRect,4*s,4*s,p);
            // tepi jalur berkelok: gundukan lembut di tikungan
            float[][] path={{0.612f,0.812f},{0.512f,0.852f},
                {0.502f,0.888f},{0.462f,0.928f},{0.400f,0.956f}};
            for(int i=0;i<path.length;i++){
                float rr=(8f+16f*a)*s;
                glow383(c,w*path[i][0],h*path[i][1],rr,col,
                    (int)(18+48*a));
            }
            // pucuk hutan pinus: bintik salju menempel makin rapat
            int n=(int)(90*a);
            for(int i=0;i<n;i++){
                double ha=LiveLogic.hash01(1201,i);
                double hb=LiveLogic.hash01(1301,i);
                float x=(float)(ha*w);
                float y=h*(0.775f+0.135f*(float)hb);
                float rr=(1.6f+3.2f*a*(float)hb)*s;
                p.setColor(alpha(col,(int)(36+92*a)));
                tmpRect.set(x-rr,y-rr*0.45f,x+rr,y+rr*0.45f);
                c.drawOval(tmpRect,p);
            }
        }else{ // JP: kasagi torii + tanah tepi danau
            p.setColor(alpha(col,(int)(70+150*a)));
            float th=(2f+5f*a)*s;
            tmpRect.set(w*0.36f,h*0.585f-th,w*0.64f,h*0.585f+th*0.3f);
            c.drawRoundRect(tmpRect,th*0.6f,th*0.6f,p);
        }
        // tanah foreground memutih sebanding tumpukan
        p.setDither(true);
        p.setShader(new LinearGradient(0,h*0.86f,0,h,
            new int[]{alpha(col,0),alpha(col,(int)(34+88*a))},
            null,Shader.TileMode.CLAMP));
        c.drawRect(0,h*0.86f,w,h,p); p.setShader(null);
        p.setDither(false); p.setAlpha(255);
    }
    /** v3.9.9 eoksae (억새) ilalang perak tepi foreground saat
     *  puncak gugur akhir Okt-pertengahan Nov: helai melambai
     *  pelan tertiup angin, kepala bulu keperakan. */
    private void drawEoksae399(Canvas c,int w,int h,long nowMs,
            float nightF){
        float peak=LiveLogic.autumnPeakFactor(effDoy());
        if(peak<=0.03f)return;
        float s=w/540f, wf=windFactor(), we=windEast();
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<26;i++){
            double ha=LiveLogic.hash01(1401,i);
            double hb=LiveLogic.hash01(1501,i);
            // dua rumpun tepi bawah kiri & kanan, tengah bersih
            float bx=w*(i<13?0.015f+0.16f*(float)ha
                             :0.83f+0.155f*(float)ha);
            float by=h*(0.985f-0.02f*(float)hb);
            float len=h*(0.055f+0.045f*(float)hb)*peak;
            double sway=Math.sin(nowMs/1700.0+i*1.31)
                *(0.10+0.30*wf)+we*wf*0.35;
            float tx=bx+(float)sway*len*0.55f, ty=by-len;
            int alphaV=(int)((120+90*hb)*peak*(1f-0.4f*nightF));
            p.setStrokeWidth(Math.max(1f,1.7f*s));
            p.setColor(alpha(0xFFB9A06A,alphaV));
            c.drawLine(bx,by,(bx+tx)/2f+we*w*0.004f,(by+ty)/2f,p);
            c.drawLine((bx+tx)/2f+we*w*0.004f,(by+ty)/2f,tx,ty,p);
            // kepala bulu perak lembut
            p.setStyle(Paint.Style.FILL);
            glow383(c,tx,ty-h*0.008f,(7f+6f*(float)hb)*s,
                0xFFF2E4C4,(int)(alphaV*0.55f));
            p.setStyle(Paint.Style.STROKE);
        }
        p.setStyle(Paint.Style.FILL); p.setAlpha(255);
    }
    /** v3.9.9 bangpaeyeon (방패연) Seollal: layang-layang
     *  perisai persegi panjang berlubang bundar tengah, aksen
     *  taegeuk merah-biru di kertas hanji, ekor pita meliuk,
     *  melayang pelan di langit atas ikut angin. */
    private void drawBangpaeyeon399(Canvas c,int w,int h,long nowMs){
        float wf=windFactor(), we=windEast();
        for(int i=0;i<2;i++){
            float s=w/540f*(i==0?1f:0.72f);
            float cx=w*(0.34f+i*0.30f)
                +(float)Math.sin(nowMs/5200.0+i*2.4)*w*0.030f
                +we*wf*w*0.020f;
            float cy=h*(0.205f+i*0.075f)
                +(float)Math.sin(nowMs/3600.0+i*1.8)*h*0.012f;
            // v4.0.17 layangan tidak menumpuk piringan matahari
            if(frameSunX>-1f){
                float dx=cx-frameSunX, dy=cy-frameSunY;
                float minD=frameSunR+w*0.085f;
                if(dx*dx+dy*dy<minD*minD){
                    cx=frameSunX+(dx>=0?minD:-minD);
                    cy=Math.max(h*0.10f,cy-h*0.045f);
                }
            }
            float kw=34*s, kh=44*s;
            double tilt=Math.sin(nowMs/2400.0+i*2.1)*(4+9*wf)
                +we*wf*7;
            c.save(); c.translate(cx,cy); c.rotate((float)tilt);
            // ekor pita meliuk di bawah
            for(int seg=0;seg<6;seg++){
                float t0=seg/6f,t1=(seg+1)/6f;
                line383(c,(float)Math.sin(nowMs/700.0+seg*0.9+i)*7*s*t0,
                    kh+t0*46*s,
                    (float)Math.sin(nowMs/700.0+(seg+1)*0.9+i)*7*s*t1,
                    kh+t1*46*s,seg%2==0?0xFFCD2E3A:0xFF0047A0,
                    210,Math.max(1f,2.6f*s));
            }
            // badan kertas hanji + rangka bambu
            p.setColor(alpha(0xFFF7F3E9,248));
            tmpRect.set(-kw,-kh,kw,kh); c.drawRect(tmpRect,p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f,2.2f*s));
            p.setColor(alpha(0xFF8A6A48,255)); c.drawRect(tmpRect,p);
            c.drawLine(-kw,-kh,kw,kh,p); c.drawLine(kw,-kh,-kw,kh,p);
            p.setStyle(Paint.Style.FILL);
            // aksen taegeuk sederhana di sudut atas
            p.setColor(alpha(0xFFCD2E3A,255));
            c.drawArc(new RectF(-kw,-kh,0,0),180,180,true,p);
            p.setColor(alpha(0xFF0047A0,255));
            c.drawArc(new RectF(0,-kh,kw,0),0,180,true,p);
            // lubang bundar tengah (banggu-gumeong): langit tembus
            p.setColor(alpha(0xFF7FB6D9,255));
            c.drawCircle(0,0,11*s,p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f,2f*s));
            p.setColor(alpha(0xFF8A6A48,255));
            c.drawCircle(0,0,11*s,p);
            p.setStyle(Paint.Style.FILL);
            c.restore();
            // tali layangan samar turun ke arah pelataran
            line383(c,cx,cy+kh*0.4f,w*0.66f,h*0.79f,
                0xFF5A6A78,34,Math.max(0.7f,0.8f*s)); // benang halus
        }
        p.setShader(null); p.setStyle(Paint.Style.FILL); p.setAlpha(255);
    }
    /** v3.9.9 dancheong Hangeul malam: pola geometris emas
     *  pudar alpha rendah di bingkai pelataran + lampu jalur. */
    private void drawDancheong399(Canvas c,int w,int h,long nowMs,
            float nightF){
        if(nightF<=0.25f)return;
        float s=w/540f;
        int a=(int)(90*nightF);
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(1f,1.8f*s));
        p.setColor(alpha(0xFFD9B45A,a));
        // bingkai geometris pelataran kaki Namsan
        float x0=w*0.625f,x1=w*0.915f,y0=h*0.762f,y1=h*0.798f;
        c.drawRect(x0,y0,x1,y1,p);
        for(int i=0;i<8;i++){
            float x=x0+(x1-x0)*(i+0.5f)/8f;
            c.drawLine(x-6*s,(y0+y1)/2f,x,(y0+y1)/2f-6*s,p);
            c.drawLine(x,(y0+y1)/2f-6*s,x+6*s,(y0+y1)/2f,p);
            c.drawLine(x+6*s,(y0+y1)/2f,x,(y0+y1)/2f+6*s,p);
            c.drawLine(x,(y0+y1)/2f+6*s,x-6*s,(y0+y1)/2f,p);
        }
        p.setStyle(Paint.Style.FILL); p.setAlpha(255);
    }
    /** v3.9.9 Dongji malam terpanjang: pendaran oranye hangat
     *  ekstra di jendela apartemen + lampu jalur, kontras dingin. */
    private void drawDongjiWarm399(Canvas c,int w,int h,long nowMs,
            float nightF){
        if(nightF<=0.15f)return;
        float s=w/540f;
        float flick=0.88f+0.12f*(float)Math.sin(nowMs/900.0);
        float[][] win={{0.105f,0.685f},{0.205f,0.675f},{0.315f,0.688f},
            {0.420f,0.678f},{0.520f,0.690f},{0.775f,0.735f}};
        for(float[] q:win)
            glow383(c,w*q[0],h*q[1],26*s,0xFFFFC478,
                (int)(52*nightF*flick));
        float[][] path={{0.610f,0.803f},{0.498f,0.877f},{0.442f,0.920f}};
        for(float[] q:path)
            glow383(c,w*q[0],h*q[1],30*s,0xFFFFB45C,
                (int)(64*nightF*flick));
        p.setShader(null); p.setStyle(Paint.Style.FILL); p.setAlpha(255);
    }
    /** v4.0.21 lampion gantung di dahan sakura kiri atas
     *  dikembalikan (Wahyu: "lampion di dahan ilang kah?"):
     *  dulu hanya Seollal yang punya lampion dahan (kotak
     *  Cheongwadae), event lampion lain cuma di tiang jalur
     *  dan preview tidak menggambarnya sama sekali. Sekarang
     *  semua perayaan lampion (Daeboreum, Buddha/
     *  Yeondeunghoe, Chuseok, Dongji, Tahun Baru) menggantung
     *  3 lampion bulat di titik ranting yang sama dengan
     *  Seollal, menghindari magpie hinggap (0,252/0,086) dan
     *  bokjumeoni, ikut goyangan dahan + ayunan pendulum
     *  angin fase beda. Hari biasa mati total
     *  (LiveLogic.branchLanternMode), cuaca ekstrem padam
     *  lewat lanternAllowed di pemanggil jendela. */
    private void drawBranchLanterns421(Canvas c,int w,int h,
            long nowMs,float nightF,String name,float f){
        if(f<=0.02f||!LiveLogic.branchLanternMode(name))return;
        float[][] pos={{0.088f,0.070f,0.030f},{0.362f,0.114f,0.042f},
                       {0.505f,0.050f,0.026f}}; // v4.0.29 titik di dahan baru
        int[][] cols;
        switch(name){
            case "Chuseok": // cheongsachorong merah-biru-krem
                cols=new int[][]{{0xFFC62C3E,0xFF1F6FD6},
                    {0xFF1F6FD6,0xFFC62C3E},{0xFFF3E2BC,0xFFC62C3E}};
                break;
            case "Buddha": case "Yeondeunghoe": // warna-warni
                cols=new int[][]{{0xFFF2A7C3,0xFFC62C3E},
                    {0xFFF7D154,0xFFE08A2E},{0xFF7FC8BC,0xFF1F6FD6}};
                break;
            case "Dongji": // merah hangat
                cols=new int[][]{{0xFFC62C3E,0xFF8E1F2C},
                    {0xFFD64545,0xFFC62C3E},{0xFFC62C3E,0xFFF2B740}};
                break;
            case "Daeboreum": // krem-oranye bulan purnama
                cols=new int[][]{{0xFFF7E8C8,0xFFF2B740},
                    {0xFFF2B740,0xFFE08A2E},{0xFFF7E8C8,0xFFC62C3E}};
                break;
            default: // Tahun Baru hanji krem aksen dancheong
                cols=new int[][]{{0xFFF7E8C8,0xFFC62C3E},
                    {0xFFF3E2BC,0xFF1F6FD6},{0xFFF7E8C8,0xFFF2B740}};
                break;
        }
        float wf=windFactor();
        float branchSway=branchSwayDeg(nowMs);
        for(int i=0;i<3;i++){
            float sc=w/540f;
            float hangX=w*pos[i][0]+branchSway*w*0.004f;
            float hangY=h*pos[i][1];
            float cord=h*pos[i][2];
            double swayDeg=LiveLogic.squareLanternSwayDeg(
                nowMs,wf,windEast(),i);
            float flick=0.84f+0.16f*(float)Math.sin(nowMs/310.0+i*2.3)
                *(0.5f+wf);
            c.save();
            c.translate(hangX,hangY);
            c.rotate((float)swayDeg);
            float rx=13f*sc, ry=15f*sc;
            float cy=cord+ry+3f*sc;
            float glowA=(10+40*Math.max(nightF,
                frameLampBoost*0.85f))*flick*f;
            glow383(c,0,cy,34*sc,0xFFFFC978,(int)glowA);
            glow383(c,0,cy,20*sc,0xFFFFD98F,(int)(glowA*0.8f));
            line383(c,0,0,0,cord,0xFF5A3A28,(int)(255*f),1.8f*sc);
            p.setColor(alpha(0xFFC62C3E,(int)(255*f)));
            c.drawCircle(0,cord+1.5f*sc,2.0f*sc,p);
            // badan bulat dua warna (atas/bawah) + inti terang
            p.setShader(new RadialGradient(0,cy,ry*1.15f,
                new int[]{alpha(0xFFFFF3D6,(int)(255*f)),
                          alpha(cols[i][0],(int)(255*f)),
                          alpha(cols[i][1],(int)(255*f))},
                new float[]{0f,0.55f,1f},Shader.TileMode.CLAMP));
            c.drawOval(-rx,cy-ry,rx,cy+ry,p);
            p.setShader(null);
            // rusuk vertikal halus + garis tengah
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(0.8f,1.2f*sc));
            p.setColor(alpha(0xFF4A3628,(int)(64*f)));
            for(int k=-2;k<=2;k++){
                float xx=k*rx/2.6f;
                c.drawLine(xx,cy-ry*0.92f,xx*0.82f,cy+ry*0.92f,p);
            }
            c.drawLine(-rx,cy,rx,cy,p);
            p.setStyle(Paint.Style.FILL);
            // tutup atas/bawah + rumbai
            p.setColor(alpha(0xFF342822,(int)(255*f)));
            c.drawRect(-rx*0.45f,cy-ry-2.5f*sc,rx*0.45f,cy-ry+1f*sc,p);
            c.drawRect(-rx*0.45f,cy+ry-1f*sc,rx*0.45f,cy+ry+2.5f*sc,p);
            for(int k=-1;k<=1;k++)
                line383(c,k*3.8f*sc,cy+ry+2.5f*sc,
                    k*3.8f*sc+(float)swayDeg*0.5f*sc,
                    cy+ry+11.5f*sc,
                    k==0?cols[i][1]:0xFFF2B740,(int)(220*f),2.2f*sc);
            c.restore();
        }
        p.setShader(null); p.setStyle(Paint.Style.FILL); p.setAlpha(255);
    }
    /** v3.9.8 Seollal: tepat 3 lampion KOTAK khas
     *  Cheongwadae Sarangchae DIGANTUNG di dahan kiri atas
     *  (koreksi Wahyu: versi v3.9.7 tiga lampion bertiang di
     *  jalan setapak kegedean tidak proporsional seperti
     *  gondola). Badan kotak kecil proporsional (lebar
     *  ~4,4% layar, seukuran bokjumeoni), tali dari ranting
     *  dahan yang sama dengan magpie (ikut goyangan dahan
     *  sangat halus + ayunan pendulum angin sendiri, fase
     *  tiap lampion beda), KELUAR CAHAYA hangat dari badan
     *  hanji: pendaran radial lembut + inti terang berkelip
     *  tertiup angin, makin terasa saat senja/malam, siang
     *  tetap menyala samar. Posisi menghindari magpie
     *  hinggap (0,228) dan bokjumeoni (0,205). */
    private void drawSeollalSquareLanterns397(Canvas c,int w,int h,
            long nowMs,float nightF){
        // titik gantung di ranting dahan kiri atas + panjang tali
        float[][] pos={{0.088f,0.070f,0.030f},{0.362f,0.114f,0.042f},
                       {0.505f,0.050f,0.026f}}; // v4.0.29 titik di dahan baru
        float wf=windFactor();
        float branchSway=branchSwayDeg(nowMs);
        for(int i=0;i<3;i++){ // tepat 3 lampion kotak
            float s=w/540f; // skala dasar sama elemen lain
            float hangX=w*pos[i][0]+branchSway*w*0.004f;
            float hangY=h*pos[i][1];
            float cord=h*pos[i][2];
            double swayDeg=LiveLogic.squareLanternSwayDeg(
                nowMs,wf,windEast(),i);
            float flick=0.84f+0.16f*(float)Math.sin(nowMs/310.0+i*2.3)
                *(0.5f+wf);
            c.save();
            c.translate(hangX,hangY);
            c.rotate((float)swayDeg); // ayunan di titik gantung
            float bw2=12*s, bh=15.5f*s; // badan ~4,4% lebar layar
            float top=cord+4*s, bot=top+bh*2;
            float midY=(top+bot)/2;
            // cahaya keluar: pendaran hangat berlapis dari badan
            // v4.0.0 D.4 lampion ikut menyala siang mendung
            float glowA=(8+32*Math.max(nightF,
                frameLampBoost*0.85f))*flick;
            glow383(c,0,midY,32*s,0xFFFFC978,(int)glowA);
            glow383(c,0,midY,19*s,0xFFFFD98F,(int)(glowA*0.80f));
            // tali gantung dari ranting ke atap lampion
            line383(c,0,0,0,cord,0xFF5A3A28,255,1.8f*s);
            p.setColor(alpha(0xFFC62C3E,255));
            c.drawCircle(0,cord+1.5f*s,2.0f*s,p); // manik merah
            // atap penutup kotak bertepi terangkat + finial
            poly383(c,new float[]{-bw2-4*s,top+2*s,-bw2+2*s,top-4*s,
                bw2-2*s,top-4*s,bw2+4*s,top+2*s},0xFF3E2C20,255);
            p.setColor(alpha(0xFFC62C3E,255));
            c.drawCircle(0,top-5.5f*s,2.1f*s,p);
            // badan kotak: sisi samping lebih gelap (kedalaman)
            poly383(c,new float[]{bw2,top,bw2+4*s,top+3*s,
                bw2+4*s,bot+3*s,bw2,bot},0xFFD8C49A,255);
            // muka depan kertas hanji krem menyala dari dalam:
            // gradasi inti terang di tengah -> tepi lebih hangat
            p.setShader(new RadialGradient(0,midY,bh*1.15f,
                new int[]{alpha(0xFFF7E8C8,255),
                          alpha(0xFFEFD9AE,255),
                          alpha(0xFFE3BE82,255)},
                new float[]{0f,0.55f,1f},Shader.TileMode.CLAMP));
            c.drawRect(-bw2,top,bw2,bot,p);
            p.setShader(null);
            // inti cahaya berkelip tertiup angin
            glow383(c,0,midY,13*s,0xFFFFE8BC,
                (int)((28+34*nightF)*flick));
            // bingkai kayu + kisi jendela kotak
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f,2.0f*s));
            p.setColor(alpha(0xFF4A3628,255));
            c.drawRect(-bw2,top,bw2,bot,p);
            p.setStrokeWidth(Math.max(0.8f,1.3f*s));
            c.drawLine(-bw2,midY,bw2,midY,p);
            c.drawLine(-bw2/3f,top,-bw2/3f,bot,p);
            c.drawLine(bw2/3f,top,bw2/3f,bot,p);
            p.setStyle(Paint.Style.FILL);
            // aksen dancheong merah-biru tipis di tepi atas/bawah
            p.setColor(alpha(0xFFC62C3E,255));
            c.drawRect(-bw2,top,bw2,top+2.2f*s,p);
            p.setColor(alpha(0xFF1F6FD6,255));
            c.drawRect(-bw2,bot-2.2f*s,bw2,bot,p);
            // alas kayu bawah + rumbai merah-emas ikut goyang
            p.setColor(alpha(0xFF342822,255));
            c.drawRect(-bw2*0.7f,bot,bw2*0.7f,bot+3*s,p);
            for(int k=-1;k<=1;k++)
                line383(c,k*3.8f*s,bot+3*s,
                    k*3.8f*s+(float)swayDeg*0.5f*s,bot+11.5f*s,
                    k==0?0xFFC62C3E:0xFFF2B740,255,2.2f*s);
            c.restore();
        }
        p.setShader(null); p.setStyle(Paint.Style.FILL); p.setAlpha(255);
    }
    /** v3.9.8 Gwangbokjeol 15 Agustus 10.00: flypast 3 jet
     *  tempur mungil (pemimpin + 2 sayap) melintas kiri->kanan
     *  di langit Namsan, pemimpin menarik bendera Korea
     *  (Taegeukgi) ramping berkibar kena angin di
     *  belakang-bawah formasi, jejak asap warna taegeuk
     *  merah/biru/putih tipis. Koreksi Wahyu dari screenshot
     *  HP v3.9.7: dulu 5 jet kegedean + bendera 34% lebar
     *  mendominasi langit dan menabrak pesawat komersil;
     *  sekarang jet ~6% lebar (lebih kecil dari pesawat
     *  komersil), bendera 19% lebar, dan pesawat komersil
     *  di-skip selama jendela flypast (drawPlane).
     *  Progres 0..1 dari LiveLogic.gwangbokJetProgress. */
    private void drawGwangbokJets397(Canvas c,int w,int h,
            long nowMs,double prog){
        float cx=w*(float)(-0.24+1.52*prog);
        float cy=h*0.195f-(float)Math.sin(prog*Math.PI)*h*0.016f;
        float[][] off={{0f,0f},{-0.058f,-0.021f},{-0.058f,0.021f}};
        int[] smoke={0xFFFFFFFF,0xFFCD2E3A,0xFF0047A0};
        // bendera ramping ditarik di belakang-bawah pemimpin
        float bw2=w*(float)LiveLogic.GWANGBOK_BANNER_W_FRAC;
        float bh=bw2*2f/3f;
        float bx=cx-w*0.085f-bw2, by=cy+h*0.040f;
        drawTaegeukBanner397(c,bx,by,bw2,bh,nowMs);
        // tali penarik dari pemimpin ke dua sudut bendera
        line383(c,cx-w*0.026f,cy+h*0.004f,bx+bw2,by+bh*0.08f,
            0xFF3A444E,190,Math.max(1f,w*0.0016f));
        line383(c,cx-w*0.026f,cy+h*0.004f,bx+bw2,by+bh*0.92f,
            0xFF3A444E,190,Math.max(1f,w*0.0016f));
        // jejak asap warna tipis dari tiap jet (memudar)
        for(int i=0;i<off.length;i++){
            float jx=cx+off[i][0]*w, jy=cy+off[i][1]*h;
            for(int seg=0;seg<12;seg++){
                float t0=seg/12f, t1=(seg+1)/12f;
                float sx0=jx-w*0.027f-t0*w*0.17f;
                float sx1=jx-w*0.027f-t1*w*0.17f;
                float sy0=jy+(float)Math.sin(nowMs/700.0+seg*0.7+i)*h*0.0012f*t0
                    +t0*h*0.007f;
                float sy1=jy+(float)Math.sin(nowMs/700.0+(seg+1)*0.7+i)*h*0.0012f*t1
                    +t1*h*0.007f;
                line383(c,sx0,sy0,sx1,sy1,smoke[i],
                    (int)(120*(1-t0)),Math.max(1f,w*0.0038f*(1-t0*0.55f)));
            }
        }
        for(int i=off.length-1;i>=0;i--)
            drawFighterJet397(c,cx+off[i][0]*w,cy+off[i][1]*h,
                w*(float)LiveLogic.GWANGBOK_JET_HALF_LEN_FRAC,i==0);
        p.setShader(null); p.setStyle(Paint.Style.FILL); p.setAlpha(255);
    }
    /** Jet tempur flat Sailfish: hidung runcing, sayap delta
     *  menyapu, ekor ganda, kokpit, aksen merah-biru. s = setengah
     *  panjang badan. Pemimpin sedikit lebih besar. */
    private void drawFighterJet397(Canvas c,float x,float y,float s,
            boolean leader){
        if(leader)s*=1.12f;
        c.save(); c.translate(x,y);
        p.setStyle(Paint.Style.FILL);
        int body=0xFF2E3A46, bodyL=0xFF4A5A6A, dark=0xFF1C242E;
        // sayap jauh delta
        poly383(c,new float[]{s*0.05f,-s*0.10f,-s*0.52f,-s*0.62f,
            -s*0.72f,-s*0.60f,-s*0.38f,-s*0.08f},dark,255);
        // ekor tegak ganda
        poly383(c,new float[]{-s*0.72f,-s*0.08f,-s*0.92f,-s*0.44f,
            -s*0.76f,-s*0.46f,-s*0.58f,-s*0.10f},body,255);
        poly383(c,new float[]{-s*0.72f,s*0.10f,-s*0.90f,s*0.34f,
            -s*0.72f,s*0.36f,-s*0.56f,s*0.12f},body,255);
        // badan runcing
        Path fus=new Path();
        fus.moveTo(s*1.25f,0f);
        fus.quadTo(s*0.85f,-s*0.20f,s*0.30f,-s*0.22f);
        fus.lineTo(-s*0.72f,-s*0.16f);
        fus.quadTo(-s*0.92f,-s*0.10f,-s*0.90f,0f);
        fus.quadTo(-s*0.92f,s*0.12f,-s*0.70f,s*0.17f);
        fus.lineTo(s*0.35f,s*0.20f);
        fus.quadTo(s*0.90f,s*0.16f,s*1.25f,0f);
        fus.close();
        p.setShader(new LinearGradient(0,-s*0.22f,0,s*0.22f,
            bodyL,body,Shader.TileMode.CLAMP));
        c.drawPath(fus,p); p.setShader(null);
        // kokpit
        p.setColor(alpha(0xFF9FD4E8,255));
        Path cock=new Path();
        cock.moveTo(s*0.88f,-s*0.05f);
        cock.quadTo(s*0.70f,-s*0.20f,s*0.44f,-s*0.19f);
        cock.lineTo(s*0.48f,-s*0.04f); cock.close(); c.drawPath(cock,p);
        // sayap dekat delta + aksen taegeuk di ujung sayap
        poly383(c,new float[]{s*0.18f,s*0.10f,-s*0.34f,s*0.66f,
            -s*0.58f,s*0.64f,-s*0.30f,s*0.12f},body,255);
        poly383(c,new float[]{-s*0.34f,s*0.66f,-s*0.44f,s*0.50f,
            -s*0.58f,s*0.64f},0xFFCD2E3A,255);
        // garis aksen badan merah-biru + nozzle
        line383(c,s*0.55f,s*0.13f,-s*0.55f,s*0.13f,
            0xFFCD2E3A,255,Math.max(1f,s*0.07f));
        line383(c,s*0.55f,s*0.19f,-s*0.55f,s*0.19f,
            0xFF0047A0,255,Math.max(1f,s*0.07f));
        p.setColor(alpha(0xFF141A20,255));
        c.drawOval(new RectF(-s*0.98f,-s*0.09f,-s*0.84f,s*0.09f),p);
        // detail: intake, garis panel, roundel taegeuk sayap,
        // kilau kanopi
        poly383(c,new float[]{s*0.30f,s*0.16f,s*0.02f,s*0.30f,
            -s*0.18f,s*0.28f,-s*0.02f,s*0.15f},dark,255);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(0.7f,s*0.025f));
        p.setColor(alpha(0xFF141C26,170));
        c.drawLine(s*0.38f,-s*0.20f,s*0.34f,s*0.18f,p);
        c.drawLine(-s*0.30f,-s*0.17f,-s*0.34f,s*0.16f,p);
        c.drawLine(s*0.10f,s*0.14f,-s*0.44f,s*0.58f,p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFCD2E3A);
        c.drawArc(new RectF(-s*0.50f,s*0.36f,-s*0.30f,s*0.56f),
            180,180,true,p);
        p.setColor(0xFF0047A0);
        c.drawArc(new RectF(-s*0.50f,s*0.36f,-s*0.30f,s*0.56f),
            0,180,true,p);
        p.setColor(alpha(0xFFFFFFFF,190));
        c.drawCircle(s*0.66f,-s*0.13f,Math.max(0.8f,s*0.035f),p);
        c.restore();
    }
    /** Bendera Korea besar berkibar: kain putih bergelombang
     *  angin (strip vertikal berarsir), taegeuk merah di atas
     *  biru di bawah, trigram hitam di empat sudut -- semua
     *  diklip siluet kain supaya tidak keluar bendera. */
    private void drawTaegeukBanner397(Canvas c,float bx,float by,
            float bw2,float bh,long nowMs){
        int cols=22;
        double phase=nowMs/260.0;
        float wf=windFactor();
        java.util.function.BiFunction<Double,Double,float[]> pt=
            (u,v)->new float[]{
                bx+(float)(u*bw2),
                by+(float)(v*bh+Math.sin(u*5.2-phase)*bh*0.055*u
                    *(0.6+0.7*wf)+Math.sin(u*2.4-phase*0.6)*bh*0.03*u)};
        // siluet kain untuk klip
        Path cloth=new Path();
        for(int i=0;i<=cols;i++){
            float[] q=pt.apply(i/(double)cols,0.0);
            if(i==0)cloth.moveTo(q[0],q[1]); else cloth.lineTo(q[0],q[1]);
        }
        for(int i=cols;i>=0;i--){
            float[] q=pt.apply(i/(double)cols,1.0);
            cloth.lineTo(q[0],q[1]);
        }
        cloth.close();
        // strip kain berarsir mengikuti gelombang
        for(int i=0;i<cols;i++){
            double u0=i/(double)cols, u1=(i+1)/(double)cols;
            float[] a=pt.apply(u0,0.0), b=pt.apply(u1,0.0);
            float[] d=pt.apply(u1,1.0), e=pt.apply(u0,1.0);
            double shade=0.5+0.5*Math.cos(u0*5.2-phase);
            int col=shade>0.62?0xFFFFFFFF:shade>0.38?0xFFF0F3F6:0xFFDCE4EC;
            poly383(c,new float[]{a[0],a[1],b[0],b[1],d[0],d[1],e[0],e[1]},
                col,252);
        }
        c.save(); c.clipPath(cloth);
        float[] ctr=pt.apply(0.5,0.5);
        float r=bh*0.25f;
        // taegeuk: merah atas, biru bawah, lekuk S sederhana
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(0xFFCD2E3A,255));
        c.drawArc(new RectF(ctr[0]-r,ctr[1]-r,ctr[0]+r,ctr[1]+r),
            180,180,true,p);
        p.setColor(alpha(LiveLogic.flagShade441(
            0xFF0047A0,flagDim383),255));
        c.drawArc(new RectF(ctr[0]-r,ctr[1]-r,ctr[0]+r,ctr[1]+r),
            0,180,true,p);
        c.drawCircle(ctr[0]-r/2,ctr[1],r/2,p);
        p.setColor(alpha(0xFFCD2E3A,255));
        c.drawCircle(ctr[0]+r/2,ctr[1],r/2,p);
        // trigram empat sudut (garis utuh/patah khas Taegeukgi)
        double[][] tri={{0.16,0.20,-33},{0.84,0.20,33},
                        {0.16,0.80,33},{0.84,0.80,-33}};
        int[][] bars={{1,1,1},{0,1,0},{1,0,1},{0,0,0}};
        for(int t=0;t<4;t++){
            float[] tc=pt.apply(tri[t][0],tri[t][1]);
            c.save(); c.translate(tc[0],tc[1]); c.rotate((float)tri[t][2]);
            float bl=bh*0.17f, bt=bh*0.035f, gap=bh*0.045f;
            for(int k=0;k<3;k++){
                float yy=(k-1)*(bt+gap);
                if(bars[t][k]==1){
                    p.setColor(alpha(0xFF14181E,255));
                    c.drawRect(-bl/2,yy-bt/2,bl/2,yy+bt/2,p);
                }else{
                    p.setColor(alpha(0xFF14181E,255));
                    c.drawRect(-bl/2,yy-bt/2,-bl*0.08f,yy+bt/2,p);
                    c.drawRect(bl*0.08f,yy-bt/2,bl/2,yy+bt/2,p);
                }
            }
            c.restore();
        }
        c.restore();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f,bw2*0.004f));
        p.setColor(alpha(0xFF9AA8B6,200)); c.drawPath(cloth,p);
        p.setStyle(Paint.Style.FILL);
    }
    private void lotus383(Canvas c,float x,float y,float s,int col,
                          long nowMs,float nightF,int seed){
        float bob=(float)Math.sin(nowMs/1700.0+seed*1.9)*2.0f*s
            *(0.5f+windFactor());
        float drift=windEast()*windFactor()*3f*s
            *(float)Math.sin(nowMs/4200.0+seed);
        x+=drift; y+=bob;
        float r=11*s; // v4.0.15 lebih kecil proporsional
        float flick=0.85f+0.15f*(float)Math.sin(nowMs/380.0+seed*2.7);
        glow383(c,x,y-r*0.4f,24*s,0xFFFFD696,
            (int)((22+42*nightF)*flick));
        // kelopak membulat lebar (bukan kerucut runcing):
        // tiap kelopak kurva quad tumpul, saturasi sudah
        // diturunkan di palet pemanggil.
        int[] angs={-58,-29,0,29,58};
        float[] scs={0.80f,0.94f,1.02f,0.94f,0.80f};
        for(int i=0;i<5;i++){
            double a=Math.toRadians(angs[i]-90);
            float tipX=x+(float)Math.cos(a)*r*0.92f*scs[i];
            float tipY=y+(float)Math.sin(a)*r*0.92f*scs[i];
            float px=(float)Math.cos(a+1.57)*r*0.62f;
            float py=(float)Math.sin(a+1.57)*r*0.62f;
            Path petal=new Path();
            petal.moveTo(x-px,y);
            petal.quadTo(x-px*0.55f+(tipX-x)*0.45f,
                y-py*0.55f+(tipY-y)*0.45f-r*0.18f,tipX,tipY);
            petal.quadTo(x+px*0.55f+(tipX-x)*0.45f,
                y+py*0.55f+(tipY-y)*0.45f-r*0.18f,x+px,y);
            petal.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(col,232)); c.drawPath(petal,p);
        }
        p.setColor(alpha(0xFFF2DFA8,240));
        c.drawOval(new RectF(x-3f*s,y-r*0.55f,x+3f*s,y-r*0.08f),p);
        p.setColor(alpha(0xFF2E6E54,185));
        c.drawOval(new RectF(x-r*1.15f,y+2*s,x+r*1.15f,y+7*s),p);
        float rr=r*(1.3f+0.25f*(float)Math.sin(nowMs/900.0+seed));
        line383(c,x-rr,y+9*s,x+rr,y+9*s,0xFFDFF2FF,58,1.4f*s);
        if(nightF>0.05f)for(int i=0;i<4;i++){
            float wob=(float)Math.sin(nowMs/1400.0+seed+i*2.1)
                *3f*s*(0.5f+windFactor());
            float len=r*(0.55f+0.22f*i)
                *(0.6f+0.4f*(float)Math.abs(
                    Math.sin(nowMs/1700.0+i+seed)));
            line383(c,x+wob-len/2f,y+(11+i*4)*s,
                x+wob+len/2f,y+(11+i*4)*s,col,
                (int)(42*nightF*(1f-i*0.2f)),1.4f*s);
        }
    }
    private void drawLotusPond383(Canvas c,int w,int h,long nowMs,float nightF){
        // v4.0.23 koreksi Wahyu: lentera teratai HANYA air
        // terbuka kanan danau (x>=0,46), tidak nabrak pier/
        // dermaga kiri-bawah dan tiang pancangnya.
        float[] fx={0.47f,0.59f,0.70f,0.81f,0.91f,0.64f};
        float[] fy={0.976f,0.988f,0.974f,0.987f,0.975f,0.966f};
        float[] fs={1.10f,1.40f,1.20f,1.50f,1.25f,0.95f};
        int[] cols={0xFFF7B7C8,0xFFFFD678,0xFF96DCCD,
                    0xFFF7B7C8,0xFFFFC8A0,0xFFB4C8F5};
        for(int i=0;i<6;i++)
            lotus383(c,w*fx[i],h*fy[i],fs[i]*(w/540f),cols[i],
                nowMs,nightF,i+11);
    }
    private void drawKites383(Canvas c,int w,int h,long nowMs){
        float[][] k={{0.30f,0.26f,1.0f},{0.55f,0.18f,0.8f},{0.72f,0.32f,0.65f}};
        int[] cols={0xFFD63A2F,0xFF1F6FD6,0xFFF2B740};
        float wf=windFactor();
        for(int i=0;i<3;i++){
            float s=k[i][2]*(w/540f);
            float bob=(float)Math.sin(nowMs/(1500.0-500*wf)+i*2.1)*7*s;
            float drift=windEast()*(4+14*wf)*s
                *(float)Math.sin(nowMs/3600.0+i*1.4);
            float x=w*k[i][0]+drift, y=h*k[i][1]+bob;
            float kw=30*s, kh=40*s;
            float tilt=windEast()*0.18f+0.08f*(float)Math.sin(nowMs/1200.0+i);
            c.save(); c.translate(x,y); c.rotate((float)Math.toDegrees(tilt));
            // v4.0.28 DESAIN ULANG layangan bangpaeyeon Korea:
            // segi empat melengkung khas (bukan belah ketupat),
            // lubang tengah, taegeuk mini, rangka bambu silang
            // + lengkung, ekor pita tetap bergelombang angin
            float bow=kw*0.16f*(1f+wf);
            Path kite=new Path();
            kite.moveTo(-kw,-kh*0.82f);
            kite.quadTo(0,-kh-bow,kw,-kh*0.82f);
            kite.quadTo(kw+bow*0.5f,0,kw,kh*0.82f);
            kite.quadTo(0,kh+bow*0.4f,-kw,kh*0.82f);
            kite.quadTo(-kw-bow*0.5f,0,-kw,-kh*0.82f);
            kite.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(cols[i],255)); c.drawPath(kite,p);
            p.setColor(alpha(0xFFFFFFFF,110));
            tmpRect.set(-kw,-kh,0,0); c.drawRect(tmpRect,p);
            p.setColor(alpha(0xFF1C242E,45));
            tmpRect.set(0,0,kw,kh); c.drawRect(tmpRect,p);
            // lubang tengah bangpaeyeon + taegeuk mini
            p.setColor(alpha(0xFFF6EFE2,255));
            c.drawCircle(0,0,10*s,p);
            p.setColor(alpha(0xFFD63A2F,255));
            c.drawArc(new RectF(-7*s,-7*s,7*s,7*s),180,180,true,p);
            p.setColor(alpha(0xFF1F4E9E,255));
            c.drawArc(new RectF(-7*s,-7*s,7*s,7*s),0,180,true,p);
            c.drawCircle(-3.5f*s,0,3.5f*s,p);
            p.setColor(alpha(0xFFD63A2F,255));
            c.drawCircle(3.5f*s,0,3.5f*s,p);
            // rangka bambu: silang + diagonal + tepi
            line383(c,-kw,-kh*0.82f,kw,kh*0.82f,0xFF6E5040,220,1.6f*s);
            line383(c,kw,-kh*0.82f,-kw,kh*0.82f,0xFF6E5040,220,1.6f*s);
            line383(c,-kw,0,kw,0,0xFF3C322C,255,2*s);
            line383(c,0,-kh,0,kh,0xFF3C322C,255,2*s);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1.2f,2.2f*s));
            p.setColor(alpha(0xFF3C322C,235));
            c.drawPath(kite,p);
            p.setStyle(Paint.Style.FILL);
            c.restore();
            // ekor pita bergelombang tertiup angin
            float px=x, py=y+kh;
            for(int j=1;j<=12;j++){
                float t=j/12f;
                float nx=x+(float)Math.sin(t*6+nowMs/500.0+i)*14*s
                    -windEast()*(10+30*wf)*t*s;
                float ny=y+kh+t*90*s;
                line383(c,px,py,nx,ny,0xFF464C54,200,2*s);
                if(j%3==0)poly383(c,new float[]{nx-7*s,ny,nx+7*s,ny,
                    nx,ny+9*s},j%6==3?0xFFF2B740:0xFF1F6FD6,255);
                px=nx; py=ny;
            }
        }
    }
    /** v4.0.25 balon Hari Anak sore: dilepas dari area
     *  pelataran/dermaga, naik PELAN (siklus 80-115 detik
     *  per balon, fase beda), hanyut mengikuti ARAH +
     *  KECEPATAN angin asli/simulasi (windEast/windFactor,
     *  gust ikut mengayun), mengecil halus saat menjauh,
     *  tali melengkung tertinggal di bawah. Sore saja
     *  (gerbang LiveLogic 15.00-19.00 memudar halus,
     *  hujan/badai ditahan). Anti-tabrakan: jalur naik
     *  di kiri-tengah, menjauhi kepala Namsan kanan dan
     *  dahan kiri atas; layangan tetap motif siangnya. */
    private void drawChildrensDayBalloons425(Canvas c,int w,int h,
            long nowMs,double sceneHour,int weatherCode){
        float gate=(float)LiveLogic.childrensDayBalloonFade(
            sceneHour,weatherCode);
        if(gate<0.02f)return;
        float wf=windFactor(), we=windEast();
        float gust=gustNoise(nowMs,4.25);
        int[] cols={0xFFF26D6D,0xFFF2B740,0xFF3FB8AF,0xFFF28BB4,
                    0xFF5B8DEF,0xFF9B7EDE,0xFFFF8A5C,0xFF6FCF97,
                    0xFFF26D6D};
        // titik lepas x, fase awal, siklus detik, skala
        float[][] bal={{0.16f,0.08f,92f,1.00f},{0.24f,0.34f,104f,0.86f},
            {0.32f,0.58f,86f,1.08f},{0.40f,0.18f,112f,0.78f},
            {0.47f,0.72f,96f,0.94f},{0.20f,0.82f,108f,0.72f},
            {0.53f,0.44f,90f,0.82f},{0.36f,0.90f,100f,0.68f},
            {0.58f,0.04f,116f,0.62f}};
        for(int i=0;i<bal.length;i++){
            double cyc=bal[i][2]*1000.0;
            double prog=((nowMs/cyc)+bal[i][1])%1.0;
            // naik pelan: easing lembut, cepat sedikit di awal
            float rise=(float)(1-Math.pow(1-prog,1.35));
            float fade=(float)Math.min(1,Math.min(prog/0.10,
                (1-prog)/0.14));
            int a=(int)(238*gate*fade*fade);
            if(a<=4)continue;
            float s=(w/540f)*bal[i][3]*(1f-0.26f*rise);
            float sway=(float)Math.sin(nowMs/2100.0+i*1.83)
                *(3.5f+7f*wf)*s
                +gust*(2f+6f*wf)*s*(0.4f+rise);
            float x=w*bal[i][0]
                +we*(0.035f+0.16f*wf)*rise*w+sway;
            float y=h*(0.80f-0.60f*rise)
                +(float)Math.sin(nowMs/2600.0+i*2.4)*3f*s;
            // jangan masuk kepala Namsan / keluar layar
            x=Math.max(w*0.045f,Math.min(w*0.76f,x));
            float rx=18.5f*s, ry=22.5f*s;
            float tilt=we*(4f+9f*wf)
                +(float)Math.sin(nowMs/2300.0+i*1.7)*2.5f;
            // tali melengkung tertinggal, ujung tertiup angin
            float px=x, py=y+ry+4f*s;
            for(int j=1;j<=7;j++){
                float t=j/7f;
                float nx=x+(float)Math.sin(t*4.2+nowMs/900.0+i*2.0)
                    *(4f+5f*wf)*s*t
                    -we*(6f+16f*wf)*s*t*t;
                float ny=y+ry+4f*s+t*44f*s;
                line383(c,px,py,nx,ny,0xFF4A4238,
                    (int)(a*0.72f),Math.max(1f,1.5f*s));
                px=nx; py=ny;
            }
            c.save(); c.translate(x,y); c.rotate(tilt);
            // badan balon: bayangan offset di belakang,
            // oval membulat utuh, sorot kecil kiri atas
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFF1C242E,(int)(a*0.20f)));
            tmpRect.set(-rx+2.5f*s,-ry+3.5f*s,rx+2.5f*s,ry+3.5f*s);
            c.drawOval(tmpRect,p);
            p.setColor(alpha(cols[i],a));
            tmpRect.set(-rx,-ry,rx,ry);
            c.drawOval(tmpRect,p);
            p.setColor(alpha(0xFFFFFFFF,(int)(a*0.42f)));
            tmpRect.set(-rx*0.54f,-ry*0.68f,-rx*0.14f,-ry*0.30f);
            c.drawOval(tmpRect,p);
            // simpul kecil di bawah balon
            poly383(c,new float[]{-4.5f*s,ry-1f*s,4.5f*s,ry-1f*s,
                0,ry+5.5f*s},cols[i],a);
            c.restore();
        }
        p.setStyle(Paint.Style.FILL); p.setAlpha(255);
    }
    private void drawHangul383(Canvas c,int w,int h,long nowMs,float nightF){
        String[] glyphs={"가","나","다","라","한"};
        float[][] pos={{0.16f,0.20f,150},{0.30f,0.30f,120},
            {0.13f,0.40f,105},{0.34f,0.15f,95},{0.46f,0.24f,80}};
        p.setTypeface(TF_SANS423);
        p.setTextSize(w*0.082f);
        for(int i=0;i<glyphs.length;i++){
            float floatY=(float)Math.sin(nowMs/2600.0+i*1.6)*h*0.006f;
            float driftX=windEast()*windFactor()*w*0.01f
                *(float)Math.sin(nowMs/5200.0+i);
            int a=(int)(pos[i][2]*(0.55f+0.45f*nightF));
            p.setColor(alpha(0xFFFFF0CD,a));
            c.drawText(glyphs[i],w*pos[i][0]+driftX,
                h*pos[i][1]+floatY,p);
        }
    }
    private void drawChristmasPine383(Canvas c,int w,int h,long nowMs,float nightF){
        // v4.0.23 pinus Natal dibuat lebih bagus (Wahyu):
        // pendek lebar di tepi danau KANAN x0,855 (jauh pier
        // kiri), cabang bertingkat melengkung turun organik
        // bukan segitiga polos, garland melengkung, ornamen+
        // lampu hangat berkelip, salju di ujung cabang,
        // bintang emas puncak. Tanpa gereja/salib.
        float s=w/540f*0.60f, x=w*0.855f, y=h*0.952f;
        float sway=windEast()*windFactor()*2.2f*s
            +(float)Math.sin(nowMs/1600.0)*1.2f*s*(0.4f+windFactor());
        glow383(c,x,y-64*s,58*s,0xFFFFD696,(int)(16+34*nightF));
        // bayangan + batang bertekstur
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(0xFF0A1A14,110));
        c.drawOval(new RectF(x-46*s,y-3*s,x+46*s,y+7*s),p);
        p.setColor(alpha(0xFF5C4028,255));
        c.drawRect(x-5.5f*s,y-18*s,x+5.5f*s,y,p);
        line383(c,x-2*s,y-16*s,x-2*s,y-2*s,0xFF7A5834,200,1.8f*s);
        line383(c,x+2.5f*s,y-15*s,x+2.5f*s,y-3*s,0xFF46301C,200,1.8f*s);
        // 5 tingkat cabang scallop melengkung turun
        int[] greens={0xFF14532E,0xFF1A603E,0xFF1E6E46,0xFF237A4E,0xFF2A8658};
        for(int i=0;i<5;i++){
            float f=i/4f;
            float ww=(62-40*f)*s, baseY=y-(16+i*21)*s;
            float topY=baseY-34*s;
            float cx=x+sway*f;
            Path tier=new Path();
            tier.moveTo(cx-ww,baseY);
            int scallops=6;
            for(int k=1;k<=scallops;k++){
                float u=k/(float)scallops;
                float px=cx-ww+2*ww*u;
                float py=baseY-(float)Math.sin(u*Math.PI)*10*s
                    +((k%2==0)?3.5f*s:0);
                tier.quadTo(px-ww/scallops,baseY+5*s,px,py);
            }
            tier.quadTo(cx+ww*0.45f,topY+16*s,cx,topY);
            tier.quadTo(cx-ww*0.45f,topY+16*s,cx-ww,baseY);
            tier.close();
            p.setColor(alpha(greens[i],255)); c.drawPath(tier,p);
            // sorot cabang sisi cahaya + salju ujung cabang
            for(int k=0;k<7;k++){
                float u=k/6f, px=cx-ww+2*ww*u;
                float py=baseY-(float)Math.sin(u*Math.PI)*10*s;
                line383(c,px,py+2*s,cx+(px-cx)*0.55f,py-13*s,
                    0xFF3E9A68,120,2.2f*s);
                p.setColor(alpha(0xFFEAF4FA,165));
                c.drawOval(new RectF(px-5*s,py-2.5f*s,px+5*s,py+2*s),p);
            }
        }
        // garland emas melengkung antar tingkat (swag)
        for(int i=0;i<4;i++){
            float f=i/3f, ww=(52-34*f)*s, gy=y-(30+i*21)*s;
            float cx=x+sway*f;
            for(int k=0;k<=16;k++){
                float u=k/16f;
                float gx=cx-ww+2*ww*u;
                float gyy=gy+(float)Math.sin(u*Math.PI*2)*5*s;
                float tw=0.7f+0.3f*(float)Math.sin(nowMs/500.0+k+i*3);
                glow383(c,gx,gyy,5.5f*s,0xFFFFE9A8,(int)(40*nightF*tw));
                p.setColor(alpha(0xFFFFE9A8,(int)(200+55*tw)));
                c.drawCircle(gx,gyy,1.9f*s,p);
            }
        }
        // ornamen bulat + lampu warna hangat berkelip fase beda
        int[] cols={0xFFFF5C5C,0xFFFFD678,0xFF8CDCFF,0xFFFFAADC,0xFFFF9A5C};
        for(int i=0;i<30;i++){
            float t=(float)(Math.abs(Math.sin(i*127.1)*43758.5453)%1.0);
            float yy=y-(24+t*92)*s, ww=56*s*(1-t*0.74f);
            float lx=x+sway*t+((float)(Math.abs(Math.sin(i*311.7)
                *12543.123)%1.0)*2-1)*ww;
            float tw=0.6f+0.4f*(float)Math.sin(nowMs/430.0+i*1.9);
            glow383(c,lx,yy,8.5f*s,cols[i%5],(int)(58*tw*nightF));
            p.setColor(alpha(cols[i%5],(int)(185+70*tw)));
            c.drawCircle(lx,yy,(i%3==0?4.2f:3.2f)*s,p);
            p.setColor(alpha(0xFFFFFFFF,(int)(150*tw)));
            c.drawCircle(lx-1.2f*s,yy-1.2f*s,1.1f*s,p);
        }
        // kado kecil di kaki pohon
        int[][] gifts={{-30,0xFFC62C3E},{-12,0xFF2E7D5B},{16,0xFF3E6FB8},{32,0xFFF2B740}};
        for(int[] g:gifts){
            float gx=x+g[0]*s, gw=13*s, gh=10*s;
            p.setColor(alpha(g[1],255));
            c.drawRect(gx-gw/2,y-gh,gx+gw/2,y,p);
            line383(c,gx,y-gh,gx,y,0xFFFFE9A8,230,2.2f*s);
            line383(c,gx-gw/2,y-gh*0.55f,gx+gw/2,y-gh*0.55f,
                0xFFFFE9A8,200,1.8f*s);
        }
        // bintang emas puncak berkelip + pendaran
        float sx=x+sway, sy=y-126*s;
        float pulse=1f+0.10f*(float)Math.sin(nowMs/700.0);
        glow383(c,sx,sy,20*s,0xFFFFDE82,(int)(50*nightF*pulse));
        float[] pts=new float[20];
        for(int i=0;i<10;i++){
            double a=-Math.PI/2+i*Math.PI/5;
            float rr=(i%2==0?13f:5.5f)*s*pulse;
            pts[i*2]=sx+(float)Math.cos(a)*rr;
            pts[i*2+1]=sy+(float)Math.sin(a)*rr;
        }
        poly383(c,pts,0xFFFFDE82,255);
    }
    /** v4.0.25 Sinterklas VEKTOR HIDUP (koreksi Wahyu:
     *  sprite CC0 lama jelek, rusa diam tidak interaktif,
     *  tidak ada jejak salju di belakang, gambar belakang
     *  terpotong di tepi sprite). Sekarang digambar kode:
     *  3 rusa berderap kaki fase beda + kepala mengangguk,
     *  kereta naik-turun, Sinterklas melambai, tali kekang
     *  melengkung, lonceng berkelip, dan JEJAK SALJU
     *  kepulan putih + percik di belakang kereta yang
     *  tertiup angin lalu memudar. Bentang ~34% lebar,
     *  utuh tidak terpotong (margin dari tepi sprite).
     *  Siklus sama: sesekali malam Natal, simulasi 90 dtk. */
    private void drawSanta383(Canvas c,int w,int h,long nowMs,boolean sim){
        double prog=LiveLogic.santaProgress(nowMs/1000.0,sim);
        if(prog<0)return;
        float s=w/540f;
        float cx=(float)(-0.22+1.44*prog)*w;
        float cy=h*(0.30f-0.07f*(float)Math.sin(Math.PI*prog));
        float bob=(float)Math.sin(nowMs/560.0)*3.2f*s;
        float tilt=(float)Math.sin(nowMs/900.0)*1.4f;
        // jejak salju di belakang kereta: kepulan putih
        // membesar + turun + tertiup angin, memudar hilang
        java.util.Random r=new java.util.Random(25);
        for(int i=0;i<46;i++){
            float back=r.nextFloat();
            float tx=cx-86*s-back*230*s
                +windEast()*windFactor()*back*44*s;
            float ty=cy+bob+16*s+(r.nextFloat()*2-1)
                *(5+20*back)*s+back*back*22*s
                +(float)Math.sin(nowMs/700.0+i)*2*s;
            float fade=(1-back)*(1-back);
            int a=(int)(165*fade);
            if(a<=3)continue;
            float rr=(2.2f+5.5f*r.nextFloat())*s*(0.6f+back);
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFF4F9FC,a));
            tmpRect.set(tx-rr,ty-rr*0.62f,tx+rr,ty+rr*0.62f);
            c.drawOval(tmpRect,p);
            if(i%4==0){ // percik salju bintang kecil
                line383(c,tx-rr,ty-rr*0.5f,tx+rr,ty-rr*0.5f,
                    0xFFFFFFFF,(int)(a*0.9f),1.1f*s);
                line383(c,tx,ty-rr*1.1f,tx,ty+rr*0.1f,
                    0xFFFFFFFF,(int)(a*0.9f),1.1f*s);
            }
        }
        // kilau emas tipis mengikuti jejak
        for(int i=0;i<26;i++){
            float back=r.nextFloat();
            float tx=cx-80*s-back*190*s
                +windEast()*windFactor()*back*36*s;
            float ty=cy+bob+10*s+(r.nextFloat()*2-1)*13*s
                +back*back*14*s;
            int a=(int)(150*(1-back)*(1-back));
            if(a>3)glow383(c,tx,ty,5*s,0xFFFFE9B0,a/3);
        }
        c.save(); c.translate(cx,cy+bob); c.rotate(tilt);
        // tali kekang kereta -> rusa terdekat (melengkung)
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(1f,1.6f*s));
        p.setColor(alpha(0xFF8A5A34,235));
        lowerPath413.reset();
        lowerPath413.moveTo(-34*s,-6*s);
        lowerPath413.quadTo(6*s,2*s,44*s,-10*s);
        c.drawPath(lowerPath413,p);
        p.setStyle(Paint.Style.FILL);
        // 3 rusa berderap: kaki fase beda, badan bob beda
        for(int d=0;d<3;d++){
            float dx=(62+d*52)*s;
            float dy=(float)Math.sin(nowMs/560.0+d*1.15)*2.6f*s
                -d*1.5f*s;
            float ph=(float)(nowMs/300.0+d*1.9);
            int body=d==2?0xFF9A6A42:0xFF8A5C38;
            int dark=0xFF6E4526;
            // kaki belakang + depan berderap (2 lapis)
            for(int leg=0;leg<4;leg++){
                float lx=dx+(leg<2?-13:13)*s;
                float lp=ph+(leg%2)*2.4f+(leg<2?0.9f:0f);
                float swing=(float)Math.sin(lp)*11*s;
                float lift=Math.max(0f,(float)Math.cos(lp))*6*s;
                float kx=lx+swing*0.55f, ky=dy+13*s-lift;
                float fx2=lx+swing, fy2=dy+24*s-lift*1.5f;
                line383(c,lx,dy+4*s,kx,ky,leg%2==0?dark:body,
                    255,3.4f*s);
                line383(c,kx,ky,fx2,fy2,leg%2==0?dark:body,
                    255,2.7f*s);
            }
            // ekor kecil berkibar
            float tw=(float)Math.sin(nowMs/380.0+d*2.0)*3*s;
            poly383(c,new float[]{dx-20*s,dy-4*s,dx-29*s,
                dy+1*s+tw,dx-20*s,dy+5*s},dark,255);
            // badan membulat + perut terang
            tmpRect.set(dx-21*s,dy-11*s,dx+21*s,dy+10*s);
            p.setColor(alpha(body,255)); c.drawOval(tmpRect,p);
            tmpRect.set(dx-14*s,dy-2*s,dx+16*s,dy+9*s);
            p.setColor(alpha(0xFFC49A6C,255)); c.drawOval(tmpRect,p);
            // leher + kepala mengangguk ikut derap
            float nod=(float)Math.sin(ph+0.6f)*2.2f*s;
            poly383(c,new float[]{dx+12*s,dy-8*s,dx+27*s,
                dy-20*s+nod,dx+33*s,dy-15*s+nod,dx+20*s,dy+2*s},
                body,255);
            tmpRect.set(dx+24*s,dy-24*s+nod,dx+42*s,dy-12*s+nod);
            p.setColor(alpha(body,255)); c.drawOval(tmpRect,p);
            // moncong + hidung (depan merah menyala)
            tmpRect.set(dx+36*s,dy-20*s+nod,dx+46*s,dy-13*s+nod);
            p.setColor(alpha(0xFFC49A6C,255)); c.drawOval(tmpRect,p);
            if(d==2)glow383(c,dx+46*s,dy-16*s+nod,9*s,
                0xFFFF5A4E,90);
            p.setColor(alpha(d==2?0xFFE83A30:0xFF4A2E1A,255));
            c.drawCircle(dx+46*s,dy-16*s+nod,2.6f*s,p);
            // mata + telinga
            p.setColor(alpha(0xFF241610,255));
            c.drawCircle(dx+34*s,dy-19*s+nod,1.7f*s,p);
            poly383(c,new float[]{dx+25*s,dy-22*s+nod,dx+21*s,
                dy-28*s+nod,dx+29*s,dy-25*s+nod},dark,255);
            // tanduk bercabang
            for(int a2=0;a2<2;a2++){
                float ax=dx+(27+a2*5)*s, ay=dy-23*s+nod;
                float lean=(a2==0?-7:3)*s;
                line383(c,ax,ay,ax+lean,ay-15*s,dark,255,2.2f*s);
                line383(c,ax+lean*0.5f,ay-7*s,ax+lean-6*s,
                    ay-12*s,dark,255,1.8f*s);
                line383(c,ax+lean*0.8f,ay-11*s,ax+lean+5*s,
                    ay-17*s,dark,255,1.8f*s);
            }
            // kalung lonceng berkelip
            float bell=0.6f+0.4f*(float)Math.sin(
                nowMs/340.0+d*2.2);
            glow383(c,dx+22*s,dy-6*s+nod*0.5f,7*s,0xFFFFD678,
                (int)(70*bell));
            p.setColor(alpha(0xFFFFD678,255));
            c.drawCircle(dx+22*s,dy-6*s+nod*0.5f,2.8f*s,p);
            // tali antar rusa
            if(d<2)line383(c,dx+20*s,dy-4*s,dx+34*s,
                dy-5*s,0xFF8A5A34,220,1.5f*s);
        }
        // kereta: badan merah melengkung + runner emas
        lowerPath413.reset();
        lowerPath413.moveTo(-88*s,2*s);
        lowerPath413.quadTo(-92*s,-16*s,-78*s,-18*s);
        lowerPath413.lineTo(-30*s,-14*s);
        lowerPath413.quadTo(-22*s,-4*s,-30*s,8*s);
        lowerPath413.quadTo(-58*s,16*s,-88*s,2*s);
        lowerPath413.close();
        p.setColor(alpha(0xFFC62C3E,255));
        c.drawPath(lowerPath413,p);
        lowerPath413.reset();
        lowerPath413.moveTo(-88*s,-2*s);
        lowerPath413.quadTo(-58*s,8*s,-30*s,2*s);
        lowerPath413.lineTo(-30*s,8*s);
        lowerPath413.quadTo(-58*s,16*s,-88*s,2*s);
        lowerPath413.close();
        p.setColor(alpha(0xFF9E1F30,255));
        c.drawPath(lowerPath413,p);
        // bibir kereta emas + runner melengkung utuh
        line383(c,-86*s,-17*s,-32*s,-13*s,0xFFF2B740,255,3*s);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1f,2.6f*s));
        p.setColor(alpha(0xFFF2B740,255));
        lowerPath413.reset();
        lowerPath413.moveTo(-96*s,20*s);
        lowerPath413.quadTo(-60*s,26*s,-24*s,20*s);
        lowerPath413.quadTo(-14*s,18*s,-12*s,10*s);
        c.drawPath(lowerPath413,p);
        p.setStyle(Paint.Style.FILL);
        line383(c,-76*s,10*s,-76*s,21*s,0xFFF2B740,255,2.4f*s);
        line383(c,-40*s,12*s,-40*s,22*s,0xFFF2B740,255,2.4f*s);
        // karung kado di belakang Sinterklas
        tmpRect.set(-90*s,-34*s,-62*s,-12*s);
        p.setColor(alpha(0xFF2E7D5B,255)); c.drawOval(tmpRect,p);
        p.setColor(alpha(0xFFFFD678,255));
        c.drawRect(-84*s,-40*s,-70*s,-28*s,p);
        line383(c,-77*s,-40*s,-77*s,-28*s,0xFFC62C3E,255,2.2f*s);
        p.setColor(alpha(0xFF8CDCFF,255));
        c.drawRect(-68*s,-38*s,-57*s,-28*s,p);
        // Sinterklas: badan, janggut, wajah, topi, lambaian
        tmpRect.set(-66*s,-30*s,-36*s,-4*s);
        p.setColor(alpha(0xFFD63A3A,255)); c.drawOval(tmpRect,p);
        p.setColor(alpha(0xFFFFFFFF,255));
        c.drawRect(-53*s,-30*s,-48*s,-6*s,p); // kancing putih
        p.setColor(alpha(0xFF2B2B2B,255));
        c.drawRect(-64*s,-14*s,-38*s,-9*s,p); // sabuk
        p.setColor(alpha(0xFFF2B740,255));
        c.drawRect(-54*s,-14*s,-47*s,-9*s,p); // gesper
        float wave=(float)Math.sin(nowMs/420.0)*7*s;
        line383(c,-40*s,-24*s,-26*s,-34*s+wave,0xFFD63A3A,
            255,6*s); // lengan melambai
        p.setColor(alpha(0xFFF2C49B,255));
        c.drawCircle(-25*s,-35*s+wave,4.2f*s,p); // tangan
        line383(c,-62*s,-22*s,-44*s,-12*s,0xFFD63A3A,255,6*s);
        // janggut putih membulat + wajah
        tmpRect.set(-64*s,-46*s,-38*s,-20*s);
        p.setColor(alpha(0xFFFFFFFF,255)); c.drawOval(tmpRect,p);
        tmpRect.set(-60*s,-50*s,-42*s,-34*s);
        p.setColor(alpha(0xFFF2C49B,255)); c.drawOval(tmpRect,p);
        p.setColor(alpha(0xFF241610,255));
        c.drawCircle(-48*s,-43*s,1.6f*s,p); // mata
        p.setColor(alpha(0xFFF29A8A,220));
        c.drawCircle(-44*s,-39*s,2.6f*s,p); // pipi
        // topi merah melengkung + pompom bergoyang
        float pom=(float)Math.sin(nowMs/520.0)*2.5f*s;
        poly383(c,new float[]{-62*s,-48*s,-40*s,-48*s,
            -34*s,-60*s+pom,-48*s,-58*s,-60*s,-54*s},
            0xFFD63A3A,255);
        p.setColor(alpha(0xFFFFFFFF,255));
        c.drawRect(-63*s,-50*s,-39*s,-45*s,p);
        c.drawCircle(-33*s,-60*s+pom,4.5f*s,p);
        c.restore();
    }
    /** Kembang api malam tahun baru: roket naik dari tepi danau,
     *  ledakan partikel jatuh gravitasi + ekor memudar, asap helai
     *  tertiup angin, pantulan warna di danau. Intensitas 0..1
     *  dari jam (23.00 pertama -> 23.59 puncak sebelum jam 12). */
    /** Satu cangkang hanabi ESTETIK (v3.8.6, koreksi Wahyu:
     *  jangan begitu, dibuat estetik): peony bola bersih
     *  jari-jari hampir seragam seperti hanabi asli, jejak
     *  garis HALUS bergradasi (ekor tipis memudar, ujung
     *  terang kecil sewarna — bukan titik putih besar),
     *  menjuntai gravitasi lembut, tertiup angin halus,
     *  glow sangat tipis, berkelip halus saat tua. Lapisan
     *  dalam lebih kecil + pucat memberi kedalaman bola. */
    private void hanabiShell386(Canvas c,int w,float cx,float cy,
            float R,double age,int[] cols,int n,int seed,
            float wf,double droop,double trail){
        if(age<=0||age>=1.08)return;
        // glow tipis saja, tidak membuncit
        glow383(c,cx,cy,(float)(R*(0.45-age*0.12)),cols[0],
            (int)(48*(1-age*0.55)));
        java.util.Random r=new java.util.Random(seed);
        double fade=Math.min(1.0,age*6.0)      // muncul halus
            *(age>0.72?Math.max(0.0,1.0-(age-0.72)/0.36):1.0);
        for(int layer=0;layer<2;layer++){
            double lr=layer==0?1.0:0.60;      // bola luar + dalam
            int ln=layer==0?n:Math.max(18,n/2);
            double lfade=layer==0?1.0:0.55;
            for(int i=0;i<ln;i++){
                double ang=2*Math.PI*i/ln
                    +(layer==0?0:Math.PI/ln)
                    +(r.nextDouble()-0.5)*0.035;
                // jari-jari seragam (bola bersih); sebagian
                // partikel lebih lambat mengisi bagian dalam
                // bola supaya tengahnya tidak berlubang donat
                double spd=R*lr*(0.96+r.nextDouble()*0.07);
                double fillA=1.0;
                if(layer==0&&r.nextDouble()<0.52){
                    spd*=0.12+0.74*r.nextDouble(); fillA=0.72;
                }
                int col=cols[(i+layer)%cols.length];
                // jejak: segmen mengikuti lintasan lama->kini,
                // alpha + ketebalan naik ke ujung (gradasi)
                int seg=5;
                double tEnd=age, tBeg=Math.max(0,age-trail);
                float px0=0,py0=0;
                for(int k=0;k<=seg;k++){
                    double t=tBeg+(tEnd-tBeg)*k/seg;
                    double d=spd*(0.16+0.92*t);
                    float px=cx+(float)(Math.cos(ang)*d)
                        +windEast()*wf*w*0.035f*(float)(t*t);
                    float py=cy+(float)(Math.sin(ang)*d)
                        +(float)(R*droop*t*t);
                    if(k>0){
                        double fk=(double)k/seg;
                        int a=(int)(185*fade*lfade*fillA
                            *(0.22+0.78*fk*fk));
                        if(a>3)line383(c,px0,py0,px,py,col,a,
                            Math.max(0.7f,w*0.0027f
                                *(float)(0.45+0.55*fk)
                                *(float)(1-age*0.25)));
                    }
                    px0=px; py0=py;
                }
                // ujung terang kecil SEWARNA + berkelip saat tua
                double tw=age>0.6
                    ?0.72+0.28*Math.sin(age*46+i*2.7):1.0;
                int ta=(int)(205*fade*lfade*fillA*tw);
                if(ta>3){
                    p.setColor(alpha(col,ta));
                    c.drawCircle(px0,py0,
                        Math.max(0.8f,w*0.0026f*(float)(1-age*0.3)),p);
                }
            }
        }
    }
    private void drawFireworks383(Canvas c,int w,int h,long nowMs,double inten){
        if(inten<=0.01)return;
        // v3.8.4 hanabi BESAR jam 00.00: satu ledakan raksasa di
        // tengah langit, dua cincin + willow emas menjuntai lama,
        // di atas ledakan biasa. Hanya saat intensitas puncak.
        if(inten>0.92){
            // v3.8.5 hanabi BESAR jam 00.00 seperti referensi
            // Wahyu, v3.8.6 dibuat ESTETIK: peony MERAH besar
            // bola bersih berjejak halus menjuntai di kiri-atas,
            // senrin kecil hijau/biru rapi di bagian bawahnya,
            // willow EMAS lembut di bawah, ledakan pastel kecil
            // di kanan. Ruang antar-ledakan lega, tidak menumpuk
            // berantakan, warna tidak norak.
            float wf0=windFactor();
            double cyc0=6500.0;
            // urutan tahun baru: fase raksasa dikunci ke
            // sesudah ucapan drone (roket meluncur lalu
            // meledak), bukan siklus bebas
            double u0=grandU421>=0?grandU421
                :((nowMs)%(long)cyc0)/cyc0;
            float cx0=(grandU421>=0?w*0.79f:w*0.42f)+windEast()*wf0*w*0.012f, cy0=grandU421>=0?h*0.40f:h*0.185f; // v4.0.25 di luar tulisan drone
            if(u0<0.14){ // roket besar naik ke peony merah
                float t=(float)(u0/0.14);
                float ry=h*0.958f+(cy0-h*0.958f)*t;
                for(int i=0;i<26;i++){
                    float tt=i/26f;
                    p.setColor(alpha(0xFFFFD682,(int)(240*(1-tt))));
                    c.drawCircle(cx0-windEast()*wf0*w*0.014f*tt*tt,
                        ry+(h*0.958f-ry)*tt*0.55f,
                        Math.max(1.2f,w*0.005f*(1-tt*0.6f)),p);
                }
                glow383(c,cx0,ry,w*0.05f,0xFFFFF3D0,160);
                p.setColor(alpha(0xFFFFFAE6,255));
                c.drawCircle(cx0,ry,Math.max(2f,w*0.0075f),p);
            }else{
                double age=(u0-0.14)/0.86;
                // peony merah besar bola bersih
                hanabiShell386(c,w,cx0,cy0,w*0.315f,age,
                    new int[]{0xFFFF3355,0xFFFF3355,0xFFFF5C6E,
                              0xFFE8112D,0xFFFF7A8F},140,777,
                    wf0,0.5,0.55);
                // senrin: ledakan kecil hijau/biru di dalam
                // peony merah bagian bawah, seperti referensi
                float[][] sen={{-0.115f,0.055f},{-0.038f,0.082f},
                    {0.045f,0.062f},{0.115f,0.095f},{-0.075f,0.125f},
                    {0.07f,0.135f}};
                int[] senCols={0xFF57E6A9,0xFF6FB7FF,0xFF57E6A9,
                               0xFFFF8FA3,0xFF57E6A9,0xFF6FB7FF};
                for(int i=0;i<sen.length;i++){
                    double sa=Math.max(0,Math.min(1,age*1.15-0.10));
                    if(sa<=0)continue;
                    hanabiShell386(c,w,cx0+w*sen[i][0],
                        cy0+h*sen[i][1],w*0.048f,sa,
                        new int[]{senCols[i],senCols[i]},30,
                        900+i*37,wf0,0.35,0.4);
                }
                // willow emas besar di bawah peony merah
                double ga=Math.max(0,Math.min(1,age*1.25-0.12));
                if(ga>0)hanabiShell386(c,w,grandU421>=0?w*0.74f:w*0.44f,grandU421>=0?h*0.56f:h*0.44f,
                    w*0.225f,ga,new int[]{0xFFFFC97A,0xFFFFE3A3,
                    0xFFFFC97A,0xFFF5B85C},120,555,wf0,0.8,0.5);
                // ledakan warna-warni kanan + kolom peluncuran
                double ra=Math.max(0,Math.min(1,age*1.15-0.30));
                if(ra>0){
                    float rx=w*0.70f, ry2=h*0.50f;
                    // kolom cahaya peluncuran di bawahnya
                    for(int i=0;i<18;i++){
                        float tt=i/18f;
                        float yy=ry2+h*0.10f+tt*h*0.16f;
                        p.setColor(alpha(0xFFFFF3D0,
                            (int)(200*(1-tt)*(1-ra*0.5))));
                        c.drawCircle(rx+(i%3-1)*w*0.004f,yy,
                            Math.max(1.2f,w*0.006f*(1-tt*0.5f)),p);
                    }
                    glow383(c,rx,ry2+h*0.11f,w*0.06f,0xFFFFE9B0,130);
                    hanabiShell386(c,w,rx,ry2,w*0.14f,ra,
                        new int[]{0xFFFF7A8F,0xFF7FE6B8,0xFFFFD68A,
                                  0xFF8FC7FF,0xFFFFB3D9},88,333,
                        wf0,0.75,0.42);
                }
            }
        }
        int bursts=1+(int)Math.round(inten*3); // 1..4 ledakan bergantian
        int[] cols={0xFFFFC454,0xFFFF5C5C,0xFF6EB4FF,0xFFFF96C8,
                    0xFF8CFFBE,0xFFBE96FF};
        float wf=windFactor();
        for(int b=0;b<bursts;b++){
            double cyc=3400.0+b*700;
            double u=((nowMs+b*1370)%(long)cyc)/cyc; // 0..1 siklus ledakan
            float cx=w*(0.24f+0.19f*b)+windEast()*wf*w*0.02f;
            float cy=h*(0.15f+0.045f*(b%3));
            int col=cols[(b+(int)(nowMs/9000))%cols.length];
            if(u<0.22){ // roket naik dari tepi danau
                float t=(float)(u/0.22);
                float rx=cx+windEast()*wf*w*0.03f*t*t;
                float ry=h*0.958f+(cy-h*0.958f)*t;
                for(int i=0;i<16;i++){
                    float tt=i/16f;
                    float tx=rx-windEast()*wf*w*0.012f*tt*tt;
                    float ty=ry+(h*0.958f-ry)*tt*0.55f;
                    p.setColor(alpha(0xFFFFD682,(int)(220*(1-tt))));
                    c.drawCircle(tx,ty,Math.max(1f,w*0.0035f*(1-tt*0.7f)),p);
                }
                glow383(c,rx,ry,w*0.03f,0xFFFFF3D0,120);
                p.setColor(alpha(0xFFFFFAE6,255));
                c.drawCircle(rx,ry,Math.max(1.6f,w*0.005f),p);
                continue;
            }
            double age=(u-0.22)/0.78; // 0 baru meledak, 1 tua
            float R=w*(0.125f+0.045f*(float)inten);
            int[] pal={col,col,0xFFFFE9C9};
            hanabiShell386(c,w,cx,cy,R,age,pal,68,
                100+b*17+(int)(nowMs/(long)cyc)*31,wf,0.8,0.42);
            // asap helai patah-patah tertiup angin (bukan oval)
            if(age>0.35){
                for(int row=0;row<3;row++){
                    float yy=cy+(row-1)*h*0.012f-(float)age*h*0.01f;
                    float xx=cx-w*0.09f+windEast()*(wf*w*0.06f*(float)age
                        +row*w*0.015f);
                    for(int seg=0;seg<4;seg++){
                        float len=w*(0.03f+0.02f*((seg+row)%3));
                        line383(c,xx,yy,xx+len,yy,0xFFD2DAE8,
                            (int)(30*(1-age)),w*0.008f);
                        xx+=len+w*0.018f;
                    }
                }
            }
            // pantulan warna di danau: riak pendek sewarna
            java.util.Random rr2=new java.util.Random(200+b);
            for(int i=0;i<14;i++){
                float rx=cx+(float)(rr2.nextGaussian()*R*0.55);
                float ry=h*(0.966f+rr2.nextFloat()*0.026f);
                float ln=w*(0.018f+rr2.nextFloat()*0.045f)
                    *(float)(1-age*0.4);
                float wob2=(float)Math.sin(nowMs/1400.0+i*2.3+b)
                    *w*0.005f*(0.5f+wf);
                float seg2=ln*(0.35f+0.30f*(float)Math.abs(
                    Math.sin(i*2.9+nowMs/1500.0)));
                line383(c,rx+wob2-seg2/2,ry,rx+wob2+seg2/2,ry,col,
                    (int)(66*(1-age*0.6)
                        *(0.5f+0.5f*Math.abs(Math.sin(i*1.7+b)))),
                    Math.max(1f,w*0.0028f));
            }
        }
    }

    /** v3.8.5 Chuseok: dua tupai jantan (lebih besar, cokelat
     *  kemerahan) + betina (lebih kecil, abu kecokelatan) di
     *  ranting magpie, KEDUANYA membawa kenari. Keluar interval
     *  3 jam (tampil 10 menit, fade halus; simulasi selalu
     *  tampil) dan selama tampil magpie disembunyikan supaya
     *  tidak bertabrakan. Tupai BERJALAN bolak-balik pelan di
     *  sepanjang ranting (kaki melangkah, badan mengikuti
     *  garis ranting + goyang ranting yang sama), bukan
     *  terbang/melayang. Buah ek sesekali lepas dari ranting
     *  dan jatuh LURUS ke bawah dipercepat gravitasi. */
    private void drawSquirrels383(Canvas c,int w,int h,long nowMs,
            float nightF){
        double fade=LiveLogic.squirrelFade(nowMs/1000.0,
            simHoliday!=null);
        if(fade<=0.01)return;
        float dim=(1f-0.45f*nightF)*(float)fade;
        float sway=branchSwayDeg(nowMs);
        double tSec=nowMs/1000.0;
        // jalan di ranting: jantan kiri, betina kanan, keduanya
        // berjalan mendekat lalu menjauh lagi di rantingnya;
        // y mengikuti kemiringan ranting (makin kanan makin
        // tinggi), arah hadap mengikuti arah jalan.
        double walkM=LiveLogic.squirrelWalk(tSec,0);
        double walkF=LiveLogic.squirrelWalk(tSec,Math.PI);
        float mx=w*(0.150f+0.030f*(float)walkM);
        float fx=w*(0.320f+0.026f*(float)walkF);
        // v4.0.29 kaki di kurva dahan hinggap baru
        // (0,045/0,040)-(0,235/0,118)-(0,47/0,122)
        float um=Math.max(0f,Math.min(1f,(mx/w-0.045f)/0.425f));
        float uf=Math.max(0f,Math.min(1f,(fx/w-0.045f)/0.425f));
        float my=h*(quad428(0.040f,0.118f,0.122f,um)-0.004f);
        float fy=h*(quad428(0.040f,0.118f,0.122f,uf)-0.004f);
        float dirM=Math.cos(tSec*Math.PI*2.0/48.0)>=0?1f:-1f;
        float dirF=Math.cos(tSec*Math.PI*2.0/48.0+Math.PI)>=0?1f:-1f;
        drawSquirrel383(c,mx,my,w*0.054f,dirM,nowMs,0,dim,sway);
        drawSquirrel383(c,fx,fy,w*0.046f,dirF,nowMs,1,dim,sway);
        // buah ek jatuh lurus ke bawah dari ranting dekat
        // jantan: x tetap (geser angin sangat kecil), y
        // dipercepat gravitasi, berputar pelan, memudar di
        // dekat tanah hutan. Bukan terbang menyamping.
        double fall=LiveLogic.acornFall(tSec);
        if(fall>=0){
            float s=w*0.030f;
            float ax=w*0.205f+windEast()*windFactor()*w*0.012f
                *(float)fall;
            float ay=h*0.088f+(float)fall*h*0.82f;
            int a=(int)(255*dim*(fall>0.92?(1-fall)/0.08:1));
            if(a>3){
                c.save(); c.translate(ax,ay);
                c.rotate((float)(fall*160.0));
                tmpRect.set(-s*0.42f,-s*0.10f,s*0.42f,s*0.85f);
                p.setColor(alpha(0xFFB07A3E,a)); c.drawOval(tmpRect,p);
                tmpRect.set(-s*0.48f,-s*0.42f,s*0.48f,s*0.08f);
                p.setColor(alpha(0xFF6E4A26,a)); c.drawOval(tmpRect,p);
                line383(c,0,-s*0.42f,s*0.18f,-s*0.72f,
                    0xFF4E3418,a,Math.max(1f,s*0.10f));
                c.restore();
            }
        }
    }
    private void drawSquirrel383(Canvas c,float x,float y,float s,
            float dir,long nowMs,int kind,float dim,float sway){
        // kind 0 = jantan, 1 = betina; keduanya bawa kenari.
        // s = tinggi badan. Bob kecil mengikuti langkah jalan
        // di ranting (badan tetap menempel ranting).
        double bob=Math.abs(Math.sin(nowMs/300.0+kind*2.4))*0.035;
        double chew=Math.max(0,Math.sin(nowMs/260.0+kind*3.1))*0.5
            *(Math.sin(nowMs/7000.0+kind)>0?1:0); // kunyah berkala
        c.save(); c.translate(x,y+(float)(bob*s)); c.rotate(sway);
        c.scale(dir,1f);
        p.setStyle(Paint.Style.FILL);
        int fur=alpha(kind==0?0xFF9A5B33:0xFF7E6A58,(int)(250*dim));
        int furD=alpha(kind==0?0xFF7A4525:0xFF62503F,(int)(250*dim));
        int belly=alpha(0xFFF3E4CC,(int)(250*dim));
        // ekor besar melengkung ke atas di belakang punggung
        Path tail=new Path();
        tail.moveTo(-s*0.28f,s*0.06f);
        tail.quadTo(-s*0.95f,-s*0.25f,-s*0.78f,-s*1.02f);
        tail.quadTo(-s*0.70f,-s*1.30f,-s*0.38f,-s*1.22f);
        tail.quadTo(-s*0.12f,-s*0.78f,-s*0.05f,-s*0.30f);
        tail.quadTo(-s*0.02f,s*0.02f,-s*0.28f,s*0.06f);
        tail.close(); p.setColor(furD); c.drawPath(tail,p);
        // garis bulu ekor terang
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(1f,s*0.055f));
        p.setColor(alpha(0xFFC89A68,(int)(190*dim)));
        Path tf=new Path();
        tf.moveTo(-s*0.30f,-s*0.05f);
        tf.quadTo(-s*0.72f,-s*0.45f,-s*0.58f,-s*1.05f);
        c.drawPath(tf,p);
        p.setStyle(Paint.Style.FILL);
        // paha belakang + kaki belakang di ranting
        tmpRect.set(-s*0.42f,-s*0.30f,s*0.05f,s*0.10f);
        p.setColor(fur); c.drawOval(tmpRect,p);
        // kaki belakang melangkah bergantian di ranting saat
        // berjalan (satu terangkat, satu menapak), badan tidak
        // melayang/terbang.
        double step=Math.sin(nowMs/300.0+kind*2.4);
        float liftA=(float)Math.max(0,step)*s*0.07f;
        float liftB=(float)Math.max(0,-step)*s*0.07f;
        tmpRect.set(-s*0.10f,s*0.02f-liftA,s*0.24f,s*0.13f-liftA);
        p.setColor(furD); c.drawOval(tmpRect,p);
        tmpRect.set(s*0.02f,s*0.04f-liftB,s*0.36f,s*0.15f-liftB);
        p.setColor(fur); c.drawOval(tmpRect,p);
        // badan duduk tegak meruncing ke bahu
        Path body=new Path();
        body.moveTo(-s*0.34f,s*0.08f);
        body.quadTo(-s*0.40f,-s*0.55f,-s*0.10f,-s*0.88f);
        body.quadTo(s*0.10f,-s*1.02f,s*0.26f,-s*0.86f);
        body.quadTo(s*0.36f,-s*0.45f,s*0.30f,s*0.08f);
        body.close(); p.setColor(fur); c.drawPath(body,p);
        // perut terang
        Path bel=new Path();
        bel.moveTo(-s*0.02f,s*0.06f);
        bel.quadTo(-s*0.04f,-s*0.50f,s*0.14f,-s*0.80f);
        bel.quadTo(s*0.28f,-s*0.45f,s*0.24f,s*0.06f);
        bel.close(); p.setColor(belly); c.drawPath(bel,p);
        // kepala: pipi bulat, moncong kecil, telinga berjambul
        float hx=s*0.10f, hy=-s*1.06f+(float)(chew*s*0.03);
        p.setColor(furD);
        float earH=kind==0?0.46f:0.34f; // jambul jantan lebih panjang
        Path ear=new Path();
        ear.moveTo(hx-s*0.16f,hy-s*0.10f);
        ear.quadTo(hx-s*0.20f,hy-s*(earH-0.04f),hx-s*0.05f,hy-s*earH);
        ear.quadTo(hx+s*0.02f,hy-s*0.24f,hx+s*0.02f,hy-s*0.08f);
        ear.close(); c.drawPath(ear,p);
        p.setColor(fur);
        tmpRect.set(hx-s*0.26f,hy-s*0.28f,hx+s*0.30f,hy+s*0.24f);
        c.drawOval(tmpRect,p);
        tmpRect.set(hx+s*0.10f,hy-s*0.02f,hx+s*0.38f,hy+s*0.20f);
        p.setColor(belly); c.drawOval(tmpRect,p); // moncong
        p.setColor(alpha(0xFF2A1A12,(int)(255*dim)));
        c.drawCircle(hx+s*0.34f,hy+s*0.05f,Math.max(1f,s*0.045f),p);
        c.drawCircle(hx+s*0.08f,hy-s*0.10f,Math.max(1.1f,s*0.06f),p);
        p.setColor(alpha(0xFFFFFFFF,(int)(230*dim)));
        c.drawCircle(hx+s*0.10f,hy-s*0.12f,Math.max(0.6f,s*0.02f),p);
        // kenari di dada dipegang dua kaki depan (jantan dan
        // betina sama-sama membawa kenari, koreksi Wahyu)
        float fx=s*0.30f, fy=-s*0.58f;
        float kr=s*(kind==0?0.175f:0.155f);
        p.setColor(alpha(0xFF8A5A30,(int)(255*dim)));
        c.drawCircle(fx,fy+s*0.05f,kr,p);
        p.setColor(alpha(0xFFA8743F,(int)(200*dim)));
        c.drawCircle(fx-kr*0.35f,fy+s*0.05f-kr*0.35f,kr*0.42f,p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(0.8f,s*0.035f));
        p.setColor(alpha(0xFF5E3C1E,(int)(230*dim)));
        Path gr=new Path();
        gr.moveTo(fx,fy+s*0.05f-kr);
        gr.quadTo(fx+kr*0.32f,fy+s*0.05f,fx,fy+s*0.05f+kr);
        c.drawPath(gr,p);
        gr.reset();
        gr.moveTo(fx-kr*0.58f,fy+s*0.05f-kr*0.72f);
        gr.quadTo(fx-kr*0.26f,fy+s*0.05f,fx-kr*0.58f,fy+s*0.05f+kr*0.72f);
        c.drawPath(gr,p);
        gr.reset();
        gr.moveTo(fx+kr*0.58f,fy+s*0.05f-kr*0.72f);
        gr.quadTo(fx+kr*0.26f,fy+s*0.05f,fx+kr*0.58f,fy+s*0.05f+kr*0.72f);
        c.drawPath(gr,p);
        p.setStyle(Paint.Style.FILL);
        // kaki depan memegang buah
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(1.2f,s*0.11f));
        p.setColor(fur);
        c.drawLine(s*0.16f,-s*0.72f,fx-s*0.08f,fy+s*0.02f,p);
        c.drawLine(s*0.20f,-s*0.62f,fx+s*0.06f,fy+s*0.12f,p);
        p.setStyle(Paint.Style.FILL);
        c.restore();
    }
    private void drawPlum383(Canvas c,int w,int h,long nowMs){
        // v4.0.23 Ipchun disesuaikan (Wahyu): plum menempel
        // ranting dahan kiri atas (y<0,20) + semak plum tepi
        // danau kanan x0,80; TIDAK ada ornamen di dermaga/
        // jalan setapak. Kelopak beterbangan ikut angin tapi
        // tetap di langit atas, tidak turun ke pier.
        float s=w/540f, wf=windFactor();
        float sway=(float)Math.sin(nowMs/1800.0)*2.5f*s*(0.4f+wf)
            +windEast()*wf*3f*s;
        // ranting plum menjalar dari dahan sakura kiri atas
        float[][] twigs={{0.01f,0.030f,0.20f,0.085f},
            {0.03f,0.075f,0.26f,0.125f},{0.08f,0.020f,0.30f,0.060f},
            {0.14f,0.100f,0.33f,0.155f}};
        for(float[] t:twigs)
            line383(c,w*t[0],h*t[1],w*t[2]+sway,h*t[3],
                0xFF4A3428,235,2.6f*s);
        java.util.Random r=new java.util.Random(17);
        for(int i=0;i<52;i++){ // bunga menempel sepanjang ranting
            float[] t=twigs[i%twigs.length];
            float u=r.nextFloat();
            float x=w*(t[0]+(t[2]-t[0])*u)+sway*u
                +(r.nextFloat()*2-1)*9*s;
            float y=h*(t[1]+(t[3]-t[1])*u)
                +(r.nextFloat()*2-1)*8*s
                +(float)Math.sin(nowMs/2400.0+i)*1.2f*s;
            int col=r.nextFloat()<0.6f?0xFFFFF0F4:0xFFF8C4D4;
            for(int k=0;k<5;k++){
                double a=k*6.283/5;
                p.setColor(alpha(col,245));
                c.drawCircle(x+(float)Math.cos(a)*4*s,
                    y+(float)Math.sin(a)*4*s,3.4f*s,p);
            }
            p.setColor(alpha(0xFFF2B740,255));
            c.drawCircle(x,y,2*s,p);
        }
        // kelopak lepas beterbangan angin, zona langit atas saja
        for(int i=0;i<16;i++){
            float cyc=((nowMs/90+i*61)%100)/100f;
            float x=w*(0.06f+0.30f*cyc)+windEast()*wf*w*0.05f*cyc;
            float y=h*(0.05f+0.13f*cyc)
                +(float)Math.sin(nowMs/700.0+i*2.1)*4*s;
            p.setColor(alpha(0xFFF8C4D4,(int)(200*(1-cyc))));
            c.drawOval(new RectF(x-3.5f*s,y-2f*s,x+3.5f*s,y+2f*s),p);
        }
        // semak plum tepi danau kanan, jauh dermaga/jalan
        float bx=w*0.80f, by=h*0.944f;
        for(int k=0;k<7;k++){
            float lean=(k-3)*8*s+sway*0.6f;
            line383(c,bx,by,bx+lean,by-34*s,0xFF4A3428,255,2.8f*s);
            for(int j=0;j<4;j++){
                float u=0.45f+j*0.18f;
                float fx=bx+lean*u, fy=by-34*s*u;
                p.setColor(alpha(j%2==0?0xFFFFF0F4:0xFFF8C4D4,245));
                c.drawCircle(fx,fy,4.2f*s,p);
                p.setColor(alpha(0xFFF2B740,255));
                c.drawCircle(fx,fy,1.8f*s,p);
            }
        }
    }
    private void drawDaljip383(Canvas c,int w,int h,long nowMs,float nightF){
        // v4.0.23 dibuat ulang (koreksi Wahyu): daljip di
        // lapangan tepi danau KANAN x0,825, jauh dari pier/
        // dermaga kiri-bawah; api+asap+bara mengikuti angin.
        float s=w/540f, x=w*0.825f, y=h*0.952f;
        float wf=windFactor(), we=windEast();
        float gust=gustNoise(nowMs,3.0);
        float flick=0.88f+0.12f*(float)Math.sin(nowMs/240.0)
            +0.10f*gust;
        float lean=we*(2+20*wf)*s+gust*7*s;
        glow383(c,x+lean*0.7f,y-30*s,66*s,0xFFFFAA50,
            (int)((34+58*nightF)*flick));
        // tanah hangus + pantulan cahaya di tepi air
        p.setStyle(Paint.Style.FILL);
        p.setColor(alpha(0xFF2A1E16,190));
        c.drawOval(new RectF(x-38*s,y-4*s,x+38*s,y+7*s),p);
        p.setColor(alpha(0xFFFFAA50,(int)(36*nightF*flick)));
        c.drawOval(new RectF(x-30*s,y+5*s,x+34*s,y+10*s),p);
        // tumpukan jerami kerucut: helai miring tertiup angin
        for(int i=0;i<26;i++){
            float f=i/25f, bx=x-32*s+64*s*f;
            float sway=(float)Math.sin(nowMs/900.0+i*1.3)*1.6f*s*(0.4f+wf)
                +lean*0.16f;
            line383(c,bx,y,x+(f-0.5f)*13*s+sway,y-56*s,
                i%2==0?0xFF967042:0xFF7A5834,255,3.6f*s);
        }
        for(int i=0;i<4;i++){ // ikatan melintang
            float yy=y-i*14*s, ww=32*s*(1-i*0.20f);
            line383(c,x-ww,yy,x+ww,yy,0xFF5E4026,235,3.4f*s);
        }
        // api: 5 lidah terpisah, tiap lidah condong+menjalar
        // mengikuti arah+kecepatan angin/gust, tinggi flicker
        int[] cols={0xFFFF6A30,0xFFFF8A3C,0xFFFFAA46,0xFFFFC868,0xFFFFE08C};
        for(int k=0;k<5;k++){
            float u=(k-2)/2f;
            float fh=(58-Math.abs(k-2)*9)*s*flick
                *(0.92f+0.16f*(float)Math.sin(nowMs/300.0+k*2.1));
            float fw=(15-Math.abs(k-2)*2.2f)*s;
            float bx=x+u*17*s;
            float tipX=bx+lean*(0.75f+0.35f*(1-Math.abs(u)))
                +(float)Math.sin(nowMs/340.0+k*1.9)*4*s*(0.4f+wf);
            Path fl=new Path();
            fl.moveTo(bx-fw,y-6*s);
            fl.quadTo(bx-fw*0.85f+lean*0.3f,y-6*s-fh*0.55f,tipX,y-6*s-fh);
            fl.quadTo(bx+fw*0.85f+lean*0.45f,y-6*s-fh*0.5f,bx+fw,y-6*s);
            fl.close();
            p.setColor(alpha(cols[k],k==2?245:228));
            c.drawPath(fl,p);
        }
        // inti putih-kuning di pangkal api
        p.setColor(alpha(0xFFFFF0C0,235));
        c.drawOval(new RectF(x-11*s+lean*0.25f,y-24*s,
            x+11*s+lean*0.25f,y-4*s),p);
        // asap naik miring searah angin, membesar memudar
        for(int i=0;i<6;i++){
            float rise=((nowMs/55+i*31)%100)/100f;
            float sx=x+lean+we*wf*rise*70*s
                +(float)Math.sin(nowMs/800.0+i*2.0)*4*s;
            float sy=y-(62+rise*58)*s;
            p.setColor(alpha(0xFFB8C4CC,(int)(42*(1-rise))));
            c.drawCircle(sx,sy,(6+rise*14)*s,p);
        }
        // bara beterbangan terbawa angin
        for(int i=0;i<18;i++){
            float rise=((nowMs/26+i*53)%100)/100f;
            double ha=Math.abs(Math.sin(i*127.1)*43758.5453)%1.0;
            float sx=x+(float)(ha*2-1)*20*s+we*(0.3f+wf)*rise*64*s;
            float sy=y-(40+rise*70)*s;
            p.setColor(alpha(0xFFFFCD82,(int)(225*(1-rise))));
            c.drawCircle(sx,sy,Math.max(0.8f,1.9f*s*(1-rise*0.5f)),p);
        }
    }
    private void drawReturningBirds383(Canvas c,int w,int h,long nowMs,
                                       boolean pair){
        // Samjinnal burung kembali / Chilseok sepasang magpie:
        // terbang melintas pelan, sayap mengepak, bukan tempelan diam
        for(int i=0;i<2;i++){
            double cyc=26000.0;
            double u=((nowMs+i*4200)%(long)cyc)/cyc;
            float x=(float)(-0.08+1.16*u)*w;
            float y=h*(0.27f+i*0.06f)
                +(float)Math.sin(u*Math.PI*3+i*2)*h*0.018f;
            float s=(pair?0.052f:0.048f)*w*(1-i*0.12f);
            float flap=(float)Math.sin(nowMs/190.0+i*2.2);
            // badan magpie profil: hitam-putih ekor panjang
            poly383(c,new float[]{x-s*0.5f,y,x+s*0.42f,y-s*0.16f,
                x+s*0.62f,y,x+s*0.30f,y+s*0.20f,x-s*0.34f,y+s*0.16f},
                0xFF1C2733,255);
            poly383(c,new float[]{x-s*0.05f,y+s*0.02f,x+s*0.38f,y-s*0.08f,
                x+s*0.30f,y+s*0.18f,x+s*0.02f,y+s*0.16f},0xFFFFFFFF,255);
            // sayap mengepak
            poly383(c,new float[]{x,y-s*0.08f,
                x-s*0.16f,y-s*(0.42f+0.34f*flap),
                x+s*0.30f,y-s*0.14f},0xFF2E5F7A,255);
            // ekor panjang
            line383(c,x-s*0.46f,y+s*0.04f,x-s*1.05f,
                y+s*(0.22f+0.06f*flap),0xFF1C4A5E,255,0.10f*s);
            p.setColor(alpha(0xFF1C2733,255));
            c.drawCircle(x+s*0.52f,y-s*0.10f,0.15f*s,p);
            line383(c,x+s*0.65f,y-s*0.10f,x+s*0.82f,y-s*0.06f,
                0xFF1C2733,255,0.06f*s);
        }
    }
    private void drawForsythia383(Canvas c,int w,int h,long nowMs){
        float s=w/540f;
        float[] fx={0.08f,0.18f,0.26f,0.52f,0.64f,0.88f};
        for(int i=0;i<fx.length;i++){
            float x=w*fx[i], y=h*0.958f;
            for(int k=0;k<6;k++){
                float lean=(k-2.5f)*9*s
                    +windEast()*windFactor()*4*s
                    *(float)Math.sin(nowMs/1800.0+i+k);
                line383(c,x,y,x+lean,y-38*s,0xFF5A6E3C,255,3*s);
                float[] ts={0.45f,0.7f,0.95f};
                for(float t:ts){
                    p.setColor(alpha(0xFFFAD640,255));
                    c.drawCircle(x+lean*t,y-38*s*t,5*s,p);
                }
            }
        }
    }
    private void drawIris383(Canvas c,int w,int h,long nowMs){
        float s=w/540f;
        float[] fx={0.06f,0.14f,0.23f,0.27f,0.55f,0.66f,0.78f,0.90f};
        java.util.Random r=new java.util.Random(42);
        for(int i=0;i<fx.length;i++){
            float x=w*fx[i]+(r.nextFloat()*12-6)*s, y=h*0.962f;
            float sway=windEast()*windFactor()*3*s
                *(float)Math.sin(nowMs/1700.0+i*1.3);
            for(int k=0;k<5;k++){
                float lean=(k-2)*7*s+sway;
                line383(c,x,y,x+lean,y-(30-Math.abs(k-2)*4)*s,
                    0xFF2E8254,255,3*s);
            }
            float[][] fl={{-7,-34},{6,-40},{0,-28}};
            for(float[] f:fl){
                float bx=x+f[0]*s+sway, by=y+f[1]*s;
                int[] angs={-35,0,35};
                for(int ang:angs){
                    double a=Math.toRadians(ang-90);
                    poly383(c,new float[]{bx,by,
                        bx+(float)Math.cos(a)*13*s,
                        by+(float)Math.sin(a)*13*s,
                        bx+5*s,by+3*s},0xFF7A5CC4,245);
                }
                p.setColor(alpha(0xFFFFE9A8,255));
                c.drawCircle(bx,by,3*s,p);
            }
        }
    }
    private void drawFireflies383(Canvas c,int w,int h,long nowMs,float nightF){
        if(nightF<0.08f&&simHoliday==null)return;
        float s=w/540f;
        java.util.Random r=new java.util.Random(4);
        for(int i=0;i<30;i++){
            float bx=w*(0.05f+r.nextFloat()*0.90f);
            float by=h*(0.80f+r.nextFloat()*0.15f);
            float x=bx+(float)Math.sin(nowMs/(2100.0+i*37)+i*2.4)*14*s
                +windEast()*windFactor()*8*s;
            float y=by+(float)Math.cos(nowMs/(2600.0+i*29)+i*1.7)*8*s;
            float pulse=0.35f+0.65f*Math.max(0,
                (float)Math.sin(nowMs/900.0+i*2.9));
            float rr=(1.6f+r.nextFloat()*1.6f)*s;
            glow383(c,x,y,rr*3.2f,0xFFDCFF96,
                (int)(70*pulse*Math.max(nightF,0.35f)));
            p.setColor(alpha(0xFFF0FFB4,(int)(235*pulse)));
            c.drawCircle(x,y,rr,p);
        }
    }
    private void drawMilkyWay383(Canvas c,int w,int h,long nowMs,float nightF){
        if(nightF<0.10f&&simHoliday==null)return;
        java.util.Random r=new java.util.Random(31);
        float drift=windEast()*windFactor()*w*0.004f
            *(float)Math.sin(nowMs/9000.0);
        for(int i=0;i<340;i++){
            float t=r.nextFloat();
            float spread=(float)r.nextGaussian()*0.045f;
            float x=w*(0.08f+0.72f*t+spread)+drift;
            float y=h*(0.05f+0.40f*t-spread*0.6f);
            float tw=0.75f+0.25f*(float)Math.sin(nowMs/2400.0+i);
            int a=(int)((r.nextInt(150)+50)*Math.max(0.0,
                (1-Math.abs(spread)*6)*tw
                    *Math.max(nightF,0.4f))); // v3.9.3 cast di akhir
            if(a<=3)continue;
            p.setColor(alpha(0xFFEBF2FF,Math.min(220,a)));
            c.drawCircle(x,y,Math.max(0.7f,w*0.0022f*r.nextFloat()),p);
        }
    }
    private void drawChrysanthemum383(Canvas c,int w,int h,long nowMs){
        float s=w/540f;
        float[] fx={0.10f,0.22f,0.27f,0.58f,0.72f,0.90f};
        for(int i=0;i<fx.length;i++){
            float x=w*fx[i], y=h*0.960f;
            float sway=windEast()*windFactor()*2*s
                *(float)Math.sin(nowMs/1900.0+i);
            p.setColor(alpha(0xFF346E3E,255));
            c.drawOval(new RectF(x-20*s,y-26*s,x+20*s,y+2*s),p);
            float[][] fl={{-11,-20},{2,-27},{12,-17}};
            int[] cols={0xFFFAC440,0xFFFFF0D2,0xFFE88C3C};
            for(int j=0;j<3;j++){
                float bx=x+fl[j][0]*s+sway, by=y+fl[j][1]*s;
                for(int k=0;k<10;k++){
                    double a=k*6.283/10;
                    p.setColor(alpha(cols[j],255));
                    c.drawCircle(bx+(float)Math.cos(a)*6*s,
                        by+(float)Math.sin(a)*6*s,4*s,p);
                }
                p.setColor(alpha(0xFFC47828,255));
                c.drawCircle(bx,by,3*s,p);
            }
        }
    }
    // ===== Bendera Taegeukgi teras Namsan (v3.8.3) =====
    private Bitmap flagTexture383(){
        if(flagTex!=null)return flagTex;
        int fw=576, fh=384; // supersample: trigram/taegeuk halus
        Bitmap bm;
        try{ bm=Bitmap.createBitmap(fw,fh,Bitmap.Config.ARGB_8888); }
        catch(Throwable t){ return null; }
        int[] px=new int[fw*fh];
        double cx=fw/2.0, cy=fh/2.0, r=fh/4.0;
        double ux=0.83205, uy=0.55470, vx=-uy, vy=ux;
        for(int y=0;y<fh;y++)for(int x=0;x<fw;x++){
            double dx=x-cx, dy=y-cy;
            int col=0xFFFFFFFF;
            if(dx*dx+dy*dy<=r*r){
                double u=dx*ux+dy*uy, v=dx*vx+dy*vy;
                if((u+r/2)*(u+r/2)+v*v<=(r/2)*(r/2))col=0xFFCD2E3A;
                else if((u-r/2)*(u-r/2)+v*v<=(r/2)*(r/2))col=0xFF0047A0;
                else col=v<0?0xFFCD2E3A:0xFF0047A0;
            }
            px[y*fw+x]=col;
        }
        bm.setPixels(px,0,fw,0,0,fw,fh);
        Canvas tc=new Canvas(bm);
        Paint tp=new Paint(Paint.ANTI_ALIAS_FLAG);
        tp.setStyle(Paint.Style.STROKE); tp.setStrokeCap(Paint.Cap.BUTT);
        // trigram Geon/Gam/Ri/Gon, bar tegak lurus diagonal
        int[][] groups={{-1,-1,1,1,1},{1,-1,0,1,0},
                        {-1,1,1,0,1},{1,1,0,0,0}};
        for(int[] g:groups){
            double dist=r+fh/8.0+fh/12.0;
            double gx=cx+g[0]*ux*dist, gy=cy+g[1]*uy*dist;
            double dux=g[0]*ux, duy=g[1]*uy, bvx=-duy, bvy=dux;
            double barLen=fh/4.0, thick=fh/24.0;
            tp.setColor(0xFF14161A); tp.setStrokeWidth((float)thick);
            for(int i=0;i<3;i++){
                double off=(i-1)*(thick+fh/48.0);
                double bx=gx+dux*off, by=gy+duy*off;
                if(g[2+i]==1){
                    tc.drawLine((float)(bx+bvx*-barLen/2),
                        (float)(by+bvy*-barLen/2),
                        (float)(bx+bvx*barLen/2),
                        (float)(by+bvy*barLen/2),tp);
                }else{
                    tc.drawLine((float)(bx+bvx*-barLen/2),
                        (float)(by+bvy*-barLen/2),
                        (float)(bx+bvx*-fh/96.0),
                        (float)(by+bvy*-fh/96.0),tp);
                    tc.drawLine((float)(bx+bvx*fh/96.0),
                        (float)(by+bvy*fh/96.0),
                        (float)(bx+bvx*barLen/2),
                        (float)(by+bvy*barLen/2),tp);
                }
            }
        }
        flagTex=bm; return bm;
    }
    private void mugunghwa383(Canvas c,float fx,float fy,float s,
                              int w,int h,long nowMs){
        float x=w*fx, y=h*fy;
        float u=s*(w/540f);
        poly383(c,new float[]{x-13*u,y,x+13*u,y,x+10*u,y+13*u,
            x-10*u,y+13*u},0xFF606870,255);
        p.setColor(alpha(0xFF7E868E,255));
        c.drawRect(x-14*u,y-3*u,x+14*u,y+u,p);
        p.setColor(alpha(0xFF1E603A,255));
        c.drawOval(new RectF(x-16*u,y-19*u,x+16*u,y+2*u),p);
        java.util.Random r=new java.util.Random((int)(fx*1000));
        for(int i=0;i<18;i++){
            float lx=x+(r.nextFloat()*28-14)*u;
            float ly=y-r.nextFloat()*17*u;
            p.setColor(alpha(r.nextFloat()<0.6f?0xFF2C7C48:0xFF1A5432,255));
            c.drawOval(new RectF(lx-5*u,ly-3.4f*u,lx+5*u,ly+3.4f*u),p);
        }
        float[][] fl={{-10,-12},{-2,-16},{7,-13},{-6,-6},{4,-7},{11,-5}};
        for(float[] f:fl){
            float bx=x+f[0]*u, by=y+f[1]*u
                +(float)Math.sin(nowMs/2000.0+fx*9)*0.8f*u;
            for(int k=0;k<5;k++){
                double a=k*6.283/5-1.57;
                p.setColor(alpha(0xFFF8CDDC,255));
                c.drawCircle(bx+(float)Math.cos(a)*2.7f*u,
                    by+(float)Math.sin(a)*2.7f*u,2.4f*u,p);
            }
            p.setColor(alpha(0xFFC42C52,255));
            c.drawCircle(bx,by,1.5f*u,p);
        }
    }
    /** Tiang tinggi sudut kiri teras Namsan + Taegeukgi menurut
     *  angin live. Tenang: bundel kain jatuh rapat tiang persis
     *  referensi Wahyu (lambang terlipat terklip siluet, tidak
     *  keluar kain). Sepoi terangkat, berangin berkibar mesh.
     *  Arah kibar mengikuti arah angin. Hyeonchungil setengah tiang. */
    private void drawFlagTerrace383(Canvas c,int w,int h,long nowMs,
                                    boolean half,float nightF){
        float s=w/540f;
        float px=w*0.648f, baseY=h*0.790f, topY=h*0.568f;
        // pondasi SIMETRIS persis terhadap tiang: tiga undakan
        // berpusat px, lebar kiri=kanan
        // pondasi utama diperkecil (lingkar hijau Wahyu):
        // tidak kebesaran, tidak menindih jalur/pagar bawah
        p.setColor(alpha(0xFF949CA4,255));
        c.drawRect(px-16*s,baseY+4*s,px+16*s,baseY+9*s,p);
        p.setColor(alpha(0xFFB0B8C0,255));
        c.drawRect(px-13*s,baseY-1*s,px+13*s,baseY+4*s,p);
        p.setColor(alpha(0xFF9EA6AE,255));
        c.drawRect(px-8.5f*s,baseY-8*s,px+8.5f*s,baseY-1*s,p);
        p.setColor(alpha(0xFFB8C0C8,255));
        c.drawRect(px-5*s,baseY-14*s,px+5*s,baseY-8*s,p);
        float fy=topY+(half?h*0.075f:5*s);
        float wind=(float)LiveLogic.flagWindFactor(windKmh()
            +Math.max(0,Weather.windGust(ctx)-windKmh())*0.35);
        // v4.0.14 kontras kain mengikuti cahaya: malam kain
        // tidak menyala putih sendiri. Tanpa saveLayer
        // berlapis (anti flicker): redup lewat alpha paint
        // mesh/poly383 saja, save/restore tetap berpasangan
        // di clip bundel tenang.
        flagDim383=1f-0.34f*Math.max(0f,Math.min(1f,nightF));
        float dir=windEast()>=0?1f:-1f;
        if(wind<0.02f){
            drawCalmFlag383(c,px,fy,s,dir);
        }else{
            drawWavingFlag383(c,px,fy,s,dir,wind,nowMs);
        }
        // tiang perak + halyard + finial emas di depan selongsong
        poly383(c,new float[]{px-3.2f*s,baseY-13*s,px+3.2f*s,baseY-13*s,
            px+1.6f*s,topY,px-1.6f*s,topY},0xFFE2E8EE,255);
        line383(c,px+5*s,topY+10*s,px+5*s,baseY-34*s,0xFF5A646E,170,1.2f*s);
        p.setColor(alpha(0xFF5A646E,255));
        c.drawOval(new RectF(px+2*s,baseY-40*s,px+8*s,baseY-32*s),p);
        p.setColor(alpha(0xFFF2B740,255));
        c.drawOval(new RectF(px-5*s,topY-13*s,px+5*s,topY-s),p);
        poly383(c,new float[]{px-5*s,topY-4*s,px+5*s,topY-4*s,
            px,topY+3*s},0xFFD69A2C,255);
        mugunghwa383(c,0.625f,0.784f,0.74f,w,h,nowMs);
        mugunghwa383(c,0.671f,0.784f,0.74f,w,h,nowMs); // cermin simetris px 0,648
        flagDim383=1f;
    }
    private void drawCalmFlag383(Canvas c,float px,float fy,float s,float dir){
        // koordinat bundel v7 (52x172) dipindah ke tiang: hoist di px
        float ox=px-15*s*dir, oy=fy-2*s;
        java.util.function.BiFunction<Float,Float,float[]> pt=
            (x,y)->new float[]{ox+dir*x*s,oy+y*s};
        float[][] left={{15,34},{7,66},{6,98},{13,110},{16,86},{16,52}};
        float[] lp=new float[left.length*2];
        for(int i=0;i<left.length;i++){
            float[] q=pt.apply(left[i][0],left[i][1]);
            lp[i*2]=q[0]; lp[i*2+1]=q[1];
        }
        poly383(c,lp,0xFFE2E8EE,255);
        float[][] main={{15,2},{20,26},{26,58},{32,92},{37,122},
            {34,140},{24,152},{17,138},{14,104},{13,62},{14,28}};
        float[] mp=new float[main.length*2];
        for(int i=0;i<main.length;i++){
            float[] q=pt.apply(main[i][0],main[i][1]);
            mp[i*2]=q[0]; mp[i*2+1]=q[1];
        }
        poly383(c,mp,0xFFF6F8FA,255);
        float[][] shade={{24,44},{32,92},{37,122},{34,140},{28,146},
            {25,104},{23,66}};
        float[] sp=new float[shade.length*2];
        for(int i=0;i<shade.length;i++){
            float[] q=pt.apply(shade[i][0],shade[i][1]);
            sp[i*2]=q[0]; sp[i*2+1]=q[1];
        }
        poly383(c,sp,0xFFD6DEE7,255);
        float[][] hi={{17,30},{22,58},{24,100},{22,140},{17,136},
            {15,96},{15,54}};
        float[] hp=new float[hi.length*2];
        for(int i=0;i<hi.length;i++){
            float[] q=pt.apply(hi[i][0],hi[i][1]);
            hp[i*2]=q[0]; hp[i*2+1]=q[1];
        }
        poly383(c,hp,0xFFFFFFFF,255);
        float[] a1=pt.apply(15f,74f), a2=pt.apply(37f,122f);
        line383(c,a1[0],a1[1],a2[0],a2[1],0xFF9EACBC,220,1.6f*s);
        float[] b1=pt.apply(16f,112f), b2=pt.apply(30f,142f);
        line383(c,b1[0],b1[1],b2[0],b2[1],0xFFAAB8C6,180,1.6f*s);
        // fragmen taegeuk terlipat, diklip ketat siluet bundel
        c.save();
        Path clip=new Path(); clip.moveTo(mp[0],mp[1]);
        for(int i=2;i<mp.length;i+=2)clip.lineTo(mp[i],mp[i+1]);
        clip.close(); c.clipPath(clip);
        float[] ctr=pt.apply(22f,66f);
        float r=8*s;
        p.setColor(alpha(LiveLogic.flagShade441(
            0xFFCD2E3A,flagDim383),255));
        c.drawArc(new RectF(ctr[0]-r,ctr[1]-r,ctr[0]+r,ctr[1]+r),
            180,180,true,p);
        p.setColor(alpha(0xFF0047A0,255));
        c.drawArc(new RectF(ctr[0]-r,ctr[1]-r,ctr[0]+r,ctr[1]+r),
            0,180,true,p);
        c.restore();
        float[][] fold={{26,50},{32,92},{30,96},{25,60}};
        float[] fp=new float[fold.length*2];
        for(int i=0;i<fold.length;i++){
            float[] q=pt.apply(fold[i][0],fold[i][1]);
            fp[i*2]=q[0]; fp[i*2+1]=q[1];
        }
        poly383(c,fp,0xFFDEE5ED,255);
        float[][] tri={{19,34},{20,40},{19,46},{21,104},{22,110}};
        for(float[] t:tri){
            float[] q1=pt.apply(t[0],t[1]);
            float[] q2=pt.apply(t[0]+5,t[1]+3);
            line383(c,q1[0],q1[1],q2[0],q2[1],0xFF1E2228,235,1.6f*s);
        }
        // tepi kain
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.4f*s);
        p.setColor(alpha(LiveLogic.flagShade441(
            0xFF8492A0,flagDim383),210)); c.drawPath(clip,p);
        p.setStyle(Paint.Style.FILL);
    }
    private void drawWavingFlag383(Canvas c,float px,float fy,float s,
                                   float dir,float wind,long nowMs){
        // keyframe v7: (wind, flyTop, flyBottom, pxPow, pyPow, fold, wave)
        double[][] keys={
            {0.00,27,112,21,154,0.55,1.15,1.00,0.0},
            {0.35,64,36,54,120,0.72,1.10,0.60,0.7},
            {0.70,98,9,93,88,0.92,1.05,0.32,2.0},
            {1.00,112,2,110,74,1.00,1.00,0.18,3.0}};
        double[] a=keys[0], b=keys[keys.length-1];
        for(int i=0;i<keys.length-1;i++)
            if(wind<=keys[i+1][0]){ a=keys[i]; b=keys[i+1]; break; }
        double t=b[0]>a[0]?(wind-a[0])/(b[0]-a[0]):0;
        t=t*t*(3-2*t);
        double[] k=new double[9];
        for(int i=1;i<9;i++)k[i]=a[i]+(b[i]-a[i])*t;
        float hoist=75*s;
        double phase=nowMs/(420.0-220*wind);
        int cols=32, rows=12; // mesh rapat: kibar mulus
        for(int j=0;j<=rows;j++){
            double v=j/(double)rows;
            for(int i=0;i<=cols;i++){
                double u=i/(double)cols;
                double foldX=(1-wind)*3.2*Math.sin(u*Math.PI*3.2)*u;
                double tx=4+k[1]*Math.pow(u,k[5])+foldX;
                double ty=4+k[2]*Math.pow(u,k[6])
                    +Math.sin(u*5.0-phase)*k[8]*u;
                double foldBx=(1-wind)*2.6
                    *Math.sin(u*Math.PI*3.2+0.5)*u;
                double curl=(1-wind)*5.0*Math.max(0,u-0.78)/0.22;
                double bx=4+k[3]*Math.pow(u,k[5])+foldBx-curl;
                double by=4+75+(k[4]-75)*Math.pow(u,k[6])
                    +Math.sin(u*5.0+0.6-phase)*k[8]*u;
                double belly=(1-wind)*4.0*Math.sin(Math.PI*v)
                    *Math.sin(Math.PI*u);
                double x=tx+(bx-tx)*v+belly;
                double y=ty+(by-ty)*v;
                int idx=(j*(cols+1)+i)*2;
                flagVerts[idx]=px+dir*(float)(x-4)*s;
                flagVerts[idx+1]=fy+(float)(y-4)*s;
                double fold=Math.sin(u*Math.PI*6.4+0.7-phase*0.6)*k[7];
                int shade=(int)(26*fold); // arsir lipatan lembut
                int base=255-Math.max(0,shade);
                // v4.0.41 kain OPAK: redup malam masuk warna
                // vertex, alpha mesh tetap 255 (menara
                // lattice belakang tidak tembus kain)
                flagColors[j*(cols+1)+i]=LiveLogic.flagShade441(
                    0xFF000000|(base<<16)|(base<<8)
                    |Math.min(255,base+6),flagDim383);
            }
        }
        p.setStyle(Paint.Style.FILL);
        p.setAlpha(255); // v4.0.41 opak, lihat flagShade441
        Bitmap flagBm=flagTexture383();
        if(flagBm!=null)c.drawBitmapMesh(flagBm,cols,rows,flagVerts,0,
            flagColors,0,p);
        // tepi kain atas/bawah/ujung bebas
        for(int edge=0;edge<2;edge++){
            int row=edge==0?0:rows;
            for(int i=0;i<cols;i++){
                int i1=(row*(cols+1)+i)*2, i2=i1+2;
                line383(c,flagVerts[i1],flagVerts[i1+1],
                    flagVerts[i2],flagVerts[i2+1],0xFF8492A0,110,1.0f*s);
            }
        }
        for(int j=0;j<rows;j++){
            int i1=(j*(cols+1)+cols)*2, i2=((j+1)*(cols+1)+cols)*2;
            line383(c,flagVerts[i1],flagVerts[i1+1],
                flagVerts[i2],flagVerts[i2+1],0xFF8492A0,110,1.0f*s);
        }
        // selongsong tiang
        p.setColor(alpha(0xFFE9EDF1,255));
        c.drawRect(px-1.5f*s,fy,px+1.5f*s,fy+hoist,p);
    }
    // ===== v2.7 astronomi: posisi bulan & planet terang (efemeris ringkas) =====
    private static double norm360(double v){ v%=360.0; return v<0?v+360.0:v; }
    /** Alt/az bulan (derajat), algoritme Meeus presisi rendah. */
    static double[] moonAltAz(long ms,double lat,double lon){
        double[] out=new double[2];
        moonAltAzInto(ms,lat,lon,out);
        return out;
    }
    /** v4.0.20 delegasi ke engine murni LiveLogic (satu
     *  engine renderer + tab Langit, teruji unit). */
    static void moonAltAzInto(long ms,double lat,double lon,
                              double[] out){
        LiveLogic.moonAltAzDeg(ms,lat,lon,out);
    }
    private static double[] eclipticToAltAz(long ms,double lonEcl,double latEcl,
                                           double lat,double lon){
        double[] out=new double[2];
        eclipticToAltAzInto(ms,lonEcl,latEcl,lat,lon,out);
        return out;
    }
    private static void eclipticToAltAzInto(long ms,double lonEcl,
            double latEcl,double lat,double lon,double[] out){
        double eps=Math.toRadians(23.4393);
        double lo=Math.toRadians(lonEcl), la=Math.toRadians(latEcl);
        double ra=Math.atan2(Math.sin(lo)*Math.cos(eps)-Math.tan(la)*Math.sin(eps),
                             Math.cos(lo));
        double dec=Math.asin(Math.max(-1,Math.min(1,
            Math.sin(la)*Math.cos(eps)
            +Math.cos(la)*Math.sin(eps)*Math.sin(lo))));
        double lst=Math.toRadians(LiveLogic.lstHours(ms,lon)*15.0);
        double ha=lst-ra;
        double latR=Math.toRadians(lat);
        double alt=Math.asin(Math.max(-1,Math.min(1,
            Math.sin(dec)*Math.sin(latR)
            +Math.cos(dec)*Math.cos(latR)*Math.cos(ha))));
        double az=Math.atan2(Math.sin(ha),
            Math.cos(ha)*Math.sin(latR)-Math.tan(dec)*Math.cos(latR));
        out[0]=Math.toDegrees(alt);
        out[1]=norm360(Math.toDegrees(az)+180.0);
    }
    // Elemen Keplerian JPL aproksimasi: a,e,I,L,longPeri,longNode + laju/abad
    private static final String[] PLANET_NAMES={"Venus","Mars","Jupiter","Saturnus"};
    private static final int[] PLANET_COLORS={0xFFFFF3D6,0xFFFFB08A,0xFFFFE8C4,0xFFF2E3B8};
    private static final double[][] PLANET_EL={
        {0.72333566,0.00677672,3.39467605,181.97909950,131.60246718,76.67984255,
         0.00000390,-0.00004107,-0.00078890,58517.81538729,0.00268329,-0.27769418},
        {1.52371034,0.09339410,1.84969142,-4.55343205,-23.94362959,49.55953891,
         0.00001847,0.00007882,-0.00813131,19140.30268499,0.44441088,-0.29257343},
        {5.20288700,0.04838624,1.30439695,34.39644051,14.72847983,100.47390909,
         -0.00011607,-0.00013253,-0.00183714,3034.74612775,0.21252668,0.20469106},
        {9.53667594,0.05386179,2.48599187,49.95424423,92.59887831,113.66242448,
         -0.00125060,-0.00050991,0.00193609,1222.49362201,-0.41897216,-0.28867794}};
    private static final double[] EARTH_EL={
        1.00000261,0.01671123,-0.00001531,100.46457166,102.93768193,0.0,
        0.00000562,-0.00004392,-0.01294668,35999.37244981,0.32327364,0.0};
    private static double[] helioXYZ(double[] el,double t){
        double a=el[0]+el[6]*t, e=el[1]+el[7]*t;
        double inc=Math.toRadians(el[2]+el[8]*t);
        double L=norm360(el[3]+el[9]*t);
        double peri=el[4]+el[10]*t, node=el[5]+el[11]*t;
        double argPeri=Math.toRadians(peri-node);
        double M=Math.toRadians(norm360(L-peri));
        double E=M+e*Math.sin(M);
        for(int i=0;i<6;i++)E=E-(E-e*Math.sin(E)-M)/(1-e*Math.cos(E));
        double xp=a*(Math.cos(E)-e), yp=a*Math.sqrt(1-e*e)*Math.sin(E);
        double v=Math.atan2(yp,xp), r=Math.sqrt(xp*xp+yp*yp);
        double u=v+argPeri, nodeR=Math.toRadians(node);
        double x=r*(Math.cos(nodeR)*Math.cos(u)-Math.sin(nodeR)*Math.sin(u)*Math.cos(inc));
        double y=r*(Math.sin(nodeR)*Math.cos(u)+Math.cos(nodeR)*Math.sin(u)*Math.cos(inc));
        double z=r*(Math.sin(u)*Math.sin(inc));
        return new double[]{x,y,z};
    }
    /** Planet terang yang sedang di atas cakrawala: {nama, alt, az} atau null. */
    String brightestPlanet(long ms){
        double[] earth=helioXYZ(EARTH_EL,(ms/86400000.0+2440587.5-2451545.0)/36525.0);
        String best=null; double bestAlt=2.0;
        for(int i=0;i<PLANET_EL.length;i++){
            double t=(ms/86400000.0+2440587.5-2451545.0)/36525.0;
            double[] pl=helioXYZ(PLANET_EL[i],t);
            double dx=pl[0]-earth[0], dy=pl[1]-earth[1], dz=pl[2]-earth[2];
            double lonEcl=Math.toDegrees(Math.atan2(dy,dx));
            double latEcl=Math.toDegrees(Math.atan2(dz,Math.sqrt(dx*dx+dy*dy)));
            double[] aa=eclipticToAltAz(ms,lonEcl,latEcl,frameAzLat,frameAzLon);
            if(aa[0]>bestAlt){ bestAlt=aa[0]; best=PLANET_NAMES[i]; }
        }
        return best;
    }
    private void drawPlanets(Canvas c,int w,int h,long nowMs,long effMs,float nightF){
        if(nightF<0.25f)return;
        double t=(effMs/86400000.0+2440587.5-2451545.0)/36525.0;
        double[] earth=helioXYZ(EARTH_EL,t);
        for(int i=0;i<PLANET_EL.length;i++){
            double[] pl=helioXYZ(PLANET_EL[i],t);
            double dx=pl[0]-earth[0], dy=pl[1]-earth[1], dz=pl[2]-earth[2];
            double lonEcl=Math.toDegrees(Math.atan2(dy,dx));
            double latEcl=Math.toDegrees(Math.atan2(dz,Math.sqrt(dx*dx+dy*dy)));
            double[] aa=eclipticToAltAz(effMs,lonEcl,latEcl,frameAzLat,frameAzLon);
            if(aa[0]<2.0)continue;
            float[] pp=altAzPos(aa,w,h,new float[2]);
            float x=pp[0], y=pp[1];
            float tw=0.97f+0.03f*(float)Math.sin(nowMs/9000.0+i*2.1); // v3.6.5 planet steady, hampir tidak berkelip
            int col=PLANET_COLORS[i];
            float rr=w*(i==0?0.0062f:i==2?0.0056f:0.0042f);
            float altFade=clamp01((float)(aa[0]-2.0)/9f);
            float cp425=smoothCloudPct();
            float cloudDim=cp425>=0
                ?(1f-0.65f*(cp425/100f))
                    *(1f-0.80f*LiveLogic.ramp01(cp425,65f,90f))
                :1f;
            p.setColor(alpha(col,(int)(245*nightF*tw*altFade
                *cloudDim*frameCelestial)));
            c.drawCircle(x,y,rr,p);
        }
    }
    public static String label(int code){
        if(code==0)return"Cerah"; if(code==1)return"Cerah berawan"; if(code==2)return"Berawan";
        if(code==3)return"Mendung"; if(code==45||code==48)return"Berkabut";
        if(code>=51&&code<=57)return"Gerimis"; if((code>=61&&code<=67)||(code>=80&&code<=82))return"Hujan";
        if((code>=71&&code<=77)||code==85||code==86)return"Salju"; if(code>=95)return"Badai petir";
        return"Berawan";
    }
}
