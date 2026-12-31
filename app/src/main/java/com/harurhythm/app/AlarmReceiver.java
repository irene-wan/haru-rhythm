package com.harurhythm.app;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import java.time.*;
import org.json.JSONArray;
import org.json.JSONObject;

/** Displays a privacy-conscious reminder. Tapping the notification opens only its quick sheet. */
public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent intent) {
        if (!ReminderScheduler.ACTION.equals(intent.getAction())) return;
        String id = intent.getStringExtra("id");
        Schedule s = ReminderScheduler.active(c,id);
        if (s == null) return;
        ReminderScheduler.scheduleNext(c,s);
        long due = intent.getLongExtra("due",0L);
        if (due<=0) return;
        ZonedDateTime scheduled=Instant.ofEpochMilli(due).atZone(ZoneId.systemDefault());
        String date=scheduled.toLocalDate().toString();
        if (!Store.today().equals(date)) return; // A delayed alarm from a prior local day is not a new dose.
        // Persist occurrence key to prevent duplicate delivery on a fall-back day/time change.
        SharedPreferences prefs=c.getSharedPreferences(ReminderScheduler.PREFS,Context.MODE_PRIVATE);
        String key="shown:"+id;
        if(date.equals(prefs.getString(key,""))) return;
        if(alreadyCompleted(c,s,date)) return;
        if(show(c,s,date)) prefs.edit().putString(key,date).apply();
    }

    static boolean alreadyCompleted(Context c, Schedule s, String date) {
        if ("MEDICATION".equals(s.type)) return medicationRecorded(c,date,s.id);
        JSONObject d=Store.getDay(c,date);
        if ("MOOD".equals(s.type)) return d.has("mood") && d.has("energy") && d.has("pleasure");
        if ("SLEEP".equals(s.type)) return d.has("sleepMinutes");
        if ("WALK".equals(s.type)) return d.has("walkMinutes") && d.has("sunlightMinutes");
        return false;
    }
    static boolean medicationRecorded(Context c,String date,String id) {
        JSONArray a=Store.getDay(c,date).optJSONArray("meds");
        if(a!=null) for(int k=0;k<a.length();k++){
            JSONObject m=a.optJSONObject(k); if(m!=null && id.equals(m.optString("scheduleId"))) return true;
        }
        return false;
    }
    static void copyFields(Intent i,Schedule s,String date) {
        i.putExtra("type",s.type).putExtra("date",date).putExtra("scheduleId",s.id).putExtra("label",s.label).putExtra("hour",s.hour);
    }
    static Uri unique(String purpose,String id,String date) {
        return new Uri.Builder().scheme("harurhythm").authority("reminder").appendPath(purpose).appendPath(id).appendPath(date).build();
    }
    private static PendingIntent open(Context c,Schedule s,String date) {
        Intent i=new Intent(c,QuickLogActivity.class).setData(unique("quick",s.id,date))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS|Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
        copyFields(i,s,date); i.putExtra("fromReminder",true);
        return PendingIntent.getActivity(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    private static PendingIntent action(Context c,Schedule s,String date,boolean remote) {
        String kind=remote?"reply":"now";
        Intent i=new Intent(c,MedicationReplyReceiver.class).setAction(kind).setData(unique(kind,s.id,date));
        copyFields(i,s,date);
        int privacy=remote ? (Build.VERSION.SDK_INT>=31?PendingIntent.FLAG_MUTABLE:0) : PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|privacy);
    }
    static void ensureChannel(Context c) {
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        if(nm==null)return;
        NotificationChannel ch=new NotificationChannel(ReminderScheduler.CHANNEL,"하루 기록 알림",NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("정한 시간에 짧게 기록할 수 있도록 알려드려요.");
        ch.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
        nm.createNotificationChannel(ch);
    }
    static boolean show(Context c,Schedule s,String date) {
        ensureChannel(c);
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        if(nm==null || !nm.areNotificationsEnabled() || (Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)) return false;
        NotificationChannel ch=nm.getNotificationChannel(ReminderScheduler.CHANNEL);
        if(ch==null || ch.getImportance()==NotificationManager.IMPORTANCE_NONE)return false;
        String title,body;
        switch(s.type) {
            case "MEDICATION": title=s.label; body="기록할 시각을 눌러주세요. 지금 기록하려면 알림을 펼쳐주세요."; break;
            case "MOOD": title="오늘 마음은 어땠나요?"; body="기분 · 에너지 · 즐거움, 세 번만 톡."; break;
            case "SLEEP": title="지난밤의 잠"; body="취침·기상 시각과 수면 시간을 남겨보세요."; break;
            case "WALK": title="오늘의 바깥 시간"; body="산책과 햇빛 시간을 가볍게 남겨보세요."; break;
            default: return false;
        }
        Notification publicVersion=new Notification.Builder(c,ReminderScheduler.CHANNEL).setSmallIcon(R.drawable.ic_reminder)
                .setContentTitle("하루리듬").setContentText("잠금 해제 후 기록할 수 있어요.").build();
        Notification.Builder b=new Notification.Builder(c,ReminderScheduler.CHANNEL)
                .setSmallIcon(R.drawable.ic_reminder).setColor(0xff4e7457).setShowWhen(true)
                .setContentTitle(title).setContentText(body).setContentIntent(open(c,s,date)).setAutoCancel(false)
                .setTimeoutAfter(Math.max(1000L,Duration.between(Instant.now(),LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant()).toMillis()))
                .setOnlyAlertOnce(true).setCategory(Notification.CATEGORY_REMINDER)
                .setVisibility(Notification.VISIBILITY_PRIVATE).setPublicVersion(publicVersion);
        if("MEDICATION".equals(s.type)) {
            Notification.Action.Builder now=new Notification.Action.Builder(Icon.createWithResource(c,R.drawable.ic_reminder),
                    "지금 복용 기록",action(c,s,date,false));
            RemoteInput ri=new RemoteInput.Builder("confirm").setLabel("복용했다면 ㅇㅇ 입력").setChoices(new CharSequence[]{"ㅇㅇ"}).build();
            Notification.Action.Builder reply=new Notification.Action.Builder(Icon.createWithResource(c,R.drawable.ic_reminder),
                    "ㅇㅇ 답장",action(c,s,date,true)).addRemoteInput(ri).setAllowGeneratedReplies(false);
            if(Build.VERSION.SDK_INT>=31) { now.setAuthenticationRequired(true); reply.setAuthenticationRequired(true); }
            b.addAction(now.build()).addAction(reply.build());
        }
        try { nm.notify(s.id+"@"+date,1,b.build()); return true; } catch(SecurityException e) { return false; }
    }
}
