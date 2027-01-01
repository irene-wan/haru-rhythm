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
        start("기간 요약");
        line("생활 리듬 보고서",24,true,DARK);
        line(ReportData.period(data.start,data.end),15,true,DARK);
        y+=6;
        line("선택 "+data.dayCount+"일 중 기록 "+data.rows.size()+"일    ·    미기록 "+(data.dayCount-data.rows.size())+"일",12,true,GREEN);
        line("직접 기록한 항목만 집계했습니다. 빈 날은 평균에 넣지 않으며, 미복용으로 간주하지 않습니다.",10,false,MUTED);
        line("개인 메모 "+(notes?"포함":"제외")+"    ·    생성 "+java.time.ZonedDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm (z)",Locale.KOREAN)),10,false,MUTED);
        y+=10;line("기간별 요약",15,true,DARK);y+=3;
        table("항목","기록일 평균","기록한 날","미기록",true);
        for(int m=0;m<3;m++)for(int i=0;i<ReportChart.KEYS[m].length;i++){
            String k=ReportChart.KEYS[m][i];int n=data.count(k);
            table(ReportChart.NAMES[m][i],data.mean(k,m==0?"점":"분"),n+"일",(data.dayCount-n)+"일",false);
        }
        y+=8;
        line("복약 자기기록",15,true,DARK);
        line("복용 "+data.taken+"건    ·    미복용으로 기록 "+data.skipped+"건    ·    복약 기록일 "+data.medicationDays+"일 / "+data.dayCount+"일",11,false,DARK);
        line("기록 건수는 처방 횟수나 복약 이행률이 아닙니다. 약별 시각은 날짜별 상세에 제시합니다.",10,false,MUTED);
        y+=10;line("마음의 변화",15,true,DARK);
        line("기분: 1 가라앉음, 3 평소, 5 들뜸. 에너지와 흥미·즐거움: 1 낮음에서 5 높음.",10,false,MUTED);
        for(int i=0;i<3;i++)plot(ReportChart.SCORES,i,64);
        if(data.count("sleepMinutes")+data.count("walkMinutes")+data.count("sunlightMinutes")>0){
            start("수면과 활동");line("수면과 활동",21,true,DARK);line(ReportData.period(data.start,data.end),12,false,MUTED);
            line("시간은 직접 남긴 값입니다. 0분과 빈 날은 다르며, 기록하지 않은 날에는 선을 잇지 않습니다.",10,false,MUTED);y+=10;
            for(int m=1;m<=2;m++)for(int i=0;i<ReportChart.KEYS[m].length;i++)plot(m,i,105);
        }
        start("날짜별 상세");line("날짜별 상세 기록",20,true,DARK);line(ReportData.period(data.start,data.end),11,false,MUTED);
        line("미기록은 기록이 없다는 뜻입니다. 시각은 기기 현지 시각이며 복약은 시간 단위입니다.",10,false,MUTED);
        line("수면 시간은 취침과 기상 시각의 차이로 추정하지 않습니다.",10,false,MUTED);y+=8;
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
    private void table(String label,String average,String present,String absent,boolean header){
        room(24);style(header?GREEN:DARK,header?10:11,header);c.drawText(label,L,y,p);
        float[] right={L+276,L+386,R-3};String[] v={average,present,absent};
        p.setTextAlign(Paint.Align.RIGHT);for(int i=0;i<v.length;i++)c.drawText(v[i],right[i],y,p);p.setTextAlign(Paint.Align.LEFT);
        p.setColor(header?0xff9daf9f:0xffdfe5de);p.setStrokeWidth(header?1.1f:.6f);c.drawLine(L,y+6,R,y+6,p);y+=23;
    }
    private void plot(int m,int i,int height){
        String label=ReportChart.NAMES[m][i];int n=data.count(ReportChart.KEYS[m][i]);
        if(n==0){line(label+"  ·  미기록",10,false,MUTED);return;}
        room(height+26);line(label+"  ·  "+n+"일 기록",11,true,DARK);
        c.save();c.translate(L,y-4);ReportChart.draw(c,p,data,m,i,R-L,height);c.restore();y+=height+7;
    }
    void gap(LocalDate from,LocalDate to){room(35);line((from.equals(to)?from.toString():ReportData.period(from,to))+"  ·  기록 없음",10,false,MUTED);y+=8;}
}

