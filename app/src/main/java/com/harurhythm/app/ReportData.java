package com.harurhythm.app;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

/** Read-only snapshot. An absent value is never a zero or a missed dose. */
final class ReportData {
    static final String[] SCORE_KEYS={"mood","energy","pleasure"};
    static final String[] SCORE_NAMES={"기분","에너지","흥미·즐거움"};
    final LocalDate start,end;
    final long dayCount;
    final NavigableMap<LocalDate,JSONObject> rows=new TreeMap<>();
    int taken, skipped, medicationDays, noteDays, measuredDays;
    ReportData(LocalDate from, LocalDate to, List<JSONObject> source) {
        if (from==null||to==null||from.isAfter(to)) throw new IllegalArgumentException("날짜 범위를 확인해 주세요.");
        start=from; end=to; dayCount=ChronoUnit.DAYS.between(start,end)+1;
        for (JSONObject row:source) {
            if (row==null) continue;
            try {
                LocalDate d=LocalDate.parse(row.optString("date",""));
                if (!d.isBefore(start)&&!d.isAfter(end)&&hasContent(row)) rows.put(d,row);
            } catch (RuntimeException ignored) { }
        }
        for (JSONObject row: rows.values()) {
            if(!note(row).isEmpty())noteDays++;
            if(hasMeasurements(row))measuredDays++;
            JSONArray meds=row.optJSONArray("meds"); if(meds==null)continue;
            boolean recorded=false;
            for(int i=0;i<meds.length();i++) {JSONObject m=meds.optJSONObject(i); if(m==null)continue;
                if("taken".equals(m.optString("status"))){taken++;recorded=true;}
                else if("skipped".equals(m.optString("status"))){skipped++;recorded=true;}}
            if(recorded)medicationDays++;
        }
    }
    static ReportData load(Context c, LocalDate start, LocalDate end) {
        return new ReportData(start,end,Store.getDays(c,start.toString(),end.toString()));
    }
    static boolean hasContent(JSONObject row) { return hasMeasurements(row)||!note(row).isEmpty(); }
    static boolean hasMeasurements(JSONObject row) {
        for(String k:new String[]{"mood","energy","pleasure","sleepMinutes","bedHour","wakeHour","walkMinutes","sunlightMinutes"})
            if(number(row,k)!=null)return true;
        JSONArray m=row.optJSONArray("meds");
        if(m!=null)for(int i=0;i<m.length();i++){
            JSONObject item=m.optJSONObject(i);if(item==null)continue;
            String status=item.optString("status","");
            if("taken".equals(status)||"skipped".equals(status))return true;
        }
        return false;
    }
    /** A separate export snapshot: an excluded note must not reveal even a note-only date. */
    ReportData forExport(boolean includeNotes) {
        if(includeNotes || noteDays==0)return this;
        List<JSONObject> safe=new ArrayList<>();
        for(JSONObject row:rows.values()){
            if(!hasMeasurements(row))continue;
            JSONObject item=new JSONObject();
            for(Iterator<String> it=row.keys();it.hasNext();){
                String k=it.next();if(!k.equals("note")){
                    try{item.put(k,row.opt(k));}catch(org.json.JSONException ex){throw new IllegalStateException("기록을 준비하지 못했어요.",ex);}
                }
            }
            safe.add(item);
        }
        return new ReportData(start,end,safe);
    }
    static String note(JSONObject row) {return row==null||row.isNull("note")?"":row.optString("note","").trim();}
    static Integer number(JSONObject row,String key) {
        if(row==null||row.isNull(key)||!(row.opt(key) instanceof Number))return null;
        Number val=(Number)row.opt(key);int n=val.intValue();
        if(val.doubleValue()!=n||n<0||(key.endsWith("Minutes")&&n>1440))return null;
        if(Arrays.asList(SCORE_KEYS).contains(key)&&(n<1||n>5))return null;
        if((key.endsWith("Hour")&&n>23)||(key.endsWith("Minute")&&n>59))return null;
        return n;
    }
    static String clock(JSONObject row,String prefix) {
        Integer h=number(row,prefix+"Hour"),m=number(row,prefix+"Minute");
        return h==null?"미기록":m==null?h+"시":String.format(Locale.ROOT,"%02d:%02d",h,m);
    }
    static String duration(int n) { return n<60?n+"분":n/60+"시간"+(n%60==0?"":" "+n%60+"분"); }
    static String show(JSONObject row,String k,String unit) {Integer n=number(row,k);return n==null?"미기록":n+unit;}
    static String period(LocalDate a,LocalDate b) {return a.toString().replace('-','.')+" ~ "+b.toString().replace('-','.');}
    static String medLine(JSONObject row) {
        JSONArray meds=row.optJSONArray("meds"); if(meds==null||meds.length()==0)return "미기록";
        ArrayList<String> lines=new ArrayList<>();
        for(int i=0;i<meds.length();i++){
            JSONObject m=meds.optJSONObject(i);if(m==null)continue;
            String s=m.optString("status","");int h=m.optInt("hour",-1);
            String target=row.optString("date",""),actual=m.optString("takenDate",target),when="";
            if(!target.equals(actual))try{
                LocalDate d=LocalDate.parse(actual);when=" "+d.getMonthValue()+"월 "+d.getDayOfMonth()+"일";
            }catch(java.time.DateTimeException ignored){}
            String value="taken".equals(s)?("복용"+when+(h>=0&&h<24?" "+h+"시":"")):"skipped".equals(s)?"미복용":"미기록";
            String label=m.isNull("label")?"복약":m.optString("label","복약").trim();
            lines.add((label.isEmpty()?"복약":label)+" · "+value);
        }
        return lines.isEmpty()?"미기록":String.join("  /  ",lines);
    }
    int count(String key){int n=0;for(JSONObject r:rows.values())if(number(r,key)!=null)n++;return n;}
    String mean(String key,String unit) {
        long sum=0,n=0;for(JSONObject r:rows.values()){Integer v=number(r,key);if(v!=null){sum+=v;n++;}}
        if(n==0)return "미기록";
        if("sleepMinutes".equals(key))return duration((int)Math.round((double)sum/n));
        if("점".equals(unit))return String.format(Locale.KOREAN,"%.1f점",(double)sum/n);
        return Math.round((double)sum/n)+unit;
    }
    static List<String> dayLines(JSONObject row,boolean withNote) {
        ArrayList<String> out=new ArrayList<>();
        out.add("기분 "+show(row,"mood","점")+"  ·  에너지 "+show(row,"energy","점")+"  ·  흥미·즐거움 "+show(row,"pleasure","점"));
        Integer s=number(row,"sleepMinutes");
        out.add("수면 "+(s==null?"미기록":duration(s))+"  ·  취침 "+clock(row,"bed")+"  ·  기상 "+clock(row,"wake"));
        out.add("산책 "+show(row,"walkMinutes","분")+"  ·  햇빛 노출 "+show(row,"sunlightMinutes","분"));
        out.add("복약  "+medLine(row));
        if(withNote&&!note(row).isEmpty())out.add("메모  "+note(row));
        return out;
    }
}
