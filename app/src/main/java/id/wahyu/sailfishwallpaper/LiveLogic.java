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

    /** v3.6.1 kalender PER SCENE: Korea selalu 4 musim belahan
     *  utara menurut bulan kalendernya (bunga ceri semi Mar-Mei,
     *  panas Jun-Agu, gugur Sep-Nov, dingin Des-Feb; Desember tidak
     *  mekar), walau HP sedang di tropis/belahan selatan atau lanskap
     *  dikunci. v4.0.40 Mercusuar SELALU tropis Indonesia
     *  (hujan Nov-Apr, kemarau Mei-Okt) walau HP Wahyu sedang
     *  di Korea: dulu lintang HP 36,97 membuat Mercusuar
     *  terdeteksi semi/gugur/dingin dua negara sekaligus.
     *  Kunci lama/asing selain KR diperlakukan Mercusuar. */
    public static String sceneSeasonKey(String key,double lat,int month){
        if("KR".equals(key))
            return seasonKey(37.5,month);
        return seasonKey(0.0,month);
    }
    /** v4.0.40 chip musim dinormalkan per scene: Mercusuar
     *  tidak pernah semi/panas/gugur/dingin (chip empat
     *  musim dipetakan hujan/kemarau), Korea tidak
     *  pernah hujan/kemarau tropis. */
    public static String normalizeSeasonForScene440(
            String key,String season){
        if(season==null)return null;
        boolean four="KR".equals(key);
        if(four){
            if(season.equals("rainy"))return "summer";
            if(season.equals("dry"))return "summer";
            return season;
        }
        if(season.equals("winter"))return "rainy";
        if(season.equals("spring")||season.equals("summer")
                ||season.equals("autumn"))return "dry";
        return season;
    }
    /** v4.0.40 callsign simulasi per negara lanskap:
     *  Korea maskapai Korea, selain itu Mercusuar maskapai
     *  Indonesia. */
    public static String simCallsign440(String key,int slot){
        if("KR".equals(key))
            return slot==1?"AAR202":slot==2?"JJA303":"KAL901";
        return slot==1?"LNI610":slot==2?"CTV720":"GIA401";
    }
    /** v4.0.40 callsign live hanya tampil bila maskapainya
     *  milik negara lanskap (data pesawat mengikuti scene,
     *  bukan GPS HP: maskapai asing di atas Korea tidak
     *  muncul di Mercusuar Indonesia). Kosong/non-maskapai
     *  (militer, registrasi) tetap boleh tanpa label negara
     *  salah. */
    public static boolean callsignAllowed440(String key,
            String callsign){
        if(callsign==null)return true;
        String c=callsign.trim().toUpperCase(java.util.Locale.ROOT);
        if(c.length()<3)return true;
        String pre=c.substring(0,3);
        boolean letters=Character.isLetter(pre.charAt(0))
            &&Character.isLetter(pre.charAt(1))
            &&Character.isLetter(pre.charAt(2));
        if(!letters)return true;
        String list="KR".equals(key)?" KAL AAR JJA TWB ABL ESR "
            :" GIA LNI BTK CTV SJY IDX TGN NAM PAS ";
        return list.contains(" "+pre+" ");
    }
    // v4.0.40 klasifikasi bentuk awan (gambar Wahyu):
    // 0 cirrus,1 cirrocumulus,2 cirrostratus,3 altocumulus,
    // 4 altostratus,5 stratocumulus,6 cumulus,7 stratus,
    // 8 cumulonimbus,9 nimbus. Bobot 0..1 dari lapisan awan
    // asli (tinggi/menengah/rendah) + cuaca + kelembapan:
    // bentuk berubah mengikuti data, bukan dekorasi diam.
    public static float[] cloudGenus440(float high,float mid,
            float low,float cloudF,int weatherCode,float rainF,
            float stormF,float fogF,float humidity01){
        float[] g=new float[10];
        float hi=clamp01f(high), md=clamp01f(mid), lo=clamp01f(low);
        float cf=clamp01f(cloudF), rn=clamp01f(rainF);
        float st=clamp01f(stormF), fg=clamp01f(fogF);
        float hum=Float.isNaN(humidity01)?0.5f:clamp01f(humidity01);
        boolean precip=weatherCode>=51;
        float dry=1f-Math.max(rn,st);
        g[0]=hi*(1f-cf*0.75f)*dry;                    // cirrus helai
        g[1]=hi*md*1.6f*(1f-cf*0.5f)*dry;             // cirrocumulus sisik
        g[2]=hi*cf*(0.35f+0.65f*hum)*dry;             // cirrostratus selubung
        g[3]=md*(1f-lo*0.6f)*(1f-rn*0.7f);            // altocumulus baris
        g[4]=md*cf*(0.4f+0.6f*hum)*(1f-st);           // altostratus lembar
        g[5]=lo*md*1.5f*(1f-rn*0.6f);                 // stratocumulus gulung
        g[6]=lo*(1f-cf*0.65f)*dry*(0.45f+0.55f*hum);  // cumulus menara
        g[7]=Math.max(fg,lo*cf*hum*(1f-md*0.5f));     // stratus datar
        g[8]=st*(0.55f+0.45f*lo);                     // cumulonimbus badai
        g[9]=rn*(0.45f+0.55f*lo)*(1f-st*0.55f);       // nimbus hujan
        if(precip&&weatherCode<95&&g[9]<0.25f)g[9]=0.25f;
        for(int i=0;i<10;i++)g[i]=clamp01f(g[i]);
        return g;
    }
    private static float clamp01f(float v){
        if(Float.isNaN(v))return 0f;
        return Math.max(0f,Math.min(1f,v));
    }
    /** Zona waktu kalender scene: KR Asia/Seoul, Mercusuar
     *  (termasuk kunci lama/asing) zona perangkat
     *  (null = pakai default perangkat). */
    public static String sceneTimeZoneId(String key){
        if("KR".equals(key))return "Asia/Seoul";
        return null;
    }

    // ===== v4.0.18 konteks scene satu suara + snapshot chip =====
    /** Satu konteks untuk SEMUA yang bergantung tempat/waktu:
     *  negara, koordinat, zona, saat efemeris, jam scene,
     *  tanggal fenologi, terbit/tenggelam. Renderer tidak lagi
     *  mencampur lokasi perangkat dengan scene Korea. */
    public static final class SceneContext {
        public final String country, timeZoneId;
        public final double lat, lon, tzOffsetHours;
        public final long epochMs;
        public final double hour, dayOfYear, sunrise, sunset;
        SceneContext(String country,String tz,double lat,double lon,
                double tzOff,long epochMs,double hour,double doy,
                double sunrise,double sunset){
            this.country=country; this.timeZoneId=tz;
            this.lat=lat; this.lon=lon; this.tzOffsetHours=tzOff;
            this.epochMs=epochMs; this.hour=hour; this.dayOfYear=doy;
            this.sunrise=sunrise; this.sunset=sunset;
        }
        public boolean isDay(){
            // v4.0.22 audit date-line: sunrise/sunset hasil
            // wrap bisa sunset<sunrise (mis. Kiritimati
            // terbit 06.4 tenggelam 18.6 sesudah normalisasi
            // noon; polar/day-line lain bisa menyeberang
            // tengah malam) — perbandingan harus wrap-aware.
            if(sunset>=sunrise)return hour>=sunrise&&hour<=sunset;
            return hour>=sunrise||hour<=sunset;
        }
    }
    public static double sceneLat(String key,double deviceLat){
        if("KR".equals(key))return 37.5665;
        return sanitizeLat(deviceLat);
    }
    public static double sceneLon(String key,double deviceLon){
        if("KR".equals(key))return 126.9780;
        return sanitizeLon(deviceLon);
    }
    /** Terbit/tenggelam jam scene dari tanggal pecahan; rumus
     *  yang sama seperti renderer lama, kini murni dan teruji. */
    public static double[] sunTimesForDoy(double doy,double lat,
            double lon,double tzOffsetHours){
        if(!Double.isFinite(doy))doy=15;
        if(!Double.isFinite(tzOffsetHours))tzOffsetHours=0;
        tzOffsetHours=Math.max(-12,Math.min(14,tzOffsetHours));
        double d=((doy-1)%365+365)%365+1;
        double decl=-23.44*Math.cos(Math.toRadians(
            360.0/365.0*(d+10)));
        double cosH=Math.max(-1,Math.min(1,
            -Math.tan(Math.toRadians(sanitizeLat(lat)))
            *Math.tan(Math.toRadians(decl))));
        double half=Math.toDegrees(Math.acos(cosH))/15.0;
        double b=Math.toRadians(360.0/365.0*(d-81));
        double eqMin=9.87*Math.sin(2*b)-7.53*Math.cos(b)
            -1.5*Math.sin(b);
        double noon=12.0-(sanitizeLon(lon)-tzOffsetHours*15.0)/15.0
            -eqMin/60.0;
        // v4.0.22 audit date-line: bujur -157 + zona +14
        // (Kiritimati) membuat noon ~36,5; normalkan ke
        // 0..24 supaya sunrise/sunset jam scene masuk akal.
        noon=((noon%24.0)+24.0)%24.0;
        double sr=noon-half, ss=noon+half;
        sr=((sr%24.0)+24.0)%24.0;
        ss=((ss%24.0)+24.0)%24.0;
        return new double[]{sr,ss};
    }
    /** Bangun konteks scene. Prioritas tanggal: putar tahun
     *  pecahan (kontinu, tanpa lompat batas bulan) > slider
     *  bulan > chip musim > tanggal scene asli. Jam override
     *  pratinjau adalah jam scene; tanpa override jam scene
     *  asli (Seoul/perangkat) yang dipakai. */
    public static SceneContext sceneContext(String key,
            double deviceLat,double deviceLon,double deviceTzOffset,
            long nowMs,double sceneRealHour,int sceneRealDoy,
            double overrideHour,double simDoy,int simMonth,
            String simSeason){
        String country="KR".equals(key)?"KR":"OTHER";
        double lat=sceneLat(country,deviceLat);
        double lon=sceneLon(country,deviceLon);
        double tzOff="KR".equals(country)
            ?9.0:(Double.isFinite(deviceTzOffset)
                ?Math.max(-12,Math.min(14,deviceTzOffset)):0);
        if(!Double.isFinite(sceneRealHour))sceneRealHour=12;
        sceneRealHour=((sceneRealHour%24)+24)%24;
        double hour=(overrideHour>=0&&Double.isFinite(overrideHour))
            ?((overrideHour%24)+24)%24:sceneRealHour;
        double targetDoy;
        if(simDoy>=1&&simDoy<=365)targetDoy=simDoy;
        else if(simMonth>=1&&simMonth<=12)
            targetDoy=monthMidDoy(simMonth);
        else if(seasonDoy(simSeason)>0)
            targetDoy=seasonDoy(simSeason);
        else targetDoy=Math.max(1,Math.min(365,sceneRealDoy));
        // v4.0.22 bungkus batas hari/tahun: delta jam dipilih
        // terdekat (-12,12] dan delta doy terdekat [-182,182],
        // supaya epoch tidak melompat sehari/setahun dari
        // tanggal scene yang dimaksud (bulan/bintang/libur
        // membaca epoch ini).
        double dh=hour-sceneRealHour;
        while(dh<=-12.0)dh+=24.0;
        while(dh>12.0)dh-=24.0;
        // v4.0.22 audit kabisat: 31 Des doy=366 harus
        // diperlakukan sama dengan target clamp 365, bukan
        // dd=-1 yang memundurkan epoch sehari.
        double realDoy=Math.max(1,Math.min(365,sceneRealDoy));
        double dd=targetDoy-realDoy;
        while(dd<-182.0)dd+=365.0;
        while(dd>182.0)dd-=365.0;
        // v4.0.25 koreksi Wahyu (video HP): putar musim
        // 1 tahun=60 dtk membuat siang-malam STROBE.
        // Akar: tanggal pecahan simDoy ikut menggeser
        // epoch sebesar pecahan hari, jadi jam efektif
        // berputar 24 jam tiap hari simulasi lewat
        // (~6 hari/dtk). Sekarang geser tanggal dibulatkan
        // ke hari utuh: JAM DIKUNCI di jam pilihan/asli,
        // yang maju hanya tanggal/musim/fenologi. Matahari,
        // bulan, bintang tidak lagi berkedip siang-malam.
        dd=Math.round(dd);
        long epoch=nowMs
            +Math.round(dh*3600000.0)
            +Math.round(dd*86400000.0);
        double[] st=sunTimesForDoy(targetDoy,lat,lon,tzOff);
        return new SceneContext(country,sceneTimeZoneId(country),
            lat,lon,tzOff,epoch,hour,targetDoy,st[0],st[1]);
    }
    /** Ketinggian matahari derajat (NOAA/Meeus ringkas). */
    public static double solarAltitudeDeg(long nowMs,double lat,
            double lon){
        double d=nowMs/86400000.0+2440587.5-2451545.0;
        double g=Math.toRadians((357.529+0.98560028*d)%360.0);
        double q=(280.459+0.98564736*d)%360.0;
        double lambda=Math.toRadians(
            q+1.915*Math.sin(g)+0.020*Math.sin(2*g));
        double eps=Math.toRadians(23.439-0.00000036*d);
        double decl=Math.asin(Math.sin(eps)*Math.sin(lambda));
        double ra=Math.atan2(Math.cos(eps)*Math.sin(lambda),
            Math.cos(lambda));
        double gmst=(280.46061837+360.98564736629*d)%360.0;
        double ha=Math.toRadians(gmst+sanitizeLon(lon))-ra;
        double latR=Math.toRadians(sanitizeLat(lat));
        double sinAlt=Math.sin(latR)*Math.sin(decl)
            +Math.cos(latR)*Math.cos(decl)*Math.cos(ha);
        return Math.toDegrees(Math.asin(
            Math.max(-1,Math.min(1,sinAlt))));
    }
    /** Local Sidereal Time jam dari waktu UTC + bujur scene. */
    public static double lstHours(long nowMs,double lon){
        double jd=nowMs/86400000.0+2440587.5;
        double t=(jd-2451545.0)/36525.0;
        double gmst=280.46061837+360.98564736629*(jd-2451545.0)
            +0.000387933*t*t-t*t*t/38710000.0;
        double lst=(gmst+sanitizeLon(lon))%360.0;
        if(lst<0)lst+=360.0;
        return lst/15.0;
    }

    // ===== v4.0.20 satu sumber waktu aktif =====
    /** Waktu efektif renderer: simulasi mati = waktu asli
     *  persis (offset 0); simulasi aktif = waktu asli +
     *  offset scrub, jadi terus maju mengikuti dt frame,
     *  tidak membeku di jam pilihan. */
    public static long effectiveTimeMs(long realNowMs,
            long scrubOffsetMs,boolean simTimeActive){
        return simTimeActive?realNowMs+scrubOffsetMs:realNowMs;
    }
    /** Offset scrub saat pengguna memilih target waktu. */
    public static long scrubOffsetMs(long targetEpochMs,
            long realNowMs){
        return targetEpochMs-realNowMs;
    }
    /** Jangkar offset scrub antar-frame. Target epoch dari
     *  sceneContext membeku saat jam pratinjau tetap (selisih
     *  jam pilihan vs jam asli saling meniadakan tiap frame:
     *  akar bulan/bintang "jalan di tempat"). Offset hanya
     *  dijangkar ulang bila target benar-benar berubah
     *  (>2,5 dtk: scrub slider, chip jam/musim, putar gerak/
     *  tahun/ramalan); selain itu offset lama dipertahankan
     *  sehingga effectiveTimeMs maju mengikuti waktu asli. */
    public static long resolveScrubOffsetMs(long prevOffsetMs,
            long prevTargetEpochMs,long targetEpochMs,
            long realNowMs,boolean simTimeActive){
        if(!simTimeActive)return 0L;
        if(prevTargetEpochMs==0L
                ||Math.abs(targetEpochMs-prevTargetEpochMs)>2500L)
            return scrubOffsetMs(targetEpochMs,realNowMs);
        return prevOffsetMs;
    }
    /** Parallax bintang sangat tipis dari pan/scroll layar
     *  (offsetX 0..1, 0,5 = tengah): maks ±1% lebar layar,
     *  hanya bidang bintang, bukan lanskap/sentuhan. */
    public static float starParallaxX(float offsetX,int w){
        if(Float.isNaN(offsetX)||w<=0)return 0f;
        double o=Math.max(0.0,Math.min(1.0,offsetX));
        return (float)((o-0.5)*w*0.02);
    }
    private static double norm360(double v){
        v%=360.0; return v<0?v+360.0:v;
    }
    /** Alt/az bulan derajat (Meeus presisi rendah), murni
     *  dari effectiveTimeMs + koordinat lokasi aktif.
     *  Satu engine untuk renderer dan tab Langit; tidak
     *  ada preset statis/clamp posisi. out={altDeg,azDeg},
     *  azimuth dari utara searah jarum jam. */
    public static void moonAltAzDeg(long ms,double lat,
            double lon,double[] out){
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
        double eps=Math.toRadians(23.4393);
        double lo=Math.toRadians(lonEcl);
        double la=Math.toRadians(latEcl);
        double ra=Math.atan2(Math.sin(lo)*Math.cos(eps)
            -Math.tan(la)*Math.sin(eps),Math.cos(lo));
        double dec=Math.asin(Math.max(-1,Math.min(1,
            Math.sin(la)*Math.cos(eps)
            +Math.cos(la)*Math.sin(eps)*Math.sin(lo))));
        double lst=Math.toRadians(lstHours(ms,lon)*15.0);
        double ha=lst-ra;
        double latR=Math.toRadians(sanitizeLat(lat));
        double alt=Math.asin(Math.max(-1,Math.min(1,
            Math.sin(dec)*Math.sin(latR)
            +Math.cos(dec)*Math.cos(latR)*Math.cos(ha))));
        double az=Math.atan2(Math.sin(ha),
            Math.cos(ha)*Math.sin(latR)
            -Math.tan(dec)*Math.cos(latR));
        out[0]=Math.toDegrees(alt);
        out[1]=norm360(Math.toDegrees(az)+180.0);
    }

    /** Keadaan simulasi panel yang bisa disnapshot sebelum
     *  konteks paksa (Hwangsa/Embun, bulan istimewa/
     *  gerhana, hari libur) dan dipulihkan utuh saat "Asli". */
    public static final class SimState {
        public String country, weatherValue="", season, holiday, moonKind;
        public String eventOverride; // v4.0.21 Auto/Off/Major/Minor
        public int weather=-999, cloud=-999, month=0, plane=0;
        public boolean afterRain, hwangsa, eclipse;
        public boolean milkyWay; // v4.0.25 simulasi Bima Sakti
        public double temp, moon=-1, previewHour=-1, yearDoy=-1;
        public double wind=-1; // v4.0.25 simulasi angin
        public SimState copy(){
            SimState s=new SimState(); s.copyFrom(this); return s;
        }
        public void copyFrom(SimState o){
            if(o==null)return;
            country=o.country; weatherValue=o.weatherValue;
            season=o.season; holiday=o.holiday; moonKind=o.moonKind;
            eventOverride=o.eventOverride;
            weather=o.weather; cloud=o.cloud; month=o.month;
            plane=o.plane;
            afterRain=o.afterRain; hwangsa=o.hwangsa;
            eclipse=o.eclipse; milkyWay=o.milkyWay;
            temp=o.temp; moon=o.moon;
            previewHour=o.previewHour; yearDoy=o.yearDoy; wind=o.wind;
        }
        public boolean sameAs(SimState o){
            if(o==null)return false;
            return eq(country,o.country)&&eq(weatherValue,o.weatherValue)
                &&eq(season,o.season)&&eq(holiday,o.holiday)
                &&eq(moonKind,o.moonKind)&&eq(eventOverride,o.eventOverride)
                &&weather==o.weather
                &&cloud==o.cloud&&month==o.month&&plane==o.plane
                &&afterRain==o.afterRain
                &&hwangsa==o.hwangsa&&eclipse==o.eclipse
                &&milkyWay==o.milkyWay
                &&temp==o.temp&&moon==o.moon
                &&previewHour==o.previewHour&&yearDoy==o.yearDoy
                &&wind==o.wind;
        }
        private static boolean eq(String a,String b){
            return a==null?b==null:a.equals(b);
        }
    }
    /** v4.0.25 preset simulasi hari libur: satu sumber untuk
     *  scene, musim, bulan daun, jam khas, angin, cuaca+suhu
     *  musiman, dan fase bulan khas. Memilih chip hari libur
     *  di pengaturan menyesuaikan semuanya otomatis supaya
     *  motif interaktifnya langsung terlihat (bendera berkibar
     *  sepoi, lampion/balon/drone tenang-sepoi, kembang api malam
     *  cerah); "Asli" memulihkan snapshot sebelum hari libur.
     *  Angin memakai nilai chip angin (2/14/30) dan awan nilai
     *  chip cuaca (cerah 5, berawan 45, salju 88) supaya
     *  highlight chip ikut menyala. null = bukan hari libur. */
    public static final class HolidayPreset {
        public final String country, season;
        public final int month, weather, cloud;
        public final double hour, wind, temp, moon;
        HolidayPreset(String country,String season,int month,
                double hour,double wind,int weather,int cloud,
                double temp,double moon){
            this.country=country; this.season=season;
            this.month=month; this.hour=hour; this.wind=wind;
            this.weather=weather; this.cloud=cloud;
            this.temp=temp; this.moon=moon;
        }
    }
    public static HolidayPreset holidayPreset(String hol){
        if(hol==null)return null;
        switch(hol){
            // Korea: malam cerah tenang untuk drone/kembang api
            case "Malam Tahun Baru":
                return new HolidayPreset("KR","winter",12,23.92,2,0,5,-3,-1);
            case "Tahun Baru":
                return new HolidayPreset("KR","winter",1,9,14,2,45,-2,-1);
            case "Seollal": // lampion kotak + bangpaeyeon sepoi
                return new HolidayPreset("KR","winter",2,9,14,2,45,0,-1);
            case "Ipchun": // kelopak plum tertiup sepoi
                return new HolidayPreset("KR","winter",2,12,14,2,45,2,-1);
            case "Daeboreum": // api daljip condong angin, purnama
                return new HolidayPreset("KR","winter",2,18.5,14,0,5,0,0.5);
            case "Samiljeol": // barisan Taegeukgi berkibar
                return new HolidayPreset("KR","spring",3,12,14,0,5,8,-1);
            case "Samjinnal":
                return new HolidayPreset("KR","spring",3,12,14,2,45,10,-1);
            case "Hansik":
                return new HolidayPreset("KR","spring",4,12,14,2,45,14,-1);
            case "Hari Anak": // sore layangan + balon naik sepoi
                return new HolidayPreset("KR","spring",5,16.5,14,0,5,20,-1);
            case "Buddha": // senja lampion + lentera teratai
                return new HolidayPreset("KR","spring",5,18.5,14,2,45,18,-1);
            case "Hyeonchungil": // setengah tiang, angin lembut
                return new HolidayPreset("KR","summer",6,12,14,2,45,24,-1);
            case "Dano":
                return new HolidayPreset("KR","summer",6,12,14,2,45,25,-1);
            case "Yudu": // kunang-kunang malam tenang
                return new HolidayPreset("KR","summer",7,18.5,2,0,5,26,-1);
            case "Gwangbokjeol": // flypast 10.00, bendera berkibar
                return new HolidayPreset("KR","summer",8,10,14,0,5,28,-1);
            case "Chilseok": // Bima Sakti malam cerah tenang
                return new HolidayPreset("KR","summer",8,21,2,0,5,26,-1);
            case "Baekjung": // lentera teratai senja tenang
                return new HolidayPreset("KR","summer",8,18.5,2,2,45,27,-1);
            case "Chuseok": // cheongsachorong + tupai senja
                return new HolidayPreset("KR","autumn",9,18.5,14,2,45,20,0.5);
            case "Gaecheonjeol":
                return new HolidayPreset("KR","autumn",10,12,14,0,5,16,-1);
            case "Hangeul":
                return new HolidayPreset("KR","autumn",10,12,14,2,45,15,-1);
            case "Jungyangjeol":
                return new HolidayPreset("KR","autumn",10,12,14,2,45,14,-1);
            case "Dongji": // lampion merah malam dingin tenang
                return new HolidayPreset("KR","winter",12,21,2,0,5,-4,-1);
            case "Natal": // salju ringan, jejak rusa terlihat
                return new HolidayPreset("KR","winter",12,21,2,71,88,-2,-1);
            // Indonesia (Mercusuar): tropis hujan/kemarau,
            // suhu hangat, jam khas motif langsung terlihat
            case "ID:MALAM_TAHUN_BARU":
                return new HolidayPreset("OTHER","rainy",12,20.5,2,0,5,27,-1);
            case "ID:TAHUN_BARU":
                return new HolidayPreset("OTHER","rainy",1,20.5,2,0,5,27,-1);
            case "ID:IMLEK": // lampion merah + kembang api
                return new HolidayPreset("OTHER","rainy",2,20,2,0,5,27,0.02);
            case "ID:ISRA_MIRAJ":
                return new HolidayPreset("OTHER","rainy",1,19.5,2,2,45,27,0.44);
            case "ID:NYEPI": // semua lampu padam, bintang jelas
                return new HolidayPreset("OTHER","rainy",3,21,2,0,5,27,0);
            case "ID:WAFAT_YESUS": // tenang tanpa ornamen
                return new HolidayPreset("OTHER","rainy",4,16,14,2,45,29,-1);
            case "ID:RAMADAN": // lampion senja, sabit
                return new HolidayPreset("OTHER","rainy",3,18.5,2,2,45,28,0.08);
            case "ID:TAKBIRAN":
                return new HolidayPreset("OTHER","rainy",3,20,2,0,5,27,0.02);
            case "ID:IDUL_FITRI":
                return new HolidayPreset("OTHER","rainy",3,9,14,2,45,29,0.04);
            case "ID:KARTINI": // lampion merah muda siang
                return new HolidayPreset("OTHER","rainy",4,10,14,2,45,30,-1);
            case "ID:BURUH": // barisan Merah Putih
                return new HolidayPreset("OTHER","dry",5,10,14,2,45,30,-1);
            case "ID:WAISAK": // lentera teratai, purnama
                return new HolidayPreset("OTHER","dry",5,19.5,2,0,5,27,0.5);
            case "ID:KENAIKAN_YESUS":
                return new HolidayPreset("OTHER","dry",5,9,14,2,45,29,-1);
            case "ID:PANCASILA":
                return new HolidayPreset("OTHER","dry",6,10,14,0,5,29,-1);
            case "ID:IDUL_ADHA":
                return new HolidayPreset("OTHER","dry",6,9,14,2,45,29,0.46);
            case "ID:TAHUN_BARU_ISLAM":
                return new HolidayPreset("OTHER","dry",6,19.5,2,2,45,27,0.02);
            case "ID:KEMERDEKAAN": // barisan Merah Putih berkibar
                return new HolidayPreset("OTHER","dry",8,10,14,0,5,30,-1);
            case "ID:MAULID":
                return new HolidayPreset("OTHER","dry",9,19.5,2,2,45,27,0.46);
            case "ID:SUMPAH_PEMUDA":
                return new HolidayPreset("OTHER","dry",10,16,14,2,45,29,-1);
            case "ID:PAHLAWAN": // setengah tiang
                return new HolidayPreset("OTHER","rainy",11,9,14,2,45,28,-1);
            case "ID:NATAL": // cemara lampu hangat malam
                return new HolidayPreset("OTHER","rainy",12,20,2,2,45,27,-1);
            default: return null;
        }
    }
    /** v4.0.25 preset simulasi Bima Sakti: musim panas,
     *  malam cerah, tanpa bulan (fase baru + renderer
     *  menyembunyikan cakram/cahaya bulan), angin tenang.
     *  Scene Korea bulan Agustus jam 22.00. */
    public static HolidayPreset milkyWayPreset(){
        return new HolidayPreset("KR","summer",8,22.0,2,0,5,26,0);
    }
    /** Cuaca khusus yang memaksa konteks lain. */
    public static boolean weatherForcesContext(boolean afterRain,
            boolean hwangsa){
        return afterRain||hwangsa;
    }
    /** Pilihan musim/bulan eksplisit sesudah salju: salju tidak
     *  dipertahankan di semi/panas/gugur (salju eksplisit yang
     *  dipilih sesudah musim tetap menang lewat jalur cuaca). */
    public static boolean seasonChoiceClearsSnow(String season,
            int weatherCode){
        boolean snow=(weatherCode>=71&&weatherCode<=77)
            ||weatherCode==85||weatherCode==86;
        return snow&&("spring".equals(season)
            ||"summer".equals(season)||"autumn".equals(season));
    }
    /** Hwangsa hanya Korea: pilihan negara lain
     *  membersihkan cuaca khusus itu. */
    public static boolean countryChoiceClearsWeather(String country,
            boolean hwangsa){
        return hwangsa&&!"KR".equals(country);
    }
    /** Highlight chip satu sumber kebenaran, termasuk jam. */
    public static boolean simChipSelected(String group,String value,
            SimState s,String lockCountry){
        if(group==null||value==null||s==null)return false;
        switch(group){
            case "country":
                return value.equals(s.country==null?"":s.country);
            case "weather": {
                // v4.0.25 cocokkan kode+awan+bendera khusus,
                // suhu bebas: preset hari libur memakai suhu
                // musiman, chip cuaca tetap ikut menyala
                if(value.isEmpty())return s.weather==-999;
                String[] f=value.split(":");
                if(f.length<2)return false;
                // nilai chip: kode:awan:suhu[:embun[:hwangsa]]
                boolean a=f.length>3&&f[3].equals("1");
                boolean h=f.length>4&&f[4].equals("1");
                return (int)parseDoubleSafe(f[0])==s.weather
                    &&(int)parseDoubleSafe(f[1])==s.cloud
                    &&a==s.afterRain
                    &&h==s.hwangsa; }
            case "wind": // v4.0.25 chip angin
                return s.wind<0?value.isEmpty()
                    :!value.isEmpty()&&Math.abs(
                        parseDoubleSafe(value)-s.wind)<0.001;
            case "moon":
                return s.moon<0?value.isEmpty()
                    :!value.isEmpty()&&Math.abs(
                        parseDoubleSafe(value)-s.moon)<0.001;
            case "season":
                return value.equals(s.season==null?"":s.season);
            case "vegmonth":
                return value.equals(String.valueOf(s.month));
            case "plane":
                return value.equals(String.valueOf(s.plane));
            case "eventoverride":
                return value.equals(s.eventOverride==null
                    ?"":s.eventOverride);
            case "holiday": case "holidayID":
                return value.equals(s.holiday==null?"":s.holiday);
            case "lock":
                return value.equals(lockCountry==null?"":lockCountry);
            case "moonkind":
                return value.equals(s.moonKind==null?"":s.moonKind);
            case "eclipse":
                return value.equals(s.eclipse?"eclipse":"");
            case "milkyway":
                return value.equals(s.milkyWay?"milkyway":"");
            case "hour":
                return s.previewHour>=0&&!value.isEmpty()
                    &&Math.abs(parseDoubleSafe(value)
                        -s.previewHour)<0.001;
            default: return false;
        }
    }
    private static double parseDoubleSafe(String v){
        try{ return Double.parseDouble(v); }
        catch(Throwable t){ return Double.NaN; }
    }
    /** Hari dalam seminggu: 0=Minggu .. 6=Sabtu. */
    public static int dayOfWeek(int y,int mo,int d){
        if(mo<1||mo>12||d<1||d>31)return -1;
        int[] t={0,3,2,5,0,3,5,1,4,6,2,4};
        int yy=mo<3?y-1:y;
        int dow=(yy+yy/4-yy/100+yy/400+t[mo-1]+d)%7;
        return dow<0?dow+7:dow;
    }
    private static long daysFromCivil(int y,int mo,int d){
        int yy=mo<=2?y-1:y;
        int era=(yy>=0?yy:yy-399)/400;
        int yoe=yy-era*400;
        int mp=(mo+9)%12;
        int doy=(153*mp+2)/5+d-1;
        int doe=yoe*365+yoe/4-yoe/100+doy;
        return era*146097L+doe-719468L;
    }
    private static int[] civilFromDays(long z){
        z+=719468L;
        long era=(z>=0?z:z-146096)/146097;
        int doe=(int)(z-era*146097);
        int yoe=(doe-doe/1460+doe/36524-doe/146096)/365;
        int y=yoe+(int)era*400;
        int doy=doe-(365*yoe+yoe/4-yoe/100);
        int mp=(5*doy+2)/153;
        int d=doy-(153*mp+2)/5+1;
        int mo=mp<10?mp+3:mp-9;
        return new int[]{mo<=2?y+1:y,mo,d};
    }
    // ===== v4.0.23 kalender lunisolar astronomi KST =====
    // Tabel lunar/ekuinoks 2026-2028 dibuang: tanggal dihitung
    // dari astronomi, jadi tradisional tidak hilang 2029+.
    // Aturan kalender Korea (KASI): bulan mulai pada hari KST
    // (UTC+9) yang memuat bulan baru (Meeus bab 49,
    // galat beberapa menit; Delta-T ~1 menit diabaikan), bulan
    // ke-11 memuat Dongji (bujur matahari 270 derajat), tahun
    // 13 bulan -> bulan pertama tanpa junggi (istilah matahari
    // utama, bujur kelipatan 30 derajat) jadi bulan kabisat
    // yang mengulang nomor bulan sebelumnya. Hari besar lunar
    // selalu memakai bulan reguler, bukan bulan kabisatnya.
    // Ini sekaligus membetulkan tabel lama yang memakai
    // tanggal Tiongkok (Seollal 2027: 7 Feb KST, bukan 6 Feb;
    // 2028: 27 Jan, bukan 26 Jan) dan yang mengabaikan bulan
    // kabisat ke-5 2028 (Yudu 5 Agu, bukan 7 Jul).
    /** Bujur ekliptika semu matahari (derajat 0-360) dari JD. */
    private static double apparentSunLongitude(double jd){
        double t=(jd-2451545.0)/36525.0;
        double l0=280.46646+t*(36000.76983+0.0003032*t);
        double m=Math.toRadians(357.52911
            +t*(35999.05029-0.0001537*t));
        double c=(1.914602-t*(0.004817+0.000014*t))*Math.sin(m)
            +(0.019993-0.000101*t)*Math.sin(2*m)
            +0.000289*Math.sin(3*m);
        double omega=Math.toRadians(125.04-1934.136*t);
        double lon=(l0+c-0.00569-0.00478*Math.sin(omega))%360.0;
        return lon<0?lon+360.0:lon;
    }
    /** Hari (skala daysFromCivil) di KST saat matahari
     *  mencapai bujur target; approxMo/approxD tebakan awal
     *  dalam +-10 hari. Iterasi Newton laju ~0,9856 deg/hari. */
    public static long solarTermDay(int y,double lon,
            int approxMo,int approxD){
        double jd=daysFromCivil(y,approxMo,approxD)+2440587.5+0.5;
        for(int i=0;i<8;i++){
            double diff=((lon-apparentSunLongitude(jd)+540.0)%360.0)-180.0;
            jd+=diff/0.9856;
        }
        return kstDayFromJd(jd);
    }
    private static long kstDayFromJd(double jd){
        return (long)Math.floor(jd-2440587.5+9.0/24.0);
    }
    /** JD bulan baru ke-k (k=0: 6 Jan 2000), Meeus bab 49. */
    private static double newMoonJd(long k){
        double t=k/1236.85;
        double jde=2451550.09766+29.530588861*k
            +0.00015437*t*t-0.000000150*t*t*t
            +0.00000000073*t*t*t*t;
        double e=1-0.002516*t-0.0000074*t*t;
        double m=2.5534+29.10535670*k-0.0000014*t*t
            -0.00000011*t*t*t;
        double mp=201.5643+385.81693528*k+0.0107582*t*t
            +0.00001238*t*t*t-0.000000058*t*t*t*t;
        double f=160.7108+390.67050284*k-0.0016118*t*t
            -0.00000227*t*t*t+0.000000011*t*t*t*t;
        double om=124.7746-1.56375588*k+0.0020672*t*t
            +0.00000215*t*t*t;
        java.util.function.DoubleUnaryOperator sin=
            x->Math.sin(Math.toRadians(x));
        double corr=-0.40720*sin.applyAsDouble(mp)
            +0.17241*e*sin.applyAsDouble(m)
            +0.01608*sin.applyAsDouble(2*mp)
            +0.01039*sin.applyAsDouble(2*f)
            +0.00739*e*sin.applyAsDouble(mp-m)
            -0.00514*e*sin.applyAsDouble(mp+m)
            +0.00208*e*e*sin.applyAsDouble(2*m)
            -0.00111*sin.applyAsDouble(mp-2*f)
            -0.00057*sin.applyAsDouble(mp+2*f)
            +0.00056*e*sin.applyAsDouble(2*mp+m)
            -0.00042*sin.applyAsDouble(3*mp)
            +0.00042*e*sin.applyAsDouble(m+2*f)
            +0.00038*e*sin.applyAsDouble(m-2*f)
            -0.00024*e*sin.applyAsDouble(2*mp-m)
            -0.00017*sin.applyAsDouble(om)
            -0.00007*sin.applyAsDouble(mp+2*m)
            +0.00004*sin.applyAsDouble(2*mp-2*f)
            +0.00004*sin.applyAsDouble(3*m)
            +0.00003*sin.applyAsDouble(mp+m-2*f)
            +0.00003*sin.applyAsDouble(2*mp+2*f)
            -0.00003*sin.applyAsDouble(mp+m+2*f)
            +0.00003*sin.applyAsDouble(mp-m+2*f)
            -0.00002*sin.applyAsDouble(mp-m-2*f)
            -0.00002*sin.applyAsDouble(3*mp+m)
            +0.00002*sin.applyAsDouble(4*mp);
        return jde+corr;
    }
    /** Indeks k bulan baru awal bulan ke-11 yang memuat
     *  Dongji Desember tahun y. */
    private static long month11NewMoonIndex(int y){
        long solstice=solarTermDay(y,270,12,21);
        long k=Math.round((daysFromCivil(y,12,21)+2440587.5
            -2451550.09766)/29.530588861);
        while(true){
            long start=kstDayFromJd(newMoonJd(k));
            long next=kstDayFromJd(newMoonJd(k+1));
            if(start<=solstice&&solstice<next)return k;
            k+=solstice>=next?1:-1;
        }
    }
    private static int lunarCacheYear=Integer.MIN_VALUE;
    private static long[] lunarCacheStarts;
    /** Hari Gregorian (skala daysFromCivil) untuk tanggal
     *  lunar Korea bulan reguler lunarMonth/lunarDay pada
     *  tahun lunar lunarYear; Long.MIN_VALUE bila tak valid. */
    public static synchronized long koreanLunarDateDay(
            int lunarYear,int lunarMonth,int lunarDay){
        if(lunarMonth<1||lunarMonth>12||lunarDay<1||lunarDay>30)
            return Long.MIN_VALUE;
        if(lunarCacheYear!=lunarYear||lunarCacheStarts==null){
            long k0=month11NewMoonIndex(lunarYear-1);
            long k1=month11NewMoonIndex(lunarYear);
            int count=(int)(k1-k0); // 12 atau 13 bulan
            long[] starts=new long[count+1];
            for(int i=0;i<=count;i++)
                starts[i]=kstDayFromJd(newMoonJd(k0+i));
            // Junggi Dongji..Soseol (270,300,...,240)
            int[][] terms={{lunarYear-1,12,21,270},
                {lunarYear,1,20,300},{lunarYear,2,19,330},
                {lunarYear,3,20,0},{lunarYear,4,20,30},
                {lunarYear,5,21,60},{lunarYear,6,21,90},
                {lunarYear,7,23,120},{lunarYear,8,23,150},
                {lunarYear,9,23,180},{lunarYear,10,23,210},
                {lunarYear,11,22,240}};
            long[] termDays=new long[terms.length];
            for(int i=0;i<terms.length;i++)
                termDays[i]=solarTermDay(terms[i][0],terms[i][3],
                    terms[i][1],terms[i][2]);
            int leapIdx=-1;
            if(count==13){
                for(int i=0;i<count&&leapIdx<0;i++){
                    boolean has=false;
                    for(long td:termDays)
                        if(starts[i]<=td&&td<starts[i+1])has=true;
                    if(!has)leapIdx=i;
                }
            }
            int[] seq={11,12,1,2,3,4,5,6,7,8,9,10,11};
            long[] regular=new long[13];
            for(int i=0;i<count;i++){
                if(i==leapIdx)continue; // kabisat: bukan reguler
                int month=seq[leapIdx>=0&&i>leapIdx?i-1:i];
                if(month>=1&&month<=12)regular[month]=starts[i];
            }
            lunarCacheStarts=regular;
            lunarCacheYear=lunarYear;
        }
        return lunarCacheStarts[lunarMonth]+lunarDay-1;
    }
    /** Tanggal Gregorian y/mo/d adalah lunar lm/ld tahun itu. */
    private static boolean isKoreanLunarDate(int y,int mo,int d,
            int lm,int ld){
        return daysFromCivil(y,mo,d)==koreanLunarDateDay(y,lm,ld);
    }
    /** v3.9.1 satu aturan resolusi nama hari besar untuk
     *  renderer + panel: live dikenal didahulukan, live tak
     *  dikenal (substitute/citizen mentah) tidak menutupi
     *  tabel, panel dan wallpaper menyebut hari yang sama. */
    public static String resolveHolidayName(String key,int y,int mo,
            int d,String liveVisual){
        // v4.0.21 Blok 3: Korea satu resolver solar+lunar
        // berprioritas (activeHolidayId): kandidat tabel hari
        // itu + nama live dikenal dinilai bersama, yang
        // prioritasnya tertinggi menang, jadi tabrakan tanggal
        // (mis. Chuseok vs Gaecheonjeol 3 Okt 2028) tidak
        // pernah menghasilkan dua tema.
        if("KR".equals(key))
            return resolveKoreaHoliday(y,mo,d,liveVisual);
        String table=holidayTableName(key,y,mo,d);
        if(table!=null)return table;
        // v4.0.23 audit: nama live tak dikenal (substitute
        // mentah) / milik negara lain tidak ditampilkan
        // sebagai hari besar scene ini.
        return eventTier(key,liveVisual)>0?liveVisual:null;
    }
    /** Tabel hari besar cadangan per scene (live Nager.Date tetap
     *  didahulukan). Mercusuar tidak punya hari besar Korea;
     *  kunci lama/asing selain OTHER/GLOBAL = null. */
    public static String holidayTableName(String key,int y,int mo,int d){
        String md=mo+"-"+d;
        if("KR".equals(key)){
            // v4.0.21: semua kandidat solar+lunar hari itu
            // dikumpulkan lalu dipilih satu berprioritas
            // tertinggi (koreaHolidayPriority).
            return pickKoreaHoliday(koreaHolidayCandidates(y,mo,d));
        }
        if("OTHER".equals(key)){
            // v4.0.32 Mercusuar = pesisir Indonesia: hari
            // libur Indonesia (Masehi+Hijriyah hisab) menang,
            // peringatan maritim MINOR di bawahnya, tidak
            // bocor hari Korea.
            String idName=indonesiaHolidayName431(
                indonesiaHoliday431(y,mo,d));
            if(idName!=null)return idName;
            if(isNthSunday(y,mo,d,8,3))return "Hari Mercusuar";
            if(md.equals("6-25"))return "Hari Pelaut";
            return null;
        }
        if("GLOBAL".equals(key)){
            // Langit global: hanya penanda tahun, tanpa tema negara.
            if(md.equals("1-1"))return "Tahun Baru";
            if(md.equals("12-31"))return "Malam Tahun Baru";
            return null;
        }
        return null;
    }
    /** Minggu ke-n bulan itu (Hari Mercusuar: Minggu ke-3 Agu). */
    public static boolean isNthSunday(int y,int mo,int d,
            int month,int n){
        if(mo!=month||mo<1||mo>12||d<1||d>31)return false;
        return dayOfWeek(y,mo,d)==0&&(d-1)/7+1==n;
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

    /** v3.8.0 throttle sumber tambahan (AQI Seoul/
     *  METAR/Kp/hari libur/geocoder/lokasi): jatuh tempo bila belum
     *  pernah, interval lewat, ATAU timestamp terakhir jauh di masa
     *  depan (jam HP mundur / zona berubah dulu mengunci throttle
     *  sampai timestamp itu + interval, bisa berhari-hari untuk
     *  cache hari libur 7 hari). Skew kecil <=5 mnt ditoleransi. */
    public static boolean throttleDue(long lastTryMs,long nowMs,
            long intervalMs){
        if(lastTryMs<=0)return true;
        if(lastTryMs-nowMs>5*60*1000L)return true;
        return nowMs-lastTryMs>=intervalMs;
    }
    /** v3.8.0 deteksi scene dari kode negara geocoder + koordinat.
     *  Hanya kode KR / koordinat Korea (termasuk Jeju +
     *  Ulleungdo) yang jadi scene Korea; kode lain (termasuk
     *  kunci lama) dan koordinat lain = Mercusuar. Kotak
     *  pesisir seberang Selat Korea dikeluarkan lebih dulu
     *  supaya daratan seberang tidak terbaca Korea. */
    public static String detectedCountryKey(String code,double lat,
            double lon){
        if("KR".equals(code))return "KR";
        if(code!=null&&!code.isEmpty())return "OTHER";
        if(Double.isNaN(lat)||Double.isInfinite(lat)
                ||Double.isNaN(lon)||Double.isInfinite(lon))return "OTHER";
        if(lat>=30.9&&lat<=34.8&&lon>=129.0&&lon<=134.8)
            return "OTHER";
        // Korea (termasuk Jeju + Ulleungdo)
        if(lat>=33.0&&lat<=39.9&&lon>=124.6&&lon<=130.0)return "KR";
        if(lat>=37.3&&lat<=37.7&&lon>=130.7&&lon<=131.0)return "KR";
        return "OTHER";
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
        // v3.8.4 audit: layar mati cukup cuaca segar; data pesawat
        // tidak terlihat saat layar mati, jangan bangunkan jaringan
        // tiap ~30 menit hanya demi pesawat.
        return !screenOn&&weatherAgeMinutes<45;
    }
    /** Pesawat jatuh tempo: TTL percobaan lewat DAN tidak sedang
     *  masa jeda 429 (retryAfter). retryAfter jauh di masa depan
     *  (>30 mnt, tanda jam berubah) diabaikan. Dulu jeda 429
     *  ditulis sebagai flightTryAt masa depan yang justru
     *  dianggap jatuh tempo oleh ttlFresh -> API dipukul tiap
     *  menit, kebalikan niat backoff. */
    public static boolean flightDue(long tryAt,long retryAfter,
            long now,long ttlMs){
        if(retryAfter>now&&retryAfter-now<=30L*60*1000L)return false;
        return !ttlFresh(tryAt,now,ttlMs);
    }

    // ===== v3.7.5 latar belakang joss (logika murni) =====
    /** Refresh dianggap macet bila berjalan >120 dtk (rantai provider
     *  normal jauh di bawah itu): pemanggil berikutnya boleh mengambil
     *  alih, refresh lama yang akhirnya selesai tidak boleh mematikan
     *  refresh baru (dijaga token generasi di LiveEngine). */
    public static boolean refreshStuck(long startedAtMs,long nowMs){
        // v3.8.7 jam mundur jauh saat refresh jalan juga macet
        return startedAtMs>0&&(nowMs-startedAtMs>120_000L
            ||startedAtMs-nowMs>5*60_000L);
    }
    /** Alarm/job tidak perlu dipasang ulang tiap wallpaper terlihat:
     *  setInexactRepeating yang di-reset terus (layar nyala-mati
     *  berulang) membuat tick 15 mnt tidak pernah jatuh tempo.
     *  Pasang ulang hanya bila dipaksa (boot/ganti paket/jam/zona)
     *  atau pemasangan terakhir >6 jam lalu / belum pernah / jam
     *  mundur jauh. */
    public static boolean shouldReschedule(long lastScheduleMs,long nowMs,
            boolean force){
        if(force||lastScheduleMs<=0)return true;
        long age=nowMs-lastScheduleMs;
        return age<0||age>6*60*60*1000L;
    }

    // ===== v3.7.6 panel rapi + scroll mulus (logika murni) =====
    /** Pratinjau aplikasi hanya digambar ulang bila sedang terlihat
     *  di layar DAN pengguna tidak sedang scroll: render scene 60 fps
     *  saat fling / sudah lewat layar adalah penyebab scroll ngelag. */
    public static boolean shouldDrawPreview(boolean previewVisible,
            boolean userScrolling){
        return previewVisible&&!userScrolling;
    }
    /** v3.8.1 pratinjau juga berhenti saat jari sedang menggeser
     *  slider (peneduh/waktu): render scene penuh bersaing dengan
     *  gerakan jempol di main thread yang sama = slider delay. */
    public static boolean shouldDrawPreview(boolean previewVisible,
            boolean userScrolling,boolean userInteracting){
        return previewVisible&&!userScrolling&&!userInteracting;
    }
    /** v3.8.1 jatuh tempo berbasis JAM, bukan hitung frame:
     *  pratinjau maks 30 fps dan panel 1x/detik harus sama di
     *  layar 60/90/120 Hz (dulu "tiap vsync" = 120 render/detik
     *  dan "tiap 60 frame" = panel 2x/detik di HP 120 Hz Wahyu,
     *  main thread jenuh walau RAM 16 GB). lastMs<=0 = pertama
     *  kali selalu jalan; jam mundur = jalan lagi. */
    public static boolean frameDue(long lastMs,long nowMs,
            long minIntervalMs){
        if(lastMs<=0||minIntervalMs<=0)return true;
        long age=nowMs-lastMs;
        return age<0||age>=minIntervalMs;
    }
    /** Panel teks hanya dibangun ulang berkala (bukan tiap detik):
     *  umur data beresolusi menit, jadi 5 dtk panel live dan 10 dtk
     *  geo/panduan sudah lebih dari cukup dan tidak memicu layout
     *  ulang sehalaman saat scroll. tick pertama (0) selalu jalan. */
    /** v3.8.7 pacing accumulator: deadline gambar berikutnya
     *  sesudah frame ini digambar. Deadline maju selangkah target
     *  dari deadline lama (bukan dari frame sekarang), slot yang
     *  terlewat jauh dilewati. Dengan toleransi setengah vsync di
     *  pemanggil, 90/144/165 Hz rata-rata tetap 60 fps (dulu
     *  ambang delta tetap membuat 90 Hz jatuh ke 45 fps dan
     *  144 Hz naik ke ~72 fps boros). */
    public static long advanceFrameDeadline(long deadlineNs,
            long frameNs,long targetNs,long vsyncNs){
        if(targetNs<=0)return frameNs;
        long d=deadlineNs+targetNs;
        long tol=Math.max(0,vsyncNs/2);
        while(d<=frameNs-tol)d+=targetNs;
        return d;
    }
    public static boolean panelDue(int infoTick,int everySeconds){
        return everySeconds<=1||infoTick<=0||infoTick%everySeconds==0;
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
        // v3.8.0 audit: timestamp masa depan jauh dulu terbaca
        // umur Long.MAX_VALUE menit di panel (absurd); sekarang
        // jujur basi karena jam berubah. Umur sangat lama juga
        // diringkas, bukan ribuan jam.
        if(atMs-nowMs>5*60*1000L)return "basi (jam berubah)";
        long age=ageMinutes(atMs,nowMs);
        if(age>=60L*24*30)return "lebih dari sebulan lalu";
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
    /** Kaki (adsb.fi alt_baro) -> meter; <=0 = tidak diketahui. */
    public static float feetToMeters(double feet){
        if(Double.isNaN(feet)||Double.isInfinite(feet)||feet<=0)return -1f;
        return (float)(feet*0.3048);
    }
    /** Nama hari libur Nager.Date -> nama visual PER SCENE:
     *  nama yang sama tidak tertukar negara. Kunci lama/asing
     *  selain KR/OTHER/GLOBAL tidak menghasilkan event. */
    public static String holidayVisualNameFor(String key,String name){
        if(name==null||name.isEmpty())return null;
        if("KR".equals(key)){
            if(name.contains("Independence Movement"))return "Samiljeol";
            if(name.contains("Buddha"))return "Buddha";
            if(name.contains("Memorial"))return "Hyeonchungil";
            if(name.contains("National Foundation"))return "Gaecheonjeol";
            return holidayVisualName(name);
        }
        if("OTHER".equals(key)||"GLOBAL".equals(key))
            return holidayVisualName(name);
        return null;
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

    // ===== provider cuaca gratis tanpa key (murni, teruji) =====
    /** Teks singkat NOAA/NWS -> WMO. */
    public static int noaaTextToWmo(String text){
        if(text==null)return 3;
        String b=text.toLowerCase(java.util.Locale.ROOT);
        if(b.contains("thunder"))return 95;
        if(b.contains("sleet")||b.contains("hail")
                ||b.contains("ice pellets"))return 66;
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
        double distKm=Math.max(0,Math.min(speedKmh,30000.0)) // v4.0.22 ISS 27.600 km/jam, cap lama 3.000 memotongnya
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

    /** v3.7.8 faktor kabut gunung Korea 0..1: penuh saat kode
     *  cuaca berkabut (45/48), atau mengikuti visibilitas live
     *  rendah (kabut sungguhan walau kode belum berkabut).
     *  Di luar kode kabut dibatasi 0,55 supaya hujan/salju
     *  ber-visibilitas rendah hanya berkabut tipis di gunung,
     *  bukan tertutup total. Visibilitas tidak diketahui/NaN
     *  diabaikan. Cuaca cerah visibilitas bagus = 0, tidak ada
     *  kabut lembah permanen. */
    public static double koreaFogFactor(int weatherCode,
                                        double visibilityKm){
        // v4.0.23 cerah (0/1) = kabut NOL mutlak, walau
        // visibilitas/METAR lama rendah: dulu kabut kotak
        // tetap tampil padahal setting cerah.
        if(weatherCode==0||weatherCode==1)return 0.0;
        boolean fogCode=weatherCode==45||weatherCode==48;
        double f=fogCode?1.0:0.0;
        if(!Double.isNaN(visibilityKm)&&!Double.isInfinite(visibilityKm)
                &&visibilityKm>=0){
            double vf=(7.0-visibilityKm)/6.5;
            vf=Math.max(0.0,Math.min(1.0,vf));
            if(!fogCode)vf=Math.min(vf,0.55);
            f=Math.max(f,vf);
        }
        return f;
    }

    /** v3.8.2 skala roket terhadap lebar layar. Wahyu: roket
     *  putihnya kegedean aneh. Dulu s=0,044 (tinggi badan
     *  ~0,117 lebar layar, lebih besar dari pesawat flat 0,08);
     *  sekarang 0,030, kecil rapi sebanding pesawat. */

    // v4.0.23 jenis pesawat terdeteksi (Wahyu: bedakan cargo,
    // widebody, compact, ulang alik, drone militer, heli
    // militer, satelit). Sumber: kode tipe ICAO + kategori
    // ADS-B + flag militer (adsb.fi t/category/dbFlags);
    // OpenSky tanpa tipe -> fallback prefix callsign.
    public static final int AC_COMPACT=0,AC_WIDE=1,AC_TURBOPROP=2,
        AC_SMALL=3,AC_CARGO=4,AC_SHUTTLE=5,AC_MIL_DRONE=6,
        AC_MIL_HELI=7,AC_SATELLITE=8,AC_MIL_CARGO=9,AC_FIGHTER=10,
        AC_HELI=11;
    private static boolean inList(String v,String list){
        return v!=null&&!v.isEmpty()
            &&(" "+list+" ").contains(" "+v+" "); }
    public static int aircraftKind(String callsign,String typeCode,
            String category,boolean military,double altitudeM){
        String call=callsign==null?"":callsign.trim()
            .toUpperCase(java.util.Locale.ROOT);
        String t=typeCode==null?"":typeCode.trim()
            .toUpperCase(java.util.Locale.ROOT);
        String cat=category==null?"":category.trim()
            .toUpperCase(java.util.Locale.ROOT);
        String pre=call.length()>=3?call.substring(0,3):call;
        if(!Double.isFinite(altitudeM))altitudeM=-1;
        // v4.0.23 audit: prefix 4-5 huruf (ROKAF/QTRC/UAEK)
        // tidak akan pernah cocok dengan pre 3 huruf; cek
        // startsWith terpisah. LAGR/DUKE/EVAC/PAT juga 4 huruf.
        boolean mil=military||inList(pre,
            "RCH CNV RRR ASY GAF FAF IAM BAF NAF PLF HUF"
            +" SHF SVF CFC")
            ||call.startsWith("ROKAF")||call.startsWith("LAGR")
            ||call.startsWith("DUKE")||call.startsWith("EVAC")
            ||call.startsWith("PAT");
        if(inList(t,"MQ9 MQ9B RQ4 RQ4A MQ4 MQ1 RQ7 TB2 AKINCI")
                ||cat.equals("B6"))
            return AC_MIL_DRONE;
        if(cat.equals("B7"))return AC_SHUTTLE;
        if(call.startsWith("NASA")
                &&inList(t,"SCA B74S SHUTTLE"))return AC_SHUTTLE;
        if(call.startsWith("NASA")&&t.isEmpty())return AC_SHUTTLE;
        boolean heli=cat.equals("A7")||inList(t,
            "H60 UH60 S70 H64 AH64 CH47 H47 H53 CH53 EC45 EC35"
            +" AS50 B06 B407 R44 R66 S76 S92 AW139 A139 UH1 H1"
            +" MD50 MD52 LYNX NH90 EH10");
        if(heli)return (mil||inList(t,"H60 UH60 H64 AH64 CH47"
            +" H53 CH53 NH90"))?AC_MIL_HELI:AC_HELI;
        if(inList(t,"F16 F15 F35 FA18 F18 EUFI RFAL F2 F4 A10"
                +" T50 KF21")||cat.equals("A6"))return AC_FIGHTER;
        if(inList(t,"C17 C130 C5 C27 C295 A400 AN12 AN124 A124"
                +" IL76 KC10 KC135 K35R E3CF P8"))return AC_MIL_CARGO;
        if(inList(t,"B74F B77F B76F A33F MD11 DC10 B744F")
                ||inList(pre,"FDX UPS GTI CLX CKS ABX BOX PAC SQC")
                ||call.startsWith("QTRC")
                ||call.startsWith("UAEK"))return AC_CARGO;
        if(inList(t,"A332 A333 A338 A339 A343 A345 A346 A359 A35K"
                +" A388 B763 B764 B772 B773 B77W B77L B788 B789"
                +" B78X B744 B748 B742 B743"))return AC_WIDE;
        if(inList(t,"AT72 AT76 AT75 DH8D DH8C SF34 JS41 E120"
                +" L410 OV10 C208 PC12"))return AC_TURBOPROP;
        if(inList(t,"A318 A319 A320 A321 A20N A21N B737 B738 B739"
                +" B38M B39M B712 B717 E170 E175 E190 E195 E290"
                +" E295 CRJ2 CRJ7 CRJ9 BCS1 BCS3 A221 A223 MD82"
                +" MD83 MD90"))return AC_COMPACT;
        if(cat.equals("A1")||cat.equals("A2")
                ||cat.equals("B1")||cat.equals("B2")
                ||cat.equals("B4"))return AC_SMALL;
        if(cat.equals("A5"))return mil?AC_MIL_CARGO:AC_WIDE;
        if(cat.equals("A3")||cat.equals("A4"))return AC_COMPACT;
        if(mil)return AC_MIL_CARGO;
        if(altitudeM>0&&altitudeM<3000)return AC_TURBOPROP;
        if(call.length()<=5||call.contains("-"))return AC_SMALL;
        if(altitudeM>8000&&inList(pre,"KAL SIA GIA UAE"
                +" QTR CPA EVA THA MAS DLH AFR BAW"))return AC_WIDE;
        return AC_COMPACT;
    }
    /** Contrail hanya jet ketinggian: drone/heli/ulang
     *  alik/satelit/turboprop tidak bercontrail. */
    // v4.0.23 jenis satelit dibedakan: stasiun ISS, stasiun
    // Tiangong, teleskop Hubble, Starlink, cuaca polar, GPS.
    // Live terdeteksi: ISS 25544, Tiangong 48274, Hubble
    // 20580 (wheretheiss.at); Starlink/cuaca/GPS bentuk
    // siap untuk simulasi/preview (tanpa data live segar
    // tidak digambar sebagai satelit asli).
    public static final int SAT_ISS=0,SAT_TIANGONG=1,SAT_HUBBLE=2,
        SAT_STARLINK=3,SAT_WEATHER=4,SAT_GPS=5;
    public static int satelliteKind(int noradId){
        switch(noradId){
            case 25544: return SAT_ISS;
            case 48274: return SAT_TIANGONG;
            case 20580: return SAT_HUBBLE;
            default: return SAT_WEATHER;
        }
    }
    public static String satelliteName(int kind){
        switch(kind){
            case SAT_ISS: return "ISS";
            case SAT_TIANGONG: return "Tiangong";
            case SAT_HUBBLE: return "Hubble";
            case SAT_STARLINK: return "Starlink";
            case SAT_GPS: return "GPS";
            default: return "Satelit cuaca";
        }
    }
    /** Kategori OpenSky (states[17], bilangan) -> kategori
     *  ADS-B huruf yang dipakai aircraftKind. 0/1 tidak ada
     *  info, 2 ringan, 3 kecil, 4 besar, 5 high-vortex,
     *  6 berat, 7 performa tinggi, 8 rotorcraft, 9 glider,
     *  10 balon, 11 parasut, 12 ultralight, 13 cadangan,
     *  14 UAV, 15 luar angkasa, 16 kendaraan darat,
     *  17 darurat, 18 layanan darat, 19 rintangan. */
    public static String openSkyCategoryToAdsB(int cat){
        switch(cat){
            case 2: return "A1"; case 3: return "A2";
            case 4: return "A3"; case 5: return "A4";
            case 6: return "A5"; case 7: return "A6";
            case 8: return "A7"; case 9: return "B1";
            case 10: return "B2"; case 12: return "B4";
            case 14: return "B6"; case 15: return "B7";
            default: return "";
        }
    }
    /** Arah mata angin 16 titik (NOAA windDirection bisa
     *  NNE/ENE/dst; dulu hanya 8 titik, sisanya jatuh ke
     *  barat 270 yang salah). Tidak dikenal = 270. */
    public static double compassPointDeg(String s){
        if(s==null)return 270;
        switch(s.trim().toUpperCase(java.util.Locale.ROOT)){
            case "N": return 0; case "NNE": return 22.5;
            case "NE": return 45; case "ENE": return 67.5;
            case "E": return 90; case "ESE": return 112.5;
            case "SE": return 135; case "SSE": return 157.5;
            case "S": return 180; case "SSW": return 202.5;
            case "SW": return 225; case "WSW": return 247.5;
            case "W": return 270; case "WNW": return 292.5;
            case "NW": return 315; case "NNW": return 337.5;
            default: return 270;
        }
    }
    /** Visibilitas METAR (statute mile teks: "10+", "1/2",
     *  "1 1/2", "M1/4" = kurang dari 1/4) -> km; -1 tidak
     *  diketahui. Dulu pecahan gagal parse = -1, jadi kabut
     *  pekat justru tidak terdeteksi METAR. */
    public static double metarVisKm(String v){
        if(v==null)return -1;
        String t=v.trim().toUpperCase(java.util.Locale.ROOT)
            .replace("+","");
        if(t.isEmpty())return -1;
        boolean less=t.startsWith("M");
        if(less)t=t.substring(1).trim();
        try{
            double miles=0;
            for(String part:t.split("\\s+")){
                int slash=part.indexOf('/');
                if(slash>0){
                    double num=Double.parseDouble(
                        part.substring(0,slash));
                    double den=Double.parseDouble(
                        part.substring(slash+1));
                    if(den==0)return -1;
                    miles+=num/den;
                }else miles+=Double.parseDouble(part);
            }
            if(!Double.isFinite(miles)||miles<0)return -1;
            if(less)miles*=0.9; // M1/4: di bawah 1/4 mil
            return miles*1.60934;
        }catch(Throwable e){ return -1; }
    }
    /** Heading gerak satelit (derajat dari utara) dari dua
     *  fix sub-satelit berurutan, untuk dead reckoning yang
     *  mengikuti arah orbit asli (bukan selalu timur 90:
     *  orbit ISS miring 51,6 derajat, heading di ekuator
     *  ~51/129). Fix sama/tidak sah = fallback. */
    public static double satelliteHeadingDeg(double lat1,
            double lon1,double lat2,double lon2,double fallback){
        if(!Double.isFinite(lat1)||!Double.isFinite(lon1)
                ||!Double.isFinite(lat2)||!Double.isFinite(lon2))
            return sanitizeWindDir(fallback);
        double phi1=Math.toRadians(sanitizeLat(lat1));
        double phi2=Math.toRadians(sanitizeLat(lat2));
        double dLam=Math.toRadians(
            sanitizeLon(lon2)-sanitizeLon(lon1));
        double y=Math.sin(dLam)*Math.cos(phi2);
        double x=Math.cos(phi1)*Math.sin(phi2)
            -Math.sin(phi1)*Math.cos(phi2)*Math.cos(dLam);
        if(Math.abs(x)<1e-12&&Math.abs(y)<1e-12)
            return sanitizeWindDir(fallback);
        return sanitizeWindDir(
            Math.toDegrees(Math.atan2(y,x)));
    }
    public static boolean aircraftContrail(int kind){
        return kind==AC_COMPACT||kind==AC_WIDE||kind==AC_CARGO
            ||kind==AC_MIL_CARGO||kind==AC_FIGHTER; }


    /** v4.0.25 Morning Calm Korea: pagi fajar-terbit awal,
     *  kabut tipis + cahaya lembut + danau tenang. Faktor
     *  0..1 kontinu (anti-berkedip): puncak alt matahari
     *  -1..+6 derajat, hilang di bawah -7 / di atas +16,
     *  hanya cerah-berawan sebagian (awan <=65%), angin
     *  tenang (<=18 km/jam memudar), tanpa hujan/salju/
     *  badai/kabut pekat (kode 45/48 = kabut asli sendiri,
     *  Morning Calm tidak menumpuk). NaN aman = 0. */
    public static double morningCalmFactor(double sunAltDeg,
            int weatherCode,double cloudPct,double windKmh){
        if(Double.isNaN(sunAltDeg)||Double.isNaN(cloudPct)
                ||Double.isNaN(windKmh))return 0.0;
        if(weatherCode>=51)return 0.0; // hujan/salju/badai
        if(weatherCode==45||weatherCode==48)return 0.0;
        double dawn=ramp01((float)sunAltDeg,-7f,-1f)
            *(1.0-ramp01((float)sunAltDeg,6f,16f));
        double clear=1.0-ramp01((float)cloudPct,35f,65f);
        double calm=1.0-ramp01((float)windKmh,7f,18f);
        return clamp(dawn*clear*calm,0.0,1.0,0.0);
    }

    // ===== v4.0.25 Starlink train data asli (TLE CelesTrak) =====
    // Elemen: {epochMs, inc, raan, ecc, argp, meanAnom,
    // meanMotionRevDay, launchYYNNN}. Propagasi Kepler
    // sederhana dari elemen rata-rata TLE (bukan SGP4 penuh;
    // cukup akurat visual beberapa km untuk train segar,
    // elemen diperbarui <=12 jam, dipakai maks 36 jam).
    public static double[] parseTle425(String l1,String l2){
        try{
            if(l1==null||l2==null||l1.length()<64||l2.length()<63)
                return null;
            if(l1.charAt(0)!='1'||l2.charAt(0)!='2')return null;
            int yy=Integer.parseInt(l1.substring(18,20).trim());
            double day=Double.parseDouble(l1.substring(20,32).trim());
            int year=yy<57?2000+yy:1900+yy;
            java.util.Calendar cal=java.util.Calendar.getInstance(
                java.util.TimeZone.getTimeZone("UTC"));
            cal.clear(); cal.set(year,0,1,0,0,0);
            long epoch=cal.getTimeInMillis()
                +(long)((day-1.0)*86400000.0);
            String des=l1.substring(9,17).trim(); // YYNNNAAA
            double launch=Double.parseDouble(des.substring(0,5));
            double inc=Double.parseDouble(l2.substring(8,16).trim());
            double raan=Double.parseDouble(l2.substring(17,25).trim());
            double ecc=Double.parseDouble("0."+l2.substring(26,33).trim());
            double argp=Double.parseDouble(l2.substring(34,42).trim());
            double ma=Double.parseDouble(l2.substring(43,51).trim());
            double mm=Double.parseDouble(l2.substring(52,63).trim());
            if(!(inc>=0&&inc<=180&&ecc>=0&&ecc<0.1&&mm>10&&mm<18))
                return null;
            return new double[]{epoch,inc,raan,ecc,argp,ma,mm,launch};
        }catch(Throwable t){ return null; }
    }
    /** Ketinggian orbit km dari mean motion (rev/hari). */
    public static double tleAltitudeKm425(double meanMotion){
        if(!(meanMotion>0))return -1;
        double n=meanMotion*2*Math.PI/86400.0; // rad/dtk
        double a=Math.cbrt(398600.4418/(n*n));
        return a-6371.0;
    }
    /** Pilih train: satu peluncuran (designator sama),
     *  >=6 satelit, epoch <=60 hari, sebaran mean anomaly
     *  melingkar <=45 derajat (masih berderet), ketinggian
     *  250-700 km. Skor terkecil = sebaran - jumlah.
     *  Hasil terurut mean anomaly; kosong bila tidak ada
     *  train layak (jangan gambar karangan). */
    public static java.util.List<double[]> selectStarlinkTrain425(
            java.util.List<double[]> all,long nowMs){
        java.util.Map<Double,java.util.List<double[]>> byLaunch=
            new java.util.HashMap<>();
        if(all!=null)for(double[] e:all){
            if(e==null||e.length<8)continue;
            byLaunch.computeIfAbsent(e[7],
                k->new java.util.ArrayList<>()).add(e);
        }
        java.util.List<double[]> best=null; double bestScore=1e18;
        for(java.util.List<double[]> g:byLaunch.values()){
            if(g.size()<6)continue;
            double newest=0; for(double[] e:g)newest=Math.max(newest,e[0]);
            if(nowMs-newest>60L*86400000L)continue;
            double alt=tleAltitudeKm425(g.get(0)[6]);
            if(alt<250||alt>700)continue;
            double[] mas=new double[g.size()];
            for(int i=0;i<g.size();i++)
                mas[i]=((g.get(i)[5]%360)+360)%360;
            java.util.Arrays.sort(mas);
            double maxGap=0;
            for(int i=0;i<mas.length;i++){
                double nxt=mas[(i+1)%mas.length]
                    +(i==mas.length-1?360:0);
                maxGap=Math.max(maxGap,nxt-mas[i]);
            }
            double spread=360-maxGap;
            if(spread>45)continue;
            double score=spread-Math.min(g.size(),40);
            if(score<bestScore){ bestScore=score; best=g; }
        }
        if(best==null)return java.util.Collections.emptyList();
        java.util.List<double[]> out=new java.util.ArrayList<>(best);
        out.sort((a,b)->Double.compare(
            ((a[5]%360)+360)%360,((b[5]%360)+360)%360));
        if(out.size()>36)out=out.subList(0,36);
        return out;
    }
    /** Propagasi Kepler: {lat, lon, altKm} pada nowMs. */
    public static double[] propagateTle425(double[] e,long nowMs){
        if(e==null||e.length<8)return null;
        double dt=(nowMs-e[0])/1000.0;
        double n=e[6]*2*Math.PI/86400.0;
        double a=Math.cbrt(398600.4418/(n*n));
        double M=Math.toRadians(e[5])+n*dt;
        double E=M;
        for(int i=0;i<6;i++)
            E=E-(E-e[3]*Math.sin(E)-M)/(1-e[3]*Math.cos(E));
        double nu=Math.atan2(Math.sqrt(1-e[3]*e[3])*Math.sin(E),
            Math.cos(E)-e[3]);
        double r=a*(1-e[3]*Math.cos(E));
        double u=Math.toRadians(e[4])+nu; // argumen lintang
        double inc=Math.toRadians(e[1]), raan=Math.toRadians(e[2]);
        double x=r*(Math.cos(raan)*Math.cos(u)
            -Math.sin(raan)*Math.sin(u)*Math.cos(inc));
        double y=r*(Math.sin(raan)*Math.cos(u)
            +Math.cos(raan)*Math.sin(u)*Math.cos(inc));
        double z=r*Math.sin(u)*Math.sin(inc);
        // GMST derajat (rumus baku)
        double jd=nowMs/86400000.0+2440587.5;
        double gmst=(280.46061837+360.98564736629*(jd-2451545.0))%360;
        double lon=Math.toDegrees(Math.atan2(y,x))-gmst;
        lon=((lon+540)%360)-180;
        double lat=Math.toDegrees(Math.asin(z/r));
        return new double[]{lat,lon,r-6371.0};
    }
    public static String encodeTrain425(
            java.util.List<double[]> train){
        StringBuilder sb=new StringBuilder();
        for(double[] e:train){
            if(sb.length()>0)sb.append(';');
            for(int i=0;i<8;i++){
                if(i>0)sb.append(',');
                sb.append(i==0?Long.toString((long)e[0])
                    :String.format(java.util.Locale.US,"%.6f",e[i]));
            }
        }
        return sb.toString();
    }
    public static java.util.List<double[]> decodeTrain425(String csv){
        java.util.List<double[]> out=new java.util.ArrayList<>();
        if(csv==null||csv.isEmpty())return out;
        for(String row:csv.split(";")){
            String[] f=row.split(",");
            if(f.length<8)continue;
            try{
                double[] e=new double[8];
                for(int i=0;i<8;i++)e[i]=Double.parseDouble(f[i]);
                out.add(e);
            }catch(Throwable ignored){}
        }
        return out;
    }

    /** v4.0.25 progres SIMULASI Starlink train (panel saja;
     *  wallpaper asli memakai data TLE CelesTrak asli,
     *  bukan siklus ini). Siklus 36 dtk, train 18 dtk. */
    public static double starlinkSimProgress(long nowMs,boolean sim){
        if(sim){
            double cyc=Math.floorMod(nowMs,36000L)/1000.0;
            return cyc<18?cyc/18.0:-1;
        }
        long cyc=Math.floorMod(nowMs,7_200_000L);
        return cyc<50_000L?cyc/50_000.0:-1;
    }
    /** v3.9.2 progres heli sesekali (bergantian dgn train simulasi). */
    public static double heliProgress(long nowMs,boolean sim){
        if(sim){
            double cyc=Math.floorMod(nowMs,36000L)/1000.0;
            return cyc>=18?(cyc-18)/18.0:-1;
        }
        long cyc=Math.floorMod(nowMs,7_200_000L);
        return (cyc>=3_600_000L&&cyc<3_655_000L)
            ?(cyc-3_600_000L)/55_000.0:-1;
    }
    /** v3.9.2 arah train/heli bergantian tiap siklus. */
    public static boolean skyVehicleFlip(long nowMs,boolean sim){
        return sim?Math.floorMod(
                        Math.floorDiv(nowMs,36000L),2L)==1L
                  :Math.floorMod(
                        Math.floorDiv(nowMs,7_200_000L),2L)==1L;
    }
    /** v3.8.2 pitch badan mengikuti arah gerak (capung):
     *  derajat dari vektor kecepatan, dibatasi +-28 derajat
     *  supaya hover/dart tidak jungkir balik aneh. dx dianggap
     *  sudah dilipat ke arah hadap (selalu >=0 oleh pemanggil
     *  yang membalik badan saat bergerak ke kiri). Kecepatan
     *  nol/NaN = datar. */
    public static double headingPitchDeg(double dx,double dy){
        if(Double.isNaN(dx)||Double.isNaN(dy)
                ||Double.isInfinite(dx)||Double.isInfinite(dy))
            return 0.0;
        if(Math.abs(dx)<1e-9&&Math.abs(dy)<1e-9)return 0.0;
        double deg=Math.toDegrees(Math.atan2(dy,Math.abs(dx)));
        return Math.max(-28.0,Math.min(28.0,deg));
    }

    // ===== v3.8.3 hari libur Korea (logika murni) =====
    /** Nama visual hari libur/tradisional Korea yang dikenal
     *  renderer; nama live lain (mis. substitute) tidak menutupi
     *  hari tradisional dari tabel. */
    public static boolean isKoreaHolidayName(String name){
        if(name==null)return false;
        switch(name){
            case "Malam Tahun Baru": case "Tahun Baru":
            case "Seollal": case "Chuseok": case "Buddha":
            case "Samiljeol": case "Hari Anak": case "Hyeonchungil":
            case "Gwangbokjeol": case "Gaecheonjeol":
            case "Hangeul": case "Natal": case "Ipchun":
            case "Daeboreum": case "Samjinnal": case "Hansik":
            case "Dano": case "Yudu": case "Chilseok":
            case "Baekjung": case "Jungyangjeol": case "Dongji":
            case "Yeondeunghoe":
                return true;
            default: return false;
        }
    }
    /** v4.0.21 Blok 3 prioritas satu event aktif Korea:
     *  Seollal > Chuseok > Buddha/Yeondeunghoe (festival
     *  lampion) > Daeboreum > hari libur nasional >
     *  Dongji > tradisional lain. Makin besar makin menang. */
    public static int koreaHolidayPriority(String name){
        if(name==null)return 0;
        switch(name){
            case "Seollal": return 100;
            case "Chuseok": return 95;
            case "Buddha": case "Yeondeunghoe": return 90;
            case "Daeboreum": return 85;
            case "Malam Tahun Baru": case "Tahun Baru":
            case "Samiljeol": case "Hari Anak":
            case "Hyeonchungil": case "Gwangbokjeol":
            case "Gaecheonjeol": case "Hangeul":
            case "Natal": return 70;
            case "Dongji": return 60;
            default: return isKoreaHolidayName(name)?40:0;
        }
    }
    /** Semua kandidat hari besar Korea pada tanggal itu:
     *  solar tetap + lunar/istilah matahari dihitung astronomi
     *  v4.0.23 (tanpa tabel kedaluwarsa), dievaluasi dalam satu
     *  engine (bukan urutan if yang menyembunyikan tabrakan). */
    public static String[] koreaHolidayCandidates(int y,int mo,int d){
        String md=mo+"-"+d;
        long today=daysFromCivil(y,mo,d);
        String[] out=new String[4]; int n=0;
        if(md.equals("12-31"))out[n++]="Malam Tahun Baru";
        if(md.equals("1-1"))out[n++]="Tahun Baru";
        if(isKoreanLunarDate(y,mo,d,1,1))out[n++]="Seollal";
        if(isKoreanLunarDate(y,mo,d,8,15))out[n++]="Chuseok";
        if(isKoreanLunarDate(y,mo,d,4,8))out[n++]="Buddha";
        if(md.equals("3-1"))out[n++]="Samiljeol";
        if(md.equals("5-5"))out[n++]="Hari Anak";
        if(md.equals("6-6"))out[n++]="Hyeonchungil";
        if(md.equals("8-15"))out[n++]="Gwangbokjeol";
        if(md.equals("10-3"))out[n++]="Gaecheonjeol";
        if(md.equals("10-9"))out[n++]="Hangeul";
        if(md.equals("12-25"))out[n++]="Natal";
        if(today==solarTermDay(y,315,2,4))out[n++]="Ipchun";
        if(isKoreanLunarDate(y,mo,d,1,15))out[n++]="Daeboreum";
        if(isKoreanLunarDate(y,mo,d,3,3))out[n++]="Samjinnal";
        // Hansik: hari ke-105 sesudah Dongji tahun sebelumnya
        // (tanggal KST Dongji + 105; 2026 jatuh 6 Apr, bukan 5).
        if(today==solarTermDay(y-1,270,12,21)+105)out[n++]="Hansik";
        if(isKoreanLunarDate(y,mo,d,5,5))out[n++]="Dano";
        if(isKoreanLunarDate(y,mo,d,6,15))out[n++]="Yudu";
        if(isKoreanLunarDate(y,mo,d,7,7))out[n++]="Chilseok";
        if(isKoreanLunarDate(y,mo,d,7,15))out[n++]="Baekjung";
        if(isKoreanLunarDate(y,mo,d,9,9))out[n++]="Jungyangjeol";
        if(today==solarTermDay(y,270,12,21))out[n++]="Dongji";
        String[] r=new String[n];
        System.arraycopy(out,0,r,0,n);
        return r;
    }
    /** Pilih satu pemenang dari kandidat (prioritas tertinggi;
     *  seri = kandidat pertama, deterministik). */
    public static String pickKoreaHoliday(String[] cands){
        String best=null; int bp=0;
        if(cands!=null)for(String c:cands){
            int pr=koreaHolidayPriority(c);
            if(pr>bp){ bp=pr; best=c; }
        }
        return best;
    }
    /** Satu sumber kebenaran activeHolidayId Korea: kandidat
     *  tabel + nama live dikenal (Nager) dinilai berprioritas
     *  bersama; live tak dikenal (substitute mentah) tidak
     *  menutupi apa pun. */
    public static String resolveKoreaHoliday(int y,int mo,int d,
            String liveVisual){
        String[] cands=koreaHolidayCandidates(y,mo,d);
        String best=pickKoreaHoliday(cands);
        if(isKoreaHolidayName(liveVisual)
                &&koreaHolidayPriority(liveVisual)
                    >koreaHolidayPriority(best))
            return liveVisual;
        return best!=null?best:
            (isKoreaHolidayName(liveVisual)?liveVisual:null);
    }
    /** Mode gantung lampion di tiang/jalur Hanyangdoseong:
     *  hanya perayaan lampion; di luar itu lampion jalur mati
     *  total (bukan melayang sepanjang tahun). */
    public static boolean lanternAttachMode(String name){
        if(name==null)return false;
        switch(name){
            case "Seollal": case "Daeboreum": case "Buddha":
            case "Yeondeunghoe": case "Chuseok": case "Dongji":
                return true;
            // v4.0.36 koreksi Wahyu: Tahun Baru TIDAK pakai
            // lampion (dahan maupun jalur) — cukup drone
            // countdown + kembang api. Lampu jalur tetap menyala.
            default: return false;
        }
    }
    /** Lampion gantung di dahan bunga ceri kiri atas (ranting
     *  magpie): tampil hanya saat perayaan lampion aktif,
     *  sama seperti lampion tiang jalur; hari biasa mati
     *  total. Seollal memakai lampion kotak khasnya. */
    public static boolean branchLanternMode(String name){
        return lanternAttachMode(name);
    }
    /** v4.0.36 lampion kecil jalur mode biasa ikut dimatikan
     *  khusus Malam/Tahun Baru (termasuk jendela H-1/H+1-nya)
     *  supaya tidak ada lampion sama sekali di Tahun Baru;
     *  hari biasa lampion jalur keputusan Wahyu tetap ada. */
    public static boolean newYearLanternSuppressed436(String name){
        return "Tahun Baru".equals(name)
            ||"Malam Tahun Baru".equals(name);
    }
    /** Anti bentrok overlay: saat lampion jalur aktif,
     *  layangan ditahan/digeser keluar supaya tidak memotong
     *  lampion, matahari, atau ranting magpie. */
    public static boolean kiteSuppressedByLanterns(String name){
        return lanternAttachMode(name);
    }
    /** Jendela crossfade perayaan Korea: H-1 dipasang 0,65,
     *  hari H penuh 1, H+1 dibongkar 0,45, dan H+2 khusus
     *  perayaan besar tradisional (Seollal/Chuseok/Buddha)
     *  0,30. Mengembalikan nama event jendela itu (satu saja,
     *  prioritas tertinggi bila dua jendela beririsan) supaya
     *  lampion jalur + badge + gate langit tetap satu suara. */
    public static String koreaHolidayWindowName(int y,int mo,int d){
        long today=daysFromCivil(y,mo,d);
        String best=null; float bf=0f;
        for(int off=-2;off<=1;off++){
            // off = selisih hari event terhadap hari ini:
            // +1 besok (H-1), 0 hari H, -1 kemarin, -2 H+2
            int[] dt=civilFromDays(today+off);
            String name=pickKoreaHoliday(
                koreaHolidayCandidates(dt[0],dt[1],dt[2]));
            if(name==null)continue;
            float f=off==1?0.65f:off==0?1f:off==-1?0.45f:
                (koreaHolidayPriority(name)>=90?0.30f:0f);
            if(f>bf||(f==bf&&f>0f&&koreaHolidayPriority(name)
                    >koreaHolidayPriority(best))){
                bf=f; best=name;
            }
        }
        return bf>0f?best:null;
    }
    public static float koreaHolidayCrossfade(int y,int mo,int d){
        long today=daysFromCivil(y,mo,d);
        float bf=0f;
        for(int off=-2;off<=1;off++){
            int[] dt=civilFromDays(today+off);
            String name=pickKoreaHoliday(
                koreaHolidayCandidates(dt[0],dt[1],dt[2]));
            if(name==null)continue;
            float f=off==1?0.65f:off==0?1f:off==-1?0.45f:
                (koreaHolidayPriority(name)>=90?0.30f:0f);
            bf=Math.max(bf,f);
        }
        return bf;
    }
    // ===== v4.0.21 Prompt Final: resolver event multi-scene =====
    /** Tier event per scene: 2=MAJOR_EVENT, 1=MINOR_EVENT,
     *  0=bukan event scene itu (anti bocor antar-negara). */
    public static int eventTier(String scene,String name){
        if(scene==null||name==null)return 0;
        if("KR".equals(scene)){
            switch(name){
                case "Seollal": case "Chuseok": case "Daeboreum":
                case "Buddha": case "Yeondeunghoe": return 2;
                default: return isKoreaHolidayName(name)?1:0;
            }
        }
        if("OTHER".equals(scene)){
            if("Hari Mercusuar".equals(name)
                    ||"Hari Pelaut".equals(name))return 1;
            String code=indonesiaHolidayCode432(name);
            if(code==null)return 0;
            switch(code){
                case "IDUL_FITRI": case "IDUL_ADHA":
                case "NYEPI": case "NATAL": case "KEMERDEKAAN":
                case "IMLEK": case "WAISAK": return 2;
                default: return 1;
            }
        }
        if("GLOBAL".equals(scene))
            return ("Tahun Baru".equals(name)
                ||"Malam Tahun Baru".equals(name))?1:0;
        return 0;
    }
    /** Prioritas satu event aktif per scene (MAJOR > nasional >
     *  MINOR tradisional/maritim). */
    public static int sceneEventPriority(String scene,String name){
        int tier=eventTier(scene,name);
        if(tier==0)return 0;
        if("KR".equals(scene))return koreaHolidayPriority(name);
        if(tier==2)return 95;
        return 60;
    }
    /** Nama event EXACT hari itu untuk scene aktif saja:
     *  kalender solar+lunar dievaluasi per scene (zona waktu
     *  scene dipilih pemanggil lewat tanggal scene), nama live
     *  hanya diterima bila memang event scene itu. */
    public static String resolveSceneEvent(String scene,int y,
            int mo,int d,String liveVisual){
        if("KR".equals(scene))
            return resolveHolidayName(scene,y,mo,d,liveVisual);
        String table=holidayTableName(scene,y,mo,d);
        if(table!=null)return table;
        return eventTier(scene,liveVisual)>0?liveVisual:null;
    }
    /** State event: 2=EXACT_HOLIDAY, 1=WINDOW_TRANSITION
     *  (H-1/H+1, MAJOR sampai H+2), 0=NORMAL_DAY. */
    public static int sceneEventState(String scene,int y,int mo,int d){
        if(resolveSceneEvent(scene,y,mo,d,null)!=null)return 2;
        return sceneEventWindowName(scene,y,mo,d)!=null?1:0;
    }
    /** Nama event jendela transisi (satu saja, prioritas
     *  tertinggi bila dua jendela beririsan). */
    public static String sceneEventWindowName(String scene,
            int y,int mo,int d){
        long today=daysFromCivil(y,mo,d);
        String best=null; float bf=0f;
        for(int off=-2;off<=1;off++){
            if(off==0)continue;
            int[] dt=civilFromDays(today+off);
            String name=resolveSceneEvent(scene,dt[0],dt[1],dt[2],null);
            if(name==null)continue;
            float f=off==1?0.65f:off==-1?0.45f:
                (eventTier(scene,name)==2?0.30f:0f);
            if(f>bf||(f==bf&&f>0f&&sceneEventPriority(scene,name)
                    >sceneEventPriority(scene,best))){
                bf=f; best=name;
            }
        }
        return bf>0f?best:null;
    }
    /** Faktor crossfade ornamen: EXACT 1, H-1 0,65, H+1 0,45,
     *  MAJOR H+2 0,30, NORMAL_DAY 0 (ornamen OFF). */
    public static float sceneEventCrossfade(String scene,
            int y,int mo,int d){
        if(resolveSceneEvent(scene,y,mo,d,null)!=null)return 1f;
        long today=daysFromCivil(y,mo,d);
        float bf=0f;
        for(int off=-2;off<=1;off++){
            if(off==0)continue;
            int[] dt=civilFromDays(today+off);
            String name=resolveSceneEvent(scene,dt[0],dt[1],dt[2],null);
            if(name==null)continue;
            float f=off==1?0.65f:off==-1?0.45f:
                (eventTier(scene,name)==2?0.30f:0f);
            bf=Math.max(bf,f);
        }
        return bf;
    }
    /** Preset panel uji per scene: mode "MAJOR"/"MINOR"
     *  memaksa event contoh scene itu tanpa mengubah jam
     *  sistem; "OFF"=NORMAL_DAY paksa; selain itu null=Auto. */
    public static String eventOverridePreset(String scene,String mode){
        if(mode==null)return null;
        if("MAJOR".equals(mode)){
            if("KR".equals(scene))return "Chuseok";
            if("OTHER".equals(scene))return "Hari Mercusuar";
            if("GLOBAL".equals(scene))return "Tahun Baru";
            return null;
        }
        if("MINOR".equals(mode)){
            if("KR".equals(scene))return "Dongji";
            if("OTHER".equals(scene))return "Hari Pelaut";
            if("GLOBAL".equals(scene))return "Malam Tahun Baru";
            return null;
        }
        return null;
    }
    /** Lampion jalur hanya menyala pada perayaan lampion dan
     *  padam saat cuaca ekstrem (badai/hujan deras/kabut
     *  pekat), hari biasa selalu mati. */
    public static boolean lanternAllowed(String name,int weatherCode,
            float fogF,float rainF,float stormF){
        if(!lanternAttachMode(name))return false;
        if(weatherCode>=95||weatherCode==65||weatherCode==67
                ||weatherCode==82)return false;
        if(fogF>0.8f||stormF>0.6f)return false;
        return holidayWeatherDim(weatherCode,fogF,rainF,stormF)>0.45f;
    }
    /** Campuran musim vegetasi kontinu [dingin,semi,panas,
     *  gugur] ternormalisasi dari fenologi: renderer me-lerp
     *  warna lapis hutan dengan bobot ini, jadi transisi
     *  musim mengalir, tidak lompat di batas bulan. */
    public static float[] vegetationSeasonMix(double dayOfYear){
        return phenologyWeights(phenology(dayOfYear));
    }
    /** Hari bendera Taegeukgi di teras Namsan (Hyeonchungil
     *  setengah tiang, sisanya dikibarkan penuh). */
    public static boolean isKoreaFlagDay(String name){
        return "Samiljeol".equals(name)||"Hyeonchungil".equals(name)
            ||"Gwangbokjeol".equals(name)||"Gaecheonjeol".equals(name)
            ||"Hangeul".equals(name);
    }
    /** Setengah tiang HANYA Hyeonchungil (6 Juni, hari
     *  peringatan pahlawan); hari bendera lain penuh. */
    public static boolean flagHalfMast(String name){
        return "Hyeonchungil".equals(name);
    }
    /** Mode LowerPierAndTrailLayer anti-tabrakan:
     *  1=hari nasional/bendera Korea: Taegeukgi tiang utama
     *  sisi kanan dermaga; 2=hari tradisional Korea:
     *  lampion interaktif tiang utama; 0=hari biasa: tiang
     *  lampu pendar. Satu mode saja, tidak menumpuk. */
    public static int lowerPierMode(String name){
        if(isKoreaFlagDay(name))return 1;
        if(name==null)return 0;
        switch(name){
            case "Seollal": case "Daeboreum": case "Buddha":
            case "Yeondeunghoe": case "Chuseok": case "Dongji":
            case "Ipchun": case "Samjinnal": case "Hansik":
            case "Dano": case "Yudu": case "Chilseok":
            case "Baekjung": case "Jungyangjeol":
                return 2;
            default: return 0;
        }
    }
    /** Faktor kibar bendera dari kecepatan angin km/jam asli:
     *  <=2 tenang total (kain terkulai rapat tiang, tidak
     *  berkibar), sepoi terangkat bertahap smoothstep (tidak
     *  menyentak di ambang), >=24 berkibar penuh kuat. */
    public static double flagWindFactor(double windKmh){
        if(Double.isNaN(windKmh)||Double.isInfinite(windKmh))return 0;
        double t=Math.max(0,Math.min(1,(windKmh-2.0)/22.0));
        return t*t*(3-2*t);
    }
    /** Intensitas kembang api tahun baru (koreksi Wahyu v3.8.4):
     *  interval 23.00 31 Desember sampai 01.00 1 Januari.
     *  23.00 mulai kecil, makin ramai, PUNCAK kembang api besar tepat
     *  jam 00.00, lalu mereda sampai 01.00 berhenti. Di luar
     *  interval itu tidak ada. month 1..12, hour jam Seoul. */
    public static double fireworksIntensity(int month,int day,double hour){
        if(Double.isNaN(hour))return 0;
        if(month==12&&day==31&&hour>=23.0&&hour<24.0){
            double t=hour-23.0; return 0.25+0.75*t*t;
        }
        if(month==1&&day==1&&hour>=0.0&&hour<1.0){
            return 1.0-0.8*hour*hour; // 00.00 puncak, 01.00 habis
        }
        return 0;
    }
    /** Urutan pergantian tahun (koreksi Wahyu): 23.59.50
     *  countdown drone 10..1 (satu angka per detik), tepat
     *  00.00 drone "새해 복 많이 받으세요 [tahun]년", lalu roket
     *  kembang api raksasa meluncur dan meledak. Interval kembang api
     *  23.00-01.00 dipertahankan; kembang api biasa jeda sesaat
     *  selama countdown + awal ucapan supaya urutannya jelas.
     *  Simulasi panel: siklus 20 detik urutan yang sama. */
    public static int newYearCountdown(int month,int day,double hour,
                                       boolean sim,long nowMs){
        if(sim){
            double ph=Math.floorMod(nowMs,20000L)/1000.0;
            return ph<10.0?10-(int)ph:-1;
        }
        if(month!=12||day!=31||Double.isNaN(hour))return -1;
        double sec=hour*3600.0;
        if(sec<86390.0||sec>=86400.0)return -1;
        return 10-(int)(sec-86390.0);
    }
    /** Fade ucapan drone sesudah countdown: asli 00.00.00-
     *  00.00.09 (muncul bertahap, penuh, memudar saat kembang api
     *  raksasa meledak); simulasi detik 10-19 siklus. */
    public static double newYearHappyFade(int month,int day,double hour,
                                          boolean sim,long nowMs){
        double t;
        if(sim){
            double ph=Math.floorMod(nowMs,20000L)/1000.0;
            if(ph<10.0||ph>=19.0)return 0;
            t=ph-10.0;
        }else{
            if(month!=1||day!=1||Double.isNaN(hour))return 0;
            t=hour*3600.0;
            if(t<0||t>=9.0)return 0;
        }
        double f=Math.min(t/0.8,(9.0-t)/2.5);
        f=Math.max(0,Math.min(1,f));
        return f*f*(3-2*f);
    }
    /** Progres kembang api raksasa sesudah ucapan: 0..1 selama
     *  00.00.03-00.00.10 (roket meluncur lalu meledak besar);
     *  simulasi detik 13-20. -1 = belum/sudah lewat. */
    public static double newYearGrandProgress(int month,int day,
            double hour,boolean sim,long nowMs){
        double t;
        if(sim){
            double ph=Math.floorMod(nowMs,20000L)/1000.0;
            if(ph<13.0||ph>=20.0)return -1;
            t=ph-13.0;
        }else{
            if(month!=1||day!=1||Double.isNaN(hour))return -1;
            t=hour*3600.0-3.0;
            if(t<0||t>=7.0)return -1;
        }
        return t/7.0;
    }
    /** Kembang api biasa jeda selama countdown + ucapan awal
     *  (23.59.50-00.00.03) supaya drone terbaca; sesudah
     *  itu kembang api raksasa + interval 23-01 lanjut seperti
     *  biasa. Simulasi: jeda detik 0-13 siklus. */
    public static boolean newYearFireworksPaused(int month,int day,
            double hour,boolean sim,long nowMs){
        if(sim)return Math.floorMod(nowMs,20000L)<13000L;
        if(month==12&&day==31)return hour*3600.0>=86390.0;
        if(month==1&&day==1)return hour*3600.0<3.0;
        return false;
    }
    /** Nama PENDEK hari libur Korea dalam huruf Korea (Hangul)
     *  yang tampil di bawah asap/kode penerbangan pesawat yang
     *  lewat pada hari itu. Koreksi Wahyu v3.8.6: BUKAN ucapan
     *  kalimat panjang, cukup nama harinya saja
     *  (\ud06c\ub9ac\uc2a4\ub9c8\uc2a4\ub0a0, \uad11\ubcf5\uc808, \ucd94\uc11d, \uc124\ub0a0).
     *  null = bukan hari libur Korea dikenal. */
    public static String koreanGreeting(String name){
        if(name==null)return null;
        switch(name){
            case "Tahun Baru": return "\uc2e0\uc815";
            case "Malam Tahun Baru": return "\uc81c\uc57c";
            case "Seollal": return "\uc124\ub0a0";
            case "Samiljeol": return "\uc0bc\uc77c\uc808";
            case "Hari Anak": return "\uc5b4\ub9b0\uc774\ub0a0";
            case "Buddha": return "\uc11d\uac00\ud0c4\uc2e0\uc77c";
            case "Hyeonchungil": return "\ud604\ucda9\uc77c";
            case "Gwangbokjeol": return "\uad11\ubcf5\uc808";
            case "Chuseok": return "\ucd94\uc11d";
            case "Gaecheonjeol": return "\uac1c\ucc9c\uc808";
            case "Hangeul": return "\ud55c\uae00\ub0a0";
            case "Natal": return "\ud06c\ub9ac\uc2a4\ub9c8\uc2a4\ub0a0";
            case "Ipchun": return "\uc785\ucd98";
            case "Daeboreum": return "\ub300\ubcf4\ub984";
            case "Samjinnal": return "\uc0bc\uc9c4\ub0a0";
            case "Hansik": return "\ud55c\uc2dd";
            case "Dano": return "\ub2e8\uc624";
            case "Yudu": return "\uc720\ub450";
            case "Chilseok": return "\uce60\uc11d";
            case "Baekjung": return "\ubc31\uc911";
            case "Jungyangjeol": return "\uc911\uc591\uc808";
            case "Dongji": return "\ub3d9\uc9c0";
            default: return null;
        }
    }
    /** Kemajuan lintasan Sinterklas 0..1, -1 = tidak melintas.
     *  Wallpaper asli sesekali: siklus 12 menit, melintas 75 dtk.
     *  Simulasi panel siklus 90 dtk melintas 60 dtk supaya
     *  terlihat saat pratinjau. */
    /** Sinterklas hanya malam Natal: faktor malam harus cukup
     *  gelap. Pagi/siang/senja awal tidak tampil, termasuk saat
     *  simulasi panel digeser ke jam pagi (koreksi Wahyu). */
    public static boolean santaVisible(double nightF){
        return !Double.isNaN(nightF)&&nightF>0.45;
    }
    public static double santaProgress(double epochSec,boolean sim){
        if(Double.isNaN(epochSec)||Double.isInfinite(epochSec))return -1;
        double cycle=sim?90.0:720.0, cross=sim?60.0:75.0;
        double ph=((epochSec%cycle)+cycle)%cycle;
        return ph<cross?ph/cross:-1;
    }
    /** Bentang kereta Sinterklas + rusa sebagai fraksi lebar
     *  layar (v3.8.5 diperkecil atas koreksi Wahyu: jangan
     *  gede-gede; dulu ~31%, sekarang ~22%). */
    public static double santaSpanFrac(){ return 0.222; }
    /** Tupai Chuseok keluar interval 3 JAM (koreksi Wahyu
     *  v3.8.5): tampil 10 menit di awal tiap siklus 3 jam,
     *  memudar masuk/keluar 20 dtk. Simulasi panel selalu
     *  tampil supaya terlihat. 0 = tidak keluar. */
    public static double squirrelFade(double epochSec,boolean sim){
        if(Double.isNaN(epochSec)||Double.isInfinite(epochSec))return 0;
        if(sim)return 1.0;
        double cycle=10800.0, show=600.0, fade=20.0;
        double ph=((epochSec%cycle)+cycle)%cycle;
        if(ph>=show)return 0;
        if(ph<fade)return ph/fade;
        if(ph>show-fade)return (show-ph)/fade;
        return 1.0;
    }
    /** Posisi jalan tupai di ranting: -1..1 bolak-balik pelan
     *  (periode 48 dtk), tupai tetap DI ranting, bukan terbang.
     *  Arah hadap mengikuti turunan geraknya. */
    public static double squirrelWalk(double epochSec,double offset){
        if(Double.isNaN(epochSec)||Double.isInfinite(epochSec))return 0;
        if(!Double.isFinite(offset))offset=0;
        return Math.sin(epochSec*Math.PI*2.0/48.0+offset);
    }
    /** Buah ek jatuh ke bawah (v3.8.5): tiap siklus 14 dtk,
     *  buah ek lepas dari ranting lalu jatuh LURUS ke bawah
     *  dipercepat gravitasi (fraksi jarak = kuadrat waktu),
     *  bukan terbang menyamping. -1 = tidak sedang jatuh. */
    public static double acornFall(double epochSec){
        if(Double.isNaN(epochSec)||Double.isInfinite(epochSec))return -1;
        double cycle=14.0, fall=1.7;
        double ph=((epochSec%cycle)+cycle)%cycle;
        if(ph>=fall)return -1;
        double t=ph/fall;
        return t*t; // gravitasi: makin ke bawah makin cepat
    }

    /** Menit hari -> HH:MM, -1 = strip. */
    public static String minuteLabel(int minuteOfDay){
        if(minuteOfDay<0||minuteOfDay>=1440)return "-";
        int h=minuteOfDay/60, m=minuteOfDay%60;
        return (h<10?"0":"")+h+":"+(m<10?"0":"")+m;
    }

    // ===== v3.9.1 audit memori aset maksimal (murni, teruji) =====
    /** Lebar decode aset full-screen dari lebar surface:
     *  clamp 360..1600 (foldable lebar tidak memaksa 2160). */
    public static int decodeNeedW(int targetW){
        if(targetW<=0)return 1080;
        return Math.max(360,Math.min(1600,targetW));
    }
    /** Cap byte staging prewarm: ~2 bitmap full-screen layar
     *  ini, clamp 24..40 MiB (audit v4.0.37, dulu 40..72). */
    public static long stagingCapBytes(int targetW){
        int w=decodeNeedW(targetW);
        long screen=(long)w*Math.round(w*4800.0/2160.0)*4L;
        return Math.max(24L*1024*1024,
            Math.min(40L*1024*1024,screen*2L));
    }
    /** Lebar decode sprite dari lebar tampil maksimumnya
     *  (fraksi lebar layar + ruang tajam), bukan selebar
     *  branch untuk semua sprite. */
    public static int spriteNeedW(String path,int targetW){
        double frac=0.30;
        if(path!=null){
            if(path.contains("branch"))frac=0.92;
            else if(path.contains("tree-"))frac=0.50;
            else if(path.contains("magpie-fly"))frac=0.20;
            else if(path.contains("magpie"))frac=0.24;
            else if(path.contains("gull"))frac=0.10;
            else if(path.contains("sailboat"))frac=0.20;
            else if(path.contains("santa"))frac=0.42;
            else if(path.contains("cherry"))frac=0.08;
        }
        int w=decodeNeedW(targetW);
        return Math.max(96,Math.min(1600,(int)Math.round(w*frac)));
    }
    /** Kunci bucket decode: lebar + tinggi surface, supaya
     *  split-screen/foldable se-lebar beda aspek ikut invalidasi. */
    public static int decodeBucket(int targetW,int targetH){
        return decodeNeedW(targetW)/180*100
            +Math.max(0,targetH)/320;
    }

    // ===== v3.9.2 pesawat & magpie smooth (murni, teruji) =====
    /** Smoothstep 0..1: turunan nol di kedua ujung, untuk
     *  crossfade/lerp tanpa sentakan awal-akhir. */
    public static double smooth01(double u){
        if(Double.isNaN(u)||u<=0)return 0;
        if(u>=1)return 1;
        return u*u*(3-2*u);
    }
    /** Progres lintasan pesawat 0..1, -1 = jeda antar lintasan.
     *  Jangkar siklus JAM DINDING stabil (live 150 dtk, tampil
     *  35 dtk pertama; simulasi 42 dtk selalu tampil), BUKAN
     *  waktu refresh data radar: dulu fase terikat flightAt,
     *  jadi tiap data diperbarui pesawat teleport ke awal
     *  lintasan dan terlihat patah-patah. */
    public static double planePassProgress(long nowMs,boolean sim){
        if(sim)return Math.floorMod(nowMs,42000L)/42000.0;
        double phase=Math.floorMod(nowMs,150000L)/1000.0;
        return phase>35.0?-1:phase/35.0;
    }
    /** Id siklus lintasan pesawat: data live (heading/altitude/
     *  callsign) di-snapshot sekali per id ini lalu dikunci
     *  selama lintasan, tidak berubah di tengah jalan. */
    public static long planePassId(long nowMs,boolean sim){
        return Math.floorDiv(nowMs,sim?42000L:150000L);
    }
    /** Fase kepakan magpie kontinu 0..12 (12 frame sprite per
     *  840 ms): bagian pecahan dipakai crossfade antar frame,
     *  dulu frame berganti diskret tiap 70 ms tanpa interpolasi
     *  sehingga kepakan terlihat patah-patah. */
    public static double magpieFlapPhase(long nowMs){
        return Math.floorMod(nowMs,840L)/70.0;
    }
    /** Angkatan hop magpie sin^2: kecepatan nol di awal dan
     *  akhir lompatan (sin biasa kecepatannya justru maksimum
     *  di ujung, terasa menyentak). */
    /** Posisi jatuh presipitasi 0..span dari waktu epoch.
     *  v3.9.3: dulu renderer menghitung nowMs*0.085f dalam
     *  float32; epoch ms ~1,8e12 membuat hasil ~1,5e11 dengan
     *  ulp 16384, jadi posisi hujan/salju MEMBEKU puluhan
     *  detik lalu meloncat (simulasi Salju/Hujan/Badai terasa
     *  tidak keluar). Double + floorMod menjaga gerak halus
     *  antarframe selamanya. */
    public static float fallPos(long nowMs,double speedPxPerMs,
            double span,double offset){
        if(!(span>0)||!Double.isFinite(span)
                ||!Double.isFinite(speedPxPerMs)
                ||!Double.isFinite(offset))return 0f;
        double v=(offset+nowMs*speedPxPerMs)%span;
        if(v<0)v+=span;
        return (float)v;
    }
    public static double hopLift(double u){
        if(Double.isNaN(u)||u<=0||u>=1)return 0;
        double s=Math.sin(Math.PI*u);
        return s*s;
    }
    // ===== v4.0.20 ranting + magpie hidup ikut angin =====
    // Dulu ayunan maks ~0,32 derajat dan dikali windEast
    // mentah: angin dari utara/selatan (windEast ~0) membuat
    // ranting+magpie membeku total. Sekarang intensitas dari
    // kecepatan+gust+badai, arah hanya memodulasi tanda dan
    // kekuatan (tidak pernah menolkan gerak), amplitudo
    // tenang ~0,6 derajat sampai badai ~2,3 derajat.
    public static double branchWindIntensity(double windKmh,
            double gustKmh,double stormF){
        double v=Double.isNaN(windKmh)?0:Math.max(0,windKmh);
        double g=Double.isNaN(gustKmh)?0:Math.max(0,gustKmh);
        double st=Double.isNaN(stormF)?0
            :Math.max(0,Math.min(1,stormF));
        double eff=v+g*0.45+st*18.0;
        return Math.max(0,Math.min(1,Math.sqrt(eff/42.0)));
    }
    /** Sudut ayun ranting (derajat, + = ujung turun searah
     *  angin ke timur). Satu pivot yang sama dipakai sprite
     *  ranting, daun, dan anchor magpie di renderer. */
    public static double branchSwayDeg420(long nowMs,
            double windKmh,double gustKmh,double windEast,
            double stormF){
        double inten=branchWindIntensity(windKmh,gustKmh,stormF);
        double amp=0.10+0.48*Math.pow(inten,1.3); // v4.0.39 Wahyu: ranting masih goyang, amplitudo dipotong separuh lagi
        double east=Double.isNaN(windEast)?0
            :Math.max(-1,Math.min(1,windEast));
        double dir=(east<0?-1:1)*(0.45+0.55*Math.abs(east));
        double t=nowMs/1000.0;
        // v4.0.25 koreksi Wahyu: goyang ranting simulasi
        // kecepatan aneh/terlalu cepat. Periode utama
        // diperlambat (11 dtk tenang -> 6,5 dtk badai),
        // komponen frekuensi tinggi 2,17 rad/dtk yang
        // membuat ujung ranting bergetar kasar dibuang,
        // tinggal dua gelombang lambat yang menyatu halus.
        double period=17.0-5.0*inten; // v4.0.39 lebih lambat: 17 dtk tenang -> 12 dtk badai
        double osc=Math.sin(t/period*Math.PI*2)
            +0.20*Math.sin(t*0.41+1.7)
            +0.04*Math.sin(t*0.93+4.1)*(0.4+0.6*inten);
        double sway=amp*dir*osc/1.35;
        return Math.max(-0.75,Math.min(0.75,sway)); // v4.0.39
    }
    /** Flutter daun -1..1 per daun (seed beda fase): tenang
     *  bergetar tipis, angin kencang/badai bergetar nyata. */
    public static double leafFlutter420(long nowMs,double seed,
            double windKmh,double gustKmh,double stormF){
        double inten=branchWindIntensity(windKmh,gustKmh,stormF);
        if(!Double.isFinite(seed))seed=0;
        double t=nowMs/1000.0;
        // v4.0.25 flutter daun ikut diperlambat halus
        double f=0.62*Math.sin(t*(1.1+1.7*inten)+seed*2.39)
            +0.38*Math.sin(t*(2.4+2.8*inten)+seed*5.71);
        return f*(0.22+0.78*inten);
    }
    /** Bob magpie hinggap (fraksi tinggi layar): napas +
     *  goyangan gust, membesar ikut angin, tidak lepas. */
    public static double magpieBob420(long nowMs,
            double windKmh,double gustKmh,double stormF){
        double inten=branchWindIntensity(windKmh,gustKmh,stormF);
        double t=nowMs/1000.0;
        return Math.sin(t*1.4)*(0.0011+0.0016*inten)
            +Math.sin(t*0.41+1.7)*0.0022*inten;
    }
    /** Rotasi ekor/kepala magpie hinggap (derajat): flick
     *  ekor cepat kecil + menoleh pelan, ikut angin. */
    public static double magpieTailDeg420(long nowMs,
            double windKmh,double gustKmh,double stormF){
        double inten=branchWindIntensity(windKmh,gustKmh,stormF);
        double t=nowMs/1000.0;
        return Math.sin(t*3.4)*(1.1+2.2*inten)
            +Math.sin(t*0.86)*(1.0+0.8*inten)
            +Math.sin(t*2.17+4.1)*1.4*inten;
    }
    // ===== v4.0.32 gerakan magpie lama disempurnakan =====
    // Sprite/desain lama tidak diganti. Yang diperbaiki hanya
    // koreografinya: hinggap tidak lagi berayun sinus terus,
    // melainkan napas + menoleh/flick sesekali + hop berpindah
    // titik dengan ancang-ancang, putar badan, squash saat
    // mendarat; lepas landas melengkung dengan pitch mengikuti
    // arah gerak; pulang meluncur, flare, lalu settle di dahan.
    private static double magpiePulse432(double t,double a,
            double b,double c,double d){
        if(t<=a||t>=d)return 0;
        if(t<b)return smooth01((t-a)/Math.max(1e-9,b-a));
        if(t<=c)return 1;
        return 1-smooth01((t-c)/Math.max(1e-9,d-c));
    }
    /** Pose hinggap magpie lama.
     *  out={dx fraksi lebar, dy fraksi tinggi, rotasi derajat,
     *  scaleX, scaleY, arah hadap (+1 kanan/-1 kiri)}.
     *  secondsToTakeoff/secondsSinceLanding negatif = tidak
     *  sedang ancang-ancang lepas landas/settle mendarat. */
    public static void magpiePerchPose432(long nowMs,
            double secondsToTakeoff,double secondsSinceLanding,
            double windKmh,double gustKmh,double stormF,
            float[] out){
        if(out==null||out.length<6)return;
        double inten=branchWindIntensity(windKmh,gustKmh,stormF);
        double t=nowMs/1000.0;
        double cyc=Math.floorMod(nowMs,97000L)/1000.0;
        double dx=0,dy=Math.sin(t*1.75)*(0.00045+0.00055*inten)
            +Math.sin(t*0.41+1.7)*0.0011*inten;
        double rot=Math.sin(t*0.83)*(0.35+0.55*inten);
        double scaleX=1,scaleY=1+0.012*Math.sin(t*1.75-0.5);
        double dir=1;
        // Hop berpindah titik di dahan yang sama. Jadwal tidak
        // beraturan; arah hadap mengikuti arah hop berikutnya.
        double[][] hops={
            {12.0,0.000,0.010,1},{29.5,0.010,-0.006,-1},
            {47.0,-0.006,0.008,1},{66.0,0.008,-0.002,-1},
            {84.0,-0.002,0.000,1}};
        dx=hops[hops.length-1][2];
        for(int i=0;i<hops.length;i++){
            double start=hops[i][0],from=hops[i][1],to=hops[i][2];
            double hopDir=hops[i][3];
            double prevDir=i==0?1:hops[i-1][3];
            if(cyc<start){dx=from;dir=prevDir;break;}
            if(cyc<start+0.78){
                double lt=cyc-start;
                dir=prevDir;
                if(lt<0.20){ // ancang-ancang: jongkok + mundur
                    double u=smooth01(lt/0.20);
                    dx=from-hopDir*0.0022*u;
                    dy+=0.0028*u; scaleY-=0.075*u;
                    rot-=hopDir*3.2*u;
                }else if(lt<0.58){ // melayang ke titik baru
                    double u=(lt-0.20)/0.38;
                    double coil=from-hopDir*0.0022;
                    dx=coil+(to-coil)*smooth01(u);
                    dy+=0.0028*(1-u)-0.0085*Math.sin(Math.PI*u);
                    scaleY+=-0.075*(1-u)
                        +0.035*Math.sin(Math.PI*u);
                    rot-=hopDir*(3.2*(1-u)
                        +5.5*Math.sin(Math.PI*u)-1.5*u);
                    if(prevDir!=hopDir){
                        // putar badan di udara, bukan flip seketika
                        scaleX=Math.max(0.16,
                            Math.abs(Math.cos(Math.PI*u)));
                        if(u>=0.5)dir=hopDir;
                    }else dir=hopDir;
                }else{ // mendarat: squash lalu pulih
                    double u=(lt-0.58)/0.20;
                    double sq=Math.sin(Math.PI*Math.min(1,u));
                    dx=to; dir=hopDir;
                    dy+=0.0024*sq; scaleY-=0.065*sq;
                    rot+=hopDir*2.0*sq;
                }
                break;
            }
            dx=to; dir=hopDir;
        }
        // Menoleh, flick ekor, dan mematuk bulu sesekali saja;
        // di luar jendela ini badan tenang bernapas.
        double look=magpiePulse432(cyc,20.2,20.7,22.4,23.0)
            -magpiePulse432(cyc,54.0,54.5,56.0,56.6)
            +0.8*magpiePulse432(cyc,76.2,76.7,78.5,79.1);
        rot-=dir*3.0*look;
        double[] flicks={5.2,38.4,58.7,92.1};
        for(double f:flicks){
            double e=magpiePulse432(cyc,f,f+0.10,f+0.42,f+0.62);
            if(e>0)rot+=dir*e*2.6*Math.sin((cyc-f)*22.0);
        }
        double preen=magpiePulse432(cyc,40.8,41.2,41.9,42.4);
        rot+=dir*5.0*preen; dy+=0.0018*preen;
        scaleY-=0.018*preen;
        // Settle sesudah mendarat dari terbang: pantulan kecil
        // teredam, bukan berhenti membeku seketika.
        if(secondsSinceLanding>=0&&secondsSinceLanding<1.35){
            double u=secondsSinceLanding;
            double damp=Math.exp(-3.1*u);
            dy+=0.0030*damp*Math.cos(u*10.5);
            scaleY-=0.055*damp*Math.max(0,Math.cos(u*10.5));
            rot+=2.4*damp*Math.sin(u*10.5);
            dx=0; dir=1;
        }
        // Ancang-ancang lepas landas: jongkok, condong, dan
        // berputar menghadap kanan bila sedang menghadap kiri.
        if(secondsToTakeoff>=0&&secondsToTakeoff<=0.55){
            double u=smooth01(1-secondsToTakeoff/0.55);
            dx=dx*(1-u)-0.0025*u;
            dy=dy*(1-u)+0.0035*u;
            scaleY=scaleY*(1-u)+0.925*u;
            rot=rot*(1-u)-4.0*u;
            if(dir<0){
                scaleX=Math.max(0.16,Math.abs(Math.cos(Math.PI*u)));
                if(u>=0.5)dir=1;
            }else dir=1;
        }
        out[0]=(float)dx; out[1]=(float)dy; out[2]=(float)rot;
        out[3]=(float)Math.max(0.161,Math.min(1,scaleX));
        out[4]=(float)Math.max(0.90,Math.min(1.05,scaleY));
        out[5]=(float)dir;
    }
    private static double magpieRate432(double u,boolean landing){
        double[][] knots=landing
            ?new double[][]{{0,1.05},{0.35,0.45},{0.68,1.00},
                {0.92,2.15},{1,1.40}}
            :new double[][]{{0,2.35},{0.18,1.75},{0.55,1.25},
                {0.78,0.55},{1,1.15}};
        if(u<=0)return knots[0][1];
        for(int i=1;i<knots.length;i++){
            if(u<=knots[i][0]){
                double f=(u-knots[i-1][0])
                    /(knots[i][0]-knots[i-1][0]);
                double s=0.5-0.5*Math.cos(Math.PI*f);
                return knots[i-1][1]
                    +(knots[i][1]-knots[i-1][1])*s;
            }
        }
        return knots[knots.length-1][1];
    }
    /** Total siklus kepakan sejak awal terbang (6 detik):
     *  lepas landas mengepak kuat lalu meluncur; pulang
     *  meluncur lalu mengepak kuat saat flare. Angin kencang
     *  menaikkan tempo sedikit. */
    public static double magpieFlapCycles432(double elapsedSec,
            boolean landing,double windKmh,double gustKmh,
            double stormF){
        if(Double.isNaN(elapsedSec)||elapsedSec<=0)return 0;
        double e=Math.min(6.0,elapsedSec);
        double inten=branchWindIntensity(windKmh,gustKmh,stormF);
        int steps=36; double sum=0;
        for(int i=0;i<steps;i++){
            double sec=e*(i+0.5)/steps;
            sum+=magpieRate432(sec/6.0,landing);
        }
        return sum*(e/steps)*(1+0.15*inten);
    }
    /** Pose terbang magpie lama di lintasan Bezier.
     *  out={x fraksi lebar, y fraksi tinggi, pitch derajat,
     *  ukuran fraksi lebar, fase kepakan 0..12}. */
    public static void magpieFlightPose432(double u,
            boolean landing,double windEast,
            double windKmh,double gustKmh,double stormF,
            float[] out){
        if(out==null||out.length<5)return;
        double uu=Double.isNaN(u)?0:Math.max(0,Math.min(1,u));
        double east=Double.isNaN(windEast)?0
            :Math.max(-1,Math.min(1,windEast));
        double inten=branchWindIntensity(windKmh,gustKmh,stormF);
        double exitX=0.600+0.025*east;
        double[][] p=landing
            ?new double[][]{{exitX,-0.160},{0.520,-0.060},
                {0.340,0.075},{0.252,0.0895}}
            :new double[][]{{0.252,0.0895},{0.285,0.055},
                {0.430,-0.035},{exitX,-0.160}};
        // Lepas landas makin cepat; pulang makin pelan.
        double s=landing?1-Math.pow(1-uu,1.55)
            :0.18*uu+0.82*uu*uu;
        double a=1-s;
        double x=a*a*a*p[0][0]+3*a*a*s*p[1][0]
            +3*a*s*s*p[2][0]+s*s*s*p[3][0];
        double y=a*a*a*p[0][1]+3*a*a*s*p[1][1]
            +3*a*s*s*p[2][1]+s*s*s*p[3][1];
        double dx=3*a*a*(p[1][0]-p[0][0])
            +6*a*s*(p[2][0]-p[1][0])+3*s*s*(p[3][0]-p[2][0]);
        double dy=3*a*a*(p[1][1]-p[0][1])
            +6*a*s*(p[2][1]-p[1][1])+3*s*s*(p[3][1]-p[2][1]);
        double envelope=Math.sin(Math.PI*uu);
        x+=east*0.016*envelope*(landing?-0.7:1);
        y+=inten*0.0035*envelope
            *Math.sin(uu*14.5+(landing?2.1:0.4));
        double pitch;
        if(landing){
            pitch=-Math.toDegrees(Math.atan2(dy*2.17,-dx));
            pitch=Math.max(-18,Math.min(16,pitch));
            // Flare: hidung naik + rem udara sebelum kaki
            // menyentuh dahan, lalu pitch kembali netral.
            double flare=smooth01((uu-0.76)/0.14)
                *(1-0.75*smooth01((uu-0.96)/0.04));
            pitch=pitch*(1-flare)+13.0*flare;
        }else{
            pitch=Math.toDegrees(Math.atan2(dy*2.17,dx));
            pitch=Math.max(-28,Math.min(8,pitch));
        }
        double scale=landing
            ?0.042-0.006*smooth01((uu-0.72)/0.28)
            :0.036+0.006*smooth01(uu/0.35);
        double cycles=magpieFlapCycles432(uu*6.0,landing,
            windKmh,gustKmh,stormF);
        out[0]=(float)x; out[1]=(float)y; out[2]=(float)pitch;
        out[3]=(float)scale;
        out[4]=(float)((cycles*12.0)%12.0);
    }
    /** Offset anchor magpie dari rotasi pivot ranting yang
     *  sama persis: out={dx,dy} piksel untuk titik relatif
     *  pivot (relX,relY). Magpie menempel, tidak melayang. */
    public static void branchAnchorOffset420(double swayDeg,
            double relX,double relY,float[] out){
        if(out==null||out.length<2)return;
        if(!Double.isFinite(relX))relX=0;
        if(!Double.isFinite(relY))relY=0;
        double th=Math.toRadians(
            Double.isFinite(swayDeg)?swayDeg:0);
        double cos=Math.cos(th),sin=Math.sin(th);
        out[0]=(float)(relX*cos-relY*sin-relX);
        out[1]=(float)(relX*sin+relY*cos-relY);
    }
    /** Angin simulasi chip cuaca (km/jam): chip otoritatif,
     *  badai/hujan deras harus terasa di ranting+awan. */
    public static double simWindKmhForCode420(int code){
        if(code>=95)return 48;
        if(code==65||code==67||code==82)return 34;
        if(code==85||code==86)return 17;
        if(code>=80)return 27;
        if(code>=61)return 21;
        if(code>=71)return 17;
        if(code>=51)return 15;
        if(code==45||code==48)return 6;
        if(code==3)return 13;
        if(code==2)return 10;
        if(code==1)return 8;
        return 6;
    }
    // ===== v3.9.4 fenologi daun per bulan (permintaan Wahyu) =====
    // Daun hidup mengikuti tanggal scene Korea, bukan lompat
    // 4 musim: akhir dingin kuncup kecil -> mekar -> kelopak
    // gugur (makin deras kena hujan) -> daun muda -> hijau pekat
    // puncak panas -> warna gugur sedikit demi sedikit -> daun
    // berguguran -> gundul. Semua kontinu per hari-dalam-tahun.
    private static double smooth01d(double x){
        x=Math.max(0,Math.min(1,x)); return x*x*(3-2*x); }
    /** Jendela halus: naik a->b, penuh b->c, turun c->d. */
    private static float phenoWin(double doy,double a,double b,
                                  double c,double d){
        if(doy<=a||doy>=d)return 0f;
        if(doy<b)return (float)smooth01d((doy-a)/(b-a));
        if(doy<=c)return 1f;
        return (float)smooth01d((d-doy)/(d-c));
    }
    /** Indeks: 0 kuncup, 1 mekar, 2 kelopak gugur, 3 daun muda,
     *  4 hijau pekat, 5 puncak panas, 6 warna gugur,
     *  7 daun berguguran, 8 gundul. Nilai 0..1 kontinu. */
    public static float[] phenology(double dayOfYear){
        if(!Double.isFinite(dayOfYear))dayOfYear=15;
        double d=((dayOfYear-1)%365+365)%365+1;
        float[] f=new float[9];
        f[0]=phenoWin(d,30,48,75,96);          // kuncup Feb-Mar
        f[1]=phenoWin(d,80,95,108,124);        // mekar akhir Mar-Apr
        f[2]=phenoWin(d,98,110,130,148);       // kelopak gugur Apr-Mei
        f[3]=phenoWin(d,112,132,150,174);      // daun muda Mei-Jun
        // v3.9.5 jendela digeser: dulu pertengahan September
        // masih 86% sprite panas sehingga nyaris sama dengan
        // puncak Jul/Agu (koreksi Wahyu). Sekarang hijau pekat
        // surut akhir Agu, warna gugur mulai akhir Agu, jadi
        // September jelas masa peralihan menguning-menipis.
        f[4]=phenoWin(d,155,182,240,272);      // hijau pekat Jun-Agu
        f[5]=phenoWin(d,186,202,234,252);      // puncak panas Jul-Agu
        // v3.9.7 koreksi Wahyu: akhir Oktober sampai
        // pertengahan November itu PUNCAK musim gugur, sedang
        // cantik-cantiknya -- bukan daun jarang yang sudah
        // berguguran. Warna gugur penuh pertengahan Okt dan
        // bertahan sampai pertengahan Nov; guguran deras baru
        // sesudah pertengahan Nov, gundul menyusul Desember.
        f[6]=phenoWin(d,244,288,320,340);      // warna gugur, penuh pertengahan Okt-pertengahan Nov
        f[7]=phenoWin(d,312,330,344,358);      // berguguran sesudah pertengahan Nov
        double bare=d>=338?smooth01d((d-338)/20.0)
            :d<=96?1.0-smooth01d((d-52)/44.0):0.0;
        f[8]=(float)Math.max(0,Math.min(1,bare));
        return f;
    }
    /** Bobot sprite musim [dingin,semi,panas,gugur] ternormalisasi
     *  dari fenologi, untuk crossfade antar sprite (transisi
     *  antar musim tidak lagi berganti mendadak di batas bulan). */
    public static float[] phenologyWeights(float[] f){
        float[] w=new float[4];
        if(f==null||f.length<9){ w[0]=1f; return w; }
        // NaN/Infinity di fenologi tidak meracuni bobot
        float[] g=new float[9];
        for(int i=0;i<9;i++)g[i]=Float.isFinite(f[i])
            ?Math.max(0f,Math.min(1f,f[i])):0f;
        w[0]=g[8]+0.55f*g[0];
        w[1]=g[1]+0.65f*g[2]; // kuncup di ranting gundul, bukan mekar pucat
        w[2]=g[3]+g[4]+0.30f*g[5];
        w[3]=g[6]+0.55f*g[7];
        float sum=w[0]+w[1]+w[2]+w[3];
        if(sum<=0.001f){ w[0]=1f; return w; }
        for(int i=0;i<4;i++)w[i]/=sum;
        return w;
    }
    /** Hari-dalam-tahun tengah bulan (slider bulan panel). */
    public static int monthMidDoy(int month){
        int[] mid={15,46,74,105,135,166,196,227,258,288,319,349};
        return mid[Math.max(1,Math.min(12,month))-1];
    }
    /** Tanggal wakil chip musim lama, supaya chip Semi/Panas/
     *  Gugur/Dingin tetap masuk akal di timeline per bulan. */
    public static int seasonDoy(String season){
        if("spring".equals(season))return 98;   // 8 Apr mekar
        if("summer".equals(season))return 209;  // 28 Jul puncak
        if("autumn".equals(season))return 301;  // 28 Okt warna gugur
        if("winter".equals(season))return 20;   // 20 Jan gundul
        return -1;
    }
    /** v3.9.5 kerimbunan puncak panas 0..1: penuh Jul-Agu,
     *  nol di Juni (daun masih membesar) dan nol lagi pertengahan
     *  September (daun menipis). Renderer memakai ini untuk
     *  lapisan daun ekstra + tajuk membesar, supaya puncak
     *  panas benar-benar rimbun dan beda dari September. */
    public static float lushFactor(double dayOfYear){
        if(!Double.isFinite(dayOfYear))return 0f;
        double d=((dayOfYear-1)%365+365)%365+1;
        return phenoWin(d,178,200,234,254);
    }
    /** Menguning peralihan gugur 0..1: nol di puncak panas,
     *  terasa pertengahan September, penuh awal Oktober, lalu
     *  surut digantikan warna puncak gugur (v3.9.7). */
    public static float yellowingFactor(double dayOfYear){
        if(!Double.isFinite(dayOfYear))return 0f;
        double d=((dayOfYear-1)%365+365)%365+1;
        return phenoWin(d,242,268,288,306);
    }
    /** v3.9.7 puncak musim gugur 0..1 (koreksi Wahyu): naik
     *  sepanjang Oktober, PENUH akhir Oktober sampai
     *  pertengahan November (sedang cantik-cantiknya: tajuk
     *  rimbun merah-oranye-emas), surut akhir November saat
     *  daun mulai banyak berguguran. Renderer memakai ini
     *  untuk lapisan daun puncak berlapis + tajuk membesar,
     *  sama seperti lushFactor untuk puncak panas. */
    public static float autumnPeakFactor(double dayOfYear){
        if(!Double.isFinite(dayOfYear))return 0f;
        double d=((dayOfYear-1)%365+365)%365+1;
        return phenoWin(d,278,298,319,338);
    }
    /** Skala tajuk/ranting: membesar saat rimbun puncak panas
     *  dan saat puncak gugur, sedikit menyusut saat
     *  menguning-menipis September. */
    public static float canopyScale(double dayOfYear){
        return 1f+0.14f*lushFactor(dayOfYear)
            +0.12f*autumnPeakFactor(dayOfYear)
            -0.04f*yellowingFactor(dayOfYear);
    }
    // ===== v4.0.1 putar perpindahan musim 1 tahun =====
    // Permintaan Wahyu: simulasi perpindahan gugur -> dingin
    // -> kuncup -> semi -> tumbuh yang langsung jalan seperti
    // putar gerak 1 hari. Satu tahun penuh diputar 60 detik
    // (sama seperti 1 hari = 60 detik di putar gerak matahari),
    // tanggal fenologi pecahan maju kontinu ~6,08 hari/detik
    // sehingga crossfade daun/kuncup/mekar terlihat mengalir,
    // bukan lompat antar chip bulan. Mulai dari puncak gugur
    // 28 Okt supaya urutan yang diminta Wahyu langsung terlihat
    // utuh, lalu berputar terus sampai dijeda/direset.
    public static final double YEAR_PLAY_SECONDS=60.0;
    public static final double YEAR_PLAY_START_DOY=301.0; // 28 Okt
    /** Maju tanggal pecahan selama dt detik putar; membungkus
     *  365 -> 1. NaN/di luar rentang mulai lagi dari puncak
     *  gugur; dt<=0/NaN = diam (jeda tidak melompat). */
    public static double advanceYearDoy(double doy,double dtSec){
        if(!Double.isFinite(doy)||doy<1||doy>365)
            doy=YEAR_PLAY_START_DOY;
        if(!Double.isFinite(dtSec)||dtSec<=0)return doy;
        double d=doy+dtSec*(365.0/YEAR_PLAY_SECONDS);
        return ((d-1)%365+365)%365+1;
    }
    private static final int[] MONTH_START_DOY=
        {1,32,60,91,121,152,182,213,244,274,305,335};
    /** Bulan 1-12 dari tanggal pecahan (tahun non-kabisat,
     *  sama seperti monthMidDoy). */
    public static int monthOfDoy(double doy){
        double d=Double.isFinite(doy)
            ?((doy-1)%365+365)%365+1:YEAR_PLAY_START_DOY;
        int m=1;
        for(int i=0;i<12;i++)if(d>=MONTH_START_DOY[i])m=i+1;
        return m;
    }
    /** Tanggal dalam bulan 1-31 dari tanggal pecahan. */
    public static int dayOfMonthOfDoy(double doy){
        double d=Double.isFinite(doy)
            ?((doy-1)%365+365)%365+1:YEAR_PLAY_START_DOY;
        return (int)d-MONTH_START_DOY[monthOfDoy(d)-1]+1;
    }
    /** Kunci musim 4 musim dari tanggal pecahan, untuk palet
     *  langit/binatang scene Korea selama putar tahun. */
    public static String seasonKeyOfDoy(double doy){
        int m=monthOfDoy(doy);
        return m>=3&&m<=5?"spring":m>=6&&m<=8?"summer"
            :m>=9&&m<=11?"autumn":"winter";
    }
    // ===== v4.0.3 azimuth asli matahari/bulan =====
    /** Azimuth (derajat, 0=utara 90=timur 180=selatan
     *  270=barat) -> x layar 0,07..0,93. Belahan utara
     *  layar menghadap selatan: timur kiri, selatan
     *  tengah, barat kanan, jadi titik terbit musim
     *  panas (timur laut, az~62 di Seoul) jauh di kiri
     *  dan musim dingin (tenggara, az~122) lebih ke
     *  tengah; tenggelam kebalikannya. Belahan selatan
     *  layar menghadap utara: timur kanan, barat kiri.
     *  Rentang 270 derajat = lebar busur terbit-
     *  tenggelam terlebar di lintang Korea. */
    public static double azimuthScreenX(double azDeg,double lat){
        if(Double.isNaN(azDeg)||Double.isInfinite(azDeg))azDeg=180;
        if(Double.isNaN(lat)||Double.isInfinite(lat))lat=37.57;
        double theta=((azDeg%360)+360)%360;
        theta=lat>=0?theta-180:(theta>180?theta-360:theta);
        double x=0.5+theta*0.86/270.0;
        return Math.max(0.07,Math.min(0.93,x));
    }
    /** Ketinggian (derajat di atas cakrawala) -> y layar.
     *  Cakrawala y=0,605 (sama pangkal busur lama),
     *  alt 78 = y 0,16 (puncak busur lama). Tengah hari
     *  musim dingin Seoul alt~29 -> y~0,44, jauh lebih
     *  rendah dari musim panas alt~76 -> y~0,17. */
    public static double altitudeScreenY(double altDeg){
        if(Double.isNaN(altDeg)||Double.isInfinite(altDeg))altDeg=0;
        double a=Math.max(-6,Math.min(78,altDeg));
        return 0.605-a/78.0*0.445;
    }
    /** Fade cakram saat terbit/tenggelam: penuh di atas
     *  alt +1,2, hilang di bawah alt -1,2 (cakram
     *  tenggelam di balik lanskap, bukan pop hilang). */
    public static float celestialAltFade(double altDeg){
        if(Double.isNaN(altDeg)||Double.isInfinite(altDeg))return 0f;
        float f=(float)((altDeg+1.2)/2.4);
        f=Math.max(0f,Math.min(1f,f));
        return f*f*(3f-2f*f);
    }
    /** v4.0.17 gerbang cakram matahari (bug krusial
     *  screenshot Wahyu: matahari oranye nongol di langit
     *  malam bertumpuk bulan/tiang). Cakram HANYA bila
     *  matahari benar di atas horizon: hilang total di
     *  alt <= -0,8 (sudah tenggelam), penuh alt >= +1,5.
     *  Karena bulan baru tampil saat matahari alt < -4
     *  (moonNightFade), keduanya mustahil bertumpuk. */
    public static float sunDiscFade(double sunAltDeg){
        if(Double.isNaN(sunAltDeg)||Double.isInfinite(sunAltDeg))
            return 0f;
        float f=(float)((sunAltDeg+0.8)/2.3);
        f=Math.max(0f,Math.min(1f,f));
        return f*f*(3f-2f*f);
    }
    /** Bulan hanya tampil sesudah jeda senja: matahari
     *  harus di bawah alt -4 (mulai) sampai -7 (penuh),
     *  dan bulan sendiri di atas cakrawala. Menjaga
     *  aturan lama matahari/bulan bergantian, tidak
     *  pernah tampil bersama, walau posisi bulan kini
     *  asli (sabit muda senja menunggu senja lewat). */
    public static float moonNightFade(double sunAltDeg,
                                      double moonAltDeg){
        if(Double.isNaN(sunAltDeg)||Double.isInfinite(sunAltDeg)
                ||Double.isNaN(moonAltDeg)
                ||Double.isInfinite(moonAltDeg))return 0f;
        float gap=(float)((-4.0-sunAltDeg)/3.0);
        gap=Math.max(0f,Math.min(1f,gap));
        gap=gap*gap*(3f-2f*gap);
        return gap*celestialAltFade(moonAltDeg);
    }
    // ===== v4.0.19 bulan menyatu langit seperti matahari:
    // moonTint/moonAlpha/glowAlpha murni dari elevasi
    // matahari + tutupan awan, interpolasi smoothstep
    // antar-stop (siang biru-keperakan tipis, senja
    // krem-persik, blue hour/malam krem-perak). Renderer
    // menghaluskannya lagi lerp/dt antar-frame sehingga
    // scrub waktu tidak pernah snap. =====
    private static float moonStop(double sunAltDeg,
            double[] alts,float[] vals){
        if(sunAltDeg>=alts[0])return vals[0];
        for(int i=1;i<alts.length;i++){
            if(sunAltDeg>=alts[i]){
                float u=(float)((alts[i-1]-sunAltDeg)
                    /(alts[i-1]-alts[i]));
                u=u*u*(3f-2f*u); // smoothstep antar-stop
                return vals[i-1]+(vals[i]-vals[i-1])*u;
            }
        }
        return vals[vals.length-1];
    }
    private static final double[] MOON_ALTS=
        {25,10,3,0,-4,-8,-14};
    private static float moonCloud01(double cloud01){
        if(Double.isNaN(cloud01)||Double.isInfinite(cloud01))
            return 0f;
        return (float)Math.max(0,Math.min(1,cloud01));
    }
    /** Transparansi cakram bulan: siang rendah (menyatu
     *  biru langit), senja menengah, malam penuh. Awan
     *  menipiskannya kuat; occlusion lembut digambar
     *  terpisah di depan cakram oleh renderer. */
    public static float moonSkyAlpha(double sunAltDeg,
                                     double cloud01){
        if(Double.isNaN(sunAltDeg)
                ||Double.isInfinite(sunAltDeg))return 0f;
        float a=moonStop(sunAltDeg,MOON_ALTS,new float[]{
            0.15f,0.22f,0.42f,0.58f,0.82f,0.95f,1.0f}); // v4.0.25 bulan siang tipis
        float c=moonCloud01(cloud01);
        return a*(1f-0.78f*(float)Math.pow(c,1.3));
    }
    /** Kekuatan pendaran radial bulan: nyaris nol siang
     *  (tanpa halo tebal), tumbuh senja->malam. Awan
     *  tebal meredamnya, awan sedang menyebarkannya
     *  sedikit (difusi) tanpa cincin kaku. */
    public static float moonSkyGlow(double sunAltDeg,
                                    double cloud01){
        if(Double.isNaN(sunAltDeg)
                ||Double.isInfinite(sunAltDeg))return 0f;
        float g=moonStop(sunAltDeg,MOON_ALTS,new float[]{
            0.02f,0.04f,0.14f,0.26f,0.52f,0.72f,0.85f});
        float c=moonCloud01(cloud01);
        return g*(1f-0.55f*c)+0.10f*g*4f*c*(1f-c);
    }
    /** Warna bulan mengikuti langit: siang biru-keperakan,
     *  golden/senja krem-persik pucat, blue hour krem
     *  hangat, malam krem-perak. ARGB opak; alpha diatur
     *  moonSkyAlpha. */
    public static int moonSkyTint(double sunAltDeg){
        double[] alts={18,2,-5,-12};
        int[] cols={0xFFE6F2FC,0xFFFFDCB2,0xFFF9EAC6,
            0xFFFFF7E0};
        if(Double.isNaN(sunAltDeg)
                ||Double.isInfinite(sunAltDeg))
            return cols[3];
        if(sunAltDeg>=alts[0])return cols[0];
        for(int i=1;i<alts.length;i++){
            if(sunAltDeg>=alts[i]){
                float u=(float)((alts[i-1]-sunAltDeg)
                    /(alts[i-1]-alts[i]));
                u=u*u*(3f-2f*u);
                int a=cols[i-1],b=cols[i],out=0xFF000000;
                for(int sh=16;sh>=0;sh-=8){
                    int ca=(a>>sh)&0xFF,cb=(b>>sh)&0xFF;
                    out|=Math.round(ca+(cb-ca)*u)<<sh;
                }
                return out;
            }
        }
        return cols[cols.length-1];
    }
    /** Jarak sudut asli dua benda langit (derajat) dari
     *  alt/az masing-masing; NaN aman -> 180 (jauh). */
    public static double celestialSeparationDeg(
            double alt1,double az1,double alt2,double az2){
        if(!Double.isFinite(alt1)||!Double.isFinite(az1)
                ||!Double.isFinite(alt2)||!Double.isFinite(az2))
            return 180.0;
        double a1=Math.toRadians(alt1),a2=Math.toRadians(alt2);
        double dz=Math.toRadians(az1-az2);
        double cos=Math.sin(a1)*Math.sin(a2)
            +Math.cos(a1)*Math.cos(a2)*Math.cos(dz);
        cos=Math.max(-1,Math.min(1,cos));
        return Math.toDegrees(Math.acos(cos));
    }
    /** Gerbang anti-bertumpuk v4.0.19: bulan siang/senja
     *  boleh menyatu langit, tetapi TIDAK menumpuk
     *  gradasi matahari. Separasi <=14 derajat bulan
     *  hilang, >=30 derajat penuh; gerbang hanya aktif
     *  saat matahari masih terlihat (alt > -1), sesudah
     *  matahari tenggelam bulan bebas terbit di titik
     *  yang sama (kasus 18:31/19:22 tetap aman karena
     *  sunDiscFade mematikan matahari di alt <= -0,8). */
    public static float moonSkyFade(double sunAltDeg,
            double moonAltDeg,double separationDeg){
        if(Double.isNaN(sunAltDeg)
                ||Double.isInfinite(sunAltDeg))return 0f;
        float sep=Double.isNaN(separationDeg)?1f
            :(float)((separationDeg-14.0)/16.0);
        sep=Math.max(0f,Math.min(1f,sep));
        sep=sep*sep*(3f-2f*sep);
        float sunUp=(float)((sunAltDeg+1.0)/3.0);
        sunUp=Math.max(0f,Math.min(1f,sunUp));
        sunUp=sunUp*sunUp*(3f-2f*sunUp);
        return celestialAltFade(moonAltDeg)
            *(1f-sunUp*(1f-sep));
    }
    /** v4.0.19b LANGIT MENGIKUTI BULAN BERJALAN seperti
     *  matahari: kekuatan gradasi terang langit di sekitar
     *  posisi bulan (halo langit luas mengikuti alt/az
     *  asli). Ikut fase (purnama paling terang), elevasi
     *  matahari (siang nyaris nol, malam penuh), bulan
     *  rendah horizon menyala lembut, awan/kabut meredam. */
    public static float moonSkyLight(double sunAltDeg,
            double cloud01,double illum,double moonAltDeg){
        if(!Double.isFinite(sunAltDeg)||!Double.isFinite(illum)
                ||!Double.isFinite(moonAltDeg))
            return 0f;
        float base=moonStop(sunAltDeg,MOON_ALTS,new float[]{
            0.02f,0.05f,0.16f,0.30f,0.58f,0.82f,1.0f});
        float c=moonCloud01(cloud01);
        float il=(float)Math.max(0,Math.min(1,illum));
        float low=1f+0.35f*(float)Math.max(0,Math.min(1,
            (16.0-moonAltDeg)/16.0)); // rendah = horizon menyala
        return Math.min(1f,base*(0.18f+0.82f*il)*low
            *(1f-0.72f*(float)Math.pow(c,1.2)));
    }
    /** v4.0.19b bintang hati-hati nabrak bulan: faktor
     *  terang bintang dari jaraknya ke pusat bulan dalam
     *  satuan radius bulan. Di dalam cakram+glow dekat
     *  (<=2,2R) bintang hilang, pulih smoothstep sampai
     *  7R, jauh penuh. strength=moonSkyLight: bulan
     *  redup/sabit/siang bintang nyaris tidak diganggu.
     *  Kontinu saat bulan bergerak, tanpa lompat. */
    public static float starMoonDim(double distMoonRadii,
            float strength){
        if(Double.isNaN(distMoonRadii)||Float.isNaN(strength)
                ||strength<=0.01f)return 1f;
        float u=(float)((distMoonRadii-2.2)/4.8);
        u=Math.max(0f,Math.min(1f,u));
        u=u*u*(3f-2f*u);
        float st=Math.max(0f,Math.min(1f,strength));
        return 1f-st*(1f-u);
    }
    /** v3.9.7 goyangan lampion kotak Seollal (derajat, rotasi
     *  di titik gantung): tenang hampir diam, makin berangin
     *  makin terasa, miring mengikuti arah angin (windEast
     *  -1..1). Fase tiap lampion beda supaya tidak serempak
     *  seperti barisan. Periode ~2,6 detik, amplitudo maks
     *  sekitar 6 derajat -- goyang dikit, bukan berayun liar. */
    /** v3.9.7 Gwangbokjeol (15 Agustus): flypast jet tempur
     *  membawa bendera Korea tepat jam 10.00 waktu Seoul.
     *  Wallpaper asli: formasi melintas 10.00-10.02 (progres
     *  0..1), di luar itu -1 (tidak tampil). Simulasi panel
     *  chip Gwangbokjeol menggeser jam pratinjau ke 10.00 dan
     *  flypast berputar siklus 24 detik supaya bisa dilihat
     *  berulang; jam digeser menjauh dari 10.00 = hilang. */
    /** Tahun peringatan Gwangbokjeol dari 1945. */
    public static int gwangbokYears(int year){ return year-1945; }
    /** Pertunjukan drone malam Gwangbokjeol jam 20.00-22.00
     *  waktu Seoul; simulasi panel selalu tampil. */
    public static boolean gwangbokDroneVisible(double sceneHour,
                                               boolean sim){
        if(sim)return true;
        return sceneHour>=20.0&&sceneHour<22.0;
    }
    /** Variasi pertunjukan drone 20.00-22.00: 0 tulisan
     *  dua baris, 1 bendera Korea, 2 Gyeongbokgung,
     *  3 mugunghwa, 4 Namsan. Asli tiap 6 menit berganti
     *  (siklus 30 menit, 4 putaran); simulasi tiap 12 detik. */
    public static int gwangbokDroneVariation(double sceneHour,
                                             boolean sim,long nowMs){
        if(sim)return (int)Math.floorMod(
            Math.floorDiv(nowMs,12000L),5L);
        if(!Double.isFinite(sceneHour)
                ||sceneHour<20.0||sceneHour>=22.0)return -1;
        return (int)((sceneHour-20.0)*10.0)%5;
    }
    /** Cahaya drone muncul bertahap umum: fade masuk 18%
     *  awal segmen, penuh di tengah, fade keluar 18% akhir,
     *  tidak langsung menyala penuh. */
    public static double gwangbokDroneFade(double sceneHour,
                                           boolean sim,long nowMs){
        double phase;
        if(sim)phase=Math.floorMod(nowMs,12000L)/12000.0;
        else{
            if(!Double.isFinite(sceneHour)
                    ||sceneHour<20.0||sceneHour>=22.0)return 0;
            double seg=(sceneHour-20.0)*10.0;
            phase=seg-Math.floor(seg);
        }
        double f=Math.min(phase/0.18,(1.0-phase)/0.18);
        f=Math.max(0,Math.min(1,f));
        return f*f*(3-2*f);
    }
    public static double gwangbokJetProgress(int month,int day,
            double sceneHour,boolean sim,long nowMs){
        if(sim){
            if(!Double.isFinite(sceneHour)
                    ||Math.abs(sceneHour-10.0)>0.12)return -1;
            return Math.floorMod(nowMs,24000L)/24000.0;
        }
        if(month!=8||day!=15||!Double.isFinite(sceneHour))
            return -1;
        double mins=(sceneHour-10.0)*60.0;
        if(mins<0||mins>=2.0)return -1;
        return mins/2.0;
    }
    /** v3.9.8 koreksi Wahyu dari screenshot HP: formasi jet
     *  v3.9.7 kebanyakan (5) dan kegedean (tiap jet ~11,6%
     *  lebar layar, lebih besar dari pesawat komersil 8-9,5%;
     *  bendera 34% lebar mendominasi langit) sampai terlihat
     *  menabrak pesawat komersil yang lewat. Sekarang cukup
     *  3 jet mungil (pemimpin + 2 sayap, panjang badan ~6%
     *  lebar) dan bendera ramping 19% lebar. */
    public static final int GWANGBOK_JET_COUNT=3;
    public static final double GWANGBOK_JET_HALF_LEN_FRAC=0.027;
    public static final double GWANGBOK_BANNER_W_FRAC=0.19;
    /** v3.9.8 pesawat komersil DI-SKIP khusus jendela flypast
     *  Gwangbokjeol supaya tidak nabrak formasi jet: wallpaper
     *  asli 15 Agustus 09.59-10.03 waktu Seoul (penyangga
     *  semenit sebelum/sesudah lintasan 10.00-10.02, pesawat
     *  tidak masuk tepat di tepi jendela), simulasi chip
     *  Gwangbokjeol selama jam pratinjau di sekitar 10.00.
     *  Di luar itu pesawat komersil jalan seperti biasa. */
    public static boolean gwangbokCommercialSkipped(int month,
            int day,double sceneHour,boolean sim){
        if(sim)return Math.abs(sceneHour-10.0)<=0.12;
        if(month!=8||day!=15)return false;
        double mins=(sceneHour-10.0)*60.0;
        return mins>=-1.0&&mins<3.0;
    }
    public static double squareLanternSwayDeg(long nowMs,
            double windFactor,double windEast,int index){
        double wf=clamp(windFactor,0,1,0);
        double we=clamp(windEast,-1,1,0);
        double amp=0.8+4.6*wf;
        double lean=we*wf*3.2;
        return lean+amp*Math.sin(nowMs/415.0+index*1.93)
            +0.35*amp*Math.sin(nowMs/173.0+index*3.7);
    }

    // ===== v3.9.6 presipitasi natural (permintaan Wahyu) =====
    // Dulu salju = lingkaran putih terang bertepi keras, jarang,
    // ukuran bertingkat i%4 -> terbaca kunang-kunang. Hujan =
    // garis seragam satu lapisan. Badai = langit cuma sedikit
    // gelap + kelep periodik persis tiap 5 detik. Sekarang
    // intensitas per kode WMO, hash deterministik per partikel
    // (atribut kontinu, bukan tingkat i%3), rain shaft bergerak,
    // dan kelep guntur tak beraturan.
    /** Hash deterministik 0..1 (splitmix64): atribut partikel
     *  kontinu dan stabil antarframe tanpa Random per frame. */
    public static double hash01(long seed,int i){
        long z=seed+0x9E3779B97F4A7C15L*(i+1L);
        z=(z^(z>>>30))*0xBF58476D1CE4E5B9L;
        z=(z^(z>>>27))*0x94D049BB133111EBL;
        z=z^(z>>>31);
        return (z>>>11)*(1.0/9007199254740992.0);
    }
    /** Intensitas presipitasi 0..1 dari kode WMO: gerimis
     *  ringan < hujan < hujan deras < badai; salju sejenis. */
    public static float precipIntensity(int code){
        switch(code){
            case 51: return 0.32f; case 53: return 0.48f;
            case 55: return 0.62f; case 56: case 57: return 0.48f;
            case 61: return 0.52f; case 63: return 0.74f;
            case 65: return 0.96f; case 66: case 67: return 0.82f;
            case 80: return 0.56f; case 81: return 0.80f;
            case 82: return 1.0f;
            case 71: return 0.48f; case 73: return 0.72f;
            case 75: return 1.0f;  case 77: return 0.52f;
            case 85: return 0.62f; case 86: return 0.92f;
            case 95: return 0.96f; case 96: case 99: return 1.0f;
            default: return 0f;
        }
    }
    /** Seberapa gloomy langit 0..1: badai penuh mendung banget,
     *  hujan deras kuat, hujan sedang, gerimis tipis saja. */
    public static float gloomFactor(int code){
        if(code>=95)return 1f;
        if(code==65||code==67||code==82)return 0.78f;
        if(code==63||code==81)return 0.55f;
        if((code>=61&&code<=67)||(code>=80&&code<=82))return 0.40f;
        if(code>=51&&code<=57)return 0.20f;
        if((code>=71&&code<=77)||code==85||code==86)return 0.34f;
        if(code==3)return 0.30f;
        return 0f;
    }
    /** Rain shaft: pita hujan lebih rapat/terang yang menyapu
     *  layar mengikuti angin, 0.45..1. Hujan asli tidak rata
     *  seperti tirai; ada gelombang deras-ringannya. */
    public static double rainShaft(double xFrac,long nowMs,
                                   double windEast){
        if(!Double.isFinite(xFrac))xFrac=0;
        if(!Double.isFinite(windEast))windEast=0;
        windEast=Math.max(-1,Math.min(1,windEast));
        double t=nowMs/1000.0;
        double ph=xFrac*5.2-t*(0.10+0.16*Math.abs(windEast))
            *(windEast<0?-1:1);
        double v=0.72+0.20*Math.sin(ph*6.28318)
                 +0.08*Math.sin(ph*15.7+1.9);
        return Math.max(0.45,Math.min(1.0,v));
    }
    // Kelep guntur tak beraturan. v4.0.0 Bagian F.2 cooldown
    // pengaman mata: slot 19 dtk, kilat mulai 2-5 dtk di dalam
    // slot dan 38% slot kosong, jadi jeda antar kilat selalu
    // >= ~15 dtk (acak belasan-puluhan detik), bukan lagi
    // slot 6,5 dtk v3.9.6 yang bisa berkilat terlalu sering.
    // Alpha puncak dibatasi 38% di renderer.
    private static long lightningSlot(long nowMs){
        return Math.floorDiv(nowMs,19000L); }
    /** Amplop kelep 0..1 saat ini (sheet lightning difus). */
    public static double lightningFlash(long nowMs){
        long slot=lightningSlot(nowMs);
        if(hash01(slot,91)<0.38)return 0; // slot kosong
        double start=2000.0+hash01(slot,92)*3000.0;
        double t=Math.floorMod(nowMs,19000L)-start;
        if(t<0||t>1100)return 0;
        double amp=0.55+0.45*hash01(slot,93);
        double env=pulse(t,0,110);
        if(hash01(slot,94)>0.30)env+=0.55*pulse(t,190,170);
        if(hash01(slot,95)>0.52)env+=0.82*pulse(t,450,280);
        return Math.min(1.0,amp*env);
    }
    private static double pulse(double t,double at,double decay){
        double u=t-at; if(u<0)return 0;
        double attack=Math.min(1.0,u/28.0); // naik cepat ~28 ms
        return attack*Math.exp(-u/decay);
    }
    // ===== v3.9.9 Modul 5: salju interaktif intensitas+akumulasi =====
    // Intensitas jatuh mengikuti kode WMO (71 ringan .. 75/86
    // deras); lapisan yang MENUMPUK di atap/teras/jalur adalah
    // state kontinu 0..1: menebal selama salju turun di suhu
    // beku, bertahan sesudah salju berhenti selama masih dingin,
    // mencair bertahap saat suhu naik / hujan. Bukan saklar
    // on-off mengikuti kode cuaca sesaat.
    /** Target ketebalan tumpukan salju 0..1 dari kode+suhu. */
    public static float snowAccumTarget(int code,double tempC){
        float inten=precipIntensity(code);
        boolean snow=(code>=71&&code<=77)||code==85||code==86;
        if(!snow)return 0f;
        if(!Double.isFinite(tempC))tempC=0;
        double cold=tempC<=-1?1.0:tempC>=3?0.12
            :1.0-(tempC+1.0)/4.0*0.88;
        return (float)Math.max(0,Math.min(1,inten*cold));
    }
    /** Langkah akumulasi/pencairan eksponensial. dtSec boleh
     *  besar (layar mati berjam-jam saat salju turun: bangun
     *  sudah menumpuk), dibatasi 6 jam. Menumpuk: konstanta
     *  waktu ~16 dtk salju deras, ~40 dtk salju ringan (terasa
     *  menebal saat ditonton di pratinjau simulasi). Mencair:
     *  jauh lebih lambat, makin cepat saat hangat/hujan. */
    public static float snowAccumStep(float cur,float target,
            double dtSec,double tempC,int code){
        if(!Float.isFinite(cur))cur=0f;
        cur=Math.max(0f,Math.min(1f,cur));
        if(!Float.isFinite(target))target=cur;
        target=Math.max(0f,Math.min(1f,target));
        if(!Double.isFinite(tempC))tempC=0;
        double dt=Double.isFinite(dtSec)
            ?Math.max(0,Math.min(21600,dtSec)):0;
        if(dt<=0)return cur;
        double tau;
        if(target>cur){
            float inten=Math.max(0.15f,precipIntensity(code));
            tau=16.0/inten;
        }else{
            boolean rain=(code>=51&&code<=67)
                ||(code>=80&&code<=82)||code>=95;
            tau=rain?420.0:tempC>2?1800.0/(1.0+tempC*0.35)
                :tempC>0?3600.0:86400.0; // beku: hampir tidak mencair
        }
        double k=1.0-Math.exp(-dt/tau);
        double v=cur+(target-cur)*k;
        return (float)Math.max(0,Math.min(1,v));
    }
    /** v3.9.9 Harvest Moon Chuseok: bulan 1,22x lebih besar
     *  keemasan; hari lain skala normal. */
    public static double harvestMoonScale(String holiday){
        return "Chuseok".equals(holiday)?1.22:1.0;
    }
    /** v3.9.9 bangpaeyeon Seollal: layang-layang perisai
     *  melayang siang 09-17 saat tidak basah/badai. */
    public static boolean bangpaeyeonVisible(double hour,int code){
        if(!Double.isFinite(hour)||hour<9||hour>=17)return false;
        return !(code>=51&&code<=67||code>=71&&code<=77
            ||code>=80&&code<=82||code>=95);
    }
    /** v4.0.25 balon Hari Anak sore: memudar masuk
     *  15.00-15.40, penuh sampai 18.20, memudar keluar
     *  sampai 19.00; hujan/salju/badai menahan balon.
     *  Mengembalikan faktor tampil 0..1 (halus, anti-pop). */
    public static double childrensDayBalloonFade(double hour,int code){
        if(!Double.isFinite(hour)||hour<15.0||hour>=19.0)return 0;
        if(code>=51&&code<=67||code>=71&&code<=77
                ||code>=80&&code<=82||code>=95)return 0;
        double in=Math.min(1,(hour-15.0)/0.67);
        double out=Math.min(1,(19.0-hour)/0.67);
        double f=Math.min(in,out);
        return f*f*(3-2*f);
    }

    // ===== v4.0.0 Suplemen Bagian D/E/F: prioritas cuaca,
    // smoothing anti-loncat, pengaman performa =====
    // Hwangsa Baram (debu kuning) dirujuk suplemen dari dokumen
    // sebelumnya tapi belum pernah ada di kode; ditambahkan di
    // sini berbasis PM10/PM2.5/AQI live Open-Meteo Air Quality.
    /** Batas keras partikel (Bagian F) demi 30 FPS stabil. */
    public static final int MAX_RAIN_LINES=95;
    public static final int MAX_DUST_POINTS=60;
    public static final int MAX_RIPPLES=12;
    public static final int MAX_DRIPS=6;
    /** Intensitas hujan 0..1 dari kode WMO (bukan salju). */
    public static float rainIntensityOf(int code){
        switch(code){
            case 51: return 0.20f; case 53: return 0.30f;
            case 55: return 0.42f; case 56: case 57: return 0.34f;
            case 61: return 0.45f; case 63: return 0.68f;
            case 65: return 0.92f; case 66: case 67: return 0.78f;
            case 80: return 0.50f; case 81: return 0.80f;
            case 82: return 1.00f;
            case 95: return 0.90f; case 96: return 0.95f;
            case 99: return 1.00f;
            default: return 0f;
        }
    }
    /** Intensitas badai 0..1: petir penuh, hujan sangat deras
     *  separuh badai, hujan deras sedang sepertiga. */
    public static float stormIntensityOf(int code){
        switch(code){
            case 95: return 0.85f; case 96: return 0.95f;
            case 99: return 1.00f;
            case 65: case 67: case 82: return 0.50f;
            case 63: case 81: return 0.30f;
            default: return 0f;
        }
    }
    private static float piecewise(double v,double[] xs,double[] ys){
        if(Double.isNaN(v)||v<=xs[0])return (float)ys[0];
        for(int i=1;i<xs.length;i++){
            if(v<=xs[i]){
                double u=(v-xs[i-1])/(xs[i]-xs[i-1]);
                return (float)(ys[i-1]+(ys[i]-ys[i-1])*u);
            }
        }
        return (float)ys[ys.length-1];
    }
    /** Intensitas Hwangsa 0..1 dari PM10 (utama, debu kasar),
     *  cadangan PM2.5 lalu AQI. -1 = tidak ada data. Ambang
     *  Korea: PM10 >80 mulai terasa, >150 buruk, >300 sangat
     *  buruk (peringatan hwangsa). */
    public static float hwangsaIntensity(double pm10,double pm25,
                                         int aqi){
        if(pm10>=0)return piecewise(pm10,
            new double[]{30,80,120,180,300},
            new double[]{0,0.18,0.42,0.68,1.0});
        if(pm25>=0)return 0.8f*piecewise(pm25,
            new double[]{15,35,75,150,250},
            new double[]{0,0.15,0.40,0.75,1.0});
        if(aqi>100)return Math.min(0.6f,(aqi-100)/250f);
        return 0f;
    }
    /** Bagian D.1: hujan membilas debu. rain<=0,25 penuh;
     *  0,25..0,70 ditekan linear sampai sisa 15%; rain>=0,70
     *  atau storm>=0,45 debu kering mati total. */
    public static float effectiveHwangsa(float hwangsa,float rain,
                                         float storm){
        if(!Float.isFinite(hwangsa)||hwangsa<=0)return 0f;
        if(!Float.isFinite(rain))rain=0f;
        if(!Float.isFinite(storm))storm=0f;
        float eff=hwangsa;
        if(rain>0.25f){
            float factor=1f-((rain-0.25f)/0.45f)*0.85f;
            eff*=Math.max(0f,Math.min(1f,factor));
        }
        // v4.0.25 audit berkedip: dulu cutoff keras
        // storm>=0,45/rain>=0,70 mematikan debu seketika;
        // sekarang lereng halus sampai nol
        eff*=1f-ramp01(rain,0.70f,0.75f);
        eff*=1f-ramp01(storm,0.40f,0.50f);
        return Math.max(0f,Math.min(1f,eff));
    }
    /** Bagian D.2 aturan berlindung: badai/hujan deras ->
     *  burung, magpie, pesawat radar, kapal disembunyikan. */
    public static boolean hideWildlife(float rain,float storm){
        return storm>=0.45f||rain>=0.75f;
    }
    /** Bagian D.3: mendung hitam/badai -> matahari/bulan
     *  nyaris hilang (0,08), halo tidak tembus awan hitam. */
    /** Lereng halus 0..1 antara lo..hi (anti tebing alpha). */
    public static float ramp01(float v,float lo,float hi){
        if(!Float.isFinite(v))return 0f;
        if(hi<=lo)return v>=hi?1f:0f;
        float f=(v-lo)/(hi-lo);
        f=Math.max(0f,Math.min(1f,f));
        return f*f*(3f-2f*f);
    }
    public static float celestialAlphaTarget(float cloud01,
                                             float storm){
        // v4.0.25 audit berkedip: dulu biner 1,0<->0,08 di
        // cloud 0,85/storm 0,50; awan berosilasi di ambang =
        // matahari/bulan/bintang berkedip hebat. Lereng
        // kontinu, ujung sama (penuh 0,08 di mendung hitam).
        float dim=Math.max(ramp01(cloud01,0.65f,0.90f),
            ramp01(storm,0.35f,0.60f));
        return 1f-0.92f*dim;
    }
    /** Bagian D.4 otomasi lampu: malam penuh, senja bertahap
     *  (night01), siang mendung hitam/badai menyala 0,45-0,70,
     *  siang Hwangsa pekat menyala lembut 0,32. */
    public static float lampAutoTarget(float night01,float cloud01,
                                       float storm,float effHwangsa){
        if(!Float.isFinite(night01))night01=0f;
        if(!Float.isFinite(cloud01))cloud01=0f;
        if(!Float.isFinite(storm))storm=0f;
        if(!Float.isFinite(effHwangsa))effHwangsa=0f;
        float base=Math.max(0f,Math.min(1f,night01));
        // v4.0.25 lereng kontinu, bukan lompat 0->0,45/0,70
        float boost=Math.max(0.70f*ramp01(storm,0.30f,0.55f),
            Math.max(0.69f*ramp01(cloud01,0.70f,0.95f),
                0.32f*ramp01(effHwangsa,0.55f,0.85f)));
        return Math.max(base,boost*(1f-base));
    }
    /** Bagian E WeatherSmoother: interpolasi per-frame berbasis
     *  dt, kecepatan beda tiap elemen (cuaca ~2 dtk, angin
     *  ~2,5-3 dtk, cahaya ~1,5 dtk). instantReset untuk tombol
     *  Reset simulasi / bangun layar: seketika ke data asli.
     *  rateMul>1 untuk pratinjau simulasi supaya chip langsung
     *  terasa (keputusan Wahyu v3.9.3), 1 untuk cuaca asli. */
    public static final class WeatherSmoother{
        public float rain=0f, storm=0f, hwangsa=0f, cloudCover=0f;
        public float windMs=1.5f, windDirSign=1f;
        public float lampGlow=0f, celestialAlpha=1f;
        private boolean init=false;
        public void update(float tRain,float tStorm,float tHwangsa,
                float tCloud,float tWindMs,float tWindSign,
                float night01,double dtSec,boolean instantReset,
                float rateMul){
            // v4.0.23 audit: satu target NaN dulu meracuni
            // state selamanya (rain NaN tidak pernah pulih
            // walau data berikutnya bagus).
            tRain=sane01(tRain); tStorm=sane01(tStorm);
            tHwangsa=sane01(tHwangsa); tCloud=sane01(tCloud);
            if(!Float.isFinite(tWindMs))tWindMs=1.5f;
            tWindMs=Math.max(0f,Math.min(70f,tWindMs));
            if(!Float.isFinite(tWindSign))tWindSign=1f;
            tWindSign=Math.max(-1f,Math.min(1f,tWindSign));
            if(!Float.isFinite(night01))night01=0f;
            if(!Float.isFinite(rateMul))rateMul=1f;
            if(!Double.isFinite(dtSec))dtSec=0.016;
            rain=sane01(rain); storm=sane01(storm);
            hwangsa=sane01(hwangsa); cloudCover=sane01(cloudCover);
            if(!Float.isFinite(windMs))windMs=1.5f;
            if(!Float.isFinite(windDirSign))windDirSign=1f;
            lampGlow=sane01(lampGlow);
            celestialAlpha=Float.isFinite(celestialAlpha)
                ?Math.max(0f,Math.min(1f,celestialAlpha)):1f;
            float effT=effectiveHwangsa(tHwangsa,tRain,tStorm);
            float targetLamp=lampAutoTarget(night01,tCloud,tStorm,effT);
            float targetCel=celestialAlphaTarget(tCloud,tStorm);
            if(instantReset||!init){
                rain=tRain; storm=tStorm; hwangsa=tHwangsa;
                cloudCover=tCloud; windMs=tWindMs;
                windDirSign=tWindSign; lampGlow=targetLamp;
                celestialAlpha=targetCel; init=true; return;
            }
            // v4.0.25 k eksponensial dari dt nyata, dt dibatasi
            // 0,75 dtk: frame lambat/gap besar mengejar lebih
            // jauh tapi tidak pernah snap 100% dalam 1 frame,
            // dan cahaya sepakat kecepatan dengan cuaca
            float dt=(float)Math.max(0.001,Math.min(0.75,dtSec));
            float mul=Math.max(0.2f,rateMul);
            float kW=1f-(float)Math.exp(-dt*1.2*mul);
            float kWind=1f-(float)Math.exp(-dt*0.9*mul);
            float kL=1f-(float)Math.exp(-dt*1.6*mul);
            rain+=(tRain-rain)*kW;
            storm+=(tStorm-storm)*kW;
            hwangsa+=(tHwangsa-hwangsa)*kW;
            cloudCover+=(tCloud-cloudCover)*kW;
            windMs+=(tWindMs-windMs)*kWind;
            windDirSign+=(tWindSign-windDirSign)*kWind;
            lampGlow+=(targetLamp-lampGlow)*kL;
            celestialAlpha+=(targetCel-celestialAlpha)*kL;
        }
        private static float sane01(float v){
            return Float.isFinite(v)
                ?Math.max(0f,Math.min(1f,v)):0f;
        }
        public float getEffectiveHwangsa(){
            return effectiveHwangsa(hwangsa,rain,storm);
        }
        public boolean shouldHideWildlifeAndAircraft(){
            return hideWildlife(rain,storm);
        }
    }
    /** Posisi mendatar inti kelep 0.16..0.84, beda tiap slot. */
    public static double lightningX(long nowMs){
        return 0.16+0.68*hash01(lightningSlot(nowMs),96);
    }

    // ===== v4.0.4 paket kecil + gerhana + bulan istimewa =====
    /** Langit "mengancam" 0..1 SEBELUM hujan tiba: tren
     *  tekanan 3 jam turun (hPa, negatif = turun), peluang
     *  hujan jam berjalan/depan (%), nowcast hujan 1 jam (mm).
     *  Data sudah diambil Open-Meteo, dulu tidak jadi visual. */
    public static float anticipationFactor(double pressureTrend3h,
            int precipProb,double rainNextHourMm){
        double p=!Double.isFinite(pressureTrend3h)?0
            :Math.max(0,Math.min(1,(-pressureTrend3h-0.8)/3.2));
        double q=precipProb<0?0
            :Math.max(0,Math.min(1,(precipProb-35)/55.0));
        double r=!Double.isFinite(rainNextHourMm)?0
            :Math.max(0,Math.min(1,rainNextHourMm/1.2));
        return (float)Math.max(0,Math.min(1,
            0.45*p+0.35*q+0.45*r));
    }
    /** Langit membersih 0..1: tekanan naik kuat + peluang
     *  hujan rendah (sesudah badai berlalu awan menipis). */
    public static float clearingFactor(double pressureTrend3h,
            int precipProb){
        if(!Double.isFinite(pressureTrend3h))return 0f;
        double p=Math.max(0,Math.min(1,(pressureTrend3h-1.0)/3.0));
        double q=precipProb<0?0.5
            :Math.max(0,Math.min(1,(45-precipProb)/45.0));
        return (float)(p*q);
    }
    /** Basah permukaan 0..1 sesudah hujan (jalur/atap lebih
     *  gelap mengkilap, BUKAN genangan yang sudah ditolak):
     *  hujan sekarang = basah penuh; sesudah berhenti
     *  mengering ~2,5 jam mengikuti suhu, UV, dan angin. */
    public static float wetnessFactor(int code,
            int minutesSinceRainEnd,double tempC,double uv,
            double windKmh){
        boolean raining=(code>=51&&code<=67)||(code>=80&&code<=82)
            ||code>=95;
        if(raining)return 1f;
        if(minutesSinceRainEnd<0)return 0f;
        if(!Double.isFinite(tempC))tempC=15;
        if(!Double.isFinite(uv))uv=0;
        if(!Double.isFinite(windKmh))windKmh=0;
        double dryRate=1.0
            +Math.max(0,tempC-5)*0.06
            +(uv>0?uv*0.10:0)
            +Math.max(0,windKmh)*0.02;
        double tauMin=150.0/dryRate;
        return (float)Math.exp(-minutesSinceRainEnd/tauMin);
    }
    /** Gerhana bulan total yang terlihat malam Asia Timur:
     *  3 Mar 2026 (totalitas ~20.04-21.03 KST) dan 31 Des
     *  2028 malam. 0..1 kedalaman bayangan dari epoch-ms;
     *  di luar jendela parsial masuk-keluar = 0. Di Korea
     *  memang jarang, jadi hanya tanggal yang pasti ini. */
    public static float lunarEclipseFactor(long nowMs){
        long[] peaks={1772537580000L,1861894320000L};
        double best=0;
        for(long pk:peaks){
            double dtH=Math.abs(nowMs-pk)/3600000.0;
            if(dtH<2.6)best=Math.max(best,
                Math.cos(dtH/2.6*Math.PI/2));
        }
        return (float)Math.min(1,best);
    }
    /** Faktor hemat 0..1: baterai <20% tidak charging / mode
     *  hemat = frame diperlambat + partikel dikurangi. */
    public static float batterySaverFactor(int levelPct,
            boolean charging,boolean powerSave){
        if(charging)return powerSave?0.35f:0f;
        float f=powerSave?0.55f:0f;
        if(levelPct>=0&&levelPct<20)
            f=Math.max(f,0.45f+(20-levelPct)*0.025f);
        return Math.min(1f,f);
    }
    /** Warna cakram bulan istimewa (simulasi panel):
     *  blood = merah bata pekat gerhana total, strawberry =
     *  merah muda hangat purnama Juni, blue = biru pucat
     *  sejuk, red = merah jingga bulan rendah. 0 = asli. */
    public static int moonKindColor(String kind){
        if(kind==null)return 0;
        switch(kind){
            case "blood": return 0xFFC85A44;
            case "strawberry": return 0xFFF2B8A6;
            case "blue": return 0xFFB9D2F2;
            case "red": return 0xFFF09A62;
            default: return 0;
        }
    }
    /** Fase cahaya matahari dari ketinggian (referensi
     *  Sunlitt/Solar Watch/Sun Seeker): blue hour -6..-4,
     *  golden hour -4..+6, siang di atasnya, malam di bawah. */
    public static String sunPhaseName(double altDeg){
        if(!Double.isFinite(altDeg))return "—";
        if(altDeg<-18)return "malam astronomis";
        if(altDeg<-12)return "twilight nautikal";
        if(altDeg<-6)return "twilight sipil";
        if(altDeg<-4)return "blue hour";
        if(altDeg<6)return "golden hour";
        if(altDeg<20)return "matahari rendah";
        return "siang";
    }
    /** Keselarasan landmark: matahari hampir sejajar arah
     *  mata angin utama (toleransi 6 derajat) — momen foto
     *  landmark seperti Namsan sejajar matahari. */
    public static String landmarkAlignment(double azDeg){
        if(!Double.isFinite(azDeg))return "";
        double az=((azDeg%360)+360)%360;
        String[] names={"utara","timur laut","timur","tenggara",
            "selatan","barat daya","barat","barat laut"};
        for(int i=0;i<8;i++){
            double d=Math.abs(az-i*45.0);
            d=Math.min(d,360-d);
            if(d<=6)return names[i];
        }
        return "";
    }
    /** Skala cakram bulan istimewa: blood/strawberry/red
     *  tampil sedikit lebih besar (bulan rendah terasa
     *  besar), blue ukuran biasa. */
    /** v4.0.5 kelembutan terminator bulan (px blur bayangan
     *  sisi gelap): sebanding radius, dibatasi agar sabit
     *  tipis tidak habis terblur dan purnama tetap tegas. */
    public static float moonShadowSoftness(float r){
        if(!(r>0)||Float.isNaN(r))return 1.5f;
        return Math.max(1.5f,Math.min(9f,r*0.055f));
    }
    public static float moonKindScale(String kind){
        if(kind==null)return 1f;
        switch(kind){
            case "blood": return 1.12f;
            case "strawberry": return 1.10f;
            case "red": return 1.08f;
            default: return 1f;
        }
    }

    // ===== v4.0.6 fenologi suhu / ramalan / meteor / hari
    // libur bertahap / binatang ekologi / METAR / pesawat
    // kedua / rasi sidereal / sentuhan halus =====
    /** Suhu rata-rata harian klimatologi Korea (C)
     *  aproksimasi sinus: dingin Januari ~-2, panas Agustus
     *  ~26. Acuan anomali fenologi, bukan ramalan. */
    public static double expectedTempC(double dayOfYear){
        double d=Double.isFinite(dayOfYear)
            ?((dayOfYear-1)%365+365)%365+1:15;
        return 12.0-14.0*Math.cos((d-15)/365.0*2*Math.PI);
    }
    /** Geseran fenologi (hari) dari anomali suhu rata-rata:
     *  musim semi hangat = mekar lebih awal (tanggal efektif
     *  maju +), dingin ekstrem = kuncup tertunda (-);
     *  musim gugur hangat = warna/guguran tertunda (-),
     *  gugur dingin = lebih awal (+). Maks +-7 hari, hanya
     *  jendela transisi Feb-Jun dan Sep-Nov (taper halus),
     *  puncak panas/dingin tidak digeser. NaN = 0. */
    public static double phenologyShiftDays(double dayOfYear,
            double meanTempC){
        if(!Double.isFinite(dayOfYear)
                ||!Double.isFinite(meanTempC))
            return 0;
        double d=((dayOfYear-1)%365+365)%365+1;
        double anomaly=Math.max(-10,Math.min(10,
            meanTempC-expectedTempC(d)));
        double spring=phenoWin(d,32,60,150,182);
        double autumn=phenoWin(d,244,272,330,352);
        double shift=anomaly*0.7*(spring-autumn);
        return Math.max(-7,Math.min(7,shift));
    }
    /** Interpolasi ramalan hourly tersimpan "code,cloud,temp;.."
     *  pada jam pecahan 0..24 dari awal ramalan. Mengembalikan
     *  {code,cloud,temp} atau null bila data tidak cukup.
     *  Kode = jam terdekat, awan/suhu diinterpolasi linear
     *  supaya putar ramalan mengalir, bukan lompat per jam. */
    public static double[] forecastAt(String csv,double hourFloat){
        if(csv==null||csv.isEmpty())return null;
        // v4.0.23 audit: baris rusak di tengah dulu membuat
        // interpolasi null walau forecastUsable bilang layak
        // (>=25 baris valid); interpolasi di atas baris valid.
        java.util.List<double[]> valid=new java.util.ArrayList<>();
        for(String row:csv.split(";")){
            double[] r=parseForecastRow(row);
            if(r!=null)valid.add(r);
        }
        if(valid.size()<2)return null;
        double hf=Double.isFinite(hourFloat)
            ?Math.max(0,Math.min(valid.size()-1.001,hourFloat)):0;
        int i=(int)hf; double fr=hf-i;
        double[] a=valid.get(i);
        double[] b=valid.get(Math.min(valid.size()-1,i+1));
        return new double[]{fr<0.5?a[0]:b[0],
            a[1]+(b[1]-a[1])*fr,a[2]+(b[2]-a[2])*fr};
    }
    /** v4.0.8 jumlah baris ramalan tersimpan yang valid. */
    public static int forecastEntries(String csv){
        if(csv==null||csv.isEmpty())return 0;
        int n=0;
        for(String row:csv.split(";"))
            if(parseForecastRow(row)!=null)n++;
        return n;
    }
    /** v4.0.8 ramalan layak diputar 24 jam: >=25 baris hourly.
     *  Umur >3 jam tetap layak diputar sekarang sambil disegarkan
     *  di latar (forecastStale), bukan menahan pengguna. */
    public static boolean forecastUsable(String csv){
        return forecastEntries(csv)>=25;
    }
    public static boolean forecastStale(long atMs,long nowMs){
        return atMs<=0||nowMs-atMs>3L*60*60*1000L
            ||atMs-nowMs>5L*60*1000L;
    }
    private static double[] parseForecastRow(String row){
        try{
            String[] p=row.split(",");
            if(p.length<3)return null;
            double code=Double.parseDouble(p[0]);
            double cloud=Double.parseDouble(p[1]);
            double temp=Double.parseDouble(p[2]);
            // v4.0.22 audit: baris NaN/Infinity/9999 dulu
            // dihitung valid; 25 baris NaN membuat ramalan
            // "usable" lalu suhu NaN masuk renderer.
            if(!Double.isFinite(code)||!Double.isFinite(cloud)
                    ||!Double.isFinite(temp))return null;
            if(code<0||code>99||cloud<0||cloud>100
                    ||temp<-60||temp>60)return null;
            return new double[]{code,cloud,temp};
        }catch(Throwable t){ return null; }
    }
    /** Hujan meteor kalender asli: faktor 0..1 memuncak di
     *  tanggal puncak (Quadrantid 3 Jan, Lyrid 22 Apr, Eta
     *  Aquariid 6 Mei, Perseid 12 Agu, Orionid 21 Okt,
     *  Leonid 17 Nov, Geminid 14 Des, Ursid 22 Des),
     *  lebar gaussian ~2,5 hari. Di luar itu 0. */
    public static float meteorShowerFactor(int month,int day){
        if(month<1||month>12||day<1||day>31)return 0f;
        int[][] peaks={{1,3},{4,22},{5,6},{8,12},{10,21},
            {11,17},{12,14},{12,22}};
        int doy=monthMidDoy(month)+(day-15);
        double best=0;
        for(int[] pk:peaks){
            int pd=monthMidDoy(pk[0])+(pk[1]-15);
            int diff=Math.abs(doy-pd);
            diff=Math.min(diff,365-diff);
            best=Math.max(best,Math.exp(-(diff*diff)/(2*2.5*2.5)));
        }
        return best<0.02?0f:(float)best;
    }
    /** Siklus bintang jatuh (ms): malam biasa ~7 menit sekali,
     *  puncak hujan meteor ~70 detik sekali. */
    public static long meteorCycleMs(float showerFactor){
        float f=Math.max(0f,Math.min(1f,
            Float.isNaN(showerFactor)?0f:showerFactor));
        return Math.round(420000L-(420000L-70000L)*f);
    }
    /** v4.0.36 meteor seperti gambar Wahyu (komet besar
     *  berekor panjang cyan-putih berbingkai magenta/biru +
     *  pecahan kecil memisah): durasi lintasan lebih lama
     *  supaya ekornya terbaca, paling lama+bessar saat
     *  puncak hujan meteor asli, malam biasa tetap sesekali
     *  dan lebih kecil. */
    public static long meteorDurationMs436(float showerFactor){
        float f=Math.max(0f,Math.min(1f,
            Float.isNaN(showerFactor)?0f:showerFactor));
        return Math.round(1900L+1500L*f);
    }
    /** Skala komet 0,55 malam biasa .. 1 puncak hujan meteor. */
    public static float meteorCometScale436(float showerFactor){
        float f=Math.max(0f,Math.min(1f,
            Float.isNaN(showerFactor)?0f:showerFactor));
        return 0.55f+0.45f*f;
    }
    /** Pecahan komet memisah sesudah 35% lintasan, memudar
     *  di akhir; hanya cukup besar saat shower terasa. */
    public static float meteorFragment436(double u,
            float showerFactor){
        if(Double.isNaN(u)||u<0.35||u>1.0)return 0f;
        float f=Math.max(0f,Math.min(1f,
            Float.isNaN(showerFactor)?0f:showerFactor));
        double t=(u-0.35)/0.65;
        return (float)(Math.sin(Math.PI*t)*(0.35+0.65*f));
    }
    // ===== v4.0.41 patch presisi Korea (6 bug Wahyu) =====
    /** Kekuatan puncak vegetasi ranting 0..1 dari fase
     *  fenologi terkuat (mekar semi / hijau panas / warna
     *  gugur): di bawah 0,55 belum puncak (0), 0,95 ke atas
     *  puncak penuh (1), smoothstep di antaranya. Renderer
     *  memakai ini untuk memadatkan klaster bunga/daun ke
     *  hampir seluruh percabangan hanya saat puncak. */
    public static float branchPeak441(float bloom,float green,
            float autumn){
        float m=Math.max(bloom,Math.max(green,autumn));
        if(Float.isNaN(m))return 0f;
        float u=Math.max(0f,Math.min(1f,(m-0.55f)/0.40f));
        return u*u*(3f-2f*u);
    }
    /** Ease lintasan meteor sparkle: campuran linear 35%
     *  + smootherstep 65% (turunan nol di kedua ujung
     *  smootherstep): kepala masuk/keluar halus tanpa
     *  pop-in, tengah tetap meluncur. Monoton 0..1. */
    public static double meteorEase441(double u){
        if(Double.isNaN(u))return 0.0;
        double x=Math.max(0.0,Math.min(1.0,u));
        double s=x*x*x*(x*(x*6.0-15.0)+10.0);
        return 0.35*x+0.65*s;
    }
    /** Fade meteor ease-in-out: smootherstep naik 0..0,22
     *  dan turun 0,78..1, penuh di tengah. */
    public static float meteorFade441(double u){
        if(Double.isNaN(u)||u<=0.0||u>=1.0)return 0f;
        double a=Math.min(u/0.22,(1.0-u)/0.22);
        double x=Math.max(0.0,Math.min(1.0,a));
        return (float)(x*x*x*(x*(x*6.0-15.0)+10.0));
    }
    /** Delta frame meteor ter-clamp <=0,05 dtk: sesudah
     *  layar mati / frame macet meteor tidak melompat. */
    public static long clampDtMs441(long dtMs){
        return Math.max(0L,Math.min(50L,dtMs));
    }
    /** Redup warna kain bendera malam TANPA transparansi:
     *  RGB digelapkan faktor dim, alpha tetap penuh.
     *  (Dulu alpha paint diturunkan: menara lattice di
     *  belakang tembus kain = terbaca bayangan menara
     *  menempel di bendera, screenshot Wahyu v4.0.40.) */
    public static int flagShade441(int col,float dim){
        float d=Float.isNaN(dim)?1f
            :Math.max(0f,Math.min(1f,dim));
        int r=Math.round(((col>>16)&0xFF)*d);
        int g=Math.round(((col>>8)&0xFF)*d);
        int b=Math.round((col&0xFF)*d);
        return 0xFF000000|(r<<16)|(g<<8)|b;
    }
    // ===== v4.0.42 aset vektor diperbesar + diperkaya =====
    // Wahyu: vector ya, bukan rendering model. Plate baru
    // digambar perintah vektor (bukan gambar model) dan
    // detail foreground digambar vektor kode tiap frame.
    /** Genus awan plate Mercusuar dari tutupan/badai/
     *  kabut asli: 0=tidak ada, 1=altocumulus (beriak),
     *  2=stratocumulus (gulungan), 3=stratus (lembar kabut),
     *  4=cumulonimbus (badai). Satu genus saja per frame
     *  supaya plate per frame tetap di bawah cache. */
    public static int cloudGenusPlate442(float cloudF,
            float stormF,float fogF){
        float cf=Float.isNaN(cloudF)?0f
            :Math.max(0f,Math.min(1f,cloudF));
        float sf=Float.isNaN(stormF)?0f
            :Math.max(0f,Math.min(1f,stormF));
        float ff=Float.isNaN(fogF)?0f
            :Math.max(0f,Math.min(1f,fogF));
        if(sf>0.25f)return 4;
        if(cf<=0.05f)return 0;
        if(ff>0.45f&&cf>0.55f)return 3;
        if(cf>0.68f)return 2;
        if(cf>0.34f)return 1;
        return 0;
    }
    /** Warna aksen bunga foreground per bulan (fenologi):
     *  Mercusuar flamboyan kemarau oranye / basah hijau,
     *  Korea plum-bunga ceri-azalea-hydrangea-lotus-
     *  cosmos-maple-salju. month 1..12, di luar itu dijepit. */
    public static int monthAccent442(boolean mercusuar,int month){
        int m=Math.max(1,Math.min(12,month))-1;
        int[] kr={0xFFFFF0F8,0xFFF8C8D8,0xFFFACDE1,0xFFF8B7CD,
            0xFFDC78A0,0xFF96AAE6,0xFFF0B4C8,0xFFFAD250,
            0xFFF0A0BE,0xFFDC783C,0xFFC84628,0xFFF0F8FF};
        int[] merc={0xFFF07832,0xFFF58237,0xFFFA8C3C,0xFFEB6E2D,
            0xFFC85A32,0xFF96AA5A,0xFF5A9650,0xFF468C4B,
            0xFF508C50,0xFF78A055,0xFFBE6E37,0xFFE17332};
        return mercusuar?merc[m]:kr[m];
    }
    /** Alpha plate bulan foreground: cukup terasa di fg,
     *  tidak menimpa landmark (clip di renderer). */
    public static int monthFgAlpha442(boolean mercusuar){
        return mercusuar?44:36;
    }

    /** v4.0.43 gunung Korea wipe+rebuild vektor: progres
     *  musim kontinu 0..1 (0=dingin puncak ~20 Jan,
     *  0,25=semi, 0,5=panas, 0,75=gugur, membungkus ke
     *  dingin). Scrub seasonProgress mengalir smoothstep,
     *  tidak snap di batas bulan/musim. */
    public static double mountainSeasonProgress443(double doy){
        if(Double.isNaN(doy)||Double.isInfinite(doy))return 0.0;
        double p=((doy-20.0)%365.0+365.0)%365.0/365.0;
        return p;
    }
    private static int lerpArgb443(int a,int b,double t){
        double u=Math.max(0.0,Math.min(1.0,t));
        u=u*u*(3.0-2.0*u); // smoothstep antar jangkar musim
        int r=(int)Math.round(((a>>16)&0xFF)
            +(((b>>16)&0xFF)-((a>>16)&0xFF))*u);
        int g=(int)Math.round(((a>>8)&0xFF)
            +(((b>>8)&0xFF)-((a>>8)&0xFF))*u);
        int bl=(int)Math.round((a&0xFF)+((b&0xFF)-(a&0xFF))*u);
        return 0xFF000000|(r<<16)|(g<<8)|bl;
    }
    /** Warna faset gunung 3 lapis x 4 musim, interpolasi
     *  kontinu. layer 0=M0 belakang,1=M1 tengah,2=M2 depan;
     *  kind 0=lit,1=mid,2=shadow/crevice,3=salju/es.
     *  Semi sage-biru keabuan (bunga ceri menonjol), panas
     *  zamrud pekat, gugur terakota-russet-slate ungu,
     *  dingin dongker-indigo-slate. Tanpa outline: beda
     *  nilai antar bidang yang membentuk faset. */
    public static int mountainColor443(double progress,
            int layer,int kind){
        int li=Math.max(0,Math.min(2,layer));
        int ki=Math.max(0,Math.min(3,kind));
        // [musim dingin,semi,panas,gugur][lapis][kind]
        int[][][] pal={
          {{0xFF8AA3B4,0xFF6A8698,0xFF4E6678,0xFFF2F7FA},
           {0xFF5E7C90,0xFF466274,0xFF324A5C,0xFFE4EEF5},
           {0xFF425E70,0xFF2E4858,0xFF1E3444,0xFFD6E4EE}},
          {{0xFF8FB8A4,0xFF6FA08E,0xFF4A7A72,0xFFDFEDE6},
           {0xFF5E9A72,0xFF3E7A58,0xFF2A5A44,0xFFDCEBE0},
           {0xFF3E7A52,0xFF265C3E,0xFF173D2A,0xFFD2E4D8}},
          {{0xFF6FAE9C,0xFF4E8A7A,0xFF35685E,0xFFE8F2EE},
           {0xFF2E8A5A,0xFF176B42,0xFF0E4A2E,0xFFE0EEE4},
           {0xFF1B6038,0xFF0F4A2A,0xFF07301C,0xFFD8E8DC}},
          {{0xFFA87A68,0xFF86645E,0xFF5E4A56,0xFFE6DCD2},
           {0xFFB06A3E,0xFF8A4E30,0xFF5A3428,0xFFE2D2C2},
           {0xFF7A4A2E,0xFF5A3624,0xFF3A241C,0xFFDAC8B8}}};
        double p=Double.isNaN(progress)?0.0
            :((progress%1.0)+1.0)%1.0;
        double x=p*4.0;
        int i=(int)Math.floor(x)%4;
        double fr=x-Math.floor(x);
        fr=fr*fr*(3.0-2.0*fr); // v4.0.52 lerp musim smoothstep
        return lerpArgb443(pal[i][li][ki],
            pal[(i+1)%4][li][ki],fr);
    }
    /** Bobot bidang salju/es gunung: penuh di dingin,
     *  memudar smoothstep ke semi/gugur, nol di panas. */
    public static float mountainSnow443(double progress){
        double p=Double.isNaN(progress)?0.0
            :((progress%1.0)+1.0)%1.0;
        double d=Math.min(p,1.0-p); // jarak ke jangkar dingin
        double u=Math.max(0.0,Math.min(1.0,(0.20-d)/0.20));
        return (float)(u*u*(3.0-2.0*u));
    }
    /** Haze di puncak gunung dibatasi crestHazeCap 0,22
     *  walau awan/hujan/salju/kabut penuh: siluet tidak
     *  melebur rata. Kaki lembah boleh lebih tebal
     *  (kabut terpisah), puncak tidak. */
    public static float crestHaze443(float cloudF,
            float precipF,float fogF){
        float cf=Float.isNaN(cloudF)?0f
            :Math.max(0f,Math.min(1f,cloudF));
        float pf=Float.isNaN(precipF)?0f
            :Math.max(0f,Math.min(1f,precipF));
        float ff=Float.isNaN(fogF)?0f
            :Math.max(0f,Math.min(1f,fogF));
        float v=0.22f*Math.max(cf,Math.max(pf,ff));
        return Math.min(0.22f,v);
    }
    public static int mountainSeasonBucket443(double progress){
        double p=Double.isNaN(progress)?0.0
            :((progress%1.0)+1.0)%1.0;
        return ((int)Math.floor(p*96.0))%96;
    }
    /** Kunci cache gunung lengkap: scene, ukuran,
     *  seasonBucket, timeBucket, eventBucket,
     *  weatherBucket, densityBucket, resolutionScale.
     *  Entry lama tanpa bucket ini tidak pernah cocok,
     *  jadi sisa gunung lama tidak nyangkut hot-reload/
     *  scrub/rapid scene-switch. */
    public static long mountainCacheKey443(int sceneId,
            int width,int height,int seasonBucket,
            int timeBucket,int eventBucket,int weatherBucket,
            int densityBucket,int resolutionScaleQ){
        long k=0x443L;
        int[] v={sceneId,width,height,seasonBucket,timeBucket,
            eventBucket,weatherBucket,densityBucket,
            resolutionScaleQ};
        for(int x:v)k=k*1000003L^(x&0xFFFFFFFFL);
        return k;
    }
    /** Battery saver: kurangi sparkle meteor dulu, kurva
     *  Bezier/easing tetap utuh. saver 0..1. */
    public static int meteorSparkleCount443(int base,
            float batterySaver){
        int b=Math.max(0,base);
        float s=Float.isNaN(batterySaver)?0f
            :Math.max(0f,Math.min(1f,batterySaver));
        return Math.max(6,(int)Math.round(b*(1.0f-0.65f*s)));
    }
    /** v4.0.14 redup atmosfer motif hari libur 0,35..1:
     *  hujan deras/badai/kabut pekat meredupkan motif supaya
     *  tidak menyala seperti stiker; cuaca biasa = 1. */
    public static float holidayWeatherDim(int weatherCode,
            float fogF,float rainF,float stormF){
        float fog=Float.isNaN(fogF)?0f:Math.max(0f,Math.min(1f,fogF));
        float rain=Float.isNaN(rainF)?0f:Math.max(0f,Math.min(1f,rainF));
        float storm=Float.isNaN(stormF)?0f:Math.max(0f,Math.min(1f,stormF));
        // v4.0.25 hanya faktor TER-smoothing: dulu kode
        // mentah (badai/kabut) meredupkan motif seketika
        // walau faktor halusnya masih naik bertahap
        float dim=1f-Math.max(storm*0.55f,
            Math.max(fog*0.45f,rain*0.35f));
        return Math.max(0.35f,Math.min(1f,dim));
    }
    /** Hari libur bertahap: motif pendahulu dipasang 2 hari
     *  sebelum (35%) -> 1 hari sebelum (65%) -> hari H motif
     *  penuh seperti semula (faktor di sini 0, renderer
     *  menggambar motif penuh) -> 1 hari sesudah dibongkar
     *  (45%). Hanya hari tetap-tanggal Korea; membungkus
     *  tahun. */
    public static float holidayApproachFactor(String key,
            int month,int day){
        int[][] kr={{3,1},{5,5},{8,15},{10,3},{10,9},{12,25}};
        int[][] list="KR".equals(key)?kr:null;
        if(list==null||month<1||month>12||day<1||day>31)
            return 0f;
        int doy=monthMidDoy(month)+(day-15);
        float best=0f;
        for(int[] hd:list){
            int hdoy=monthMidDoy(hd[0])+(hd[1]-15);
            int diff=hdoy-doy;
            if(diff>182)diff-=365; if(diff<-182)diff+=365;
            float f=diff==2?0.35f:diff==1?0.65f:diff==-1?0.45f:0f;
            best=Math.max(best,f);
        }
        return best;
    }
    /** Aktivitas binatang ekologi 0..1: puncak fajar/senja,
     *  capung tidak keluar pagi dingin musim panas (<18C
     *  nol, penuh >24C) dan berteduh siang terik >33C,
     *  layang-layang butuh >10C, angsa migran siang-sore.
     *  kind: "dragonfly"/"swallow"/"geese"/lainnya. */
    public static float animalActivity(String kind,double hour,
            double tempC){
        if(!Double.isFinite(hour))hour=12;
        if(!Double.isFinite(tempC))tempC=20;
        double dawn=Math.exp(-Math.pow(hour-6.5,2)/4.5);
        double dusk=Math.exp(-Math.pow(hour-18.0,2)/4.5);
        double dayCurve=hour>5&&hour<20
            ?0.45+0.55*Math.max(dawn,dusk):0.05;
        double tempGate=1.0;
        if("dragonfly".equals(kind)){
            tempGate=Math.max(0,Math.min(1,(tempC-18)/6.0));
            if(tempC>33)tempGate*=Math.max(0.25,
                1-(tempC-33)*0.12);
            if(hour<8.5)tempGate*=0.35; // pagi dingin: belum keluar
        }else if("swallow".equals(kind)){
            tempGate=Math.max(0,Math.min(1,(tempC-10)/6.0));
        }else if("geese".equals(kind)){
            dayCurve=hour>7&&hour<19?0.85:0.05;
        }
        return (float)Math.max(0,Math.min(1,dayCurve*tempGate));
    }
    /** Fatamorgana panas 0..1: hanya siang kering >31C,
     *  penuh ~36C. Renderer menggambar helai gelombang
     *  sangat samar di atas jalur/atap. */
    public static float heatShimmerFactor(double tempC,
            double hour,int weatherCode){
        if(!Double.isFinite(tempC)||!Double.isFinite(hour))
            return 0f;
        if(weatherCode>=45)return 0f;
        double day=Math.exp(-Math.pow(hour-14.0,2)/12.0);
        return (float)(Math.max(0,Math.min(1,(tempC-31)/5.0))*day);
    }
    /** Kabut dari METAR bandara 0..1: visibilitas <1 km =
     *  kabut penuh, 1-5 km sebagian, wx FG/BR menguatkan,
     *  cover OVC/BKN menambah sedikit. Vis NaN = hanya wx. */
    public static float metarFogFactor(double visKm,String cover,
            String wx){
        double f=0;
        if(Double.isFinite(visKm)&&visKm>=0)
            f=visKm<1?1.0:visKm<3?0.75:visKm<5?0.45
                :visKm<8?0.18:0.0;
        if(wx!=null){
            String w=wx.toUpperCase(java.util.Locale.ROOT);
            if(w.contains("FG"))f=Math.max(f,0.9);
            else if(w.contains("BR")||w.contains("HZ"))
                f=Math.max(f,0.5);
        }
        if("OVC".equals(cover)||"BKN".equals(cover))
            f=Math.min(1,f+0.08);
        return (float)f;
    }
    /** Visibilitas efektif km: silang-periksa model grid
     *  dengan METAR segar (<90 menit) -- ambil yang lebih
     *  rendah (bandara melihat kabut yang model lewatkan).
     *  METAR basi/tidak ada = model apa adanya. */
    public static double effectiveVisibilityKm(double modelKm,
            double metarKm,long metarAgeMs){
        if(!Double.isFinite(metarKm)||metarKm<0||metarAgeMs<0
                ||metarAgeMs>90L*60*1000)return modelKm;
        if(!Double.isFinite(modelKm)||modelKm<=0)return metarKm;
        return Math.min(modelKm,metarKm);
    }
    /** Skala pesawat dari ketinggian asli: rendah = lebih
     *  besar/dekat, tinggi = lebih kecil/jauh. 0,55..1,15. */
    public static float planeScaleForAltitude(double altM){
        if(Double.isNaN(altM)||altM<=0)return 0.8f;
        double f=(altM-1500)/10500.0;
        return (float)Math.max(0.55,Math.min(1.15,1.15-0.6*f));
    }
    /** Alt/az bintang asli dari RA (jam), deklinasi, lintang,
     *  dan LST (jam): {altDeg, azDeg 0=utara 90=timur}.
     *  Polaris alt ~ lintang; bintang di meridian selatan
     *  az ~180. Dipakai rasi sidereal renderer. */
    public static double[] starAltAz(double raHours,double decDeg,
            double latDeg,double lstHours){
        if(!Double.isFinite(raHours)||!Double.isFinite(decDeg)
                ||!Double.isFinite(latDeg)
                ||!Double.isFinite(lstHours))
            return new double[]{-90,180};
        decDeg=Math.max(-90,Math.min(90,decDeg));
        latDeg=sanitizeLat(latDeg);
        double ha=(lstHours-raHours)*15.0;
        double haR=Math.toRadians(ha);
        double decR=Math.toRadians(decDeg);
        double latR=Math.toRadians(latDeg);
        double sinAlt=Math.sin(decR)*Math.sin(latR)
            +Math.cos(decR)*Math.cos(latR)*Math.cos(haR);
        double alt=Math.toDegrees(Math.asin(
            Math.max(-1,Math.min(1,sinAlt))));
        double cosAz=(Math.sin(decR)-Math.sin(Math.toRadians(alt))
            *Math.sin(latR))/(Math.cos(Math.toRadians(alt))
            *Math.cos(latR)+1e-9);
        double az=Math.toDegrees(Math.acos(
            Math.max(-1,Math.min(1,cosAz))));
        if(Math.sin(haR)>0)az=360-az; // sesudah meridian: barat
        return new double[]{alt,az};
    }
    /** Denyut sentuhan halus 0..1: naik-turun sin selama
     *  ~1,6 detik sesudah ketukan, lalu hilang total.
     *  Bukan lingkaran riak (sudah dibuang Wahyu). */
    public static float touchPulse(long ageMs){
        if(ageMs<0||ageMs>1600)return 0f;
        return (float)Math.sin(Math.PI*ageMs/1600.0);
    }
    /** Zona sentuhan per scene dari posisi pecahan layar:
     *  KR magpie/namsan/path/water, selain KR (Mercusuar,
     *  termasuk kunci lama/asing) lighthouse/water,
     *  selebihnya "sky". */
    public static String touchZone(String key,double xFrac,
            double yFrac){
        if(Double.isNaN(xFrac)||Double.isNaN(yFrac))return "sky";
        if(yFrac>0.93)return "water";
        if("KR".equals(key)){
            if(xFrac<0.48&&yFrac<0.20)return "magpie";
            if(xFrac>0.62&&yFrac>0.22&&yFrac<0.78)return "namsan";
            if(yFrac>0.70)return "path";
        }else{
            if(xFrac>0.55&&yFrac>0.35&&yFrac<0.78)
                return "lighthouse";
        }
        return "sky";
    }

    // ===== v4.0.7 mesin lancar + widget =====
    /** EMA waktu draw (ms) untuk pacing adaptif. Sampel
     *  di-clamp 0..100 ms (satu frame macet sesaat tidak
     *  menjatuhkan fps permanen), alpha kecil supaya
     *  keputusan fps stabil, bukan berosilasi. */
    public static double drawEmaUpdate(double ema,double sampleMs){
        // v4.0.47 clamp sampel 40 ms: satu frame macet
        // (decode/saver) tidak meracuni EMA sampai pacing
        // jatuh ke 30 lalu naik lagi = judder terasa flicker
        double s=!Double.isFinite(sampleMs)?0
            :Math.max(0,Math.min(40,sampleMs));
        if(!Double.isFinite(ema)||ema<=0)return s;
        return ema+(s-ema)*0.08;
    }
    /** Target interval frame adaptif: 60 fps bila draw
     *  muat longgar, turun ke 30 fps RATA bila draw berat
     *  berkelanjutan (30 rata terasa jauh lebih mulus
     *  daripada 60 yang polanya 16/33/50 ms tidak
     *  teratur = patah-patah). Hysteresis + dwell minimum
     *  mencegah bolak-balik. Naik lagi hanya bila draw
     *  jelas muat di 60. */
    public static long adaptiveFrameTargetNs(long currentNs,
            double drawEmaMs,long dwellMs){
        final long T60=16_666_667L, T30=33_333_333L;
        if(Double.isNaN(drawEmaMs))return currentNs>0?currentNs:T60;
        // v4.0.21 dwell diperpanjang: transisi 60<->30 yang
        // terlalu sering terasa sebagai flicker/judder di
        // wallpaper terpasang; target harus stabil lama.
        if(currentNs<=T60){
            if(drawEmaMs>15.0&&dwellMs>=2500)return T30;
            return T60;
        }
        if(drawEmaMs<6.5&&dwellMs>=6000)return T60;
        return T30;
    }
    /** Kuantisasi warna langit untuk kunci cache gradien.
     *  v4.0.23 audit langkah senja: dulu 5-bit potong-bawah
     *  (&0xF8) — tiap kanal melangkah 8/255 sekaligus dan
     *  selalu lebih gelap sampai 7 dari warna aslinya; saat
     *  senja kelima stop gradien menyeberangi batas bucket
     *  berdekatan, langit terlihat melangkah 1 frame.
     *  Sekarang langkah 2/255 dengan PEMBULATAN ke terdekat
     *  (galat <=1/kanal, langkah antarframe <=2, monoton):
     *  tidak terlihat, palet praktis persis warna hitungan,
     *  dan cache shader tetap kepakai — warna langit asli
     *  berubah ~2/255 per menit saat senja tercepat, jadi
     *  gradien dibangun ulang paling sering ~1x/menit di
     *  waktu asli (scrub/pratinjau memang berubah cepat). */
    public static int quantizeSkyColor(int c){
        int r=quantizeSkyChannel((c>>16)&0xFF);
        int g=quantizeSkyChannel((c>>8)&0xFF);
        int b=quantizeSkyChannel(c&0xFF);
        return 0xFF000000|(r<<16)|(g<<8)|b;
    }
    private static int quantizeSkyChannel(int v){
        int q=(v+1)&~1; // bulatkan ke genap terdekat
        return q>255?255:q;
    }
    // ===== v4.0.38 gradasi langit halus (bug pita) =====
    // Video Wahyu v4.0.37: gradasi langit terlihat ber-
    // tingkat/pita horizontal, paling jelas langit kelabu
    // mendung/berkabut dan teal cerah. Akarnya bertumpuk:
    // (1) gradasi utama cuma 5 stop interpolasi GARIS
    // LURUS per segmen: kemiringan warna patah mendadak
    // di tiap stop (mata membaca patahan itu sebagai
    // garis pita), dan stop terakhir berhenti di 0,82
    // layar lalu warna datar (CLAMP) di bawahnya;
    // (2) overlay zenith/kabut/mendung/wash masing-masing
    // 3-5 stop berprofil patah yang tepinya sejajar
    // horizontal; (3) Paint.DITHER_FLAG tidak berpengaruh
    // di hardware canvas Android modern, jadi tidak ada
    // dither yang memecah banding 8-bit di daerah warna
    // berubah sangat pelan. Perbaikan: gradasi disampel
    // 33 stop dari kurva kubik monoton (Fritsch-Carlson,
    // turunan kontinu di semua stop, tanpa overshoot),
    // profil alpha overlay disampel 17 stop smoothstep,
    // dan lapisan deband noise +-1 LSB statis di atas
    // langit (renderer) memecah sisa banding 8-bit.
    /** Sampel n warna dari anchor (pos naik 0..1) dengan
     *  kubik Hermite monoton per kanal: turunan kontinu,
     *  tidak overshoot keluar rentang anchor tetangga.
     *  Di luar pos terakhir warna diteruskan dengan
     *  kemiringan ujung yang diredam 0,55 (bukan datar
     *  CLAMP), di-clamp 0..255. */
    public static int[] smoothGradientStops438(
            int[] anchors,float[] pos,int n){
        int m=anchors.length;
        int[] out=new int[n];
        // tangen monoton per kanal
        float[][] tan=new float[3][m];
        for(int ch=0;ch<3;ch++){
            int sh=16-8*ch;
            float[] d=new float[m-1];
            for(int i=0;i<m-1;i++)
                d[i]=(((anchors[i+1]>>sh)&0xFF)
                    -((anchors[i]>>sh)&0xFF))
                    /Math.max(1e-4f,pos[i+1]-pos[i]);
            tan[ch][0]=d[0]; tan[ch][m-1]=d[m-2];
            for(int i=1;i<m-1;i++){
                if(d[i-1]*d[i]<=0)tan[ch][i]=0f;
                else{
                    float w1=2*(pos[i+1]-pos[i])
                        +(pos[i]-pos[i-1]);
                    float w2=(pos[i+1]-pos[i])
                        +2*(pos[i]-pos[i-1]);
                    tan[ch][i]=(w1+w2)
                        /(w1/d[i-1]+w2/d[i]);
                }
            }
        }
        for(int k=0;k<n;k++){
            float x=n<=1?0f:(float)k/(n-1);
            int col=0xFF000000;
            for(int ch=0;ch<3;ch++){
                int sh=16-8*ch;
                float v;
                if(x<=pos[0]){
                    v=((anchors[0]>>sh)&0xFF)
                        +tan[ch][0]*(x-pos[0])*0.55f;
                }else if(x>=pos[m-1]){
                    v=((anchors[m-1]>>sh)&0xFF)
                        +tan[ch][m-1]*(x-pos[m-1])*0.55f;
                }else{
                    int i=0;
                    while(i<m-2&&x>pos[i+1])i++;
                    float hh=pos[i+1]-pos[i];
                    float u=(x-pos[i])/hh;
                    float u2=u*u,u3=u2*u;
                    float h00=2*u3-3*u2+1,h10=u3-2*u2+u;
                    float h01=-2*u3+3*u2,h11=u3-u2;
                    v=h00*((anchors[i]>>sh)&0xFF)
                        +h10*hh*tan[ch][i]
                        +h01*((anchors[i+1]>>sh)&0xFF)
                        +h11*hh*tan[ch][i+1];
                }
                int iv=Math.max(0,Math.min(255,
                    Math.round(v)));
                col|=iv<<sh;
            }
            out[k]=col;
        }
        return out;
    }
    /** Profil alpha overlay halus n stop: shape 0 =
     *  memudar keluar (peak di atas -> 0 di bawah),
     *  1 = lonceng (0 -> peak -> 0, untuk pita kabut),
     *  2 = memudar masuk (0 -> peak). Semua smoothstep,
     *  turunan nol di kedua ujung: tidak ada tepi pita. */
    public static int[] alphaProfile438(int color,
            int peak,int n,int shape){
        int[] out=new int[n];
        int rgb=color&0x00FFFFFF;
        for(int k=0;k<n;k++){
            float t=n<=1?0f:(float)k/(n-1);
            float f;
            if(shape==1){
                float sn=(float)Math.sin(Math.PI*t);
                f=sn*(float)Math.sqrt(Math.max(0f,sn));
            }else if(shape==2){
                f=t*t*(3f-2f*t);
            }else{
                float u=1f-t;
                f=u*u*(3f-2f*u);
            }
            int a=Math.max(0,Math.min(255,
                Math.round(peak*f)));
            out[k]=(a<<24)|rgb;
        }
        return out;
    }
    /** v4.0.44 jendela feather tepi sprite wisp awan:
     *  0 di kedua ujung, 1 di tengah, smoothstep di
     *  seperempat luar. Screenshot Wahyu v4.0.43 langit
     *  kotak-kotak: sprite wisp lama 5 baris segmen
     *  horizontal diregangkan lebar terbaca strata
     *  persegi panjang. Sprite baru blob organik +
     *  mask ini memaksa alpha nol di semua tepi,
     *  jadi batas persegi sprite tidak pernah terbaca. */
    public static float wispEdgeFade444(float u){
        if(Float.isNaN(u))return 0f;
        float x=Math.max(0f,Math.min(1f,u));
        float e=Math.min(x,1f-x)/0.25f;
        e=Math.max(0f,Math.min(1f,e));
        return e*e*(3f-2f*e);
    }
    /** Posisi stop merata 0..1 untuk n stop. */
    public static float[] evenStops438(int n){
        float[] p=new float[n];
        for(int k=0;k<n;k++)p[k]=n<=1?0f:(float)k/(n-1);
        return p;
    }
    // ===== v4.0.23 wash musim kontinu di batas bulan =====
    /** Indeks bobot wash musim: 0 dingin, 1 semi, 2 panas,
     *  3 gugur, 4 hujan (tropis), 5 kemarau (tropis).
     *  Dulu wash/tint/langit musim membaca string musim
     *  diskrit dari bulan kalender: tepat tengah malam
     *  batas bulan (mis. 28 Feb -> 1 Mar) saturasi tint,
     *  palet langit, dan wash layar penuh berganti seketika
     *  1 frame (pop kecil). Sekarang bobot crossfade
     *  smoothstep +-7 hari mengelilingi batas bulan dari
     *  tanggal PECAHAN: di batas persis 50/50, seminggu
     *  sebelum/sesudah murni musimnya, perubahan per hari
     *  ~1/14 selisih antar musim — tidak terlihat, palet
     *  di tengah musim persis seperti sebelumnya. Fitur
     *  diskrit (sprite, salju) tetap memakai
     *  string musim; yang kontinu hanya warna/wash. */
    public static final int SEASON_WINTER=0,SEASON_SPRING=1,
        SEASON_SUMMER=2,SEASON_AUTUMN=3,SEASON_RAINY=4,
        SEASON_DRY=5;
    private static final double SEASON_WASH_HALF_DAYS=7.0;
    private static final double[] SEASON_STARTS_4={60,152,244,335};
    private static final double[] SEASON_STARTS_TROPIC={121,305};
    private static final int[] SEASON_IDX_NORTH={SEASON_SPRING,
        SEASON_SUMMER,SEASON_AUTUMN,SEASON_WINTER};
    private static final int[] SEASON_IDX_SOUTH={SEASON_AUTUMN,
        SEASON_WINTER,SEASON_SPRING,SEASON_SUMMER};
    private static final int[] SEASON_IDX_TROPIC={SEASON_DRY,
        SEASON_RAINY};
    /** Bobot wash dari tanggal pecahan (hari-dalam-tahun
     *  + jam/24). fourSeasonScene = Korea (selalu
     *  4 musim utara); selain itu mengikuti lintang sama
     *  seperti seasonKey (tropis hujan/kemarau, selatan
     *  terbalik). out[6] diisi, jumlah bobot = 1. */
    public static void seasonWashWeightsInto(double fracDoy,
            double lat,boolean fourSeasonScene,float[] out){
        for(int i=0;i<6;i++)out[i]=0f;
        if(!Double.isFinite(lat))lat=36.97;
        double d=Double.isFinite(fracDoy)
            ?((fracDoy-1)%365+365)%365+1:15;
        // batas mulai musim (doy non-kabisat, sama
        // MONTH_START_DOY) + indeks musim yang dimulai
        final double[] starts; final int[] idx;
        if(!fourSeasonScene&&Math.abs(lat)<=23.5){
            starts=SEASON_STARTS_TROPIC;   // 1 Mei, 1 Nov
            idx=SEASON_IDX_TROPIC;
        }else if(!fourSeasonScene&&lat<0){
            starts=SEASON_STARTS_4; idx=SEASON_IDX_SOUTH;
        }else{
            starts=SEASON_STARTS_4; idx=SEASON_IDX_NORTH;
        }
        int cur=idx.length-1;
        for(int i=0;i<starts.length;i++)if(d>=starts[i])cur=i;
        double prevStart=starts[cur]-(d<starts[0]?365:0);
        int next=(cur+1)%starts.length;
        double nextStart=starts[next];
        if(nextStart<=d)nextStart+=365; // batas tahun berikut
        double sincePrev=d-prevStart, untilNext=nextStart-d;
        if(sincePrev<=SEASON_WASH_HALF_DAYS){
            // sesudah batas: musim lama -> musim ini
            float f=(float)smooth01d((sincePrev
                +SEASON_WASH_HALF_DAYS)
                /(2*SEASON_WASH_HALF_DAYS));
            out[idx[cur]]=f;
            out[idx[(cur+idx.length-1)%idx.length]]=1f-f;
        }else if(untilNext<=SEASON_WASH_HALF_DAYS){
            // sebelum batas: musim ini -> musim berikut
            float f=(float)smooth01d((SEASON_WASH_HALF_DAYS
                -untilNext)/(2*SEASON_WASH_HALF_DAYS));
            out[idx[next]]=f;
            out[idx[cur]]=1f-f;
        }else out[idx[cur]]=1f;
    }
    /** Versi alokasi untuk tes/pemanggil jarang. */
    public static float[] seasonWashWeights(double fracDoy,
            double lat,boolean fourSeasonScene){
        float[] w=new float[6];
        seasonWashWeightsInto(fracDoy,lat,fourSeasonScene,w);
        return w;
    }
    /** Bobot murni satu musim untuk chip simulasi musim
     *  eksplisit pilihan Wahyu (langsung musim itu, bukan
     *  crossfade kalender). Kunci tak dikenal = semua nol
     *  (tanpa wash/tint musim). */
    public static void seasonWashWeightsForKeyInto(
            String season,float[] out){
        for(int i=0;i<6;i++)out[i]=0f;
        if(season==null)return;
        switch(season){
            case "winter": out[SEASON_WINTER]=1f; break;
            case "spring": out[SEASON_SPRING]=1f; break;
            case "summer": out[SEASON_SUMMER]=1f; break;
            case "autumn": out[SEASON_AUTUMN]=1f; break;
            case "rainy":  out[SEASON_RAINY]=1f; break;
            case "dry":    out[SEASON_DRY]=1f; break;
            default: break;
        }
    }
    /** Parameter tint lanskap musim terbobot:
     *  [satMul,rMul,gMul,bMul,offR,offG,offB]. Tabelnya
     *  persis cabang diskrit sceneTint lama (termasuk
     *  dingin Korea kelabu-biru khusus); bobot murni
     *  menghasilkan nilai lama persis, bobot campuran
     *  rata-rata terbobotnya. t = terang 0..1 (offset
     *  lama ikut t). Bobot nol semua = identitas. */
    public static float[] seasonTintParams(float[] w,
            boolean korea,float t){
        float[][] tab={
            korea?new float[]{0.32f,0.80f,0.92f,1.24f,
                    4f+16f*t,7f+22f*t,12f+32f*t}
                 :new float[]{0.58f,0.90f,0.96f,1.12f,0,0,0},
            {1.12f,0.94f,1.12f,0.94f,0,8f*t,0},       // semi
            {1.24f,0.90f,1.07f,0.88f,0,0,0},           // panas
            {1.10f,1.16f,1.06f,0.76f,6f*t,4f*t,0},     // gugur
            {1f,1f,1f,1f,0,0,0},                       // hujan
            {1.24f,0.90f,1.07f,0.88f,0,0,0}};          // kemarau
        return weightedParams(w,tab,
            new float[]{1f,1f,1f,1f,0,0,0});
    }
    /** Parameter filter ambience musim terbobot
     *  [sat,rB,gB,bB], tabel persis seasonFilter lama
     *  (default lama = kemarau). */
    public static float[] seasonFilterParams(float[] w){
        float[][] tab={
            {0.36f,0.78f,0.90f,1.18f},   // dingin
            {1.14f,0.95f,1.12f,0.95f},   // semi
            {1.26f,0.90f,1.07f,0.88f},   // panas
            {1.12f,1.16f,1.05f,0.76f},   // gugur
            {0.85f,0.90f,1.04f,1.02f},   // hujan
            {1.0f,1.05f,1.01f,0.90f}};   // kemarau/default
        return weightedParams(w,tab,tab[SEASON_DRY]);
    }
    private static float[] weightedParams(float[] w,
            float[][] tab,float[] fallback){
        int n=tab[0].length;
        float[] out=new float[n];
        float sum=0f;
        if(w!=null)for(int i=0;i<6&&i<w.length;i++)
            if(Float.isFinite(w[i])&&w[i]>0)sum+=w[i];
        if(sum<=0f){ System.arraycopy(fallback,0,out,0,n);
            return out; }
        for(int i=0;i<6&&i<w.length;i++){
            float wi=(Float.isFinite(w[i])&&w[i]>0)?w[i]/sum:0f;
            if(wi<=0)continue;
            for(int j=0;j<n;j++)out[j]+=wi*tab[i][j];
        }
        return out;
    }
    /** Wash layar penuh musim terbobot sebagai ARGB:
     *  panas FFD98A alpha12, kemarau alpha16, dingin
     *  BFD9F2 alpha22, hujan 2E5E52 alpha15, semi/gugur
     *  tanpa wash (persis nilai diskrit lama). Campuran
     *  dirata-rata premultiplied alpha, jadi menyeberangi
     *  batas bulan alpha/warna mengalir, bukan pop.
     *  Alpha hasil <1 = 0 (tidak digambar). */
    private static final int[] SEASON_WASH_COLS={0xBFD9F2,0,
        0xFFD98A,0,0x2E5E52,0xFFD98A};
    private static final float[] SEASON_WASH_ALPHAS={22f,0f,
        12f,0f,15f,16f};
    public static int seasonWashColorAlpha(float[] w){
        final int[] cols=SEASON_WASH_COLS;
        final float[] alphas=SEASON_WASH_ALPHAS;
        float a=0f,r=0f,g=0f,b=0f;
        if(w!=null)for(int i=0;i<6&&i<w.length;i++){
            if(!Float.isFinite(w[i])||w[i]<=0||alphas[i]<=0)
                continue;
            float wa=w[i]*alphas[i];
            a+=wa;
            r+=wa*((cols[i]>>16)&0xFF);
            g+=wa*((cols[i]>>8)&0xFF);
            b+=wa*(cols[i]&0xFF);
        }
        if(a<0.5f)return 0;
        int ai=Math.min(255,Math.round(a));
        return (ai<<24)|(Math.round(r/a)<<16)
            |(Math.round(g/a)<<8)|Math.round(b/a);
    }
    /** Palet langit musim terbobot: out3 = [atas,tengah,
     *  horizon] rata-rata terbobot palet diskrit lama
     *  (kemarau = panas; hujan tanpa palet musim, tidak
     *  ikut rata-rata). Mengembalikan kekuatan blend
     *  0..1 = jumlah bobot non-hujan; pemanggil mengalikan
     *  faktor siang lamanya dengan ini. */
    private static final int[][] SEASON_SKY_PAL={
        {0x3D5A78,0x7E97AC,0xD7E2EA},   // dingin baja
        {0x1E7FB8,0x63C7D9,0xF3D9E4},   // semi blush
        {0x065A9E,0x1E9BC4,0xBFEAD9},   // panas dalam
        {0x315F9D,0x8FB0CC,0xF2B25C},   // gugur emas
        null,                            // hujan: tanpa
        {0x065A9E,0x1E9BC4,0xBFEAD9}};  // kemarau=panas
    public static float seasonSkyBlend(float[] w,int[] out3){
        final int[][] pal=SEASON_SKY_PAL;
        float sum=0f;
        float a00=0,a01=0,a02=0,a10=0,a11=0,a12=0,
            a20=0,a21=0,a22=0;
        if(w!=null)for(int i=0;i<6&&i<w.length;i++){
            if(pal[i]==null||!Float.isFinite(w[i])||w[i]<=0)
                continue;
            sum+=w[i];
            a00+=w[i]*((pal[i][0]>>16)&0xFF);
            a01+=w[i]*((pal[i][0]>>8)&0xFF);
            a02+=w[i]*(pal[i][0]&0xFF);
            a10+=w[i]*((pal[i][1]>>16)&0xFF);
            a11+=w[i]*((pal[i][1]>>8)&0xFF);
            a12+=w[i]*(pal[i][1]&0xFF);
            a20+=w[i]*((pal[i][2]>>16)&0xFF);
            a21+=w[i]*((pal[i][2]>>8)&0xFF);
            a22+=w[i]*(pal[i][2]&0xFF);
        }
        if(sum<=0f)return 0f;
        out3[0]=0xFF000000|(Math.round(a00/sum)<<16)
            |(Math.round(a01/sum)<<8)|Math.round(a02/sum);
        out3[1]=0xFF000000|(Math.round(a10/sum)<<16)
            |(Math.round(a11/sum)<<8)|Math.round(a12/sum);
        out3[2]=0xFF000000|(Math.round(a20/sum)<<16)
            |(Math.round(a21/sum)<<8)|Math.round(a22/sum);
        return Math.min(1f,sum);
    }
    /** Kunci cache sprite fase bulan: k=cos(2pi f)
     *  terkuantisasi 0,01 (fase bergerak ~0,5%/jam, sprite
     *  dirender ulang paling sering beberapa menit sekali),
     *  arah waxing, warna terkuantisasi 4-bit/kanal. */
    public static int moonPhaseCacheKey(double k,boolean waxing,
            int col){
        int kq=(int)Math.round(Math.max(-1,Math.min(1,
            Double.isNaN(k)?0:k))*100);
        int cq=((col>>20)&0xF)<<8|((col>>12)&0xF)<<4
            |((col>>4)&0xF);
        return (kq+100)*8192+(waxing?4096:0)+cq;
    }
    /** Label kondisi cuaca Bahasa Indonesia dari kode WMO
     *  (widget + panel memakai label yang sama). */
    public static String weatherLabelId(int code){
        if(code==0)return "Cerah";
        if(code==1)return "Cerah berawan";
        if(code==2)return "Berawan";
        if(code==3)return "Mendung";
        if(code==45||code==48)return "Kabut";
        if(code>=51&&code<=57)return "Gerimis";
        if(code>=61&&code<=67)return "Hujan";
        if(code>=71&&code<=77)return "Salju";
        if(code>=80&&code<=82)return "Hujan deras";
        if(code==85||code==86)return "Salju deras";
        if(code>=95)return "Badai";
        return "Berawan";
    }
    /** Baris bawah widget: hari besar scene bila ada,
     *  selain itu musim + fase bulan. Murni supaya teruji. */
    public static String widgetSubLine(String landscapeLabel,
            String seasonLabel,String holiday,String moonName){
        StringBuilder b=new StringBuilder();
        if(landscapeLabel!=null&&!landscapeLabel.isEmpty())
            b.append(landscapeLabel);
        if(holiday!=null&&!holiday.isEmpty()){
            if(b.length()>0)b.append(" \u00b7 ");
            b.append(holiday);
        }else{
            if(seasonLabel!=null&&!seasonLabel.isEmpty()){
                if(b.length()>0)b.append(" \u00b7 ");
                b.append(seasonLabel);
            }
            if(moonName!=null&&!moonName.isEmpty()){
                if(b.length()>0)b.append(" \u00b7 ");
                b.append(moonName);
            }
        }
        return b.toString();
    }
    /** v4.0.29 arah mata angin Bahasa Indonesia dari derajat
     *  asal angin (0=utara, 90=timur). Murni, teruji. */
    public static String compassId429(double deg){
        if(!Double.isFinite(deg))return "";
        String[] n={"Utara","Timur Laut","Timur","Tenggara",
            "Selatan","Barat Daya","Barat","Barat Laut"};
        double d=((deg%360)+360)%360;
        return n[(int)Math.round(d/45.0)%8];
    }
    /** v4.0.29 baris angin widget: kecepatan + arah asal +
     *  hembusan bila terasa. Data belum ada = jujur memuat. */
    public static String windLine429(double speedKmh,
            double dirDeg,double gustKmh,boolean hasData){
        if(!hasData)return "memuat angin\u2026";
        StringBuilder b=new StringBuilder();
        b.append(Math.round(Math.max(0,speedKmh)))
         .append(" km/jam");
        String c=compassId429(dirDeg);
        if(!c.isEmpty())b.append(" dari ").append(c);
        if(Double.isFinite(gustKmh)
                &&gustKmh>speedKmh+5)
            b.append(" \u00b7 hembusan ")
             .append(Math.round(gustKmh));
        return b.toString();
    }
    /** v4.0.29 menit sejak tengah malam -> "HH.mm";
     *  -1/tidak sah = "--.--" (belum ada data, bukan karangan). */
    public static String clockMinLabel429(int min){
        if(min<0||min>=24*60)return "--.--";
        int h=min/60,m=min%60;
        return (h<10?"0":"")+h+"."+(m<10?"0":"")+m;
    }
    /** v4.0.29 label kualitas udara ringkas widget. */
    public static String aqiLabel429(int aqi){
        if(aqi<0)return "";
        String q=aqi<=50?"Baik":aqi<=100?"Sedang"
            :aqi<=150?"Kurang sehat":aqi<=200?"Tidak sehat"
            :"Sangat tidak sehat";
        return "AQI "+aqi+" "+q;
    }
    /** v4.0.9 faktor siluet Namsan saat matahari persis di
     *  horizon (senja/fajar foto referensi): puncak 1 di elevasi
     *  ~0,01, nol di siang tinggi dan malam gelap. Murni. */
    public static double namsanSilhouette409(double elev){
        if(!Double.isFinite(elev))return 0;
        double f=1.0-Math.abs(elev-0.01)/0.11;
        if(f<0)return 0;
        if(f>1)f=1;
        return f*f*(3-2*f);
    }
    /** v4.0.9 proporsi menara transmisi kedua terhadap Namsan
     *  (tinggi dari puncak antena ke kaki bukit): lebih pendek
     *  seperti foto, sekitar setengah; v4.0.21 digeser lebih
     * dekat Namsan dan diperbesar atas permintaan Wahyu. */
    public static double secondTowerRatio409(){
        return (0.752-0.455)/(0.799-0.230);
    }

    // ===== v4.0.29 desain ulang mesin data refresh/cache/provider =====
    // Satu rencana refresh murni: kanal mana yang jatuh tempo
    // diputuskan di SATU tempat teruji (dulu LiveEngine menebak
    // skip dari umur, Weather menghitung ulang due sendiri,
    // aux menumpang gerbang cuaca). Cache stale-while-
    // revalidate: data lama tetap digambar renderer, refresh
    // berjalan di latar, hasil baru menimpa atomik per kanal.
    public static final int CH_WEATHER=1,CH_FLIGHT=2,CH_ISS=4,CH_AUX=8;
    /** Rencana refresh: bitmask kanal jatuh tempo, 0 = tidak
     *  ada kerja jaringan. Offline/layar-mati-data-segar/doze
     *  = 0 tanpa menghukum throttle/backoff/breaker apa pun. */
    public static int refreshPlan429(long nowMs,long weatherAtMs,
            long weatherTryAtMs,int weatherFailStreak,
            long flightTryAtMs,long flightRetryAfterMs,
            long issTryAtMs,boolean screenOn,boolean deviceIdle,
            boolean online){
        if(!online)return 0;
        long weatherAge=ageMinutes(weatherAtMs,nowMs);
        if(shouldSkipNetwork(screenOn,weatherAge,0))return 0;
        if(deviceIdle&&weatherAge<360)return 0;
        int plan=0;
        boolean weatherDue=!ttlFresh(weatherAtMs,nowMs,10*60*1000L)
            &&!ttlFresh(weatherTryAtMs,nowMs,
                backoffMinutes(weatherFailStreak)*60*1000L);
        if(weatherDue)plan|=CH_WEATHER;
        if(!ttlFresh(flightTryAtMs,nowMs,5*60*1000L))plan|=CH_FLIGHT;
        if(!ttlFresh(issTryAtMs,nowMs,5*60*1000L))plan|=CH_ISS;
        // aux self-throttle per fetcher; ikut siklus kanal mana
        // pun yang jalan (membaca prefs saja bila belum due)
        if(plan!=0)plan|=CH_AUX;
        return plan;
    }
    /** Keadaan cache satu kanal: 0 segar (pakai, jangan fetch),
     *  1 basi-bertahan (gambar cache, refresh latar),
     *  2 kedaluwarsa/kosong (refresh, cache hanya cadangan). */
    public static int cacheState429(long atMs,long nowMs,
            long ttlMs,long staleMs){
        if(ttlFresh(atMs,nowMs,ttlMs))return 0;
        if(atMs>0&&atMs-nowMs<=5*60*1000L
                &&nowMs-atMs<Math.max(ttlMs,staleMs))return 1;
        return 2;
    }
    /** Skor kesehatan provider 0..100 dari EWMA sukses +
     *  latensi EWMA + gagal beruntun: urutan fallback cuaca
     *  mengikuti skor ini (provider utama tetap dipin),
     *  provider lambat/sering gagal turun sendiri tanpa
     *  menunggu breaker terbuka penuh. Belum ada riwayat
     *  (okEwma<0) = netral 50. */
    public static double providerHealthScore429(double okEwma,
            double latencyMs,int failStreak){
        double base=okEwma<0?50.0:100.0*clamp(okEwma,0,1,0.5);
        double lat=Double.isFinite(latencyMs)&&latencyMs>0
            ?Math.min(40.0,latencyMs/250.0):0;
        double score=base-lat-Math.max(0,failStreak)*15.0;
        return Math.max(0,Math.min(100,score));
    }
    /** EWMA satu sampel: alpha 0,3, sampel pertama = nilai itu. */
    public static double ewma429(double prev,double sample){
        if(!Double.isFinite(sample))return prev;
        if(prev<0||!Double.isFinite(prev))return sample;
        return prev+0.3*(sample-prev);
    }

    // ===== v4.0.29 widget INTERAKTIF (permintaan Wahyu:
    // "widgetnya buat lebih interaktif dan josss") =====
    // Semua keputusan tampilan/aksi widget murni di sini,
    // provider tinggal menggambar + memasang PendingIntent.
    /** Fase langit widget dari menit lokal + terbit/tenggelam:
     *  0 malam, 1 fajar (±45 mnt sekitar terbit), 2 siang,
     *  3 senja (±45 mnt sekitar tenggelam). Data terbit/
     *  tenggelam belum ada = tebak kasar dari jam (jujur:
     *  hanya warna latar, bukan angka tampil). */
    public static int skyPhase429(int nowMin,int sunriseMin,
            int sunsetMin){
        int now=((nowMin%1440)+1440)%1440;
        if(sunriseMin<0||sunsetMin<0||sunsetMin<=sunriseMin){
            if(now>=360&&now<420)return 1;
            if(now>=420&&now<1050)return 2;
            if(now>=1050&&now<1110)return 3;
            return 0;
        }
        if(now>=sunriseMin-45&&now<sunriseMin+45)return 1;
        if(now>=sunsetMin-45&&now<sunsetMin+45)return 3;
        if(now>sunriseMin&&now<sunsetMin)return 2;
        return 0;
    }
    /** Progres perjalanan matahari 0..100 (terbit->tenggelam);
     *  malam = 0 sebelum terbit, 100 sesudah tenggelam;
     *  data belum ada = -1 (bar disembunyikan). */
    public static int daylightProgress429(int nowMin,
            int sunriseMin,int sunsetMin){
        if(sunriseMin<0||sunsetMin<=sunriseMin)return -1;
        int now=((nowMin%1440)+1440)%1440;
        if(now<=sunriseMin)return 0;
        if(now>=sunsetMin)return 100;
        return (int)Math.round(100.0*(now-sunriseMin)
            /(sunsetMin-sunriseMin));
    }
    /** Hitung mundur matahari berikutnya: "tenggelam 2j 14m
     *  lagi" / "terbit 5j 3m lagi"; data belum ada = "". */
    public static String sunCountdown429(int nowMin,
            int sunriseMin,int sunsetMin){
        if(sunriseMin<0||sunsetMin<=sunriseMin)return "";
        int now=((nowMin%1440)+1440)%1440;
        String what; int diff;
        if(now<sunriseMin){ what="terbit"; diff=sunriseMin-now; }
        else if(now<sunsetMin){ what="tenggelam";
            diff=sunsetMin-now; }
        else{ what="terbit"; diff=1440-now+sunriseMin; }
        int h=diff/60,m=diff%60;
        return what+" "+(h>0?h+"j ":"")+m+"m lagi";
    }
    /** Label kecepatan angin per satuan pilihan pengguna:
     *  0 km/jam, 1 m/detik, 2 knot. Ketuk widget Angin
     *  menggilir satuan ini. */
    public static String windSpeedLabel429(double kmh,int unit){
        double v=Math.max(0,Double.isFinite(kmh)?kmh:0);
        if(unit==1)return Math.round(v/3.6)+" m/detik";
        if(unit==2)return Math.round(v/1.852)+" knot";
        return Math.round(v)+" km/jam";
    }
    /** Kategori warna windsock widget: 0 tenang (<6),
     *  1 sepoi (6-19), 2 kencang (20-38), 3 badai (>=39)
     *  km/jam — ambang sama rasa simulasi angin panel. */
    public static int windCategory429(double kmh){
        double v=Double.isFinite(kmh)?kmh:0;
        if(v<6)return 0;
        if(v<20)return 1;
        if(v<39)return 2;
        return 3;
    }
    /** Label suhu °C/°F pilihan pengguna (ketuk Suhu Mini /
     *  Jam+Cuaca menggilir). Belum ada data = "--°". */
    public static String tempLabel429(double celsius,
            boolean fahrenheit,boolean hasData){
        if(!hasData||!Double.isFinite(celsius))return "--\u00b0";
        double v=fahrenheit?celsius*9.0/5.0+32:celsius;
        return Math.round(v)+"\u00b0"+(fahrenheit?"F":"C");
    }
    /** Suhu ramalan jam-jaman dari csv "code,cloud,temp;.."
     *  (Weather.forecastCsv406) untuk sparkline widget;
     *  entri rusak dilewati, maks max titik pertama. */
    public static double[] forecastTemps429(String csv,int max){
        if(csv==null||csv.isEmpty()||max<=0)return new double[0];
        String[] parts=csv.split(";");
        java.util.ArrayList<Double> out=
            new java.util.ArrayList<>();
        for(String p:parts){
            if(out.size()>=max)break;
            String[] f=p.split(",");
            if(f.length<3)continue;
            try{
                double t=Double.parseDouble(f[2].trim());
                if(Double.isFinite(t))out.add(t);
            }catch(NumberFormatException ignored){}
        }
        double[] r=new double[out.size()];
        for(int i=0;i<r.length;i++)r[i]=out.get(i);
        return r;
    }
    /** Halaman widget berikutnya (ketuk tombol › menggilir
     *  halaman info per widget terpasang). */
    public static int widgetPageNext429(int page,int pages){
        if(pages<=1)return 0;
        int p=((page%pages)+pages)%pages;
        return (p+1)%pages;
    }
    /** Titik halaman widget: "●○○" halaman aktif terisi. */
    public static String widgetDots429(int page,int pages){
        if(pages<=1)return "";
        int p=((page%pages)+pages)%pages;
        StringBuilder b=new StringBuilder();
        for(int i=0;i<pages;i++)
            b.append(i==p?"\u25cf":"\u25cb");
        return b.toString();
    }
    /** Chip scene widget terpilih? lock null = GPS asli. */
    public static boolean sceneChipSelected429(String lock,
            String key){
        if(key==null||key.isEmpty())return lock==null;
        return key.equals(lock);
    }
    /** Warna aksen kondisi cuaca widget (ARGB): cerah emas,
     *  berawan biru muda, mendung abu-biru, hujan biru,
     *  salju putih-biru, kabut abu, badai ungu. */
    public static int weatherAccent429(int code){
        if(code==0||code==1)return 0xFFFFC978;
        if(code==45||code==48)return 0xFFB8C4CC;
        if(code>=71&&code<=77||code==85||code==86)
            return 0xFFE8F4FF;
        if(code>=95)return 0xFFC9A7EB;
        if(code>=51)return 0xFF7FC4E8;
        if(code==3)return 0xFF9FB6C4;
        return 0xFF5AC8F0;
    }
    /** v4.0.31 Mercusuar Indonesia: faktor musim hujan
     *  tropis 0..1 kontinu dari bulan (puncak Jan-Feb,
     *  kemarau Jul-Agu) diperkuat cuaca hujan asli.
     *  Bukan empat musim Korea. */
    public static double tropicalWet431(int month,
            int weatherCode){
        int m=Math.max(1,Math.min(12,month));
        double[] base={0.92,0.88,0.72,0.52,0.34,0.20,
                       0.12,0.10,0.18,0.36,0.62,0.84};
        double wet=base[m-1];
        if(weatherCode>=95)wet=Math.max(wet,0.95);
        else if(weatherCode>=80)wet=Math.max(wet,0.85);
        else if(weatherCode>=51)wet=Math.max(wet,0.75);
        else if(weatherCode==0||weatherCode==1)
            wet*=0.72;
        return Math.max(0.0,Math.min(1.0,wet));
    }
    /** v4.0.34 jumlah awan Mercusuar 0..1 dari tutupan
     *  awan tersmoothing + kode cuaca: cerah 0/1 awan
     *  hilang total, berawan sebagian 2 maks 0,55,
     *  mendung 3+ minimal 0,65, hujan/badai mendekati
     *  penuh. cloud01<0 (belum ada data) ditebak dari
     *  kode cuaca saja. */
    public static float mercCloud434(float cloud01,
            int weatherCode){
        float c=cloud01<0f?(weatherCode<=1?0.05f
            :weatherCode==2?0.45f:0.85f)
            :Math.max(0f,Math.min(1f,cloud01));
        if(weatherCode<=1)c=0f; // cerah: awan hilang total
        else if(weatherCode==2)c=Math.min(c,0.55f);
        else if(weatherCode==3)c=Math.max(c,0.65f);
        else if(weatherCode>=51)c=Math.max(c,0.85f);
        return Math.max(0f,Math.min(1f,c));
    }
    /** v4.0.34 cakram matahari Mercusuar memudar sebelum
     *  nabrak siluet bukit jauh (puncak ~0,50 tinggi
     *  layar): penuh di y<=0,455, hilang di y>=0,520,
     *  smoothstep di antaranya. Pijar lembut tetap. */
    public static float mercSunDisc434(float sunY01){
        float f=(0.520f-sunY01)/0.065f;
        f=Math.max(0f,Math.min(1f,f));
        return f*f*(3f-2f*f);
    }
    /** v4.0.35 helai cirrus (garis-garis putih di atas
     *  Namsan pada video Wahyu): hanya langit cerah/
     *  berawan sebagian. Mendung pekat, hujan, salju,
     *  dan badai memudarkannya sampai hilang; maks 0,4
     *  supaya tidak pernah jadi garis keras lagi. */
    public static float cirrusStreak435(float cloud01,
            float precip01){
        float c=Float.isNaN(cloud01)?0.5f
            :Math.max(0f,Math.min(1f,cloud01));
        float pr=Float.isNaN(precip01)?0f
            :Math.max(0f,Math.min(1f,precip01));
        float f=(0.62f-c)/0.30f;
        f=Math.max(0f,Math.min(1f,f));
        f=f*f*(3f-2f*f);
        // v4.0.36 diperhalus lagi atas permintaan Wahyu:
        // maks 0,22 (dulu 0,4) + mulai memudar lebih awal,
        // helai feather bukan garis
        return 0.22f*f*(1f-pr);
    }
    /** v4.0.31 kalender Hijriyah hisab (tabular) dari
     *  tanggal Masehi: {tahun,bulan,tanggal} Hijriyah.
     *  Tanggal resmi pemerintah (rukyat/isbat) bisa beda
     *  +-1 hari; wallpaper mengikuti hisab. */
    public static int[] hijriFromCivil431(int y,int mo,int d){
        long jdn=daysFromCivil(y,mo,d)+2440588L;
        long l=jdn-1948440L+10632L;
        long n=(l-1L)/10631L;
        l=l-10631L*n+354L;
        long j=((10985L-l)/5316L)*((50L*l)/17719L)
            +(l/5670L)*((43L*l)/15238L);
        l=l-((30L-j)/15L)*((17719L*j)/50L)
            -(j/16L)*((15238L*j)/43L)+29L;
        long m=(24L*l)/709L;
        long dd=l-(709L*m)/24L;
        long yy=30L*n+j-30L;
        return new int[]{(int)yy,(int)m,(int)dd};
    }
    /** Minggu Paskah (computus Gregorian) skala
     *  daysFromCivil; Wafat Yesus = -2 hari, Kenaikan
     *  Yesus Kristus = +39 hari. */
    public static long easterSundayDay431(int y){
        int a=y%19,b=y/100,c=y%100,d=b/4,e=b%4;
        int f=(b+8)/25,g=(b-f+1)/3;
        int hh=(19*a+b-d-g+15)%30;
        int i=c/4,k=c%4;
        int l=(32+2*e+2*i-hh-k)%7;
        int m=(a+11*hh+22*l)/451;
        int mo=(hh+l-7*m+114)/31;
        int dd=((hh+l-7*m+114)%31)+1;
        return daysFromCivil(y,mo,dd);
    }
    /** Hari libur Indonesia scene Mercusuar: kode motif
     *  atau null. Satu event aktif, prioritas hari raya
     *  besar di atas peringatan minor. Imlek memakai
     *  mesin lunisolar yang sama dengan Korea, Nyepi =
     *  bulan baru terdekat ekuinoks Maret, Waisak =
     *  purnama terakhir Mei (awal Juni bila tak ada);
     *  ketiganya pendekatan astronomi, bisa beda +-1
     *  hari dari tanggal resmi. */
    public static String indonesiaHoliday431(int y,int mo,int d){
        long day=daysFromCivil(y,mo,d);
        int[] hj=hijriFromCivil431(y,mo,d);
        // Nyepi: bulan baru terdekat 21 Maret
        long equinox=daysFromCivil(y,3,21);
        long k=Math.round((equinox+2440587.5-2451550.09766)
            /29.530588861);
        long nyepi=Long.MAX_VALUE;
        for(long kk=k-1;kk<=k+1;kk++){
            long nm=kstDayFromJd(newMoonJd(kk));
            if(Math.abs(nm-equinox)<Math.abs(nyepi-equinox))
                nyepi=nm;
        }
        if(day==nyepi)return "NYEPI";
        if(hj[1]==10&&(hj[2]==1||hj[2]==2))return "IDUL_FITRI";
        if(hj[1]==12&&hj[2]==10)return "IDUL_ADHA";
        if(mo==12&&d==25)return "NATAL";
        if(mo==8&&d==17)return "KEMERDEKAAN";
        if(day==koreanLunarDateDay(y,1,1))return "IMLEK";
        // Waisak: purnama terakhir di Mei
        long waisak=Long.MIN_VALUE;
        long kf=Math.round((daysFromCivil(y,5,15)+2440587.5
            -2451550.09766)/29.530588861);
        for(long kk=kf-1;kk<=kf+1;kk++){
            long full=kstDayFromJd(newMoonJd(kk)+14.765);
            int[] cv=civilFromDays(full);
            if(cv[0]==y&&cv[1]==5&&full>waisak)waisak=full;
        }
        if(waisak==Long.MIN_VALUE)
            waisak=kstDayFromJd(newMoonJd(kf+1)+14.765);
        if(day==waisak)return "WAISAK";
        if(mo==1&&d==1)return "TAHUN_BARU";
        if(mo==12&&d==31)return "MALAM_TAHUN_BARU";
        if(hj[1]==9){
            int[] nx=hijriFromCivil431(
                civilFromDays(day+1)[0],civilFromDays(day+1)[1],
                civilFromDays(day+1)[2]);
            if(nx[1]==10&&nx[2]==1)return "TAKBIRAN";
            return "RAMADAN";
        }
        if(hj[1]==1&&hj[2]==1)return "TAHUN_BARU_ISLAM";
        if(hj[1]==3&&hj[2]==12)return "MAULID";
        if(hj[1]==7&&hj[2]==27)return "ISRA_MIRAJ";
        long easter=easterSundayDay431(y);
        if(day==easter-2)return "WAFAT_YESUS";
        if(day==easter+39)return "KENAIKAN_YESUS";
        if(mo==6&&d==1)return "PANCASILA";
        if(mo==5&&d==1)return "BURUH";
        if(mo==11&&d==10)return "PAHLAWAN";
        if(mo==10&&d==28)return "SUMPAH_PEMUDA";
        if(mo==4&&d==21)return "KARTINI";
        return null;
    }
    /** Nama tampil hari libur Indonesia dari kode motif. */
    public static String indonesiaHolidayName431(String code){
        if(code==null)return null;
        switch(code){
            case "TAHUN_BARU":return "Tahun Baru Masehi";
            case "MALAM_TAHUN_BARU":return "Malam Tahun Baru";
            case "IMLEK":return "Tahun Baru Imlek";
            case "ISRA_MIRAJ":return "Isra Miraj";
            case "NYEPI":return "Hari Suci Nyepi";
            case "WAFAT_YESUS":return "Wafat Yesus Kristus";
            case "IDUL_FITRI":return "Idul Fitri";
            case "TAKBIRAN":return "Malam Takbiran";
            case "RAMADAN":return "Ramadan";
            case "BURUH":return "Hari Buruh";
            case "WAISAK":return "Hari Raya Waisak";
            case "KENAIKAN_YESUS":
                return "Kenaikan Yesus Kristus";
            case "PANCASILA":return "Hari Lahir Pancasila";
            case "IDUL_ADHA":return "Idul Adha";
            case "TAHUN_BARU_ISLAM":return "Tahun Baru Islam";
            case "KEMERDEKAAN":return "Hari Kemerdekaan RI";
            case "MAULID":return "Maulid Nabi Muhammad SAW";
            case "SUMPAH_PEMUDA":return "Hari Sumpah Pemuda";
            case "PAHLAWAN":return "Hari Pahlawan";
            case "NATAL":return "Hari Raya Natal";
            case "KARTINI":return "Hari Kartini";
            default:return null;
        }
    }
    /** Kode motif dari nama tampil hari libur Indonesia
     *  (kebalikan indonesiaHolidayName431), null bila bukan. */
    public static String indonesiaHolidayCode432(String name){
        if(name==null)return null;
        switch(name){
            case "Tahun Baru Masehi":return "TAHUN_BARU";
            case "Malam Tahun Baru":return "MALAM_TAHUN_BARU";
            case "Tahun Baru Imlek":return "IMLEK";
            case "Isra Miraj":return "ISRA_MIRAJ";
            case "Hari Suci Nyepi":return "NYEPI";
            case "Wafat Yesus Kristus":return "WAFAT_YESUS";
            case "Idul Fitri":return "IDUL_FITRI";
            case "Malam Takbiran":return "TAKBIRAN";
            case "Ramadan":return "RAMADAN";
            case "Hari Buruh":return "BURUH";
            case "Hari Raya Waisak":return "WAISAK";
            case "Kenaikan Yesus Kristus":
                return "KENAIKAN_YESUS";
            case "Hari Lahir Pancasila":return "PANCASILA";
            case "Idul Adha":return "IDUL_ADHA";
            case "Tahun Baru Islam":return "TAHUN_BARU_ISLAM";
            case "Hari Kemerdekaan RI":return "KEMERDEKAAN";
            case "Maulid Nabi Muhammad SAW":return "MAULID";
            case "Hari Sumpah Pemuda":return "SUMPAH_PEMUDA";
            case "Hari Pahlawan":return "PAHLAWAN";
            case "Hari Raya Natal":return "NATAL";
            case "Hari Kartini":return "KARTINI";
            default:return null;
        }
    }
    /** Kedip lampu minyak teras rumah masa kecil:
     *  teplok (kind 0) api kecil napas pelan, petromaks
     *  (kind 1) lebih terang stabil berdesis halus.
     *  Angin/gust membuat api miring bergetar, tidak
     *  pernah padam total. Hasil 0,45..1,15. */
    public static double oilLampFlicker431(long nowMs,
            int kind,double windFactor,double gust){
        double wf=Double.isNaN(windFactor)?0.0
            :Math.max(0.0,Math.min(1.0,windFactor));
        double g=Double.isNaN(gust)?0.0
            :Math.max(-1.0,Math.min(1.0,gust));
        double base=kind==1?0.94:0.84;
        double breath=kind==1
            ?0.035*Math.sin(nowMs/613.0)
             +0.025*Math.sin(nowMs/173.0+1.7)
            :0.09*Math.sin(nowMs/431.0)
             +0.05*Math.sin(nowMs/149.0+0.6);
        double wind=wf*(kind==1?0.10:0.20)
            *Math.sin(nowMs/(kind==1?211.0:167.0)+g*2.4)
            +wf*g*(kind==1?0.03:0.07);
        return Math.max(0.45,Math.min(1.15,
            base+breath-wind));
    }
    /** Sorot mercusuar berputar: kekuatan berkas ke
     *  kiri 0..1 dari fase putar; berkas kanan lawannya.
     *  Kabut/hujan memendekkan jangkauan di renderer. */
    public static double lighthouseBeam431(long nowMs){
        double ph=(nowMs%16000L)/16000.0;
        double s=Math.sin(ph*2.0*Math.PI);
        return 0.5+0.5*s;
    }
    // ===== v4.0.45 ekspansi vektor terukur menuju ~1 GB =====
    // Bucket murni untuk plate detail445 (2160x4800 WebP lossless
    // vektor, bukan model, bukan padding): jam scene, cuaca,
    // angin, motif hari besar, fase bulan, genus awan x waktu.
    // Renderer hanya men-decode bucket aktif (+tetangga jam saat
    // crossfade) ke maks 480px, cache LRU 16: paket besar tidak
    // berarti memori frame besar.
    /** Bucket jam 0..23 dari jam pecahan scene. */
    public static int hourBucket445(double hour){
        if(Double.isNaN(hour)||Double.isInfinite(hour))return 12;
        int h=(int)Math.floor(hour)%24;
        return h<0?h+24:h;
    }
    /** Bucket cuaca 0..7: clear,partly,overcast,fog,drizzle,
     *  rain,snow,storm dari kode WMO Open-Meteo. */
    public static int weatherBucket445(int code){
        if(code>=95)return 7;
        if((code>=71&&code<=77)||code==85||code==86)return 6;
        if(code>=56&&code<=67)return 5;
        if(code>=80&&code<=82)return 5;
        if(code>=51&&code<=55)return 4;
        if(code==45||code==48)return 3;
        if(code==3)return 2;
        if(code==1||code==2)return 1;
        return 0;
    }
    /** Bucket angin 0..3 dari windFactor 0..1. */
    public static int windBucket445(float windFactor){
        float f=Float.isNaN(windFactor)?0f
            :Math.max(0f,Math.min(1f,windFactor));
        if(f<0.18f)return 0;
        if(f<0.45f)return 1;
        if(f<0.75f)return 2;
        return 3;
    }
    /** Bucket fase bulan 0..7 dari fraksi fase 0..1. */
    public static int moonBucket445(double phaseFrac){
        if(Double.isNaN(phaseFrac)||Double.isInfinite(phaseFrac))
            return 0;
        double f=phaseFrac-Math.floor(phaseFrac);
        return Math.min(7,(int)(f*8.0));
    }
    /** Bucket motif hari besar 0..7 (lantern,flag,flower,light,
     *  quiet,fireworks,harvest,newyear), -1 bila tidak ada hari
     *  besar aktif. Satu tema aktif dari resolver yang sama;
     *  fungsi ini hanya memetakan nama ke motif plate. */
    public static int eventBucket445(String holidayName){
        if(holidayName==null||holidayName.isEmpty())return -1;
        String s=holidayName.toLowerCase(java.util.Locale.ROOT);
        if(s.contains("tahun baru")||s.contains("new year"))
            return 7;
        if(s.contains("nyepi")||s.contains("wafat")
                ||s.contains("kenaikan")||s.contains("hyeonchung")
                ||s.contains("memorial"))return 4;
        if(s.contains("natal")||s.contains("christmas")
                ||s.contains("illumination"))return 3;
        if(s.contains("chuseok")||s.contains("harvest")
                ||s.contains("panen"))return 6;
        if(s.contains("gwangbok")||s.contains("kemerdekaan")
                ||s.contains("pancasila")||s.contains("buruh")
                ||s.contains("sumpah")||s.contains("pahlawan")
                ||s.contains("samil")||s.contains("constitution")
                ||s.contains("gaecheon")||s.contains("hangeul"))
            return 1;
        if(s.contains("cherry")||s.contains("bunga ceri")
                ||s.contains("kartini")||s.contains("waisak")
                ||s.contains("buddha")||s.contains("vesak"))
            return 2;
        if(s.contains("firework")||s.contains("kembang api"))
            return 5;
        return 0; // lampion: seollal/imlek/ramadan/idul/dll
    }
    // ===== v4.0.47 flicker/dim/freeze/penghemat baterai =====
    // Laporan Wahyu v4.0.45 (versi gede): flicker, ngedim,
    // sesekali freeze, kurang smooth, bermasalah saat
    // penghemat baterai hidup. Akar: plate bucket di-decode
    // SINKRON di thread gambar (freeze + plate pop), cache
    // LRU 16 untuk +-16 plate/frame (thrash decode ulang),
    // bucket angin/genus tanpa hysteresis (plate ganti
    // bolak-balik = flicker), target saver 15 fps + transisi
    // pacing mendadak (judder terasa dim), trim me-recycle
    // bitmap yang bisa masih di display list GPU.
    /** Fade-in plate yang baru selesai decode async:
     *  smoothstep 700 ms, bukan pop satu frame. ageMs<0
     *  (plate lama/prewarm) = penuh. */
    public static float plateFade447(long ageMs){
        if(ageMs<0)return 1f;
        float u=Math.max(0f,Math.min(1f,ageMs/700f));
        return u*u*(3f-2f*u);
    }
    /** Faktor saver dihaluskan antar-frame (tau 1,2 dtk):
     *  penghemat baterai hidup/mati tidak mengubah alpha
     *  partikel/plate seketika (terasa ngedim melangkah).
     *  prev<0 = frame pertama, snap ke target. */
    public static float saverSmooth447(float prev,float target,
            long dtMs){
        float t=Float.isNaN(target)?0f
            :Math.max(0f,Math.min(1f,target));
        if(prev<0||Float.isNaN(prev))return t;
        double dt=Math.max(0,Math.min(2000,dtMs))/1000.0;
        float k=(float)(1.0-Math.exp(-dt/1.2));
        return prev+(t-prev)*k;
    }
    /** Target interval frame: penghemat baterai TIDAK
     *  pernah di bawah 30 fps rata (dulu saver>0,65 =
     *  15 fps, gerak patah terasa flicker/dim di OriginOS
     *  yang juga men-throttle CPU). Hematnya dari tier
     *  kualitas plate/partikel, bukan memotong frame. */
    public static long frameTargetSaver447(float saver,
            boolean powerSave,long adaptiveNs){
        // v4.0.50: SELALU 30 fps rata. Laporan Wahyu sesudah
        // v4.0.49 (file gede): flicker + ngedim. Tumpukan
        // 10-14 plate full-screen alpha-blend tiap frame di
        // 60 fps = fill-rate GPU dobel, panas/throttle, lalu
        // pacing adaptif loncat 60<->30 = terang-gerak tidak
        // rata terasa flicker/dim. 30 rata memotong beban
        // separuh dan menghilangkan transisi pacing total;
        // gerak wallpaper (magpie/meteor/awan) tetap halus
        // karena deltaTime ter-clamp dan easing kontinu.
        return 33_333_333L;
    }
    /** v4.0.50 fade-in plate HANYA pertama kali plate itu
     *  pernah tampil. Dulu tiap plate ter-evict lalu decode
     *  ulang, fade 700 ms berulang = denyut terang-redup
     *  (flicker/dim) padahal bucket tidak berubah. */
    public static float plateFade450(long ageMs,
            boolean seenBefore){
        if(seenBefore)return 1f;
        return plateFade447(ageMs);
    }
    /** Bucket angin dengan hysteresis +-0,05: angin yang
     *  berayun di batas bucket tidak mengganti plate
     *  bolak-balik tiap frame. prev<0 = tanpa ingatan. */
    public static int windBucketHyst447(int prev,float windFactor){
        float f=Float.isNaN(windFactor)?0f
            :Math.max(0f,Math.min(1f,windFactor));
        int plain=windBucket445(f);
        if(prev<0||prev>3||plain==prev)return plain;
        float[] edge={0.18f,0.45f,0.75f};
        if(plain>prev)return f>=edge[prev]+0.05f?plain:prev;
        return f<edge[prev-1]-0.05f?plain:prev;
    }
    /** Genus awan plate ekspansi Mercusuar dengan
     *  hysteresis: 0 cirrus,1 cirrocumulus,2 altocumulus,
     *  3 stratocumulus,4 cumulonimbus. Tutupan yang
     *  berayun di batas tidak menukar plate tiap frame. */
    public static int genusPlateHyst447(int prev,float stormF,
            float fogF,float cloudF){
        float sf=Float.isNaN(stormF)?0f:stormF;
        float ff=Float.isNaN(fogF)?0f:fogF;
        float cf=Float.isNaN(cloudF)?0f:cloudF;
        // hysteresis hanya di perbatasan genus tetangga:
        // bertahan lebih mudah (ambang-h), naik dari genus
        // tepat di bawahnya lebih sulit (ambang+h), lompat
        // jauh (badai datang) memakai ambang polos
        if(sf>0.25f+(prev==4?-0.06f:prev==3?0.06f:0f))return 4;
        if(ff>0.45f+(prev==3?-0.06f:prev==2?0.06f:0f)
                ||cf>0.68f+(prev==3?-0.06f:prev==2?0.06f:0f))
            return 3;
        if(cf>0.40f+(prev==2?-0.06f:prev==1?0.06f:0f))return 2;
        if(cf>0.20f+(prev==1?-0.06f:prev==0?0.06f:0f))return 1;
        return 0;
    }
    /** Cap cache plate bersama detail437+445. Normal
     *  26 plate/52 MiB: set per frame +-16 plate + bucket
     *  tetangga (jam berikut/angin lama) tertahan, tidak
     *  thrash. Saver: 20/40 MiB, set per frame juga
     *  dikurangi tier kualitas jadi tetap muat. */
    public static int plateCacheCount447(float saver){
        // v4.0.53 cache TIDAK menyusut saat saver: working
        // set Mercusuar malam ~23 plate/46 MiB melebihi cap
        // saver lama 24/40 MiB = evict plate yang masih
        // dipakai, decode ulang churn permanen persis saat
        // CPU di-throttle (flicker/dim/freeze saver).
        // Memori sudah resident; menyusut hanya merugikan.
        return 32;
    }
    public static long plateCacheBytes447(float saver){
        return 52L*1024L*1024L;
    }
    /** Alpha plate sekunder menurut saver terhaluskan:
     *  penuh di saver<=0,30, nol di >=0,45 (fade, bukan
     *  hilang mendadak saat penghemat baterai hidup). */
    public static float saverSecondaryAlpha447(float saver){
        float s=Float.isNaN(saver)?0f
            :Math.max(0f,Math.min(1f,saver));
        float u=Math.max(0f,Math.min(1f,(s-0.30f)/0.15f));
        return 1f-u*u*(3f-2f*u);
    }
    /** Kunci cache ekspansi lengkap termasuk qualityTier:
     *  entry bucket lain tidak pernah cocok (anti sisa lama
     *  saat scrub/rapid scene-switch). */
    public static long expansionCacheKey445(int sceneId,int w,int h,
            int seasonBucket,int timeBucket,int eventBucket,
            int weatherBucket,int densityBucket,int resolutionScale,
            int qualityTier){
        long k=1469598103934665603L;
        int[] v={sceneId,w,h,seasonBucket,timeBucket,eventBucket,
            weatherBucket,densityBucket,resolutionScale,qualityTier};
        for(int x:v){ k^=(x&0xffffffffL); k*=1099511628211L; }
        return k;
    }
    /** Bucket dekad fenologi 0..35 dari hari-ke-tahun. */
    public static int dekadBucket445(int dayOfYear){
        int d=Math.max(1,Math.min(366,dayOfYear));
        return Math.min(35,(d-1)/10);
    }

    // ===== v4.0.49 semu kotak langit: mask feather plate =====
    // Akar kotak samar screenshot Wahyu: plate detail437/445
    // dipotong clipOutRect/clipRect BERTEPI KERAS (Korea rect
    // menara x0,50-0,76/y0-0,72 + rect vegetasi x0-0,46/
    // y0,58-0,80; Mercusuar clip y0,60 + dua rect landmark).
    // Alpha plate berhenti mendadak di garis lurus itu =
    // blok samar persegi. Sekarang mask feather ini DIBAKAR
    // ke alpha bitmap saat decode async (sekali, bukan per
    // frame, tanpa saveLayer): alpha nol di dalam zona
    // landmark, naik smoothstep di pita feather di luarnya,
    // jadi tidak ada tepi lurus yang bisa terbaca. Bounds,
    // blend, dan mask plate lama/baru saat crossfade bucket
    // identik karena semua plate sekelas memakai mask sama.
    /** Kelas mask plate: 0 bukan plate, 1 Korea, 2 Mercusuar,
     *  3 langit/awan (feather semua tepi bitmap). */
    public static int plateMaskKind449(String path){
        if(path==null)return 0;
        if(!path.startsWith("detail437/")
                &&!path.startsWith("detail445/"))return 0;
        String n=path.substring(path.indexOf('/')+1);
        if(n.startsWith("korea-"))return 1;
        if(n.startsWith("mercusuar-"))return 2;
        if(n.startsWith("cloud-")||n.startsWith("sky-"))return 3;
        return 0;
    }
    private static float smooth01_449(float t){
        t=Math.max(0f,Math.min(1f,t));
        return t*t*(3f-2f*t);
    }
    /** Faktor alpha 0..1 di luar rect terlarang: 0 di dalam
     *  rect, 1 sejauh pita feather (0,055 lebar / 0,032
     *  tinggi) dari tepi rect, smoothstep di antaranya. */
    public static float featherRect449(float u,float v,
            float x0,float y0,float x1,float y1){
        float dx=Math.max(x0-u,Math.max(0f,u-x1));
        float dy=Math.max(y0-v,Math.max(0f,v-y1));
        if(dx<=0f&&dy<=0f)return 0f;
        // v4.0.53: mayoritas piksel jauh dari rect; d2>=1
        // langsung penuh tanpa sqrt per piksel saat decode
        float d2=(dx/0.16f)*(dx/0.16f)
            +(dy/0.055f)*(dy/0.055f);
        if(d2>=1f)return 1f;
        return smooth01_449((float)Math.sqrt(d2));
    }
    /** Mask alpha plate di titik ternormalisasi (u,v) 0..1. */
    public static float plateMask449(int kind,float u,float v){
        if(kind==1){ // Korea: profil VERTIKAL murni.
            // v4.0.56 audit kotak malam (debug outline):
            // satu-satunya bounds yang persis kolom Wahyu
            // x0,66-0,94 adalah rect landmark lama. Walau
            // feather-nya smoothstep, mask tetap fungsi x:
            // di tepi atas konten plate y0,547 wash kolom
            // menara 0,30 vs kiri 0,75, dan tepi kanan
            // x0,94 wash naik lagi = batas kolom yang bisa
            // terbaca naik dari belakang Namsan. Sekarang
            // mask TIDAK bergantung x sama sekali: penuh
            // di langit (v<=0,50), turun smoothstep ke
            // lantai 0,30 di zona landmark/daratan
            // (0,62-0,84, wash menyambung tapi detail
            // tidak menimpa menara/apartemen), naik lagi
            // penuh di foreground bawah (v>=0,90). Tidak
            // ada batas vertikal yang bisa terbentuk.
            float down=smooth01_449((v-0.50f)/0.12f);
            float up=smooth01_449((v-0.84f)/0.06f);
            return 1f-0.70f*down*(1f-up);
        }
        if(kind==2){ // Mercusuar: daratan + badan/rumah
            float land=smooth01_449((v-0.565f)/0.07f);
            return land*Math.min(
                featherRect449(u,v,0.495f,0.60f,0.670f,0.715f),
                featherRect449(u,v,0.635f,0.555f,0.850f,0.680f));
        }
        if(kind==3){ // langit/awan: semua tepi pudar.
            // v4.0.55 tepi bawah KONTEN plate langit ada di
            // y~0,50-0,629 (bukan tepi bitmap y=1): mask lama
            // ey=min(v,1-v) masih 1,0 di sana sehingga alpha
            // plate berhenti mendadak = seam horizontal di
            // langit malam. Sekarang alpha dipaksa nol
            // smoothstep 0,535->0,645, sebelum konten habis.
            // v4.0.56 feather tepi kiri/kanan/atas cukup
            // 0,02: overscan dst plate 0,018w + sway di
            // dalam overscan membuat tepi bitmap tidak
            // pernah masuk layar. Feather lama 0,10/0,06
            // justru menggambar gradien kolom di tepi
            // layar (x0,90-1,0 di belakang Namsan) dan
            // pita atas langit. Feather bawah tetap
            // lebar: tepi konten y0,629 ada di layar.
            float ex=Math.min(u,1f-u);
            float top=smooth01_449(v/0.02f);
            float bot=smooth01_449((0.645f-v)/0.11f);
            return smooth01_449(ex/0.02f)*top*bot;
        }
        return 1f;
    }
    // ===== v4.0.51 langit gradien + pesawat 60 fps aman =====
    // Wahyu menerima v4.0.50 ~188 MB (Opsi A) dengan kompromi
    // Opsi C: layer langit/gradien tidak dikompres agresif.
    // 38 plate langit (sky-moon + cloud genus detail445/437)
    // di-encode ulang dari asli 2160 lossless ke 1080 q95
    // alpha_quality 100 (plate daratan tetap q88): total aset
    // 186,3 -> 192,4 MB, tetap di bawah 200 MB. Gradasi langit
    // kode tetap 129 stop kubik + deband noise statis.
    /** Target frame v4.0.51: dasar aman 30 fps rata, naik
     *  60 fps hanya bila terbukti muat (draw EMA < 7 ms
     *  berkelanjutan 6 dtk, saver rendah, bukan power-save,
     *  thermal di bawah MODERATE). Turun halus ke 30 bila
     *  power-save / saver >= 0,45 / thermal >= SEVERE /
     *  draw EMA > 14 ms berkelanjutan 2,5 dtk. Hysteresis +
     *  dwell mencegah bolak-balik 60<->30 (judder/dim);
     *  deadline pacing tidak direset pemanggil saat transisi.
     *  thermalStatus = PowerManager THERMAL_STATUS_* (0..6),
     *  -1 = tidak diketahui (dianggap aman). */
    public static long frameTarget451(long currentNs,float saver,
            boolean powerSave,int thermalStatus,double drawEmaMs,
            long dwellMs){
        final long T60=16_666_667L, T30=33_333_333L;
        float sv=Float.isNaN(saver)?0f
            :Math.max(0f,Math.min(1f,saver));
        boolean hardLimit=powerSave||sv>=0.45f||thermalStatus>=3;
        if(hardLimit)return T30;
        boolean at60=currentNs>0&&currentNs<=T60;
        if(at60){
            // v4.0.53 audit flicker/dim/freeze: EMA draw hanya
            // mengukur CPU recording+unlock, BUKAN antrean GPU
            // belasan plate full-screen. Ambang diperketat:
            // turun ke 30 lebih cepat (EMA>11 ms, dwell 1,2 dtk
            // EMA tinggi berkelanjutan dari pemanggil) sebelum
            // antrean GPU/thermal terasa judder+dim.
            if(drawEmaMs>11.0&&dwellMs>=1200)return T30;
            if((sv>=0.30f||thermalStatus==2)&&dwellMs>=2500)
                return T30;
            return T60;
        }
        // dari 30: naik hanya bila jelas longgar + stabil lama
        // (dwell = lama EMA rendah berkelanjutan, bukan lama
        // di 30; saver harus benar-benar rendah)
        if(sv<0.05f&&thermalStatus<1&&drawEmaMs>0
                &&drawEmaMs<4.5&&dwellMs>=15000)return T60; // v4.0.54 lebih ketat
        return T30;
    }
    // ===== v4.0.53 audit flicker/dim/freeze menyeluruh =====
    /** EMA periode vsync yang tidak macet saat refresh-rate
     *  TURUN (120->60 Hz penghemat baterai OriginOS): delta
     *  besar yang konsisten 4x berurutan = refresh-rate baru,
     *  snap EMA ke delta itu. Dulu syarat d<ema*1,5 membuat
     *  EMA 8,33 ms macet permanen di layar 60 Hz: toleransi
     *  due separuh, frame gampang lewat satu vsync = celah
     *  33-50 ms sporadis terasa flicker/patah. Delta jank
     *  tunggal (streak<4) tetap tidak mencemari EMA. */
    public static double vsyncEma453(double emaNs,long deltaNs,
            int bigStreak){
        if(deltaNs<=4_000_000L||deltaNs>=40_000_000L)
            return emaNs;
        if(!Double.isFinite(emaNs)||emaNs<=0)return deltaNs;
        if(deltaNs>emaNs*1.5)
            return bigStreak>=4?deltaNs:emaNs;
        return emaNs*0.85+deltaNs*0.15;
    }
    /** Target frame dikuantisasi ke kelipatan vsync (ceil,
     *  tidak pernah lebih cepat dari target): interval antar
     *  frame RATA, bukan hanya rata-rata fps rata. 60 fps di
     *  90 Hz dulu berpola 11/22 ms (judder), sekarang 2 vsync
     *  = 45 fps rata; 30 fps di 144 Hz jadi 5 vsync rata. */
    public static long quantizeFrameTarget453(long targetNs,
            long vsyncNs){
        if(targetNs<=0||vsyncNs<=0)return targetNs;
        // toleransi 5% vsync: 16.666.667 di 120 Hz = 2 vsync
        // persis, bukan naik 3 karena selisih 1 ns
        long steps=Math.max(1L,
            (targetNs-vsyncNs/20L+vsyncNs-1L)/vsyncNs);
        return steps*vsyncNs;
    }
    /** Saver efektif renderer: thermal ikut menurunkan tier
     *  kualitas (plate sekunder/rich/cache), bukan hanya fps.
     *  Dulu HP panas = fps turun tetapi beban per frame tetap
     *  penuh, throttle makin dalam = freeze/dim berulang. */
    public static float effectiveSaver453(float batterySaver,
            int thermalStatus,boolean powerSave){
        float s=Float.isNaN(batterySaver)?0f
            :Math.max(0f,Math.min(1f,batterySaver));
        if(powerSave)s=Math.max(s,0.55f);
        if(thermalStatus>=3)s=Math.max(s,0.55f);
        else if(thermalStatus==2)s=Math.max(s,0.35f);
        return s;
    }
    /** Plate alpha <=5 tidak terlihat tetapi tetap membayar
     *  satu pass blend full-screen; lewati gambarnya (decode
     *  tetap di-prefetch pemanggil supaya siap saat naik). */
    public static boolean plateAlphaVisible453(int alpha){
        return alpha>2; // v4.0.55 muncul dari alpha 3, bukan pop di 6
    }
    /** Tugas decode plate basi (bucket scrub lama yang sudah
     *  tidak diminta frame mana pun >800 ms) dibuang sebelum
     *  decode: antrean FIFO lama membakar CPU saver untuk
     *  plate yang tidak akan tampil, plate yang dibutuhkan
     *  menunggu di belakangnya = pop/freeze. */
    public static boolean decodeStale453(long lastWantedMs,
            long nowMs){
        return lastWantedMs>0&&nowMs-lastWantedMs>800L;
    }
    /** deltaTime pesawat ter-clamp <= 0,05 dtk: hitch decode
     *  plate / frame-drop / transisi 60<->30 tidak membuat
     *  pesawat + contrail teleport; jam mundur = diam. */
    public static long aircraftDt451(long prevFrameMs,long nowMs){
        if(prevFrameMs<=0)return 0L;
        long dt=nowMs-prevFrameMs;
        if(dt<0)return 0L;
        return Math.min(50L,dt);
    }
    /** Jam pesawat terpisah dari decode/crossfade plate:
     *  maju sebesar dt ter-clamp tiap frame yang benar-benar
     *  digambar, jadi kecepatan pesawat sama di 30 maupun
     *  60 fps dan tidak terpengaruh antrean decode. Resync
     *  ke waktu dinding bila drift > 2 dtk (tidur/scrub/
     *  ganti scene) supaya lintasan tetap jujur. */
    public static long aircraftClock451(long prevClockMs,
            long prevFrameMs,long nowMs){
        if(prevClockMs<=0||prevFrameMs<=0)return nowMs;
        if(Math.abs(nowMs-prevClockMs)>2000L)return nowMs;
        return prevClockMs+aircraftDt451(prevFrameMs,nowMs);
    }
    /** Kunci cache plate langit lengkap: bucket jam, cuaca,
     *  angin, bulan, skala decode, dan tier kualitas ikut,
     *  jadi plate langit lama tidak nyangkut/tertukar saat
     *  scrub jam/cuaca atau tier saver berubah. */
    public static long skyPlateCacheKey451(int sceneId,int w,int h,
            int hourBucket,int weatherBucket,int windBucket,
            int moonBucket,int scaleBucket,int qualityTier){
        long k=1469598103934665603L;
        int[] v={sceneId,w,h,hourBucket,weatherBucket,windBucket,
            moonBucket,scaleBucket,qualityTier};
        for(int x:v){ k^=(x&0xffffffffL); k*=1099511628211L; }
        return k;
    }


    // ===== v4.0.54 audit lanjutan flicker masih di HP =====
    /** Crop vertikal plate (v0,v1 ternormalisasi): alpha
     *  plate daratan terbukti nol di atas y0,547 dan plate
     *  langit nol di bawah y0,629 (audit 328 plate), tetapi
     *  dulu semua digambar full-screen = 12-25 blend
     *  full-screen/frame membebani GPU OriginOS (panas,
     *  throttle, pacing goyang = flicker/dim). Crop dengan
     *  margin aman memotong ~45% fill tiap plate tanpa
     *  mengubah satu piksel terlihat. */
    public static float plateCropTop454(String name){
        if(name==null)return 0f;
        if(name.startsWith("korea-")||name.startsWith("mercusuar-"))
            return 0.50f; // margin 0,047 dari alpha-nol 0,547
        return 0f;
    }
    public static float plateCropBottom454(String name){
        if(name==null)return 1f;
        if(name.startsWith("cloud-")||name.startsWith("sky-"))
            return 0.68f; // margin 0,051 dari alpha-nol 0,629
        return 1f;
    }
    /** Crossfade bucket plate diskrit (cuaca/bulan/angin/
     *  dekad/event): smoothstep 1,4 dtk. Dulu bucket baru
     *  fade-in sendirian sesudah bucket lama hilang =
     *  denyut terang-redup. Sekarang lama memudar keluar
     *  bersamaan baru masuk, total alpha tetap. */
    public static float plateCrossfade454(long ageMs){
        if(ageMs<0)return 1f;
        float u=Math.max(0f,Math.min(1f,ageMs/1400f));
        return u*u*(3f-2f*u);
    }
    /** Vote frame-rate dengan hysteresis waktu: turun ke
     *  30 hanya saver keras berkelanjutan 3 dtk, naik ke
     *  60 hanya bebas saver 10 dtk. Dulu vote berubah
     *  seketika tiap saver/thermal berayun di ambang =
     *  panel LTPO ganti refresh-rate berulang (dim
     *  melangkah). prevVote<=0 = belum vote. */
    /** Cooldown promosi 60 sesudah demosi EMA: ping-pong
     *  60<->30 tiap ~15 dtk (EMA CPU tidak mengukur antrean
     *  GPU) adalah flicker periodik. Demosi ke-1 jeda
     *  60 dtk, ke-2 5 mnt, ke-3 latch 30 sampai surface/
     *  visibilitas berubah (-1). */
    public static long promoteCooldown454(int demoteCount){
        if(demoteCount<=0)return 0L;
        if(demoteCount==1)return 60_000L;
        if(demoteCount==2)return 300_000L;
        return -1L;
    }
    public static float voteFps454(float prevVote,
            boolean hardSaver,long hardForMs,long clearForMs){
        // v4.0.55 vote TETAP 60: turun vote 60->30 saat
        // saver membuat panel LTPO vivo berganti refresh
        // = brightness melangkah (dim) walau gambar tetap
        // 30 fps rata di dalamnya. Hemat dari pacing 30 +
        // tier kualitas, bukan dari vote panel.
        return 60f;
    }
}
