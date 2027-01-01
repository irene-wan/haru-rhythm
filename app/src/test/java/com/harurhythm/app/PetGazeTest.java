package com.harurhythm.app;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import java.time.Duration;
import java.util.Locale;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowSoundPool;
import org.robolectric.util.ReflectionHelpers;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class PetGazeTest {
    private final Context ctx=RuntimeEnvironment.getApplication();
    private void event(VillageSceneView v,int code,float x,float y){
        long t=SystemClock.uptimeMillis();MotionEvent e=MotionEvent.obtain(t,t,code,x,y,0);
        try{assertTrue(v.dispatchTouchEvent(e));}finally{e.recycle();}
    }
    private void tap(VillageSceneView v){
        float w=v.art.width*v.camera.world.width()*v.art.game.scale(v.actor.y);
        float x=v.camera.x(v.actor.x),y=v.camera.y(v.actor.y)-w*.4f;
        event(v,MotionEvent.ACTION_DOWN,x,y);event(v,MotionEvent.ACTION_UP,x,y);
    }
    private Bitmap frame(VillageCatRenderer r,String action,float t,boolean reduced){
        Bitmap b=Bitmap.createBitmap(384,384,Bitmap.Config.ARGB_8888);
        r.drawPose(new Canvas(b),192,342,384,action,t,0,false,reduced);return b;
    }
    @Test public void wholeBodyAttentionChangesOnlyHeadAndNeckOnApprovedStandingPainting(){
        VillageCatRenderer r=VillageCatRenderer.body(ctx);
        Bitmap body=frame(r,"idle",0,true),front=frame(r,"greet",0,true),frontLater=frame(r,"greet",4,true);
        int changed=0;
        for(int y=0;y<384;y++)for(int x=0;x<384;x++)if(body.getPixel(x,y)!=front.getPixel(x,y)){
            assertTrue("unrelated coat or planted foot changed at "+x+","+y,x>=200&&y<197);changed++;
        }
        assertTrue("a visible facing pose",changed>1000);
        assertTrue("reduced motion is stable",front.sameAs(frontLater));
        body.recycle();front.recycle();frontLater.recycle();
        assertEquals(0f,BrushTailActing.gaze("greet",0,false),0f);
        assertEquals(1f,BrushTailActing.gaze("greet",.35f,false),0f);
        assertFalse(BrushTailActing.gazeClosed("greet",.35f,1,false));
        assertTrue(BrushTailActing.gazeClosed("greet",.95f,1,false));
        assertEquals(0f,BrushTailActing.gaze("greet",2,false),0f);
    }
    @Test public void oneTapFacesVisitorAndPurrsWithoutChangingDiaryOrRoot(){
        ctx.getSharedPreferences("ui",0).edit().putBoolean("scene_motion",true).putBoolean("cat_sound",true).commit();
        AudioManager am=ctx.getSystemService(AudioManager.class);am.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
        try(ActivityController<Activity> a=Robolectric.buildActivity(Activity.class).create()){
            Activity activity=a.get();
            VillageSceneView v=new VillageSceneView(activity,VillageTheme.C);activity.setContentView(v);a.start().resume().visible().windowFocusChanged(true);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            v.measure(View.MeasureSpec.makeMeasureSpec(540,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(800,View.MeasureSpec.EXACTLY));
            v.layout(0,0,540,800);
            assertTrue("attached to actual activity",v.isAttachedToWindow());assertTrue("focused actual activity",v.hasWindowFocus());
            CatVoice voice=ReflectionHelpers.getField(v,"voice");SoundPool pool=ReflectionHelpers.getField(voice,"pool");
            ShadowSoundPool sound=Shadow.extract(pool);sound.notifyResourceLoaded(R.raw.cat_meow,true);sound.notifyResourceLoaded(R.raw.cat_purr,true);
            float x=v.actor.x,y=v.actor.y;boolean side=v.actor.left;String diary=Store.getDay(ctx,Store.today()).toString();
            tap(v);assertEquals("greet",v.actor.action);assertTrue(sound.wasResourcePlayed(R.raw.cat_meow));
            v.advance(.30f);assertEquals(1f,BrushTailActing.gaze(v.actor.action,v.actor.elapsed,false),0f);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(740));assertTrue("first tap purrs, not only a second tap",sound.wasResourcePlayed(R.raw.cat_purr));
            assertEquals(1,sound.getResourcePlaybacks(R.raw.cat_purr).size());
            assertEquals(x,v.actor.x,0);assertEquals(y,v.actor.y,0);assertEquals(side,v.actor.left);
            assertEquals(diary,Store.getDay(ctx,Store.today()).toString());
        }
    }
    private void save(Bitmap b,File f)throws Exception{
        try(FileOutputStream out=new FileOutputStream(f)){assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,out));}
    }
    @Test public void captureNativeFirstTapAtDisplaySizeAndTurnKeys()throws Exception{
        String root=System.getenv("HARU_CAPTURE_DIR");org.junit.Assume.assumeTrue(root!=null&&!root.isEmpty());
        File d=new File(root,"first-tap-gaze");assertTrue(d.isDirectory()||d.mkdirs());
        ctx.getSharedPreferences("ui",0).edit().putBoolean("scene_motion",true).commit();
        VillageSceneView v=new VillageSceneView(ctx,VillageTheme.C);
        v.measure(View.MeasureSpec.makeMeasureSpec(540,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(800,View.MeasureSpec.EXACTLY));v.layout(0,0,540,800);
        tap(v);assertEquals("greet",v.actor.action);
        Bitmap screen=Bitmap.createBitmap(540,800,Bitmap.Config.ARGB_8888);
        for(int i=0;i<44;i++){screen.eraseColor(Color.TRANSPARENT);v.draw(new Canvas(screen));save(screen,new File(d,String.format(Locale.ROOT,"%03d.png",i)));v.advance(.05f);}
        screen.recycle();
        File keys=new File(d,"keys");assertTrue(keys.isDirectory()||keys.mkdirs());
        VillageCatRenderer r=VillageCatRenderer.body(ctx);
        for(int i=0;i<44;i++){Bitmap b=frame(r,"greet",i/20f,false);save(b,new File(keys,String.format(Locale.ROOT,"%03d.png",i)));b.recycle();}
    }
}
