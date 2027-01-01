package com.harurhythm.app;
import android.content.*;import android.view.*;import org.junit.*;import org.junit.runner.RunWith;
import org.robolectric.*;import org.robolectric.android.controller.ActivityController;import org.robolectric.annotation.*;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class VillageMotionTransferTest {
    VillageSceneView find(View v){if(v instanceof VillageSceneView)return (VillageSceneView)v;
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){VillageSceneView u=find(((ViewGroup)v).getChildAt(i));if(u!=null)return u;}return null;}
    void layout(View v){v.measure(View.MeasureSpec.makeMeasureSpec(720,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(1560,View.MeasureSpec.EXACTLY));v.layout(0,0,720,1560);}
    @Test public void switchingAtArrivalReachesTheSameFinalMotionFreeOutcome(){
        Context c=RuntimeEnvironment.getApplication();VillageTheme.A.choose(c);SharedPreferences ui=c.getSharedPreferences("ui",0);
        ui.edit().putBoolean("scene_motion",true).commit();
        ActivityController<MainActivity> h=Robolectric.buildActivity(MainActivity.class).setup();
        try{
            View root=h.get().findViewById(android.R.id.content);layout(root);VillageSceneView v=find(root);
            assertTrue(v.visitPlace("starter"));for(int i=0;i<200&&v.actor.walking();i++)v.advance(.05f);assertFalse(v.actor.walking());
            ui.edit().putBoolean("scene_motion",false).commit();org.robolectric.shadows.ShadowLooper.runUiThreadTasks();
            String switched=v.actor.action;VillageSceneView alone=new VillageSceneView(c,VillageTheme.A);layout(alone);assertTrue(alone.visitPlace("starter"));
            assertEquals("turning motion off at arrival should reach the same held pose as a fresh motion-free visit",alone.actor.action,switched);
        }finally{h.pause().stop().destroy();}
    }

    @Test public void togglingMidShoreRouteFacesWaterAndBackgroundCannotRunAnotherStep(){
        Context c=RuntimeEnvironment.getApplication();VillageTheme.A.choose(c);SharedPreferences ui=c.getSharedPreferences("ui",0);
        ui.edit().putBoolean("scene_motion",true).commit();ActivityController<MainActivity> h=Robolectric.buildActivity(MainActivity.class).setup();
        try{
            View root=h.get().findViewById(android.R.id.content);layout(root);VillageSceneView v=find(root);
            v.playByWater();v.advance(.27f);assertTrue(v.actor.walking());
            ui.edit().putBoolean("scene_motion",false).commit();org.robolectric.shadows.ShadowLooper.runUiThreadTasks();
            VillageSceneView fresh=new VillageSceneView(c,VillageTheme.A);layout(fresh);fresh.playByWater();
            assertFalse(v.actor.walking());assertEquals(fresh.actor.x,v.actor.x,0);assertEquals(fresh.actor.y,v.actor.y,0);
            assertEquals(fresh.actor.action,v.actor.action);assertEquals(fresh.actor.left,v.actor.left);
            float dist=v.actor.travel;ui.edit().putBoolean("scene_motion",true).commit();h.pause().stop();
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(26));
            assertEquals("no game simulation while hidden",dist,v.actor.travel,0);
        }finally{h.destroy();}
    }
}
