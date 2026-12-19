package id.wahyu.sailfishwallpaper;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.view.View;
import android.widget.RemoteViews;
import android.widget.Toast;
import java.util.Calendar;

/** Widget layar utama Living Geographic Ambience.
 *  v4.0.29 SEPULUH varian + INTERAKTIF (permintaan Wahyu
 *  "widgetnya buat lebih interaktif dan josss"):
 *    0 Klasik 4x2   1 Jam Mini 1x1   2 Suhu Mini 1x1
 *    3 Jam+Cuaca 2x1  4 Angin 2x1    5 Cuaca Detail 2x2
 *    6 Matahari+Bulan 2x2  7 Bar Tipis 4x1
 *    8 Hari Besar 4x2  9 Dashboard 4x3
 *  Interaksinya (RemoteViews, tanpa animasi karangan):
 *   - Latar LANGIT HIDUP: bitmap gradasi mengikuti fase
 *     jam asli (malam berbintang/fajar/siang/senja) +
 *     cuaca (hujan bergaris, salju berbintik, kabut abu,
 *     badai gelap), pendaran matahari bergerak mengikuti
 *     progres terbit->tenggelam.
 *   - Tombol ⟳ refresh paksa data live (keadaan
 *     "memperbarui" terlihat, bukan diam saja).
 *   - Chip scene GPS/Korea/Mercusuar di Klasik,
 *     Hari Besar, Dashboard: ketuk langsung mengunci
 *     lanskap WALLPAPER (Weather.setLockedLandscape),
 *     chip terpilih menyala teal.
 *   - Tombol › menggilir HALAMAN info per widget
 *     terpasang (ringkas/angin-detail/langit/ramalan),
 *     titik halaman ●○○ menunjukkan posisi.
 *   - Angin: panah windsock bitmap arah tiup asli +
 *     warna kategori kecepatan; ketuk badan menggilir
 *     satuan km/jam -> m/detik -> knot.
 *   - Suhu Mini/Jam+Cuaca: ketuk menggilir °C/°F.
 *   - Matahari+Bulan/Dashboard: gambar fase bulan asli,
 *     bar perjalanan matahari, hitung mundur
 *     terbit/tenggelam berikutnya.
 *   - Cuaca Detail/Dashboard: sparkline suhu ramalan
 *     12 jam dari data hourly asli tersimpan.
 *   - Ketuk jam = buka panel simulasi aplikasi; ketuk
 *     badan lain = buka aplikasi.
 *  Jam TextClock hidup tanpa update berkala. Data cache
 *  live yang sama dengan wallpaper; belum ada data =
 *  jujur "memuat", bukan angka karangan. Tanpa kartu
 *  info di wallpaper (keputusan lama tetap). */
