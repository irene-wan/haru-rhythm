package com.harurhythm.app;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.util.TypedValue;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import org.json.JSONObject;

/** Shared coordinate and gap rules, in small multiples on the phone and grouped on A4. */
final class ReportChart extends View {
    static final int SCORES=0,SLEEP=1,OUTDOOR=2;
    static final int[] INK={0xff416651,0xff935a37,0xff785b83};
    static final String[][] KEYS={{"mood","energy","pleasure"},{"sleepMinutes"},{"walkMinutes","sunlightMinutes"}};
    static final String[][] NAMES={{"기분","에너지","흥미·즐거움"},{"수면"},{"산책","햇빛 노출"}};
    static final String[] HEADINGS={"마음의 세 지표","수면 시간","산책과 햇빛"};
    private final ReportData data;private final int mode,series;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
    ReportChart(Context ctx,ReportData data,int mode){this(ctx,data,mode,-1);}
    ReportChart(Context ctx,ReportData data,int mode,int series){super(ctx);this.data=data;this.mode=mode;this.series=series;
        setContentDescription(accessible(data,mode,series));setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);}
    static String accessible(ReportData data,int mode){return accessible(data,mode,-1);}
    static String accessible(ReportData data,int mode,int series){
        StringBuilder s=new StringBuilder();
        for(int i=0;i<KEYS[mode].length;i++)if(series<0||series==i){String key=KEYS[mode][i];int n=data.count(key);
            s.append(NAMES[mode][i]).append(" 그래프. ").append(data.dayCount).append("일 중 ").append(n).append("일 기록. ");
            if(n>0){s.append("평균 ").append(data.mean(key,mode==SCORES?"점":"분")).append(". ");
                String last=null;
                for(Map.Entry<LocalDate,JSONObject> e:data.rows.descendingMap().entrySet()){Integer v=ReportData.number(e.getValue(),key);if(v!=null){last=shortDate(e.getKey())+" "+(mode==SCORES?v+"점":ReportData.duration(v));break;}}
                if(last!=null)s.append("마지막 기록 ").append(last).append(". ");
            }
        }
        return s.append("정확한 날짜별 수치는 원기록에서 확인할 수 있어요.").toString();
    }
    @Override protected void onDraw(Canvas c){super.onDraw(c);float d=getResources().getDisplayMetrics().density;c.save();c.scale(d,d);
        float labelSize=TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,11,getResources().getDisplayMetrics())/d;
        draw(c,p,data,mode,series,getWidth()/d,getHeight()/d,labelSize,true);c.restore();}
    static String shortDate(LocalDate d){return d.getMonthValue()+"/"+d.getDayOfMonth();}
    static void render(Canvas c,Paint p,ReportData data,int mode,float width,float height){draw(c,p,data,mode,-1,width,height,10,false);}
    static void draw(Canvas c,Paint p,ReportData data,int mode,int series,float w,float h){draw(c,p,data,mode,series,w,h,10,false);}
    private static void draw(Canvas c,Paint p,ReportData data,int mode,int series,float w,float h,float labelSize,boolean phone){
        // Canvas labels scale with the system font, and the chart reserves their measured width.
        p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));p.setTextSize(labelSize);p.setTextLocale(java.util.Locale.KOREAN);
        float left=phone?Math.max(35,p.measureText(mode==OUTDOOR?"1440분":mode==SLEEP?"24h":"5점")+9):39;
        final float right=w-9,top=phone?Math.max(11,labelSize*.88f):10,bottom=h-Math.max(24,labelSize+10);if(bottom<=top||right<=left)return;
        float max=0;boolean any=false;String[] keys=KEYS[mode];
        for(JSONObject row:data.rows.values())for(int i=0;i<keys.length;i++){if(series>=0&&i!=series)continue;Integer v=ReportData.number(row,keys[i]);
            if(v!=null){any=true;max=Math.max(max,mode==SLEEP?v/60f:v);}}
        float lo=mode==SCORES?1:0,hi=mode==SCORES?5:mode==SLEEP?Math.max(4,4*(float)Math.ceil(max/4)):Math.max(20,20*(float)Math.ceil(max/20));
        p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));p.setTextLocale(java.util.Locale.KOREAN);p.setTextSize(labelSize);p.setTextAlign(Paint.Align.RIGHT);p.setPathEffect(null);p.setStyle(Paint.Style.FILL);
        for(int i=0;i<=2;i++){float f=i/2f,y=bottom-(bottom-top)*f;int v=Math.round(lo+(hi-lo)*f);
            p.setColor(phone?0xffddd5c5:0xffd9dbcf);p.setStrokeWidth(.8f);
            c.drawLine(left,y,right,y,p);
            p.setColor(phone?0xff66554c:0xff60665e);c.drawText(v+(mode==SCORES?"점":mode==SLEEP?"h":"분"),left-5,y+labelSize*.30f,p);}
        // Date ticks communicate exact sample days. Only actual recording dots convey measured values.
        float span=right-left;
        if(phone&&data.dayCount<=31){
            p.setColor(0xffd4c8b8);p.setStrokeWidth(.8f);
            for(int i=0;i<data.dayCount;i++){
                float x=data.dayCount==1?(left+right)/2:left+span*i/(data.dayCount-1);
                c.drawLine(x,bottom,x,bottom+3,p);
            }
        }
        p.setColor(phone?0xff66554c:0xff60665e);p.setTextAlign(Paint.Align.LEFT);
        float dateY=bottom+labelSize+5;
        String startText=shortDate(data.start),endText=shortDate(data.end);
        if(data.start.equals(data.end)){
            p.setTextAlign(Paint.Align.CENTER);c.drawText(startText,(left+right)/2,dateY,p);
        }else{
            float startWidth=p.measureText(startText),endWidth=p.measureText(endText);
            if(startWidth+endWidth+4<=span){
                c.drawText(startText,left,dateY,p);p.setTextAlign(Paint.Align.RIGHT);c.drawText(endText,right,dateY,p);
                if(phone&&data.dayCount>=5){
                    long mid=(data.dayCount-1)/2;String middleText=shortDate(data.start.plusDays(mid));float middlePoint=left+span*mid/(data.dayCount-1);
                    float half=p.measureText(middleText)/2;
                    if(middlePoint-half>left+startWidth+6&&middlePoint+half<right-endWidth-6){
                        p.setTextAlign(Paint.Align.CENTER);c.drawText(middleText,middlePoint,dateY,p);
                    }
                }
            }
        }
        if(!any){p.setTextAlign(Paint.Align.CENTER);c.drawText("기록 없음",(left+right)/2,(top+bottom)/2,p);p.setTextAlign(Paint.Align.LEFT);return;}
        // No horizontal offset: overlapping marks belong to the same day. No interpolation across gaps.
        for(int i=0;i<keys.length;i++){if(series>=0&&i!=series)continue;
            LocalDate prev=null;float px=0,py=0;
            for(Map.Entry<LocalDate,JSONObject> e:data.rows.entrySet()){
                Integer v=ReportData.number(e.getValue(),keys[i]);if(v==null)continue;
                LocalDate day=e.getKey();float x=data.dayCount==1?(left+right)/2:left+span*ChronoUnit.DAYS.between(data.start,day)/(data.dayCount-1);
                float ax=mode==SLEEP?v/60f:v,y=bottom-(ax-lo)*(bottom-top)/(hi-lo);p.setColor(INK[i]);
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(phone?1.9f:1.6f);p.setStrokeCap(Paint.Cap.ROUND);
                if(prev!=null&&prev.plusDays(1).equals(day))c.drawLine(px,py,x,y,p);
                p.setStyle(Paint.Style.FILL);
                if(i==0){c.drawCircle(x,y,phone?3.4f:3.2f,p);}
                else if(i==1){c.drawRect(x-2.4f,y-2.4f,x+2.4f,y+2.4f,p);}
                else{Path tri=new Path();tri.moveTo(x,y-2.9f);tri.lineTo(x+2.8f,y+2f);tri.lineTo(x-2.8f,y+2f);tri.close();c.drawPath(tri,p);}
                prev=day;px=x;py=y;
            }
        }
        p.setTextAlign(Paint.Align.LEFT);
    }
}
