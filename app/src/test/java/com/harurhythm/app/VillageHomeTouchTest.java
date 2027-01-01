package com.harurhythm.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Locale;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/** Sends coordinates through the entire actual home screen, not directly to the scene.
 * An overlapping toolbar/transparent container swallowing DOWN will fail the journey.
 * HARU_PLAY_REEL=1 optionally saves each native frame during the same journey (12fps). */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class VillageHomeTouchTest {
    private static final int W=720,H=1560,FPS=12;
    private final Context ctx=RuntimeEnvironment.getApplication();
    private static class Reel {
        final View root;final VillageSceneView world;final File folder;int index;
        Reel(View root,VillageSceneView world,File folder){this.root=root;this.world=world;this.folder=folder;}
        void run(int n)throws Exception{for(int i=0;i<n;i++){world.advance(1f/FPS);capture();}}
        void capture()throws Exception{
            if(folder==null)return;assertTrue(folder.isDirectory()||folder.mkdirs());
            Bitmap b=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);root.draw(new Canvas(b));
            Bitmap small=Bitmap.createScaledBitmap(b,W/2,H/2,true);
            try(FileOutputStream f=new FileOutputStream(new File(folder,String.format(Locale.ROOT,"%03d.webp",index++)))){
                assertTrue(small.compress(Bitmap.CompressFormat.WEBP_LOSSLESS,100,f));
            }finally{small.recycle();b.recycle();}
        }
    }
    private VillageSceneView scene(View v){if(v instanceof VillageSceneView)return (VillageSceneView)v;
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){
            VillageSceneView out=scene(((ViewGroup)v).getChildAt(i));if(out!=null)return out;}
        return null;}
    private boolean hasOptionalAction(View v){if(v.getVisibility()!=View.VISIBLE)return false;
        if(v instanceof TextView&&v.getContentDescription()!=null&&v.getContentDescription().toString().endsWith("에서 마음 기록 열기"))return true;
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++)if(hasOptionalAction(((ViewGroup)v).getChildAt(i)))return true;
        return false;}
    private void tap(ViewGroup root,VillageSceneView v,float x,float y){
        int[] a=new int[2],b=new int[2];root.getLocationInWindow(a);v.getLocationInWindow(b);
        float sx=b[0]-a[0]+x,sy=b[1]-a[1]+y;assertTrue(sx>0&&sx<W&&sy>0&&sy<H);
        long now=SystemClock.uptimeMillis();
        for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){
            MotionEvent event=MotionEvent.obtain(now,now+action*30,action,sx,sy,0);
            try{assertTrue("home accepts touch",root.dispatchTouchEvent(event));}finally{event.recycle();}}
    }
    private VillagePaths.Point path(VillageSceneView v){
        VillagePaths.Point best=null;float score=999;
        for(int k=0;k<v.actor.map.p.length;k++){
            if(v.actor.map.minStage[k]>1)continue;
            VillagePaths.Point p=v.actor.map.p[k];float x=v.camera.x(p.x),y=v.camera.y(p.y);
            if(x<v.getWidth()*.14||x>v.getWidth()*.87||y<v.getHeight()*.22||y>v.getHeight()*.81||v.art.game.hotspots.get("starter").contains(p.x,p.y))continue;
            float w=v.art.width*v.camera.world.width()*v.art.game.scale(v.actor.y);
            if(Math.abs(x-v.camera.x(v.actor.x))<w*.58&&y<v.camera.y(v.actor.y)+w*.13&&y>v.camera.y(v.actor.y)-w)continue;
            float d=v.actor.map.distance(p.x,p.y,v.actor.x,v.actor.y);
            float value=Math.abs(.19f-d);if(value<score){score=value;best=p;}
        }
        assertNotNull("reachable uncovered path on default screen: "+v.art.theme,best);return best;
    }
    @Test public void rootDispatchOpensActualContext_andCompletesTripsInWaterway()throws Exception{
        String out=System.getenv("HARU_CAPTURE_DIR");boolean save=out!=null&&"1".equals(System.getenv("HARU_PLAY_REEL"));
        for(VillageTheme theme:new VillageTheme[]{VillageTheme.C}){
            theme.choose(ctx);ctx.getSharedPreferences("ui",0).edit().putBoolean("scene_motion",true).commit();
            String before=Store.getDay(ctx,Store.today()).toString();int ledger=VillageProgress.snapshot(ctx).earned;
            ActivityController<MainActivity> activity=Robolectric.buildActivity(MainActivity.class).setup();
            try{
                ViewGroup root=activity.get().findViewById(android.R.id.content);
                root.measure(View.MeasureSpec.makeMeasureSpec(W,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(H,View.MeasureSpec.EXACTLY));root.layout(0,0,W,H);
                VillageSceneView v=scene(root);assertNotNull(v);assertEquals(theme,v.art.theme);
                Reel reel=new Reel(root,v,save?new File(out,"home-play-"+theme.id):null);
                reel.capture();reel.run(4);
                float w=v.art.width*v.camera.world.width()*v.art.game.scale(v.actor.y);
                tap(root,v,v.camera.x(v.actor.x),v.camera.y(v.actor.y)-w*.36f);
                assertEquals("actual tap on actor from entire native home", "greet",v.actor.action);
                reel.run(14);VillagePaths.Point path=path(v);
                tap(root,v,v.camera.x(path.x),v.camera.y(path.y));assertTrue(v.actor.walking());
                for(int i=0;i<85&&v.actor.walking();i++)reel.run(1);
                assertFalse(v.actor.walking());assertEquals(path.x,v.actor.x,.001f);assertEquals(path.y,v.actor.y,.001f);
                reel.run(3);
                RectF r=v.art.game.hotspots.get("starter");float x=v.camera.x(r.centerX()),y=v.camera.y(r.centerY());
                // Some maps put the starter beyond the current close camera after following a walk.
                if(x<v.getWidth()*.04||x>v.getWidth()*.96||y<v.getHeight()*.16||y>v.getHeight()*.78){
                    v.toggleOverview();x=v.camera.x(r.centerX());y=v.camera.y(r.centerY());
                }
                tap(root,v,x,y);assertTrue("on-map building reveals an actual, optional record action: "+theme,hasOptionalAction(root));
                for(int i=0;i<100&&v.actor.walking();i++)reel.run(1);
                assertEquals(theme==VillageTheme.A?"sniff":"sit",v.actor.action);reel.run(14);
                assertEquals(before,Store.getDay(ctx,Store.today()).toString());assertEquals(ledger,VillageProgress.snapshot(ctx).earned);
            }finally{activity.pause().stop().destroy();}
        }
    }
}
