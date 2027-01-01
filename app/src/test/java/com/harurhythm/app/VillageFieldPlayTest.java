package com.harurhythm.app;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import java.io.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class VillageFieldPlayTest {
    private final Context c=RuntimeEnvironment.getApplication();
    private final static int W=720,H=1110;
    VillageSceneView scene(VillageTheme theme,boolean motion){
        c.getSharedPreferences("ui",0).edit().putBoolean("scene_motion",motion).commit();
        VillageSceneView v=new VillageSceneView(c,theme);
        v.measure(View.MeasureSpec.makeMeasureSpec(W,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(H,View.MeasureSpec.EXACTLY));v.layout(0,0,W,H);return v;
    }
    void tap(VillageSceneView v,float u,float y){
        long t=SystemClock.uptimeMillis();for(int a:new int[]{0,1}){
            MotionEvent e=MotionEvent.obtain(t,t+24*a,a,v.camera.x(u),v.camera.y(y),0);try{assertTrue(v.dispatchTouchEvent(e));}finally{e.recycle();}
        }
    }
    void forward(VillageSceneView v,float secs){
        for(float rest=secs;rest>.00001f;){float dt=Math.min(.05f,rest);v.advance(dt);rest-=dt;}
    }
    void arrive(VillageSceneView v){
        for(int i=0;i<240&&v.actor.walking();i++){v.advance(.05f);assertTrue(v.actor.map.snap(v.actor.x,v.actor.y).distance<.001f);}
        assertFalse("cat reaches its chosen dry waypoint",v.actor.walking());
    }
    Bitmap capture(VillageSceneView v,String label)throws Exception{
        Bitmap b=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);v.draw(new Canvas(b));
        String dir=System.getenv("HARU_CAPTURE_DIR");
        if(dir!=null&&!dir.isEmpty()){
            File f=new File(dir,"world-"+label+".png");assertTrue(f.getParentFile().isDirectory()||f.getParentFile().mkdirs());
            try(FileOutputStream o=new FileOutputStream(f)){assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,o));}
        }return b;
    }
    @Test public void waterIsARepeatableWorldGameNotARecordOrAnActionChip()throws Exception{
        Store.prefs(c).edit().clear().commit();VillageSceneView v=scene(VillageTheme.A,true);
        final List<String> visits=new ArrayList<>();v.setInteractionListener((id,name)->visits.add(id));
        int initial=VillageProgress.snapshot(c).earned;String raw=Store.getDay(c,Store.today()).toString();
        capture(v,"01-start").recycle();tap(v,.957f,.901f);assertTrue(v.actor.walking());assertEquals("sit",v.actor.intent);
        assertTrue("the message is not the effect",visits.isEmpty());
        float x=v.actor.x,y=v.actor.y;forward(v,.08f);
        assertEquals("anticipation is planted",x,v.actor.x,.001f);assertEquals(y,v.actor.y,.001f);
        capture(v,"02-release").recycle();forward(v,.32f);capture(v,"03-skip").recycle();
        assertTrue("the cat follows on a dry path",v.actor.travel>0);
        forward(v,.38f);capture(v,"04-rings").recycle();arrive(v);assertEquals("sit",v.actor.action);
        capture(v,"05-shore").recycle();v.playByWater();assertFalse(v.actor.walking());assertEquals("sit",v.actor.action);
        assertEquals(raw,Store.getDay(c,Store.today()).toString());assertEquals(initial,VillageProgress.snapshot(c).earned);
    }
    @Test public void slowReaderKeepsTheSelectedPlaceWhereasUndisturbedCatRunsItsOwnRoutine()throws Exception{
        VillageSceneView v=scene(VillageTheme.A,true);List<String> visits=new ArrayList<>();
        int[] cleared={0};v.setOnSelectionCleared(()->cleared[0]++);v.setInteractionListener((id,name)->visits.add(id));
        // In the default courtyard no ambient popups: the companion visits the tea table by itself.
        forward(v,8.3f);assertTrue(v.actor.walking());arrive(v);assertEquals("sniff",v.actor.action);
        assertTrue(visits.isEmpty());assertEquals(0,cleared[0]);
        tap(v,.16f,.6f);arrive(v);forward(v,.72f);assertEquals("tea_table",visits.get(0));capture(v,"06-tea").recycle();
        float x=v.actor.x,y=v.actor.y;tap(v,.67f,.36f);assertEquals(x,v.actor.x,.0001f);assertEquals(y,v.actor.y,.0001f);
        arrive(v);forward(v,.75f);capture(v,"07-lantern").recycle();x=v.actor.x;y=v.actor.y;
        forward(v,30);assertFalse(v.actor.walking());assertEquals(x,v.actor.x,.001f);assertEquals(y,v.actor.y,.001f);
        assertEquals(0,cleared[0]);assertEquals(2,visits.size());
    }
    @Test public void returningToCourtyardReflectsNeutralLedgerInActualOriginalCup_NotARewardToast()throws Exception{
        Store.prefs(c).edit().clear().commit();VillageTheme.A.choose(c);
        VillageSceneView v=scene(VillageTheme.A,false);
        Bitmap early=capture(v,"08-empty-cup");float x=v.camera.x(128f/780),y=v.camera.y(620f/1118);
        Store.updateDay(c,Store.today(),new JSONObject().put("mood",1).put("energy",1).put("walkMinutes",0));
        v.setProgress(VillageProgress.snapshot(c));assertTrue(v.isOverview());v.toggleOverview();assertTrue(v.isCourtyard());
        Bitmap after=capture(v,"09-first-daisy");int changed=0,beyond=0;
        for(int j=0;j<H;j++)for(int i=0;i<W;i++)if(early.getPixel(i,j)!=after.getPixel(i,j)){
            if(Math.abs(i-x)<50&&Math.abs(j-y)<42)changed++;else beyond++;
        }
        assertTrue("physical change visible just above cup",changed>90);assertEquals("source painting is not changed elsewhere",0,beyond);
        early.recycle();after.recycle();assertEquals(2,VillageProgress.snapshot(c).earned);
    }
    @Test public void noMotionAndAccessibilityKeepWaterActionWithoutClockOrWading()throws Exception{
        for(VillageTheme theme:VillageTheme.values()){
            VillageSceneView v=scene(theme,false);AccessibilityNodeInfo n=v.createAccessibilityNodeInfo();boolean found=false;
            for(AccessibilityNodeInfo.AccessibilityAction action:n.getActionList())if("물수제비 뜨기".contentEquals(action.getLabel()==null?"":action.getLabel())){
                assertTrue(v.performAccessibilityAction(action.getId(),null));found=true;
            }
            assertTrue(found);assertFalse(v.actor.walking());assertEquals("sit",v.actor.action);assertTrue(v.actor.map.snap(v.actor.x,v.actor.y).distance<.001f);
            Bitmap a=capture(v,theme.id+"-still-shore");forward(v,4);Bitmap b=capture(v,theme.id+"-still-again");
            assertTrue("static game outcome, no animation",a.sameAs(b));a.recycle();b.recycle();
        }
    }

    @Test public void anInterruptedJourneyTurnsIntoAnUprightDoorPerch_NotTheTeaSniff()throws Exception{
        VillageSceneView v=scene(VillageTheme.A,true);
        tap(v,.16f,.60f);forward(v,.37f);assertTrue(v.actor.walking());float x=v.actor.x,y=v.actor.y;
        tap(v,.67f,.36f);assertEquals(x,v.actor.x,0f);assertEquals(y,v.actor.y,0f);
        arrive(v);forward(v,1.54f);assertEquals("listen",v.actor.action);capture(v,"10-listen-at-door").recycle();
        BrushTailActing.Sample a=new BrushTailActing.Sample();BrushTailActing.sample(a,v.actor.action,v.actor.elapsed,0,180,false);
        assertEquals("upright registered sitting artwork, not just another caption",BrushTailActing.SIT,a.cel);
        tap(v,.16f,.60f);arrive(v);forward(v,1.54f);assertEquals("sniff",v.actor.action);
        BrushTailActing.sample(a,v.actor.action,v.actor.elapsed,0,180,false);assertEquals(BrushTailActing.SNIFF,a.cel);
        capture(v,"11-smell-at-table").recycle();
    }
    @Test public void tappingVisibleWaterFarFromAmbientGlintsPlaysInEveryThemeWithoutInventingHealthData(){
        float[][] xy={{.86f,.97f},{.74f,.49f},{.80f,.91f}};
        String before=Store.getDay(c,Store.today()).toString();int leaves=VillageProgress.snapshot(c).earned;
        int n=0;for(VillageTheme theme:VillageTheme.values()){
            VillageSceneView v=scene(theme,false);if(!v.isCourtyard())v.toggleOverview();
            float[] q=xy[n++];assertNotNull(theme+" accepts its painted water",VillageFieldPlay.waterAt(v.art,q[0],q[1]));
            assertNull("non-water is not a toy",VillageFieldPlay.waterAt(v.art,v.actor.x,v.actor.y));
            tap(v,q[0],q[1]);assertEquals("sit",v.actor.action);
            assertTrue("no walking on water",v.actor.map.snap(v.actor.x,v.actor.y).distance<.001f);
        }
        assertEquals(before,Store.getDay(c,Store.today()).toString());assertEquals(leaves,VillageProgress.snapshot(c).earned);
    }
}
