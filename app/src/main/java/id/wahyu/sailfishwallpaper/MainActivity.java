package id.wahyu.sailfishwallpaper;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Pratinjau + tombol pasang live wallpaper di sistem UI vivo.
 *  Tidak perlu jadi launcher: wallpaper hidup jalan di launcher bawaan. */
public final class MainActivity extends Activity {
    private PreviewView preview; private TextView info; private TextView phaseInfo; private TextView sliderLabel; private long lastTap=0;
    private double previewHour=-1; private SeekBar timeSlider; private boolean sliderFromUser=true;
    // ===== v2.0 simulasi pratinjau: negara, cuaca, fase bulan, gerak =====
    private String simCountry=null; private int simWeather=-999; private int simCloud=-999;
    private double simTemp=0; private double simMoon=-1; private boolean simPlaying=false;
    private int simPlane=0; private String lockCountry=null; private TextView guide;
    private TextView playButton; private final List<TextView> simChips=new ArrayList<>();
    private boolean simActive(){return simCountry!=null||simWeather!=-999||simMoon>=0||simPlane!=0;}
    private final Handler handler=new Handler(Looper.getMainLooper());
    private int tickCount=0;
    private final Runnable tick=new Runnable(){ public void run(){
        if(simPlaying){ // gerak asli dipercepat: 1 hari = 60 detik
            Calendar c0=Calendar.getInstance();
            double nowH=c0.get(Calendar.HOUR_OF_DAY)+c0.get(Calendar.MINUTE)/60.0;
            previewHour=((previewHour>=0?previewHour:nowH)+0.02)%24.0;
            if(timeSlider!=null)timeSlider.setProgress((int)(previewHour*60));
            if((tickCount%10)==0)updateInfo();
        }
        if(preview!=null)preview.invalidate();
        if((tickCount++%20)==0){updateInfo(); Weather.refreshAsync(MainActivity.this,()->runOnUiThread(()->{updateInfo();preview.invalidate();}));}
        handler.postDelayed(this,50); }};
    private final class PreviewView extends View {
        private final SceneRenderer renderer=new SceneRenderer(MainActivity.this);
        private final List<SceneRenderer.Ripple> ripples=new ArrayList<>();
        PreviewView(Context c){super(c);}
        @Override protected void onMeasure(int wSpec,int hSpec){
            int w=MeasureSpec.getSize(wSpec);
            // rasio layar HP asli agar lingkaran ambience tidak jadi raksasa
            setMeasuredDimension(w,(int)(w*2.05f));
        }
        @Override protected void onDraw(Canvas c){
            long now=System.currentTimeMillis();
            ripples.removeIf(r->now-r.at>950);
            renderer.setSimulation(simCountry,simWeather==-999?-999:simCloud,simMoon,simPlane);
            int code=simWeather!=-999?simWeather:Weather.code(MainActivity.this);
            double temp=simWeather!=-999?simTemp:Weather.temp(MainActivity.this);
            String place=simCountry!=null?Weather.landscapeLabel(simCountry)
                :Weather.place(MainActivity.this);
            String mode=simActive()?"auto":Weather.mode(MainActivity.this);
            renderer.draw(c,getWidth(),getHeight(),now,code,temp,place,0.5f,ripples,true,mode,previewHour);
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN){
                long t=System.currentTimeMillis();
                if(t-lastTap<350){ previewHour=-1; if(timeSlider!=null)timeSlider.setProgress(0);
                    updateInfo(); toast("Waktu asli"); }
                lastTap=t;
            }
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN
                    ||e.getActionMasked()==MotionEvent.ACTION_MOVE){
                SceneRenderer.Ripple r=new SceneRenderer.Ripple();
                r.x=e.getX(); r.y=e.getY(); r.at=System.currentTimeMillis();
                ripples.add(r); while(ripples.size()>14)ripples.remove(0);
                invalidate(); return true;
            }
            return super.onTouchEvent(e);
        }
    }
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        LinearLayout col=new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(0xFF03101F); col.setPadding(dp(22),dp(28),dp(22),dp(22));
        TextView title=text("Sailfish Live Wallpaper v2.5",28,true); col.addView(title);
        TextView sub=text("Lanskap khas penuh mengikuti negaramu, awan tipis "
            +"elegan, bintang malam jelas bergeser mengikuti jam, burung "
            +"pagi dan sore, kapal berlayar sangat pelan "
            +"bolak-balik di lanskap berair (jung Ha Long, layar merah "
            +"Hong Kong, kapal Singapura), pesawat asli di sekitarmu sesekali melintas "
            +"(radar OpenSky), matahari tertutup saat mendung, bentuk "
            +"bulan sesuai tanggal. Ada simulasi negara, cuaca, bulan, "
            +"dan pesawat, plus kunci lanskap manual. Semuanya sangat "
            +"perlahan dan berjalan di latar tanpa refresh. Sentuh "
            +"untuk riak.",14,false);
        sub.setPadding(0,dp(8),0,dp(14)); col.addView(sub);
        preview=new PreviewView(this);
        col.addView(preview,new LinearLayout.LayoutParams(-1,-2));
        info=text("",14,false); info.setPadding(0,dp(14),0,dp(8)); col.addView(info);
        phaseInfo=text("",14,true); phaseInfo.setPadding(0,dp(2),0,dp(6)); col.addView(phaseInfo);
        sliderLabel=text("Waktu pratinjau — geser untuk melihat jam lain · ketuk dua kali gambar untuk waktu asli",13,false);
        col.addView(sliderLabel);
        timeSlider=new SeekBar(this); timeSlider.setMax(1439);
        timeSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar sb,int prog,boolean fromUser){
                if(fromUser){ previewHour=prog/60.0; preview.invalidate(); updateInfo(); } }
            public void onStartTrackingTouch(SeekBar sb){}
            public void onStopTrackingTouch(SeekBar sb){}
        });
        col.addView(timeSlider);
        // ===== Simulasi v2.0 =====
        TextView simTitle=text("Simulasi — jika di negara ini, cuaca ini, bulan ini",16,true);
        simTitle.setPadding(0,dp(16),0,dp(4)); col.addView(simTitle);
        TextView simNote=text("Simulasi hanya pratinjau di aplikasi ini; wallpaper "
            +"tetap mengikuti lokasi, cuaca, dan fase bulan aslimu. Gerak "
            +"matahari, bulan, dan bintang mengikuti pergerakan aslinya "
            +"(busur terbit-terbenam setempat + bintang bergeser per jam). "
            +"Geser waktu atau putar geraknya, coba malam untuk bintang.",13,false);
        simNote.setPadding(0,0,0,dp(8)); col.addView(simNote);
        col.addView(text("Negara / lanskap",14,true));
        col.addView(chipRow(new String[][]{
            {"Asli",""},{"Korea","KR"},{"Jepang","JP"},{"Jateng","ID-JTG"},
            {"Jakarta","ID-JKT"},{"Jabar","ID-JBR"},{"Yogya","ID-YGY"},
            {"Jatim","ID-JTM"},{"Indonesia","ID"},{"Singapura","SG"},
            {"Vietnam","VN"},{"Kamboja","KH"},{"Thailand","TH"},
            {"Malaysia","MY"},{"Hong Kong","HK"},{"China","CN"},
            {"Taiwan","TW"},{"Filipina","PH"},{"Mercusuar","OTHER"}},"country"));
        col.addView(text("Cuaca",14,true));
        col.addView(chipRow(new String[][]{
            {"Asli",""},{"Cerah","0:5:24"},{"Berawan","2:45:18"},
            {"Mendung","3:92:14"},{"Gerimis","51:85:10"},{"Hujan","61:95:12"},
            {"Salju","71:88:-1"},{"Kabut","45:90:6"},{"Badai","95:98:16"}},"weather"));
        col.addView(text("Bulan",14,true));
        col.addView(chipRow(new String[][]{
            {"Asli",""},{"Baru","0"},{"Sabit awal","0.12"},{"Kuartal","0.25"},
            {"Cembung","0.38"},{"Purnama terang","0.5"},{"Sabit akhir","0.88"}},"moon"));
        col.addView(text("Pesawat melintas (radar asli OpenSky)",14,true));
        col.addView(chipRow(new String[][]{
            {"Radar asli","0"},{"Simulasi melintas","1"},{"Tidak ada","2"}},"plane"));
        col.addView(text("Waktu & gerak asli",14,true));
        col.addView(chipRow(new String[][]{
            {"Fajar","6"},{"Pagi","9"},{"Siang","12"},{"Sore","16"},
            {"Senja","17.5"},{"Malam","21"},{"Tengah malam","0"}},"hour"));
        playButton=button("\u25b6 Putar gerak matahari \u00b7 bulan \u00b7 bintang",v->{
            simPlaying=!simPlaying;
            playButton.setText(simPlaying
                ?"\u23f8 Jeda gerak (1 hari = 60 detik)"
                :"\u25b6 Putar gerak matahari \u00b7 bulan \u00b7 bintang");
            if(simPlaying&&previewHour<0){
                Calendar c0=Calendar.getInstance();
                previewHour=c0.get(Calendar.HOUR_OF_DAY)+c0.get(Calendar.MINUTE)/60.0;
            }
            preview.invalidate(); updateInfo();
        });
        col.addView(playButton);
        col.addView(button("Reset simulasi & waktu asli",v->{
            simCountry=null; simWeather=-999; simCloud=-999; simMoon=-1; simPlane=0;
            simPlaying=false; previewHour=-1;
            if(timeSlider!=null)timeSlider.setProgress(0);
            if(playButton!=null)playButton.setText("\u25b6 Putar gerak matahari \u00b7 bulan \u00b7 bintang");
            refreshSimChips(); preview.invalidate(); updateInfo();
            toast("Simulasi direset — kembali asli");
        }));
        // ===== Kunci lanskap manual (spesifikasi v2.0 \u00a74) =====
        lockCountry=Weather.lockedLandscape(this);
        TextView lockTitle=text("Kunci lanskap wallpaper",16,true);
        lockTitle.setPadding(0,dp(16),0,dp(4)); col.addView(lockTitle);
        TextView lockNote=text("Biasanya lanskap mengikuti GPS aslimu. "
            +"Kunci satu negara bila mau wallpaper selalu lanskap itu; "
            +"cuaca, matahari, bulan, bintang, dan pesawat tetap asli "
            +"mengikuti tempatmu. Simulasi di atas tidak mengubah kunci ini.",13,false);
        lockNote.setPadding(0,0,0,dp(8)); col.addView(lockNote);
        col.addView(chipRow(new String[][]{
            {"GPS asli",""},{"Korea","KR"},{"Jepang","JP"},{"Jateng","ID-JTG"},
            {"Jakarta","ID-JKT"},{"Jabar","ID-JBR"},{"Yogya","ID-YGY"},
            {"Jatim","ID-JTM"},{"Indonesia","ID"},{"Singapura","SG"},
            {"Vietnam","VN"},{"Kamboja","KH"},{"Thailand","TH"},
            {"Malaysia","MY"},{"Hong Kong","HK"},{"China","CN"},
            {"Taiwan","TW"},{"Filipina","PH"},{"Mercusuar","OTHER"}},"lock"));
        TextView pick=text("Ambience",14,true);
        pick.setPadding(0,dp(6),0,dp(6)); col.addView(pick);
        String[][] modes={{"Hidup Otomatis — satu gambar, matahari & bulan berjalan","auto"},
            {"Water","element-water.jpg"},{"Earth","element-earth.jpg"},
            {"Air","element-air.jpg"},{"Fire","element-fire.jpg"},
            {"Water Senja","element-water-senja.jpg"},
            {"Earth Pagi","element-earth-pagi.jpg"},
            {"Air Senja","element-air-senja.jpg"},
            {"Fire Malam","element-fire-malam.jpg"},
            {"Aurora","aurora.jpg"},{"Baltic Sunset","baltic-sunset.jpg"},
            {"Sailfish Deep","sailfish-deep.jpg"},{"Midnight Fjord","midnight-fjord.jpg"},
            {"Indigo Rain","indigo-rain.jpg"},{"Snow Light","snow-light.jpg"},
            {"Lagoon","lagoon.jpg"},{"Nordic Pine","nordic-pine.jpg"},
            {"Ocean Glass","ocean-glass.jpg"},{"Violet Mist","violet-mist.jpg"},
            {"Amber Dusk","amber-dusk.jpg"},{"Ember Night","ember-night.jpg"},
            {"Copper Night","copper-night.jpg"},{"Mint Frost","mint-frost.jpg"},
            {"Baltic Ice","baltic-ice.jpg"},{"Graphite","graphite.jpg"}};
        for(String[] md:modes){
            final String file=md[1];
            col.addView(button((Weather.mode(this).equals(file)?"● ":"○ ")+md[0],v->{
                Weather.setMode(MainActivity.this,file); preview.invalidate();
                toast("Ambience: "+md[0]); recreate();
            }));
        }
        col.addView(button("Pasang jadi wallpaper hidup",v->{
            Intent i=new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
            i.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                new ComponentName(this,SailfishWallpaperService.class));
            try{ startActivity(i); }
            catch(Throwable t){
                try{ startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)); }
                catch(Throwable t2){ toast("Buka Pengaturan vivo → Wallpaper → Wallpaper hidup → Sailfish"); }
            }
        }));
        col.addView(button("Daftar wallpaper hidup",v->{
            try{ startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)); }
            catch(Throwable t){ toast("Buka Pengaturan vivo → Wallpaper → Wallpaper hidup"); }
        }));
        col.addView(button("Perbarui lokasi & cuaca",v->{
            getSharedPreferences("sailfish_wallpaper",MODE_PRIVATE).edit().putLong("at",0).putLong("flightTryAt",0).apply();
            Weather.refreshAsync(this,()->runOnUiThread(()->{updateInfo();preview.invalidate();
                toast("Cuaca & radar pesawat diperbarui");}));
            toast("Memuat lokasi & cuaca setempat…");
        }));
        col.addView(button("Aktifkan update latar",v->{
            LiveScheduler.schedule(this);
            if(!LiveScheduler.exactAlarmAllowed(this)){
                try{ startActivity(new Intent(
                    android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    android.net.Uri.parse("package:"+getPackageName())));
                    toast("Izinkan alarm tepat agar siklus berubah tiap menit"); return;
                }catch(Throwable ignored){}
            }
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
            toast("Update latar belakang aktif");
        }));
        TextView tahap=text("Tahap 1-5 aktif: langit & fase bulan asli, "
            +"cuaca slow Open-Meteo, lanskap 16 wilayah + kunci manual, "
            +"radar pesawat OpenSky, izin & jalan latar tanpa refresh.",13,false);
        tahap.setPadding(0,dp(14),0,0); col.addView(tahap);
        TextView guideTitle=text("Panduan latar OriginOS (vivo)",16,true);
        guideTitle.setPadding(0,dp(18),0,dp(6)); col.addView(guideTitle);
        guide=text(guideStatus(),13,false);
        guide.setPadding(0,0,0,dp(8)); col.addView(guide);
        col.addView(button("1 · Izinkan lokasi selalu",v->{
            if(!Weather.hasLocationPermission(this)){
                requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION},805);
                toast("Izinkan lokasi dulu, lalu ketuk lagi untuk \u201cselalu\u201d");
            }else if(android.os.Build.VERSION.SDK_INT>=29
                    &&!Weather.hasBackgroundLocation(this)){
                requestPermissions(new String[]{
                    android.Manifest.permission.ACCESS_BACKGROUND_LOCATION},806);
                toast("Pilih \u201cIzinkan sepanjang waktu\u201d agar pindah negara terdeteksi");
            }else toast("Lokasi selalu sudah aktif \u2713");
        }));
        col.addView(button("2 · Baterai tanpa batas",v->{
            try{
                PowerManager pm=(PowerManager)getSystemService(POWER_SERVICE);
                if(pm!=null&&pm.isIgnoringBatteryOptimizations(getPackageName()))
                    toast("Baterai sudah tanpa batas \u2713");
                else startActivity(new Intent(
                    android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    android.net.Uri.parse("package:"+getPackageName())));
            }catch(Throwable t){ openAppSettings(); }
        }));
        col.addView(button("3 · Auto-start / jalan di latar (vivo)",v->openAutoStart()));
        col.addView(button("4 · Alarm tepat tiap menit",v->{
            LiveScheduler.schedule(this);
            if(LiveScheduler.exactAlarmAllowed(this))toast("Alarm tepat sudah aktif \u2713");
            else try{ startActivity(new Intent(
                    android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    android.net.Uri.parse("package:"+getPackageName())));
                }catch(Throwable t){ openAppSettings(); }
        }));
        col.addView(button("5 · Terapkan jadi wallpaper hidup",v->{
            Intent i=new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
            i.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                new ComponentName(this,SailfishWallpaperService.class));
            try{ startActivity(i); }
            catch(Throwable t){
                try{ startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)); }
                catch(Throwable t2){ toast("Buka Pengaturan vivo \u2192 Wallpaper \u2192 Wallpaper hidup \u2192 Sailfish"); }
            }
        }));
        TextView note=text("Di vivo, terapkan untuk Layar utama "
            +"(dan Layar kunci bila mau).",12,false);
        note.setPadding(0,dp(14),0,0); col.addView(note);
        ScrollView sv=new ScrollView(this); sv.addView(col); setContentView(sv);
        LiveScheduler.schedule(this);
        Weather.refreshAsync(this,()->runOnUiThread(()->{updateInfo();preview.invalidate();}));
        updateInfo();
        if(!Weather.hasLocationPermission(this))
            requestPermissions(new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.ACCESS_COARSE_LOCATION},805);
    }
    @Override public void onRequestPermissionsResult(int req,String[] perms,int[] res){
        super.onRequestPermissionsResult(req,perms,res);
        if(req==806){
            toast(Weather.hasBackgroundLocation(this)
                ?"Lokasi selalu aktif \u2014 pindah negara terdeteksi di latar"
                :"Lokasi latar belum diizinkan; wallpaper tetap jalan dari lokasi terakhir");
            Weather.refreshAsync(this,()->runOnUiThread(()->{updateInfo();preview.invalidate();}));
        }
        if(req==805){
            getSharedPreferences("sailfish_wallpaper",MODE_PRIVATE).edit().putLong("at",0).apply();
            Weather.refreshAsync(this,()->runOnUiThread(()->{updateInfo();preview.invalidate();
                toast(Weather.hasLocationPermission(this)
                    ?"Lokasi aktif — wallpaper mengikuti tempatmu"
                    :"Tanpa izin lokasi: cadangan Daeso · Eumseong");}));
        }
    }
    @Override protected void onResume(){super.onResume();LiveScheduler.schedule(this);handler.removeCallbacks(tick);handler.post(tick);}
    @Override protected void onPause(){handler.removeCallbacks(tick);super.onPause();}
    private void updateInfo(){
        if(guide!=null)guide.setText(guideStatus());
        if(info==null)return;
        Calendar cal=Calendar.getInstance(); // jam setempat
        double lat=Weather.lat(this), lon=Weather.lon(this);
        double[] st=SceneRenderer.sunTimes(cal,lat,lon);
        int sr=Weather.sunriseMin(this), ss=Weather.sunsetMin(this);
        if(sr>0&&ss>sr){ st[0]=sr/60.0; st[1]=ss/60.0; }
        info.setText(String.format(Locale.ROOT,
            "%s · %s %.0f° · %s\nTerbit %02d:%02d · Terbenam %02d:%02d%s",
            Weather.place(this),SceneRenderer.label(Weather.code(this)),Weather.temp(this),
            Weather.seasonLabel(lat,cal.get(Calendar.MONTH)+1),
            (int)st[0],(int)((st[0]%1)*60),(int)st[1],(int)((st[1]%1)*60),
            Weather.hasFix(this)?"":" · lokasi cadangan")
            +(Weather.cloudCover(this)>=0
                ?"\nAwan "+Weather.cloudCover(this)+"% · cuaca "+Weather.weatherSource(this)
                :""));
        if(phaseInfo!=null){
            double hour=previewHour>=0?previewHour:
                cal.get(Calendar.HOUR_OF_DAY)+cal.get(Calendar.MINUTE)/60.0;
            long lt=LiveScheduler.lastTick(this);
            String tickStr=lt>0?String.format(Locale.ROOT,"%02d:%02d",
                new Date(lt).getHours(),new Date(lt).getMinutes())
                :"—";
            double mf=simMoon>=0?simMoon
                :SceneRenderer.moonPhaseFraction(System.currentTimeMillis());
            phaseInfo.setText(SceneRenderer.phaseName(hour,st[0],st[1])
                +" · "+SceneRenderer.moonPhaseNameFrac(mf)
                +" "+Math.round((1-Math.cos(2*Math.PI*mf))/2*100)+"%"
                +" · "+Weather.landscapeLabel(simCountry!=null?simCountry:Weather.countryKey(this))
                +(simWeather!=-999?" · "+SceneRenderer.label(simWeather):"")
                +(simPlane==1?" · \u2708 simulasi"
                    :simPlane==0&&Weather.flightFresh(this)
                        ?" · \u2708 "+Weather.flightCallsign(this):"")
                +(lockCountry!=null&&simCountry==null?" · lanskap terkunci":"")
                +(simActive()?" · SIMULASI":previewHour>=0?" · pratinjau":"")
                +" · update "+tickStr);
        }
    }
    private String guideStatus(){
        PowerManager pm=(PowerManager)getSystemService(POWER_SERVICE);
        boolean batt=pm!=null&&pm.isIgnoringBatteryOptimizations(getPackageName());
        return (Weather.hasBackgroundLocation(this)?"\u2713":"\u25cb")
            +" Lokasi selalu (pindah negara terdeteksi di latar)\n"
            +(batt?"\u2713":"\u25cb")+" Baterai tanpa batas (OriginOS tidak menghentikan)\n"
            +"\u25cb Auto-start / Background Running di pengaturan vivo\n"
            +(LiveScheduler.exactAlarmAllowed(this)?"\u2713":"\u25cb")
            +" Alarm tepat (siklus segar tiap menit, pola Bus Radar)";
    }
    private void openAppSettings(){
        try{ startActivity(new Intent(
            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            android.net.Uri.parse("package:"+getPackageName())));
        }catch(Throwable ignored){ toast("Buka Pengaturan \u2192 Aplikasi \u2192 Sailfish Live Wallpaper"); }
    }
    /** Layar auto-start OriginOS/iQOO; nama komponen beda antar versi,
     *  dicoba berurutan, cadangan terakhir Info aplikasi. */
    private void openAutoStart(){
        String[][] targets={
            {"com.vivo.permissionmanager","com.vivo.permissionmanager.activity.BgStartUpManagerActivity"},
            {"com.iqoo.secure","com.iqoo.secure.safeguard.PurviewTabActivity"},
            {"com.vivo.permissionmanager","com.vivo.permissionmanager.activity.PurviewTabActivity"},
            {"com.iqoo.secure","com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"}};
        for(String[] t:targets){
            try{
                Intent i=new Intent(); i.setComponent(new ComponentName(t[0],t[1]));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i);
                toast("Nyalakan Auto-start / Background Running untuk Sailfish");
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
        hsv.setHorizontalScrollBarEnabled(false); hsv.addView(row);
        refreshSimChips();
        return hsv;
    }
    private void applySim(String group,String value,String label){
        switch(group){
            case "country":
                simCountry=value.isEmpty()?null:value;
                toast(value.isEmpty()?"Negara asli":"Simulasi: "+label);
                break;
            case "weather":
                if(value.isEmpty()){ simWeather=-999; simCloud=-999; }
                else{
                    String[] f=value.split(":");
                    simWeather=Integer.parseInt(f[0]);
                    simCloud=Integer.parseInt(f[1]);
                    simTemp=Double.parseDouble(f[2]);
                }
                toast(value.isEmpty()?"Cuaca asli":"Simulasi cuaca: "+label);
                break;
            case "moon":
                simMoon=value.isEmpty()?-1:Double.parseDouble(value);
                toast(value.isEmpty()?"Fase bulan asli":"Simulasi bulan: "+label);
                break;
            case "plane":
                simPlane=Integer.parseInt(value);
                toast(simPlane==0?"Pesawat: radar asli OpenSky"
                    :simPlane==1?"Simulasi pesawat melintas":"Pesawat disembunyikan");
                break;
            case "lock":
                lockCountry=value.isEmpty()?null:value;
                Weather.setLockedLandscape(MainActivity.this,lockCountry);
                toast(lockCountry==null?"Lanskap mengikuti GPS asli"
                    :"Lanskap dikunci: "+label);
                break;
            case "hour":
                previewHour=Double.parseDouble(value);
                if(timeSlider!=null)timeSlider.setProgress((int)(previewHour*60));
                toast("Waktu pratinjau: "+label);
                break;
        }
        refreshSimChips(); preview.invalidate(); updateInfo();
    }
    private void refreshSimChips(){
        for(TextView chip:simChips){
            String tag=(String)chip.getTag();
            int sep=tag.indexOf(':');
            String group=tag.substring(0,sep), value=tag.substring(sep+1);
            boolean sel;
            switch(group){
                case "country": sel=value.equals(simCountry==null?"":simCountry); break;
                case "weather": sel=simWeather==-999?value.isEmpty()
                    :value.startsWith(simWeather+":"); break;
                case "moon": sel=simMoon<0?value.isEmpty()
                    :!value.isEmpty()&&Math.abs(Double.parseDouble(value)-simMoon)<0.001; break;
                case "plane": sel=value.equals(String.valueOf(simPlane)); break;
                case "lock": sel=value.equals(lockCountry==null?"":lockCountry); break;
                default: sel=false;
            }
            android.graphics.drawable.GradientDrawable g=
                new android.graphics.drawable.GradientDrawable();
            g.setColor(sel?0xFF0E5A7A:0x660A2A52);
            g.setCornerRadius(dp(18)); g.setStroke(dp(1),sel?0xFF8FE3FF:0xFF5AC8F0);
            chip.setBackground(g);
            chip.setTextColor(sel?Color.WHITE:0xFFD6EAF5);
        }
    }
    private int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private TextView text(String s,int sp,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);
        t.setTextColor(Color.WHITE);t.setTypeface(Typeface.create(
            bold?"sans-serif":"sans-serif-light",bold?Typeface.BOLD:Typeface.NORMAL));
        return t;
    }
    private TextView button(String label,View.OnClickListener click){
        TextView b=text(label,15,false); b.setGravity(Gravity.CENTER_VERTICAL);
        b.setMinHeight(dp(54)); b.setPadding(dp(16),dp(13),dp(16),dp(13));
        android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();
        g.setColor(0x660A2A52); g.setCornerRadius(dp(2)); g.setStroke(dp(1),0xFF5AC8F0);
        b.setBackground(g); b.setClickable(true); b.setFocusable(true);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,dp(4),0,dp(4)); b.setLayoutParams(lp);
        b.setOnClickListener(click); return b;
    }
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
}
