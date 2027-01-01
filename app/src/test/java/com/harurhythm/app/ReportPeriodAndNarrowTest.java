package com.harurhythm.app;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.time.*;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowDialog;
import static org.junit.Assert.*;

/** Real period controls, actual 320dp narrow rendering and explicit missing-vs-zero through UI. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=33,qualifiers="ko-rKR-w320dp-h780dp-xhdpi")
public final class ReportPeriodAndNarrowTest {
    @Test public void datesAndMissingAtNarrowWidth()throws Exception{
        Context c=RuntimeEnvironment.getApplication();LocalDate end=LocalDate.of(2025,12,12);
        Store.updateDay(c,end.toString(),new JSONObject().put("mood",2).put("energy",4).put("pleasure",3).put("walkMinutes",0));
        Store.updateDay(c,end.minusDays(16).toString(),new JSONObject().put("sunlightMinutes",15));
        ReportActivity a=Robolectric.buildActivity(ReportActivity.class,new Intent(c,ReportActivity.class).putExtra("endDate",end.toString())).setup().get();
        View root=a.getWindow().getDecorView();assertNotNull(find(root,"전체 7일 중 1일 기록"));
        click(root,"14일");assertNotNull(find(a.getWindow().getDecorView(),"전체 14일 중 1일 기록"));
        click(a.getWindow().getDecorView(),"30일");assertNotNull(find(a.getWindow().getDecorView(),"전체 30일 중 2일 기록"));
        click(a.getWindow().getDecorView(),"직접 선택");
        selectDay(2025,12,11);selectDay(2025,12,12);root=a.getWindow().getDecorView();
        assertNotNull(find(root,"전체 2일 중 1일 기록"));click(root,"활동");assertNotNull(find(root,"0분"));assertNotNull(find(root,"이 기간에는 햇빛 노출 기록이 없어요."));
        capture(a,"report-narrow-custom.png");a.finish();
    }
    private static void selectDay(int year,int month,int day){
        DatePickerDialog d=(DatePickerDialog)ShadowDialog.getLatestDialog();
        d.getDatePicker().updateDate(year,month-1,day);d.getButton(DialogInterface.BUTTON_POSITIVE).performClick();Shadows.shadowOf(Looper.getMainLooper()).idle();
    }
    private static void click(View v,String key){TextView t=find(v,key);assertNotNull(key,t);assertTrue(t.performClick());}
    private static TextView find(View v,String key){
        if(v instanceof TextView&&((TextView)v).getText().toString().startsWith(key))return (TextView)v;
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){TextView t=find(((ViewGroup)v).getChildAt(i),key);if(t!=null)return t;}return null;
    }
    private static void capture(Activity a,String name)throws Exception{
        String out=System.getenv("HARU_CAPTURE_DIR");if(out==null||out.isBlank())return;
        File dir=new File(out);assertTrue(dir.isDirectory()||dir.mkdirs());View root=a.findViewById(android.R.id.content);
        float d=a.getResources().getDisplayMetrics().density;int w=Math.round(320*d),h=Math.round(780*d);
        root.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));root.layout(0,0,w,h);
        Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);try(FileOutputStream f=new FileOutputStream(new File(dir,name))){root.draw(new Canvas(b));assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,f));}finally{b.recycle();}
    }
}
