package id.wahyu.sailfishwallpaper;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Map;

/** v3.5.4 snapshot keadaan live terpusat: cuaca, matahari, pesawat,
 *  lokasi, dan meta kesegaran dalam satu objek immutable. Dipakai
 *  LiveEngine untuk cache cadangan terakhir-bagus (lastGood) yang
 *  bisa dipulihkan bila fetch gagal total / prefs kosong, dan untuk
 *  status di panel aplikasi. encode/decode murni (tanpa Android)
 *  supaya teruji otomatis. */
public final class LiveState {
    public final int code; public final double temp;
    public final int cloudCover, cloudLow, cloudMid, cloudHigh;
    public final double windSpeed, windDir, windGust;
    public final int humidity; public final double dewPoint, visibilityKm;
    public final double uvIndex; public final int aqi, seoulAqi;
    public final double rainNextHour; public final float kasagumoAlpha;
    public final int minutesSinceRainEnd;
    public final int sunriseMin, sunsetMin; public final boolean isDay;
    public final double lat, lon; public final String place, countryKey;
    public final String flightCallsign; public final float flightHeading, flightAltitude;
    public final long flightAt, weatherAt; public final String source;

    public LiveState(int code,double temp,int cloudCover,int cloudLow,int cloudMid,
            int cloudHigh,double windSpeed,double windDir,double windGust,
            int humidity,double dewPoint,double visibilityKm,double uvIndex,
            int aqi,int seoulAqi,double rainNextHour,float kasagumoAlpha,
            int minutesSinceRainEnd,int sunriseMin,int sunsetMin,boolean isDay,
            double lat,double lon,String place,String countryKey,
            String flightCallsign,float flightHeading,float flightAltitude,
            long flightAt,long weatherAt,String source){
        this.code=code; this.temp=temp; this.cloudCover=cloudCover;
        this.cloudLow=cloudLow; this.cloudMid=cloudMid; this.cloudHigh=cloudHigh;
        this.windSpeed=windSpeed; this.windDir=windDir; this.windGust=windGust;
        this.humidity=humidity; this.dewPoint=dewPoint;
        this.visibilityKm=visibilityKm; this.uvIndex=uvIndex;
        this.aqi=aqi; this.seoulAqi=seoulAqi; this.rainNextHour=rainNextHour;
        this.kasagumoAlpha=kasagumoAlpha;
        this.minutesSinceRainEnd=minutesSinceRainEnd;
        this.sunriseMin=sunriseMin; this.sunsetMin=sunsetMin; this.isDay=isDay;
        this.lat=lat; this.lon=lon;
        this.place=place==null?"":place;
        this.countryKey=countryKey==null?"OTHER":countryKey;
        this.flightCallsign=flightCallsign==null?"":flightCallsign;
        this.flightHeading=flightHeading; this.flightAltitude=flightAltitude;
        this.flightAt=flightAt; this.weatherAt=weatherAt;
        this.source=source==null?"":source;
    }

    public long weatherAgeMinutes(long nowMs){
        return LiveLogic.ageMinutes(weatherAt,nowMs);
    }
    public boolean flightFresh(long nowMs){
        return !flightCallsign.isEmpty()
            &&LiveLogic.ageMinutes(flightAt,nowMs)<12;
    }

    private static String enc(String s){
        try{ return URLEncoder.encode(s==null?"":s,"UTF-8"); }
        catch(UnsupportedEncodingException e){ return ""; }
    }
    private static String dec(String s){
        try{ return URLDecoder.decode(s==null?"":s,"UTF-8"); }
        catch(Exception e){ return ""; }
    }

    /** Format baris key=value, stabil antar versi. */
    public String encode(){
        StringBuilder b=new StringBuilder();
        b.append("v=1\n");
        b.append("code=").append(code).append('\n');
        b.append("temp=").append(temp).append('\n');
        b.append("cloud=").append(cloudCover).append('\n');
        b.append("cloudLow=").append(cloudLow).append('\n');
        b.append("cloudMid=").append(cloudMid).append('\n');
        b.append("cloudHigh=").append(cloudHigh).append('\n');
        b.append("wind=").append(windSpeed).append('\n');
        b.append("windDir=").append(windDir).append('\n');
        b.append("gust=").append(windGust).append('\n');
        b.append("hum=").append(humidity).append('\n');
        b.append("dew=").append(dewPoint).append('\n');
        b.append("vis=").append(visibilityKm).append('\n');
        b.append("uv=").append(uvIndex).append('\n');
        b.append("aqi=").append(aqi).append('\n');
        b.append("seoulAqi=").append(seoulAqi).append('\n');
        b.append("rainNext=").append(rainNextHour).append('\n');
        b.append("kasagumo=").append(kasagumoAlpha).append('\n');
        b.append("minRain=").append(minutesSinceRainEnd).append('\n');
        b.append("sunrise=").append(sunriseMin).append('\n');
        b.append("sunset=").append(sunsetMin).append('\n');
        b.append("isDay=").append(isDay?1:0).append('\n');
        b.append("lat=").append(lat).append('\n');
        b.append("lon=").append(lon).append('\n');
        b.append("place=").append(enc(place)).append('\n');
        b.append("countryKey=").append(enc(countryKey)).append('\n');
        b.append("flight=").append(enc(flightCallsign)).append('\n');
        b.append("flightHeading=").append(flightHeading).append('\n');
        b.append("flightAlt=").append(flightAltitude).append('\n');
        b.append("flightAt=").append(flightAt).append('\n');
        b.append("weatherAt=").append(weatherAt).append('\n');
        b.append("source=").append(enc(source)).append('\n');
        return b.toString();
    }

    /** null bila teks rusak / bukan snapshot. */
    public static LiveState decode(String text){
        if(text==null||text.isEmpty())return null;
        Map<String,String> m=new HashMap<>();
        for(String line:text.split("\n")){
            int eq=line.indexOf('=');
            if(eq>0)m.put(line.substring(0,eq),line.substring(eq+1).trim());
        }
        if(!"1".equals(m.get("v")))return null;
        try{
            return new LiveState(
                Integer.parseInt(m.get("code")),
                Double.parseDouble(m.get("temp")),
                Integer.parseInt(m.get("cloud")),
                Integer.parseInt(m.get("cloudLow")),
                Integer.parseInt(m.get("cloudMid")),
                Integer.parseInt(m.get("cloudHigh")),
                Double.parseDouble(m.get("wind")),
                Double.parseDouble(m.get("windDir")),
                Double.parseDouble(m.get("gust")),
                Integer.parseInt(m.get("hum")),
                Double.parseDouble(m.get("dew")),
                Double.parseDouble(m.get("vis")),
                Double.parseDouble(m.get("uv")),
                Integer.parseInt(m.get("aqi")),
                Integer.parseInt(m.get("seoulAqi")),
                Double.parseDouble(m.get("rainNext")),
                Float.parseFloat(m.get("kasagumo")),
                Integer.parseInt(m.get("minRain")),
                Integer.parseInt(m.get("sunrise")),
                Integer.parseInt(m.get("sunset")),
                "1".equals(m.get("isDay")),
                Double.parseDouble(m.get("lat")),
                Double.parseDouble(m.get("lon")),
                dec(m.get("place")), dec(m.get("countryKey")),
                dec(m.get("flight")),
                Float.parseFloat(m.get("flightHeading")),
                Float.parseFloat(m.get("flightAlt")),
                Long.parseLong(m.get("flightAt")),
                Long.parseLong(m.get("weatherAt")),
                dec(m.get("source")));
        }catch(Exception e){ return null; }
    }
}
