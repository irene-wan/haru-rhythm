package com.harurhythm.app;

import static org.junit.Assert.*;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.Manifest;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowNotificationManager;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=33, qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class UserJourneyTest {
    static TextView seek(View v,String text){
        if(v instanceof TextView && ((TextView)v).getText().toString().startsWith(text))return (TextView)v;
        if(v instanceof ViewGroup) {ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){TextView found=seek(g.getChildAt(i),text);if(found!=null)return found;}}
        return null;
    }
    static TextView onscreen(Activity a,String t){TextView v=seek(a.getWindow().getDecorView(),t);assertNotNull("Expected screen element: "+t,v);return v;}
    static void tap(Activity a,String t){assertTrue(onscreen(a,t).performClick());}
    static QuickLogActivity sheet(Context c,String type,String schedule,int hour) {
        Intent i=new Intent(c,QuickLogActivity.class).putExtra("type",type).putExtra("date",Store.today()).putExtra("scheduleId",schedule).putExtra("hour",hour);
        return Robolectric.buildActivity(QuickLogActivity.class,i).setup().get();
    }
    @Test public void mainAndQuickPanels() throws Exception {
        Context c=RuntimeEnvironment.getApplication();
        MainActivity main=Robolectric.buildActivity(MainActivity.class).setup().get();
        onscreen(main,"마을 수첩");
        assertTrue(HomeTestActions.target(onscreen(main,"마음 기록")).performClick());
        Intent requested=Shadows.shadowOf(main).getNextStartedActivity();
        assertEquals("MOOD",requested.getStringExtra("type"));
        QuickLogActivity mood=Robolectric.buildActivity(QuickLogActivity.class,requested).setup().get();
        tap(mood,"조금 가라앉음");tap(mood,"조금 높음");tap(mood,"아주 많았음");
        assertTrue(mood.isFinishing());
        JSONObject d=Store.getDay(c,Store.today());
        assertEquals(2,d.getInt("mood"));assertEquals(4,d.getInt("energy"));assertEquals(5,d.getInt("pleasure"));
        QuickLogActivity pm=sheet(c,"MEDICATION","med-evening",19);
        tap(pm,"7시");
        assertEquals(19,Store.getDay(c,Store.today()).getJSONArray("meds").getJSONObject(0).getInt("hour"));
        QuickLogActivity am=sheet(c,"MEDICATION","med-morning",8);tap(am,"8시");
        assertEquals(2,Store.getDay(c,Store.today()).getJSONArray("meds").length());
        QuickLogActivity correction=sheet(c,"MEDICATION","med-evening",19);tap(correction,"8시");
        assertEquals(2,Store.getDay(c,Store.today()).getJSONArray("meds").length());
        assertEquals(20,Store.getDay(c,Store.today()).getJSONArray("meds").getJSONObject(1).getInt("hour"));
        ReportActivity report=Robolectric.buildActivity(ReportActivity.class).setup().get();onscreen(report,"진료 보고서");tap(report,"복약");onscreen(report,"복약 자기기록");onscreen(report,"진료용 PDF 미리보기");
    }
    @Test public void reminderHasActionButDoesNotLogItself() throws Exception {
        android.app.Application c=RuntimeEnvironment.getApplication();
        Shadows.shadowOf(c).grantPermissions(Manifest.permission.POST_NOTIFICATIONS);
        java.util.List<Schedule> schedules=Store.getSchedules(c);
        for(Schedule schedule:schedules) if(schedule.id.equals("med-morning")) schedule.enabled=true;
        Store.saveSchedules(c,schedules);
        assertTrue(ReminderScheduler.showNow(c,"med-morning"));
        ShadowNotificationManager manager=Shadows.shadowOf(c.getSystemService(NotificationManager.class));
        Notification n=manager.getNotification("med-morning@"+Store.today(),1);
        assertNotNull(n);assertEquals(2,n.actions.length);assertNotNull(n.publicVersion);assertEquals(Notification.VISIBILITY_PRIVATE,n.visibility);
        assertFalse(Store.getDay(c,Store.today()).has("meds"));
        Intent request=Shadows.shadowOf(n.contentIntent).getSavedIntent();
        QuickLogActivity popup=Robolectric.buildActivity(QuickLogActivity.class,request).setup().get();
        tap(popup,"9시");assertEquals(9,Store.getDay(c,Store.today()).getJSONArray("meds").getJSONObject(0).getInt("hour"));
    }

}
