package id.wahyu.sailfishwallpaper;

/** v4.0.54-rc1 split Korea/Mercusuar.
 *  0=gabungan (repo), 1=Korea, 2=Mercusuar.
 *  Skrip split menambal konstanta ini di salinan build;
 *  kunci ini menang atas GPS, prefs lama, chip panel,
 *  widget, dan preset simulasi scene seberang. */
final class AppFlavor {
    static final int SCENE_LOCK=0;
    private AppFlavor(){}
    static boolean korea(){return SCENE_LOCK==1;}
    static boolean mercusuar(){return SCENE_LOCK==2;}
    static String lockedKey(){
        return korea()?"KR":mercusuar()?"OTHER":null;
    }
    static String sanitize(String key){
        String lock=lockedKey();
        if(lock!=null)return lock;
        return "KR".equals(key)?"KR":"OTHER";
    }
    static boolean allows(String key){
        String lock=lockedKey();
        return lock==null||lock.equals(key);
    }
}
