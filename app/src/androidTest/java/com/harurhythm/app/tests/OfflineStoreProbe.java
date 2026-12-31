package com.harurhythm.app.tests;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.os.Bundle;
import com.harurhythm.app.Schedule;
import com.harurhythm.app.Store;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Arrays;
import java.util.List;

/** Dependency-free device integration probe. Uses only the test package's private data. */
public final class OfflineStoreProbe extends Instrumentation {
    @Override public void onCreate(Bundle arguments) { super.onCreate(arguments); start(); }

    @Override public void onStart() {
        Bundle out=new Bundle();
        try {
            Context c=getContext();
            if(c.getPackageName().equals(getTargetContext().getPackageName()))
                throw new AssertionError("The test needs an isolated instrumentation package.");
            c.getSharedPreferences("haru_diary_v1",Context.MODE_PRIVATE).edit().clear().commit();
            check(Store.getSchedules(c).size()==5,"First launch default reminders");
            Store.saveSchedules(c, Arrays.asList(new Schedule("test-m","테스트","MEDICATION",8,30,false)));
            Store.ensureDefaults(c);
            Schedule s=Store.getSchedules(c).get(0);
            check(Store.getSchedules(c).size()==1 && !s.enabled && s.minute==30,"Preserve customized reminder");
            String testDay="2026-03-01", prior="2026-02-28";
            check(!Store.getDay(c,testDay).has("mood"),"Missing remains missing");
            Store.updateDay(c,testDay,new JSONObject().put("mood",1).put("pleasure",3).put("energy",5));
            Store.updateDay(c,testDay,new JSONObject().put("walkMinutes",0).put("sunlightMinutes",0));
            Store.saveMedication(c,testDay,"test-m","테스트",8,"taken");
            Store.saveMedication(c,testDay,"test-m","테스트",9,"taken");
            Store.saveMedication(c,testDay,"test-e","테스트",-1,"skipped");
            Store.appendNote(c,testDay,"합성 메모 A");
            Store.appendNote(c,testDay,"합성 메모 B");
            JSONObject stored=Store.getDay(c,testDay);
            JSONArray meds=stored.getJSONArray("meds");
            check(stored.getInt("mood")==1 && stored.getInt("walkMinutes")==0,"Partial updates preserve fields and zero");
            check(meds.length()==2 && meds.getJSONObject(0).getInt("hour")==9,"Idempotent medication correction");
            check(!meds.getJSONObject(1).has("hour"),"No invented dose time when skipped");
            check(stored.getString("note").equals("합성 메모 A\n합성 메모 B"),"Append note without overwriting");
            Store.updateDay(c,prior,new JSONObject().put("sleepMinutes",450));
            List<JSONObject> rows=Store.getDays(c,prior,testDay);
            check(rows.size()==2 && prior.equals(rows.get(0).getString("date")),"Inclusive, ordered range");
            check(Store.getDays(c,testDay,testDay).size()==1,"One-day report range");
            boolean invalid=false;
            try { Store.updateDay(c,testDay,new JSONObject().put("mood",17)); }
            catch(IllegalArgumentException e) { invalid=true; }
            check(invalid && Store.getDay(c,testDay).getInt("mood")==1,"Reject invalid scores without damage");
            out.putString("stream","\nOfflineStoreProbe PASS: local record semantics, reminders and date-range queries.\n");
            finish(Activity.RESULT_OK,out);
        } catch(Throwable t) {
            out.putString("stream","\nOfflineStoreProbe FAIL: "+t.getClass().getSimpleName()+": "+t.getMessage()+"\n");
            finish(Activity.RESULT_CANCELED,out);
        }
    }
    private static void check(boolean done,String message) { if(!done) throw new AssertionError(message); }
}
