package com.harurhythm.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.os.SystemClock;
import android.view.MotionEvent;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Locale;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import static org.junit.Assert.*;

/** Same scene entry point as the native care sheet. Beating a frame means stepping the
 * real path controller and rendering the shipped ink and props, not posing a mock cat. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CompanionMotionTest {
    private final Context ctx=RuntimeEnvironment.getApplication();
    private static final int W=540,H=800;
    private VillageSceneView view(boolean motion){
        ctx.getSharedPreferences("ui",0).edit().putBoolean("scene_motion",motion).commit();
        VillageSceneView v=new VillageSceneView(ctx,VillageTheme.C);
        v.measure(View.MeasureSpec.makeMeasureSpec(W,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(H,View.MeasureSpec.EXACTLY));
        v.layout(0,0,W,H);return v;
    }
    private static Bitmap draw(VillageSceneView v){
        Bitmap frame=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(frame));return frame;
    }
    private static void capture(VillageSceneView v,String name,int index)throws Exception{
        String root=System.getenv("HARU_CAPTURE_DIR");if(root==null||root.isEmpty())return;
        File dir=new File(root,"companion-"+name);assertTrue(dir.isDirectory()||dir.mkdirs());
        Bitmap frame=draw(v);
        try(FileOutputStream out=new FileOutputStream(new File(dir,String.format(Locale.ROOT,"%03d.png",index)))){
            assertTrue(frame.compress(Bitmap.CompressFormat.PNG,100,out));
        }finally{frame.recycle();}
    }
    @Test public void allFoodClipsApproachChewRiseAndFinishOnThePaintedPath()throws Exception{
        String before=Store.getDay(ctx,Store.today()).toString();int leaves=VillageProgress.snapshot(ctx).earned;
        for(String id:new String[]{"salmon","chicken","kibble"}){
            VillageSceneView v=view(true);v.care("feed",id);assertEquals("attend",v.actor.action);
            boolean walked=false,ate=false,rose=false;float prevX=v.actor.x,prevY=v.actor.y;
            for(int i=0;i<72;i++){
                if("salmon".equals(id)&&i<63)capture(v,"feed",i);
                v.advance(1/12f);
                walked|=v.actor.walking();ate|=id.equals(v.actor.action);rose|="riseNose".equals(v.actor.action);
                assertTrue("no teleport",v.actor.map.distance(prevX,prevY,v.actor.x,v.actor.y)<.022f);
                assertTrue("resident stays on painted path",v.actor.map.snap(v.actor.x,v.actor.y).distance<.001f);
                prevX=v.actor.x;prevY=v.actor.y;
            }
            assertTrue(walked&&ate&&rose);assertEquals("idle",v.actor.action);
            assertEquals(before,Store.getDay(ctx,Store.today()).toString());assertEquals(leaves,VillageProgress.snapshot(ctx).earned);
        }
    }
    @Test public void rolledYarnGetsTwoApproaches_petAndRestKeepPawsInPlace()throws Exception{
        VillageSceneView v=view(true);v.care("play","");int arrivals=0;boolean wasWalking=false;
        for(int i=0;i<85;i++){
            if(i<57)capture(v,"yarn",i);
            v.advance(1/12f);boolean walking=v.actor.walking();
            if(wasWalking&&!walking)arrivals++;
            wasWalking=walking;
            assertTrue(v.actor.map.snap(v.actor.x,v.actor.y).distance<.001f);
        }
        assertEquals("catch, nudge, and follow",2,arrivals);assertEquals("idle",v.actor.action);
        float x=v.actor.x,y=v.actor.y;
        v.care("pet","");v.advance(.62f);assertEquals("nuzzle",v.actor.action);capture(v,"pet",0);
        BrushTailActing.Sample s=new BrushTailActing.Sample();BrushTailActing.sample(s,v.actor.action,v.actor.elapsed,0,250,false);
        assertEquals("slow blink in the visitor's hand",BrushTailActing.BLINK,s.cel);
        v.care("rest","");v.advance(1);v.advance(.3f);assertEquals("rest",v.actor.action);capture(v,"rest",0);
        assertEquals(x,v.actor.x,.0001f);assertEquals(y,v.actor.y,.0001f);
        v.care("feed","invalid");assertEquals("rest",v.actor.action);
    }
    private static void tapCat(VillageSceneView v){
        float x=v.camera.x(v.actor.x),y=v.camera.y(v.actor.y)-v.art.width*v.camera.world.width()*v.art.game.scale(v.actor.y)*.35f;
        long now=SystemClock.uptimeMillis();
        for(int code:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){
            MotionEvent e=MotionEvent.obtain(now,now+code*22,code,x,y,0);
            try{assertTrue(v.dispatchTouchEvent(e));}finally{e.recycle();}
        }
    }
    @Test public void repeatedDirectTouchLeansWithoutMirroringOrRestartingTheBlink(){
        VillageSceneView v=view(true);boolean face=v.actor.left;tapCat(v);assertEquals("greet",v.actor.action);
        v.advance(.4f);tapCat(v);assertEquals("nuzzle",v.actor.action);assertEquals(face,v.actor.left);
        v.advance(.3f);float time=v.actor.elapsed;tapCat(v);assertEquals(time,v.actor.elapsed,0f);
        assertEquals(0,CatCare.read(ctx).count);
    }
    @Test public void reducedMotionHasStableImmediateSnapshotsAndFoodSpecificInk()throws Exception{
        VillageSceneView v=view(false);float x=v.actor.x,y=v.actor.y;
        v.care("feed","salmon");assertEquals("salmon",v.actor.action);
        Bitmap first=draw(v),second=draw(v);assertTrue(first.sameAs(second));
        v.care("feed","kibble");Bitmap kibble=draw(v);
        // Look at the saucer itself, not at a different line of speech.
        float width=v.art.width*v.camera.world.width()*v.art.game.scale(v.actor.y);
        int sx=Math.round(v.camera.x(x)+.371f*width),sy=Math.round(v.camera.y(y)),diff=0;
        for(int j=Math.max(0,(int)(sy-width*.085f));j<Math.min(H,sy+2);j++)
            for(int i=Math.max(0,(int)(sx-width*.09f));i<Math.min(W,(int)(sx+width*.09f));i++)
                if(kibble.getPixel(i,j)!=first.getPixel(i,j))diff++;
        assertTrue("different painted food inside the saucer",diff>=3);
        first.recycle();second.recycle();kibble.recycle();
        assertEquals(x,v.actor.x,0);assertEquals(y,v.actor.y,0);
        v.greetCat();assertEquals("greet",v.actor.action);
    }
}
