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
    private PreviewView preview; private TextView info; private TextView phaseInfo; private TextView livePanel; private TextView sliderLabel; private long lastTap=0;
    private double previewHour=-1; private SeekBar timeSlider; private boolean sliderFromUser=true;
    // ===== v2.0 simulasi pratinjau: negara, cuaca, fase bulan, gerak =====
    private String simCountry=null; private int simWeather=-999; private int simCloud=-999;
    private boolean simKasagumo=false;
    private boolean simAfterRain=false; // v3.4.8
    private double simTemp=0; private double simMoon=-1; private boolean simPlaying=false;
    private int simPlane=0; private String simSeason=null; private String lockCountry=null; private TextView guide;
    private TextView playButton; private TextView simStatus; private final List<TextView> simChips=new ArrayList<>();
    private boolean simActive(){return simCountry!=null||simWeather!=-999||simMoon>=0||simPlane!=0;}
    private final Handler handler=new Handler(Looper.getMainLooper());
    private int tickCount=0;
    // v3.6.0 audit: callback Choreographer yang sudah antre dulu
    // tetap mem-post tick sesudah onPause (loop pratinjau jalan
    // terus di latar + rantai ganda tiap onResume). Flag running
    // + satu FrameCallback yang bisa dilepas menutupnya.
    private boolean tickRunning=false;
    private final Choreographer.FrameCallback tickFrame=new Choreographer.FrameCallback(){
        public void doFrame(long t){ if(tickRunning)handler.post(tick); } };
    private final Runnable tick=new Runnable(){ public void run(){
        if(!tickRunning)return;
        if(simPlaying){ // gerak asli dipercepat: 1 hari = 60 detik
            Calendar c0=Calendar.getInstance();
            double nowH=c0.get(Calendar.HOUR_OF_DAY)+c0.get(Calendar.MINUTE)/60.0;
            previewHour=((previewHour>=0?previewHour:nowH)+0.02)%24.0;
            if(timeSlider!=null)timeSlider.setProgress((int)(previewHour*60));
            if((tickCount%10)==0)updateInfo();
        }
        if(preview!=null)preview.invalidate();
        if((tickCount++%20)==0){updateInfo(); Weather.refreshAsync(MainActivity.this,()->runOnUiThread(()->{updateInfo();preview.invalidate();}));}
        Choreographer.getInstance().postFrameCallback(tickFrame); }}; // v3.0.7 pratinjau vsync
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
            renderer.setSimulation(simCountry,simWeather==-999?-999:simCloud,simMoon,simPlane,simSeason);
            renderer.setSimKasagumo(simKasagumo);
            renderer.setSimAfterRain(simAfterRain);
            int code=simWeather!=-999?simWeather:Weather.code(MainActivity.this);
            double temp=Weather.temp(MainActivity.this); // suhu konsisten asli
            String place=simCountry!=null?Weather.landscapeLabel(simCountry)
                :Weather.place(MainActivity.this);
            String mode=simActive()?"auto":Weather.mode(MainActivity.this);
            renderer.draw(c,getWidth(),getHeight(),now,code,temp,place,0.5f,ripples,true,mode,previewHour);
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN){
                long t=System.currentTimeMillis();
                if(t-lastTap<350){ previewHour=-1; if(timeSlider!=null){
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
        LiveEngine.restoreSettingsIfNeeded(this); // v3.5.4 pengaturan tersimpan
        LinearLayout col=new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(0xFF03101F); col.setPadding(dp(22),dp(28),dp(22),dp(22));
        TextView title=text("Sailfish Live Wallpaper v3.6.5",28,true); col.addView(title);
        TextView sub=text("Tiga lanskap Sailfish OS: Korea, Jepang, Mercusuar. "
            +"Ambience Water, Earth, Air, Fire, gradasi grain, siluet, "
            +"lingkaran matahari dan bulan Sailfish, bintang malam jelas, "
            +"cuaca asli, pesawat per negara lanskap, kapal sangat pelan, "
            +"musim dan hari besar Korea/Jepang, panel koordinat astronomi. "
            +"Simulasi dan kunci lanskap tiga ini.",14,false);
        sub.setPadding(0,dp(8),0,dp(14)); col.addView(sub);
        TextView credits=text("Aset vektor lisensi terbuka: ranting sakura, "
            +"torii, magpie, blekok, camar, mercusuar, kapal & "
            +"kuntum sakura & lentera batu CC0 (FreeSVG/OpenClipart); siluet "
            +"Bukhansan digambar ulang dari referensi foto CC0 Jo Hanshin "
            +"(Wikimedia Commons); Fuji "
            +"Fluent Emoji MIT (Microsoft). Tokyo Tower & Namsan gambar sendiri. "
            +"Detail: assets/sprites/LICENSES.txt.",12,false);
        credits.setPadding(0,0,0,dp(10)); col.addView(credits);
        preview=new PreviewView(this);
        col.addView(preview,new LinearLayout.LayoutParams(-1,-2));
        info=text("",14,false); info.setPadding(0,dp(14),0,dp(8)); col.addView(info);
        phaseInfo=text("",14,true); phaseInfo.setPadding(0,dp(2),0,dp(6)); col.addView(phaseInfo);
        TextView liveTitle=text("Panel status data live \u00b7 super detail v3.6.5",16,true);
        liveTitle.setPadding(0,dp(10),0,dp(2)); col.addView(liveTitle);
        livePanel=text("",14,false); livePanel.setPadding(0,0,0,dp(8)); col.addView(livePanel);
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
        // ===== v3.6.5 panel simulasi rapi: kartu berkelompok
        // dengan ringkasan pilihan aktif di atasnya =====
        LinearLayout simCard=new LinearLayout(this);
        simCard.setOrientation(LinearLayout.VERTICAL);
        simCard.setPadding(dp(16),dp(14),dp(16),dp(10));
        android.graphics.drawable.GradientDrawable simBg=
            new android.graphics.drawable.GradientDrawable();
        simBg.setColor(0xFF0A2438); simBg.setCornerRadius(dp(14));
        simBg.setStroke(dp(1),0xFF1E5A7A); simCard.setBackground(simBg);
        LinearLayout.LayoutParams simLp=new LinearLayout.LayoutParams(-1,-2);
        simLp.setMargins(0,dp(16),0,dp(8)); simCard.setLayoutParams(simLp);
        col.addView(simCard);
        TextView simTitle=text("Panel simulasi \u00b7 pratinjau saja",17,true);
        simTitle.setPadding(0,0,0,dp(4)); simCard.addView(simTitle);
        simStatus=text("",13,false);
        simStatus.setTextColor(0xFF8FE3FF);
        simStatus.setPadding(0,0,0,dp(8)); simCard.addView(simStatus);
        TextView simNote=text("Simulasi hanya pratinjau di aplikasi ini; wallpaper "
            +"tetap mengikuti lokasi, cuaca, dan fase bulan aslimu. Gerak "
            +"matahari, bulan, dan bintang mengikuti pergerakan aslinya "
            +"(busur terbit-terbenam setempat + bintang bergeser per jam). "
            +"Geser waktu atau putar geraknya, coba malam untuk bintang.",13,false);
        simNote.setPadding(0,0,0,dp(8)); simCard.addView(simNote);
        simCard.addView(text("Negara / lanskap",14,true));
        simCard.addView(chipRow(new String[][]{{"Asli",""},{"Korea","KR"},{"Jepang","JP"},{"Mercusuar","OTHER"}},"country"));
        simCard.addView(text("Cuaca",14,true));
        simCard.addView(chipRow(new String[][]{
            {"Asli",""},{"Cerah","0:5:24"},{"Berawan","2:45:18"},
            {"Mendung","3:92:14"},{"Kasagumo Fuji","2:65:18:1"},{"Embun pagi","2:40:18:0:1"},
            {"Gerimis","51:85:10"},{"Hujan","61:95:12"},
            {"Salju","71:88:-1"},{"Kabut","45:90:6"},{"Badai","95:98:16"}},"weather"));
        simCard.addView(text("Bulan",14,true));
        simCard.addView(chipRow(new String[][]{
            {"Asli",""},{"Baru","0"},{"Sabit awal","0.12"},{"Kuartal","0.25"},
            {"Cembung","0.38"},{"Purnama terang","0.5"},{"Sabit akhir","0.88"}},"moon"));
        simCard.addView(text("Musim",14,true));
        simCard.addView(chipRow(new String[][]{
            {"Asli",""},{"Semi","spring"},{"Panas","summer"},{"Gugur","autumn"},
            {"Dingin","winter"},{"Hujan","rainy"},{"Kemarau","dry"}},"season"));
        simCard.addView(text("Pesawat melintas (radar asli OpenSky)",14,true));
        simCard.addView(chipRow(new String[][]{
            {"Radar asli","0"},{"Simulasi melintas","1"},{"Tidak ada","2"},{"Roket & heli","3"}},"plane"));
        simCard.addView(text("Waktu & gerak asli",14,true));
        simCard.addView(chipRow(new String[][]{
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
        simCard.addView(playButton);
        simCard.addView(button("Reset simulasi & waktu asli",v->{
            simCountry=null; simWeather=-999; simCloud=-999; simMoon=-1; simPlane=0; simSeason=null; simKasagumo=false; simAfterRain=false;
            simPlaying=false; previewHour=-1;
            if(timeSlider!=null){ Calendar cc=Calendar.getInstance();
                timeSlider.setProgress(cc.get(Calendar.HOUR_OF_DAY)*60+cc.get(Calendar.MINUTE)); }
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
            +"cuaca, matahari, bulan, bintang asli; pesawat mengikuti negara lanskap "
            +"mengikuti tempatmu. Simulasi di atas tidak mengubah kunci ini.",13,false);
        lockNote.setPadding(0,0,0,dp(8)); col.addView(lockNote);
        col.addView(chipRow(new String[][]{{"GPS asli",""},{"Korea","KR"},{"Jepang","JP"},{"Mercusuar","OTHER"}},"lock"));
        final TextView dimLabel=text("Peneduh keterbacaan ikon: "
            +Weather.dimPercent(this)+"%",14,true);
        dimLabel.setPadding(0,dp(10),0,dp(4)); col.addView(dimLabel);
        SeekBar dimSlider=new SeekBar(this); dimSlider.setMax(25);
        dimSlider.setProgress(Weather.dimPercent(this));
        dimSlider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar sb,int prog,boolean fromUser){
                if(fromUser){ Weather.setDimPercent(MainActivity.this,prog);
                    dimLabel.setText("Peneduh keterbacaan ikon: "+prog+"%");
                    preview.invalidate(); } }
            public void onStartTrackingTouch(SeekBar sb){}
            public void onStopTrackingTouch(SeekBar sb){}
        });
        col.addView(dimSlider);
        TextView pick=text("Ambience",14,true);
        pick.setPadding(0,dp(6),0,dp(6)); col.addView(pick);
        String[][] modes={{"Hidup Otomatis — satu gambar, matahari & bulan berjalan","auto"},
            {"Water","element-water.jpg"},{"Earth","element-earth.jpg"},
            {"Air","element-air.jpg"},{"Fire","element-fire.jpg"},
            {"Water Senja","element-water-senja.jpg"},
            {"Earth Pagi","element-earth-pagi.jpg"},
            {"Air Senja","element-air-senja.jpg"},
            {"Fire Malam","element-fire-malam.jpg"},
            }; // v3.4.9 variasi ambience tambahan dibuang semua
        final List<TextView> modeButtons=new ArrayList<>();
        for(String[] md:modes){
            final String file=md[1], label=md[0];
            TextView mb=button((Weather.mode(this).equals(file)?"● ":"○ ")+label,v->{
                Weather.setMode(MainActivity.this,file); preview.invalidate();
                for(int i=0;i<modes.length;i++)
                    modeButtons.get(i).setText(
                        (modes[i][1].equals(file)?"● ":"○ ")+modes[i][0]);
                toast("Ambience: "+label);
            });
            modeButtons.add(mb); col.addView(mb);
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
            getSharedPreferences("sailfish_wallpaper",MODE_PRIVATE).edit().putLong("at",0).putLong("weatherTryAt",0).putLong("flightTryAt",0).apply();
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
        // v3.5.9 API key opsional pengguna (Prompt 203): disimpan
        // privat di HP ini saja, tidak ditampilkan lagi, kosong =
        // adapter dilewati. Proxy https = key tinggal di backend.
        TextView keyTitle=text("API key opsional (cadangan provider)",16,true);
        keyTitle.setPadding(0,dp(18),0,dp(4)); col.addView(keyTitle);
        col.addView(text("Tanpa key aplikasi tetap jalan penuh "
            +"(Open-Meteo/MET/NOAA/OpenSky/adsb.fi/ISS). Key hanya "
            +"dipakai bila provider utama gagal; tersimpan privat di "
            +"HP ini, tidak dikirim ke mana pun selain providernya. "
            +"Kosongkan + simpan untuk menghapus.",13,false));
        final EditText[] keyFields=new EditText[DataProviders.KEY_IDS.length];
        for(int i=0;i<DataProviders.KEY_IDS.length;i++){
            EditText et=new EditText(this);
            et.setHint(DataProviders.KEY_LABELS[i]+" API key"
                +(DataProviders.apiKey(this,DataProviders.KEY_IDS[i]).isEmpty()
                    ?" (belum diisi)":" (terisi \u2022\u2022\u2022, isi ulang untuk ganti)"));
            et.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                |android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
            et.setTextColor(Color.WHITE); et.setHintTextColor(0xFF9FC6DE);
            keyFields[i]=et; col.addView(et);
        }
        final EditText proxyField=new EditText(this);
        proxyField.setHint("URL proxy https opsional (key di backend/env)");
        proxyField.setText(DataProviders.proxyBase(this));
        proxyField.setTextColor(Color.WHITE); proxyField.setHintTextColor(0xFF9FC6DE);
        col.addView(proxyField);
        col.addView(button("Simpan API key / proxy",v->{
            for(int i=0;i<keyFields.length;i++){
                String v2=keyFields[i].getText().toString().trim();
                if(!v2.isEmpty())DataProviders.saveKey(
                    MainActivity.this,DataProviders.KEY_IDS[i],v2);
                keyFields[i].setText("");
            }
            DataProviders.saveProxyBase(MainActivity.this,
                proxyField.getText().toString());
            toast("Tersimpan privat di HP ini");
            updateInfo();
        }));
        TextView tahap=text("Langit & fase bulan asli, cuaca live "
            +"(Open-Meteo/MET/NOAA/JMA/METAR + cadangan ber-key opsional), 3 lanskap Korea/Jepang/"
            +"Mercusuar + kunci manual, pesawat OpenSky/adsb.fi, hari "
            +"libur Nager.Date, izin & jalan latar tanpa refresh.",13,false);
        tahap.setPadding(0,dp(14),0,0); col.addView(tahap);
        TextView guideTitle=text(guideTitleText(),16,true);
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
        col.addView(button(brandFamily().equals("samsung")
            ?"3 · Baterai & aplikasi tidur (Samsung One UI)"
            :"3 · Auto-start / jalan di latar (vivo OriginOS)",
            v->{ if(brandFamily().equals("samsung"))openSamsungBattery();
                 else openAutoStart(); }));
        col.addView(button("4 · Update latar tiap 15 menit",v->{
            LiveScheduler.schedule(this);
            if(LiveScheduler.exactAlarmAllowed(this))toast("Update latar 15 menit aktif \u2713");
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
        TextView note=text(brandGuideText(),12,false);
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
    @Override protected void onResume(){super.onResume();LiveScheduler.schedule(this);
        handler.removeCallbacks(tick);
        Choreographer.getInstance().removeFrameCallback(tickFrame);
        tickRunning=true; handler.post(tick);}
    @Override protected void onPause(){tickRunning=false;
        handler.removeCallbacks(tick);
        Choreographer.getInstance().removeFrameCallback(tickFrame);
        super.onPause();}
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
                ?" · hujan 1 jam "+String.format(Locale.ROOT,"%.1f",Weather.rainNextHour(this))+" mm":"")
            +"\n"+GeoAstro.panel(System.currentTimeMillis(),cal,lat,lon));
        if(livePanel!=null)livePanel.setText(LiveEngine.statusPanel(this));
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
                +"Sailfish Live Wallpaper \u2192 Baterai \u2192 Tanpa "
                +"batas. Lalu Pengaturan \u2192 Perawatan perangkat "
                +"\u2192 Baterai \u2192 Batas penggunaan latar belakang: "
                +"keluarkan Sailfish dari Aplikasi tidur / tidur nyenyak, "
                +"dan tambahkan ke Aplikasi yang tidak pernah tidur. "
                +"Matikan juga \u201cLetakkan aplikasi tak terpakai ke "
                +"tidur\u201d bila wallpaper berhenti memperbarui."
                +common;
        if(vivoChinaRom())
            return "vivo OriginOS China ROM: iManager \u2192 App manager "
                +"\u2192 Autostart: nyalakan Sailfish. iManager \u2192 "
                +"Battery \u2192 Background power consumption: izinkan "
                +"Sailfish jalan di latar. Pengaturan \u2192 Apps \u2192 "
                +"Sailfish \u2192 Permissions: lokasi selalu, mulai di "
                +"latar, pop-up latar. Kunci Sailfish di layar aplikasi "
                +"terbaru (geser turun / ikon gembok) agar tidak dibersihkan."
                +common;
        if(brandFamily().equals("vivo"))
            return "vivo OriginOS: Pengaturan \u2192 Aplikasi \u2192 "
                +"Sailfish \u2192 Baterai \u2192 tanpa batas; nyalakan "
                +"Auto-start / Background Running; kunci Sailfish di "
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
            +(LiveScheduler.exactAlarmAllowed(this)?"\u2713":"\u25cb")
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
                toast("Batas latar belakang: keluarkan Sailfish dari aplikasi "
                    +"tidur, tambahkan ke tidak pernah tidur");
                return;
            }catch(Throwable ignored){}
        }
        try{
            startActivity(new Intent(
                android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            toast("Pilih Sailfish \u2192 Tanpa batas, lalu cek aplikasi tidur "
                +"di Perawatan perangkat \u2192 Baterai");
        }catch(Throwable t){ openAppSettings(); }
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
    /** Ringkasan kalender scene untuk baris info pratinjau. */
    private String sceneCalendarSuffix(){
        String key=simCountry!=null?simCountry:Weather.countryKey(this);
        Calendar sc=Weather.sceneCalendar(key);
        String hol=Weather.holidayLiveName(this,key);
        if(hol==null)hol=LiveLogic.holidayTableName(key,
            sc.get(Calendar.YEAR),sc.get(Calendar.MONTH)+1,
            sc.get(Calendar.DAY_OF_MONTH));
        return " \u00b7 "+Weather.sceneSeasonLabel(key,Weather.lat(this),
                sc.get(Calendar.MONTH)+1)
            +" "+String.format(Locale.ROOT,"%02d:%02d",
                sc.get(Calendar.HOUR_OF_DAY),sc.get(Calendar.MINUTE))
            +(hol!=null?" \u00b7 "+hol:"");
    }
    private void applySim(String group,String value,String label){
        switch(group){
            case "country":
                simCountry=value.isEmpty()?null:value;
                // v3.6.1 preview pilih scene menyesuaikan kalender,
                // jam, dan musim negaranya: KR jam Seoul + musim
                // kalender Korea, JP jam Tokyo + musim Jepang,
                // Mercusuar jam/musim lokasi asli. Cuaca tetap live
                // (chip cuaca Asli) atau simulasi cuaca pilihan.
                simSeason=null;
                if(simCountry!=null){
                    Calendar sc=Weather.sceneCalendar(simCountry);
                    previewHour=sc.get(Calendar.HOUR_OF_DAY)
                        +sc.get(Calendar.MINUTE)/60.0;
                    if(timeSlider!=null)timeSlider.setProgress(
                        (int)(previewHour*60));
                    String hol=Weather.holidayLiveName(this,simCountry);
                    if(hol==null)hol=LiveLogic.holidayTableName(simCountry,
                        sc.get(Calendar.YEAR),sc.get(Calendar.MONTH)+1,
                        sc.get(Calendar.DAY_OF_MONTH));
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
            case "weather":
                if(value.isEmpty()){ simWeather=-999; simCloud=-999; simKasagumo=false; simAfterRain=false; }
                else{
                    String[] f=value.split(":");
                    simWeather=Integer.parseInt(f[0]);
                    simCloud=Integer.parseInt(f[1]);
                    simKasagumo=f.length>3&&f[3].equals("1");
                    simAfterRain=f.length>4&&f[4].equals("1");
                    simTemp=Double.parseDouble(f[2]);
                }
                toast(value.isEmpty()?"Cuaca asli":"Simulasi cuaca: "+label);
                break;
            case "moon":
                simMoon=value.isEmpty()?-1:Double.parseDouble(value);
                toast(value.isEmpty()?"Fase bulan asli":"Simulasi bulan: "+label);
                break;
            case "season":
                simSeason=value.isEmpty()?null:value;
                toast(value.isEmpty()?"Musim asli":"Simulasi musim: "+label);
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
        if(simStatus!=null){
            StringBuilder sb=new StringBuilder("Aktif: ");
            sb.append(simCountry==null?"negara asli":Weather.landscapeLabel(simCountry));
            sb.append(" \u00b7 ").append(simWeather==-999?"cuaca asli":SceneRenderer.label(simWeather));
            sb.append(" \u00b7 ").append(simMoon<0?"bulan asli":"bulan simulasi");
            sb.append(" \u00b7 ").append(simSeason==null?"musim asli":simSeason);
            sb.append(" \u00b7 ").append(simPlane==0?"radar asli":simPlane==1?"pesawat simulasi":simPlane==3?"roket & heli":"tanpa pesawat");
            sb.append(previewHour<0?" \u00b7 jam asli":" \u00b7 jam pratinjau");
            simStatus.setText(sb.toString());
        }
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
                case "season": sel=value.equals(simSeason==null?"":simSeason); break;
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
