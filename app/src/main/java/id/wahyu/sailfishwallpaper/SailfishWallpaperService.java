package id.wahyu.sailfishwallpaper;
import android.content.*;
import android.graphics.Canvas;
import android.os.*;
import android.service.wallpaper.WallpaperService;
import android.view.*;
import java.util.*;

public final class SailfishWallpaperService extends WallpaperService {
    @Override public Engine onCreateEngine(){ return new SailfishEngine(); }
    private final class SailfishEngine extends Engine {
        private SceneRenderer renderer;
        private final Handler handler=new Handler(Looper.getMainLooper());
        private final List<SceneRenderer.Ripple> ripples=new ArrayList<>();
        private boolean visible; private float offsetX=0.5f;
        private final SharedPreferences.OnSharedPreferenceChangeListener prefListener=
            (sp,key)->{ if(visible)draw(); };
        private final BroadcastReceiver tickReceiver=new BroadcastReceiver(){
            @Override public void onReceive(Context c,Intent i){ if(visible)draw(); }
        };
        private final Runnable frame=new Runnable(){
            public void run(){ draw(); if(visible)handler.postDelayed(this,33); } // 30fps saat terlihat, 0fps saat layar mati/tertutup
        };
        @Override public void onCreate(SurfaceHolder h){
            super.onCreate(h); setTouchEventsEnabled(true); renderer=new SceneRenderer(SailfishWallpaperService.this);
            // kerangka latar ala Bus Radar: tick per menit + heartbeat + job
            LiveScheduler.schedule(SailfishWallpaperService.this);
            Weather.refreshAsync(SailfishWallpaperService.this,null);
            try{ registerReceiver(tickReceiver,
                new IntentFilter(LiveScheduler.ACTION_REDRAW),
                Context.RECEIVER_NOT_EXPORTED); }catch(Throwable ignored){}
        }
        @Override public void onVisibilityChanged(boolean v){
            visible=v; handler.removeCallbacks(frame);
            if(v){ LiveScheduler.schedule(SailfishWallpaperService.this);
                   Weather.refreshAsync(SailfishWallpaperService.this,null);
                   draw(); handler.post(frame); }
        }
        @Override public void onOffsetsChanged(float x,float y,float xs,float ys,int xp,int yp){
            offsetX=x; if(visible)draw();
        }
        @Override public void onTouchEvent(MotionEvent e){
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN
                    ||e.getActionMasked()==MotionEvent.ACTION_MOVE){
                SceneRenderer.Ripple r=new SceneRenderer.Ripple();
                r.x=e.getX(); r.y=e.getY(); r.at=System.currentTimeMillis();
                ripples.add(r); while(ripples.size()>14)ripples.remove(0);
                if(visible)draw();
            }
            super.onTouchEvent(e);
        }
        @Override public void onDestroy(){
            try{ unregisterReceiver(tickReceiver); }catch(Throwable ignored){}
            try{ getSharedPreferences("sailfish_wallpaper",MODE_PRIVATE)
                .unregisterOnSharedPreferenceChangeListener(prefListener); }catch(Throwable ignored){}
            super.onDestroy();
        }
        @Override public void onSurfaceDestroyed(SurfaceHolder h){
            visible=false; handler.removeCallbacks(frame); super.onSurfaceDestroyed(h);
        }
        private void draw(){
            SurfaceHolder holder=getSurfaceHolder(); Canvas c=null;
            try{
                c=holder.lockCanvas(); if(c==null)return;
                long now=System.currentTimeMillis();
                ripples.removeIf(r->now-r.at>950);
                renderer.draw(c,c.getWidth(),c.getHeight(),now,
                    Weather.code(SailfishWallpaperService.this),
                    Weather.temp(SailfishWallpaperService.this),
                    Weather.place(SailfishWallpaperService.this),offsetX,ripples,false,Weather.mode(SailfishWallpaperService.this));
            }catch(Throwable ignored){}
            finally{ if(c!=null)try{holder.unlockCanvasAndPost(c);}catch(Throwable ignored){} }
        }
    }
}
