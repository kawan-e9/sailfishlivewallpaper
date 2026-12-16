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
    // v2.4: aset 2160x4800; decode disampling mengikuti ukuran layar
    // agar bitmap tidak membengkak (2160x4800 ARGB = ~41 MB) dan tidak
    // OOM/jank di vivo, sambil tetap >= lebar layar agar tajam.
    private int targetW=1440, targetH=3200;
    private Bitmap decodeAsset(String path){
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
                return BitmapFactory.decodeStream(in,null,o);
            }
        }catch(Throwable t){ return null; }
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
    public void setSimulation(String country,int cloudCover,double moonPhase){
        setSimulation(country,cloudCover,moonPhase,0);
    }
    public void setSimulation(String country,int cloudCover,double moonPhase,int plane){
        simCountry=country; simCloud=cloudCover; simMoon=moonPhase; simPlane=plane;
    }
    private String effCountry(){ return simCountry!=null?simCountry:Weather.countryKey(ctx); }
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
        c.drawBitmap(b,null,new RectF(dx,dy,dx+dw,dy+dh),p); p.setAlpha(255); p.setColorFilter(null);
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
        for(int i=1;i<ts.length;i++)if(t<=ts[i])
            return lerpColor(cols[i-1],cols[i],(t-ts[i-1])/(ts[i]-ts[i-1]));
        return cols[cols.length-1];
    }
    private static float keyFloat(float[] vals,float[] ts,float t){
        if(t<=ts[0])return vals[0];
        for(int i=1;i<ts.length;i++)if(t<=ts[i])
            return lerpF(vals[i-1],vals[i],(t-ts[i-1])/(ts[i]-ts[i-1]));
        return vals[vals.length-1];
    }
    /** Tint cahaya untuk foreground yang sama: malam biru gelap, fajar/
     *  senja hangat, siang terang. Gambarnya tidak pernah berganti. */
    private static ColorFilter sceneTint(float t,String season,boolean cloudy){
        float[] ts={0f,0.22f,0.45f,1f};
        float r=keyFloat(new float[]{0.30f,1.02f,1.02f,1.05f},ts,t);
        float g=keyFloat(new float[]{0.40f,0.80f,0.99f,1.02f},ts,t);
        float b=keyFloat(new float[]{0.72f,0.66f,0.98f,1.05f},ts,t);
        float sat=keyFloat(new float[]{0.96f,1.04f,1.03f,1.04f},ts,t);
        if(season.equals("winter")){sat*=0.90f;b*=1.06f;r*=0.96f;}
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
        if(glowA>0.01f){
            p.setShader(new RadialGradient(x,y,r*1.9f,
                new int[]{alpha(glowCol,(int)(85*glowA)),alpha(glowCol,0)},
                null,Shader.TileMode.CLAMP));
            c.drawCircle(x,y,r*1.9f,p); p.setShader(null);
        }
        p.setColor(core); c.drawCircle(x,y,r,p);
    }
    /** Pantulan matahari/bulan di danau, mengikuti posisi cakramnya. */
    private void drawReflection(Canvas c,int w,int h,float x,int col,float strength,long nowMs){
        if(strength<=0.02f)return;
        p.setStrokeCap(Paint.Cap.ROUND); p.setStyle(Paint.Style.STROKE);
        for(int i=0;i<26;i++){
            float fy=i/25f;
            float y=h*(0.805f+0.175f*fy);
            float spread=w*(0.035f+0.10f*fy);
            float wob=(float)Math.sin(nowMs/1600.0+i*2.39)*w*0.012f;
            float len=spread*(0.45f+0.55f*(float)Math.abs(Math.sin(i*12.9898)));
            p.setStrokeWidth(Math.max(1.5f,w*0.0035f));
            p.setColor(alpha(col,(int)(110*strength*(1f-fy*0.55f))));
            c.drawLine(x+wob-len/2f,y,x+wob+len/2f,y,p);
        }
        p.setStyle(Paint.Style.FILL);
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
        else if((code>=71&&code<=77)||code==85||code==86)v=0.07f;   // salju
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
        // pendaran mengikuti terang bulan sebenarnya
        float glowA=(float)(strength*(0.10+0.90*illum));
        if(glowA>0.01f){
            p.setShader(new RadialGradient(x,y,r*1.9f,
                new int[]{alpha(0xFFBFD6F2,(int)(70*glowA)),alpha(0xFFBFD6F2,0)},
                null,Shader.TileMode.CLAMP));
            c.drawCircle(x,y,r*1.9f,p); p.setShader(null);
        }
        // sisi gelap: earthshine sangat samar, lingkaran tetap terbaca
        p.setColor(alpha(0xFF9FB6CC,(int)(26*strength)));
        c.drawCircle(x,y,r,p);
        // bagian terang digambar per garis mendatar mengikuti terminator
        p.setStrokeCap(Paint.Cap.BUTT); p.setStyle(Paint.Style.STROKE);
        float step=Math.max(2f,r/42f);
        p.setStrokeWidth(step+0.6f);
        p.setColor(alpha(0xFFE8F0F8,(int)(255*Math.min(1f,0.18f+strength))));
        for(float dy=-r+step/2;dy<r;dy+=step){
            float dx=(float)Math.sqrt(Math.max(0,r*r-dy*dy));
            float term=x+(float)((waxing?k:-k)*dx);
            float x1=waxing?term:x-dx, x2=waxing?x+dx:term;
            if(x2-x1>0.8f)c.drawLine(x1,y+dy,x2,y+dy,p);
        }
        p.setStyle(Paint.Style.FILL);
        // kawah halus, hanya sekuat cahaya bulannya
        p.setColor(alpha(0xFFC9D8EA,(int)(80*strength*illum)));
        c.drawCircle(x-r*0.34f,y-r*0.28f,r*0.30f,p);
        c.drawCircle(x+r*0.30f,y+r*0.36f,r*0.22f,p);
        c.drawCircle(x+r*0.42f,y-r*0.42f,r*0.15f,p);
    }

    /** Helai awan tipis elegan: gradien radial elips sangat pipih,
     *  tepi memudar total ke transparan — tanpa tepi oval keras
     *  seperti awan v1.8/v1.9 yang ditandai pengguna. */
    private void drawWisp(Canvas c,float cx,float cy,float len,float thick,int col,int a){
        if(a<=2||len<=0||thick<=0)return;
        c.save(); c.translate(cx,cy); c.scale(1f,thick/len);
        p.setShader(new RadialGradient(0,0,len/2f,
            new int[]{alpha(col,a),alpha(col,(int)(a*0.45f)),alpha(col,0)},
            new float[]{0f,0.55f,1f},Shader.TileMode.CLAMP));
        c.drawCircle(0,0,len/2f,p); p.setShader(null);
        c.restore();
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
            for(int i=0;i<n;i++){
                int side=i==0?0:(i%2==1?1:-1);
                int rank=(i+1)/2;
                float bx=cx-dir*rank*w*0.045f;
                float by=cy+side*rank*h*0.016f
                    +(float)Math.sin(nowMs/2600.0+i*1.31)*h*0.0022f;
                float s=w*(flock==0?0.016f:0.012f)*(1f-rank*0.06f);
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
                              int weatherCode){
        double dayLen=Math.max(0.5,sunset-sunrise);
        double sunProgRaw=(hour-sunrise)/dayLen;             // 0 terbit, 1 tenggelam
        double nightLen=Math.max(0.5,24.0-dayLen);
        double sinceSet=hour>=sunset?hour-sunset:hour+(24.0-sunset);
        double moonProgRaw=sinceSet/nightLen;                // 0 bulan terbit, 1 tenggelam
        double elev=Math.sin(Math.PI*Math.max(-0.2,Math.min(1.2,sunProgRaw)));
        float t=clamp01((elev+0.22)/1.22);                  // 0 malam .. 1 siang
        float[] ts={0f,0.20f,0.42f,0.72f,1f};
        int skyTop=keyColor(new int[]{0xFF050D24,0xFF1B2A52,0xFF2E5F8A,0xFF176B96,0xFF0F6F9E},ts,t);
        int skyMid=keyColor(new int[]{0xFF0A1C3A,0xFF5A3D63,0xFF7FB0C9,0xFF4FA3B8,0xFF57B6C4},ts,t);
        int skyHor=keyColor(new int[]{0xFF16324F,0xFFE8845A,0xFFF2C184,0xFFBFE3D8,0xFFD9F0DC},ts,t);
        if(cloudy){ skyTop=lerpColor(skyTop,0xFF46525E,0.45f);
                    skyMid=lerpColor(skyMid,0xFF6B7885,0.45f);
                    skyHor=lerpColor(skyHor,0xFF9AA7B2,0.40f); }
        p.setShader(new LinearGradient(0,0,0,h,
            new int[]{skyTop,skyMid,skyHor,skyHor},
            new float[]{0f,0.42f,0.66f,1f},Shader.TileMode.CLAMP));
        c.drawRect(0,0,w,h,p); p.setShader(null);

        float sunR=w*0.155f, moonR=w*0.14f;
        float[] sunPos=null, moonPos=null;
        float sunStrength=0f, moonStrength=0f;
        // matahari: bergerak terus, termasuk saat baru muncul sedikit
        if(sunProgRaw>-0.10&&sunProgRaw<1.10){
            sunPos=arcPos(sunProgRaw,w,h);
            float low=clamp01(1.0-elev*1.6);                 // dekat cakrawala = oranye
            int core=lerpColor(0xFFFFF3B0,0xFFFF7A3C,low);
            // mendung/hujan: matahari tidak kelihatan, hanya pendaran samar
            float vis=skyVisibility(weatherCode);
            sunStrength=clamp01((elev+0.18)/0.5)*vis;
            if(vis>0.10f)drawDisc(c,sunPos[0],sunPos[1],sunR,
                     alpha(core,(int)(255*Math.min(1f,vis+0.25f))),
                     0xFFFFB35C,Math.max(0.10f,sunStrength));
            else if(sunStrength>0.005f) // tertutup awan: cahaya menyebar saja
                drawDisc(c,sunPos[0],sunPos[1],sunR*0.55f,
                     alpha(core,(int)(60*vis*20*0.05f)+14),
                     0xFFFFB35C,sunStrength*1.6f);
        }
        // bulan: terbit saat matahari tenggelam, berjalan semalaman
        if(moonProgRaw>-0.10&&moonProgRaw<1.10&&elev<0.12){
            moonPos=arcPos(moonProgRaw,w,h);
            float visM=Math.max(0.06f,skyVisibility(weatherCode));
            moonStrength=clamp01((0.12-elev)/0.35)*visM;
            // bentuk bulan menyesuaikan tanggal: sabit..purnama (v1.8)
            drawMoonPhase(c,moonPos[0],moonPos[1],moonR,nowMs,
                          clamp01((0.12-elev)/0.35)*Math.max(0.18f,visM));
        }
        // lanskap khas negara penuh satu layar; cahayanya berubah
        String countryKey=effCountry();
        Bitmap fg=foregroundBmpFor(countryKey);
        if(fg!=null){
            p.setAlpha(255); p.setShader(null);
            p.setColorFilter(sceneTint(t,season,cloudy));
            c.drawBitmap(fg,null,new RectF(0,0,w,h),p);
            p.setColorFilter(null);
            // lampu live: mati siang cerah, menyala bertahap senja->malam,
            // padam lagi fajar (mengikuti elevasi matahari setempat)
            float lampF=clamp01((0.10-elev)/0.30);
            lampF=lampF*lampF*(3f-2f*lampF);
            if(lampF>0.02f){
                Bitmap lamps=lampBmpFor(countryKey);
                if(lamps!=null){
                    p.setAlpha((int)(255*lampF));
                    c.drawBitmap(lamps,null,new RectF(0,0,w,h),p);
                    p.setAlpha(255);
                }
            }
        }else{ // cadangan bila aset gagal dimuat
            drawAmbience(c,bmp("element-earth.jpg",w),w,h,0f,nowMs,255,null,"element-earth.jpg");
        }
        // burung pagi/sore (sangat slow); landmark sudah penuh di aset
        drawBirds(c,w,h,nowMs,hour,sunrise,sunset,weatherCode);
        // pantulan di air mengikuti matahari/bulan (negara berair saja)
        boolean waterCountry=countryKey.equals("OTHER")||countryKey.equals("JP")
            ||countryKey.equals("SG")||countryKey.equals("VN")
            ||countryKey.equals("TH")||countryKey.equals("HK")
            ||countryKey.equals("KH")||countryKey.equals("KR");
        if(waterCountry&&sunPos!=null&&sunStrength>=moonStrength)
            drawReflection(c,w,h,sunPos[0],0xFFFFC978,sunStrength,nowMs);
        else if(waterCountry&&moonPos!=null)
            drawReflection(c,w,h,moonPos[0],0xFFDCE9F8,moonStrength*0.8f,nowMs);
        // v2.5: kapal/jung berlayar sangat pelan bolak-balik di lanskap
        // berair (di atas pantulan matahari/bulan, di bawah cuaca/pesawat
        // yang digambar sesudahnya di draw()).
        drawBoat(c,w,h,nowMs,t,elev,weatherCode,countryKey);
        // lampu mercusuar menyala malam hari (hanya scene OTHER)
        float lamp=countryKey.equals("OTHER")?clamp01((0.12-elev)/0.35):0f;
        if(lamp>0.02f){
            float lx=w*0.785f, ly=h*0.4925f;
            float sway=(float)Math.sin(nowMs/9000.0)*h*0.012f;
            Path beam=new Path();
            beam.moveTo(lx,ly); beam.lineTo(w,ly-h*0.055f+sway);
            beam.lineTo(w,ly+h*0.075f+sway); beam.close();
            p.setColor(alpha(0xFFFFE9A8,(int)(34*lamp))); c.drawPath(beam,p);
            p.setShader(new RadialGradient(lx,ly,w*0.06f,
                new int[]{alpha(0xFFFFE9A8,(int)(150*lamp)),alpha(0xFFFFE9A8,0)},
                null,Shader.TileMode.CLAMP));
            c.drawCircle(lx,ly,w*0.06f,p); p.setShader(null);
        }
    }
    /** Filter musim: musim dingin benar-benar dingin (desaturasi + biru),
     *  bukan coklat musim gugur; musim lain segar/hangat. */
    private static ColorFilter seasonFilter(String season,boolean cloudy,double elev){
        float sat; float rB=1f,gB=1f,bB=1f;
        switch(season){
            case "winter": sat=0.62f; rB=0.82f; gB=0.92f; bB=1.12f; break;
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
        float x=(float)(east?-0.12+1.24*prog:1.12-1.24*prog)*w;
        float altF=clamp01((altitude-2000f)/10000f);
        float y=h*(0.30f-0.14f*altF)-(float)prog*h*0.03f
            +(float)Math.sin(nowMs/5200.0)*h*0.0015f;
        // contrail memudar di belakang, tiga ruas makin tipis
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<3;i++){
            float x1=x-dir*w*(0.012f+i*0.085f);
            float x2=x-dir*w*(0.012f+(i+1)*0.085f);
            float y1=y+h*0.004f*i, y2=y+h*0.004f*(i+1);
            p.setStrokeWidth(Math.max(1f,w*(0.0032f-i*0.0009f)));
            p.setColor(alpha(day?0xFFFFFFFF:0xFFC8DCFF,
                (day?105:58)-i*(day?32:17)));
            c.drawLine(x1,y1,x2,y2,p);
        }
        p.setStyle(Paint.Style.FILL);
        // siluet pesawat minimalis
        float s=w*0.017f;
        p.setColor(alpha(day?0xFFF5F8FF:0xFFB4C3DC,day?195:175));
        Path body=new Path();
        body.moveTo(x+dir*s,y);
        body.lineTo(x-dir*s*0.75f,y-s*0.26f);
        body.lineTo(x-dir*s*0.95f,y-s*0.68f);
        body.lineTo(x-dir*s*1.05f,y+s*0.16f);
        body.close(); c.drawPath(body,p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(Math.max(1.4f,w*0.0026f));
        c.drawLine(x+dir*s*0.1f,y,x-dir*s*0.42f,y+s*0.58f,p); // sayap
        p.setStyle(Paint.Style.FILL);
        if(!day&&Math.sin(nowMs/700.0)>0.86){ // strobe merah pelan
            p.setColor(alpha(0xFFFF5555,235));
            c.drawCircle(x,y,Math.max(2f,w*0.0028f),p);
        }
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
            case "VN":    return new float[]{0,0.928f,0.24f,0.76f,0.34f,300f};
            case "HK":    return new float[]{1,0.930f,0.25f,0.75f,0.36f,320f};
            case "SG":    return new float[]{2,0.932f,0.23f,0.77f,0.30f,280f};
            case "JP":    return new float[]{3,0.930f,0.24f,0.76f,0.26f,340f};
            case "KR":    return new float[]{4,0.936f,0.27f,0.73f,0.22f,360f};
            case "TH":    return new float[]{5,0.930f,0.25f,0.75f,0.36f,260f};
            case "KH":    return new float[]{6,0.942f,0.28f,0.72f,0.20f,380f};
            case "OTHER": return new float[]{7,0.888f,0.26f,0.74f,0.24f,340f};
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
        double ease=0.5-0.5*Math.cos(2*Math.PI*phase);         // 0->1->0, pelan di ujung
        double vel=Math.sin(2*Math.PI*phase);                  // arah & kecepatan sesaat
        float x=(float)(sp[2]+(sp[3]-sp[2])*ease)*w;
        float s=sp[4]*w;                                       // panjang kapal (px)
        float bob=(float)Math.sin(nowMs/2900.0+offset*6.28)*h*0.0013f;
        float y=sp[1]*h+bob;
        float flip=(float)Math.max(-1,Math.min(1,vel*2.6));    // berputar halus di ujung
        float speed=(float)Math.abs(vel);
        float nightF=clamp01((0.10-elev)/0.30);
        nightF=nightF*nightF*(3f-2f*nightF);                   // seirama lampu gedung
        // pantulan badan/layar di air: cermin gepeng, sangat samar, bergoyang
        c.save();
        c.translate(x+(float)Math.sin(nowMs/1700.0)*w*0.004f,y+h*0.004f);
        c.scale(flip,-0.40f);
        drawBoatShape(c,type,s,t,nightF,0.15f*fade,nowMs,true);
        c.restore();
        // wake: garis V + ruas memudar di belakang buritan, sekuat kecepatan
        if(speed>0.04f){
            float dir=vel>=0?1f:-1f;
            p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
            for(int i=0;i<4;i++){
                float bx=x-dir*s*(0.46f+i*0.17f);
                float spread=s*(0.05f+i*0.075f);
                float wob=(float)Math.sin(nowMs/1500.0+i*1.9)*s*0.012f;
                p.setStrokeWidth(Math.max(1.2f,w*(0.0028f-i*0.0005f)));
                p.setColor(alpha(0xFFEAF6FF,(int)(74*fade*speed*(1f-i*0.22f))));
                c.drawLine(bx,y+s*0.035f+wob,bx-dir*s*0.13f,y+s*0.035f+spread+wob,p);
                c.drawLine(bx,y+s*0.035f-wob,bx-dir*s*0.13f,y+s*0.035f-spread*0.55f-wob,p);
            }
            // riak kecil di haluan
            p.setStrokeWidth(Math.max(1.2f,w*0.0024f));
            p.setColor(alpha(0xFFEAF6FF,(int)(58*fade*speed)));
            float bowX=x+dir*s*0.50f;
            c.drawArc(new RectF(bowX-s*0.07f,y-s*0.012f,bowX+s*0.07f,y+s*0.055f),
                      dir>0?-38f:142f,76f,false,p);
            p.setStyle(Paint.Style.FILL);
        }
        // badan kapal: miring sangat halus mengikuti ombak kecil
        c.save();
        c.translate(x,y);
        c.rotate((float)Math.sin(nowMs/3400.0+offset*6.28)*1.1f*(vel>=0?1f:-1f));
        c.scale(flip,1f);
        drawBoatShape(c,type,s,t,nightF,fade,nowMs,false);
        c.restore();
        // lampu kapal malam: pendaran lentera + jejak cahaya di air
        if(nightF>0.03f){
            float lx=x+boatLampX(type)*s*(vel>=0?1f:-1f)*Math.max(0.25f,Math.abs(flip));
            float ly=y-boatLampY(type)*s+bob*0.4f;
            float flick=0.92f+0.08f*(float)Math.sin(nowMs/2300.0);
            float lr=s*0.16f;
            p.setShader(new RadialGradient(lx,ly,lr,
                new int[]{alpha(0xFFFFC978,(int)(120*nightF*fade*flick)),
                          alpha(0xFFFFC978,0)},null,Shader.TileMode.CLAMP));
            c.drawCircle(lx,ly,lr,p); p.setShader(null);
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
        Calendar cal=Calendar.getInstance(); // zona waktu setempat perangkat
        cal.setTimeInMillis(nowMs);
        double hour=cal.get(Calendar.HOUR_OF_DAY)+cal.get(Calendar.MINUTE)/60.0
                   +cal.get(Calendar.SECOND)/3600.0;
        if(overrideHour>=0)hour=overrideHour%24.0;
        double lat=Weather.lat(ctx), lon=Weather.lon(ctx);
        double[] st=sunTimes(cal,lat,lon); double sunrise=st[0],sunset=st[1];
        int srMin=Weather.sunriseMin(ctx), ssMin=Weather.sunsetMin(ctx);
        if(srMin>0&&ssMin>srMin){ sunrise=srMin/60.0; sunset=ssMin/60.0; } // dari cuaca setempat
        String season=Weather.seasonKey(lat,cal.get(Calendar.MONTH)+1);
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
            drawOneScene(c,w,h,nowMs,hour,sunrise,sunset,season,cloudy,weatherCode);
            waterWeight=nightF; // bintang hanya saat malam
        }
        if(cloudy){p.setColor(alpha(0xFF2E3B48,42));c.drawRect(0,0,w,h,p);}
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
        float starA=nightF*Math.max(0.35f,starVis);
        if(starA>0.02f){
            long effMs=nowMs;
            if(overrideHour>=0){ // slider/simulasi ikut menggeser langit asli
                double realHour=cal.get(Calendar.HOUR_OF_DAY)
                    +cal.get(Calendar.MINUTE)/60.0+cal.get(Calendar.SECOND)/3600.0;
                effMs=nowMs+(long)((overrideHour-realHour)*3600000.0);
            }
            double lst=lstHours(effMs,lon);
            double latR=Math.toRadians(lat);
            float parX=(offsetX-0.5f)*w*0.012f;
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
                float tw=0.72f+0.28f*(float)Math.sin(nowMs/4600.0+i*2.17);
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
                float bright=(float)Math.max(0.35,Math.min(1.0,1.08-mag*0.20));
                float tw=0.80f+0.20f*(float)Math.sin(nowMs/5200.0+i*1.93);
                int col=STAR_COLORS[(int)STARS[i][3]];
                float rr=(float)(3.7-mag*0.68)*(w/1080f);
                rr=Math.max(1.4f,rr);
                if(mag<1.6){ // pendaran lembut bintang terang
                    p.setShader(new RadialGradient(sx,sy,rr*4.2f,
                        new int[]{alpha(col,(int)(74*starA*bright*tw)),alpha(col,0)},
                        null,Shader.TileMode.CLAMP));
                    c.drawCircle(sx,sy,rr*4.2f,p); p.setShader(null);
                }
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
        }
        // cahaya mercusuar Water: pendaran diam sangat lembut (tanpa sapuan berputar)
        if(mode!=null&&!mode.equals("auto")&&waterWeight>0.25f&&nightF>0.25f){
            float lx=w*0.845f, ly=h*0.398f;
            p.setShader(new RadialGradient(lx,ly,w*0.05f,
                new int[]{alpha(0xFFFFE9A8,(int)(90*waterWeight*nightF)),
                          alpha(0xFFFFE9A8,0)},null,Shader.TileMode.CLAMP));
            c.drawCircle(lx,ly,w*0.05f,p);p.setShader(null);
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
        if(season.equals("spring")||season.equals("autumn")){
            int col=season.equals("spring")?0xFFFFC7D9:0xFFFF9A4D;
            for(int i=0;i<42;i++){
                float x=((i*89.3f+nowMs*0.004f+(float)Math.sin(nowMs/900.0+i*1.7)*26)%(w+60))-30;
                float y=((i*113.7f+nowMs*0.007f*(1+(i%3)*0.25f))%h);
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
                p.setColor(alpha(0xFFFFF2C4,36+(i%4)*14));
                c.drawCircle(x,y,(1.1f+(i%3)*0.7f)*(w/1080f),p);
            }
        }else if(season.equals("winter")){
            p.setColor(alpha(0xFFBFD9F2,22)); c.drawRect(0,0,w,h,p);
            // tanah bersalju musim dingin di bagian bawah lukisan
            p.setShader(new LinearGradient(0,h*0.72f,0,h,
                new int[]{alpha(0xFFE8F2FA,0),alpha(0xFFE8F2FA,day?96:52)},
                null,Shader.TileMode.CLAMP));
            c.drawRect(0,h*0.72f,w,h,p); p.setShader(null);
            boolean snowing=(weatherCode>=71&&weatherCode<=77)||weatherCode==85||weatherCode==86;
            if(!snowing)for(int i=0;i<46;i++){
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
        if(weatherCode>=2||cloudPct>40){
            int bands=cloudPct>75?5:(cloudy?4:3);
            int col=day?0xFFFFFFFF:0xFFB9CCE0;
            for(int i=0;i<bands;i++){
                float y=h*(0.09f+i*0.105f)+(float)Math.sin(nowMs/24000.0+i*1.7)*h*0.004f;
                float drift=(float)(((nowMs/420000.0)+i*0.29)%1.50-0.25)*w;
                int a=cloudy?30:17;
                for(int k=0;k<3;k++){
                    float cx=drift+w*(k*0.27f+((i*37+k*13)%10)*0.011f);
                    float len=w*(0.36f+0.09f*((i+k)%3));
                    float thick=h*(0.013f+0.004f*((i+2*k)%3));
                    float cy=y+(k-1)*h*0.017f;
                    drawWisp(c,cx,cy,len,thick,col,a-k*5);
                    // inti helai sedikit lebih terang, tetap tipis
                    drawWisp(c,cx,cy-h*0.003f,len*0.55f,thick*0.55f,col,(a-k*5)/2);
                }
            }
        }
        // cuaca setempat — halus
        boolean rain=(weatherCode>=51&&weatherCode<=67)||(weatherCode>=80&&weatherCode<=82)||weatherCode>=95;
        boolean snow=(weatherCode>=71&&weatherCode<=77)||weatherCode==85||weatherCode==86;
        if(rain){
            boolean drizzle=weatherCode>=51&&weatherCode<=57;
            int n=drizzle?25:28; // 25-28 garis tipis (spesifikasi tahap 2: ~25-30)
            p.setStrokeWidth(Math.max(1f,w*0.0016f));
            p.setStrokeCap(Paint.Cap.ROUND);p.setStyle(Paint.Style.STROKE);
            for(int i=0;i<n;i++){
                float x=((i*173.7f+nowMs*0.012f)%(w+60))-30;
                float y=((i*231.3f+nowMs*(drizzle?0.045f:0.085f))%h); // jatuh sangat pelan
                p.setColor(alpha(0xFFD8F2FF,52+(i%3)*12)); // opasitas ~30%
                c.drawLine(x,y,x-w*0.004f,y+h*(drizzle?0.008f:0.014f),p);
            }
            p.setStyle(Paint.Style.FILL);
        }
        // Tahap 2.4: bersalju, atau suhu <=0°C = nuansa salju dingin
        // (sangat samar bila langit cerah, lebih jelas saat presipitasi).
        if(snow||(tempC<=0.0&&!rain)){
            int snowA=snow?72:30;
            for(int i=0;i<28;i++){ // 28 butir lembut (spesifikasi: ~25-35)
                float x=((i*167.3f+(float)Math.sin(nowMs/2400.0+i*1.7)*26)%(w+50))-25;
                float y=((i*197.7f+nowMs*0.007f*(1+(i%3)*0.25f))%h);
                p.setColor(alpha(0xFFFFFFFF,snowA+(i%5)*14));
                c.drawCircle(x,y,(1.3f+(i%4)*0.9f)*(w/1080f),p);
            }
        }
        if(weatherCode==45||weatherCode==48){
            for(int i=0;i<5;i++){
                float y=h*(0.45f+i*0.11f)+(float)Math.sin(nowMs/7000.0+i)*h*0.006f;
                p.setShader(new LinearGradient(0,y-h*0.022f,0,y+h*0.022f,
                    new int[]{alpha(0xFFDCE8F0,0),alpha(0xFFDCE8F0,26),alpha(0xFFDCE8F0,0)},
                    null,Shader.TileMode.CLAMP));
                c.drawRect(0,y-h*0.022f,w,y+h*0.022f,p);p.setShader(null);
            }
        }
        // pesawat radar asli melintas sesekali di langit atas
        drawPlane(c,w,h,nowMs,day,weatherCode);
        // riak sentuhan tipis
        if(ripples!=null)for(Ripple r:ripples){
            float age=(nowMs-r.at)/1300f; if(age<0||age>1)continue;
            p.setStyle(Paint.Style.STROKE);
            for(int k=0;k<2;k++){
                float a=age-k*0.16f; if(a<=0)continue;
                p.setStrokeWidth(2.2f-k*0.6f);
                p.setColor(alpha(0xFFBFEFFF,(int)(150*(1-a))));
                c.drawCircle(r.x,r.y,w*0.20f*a,p);
            }
            p.setStyle(Paint.Style.FILL);
        }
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
            String l2=Weather.seasonLabel(lat,cal.get(Calendar.MONTH)+1)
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
    public static String label(int code){
        if(code==0)return"Cerah"; if(code==1)return"Cerah berawan"; if(code==2)return"Berawan";
        if(code==3)return"Mendung"; if(code==45||code==48)return"Berkabut";
        if(code>=51&&code<=57)return"Gerimis"; if((code>=61&&code<=67)||(code>=80&&code<=82))return"Hujan";
        if((code>=71&&code<=77)||code==85||code==86)return"Salju"; if(code>=95)return"Badai petir";
        return"Berawan";
    }
}
