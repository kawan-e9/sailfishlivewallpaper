package id.wahyu.sailfishwallpaper;

/** v3.5.4 logika murni mesin live: tanpa Android, supaya bisa diuji
 *  otomatis di JVM biasa (tests/LiveLogicTest.java, run-tests.sh).
 *  Weather/LiveEngine memakai fungsi ini; perilaku visual tidak
 *  berubah, hanya strukturnya yang dipusatkan dan teruji. */
public final class LiveLogic {
    private LiveLogic(){}

    /** Musim menurut lintang & bulan setempat. Tropis: hujan/kemarau. */
    public static String seasonKey(double lat,int month){ // month 1-12
        if(Double.isNaN(lat)||Double.isInfinite(lat))lat=36.97;
        month=((month-1)%12+12)%12+1; // bulan di luar 1-12 dinormalkan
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

    /** v3.6.1 kalender PER SCENE: Korea/Jepang selalu 4 musim belahan
     *  utara menurut bulan kalender negaranya (sakura semi Mar-Mei,
     *  panas Jun-Agu, gugur Sep-Nov, dingin Des-Feb; Desember tidak
     *  mekar), walau HP sedang di tropis/belahan selatan atau lanskap
     *  dikunci. Mercusuar (OTHER) mengikuti lintang lokasi asli. */
    public static String sceneSeasonKey(String key,double lat,int month){
        if("KR".equals(key)||"JP".equals(key))
            return seasonKey(37.5,month);
        return seasonKey(lat,month);
    }
    /** Zona waktu kalender scene: KR Asia/Seoul, JP Asia/Tokyo,
     *  Mercusuar zona perangkat (null = pakai default perangkat). */
    public static String sceneTimeZoneId(String key){
        if("KR".equals(key))return "Asia/Seoul";
        if("JP".equals(key))return "Asia/Tokyo";
        return null;
    }
    /** Tabel hari besar cadangan per scene (live Nager.Date tetap
     *  didahulukan). Mercusuar tidak punya hari besar KR/JP. */
    public static String holidayTableName(String key,int y,int mo,int d){
        String md=mo+"-"+d;
        if("KR".equals(key)){
            if((y==2026&&md.equals("2-17"))||(y==2027&&md.equals("2-6"))
                    ||(y==2028&&md.equals("1-26")))return "Seollal";
            if((y==2026&&md.equals("9-25"))||(y==2027&&md.equals("9-15"))
                    ||(y==2028&&md.equals("10-3")))return "Chuseok";
            if(md.equals("1-1"))return "Tahun Baru";
            if(md.equals("3-1"))return "Samiljeol";
            if(md.equals("5-5"))return "Hari Anak";
            if(md.equals("6-6"))return "Hyeonchungil";
            if(md.equals("8-15"))return "Gwangbokjeol";
            if(md.equals("10-3"))return "Gaecheonjeol";
            if(md.equals("10-9"))return "Hangeul";
            if(md.equals("12-25"))return "Natal";
            return null;
        }
        if("JP".equals(key)){
            if(md.equals("1-1"))return "Tahun Baru";
            if(md.equals("2-3"))return "Setsubun";
            if(md.equals("2-11"))return "Kenkoku Kinen";
            if(md.equals("2-23"))return "Tenno Tanjobi";
            if(md.equals("3-3"))return "Hinamatsuri";
            if(md.equals("4-29"))return "Showa no Hi";
            if(mo==5&&d>=3&&d<=5)return "Golden Week";
            if(md.equals("7-7"))return "Tanabata";
            if(md.equals("8-11"))return "Yama no Hi";
            if(mo==8&&d>=13&&d<=16)return "Obon";
            if(md.equals("11-3"))return "Bunka no Hi";
            if(md.equals("11-23"))return "Kinro Kansha";
            if(md.equals("12-25"))return "Natal";
            return null;
        }
        return null;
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
        // v3.6.0 audit: timestamp masa depan (jam HP mundur / zona
        // waktu berubah) dulu terbaca umur 0 = segar selamanya,
        // refresh tidak pernah jalan lagi. Toleransi skew 5 mnt,
        // selebihnya dianggap basi supaya data dimuat ulang.
        if(atMs-nowMs>5*60*1000L)return Long.MAX_VALUE;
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
    public static double sanitizeLon(double v){
        if(Double.isNaN(v)||Double.isInfinite(v))return 127.54;
        // bujur melingkar: 181 = -179 (date line), bukan dijepit 180
        double d=((v+540.0)%360.0+360.0)%360.0-180.0;
        return d;
    }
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
    // ===== v3.5.7 sumber tambahan (murni, teruji) =====
    /** Kelas cuaca JMA (kode 100-an cerah, 200 mendung, 300 hujan,
     *  400 salju) untuk silang-periksa kasagumo Fuji. */
    public static String jmaClass(int code){
        if(code>=100&&code<200)return "cerah";
        if(code>=200&&code<300)return "mendung";
        if(code>=300&&code<400)return "hujan";
        if(code>=400&&code<500)return "salju";
        return "tidak tahu";
    }
    /** Kaki (adsb.fi alt_baro) -> meter; <=0 = tidak diketahui. */
    public static float feetToMeters(double feet){
        if(Double.isNaN(feet)||Double.isInfinite(feet)||feet<=0)return -1f;
        return (float)(feet*0.3048);
    }
    /** Nama hari libur Nager.Date -> nama visual PER SCENE: nama yang
     *  sama tidak tertukar negara (Children's Day JP = Golden Week,
     *  KR = Hari Anak; Liberation KR saja, dst). */
    public static String holidayVisualNameFor(String key,String name){
        if(name==null||name.isEmpty())return null;
        if("JP".equals(key)){
            if(name.contains("Constitution")||name.contains("Greenery")
                    ||name.contains("Children"))return "Golden Week";
            if(name.contains("Coming of Age"))return "Seijin no Hi";
            if(name.contains("Foundation"))return "Kenkoku Kinen";
            if(name.contains("Emperor"))return "Tenno Tanjobi";
            if(name.contains("Vernal Equinox"))return "Shunbun no Hi";
            if(name.contains("Showa"))return "Showa no Hi";
            if(name.contains("Marine"))return "Umi no Hi";
            if(name.contains("Mountain"))return "Yama no Hi";
            if(name.contains("Respect for the Aged"))return "Keiro no Hi";
            if(name.contains("Autumnal Equinox"))return "Shubun no Hi";
            if(name.contains("Sports"))return "Supotsu no Hi";
            if(name.contains("Culture"))return "Bunka no Hi";
            if(name.contains("Labour Thanksgiving")
                    ||name.contains("Labor Thanksgiving"))
                return "Kinro Kansha";
        }
        if("KR".equals(key)){
            if(name.contains("Independence Movement"))return "Samiljeol";
            if(name.contains("Buddha"))return "Buddha";
            if(name.contains("Memorial"))return "Hyeonchungil";
            if(name.contains("National Foundation"))return "Gaecheonjeol";
        }
        return holidayVisualName(name);
    }
    /** Nama hari libur Nager.Date -> nama visual yang sudah ada. */
    public static String holidayVisualName(String name){
        if(name==null||name.isEmpty())return null;
        if(name.contains("Lunar New Year"))return "Seollal";
        if(name.contains("Chuseok")||name.contains("Mid-Autumn"))
            return "Chuseok";
        if(name.contains("Children"))return "Hari Anak";
        if(name.contains("Liberation"))return "Gwangbokjeol";
        if(name.contains("Hangeul"))return "Hangeul";
        if(name.contains("Christmas"))return "Natal";
        if(name.contains("New Year"))return "Tahun Baru";
        return name;
    }
    /** Merek HP -> keluarga panduan latar. */
    public static String brandFamily(String manufacturer,String brand){
        String m=((manufacturer==null?"":manufacturer)+" "
                 +(brand==null?"":brand)).toLowerCase(java.util.Locale.ROOT);
        if(m.contains("samsung"))return "samsung";
        if(m.contains("vivo")||m.contains("iqoo"))return "vivo";
        return "lain";
    }

    // ===== v3.5.9 adapter provider alternatif (murni, teruji) =====
    /** Ikon Visual Crossing -> kode WMO renderer. */
    public static int visualCrossingIconToWmo(String icon){
        if(icon==null)return 3;
        String b=icon.toLowerCase(java.util.Locale.ROOT);
        if(b.contains("thunder"))return 95;
        if(b.contains("snow"))return b.contains("showers")?85:73;
        if(b.contains("rain"))return b.contains("showers")?81:63;
        if(b.contains("fog"))return 45;
        if(b.contains("wind"))return 2;
        if(b.equals("clear-day")||b.equals("clear-night"))return 0;
        if(b.contains("partly-cloudy"))return 2;
        if(b.contains("cloudy"))return 3;
        return 3;
    }
    /** Kode cuaca Tomorrow.io -> WMO. */
    public static int tomorrowCodeToWmo(int code){
        switch(code){
            case 1000: return 0; case 1100: return 1;
            case 1101: return 2; case 1102: case 1001: return 3;
            case 2000: case 2100: return 45;
            case 4000: return 51; case 4200: return 61;
            case 4001: return 63; case 4201: return 65;
            case 5000: return 73; case 5100: return 71;
            case 5001: return 75; case 5101: return 75;
            case 6000: case 6200: return 66; case 6001: case 6201: return 67;
            case 7000: case 7101: case 7102: return 77;
            case 8000: return 95;
            default: return 3;
        }
    }
    /** Kode kondisi WeatherAPI.com -> WMO (subset umum). */
    public static int weatherApiCodeToWmo(int code){
        switch(code){
            case 1000: return 0; case 1003: return 2;
            case 1006: case 1009: return 3;
            case 1030: case 1135: case 1147: return 45;
            case 1063: case 1180: case 1183: return 61;
            case 1186: case 1189: return 63;
            case 1192: case 1195: case 1243: case 1246: return 65;
            case 1069: case 1204: case 1207: return 66;
            case 1072: case 1168: case 1171: case 1198: case 1201: return 67;
            case 1150: case 1153: return 51;
            case 1066: case 1210: case 1213: case 1255: return 71;
            case 1216: case 1219: return 73;
            case 1222: case 1225: case 1258: return 75;
            case 1114: case 1117: case 1237: return 77;
            case 1087: case 1273: case 1276: case 1279: case 1282: return 95;
            default: return 3;
        }
    }
    /** Ikon AccuWeather (1-44) -> WMO (subset umum). */
    public static int accuWeatherIconToWmo(int icon){
        if(icon==1||icon==2||icon==33||icon==34)return 0;
        if(icon==3||icon==4||icon==35||icon==36)return 1;
        if(icon==5||icon==6||icon==7||icon==8||icon==38)return 3;
        if(icon==11)return 45;
        if(icon==12||icon==13||icon==39)return 61;
        if(icon==14||icon==18||icon==40)return 63;
        if(icon==15||icon==16||icon==17||icon==41||icon==42)return 95;
        if(icon==19||icon==20||icon==43)return 71;
        if(icon==21||icon==22||icon==44)return 73;
        if(icon==23)return 75;
        if(icon==24||icon==25||icon==26||icon==29)return 66;
        if(icon==32)return 2;
        return 3;
    }
    /** Teks singkat NOAA/NWS -> WMO. */
    public static int noaaTextToWmo(String text){
        if(text==null)return 3;
        String b=text.toLowerCase(java.util.Locale.ROOT);
        if(b.contains("thunder"))return 95;
        if(b.contains("snow"))return b.contains("heavy")?75:73;
        if(b.contains("freezing"))return 67;
        if(b.contains("drizzle"))return 53;
        if(b.contains("rain")||b.contains("showers"))
            return b.contains("heavy")?65:63;
        if(b.contains("fog"))return 45;
        if(b.contains("mostly cloudy")||b.contains("overcast"))return 3;
        if(b.contains("partly"))return 2;
        if(b.contains("mostly sunny")||b.contains("mostly clear"))return 1;
        if(b.contains("sunny")||b.contains("clear"))return 0;
        if(b.contains("cloudy"))return 3;
        return 3;
    }
    /** Cache TTL: segar bila umur < TTL (ms). */
    public static boolean ttlFresh(long atMs,long nowMs,long ttlMs){
        // timestamp masa depan jauh = tidak segar (lihat ageMinutes)
        return atMs>0&&atMs-nowMs<=5*60*1000L&&nowMs-atMs<ttlMs;
    }
    /** Wilayah AS kasar untuk NOAA/NWS (di luar itu dilewati). */
    public static boolean inNoaaArea(double lat,double lon){
        return lat>=18&&lat<=72&&lon>=-172&&lon<=-66;
    }

    // ===== v3.5.9 circuit breaker + delta clamp + dead reckoning =====
    /** Circuit breaker provider: terbuka sesudah 3 gagal beruntun,
     *  cooldown 30 mnt berlipat tiap kegagalan berikutnya (maks
     *  4 jam); sesudah cooldown satu percobaan half-open diizinkan. */
    public static boolean breakerOpen(int failStreak,long openedAtMs,long nowMs){
        if(failStreak<3||openedAtMs<=0)return false;
        long cooldown=Math.min(4*60L,30L<<(Math.min(failStreak-3,3)))*60000L;
        // openedAt masa depan (jam mundur) jangan mengunci provider
        // lebih lama dari cooldown-nya sendiri
        long elapsed=Math.max(0L,nowMs-openedAtMs);
        return elapsed<cooldown&&openedAtMs-nowMs<=5*60*1000L;
    }
    /** Delta frame dibatasi 1..250 ms: sesudah layar mati/deep
     *  sleep integrasi gerak tidak melompat (zero-jank). */
    public static double clampDeltaSeconds(long deltaMs){
        if(deltaMs<=0)return 0.016;
        return Math.min(0.25,Math.max(0.001,deltaMs/1000.0));
    }
    /** Dead reckoning posisi dari titik terakhir + arah + kecepatan
     *  (pesawat/ISS di antara refresh): {lat,lon} baru. */
    public static double[] deadReckon(double lat,double lon,double headingDeg,
            double speedKmh,double elapsedSec){
        lat=sanitizeLat(lat); lon=sanitizeLon(lon);
        if(Double.isNaN(headingDeg)||Double.isInfinite(headingDeg))headingDeg=90;
        if(Double.isNaN(speedKmh)||Double.isInfinite(speedKmh))speedKmh=0;
        if(Double.isNaN(elapsedSec)||Double.isInfinite(elapsedSec))elapsedSec=0;
        double distKm=Math.max(0,Math.min(speedKmh,3000.0))
            *Math.max(0,Math.min(elapsedSec,3600.0))/3600.0;
        double ang=distKm/6371.0, br=Math.toRadians(headingDeg);
        double phi1=Math.toRadians(lat), lam1=Math.toRadians(lon);
        double phi2=Math.asin(Math.max(-1,Math.min(1,
            Math.sin(phi1)*Math.cos(ang)
            +Math.cos(phi1)*Math.sin(ang)*Math.cos(br))));
        double lam2=lam1+Math.atan2(Math.sin(br)*Math.sin(ang)*Math.cos(phi1),
            Math.cos(ang)-Math.sin(phi1)*Math.sin(phi2));
        double lon2=sanitizeLon(Math.toDegrees(lam2));
        return new double[]{Math.toDegrees(phi2),lon2};
    }

    /** Menit hari -> HH:MM, -1 = strip. */
    public static String minuteLabel(int minuteOfDay){
        if(minuteOfDay<0||minuteOfDay>=1440)return "-";
        int h=minuteOfDay/60, m=minuteOfDay%60;
        return (h<10?"0":"")+h+":"+(m<10?"0":"")+m;
    }
}
