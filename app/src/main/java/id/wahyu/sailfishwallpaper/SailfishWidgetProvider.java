package id.wahyu.sailfishwallpaper;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;
import java.util.Calendar;

/** v4.0.7 widget layar utama Sailfish: jam hidup
 *  (TextClock, tanpa update berkala), tempat + suhu +
 *  kondisi cuaca live, lanskap + musim + hari besar /
 *  fase bulan scene. Ketuk = buka aplikasi. Update dari
 *  selesainya refresh cuaca + tick 15 menit + periode
 *  sistem 30 menit; di-throttle 60 detik supaya refresh
 *  beruntun tidak membuang baterai. Tanpa kartu info di
 *  wallpaper (keputusan lama tetap): ini widget terpisah
 *  yang dipasang sendiri oleh pengguna di layar utama. */
public final class SailfishWidgetProvider
        extends AppWidgetProvider {
    private static volatile long lastUpdateMs=0;

    @Override public void onUpdate(Context ctx,
            AppWidgetManager mgr,int[] ids){
        for(int id:ids)updateOne(ctx,mgr,id);
        lastUpdateMs=System.currentTimeMillis();
    }

    /** Update semua widget terpasang (throttle 60 dtk). */
    public static void updateAll(Context ctx){
        if(ctx==null)return;
        long now=System.currentTimeMillis();
        if(now-lastUpdateMs<60_000L)return;
        try{
            Context app=ctx.getApplicationContext();
            AppWidgetManager mgr=AppWidgetManager.getInstance(app);
            int[] ids=mgr.getAppWidgetIds(new ComponentName(
                app,SailfishWidgetProvider.class));
            if(ids==null||ids.length==0)return;
            lastUpdateMs=now;
            for(int id:ids)updateOne(app,mgr,id);
        }catch(Throwable ignored){}
    }

    private static void updateOne(Context ctx,
            AppWidgetManager mgr,int id){
        try{
            RemoteViews rv=new RemoteViews(ctx.getPackageName(),
                R.layout.widget_sailfish);
            String key=Weather.countryKey(ctx);
            Calendar sceneCal=Weather.sceneCalendar(key);
            int month=sceneCal.get(Calendar.MONTH)+1;
            String place=Weather.place(ctx);
            double temp=Weather.temp(ctx);
            String cond=LiveLogic.weatherLabelId(
                Weather.code(ctx));
            rv.setTextViewText(R.id.widget_place,
                place+" \u00b7 "+Math.round(temp)+"\u00b0 "+cond);
            String holiday=null;
            if("KR".equals(key)||"JP".equals(key)){
                holiday=LiveLogic.resolveHolidayName(key,
                    sceneCal.get(Calendar.YEAR),month,
                    sceneCal.get(Calendar.DAY_OF_MONTH),
                    Weather.holidayLiveName(ctx,key));
            }
            rv.setTextViewText(R.id.widget_sub,
                LiveLogic.widgetSubLine(
                    Weather.landscapeLabel(key),
                    Weather.sceneSeasonLabel(key,
                        Weather.lat(ctx),month),
                    holiday,
                    SceneRenderer.moonPhaseName(
                        System.currentTimeMillis())));
            Intent open=new Intent(ctx,MainActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                |Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent pi=PendingIntent.getActivity(ctx,0,open,
                PendingIntent.FLAG_UPDATE_CURRENT
                |PendingIntent.FLAG_IMMUTABLE);
            rv.setOnClickPendingIntent(R.id.widget_root,pi);
            mgr.updateAppWidget(id,rv);
        }catch(Throwable ignored){}
    }
}
