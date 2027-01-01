package com.harurhythm.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Schedules civil-time alarms on the device, without network access or a background service. */
public final class ReminderScheduler {
    static final String ACTION = "com.harurhythm.app.REMINDER";
    static final String PREFS = "rhythm_alarm_bookkeeping_v1";
    static final String CHANNEL = "rhythm_reminders";
    private ReminderScheduler() {}
    private static PendingIntent alarm(Context c, String id, long due, int flags) {
        Intent i = new Intent(c, AlarmReceiver.class).setAction(ACTION)
                .setData(new Uri.Builder().scheme("harurhythm").authority("alarm").appendPath(id).build())
                .putExtra("id", id).putExtra("due", due);
        return PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_IMMUTABLE | flags);
    }
    public static void rescheduleAll(Context context) {
        rebuild(context, false);
    }
    static void rebuild(Context context, boolean force) {
        Context c = context.getApplicationContext();
        SharedPreferences prefs = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        AlarmManager am = c.getSystemService(AlarmManager.class);
        List<Schedule> items = Store.getSchedules(c);
        Set<String> prev = new HashSet<>(prefs.getStringSet("ids", java.util.Collections.emptySet()));
        Set<String> current = new HashSet<>();
        for (Schedule s : items) {
            if (!valid(s)) continue;
            if (s.enabled) {
                String previous=prefs.getString("spec:"+s.id,null);
                String currentSpec=spec(c,s);
                if(force || (previous!=null && !currentSpec.equals(previous))) AlarmReceiver.invalidate(c,s.id);
                long due=prefs.getLong("due:"+s.id,0L);
                long now=System.currentTimeMillis();
                // Opening the home screen during an OS-delayed alarm must not silently skip today.
                ZonedDateTime localNow=ZonedDateTime.now();
                boolean lateEvening=due>0 && due<=now && RhythmTime.overnight(s.type,s.hour,
                    java.time.Instant.ofEpochMilli(due).atZone(localNow.getZone()).toLocalDate(),localNow);
                boolean armed=!force && (due>now-6L*3600*1000 || lateEvening) && currentSpec.equals(previous)
                        && alarm(c,s.id,0,PendingIntent.FLAG_NO_CREATE)!=null;
                if (!armed) scheduleNext(c,s);
                current.add(s.id);
            }
        }
        prev.removeAll(current);
        for (String id : prev) {
            PendingIntent p = alarm(c,id,0,PendingIntent.FLAG_NO_CREATE);
            if (p!=null && am!=null) { am.cancel(p); p.cancel(); }
            AlarmReceiver.invalidate(c,id);
            prefs.edit().remove("due:"+id).remove("spec:"+id).apply();
        }
        prefs.edit().putStringSet("ids",current).apply();
    }
    static String spec(Context c,Schedule s) {
        return "v2:"+s.hour+":"+s.minute+":"+java.time.ZoneId.systemDefault().getId()+":"+hasExactAccess(c)+":"+s.type+":"+s.label;
    }
    /** On-demand preview uses today's real log sheet; it never marks a dose merely by displaying. */
    public static boolean showNow(Context c,String activeScheduleId) {
        Schedule s=active(c,activeScheduleId);return s!=null && AlarmReceiver.show(c,s,Store.today());
    }
    static boolean valid(Schedule s) {
        return s!=null && s.id!=null && !s.id.isEmpty() && s.hour>=0 && s.hour<24 && s.minute>=0 && s.minute<60;
    }
    static Schedule active(Context c,String id) {
        for (Schedule s: Store.getSchedules(c)) if(valid(s) && s.enabled && s.id.equals(id)) return s;
        return null;
    }
    static void scheduleNext(Context c,Schedule s) {
        if(!valid(s) || !s.enabled) return;
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if(am==null) return;
        long when = RhythmTime.next(ZonedDateTime.now(),s.hour,s.minute).toInstant().toEpochMilli();
        PendingIntent p = alarm(c,s.id,when,PendingIntent.FLAG_UPDATE_CURRENT);
        try {
            if(Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,p);
                markArmed(c,s,when); return;
            }
        } catch(SecurityException ignored) { /* Permission may change between check and request. */ }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,p);
        markArmed(c,s,when);
    }
    private static void markArmed(Context c,Schedule s,long when) {
        c.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putLong("due:"+s.id,when).putString("spec:"+s.id,spec(c,s)).apply();
    }
    public static boolean hasExactAccess(Context c) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        return Build.VERSION.SDK_INT<31 || (am!=null && am.canScheduleExactAlarms());
    }
}
