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
        if(!(Math.abs(want-got)<=eps)){ // v4.0.22 NaN harus GAGAL, bukan lolos
            failures++;
            System.out.println("GAGAL "+name+": mau="+want+" dapat="+got);
        }
    }
    private static void isTrue(boolean cond,String name){
        checks++;
        if(!cond){ failures++; System.out.println("GAGAL "+name); }
    }

    public static void main(String[] args){
        // Musim: Korea 4 musim, bunga ceri semi bukan salju
        eq("spring",LiveLogic.seasonKey(37.5,4),"semi Korea April");
        eq("summer",LiveLogic.seasonKey(37.5,7),"panas Korea Juli");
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
            65,4.0,18.0,3.0,42,55,0.0,45,425,1010,true,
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
        near(2438.4,LiveLogic.feetToMeters(8000),0.1,"kaki ke meter");
        near(-1,LiveLogic.feetToMeters(0),0.001,"kaki kosong");
        eq("Seollal",LiveLogic.holidayVisualName("Lunar New Year"),"libur seollal");
        eq("Natal",LiveLogic.holidayVisualName("Christmas Day"),"libur natal");
        eq("Tahun Baru",LiveLogic.holidayVisualName("New Year's Day"),"libur tahun baru");
        // v3.6.1 kalender per scene Korea/Mercusuar
        eq("rainy",LiveLogic.sceneSeasonKey("JP",-7.0,4),"kunci lama JP jatuh Mercusuar hujan April");
        eq("winter",LiveLogic.sceneSeasonKey("KR",-33.8,12),"scene KR dingin Desember walau HP selatan");
        eq("dry",LiveLogic.sceneSeasonKey("JP",37.5,7),"kunci lama JP kemarau Juli");
        eq("autumn",LiveLogic.sceneSeasonKey("KR",37.5,10),"scene KR gugur Oktober");
        eq("rainy",LiveLogic.sceneSeasonKey("OTHER",-7.0,1),"mercusuar hujan lokasi asli");
        eq("rainy",LiveLogic.sceneSeasonKey("OTHER",36.97,12),"mercusuar hujan walau HP di Korea");
        eq("dry",LiveLogic.sceneSeasonKey("OTHER",36.97,7),"mercusuar kemarau walau HP di Korea");
        eq("Asia/Seoul",LiveLogic.sceneTimeZoneId("KR"),"zona KR");
        eq(null,LiveLogic.sceneTimeZoneId("JP"),"kunci lama JP zona perangkat");
        eq(null,LiveLogic.sceneTimeZoneId("OTHER"),"zona mercusuar perangkat");
        eq("Seollal",LiveLogic.holidayTableName("KR",2026,2,17),"tabel Seollal");
        eq("Chuseok",LiveLogic.holidayTableName("KR",2026,9,25),"tabel Chuseok");
        eq("Hari Anak",LiveLogic.holidayTableName("KR",2026,5,5),"tabel Hari Anak KR");
        eq(null,LiveLogic.holidayTableName("JP",2026,5,5),"tanggalan lama JP tidak aktif");
        eq(null,LiveLogic.holidayTableName("JP",2026,2,3),"event lama JP tidak aktif");
        eq(null,LiveLogic.holidayTableName("JP",2026,8,15),"event lama JP Agustus tidak aktif");
        eq(null,LiveLogic.holidayTableName("KR",2026,2,3),"3 Feb bukan hari besar KR");
        eq(null,LiveLogic.holidayTableName("JP",2026,8,17),"kunci lama JP tanpa tanggalan");
        eq("Tahun Baru Masehi",LiveLogic.holidayTableName("OTHER",2026,1,1),"Mercusuar hari besar Indonesia");
        eq(null,LiveLogic.holidayVisualNameFor("JP","Children's Day"),"live lama JP tidak dipetakan");
        eq("Hari Anak",LiveLogic.holidayVisualNameFor("KR","Children's Day"),"live Children KR Hari Anak");
        eq("Gwangbokjeol",LiveLogic.holidayVisualNameFor("KR","Liberation Day"),"live Liberation KR");
        eq("Seollal",LiveLogic.holidayVisualNameFor("KR","Lunar New Year"),"live Seollal KR");
        eq("samsung",LiveLogic.brandFamily("samsung","samsung"),"merek samsung");
        eq("vivo",LiveLogic.brandFamily("vivo","iQOO"),"merek vivo iqoo");
        eq("lain",LiveLogic.brandFamily("Google","Pixel"),"merek lain");


        // provider gratis tanpa key + TTL + NOAA area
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
        near(0.0,LiveLogic.koreaFogFactor(0,0.5),0.001,
            "cerah vis rendah tetap tanpa kabut v4.0.23");
        near(0.0,LiveLogic.koreaFogFactor(1,0.5),0.001,
            "cerah sebagian tanpa kabut v4.0.23");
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

        // v3.8.0 audit perbaikan KR/Mercusuar/live/panel/latar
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
            "kode KR utama walau koordinat luar Korea");
        eq("OTHER",LiveLogic.detectedCountryKey("JP",37.57,126.98),
            "kode lama JP jatuh Mercusuar");
        eq("OTHER",LiveLogic.detectedCountryKey("ID",37.57,126.98),
            "kode negara lain mercusuar");
        eq("KR",LiveLogic.detectedCountryKey("",36.97,127.54),
            "koordinat Eumseong Korea");
        eq("KR",LiveLogic.detectedCountryKey("",35.18,129.08),
            "koordinat Busan Korea bukan Kyushu");
        eq("OTHER",LiveLogic.detectedCountryKey("",33.59,130.40),
            "koordinat Fukuoka jatuh Mercusuar");
        eq("OTHER",LiveLogic.detectedCountryKey("",35.68,139.69),
            "koordinat Tokyo jatuh Mercusuar");
        eq("OTHER",LiveLogic.detectedCountryKey("",43.06,141.35),
            "koordinat Sapporo jatuh Mercusuar");
        eq("OTHER",LiveLogic.detectedCountryKey("",26.21,127.68),
            "koordinat Naha jatuh Mercusuar");
        eq("OTHER",LiveLogic.detectedCountryKey("",35.47,133.05),
            "koordinat Matsue jatuh Mercusuar");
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
        eq("Hansik",LiveLogic.holidayTableName("KR",2026,4,6),
            "Hansik 2026 Dongji KST+105=6 Apr");
        eq("Dano",LiveLogic.holidayTableName("KR",2026,6,19),"Dano");
        eq("Yudu",LiveLogic.holidayTableName("KR",2026,7,28),"Yudu");
        eq("Chilseok",LiveLogic.holidayTableName("KR",2026,8,19),"Chilseok");
        eq("Baekjung",LiveLogic.holidayTableName("KR",2026,8,27),"Baekjung");
        eq("Jungyangjeol",LiveLogic.holidayTableName("KR",2026,10,19),
            "Jungyangjeol 2026 lunar 9/9 KST 19 Okt");
        eq("Dongji",LiveLogic.holidayTableName("KR",2026,12,22),"Dongji");
        eq(null,LiveLogic.holidayTableName("KR",2026,12,17),
            "hari biasa bukan hari libur");
        eq("Hari Kemerdekaan RI",
            LiveLogic.holidayTableName("OTHER",2026,8,17),
            "Mercusuar Kemerdekaan Indonesia");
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
        isTrue(LiveLogic.flagWindFactor(8)>0.1
            &&LiveLogic.flagWindFactor(8)<0.3,"bendera sepoi terangkat");
        isTrue(LiveLogic.flagWindFactor(18)>0.6
            &&LiveLogic.flagWindFactor(18)<0.9
            &&LiveLogic.flagWindFactor(18)>LiveLogic.flagWindFactor(8),
            "bendera angin kencang berkibar kuat");
        isTrue(LiveLogic.flagHalfMast("Hyeonchungil")
            &&!LiveLogic.flagHalfMast("Samiljeol")
            &&!LiveLogic.flagHalfMast("Gwangbokjeol")
            &&!LiveLogic.flagHalfMast("Hangeul")
            &&!LiveLogic.flagHalfMast(null),
            "setengah tiang hanya Hyeonchungil");
        isTrue(LiveLogic.lowerPierMode("Gwangbokjeol")==1
            &&LiveLogic.lowerPierMode("Samiljeol")==1
            &&LiveLogic.lowerPierMode("Hyeonchungil")==1
            &&LiveLogic.lowerPierMode("Gaecheonjeol")==1
            &&LiveLogic.lowerPierMode("Hangeul")==1,
            "lower pier nasional bendera tiang utama");
        isTrue(LiveLogic.lowerPierMode("Seollal")==2
            &&LiveLogic.lowerPierMode("Chuseok")==2
            &&LiveLogic.lowerPierMode("Buddha")==2
            &&LiveLogic.lowerPierMode("Dongji")==2,
            "lower pier tradisional lampion");
        isTrue(LiveLogic.lowerPierMode(null)==0
            &&LiveLogic.lowerPierMode("Hari Anak")==0
            &&LiveLogic.lowerPierMode("Natal")==0
            &&LiveLogic.lowerPierMode("Tahun Baru")==0,
            "lower pier biasa lampu pendar");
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
            "kembang api besar puncak tepat 00.00");
        isTrue(LiveLogic.fireworksIntensity(1,1,0.5)>0.5
            &&LiveLogic.fireworksIntensity(1,1,0.5)<1.0,
            "kembang api mereda sesudah 00.00");
        near(0.0,LiveLogic.fireworksIntensity(1,1,1.0),0.001,
            "kembang api berhenti 01.00");
        isTrue(LiveLogic.gwangbokYears(2026)==81
            &&LiveLogic.gwangbokYears(1945)==0,
            "tahun Gwangbokjeol dari 1945");
        isTrue(LiveLogic.gwangbokDroneVisible(20.0,false)
            &&LiveLogic.gwangbokDroneVisible(21.99,false)
            &&!LiveLogic.gwangbokDroneVisible(19.99,false)
            &&!LiveLogic.gwangbokDroneVisible(22.0,false)
            &&LiveLogic.gwangbokDroneVisible(12.0,true),
            "drone Gwangbokjeol jam 20-22");
        isTrue(LiveLogic.gwangbokDroneVariation(20.0,false,0)==0
            &&LiveLogic.gwangbokDroneVariation(20.11,false,0)==1
            &&LiveLogic.gwangbokDroneVariation(20.21,false,0)==2
            &&LiveLogic.gwangbokDroneVariation(20.31,false,0)==3
            &&LiveLogic.gwangbokDroneVariation(20.41,false,0)==4
            &&LiveLogic.gwangbokDroneVariation(20.51,false,0)==0
            &&LiveLogic.gwangbokDroneVariation(12.0,true,24000L)==2,
            "variasi drone tulisan bendera istana mugunghwa namsan");
        isTrue(LiveLogic.gwangbokDroneFade(20.0,false,0)==0
            &&LiveLogic.gwangbokDroneFade(20.05,false,0)>0.9
            &&LiveLogic.gwangbokDroneFade(20.099,false,0)<0.1,
            "cahaya drone muncul bertahap tidak langsung");
        near(0.0,LiveLogic.fireworksIntensity(6,15,0.0),0.001,
            "tidak ada kembang api di luar tahun baru");
        isTrue(LiveLogic.newYearCountdown(12,31,86390/3600.0,false,0)==10
            &&LiveLogic.newYearCountdown(12,31,86395/3600.0,false,0)==5
            &&LiveLogic.newYearCountdown(12,31,86399.5/3600.0,false,0)==1
            &&LiveLogic.newYearCountdown(12,31,86389/3600.0,false,0)==-1
            &&LiveLogic.newYearCountdown(1,1,0,false,0)==-1,
            "countdown drone 23.59.50 angka 10 ke 1");
        isTrue(LiveLogic.newYearHappyFade(1,1,0,false,0)==0
            &&LiveLogic.newYearHappyFade(1,1,2/3600.0,false,0)>0.9
            &&LiveLogic.newYearHappyFade(1,1,9/3600.0,false,0)==0
            &&LiveLogic.newYearHappyFade(12,31,23.99,false,0)==0,
            "drone Happy New Year tepat sesudah countdown");
        isTrue(LiveLogic.newYearGrandProgress(1,1,2.9/3600.0,false,0)==-1
            &&LiveLogic.newYearGrandProgress(1,1,3/3600.0,false,0)==0
            &&LiveLogic.newYearGrandProgress(1,1,6.5/3600.0,false,0)>0.4
            &&LiveLogic.newYearGrandProgress(1,1,10/3600.0,false,0)==-1,
            "kembang api raksasa meluncur sesudah ucapan drone");
        isTrue(LiveLogic.newYearFireworksPaused(12,31,86395/3600.0,false,0)
            &&LiveLogic.newYearFireworksPaused(1,1,1/3600.0,false,0)
            &&!LiveLogic.newYearFireworksPaused(1,1,5/3600.0,false,0)
            &&!LiveLogic.newYearFireworksPaused(12,31,23.5,false,0),
            "kembang api biasa jeda selama countdown dan ucapan");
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

        // ===== v4.0.48 tanggalan lama dihapus =====
        isTrue(LiveLogic.holidayTableName("JP",2026,1,1)==null
            &&LiveLogic.holidayTableName("JP",2026,7,7)==null
            &&LiveLogic.holidayTableName("JP",2026,8,15)==null
            &&LiveLogic.holidayTableName("JP",2026,12,25)==null,
            "tanggalan lama tidak menghasilkan event");
        isTrue(LiveLogic.holidayVisualNameFor("JP","New Year's Day")==null
            &&LiveLogic.resolveHolidayName("JP",2026,5,6,
                "Substitute Holiday")==null,
            "nama live lama tidak dihidupkan lagi");
        isTrue("Hari Anak".equals(LiveLogic.holidayVisualNameFor(
                "KR","Children's Day"))
            &&"Seollal".equals(LiveLogic.holidayTableName(
                "KR",2026,2,17)),
            "kalender Korea tetap utuh sesudah penghapusan");

        // v3.9.1 audit memori aset maksimal
        eq(1080,LiveLogic.decodeNeedW(1080),"decodeNeedW 1080");
        eq(1440,LiveLogic.decodeNeedW(1440),"decodeNeedW 1440");
        eq(1600,LiveLogic.decodeNeedW(2160),"decodeNeedW foldable clamp");
        eq(360,LiveLogic.decodeNeedW(320),"decodeNeedW split kecil");
        isTrue(LiveLogic.stagingCapBytes(1440)<=40L*1024*1024
            &&LiveLogic.stagingCapBytes(720)>=24L*1024*1024
            &&LiveLogic.stagingCapBytes(720)<=40L*1024*1024,
            "cap staging prewarm terbatas");
        isTrue(LiveLogic.spriteNeedW("sprites/branch.png",1440)>1200
            &&LiveLogic.spriteNeedW("sprites/magpie-fly-0.png",1440)<400
            &&LiveLogic.spriteNeedW("sprites/cherry.png",1440)<180,
            "needW sprite sesuai lebar tampil");
        isTrue(LiveLogic.decodeBucket(1080,2400)
            !=LiveLogic.decodeBucket(1080,1200),
            "bucket decode ikut tinggi surface");


        // v4.0.48 substitute/citizen lama tidak aktif
        isTrue(LiveLogic.holidayTableName("JP",2026,5,6)==null
            &&LiveLogic.holidayTableName("JP",2026,9,22)==null
            &&LiveLogic.resolveHolidayName("JP",2026,9,22,
                "Citizen's Holiday")==null,
            "pengganti/warga lama tidak menghasilkan event");

        // v4.0.25 train simulasi/heli bergantian (panel saja)
        isTrue(LiveLogic.starlinkSimProgress(0,true)==0
            &&LiveLogic.starlinkSimProgress(9000,true)==0.5
            &&LiveLogic.starlinkSimProgress(18000,true)<0
            &&LiveLogic.heliProgress(27000,true)==0.5,
            "progres train simulasi/heli bergantian");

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

        // v4.0.32 gerakan magpie lama disempurnakan
        float[] mp=new float[6], mf=new float[5];
        LiveLogic.magpiePerchPose432(12180L,-1,-1,8,3,0,mp);
        double crouchY=mp[1], crouchScale=mp[4];
        LiveLogic.magpiePerchPose432(12400L,-1,-1,8,3,0,mp);
        isTrue(crouchY>0.001&&crouchScale<0.95&&mp[1]<-0.004,
            "hop magpie ancang-ancang jongkok lalu melayang");
        LiveLogic.magpiePerchPose432(29900L,-1,-1,8,3,0,mp);
        isTrue(mp[5]==-1&&mp[3]<0.6,
            "hop magpie berputar badan di udara, bukan flip seketika");
        boolean perchBounded=true; double maxStep=0;
        float[] prevMp=new float[6];
        LiveLogic.magpiePerchPose432(0,-1,-1,20,8,0,prevMp);
        for(long t=16;t<97000;t+=16){
            LiveLogic.magpiePerchPose432(t,-1,-1,20,8,0,mp);
            if(Math.abs(mp[0])>0.02||Math.abs(mp[1])>0.02
                    ||mp[3]<0.16||mp[3]>1||mp[4]<0.90||mp[4]>1.05)
                perchBounded=false;
            maxStep=Math.max(maxStep,Math.abs(mp[0]-prevMp[0]));
            System.arraycopy(mp,0,prevMp,0,6);
        }
        isTrue(perchBounded&&maxStep<0.002,
            "pose hinggap magpie terbatas dan kontinu antarframe");
        LiveLogic.magpiePerchPose432(5000L,0.05,-1,8,3,0,mp);
        isTrue(mp[5]==1&&mp[4]<0.94&&mp[1]>0.002,
            "ancang-ancang lepas landas magpie jongkok condong");
        LiveLogic.magpiePerchPose432(5000L,-1,0,8,3,0,mp);
        double settle0=Math.abs(mp[1]);
        LiveLogic.magpiePerchPose432(5000L,-1,1.2,8,3,0,mp);
        isTrue(settle0>0.002&&Math.abs(mp[1])<settle0*0.25,
            "settle mendarat magpie teredam, tidak membeku seketika");
        LiveLogic.magpieFlightPose432(0,false,0,8,3,0,mf);
        isTrue(Math.abs(mf[0]-0.252)<1e-6
                &&Math.abs(mf[1]-0.0895)<1e-6&&mf[2]<-5,
            "lepas landas magpie mulai di dahan pitch naik");
        LiveLogic.magpieFlightPose432(1,false,0,8,3,0,mf);
        isTrue(mf[0]>0.59&&mf[1]<-0.15,
            "lepas landas magpie keluar atas layar");
        LiveLogic.magpieFlightPose432(0.55,true,0,8,3,0,mf);
        double approachPitch=mf[2];
        LiveLogic.magpieFlightPose432(0.90,true,0,8,3,0,mf);
        isTrue(approachPitch<0&&mf[2]>8,
            "pulang magpie menukik lalu flare hidung naik");
        LiveLogic.magpieFlightPose432(1,true,0,8,3,0,mf);
        isTrue(Math.abs(mf[0]-0.252)<1e-6
                &&Math.abs(mf[1]-0.0895)<1e-6,
            "mendarat magpie tepat kembali ke titik dahan");
        double flapLaunch=LiveLogic.magpieFlapCycles432(
            1.0,false,8,3,0);
        double flapGlide=LiveLogic.magpieFlapCycles432(
            4.7,false,8,3,0)-LiveLogic.magpieFlapCycles432(
            3.7,false,8,3,0);
        double flapFlare=LiveLogic.magpieFlapCycles432(
            5.7,true,8,3,0)-LiveLogic.magpieFlapCycles432(
            4.7,true,8,3,0);
        isTrue(flapLaunch>1.7&&flapGlide<1.0&&flapFlare>1.5,
            "tempo kepakan magpie kuat-meluncur-flare");
        boolean flightBounded=true;
        for(int i=0;i<=100;i++){
            LiveLogic.magpieFlightPose432(i/100.0,i%2==0,1,44,18,1,mf);
            if(mf[2]<-28||mf[2]>16||mf[3]<0.0359||mf[3]>0.042
                    ||mf[4]<0||mf[4]>=12)flightBounded=false;
        }
        isTrue(flightBounded,
            "pitch ukuran fase kepakan magpie terbatas saat badai");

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
        isTrue(LiveLogic.childrensDayBalloonFade(16.5,0)>0.99
            &&LiveLogic.childrensDayBalloonFade(15.2,0)>0
            &&LiveLogic.childrensDayBalloonFade(15.2,0)<1
            &&LiveLogic.childrensDayBalloonFade(12,0)==0
            &&LiveLogic.childrensDayBalloonFade(19.5,0)==0
            &&LiveLogic.childrensDayBalloonFade(16.5,61)==0
            &&LiveLogic.childrensDayBalloonFade(16.5,95)==0
            &&LiveLogic.childrensDayBalloonFade(Double.NaN,0)==0,
            "balon Hari Anak sore saja, memudar halus, hujan/badai ditahan");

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
        isTrue(LiveLogic.celestialAlphaTarget(0.9f,0)<0.09f
            &&LiveLogic.celestialAlphaTarget(0.4f,0.6f)<0.09f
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
        // v4.0.17 bug krusial matahari malam/bertumpuk
        near(0.0,LiveLogic.sunDiscFade(-0.8),0.001,
            "matahari tenggelam: cakram hilang total");
        near(0.0,LiveLogic.sunDiscFade(-6),0.001,
            "malam: tidak ada matahari oranye");
        near(1.0,LiveLogic.sunDiscFade(5),0.001,
            "siang: cakram matahari penuh");
        boolean neverBoth=true;
        for(double alt=-12;alt<=12;alt+=0.25)
            if(LiveLogic.sunDiscFade(alt)>0.01f
                &&LiveLogic.moonNightFade(alt,30)>0.01f)
                neverBoth=false;
        isTrue(neverBoth,
            "matahari dan bulan tidak pernah tampil bersama");
        // v4.0.19 bulan menyatu langit gradasi bergerak
        isTrue(LiveLogic.moonSkyAlpha(35,0)<0.25f
            &&LiveLogic.moonSkyAlpha(35,0)>0.08f,
            "bulan siang alpha rendah menyatu langit");
        isTrue(LiveLogic.moonSkyAlpha(0,0)>0.5f
            &&LiveLogic.moonSkyAlpha(0,0)<0.75f,
            "bulan senja alpha menengah");
        near(1.0,LiveLogic.moonSkyAlpha(-16,0),0.001,
            "bulan malam alpha penuh");
        isTrue(LiveLogic.moonSkyAlpha(-16,0.9)
            <0.35f*LiveLogic.moonSkyAlpha(-16,0),
            "awan tebal menipiskan bulan kuat");
        isTrue(LiveLogic.moonSkyGlow(35,0)<0.1f,
            "siang tanpa halo bulan tebal");
        isTrue(LiveLogic.moonSkyGlow(0,0)>0.2f
            &&LiveLogic.moonSkyGlow(-16,0)>0.75f,
            "glow bulan tumbuh senja ke malam");
        isTrue(LiveLogic.moonSkyGlow(-16,1)
            <LiveLogic.moonSkyGlow(-16,0),
            "mendung penuh meredam glow bulan");
        int tintDay433=LiveLogic.moonSkyTint(35);
        int tintDusk433=LiveLogic.moonSkyTint(1);
        int tintNight433=LiveLogic.moonSkyTint(-16);
        isTrue(((tintDay433)&0xFF)>((tintDay433>>16)&0xFF),
            "tint siang biru-keperakan (biru>merah)");
        isTrue(((tintDusk433>>16)&0xFF)>((tintDusk433)&0xFF)+20,
            "tint senja krem-persik hangat");
        isTrue(((tintNight433>>16)&0xFF)>=240
            &&((tintNight433)&0xFF)>=210,
            "tint malam krem-perak terang");
        boolean moonMono=true; float prevA=-1f,prevG=-1f;
        for(double alt=30;alt>=-18;alt-=0.5){
            float a=LiveLogic.moonSkyAlpha(alt,0.1);
            float g=LiveLogic.moonSkyGlow(alt,0.1);
            if(a<prevA-0.001f||g<prevG-0.001f)moonMono=false;
            prevA=a; prevG=g;
        }
        isTrue(moonMono,"alpha+glow bulan monoton saat scrub senja");
        near(0,LiveLogic.celestialSeparationDeg(20,180,20,180),
            0.001,"separasi benda sama nol");
        near(90,LiveLogic.celestialSeparationDeg(0,90,0,180),
            0.01,"separasi alt-az siku-siku");
        near(0.0,LiveLogic.moonSkyFade(5,20,5),0.001,
            "bulan menumpuk matahari disembunyikan");
        near(1.0,LiveLogic.moonSkyFade(5,20,60),0.001,
            "bulan jauh dari matahari tampil siang");
        near(1.0,LiveLogic.moonSkyFade(-6,20,5),0.001,
            "matahari tenggelam bulan bebas di titik sama");
        near(0.0,LiveLogic.moonSkyFade(-16,-5,90),0.001,
            "bulan bawah cakrawala tetap hilang");
        isTrue(LiveLogic.moonSkyAlpha(Double.NaN,0)==0f
            &&LiveLogic.moonSkyGlow(Double.NaN,0)==0f,
            "elevasi NaN bulan aman hilang");
        // v4.0.19b langit mengikuti bulan + bintang menghindar
        isTrue(LiveLogic.moonSkyLight(-16,0,1,40)>0.8f,
            "purnama malam langit sekitar bulan terang");
        isTrue(LiveLogic.moonSkyLight(35,0,1,40)<0.1f,
            "siang langit bulan nyaris nol");
        isTrue(LiveLogic.moonSkyLight(-16,0,1,40)
            >LiveLogic.moonSkyLight(-16,0,0.2,40),
            "fase penuh lebih terang dari sabit");
        isTrue(LiveLogic.moonSkyLight(-16,0,1,4)
            >=LiveLogic.moonSkyLight(-16,0,1,50),
            "bulan rendah horizon menyala lembut");
        isTrue(LiveLogic.moonSkyLight(-16,0.95,1,40)
            <0.4f*LiveLogic.moonSkyLight(-16,0,1,40),
            "awan tebal meredam langit bulan");
        isTrue(LiveLogic.moonSkyLight(Double.NaN,0,1,40)==0f,
            "langit bulan NaN aman");
        near(0.0,LiveLogic.starMoonDim(0.5,1f),0.001,
            "bintang di cakram bulan hilang");
        near(0.0,LiveLogic.starMoonDim(2.2,1f),0.001,
            "bintang di glow dekat bulan hilang");
        near(1.0,LiveLogic.starMoonDim(7.0,1f),0.001,
            "bintang jauh dari bulan penuh");
        near(1.0,LiveLogic.starMoonDim(0.5,0f),0.001,
            "bulan redup bintang tidak diganggu");
        boolean starMono=true; float prevD=-1f;
        for(double dd=0;dd<=9;dd+=0.25){
            float v=LiveLogic.starMoonDim(dd,0.9f);
            if(v<prevD-0.001f)starMono=false;
            prevD=v;
        }
        isTrue(starMono,"bintang pulih kontinu menjauhi bulan");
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
            &&LiveLogic.holidayApproachFactor("JP",12,31)==0f
            &&LiveLogic.holidayApproachFactor("JP",1,2)==0f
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
        isTrue(LiveLogic.aircraftKind("KAL901","B77W","A5",false,11000)==LiveLogic.AC_WIDE
            &&LiveLogic.aircraftKind("AAR202","A321","A3",false,9000)==LiveLogic.AC_COMPACT
            &&LiveLogic.aircraftKind("FDX123","B77F","A5",false,10000)==LiveLogic.AC_CARGO
            &&LiveLogic.aircraftKind("RCH456","C17","A5",true,9000)==LiveLogic.AC_MIL_CARGO
            &&LiveLogic.aircraftKind("DUKE01","MQ9","B6",true,6000)==LiveLogic.AC_MIL_DRONE
            &&LiveLogic.aircraftKind("PAT22","H60","A7",true,800)==LiveLogic.AC_MIL_HELI
            &&LiveLogic.aircraftKind("HL1234","EC45","A7",false,600)==LiveLogic.AC_HELI
            &&LiveLogic.aircraftKind("NASA905","","",false,8000)==LiveLogic.AC_SHUTTLE
            &&LiveLogic.aircraftKind("ROKAF1","F35","A6",true,9000)==LiveLogic.AC_FIGHTER
            &&LiveLogic.aircraftKind("KAL901","","",false,11000)==LiveLogic.AC_WIDE
            &&LiveLogic.aircraftContrail(LiveLogic.AC_WIDE)
            &&!LiveLogic.aircraftContrail(LiveLogic.AC_MIL_DRONE)
            &&!LiveLogic.aircraftContrail(LiveLogic.AC_MIL_HELI)
            &&!LiveLogic.aircraftContrail(LiveLogic.AC_SHUTTLE),
            "v4.0.23 jenis pesawat terdeteksi ADS-B + contrail");
        isTrue(LiveLogic.satelliteKind(25544)==LiveLogic.SAT_ISS
            &&LiveLogic.satelliteKind(48274)==LiveLogic.SAT_TIANGONG
            &&LiveLogic.satelliteKind(20580)==LiveLogic.SAT_HUBBLE
            &&"Tiangong".equals(LiveLogic.satelliteName(LiveLogic.SAT_TIANGONG))
            &&"Hubble".equals(LiveLogic.satelliteName(LiveLogic.SAT_HUBBLE)),
            "v4.0.23 jenis satelit ISS/Tiangong/Hubble");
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
            &&!"lantern".equals(LiveLogic.touchZone("JP",0.82,0.82))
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
        isTrue(LiveLogic.adaptiveFrameTargetNs(16666667L,20,3000)
                ==33333333L
            &&LiveLogic.adaptiveFrameTargetNs(16666667L,20,2000)
                ==16666667L
            &&LiveLogic.adaptiveFrameTargetNs(16666667L,14,9000)
                ==16666667L
            &&LiveLogic.adaptiveFrameTargetNs(33333333L,5,7000)
                ==16666667L
            &&LiveLogic.adaptiveFrameTargetNs(33333333L,5,4000)
                ==33333333L
            &&LiveLogic.adaptiveFrameTargetNs(33333333L,10,9000)
                ==33333333L
            &&LiveLogic.adaptiveFrameTargetNs(33333333L,
                Double.NaN,9000)==33333333L,
            "pacing adaptif 60 turun 30 rata, naik lagi hysteresis");
        // sensor cahaya dibuang v4.0.21: tidak ada dim lux
        // v4.0.23 kuantisasi langit langkah 2 + pembulatan
        // (dulu 5-bit langkah 8 potong-bawah: senja melangkah)
        isTrue(LiveLogic.quantizeSkyColor(0xFFFFFFFF)==0xFFFFFFFF,
            "kuantisasi putih langit");
        isTrue(LiveLogic.quantizeSkyColor(0xFF123456)==0xFF123456,
            "kuantisasi warna gelap langit");
        isTrue(LiveLogic.quantizeSkyColor(0xFF3D7FB8)==0xFF3E80B8
            &&LiveLogic.quantizeSkyColor(0xFF000000)==0xFF000000,
            "kuantisasi warna langit cache gradien");
        {
            // kontinuitas: sapu semua nilai kanal, galat <=1,
            // langkah antar nilai berurutan <=2, monoton naik
            boolean okQ=true; int prevQ=-1;
            for(int v=0;v<=255;v++){
                int q=LiveLogic.quantizeSkyColor(
                    0xFF000000|(v<<16)|(v<<8)|v)&0xFF;
                if(Math.abs(q-v)>1||q<prevQ||q-prevQ>2)okQ=false;
                prevQ=q;
            }
            isTrue(okQ,"kuantisasi langit kontinu langkah<=2 galat<=1");
            // urutan warna senja bergerak pelan: hasil
            // terkuantisasi tidak pernah melompat >2/kanal
            boolean okDusk=true; int prevC=-1;
            for(int i=0;i<=200;i++){
                float f=i/200f;
                int r=Math.round(0x6B+(0xF0-0x6B)*f);
                int g=Math.round(0x44+(0x8A-0x44)*f);
                int b=Math.round(0x70+(0x4E-0x70)*f);
                int qc=LiveLogic.quantizeSkyColor(
                    0xFF000000|(r<<16)|(g<<8)|b);
                if(prevC>=0)for(int sh=0;sh<24;sh+=8)
                    if(Math.abs(((qc>>sh)&0xFF)
                        -((prevC>>sh)&0xFF))>2)okDusk=false;
                prevC=qc;
            }
            isTrue(okDusk,"gradasi senja terkuantisasi tanpa langkah");
        }
        // v4.0.38 gradasi langit kubik monoton: turunan
        // kontinu (beda kedua kecil), tanpa overshoot,
        // ujung persis anchor pertama
        {
            int[] anch={0xFF35424F,0xFF46525E,0xFF5B6B78,
                0xFF7E8E99,0xFF93A3AD};
            float[] ap={0f,0.24f,0.46f,0.64f,0.82f};
            int[] stops=LiveLogic.smoothGradientStops438(
                anch,ap,33);
            boolean okS=stops.length==33
                &&stops[0]==anch[0];
            int maxStep438=0,maxSecond=0;
            for(int i=1;i<33;i++)for(int sh=0;sh<24;sh+=8){
                int d438=Math.abs(((stops[i]>>sh)&0xFF)
                    -((stops[i-1]>>sh)&0xFF));
                if(d438>maxStep438)maxStep438=d438;
                if(i>=2){
                    int d2=Math.abs(((stops[i]>>sh)&0xFF)
                        -2*((stops[i-1]>>sh)&0xFF)
                        +((stops[i-2]>>sh)&0xFF));
                    if(d2>maxSecond)maxSecond=d2;
                }
            }
            // garis lurus lama: beda kedua melonjak di
            // stop anchor; kubik monoton harus <=2 dan
            // langkah antar-stop kecil (33 stop)
            isTrue(okS&&maxStep438<=7&&maxSecond<=2,
                "gradasi langit kubik monoton tanpa patahan");
            int[] prof=LiveLogic.alphaProfile438(
                0xFFD8E2E6,56,17,1);
            boolean okP=(prof[0]>>>24)==0
                &&(prof[16]>>>24)==0
                &&(prof[8]>>>24)>=54;
            for(int i=1;i<17;i++)
                if(Math.abs((prof[i]>>>24)
                    -(prof[i-1]>>>24))>14)okP=false;
            isTrue(okP,"profil alpha kabut lonceng halus");
        }
        // v4.0.23 wash musim kontinu menyeberangi batas bulan
        {
            float[] wFeb=LiveLogic.seasonWashWeights(46,37.5,true);
            float[] wMar1=LiveLogic.seasonWashWeights(60,37.5,true);
            float[] wAprW=LiveLogic.seasonWashWeights(105,37.5,true);
            isTrue(wFeb[LiveLogic.SEASON_WINTER]==1f
                &&wAprW[LiveLogic.SEASON_SPRING]==1f,
                "wash tengah musim murni seperti lama");
            near(0.5,wMar1[LiveLogic.SEASON_WINTER],0.01,
                "wash 1 Mar dingin setengah");
            near(0.5,wMar1[LiveLogic.SEASON_SPRING],0.01,
                "wash 1 Mar semi setengah");
            // jumlah bobot 1 + perubahan kecil per 0,01 hari
            // di semua batas (utara/selatan/tropis), tidak pop
            boolean okW=true;
            double[][] regimes={{37.5,1},{-33.8,0},{-7.0,0}};
            for(double[] rg:regimes){
                float[] prevW=null;
                for(double dw=1;dw<=365;dw+=0.01){
                    float[] w=LiveLogic.seasonWashWeights(
                        dw,rg[0],rg[1]==1);
                    float sum=0f;
                    for(float x:w)sum+=x;
                    if(Math.abs(sum-1f)>0.001f)okW=false;
                    if(prevW!=null)for(int i=0;i<6;i++)
                        if(Math.abs(w[i]-prevW[i])>0.005f)okW=false;
                    prevW=w;
                }
            }
            isTrue(okW,"bobot wash kontinu jumlah 1 semua rezim");
            // monoWton: bobot semi naik terus selama crossfade
            boolean monoW=true; float prevS=-1f;
            for(double dw2=53;dw2<=67;dw2+=0.1){
                float sw=LiveLogic.seasonWashWeights(dw2,37.5,true)
                    [LiveLogic.SEASON_SPRING];
                if(sw<prevS-1e-6f)monoW=false;
                prevS=sw;
            }
            isTrue(monoW&&prevS==1f,"wash semi monoWton naik crossfade");
            // tropis + selatan di batasnya masing-masing
            float[] wTrop=LiveLogic.seasonWashWeights(305,-7.0,false);
            near(0.5,wTrop[LiveLogic.SEASON_RAINY],0.01,
                "wash tropis 1 Nov hujan setengah");
            float[] wSouth=LiveLogic.seasonWashWeights(244,-33.8,false);
            near(0.5,wSouth[LiveLogic.SEASON_SPRING],0.01,
                "wash selatan 1 Sep semi setengah");
            // chip musim eksplisit = murni
            float[] chip=new float[6];
            LiveLogic.seasonWashWeightsForKeyInto("autumn",chip);
            isTrue(chip[LiveLogic.SEASON_AUTUMN]==1f,
                "wash chip musim murni");
            // parameter tint/filter: ujung murni = tabel lama,
            // menyeberangi batas selisihnya kecil
            float[] tintWin=LiveLogic.seasonTintParams(wFeb,true,1f);
            float[] tintSpr=LiveLogic.seasonTintParams(wAprW,true,1f);
            near(0.32,tintWin[0],1e-6,"tint dingin Korea lama");
            near(20,tintWin[4],1e-6,"offset tint dingin Korea lama");
            near(1.12,tintSpr[0],1e-6,"tint semi lama");
            float[] tintA=LiveLogic.seasonTintParams(
                LiveLogic.seasonWashWeights(59.99,37.5,true),true,1f);
            float[] tintB=LiveLogic.seasonTintParams(
                LiveLogic.seasonWashWeights(60.01,37.5,true),true,1f);
            boolean okT=true;
            for(int i=0;i<7;i++)
                if(Math.abs(tintA[i]-tintB[i])
                    >(i<4?0.01f:0.2f))okT=false;
            isTrue(okT,"tint kontinu di batas bulan");
            float[] filtWin=LiveLogic.seasonFilterParams(wFeb);
            near(0.36,filtWin[0],1e-6,"filter dingin lama");
            float[] filtA=LiveLogic.seasonFilterParams(
                LiveLogic.seasonWashWeights(243.99,37.5,true));
            float[] filtB=LiveLogic.seasonFilterParams(
                LiveLogic.seasonWashWeights(244.01,37.5,true));
            boolean okF=true;
            for(int i=0;i<4;i++)
                if(Math.abs(filtA[i]-filtB[i])>0.01f)okF=false;
            isTrue(okF,"filter musim kontinu di batas bulan");
            // wash layar penuh: alpha ujung lama, tengah
            // crossfade setengah, kontinu di batas
            int washWin=LiveLogic.seasonWashColorAlpha(wFeb);
            int washSpr=LiveLogic.seasonWashColorAlpha(wAprW);
            int washMid=LiveLogic.seasonWashColorAlpha(wMar1);
            isTrue((washWin>>>24)==22&&washSpr==0
                &&(washMid>>>24)>=10&&(washMid>>>24)<=12,
                "alpha wash dingin22 semi0 tengah~11");
            int washA=LiveLogic.seasonWashColorAlpha(
                LiveLogic.seasonWashWeights(334.99,37.5,true));
            int washB=LiveLogic.seasonWashColorAlpha(
                LiveLogic.seasonWashWeights(335.01,37.5,true));
            isTrue(Math.abs((washA>>>24)-(washB>>>24))<=1,
                "alpha wash kontinu 1 Des");
            // palet langit musim: ujung lama, kontinu di batas
            int[] skyWin=new int[3],skyA=new int[3],skyB=new int[3];
            float strWin=LiveLogic.seasonSkyBlend(wFeb,skyWin);
            LiveLogic.seasonSkyBlend(
                LiveLogic.seasonWashWeights(151.99,37.5,true),skyA);
            LiveLogic.seasonSkyBlend(
                LiveLogic.seasonWashWeights(152.01,37.5,true),skyB);
            boolean okSky=strWin==1f&&skyWin[0]==0xFF3D5A78;
            for(int j=0;j<3;j++)for(int sh=0;sh<24;sh+=8)
                if(Math.abs(((skyA[j]>>sh)&0xFF)
                    -((skyB[j]>>sh)&0xFF))>2)okSky=false;
            isTrue(okSky,"langit musim kontinu di batas bulan");
        }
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
            &&LiveLogic.widgetSubLine("Pesisir Mercusuar",
                "Musim kemarau",null,null)
                .equals("Pesisir Mercusuar \u00b7 Musim kemarau"),
            "baris bawah widget hari besar/musim/fase bulan");
        // v4.0.9 Namsan rombak referensi: siluet senja + menara kedua
        isTrue(LiveLogic.namsanSilhouette409(0.01)>0.99
            &&LiveLogic.namsanSilhouette409(0.60)==0
            &&LiveLogic.namsanSilhouette409(-0.40)==0
            &&LiveLogic.namsanSilhouette409(0.06)>0.3
            &&LiveLogic.namsanSilhouette409(0.06)<0.9,
            "siluet Namsan puncak di horizon, nol siang/malam");
        isTrue(LiveLogic.secondTowerRatio409()>0.48
            &&LiveLogic.secondTowerRatio409()<0.56,
            "menara samping lebih dekat/besar v4.0.21, tetap di bawah Namsan");
        // v4.0.14 motif libur meredup ikut atmosfer + satu tema
        near(1.0,LiveLogic.holidayWeatherDim(0,0f,0f,0f),0.001,
            "cuaca cerah motif libur tidak diredupkan");
        isTrue(LiveLogic.holidayWeatherDim(95,0f,1f,1f)<0.55f
            &&LiveLogic.holidayWeatherDim(45,1f,0f,0f)<0.75f
            &&LiveLogic.holidayWeatherDim(65,0f,1f,0f)<0.85f,
            "badai/kabut/hujan deras meredupkan motif libur");
        eq("Chuseok",LiveLogic.holidayTableName("KR",2028,10,3),
            "tabrakan Chuseok/Gaecheonjeol satu tema saja");
        eq("Gaecheonjeol",LiveLogic.holidayTableName("KR",2026,10,3),
            "Gaecheonjeol tahun tanpa tabrakan");
        // v4.0.21 Blok 3 resolver prioritas solar+lunar satu engine
        isTrue(LiveLogic.koreaHolidayCandidates(2028,10,3).length==2,
            "kandidat tabrakan 2028 terkumpul dua-duanya");
        isTrue(LiveLogic.koreaHolidayPriority("Seollal")
            >LiveLogic.koreaHolidayPriority("Chuseok")
            &&LiveLogic.koreaHolidayPriority("Chuseok")
            >LiveLogic.koreaHolidayPriority("Buddha")
            &&LiveLogic.koreaHolidayPriority("Buddha")
            >LiveLogic.koreaHolidayPriority("Daeboreum")
            &&LiveLogic.koreaHolidayPriority("Daeboreum")
            >LiveLogic.koreaHolidayPriority("Gwangbokjeol")
            &&LiveLogic.koreaHolidayPriority("Gwangbokjeol")
            >LiveLogic.koreaHolidayPriority("Dongji"),
            "urutan prioritas Seollal>Chuseok>Yeondeunghoe>Daeboreum>nasional>Dongji");
        eq("Chuseok",LiveLogic.resolveKoreaHoliday(2028,10,3,
            "Gaecheonjeol"),"live nasional tidak menutupi Chuseok");
        eq("Seollal",LiveLogic.resolveHolidayName("KR",2026,2,17,
            "Tahun Baru"),"resolver satu suara Seollal menang");
        eq(null,LiveLogic.resolveKoreaHoliday(2026,6,22,
            "Substitute Holiday"),"live tak dikenal tidak mengarang tema");
        // v4.0.23 kalender lunisolar astronomi KST: tabel lama
        // memakai tanggal Tiongkok + mengabaikan bulan kabisat
        eq("Seollal",LiveLogic.holidayTableName("KR",2027,2,7),
            "Seollal 2027 KST 7 Feb bukan 6 Feb Tiongkok");
        eq("Seollal",LiveLogic.holidayTableName("KR",2028,1,27),
            "Seollal 2028 KST 27 Jan bukan 26 Jan Tiongkok");
        eq("Yudu",LiveLogic.holidayTableName("KR",2028,8,5),
            "Yudu 2028 sesudah bulan kabisat ke-5");
        eq(null,LiveLogic.holidayTableName("KR",2028,7,7),
            "7 Jul 2028 bukan Yudu (masih bulan kabisat)");
        // 2029+ tidak hilang: dihitung astronomi, bukan tabel
        eq("Seollal",LiveLogic.holidayTableName("KR",2029,2,13),
            "Seollal 2029 astronomi");
        eq("Chuseok",LiveLogic.holidayTableName("KR",2029,9,22),
            "Chuseok 2029 astronomi");
        eq("Buddha",LiveLogic.holidayTableName("KR",2029,5,20),
            "Buddha 2029 astronomi");
        eq("Seollal",LiveLogic.holidayTableName("KR",2030,2,3),
            "Seollal 2030 astronomi");
        eq("Chuseok",LiveLogic.holidayTableName("KR",2031,10,1),
            "Chuseok 2031 sesudah bulan kabisat ke-3");
        eq("Seollal",LiveLogic.holidayTableName("KR",2035,2,8),
            "Seollal 2035 astronomi jauh");
        eq(null,LiveLogic.holidayTableName("JP",2029,3,20),
            "ekuinoks lama 2029 tidak jadi event");
        eq(null,LiveLogic.holidayTableName("JP",2032,9,22),
            "ekuinoks lama 2032 tidak jadi event");
        eq(null,LiveLogic.holidayTableName("JP",2029,9,22),
            "lunar lama 2029 tidak jadi event");
        eq(null,LiveLogic.holidayTableName("JP",2029,2,2),
            "tradisional lama 2029 tidak jadi event");
        isTrue(LiveLogic.koreanLunarDateDay(2029,13,1)
            ==Long.MIN_VALUE
            &&LiveLogic.koreanLunarDateDay(2029,1,31)
            ==Long.MIN_VALUE,"tanggal lunar tak valid ditolak");
        // crossfade H-1/H/H+1/H+2 perayaan besar
        near(0.65,LiveLogic.koreaHolidayCrossfade(2026,9,24),0.001,
            "H-1 Chuseok lampion dipasang 0,65");
        near(1.0,LiveLogic.koreaHolidayCrossfade(2026,9,25),0.001,
            "hari H Chuseok penuh");
        near(0.45,LiveLogic.koreaHolidayCrossfade(2026,9,26),0.001,
            "H+1 Chuseok dibongkar 0,45");
        near(0.30,LiveLogic.koreaHolidayCrossfade(2026,9,27),0.001,
            "H+2 Chuseok besar masih 0,30");
        near(0.0,LiveLogic.koreaHolidayCrossfade(2026,9,28),0.001,
            "H+3 jendela selesai");
        eq("Chuseok",LiveLogic.koreaHolidayWindowName(2026,9,24),
            "nama jendela H-1 satu suara");
        eq(null,LiveLogic.koreaHolidayWindowName(2026,6,22),
            "hari biasa tanpa jendela perayaan");
        // lampion menempel tiang hanya perayaan lampion + anti layangan
        isTrue(LiveLogic.lanternAttachMode("Buddha")
            &&LiveLogic.lanternAttachMode("Daeboreum")
            &&LiveLogic.lanternAttachMode("Seollal")
            &&!LiveLogic.lanternAttachMode("Hari Anak")
            &&!LiveLogic.lanternAttachMode(null),
            "lanternAttachMode hanya perayaan lampion");
        isTrue(LiveLogic.kiteSuppressedByLanterns("Seollal")
            &&!LiveLogic.kiteSuppressedByLanterns("Hari Anak"),
            "layangan ditahan saat lampion jalur aktif");
        // Blok 1 campuran musim vegetasi kontinu ternormalisasi
        {
            float[] mixOct=LiveLogic.vegetationSeasonMix(301);
            float[] mixJul=LiveLogic.vegetationSeasonMix(209);
            float sum=0; for(float v:mixOct)sum+=v;
            near(1.0,sum,0.01,"campuran musim vegetasi ternormalisasi");
            isTrue(mixOct[3]>0.6f&&mixJul[2]>0.6f,
                "vegetasi gugur dominan Okt, panas dominan Jul");
            float[] mixJan=LiveLogic.vegetationSeasonMix(20);
            isTrue(mixJan[0]>0.6f,
                "vegetasi dingin dominan Jan (kecoklatan+salju)");
            isTrue(LiveLogic.lanternAttachMode("Chuseok")
                &&LiveLogic.lanternAttachMode("Dongji"),
                "event Korea Chuseok/Dongji lampion menempel tiang");
        }
        // v4.0.18 konteks scene satu suara: chip Korea saja dari
        // perangkat tropis mengubah koordinat/zona/terbit semua
        {
            long now418=1765940400000L; // 2025-12-17 UTC
            LiveLogic.SceneContext kr=LiveLogic.sceneContext(
                "KR",-6.2,106.8,7,now418,19.5,351,-1,-1,0,null);
            isTrue(kr.lat==37.5665&&kr.lon==126.9780
                &&"Asia/Seoul".equals(kr.timeZoneId)
                &&kr.tzOffsetHours==9&&kr.hour==19.5
                &&kr.sunset>16.5&&kr.sunset<18.5&&!kr.isDay(),
                "konteks Korea Seoul penuh walau perangkat tropis");
            LiveLogic.SceneContext jp=LiveLogic.sceneContext(
                "JP",-6.2,106.8,7,now418,19.5,351,-1,-1,0,null);
            isTrue(jp.lat==-6.2&&Math.abs(jp.lon-106.8)<0.001
                &&jp.timeZoneId==null,
                "kunci lama JP jatuh konteks Mercusuar perangkat");
            LiveLogic.SceneContext ot=LiveLogic.sceneContext(
                "OTHER",-6.2,106.8,7,now418,12,351,-1,-1,0,null);
            isTrue(ot.lat==-6.2&&Math.abs(ot.lon-106.8)<0.001
                &&ot.timeZoneId==null&&ot.isDay(),
                "Mercusuar tetap koordinat/zona perangkat");
            // musim panas 18:31 Seoul: matahari masih di atas
            // horizon DAN konteks menyatakan siang (satu suara)
            LiveLogic.SceneContext sum=LiveLogic.sceneContext(
                "KR",-6.2,106.8,7,now418,12,351,18.52,-1,0,"summer");
            isTrue(sum.isDay()&&sum.sunset>19.3
                &&LiveLogic.solarAltitudeDeg(sum.epochMs,
                    sum.lat,sum.lon)>-2,
                "musim panas 18:31 konteks+ elevasi sama-sama siang");
            LiveLogic.SceneContext win=LiveLogic.sceneContext(
                "KR",-6.2,106.8,7,now418,12,351,18.52,-1,0,"winter");
            isTrue(!win.isDay()&&win.sunset<18.0
                &&LiveLogic.solarAltitudeDeg(win.epochMs,
                    win.lat,win.lon)<0,
                "musim dingin 18:31 konteks+elevasi sama-sama malam");
            // v4.0.25 putar tahun JAM DIKUNCI (video Wahyu:
            // siang-malam strobe): tanggal pecahan hanya
            // menggeser hari utuh, jam epoch tidak berubah
            // walau simDoy pecahan bergerak kontinu.
            LiveLogic.SceneContext a=LiveLogic.sceneContext(
                "KR",0,0,9,now418,12,351,12,31.9,1,"winter");
            LiveLogic.SceneContext b=LiveLogic.sceneContext(
                "KR",0,0,9,now418,12,351,12,32.1,2,"winter");
            isTrue((b.epochMs-a.epochMs)%86400000L==0
                &&a.hour==12&&b.hour==12
                &&Math.abs(b.dayOfYear-a.dayOfYear-0.2)<0.001,
                "putar tahun jam dikunci, tidak strobe");
            // sapuan simDoy pecahan: epoch selalu kelipatan
            // hari utuh dari epoch jam pilihan
            boolean lockOk=true;
            for(double dd425=1.3;dd425<365;dd425+=17.37){
                LiveLogic.SceneContext c425=LiveLogic.sceneContext(
                    "KR",0,0,9,now418,12,351,21,dd425,0,null);
                if((c425.epochMs-now418
                        -Math.round(9*3600000.0))%86400000L!=0)
                    lockOk=false;
            }
            isTrue(lockOk,"putar musim jam 21 tetap terkunci");
            // v4.0.25 chip angin highlight + snapshot
            LiveLogic.SimState wst=new LiveLogic.SimState();
            wst.wind=14;
            isTrue(LiveLogic.simChipSelected("wind","14",wst,null)
                &&!LiveLogic.simChipSelected("wind","48",wst,null)
                &&!LiveLogic.simChipSelected("wind","",wst,null)
                &&wst.copy().wind==14,
                "chip angin sepoi terpilih + snapshot utuh");
            // v4.0.25 goyang ranting diperlambat: turunan
            // sudut maks per detik jauh di bawah lama
            double maxDeriv=0;
            for(long t=0;t<30000;t+=100){
                double d1=LiveLogic.branchSwayDeg420(t,14,6,0.7,0);
                double d2=LiveLogic.branchSwayDeg420(t+100,14,6,0.7,0);
                maxDeriv=Math.max(maxDeriv,Math.abs(d2-d1)*10);
            }
            isTrue(maxDeriv<1.2,
                "goyang ranting pelan halus, tidak bergetar kasar");
            near(0,LiveLogic.lstHours(now418,126.978)
                -LiveLogic.lstHours(now418,126.978),0.001,
                "LST konteks scene deterministik");
        }
        // v4.0.18 snapshot chip: restore utuh + aturan urutan
        {
            LiveLogic.SimState before=new LiveLogic.SimState();
            before.country="OTHER"; before.weather=61;
            before.weatherValue="61:80:15"; before.season="autumn";
            before.month=10; before.previewHour=16;
            before.moon=0.25;
            LiveLogic.SimState cur=before.copy();
            cur.country="KR"; cur.weather=0; cur.moon=0.5;
            cur.previewHour=21; cur.moonKind="blood";
            cur.copyFrom(before);
            isTrue(cur.sameAs(before)&&cur.moonKind==null,
                "snapshot Asli memulihkan keadaan sebelum paksa");
            isTrue(LiveLogic.weatherForcesContext(true,false)
                &&LiveLogic.weatherForcesContext(false,true)
                &&!LiveLogic.weatherForcesContext(false,false),
                "cuaca khusus Embun/Hwangsa memaksa konteks");
            isTrue(LiveLogic.seasonChoiceClearsSnow("spring",71)
                &&LiveLogic.seasonChoiceClearsSnow("summer",85)
                &&!LiveLogic.seasonChoiceClearsSnow("winter",71)
                &&!LiveLogic.seasonChoiceClearsSnow("spring",61),
                "Salju lalu Semi dibersihkan, dingin tetap salju");
            isTrue(!LiveLogic.countryChoiceClearsWeather(
                    "KR",true)
                &&LiveLogic.countryChoiceClearsWeather(
                    "OTHER",true)
                &&LiveLogic.countryChoiceClearsWeather(
                    "JP",true)
                &&!LiveLogic.countryChoiceClearsWeather(
                    "KR",false),
                "Hwangsa hanya Korea, kunci lama membersihkan");
            LiveLogic.SimState st=new LiveLogic.SimState();
            st.previewHour=21; st.country="KR";
            st.weatherValue="0:5:8"; st.month=0;
            isTrue(LiveLogic.simChipSelected("hour","21",st,null)
                &&!LiveLogic.simChipSelected("hour","12",st,null)
                &&LiveLogic.simChipSelected("country","KR",st,null)
                &&LiveLogic.simChipSelected("vegmonth","0",st,null)
                &&LiveLogic.simChipSelected("season","",st,null),
                "highlight chip jam + negara + bulan Asli");
        }

        // ===== v4.0.20 satu sumber waktu aktif + bulan/
        // bintang bergerak astronomi =====
        {
            long real=1797500000000L;
            isTrue(LiveLogic.effectiveTimeMs(real,7200000L,false)==real,
                "simulasi mati effectiveTimeMs = waktu asli");
            long target=real+7200000L;
            long off=LiveLogic.resolveScrubOffsetMs(0,0,target,real,true);
            isTrue(off==7200000L
                &&LiveLogic.effectiveTimeMs(real,off,true)==target,
                "scrub menjagkar offset ke target");
            // frame berikutnya target membeku (jam pratinjau
            // tetap) tetapi waktu efektif maju mengikuti dt
            long off2=LiveLogic.resolveScrubOffsetMs(off,target,
                target,real+60000L,true);
            isTrue(off2==off&&LiveLogic.effectiveTimeMs(
                    real+60000L,off2,true)==target+60000L,
                "jam pratinjau tetap: effectiveTimeMs terus maju");
            // scrub baru +4 jam menjagkar ulang
            long off3=LiveLogic.resolveScrubOffsetMs(off2,target,
                target+4*3600000L,real+61000L,true);
            isTrue(LiveLogic.effectiveTimeMs(real+61000L,off3,true)
                    ==target+4*3600000L,
                "scrub +4 jam menjagkar ulang offset");
            isTrue(LiveLogic.resolveScrubOffsetMs(off3,target,
                    target,real,false)==0L,
                "simulasi mati offset kembali 0");
            // bulan Seoul 2026-12-18 18:30 vs 22:30 KST:
            // az/el berubah nyata, x/y layar bergeser
            double[] m1=new double[2],m2=new double[2];
            LiveLogic.moonAltAzDeg(1797586200000L,37.5665,126.9780,m1);
            LiveLogic.moonAltAzDeg(1797600600000L,37.5665,126.9780,m2);
            isTrue(m1[0]>40&&m2[0]>25&&m2[1]-m1[1]>60,
                "bulan 18:30->22:30 az/el bergerak nyata");
            isTrue(LiveLogic.azimuthScreenX(m2[1],37.5665)
                    -LiveLogic.azimuthScreenX(m1[1],37.5665)>0.2
                &&LiveLogic.altitudeScreenY(m2[0])
                    -LiveLogic.altitudeScreenY(m1[0])>0.05,
                "posisi layar bulan bergeser kanan-turun");
            // di bawah horizon alpha nol (tanpa clamp posisi)
            isTrue(LiveLogic.celestialAltFade(-5)==0f
                &&LiveLogic.moonSkyFade(-10,-5,90)==0f,
                "bulan di bawah horizon alpha 0");
            // bintang/rasi: LST maju ~4 jam dalam 4 jam,
            // alt/az bintang berubah (rotasi sidereal)
            double lst1=LiveLogic.lstHours(1797586200000L,126.9780);
            double lst2=LiveLogic.lstHours(1797600600000L,126.9780);
            double lstDiff=((lst2-lst1)%24+24)%24;
            isTrue(lstDiff>3.9&&lstDiff<4.1,
                "LST maju 4 jam mengikuti effectiveTimeMs");
            double[] s1=LiveLogic.starAltAz(5.92,-1.94,37.5665,lst1);
            double[] s2=LiveLogic.starAltAz(5.92,-1.94,37.5665,lst2);
            isTrue(Math.abs(s2[1]-s1[1])>30||Math.abs(s2[0]-s1[0])>20,
                "rasi berotasi: alt/az bintang berubah");
            near(0,LiveLogic.starParallaxX(0.5f,1080),0.001,
                "parallax bintang tengah nol");
            isTrue(LiveLogic.starParallaxX(1f,1080)>0
                &&LiveLogic.starParallaxX(0f,1080)<0
                &&LiveLogic.starParallaxX(1f,1080)<=11,
                "parallax bintang tipis maks 1% lebar");
        }
        // ===== v4.0.20 ranting + magpie hidup ikut angin =====
        {
            // angin utara/selatan (windEast=0) tidak lagi
            // menolkan ayunan; amplitudo naik ikut angin/badai
            double calm=0,strong=0,storm=0;
            for(long t=0;t<30000;t+=250){
                calm=Math.max(calm,Math.abs(
                    LiveLogic.branchSwayDeg420(t,3,1,0,0)));
                strong=Math.max(strong,Math.abs(
                    LiveLogic.branchSwayDeg420(t,24,10,0.8,0)));
                storm=Math.max(storm,Math.abs(
                    LiveLogic.branchSwayDeg420(t,44,18,0.9,1)));
            }
            isTrue(calm>0.04&&calm<0.30, // v4.0.39 ayunan dipotong separuh lagi
                "ranting tenang tetap berayun tipis walau windEast=0");
            isTrue(strong>calm*1.6&&storm>strong
                &&storm<=0.75, // v4.0.39
                "ayunan ranting membesar ikut angin+gust+badai");
            isTrue(LiveLogic.branchSwayDeg420(1000,20,8,-1,0)
                    *LiveLogic.branchSwayDeg420(1000,20,8,1,0)<0,
                "arah angin membalik tanda ayunan ranting");
            // anchor magpie = rotasi pivot yang sama persis:
            // jarak ke pivot kekal, posisi benar-benar bergeser
            float[] off=new float[2];
            LiveLogic.branchAnchorOffset420(2.0,282,178,off);
            double dist=Math.hypot(282+off[0],178+off[1]);
            isTrue(Math.abs(off[0])+Math.abs(off[1])>5
                &&Math.abs(dist-Math.hypot(282,178))<0.01,
                "anchor magpie menempel pivot ranting, ikut bergeser");
            LiveLogic.branchAnchorOffset420(0,282,178,off);
            isTrue(off[0]==0&&off[1]==0,
                "sway nol anchor magpie diam di titik hinggap");
            // flutter daun + bob/ekor magpie membesar ikut angin
            double flCalm=0,flStorm=0,bobCalm=0,bobStorm=0;
            for(long t=0;t<20000;t+=200){
                flCalm=Math.max(flCalm,Math.abs(
                    LiveLogic.leafFlutter420(t,7,3,1,0)));
                flStorm=Math.max(flStorm,Math.abs(
                    LiveLogic.leafFlutter420(t,7,44,18,1)));
                bobCalm=Math.max(bobCalm,Math.abs(
                    LiveLogic.magpieBob420(t,3,1,0)));
                bobStorm=Math.max(bobStorm,Math.abs(
                    LiveLogic.magpieBob420(t,44,18,1)));
            }
            isTrue(flCalm>0.05&&flStorm>flCalm*2,
                "daun flutter tipis saat tenang, nyata saat badai");
            isTrue(bobCalm>0.0005&&bobStorm>bobCalm*1.8
                &&bobStorm<0.006,
                "bob magpie hidup ikut angin, tidak lepas ranting");
            isTrue(LiveLogic.simWindKmhForCode420(95)
                    >LiveLogic.simWindKmhForCode420(61)
                &&LiveLogic.simWindKmhForCode420(61)
                    >LiveLogic.simWindKmhForCode420(0),
                "chip simulasi badai/hujan memberi angin nyata");
            isTrue(!Double.isNaN(LiveLogic.branchSwayDeg420(
                    1000,Double.NaN,Double.NaN,Double.NaN,Double.NaN)),
                "sway ranting aman NaN");
        }
        {   // v4.0.21 Prompt Final resolver multi-scene
            isTrue(LiveLogic.eventTier("KR","Chuseok")==2
                &&LiveLogic.eventTier("KR","Dongji")==1
                &&LiveLogic.eventTier("KR","Obon")==0,
                "tier KR major/minor, event lama tidak bocor");
            isTrue(LiveLogic.eventTier("JP","Obon")==0
                &&LiveLogic.eventTier("JP","Tanabata")==0
                &&LiveLogic.eventTier("JP","Chuseok")==0,
                "tier kunci lama selalu nol");
            isTrue(LiveLogic.eventTier("OTHER","Hari Mercusuar")==1
                &&LiveLogic.eventTier("OTHER","Seollal")==0,
                "Mercusuar hanya peringatan maritim minor");
            eq("Chuseok",LiveLogic.resolveSceneEvent(
                "KR",2028,10,3,"Gaecheonjeol"),
                "tabrakan Chuseok/Gaecheonjeol satu event major");
            eq(null,LiveLogic.resolveSceneEvent(
                "OTHER",2026,9,25,"Chuseok"),
                "Chuseok tidak bocor ke Mercusuar");
            eq("Hari Pelaut",LiveLogic.resolveSceneEvent(
                "OTHER",2026,6,25,null),"Hari Pelaut minor maritim");
            isTrue(LiveLogic.isNthSunday(2026,8,16,8,3)
                &&!LiveLogic.isNthSunday(2026,8,9,8,3),
                "Hari Mercusuar Minggu ke-3 Agustus");
            isTrue(LiveLogic.sceneEventState("KR",2026,9,25)==2
                &&LiveLogic.sceneEventState("KR",2026,9,24)==1
                &&LiveLogic.sceneEventState("KR",2026,7,1)==0,
                "state EXACT/WINDOW/NORMAL Korea");
            near(1.0,LiveLogic.sceneEventCrossfade(
                "KR",2026,9,25),1e-6,"crossfade hari H penuh");
            near(0.65,LiveLogic.sceneEventCrossfade(
                "KR",2026,9,24),1e-6,"crossfade H-1 dipasang");
            near(0.30,LiveLogic.sceneEventCrossfade(
                "KR",2026,9,27),1e-6,"crossfade MAJOR H+2");
            near(0.0,LiveLogic.sceneEventCrossfade(
                "JP",2026,7,1),1e-6,"NORMAL_DAY ornamen off");
            eq(null,LiveLogic.eventOverridePreset("JP","MAJOR"),
                "preset Major kunci lama tidak aktif");
            eq("Dongji",LiveLogic.eventOverridePreset("KR","MINOR"),
                "preset Minor Korea Dongji");
            eq(null,LiveLogic.eventOverridePreset("KR","OFF"),
                "override Off tanpa preset");
            isTrue(LiveLogic.lanternAllowed("Chuseok",0,0f,0f,0f)
                &&!LiveLogic.lanternAllowed("Chuseok",95,0f,0f,1f)
                &&!LiveLogic.lanternAllowed("Dongji",45,0.9f,0f,0f)
                &&!LiveLogic.lanternAllowed("Hangeul",0,0f,0f,0f),
                "lampion padam cuaca ekstrem dan hari biasa");
            LiveLogic.SimState ss=new LiveLogic.SimState();
            ss.eventOverride="MAJOR";
            isTrue(LiveLogic.simChipSelected(
                "eventoverride","MAJOR",ss,null)
                &&!LiveLogic.simChipSelected(
                "eventoverride","OFF",ss,null),
                "chip override event ter-highlight benar");
        }
        {   // v4.0.21 lampion dahan bunga ceri kembali
            isTrue(LiveLogic.branchLanternMode("Seollal")
                &&LiveLogic.branchLanternMode("Buddha")
                &&LiveLogic.branchLanternMode("Chuseok")
                &&LiveLogic.branchLanternMode("Dongji")
                &&LiveLogic.branchLanternMode("Daeboreum")
                &&!LiveLogic.branchLanternMode("Hangeul")
                &&!LiveLogic.branchLanternMode(null),
                "lampion dahan hanya perayaan lampion, hari biasa mati");
        }
        {   // v4.0.22 audit: ISS dead reckoning tidak terpotong
            double[] iss=LiveLogic.deadReckon(0,0,90,27600,60);
            isTrue(iss[1]>3.5&&iss[1]<4.5,
                "deadReckon ISS 27600 km/jam 60 dtk ~4 derajat");
            // epoch konteks membungkus batas hari: jam asli
            // 23, override 1 = +2 jam (bukan -22 jam)
            long now422=1765940400000L;
            LiveLogic.SceneContext wrap=LiveLogic.sceneContext(
                "KR",0,0,9,now422,23,351,1,-1,0,null);
            isTrue(wrap.epochMs-now422==2L*3600*1000,
                "sceneContext override jam membungkus tengah malam");
            // batas tahun: doy asli 365, target 1 = +1 hari
            LiveLogic.SceneContext wrapY=LiveLogic.sceneContext(
                "KR",0,0,9,now422,12,365,12,1,0,null);
            isTrue(wrapY.epochMs-now422==86400000L,
                "sceneContext target doy membungkus tahun baru");
            // decode korup ditolak/dijepit
            String good=new LiveState(2,12.5,40,10,20,30,8,270,15,
                55,3,20,2,42,51,0.4,-1,430,1050,true,
                36.97,127.54,"Daeso","KR","KAL901",90f,10000f,
                now422-600000,now422-600000,"Open-Meteo").encode();
            isTrue(LiveState.decode(good.replace("lat=36.97","lat=NaN"))==null,
                "decode lat NaN ditolak");
            isTrue(LiveState.decode(good.replace("temp=12.5","temp=Infinity"))==null,
                "decode temp Infinity ditolak");
            LiveState clamped=LiveState.decode(
                good.replace("cloud=40","cloud=999")
                    .replace("wind=8.0","wind=NaN"));
            isTrue(clamped!=null&&clamped.cloudCover==100
                    &&clamped.windSpeed==0,
                "decode rentang mustahil dijepit");
        }
        {   // v4.0.22 audit lanjutan: kabisat/date-line/NaN
            long now422b=1798761600000L;
            LiveLogic.SceneContext leap=LiveLogic.sceneContext(
                "KR",0,0,9,now422b,12,366,12,-1,0,null);
            isTrue(leap.epochMs==now422b,
                "sceneContext 31 Des kabisat doy366 epoch tidak mundur");
            double[] dl=LiveLogic.sunTimesForDoy(172,1.87,-157.4,14);
            isTrue(dl[0]>=0&&dl[0]<24&&dl[1]>=0&&dl[1]<24
                    &&dl[1]>dl[0],
                "sunTimes Kiritimati date-line dalam 0..24");
            LiveLogic.SceneContext kir=LiveLogic.sceneContext(
                "OTHER",1.87,-157.4,14,now422b,12,172,12,-1,0,null);
            isTrue(kir.isDay(),"Kiritimati tengah hari isDay");
            StringBuilder nanCsv=new StringBuilder();
            for(int i=0;i<25;i++)nanCsv.append("NaN,NaN,NaN;");
            isTrue(!LiveLogic.forecastUsable(nanCsv.toString()),
                "forecast 25 baris NaN tidak usable");
            isTrue(LiveLogic.forecastAt("2,40,9999;2,40,15",0.5)==null,
                "forecast suhu mustahil ditolak");
            isTrue(LiveLogic.isKoreaHolidayName("Yeondeunghoe")
                    &&"Yeondeunghoe".equals(LiveLogic.resolveKoreaHoliday(
                        2026,5,16,"Yeondeunghoe")),
                "Yeondeunghoe nama dikenal resolver");
            LiveSchema.AstronomyData astro=new LiveSchema.AstronomyData(
                10,180,20,200,Double.NaN,360,1080,-1,-1);
            isTrue(astro.moonPhase==0.0,"moonPhase NaN jadi 0");
        }
        {   // v4.0.23 audit LiveLogic/Weather/astronomi/event
            // klasifikasi pesawat: prefix 4-5 huruf, kategori
            isTrue(LiveLogic.aircraftKind("ROKAF01","","",false,9000)
                    ==LiveLogic.AC_MIL_CARGO
                &&LiveLogic.aircraftKind("QTRC123","","",false,10000)
                    ==LiveLogic.AC_CARGO
                &&LiveLogic.aircraftKind("UAEK9","","",false,10000)
                    ==LiveLogic.AC_CARGO
                &&LiveLogic.aircraftKind("OV10","OV10","A2",true,2000)
                    ==LiveLogic.AC_TURBOPROP
                &&LiveLogic.aircraftKind("X1","","A6",false,9000)
                    ==LiveLogic.AC_FIGHTER
                &&LiveLogic.aircraftKind("X2","","B1",false,1000)
                    ==LiveLogic.AC_SMALL,
                "aircraftKind prefix panjang/OV10/A6/B1");
            eq("A7",LiveLogic.openSkyCategoryToAdsB(8),
                "OpenSky kategori rotorcraft A7");
            eq("B6",LiveLogic.openSkyCategoryToAdsB(14),
                "OpenSky kategori UAV B6");
            near(22.5,LiveLogic.compassPointDeg("NNE"),0.001,
                "kompas NOAA NNE 22,5");
            near(0.5*1.60934,LiveLogic.metarVisKm("1/2"),0.001,
                "METAR vis pecahan 1/2 mil");
            near(1.5*1.60934,LiveLogic.metarVisKm("1 1/2"),0.001,
                "METAR vis 1 1/2 mil");
            isTrue(LiveLogic.metarVisKm("M1/4")>0
                    &&LiveLogic.metarVisKm("M1/4")<0.25*1.60934
                    &&LiveLogic.metarVisKm("10+")>16
                    &&LiveLogic.metarVisKm("")<0,
                "METAR vis M1/4 dan 10+");
            double hdgNE=LiveLogic.satelliteHeadingDeg(
                0,0,10,10,90);
            isTrue(hdgNE>40&&hdgNE<50,
                "heading satelit NE dari dua fix");
            near(90,LiveLogic.satelliteHeadingDeg(
                10,10,10,10,90),0.001,"heading satelit fix sama fallback");
            // NaN tidak meracuni
            float[] phNaN=LiveLogic.phenology(Double.NaN);
            boolean phOk=true;
            for(float v:phNaN)phOk&=Float.isFinite(v);
            float[] wNaN=LiveLogic.phenologyWeights(
                new float[]{Float.NaN,0,0,0,0,0,0,0,1});
            isTrue(phOk&&Float.isFinite(wNaN[0]+wNaN[1]+wNaN[2]+wNaN[3])
                    &&LiveLogic.phenologyWeights(null)[0]==1f,
                "phenology/weights NaN aman");
            LiveLogic.WeatherSmoother sm2=new LiveLogic.WeatherSmoother();
            sm2.update(Float.NaN,Float.NaN,Float.NaN,Float.NaN,
                Float.NaN,Float.NaN,Float.NaN,Double.NaN,false,
                Float.NaN);
            sm2.update(0.5f,0f,0f,0.5f,3f,1f,0f,0.05,false,1f);
            isTrue(Float.isFinite(sm2.rain)&&sm2.rain>0
                    &&Float.isFinite(sm2.windMs),
                "WeatherSmoother pulih sesudah target NaN");
            isTrue(Float.isFinite(LiveLogic.snowAccumStep(
                    Float.POSITIVE_INFINITY,Float.NaN,Double.NaN,
                    Double.NaN,73))
                    &&Float.isFinite(LiveLogic.snowAccumTarget(73,
                        Double.NaN))
                    &&!LiveLogic.bangpaeyeonVisible(Double.NaN,0)
                    &&LiveLogic.gwangbokJetProgress(8,15,Double.NaN,
                        true,0)<0
                    &&LiveLogic.gwangbokDroneVariation(Double.NaN,
                        false,0)==-1
                    &&LiveLogic.celestialSeparationDeg(
                        Double.POSITIVE_INFINITY,0,0,0)==180.0
                    &&LiveLogic.dayOfWeek(2026,13,1)==-1
                    &&LiveLogic.dayOfWeek(2026,2,0)==-1,
                "NaN/Infinity/tanggal mustahil aman");
            // forecast baris rusak di tengah tetap interpolasi
            double[] fcBad=LiveLogic.forecastAt(
                "0,10,20;rusak;61,90,10",1.0);
            isTrue(fcBad!=null&&fcBad[0]==61,
                "forecastAt lewati baris rusak");
            // event live tak dikenal tidak bocor antar scene
            isTrue(LiveLogic.resolveHolidayName("JP",2026,6,10,
                    "Substitute Holiday")==null
                    &&LiveLogic.resolveHolidayName("OTHER",2026,8,15,
                        "Gwangbokjeol")==null,
                "nama live asing tidak bocor scene");
            // sceneContext jam/zona NaN
            LiveLogic.SceneContext nanCtx=LiveLogic.sceneContext(
                "OTHER",0,0,Double.NaN,1798761600000L,Double.NaN,
                172,-1,-1,0,null);
            isTrue(Double.isFinite(nanCtx.hour)
                    &&Double.isFinite(nanCtx.sunrise)
                    &&Double.isFinite(nanCtx.sunset),
                "sceneContext NaN jam/zona aman");
            // kode adapter tambahan
            isTrue(LiveLogic.noaaTextToWmo("Sleet")==66
                    &&LiveLogic.simWindKmhForCode420(86)==17,
                "NOAA sleet + angin salju showers");
        }
        // v4.0.25 audit berkedip: target celestial/lampu/
        // hwangsa lereng kontinu, bukan tebing biner
        isTrue(LiveLogic.celestialAlphaTarget(0.84f,0)>0.15f
                &&LiveLogic.celestialAlphaTarget(0.84f,0)<0.75f
                &&LiveLogic.celestialAlphaTarget(0.86f,0)
                    <LiveLogic.celestialAlphaTarget(0.84f,0)
                &&Math.abs(LiveLogic.celestialAlphaTarget(0.86f,0)
                    -LiveLogic.celestialAlphaTarget(0.84f,0))<0.2f
                &&LiveLogic.lampAutoTarget(0,0.84f,0,0)>0.1f
                &&LiveLogic.lampAutoTarget(0,0.84f,0,0)<0.6f
                &&LiveLogic.effectiveHwangsa(0.9f,0,0.44f)>0
                &&LiveLogic.effectiveHwangsa(0.9f,0,0.44f)<0.9f
                &&LiveLogic.ramp01(75f,65f,90f)>0.3f
                &&LiveLogic.ramp01(75f,65f,90f)<0.7f,
            "celestial/lampu/hwangsa lereng kontinu anti berkedip");
        {
            // gap besar tidak snap: 1 update dt 60 dtk dari
            // cerah ke mendung hitam tidak langsung 0,08
            LiveLogic.WeatherSmoother smGap425=new LiveLogic.WeatherSmoother();
            smGap425.update(0,0,0,0.1f,1.5f,1f,0,0.016,false,1f);
            smGap425.update(0,0,0,0.95f,1.5f,1f,0,60.0,false,1f);
            isTrue(smGap425.celestialAlpha>0.15f
                    &&smGap425.celestialAlpha<0.95f
                    &&smGap425.cloudCover<0.95f,
                "smoother gap besar mengejar bertahap tidak snap");
        }
        // v4.0.25 preset hari libur Korea; preset lama ditolak
        // punya scene/musim/bulan/jam/angin/cuaca otomatis
        {
            String[] kr={"Malam Tahun Baru","Tahun Baru","Seollal",
                "Samiljeol","Hari Anak","Buddha","Hyeonchungil",
                "Gwangbokjeol","Chuseok","Gaecheonjeol","Hangeul",
                "Natal","Ipchun","Daeboreum","Samjinnal","Hansik",
                "Dano","Yudu","Chilseok","Baekjung","Jungyangjeol",
                "Dongji"};
            String[] jp={"JP:Omisoka","JP:Shogatsu","JP:Seijin no Hi",
                "JP:Setsubun","JP:Kenkoku Kinen","JP:Tenno Tanjobi",
                "JP:Hinamatsuri","JP:Shunbun no Hi","JP:Hanami",
                "JP:Showa no Hi","JP:Kenpo Kinenbi","JP:Midori no Hi",
                "JP:Kodomo no Hi","JP:Kokumin no Kyujitsu",
                "JP:Umi no Hi","JP:Tanabata","JP:Yama no Hi",
                "JP:Obon","JP:Keiro no Hi","JP:Shubun no Hi",
                "JP:Tsukimi","JP:Supotsu no Hi","JP:Bunka no Hi",
                "JP:Shichi-Go-San","JP:Kinro Kansha","JP:Natal"};
            boolean all=true;
            for(String h:kr){ LiveLogic.HolidayPreset hp=
                LiveLogic.holidayPreset(h);
                all&=hp!=null&&"KR".equals(hp.country)
                    &&hp.month>=1&&hp.month<=12
                    &&hp.hour>=0&&hp.hour<24
                    &&(hp.wind==2||hp.wind==14||hp.wind==30)
                    &&hp.weather!=-999&&hp.cloud>=0; }
            for(String h:jp)
                all&=LiveLogic.holidayPreset(h)==null;
            isTrue(all&&LiveLogic.holidayPreset(null)==null
                &&LiveLogic.holidayPreset("Bukan Libur")==null,
                "preset Korea lengkap, preset lama null");
            LiveLogic.HolidayPreset anak=
                LiveLogic.holidayPreset("Hari Anak");
            LiveLogic.HolidayPreset gwang=
                LiveLogic.holidayPreset("Gwangbokjeol");
            LiveLogic.HolidayPreset natal=
                LiveLogic.holidayPreset("Natal");
            LiveLogic.HolidayPreset tahunBaru=
                LiveLogic.holidayPreset("Malam Tahun Baru");
            isTrue("spring".equals(anak.season)&&anak.month==5
                    &&anak.hour==16.5&&anak.wind==14
                    &&"summer".equals(gwang.season)
                    &&gwang.month==8&&gwang.hour==10
                    &&gwang.wind==14
                    &&"winter".equals(natal.season)
                    &&natal.weather==71&&natal.temp<0
                    &&tahunBaru.hour>23.9&&tahunBaru.wind==2
                    &&tahunBaru.weather==0,
                "preset khas: Hari Anak sore sepoi, Gwangbok 10.00, Natal salju, Tahun Baru malam cerah tenang");
            // chip cuaca menyala walau suhu preset musiman beda
            LiveLogic.SimState st=new LiveLogic.SimState();
            st.weather=71; st.cloud=88; st.temp=-2;
            st.weatherValue="71:88:-2"; st.wind=2;
            isTrue(LiveLogic.simChipSelected("weather","71:88:-1",st,null)
                    &&LiveLogic.simChipSelected("wind","2",st,null)
                    &&!LiveLogic.simChipSelected("weather","0:5:24",st,null),
                "highlight chip cuaca/angin preset hari libur");
        }
        // v4.0.25 preset Bima Sakti: panas malam cerah
        // tanpa bulan angin tenang + chip highlight
        {
            LiveLogic.HolidayPreset mw=LiveLogic.milkyWayPreset();
            LiveLogic.SimState st=new LiveLogic.SimState();
            st.milkyWay=true;
            isTrue("KR".equals(mw.country)
                    &&"summer".equals(mw.season)&&mw.month==8
                    &&mw.hour==22.0&&mw.wind==2
                    &&mw.weather==0&&mw.cloud==5&&mw.moon==0
                    &&LiveLogic.simChipSelected(
                        "milkyway","milkyway",st,null)
                    &&!LiveLogic.simChipSelected(
                        "milkyway","",st,null),
                "preset Bima Sakti panas malam cerah tanpa bulan");
        }

        // v4.0.25 Morning Calm + Starlink train data asli
        {
            isTrue(LiveLogic.morningCalmFactor(2,0,10,3)>0.8
                &&LiveLogic.morningCalmFactor(-10,0,10,3)==0
                &&LiveLogic.morningCalmFactor(20,0,10,3)==0
                &&LiveLogic.morningCalmFactor(2,61,10,3)==0
                &&LiveLogic.morningCalmFactor(2,45,10,3)==0
                &&LiveLogic.morningCalmFactor(2,0,90,3)==0
                &&LiveLogic.morningCalmFactor(2,0,10,40)==0
                &&LiveLogic.morningCalmFactor(Double.NaN,0,10,3)==0,
                "Morning Calm hanya fajar cerah angin tenang");
            double mc1=LiveLogic.morningCalmFactor(6,0,10,3);
            double mc2=LiveLogic.morningCalmFactor(11,0,10,3);
            isTrue(mc1>mc2&&mc2>0,"Morning Calm memudar kontinu");
            double[] iss=LiveLogic.parseTle425(
                "1 25544U 98067A   24001.50000000  .00016717  00000-0  10270-3 0  9000",
                "2 25544  51.6400 208.9163 0006703  69.9862  25.2906 15.49560532    10");
            isTrue(iss!=null&&Math.abs(iss[1]-51.64)<0.01
                &&LiveLogic.tleAltitudeKm425(iss[6])>350
                &&LiveLogic.tleAltitudeKm425(iss[6])<500,
                "parse TLE + ketinggian orbit");
            long nowT=System.currentTimeMillis();
            java.util.List<double[]> all=new java.util.ArrayList<>();
            for(int i=0;i<12;i++)all.add(new double[]{nowT,
                53.0,100.0,0.001,90.0,i*1.5,15.06,26123});
            for(int i=0;i<12;i++)all.add(new double[]{nowT,
                53.0,200.0,0.001,90.0,i*30.0,15.06,26001});
            java.util.List<double[]> train=
                LiveLogic.selectStarlinkTrain425(all,nowT);
            isTrue(train.size()==12&&train.get(0)[7]==26123,
                "pilih train satu peluncuran masih berderet");
            double[] pos=LiveLogic.propagateTle425(train.get(0),nowT);
            isTrue(pos!=null&&pos[0]>=-90&&pos[0]<=90
                &&pos[1]>=-180&&pos[1]<=180
                &&pos[2]>300&&pos[2]<700,
                "propagasi Kepler lat/lon/alt wajar");
            isTrue(LiveLogic.decodeTrain425(
                    LiveLogic.encodeTrain425(train)).size()==12,
                "encode/decode train tersimpan");
            isTrue(LiveLogic.selectStarlinkTrain425(
                    java.util.Collections.emptyList(),nowT).isEmpty(),
                "tanpa data train kosong, bukan karangan");
        }

        // v4.0.29 mesin data: rencana refresh satu pintu
        {
            long n429=1_800_000_000_000L;
            eq(0,LiveLogic.refreshPlan429(n429,n429-60000,n429-60000,0,
                n429-60000,0,n429-60000,true,false,true),
                "semua segar = tidak ada kerja jaringan");
            isTrue((LiveLogic.refreshPlan429(n429,n429-20*60000L,0,0,
                n429-60000,0,n429-60000,true,false,true)
                &LiveLogic.CH_WEATHER)!=0,"cuaca basi jatuh tempo");
            eq(0,LiveLogic.refreshPlan429(n429,0,0,0,0,0,0,
                true,false,false),"offline tidak menghukum apa pun");
            eq(0,LiveLogic.refreshPlan429(n429,n429-10*60000L,0,0,
                0,0,0,false,false,true),
                "layar mati data segar skip jaringan");
            isTrue((LiveLogic.refreshPlan429(n429,n429-50*60000L,0,0,
                0,0,0,false,false,true)&LiveLogic.CH_WEATHER)!=0,
                "layar mati cuaca sangat basi tetap refresh");
            eq(0,LiveLogic.refreshPlan429(n429,n429-20*60000L,
                n429-60000,2,n429-60000,0,n429-60000,true,false,true),
                "backoff gagal menahan cuaca, kanal lain segar");
            int plan429=LiveLogic.refreshPlan429(n429,n429-60000,0,0,
                n429-10*60000L,0,n429-60000,true,false,true);
            isTrue((plan429&LiveLogic.CH_FLIGHT)!=0
                &&(plan429&LiveLogic.CH_AUX)!=0
                &&(plan429&LiveLogic.CH_WEATHER)==0,
                "pesawat due + aux ikut, cuaca segar tidak dipukul");
            eq(0,LiveLogic.cacheState429(n429-60000,n429,600000,3600000),
                "cache segar");
            eq(1,LiveLogic.cacheState429(n429-30*60000L,n429,600000,3600000),
                "cache basi-bertahan stale-while-revalidate");
            eq(2,LiveLogic.cacheState429(0,n429,600000,3600000),
                "cache kosong kedaluwarsa");
            eq(2,LiveLogic.cacheState429(n429+3600000L,n429,600000,3600000),
                "cache masa depan jauh tidak dipercaya");
            near(50,LiveLogic.providerHealthScore429(-1,0,0),0.001,
                "provider tanpa riwayat netral");
            isTrue(LiveLogic.providerHealthScore429(0.95,400,0)
                >LiveLogic.providerHealthScore429(0.4,6000,2),
                "provider sehat cepat di depan fallback");
            near(0.3,LiveLogic.ewma429(0,1),0.001,"ewma sukses pertama");
            near(700,LiveLogic.ewma429(1000,0),0.001,"ewma latensi");
        }
        // v4.0.29 widget 10 varian: logika murni baris widget
        isTrue("Utara".equals(LiveLogic.compassId429(0)),"kompas utara");
        isTrue("Timur".equals(LiveLogic.compassId429(90)),"kompas timur");
        isTrue("Barat".equals(LiveLogic.compassId429(270)),"kompas barat");
        isTrue("Barat Laut".equals(LiveLogic.compassId429(-45)),"kompas negatif wrap");
        isTrue("".equals(LiveLogic.compassId429(Double.NaN)),"kompas NaN kosong");
        isTrue(LiveLogic.windLine429(14,270,30,true)
            .contains("14 km/jam dari Barat"),"baris angin arah");
        isTrue(LiveLogic.windLine429(14,270,30,true)
            .contains("hembusan 30"),"baris angin hembusan");
        isTrue(!LiveLogic.windLine429(14,270,16,true)
            .contains("hembusan"),"hembusan tipis tidak disebut");
        isTrue(LiveLogic.windLine429(0,0,0,false)
            .contains("memuat"),"angin belum ada data jujur");
        isTrue("07.36".equals(LiveLogic.clockMinLabel429(456)),"label terbit");
        isTrue("--.--".equals(LiveLogic.clockMinLabel429(-1)),"label menit kosong");
        isTrue("AQI 42 Baik".equals(LiveLogic.aqiLabel429(42)),"label AQI baik");
        isTrue("".equals(LiveLogic.aqiLabel429(-1)),"label AQI kosong");
        // v4.0.29 widget interaktif: fase langit/progres/hitung
        // mundur/satuan/halaman/sparkline/chip scene teruji
        eq(1,LiveLogic.skyPhase429(456,456,1035),"fajar saat terbit");
        eq(2,LiveLogic.skyPhase429(720,456,1035),"siang tengah hari");
        eq(3,LiveLogic.skyPhase429(1035,456,1035),"senja saat tenggelam");
        eq(0,LiveLogic.skyPhase429(60,456,1035),"malam dini hari");
        eq(2,LiveLogic.skyPhase429(720,-1,-1),"siang tebakan tanpa data");
        eq(0,LiveLogic.daylightProgress429(456,456,1035),"progres terbit 0");
        eq(100,LiveLogic.daylightProgress429(1100,456,1035),"progres malam 100");
        eq(-1,LiveLogic.daylightProgress429(720,-1,-1),"progres tanpa data");
        isTrue(LiveLogic.daylightProgress429(745,456,1035)>45
            &&LiveLogic.daylightProgress429(745,456,1035)<55,
            "progres tengah hari ~50");
        isTrue("tenggelam 2j 14m lagi".equals(
            LiveLogic.sunCountdown429(901,456,1035)),"hitung mundur tenggelam");
        isTrue("terbit 5j 36m lagi".equals(
            LiveLogic.sunCountdown429(120,456,1035)),"hitung mundur terbit");
        isTrue("".equals(LiveLogic.sunCountdown429(720,-1,-1)),
            "hitung mundur tanpa data kosong");
        isTrue("14 km/jam".equals(LiveLogic.windSpeedLabel429(14,0)),
            "satuan angin km/jam");
        isTrue("4 m/detik".equals(LiveLogic.windSpeedLabel429(14,1)),
            "satuan angin m/detik");
        isTrue("8 knot".equals(LiveLogic.windSpeedLabel429(14,2)),
            "satuan angin knot");
        eq(0,LiveLogic.windCategory429(2),"windsock tenang");
        eq(1,LiveLogic.windCategory429(14),"windsock sepoi");
        eq(2,LiveLogic.windCategory429(30),"windsock kencang");
        eq(3,LiveLogic.windCategory429(48),"windsock badai");
        isTrue("-2\u00b0C".equals(LiveLogic.tempLabel429(-2,false,true)),
            "suhu celsius");
        isTrue("28\u00b0F".equals(LiveLogic.tempLabel429(-2,true,true)),
            "suhu fahrenheit");
        isTrue("--\u00b0".equals(LiveLogic.tempLabel429(-2,false,false)),
            "suhu belum ada data jujur");
        double[] ft=LiveLogic.forecastTemps429(
            "0,5,-2.0;2,40,-1.5;rusak;61,90,0.5",12);
        eq(3,ft.length,"sparkline lewati entri rusak");
        near(-1.5,ft[1],0.001,"sparkline nilai tengah");
        eq(0,LiveLogic.forecastTemps429("",12).length,
            "sparkline csv kosong");
        eq(1,LiveLogic.widgetPageNext429(0,4),"halaman widget maju");
        eq(0,LiveLogic.widgetPageNext429(3,4),"halaman widget memutar");
        eq(0,LiveLogic.widgetPageNext429(2,1),"halaman tunggal diam");
        isTrue("\u25cf\u25cb\u25cb".equals(
            LiveLogic.widgetDots429(0,3)),"titik halaman awal");
        isTrue("\u25cb\u25cf\u25cb".equals(
            LiveLogic.widgetDots429(1,3)),"titik halaman tengah");
        isTrue(LiveLogic.sceneChipSelected429(null,""),
            "chip GPS terpilih tanpa kunci");
        isTrue(LiveLogic.sceneChipSelected429("KR","KR"),
            "chip Korea terpilih terkunci");
        isTrue(!LiveLogic.sceneChipSelected429("KR","JP"),
            "chip lama tidak terpilih");
        eq(0xFFFFC978,LiveLogic.weatherAccent429(0),"aksen cerah emas");
        eq(0xFF7FC4E8,LiveLogic.weatherAccent429(61),"aksen hujan biru");
        // v4.0.31 Mercusuar Indonesia tropis + lampu minyak
        isTrue(LiveLogic.tropicalWet431(1,3)>0.85,
            "tropis Januari musim hujan");
        isTrue(LiveLogic.tropicalWet431(8,0)<0.12,
            "tropis Agustus kemarau cerah");
        isTrue(LiveLogic.tropicalWet431(8,95)>0.9,
            "tropis badai asli mengalahkan kemarau");
        isTrue(LiveLogic.tropicalWet431(13,-1)
            ==LiveLogic.tropicalWet431(12,-1),
            "tropis bulan dijepit");
        isTrue(LiveLogic.oilLampFlicker431(1000,1,0,0)
            >LiveLogic.oilLampFlicker431(1000,0,0,0)-0.25,
            "petromaks tidak lebih redup jauh dari teplok");
        for(long tt=0;tt<20000;tt+=733){
            double f0=LiveLogic.oilLampFlicker431(tt,0,1,1);
            double f1=LiveLogic.oilLampFlicker431(tt,1,1,-1);
            isTrue(f0>=0.45&&f0<=1.15,"teplok kedip terbatas");
            isTrue(f1>=0.45&&f1<=1.15,"petromaks kedip terbatas");
        }
        near(0.5,LiveLogic.lighthouseBeam431(0),0.001,
            "sorot mercusuar fase awal");
        isTrue(LiveLogic.lighthouseBeam431(4000)>0.99,
            "sorot mercusuar puncak kiri");
        isTrue(LiveLogic.lighthouseBeam431(12000)<0.01,
            "sorot mercusuar berbalik kanan");
        // v4.0.31 kalender Indonesia: Hijriyah hisab cocok
        // tanggal resmi 2025, resolver satu event
        int[] hj=LiveLogic.hijriFromCivil431(2025,3,1);
        isTrue(hj[0]==1446&&hj[1]==9&&hj[2]==1,
            "1 Ramadan 1446 = 1 Mar 2025");
        isTrue("IDUL_FITRI".equals(
            LiveLogic.indonesiaHoliday431(2025,3,31)),
            "Idul Fitri 2025");
        isTrue("IDUL_ADHA".equals(
            LiveLogic.indonesiaHoliday431(2025,6,7)),
            "Idul Adha 2025");
        isTrue("ISRA_MIRAJ".equals(
            LiveLogic.indonesiaHoliday431(2025,1,27)),
            "Isra Miraj 2025");
        isTrue("MAULID".equals(
            LiveLogic.indonesiaHoliday431(2025,9,5)),
            "Maulid 2025");
        isTrue("TAHUN_BARU_ISLAM".equals(
            LiveLogic.indonesiaHoliday431(2025,6,27)),
            "Tahun Baru Islam 2025");
        isTrue("RAMADAN".equals(
            LiveLogic.indonesiaHoliday431(2025,3,15)),
            "Ramadan tengah bulan");
        isTrue("TAKBIRAN".equals(
            LiveLogic.indonesiaHoliday431(2025,3,30)),
            "malam takbiran");
        isTrue("KEMERDEKAAN".equals(
            LiveLogic.indonesiaHoliday431(2026,8,17)),
            "17 Agustus");
        isTrue("NATAL".equals(
            LiveLogic.indonesiaHoliday431(2026,12,25)),
            "Natal");
        isTrue("PANCASILA".equals(
            LiveLogic.indonesiaHoliday431(2026,6,1)),
            "Pancasila");
        isTrue("WAFAT_YESUS".equals(
            LiveLogic.indonesiaHoliday431(2025,4,18)),
            "Wafat Yesus 2025 (Paskah 20 Apr)");
        isTrue("KENAIKAN_YESUS".equals(
            LiveLogic.indonesiaHoliday431(2025,5,29)),
            "Kenaikan Yesus 2025");
        isTrue(LiveLogic.indonesiaHoliday431(2026,7,15)==null,
            "hari biasa tanpa motif");
        isTrue("Hari Kemerdekaan RI".equals(
            LiveLogic.indonesiaHolidayName431("KEMERDEKAAN")),
            "nama tampil kemerdekaan");
        // v4.0.32 chip hari besar Indonesia di panel:
        // semua 21 preset ada, scene Mercusuar, tropis
        String[] idCodes={"MALAM_TAHUN_BARU","TAHUN_BARU",
            "IMLEK","ISRA_MIRAJ","NYEPI","WAFAT_YESUS",
            "RAMADAN","TAKBIRAN","IDUL_FITRI","KARTINI",
            "BURUH","WAISAK","KENAIKAN_YESUS","PANCASILA",
            "IDUL_ADHA","TAHUN_BARU_ISLAM","KEMERDEKAAN",
            "MAULID","SUMPAH_PEMUDA","PAHLAWAN","NATAL"};
        boolean idOk=idCodes.length==21;
        for(String code:idCodes){
            LiveLogic.HolidayPreset hp=
                LiveLogic.holidayPreset("ID:"+code);
            if(hp==null||!"OTHER".equals(hp.country)
                    ||!("rainy".equals(hp.season)
                        ||"dry".equals(hp.season))
                    ||hp.temp<25
                    ||!code.equals(LiveLogic
                        .indonesiaHolidayCode432(LiveLogic
                            .indonesiaHolidayName431(code))))
                idOk=false;
        }
        isTrue(idOk,"21 preset chip Indonesia Mercusuar tropis");
        isTrue(LiveLogic.holidayPreset("ID:NYEPI").moon==0
            &&LiveLogic.holidayPreset("ID:WAISAK").moon==0.5
            &&LiveLogic.holidayPreset("ID:KEMERDEKAAN").wind==14,
            "preset Nyepi/Waisak/Kemerdekaan khas");
        isTrue(LiveLogic.eventTier("OTHER","Hari Suci Nyepi")==2
            &&LiveLogic.eventTier("OTHER","Hari Kartini")==1
            &&LiveLogic.eventTier("OTHER","Seollal")==0
            &&LiveLogic.eventTier("KR","Hari Suci Nyepi")==0,
            "tier Indonesia anti bocor antar-scene");
        LiveLogic.SimState idSim=new LiveLogic.SimState();
        idSim.holiday="ID:KEMERDEKAAN";
        isTrue(LiveLogic.simChipSelected("holidayID",
                "ID:KEMERDEKAAN",idSim,null)
            &&!LiveLogic.simChipSelected("holidayID",
                "ID:NYEPI",idSim,null),
            "highlight chip Indonesia");
        // v4.0.34 awan Mercusuar hilang saat cerah,
        // cakram matahari memudar sebelum gunung
        isTrue(LiveLogic.mercCloud434(0.9f,0)<=0.10f
            &&LiveLogic.mercCloud434(-1f,1)<=0.10f
            &&LiveLogic.mercCloud434(0.9f,2)<=0.55f
            &&LiveLogic.mercCloud434(0.1f,3)>=0.65f
            &&LiveLogic.mercCloud434(0.1f,61)>=0.85f
            &&LiveLogic.mercCloud434(0.4f,2)==0.4f,
            "awan Mercusuar mengikuti tutupan+cuaca");
        isTrue(LiveLogic.mercSunDisc434(0.30f)==1f
            &&LiveLogic.mercSunDisc434(0.545f)==0f
            &&LiveLogic.mercSunDisc434(0.4875f)>0.4f
            &&LiveLogic.mercSunDisc434(0.4875f)<0.6f
            &&LiveLogic.mercSunDisc434(0.47f)
                >LiveLogic.mercSunDisc434(0.50f),
            "cakram matahari memudar sebelum gunung");
        // v4.0.35 garis cirrus di atas Namsan hilang saat
        // mendung pekat/hujan, tipis saja saat cerah
        isTrue(LiveLogic.cirrusStreak435(0.1f,0f)>0.15f
            &&LiveLogic.cirrusStreak435(0.1f,0f)<=0.22f
            &&LiveLogic.cirrusStreak435(0.85f,0f)==0f
            &&LiveLogic.cirrusStreak435(0.1f,1f)==0f
            &&LiveLogic.cirrusStreak435(0.55f,0f)
                <LiveLogic.cirrusStreak435(0.2f,0f),
            "cirrus hilang mendung/hujan, tipis cerah");
        // v4.0.36 meteor komet seperti gambar Wahyu +
        // lampion Tahun Baru dibuang
        isTrue(LiveLogic.meteorDurationMs436(1f)==3400L
            &&LiveLogic.meteorDurationMs436(0f)==1900L
            &&LiveLogic.meteorCometScale436(1f)==1f
            &&LiveLogic.meteorCometScale436(0f)==0.55f
            &&LiveLogic.meteorFragment436(0.2,1f)==0f
            &&LiveLogic.meteorFragment436(0.675f,1f)>0.9f
            &&LiveLogic.meteorFragment436(0.675f,0f)
                <LiveLogic.meteorFragment436(0.675f,1f),
            "meteor komet besar puncak hujan meteor asli");
        isTrue(!LiveLogic.lanternAttachMode("Tahun Baru")
            &&!LiveLogic.lanternAttachMode("Malam Tahun Baru")
            &&!LiveLogic.branchLanternMode("Tahun Baru")
            &&LiveLogic.newYearLanternSuppressed436("Tahun Baru")
            &&LiveLogic.newYearLanternSuppressed436(
                "Malam Tahun Baru")
            &&!LiveLogic.newYearLanternSuppressed436("Seollal")
            &&LiveLogic.lanternAttachMode("Seollal"),
            "lampion Tahun Baru dibuang, Seollal tetap");
        // v4.0.40 musim/callsign per scene + awan klasifikasi
        isTrue("rainy".equals(LiveLogic.normalizeSeasonForScene440("OTHER","winter"))
            &&"dry".equals(LiveLogic.normalizeSeasonForScene440("OTHER","autumn"))
            &&"spring".equals(LiveLogic.normalizeSeasonForScene440("KR","spring"))
            &&"rainy".equals(LiveLogic.normalizeSeasonForScene440("JP","winter")),
            "chip musim dinormalkan per scene");
        isTrue(LiveLogic.simCallsign440("OTHER",0).startsWith("GIA")
            &&LiveLogic.simCallsign440("JP",0).startsWith("GIA")
            &&LiveLogic.simCallsign440("KR",0).startsWith("KAL")
            &&!LiveLogic.callsignAllowed440("OTHER","JAL516")
            &&!LiveLogic.callsignAllowed440("OTHER","KAL901")
            &&LiveLogic.callsignAllowed440("OTHER","GIA401")
            &&!LiveLogic.callsignAllowed440("JP","JAL516")
            &&LiveLogic.callsignAllowed440("JP","GIA401")
            &&!LiveLogic.callsignAllowed440("KR","JAL516"),
            "callsign mengikuti negara lanskap");
        float[] gCir=LiveLogic.cloudGenus440(0.7f,0.1f,0.05f,0.25f,1,0f,0f,0f,0.5f);
        float[] gCb=LiveLogic.cloudGenus440(0.6f,0.7f,0.8f,0.95f,95,0.8f,1f,0f,0.9f);
        float[] gNim=LiveLogic.cloudGenus440(0.1f,0.4f,0.8f,0.9f,61,0.8f,0f,0f,0.9f);
        float[] gCu=LiveLogic.cloudGenus440(0.05f,0.15f,0.55f,0.35f,2,0f,0f,0f,0.7f);
        float[] gSt=LiveLogic.cloudGenus440(0.05f,0.1f,0.7f,0.85f,45,0f,0f,0.9f,0.95f);
        isTrue(gCir[0]>0.3f&&gCir[8]==0f&&gCb[8]>0.7f
            &&gNim[9]>0.5f&&gCu[6]>0.15f&&gSt[7]>0.7f,
            "awan klasifikasi mengikuti lapisan+cuaca asli");
        // v4.0.41 patch Korea: puncak ranting, meteor
        // sparkle ease/fade/dt, bendera opak
        isTrue(LiveLogic.branchPeak441(1f,0f,0f)==1f
            &&LiveLogic.branchPeak441(0f,0.95f,0f)==1f
            &&LiveLogic.branchPeak441(0f,0f,0.9f)>0.85f
            &&LiveLogic.branchPeak441(0.4f,0.3f,0.2f)==0f
            &&LiveLogic.branchPeak441(0.75f,0f,0f)>0.4f
            &&LiveLogic.branchPeak441(0.75f,0f,0f)<0.6f,
            "puncak ranting semi/panas/gugur penuh");
        isTrue(LiveLogic.meteorEase441(0)==0.0
            &&LiveLogic.meteorEase441(1)==1.0
            &&Math.abs(LiveLogic.meteorEase441(0.5)-0.5)<1e-9
            &&LiveLogic.meteorEase441(0.25)<0.25
            &&LiveLogic.meteorEase441(0.75)>0.75
            &&LiveLogic.meteorFade441(0)==0f
            &&LiveLogic.meteorFade441(1)==0f
            &&LiveLogic.meteorFade441(0.5)==1f
            &&LiveLogic.meteorFade441(0.11)>0.4f
            &&LiveLogic.meteorFade441(0.11)<0.6f,
            "meteor sparkle ease-in-out tanpa pop-in");
        isTrue(LiveLogic.clampDtMs441(5000L)==50L
            &&LiveLogic.clampDtMs441(16L)==16L
            &&LiveLogic.clampDtMs441(-5L)==0L,
            "delta meteor ter-clamp 0,05 dtk");
        isTrue(LiveLogic.flagShade441(0xFFFFFFFF,0.66f)
                ==0xFFA8A8A8
            &&(LiveLogic.flagShade441(0xFFCD2E3A,0.66f)
                >>>24)==0xFF
            &&LiveLogic.flagShade441(0xFFCD2E3A,1f)
                ==0xFFCD2E3A,
            "kain bendera malam gelap tapi opak");
        int[] stops65=LiveLogic.smoothGradientStops438(
            new int[]{0xFF2E6E8E,0xFF7FB6C9,0xFFD9E8E4},
            new float[]{0f,0.5f,1f},65);
        int maxStep65=0;
        for(int i=1;i<stops65.length;i++)for(int sh=0;sh<24;sh+=8)
            maxStep65=Math.max(maxStep65,Math.abs(
                ((stops65[i]>>sh)&0xFF)
                -((stops65[i-1]>>sh)&0xFF)));
        isTrue(stops65.length==65&&maxStep65<=3,
            "gradasi langit 65 stop langkah warna kecil");
        // v4.0.42 aset vektor diperkaya
        isTrue(LiveLogic.cloudGenusPlate442(0.02f,0f,0f)==0
            &&LiveLogic.cloudGenusPlate442(0.5f,0f,0f)==1
            &&LiveLogic.cloudGenusPlate442(0.85f,0f,0f)==2
            &&LiveLogic.cloudGenusPlate442(0.85f,0f,0.8f)==3
            &&LiveLogic.cloudGenusPlate442(0.85f,0.6f,0.8f)==4
            &&LiveLogic.cloudGenusPlate442(Float.NaN,Float.NaN,Float.NaN)==0,
            "genus awan plate dari tutupan/badai/kabut asli");
        isTrue(LiveLogic.monthAccent442(false,4)==0xFFF8B7CD
            &&LiveLogic.monthAccent442(true,1)==0xFFF07832
            &&LiveLogic.monthAccent442(false,0)
                ==LiveLogic.monthAccent442(false,1)
            &&LiveLogic.monthAccent442(true,99)
                ==LiveLogic.monthAccent442(true,12)
            &&LiveLogic.monthFgAlpha442(true)
                >LiveLogic.monthFgAlpha442(false),
            "aksen bunga bulan fenologi/flamboyan + alpha fg");
        // v4.0.43 gunung wipe+rebuild: musim kontinu,
        // palet faset, salju, crest haze cap, cache key,
        // sparkle battery saver
        isTrue(Math.abs(LiveLogic.mountainSeasonProgress443(20))<1e-9
            &&Math.abs(LiveLogic.mountainSeasonProgress443(20+91.25)-0.25)<1e-9
            &&LiveLogic.mountainSeasonProgress443(Double.NaN)==0.0,
            "progres musim gunung kontinu membungkus");
        int cWin=LiveLogic.mountainColor443(0.0,0,1);
        int cSpr=LiveLogic.mountainColor443(0.25,0,1);
        int cMid=LiveLogic.mountainColor443(0.125,0,1);
        isTrue(cWin!=cSpr&&cMid!=cWin&&cMid!=cSpr
            &&LiveLogic.mountainColor443(0.5,2,2)
                !=LiveLogic.mountainColor443(0.75,2,2)
            &&LiveLogic.mountainColor443(0.0,9,9)
                ==LiveLogic.mountainColor443(0.0,2,3),
            "palet faset gunung 4 musim berlerp smoothstep");
        isTrue(LiveLogic.mountainSnow443(0.0)==1f
            &&LiveLogic.mountainSnow443(0.5)==0f
            &&LiveLogic.mountainSnow443(0.10)>0.4f
            &&LiveLogic.mountainSnow443(0.10)<0.6f,
            "salju gunung penuh dingin nol panas");
        isTrue(LiveLogic.crestHaze443(1f,1f,1f)<=0.22f
            &&LiveLogic.crestHaze443(0f,0f,0f)==0f
            &&LiveLogic.crestHaze443(Float.NaN,0.5f,0f)>0f,
            "haze puncak gunung dibatasi 0,22");
        long mk1=LiveLogic.mountainCacheKey443(1,1080,2400,10,2,0,1,6,4);
        isTrue(mk1!=LiveLogic.mountainCacheKey443(1,1080,2400,11,2,0,1,6,4)
            &&mk1!=LiveLogic.mountainCacheKey443(2,1080,2400,10,2,0,1,6,4)
            &&mk1!=LiveLogic.mountainCacheKey443(1,1080,2400,10,2,0,1,7,4)
            &&mk1==LiveLogic.mountainCacheKey443(1,1080,2400,10,2,0,1,6,4)
            &&LiveLogic.mountainSeasonBucket443(0.5)==48,
            "kunci cache gunung lengkap per bucket");
        isTrue(LiveLogic.meteorSparkleCount443(26,0f)==26
            &&LiveLogic.meteorSparkleCount443(26,1f)==9
            &&LiveLogic.meteorSparkleCount443(26,Float.NaN)==26,
            "battery saver mengurangi sparkle meteor saja");
        // v4.0.46 haze puncak profil lonceng: alpha nol
        // di kedua ujung band (tidak ada tepi horizontal
        // di horizon), puncak di tengah <= cap 0,22
        int[] bell446=LiveLogic.alphaProfile438(0xFFB9CBD2,
            (int)(255*LiveLogic.crestHaze443(1f,1f,1f)),33,1);
        isTrue((bell446[0]>>>24)==0
            &&(bell446[bell446.length-1]>>>24)==0
            &&(bell446[bell446.length/2]>>>24)>40
            &&(bell446[bell446.length/2]>>>24)<=56,
            "haze puncak lonceng nol di tepi horizon");
        isTrue(LiveLogic.wispEdgeFade444(0f)==0f
            &&LiveLogic.wispEdgeFade444(1f)==0f
            &&LiveLogic.wispEdgeFade444(0.5f)==1f
            &&LiveLogic.wispEdgeFade444(0.125f)>0.4f
            &&LiveLogic.wispEdgeFade444(0.125f)<0.6f
            &&LiveLogic.wispEdgeFade444(Float.NaN)==0f,
            "feather tepi sprite wisp nol di ujung penuh di tengah");
        // v4.0.45 ekspansi vektor bucket menuju ~1 GB
        isTrue(LiveLogic.hourBucket445(0.0)==0
            &&LiveLogic.hourBucket445(23.99)==23
            &&LiveLogic.hourBucket445(24.5)==0
            &&LiveLogic.hourBucket445(-1.5)==22
            &&LiveLogic.hourBucket445(Double.NaN)==12,
            "bucket jam ekspansi membungkus 24 jam");
        isTrue(LiveLogic.weatherBucket445(0)==0
            &&LiveLogic.weatherBucket445(2)==1
            &&LiveLogic.weatherBucket445(3)==2
            &&LiveLogic.weatherBucket445(45)==3
            &&LiveLogic.weatherBucket445(53)==4
            &&LiveLogic.weatherBucket445(63)==5
            &&LiveLogic.weatherBucket445(73)==6
            &&LiveLogic.weatherBucket445(95)==7,
            "bucket cuaca ekspansi dari kode WMO");
        isTrue(LiveLogic.windBucket445(0f)==0
            &&LiveLogic.windBucket445(0.3f)==1
            &&LiveLogic.windBucket445(0.6f)==2
            &&LiveLogic.windBucket445(1f)==3
            &&LiveLogic.windBucket445(Float.NaN)==0
            &&LiveLogic.moonBucket445(0.0)==0
            &&LiveLogic.moonBucket445(0.5)==4
            &&LiveLogic.moonBucket445(0.99)==7,
            "bucket angin + fase bulan ekspansi");
        isTrue(LiveLogic.eventBucket445(null)==-1
            &&LiveLogic.eventBucket445("")==-1
            &&LiveLogic.eventBucket445("Gwangbokjeol")==1
            &&LiveLogic.eventBucket445("Hari Suci Nyepi")==4
            &&LiveLogic.eventBucket445("Hari Raya Natal")==3
            &&LiveLogic.eventBucket445("Chuseok")==6
            &&LiveLogic.eventBucket445("Tahun Baru Masehi")==7
            &&LiveLogic.eventBucket445("Seollal")==0,
            "bucket motif hari besar ekspansi");
        long ek1=LiveLogic.expansionCacheKey445(1,1080,2400,10,2,0,1,6,4,2);
        isTrue(ek1!=LiveLogic.expansionCacheKey445(1,1080,2400,10,3,0,1,6,4,2)
            &&ek1!=LiveLogic.expansionCacheKey445(1,1080,2400,10,2,0,1,6,4,3)
            &&ek1==LiveLogic.expansionCacheKey445(1,1080,2400,10,2,0,1,6,4,2),
            "kunci cache ekspansi lengkap + qualityTier");
        isTrue(LiveLogic.dekadBucket445(1)==0
            &&LiveLogic.dekadBucket445(100)==9
            &&LiveLogic.dekadBucket445(365)==35
            &&LiveLogic.dekadBucket445(999)==35,
            "bucket dekad fenologi ekspansi");
        // v4.0.47 flicker/dim/freeze/penghemat baterai
        isTrue(LiveLogic.plateFade447(-1)==1f
            &&LiveLogic.plateFade447(0)==0f
            &&LiveLogic.plateFade447(350)>0.4f
            &&LiveLogic.plateFade447(350)<0.6f
            &&LiveLogic.plateFade447(700)==1f
            &&LiveLogic.plateFade447(5000)==1f,
            "plate decode async fade-in 700ms bukan pop");
        isTrue(LiveLogic.saverSmooth447(-1f,0.55f,16)==0.55f
            &&LiveLogic.saverSmooth447(0f,0.55f,16)<0.02f
            &&LiveLogic.saverSmooth447(0f,0.55f,2000)>0.4f
            &&LiveLogic.saverSmooth447(0.55f,0f,16)>0.53f,
            "saver dihaluskan tau 1,2dtk anti dim melangkah");
        isTrue(LiveLogic.frameTargetSaver447(1f,true,16666667L)
                ==33333333L
            &&LiveLogic.frameTargetSaver447(0.9f,false,16666667L)
                ==33333333L
            &&LiveLogic.frameTargetSaver447(0f,false,16666667L)
                ==33333333L
            &&LiveLogic.frameTargetSaver447(0f,false,0)
                ==33333333L,
            "v4.0.50 selalu 30fps rata anti flicker/dim");
        isTrue(LiveLogic.plateFade450(0,true)==1f
            &&LiveLogic.plateFade450(0,false)==0f
            &&LiveLogic.plateFade450(700,false)==1f,
            "v4.0.50 fade plate hanya pertama tampil");
        isTrue(LiveLogic.windBucketHyst447(-1,0.3f)==1
            &&LiveLogic.windBucketHyst447(1,0.47f)==1
            &&LiveLogic.windBucketHyst447(1,0.51f)==2
            &&LiveLogic.windBucketHyst447(2,0.42f)==2
            &&LiveLogic.windBucketHyst447(2,0.39f)==1
            &&LiveLogic.windBucketHyst447(0,0.20f)==0
            &&LiveLogic.windBucketHyst447(0,0.24f)==1,
            "bucket angin hysteresis anti plate bolak-balik");
        isTrue(LiveLogic.genusPlateHyst447(-1,0f,0f,0.5f)==2
            &&LiveLogic.genusPlateHyst447(2,0f,0f,0.37f)==2
            &&LiveLogic.genusPlateHyst447(2,0f,0f,0.30f)==1
            &&LiveLogic.genusPlateHyst447(1,0f,0f,0.43f)==1
            &&LiveLogic.genusPlateHyst447(1,0f,0f,0.50f)==2
            &&LiveLogic.genusPlateHyst447(3,0f,0f,0.65f)==3
            &&LiveLogic.genusPlateHyst447(4,0.22f,0f,0.9f)==4
            &&LiveLogic.genusPlateHyst447(0,0.30f,0f,0.9f)==4,
            "genus awan hysteresis anti plate bolak-balik");
        isTrue(LiveLogic.plateCacheCount447(0f)==32
            &&LiveLogic.plateCacheCount447(0.9f)==32
            &&LiveLogic.plateCacheBytes447(0f)
                ==LiveLogic.plateCacheBytes447(0.9f)
            &&LiveLogic.saverSecondaryAlpha447(0f)==1f
            &&LiveLogic.saverSecondaryAlpha447(0.3f)==1f
            &&LiveLogic.saverSecondaryAlpha447(0.45f)==0f
            &&LiveLogic.saverSecondaryAlpha447(0.375f)>0.4f
            &&LiveLogic.saverSecondaryAlpha447(0.375f)<0.6f,
            "cap cache plate + alpha sekunder saver");
        isTrue(LiveLogic.drawEmaUpdate(10,10000)<13,
            "EMA clamp 40ms frame macet tidak meracuni pacing");
        // v4.0.48 migrasi penghapusan scene/tanggalan lama
        {
            LiveState legacy=new LiveState(2,12.5,40,10,20,30,8.0,270.0,
                14.0,65,4.0,18.0,3.0,42,55,0.0,45,425,1010,true,
                35.68,139.69,"Lokasi lama","OTHER","JAL516",90f,10000f,
                now-5*60000L,now-10*60000L,"Open-Meteo");
            String legacyText=legacy.encode()
                .replace("countryKey=OTHER","countryKey=JP")
                .replace("minRain=45","kasagumo=0.8\nminRain=45");
            LiveState migrated=LiveState.decode(legacyText);
            isTrue(migrated!=null&&"OTHER".equals(migrated.countryKey)
                &&!legacy.encode().contains("kasagumo="),
                "snapshot lama JP+kasagumo terbaca Mercusuar");
            isTrue(LiveLogic.eventBucket445("Shogatsu")!=7
                &&LiveLogic.eventBucket445("Hanami")!=2
                &&LiveLogic.eventBucket445("Kembang api")==5
                &&LiveLogic.eventBucket445("Fireworks")==5,
                "bucket motif lama dibuang, kembang api tetap");
            LiveLogic.SimState chip=new LiveLogic.SimState();
            chip.weather=2; chip.cloud=40; chip.afterRain=true;
            isTrue(LiveLogic.simChipSelected(
                    "weather","2:40:18:1",chip,null)
                &&!LiveLogic.simChipSelected(
                    "holidayJP","JP:Obon",chip,null),
                "chip cuaca lama tidak menghidupkan scene lama");
        }
        // v4.0.49 mask feather plate anti semu kotak
        isTrue(LiveLogic.plateMaskKind449(
                "detail437/korea-winter-mid.webp")==1
            &&LiveLogic.plateMaskKind449(
                "detail445/mercusuar-hour19-fg.webp")==2
            &&LiveLogic.plateMaskKind449(
                "detail445/cloud-cirrus-night.webp")==3
            &&LiveLogic.plateMaskKind449(
                "detail445/sky-moon4.webp")==3
            &&LiveLogic.plateMaskKind449("sprites/magpie.png")==0,
            "kelas mask plate 449");
        isTrue(LiveLogic.plateMask449(1,0.63f,0.36f)==1f
            &&Math.abs(LiveLogic.plateMask449(1,0.23f,0.69f)-0.30f)<0.001f
            &&LiveLogic.plateMask449(1,0.20f,0.30f)==1f
            &&LiveLogic.plateMask449(1,0.20f,0.90f)==1f,
            "mask Korea nol di landmark, penuh di luar");
        {
            float near449=LiveLogic.plateMask449(1,0.23f,0.572f);
            float mid449=LiveLogic.plateMask449(1,0.23f,0.564f);
            float far449=LiveLogic.plateMask449(1,0.23f,0.548f);
            isTrue(near449>0f&&near449<mid449&&mid449<far449
                &&far449<1f
                &&LiveLogic.plateMask449(1,0.63f,0.10f)==1f
                &&LiveLogic.plateMask449(1,0.80f,0.36f)==1f
                // v4.0.55 tanpa plateau skyF: di kolom menara
                // mask naik monoton ke langit, nol di landmark
                &&LiveLogic.plateMask449(1,0.80f,0.48f)==1f
                &&LiveLogic.plateMask449(1,0.80f,0.50f)>0.9f
                &&LiveLogic.plateMask449(1,0.80f,0.60f)
                    <LiveLogic.plateMask449(1,0.80f,0.52f)
                &&Math.abs(LiveLogic.plateMask449(1,0.80f,0.70f)-0.30f)<0.001f,
                "v4.0.55 langit Korea tanpa kolom/plateau mask");
        }
        isTrue(LiveLogic.plateMask449(2,0.50f,0.40f)==0f
            &&LiveLogic.plateMask449(2,0.58f,0.66f)==0f
            &&LiveLogic.plateMask449(2,0.20f,0.90f)==1f
            &&LiveLogic.plateMask449(2,0.20f,0.60f)>0f
            &&LiveLogic.plateMask449(2,0.20f,0.60f)<1f,
            "mask Mercusuar daratan+landmark feather");
        isTrue(LiveLogic.plateMask449(3,0f,0.5f)==0f
            &&LiveLogic.plateMask449(3,0.5f,0f)==0f
            &&LiveLogic.plateMask449(3,1f,0.5f)==0f
            &&LiveLogic.plateMask449(3,0.5f,0.5f)==1f
            &&LiveLogic.plateMask449(0,0f,0f)==1f,
            "mask langit nol di semua tepi bitmap");
        isTrue(LiveLogic.plateMask449(3,0.5f,0.645f)==0f
            &&LiveLogic.plateMask449(3,0.5f,0.63f)<0.06f
            &&LiveLogic.plateMask449(3,0.5f,0.59f)
                <LiveLogic.plateMask449(3,0.5f,0.55f)
            &&LiveLogic.plateMask449(3,0.5f,0.53f)==1f,
            "v4.0.55 mask langit nol sebelum tepi konten 0,629");
        // v4.0.56 audit kotak malam: mask Korea profil
        // vertikal murni, TIDAK bergantung x sama sekali
        // (rect landmark x0,66-0,94 lama dibuang), jadi
        // batas kolom di belakang Namsan tidak bisa
        // terbentuk; feather tepi plate langit cukup
        // 0,02 di dalam overscan dst.
        {
            boolean xFree456=true;
            float[] vs456={0f,0.30f,0.50f,0.547f,0.58f,
                0.62f,0.70f,0.84f,0.87f,0.90f,1f};
            for(float v456:vs456){
                float ref456=LiveLogic.plateMask449(1,0.10f,v456);
                float[] us456={0f,0.50f,0.66f,0.80f,0.94f,1f};
                for(float u456:us456)
                    if(Math.abs(LiveLogic.plateMask449(1,u456,v456)
                            -ref456)>0.0001f)xFree456=false;
            }
            isTrue(xFree456
                &&LiveLogic.plateMask449(1,0.80f,0.50f)==1f
                &&Math.abs(LiveLogic.plateMask449(1,0.80f,0.70f)
                    -0.30f)<0.001f
                &&LiveLogic.plateMask449(1,0.80f,0.90f)==1f
                &&LiveLogic.plateMask449(3,0.05f,0.30f)==1f
                &&LiveLogic.plateMask449(3,0.95f,0.30f)==1f
                &&LiveLogic.plateMask449(3,0.5f,0.03f)==1f,
                "v4.0.56 mask Korea tanpa batas x, tepi langit di overscan");
        }
        // v4.0.51 langit gradien + pesawat 60 fps aman;
        // v4.0.53 ambang diperketat (EMA CPU tidak mengukur
        // antrean GPU plate): naik EMA<5,5 + dwell 10dtk,
        // turun EMA>11 dwell 1,2dtk
        isTrue(LiveLogic.frameTarget451(33333333L,0f,false,-1,4.0,15000)
                ==16666667L
            &&LiveLogic.frameTarget451(33333333L,0f,false,-1,5.0,20000)
                ==33333333L
            &&LiveLogic.frameTarget451(33333333L,0f,false,-1,5.0,6000)
                ==33333333L
            &&LiveLogic.frameTarget451(33333333L,0f,false,-1,6.5,20000)
                ==33333333L
            &&LiveLogic.frameTarget451(33333333L,0.25f,false,-1,4.0,20000)
                ==33333333L,
            "v4.0.53 naik 60 hanya draw sangat muat + dwell 10dtk");
        isTrue(LiveLogic.frameTarget451(16666667L,0f,true,-1,3.0,0)
                ==33333333L
            &&LiveLogic.frameTarget451(16666667L,0.55f,false,-1,3.0,0)
                ==33333333L
            &&LiveLogic.frameTarget451(16666667L,0f,false,3,3.0,0)
                ==33333333L
            &&LiveLogic.frameTarget451(16666667L,0f,false,2,3.0,3000)
                ==33333333L
            &&LiveLogic.frameTarget451(16666667L,0f,false,-1,12.0,1500)
                ==33333333L
            &&LiveLogic.frameTarget451(16666667L,0f,false,-1,12.0,500)
                ==16666667L
            &&LiveLogic.frameTarget451(16666667L,0f,false,-1,5.0,9000)
                ==16666667L,
            "v4.0.53 turun 30 saver/thermal/frame-drop, hysteresis");
        // v4.0.53 audit flicker/dim/freeze
        isTrue(LiveLogic.vsyncEma453(8_333_333,16_666_667,1)
                ==8_333_333
            &&LiveLogic.vsyncEma453(8_333_333,16_666_667,4)
                ==16_666_667
            &&LiveLogic.vsyncEma453(16_666_667,8_333_333,0)
                <16_666_667
            &&LiveLogic.vsyncEma453(8_333_333,33_000_000,1)
                ==8_333_333,
            "v4.0.53 EMA vsync snap 120->60Hz, jank tunggal ditolak");
        isTrue(LiveLogic.quantizeFrameTarget453(16_666_667,11_111_111)
                ==22_222_222L
            &&LiveLogic.quantizeFrameTarget453(33_333_333,6_944_444)
                ==34_722_220L
            &&LiveLogic.quantizeFrameTarget453(16_666_667,8_333_333)
                ==16_666_666L
            &&LiveLogic.quantizeFrameTarget453(33_333_333,16_666_667)
                ==33_333_334L,
            "v4.0.53 target frame kelipatan vsync rata");
        isTrue(LiveLogic.effectiveSaver453(0f,2,false)==0.35f
            &&LiveLogic.effectiveSaver453(0f,3,false)==0.55f
            &&LiveLogic.effectiveSaver453(0.1f,-1,true)==0.55f
            &&LiveLogic.effectiveSaver453(0.45f,0,false)==0.45f
            &&LiveLogic.effectiveSaver453(Float.NaN,-1,false)==0f,
            "v4.0.53 thermal/power-save menurunkan tier renderer");
        isTrue(!LiveLogic.plateAlphaVisible453(2)
            &&LiveLogic.plateAlphaVisible453(3)
            &&LiveLogic.decodeStale453(1000,2000)
            &&!LiveLogic.decodeStale453(1000,1500)
            &&!LiveLogic.decodeStale453(0,99999),
            "v4.0.53 plate alpha tipis dilewati, decode basi dibuang");
        isTrue(LiveLogic.aircraftDt451(1000,1016)==16
            &&LiveLogic.aircraftDt451(1000,1500)==50
            &&LiveLogic.aircraftDt451(1000,900)==0
            &&LiveLogic.aircraftDt451(0,1000)==0
            &&LiveLogic.aircraftClock451(10000,10000,11000)==10050
            &&LiveLogic.aircraftClock451(10000,10000,10016)==10016
            &&LiveLogic.aircraftClock451(10000,10000,20000)==20000
            &&LiveLogic.aircraftClock451(0,0,12345)==12345,
            "v4.0.51 jam pesawat dt clamp 0,05dtk + resync drift");
        {
            long sk=LiveLogic.skyPlateCacheKey451(1,1080,2400,19,2,1,4,2,1);
            isTrue(sk==LiveLogic.skyPlateCacheKey451(1,1080,2400,19,2,1,4,2,1)
                &&sk!=LiveLogic.skyPlateCacheKey451(1,1080,2400,20,2,1,4,2,1)
                &&sk!=LiveLogic.skyPlateCacheKey451(1,1080,2400,19,3,1,4,2,1)
                &&sk!=LiveLogic.skyPlateCacheKey451(1,1080,2400,19,2,2,4,2,1)
                &&sk!=LiveLogic.skyPlateCacheKey451(1,1080,2400,19,2,1,5,2,1)
                &&sk!=LiveLogic.skyPlateCacheKey451(1,1080,2400,19,2,1,4,3,1)
                &&sk!=LiveLogic.skyPlateCacheKey451(1,1080,2400,19,2,1,4,2,2),
                "v4.0.51 kunci cache langit jam/cuaca/angin/bulan/skala/tier");
        }

        // v4.0.54 audit lanjutan: crop plate, crossfade
        // bucket, vote hysteresis
        isTrue(LiveLogic.plateCropTop454("korea-hour19-mid")==0.50f
            &&LiveLogic.plateCropTop454("mercusuar-wx-rain-mid")==0.50f
            &&LiveLogic.plateCropTop454("cloud-cirrus-day")==0f
            &&LiveLogic.plateCropBottom454("cloud-cirrus-day")==0.68f
            &&LiveLogic.plateCropBottom454("sky-moon4")==0.68f
            &&LiveLogic.plateCropBottom454("korea-hour19-mid")==1f
            &&LiveLogic.plateCropTop454(null)==0f,
            "v4.0.54 crop plate zona alpha-nol, fill turun");
        isTrue(LiveLogic.plateCrossfade454(0)==0f
            &&LiveLogic.plateCrossfade454(700)==0.5f
            &&LiveLogic.plateCrossfade454(1400)==1f
            &&LiveLogic.plateCrossfade454(99999)==1f,
            "v4.0.54 crossfade bucket plate 1,4dtk smoothstep");
        isTrue(LiveLogic.voteFps454(0f,true,0,0)==60f
            &&LiveLogic.voteFps454(0f,false,0,0)==60f
            &&LiveLogic.voteFps454(60f,true,3000,0)==60f
            &&LiveLogic.voteFps454(30f,false,0,10000)==60f,
            "v4.0.54 vote LTPO hysteresis 3dtk turun 10dtk naik");
        isTrue(LiveLogic.promoteCooldown454(0)==0L
            &&LiveLogic.promoteCooldown454(1)==60000L
            &&LiveLogic.promoteCooldown454(2)==300000L
            &&LiveLogic.promoteCooldown454(3)==-1L,
            "v4.0.54 cooldown/latch promosi anti ping-pong 60-30");
        System.out.println("Uji LiveLogic/LiveState: "+checks+" pemeriksaan, "
            +failures+" gagal");
        if(failures>0)System.exit(1);
    }
}
