package com.harurhythm.app;

import static org.junit.Assert.*;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.*;
import android.view.View;
import android.view.ViewGroup;
import java.io.*;
import java.time.*;
import java.util.Collections;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowDialog;

/** Synthetic app view rendering at evening carryover; no real diary data. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class MidnightMedicationRenderTest {
    @Test public void previousEveningPickerAndClockShowActualDateBeforeCommit()throws Exception{
        Context c=RuntimeEnvironment.getApplication();
        Store.saveSchedules(c,Collections.singletonList(new Schedule("night","저녁 식후",Schedule.MEDICATION,19,0,true)));
        LocalDate today=LocalDate.now();
        MainActivity main=Robolectric.buildActivity(MainActivity.class).setup().get();
        main.chooseMedication(today.atTime(0,20).atZone(ZoneId.systemDefault()));
        Dialog chooser=ShadowDialog.getLatestDialog();assertNotNull(chooser);
        ViewGroup content=chooser.findViewById(android.R.id.content);
        capture(content.getChildAt(0),"midnight-home-choice.png");
        View choice=desc(content,"어제 · 저녁 식후");
        assertNotNull(choice);assertTrue(choice.performClick());
        Intent requested=Shadows.shadowOf(main).getNextStartedActivity();
        QuickLogActivity clock=Robolectric.buildActivity(QuickLogActivity.class,requested).setup().get();
        ViewGroup clockContent=clock.findViewById(android.R.id.content);
        capture(clockContent.getChildAt(0),"midnight-quick-clock.png");
        assertNotNull(desc(clockContent,today.getMonthValue()+"월 "+today.getDayOfMonth()+"일 실제 복용일, 선택됨"));
        assertFalse(Store.getDay(c,today.minusDays(1).toString()).has("meds"));
        assertFalse(Store.getDay(c,today.toString()).has("meds"));
        clock.finish();main.finish();
    }
    private static void capture(View v,String name)throws Exception{
        String path=System.getenv("HARU_CAPTURE_DIR");if(path==null||path.isEmpty())return;
        File dir=new File(path);assertTrue(dir.mkdirs()||dir.isDirectory());
        float d=v.getResources().getDisplayMetrics().density;
        int width=Math.round(348*d),limit=Math.round(700*d);
        v.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(limit,View.MeasureSpec.AT_MOST));
        v.layout(0,0,width,v.getMeasuredHeight());assertTrue(v.getHeight()>0);
        Bitmap bm=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);v.draw(new Canvas(bm));
        try(OutputStream os=new FileOutputStream(new File(dir,name))){assertTrue(bm.compress(Bitmap.CompressFormat.PNG,100,os));}
        bm.recycle();
    }
    private static View desc(View v,String starts){
        if(v.isClickable()&&v.getContentDescription()!=null&&v.getContentDescription().toString().startsWith(starts))return v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View r=desc(g.getChildAt(i),starts);if(r!=null)return r;}}
        return null;
    }
}
