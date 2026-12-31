package com.harurhythm.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/** Real DOWN/UP, MOVE, two-pointer and accessibility actions on the native canvas. No mock
 * controller substitutes for Android touch dispatch. Output sequences contain synthetic data only. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class VillagePlayInteractionTest {
    private final Context ctx=RuntimeEnvironment.getApplication();
    private static final int W=720,H=1100;
    private VillageSceneView make(VillageTheme theme,boolean animate){
        ctx.getSharedPreferences("ui",0).edit().putBoolean("scene_motion",animate).commit();
        VillageSceneView v=new VillageSceneView(ctx,theme);
        v.measure(View.MeasureSpec.makeMeasureSpec(W,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(H,View.MeasureSpec.EXACTLY));
        v.layout(0,0,W,H);return v;
    }
    private void event(VillageSceneView view,int code,float x,float y){
        long now=SystemClock.uptimeMillis();MotionEvent e=MotionEvent.obtain(now,now,code,x,y,0);
        try{assertTrue(view.dispatchTouchEvent(e));}finally{e.recycle();}
    }
    private void tap(VillageSceneView v,float sx,float sy){assertTrue("touch inside viewport",sx>=0&&sx<=W&&sy>=0&&sy<=H);event(v,0,sx,sy);event(v,1,sx,sy);}
    private void point(VillageSceneView v,float u,float y){tap(v,v.camera.x(u),v.camera.y(y));}
    private void multi(VillageSceneView v,int action,float first,float second){
        long now=SystemClock.uptimeMillis();MotionEvent.PointerProperties[] props=new MotionEvent.PointerProperties[2];
        MotionEvent.PointerCoords[] coords=new MotionEvent.PointerCoords[2];
        for(int i=0;i<2;i++){props[i]=new MotionEvent.PointerProperties();props[i].id=i;props[i].toolType=MotionEvent.TOOL_TYPE_FINGER;
            coords[i]=new MotionEvent.PointerCoords();coords[i].x=i==0?first:second;coords[i].y=430;coords[i].pressure=1;coords[i].size=1;}
        MotionEvent e=MotionEvent.obtain(now,now,action,2,props,coords,0,0,1,1,0,0,0,0);try{assertTrue(v.dispatchTouchEvent(e));}finally{e.recycle();}
    }
    private Bitmap frame(VillageSceneView v){
        Bitmap b=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);v.draw(new Canvas(b));return b;
    }
    private void save(VillageSceneView v,String name,int i)throws Exception{
        String out=System.getenv("HARU_CAPTURE_DIR");if(out==null||out.isEmpty())return;
        File dir=new File(out,"live-"+name);assertTrue(dir.isDirectory()||dir.mkdirs());
        Bitmap full=frame(v),b=Bitmap.createScaledBitmap(full,W/2,H/2,true);
        try(FileOutputStream os=new FileOutputStream(new File(dir,String.format(Locale.ROOT,"%03d.png",i)))){
            assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,os));
        }finally{b.recycle();full.recycle();}
    }
    private VillagePaths.Point visibleGround(VillageSceneView v){
        VillagePaths.Point to=null;float best=0;RectF house=v.art.game.hotspots.get("starter");
        for(int i=0;i<v.actor.map.p.length;i++){
            if(v.actor.map.minStage[i]>1)continue;
            VillagePaths.Point p=v.actor.map.p[i];float x=v.camera.x(p.x),y=v.camera.y(p.y);
            if(x<8||x>W-8||y<8||y>H-8||house.contains(p.x,p.y))continue;
            float d=v.actor.map.distance(p.x,p.y,v.actor.x,v.actor.y);
            if(d>best){best=d;to=p;}
        }assertNotNull("Each first composition has exposed walkable ground",to);return to;
    }
    @Test public void realMapTapsInAllThreeWorlds_greetWalkVisitAndCannotWriteJournal()throws Exception{
        String date=Store.today(),original=Store.getDay(ctx,date).toString();int leaves=VillageProgress.snapshot(ctx).earned;
        for(VillageTheme theme:VillageTheme.values()){
            VillageSceneView v=make(theme,true);List<String> visits=new ArrayList<>();
            v.setInteractionListener((id,title)->visits.add(id));
            float catX=v.camera.x(v.actor.x),catY=v.camera.y(v.actor.y)-v.art.width*v.camera.world.width()*v.art.game.scale(v.actor.y)*.35f;
            assertTrue("first pose visible: "+theme,catX>0&&catX<W&&catY>0&&catY<H);
            save(v,theme.id,0);tap(v,catX,catY);assertEquals("greet",v.actor.action);assertTrue(visits.isEmpty());
            for(int i=1;i<=8;i++){v.advance(.10f);save(v,theme.id,i);}
            VillagePaths.Point goal=visibleGround(v);point(v,goal.x,goal.y);assertTrue("ground tap starts walking: "+theme,v.actor.walking());
            float first=v.actor.travel;
            for(int i=0;i<80&&v.actor.walking();i++){
                v.advance(.1f);assertTrue("only authored dry roads: "+theme,v.actor.map.snap(v.actor.x,v.actor.y).distance<.001f);
                if(i<22)save(v,theme.id,i+9);
            }
            assertFalse("reaches tapped ground: "+theme,v.actor.walking());assertTrue(v.actor.travel>first+.06f);
            assertEquals(goal.x,v.actor.x,.002f);assertEquals(goal.y,v.actor.y,.002f);assertTrue(visits.isEmpty());
            v.resetCamera();RectF roof=v.art.game.hotspots.get("starter");
            assertTrue("reset keeps the actual resident in frame",v.camera.x(v.actor.x)>0&&v.camera.x(v.actor.x)<W&&v.camera.y(v.actor.y)>0&&v.camera.y(v.actor.y)<H);
            if(v.camera.x(roof.centerX())<6||v.camera.x(roof.centerX())>W-6||v.camera.y(roof.centerY())<6||v.camera.y(roof.centerY())>H-6)v.toggleOverview();
            point(v,roof.centerX(),roof.centerY());
            assertEquals("starter",visits.get(0));save(v,theme.id,32);
            for(int i=0;i<100&&v.actor.walking();i++){v.advance(.1f);assertTrue(v.actor.map.snap(v.actor.x,v.actor.y).distance<.001f);}
            assertEquals(theme==VillageTheme.A?"sniff":"sit",v.actor.action);
            v.advance(.65f);save(v,theme.id,33);
            assertFalse("locked facility must not interact",v.visitPlace("stage7"));
            assertEquals(original,Store.getDay(ctx,date).toString());assertEquals(leaves,VillageProgress.snapshot(ctx).earned);
        }
    }
    @Test public void panAndPinchAreNotTaps_noUnintendedWalkOrLog(){
        for(VillageTheme theme:VillageTheme.values()){
            VillageSceneView v=make(theme,true);List<String> visits=new ArrayList<>();v.setInteractionListener((id,title)->visits.add(id));
            float oldWidth=v.camera.world.width(),cx=v.camera.cx;
            event(v,0,480,430);event(v,2,355,450);event(v,1,300,450);
            if(theme==VillageTheme.A)assertEquals("uncropped courtyard initially fits so there is no horizontal overflow",cx,v.camera.cx,.001f);
            else assertTrue("drag moves camera",Math.abs(v.camera.cx-cx)>.002f);
            assertEquals("idle",v.actor.action);assertTrue(visits.isEmpty());
            event(v,0,250,430);multi(v,MotionEvent.ACTION_POINTER_DOWN|(1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT),250,465);
            multi(v,MotionEvent.ACTION_MOVE,175,540);multi(v,MotionEvent.ACTION_POINTER_UP|(1<<MotionEvent.ACTION_POINTER_INDEX_SHIFT),175,540);
            event(v,1,175,430);assertTrue("pinch zooms world",v.camera.world.width()>oldWidth*1.5f);
            assertTrue(visits.isEmpty());assertEquals("idle",v.actor.action);
            v.toggleOverview();assertTrue(v.isOverview());
            assertTrue(v.camera.world.width()<=W+.5f&&v.camera.world.height()<=H+.5f);
            v.toggleOverview();assertFalse(v.isOverview());assertEquals(oldWidth,v.camera.world.width(),1.5f);
        }
    }
    @Test public void accessiblePlaceIsInstantWithReducedMotionAndSameLedger(){
        VillageSceneView v=make(VillageTheme.C,false);List<String> visits=new ArrayList<>();v.setInteractionListener((id,title)->visits.add(id));
        int leaves=VillageProgress.snapshot(ctx).earned;
        AccessibilityNodeInfo info=v.createAccessibilityNodeInfo();boolean invoked=false;
        for(AccessibilityNodeInfo.AccessibilityAction a:info.getActionList())
            if((v.art.starterLabel+" 살펴보기").contentEquals(a.getLabel()==null?"":a.getLabel())){
                assertTrue(v.performAccessibilityAction(a.getId(),null));invoked=true;break;}
        assertTrue(invoked);assertEquals("starter",visits.get(0));assertEquals("sit",v.actor.action);
        VillagePaths.Point anchor=v.actor.map.p[v.art.game.targets.get("starter")];
        assertEquals(anchor.x,v.actor.x,.001f);assertEquals(anchor.y,v.actor.y,.001f);
        Bitmap a=frame(v),b=frame(v);assertTrue(a.sameAs(b));a.recycle();b.recycle();
        assertEquals(leaves,VillageProgress.snapshot(ctx).earned);
    }
    @Test public void everyUnlockedObjectHasAnActualOpaqueTappablePixelAndOwnReachableArrival()throws Exception{
        java.time.LocalDate today=java.time.LocalDate.parse(Store.today());
        for(int i=0;i<50;i++)Store.updateDay(ctx,today.minusDays(i).toString(),new org.json.JSONObject().put("mood",3));
        for(String dec:new String[]{"flowerbed","lantern","bench"})assertTrue(VillageProgress.buy(ctx,dec));
        int leaves=VillageProgress.snapshot(ctx).available;
        String original=Store.getDay(ctx,Store.today()).toString();
        for(VillageTheme theme:VillageTheme.values()){
            VillageSceneView v=make(theme,false);v.toggleOverview();assertTrue(v.isOverview());
            final List<String> hits=new ArrayList<>();v.setInteractionListener((id,title)->hits.add(id));
            for(VillageArt.Item p:v.art.items){
                float width=p.w*v.camera.world.width(),height=width*p.image.getHeight()/p.image.getWidth();
                boolean found=false;
                for(int j=1;j<=7&&!found;j++)for(int i=1;i<=7&&!found;i++){
                    float bx=i/8f,by=j/8f;
                    if((p.image.getPixel(Math.min(p.image.getWidth()-1,(int)(p.image.getWidth()*bx)),Math.min(p.image.getHeight()-1,(int)(p.image.getHeight()*by)))>>>24)<180)continue;
                    float x=v.camera.x(p.x)+width*(bx-.5f),y=v.camera.y(p.y)+height*(by-1);
                    if(x<0||x>W||y<0||y>H)continue;
                    hits.clear();tap(v,x,y);found=hits.contains(p.id);
                }
                assertTrue(theme.id+" object needs a visible tap target: "+p.id,found);
                VillagePaths.Point goal=v.actor.map.p[v.art.game.targets.get(p.id)];
                assertEquals(p.id+" safe arrival x",goal.x,v.actor.x,.001f);assertEquals(p.id+" safe arrival y",goal.y,v.actor.y,.001f);
            }
            assertEquals(leaves,VillageProgress.snapshot(ctx).available);assertEquals(original,Store.getDay(ctx,Store.today()).toString());
        }
    }
    @Test public void lockedIslandBridgeIsNotAGroundShortcut_targetReachableOnlyAfterGrowth(){
        VillageSceneView v=make(VillageTheme.D,true);VillagePaths graph=v.actor.map;int apex=v.art.game.targets.get("stage4");
        assertEquals(4,graph.minStage[apex]);assertNull(v.art.game.underFeet(v.actor.x,v.actor.y));
        VillagePaths.Point q=graph.p[apex];
        assertTrue("tapping locked bridge snaps elsewhere",graph.snap(q.x,q.y).distance>.02f);
        assertEquals(0,graph.route(graph.node(v.art.game.start),graph.node(apex)).length);
        graph.stage=4;assertTrue("deck adds an actual connected crossing",graph.route(graph.node(v.art.game.start),graph.node(apex)).length>=4);
        assertEquals("stage4",v.art.game.underFeet(q.x,q.y));assertEquals(0,graph.snap(q.x,q.y).distance,.001f);
    }
}
