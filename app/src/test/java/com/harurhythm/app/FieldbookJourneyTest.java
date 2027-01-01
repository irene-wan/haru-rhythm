package com.harurhythm.app;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.view.MotionEvent;
import android.os.Looper;
import android.os.SystemClock;
import android.graphics.Rect;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;
import static org.junit.Assert.*;

/** Low-effort returns to a quiet village and a diary with real, incomplete entries.
 * All data and touches are synthetic. Go through native controls, not private helpers. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class FieldbookJourneyTest {
    private static View desc(View v,String key){
        if(v.getVisibility()!=View.VISIBLE)return null;
        if(key.contentEquals(v.getContentDescription()==null?"":v.getContentDescription()))return v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){
            View candidate=desc(g.getChildAt(i),key);if(candidate!=null)return candidate;
        }}
        return null;
    }
    private static View shown(View root,String label){
        View result=HomeTestActions.text(root,label);assertNotNull(label,result);return result;
    }
    private static void tap(View root,String label){assertTrue(HomeTestActions.target(shown(root,label)).performClick());}
    private static void measure(View v,int wd,int hd){
        float d=v.getResources().getDisplayMetrics().density;
        v.measure(View.MeasureSpec.makeMeasureSpec(Math.round(wd*d),View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(Math.round(hd*d),View.MeasureSpec.EXACTLY));
        v.layout(0,0,v.getMeasuredWidth(),v.getMeasuredHeight());
    }
    @Test @Config(qualifiers="ko-rKR-w320dp-h640dp-xhdpi")
    public void returningCompactPlayerCanFindAPlaceAndSeeItsNameWithoutOpeningSettings(){
        Context c=RuntimeEnvironment.getApplication();RuntimeEnvironment.setFontScale(1.4f);
        c.getSharedPreferences("ui",0).edit().putBoolean("world_hint_seen_v33",true).putBoolean("scene_motion",false).commit();
        ActivityController<MainActivity> ctl=Robolectric.buildActivity(MainActivity.class).setup();
        try{
            View root=ctl.get().findViewById(android.R.id.content);measure(root,320,640);
            String before=Store.getDay(c,Store.today()).toString();
            View play=shown(root,"고양이와 산책");assertTrue(play.isShown());
            assertTrue(play.getHeight()>=48*play.getResources().getDisplayMetrics().density-1);tap(root,"고양이와 산책");
            shown(root,"찻집 문 앞");shown(root,"마음 기록 열기");assertNull(Shadows.shadowOf(ctl.get()).getNextStartedActivity());
            assertEquals(before,Store.getDay(c,Store.today()).toString());
        }finally{ctl.pause().stop().destroy();RuntimeEnvironment.setFontScale(1f);}
    }
    @Test public void aSingleObservationLeavesANonExpiringRealWayToOpenDecorations() throws Exception{
        Context c=RuntimeEnvironment.getApplication();String day=Store.today();
        Store.updateDay(c,day,new JSONObject().put("energy",1));String before=Store.getDay(c,day).toString();
        ActivityController<MainActivity> ctl=Robolectric.buildActivity(MainActivity.class).setup();
        try{
            View root=ctl.get().getWindow().getDecorView();shown(root,"오늘 1개 응답");tap(root,"잎사귀 1장");
            Dialog d=ShadowDialog.getLatestDialog();assertTrue(d.isShowing());shown(d.getWindow().getDecorView(),"꽃밭");
            assertNotNull(HomeTestActions.text(d.getWindow().getDecorView(),"2장 필요"));d.dismiss();
            assertEquals(1,VillageProgress.snapshot(c).available);assertEquals(before,Store.getDay(c,day).toString());
        }finally{ctl.pause().stop().destroy();}
    }
    @Test public void fiveDayJumpAndMeasuredZeroNeverInventOtherFields() throws Exception{
        Context c=RuntimeEnvironment.getApplication();LocalDate day=LocalDate.now().minusDays(5);
        Store.updateDay(c,day.toString(),new JSONObject().put("sunlightMinutes",0).put("note","합성 구절"));
        String before=Store.getDay(c,day.toString()).toString();
        ActivityController<MainActivity> ctl=Robolectric.buildActivity(MainActivity.class).setup();
        try{
            View root=ctl.get().getWindow().getDecorView();tap(root,"하루 기록");
            String target=day.format(DateTimeFormatter.ofPattern("yyyy년 M월 d일 E요일",Locale.KOREAN))+", 기록 있음";
            View leaf=desc(root,target);assertNotNull(target,leaf);assertTrue(leaf.performClick());
            assertTrue(desc(root,target+", 선택됨").isSelected());
            shown(root,"남긴 기록   햇빛 · 메모");shown(root,"아직 없음   마음 · 복약 · 수면 · 산책");
            shown(root,"햇빛 0분");assertEquals(before,Store.getDay(c,day.toString()).toString());
            View editor=desc(root,"산책과 햇빛, 햇빛 0분, 수정");assertNotNull(editor);editor.performClick();
            Intent i=Shadows.shadowOf(ctl.get()).getNextStartedActivity();assertEquals(day.toString(),i.getStringExtra("date"));
        }finally{ctl.pause().stop().destroy();}
    }
    @Test public void medicationStatusDoesNotDependOnHavingEnabledAReminder() throws Exception{
        Context c=RuntimeEnvironment.getApplication();Store.ensureDefaults(c);String day=Store.today();
        Store.updateDay(c,day,new JSONObject().put("mood",2).put("energy",4).put("pleasure",3).put("sleepMinutes",420));
        Store.saveMedication(c,day,"med-morning","아침 식후",9,"taken");
        String before=Store.getDay(c,day).toString();
        ActivityController<MainActivity> ctl=Robolectric.buildActivity(MainActivity.class).setup();
        try{
            View root=ctl.get().getWindow().getDecorView();tap(root,"하루 기록");shown(root,"남긴 기록   마음 · 복약 1건 · 수면");
            shown(root,"아직 없음   복약 1항목 · 산책·햇빛");shown(root,"오전 9시 복용");
            assertNotNull(desc(root,"저녁 식후, 복약 기록 없음, 기록"));
            tap(root,"알림 설정");shown(root,"다음 알림 없음");assertEquals(before,Store.getDay(c,day).toString());
        }finally{ctl.pause().stop().destroy();}
    }

    /** An accessibility node can advertise a label while its real view is only one
     * pixel wide. Check the intersection and dispatch a finger tap through the root. */
    private static void touch(View root,View target){
        Rect r=new Rect();float d=target.getResources().getDisplayMetrics().density;
        assertTrue("Control must actually intersect the viewport",target.isShown()&&target.getGlobalVisibleRect(r));
        assertEquals("Control must not be horizontally clipped",target.getWidth(),r.width(),1);
        assertTrue("Real target must be at least 48×48 dp: "+r,r.width()>=48*d-1&&r.height()>=48*d-1);
        int[] origin=new int[2],at=new int[2];root.getLocationOnScreen(origin);target.getLocationOnScreen(at);
        float x=at[0]-origin[0]+target.getWidth()*.5f,y=at[1]-origin[1]+target.getHeight()*.5f;
        assertTrue(x>=0&&x<root.getWidth()&&y>=0&&y<root.getHeight());long when=SystemClock.uptimeMillis();
        MotionEvent down=MotionEvent.obtain(when,when,MotionEvent.ACTION_DOWN,x,y,0);
        MotionEvent up=MotionEvent.obtain(when,when+24,MotionEvent.ACTION_UP,x,y,0);
        try{assertTrue(root.dispatchTouchEvent(down));assertTrue(root.dispatchTouchEvent(up));}
        finally{down.recycle();up.recycle();}
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(200));
    }
    private void quietReturn(int width,int height,float scale)throws Exception{
        Context c=RuntimeEnvironment.getApplication();RuntimeEnvironment.setFontScale(scale);
        c.getSharedPreferences("ui",0).edit().putBoolean("world_hint_seen_v33",true).putBoolean("scene_motion",false).commit();
        ActivityController<MainActivity> ctl=Robolectric.buildActivity(MainActivity.class).setup();
        try{
            MainActivity a=ctl.get();String now=Store.today();
            View before=a.findViewById(android.R.id.content);measure(before,width,height);tap(before,"마음 기록");
            Intent open=Shadows.shadowOf(a).getNextStartedActivity();assertEquals("MOOD",open.getStringExtra("type"));
            ctl.pause();Store.updateDay(c,now,new JSONObject().put("mood",2).put("energy",4).put("pleasure",3));ctl.resume();
            View home=a.findViewById(android.R.id.content);measure(home,width,height);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(9));measure(home,width,height);
            assertNull(HomeTestActions.text(home,"잎사귀 +1"));
            View guide=shown(home,"마을 수첩"),leaves=shown(home,"잎사귀 1장");
            touch(home,guide);Dialog g=ShadowDialog.getLatestDialog();assertTrue(g.isShowing());shown(g.getWindow().getDecorView(),"풍경 바꾸기");g.dismiss();
            touch(home,leaves);Dialog d=ShadowDialog.getLatestDialog();assertTrue(d.isShowing());shown(d.getWindow().getDecorView(),"꽃밭");d.dismiss();
            touch(home,leaves);Dialog reopened=ShadowDialog.getLatestDialog();assertTrue(reopened.isShowing());reopened.dismiss();
            assertEquals(1,VillageProgress.snapshot(c).available);assertEquals(3,Store.getDay(c,now).getInt("pleasure"));
        }finally{ctl.pause().stop().destroy();RuntimeEnvironment.setFontScale(1f);}
    }
    @Test public void earnedBookmarkReallyAcceptsAFingerAfterReceiptExpires() throws Exception{
        quietReturn(360,780,1f);
    }
    @Test @Config(qualifiers="ko-rKR-w320dp-h640dp-xhdpi")
    public void earnedBookmarkAndGuideBothReallyAcceptAFingerAtLargeType() throws Exception{
        quietReturn(320,640,1.4f);
    }
    @Test @Config(qualifiers="ko-rKR-w320dp-h640dp-xhdpi")
    public void compactJournalDateSpreadIsTapSizedAndTruthfulBeforeAndAfterTheTouch() throws Exception{
        Context c=RuntimeEnvironment.getApplication();RuntimeEnvironment.setFontScale(1.6f);LocalDate past=LocalDate.now().minusDays(4);
        Store.updateDay(c,past.toString(),new JSONObject().put("walkMinutes",0));
        ActivityController<MainActivity> ctl=Robolectric.buildActivity(MainActivity.class).setup();
        try{
            View root=ctl.get().findViewById(android.R.id.content);
            View journal=desc(root,"하루 기록");assertNotNull(journal);journal.performClick();measure(root,320,640);
            String label=past.format(DateTimeFormatter.ofPattern("yyyy년 M월 d일 E요일",Locale.KOREAN))+", 기록 있음";
            View page=desc(root,label);assertNotNull(label,page);touch(root,page);measure(root,320,640);
            assertTrue(desc(root,label+", 선택됨").isSelected());View actual=shown(root,"남긴 기록   산책");
            View missing=shown(root,"아직 없음   마음 · 복약 · 수면 · 햇빛");Rect r=new Rect();
            assertTrue(actual.getGlobalVisibleRect(r));assertEquals(actual.getWidth(),r.width());assertTrue(missing.getGlobalVisibleRect(r));
            assertEquals(missing.getWidth(),r.width());assertEquals(0,Store.getDay(c,past.toString()).getInt("walkMinutes"));
        }finally{ctl.pause().stop().destroy();RuntimeEnvironment.setFontScale(1f);}
    }
}
