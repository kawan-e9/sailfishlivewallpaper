package id.wahyu.sailfishwallpaper;
import android.content.Context;
import android.content.SharedPreferences;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

/** v3.5.9 repository multi-provider (Prompt Implementasi 203).
 *
 *  Urutan fallback berlapis:
 *   Cuaca   : Open-Meteo -> MET Norway -> NOAA/NWS (wilayah AS,
 *             tanpa key) -> Visual Crossing -> Tomorrow.io ->
 *             WeatherAPI.com -> AccuWeather (empat terakhir hanya
 *             bila pengguna mengisi API key-nya sendiri) ->
 *             cache terakhir-bagus + astronomi offline.
 *   Pesawat : OpenSky -> adsb.fi -> AirLabs -> AviationStack
 *             (dua terakhir hanya bila key pengguna terisi) ->
 *             cache pesawat segar terakhir.
 *   Langit  : ISS wheretheiss.at (tanpa key) + hitungan offline
 *             AstroOffline (gaya SunCalc/Astronomy Engine, ditulis
 *             sendiri); katalog bintang terang subset Yale BSC yang
 *             bintangnya juga anggota Hipparcos/Gaia terang.
 *
 *  Keamanan API key: TIDAK ada key rahasia di source/APK/GitHub.
 *  Key opsional milik pengguna disimpan di SharedPreferences
 *  MODE_PRIVATE aplikasi ini saja, tidak pernah ditampilkan lagi
 *  sesudah disimpan, tidak ikut cadangan pengaturan/GitHub.
 *  Alternatif proxy: bila URL proxy diisi, permintaan provider
 *  ber-key dikirim ke proxy itu TANPA key (proxy/backend ringan
 *  milik pengguna yang menyimpan key di environment variable-nya;
 *  lihat DATA-SOURCES.md). Android native tidak terkena CORS;
 *  CORS hanya relevan bila proxy dipakai dari web/PWA.
 *
 *  Cache TTL data dinamis: cuaca 10 mnt, pesawat 5 mnt, ISS 5 mnt,
 *  provider ber-key dicoba paling sering 60 mnt (cuaca) / 30 mnt
 *  (pesawat) agar kuota free tier hemat; data statis/astronomi
 *  dihitung lokal tanpa jaringan. */
public final class DataProviders {
    private DataProviders(){}

    public static final long TTL_WEATHER_MS=10*60*1000L;
    public static final long TTL_FLIGHT_MS=5*60*1000L;
    public static final long TTL_ISS_MS=5*60*1000L;
    public static final long TTL_KEY_WEATHER_TRY_MS=60*60*1000L;
    public static final long TTL_KEY_FLIGHT_TRY_MS=30*60*1000L;
    public static final long TTL_AUX_MS=30*60*1000L;

    public static final String[] KEY_IDS={
        "visualCrossing","tomorrow","weatherApi","accuWeather",
        "airLabs","aviationStack"};
    public static final String[] KEY_LABELS={
        "Visual Crossing","Tomorrow.io","WeatherAPI.com","AccuWeather",
        "AirLabs","AviationStack"};

    private static SharedPreferences prefs(Context c){
        return c.getSharedPreferences("sailfish_wallpaper",Context.MODE_PRIVATE); }

