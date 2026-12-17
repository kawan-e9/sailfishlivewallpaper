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
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path();
    private final Map<String,Bitmap> cache = new LinkedHashMap<>();
    private final java.util.Set<String> missingAssets = new java.util.HashSet<>();
    // v2.4: aset 2160x4800; decode disampling mengikuti ukuran layar
    // agar bitmap tidak membengkak (2160x4800 ARGB = ~41 MB) dan tidak
    // OOM/jank di vivo, sambil tetap >= lebar layar agar tajam.
    private int targetW=1440, targetH=3200;
    private Bitmap decodeAsset(String path){
        if(missingAssets.contains(path))return null; // jangan coba ulang tiap frame
        try{
            BitmapFactory.Options bounds=new BitmapFactory.Options();
            bounds.inJustDecodeBounds=true;
            try(InputStream in=ctx.getAssets().open(path)){
                BitmapFactory.decodeStream(in,null,bounds);
            }
            int needW=Math.max(720,(int)(Math.min(targetW,1440)*0.92f));
            int needH=Math.max(1600,(int)(Math.min(targetH,3200)*0.92f));
            int sample=1;
            while(bounds.outWidth/(sample*2)>=needW
                    &&bounds.outHeight/(sample*2)>=needH)sample*=2;
            BitmapFactory.Options o=new BitmapFactory.Options();
            o.inPreferredConfig=Bitmap.Config.ARGB_8888;
            o.inSampleSize=sample;
            try(InputStream in=ctx.getAssets().open(path)){
                Bitmap b=BitmapFactory.decodeStream(in,null,o);
                if(b==null)missingAssets.add(path);
                return b;
            }
        }catch(Throwable t){ missingAssets.add(path); return null; }
    }

    // ===== v2.9.8: sprite SVG lisensi terbuka (CC0/MIT, lihat
    // assets/sprites/LICENSES.txt), animasi tetap dari renderer =====
    private final Map<String,Bitmap> sprites=new HashMap<>();
    private Bitmap sprite(String name){
        if(sprites.containsKey(name))return sprites.get(name);
        Bitmap b=null;
        try(InputStream in=ctx.getAssets().open("sprites/"+name+".png")){
            b=BitmapFactory.decodeStream(in);
        }catch(Throwable t){ b=null; }
        sprites.put(name,b); return b;
    }
    private boolean drawSprite(Canvas c,String name,float cx,float cy,float width,
                               boolean flipX,float rot,int alpha,int tint,float scaleY){
        Bitmap b=sprite(name); if(b==null)return false;
        float hgt=width*b.getHeight()/Math.max(1,b.getWidth());
        c.save(); c.translate(cx,cy); c.rotate(rot);
        c.scale(flipX?-1f:1f,scaleY);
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
            if(e.getValue()!=keep&&e.getValue()!=null&&!e.getValue().isRecycled())
                e.getValue().recycle();
        }
    }
    private double sunProg=0.5; private boolean sunIsDay=true;
    public SceneRenderer(Context c){ ctx=c.getApplicationContext(); }
    // ===== v2.0 simulasi pratinjau di aplikasi =====
    // null/-999/-1 = asli (lokasi, cuaca, fase bulan sebenarnya).
    // Wallpaper tidak memakai simulasi; hanya pratinjau MainActivity.
    private String simCountry=null; private int simCloud=-999; private double simMoon=-1;
    private int simPlane=0; // 0=radar asli, 1=simulasi melintas, 2=tidak ada
    private String simSeason=null; // simulasi musim pratinjau v2.6
    private boolean simKasagumo=false; // v3.4.3 paksa tampil kasagumo (simulasi)
    private boolean simDew=false; // v3.4.9 paksa embun pagi (simulasi), genangan dibuang
    public void setSimAfterRain(boolean v){ simDew=v; }
    private float kasagumoF=-1f; private long kasagumoAt=0, kasagumoTouchAt=0;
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
        double v=smoothWindKmh>=0?smoothWindKmh:Weather.windSpeed(ctx);
        double gust=Math.max(0,Weather.windGust(ctx)-v);
        return clamp01((v+gust*0.35)/32.0); }
    private float windEast(){
        if(smoothWindKmh>=0&&(smoothWindX!=0f||smoothWindY!=0f))
            return Math.max(-1f,Math.min(1f,smoothWindX));
        return (float)-Math.sin(Math.toRadians(Weather.windDir(ctx))); }
    /** Hembusan angin natural: jumlah sinus tak selaras, -1..1. */
    /** v3.5.8 goyang ranting Korea: SANGAT halus & lambat (maks
     *  ~0,35 derajat, periode 9-14 dtk mengikuti angin + hembusan),
     *  bukan goyang aneh seperti dulu (rotasi besar di tengah sprite
     *  lebar membuat ujung ranting berayun liar). Magpie hinggap
     *  memakai sway yang sama persis supaya ikut rantingnya. */
    private float branchSwayDeg(long nowMs){
        float wind=windFactor();
        double period=14000.0-5000.0*wind;
        double a=Math.sin(nowMs/period*Math.PI*2)
                +0.35*gustNoise(nowMs,7.0);
        return (float)(a*(0.10+0.22*wind)*windEast());
    }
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
    /** v3.4.9 ketinggian matahari sungguhan (NOAA/Meeus ringkas):
     *  deklinasi + sudut jam dari lintang/bujur/waktu UTC, derajat.
     *  Dipakai menggerakkan terang langit/bintang/lampu lebih akurat
     *  daripada sinus jam terbit-terbenam saja. */
    private double solarAltitudeDeg(long nowMs,double lat,double lon){
        double d=nowMs/86400000.0+2440587.5-2451545.0; // hari sejak J2000
        double g=Math.toRadians((357.529+0.98560028*d)%360.0);
        double q=(280.459+0.98564736*d)%360.0;
        double lambda=Math.toRadians(q+1.915*Math.sin(g)+0.020*Math.sin(2*g));
        double eps=Math.toRadians(23.439-0.00000036*d);
        double decl=Math.asin(Math.sin(eps)*Math.sin(lambda));
        double ra=Math.atan2(Math.cos(eps)*Math.sin(lambda),Math.cos(lambda));
        double gmst=(280.46061837+360.98564736629*d)%360.0;
        double ha=Math.toRadians(gmst+lon)-ra;
        double latR=Math.toRadians(lat);
        double sinAlt=Math.sin(latR)*Math.sin(decl)
            +Math.cos(latR)*Math.cos(decl)*Math.cos(ha);
        return Math.toDegrees(Math.asin(Math.max(-1,Math.min(1,sinAlt))));
    }
    private String effCountry(){ String k=simCountry!=null?simCountry:Weather.countryKey(ctx);
        return ("KR".equals(k)||"JP".equals(k))?k:"OTHER"; }
    private int effCloud(){ return simCloud!=-999?simCloud:Weather.cloudCover(ctx); }
    private double effMoonFraction(long nowMs){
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
    /** Local Sidereal Time (jam) dari waktu UTC + bujur pengguna. */
    static double lstHours(long nowMs,double lon){
        double jd=nowMs/86400000.0+2440587.5; // Julian Day
        double t=(jd-2451545.0)/36525.0;
        double gmst=280.46061837+360.98564736629*(jd-2451545.0)
            +0.000387933*t*t-t*t*t/38710000.0;
        double lst=(gmst+lon)%360.0; if(lst<0)lst+=360.0;
        return lst/15.0;
    }
    private Bitmap bmp(String name,int w){
        Bitmap b=cache.get(name); if(b!=null&&!b.isRecycled())return b;
        b=decodeAsset("ambiences/"+name);
        if(b!=null){ evict(cache,3,b); cache.put(name,b); }
        return b;
    }
    private static int alpha(int c,int a){return (Math.max(0,Math.min(255,a))<<24)|(c&0xFFFFFF);}
    private static float clamp01(double v){return (float)Math.max(0,Math.min(1,v));}
    private static float smooth(double v){v=clamp01(v);return (float)(v*v*(3-2*v));}
    /** Terbit/terbenam (jam lokal setempat) dari lintang/bujur lokasi saat ini. */
    public static double[] sunTimes(Calendar cal,double lat,double lon){
        int doy=cal.get(Calendar.DAY_OF_YEAR);
        double decl=-23.44*Math.cos(Math.toRadians(360.0/365.0*(doy+10)));
        double cosH=Math.max(-1,Math.min(1,
            -Math.tan(Math.toRadians(lat))*Math.tan(Math.toRadians(decl))));
        double half=Math.toDegrees(Math.acos(cosH))/15.0;
        double tzHours=cal.getTimeZone().getOffset(cal.getTimeInMillis())/3600000.0;
        double b=Math.toRadians(360.0/365.0*(doy-81));
        double eqMin=9.87*Math.sin(2*b)-7.53*Math.cos(b)-1.5*Math.sin(b);
        double noon=12.0-(lon-tzHours*15.0)/15.0-eqMin/60.0;
        return new double[]{noon-half,noon+half};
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
    private final Map<String,Bitmap> landscapeCache=new LinkedHashMap<>();
    private final Map<String,Bitmap> lampCache=new LinkedHashMap<>();
    private Bitmap foregroundBmp(){ return foregroundBmpFor("OTHER"); }
    /** Lanskap khas negara PENUH satu layar (aset landscapes/KEY.webp
     *  flat Sailfish v2.4 diperhalus, decode disampling ke layar);
     *  OTHER = mercusuar Sailfish scene-foreground. */
    private Bitmap foregroundBmpFor(String key){
        if(key==null||key.equals("OTHER")){
            if(foreground!=null&&!foreground.isRecycled())return foreground;
            foreground=decodeAsset("scene-foreground.webp");
            return foreground;
        }
        Bitmap b=landscapeCache.get(key);
        if(b!=null&&!b.isRecycled())return b;
        b=decodeAsset("landscapes/"+key+".webp");
        if(b==null)return foregroundBmpFor("OTHER");
        evict(landscapeCache,2,b);
        landscapeCache.put(key,b);
        return b;
    }
    /** Lapisan lampu negara (jendela/lampu jalan): siang mati (kaca pucat
     *  di aset utama), senja mulai menyala, malam menyala penuh. */
    private Bitmap lampBmpFor(String key){
        if(key==null||key.equals("OTHER"))return null;
        Bitmap b=lampCache.get(key);
        if(b!=null&&!b.isRecycled())return b;
        b=decodeAsset("landscapes/"+key+"-lamps.webp");
        if(b==null)return null;
        evict(lampCache,2,b);
        lampCache.put(key,b);
        return b;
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
    /** v3.0.0: bank awan tebal berlapis menutupi cakram matahari/bulan
     *  saat mendung — gumpalan blur abu-putih/slate yang melayang pelan
     *  mengikuti angin, tepinya pudar, tengahnya cukup pekat untuk
     *  menyembunyikan cakram di belakangnya. */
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
    private Shader skyGradient(int h,int c0,int c1,int c2,int c3,int c4){
        if(cachedSkyShader==null||cachedSkyH!=h
            ||cachedSkyCols[0]!=c0||cachedSkyCols[1]!=c1
            ||cachedSkyCols[2]!=c2||cachedSkyCols[3]!=c3
            ||cachedSkyCols[4]!=c4){
            cachedSkyH=h;
            cachedSkyCols[0]=c0; cachedSkyCols[1]=c1; cachedSkyCols[2]=c2;
            cachedSkyCols[3]=c3; cachedSkyCols[4]=c4;
            cachedSkyShader=new LinearGradient(0,0,0,h,
                new int[]{c0,c1,c2,c3,c4},
                new float[]{0f,0.24f,0.46f,0.64f,0.82f},
                Shader.TileMode.CLAMP);
        }
        return cachedSkyShader;
    }
    private ColorFilter cachedSceneTint=null;
    private int cachedTintKey=Integer.MIN_VALUE;
    private ColorFilter sceneTintCached(float t,String season,boolean cloudy){
        int key=((int)(t*500f)<<6)|(season.hashCode()&31)|(cloudy?32:0);
        if(cachedSceneTint==null||cachedTintKey!=key){
            cachedTintKey=key;
            cachedSceneTint=sceneTint(t,season,cloudy);
        }
        return cachedSceneTint;
    }
    private static ColorFilter sceneTint(float t,String season,boolean cloudy){
        float[] ts={0f,0.22f,0.45f,1f};
        float r=keyFloat(new float[]{0.30f,1.02f,1.02f,1.05f},ts,t);
        float g=keyFloat(new float[]{0.40f,0.80f,0.99f,1.02f},ts,t);
        float b=keyFloat(new float[]{0.72f,0.66f,0.98f,1.05f},ts,t);
        float sat=keyFloat(new float[]{0.96f,1.04f,1.03f,1.04f},ts,t);
        if(season.equals("winter")){sat*=0.58f;b*=1.12f;r*=0.90f;g*=0.96f;} // v3.6.3 pohon dingin tidak hijau
        else if(season.equals("autumn")){r*=1.06f;b*=0.92f;}
        else if(season.equals("spring")){g*=1.04f;}
        else if(season.equals("summer")||season.equals("dry")){r*=1.04f;sat*=1.05f;}
        if(cloudy){sat*=0.85f;r*=0.88f;g*=0.90f;b*=0.94f;}
        ColorMatrix m=new ColorMatrix(); m.setSaturation(sat);
        ColorMatrix scale=new ColorMatrix(new float[]{
            r,0,0,0,0, 0,g,0,0,0, 0,0,b,0,0, 0,0,0,1,0});
        m.postConcat(scale);
        return new ColorMatrixColorFilter(m);
    }
    /** Posisi cakram di busur langit. prog 0=terbit (baru kelihatan
     *  sedikit di balik bukit), 0.5=tertinggi, 1=tenggelam. prog di luar
     *  0..1 = di bawah cakrawala (fajar/petang), tetap bergerak halus. */
    private static float[] arcPos(double prog,int w,int h){
        float x=(float)(0.13+0.74*prog)*w;
        float y=(float)(0.605-0.445*Math.sin(Math.PI*prog))*h;
        return new float[]{x,y};
    }
    private void drawDisc(Canvas c,float x,float y,float r,int core,int glowCol,float glowA){
        // v3.2.2: matahari Sailfish natural — cakram bersih, pendaran
        // RadialGradient mulus satu sapuan (tanpa sinar garis anak TK,
        // tanpa lingkaran bertingkat yang membanding).
        float ga=Math.max(0f,Math.min(1f,glowA));
        p.setStyle(Paint.Style.FILL);
        if(ga>0.03f){
            float gr=r*2.9f;
            int a0=(int)(64*ga), a1=(int)(26*ga);
            p.setShader(new RadialGradient(x,y,gr,
                new int[]{alpha(glowCol,a0),alpha(glowCol,a1),alpha(glowCol,0)},
                new float[]{0.30f,0.62f,1f},Shader.TileMode.CLAMP));
            c.drawCircle(x,y,gr,p);
            p.setShader(null);
        }
        p.setColor(core); c.drawCircle(x,y,r,p);
    }
    /** v2.9.4: cahaya bulan lembut tepat berpusat di cakram bulan —
     *  helai mendatar bertepi pudar sejajar bulan, tanpa sapuan miring. */
    private void drawMoonLight(Canvas c,float x,float y,float r,float strength){
        if(strength<=0.02f)return;
        for(int i=-4;i<=4;i++){
            float fy=i/4f;
            float len=r*3.4f*(float)Math.sqrt(Math.max(0,1-fy*fy*0.85f));
            drawWisp(c,x,y+fy*r*1.15f,len,r*0.34f,0xFFDCE9F8,
                     (int)(30*strength*(1-Math.abs(fy)*0.7f)));
        }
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
    private float skyVisibility(int code){ return skyVisibility(code,effCloud()); }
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
        if(cloudCover>75)return Math.min(v,0.03f);
        if(cloudCover>=0)v*=1f-0.65f*(cloudCover/100f);
        return v;
    }
    /** Bulan dengan bentuk fase hari ini: sabit, kuartal, cembung, purnama. */
    private void drawMoonPhase(Canvas c,float x,float y,float r,long nowMs,float strength){
        double f=effMoonFraction(nowMs); // simulasi fase bulan bila dipilih
        double illum=(1-Math.cos(2*Math.PI*f))/2;
        double k=Math.cos(2*Math.PI*f); // 1=baru, 0=kuartal, -1=purnama
        boolean waxing=f<0.5;
        // v2.7.3: tanpa halo & tanpa lingkaran sisi gelap; hanya bagian terang
        if(illum<0.03)return; // bulan baru: kosong
        // bagian terang digambar per garis mendatar mengikuti terminator
        p.setStrokeCap(Paint.Cap.BUTT); p.setStyle(Paint.Style.STROKE);
        float step=Math.max(1f,r/180f);
        p.setStrokeWidth(step+1.2f);
        p.setColor(alpha(0xFFE8F0F8,(int)(255*Math.min(1f,0.18f+strength))));
        for(float dy=-r+step/2;dy<r;dy+=step){
            float dx=(float)Math.sqrt(Math.max(0,r*r-dy*dy));
            float term=x+(float)((waxing?k:-k)*dx);
            float x1=waxing?term:x-dx, x2=waxing?x+dx:term;
            if(x2-x1>0.8f)c.drawLine(x1,y+dy,x2,y+dy,p);
        }
        p.setStyle(Paint.Style.FILL);
    }

    /** v3.6.2 helai awan/kabut TIDAK lonjong: Wahyu menilai awan
     *  oval lonjong v3.6.1 aneh. Bentuk sekarang helai patah-patah
     *  tak beraturan — segmen-segmen pendek mendatar dengan panjang,
     *  celah, dan geseran vertikal berbeda-beda (deterministik dari
     *  posisi), ujung memudar, diburamkan. Tidak ada kapsul/oval
     *  utuh yang terbaca sebagai benda lonjong di langit. */
    private void drawWisp(Canvas c,float cx,float cy,float len,float thick,int col,int a){
        if(a<=2||len<=0)return;
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setMaskFilter(new BlurMaskFilter(Math.max(5f,thick*0.42f),
            BlurMaskFilter.Blur.NORMAL));
        double seed=Math.abs(Math.sin(cx*0.0137+cy*0.0291)*43758.5453)%1.0;
        int rows=5;
        for(int i=0;i<rows;i++){
            float row=(i-(rows-1)/2f)/((rows-1)/2f);      // -1..1
            float yy=cy+row*thick*0.62f
                +(float)Math.sin(seed*40.0+i*2.39)*thick*0.14f;
            float rowLen=len*(1f-Math.abs(row)*0.34f)
                *(0.82f+0.30f*(float)(Math.abs(Math.sin(seed*91.0+i*1.71))%1.0));
            int aa=Math.max(0,(int)(a*0.62f*(1f-Math.abs(row)*0.55f)));
            if(aa<=2)continue;
            p.setStrokeWidth(Math.max(1.4f,thick*0.34f*(1f-Math.abs(row)*0.3f)));
            // segmen patah-patah: panjang & celah tidak seragam
            float x=cx-rowLen/2f; float xEnd=cx+rowLen/2f; int k=0;
            while(x<xEnd){
                double h1=Math.abs(Math.sin(seed*173.0+i*17.3+k*7.91))%1.0;
                double h2=Math.abs(Math.sin(seed*269.0+i*11.7+k*5.37))%1.0;
                float seg=rowLen*(0.10f+0.20f*(float)h1);
                float gap=rowLen*(0.025f+0.075f*(float)h2);
                float sx=Math.min(x+seg,xEnd);
                // alpha memudar ke ujung helai
                float midF=(x+sx)/2f-cx;
                float taper=1f-Math.min(1f,Math.abs(midF)/(rowLen/2f));
                p.setColor(alpha(col,Math.max(0,(int)(aa*(0.30f+0.70f*taper)))));
                float yOff=(float)Math.sin(seed*57.0+k*3.13+i)*thick*0.10f;
                c.drawLine(x,yy+yOff,sx,yy-yOff*0.6f,p);
                x=sx+gap; k++;
                if(k>14)break;
            }
        }
        p.setMaskFilter(null); p.setStyle(Paint.Style.FILL);
    }
    /** Burung pagi & sore: kawanan kecil formasi V melintas SANGAT
     *  perlahan (sekitar dua menit menyeberang), sayap mengepak pelan.
     *  Pagi terbang keluar, sore kembali. Hujan/mendung: hampir hilang. */
    private void drawBirds(Canvas c,int w,int h,long nowMs,double hour,
                           double sunrise,double sunset,int weatherCode){
        if(weatherCode==65||weatherCode==67||weatherCode==82||weatherCode>=95)
            return; // hujan deras/badai: burung tidak muncul (tahap 1)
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
            float[][] off={{0f,0f,1f},{-0.052f,0.014f,0.94f},{-0.061f,-0.017f,0.90f},
                {-0.118f,0.030f,0.86f},{-0.104f,-0.036f,0.88f},{-0.171f,0.012f,0.80f},
                {-0.158f,-0.020f,0.83f}};
            for(int i=0;i<n;i++){
                float bx=cx+dir*off[i][0]*w
                    +(float)Math.sin(nowMs/3100.0+i*1.93)*w*0.004f;
                float by=cy+off[i][1]*h
                    +(float)Math.sin(nowMs/2600.0+i*1.31)*h*0.0022f;
                float s=w*(flock==0?0.016f:0.012f)*off[i][2];
                float flap=(float)Math.sin(nowMs/340.0+i*0.9)*s*0.55f;
                p.setStrokeWidth(Math.max(1.4f,w*0.0022f));
                p.setColor(alpha(0xFF14222E,(int)(165*a)));
                Path bp=new Path();
                bp.moveTo(bx-s,by-flap);
                bp.quadTo(bx-s*0.45f,by+s*0.28f,bx,by);
                bp.quadTo(bx+s*0.45f,by+s*0.28f,bx+s,by-flap);
                c.drawPath(bp,p);
            }
            p.setStyle(Paint.Style.FILL);
        }
    }
    // ===== v1.8: lanskap khas negara setempat (siluet satu gambar) =====
    private void poly(Canvas c,float[] xs,float[] ys,int w,int h){
        Path q=new Path();
        q.moveTo(xs[0]*w,ys[0]*h);
        for(int i=1;i<xs.length;i++)q.lineTo(xs[i]*w,ys[i]*h);
        q.close(); c.drawPath(q,p);
    }
    private void rect(Canvas c,float x,float y,float x2,float y2,int w,int h){
        c.drawRect(x*w,y*h,x2*w,y2*h,p);
    }
    private void palm(Canvas c,float x,float base,float s,int w,int h){
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(2f,w*0.006f));
        Path trunk=new Path(); trunk.moveTo(x*w,base*h);
        trunk.quadTo((x+0.012f)*w,(base-s*0.55f)*h,(x+0.03f)*w,(base-s)*h);
        c.drawPath(trunk,p);
        p.setStrokeWidth(Math.max(1.6f,w*0.004f));
        for(int i=0;i<6;i++){
            double ang=Math.PI*(0.08+0.17*i);
            float tx=(x+0.03f)*w, ty=(base-s)*h;
            Path fr=new Path(); fr.moveTo(tx,ty);
            fr.quadTo(tx+(float)Math.cos(ang)*s*w*0.55f,ty-(float)Math.sin(ang)*s*h*0.30f,
                      tx+(float)Math.cos(ang)*s*w*0.95f,ty-(float)Math.sin(ang)*s*h*0.05f+s*h*0.16f);
            c.drawPath(fr,p);
        }
        p.setStyle(Paint.Style.FILL);
    }
    /** Siluet landmark khas negara/wilayah saat ini di tepi kiri danau.
     *  Gambar dasarnya tetap satu; yang menyesuaikan hanya siluet ini,
     *  mengikuti lokasi (pindah negara = lanskap ikut berganti sendiri). */
    private void drawLandmark(Canvas c,int w,int h,float t,String key){
        if(key.equals("OTHER"))return;
        int col=lerpColor(0xFF0A1626,0xFF274B57,t);
        p.setColor(alpha(col,215)); p.setShader(null); p.setStyle(Paint.Style.FILL);
        float base=0.795f;
        switch(key){
            case "KR": { // hanok jelas & elegan: atap giwa, hanji, onggi, pinus
                int wall=lerpColor(0xFF8A7358,0xFFF0E3C6,t);
                int wood=lerpColor(0xFF2A1D14,0xFF4A3220,t);
                int roofC=lerpColor(0xFF101C28,0xFF31485A,t);
                int hanji=lerpColor(0xFFFFC978,0xFFF7EBCB,t);
                int stone=lerpColor(0xFF3C4650,0xFF8B98A2,t);
                // bayangan tanah halus
                p.setColor(alpha(0xFF06121E,70));
                c.drawOval(new RectF(0.035f*w,(base-0.004f)*h,0.42f*w,(base+0.009f)*h),p);
                // fondasi batu + dinding plester krem (kontras dari hutan)
                p.setColor(alpha(stone,245)); rect(c,0.092f,0.780f,0.358f,base,w,h);
                p.setColor(alpha(wall,248)); rect(c,0.104f,0.720f,0.346f,0.784f,w,h);
                // balok atas/bawah + pilar kayu
                p.setColor(alpha(wood,250));
                rect(c,0.096f,0.712f,0.354f,0.726f,w,h);
                rect(c,0.100f,0.776f,0.350f,0.786f,w,h);
                for(float px:new float[]{0.104f,0.166f,0.228f,0.290f,0.334f})
                    rect(c,px,0.720f,px+0.012f,0.784f,w,h);
                // jendela hanji berpendar + kisi kayu halus
                for(float[] win:new float[][]{{0.122f,0.160f},{0.184f,0.222f},{0.302f,0.330f}}){
                    p.setColor(alpha(hanji,242));
                    rect(c,win[0],0.732f,win[1],0.772f,w,h);
                    p.setColor(alpha(wood,170));
                    rect(c,(win[0]+win[1])/2f-0.0016f,0.732f,(win[0]+win[1])/2f+0.0016f,0.772f,w,h);
                    rect(c,win[0],0.750f,win[1],0.7535f,w,h);
                }
                // pintu kayu tengah
                p.setColor(alpha(lerpColor(0xFF3A2617,0xFF6B4A2E,t),250));
                rect(c,0.244f,0.730f,0.284f,0.784f,w,h);
                p.setColor(alpha(hanji,225)); rect(c,0.250f,0.736f,0.278f,0.756f,w,h);
                p.setColor(alpha(wood,190));
                rect(c,0.2625f,0.736f,0.2655f,0.756f,w,h);
                rect(c,0.250f,0.745f,0.278f,0.748f,w,h);
                c.drawCircle(0.279f*w,0.766f*h,Math.max(2f,w*0.0035f),p);
                // atap giwa melengkung, ujung cucuran terangkat (cheoma)
                Path roof=new Path();
                roof.moveTo(0.040f*w,0.714f*h);
                roof.quadTo(0.085f*w,0.682f*h,0.132f*w,0.668f*h);
                roof.quadTo(0.225f*w,0.660f*h,0.318f*w,0.668f*h);
                roof.quadTo(0.365f*w,0.682f*h,0.410f*w,0.714f*h);
                roof.quadTo(0.360f*w,0.706f*h,0.318f*w,0.692f*h);
                roof.quadTo(0.225f*w,0.684f*h,0.132f*w,0.692f*h);
                roof.quadTo(0.090f*w,0.706f*h,0.040f*w,0.714f*h);
                roof.close();
                p.setColor(alpha(roofC,252)); c.drawPath(roof,p);
                // garis genting halus + bubungan
                p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(Math.max(1.2f,w*0.0018f));
                p.setColor(alpha(0xFFB9D2DE,58));
                for(int i=0;i<9;i++){
                    float fx=0.085f+i*0.035f;
                    float topY=0.672f+Math.abs(fx-0.225f)*0.10f;
                    Path tile=new Path();
                    tile.moveTo(fx*w,topY*h);
                    tile.quadTo((fx+(fx<0.225f?-0.012f:0.012f))*w,0.692f*h,
                                (fx+(fx<0.225f?-0.026f:0.026f))*w,0.708f*h);
                    c.drawPath(tile,p);
                }
                p.setStrokeWidth(Math.max(3f,w*0.007f));
                p.setColor(alpha(lerpColor(0xFF1C2C3C,0xFF42596B,t),255));
                Path ridge=new Path();
                ridge.moveTo(0.128f*w,0.668f*h);
                ridge.quadTo(0.225f*w,0.659f*h,0.322f*w,0.668f*h);
                c.drawPath(ridge,p);
                p.setStyle(Paint.Style.FILL);
                // onggi (guci tanah liat) di samping rumah
                int onggi=lerpColor(0xFF4A2C1C,0xFF7A4A2E,t);
                p.setColor(alpha(onggi,248));
                c.drawOval(new RectF(0.362f*w,0.756f*h,0.398f*w,base*h),p);
                c.drawOval(new RectF(0.394f*w,0.768f*h,0.420f*w,base*h),p);
                p.setColor(alpha(wood,235));
                c.drawOval(new RectF(0.368f*w,0.752f*h,0.392f*w,0.760f*h),p);
                c.drawOval(new RectF(0.399f*w,0.765f*h,0.415f*w,0.771f*h),p);
                // pinus Korea: batang melengkung + rumpun jarum berlapis
                p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(Math.max(3f,w*0.006f));
                p.setColor(alpha(lerpColor(0xFF241812,0xFF4A3423,t),250));
                Path trunk=new Path();
                trunk.moveTo(0.482f*w,base*h);
                trunk.quadTo(0.470f*w,0.748f*h,0.486f*w,0.700f*h);
                c.drawPath(trunk,p);
                p.setStrokeWidth(Math.max(2f,w*0.0035f));
                for(float[] br:new float[][]{{0.482f,0.722f,0.438f,0.700f},
                        {0.484f,0.708f,0.528f,0.688f},{0.486f,0.700f,0.472f,0.668f}}){
                    Path bq=new Path(); bq.moveTo(br[0]*w,br[1]*h);
                    bq.quadTo(((br[0]+br[2])/2f)*w,(br[1]-0.012f)*h,br[2]*w,br[3]*h);
                    c.drawPath(bq,p);
                }
                p.setStyle(Paint.Style.FILL);
                int pineD=lerpColor(0xFF0E2E2A,0xFF1E4D42,t);
                int pineL=lerpColor(0xFF1A453C,0xFF2E6B58,t);
                for(float[] cl:new float[][]{{0.438f,0.694f,0.058f},{0.530f,0.682f,0.062f},
                        {0.484f,0.660f,0.066f},{0.452f,0.714f,0.046f},{0.520f,0.706f,0.048f}}){
                    p.setColor(alpha(pineD,238));
                    c.drawOval(new RectF((cl[0]-cl[2])*w,(cl[1]-0.011f)*h,
                                         (cl[0]+cl[2])*w,(cl[1]+0.011f)*h),p);
                    p.setColor(alpha(pineL,190));
                    c.drawOval(new RectF((cl[0]-cl[2]*0.72f)*w,(cl[1]-0.013f)*h,
                                         (cl[0]+cl[2]*0.72f)*w,(cl[1]+0.004f)*h),p);
                }
                p.setColor(alpha(col,215));
                break; }
            case "JP": { // Fuji + torii
                poly(c,new float[]{0.02f,0.24f,0.46f},new float[]{base,0.615f,base},w,h);
                int save=p.getColor();
                p.setColor(alpha(lerpColor(0xFF8FA8BC,0xFFE8F2F2,t),215));
                poly(c,new float[]{0.185f,0.24f,0.295f},new float[]{0.662f,0.615f,0.662f},w,h);
                p.setColor(save);
                rect(c,0.115f,0.700f,0.145f,base,w,h);
                rect(c,0.335f,0.700f,0.365f,base,w,h);
                rect(c,0.075f,0.682f,0.405f,0.702f,w,h);
                rect(c,0.095f,0.725f,0.385f,0.740f,w,h);
                break; }
            case "ID-JTG": { // Borobudur berundak + stupa
                for(int i=0;i<4;i++){
                    float inset=0.035f*i;
                    rect(c,0.06f+inset,base-0.028f*(i+1),0.46f-inset,base-0.028f*i,w,h);
                }
                for(float sx:new float[]{0.15f,0.26f,0.37f}){
                    Path st=new Path();
                    st.moveTo((sx-0.032f)*w,0.683f*h);
                    st.quadTo(sx*w,0.625f*h,(sx+0.032f)*w,0.683f*h);
                    st.close(); c.drawPath(st,p);
                    rect(c,sx-0.003f,0.608f,sx+0.003f,0.640f,w,h);
                }
                break; }
            case "ID-JKT": { // Monas
                poly(c,new float[]{0.20f,0.245f,0.255f,0.30f},
                     new float[]{base,0.640f,0.640f,base},w,h);
                rect(c,0.155f,0.772f,0.345f,base,w,h);
                Path flame=new Path();
                flame.moveTo(0.25f*w,0.578f*h);
                flame.quadTo(0.282f*w,0.612f*h,0.262f*w,0.642f*h);
                flame.quadTo(0.238f*w,0.642f*h,0.228f*w,0.614f*h);
                flame.close(); c.drawPath(flame,p);
                break; }
            case "ID-JBR": { // Gedung Sate
                rect(c,0.07f,0.715f,0.45f,base,w,h);
                poly(c,new float[]{0.05f,0.26f,0.47f},new float[]{0.722f,0.668f,0.722f},w,h);
                rect(c,0.225f,0.630f,0.295f,0.685f,w,h);
                poly(c,new float[]{0.215f,0.26f,0.305f},new float[]{0.638f,0.598f,0.638f},w,h);
                rect(c,0.256f,0.548f,0.264f,0.605f,w,h);
                c.drawCircle(0.26f*w,0.585f*h,w*0.013f,p);
                c.drawCircle(0.26f*w,0.562f*h,w*0.010f,p);
                break; }
            case "ID-YGY": { // Tugu Yogyakarta
                poly(c,new float[]{0.215f,0.245f,0.255f,0.285f},
                     new float[]{0.735f,0.618f,0.618f,0.735f},w,h);
                rect(c,0.175f,0.735f,0.325f,0.762f,w,h);
                rect(c,0.145f,0.762f,0.355f,base,w,h);
                palm(c,0.40f,base,0.085f,w,h);
                break; }
            case "ID-JTM": { // Bromo: kawah terpancung
                poly(c,new float[]{0.03f,0.17f,0.23f,0.33f,0.40f,0.52f},
                     new float[]{base,0.690f,0.665f,0.665f,0.700f,base},w,h);
                poly(c,new float[]{0.38f,0.47f,0.56f},new float[]{base,0.700f,base},w,h);
                break; }
            case "ID": { // gunung berapi + kelapa
                poly(c,new float[]{0.02f,0.26f,0.50f},new float[]{base,0.630f,base},w,h);
                palm(c,0.44f,base,0.10f,w,h);
                break; }
            case "SG": { // Marina Bay Sands: tiga menara + kapal
                for(float tx:new float[]{0.13f,0.23f,0.33f})
                    poly(c,new float[]{tx,tx+0.035f,tx+0.055f,tx+0.02f},
                         new float[]{base,0.648f,0.648f,base},w,h);
                Path boat=new Path();
                boat.moveTo(0.085f*w,0.640f*h);
                boat.quadTo(0.26f*w,0.612f*h,0.45f*w,0.632f*h);
                boat.lineTo(0.40f*w,0.652f*h); boat.lineTo(0.12f*w,0.652f*h);
                boat.close(); c.drawPath(boat,p);
                break; }
            case "VN": { // karst Ha Long + layar jung
                poly(c,new float[]{0.03f,0.10f,0.17f},new float[]{base,0.655f,base},w,h);
                poly(c,new float[]{0.14f,0.23f,0.32f},new float[]{base,0.625f,base},w,h);
                poly(c,new float[]{0.34f,0.44f,0.47f},new float[]{0.775f,0.660f,0.775f},w,h);
                rect(c,0.345f,0.775f,0.50f,base,w,h);
                break; }
            case "KH": { // Angkor Wat: tiga menara teratai
                rect(c,0.05f,0.752f,0.47f,base,w,h);
                rect(c,0.09f,0.725f,0.43f,0.755f,w,h);
                for(float[] tw:new float[][]{{0.14f,0.640f},{0.26f,0.595f},{0.38f,0.640f}}){
                    Path q=new Path();
                    q.moveTo((tw[0]-0.040f)*w,0.728f*h);
                    q.quadTo((tw[0]-0.030f)*w,(tw[1]+0.045f)*h,tw[0]*w,tw[1]*h);
                    q.quadTo((tw[0]+0.030f)*w,(tw[1]+0.045f)*h,(tw[0]+0.040f)*w,0.728f*h);
                    q.close(); c.drawPath(q,p);
                }
                break; }
            case "TH": { // Wat Arun berundak
                for(float[] tw:new float[][]{{0.10f,0.690f,0.035f},{0.26f,0.588f,0.055f},{0.42f,0.690f,0.035f}}){
                    for(int i=0;i<4;i++){
                        float ww=tw[2]*(1f-i*0.18f);
                        float yb=base-(base-tw[1])*(i/4f), yt=base-(base-tw[1])*((i+1)/4f);
                        rect(c,tw[0]-ww,yb-(yb-yt),tw[0]+ww,yb,w,h);
                    }
                    poly(c,new float[]{tw[0]-0.012f,tw[0],tw[0]+0.012f},
                         new float[]{tw[1]+0.012f,tw[1]-0.028f,tw[1]+0.012f},w,h);
                }
                break; }
            case "MY": { // Menara Petronas + jembatan
                for(float tx:new float[]{0.17f,0.33f}){
                    poly(c,new float[]{tx-0.045f,tx-0.016f,tx+0.016f,tx+0.045f},
                         new float[]{base,0.640f,0.640f,base},w,h);
                    rect(c,tx-0.003f,0.592f,tx+0.003f,0.645f,w,h);
                }
                rect(c,0.17f,0.712f,0.33f,0.724f,w,h);
                break; }
            case "HK": { // skyline + puncak
                float[] hs={0.685f,0.640f,0.705f,0.618f,0.675f,0.650f,0.712f};
                for(int i=0;i<hs.length;i++)
                    rect(c,0.04f+i*0.062f,hs[i],0.088f+i*0.062f,base,w,h);
                poly(c,new float[]{0.30f,0.50f,0.62f},new float[]{base,0.700f,base},w,h);
                break; }
            case "CN": { // Tembok Besar di punggung bukit + menara jaga
                poly(c,new float[]{0.0f,0.52f,0.52f,0.0f},
                     new float[]{0.745f,0.660f,base,base},w,h);
                int save=p.getColor();
                p.setColor(alpha(lerpColor(0xFF16283C,0xFF3A5A63,t),230));
                Path wall=new Path();
                wall.moveTo(0,0.738f*h); wall.lineTo(0.52f*w,0.653f*h);
                wall.lineTo(0.52f*w,0.675f*h); wall.lineTo(0,0.760f*h);
                wall.close(); c.drawPath(wall,p);
                p.setColor(save);
                rect(c,0.225f,0.645f,0.295f,0.725f,w,h);
                poly(c,new float[]{0.212f,0.26f,0.308f},new float[]{0.650f,0.618f,0.650f},w,h);
                break; }
            case "TW": { // Taipei 101 beruas
                for(int i=0;i<5;i++){
                    float ww=0.052f-i*0.006f;
                    float yb=base-i*0.030f;
                    poly(c,new float[]{0.26f-ww,0.26f-ww*0.72f,0.26f+ww*0.72f,0.26f+ww},
                         new float[]{yb,yb-0.030f,yb-0.030f,yb},w,h);
                }
                rect(c,0.255f,0.585f,0.265f,0.648f,w,h);
                break; }
            case "PH": { // Mayon kerucut sempurna + kelapa
                poly(c,new float[]{0.02f,0.26f,0.50f},new float[]{base,0.608f,base},w,h);
                palm(c,0.45f,base,0.095f,w,h);
                break; }
            default: break;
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
            solarAltitudeDeg(effMs,Weather.lat(ctx),Weather.lon(ctx))));
        float t=clamp01((elev+0.22)/1.22);                  // 0 malam .. 1 siang
        float[] ts={0f,0.20f,0.42f,0.72f,1f};
        int skyTop=keyColor(new int[]{0xFF050D24,0xFF1B2A52,0xFF2E5F8A,0xFF176B96,0xFF0F6F9E},ts,t);
        int skyMid=keyColor(new int[]{0xFF0A1C3A,0xFF5A3D63,0xFF7FB0C9,0xFF4FA3B8,0xFF57B6C4},ts,t);
        int skyHor=keyColor(new int[]{0xFF16324F,0xFFE8845A,0xFFF2C184,0xFFBFE3D8,0xFFD9F0DC},ts,t);
        // v2.9.0: mendung slate / kabut / badai dibaur mengikuti faktor
        // cuaca yang dismoothing — tidak ada lompatan blok warna kaku.
        float cf=Math.max(0f,Math.min(1f,smoothCloudF<0?(cloudy?1f:0f):smoothCloudF));
        float ff=Math.max(0f,Math.min(1f,smoothFogF));
        float sf=Math.max(0f,Math.min(1f,smoothStormF));
        skyTop=lerpColor(skyTop,0xFF35424F,0.55f*cf);
        skyMid=lerpColor(skyMid,0xFF5B6B78,0.55f*cf);
        skyHor=lerpColor(skyHor,0xFF93A3AD,0.50f*cf);
        skyTop=lerpColor(skyTop,0xFF6E7E89,0.45f*ff);
        skyMid=lerpColor(skyMid,0xFF9FB0B8,0.50f*ff);
        skyHor=lerpColor(skyHor,0xFFC3CED2,0.55f*ff);
        skyTop=lerpColor(skyTop,0xFF232E3A,0.60f*sf);
        skyMid=lerpColor(skyMid,0xFF3D4A57,0.55f*sf);
        skyHor=lerpColor(skyHor,0xFF66727C,0.45f*sf);
        // v3.6.5 transisi senja kontinu: pita horizon hangat
        // memuncak saat elevasi matahari ~0 dan memudar halus ke
        // dua arah (zenith tetap dari gradasi utama di atas).
        float twilightBand=clamp01(1.0-Math.abs(elev)/0.30)
            *(1f-0.65f*cf);
        skyHor=lerpColor(skyHor,0xFFFF9A5C,0.38f*twilightBand);
        skyMid=lerpColor(skyMid,0xFF8A6A8E,0.20f*twilightBand);
        int skyQ1=lerpColor(skyTop,skyMid,0.55f);
        int skyQ3=lerpColor(skyMid,skyHor,0.55f);
        p.setDither(true);
        p.setShader(skyGradient(h,skyTop,skyQ1,skyMid,skyQ3,skyHor));
        c.drawRect(0,0,w,h,p); p.setShader(null); p.setDither(false);

        // v3.4.9 ukuran sudut nyata: matahari ±1,7% perihelion/
        // aphelion tahunan, bulan ±7% perigee/apogee (bulan anomalistik)
        double sunDistF=1.0+0.0167*Math.cos(2*Math.PI*
            ((nowMs/86400000.0)%365.25-3.0)/365.25);
        double moonDistF=1.0+0.055*Math.cos(2*Math.PI*
            ((nowMs/86400000.0)%27.55455)/27.55455);
        float sunR=(float)(w*0.082f*sunDistF);
        float moonR=(float)(w*0.078f*moonDistF);
        float[] sunPos=null, moonPos=null;
        float sunStrength=0f, moonStrength=0f;
        // v3.2.2: matahari & bulan BERGANTIAN surup — matahari
        // terbenam dulu (memudar tenggelam prog 1,00-1,04), jeda
        // senja 0,6 jam (simulasi 1 hari=60 dtk: selang ~1,5 detik)
        // langit kosong, baru bulan terbit dari samping. Fajar
        // kebalikannya: bulan tenggelam, jeda, matahari terbit.
        // Tidak pernah nongol dua-duanya.
        float sunFade=clamp01((sunProgRaw+0.03)/0.05)
                     *clamp01((1.04-sunProgRaw)/0.04);
        sunFade=sunFade*sunFade*(3f-2f*sunFade);
        if(sunProgRaw>-0.03&&sunProgRaw<1.04&&sunFade>0.01f){
            sunPos=arcPos(Math.max(0,Math.min(1.02,sunProgRaw)),w,h);
            float low=clamp01(1.0-elev*1.6);                 // dekat cakrawala = oranye
            int core=lerpColor(0xFFFFF3B0,0xFFFF7A3C,low);
            // mendung/hujan: matahari tidak kelihatan, hanya pendaran samar
            float vis=skyVisibility(weatherCode);
            boolean snowing=(weatherCode>=71&&weatherCode<=77)
                    ||weatherCode==85||weatherCode==86;
            // v3.5.8 salju turun: matahari TIDAK bersinar sama sekali
            // (tanpa cakram, tanpa pendaran, tanpa pantulan di air),
            // hanya bank awan salju yang menutupi posisinya.
            sunStrength=snowing?0f:clamp01((elev+0.18)/0.5)*vis*sunFade;
            if(snowing){
                drawCloudBank(c,sunPos[0],sunPos[1],sunR,nowMs,
                        Math.max(cf,0.85f),true);
            }else if(vis>0.10f)drawDisc(c,sunPos[0],sunPos[1],sunR,
                     alpha(core,(int)(255*Math.min(1f,vis+0.25f)*sunFade)),
                     0xFFFFB35C,Math.max(0.10f,sunStrength)*(Weather.uvIndex(ctx)>6?1.35f:1f));
            else if(sunStrength>0.005f||effCloud()>75){
                // v3.0.0 mendung: matahari BENAR-BENAR tertutup bank awan
                // (bukan cuma redup) — pendaran samar di balik awan tebal
                // yang melayang pelan menutupi posisi cakramnya.
                drawSoftGlow(c,sunPos[0],sunPos[1],sunR,0xFFFFC98A,
                    Math.max(sunStrength,0.16f*clamp01((elev+0.18)/0.5))*sunFade);
                drawCloudBank(c,sunPos[0],sunPos[1],sunR,nowMs,cf,true);
            }
        }
        // v3.2.2: bulan terbit SETELAH jeda senja 0,6 jam sejak
        // matahari tenggelam penuh, dan tenggelam 0,6 jam sebelum
        // matahari terbit — bergantian, tidak bareng matahari.
        double moonGapH=0.6;
        double moonProgAdj=(sinceSet-moonGapH)/Math.max(0.5,nightLen-2*moonGapH);
        float moonFade=clamp01(moonProgAdj/0.03)*clamp01((1.0-moonProgAdj)/0.03);
        moonFade=moonFade*moonFade*(3f-2f*moonFade);
        if(moonProgAdj>0&&moonProgAdj<1&&moonFade>0.01f){
            double prog=Math.max(0,Math.min(1,moonProgAdj));
            float mx=(float)(0.07+0.86*prog)*w;
            float my=(float)(0.60-0.36*Math.sin(Math.PI*prog))*h;
            moonPos=new float[]{mx,my};
            boolean snowingM=(weatherCode>=71&&weatherCode<=77)
                    ||weatherCode==85||weatherCode==86;
            float visM=snowingM?0f:Math.max(0.06f,skyVisibility(weatherCode));
            moonStrength=clamp01((-elev-0.04)/0.30)*visM*moonFade
                *(float)Math.sin(Math.PI*Math.max(0.02,Math.min(0.98,prog)));
            if(effCloud()>75||visM<=0.10f){
                if(!snowingM)drawSoftGlow(c,mx,my,moonR,0xFFDCE9F8,0.55f*moonStrength+0.08f);
                drawCloudBank(c,mx,my,moonR,nowMs,cf,false); // bulan tertutup awan
            }else{
                drawMoonHalo(c,mx,my,moonR,nowMs,weatherCode,moonFade);
                drawMoonLight(c,mx,my,moonR,moonStrength);
                drawMoonPhase(c,mx,my,moonR,nowMs,
                              clamp01((-elev-0.04)/0.30)*Math.max(0.10f,visM)*moonFade);
            }
        }
        // lanskap khas negara penuh satu layar; cahayanya berubah
        String countryKey=effCountry();
        drawSuperSky361(c,w,h,nowMs,t,elev,weatherCode,countryKey);
        Bitmap fg=foregroundBmpFor(countryKey);
        if(fg!=null){
            p.setAlpha(255); p.setShader(null);
            p.setColorFilter(sceneTintCached(t,season,cloudy));
            tmpRect.set(0,0,w,h); c.drawBitmap(fg,null,tmpRect,p);
            p.setColorFilter(null);
            // v3.5.3 lampu kota menyala BERTAHAP saat senja: lampu
            // jalan & sebagian jendela lebih dulu (drawKoreaTwinkle /
            // lentera JP, ambang elevasi lebih tinggi), lapisan lampu
            // bitmap penuh menyusul belakangan, dek Namsan dan sorot
            // mercusuar paling akhir. Fajar padam urutan terbalik.
            float lampF=duskF(elev,0.02,0.26);
            if(lampF>0.02f){
                Bitmap lamps=lampBmpFor(countryKey);
                if(lamps!=null){
                    p.setAlpha((int)(255*lampF));
                    tmpRect.set(0,0,w,h); c.drawBitmap(lamps,null,tmpRect,p);
                    p.setAlpha(255);
                }
            }
        }else{ // cadangan bila aset gagal dimuat
            drawAmbience(c,bmp("element-earth.jpg",w),w,h,0f,nowMs,255,null,"element-earth.jpg");
        }
        drawSuperGround361(c,w,h,nowMs,t,elev,weatherCode,countryKey,season);
        // v3.4.9 fitur halus: bayangan awan tipis + embun pagi
        // (genangan dibuang).
        drawCloudShadow(c,w,h,nowMs,t,elev,weatherCode,countryKey);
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
            float lampF2=duskF(elev,0.14,0.30);
            if(lampF2>0.02f){
                double pulse=0.5+0.5*Math.sin(nowMs/900.0);
                double blink=pulse*pulse*(3-2*pulse);
                p.setStyle(Paint.Style.FILL);
                // titik merah ujung antena: pusat & ukuran persis aset,
                // menyala sesudah lampu jalan (bertahap)
                p.setColor(alpha(0xFFFF4A3C,
                    (int)(255*duskF(elev,0.06,0.20)*(0.25+0.75*blink))));
                c.drawCircle(w*0.8333f,h*0.2538f,Math.max(2.2f,w*0.0079f),p);
                // 5 jendela dek: persegi persis jendela, napas cahaya halus
                float[][] deck={{0.7773f,0.4671f,0.7931f,0.4808f},
                    {0.8014f,0.4671f,0.8171f,0.4808f},
                    {0.8255f,0.4671f,0.8412f,0.4808f},
                    {0.8495f,0.4671f,0.8653f,0.4808f},
                    {0.8736f,0.4671f,0.8894f,0.4808f}};
                // v3.4.6 warna lampu dek Namsan mengikuti AQI Seoul
                // live (seperti aslinya): biru baik, hijau sedang,
                // kuning buruk, merah sangat buruk; belum ada data
                // = kuning hangat semula.
                int sAqi=Weather.seoulAqi(ctx);
                int deckCol=sAqi<0?0xFFFFD98A:sAqi<=50?0xFF6EC6FF
                    :sAqi<=100?0xFF7FE08A:sAqi<=150?0xFFFFD24D:0xFFFF6A55;
                drawSoftGlow(c,w*0.8333f,h*0.4739f,w*0.075f,deckCol,
                        duskF(elev,0.03,0.18)*0.9f);
                for(int i=0;i<deck.length;i++){
                    // jendela dek menyala berurutan satu-satu saat senja
                    float df=duskF(elev,0.03-i*0.012,0.16);
                    double tw=0.82+0.18*Math.sin(nowMs/2600.0+i*1.7);
                    p.setColor(alpha(deckCol,(int)(235*df*tw)));
                    c.drawRoundRect(new RectF(deck[i][0]*w,deck[i][1]*h,
                        deck[i][2]*w,deck[i][3]*h),w*0.003f,w*0.003f,p);
                }
                drawKoreaTwinkle(c,w,h,nowMs,elev);
            }
        }
        // v2.9.3: sapuan cahaya diagonal dihapus — bias cahaya hanya
        // sebagai pantulan di permukaan air (drawReflection terklip).
        // burung pagi/sore (sangat slow); landmark sudah penuh di aset
        drawBirds(c,w,h,nowMs,hour,sunrise,sunset,weatherCode);
        // pantulan di air mengikuti matahari/bulan (negara berair saja)
        boolean waterCountry=countryKey.equals("OTHER")||countryKey.equals("JP"); // v2.9.2 danau Jepang + laut mercusuar
        if(waterCountry&&sunPos!=null&&sunStrength>=moonStrength)
            drawReflection(c,w,h,sunPos[0],0xFFFFC978,sunStrength,nowMs,countryKey);
        else if(waterCountry&&moonPos!=null)
            drawReflection(c,w,h,moonPos[0],0xFFDCE9F8,moonStrength*0.8f,nowMs,countryKey);
        // v3.5.3 riak permukaan danau/laut ikut angin asli
        drawWindRipples(c,w,h,nowMs,t,countryKey,weatherCode);
        // v3.5.7 riak cincin di permukaan air kena tetes hujan
        drawRainRipples(c,w,h,nowMs,t,countryKey,weatherCode);
        // v2.5: kapal/jung berlayar sangat pelan bolak-balik di lanskap
        // berair (di atas pantulan matahari/bulan, di bawah cuaca/pesawat
        // yang digambar sesudahnya di draw()).
        drawBoat(c,w,h,nowMs,t,elev,weatherCode,countryKey);
        // v2.9.5: lampu ujung Tokyo Tower & Skytree kelap-kelip halus
        // bergantian fase (aviation beacon), senja/malam.
        if(countryKey.equals("JP")){
            float lampF3=duskF(elev,0.14,0.30); // lentera menyala awal senja
            // v3.0.2: lentera onsen foreground kanan bawah (toro CC0) —
            // jendela api berkelip halus senja/malam + uap onsen naik
            // berputar pelan di sekitarnya, interaktif mengikuti waktu.
            float ox=w*0.884f, oy=h*0.884f; // v3.0.7 jendela lentera onsen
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
                c.drawRoundRect(new RectF(ox-w*0.027f,oy-h*0.0075f,
                        ox+w*0.027f,oy+h*0.0075f),w*0.004f,w*0.004f,p);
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
                c.drawArc(new RectF(sx-sr,sy-sr*0.62f,sx+sr,sy+sr*0.62f),
                        200f,140f,false,p);
            }
            p.setStyle(Paint.Style.FILL);
        }
        // lampu mercusuar menyala malam hari (hanya scene OTHER):
        // v3.1.1 sorot halus ke laut di kiri: banyak lapisan tipis
        // bergradasi memudar ke ujung + blur tepi, ujung membulat,
        // tidak lagi segitiga kuning padat bertepi keras.
        float lamp=countryKey.equals("OTHER")?duskF(elev,0.0,0.24):0f; // sorot paling akhir
        if(lamp>0.02f){
            float lx=w*0.806f, ly=h*0.568f; // v3.0.1 lentera mercusuar proporsional
            double rot=0.5+0.5*Math.sin(nowMs/11000.0); // sapuan putar pelan
            float beamLen=w*(0.34f+0.20f*(float)rot);
            float sway=(float)Math.sin(nowMs/11000.0)*h*0.012f;
            float ex=lx-beamLen, ey=ly+h*0.045f+sway; // ujung di atas laut
            p.setMaskFilter(new BlurMaskFilter(Math.max(8f,w*0.022f),
                BlurMaskFilter.Blur.NORMAL));
            for(int i=0;i<26;i++){ // lapisan makin sempit, inti sedikit terang
                float f=i/25f;
                float spread=h*(0.058f-0.044f*f);
                Path beam=new Path();
                beam.moveTo(lx,ly);
                beam.lineTo(ex,ey-spread);
                beam.quadTo(ex-w*0.045f,ey,ex,ey+spread*1.15f);
                beam.close();
                int a0=(int)((5+12*f)*lamp*(0.30+0.70*rot));
                p.setShader(new LinearGradient(lx,ly,ex,ey,
                    alpha(0xFFFFE9A8,a0),alpha(0xFFFFE9A8,0),
                    Shader.TileMode.CLAMP));
                c.drawPath(beam,p);
            }
            p.setShader(null); p.setMaskFilter(null);
            double pulse=0.5+0.5*Math.sin(nowMs/11000.0+1.2);
            p.setColor(alpha(0xFFFFE9A8,(int)(170*lamp*(0.55+0.45*pulse))));
            c.drawCircle(lx,ly,Math.max(2.5f,w*0.005f),p);
        }
    }
    /** Filter musim: musim dingin benar-benar dingin (desaturasi + biru),
     *  bukan coklat musim gugur; musim lain segar/hangat. */
    private static ColorFilter seasonFilter(String season,boolean cloudy,double elev){
        float sat; float rB=1f,gB=1f,bB=1f;
        switch(season){
            case "winter": sat=0.36f; rB=0.78f; gB=0.90f; bB=1.18f; break; // v3.6.3
            case "spring": sat=1.08f; rB=0.98f; gB=1.05f; bB=0.98f; break;
            case "summer": sat=1.12f; rB=1.06f; gB=1.03f; bB=0.92f; break;
            case "autumn": sat=1.02f; rB=1.08f; gB=0.98f; bB=0.86f; break;
            case "rainy":  sat=0.85f; rB=0.90f; gB=1.04f; bB=1.02f; break;
            default:       sat=1.0f;  rB=1.05f; gB=1.01f; bB=0.90f; break;
        }
        if(cloudy)sat*=0.85f;
        float bright=(float)(0.84+0.24*Math.max(0,Math.min(1,(elev+0.25)/1.1)));
        ColorMatrix m=new ColorMatrix();
        m.setSaturation(sat);
        ColorMatrix scale=new ColorMatrix(new float[]{
            rB*bright,0,0,0,0, 0,gB*bright,0,0,0, 0,0,bB*bright,0,0, 0,0,0,1,0});
        m.postConcat(scale);
        return new ColorMatrixColorFilter(m);
    }
    /** Pesawat melintas sesekali dari radar asli OpenSky ADS-B
     *  (spesifikasi v2.0 §5): hanya bila ada pesawat mengudara terdeteksi
     *  di sekitar lokasi, melintas ±35 detik tiap ±2,5 menit, arah sesuai
     *  kompas aslinya, ketinggian layar sesuai altitude, contrail tipis
     *  memudar, malam lampu navigasi merah berkedip pelan. Hujan deras /
     *  badai disembunyikan. Simulasi: melintas berulang agar bisa diuji. */
    private void drawPlane(Canvas c,int w,int h,long nowMs,boolean day,int weatherCode){
        if(simPlane==2)return;
        if(weatherCode==65||weatherCode==67||weatherCode==82||weatherCode>=95)return;
        float heading, altitude; double prog;
        if(simPlane==1){
            heading=90f; altitude=10000f;
            prog=(nowMs%42000L)/42000.0; // simulasi: selalu bisa dilihat
        }else{
            if(!Weather.flightFresh(ctx))return;
            heading=Weather.flightHeading(ctx);
            altitude=Weather.flightAltitude(ctx);
            double elapsed=(nowMs-Weather.flightAt(ctx))/1000.0;
            double phase=elapsed%150.0; // jeda ±2,5 menit antar lintasan
            if(phase>35.0)return;
            prog=phase/35.0;
        }
        boolean east=heading>=0&&heading<=180;
        float dir=east?1f:-1f;
        // v2.9.3: kecepatan konstan murni (tanpa easing) — posisi
        // linear terhadap waktu, tidak ngejeglak antarframe.
        float x=(float)(east?-0.12+1.24*prog:1.12-1.24*prog)*w;
        float altF=clamp01((altitude-2000f)/10000f);
        float y=h*(0.30f-0.14f*altF)-(float)prog*h*0.03f; // lurus konstan
        // v3.2.2: jejak pesawat (contrail) dua garis sejajar dari
        // mesin, memudar halus memanjang ke belakang — bukan ghosting.
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        float tailX=x-dir*w*0.045f; // mulai tepat di ekor pesawat kecil
        for(int lane=-1;lane<=1;lane+=2){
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
        for(int i=0;i<18;i++){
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
        String call0=simPlane==1?"KAL901":Weather.flightCallsign(ctx).trim();
        int seed=simPlane==1?(int)(nowMs/42000L):Math.abs(call0.hashCode());
        // v3.1: jenis mengikuti pesawat yang lewat dari prefix callsign
        // (kargo FDX/UPS/GTI/CLX, widebody maskapai jarak jauh,
        // turboprop ketinggian rendah, kecil registrasi pendek).
        String pre=call0.length()>=3?call0.substring(0,3).toUpperCase(Locale.ROOT):"";
        int type;
        if(simPlane==1)type=seed%5;
        else if(pre.equals("FDX")||pre.equals("UPS")||pre.equals("GTI")
                ||pre.equals("CLX")||pre.equals("CKS")||pre.equals("ABX"))type=4;
        else if(altitude<3000f)type=2;
        else if(call0.length()<=5||call0.contains("-"))type=3;
        else if(altitude>8000f&&(pre.equals("KAL")||pre.equals("JAL")
                ||pre.equals("ANA")||pre.equals("SIA")||pre.equals("GIA")
                ||pre.equals("UAE")||pre.equals("QTR")||pre.equals("CPA")
                ||pre.equals("EVA")||pre.equals("THA")||pre.equals("MAS")))type=1;
        else type=seed%2;
        // v3.4.9 pesawat digambar sendiri gaya flat Sailfish: bagus
        // banget, TIDAK realistis, tapi nyambung dengan lanskap
        // (gradasi lembut, aksen warna ekor, tanpa detail foto).
        // Ukuran tetap kecil: jet 8%, jumbo/kargo 9,5%, kecil 5,5%.
        float pw=w*(type==1||type==4?0.095f:type==2||type==3?0.055f:0.080f);
        drawPlaneFlat(c,x,y,pw*0.5f,dir,type,seed,day,nowMs);
        // v2.9.9: kode penerbangan kecil di belakang pesawat,
        // mengikuti callsign live OpenSky (simulasi: contoh tetap)
        String call=simPlane==1?"KAL901":Weather.flightCallsign(ctx).trim();
        if(!call.isEmpty()){
            float fadeIn=(float)Math.min(1.0,Math.min(prog,1.0-prog)/0.08);
            if(fadeIn>0f){
                p.setTextSize(w*0.017f); // v3.2.2 callsign diperkecil
                p.setTypeface(android.graphics.Typeface.create(
                    "sans-serif-medium",android.graphics.Typeface.NORMAL));
                p.setTextAlign(dir>0?Paint.Align.RIGHT:Paint.Align.LEFT);
                float lx=x-dir*(pw*0.58f+w*0.010f), ly=y-h*0.010f;
                p.setColor(alpha(0xFF10202E,(int)((day?120:150)*fadeIn)));
                c.drawText(call,lx+1.5f,ly+1.5f,p); // bayangan tipis
                p.setColor(alpha(day?0xFFFFFFFF:0xFFDCE9FF,(int)(225*fadeIn)));
                c.drawText(call,lx,ly,p);
                p.setTextAlign(Paint.Align.LEFT);
            }
        }
    }

    private void drawPlaneShape(Canvas c,float x,float y,float s,float dir,
            int type,int seed,boolean day,long nowMs){
        int[] tails={0xFFD63A2F,0xFF1F6FD6,0xFF0E9A8B,0xFFF28C28,0xFF7A4FD0};
        int tail=tails[Math.abs(seed)%tails.length];
        int bodyC=day?0xFFF7FAFF:0xFFC3D2E8;
        float pitch=(float)Math.sin(nowMs/2600.0)*1.6f;
        c.save(); c.translate(x,y); c.scale(dir,1f); c.rotate(pitch);
        p.setStyle(Paint.Style.FILL);
        // ekor tegak berwarna maskapai
        Path fin=new Path();
        fin.moveTo(-s*0.86f,-s*0.06f); fin.lineTo(-s*1.06f,-s*0.52f);
        fin.lineTo(-s*0.78f,-s*0.52f); fin.lineTo(-s*0.58f,-s*0.08f);
        fin.close(); p.setColor(tail); c.drawPath(fin,p);
        // ekor mendatar
        Path stab=new Path();
        stab.moveTo(-s*0.80f,s*0.02f); stab.lineTo(-s*1.02f,s*0.30f);
        stab.lineTo(-s*0.82f,s*0.30f); stab.lineTo(-s*0.62f,s*0.06f);
        stab.close(); p.setColor(alpha(bodyC,235)); c.drawPath(stab,p);
        // badan
        Path fus=new Path();
        fus.moveTo(s*1.12f,0f);
        fus.quadTo(s*0.92f,-s*0.20f,s*0.45f,-s*0.21f);
        if(type==4)fus.quadTo(s*0.30f,-s*0.40f,s*0.02f,-s*0.34f); // bonggol kargo
        fus.lineTo(-s*0.72f,-s*0.16f);
        fus.quadTo(-s*0.96f,-s*0.10f,-s*0.94f,s*0.02f);
        fus.quadTo(-s*0.60f,s*0.20f,s*0.10f,s*0.21f);
        fus.quadTo(s*0.80f,s*0.20f,s*1.12f,0f);
        fus.close(); p.setColor(bodyC); c.drawPath(fus,p);
        // garis warna perut + jendela
        p.setColor(tail);
        c.drawRect(-s*0.66f,s*0.10f,s*0.72f,s*0.16f,p);
        p.setColor(alpha(day?0xFF33506E:0xFFFFD98A,230));
        for(int i=0;i<7;i++)
            c.drawCircle(s*(0.62f-i*0.17f),-s*0.07f,Math.max(1.1f,s*0.028f),p);
        // sayap menyapu + mesin / baling-baling
        Path wing=new Path();
        wing.moveTo(s*0.18f,s*0.10f); wing.lineTo(-s*0.34f,s*0.62f);
        wing.lineTo(-s*0.52f,s*0.62f); wing.lineTo(-s*0.22f,s*0.12f);
        wing.close(); p.setColor(alpha(bodyC,242)); c.drawPath(wing,p);
        if(type==2||type==3){ // baling-baling berputar (kabur gerak)
            float bx=type==3?s*1.16f:s*0.02f, by=type==3?0f:s*0.34f;
            p.setColor(alpha(0xFF2A3644,150));
            c.drawOval(new RectF(bx-s*0.05f,by-s*0.44f,bx+s*0.05f,by+s*0.44f),p);
            p.setColor(alpha(0xFF2A3644,255));
            c.drawCircle(bx,by,Math.max(1.4f,s*0.05f),p);
        }else{
            int engines=(type==1||type==4)?2:1;
            for(int i=0;i<engines;i++){
                float ex=-s*(0.02f+i*0.24f), ey=s*(0.34f+i*0.13f);
                p.setColor(alpha(0xFFD8E2EE,255));
                c.drawRoundRect(new RectF(ex-s*0.15f,ey-s*0.08f,
                    ex+s*0.13f,ey+s*0.09f),s*0.07f,s*0.07f,p);
                p.setColor(alpha(0xFF2A3644,255));
                c.drawCircle(ex+s*0.13f,ey,Math.max(1.2f,s*0.045f),p);
            }
        }
        // lampu navigasi: merah kiri, hijau kanan, strobe putih kelip
        if(!day){
            p.setColor(0xFFFF4A3C);
            c.drawCircle(-s*0.40f,s*0.60f,Math.max(1.6f,s*0.05f),p);
            if(Math.sin(nowMs/650.0)>0.88){
                p.setColor(0xFFFFFFFF);
                c.drawCircle(-s*0.95f,-s*0.04f,Math.max(1.8f,s*0.06f),p);
            }
            if(Math.sin(nowMs/1100.0)>0.55){
                p.setColor(alpha(0xFFFF4A3C,220));
                c.drawCircle(0f,-s*0.24f,Math.max(1.6f,s*0.05f),p);
            }
        }
        c.restore();
    }

    /** v3.4.9 pesawat flat Sailfish sangat bagus tidak realistis tapi
     *  nyambung: badan gradasi, sayap jauh/dekat menyapu, ekor aksen,
     *  jendela, garis perut, mesin, kokpit, pendaran lembut. */
    private void drawPlaneFlat(Canvas c,float x,float y,float s,float dir,
            int type,int seed,boolean day,long nowMs){
        int[] tails={0xFFD63A2F,0xFF1F6FD6,0xFF0E9A8B,0xFFF28C28,0xFF7A4FD0};
        int tail=tails[Math.abs(seed)%tails.length];
        int bodyTop=day?0xFFFFFFFF:0xFFD7E4F4;
        int bodyBot=day?0xFFB9CFE4:0xFF7E97B8;
        float pitch=(float)Math.sin(nowMs/4200.0)*0.9f
            +gustNoise(nowMs,seed)*0.35f; // goyang hembusan sangat halus
        float bob=(float)Math.sin(nowMs/3100.0+seed)*s*0.05f;
        drawSoftGlow(c,x,y+bob,s*1.15f,day?0xFFFFFFFF:0xFFBFD6F2,
            day?0.16f:0.22f);
        c.save(); c.translate(x,y+bob); c.scale(dir,1f); c.rotate(pitch);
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
        int winN=type==1||type==4?10:type==2||type==3?4:8;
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

    /** v3.4.9 roket + helikopter sesekali: masing-masing SEKALI per
     *  2 jam (roket di awal siklus, heli 1 jam sesudahnya), arah
     *  bergantian. Simulasi "Roket & heli" siklus 36 dtk. */
    private void drawSkyVehicles(Canvas c,int w,int h,long nowMs,
                                 boolean day,int weatherCode){
        drawSkyVehicles(c,w,h,nowMs,day,weatherCode); // v3.4.9 + roket/heli 2 jam sekali
        if(simPlane==2)return;
        boolean storm=weatherCode>=95||weatherCode==65
            ||weatherCode==67||weatherCode==82;
        if(storm)return;
        double rocketP=-1, heliP=-1; boolean flip=false;
        if(simPlane==3){
            double cyc=(nowMs%36000L)/1000.0;
            if(cyc<18)rocketP=cyc/18.0; else heliP=(cyc-18)/18.0;
            flip=((nowMs/36000L)%2L)==1L;
        }else{
            long cyc=nowMs%7_200_000L; // 2 jam
            flip=((nowMs/7_200_000L)%2L)==1L;
            if(cyc<50_000L)rocketP=cyc/50_000.0;
            else if(cyc>=3_600_000L&&cyc<3_655_000L)
                heliP=(cyc-3_600_000L)/55_000.0;
        }
        if(rocketP>=0&&effCloud()<=85)drawRocket(c,w,h,nowMs,rocketP,flip,day);
        if(heliP>=0&&weatherCode<51)drawHelicopter(c,w,h,nowMs,heliP,flip,day);
    }
    private void drawRocket(Canvas c,int w,int h,long nowMs,double prog,
                            boolean flip,boolean day){
        double e=prog*prog*(3-2*prog); // akselerasi halus
        float dir=flip?-1f:1f;
        float x=(float)(flip?0.86-0.62*e:0.14+0.62*e)*w;
        float y=(float)(0.72-0.86*Math.pow(e,1.25))*h;
        float s=w*0.044f;
        // v3.5.6 jejak asap TIPIS keabu-abuan di belakang ekor saja,
        // tidak lagi menelan badan roket (dulu gumpalan putih besar)
        for(int i=1;i<=10;i++){
            double back=i/10.0;
            float tx=x-dir*(float)(s*1.15+back*w*0.055);
            float ty=y+(float)(s*1.55+back*h*0.055)
                +(float)(Math.sin(nowMs/900.0+i*1.3)*w*0.003*back);
            drawSoftGlow(c,tx,ty,s*(0.30f+0.55f*(float)back),
                day?0xFFDCE6EF:0xFFAFC4DC,(float)(0.20*(1-back)));
        }
        c.save(); c.translate(x,y); c.rotate(dir*34f);
        p.setStyle(Paint.Style.FILL);
        // api gradasi berkedip
        float fl=0.85f+0.30f*(float)Math.sin(nowMs/47.0)
                +0.12f*gustNoise(nowMs,3);
        Path flame=new Path();
        flame.moveTo(-s*0.42f,s*1.05f);
        flame.quadTo(0,s*(1.05f+1.5f*fl),s*0.42f,s*1.05f);
        flame.close();
        p.setShader(new LinearGradient(0,s,0,s*2.6f,
            0xFFFFE9A8,0x00FF7A3C,Shader.TileMode.CLAMP));
        c.drawPath(flame,p); p.setShader(null);
        // inti api kuning terang di tengah semburan
        Path core=new Path();
        core.moveTo(-s*0.20f,s*1.08f);
        core.quadTo(0,s*(1.08f+0.85f*fl),s*0.20f,s*1.08f);
        core.close();
        p.setColor(alpha(0xFFFFE9A8,235)); c.drawPath(core,p);
        // sirip merah besar bertepi gelap, jelas bentuk roket
        p.setColor(0xFFD63A2F);
        Path f1=new Path();
        f1.moveTo(-s*0.40f,s*0.30f); f1.lineTo(-s*1.08f,s*1.22f);
        f1.lineTo(-s*0.38f,s*1.14f); f1.close(); c.drawPath(f1,p);
        Path f2=new Path();
        f2.moveTo(s*0.40f,s*0.30f); f2.lineTo(s*1.08f,s*1.22f);
        f2.lineTo(s*0.38f,s*1.14f); f2.close(); c.drawPath(f2,p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.5f,s*0.045f));
        p.setColor(alpha(0xFF7E1F18,200));
        c.drawPath(f1,p); c.drawPath(f2,p);
        p.setStyle(Paint.Style.FILL);
        // badan putih gradasi + hidung merah
        Path body=new Path();
        body.moveTo(0,-s*1.55f);
        body.quadTo(s*0.48f,-s*0.85f,s*0.44f,s*0.10f);
        body.lineTo(s*0.40f,s*1.10f); body.lineTo(-s*0.40f,s*1.10f);
        body.lineTo(-s*0.44f,s*0.10f);
        body.quadTo(-s*0.48f,-s*0.85f,0,-s*1.55f);
        body.close();
        p.setShader(new LinearGradient(-s*0.5f,0,s*0.5f,0,
            day?0xFFFFFFFF:0xFFD7E4F4,day?0xFFB9CFE4:0xFF7E97B8,
            Shader.TileMode.CLAMP));
        c.drawPath(body,p); p.setShader(null);
        c.save(); c.clipPath(body);
        p.setColor(0xFFD63A2F); c.drawRect(-s,-s*1.6f,s,-s*0.95f,p);
        p.setColor(0xFF0E9A8B); c.drawRect(-s,s*0.62f,s,s*0.80f,p);
        c.restore();
        // garis tepi badan + nosel gelap: siluet roket terbaca jelas
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.5f,s*0.05f));
        p.setColor(alpha(day?0xFF3A5A78:0xFF22364E,215));
        c.drawPath(body,p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF2A3644);
        Path nozzle=new Path();
        nozzle.moveTo(-s*0.30f,s*1.08f); nozzle.lineTo(s*0.30f,s*1.08f);
        nozzle.lineTo(s*0.42f,s*1.30f); nozzle.lineTo(-s*0.42f,s*1.30f);
        nozzle.close(); c.drawPath(nozzle,p);
        // jendela teal
        p.setColor(0xFF12384A);
        c.drawCircle(0,-s*0.35f,s*0.24f,p);
        p.setColor(alpha(0xFF9FE8F2,235));
        c.drawCircle(0,-s*0.35f,s*0.175f,p);
        p.setColor(alpha(0xFFFFFFFF,220));
        c.drawCircle(-s*0.05f,-s*0.41f,s*0.05f,p);
        c.restore();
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
            case "OTHER": return new float[]{7,0.905f,0.20f,0.58f,0.24f,340f}; // v2.9.5 tidak menabrak karang
            default:      return null;
        }
    }
    private void drawBoat(Canvas c,int w,int h,long nowMs,float t,double elev,
                          int weatherCode,String key){
        float[] sp=boatSpec(key);
        if(sp==null)return;
        // hujan deras/badai: kapal berlindung (sama seperti burung/pesawat)
        if(weatherCode==65||weatherCode==67||weatherCode==82||weatherCode>=95)return;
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
                sailP.lineTo(mastX+0.27f*s,-0.13f*s);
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
            roof.quadTo(-0.03f*s,-0.27f*s,0.28f*s,-0.19f*s);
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
        if(w>0&&h>0){ targetW=w; targetH=h; } // v2.4: sampling decode aset
        // v2.9.5 anti-ghosting: Paint dipakai ulang antarframe; alpha/
        // shader/mask sisa frame lalu membuat langit tidak opak dan
        // frame lama tembus (jejak magpie/pesawat/awan berderet).
        p.reset(); p.setAntiAlias(true); p.setFilterBitmap(true);
        p.setAlpha(255); p.setStyle(Paint.Style.FILL);
        c.drawColor(0xFF0A1626); // bersihkan surface opak tiap frame
        Calendar cal=Calendar.getInstance(); // zona waktu setempat perangkat
        cal.setTimeInMillis(nowMs);
        double hour=cal.get(Calendar.HOUR_OF_DAY)+cal.get(Calendar.MINUTE)/60.0
                   +cal.get(Calendar.SECOND)/3600.0;
        if(overrideHour>=0)hour=overrideHour%24.0;
        double lat=Weather.lat(ctx), lon=Weather.lon(ctx);
        double[] st=sunTimes(cal,lat,lon); double sunrise=st[0],sunset=st[1];
        int srMin=Weather.sunriseMin(ctx), ssMin=Weather.sunsetMin(ctx);
        if(srMin>0&&ssMin>srMin){ sunrise=srMin/60.0; sunset=ssMin/60.0; } // dari cuaca setempat
        // v3.6.1 musim per scene: KR/JP bulan kalender negaranya,
        // Mercusuar lintang/bulan lokasi asli.
        java.util.Calendar sceneCal=Weather.sceneCalendar(effCountry());
        String season=simSeason!=null?simSeason
            :Weather.sceneSeasonKey(effCountry(),lat,
                sceneCal.get(Calendar.MONTH)+1);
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
        // v2.7.12: faktor cuaca dismoothing eksponensial ~2,5 dtk agar
        // awan gelap/hujan/petir masuk-keluar bertahap, tidak mendadak.
        {
            float tCloud=cloudy?1f:(weatherCode==2||effCloud()>40?0.45f:0f);
            float tRain=((weatherCode>=51&&weatherCode<=67)||(weatherCode>=80&&weatherCode<=82)||weatherCode>=95)?1f:0f;
                // v3.5.8 hujan intensitas tinggi (63/81 sedang-tinggi
                // sebagian, 65/67/82/95 penuh) -> kelep guntur difus
                float tStorm=(weatherCode>=95||weatherCode==65||weatherCode==67||weatherCode==82)?1f
                        :(weatherCode==63||weatherCode==81)?0.55f:0f;
            float tFog=(weatherCode==45||weatherCode==48)?1f:0f;
            if(smoothCloudF<0){ smoothCloudF=tCloud; smoothRainF=tRain; smoothStormF=tStorm; smoothFogF=tFog; }
            else{
                double dt=Math.max(0,Math.min(4000,nowMs-lastSmoothMs));
                double k=1.0-Math.exp(-dt/2500.0);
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
                double wKmh=Weather.windSpeed(ctx);
                double wDir=Math.toRadians(Weather.windDir(ctx));
                float tx=(float)-Math.sin(wDir), ty=(float)Math.cos(wDir);
                double tTemp=Weather.temp(ctx);
                int tHum=Weather.humidity(ctx);
                double tVis=Weather.visibilityKm(ctx);
                int cl=Weather.cloudLow(ctx), cm=Weather.cloudMid(ctx),
                    ch=Weather.cloudHigh(ctx);
                if(smoothWindKmh<0){
                    smoothWindKmh=(float)wKmh; smoothWindX=tx; smoothWindY=ty;
                    smoothTempF=(float)tTemp;
                    smoothHumidF=tHum>=0?tHum:65f;
                    smoothVisKm=tVis>0?(float)tVis:20f;
                    smoothCloudLow=cl>=0?cl/100f:Math.max(0f,smoothCloudF);
                    smoothCloudMid=cm>=0?cm/100f:Math.max(0f,smoothCloudF)*0.7f;
                    smoothCloudHigh=ch>=0?ch/100f:Math.max(0f,smoothCloudF)*0.4f;
                }else{
                    smoothWindKmh+=(float)((wKmh-smoothWindKmh)*(1.0-Math.exp(-dtS/1.4)));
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
        ColorFilter cf=seasonFilter(season,cloudy,elev);
        if(mode!=null&&!mode.equals("auto")){
            shown=mode;
            drawAmbience(c,bmp(mode,w),w,h,par,nowMs,255,cf,mode);
            if(mode.startsWith("element-water"))waterWeight=1f;
            if(nightF>0&&!mode.startsWith("element-water")){
                p.setColor(alpha(0xFF0A1E3C,(int)(52*nightF))); c.drawRect(0,0,w,h,p);}
        }else{
            // v1.7 SATU gambar yang sama siang & malam: pemandangan tetap,
            // matahari berjalan naik-turun, malam diganti bulan berjalan.
            // Tidak ada lagi siang hutan / malam danau berganti gambar.
            shown="scene";
            long effMsScene=nowMs;
            if(overrideHour>=0){
                double realHour=cal.get(Calendar.HOUR_OF_DAY)
                    +cal.get(Calendar.MINUTE)/60.0+cal.get(Calendar.SECOND)/3600.0;
                effMsScene=nowMs+(long)((overrideHour-realHour)*3600000.0);
            }
            drawOneScene(c,w,h,nowMs,hour,sunrise,sunset,season,cloudy,weatherCode,effMsScene);
            waterWeight=nightF; // bintang hanya saat malam
        }
        if(smoothCloudF>0.02f){ // v2.9.0 gelapan mendung bergradasi 5-stop + dither
            int ca=(int)(46*smoothCloudF);
            p.setDither(true);
            p.setShader(new LinearGradient(0,0,0,h,
                new int[]{alpha(0xFF2B3846,ca),alpha(0xFF35434F,(int)(ca*0.8f)),
                    alpha(0xFF46525E,(int)(ca*0.55f)),alpha(0xFF5B6B78,(int)(ca*0.30f)),
                    alpha(0xFF93A3AD,0)},
                new float[]{0f,0.28f,0.52f,0.74f,1f},Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h,p); p.setShader(null); p.setDither(false);
        }
        if(smoothFogF>0.02f){ // v2.9.0 kabut 3 pita, alpha fade atas-bawah
            float[] bandY={0.44f,0.60f,0.76f};
            for(int i=0;i<3;i++){
                float y0=h*(bandY[i]-0.11f), y1=h*(bandY[i]+0.11f);
                int fa=(int)((52-i*9)*smoothFogF);
                p.setDither(true);
                p.setShader(new LinearGradient(0,y0,0,y1,
                    new int[]{alpha(0xFFD8E2E6,0),alpha(0xFFD8E2E6,fa/2),
                        alpha(0xFFE4ECEE,fa),alpha(0xFFD8E2E6,fa/2),alpha(0xFFD8E2E6,0)},
                    new float[]{0f,0.30f,0.52f,0.74f,1f},Shader.TileMode.CLAMP));
                c.drawRect(0,y0,w,y1,p); p.setShader(null); p.setDither(false);
                drawWisp(c,w*0.5f,h*bandY[i],w*0.98f,h*0.026f,0xFFEAF2F4,(int)(30*smoothFogF));
            }
        }
        // Bintang malam JELAS elegan (keluhan pengguna: tidak kelihatan).
        // Cuaca hanya meredupkan, tidak menghapus: lantai visibilitas
        // 0.35, jadi gerimis/mendung pun bintang tetap terbaca lembut.
        float starVis;
        if(weatherCode==0)starVis=1f; else if(weatherCode==1)starVis=0.9f;
        else if(weatherCode==2)starVis=0.72f; else if(weatherCode==3)starVis=0.52f;
        else if(weatherCode==45||weatherCode==48)starVis=0.42f;
        else if(weatherCode>=51&&weatherCode<=57)starVis=0.55f;
        else if(weatherCode>=95)starVis=0.38f; else starVis=0.6f;
        int ccStar=effCloud();
        if(ccStar>75)starVis=Math.max(0.40f,starVis*0.72f);
        else if(ccStar>=0)starVis*=1f-0.30f*(ccStar/100f);
        float starA=clamp01((-elev-0.03)/0.28)*Math.max(0.35f,starVis); // siang 0%
        if(starA>0.02f){
            long effMs=nowMs;
            if(overrideHour>=0){ // slider/simulasi ikut menggeser langit asli
                double realHour=cal.get(Calendar.HOUR_OF_DAY)
                    +cal.get(Calendar.MINUTE)/60.0+cal.get(Calendar.SECOND)/3600.0;
                effMs=nowMs+(long)((overrideHour-realHour)*3600000.0);
            }
            double lst=lstHours(effMs,lon);
            double latR=Math.toRadians(lat);
            float parX=0f; // v2.7.3 parallax sentuh/geser dibuang total
            // Bima Sakti tipis diagonal, bergeser pelan mengikuti LST
            float mwShift=(float)((lst%24.0)/24.0-0.5)*w*0.35f;
            for(int i=0;i<7;i++){
                float fx=i/6f;
                drawWisp(c,w*(0.08f+0.84f*fx)+mwShift,h*(0.46f-0.34f*fx),
                         w*0.42f,h*0.030f,0xFFDCE9F8,(int)(17*starA));
            }
            // medan bintang latar deterministik, berputar mengikuti jam
            float fieldShift=(float)(((lst*15.0)%360.0)/360.0)*w;
            for(int i=0;i<190;i++){
                double h1=Math.abs(Math.sin(i*127.1)*43758.5453)%1.0;
                double h2=Math.abs(Math.sin(i*311.7)*12543.123)%1.0;
                double h3=Math.abs(Math.sin(i*74.7)*9876.543)%1.0;
                float sx=(float)(((h1*w+fieldShift*(0.35+0.65*h3))%(w+24))-12)+parX;
                float sy=(float)(h2*h*0.60f);
                // v3.4.9 scintillation: kelip lebih kuat dekat horizon
                // & saat angin kencang, tenang di zenit
                float horiz=1f-(sy/(h*0.60f));
                float twAmp=0.10f+0.30f*horiz*(0.5f+windFactor());
                float tw=1f-twAmp+twAmp*(float)Math.sin(
                    nowMs/(1500.0+3200.0*(1f-horiz))+i*2.17)
                    +0.06f*gustNoise(nowMs,i);
                int col=STAR_COLORS[i%4];
                p.setColor(alpha(col,(int)((46+118*h3)*starA*tw)));
                float rr=(float)(0.9+1.5*h3)*(w/1080f);
                c.drawCircle(sx,sy,Math.max(0.9f,rr),p);
            }
            // bintang katalog nyata (RA/Deklinasi) menurut LST + lintang
            float[] starX=new float[STARS.length], starY=new float[STARS.length];
            boolean[] starOn=new boolean[STARS.length];
            for(int i=0;i<STARS.length;i++){
                double ha=(lst-STARS[i][0])*15.0;
                while(ha>180)ha-=360; while(ha<-180)ha+=360;
                double decR=Math.toRadians(STARS[i][1]);
                double sinAlt=Math.sin(decR)*Math.sin(latR)
                    +Math.cos(decR)*Math.cos(latR)*Math.cos(Math.toRadians(ha));
                double alt=Math.toDegrees(Math.asin(Math.max(-1,Math.min(1,sinAlt))));
                if(alt<1.0)continue;
                float sx=(float)(0.5-ha/190.0)*w+parX;
                float sy=(float)(0.60-alt/105.0)*h;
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
                p.setColor(alpha(col,(int)(245*starA*bright*tw)));
                c.drawCircle(sx,sy,rr,p);
                if(mag<0.6){ // kilau silang tipis elegan
                    p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
                    p.setStrokeWidth(Math.max(1f,w*0.0012f));
                    p.setColor(alpha(col,(int)(110*starA*tw)));
                    float arm=rr*3.4f;
                    c.drawLine(sx-arm,sy,sx+arm,sy,p);
                    c.drawLine(sx,sy-arm,sx,sy+arm,p);
                    p.setStyle(Paint.Style.FILL);
                }
            }
            // garis rasi tipis: Biduk (Ursa Major) + Orion
            int[][] constel={{21,22},{22,23},{23,24},{24,21},{24,25},{25,26},{26,27},
                {7,17},{17,18},{18,19},{19,20},{20,5},{7,18},{20,17}};
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(Math.max(1f,w*0.0011f));
            p.setColor(alpha(0xFFBFD6F2,(int)(52*starA)));
            for(int[] e:constel){
                if(starOn[e[0]]&&starOn[e[1]])
                    c.drawLine(starX[e[0]],starY[e[0]],starX[e[1]],starY[e[1]],p);
            }
            p.setStyle(Paint.Style.FILL);
            drawShootingStar(c,w,h,nowMs,starA,weatherCode);
        }
        // Terang mengikuti tinggi matahari setempat secara halus;
        // tanpa cakram/glow yang berjalan melintasi layar.
        if(mode!=null&&!mode.equals("auto")){
            float dim=cloudy?0.4f:1f;
            int a=(int)(30*dim*Math.max(0.15,Math.min(1,(elev+0.3)/1.2)));
            int col=sunIsDay?0xFFFFE3A3:0xFFDCE9FF;
            p.setShader(new LinearGradient(0,0,0,h*0.6f,
                new int[]{alpha(col,a),alpha(col,0)},null,Shader.TileMode.CLAMP));
            c.drawRect(0,0,w,h*0.6f,p); p.setShader(null);
        }
        // musim setempat: partikel & tint halus
        String effKey=effCountry();
        boolean fourSeason=effKey.equals("KR")||effKey.equals("JP");
        if((season.equals("spring")||season.equals("autumn"))&&!fourSeason){
            int col=season.equals("spring")?0xFFFFC7D9:0xFFFF9A4D;
            for(int i=0;i<8;i++){ // v3.4.9 sesekali 4 jam, pelan banget
                float ph=leafFallPhase(nowMs,i);
                if(ph<0)continue;
                float x=w*(0.05f+0.86f*((i*37)%10)/10f)
                    +(float)Math.sin(nowMs/5000.0+i*1.7)*w*0.03f;
                float y=h*(0.10f+0.74f*ph);
                p.setColor(alpha(col,42+(i%4)*16));
                c.save(); c.translate(x,y); c.rotate((nowMs/28f+i*37)%360);
                c.drawOval(new RectF(-w*0.007f,-w*0.0035f,w*0.007f,w*0.0035f),p);
                c.restore();
            }
        }else if(season.equals("summer")||season.equals("dry")){
            p.setColor(alpha(0xFFFFD98A,season.equals("dry")?16:12)); c.drawRect(0,0,w,h,p);
            for(int i=0;i<36;i++){
                float x=((i*97.1f+nowMs*0.006f)%(w+40))-20;
                float y=((i*71.9f+(float)Math.sin(nowMs/1500.0+i)*18)%h);
                p.setColor(alpha(0xFFFFF2C4,(int)((36+(i%4)*14)*(1f-nightF)))); // pollen siang saja
                c.drawCircle(x,y,(1.1f+(i%3)*0.7f)*(w/1080f),p);
            }
        }else if(season.equals("winter")){
            p.setColor(alpha(0xFFBFD9F2,22)); c.drawRect(0,0,w,h,p);
            // tanah bersalju musim dingin: hanya darat KR/JP, mulai
            // rendah & tipis agar tidak mencuci laut/pohon (audit v2.9.5)
            if(fourSeason){
                p.setShader(new LinearGradient(0,h*0.84f,0,h,
                    new int[]{alpha(0xFFE8F2FA,0),alpha(0xFFE8F2FA,day?58:34)},
                    null,Shader.TileMode.CLAMP));
                c.drawRect(0,h*0.84f,w,h,p); p.setShader(null);
            }
            boolean snowing=(weatherCode>=71&&weatherCode<=77)||weatherCode==85||weatherCode==86;
            if(false)for(int i=0;i<46;i++){ // v2.7.11 tanpa titik jatuh saat cerah
                float x=((i*83.7f+(float)Math.sin(nowMs/1300.0+i)*16)%(w+40))-20;
                float y=((i*107.3f+nowMs*0.006f*(1+(i%3)*0.2f))%h);
                p.setColor(alpha(0xFFFFFFFF,34+(i%4)*13));
                c.drawCircle(x,y,(1.0f+(i%3)*0.8f)*(w/1080f),p);
            }
        }else if(season.equals("rainy")){
            p.setColor(alpha(0xFF2E5E52,15)); c.drawRect(0,0,w,h,p);
        }
        // awan tipis elegan: helai pipih bertepi pudar, melayang
        // sangat perlahan (menit). v2.0 membuang oval besar bertepi
        // keras v1.8/v1.9 yang ditandai pengguna ("ini apa wkwkw").
        int cloudPct=effCloud();
        if(smoothCloudF>0.03f){
            int bands=5;
            int col=day?(smoothCloudF>0.6f?0xFFC3CED6:0xFFFFFFFF):0xFF8FA2B5;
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
                int a=(int)((10+84*Math.max(lw,smoothCloudF*0.55f))
                    *(1f-i*0.10f)); // v3.4.9 alpha per lapisan awan
                for(int k=0;k<3;k++){
                    float cx=drift+w*(k*0.27f+((i*37+k*13)%10)*0.011f);
                    float len=w*(0.36f+0.09f*((i+k)%3));
                    float thick=h*((0.009f+0.020f*lw)+0.004f*((i+2*k)%3));
                    float cy=y+(k-1)*h*0.017f;
                    // salinan tiling -1,5w: wrap mulus tanpa pop
                    for(float copy=0f;copy>=-1.5f;copy-=1.5f){
                        float ccx=cx+copy*w;
                        if(ccx<-0.55f*w||ccx>1.55f*w)continue;
                        drawWisp(c,ccx,cy,len*1.25f,thick,col,
                                 Math.max(0,a-k*4));
                        // inti helai sedikit lebih terang, tetap tipis
                        drawWisp(c,ccx,cy-h*0.003f,len*0.7f,thick*0.55f,
                                 col,Math.max(0,a-k*4)/2);
                    }
                }
            }
        }
        // cuaca setempat — halus
        boolean rain=smoothRainF>0.03f;
        double rainMm=Weather.rainNextHour(ctx);
        if(!rain&&rainMm>0.05&&simCloud==-999){ // bukan saat simulasi cerah // nowcast: hujan mulai dalam 60 menit
            int n=(int)Math.max(8,Math.min(30,8+rainMm*14));
            p.setStrokeWidth(Math.max(1f,w*0.0016f));
            p.setStrokeCap(Paint.Cap.ROUND);p.setStyle(Paint.Style.STROKE);
            for(int i=0;i<n;i++){
                float x=((i*173.7f+nowMs*(0.006f+0.02f*windFactor()*windEast()))%(w+60))-30;
                if(x<-30)x+=w+60;
                float y=((i*231.3f+nowMs*0.05f)%h);
                p.setColor(alpha(0xFFD8F2FF,40+(i%3)*12));
                c.drawLine(x,y,x-w*(0.004f+0.02f*windFactor()*windEast()),y+h*0.010f,p);
            }
            p.setStyle(Paint.Style.FILL);
        }
        // v3.5.2: musim sakura (semi) TIDAK ada salju jatuh/nuansa
        // salju dingin, apa pun kode cuaca/suhunya — yang jatuh hanya
        // kelopak sakura merah muda (drawV26Extras). Tudung salju
        // puncak Fuji tetap (itu gunungnya). Salju hanya musim dingin.
        boolean snow=!season.equals("spring")
            &&((weatherCode>=71&&weatherCode<=77)||weatherCode==85||weatherCode==86);
        if(rain){
            boolean drizzle=weatherCode>=51&&weatherCode<=57;
            boolean heavy=weatherCode==65||weatherCode==67||weatherCode==82||weatherCode>=95;
            int n=Math.max(3,(int)((drizzle?25:heavy?78:42)*smoothRainF)); // v3.0.0 hujan lebat rapat
            p.setStrokeWidth(Math.max(1f,w*0.0016f));
            p.setStrokeCap(Paint.Cap.ROUND);p.setStyle(Paint.Style.STROKE);
            for(int i=0;i<n;i++){
                float x=((i*173.7f+nowMs*0.012f)%(w+60))-30;
                float y=((i*231.3f+nowMs*(drizzle?0.045f:0.085f))%h); // jatuh sangat pelan
                p.setColor(alpha(0xFFD8F2FF,(int)((52+(i%3)*12)*smoothRainF)));
                c.drawLine(x,y,x-w*(0.004f+0.025f*windFactor()*windEast()),y+h*(drizzle?0.008f:0.014f),p);
            }
            p.setStyle(Paint.Style.FILL);
        }
        // Tahap 2.4: bersalju, atau suhu <=0°C = nuansa salju dingin
        // (sangat samar bila langit cerah, lebih jelas saat presipitasi).
        if(snow||(tempC<=0.0&&!rain&&!season.equals("spring"))){
            int snowA=snow?72:30;
            for(int i=0;i<28;i++){ // 28 butir lembut (spesifikasi: ~25-35)
                float x=((i*167.3f+(float)Math.sin(nowMs/2400.0+i*1.7)*26)%(w+50))-25;
                float y=((i*197.7f+nowMs*0.007f*(1+(i%3)*0.25f))%h);
                p.setColor(alpha(0xFFFFFFFF,snowA+(i%5)*14));
                c.drawCircle(x,y,(1.3f+(i%4)*0.9f)*(w/1080f),p);
            }
        }
        if(smoothFogF>0.03f){
            for(int i=0;i<5;i++){
                float y=h*(0.48f+i*0.10f)+(float)Math.sin(nowMs/7000.0+i)*h*0.006f;
                drawWisp(c,w*0.5f,y,w*0.95f,h*0.030f,0xFFDCE8F0,(int)(26*smoothFogF));
            }
        }
        // v3.5.8: hujan intensitas tinggi -> cahaya guntur KELEP
        // DIFUS di langit (sheet lightning dari balik awan, kedip
        // ganda halus menerangi dasar awan), BUKAN sambaran petir
        // garis bercabang seperti kabel PLN.
        if(smoothStormF>0.04f){
            double cyc=(nowMs%8000L)/8000.0;
            double env=0;
            if(cyc<0.045)env=Math.sin(Math.PI*cyc/0.045);            // kilat pertama
            else if(cyc<0.075)env=0.35*Math.sin(Math.PI*(cyc-0.045)/0.030); // redup
            else if(cyc<0.135)env=0.8*Math.sin(Math.PI*(cyc-0.075)/0.060);  // kilat kedua
            if(env>0.02){
                float fx=w*(0.28f+0.44f*((nowMs/8000L)%3)/2f);
                float fy=h*0.16f;
                int fa=(int)(150*smoothStormF*env);
                // pendaran langit luas bergradasi, memudar ke horizon
                p.setDither(true);
                p.setShader(new LinearGradient(fx,fy,fx,h*0.78f,
                    new int[]{alpha(0xFFE9E4FF,(int)(fa*0.55f)),
                        alpha(0xFFDCE8F8,(int)(fa*0.30f)),
                        alpha(0xFFDCE8F8,(int)(fa*0.12f)),alpha(0xFFDCE8F8,0)},
                    new float[]{0f,0.36f,0.66f,1f},Shader.TileMode.CLAMP));
                c.drawRect(0,0,w,h*0.78f,p); p.setShader(null); p.setDither(false);
                // inti pendaran di balik awan atas: helai blur lebar
                drawWisp(c,fx,fy,w*0.85f,h*0.055f,0xFFF2EFFF,fa);
                drawWisp(c,fx-w*0.10f,fy+h*0.055f,w*0.62f,h*0.040f,0xFFDCD2FF,(int)(fa*0.75f));
                drawWisp(c,fx+w*0.14f,fy+h*0.115f,w*0.50f,h*0.032f,0xFFDCE8F8,(int)(fa*0.5f));
            }
        }
        // pesawat radar asli melintas sesekali di langit atas
        drawPlane(c,w,h,nowMs,day,weatherCode);
        // v3.1 z-order koreksi: pohon interaktif dulu, lentera batu
        // kanan foreground DI DEPAN pohon (di dalam drawJapanTrees),
        // baru magpie/blekok paling depan. Tanpa kartu info.
        if(effKey.equals("KR"))drawKoreaBranch(c,w,h,nowMs,season,nightF); // dahan hanya pojok kiri atas
        if(effKey.equals("JP"))drawJapanTrees(c,w,h,nowMs,season,nightF); // sakura musiman + lentera depan
        drawMagpieCrane(c,w,h,nowMs,hour,weatherCode,nightF);
        drawV26Extras(c,w,h,nowMs,hour,weatherCode,season,nightF);
        drawPlanets(c,w,h,nowMs,effMsForExtras(nowMs,overrideHour,cal),nightF);
        drawIssPass365(c,w,h,nowMs,nightF,weatherCode);
        int aqiNow=Weather.aqi(ctx);
        if(aqiNow>80){ // kabut asap kota mengikuti AQI live
            int ha=(int)Math.min(88,(aqiNow-80)*0.55);
            p.setShader(new LinearGradient(0,h*0.25f,0,h,
                new int[]{alpha(0xFF9A8F7A,0),alpha(0xFF9A8F7A,ha)},
                null,Shader.TileMode.CLAMP));
            c.drawRect(0,h*0.25f,w,h,p); p.setShader(null);
        }
        drawSailfishGrain(c,w,h,nowMs,nightF);
        drawHoliday(c,w,h,nowMs,hour,nightF);
        int dim=Weather.dimPercent(ctx);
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
            double mf=effMoonFraction(nowMs);
            String l2=Weather.sceneSeasonLabel(effCountry(),lat,sceneCal.get(Calendar.MONTH)+1)
                +" · "+moonPhaseNameFrac(mf)+" "
                +Math.round((1-Math.cos(2*Math.PI*mf))/2*100)+"%"
                +" · "+Weather.landscapeLabel(effCountry());
            p.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));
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
    }


    /** v3.4.8 halo bulan TIPIS: cincin 22 derajat sangat samar di
     *  langit malam lembap/berawan tipis (kristal es cirrus), hanya
     *  bila bulan cukup terang; hujan/badai/mendung pekat = hilang.
     *  Bukan lingkaran translusen kasar: pita radial bergradasi. */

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
                                 double elev,int weatherCode,String key){
        // (3) awan berlapis rendah/sedang/tinggi: helai patah-patah
        // tak beraturan per lapisan (v3.6.2 tanpa bentuk lonjong),
        // kecepatan drift mengikuti lapisan live.
        float[] layer={Math.max(0f,smoothCloudHigh),
                       Math.max(0f,smoothCloudMid),
                       Math.max(0f,smoothCloudLow)};
        float[] bandY={0.13f,0.27f,0.43f};
        int cloudCol=t>0.45f?0xFFFFFFFF:0xFFAFC4D8;
        for(int i=0;i<3;i++){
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
            *(1f-0.75f*Math.max(0f,Math.min(1f,smoothCloudF)));
        if(starDeep>0.03f){
            for(int i=0;i<90;i++){
                double h1=Math.abs(Math.sin(i*149.3)*43758.5453)%1.0;
                double h2=Math.abs(Math.sin(i*271.9)*12543.123)%1.0;
                double h3=Math.abs(Math.sin(i*83.1)*9876.543)%1.0;
                float tw=0.72f+0.28f*(float)Math.sin(nowMs/2600.0+i*2.39);
                p.setColor(alpha(STAR_COLORS[i%4],
                    (int)((18+44*h3)*starDeep*tw)));
                c.drawCircle((float)h1*w,(float)h2*h*0.58f,
                    Math.max(0.7f,(0.7f+0.9f*(float)h3)*(w/1080f)),p);
            }
        }
        // (6) transisi cuaca lebih natural: selubung gradasi sangat
        // tipis mengikuti faktor mendung/kabut/badai terhaluskan.
        float veil=Math.max(smoothCloudF*0.5f,
                    Math.max(smoothFogF*0.7f,smoothStormF*0.8f));
        if(veil>0.04f){
            int va=(int)(26*veil);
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
        float waterY=key.equals("JP")?0.912f:key.equals("KR")?0.962f:0.858f;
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
        if(key.equals("KR"))drawSuperKorea361(c,w,h,nowMs,t,elev,night,season);
        else if(key.equals("JP"))drawSuperJapan361(c,w,h,nowMs,t,elev,night,season);
        else drawSuperLighthouse361(c,w,h,nowMs,t,elev,night,season);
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
    private void drawSuperKorea361(Canvas c,int w,int h,long nowMs,float t,
                                   double elev,float night,String season){
        float dayF=0.35f+0.65f*t;
        rockFacets(c,w,h,0.04f,0.62f,0.665f,0.815f,34,dayF,11);      // 1
        pineDetail(c,w,h,0.02f,0.98f,0.825f,0.945f,44,dayF,23);      // 11
        // (10) jalan Korea tekstur batu: titik kerikil + tepi terang
        // mengikuti kurva S jalan berkelok yang sudah ada.
        float[][] path={{0.660f,0.882f},{0.560f,0.898f},{0.500f,0.918f},
                        {0.545f,0.940f},{0.470f,0.962f},{0.360f,0.982f}};
        for(int sgm=0;sgm<path.length-1;sgm++){
            for(int i=0;i<7;i++){
                float f=i/7f;
                float x=w*(path[sgm][0]+(path[sgm+1][0]-path[sgm][0])*f);
                float y=h*(path[sgm][1]+(path[sgm+1][1]-path[sgm][1])*f);
                double hh=Math.abs(Math.sin((sgm*7+i)*91.7)*43758.5)%1.0;
                p.setColor(alpha(i%2==0?0xFFFFFFFF:0xFF6B5B49,
                    (int)((26+30*hh)*dayF)));
                c.drawCircle(x+(float)(hh-0.5)*w*0.018f,y,
                    Math.max(0.9f,w*0.0018f),p);
            }
            superLine(c,w*path[sgm][0],h*(path[sgm][1]-0.004f),
                w*path[sgm+1][0],h*(path[sgm+1][1]-0.004f),
                0xFFFFF2DC,(int)(30*dayF),Math.max(0.9f,w*0.0015f));
        }
        // (12) apartemen jendela lebih hidup: variasi hangat/dingin
        // sangat kecil di sabuk gedung, menyala bertahap senja.
        if(night>0.03f){
            for(int i=0;i<36;i++){
                double h1=Math.abs(Math.sin(i*127.1)*43758.5453)%1.0;
                double h2=Math.abs(Math.sin(i*311.7)*12543.123)%1.0;
                float tw=0.75f+0.25f*(float)Math.sin(nowMs/5200.0+i*1.93);
                p.setColor(alpha(i%4==0?0xFFBFE0FF:0xFFFFD98A,
                    (int)(58*night*tw)));
                tmpRect.set(w*(0.045f+0.58f*(float)h1),
                    h*(0.745f+0.085f*(float)h2),
                    w*(0.045f+0.58f*(float)h1)+w*0.010f,
                    h*(0.745f+0.085f*(float)h2)+h*0.006f);
                c.drawRect(tmpRect,p);
            }
        }
        // (13) Namsan lampu lebih detail: rim dek + napas antena halus
        // (titik merah ujung tetap kelap-kelip sendiri seperti semula).
        if(night>0.03f){
            superLine(c,w*0.765f,h*0.486f,w*0.902f,h*0.486f,
                0xFFFFE3A8,(int)(64*night),Math.max(1.1f,h*0.0018f));
            superLine(c,w*0.8333f,h*0.285f,w*0.8333f,h*0.430f,
                0xFFFFF2DC,(int)(26*night),Math.max(0.9f,w*0.0016f));
            drawSoftGlow(c,w*0.8333f,h*0.4739f,w*0.045f,0xFFFFD98A,
                night*0.35f);
        }
        // (8) bayangan pohon/hutan lebih natural: kontak gelap tipis
        // di kaki hutan mengikuti arah matahari.
        if(elev>0.04){
            float dir=sunProg<0.5?1f:-1f;
            drawWisp(c,w*(0.50f+dir*0.03f),h*0.952f,w*0.92f,h*0.014f,
                0xFF10222E,(int)(30*dayF*(1f-Math.max(0f,smoothCloudF))));
        }
        if(season.equals("winter")){
            drawWinterTrees363(c,w,h,dayF,0.700f,0.962f,29);
            drawWinterSnow364(c,w,h,dayF);
            drawHeatingSmoke363(c,w,h,nowMs,dayF);
        }
        drawKoreaAnimals364(c,w,h,nowMs,dayF,night,season);
        drawDetailKorea365(c,w,h,nowMs,t,elev,night,season);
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
        if(vis<0.05f)return;
        p.setStyle(Paint.Style.FILL);
        if(season.equals("spring")){
            // Layang-layang: menyambar swoop — cepat saat menukik,
            // melambat saat menanjak (modulasi fase), badan banking
            // mengikuti kemiringan lintasan, kepakan berburst lalu
            // meluncur sayap menyapu ke belakang.
            for(int i=0;i<3;i++){
                double ph=(nowMs/16000.0+i/3.0)%1.0;
                double mph=ph+0.028*Math.sin(ph*Math.PI*2+i*1.7);
                float x=w*(0.05f+0.84f*(float)mph);
                double swoop=Math.sin(mph*Math.PI*4+i*2.1);
                double swoopD=Math.cos(mph*Math.PI*4+i*2.1);
                float y=h*(0.29f+0.10f*i)+(float)swoop*h*0.034f
                    +(float)Math.sin(mph*Math.PI*10+i)*h*0.006f;
                float tilt=(float)Math.max(-20,Math.min(20,swoopD*17));
                float edge=(float)Math.pow(Math.sin(Math.PI*ph),0.55);
                // glide envelope: burst kepak <-> meluncur, mulus
                double genv=0.5-0.5*Math.cos(nowMs/2100.0+i*2.4);
                float env=(float)(0.18+0.82*genv*genv);
                float flap=(float)Math.sin(nowMs/118.0+i*2.4)*env;
                float flapTip=(float)Math.sin(nowMs/118.0+i*2.4-0.85)*env;
                float sweep=(1f-env)*0.55f; // meluncur: sayap menyapu
                float s=w*0.028f;
                int a=(int)(225*vis*edge);
                if(a<=4)continue;
                c.save(); c.translate(x,y); c.rotate(tilt);
                // sayap sabit dua segmen: pangkal->siku->ujung (lag)
                for(int sg=-1;sg<=1;sg+=2){
                    float ex=sg*s*(0.85f-0.25f*sweep);
                    float ey=-s*(0.30f+0.62f*flap);
                    float tx=sg*s*(1.65f-0.45f*sweep);
                    float ty=-s*(0.28f+0.95f*flapTip);
                    superLine(c,0,0,ex,ey,0xFF24384E,a,
                        Math.max(1.7f,w*0.0042f));
                    superLine(c,ex,ey,tx,ty,0xFF24384E,a,
                        Math.max(1.3f,w*0.0032f));
                }
                p.setColor(alpha(0xFF2E4A66,a));
                tmpRect.set(-s*0.75f,-s*0.30f,s*0.85f,s*0.30f);
                c.drawOval(tmpRect,p);
                p.setColor(alpha(0xFFF2E8DC,a));
                tmpRect.set(-s*0.35f,s*0.02f,s*0.55f,s*0.30f);
                c.drawOval(tmpRect,p);
                p.setColor(alpha(0xFFB2543A,a)); // tenggorokan karat
                c.drawCircle(s*0.68f,-s*0.08f,Math.max(1.4f,s*0.20f),p);
                // ekor bercabang mengikuti banking (lag kecil)
                float tailLag=(float)Math.sin(nowMs/118.0+i*2.4-1.4)*env;
                superLine(c,-s*0.7f,0,-s*1.5f,s*(0.55f+0.14f*tailLag),
                    0xFF24384E,a,Math.max(1.3f,w*0.003f));
                superLine(c,-s*0.7f,0,-s*1.4f,-s*(0.20f+0.10f*tailLag),
                    0xFF24384E,a,Math.max(1.3f,w*0.003f));
                c.restore();
            }
        }else if(season.equals("summer")||season.equals("dry")){
            // Capung: hover-dart — melayang Lissajous pelan, sesekali
            // menyambar pendek (bump sin^2 mulus), badan miring
            // mengikuti arah gerak, sayap blur tembus cahaya stabil
            // (tanpa kedip alias), perut melengkung tertinggal.
            for(int i=0;i<3;i++){
                double t1=nowMs/2900.0+i*2.6, t2=nowMs/1700.0+i*1.3;
                double dartPh=(nowMs/7300.0+i*0.37)%1.0;
                double dart=Math.sin(Math.PI*Math.min(1.0,dartPh*2.2));
                dart=dartPh<0.45?dart*dart:0.0;
                float bx=w*(0.24f+0.24f*i)
                    +(float)(Math.sin(t1)*0.030+Math.sin(t2)*0.012)*w
                    +(float)dart*w*0.045f*(i%2==0?1f:-1f);
                float by=h*(0.925f+0.018f*i)
                    +(float)(Math.sin(nowMs/2300.0+i*3.1)*0.005
                            +Math.sin(nowMs/1100.0+i)*0.002)*h
                    -(float)dart*h*0.010f;
                float tilt=(float)(Math.cos(t1)*7+Math.cos(t2)*3);
                float s=w*0.024f;
                int a=(int)(215*vis);
                // shimmer sayap sangat pelan, bukan flicker per frame
                float shim=0.82f+0.18f*(float)Math.sin(nowMs/640.0+i*2.0);
                c.save(); c.translate(bx,by); c.rotate(tilt);
                p.setColor(alpha(0xFFDFF2FA,(int)(105*vis*shim)));
                for(int sg=-1;sg<=1;sg+=2){
                    tmpRect.set(sg<0?-s*2.1f:s*0.15f,-s*0.78f,
                                sg<0?-s*0.15f:s*2.1f,-s*0.10f);
                    c.drawOval(tmpRect,p);
                    tmpRect.set(sg<0?-s*1.8f:s*0.15f,s*0.08f,
                                sg<0?-s*0.15f:s*1.8f,s*0.66f);
                    c.drawOval(tmpRect,p);
                }
                // perut beruas melengkung tertinggal arah gerak
                float sway=(float)Math.sin(nowMs/1500.0+i*2.2)*s*0.22f;
                superLine(c,s*0.55f,-s*0.10f,-s*0.55f,s*0.10f+sway*0.4f,
                    i%2==0?0xFF1E7E8C:0xFFC2543A,a,
                    Math.max(1.9f,w*0.0048f));
                superLine(c,-s*0.55f,s*0.10f+sway*0.4f,
                    -s*1.75f,s*0.34f+sway,
                    i%2==0?0xFF1E7E8C:0xFFC2543A,a,
                    Math.max(1.5f,w*0.0038f));
                p.setColor(alpha(0xFF24384E,a));
                c.drawCircle(s*0.82f,-s*0.16f,
                    Math.max(1.8f,w*0.0042f),p);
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
                    c.restore();
                }
            }
        }
        // winter: sengaja tanpa binatang tambahan (gereja dibuang).
    }
    /** v3.6.3 pohon landscape musim dingin TIDAK hijau: selubung
     *  salju biru-putih di sabuk hutan + tudung salju di ujung tajuk
     *  pinus (chevron putih deterministik mengikuti baris pohon),
     *  makin rapat ke depan. Berlaku Korea/Jepang/Mercusuar. */
    private void drawWinterTrees363(Canvas c,int w,int h,float dayF,
                                    float y0,float y1,int seed){
        p.setDither(true);
        p.setShader(new LinearGradient(0,h*y0,0,h*y1,
            new int[]{alpha(0xFFDCEBF6,(int)(34*dayF)),
                      alpha(0xFFEAF4FB,(int)(86*dayF))},
            null,Shader.TileMode.CLAMP));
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
                if(h2<0.32)continue; // salju tidak di semua tajuk
                int a=(int)((52+58*fy)*dayF*(0.65+0.35*h2));
                // tudung salju: dua garis miring dari ujung tajuk
                superLine(c,x-tw/2f,y+th,x,y,0xFFF4FAFF,a,
                    Math.max(1.1f,w*0.0021f*(0.6f+fy)));
                superLine(c,x,y,x+tw/2f,y+th,0xFFE4F0FA,(int)(a*0.85f),
                    Math.max(1.1f,w*0.0021f*(0.6f+fy)));
                superLine(c,x-tw*0.30f,y+th*1.55f,x+tw*0.30f,y+th*1.55f,
                    0xFFF4FAFF,(int)(a*0.55f),
                    Math.max(1.1f,w*0.0024f*(0.6f+fy)));
            }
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
        // atap apartemen: x0,x1,y atap (cerobong di tengahnya)
        float[][] roofs={{0.020f,0.146f,0.683f},{0.180f,0.302f,0.670f},
                         {0.325f,0.425f,0.690f},{0.454f,0.574f,0.678f},
                         {0.600f,0.696f,0.702f}};
        for(int b=0;b<roofs.length;b++){
            float x0=w*roofs[b][0], x1=w*roofs[b][1], y=h*roofs[b][2];
            // lapisan tipis tak rata: segmen-segmen dengan tebal beda
            int n=9;
            for(int i=0;i<n;i++){
                double h1=Math.abs(Math.sin((b*17+i*31)*127.1)
                    *43758.5453)%1.0;
                float sx0=x0+(x1-x0)*i/n, sx1=x0+(x1-x0)*(i+1)/n;
                float th=h*(0.0022f+0.0026f*(float)h1);
                p.setColor(alpha(0xFFF4FAFF,
                    (int)((150+70*h1)*dayF)));
                tmpRect.set(sx0,y-th,sx1+1f,y+h*0.0008f);
                c.drawRect(tmpRect,p);
            }
            // garis terang tepi atap + tetesan salju kecil di sudut
            superLine(c,x0,y-h*0.0042f,x1,y-h*0.0042f,0xFFFFFFFF,
                (int)(120*dayF),Math.max(1f,h*0.0016f));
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
        superLine(c,w*0.720f,h*0.714f,w*0.946f,h*0.714f,0xFFF4FAFF,
            (int)(130*dayF),Math.max(1.1f,h*0.0024f));
    }
    /** v3.6.3 asap pemanas apartemen Korea musim dingin: cerobong
     *  kecil di atap tiap gedung apartemen Seoul, kepulan uap/asap
     *  putih keabu-abuan naik pelan, membesar & memudar, tertiup
     *  angin asli (windEast + hembusan) — penanda musim dingin,
     *  halus tidak ramai. Posisi atap dari aset KR.webp. */
    private void drawHeatingSmoke363(Canvas c,int w,int h,long nowMs,
                                     float dayF){
        float[][] roofs={{0.083f,0.683f},{0.241f,0.670f},
                         {0.375f,0.690f},{0.514f,0.678f},
                         {0.648f,0.702f}};
        float drift=windEast()*(0.35f+0.65f*windFactor());
        for(int b=0;b<roofs.length;b++){
            float bx=w*roofs[b][0], by=h*roofs[b][1];
            // cerobong: kotak kecil + bibir salju di atasnya
            p.setColor(alpha(0xFF3E4A58,(int)(235*dayF)));
            tmpRect.set(bx-w*0.006f,by-h*0.011f,bx+w*0.006f,by);
            c.drawRect(tmpRect,p);
            p.setColor(alpha(0xFFF4FAFF,(int)(220*dayF)));
            tmpRect.set(bx-w*0.0075f,by-h*0.0135f,bx+w*0.0075f,by-h*0.0105f);
            c.drawRect(tmpRect,p);
            for(int i=0;i<7;i++){
                double ph=((nowMs/9000.0)+i/7.0+b*0.37)%1.0;
                float rise=(float)ph*h*0.085f;
                float sway=(float)Math.sin(nowMs/2400.0+i*1.9+b*2.7)
                    *w*0.006f*(float)ph;
                float x=bx+drift*w*0.075f*(float)ph+sway;
                float y=by-h*0.014f-rise;
                float r=w*(0.008f+0.030f*(float)ph);
                int a=(int)(58*dayF*(1.0-ph)*(0.35+0.65*Math.min(1.0,ph*4)));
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
        // (14) Fuji lereng lebih natural: garis aliran lava sangat
        // samar dari bawah tudung salju menyebar ke kaki.
        for(int i=0;i<13;i++){
            float f=i/12f;
            float xTop=w*(0.38f+0.24f*f);
            float xBot=w*(0.10f+0.80f*f)
                +(float)Math.sin(i*2.17)*w*0.012f;
            superLine(c,xTop,h*0.752f,xBot,h*0.895f,
                i%2==0?0xFFE8F0F6:0xFF2A3E52,
                (int)((i%2==0?24:20)*dayF),Math.max(0.9f,w*0.0016f));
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
            float ox=w*0.884f, oy=h*0.884f;
            float fl=0.82f+0.18f*(float)Math.sin(nowMs/420.0)
                +0.10f*gustNoise(nowMs,11.0)*windFactor();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f,w*0.0022f));
            p.setColor(alpha(0xFF3A2E22,(int)(150*night)));
            tmpRect.set(ox-w*0.027f,oy-h*0.0075f,ox+w*0.027f,oy+h*0.0075f);
            c.drawRoundRect(tmpRect,w*0.004f,w*0.004f,p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(alpha(0xFFFFF2DC,(int)(210*night*fl)));
            c.drawCircle(ox,oy,Math.max(1.6f,w*0.0045f*fl),p);
        }
        pineDetail(c,w,h,0.02f,0.98f,0.855f,0.905f,26,dayF,37);      // 11
        drawDetailJapan365(c,w,h,nowMs,t,elev,night,season);
        if(season.equals("winter"))
            drawWinterTrees363(c,w,h,dayF,0.845f,0.912f,43);
    }
    private void drawSuperLighthouse361(Canvas c,int w,int h,long nowMs,
                                        float t,double elev,float night,
                                        String season){
        float dayF=0.35f+0.65f*t;
        rockFacets(c,w,h,0.03f,0.72f,0.585f,0.790f,36,dayF,41);      // 1
        pineDetail(c,w,h,0.02f,0.98f,0.760f,0.845f,42,dayF,53);      // 11
        // (17) mercusuar sorot lebih halus: debu cahaya sangat samar
        // di jalur sorot + rim lentera (sorot utama tetap berlapis).
        if(night>0.03f){
            float lx=w*0.806f, ly=h*0.568f;
            double rot=0.5+0.5*Math.sin(nowMs/11000.0);
            for(int i=0;i<18;i++){
                double h1=Math.abs(Math.sin(i*127.1)*43758.5453)%1.0;
                double h2=Math.abs(Math.sin(i*311.7)*12543.123)%1.0;
                float f=(float)h1;
                float x=lx-w*(0.05f+0.42f*f)*(0.7f+0.3f*(float)rot);
                float y=ly+h*0.030f*f+(float)(h2-0.5)*h*0.045f*f;
                p.setColor(alpha(0xFFFFE9A8,
                    (int)(52*night*(1f-f)*rot)));
                c.drawCircle(x,y,Math.max(0.8f,w*0.0016f),p);
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f,w*0.0024f));
            p.setColor(alpha(0xFFFFE9A8,(int)(120*night)));
            c.drawCircle(lx,ly,Math.max(3f,w*0.009f),p);
            p.setStyle(Paint.Style.FILL);
        }
        // (8) bayangan kontak hutan/karang mengikuti arah matahari.
        if(elev>0.04){
            float dir=sunProg<0.5?1f:-1f;
            drawWisp(c,w*(0.48f+dir*0.03f),h*0.852f,w*0.90f,h*0.013f,
                0xFF10222E,(int)(28*dayF*(1f-Math.max(0f,smoothCloudF))));
        }
        drawDetailLighthouse365(c,w,h,nowMs,t,elev,night,season);
        if(season.equals("winter"))
            drawWinterTrees363(c,w,h,dayF,0.745f,0.858f,59);
    }

    // ===== v3.6.5 detail halus tambahan (semua alpha rendah,
    // deterministik, tanpa kartu info/parallax/awan lonjong) =====
    private void drawDetailKorea365(Canvas c,int w,int h,long nowMs,float t,
                                    double elev,float night,String season){
        float dayF=0.35f+0.65f*t;
        float clear=1f-Math.max(0f,smoothCloudF);
        // Bayangan lereng Bukhansan: sisi jauh dari matahari gelap,
        // sisi menghadap matahari terang; berbalik pagi->sore.
        if(elev>0.03){
            float dir=sunProg<0.5?1f:-1f; // pagi matahari timur
            float[][] peaks={{0.185f,0.665f},{0.335f,0.640f},{0.485f,0.675f}};
            for(int i=0;i<peaks.length;i++){
                float px=w*peaks[i][0], py=h*peaks[i][1];
                Path sh=new Path();
                sh.moveTo(px,py);
                sh.lineTo(px+dir*w*0.085f,h*0.795f);
                sh.lineTo(px+dir*w*0.012f,h*0.795f);
                sh.close();
                p.setColor(alpha(0xFF16283A,(int)(34*dayF*clear)));
                c.drawPath(sh,p);
                superLine(c,px,py,px-dir*w*0.080f,h*0.792f,0xFFFFE8C8,
                    (int)(30*dayF*clear),Math.max(1f,w*0.0022f));
            }
        }
        // Apartemen: balkon kecil + unit AC outdoor + lampu tangga
        float[][] bld={{0.020f,0.146f,0.683f},{0.180f,0.302f,0.670f},
                       {0.325f,0.425f,0.690f},{0.454f,0.574f,0.678f},
                       {0.600f,0.696f,0.702f}};
        for(int b=0;b<bld.length;b++){
            for(int i=0;i<6;i++){
                double h1=Math.abs(Math.sin((b*23+i*41)*127.1)*43758.5)%1.0;
                double h2=Math.abs(Math.sin((b*31+i*17)*311.7)*12543.1)%1.0;
                float x=w*(bld[b][0]+(bld[b][1]-bld[b][0])*(0.12f+0.76f*(float)h1));
                float y=h*(bld[b][2]+0.020f+0.075f*(float)h2);
                // balkon: slab + rel tipis
                superLine(c,x-w*0.011f,y,x+w*0.011f,y,0xFFD8E2EA,
                    (int)(52*dayF),Math.max(0.9f,h*0.0018f));
                superLine(c,x-w*0.011f,y-h*0.007f,x+w*0.011f,y-h*0.007f,
                    0xFFB9C8D4,(int)(36*dayF),Math.max(0.8f,h*0.0012f));
                // AC outdoor: kotak kecil + kisi
                if(i%2==0){
                    p.setColor(alpha(0xFFC7D2DC,(int)(70*dayF)));
                    tmpRect.set(x+w*0.013f,y-h*0.009f,x+w*0.021f,y-h*0.002f);
                    c.drawRect(tmpRect,p);
                    superLine(c,x+w*0.014f,y-h*0.0055f,x+w*0.020f,y-h*0.0055f,
                        0xFF5A6B7A,(int)(60*dayF),Math.max(0.7f,h*0.001f));
                }
            }
            // lampu tangga: kolom titik hangat menyala acak malam
            if(night>0.03f){
                float sx=w*(bld[b][0]+(bld[b][1]-bld[b][0])*0.5f);
                for(int f=0;f<4;f++){
                    double on=Math.abs(Math.sin((b*7+f*13)*91.7)*43758.5)%1.0;
                    float flick=0.8f+0.2f*(float)Math.sin(nowMs/7000.0+b*3+f);
                    if(on<0.55)continue;
                    p.setColor(alpha(0xFFFFE3A8,(int)(95*night*flick)));
                    tmpRect.set(sx-w*0.004f,h*(bld[b][2]+0.018f+f*0.021f),
                                sx+w*0.004f,h*(bld[b][2]+0.026f+f*0.021f));
                    c.drawRect(tmpRect,p);
                }
            }
        }
        // Batu tepi jalan S + rumput kering (gugur/dingin) di sela
        float[][] path={{0.660f,0.882f},{0.560f,0.898f},{0.500f,0.918f},
                        {0.545f,0.940f},{0.470f,0.962f},{0.360f,0.982f}};
        boolean dry=season.equals("autumn")||season.equals("winter");
        for(int sgm=0;sgm<path.length-1;sgm++){
            float dx=path[sgm+1][0]-path[sgm][0], dy=path[sgm+1][1]-path[sgm][1];
            float len=(float)Math.hypot(dx,dy);
            float nx=-dy/len, ny=dx/len;
            for(int i=0;i<9;i++){
                float f=(i+0.5f)/9f;
                double hh=Math.abs(Math.sin((sgm*9+i)*149.3)*43758.5)%1.0;
                float side=i%2==0?1f:-1f;
                float off=0.016f+0.010f*f;
                float x=w*(path[sgm][0]+dx*f+nx*off*side);
                float y=h*(path[sgm][1]+dy*f+ny*off*side*0.6f);
                p.setColor(alpha(i%3==0?0xFF8A97A2:0xFF6E7B86,
                    (int)((58+40*hh)*dayF)));
                tmpRect.set(x-w*0.006f,y-h*0.0022f,x+w*0.006f,y+h*0.0022f);
                c.drawOval(tmpRect,p);
                if(dry&&i%3==1){ // rumput kering tipis tertiup angin
                    float sway=windEast()*(0.4f+0.6f*windFactor());
                    for(int g=-1;g<=1;g++)
                        superLine(c,x+g*w*0.003f,y,
                            x+g*w*0.004f+sway*w*0.006f,y-h*0.011f,
                            0xFFC9A86A,(int)(64*dayF),Math.max(0.7f,w*0.0011f));
                }
            }
        }
        // Pantai danau: batu kecil + riak tepi mengikuti angin
        for(int i=0;i<22;i++){
            double h1=Math.abs(Math.sin(i*127.1)*43758.5)%1.0;
            double h2=Math.abs(Math.sin(i*311.7)*12543.1)%1.0;
            float x=w*(0.03f+0.94f*(float)h1);
            float y=h*(0.958f+0.016f*(float)h2);
            p.setColor(alpha(0xFF7E8D99,(int)(66*dayF)));
            tmpRect.set(x-w*0.007f,y-h*0.0024f,x+w*0.007f,y+h*0.0024f);
            c.drawOval(tmpRect,p);
            float ph=(float)((rippleDrift+i*0.13f)%1.0);
            superLine(c,x-w*0.016f*(0.5f+ph),y+h*0.004f,
                x+w*0.016f*(0.5f+ph),y+h*0.004f,0xFFEAF6FF,
                (int)(40*dayF*(1f-ph)),Math.max(0.8f,h*0.0012f));
        }
    }
    private void drawDetailJapan365(Canvas c,int w,int h,long nowMs,float t,
                                    double elev,float night,String season){
        float dayF=0.35f+0.65f*t;
        float clear=1f-Math.max(0f,smoothCloudF);
        // Fuji: rim kawah terang sisi matahari + dinding dalam gelap
        if(elev>0.02){
            float dir=sunProg<0.5?1f:-1f;
            superLine(c,w*0.455f,h*0.700f,w*0.545f,h*0.700f,0xFFFFFFFF,
                (int)(70*dayF*clear),Math.max(1f,h*0.002f));
            superLine(c,w*(0.50f+dir*0.030f),h*0.702f,
                w*(0.50f+dir*0.012f),h*0.714f,0xFF5A7186,
                (int)(64*dayF*clear),Math.max(1f,w*0.0024f));
            // alur erosi lereng: garis samar memancar dari kawah
            for(int i=0;i<7;i++){
                float f=i/6f-0.5f;
                superLine(c,w*(0.50f+f*0.10f),h*0.715f,
                    w*(0.50f+f*0.62f),h*0.892f,0xFF24384C,
                    (int)(22*dayF*clear),Math.max(0.8f,w*0.0014f));
            }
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
        float ox=w*0.884f, oy=h*0.884f;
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
    private void drawDetailLighthouse365(Canvas c,int w,int h,long nowMs,float t,
                                         double elev,float night,String season){
        float dayF=0.35f+0.65f*t;
        // Karang kaki mercusuar: faset batu gelap-terang
        float[][] rocks={{0.700f,0.862f,0.055f},{0.770f,0.870f,0.070f},
                         {0.855f,0.866f,0.060f},{0.930f,0.874f,0.052f},
                         {0.640f,0.872f,0.040f}};
        for(int i=0;i<rocks.length;i++){
            float x=w*rocks[i][0], y=h*rocks[i][1], rw=w*rocks[i][2];
            Path rock=new Path();
            rock.moveTo(x-rw,y);
            rock.lineTo(x-rw*0.45f,y-h*0.020f);
            rock.lineTo(x+rw*0.25f,y-h*0.026f);
            rock.lineTo(x+rw,y-h*0.004f);
            rock.lineTo(x+rw*0.6f,y+h*0.006f);
            rock.lineTo(x-rw*0.6f,y+h*0.006f);
            rock.close();
            p.setColor(alpha(0xFF33424E,(int)(150*dayF)));
            c.drawPath(rock,p);
            superLine(c,x-rw*0.45f,y-h*0.020f,x+rw*0.25f,y-h*0.026f,
                0xFFDCE8F0,(int)(64*dayF),Math.max(0.9f,h*0.0016f));
            // buih laut kena karang: garis putih berdenyut angin
            float ph=(float)((nowMs/2600.0+i*0.23)%1.0);
            float foam=0.5f+0.5f*(float)Math.sin(nowMs/1300.0+i*2.1);
            superLine(c,x-rw*(0.7f+0.5f*ph),y+h*0.008f,
                x+rw*(0.7f+0.5f*ph),y+h*0.008f,0xFFFFFFFF,
                (int)(66*dayF*foam*(1f-ph*0.6f)),Math.max(1f,h*0.0018f));
        }
        // Buih garis pantai + riak tepi
        for(int i=0;i<16;i++){
            double h1=Math.abs(Math.sin(i*127.1)*43758.5)%1.0;
            float x=w*(0.03f+0.94f*(float)h1);
            float ph=(float)((rippleDrift+i*0.17f)%1.0);
            superLine(c,x-w*0.014f*(0.5f+ph),h*0.862f,
                x+w*0.014f*(0.5f+ph),h*0.862f,0xFFEAF6FF,
                (int)(44*dayF*(1f-ph)),Math.max(0.8f,h*0.0013f));
        }
    }
    /** v3.6.5 ISS melintas visual: titik terang steady bergerak
     *  mengikuti alt/az live (wheretheiss.at + dead reckoning di
     *  Weather), hanya malam cukup cerah & di atas cakrawala.
     *  Tanpa data segar / di bawah cakrawala = tidak digambar. */
    private void drawIssPass365(Canvas c,int w,int h,long nowMs,
                                float nightF,int weatherCode){
        if(nightF<0.45f||weatherCode>=45)return;
        if(effCloud()>55)return;
        double[] aa=Weather.issAltAz(ctx);
        if(aa==null||aa[0]<6.0)return;
        double prog=Weather.lat(ctx)>=0?((aa[1]-90.0)/180.0)
                                       :((270.0-aa[1])/180.0);
        if(prog<0.02||prog>0.98)return;
        float x=(float)(0.06+0.88*prog)*w;
        float y=(float)(0.58-0.0068*Math.min(70,aa[0]))*h;
        float fade=clamp01((float)(aa[0]-6.0)/10f)*nightF;
        // jejak sangat tipis di belakang arah gerak (ke timur)
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<8;i++){
            float d0=i/8f, d1=(i+1)/8f;
            p.setStrokeWidth(Math.max(0.7f,w*0.0026f*(1f-d0)));
            p.setColor(alpha(0xFFFFFFFF,(int)(90*fade*(1f-d0))));
            c.drawLine(x-w*0.055f*d0,y+h*0.006f*d0,
                       x-w*0.055f*d1,y+h*0.006f*d1,p);
        }
        p.setStyle(Paint.Style.FILL);
        drawSoftGlow(c,x,y,w*0.016f,0xFFFFFFFF,0.65f*fade);
        p.setColor(alpha(0xFFFFFFFF,(int)(255*fade)));
        c.drawCircle(x,y,Math.max(1.8f,w*0.0036f),p);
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
        float haloR=r*3.1f; // ~22 derajat dari cakram
        float breath=0.92f+0.08f*(float)Math.sin(nowMs/9000.0);
        p.setStyle(Paint.Style.FILL); p.setDither(true);
        p.setShader(new RadialGradient(x,y,haloR*1.16f,
            new int[]{alpha(0xFFDCE9F8,0),alpha(0xFFDCE9F8,0),
                alpha(0xFFE6EEF8,(int)(34*a*breath)),
                alpha(0xFFDCE9F8,(int)(16*a*breath)),
                alpha(0xFFDCE9F8,0)},
            new float[]{0f,0.72f,0.855f,0.93f,1f},Shader.TileMode.CLAMP));
        c.drawCircle(x,y,haloR*1.16f,p);
        p.setShader(null); p.setDither(false);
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
    /** v3.4.9 bintang jatuh sesekali malam cerah: satu meteor
     *  ~1,2 dtk tiap ~7 menit, ekor memudar, tidak ramai. */
    private void drawShootingStar(Canvas c,int w,int h,long nowMs,
                                  float starA,int weatherCode){
        if(starA<0.45f)return;
        if(weatherCode>=45)return; // kabut/hujan/badai: tidak
        int cloud=effCloud();
        if(cloud>45)return;        // hanya malam cukup cerah
        long cyc=nowMs%420_000L;   // ~7 menit sekali
        long seed=nowMs/420_000L;
        if(cyc>1200L)return;
        double u=cyc/1200.0;
        double h1=Math.abs(Math.sin(seed*127.1)*43758.5453)%1.0;
        double h2=Math.abs(Math.sin(seed*311.7)*12543.123)%1.0;
        float dir=(seed%2L)==0L?1f:-1f;
        float sx=(float)(0.18+0.55*h1)*w, sy=(float)(0.07+0.20*h2)*h;
        float len=w*0.30f;
        float hx=sx+dir*len*(float)u, hy=sy+h*0.10f*(float)u;
        float fade=(float)Math.sin(Math.PI*Math.min(1.0,u*1.08));
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<18;i++){
            float d0=i/18f, d1=(i+1)/18f;
            float tx1=hx-dir*len*0.55f*d0, ty1=hy-h*0.055f*d0;
            float tx2=hx-dir*len*0.55f*d1, ty2=hy-h*0.055f*d1;
            p.setStrokeWidth(Math.max(0.8f,w*0.0042f*(1f-d0)));
            p.setColor(alpha(0xFFEAF4FF,
                (int)(210*starA*fade*(1f-d0)*(1f-d0))));
            c.drawLine(tx1,ty1,tx2,ty2,p);
        }
        p.setStyle(Paint.Style.FILL);
        drawSoftGlow(c,hx,hy,w*0.020f,0xFFFFFFFF,0.8f*starA*fade);
        p.setColor(alpha(0xFFFFFFFF,(int)(255*starA*fade)));
        c.drawCircle(hx,hy,Math.max(1.8f,w*0.0038f),p);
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
        // subset jendela apartemen asli (persegi persis jendela pucat aset)
        float[][] win={{0.3361f,0.6948f},{0.1394f,0.6990f},{0.5083f,0.7073f},
            {0.3093f,0.7098f},{0.0269f,0.7135f},{0.1662f,0.7140f},
            {0.6370f,0.7156f},{0.2611f,0.7219f},{0.4204f,0.7260f},
            {0.0537f,0.7285f},{0.6102f,0.7306f},{0.3630f,0.7248f},
            {0.1125f,0.7140f},{0.5352f,0.7223f}};
        p.setStyle(Paint.Style.FILL);
        for(int i=0;i<win.length;i++){
            // v3.5.3 jendela apartemen menyala satu-satu saat senja:
            // ambang elevasi tiap jendela beda (deterministik)
            float wf2=duskF(elev,0.07-((i*37)%10)*0.011,0.14);
            if(wf2<=0.02f)continue;
            double tw=0.78+0.22*Math.sin(nowMs/(3000.0+(i%4)*650)+i*2.17);
            p.setColor(alpha(0xFFFFD98A,(int)(215*wf2*tw)));
            // ukuran persis jendela aset: lebar .0102w, tinggi .0062h
            c.drawRect(win[i][0]*w,win[i][1]*h,
                       (win[i][0]+0.0102f)*w,(win[i][1]+0.0062f)*h,p);
        }
        // lampu jalan: pusat persis titik lampu jalan di KR-lamps.webp
        // v3.5.1 persis lampu taman tikungan jalan switchback berkelok
        float[][] road={{0.5980f,0.8018f},{0.5113f,0.8434f},
            {0.5077f,0.8798f},{0.5784f,0.9081f},{0.4313f,0.9146f},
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
        float waterY=key.equals("JP")?0.912f
                    :key.equals("KR")?0.962f:0.858f;
        float wf=windFactor();
        float gust=0.75f+0.25f*gustNoise(nowMs,7.0);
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
        if(smoothRainF<=0.03f)return;
        float waterY=key.equals("JP")?0.912f
                    :key.equals("KR")?0.962f:0.858f;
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
    /** Kabut pagi SANGAT tipis hanya di atas permukaan air (danau
     *  Jepang/Korea, laut mercusuar) menjelang & sesudah matahari
     *  terbit. v3.6.2: kabut lembah yang menyusuri bukit/hutan
     *  dibuang atas permintaan Wahyu. */
    private void drawMorningFog(Canvas c,int w,int h,long nowMs,
                                double hour,int weatherCode,String key){
        boolean rainy=(weatherCode>=51&&weatherCode<=67)
                    ||(weatherCode>=80&&weatherCode<=82);
        boolean fogCode=weatherCode==45||weatherCode==48;
        float dawn=0f;
        if(hour>=4.5&&hour<=8.5)
            dawn=(float)Math.sin(Math.PI*(hour-4.5)/4.0);
        float strength=Math.max(dawn,fogCode?0.85f:rainy?0.30f:0f);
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
        float target=simKasagumo?1f:Weather.kasagumoAlpha(ctx);
        // v3.4.4: kasagumo tidak di semua musim & tidak saat salju.
        // Wajar terutama semi/gugur (udara lembap sesudah hujan);
        // panas hanya tipis, dingin tidak ada. Salju/badai/hujan
        // deras: hilang.
        float seasonF=season.equals("spring")||season.equals("autumn")?1f
            :season.equals("summer")?0.35f:0f;
        target*=seasonF;
        boolean snowCode=weatherCode==71||weatherCode==73||weatherCode==75
            ||weatherCode==77||weatherCode==85||weatherCode==86;
        if(snowCode||weatherCode>=95||weatherCode==65||weatherCode==67
                ||weatherCode==82)
            target=0f;
        if(kasagumoF<0){ kasagumoF=target; kasagumoAt=nowMs; }
        else{
            double dt=Math.max(0,Math.min(4000,nowMs-kasagumoAt));
            double k=1.0-Math.exp(-dt/2200.0); // memudar halus antar target
            kasagumoF+=(target-kasagumoF)*(float)k; kasagumoAt=nowMs;
        }
        float boost=kasagumoTouchAt>0
            ?(float)Math.exp(-Math.max(0,nowMs-kasagumoTouchAt)/2600.0):0f;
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
        drawLens(c,cx,cy-h*0.023f,w*0.27f*scale,h*0.011f,top,(int)(170*a));
        if(boost>0.03f) // pendaran sentuh halus di tepi atas topi
            drawWisp(c,cx,cy-h*0.034f,w*0.40f*scale,h*0.012f,
                     0xFFFFE9C4,(int)(90*boost));
    }
    /** Lensa lentikular: ujung runcing kiri-kanan, tepi blur pudar. */
    private void drawLens(Canvas c,float cx,float cy,float len,float thick,
                          int col,int alphaV){
        if(alphaV<=2)return;
        p.setStyle(Paint.Style.FILL);
        p.setMaskFilter(new BlurMaskFilter(Math.max(5f,thick*0.42f),
            BlurMaskFilter.Blur.NORMAL));
        for(int i=0;i<3;i++){
            float f=1f-i*0.22f;
            Path lens=new Path();
            lens.moveTo(cx-len/2f*f,cy);
            lens.quadTo(cx,cy-thick*f,cx+len/2f*f,cy);
            lens.quadTo(cx,cy+thick*0.72f*f,cx-len/2f*f,cy);
            lens.close();
            p.setColor(alpha(col,(int)(alphaV*(0.45f+0.27f*i))));
            c.drawPath(lens,p);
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


    /** v2.7.3: magpie Korea & bangau Jepang sesekali terbang melintas,
     *  kepakan pelan, siang/senja cuaca baik. Magpie bertengger di pinus
     *  kiri di antara lintasan. Deterministik dari nowMs. */
    private void drawMagpieCrane(Canvas c,int w,int h,long nowMs,double hour,
                                 int weatherCode,float nightF){
        if(nightF>0.62f)return;                       // malam: istirahat
        if(weatherCode==65||weatherCode==67||weatherCode==82||weatherCode>=95)return;
        String key=effCountry();
        if(key.equals("KR")){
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
            float perchX=w*0.228f, perchY=h*0.078f;   // tengah ranting
            if(cycle<flyAt){                          // hinggap sangat lama
                // v3.5.8 burung IKUT goyang ranting (sway sama) +
                // gerak hidup: napas/menoleh halus dan lompat kecil
                // sesekali di ranting yang sama (tiap ~47 dtk), bukan
                // diam membeku sementara rantingnya goyang sendiri.
                float sway=branchSwayDeg(nowMs);
                double th=Math.toRadians(sway);
                float dx=(float)(-0.052*Math.sin(th))*w;
                float dy=(float)(-0.067*Math.sin(th))*w;
                float bob=(float)Math.sin(nowMs/2400.0)*h*0.0012f;
                double hop=(nowMs%47000L)/1000.0;
                float hopY=0f, hopX=0f;
                if(hop<0.85){ double u=hop/0.85;
                    hopY=-(float)Math.sin(Math.PI*u)*h*0.007f;
                    hopX=(float)Math.sin(Math.PI*u)*w*0.012f; }
                drawMagpie(c,perchX+dx+hopX,perchY+dy+bob+hopY,
                        w*0.036f,1f,nowMs,false);
            }else if(cycle<flyAt+6.0){                // terbang ke atas hilang
                double u=(cycle-flyAt)/6.0;
                double e=u*u*(0.55+0.45*u);          // v3.6.4 akselerasi lepas landas
                float x=(float)(0.228+0.34*e)*w;
                float y=(float)(0.078-0.20*e)*h
                       -(float)Math.sin(Math.PI*Math.min(1,u*1.15))*h*0.012f;
                drawMagpie(c,x,y,w*0.042f,1f,nowMs,true);
            }else if(cycle<flyAt+14.0){               // di luar layar atas
            }else if(cycle<flyAt+20.0){               // turun kembali
                double u=(cycle-flyAt-14.0)/6.0;
                double e=1-Math.pow(1-u,2.2);        // v3.6.4 deselerasi mendarat
                float x=(float)(0.568-0.34*e)*w;
                float y=(float)(-0.122+0.20*e)*h
                       -(float)Math.sin(Math.PI*u)*h*0.010f;
                drawMagpie(c,x,y,w*0.042f,-1f,nowMs,true);
            }else{                                    // hinggap lagi
                float sway=branchSwayDeg(nowMs);
                double th=Math.toRadians(sway);
                float bob=(float)Math.sin(nowMs/2400.0)*h*0.0012f;
                drawMagpie(c,perchX+(float)(-0.052*Math.sin(th))*w,
                        perchY+(float)(-0.067*Math.sin(th))*w+bob,
                        w*0.036f,1f,nowMs,false);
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
    private void drawMagpie(Canvas c,float x,float y,float s,float dir,long nowMs,boolean flying){
        // v3.0.7: terbang memakai frame kepakan sayap magpie-fly-0..11
        // (digambar sendiri mengacu aset CC0; aset lama sayap terlipat
        // tidak bisa mengepak). Hinggap memakai aset magpie CC0.
        if(flying){
            int fr=(int)((nowMs%840L)/70L)%12;        // v3.2.2 kepakan lebih lambat halus
            float bob=(float)Math.sin(nowMs/840.0*Math.PI*2)*s*0.05f;
            if(drawSprite(c,"magpie-fly-"+fr,x,y+bob,s*3.6f,dir<0,
                    dir>0?-7f:7f,255,0,1f))return;
        }else if(drawSprite(c,"magpie",x,y,s*3.5f,dir>0,
                // v3.6.5 ekor magpie hinggap bergoyang halus:
                // komponen cepat kecil (ekor) + menoleh pelan (badan)
                (float)(Math.sin(nowMs/1900.0)*1.4+Math.sin(nowMs/7300.0)*1.0
                    +Math.sin(nowMs/620.0)*0.55),255,0,1f))return;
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
        // salju halus di sisi atas batang yang cukup tebal & mendatar
        if(wid>3.6f&&Math.abs(Math.cos(ang))>0.45){
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(wid*0.62f);
            p.setColor(alpha(0xFFF4F9FC,(int)(165*dim)));
            Path sn=new Path();
            sn.moveTo(x+len*0.10f*(float)Math.cos(ang),y+len*0.10f*(float)Math.sin(ang)-wid*0.95f);
            sn.quadTo(mx,my-wid*0.80f,
                      x+len*0.82f*(float)Math.cos(ang+bend),
                      y+len*0.82f*(float)Math.sin(ang+bend)-w1*0.95f);
            c.drawPath(sn,p);
            p.setStyle(Paint.Style.FILL);
        }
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

    /** v3.0.4: pohon sakura Jepang musiman — dingin ranting gundul
     *  bersalju tanpa bunga, semi mekar, panas daun hijau, gugur
     *  momiji. Bunga statis lama sudah dihapus dari JP.webp. */
    private void drawJapanTrees(Canvas c,int w,int h,long nowMs,String season,float nightF){
        String name=season.equals("spring")?"tree-spring"
            :season.equals("autumn")?"tree-autumn"
            :season.equals("winter")?"tree-winter":"tree-summer";
        float wind=windFactor();
        float sway=(float)Math.sin(nowMs/(3600.0-1200.0*wind))*(0.28f+0.7f*wind)*windEast(); // v3.2.2
        int alpha=(int)(255*(1f-0.45f*nightF));
        // v3.5.7 bayangan pohon di tanah/tepi danau mengikuti
        // matahari: pagi memanjang ke kanan, siang pendek di bawah
        // kanopi, sore memanjang ke kiri; mendung/hujan memudarkan.
        drawTreeShadow(c,w,h,w*0.185f,h*0.908f,w*0.42f,season);
        drawTreeShadow(c,w,h,w*1.015f,h*0.918f,w*0.24f,season);
        // pohon kiri tepi danau + pohon kanan digeser ke tepi layar
        // dan diperkecil agar tidak menutupi lentera onsen
        drawSprite(c,name,w*0.185f+sway*w*0.004f,h*0.845f,w*0.42f,false,sway*0.5f,alpha,0,1f);
        drawSprite(c,name,w*1.015f+sway*w*0.003f,h*0.868f,w*0.24f,true,sway*0.5f,alpha,0,1f);
        // v3.0.7: lentera onsen foreground digambar ulang DI DEPAN
        // pohon interaktif, jadi lampunya tidak ketutupan pohon.
        drawSprite(c,"toro-foreground",w*0.884f,h*0.898f,w*0.287f,false,0f,
                (int)(255*(1f-0.35f*nightF)),0,1f);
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
        String spriteName=season.equals("spring")?"branch"
            :season.equals("autumn")?"branch-autumn"
            :season.equals("winter")?"branch-winter":"branch-summer";
        int tint=0; // v3.0.7 satu pohon sakura sama, warna dari sprite musim
        float bw=w*0.85f; // v3.2.4 dahan diperbesar, magpie di tengahnya
        if(drawSprite(c,spriteName,w*0.295f,h*0.055f,bw,false,sway,
                (int)(255*dim),tint,1f)){
            if(season.equals("winter")){
                // v3.6.4 salju tipis di sisi ATAS cabang-cabang atas
                // ranting sakura (bukan semua ranting, bukan garis
                // putih sepanjang batang): segmen pendek mengikuti
                // arah cabang atas sprite, ikut sway magpie/ranting.
                c.save(); c.translate(w*0.295f,h*0.055f); c.rotate(sway);
                float[][] up={{-0.50f,-0.185f,-0.30f,-0.115f},
                    {-0.34f,-0.150f,-0.16f,-0.085f},
                    {-0.20f,-0.105f,0.02f,-0.075f},
                    {-0.02f,-0.080f,0.20f,-0.095f},
                    {0.16f,-0.105f,0.29f,-0.125f},
                    {-0.46f,-0.075f,-0.24f,-0.045f},
                    {-0.22f,-0.055f,0.04f,-0.035f},
                    {0.02f,-0.040f,0.26f,-0.055f},
                    {0.24f,-0.070f,0.33f,-0.088f},
                    {-0.12f,-0.125f,0.06f,-0.160f},
                    {0.08f,-0.020f,0.26f,-0.024f}};
                for(int i=0;i<up.length;i++){
                    double h1=Math.abs(Math.sin(i*67.3)*24634.6)%1.0;
                    superLine(c,up[i][0]*bw,up[i][1]*bw-h*0.0022f,
                        up[i][2]*bw,up[i][3]*bw-h*0.0022f,0xFFF6FBFF,
                        (int)((120+80*h1)*dim),
                        Math.max(1.2f,w*(0.0026f+0.0016f*(float)h1)));
                }
                // gumpalan kecil di percabangan atas
                float[][] fork={{-0.30f,-0.115f},{-0.16f,-0.085f},
                    {0.02f,-0.075f},{0.20f,-0.095f},{-0.24f,-0.045f},
                    {0.26f,-0.055f}};
                p.setStyle(Paint.Style.FILL);
                for(int i=0;i<fork.length;i++){
                    p.setColor(alpha(0xFFF6FBFF,(int)(150*dim)));
                    tmpRect.set(fork[i][0]*bw-w*0.011f,
                        fork[i][1]*bw-h*0.0045f,
                        fork[i][0]*bw+w*0.011f,
                        fork[i][1]*bw+h*0.0012f);
                    c.drawOval(tmpRect,p);
                }
                c.restore();
            }
            if(season.equals("spring")){ // kuntum sakura CC0 di sepanjang dahan
                for(int i=0;i<12;i++){
                    double h1=Math.abs(Math.sin(i*127.1)*43758.5453)%1.0;
                    double h2=Math.abs(Math.sin(i*311.7)*12543.123)%1.0;
                    float x=w*(0.00f+0.55f*(float)h1)+sway*w*0.004f;
                    float y=h*(0.010f+0.115f*(float)h2);
                    drawSprite(c,"sakura",x,y,w*0.052f,false,(float)(h1*360),
                        (int)(240*dim),0,1f);
                }
            }
            if(season.equals("spring")||season.equals("autumn")
                    ||season.equals("summer")){
                int n=season.equals("spring")?6
                    :season.equals("autumn")?5:3; // v3.4.9 jarang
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
                    if(season.equals("spring")){
                        drawSprite(c,"sakura",x,y,w*0.030f,false,rot,
                            (int)(215*fd),0,1f);
                    }else if(season.equals("autumn")&&i%3==1){
                        // ginkgo kipas kuning jatuh berputar
                        p.setStyle(Paint.Style.FILL);
                        p.setColor(alpha(0xFFF2C14E,(int)(215*fd)));
                        float r=w*0.013f;
                        c.save(); c.translate(x,y); c.rotate(rot);
                        c.drawArc(new RectF(-r,-r,r,r),200,140,true,p);
                        c.restore();
                    }else if(season.equals("autumn")){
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
            pt.quadTo(r*0.58f,-r*0.30f,r*0.52f,-r*0.92f);
            if(plum)pt.quadTo(0,-r*1.22f,-r*0.52f,-r*0.92f);
            else{ pt.lineTo(r*0.16f,-r*0.78f); pt.lineTo(0,-r*0.98f);
                   pt.lineTo(-r*0.16f,-r*0.78f); pt.lineTo(-r*0.52f,-r*0.92f); }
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
    private void drawSailfishGrain(Canvas c,int w,int h,long nowMs,float nightF){
        // v3.0.3 efek Sailfish: ambience wash + vignette halus + grain.
        // Wash warna ambience: teal siang, indigo malam, sangat tipis.
        int wash=nightF>0.5f?0xFF0A1E3C:0xFF0E4A5A;
        p.setShader(new LinearGradient(0,0,0,h,
            new int[]{alpha(wash,(int)(10+16*nightF)),alpha(wash,0),
                      alpha(0xFF02101E,(int)(22+34*nightF))},
            new float[]{0f,0.45f,1f},Shader.TileMode.CLAMP));
        c.drawRect(0,0,w,h,p); p.setShader(null);
        // vignette radial lembut di tepi (siluet ambience Sailfish)
        p.setShader(new RadialGradient(w*0.5f,h*0.46f,h*0.72f,
            new int[]{alpha(0xFF010A14,0),alpha(0xFF010A14,0),
                      alpha(0xFF010A14,(int)(26+40*nightF))},
            new float[]{0f,0.62f,1f},Shader.TileMode.CLAMP));
        c.drawRect(0,0,w,h,p); p.setShader(null);
        // grain film halus deterministik (tidak berkedip antar-frame)
        int n=420;
        for(int i=0;i<n;i++){
            int seed=i*1103515245+12345;
            float x=((seed>>>8)%10000)/10000f*w;
            float y=((seed>>>18)%10000)/10000f*h;
            int a=4+(i%5)*3;
            p.setColor(alpha(i%2==0?0xFFFFFFFF:0xFF000000,a));
            c.drawRect(x,y,x+Math.max(1f,w*0.0011f),y+Math.max(1f,w*0.0011f),p);
        }
    }
    /** Hari besar Korea/Jepang: lampion, koinobori, bendera, kembang api.
     *  Tanggal tetap + Seollal/Chuseok tabel 2026-2028. */
    private String holidayName(){
        String key=effCountry(); if(key.equals("OTHER"))return null;
        // v3.6.1 tanggal menurut kalender negara scene (Seoul/Tokyo),
        // bukan zona HP; Mercusuar tanpa hari besar KR/JP.
        Calendar cal=Weather.sceneCalendar(key);
        int y=cal.get(Calendar.YEAR), mo=cal.get(Calendar.MONTH)+1,
            d=cal.get(Calendar.DAY_OF_MONTH);
        // Hari libur live Nager.Date per negara lebih dulu (Seollal/
        // Chuseok/Buddha/equinox bergerak akurat), tabel per scene
        // jadi cadangan (Setsubun/Hinamatsuri/Tanabata/Obon dll).
        String live=Weather.holidayLiveName(ctx,key);
        if(live!=null)return live;
        return LiveLogic.holidayTableName(key,y,mo,d);
    }
    private void drawHoliday(Canvas c,int w,int h,long nowMs,double hour,float nightF){
        String name=holidayName(); if(name==null)return;
        String key=effCountry();
        boolean fireworks=name.equals("Tahun Baru")&&nightF>0.35f;
        if(fireworks){
            int[] cols={0xFFFFD166,0xFFFF6B9D,0xFF8FE3FF,0xFFB8F28A};
            for(int b=0;b<3;b++){
                double u=((nowMs/4200.0)+b*0.37)%1.0;
                float cx=w*(0.25f+0.25f*b), cy=h*(0.16f+0.05f*b);
                float r=(float)(u*w*0.16);
                for(int i=0;i<18;i++){
                    double a=i*Math.PI/9;
                    p.setColor(alpha(cols[(b+i)%4],(int)(210*(1-u))));
                    c.drawCircle(cx+(float)Math.cos(a)*r,cy+(float)Math.sin(a)*r*0.72f,
                        Math.max(1.6f,w*0.003f),p);
                }
            }
            return;
        }
        // Untaian lampion / koinobori melengkung di foreground atas
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(Math.max(1.2f,w*0.002f));
        p.setColor(alpha(0xFF2B1B12,150));
        Path path=new Path(); path.moveTo(0,h*0.20f);
        path.quadTo(w*0.5f,h*0.27f,w,h*0.20f); c.drawPath(path,p);
        p.setStyle(Paint.Style.FILL);
        int[] cols=key.equals("KR")
            ?new int[]{0xFFD64545,0xFF2E6FB7,0xFFF2C14E,0xFF7AC74F}
            :new int[]{0xFFD64545,0xFFF28C28,0xFF2E9E8B,0xFF7A5FD0};
        for(int i=0;i<9;i++){
            float t=(i+0.5f)/9f;
            float x=t*w;
            float y=h*(0.20f+0.07f*4*t*(1-t)*0.5f)
                +(float)Math.sin(nowMs/1400.0+i*1.3+windFactor()*2)*h*0.003f;
            if(name.equals("Golden Week")){
                // koinobori: badan ikan memanjang berkibar ikut angin
                float len=w*0.075f, dir=windEast()>=0?1:-1;
                p.setColor(alpha(cols[i%4],225));
                Path fish=new Path();
                fish.moveTo(x,y); fish.lineTo(x+dir*len,y-h*0.012f);
                fish.lineTo(x+dir*len*0.82f,y); fish.lineTo(x+dir*len,y+h*0.012f);
                fish.close(); c.drawPath(fish,p);
                p.setColor(alpha(0xFFFFFFFF,230)); c.drawCircle(x+dir*w*0.012f,y,w*0.004f,p);
            }else{
                float rw=w*0.020f, rh=h*0.016f;
                if(nightF>0.25f){
                }
                p.setColor(alpha(cols[i%4],232));
                c.drawOval(new RectF(x-rw,y,x+rw,y+rh*2),p);
                p.setColor(alpha(0xFF2B1B12,180));
                c.drawRect(x-rw*0.45f,y-h*0.004f,x+rw*0.45f,y+h*0.002f,p);
                c.drawRect(x-rw*0.45f,y+rh*2-h*0.002f,x+rw*0.45f,y+rh*2+h*0.004f,p);
            }
        }
    }
    private long effMsForExtras(long nowMs,double overrideHour,Calendar cal){
        if(overrideHour<0)return nowMs;
        double realHour=cal.get(Calendar.HOUR_OF_DAY)
            +cal.get(Calendar.MINUTE)/60.0+cal.get(Calendar.SECOND)/3600.0;
        return nowMs+(long)((overrideHour-realHour)*3600000.0);
    }
    // ===== v2.7 astronomi: posisi bulan & planet terang (efemeris ringkas) =====
    private static double norm360(double v){ v%=360.0; return v<0?v+360.0:v; }
    /** Alt/az bulan (derajat), algoritme Meeus presisi rendah. */
    static double[] moonAltAz(long ms,double lat,double lon){
        double jd=ms/86400000.0+2440587.5;
        double t=(jd-2451545.0)/36525.0;
        double lp=norm360(218.3165+481267.8813*t);
        double d=norm360(297.8502+445267.1115*t);
        double m=norm360(357.5291+35900.0503*t);
        double mp=norm360(134.9634+477198.8676*t);
        double f=norm360(93.2721+483202.0175*t);
        double lonEcl=lp+6.289*Math.sin(Math.toRadians(mp))
            +1.274*Math.sin(Math.toRadians(2*d-mp))
            +0.658*Math.sin(Math.toRadians(2*d))
            +0.214*Math.sin(Math.toRadians(2*mp))
            -0.186*Math.sin(Math.toRadians(m))
            -0.114*Math.sin(Math.toRadians(2*f));
        double latEcl=5.128*Math.sin(Math.toRadians(f))
            +0.281*Math.sin(Math.toRadians(mp+f))
            +0.278*Math.sin(Math.toRadians(mp-f))
            +0.173*Math.sin(Math.toRadians(2*d-f));
        return eclipticToAltAz(ms,lonEcl,latEcl,lat,lon);
    }
    private static double[] eclipticToAltAz(long ms,double lonEcl,double latEcl,
                                           double lat,double lon){
        double eps=Math.toRadians(23.4393);
        double lo=Math.toRadians(lonEcl), la=Math.toRadians(latEcl);
        double ra=Math.atan2(Math.sin(lo)*Math.cos(eps)-Math.tan(la)*Math.sin(eps),
                             Math.cos(lo));
        double dec=Math.asin(Math.max(-1,Math.min(1,
            Math.sin(la)*Math.cos(eps)
            +Math.cos(la)*Math.sin(eps)*Math.sin(lo))));
        double lst=Math.toRadians(lstHours(ms,lon)*15.0);
        double ha=lst-ra;
        double latR=Math.toRadians(lat);
        double alt=Math.asin(Math.max(-1,Math.min(1,
            Math.sin(dec)*Math.sin(latR)
            +Math.cos(dec)*Math.cos(latR)*Math.cos(ha))));
        double az=Math.atan2(Math.sin(ha),
            Math.cos(ha)*Math.sin(latR)-Math.tan(dec)*Math.cos(latR));
        return new double[]{Math.toDegrees(alt),norm360(Math.toDegrees(az)+180.0)};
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
            double[] aa=eclipticToAltAz(ms,lonEcl,latEcl,Weather.lat(ctx),Weather.lon(ctx));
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
            double[] aa=eclipticToAltAz(effMs,lonEcl,latEcl,Weather.lat(ctx),Weather.lon(ctx));
            if(aa[0]<2.0)continue;
            double prog=Weather.lat(ctx)>=0?((aa[1]-90.0)/180.0):((270.0-aa[1])/180.0);
            if(prog<-0.05||prog>1.05)continue;
            float x=(float)(0.10+0.80*prog)*w;
            float y=(float)(0.605-0.0073*Math.min(62,aa[0]))*h;
            float tw=0.97f+0.03f*(float)Math.sin(nowMs/9000.0+i*2.1); // v3.6.5 planet steady, hampir tidak berkelip
            int col=PLANET_COLORS[i];
            float rr=w*(i==0?0.0062f:i==2?0.0056f:0.0042f);
            float altFade=clamp01((float)(aa[0]-2.0)/9f);
            p.setColor(alpha(col,(int)(245*nightF*tw*altFade))); // memudar di horizon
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
