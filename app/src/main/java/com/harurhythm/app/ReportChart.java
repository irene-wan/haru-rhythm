package com.harurhythm.app;

import android.content.Context;
import android.graphics.*;
import android.view.View;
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
        draw(c,p,data,mode,series,getWidth()/d,getHeight()/d);c.restore();}
    static String shortDate(LocalDate d){return d.getMonthValue()+"/"+d.getDayOfMonth();}
    static void render(Canvas c,Paint p,ReportData data,int mode,float width,float height){draw(c,p,data,mode,-1,width,height);}
    static void draw(Canvas c,Paint p,ReportData data,int mode,int series,float w,float h){
        final float left=39,right=w-12,top=10,bottom=h-24;if(bottom<=top||right<=left)return;
        float max=0;boolean any=false;String[] keys=KEYS[mode];
        for(JSONObject row:data.rows.values())for(int i=0;i<keys.length;i++){if(series>=0&&i!=series)continue;Integer v=ReportData.number(row,keys[i]);
            if(v!=null){any=true;max=Math.max(max,mode==SLEEP?v/60f:v);}}
        float lo=mode==SCORES?1:0,hi=mode==SCORES?5:mode==SLEEP?Math.max(4,4*(float)Math.ceil(max/4)):Math.max(20,20*(float)Math.ceil(max/20));
        p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));p.setTextLocale(java.util.Locale.KOREAN);p.setTextSize(10);p.setTextAlign(Paint.Align.RIGHT);p.setPathEffect(null);p.setStyle(Paint.Style.FILL);
        for(int i=0;i<=2;i++){float f=i/2f,y=bottom-(bottom-top)*f;int v=Math.round(lo+(hi-lo)*f);
            p.setColor(0xffd9dbcf);p.setStrokeWidth(.8f);c.drawLine(left,y,right,y,p);
            p.setColor(0xff60665e);c.drawText(v+(mode==SCORES?"점":mode==SLEEP?"h":"분"),left-5,y+3,p);}
        p.setTextAlign(Paint.Align.LEFT);c.drawText(shortDate(data.start),left,bottom+16,p);
        if(!data.start.equals(data.end)){p.setTextAlign(Paint.Align.RIGHT);c.drawText(shortDate(data.end),right,bottom+16,p);}
        if(!any){p.setTextAlign(Paint.Align.CENTER);c.drawText("기록 없음",(left+right)/2,(top+bottom)/2,p);p.setTextAlign(Paint.Align.LEFT);return;}
        float span=right-left;
        // No horizontal offset: overlapping marks belong to the same day. No interpolation across gaps.
        for(int i=0;i<keys.length;i++){if(series>=0&&i!=series)continue;
            LocalDate prev=null;float px=0,py=0;
            for(Map.Entry<LocalDate,JSONObject> e:data.rows.entrySet()){
                Integer v=ReportData.number(e.getValue(),keys[i]);if(v==null)continue;
                LocalDate day=e.getKey();float x=data.dayCount==1?(left+right)/2:left+span*ChronoUnit.DAYS.between(data.start,day)/(data.dayCount-1);
                float ax=mode==SLEEP?v/60f:v,y=bottom-(ax-lo)*(bottom-top)/(hi-lo);p.setColor(INK[i]);
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.6f);p.setStrokeCap(Paint.Cap.ROUND);
                if(prev!=null&&prev.plusDays(1).equals(day))c.drawLine(px,py,x,y,p);
                p.setStyle(Paint.Style.FILL);
                if(i==0){c.drawCircle(x,y,3.2f,p);}
                else if(i==1){c.drawRect(x-2.4f,y-2.4f,x+2.4f,y+2.4f,p);}
                else{Path tri=new Path();tri.moveTo(x,y-2.9f);tri.lineTo(x+2.8f,y+2f);tri.lineTo(x-2.8f,y+2f);tri.close();c.drawPath(tri,p);}
                prev=day;px=x;py=y;
            }
        }
        p.setTextAlign(Paint.Align.LEFT);
    }
}