    /** Key opsional pengguna; kosong = adapter itu dilewati. */
    public static String apiKey(Context c,String id){
        String k=prefs(c).getString("apiKey_"+id,"");
        return k==null?"":k.trim();
    }
    public static boolean hasKey(Context c,String id){
        return !apiKey(c,id).isEmpty()||!proxyBase(c).isEmpty();
    }
    /** Simpan/hapus key dari panel aplikasi. Nilai tidak pernah
     *  dikembalikan ke UI sesudah ini. */
    public static void saveKey(Context c,String id,String value){
        SharedPreferences.Editor e=prefs(c).edit();
        if(value==null||value.trim().isEmpty())e.remove("apiKey_"+id);
        else e.putString("apiKey_"+id,value.trim());
        // v3.8.7 key baru langsung dicoba: throttle/breaker lama
        // (dari key salah) tidak menahan sampai 60 mnt-4 jam
        e.remove("try_"+id).remove("brkFail_"+id)
         .remove("brkOpen_"+id).remove("weatherTryAt");
        resetHealth429(e,id); e
         .remove("weatherFailStreak").remove("flightTryAt")
         .remove("flightRetryAfter");
        e.apply();
    }
    /** URL proxy opsional (https), mis. https://proxy.example/sailfish */
    public static String proxyBase(Context c){
        String p=prefs(c).getString("providerProxyBase","");
        p=p==null?"":p.trim();
        // v3.6.0 audit: hanya https dengan host sah, tanpa kredensial
        // tertanam di URL (userinfo) dan tanpa spasi/kontrol
        // v3.8.7 skema huruf besar diterima; fragment ditolak
        // (parameter proxy jatuh ke fragment, tidak terkirim)
        if(!p.regionMatches(true,0,"https://",0,8))return "";
        try{
            java.net.URI u=new java.net.URI(p);
            if(u.getHost()==null||u.getUserInfo()!=null
                    ||u.getFragment()!=null)return "";
        }catch(Exception e){ return ""; }
        return p;
    }
    public static void saveProxyBase(Context c,String value){
        SharedPreferences.Editor e=prefs(c).edit();
        String v=value==null?"":value.trim();
        if(v.isEmpty())e.remove("providerProxyBase");
        else e.putString("providerProxyBase",v);
        // v3.8.7 proxy baru langsung dicoba semua provider
        for(String id:KEY_IDS)
            { e.remove("try_"+id).remove("brkFail_"+id)
             .remove("brkOpen_"+id); resetHealth429(e,id); }
        e.remove("weatherTryAt").remove("weatherFailStreak")
         .remove("flightTryAt").remove("flightRetryAfter");
        e.apply();
    }
    /** Bila proxy aktif: URL proxy?provider=..&lat=..&lon=.. (tanpa
     *  key dari HP). Selain itu null = panggil provider langsung
     *  dengan key pengguna. */
    public static String proxyUrl(Context c,String provider,double lat,double lon){
        String base=proxyBase(c);
        if(base.isEmpty())return null;
        String sep=base.contains("?")?"&":"?";
        return base+sep+"provider="+provider
            +"&lat="+String.format(java.util.Locale.US,"%.2f",lat)
            +"&lon="+String.format(java.util.Locale.US,"%.2f",lon);
    }
    public static String enc(String v){
        try{ return URLEncoder.encode(v==null?"":v,"UTF-8"); }
        catch(UnsupportedEncodingException e){ return v; }
    }
    /** Nama provider ber-key yang siap (key/proxy terisi), untuk
     *  panel; nilainya sendiri tidak pernah ditampilkan. */
    public static String configuredKeyProviders(Context c){
        StringBuilder b=new StringBuilder();
        for(int i=0;i<KEY_IDS.length;i++){
            if(apiKey(c,KEY_IDS[i]).isEmpty())continue;
            if(b.length()>0)b.append(", ");
            b.append(KEY_LABELS[i]);
        }
        if(!proxyBase(c).isEmpty()){
            if(b.length()>0)b.append(", ");
            b.append("proxy");
        }
        return b.length()==0?"tidak ada (semua tanpa key)":b.toString();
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
        return "Open-Meteo \u2192 MET Norway \u2192 NOAA (AS) \u2192 "
            +"Visual Crossing \u2192 Tomorrow.io \u2192 WeatherAPI "
            +"\u2192 AccuWeather \u2192 cache+offline";
    }
    public static String flightChainLabel(){
        return "OpenSky \u2192 adsb.fi \u2192 AirLabs \u2192 "
            +"AviationStack \u2192 cache";
    }

    /** v4.0.29 kesehatan provider: EWMA sukses + latensi
     *  persisten per provider. Urutan fallback cuaca mengikuti
     *  skor ini; breaker tetap gerbang keras di atasnya.
     *  Key/proxy baru mereset kesehatan (saveKey/saveProxyBase
     *  ikut menghapusnya lewat resetHealth429). */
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
    /** Baris panel: provider cuaca terskor, tanpa nilai key. */
    public static String healthPanel429(Context c){
        String[] ids={"openMeteo","metNorway","noaa",
            "visualCrossing","tomorrow","weatherApi","accuWeather"};
        String[] labels={"Open-Meteo","MET","NOAA","Visual Crossing",
            "Tomorrow","WeatherAPI","AccuWeather"};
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
