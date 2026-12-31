package com.harurhythm.app;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.widget.*;
import org.json.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.*;
import java.util.Locale;

/**
 * Small, user-opened record sheet. Nothing is written on cancellation, swiping a notification,
 * rotation, editing a draft, or Android delivering the scheduled reminder.
 */
public class QuickLogActivity extends Activity {
    private static final int INK=0xff304638, SOFT=0xff546458, PAPER=0xfffffbf2, SAGE=0xffe1eddd,
            GREEN=0xff3d694d, SAND=0xfff2e7d5, BORDER=0xffc8d2bd;
    private String type, date, id, label, pendingNote="";
    private boolean pm, noteOpen, saving;
    private int step, mood=-1, energy=-1, pleasure=-1, bedH=-1,bedM=0,wakeH=-1,wakeM=0;
    private String actualSleep="", walk="", sun="";
    private JSONObject day;
    private LinearLayout column;
    private TextView error;
    private EditText noteInput;
    private ScrollView scroll;
    private static final String[] QUESTIONS={"지금 기분은 어떤가요?","에너지는 어느 정도인가요?","흥미와 즐거움을 느꼈나요?"};
    private static final String[][] CHOICES={{"아주 가라앉음","조금 가라앉음","평소 정도","조금 들뜸","아주 들뜸"},{"매우 낮음","낮음","평소 정도","높음","매우 높음"},{"거의 없음","적음","평소 정도","많음","매우 많음"}};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Intent i=getIntent();
        type=i.getStringExtra("type"); date=i.getStringExtra("date"); id=i.getStringExtra("scheduleId"); label=i.getStringExtra("label");
        if(type==null || !java.util.Arrays.asList("MEDICATION","MOOD","SLEEP","WALK","NOTE").contains(type)) {finish();return;}
        try {date=LocalDate.parse(date==null?Store.today():date).toString();}
        catch(DateTimeParseException ex){finish();return;}
        if("MEDICATION".equals(type) && (id==null||id.trim().isEmpty())) {finish();return;}
        if(label==null||label.trim().isEmpty())label="복용 기록";
        pm=i.getIntExtra("hour",LocalTime.now().getHour())>=12;
        day=Store.getDay(this,date);
        bedH=day.optInt("bedHour",-1); bedM=day.optInt("bedMinute",0);
        wakeH=day.optInt("wakeHour",-1); wakeM=day.optInt("wakeMinute",0);
        actualSleep=numberOrBlank(day,"sleepMinutes");walk=numberOrBlank(day,"walkMinutes");sun=numberOrBlank(day,"sunlightMinutes");
        if(state!=null) {
            pm=state.getBoolean("pm",pm);step=state.getInt("step");mood=state.getInt("mood",-1);energy=state.getInt("energy",-1);
            pleasure=state.getInt("pleasure",-1);bedH=state.getInt("bedH",bedH);bedM=state.getInt("bedM",bedM);
            wakeH=state.getInt("wakeH",wakeH);wakeM=state.getInt("wakeM",wakeM);
            actualSleep=state.getString("actual",actualSleep);walk=state.getString("walk",walk);sun=state.getString("sun",sun);
            pendingNote=state.getString("note","");noteOpen=state.getBoolean("noteOpen");
        }
        Window w=getWindow();
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        WindowManager.LayoutParams lp=w.getAttributes();lp.dimAmount=.40f;w.setAttributes(lp);
        render();
        int width=getResources().getDisplayMetrics().widthPixels;
        w.setLayout(Math.min(dp(435),width-dp(24)),WindowManager.LayoutParams.WRAP_CONTENT);
        setFinishOnTouchOutside(true);
    }
    private static String numberOrBlank(JSONObject j,String key){ return j.has(key)&&!j.isNull(key)?Integer.toString(j.optInt(key)):""; }
    @Override protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putBoolean("pm",pm);b.putInt("step",step);b.putInt("mood",mood);b.putInt("energy",energy);b.putInt("pleasure",pleasure);
        b.putInt("bedH",bedH);b.putInt("bedM",bedM);b.putInt("wakeH",wakeH);b.putInt("wakeM",wakeM);b.putString("actual",actualSleep);
        b.putString("walk",walk);b.putString("sun",sun);b.putString("note",pendingNote);b.putBoolean("noteOpen",noteOpen);
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color,int radius,boolean outline) {
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(outline)d.setStroke(dp(1),BORDER);return d;
    }
    private TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));t.setIncludeFontPadding(true);return t;
    }
    private Button btn(String s,boolean primary,Runnable action) {
        Button b=new Button(this);b.setAllCaps(false);b.setMinWidth(0);b.setMinimumWidth(0);b.setStateListAnimator(null);
        b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setGravity(Gravity.CENTER);
        b.setPadding(dp(8),dp(4),dp(8),dp(4));b.setTextSize(15);b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        b.setTextColor(primary?Color.WHITE:INK);b.setText(s);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x333f684c),shape(primary?GREEN:SAGE,15,!primary),null));
        b.setOnClickListener(v->{if(!saving)action.run();});return b;
    }
    private void add(View v,int gap){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(gap);column.addView(v,p);
    }
    private LinearLayout row(int gap){
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.HORIZONTAL);add(box,gap);return box;
    }
    private void slot(LinearLayout r,View v,int index){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1f);if(index>0)p.leftMargin=dp(6);r.addView(v,p);
    }
    private void header(String title,String hint) {
        add(text(title,23,INK,true),8); if(!hint.isEmpty())add(text(hint,14,SOFT,false),4);
    }
    private void render(){
        noteInput=null;error=null;
        scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setBackground(shape(PAPER,25,true));scroll.setClipToOutline(true);
        column=new LinearLayout(this);column.setOrientation(LinearLayout.VERTICAL);column.setPadding(dp(19),dp(15),dp(19),dp(13));
        // Keep the keyboard closed unless an input is deliberately selected.
        column.setFocusableInTouchMode(true);column.setFocusable(true);
        scroll.addView(column);setContentView(scroll);
        TextView brand=text("하루리듬   ·   "+LocalDate.parse(date).format(DateTimeFormatter.ofPattern("M월 d일 (E)",Locale.KOREAN)),13,GREEN,true);
        brand.setGravity(Gravity.CENTER_VERTICAL);brand.setCompoundDrawablesWithIntrinsicBounds(R.drawable.hr_sheet_cat,0,0,0);brand.setCompoundDrawablePadding(dp(6));
        add(brand,0);
        if("MEDICATION".equals(type))medPanel();
        else if("MOOD".equals(type))moodPanel();
        else if("SLEEP".equals(type))sleepPanel();
        else if("WALK".equals(type))walkPanel();
        else notePanel();
    }
    private void medPanel(){
        header(label,"복용한 시각을 하나 누르면 저장돼요. 분은 기록하지 않아요.");
        LinearLayout half=row(12);slot(half,btn("오전",!pm,()->{pm=false;render();}),0);slot(half,btn("오후",pm,()->{pm=true;render();}),1);
        noteControl();
        for(int y=0;y<3;y++){
            LinearLayout r=row(y==0?10:5);
            for(int x=0;x<4;x++){int h=y*4+x+1;Button b=btn(h+"시",false,()->saveMed(RhythmTime.hour24(h,pm),"taken"));
                b.setContentDescription((pm?"오후 ":"오전 ")+h+"시 복용 기록");slot(r,b,x);}
        }
        LinearLayout foot=row(10);slot(foot,btn("미복용 기록",false,()->saveMed(-1,"skipped")),0);slot(foot,btn("닫기",false,this::finish),1);
    }
    private void saveMed(int hour,String status){
        save(()->Store.saveMedication(this,date,id,label,hour,status),"taken".equals(status)?"복용 시각을 저장했어요.":"미복용으로 기록했어요.");
    }
    private void moodPanel(){
        int k=Math.max(0,Math.min(step,2));step=k;
        header(QUESTIONS[k],(k+1)+" / 3   ·   "+(k==2?"마지막 선택을 누르면 바로 저장돼요.":"가장 가까운 느낌을 하나 골라주세요."));
        if(k==2)noteControl();
        String[] keys={"mood","energy","pleasure"};int[] entered={mood,energy,pleasure};
        int old=entered[k]>0?entered[k]:day.optInt(keys[k],-1);
        for(int a=0;a<5;a++){
            final int value=a+1;
            Button opt=btn(value+"   "+CHOICES[k][a]+(old==value?"   · 기존 선택":""),old==value,()->{
                if(k==0){mood=value;step=1;render();}
                else if(k==1){energy=value;step=2;render();}
                else {pleasure=value;JSONObject p=new JSONObject();put(p,"mood",mood);put(p,"energy",energy);put(p,"pleasure",pleasure);
                    save(()->Store.updateDay(this,date,p),"세 가지 점수를 저장했어요.");}
            });
            opt.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);opt.setPadding(dp(19),dp(5),dp(13),dp(5));add(opt,a==0?12:5);
        }
        LinearLayout r=row(8);if(k>0)slot(r,btn("이전",false,()->{step--;render();}),0);slot(r,btn("닫기",false,this::finish),k>0?1:0);
    }
    private String time(int h,int m){return h<0?"선택":String.format(Locale.KOREA,"%s %d:%02d",h<12?"오전":"오후",h%12==0?12:h%12,m);}
    private void pickTime(boolean bed) {
        int h=bed?bedH:wakeH,m=bed?bedM:wakeM;
        new TimePickerDialog(this,(v,hour,min)->{if(bed){bedH=hour;bedM=min;}else{wakeH=hour;wakeM=min;}render();},h>=0?h:(bed?23:7),h>=0?m:0,false).show();
    }
    private interface Watch{void update(String s);}
    private EditText input(String value,String hint,boolean number,Watch watch){
        EditText t=new EditText(this);t.setTextColor(INK);t.setHintTextColor(SOFT);t.setTextSize(16);t.setHint(hint);
        t.setPadding(dp(12),dp(8),dp(12),dp(8));t.setMinHeight(dp(48));t.setBackground(shape(Color.WHITE,12,true));
        if(number){t.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);t.setSingleLine(true);t.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});}
        else {t.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            t.setMinLines(2);t.setMaxLines(4);t.setFilters(new InputFilter[]{new InputFilter.LengthFilter(3000)});}
        t.setText(value);t.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){watch.update(s.toString());}
            public void afterTextChanged(Editable e){}
        });return t;
    }
    private void sleepPanel(){
        header("지난밤의 수면","기상한 날짜에 기록해요. 자정을 지나도 괜찮아요.");
        add(btn("취침   "+time(bedH,bedM),false,()->pickTime(true)),12);
        add(btn("기상   "+time(wakeH,wakeM),false,()->pickTime(false)),5);
        int diff=bedH>=0&&wakeH>=0?RhythmTime.overnightMinutes(bedH,bedM,wakeH,wakeM):0;
        add(text("수면 시간 (분)",14,INK,true),12);
        EditText duration=input(actualSleep,diff>0?diff+"분 · 취침~기상 간격":"예: 450 (7시간 30분)",true,s->actualSleep=s);add(duration,4);
        add(text("실제 잔 시간이 다르면 입력해 주세요. 비워 두면 두 시각의 차이를 사용해요.",13,SOFT,false),4);
        noteControl();errorSlot();
        add(btn("수면 기록 저장",true,()->{
            Integer minutes=read(actualSleep,1440);
            if(!actualSleep.trim().isEmpty()&&minutes==null){warn("수면 시간은 0~1440분으로 입력해 주세요.");return;}
            if((bedH>=0)!=(wakeH>=0)){warn("취침과 기상 시각을 모두 선택해 주세요.");return;}
            if(minutes==null&&diff<=0){warn("수면 시간을 입력하거나 서로 다른 두 시각을 선택해 주세요.");return;}
            JSONObject p=new JSONObject();if(bedH>=0){put(p,"bedHour",bedH);put(p,"bedMinute",bedM);put(p,"wakeHour",wakeH);put(p,"wakeMinute",wakeM);}
            put(p,"sleepMinutes",minutes==null?diff:minutes);save(()->Store.updateDay(this,date,p),"수면 기록을 저장했어요.");
        }),10);add(btn("닫기",false,this::finish),5);
    }
    private void walkPanel(){
        header("산책과 햇빛","둘은 달라도 괜찮아요. 한 항목만 기록해도 돼요.");
        amount("산책한 시간",true);amount("햇빛을 쬔 시간",false);noteControl();errorSlot();
        add(btn("활동 기록 저장",true,()->{
            Integer w=read(walk,1440),s=read(sun,1440);
            if((!walk.trim().isEmpty()&&w==null)||(!sun.trim().isEmpty()&&s==null)||w==null&&s==null){warn("한 항목 이상 0~1440분으로 입력해 주세요.");return;}
            JSONObject p=new JSONObject();if(w!=null)put(p,"walkMinutes",w);if(s!=null)put(p,"sunlightMinutes",s);
            save(()->Store.updateDay(this,date,p),"활동을 저장했어요.");
        }),10);add(btn("닫기",false,this::finish),5);
    }
    private void amount(String name,boolean isWalk){
        add(text(name+" (분)",15,INK,true),12);
        EditText field=input(isWalk?walk:sun,"미기록 · 분 입력",true,s->{if(isWalk)walk=s;else sun=s;});
        add(field,4);LinearLayout r=row(5);
        int[] choices={0,10,20,30,60};int index=0;for(int v:choices){Button chip=btn(v+"분",false,()->{
            field.setText(Integer.toString(v));field.setSelection(field.length());});chip.setTextSize(13);slot(r,chip,index++);}
    }
    private void noteControl(){
        if(!noteOpen){add(btn("＋  이날 메모 추가",false,()->{noteOpen=true;render();if(noteInput!=null)noteInput.requestFocus();}),8);return;}
        add(text("이 날짜에 덧붙일 메모",14,INK,true),8);noteInput=input(pendingNote,"남기고 싶은 내용",false,s->pendingNote=s);add(noteInput,4);
    }
    private void notePanel(){
        header("이날의 메모","점수로 담기 어려웠던 일을 짧게 남겨보세요.");
        String existing=day.optString("note","");
        if(!existing.trim().isEmpty()){
            TextView t=text(existing,14,SOFT,false);t.setMaxLines(4);t.setEllipsize(android.text.TextUtils.TruncateAt.END);add(t,8);
        }
        noteOpen=true;noteControl();errorSlot();
        add(btn("메모 저장",true,()->{if(pendingNote.trim().isEmpty()){warn("저장할 메모를 적어주세요.");return;}save(()->{},"메모를 저장했어요.");}),10);
        add(btn("닫기",false,this::finish),5);
    }
    private static Integer read(String s,int limit){try{int v=Integer.parseInt(s.trim());return v>=0&&v<=limit?v:null;}catch(NumberFormatException e){return null;}}
    private static void put(JSONObject j,String k,int v){try{j.put(k,v);}catch(JSONException e){throw new IllegalStateException(e);}}
    private void errorSlot(){error=text("",14,0xff85472f,true);error.setVisibility(View.GONE);add(error,5);}
    private void warn(String s){if(error!=null){error.setText(s);error.setVisibility(View.VISIBLE);error.sendAccessibilityEvent(AccessibilityEvent.TYPE_ANNOUNCEMENT);}
        else Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    private void save(Runnable changes,String message){
        if(saving)return;saving=true;
        try{
            changes.run();
            if(!pendingNote.trim().isEmpty())Store.appendNote(this,date,pendingNote.trim());
            NotificationManager nm=getSystemService(NotificationManager.class);
            if (nm!=null && !"NOTE".equals(type)) {
                if(id!=null)nm.cancel(id+"@"+date,1);
                // A manual entry can satisfy a pending reminder too. Keep different doses separate.
                if(!"MEDICATION".equals(type)){
                    for(Schedule s:Store.getSchedules(this)) if(type.equals(s.type)&&AlarmReceiver.alreadyCompleted(this,s,date))
                        nm.cancel(s.id+"@"+date,1);
                }
            }
            Toast.makeText(this,message,Toast.LENGTH_SHORT).show();finish();
        }catch(RuntimeException ex){saving=false;warn("저장하지 못했어요. 저장 공간을 확인한 뒤 다시 시도해 주세요.");}
    }
}
