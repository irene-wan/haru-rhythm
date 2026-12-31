package com.harurhythm.app;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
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
    private boolean village, settings, followToday;
    private static final int NOTIFICATIONS=701;
    private int yHome,ySettings,seenEarned=-1;
    private boolean accessOpen,privacyOpen,exactWhenArmed;
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);u=new HomeUi(this);
        if(Build.VERSION.SDK_INT>=33)setRecentsScreenshotEnabled(false);
        else getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        date=state==null?Store.today():state.getString("date",Store.today());
        settings=state!=null&&state.getBoolean("settings");followToday=state==null||state.getBoolean("follow",true);
        yHome=state==null?0:state.getInt("yh");ySettings=state==null?0:state.getInt("ys");
        accessOpen=state!=null&&state.getBoolean("access");privacyOpen=state!=null&&state.getBoolean("privacy");
        village=state==null||state.getBoolean("village",!settings);seenEarned=state==null?-1:state.getInt("villageLeaves",-1);
        Store.ensureDefaults(this);
        exactWhenArmed=ReminderScheduler.hasExactAccess(this);
        ReminderScheduler.rescheduleAll(this);
    }
    @Override protected void onResume(){super.onResume();String now=Store.today();
        // Returning from Samsung's exact alarm settings can change alarm mode without restarting us.
        boolean exact=ReminderScheduler.hasExactAccess(this);
        if(exact!=exactWhenArmed){exactWhenArmed=exact;ReminderScheduler.rescheduleAll(this);}
        if(!date.equals(now)&&(followToday||date.compareTo(now)>0)){date=now;yHome=0;}draw();}
    @Override protected void onPause(){rememberScroll();super.onPause();}
    @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);rememberScroll();b.putString("date",date);b.putBoolean("settings",settings);b.putBoolean("follow",followToday);b.putInt("yh",yHome);b.putInt("ys",ySettings);b.putBoolean("access",accessOpen);b.putBoolean("privacy",privacyOpen);b.putBoolean("village",village);b.putInt("villageLeaves",seenEarned);}
    @Override public void onBackPressed(){if(!village){showVillage();}else super.onBackPressed();}
    private void rememberScroll(){if(scroll!=null){if(settings)ySettings=scroll.getScrollY();else yHome=scroll.getScrollY();}}
    private void showPage(boolean goSettings){rememberScroll();village=false;settings=goSettings;draw();}
    private void showVillage(){rememberScroll();village=true;settings=false;draw();}
    private void redraw(){rememberScroll();draw();}
    @SuppressWarnings("deprecation") private void draw(){
        root=u.col();root.setBackgroundColor(HomeUi.PAPER);if(Build.VERSION.SDK_INT>=29)root.setForceDarkAllowed(false);setContentView(root);
        final int flags=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        getWindow().getDecorView().setSystemUiVisibility(flags);
        getWindow().setStatusBarColor(Color.TRANSPARENT);getWindow().setNavigationBarColor(Color.TRANSPARENT);
        root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
        root.requestApplyInsets();
        scroll=null;body=null;
        if(village){renderVillage();}else{
        LinearLayout head=u.row();u.pad(head,18,3);head.setMinimumHeight(u.dp(54));
        View mark=u.icon(settings?"bell":"note",HomeUi.LEAF,25);head.addView(mark,new LinearLayout.LayoutParams(u.dp(25),u.dp(25)));
        u.space(head,7);TextView brand=u.title(settings?"알림 설정":"하루 일기장",20);u.weight(head,brand);
        if(!settings){
            LocalDate shown=LocalDate.parse(date);TextView cal=u.button(shown.format(DateTimeFormatter.ofPattern("M.d E",Locale.KOREAN)),HomeUi.PAPER,HomeUi.INK,this::pickDate);
            u.startIcon(cal,"calendar",HomeUi.LEAF,18,7);u.pad(cal,8,3);cal.setContentDescription(date+" 날짜 선택");head.addView(cal);
        }
        root.addView(head);
        scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);scroll.setClipToPadding(false);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        body=u.col();body.setClipToPadding(false);body.setClipChildren(false);u.pad(body,18,3);scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        if(settings)renderSettings();else renderDay();
        u.space(body,20);final ScrollView target=scroll;int pos=settings?ySettings:yHome;
        target.post(()->target.scrollTo(0,pos));
        }
        u.divider(root);LinearLayout nav=u.row();u.pad(nav,7,2);nav.setBackgroundColor(HomeUi.CARD);
        addNav(nav,"내 마을","home",village,this::showVillage);addNav(nav,"하루 기록","note",!village&&!settings,()->showPage(false));addNav(nav,"알림 설정","bell",settings,()->showPage(true));addNav(nav,"진료 보고서","report",false,this::openReport);
        root.addView(nav);
    }
    /* The launcher is a playable map, not an illustration inside the diary's scroll view. */
    private static final int FOREST_INK=0xff343f32, LINEN=0xfffff2cf, TEAL_INK=0xff304d45;
    private static final String[] CHAPTER={"찻집 터","들꽃밭","우편 오두막","나무다리","유리 온실","연못 독서터","마을 장터"};

    private void renderVillage(){
        VillageProgress.Snapshot state=VillageProgress.snapshot(this);
        FrameLayout map=new FrameLayout(this);
        root.addView(map,new LinearLayout.LayoutParams(-1,0,1));
        VillageSceneView scene=new VillageSceneView(this);scene.setProgress(state);
        map.addView(scene,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout top=u.row();top.setGravity(Gravity.TOP);top.setClipToPadding(false);u.pad(top,12,10);
        map.addView(top,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP));
        LinearLayout plaque=u.col();plaque.setGravity(Gravity.CENTER_VERTICAL);u.pad(plaque,15,6);
        TextView name=u.title("하루숲 마을",21);name.setTextColor(FOREST_INK);plaque.addView(name);
        TextView chapter=u.text("Lv. "+state.stage+"   "+CHAPTER[state.stage-1],12,0xff514936,true);plaque.addView(chapter);
        plaque.setMinimumHeight(u.dp(51));u.click(plaque,LINEN,10,()->showAlmanac());
        wood(plaque,0);plaque.setContentDescription("하루숲 마을, "+state.stage+"단계, 마을 성장 안내");
        top.addView(plaque,new LinearLayout.LayoutParams(-2,-2));
        top.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));
        LinearLayout pouch=u.row();u.pad(pouch,10,5);
        pouch.addView(u.icon("leaf",0xff436345,20),new LinearLayout.LayoutParams(u.dp(22),u.dp(22)));u.space(pouch,5);
        LinearLayout pouchCopy=u.col();pouchCopy.setGravity(Gravity.CENTER);
        pouchCopy.addView(u.text(String.valueOf(state.available),17,FOREST_INK,true));
        pouchCopy.addView(u.text("꾸미기",12,0xff49553d,true));pouch.addView(pouchCopy);
        pouch.setMinimumHeight(u.dp(50));u.click(pouch,LINEN,10,this::showDecorations);wood(pouch,1);
        pouch.setContentDescription("마을 꾸미기, 남은 잎사귀 "+state.available+"장");top.addView(pouch);

        // Both paths ask before writing, including when a single medication schedule exists.
        LinearLayout rail=u.col();u.pad(rail,14,12);
        map.addView(rail,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
        LinearLayout actions=u.row();
        TextView medication=fieldAction("복약 기록","pill",false,this::chooseMedication);
        TextView mood=fieldAction("마음 기록","heart",true,()->quick("MOOD","manual_mood","마음 체크인",12));
        u.weight(actions,medication);u.space(actions,8);u.weight(actions,mood);
        if(seenEarned>=0&&state.earned>seenEarned){
            TextView receipt=u.text("잎사귀 +"+(state.earned-seenEarned),14,FOREST_INK,true);
            receipt.setGravity(Gravity.CENTER);u.pad(receipt,12,5);receipt.setBackground(u.bg(LINEN,20,false));
            receipt.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            LinearLayout.LayoutParams cap=new LinearLayout.LayoutParams(-2,-2);cap.gravity=Gravity.CENTER_HORIZONTAL;cap.bottomMargin=u.dp(6);rail.addView(receipt,cap);
            int timeout=4200;
            if(Build.VERSION.SDK_INT>=29){
                android.view.accessibility.AccessibilityManager accessibility=getSystemService(android.view.accessibility.AccessibilityManager.class);
                if(accessibility!=null)timeout=accessibility.getRecommendedTimeoutMillis(timeout,android.view.accessibility.AccessibilityManager.FLAG_CONTENT_TEXT);
            }
            receipt.postDelayed(()->receipt.setVisibility(View.GONE),timeout);
        }
        seenEarned=state.earned;rail.addView(actions);
    }
    private TextView fieldAction(String label,String icon,boolean dark,Runnable action){
        int ink=dark?0xfffff5df:TEAL_INK;
        TextView t=u.button(label,LINEN,ink,action);
        HaruTypography.apply(t,21);t.setGravity(Gravity.CENTER);t.setMinHeight(u.dp(56));u.pad(t,13,7);
        u.startIcon(t,icon,ink,21,3);wood(t,dark?3:2);return t;
    }
    private void wood(View target,int style){
        target.setBackground(new RippleDrawable(ColorStateList.valueOf(style==3?0x33ffffff:0x253a5143),
                new VillageSign(style,getResources().getDisplayMetrics().density),null));
    }
    /* Reusable scrollable, bottom-aligned stationery. Large fonts can scroll the sheet instead of
       losing its buttons. No dismiss sound, nudge, keyboard, opaque full-screen interstitial. */
    private final class FieldSheet {
        final Dialog dialog=new Dialog(MainActivity.this);
        final LinearLayout list=u.col();
        FieldSheet(String title,String subtitle){
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout page=u.col();page.setPadding(u.dp(19),u.dp(12),u.dp(19),u.dp(14));
            page.setBackground(u.bg(0xfffffae9,18,false));
            LinearLayout heading=u.row();TextView titleView=u.title(title,23);u.heading(titleView);u.weight(heading,titleView);
            TextView close=u.button("닫기",0xfffffae9,TEAL_INK,dialog::dismiss);u.pad(close,6,4);close.setMinWidth(u.dp(48));close.setTextSize(14);heading.addView(close);
            page.addView(heading);TextView intro=u.text(subtitle,14,HomeUi.QUIET,false);page.addView(intro);u.space(page,9);page.addView(list);
            ScrollView scrollSheet=new ScrollView(MainActivity.this);scrollSheet.setBackgroundColor(Color.TRANSPARENT);scrollSheet.setVerticalScrollBarEnabled(false);
            scrollSheet.addView(page);dialog.setContentView(scrollSheet);dialog.setCanceledOnTouchOutside(true);
        }
        void row(String glyph,String label,String details,String right,boolean enabled,Runnable click){
            u.divider(list);LinearLayout row=u.row();u.pad(row,4,8);row.setMinimumHeight(u.dp(60));
            int ink=enabled?TEAL_INK:0xff58614d;
            FrameLayout patch=new FrameLayout(MainActivity.this);patch.setBackground(u.bg(0xffe4ead2,12,false));
            patch.addView(u.icon(glyph,ink,22),new FrameLayout.LayoutParams(u.dp(22),u.dp(22),Gravity.CENTER));
            row.addView(patch,new LinearLayout.LayoutParams(u.dp(36),u.dp(36)));u.space(row,10);
            LinearLayout labels=u.col();labels.addView(u.text(label,16,FOREST_INK,true));
            if(!details.isEmpty())labels.addView(u.text(details,13,HomeUi.QUIET,false));u.weight(row,labels);
            if(!right.isEmpty()){u.space(row,5);row.addView(u.text(right,14,ink,true));}
            if(enabled){u.click(row,0xfffffae9,5,click);row.setContentDescription(label+", "+details+", "+right);}
            else{row.setFocusable(true);row.setContentDescription(label+", "+details+", "+right);row.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);}
            list.addView(row);
        }
        void open(){
            Window w=dialog.getWindow();if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);
                w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND|WindowManager.LayoutParams.FLAG_SECURE);
                WindowManager.LayoutParams lp=w.getAttributes();lp.dimAmount=.34f;lp.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL;w.setAttributes(lp);}
            dialog.show();if(w!=null)w.setLayout(Math.min(u.dp(470),getResources().getDisplayMetrics().widthPixels),-2);
        }
    }
    private void showAlmanac(){
        VillageProgress.Snapshot state=VillageProgress.snapshot(this);
        FieldSheet sheet=new FieldSheet("하루숲 마을 수첩","Lv. "+state.stage+" · "+CHAPTER[state.stage-1]);
        sheet.row("leaf","지금까지 모은 잎사귀",state.earned+"장 중 "+state.available+"장을 꾸미기에 쓸 수 있어요.","",false,()->{});
        sheet.row("home","자라는 마을",state.nextThreshold<0?"마을의 모든 풍경이 열렸어요.":"잎사귀를 총 "+state.nextThreshold+"장 모으면 "+CHAPTER[state.stage]+" 풍경이 생겨요.","",false,()->{});
        TextView note=u.text("복약·마음·수면·산책을 기록하면 하루에 종류별로 한 장씩 남아요. 점수나 복용 여부는 상관없고, 쉬는 날에도 마을은 그대로예요.",14,HomeUi.QUIET,false);
        u.space(sheet.list,10);sheet.list.addView(note);sheet.open();
    }
    private void showDecorations(){
        VillageProgress.Snapshot state=VillageProgress.snapshot(this);
        FieldSheet sheet=new FieldSheet("마을 꾸미기","내 잎사귀 "+state.available+"장  ·  한 번 놓은 장식은 계속 남아요.");
        for(VillageProgress.Decoration item:VillageProgress.decorations()){
            boolean owned=state.hasDecoration(item.id),can=!owned&&state.available>=item.cost;
            String description="flowerbed".equals(item.id)?"꽃이 모여 피는 작은 자리":"lantern".equals(item.id)?"길가에 켜지는 따뜻한 빛":"쉬었다 가는 나무 의자";
            sheet.row(item.id,item.name,description,owned?"놓았어요":can?item.cost+"장 · 놓기":item.cost+"장 필요",can,()->{
                if(VillageProgress.buy(this,item.id)){sheet.dialog.dismiss();draw();
                    Toast.makeText(this,item.name+" 장식을 마을에 놓았어요.",Toast.LENGTH_SHORT).show();}
                else{sheet.dialog.dismiss();showDecorations();}
            });
        }
        sheet.open();
    }
    private void chooseMedication(){
        List<Schedule> meds=new ArrayList<>();for(Schedule s:Store.getSchedules(this))if(Schedule.MEDICATION.equals(s.type))meds.add(s);
        if(meds.size()==1){Schedule only=meds.get(0);quick("MEDICATION",only.id,only.label,only.hour);return;}
        FieldSheet sheet=new FieldSheet("어떤 복약 기록인가요?",meds.isEmpty()?"나에게 맞는 복약 항목을 먼저 만들어 주세요.":"기록할 항목을 고르면 시간 선택창이 열려요.");
        if(meds.isEmpty())sheet.row("plus","복약 항목 만들기","","추가",true,()->{sheet.dialog.dismiss();showPage(true);editSchedule(null);});
        else{Map<String,JSONObject> logs=new HashMap<>();JSONArray entries=Store.getDay(this,Store.today()).optJSONArray("meds");
            if(entries!=null)for(int i=0;i<entries.length();i++){JSONObject o=entries.optJSONObject(i);if(o!=null)logs.put(o.optString("scheduleId"),o);}
            for(Schedule med:meds){JSONObject recorded=logs.get(med.id);
                sheet.row("pill",med.label,recorded!=null?medSummary(recorded):"예정 "+clock(med.hour,med.minute),recorded!=null?"수정":"선택",true,()->{sheet.dialog.dismiss();quick("MEDICATION",med.id,med.label,med.hour);});}
        }
        sheet.open();
    }
    private void addNav(LinearLayout nav,String title,String glyph,boolean active,Runnable action){
        int tone=active?HomeUi.LEAF:HomeUi.QUIET;
        TextView t=u.button(title,HomeUi.CARD,tone,action);t.setTextSize(12);u.pad(t,3,4);t.setMinHeight(u.dp(52));
        t.setCompoundDrawables(null,u.glyph(glyph,tone,20),null,null);t.setCompoundDrawablePadding(u.dp(1));
        if(active)t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x26385a49),new Stationery(2,u.dp(1)),null));
        t.setSelected(active);t.setContentDescription(title+(active?", 현재 화면":""));u.weight(nav,t);
    }
    private void section(String s){
        u.space(body,17);TextView t=u.title(s,20);u.heading(t);body.addView(t);u.space(body,7);
    }
    private void info(LinearLayout box,String s){box.addView(u.text(s,14,HomeUi.QUIET,false));}
    private void renderDay(){
        final boolean today=date.equals(Store.today());final JSONObject day=Store.getDay(this,date);
        final boolean checked=day.has("mood")||day.has("energy")||day.has("pleasure");
        // On first launch the notification-first path is discoverable; dismissal has no cost.
        if(today&&!notificationsAllowed()&&!getSharedPreferences("ui",MODE_PRIVATE).getBoolean("invite_hidden",false)){
            LinearLayout invite=u.row();u.space(body,4);
            TextView choose=u.button("알림에서 바로 기록하기",HomeUi.PAPER,HomeUi.LEAF,()->showPage(true));choose.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            u.pad(choose,2,2);u.startIcon(choose,"bell",HomeUi.LEAF,17,7);u.weight(invite,choose);
            TextView later=u.button("나중에",HomeUi.PAPER,HomeUi.QUIET,()->{getSharedPreferences("ui",MODE_PRIVATE).edit().putBoolean("invite_hidden",true).apply();redraw();});
            later.setContentDescription("알림 설정 안내 닫기");later.setMinWidth(u.dp(48));u.pad(later,4,3);later.setTextSize(13);invite.addView(later);body.addView(invite);
        }
        u.space(body,16);LinearLayout journal=u.row();TextView leaf=u.title(today?"오늘의 기록":LocalDate.parse(date).format(DateTimeFormatter.ofPattern("M월 d일",Locale.KOREAN))+"의 기록",20);u.heading(leaf);u.weight(journal,leaf);
        if(!today){TextView home=u.button("오늘",HomeUi.PAPER,HomeUi.LEAF,()->setDate(LocalDate.now()));u.pad(home,4,3);home.setMinWidth(u.dp(48));home.setContentDescription("오늘 날짜로 돌아가기");journal.addView(home);}
        journal.addView(dayArrow(true,true),new LinearLayout.LayoutParams(u.dp(48),u.dp(48)));
        journal.addView(dayArrow(false,!today),new LinearLayout.LayoutParams(u.dp(48),u.dp(48)));body.addView(journal);
        if(!today){info(body,"복약 항목은 현재 알림 목록이에요. 기억나는 것만 남겨요.");u.space(body,6);}
        journalRule();
        recordRow("heart","마음",checked?("기분 "+scoreText(day,"mood")+"   에너지 "+scoreText(day,"energy")+"   흥미 "+scoreText(day,"pleasure")):"기분, 에너지, 흥미",checked?"수정":"기록",()->quick("MOOD","manual_mood","마음 체크인",12));
        JSONArray entries=day.optJSONArray("meds");Map<String,JSONObject> meds=new LinkedHashMap<>();
        if(entries!=null)for(int i=0;i<entries.length();i++){JSONObject o=entries.optJSONObject(i);if(o!=null)meds.put(o.optString("scheduleId"),o);}
        List<Schedule> schedules=Store.getSchedules(this);int medCount=0;
        for(Schedule s:schedules){if(!Schedule.MEDICATION.equals(s.type))continue;
            JSONObject m=meds.remove(s.id);String caption=m==null?s.label:m.optString("label",s.label);
            recordRow("pill",caption,m==null?(s.enabled?"복약 기록 없음":"알림 꺼짐  /  직접 기록 가능"):medSummary(m),m==null?"기록":"수정",()->quick("MEDICATION",s.id,caption,s.hour));medCount++;}
        for(JSONObject m:meds.values()){String n=m.optString("label","복약");recordRow("pill",n,medSummary(m),"수정",()->quick("MEDICATION",m.optString("scheduleId"),n,m.optInt("hour",8)));medCount++;}
        if(medCount==0)recordRow("pill","복약 항목","내 복약 시간에 맞춰 추가해요.","추가",()->editSchedule(null));
        String sleep=day.has("sleepMinutes")?duration(day.optInt("sleepMinutes")):"";
        if(day.has("bedHour")||day.has("wakeHour")){
            String bed=day.has("bedHour")?(day.has("bedMinute")?clock(day.optInt("bedHour"),day.optInt("bedMinute")):hourText(day.optInt("bedHour"))):"미기록";
            String wake=day.has("wakeHour")?(day.has("wakeMinute")?clock(day.optInt("wakeHour"),day.optInt("wakeMinute")):hourText(day.optInt("wakeHour"))):"미기록";
            sleep+=(sleep.isEmpty()?"":"   ")+"취침 "+bed+"   기상 "+wake;
        }
        recordRow("moon","수면",sleep.isEmpty()?"잠든 때와 일어난 때":sleep,sleep.isEmpty()?"기록":"수정",()->quick("SLEEP","manual_sleep","수면",8));
        String walk=day.has("walkMinutes")?"산책 "+duration(day.optInt("walkMinutes")):"";
        if(day.has("sunlightMinutes"))walk+=(walk.isEmpty()?"":"   ")+"햇빛 "+duration(day.optInt("sunlightMinutes"));
        recordRow("sun","산책과 햇빛",walk.isEmpty()?"걸은 시간과 햇빛을 본 시간":walk,walk.isEmpty()?"기록":"수정",()->quick("WALK","manual_walk","산책과 햇빛",17));
        final String note=day.optString("note","").trim();
        recordRow("note","날짜 메모",note.isEmpty()?"점수로 담기 어려웠던 일":note,note.isEmpty()?"추가":"열기",
                ()->{if(note.isEmpty())quick("NOTE","manual_note","날짜 메모",12);else showNote(note);});
    }
    private View dayArrow(boolean previous,boolean enabled){
        FrameLayout f=new FrameLayout(this);View i=u.icon(previous?"chevron-left":"chevron-right",HomeUi.INK,17);
        f.addView(i,new FrameLayout.LayoutParams(u.dp(18),u.dp(18),Gravity.CENTER));f.setContentDescription(previous?"이전 날짜":"다음 날짜");
        u.click(f,HomeUi.PAPER,12,()->move(previous?-1:1));f.setEnabled(enabled);f.setAlpha(enabled?1f:.35f);return f;
    }
    private static String scoreText(JSONObject day,String key){return day.has(key)?day.optInt(key)+"/5":"미기록";}
    private String medSummary(JSONObject m){return "skipped".equals(m.optString("status"))?"미복용으로 기록":"taken".equals(m.optString("status"))&&m.has("hour")?hourText(m.optInt("hour"))+" 복용":"복약 기록 없음";}
    private void recordRow(String icon,String title,String summary,String action,Runnable call){
        LinearLayout row=u.row();row.setMinimumHeight(u.dp(62));u.pad(row,2,9);
        FrameLayout iconPatch=new FrameLayout(this);int patch="moon".equals(icon)?HomeUi.LILAC:"sun".equals(icon)?HomeUi.HONEY:"note".equals(icon)?HomeUi.ROSE:HomeUi.SAGE;
        iconPatch.setBackground(u.bg(patch,11,false));iconPatch.addView(u.icon(icon,HomeUi.LEAF,20),new FrameLayout.LayoutParams(u.dp(21),u.dp(21),Gravity.CENTER));
        row.addView(iconPatch,new LinearLayout.LayoutParams(u.dp(32),u.dp(32)));u.space(row,10);
        LinearLayout copy=u.col();copy.addView(u.text(title,16,HomeUi.INK,true));
        TextView words=u.text(summary,13,HomeUi.QUIET,false);words.setMaxLines(2);words.setEllipsize(TextUtils.TruncateAt.END);copy.addView(words);u.weight(row,copy);
        u.space(row,5);TextView chip=u.text(action,13,HomeUi.LEAF,true);row.addView(chip);u.space(row,3);
        row.addView(u.icon("chevron-right",HomeUi.LEAF,13),new LinearLayout.LayoutParams(u.dp(13),u.dp(13)));
        // Whole row, not a tiny trailing link, is the touch and TalkBack target.
        row.setContentDescription(title+", "+("note".equals(icon)&&"열기".equals(action)?"저장된 메모":"".equals(summary)?"기록 없음":summary)+", "+action);row.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        u.click(row,HomeUi.PAPER,6,call);body.addView(row);journalRule();
    }
    private void journalRule(){
        View rule=new View(this);rule.setBackground(new Stationery(4,u.dp(1)));rule.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        body.addView(rule,new LinearLayout.LayoutParams(-1,u.dp(1)));
    }
    private void showNote(String note){
        ScrollView frame=new ScrollView(this);TextView v=u.text(note,16,HomeUi.INK,false);u.pad(v,20,8);v.setTextIsSelectable(true);frame.addView(v);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("이날의 메모").setView(frame).setNegativeButton("닫기",null)
                .setNeutralButton("수정·삭제",(d,w)->startActivity(new Intent(this,QuickLogActivity.class)
                        .putExtra("type","NOTE").putExtra("date",date).putExtra("scheduleId","manual_note").putExtra("label","날짜 메모").putExtra("editExistingNote",true)))
                .setPositiveButton("메모 더하기",(d,w)->quick("NOTE","manual_note","날짜 메모",12)).create();
        if(dialog.getWindow()!=null)dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dialog.show();
    }
    private void move(int days){LocalDate d=LocalDate.parse(date).plusDays(days);if(d.isAfter(LocalDate.now()))return;rememberScroll();date=d.toString();followToday=date.equals(Store.today());draw();}
    private void setDate(LocalDate d){date=d.toString();followToday=date.equals(Store.today());yHome=0;draw();}
    private void pickDate(){LocalDate d=LocalDate.parse(date);DatePickerDialog picker=new DatePickerDialog(this,(v,y,m,dd)->setDate(LocalDate.of(y,m+1,dd)),d.getYear(),d.getMonthValue()-1,d.getDayOfMonth());picker.getDatePicker().setMaxDate(System.currentTimeMillis());picker.show();}
    private void quick(String type,String id,String label,int hour){
        Intent i=new Intent(this,QuickLogActivity.class);i.putExtra("type",type);i.putExtra("date",village?Store.today():date);i.putExtra("scheduleId",id);i.putExtra("label",label);i.putExtra("hour",hour);startActivity(i);
    }
    private void openReport(){startActivity(new Intent(this,ReportActivity.class).putExtra("endDate",village?Store.today():date));}
    private static String clock(int h,int m){return String.format(Locale.KOREAN,"%02d:%02d",h,m);}
    private static String hourText(int h){return (h<12?"오전 ":"오후 ")+(h%12==0?12:h%12)+"시";}
    private static String duration(int mins){return mins<60?mins+"분":mins/60+"시간"+(mins%60==0?"":" "+mins%60+"분");}
    private void renderSettings(){
        u.space(body,10);TextView title=u.title("알림을 받을 시간",27);u.heading(title);body.addView(title);
        u.space(body,4);info(body,"필요한 알림만 켜 두세요. 꺼 둬도 기록은 그대로예요.");
        u.space(body,13);
        LinearLayout access=u.col();access.setBackground(u.bg(HomeUi.SAGE,16,false));u.pad(access,14,9);
        if(notificationsAllowed()){
            LinearLayout bar=u.row();bar.addView(u.icon("bell",HomeUi.LEAF,19),new LinearLayout.LayoutParams(u.dp(19),u.dp(19)));u.space(bar,7);
            u.weight(bar,u.text("휴대폰 알림 켜짐",15,HomeUi.LEAF,true));
            TextView more=u.button(accessOpen?"접기":"자세히",HomeUi.SAGE,HomeUi.LEAF,()->{accessOpen=!accessOpen;redraw();});u.pad(more,4,4);more.setMinWidth(u.dp(48));bar.addView(more);access.addView(bar);
        }else{
            access.addView(u.text("휴대폰 알림이 꺼져 있어요.",16,HomeUi.INK,true));u.space(access,3);
            info(access,"아래에서 시간을 정한 뒤 알림을 허용하면, 앱을 찾지 않고 바로 기록할 수 있어요.");u.space(access,7);
            access.addView(u.button("휴대폰 알림 허용",HomeUi.LEAF,Color.WHITE,this::enableNotifications));
        }
        if(accessOpen&&notificationsAllowed()){
            if(Build.VERSION.SDK_INT>=31&&!ReminderScheduler.hasExactAccess(this)){
                info(access,"현재는 절전 상태에서 알림이 늦을 수 있어요. 원하면 정확한 시각 알림을 허용하세요.");
                access.addView(u.button("정확한 시각 설정",HomeUi.SAGE,HomeUi.LEAF,this::requestExactTime));
            }else info(access,"켜 둔 항목만 정한 시각에 알려요.");
        }
        body.addView(access);section("복약 알림");u.divider(body);
        List<Schedule> schedules=Store.getSchedules(this);boolean any=false;
        for(Schedule s:schedules)if(Schedule.MEDICATION.equals(s.type)){showSchedule(s);any=true;}
        if(!any){u.space(body,8);info(body,"등록한 복약 알림이 없어요.");}
        TextView add=u.button("복약 알림 추가",HomeUi.PAPER,HomeUi.LEAF,()->editSchedule(null));
        add.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);u.startIcon(add,"plus",HomeUi.LEAF,17,7);u.pad(add,3,3);body.addView(add);
        section("마음과 생활");u.divider(body);for(Schedule s:schedules)if(!Schedule.MEDICATION.equals(s.type))showSchedule(s);
        section("내 마을");LinearLayout movement=u.row();u.pad(movement,1,7);
        LinearLayout mwords=u.col();mwords.addView(u.text("장면 움직임",16,HomeUi.INK,true));
        mwords.addView(u.text("꺼 두면 고양이와 마을 풍경이 잔잔한 그림으로 남아요.",13,HomeUi.QUIET,false));u.weight(movement,mwords);
        Switch motion=new Switch(this);motion.setMinWidth(u.dp(48));motion.setMinHeight(u.dp(48));motion.setContentDescription("고양이와 마을의 움직임");
        motion.setChecked(getSharedPreferences("ui",MODE_PRIVATE).getBoolean("scene_motion",true));
        motion.setOnCheckedChangeListener((button,on)->getSharedPreferences("ui",MODE_PRIVATE).edit().putBoolean("scene_motion",on).apply());
        movement.addView(motion);body.addView(movement);
        u.space(body,15);TextView privacy=u.button(privacyOpen?"내 기록 보관 안내 접기":"내 기록은 어디에 보관되나요?",HomeUi.PAPER,HomeUi.QUIET,()->{privacyOpen=!privacyOpen;redraw();});
        privacy.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);u.startIcon(privacy,"lock",HomeUi.QUIET,17,7);u.pad(privacy,2,4);body.addView(privacy);
        if(privacyOpen){
            info(body,"로그인이나 서버 전송 없이 이 기기에 저장해요. 진료 보고서는 공유 대상을 직접 고를 때만 전달돼요.");
            u.space(body,6);info(body,"휴대폰 설정에서 알림 내용의 잠금화면 표시를 바꿀 수 있어요. 앱 데이터나 앱을 삭제하면 기록이 지워질 수 있어요.");
            u.space(body,6);info(body,"기분과 생활을 돌아보는 기록 도구예요. 진단이나 복약 지시를 대신하지 않아요.");
        }
    }
    private void showSchedule(Schedule s){
        LinearLayout lane=u.row();LinearLayout edit=u.row();u.pad(edit,2,7);edit.setMinimumHeight(u.dp(66));
        LinearLayout words=u.col();TextView named=u.text(s.label,16,HomeUi.INK,true);words.addView(named);
        TextView timing=u.text(clock(s.hour,s.minute)+(s.enabled?"  매일":"  알림 꺼짐"),14,HomeUi.QUIET,false);words.addView(timing);u.weight(edit,words);
        edit.addView(u.icon("chevron-right",HomeUi.QUIET,14),new LinearLayout.LayoutParams(u.dp(15),u.dp(15)));
        u.click(edit,HomeUi.PAPER,7,()->editSchedule(s));edit.setContentDescription(s.label+", "+clock(s.hour,s.minute)+", 설정 변경");
        u.weight(lane,edit);u.space(lane,10);
        Switch on=new Switch(this);on.setMinHeight(u.dp(48));on.setMinWidth(u.dp(48));on.setContentDescription(s.label+" 알림 사용");
        on.setChecked(s.enabled);lane.addView(on);body.addView(lane);u.divider(body);
        on.setOnCheckedChangeListener((v,checked)->saveSchedule(new Schedule(s.id,s.label,s.type,s.hour,s.minute,checked),false));
    }
    private void notifyNow(Schedule s){
        if(!notificationsAllowed()){enableNotifications();return;}
        boolean ok=ReminderScheduler.showNow(this,s.id);Toast.makeText(this,ok?"알림창에서 기록할 수 있어요.":"알림을 표시할 수 없어요. 알림 설정을 확인해 주세요.",Toast.LENGTH_SHORT).show();
    }
    private void editSchedule(Schedule old){
        final boolean add=old==null,med=add||Schedule.MEDICATION.equals(old.type);
        final int[] time={add?12:old.hour,add?30:old.minute};
        LinearLayout form=u.col();u.pad(form,19,10);form.setFocusableInTouchMode(true);
        final EditText name=new EditText(this);name.setSingleLine(true);name.setTextSize(16);name.setTextColor(HomeUi.INK);
        ScrollView sc=new ScrollView(this);sc.addView(form);
        TextView meal=u.text(med?"알림 이름":"알림 항목",13,HomeUi.QUIET,true);form.addView(meal);
        if(med){name.setHint("예: 점심 식후");name.setText(add?"점심 식후":old.label);name.setContentDescription("복약 알림 이름");
            name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});form.addView(name);}
        else form.addView(u.text(old.label,18,HomeUi.INK,true));
        u.space(form,11);form.addView(u.text("알림 받을 시각",13,HomeUi.QUIET,true));u.space(form,4);
        TextView tm=u.button(clock(time[0],time[1]),HomeUi.SAGE,HomeUi.INK,()->{});tm.setTextSize(20);tm.setContentDescription("알림 시각 "+tm.getText()+" 변경");
        tm.setOnClickListener(v->new TimePickerDialog(this,(picker,h,m)->{time[0]=h;time[1]=m;tm.setText(clock(h,m));tm.setContentDescription("알림 시각 "+tm.getText()+" 변경");},time[0],time[1],false).show());
        form.addView(tm);u.space(form,6);
        if(add){
            // Editable names and local times, not dosing suggestions. No typing required.
            LinearLayout presets=u.row();String[] labels={"아침 식후","점심 식후","저녁 식후"};int[] at={8,12,19};
            for(int x=0;x<3;x++){final int j=x;TextView v=u.button(labels[x],HomeUi.PAPER,HomeUi.LEAF,()->{
                name.setText(labels[j]);time[0]=at[j];time[1]=(j==1?30:0);tm.setText(clock(time[0],time[1]));tm.setContentDescription("알림 시각 "+tm.getText()+" 변경");});
                u.pad(v,2,4);u.weight(presets,v);}form.addView(presets);info(form,"예시 이름과 시각이에요. 내 일정에 맞게 바꿔요.");
        }else if(old.enabled){u.space(form,2);form.addView(u.button("오늘 기록 알림 받기",HomeUi.PAPER,HomeUi.LEAF,()->{
                if(time[0]!=old.hour||time[1]!=old.minute||(med&&!old.label.equals(name.getText().toString().trim()))){
                    Toast.makeText(this,"바꾼 설정을 먼저 저장한 뒤 알림을 확인해 주세요.",Toast.LENGTH_SHORT).show();return;
                }
                notifyNow(old);
            }));}
        AlertDialog.Builder builder=new AlertDialog.Builder(this).setTitle(add?"복약 알림 추가":"알림 설정").setView(sc).setNegativeButton("취소",null).setPositiveButton("저장",null);
        if(!add&&med)builder.setNeutralButton("삭제",(d,w)->confirmRemove(old));
        AlertDialog dialog=builder.create();dialog.setOnShowListener(d->{
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
                String text=med?name.getText().toString().trim():old.label;
                if(text.isEmpty()){name.setError("알림 이름을 입력해 주세요.");name.requestFocus();return;}
                if(med){for(Schedule existing:Store.getSchedules(this)){
                    if((add||!existing.id.equals(old.id))&&Schedule.MEDICATION.equals(existing.type)
                            &&existing.hour==time[0]&&existing.minute==time[1]&&text.equals(existing.label)){
                        name.setError("같은 이름과 시각의 알림이 있어요. 그 항목을 켜거나 이름을 구분해 주세요.");name.requestFocus();return;
                    }
                }}
                Schedule s=new Schedule(add?"med_"+UUID.randomUUID():old.id,text,add?"MEDICATION":old.type,time[0],time[1],add||old.enabled);
                saveSchedule(s,false);dialog.dismiss();Toast.makeText(this,"알림 설정을 저장했어요.",Toast.LENGTH_SHORT).show();
            });
        });dialog.show();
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

