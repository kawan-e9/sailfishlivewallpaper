import id.wahyu.sailfishwallpaper.LiveLogic;
import id.wahyu.sailfishwallpaper.LiveState;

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

        System.out.println("Uji LiveLogic/LiveState: "+checks+" pemeriksaan, "
            +failures+" gagal");
        if(failures>0)System.exit(1);
    }
}
