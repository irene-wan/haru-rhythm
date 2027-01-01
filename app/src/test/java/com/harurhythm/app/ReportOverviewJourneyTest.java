package com.harurhythm.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import java.time.LocalDate;
import java.util.function.Predicate;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowActivity;
import static org.junit.Assert.*;

/** Exercise the synthetic report on its real activity controls and enter the actual recording sheet. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class ReportOverviewJourneyTest {
    final Context c=RuntimeEnvironment.getApplication();
    final LocalDate now=LocalDate.parse(Store.today());
    ReportActivity open(LocalDate end){
        return Robolectric.buildActivity(ReportActivity.class,new Intent(c,ReportActivity.class).putExtra("endDate",end.toString())).setup().get();
    }
    View find(View v,Predicate<View> predicate){
        if(predicate.test(v))return v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View f=find(g.getChildAt(i),predicate);if(f!=null)return f;}}
        return null;
    }
    View label(Activity a,String prefix){
        return find(a.getWindow().getDecorView(),v->v.getContentDescription()!=null&&v.getContentDescription().toString().startsWith(prefix));
    }
    void press(Activity a,String name){
        View v=find(a.getWindow().getDecorView(),w->w instanceof Button&&name.contentEquals(((Button)w).getText()));assertNotNull(name,v);assertTrue(v.performClick());
    }
    boolean visibleText(Activity a,String prefix){
        return find(a.getWindow().getDecorView(),v->v instanceof TextView&&((TextView)v).getText().toString().startsWith(prefix))!=null;
    }
    @Test public void eachMeanUsesItsOwnDaysAndExplicitZeroDoesNotBecomeAbsent()throws Exception{
        Store.updateDay(c,now.minusDays(3).toString(),new JSONObject().put("mood",2).put("walkMinutes",0));
        Store.updateDay(c,now.minusDays(1).toString(),new JSONObject().put("mood",4));
        Store.appendNote(c,now.toString(),"공유되지 않는 합성 메모");
        ReportActivity r=open(now);
        assertTrue(visibleText(r,"전체 7일 중 3일 기록"));
        assertNotNull(label(r,"평균 기분 3.0점, 전체 7일 중 2일 기록"));
        assertNotNull(label(r,"평균 산책 0분, 전체 7일 중 1일 기록"));
        press(r,"수면");assertTrue(visibleText(r,"이 기간에는 수면 기록이 없어요."));
    }
    @Test public void actualEmptyRecoveryHasNoSideEffectsOnBackButSavedMoodReturnsToPopulatedPeriod(){
        LocalDate old=now.minusDays(30);ReportActivity r=open(old);
        assertTrue(visibleText(r,"이 기간에는 기록이 없어요"));
        for(int attempt=0;attempt<2;attempt++){
            press(r,"오늘 마음 기록하기");
            ShadowActivity.IntentForResult out=Shadows.shadowOf(r).getNextStartedActivityForResult();
            assertNotNull(out);assertEquals(QuickLogActivity.class.getName(),out.intent.getComponent().getClassName());
            QuickLogActivity q=Robolectric.buildActivity(QuickLogActivity.class,out.intent).setup().get();
            if(attempt==0){
                q.onBackPressed();assertTrue(q.isFinishing());
                r.onActivityResult(out.requestCode,Activity.RESULT_CANCELED,null);
                assertTrue(Store.getDays(c,now.toString(),now.toString()).isEmpty());
                assertTrue(visibleText(r,ReportData.period(old.minusDays(6),old)));
            }else{
                for(String key:new String[]{"기분, 2점,","에너지, 4점,","흥미와 즐거움, 3점,"}){
                    View choice=label(q,key);assertNotNull(key,choice);assertTrue(choice.performClick());
                }
                assertTrue(q.isFinishing());r.onActivityResult(out.requestCode,Activity.RESULT_CANCELED,null);
                assertNotNull(label(r,"평균 기분 2.0점, 전체 7일 중 1일 기록"));
                assertTrue(visibleText(r,ReportData.period(now.minusDays(6),now)));
                assertTrue(Store.getDays(c,old.toString(),old.toString()).isEmpty());
            }
        }
    }
    @Test public void emptyPastPeriodDirectlyOpensActualCurrentRecordWithoutWriting()throws Exception{
        Store.updateDay(c,now.toString(),new JSONObject().put("sleepMinutes",420));
        ReportActivity r=open(now.minusDays(90));press(r,"오늘까지의 기록 보기");
        assertNotNull(label(r,"평균 수면 7시간, 전체 7일 중 1일 기록"));
        assertFalse(Store.getDay(c,now.toString()).has("mood"));
    }
    @Test public void historicalRecoverySkipsEmptyAndInvalidLocalEntriesKeepsMemoOnlyAndZero()throws Exception{
        LocalDate older=now.minusDays(365),recent=older.plusDays(4);
        Store.updateDay(c,older.toString(),new JSONObject().put("walkMinutes",0));
        assertEquals(older.toString(),Store.latestRecordedDate(c,now.toString(),ReportData::hasContent));
        Store.appendNote(c,recent.toString(),"테스트 비공개 메모");
        Store.prefs(c).edit().putString("day:"+recent.plusDays(1),"{}")
          .putString("day:"+recent.plusDays(2),"invalid-json").putString("day:2026-00-00","{}").commit();
        java.util.Map<String,?> before=Store.prefs(c).getAll();
        assertEquals(recent.toString(),Store.latestRecordedDate(c,now.toString(),ReportData::hasContent));
        ReportActivity r=open(now.minusDays(20));
        long until=System.nanoTime()+3000000000L;
        while(!visibleText(r,"최근 기록이 있는 7일 보기")&&System.nanoTime()<until){
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();Thread.sleep(8);
        }
        press(r,"최근 기록이 있는 7일 보기");
        assertTrue(visibleText(r,ReportData.period(recent.minusDays(6),recent)));
        assertTrue(visibleText(r,"전체 7일 중 2일 기록"));
        assertNotNull(label(r,"평균 산책 0분, 전체 7일 중 1일 기록"));
        assertFalse(visibleText(r,"테스트 비공개 메모"));
        assertEquals(before,Store.prefs(c).getAll());
        r.finish();
    }
}
