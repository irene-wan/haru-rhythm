package com.harurhythm.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.TimeZone;
import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/** Optional local visual QA of actual installed-app view code, with synthetic empty storage.
 * Set HARU_CAPTURE_DIR then run the corresponding Gradle testDebugUnitTest variant. No uploads. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class HomeWindowRenderTest {
    @Test public void renderDayNightAndReminderSettings() throws Exception {
        String out=System.getenv("HARU_CAPTURE_DIR");Assume.assumeTrue(out!=null&&!out.isBlank());
        File dir=new File(out);assertTrue(dir.isDirectory()||dir.mkdirs());
        TimeZone original=TimeZone.getDefault();
        try{
            zoneAtHour(12);
            ActivityController<MainActivity> day=Robolectric.buildActivity(MainActivity.class).setup();
            try{
                write(day.get(),dir,"home-day.png");
                frames(day.get(),dir);
                TextView diary=find(day.get().getWindow().getDecorView(),"하루 기록");assertNotNull(diary);diary.performClick();
                write(day.get(),dir,"day-diary.png");
                TextView nav=find(day.get().getWindow().getDecorView(),"알림 설정");assertNotNull(nav);nav.performClick();
                write(day.get(),dir,"home-settings.png");
            }finally{day.pause().stop().destroy();}
            zoneAtHour(20);
            ActivityController<MainActivity> night=Robolectric.buildActivity(MainActivity.class).setup();
            try{write(night.get(),dir,"home-dusk.png");}finally{night.pause().stop().destroy();}
        }finally{TimeZone.setDefault(original);}
    }
    private static void zoneAtHour(int desired){
        int offset=Math.floorMod(desired-LocalTime.now(ZoneOffset.UTC).getHour()+12,24)-12;
        TimeZone.setDefault(TimeZone.getTimeZone(ZoneOffset.ofHours(offset)));
    }
    private static TextView find(View v,String label){
        if(v instanceof TextView&&label.contentEquals(((TextView)v).getText()))return (TextView)v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){
            TextView hit=find(g.getChildAt(i),label);if(hit!=null)return hit;}}
        return null;
    }
    private static VillageSceneView scene(View v){
        if(v instanceof VillageSceneView)return (VillageSceneView)v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){
            VillageSceneView hit=scene(g.getChildAt(i));if(hit!=null)return hit;}}
        return null;
    }
    private static void frames(MainActivity a,File dir) throws Exception {
        VillageSceneView view=scene(a.findViewById(android.R.id.content));assertNotNull(view);
        File out=new File(dir,"scene-frames");assertTrue(out.isDirectory()||out.mkdirs());
        int w=view.getWidth(),h=view.getHeight();assertTrue(w>0&&h>0);
        Bitmap bmp=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        int[] initial=new int[w*h],other=new int[w*h];
        try{
            Canvas canvas=new Canvas(bmp);
            for(int i=0;i<=20;i+=5){
                float t=i/12f;
                view.renderFrame(canvas,t,false);
                if(i==0)bmp.getPixels(initial,0,w,0,0,w,h);
                if(i==20){
                    bmp.getPixels(other,0,w,0,0,w,h);
                    int different=0;
                    for(int y=h/8;y<h*7/8;y++)
                        for(int x=w/8;x<w*7/8;x++)if(initial[y*w+x]!=other[y*w+x])different++;
                    assertTrue("Village details move between distinct times",different>60);
                }
                try(FileOutputStream stream=new FileOutputStream(new File(out,String.format(java.util.Locale.ROOT,"frame-%03d.png",i)))){
                    assertTrue(bmp.compress(Bitmap.CompressFormat.PNG,100,stream));
                }
            }
            view.renderFrame(canvas,0,true);bmp.getPixels(initial,0,w,0,0,w,h);
            view.renderFrame(canvas,3,true);bmp.getPixels(other,0,w,0,0,w,h);
            assertArrayEquals("Reduced motion is a fully still scene even after a greeting",initial,other);
        }finally{bmp.recycle();}
    }
    private static void write(MainActivity a,File dir,String name) throws Exception {
        float d=a.getResources().getDisplayMetrics().density;
        int w=Math.round(360*d),h=Math.round(780*d);View v=a.findViewById(android.R.id.content);
        v.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));v.layout(0,0,w,h);
        Bitmap bmp=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        try(FileOutputStream stream=new FileOutputStream(new File(dir,name))){
            Canvas canvas=new Canvas(bmp);canvas.drawColor(HomeUi.PAPER);v.draw(canvas);assertTrue(bmp.compress(Bitmap.CompressFormat.PNG,100,stream));
        }finally{bmp.recycle();}
    }
}
