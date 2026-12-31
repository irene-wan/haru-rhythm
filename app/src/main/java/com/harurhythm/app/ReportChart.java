package com.harurhythm.app;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.json.JSONObject;

/** Reused for the screen and the PDF so the same gap and scale rules always apply. */
final class ReportChart extends View {
    static final int SCORES=0, SLEEP=1, OUTDOOR=2;
    static final int[] INK={0xff406653,0xffad6031,0xff766092};
    static final String[][] KEYS={{"mood","energy","pleasure"},{"sleepMinutes"},{"walkMinutes","sunlightMinutes"}};
    static final String[][] NAMES={{"기분","에너지","흥미·즐거움"},{"수면"},{"산책","햇빛 노출"}};
    static final String[] HEADINGS={"하루의 세 점수","수면 시간","야외 활동"};
    final ReportData data;final int mode; final android.graphics.Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    ReportChart(Context context,ReportData d,int mode){super(context);data=d;this.mode=mode;setContentDescription(accessible(d,mode));setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);}
    static String accessible(ReportData data,int mode){
        StringBuilder s=new StringBuilder(HEADINGS[mode]+" 추이. ");
        for(int i=0;i<KEYS[mode].length;i++){String k=KEYS[mode][i];s.append(NAMES[mode][i]).append(" 기록 ").append(data.count(k)).append("일, 평균 ").append(data.mean(k,mode==SCORES?"점":"분")).append(". ");}
        return s.append("자세한 값은 날짜별 기록에서 확인할 수 있습니다.").toString();
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);float dp=getResources().getDisplayMetrics().density;
        canvas.save();canvas.scale(dp,dp);render(canvas,p,data,mode,getWidth()/dp,getHeight()/dp);canvas.restore();
    }
    static String shortDate(LocalDate d){return d.getMonthValue()+"/"+d.getDayOfMonth();}
    static void render(Canvas c,Paint p,ReportData data,int mode,float w,float h){
        String[] keys=KEYS[mode];
        float left=37,right=w-11,top=12,bottom=h-27; if(right<=left||bottom<=top)return;
        float lo=mode==SCORES?1:0;
        float max=0;boolean any=false;
        for(JSONObject row:data.rows.values())for(String key:keys){Integer v=ReportData.number(row,key);if(v!=null){any=true;max=Math.max(max,mode==SLEEP?v/60f:v);}}
        float hi=mode==SCORES?5:mode==SLEEP?Math.max(4,4*(float)Math.ceil(max/4)):Math.max(20,20*(float)Math.ceil(max/20));
        p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));p.setStyle(Paint.Style.FILL);p.setTextSize(10);p.setTextAlign(Paint.Align.RIGHT);
        for(int i=0;i<=2;i++){
            float f=i/2f,y=bottom-(bottom-top)*f;int val=Math.round(lo+(hi-lo)*f);
            p.setColor(0xffd6ded4);p.setStrokeWidth(.8f);c.drawLine(left,y,right,y,p);
            p.setColor(0xff536057);c.drawText(val+(mode==SCORES?"점":mode==SLEEP?"h":"분"),left-5,y+3,p);
        }
        p.setTextAlign(Paint.Align.LEFT);c.drawText(shortDate(data.start),left,bottom+16,p);
        if(!data.start.equals(data.end)){p.setTextAlign(Paint.Align.RIGHT);c.drawText(shortDate(data.end),right,bottom+16,p);}
        if(!any){p.setTextAlign(Paint.Align.CENTER);p.setTextSize(12);p.setColor(0xff556658);c.drawText("이 기간에 기록이 없어요",(left+right)/2,(top+bottom)/2+4,p);p.setTextAlign(Paint.Align.LEFT);return;}
        // Only join actual consecutive dates; no interpolation through a missing day.
        for(int i=0;i<keys.length;i++){
            float prevX=0,prevY=0; LocalDate prev=null;
            float offset=(i-(keys.length-1)*.5f)*2.2f;
            for(Map.Entry<LocalDate,JSONObject> e:data.rows.entrySet()){
                Integer n=ReportData.number(e.getValue(),keys[i]);if(n==null)continue;
                LocalDate day=e.getKey();long days=ChronoUnit.DAYS.between(data.start,day);
                float x=(data.dayCount==1?(left+right)/2:left+(right-left)*days/(data.dayCount-1))+offset;
                float val=mode==SLEEP?n/60f:n,y=bottom-(val-lo)*(bottom-top)/(hi-lo);
                p.setColor(INK[i]);p.setStrokeWidth(1.6f);p.setStyle(Paint.Style.STROKE);
                if(prev!=null&&ChronoUnit.DAYS.between(prev,day)==1)c.drawLine(prevX,prevY,x,y,p);
                p.setStyle(Paint.Style.FILL);
                if(i==1)c.drawRect(x-2.4f,y-2.4f,x+2.4f,y+2.4f,p);
                else if(i==2){Path path=new Path();path.moveTo(x,y-3);path.lineTo(x+3,y+2.1f);path.lineTo(x-3,y+2.1f);path.close();c.drawPath(path,p);}
                else c.drawCircle(x,y,2.7f,p);
                prev=day;prevX=x;prevY=y;
            }
        }
        p.setTextAlign(Paint.Align.LEFT);
    }
}
