package com.harurhythm.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.time.LocalDate;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/** User-authorized sole Waterway world, original art and synthetic-only data. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class WaterwayOnlyTest {
    private final Context ctx=RuntimeEnvironment.getApplication();
    static final int W=720,H=1560;
    interface Match{boolean ok(View v);}
    static View find(View v,Match m){
        if(m.ok(v))return v;
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){
            View x=find(((ViewGroup)v).getChildAt(i),m);if(x!=null)return x;
        }return null;
    }
    static void layout(View v){v.measure(View.MeasureSpec.makeMeasureSpec(W,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(H,View.MeasureSpec.EXACTLY));v.layout(0,0,W,H);}
    static boolean text(View v,String s){return v instanceof TextView&&s.contentEquals(((TextView)v).getText());}
    static void tap(ViewGroup root,VillageSceneView map,float x,float y){
        int[] r=new int[2],m=new int[2];root.getLocationInWindow(r);map.getLocationInWindow(m);
        float sx=x+m[0]-r[0],sy=y+m[1]-r[1];long t=SystemClock.uptimeMillis();
        for(int k:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){
            MotionEvent e=MotionEvent.obtain(t,t+30*k,k,sx,sy,0);
            try{assertTrue(root.dispatchTouchEvent(e));}finally{e.recycle();}
        }
    }
    @Test public void oldTeaAndIslandPrefsNeverOpenThoseWorldsOrChangeDiary()throws Exception{
        String d=Store.today();Store.updateDay(ctx,d,new JSONObject().put("mood",2).put("walkMinutes",0).put("note","합성 메모"));
        int earned=VillageProgress.snapshot(ctx).earned;String before=Store.getDay(ctx,d).toString();
        for(String old:new String[]{"a","d","unknown","c"}){
            ctx.getSharedPreferences("ui",0).edit().putString("village_theme",old).commit();
            ActivityController<MainActivity> ctl=Robolectric.buildActivity(MainActivity.class).setup();
            try{
                ViewGroup root=ctl.get().findViewById(android.R.id.content);layout(root);
                VillageSceneView s=(VillageSceneView)find(root,v->v instanceof VillageSceneView);
                assertNotNull(s);assertEquals(VillageTheme.C,s.art.theme);assertFalse(s.isCourtyard());
                assertNull(find(root,x->text(x,"테마")||text(x,"찻집의 하루")||text(x,"손바닥 마을")));
                assertNotNull(find(root,x->text(x,"골목 산책")));
                assertEquals(before,Store.getDay(ctx,d).toString());assertEquals(earned,VillageProgress.snapshot(ctx).earned);
            }finally{ctl.pause().stop().destroy();}
        }
    }
    /** Real root-dispatched tap on authored water, not a forced actor pose. Static mode
     * makes the pixel difference deterministic and verifies the reduced-motion cue. */
    @Test public void tapPaintedCanalMakesLocalRippleWithoutWalkingOrRecording()throws Exception{
        ctx.getSharedPreferences("ui",0).edit().putBoolean("scene_motion",false).commit();
        String d=Store.today();String diary=Store.getDay(ctx,d).toString();int earned=VillageProgress.snapshot(ctx).earned;
        ActivityController<MainActivity> ctl=Robolectric.buildActivity(MainActivity.class).setup();
        try {
            ViewGroup root=ctl.get().findViewById(android.R.id.content);layout(root);
            VillageSceneView map=(VillageSceneView)find(root,x->x instanceof VillageSceneView);
            assertNotNull(map);map.toggleOverview();layout(root);
            VillageMap.Wisp anchor=null;for(VillageMap.Wisp w:map.art.game.ambient)if("ripple".equals(w.type)){anchor=w;break;}
            assertNotNull(anchor);
            float sx=map.camera.x(anchor.x),sy=map.camera.y(anchor.y);
            float px=map.actor.x,py=map.actor.y;String pose=map.actor.action;
            Bitmap a=Bitmap.createBitmap(map.getWidth(),map.getHeight(),Bitmap.Config.ARGB_8888);
            Bitmap b=Bitmap.createBitmap(map.getWidth(),map.getHeight(),Bitmap.Config.ARGB_8888);
            try{
                map.renderFrame(new Canvas(a),0,true);tap(root,map,sx,sy);map.renderFrame(new Canvas(b),0,true);
                int count=0;for(int y=Math.max(0,(int)sy-20);y<Math.min(a.getHeight(),(int)sy+21);y++)
                    for(int x=Math.max(0,(int)sx-45);x<Math.min(a.getWidth(),(int)sx+46);x++)
                        if(a.getPixel(x,y)!=b.getPixel(x,y))count++;
                assertTrue("authored river tap changes local pixels",count>10);
                String capture=System.getenv("HARU_CAPTURE_DIR");
                if(capture!=null&&!capture.isEmpty()){
                    java.io.File dir=new java.io.File(capture);assertTrue(dir.isDirectory()||dir.mkdirs());
                    try(java.io.FileOutputStream out=new java.io.FileOutputStream(new java.io.File(dir,"waterway-before-ripple.png"))){assertTrue(a.compress(Bitmap.CompressFormat.PNG,100,out));}
                    try(java.io.FileOutputStream out=new java.io.FileOutputStream(new java.io.File(dir,"waterway-with-ripple.png"))){assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,out));}
                }
                assertEquals(px,map.actor.x,0f);assertEquals(py,map.actor.y,0f);assertEquals(pose,map.actor.action);
                assertEquals(diary,Store.getDay(ctx,d).toString());assertEquals(earned,VillageProgress.snapshot(ctx).earned);
                assertEquals("ripple is not a navigation action",null,org.robolectric.Shadows.shadowOf(ctl.get()).getNextStartedActivity());
            }finally{a.recycle();b.recycle();}
        }finally{ctl.pause().stop().destroy();}
    }
}
