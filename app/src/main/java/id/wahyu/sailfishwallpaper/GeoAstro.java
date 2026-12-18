package id.wahyu.sailfishwallpaper;

import java.util.Calendar;
import java.util.Locale;

/** Panel koordinat & astronomi orisinal v2.7.1.
 *  Pelajaran dari aplikasi peta/astronomi: format koordinat beragam,
 *  azimuth/ketinggian matahari-bulan, panjang siang, fase berikutnya.
 *  Semua hitungan ditulis sendiri (aproksimasi astronomi standar). */
final class GeoAstro {
    private GeoAstro(){}

    static String decimal(double lat,double lon){
        return String.format(Locale.ROOT,"%.6f, %.6f",lat,lon);
    }
    private static String dmsOne(double v,String pos,String neg){
        if(Double.isNaN(v)||Double.isInfinite(v))v=0;
        String h=v>=0?pos:neg; v=Math.abs(v);
        int d=(int)v; double mFull=(v-d)*60; int m=(int)mFull;
        double s=Math.round((mFull-m)*600)/10.0;
        // v3.8.4 audit: detik 60,0" harus carry ke menit/derajat
        if(s>=60){ s=0; if(++m>=60){ m=0; d++; } }
        return String.format(Locale.ROOT,"%d°%02d'%04.1f\"%s",d,m,s,h);
    }
    static String dms(double lat,double lon){
        return dmsOne(lat,"LU","LS")+" "+dmsOne(lon,"BT","BB");
    }
    /** UTM WGS84 (aproksimasi deret standar). */
    static String utm(double lat,double lon){
        if(Double.isNaN(lat)||Double.isNaN(lon)
                ||Double.isInfinite(lat)||Double.isInfinite(lon))
            return "UTM —";
        lat=LiveLogic.sanitizeLat(lat); lon=LiveLogic.sanitizeLon(lon);
        if(lat<-80||lat>84) return "UTM —";
        int zone=(int)((lon+180)/6)+1;
        double lon0=Math.toRadians((zone-1)*6-180+3);
        double a=6378137.0, f=1/298.257223563, k0=0.9996;
        double e2=f*(2-f), ep2=e2/(1-e2);
        double phi=Math.toRadians(lat), lam=Math.toRadians(lon);
        double sinP=Math.sin(phi), cosP=Math.cos(phi), tanP=Math.tan(phi);
        double n=a/Math.sqrt(1-e2*sinP*sinP);
        double t=tanP*tanP, c=ep2*cosP*cosP, A=(lam-lon0)*cosP;
        double m=a*((1-e2/4-3*e2*e2/64-5*e2*e2*e2/256)*phi
            -(3*e2/8+3*e2*e2/32+45*e2*e2*e2/1024)*Math.sin(2*phi)
            +(15*e2*e2/256+45*e2*e2*e2/1024)*Math.sin(4*phi)
            -(35*e2*e2*e2/3072)*Math.sin(6*phi));
        double x=k0*n*(A+(1-t+c)*A*A*A/6
            +(5-18*t+t*t+72*c-58*ep2)*Math.pow(A,5)/120)+500000;
        double y=k0*(m+n*tanP*(A*A/2+(5-t+9*c+4*c*c)*Math.pow(A,4)/24
            +(61-58*t+t*t+600*c-330*ep2)*Math.pow(A,6)/720));
        if(lat<0)y+=10000000;
        String band="CDEFGHJKLMNPQRSTUVWX".substring(
            Math.max(0,Math.min(19,(int)((lat+80)/8)))).substring(0,1);
        return String.format(Locale.ROOT,"UTM %d%s %.0fE %.0fN",zone,band,x,y);
    }
    /** Open Location Code (Plus Code) 10 digit, implementasi sendiri. */
    static String plusCode(double lat,double lon){
        if(Double.isNaN(lat)||Double.isNaN(lon)
                ||Double.isInfinite(lat)||Double.isInfinite(lon))
            return "—";
        String alpha="23456789CFGHJMPQRVWX";
        double la=Math.max(-90,Math.min(89.999999,lat))+90;
        double lo=((lon+180)%360+360)%360;
        StringBuilder sb=new StringBuilder();
        double laRes=20, loRes=20;
        for(int i=0;i<5;i++){
            int laD=(int)(la/laRes), loD=(int)(lo/loRes);
            sb.append(alpha.charAt(laD)).append(alpha.charAt(loD));
            la-=laD*laRes; lo-=loD*loRes; laRes/=20; loRes/=20;
            if(i==3)sb.append('+');
        }
        return sb.toString();
    }
    static String compass(double az){
        if(Double.isNaN(az)||Double.isInfinite(az))return "—";
        String[] d={"U","UTL","TL","TTL","T","TTG","TG","STG",
                    "S","SBD","BD","BBD","B","BBL","BL","UBL"};
        return d[(int)Math.round(((az%360)+360)%360/22.5)%16];
    }
    private static double norm360(double v){v%=360;return v<0?v+360:v;}
    /** Alt/az matahari (derajat), aproksimasi NOAA ringkas. */
    static double[] sunAltAz(long ms,double lat,double lon){
        double[] out=new double[2];
        sunAltAzInto(ms,lat,lon,out);
        return out;
    }
    /** v4.0.3 versi tanpa alokasi untuk renderer:
     *  out[0]=ketinggian, out[1]=azimuth (derajat). */
    static void sunAltAzInto(long ms,double lat,double lon,
                             double[] out){
        double jd=ms/86400000.0+2440587.5;
        double t=(jd-2451545.0)/36525.0;
        double l0=norm360(280.46646+t*(36000.76983+0.0003032*t));
        double m=357.52911+t*(35999.05029-0.0001537*t);
        double mr=Math.toRadians(m);
        double c=(1.914602-t*(0.004817+0.000014*t))*Math.sin(mr)
            +(0.019993-0.000101*t)*Math.sin(2*mr)+0.000289*Math.sin(3*mr);
        double trueLon=l0+c;
        double omega=125.04-1934.136*t;
        double lambda=trueLon-0.00569-0.00478*Math.sin(Math.toRadians(omega));
        double eps=23.4392911-0.0000004*(jd-2451545.0);
        double lamR=Math.toRadians(lambda), epsR=Math.toRadians(eps);
        double ra=Math.atan2(Math.cos(epsR)*Math.sin(lamR),Math.cos(lamR));
        double dec=Math.asin(Math.max(-1,Math.min(1,
            Math.sin(epsR)*Math.sin(lamR))));
        double lst=Math.toRadians(LiveLogic.lstHours(ms,lon)*15.0);
        double ha=lst-ra;
        double phi=Math.toRadians(lat);
        double alt=Math.asin(Math.max(-1,Math.min(1,
            Math.sin(dec)*Math.sin(phi)
            +Math.cos(dec)*Math.cos(phi)*Math.cos(ha))));
        double az=Math.atan2(Math.sin(ha),
            Math.cos(ha)*Math.sin(phi)-Math.tan(dec)*Math.cos(phi));
        out[0]=Math.toDegrees(alt);
        out[1]=norm360(Math.toDegrees(az)+180);
    }
    static String sunLine(long ms,double lat,double lon){
        double[] a=sunAltAz(ms,lat,lon);
        return String.format(Locale.ROOT,"Matahari az %.0f° %s · tinggi %.1f°",
            a[1],compass(a[1]),a[0]);
    }
    static String moonLine(long ms,double lat,double lon){
        double[] a=SceneRenderer.moonAltAz(ms,lat,lon);
        return String.format(Locale.ROOT,"Bulan az %.0f° %s · tinggi %.1f°",
            a[1],compass(a[1]),a[0]);
    }
    /** Hari menuju purnama & bulan baru berikutnya (aproksimasi sinodis). */
    static String nextMoon(long ms){
        double f=SceneRenderer.moonPhaseFraction(ms);
        double syn=29.53058867;
        double toFull=((0.5-f)%1+1)%1*syn;
        double toNew=((1.0-f)%1)*syn;
        return String.format(Locale.ROOT,"Purnama %.1f hari lagi · bulan baru %.1f hari lagi",
            toFull,toNew);
    }
    static String dayLine(Calendar cal,double lat,double lon){
        double[] st=SceneRenderer.sunTimes(cal,lat,lon);
        double len=st[1]>=st[0]?st[1]-st[0]
            :st[1]+24-st[0]; // tenggelam lewat tengah malam
        int h=(int)len, m=(int)Math.round((len-h)*60);
        if(m>=60){ m=0; h++; } // v3.8.4 audit: bukan "12j 60m"
        double noon=((st[0]+len/2)%24+24)%24;
        return String.format(Locale.ROOT,
            "Siang %dj %02dm · tengah hari matahari %02d:%02d · sidereal %.2fj",
            h,m,(int)noon,(int)((noon%1)*60),
            LiveLogic.lstHours(cal.getTimeInMillis(),lon));
    }
    /** Menit lokal saat ketinggian matahari menyilang alt
     *  target (pagi naik / petang turun), -1 bila tidak ada.
     *  Dipindai per 2 menit dari alt/az efemeris yang sama
     *  dengan renderer (referensi Sun Seeker/Solar Watch). */
    private static int sunAltCrossingMinute(Calendar cal,
            double lat,double lon,double targetAlt,boolean morning){
        Calendar day=(Calendar)cal.clone();
        day.set(Calendar.HOUR_OF_DAY,0); day.set(Calendar.MINUTE,0);
        day.set(Calendar.SECOND,0); day.set(Calendar.MILLISECOND,0);
        long start=day.getTimeInMillis();
        double[] aa=new double[2]; double prev=Double.NaN;
        for(int min=0;min<=1440;min+=2){
            sunAltAzInto(start+min*60000L,lat,lon,aa);
            if(!Double.isNaN(prev)){
                boolean crossed=morning
                    ?(prev<targetAlt&&aa[0]>=targetAlt)
                    :(prev>=targetAlt&&aa[0]<targetAlt);
                if(crossed){
                    // v4.0.23 audit DST: min adalah menit
                    // elapsed sejak tengah malam; label harus
                    // menit dinding (hari transisi 23/25 jam
                    // dulu meleset 1 jam).
                    Calendar at=(Calendar)cal.clone();
                    at.setTimeInMillis(start+min*60000L);
                    return at.get(Calendar.HOUR_OF_DAY)*60
                        +at.get(Calendar.MINUTE);
                }
            }
            prev=aa[0];
        }
        return -1;
    }
    private static String hhmm(int minute){
        return minute<0?"—":String.format(Locale.ROOT,
            "%02d:%02d",minute/60,minute%60);
    }
    /** Golden hour (-4..+6) & blue hour (-6..-4) pagi/petang,
     *  azimuth terbit/tenggelam, fase cahaya sekarang, dan
     *  keselarasan landmark — gaya Sunlitt/Sun Seeker. */
    static String goldenBlueLine(long ms,Calendar cal,
            double lat,double lon){
        int gAm0=sunAltCrossingMinute(cal,lat,lon,-4,true);
        int gAm1=sunAltCrossingMinute(cal,lat,lon,6,true);
        int gPm0=sunAltCrossingMinute(cal,lat,lon,6,false);
        int gPm1=sunAltCrossingMinute(cal,lat,lon,-4,false);
        int bAm0=sunAltCrossingMinute(cal,lat,lon,-6,true);
        int bPm1=sunAltCrossingMinute(cal,lat,lon,-6,false);
        double[] now=sunAltAz(ms,lat,lon);
        String align=LiveLogic.landmarkAlignment(now[1]);
        return "Golden hour pagi "+hhmm(gAm0)+"\u2013"+hhmm(gAm1)
            +" \u00b7 petang "+hhmm(gPm0)+"\u2013"+hhmm(gPm1)+"\n"
            +"Blue hour pagi "+hhmm(bAm0)+"\u2013"+hhmm(gAm0)
            +" \u00b7 petang "+hhmm(gPm1)+"\u2013"+hhmm(bPm1)+"\n"
            +"Sekarang "+LiveLogic.sunPhaseName(now[0])
            +" \u00b7 elevasi "+String.format(Locale.ROOT,"%.1f",now[0])
            +"\u00b0 \u00b7 azimuth "+String.format(Locale.ROOT,"%.0f",now[1])
            +"\u00b0 "+compass(now[1])
            +(align.isEmpty()?""
                :" \u00b7 sejajar "+align+" (landmark)");
    }
    static String sunriseAzimuthLine(Calendar cal,
            double lat,double lon){
        Calendar day=(Calendar)cal.clone();
        day.set(Calendar.HOUR_OF_DAY,0); day.set(Calendar.MINUTE,0);
        day.set(Calendar.SECOND,0); day.set(Calendar.MILLISECOND,0);
        long start=day.getTimeInMillis();
        int rise=sunAltCrossingMinute(cal,lat,lon,-0.833,true);
        int set=sunAltCrossingMinute(cal,lat,lon,-0.833,false);
        double[] aa=new double[2];
        String r="—", s="—";
        if(rise>=0){ sunAltAzInto(start+rise*60000L,lat,lon,aa);
            r=String.format(Locale.ROOT,"%.0f\u00b0 %s",aa[1],compass(aa[1])); }
        if(set>=0){ sunAltAzInto(start+set*60000L,lat,lon,aa);
            s=String.format(Locale.ROOT,"%.0f\u00b0 %s",aa[1],compass(aa[1])); }
        return "Azimuth terbit "+r+" \u00b7 tenggelam "+s
            +" (bergeser musim)";
    }
    static String panel(long ms,Calendar cal,double lat,double lon){
        lat=LiveLogic.sanitizeLat(lat); lon=LiveLogic.sanitizeLon(lon);
        // v3.5.9 benchmark Timeanddate/Stellarium: twilight tiga
        // tingkat + LST/orientasi kubah langit, semua offline.
        // v3.7.6 berlabel pendek per baris, bukan dinding teks
        return "Koordinat: "+decimal(lat,lon)+"\n"
            +dms(lat,lon)+" \u00b7 "+plusCode(lat,lon)+"\n"
            +utm(lat,lon)+"\n"
            +sunLine(ms,lat,lon)+"\n"+moonLine(ms,lat,lon)+"\n"
            +dayLine(cal,lat,lon)+"\n"+nextMoon(ms)+"\n"
            +AstroOffline.twilightLine(cal,lat,lon)+"\n"
            +goldenBlueLine(ms,cal,lat,lon)+"\n"
            +sunriseAzimuthLine(cal,lat,lon)+"\n"
            +String.format(Locale.ROOT,
                "Kubah langit: LST %.2fj \u00b7 bintang bergeser timur\u2192barat",
                LiveLogic.lstHours(ms,lon));
    }
}
