package id.wahyu.sailfishwallpaper;

/** v3.5.4 logika murni mesin live: tanpa Android, supaya bisa diuji
 *  otomatis di JVM biasa (tests/LiveLogicTest.java, run-tests.sh).
 *  Weather/LiveEngine memakai fungsi ini; perilaku visual tidak
 *  berubah, hanya strukturnya yang dipusatkan dan teruji. */
public final class LiveLogic {
    private LiveLogic(){}

    /** Musim menurut lintang & bulan setempat. Tropis: hujan/kemarau. */
    public static String seasonKey(double lat,int month){ // month 1-12
        if(Math.abs(lat)<=23.5){
            boolean rainy = (month>=11||month<=4);
            return rainy?"rainy":"dry";
        }
        int m = lat<0 ? ((month+5)%12)+1 : month;
        if(m>=3&&m<=5)return "spring";
        if(m>=6&&m<=8)return "summer";
        if(m>=9&&m<=11)return "autumn";
        return "winter";
    }

    /** Simbol MET Norway -> kode WMO yang dipakai renderer. */
    public static int metSymbolToWmo(String s){
        if(s==null)return 3;
        String b=s.replace("_day","").replace("_night","").replace("_polartwilight","");
        if(b.equals("clearsky"))return 0;
        if(b.equals("fair"))return 1;
        if(b.equals("partlycloudy"))return 2;
        if(b.equals("cloudy"))return 3;
        if(b.equals("fog"))return 45;
        if(b.contains("thunder"))return 95;
        if(b.contains("snow"))return b.contains("heavy")?75:73;
        if(b.contains("sleet"))return 71;
        if(b.contains("drizzle"))return 53;
        if(b.contains("rain"))return b.contains("heavy")?82:(b.contains("light")?61:63);
        return 3;
    }

    /** Alpha kasagumo dari riwayat hujan (logika v3.4.3, dipindah
     *  apa adanya agar teruji): penuh 0-120 mnt sesudah hujan reda,
     *  memudar 121-180 mnt, pemicu sekunder lembap berawan, hilang
     *  saat badai/hujan deras. */
    public static float kasagumoAlpha(int minutesSinceRainEnd,boolean rainingNow,
            int humidity,int cloudCover,int codeNow){
        float alpha=0f;
        if(!rainingNow&&minutesSinceRainEnd>=0){
            if(minutesSinceRainEnd<=120)alpha=1f;
            else if(minutesSinceRainEnd<=180)
                alpha=1f-(minutesSinceRainEnd-120)/60f*0.65f;
        }
        if(!rainingNow&&humidity>=75&&cloudCover>=50&&cloudCover<=92)
            alpha=Math.max(alpha,0.65f);
        if(codeNow>=95||codeNow==65||codeNow==67||codeNow==82)alpha=0f;
        return alpha;
    }

    public static boolean isRainingCode(int code){
        return (code>=51&&code<=67)||(code>=80&&code<=82)||code>=95;
    }
    public static boolean isSnowCode(int code){
        return code==71||code==73||code==75||code==77||code==85||code==86;
    }

    /** Jeda coba lagi sesudah fetch gagal beruntun: 15,30,60,120 mnt
     *  (dulu tetap 15 mnt; gagal terus = makin jarang, hemat baterai
     *  dan kuota, data cache tetap dipakai). */
    public static int backoffMinutes(int failStreak){
        if(failStreak<=0)return 15;
        long m=15L<<Math.min(failStreak,3);
        return (int)Math.min(m,120L);
    }

    public static long ageMinutes(long atMs,long nowMs){
        if(atMs<=0)return Long.MAX_VALUE;
        return Math.max(0L,(nowMs-atMs)/60000L);
    }
    public static boolean isStale(long atMs,long nowMs,long maxAgeMinutes){
        return ageMinutes(atMs,nowMs)>=maxAgeMinutes;
    }

    /** Hemat baterai layar mati: jangan bangunkan jaringan bila layar
     *  mati dan data masih cukup segar; saat layar menyala engine
     *  wallpaper langsung refresh, jadi tidak ada yang basi terlihat. */
    public static boolean shouldSkipNetwork(boolean screenOn,
            long weatherAgeMinutes,long flightAgeMinutes){
        return !screenOn&&weatherAgeMinutes<45&&flightAgeMinutes<20;
    }

    public static double clamp(double v,double lo,double hi,double fallback){
        if(Double.isNaN(v)||Double.isInfinite(v))return fallback;
        return Math.max(lo,Math.min(hi,v));
    }
    public static int clampInt(int v,int lo,int hi){
        return Math.max(lo,Math.min(hi,v));
    }
    /** Rentang wajar data live; nilai API yang aneh dijepit supaya
     *  tidak merusak visual (mis. angin 9999 km/jam). -1 = belum ada
     *  data, dipertahankan untuk field yang memakai penanda itu. */
    public static double sanitizeTemp(double v){ return clamp(v,-60,60,5); }
    public static double sanitizeWind(double v){ return clamp(v,0,250,0); }
    public static double sanitizeWindDir(double v){
        if(Double.isNaN(v)||Double.isInfinite(v))return 270;
        double d=v%360.0; return d<0?d+360.0:d;
    }
    public static int sanitizePercent(int v){ return v<0?-1:clampInt(v,0,100); }
    public static int sanitizeHumidity(int v){ return v<0?-1:clampInt(v,0,100); }
    public static double sanitizeLat(double v){ return clamp(v,-90,90,36.97); }
    public static double sanitizeLon(double v){ return clamp(v,-180,180,127.54); }
    public static int sanitizeMinuteOfDay(int v){
        return (v<0||v>=1440)?-1:v;
    }

    // ===== v3.5.5 panel status data live (label murni, teruji) =====
    /** Umur data untuk panel: belum ada / baru saja / mnt / jam. */
    public static String ageLabel(long atMs,long nowMs){
        if(atMs<=0)return "belum ada data";
        long age=ageMinutes(atMs,nowMs);
        if(age<1)return "baru saja";
        if(age<60)return age+" mnt lalu";
        long h=age/60, m=age%60;
        return m==0?h+" jam lalu":h+" jam "+m+" mnt lalu";
    }
    /** Kesegaran data cuaca: segar <45 mnt, cukup <3 jam, basi sesudahnya. */
    public static String freshnessLabel(long atMs,long nowMs){
        if(atMs<=0)return "kosong";
        long age=ageMinutes(atMs,nowMs);
        return age<45?"segar":age<180?"cukup":"basi";
    }
    /** Arah mata angin 8 arah dari derajat (arah datangnya angin). */
    public static String compassLabel(double deg){
        String[] d={"U","TL","T","TG","S","BD","B","BL"};
        int i=(int)Math.round(sanitizeWindDir(deg)/45.0)%8;
        return d[i];
    }
    /** Menit hari -> HH:MM, -1 = strip. */
    public static String minuteLabel(int minuteOfDay){
        if(minuteOfDay<0||minuteOfDay>=1440)return "-";
        int h=minuteOfDay/60, m=minuteOfDay%60;
        return (h<10?"0":"")+h+":"+(m<10?"0":"")+m;
    }
}
