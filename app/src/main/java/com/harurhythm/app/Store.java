package com.harurhythm.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Small, offline-only diary. Each local date is a separate preference entry.
 * Synchronized read/modify/write prevents lost edits when an inline notification and the
 * activity update the same date. Missing, zero, and skipped mean different things.
 */
public final class Store {
    private Store() {}
    private static final String PREF="haru_diary_v1", SCHEDULES="schedules", DAY="day:";
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREF, Context.MODE_PRIVATE); }

    public static String today() { return LocalDate.now().toString(); }

    private static String date(String raw) {
        if (raw == null) throw new IllegalArgumentException("날짜가 필요해요.");
        try {
            String canonical=LocalDate.parse(raw).toString();
            if (!raw.equals(canonical) || raw.length()!=10) throw new IllegalArgumentException("날짜 형식을 확인해 주세요.");
            return canonical;
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("날짜 형식을 확인해 주세요.");
        }
    }

    private static IllegalStateException unreadable() {
        // Never include personally sensitive stored strings in exceptions or logs.
        return new IllegalStateException("저장된 기록을 읽을 수 없어요. 기존 기록을 덮어쓰지 않았어요.");
    }
    private static void put(SharedPreferences prefs, String key, String value) {
        if (!prefs.edit().putString(key, value).commit()) throw new IllegalStateException("기기에 기록을 저장하지 못했어요.");
    }

    // Game feedback and diary edits share the same commit, including edits from notifications.
    private static void putDay(Context c, String day, JSONObject row, int beforeMask) {
        SharedPreferences p = prefs(c);
        SharedPreferences.Editor edit = p.edit().putString(DAY + day, row.toString());
        VillageProgress.accompanyDiaryWrite(p, edit, day, beforeMask | VillageProgress.recordedCategories(row));
        if (!edit.commit()) throw new IllegalStateException("기기에 기록을 저장하지 못했어요.");
    }

    /** Returns a fresh snapshot; callers must use a write method to persist changes. */
    public static synchronized JSONObject getDay(Context c,String day) {
        String key=date(day);
        String raw=prefs(c).getString(DAY+key,null);
        try {
            JSONObject o=raw==null?new JSONObject():new JSONObject(raw);
            o.put("date",key);
            return o;
        } catch (JSONException e) { throw unreadable(); }
    }

    private static boolean scored(String k) {
        return "mood".equals(k)||"energy".equals(k)||"pleasure".equals(k);
    }
    private static void validate(String k,Object v) {
        if (v==null || v==JSONObject.NULL) return;
        if ("note".equals(k)) {
            if (!(v instanceof String)) throw new IllegalArgumentException("메모 형식을 확인해 주세요.");
            return;
        }
        int low=0, high;
        if (scored(k)) { low=1; high=5; }
        else if ("bedHour".equals(k) || "wakeHour".equals(k)) high=23;
        else if ("bedMinute".equals(k) || "wakeMinute".equals(k)) high=59;
        else if ("sleepMinutes".equals(k)||"walkMinutes".equals(k)||"sunlightMinutes".equals(k)) high=1440;
        else throw new IllegalArgumentException("지원하지 않는 기록 항목");
        if (!(v instanceof Number) || ((Number)v).doubleValue()!=((Number)v).intValue()
                || ((Number)v).intValue()<low || ((Number)v).intValue()>high)
            throw new IllegalArgumentException("입력 범위를 확인해 주세요.");
    }

    /** Partial update. JSONObject.NULL clears a supported field without inventing a zero. */
    public static synchronized void updateDay(Context c,String day,JSONObject patch) {
        if (patch==null) return;
        JSONObject current=getDay(c,day);
        int beforeMask=VillageProgress.recordedCategories(current);
        try {
            Iterator<String> keys=patch.keys();
            while (keys.hasNext()) {
                String k=keys.next();
                if ("date".equals(k)||"meds".equals(k)) continue;
                Object v=patch.opt(k);
                validate(k,v);
                if (v==null || v==JSONObject.NULL) current.remove(k); else current.put(k,v);
            }
            putDay(c,day,current,beforeMask);
        } catch (JSONException e) { throw unreadable(); }
    }

    /** Writes exactly one status per schedule per target date (not per notification delivery).
     * No minute is stored; a skipped dose has no fabricated hour. */
    public static synchronized void saveMedication(Context c,String day,String scheduleId,String label,int hour,String status) {
        if (scheduleId==null || scheduleId.trim().isEmpty()) throw new IllegalArgumentException("복약 항목이 없어요.");
        boolean taken="taken".equals(status);
        if (!taken && !"skipped".equals(status)) throw new IllegalArgumentException("복약 상태를 확인해 주세요.");
        if (taken && (hour<0 || hour>23)) throw new IllegalArgumentException("복약 시간을 확인해 주세요.");
        JSONObject current=getDay(c,day);
        int beforeMask=VillageProgress.recordedCategories(current);
        try {
            JSONObject rec=new JSONObject().put("scheduleId",scheduleId)
                    .put("label",label==null?"복약":label).put("status",status);
            if(taken) rec.put("hour",hour);
            JSONArray old=current.optJSONArray("meds"), rows=new JSONArray();
            if (old!=null) for(int i=0;i<old.length();i++) {
                JSONObject r=old.optJSONObject(i);
                if(r!=null && !scheduleId.equals(r.optString("scheduleId"))) rows.put(r);
            }
            rows.put(rec);
            current.put("meds",rows);
            putDay(c,day,current,beforeMask);
        } catch (JSONException e) { throw unreadable(); }
    }

    /** Undo one explicit medication record; a missing entry is not a skipped dose. */
    public static synchronized void removeMedication(Context c,String day,String scheduleId) {
        if(scheduleId==null||scheduleId.trim().isEmpty()) throw new IllegalArgumentException("복약 항목이 없어요.");
        JSONObject current=getDay(c,day);
        int beforeMask=VillageProgress.recordedCategories(current);
        JSONArray old=current.optJSONArray("meds");if(old==null)return;
        JSONArray kept=new JSONArray();boolean removed=false;
        try{
            for(int j=0;j<old.length();j++){
                Object row=old.get(j);
                if(row instanceof JSONObject&&scheduleId.equals(((JSONObject)row).optString("scheduleId")))removed=true;
                else kept.put(row);
            }
            if(!removed)return;
            if(kept.length()==0)current.remove("meds");else current.put("meds",kept);
            putDay(c,day,current,beforeMask);
        }catch(JSONException ex){throw unreadable();}
    }

    public static synchronized void appendNote(Context c,String day,String note) {
        if(note==null || note.trim().isEmpty()) return;
        JSONObject current=getDay(c,day);
        String prev=current.optString("note","");
        try {
            current.put("note",prev.isEmpty()?note.trim():prev+"\n"+note.trim());
            put(prefs(c),DAY+day,current.toString());
        } catch (JSONException e) { throw unreadable(); }
    }

    /** Actual recorded rows only, ascending ISO date, inclusive range. No synthetic scores. */
    public static synchronized List<JSONObject> getDays(Context c,String start,String end) {
        String a=date(start), b=date(end);
        if(a.compareTo(b)>0) return Collections.emptyList();
        List<String> dates=new ArrayList<>();
        for(String k:prefs(c).getAll().keySet()) if(k.startsWith(DAY)) {
            String d=k.substring(DAY.length());
            if(d.compareTo(a)>=0 && d.compareTo(b)<=0){
                // A malformed preference key is not a calendar date. Leave it untouched;
                // valid dates with unreadable record data still raise the existing explicit error.
                try{dates.add(date(d));}catch(IllegalArgumentException ignored){}
            }
        }
        Collections.sort(dates);
        List<JSONObject> out=new ArrayList<>();
        for(String d:dates) out.add(getDay(c,d));
        return out;
    }

    /**
     * Read-only history lookup for the report's empty state. Call off the UI thread. Sort only keys;
     * inspect records newest-first and stop at the first meaningful day (an explicit zero and a
     * private memo count). Never return a memo or rewrite a malformed/empty entry.
     */
    static String latestRecordedDate(Context c,String through,java.util.function.Predicate<JSONObject> meaningful){
        String last=date(through);java.util.Map<String,?> snapshot=prefs(c).getAll();
        List<String> candidates=new ArrayList<>();
        for(String key:snapshot.keySet())if(key.startsWith(DAY)){
            String d=key.substring(DAY.length());if(d.length()==10&&d.compareTo(last)<=0)candidates.add(d);
        }
        candidates.sort(Collections.reverseOrder());
        for(String d:candidates){
            if(Thread.currentThread().isInterrupted())return null;
            Object raw=snapshot.get(DAY+d);if(!(raw instanceof String))continue;
            try{
                date(d);JSONObject row=new JSONObject((String)raw);
                if(meaningful.test(row))return d;
            }catch(JSONException|IllegalArgumentException ignored){
                // Navigation must not repair or modify an existing record.
            }
        }
        return null;
    }

    public static synchronized void ensureDefaults(Context c) {
        // A saved list (including an empty list) already represents this installation's choices.
        // Quiet defaults apply only before the first schedule list exists; updates never rewrite it.
        if(prefs(c).contains(SCHEDULES)) return;
        List<Schedule> defaults=new ArrayList<>();
        defaults.add(new Schedule("med-morning","아침 식후",Schedule.MEDICATION,8,0,false));
        defaults.add(new Schedule("med-evening","저녁 식후",Schedule.MEDICATION,19,0,false));
        defaults.add(new Schedule("mood-noon","오늘의 기분",Schedule.MOOD,12,0,false));
        defaults.add(new Schedule("sleep-morning","수면 기록",Schedule.SLEEP,9,0,false));
        defaults.add(new Schedule("walk-evening","산책 · 햇빛 기록",Schedule.WALK,18,0,false));
        saveSchedules(c,defaults);
    }

    public static synchronized List<Schedule> getSchedules(Context c) {
        ensureDefaults(c);
        try {
            JSONArray arr=new JSONArray(prefs(c).getString(SCHEDULES,"[]"));
            List<Schedule> out=new ArrayList<>();
            for(int i=0;i<arr.length();i++) out.add(Schedule.from(arr.getJSONObject(i)));
            return out;
        } catch(JSONException e) { throw unreadable(); }
    }

    public static synchronized void saveSchedules(Context c,List<Schedule> schedules) {
        if(schedules==null) throw new IllegalArgumentException("알림 목록을 확인해 주세요.");
        JSONArray a=new JSONArray(); Set<String> ids=new HashSet<>();
        try {
            for(Schedule s:schedules) {
                if(s==null || !ids.add(s.id)) throw new IllegalArgumentException("중복된 알림이 있어요.");
                a.put(s.json());
            }
            put(prefs(c),SCHEDULES,a.toString());
        } catch(JSONException e) { throw unreadable(); }
    }
}
