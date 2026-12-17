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
        String h=v>=0?pos:neg; v=Math.abs(v);
        int d=(int)v; double mFull=(v-d)*60; int m=(int)mFull;
        double s=(mFull-m)*60;
        return String.format(Locale.ROOT,"%d°%02d'%04.1f\"%s",d,m,s,h);
    }
    static String dms(double lat,double lon){
        return dmsOne(lat,"LU","LS")+" "+dmsOne(lon,"BT","BB");
    }
    /** UTM WGS84 (aproksimasi deret standar). */
    static String utm(double lat,double lon){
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
        String[] d={"U","UTL","TL","TTL","T","TTG","TG","STG",
                    "S","SBD","BD","BBD","B","BBL","BL","UBL"};
        return d[(int)Math.round(((az%360)+360)%360/22.5)%16];
    }
    private static double norm360(double v){v%=360;return v<0?v+360:v;}
    /** Alt/az matahari (derajat), aproksimasi NOAA ringkas. */
    static double[] sunAltAz(long ms,double lat,double lon){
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
        double lst=Math.toRadians(SceneRenderer.lstHours(ms,lon)*15.0);
        double ha=lst-ra;
        double phi=Math.toRadians(lat);
        double alt=Math.asin(Math.max(-1,Math.min(1,
            Math.sin(dec)*Math.sin(phi)
            +Math.cos(dec)*Math.cos(phi)*Math.cos(ha))));
        double az=Math.atan2(Math.sin(ha),
            Math.cos(ha)*Math.sin(phi)-Math.tan(dec)*Math.cos(phi));
        return new double[]{Math.toDegrees(alt),norm360(Math.toDegrees(az)+180)};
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
        double len=Math.max(0,st[1]-st[0]);
        int h=(int)len, m=(int)Math.round((len-h)*60);
        double noon=(st[0]+st[1])/2;
        return String.format(Locale.ROOT,
            "Siang %dj %02dm · tengah hari matahari %02d:%02d · sidereal %.2fj",
            h,m,(int)noon,(int)((noon%1)*60),
            SceneRenderer.lstHours(cal.getTimeInMillis(),lon));
    }
    static String panel(long ms,Calendar cal,double lat,double lon){
        // v3.5.9 benchmark Timeanddate/Stellarium: twilight tiga
        // tingkat + LST/orientasi kubah langit, semua offline.
        return "Koordinat "+decimal(lat,lon)+"\n"+dms(lat,lon)
            +" · "+plusCode(lat,lon)+"\n"+utm(lat,lon)+"\n"
            +sunLine(ms,lat,lon)+"\n"+moonLine(ms,lat,lon)+"\n"
            +dayLine(cal,lat,lon)+"\n"+nextMoon(ms)+"\n"
            +AstroOffline.twilightLine(cal,lat,lon)+"\n"
            +String.format(Locale.ROOT,
                "Kubah langit: LST %.2fj \u00b7 bintang terang subset Yale/Hipparcos bergeser timur\u2192barat",
                SceneRenderer.lstHours(ms,lon));
    }
}
