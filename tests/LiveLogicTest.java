import id.wahyu.sailfishwallpaper.LiveLogic;
import id.wahyu.sailfishwallpaper.LiveState;
import id.wahyu.sailfishwallpaper.AstroOffline;
import id.wahyu.sailfishwallpaper.LiveSchema;

/** Uji otomatis logika murni mesin live (v3.5.4). Tanpa Android,
 *  tanpa framework: assert sederhana, keluar !=0 bila ada yang gagal.
 *  Dijalankan run-tests.sh dan otomatis sebelum build APK. */
public final class LiveLogicTest {
    private static int checks=0, failures=0;
    private static void eq(Object want,Object got,String name){
        checks++;
        if(want==null?got!=null:!want.equals(got)){
            failures++;
            System.out.println("GAGAL "+name+": mau="+want+" dapat="+got);
        }
    }
    private static void near(double want,double got,double eps,String name){
        checks++;
        if(Math.abs(want-got)>eps){
            failures++;
            System.out.println("GAGAL "+name+": mau="+want+" dapat="+got);
        }
    }
    private static void isTrue(boolean cond,String name){
        checks++;
        if(!cond){ failures++; System.out.println("GAGAL "+name); }
    }

    public static void main(String[] args){
        // Musim: Korea/Jepang 4 musim, sakura semi bukan salju
        eq("spring",LiveLogic.seasonKey(37.5,4),"semi Korea April");
        eq("summer",LiveLogic.seasonKey(35.6,7),"panas Jepang Juli");
        eq("autumn",LiveLogic.seasonKey(37.5,10),"gugur Oktober");
        eq("winter",LiveLogic.seasonKey(37.5,12),"dingin Desember");
        eq("winter",LiveLogic.seasonKey(37.5,1),"dingin Januari");
        eq("rainy",LiveLogic.seasonKey(-7.0,1),"Jawa hujan Januari");
        eq("dry",LiveLogic.seasonKey(-7.0,7),"Jawa kemarau Juli");
        eq("summer",LiveLogic.seasonKey(-33.8,12),"selatan Desember panas");
        eq("winter",LiveLogic.seasonKey(-33.8,7),"selatan Juli dingin");

        // Simbol MET -> WMO
        eq(0,LiveLogic.metSymbolToWmo("clearsky_day"),"MET cerah");
        eq(2,LiveLogic.metSymbolToWmo("partlycloudy_night"),"MET sebagian");
        eq(45,LiveLogic.metSymbolToWmo("fog"),"MET kabut");
        eq(95,LiveLogic.metSymbolToWmo("heavyrainandthunder"),"MET badai");
        eq(75,LiveLogic.metSymbolToWmo("heavysnow"),"MET salju lebat");
        eq(82,LiveLogic.metSymbolToWmo("heavyrain"),"MET hujan lebat");
        eq(61,LiveLogic.metSymbolToWmo("lightrain"),"MET hujan ringan");
        eq(3,LiveLogic.metSymbolToWmo(null),"MET null");
        eq(3,LiveLogic.metSymbolToWmo("aneh"),"MET tak dikenal");

        // Kasagumo: tidak saat hujan/badai, penuh sesudah reda, memudar
        near(1.0,LiveLogic.kasagumoAlpha(30,false,60,40,1),0.001,"kasagumo penuh");
        near(1.0,LiveLogic.kasagumoAlpha(120,false,60,40,1),0.001,"kasagumo 120");
        near(0.675,LiveLogic.kasagumoAlpha(150,false,60,40,1),0.001,"kasagumo memudar");
        near(0.0,LiveLogic.kasagumoAlpha(240,false,60,40,1),0.001,"kasagumo hilang");
        near(0.0,LiveLogic.kasagumoAlpha(30,true,90,90,63),0.001,"kasagumo saat hujan");
        near(0.0,LiveLogic.kasagumoAlpha(30,false,90,90,95),0.001,"kasagumo badai");
        near(0.65,LiveLogic.kasagumoAlpha(-1,false,80,70,2),0.001,"kasagumo lembap");
        near(0.0,LiveLogic.kasagumoAlpha(-1,false,80,100,3),0.001,"kasagumo mendung pekat");

        isTrue(LiveLogic.isRainingCode(63)&&LiveLogic.isRainingCode(95)
            &&!LiveLogic.isRainingCode(71),"kode hujan");
        isTrue(LiveLogic.isSnowCode(73)&&!LiveLogic.isSnowCode(63),"kode salju");

        // Backoff gagal beruntun
        eq(15,LiveLogic.backoffMinutes(0),"backoff 0");
        eq(30,LiveLogic.backoffMinutes(1),"backoff 1");
        eq(60,LiveLogic.backoffMinutes(2),"backoff 2");
        eq(120,LiveLogic.backoffMinutes(3),"backoff 3");
        eq(120,LiveLogic.backoffMinutes(9),"backoff cap");

        // Kesegaran + hemat baterai layar mati
        long now=1_000_000_000L;
        eq(10L,LiveLogic.ageMinutes(now-10*60000L,now),"umur 10 mnt");
        isTrue(LiveLogic.isStale(0,now,10),"belum ada data = basi");
        isTrue(!LiveLogic.isStale(now-5*60000L,now,10),"5 mnt segar");
        isTrue(LiveLogic.shouldSkipNetwork(false,10,5),"layar mati data segar skip");
        isTrue(!LiveLogic.shouldSkipNetwork(true,10,5),"layar nyala refresh");
        isTrue(!LiveLogic.shouldSkipNetwork(false,90,5),"layar mati cuaca basi refresh");
        isTrue(!LiveLogic.shouldSkipNetwork(false,10,30),"layar mati pesawat basi refresh");

        // Sanitasi rentang
        near(60,LiveLogic.sanitizeTemp(999),0.001,"suhu dijepit atas");
        near(-60,LiveLogic.sanitizeTemp(-999),0.001,"suhu dijepit bawah");
        near(5,LiveLogic.sanitizeTemp(Double.NaN),0.001,"suhu NaN cadangan");
        near(250,LiveLogic.sanitizeWind(9999),0.001,"angin dijepit");
        near(10,LiveLogic.sanitizeWindDir(370),0.001,"arah angin bungkus");
        near(350,LiveLogic.sanitizeWindDir(-10),0.001,"arah angin negatif");
        eq(-1,LiveLogic.sanitizePercent(-1),"awan belum ada data");
        eq(100,LiveLogic.sanitizePercent(140),"awan dijepit");
        eq(-1,LiveLogic.sanitizeMinuteOfDay(1440),"menit hari tak valid");
        eq(425,LiveLogic.sanitizeMinuteOfDay(425),"menit terbit valid");

        // Snapshot encode/decode bolak-balik (cache cadangan)
        LiveState s=new LiveState(2,12.5,40,10,20,30,8.0,270.0,14.0,
            65,4.0,18.0,3.0,42,55,0.0,0.8f,45,425,1010,true,
            36.97,127.54,"Daeso · Eumseong","KR",
            "KAL901",90f,10000f,now-5*60000L,now-10*60000L,"Open-Meteo");
        LiveState d=LiveState.decode(s.encode());
        isTrue(d!=null,"decode tidak null");
        if(d!=null){
            eq(2,d.code,"decode code");
            near(12.5,d.temp,0.0001,"decode temp");
            eq("Daeso · Eumseong",d.place,"decode place");
            eq("KAL901",d.flightCallsign,"decode pesawat");
            eq(now-10*60000L,d.weatherAt,"decode weatherAt");
            eq(10L,d.weatherAgeMinutes(now),"umur snapshot");
            isTrue(d.flightFresh(now),"pesawat segar");
            isTrue(!d.flightFresh(now+30*60000L),"pesawat basi");
        }
        isTrue(LiveState.decode("rusak")==null,"decode rusak null");
        isTrue(LiveState.decode("")==null,"decode kosong null");
        isTrue(LiveState.decode(null)==null,"decode null null");

        // v3.5.5 label panel status
        eq("belum ada data",LiveLogic.ageLabel(0,now),"umur kosong");
        eq("baru saja",LiveLogic.ageLabel(now-30000L,now),"umur baru");
        eq("10 mnt lalu",LiveLogic.ageLabel(now-10*60000L,now),"umur menit");
        eq("2 jam lalu",LiveLogic.ageLabel(now-120*60000L,now),"umur jam pas");
        eq("2 jam 5 mnt lalu",LiveLogic.ageLabel(now-125*60000L,now),"umur jam menit");
        eq("kosong",LiveLogic.freshnessLabel(0,now),"segar kosong");
        eq("segar",LiveLogic.freshnessLabel(now-10*60000L,now),"segar");
        eq("cukup",LiveLogic.freshnessLabel(now-60*60000L,now),"cukup");
        eq("basi",LiveLogic.freshnessLabel(now-300*60000L,now),"basi");
        eq("U",LiveLogic.compassLabel(0),"kompas utara");
        eq("T",LiveLogic.compassLabel(90),"kompas timur");
        eq("B",LiveLogic.compassLabel(270),"kompas barat");
        eq("BL",LiveLogic.compassLabel(-45),"kompas negatif");
        eq("07:05",LiveLogic.minuteLabel(425),"menit label");
        eq("-",LiveLogic.minuteLabel(-1),"menit label kosong");

        // v3.5.7 sumber tambahan + merek
        eq("cerah",LiveLogic.jmaClass(100),"jma cerah");
        eq("mendung",LiveLogic.jmaClass(201),"jma mendung");
        eq("hujan",LiveLogic.jmaClass(313),"jma hujan");
        eq("salju",LiveLogic.jmaClass(402),"jma salju");
        eq("tidak tahu",LiveLogic.jmaClass(0),"jma kosong");
        near(2438.4,LiveLogic.feetToMeters(8000),0.1,"kaki ke meter");
        near(-1,LiveLogic.feetToMeters(0),0.001,"kaki kosong");
        eq("Seollal",LiveLogic.holidayVisualName("Lunar New Year"),"libur seollal");
        eq("Natal",LiveLogic.holidayVisualName("Christmas Day"),"libur natal");
        eq("Tahun Baru",LiveLogic.holidayVisualName("New Year's Day"),"libur tahun baru");
        // v3.6.1 kalender per scene Korea/Jepang/Mercusuar
        eq("spring",LiveLogic.sceneSeasonKey("JP",-7.0,4),"scene JP semi walau HP tropis");
        eq("winter",LiveLogic.sceneSeasonKey("KR",-33.8,12),"scene KR dingin Desember walau HP selatan");
        eq("summer",LiveLogic.sceneSeasonKey("JP",37.5,7),"scene JP panas Juli");
        eq("autumn",LiveLogic.sceneSeasonKey("KR",37.5,10),"scene KR gugur Oktober");
        eq("rainy",LiveLogic.sceneSeasonKey("OTHER",-7.0,1),"mercusuar hujan lokasi asli");
        eq("summer",LiveLogic.sceneSeasonKey("OTHER",-33.8,12),"mercusuar selatan panas");
        eq("Asia/Seoul",LiveLogic.sceneTimeZoneId("KR"),"zona KR");
        eq("Asia/Tokyo",LiveLogic.sceneTimeZoneId("JP"),"zona JP");
        eq(null,LiveLogic.sceneTimeZoneId("OTHER"),"zona mercusuar perangkat");
        eq("Seollal",LiveLogic.holidayTableName("KR",2026,2,17),"tabel Seollal");
        eq("Chuseok",LiveLogic.holidayTableName("KR",2026,9,25),"tabel Chuseok");
        eq("Hari Anak",LiveLogic.holidayTableName("KR",2026,5,5),"tabel Hari Anak KR");
        eq("Golden Week",LiveLogic.holidayTableName("JP",2026,5,5),"tabel Golden Week JP");
        eq("Setsubun",LiveLogic.holidayTableName("JP",2026,2,3),"tabel Setsubun");
        eq("Obon",LiveLogic.holidayTableName("JP",2026,8,15),"tabel Obon");
        eq(null,LiveLogic.holidayTableName("KR",2026,2,3),"Setsubun bukan KR");
        eq(null,LiveLogic.holidayTableName("JP",2026,8,17),"Obon selesai 16");
        eq(null,LiveLogic.holidayTableName("OTHER",2026,1,1),"mercusuar tanpa hari besar KR/JP");
        eq("Golden Week",LiveLogic.holidayVisualNameFor("JP","Children's Day"),"live Children JP Golden Week");
        eq("Hari Anak",LiveLogic.holidayVisualNameFor("KR","Children's Day"),"live Children KR Hari Anak");
        eq("Gwangbokjeol",LiveLogic.holidayVisualNameFor("KR","Liberation Day"),"live Liberation KR");
        eq("Seollal",LiveLogic.holidayVisualNameFor("KR","Lunar New Year"),"live Seollal KR");
        eq("samsung",LiveLogic.brandFamily("samsung","samsung"),"merek samsung");
        eq("vivo",LiveLogic.brandFamily("vivo","iQOO"),"merek vivo iqoo");
        eq("lain",LiveLogic.brandFamily("Google","Pixel"),"merek lain");


        // v3.5.9 adapter provider alternatif + TTL + NOAA area
        eq(0,LiveLogic.visualCrossingIconToWmo("clear-day"),"vc cerah");
        eq(95,LiveLogic.visualCrossingIconToWmo("thunder-rain"),"vc petir");
        eq(73,LiveLogic.visualCrossingIconToWmo("snow"),"vc salju");
        eq(0,LiveLogic.tomorrowCodeToWmo(1000),"tomorrow cerah");
        eq(65,LiveLogic.tomorrowCodeToWmo(4201),"tomorrow hujan lebat");
        eq(95,LiveLogic.tomorrowCodeToWmo(8000),"tomorrow badai");
        eq(0,LiveLogic.weatherApiCodeToWmo(1000),"wapi cerah");
        eq(63,LiveLogic.weatherApiCodeToWmo(1189),"wapi hujan");
        eq(95,LiveLogic.weatherApiCodeToWmo(1276),"wapi badai");
        eq(0,LiveLogic.accuWeatherIconToWmo(1),"accu cerah");
        eq(45,LiveLogic.accuWeatherIconToWmo(11),"accu kabut");
        eq(95,LiveLogic.accuWeatherIconToWmo(15),"accu badai");
        eq(63,LiveLogic.noaaTextToWmo("Rain Showers"),"noaa hujan");
        eq(0,LiveLogic.noaaTextToWmo("Sunny"),"noaa cerah");
        eq(3,LiveLogic.noaaTextToWmo("Mostly Cloudy"),"noaa mendung");
        isTrue(LiveLogic.ttlFresh(now-5*60000L,now,10*60000L),"ttl segar");
        isTrue(!LiveLogic.ttlFresh(now-15*60000L,now,10*60000L),"ttl basi");
        isTrue(!LiveLogic.ttlFresh(0,now,10*60000L),"ttl kosong");
        isTrue(LiveLogic.inNoaaArea(40,-100),"noaa area AS");
        isTrue(!LiveLogic.inNoaaArea(36.97,127.54),"noaa bukan Korea");
        // v3.5.9 astronomi offline: twilight + ISS alt/az
        java.util.Calendar cal=java.util.Calendar.getInstance(
            java.util.TimeZone.getTimeZone("Asia/Seoul"));
        cal.set(2026,11,17,12,0,0);
        int civilDawn=AstroOffline.sunCrossingMinute(cal,36.97,127.54,-6,true);
        int civilDusk=AstroOffline.sunCrossingMinute(cal,36.97,127.54,-6,false);
        isTrue(civilDawn>300&&civilDawn<540,"twilight sipil fajar "+civilDawn);
        isTrue(civilDusk>900&&civilDusk<1200,"twilight sipil senja "+civilDusk);
        int astroDawn=AstroOffline.sunCrossingMinute(cal,36.97,127.54,-18,true);
        isTrue(astroDawn>=0&&astroDawn<civilDawn,"twilight astronomis lebih awal");
        double[] overhead=AstroOffline.satelliteAltAz(36.97,127.54,36.97,127.54,420);
        near(90,overhead[0],1.0,"ISS tepat di atas");
        double[] far=AstroOffline.satelliteAltAz(36.97,127.54,-36.97,-52.46,420);
        isTrue(far[0]<0,"ISS sisi berlawanan di bawah cakrawala");
        isTrue(AstroOffline.issLabel(36.97,127.54,36.97,127.54,420,27600)
            .contains("di atas cakrawala"),"label ISS atas");


        // v3.5.9 circuit breaker + delta clamp + dead reckoning + skema
        isTrue(!LiveLogic.breakerOpen(2,now,now),"breaker 2 gagal tertutup");
        isTrue(LiveLogic.breakerOpen(3,now,now+10*60000L),"breaker 3 gagal terbuka");
        isTrue(!LiveLogic.breakerOpen(3,now,now+31*60000L),"breaker half-open sesudah cooldown");
        isTrue(LiveLogic.breakerOpen(6,now,now+120*60000L),"breaker cooldown berlipat");
        near(0.016,LiveLogic.clampDeltaSeconds(0),0.0001,"delta nol");
        near(0.25,LiveLogic.clampDeltaSeconds(60000),0.0001,"delta besar ter-clamp");
        near(0.016,LiveLogic.clampDeltaSeconds(16),0.0001,"delta normal");
        double[] dr=LiveLogic.deadReckon(36.97,127.54,90,900,3600);
        isTrue(dr[1]>137&&dr[1]<139,"dead reckoning timur "+dr[1]);
        near(36.97,dr[0],0.6,"dead reckoning lintang");
        LiveSchema.WeatherData wd=new LiveSchema.WeatherData(
            "Open-Meteo",2,999,true,140,-5,9999,370,50,now);
        near(60,wd.tempC,0.001,"skema cuaca suhu dijepit");
        eq(100,wd.cloudPct,"skema cuaca awan dijepit");
        isTrue(wd.fresh(now+5*60000L),"skema cuaca segar");
        LiveSchema.FlightData fd=new LiveSchema.FlightData(
            "KAL901","OpenSky","KR",90,10000,37.5,127,now);
        isTrue(fd.fresh(now+5*60000L),"skema pesawat segar");
        isTrue(!fd.fresh(now+30*60000L),"skema pesawat basi");
        LiveSchema.AstronomyData ad=new LiveSchema.AstronomyData(
            30,180,-10,90,1.25,425,1010,400,1040);
        isTrue(ad.sunUp()&&!ad.moonUp(),"skema astronomi naik/turun");
        near(0.25,ad.moonPhase,0.001,"skema fase bulan bungkus");

        // v3.6.0 audit: timestamp masa depan, NaN, date line
        isTrue(LiveLogic.ageMinutes(now+60*60000L,now)==Long.MAX_VALUE,
            "timestamp masa depan = basi");
        eq(0L,LiveLogic.ageMinutes(now+2*60000L,now),"skew 2 mnt ditoleransi");
        isTrue(!LiveLogic.ttlFresh(now+60*60000L,now,600000L),
            "ttl masa depan tidak segar");
        isTrue(LiveLogic.ttlFresh(now-60000L,now,600000L),"ttl segar normal");
        isTrue(!LiveLogic.breakerOpen(5,now+60*60000L,now),
            "breaker openedAt masa depan tidak mengunci");
        near(-179.0,LiveLogic.sanitizeLon(181.0),0.001,"bujur 181 wrap -179");
        near(179.0,LiveLogic.sanitizeLon(-181.0),0.001,"bujur -181 wrap 179");
        near(127.54,LiveLogic.sanitizeLon(Double.NaN),0.001,"bujur NaN fallback");
        eq("spring",LiveLogic.seasonKey(37.5,16),"bulan 16 dinormalkan April");
        eq("winter",LiveLogic.seasonKey(Double.NaN,1),"lintang NaN tidak crash");
        isTrue(LiveLogic.feetToMeters(Double.NaN)<0,"kaki NaN tidak diketahui");
        double[] drAudit=LiveLogic.deadReckon(0,179.9,90,360,3600);
        isTrue(drAudit[1]>-180&&drAudit[1]<180&&!Double.isNaN(drAudit[0]),
            "dead reckoning menyeberang date line");
        double[] dr2=LiveLogic.deadReckon(Double.NaN,Double.NaN,
            Double.NaN,Double.NaN,Double.NaN);
        isTrue(!Double.isNaN(dr2[0])&&!Double.isNaN(dr2[1]),
            "dead reckoning NaN aman");
        double[] aa=AstroOffline.satelliteAltAz(37,127,37,127,420);
        near(90.0,aa[0],0.01,"ISS tepat di atas kepala");
        isTrue(!Double.isNaN(AstroOffline.sunAltitudeDeg(now,
            Double.NaN,Double.NaN)),"alt matahari NaN aman");

        System.out.println("Uji LiveLogic/LiveState: "+checks+" pemeriksaan, "
            +failures+" gagal");
        if(failures>0)System.exit(1);
    }
}
