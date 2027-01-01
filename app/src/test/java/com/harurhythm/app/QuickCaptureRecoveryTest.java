package com.harurhythm.app;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.ScrollView;
import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.function.Predicate;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowAlertDialog;
import static org.junit.Assert.*;

/** Interaction-level recovery for synthetic quick entries. No fixture relies on patient data. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class QuickCaptureRecoveryTest {
    private final Context c=RuntimeEnvironment.getApplication();
    private final String today=Store.today();
    private ActivityController<QuickLogActivity> sheet(String type,String day){
        Intent i=new Intent(c,QuickLogActivity.class).putExtra("type",type).putExtra("date",day)
            .putExtra("scheduleId","fixture").putExtra("label","합성 아침 일정").putExtra("hour",8);
        return Robolectric.buildActivity(QuickLogActivity.class,i).setup();
    }
    private static View find(View v,Predicate<View> match){
        if(match.test(v))return v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View f=find(g.getChildAt(i),match);if(f!=null)return f;}}
        return null;
    }
    private static View byName(QuickLogActivity a,String s){
        return find(a.getWindow().getDecorView(),v->v.getContentDescription()!=null&&v.getContentDescription().toString().startsWith(s));
    }
    private static void press(QuickLogActivity a,String s){View v=byName(a,s);assertNotNull(s,v);assertTrue(v.performClick());}
    private static void click(QuickLogActivity a,String prefix){
        View b=find(a.getWindow().getDecorView(),v->v instanceof Button&&((Button)v).getText().toString().startsWith(prefix));
        assertNotNull(prefix,b);assertTrue(b.performClick());
    }
    private static void score(QuickLogActivity a,String topic,int n){press(a,topic+", "+n+"점, ");}
    private static void idle(){Shadows.shadowOf(Looper.getMainLooper()).idle();}
    @Test public void judgmentFreeTrailPermitsOneAnswerCorrectionWithoutRedoingUnrelatedQuestion() {
        ActivityController<QuickLogActivity> host=sheet("MOOD",today);QuickLogActivity a=host.get();
        score(a,"기분",2);score(a,"에너지",4);
        assertNotNull(byName(a,"기분 답 다시 보기: 조금 가라앉음"));assertNotNull(byName(a,"에너지 답 다시 보기: 조금 높음"));
        press(a,"기분 답 다시 보기:");a=host.recreate().get();score(a,"기분",3);
        assertNotNull("after a correction, return to the original question",byName(a,"질문 3 / 3."));
        assertTrue(Store.getDays(c,today,today).isEmpty());
        score(a,"흥미와 즐거움",5);JSONObject saved=Store.getDay(c,today);
        assertEquals(3,saved.optInt("mood"));assertEquals(4,saved.optInt("energy"));assertEquals(5,saved.optInt("pleasure"));
    }
    @Test public void skippedQuestionShowsMissingAndPastDateDoesNotAskAboutNow() {
        String day=LocalDate.parse(today).minusDays(3).toString();
        QuickLogActivity a=sheet("MOOD",day).get();
        assertNotNull(byName(a,"질문 1 / 3. 그날 기분은"));
        click(a,"건너뛰기");assertNotNull(byName(a,"기분 답 다시 보기: 건너뜀"));
        score(a,"에너지",4);press(a,"기분 답 다시 보기:");a.onBackPressed();assertNotNull(byName(a,"질문 3 / 3."));
        click(a,"건너뛰기");JSONObject saved=Store.getDay(c,day);
        assertFalse(saved.has("mood"));assertEquals(4,saved.optInt("energy"));assertFalse(saved.has("pleasure"));
    }
    @Test public void independentUndoRevertsOnlyTheUnsavedChip_evenWhenOtherDomainIsAnExplicitZero() {
        QuickLogActivity a=sheet("WALK",today).get();
        press(a,"산책한 시간, 20분");press(a,"햇빛을 쬔 시간, 0분");
        press(a,"산책한 시간 선택 취소, 미기록으로");
        assertTrue(Store.getDays(c,today,today).isEmpty());
        click(a,"활동 기록 저장");JSONObject saved=Store.getDay(c,today);
        assertFalse(saved.has("walkMinutes"));assertEquals(0,saved.optInt("sunlightMinutes",-1));
    }
    @Test public void previouslySavedDurationIsRestoredNotClearedAndCleanCloseDoesNotPrompt()throws Exception {
        Store.updateDay(c,today,new JSONObject().put("sleepMinutes",420).put("mood",1));
        QuickLogActivity a=sheet("SLEEP",today).get();
        press(a,"실제 잔 시간, 8시간");press(a,"실제로 잔 시간 선택 취소, 원래 7시간으로");
        a.onBackPressed();assertTrue(a.isFinishing());assertNull(ShadowAlertDialog.getLatestAlertDialog());
        assertEquals(420,Store.getDay(c,today).optInt("sleepMinutes"));assertEquals(1,Store.getDay(c,today).optInt("mood"));
    }
    @Test public void dirtyCloseKeepsOrDiscardsWithoutAutosaving() {
        QuickLogActivity a=sheet("SLEEP",today).get();press(a,"실제 잔 시간, 6시간");
        a.onBackPressed();idle();AlertDialog d=ShadowAlertDialog.getLatestAlertDialog();assertNotNull(d);
        assertFalse(a.isFinishing());assertTrue(Store.getDays(c,today,today).isEmpty());
        d.getButton(DialogInterface.BUTTON_NEGATIVE).performClick();idle();assertFalse(a.isFinishing());
        a.onBackPressed();idle();d=ShadowAlertDialog.getLatestAlertDialog();d.getButton(DialogInterface.BUTTON_NEUTRAL).performClick();idle();
        assertTrue(a.isFinishing());assertTrue(Store.getDays(c,today,today).isEmpty());
    }
    @Test public void dirtyCloseCanExplicitlySaveAPartialDayOnly() {
        QuickLogActivity a=sheet("WALK",today).get();press(a,"산책한 시간, 10분");
        a.onBackPressed();idle();AlertDialog d=ShadowAlertDialog.getLatestAlertDialog();assertNotNull(d);
        d.getButton(DialogInterface.BUTTON_POSITIVE).performClick();idle();JSONObject saved=Store.getDay(c,today);
        assertTrue(a.isFinishing());assertEquals(10,saved.optInt("walkMinutes"));assertFalse(saved.has("sunlightMinutes"));
    }
    @Test public void explicitCurrentHourInBottomShortcutMatchesTheStoredSingleHour()throws Exception {
        QuickLogActivity a=sheet("MEDICATION",today).get();View now=byName(a,"지금 복용했어요, 현재 ");assertNotNull(now);
        String shown=((TextView)now).getText().toString();
        assertTrue(shown.startsWith("지금 복용했어요"));assertTrue(shown.endsWith("시"));assertTrue(shown.contains("오전")||shown.contains("오후"));
        int before=LocalTime.now().getHour();assertTrue(now.performClick());
        JSONObject row=Store.getDay(c,today).getJSONArray("meds").getJSONObject(0);assertEquals("taken",row.optString("status"));
        int hour=row.getInt("hour");assertTrue(hour==before||hour==LocalTime.now().getHour());assertFalse(row.has("minute"));
        if(hour==before)assertTrue(shown.endsWith((hour<12?"오전 ":"오후 ")+(hour%12==0?12:hour%12)+"시"));
    }
    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(qualifiers="ko-rKR-w320dp-h640dp-xhdpi")
    public void largeTypeEditableTrailKeepsFullAnswerNamesAndTouchTargets()throws Exception {
        RuntimeEnvironment.setFontScale(1.4f);
        try {
            ActivityController<QuickLogActivity> host=sheet("MOOD",today);QuickLogActivity a=host.get();
            score(a,"기분",1);score(a,"에너지",5);
            ScrollView sc=(ScrollView)((ViewGroup)a.findViewById(android.R.id.content)).getChildAt(0);
            float density=sc.getResources().getDisplayMetrics().density;
            int w=Math.round(308*density),h=Math.round(590*density);
            sc.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.AT_MOST));
            sc.layout(0,0,w,sc.getMeasuredHeight());
            for(String label:new String[]{"기분 답 다시 보기: 많이 가라앉음","에너지 답 다시 보기: 아주 높음"}){
                Button tab=(Button)byName(a,label);
                assertNotNull(tab);assertTrue(tab.getHeight()>=48*density-1);assertTrue(tab.getWidth()>=48*density-1);
                android.text.Layout lines=tab.getLayout();assertNotNull(lines);
                assertEquals(tab.getText().length(),lines.getLineEnd(lines.getLineCount()-1));
                assertTrue(lines.getHeight()<=tab.getHeight()-tab.getCompoundPaddingTop()-tab.getCompoundPaddingBottom());
            }
            String path=System.getenv("HARU_CAPTURE_DIR");
            if(path!=null&&!path.isEmpty()){Bitmap b=Bitmap.createBitmap(w,sc.getHeight(),Bitmap.Config.ARGB_8888);
                try(FileOutputStream f=new FileOutputStream(new File(path,"quick-third-question-320dp.png"))){
                    sc.draw(new Canvas(b));assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,f));
                }finally{b.recycle();}}
            assertTrue(Store.getDays(c,today,today).isEmpty());
            host.pause().stop().destroy();
        }finally{RuntimeEnvironment.setFontScale(1f);}
    }
}
