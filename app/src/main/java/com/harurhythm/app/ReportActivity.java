package com.harurhythm.app;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONObject;

public final class ReportActivity extends Activity {
    private static final int CREAM=0xfff7f1e4, PAPER=0xfffffcf4, DARK=0xff33483c, MUTED=0xff516455, SAGE=0xffdbe9d9, GREEN=0xff355b46, EDGE=0xffd9d9c6;
    private final ExecutorService exportWorker=Executors.newSingleThreadExecutor();
    private LocalDate start,end; private ReportData data; private boolean notes, busy;private int preset=7, shown=0;
    private LinearLayout body,details;private Button share;
    @Override public void onCreate(Bundle b){super.onCreate(b);
        getWindow().setStatusBarColor(CREAM);getWindow().setNavigationBarColor(CREAM);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        // Keep the task switcher from exposing a health report. Explicit PDF sharing still works.
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        try{end=LocalDate.parse(b!=null?b.getString("end"):getIntent().getStringExtra("endDate"));}catch(Exception ignored){end=LocalDate.parse(Store.today());}
        try{start=LocalDate.parse(b!=null?b.getString("start"):"");}catch(Exception ignored){start=end.minusDays(6);}
        if(b!=null){notes=b.getBoolean("notes");preset=b.getInt("preset",7);shown=b.getInt("shown",0);}
        render();
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("start",start.toString());b.putString("end",end.toString());b.putBoolean("notes",notes);b.putInt("preset",preset);b.putInt("shown",shown);}
    @Override protected void onDestroy(){exportWorker.shutdown();super.onDestroy();}
    private int dp(float x){return Math.round(x*getResources().getDisplayMetrics().density);}
    private GradientDrawable bg(int col,int rad,boolean stroke){GradientDrawable d=new GradientDrawable();d.setColor(col);d.setCornerRadius(dp(rad));if(stroke)d.setStroke(dp(1),EDGE);return d;}
    private LinearLayout col(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);return v;}
    private LinearLayout row(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.HORIZONTAL);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
    private void marginAdd(LinearLayout container,View v,int bottom){LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-1,-2);l.bottomMargin=dp(bottom);container.addView(v,l);}
    private LinearLayout card(LinearLayout parent){LinearLayout box=col();box.setPadding(dp(18),dp(15),dp(18),dp(14));box.setBackground(bg(PAPER,20,true));marginAdd(parent,box,12);return box;}
    private TextView txt(String t,int sz,int color,boolean bold){TextView f=new TextView(this);f.setText(t);f.setTextSize(sz);f.setTextColor(color);f.setIncludeFontPadding(true);f.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));return f;}
    private Button button(String s,boolean primary,Runnable click){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setGravity(Gravity.CENTER);b.setTextColor(primary?0xffffffff:DARK);b.setTextSize(14);b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(6),dp(6),dp(6),dp(6));b.setStateListAnimator(null);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33477958),bg(primary?GREEN:SAGE,15,false),null));b.setOnClickListener(v->click.run());return b;}
    private void choice(LinearLayout host,String text,boolean picked,Runnable action){Button b=button(text,picked,action);LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(0,-2,1);if(host.getChildCount()>0)l.leftMargin=dp(5);host.addView(b,l);b.setSelected(picked);}
    private void render(){
        data=ReportData.load(this,start,end);LinearLayout outer=col();outer.setBackgroundColor(CREAM);setContentView(outer);
        // Apply real window insets on API 35+ where edge-to-edge is enforced.
        outer.setOnApplyWindowInsetsListener((v,in)->{v.setPadding(in.getSystemWindowInsetLeft(),in.getSystemWindowInsetTop(),in.getSystemWindowInsetRight(),in.getSystemWindowInsetBottom());return in;});
        outer.requestApplyInsets();ScrollView sv=new ScrollView(this);sv.setFillViewport(true);outer.addView(sv,new LinearLayout.LayoutParams(-1,-1));body=col();body.setPadding(dp(16),dp(8),dp(16),dp(24));sv.addView(body);
        LinearLayout bar=row();Button back=button("‹  돌아가기",false,()->finish());bar.addView(back,new LinearLayout.LayoutParams(dp(101),-2));
        TextView tag=txt("하루리듬  /  내 기록",13,MUTED,true);tag.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);bar.addView(tag,new LinearLayout.LayoutParams(0,-2,1));marginAdd(body,bar,14);
        TextView h=txt("나의 리듬 보고서",27,DARK,true);marginAdd(body,h,3);marginAdd(body,txt("쌓인 기록을 한눈에 보고, 진료 때 함께 살펴보세요.",14,MUTED,false),14);
        LinearLayout range=card(body);marginAdd(range,txt("기록을 살펴볼 기간",16,DARK,true),9);
        LinearLayout r=row();for(final int days:new int[]{7,14,30})choice(r,days+"일",preset==days,()->{preset=days;start=end.minusDays(days-1);shown=0;render();});
        choice(r,"직접 선택",preset==0,()->pick(true,start));marginAdd(range,r,8);
        marginAdd(range,txt(ReportData.period(start,end),14,DARK,true),3);
        range.addView(txt("기록 "+data.rows.size()+"일  ·  미기록 "+(data.dayCount-data.rows.size())+"일",13,MUTED,false));
        LinearLayout exp=card(body);marginAdd(exp,txt("진료용 PDF",18,DARK,true),2);
        marginAdd(exp,txt("그래프와 날짜별 원기록을 담아요. 공유 대상을 직접 선택하세요. 받은 앱에는 사본이 남을 수 있어요.",13,MUTED,false),4);
        CheckBox incl=new CheckBox(this);incl.setText("날짜별 메모도 PDF에 포함");incl.setTextSize(14);incl.setTextColor(DARK);incl.setMinHeight(dp(48));incl.setChecked(notes);incl.setButtonTintList(ColorStateList.valueOf(GREEN));incl.setOnCheckedChangeListener((b,v)->notes=v);exp.addView(incl);
        share=button(busy?"PDF 만드는 중…":"진료용 PDF 만들고 공유",true,()->sharePdf());share.setEnabled(!busy&&!data.rows.isEmpty());share.setAlpha(share.isEnabled()?1f:.6f);exp.addView(share,new LinearLayout.LayoutParams(-1,-2));
        if(data.rows.isEmpty()){LinearLayout empty=card(body);empty.addView(txt("이 기간에는 아직 기록이 없어요.",18,DARK,true));empty.addView(txt("다른 기간을 선택하거나 알림에서 첫 기록을 남겨 보세요.",14,MUTED,false));}
        else{
            for(int mode=0;mode<3;mode++)chartCard(mode);
            LinearLayout med=card(body);marginAdd(med,txt("복약 자기기록",18,DARK,true),4);marginAdd(med,txt("복용 "+data.taken+"건   ·   미복용 기록 "+data.skipped+"건",16,GREEN,true),3);med.addView(txt("응답하지 않은 알림은 미복용으로 계산하지 않아요.",13,MUTED,false));
            details=card(body);renderDetails();
        }
        body.addView(txt("평균은 기록한 날만 계산합니다. 이 보고서는 자기기록 요약이며 진단이나 복약 지시가 아닙니다.",12,MUTED,false));
    }
    private void chartCard(int mode){LinearLayout box=card(body);marginAdd(box,txt(ReportChart.HEADINGS[mode],18,DARK,true),4);
        for(int i=0;i<ReportChart.KEYS[mode].length;i++){String k=ReportChart.KEYS[mode][i];String symbol=i==0?"●":i==1?"■":"▲";
            box.addView(txt(symbol+"  "+ReportChart.NAMES[mode][i]+" 평균 "+data.mean(k,mode==0?"점":"분")+"  ·  "+data.count(k)+"일 기록",13,ReportChart.INK[i],true));}
        ReportChart chart=new ReportChart(this,data,mode);box.addView(chart,new LinearLayout.LayoutParams(-1,dp(136)));
        box.addView(txt(mode==0?"기분 1=아주 가라앉음, 3=평소, 5=아주 들뜸. 에너지와 흥미·즐거움은 1=낮음, 5=높음이에요. 미기록 날짜는 선을 잇지 않아요.":"미기록은 0으로 처리하지 않아요.",12,MUTED,false));
    }
    private void renderDetails(){details.removeAllViews();marginAdd(details,txt("날짜별 기록",18,DARK,true),3);
        if(shown==0){details.addView(button("원기록 펼치기",false,()->{shown=10;renderDetails();}));return;}
        int i=0;for(Map.Entry<LocalDate,JSONObject> e:data.rows.descendingMap().entrySet()){
            if(i++>=shown)break;TextView date=txt(e.getKey().toString().replace('-','.'),16,GREEN,true);date.setPadding(0,dp(12),0,dp(5));details.addView(date);
            for(String s:ReportData.dayLines(e.getValue(),true))details.addView(txt(s,13,DARK,false));
        }
        if(shown<data.rows.size())marginAdd(details,button("이전 기록 더 보기",false,()->{shown+=10;renderDetails();}),4);
        details.addView(button("원기록 접기",false,()->{shown=0;renderDetails();}));
    }
    private void pick(boolean first,LocalDate base){
        DatePickerDialog dlg=new DatePickerDialog(this,(p,y,m,d)->{
            LocalDate selected=LocalDate.of(y,m+1,d);
            if(first)pickEnd(selected,end.isBefore(selected)?selected:end);},
            base.getYear(),base.getMonthValue()-1,base.getDayOfMonth());dlg.setTitle("시작 날짜");dlg.show();
    }
    private void pickEnd(LocalDate from,LocalDate base){
        DatePickerDialog dlg=new DatePickerDialog(this,(p,y,m,d)->{LocalDate to=LocalDate.of(y,m+1,d);
            if(to.isBefore(from)){Toast.makeText(this,"마지막 날이 시작 날보다 빨라요.",Toast.LENGTH_LONG).show();return;}
            start=from;end=to;preset=0;shown=0;render();},base.getYear(),base.getMonthValue()-1,base.getDayOfMonth());
        dlg.setTitle("마지막 날짜");dlg.getDatePicker().setMinDate(from.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());dlg.show();
    }
    private void sharePdf(){
        if(busy||data.rows.isEmpty())return;busy=true;share.setText("PDF 만드는 중…");share.setEnabled(false);
        ReportData snapshot=data;boolean include=notes;Context ctx=getApplicationContext();
        exportWorker.execute(()->{try{Uri uri=ReportPdf.build(ctx,snapshot,include);runOnUiThread(()->{
            if(isDestroyed()||isFinishing())return;busy=false;share.setEnabled(!data.rows.isEmpty());share.setText("진료용 PDF 만들고 공유");
            Intent send=new Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM,uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            send.setClipData(ClipData.newRawUri("진료용 기록",uri));
            try{startActivity(Intent.createChooser(send,"진료용 보고서를 공유할 앱"));}catch(ActivityNotFoundException e){Toast.makeText(this,"PDF를 받을 수 있는 앱이 없습니다.",Toast.LENGTH_LONG).show();}
        });}catch(Exception e){runOnUiThread(()->{if(isDestroyed()||isFinishing())return;busy=false;share.setText("진료용 PDF 만들고 공유");share.setEnabled(!data.rows.isEmpty());Toast.makeText(this,"보고서를 생성하지 못했어요. 기기 저장공간을 확인하고 다시 시도해 주세요.",Toast.LENGTH_LONG).show();});}});
    }
}
