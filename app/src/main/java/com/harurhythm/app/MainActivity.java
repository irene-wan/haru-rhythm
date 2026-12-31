package com.harurhythm.app;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Day diary and reminder controls. All sensitive entries stay in Store on device. */
public class MainActivity extends Activity {
    private HomeUi u;
    private LinearLayout root, body;
    private ScrollView scroll;
    private String date;
    private boolean settings, followToday;
    private final DateTimeFormatter dayFormat=DateTimeFormatter.ofPattern("M월 d일 EEEE",Locale.KOREAN);
    private static final int NOTIFICATIONS=701;
    private int yHome,ySettings;

    @Override protected void onCreate(Bundle state){
        super.onCreate(state);u=new HomeUi(this);
        if(Build.VERSION.SDK_INT>=33)setRecentsScreenshotEnabled(false);
        date=state==null?Store.today():state.getString("date",Store.today());
        settings=state!=null&&state.getBoolean("settings");followToday=state==null||state.getBoolean("follow",true);
        yHome=state==null?0:state.getInt("yh");ySettings=state==null?0:state.getInt("ys");
        Store.ensureDefaults(this);
        ReminderScheduler.rescheduleAll(this);
    }
    @Override protected void onResume(){super.onResume();if(followToday||date.compareTo(Store.today())>0)date=Store.today();draw();}
    @Override protected void onPause(){rememberScroll();super.onPause();}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);rememberScroll();b.putString("date",date);b.putBoolean("settings",settings);b.putBoolean("follow",followToday);b.putInt("yh",yHome);b.putInt("ys",ySettings);}
    @Override public void onBackPressed(){if(settings){showPage(false);}else super.onBackPressed();}
    private void rememberScroll(){if(scroll!=null){if(settings)ySettings=scroll.getScrollY();else yHome=scroll.getScrollY();}}
    private void showPage(boolean goSettings){rememberScroll();settings=goSettings;draw();}
    private void redraw(){rememberScroll();draw();}
    @SuppressWarnings("deprecation") private void draw(){
        root=u.col();root.setBackgroundColor(HomeUi.PAPER);setContentView(root);
        final int flags=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        getWindow().getDecorView().setSystemUiVisibility(flags);
        getWindow().setStatusBarColor(Color.TRANSPARENT);getWindow().setNavigationBarColor(Color.TRANSPARENT);
        root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
        root.requestApplyInsets();
        LinearLayout head=u.row();u.pad(head,20,8);
        TextView brand=u.text("하루리듬",21,HomeUi.INK,true);u.weight(head,brand);
        TextView small=u.text("작은 하루 일기",13,HomeUi.QUIET,false);head.addView(small);root.addView(head);
        scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));body=u.col();u.pad(body,16,4);scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        if(settings)renderSettings();else renderDay();
        u.space(body,18);final ScrollView target=scroll;int pos=settings?ySettings:yHome;
        target.post(()->target.scrollTo(0,pos));
        u.divider(root);LinearLayout nav=u.row();u.pad(nav,8,4);nav.setBackgroundColor(HomeUi.CARD);
        addNav(nav,"하루 기록",!settings,()->showPage(false));addNav(nav,"알림 설정",settings,()->showPage(true));addNav(nav,"진료 보고서",false,this::openReport);
        root.addView(nav);
    }
    private void addNav(LinearLayout nav,String title,boolean active,Runnable action){
        TextView t=u.button(title,active?HomeUi.SAGE:HomeUi.CARD,active?HomeUi.INK:HomeUi.QUIET,action);u.pad(t,2,6);
        t.setSelected(active);t.setContentDescription(title+(active?", 현재 화면":""));u.weight(nav,t);
    }
    private LinearLayout card(){LinearLayout c=u.col();c.setBackground(u.bg(HomeUi.CARD,20,true));u.pad(c,15,12);body.addView(c);u.space(body,10);return c;}
    private void section(String s){TextView t=u.text(s,18,HomeUi.INK,true);u.pad(t,2,6);body.addView(t);}
    private void info(LinearLayout box,String s){box.addView(u.text(s,14,HomeUi.QUIET,false));}
    private void hero(String title,String desc){
        LinearLayout banner=u.row();banner.setBackground(u.bg(HomeUi.SAGE,24,false));u.pad(banner,15,7);
        LinearLayout copy=u.col();copy.addView(u.text(title,23,HomeUi.INK,true));u.space(copy,4);copy.addView(u.text(desc,14,HomeUi.QUIET,false));u.weight(banner,copy);
        HomeForestView art=new HomeForestView(this);banner.addView(art,new LinearLayout.LayoutParams(u.dp(112),u.dp(102)));
        body.addView(banner);u.space(body,10);
    }
    private void renderDay(){
        boolean today=date.equals(Store.today());JSONObject day=Store.getDay(this,date);
        hero(today?"오늘의 숲 일기":"지난 숲 일기","기억 대신 기록에 맡겨요.");
        LinearLayout days=u.row();TextView prev=u.button("‹",HomeUi.CARD,HomeUi.INK,()->move(-1));prev.setContentDescription("이전 날짜");prev.setTextSize(27);days.addView(prev,new LinearLayout.LayoutParams(u.dp(48),-2));
        u.space(days,5);TextView dt=u.button((today?"오늘 · ":"")+LocalDate.parse(date).format(dayFormat),HomeUi.CARD,HomeUi.INK,this::pickDate);dt.setContentDescription(date+" 날짜 선택");u.weight(days,dt);
        u.space(days,5);TextView next=u.button("›",HomeUi.CARD,HomeUi.INK,()->move(1));next.setContentDescription("다음 날짜");next.setTextSize(27);next.setEnabled(!today);next.setAlpha(today?.4f:1f);days.addView(next,new LinearLayout.LayoutParams(u.dp(48),-2));
        body.addView(days);u.space(body,10);
        if(!notificationsAllowed()){LinearLayout n=card();n.addView(u.text("알림에서 바로 기록하려면",16,HomeUi.INK,true));info(n,"알림을 켜면 앱을 찾지 않고도 정한 시각에 기록할 수 있어요.");u.space(n,5);n.addView(u.button("알림 사용 켜기",HomeUi.SAGE,HomeUi.INK,this::enableNotifications));}
        section("하루의 기록");
        LinearLayout med=card();med.addView(u.text("복약",18,HomeUi.INK,true));u.space(med,3);
        JSONArray entries=day.optJSONArray("meds");Map<String,JSONObject> meds=new LinkedHashMap<>();
        if(entries!=null)for(int i=0;i<entries.length();i++){JSONObject o=entries.optJSONObject(i);if(o!=null)meds.put(o.optString("scheduleId"),o);}
        List<Schedule> schedules=Store.getSchedules(this);int count=0;
        for(Schedule s:schedules){if(!"MEDICATION".equals(s.type))continue;
            JSONObject m=meds.remove(s.id);if(count++>0)u.divider(med);
            String recordedLabel=m==null?s.label:m.optString("label",s.label);
            logRow(med,recordedLabel,m==null?"기록 없음":medSummary(m),m==null?"기록":"수정",()->quick("MEDICATION",s.id,recordedLabel,s.hour));}
        for(JSONObject m:meds.values()){if(count++>0)u.divider(med);String label=m.optString("label","복약");logRow(med,label,medSummary(m),"수정",()->quick("MEDICATION",m.optString("scheduleId"),label,m.optInt("hour",8)));}
        if(count==0){info(med,"아직 등록된 복약 항목이 없어요.");med.addView(u.button("복약 알림 추가",HomeUi.SAGE,HomeUi.INK,()->editSchedule(null)));}
        LinearLayout state=card();state.addView(u.text("마음 체크인",18,HomeUi.INK,true));u.space(state,8);
        LinearLayout scores=u.row();score(scores,"기분",day,"mood",HomeUi.ROSE);u.space(scores,5);score(scores,"에너지",day,"energy",HomeUi.HONEY);u.space(scores,5);score(scores,"흥미·즐거움",day,"pleasure",HomeUi.SAGE);state.addView(scores);
        u.space(state,7);state.addView(u.button(day.has("mood")?"점수 다시 기록":"세 번 눌러 기록",HomeUi.SAGE,HomeUi.INK,()->quick("MOOD","manual_mood","마음 체크인",12)));
        LinearLayout life=card();life.addView(u.text("생활 리듬",18,HomeUi.INK,true));
        String sleep=day.has("sleepMinutes")?duration(day.optInt("sleepMinutes")):"기록 없음";
        if(day.has("bedHour")&&day.has("wakeHour"))sleep+=" · "+clock(day.optInt("bedHour"),day.optInt("bedMinute"))+" → "+clock(day.optInt("wakeHour"),day.optInt("wakeMinute"));
        logRow(life,"수면",sleep,"기록",()->quick("SLEEP","manual_sleep","수면",8));u.divider(life);
        String walk=day.has("walkMinutes")?"산책 "+duration(day.optInt("walkMinutes")):"산책 미기록";
        String sun=day.has("sunlightMinutes")?"햇빛 "+duration(day.optInt("sunlightMinutes")):"햇빛 미기록";
        logRow(life,"산책과 햇빛",walk+" · "+sun,"기록",()->quick("WALK","manual_walk","산책과 햇빛",17));
        LinearLayout memo=card();String note=day.optString("note","").trim();memo.addView(u.text("날짜 메모",18,HomeUi.INK,true));u.space(memo,4);
        TextView noteText=u.text(note.isEmpty()?"점수에 담기 어려운 일은 여기에 남겨요.":note,15,note.isEmpty()?HomeUi.QUIET:HomeUi.INK,false);noteText.setTextIsSelectable(!note.isEmpty());memo.addView(noteText);u.space(memo,6);
        memo.addView(u.button("메모 추가",HomeUi.HONEY,HomeUi.INK,()->quick("NOTE","manual_note","날짜 메모",12)));
    }
    private String medSummary(JSONObject m){return "skipped".equals(m.optString("status"))?"건너뜀":"taken".equals(m.optString("status"))&&m.has("hour")?hourText(m.optInt("hour"))+" 복용":"기록 없음";}
    private void score(LinearLayout parent,String label,JSONObject d,String key,int tint){
        LinearLayout tile=u.col();tile.setGravity(Gravity.CENTER);u.pad(tile,2,8);tile.setBackground(u.bg(tint,13,false));
        tile.addView(u.text(label,13,HomeUi.QUIET,true));String value=d.has(key)?d.optString(key)+" / 5":"미기록";tile.addView(u.text(value,17,HomeUi.INK,true));u.weight(parent,tile);
    }
    private void logRow(LinearLayout panel,String title,String value,String action,Runnable click){
        LinearLayout row=u.row();u.pad(row,2,7);LinearLayout copy=u.col();copy.addView(u.text(title,15,HomeUi.INK,true));copy.addView(u.text(value,14,HomeUi.QUIET,false));u.weight(row,copy);
        u.space(row,6);TextView b=u.button(action,HomeUi.PAPER,HomeUi.INK,click);b.setContentDescription(title+" "+action);row.addView(b);panel.addView(row);
    }
    private void move(int days){LocalDate d=LocalDate.parse(date).plusDays(days);if(d.isAfter(LocalDate.now()))return;setDate(d);}
    private void setDate(LocalDate d){date=d.toString();followToday=date.equals(Store.today());yHome=0;draw();}
    private void pickDate(){LocalDate d=LocalDate.parse(date);DatePickerDialog picker=new DatePickerDialog(this,(v,y,m,dd)->setDate(LocalDate.of(y,m+1,dd)),d.getYear(),d.getMonthValue()-1,d.getDayOfMonth());picker.getDatePicker().setMaxDate(System.currentTimeMillis());picker.show();}
    private void quick(String type,String id,String label,int hour){
        Intent i=new Intent(this,QuickLogActivity.class);i.putExtra("type",type);i.putExtra("date",date);i.putExtra("scheduleId",id);i.putExtra("label",label);i.putExtra("hour",hour);startActivity(i);
    }
    private void openReport(){startActivity(new Intent(this,ReportActivity.class).putExtra("endDate",date));}
    private static String clock(int h,int m){return String.format(Locale.KOREAN,"%02d:%02d",h,m);}
    private static String hourText(int h){return (h<12?"오전 ":"오후 ")+(h%12==0?12:h%12)+"시";}
    private static String duration(int mins){return mins<60?mins+"분":mins/60+"시간"+(mins%60==0?"":" "+mins%60+"분");}
    private void renderSettings(){
        hero("나만의 알림","생활에 맞춰 시간을 정해요.");
        LinearLayout access=card();access.addView(u.text("알림 사용 상태",18,HomeUi.INK,true));
        if(notificationsAllowed()){
            info(access,"휴대폰 알림이 켜져 있어요. 알림을 누르면 작은 기록 창이 열려요.");
        }else{info(access,"휴대폰 알림을 허용해야 정해진 시각에 알림을 받을 수 있어요.");u.space(access,5);access.addView(u.button("알림 허용하기",HomeUi.SAGE,HomeUi.INK,this::enableNotifications));}
        if(Build.VERSION.SDK_INT>=31&&!ReminderScheduler.hasExactAccess(this)){
            u.space(access,8);info(access,"현재는 대략적인 시간에 알려요. 절전 상태에서는 늦어질 수 있어요.");
            u.space(access,4);access.addView(u.button("정확한 시간 알림 설정 (선택)",HomeUi.PAPER,HomeUi.INK,this::requestExactTime));
        }else if(Build.VERSION.SDK_INT>=31){u.space(access,4);info(access,"정확한 시간 알림 권한이 켜져 있어요.");}
        section("복약 알림");
        List<Schedule> schedules=Store.getSchedules(this);boolean any=false;
        for(Schedule s:schedules){if("MEDICATION".equals(s.type)){showSchedule(s);any=true;}}
        if(!any){LinearLayout c=card();info(c,"복약 알림은 필요한 만큼 만들어 쓸 수 있어요.");}
        body.addView(u.button("＋  복약 알림 추가",HomeUi.SAGE,HomeUi.INK,()->editSchedule(null)));u.space(body,12);
        section("생활 체크인");
        for(Schedule s:schedules)if(!"MEDICATION".equals(s.type))showSchedule(s);
        LinearLayout privacy=card();privacy.addView(u.text("기록은 내 휴대폰에",17,HomeUi.INK,true));u.space(privacy,4);
        info(privacy,"로그인이나 서버 전송 없이 기기에 저장해요. 잠금화면 알림은 휴대폰의 개인정보 설정에 따라 보일 수 있어요. 진료 보고서는 직접 공유할 때만 전달돼요.");
        u.space(privacy,6);info(privacy,"기기의 설정 → 앱 → 하루리듬 → 저장공간에서 데이터를 삭제하면 기록과 알림 설정을 모두 지울 수 있어요.");
        u.space(privacy,6);info(privacy,"복용과 생활을 돌아보기 위한 기록 도구예요. 복약 지시나 진단을 대신하지 않아요.");
    }
    private String kind(String type){switch(type){case "MEDICATION":return "복약";case "MOOD":return "마음 체크인";case "SLEEP":return "취침·기상과 수면";case "WALK":return "산책과 햇빛";default:return "하루 기록";}}
    private void showSchedule(Schedule s){
        LinearLayout c=card();LinearLayout top=u.row();LinearLayout labels=u.col();
        labels.addView(u.text(s.label,17,HomeUi.INK,true));labels.addView(u.text((s.enabled?"매일 ":"꺼짐 · ")+clock(s.hour,s.minute)+"  ·  "+kind(s.type),14,HomeUi.QUIET,false));u.weight(top,labels);
        Switch on=new Switch(this);on.setMinHeight(u.dp(48));on.setMinWidth(u.dp(48));on.setContentDescription(s.label+" 알림 사용");on.setChecked(s.enabled);top.addView(on);c.addView(top);
        on.setOnCheckedChangeListener((v,checked)->saveSchedule(new Schedule(s.id,s.label,s.type,s.hour,s.minute,checked),false));
        LinearLayout actions=u.row();TextView edit=u.button("설정 변경",HomeUi.PAPER,HomeUi.INK,()->editSchedule(s));edit.setContentDescription(s.label+" 설정 변경");u.weight(actions,edit);
        if(s.enabled){u.space(actions,6);TextView preview=u.button("지금 알림 받기",HomeUi.SAGE,HomeUi.INK,()->notifyNow(s));preview.setContentDescription(s.label+" 기록 알림 지금 받기");u.weight(actions,preview);}
        u.space(c,4);c.addView(actions);
    }
    private void notifyNow(Schedule s){
        if(!notificationsAllowed()){enableNotifications();return;}
        boolean ok=ReminderScheduler.showNow(this,s.id);Toast.makeText(this,ok?"알림창에서 기록할 수 있어요.":"알림을 표시할 수 없어요. 알림 설정을 확인해 주세요.",Toast.LENGTH_SHORT).show();
    }
    private void editSchedule(Schedule old){
        boolean add=old==null,med=add||"MEDICATION".equals(old.type);int[] time={add?8:old.hour,add?0:old.minute};
        LinearLayout form=u.col();u.pad(form,20,8);EditText name=new EditText(this);name.setSingleLine(true);name.setTextSize(17);
        if(med){TextView lab=u.text("알림 이름",14,HomeUi.QUIET,true);form.addView(lab);name.setHint("예: 아침 식후");name.setText(add?"":old.label);name.setContentDescription("복약 알림 이름");name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});form.addView(name);}
        else form.addView(u.text(old.label,18,HomeUi.INK,true));
        u.space(form,10);form.addView(u.text("매일 알림 받을 시각",14,HomeUi.QUIET,true));
        TextView tm=u.button(clock(time[0],time[1]),HomeUi.SAGE,HomeUi.INK,()->{});tm.setContentDescription("알림 시각 "+tm.getText()+" 변경");tm.setTextSize(20);
        tm.setOnClickListener(v->new TimePickerDialog(this,(picker,h,m)->{time[0]=h;time[1]=m;tm.setText(clock(h,m));tm.setContentDescription("알림 시각 "+tm.getText()+" 변경");},time[0],time[1],false).show());
        form.addView(tm);u.space(form,8);info(form,med?"실제 복약 기록은 분 없이 시 단위로 남겨요.":"이 시간에 알림을 눌러 생활 기록을 남길 수 있어요.");
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(add?"복약 알림 추가":"알림 설정").setView(form).setNegativeButton("취소",null).setPositiveButton("저장",null);
        if(!add&&med)builder.setNeutralButton("알림 삭제",(d,w)->confirmRemove(old));
        AlertDialog dialog=builder.create();
        dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String text=med?name.getText().toString().trim():old.label;
            if(text.isEmpty()){name.setError("알림 이름을 입력해 주세요.");name.requestFocus();return;}
            Schedule s=new Schedule(add?"med_"+UUID.randomUUID():old.id,text,add?"MEDICATION":old.type,time[0],time[1],add||old.enabled);
            saveSchedule(s,false);dialog.dismiss();Toast.makeText(this,"알림 설정을 저장했어요.",Toast.LENGTH_SHORT).show();
        }));dialog.show();
    }
    private void confirmRemove(Schedule s){new AlertDialog.Builder(this).setTitle("이 알림을 삭제할까요?").setMessage("‘"+s.label+"’ 알림만 삭제해요. 이미 남긴 복약 기록은 유지돼요.").setNegativeButton("취소",null).setPositiveButton("알림 삭제",(d,w)->saveSchedule(s,true)).show();}
    private void saveSchedule(Schedule entry,boolean remove){
        List<Schedule> list=new ArrayList<>(Store.getSchedules(this));int at=-1;
        for(int i=0;i<list.size();i++)if(list.get(i).id.equals(entry.id)){at=i;break;}
        if(remove){if(at>=0)list.remove(at);}else if(at>=0)list.set(at,entry);else list.add(entry);
        Store.saveSchedules(this,list);ReminderScheduler.rescheduleAll(this);redraw();
    }
    private boolean notificationsAllowed(){
        NotificationManager nm=getSystemService(NotificationManager.class);
        if(nm==null||!nm.areNotificationsEnabled()||(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED))return false;
        NotificationChannel channel=nm.getNotificationChannel(ReminderScheduler.CHANNEL);
        return channel==null||channel.getImportance()!=NotificationManager.IMPORTANCE_NONE;
    }
    private void enableNotifications(){
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED
            &&(!getSharedPreferences("ui",MODE_PRIVATE).getBoolean("askedNotif",false)||shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))){
            getSharedPreferences("ui",MODE_PRIVATE).edit().putBoolean("askedNotif",true).apply();requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},NOTIFICATIONS);
        }else{
            NotificationManager nm=getSystemService(NotificationManager.class);
            NotificationChannel channel=nm==null?null:nm.getNotificationChannel(ReminderScheduler.CHANNEL);
            Intent i=new Intent(channel!=null && channel.getImportance()==NotificationManager.IMPORTANCE_NONE ? Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS : Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()).putExtra(Settings.EXTRA_CHANNEL_ID,ReminderScheduler.CHANNEL);openSystemSettings(i);
        }
    }
    private void requestExactTime(){
        if(Build.VERSION.SDK_INT<31)return;
        new AlertDialog.Builder(this).setTitle("정한 시각에 가깝게 알림 받기").setMessage("다음 화면에서 ‘알람 및 리마인더’ 권한을 허용할 수 있어요. 허용하지 않아도 기록할 수 있지만 알림은 늦게 올 수 있어요.").setNegativeButton("나중에",null).setPositiveButton("설정 열기",(d,w)->openSystemSettings(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName())))).show();
    }
    private void openSystemSettings(Intent intent){
        try{startActivity(intent);}catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,"휴대폰 설정에서 하루리듬의 권한을 확인해 주세요.",Toast.LENGTH_LONG).show();}
    }
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grants){
        super.onRequestPermissionsResult(requestCode,permissions,grants);if(requestCode==NOTIFICATIONS){
            ReminderScheduler.rescheduleAll(this);redraw();
            Toast.makeText(this,notificationsAllowed()?"알림을 사용할 수 있어요.":"허용하지 않아도 앱 안에서 기록할 수 있어요.",Toast.LENGTH_SHORT).show();
        }
    }
}
