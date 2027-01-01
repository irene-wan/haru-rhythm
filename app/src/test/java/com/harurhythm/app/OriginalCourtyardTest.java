package com.harurhythm.app;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDate;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class OriginalCourtyardTest {
    final Context ctx=RuntimeEnvironment.getApplication();
    static final int W=720,H=1560;
    void layout(View v){v.measure(View.MeasureSpec.makeMeasureSpec(W,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(H,View.MeasureSpec.EXACTLY));v.layout(0,0,W,H);}
    static View find(View v,String desc){
        if(v.getVisibility()!=View.VISIBLE)return null;
        if(desc==null&&v instanceof VillageSceneView)return v;
        if(desc!=null&&desc.contentEquals(v.getContentDescription()==null?"":v.getContentDescription()))return v;
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){View r=find(((ViewGroup)v).getChildAt(i),desc);if(r!=null)return r;}
        return null;
    }
    void tap(ViewGroup root,View at,float x,float y){
        assertNotNull(at);int[] a=new int[2],b=new int[2];at.getLocationInWindow(a);root.getLocationInWindow(b);
        x+=a[0]-b[0];y+=a[1]-b[1];assertTrue(x>0&&x<W&&y>0&&y<H);long t=SystemClock.uptimeMillis();
        for(int event:new int[]{0,1}){MotionEvent e=MotionEvent.obtain(t,t+event*32,event,x,y,0);try{assertTrue(root.dispatchTouchEvent(e));}finally{e.recycle();}}
    }
    void click(ViewGroup root,String desc){View v=find(root,desc);assertNotNull(desc,v);tap(root,v,v.getWidth()*.5f,v.getHeight()*.5f);org.robolectric.shadows.ShadowLooper.runUiThreadTasks();}
    void touchMap(ViewGroup root,VillageSceneView v,float u,float y){tap(root,v,v.camera.x(u),v.camera.y(y));}
    void capture(View v,String name)throws Exception{
        String path=System.getenv("HARU_CAPTURE_DIR");if(path==null||path.isEmpty())return;
        File dir=new File(path);assertTrue(dir.exists()||dir.mkdirs());
        Bitmap b=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);v.draw(new Canvas(b));
        try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,out));}finally{b.recycle();}
    }
    void arrive(VillageSceneView v){
        for(int i=0;i<160&&v.actor.walking();i++){v.advance(.06f);assertTrue("stays on courtyard path",v.actor.map.snap(v.actor.x,v.actor.y).distance<.001f);}
        assertFalse("resident arrives",v.actor.walking());
    }
    @Test public void exactPlateAndTwoLinkedSpacesRespondToRealTouchesButDoNotLog()throws Exception{
        VillageTheme.A.choose(ctx);Store.prefs(ctx).edit().clear().commit();
        ctx.getSharedPreferences("ui",0).edit().putBoolean("scene_motion",true).commit();
        // Prepare stage 2 in the test fixture, not by interacting with the courtyard.
        for(int i=0;i<2;i++)Store.updateDay(ctx,LocalDate.parse(Store.today()).minusDays(i).toString(),new JSONObject().put("mood",2));
        int ledger=VillageProgress.snapshot(ctx).earned;String entry=Store.getDay(ctx,Store.today()).toString();
        ActivityController<MainActivity> controller=Robolectric.buildActivity(MainActivity.class).setup();
        try{
            MainActivity a=controller.get();ViewGroup root=a.findViewById(android.R.id.content);layout(root);
            VillageSceneView v=(VillageSceneView)find(root,null);assertNotNull(v);assertTrue(v.isCourtyard());
            assertEquals(780,v.art.scene.getWidth());assertEquals(1118,v.art.scene.getHeight());assertNotNull(v.art.originalIdle);
            assertTrue("entire original doorway and cat, no stretched/cropped sides",v.camera.world.left>=-1&&v.camera.world.right<=W+1);
            assertTrue("roof and lower foreground retained",v.camera.world.top>=-1&&v.camera.world.bottom<=v.getHeight()+1);
            capture(root,"original-A-01-courtyard");
            touchMap(root,v,v.actor.x,v.actor.y-.09f);assertEquals("greet",v.actor.action);
            v.advance(.65f);capture(root,"original-A-02-greeting");
            touchMap(root,v,.41f,.868f);assertTrue(v.actor.walking());v.advance(.67f);capture(root,"original-A-03-steps");arrive(v);
            touchMap(root,v,.16f,.60f);arrive(v);assertEquals("sniff",v.actor.action);layout(root);
            assertNotNull(find(root,"찻상에서 메모 쓰기 열기"));capture(root,"original-A-04-table");
            touchMap(root,v,.67f,.36f);arrive(v);layout(root);assertNotNull(find(root,"찻집의 하루에서 마음 기록 열기"));
            assertNull("no automatic form",Shadows.shadowOf(a).getNextStartedActivity());
            HomeTestActions.select(root,"마을 전체 보기");layout(root);assertFalse(v.isCourtyard());assertTrue(v.isOverview());assertEquals(9,v.art.items.length);
            capture(root,"original-A-05-world");
            VillageArt.Item flower=null;for(VillageArt.Item p:v.art.items)if(p.id.equals("stage2"))flower=p;assertNotNull(flower);
            boolean hit=false;for(int k=0;k<64&&!hit;k++){
                float nx=(k%8+.5f)/8,ny=(k/8+.5f)/8;
                if((flower.image.getPixel((int)(nx*flower.image.getWidth()),(int)(ny*flower.image.getHeight()))>>>24)<155)continue;
                float w=flower.w*v.camera.world.width(),h=w*flower.image.getHeight()/flower.image.getWidth();
                tap(root,v,v.camera.x(flower.x)+(nx-.5f)*w,v.camera.y(flower.y)+(ny-1)*h);layout(root);
                hit=find(root,"들꽃밭에서 메모 쓰기 열기")!=null;
            }
            assertTrue("whole map retains unlocked live landmarks",hit);arrive(v);assertFalse(v.visitPlace("stage7"));
            HomeTestActions.select(root,"찻집 앞 돌아가기");layout(root);assertTrue(v.isCourtyard());assertEquals("idle",v.actor.action);assertTrue(v.actor.left);
            assertEquals(ledger,VillageProgress.snapshot(ctx).earned);assertEquals(entry,Store.getDay(ctx,Store.today()).toString());
            touchMap(root,v,.67f,.36f);layout(root);click(root,"찻집의 하루에서 마음 기록 열기");
            Intent route=Shadows.shadowOf(a).getNextStartedActivity();assertNotNull(route);assertEquals("MOOD",route.getStringExtra("type"));
            assertEquals(entry,Store.getDay(ctx,Store.today()).toString());
        }finally{controller.pause().stop().destroy();}
    }
}
