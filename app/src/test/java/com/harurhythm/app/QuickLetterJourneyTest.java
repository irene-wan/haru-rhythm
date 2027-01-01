package com.harurhythm.app;

import android.app.AlertDialog;
import android.content.*;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import org.json.JSONObject;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;
import static org.junit.Assert.*;

/** Synthetic, non-networked UI journeys. No patient information or permissions are required. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class QuickLetterJourneyTest {
    private final Context context=RuntimeEnvironment.getApplication();
    private final String date=Store.today();
    private ActivityController<QuickLogActivity> open(String type,String day){
        Intent i=new Intent(context,QuickLogActivity.class).putExtra("date",day).putExtra("type",type)
            .putExtra("scheduleId","synthetic").putExtra("label","테스트 일정").putExtra("hour",19);
        return Robolectric.buildActivity(QuickLogActivity.class,i).setup();
    }
    interface Match{boolean yes(View v);}
    private static View find(View v,Match m){
        if(m.yes(v))return v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){
            View f=find(g.getChildAt(i),m);if(f!=null)return f;}}return null;
    }
    private static View view(QuickLogActivity a,Match m){return find(a.getWindow().getDecorView(),m);}
    private static View text(QuickLogActivity a,String s){return view(a,v->v instanceof TextView&&((TextView)v).getText().toString().startsWith(s));}
    private static void tap(QuickLogActivity a,String s){
        View v=view(a,w->w.isClickable()&&w instanceof TextView&&((TextView)w).getText().toString().startsWith(s));assertNotNull(s,v);assertTrue(s,v.performClick());
    }
    private static void desc(QuickLogActivity a,String prefix){
        View v=view(a,w->w.getContentDescription()!=null&&w.getContentDescription().toString().startsWith(prefix));assertNotNull(prefix,v);assertTrue(v.performClick());
    }
    private static void tapScore(QuickLogActivity a,int n){
        View v=view(a,w->w.isClickable()&&w.getContentDescription()!=null&&w.getContentDescription().toString().contains(", "+n+"점, "));
        assertNotNull("choice "+n,v);assertTrue(v.performClick());
    }
    private static void idle(){Shadows.shadowOf(Looper.getMainLooper()).idle();}
    @Test public void threeAnswersOrPassWithoutInventingValues(){
        QuickLogActivity a=open("MOOD",date).get();assertNull(view(a,v->v instanceof EditText));
        tapScore(a,1);tap(a,"건너뛰기");tapScore(a,2);assertTrue(a.isFinishing());
        JSONObject d=Store.getDay(context,date);assertEquals(1,d.optInt("mood"));assertFalse(d.has("energy"));assertEquals(2,d.optInt("pleasure"));
    }
    @Test public void declineEverythingDoesNotCreateAnEmptyDay(){
        QuickLogActivity a=open("MOOD",date).get();
        tap(a,"건너뛰기");tap(a,"건너뛰기");tap(a,"건너뛰기");
        assertTrue(a.isFinishing());assertTrue(Store.getDays(context,date,date).isEmpty());
    }
    @Test public void stepAndChosenAnswersSurviveRecreationAndBack()throws Exception{
        ActivityController<QuickLogActivity> c=open("MOOD",date);QuickLogActivity a=c.get();tapScore(a,2);tapScore(a,5);
        a=c.recreate().get();assertNotNull(text(a,"오늘 흥미와 즐거움은"));tap(a,"이전 질문");tapScore(a,3);tapScore(a,4);
        JSONObject d=Store.getDay(context,date);assertEquals(2,d.getInt("mood"));assertEquals(3,d.getInt("energy"));assertEquals(4,d.getInt("pleasure"));
    }
    @Test public void closeNeverWritesPartialMood(){
        QuickLogActivity a=open("MOOD",date).get();tapScore(a,1);desc(a,"저장하지 않고 기록창 닫기");
        AlertDialog choice=ShadowAlertDialog.getLatestAlertDialog();assertNotNull(choice);
        choice.getButton(DialogInterface.BUTTON_NEUTRAL).performClick();idle();assertTrue(a.isFinishing());
        assertTrue(Store.getDays(context,date,date).isEmpty());
    }
    @Test public void memoIsExplicitAndDoesNotCompleteOtherFields(){
        QuickLogActivity a=open("MOOD",date).get();tapScore(a,2);tap(a,"메모 추가");
        EditText edit=(EditText)view(a,v->v instanceof EditText);assertNotNull(edit);edit.setText("합성 메모");tap(a,"메모 저장");
        assertNotNull(text(a,"지금 기운은"));assertEquals("합성 메모",Store.getDay(context,date).optString("note"));
        assertFalse(Store.getDay(context,date).has("mood"));tapScore(a,3);tapScore(a,2);
        assertEquals("합성 메모",Store.getDay(context,date).optString("note"));
    }
    @Test public void oneOutdoorAnswerAndZeroStaySeparate(){
        QuickLogActivity a=open("WALK",date).get();assertNull(view(a,v->v instanceof EditText));
        desc(a,"산책한 시간, 0분");tap(a,"활동 기록 저장");JSONObject d=Store.getDay(context,date);
        assertEquals(0,d.optInt("walkMinutes",-1));assertFalse(d.has("sunlightMinutes"));
    }
    @Test public void sleepDurationIsNotAssumedToEqualTimeInBed()throws Exception{
        Store.updateDay(context,date,new JSONObject().put("sleepMinutes",360).put("bedHour",22).put("bedMinute",0).put("wakeHour",6).put("wakeMinute",0));
        QuickLogActivity a=open("SLEEP",date).get();desc(a,"취침·기상 시각 펼치기");
        assertNotNull(text(a,"두 시각 사이: 8시간"));tap(a,"수면 기록 저장");assertEquals(360,Store.getDay(context,date).optInt("sleepMinutes"));
        QuickLogActivity b=open("SLEEP",date).get();desc(b,"취침·기상 시각 펼치기");tap(b,"두 시각 차이를 잔 시간으로 사용");tap(b,"수면 기록 저장");
        assertEquals(480,Store.getDay(context,date).optInt("sleepMinutes"));
    }
    @Test public void durationWheelProducesOneExplicitValue(){
        QuickLogActivity a=open("WALK",date).get();desc(a,"산책한 시간, 다른 시간");idle();
        AlertDialog dlg=ShadowAlertDialog.getLatestAlertDialog();assertNotNull(dlg);
        NumberPicker h=(NumberPicker)find(dlg.getWindow().getDecorView(),v->v instanceof NumberPicker&&"시간 선택".contentEquals(v.getContentDescription()));
        NumberPicker m=(NumberPicker)find(dlg.getWindow().getDecorView(),v->v instanceof NumberPicker&&"분 선택".contentEquals(v.getContentDescription()));
        assertNotNull(h);assertNotNull(m);h.setValue(1);m.setValue(17);
        dlg.getButton(DialogInterface.BUTTON_POSITIVE).performClick();idle();tap(a,"활동 기록 저장");
        assertEquals(77,Store.getDay(context,date).optInt("walkMinutes"));assertFalse(Store.getDay(context,date).has("sunlightMinutes"));
    }
    @Test public void historicalDoseCannotUseNowAndConcurrentDoseIsNotOverwritten()throws Exception{
        String past=LocalDate.parse(date).minusDays(1).toString();QuickLogActivity a=open("MEDICATION",past).get();assertNull(text(a,"지금 복용했어요"));
        Store.saveMedication(context,past,"synthetic","테스트 일정",17,"taken");tap(a,"8시");idle();
        assertFalse(a.isFinishing());assertEquals(17,Store.getDay(context,past).getJSONArray("meds").getJSONObject(0).getInt("hour"));
    }
    @Test public void savedNowHasOnlyHourAndNoMinutes()throws Exception{
        int before=LocalTime.now().getHour();QuickLogActivity a=open("MEDICATION",date).get();tap(a,"지금 복용했어요");
        JSONObject m=Store.getDay(context,date).getJSONArray("meds").getJSONObject(0);int h=m.getInt("hour");
        assertTrue(h==before||h==LocalTime.now().getHour());assertEquals("taken",m.getString("status"));assertFalse(m.has("minute"));
    }
    @Test public void confirmedUndoLeavesOtherDoseAndScoresAlone()throws Exception{
        Store.saveMedication(context,date,"synthetic","테스트 일정",19,"taken");
        Store.saveMedication(context,date,"other","다른 일정",8,"taken");
        Store.updateDay(context,date,new JSONObject().put("mood",2));
        QuickLogActivity a=open("MEDICATION",date).get();tap(a,"잘못 남긴 복약 기록 삭제");idle();
        AlertDialog d=ShadowAlertDialog.getLatestAlertDialog();assertNotNull(d);d.getButton(DialogInterface.BUTTON_POSITIVE).performClick();idle();
        JSONObject row=Store.getDay(context,date);assertEquals(2,row.optInt("mood"));assertEquals(1,row.getJSONArray("meds").length());
        assertEquals("other",row.getJSONArray("meds").getJSONObject(0).getString("scheduleId"));
    }
    @Test public void leavingEarlyCanExplicitlySaveOnlyChosenAnswers(){
        QuickLogActivity a=open("MOOD",date).get();tapScore(a,4);desc(a,"저장하지 않고 기록창 닫기");
        AlertDialog choice=ShadowAlertDialog.getLatestAlertDialog();assertNotNull(choice);
        choice.getButton(DialogInterface.BUTTON_POSITIVE).performClick();idle();JSONObject row=Store.getDay(context,date);
        assertEquals(4,row.optInt("mood"));assertFalse(row.has("energy"));assertFalse(row.has("pleasure"));
    }
    @Test public void correctionCanReplaceAndClearNoteWithoutTouchingScores()throws Exception{
        Store.updateDay(context,date,new JSONObject().put("note","첫 합성 메모").put("mood",3));
        QuickLogActivity a=open("NOTE",date).get();tap(a,"기존 메모 수정");
        EditText input=(EditText)view(a,v->v instanceof EditText);assertNotNull(input);assertEquals("첫 합성 메모",input.getText().toString());
        input.setText("수정된 합성 메모");tap(a,"수정 저장");assertEquals("수정된 합성 메모",Store.getDay(context,date).optString("note"));
        QuickLogActivity b=open("NOTE",date).get();tap(b,"기존 메모 수정");tap(b,"이날 메모 삭제");
        AlertDialog confirm=ShadowAlertDialog.getLatestAlertDialog();assertNotNull(confirm);confirm.getButton(DialogInterface.BUTTON_POSITIVE).performClick();idle();
        assertFalse(Store.getDay(context,date).has("note"));assertEquals(3,Store.getDay(context,date).optInt("mood"));
    }
    @Test public void staleEditCannotReplaceANewerMemo()throws Exception{
        Store.appendNote(context,date,"원래 합성 메모");
        QuickLogActivity a=open("NOTE",date).get();tap(a,"기존 메모 수정");
        ((EditText)view(a,v->v instanceof EditText)).setText("예전 상태에서 편집");
        Store.appendNote(context,date,"나중 합성 메모");tap(a,"수정 저장");idle();
        assertFalse(a.isFinishing());assertEquals("원래 합성 메모\n나중 합성 메모",Store.getDay(context,date).optString("note"));
        assertNotNull(ShadowAlertDialog.getLatestAlertDialog());
    }
    @Test public void detachedChoiceCannotAnswerTheNextQuestionOrCompleteAnExtraRecord(){
        QuickLogActivity a=open("MOOD",date).get();
        View old=view(a,w->w.isClickable()&&w.getContentDescription()!=null&&w.getContentDescription().toString().startsWith("기분, 2점, "));
        assertNotNull(old);old.performClick();old.performClick();
        assertNotNull(text(a,"지금 기운은"));assertTrue(Store.getDays(context,date,date).isEmpty());
        tapScore(a,3);tapScore(a,5);old.performClick();
        assertEquals(2,Store.getDay(context,date).optInt("mood"));
        assertEquals(3,Store.getDay(context,date).optInt("energy"));assertEquals(5,Store.getDay(context,date).optInt("pleasure"));
    }
    @Test public void compactPhoneShowsTwelveDistinctClockTargets(){
        QuickLogActivity a=open("MEDICATION",date).get();QuickClock dial=(QuickClock)view(a,v->v instanceof QuickClock);assertNotNull(dial);
        float density=a.getResources().getDisplayMetrics().density;
        int w=Math.round(310*density),h=Math.round(340*density);
        dial.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.AT_MOST));dial.layout(0,0,w,dial.getMeasuredHeight());
        java.util.ArrayList<android.graphics.Rect> boxes=new java.util.ArrayList<>();
        for(int i=0;i<dial.getChildCount();i++){
            View b=dial.getChildAt(i);if(!(b instanceof Button))continue;assertTrue(b.isClickable());
            android.graphics.Rect r=new android.graphics.Rect();b.getHitRect(r);assertTrue(r.width()>=Math.round(48*density));assertTrue(r.height()>=Math.round(48*density));
            for(android.graphics.Rect before:boxes)assertFalse(before.contains(r.centerX(),r.centerY()));boxes.add(r);
        }assertEquals(12,boxes.size());
    }
}
