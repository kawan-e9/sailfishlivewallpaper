package id.wahyu.sailfishwallpaper;
import android.content.*;
import android.graphics.Canvas;
import android.os.*;
import android.service.wallpaper.WallpaperService;
import android.view.*;
import android.view.Choreographer;
import java.util.*;

public final class SailfishWallpaperService extends WallpaperService {
    @Override public Engine onCreateEngine(){ return new SailfishEngine(); }
    private final class SailfishEngine extends Engine {
        private SceneRenderer renderer;
        private PowerManager powerManager; // di-cache, bukan per frame
        private boolean visible; private long lastRefreshCheck=0;
        private final SharedPreferences.OnSharedPreferenceChangeListener prefListener=
            (sp,key)->{ if(visible)draw(); };
        private final BroadcastReceiver tickReceiver=new BroadcastReceiver(){
            @Override public void onReceive(Context c,Intent i){ if(visible)draw(); }
        };
        // v3.0.7: frame mengikuti vsync layar (Choreographer) dan
        // waktu animasi monoton dari frameTimeNanos dipetakan ke
        // wall-clock, jadi gerak kecepatan konstan tidak patah-patah
        // oleh jitter Handler.
        private long baseWallMs=0, baseFrameNs=0;
        // v3.4.9 frame pacing: ukur periode vsync layar (60/90/120Hz)
        // dengan EMA, target 60fps rata dengan toleransi setengah
        // vsync supaya gerak tidak patah-patah di semua refresh rate,
        // dan jam animasi disinkron ulang ke wall-clock bila meleset
        // (mis. sesudah deep sleep) agar matahari/bulan tidak loncat.
        private long lastFrameNs=0, lastDrawNs=0;
        private double vsyncNs=16_666_667.0;
        private final Choreographer.FrameCallback frameCb=frameTimeNs->{
            if(!visible)return;
            if(baseFrameNs==0){ baseFrameNs=frameTimeNs;
                baseWallMs=System.currentTimeMillis();
                lastFrameNs=0; lastDrawNs=0; }
            if(lastFrameNs>0){
                long d=frameTimeNs-lastFrameNs;
                if(d>4_000_000L&&d<40_000_000L)
                    vsyncNs=vsyncNs*0.85+d*0.15;
            }
            lastFrameNs=frameTimeNs;
            long nowMs=baseWallMs+(frameTimeNs-baseFrameNs)/1_000_000L;
            long wall=System.currentTimeMillis();
            if(Math.abs(wall-nowMs)>500L){
                baseFrameNs=frameTimeNs; baseWallMs=wall; nowMs=wall;
            }
            // v3.5.9 low-power: mode hemat baterai = 30fps, gerak
            // tetap halus karena delta ter-clamp; offscreen frame
            // berhenti total di onVisibilityChanged.
            long targetNs=isPowerSave()?33_333_333L:16_666_667L;
            boolean due=lastDrawNs==0
                ||frameTimeNs-lastDrawNs>=targetNs-(long)(vsyncNs/2);
            if(due){
                lastDrawNs=frameTimeNs;
                draw(nowMs);
                if(nowMs-lastRefreshCheck>=60_000L){
                    lastRefreshCheck=nowMs;
                    Weather.refreshAsync(SailfishWallpaperService.this,null);
                }
            }
            Choreographer.getInstance().postFrameCallback(this.frameCb);
        };
        @Override public void onCreate(SurfaceHolder h){
            super.onCreate(h); setTouchEventsEnabled(true); renderer=new SceneRenderer(SailfishWallpaperService.this);
            // kerangka latar ala Bus Radar: tick per menit + heartbeat + job
            LiveScheduler.schedule(SailfishWallpaperService.this);
            Weather.refreshAsync(SailfishWallpaperService.this,null);
            try{
                if(Build.VERSION.SDK_INT>=33)
                    registerReceiver(tickReceiver,
                        new IntentFilter(LiveScheduler.ACTION_REDRAW),
                        Context.RECEIVER_NOT_EXPORTED);
                else
                    registerReceiver(tickReceiver,
                        new IntentFilter(LiveScheduler.ACTION_REDRAW));
            }catch(Throwable ignored){}
            try{ getSharedPreferences("sailfish_wallpaper",MODE_PRIVATE)
                .registerOnSharedPreferenceChangeListener(prefListener);
            }catch(Throwable ignored){}
        }
        @Override public void onVisibilityChanged(boolean v){
            visible=v;
            Choreographer.getInstance().removeFrameCallback(frameCb);
            if(v){ LiveScheduler.schedule(SailfishWallpaperService.this);
                   Weather.refreshAsync(SailfishWallpaperService.this,null);
                   baseFrameNs=0;
                   Choreographer.getInstance().postFrameCallback(frameCb); }
        }
        // v3.6.0 audit: surface hancur lalu dibuat lagi (rotasi,
        // ganti launcher, split-screen) dulu mematikan loop frame
        // permanen sampai visibilitas berubah. Sekarang hidup lagi.
        @Override public void onSurfaceCreated(SurfaceHolder h){
            super.onSurfaceCreated(h);
            if(visible){
                Choreographer.getInstance().removeFrameCallback(frameCb);
                baseFrameNs=0;
                Choreographer.getInstance().postFrameCallback(frameCb);
            }
        }
        @Override public void onSurfaceChanged(SurfaceHolder h,int f,int w,int ht){
            super.onSurfaceChanged(h,f,w,ht);
            if(visible)draw();
        }
        @Override public void onOffsetsChanged(float x,float y,float xs,float ys,int xp,int yp){
            // v2.7.3: parallax geser halaman dibuang total, wallpaper diam
        }
        @Override public void onTouchEvent(MotionEvent e){
            // v2.9.3: tanpa kartu info/riak/parallax di wallpaper.
            // v3.4.3: sentuh area puncak Fuji -> kasagumo berpendar sesaat.
            if(e.getAction()==MotionEvent.ACTION_DOWN&&renderer!=null){
                android.graphics.Rect fr=getSurfaceHolder().getSurfaceFrame();
                renderer.touchKasagumo(e.getX(),e.getY(),fr.width(),fr.height(),
                    System.currentTimeMillis());
            }
            super.onTouchEvent(e);
        }
        @Override public void onDestroy(){
            visible=false;
            Choreographer.getInstance().removeFrameCallback(frameCb);
            try{ unregisterReceiver(tickReceiver); }catch(Throwable ignored){}
            try{ getSharedPreferences("sailfish_wallpaper",MODE_PRIVATE)
                .unregisterOnSharedPreferenceChangeListener(prefListener); }catch(Throwable ignored){}
            super.onDestroy();
        }
        @Override public void onSurfaceDestroyed(SurfaceHolder h){
            visible=false;
            Choreographer.getInstance().removeFrameCallback(frameCb); super.onSurfaceDestroyed(h);
        }
        private boolean isPowerSave(){
            try{
                if(powerManager==null)
                    powerManager=(PowerManager)getSystemService(POWER_SERVICE);
                return powerManager!=null&&powerManager.isPowerSaveMode();
            }catch(Throwable t){ return false; }
        }
        private void draw(){ draw(System.currentTimeMillis()); }
        private void draw(long now){
            SurfaceHolder holder=getSurfaceHolder(); Canvas c=null;
            try{
                c=holder.lockCanvas(); if(c==null)return;
                if(renderer==null)return;
                renderer.draw(c,c.getWidth(),c.getHeight(),now,
                    Weather.code(SailfishWallpaperService.this),
                    Weather.temp(SailfishWallpaperService.this),
                    Weather.place(SailfishWallpaperService.this),0.5f,null,false,Weather.mode(SailfishWallpaperService.this));
            }catch(Throwable ignored){}
            finally{ if(c!=null)try{holder.unlockCanvasAndPost(c);}catch(Throwable ignored){} }
        }
    }
}
