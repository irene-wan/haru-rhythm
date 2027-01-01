package com.harurhythm.app;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDate;
import org.json.JSONObject;
import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/** Opt-in native Android View raster QA with synthetic data, never screenshots of a private diary. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public final class ReportLeafRenderTest {
    @Test public void renderSyntheticReport()throws Exception{
        File folder=target();Context c=RuntimeEnvironment.getApplication();LocalDate end=LocalDate.of(2026,1,12);
        for(int i=0;i<7;i++){
            if(i==2||i==5)continue;String day=end.minusDays(6-i).toString();
            Store.updateDay(c,day,new JSONObject().put("mood",(i+2)%5+1).put("energy",(i+1)%5+1).put("pleasure",(i+3)%5+1)
                .put("sleepMinutes",300+i*30).put("walkMinutes",i==0?0:15*i).put("sunlightMinutes",20*i));
            Store.saveMedication(c,day,"sample-med","아침 식후",8,"taken");
        }
        Store.appendNote(c,end.toString(),"합성 화면 테스트 메모");
        ReportActivity a=Robolectric.buildActivity(ReportActivity.class,new Intent(c,ReportActivity.class).putExtra("endDate",end.toString())).setup().get();
        capture(a,folder,"report-mood.png");
        TextView sleep=find(a.getWindow().getDecorView(),"수면");assertNotNull(sleep);sleep.performClick();capture(a,folder,"report-sleep.png");
        TextView outdoor=find(a.getWindow().getDecorView(),"활동");assertNotNull(outdoor);outdoor.performClick();capture(a,folder,"report-outdoor.png");
        TextView meds=find(a.getWindow().getDecorView(),"복약");assertNotNull(meds);meds.performClick();capture(a,folder,"report-medication.png");
        a.finish();
    }
    @Test public void renderEmptyAndLargeText()throws Exception{
        File folder=target();Context c=RuntimeEnvironment.getApplication();
        LocalDate end=LocalDate.of(2026,3,28);
        ReportActivity empty=Robolectric.buildActivity(ReportActivity.class,new Intent(c,ReportActivity.class).putExtra("endDate",end.toString())).setup().get();
        capture(empty,folder,"report-empty.png");empty.finish();
        // Font scale is configured before screen creation; labels and data plot adapt.
        android.content.res.Configuration cfg=new android.content.res.Configuration(c.getResources().getConfiguration());
        cfg.fontScale=1.4f;c.getResources().updateConfiguration(cfg,c.getResources().getDisplayMetrics());
        LocalDate day=end.minusDays(1);Store.updateDay(c,day.toString(),new JSONObject().put("mood",2).put("energy",4).put("pleasure",2).put("sleepMinutes",420));
        Store.appendNote(c,day.toString(),"합성 메모");
        ReportActivity large=Robolectric.buildActivity(ReportActivity.class,new Intent(c,ReportActivity.class).putExtra("endDate",end.toString())).setup().get();
        capture(large,folder,"report-large-font.png");large.finish();
    }
    private static File target(){String out=System.getenv("HARU_CAPTURE_DIR");Assume.assumeTrue(out!=null&&!out.isBlank());File f=new File(out);assertTrue(f.isDirectory()||f.mkdirs());return f;}
    private static TextView find(View v,String exact){
        if(v instanceof TextView&&exact.contentEquals(((TextView)v).getText()))return (TextView)v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){TextView got=find(g.getChildAt(i),exact);if(got!=null)return got;}}return null;
    }
    private static void capture(ReportActivity a,File dir,String name)throws Exception{
        View content=a.findViewById(android.R.id.content);float density=a.getResources().getDisplayMetrics().density;
        int w=Math.round(360*density),h=Math.round(780*density);
        content.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));content.layout(0,0,w,h);
        Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        try(FileOutputStream out=new FileOutputStream(new File(dir,name))){Canvas canvas=new Canvas(b);canvas.drawColor(HomeUi.PAPER);content.draw(canvas);assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,out));}
        finally{b.recycle();}
    }
}
