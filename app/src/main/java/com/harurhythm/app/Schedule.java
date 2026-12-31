package com.harurhythm.app;

import org.json.JSONException;
import org.json.JSONObject;

/** One recurring local reminder. The id remains stable when the user renames or retimes it. */
public final class Schedule {
    public static final String MEDICATION="MEDICATION", MOOD="MOOD", SLEEP="SLEEP", WALK="WALK";
    public String id;
    public String label;
    public String type;
    public int hour;
    public int minute;
    public boolean enabled;

    public Schedule(String id, String label, String type, int hour, int minute, boolean enabled) {
        this.id = id;
        this.label = label;
        this.type = type;
        this.hour = hour;
        this.minute = minute;
        this.enabled = enabled;
        check();
    }

    void check() {
        if (id == null || id.trim().isEmpty() || id.length()>160) throw new IllegalArgumentException("잘못된 알림 식별자");
        if (label == null || label.trim().isEmpty()) throw new IllegalArgumentException("알림 이름을 입력해 주세요.");
        if (!MEDICATION.equals(type) && !MOOD.equals(type) && !SLEEP.equals(type) && !WALK.equals(type))
            throw new IllegalArgumentException("알림 종류를 확인해 주세요.");
        if (hour<0 || hour>23 || minute<0 || minute>59) throw new IllegalArgumentException("알림 시간을 확인해 주세요.");
    }

    JSONObject json() throws JSONException {
        check();
        return new JSONObject().put("id",id).put("label",label).put("type",type)
                .put("hour",hour).put("minute",minute).put("enabled",enabled);
    }

    static Schedule from(JSONObject o) throws JSONException {
        return new Schedule(o.getString("id"), o.getString("label"), o.getString("type"),
                o.getInt("hour"), o.getInt("minute"), o.getBoolean("enabled"));
    }
}
