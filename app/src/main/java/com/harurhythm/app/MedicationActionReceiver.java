package com.harurhythm.app;

import android.app.KeyguardManager;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;
import java.time.ZonedDateTime;

/** Only the explicit "복용 기록" action writes an hour. The keyboard is never involved. */
public final class MedicationActionReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i) {
        record(c,i,ZonedDateTime.now());
    }
    static void record(Context c,Intent i,ZonedDateTime now) {
        if(i==null || !AlarmReceiver.RECORD_NOW.equals(i.getAction()))return;
        String id=i.getStringExtra("scheduleId"),date=i.getStringExtra("date");
        KeyguardManager lock=c.getSystemService(KeyguardManager.class);
        if(lock!=null && lock.isDeviceLocked()){
            say(c,"잠금을 풀고 다시 눌러 주세요.");return;
        }
        try {
            // One civil time snapshot; nominal date and actual date are intentionally distinct.
            // Store's static synchronized writers share this same lock with in-app manual edits.
            synchronized(Store.class){
                if(!AlarmReceiver.validReminder(c,i,now) || !Schedule.MEDICATION.equals(i.getStringExtra("type"))){
                    say(c,"지난 알림이에요. 기록실에서 확인해 주세요.");return;
                }
                if(AlarmReceiver.medicationRecorded(c,date,id)){
                    cancel(c,id,date);say(c,"이미 남긴 기록은 바꾸지 않았어요.");return;
                }
                Store.saveMedication(c,date,id,i.getStringExtra("label"),now.getHour(),"taken",now.toLocalDate().toString());
            }
            cancel(c,id,date);
            int hour=now.getHour();
            say(c,(!now.toLocalDate().toString().equals(date)?"전날 예정 · 오늘 ":"")+(hour<12?"오전 ":"오후 ")+(hour%12==0?12:hour%12)+"시로 기록했어요.");
        } catch(IllegalStateException | IllegalArgumentException e){
            say(c,"저장하지 못했어요. 기록실에서 확인해 주세요.");
        }
    }
    private static void cancel(Context c,String id,String date){
        NotificationManager nm=c.getSystemService(NotificationManager.class);if(nm!=null)nm.cancel(id+"@"+date,1);
    }
    private static void say(Context c,String what){Toast.makeText(c,what,Toast.LENGTH_SHORT).show();}
}
