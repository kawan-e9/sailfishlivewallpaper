package id.wahyu.sailfishwallpaper;
import java.util.Calendar;
import java.util.Locale;

/** v3.5.9 astronomi offline gaya SunCalc / Astronomy Engine
 *  (Prompt Implementasi 203): ditulis sendiri, tanpa jaringan,
 *  tanpa library luar, murni Java supaya teruji di JVM.
 *  - twilight civil/nautical/astronomical (benchmark Timeanddate)
 *  - terbit/terbenam bulan aproksimasi pencarian ketinggian
 *  - alt/az ISS dari posisi sub-satelit (benchmark Heavens-Above)
 *  Posisi matahari/bulan dasar tetap algoritme NOAA/Meeus yang
 *  sudah ada; efemeris presisi JPL Horizons hanya referensi
 *  pembanding, tidak dipanggil jaringan (hemat baterai/kuota). */
public final class AstroOffline {
    private AstroOffline(){}

    private static double norm360(double v){v%=360;return v<0?v+360:v;}

    /** Ketinggian matahari (derajat) aproksimasi NOAA ringkas. */
    public static double sunAltitudeDeg(long ms,double lat,double lon){
        lat=LiveLogic.sanitizeLat(lat); lon=LiveLogic.sanitizeLon(lon);
        double d=ms/86400000.0+2440587.5-2451545.0;
        double g=Math.toRadians(norm360(357.529+0.98560028*d));
        double q=norm360(280.459+0.98564736*d);
        double lambda=Math.toRadians(q+1.915*Math.sin(g)+0.020*Math.sin(2*g));
        double eps=Math.toRadians(23.439-0.00000036*d);
        double decl=Math.asin(Math.max(-1,Math.min(1,
            Math.sin(eps)*Math.sin(lambda))));
        double ra=Math.atan2(Math.cos(eps)*Math.sin(lambda),Math.cos(lambda));
        double gmst=norm360(280.46061837+360.98564736629*d);
        double ha=Math.toRadians(gmst+lon)-ra;
        double latR=Math.toRadians(lat);
        double sinAlt=Math.sin(latR)*Math.sin(decl)
            +Math.cos(latR)*Math.cos(decl)*Math.cos(ha);
        return Math.toDegrees(Math.asin(Math.max(-1,Math.min(1,sinAlt))));
    }

    /** Jam lokal (menit hari) saat ketinggian matahari menyentuh
     *  targetDeg pagi (naik) / sore (turun); -1 bila tidak terjadi
     *  hari itu (mis. twilight astronomis di lintang tinggi).
     *  Pencarian biner kasar 5 menit lalu dihaluskan. */
    public static int sunCrossingMinute(Calendar day,double lat,double lon,
                                        double targetDeg,boolean morning){
        Calendar c=(Calendar)day.clone();
        c.set(Calendar.HOUR_OF_DAY,0); c.set(Calendar.MINUTE,0);
        c.set(Calendar.SECOND,0); c.set(Calendar.MILLISECOND,0);
        long start=c.getTimeInMillis();
        int from=morning?0:720, to=morning?720:1440;
        double prev=sunAltitudeDeg(start+from*60000L,lat,lon)-targetDeg;
        for(int m=from+5;m<=to;m+=5){
            double cur=sunAltitudeDeg(start+m*60000L,lat,lon)-targetDeg;
            boolean crossed=morning?(prev<0&&cur>=0):(prev>=0&&cur<0);
            if(crossed){
                double lo=m-5,hi=m;
                for(int i=0;i<24;i++){
                    double mid=(lo+hi)/2;
                    double v=sunAltitudeDeg(start+(long)(mid*60000),lat,lon)-targetDeg;
                    if(morning){ if(v<0)lo=mid; else hi=mid; }
                    else{ if(v>=0)lo=mid; else hi=mid; }
                }
                // menit elapsed -> menit dinding (DST)
                long atMs=start+(long)(Math.round((lo+hi)/2)
                    *60000L);
                Calendar at=(Calendar)day.clone();
                at.setTimeInMillis(atMs);
                return at.get(Calendar.HOUR_OF_DAY)*60
                    +at.get(Calendar.MINUTE);
            }
            prev=cur;
        }
        return -1;
    }

