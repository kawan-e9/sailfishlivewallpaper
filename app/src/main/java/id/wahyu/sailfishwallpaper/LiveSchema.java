package id.wahyu.sailfishwallpaper;

/** v3.5.9 skema data ternormalisasi (Prompt 203 lanjutan):
 *  semua provider dipetakan ke bentuk yang sama sebelum renderer
 *  membacanya. Murni Java, teruji; validasi rentang di sini. */
public final class LiveSchema {
    private LiveSchema(){}

    public static final class WeatherData {
        public final String source; public final int code;
        public final double tempC, windKmh, windDirDeg, gustKmh;
        public final int cloudPct, humidityPct; public final boolean isDay;
        public final long atMs;
        public WeatherData(String source,int code,double tempC,boolean isDay,
                int cloudPct,int humidityPct,double windKmh,double windDirDeg,
                double gustKmh,long atMs){
            this.source=source==null?"":source; this.code=code;
            this.tempC=LiveLogic.sanitizeTemp(tempC); this.isDay=isDay;
            this.cloudPct=LiveLogic.sanitizePercent(cloudPct);
            this.humidityPct=LiveLogic.sanitizeHumidity(humidityPct);
            this.windKmh=LiveLogic.sanitizeWind(windKmh);
            this.windDirDeg=LiveLogic.sanitizeWindDir(windDirDeg);
            this.gustKmh=LiveLogic.sanitizeWind(gustKmh);
            this.atMs=atMs;
        }
        public boolean fresh(long nowMs){
            return LiveLogic.ttlFresh(atMs,nowMs,10*60*1000L); }
    }

    public static final class AstronomyData {
        public final double sunAltDeg, sunAzDeg, moonAltDeg, moonAzDeg;
        public final double moonPhase; // 0 baru, 0,5 purnama
        public final int sunriseMin, sunsetMin;
        public final int civilDawnMin, civilDuskMin;
        public AstronomyData(double sunAltDeg,double sunAzDeg,
                double moonAltDeg,double moonAzDeg,double moonPhase,
                int sunriseMin,int sunsetMin,int civilDawnMin,int civilDuskMin){
            this.sunAltDeg=LiveLogic.clamp(sunAltDeg,-90,90,0);
            this.sunAzDeg=LiveLogic.sanitizeWindDir(sunAzDeg);
            this.moonAltDeg=LiveLogic.clamp(moonAltDeg,-90,90,-90);
            this.moonAzDeg=LiveLogic.sanitizeWindDir(moonAzDeg);
            double f=Double.isFinite(moonPhase)?moonPhase%1.0:0.0;
            this.moonPhase=f<0?f+1:f;
            this.sunriseMin=LiveLogic.sanitizeMinuteOfDay(sunriseMin);
            this.sunsetMin=LiveLogic.sanitizeMinuteOfDay(sunsetMin);
            this.civilDawnMin=LiveLogic.sanitizeMinuteOfDay(civilDawnMin);
            this.civilDuskMin=LiveLogic.sanitizeMinuteOfDay(civilDuskMin);
        }
        public boolean sunUp(){ return sunAltDeg>-0.833; }
        public boolean moonUp(){ return moonAltDeg>0; }
    }

    public static final class FlightData {
        public final String callsign, source, countryKey;
        public final double headingDeg, altitudeM, lat, lon;
        public final long atMs;
        public FlightData(String callsign,String source,String countryKey,
                double headingDeg,double altitudeM,double lat,double lon,long atMs){
            this.callsign=callsign==null?"":callsign.trim();
            this.source=source==null?"":source;
            this.countryKey=countryKey==null?"":countryKey;
            this.headingDeg=LiveLogic.sanitizeWindDir(headingDeg);
            this.altitudeM=LiveLogic.clamp(altitudeM,0,20000,10000);
            this.lat=LiveLogic.sanitizeLat(lat);
            this.lon=LiveLogic.sanitizeLon(lon);
            this.atMs=atMs;
        }
        public boolean fresh(long nowMs){
            return !callsign.isEmpty()
                &&LiveLogic.ttlFresh(atMs,nowMs,12*60*1000L); }
    }
}
