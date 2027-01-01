package com.harurhythm.app;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import org.json.JSONObject;

/** A private, browsable field journal. The paper PDF is composed only on explicit share. */
public final class ReportActivity extends Activity {
    // Report pages borrow the village palette, not its game affordances.
    static final int CREAM=0xfffaf7ed, WHITE=0xfffefdf8, INK=0xff28392f, QUIET=0xff506157,
        SAGE=0xffe5ebe0, FOREST=0xff355445, RULE=0xffcdd4c8, PLOT_PAPER=0xfff1f3e9;
    private static final String SHARE="진료용 PDF 미리보기";
    private static final String[] MODES={"마음","수면","활동","복약"};
    private static final int RECORD_TODAY=240;
    private ReportPreview preview;
    private String openingRecordDate;
    private final ExecutorService historyIo=Executors.newSingleThreadExecutor();
    private int historyTicket;
    private Future<?> historyRequest;
    private LocalDate start,end;
    private ReportData data;

    private int preset=7,mode=0,shown=0,scrollY=0;
    private LinearLayout body,details,chartStack;
    private ScrollView scroll;
    private Button share;
    private TextView shareHint;

    @Override public void onCreate(Bundle b){super.onCreate(b);
        Window w=getWindow();w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        w.setStatusBarColor(Color.TRANSPARENT);w.setNavigationBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        LocalDate today=LocalDate.now();
        try{end=LocalDate.parse(b!=null?b.getString("end"):getIntent().getStringExtra("endDate"));}catch(Exception e){end=today;}
        if(end.isAfter(today))end=today;
        try{start=LocalDate.parse(b!=null?b.getString("start"):"");}catch(Exception e){start=end.minusDays(6);}
        if(start.isAfter(end))start=end.minusDays(6);
        if(b!=null){preset=b.getInt("preset",7);shown=b.getInt("shown",0);mode=Math.min(3,Math.max(0,b.getInt("mode",0)));scrollY=b.getInt("y",0);}
        openingRecordDate=b==null?null:b.getString("openingRecordDate");
        load();render();
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("openingRecordDate",openingRecordDate);b.putString("start",start.toString());b.putString("end",end.toString());b.putInt("preset",preset);b.putInt("shown",shown);b.putInt("mode",mode);b.putInt("y",scroll==null?0:scroll.getScrollY());}
    @Override protected void onDestroy(){historyTicket++;historyIo.shutdownNow();if(preview!=null)preview.dismiss();super.onDestroy();}
    private void load(){data=ReportData.load(this,start,end);}
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private boolean roomyText(){return getResources().getConfiguration().fontScale>=1.30f;}
    private boolean narrow(){return getResources().getConfiguration().screenWidthDp<340;}
    private LinearLayout col(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);return v;}
    private LinearLayout row(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.HORIZONTAL);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
    private void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    private void space(LinearLayout p,int value){Space v=new Space(this);v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);p.addView(v,1,dp(value));}
    private void line(LinearLayout p){View v=new View(this);v.setBackgroundColor(RULE);p.addView(v,-1,dp(1));}
    private void weighted(LinearLayout host,View v){host.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
    private GradientDrawable fill(int col,int radius){return fill(col,radius,false);}
    private GradientDrawable fill(int col,int radius,boolean stroke){GradientDrawable d=new GradientDrawable();d.setColor(col);d.setCornerRadius(dp(radius));if(stroke)d.setStroke(dp(1),RULE);return d;}
    private RippleDrawable surface(int col,int radius,boolean outlined){
        android.graphics.drawable.StateListDrawable content=new android.graphics.drawable.StateListDrawable();
        GradientDrawable focused=fill(col,radius,false);focused.setStroke(dp(2),FOREST);
        content.addState(new int[]{android.R.attr.state_focused},focused);
        content.addState(new int[]{}, fill(col,radius,outlined));
        return new RippleDrawable(ColorStateList.valueOf(0x26385a49), content,fill(Color.WHITE,radius));
    }
    private TextView txt(String s,int sz,int color,boolean strong){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(sz);t.setTextColor(color);
        t.setTypeface(Typeface.create(strong?"sans-serif-medium":"sans-serif",Typeface.NORMAL));
        t.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY);t.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);
        t.setTextLocale(Locale.KOREAN);t.setIncludeFontPadding(true);
        return t;
    }
    private void head(LinearLayout p,String title,int sz){
        TextView t=txt(title,sz,INK,true);if(Build.VERSION.SDK_INT>=28)t.setAccessibilityHeading(true);p.addView(t);
    }
    private Button btn(String title,int fg,int bg,int radius,Runnable click){
        Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setTextColor(fg);b.setTextSize(15);b.setGravity(Gravity.CENTER);
        b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setStateListAnimator(null);b.setMinWidth(dp(48));b.setMinimumWidth(dp(48));b.setLetterSpacing(0);
        b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));pad(b,5,5);
        b.setBackground(surface(bg,radius,false));b.setOnClickListener(v->click.run());return b;
    }
    private int textWidth(String label,int sp){
        android.graphics.Paint p=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));p.setTextLocale(Locale.KOREAN);
        p.setTextSize(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,sp,getResources().getDisplayMetrics()));
        return (int)Math.ceil(p.measureText(label));
    }
    private int controlWidth(String label,int sp){return Math.max(dp(48),textWidth(label,sp)+dp(12));}
    private int availableWidth(){
        int px=getResources().getDisplayMetrics().widthPixels,conf=getResources().getConfiguration().screenWidthDp;
        return Math.min(dp(660),conf>0?Math.min(px,dp(conf)):px)-2*dp(narrow()?16:22);
    }
    private boolean fits(String[] labels,int sp,int chrome){int w=dp(chrome);for(String l:labels)w+=controlWidth(l,sp);return w<=availableWidth();}
    private void chip(LinearLayout group,String s,boolean active,String desc,Runnable action){
        Button b=btn(s,active?Color.WHITE:QUIET,active?FOREST:Color.TRANSPARENT,8,action);
        b.setBackground(surface(active?FOREST:Color.TRANSPARENT,8,false));
        b.setTextSize(14);
        b.setSelected(active);b.setContentDescription(desc+(active?", 선택됨":""));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(controlWidth(s,14),-2,1);if(group.getChildCount()>0)lp.setMarginStart(dp(3));group.addView(b,lp);
    }
    private void render(){
        historyTicket++;if(historyRequest!=null)historyRequest.cancel(true);
        LinearLayout outer=col();outer.setBackgroundColor(CREAM);setContentView(outer);
        outer.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});outer.requestApplyInsets();
        LinearLayout top=row();pad(top,8,1);
        ImageButton back=new ImageButton(this);back.setImageDrawable(new HomeGlyph("chevron-left",INK,dp(24)));
        back.setScaleType(ImageView.ScaleType.CENTER);back.setContentDescription("이전 화면");back.setBackground(surface(Color.TRANSPARENT,24,false));
        back.setOnClickListener(v->finish());top.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));
        TextView title=txt("진료 보고서",22,INK,true);
        if(Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);
        weighted(top,title);outer.addView(top);line(outer);
        scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);outer.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        body=col();pad(body,narrow()?16:22,8);
        FrameLayout sheet=new FrameLayout(this);FrameLayout.LayoutParams centered=new FrameLayout.LayoutParams(Math.min(getResources().getDisplayMetrics().widthPixels,dp(660)),-2,Gravity.CENTER_HORIZONTAL);
        sheet.addView(body,centered);scroll.addView(sheet,new ScrollView.LayoutParams(-1,-2));
        space(body,9);head(body,"조회 기간",15);
        space(body,6);
        LinearLayout control=col();control.setBackground(fill(PLOT_PAPER,11));
        pad(control,3,3);
        boolean pairPeriods=!fits(new String[]{"7일","14일","30일","직접 선택"},14,15);
        for(int r=0;r<(pairPeriods?2:1);r++){
            LinearLayout period=row();control.addView(period);
            int[] ns=pairPeriods?(r==0?new int[]{7,14}:new int[]{30,0}):new int[]{7,14,30,0};
            for(final int n:ns)chip(period,n==0?"직접 선택":n+"일",preset==n,n==0?"기간 직접 선택":"최근 "+n+"일",()->{if(n==0)pickStart();else range(end.minusDays(n-1),end,n);});
        }
        body.addView(control);space(body,16);periodLedger();int compactDockPosition=body.getChildCount();
        space(body,13);
        if(data.rows.isEmpty()){
            emptyPeriod();
        }else{
            overview();compactDockPosition=body.getChildCount();
            space(body,18);
            chartStack=col();body.addView(chartStack);renderCharts();space(body,20);line(body);space(body,16);
            details=col();body.addView(details);renderDetails();space(body,12);
            body.addView(txt("직접 남긴 생활 기록이에요. 진단이나 복약 지시가 아니에요.",13,QUIET,false));
        }
        space(body,16);
        LinearLayout dock=col();dock.setBackgroundColor(WHITE);pad(dock,18,8);
        share=btn(SHARE,Color.WHITE,FOREST,12,this::previewPdf);share.setTextSize(16);dock.addView(share);
        shareHint=txt("",13,QUIET,false);shareHint.setGravity(Gravity.CENTER);dock.addView(shareHint);
        if(data.rows.isEmpty()){
            // A disabled export dock is a dead end. The recording/actual recorded range is the only CTA.
        }else if(roomyText()||getResources().getConfiguration().screenHeightDp<510){
            dock.setBackgroundColor(CREAM);pad(dock,0,10);body.addView(dock,compactDockPosition);
        }else{
            line(outer);FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(WHITE);
            frame.addView(dock,new FrameLayout.LayoutParams(Math.min(getResources().getDisplayMetrics().widthPixels,dp(660)),-2,Gravity.CENTER_HORIZONTAL));outer.addView(frame);
        }
        refreshShare();int target=scrollY;scroll.post(()->scroll.scrollTo(0,target));
    }
    private void periodLedger(){
        String dates=ReportData.period(start,end);
        if(roomyText()||narrow()){
            String a=start.format(DateTimeFormatter.ofPattern("yyyy년 M월 d일",Locale.KOREAN));
            if(start.equals(end))dates=a;
            else if(start.getYear()==end.getYear())dates=a+"~"+end.format(DateTimeFormatter.ofPattern(start.getMonth()==end.getMonth()?"d일":"M월 d일",Locale.KOREAN));
        }
        TextView title=txt(dates,19,INK,true);title.setContentDescription("조회 기간 "+ReportData.period(start,end));body.addView(title);space(body,3);
        String coverage="전체 "+data.dayCount+"일 중 "+data.rows.size()+"일 기록";
        String gaps="미기록 "+(data.dayCount-data.rows.size())+"일";
        String join=(roomyText()||narrow())?" · ":"   ·   ";
        if(textWidth(coverage+join+gaps,15)>availableWidth())join="\n";
        body.addView(txt(coverage+join+gaps,15,QUIET,false));
    }
    /** The same local snapshot as the charts and PDF. Never mix the denominators or invent missing values. */
    private void overview(){
        LinearLayout panel=col();panel.setBackground(fill(PLOT_PAPER,12));pad(panel,13,11);body.addView(panel);
        head(panel,"기간 한눈에",15);space(panel,7);
        if(data.measuredDays==0){
            panel.addView(txt("메모만 "+data.noteDays+"일 기록했어요. 점수와 시간 기록은 없어요.",15,QUIET,false));return;
        }
        String mind="mood",mindTitle="평균 기분";
        if(data.count(mind)==0&&data.count("energy")>0){mind="energy";mindTitle="평균 에너지";}
        if(data.count(mind)==0&&data.count("pleasure")>0){mind="pleasure";mindTitle="평균 흥미·즐거움";}
        String key="sleepMinutes",label="평균 수면";
        if(data.count(key)==0&&data.count("walkMinutes")>0){key="walkMinutes";label="평균 산책";}
        if(data.count(key)==0&&data.count("sunlightMinutes")>0){key="sunlightMinutes";label="평균 햇빛 노출";}
        String value=data.mean(key,"분");int n=data.count(key);
        if(n==0&&data.medicationDays>0){label="기록한 복약";n=data.medicationDays;value=n+"일";}
        String mindValue=data.mean(mind,"점");int m=data.count(mind);
        int w1=factWidth(mindTitle,mindValue,m),w2=factWidth(label,value,n);
        // Measure the actual Korean labels/values at the user's font scale. Allow asymmetric
        // columns, but never shrink, truncate, or force arbitrary breaks just to keep two columns.
        boolean stack=w1+w2+dp(49)>availableWidth();
        LinearLayout facts=new LinearLayout(this);facts.setOrientation(stack?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);panel.addView(facts);
        fact(facts,mindTitle,mindValue,m,stack,w1);
        if(stack){space(facts,7);line(facts);space(facts,7);}else{
            View rule=new View(this);rule.setBackgroundColor(RULE);
            LinearLayout.LayoutParams gap=new LinearLayout.LayoutParams(dp(1),-1);gap.setMargins(dp(9),dp(2),dp(11),dp(2));facts.addView(rule,gap);
        }
        fact(facts,label,value,n,stack,w2);
    }
    private int factWidth(String label,String value,int n){
        return dp(2)+Math.max(textWidth(value,19),Math.max(textWidth(label,13),textWidth("기록 "+n+"일",13)));
    }
    private void fact(LinearLayout facts,String label,String value,int n,boolean stack,int minimum){
        LinearLayout item=col();if(stack)facts.addView(item,-1,-2);else facts.addView(item,new LinearLayout.LayoutParams(minimum,-2,1));
        TextView name=txt(label,13,QUIET,true);item.addView(name);
        TextView amount=txt(value,19,INK,true);item.addView(amount);
        String count="전체 "+data.dayCount+"일 중 "+n+"일";
        item.addView(txt("기록 "+n+"일",13,QUIET,false));
        // Android otherwise reads an isolated number without naming its measurement.
        item.setFocusable(true);item.setContentDescription(label+" "+value+", "+count+" 기록");
        for(int i=0;i<item.getChildCount();i++)item.getChildAt(i).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    private void emptyPeriod(){
        line(body);space(body,18);head(body,"이 기간에는 기록이 없어요",20);space(body,6);
        LocalDate now=LocalDate.now();JSONObject today=Store.getDay(this,now.toString());
        if(ReportData.hasContent(today)){
            body.addView(txt("오늘 기록은 이 기간 밖에 있어요. 기록이 있는 최근 7일을 열 수 있어요.",15,QUIET,false));space(body,12);
            body.addView(btn("오늘까지의 기록 보기",Color.WHITE,FOREST,10,()->range(now.minusDays(6),now,7)));
        }else{
            body.addView(txt("기록하지 않은 날은 평균에 넣지 않아요. 원하면 오늘의 기분부터 남길 수 있어요.",15,QUIET,false));space(body,12);
            body.addView(btn("오늘 마음 기록하기",Color.WHITE,FOREST,10,()->{
                openingRecordDate=Store.today();
                Intent i=new Intent(this,QuickLogActivity.class).putExtra("type","MOOD").putExtra("date",openingRecordDate)
                    .putExtra("label","마음 기록").putExtra("scheduleId","manual_mood");
                startActivityForResult(i,RECORD_TODAY);
            }));
            // Keep today's action stable. If an actual older date exists, offer it locally, not
            // another blind range guess. Read stored data off-thread, returning just the date.
            LinearLayout older=col();body.addView(older);int ticket=historyTicket;Context context=getApplicationContext();
            historyRequest=historyIo.submit(()->{
                String found=Store.latestRecordedDate(context,now.minusDays(1).toString(),ReportData::hasContent);
                if(found==null)return;
                LocalDate latest=LocalDate.parse(found);
                runOnUiThread(()->{
                    if(ticket!=historyTicket||isFinishing()||isDestroyed())return;
                    space(older,12);line(older);space(older,12);
                    String date=latest.format(DateTimeFormatter.ofPattern("yyyy년 M월 d일",Locale.KOREAN));
                    older.addView(txt("가장 최근 기록 · "+date,14,QUIET,false));space(older,4);
                    older.addView(btn("최근 기록이 있는 7일 보기",FOREST,SAGE,10,()->range(latest.minusDays(6),latest,7)));
                });
            });
        }
    }
    @Override protected void onActivityResult(int request,int result,Intent i){
        super.onActivityResult(request,result,i);
        if(request!=RECORD_TODAY||openingRecordDate==null)return;
        LocalDate day=LocalDate.parse(openingRecordDate);openingRecordDate=null;
        // QuickLog saves locally; closing an unanswered sheet does not replace the selected range.
        if(!ReportData.hasContent(Store.getDay(this,day.toString())))return;
        if(day.isBefore(start)||day.isAfter(end))range(day.minusDays(6),day,7);
        else{load();render();}
    }
    private void renderCharts(){
        chartStack.removeAllViews();head(chartStack,"기록의 흐름",21);space(chartStack,5);
        LinearLayout rails=col();chartStack.addView(rails);
        boolean split=!fits(MODES,15,0);
        for(int r=0;r<(split?2:1);r++){
            LinearLayout tabs=row();rails.addView(tabs);
            for(int j=0;j<(split?2:4);j++){final int i=split?r*2+j:j;
                LinearLayout slot=col();
                Button b=btn(MODES[i],mode==i?FOREST:QUIET,Color.TRANSPARENT,6,()->{if(mode!=i){mode=i;renderCharts();}});
                b.setTextSize(15);b.setSelected(mode==i);b.setContentDescription(MODES[i]+" 그래프"+(mode==i?", 선택됨":""));
                slot.addView(b);View underline=new View(this);underline.setBackgroundColor(mode==i?FOREST:RULE);
                slot.addView(underline,-1,dp(mode==i?3:1));weighted(tabs,slot);
            }
        }
        space(chartStack,14);
        if(mode==3){medicationChart();return;}
        String[] keys=ReportChart.KEYS[mode];LinearLayout plots=col();
        for(int i=0;i<keys.length;i++){
            String key=keys[i],name=ReportChart.NAMES[mode][i];int n=data.count(key);
            TextView metric=txt(name,17,INK,true);
            TextView val=txt(n==0?"미기록":data.mean(key,mode==0?"점":"분"),19,ReportChart.INK[i],true);
            if(Build.VERSION.SDK_INT>=28)metric.setAccessibilityHeading(true);
            if(roomyText()||narrow()){plots.addView(metric);plots.addView(val);}
            else{LinearLayout stats=row();weighted(stats,metric);stats.addView(val);plots.addView(stats);}
            if(n>0){
                plots.addView(txt("기록한 "+n+"일의 평균 · 미기록 "+(data.dayCount-n)+"일",13,QUIET,false));
                if(mode==0)plots.addView(txt(i==0?"1 가라앉음   /   3 평소   /   5 들뜸":"1 낮음   /   5 높음",13,QUIET,false));
                space(plots,3);ReportChart mini=new ReportChart(this,data,mode,i);
                plots.addView(mini,new LinearLayout.LayoutParams(-1,dp(roomyText()?112:91)));
            }else{plots.addView(txt("이 기간에는 "+name+" 기록이 없어요.",14,QUIET,false));}
            if(i<keys.length-1){space(plots,8);line(plots);space(plots,12);}
        }
        chartStack.addView(plots);space(chartStack,7);
        if(mode==1){
            chartStack.addView(txt("취침 시각 "+data.count("bedHour")+"일   ·   기상 시각 "+data.count("wakeHour")+"일 기록",14,INK,true));space(chartStack,3);
        }
        String explain=mode==0?"":mode==1?"수면 시간은 직접 기록한 값이에요. 날짜별 기록에서 취침·기상 시각을 볼 수 있어요.":"산책 시간과 햇빛 노출은 별도 기록이에요. 직접 남긴 0분만 0으로 표시해요.";
        chartStack.addView(txt((explain+" 빈 날은 선을 잇지 않아요.").trim(),14,QUIET,false));
    }
    private void medicationChart(){
        head(chartStack,"복약 자기기록",17);space(chartStack,3);
        chartStack.addView(txt(data.dayCount+"일 중 "+data.medicationDays+"일에 복약 기록이 있어요.",14,QUIET,false));space(chartStack,12);
        summaryLine("복용으로 기록",data.taken+"건");summaryLine("미복용으로 기록",data.skipped+"건");
        space(chartStack,8);chartStack.addView(txt("복약 기록 없는 날 "+(data.dayCount-data.medicationDays)+"일. 기록하지 않은 날의 복용 여부는 알 수 없어요.",14,QUIET,false));
    }
    private void summaryLine(String label,String value){
        LinearLayout r=row();weighted(r,txt(label,16,INK,false));r.addView(txt(value,18,FOREST,true));pad(r,0,8);chartStack.addView(r);line(chartStack);
    }
    private void renderDetails(){
        details.removeAllViews();head(details,"날짜별 기록",20);space(details,6);
        if(shown==0){details.addView(btn("원기록 펼치기",FOREST,SAGE,12,()->{shown=7;renderDetails();}));return;}
        int seen=0; DateTimeFormatter df=DateTimeFormatter.ofPattern("yyyy년 M월 d일 EEEE",Locale.KOREAN);
        for(Map.Entry<LocalDate,JSONObject> e:data.rows.descendingMap().entrySet()){
            if(seen++>=shown)break;space(details,9);head(details,e.getKey().format(df),16);
            for(String s:ReportData.dayLines(e.getValue(),true)){space(details,3);details.addView(txt(s,14,QUIET,false));}
            space(details,8);line(details);
        }
        if(shown<data.rows.size())details.addView(btn("이전 기록 더 보기",FOREST,SAGE,12,()->{shown+=7;renderDetails();}));
        details.addView(btn("원기록 접기",QUIET,Color.TRANSPARENT,12,()->{shown=0;renderDetails();}));
    }
    private void range(LocalDate a,LocalDate b,int preset){
        // Preview consent is tied to one range and never carried into a new preview.
        if(preview!=null)preview.dismiss();
        start=a;end=b;this.preset=preset;shown=0;scrollY=0;load();render();}
    private long dayMillis(LocalDate d){return d.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();}
    private void pickStart(){
        DatePickerDialog dlg=new DatePickerDialog(this,(p,y,m,d)->{LocalDate a=LocalDate.of(y,m+1,d);pickEnd(a,end.isBefore(a)?a:end);},start.getYear(),start.getMonthValue()-1,start.getDayOfMonth());
        dlg.setTitle("시작 날짜");dlg.getDatePicker().setMaxDate(dayMillis(LocalDate.now()));dlg.show();
    }
    private void pickEnd(LocalDate a,LocalDate b){
        DatePickerDialog dlg=new DatePickerDialog(this,(p,y,m,d)->{LocalDate z=LocalDate.of(y,m+1,d);if(!z.isBefore(a)&&!z.isAfter(LocalDate.now()))range(a,z,0);},b.getYear(),b.getMonthValue()-1,b.getDayOfMonth());
        dlg.setTitle("마지막 날짜");dlg.getDatePicker().setMinDate(dayMillis(a));dlg.getDatePicker().setMaxDate(dayMillis(LocalDate.now()));dlg.show();
    }
    private void refreshShare(){
        if(share==null||shareHint==null)return;
        boolean any=!data.rows.isEmpty();share.setEnabled(any);
        share.setBackground(surface(any?FOREST:SAGE,12,false));share.setTextColor(any?Color.WHITE:QUIET);
        shareHint.setText(any?"개인 메모는 기본으로 빠져요.":"기록이 있는 기간을 골라 주세요.");
    }
    private void previewPdf(){
        if(data.rows.isEmpty()||(preview!=null&&preview.isShowing()))return;
        preview=new ReportPreview(this,data);preview.show();
    }
}
