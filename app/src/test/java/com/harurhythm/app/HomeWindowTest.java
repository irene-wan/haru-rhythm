package com.harurhythm.app;

import android.app.Activity;
import android.app.Dialog;
import org.robolectric.shadows.ShadowDialog;
import android.app.AlertDialog;
import android.widget.EditText;
import org.robolectric.shadows.ShadowAlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.time.LocalDate;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/** Synthetic entries only. Test the same launcher entry point used from the phone's home screen. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public final class HomeWindowTest {
    private static View match(View root,String value,boolean desc){
        if(desc&&value.contentEquals(root.getContentDescription()==null?"":root.getContentDescription()))return root;
        if(!desc&&root instanceof TextView&&value.contentEquals(((TextView)root).getText()))return root;
        if(root instanceof ViewGroup){ViewGroup group=(ViewGroup)root;for(int i=0;i<group.getChildCount();i++){
            View found=match(group.getChildAt(i),value,desc);if(found!=null)return found;}}
        return null;
    }
    private static View find(Activity a,String v,boolean desc){
        View out=match(a.getWindow().getDecorView(),v,desc);assertNotNull("Missing UI: "+v,out);return out;
    }
    @Test public void recordFinderJumpsToActualPastZeroWithoutWritingOrExposingNoteText() throws Exception {
        Context c=RuntimeEnvironment.getApplication();LocalDate previous=LocalDate.now().minusDays(17);
        Store.updateDay(c,previous.toString(),new JSONObject().put("walkMinutes",0).put("note","합성 비공개 메모"));
        String before=Store.getDay(c,previous.toString()).toString();
        MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get();
        find(a,"하루 기록",false).performClick();find(a,"기록 찾기",false).performClick();
        Dialog d=ShadowDialog.getLatestDialog();assertNotNull(d);assertTrue(d.isShowing());
        assertNull(match(d.getWindow().getDecorView(),"합성 비공개 메모",false));
        String name=previous.format(java.time.format.DateTimeFormatter.ofPattern("M월 d일 E요일",java.util.Locale.KOREAN));
        assertTrue(HomeTestActions.target(match(d.getWindow().getDecorView(),name,false)).performClick());
        find(a,previous.toString()+" 날짜 선택",true);find(a,"산책 0분",false);
        assertEquals(before,Store.getDay(c,previous.toString()).toString());
    }
    @Test public void scheduledPreferenceIsDistinctFromSystemNotificationPermission(){
        Context c=RuntimeEnvironment.getApplication();
        org.robolectric.Shadows.shadowOf((android.app.Application)c).denyPermissions(android.Manifest.permission.POST_NOTIFICATIONS);
        // Explicit synthetic preference, independent of the app's initial default change.
        java.util.List<Schedule> fixtures=Store.getSchedules(c);
        for(Schedule item:fixtures)item.enabled=false;
        Store.saveSchedules(c,fixtures);
        MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get();find(a,"알림 설정",false).performClick();
        assertNull(match(a.getWindow().getDecorView(),"휴대폰 알림 허용",false));
        android.widget.CompoundButton pref=(android.widget.CompoundButton)find(a,"오늘의 기분 알림 사용",true);
        assertFalse(pref.isChecked());pref.performClick();assertTrue(pref.isChecked());
        assertNotNull(find(a,"휴대폰 알림 허용",false));
        find(a,"12:00  휴대폰 허용 대기",false);find(a,"08:00  꺼짐",false);
        boolean enabled=false;for(Schedule s:Store.getSchedules(c))if("mood-noon".equals(s.id))enabled=s.enabled;
        assertTrue(enabled);
    }
    @Test public void homeDistinguishesAPartiallyAnsweredDayFromACompleteCheckIn() throws Exception{
        Context c=RuntimeEnvironment.getApplication();String day=Store.today();
        Store.updateDay(c,day,new JSONObject().put("energy",2));
        org.robolectric.android.controller.ActivityController<MainActivity> ctl=Robolectric.buildActivity(MainActivity.class).setup();
        try {find(ctl.get(),"오늘 1개 응답",false);assertFalse(Store.getDay(c,day).has("mood"));
            ctl.pause();Store.updateDay(c,day,new JSONObject().put("mood",4).put("pleasure",1));ctl.resume();
            find(ctl.get(),"오늘 기록함",false);assertEquals(2,Store.getDay(c,day).getInt("energy"));
        }finally{ctl.pause().stop().destroy();}
    }
    @Test public void largeCourtyardPaperHasPlayableDestinationButNoFabricatedRecord(){
        Context c=RuntimeEnvironment.getApplication();
        c.getSharedPreferences("ui",0).edit().putBoolean("world_hint_seen_v33",true).putBoolean("scene_motion",false).commit();
        VillageTheme.A.choose(c);MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get();
        View home=a.findViewById(android.R.id.content);int w=720,h=1560;
        home.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));home.layout(0,0,w,h);
        String before=Store.getDay(c,Store.today()).toString();View walk=find(a,"고양이와 산책",false);assertTrue(walk.isShown());
        assertTrue(walk.performClick());assertFalse(walk.isShown());assertNull(Shadows.shadowOf(a).getNextStartedActivity());
        assertEquals(before,Store.getDay(c,Store.today()).toString());
    }
    @Test public void greetHasNoDiarySideEffectAndHistoryEditorCarriesCorrectDay(){
        Context c=RuntimeEnvironment.getApplication();
        MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get();
        String today=Store.today(), yesterday=LocalDate.parse(today).minusDays(1).toString();
        String empty=Store.getDay(c,today).toString();
        find(a,"마을 수첩",false);
        assertNull(match(a.getWindow().getDecorView(),"다음 날짜",true));
        assertTrue(find(a,"하루 기록",false).performClick());assertEquals(empty,Store.getDay(c,today).toString());
        assertFalse(find(a,"다음 날짜",true).isEnabled());assertTrue(find(a,"이전 날짜",true).performClick());
        find(a,"오늘 날짜로 돌아가기",true);
        assertTrue(find(a,"마음, 기분, 에너지, 흥미, 기록",true).performClick());
        Intent edit=Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull(edit);assertEquals(yesterday,edit.getStringExtra("date"));assertEquals(Schedule.MOOD,edit.getStringExtra("type"));
        assertEquals(empty,Store.getDay(c,today).toString());
        assertTrue(find(a,"오늘 날짜로 돌아가기",true).performClick());assertFalse(find(a,"다음 날짜",true).isEnabled());
    }
    @Test public void existingSleepNoteSchedulesSurviveViewingAndSwitchingTabs() throws Exception {
        Context c=RuntimeEnvironment.getApplication();
        Store.ensureDefaults(c);String d=Store.today();Store.updateDay(c,d,new JSONObject().put("sleepMinutes",330).put("wakeHour",7).put("mood",2).put("note","테스트 메모"));
        String saved=Store.getDay(c,d).toString();int n=Store.getSchedules(c).size();
        MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get();
        assertTrue(find(a,"하루 기록",false).performClick());
        find(a,"5시간 30분   취침 미기록   기상 오전 7시",false);find(a,"기분 2/5   에너지 미기록   흥미 미기록",false);find(a,"테스트 메모",false);assertTrue(find(a,"알림 설정",false).performClick());
        find(a,"알림을 받을 시간",false);assertTrue(find(a,"하루 기록",false).performClick());
        assertEquals(saved,Store.getDay(c,d).toString());assertEquals(n,Store.getSchedules(c).size());
    }
    @Test public void villageMedicationChooserDoesNotRecordUntilUserChoosesTime(){
        Context c=RuntimeEnvironment.getApplication();
        MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get();
        String before=Store.getDay(c,Store.today()).toString();
        assertTrue(HomeTestActions.target(find(a,"복약 기록",false)).performClick());
        Dialog selection=ShadowDialog.getLatestDialog();assertNotNull(selection);assertTrue(selection.isShowing());
        View choice=match(selection.getWindow().getDecorView(),"저녁 식후",false);assertNotNull(choice);
        assertTrue(((View)choice.getParent().getParent()).performClick());assertFalse(selection.isShowing());
        Intent sheet=Shadows.shadowOf(a).getNextStartedActivity();assertEquals("MEDICATION",sheet.getStringExtra("type"));
        assertEquals("med-evening",sheet.getStringExtra("scheduleId"));assertEquals(Store.today(),sheet.getStringExtra("date"));
        assertEquals(before,Store.getDay(c,Store.today()).toString());
    }
    @Test public void purchasePlacesDecorationAndDoesNotLowerTheVillageStage() throws Exception {
        Context c=RuntimeEnvironment.getApplication();String date=Store.today();
        Store.updateDay(c,date,new JSONObject().put("mood",1).put("sleepMinutes",480));
        MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get();String day=Store.getDay(c,date).toString();
        Dialog guide=HomeTestActions.guide(a.getWindow().getDecorView());assertNotNull(HomeTestActions.text(guide.getWindow().getDecorView(),"2장"));assertTrue(HomeTestActions.row(guide,"마을 꾸미기").performClick());
        Dialog shop=ShadowDialog.getLatestDialog();assertTrue(shop.isShowing());
        View flower=match(shop.getWindow().getDecorView(),"꽃밭",false);assertNotNull(flower);
        assertTrue(((View)flower.getParent().getParent()).performClick());assertFalse(shop.isShowing());
        assertTrue(VillageProgress.snapshot(c).hasDecoration("flowerbed"));assertEquals(2,VillageProgress.snapshot(c).stage);
        Dialog after=HomeTestActions.guide(a.getWindow().getDecorView());assertNotNull(HomeTestActions.text(after.getWindow().getDecorView(),"0장"));after.dismiss();assertEquals(day,Store.getDay(c,date).toString());
    }
    @Test public void processResumeRefreshesVillageReceiptOnceWithoutDuplicatingEdits() throws Exception {
        Context c=RuntimeEnvironment.getApplication();
        org.robolectric.android.controller.ActivityController<MainActivity> chain=Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity a=chain.get();String d=Store.today();chain.pause();
        Store.updateDay(c,d,new JSONObject().put("mood",1).put("energy",3).put("pleasure",3));
        chain.resume();find(a,"잎사귀 +1",false);
        chain.pause();Store.updateDay(c,d,new JSONObject().put("mood",5));chain.resume();
        assertNull(match(a.getWindow().getDecorView(),"잎사귀 +1",false));
        assertTrue(find(a,"하루 기록",false).performClick());assertTrue(find(a,"이전 날짜",true).performClick());
        assertTrue(find(a,"내 마을",false).performClick());assertTrue(HomeTestActions.target(find(a,"마음 기록",false)).performClick());
        assertEquals(d,Shadows.shadowOf(a).getNextStartedActivity().getStringExtra("date"));
    }
    @Test public void mealPresetAddsWithoutKeyboardAndRejectsDuplicateSample(){
        Context c=RuntimeEnvironment.getApplication();MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get();
        int original=Store.getSchedules(c).size();assertTrue(find(a,"알림 설정",false).performClick());
        assertTrue(find(a,"복약 알림 추가",false).performClick());Shadows.shadowOf(Looper.getMainLooper()).idle();AlertDialog dialog=ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull(dialog);View decor=dialog.getWindow().getDecorView();
        View evening=match(decor,"저녁 식후",false);assertNotNull(evening);assertTrue(evening.performClick());
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();Shadows.shadowOf(Looper.getMainLooper()).idle();assertTrue(dialog.isShowing());
        EditText name=(EditText)match(decor,"복약 알림 이름",true);assertNotNull("Name field",name);assertNotNull("Duplicate schedule must show field error",name.getError());
        assertEquals(original,Store.getSchedules(c).size());
        View lunch=match(decor,"점심 식후",false);assertNotNull(lunch);assertTrue(lunch.performClick());
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        assertEquals(original+1,Store.getSchedules(c).size());
        Schedule saved=Store.getSchedules(c).get(original);
        assertEquals("점심 식후",saved.label);assertEquals(12,saved.hour);assertEquals(30,saved.minute);assertTrue(saved.enabled);
    }
    @Test @Config(qualifiers="ko-rKR-w320dp-h640dp-xhdpi")
    public void largeTextKeepsOneHandControlsWithinNarrowViewport(){
        RuntimeEnvironment.setFontScale(1.6f);
        try{
            MainActivity a=Robolectric.buildActivity(MainActivity.class).setup().get();
            final float density=a.getResources().getDisplayMetrics().density;
            int width=Math.round(320*density),height=Math.round(640*density);
            ViewGroup content=a.findViewById(android.R.id.content);
            content.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
            content.layout(0,0,width,height);
            for(String label:new String[]{"복약 기록","마음 기록","알림 설정","진료 보고서","하루 기록","내 마을"}){
                View v=match(content,label,false);
                if(v==null)v=match(content,label,true);
                if(v==null)v=match(content,label+", 현재 화면",true);
                assertNotNull("Accessible large-font control: "+label,v);v=HomeTestActions.target(v);int[] pos=new int[2],base=new int[2];v.getLocationInWindow(pos);content.getLocationInWindow(base);
                assertTrue(label+" touch height",v.getHeight()>=Math.round(48*density)-1);
                int x=pos[0]-base[0];assertTrue(label+" horizontal overflow",x>=0&&x+v.getWidth()<=width+1);
            }
        }finally{RuntimeEnvironment.setFontScale(1f);}
    }
}
