package com.harurhythm.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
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

/** Real native touch dispatch through the whole app (including the home chrome). Optional
 * reel uses the real view with a stepped foreground clock, never a redrawn representation. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class VillageBreezeJourneyTest {
    private final Context ctx=RuntimeEnvironment.getApplication();
    private static final int W=720,H=1560,FPS=24;
    private static final float[][] LANDMARK={{.12f,.08f},{.55f,.376f},{.50f,.355f}};
    private static VillageSceneView world(View v){
        if(v instanceof VillageSceneView)return (VillageSceneView)v;
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){
            VillageSceneView q=world(((ViewGroup)v).getChildAt(i));if(q!=null)return q;
        }return null;
    }
    private static void layout(View root){
        root.measure(View.MeasureSpec.makeMeasureSpec(W,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(H,View.MeasureSpec.EXACTLY));
        root.layout(0,0,W,H);
    }
    private static void touch(ViewGroup root,VillageSceneView v,float u,float y){
        int[] a=new int[2],b=new int[2];root.getLocationInWindow(a);v.getLocationInWindow(b);
        float sx=v.camera.x(u)+b[0]-a[0],sy=v.camera.y(y)+b[1]-a[1];
        assertTrue("visible in real activity",sx>0&&sx<W&&sy>0&&sy<H);
        long t=SystemClock.uptimeMillis();
        for(int action:new int[]{0,1}){
            MotionEvent e=MotionEvent.obtain(t,t+action*36,action,sx,sy,0);
            try{assertTrue(root.dispatchTouchEvent(e));}finally{e.recycle();}
        }
    }
    private static Bitmap render(View v){
        Bitmap b=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));return b;
    }
    private static int difference(Bitmap a,Bitmap b,int cx,int cy,int radius){
        int count=0;
        for(int y=Math.max(0,cy-radius);y<Math.min(a.getHeight(),cy+radius);y++)for(int x=Math.max(0,cx-radius);x<Math.min(a.getWidth(),cx+radius);x++)
            if(a.getPixel(x,y)!=b.getPixel(x,y))count++;
        return count;
    }
    private static class Reel {
        int index;final File folder;final View root;final VillageSceneView v;
        Reel(View root,VillageSceneView v,String id){
            this.root=root;this.v=v;String out=System.getenv("HARU_VILLAGE_FILM");
            folder=out==null||out.isEmpty()?null:new File(out,id);
        }
        void frame()throws Exception{
            if(folder==null)return;assertTrue(folder.isDirectory()||folder.mkdirs());
            Bitmap b=render(root);Bitmap resized=Bitmap.createScaledBitmap(b,450,975,true);
            try(FileOutputStream f=new FileOutputStream(new File(folder,String.format(Locale.ROOT,"%04d.jpg",index++)))){
                assertTrue(resized.compress(Bitmap.CompressFormat.JPEG,91,f));
            }finally{resized.recycle();b.recycle();}
        }
        void run(int n)throws Exception{for(int i=0;i<n;i++){v.advance(1f/FPS);frame();}}
    }
    @Test public void touchPaintingGetsAtFingerFeedbackAndADryCatEncounterInEveryNativeHome()throws Exception{
        String raw=Store.getDay(ctx,Store.today()).toString();int ledger=VillageProgress.snapshot(ctx).earned;
        int n=0;
        for(VillageTheme theme:VillageTheme.values()){
            theme.choose(ctx);ctx.getSharedPreferences("ui",0).edit().putBoolean("scene_motion",true).commit();
            ActivityController<MainActivity> h=Robolectric.buildActivity(MainActivity.class).setup();
            try{
                ViewGroup root=h.get().findViewById(android.R.id.content);layout(root);
                VillageSceneView v=world(root);assertNotNull(v);
                float[] xy=LANDMARK[n++];Reel reel=new Reel(root,v,theme.id);
                reel.run(13);
                Bitmap before=render(v);int sx=(int)v.camera.x(xy[0]),sy=(int)v.camera.y(xy[1]);
                touch(root,v,xy[0],xy[1]);
                Bitmap tap=render(v);assertTrue("feedback begins where touched, not in a distant toast",difference(before,tap,sx,sy,38)>14);
                before.recycle();tap.recycle();assertEquals(theme+" takes an interest","sniff",v.actor.intent);
                for(int i=0;i<FPS*7&&v.actor.walking();i++){
                    reel.run(1);assertTrue("feet stay on authored dry graph",v.actor.map.snap(v.actor.x,v.actor.y).distance<.001f);
                }
                assertEquals("sniff",v.actor.action);assertTrue("moved to inspect rather than simply showing text",v.actor.travel>.01f);
                reel.run(FPS+10);
                assertEquals(raw,Store.getDay(ctx,Store.today()).toString());assertEquals(ledger,VillageProgress.snapshot(ctx).earned);
            }finally{h.pause().stop().destroy();}
        }
    }
    @Test public void noMotionHasSameLanding_AndAFullAlternativeToSmallLandmarkTap(){
        int n=0;
        for(VillageTheme theme:VillageTheme.values()){
            theme.choose(ctx);ctx.getSharedPreferences("ui",0).edit().putBoolean("scene_motion",false).commit();
            ActivityController<MainActivity> h=Robolectric.buildActivity(MainActivity.class).setup();
            try{
                ViewGroup root=h.get().findViewById(android.R.id.content);layout(root);VillageSceneView v=world(root);
                float[] xy=LANDMARK[n++];touch(root,v,xy[0],xy[1]);assertEquals("sniff",v.actor.action);
                assertFalse(v.actor.walking());assertTrue(v.actor.map.snap(v.actor.x,v.actor.y).distance<.001f);
                Bitmap a=render(v);v.advance(1);Bitmap b=render(v);assertTrue("stable no-motion observation",a.sameAs(b));a.recycle();b.recycle();
                v.greetCat();assertEquals("greet",v.actor.action);
                boolean served=false;for(AccessibilityNodeInfo.AccessibilityAction i:v.createAccessibilityNodeInfo().getActionList()){
                    if(VillageBreeze.action(theme).contentEquals(i.getLabel()==null?"":i.getLabel()))served=v.performAccessibilityAction(i.getId(),null);
                }
                assertTrue(served);assertEquals("sniff",v.actor.action);assertFalse(v.actor.walking());
            }finally{h.pause().stop().destroy();}
        }
    }
    @Test public void shortCanalRoutePlantsPawsAndLooksUntilTheFireflyLands_andNoMotionCanInterrupt(){
        VillageTheme.C.choose(ctx);
        ctx.getSharedPreferences("ui",0).edit().putBoolean("scene_motion",true).commit();
        ActivityController<MainActivity> h=Robolectric.buildActivity(MainActivity.class).setup();
        try{
            ViewGroup root=h.get().findViewById(android.R.id.content);layout(root);VillageSceneView v=world(root);
            touch(root,v,LANDMARK[1][0],LANDMARK[1][1]);
            int frames=0;while(frames++<160&&!v.actor.watchingDescent())v.advance(1f/120);
            assertTrue("resident waits for this short flight, not sniffing an empty floor",v.actor.watchingDescent());
            float x=v.actor.x,y=v.actor.y,stride=v.actor.stride;
            v.advance(.04f);assertTrue(v.actor.watchingDescent());
            assertEquals("no treadmill",stride,v.actor.stride,0);assertEquals(x,v.actor.x,0);assertEquals(y,v.actor.y,0);
            ctx.getSharedPreferences("ui",0).edit().putBoolean("scene_motion",false).commit();
            org.robolectric.shadows.ShadowLooper.runUiThreadTasks();
            assertFalse(v.actor.walking());assertEquals("sniff",v.actor.action);
            assertEquals(x,v.actor.x,0);assertEquals(y,v.actor.y,0);
            Bitmap a=render(v);v.advance(.8f);Bitmap b=render(v);assertTrue(a.sameAs(b));a.recycle();b.recycle();
        }finally{h.pause().stop().destroy();}
    }
    @Test public void turningMotionBackOnDoesNotReplayALandedLeafFromTheCanopy(){
        VillageTheme.A.choose(ctx);android.content.SharedPreferences ui=ctx.getSharedPreferences("ui",0);
        ui.edit().putBoolean("scene_motion",true).commit();
        ActivityController<MainActivity> h=Robolectric.buildActivity(MainActivity.class).setup();
        try{
            ViewGroup root=h.get().findViewById(android.R.id.content);layout(root);VillageSceneView v=world(root);
            touch(root,v,.12f,.08f);v.advance(.16f);assertTrue(v.actor.walking());
            ui.edit().putBoolean("scene_motion",false).commit();org.robolectric.shadows.ShadowLooper.runUiThreadTasks();
            assertFalse(v.actor.walking());assertEquals("sniff",v.actor.action);
            // This corner of the truthful A painting contains no animated ambient wisps.
            // The leaf is now at the cat's paws below the tree, not just hidden in place.
            Bitmap off=render(v);int x=(int)v.camera.x(.145f),y=(int)v.camera.y(.10f),radius=(int)(v.camera.world.width()*.14f);
            ui.edit().putBoolean("scene_motion",true).commit();org.robolectric.shadows.ShadowLooper.runUiThreadTasks();
            Bitmap returned=render(v);assertEquals("never replay the airborne leaf or its takeoff marks",0,difference(off,returned,x,y,radius));
            off.recycle();returned.recycle();
        }finally{h.pause().stop().destroy();}
    }
}
