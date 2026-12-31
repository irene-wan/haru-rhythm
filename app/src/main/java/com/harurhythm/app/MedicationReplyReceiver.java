package com.harurhythm.app;

import android.app.NotificationManager;
import android.app.RemoteInput;
import android.content.*;
import android.os.Bundle;
import android.widget.Toast;
import java.time.LocalTime;

/** Explicit notification actions only; swiping away a notification never means taken or skipped. */
public class MedicationReplyReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i) {
        String action=i.getAction(),id=i.getStringExtra("scheduleId"),date=i.getStringExtra("date");
        if(!"now".equals(action) && !"reply".equals(action))return;
        if(id==null || date==null)return;
        Schedule s=ReminderScheduler.active(c,id);
        if(s==null || !"MEDICATION".equals(s.type))return;
        if("reply".equals(action)) {
            Bundle r=RemoteInput.getResultsFromIntent(i);
            CharSequence input=r==null?null:r.getCharSequence("confirm");
            if(!RhythmTime.confirmed(input==null?null:input.toString())) {
                Toast.makeText(c,"저장하지 않았어요. 복용한 경우 ‘ㅇㅇ’로 답해주세요.",Toast.LENGTH_SHORT).show(); return;
            }
        }
        if(!Store.today().equals(date)) {
            Toast.makeText(c,"날짜가 바뀌었어요. 알림을 눌러 해당 날짜의 시각을 선택해 주세요.",Toast.LENGTH_LONG).show(); return;
        }
        if(!AlarmReceiver.medicationRecorded(c,date,id)) {
            Store.saveMedication(c,date,id,s.label,LocalTime.now().getHour(),"taken");
        }
        NotificationManager nm=c.getSystemService(NotificationManager.class); if(nm!=null)nm.cancel(id+"@"+date,1);
        Toast.makeText(c,"복용 기록을 저장했어요.",Toast.LENGTH_SHORT).show();
    }
}
