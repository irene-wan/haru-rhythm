package com.harurhythm.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.view.View;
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

/** Tests the packaged raster art and actual village view, not a dummy atlas or vector stand-in. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class VillageCatRendererTest {
    private static Context ctx(){return RuntimeEnvironment.getApplication();}
    private static Bitmap render(VillageCatRenderer cat,int frame,boolean left){
        Bitmap b=Bitmap.createBitmap(280,280,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
        int original=c.getSaveCount();cat.draw(c,140,240,256,frame,left);assertEquals(original,c.getSaveCount());
        return b;
    }
    private static Rect ink(Bitmap b,int alpha){
        int w=b.getWidth(),h=b.getHeight();int[] pixels=new int[w*h];b.getPixels(pixels,0,w,0,0,w,h);
        int l=w,t=h,r=-1,d=-1;
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)if((pixels[y*w+x]>>>24)>=alpha){
            l=Math.min(l,x);r=Math.max(r,x);t=Math.min(t,y);d=Math.max(d,y);
        }
        return r<l?new Rect():new Rect(l,t,r+1,d+1);
    }
    @Test public void eachProductionCelHasTransparentPaddingAndAPlantedBase(){
        VillageCatRenderer cat=VillageCatRenderer.body(ctx());assertTrue("APK must contain exact B atlas",cat.ready());
        int different=0;Bitmap previous=null;
        for(int i=0;i<12;i++){
            Bitmap b=render(cat,i,false);Rect art=ink(b,170);
            assertTrue("cat is properly visible in cel "+i+": "+art,art.width()>96&&art.height()>55);
            assertTrue("unclipped ink in "+i+": "+art,art.left>12&&art.right<268&&art.top>11);
            assertTrue("ground registration for cel "+i+": "+art,Math.abs(art.bottom-240)<=5);
            if(previous!=null){
                if(i>=2&&i<=8&&!previous.sameAs(b))different++;
                previous.recycle();
            }previous=b;
        }
        previous.recycle();assertEquals("all 8 walk drawings really differ in the APK",7,different);
        Bitmap right=render(cat,1,false),left=render(cat,1,true);
        Rect r=ink(right,170),l=ink(left,170);
        assertEquals("reflection around same ground anchor",280-r.right,l.left,1);
        assertEquals(r.bottom,l.bottom);right.recycle();left.recycle();
    }
    private static void checkPark(int resident,float a,float b,int cel){
        BrushTailActor.Pose p=new BrushTailActor.Pose(),q=new BrushTailActor.Pose();
        BrushTailActor.sample(p,resident,a,false);BrushTailActor.sample(q,resident,b,false);
        assertEquals(cel,p.cel);assertEquals(cel,q.cel);
        assertEquals("idle X",p.x,q.x,0);assertEquals("idle Y",p.y,q.y,0);
    }
    @Test public void stationaryClipsDoNotDriftAndWalkingClosesBeforeTurns(){
        checkPark(0,0,.99f,BrushTailActor.STAND);checkPark(0,5.5f,7.0f,BrushTailActor.SNIFF);
        checkPark(0,14f,18f,BrushTailActor.SLEEP);checkPark(0,12.4f,12.9f,BrushTailActor.SIT);
        BrushTailActor.Pose a=new BrushTailActor.Pose(),b=new BrushTailActor.Pose();
        boolean[] seen=new boolean[8];
        for(int i=0;i<320;i++){
            float t=1f+(BrushTailActor.WALK_SECS-.01f)*i/320;BrushTailActor.sample(a,0,t,false);BrushTailActor.sample(b,0,t+.005f,false);
            assertTrue(!a.facesLeft&&b.x>=a.x);assertTrue(a.cel>=1&&a.cel<=8);seen[a.cel-1]=true;
            BrushTailActor.sample(b,0,t+7f,false);assertTrue("same route walked home",b.facesLeft);
        }
        for(boolean reached:seen)assertTrue(reached);
        BrushTailActor.sample(a,0,0,false);BrushTailActor.sample(b,0,21,false);
        assertEquals(a.x,b.x,0);assertEquals(a.y,b.y,0);assertEquals(a.cel,b.cel);
        for(int id=0;id<3;id++){
            BrushTailActor.sample(a,id,0,true);BrushTailActor.sample(b,id,14.9f,true);
            assertEquals(a.cel,b.cel);assertEquals(a.x,b.x,0);assertEquals(a.y,b.y,0);
        }
    }
    @Test public void matchingPortraitBlinksWithoutShiftingAndReducedModeStaysStill(){
        VillageCatRenderer face=VillageCatRenderer.portrait(ctx());assertTrue(face.ready());
        Bitmap open=Bitmap.createBitmap(256,256,Bitmap.Config.ARGB_8888),closed=open.copy(Bitmap.Config.ARGB_8888,true),still=open.copy(Bitmap.Config.ARGB_8888,true);
        face.drawPortrait(new Canvas(open),128,128,256,0,false);
        face.drawPortrait(new Canvas(closed),128,128,256,2.0f,false);
        face.drawPortrait(new Canvas(still),128,128,256,2.0f,true);
        assertFalse("two real eye expressions",open.sameAs(closed));assertTrue(open.sameAs(still));
        Rect eyesOpen=ink(open,170),eyesClosed=ink(closed,170);
        assertTrue(eyesOpen.width()>150&&eyesOpen.height()>110);
        assertTrue(Math.abs(eyesOpen.centerX()-eyesClosed.centerX())<=3);
        assertTrue(Math.abs(eyesOpen.centerY()-eyesClosed.centerY())<=3);
        open.recycle();closed.recycle();still.recycle();
    }
    private static void save(Bitmap b,File dir,String name)throws Exception{
        try(FileOutputStream os=new FileOutputStream(new File(dir,name))){
            assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,os));
        }
    }
    @Test public void captureActualHomeAnimationPosesAndMotion() throws Exception {
        String out=System.getenv("HARU_CAPTURE_DIR");
        org.junit.Assume.assumeTrue(out!=null&&!out.isBlank());
        File dir=new File(out);assertTrue(dir.isDirectory()||dir.mkdirs());
        VillageSceneView village=new VillageSceneView(ctx());int w=720,h=1180;
        village.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
        village.layout(0,0,w,h);
        Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(b);
        String[] names={"stand","walk","sniff","sit","nap"};
        float[] times={0f,2.2f,6f,12.6f,15f};
        for(int i=0;i<names.length;i++){village.renderFrame(canvas,times[i],false);save(b,dir,"b-home-"+names[i]+".png");}
        File clip=new File(dir,"b-walk-frames");assertTrue(clip.isDirectory()||clip.mkdirs());
        // Full scene source for separate, literal in-app inspection at phone display scale.
        for(int i=0;i<24;i++){village.renderFrame(canvas,1.19f+i/15f,false);save(b,clip,String.format(Locale.ROOT,"b-%02d.png",i));}
        b.recycle();
        // Optional honest, seamless reel for visual QA: this samples one full actor cycle,
        // not a short walking strip that teleports across the map when the clip repeats.
        if("1".equals(System.getenv("HARU_CAPTURE_CYCLE"))){
            File full=new File(dir,"b-whole-cycle");assertTrue(full.isDirectory()||full.mkdirs());
            int fw=360,fh=590;village.measure(View.MeasureSpec.makeMeasureSpec(fw,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(fh,View.MeasureSpec.EXACTLY));village.layout(0,0,fw,fh);
            Bitmap loop=Bitmap.createBitmap(fw,fh,Bitmap.Config.ARGB_8888);Canvas draw=new Canvas(loop);
            int fps=9;
            for(int i=0;i<(int)BrushTailActor.PERIOD*fps;i++){
                village.renderFrame(draw,i/(float)fps,false);
                save(loop,full,String.format(Locale.ROOT,"loop-%03d.png",i));
            }
            loop.recycle();
        }
    }
}
