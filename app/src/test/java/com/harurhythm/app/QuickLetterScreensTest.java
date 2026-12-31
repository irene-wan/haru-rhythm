package com.harurhythm.app;

import android.content.*;
import android.graphics.*;
import android.view.View;
import android.view.ViewGroup;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import java.io.*;
import static org.junit.Assert.*;

/** Opt-in actual Android View renders (not Samsung-device screenshots); synthetic records only. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class QuickLetterScreensTest {
    private static Bitmap drawPortrait(View view){
        Bitmap bm=Bitmap.createBitmap(view.getWidth(),view.getHeight(),Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bm));return bm;
    }
    @Test public void popupPortraitActuallyMovesAndHonorsQuietMotionPreference(){
        Context c=RuntimeEnvironment.getApplication();
        SharedPreferences prefs=c.getSharedPreferences("ui",Context.MODE_PRIVATE);
        prefs.edit().putBoolean("scene_motion",true).commit();
        BrushTailPortraitView portrait=new BrushTailPortraitView(c);
        portrait.measure(View.MeasureSpec.makeMeasureSpec(164,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(164,View.MeasureSpec.EXACTLY));
        portrait.layout(0,0,164,164);
        Bitmap initial=drawPortrait(portrait);boolean motion=false;
        for(int i=0;i<44&&!motion;i++){
            org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(100));
            Bitmap next=drawPortrait(portrait);motion|=!initial.sameAs(next);next.recycle();
        }
        initial.recycle();assertTrue("portrait must visibly animate over time",motion);
        prefs.edit().putBoolean("scene_motion",false).commit();
        Bitmap still=drawPortrait(portrait);
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofSeconds(2));
        Bitmap repeat=drawPortrait(portrait);
        assertTrue("quiet motion must freeze the same character pose",still.sameAs(repeat));still.recycle();repeat.recycle();
    }
    @Test public void renderSyntheticLetters()throws Exception{
        String path=System.getenv("HARU_CAPTURE_DIR");Assume.assumeTrue(path!=null&&!path.isEmpty());
        File dir=new File(path);assertTrue(dir.mkdirs()||dir.isDirectory());
        Context context=RuntimeEnvironment.getApplication();
        for(String type:new String[]{"MOOD","MEDICATION","SLEEP","WALK"}){
            Intent i=new Intent(context,QuickLogActivity.class).putExtra("type",type).putExtra("date",Store.today())
                .putExtra("scheduleId","sample-"+type).putExtra("hour",8).putExtra("label","아침 식후");
            QuickLogActivity a=Robolectric.buildActivity(QuickLogActivity.class,i).setup().get();
            assertFalse(a.isFinishing());
            View v=((ViewGroup)a.findViewById(android.R.id.content)).getChildAt(0);float d=a.getResources().getDisplayMetrics().density;
            int width=Math.round(348*d),limit=Math.round(700*d);
            v.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(limit,View.MeasureSpec.AT_MOST));
            v.layout(0,0,width,v.getMeasuredHeight());assertTrue(v.getHeight()>0);
            Bitmap bm=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);v.draw(new Canvas(bm));
            File out=new File(dir,"letter-"+type.toLowerCase(java.util.Locale.ROOT)+".png");
            try(OutputStream os=new FileOutputStream(out)){assertTrue(bm.compress(Bitmap.CompressFormat.PNG,100,os));}
            bm.recycle();a.finish();
        }
    }
}