public class SailfishWidgetProvider
        extends AppWidgetProvider {
    public static final String ACTION_REFRESH=
        "id.wahyu.sailfishwallpaper.WIDGET_REFRESH";
    public static final String ACTION_SCENE=
        "id.wahyu.sailfishwallpaper.WIDGET_SCENE";
    public static final String ACTION_PAGE=
        "id.wahyu.sailfishwallpaper.WIDGET_PAGE";
    public static final String ACTION_UNIT_WIND=
        "id.wahyu.sailfishwallpaper.WIDGET_UNIT_WIND";
    public static final String ACTION_UNIT_TEMP=
        "id.wahyu.sailfishwallpaper.WIDGET_UNIT_TEMP";
    private static volatile long lastUpdateMs=0;
    private static Bitmap skyCache; private static int skyKey=-1;

    /** Varian provider ini; subclass menimpa. */
    protected int variant429(){ return 0; }
    private static int layout429(int variant){
        switch(variant){
            case 1:return R.layout.widget_jam_mini;
            case 2:return R.layout.widget_suhu_mini;
            case 3:return R.layout.widget_jam_cuaca;
            case 4:return R.layout.widget_angin;
            case 5:return R.layout.widget_cuaca_detail;
            case 6:return R.layout.widget_matahari_bulan;
            case 7:return R.layout.widget_bar_tipis;
            case 8:return R.layout.widget_hari_besar;
            case 9:return R.layout.widget_dashboard;
            default:return R.layout.widget_sailfish;
        }
    }
    /** Jumlah halaman info per varian (1 = tidak bergilir). */
    private static int pages429(int variant){
        if(variant==0||variant==8||variant==9)return 4;
        if(variant==5)return 3;
        return 1;
    }
    /** Semua kelas provider varian (klasik + 9 baru).
     *  Subclass nested public static: manifest receiver
     *  harus bisa diinstansiasi sistem (kelas top-level
     *  package-private rawan IllegalAccess di launcher). */
    @SuppressWarnings("unchecked")
    private static Class<? extends AppWidgetProvider>[]
            allProviders429(){
        return new Class[]{
            SailfishWidgetProvider.class,
            WidgetJamMini.class,WidgetSuhuMini.class,
            WidgetJamCuaca.class,WidgetAngin.class,
            WidgetCuacaDetail.class,
            WidgetMatahariBulan.class,WidgetBarTipis.class,
            WidgetHariBesar.class,WidgetDashboard.class};
    }
    /** Ada widget varian apa pun terpasang? Dipakai
     *  scheduler: widget saja (tanpa wallpaper) tetap
     *  menjaga data segar, varian mana pun. */
    public static boolean anyInstalled429(Context ctx){
        try{
            AppWidgetManager mgr=AppWidgetManager
                .getInstance(ctx.getApplicationContext());
            if(mgr==null)return false;
            for(Class<? extends AppWidgetProvider> c
                    :allProviders429()){
                int[] ids=mgr.getAppWidgetIds(
                    new ComponentName(ctx,c));
                if(ids!=null&&ids.length>0)return true;
            }
        }catch(Throwable ignored){}
        return false;
    }
    private static SharedPreferences prefs429(Context ctx){
        return ctx.getApplicationContext()
            .getSharedPreferences("sailfish_wallpaper",
                Context.MODE_PRIVATE);
    }

    // ===== aksi ketuk widget =====
    @Override public void onReceive(Context ctx,Intent intent){
        String a=intent==null?null:intent.getAction();
        try{
            if(ACTION_REFRESH.equals(a)){
                prefs429(ctx).edit().putLong(
                    "widgetRefreshingAt429",
                    System.currentTimeMillis()).apply();
                updateAll(ctx,true);
                Weather.refreshAsync(ctx,()->{
                    prefs429(ctx).edit().putLong(
                        "widgetRefreshingAt429",0).apply();
                    updateAll(ctx,true); });
                Weather.ensureForecast408(ctx,
                    ()->updateAll(ctx,true));
                return;
            }
            if(ACTION_SCENE.equals(a)){
                String key=intent.getStringExtra("scene");
                if(!"KR".equals(key)&&!"OTHER".equals(key))
                    key=null; // kunci lama/asing -> GPS asli
                Weather.setLockedLandscape(ctx,key);
                Toast.makeText(ctx,key==null
                    ?"Lanskap mengikuti GPS asli"
                    :"Lanskap dikunci: "
                        +Weather.landscapeLabel(key),
                    Toast.LENGTH_SHORT).show();
                Weather.refreshAsync(ctx,()->updateAll(ctx,true));
                return;
            }
            if(ACTION_PAGE.equals(a)){
                int id=intent.getIntExtra("widgetId",-1);
                int variant=intent.getIntExtra("variant",0);
                if(id>0){
                    String k="widgetPage429_"+id;
                    int page=prefs429(ctx).getInt(k,0);
                    prefs429(ctx).edit().putInt(k,
                        LiveLogic.widgetPageNext429(page,
                            pages429(variant))).apply();
                    AppWidgetManager mgr=AppWidgetManager
                        .getInstance(ctx.getApplicationContext());
                    updateOne(ctx,mgr,id,variant);
                }
                return;
            }
            if(ACTION_UNIT_WIND.equals(a)){
                int u=prefs429(ctx).getInt("widgetWindUnit429",0);
                prefs429(ctx).edit().putInt("widgetWindUnit429",
                    (u+1)%3).apply();
                updateAll(ctx,true);
                return;
            }
            if(ACTION_UNIT_TEMP.equals(a)){
                boolean f=prefs429(ctx)
                    .getBoolean("widgetTempF429",false);
                prefs429(ctx).edit()
                    .putBoolean("widgetTempF429",!f).apply();
                updateAll(ctx,true);
                return;
            }
        }catch(Throwable ignored){}
        super.onReceive(ctx,intent);
    }
    @Override public void onDeleted(Context ctx,int[] ids){
        try{
            SharedPreferences.Editor e=prefs429(ctx).edit();
            if(ids!=null)for(int id:ids)
                e.remove("widgetPage429_"+id);
            e.apply();
        }catch(Throwable ignored){}
    }
    @Override public void onEnabled(Context ctx){
        try{ LiveScheduler.schedule(ctx,true); }catch(Throwable ignored){}
        try{ Weather.refreshAsync(ctx,()->updateAll(ctx,true)); }
        catch(Throwable ignored){}
    }
    @Override public void onUpdate(Context ctx,
            AppWidgetManager mgr,int[] ids){
        if(ids==null||ids.length==0)return;
        for(int id:ids)updateOne(ctx,mgr,id,variant429());
        lastUpdateMs=System.currentTimeMillis();
        try{ LiveScheduler.schedule(ctx); }catch(Throwable ignored){}
        try{
            if(!LiveLogic.ttlFresh(Weather.weatherAt(ctx),
                    System.currentTimeMillis(),10*60*1000L))
                Weather.refreshAsync(ctx,()->updateAll(ctx,true));
        }catch(Throwable ignored){}
    }
    @Override public void onDisabled(Context ctx){
        try{ LiveScheduler.schedule(ctx); }catch(Throwable ignored){}
    }
    public static void updateAll(Context ctx){
        updateAll(ctx,false);
    }
    // v4.0.53 updateAll async terkoalesi: membangun
    // RemoteViews+bitmap 10 varian + IPC dulu sinkron di
    // thread pemanggil (main/render) = freeze sesaat tiap
    // refresh/aksi. Sekarang di executor latar LiveEngine;
    // panggilan beruntun digabung, force tidak hilang.
    private static boolean updatePending453=false;
    private static boolean updateForce453=false;
    /** force=true sesudah refresh/aksi pengguna: semua
     *  sepuluh varian diperbarui (latar, terkoalesi). */
    public static void updateAll(Context ctx,boolean force){
        if(ctx==null)return;
        final Context app=ctx.getApplicationContext();
        synchronized(SailfishWidgetProvider.class){
            updateForce453|=force;
            if(updatePending453)return;
            updatePending453=true;
        }
        LiveEngine.postBackground453(()->{
            boolean f;
            synchronized(SailfishWidgetProvider.class){
                f=updateForce453;
                updateForce453=false;
                updatePending453=false;
            }
            updateAllInternal453(app,f);
        });
    }
    private static void updateAllInternal453(
            Context ctx,boolean force){
        long now=System.currentTimeMillis();
        if(!force&&now-lastUpdateMs<60_000L)return;
        try{
            Context app=ctx.getApplicationContext();
            AppWidgetManager mgr=AppWidgetManager.getInstance(app);
            boolean any=false;
            Class<? extends AppWidgetProvider>[] all=
                allProviders429();
            for(int v=0;v<all.length;v++){
                int[] ids=mgr.getAppWidgetIds(
                    new ComponentName(app,all[v]));
                if(ids==null)continue;
                for(int id:ids){ updateOne(app,mgr,id,v);
                    any=true; }
            }
            if(any)lastUpdateMs=now;
        }catch(Throwable ignored){}
    }

    private static PendingIntent broadcast429(Context ctx,
            String action,int id,int variant,String extraKey,
            String extraVal){
        Intent i=new Intent(ctx,
            allProviders429()[variant]);
        i.setAction(action);
        // data unik: PendingIntent mengabaikan extras dalam
        // identitasnya, tanpa ini tombol widget lain tertimpa
        i.setData(Uri.parse("lga://widget/"+action+"/"+id
            +"/"+variant+"/"+(extraVal==null?"":extraVal)));
        i.putExtra("widgetId",id);
        i.putExtra("variant",variant);
        if(extraKey!=null)i.putExtra(extraKey,extraVal);
        return PendingIntent.getBroadcast(ctx,
            id*16+variant,i,
            PendingIntent.FLAG_UPDATE_CURRENT
            |PendingIntent.FLAG_IMMUTABLE);
    }
    private static PendingIntent openApp429(Context ctx,
            String section,int requestCode){
        Intent open=new Intent(ctx,MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
            |Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if(section!=null)open.putExtra("openSection",section);
        open.setData(Uri.parse("lga://open/"
            +(section==null?"atas":section)));
        return PendingIntent.getActivity(ctx,requestCode,open,
            PendingIntent.FLAG_UPDATE_CURRENT
            |PendingIntent.FLAG_IMMUTABLE);
    }

    private static void updateOne(Context ctx,
            AppWidgetManager mgr,int id,int variant){
        try{
            RemoteViews rv=new RemoteViews(ctx.getPackageName(),
                layout429(variant));
            SharedPreferences p=prefs429(ctx);
            boolean hasData=Weather.weatherAt(ctx)>0;
            boolean tempF=p.getBoolean("widgetTempF429",false);
            int windUnit=p.getInt("widgetWindUnit429",0);
            boolean refreshing=System.currentTimeMillis()
                -p.getLong("widgetRefreshingAt429",0)<20_000L;
            String key=Weather.countryKey(ctx);
            Calendar sceneCal=Weather.sceneCalendar(key);
            int month=sceneCal.get(Calendar.MONTH)+1;
            String place=Weather.place(ctx);
            double temp=Weather.temp(ctx);
            int code=Weather.code(ctx);
            String cond=LiveLogic.weatherLabelId(code);
            String holiday=null;
            if("KR".equals(key)){
                holiday=LiveLogic.resolveHolidayName(key,
                    sceneCal.get(Calendar.YEAR),month,
                    sceneCal.get(Calendar.DAY_OF_MONTH),
                    Weather.holidayLiveName(ctx,key));
            }
            String season=Weather.sceneSeasonLabel(key,
                Weather.lat(ctx),month);
            long nowMs=System.currentTimeMillis();
            String moon=SceneRenderer.moonPhaseName(nowMs);
            String sub=LiveLogic.widgetSubLine(
                Weather.landscapeLabel(key),season,holiday,moon);
            String tempLabel=LiveLogic.tempLabel429(
                temp,tempF,hasData);
            String placeLine=hasData
                ?place+" \u00b7 "+tempLabel+" "+cond
                :place+" \u00b7 memuat cuaca\u2026";
            String wind=windLineUnit429(ctx,windUnit,hasData);
            int sunrise=Weather.sunriseMin(ctx);
            int sunset=Weather.sunsetMin(ctx);
            Calendar local=Calendar.getInstance();
            int nowMin=local.get(Calendar.HOUR_OF_DAY)*60
                +local.get(Calendar.MINUTE);
            String sun="Terbit "+LiveLogic.clockMinLabel429(sunrise)
                +" \u00b7 Tenggelam "
                +LiveLogic.clockMinLabel429(sunset);
            String countdown=LiveLogic.sunCountdown429(
                nowMin,sunrise,sunset);
            int pages=pages429(variant);
            int page=pages>1
                ?((p.getInt("widgetPage429_"+id,0)%pages)+pages)%pages
                :0;

            // latar langit hidup semua varian
            rv.setImageViewBitmap(R.id.widget_bg_img,
                skyBitmap429(nowMin,sunrise,sunset,code));
            // tombol refresh (varian yang punya)
            if(variant>=4){
                rv.setTextViewText(R.id.widget_refresh,
                    refreshing?"\u2026":"\u21bb");
                rv.setOnClickPendingIntent(R.id.widget_refresh,
                    broadcast429(ctx,ACTION_REFRESH,id,variant,
                        null,null));
            }
            // tombol halaman + titik
            if(pages>1){
                rv.setOnClickPendingIntent(R.id.widget_page,
                    broadcast429(ctx,ACTION_PAGE,id,variant,
                        null,null));
                rv.setTextViewText(R.id.widget_dots,
                    LiveLogic.widgetDots429(page,pages));
            }
            // chip scene (Klasik/Hari Besar/Dashboard)
            if(variant==0||variant==8||variant==9){
                String lock=Weather.lockedLandscape(ctx);
                int[] chipIds={R.id.widget_chip_gps,
                    R.id.widget_chip_kr,R.id.widget_chip_other};
                String[] chipKeys={"","KR","OTHER"};
                if(AppFlavor.korea()){
                    rv.setViewVisibility(R.id.widget_chip_gps,View.GONE);
                    rv.setViewVisibility(R.id.widget_chip_other,View.GONE);
                }else if(AppFlavor.mercusuar()){
                    rv.setViewVisibility(R.id.widget_chip_gps,View.GONE);
                    rv.setViewVisibility(R.id.widget_chip_kr,View.GONE);
                }
                for(int i=0;i<chipIds.length;i++){
                    boolean sel=LiveLogic.sceneChipSelected429(
                        lock,chipKeys[i]);
                    rv.setInt(chipIds[i],"setBackgroundResource",
                        sel?R.drawable.widget_chip_sel
                           :R.drawable.widget_chip);
                    rv.setTextColor(chipIds[i],
                        sel?0xFFFFFFFF:0xFFD6EAF5);
                    rv.setOnClickPendingIntent(chipIds[i],
                        broadcast429(ctx,ACTION_SCENE,id,variant,
                            "scene",chipKeys[i]));
                }
            }
            // progres + hitung mundur matahari
            if(variant==6||variant==9){
                int prog=LiveLogic.daylightProgress429(
                    nowMin,sunrise,sunset);
                rv.setViewVisibility(R.id.widget_sun_progress,
                    prog<0?View.GONE:View.VISIBLE);
                if(prog>=0)rv.setProgressBar(
                    R.id.widget_sun_progress,100,prog,false);
                rv.setTextViewText(R.id.widget_countdown,
                    countdown.isEmpty()?"":"\u2600 "+countdown);
            }
            // sparkline ramalan suhu
            if(variant==5||variant==9){
                double[] temps=LiveLogic.forecastTemps429(
                    Weather.forecastCsv406(ctx),12);
                Bitmap spark=temps.length>=2
                    ?sparkBitmap429(temps,
                        LiveLogic.weatherAccent429(code)):null;
                rv.setViewVisibility(R.id.widget_spark_img,
                    spark==null?View.GONE:View.VISIBLE);
                if(spark!=null)rv.setImageViewBitmap(
                    R.id.widget_spark_img,spark);
            }

            switch(variant){
                case 1:
                    rv.setTextViewText(R.id.widget_sub,
                        hasData?tempLabel+" "+cond:"memuat\u2026");
                    break;
                case 2:
                    rv.setTextViewText(R.id.widget_place,tempLabel);
                    rv.setTextViewText(R.id.widget_sub,hasData
                        ?cond+"\n"+place:"memuat cuaca\u2026");
                    break;
                case 4:
                    rv.setTextViewText(R.id.widget_place,wind);
                    rv.setTextViewText(R.id.widget_sub,
                        place+" \u00b7 "+cond
                        +" \u00b7 ketuk ganti satuan");
                    rv.setImageViewBitmap(R.id.widget_wind_img,
                        windBitmap429(Weather.windDir(ctx),
                            Weather.windSpeed(ctx),
                            Weather.windGust(ctx)));
                    break;
                case 5:
                    rv.setTextViewText(R.id.widget_place,placeLine);
                    if(page==1){
                        rv.setTextViewText(R.id.widget_sub,
                            pressureLine429(ctx));
                        rv.setTextViewText(R.id.widget_extra,
                            dewLine429(ctx));
                    }else if(page==2){
                        rv.setTextViewText(R.id.widget_sub,
                            cloudLine429(ctx));
                        rv.setTextViewText(R.id.widget_extra,
                            "Angin "+wind);
                    }else{
                        rv.setTextViewText(R.id.widget_sub,
                            detailLine429(ctx));
                        rv.setTextViewText(R.id.widget_extra,
                            extraLine429(ctx));
                    }
                    break;
                case 6:
                    rv.setTextViewText(R.id.widget_place,sun);
                    rv.setTextViewText(R.id.widget_sub,moon+" "
                        +Math.round(SceneRenderer
                            .moonIllumination(nowMs)*100)+"%");
                    rv.setTextViewText(R.id.widget_extra,sub);
                    rv.setImageViewBitmap(R.id.widget_moon_img,
                        moonBitmap429(SceneRenderer
                            .moonPhaseFraction(nowMs)));
                    break;
                case 8:
                    if(page==1){
                        rv.setTextViewText(R.id.widget_place,
                            "Angin "+wind);
                        rv.setTextViewText(R.id.widget_sub,
                            detailLine429(ctx));
                        rv.setTextViewText(R.id.widget_extra,
                            extraLine429(ctx));
                    }else if(page==2){
                        rv.setTextViewText(R.id.widget_place,sun);
                        rv.setTextViewText(R.id.widget_sub,
                            moon+(countdown.isEmpty()?""
                                :" \u00b7 "+countdown));
                        rv.setTextViewText(R.id.widget_extra,sub);
                    }else if(page==3){
                        rv.setTextViewText(R.id.widget_place,
                            forecastLine429(ctx,tempF));
                        rv.setTextViewText(R.id.widget_sub,
                            "Ramalan suhu 12 jam \u00b7 "+place);
                        rv.setTextViewText(R.id.widget_extra,
                            placeLine);
                    }else{
                        rv.setTextViewText(R.id.widget_place,
                            holiday!=null&&!holiday.isEmpty()
                                ?holiday:season);
                        rv.setTextViewText(R.id.widget_sub,sub);
                        rv.setTextViewText(R.id.widget_extra,
                            placeLine);
                    }
                    break;
                case 9:
                    if(page==1){
                        rv.setTextViewText(R.id.widget_place,
                            "Angin "+wind);
                        rv.setTextViewText(R.id.widget_sub,
                            detailLine429(ctx));
                        rv.setTextViewText(R.id.widget_extra,
                            pressureLine429(ctx));
                        rv.setTextViewText(R.id.widget_extra2,
                            cloudLine429(ctx));
                    }else if(page==2){
                        rv.setTextViewText(R.id.widget_place,sun);
                        rv.setTextViewText(R.id.widget_sub,
                            moon+" "+Math.round(SceneRenderer
                                .moonIllumination(nowMs)*100)+"%");
                        rv.setTextViewText(R.id.widget_extra,sub);
                        rv.setTextViewText(R.id.widget_extra2,
                            countdown);
                    }else if(page==3){
                        rv.setTextViewText(R.id.widget_place,
                            forecastLine429(ctx,tempF));
                        rv.setTextViewText(R.id.widget_sub,
                            "Ramalan suhu 12 jam \u00b7 "+place);
                        rv.setTextViewText(R.id.widget_extra,
                            placeLine);
                        rv.setTextViewText(R.id.widget_extra2,
                            "Angin "+wind);
                    }else{
                        rv.setTextViewText(R.id.widget_place,
                            placeLine);
                        rv.setTextViewText(R.id.widget_sub,sub);
                        String aqi=LiveLogic.aqiLabel429(
                            Weather.aqi(ctx));
                        rv.setTextViewText(R.id.widget_extra,
                            "Angin "+wind
                            +(aqi.isEmpty()?"":" \u00b7 "+aqi));
                        long at=Weather.weatherAt(ctx);
                        String upd="";
                        if(at>0){
                            Calendar uc=Calendar.getInstance();
                            uc.setTimeInMillis(at);
                            upd=" \u00b7 update "
                                +LiveLogic.clockMinLabel429(
                                    uc.get(Calendar.HOUR_OF_DAY)*60
                                    +uc.get(Calendar.MINUTE));
                        }
                        rv.setTextViewText(R.id.widget_extra2,sun
                            +" \u00b7 "+extraLine429(ctx)+upd);
                    }
                    break;
                default: // Klasik 0, Jam+Cuaca 3, Bar Tipis 7
                    if(variant==0&&page==1){
                        rv.setTextViewText(R.id.widget_place,
                            "Angin "+wind);
                        rv.setTextViewText(R.id.widget_sub,
                            detailLine429(ctx));
                    }else if(variant==0&&page==2){
                        rv.setTextViewText(R.id.widget_place,sun);
                        rv.setTextViewText(R.id.widget_sub,
                            moon+(countdown.isEmpty()?""
                                :" \u00b7 "+countdown));
                    }else if(variant==0&&page==3){
                        rv.setTextViewText(R.id.widget_place,
                            forecastLine429(ctx,tempF));
                        rv.setTextViewText(R.id.widget_sub,
                            "Ramalan 12 jam \u00b7 "+placeLine);
                    }else{
                        rv.setTextViewText(R.id.widget_place,
                            placeLine);
                        rv.setTextViewText(R.id.widget_sub,sub);
                    }
                    break;
            }
            // ketuk badan + ketuk jam
            if(variant==2){
                rv.setOnClickPendingIntent(R.id.widget_root,
                    broadcast429(ctx,ACTION_UNIT_TEMP,id,variant,
                        null,null));
            }else if(variant==4){
                rv.setOnClickPendingIntent(R.id.widget_root,
                    broadcast429(ctx,ACTION_UNIT_WIND,id,variant,
                        null,null));
            }else if(variant==3){
                rv.setOnClickPendingIntent(R.id.widget_root,
                    broadcast429(ctx,ACTION_UNIT_TEMP,id,variant,
                        null,null));
            }else{
                rv.setOnClickPendingIntent(R.id.widget_root,
                    openApp429(ctx,null,1000+id));
            }
            if(variant==0||variant==1||variant==3
                    ||variant==7||variant==9){
                rv.setOnClickPendingIntent(R.id.widget_clock,
                    openApp429(ctx,"simulasi",2000+id));
            }
            mgr.updateAppWidget(id,rv);
        }catch(Throwable ignored){}
    }
    private static String windLineUnit429(Context ctx,int unit,
            boolean hasData){
        if(!hasData)return "memuat angin\u2026";
        double speed=Weather.windSpeed(ctx);
        StringBuilder b=new StringBuilder(
            LiveLogic.windSpeedLabel429(speed,unit));
        String c=LiveLogic.compassId429(Weather.windDir(ctx));
        if(!c.isEmpty())b.append(" dari ").append(c);
        double gust=Weather.windGust(ctx);
        if(Double.isFinite(gust)&&gust>speed+5)
            b.append(" \u00b7 hembusan ")
             .append(LiveLogic.windSpeedLabel429(gust,unit));
        return b.toString();
    }
    private static String detailLine429(Context ctx){
        StringBuilder b=new StringBuilder();
        int hum=Weather.humidity(ctx);
        if(hum>=0)b.append("Lembap ").append(hum).append('%');
        double uv=Weather.uvIndex(ctx);
        if(uv>=0){ if(b.length()>0)b.append(" \u00b7 ");
            b.append("UV ").append(Math.round(uv)); }
        String aqi=LiveLogic.aqiLabel429(Weather.aqi(ctx));
        if(!aqi.isEmpty()){ if(b.length()>0)b.append(" \u00b7 ");
            b.append(aqi); }
        return b.length()>0?b.toString():"memuat detail\u2026";
    }
    private static String extraLine429(Context ctx){
        StringBuilder b=new StringBuilder();
        int pp=Weather.precipProb(ctx);
        if(pp>=0)b.append("Hujan ").append(pp).append('%');
        double vis=Weather.visibilityKm(ctx);
        if(vis>=0){ if(b.length()>0)b.append(" \u00b7 ");
            b.append("Pandang ")
             .append(Math.round(vis)).append(" km"); }
        return b.length()>0?b.toString():"";
    }
    private static String pressureLine429(Context ctx){
        double hpa=Weather.pressureHpa(ctx);
        if(hpa<0)return "Tekanan memuat\u2026";
        StringBuilder b=new StringBuilder("Tekanan ")
            .append(Math.round(hpa)).append(" hPa");
        double trend=Weather.pressureTrend3h(ctx);
        if(Double.isFinite(trend))
            b.append(trend<=-1?" \u00b7 turun"
                :trend>=1?" \u00b7 naik":" \u00b7 stabil")
             .append(" (3 jam)");
        return b.toString();
    }
    private static String dewLine429(Context ctx){
        StringBuilder b=new StringBuilder();
        double dew=Weather.dewPoint(ctx);
        if(dew>-90)b.append("Titik embun ")
            .append(Math.round(dew)).append('\u00b0');
        double rain=Weather.rainNextHour(ctx);
        if(b.length()>0)b.append(" \u00b7 ");
        b.append("Hujan sejam ")
         .append(String.format(java.util.Locale.US,"%.1f",rain))
         .append(" mm");
        return b.toString();
    }
    private static String cloudLine429(Context ctx){
        int lo=Weather.cloudLow(ctx),mid=Weather.cloudMid(ctx),
            hi=Weather.cloudHigh(ctx),all=Weather.cloudCover(ctx);
        if(lo<0&&mid<0&&hi<0)
            return all>=0?"Awan "+all+"%":"Awan memuat\u2026";
        return "Awan rendah "+Math.max(0,lo)+"% \u00b7 sedang "
            +Math.max(0,mid)+"% \u00b7 tinggi "+Math.max(0,hi)+"%";
    }
    private static String forecastLine429(Context ctx,
            boolean tempF){
        double[] t=LiveLogic.forecastTemps429(
            Weather.forecastCsv406(ctx),12);
        if(t.length<2)return "Ramalan memuat\u2026";
        double mn=t[0],mx=t[0];
        for(double v:t){ mn=Math.min(mn,v); mx=Math.max(mx,v); }
        return LiveLogic.tempLabel429(t[0],tempF,true)
            +" \u2192 "+LiveLogic.tempLabel429(t[t.length-1],
                tempF,true)
            +" \u00b7 "+LiveLogic.tempLabel429(mn,tempF,true)
            +"\u2013"+LiveLogic.tempLabel429(mx,tempF,true);
    }

    // ===== bitmap hidup widget =====
    /** Latar langit: gradasi fase jam + cuaca, pendaran
     *  matahari mengikuti progres hari, bintang malam,
     *  garis hujan/bintik salju. Di-cache per kunci
     *  fase+cuaca+ember jam supaya update beruntun murah. */
    private static Bitmap skyBitmap429(int nowMin,int sunrise,
            int sunset,int code){
        int phase=LiveLogic.skyPhase429(nowMin,sunrise,sunset);
        int prog=LiveLogic.daylightProgress429(
            nowMin,sunrise,sunset);
        int key=phase*100000+code*1000
            +(prog<0?0:prog/10)*10+(nowMin/60);
        synchronized(SailfishWidgetProvider.class){
            if(skyCache!=null&&skyKey==key)return skyCache;
        }
        int w=360,h=225; // kecil: batas transaksi RemoteViews
        Bitmap bmp=Bitmap.createBitmap(w,h,
            Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(bmp);
        int top,bottom;
        boolean rain=(code>=51&&code<=67)||(code>=80&&code<=82);
        boolean snow=(code>=71&&code<=77)||code==85||code==86;
        boolean fog=code==45||code==48;
        boolean storm=code>=95;
        if(storm){ top=0xFF1B2340; bottom=0xFF0A1024; }
        else if(fog){ top=0xFF3D4E5C; bottom=0xFF1C2A36; }
        else if(rain){ top=0xFF1E3A52; bottom=0xFF0C1E30; }
        else if(snow){ top=0xFF33506E; bottom=0xFF16283C; }
        else if(phase==0){ top=0xFF081A30; bottom=0xFF030C1A; }
        else if(phase==1){ top=0xFF2A4A72; bottom=0xFF7A4A3A; }
        else if(phase==3){ top=0xFF2E3A66; bottom=0xFF8A4A34; }
        else if(code==3){ top=0xFF2C4A62; bottom=0xFF12283C; }
        else{ top=0xFF1B5A86; bottom=0xFF0A2E4A; }
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0,0,w,h,top,bottom,
            Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(0,0,w,h),44,44,p);
        p.setShader(null);
        // bintang malam/fajar-samar, deterministik
        if(phase==0||phase==1){
            p.setColor(0xFFFFFFFF);
            long seed=42929L;
            for(int i=0;i<(phase==0?70:24);i++){
                seed=(seed*1103515245L+12345L)&0x7fffffffL;
                float x=seed%w;
                seed=(seed*1103515245L+12345L)&0x7fffffffL;
                float y=seed%(h*2/3);
                p.setAlpha(phase==0?90+(int)(seed%140):70);
                c.drawCircle(x,y,seed%3==0?2.2f:1.3f,p);
            }
            p.setAlpha(255);
        }
        // pendaran matahari/bulan bergerak
        float gx,gy; int glow;
        if(prog>=0&&phase!=0){
            gx=w*(0.12f+0.76f*prog/100f);
            gy=h*(0.62f-0.42f*(float)Math.sin(
                Math.PI*prog/100.0));
            glow=phase==2?0xFFFFD98A:0xFFFF9E57;
        }else{
            gx=w*0.82f; gy=h*0.24f; glow=0xFFDCE9F5;
        }
        p.setShader(new RadialGradient(gx,gy,h*0.85f,
            (glow&0x00FFFFFF)|0x66000000,0x00000000,
            Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(0,0,w,h),44,44,p);
        p.setShader(null);
        p.setColor(glow); p.setAlpha(phase==0?200:230);
        c.drawCircle(gx,gy,phase==0?13:17,p);
        p.setAlpha(255);
        // hujan bergaris / salju berbintik
        if(rain||storm){
            p.setColor(0xFF9FD0EE); p.setAlpha(110);
            p.setStrokeWidth(2.4f);
            long seed=777L;
            for(int i=0;i<46;i++){
                seed=(seed*1103515245L+12345L)&0x7fffffffL;
                float x=seed%w;
                seed=(seed*1103515245L+12345L)&0x7fffffffL;
                float y=seed%h;
                c.drawLine(x,y,x-7,y+22,p);
            }
            p.setAlpha(255);
        }else if(snow){
            p.setColor(0xFFFFFFFF); p.setAlpha(170);
            long seed=555L;
            for(int i=0;i<60;i++){
                seed=(seed*1103515245L+12345L)&0x7fffffffL;
                float x=seed%w;
                seed=(seed*1103515245L+12345L)&0x7fffffffL;
                float y=seed%h;
                c.drawCircle(x,y,2.6f,p);
            }
            p.setAlpha(255);
        }
        // tepi cahaya kartu kaca
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f);
        p.setColor(0x405AC8F0);
        c.drawRoundRect(new RectF(1.5f,1.5f,w-1.5f,h-1.5f),
            44,44,p);
        synchronized(SailfishWidgetProvider.class){
            skyCache=bmp; skyKey=key;
        }
        return bmp;
    }
    /** Panah windsock: menunjuk arah TIUP (asal+180),
     *  warna kategori kecepatan, cincin hembusan. */
    private static Bitmap windBitmap429(double dirFrom,
            double speed,double gust){
        int s=160;
        Bitmap bmp=Bitmap.createBitmap(s,s,
            Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(bmp);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        float cx=s/2f,cy=s/2f;
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f);
        p.setColor(0x405AC8F0);
        c.drawCircle(cx,cy,66,p);
        p.setColor(0xFF8FE3FF); p.setTextSize(20f);
        p.setTextAlign(Paint.Align.CENTER);
        p.setStyle(Paint.Style.FILL);
        c.drawText("U",cx,26,p);
        int[] colors={0xFF7ED491,0xFF5AC8F0,0xFFFFC978,
            0xFFFF7A6B};
        int col=colors[LiveLogic.windCategory429(speed)];
        double toRad=Math.toRadians(
            (Double.isFinite(dirFrom)?dirFrom:270)+180);
        float dx=(float)Math.sin(toRad),dy=-(float)Math.cos(toRad);
        float len=34+Math.min(26,(float)speed*0.7f);
        p.setStrokeWidth(9f); p.setStrokeCap(Paint.Cap.ROUND);
        p.setStyle(Paint.Style.STROKE); p.setColor(col);
        c.drawLine(cx-dx*len*0.55f,cy-dy*len*0.55f,
            cx+dx*len,cy+dy*len,p);
        // mata panah
        float px=-dy,py=dx;
        Path head=new Path();
        head.moveTo(cx+dx*(len+16),cy+dy*(len+16));
        head.lineTo(cx+dx*len+px*13,cy+dy*len+py*13);
        head.lineTo(cx+dx*len-px*13,cy+dy*len-py*13);
        head.close();
        p.setStyle(Paint.Style.FILL);
        c.drawPath(head,p);
        // cincin hembusan bila terasa
        if(Double.isFinite(gust)&&gust>speed+5){
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4f);
            p.setAlpha(150);
            c.drawCircle(cx,cy,56,p);
            p.setAlpha(255);
        }
        p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
        c.drawCircle(cx,cy,6,p);
        return bmp;
    }
    /** Fase bulan asli: cakram terang + bayangan fase. */
    private static Bitmap moonBitmap429(double frac){
        int s=160;
        Bitmap bmp=Bitmap.createBitmap(s,s,
            Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(bmp);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        float cx=s/2f,cy=s/2f,r=58f;
        p.setShader(new RadialGradient(cx,cy,r*1.7f,
            0x55FFE9B8,0x00000000,Shader.TileMode.CLAMP));
        c.drawCircle(cx,cy,r*1.7f,p);
        p.setShader(null);
        p.setColor(0xFF24384C);
        c.drawCircle(cx,cy,r,p);
        c.save();
        Path clip=new Path();
        clip.addCircle(cx,cy,r,Path.Direction.CW);
        c.clipPath(clip);
        p.setColor(0xFFF5EBC8);
        c.drawCircle(cx,cy,r,p);
        double f=((frac%1)+1)%1;
        float off=(float)(Math.cos(2*Math.PI*f))*2*r;
        p.setColor(0xFF24384C);
        // bayangan menutup dari sisi berlawanan arah fase:
        // sabit awal terang kanan, sabit akhir terang kiri
        float sx=f<0.5?cx-off:cx+off;
        if(f>0.03&&f<0.97)c.drawCircle(sx,cy,r,p);
        c.restore();
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2f);
        p.setColor(0x66FFE9B8);
        c.drawCircle(cx,cy,r,p);
        return bmp;
    }
    /** Sparkline suhu ramalan 12 jam + isian lembut. */
    private static Bitmap sparkBitmap429(double[] temps,
            int accent){
        int w=360,h=90;
        Bitmap bmp=Bitmap.createBitmap(w,h,
            Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(bmp);
        double mn=temps[0],mx=temps[0];
        for(double v:temps){ mn=Math.min(mn,v); mx=Math.max(mx,v); }
        double span=Math.max(1,mx-mn);
        float padX=16,top=18,bottom=h-26;
        Path line=new Path();
        for(int i=0;i<temps.length;i++){
            float x=padX+(w-2*padX)*i/(temps.length-1);
            float y=(float)(bottom-(bottom-top)
                *(temps[i]-mn)/span);
            if(i==0)line.moveTo(x,y); else line.lineTo(x,y);
        }
        Path fill=new Path(line);
        fill.lineTo(w-padX,h-4); fill.lineTo(padX,h-4);
        fill.close();
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0,0,0,h,
            (accent&0x00FFFFFF)|0x55000000,0x00000000,
            Shader.TileMode.CLAMP));
        c.drawPath(fill,p);
        p.setShader(null);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(accent);
        c.drawPath(line,p);
        p.setStyle(Paint.Style.FILL); p.setColor(0xFFFFFFFF);
        float lx=w-padX;
        float ly=(float)(bottom-(bottom-top)
            *(temps[temps.length-1]-mn)/span);
        c.drawCircle(lx,ly,6,p);
        p.setTextSize(24f); p.setColor(0xFFBFE3F2);
        c.drawText(Math.round(mx)+"\u00b0",padX,26,p);
        c.drawText(Math.round(mn)+"\u00b0",padX,h-6,p);
        return bmp;
    }

    /** Varian 1x1 jam + tanggal. */
    public static final class WidgetJamMini
            extends SailfishWidgetProvider{
        @Override protected int variant429(){ return 1; }
    }
    /** Varian 1x1 suhu + kondisi. */
    public static final class WidgetSuhuMini
            extends SailfishWidgetProvider{
        @Override protected int variant429(){ return 2; }
    }
    /** Varian 2x1 jam + cuaca ringkas. */
    public static final class WidgetJamCuaca
            extends SailfishWidgetProvider{
        @Override protected int variant429(){ return 3; }
    }
    /** Varian 2x1 angin live. */
    public static final class WidgetAngin
            extends SailfishWidgetProvider{
        @Override protected int variant429(){ return 4; }
    }
    /** Varian 2x2 cuaca detail. */
    public static final class WidgetCuacaDetail
            extends SailfishWidgetProvider{
        @Override protected int variant429(){ return 5; }
    }
    /** Varian 2x2 matahari + bulan. */
    public static final class WidgetMatahariBulan
            extends SailfishWidgetProvider{
        @Override protected int variant429(){ return 6; }
    }
    /** Varian 4x1 bar tipis. */
    public static final class WidgetBarTipis
            extends SailfishWidgetProvider{
        @Override protected int variant429(){ return 7; }
    }
    /** Varian 4x2 hari besar + musim. */
    public static final class WidgetHariBesar
            extends SailfishWidgetProvider{
        @Override protected int variant429(){ return 8; }
    }
    /** Varian 4x3 dashboard lengkap. */
    public static final class WidgetDashboard
            extends SailfishWidgetProvider{
        @Override protected int variant429(){ return 9; }
    }
}
