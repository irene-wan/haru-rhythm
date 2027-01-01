package com.harurhythm.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.time.LocalDate;
import java.util.List;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;
import static org.junit.Assert.*;

/** Minimal 3.2.1 compatibility refinements; all inputs are synthetic. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class ClassicInsightTest {
    private final Context ctx=RuntimeEnvironment.getApplication();
    private final String today=Store.today();

    interface Match { boolean matches(View v); }
    private static View find(View root, Match m) {
        if(m.matches(root))return root;
        if(root instanceof ViewGroup){
            ViewGroup p=(ViewGroup)root;
            for(int i=0;i<p.getChildCount();i++){View w=find(p.getChildAt(i),m);if(w!=null)return w;}
        }
        return null;
    }
    private static View text(Activity a,String s){return find(a.getWindow().getDecorView(),v->v instanceof TextView&&((TextView)v).getText().toString().startsWith(s));}
    private static void tap(Activity a,String s){View v=find(a.getWindow().getDecorView(),x->x.isClickable()&&x instanceof TextView&&((TextView)x).getText().toString().startsWith(s));assertNotNull(s,v);assertTrue(v.performClick());}
    private static void desc(Activity a,String s){View v=find(a.getWindow().getDecorView(),x->x.isClickable()&&x.getContentDescription()!=null&&x.getContentDescription().toString().startsWith(s));assertNotNull(s,v);assertTrue(v.performClick());}
    private static void score(Activity a,int n){View v=find(a.getWindow().getDecorView(),x->x.isClickable()&&x.getContentDescription()!=null&&x.getContentDescription().toString().contains(", "+n+"점, "));assertNotNull(v);assertTrue(v.performClick());}
    private QuickLogActivity open(String type){return Robolectric.buildActivity(QuickLogActivity.class,new Intent(ctx,QuickLogActivity.class).putExtra("date",today).putExtra("type",type).putExtra("scheduleId","synthetic").putExtra("label","합성 일정").putExtra("hour",8)).setup().get();}

    @Test public void freshRemindersOffAndSavedPreferencesUnchanged(){
        List<Schedule> list=Store.getSchedules(ctx);
        for(Schedule item:list)assertFalse(item.enabled);
        Schedule first=list.get(0);first.enabled=true;first.hour=13;first.minute=7;
        Store.saveSchedules(ctx,list);Store.ensureDefaults(ctx);
        Schedule saved=Store.getSchedules(ctx).get(0);
        assertTrue(saved.enabled);assertEquals(13,saved.hour);assertEquals(7,saved.minute);
    }
    @Test public void reviseFirstAnswerAndReturnToThirdWithoutRepeatingSecond()throws Exception{
        QuickLogActivity a=open("MOOD");
        score(a,2);score(a,4);
        assertNotNull(text(a,"오늘 흥미와 즐거움은"));
        tap(a,"이전 질문");tap(a,"이전 질문");score(a,3);
        assertNotNull(text(a,"오늘 흥미와 즐거움은"));
        assertTrue(Store.getDays(ctx,today,today).isEmpty());
        score(a,5);
        JSONObject d=Store.getDay(ctx,today);
        assertEquals(3,d.getInt("mood"));assertEquals(4,d.getInt("energy"));assertEquals(5,d.getInt("pleasure"));
    }
    @Test public void undoDraftKeepsMissingDistinctFromZero()throws Exception{
        QuickLogActivity a=open("WALK");desc(a,"산책한 시간, 20분");tap(a,"산책 선택 취소");
        desc(a,"햇빛을 쬔 시간, 0분");tap(a,"활동 기록 저장");
        JSONObject d=Store.getDay(ctx,today);
        assertFalse(d.has("walkMinutes"));assertEquals(0,d.getInt("sunlightMinutes"));
    }
    @Test public void discardChangedSleepDoesNotSave(){
        QuickLogActivity a=open("SLEEP");desc(a,"실제 잔 시간, 7시간");desc(a,"저장하지 않고 기록창 닫기");
        AlertDialog d=ShadowAlertDialog.getLatestAlertDialog();assertNotNull(d);
        assertTrue(d.getButton(DialogInterface.BUTTON_NEUTRAL).performClick());
        assertTrue(Store.getDays(ctx,today,today).isEmpty());
    }
    @Test public void reportSummaryUsesObservedDaysOnly()throws Exception{
        LocalDate d=LocalDate.of(2025,12,2);
        Store.updateDay(ctx,d.minusDays(2).toString(),new JSONObject().put("mood",2).put("sleepMinutes",420));
        Store.appendNote(ctx,d.toString(),"합성 메모");
        ReportActivity a=Robolectric.buildActivity(ReportActivity.class,new Intent(ctx,ReportActivity.class).putExtra("endDate",d.toString())).setup().get();
        assertNotNull(text(a,"평균 기분 2.0점 (1일)\n평균 수면 7시간 (1일)"));
        assertNotNull(text(a,"전체 7일 중 2일 기록"));
    }
    @Test public void malformedDateKeyDoesNotDestroyValidDiary()throws Exception{
        ctx.getSharedPreferences("haru_diary_v1",Context.MODE_PRIVATE).edit().putString("day:2025-02-30","{}").commit();
        Store.updateDay(ctx,"2025-02-28",new JSONObject().put("walkMinutes",0));
        assertEquals(1,Store.getDays(ctx,"2025-02-01","2025-03-01").size());
        assertEquals(0,Store.getDay(ctx,"2025-02-28").getInt("walkMinutes"));
        assertTrue(ctx.getSharedPreferences("haru_diary_v1",Context.MODE_PRIVATE).contains("day:2025-02-30"));
    }
}
