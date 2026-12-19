package id.wahyu.sailfishwallpaper;
import android.content.Context;
import android.content.SharedPreferences;

/** Repository multi-provider gratis tanpa key.
 *
 *  v4.0.49 perintah Wahyu: fitur API key opsional DIHAPUS
 *  total (panel, adapter Visual Crossing/Tomorrow.io/
 *  WeatherAPI.com/AccuWeather/AirLabs/AviationStack, dan
 *  URL proxy). Yang tersisa hanya sumber gratis:
 *   Cuaca   : Open-Meteo -> MET Norway -> NOAA/NWS (AS)
 *             -> cache terakhir-bagus + astronomi offline.
 *   Pesawat : OpenSky -> adsb.fi -> cache segar terakhir.
 *   Langit  : ISS wheretheiss.at + hitungan offline.
 *  Key/proxy lama yang mungkin tersimpan di HP dibersihkan
 *  sekali oleh purgeRemovedKeyProviders449.
 *
 *  Cache TTL: cuaca 10 mnt, pesawat 5 mnt, ISS 5 mnt;
 *  data statis/astronomi dihitung lokal tanpa jaringan. */
public final class DataProviders {
    private DataProviders(){}

    public static final long TTL_WEATHER_MS=10*60*1000L;
    public static final long TTL_FLIGHT_MS=5*60*1000L;
    public static final long TTL_ISS_MS=5*60*1000L;
    public static final long TTL_AUX_MS=30*60*1000L;

    private static SharedPreferences prefs(Context c){
        return c.getSharedPreferences("sailfish_wallpaper",Context.MODE_PRIVATE); }

    /** v4.0.49 migrasi: hapus key/proxy provider lama dari
     *  prefs HP (fitur sudah dibuang, nilainya tidak boleh
     *  tertinggal). Idempoten, aman dipanggil tiap buka panel. */
    public static void purgeRemovedKeyProviders449(Context c){
        SharedPreferences p=prefs(c);
        String[] ids={"visualCrossing","tomorrow","weatherApi",
            "accuWeather","airLabs","aviationStack"};
        boolean dirty=p.contains("providerProxyBase");
        for(String id:ids)if(p.contains("apiKey_"+id))dirty=true;
        if(!dirty)return;
        SharedPreferences.Editor e=p.edit();
        e.remove("providerProxyBase");
        for(String id:ids){
            e.remove("apiKey_"+id).remove("try_"+id)
             .remove("brkFail_"+id).remove("brkOpen_"+id);
            resetHealth429(e,id);
        }
        e.apply();
    }

    /** Circuit breaker per provider (prefs privat): gagal 3x
     *  beruntun = provider dilewati selama cooldown, fallback
     *  berikutnya langsung dipakai tanpa menunggu timeout. */
    public static boolean breakerAllows(Context c,String id){
        SharedPreferences p=prefs(c);
        return !LiveLogic.breakerOpen(p.getInt("brkFail_"+id,0),
            p.getLong("brkOpen_"+id,0),System.currentTimeMillis());
    }
    public static synchronized void breakerSuccess(Context c,String id){
        prefs(c).edit().remove("brkFail_"+id).remove("brkOpen_"+id).apply();
    }
    public static synchronized void breakerFailure(Context c,String id){
        // read-modify-write atomik antar generasi refresh
        SharedPreferences p=prefs(c);
        int n=p.getInt("brkFail_"+id,0)+1;
        p.edit().putInt("brkFail_"+id,n)
            .putLong("brkOpen_"+id,System.currentTimeMillis()).apply();
    }
    public static String weatherChainLabel(){
        return "Open-Meteo \u2192 MET Norway \u2192 NOAA (AS) "
            +"\u2192 cache+offline";
    }
    public static String flightChainLabel(){
        return "OpenSky \u2192 adsb.fi \u2192 cache";
    }

    /** v4.0.29 kesehatan provider: EWMA sukses + latensi
     *  persisten per provider. Urutan fallback cuaca mengikuti
     *  skor ini; breaker tetap gerbang keras di atasnya. */
    public static synchronized void recordHealth429(Context c,
            String id,boolean ok,long latencyMs){
        SharedPreferences p=prefs(c);
        double okEwma=LiveLogic.ewma429(
            p.getFloat("healthOk_"+id,-1f),ok?1.0:0.0);
        double msEwma=LiveLogic.ewma429(
            p.getFloat("healthMs_"+id,-1f),
            Math.max(0,Math.min(latencyMs,60000L)));
        p.edit().putFloat("healthOk_"+id,(float)okEwma)
            .putFloat("healthMs_"+id,(float)msEwma)
            .putLong("healthAt_"+id,System.currentTimeMillis())
            .apply();
    }
    public static double healthScore429(Context c,String id){
        SharedPreferences p=prefs(c);
        return LiveLogic.providerHealthScore429(
            p.getFloat("healthOk_"+id,-1f),
            p.getFloat("healthMs_"+id,-1f),
            p.getInt("brkFail_"+id,0));
    }
    static void resetHealth429(SharedPreferences.Editor e,String id){
        e.remove("healthOk_"+id).remove("healthMs_"+id)
         .remove("healthAt_"+id);
    }
    /** Baris panel: provider cuaca terskor. */
    public static String healthPanel429(Context c){
        String[] ids={"openMeteo","metNorway","noaa"};
        String[] labels={"Open-Meteo","MET","NOAA"};
        StringBuilder b=new StringBuilder();
        for(int i=0;i<ids.length;i++){
            if(prefs(c).getLong("healthAt_"+ids[i],0)<=0)continue;
            if(b.length()>0)b.append(" \u00b7 ");
            b.append(labels[i]).append(" ")
             .append(Math.round(healthScore429(c,ids[i])));
        }
        return b.length()==0?"belum ada riwayat provider":b.toString();
    }
}
