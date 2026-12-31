package com.harurhythm.app;

import java.time.LocalDate;
import java.util.*;
import org.json.*;

/** Standalone regression for missing values, per-day vs per-dose counts, and opt-in-only notes. */
public final class ReportPrivacyCheck {
    public static void main(String[] args)throws Exception {
        LocalDate a=LocalDate.of(2025,1,9),b=a.plusDays(3);
        JSONObject note=new JSONObject().put("date",a.toString()).put("note","note-only fixture");
        JSONObject both=new JSONObject().put("date",a.plusDays(1).toString()).put("walkMinutes",0).put("note","private fixture").put("meds",new JSONArray()
            .put(new JSONObject().put("status","taken").put("hour",0)).put(new JSONObject().put("status","skipped")));
        JSONObject invalid=new JSONObject().put("date",a.plusDays(2).toString()).put("mood",2.5).put("walkMinutes",1441);
        ReportData d=new ReportData(a,b,Arrays.asList(note,both,invalid));check(d.rows.size()==2 && d.noteDays==2 && d.measuredDays==1,"raw counts");
        check(d.medicationDays==1 && d.taken==1 && d.skipped==1 && d.dayCount==4,"medication totals vs days");
        ReportData safe=d.forExport(false);check(safe.rows.size()==1 && safe.noteDays==0,"redact note-only date");
        check(!safe.rows.firstEntry().getValue().has("note") && safe.mean("walkMinutes","분").equals("0분"),"redact notes but retain recorded zero");
        check(d.rows.firstEntry().getValue().has("note") && d.forExport(true).rows.size()==2,"source not modified");
        System.out.println("Validated 5 report coverage, redaction and missing-value checks.");
    }
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
}