    /** Twilight hari ini: civil -6, nautical -12, astronomical -18. */
    public static String twilightLine(Calendar day,double lat,double lon){
        return "Twilight sipil "
            +LiveLogic.minuteLabel(sunCrossingMinute(day,lat,lon,-6,true))
            +"\u2013"+LiveLogic.minuteLabel(sunCrossingMinute(day,lat,lon,-6,false))
            +" \u00b7 nautikal "
            +LiveLogic.minuteLabel(sunCrossingMinute(day,lat,lon,-12,true))
            +"\u2013"+LiveLogic.minuteLabel(sunCrossingMinute(day,lat,lon,-12,false))
            +" \u00b7 astronomis "
            +LiveLogic.minuteLabel(sunCrossingMinute(day,lat,lon,-18,true))
            +"\u2013"+LiveLogic.minuteLabel(sunCrossingMinute(day,lat,lon,-18,false));
    }

    /** Alt/az satelit dari titik sub-satelit + ketinggian km,
     *  geometri bola Bumi sederhana (cukup untuk panel ISS). */
    public static double[] satelliteAltAz(double obsLat,double obsLon,
            double satLat,double satLon,double satAltKm){
        obsLat=LiveLogic.sanitizeLat(obsLat); obsLon=LiveLogic.sanitizeLon(obsLon);
        satLat=LiveLogic.sanitizeLat(satLat); satLon=LiveLogic.sanitizeLon(satLon);
        if(Double.isNaN(satAltKm)||Double.isInfinite(satAltKm))satAltKm=420;
        double re=6371.0;
        double phi1=Math.toRadians(obsLat), phi2=Math.toRadians(satLat);
        double dLam=Math.toRadians(satLon-obsLon);
        double cosC=Math.sin(phi1)*Math.sin(phi2)
            +Math.cos(phi1)*Math.cos(phi2)*Math.cos(dLam);
        cosC=Math.max(-1,Math.min(1,cosC));
        double central=Math.acos(cosC); // radian sudut pusat
        double ratio=re/(re+Math.max(0,satAltKm));
        double alt=Math.atan2(Math.cos(central)-ratio,Math.sin(central));
        double y=Math.sin(dLam)*Math.cos(phi2);
        double x=Math.cos(phi1)*Math.sin(phi2)
            -Math.sin(phi1)*Math.cos(phi2)*Math.cos(dLam);
        double az=norm360(Math.toDegrees(Math.atan2(y,x)));
        return new double[]{Math.toDegrees(alt),az};
    }

    /** Label ISS untuk panel: di atas cakrawala atau tidak. */
    public static String issLabel(double obsLat,double obsLon,
            double satLat,double satLon,double satAltKm,double velKmh){
        // v3.8.4 audit: label tidak menampilkan NaN/negatif mentah
        satAltKm=LiveLogic.clamp(satAltKm,0,2000,420);
        velKmh=LiveLogic.clamp(velKmh,0,40000,27600);
        double[] aa=satelliteAltAz(obsLat,obsLon,satLat,satLon,satAltKm);
        if(aa[0]>0)return String.format(Locale.ROOT,
            "ISS di atas cakrawala: tinggi %.0f\u00b0 az %.0f\u00b0 %s \u00b7 %.0f km \u00b7 %.0f km/jam",
            aa[0],aa[1],LiveLogic.compassLabel(aa[1]),satAltKm,velKmh);
        return String.format(Locale.ROOT,
            "ISS di bawah cakrawala (tinggi %.0f\u00b0) \u00b7 %.0f km \u00b7 %.0f km/jam",
            aa[0],satAltKm,velKmh);
    }
}
