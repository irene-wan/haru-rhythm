package com.harurhythm.app;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import org.json.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.Locale;

/**
 * An explicitly opened, local-only bottom sheet; a notification arriving is not a record.
 * The last mood choice commits the chosen answers. A question passed over is never a 0.
 * Any extra memo is saved only when the dedicated memo save button is tapped.
 */
public class QuickLogActivity extends Activity {
    private QuickPaper u;
    private String type,date,id,label,noteDraft="",pickerKind="";
    private final String[] keys={"mood","energy","pleasure"};
    private final int[] answers={-1,-1,-1};
    private static final String[] TOPICS={"기분","에너지","흥미와 즐거움"};
    private static final String[] QUESTIONS={"지금 기분은 어때요?","지금 기운은 어때요?","오늘 흥미와 즐거움은 어땠어요?"};
    private static final String[] PAST_QUESTIONS={"그날 기분은 어땠어요?","그날 기운은 어땠어요?","그날 흥미와 즐거움은 어땠어요?"};
    private static final String[][] CHOICES={{"많이 가라앉음","조금 가라앉음","평소처럼","조금 들뜸","많이 들뜸"},
        {"아주 낮음","조금 낮음","평소처럼","조금 높음","아주 높음"},{"거의 없었음","조금 적었음","평소처럼","조금 많았음","아주 많았음"}};
    private int step,returnStep=-1,bedH=-1,bedM,wakeH=-1,wakeM,sleep=-1,walk=-1,sun=-1,pickerH,pickerM;
    private String editBase="";
    private boolean editMemo;
    private boolean pm,fromReminder,inMemo,timesOpen,editingExisting,changing,savedNote,elapsedSelected;
    private JSONObject initial;
    private LinearLayout page;
    private EditText memoInput;
    private TextView error,questionHeading;
    private boolean first=true;
    private ScrollView scroll;
    private AlertDialog picker;
    private View activeChapter;
    private Button nowAnchor;
    private Runnable refreshNow;

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);u=new QuickPaper(this);
        Intent i=getIntent();type=i.getStringExtra("type");date=i.getStringExtra("date");id=i.getStringExtra("scheduleId");label=i.getStringExtra("label");
        if(!Arrays.asList("MEDICATION","MOOD","SLEEP","WALK","NOTE").contains(type)){finish();return;}
        try{date=LocalDate.parse(date==null?Store.today():date).toString();}
        catch(DateTimeParseException ex){finish();return;}
        if(date.compareTo(Store.today())>0||("MEDICATION".equals(type)&&(id==null||id.trim().isEmpty()))){finish();return;}
        fromReminder=i.getBooleanExtra("fromReminder",false);
        if(!freshReminder())return;
        if(label==null||label.trim().isEmpty())label="복약";
        try{initial=Store.getDay(this,date);}
        catch(RuntimeException ex){toast("이날 기록을 읽을 수 없어요. 기존 기록은 그대로예요.");finish();return;}
        seed(initial);
        pm=i.getIntExtra("hour",LocalTime.now().getHour())>=12;
        JSONObject prior=med(initial);if(prior!=null&&prior.has("hour"))pm=prior.optInt("hour")>=12;
        editingExisting=!fromReminder||prior==null;
        inMemo="NOTE".equals(type);
        if(inMemo&&i.getBooleanExtra("editExistingNote",false)&&!initial.optString("note","").isEmpty())
            startEditingNote(initial.optString("note",""));
        if(state!=null){
            editMemo=state.getBoolean("editMemo",editMemo);editBase=state.getString("editBase",editBase);
            step=Math.max(0,Math.min(2,state.getInt("step")));returnStep=state.getInt("returnStep",-1);int[] ss=state.getIntArray("answers");if(ss!=null&&ss.length==3)System.arraycopy(ss,0,answers,0,3);
            pm=state.getBoolean("pm",pm);inMemo=state.getBoolean("inMemo",inMemo);noteDraft=state.getString("noteDraft","");
            savedNote=state.getBoolean("savedNote");editingExisting=state.getBoolean("editingExisting",editingExisting);
            timesOpen=state.getBoolean("timesOpen");elapsedSelected=state.getBoolean("elapsed");
            bedH=state.getInt("bedH",bedH);bedM=state.getInt("bedM",bedM);wakeH=state.getInt("wakeH",wakeH);wakeM=state.getInt("wakeM",wakeM);
            sleep=state.getInt("sleep",sleep);walk=state.getInt("walk",walk);sun=state.getInt("sun",sun);
            pickerKind=state.getString("picker","");pickerH=state.getInt("pickerH");pickerM=state.getInt("pickerM");
            // Restore the pre-edit baseline as well as the actual draft so a concurrent update
            // during rotate/process recreation is still recognized, not overwritten as ours.
            String snapshot=state.getString("baseline");if(snapshot!=null)try{initial=new JSONObject(snapshot);}catch(JSONException ignored){}
        }
        Window w=getWindow();w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        WindowManager.LayoutParams lp=w.getAttributes();lp.dimAmount=.32f;w.setAttributes(lp);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        if(Build.VERSION.SDK_INT>=33)setRecentsScreenshotEnabled(false);else w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        setFinishOnTouchOutside(false);render(false);
        int width=getResources().getDisplayMetrics().widthPixels;
        int dialogWidth=Math.min(u.dp(480),width);
        w.setLayout(dialogWidth,WindowManager.LayoutParams.WRAP_CONTENT);
        if(state!=null&&!pickerKind.isEmpty()){String k=pickerKind;page.post(()->openPicker(k,true));}
    }
    private void seed(JSONObject j){
        bedH=j.optInt("bedHour",-1);bedM=j.optInt("bedMinute",0);wakeH=j.optInt("wakeHour",-1);wakeM=j.optInt("wakeMinute",0);
        sleep=j.optInt("sleepMinutes",-1);walk=j.optInt("walkMinutes",-1);sun=j.optInt("sunlightMinutes",-1);
    }
    private boolean freshReminder(){
        if(!fromReminder||AlarmReceiver.validReminder(this,getIntent()))return true;
        toast("지난 알림이에요. 기록실에서 날짜를 선택해 주세요.");finish();return false;
    }
    @Override protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);b.putInt("step",step);b.putInt("returnStep",returnStep);b.putIntArray("answers",answers.clone());b.putBoolean("pm",pm);
        b.putBoolean("editMemo",editMemo);b.putString("editBase",editBase);
        b.putBoolean("inMemo",inMemo);b.putString("noteDraft",noteDraft);b.putBoolean("savedNote",savedNote);
        b.putBoolean("editingExisting",editingExisting);b.putBoolean("timesOpen",timesOpen);b.putBoolean("elapsed",elapsedSelected);
        b.putInt("bedH",bedH);b.putInt("bedM",bedM);b.putInt("wakeH",wakeH);b.putInt("wakeM",wakeM);
        b.putInt("sleep",sleep);b.putInt("walk",walk);b.putInt("sun",sun);b.putString("picker",pickerKind);b.putInt("pickerH",pickerH);b.putInt("pickerM",pickerM);
        // A long historical note needn't be put in IPC state. Only fields that are editable here
        // participate in conflict checks, and only the current medication record matters.
        JSONObject small=new JSONObject();
        try{for(String k:new String[]{"mood","energy","pleasure","sleepMinutes","bedHour","bedMinute","wakeHour","wakeMinute","walkMinutes","sunlightMinutes"})
            if(initial!=null&&initial.has(k))small.put(k,initial.get(k));JSONObject m=med(initial);if(m!=null)small.put("meds",new JSONArray().put(m));}
        catch(JSONException ignored){}
        b.putString("baseline",small.toString());
    }
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    private String section(){
        if(inMemo)return "메모";switch(type){case "MOOD":return "마음 기록";case "MEDICATION":return "복약 기록";case "SLEEP":return "수면 기록";default:return "바깥 시간";}
    }
    /** Let a small screen / enlarged font / keyboard keep every control accessible by scroll. */
    private final class LetterScroll extends ScrollView{
        LetterScroll(){super(QuickLogActivity.this);}
        @Override protected void onMeasure(int w,int h){
            int max=(int)(getResources().getDisplayMetrics().heightPixels*.89f);
            if(MeasureSpec.getMode(h)!=MeasureSpec.UNSPECIFIED)max=Math.min(max,MeasureSpec.getSize(h));
            super.onMeasure(w,MeasureSpec.makeMeasureSpec(Math.max(1,max),MeasureSpec.AT_MOST));
        }
    }
    private void render(boolean turnPage){
        if(nowAnchor!=null&&refreshNow!=null)nowAnchor.removeCallbacks(refreshNow);
        nowAnchor=null;refreshNow=null;activeChapter=null;error=null;memoInput=null;questionHeading=null;
        ScrollView next=new LetterScroll();next.setFillViewport(false);next.setVerticalScrollBarEnabled(true);
        android.graphics.drawable.GradientDrawable paper=u.surface(QuickPaper.PAPER,22,false);
        float r=u.dp(22);paper.setCornerRadii(new float[]{r,r,r,r,0,0,0,0});
        next.setBackground(paper);next.setClipToOutline(true);
        page=u.col();int side=u.narrow()?16:20;
        page.setPadding(u.dp(side),u.dp(9),u.dp(side),u.dp(12));page.setFocusableInTouchMode(true);page.setFocusable(true);
        next.addView(page);setContentView(next);scroll=next;
        boolean mood="MOOD".equals(type)&&!inMemo;
        LinearLayout mast=u.row();if(mood)u.moodMast(mast,step,date);else u.weighted(mast,u.stamp(date,section()),0);
        Button close=u.quiet(inMemo&&!"NOTE".equals(type)?"돌아가기":"닫기",this::closeSheet);
        close.setTextSize(14);
        if(mood){close.setText("닫기");close.setTextSize(14);u.pad(close,4,0);}
        close.setContentDescription(inMemo&&!"NOTE".equals(type)?"메모에서 기록으로 돌아가기":"저장하지 않고 기록창 닫기");
        LinearLayout.LayoutParams closeSlot=new LinearLayout.LayoutParams(-2,-2);closeSlot.setMarginStart(u.dp(8));
        mast.addView(close,closeSlot);u.add(page,mast,0);
        if(inMemo)memoPanel();else switch(type){case "MOOD":moodPanel();break;case "MEDICATION":medPanel();break;case "SLEEP":sleepPanel();break;default:walkPanel();}
        if(turnPage&&!first){
            u.mildTransition(activeChapter);
            android.view.accessibility.AccessibilityManager manager=getSystemService(android.view.accessibility.AccessibilityManager.class);
            TextView target=questionHeading;
            if(target!=null&&manager!=null&&manager.isTouchExplorationEnabled())target.post(()->{
                // Rebuilt rows no longer hold focus. Land on the new question, never on the close button.
                if(target==questionHeading&&target.isAttachedToWindow())
                    target.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS,null);
            });
        }
        first=false;
    }
    private void secondary(LinearLayout parent,String text,Runnable action){u.add(parent,u.quiet(text,action),2);}
    private void noteLink(LinearLayout parent){
        Button memo=u.quiet(savedNote?"메모 더 남기기":"메모 추가",()->{inMemo=true;render(false);focusMemo();});
        memo.setContentDescription("이 날짜에 메모 추가");u.add(parent,memo,1);
    }
    private void focusMemo(){if(memoInput!=null){memoInput.requestFocus();memoInput.setSelection(memoInput.length());memoInput.post(()->{
        if(memoInput!=null&&memoInput.hasFocus()){InputMethodManager im=getSystemService(InputMethodManager.class);if(im!=null)im.showSoftInput(memoInput,InputMethodManager.SHOW_IMPLICIT);}
    });}}
    private void moodPanel(){
        int k=step;
        String[] trail=new String[3];
        for(int i=0;i<k;i++){
            int old=initial.optInt(keys[i],-1),value=answers[i]>0?answers[i]:old;
            trail[i]=value>=1&&value<=5?CHOICES[i][value-1]:"건너뜀";
        }
        activeChapter=u.chapters(page,k,trail,index->{if(index<step&&!changing){
            returnStep=Math.max(returnStep,step);step=index;render(true);
        }});
        String question=(Store.today().equals(date)?QUESTIONS:PAST_QUESTIONS)[k];
        questionHeading=u.moodHero(page,question,k);
        questionHeading.setContentDescription("질문 "+(k+1)+" / 3. "+question);
        LinearLayout list=u.col();u.separator(list,0);
        int existing=initial.optInt(keys[k],-1), selected=answers[k]>0?answers[k]:answers[k]==0?-1:existing;
        for(int n=1;n<=5;n++){
            final int score=n;boolean active=n==selected;
            Button b=u.answerLine(CHOICES[k][n-1],n,active,()->answer(k,score));
            b.setContentDescription(TOPICS[k]+", "+n+"점, "+CHOICES[k][n-1]+(active?", 선택됨":""));
            u.add(list,b,0);u.separator(list,0);
        }
        u.add(page,list,9);
        LinearLayout foot=u.row();
        Button memo=u.quiet("메모 추가",()->{inMemo=true;render(false);focusMemo();});
        memo.setTextSize(14);memo.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        if(!u.large())memo.setCompoundDrawablesRelative(new HomeGlyph("pen",QuickPaper.SOFT,u.dp(15)),null,null,null);memo.setCompoundDrawablePadding(u.dp(5));
        u.weighted(foot,memo,0);
        if(returnStep>k){Button back=u.quiet("수정 취소",this::endReview);back.setTextSize(14);u.weighted(foot,back,2);}
        else if(k>0){Button prev=u.quiet("이전 질문",()->{step--;render(true);});prev.setTextSize(14);u.weighted(foot,prev,2);}
        Button pass=u.quiet(existing>0?"기존 답 유지":"건너뛰기",()->answer(k,0));pass.setTextSize(14);
        pass.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);u.weighted(foot,pass,2);
        u.add(page,foot,1);
        if(k==0)cleanupLink("기존 점수 정정",new String[]{"기분","에너지","흥미와 즐거움"},new String[][]{{"mood"},{"energy"},{"pleasure"}});
    }
    private void answer(int displayedStep,int score){
        if(changing||inMemo||displayedStep!=step||isFinishing())return;answers[step]=score;
        if(returnStep>step){endReview();return;}
        if(step<2){step++;render(true);return;}
        saveChosenAnswers();
    }
    private void endReview(){if(returnStep>step){step=returnStep;returnStep=-1;render(true);}}
    private void saveChosenAnswers(){
        JSONObject p=new JSONObject();int count=0;for(int n=0;n<3;n++)if(answers[n]>0){put(p,keys[n],answers[n]);count++;}
        if(count==0){toast("기존 기록은 그대로예요.");finish();return;}
        savePatch(p,count==3?"마음 기록을 남겼어요.":"고른 답만 기록했어요.");
    }
    private JSONObject med(JSONObject d){
        if(d==null||id==null)return null;JSONArray rows=d.optJSONArray("meds");if(rows==null)return null;
        for(int j=0;j<rows.length();j++){JSONObject m=rows.optJSONObject(j);if(m!=null&&id.equals(m.optString("scheduleId")))return m;}return null;
    }
    private static String medState(JSONObject m){if(m==null)return "";return m.optString("status")+":"+m.optInt("hour",-1);}
    private static String hour(int h){return (h<12?"오전 ":"오후 ")+(h%12==0?12:h%12)+"시";}
    private static String medSummary(JSONObject m){return "taken".equals(m.optString("status"))&&m.has("hour")?hour(m.optInt("hour"))+" 복용":"미복용";}
    /** The live shortcut labels the hour that will actually be saved. No polling while closed. */
    private View nowButton(){
        FrameLayout strip=new FrameLayout(this);final int[] displayedHour={-1};
        // Presentation only: the label and live time are one button, including taps on the stamp.
        TextView stamp=u.text("",14,QuickPaper.MOSS,true);u.pad(stamp,9,3);
        stamp.setBackground(u.surface(QuickPaper.SAGE,7,false));stamp.setGravity(Gravity.CENTER);
        stamp.setClickable(false);stamp.setFocusable(false);stamp.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        Button now=u.primary("지금 복용했어요",()->{
            java.time.ZonedDateTime atTap=java.time.ZonedDateTime.now();
            if(!date.equals(atTap.toLocalDate().toString())){toast("날짜가 바뀌었어요. 실제 복용한 시각을 골라 주세요.");render(false);return;}
            if(atTap.getHour()!=displayedHour[0]){
                // A device clock/zone change during a tap must not silently log a different hour.
                render(false);toast("현재 시각이 바뀌었어요. 표시된 시각을 확인해 주세요.");return;
            }
            saveMed(atTap.getHour(),"taken");
        });
        now.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);now.setMinHeight(u.dp(52));now.setMinimumHeight(u.dp(52));
        strip.addView(now,new FrameLayout.LayoutParams(-1,-2));
        FrameLayout.LayoutParams tag=new FrameLayout.LayoutParams(-2,-2,Gravity.END|Gravity.CENTER_VERTICAL);
        tag.setMarginEnd(u.dp(11));strip.addView(stamp,tag);
        Runnable paint=new Runnable(){@Override public void run(){
            now.removeCallbacks(this);
            java.time.ZonedDateTime t=java.time.ZonedDateTime.now();
            if(!date.equals(t.toLocalDate().toString())){strip.setVisibility(View.GONE);return;}
            strip.setVisibility(View.VISIBLE);displayedHour[0]=t.getHour();String time=hour(t.getHour());stamp.setText(time);
            int free=View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED);stamp.measure(free,free);
            now.setPaddingRelative(u.dp(16),u.dp(6),stamp.getMeasuredWidth()+u.dp(23),u.dp(6));
            String state="현재 "+time+"로 기록";
            if(Build.VERSION.SDK_INT>=30){now.setContentDescription("지금 복용했어요");now.setStateDescription(state);}
            else now.setContentDescription("지금 복용했어요, "+state);
            // Repaint at the next hour boundary; a stale notification/overnight tap is rechecked on commit.
            if(now.isAttachedToWindow())now.postDelayed(this,Math.max(50L,(3600L-t.toLocalTime().toSecondOfDay()%3600)*1000L-t.getNano()/1000000L+30));
        }};
        nowAnchor=now;refreshNow=paint;paint.run();now.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View view){view.removeCallbacks(paint);paint.run();}
            public void onViewDetachedFromWindow(View view){view.removeCallbacks(paint);}
        });return strip;
    }
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);
        // Sleeping or a manual time change may not advance Handler uptime equally.
        if(focused&&nowAnchor!=null&&nowAnchor.isAttachedToWindow()&&refreshNow!=null)refreshNow.run();
    }
    private void medPanel(){
        JSONObject m=med(initial);boolean existing=m!=null;
        u.hero(page,label,existing?"이날 기록: "+medSummary(m):"이미 복용했다면, 기억나는 시각을 골라요.");
        if(existing&&!editingExisting){
            u.add(page,u.primary("기록 수정",()->{editingExisting=true;render(false);}),10);
            noteLink(page);return;
        }
        u.add(page,u.text("시각 선택  ·  분은 생략해요",14,QuickPaper.SOFT,true),11);
        LinearLayout halves=u.row();Button am=u.button("오전",!pm?QuickPaper.MOSS:u.tint,!pm?Color.WHITE:QuickPaper.INK,false,()->{pm=false;render(false);});
        Button after=u.button("오후",pm?QuickPaper.MOSS:u.tint,pm?Color.WHITE:QuickPaper.INK,false,()->{pm=true;render(false);});
        am.setSelected(!pm);after.setSelected(pm);am.setContentDescription("오전 시각 보기"+(!pm?", 선택됨":""));after.setContentDescription("오후 시각 보기"+(pm?", 선택됨":""));u.weighted(halves,am,0);u.weighted(halves,after,5);u.add(page,halves,10);
        android.content.res.Configuration cfg=getResources().getConfiguration();
        if(!u.large()&&cfg.screenWidthDp>=330&&cfg.screenHeightDp>=620){
            int recorded=existing&&"taken".equals(m.optString("status"))?m.optInt("hour",-1):-1;
            u.add(page,new QuickClock(this,u,pm,recorded,h->saveMed(h,"taken")),5);
        }else {
        int cols=u.large()?3:4;LinearLayout row=null;
        for(int n=1;n<=12;n++){
            final int h=RhythmTime.hour24(n,pm);int col=(n-1)%cols;if(col==0){row=u.row();u.add(page,row,5);}
            boolean selected=existing&&"taken".equals(m.optString("status"))&&m.optInt("hour",-1)==h;
            Button b=u.button(n+"시"+(selected?" ✓":""),selected?u.tint:QuickPaper.MILK,QuickPaper.INK,true,()->saveMed(h,"taken"));
            b.setSelected(selected);b.setContentDescription(hour(h)+" 복용 기록"+(selected?", 이미 선택됨":""));u.weighted(row,b,col==0?0:5);
        }}
        if(date.equals(Store.today())&&!existing)u.add(page,nowButton(),5);
        LinearLayout foot=u.row();u.weighted(foot,u.quiet("미복용 기록",()->{
            if(existing&&"taken".equals(m.optString("status")))new AlertDialog.Builder(this)
                .setTitle("미복용으로 바꿀까요?").setMessage("이날 기록한 "+hour(m.optInt("hour"))+" 복용 시각이 지워져요.")
                .setNegativeButton("그대로 두기",null).setPositiveButton("미복용으로 변경",(d,w)->saveMed(-1,"skipped")).show();
            else saveMed(-1,"skipped");
        }),0);u.weighted(foot,u.quiet("메모 추가",()->{inMemo=true;render(false);focusMemo();}),5);u.add(page,foot,3);
        if(existing)secondary(page,"잘못 남긴 복약 기록 삭제",()->new AlertDialog.Builder(this)
            .setTitle("이 복약 기록을 지울까요?").setMessage(label+"의 이날 기록만 지워요. 미복용으로 바뀌지 않고, 알림 일정은 그대로예요.")
            .setNegativeButton("그대로 두기",null).setPositiveButton("기록 삭제",(d,w)->deleteMed()).show());
    }
    private void deleteMed(){
        if(changing||!freshReminder())return;changing=true;
        try{synchronized(Store.class){
            JSONObject current=Store.getDay(this,date);
            if(!medState(med(current)).equals(medState(med(initial)))){conflict(current);return;}
            Store.removeMedication(this,date,id);
            if(date.equals(Store.today()))AlarmReceiver.invalidate(this,id);
        }finishSaved("이날 복약 기록을 지웠어요.");}
        catch(RuntimeException ex){saveFailure();}
    }
    private void saveMed(int h,String status){
        if(changing||!freshReminder())return;changing=true;
        try{synchronized(Store.class){
            JSONObject current=Store.getDay(this,date);
            if(!medState(med(current)).equals(medState(med(initial)))){conflict(current);return;}
            Store.saveMedication(this,date,id,label,h,status);
        }
        finishSaved("taken".equals(status)?hour(h)+" 복용으로 기록했어요.":"미복용으로 기록했어요.");
        }catch(RuntimeException e){saveFailure();}
    }
    private static String duration(int n){
        if(n<0)return "아직 선택 안 함";if(n==0)return "0분";
        return n<60?n+"분":n/60+"시간"+(n%60==0?"":" "+n%60+"분");
    }
    private static String hm(int h,int m){
        if(h<0)return "선택";return (h<12?"오전 ":"오후 ")+(h%12==0?12:h%12)+":"+
                String.format(Locale.KOREAN,"%02d",m);
    }
    private static int diff(int bh,int bm,int wh,int wm){
        return bh<0||wh<0?-1:RhythmTime.overnightMinutes(bh,bm,wh,wm);
    }
    private int amount(String kind){return "sleep".equals(kind)?sleep:"walk".equals(kind)?walk:sun;}
    private static String amountField(String kind){return "sleep".equals(kind)?"sleepMinutes":"walk".equals(kind)?"walkMinutes":"sunlightMinutes";}
    private static String amountName(String kind){return "sleep".equals(kind)?"실제로 잔 시간":"walk".equals(kind)?"산책한 시간":"햇빛을 쬔 시간";}
    private int originalAmount(String kind){return initial.optInt(amountField(kind),-1);}
    private void amountHeading(String kind){
        String name=amountName(kind);int prior=originalAmount(kind);boolean dirty=amount(kind)!=prior;
        LinearLayout top=u.row();TextView title=u.text(name,15,QuickPaper.INK,true);
        if(Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);
        u.weighted(top,title,0);
        if(dirty){
            Button revert=u.quiet(prior<0?"선택 취소":"변경 취소",()->{
                setAmount(kind,prior);renderAtScroll();
                page.announceForAccessibility(name+", "+(prior<0?"미기록":duration(prior)));
            });
            revert.setContentDescription(name+" 선택 취소, "+(prior<0?"미기록으로":"원래 "+duration(prior)+"으로"));
            revert.setTextSize(13);top.addView(revert,new LinearLayout.LayoutParams(-2,-2));
        }else{
            TextView hint=u.text(prior<0?"미기록":duration(prior),13,QuickPaper.SOFT,false);
            hint.setContentDescription(name+"의 기존 기록: "+(prior<0?"없음":duration(prior)));
            top.addView(hint);
        }
        // Keep the time grid under the thumb when a choice reveals its undo.
        top.setMinimumHeight(u.dp(48));u.add(page,top,2);
    }
    private void setAmount(String kind,int mins){
        if("sleep".equals(kind)){sleep=mins;elapsedSelected=false;}else if("walk".equals(kind))walk=mins;else sun=mins;
    }
    private void durationGrid(String kind,int[] options){
        int selected=amount(kind);int cols=u.large()?2:3;
        LinearLayout row=null;int total=options.length+1;
        for(int i=0;i<total;i++){
            int col=i%cols;if(col==0){row=u.row();u.add(page,row,5);}
            final int minutes=i==options.length?-1:options[i];boolean found=false;
            for(int candidate:options)if(candidate==selected)found=true;
            boolean active=minutes<0?selected>=0&&!found:selected==minutes;
            String txt=minutes<0?(active?duration(selected):"다른 시간"):duration(minutes);
            Button b=u.button(txt+(active?" ✓":""),active?u.tint:QuickPaper.MILK,QuickPaper.INK,true,()->{
                if(minutes<0)openPicker(kind,false);else{setAmount(kind,minutes);renderAtScroll();}
            });b.setTextSize(14);b.setSelected(active);
            String unit="sleep".equals(kind)?"실제 잔 시간":"walk".equals(kind)?"산책한 시간":"햇빛을 쬔 시간";
            b.setContentDescription(unit+", "+txt+(minutes<0?", 시간과 분 선택":"")+(active?", 선택됨":""));u.weighted(row,b,col==0?0:5);
            if(i==total-1)while(++col<cols){Space space=new Space(this);u.weighted(row,space,5);}
        }
    }
    private void renderAtScroll(){
        int y=scroll==null?0:scroll.getScrollY();render(false);final ScrollView target=scroll;target.post(()->target.scrollTo(0,y));
    }
    private void sleepPanel(){
        u.hero(page,Store.today().equals(date)?"지난밤, 몇 시간 잤어요?":"그날, 몇 시간 잤어요?","일어난 날짜가 기준이에요. 아는 것만 골라요.");
        amountHeading("sleep");
        durationGrid("sleep",new int[]{240,360,420,480,540});
        String times=bedH<0&&wakeH<0?"취침·기상 시각도 남기기":hm(bedH,bedM)+"  →  "+hm(wakeH,wakeM);
        Button open=u.button((timesOpen?"▾  ":"▸  ")+times,u.tint,QuickPaper.INK,false,()->{timesOpen=!timesOpen;renderAtScroll();});
        open.setContentDescription("취침·기상 시각 "+(timesOpen?"접기":"펼치기")+", "+times);
        u.add(page,open,11);
        if(timesOpen){
            LinearLayout pair=u.row();
            u.weighted(pair,u.base("취침\n"+hm(bedH,bedM),()->openPicker("bed",false)),0);
            u.weighted(pair,u.base("기상\n"+hm(wakeH,wakeM),()->openPicker("wake",false)),5);u.add(page,pair,5);
            int elapsed=diff(bedH,bedM,wakeH,wakeM);
            if(elapsed>0){
                u.add(page,u.text("두 시각 사이: "+duration(elapsed)+" · 깨어 있던 시간도 포함돼요.",13,QuickPaper.SOFT,false),6);
                u.add(page,u.quiet(elapsedSelected?"✓ 두 시각 차이를 사용 중":"두 시각 차이를 잔 시간으로 사용",()->{
                    sleep=elapsed;elapsedSelected=true;renderAtScroll();
                }),2);
            }
        }
        errorSlot();u.add(page,u.primary("수면 기록 저장",this::saveSleep),10);noteLink(page);
        cleanupLink("기존 수면 기록 정정",new String[]{"실제로 잔 시간","취침 시각","기상 시각"},new String[][]{{"sleepMinutes"},{"bedHour","bedMinute"},{"wakeHour","wakeMinute"}});
    }
    private void saveSleep(){
        if(sleep<0&&bedH<0&&wakeH<0){warn("잔 시간이나 취침·기상 시각 중 하나를 골라 주세요.");return;}
        JSONObject patch=new JSONObject();
        if(sleep>=0)changedInt(patch,"sleepMinutes",sleep);
        if(bedH>=0){changedInt(patch,"bedHour",bedH);changedInt(patch,"bedMinute",bedM);}
        if(wakeH>=0){changedInt(patch,"wakeHour",wakeH);changedInt(patch,"wakeMinute",wakeM);}
        savePatch(patch,"수면 기록을 남겼어요.");
    }
    private void changedInt(JSONObject patch,String k,int v){
        if(initial.optInt(k,-1)!=v||!initial.has(k))put(patch,k,v);
    }
    private void walkPanel(){
        u.hero(page,"바깥에서 어떻게 보냈어요?","산책과 햇빛은 따로 기록해요. 하나만 골라도 돼요.");
        amountHeading("walk");durationGrid("walk",new int[]{0,10,20,30,60});
        amountHeading("sun");durationGrid("sun",new int[]{0,10,20,30,60});
        errorSlot();u.add(page,u.primary("활동 기록 저장",this::saveWalk),10);noteLink(page);
        cleanupLink("기존 활동 기록 정정",new String[]{"산책한 시간","햇빛을 쬔 시간"},new String[][]{{"walkMinutes"},{"sunlightMinutes"}});
    }
    private void saveWalk(){
        if(walk<0&&sun<0){warn("산책이나 햇빛 중 한 가지 시간을 골라 주세요.");return;}
        JSONObject patch=new JSONObject();if(walk>=0)changedInt(patch,"walkMinutes",walk);if(sun>=0)changedInt(patch,"sunlightMinutes",sun);
        savePatch(patch,"바깥 시간을 남겼어요.");
    }
    private boolean whenChanged(String prefix,int h,int m){
        return h!=initial.optInt(prefix+"Hour",-1)||(h>=0&&m!=initial.optInt(prefix+"Minute",0));
    }
    private boolean timeDraftChanged(){
        if("WALK".equals(type))return walk!=originalAmount("walk")||sun!=originalAmount("sun");
        return "SLEEP".equals(type)&&(sleep!=originalAmount("sleep")||whenChanged("bed",bedH,bedM)||whenChanged("wake",wakeH,wakeM));
    }
    /** Explicitly clear only the selected existing fields, never convert "unknown" to zero. */
    private void cleanupLink(String title,String[] names,String[][] fields){
        java.util.ArrayList<String> choices=new java.util.ArrayList<>();
        java.util.ArrayList<String[]> present=new java.util.ArrayList<>();
        for(int i=0;i<fields.length;i++){boolean any=false;for(String field:fields[i])if(initial.has(field))any=true;
            if(any){choices.add(names[i]);present.add(fields[i]);}}
        if(choices.isEmpty())return;
        secondary(page,title,()->{
            boolean[] selected=new boolean[choices.size()];
            AlertDialog d=new AlertDialog.Builder(this).setTitle("어떤 기록을 지울까요?")
                .setMultiChoiceItems(choices.toArray(new String[0]),selected,(dialog,ix,checked)->{
                    selected[ix]=checked;boolean any=false;for(boolean v:selected)if(v)any=true;
                    ((AlertDialog)dialog).getButton(DialogInterface.BUTTON_POSITIVE).setEnabled(any);
                }).setNegativeButton("취소",null).setPositiveButton("선택한 기록 삭제",(dialog,which)->{
                    JSONObject patch=new JSONObject();try{for(int n=0;n<selected.length;n++)if(selected[n])for(String f:present.get(n))patch.put(f,JSONObject.NULL);}
                    catch(JSONException ex){throw new IllegalStateException(ex);}
                    if(patch.length()>0)savePatch(patch,"선택한 항목을 미기록으로 돌렸어요.");
                }).create();d.setOnShowListener(dialog->d.getButton(DialogInterface.BUTTON_POSITIVE).setEnabled(false));d.show();
        });
    }
    private void openPicker(String kind,boolean restore){
        if(isFinishing()||isDestroyed())return;pickerKind=kind;
        if("bed".equals(kind)||"wake".equals(kind)){
            boolean bed="bed".equals(kind);int h=bed?bedH:wakeH,m=bed?bedM:wakeM;
            if(!restore){pickerH=h<0?(bed?23:7):h;pickerM=h<0?0:m;}
            TimePickerDialog d=new TimePickerDialog(this,(view,hh,mm)->{
                if(bed){bedH=hh;bedM=mm;}else{wakeH=hh;wakeM=mm;}
                if(elapsedSelected){int delta=diff(bedH,bedM,wakeH,wakeM);sleep=delta>0?delta:-1;if(delta<=0)elapsedSelected=false;}
                renderAtScroll();
            },pickerH,pickerM,false){
                @Override public void onTimeChanged(TimePicker view,int hh,int mm){
                    super.onTimeChanged(view,hh,mm);pickerH=hh;pickerM=mm;
                }
            };
            d.setTitle(bed?"취침 시각":"기상 시각");picker=d;
        }else if(Arrays.asList("sleep","walk","sun").contains(kind)){
            if(!restore){int n=Math.max(0,amount(kind));pickerH=n/60;pickerM=n%60;}
            LinearLayout wrap=u.col();u.pad(wrap,22,7);LinearLayout row=u.row();wrap.addView(row);
            NumberPicker h=wheel(24,pickerH,"시간"), m=wheel(59,pickerM,"분");
            LinearLayout hc=u.col(),mc=u.col();hc.setGravity(Gravity.CENTER);mc.setGravity(Gravity.CENTER);
            hc.addView(u.text("시간",15,QuickPaper.INK,true));hc.addView(h);
            mc.addView(u.text("분",15,QuickPaper.INK,true));mc.addView(m);u.weighted(row,hc,0);u.weighted(row,mc,6);
            if(pickerH==24){m.setValue(0);m.setEnabled(false);pickerM=0;}
            h.setOnValueChangedListener((p,old,n)->{pickerH=n;if(n==24){pickerM=0;m.setValue(0);}m.setEnabled(n<24);});
            m.setOnValueChangedListener((p,old,n)->pickerM=n);
            String title="sleep".equals(kind)?"실제로 잔 시간":"walk".equals(kind)?"산책한 시간":"햇빛을 쬔 시간";
            picker=new AlertDialog.Builder(this).setTitle(title).setView(wrap).setNegativeButton("취소",null)
                .setPositiveButton("선택",(d,w)->{setAmount(kind,h.getValue()*60+(h.getValue()==24?0:m.getValue()));renderAtScroll();}).create();
        }else{pickerKind="";return;}
        picker.setOnDismissListener(d->{pickerKind="";picker=null;});picker.show();
    }
    private NumberPicker wheel(int max,int value,String desc){
        NumberPicker p=new NumberPicker(this);p.setMinValue(0);p.setMaxValue(max);p.setValue(Math.min(max,Math.max(0,value)));
        p.setWrapSelectorWheel(false);p.setDescendantFocusability(NumberPicker.FOCUS_BLOCK_DESCENDANTS);p.setContentDescription(desc+" 선택");return p;
    }
    /** A digest lets us detect concurrent edits without putting two copies of a long note in Bundle. */
    private static String noteVersion(String note){
        try{byte[] digest=java.security.MessageDigest.getInstance("SHA-256").digest(note.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return android.util.Base64.encodeToString(digest,android.util.Base64.NO_WRAP);}
        catch(java.security.NoSuchAlgorithmException impossible){throw new AssertionError(impossible);}
    }
    private void startEditingNote(String note){editMemo=true;noteDraft=note;editBase=noteVersion(note);}
    private void resetMemo(){editMemo=false;noteDraft="";editBase="";}
    private boolean noteDirty(){return editMemo?!noteVersion(noteDraft).equals(editBase):!noteDraft.trim().isEmpty();}
    private void memoPanel(){
        u.hero(page,editMemo?"이날 메모를 고칠까요?":"따로 남기고 싶은 게 있나요?",
            editMemo?"수정 저장을 눌러야 원래 메모가 바뀌어요.":"이날 메모에 덧붙여요. 다른 답은 바뀌지 않아요.");
        String existing=Store.getDay(this,date).optString("note","");
        if(!editMemo&&!existing.trim().isEmpty()){
            u.add(page,u.text("이날 남긴 메모",13,QuickPaper.SOFT,true),10);
            TextView prev=u.text(existing,15,QuickPaper.INK,false);prev.setMaxLines(3);prev.setEllipsize(TextUtils.TruncateAt.END);u.add(page,prev,2);
            secondary(page,"기존 메모 수정",()->{
                Runnable go=()->{startEditingNote(Store.getDay(this,date).optString("note",""));render(false);focusMemo();};
                if(noteDraft.trim().isEmpty())go.run();
                else new AlertDialog.Builder(this).setTitle("덧붙이던 내용을 지우고 수정할까요?")
                    .setNegativeButton("계속 쓰기",null).setPositiveButton("기존 메모 수정",(d,w)->go.run()).show();
            });
        }
        EditText field=new EditText(this);memoInput=field;field.setTextColor(QuickPaper.INK);field.setHintTextColor(QuickPaper.SOFT);
        field.setTextSize(16);field.setMinLines(3);field.setMaxLines(6);
        field.setGravity(Gravity.TOP|Gravity.START);field.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        field.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        int max=editMemo?Math.max(Math.max(existing.length(),noteDraft.length())+3000,3000):3000;
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});field.setBackground(u.surface(QuickPaper.MILK,15,true));
        field.setHint("짧게 한 줄도 좋아요.");field.setContentDescription(editMemo?"이날 전체 메모 수정":"이날 덧붙일 메모");
        field.setText(noteDraft);u.pad(field,13,10);field.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int count,int after){}
            public void onTextChanged(CharSequence s,int st,int before,int count){noteDraft=s.toString();}
            public void afterTextChanged(Editable e){}
        });u.add(page,field,10);
        errorSlot();u.add(page,u.primary(editMemo?"수정 저장":"메모 저장",this::saveNote),10);
        if(editMemo)secondary(page,"이날 메모 삭제",this::confirmDeleteNote);
    }
    private void confirmDeleteNote(){
        new AlertDialog.Builder(this).setTitle("이날 메모를 지울까요?")
            .setMessage("이 날짜의 메모 전체를 지워요. 점수와 다른 기록은 그대로예요.")
            .setNegativeButton("그대로 두기",null).setPositiveButton("메모 삭제",(d,w)->writeNote(true)).show();
    }
    private void saveNote(){
        if(noteDraft.trim().isEmpty()){warn(editMemo?"메모 전체를 지우려면 ‘이날 메모 삭제’를 눌러 주세요.":"남길 내용을 한 줄 적어 주세요.");return;}
        writeNote(false);
    }
    private void writeNote(boolean delete){
        if(changing||!freshReminder())return;changing=true;boolean editing=editMemo;
        try{synchronized(Store.class){
            if(editing){
                String existing=Store.getDay(this,date).optString("note","");
                if(!editBase.equals(noteVersion(existing))){
                    changing=false;
                    new AlertDialog.Builder(this).setTitle("사이에 메모가 바뀌었어요").setMessage("새 메모를 덮어쓰지 않았어요. 최신 메모를 열면 지금 초안은 닫혀요.")
                        .setNegativeButton("초안 그대로 보기",null).setPositiveButton("최신 메모 열기",(d,w)->{
                            String latest=Store.getDay(this,date).optString("note","");
                            if(latest.isEmpty())resetMemo();else startEditingNote(latest);render(false);
                        }).show();return;
                }
                JSONObject patch=new JSONObject();try{patch.put("note",delete?JSONObject.NULL:noteDraft.trim());}
                catch(JSONException impossible){throw new IllegalStateException(impossible);}Store.updateDay(this,date,patch);
            }else if(!delete)Store.appendNote(this,date,noteDraft.trim());
        }
            resetMemo();savedNote=!delete;changing=false;toast(delete?"이날 메모를 지웠어요.":editing?"메모를 수정했어요.":"이날 메모에 덧붙였어요.");
            if("NOTE".equals(type)){finish();return;}
            InputMethodManager im=getSystemService(InputMethodManager.class);if(im!=null&&memoInput!=null)im.hideSoftInputFromWindow(memoInput.getWindowToken(),0);
            inMemo=false;render(false);
        }catch(RuntimeException ex){saveFailure();}
    }
    private void errorSlot(){error=u.text("",14,QuickPaper.RUST,true);error.setVisibility(View.GONE);error.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);u.add(page,error,5);}
    private void warn(String msg){if(error==null){toast(msg);return;}error.setText(msg);error.setVisibility(View.VISIBLE);error.sendAccessibilityEvent(AccessibilityEvent.TYPE_ANNOUNCEMENT);}
    private void saveFailure(){changing=false;warn("기기에 저장하지 못했어요. 저장 공간을 확인하고 다시 시도해 주세요.");}
    private static void put(JSONObject j,String k,int n){try{j.put(k,n);}catch(JSONException ex){throw new IllegalArgumentException(ex);}}
    private void conflict(JSONObject current){
        changing=false;initial=current;seed(current);Arrays.fill(answers,-1);step=0;returnStep=-1;elapsedSelected=false;
        JSONObject m=med(current);if(m!=null&&m.has("hour"))pm=m.optInt("hour")>=12;
        editingExisting=!fromReminder||m==null;render(false);
        new AlertDialog.Builder(this).setTitle("사이에 기록이 바뀌었어요").setMessage("새 기록을 불러왔어요. 확인하고 다시 골라 주세요.")
            .setPositiveButton("확인",null).show();
    }
    private void savePatch(JSONObject patch,String message){
        if(changing||!freshReminder())return;changing=true;
        try{synchronized(Store.class){
            JSONObject current=Store.getDay(this,date);
            java.util.Iterator<String> it=patch.keys();while(it.hasNext()){
                String k=it.next();if(current.optInt(k,-1)!=initial.optInt(k,-1)&&current.optInt(k,-1)!=patch.optInt(k,-1)){conflict(current);return;}
            }
            if(patch.length()>0)Store.updateDay(this,date,patch);
        }
        finishSaved(patch.length()==0?"기존 기록은 그대로예요.":message);
        }catch(RuntimeException ex){saveFailure();}
    }
    private void finishSaved(String message){
        NotificationManager nm=getSystemService(NotificationManager.class);
        if(nm!=null){
            if(id!=null)nm.cancel(id+"@"+date,1);
            if(!"MEDICATION".equals(type))for(Schedule s:Store.getSchedules(this))if(type.equals(s.type)&&AlarmReceiver.alreadyCompleted(this,s,date))nm.cancel(s.id+"@"+date,1);
        }
        toast(message);finish();
    }
    private void closeSheet(){
        if(inMemo&&!"NOTE".equals(type)){
            if(noteDirty()){
                new AlertDialog.Builder(this).setTitle("쓰던 메모를 남길까요?")
                    .setNegativeButton("계속 쓰기",null)
                    .setNeutralButton("저장 안 하고 돌아가기",(d,w)->{resetMemo();inMemo=false;render(false);})
                    .setPositiveButton(editMemo?"수정 저장":"메모 저장",(d,w)->saveNote()).show();
            }else{resetMemo();inMemo=false;render(false);}
            return;
        }
        if(noteDirty()){
            new AlertDialog.Builder(this).setTitle("쓰던 메모가 있어요").setMessage("저장하지 않고 닫을까요?")
                .setNegativeButton("메모로 돌아가기",(d,w)->{inMemo=true;render(false);focusMemo();})
                .setPositiveButton("저장 안 하고 닫기",(d,w)->finish()).show();return;
        }
        if("MOOD".equals(type)&&(answers[0]>0||answers[1]>0||answers[2]>0)){
            new AlertDialog.Builder(this).setTitle("고른 답만 남길까요?")
                .setMessage("답하지 않은 항목은 그대로 둬요.")
                .setNegativeButton("계속 기록",null).setNeutralButton("저장 안 함",(d,w)->finish())
                .setPositiveButton("고른 답 저장",(d,w)->saveChosenAnswers()).show();return;
        }
        if(timeDraftChanged()){
            // Merely looking, opening a wheel, or restoring all choices is not an unsaved edit.
            boolean night="SLEEP".equals(type);
            new AlertDialog.Builder(this).setTitle("고른 시간을 남길까요?")
                .setMessage("아직 저장하지 않았어요. 고르지 않은 항목은 그대로 둬요.")
                .setNegativeButton("계속 기록",null).setNeutralButton("저장 안 함",(d,w)->finish())
                .setPositiveButton("고른 시간 저장",(d,w)->{if(night)saveSleep();else saveWalk();}).show();return;
        }
        finish();
    }
    @Override public void onBackPressed(){
        if(!inMemo&&returnStep>step){endReview();return;}
        if(inMemo||!"MOOD".equals(type)||step<=0){closeSheet();return;}
        step--;render(true);
    }
}
