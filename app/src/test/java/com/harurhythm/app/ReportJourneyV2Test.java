package com.harurhythm.app;

import static org.junit.Assert.*;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import java.time.LocalDate;
import java.util.*;
import org.json.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=33, qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public final class ReportJourneyV2Test {
    private TextView text(View v,String expected){
        if(v instanceof TextView&&((TextView)v).getText().toString().startsWith(expected))return (TextView)v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){TextView f=text(g.getChildAt(i),expected);if(f!=null)return f;}}
        return null;
    }
    private TextView must(ReportActivity a,String s){TextView r=text(a.getWindow().getDecorView(),s);assertNotNull(s,r);return r;}
    private ReportActivity open(Context c,LocalDate d){return Robolectric.buildActivity(ReportActivity.class,new Intent(c,ReportActivity.class).putExtra("endDate",d.toString())).setup().get();}
    @Test public void navigationRetentionAndMissingDifferentFromZero()throws Exception{
        Context c=RuntimeEnvironment.getApplication();LocalDate d=LocalDate.of(2025,12,2);
        Store.updateDay(c,d.minusDays(4).toString(),new JSONObject().put("mood",2).put("sleepMinutes",420).put("walkMinutes",0));
        Store.saveMedication(c,d.toString(),"morning","아침 식후",7,"taken");
        Store.saveMedication(c,d.toString(),"evening","저녁 식후",-1,"skipped");
        ReportActivity a=open(c,d);
        must(a,"전체 7일 중 2일 기록");must(a,"복약").performClick();must(a,"7일 중 1일에 복약 기록");must(a,"복약 기록 없는 날 6일");
        must(a,"수면").performClick();must(a,"7시간");must(a,"활동").performClick();must(a,"0분");must(a,"이 기간에는 햇빛 노출 기록이 없어요.");
        must(a,"원기록 펼치기").performClick();must(a,"2025년 12월 2일");must(a,"복약  아침 식후 · 복용 7시");
        must(a,"14일").performClick();must(a,"전체 14일 중 2일 기록");assertNull(text(a.getWindow().getDecorView(),"2025년 12월 2일"));
    }
    @Test public void consentControlsNoteOnlyPeriods()throws Exception{
        Context c=RuntimeEnvironment.getApplication();LocalDate d=LocalDate.of(2025,10,11);
        Store.appendNote(c,d.toString(),"합성테스트 비공개 메모");
        ReportActivity a=open(c,d);must(a,"진료용 PDF 미리보기").performClick();
        android.app.Dialog preview=org.robolectric.shadows.ShadowDialog.getLatestDialog();
        View modal=preview.getWindow().getDecorView();
        assertFalse(text(modal,"이 PDF 공유하기").isEnabled());assertNotNull(text(modal,"메모만 있는 기간"));
        CheckBox cb=(CheckBox)text(modal,"개인 메모도 PDF에 포함");assertFalse(cb.isChecked());
        preview.dismiss();must(a,"14일").performClick();must(a,"진료용 PDF 미리보기").performClick();
        android.app.Dialog next=org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertFalse(((CheckBox)text(next.getWindow().getDecorView(),"개인 메모도 PDF에 포함")).isChecked());
        assertFalse(text(next.getWindow().getDecorView(),"이 PDF 공유하기").isEnabled());next.dismiss();
        ReportData raw=ReportData.load(c,d.minusDays(6),d);
        assertEquals(0,raw.forExport(false).rows.size());assertEquals(1,raw.forExport(true).rows.size());
    }
    @Test public void snapshotRedactsTextAndNoteOnlyDatesWithoutEditingDiary()throws Exception{
        LocalDate a=LocalDate.of(2025,9,7),b=a.plusDays(2);
        JSONObject noteOnly=new JSONObject().put("date",a.toString()).put("note","비공개");
        JSONObject mixed=new JSONObject().put("date",b.toString()).put("note","다른 비공개").put("walkMinutes",0);
        JSONObject invalid=new JSONObject().put("date",a.plusDays(1).toString()).put("sunlightMinutes",1700).put("energy",2.7);
        ReportData rd=new ReportData(a,b,Arrays.asList(noteOnly,mixed,invalid));
        assertEquals(2,rd.rows.size());assertEquals(2,rd.noteDays);assertEquals(1,rd.measuredDays);assertEquals(0,rd.medicationDays);
        ReportData shared=rd.forExport(false);assertEquals(1,shared.rows.size());assertEquals(0,shared.noteDays);
        assertFalse(shared.rows.firstEntry().getValue().has("note"));assertEquals("0분",shared.mean("walkMinutes","분"));
        assertTrue(mixed.has("note"));assertEquals("비공개",noteOnly.getString("note"));assertEquals(2,rd.forExport(true).noteDays);
    }
}
