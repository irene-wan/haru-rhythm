package com.harurhythm.app;

import android.content.Context;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import java.io.*;
import java.time.LocalDate;
import java.util.*;
import org.json.JSONObject;

/** A local A4 document. No WebView, network renderer, external storage or upload. */
final class ReportPdf {
    static final int W=595,H=842,L=40,R=555,TOP=78,BOT=792;
    static final int DARK=0xff25392e, MUTED=0xff4e5f53, GREEN=0xff37684d;
    final PdfDocument doc;final ReportData data;final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
    PdfDocument.Page page;Canvas c;int index;float y;String section="";
    ReportPdf(PdfDocument doc,ReportData d){this.doc=doc;data=d;}
    static Uri build(Context c,ReportData data,boolean notes)throws IOException{
        File dir=ReportProvider.directory(c);if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("임시 파일을 만들 수 없습니다.");
        File[] old=dir.listFiles();if(old!=null)for(File x:old)if(x.isFile()&&System.currentTimeMillis()-x.lastModified()>24L*3600*1000)x.delete();
        String id=UUID.randomUUID().toString();File target=new File(dir,id+".pdf"),stage=new File(dir,id+".part");
        PdfDocument d=new PdfDocument();
        try{
            ReportPdf out=new ReportPdf(d,data.forExport(notes));
            try{out.write(notes);}finally{if(out.page!=null)out.finish();}
            try(OutputStream stream=new BufferedOutputStream(new FileOutputStream(stage))){d.writeTo(stream);}
            if(!stage.renameTo(target))throw new IOException("보고서를 저장하지 못했습니다.");
        }finally{try{d.close();}finally{stage.delete();}}
        return new Uri.Builder().scheme("content").authority(c.getPackageName()+".reports").appendPath("pdf").appendPath(target.getName()).build();
    }
    void style(int color,float size,boolean bold){
        p.setStyle(Paint.Style.FILL);p.setColor(color);p.setTextAlign(Paint.Align.LEFT);p.setTextSize(size);
        p.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));p.setTextLocale(Locale.KOREAN);
    }
    void start(String s){if(page!=null)finish();section=s;page=doc.startPage(new PdfDocument.PageInfo.Builder(W,H,++index).create());c=page.getCanvas();c.drawColor(0xffffffff);
        style(GREEN,12,true);c.drawText("하루리듬  /  진료 참고용 자기기록",L,37,p);
        style(MUTED,10,false);p.setTextAlign(Paint.Align.RIGHT);c.drawText(section,R,37,p);p.setTextAlign(Paint.Align.LEFT);
        p.setColor(0xffbbcbbd);p.setStrokeWidth(1);c.drawLine(L,48,R,48,p);y=TOP;
    }
    void finish(){style(MUTED,9,false);c.drawText("자가 기록 · 의료진과의 대화 보조용 · 진단 또는 복약 지시가 아닙니다.",L,H-29,p);
        p.setTextAlign(Paint.Align.RIGHT);c.drawText(index+"",R,H-29,p);p.setTextAlign(Paint.Align.LEFT);doc.finishPage(page);page=null;c=null;}
    void room(float n){if(y+n>BOT)start(section);}
    void line(String text,float size,boolean bold,int color){
        float step=size*1.52f;
        for(String para:text.replace('\r',' ').split("\n",-1)){
            String rest=para;
            do{room(step);style(color,size,bold);
                int len=rest.isEmpty()?0:p.breakText(rest,true,R-L,null); if(!rest.isEmpty()&&len<=0)len=1;
                if(len<rest.length()&&len>1&&Character.isHighSurrogate(rest.charAt(len-1)))len--;
                if(len<rest.length()&&len>8){int cut=rest.lastIndexOf(' ',len-1);if(cut>len/2)len=cut+1;}
                c.drawText(rest.substring(0,len).trim(),L,y,p);y+=step;rest=rest.substring(len);
            }while(!rest.isEmpty());
        }
    }
    void write(boolean notes){
        start("기간 요약");line("생활 리듬 · 진료 요약",23,true,DARK);
        line(ReportData.period(data.start,data.end)+"  ·  생성 "+java.time.ZonedDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm (z)",Locale.KOREAN)),12,false,MUTED);
        line("선택 "+data.dayCount+"일 중 기록 "+data.rows.size()+"일  ·  기록 없음 "+(data.dayCount-data.rows.size())+"일",12,true,GREEN);
        line("평균은 해당 항목을 기록한 날만 반영합니다. 빈 값은 0점이나 미복용이 아닙니다.",10,false,MUTED); y+=2;
        line("기분: 1 아주 가라앉음 · 3 평소 · 5 아주 들뜸. 에너지와 흥미·즐거움은 1 낮음~5 높음.",10,false,MUTED);
        for(int i=0;i<3;i++){
            String k=ReportData.SCORE_KEYS[i];line(ReportData.SCORE_NAMES[i]+" 평균 "+data.mean(k,"점")+"  ("+data.count(k)+"일 기록, 1~5점 자기평가)",10,false,DARK);
        }
        line("수면 평균 "+data.mean("sleepMinutes","분")+" ("+data.count("sleepMinutes")+"일)   ·   산책 평균 "+data.mean("walkMinutes","분")+" ("+data.count("walkMinutes")+"일)   ·   햇빛 노출 평균 "+data.mean("sunlightMinutes","분")+" ("+data.count("sunlightMinutes")+"일)",10,false,DARK);
        line("복약: 복용 "+data.taken+"건 · 미복용 기록 "+data.skipped+"건 · 복약 기록이 있는 날 "+data.medicationDays+"/"+data.dayCount+"일",10,false,DARK);
        line("기록하지 않은 날의 복용 여부는 알 수 없습니다. 계획된 약 횟수 또는 복약 이행률이 아닙니다.",10,false,MUTED);
        line("개인 메모 "+(notes?"포함":"제외")+"  ·  시각은 기기 현지 시각이며 복용 시각은 시간 단위입니다.",10,false,MUTED); y+=8;
        for(int m=0;m<3;m++){int height=96;room(height+44);
            line(ReportChart.HEADINGS[m],13,true,DARK);
            float x=L;
            for(int i=0;i<ReportChart.NAMES[m].length;i++){
                String t=(i==0?"●  ":i==1?"■  ":"▲  ")+ReportChart.NAMES[m][i];style(ReportChart.INK[i],9,true);c.drawText(t,x,y,p);x+=p.measureText(t)+24;
            }
            y+=7;c.save();c.translate(L,y);ReportChart.render(c,p,data,m,R-L,height);c.restore();y+=height+8;
        }
        line("날짜 사이가 비어 있으면 그 항목은 미기록입니다. 수면·활동 시간은 자기보고값입니다.",9,false,MUTED);
        start("날짜별 상세");
        line("날짜별 상세 기록",18,true,DARK);line(ReportData.period(data.start,data.end),11,false,MUTED);
        line("미기록은 기록이 없다는 뜻입니다. 같은 날 취침과 기상 시각의 차이를 수면으로 가정하지 않습니다.",10,false,MUTED);
        line("복약은 예정 기록일 기준이며, 다음 날 복용한 경우 실제 복용일을 함께 표시합니다.",10,false,MUTED);y+=8;
        LocalDate cursor=data.start;
        for(Map.Entry<LocalDate,JSONObject> entry:data.rows.entrySet()){
            LocalDate date=entry.getKey();
            if(cursor.isBefore(date))gap(cursor,date.minusDays(1));
            room(96);style(0xffd6dfd7,10,false);c.drawLine(L,y-8,R,y-8,p); y+=7;
            line(date.toString().replace('-','.'),13,true,GREEN);
            for(String s:ReportData.dayLines(entry.getValue(),notes))line(s,10,false,DARK); y+=12;
            cursor=date.plusDays(1);
        }
        if(!cursor.isAfter(data.end))gap(cursor,data.end);
    }
    void gap(LocalDate from,LocalDate to){room(35);line((from.equals(to)?from.toString():ReportData.period(from,to))+"  ·  기록 없음",10,false,MUTED);y+=8;}
}
