package id.wahyu.sailfishwallpaper;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.view.Choreographer;
import android.widget.*;
import java.util.*;

/** Pratinjau + tombol pasang live wallpaper. Panduan izin latar
 *  per merek: vivo OriginOS (termasuk China ROM/iManager) dan
 *  Samsung One UI (Device Care, aplikasi tidur). Tidak perlu jadi
 *  launcher: wallpaper hidup jalan di launcher bawaan. */
public final class MainActivity extends Activity {
    private PreviewView preview; private TextView info; private TextView phaseInfo; private TextView livePanel; private TextView geoInfo; private TextView sliderLabel; private long lastTap=0;
    // v3.7.6 scroll mulus: status scroll + throttle panel
    private ScrollView scrollView; private boolean userScrolling=false;
    private View simCardView; // v3.9.7 target tombol Simulasi
    private boolean infoDirtyWhileScrolling=false;
    // v3.8.1 anti-lag panel: jari menggeser slider, jam throttle
    // pratinjau/panel (berbasis waktu, bukan hitung frame), nilai
    // peneduh menunggu disimpan, satu toast dipakai ulang.
    private boolean userInteracting=false;
    private long lastPreviewDrawMs=0,lastInfoMs=0,lastRefreshCheckMs=0;
    private long lastPreviewCheckNs=0; // v3.8.7 pacing dari frameTimeNanos
    private long lastLivePanelMs=0,lastGuideMs=0,lastPlayMs=0;
    private int pendingDim=-1,lastPlayMinute=-1;
    private Toast toastInstance=null;
    private String lastGeoKey=""; private final Rect previewRect=new Rect();
    private final Map<TextView,Boolean> chipSelState=new HashMap<>();
    private boolean userTouching454=false;
    private boolean previewDirtyWhileScrolling454=false;
    private final Runnable scrollIdle=new Runnable(){
        public void run(){
            // v4.0.54 jari masih menahan panel = belum idle,
            // preview/panel jangan render di bawah jari
            if(userTouching454){ handler.postDelayed(this,180); return; }
            userScrolling=false;
            if(infoDirtyWhileScrolling){ infoDirtyWhileScrolling=false; updateInfo(); }
            previewDirtyWhileScrolling454=false;
            invalidatePreview();
        } };
    private boolean previewVisible(){
        return preview!=null&&preview.getLocalVisibleRect(previewRect)
            &&previewRect.height()>dp(40);
    }
    /** setText hanya bila berubah: teks sama tidak memicu layout
     *  ulang sehalaman (penyebab scroll ngelag tiap detik). */
    private static void setTextIfChanged(TextView tv,String s){
        if(tv!=null&&s!=null&&!s.contentEquals(tv.getText()))tv.setText(s);
    }
    /** v3.8.1 gambar ulang pratinjau hanya bila benar-benar
     *  terlihat: slider peneduh/chip ada jauh di bawah pratinjau,
     *  invalidate di sana dulu memaksa render scene penuh yang
     *  tidak dilihat siapa-siapa. */
    private void invalidatePreview(){
        // v4.0.54 gate terpusat: SEMUA pemanggil (callback
        // refresh dll) tertahan saat scroll, flush sekali
        // di scrollIdle. Dulu callback refresh menembus gate
        // = render scene penuh di tengah fling.
        if(userScrolling){ previewDirtyWhileScrolling454=true; return; }
        if(preview!=null&&previewVisible())preview.invalidate();
    }
    private final Runnable updateInfoLater=new Runnable(){
        public void run(){ updateInfo(); } };
    /** v3.8.1 updateInfo dikoalesi: ketukan chip/geseran slider
     *  beruntun jadi satu update panel, bukan satu per ketukan. */
    private void scheduleUpdateInfo(long delayMs){
        handler.removeCallbacks(updateInfoLater);
        if(delayMs<=0)handler.post(updateInfoLater);
        else handler.postDelayed(updateInfoLater,delayMs);
    }
    /** v4.0.22 callback async (refresh/ramalan selesai sesudah
     *  activity ditutup) tidak boleh menyentuh UI/toast lagi. */
    private boolean activityAlive(){
        return !isFinishing()&&!isDestroyed();
    }
    /** v4.0.22 izin lokasi ditolak permanen: sudah pernah
     *  diminta dan sistem tidak lagi menampilkan dialog
     *  (shouldShowRequestPermissionRationale false). Minta
     *  lagi hanya menghasilkan penolakan seketika + toast
     *  berulang tiap aplikasi dibuka; jalan jujurnya lewat
     *  Pengaturan aplikasi. */
    private boolean locationPermanentlyDenied(){
        if(Weather.hasLocationPermission(this))return false;
        boolean asked=getSharedPreferences("sailfish_wallpaper",
            MODE_PRIVATE).getBoolean("locPermAsked422",false);
        return asked
            &&!shouldShowRequestPermissionRationale(
                android.Manifest.permission.ACCESS_FINE_LOCATION)
            &&!shouldShowRequestPermissionRationale(
                android.Manifest.permission.ACCESS_COARSE_LOCATION);
    }
    private void requestLocationPermission422(){
        // flag locPermAsked422 dipasang di hasil permintaan:
        // memasangnya sebelum dialog membuat permintaan yang
        // terputus terbaca "ditolak permanen" selamanya.
        requestPermissions(new String[]{
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION},805);
    }
    private final Runnable applyDimLater=new Runnable(){
        public void run(){
            if(pendingDim<0)return;
            int v=pendingDim; pendingDim=-1;
            Weather.setDimPercent(MainActivity.this,v);
            invalidatePreview();
        } };
    private double previewHour=-1; private SeekBar timeSlider; private boolean sliderFromUser=true;
    // ===== v2.0 simulasi pratinjau: negara, cuaca, fase bulan, gerak =====
    private String simCountry=null; private int simWeather=-999; private int simCloud=-999;
    private String simWeatherValue=""; // v3.9.3
    private boolean simAfterRain=false; // v3.4.8
    private boolean simHwangsa=false; // v4.0.0 chip Hwangsa
    private TextView simBadge; private Boolean simBadgeState;
    private double simTemp=0; private double simMoon=-1; private boolean simPlaying=false;
    private int simPlane=0; private String simSeason=null;
    private double simWind=-1; // v4.0.25 simulasi angin km/jam
    private int simMonth=0; // v3.9.4 slider bulan daun 1-12
    private SeekBar monthSlider; private TextView monthLabel;
    // v4.0.1 putar perpindahan musim 1 tahun (60 detik):
    // tanggal pecahan maju kontinu, pratinjau saja.
    private boolean simYearPlaying=false;
    private double simYearDoy=-1; private long lastYearMs=0;
    private int lastYearDayShown=-1; private TextView yearPlayButton;
    // v4.0.6 putar ramalan cuaca asli 24 jam (60 detik)
    private boolean simForecastPlaying=false;
    private double simForecastHour=-1; private long lastForecastMs=0;
    private double forecastStartHour=0;
    private TextView forecastPlayButton;
    private int savedSimWeather406=-999, savedSimCloud406=-999;
    private double savedSimTemp406=0;
    private String savedSimWeatherValue406="";
    private String simHoliday=null; // v3.8.3 simulasi hari libur Korea
    private String simEventOverride=null; // v4.0.21 Auto/Off/Major/Minor
    // v4.0.4 gerhana + bulan istimewa simulasi
    private boolean simEclipse=false;
    private String simMoonKind=null;
    private boolean simMilkyWay=false; // v4.0.25 Bima Sakti
    private String lockCountry=null; private TextView guide;
    private TextView playButton; private TextView simStatus; private final List<TextView> simChips=new ArrayList<>();
    private void sanitizeFlavor454(){
        if(AppFlavor.korea()){
            if("OTHER".equals(simCountry))simCountry=null;
            if(simHoliday!=null&&simHoliday.startsWith("ID:"))
                simHoliday=null;
            if("rainy".equals(simSeason))simSeason="winter";
            if("dry".equals(simSeason))simSeason="summer";
        }else if(AppFlavor.mercusuar()){
            if("KR".equals(simCountry))simCountry=null;
            if(simHoliday!=null&&!simHoliday.startsWith("ID:"))
                simHoliday=null;
            simHwangsa=false;
            if(simSeason!=null)simSeason=
                LiveLogic.normalizeSeasonForScene440(
                    "OTHER",simSeason);
        }
    }
    private boolean simActive(){return simCountry!=null||simWeather!=-999||simMoon>=0||simPlane!=0||simHoliday!=null||simEventOverride!=null||simSeason!=null||simMonth>0||previewHour>=0||simPlaying||simYearPlaying||simYearDoy>0||simEclipse||simMoonKind!=null||simMilkyWay||simForecastPlaying||simForecastHour>=0||simWind>=0;} // v4.0.6 putar ramalan
    // v4.0.18 snapshot keadaan sebelum konteks paksa: chip yang
    // memaksa negara/musim/jam/cuaca menyimpan keadaan lama,
    // pilihan "Asli" memulihkannya utuh (bukan sisa konteks).
    private LiveLogic.SimState savedBeforeWeather=null;
    private LiveLogic.SimState savedBeforeMoonKind=null;
    private LiveLogic.SimState savedBeforeHoliday=null;
    private LiveLogic.SimState savedBeforeMilkyWay=null;
    private LiveLogic.SimState captureSimState(){
        LiveLogic.SimState s=new LiveLogic.SimState();
        s.country=simCountry; s.weather=simWeather;
        s.cloud=simCloud;
        s.weatherValue=simWeatherValue; s.afterRain=simAfterRain;
        s.hwangsa=simHwangsa; s.temp=simTemp; s.moon=simMoon;
        s.plane=simPlane; s.season=simSeason; s.month=simMonth;
        s.holiday=simHoliday; s.eclipse=simEclipse;
        s.eventOverride=simEventOverride;
        s.moonKind=simMoonKind; s.previewHour=previewHour;
        s.yearDoy=simYearDoy; s.wind=simWind;
        s.milkyWay=simMilkyWay;
        return s;
    }
    private void restoreSimState(LiveLogic.SimState s){
        if(s==null)return;
        simCountry="KR".equals(s.country)
            ||"OTHER".equals(s.country)?s.country:null;
        simWeather=s.weather; simCloud=s.cloud;
        simWeatherValue=s.weatherValue==null?"":s.weatherValue;
        simAfterRain=s.afterRain; simHwangsa=s.hwangsa;
        simTemp=s.temp; simMoon=s.moon; simPlane=s.plane;
        simSeason=s.season; simMonth=s.month;
        simHoliday=s.holiday!=null
            &&(!s.holiday.contains(":")
                ||s.holiday.startsWith("ID:"))
            ?s.holiday:null;
        simEclipse=s.eclipse;
        simEventOverride=s.eventOverride;
        simMoonKind=s.moonKind; previewHour=s.previewHour;
        simYearDoy=s.yearDoy; simWind=s.wind;
        simMilkyWay=s.milkyWay;
        sanitizeFlavor454();
        if(simYearDoy>0)syncYearPlayUi(); else syncSimSliders();
    }
    private void syncSimSliders(){
        if(timeSlider!=null){
            sliderFromUser=false;
            timeSlider.setProgress(previewHour>=0
                ?(int)Math.round(previewHour*60):0);
            sliderFromUser=true;
        }
        if(monthSlider!=null)monthSlider.setProgress(simMonth);
        if(monthLabel!=null)monthLabel.setText(simMonth==0
            ?"Bulan daun: asli (kalender scene)"
            :"Bulan daun: "+MONTH_LEAF[simMonth-1]);
    }
    private final Handler handler=new Handler(Looper.getMainLooper());
    // v3.6.0 audit: callback Choreographer yang sudah antre dulu
    // tetap mem-post tick sesudah onPause (loop pratinjau jalan
    // terus di latar + rantai ganda tiap onResume). Flag running
    // + satu FrameCallback yang bisa dilepas menutupnya.
    private boolean tickRunning=false;
    private Choreographer choreographer; // di-cache, bukan per frame
    private Choreographer choreographer(){
        if(choreographer==null)choreographer=Choreographer.getInstance();
        return choreographer;
    }
    // v3.7.5 latar joss: tick langsung di doFrame (tanpa Handler.post
    // per frame), panel info diperbarui maks 1x/detik (dulu 3x/detik
    // membangun ulang seluruh panel status), cek refresh maks
    // 1x/30 dtk (TTL/single-flight tetap menjaga jaringan), dan
    // loop berhenti total di onPause/onStop/onDestroy.
    private final Choreographer.FrameCallback tickFrame=new Choreographer.FrameCallback(){
        public void doFrame(long t){
            if(!tickRunning)return;
            // exception panel/simulasi tidak boleh membunuh
            // aplikasi maupun rantai frame pratinjau
            try{ tickFrameBody(t); }
            catch(Throwable ignored){}
            finally{
                if(tickRunning)choreographer().postFrameCallback(tickFrame);
            }
        }
        private void tickFrameBody(long t){
            long nowMs=System.currentTimeMillis();
            // v3.8.7 jari menggeser slider: gerak putar jeda, thumb
            // tidak dilawan setProgress (lastPlayMs tetap diperbarui
            // di bawah, jadi lanjut tanpa loncat).
            if(simPlaying&&!userInteracting&&!userScrolling){ // v4.0.54 scroll: jeda putar
                if(previewHour<0){
                    Calendar c0=Calendar.getInstance();
                    previewHour=c0.get(Calendar.HOUR_OF_DAY)
                        +c0.get(Calendar.MINUTE)/60.0;
                }
                // v3.8.1 delta waktu asli (dulu +0,02 jam per frame:
                // di layar 120 Hz sehari lewat 10 detik, bukan 60)
                double dtH=lastPlayMs>0
                    ?Math.max(0,Math.min(250,nowMs-lastPlayMs))/1000.0*0.4:0;
                previewHour=(previewHour+dtH)%24.0;
                int minute=(int)(previewHour*60);
                if(timeSlider!=null&&minute!=lastPlayMinute){
                    lastPlayMinute=minute;
                    timeSlider.setProgress(minute);
                }
            }
            // v4.0.1 putar perpindahan musim: 1 tahun = 60
            // detik, delta waktu asli (jari menggeser slider =
            // jeda sesaat, lanjut tanpa loncat seperti gerak
            // matahari). Label/slider/chip disinkronkan saat
            // hari berganti saja, bukan tiap frame.
            if(simYearPlaying&&!userInteracting&&!userScrolling){
                double dtSec=lastYearMs>0
                    ?Math.max(0,Math.min(250,nowMs-lastYearMs))/1000.0:0;
                simYearDoy=LiveLogic.advanceYearDoy(simYearDoy,dtSec);
                if((int)simYearDoy!=lastYearDayShown)
                    syncYearPlayUi();
            }
            // v4.0.6 putar ramalan 24 jam = 60 detik (0,4 jam
            // ramalan per detik, sama putar gerak 1 hari)
            if(simForecastPlaying&&!userInteracting&&!userScrolling){
                double dtH=lastForecastMs>0
                    ?Math.max(0,Math.min(250,nowMs-lastForecastMs))/1000.0*0.4:0;
                simForecastHour=(simForecastHour+dtH)%24.0;
                // v4.0.25 maks ~30x/detik selaras pacing
                // pratinjau (dulu tiap vsync parse CSV +
                // layout tombol di main thread = judder)
                if(nowMs-lastForecastApplyMs425>=33){
                    lastForecastApplyMs425=nowMs;
                    applyForecastFrame406();
                }
            }
            lastForecastMs=nowMs;
            lastYearMs=nowMs;
            lastPlayMs=nowMs;
            // v3.8.1 pratinjau maks 30 fps berbasis jam dan berhenti
            // saat scroll / jari menggeser slider / lewat layar.
            // Dulu render scene penuh tiap vsync (120x/detik di HP
            // Wahyu) menjenuhkan main thread: memilih chip dan
            // menggeser peneduh terasa ngelag walau RAM 16 GB.
            // v3.8.7 cek jatuh tempo DULU (dari frameTimeNanos,
            // bukan wall-clock yang berayun), baru cek visibilitas
            // yang menelusuri parent: dulu 120x/detik di layar
            // 120 Hz walau pratinjau di luar layar/sedang scroll.
            if(t-lastPreviewCheckNs>=33_000_000L){
                // v4.0.53 accumulator: fase tidak bergeser
                // permanen sesudah jank (144 Hz tetap ~30 rata)
                lastPreviewCheckNs=lastPreviewCheckNs==0
                    ||t-lastPreviewCheckNs>100_000_000L
                    ?t:lastPreviewCheckNs+33_333_333L;
                if(LiveLogic.shouldDrawPreview(previewVisible(),
                        userScrolling,userInteracting))
                    invalidatePreview();
            }
            if(LiveLogic.frameDue(lastInfoMs,nowMs,1000)){
                lastInfoMs=nowMs;
                // v4.0.47 pratinjau ikut tahu penghemat
                // baterai (dulu saver selalu 0 di panel:
                // tier kualitas tidak turun, decode+draw
                // penuh di main thread saat CPU di-throttle
                // = freeze/flicker di screenshot Wahyu)
                try{
                    PowerManager pm447=(PowerManager)
                        getSystemService(POWER_SERVICE);
                    int th453=pm447!=null
                        &&android.os.Build.VERSION.SDK_INT>=29
                        ?pm447.getCurrentThermalStatus():-1;
                    if(preview!=null)preview.renderer
                        .setDeviceContext(
                            LiveLogic.effectiveSaver453(0f,th453,
                                pm447!=null
                                    &&pm447.isPowerSaveMode()));
                }catch(Throwable ignored){}
                if(userScrolling||userInteracting)
                    infoDirtyWhileScrolling=true;
                else updateInfo();
            }
            if(LiveLogic.frameDue(lastRefreshCheckMs,nowMs,30000)){
                lastRefreshCheckMs=nowMs;
                Weather.refreshAsync(MainActivity.this,
                    ()->runOnUiThread(()->{ if(activityAlive()&&tickRunning){
                        if(userScrolling||userInteracting)
                            infoDirtyWhileScrolling=true;
                        else updateInfo();
                        if(!userScrolling)invalidatePreview();
                    } }));
            }
        } }; // v3.0.7 pratinjau vsync, v3.8.1 maks 30 fps
    private final class PreviewView extends View {
        private int drawFailStreak=0;
        private final SceneRenderer renderer=new SceneRenderer(MainActivity.this);
        private final List<SceneRenderer.Ripple> ripples=new ArrayList<>();
        PreviewView(Context c){super(c);}
        @Override protected void onMeasure(int wSpec,int hSpec){
            int w=MeasureSpec.getSize(wSpec);
            // rasio layar HP asli agar lingkaran ambience tidak jadi raksasa
            setMeasuredDimension(w,(int)(w*2.05f));
        }
        @Override protected void onDraw(Canvas c){
            // v4.0.22 anti-crash SELURUH onDraw: dulu hanya
            // renderer.draw yang di dalam try, padahal
            // setter simulasi/Weather.* sebelum itu juga bisa
            // melempar dan membuat aplikasi mental saat
            // dibuka. Sekarang frame gagal apa pun ditutup
            // warna langit, aplikasi tetap bisa dibuka.
            try{
                long now=System.currentTimeMillis();
                ripples.removeIf(r->now-r.at>950);
                sanitizeFlavor454();
                renderer.setSimulation(simCountry,simWeather==-999?-999:simCloud,simMoon,simPlane,simSeason);
                renderer.setSimHwangsa(simHwangsa);
                renderer.setSimAfterRain(simAfterRain);
                renderer.setSimHoliday(simHoliday);
                renderer.setSimEventOverride(simEventOverride);
                renderer.setSimMonth(simMonth);
                renderer.setSimDoy(simYearDoy); // v4.0.1 putar tahun
                renderer.setSimWeatherCode(simWeather);
                renderer.setSimEclipse(simEclipse); // v4.0.4
                renderer.setSimMoonKind(simMoonKind);
                renderer.setSimWind(simWind); // v4.0.25
                renderer.setSimMilkyWay(simMilkyWay);
                int code=simWeather!=-999?simWeather:Weather.code(MainActivity.this);
                // v3.9.3 suhu simulasi chip dipakai (dulu simTemp
                // diparse tapi dibuang, label tetap suhu asli)
                double temp=simWeather!=-999?simTemp
                    :Weather.temp(MainActivity.this);
                String place=simCountry!=null?Weather.landscapeLabel(simCountry)
                    :Weather.place(MainActivity.this);
                String mode=simActive()?"auto":Weather.mode(MainActivity.this);
                renderer.draw(c,getWidth(),getHeight(),now,code,temp,place,0.5f,ripples,true,mode,previewHour);
                drawFailStreak=0;
            }catch(Throwable t){
                // v4.0.47 tidak ditutup gelap: sapuan biru
                // gelap satu frame = flicker+dim
                drawFailStreak++;
            }
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN){
                // v4.0.23 efek sentuh dibuang; ketuk ganda
                // reset waktu asli di bawah tetap.
                long t=System.currentTimeMillis();
                if(t-lastTap<350){ previewHour=-1;
                    stopPlays425(true,true,true);
                    if(playButton!=null)playButton.setText(
                        "\u25b6 Putar gerak matahari \u00b7 bulan \u00b7 bintang");
                    if(timeSlider!=null){
                    Calendar cc=Calendar.getInstance();
                    timeSlider.setProgress(cc.get(Calendar.HOUR_OF_DAY)*60+cc.get(Calendar.MINUTE)); }
                    updateInfo(); toast("Waktu asli"); }
                lastTap=t;
            }
            // v2.7.3: tanpa riak lingkaran sentuh di pratinjau
            return super.onTouchEvent(e);
        }
    }
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        DataProviders.purgeRemovedKeyProviders449(this);
        LiveEngine.restoreSettingsIfNeeded(this); // v3.5.4 pengaturan tersimpan
        LinearLayout col=new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        // v4.0.29 desain ulang panel: latar gradasi atmosfer
        // dalam, hero nama baru, kartu kaca, chip/tombol satu
        // bahasa desain dengan widget + ikon.
        col.setBackground(glassBg(new int[]{0xFF04101F,0xFF082238,0xFF03101F},0));
        // v3.9.7 ruang bawah untuk bar navigasi melayang
        col.setPadding(dp(20),dp(30),dp(20),dp(100));
        TextView eyebrow=text("L I V I N G   G E O G R A P H I C",11,true);
        eyebrow.setTextColor(0xFF5AC8F0); col.addView(eyebrow);
        TextView title=text("Living Geographic\nAmbience",34,true);
        title.setLineSpacing(0,1.02f);
        title.setPadding(0,dp(4),0,0); col.addView(title);
        TextView sub=text("Denyut geografis Seoul dan pesisir "
            +"Mercusuar \u2014 cahaya, cuaca, musim, astronomi, dan hari "
            +"besar yang hidup apa adanya.",14,false);
        sub.setTextColor(0xFFB9D9EA);
        sub.setPadding(0,dp(8),0,dp(12)); col.addView(sub);
        TextView verPill=text(AppFlavor.korea()
            ?"v4.0.56  \u00b7  Korea"
            :AppFlavor.mercusuar()
            ?"v4.0.56  \u00b7  Mercusuar"
            :"v4.0.56  \u00b7  Korea \u00b7 Mercusuar",12,true);
        verPill.setTextColor(0xFFFFC978); verPill.setGravity(Gravity.CENTER);
        verPill.setPadding(dp(12),dp(6),dp(12),dp(6));
        verPill.setBackground(glassBg(new int[]{0x334A2E0A,0x220A2438},16));
        LinearLayout.LayoutParams pillLp=new LinearLayout.LayoutParams(-2,-2);
        pillLp.setMargins(0,0,0,dp(16)); verPill.setLayoutParams(pillLp);
        col.addView(verPill);
        TextView credits=text("Aset lisensi terbuka CC0/MIT (FreeSVG/OpenClipart, "
            +"Wikimedia Commons, Microsoft Fluent Emoji); Namsan gambar sendiri. "
            +"Detail: assets/sprites/LICENSES.txt.",12,false);
        credits.setTextColor(0xFF9FC6DE);
        preview=new PreviewView(this);
        preview.renderer.prewarmBitmaps(); // v3.9.0 decode latar
        // v3.7.6 hardware layer: hasil render pratinjau di-cache GPU
        // sebagai tekstur, scroll tinggal menggeser tekstur itu
        // (bukan menggambar ulang scene tiap frame fling).
        // v4.0.54 tanpa hardware layer: layer offscreen
        // sebesar pratinjau di dalam ScrollView memaksa
        // blit bitmap raksasa tiap scroll (flicker/freeze
        // menu); canvas jendela sudah hardware-accelerated
        preview.setLayerType(View.LAYER_TYPE_NONE,null);
        // bingkai pratinjau membulat bertepi cahaya tipis
        preview.setClipToOutline(true);
        preview.setOutlineProvider(new ViewOutlineProvider(){
            public void getOutline(View v,Outline o){
                o.setRoundRect(0,0,v.getWidth(),v.getHeight(),dp(26)); } });
        LinearLayout previewFrame=new LinearLayout(this);
        previewFrame.setOrientation(LinearLayout.VERTICAL);
        previewFrame.setPadding(dp(5),dp(5),dp(5),dp(5));
        previewFrame.setBackground(glassBg(
            new int[]{0xFF123A56,0xFF0A2438},30));
        previewFrame.setElevation(dp(6));
        previewFrame.addView(preview,new LinearLayout.LayoutParams(-1,-2));
        col.addView(previewFrame,new LinearLayout.LayoutParams(-1,-2));
        LinearLayout summaryCard=card(col,"Sekarang",null);
        phaseInfo=text("",15,true); phaseInfo.setTextColor(0xFF8FE3FF);
        phaseInfo.setPadding(0,0,0,dp(6)); summaryCard.addView(phaseInfo);
        info=text("",14,false); info.setPadding(0,0,0,dp(10)); summaryCard.addView(info);
        sliderLabel=text("Waktu pratinjau \u2014 geser untuk jam lain \u00b7 ketuk dua kali gambar untuk waktu asli",13,false);
        sliderLabel.setTextColor(0xFF9FC6DE);
        summaryCard.addView(sliderLabel);
        timeSlider=new SeekBar(this); timeSlider.setMax(1439);
        { Calendar cc0=Calendar.getInstance(); // v3.9.3 thumb jujur
          timeSlider.setProgress(cc0.get(Calendar.HOUR_OF_DAY)*60
              +cc0.get(Calendar.MINUTE)); }
        timeSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar sb,int prog,boolean fromUser){
                if(!fromUser)return;
                stopPlays425(true,false,true); // scrub menang
                previewHour=prog/60.0;
                // v3.8.7 selama jari menggeser, pratinjau maks
                // 20 fps dan panel TIDAK diperbarui di tengah drag
                // (dulu 30 fps render penuh + updateInfo menembak
                // bila jari berhenti >150 ms = hitch); frame +
                // panel final saat jari lepas tetap sama.
                long nowMs=System.currentTimeMillis();
                if(LiveLogic.frameDue(lastPreviewDrawMs,nowMs,50)){
                    lastPreviewDrawMs=nowMs; invalidatePreview();
                }
            }
            public void onStartTrackingTouch(SeekBar sb){
                userInteracting=true; }
            public void onStopTrackingTouch(SeekBar sb){
                userInteracting=false; lastPreviewDrawMs=0;
                invalidatePreview(); scheduleUpdateInfo(0);
            }
        });
        tintSlider(timeSlider); summaryCard.addView(timeSlider);
        LinearLayout skyCard=card(col,"Langit & koordinat",null);
        geoInfo=text("",14,false); skyCard.addView(geoInfo);
        LinearLayout liveCard=card(col,"Data live",
            "Diperbarui berkala \u00b7 hanya di aplikasi, wallpaper tetap bersih");
        livePanel=text("",14,false); liveCard.addView(livePanel);
        // ===== panel simulasi: kartu berkelompok + ringkasan aktif =====
        LinearLayout simCard=card(col,"Panel simulasi \u00b7 pratinjau saja",null);
        simCardView=simCard;
        // v4.0.0 F.3 badge status selalu jelas di atas panel
        simBadge=text("",14,true);
        simBadge.setGravity(android.view.Gravity.CENTER);
        simBadge.setPadding(dp(10),dp(6),dp(10),dp(6));
        simCard.addView(simBadge);
        simStatus=text("",13,false);
        simStatus.setTextColor(0xFF8FE3FF);
        simStatus.setPadding(0,0,0,dp(8)); simCard.addView(simStatus);
        TextView simNote=text("Hanya pratinjau di aplikasi; wallpaper tetap "
            +"mengikuti lokasi, cuaca, dan bulan aslimu.",13,false);
        simNote.setTextColor(0xFF9FC6DE);
        simNote.setPadding(0,0,0,dp(8)); simCard.addView(simNote);
        simCard.addView(section("\u2460 Lanskap & cuaca"));
        simCard.addView(text("Negara / lanskap",14,true));
        simCard.addView(chipRow(AppFlavor.korea()
            ?new String[][]{{"Asli",""},{"Korea","KR"}}
            :AppFlavor.mercusuar()
            ?new String[][]{{"Asli",""},{"Mercusuar","OTHER"}}
            :new String[][]{{"Asli",""},{"Korea","KR"},
                {"Mercusuar","OTHER"}},"country"));
        simCard.addView(text("Cuaca",14,true));
        simCard.addView(chipRow(new String[][]{
            {"Asli",""},{"Cerah","0:5:24"},{"Berawan","2:45:18"},
            {"Mendung","3:92:14"},{"Embun pagi","2:40:18:1"},
            {"Gerimis","51:85:10"},{"Hujan","61:95:12"},
            {"Salju","71:88:-1"},{"Kabut","45:90:6"},{"Badai","95:98:16"},
            {"Hwangsa","1:35:22:0:1"}},"weather"));
        // v4.0.25 simulasi angin: tenang/sepoi/badai,
        // ranting+bendera+lampion+awan+riyak sepakat
        simCard.addView(text("Angin",14,true));
        simCard.addView(chipRow(new String[][]{
            {"Asli",""},{"Tenang","2"},{"Sepoi","14"},
            {"Kencang","30"},{"Badai","48"}},"wind"));
        simCard.addView(text("Bulan",14,true));
        simCard.addView(chipRow(new String[][]{
            {"Asli",""},{"Baru","0"},{"Sabit awal","0.12"},{"Kuartal","0.25"},
            {"Cembung","0.38"},{"Purnama terang","0.5"},{"Sabit akhir","0.88"}},"moon"));
        // v4.0.4 bulan istimewa + gerhana: langsung terlihat
        // di pratinjau (purnama malam), wallpaper asli gerhana
        // hanya tanggal aslinya (3 Mar 2026, 31 Des 2028)
        simCard.addView(text("Bulan istimewa",14,true));
        simCard.addView(chipRow(new String[][]{
            {"Asli",""},{"Blood Moon","blood"},
            {"Strawberry Moon","strawberry"},
            {"Blue Moon","blue"},{"Red Moon","red"}},"moonkind"));
        simCard.addView(text("Gerhana bulan",14,true));
        simCard.addView(chipRow(new String[][]{
            {"Asli",""},{"Gerhana bulan","eclipse"}},"eclipse"));
        // v4.0.25 simulasi Bima Sakti: musim panas, malam
        // cerah, tanpa bulan, angin tenang (preset otomatis)
        simCard.addView(text("Bima Sakti",14,true));
        simCard.addView(chipRow(new String[][]{
            {"Asli",""},{"Bima Sakti","milkyway"}},"milkyway"));
        simCard.addView(text("Musim",14,true));
        simCard.addView(chipRow(AppFlavor.korea()
            ?new String[][]{{"Asli",""},{"Semi","spring"},
                {"Panas","summer"},{"Gugur","autumn"},
                {"Dingin","winter"}}
            :AppFlavor.mercusuar()
            ?new String[][]{{"Asli",""},{"Hujan","rainy"},
                {"Kemarau","dry"}}
            :new String[][]{{"Asli",""},{"Semi","spring"},
                {"Panas","summer"},{"Gugur","autumn"},
                {"Dingin","winter"},{"Hujan","rainy"},
                {"Kemarau","dry"}},"season"));
        // v3.9.4 slider bulan: daun interaktif per bulan
        // (kuncup->mekar->kelopak gugur->daun muda->hijau pekat
        // puncak panas->warna gugur->berguguran->gundul)
        // v3.9.5 simulasi vegetasi 12 bulan eksplisit: chip
        // Jan-Des (permintaan Wahyu) + slider di bawahnya,
        // keduanya tersinkron lewat setSimMonth.
        simCard.addView(section("\u2461 Musim & bulan"));
        simCard.addView(text("Simulasi vegetasi 12 bulan",14,true));
        simCard.addView(chipRow(new String[][]{
            {"Asli","0"},{"Jan","1"},{"Feb","2"},{"Mar","3"},
            {"Apr","4"},{"Mei","5"},{"Jun","6"},{"Jul","7"},
            {"Agu","8"},{"Sep","9"},{"Okt","10"},{"Nov","11"},
            {"Des","12"}},"vegmonth"));
        monthLabel=text("Bulan daun: asli (kalender scene)",14,true);
        simCard.addView(monthLabel);
        monthSlider=new SeekBar(this); monthSlider.setMax(12);
        monthSlider.setProgress(0);
        monthSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar sb,int prog,boolean fromUser){
                if(!fromUser)return;
                stopYearPlay(true); // v4.0.1 pilihan manual menang
                setSimMonth(prog,true);
            }
            public void onStartTrackingTouch(SeekBar sb){ userInteracting=true; }
            public void onStopTrackingTouch(SeekBar sb){
                userInteracting=false; invalidatePreview(); }
        });
        tintSlider(monthSlider); simCard.addView(monthSlider);
        // v4.0.1 permintaan Wahyu: perpindahan musim langsung
        // diputar seperti simulasi 1 hari -- gugur -> dingin
        // gundul -> kuncup -> mekar semi -> daun muda tumbuh
        // -> rimbun panas -> menguning -> puncak gugur lagi,
        // 1 tahun = 60 detik, berputar sampai dijeda.
        yearPlayButton=button(
            "\u25b6 Putar perpindahan musim 1 tahun (60 detik)",v->{
            simYearPlaying=!simYearPlaying;
            if(simYearPlaying){
                stopPlays425(true,false,true);
                if(simYearDoy<1)simYearDoy=simMonth>0
                    ?LiveLogic.monthMidDoy(simMonth)
                    :LiveLogic.YEAR_PLAY_START_DOY;
                lastYearMs=0; lastYearDayShown=-1;
                syncYearPlayUi();
                toast("Perpindahan musim diputar \u00b7 1 tahun = 60 detik");
            }else{
                yearPlayButton.setText("\u25b6 Lanjut perpindahan musim \u00b7 "
                    +yearDateLabel(simYearDoy)
                    +" (1 tahun = 60 detik)");
                toast("Perpindahan musim dijeda \u00b7 "
                    +yearDateLabel(simYearDoy));
            }
            invalidatePreview(); scheduleUpdateInfo(0);
        });
        simCard.addView(yearPlayButton);
        simCard.addView(section(AppFlavor.korea()
            ?"\u2462 Hari besar Korea"
            :AppFlavor.mercusuar()
            ?"\u2462 Hari besar Indonesia"
            :"\u2462 Hari besar Korea & Indonesia"));
        // v4.0.25 memilih hari libur menyesuaikan scene,
        // musim, bulan daun, jam khas, angin, dan cuaca
        // otomatis; chip Asli memulihkan keadaan sebelumnya
        TextView holNote=text("Pilih hari libur: scene, musim, "
            +"jam khas, angin, dan cuaca menyesuaikan otomatis.",
            13,false);
        holNote.setTextColor(0xFF9FC6DE);
        holNote.setPadding(0,0,0,dp(8)); simCard.addView(holNote);
        if(!AppFlavor.mercusuar()){
        simCard.addView(text("Hari libur Korea (nasional + tradisional)",14,true));
        simCard.addView(chipRow(new String[][]{
            {"Asli",""},{"Malam Tahun Baru","Malam Tahun Baru"},
            {"Tahun Baru","Tahun Baru"},{"Seollal","Seollal"},
            {"Samiljeol","Samiljeol"},{"Hari Anak","Hari Anak"},
            {"Hari Buddha","Buddha"},{"Hyeonchungil","Hyeonchungil"},
            {"Gwangbokjeol","Gwangbokjeol"},{"Chuseok","Chuseok"},
            {"Gaecheonjeol","Gaecheonjeol"},{"Hangeulnal","Hangeul"},
            {"Natal","Natal"},{"Ipchun","Ipchun"},
            {"Daeboreum","Daeboreum"},{"Samjinnal","Samjinnal"},
            {"Hansik","Hansik"},{"Dano","Dano"},{"Yudu","Yudu"},
            {"Chilseok","Chilseok"},{"Baekjung","Baekjung"},
            {"Jungyangjeol","Jungyangjeol"},{"Dongji","Dongji"}},"holiday"));
        }
        if(!AppFlavor.korea()){
        simCard.addView(text("Hari besar Indonesia (Mercusuar)",14,true));
        simCard.addView(chipRow(new String[][]{
            {"Asli",""},{"Malam Tahun Baru","ID:MALAM_TAHUN_BARU"},
            {"Tahun Baru","ID:TAHUN_BARU"},{"Imlek","ID:IMLEK"},
            {"Isra Miraj","ID:ISRA_MIRAJ"},{"Nyepi","ID:NYEPI"},
            {"Wafat Yesus","ID:WAFAT_YESUS"},
            {"Ramadan","ID:RAMADAN"},{"Takbiran","ID:TAKBIRAN"},
            {"Idul Fitri","ID:IDUL_FITRI"},
            {"Kartini","ID:KARTINI"},{"Buruh","ID:BURUH"},
            {"Waisak","ID:WAISAK"},
            {"Kenaikan Yesus","ID:KENAIKAN_YESUS"},
            {"Pancasila","ID:PANCASILA"},
            {"Idul Adha","ID:IDUL_ADHA"},
            {"Tahun Baru Islam","ID:TAHUN_BARU_ISLAM"},
            {"Kemerdekaan","ID:KEMERDEKAAN"},
            {"Maulid","ID:MAULID"},
            {"Sumpah Pemuda","ID:SUMPAH_PEMUDA"},
            {"Pahlawan","ID:PAHLAWAN"},{"Natal","ID:NATAL"}},
            "holidayID"));
        }
        simCard.addView(text("Override event per scene (uji)",14,true));
        simCard.addView(chipRow(new String[][]{
            {"Auto",""},{"Off (hari biasa)","OFF"},
            {"Major","MAJOR"},{"Minor","MINOR"}},"eventoverride"));
        simCard.addView(section("\u2463 Langit, gerak & reset"));
        simCard.addView(text("Pesawat melintas (radar asli OpenSky)",14,true));
        simCard.addView(chipRow(new String[][]{
            {"Radar asli","0"},{"Simulasi melintas","1"},{"Tidak ada","2"},{"Starlink & heli","3"}},"plane"));
        simCard.addView(text("Waktu & gerak asli",14,true));
        simCard.addView(chipRow(new String[][]{
            {"Fajar","6"},{"Pagi","9"},{"Siang","12"},{"Sore","16"},
            {"Senja","17.5"},{"Malam","21"},{"Tengah malam","0"}},"hour"));
        playButton=button("\u25b6 Putar gerak matahari \u00b7 bulan \u00b7 bintang",v->{
            simPlaying=!simPlaying;
            if(simPlaying)stopPlays425(false,true,true);
            playButton.setText(simPlaying
                ?"\u23f8 Jeda gerak (1 hari = 60 detik)"
                :"\u25b6 Putar gerak matahari \u00b7 bulan \u00b7 bintang");
            if(simPlaying&&previewHour<0){
                Calendar c0=Calendar.getInstance();
                previewHour=c0.get(Calendar.HOUR_OF_DAY)+c0.get(Calendar.MINUTE)/60.0;
            }
            lastPlayMs=0; lastPlayMinute=-1;
            invalidatePreview(); scheduleUpdateInfo(0);
        });
        simCard.addView(playButton);
        // v4.0.6 putar ramalan cuaca asli 24 jam (60 detik)
        // dari hourly Open-Meteo tersimpan; belum ada data =
        // ambil dulu, bukan ramalan karangan
        forecastPlayButton=button(
            "\u25b6 Putar ramalan cuaca asli 24 jam (60 detik)",v->{
            if(simForecastPlaying){
                simForecastPlaying=false;
                forecastPlayButton.setText(
                    "\u25b6 Lanjut ramalan \u00b7 +"
                    +String.format(Locale.ROOT,"%.0f",simForecastHour)
                    +" jam (24 jam = 60 detik)");
                toast("Ramalan dijeda");
            }else{
                if(!LiveLogic.forecastUsable(
                        Weather.forecastCsv406(MainActivity.this))){
                    // v4.0.8 jalur cepat bypass throttle cuaca;
                    // data datang = langsung diputar sendiri
                    forecastPlayButton.setEnabled(false);
                    forecastPlayButton.setText(
                        "Mengambil ramalan\u2026");
                    final int gen425=++forecastGen425;
                    Weather.ensureForecast408(MainActivity.this,
                        ()->runOnUiThread(()->{ if(!activityAlive()
                                ||gen425!=forecastGen425)return;
                            forecastPlayButton.setEnabled(true);
                            if(LiveLogic.forecastUsable(
                                    Weather.forecastCsv406(
                                        MainActivity.this))){
                                startForecastPlay408();
                            }else{
                                forecastPlayButton.setText(
                                    "\u25b6 Putar ramalan cuaca asli "
                                    +"24 jam (60 detik)");
                                toast("Ramalan gagal diambil \u00b7 "
                                    +"periksa internet, ketuk lagi");
                            }
                            invalidatePreview(); scheduleUpdateInfo(0);
                        }));
                    return;
                }
                startForecastPlay408();
                return;
            }
            invalidatePreview(); scheduleUpdateInfo(0);
        });
        simCard.addView(forecastPlayButton);
        simCard.addView(button("Reset simulasi & waktu asli",v->{
            simCountry=null; simWeather=-999; simCloud=-999; simMoon=-1; simPlane=0; simSeason=null; simAfterRain=false; simHwangsa=false; simHoliday=null; simEventOverride=null; simWeatherValue=""; simMonth=0;
            simEclipse=false; simMoonKind=null; simWind=-1; // v4.0.4+v4.0.25
            simMilkyWay=false; savedBeforeMilkyWay=null;
            savedBeforeWeather=null; savedBeforeMoonKind=null;
            savedBeforeHoliday=null; // v4.0.18
            stopForecastPlay406(false); // v4.0.6 reset ramalan
            stopYearPlay(true); // v4.0.1 reset putar tahun juga
            // v4.0.0 F.3 reset: smoother seketika ke data asli
            if(preview!=null)preview.renderer.snapWeatherSmoother();
            if(monthSlider!=null)monthSlider.setProgress(0);
            if(monthLabel!=null)monthLabel.setText("Bulan daun: asli (kalender scene)");
            simPlaying=false; previewHour=-1;
            if(timeSlider!=null){ Calendar cc=Calendar.getInstance();
                timeSlider.setProgress(cc.get(Calendar.HOUR_OF_DAY)*60+cc.get(Calendar.MINUTE)); }
            if(playButton!=null)playButton.setText("\u25b6 Putar gerak matahari \u00b7 bulan \u00b7 bintang");
            refreshSimChips(); invalidatePreview(); scheduleUpdateInfo(0);
            toast("Simulasi direset — kembali asli");
        }));
        // ===== Kunci lanskap manual (spesifikasi v2.0 \u00a74) =====
        lockCountry=Weather.lockedLandscape(this);
        LinearLayout lockCard=card(col,"Kunci lanskap & peneduh",
            "Biasanya lanskap mengikuti GPS; kunci satu negara bila mau selalu itu");
        lockCard.addView(chipRow(AppFlavor.korea()
            ?new String[][]{{"Korea","KR"}}
            :AppFlavor.mercusuar()
            ?new String[][]{{"Mercusuar","OTHER"}}
            :new String[][]{{"GPS asli",""},{"Korea","KR"},
                {"Mercusuar","OTHER"}},"lock"));
        final TextView dimLabel=text("Peneduh keterbacaan ikon: "
            +Weather.dimPercent(this)+"%",14,true);
        dimLabel.setSingleLine(true);
        dimLabel.setPadding(0,dp(6),0,dp(4)); lockCard.addView(dimLabel);
        SeekBar dimSlider=new SeekBar(this); dimSlider.setMax(25);
        dimSlider.setProgress(Weather.dimPercent(this));
        dimSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            // v3.8.1: dulu tiap tick geseran = simpan prefs + tulis
            // file cadangan sinkron + render pratinjau penuh, itu
            // yang membuat geseran delay banget. Sekarang label
            // langsung berubah, simpan dikoalesi 250 ms / saat jari
            // lepas, pratinjau hanya bila terlihat.
            public void onProgressChanged(SeekBar sb,int prog,boolean fromUser){
                if(!fromUser)return;
                pendingDim=prog;
                setTextIfChanged(dimLabel,
                    "Peneduh keterbacaan ikon: "+prog+"%");
                handler.removeCallbacks(applyDimLater);
                handler.postDelayed(applyDimLater,250);
            }
            public void onStartTrackingTouch(SeekBar sb){
                userInteracting=true; }
            public void onStopTrackingTouch(SeekBar sb){
                userInteracting=false;
                handler.removeCallbacks(applyDimLater);
                applyDimLater.run();
            }
        });
        tintSlider(dimSlider); lockCard.addView(dimSlider);
        LinearLayout ambienceCard=card(col,"Ambience",null);
        String[][] modes={{"Hidup Otomatis — satu gambar, matahari & bulan berjalan","auto"},
            {"Water","element-water.webp"},{"Earth","element-earth.webp"},
            {"Air","element-air.webp"},{"Fire","element-fire.webp"},
            {"Water Senja","element-water-senja.webp"},
            {"Earth Pagi","element-earth-pagi.webp"},
            {"Air Senja","element-air-senja.webp"},
            {"Fire Malam","element-fire-malam.webp"},
            }; // v3.4.9 variasi ambience tambahan dibuang semua
        final List<TextView> modeButtons=new ArrayList<>();
        for(String[] md:modes){
            final String file=md[1], label=md[0];
            TextView mb=button((Weather.mode(this).equals(file)?"● ":"○ ")+label,v->{
                Weather.setMode(MainActivity.this,file); invalidatePreview();
                // v3.8.1 hanya tombol yang berubah yang di-setText
                // (layout ulang sehalaman per tombol = terasa lemot);
                // tanda ● sendiri sudah jadi umpan balik, tanpa toast
                for(int i=0;i<modes.length;i++)
                    setTextIfChanged(modeButtons.get(i),
                        (modes[i][1].equals(file)?"● ":"○ ")+modes[i][0]);
            });
            modeButtons.add(mb); ambienceCard.addView(mb);
        }
        LinearLayout installCard=card(col,"Pasang & perbarui",null);
        installCard.addView(button("Pasang jadi wallpaper hidup",v->{
            Intent i=new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
            i.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                new ComponentName(this,SailfishWallpaperService.class));
            try{ startActivity(i); }
            catch(Throwable t){
                try{ startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)); }
                catch(Throwable t2){ toast("Buka Pengaturan vivo → Wallpaper → Wallpaper hidup → Living Geographic Ambience"); }
            }
        }));
        installCard.addView(button("Daftar wallpaper hidup",v->{
            try{ startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)); }
            catch(Throwable t){ toast("Buka Pengaturan vivo → Wallpaper → Wallpaper hidup"); }
        }));
        installCard.addView(button("Perbarui lokasi & cuaca",v->{
            getSharedPreferences("sailfish_wallpaper",MODE_PRIVATE).edit().putLong("at",0).putLong("weatherTryAt",0).putLong("flightTryAt",0).apply();
            Weather.refreshAsync(this,()->runOnUiThread(()->{if(!activityAlive())return;updateInfo();invalidatePreview();
                toast("Cuaca & radar pesawat diperbarui");}));
            toast("Memuat lokasi & cuaca setempat…");
        }));
        installCard.addView(button("Aktifkan update latar",v->{
            LiveScheduler.schedule(this);
            try{
                PowerManager pm=(PowerManager)getSystemService(POWER_SERVICE);
                if(pm!=null&&!pm.isIgnoringBatteryOptimizations(getPackageName())){
                    startActivity(new Intent(
                        android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        android.net.Uri.parse("package:"+getPackageName())));
                    toast("Pilih Izinkan agar vivo tidak menghentikan update latar");
                    return;
                }
            }catch(Throwable ignored){}
            toast(LiveScheduler.isWallpaperActive(this)
                ?"Update latar belakang aktif"
                :"Pasang wallpaper/widget dulu agar update latar jalan");
        }));
        LinearLayout guideCard=card(col,guideTitleText(),
            "Lima langkah agar wallpaper tetap hidup di latar");
        guide=text(guideStatus(),13,false);
        guide.setPadding(0,0,0,dp(8)); guideCard.addView(guide);
        guideCard.addView(button("1 · Izinkan lokasi selalu",v->{
            if(!Weather.hasLocationPermission(this)){
                if(locationPermanentlyDenied()){
                    // dialog sistem tidak akan muncul lagi;
                    // arahkan jujur ke Pengaturan aplikasi
                    toast("Izin lokasi ditolak permanen \u2014 aktifkan di Pengaturan \u2192 Izin \u2192 Lokasi");
                    openAppSettings();
                }else{
                    requestLocationPermission422();
                    toast("Izinkan lokasi dulu, lalu ketuk lagi untuk \u201cselalu\u201d");
                }
            }else if(android.os.Build.VERSION.SDK_INT>=30
                    &&!Weather.hasBackgroundLocation(this)){
                // v4.0.22 Android 11+: izin lokasi latar TIDAK
                // bisa diminta lewat dialog aplikasi (request
                // langsung ditolak sistem); hanya bisa dipilih
                // pengguna di Pengaturan. Teks jujur, lalu buka
                // Pengaturan aplikasi.
                toast("Android 11+: pilih Lokasi \u2192 \u201cIzinkan sepanjang waktu\u201d di Pengaturan \u2192 Izin");
                openAppSettings();
            }else if(android.os.Build.VERSION.SDK_INT==29
                    &&!Weather.hasBackgroundLocation(this)){
                requestPermissions(new String[]{
                    android.Manifest.permission.ACCESS_BACKGROUND_LOCATION},806);
                toast("Pilih \u201cIzinkan sepanjang waktu\u201d agar pindah negara terdeteksi");
            }else toast("Lokasi selalu sudah aktif \u2713");
        }));
        guideCard.addView(button("2 · Baterai tanpa batas",v->{
            try{
                PowerManager pm=(PowerManager)getSystemService(POWER_SERVICE);
                if(pm!=null&&pm.isIgnoringBatteryOptimizations(getPackageName()))
                    toast("Baterai sudah tanpa batas \u2713");
                else startActivity(new Intent(
                    android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    android.net.Uri.parse("package:"+getPackageName())));
            }catch(Throwable t){ openAppSettings(); }
        }));
        guideCard.addView(button(brandFamily().equals("samsung")
            ?"3 · Baterai & aplikasi tidur (Samsung One UI)"
            :"3 · Auto-start / jalan di latar (vivo OriginOS)",
            v->{ if(brandFamily().equals("samsung"))openSamsungBattery();
                 else openAutoStart(); }));
        guideCard.addView(button("4 · Update latar tiap 15 menit",v->{
            LiveScheduler.schedule(this);
            toast(LiveScheduler.isWallpaperActive(this)
                ?"Update latar 15 menit aktif \u2713"
                :"Belum aktif: pasang wallpaper/widget dulu");
        }));
        guideCard.addView(button("5 · Terapkan jadi wallpaper hidup",v->{
            Intent i=new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
            i.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                new ComponentName(this,SailfishWallpaperService.class));
            try{ startActivity(i); }
            catch(Throwable t){
                try{ startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)); }
                catch(Throwable t2){ toast("Buka Pengaturan vivo \u2192 Wallpaper \u2192 Wallpaper hidup \u2192 Living Geographic Ambience"); }
            }
        }));
        TextView note=text(brandGuideText(),12,false);
        note.setTextColor(0xFF9FC6DE);
        note.setPadding(0,dp(10),0,0); guideCard.addView(note);
        credits.setPadding(0,dp(16),0,dp(8)); col.addView(credits);
        // v3.7.6 scroll mulus: deteksi scroll (termasuk fling) untuk
        // menghentikan render pratinjau + update panel selama scroll
        ScrollView sv=new ScrollView(this);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setScrollbarFadingEnabled(true);
        sv.setSmoothScrollingEnabled(true);
        sv.addView(col); scrollView=sv;
        // v3.9.7 koreksi Wahyu: menu ke bawah kepanjangan, mau
        // menekan simulasi balik ke atas kejauhan. Bar navigasi
        // MELAYANG tetap di bawah layar (Atas / Simulasi /
        // Bawah) -- sekali ketuk langsung melompat, dari posisi
        // scroll mana pun, tanpa menggulir jauh.
        FrameLayout root=new FrameLayout(this);
        root.setBackground(glassBg(new int[]{0xFF04101F,0xFF082238},0));
        root.addView(sv,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout nav=new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setPadding(dp(6),dp(6),dp(6),dp(6));
        nav.setBackground(glassBg(
            new int[]{0xFF143A56,0xFF081E33},30));
        nav.setElevation(dp(10));
        nav.addView(navButton("\u2191 Atas",false,
            v->scrollToY397(0)));
        nav.addView(navButton("\u25c9 Simulasi",true,
            v->{ if(simCardView!=null)
                scrollToY397(simCardView.getTop()-dp(10)); }));
        nav.addView(navButton("\u2193 Bawah",false,
            v->scrollToY397(Integer.MAX_VALUE/2)));
        FrameLayout.LayoutParams navLp=new FrameLayout.LayoutParams(
            -1,dp(60),Gravity.BOTTOM);
        navLp.setMargins(dp(16),0,dp(16),dp(14));
        root.addView(nav,navLp);
        refreshSimChips();
        setContentView(root);
        sv.setOnTouchListener((v,ev)->{
            int a=ev.getActionMasked();
            if(a==android.view.MotionEvent.ACTION_DOWN)
                userTouching454=true;
            else if(a==android.view.MotionEvent.ACTION_UP
                    ||a==android.view.MotionEvent.ACTION_CANCEL)
                userTouching454=false;
            return false;
        });
        sv.setOnScrollChangeListener((v,x,y,ox,oy)->{
            if(y==oy)return;
            userScrolling=true;
            handler.removeCallbacks(scrollIdle);
            handler.postDelayed(scrollIdle,180);
        });
        try{ LiveScheduler.schedule(this); }
        catch(Throwable ignored){}
        Weather.refreshAsync(this,()->runOnUiThread(()->{if(!activityAlive())return;updateInfo();invalidatePreview();}));
        // v4.0.8 prefetch ramalan: tombol putar ramalan siap
        // seketika, tidak menunggu ambil data saat diketuk
        Weather.ensureForecast408(this,null);
        updateInfo();
        handleOpenSection429(getIntent());
        // v4.0.22 sesudah ditolak permanen jangan minta lagi
        // tiap cold open: sistem menolak seketika dan toast
        // "tanpa izin lokasi" muncul berulang. Pengguna tetap
        // bisa mengaktifkan lewat tombol panduan langkah 1
        // (diarahkan ke Pengaturan).
        if(!Weather.hasLocationPermission(this)
                &&!locationPermanentlyDenied())
            requestLocationPermission422();
    }
    @Override public void onRequestPermissionsResult(int req,String[] perms,int[] res){
        super.onRequestPermissionsResult(req,perms,res);
        if(req==806){
            toast(Weather.hasBackgroundLocation(this)
                ?"Lokasi selalu aktif \u2014 pindah negara terdeteksi di latar"
                :"Lokasi latar belum diizinkan; wallpaper tetap jalan dari lokasi terakhir");
            Weather.refreshAsync(this,()->runOnUiThread(()->{if(!activityAlive())return;updateInfo();invalidatePreview();}));
        }
        if(req==805){
            getSharedPreferences("sailfish_wallpaper",MODE_PRIVATE).edit()
                .putLong("at",0).putBoolean("locPermAsked422",true).apply();
            Weather.refreshAsync(this,()->runOnUiThread(()->{if(!activityAlive())return;updateInfo();invalidatePreview();
                toast(Weather.hasLocationPermission(this)
                    ?"Lokasi aktif — wallpaper mengikuti tempatmu"
                    :"Tanpa izin lokasi: cadangan Daeso · Eumseong");}));
        }
    }
    /** v4.0.29 widget interaktif: ketuk jam widget membuka
     *  panel simulasi langsung; ketuk badan widget ke atas. */
    @Override protected void onNewIntent(Intent intent){
        super.onNewIntent(intent);
        setIntent(intent);
        handleOpenSection429(intent);
    }
    private void handleOpenSection429(Intent intent){
        try{
            if(intent==null)return;
            String section=intent.getStringExtra("openSection");
            if(section==null)return;
            intent.removeExtra("openSection");
            if(handler==null)return;
            handler.postDelayed(()->{
                try{
                    if("simulasi".equals(section)
                            &&simCardView!=null)
                        scrollToY397(simCardView.getTop()-dp(10));
                    else scrollToY397(0);
                }catch(Throwable ignored){}
            },350);
        }catch(Throwable ignored){}
    }
    @Override protected void onResume(){super.onResume();
        try{ LiveScheduler.schedule(this); }
        catch(Throwable ignored){}
        choreographer().removeFrameCallback(tickFrame);
        lastInfoMs=0; lastPreviewDrawMs=0; lastRefreshCheckMs=0;
        lastPreviewCheckNs=0;
        lastLivePanelMs=0; lastGuideMs=0; lastPlayMs=0;
        lastYearMs=0; lastForecastMs=0; // resume tidak loncat putar
        lastGeoKey=""; tickRunning=true; userInteracting=false;
        choreographer().postFrameCallback(tickFrame);}
    private void stopPreviewLoop(){
        tickRunning=false;
        choreographer().removeFrameCallback(tickFrame);
    }
    @Override protected void onPause(){stopPreviewLoop();
        // v3.8.7 nilai peneduh menunggu tidak hilang bila proses
        // dibunuh sesaat sesudah geser; callback panel tidak
        // menembak di latar; status scroll direset bersih.
        handler.removeCallbacks(applyDimLater);
        if(pendingDim>=0)applyDimLater.run();
        handler.removeCallbacks(scrollIdle);
        handler.removeCallbacks(updateInfoLater);
        userScrolling=false; userInteracting=false;
        infoDirtyWhileScrolling=false;
        super.onPause();}
    @Override protected void onStop(){stopPreviewLoop(); super.onStop();}
    @Override public void onTrimMemory(int level){
        super.onTrimMemory(level);
        // v4.0.53 trim ringan OriginOS jangan buang cache
        // plate preview (decode ulang+pop), sama service
        if(level<android.content.ComponentCallbacks2
                .TRIM_MEMORY_RUNNING_LOW)return;
        try{
            if(preview!=null&&preview.renderer!=null)
                preview.renderer.trimMemory(); // v3.9.1
        }catch(Throwable ignored){}
    }
    @Override protected void onDestroy(){stopPreviewLoop();
        try{
            if(preview!=null&&preview.renderer!=null)
                preview.renderer.release(); // v3.9.1
        }catch(Throwable ignored){}
        handler.removeCallbacks(scrollIdle);
        handler.removeCallbacksAndMessages(null); super.onDestroy();}
    /** v4.0.37 audit crash v4.0.36: updateInfo dipanggil
     *  langsung dari onCreate + callback refresh di luar
     *  try/catch tick pratinjau — exception panel apa pun
     *  di sana membuat aplikasi mental saat dibuka.
     *  Sekarang semua pemanggil aman; panel gagal sekali
     *  diperbarui lagi detik berikutnya oleh tick. */
    private void updateInfo(){
        try{ updateInfoBody437(); }catch(Throwable ignored){}
    }
    private void updateInfoBody437(){
        // v3.7.6: panduan (IPC baterai) 10 dtk sekali, panel live
        // 5 dtk sekali, geo per menit/koordinat berubah; ringkasan
        // tiap detik tapi setText hanya bila teksnya berubah.
        long nowMs=System.currentTimeMillis();
        if(guide!=null&&LiveLogic.frameDue(lastGuideMs,nowMs,10000)){
            lastGuideMs=nowMs;
            setTextIfChanged(guide,guideStatus());
        }
        if(info==null)return;
        Calendar cal=Calendar.getInstance(); // jam setempat
        double lat=Weather.lat(this), lon=Weather.lon(this);
        double[] st=SceneRenderer.sunTimes(cal,lat,lon);
        int sr=Weather.sunriseMin(this), ss=Weather.sunsetMin(this);
        if(sr>0&&ss>sr){ st[0]=sr/60.0; st[1]=ss/60.0; }
        setTextIfChanged(info,String.format(Locale.ROOT,
            "%s · %s %.0f° · %s\nTerbit %02d:%02d · Terbenam %02d:%02d%s",
            Weather.place(this),SceneRenderer.label(Weather.code(this)),Weather.temp(this),
            Weather.sceneSeasonLabel(
                simCountry!=null?simCountry:Weather.countryKey(this),lat,
                Weather.sceneCalendar(simCountry!=null?simCountry
                    :Weather.countryKey(this)).get(Calendar.MONTH)+1),
            (int)st[0],(int)((st[0]%1)*60),(int)st[1],(int)((st[1]%1)*60),
            Weather.hasFix(this)?"":" · lokasi cadangan")
            +(Weather.cloudCover(this)>=0
                ?"\nAwan "+Weather.cloudCover(this)+"% · cuaca "+Weather.weatherSource(this)
                :"")
            +"\nAngin "+Math.round(Weather.windSpeed(this))+" km/jam"
            +(Weather.uvIndex(this)>=0?" · UV "+Math.round(Weather.uvIndex(this)):"")
            +(Weather.aqi(this)>=0?" · AQI "+Weather.aqi(this):"")
            +(Weather.rainNextHour(this)>0.05
                ?" · hujan 1 jam "+String.format(Locale.ROOT,"%.1f",Weather.rainNextHour(this))+" mm":""));
        if(geoInfo!=null){
            String geoKey=cal.get(Calendar.YEAR)+"-"+cal.get(Calendar.DAY_OF_YEAR)
                +"-"+cal.get(Calendar.HOUR_OF_DAY)+":"+cal.get(Calendar.MINUTE)
                +"@"+Math.round(lat*1000)+","+Math.round(lon*1000);
            if(!geoKey.equals(lastGeoKey)){
                lastGeoKey=geoKey;
                setTextIfChanged(geoInfo,
                    GeoAstro.panel(System.currentTimeMillis(),cal,lat,lon));
            }
        }
        if(livePanel!=null&&LiveLogic.frameDue(lastLivePanelMs,nowMs,5000)){
            lastLivePanelMs=nowMs;
            setTextIfChanged(livePanel,LiveEngine.statusPanel(this));
        }
        if(phaseInfo!=null){
            double hour=previewHour>=0?previewHour:
                cal.get(Calendar.HOUR_OF_DAY)+cal.get(Calendar.MINUTE)/60.0;
            long lt=LiveScheduler.lastTick(this);
            String tickStr=lt>0?String.format(Locale.ROOT,"%02d:%02d",
                new Date(lt).getHours(),new Date(lt).getMinutes())
                :"—";
            double mf=simMoon>=0?simMoon
                :SceneRenderer.moonPhaseFraction(System.currentTimeMillis());
            setTextIfChanged(phaseInfo,SceneRenderer.phaseName(hour,st[0],st[1])
                +" · "+SceneRenderer.moonPhaseNameFrac(mf)
                +" "+Math.round((1-Math.cos(2*Math.PI*mf))/2*100)+"%"
                +" · "+Weather.landscapeLabel(simCountry!=null?simCountry:Weather.countryKey(this))
                +(simWeather!=-999?" · "+SceneRenderer.label(simWeather):"")
                +(simPlane==1?" · \u2708 simulasi"
                    :simPlane==0&&Weather.flightFresh(this)
                        ?" · \u2708 "+Weather.flightCallsign(this):"")
                +(lockCountry!=null&&simCountry==null?" · lanskap terkunci":"")
                +(simActive()?" · SIMULASI":previewHour>=0?" · pratinjau":"")
                +sceneCalendarSuffix()
                +" · update "+tickStr);
        }
    }
    /** Keluarga merek HP ini: "vivo" / "samsung" / "lain". */
    private String brandFamily(){
        return LiveLogic.brandFamily(Build.MANUFACTURER,Build.BRAND);
    }
    /** vivo China ROM: OriginOS versi Tiongkok (iManager, tanpa
     *  layanan Google) terdeteksi dari locale zh-CN / sidik ROM. */
    private boolean vivoChinaRom(){
        if(!brandFamily().equals("vivo"))return false;
        Locale loc=Locale.getDefault();
        String fp=(Build.FINGERPRINT+" "+Build.DISPLAY+" "
                  +Build.PRODUCT).toLowerCase(Locale.ROOT);
        return ("zh".equals(loc.getLanguage())
                &&"CN".equals(loc.getCountry()))
            ||fp.contains("cn_")||fp.contains("_cn")
            ||fp.contains("origin_os_cn");
    }
    private String guideTitleText(){
        if(brandFamily().equals("samsung"))
            return "Panduan latar One UI (Samsung)";
        if(vivoChinaRom())
            return "Panduan latar OriginOS China ROM (vivo)";
        if(brandFamily().equals("vivo"))
            return "Panduan latar OriginOS (vivo)";
        return "Panduan latar (vivo / Samsung)";
    }
    /** Langkah rinci per merek, ditampilkan apa adanya di aplikasi. */
    private String brandGuideText(){
        String common="\n\nSemua merek: izinkan lokasi \u201cselalu\u201d, "
            +"baterai tanpa batas, lalu terapkan wallpaper untuk Layar "
            +"utama (dan Layar kunci bila mau).";
        if(brandFamily().equals("samsung"))
            return "Samsung One UI: Pengaturan \u2192 Aplikasi \u2192 "
                +"Living Geographic Ambience \u2192 Baterai \u2192 Tanpa "
                +"batas. Lalu Pengaturan \u2192 Perawatan perangkat "
                +"\u2192 Baterai \u2192 Batas penggunaan latar belakang: "
                +"keluarkan Ambience dari Aplikasi tidur / tidur nyenyak, "
                +"dan tambahkan ke Aplikasi yang tidak pernah tidur. "
                +"Matikan juga \u201cLetakkan aplikasi tak terpakai ke "
                +"tidur\u201d bila wallpaper berhenti memperbarui."
                +common;
        if(vivoChinaRom())
            return "vivo OriginOS China ROM: iManager \u2192 App manager "
                +"\u2192 Autostart: nyalakan Ambience. iManager \u2192 "
                +"Battery \u2192 Background power consumption: izinkan "
                +"Ambience jalan di latar. Pengaturan \u2192 Apps \u2192 "
                +"Ambience \u2192 Permissions: lokasi selalu, mulai di "
                +"latar, pop-up latar. Kunci Ambience di layar aplikasi "
                +"terbaru (geser turun / ikon gembok) agar tidak dibersihkan."
                +common;
        if(brandFamily().equals("vivo"))
            return "vivo OriginOS: Pengaturan \u2192 Aplikasi \u2192 "
                +"Ambience \u2192 Baterai \u2192 tanpa batas; nyalakan "
                +"Auto-start / Background Running; kunci Ambience di "
                +"layar aplikasi terbaru agar tidak dibersihkan."
                +common;
        return "vivo OriginOS: nyalakan Auto-start/Background Running "
            +"dan baterai tanpa batas. Samsung One UI: Baterai Tanpa "
            +"batas, keluarkan dari Aplikasi tidur, tambahkan ke "
            +"Aplikasi yang tidak pernah tidur."+common;
    }
    private String guideStatus(){
        PowerManager pm=(PowerManager)getSystemService(POWER_SERVICE);
        boolean batt=pm!=null&&pm.isIgnoringBatteryOptimizations(getPackageName());
        String brand=brandFamily().equals("samsung")?"Samsung One UI"
            :vivoChinaRom()?"vivo OriginOS China ROM"
            :brandFamily().equals("vivo")?"vivo OriginOS":"HP ini";
        String bgLine=brandFamily().equals("samsung")
            ?"\u25cb Bukan aplikasi tidur + masuk tidak pernah tidur (One UI)\n"
            :"\u25cb Auto-start / Background Running di pengaturan vivo\n";
        return "Terdeteksi: "+brand+" ("+Build.MANUFACTURER+" "
            +Build.MODEL+")\n"
            +(Weather.hasBackgroundLocation(this)?"\u2713":"\u25cb")
            +" Lokasi selalu (pindah negara terdeteksi di latar)\n"
            +(batt?"\u2713":"\u25cb")+" Baterai tanpa batas (sistem tidak menghentikan)\n"
            +bgLine
            +(LiveScheduler.isWallpaperActive(this)?"\u2713":"\u25cb")
            +" Update latar 15 menit (tanpa alarm tepat, hemat baterai)";
    }
    /** Layar baterai Samsung One UI / Device Care; nama komponen
     *  beda antar versi One UI, dicoba berurutan, cadangan terakhir
     *  daftar pengecualian baterai lalu Info aplikasi. */
    private void openSamsungBattery(){
        String[][] targets={
            {"com.samsung.android.lool",
             "com.samsung.android.sm.ui.battery.BatteryActivity"},
            {"com.samsung.android.sm",
             "com.samsung.android.sm.ui.battery.BatteryActivity"},
            {"com.samsung.android.lool",
             "com.samsung.android.sm.ui.battery.AppSleepListActivity"}};
        for(String[] t:targets){
            try{
                Intent i=new Intent(); i.setComponent(new ComponentName(t[0],t[1]));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i);
                toast("Batas latar belakang: keluarkan Ambience dari aplikasi "
                    +"tidur, tambahkan ke tidak pernah tidur");
                return;
            }catch(Throwable ignored){}
        }
        try{
            startActivity(new Intent(
                android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            toast("Pilih Ambience \u2192 Tanpa batas, lalu cek aplikasi tidur "
                +"di Perawatan perangkat \u2192 Baterai");
        }catch(Throwable t){ openAppSettings(); }
    }
    private void openAppSettings(){
        try{ startActivity(new Intent(
            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            android.net.Uri.parse("package:"+getPackageName())));
        }catch(Throwable ignored){ toast("Buka Pengaturan \u2192 Aplikasi \u2192 Living Geographic Ambience"); }
    }
    /** Layar auto-start OriginOS/iQOO; nama komponen beda antar versi,
     *  dicoba berurutan, cadangan terakhir Info aplikasi. */
    private void openAutoStart(){
        String[][] targets={
            // OriginOS China ROM: iManager (autostart + baterai latar)
            {"com.vivo.abe","com.vivo.applicationbehaviorengine.ui.ExcessivePowerManagerActivity"},
            {"com.iqoo.secure","com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"},
            {"com.vivo.permissionmanager","com.vivo.permissionmanager.activity.BgStartUpManagerActivity"},
            {"com.iqoo.secure","com.iqoo.secure.safeguard.PurviewTabActivity"},
            {"com.vivo.permissionmanager","com.vivo.permissionmanager.activity.PurviewTabActivity"},
            {"com.iqoo.secure","com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"}};
        for(String[] t:targets){
            try{
                Intent i=new Intent(); i.setComponent(new ComponentName(t[0],t[1]));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i);
                toast("Nyalakan Auto-start / Background Running untuk Ambience");
                return;
            }catch(Throwable ignored){}
        }
        openAppSettings();
        toast("Cari Auto-start / Background Running di Info aplikasi");
    }

    /** Baris chip geser mendatar untuk simulasi negara/cuaca/bulan/waktu. */
    private HorizontalScrollView chipRow(String[][] items,String group){
        LinearLayout row=new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0,dp(4),0,dp(10));
        for(String[] it:items){
            final String label=it[0], value=it[1];
            TextView chip=text(label,14,false);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(16),dp(10),dp(16),dp(10));
            chip.setTag(group+":"+value);
            chip.setClickable(true); chip.setFocusable(true);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);
            lp.setMargins(0,0,dp(8),0); chip.setLayoutParams(lp);
            chip.setOnClickListener(v->applySim(group,value,label));
            simChips.add(chip); row.addView(chip);
        }
        HorizontalScrollView hsv=new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        hsv.addView(row);
        // v4.0.54 refreshSimChips tidak lagi per baris
        // (15x re-bind O(n2) saat onCreate); sekali sesudah
        // semua kartu dibangun, sebelum setContentView
        return hsv;
    }
    /** Ringkasan kalender scene untuk baris info pratinjau. */
    private String sceneCalendarSuffix(){
        String key=simCountry!=null?simCountry:Weather.countryKey(this);
        Calendar sc=Weather.sceneCalendar(key);
        String hol=LiveLogic.resolveHolidayName(key,
            sc.get(Calendar.YEAR),sc.get(Calendar.MONTH)+1,
            sc.get(Calendar.DAY_OF_MONTH),
            Weather.holidayLiveName(this,key));
        return " \u00b7 "+Weather.sceneSeasonLabel(key,Weather.lat(this),
                sc.get(Calendar.MONTH)+1)
            +" "+String.format(Locale.ROOT,"%02d:%02d",
                sc.get(Calendar.HOUR_OF_DAY),sc.get(Calendar.MINUTE))
            +(hol!=null?" \u00b7 "+hol:"");
    }
    /** v3.9.4 bulan daun: label fase + musim ikut bulan. */
    private static final String[] MONTH_LEAF={
        "Januari \u00b7 ranting gundul",
        "Februari \u00b7 kuncup kecil mulai keluar",
        "Maret \u00b7 kuncup membesar, mulai mekar",
        "April \u00b7 mekar penuh, kelopak mulai gugur",
        "Mei \u00b7 kelopak habis, daun muda hijau",
        "Juni \u00b7 daun membesar makin hijau",
        "Juli \u00b7 daun rimbun hijau pekat, puncak panas",
        "Agustus \u00b7 paling rimbun, cahaya menembus daun",
        "September \u00b7 daun menipis, mulai menguning",
        "Oktober \u00b7 warna gugur penuh, akhir bulan puncak mulai",
        "November \u00b7 puncak gugur sampai pertengahan, lalu berguguran",
        "Desember \u00b7 ranting gundul lagi"};
    private static final String[] MONTH_SHORT={
        "Jan","Feb","Mar","Apr","Mei","Jun",
        "Jul","Agu","Sep","Okt","Nov","Des"};
    /** "28 Okt" dari tanggal pecahan putar tahun. */
    private static String yearDateLabel(double doy){
        if(doy<1)return "28 Okt";
        return LiveLogic.dayOfMonthOfDoy(doy)+" "
            +MONTH_SHORT[LiveLogic.monthOfDoy(doy)-1];
    }
    /** v4.0.1 sinkronkan label tanggal, slider bulan, chip
     *  musim/vegetasi, dan teks tombol dengan tanggal putar.
     *  Dipanggil saat hari berganti (maks ~6x/detik), bukan
     *  tiap frame, supaya panel tidak kerja sia-sia. */
    private void syncYearPlayUi(){
        if(simYearDoy<1)return;
        lastYearDayShown=(int)simYearDoy;
        int m=LiveLogic.monthOfDoy(simYearDoy);
        boolean monthChanged=m!=simMonth;
        simMonth=m;
        simSeason=LiveLogic.seasonKeyOfDoy(simYearDoy);
        if(monthSlider!=null&&monthSlider.getProgress()!=m)
            monthSlider.setProgress(m);
        if(monthLabel!=null){
            String leaf=MONTH_LEAF[m-1];
            int sep=leaf.indexOf(" \u00b7 ");
            monthLabel.setText("Putar musim: "
                +yearDateLabel(simYearDoy)
                +(sep>0?" \u00b7 "+leaf.substring(sep+3):""));
        }
        if(yearPlayButton!=null&&simYearPlaying)
            yearPlayButton.setText(
                "\u23f8 Jeda perpindahan musim \u00b7 "
                +yearDateLabel(simYearDoy));
        if(monthChanged)refreshSimChips();
    }
    /** v4.0.1 hentikan putar tahun; clearDoy=true juga
     *  melepas tanggal pecahan (pilihan manual/reset menang,
     *  pratinjau kembali ke bulan/kalender pilihan). */
    /** v4.0.25 audit berkedip: tiga putar (hari/musim/
     *  ramalan) eksklusif. Dulu jalan bersamaan dan chip/
     *  scrub ditimpa lagi <1 frame (snap-back). Pilihan
     *  manual/preset menghentikan putar yang bertabrakan. */
    private void stopPlays425(boolean day,boolean year,
            boolean forecast){
        if(day&&simPlaying){ simPlaying=false;
            if(playButton!=null)playButton.setText(
                "\u25b6 Putar gerak matahari \u00b7 bulan \u00b7 bintang"); }
        if(year)stopYearPlay(true);
        if(forecast&&(simForecastPlaying||simForecastHour>=0))
            stopForecastPlay406(true);
        forecastGen425++; // callback ambil ramalan basi batal
    }
    private int forecastGen425=0;
    private long lastForecastApplyMs425=0;
    private int lastForecastMinute425=-1;
    private void stopYearPlay(boolean clearDoy){
        simYearPlaying=false;
        if(clearDoy){ simYearDoy=-1; lastYearDayShown=-1; }
        if(yearPlayButton!=null)yearPlayButton.setText(
            "\u25b6 Putar perpindahan musim 1 tahun (60 detik)");
    }
    private void setSimMonth(int m,boolean fromSlider){
        simMonth=Math.max(0,Math.min(12,m));
        // v4.0.18 bulan "Asli" membersihkan musim paksa juga
        simSeason=simMonth==0?null
            :simMonth>=3&&simMonth<=5?"spring"
            :simMonth>=6&&simMonth<=8?"summer"
            :simMonth>=9&&simMonth<=11?"autumn":"winter";
        if(LiveLogic.seasonChoiceClearsSnow(simSeason,simWeather)){
            simWeather=-999; simCloud=-999; simWeatherValue="";
            savedBeforeWeather=null;
        }
        if(monthSlider!=null&&monthSlider.getProgress()!=simMonth)
            monthSlider.setProgress(simMonth);
        if(monthLabel!=null)monthLabel.setText(simMonth==0
            ?"Bulan daun: asli (kalender scene)"
            :"Bulan daun: "+MONTH_LEAF[simMonth-1]);
        refreshSimChips(); invalidatePreview(); scheduleUpdateInfo(120);
    }
    private void applySim(String group,String value,String label){
        // v4.0.25 chip preset menang atas putar yang jalan
        // chip yang mengubah konteks langit/musim/jam
        // mematikan preset Bima Sakti (angin boleh diubah)
        if(!group.equals("milkyway")&&!group.equals("wind")
                &&!group.equals("plane")&&!group.equals("lock"))
            { simMilkyWay=false; savedBeforeMilkyWay=null; }
        switch(group){
            case "country": case "holiday":
            case "holidayID":
            case "hour": case "moonkind": case "eclipse":
            case "milkyway":
                stopPlays425(true,true,true); break;
            case "weather": case "season": case "vegmonth":
                stopPlays425(false,true,true); break;
            default: break;
        }
        switch(group){
            case "country":
                simCountry="KR".equals(value)
                    ||"OTHER".equals(value)?value:null;
                if(simHoliday!=null
                        &&((simHoliday.startsWith("ID:")
                            &&!"OTHER".equals(simCountry))
                        ||(!simHoliday.startsWith("ID:")
                            &&!"KR".equals(simCountry))))
                    simHoliday=null;
                // v3.6.1 preview pilih scene menyesuaikan kalender,
                // jam, dan musim negaranya: KR jam Seoul + musim
                // kalender Korea, Mercusuar jam/musim lokasi asli.
                // Cuaca tetap live (chip cuaca Asli) atau
                // simulasi cuaca pilihan.
                simSeason=null;
                // v4.0.18 chip negara otoritatif: bulan lama dan
                // putar tahun dibersihkan, cuaca khusus negara
                // lain (Hwangsa) tidak dipertahankan
                simMonth=0; stopYearPlay(true); syncSimSliders();
                if(LiveLogic.countryChoiceClearsWeather(
                        simCountry,simHwangsa)){
                    simWeather=-999; simCloud=-999;
                    simHwangsa=false;
                    simWeatherValue=""; savedBeforeWeather=null;
                }
                if(simHoliday==null)savedBeforeHoliday=null;
                if(simCountry!=null){
                    Calendar sc=Weather.sceneCalendar(simCountry);
                    previewHour=sc.get(Calendar.HOUR_OF_DAY)
                        +sc.get(Calendar.MINUTE)/60.0;
                    if(timeSlider!=null)timeSlider.setProgress(
                        (int)(previewHour*60));
                    String hol=LiveLogic.resolveHolidayName(simCountry,
                        sc.get(Calendar.YEAR),sc.get(Calendar.MONTH)+1,
                        sc.get(Calendar.DAY_OF_MONTH),
                        Weather.holidayLiveName(this,simCountry));
                    toast("Preview "+label+": "+Weather.sceneSeasonLabel(
                        simCountry,Weather.lat(this),sc.get(Calendar.MONTH)+1)
                        +" \u00b7 jam "+String.format(Locale.ROOT,"%02d:%02d",
                            sc.get(Calendar.HOUR_OF_DAY),sc.get(Calendar.MINUTE))
                        +(hol!=null?" \u00b7 "+hol:""));
                }else{
                    previewHour=-1;
                    toast("Negara asli");
                }
                break;
            case "weather": {
                if(simForecastHour>=0)stopForecastPlay406(false);
                // v4.0.18 snapshot sebelum konteks paksa cuaca
                // khusus; "Asli"/cuaca biasa memulihkannya utuh
                boolean wasForcing=LiveLogic.weatherForcesContext(
                    simAfterRain,simHwangsa);
                String[] nf=value.isEmpty()?null:value.split(":");
                // encoding chip: kode:awan:suhu[:embun[:hwangsa]]
                // (selaras LiveLogic.simChipSelected); nilai
                // chip lama 6 slot terbaca embun/Hwangsa saja,
                // tidak menghidupkan scene apa pun.
                boolean willForce=nf!=null&&LiveLogic
                    .weatherForcesContext(
                        nf.length>3&&nf[3].equals("1"),
                        nf.length>4&&nf[4].equals("1"));
                if(value.isEmpty()){
                    if(savedBeforeWeather!=null){
                        restoreSimState(savedBeforeWeather);
                        savedBeforeWeather=null;
                    }else{
                        simWeather=-999; simCloud=-999;
                        simAfterRain=false;
                        simHwangsa=false; simWeatherValue="";
                    }
                    break;
                }
                if(willForce&&!wasForcing)
                    savedBeforeWeather=captureSimState();
                if(!willForce&&wasForcing
                        &&savedBeforeWeather!=null){
                    LiveLogic.SimState keep=savedBeforeWeather;
                    savedBeforeWeather=null;
                    restoreSimState(keep);
                }
                simWeatherValue=value;
                {
                    String[] f=value.split(":");
                    simWeather=Integer.parseInt(f[0]);
                    simCloud=Integer.parseInt(f[1]);
                    simAfterRain=f.length>3&&f[3].equals("1");
                    simHwangsa=f.length>4&&f[4].equals("1");
                    if(simHwangsa)simCountry="KR"; // debu kuning Korea
                    simTemp=Double.parseDouble(f[2]);
                    // v3.9.3 chip khusus memaksa konteksnya:
                    // Salju tidak keluar di musim semi,
                    // Embun pagi jam fajar.
                    if(simWeather>=71&&simWeather<=77
                            &&"spring".equals(simSeason))
                        simSeason="winter";
                    if(simAfterRain){ previewHour=6.5;
                        if(timeSlider!=null)
                            timeSlider.setProgress(390); }
                }
                break; }
            case "wind":
                simWind=value.isEmpty()?-1
                    :Double.parseDouble(value);
                toast(simWind<0?"Angin asli"
                    :"Angin simulasi: "+label+" ("
                    +(int)simWind+" km/jam)");
                break;
            case "moon":
                simMoon=value.isEmpty()?-1:Double.parseDouble(value);
                // v3.9.3 bulan hanya di busur malam: chip bulan
                // menggeser jam ke malam supaya langsung terlihat
                if(simMoon>=0&&(previewHour<0
                        ||(previewHour>6.5&&previewHour<18.5))){
                    previewHour=21;
                    if(timeSlider!=null)timeSlider.setProgress(1260);
                }
                break;
            case "moonkind":
            case "eclipse": {
                // v4.0.4 konteks uji: purnama malam cerah Korea
                // supaya warna/bayangan langsung terlihat.
                // v4.0.18 snapshot dulu; "Asli" memulihkan utuh.
                boolean wasOn=simMoonKind!=null||simEclipse;
                boolean willOn=group.equals("moonkind")
                    ?!value.isEmpty()||simEclipse
                    :!value.isEmpty()||simMoonKind!=null;
                // v4.0.22 audit: snapshot SEBELUM nilai dipasang;
                // dulu snapshot ikut berisi blood/eclipse
                // sehingga chip Asli tidak pernah mematikan.
                if(willOn&&!wasOn)
                    savedBeforeMoonKind=captureSimState();
                if(group.equals("moonkind"))
                    simMoonKind=value.isEmpty()?null:value;
                else simEclipse=!value.isEmpty();
                boolean nowOn=simMoonKind!=null||simEclipse;
                if(!nowOn&&savedBeforeMoonKind!=null){
                    restoreSimState(savedBeforeMoonKind);
                    savedBeforeMoonKind=null;
                    break;
                }
                if(nowOn){
                    simMoon=0.5; simCountry="KR";
                    simWeather=0; simCloud=5; simTemp=8;
                    simWeatherValue="0:5:8";
                    previewHour=21;
                    if(timeSlider!=null)
                        timeSlider.setProgress(1260);
                    toast(group.equals("moonkind")
                        ?"Bulan istimewa: "+label
                        :"Gerhana bulan (simulasi)");
                }
                break; }
            case "milkyway": {
                // v4.0.25 preset Bima Sakti otomatis: Korea,
                // musim panas Agustus, jam 22.00, cerah,
                // angin tenang, tanpa bulan. "Asli"
                // memulihkan keadaan sebelumnya utuh.
                if(!value.isEmpty()&&!simMilkyWay)
                    savedBeforeMilkyWay=captureSimState();
                simMilkyWay=!value.isEmpty();
                if(!simMilkyWay){
                    if(savedBeforeMilkyWay!=null){
                        restoreSimState(savedBeforeMilkyWay);
                        savedBeforeMilkyWay=null;
                    }
                    toast("Bima Sakti asli");
                }else{
                    LiveLogic.HolidayPreset hp=
                        LiveLogic.milkyWayPreset();
                    savedBeforeWeather=null;
                    savedBeforeHoliday=null;
                    savedBeforeMoonKind=null;
                    simCountry=hp.country; simSeason=hp.season;
                    simMonth=hp.month; previewHour=hp.hour;
                    simWind=hp.wind; simWeather=hp.weather;
                    simCloud=hp.cloud; simTemp=hp.temp;
                    simMoon=hp.moon; // fase baru, tanpa bulan
                    simWeatherValue=hp.weather+":"+hp.cloud
                        +":"+String.format(Locale.ROOT,"%.0f",hp.temp);
                    simHoliday=null; simEventOverride=null;
                    simMoonKind=null; simEclipse=false;
                    simAfterRain=false;
                    simHwangsa=false;
                    syncSimSliders();
                    toast("Bima Sakti \u00b7 panas \u00b7 malam cerah "
                        +"22.00 \u00b7 tanpa bulan \u00b7 angin tenang");
                }
                break; }
            case "season":
                stopYearPlay(true); // v4.0.1 pilihan manual menang
                // v4.0.40 musim mengikuti negara scene: di
                // Mercusuar chip semi/gugur/dingin jadi
                // kemarau/hujan, tidak dua negara sekaligus
                simSeason=value.isEmpty()?null
                    :LiveLogic.normalizeSeasonForScene440(
                        simCountry!=null?simCountry:"KR",value);
                if(simSeason!=null&&!simSeason.equals(value))
                    toast("Mercusuar tropis: musim "
                        +(simSeason.equals("rainy")?"hujan":"kemarau"));
                // chip musim menyelaraskan slider bulan (tanggal wakil)
                simMonth=simSeason==null?0
                    :simSeason.equals("spring")?4
                    :simSeason.equals("summer")?7
                    :simSeason.equals("autumn")?10
                    :simSeason.equals("winter")?1
                    :simSeason.equals("rainy")?1
                    :simSeason.equals("dry")?7:0;
                if(monthSlider!=null)monthSlider.setProgress(simMonth);
                if(monthLabel!=null)monthLabel.setText(simMonth==0
                    ?"Bulan daun: asli (kalender scene)"
                    :"Bulan daun: "+MONTH_LEAF[simMonth-1]);
                // v4.0.18 Salju lalu Semi: salju tidak bertahan
                if(LiveLogic.seasonChoiceClearsSnow(
                        simSeason,simWeather)){
                    simWeather=-999; simCloud=-999;
                    simWeatherValue=""; savedBeforeWeather=null;
                }
                break;
            case "vegmonth":
                // chip bulan vegetasi = slider bulan yang sama
                stopYearPlay(true); // v4.0.1 pilihan manual menang
                setSimMonth(Integer.parseInt(value),false);
                return;
            case "plane":
                simPlane=Integer.parseInt(value);
                break;
            case "eventoverride":
                // panel uji saja: preset event scene aktif,
                // jam sistem tidak diubah, wallpaper tetap Auto
                simEventOverride=value.isEmpty()?null:value;
                if(simEventOverride!=null)simHoliday=null;
                toast(simEventOverride==null
                    ?"Event Auto (kalender scene)"
                    :"Override event: "+label);
                break;
            case "holiday":
            case "holidayID": {
                // v4.0.25 satu preset hari libur: scene, musim,
                // bulan daun, jam khas, angin, cuaca+suhu, dan
                // fase bulan khas menyesuaikan otomatis supaya
                // motif interaktif langsung terlihat. Snapshot
                // sebelum hari libur pertama; "Asli" memulihkan
                // utuh termasuk angin/cuaca pilihan sebelumnya.
                // Pilihan manual sesudahnya (angin/cuaca/jam)
                // tetap menang sampai hari libur lain dipilih.
                if(!value.isEmpty()&&simHoliday==null)
                    savedBeforeHoliday=captureSimState();
                simHoliday=value.isEmpty()
                    ||(group.equals("holidayID")
                        ?value.startsWith("ID:")
                        :!value.contains(":"))
                    ?(value.isEmpty()?null:value):null;
                if(simHoliday==null){
                    if(savedBeforeHoliday!=null){
                        restoreSimState(savedBeforeHoliday);
                        savedBeforeHoliday=null;
                    }else{
                        simCountry=null; simSeason=null;
                        previewHour=-1; simMoon=-1; simWind=-1;
                        simWeather=-999; simCloud=-999;
                        simWeatherValue="";
                        simAfterRain=false;
                        simHwangsa=false; simMonth=0;
                        syncSimSliders();
                    }
                    toast("Hari libur asli (kalender scene)");
                }else{
                    LiveLogic.HolidayPreset hp=
                        LiveLogic.holidayPreset(simHoliday);
                    savedBeforeWeather=null;
                    simEventOverride=null;
                    simAfterRain=false;
                    simHwangsa=false;
                    stopYearPlay(true); // musim preset menang
                    if(hp!=null){
                        simCountry=hp.country;
                        simSeason=hp.season;
                        simMonth=hp.month;
                        previewHour=hp.hour;
                        simWind=hp.wind;
                        simWeather=hp.weather; simCloud=hp.cloud;
                        simTemp=hp.temp; simMoon=hp.moon;
                        simWeatherValue=hp.weather+":"+hp.cloud
                            +":"+String.format(Locale.ROOT,"%.0f",
                                hp.temp);
                    }
                    syncSimSliders();
                    toast("Preview hari libur "+label+" \u00b7 "
                        +(hp==null?"":hp.season.equals("spring")
                            ?"semi":hp.season.equals("summer")
                            ?"panas":hp.season.equals("autumn")
                            ?"gugur":hp.season.equals("rainy")
                            ?"musim hujan":hp.season.equals("dry")
                            ?"kemarau":"dingin")
                        +" \u00b7 jam "+String.format(Locale.ROOT,
                            "%02d:%02d",(int)previewHour,
                            (int)Math.round((previewHour%1)*60))
                        +" \u00b7 angin "+(int)simWind+" km/jam");
                }
                break; }
            case "lock":
                lockCountry="KR".equals(value)
                    ||"OTHER".equals(value)?value:null;
                Weather.setLockedLandscape(MainActivity.this,lockCountry);
                toast(lockCountry==null?"Lanskap mengikuti GPS asli"
                    :"Lanskap dikunci: "+label);
                break;
            case "hour":
                simPlaying=false; // v3.9.3 jam pilihan tidak hanyut
                if(playButton!=null)playButton.setText(
                    "\u25b6 Putar gerak matahari \u00b7 bulan \u00b7 bintang");
                previewHour=Double.parseDouble(value);
                if(timeSlider!=null)timeSlider.setProgress((int)(previewHour*60));
                break;
        }
        // v3.8.1 umpan balik chip langsung di refreshSimChips,
        // panel dikoalesi 120 ms, pratinjau hanya bila terlihat
        // v4.0.25 keluar simulasi ke asli: smoother snap
        // seperti Reset (dulu dim/hujan sim meluruh
        // berdetik-detik beda rasa dengan Reset)
        if(value.isEmpty()&&preview!=null
                &&(group.equals("country")||group.equals("weather")
                ||group.equals("holiday")
                ||group.equals("holidayID")))
            preview.renderer.snapWeatherSmoother();
        sanitizeFlavor454();
        refreshSimChips(); invalidatePreview(); scheduleUpdateInfo(120);
    }
    /** v4.0.8 mulai putar ramalan (data sudah layak). */
    private void startForecastPlay408(){
        if(simForecastHour<0){
            savedSimWeather406=simWeather;
            savedSimCloud406=simCloud;
            savedSimTemp406=simTemp;
            savedSimWeatherValue406=simWeatherValue;
            Calendar c0=Calendar.getInstance();
            forecastStartHour=c0.get(Calendar.HOUR_OF_DAY)
                +c0.get(Calendar.MINUTE)/60.0;
            simForecastHour=0;
        }
        stopPlays425(true,true,false);
        simForecastPlaying=true; lastForecastMs=0;
        lastForecastApplyMs425=0; lastForecastMinute425=-1;
        applyForecastFrame406();
        toast("Ramalan diputar \u00b7 24 jam = 60 detik");
        invalidatePreview(); scheduleUpdateInfo(0);
    }
    /** v4.0.6 terapkan frame ramalan: kode/awan/suhu hourly
     *  terinterpolasi + jam pratinjau maju mengikuti ramalan. */
    private void applyForecastFrame406(){
        double[] fc=LiveLogic.forecastAt(
            Weather.forecastCsv406(this),simForecastHour);
        if(fc==null)return;
        simWeather=(int)Math.round(fc[0]);
        simCloud=(int)Math.round(fc[1]);
        simTemp=fc[2];
        simWeatherValue="forecast406";
        previewHour=(forecastStartHour+simForecastHour)%24.0;
        int minute425=(int)(previewHour*60);
        if(timeSlider!=null&&minute425!=lastForecastMinute425){
            lastForecastMinute425=minute425;
            timeSlider.setProgress(minute425);
        }
        if(forecastPlayButton!=null&&simForecastPlaying)
            setTextIfChanged(forecastPlayButton,
                "\u23f8 Jeda ramalan \u00b7 +"
                +String.format(Locale.ROOT,"%.0f",simForecastHour)
                +" jam \u00b7 "+SceneRenderer.label(simWeather)
                +" "+Math.round(simTemp)+"\u00b0");
    }
    /** Hentikan putar ramalan; restore=true kembalikan pilihan
     *  cuaca sebelum ramalan, false = bersih (Reset). */
    private void stopForecastPlay406(boolean restore){
        simForecastPlaying=false; simForecastHour=-1;
        if(restore){
            simWeather=savedSimWeather406;
            simCloud=savedSimCloud406;
            simTemp=savedSimTemp406;
            simWeatherValue=savedSimWeatherValue406;
        }
        if(forecastPlayButton!=null)forecastPlayButton.setText(
            "\u25b6 Putar ramalan cuaca asli 24 jam (60 detik)");
    }
    private void refreshSimChips(){
        // v4.0.0 F.3 badge MODE SIMULASI AKTIF (aksen hangat)
        // / DATA CUACA ASLI (hijau lembut), diganti hanya bila
        // status berubah
        if(simBadge!=null){
            boolean act=simActive();
            if(simBadgeState==null||simBadgeState.booleanValue()!=act){
                simBadgeState=act;
                simBadge.setText(act?"\u25cf MODE SIMULASI AKTIF"
                    :"\u25cf DATA CUACA ASLI");
                simBadge.setTextColor(act?0xFFFFC978:0xFF9FE8B0);
                simBadge.setBackground(glassBg(act
                    ?new int[]{0x994A2E0A,0x662E1C06}
                    :new int[]{0x990A3A2A,0x6606221A},16));
            }
        }
        if(simStatus!=null){
            StringBuilder sb=new StringBuilder("Aktif: ");
            sb.append(simCountry==null?"negara asli":Weather.landscapeLabel(simCountry));
            sb.append(" \u00b7 ").append(simWeather==-999?"cuaca asli"
                :simAfterRain?"Embun pagi"
                :simHwangsa&&"KR".equals(simCountry)
                    ?"Hwangsa (debu kuning)"
                :SceneRenderer.label(simWeather));
            sb.append(" \u00b7 ").append(simMoon<0?"bulan asli":"bulan simulasi");
            sb.append(" \u00b7 ").append(simSeason==null?"musim asli"
                :simSeason.equals("spring")?"semi":simSeason.equals("summer")?"panas"
                :simSeason.equals("autumn")?"gugur":simSeason.equals("winter")?"dingin"
                :simSeason.equals("rainy")?"hujan":"kemarau");
            sb.append(" \u00b7 ").append(simPlane==0?"radar asli":simPlane==1?"pesawat simulasi":simPlane==3?"Starlink & heli":"tanpa pesawat");
            sb.append(simYearDoy>0
                ?" \u00b7 putar musim "+yearDateLabel(simYearDoy)
                :simMonth>0?" \u00b7 bulan "+simMonth:"");
            sb.append(simHoliday==null?"":" \u00b7 "
                +(simHoliday.startsWith("ID:")
                    ?LiveLogic.indonesiaHolidayName431(
                        simHoliday.substring(3)):simHoliday));
            sb.append(simEventOverride==null?""
                :" \u00b7 event "+simEventOverride);
            sb.append(simEclipse?" \u00b7 gerhana bulan"
                :simMoonKind!=null?" \u00b7 bulan istimewa":"");
            sb.append(simMilkyWay?" \u00b7 Bima Sakti":"");
            sb.append(simWind<0?"":" \u00b7 angin "
                +(int)simWind+" km/jam");
            sb.append(simForecastHour>=0?" \u00b7 ramalan +"
                +String.format(Locale.ROOT,"%.0f",simForecastHour)
                +" jam":"");
            sb.append(previewHour<0?" \u00b7 jam asli":" \u00b7 jam pratinjau");
            // v4.0.20 waktu efektif yang sama persis dengan
            // renderer langit/matahari/bulan/bintang, terus
            // maju mengikuti detik walau jam pratinjau tetap
            long effMs420=preview!=null
                ?preview.renderer.effectiveTimeMs():0;
            if(effMs420>0){
                java.text.SimpleDateFormat effFmt=
                    new java.text.SimpleDateFormat(
                        "HH:mm:ss",Locale.ROOT);
                String effTz=LiveLogic.sceneTimeZoneId(
                    simCountry!=null?simCountry
                        :Weather.countryKey(this));
                if(effTz!=null)effFmt.setTimeZone(
                    java.util.TimeZone.getTimeZone(effTz));
                sb.append(" \u00b7 waktu efektif ")
                    .append(effFmt.format(new Date(effMs420)));
            }
            setTextIfChanged(simStatus,sb.toString());
        }
        LiveLogic.SimState chipState=captureSimState();
        for(TextView chip:simChips){
            String tag=(String)chip.getTag();
            int sep=tag.indexOf(':');
            String group=tag.substring(0,sep), value=tag.substring(sep+1);
            // v4.0.18 satu sumber highlight, chip jam ikut
            boolean sel=LiveLogic.simChipSelected(
                group,value,chipState,lockCountry);
            // v3.7.6: background chip hanya dibuat ulang bila
            // status pilihnya berubah (dulu semua chip tiap refresh)
            Boolean prev=chipSelState.get(chip);
            if(prev==null||prev.booleanValue()!=sel){
                chipSelState.put(chip,sel);
                chip.setBackground(glassBg(sel
                    ?new int[]{0xFF12809E,0xFF0E5A7A}
                    :new int[]{0x55123A56,0x330A2438},20));
                chip.setTextColor(sel?Color.WHITE:0xFFD6EAF5);
            }
        }
    }
    /** v3.9.7 lompat scroll halus ke posisi y (dibatasi isi). */
    private void scrollToY397(int y){
        if(scrollView==null)return;
        View child=scrollView.getChildAt(0);
        int max=child==null?0:Math.max(0,
            child.getHeight()-scrollView.getHeight());
        scrollView.smoothScrollTo(0,Math.max(0,Math.min(y,max)));
    }
    /** v3.9.7 tombol bar navigasi melayang; Simulasi ditonjolkan. */
    private TextView navButton(String label,boolean primary,
            View.OnClickListener click){
        TextView b=text(label,15,true);
        b.setGravity(Gravity.CENTER);
        b.setTextColor(primary?Color.WHITE:0xFFD6EAF5);
        if(primary)b.setBackground(glassBg(
            new int[]{0xFF12809E,0xFF0E5A7A},24));
        b.setClickable(true); b.setFocusable(true);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(
            0,-1,1f);
        lp.setMargins(dp(3),0,dp(3),0); b.setLayoutParams(lp);
        b.setOnClickListener(click); return b;
    }
    private void tintSlider(SeekBar sb){
        android.content.res.ColorStateList accent=
            android.content.res.ColorStateList.valueOf(0xFF5AC8F0);
        sb.setProgressTintList(accent); sb.setThumbTintList(accent);
        sb.setProgressBackgroundTintList(
            android.content.res.ColorStateList.valueOf(0xFF1E5A7A));
    }
    private int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private TextView text(String s,int sp,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);
        t.setTextColor(Color.WHITE);t.setTypeface(Typeface.create(
            bold?"sans-serif":"sans-serif-light",bold?Typeface.BOLD:Typeface.NORMAL));
        t.setLineSpacing(0,1.15f); t.setIncludeFontPadding(false);
        return t;
    }
    /** v3.7.6 kartu berkelompok: judul + subjudul opsional, isi
     *  ditambah pemanggil. Satu gaya untuk semua panel. */
    /** v4.0.29 latar kaca bergradasi satu bahasa desain:
     *  panel, chip, tombol, bar navigasi, widget, ikon. */
    private android.graphics.drawable.GradientDrawable glassBg(
            int[] colors,int radiusDp){
        android.graphics.drawable.GradientDrawable g=
            new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable
                    .Orientation.TL_BR,colors);
        g.setCornerRadius(dp(radiusDp));
        if(radiusDp>0)g.setStroke(dp(1),0x405AC8F0);
        return g;
    }
    /** Judul kelompok simulasi: aksen garis cahaya + teks. */
    private TextView section(String s){
        TextView t=text(s,16,true);
        t.setTextColor(0xFF8FE3FF);
        t.setPadding(0,dp(14),0,dp(6));
        return t;
    }
    private LinearLayout card(LinearLayout parent,String title,String subtitle){
        LinearLayout c=new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18),dp(16),dp(18),dp(14));
        c.setBackground(glassBg(
            new int[]{0xF20E2A42,0xE6081B2E},24));
        c.setElevation(dp(4));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,dp(14),0,0); c.setLayoutParams(lp);
        parent.addView(c);
        LinearLayout head=new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        View accent=new View(this);
        accent.setBackground(glassBg(
            new int[]{0xFF5AC8F0,0xFF12809E},3));
        LinearLayout.LayoutParams accLp=new LinearLayout.LayoutParams(dp(4),dp(20));
        accLp.setMargins(0,0,dp(10),0); accent.setLayoutParams(accLp);
        head.addView(accent);
        head.addView(text(title,18,true));
        head.setPadding(0,0,0,dp(8)); c.addView(head);
        if(subtitle!=null){
            TextView st=text(subtitle,13,false);
            st.setTextColor(0xFF9FC6DE); st.setPadding(0,0,0,dp(8)); c.addView(st);
        }
        return c;
    }
    private TextView button(String label,View.OnClickListener click){
        TextView b=text(label,15,false); b.setGravity(Gravity.CENTER_VERTICAL);
        b.setMinHeight(dp(56)); b.setPadding(dp(16),dp(13),dp(16),dp(13));
        b.setBackground(glassBg(new int[]{0xCC123A56,0x990A2438},16));
        b.setClickable(true); b.setFocusable(true);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,dp(4),0,dp(4)); b.setLayoutParams(lp);
        b.setOnClickListener(click); return b;
    }
    private void toast(String s){
        if(!activityAlive())return; // callback async telat
        if(toastInstance!=null)toastInstance.cancel();
        toastInstance=Toast.makeText(this,s,Toast.LENGTH_SHORT);
        toastInstance.show();
    }
}
