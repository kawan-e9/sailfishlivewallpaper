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

        // v3.9.4 fenologi daun per bulan kontinu
        float[] jan=LiveLogic.phenology(20), feb=LiveLogic.phenology(46);
        float[] apr=LiveLogic.phenology(105), may=LiveLogic.phenology(135);
        float[] jul=LiveLogic.phenology(209), sep=LiveLogic.phenology(258);
        float[] oct=LiveLogic.phenology(301), nov=LiveLogic.phenology(319);
        float[] dec=LiveLogic.phenology(349);
        isTrue(jan[8]>0.9f&&jan[1]==0f,"Jan gundul belum mekar");
        isTrue(feb[0]>0.3f&&feb[1]<0.1f,"Feb kuncup keluar");
        isTrue(apr[1]>0.5f,"Apr mekar");
        isTrue(may[2]>0.3f&&may[3]>0.3f,"Mei kelopak gugur+daun muda");
        isTrue(jul[4]>0.9f&&jul[5]>0.9f,"Jul hijau pekat puncak panas");
        isTrue(sep[6]>0f&&sep[6]<oct[6],"warna gugur bertahap Sep<Okt");
        // v3.9.7 pertengahan Nov masih puncak gugur cantik,
        // guguran deras baru sesudahnya (akhir Nov)
        isTrue(nov[6]>0.9f&&nov[7]<0.5f,
            "pertengahan Nov puncak gugur, belum berguguran deras");
        isTrue(LiveLogic.phenology(335)[7]>0.5f,
            "akhir Nov daun banyak berguguran");
        isTrue(dec[8]>0.5f&&dec[4]==0f,"Des gundul lagi");
        float[] wApr=LiveLogic.phenologyWeights(apr);
        near(1.0,wApr[0]+wApr[1]+wApr[2]+wApr[3],0.001,"bobot sprite jumlah 1");
        isTrue(wApr[1]>wApr[0]&&wApr[1]>wApr[3],"Apr bobot semi terbesar");
        eq(105,LiveLogic.monthMidDoy(4),"tengah April");
        eq(209,LiveLogic.seasonDoy("summer"),"chip panas tanggal wakil");
        // v3.9.5 puncak panas rimbun beda September
        isTrue(LiveLogic.lushFactor(209)>0.9f,"Jul rimbun penuh");
        isTrue(LiveLogic.lushFactor(227)>0.9f,"Agu rimbun penuh");
        isTrue(LiveLogic.lushFactor(258)==0f,"Sep tidak rimbun lagi");
        isTrue(LiveLogic.lushFactor(166)<0.1f,"Jun daun masih membesar");
        isTrue(LiveLogic.yellowingFactor(209)==0f,"Jul belum menguning");
        isTrue(LiveLogic.yellowingFactor(258)>0.4f,"Sep menguning terasa");
        isTrue(LiveLogic.canopyScale(209)>1.10f,"tajuk Jul membesar");
        isTrue(LiveLogic.canopyScale(258)<1.0f,"tajuk Sep menyusut");
        float[] wJul=LiveLogic.phenologyWeights(jul);
        float[] wSep=LiveLogic.phenologyWeights(sep);
        isTrue(wJul[2]>0.95f,"Jul sprite panas dominan");
        isTrue(wSep[3]>0.32f&&wSep[2]<0.70f,
            "Sep peralihan gugur, bukan panas penuh");
        isTrue(sep[6]>0.2f,"Sep warna gugur sudah terasa");
        // v3.9.7 puncak gugur akhir Okt-pertengahan Nov
        isTrue(LiveLogic.autumnPeakFactor(258)==0f,
            "Sep belum puncak gugur");
        isTrue(LiveLogic.autumnPeakFactor(288)>0.35f
            &&LiveLogic.autumnPeakFactor(288)<0.75f,
            "pertengahan Okt puncak gugur sedang naik");
        isTrue(LiveLogic.autumnPeakFactor(301)>0.9f,
            "akhir Okt puncak gugur penuh");
        isTrue(LiveLogic.autumnPeakFactor(319)>0.9f,
            "pertengahan Nov masih puncak gugur penuh");
        isTrue(LiveLogic.autumnPeakFactor(349)==0f,
            "Des puncak gugur selesai");
        isTrue(oct[6]>0.9f&&oct[7]<0.1f,
            "akhir Okt warna penuh, belum berguguran");
        isTrue(LiveLogic.canopyScale(301)>1.08f,
            "tajuk akhir Okt membesar rimbun");
        isTrue(LiveLogic.canopyScale(319)>1.08f,
            "tajuk pertengahan Nov tetap rimbun");
        isTrue(LiveLogic.yellowingFactor(319)<0.1f,
            "pertengahan Nov bukan menguning lagi, sudah puncak");
        // v3.9.7 goyangan lampion kotak Seollal kena angin
        double swayCalm=Math.abs(
            LiveLogic.squareLanternSwayDeg(123456L,0.0,0.0,0));
        double swayWind=Math.abs(
            LiveLogic.squareLanternSwayDeg(123456L,1.0,1.0,0));
        isTrue(swayCalm<1.6,"lampion tenang hampir diam");
        isTrue(swayWind>swayCalm,"lampion berangin goyang terasa");
        isTrue(LiveLogic.squareLanternSwayDeg(0L,1.0,1.0,1)
            >LiveLogic.squareLanternSwayDeg(0L,1.0,-1.0,1),
            "lampion miring mengikuti arah angin");
        isTrue(Math.abs(LiveLogic.squareLanternSwayDeg(
            987654L,1.0,1.0,2))<9.0,"goyangan lampion tetap dikit");
        // v3.9.7 flypast jet Gwangbokjeol 15 Agustus 10.00
        near(0.0,LiveLogic.gwangbokJetProgress(8,15,10.0,false,0L),
            0.001,"jet mulai tepat 10.00 15 Agustus");
        near(0.5,LiveLogic.gwangbokJetProgress(8,15,10.0+1.0/60,
            false,0L),0.001,"jet tengah langit 10.01");
        isTrue(LiveLogic.gwangbokJetProgress(8,15,9.99,false,0L)<0,
            "sebelum 10.00 jet belum keluar");
        isTrue(LiveLogic.gwangbokJetProgress(8,15,10.04,false,0L)<0,
            "sesudah 10.02 flypast selesai");
        isTrue(LiveLogic.gwangbokJetProgress(8,14,10.0,false,0L)<0,
            "14 Agustus tidak ada flypast");
        isTrue(LiveLogic.gwangbokJetProgress(3,1,10.0,false,0L)<0,
            "Samiljeol tidak ada flypast jet");
        near(0.5,LiveLogic.gwangbokJetProgress(8,15,10.0,true,12000L),
            0.001,"simulasi Gwangbokjeol flypast berputar");
        isTrue(LiveLogic.gwangbokJetProgress(8,15,12.0,true,12000L)<0,
            "simulasi jam digeser dari 10.00 jet hilang");
        // v3.9.8 bug jet kebanyakan/kegedean/nabrak komersil
        isTrue(LiveLogic.GWANGBOK_JET_COUNT==3,
            "jet Gwangbokjeol cukup 3, tidak kebanyakan");
        isTrue(LiveLogic.GWANGBOK_JET_HALF_LEN_FRAC*2.23<0.08,
            "jet lebih kecil dari pesawat komersil 8%");
        isTrue(LiveLogic.GWANGBOK_BANNER_W_FRAC<=0.20,
            "bendera jet ramping, tidak mendominasi langit");
        isTrue(LiveLogic.gwangbokCommercialSkipped(8,15,10.0,false),
            "15 Agu 10.00 pesawat komersil di-skip");
        isTrue(LiveLogic.gwangbokCommercialSkipped(8,15,10.02,false),
            "15 Agu 10.01 pesawat komersil di-skip");
        isTrue(LiveLogic.gwangbokCommercialSkipped(8,15,9.99,false),
            "penyangga semenit sebelum flypast komersil skip");
        isTrue(!LiveLogic.gwangbokCommercialSkipped(8,15,10.10,false),
            "sesudah flypast pesawat komersil jalan lagi");
        isTrue(!LiveLogic.gwangbokCommercialSkipped(8,15,9.50,false),
            "pagi sebelum flypast komersil jalan");
        isTrue(!LiveLogic.gwangbokCommercialSkipped(8,14,10.0,false),
            "14 Agustus jam 10 komersil tidak di-skip");
        isTrue(!LiveLogic.gwangbokCommercialSkipped(3,1,10.0,false),
            "Samiljeol komersil tidak di-skip");
        isTrue(LiveLogic.gwangbokCommercialSkipped(2,17,10.0,true),
            "simulasi chip Gwangbokjeol jam 10 komersil skip");
        isTrue(!LiveLogic.gwangbokCommercialSkipped(8,15,12.0,true),
            "simulasi jam digeser komersil jalan lagi");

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
        isTrue(LiveLogic.shouldSkipNetwork(false,10,30),
            "layar mati pesawat basi tetap skip (v3.8.4)");
        long nowMs=1_800_000_000_000L;
        isTrue(LiveLogic.flightDue(nowMs-10*60000L,0,nowMs,5*60000L),
            "pesawat jatuh tempo sesudah TTL");
        isTrue(!LiveLogic.flightDue(nowMs-10*60000L,nowMs+25*60000L,
            nowMs,5*60000L),"jeda 429 menahan pesawat");
        isTrue(LiveLogic.flightDue(nowMs-10*60000L,nowMs+7L*24*3600000L,
            nowMs,5*60000L),"retryAfter jauh masa depan diabaikan");
        isTrue(!LiveLogic.flightDue(nowMs-60000L,0,nowMs,5*60000L),
            "pesawat belum jatuh tempo");

        // v3.8.7 pacing accumulator: 90 Hz rata 60 fps
        {
            long vsync90=11_111_111L, target=16_666_667L;
            long deadline=0; int drawn=0;
            for(int i=0;i<90;i++){
                long frame=i*vsync90;
                if(frame>=deadline-vsync90/2){ drawn++;
                    deadline=LiveLogic.advanceFrameDeadline(
                        deadline,frame,target,vsync90); }
            }
            isTrue(drawn>=58&&drawn<=62,
                "pacing 90Hz rata 60fps dapat "+drawn);
            long vsync144=6_944_444L; deadline=0; drawn=0;
            for(int i=0;i<144;i++){
                long frame=i*vsync144;
                if(frame>=deadline-vsync144/2){ drawn++;
                    deadline=LiveLogic.advanceFrameDeadline(
                        deadline,frame,target,vsync144); }
            }
            isTrue(drawn>=58&&drawn<=62,
                "pacing 144Hz rata 60fps dapat "+drawn);
            // slot terlewat jauh (jank 200 ms) dilewati, bukan dikejar
            long d2=LiveLogic.advanceFrameDeadline(0,200_000_000L,
                target,vsync90);
            isTrue(d2>200_000_000L&&d2<=200_000_000L+target,
                "pacing slot terlewat dilewati");
        }

        isTrue(LiveLogic.refreshStuck(nowMs+10*60000L,nowMs),
            "refresh jam mundur dianggap macet");
        isTrue(!LiveLogic.refreshStuck(nowMs-60000L,nowMs),
            "refresh 60 dtk belum macet");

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
        eq("Kodomo no Hi",LiveLogic.holidayTableName("JP",2026,5,5),"tabel Kodomo JP");
        eq("Setsubun",LiveLogic.holidayTableName("JP",2026,2,3),"tabel Setsubun");
        eq("Obon",LiveLogic.holidayTableName("JP",2026,8,15),"tabel Obon");
        eq(null,LiveLogic.holidayTableName("KR",2026,2,3),"Setsubun bukan KR");
        eq(null,LiveLogic.holidayTableName("JP",2026,8,17),"Obon selesai 16");
        eq(null,LiveLogic.holidayTableName("OTHER",2026,1,1),"mercusuar tanpa hari besar KR/JP");
        eq("Kodomo no Hi",LiveLogic.holidayVisualNameFor("JP","Children's Day"),"live Children JP Kodomo");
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

        // v3.7.5 latar belakang joss: watchdog refresh + throttle scheduler
        isTrue(!LiveLogic.refreshStuck(now,now+60000L),"refresh 60 dtk belum macet");
        isTrue(LiveLogic.refreshStuck(now,now+121000L),"refresh 121 dtk macet");
        isTrue(!LiveLogic.refreshStuck(0,now+9999999L),"refresh belum mulai tidak macet");
        isTrue(LiveLogic.shouldReschedule(0,now,false),"scheduler pertama dipasang");
        isTrue(!LiveLogic.shouldReschedule(now,now+60000L,false),
            "scheduler tidak di-reset tiap terlihat");
        isTrue(!LiveLogic.shouldReschedule(now,now+5*3600000L,false),
            "scheduler 5 jam belum dipasang ulang");
        isTrue(LiveLogic.shouldReschedule(now,now+7*3600000L,false),
            "scheduler 7 jam dipasang ulang");
        isTrue(LiveLogic.shouldReschedule(now,now+60000L,true),
            "scheduler force boot dipasang ulang");
        isTrue(LiveLogic.shouldReschedule(now+3600000L,now,false),
            "scheduler jam mundur dipasang ulang");

        // v3.7.6 panel rapi + scroll mulus
        isTrue(LiveLogic.shouldDrawPreview(true,false),
            "pratinjau terlihat tidak scroll digambar");
        isTrue(!LiveLogic.shouldDrawPreview(true,true),
            "pratinjau berhenti saat scroll");
        isTrue(!LiveLogic.shouldDrawPreview(false,false),
            "pratinjau lewat layar tidak digambar");
        isTrue(!LiveLogic.shouldDrawPreview(false,true),
            "pratinjau lewat layar + scroll tidak digambar");
        isTrue(LiveLogic.panelDue(0,5),"panel tick pertama jalan");
        isTrue(!LiveLogic.panelDue(1,5),"panel live tidak tiap detik");
        isTrue(LiveLogic.panelDue(5,5),"panel live 5 dtk sekali");
        isTrue(LiveLogic.panelDue(10,10),"panduan 10 dtk sekali");
        isTrue(LiveLogic.panelDue(3,1),"panel tiap detik bila diminta");

        // v3.7.8 kabut gunung Korea hanya saat berkabut
        near(1.0,LiveLogic.koreaFogFactor(45,30),0.001,
            "kode kabut 45 faktor penuh");
        near(1.0,LiveLogic.koreaFogFactor(48,-1),0.001,
            "kode kabut 48 tanpa visibilitas penuh");
        near(0.0,LiveLogic.koreaFogFactor(0,30),0.001,
            "cerah visibilitas bagus tanpa kabut");
        near(0.0,LiveLogic.koreaFogFactor(2,Double.NaN),0.001,
            "visibilitas NaN diabaikan");
        isTrue(LiveLogic.koreaFogFactor(3,1.0)>0.5,
            "visibilitas 1 km berkabut jelas");
        isTrue(LiveLogic.koreaFogFactor(61,0.5)<=0.55,
            "hujan visibilitas rendah kabut dibatasi");
        isTrue(LiveLogic.koreaFogFactor(3,5.0)
                <LiveLogic.koreaFogFactor(3,2.0),
            "visibilitas makin rendah kabut makin tebal");
        near(0.0,LiveLogic.koreaFogFactor(0,-1),0.001,
            "visibilitas tidak diketahui cerah tanpa kabut");

        // v3.8.0 audit perbaikan KR/JP/Mercusuar/live/panel/latar
        near(0.0,LiveLogic.kasagumoAlpha(30,false,80,70,73),0.001,
            "kasagumo lokal hilang saat salju");
        near(1.0,LiveLogic.kasagumoEffectiveAlpha(1f,"spring",2),0.001,
            "kasagumo efektif semi penuh");
        near(0.35,LiveLogic.kasagumoEffectiveAlpha(1f,"summer",2),0.001,
            "kasagumo efektif panas tipis");
        near(0.0,LiveLogic.kasagumoEffectiveAlpha(1f,"winter",2),0.001,
            "kasagumo efektif dingin tidak tampil");
        near(0.0,LiveLogic.kasagumoEffectiveAlpha(1f,"spring",75),0.001,
            "kasagumo efektif salju hilang");
        near(0.0,LiveLogic.kasagumoEffectiveAlpha(1f,"autumn",82),0.001,
            "kasagumo efektif hujan deras hilang");
        near(0.0,LiveLogic.kasagumoEffectiveAlpha(Float.NaN,"spring",2),
            0.001,"kasagumo efektif NaN aman");
        isTrue(LiveLogic.throttleDue(0,now,1800000L),
            "throttle belum pernah jatuh tempo");
        isTrue(!LiveLogic.throttleDue(now,now+60000L,1800000L),
            "throttle baru saja belum jatuh tempo");
        isTrue(LiveLogic.throttleDue(now,now+1800000L,1800000L),
            "throttle interval lewat jatuh tempo");
        isTrue(LiveLogic.throttleDue(now+7L*24*3600000L,now,
                7L*24*3600000L),
            "throttle timestamp masa depan tidak mengunci");
        isTrue(!LiveLogic.throttleDue(now+2*60000L,now,1800000L),
            "throttle skew kecil ditoleransi");
        eq("KR",LiveLogic.detectedCountryKey("KR",35.68,139.69),
            "kode KR utama walau koordinat Tokyo");
        eq("JP",LiveLogic.detectedCountryKey("JP",37.57,126.98),
            "kode JP utama walau koordinat Seoul");
        eq("OTHER",LiveLogic.detectedCountryKey("ID",37.57,126.98),
            "kode negara lain mercusuar");
        eq("KR",LiveLogic.detectedCountryKey("",36.97,127.54),
            "koordinat Eumseong Korea");
        eq("KR",LiveLogic.detectedCountryKey("",35.18,129.08),
            "koordinat Busan Korea bukan Kyushu");
        eq("JP",LiveLogic.detectedCountryKey("",33.59,130.40),
            "koordinat Fukuoka Jepang bukan Korea");
        eq("JP",LiveLogic.detectedCountryKey("",35.68,139.69),
            "koordinat Tokyo Jepang");
        eq("JP",LiveLogic.detectedCountryKey("",43.06,141.35),
            "koordinat Sapporo Jepang");
        eq("JP",LiveLogic.detectedCountryKey("",26.21,127.68),
            "koordinat Naha Jepang");
        eq("JP",LiveLogic.detectedCountryKey("",35.47,133.05),
            "koordinat Matsue Jepang");
        eq("OTHER",LiveLogic.detectedCountryKey("",43.12,131.89),
            "koordinat Vladivostok mercusuar");
        eq("OTHER",LiveLogic.detectedCountryKey("",25.03,121.56),
            "koordinat Taipei mercusuar");
        eq("OTHER",LiveLogic.detectedCountryKey("",31.23,121.47),
            "koordinat Shanghai mercusuar");
        eq("OTHER",LiveLogic.detectedCountryKey("",Double.NaN,127.54),
            "koordinat NaN mercusuar");
        eq("basi (jam berubah)",LiveLogic.ageLabel(now+3600000L,now),
            "label umur masa depan jujur");
        eq("lebih dari sebulan lalu",
            LiveLogic.ageLabel(now,now+40L*24*3600000L),
            "label umur sangat lama ringkas");

        // v3.8.1 anti-lag panel (keluhan Wahyu v3.8.0)
        isTrue(LiveLogic.frameDue(0,1000,33),
            "frame pertama selalu jalan");
        isTrue(!LiveLogic.frameDue(1000,1016,33),
            "pratinjau belum 33ms tidak render lagi (120Hz)");
        isTrue(LiveLogic.frameDue(1000,1033,33),
            "pratinjau 33ms render (maks 30 fps)");
        isTrue(!LiveLogic.frameDue(1000,1999,1000),
            "panel belum 1 detik tidak update");
        isTrue(LiveLogic.frameDue(1000,2000,1000),
            "panel 1 detik update");
        isTrue(LiveLogic.frameDue(5000,1000,1000),
            "jam mundur panel jalan lagi");
        isTrue(LiveLogic.shouldDrawPreview(true,false,false),
            "pratinjau terlihat digambar");
        isTrue(!LiveLogic.shouldDrawPreview(true,false,true),
            "geser slider pratinjau berhenti");
        isTrue(!LiveLogic.shouldDrawPreview(true,true,false),
            "scroll pratinjau berhenti");
        isTrue(!LiveLogic.shouldDrawPreview(false,false,false),
            "pratinjau lewat layar tidak digambar");

        // v3.8.2 roket kecil rapi (Wahyu: putihnya kegedean aneh)
        isTrue(LiveLogic.rocketScaleFactor()<=0.032,
            "roket kecil, tidak kegedean");
        isTrue(LiveLogic.rocketScaleFactor()*2.65<0.09,
            "tinggi badan roket di bawah pesawat flat");
        isTrue(LiveLogic.rocketSmokeRadiusFactor(0)<0.25,
            "kepulan asap dekat ekor kecil");
        isTrue(LiveLogic.rocketSmokeRadiusFactor(1)<=0.50,
            "kepulan asap terjauh tetap di bawah badan");
        isTrue(LiveLogic.rocketSmokeRadiusFactor(0.5)
                >LiveLogic.rocketSmokeRadiusFactor(0),
            "asap membesar pelan ke belakang");
        isTrue(LiveLogic.rocketSmokeStrength(0)<=0.15,
            "asap samar, bukan putih solid");
        isTrue(LiveLogic.rocketSmokeStrength(1)==0.0,
            "asap memudar habis di ujung jejak");
        isTrue(LiveLogic.rocketSmokeStrength(0.5)
                <LiveLogic.rocketSmokeStrength(0),
            "asap makin samar ke belakang");
        isTrue(LiveLogic.rocketSmokeRadiusFactor(Double.NaN)
                ==LiveLogic.rocketSmokeRadiusFactor(0),
            "asap NaN aman");

        // v3.8.2 capung mengikuti arah gerak, tidak jungkir balik
        isTrue(LiveLogic.headingPitchDeg(10,0)==0.0,
            "capung datar saat gerak mendatar");
        isTrue(LiveLogic.headingPitchDeg(10,10)>20
                &&LiveLogic.headingPitchDeg(10,10)<=28,
            "capung menukik dibatasi 28 derajat");
        isTrue(LiveLogic.headingPitchDeg(1,-50)==-28.0,
            "capung menanjak curam dibatasi");
        isTrue(LiveLogic.headingPitchDeg(0,0)==0.0,
            "capung diam datar");
        isTrue(LiveLogic.headingPitchDeg(Double.NaN,5)==0.0,
            "capung NaN aman");

        // v3.8.3 hari libur nasional + tradisional Korea
        eq("Malam Tahun Baru",LiveLogic.holidayTableName("KR",2026,12,31),
            "31 Des malam tahun baru");
        eq("Tahun Baru",LiveLogic.holidayTableName("KR",2027,1,1),
            "1 Jan tahun baru");
        eq("Seollal",LiveLogic.holidayTableName("KR",2026,2,17),"Seollal 2026");
        eq("Chuseok",LiveLogic.holidayTableName("KR",2026,9,25),"Chuseok 2026");
        eq("Buddha",LiveLogic.holidayTableName("KR",2026,5,24),"Buddha 2026");
        eq("Samiljeol",LiveLogic.holidayTableName("KR",2026,3,1),"Samiljeol");
        eq("Hari Anak",LiveLogic.holidayTableName("KR",2026,5,5),"Hari Anak");
        eq("Hyeonchungil",LiveLogic.holidayTableName("KR",2026,6,6),
            "Hyeonchungil");
        eq("Gwangbokjeol",LiveLogic.holidayTableName("KR",2026,8,15),
            "Gwangbokjeol");
        eq("Gaecheonjeol",LiveLogic.holidayTableName("KR",2026,10,3),
            "Gaecheonjeol");
        eq("Hangeul",LiveLogic.holidayTableName("KR",2026,10,9),"Hangeulnal");
        eq("Natal",LiveLogic.holidayTableName("KR",2026,12,25),"Natal");
        eq("Ipchun",LiveLogic.holidayTableName("KR",2026,2,4),"Ipchun");
        eq("Daeboreum",LiveLogic.holidayTableName("KR",2026,3,3),"Daeboreum");
        eq("Samjinnal",LiveLogic.holidayTableName("KR",2026,4,19),"Samjinnal");
        eq("Hansik",LiveLogic.holidayTableName("KR",2026,4,5),"Hansik");
        eq("Dano",LiveLogic.holidayTableName("KR",2026,6,19),"Dano");
        eq("Yudu",LiveLogic.holidayTableName("KR",2026,7,28),"Yudu");
        eq("Chilseok",LiveLogic.holidayTableName("KR",2026,8,19),"Chilseok");
        eq("Baekjung",LiveLogic.holidayTableName("KR",2026,8,27),"Baekjung");
        eq("Jungyangjeol",LiveLogic.holidayTableName("KR",2026,10,18),
            "Jungyangjeol");
        eq("Dongji",LiveLogic.holidayTableName("KR",2026,12,22),"Dongji");
        eq(null,LiveLogic.holidayTableName("KR",2026,12,17),
            "hari biasa bukan hari libur");
        eq(null,LiveLogic.holidayTableName("OTHER",2026,8,15),
            "Mercusuar tanpa hari libur Korea");
        isTrue(LiveLogic.isKoreaFlagDay("Gwangbokjeol")
            &&LiveLogic.isKoreaFlagDay("Hyeonchungil")
            &&LiveLogic.isKoreaFlagDay("Hangeul")
            &&!LiveLogic.isKoreaFlagDay("Seollal"),"hari bendera Korea");
        isTrue(LiveLogic.isKoreaHolidayName("Chilseok")
            &&!LiveLogic.isKoreaHolidayName("Substitute Holiday")
            &&!LiveLogic.isKoreaHolidayName(null),
            "nama hari libur dikenal vs substitute");
        near(0.0,LiveLogic.flagWindFactor(0),0.001,
            "bendera tenang tidak berkibar");
        near(0.0,LiveLogic.flagWindFactor(2),0.001,
            "bendera angin 2 km/jam masih menggantung");
        isTrue(LiveLogic.flagWindFactor(8)>0.2
            &&LiveLogic.flagWindFactor(8)<0.4,"bendera sepoi terangkat");
        near(1.0,LiveLogic.flagWindFactor(30),0.001,
            "bendera berangin berkibar penuh");
        near(0.0,LiveLogic.flagWindFactor(Double.NaN),0.001,
            "bendera angin NaN aman tenang");
        near(0.0,LiveLogic.fireworksIntensity(12,31,22.5),0.001,
            "kembang api belum mulai sebelum 23.00");
        isTrue(LiveLogic.fireworksIntensity(12,31,23.0)>0.2
            &&LiveLogic.fireworksIntensity(12,31,23.0)
                <LiveLogic.fireworksIntensity(12,31,23.5)
            &&LiveLogic.fireworksIntensity(12,31,23.5)
                <LiveLogic.fireworksIntensity(12,31,23.99),
            "kembang api makin ramai menjelang 00.00");
        near(1.0,LiveLogic.fireworksIntensity(1,1,0.0),0.001,
            "hanabi besar puncak tepat 00.00");
        isTrue(LiveLogic.fireworksIntensity(1,1,0.5)>0.5
            &&LiveLogic.fireworksIntensity(1,1,0.5)<1.0,
            "kembang api mereda sesudah 00.00");
        near(0.0,LiveLogic.fireworksIntensity(1,1,1.0),0.001,
            "kembang api berhenti 01.00");
        near(0.0,LiveLogic.fireworksIntensity(6,15,0.0),0.001,
            "tidak ada kembang api di luar tahun baru");
        isTrue(LiveLogic.koreanGreeting("Chuseok")!=null
            &&LiveLogic.koreanGreeting("Natal")!=null
            &&LiveLogic.koreanGreeting("BukanHari")==null
            &&LiveLogic.koreanGreeting(null)==null,
            "ucapan Hangul hari libur Korea");
        isTrue(LiveLogic.santaProgress(30,false)>=0
            &&LiveLogic.santaProgress(30,false)<1,
            "Sinterklas melintas sesekali");
        near(-1,LiveLogic.santaProgress(300,false),0.001,
            "Sinterklas tidak terus-menerus");
        isTrue(LiveLogic.santaProgress(30,true)>=0,
            "Sinterklas simulasi terlihat");
        isTrue(LiveLogic.santaVisible(1.0),"Sinterklas malam tampil");
        isTrue(LiveLogic.santaVisible(0.6),"Sinterklas malam gelap tampil");
        isTrue(!LiveLogic.santaVisible(0.25),"Sinterklas senja awal tidak");
        isTrue(!LiveLogic.santaVisible(0.0),"Sinterklas pagi tidak tampil");
        isTrue(!LiveLogic.santaVisible(Double.NaN),"Sinterklas NaN tidak");
        near(-1,LiveLogic.santaProgress(Double.NaN,false),0.001,
            "Sinterklas NaN aman");
        isTrue(LiveLogic.santaSpanFrac()<0.26
            &&LiveLogic.santaSpanFrac()>0.15,
            "kereta Sinterklas kecil tidak gede");
        near(1.0,LiveLogic.squirrelFade(300,false),0.001,
            "tupai Chuseok tampil di jendela 3 jam");
        near(0.0,LiveLogic.squirrelFade(3600,false),0.001,
            "tupai tidak keluar di luar interval 3 jam");
        near(0.0,LiveLogic.squirrelFade(10799,false),0.001,
            "tupai belum keluar sebelum siklus 3 jam berikutnya");
        isTrue(LiveLogic.squirrelFade(10800+300,false)>0.9,
            "tupai keluar lagi 3 jam kemudian");
        isTrue(LiveLogic.squirrelFade(10,false)>0
            &&LiveLogic.squirrelFade(10,false)<1,
            "tupai memudar masuk halus");
        near(1.0,LiveLogic.squirrelFade(3600,true),0.001,
            "tupai simulasi panel selalu terlihat");
        near(0.0,LiveLogic.squirrelFade(Double.NaN,false),0.001,
            "tupai NaN aman tidak tampil");
        isTrue(Math.abs(LiveLogic.squirrelWalk(0,0))<0.001
            &&LiveLogic.squirrelWalk(12,0)>0.99
            &&LiveLogic.squirrelWalk(36,0)<-0.99,
            "tupai berjalan bolak-balik di ranting");
        near(-1,LiveLogic.acornFall(5),0.001,
            "buah ek tidak jatuh terus-menerus");
        isTrue(LiveLogic.acornFall(0.85)>0.2
            &&LiveLogic.acornFall(0.85)<0.3,
            "buah ek jatuh dipercepat gravitasi");
        isTrue(LiveLogic.acornFall(1.6)>0.85,
            "buah ek makin cepat ke bawah");
        near(-1,LiveLogic.acornFall(Double.NaN),0.001,
            "buah ek NaN aman");
        String[] greetNames={"Tahun Baru","Malam Tahun Baru","Seollal",
            "Samiljeol","Hari Anak","Buddha","Hyeonchungil",
            "Gwangbokjeol","Chuseok","Gaecheonjeol","Hangeul","Natal",
            "Ipchun","Daeboreum","Samjinnal","Hansik","Dano","Yudu",
            "Chilseok","Baekjung","Jungyangjeol","Dongji"};
        boolean allGreet=true;
        for(String gn:greetNames)
            if(LiveLogic.koreanGreeting(gn)==null)allGreet=false;
        isTrue(allGreet,
            "ucapan Hangul semua hari libur nasional+tradisional");
        // v3.8.6 koreksi Wahyu: nama PENDEK saja, bukan kalimat
        isTrue("\ud06c\ub9ac\uc2a4\ub9c8\uc2a4\ub0a0".equals(
                LiveLogic.koreanGreeting("Natal"))
            &&"\uad11\ubcf5\uc808".equals(
                LiveLogic.koreanGreeting("Gwangbokjeol"))
            &&"\ucd94\uc11d".equals(LiveLogic.koreanGreeting("Chuseok"))
            &&"\uc124\ub0a0".equals(LiveLogic.koreanGreeting("Seollal")),
            "nama hari libur pendek Hangul");
        boolean shortAll=true;
        for(String gn:greetNames){
            String g=LiveLogic.koreanGreeting(gn);
            if(g==null||g.length()>6||g.indexOf(' ')>=0)shortAll=false;
        }
        isTrue(shortAll,
            "semua nama hari libur pendek tanpa kalimat panjang");

        // ===== v3.9.0 hari libur Jepang =====
        isTrue("Shogatsu".equals(LiveLogic.holidayTableName("JP",2026,1,1))
            &&"Shogatsu".equals(LiveLogic.holidayTableName("JP",2027,1,3))
            &&"Omisoka".equals(LiveLogic.holidayTableName("JP",2026,12,31)),
            "Shogatsu + Omisoka Jepang");
        isTrue("Seijin no Hi".equals(LiveLogic.holidayTableName("JP",2026,1,12))
            &&"Seijin no Hi".equals(LiveLogic.holidayTableName("JP",2027,1,11))
            &&"Umi no Hi".equals(LiveLogic.holidayTableName("JP",2026,7,20))
            &&"Keiro no Hi".equals(LiveLogic.holidayTableName("JP",2026,9,21))
            &&"Supotsu no Hi".equals(LiveLogic.holidayTableName("JP",2026,10,12))
            &&LiveLogic.holidayTableName("JP",2026,1,13)==null,
            "hari Senin-bergerak Jepang");
        isTrue("Shunbun no Hi".equals(LiveLogic.holidayTableName("JP",2026,3,20))
            &&"Shubun no Hi".equals(LiveLogic.holidayTableName("JP",2026,9,23))
            &&"Tsukimi".equals(LiveLogic.holidayTableName("JP",2026,9,25))
            &&"Tsukimi".equals(LiveLogic.holidayTableName("JP",2028,10,3)),
            "ekuinoks + Tsukimi Jepang");
        isTrue("Setsubun".equals(LiveLogic.holidayTableName("JP",2026,2,3))
            &&"Hinamatsuri".equals(LiveLogic.holidayTableName("JP",2026,3,3))
            &&"Hanami".equals(LiveLogic.holidayTableName("JP",2026,4,1))
            &&"Tanabata".equals(LiveLogic.holidayTableName("JP",2026,7,7))
            &&"Obon".equals(LiveLogic.holidayTableName("JP",2026,8,15))
            &&"Shichi-Go-San".equals(LiveLogic.holidayTableName("JP",2026,11,15)),
            "tradisional Jepang");
        isTrue("Kodomo no Hi".equals(LiveLogic.holidayTableName("JP",2026,5,5))
            &&"Kenkoku Kinen".equals(LiveLogic.holidayTableName("JP",2026,2,11))
            &&"Tenno Tanjobi".equals(LiveLogic.holidayTableName("JP",2026,2,23))
            &&"Natal".equals(LiveLogic.holidayTableName("JP",2026,12,25)),
            "nasional tetap Jepang");
        String[] jpNames={"Shogatsu","Seijin no Hi","Kenkoku Kinen",
            "Tenno Tanjobi","Shunbun no Hi","Showa no Hi","Kenpo Kinenbi",
            "Midori no Hi","Kodomo no Hi","Kokumin no Kyujitsu",
            "Umi no Hi","Yama no Hi","Keiro no Hi","Shubun no Hi",
            "Supotsu no Hi","Bunka no Hi","Kinro Kansha","Omisoka",
            "Setsubun","Hinamatsuri","Hanami","Tanabata","Obon",
            "Tsukimi","Shichi-Go-San","Natal"};
        boolean jpAll=true, jpShort=true;
        for(String jn:jpNames){
            String g=LiveLogic.japaneseGreeting(jn);
            if(g==null||!LiveLogic.isJapanHolidayName(jn))jpAll=false;
            if(g==null||g.length()>6||g.indexOf(' ')>=0)jpShort=false; // v3.9.1 nama penuh maks 6 aksara
        }
        isTrue(jpAll,"nama Jepang semua hari libur nasional+tradisional");
        isTrue(jpShort,"nama Jepang pendek tanpa kalimat panjang");
        isTrue("\u3053\u3069\u3082\u306e\u65e5".equals(
                LiveLogic.japaneseGreeting("Kodomo no Hi"))
            &&"\u304a\u76c6".equals(LiveLogic.japaneseGreeting("Obon"))
            &&"\u4e03\u5915".equals(LiveLogic.japaneseGreeting("Tanabata"))
            &&LiveLogic.japaneseGreeting("BukanHari")==null
            &&LiveLogic.japaneseGreeting(null)==null,
            "nama pendek kanji/kana Jepang");
        isTrue(LiveLogic.isJapanFlagDay("Kenkoku Kinen")
            &&LiveLogic.isJapanFlagDay("Kodomo no Hi")
            &&LiveLogic.isJapanFlagDay("Kokumin no Kyujitsu")
            &&!LiveLogic.isJapanFlagDay("Obon")
            &&!LiveLogic.isJapanFlagDay("Tanabata")
            &&!LiveLogic.isJapanFlagDay("Natal"),
            "Hinomaru hanya hari libur nasional Jepang");
        isTrue("Shogatsu".equals(LiveLogic.holidayVisualNameFor(
                "JP","New Year's Day"))
            &&"Kodomo no Hi".equals(LiveLogic.holidayVisualNameFor(
                "JP","Children's Day"))
            &&"Kenpo Kinenbi".equals(LiveLogic.holidayVisualNameFor(
                "JP","Constitution Memorial Day"))
            &&"Midori no Hi".equals(LiveLogic.holidayVisualNameFor(
                "JP","Greenery Day"))
            &&"Hari Anak".equals(LiveLogic.holidayVisualNameFor(
                "KR","Children's Day")),
            "nama live JP/KR tidak tertukar");
        isTrue(!LiveLogic.isJapanHolidayName("Substitute Holiday")
            &&!LiveLogic.isJapanHolidayName(null),
            "substitute tidak menutupi tradisional Jepang");


        // v3.9.1 audit memori aset maksimal
        eq(1080,LiveLogic.decodeNeedW(1080),"decodeNeedW 1080");
        eq(1440,LiveLogic.decodeNeedW(1440),"decodeNeedW 1440");
        eq(1600,LiveLogic.decodeNeedW(2160),"decodeNeedW foldable clamp");
        eq(360,LiveLogic.decodeNeedW(320),"decodeNeedW split kecil");
        isTrue(LiveLogic.stagingCapBytes(1440)<=72L*1024*1024
            &&LiveLogic.stagingCapBytes(720)>=40L*1024*1024,
            "cap staging prewarm terbatas");
        isTrue(LiveLogic.spriteNeedW("sprites/branch.png",1440)>1200
            &&LiveLogic.spriteNeedW("sprites/magpie-fly-0.png",1440)<400
            &&LiveLogic.spriteNeedW("sprites/blekok-fly-0.png",1440)<260
            &&LiveLogic.spriteNeedW("sprites/sakura.png",1440)<180,
            "needW sprite sesuai lebar tampil");
        isTrue(LiveLogic.decodeBucket(1080,2400)
            !=LiveLogic.decodeBucket(1080,1200),
            "bucket decode ikut tinggi surface");


        // v3.9.1 substitute/citizen + resolusi bersama Jepang
        eq("Kenpo Kinenbi",LiveLogic.holidayTableName("JP",2026,5,6),
            "furikae 6 Mei 2026 rantai Golden Week");
        eq("Kokumin no Kyujitsu",
            LiveLogic.holidayTableName("JP",2026,9,22),
            "kokumin 22 Sep 2026 Silver Week");
        eq("Shunbun no Hi",LiveLogic.holidayTableName("JP",2027,3,22),
            "furikae Shunbun 22 Mar 2027");
        eq("Kenpo Kinenbi",LiveLogic.holidayTableName("JP",2026,5,3),
            "3 Mei Kenpo bukan Kodomo");
        eq("Midori no Hi",LiveLogic.holidayTableName("JP",2026,5,4),
            "4 Mei Midori bukan Kodomo");
        eq("Kenpo Kinenbi",LiveLogic.resolveHolidayName(
                "JP",2026,5,6,"Substitute Holiday"),
            "resolve substitute mentah ke tabel");
        eq("Kokumin no Kyujitsu",LiveLogic.resolveHolidayName(
                "JP",2026,9,22,"Citizen's Holiday"),
            "resolve citizen mentah ke tabel");
        eq("Setsubun",LiveLogic.holidayTableName("JP",2029,2,2),
            "Setsubun 2029 2 Feb");
        isTrue(LiveLogic.holidayTableName("JP",2029,2,3)==null,
            "Setsubun 2029 bukan 3 Feb");

        // v3.9.2 roket Korea dari belakang pegunungan
        isTrue(LiveLogic.rocketProgress(0,true)==0
            &&LiveLogic.rocketProgress(9000,true)==0.5
            &&LiveLogic.rocketProgress(18000,true)<0
            &&LiveLogic.heliProgress(27000,true)==0.5,
            "progres roket/heli simulasi bergantian");
        isTrue(LiveLogic.rocketProgress(25000,false)==0.5
            &&LiveLogic.rocketProgress(3600000,false)<0
            &&LiveLogic.heliProgress(3627500,false)==0.5,
            "progres roket/heli wallpaper 2 jam");
        isTrue(LiveLogic.koreaRocketY(0)>0.68
            &&LiveLogic.koreaRocketY(0.18)<0.64
            &&LiveLogic.koreaRocketY(0.25)<0.60
            &&LiveLogic.koreaRocketY(1)<0,
            "roket Korea mulai tertutup gunung lalu muncul");
        isTrue(Math.abs(LiveLogic.koreaRocketX(0,false)-0.315)<1e-9
            &&LiveLogic.koreaRocketX(1,false)>0.44
            &&LiveLogic.koreaRocketX(1,true)<0.19,
            "lintasan roket Korea melengkung bergantian arah");
        isTrue(LiveLogic.koreaRocketTiltDeg(0,false)==0
            &&Math.abs(LiveLogic.koreaRocketTiltDeg(1,false))<=20
            &&LiveLogic.koreaRocketTiltDeg(1,true)<0
            &&LiveLogic.koreaRocketY(Double.NaN)
                ==LiveLogic.koreaRocketY(0),
            "roket Korea tegak saat meluncur, miring maks 20");

        // v3.9.2 pesawat & magpie smooth
        isTrue(LiveLogic.planePassProgress(0,false)==0
            &&Math.abs(LiveLogic.planePassProgress(17500,false)-0.5)<1e-9
            &&LiveLogic.planePassProgress(36000,false)<0
            &&LiveLogic.planePassProgress(149000,false)<0
            &&LiveLogic.planePassProgress(150000,false)==0,
            "lintasan pesawat live jangkar siklus dinding 150 dtk");
        isTrue(LiveLogic.planePassProgress(21000,true)==0.5
            &&LiveLogic.planePassProgress(41999,true)>0.99
            &&LiveLogic.planePassId(41999,true)
                !=LiveLogic.planePassId(42000,true)
            &&LiveLogic.planePassId(1000,false)
                ==LiveLogic.planePassId(149999,false),
            "lintasan pesawat simulasi 42 dtk + id siklus stabil");
        boolean mono=true; double prev=LiveLogic.planePassProgress(0,false);
        for(long t=16;t<=35000;t+=16){
            double pr=LiveLogic.planePassProgress(t,false);
            if(pr<prev||pr-prev>0.001)mono=false;
            prev=pr;
        }
        isTrue(mono,"progres pesawat monoton halus antarframe 16 ms");
        isTrue(LiveLogic.smooth01(0)==0&&LiveLogic.smooth01(1)==1
            &&LiveLogic.smooth01(0.5)==0.5
            &&LiveLogic.smooth01(-1)==0&&LiveLogic.smooth01(2)==1
            &&LiveLogic.smooth01(Double.NaN)==0,
            "smooth01 ujung nol-satu tanpa sentakan");
        isTrue(LiveLogic.magpieFlapPhase(0)==0
            &&Math.abs(LiveLogic.magpieFlapPhase(35)-0.5)<1e-9
            &&Math.abs(LiveLogic.magpieFlapPhase(839)-839/70.0)<1e-9
            &&LiveLogic.magpieFlapPhase(840)==0,
            "fase kepakan magpie kontinu 0..12 per 840 ms");
        isTrue(LiveLogic.hopLift(0)==0&&LiveLogic.hopLift(1)==0
            &&Math.abs(LiveLogic.hopLift(0.5)-1)<1e-9
            &&LiveLogic.hopLift(0.01)<0.001
            &&LiveLogic.hopLift(0.99)<0.001,
            "hop magpie sin kuadrat, kecepatan nol di ujung");

        // v3.9.3 presipitasi tidak membeku di epoch ms besar:
        // posisi bergerak halus tiap frame 16 ms, selalu 0..span
        boolean fallMono=true; long epoch=1797500000000L;
        float fp0=LiveLogic.fallPos(epoch,0.085,2200,0);
        for(int i=1;i<=60;i++){
            float fp=LiveLogic.fallPos(epoch+i*16L,0.085,2200,0);
            float fallD=fp-fp0; if(fallD<-1100)fallD+=2200;
            if(!(fallD>0.5f&&fallD<3f))fallMono=false;
            fp0=fp;
        }
        isTrue(fallMono&&LiveLogic.fallPos(epoch,0.007,2200,123)>=0
            &&LiveLogic.fallPos(epoch,0.007,2200,123)<2200
            &&LiveLogic.fallPos(epoch,-0.01,1000,0)>=0
            &&LiveLogic.fallPos(epoch,0.085,0,0)==0,
            "fallPos presipitasi halus di epoch besar, tidak membeku");
        // v3.9.6 presipitasi natural
        boolean hashOk=true;
        for(int i=0;i<500;i++){
            double v=LiveLogic.hash01(606,i);
            if(v<0||v>=1||v!=LiveLogic.hash01(606,i))hashOk=false;
        }
        isTrue(hashOk&&LiveLogic.hash01(606,1)!=LiveLogic.hash01(707,1),
            "hash01 partikel deterministik 0..1, beda antar benih");
        isTrue(LiveLogic.precipIntensity(51)
                <LiveLogic.precipIntensity(61)
            &&LiveLogic.precipIntensity(61)
                <LiveLogic.precipIntensity(63)
            &&LiveLogic.precipIntensity(63)
                <LiveLogic.precipIntensity(65)
            &&LiveLogic.precipIntensity(71)
                <LiveLogic.precipIntensity(73)
            &&LiveLogic.precipIntensity(73)
                <LiveLogic.precipIntensity(75)
            &&LiveLogic.precipIntensity(0)==0
            &&LiveLogic.precipIntensity(95)>0.9f,
            "intensitas gerimis<hujan<deras, salju ringan<lebat, badai penuh");
        isTrue(LiveLogic.gloomFactor(95)==1f
            &&LiveLogic.gloomFactor(65)>LiveLogic.gloomFactor(63)
            &&LiveLogic.gloomFactor(63)>LiveLogic.gloomFactor(61)
            &&LiveLogic.gloomFactor(61)>LiveLogic.gloomFactor(51)
            &&LiveLogic.gloomFactor(51)>0
            &&LiveLogic.gloomFactor(0)==0,
            "gloomy badai penuh > hujan deras > hujan > gerimis > cerah");
        boolean shaftOk=true;
        for(long t=0;t<60000;t+=997)
            for(double x=0;x<=1;x+=0.07){
                double v=LiveLogic.rainShaft(x,t,0.7);
                if(v<0.45||v>1.0)shaftOk=false;
            }
        isTrue(shaftOk,"rain shaft selalu 0,45..1");
        // kelep: terbatas, ada slot kosong, ada sambaran kuat,
        // dan tidak periodik persis 5 detik seperti dulu
        boolean flashBound=true,anyStrong=false,anyGap=false;
        int diffPeriod=0,samples=0;
        for(long t=0;t<650000;t+=37){
            double f=LiveLogic.lightningFlash(t);
            if(f<0||f>1)flashBound=false;
            if(f>0.55)anyStrong=true;
            if(Math.abs(f-LiveLogic.lightningFlash(t+5000))>0.05)
                diffPeriod++;
            samples++;
        }
        // v4.0.0 slot cooldown 19 dtk (Bagian F.2)
        for(long slot=0;slot<200;slot++){
            boolean any=false;
            for(long t=slot*19000;t<(slot+1)*19000;t+=53)
                if(LiveLogic.lightningFlash(t)>0.02)any=true;
            if(!any)anyGap=true;
        }
        isTrue(flashBound&&anyStrong&&anyGap
            &&diffPeriod>samples/25, // v4.0.0 cooldown: kilat lebih jarang
            "kelep guntur 0..1, kadang kuat, kadang jeda, tak periodik");
        boolean lxOk=true;
        for(long t=0;t<650000;t+=6500){
            double x=LiveLogic.lightningX(t);
            if(x<0.16||x>0.84)lxOk=false;
        }
        isTrue(lxOk,"posisi kelep selalu di dalam langit 0,16..0,84");
        // v3.9.9 Modul 5 salju interaktif intensitas+akumulasi
        isTrue(LiveLogic.snowAccumTarget(75,-3)>LiveLogic.snowAccumTarget(73,-3)
            &&LiveLogic.snowAccumTarget(73,-3)>LiveLogic.snowAccumTarget(71,-3),
            "target tumpukan salju deras>sedang>ringan");
        isTrue(LiveLogic.snowAccumTarget(75,5)<LiveLogic.snowAccumTarget(75,-3)*0.3f,
            "salju di suhu hangat hampir tidak menumpuk");
        isTrue(LiveLogic.snowAccumTarget(0,-5)==0&&LiveLogic.snowAccumTarget(61,-1)==0,
            "tanpa salju target tumpukan nol");
        float acc=0;
        for(int i=0;i<60;i++)acc=LiveLogic.snowAccumStep(acc,
            LiveLogic.snowAccumTarget(75,-3),1,-3,75);
        isTrue(acc>0.85f,"salju deras 60 dtk menumpuk tebal");
        float accLight=0;
        for(int i=0;i<60;i++)accLight=LiveLogic.snowAccumStep(accLight,
            LiveLogic.snowAccumTarget(71,-3),1,-3,71);
        isTrue(accLight<acc&&accLight>0.2f,
            "salju ringan menumpuk lebih tipis tapi terasa");
        float frozen=LiveLogic.snowAccumStep(0.9f,0,3600,-4,0);
        isTrue(frozen>0.8f,"tumpukan bertahan saat beku sesudah salju berhenti");
        float melted=LiveLogic.snowAccumStep(0.9f,0,3600,6,61);
        isTrue(melted<0.05f,"hujan hangat mencairkan tumpukan");
        float slowMelt=LiveLogic.snowAccumStep(0.9f,0,600,3,2);
        isTrue(slowMelt<0.9f&&slowMelt>0.3f,"mencair bertahap saat suhu naik");
        isTrue(LiveLogic.snowAccumStep(Float.NaN,0.5f,10,-2,73)>=0,
            "akumulasi NaN tidak meracuni");
        // v3.9.9 master polish Korea
        isTrue(LiveLogic.harvestMoonScale("Chuseok")==1.22
            &&LiveLogic.harvestMoonScale("Seollal")==1.0,
            "Harvest Moon Chuseok 1,22x, hari lain normal");
        isTrue(LiveLogic.bangpaeyeonVisible(11,0)
            &&!LiveLogic.bangpaeyeonVisible(20,0)
            &&!LiveLogic.bangpaeyeonVisible(11,61)
            &&!LiveLogic.bangpaeyeonVisible(11,75),
            "bangpaeyeon siang cerah saja, bukan malam/hujan/salju");

        // v4.0.0 Suplemen Bagian D/E/F prioritas+smoothing+Hwangsa
        isTrue(LiveLogic.rainIntensityOf(65)>LiveLogic.rainIntensityOf(63)
            &&LiveLogic.rainIntensityOf(63)>LiveLogic.rainIntensityOf(61)
            &&LiveLogic.rainIntensityOf(61)>LiveLogic.rainIntensityOf(51)
            &&LiveLogic.rainIntensityOf(71)==0,
            "intensitas hujan per kode, salju bukan hujan");
        isTrue(LiveLogic.stormIntensityOf(95)>=0.45f
            &&LiveLogic.stormIntensityOf(63)<0.45f
            &&LiveLogic.stormIntensityOf(0)==0,
            "intensitas badai petir penuh, hujan sedang bukan badai");
        isTrue(LiveLogic.hwangsaIntensity(320,-1,-1)>0.9f
            &&LiveLogic.hwangsaIntensity(150,-1,-1)>0.4f
            &&LiveLogic.hwangsaIntensity(40,-1,-1)<0.1f
            &&LiveLogic.hwangsaIntensity(-1,-1,-1)==0,
            "Hwangsa dari PM10: pekat saat debu tinggi, nol tanpa data");
        isTrue(LiveLogic.effectiveHwangsa(0.9f,0.1f,0)==0.9f
            &&LiveLogic.effectiveHwangsa(0.9f,0.5f,0)<0.55f
            &&LiveLogic.effectiveHwangsa(0.9f,0.75f,0)==0
            &&LiveLogic.effectiveHwangsa(0.9f,0,0.5f)==0,
            "hujan membilas Hwangsa: penuh, ditekan, mati saat deras/badai");
        isTrue(LiveLogic.hideWildlife(0.8f,0)&&LiveLogic.hideWildlife(0,0.5f)
            &&!LiveLogic.hideWildlife(0.45f,0.3f),
            "berlindung hanya badai/hujan deras");
        isTrue(LiveLogic.celestialAlphaTarget(0.9f,0)==0.08f
            &&LiveLogic.celestialAlphaTarget(0.4f,0.6f)==0.08f
            &&LiveLogic.celestialAlphaTarget(0.4f,0)==1f,
            "mendung hitam/badai matahari-bulan nyaris hilang");
        isTrue(LiveLogic.lampAutoTarget(0,0.92f,0,0)>0.5f
            &&LiveLogic.lampAutoTarget(0,0.3f,0.8f,0)==0.70f
            &&LiveLogic.lampAutoTarget(0,0.3f,0,0.85f)>0.25f
            &&LiveLogic.lampAutoTarget(0,0.3f,0,0)==0
            &&LiveLogic.lampAutoTarget(1,0.3f,0,0)==1f,
            "lampu siang otomatis mendung/badai/Hwangsa, malam penuh");
        LiveLogic.WeatherSmoother sm=new LiveLogic.WeatherSmoother();
        sm.update(0,0,0,0.3f,2,1,0,0.033,true,1f);
        isTrue(sm.rain==0&&sm.celestialAlpha==1f,
            "smoother instantReset seketika ke target");
        for(int i=0;i<30;i++)sm.update(0.9f,0.85f,0.9f,0.98f,8,1,0,
            1.0/30,false,1f);
        isTrue(sm.rain>0.5f&&sm.rain<0.9f&&sm.getEffectiveHwangsa()==0
            &&sm.shouldHideWildlifeAndAircraft()
            &&sm.lampGlow>0.3f&&sm.celestialAlpha<0.6f,
            "smoother 1 dtk menuju badai bertahap, Hwangsa mati, berlindung");
        for(int i=0;i<150;i++)sm.update(0.9f,0.85f,0.9f,0.98f,8,1,0,
            1.0/30,false,1f);
        isTrue(sm.rain>0.85f&&sm.celestialAlpha<0.15f&&sm.lampGlow>0.6f,
            "smoother menetap di target badai sesudah beberapa detik");
        sm.update(0,0,0,0.3f,2,1,0,0,true,1f);
        isTrue(sm.rain==0&&sm.lampGlow==0&&sm.celestialAlpha==1f,
            "reset simulasi kembali asli tanpa delay");
        // cooldown petir >= ~15 dtk antar kejadian
        long lastStart=-100000; boolean gapOk=true; int flashes=0;
        boolean inFlash=false;
        for(long t=0;t<3600000L;t+=50){
            boolean on=LiveLogic.lightningFlash(t)>0.02;
            // kedip ganda/tripel dalam satu kejadian (<2 dtk)
            // dihitung satu kilat, bukan kejadian baru
            if(on&&!inFlash&&t-lastStart>2000){
                if(lastStart>0&&t-lastStart<14000)gapOk=false;
                flashes++; lastStart=t;
            }
            inFlash=on;
        }
        isTrue(gapOk&&flashes>=20&&flashes<=200,
            "kelep cooldown >=15 dtk, tetap muncul sesekali");
        isTrue(LiveLogic.MAX_RAIN_LINES==95&&LiveLogic.MAX_DUST_POINTS==60
            &&LiveLogic.MAX_RIPPLES==12&&LiveLogic.MAX_DRIPS==6,
            "batas keras partikel Bagian F");
        // v4.0.1 putar perpindahan musim 1 tahun = 60 detik
        near(301.0,LiveLogic.advanceYearDoy(-1,0),0.001,
            "putar tahun mulai puncak gugur 28 Okt");
        near(301.0+365.0/6.0,LiveLogic.advanceYearDoy(301,10),0.01,
            "10 detik putar = seperenam tahun");
        near(301.0,LiveLogic.advanceYearDoy(301,60),0.01,
            "60 detik putar = 1 tahun penuh kembali");
        near(20.0,LiveLogic.advanceYearDoy(349,60.0*36.0/365.0),0.5,
            "Des gundul lanjut ke Jan dingin");
        near(105.0,LiveLogic.advanceYearDoy(301,
            60.0*169.0/365.0),0.5,
            "puncak gugur -> dingin -> kuncup -> mekar Apr");
        near(301.0,LiveLogic.advanceYearDoy(Double.NaN,0),0.001,
            "putar tahun NaN aman");
        near(301.0,LiveLogic.advanceYearDoy(301,Double.NaN),0.001,
            "dt NaN putar tahun diam");
        eq(10,LiveLogic.monthOfDoy(301),"28 Okt bulan 10");
        eq(28,LiveLogic.dayOfMonthOfDoy(301),"28 Okt tanggal 28");
        eq(12,LiveLogic.monthOfDoy(365.9),"31 Des malam tetap Des");
        eq(12,LiveLogic.monthOfDoy(365),"31 Des bulan 12");
        eq(2,LiveLogic.monthOfDoy(46),"pertengahan Feb kuncup");
        eq("autumn",LiveLogic.seasonKeyOfDoy(301),"musim puncak gugur");
        eq("winter",LiveLogic.seasonKeyOfDoy(20),"musim dingin Jan");
        eq("spring",LiveLogic.seasonKeyOfDoy(105),"musim semi Apr");
        eq("summer",LiveLogic.seasonKeyOfDoy(209),"musim panas Jul");
        // urutan yang diminta Wahyu benar-benar terlewati:
        // gugur penuh -> berguguran -> gundul -> kuncup ->
        // mekar -> daun muda -> rimbun, semua dalam satu putar
        isTrue(LiveLogic.phenology(
                LiveLogic.advanceYearDoy(301,60.0*34.0/365.0))[7]>0.5f,
            "putar: akhir Nov daun berguguran");
        isTrue(LiveLogic.phenology(
                LiveLogic.advanceYearDoy(301,60.0*84.0/365.0))[8]>0.9f,
            "putar: Jan ranting gundul dingin");
        isTrue(LiveLogic.phenology(
                LiveLogic.advanceYearDoy(301,60.0*110.0/365.0))[0]>0.3f,
            "putar: Feb kuncup keluar");
        isTrue(LiveLogic.phenology(
                LiveLogic.advanceYearDoy(301,60.0*169.0/365.0))[1]>0.5f,
            "putar: Apr mekar semi");
        isTrue(LiveLogic.lushFactor(
                LiveLogic.advanceYearDoy(301,60.0*273.0/365.0))>0.9f,
            "putar: Jul tumbuh rimbun puncak panas");
        // v4.0.3 azimuth asli: titik terbit/tenggelam
        // bergeser musim (Seoul), tinggi tengah hari asli
        near(0.124,LiveLogic.azimuthScreenX(62,37.57),0.01,
            "terbit panas Seoul az62 jauh kiri");
        near(0.315,LiveLogic.azimuthScreenX(122,37.57),0.01,
            "terbit dingin Seoul az122 lebih tengah");
        near(0.873,LiveLogic.azimuthScreenX(297,37.57),0.01,
            "tenggelam panas Seoul az297 jauh kanan");
        near(0.685,LiveLogic.azimuthScreenX(238,37.57),0.01,
            "tenggelam dingin Seoul az238 lebih tengah");
        near(0.5,LiveLogic.azimuthScreenX(180,37.57),0.001,
            "tengah hari selatan di tengah layar");
        isTrue(LiveLogic.azimuthScreenX(62,37.57)
                <LiveLogic.azimuthScreenX(122,37.57)-0.15,
            "geser terbit panas vs dingin terasa");
        near(0.787,LiveLogic.azimuthScreenX(90,-33.8),0.01,
            "selatan: timur di kanan");
        near(0.213,LiveLogic.azimuthScreenX(270,-33.8),0.01,
            "selatan: barat di kiri");
        near(0.605,LiveLogic.altitudeScreenY(0),0.001,
            "cakrawala y pangkal busur lama");
        near(0.171,LiveLogic.altitudeScreenY(76),0.01,
            "tengah hari panas Seoul tinggi");
        near(0.440,LiveLogic.altitudeScreenY(29),0.01,
            "tengah hari dingin Seoul rendah");
        isTrue(LiveLogic.altitudeScreenY(76)
                <LiveLogic.altitudeScreenY(29)-0.2,
            "tinggi siang panas vs dingin beda jauh");
        near(0.0,LiveLogic.celestialAltFade(-3),0.001,
            "di bawah cakrawala hilang");
        near(1.0,LiveLogic.celestialAltFade(5),0.001,
            "di atas cakrawala penuh");
        isTrue(LiveLogic.celestialAltFade(0)>0.3f
                &&LiveLogic.celestialAltFade(0)<0.7f,
            "tepat terbit setengah memudar");
        near(0.0,LiveLogic.moonNightFade(2,30),0.001,
            "matahari masih di atas: bulan menunggu");
        near(0.0,LiveLogic.moonNightFade(-2,30),0.001,
            "jeda senja: bulan belum tampil");
        near(1.0,LiveLogic.moonNightFade(-10,30),0.001,
            "malam penuh bulan tinggi tampil");
        near(0.0,LiveLogic.moonNightFade(-10,-5),0.001,
            "bulan di bawah cakrawala tidak digambar");
        near(0.5,LiveLogic.azimuthScreenX(Double.NaN,37.57),0.001,
            "azimuth NaN aman tengah");
        // v4.0.4 paket kecil + gerhana + bulan istimewa
        isTrue(LiveLogic.anticipationFactor(-3.5,80,0.8)>0.6f
            &&LiveLogic.anticipationFactor(1.5,10,0)<0.1f
            &&LiveLogic.anticipationFactor(Double.NaN,-1,0)==0,
            "antisipasi: tekanan turun+peluang hujan = langit mengancam");
        isTrue(LiveLogic.clearingFactor(3.5,10)>0.6f
            &&LiveLogic.clearingFactor(-2,80)==0,
            "tekanan naik sesudah badai = langit membersih");
        isTrue(LiveLogic.wetnessFactor(61,-1,10,0,5)==1f
            &&LiveLogic.wetnessFactor(2,10,10,0,5)>0.8f
            &&LiveLogic.wetnessFactor(2,600,25,8,20)<0.1f
            &&LiveLogic.wetnessFactor(2,-1,10,0,5)==0,
            "kebasahan mengering bertahap suhu/UV/angin");
        isTrue(LiveLogic.lunarEclipseFactor(1772537580000L)>0.95f
            &&LiveLogic.lunarEclipseFactor(1772537580000L
                +86400000L)==0
            &&LiveLogic.lunarEclipseFactor(1861894320000L)>0.95f,
            "gerhana bulan 3 Mar 2026 + 31 Des 2028 saja");
        isTrue(LiveLogic.batterySaverFactor(12,false,false)>0.6f
            &&LiveLogic.batterySaverFactor(12,true,false)==0
            &&LiveLogic.batterySaverFactor(80,false,true)>0.4f,
            "hemat baterai lemah/mode hemat, charging normal");
        isTrue(LiveLogic.moonKindColor("blood")==0xFFC85A44
            &&LiveLogic.moonKindColor("strawberry")==0xFFF2B8A6
            &&LiveLogic.moonKindColor("blue")==0xFFB9D2F2
            &&LiveLogic.moonKindColor("red")==0xFFF09A62
            &&LiveLogic.moonKindColor(null)==0
            &&LiveLogic.moonKindColor("asli")==0
            &&LiveLogic.moonKindScale("blood")>1f
            &&LiveLogic.moonKindScale("blue")==1f
            &&LiveLogic.moonKindScale(null)==1f,
            "bulan istimewa blood/strawberry/blue/red");
        isTrue("blue hour".equals(LiveLogic.sunPhaseName(-5))
            &&"golden hour".equals(LiveLogic.sunPhaseName(2))
            &&"siang".equals(LiveLogic.sunPhaseName(40))
            &&"timur".equals(LiveLogic.landmarkAlignment(92))
            &&"barat".equals(LiveLogic.landmarkAlignment(266))
            &&LiveLogic.landmarkAlignment(160).isEmpty(),
            "golden/blue hour + keselarasan landmark azimuth");
        isTrue(LiveLogic.moonShadowSoftness(60)>2.5f
            &&LiveLogic.moonShadowSoftness(60)<4.5f
            &&LiveLogic.moonShadowSoftness(8)>=1.5f
            &&LiveLogic.moonShadowSoftness(400)<=9f
            &&LiveLogic.moonShadowSoftness(Float.NaN)==1.5f
            &&LiveLogic.moonShadowSoftness(0)==1.5f,
            "terminator bulan lembut sebanding radius, NaN aman");
        // v4.0.6 fenologi suhu / ramalan / meteor / hari
        // libur bertahap / ekologi / METAR / pesawat kedua /
        // rasi sidereal / sentuhan halus
        isTrue(LiveLogic.phenologyShiftDays(105,
                LiveLogic.expectedTempC(105)+6)>3
            &&LiveLogic.phenologyShiftDays(105,
                LiveLogic.expectedTempC(105)-6)<-3
            &&LiveLogic.phenologyShiftDays(288,
                LiveLogic.expectedTempC(288)+6)<-3
            &&LiveLogic.phenologyShiftDays(209,40)==0
            &&LiveLogic.phenologyShiftDays(105,Double.NaN)==0,
            "fenologi suhu: semi hangat awal, gugur hangat tertunda");
        double[] fc406=LiveLogic.forecastAt("0,5,20;61,95,12;2,40,15",0.5);
        isTrue(fc406!=null&&fc406[1]==50&&Math.abs(fc406[2]-16)<0.01
            &&LiveLogic.forecastAt("",3)==null
            &&LiveLogic.forecastAt("0,5,20",3)==null,
            "putar ramalan interpolasi hourly tersimpan");
        StringBuilder csv408=new StringBuilder();
        for(int i=0;i<25;i++){
            if(i>0)csv408.append(';');
            csv408.append("2,40,15");
        }
        isTrue(LiveLogic.forecastEntries(csv408.toString())==25
            &&LiveLogic.forecastUsable(csv408.toString())
            &&!LiveLogic.forecastUsable("2,40,15;2,40,15")
            &&!LiveLogic.forecastUsable("")
            &&LiveLogic.forecastEntries("rusak;2,40,15")==1
            &&!LiveLogic.forecastStale(1000000L,1000000L+60000L)
            &&LiveLogic.forecastStale(1000000L,
                1000000L+4L*60*60*1000L)
            &&LiveLogic.forecastStale(0,1000000L),
            "v4.0.8 ramalan layak 25 baris, basi >3 jam");
        isTrue(LiveLogic.meteorShowerFactor(8,12)>0.95f
            &&LiveLogic.meteorShowerFactor(12,14)>0.95f
            &&LiveLogic.meteorShowerFactor(6,15)==0
            &&LiveLogic.meteorCycleMs(1f)==70000L
            &&LiveLogic.meteorCycleMs(0f)==420000L,
            "hujan meteor Perseid/Geminid puncak, siklus 70 dtk");
        isTrue(LiveLogic.holidayApproachFactor("KR",8,13)==0.35f
            &&LiveLogic.holidayApproachFactor("KR",8,14)==0.65f
            &&LiveLogic.holidayApproachFactor("KR",8,15)==0f
            &&LiveLogic.holidayApproachFactor("KR",8,16)==0.45f
            &&LiveLogic.holidayApproachFactor("JP",12,31)==0.65f
            &&LiveLogic.holidayApproachFactor("JP",1,2)==0.45f
            &&LiveLogic.holidayApproachFactor("OTHER",8,14)==0f,
            "hari libur bertahap pasang 2 hari, bongkar sesudah");
        isTrue(LiveLogic.animalActivity("dragonfly",7,15)==0f
            &&LiveLogic.animalActivity("dragonfly",10,28)>0.4f
            &&LiveLogic.animalActivity("dragonfly",14,36)
                <LiveLogic.animalActivity("dragonfly",10,28)
            &&LiveLogic.animalActivity("swallow",7,5)==0f
            &&LiveLogic.heatShimmerFactor(35,14,0)>0.5f
            &&LiveLogic.heatShimmerFactor(28,14,0)==0f
            &&LiveLogic.heatShimmerFactor(35,14,61)==0f,
            "binatang ekologi suhu/jam + fatamorgana panas");
        isTrue(LiveLogic.metarFogFactor(0.8,"OVC","FG")>0.9f
            &&LiveLogic.metarFogFactor(16,"CLR","")==0f
            &&LiveLogic.effectiveVisibilityKm(20,0.8,600000)==0.8
            &&LiveLogic.effectiveVisibilityKm(20,0.8,7200000)==20
            &&LiveLogic.planeScaleForAltitude(2000)
                >LiveLogic.planeScaleForAltitude(11000),
            "METAR kabut silang-periksa + skala pesawat ketinggian");
        double[] polaris=LiveLogic.starAltAz(2.53,89.26,37.57,10);
        double[] meridian=LiveLogic.starAltAz(6.0,0,37.57,6.0);
        isTrue(Math.abs(polaris[0]-37.57)<2
            &&Math.abs(meridian[1]-180)<2
            &&LiveLogic.starAltAz(Double.NaN,0,37,6)[0]==-90,
            "rasi sidereal alt/az asli Polaris + meridian");
        isTrue(LiveLogic.touchPulse(800)>0.95f
            &&LiveLogic.touchPulse(2000)==0f
            &&"magpie".equals(LiveLogic.touchZone("KR",0.2,0.08))
            &&"namsan".equals(LiveLogic.touchZone("KR",0.83,0.47))
            &&"lantern".equals(LiveLogic.touchZone("JP",0.82,0.82))
            &&"water".equals(LiveLogic.touchZone("KR",0.5,0.97))
            &&"lighthouse".equals(LiveLogic.touchZone("OTHER",0.8,0.57)),
            "sentuhan halus denyut + zona per scene");
        // v4.0.7 mesin lancar: EMA + pacing adaptif 60<->30
        double ema=LiveLogic.drawEmaUpdate(0,20);
        for(int i=0;i<60;i++)ema=LiveLogic.drawEmaUpdate(ema,20);
        isTrue(ema>19&&ema<21
            &&LiveLogic.drawEmaUpdate(10,Double.NaN)<10
            &&LiveLogic.drawEmaUpdate(10,10000)<=17.2,
            "EMA waktu draw stabil + clamp sampel macet");
        isTrue(LiveLogic.adaptiveFrameTargetNs(16666667L,20,2000)
                ==33333333L
            &&LiveLogic.adaptiveFrameTargetNs(16666667L,20,500)
                ==16666667L
            &&LiveLogic.adaptiveFrameTargetNs(16666667L,8,5000)
                ==16666667L
            &&LiveLogic.adaptiveFrameTargetNs(33333333L,5,4000)
                ==16666667L
            &&LiveLogic.adaptiveFrameTargetNs(33333333L,10,9000)
                ==33333333L
            &&LiveLogic.adaptiveFrameTargetNs(33333333L,
                Double.NaN,9000)==33333333L,
            "pacing adaptif 60 turun 30 rata, naik lagi hysteresis");
        isTrue(LiveLogic.quantizeSkyColor(0xFF3D7FB8)==0xFF3878B8
            &&LiveLogic.quantizeSkyColor(0xFF000000)==0xFF000000,
            "kuantisasi warna langit cache gradien");
        isTrue(LiveLogic.moonPhaseCacheKey(0.5,true,0xFFF4EBD4)
                ==LiveLogic.moonPhaseCacheKey(0.504,true,0xFFF4EBD4)
            &&LiveLogic.moonPhaseCacheKey(0.5,true,0xFFF4EBD4)
                !=LiveLogic.moonPhaseCacheKey(0.5,false,0xFFF4EBD4)
            &&LiveLogic.moonPhaseCacheKey(-1,true,0xFFF4EBD4)
                !=LiveLogic.moonPhaseCacheKey(1,true,0xFFF4EBD4),
            "kunci cache sprite fase bulan terkuantisasi");
        // v4.0.7 widget: label cuaca + baris bawah
        isTrue("Cerah".equals(LiveLogic.weatherLabelId(0))
            &&"Mendung".equals(LiveLogic.weatherLabelId(3))
            &&"Kabut".equals(LiveLogic.weatherLabelId(45))
            &&"Gerimis".equals(LiveLogic.weatherLabelId(53))
            &&"Hujan".equals(LiveLogic.weatherLabelId(63))
            &&"Salju".equals(LiveLogic.weatherLabelId(73))
            &&"Badai".equals(LiveLogic.weatherLabelId(95)),
            "label kondisi cuaca widget dari kode WMO");
        isTrue(LiveLogic.widgetSubLine("Namsan Korea",
                "Musim dingin","Seollal","Bulan purnama")
                .contains("Seollal")
            &&LiveLogic.widgetSubLine("Namsan Korea",
                "Musim dingin",null,"Bulan purnama")
                .contains("Musim dingin")
            &&LiveLogic.widgetSubLine("Mercusuar Sailfish",
                "Musim kemarau",null,null)
                .equals("Mercusuar Sailfish \u00b7 Musim kemarau"),
            "baris bawah widget hari besar/musim/fase bulan");
        // v4.0.9 Namsan rombak referensi: siluet senja + menara kedua
        isTrue(LiveLogic.namsanSilhouette409(0.01)>0.99
            &&LiveLogic.namsanSilhouette409(0.60)==0
            &&LiveLogic.namsanSilhouette409(-0.40)==0
            &&LiveLogic.namsanSilhouette409(0.06)>0.3
            &&LiveLogic.namsanSilhouette409(0.06)<0.9,
            "siluet Namsan puncak di horizon, nol siang/malam");
        isTrue(LiveLogic.secondTowerRatio409()>0.36
            &&LiveLogic.secondTowerRatio409()<0.46,
            "menara samping kecil proporsional v4.0.10, tidak kegedean");
        System.out.println("Uji LiveLogic/LiveState: "+checks+" pemeriksaan, "
            +failures+" gagal");
        if(failures>0)System.exit(1);
    }
}
