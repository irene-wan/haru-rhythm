package com.harurhythm.app;

import static org.junit.Assert.*;
import android.Manifest;
import android.app.Application;
import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Intent;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Collections;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/** Synthetic data only. Starts at the posted notification (not a fabricated saving Intent). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class MedicationNotificationTest {
    private Application c;
    private final String id="example-window";
    private final String name="아침 기록";
    private Schedule med;
    @Before public void prepare() {
        c=RuntimeEnvironment.getApplication();
        Shadows.shadowOf(c).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
        Shadows.shadowOf(c.getSystemService(KeyguardManager.class)).setIsDeviceLocked(false);
        med=new Schedule(id,name,Schedule.MEDICATION,8,20,true);
        Store.saveSchedules(c,Collections.singletonList(med));
    }
    private Notification posted() {
        assertTrue(ReminderScheduler.showNow(c,id));
        Notification n=Shadows.shadowOf(c.getSystemService(NotificationManager.class)).getNotification(id+"@"+Store.today(),1);
        assertNotNull(n);return n;
    }
    private Intent direct(Notification n) {
        Intent i=Shadows.shadowOf(n.actions[0].actionIntent).getSavedIntent();
        assertEquals(MedicationActionReceiver.class.getName(),i.getComponent().getClassName());
        return i;
    }
    private void press(Intent i){new MedicationActionReceiver().onReceive(c,i);}
    private void empty(){assertFalse(Store.getDay(c,Store.today()).has("meds"));}

    @Test public void pristineInstallStartsWithAllReminderExamplesOffEvenWhenAndroidPermitsNotifications() {
        Store.prefs(c).edit().clear().commit();
        c.getSharedPreferences(ReminderScheduler.PREFS,0).edit().clear().commit();
        org.robolectric.android.controller.ActivityController<MainActivity> home=org.robolectric.Robolectric.buildActivity(MainActivity.class).setup();
        try{
            java.util.List<Schedule> items=Store.getSchedules(c);assertEquals(5,items.size());
            for(Schedule s:items){assertFalse(s.id,s.enabled);assertFalse(ReminderScheduler.showNow(c,s.id));}
            assertTrue(c.getSharedPreferences(ReminderScheduler.PREFS,0).getStringSet("ids",java.util.Collections.emptySet()).isEmpty());
            assertTrue(Store.getDays(c,Store.today(),Store.today()).isEmpty());
        }finally{home.pause().stop().destroy();}
    }
    @Test public void packageUpdateKeepsLegacyNoonOptInCustomAlarmAndDiaryByteForByte()throws Exception{
        java.util.List<Schedule> prior=java.util.Arrays.asList(
            new Schedule("mood-noon","오늘의 기분",Schedule.MOOD,12,0,true),
            new Schedule("custom-evening","테스트 저녁",Schedule.MEDICATION,20,25,true),
            new Schedule("walk-evening","저장된 꺼짐",Schedule.WALK,17,35,false));
        Store.saveSchedules(c,prior);Store.updateDay(c,Store.today(),new JSONObject().put("energy",2));
        String schedules=Store.prefs(c).getString("schedules",null),day=Store.prefs(c).getString("day:"+Store.today(),null);
        new RestartReceiver().onReceive(c,new Intent(Intent.ACTION_MY_PACKAGE_REPLACED));
        assertEquals(schedules,Store.prefs(c).getString("schedules",null));assertEquals(day,Store.prefs(c).getString("day:"+Store.today(),null));
        java.util.Set<String> armed=c.getSharedPreferences(ReminderScheduler.PREFS,0).getStringSet("ids",java.util.Collections.emptySet());
        assertEquals(new java.util.HashSet<>(java.util.Arrays.asList("mood-noon","custom-evening")),armed);
        Store.saveSchedules(c,java.util.Collections.emptyList());Store.ensureDefaults(c);assertTrue(Store.getSchedules(c).isEmpty());
    }
    @Test public void nativeActionsAreImmutableAndDoNotRequestTextOrWriteOnDisplay() throws Exception {
        Notification n=posted();empty();
        assertEquals(2,n.actions.length);
        assertEquals(0,n.flags&Notification.FLAG_AUTO_CANCEL); // interrupted sheet stays reachable
        assertEquals("지금 복용했어요",n.actions[0].title.toString());
        assertEquals("시간 선택",n.actions[1].title.toString());
        for(Notification.Action a:n.actions){
            assertTrue(a.isAuthenticationRequired());assertTrue(a.actionIntent.isImmutable());
            assertTrue(a.getRemoteInputs()==null||a.getRemoteInputs().length==0);
        }
        assertEquals(Notification.VISIBILITY_PRIVATE,n.visibility);
        assertFalse(n.publicVersion.extras.getCharSequence(Notification.EXTRA_TEXT).toString().contains(name));
        assertTrue(n.publicVersion.actions==null||n.publicVersion.actions.length==0);
        Intent clock=Shadows.shadowOf(n.actions[1].actionIntent).getSavedIntent();
        assertEquals(QuickLogActivity.class.getName(),clock.getComponent().getClassName());
        assertEquals(8,clock.getIntExtra("hour",-1));assertTrue(AlarmReceiver.validReminder(c,clock));
        assertEquals(n.actions[1].actionIntent,n.contentIntent);
        Intent stamp=direct(n);int h0=LocalTime.now().getHour();press(stamp);int h1=LocalTime.now().getHour();
        JSONObject d=Store.getDay(c,Store.today());
        assertEquals(1,d.getJSONArray("meds").length());
        JSONObject m=d.getJSONArray("meds").getJSONObject(0);int logged=m.getInt("hour");
        assertEquals("taken",m.getString("status"));assertTrue(logged==h0 || logged==h1);
        assertFalse(m.has("minute"));assertNull(Shadows.shadowOf(c.getSystemService(NotificationManager.class))
                    .getNotification(id+"@"+Store.today(),1));
        press(stamp);assertEquals(1,Store.getDay(c,Store.today()).getJSONArray("meds").length());
    }
    @Test public void questionShadeButtonOpensSameSheetWithoutSavingOrShowingPrivateOptions() throws Exception {
        Schedule mood=new Schedule("sample-mood","테스트",Schedule.MOOD,12,0,true);
        Store.saveSchedules(c,Collections.singletonList(mood));
        assertTrue(ReminderScheduler.showNow(c,mood.id));
        Notification n=Shadows.shadowOf(c.getSystemService(NotificationManager.class)).getNotification(mood.id+"@"+Store.today(),1);
        assertNotNull(n);assertEquals(1,n.actions.length);
        assertEquals("세 질문 답하기",n.actions[0].title.toString());
        assertEquals(n.contentIntent,n.actions[0].actionIntent);
        assertTrue(n.actions[0].actionIntent.isImmutable());assertTrue(n.actions[0].isAuthenticationRequired());
        assertTrue(n.publicVersion.actions==null||n.publicVersion.actions.length==0);
        n.actions[0].actionIntent.send();
        Intent route=Shadows.shadowOf(c).getNextStartedActivity();assertNotNull(route);
        assertEquals("MOOD",route.getStringExtra("type"));assertTrue(AlarmReceiver.validReminder(c,route));
        QuickLogActivity sheet=org.robolectric.Robolectric.buildActivity(QuickLogActivity.class,route).setup().get();
        assertFalse(sheet.isFinishing());
        sheet.onBackPressed();
        assertTrue(sheet.isFinishing());assertTrue(Store.getDays(c,Store.today(),Store.today()).isEmpty());
    }
    @Test public void staleReplacedOccurrenceCannotWriteAndMidnightAndZoneGuard() {
        Intent stale=direct(posted());
        Intent current=direct(posted());
        assertFalse(AlarmReceiver.validReminder(c,stale));
        press(stale);empty();assertTrue(AlarmReceiver.validReminder(c,current));
        ZonedDateTime now=ZonedDateTime.now();
        assertFalse(AlarmReceiver.validReminder(c,current,now.plusDays(1)));
        String other=now.getZone().getId().equals("Asia/Seoul")?"Europe/London":"Asia/Seoul";
        assertFalse(AlarmReceiver.validReminder(c,current,now.withZoneSameInstant(ZoneId.of(other))));
        press(new Intent(current).putExtra("date",LocalDate.now().minusDays(1).toString()));
        empty();
    }
    @Test public void editDisableOrDeleteScheduleInvalidatesStaleAction() {
        ReminderScheduler.rescheduleAll(c);
        Intent old=direct(posted());
        Store.saveSchedules(c,Collections.singletonList(new Schedule(id,name,Schedule.MEDICATION,21,5,true)));
        press(old);empty();
        ReminderScheduler.rescheduleAll(c);
        assertNull(Shadows.shadowOf(c.getSystemService(NotificationManager.class)).getNotification(id+"@"+Store.today(),1));
        Store.saveSchedules(c,Collections.singletonList(med));ReminderScheduler.rescheduleAll(c);
        press(old);empty(); // Changing a schedule back to its old values does not revive old actions.
        Intent today=direct(posted());med.enabled=false;Store.saveSchedules(c,Collections.singletonList(med));
        press(today);empty();Store.saveSchedules(c,Collections.emptyList());press(today);empty();
    }
    @Test public void recordedSkippedDoseAndLockedScreenAreNeverOverwritten() throws Exception {
        Intent i=direct(posted());
        Shadows.shadowOf(c.getSystemService(KeyguardManager.class)).setIsDeviceLocked(true);
        press(i);empty();
        Shadows.shadowOf(c.getSystemService(KeyguardManager.class)).setIsDeviceLocked(false);
        Store.saveMedication(c,Store.today(),id,name,-1,"skipped");
        press(i);
        JSONObject m=Store.getDay(c,Store.today()).getJSONArray("meds").getJSONObject(0);
        assertEquals("skipped",m.getString("status"));assertFalse(m.has("hour"));
        Notification preview=posted();assertTrue(preview.actions==null||preview.actions.length==0);
    }
    private Notification activeNotification(){
        return Shadows.shadowOf(c.getSystemService(NotificationManager.class)).getNotification(id+"@"+Store.today(),1);
    }
    private void dispatchAt(long when){
        new AlarmReceiver().onReceive(c,new Intent(c,AlarmReceiver.class).setAction(ReminderScheduler.ACTION)
                .putExtra("id",id).putExtra("due",when));
    }
    @Test public void scheduledOccurrenceDisplaysExactlyOnceAndDoesNotLogItself() {
        long due=System.currentTimeMillis();
        android.content.SharedPreferences book=c.getSharedPreferences(ReminderScheduler.PREFS,0);
        book.edit().putLong("due:"+id,due).putString("spec:"+id,ReminderScheduler.spec(c,med)).commit();
        dispatchAt(due);empty();
        Notification n=activeNotification();assertNotNull(n);
        Intent stamp=direct(n);
        assertEquals(Store.today(),book.getString("shown:"+id,""));
        assertTrue(book.getLong("due:"+id,0)>due);
        dispatchAt(due);empty(); // repeated OS delivery does not replace the valid occurrence
        assertEquals(stamp.getData(),direct(activeNotification()).getData());
    }
    @Test public void staleAlarmsAndDisabledChannelStaySilent() {
        long due=System.currentTimeMillis();
        android.content.SharedPreferences book=c.getSharedPreferences(ReminderScheduler.PREFS,0);
        book.edit().putLong("due:"+id,due).putString("spec:"+id,"previous wall time").commit();
        dispatchAt(due);assertNull(activeNotification());empty();
        dispatchAt(due-60000);assertNull(activeNotification());empty();
        Shadows.shadowOf(c.getSystemService(NotificationManager.class)).setNotificationsEnabled(false);
        assertFalse(ReminderScheduler.showNow(c,id));assertNull(activeNotification());empty();
    }
    @Test public void partialExplicitAnswersDoNotTriggerAnotherRequestForSkippedFields() throws Exception {
        String day=Store.today();
        Store.updateDay(c,day,new JSONObject().put("mood",2).put("bedHour",23).put("walkMinutes",0));
        assertTrue(AlarmReceiver.alreadyCompleted(c,new Schedule("m","마음",Schedule.MOOD,12,0,true),day));
        assertTrue(AlarmReceiver.alreadyCompleted(c,new Schedule("s","잠",Schedule.SLEEP,8,0,true),day));
        assertTrue(AlarmReceiver.alreadyCompleted(c,new Schedule("w","빛",Schedule.WALK,15,0,true),day));
        JSONObject record=Store.getDay(c,day);
        assertFalse(record.has("energy"));assertFalse(record.has("sleepMinutes"));assertFalse(record.has("sunlightMinutes"));
    }
    @Test public void grantedNotificationsDoNotImplyPermissionToSaveByDismissOrReply() {
        Notification n=posted();
        assertNull(n.deleteIntent);
        Intent i=direct(n);
        press(new Intent(i).setAction("reply"));empty();
        press(new Intent(i).setAction("now"));empty();
        press(new Intent(i).putExtra("fromReminder",false));empty();
    }
}
