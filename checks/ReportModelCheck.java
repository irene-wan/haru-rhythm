package com.harurhythm.app;
import java.time.LocalDate;
import java.util.Arrays;
import org.json.JSONArray;
import org.json.JSONObject;

/** Pure snapshot checks on synthetic fixtures only; run with ReportData compiled and a runtime org.json implementation. */
public final class ReportModelCheck {
    static void eq(Object a,Object b){if(!a.equals(b))throw new AssertionError(a+" != "+b);}
    public static void main(String[] args)throws Exception{
        LocalDate s=LocalDate.of(2025,1,1), e=s.plusDays(6);
        JSONObject a=new JSONObject().put("date",s.toString()).put("mood",1).put("walkMinutes",0)
            .put("meds",new JSONArray().put(new JSONObject().put("scheduleId","test-a").put("label","테스트").put("hour",0).put("status","taken")));
        JSONObject b=new JSONObject().put("date",s.plusDays(3).toString()).put("mood",5).put("sleepMinutes",470).put("bedHour",23).put("bedMinute",0)
            .put("wakeHour",7).put("wakeMinute",10).put("note","합성 테스트 메모").put("meds",new JSONArray().put(new JSONObject().put("status","skipped")));
        JSONObject empty=new JSONObject().put("date",s.plusDays(1).toString());
        JSONObject out=new JSONObject().put("date",e.plusDays(1).toString()).put("energy",5);
        ReportData d=new ReportData(s,e,Arrays.asList(b,a,empty,out));
        eq(d.rows.size(),2);eq(d.dayCount,7L);eq(d.rows.firstKey(),s);eq(d.mean("mood","점"),"3.0점");eq(d.count("mood"),2);
        eq(d.mean("walkMinutes","분"),"0분");eq(d.count("energy"),0);eq(d.mean("energy","점"),"미기록");
        eq(d.mean("sleepMinutes","분"),"7시간 50분");eq(d.taken,1);eq(d.skipped,1);eq(ReportData.clock(b,"wake"),"07:10");
        eq(ReportData.dayLines(b,true).toString().contains("합성 테스트 메모"),true);
        eq(ReportData.dayLines(b,false).toString().contains("합성 테스트 메모"),false);
        eq(ReportData.medLine(a).contains("0시"),true);eq(ReportData.medLine(b).contains("미복용"),true);
        System.out.println("Report snapshot, gap, mean, midnight and export-note checks passed.");
    }
}
