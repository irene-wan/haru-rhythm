package com.harurhythm.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PetTouchTest {
    final Context ctx=RuntimeEnvironment.getApplication();
    VillageSceneView scene(){
        ctx.getSharedPreferences("ui",0).edit().putBoolean("scene_motion",true).commit();
        VillageSceneView v=new VillageSceneView(ctx,VillageTheme.C);
        v.measure(View.MeasureSpec.makeMeasureSpec(540,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(800,View.MeasureSpec.EXACTLY));v.layout(0,0,540,800);
        return v;
    }
    float width(VillageSceneView v){return v.art.width*v.camera.world.width()*v.art.game.scale(v.actor.y);}
    void event(VillageSceneView v,int code,float x,float y){
        long t=SystemClock.uptimeMillis();MotionEvent e=MotionEvent.obtain(t,t,code,x,y,0);
        try{assertTrue(v.dispatchTouchEvent(e));}finally{e.recycle();}
    }
    void capture(VillageSceneView v,int f)throws Exception{
        String root=System.getenv("HARU_CAPTURE_DIR");if(root==null||root.isEmpty())return;
        File dir=new File(root,"direct-stroke");assertTrue(dir.isDirectory()||dir.mkdirs());
        Bitmap b=Bitmap.createBitmap(540,800,Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        try(FileOutputStream o=new FileOutputStream(new File(dir,String.format(Locale.ROOT,"%03d.png",f)))){assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,o));}finally{b.recycle();}
    }
    @Test public void rubbingIsContinuousAndDoesNotPanOrMoveThePaws()throws Exception{
        VillageSceneView v=scene();AtomicInteger moments=new AtomicInteger();
        v.setStrokeCompletedListener(moments::incrementAndGet);
        float x=v.camera.x(v.actor.x),y=v.camera.y(v.actor.y)-width(v)*.4f;
        float rootX=v.actor.x,rootY=v.actor.y,cameraX=v.camera.cx,cameraY=v.camera.cy,w=width(v);
        String diary=Store.getDay(ctx,Store.today()).toString();
        capture(v,0);event(v,MotionEvent.ACTION_DOWN,x-w*.20f,y);
        for(int i=0;i<32;i++){event(v,MotionEvent.ACTION_MOVE,x+w*.24f*(i%2==0?1:-1),y);
            v.advance(.05f);capture(v,i+1);}
        assertEquals("stroke",v.actor.action);assertTrue(v.actor.elapsed>1);
        assertEquals(0,moments.get());
        event(v,MotionEvent.ACTION_UP,x,y);assertEquals("petRelease",v.actor.action);assertEquals(1,moments.get());
        for(int i=0;i<20;i++){v.advance(.05f);capture(v,i+33);}
        assertEquals("idle",v.actor.action);
        assertEquals(rootX,v.actor.x,0);assertEquals(rootY,v.actor.y,0);assertEquals(cameraX,v.camera.cx,0);assertEquals(cameraY,v.camera.cy,0);
        assertEquals(diary,Store.getDay(ctx,Store.today()).toString());
    }
    @Test public void cancelledStrokeDoesNotRecordAndDoesNotStartWalking(){
        VillageSceneView v=scene();AtomicInteger moments=new AtomicInteger();v.setStrokeCompletedListener(moments::incrementAndGet);
        float x=v.camera.x(v.actor.x),y=v.camera.y(v.actor.y)-width(v)*.4f,w=width(v);
        event(v,MotionEvent.ACTION_DOWN,x-w*.22f,y);
        event(v,MotionEvent.ACTION_MOVE,x+w*.22f,y);
        event(v,MotionEvent.ACTION_MOVE,x-w*.22f,y);
        event(v,MotionEvent.ACTION_CANCEL,x,y);
        assertEquals(0,moments.get());assertFalse(v.actor.walking());
        v.advance(1);assertEquals("idle",v.actor.action);
    }
    @Test public void loadedSoundIsRateLimitedAndHonorsMuteAndSilentMode(){
        android.media.AudioManager audio=ctx.getSystemService(android.media.AudioManager.class);
        audio.setRingerMode(android.media.AudioManager.RINGER_MODE_NORMAL);
        CatVoice voice=new CatVoice(ctx);
        try{
            voice.attach();
            android.media.SoundPool pool=org.robolectric.util.ReflectionHelpers.getField(voice,"pool");
            assertNotNull(pool);
            org.robolectric.shadows.ShadowSoundPool shadow=org.robolectric.shadow.api.Shadow.extract(pool);
            shadow.notifyResourceLoaded(R.raw.cat_meow,true);shadow.notifyResourceLoaded(R.raw.cat_purr,true);
            assertTrue(voice.play(false));assertTrue(shadow.wasResourcePlayed(R.raw.cat_meow));
            assertFalse(voice.play(false));assertEquals(1,shadow.getResourcePlaybacks(R.raw.cat_meow).size());
            org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofSeconds(1));
            assertTrue(voice.play(true));assertTrue(shadow.wasResourcePlayed(R.raw.cat_purr));
            ctx.getSharedPreferences("ui",0).edit().putBoolean("cat_sound",false).apply();
            org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofSeconds(1));
            assertFalse(voice.play(false));
            ctx.getSharedPreferences("ui",0).edit().putBoolean("cat_sound",true).apply();
            audio.setRingerMode(android.media.AudioManager.RINGER_MODE_SILENT);
            assertFalse(voice.play(false));
        }finally{voice.release();}
    }
    @Test public void tappingVisibleYarnCanNudgeItBeforeTheAutomaticNudge(){
        VillageSceneView v=scene();v.care("play","");
        VillageCompanion c=org.robolectric.util.ReflectionHelpers.getField(v,"companion");
        for(int i=0;i<70&&c.beat!=VillageCompanion.Beat.ENGAGE;i++)v.advance(.05f);
        assertEquals(VillageCompanion.Beat.ENGAGE,c.beat);v.advance(.35f);
        float px=org.robolectric.util.ReflectionHelpers.getField(c,"px"),py=org.robolectric.util.ReflectionHelpers.getField(c,"py");
        float x=v.camera.x(px),y=v.camera.y(py);
        event(v,MotionEvent.ACTION_DOWN,x,y);event(v,MotionEvent.ACTION_UP,x,y);
        assertNotEquals(VillageCompanion.Beat.ENGAGE,c.beat);
    }
    @Test public void audioPreferenceIsIndependentOfHealthAndMotion(){
        assertTrue(CatVoice.enabled(ctx));ctx.getSharedPreferences("ui",0).edit().putBoolean("cat_sound",false).apply();
        assertFalse(CatVoice.enabled(ctx));assertTrue(ctx.getSharedPreferences("ui",0).getBoolean("scene_motion",true));
        assertEquals(0,CatCare.read(ctx).count);
    }
}
