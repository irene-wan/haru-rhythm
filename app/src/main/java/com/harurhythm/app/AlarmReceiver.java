package com.harurhythm.app;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import java.time.*;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The shade is the cover of a little diary, not a chat composer. A notification body opens the
 * record sheet and never writes a record. Only a named medication action can save in the shade.
 */
public class AlarmReceiver extends BroadcastReceiver {
    static final String RECORD_NOW = "com.harurhythm.app.RECORD_MEDICATION_HOUR";
    private static final String OCCURRENCE = "occurrence:", TOKEN = "occurrenceToken";
    private static final int NOTIFICATION_ID=1;

    @Override public void onReceive(Context c,Intent intent) {
        if(intent==null || !ReminderScheduler.ACTION.equals(intent.getAction()))return;
        String id=intent.getStringExtra("id");
        Schedule s=ReminderScheduler.active(c,id);
        if(s==null)return;
        long due=intent.getLongExtra("due",0);
        SharedPreferences prefs=c.getSharedPreferences(ReminderScheduler.PREFS,Context.MODE_PRIVATE);
        // An already queued broadcast must not revive the old time after an edit or clock change.
        if(due<=0 || due!=prefs.getLong("due:"+id,0))return;
        boolean current=ReminderScheduler.spec(c,s).equals(prefs.getString("spec:"+id,""));
        ReminderScheduler.scheduleNext(c,s);
        if(!current)return;
        ZonedDateTime now=ZonedDateTime.now();
        String date=Instant.ofEpochMilli(due).atZone(now.getZone()).toLocalDate().toString();
        if(due>now.toInstant().toEpochMilli() || !now.toLocalDate().toString().equals(date))return;
        if(date.equals(prefs.getString("shown:"+id,"")) || alreadyCompleted(c,s,date))return;
        if(show(c,s,date))prefs.edit().putString("shown:"+id,date).apply();
    }

