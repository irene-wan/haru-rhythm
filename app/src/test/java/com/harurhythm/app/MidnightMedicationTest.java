package com.harurhythm.app;

import static org.junit.Assert.*;
import android.Manifest;
import android.app.*;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import java.time.*;
import java.util.Arrays;
import java.util.Collections;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class MidnightMedicationTest {
    Application c;
    Schedule evening;
    ZoneId zone;
    ZonedDateTime jan1,jan2;
    @Before public void prepare() {
        c=RuntimeEnvironment.getApplication();
        Shadows.shadowOf(c).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
        Shadows.shadowOf(c.getSystemService(KeyguardManager.class)).setIsDeviceLocked(false);
        evening=new Schedule("night","저녁 식후",Schedule.MEDICATION,19,0,true);
        Store.saveSchedules(c,Collections.singletonList(evening));
        zone=ZoneId.systemDefault();
        jan1=LocalDate.of(2027,1,1).atTime(19,0).atZone(zone);
        jan2=jan1.toLocalDate().plusDays(1).atTime(0,20).atZone(zone);
    }
    private Notification post(Schedule s,String date,ZonedDateTime time){
        assertTrue(AlarmReceiver.show(c,s,date,time));
        Notification n=Shadows.shadowOf(c.getSystemService(NotificationManager.class)).getNotification(s.id+"@"+date,1);
        assertNotNull(n);return n;
    }
    private Intent stamp(Notification n){return Shadows.shadowOf(n.actions[0].actionIntent).getSavedIntent();}
    @Test public void actualMidnightStampPreservesScheduledDayAndActualDate()throws Exception{
        Notification n=post(evening,"2027-01-01",jan1);
        assertEquals(Duration.ofHours(11).toMillis(),n.getTimeoutAfter());
        assertTrue(n.extras.getCharSequence(Notification.EXTRA_TITLE).toString().contains("1월 1일"));
        Intent action=stamp(n);
        assertTrue(AlarmReceiver.validReminder(c,action,jan2));
        assertFalse(AlarmReceiver.validReminder(c,action,jan2.withHour(6).withMinute(0)));
        assertFalse(AlarmReceiver.validReminder(c,new Intent(action).putExtra("date","2027-01-02"),jan2));
        assertFalse(Store.getDay(c,"2027-01-01").has("meds"));
        MedicationActionReceiver.record(c,action,jan2);
        JSONObject row=Store.getDay(c,"2027-01-01");
        JSONObject med=row.getJSONArray("meds").getJSONObject(0);
        assertEquals("2027-01-02",med.getString("takenDate"));
        assertEquals(0,med.getInt("hour"));assertFalse(med.has("minute"));
        assertFalse(Store.getDay(c,"2027-01-02").has("meds"));
        assertTrue(ReportData.medLine(row).contains("1월 2일 0시"));
        MedicationActionReceiver.record(c,action,jan2.plusHours(2));
        assertEquals(0,Store.getDay(c,"2027-01-01").getJSONArray("meds").getJSONObject(0).getInt("hour"));
    }
    @Test public void previousAndCurrentDateTokensCannotBeConfusedAndScheduleEditInvalidates(){
        Notification old=post(evening,"2027-01-01",jan1);
        Notification today=post(evening,"2027-01-02",jan2);
        Intent previous=stamp(old),current=stamp(today);
        assertTrue(AlarmReceiver.validReminder(c,previous,jan2));
        assertTrue(AlarmReceiver.validReminder(c,current,jan2));
        assertFalse(AlarmReceiver.validReminder(c,new Intent(current).putExtra("date","2027-01-01"),jan2));
        assertFalse(AlarmReceiver.validReminder(c,new Intent(previous).putExtra("date","2027-01-02"),jan2));
        Store.saveSchedules(c,Collections.singletonList(new Schedule("night","저녁 식후",Schedule.MEDICATION,20,0,true)));
        MedicationActionReceiver.record(c,previous,jan2);
        assertFalse(Store.getDay(c,"2027-01-01").has("meds"));
    }
    @Test public void latePostingPriorEveningAllowedButMorningAndNonMedicationStayCalendarBound(){
        Notification n=post(evening,"2027-01-01",jan2);
        assertEquals(Duration.ofHours(5).plusMinutes(40).toMillis(),n.getTimeoutAfter());
        assertFalse(AlarmReceiver.show(c,evening,"2027-01-01",jan2.withHour(6)));
        Schedule morning=new Schedule("am","아침",Schedule.MEDICATION,8,0,true);
        Schedule mood=new Schedule("m","마음",Schedule.MOOD,19,0,true);
        assertFalse(AlarmReceiver.show(c,morning,"2027-01-01",jan2));
        assertFalse(AlarmReceiver.show(c,mood,"2027-01-01",jan2));
    }
    @Test public void homePreviousEveningChoiceOpensActualTodayWithoutWriting()throws Exception{
        LocalDate realToday=LocalDate.now();
        String yesterday=realToday.minusDays(1).toString();
        MainActivity main=Robolectric.buildActivity(MainActivity.class).setup().get();
        main.chooseMedication(realToday.atTime(0,20).atZone(zone));
        Dialog chooser=ShadowDialog.getLatestDialog();
        assertNotNull(chooser);assertTrue(chooser.isShowing());
        View row=desc(chooser.getWindow().getDecorView(),"어제 · 저녁 식후");
        assertNotNull(row);assertTrue(row.performClick());
        Intent request=Shadows.shadowOf(main).getNextStartedActivity();
        assertEquals(yesterday,request.getStringExtra("date"));
        assertTrue(request.getBooleanExtra("preferNextDay",false));
        QuickLogActivity sheet=Robolectric.buildActivity(QuickLogActivity.class,request).setup().get();
        assertFalse(Store.getDay(c,yesterday).has("meds"));
        UserJourneyTest.tap(sheet,"12시");
        JSONObject m=Store.getDay(c,yesterday).getJSONArray("meds").getJSONObject(0);
        assertEquals(realToday.toString(),m.getString("takenDate"));assertEquals(0,m.getInt("hour"));
        assertFalse(Store.getDay(c,realToday.toString()).has("meds"));
    }
    @Test public void historicalDateCanExplicitlyPickNextActualDateAndLegacyRecordsStillRead()throws Exception{
        String target=LocalDate.now().minusDays(4).toString();
        LocalDate following=LocalDate.parse(target).plusDays(1);
        Store.saveMedication(c,target,"legacy","기존 복약",19,"taken");
        JSONObject legacy=Store.getDay(c,target);
        assertTrue(ReportData.medLine(legacy).contains("복용 19시"));
        Intent intent=new Intent(c,QuickLogActivity.class).putExtra("type","MEDICATION").putExtra("date",target)
            .putExtra("scheduleId","night").putExtra("label","저녁 식후").putExtra("hour",19);
        QuickLogActivity sheet=Robolectric.buildActivity(QuickLogActivity.class,intent).setup().get();
        String label=following.getMonthValue()+"월 "+following.getDayOfMonth()+"일 실제 복용일";
        View next=desc(sheet.getWindow().getDecorView(),label);assertNotNull(next);assertTrue(next.performClick());
        UserJourneyTest.tap(sheet,"1시");
        JSONObject row=Store.getDay(c,target);
        assertTrue(ReportData.medLine(row).contains(following.getMonthValue()+"월 "+following.getDayOfMonth()+"일 1시"));
        assertEquals(2,row.getJSONArray("meds").length());
    }
    @Test public void interveningActualDateEditDoesNotOverwriteOrKeepStaleSelectedDate()throws Exception{
        String target=LocalDate.now().minusDays(3).toString(),following=LocalDate.parse(target).plusDays(1).toString();
        Store.saveMedication(c,target,"night","저녁 식후",19,"taken",target);
        Intent i=new Intent(c,QuickLogActivity.class).putExtra("type","MEDICATION").putExtra("date",target)
            .putExtra("scheduleId","night").putExtra("label","저녁 식후").putExtra("hour",19);
        QuickLogActivity sheet=Robolectric.buildActivity(QuickLogActivity.class,i).setup().get();
        Store.saveMedication(c,target,"night","저녁 식후",0,"taken",following);
        UserJourneyTest.tap(sheet,"8시");
        JSONObject med=Store.getDay(c,target).getJSONArray("meds").getJSONObject(0);
        assertEquals(following,med.getString("takenDate"));assertEquals(0,med.getInt("hour"));
        assertEquals(following,org.robolectric.util.ReflectionHelpers.getField(sheet,"takenDate"));
    }
    private static View desc(View v,String starts){
        if(v.isClickable()&&v.getContentDescription()!=null&&v.getContentDescription().toString().startsWith(starts))return v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View r=desc(g.getChildAt(i),starts);if(r!=null)return r;}}
        return null;
    }
}