/** Painted field-journal materials shared by the panorama label, writing paper and active tab. */
final class Stationery extends Drawable {
    private final int mode;private final float d;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);private final Path path=new Path();
    Stationery(int mode,float densityPx){this.mode=mode;this.d=Math.max(1,densityPx);}
    @Override public void setAlpha(int v){} @Override public void setColorFilter(ColorFilter f){} @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    private void fill(int color){p.setStyle(Paint.Style.FILL);p.setColor(color);}
    private void edge(int color,float width){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(d*width);p.setColor(color);p.setStrokeCap(Paint.Cap.ROUND);}
    @Override public void draw(Canvas c){
        Rect b=getBounds();float w=b.width(),h=b.height();c.save();c.translate(b.left,b.top);
        if(mode==0){ // small field sign, not a badge floating on a photo
            path.rewind();path.moveTo(0,4*d);path.lineTo(w-6*d,2*d);path.lineTo(w,5*d);path.lineTo(w-d,h-3*d);
            path.lineTo(3*d,h);path.close();fill(0xffe8d6aa);c.drawPath(path,p);edge(0xff93876b,.85f);c.drawPath(path,p);
            fill(0xff89795a);c.drawCircle(4.6f*d,h*.52f,.95f*d,p);c.drawCircle(w-4.6f*d,h*.50f,.95f*d,p);
        }else if(mode==1){ // a single loose notebook leaf, slightly deckled lower edge
            path.rewind();path.moveTo(0,4*d);path.lineTo(w-11*d,0);path.lineTo(w,10*d);path.lineTo(w-2*d,h-4*d);
            path.lineTo(w*.72f,h-2*d);path.lineTo(w*.3f,h-3*d);path.lineTo(2*d,h);path.close();
            fill(0xfffffdf3);c.drawPath(path,p);edge(0xffccc7ac,.75f);c.drawPath(path,p);
            edge(0xffc8bda4,.75f);c.drawLine(w-11*d,d,w-11*d,9*d,p);c.drawLine(w-11*d,9*d,w-d,10*d,p);
        }else if(mode==2){fill(HomeUi.CARD);c.drawRect(0,0,w,h,p);fill(HomeUi.LEAF);c.drawRoundRect(w*.38f,h-2.5f*d,w*.62f,h,1.2f*d,1.2f*d,p);
        }else if(mode==3){fill(HomeUi.LEAF);c.drawRoundRect(0,0,w,h,5*d,5*d,p);
            // Bookcloth and a linen bookmark set this action apart from standard capsule buttons.
            edge(0xff738776,.7f);c.drawLine(6*d,3*d,6*d,h-3*d,p);
            path.rewind();path.moveTo(w-32*d,0);path.lineTo(w-22*d,0);path.lineTo(w-22*d,13*d);path.lineTo(w-27*d,10*d);path.lineTo(w-32*d,14*d);path.close();
            fill(0xffc9c8a5);c.drawPath(path,p);
        }else{edge(0xffd1d4c4,.75f);for(float x=0;x<w;x+=7*d)c.drawLine(x,h/2,Math.min(w,x+3.2f*d),h/2,p);}
        c.restore();
    }
}