    static boolean alreadyCompleted(Context c,Schedule s,String date) {
        if(Schedule.MEDICATION.equals(s.type))return medicationRecorded(c,date,s.id);
        JSONObject d=Store.getDay(c,date);
        // One consciously saved answer is enough for today. Do not chase fields the person
        // left blank, and never create scores or durations to represent those missing fields.
        if(Schedule.MOOD.equals(s.type))return d.has("mood") || d.has("energy") || d.has("pleasure");
        if(Schedule.SLEEP.equals(s.type))return d.has("sleepMinutes") || d.has("bedHour") || d.has("wakeHour");
        if(Schedule.WALK.equals(s.type))return d.has("walkMinutes") || d.has("sunlightMinutes");
        return false;
    }
    static boolean medicationRecorded(Context c,String date,String id) {
        JSONArray rows=Store.getDay(c,date).optJSONArray("meds");
        if(rows!=null)for(int k=0;k<rows.length();k++){
            JSONObject m=rows.optJSONObject(k);if(m!=null && id.equals(m.optString("scheduleId")))return true;
        }
        return false;
    }
    private static Uri occurrenceUri(String purpose,String id,String date,String token) {
        // Never put medication names or diary text in a URI.
        return new Uri.Builder().scheme("harurhythm").authority("reminder").appendPath(purpose)
                .appendPath(id).appendPath(date).appendPath(token).build();
    }
    private static Intent withSnapshot(Intent i,Schedule s,String date,String token,ZoneId zone) {
        return i.putExtra("type",s.type).putExtra("date",date).putExtra("scheduleId",s.id)
                .putExtra("label",s.label).putExtra("hour",s.hour).putExtra("minute",s.minute)
                .putExtra("zone",zone.getId()).putExtra(TOKEN,token).putExtra("fromReminder",true);
    }
    /** Used both on sheet open and immediately before committing a notification-originated edit. */
    static boolean validReminder(Context c,Intent i) {return validReminder(c,i,ZonedDateTime.now());}
    static boolean validReminder(Context c,Intent i,ZonedDateTime now) {
        if(i==null || !i.getBooleanExtra("fromReminder",false))return false;
        String id=i.getStringExtra("scheduleId"),token=i.getStringExtra(TOKEN);
        if(id==null || token==null || !now.toLocalDate().toString().equals(i.getStringExtra("date"))
                || !now.getZone().getId().equals(i.getStringExtra("zone")))return false;
        Schedule s=ReminderScheduler.active(c,id);
        return s!=null && s.type.equals(i.getStringExtra("type")) && s.label.equals(i.getStringExtra("label"))
                && s.hour==i.getIntExtra("hour",-1) && s.minute==i.getIntExtra("minute",-1)
                && token.equals(c.getSharedPreferences(ReminderScheduler.PREFS,Context.MODE_PRIVATE)
                    .getString(OCCURRENCE+id,null));
    }
    static void invalidate(Context c,String id) {
        c.getSharedPreferences(ReminderScheduler.PREFS,Context.MODE_PRIVATE).edit().remove(OCCURRENCE+id).apply();
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        if(nm!=null) {
            LocalDate today=LocalDate.now();
            nm.cancel(id+"@"+today,NOTIFICATION_ID);
            nm.cancel(id+"@"+today.minusDays(1),NOTIFICATION_ID);
        }
    }
    private static PendingIntent open(Context c,Schedule s,String date,String token,ZoneId zone) {
        Intent i=withSnapshot(new Intent(c,QuickLogActivity.class),s,date,token,zone)
                .setData(occurrenceUri("sheet",s.id,date,token))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS|Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
        return PendingIntent.getActivity(c,0,i,PendingIntent.FLAG_IMMUTABLE);
    }
    private static PendingIntent recordNow(Context c,Schedule s,String date,String token,ZoneId zone) {
        Intent i=withSnapshot(new Intent(c,MedicationActionReceiver.class),s,date,token,zone)
                .setAction(RECORD_NOW).setData(occurrenceUri("stamp",s.id,date,token));
        return PendingIntent.getBroadcast(c,0,i,PendingIntent.FLAG_IMMUTABLE);
    }
    static void ensureChannel(Context c) {
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        if(nm==null)return;
        // Preserve existing user sound, vibration, and importance choices across app updates.
        NotificationChannel ch=new NotificationChannel(ReminderScheduler.CHANNEL,"하루 기록 알림",NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("내가 정한 시간에 빠른 기록을 열어요.");
        ch.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
    }
    private static Bitmap portrait(Context c) {
        // Android notification thumbnails are static; the in-app record sheet blinks using the matching art.
        Bitmap icon=Bitmap.createBitmap(144,144,Bitmap.Config.ARGB_8888);
        VillageCatRenderer.portrait(c).drawPortrait(new Canvas(icon),72f,72f,136f,0f,true);
        return icon;
    }
    static boolean show(Context c,Schedule s,String date) {
        ensureChannel(c);
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        if(nm==null || !nm.areNotificationsEnabled() || (Build.VERSION.SDK_INT>=33 &&
                c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED))return false;
        NotificationChannel ch=nm.getNotificationChannel(ReminderScheduler.CHANNEL);
        if(ch==null || ch.getImportance()==NotificationManager.IMPORTANCE_NONE)return false;
        ZonedDateTime now=ZonedDateTime.now();
        if(!now.toLocalDate().toString().equals(date))return false;
        ZoneId zone=now.getZone();
        boolean complete=alreadyCompleted(c,s,date);
        String title,body;
        if(complete) {
            title="오늘 기록이 있어요";body="기록에서 확인하거나 수정할 수 있어요.";
        } else {
            switch(s.type) {
                case Schedule.MEDICATION: title=s.label+" · 복약 기록"; body="먹은 시각을 남겨요. 분은 생략하고, 다른 시각도 고를 수 있어요.";break;
                case Schedule.MOOD: title="지금 마음은 어때요?";body="기분, 에너지, 흥미를 세 번 눌러 남겨요.";break;
                case Schedule.SLEEP: title="지난밤, 몇 시간 잤어요?";body="실제로 잔 시간을 골라요. 취침·기상 시각은 선택이에요.";break;
                case Schedule.WALK: title="오늘 바깥에서 보낸 시간은요?";body="산책이나 햇빛 중 기억나는 시간만 남겨요.";break;
                default:return false;
            }
        }
        String token=UUID.randomUUID().toString();
        PendingIntent sheet=open(c,s,date,token,zone);
        PendingIntent content=complete ? PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE) : sheet;
        Notification publicVersion=new Notification.Builder(c,ReminderScheduler.CHANNEL)
                .setSmallIcon(R.drawable.ic_reminder).setContentTitle("하루리듬")
                .setContentText("잠금을 풀고 기록을 확인해요.").setLocalOnly(true).build();
        Notification.Builder b=new Notification.Builder(c,ReminderScheduler.CHANNEL)
                .setSmallIcon(R.drawable.ic_reminder).setColor(0xff63745c).setShowWhen(true)
                .setContentTitle(title).setContentText(body).setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(content).setAutoCancel(complete)
                .setTimeoutAfter(Math.max(1L,Duration.between(now.toInstant(),now.toLocalDate().plusDays(1).atStartOfDay(zone).toInstant()).toMillis()))
                .setOnlyAlertOnce(true).setCategory(Notification.CATEGORY_REMINDER)
                .setLocalOnly(true).setVisibility(Notification.VISIBILITY_PRIVATE).setPublicVersion(publicVersion);
        Bitmap friend=portrait(c);
        if(friend!=null)b.setLargeIcon(friend);
        if(Build.VERSION.SDK_INT>=29)b.setAllowSystemGeneratedContextualActions(false);
        if(!complete && Schedule.MEDICATION.equals(s.type)) {
            Notification.Action.Builder stamp=new Notification.Action.Builder(Icon.createWithResource(c,R.drawable.ic_med_stamp),
                    "지금 복용했어요",recordNow(c,s,date,token,zone));
            Notification.Action.Builder pick=new Notification.Action.Builder(Icon.createWithResource(c,R.drawable.ic_record_clock),
                    "시간 선택",sheet);
            if(Build.VERSION.SDK_INT>=31){stamp.setAuthenticationRequired(true);pick.setAuthenticationRequired(true);}
            b.addAction(stamp.build()).addAction(pick.build());
        } else if(!complete){
            String entry=Schedule.MOOD.equals(s.type)?"세 질문 답하기":Schedule.SLEEP.equals(s.type)?"수면 기록 열기":"바깥 시간 열기";
            Notification.Action.Builder start=new Notification.Action.Builder(Icon.createWithResource(c,R.drawable.ic_record_clock),entry,sheet);
            if(Build.VERSION.SDK_INT>=31)start.setAuthenticationRequired(true);
            // Body and named action open the same local sheet. Neither action records anything.
            b.addAction(start.build());
        }
        try {
            nm.notify(s.id+"@"+date,NOTIFICATION_ID,b.build());
            c.getSharedPreferences(ReminderScheduler.PREFS,Context.MODE_PRIVATE).edit().putString(OCCURRENCE+s.id,token).apply();
            return true;
        } catch(SecurityException e){return false;}
    }
}
