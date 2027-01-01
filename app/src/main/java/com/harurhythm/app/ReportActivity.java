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
    // The report is a leaf from the forest journal, not a second visual identity.
    private static final int CREAM=HomeUi.PAPER, WHITE=HomeUi.CARD, INK=HomeUi.INK, QUIET=HomeUi.QUIET,
        SAGE=HomeUi.SAGE, FOREST=HomeUi.LEAF, RULE=0xffd9d1bf, COCOA=0xff66554c,
        PLOT_PAPER=0xfff5f1e4, LILAC=HomeUi.LILAC, PLUM=HomeUi.PLUM;
    private static final String SHARE="진료용 PDF 만들고 공유";
    private static final String[] MODES={"마음","수면","산책·햇빛"};
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private LocalDate start,end;
    private ReportData data;
    private boolean notes,busy;
    private int preset=7,mode=0,shown=0,scrollY=0;
    private LinearLayout body,details,chartStack;
    private ScrollView scroll;
    private Button share;
    private TextView shareHint;
    private String periodKey="";
    @Override public void onCreate(Bundle b){super.onCreate(b);
        Window w=getWindow();w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        w.setStatusBarColor(Color.TRANSPARENT);w.setNavigationBarColor(Color.TRANSPARENT);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        LocalDate today=LocalDate.now();
        try{end=LocalDate.parse(b!=null?b.getString("end"):getIntent().getStringExtra("endDate"));}catch(Exception e){end=today;}
        if(end.isAfter(today))end=today;
        try{start=LocalDate.parse(b!=null?b.getString("start"):"");}catch(Exception e){start=end.minusDays(6);}
        if(start.isAfter(end))start=end.minusDays(6);
        if(b!=null){notes=b.getBoolean("notes");preset=b.getInt("preset",7);shown=b.getInt("shown",0);mode=Math.min(2,Math.max(0,b.getInt("mode",0)));scrollY=b.getInt("y",0);}
        load();render();
    }
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putString("start",start.toString());b.putString("end",end.toString());b.putBoolean("notes",notes);b.putInt("preset",preset);b.putInt("shown",shown);b.putInt("mode",mode);b.putInt("y",scroll==null?0:scroll.getScrollY());}
    @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}
    private void load(){periodKey=start+"/"+end;data=ReportData.load(this,start,end);}
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private boolean roomyText(){return getResources().getConfiguration().fontScale>=1.35f;}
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
    private void chip(LinearLayout group,String s,boolean active,String desc,Runnable action){
        Button b=btn(s,active?FOREST:QUIET,active?SAGE:WHITE,10,action);
        b.setBackground(surface(active?SAGE:WHITE,10,!active));
        b.setTextSize(14);
        b.setSelected(active);b.setContentDescription(desc+(active?", 선택됨":""));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(group.getChildCount()>0)lp.setMarginStart(dp(8));group.addView(b,lp);
    }
    private void render(){
        LinearLayout outer=col();outer.setBackgroundColor(CREAM);setContentView(outer);
        outer.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});outer.requestApplyInsets();
        LinearLayout top=row();pad(top,12,2);
        ImageButton back=new ImageButton(this);back.setImageDrawable(new HomeGlyph("chevron-left",COCOA,dp(24)));
        back.setScaleType(ImageView.ScaleType.CENTER);back.setContentDescription("이전 화면");back.setBackground(surface(Color.TRANSPARENT,24,false));
        back.setOnClickListener(v->finish());top.addView(back,new LinearLayout.LayoutParams(dp(48),dp(48)));
        TextView brand=txt("하루리듬",15,INK,true);brand.setGravity(Gravity.CENTER);weighted(top,brand);
        View opposing=new View(this);opposing.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);top.addView(opposing,dp(48),1);
        outer.addView(top);
        scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);outer.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        body=col();pad(body,narrow()?16:22,8);
        FrameLayout sheet=new FrameLayout(this);FrameLayout.LayoutParams centered=new FrameLayout.LayoutParams(Math.min(getResources().getDisplayMetrics().widthPixels,dp(660)),-2,Gravity.CENTER_HORIZONTAL);
        sheet.addView(body,centered);scroll.addView(sheet,new ScrollView.LayoutParams(-1,-2));
        LinearLayout hero=row();
        TextView title=txt("나의 리듬 보고서",28,COCOA,true);HaruTypography.apply(title,roomyText()?29:34);
        if(Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);weighted(hero,title);
        if(!roomyText()){ImageView companion=new ImageView(this);companion.setImageResource(R.drawable.hr_sheet_cat);companion.setScaleType(ImageView.ScaleType.FIT_CENTER);
            companion.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            hero.addView(companion,dp(56),dp(56));}
        body.addView(hero);space(body,1);
        body.addView(txt("진료 전에 날짜별 기록과 그래프를 펼쳐 봐요.",14,QUIET,false));space(body,20);
        LinearLayout period=row();
        for(final int n:new int[]{7,14,30})chip(period,n+"일",preset==n,"최근 "+n+"일",()->{if(!busy)range(end.minusDays(n-1),end,n);});
        chip(period,"직접",preset==0,"기간 직접 선택",()->{if(!busy)pickStart();});body.addView(period);
        space(body,14);periodLedger();int dockAfterPeriod=body.getChildCount();
        space(body,22);
        if(data.rows.isEmpty()){
            head(body,"아직 펼칠 기록이 없어요",20);space(body,4);
            body.addView(txt("다른 기간을 골라 보세요. 날짜가 비어 있어도 괜찮아요.",15,QUIET,false));
        }else{
            chartStack=col();body.addView(chartStack);renderCharts();space(body,22);line(body);space(body,18);
            head(body,"복약 자기기록",20);space(body,4);
            body.addView(txt(data.dayCount+"일 중 "+data.medicationDays+"일에 복약 기록이 있어요.",14,QUIET,false));space(body,9);
            body.addView(txt("복용 "+data.taken+"건    /    미복용 기록 "+data.skipped+"건",16,INK,true));space(body,4);
            body.addView(txt("복약 기록 없는 날 "+(data.dayCount-data.medicationDays)+"일. 기록하지 않은 날의 복용 여부는 알 수 없어요.",13,QUIET,false));space(body,20);
            line(body);space(body,14);details=col();body.addView(details);renderDetails();space(body,12);
            body.addView(txt("복약 날짜는 예정 기록일 기준이에요. 다음 날 복용한 경우 실제 복용일도 표시해요.",12,QUIET,false));
            body.addView(txt("수치는 기록을 되돌아보기 위한 것이며 진단이나 복약 지시가 아니에요.",12,QUIET,false));
        }
        space(body,14);
        LinearLayout dock=col();dock.setBackgroundColor(WHITE);pad(dock,18,8);
        if(data.noteDays>0){
            CheckBox include=new CheckBox(this);include.setText("개인 메모도 PDF에 포함");include.setTextSize(14);include.setMinHeight(dp(48));include.setTextColor(INK);include.setButtonTintList(ColorStateList.valueOf(FOREST));include.setChecked(notes);
            include.setOnCheckedChangeListener((v,yes)->{notes=yes;refreshShare();});dock.addView(include);
        }
        share=btn(SHARE,Color.WHITE,FOREST,14,this::sharePdf);share.setTextSize(16);dock.addView(share);
        share.setContentDescription("진료용 PDF 만들고 공유");
        shareHint=txt("",12,QUIET,false);shareHint.setGravity(Gravity.CENTER);dock.addView(shareHint);
        // At large font sizes or in landscape, keep the entire journal scrollable.
        if(roomyText()||getResources().getConfiguration().screenHeightDp<510){
            dock.setBackgroundColor(CREAM);pad(dock,0,10);body.addView(dock,dockAfterPeriod);
        }else{
            line(outer);
            FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(WHITE);
            frame.addView(dock,new FrameLayout.LayoutParams(Math.min(getResources().getDisplayMetrics().widthPixels,dp(660)),-2,Gravity.CENTER_HORIZONTAL));outer.addView(frame);
        }
        refreshShare();int target=scrollY;scroll.post(()->scroll.scrollTo(0,target));
    }
    private void periodLedger(){
        // Calendar paper, not a progress meter. Filled circles mean an entry exists, not a good day.
        LinearLayout leaf=col();leaf.setBackground(fill(PLOT_PAPER,12,true));pad(leaf,12,10);
        TextView title=txt(ReportData.period(start,end),16,COCOA,true);leaf.addView(title);space(leaf,3);
        leaf.addView(txt("전체 "+data.dayCount+"일 중 "+data.rows.size()+"일 기록",14,QUIET,false));
        if(data.count("mood")>0 || data.count("sleepMinutes")>0){
            space(leaf,5);
            leaf.addView(txt("평균 기분 "+data.mean("mood","점")+" ("+data.count("mood")+"일)\n평균 수면 "+data.mean("sleepMinutes","분")+" ("+data.count("sleepMinutes")+"일)",14,INK,false));
        }
        if(data.dayCount<=31){
            space(leaf,8);LinearLayout marks=row();marks.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            for(LocalDate d=start;!d.isAfter(end);d=d.plusDays(1)){
                LinearLayout mark=col();mark.setGravity(Gravity.CENTER);
                View dot=new View(this);GradientDrawable stamp=fill(data.rows.containsKey(d)?FOREST:Color.TRANSPARENT,30,false);
                stamp.setStroke(dp(1),data.rows.containsKey(d)?FOREST:0xffa49d8a);dot.setBackground(stamp);
                int size=data.dayCount<=7?11:data.dayCount<=14?8:5;
                mark.addView(dot,new LinearLayout.LayoutParams(dp(size),dp(size)));
                if(data.dayCount<=7&&!roomyText()){TextView day=txt(Integer.toString(d.getDayOfMonth()),12,COCOA,false);day.setGravity(Gravity.CENTER);mark.addView(day);}
                marks.addView(mark,new LinearLayout.LayoutParams(0,-2,1));
            }leaf.addView(marks);
        }
        body.addView(leaf);
    }
    private void renderCharts(){
        chartStack.removeAllViews();head(chartStack,"기록의 흐름",20);space(chartStack,6);
        LinearLayout tabs=row();
        for(int i=0;i<MODES.length;i++){final int target=i;
            Button b=btn(MODES[i],mode==i?PLUM:QUIET,mode==i?LILAC:Color.TRANSPARENT,14,()->{if(mode!=target){mode=target;renderCharts();}});
            b.setTextSize(14);b.setSelected(mode==i);b.setContentDescription(MODES[i]+" 그래프"+(mode==i?", 선택됨":""));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(i>0)lp.setMarginStart(dp(8));tabs.addView(b,lp);
        }
        chartStack.addView(tabs);space(chartStack,12);
        String[] keys=ReportChart.KEYS[mode];
        // Plots occupy one contiguous, ruled journal leaf. Data remains legible in the system font.
        LinearLayout plots=col();plots.setBackground(fill(WHITE,12,true));pad(plots,12,11);
        for(int i=0;i<keys.length;i++){
            String key=keys[i],name=ReportChart.NAMES[mode][i];int n=data.count(key);
            TextView metric=txt(name,16,INK,true);TextView val=txt(n==0?"미기록":data.mean(key,mode==0?"점":"분"),17,ReportChart.INK[i],true);
            if(Build.VERSION.SDK_INT>=28)metric.setAccessibilityHeading(true);
            if(roomyText()||narrow()){plots.addView(metric);plots.addView(val);}
            else{LinearLayout stats=row();weighted(stats,metric);stats.addView(val);plots.addView(stats);}
            if(n>0){
                plots.addView(txt("기록한 "+n+"일의 평균 (전체 "+data.dayCount+"일)",12,QUIET,false));
                space(plots,4);
                ReportChart mini=new ReportChart(this,data,mode,i);plots.addView(mini,new LinearLayout.LayoutParams(-1,dp(roomyText()?108:mode==ReportChart.SLEEP?102:86)));
            }else{plots.addView(txt("이 기간에는 "+name+" 기록이 없어요.",13,QUIET,false));}
            if(i<keys.length-1){space(plots,10);line(plots);space(plots,12);}
        }
        chartStack.addView(plots);space(chartStack,7);
        String explain=mode==0?"기분은 1 아주 가라앉음, 3 평소, 5 아주 들뜸이에요. 에너지와 흥미·즐거움은 1 낮음, 5 높음이에요.":mode==1?"직접 남긴 수면 시간이에요. 취침·기상 시각은 날짜별 원기록에서 볼 수 있어요.":"산책과 햇빛은 각각 기록해요. 기록한 0분과 빈 날은 달라요.";
        chartStack.addView(txt(explain+" 기록 없는 날은 선을 잇지 않아요.",13,QUIET,false));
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
        // Consent to share a private note in one date range doesn't cover widening that range.
        if(!start.equals(a)||!end.equals(b))notes=false;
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
        boolean any=notes?!data.rows.isEmpty():data.measuredDays>0;
        share.setText(busy?"PDF 만드는 중…":SHARE);share.setEnabled(!busy&&any);share.setBackground(surface(share.isEnabled()?FOREST:0xffe4e5dc,14,false));share.setTextColor(share.isEnabled()?Color.WHITE:QUIET);
        share.setContentDescription(busy?"PDF 만드는 중":SHARE);
        shareHint.setText(!any&&data.noteDays>0?"메모만 있는 기간이에요. 포함할 때만 공유할 수 있어요.":!any?"기록이 있는 기간을 골라 주세요." :"그래프와 날짜별 복약 기록을 포함해요. 공유한 사본은 받은 앱에 남아요.");
    }
    private void sharePdf(){
        if(busy || (notes?data.rows.isEmpty():data.measuredDays==0))return;
        boolean include=notes;ReportData captured=data;String selected=periodKey;
        busy=true;refreshShare();Context ctx=getApplicationContext();
        worker.execute(()->{try{
            Uri file=ReportPdf.build(ctx,captured,include);
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;busy=false;refreshShare();
                // Don't send a stale range, or notes after inclusion has been revoked.
                if(!selected.equals(periodKey)||include!=notes)return;
                Intent send=new Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM,file).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                send.setClipData(ClipData.newRawUri("진료용 기록",file));
                try{startActivity(Intent.createChooser(send,"진료용 보고서를 공유할 앱"));}catch(ActivityNotFoundException ex){Toast.makeText(this,"PDF를 받을 수 있는 앱이 없어요.",Toast.LENGTH_LONG).show();}
            });
        }catch(Exception e){runOnUiThread(()->{if(isDestroyed()||isFinishing())return;busy=false;refreshShare();Toast.makeText(this,"PDF를 만들지 못했어요. 저장 공간을 확인하고 다시 시도해 주세요.",Toast.LENGTH_LONG).show();});}});
    }
}