/** Cut wood signs for the map HUD, with a single contour, inked edge and tiny side pegs. */
final class VillageSign extends Drawable {
    private final int kind;private final float d;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);private final Path shape=new Path();
    VillageSign(int kind,float density){this.kind=kind;d=density;}
    @Override public void setAlpha(int a){} @Override public void setColorFilter(ColorFilter f){}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    private void fill(int a){p.setColor(a);p.setStyle(Paint.Style.FILL);}
    @Override public void draw(Canvas c){
        Rect b=getBounds();if(b.isEmpty())return;c.save();c.translate(b.left,b.top);
        float w=b.width(),h=b.height(),e=d*1.2f,r=Math.min(9*d,h*.2f);
        shape.rewind();shape.moveTo(e+r,e+1.4f*d);shape.lineTo(w-r*1.5f,e);
        shape.quadTo(w-e,e,w-e,e+r);shape.lineTo(w-e,h-e-r);shape.quadTo(w-e,h-e,w-r,h-e);
        shape.lineTo(r*1.4f,h-e-1.1f*d);shape.quadTo(e,h-e,e,h-r-1.1f*d);
        shape.lineTo(e,e+r);shape.quadTo(e,e+1.4f*d,r+e,e+1.4f*d);shape.close();
        boolean dark=kind==3;
        int face=dark?0xff36594e:kind==0?0xfff6e4b8:kind==1?0xfff0f2d9:0xfffff2d4;
        fill(face);c.drawPath(shape,p);p.setStyle(Paint.Style.STROKE);p.setColor(dark?0xff29483a:0xff796e52);p.setStrokeWidth(d*1.1f);c.drawPath(shape,p);
        p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(d*.85f);p.setColor(dark?0xff71917b:0xffc4b389);
        c.drawLine(r*1.4f,h-e-3*d,w-r*1.4f,h-e-3.7f*d,p);
        if(kind==0){fill(0xff9d8259);c.drawCircle(e+5*d,h/2,d*1.25f,p);c.drawCircle(w-e-5*d,h/2,d*1.25f,p);}
        c.restore();
    }
}
