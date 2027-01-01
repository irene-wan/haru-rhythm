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
    private VillageTheme theme;
    private VillageSceneView activeScene;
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
        VillageTheme nextTheme=VillageTheme.current(this);
        // Keep the playable world (route, cat, chosen camera) through a quick recording or tab visit.
        // Its view detaches while away, stopping the foreground clock; only the lightweight HUD is rebuilt.
        if(activeScene!=null){
            activeScene.setInteractionListener(null);activeScene.setOnSelectionCleared(null);activeScene.setCameraStateListener(null);
            ViewParent oldParent=activeScene.getParent();if(oldParent instanceof ViewGroup)((ViewGroup)oldParent).removeView(activeScene);
            if(theme!=nextTheme)activeScene=null;
        }
        theme=nextTheme;root=u.col();root.setBackgroundColor(HomeUi.PAPER);if(Build.VERSION.SDK_INT>=29)root.setForceDarkAllowed(false);setContentView(root);
        final int flags=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        getWindow().getDecorView().setSystemUiVisibility(flags);
        getWindow().setStatusBarColor(Color.TRANSPARENT);getWindow().setNavigationBarColor(Color.TRANSPARENT);
        root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
        root.requestApplyInsets();
        scroll=null;body=null;
        if(village){renderVillage();}else{
        LinearLayout head=u.row();u.pad(head,20,4);head.setMinimumHeight(u.dp(54));
        TextView brand=u.title(settings?"알림을 받을 시간":"기록장",23);u.heading(brand);u.weight(head,brand);
        if(!settings){
            TextView history=u.button("기록 찾기",HomeUi.PAPER,HomeUi.LEAF,this::showHistory);
            u.startIcon(history,"calendar",HomeUi.LEAF,18,6);u.pad(history,8,3);head.addView(history);
        }
        root.addView(head);
        scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);scroll.setClipToPadding(false);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        body=u.col();body.setClipToPadding(false);body.setClipChildren(false);u.pad(body,settings?20:12,3);scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        if(settings)renderSettings();else renderDay();
        u.space(body,20);final ScrollView target=scroll;int pos=settings?ySettings:yHome;
        target.post(()->target.scrollTo(0,pos));
        }
        u.divider(root);LinearLayout nav=u.row();u.pad(nav,7,2);nav.setBackgroundColor(HomeUi.PAPER);
        addNav(nav,"내 마을","home",village,this::showVillage);addNav(nav,"하루 기록","note",!village&&!settings,()->showPage(false));addNav(nav,"알림 설정","bell",settings,()->showPage(true));addNav(nav,"진료 보고서","report",false,this::openReport);
        root.addView(nav);
    }

    private String todayLabel(){
        return LocalDate.now().format(DateTimeFormatter.ofPattern("M월 d일 E요일", Locale.KOREAN));
    }
    private boolean largeType(){
        return getResources().getConfiguration().fontScale>1.3f || getResources().getConfiguration().screenWidthDp<330;
    }
    /** Actual play surface first. No levelling meter or stacked app bars above the painting. */
    private void renderVillage(){
        final VillageProgress.Snapshot state=VillageProgress.snapshot(this);
        final JSONObject today=Store.getDay(this,Store.today());
        final FrameLayout map=new FrameLayout(this);
        root.addView(map,new LinearLayout.LayoutParams(-1,0,1));
        final VillageSceneView scene=activeScene!=null?activeScene:new VillageSceneView(this,theme);activeScene=scene;
        scene.setProgress(state);map.addView(scene,new FrameLayout.LayoutParams(-1,-1));

        // Small paper map placard, not a card spanning the artwork. Decorative labels do not intercept map taps.
        LinearLayout hud=u.row();hud.setGravity(Gravity.TOP|Gravity.START);hud.setClipToPadding(false);
        hud.setPadding(u.dp(12),u.dp(11),u.dp(12),0);
        LinearLayout location=u.col();location.setGravity(Gravity.CENTER_VERTICAL);
        location.setPadding(u.dp(13),u.dp(7),u.dp(14),u.dp(8));location.setBackground(u.bg(0xf6faf7ed,9,false));
        TextView dateLine=u.text(todayLabel(),11,HomeUi.QUIET,false);
        dateLine.setIncludeFontPadding(false);location.addView(dateLine);
        TextView placeName=u.text(theme.name,18,HomeUi.INK,true);placeName.setIncludeFontPadding(false);placeName.setLetterSpacing(-.035f);
        u.heading(placeName);location.addView(placeName);hud.addView(location,new LinearLayout.LayoutParams(-2,-2));
        View space=new View(this);hud.addView(space,new LinearLayout.LayoutParams(0,1,1));
        TextView tools=u.button("마을 수첩",0xf8faf7ed,HomeUi.LEAF,()->showFieldGuide(scene));
        tools.setTextSize(14);tools.setMinWidth(u.dp(88));u.pad(tools,11,4);u.startIcon(tools,"map-fold",HomeUi.LEAF,17,6);
        tools.setContentDescription("마을 수첩, 둘러보기와 꾸미기");
        // The artist's two quiet corners remain the HUD. Once the player has a leaf,
        // the notebook gains a real, permanent bookmark to the decoration shelf.
        LinearLayout pocket=u.col();pocket.setGravity(Gravity.END);
        // Children of a wrap-content column must size to their own text; matching the
        // column here lets an Android two-pass measure size both actions to the 1px spacer.
        pocket.addView(tools,new LinearLayout.LayoutParams(-2,-2));
        if(state.earned>0){
            TextView leaves=u.button("잎사귀 "+state.available+"장",0xf7faf7ed,HomeUi.LEAF,this::showDecorations);
            leaves.setTextSize(13);leaves.setMinWidth(u.dp(88));leaves.setIncludeFontPadding(false);u.pad(leaves,9,3);
            u.startIcon(leaves,"leaf",HomeUi.LEAF,15,4);
            leaves.setContentDescription("잎사귀 "+state.available+"장, 마을 꾸미기 열기");
            u.space(pocket,3);pocket.addView(leaves,new LinearLayout.LayoutParams(-2,-2));
        }
        hud.addView(pocket,new LinearLayout.LayoutParams(-2,-2));
        map.addView(hud,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP));

        LinearLayout shelf=u.row();shelf.setGravity(Gravity.CENTER_VERTICAL);shelf.setBackgroundColor(HomeUi.CARD);
        shelf.setPadding(u.dp(9),u.dp(5),u.dp(9),u.dp(5));
        int mindCount=0;
        for(String axis:new String[]{"mood","energy","pleasure"}){int value=today.optInt(axis,0);if(value>=1&&value<=5)mindCount++;}
        String mindState=mindCount==0?(largeType()?"세 가지 질문":"기분 · 에너지 · 흥미"):
            mindCount==3?"오늘 기록함":"오늘 "+mindCount+"개 응답";
        int medCount=0;JSONArray meds=today.optJSONArray("meds");
        if(meds!=null)for(int i=0;i<meds.length();i++){
            JSONObject m=meds.optJSONObject(i);if(m!=null&&("taken".equals(m.optString("status"))||"skipped".equals(m.optString("status"))))medCount++;
        }
        addShortcut(shelf,"마음 기록",mindState,"heart",true,
            ()->quick("MOOD","manual_mood","마음 체크인",12));
        View binding=new View(this);binding.setBackgroundColor(HomeUi.LINE);
        shelf.addView(binding,new LinearLayout.LayoutParams(u.dp(1),u.dp(37)));u.space(shelf,5);
        addShortcut(shelf,"복약 기록",medCount>0?"오늘 "+medCount+"건 기록":largeType()?"시각 선택":"복용 시각 · 미복용","pill",false,this::chooseMedication);
        root.addView(shelf);

        // A touch in the scene only travels or selects. The optional action opens a form; it never writes by itself.
        TextView hint=u.text("길을 누르면 고양이가 걸어가요",13,HomeUi.INK,false);u.pad(hint,12,7);
        hint.setBackground(u.bg(0xf6faf7ed,8,false));hint.setVisibility(View.GONE);
        FrameLayout.LayoutParams hp=new FrameLayout.LayoutParams(-2,-2,Gravity.START|Gravity.BOTTOM);
        hp.setMarginStart(u.dp(12));hp.bottomMargin=u.dp(12);map.addView(hint,hp);

        LinearLayout place=u.row();place.setBackground(u.bg(HomeUi.CARD,10,true));
        LinearLayout destination=u.col();destination.setPadding(u.dp(10),u.dp(7),0,0);place.addView(destination);
        TextView destinationName=u.text("",13,HomeUi.INK,true);destinationName.setIncludeFontPadding(false);
        u.heading(destinationName);destination.addView(destinationName);
        TextView enter=u.button("",Color.TRANSPARENT,HomeUi.LEAF,()->{});enter.setTextSize(14);
        enter.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);u.pad(enter,1,2);destination.addView(enter);
        TextView close=u.button("×",Color.TRANSPARENT,HomeUi.QUIET,()->place.setVisibility(View.GONE));
        close.setTextSize(22);close.setMinWidth(u.dp(48));close.setContentDescription("장소 안내 닫기");place.addView(close);
        FrameLayout.LayoutParams pp=new FrameLayout.LayoutParams(-2,-2,Gravity.START|Gravity.BOTTOM);
        pp.setMarginStart(u.dp(12));pp.bottomMargin=u.dp(12);map.addView(place,pp);place.setVisibility(View.GONE);
        // A player who returns to any landscape still has one concrete, gesture-free way to play.
        // Anchor it to the map, not a fixed aspect ratio or a transient first-run message.
        TextView roam=u.button("고양이와 산책",0xf6faf7ed,HomeUi.LEAF,scene::exploreNextPlace);
        roam.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);roam.setTextSize(14);u.pad(roam,12,5);
        u.startIcon(roam,"path",HomeUi.LEAF,17,7);roam.setContentDescription("고양이와 산책, 마을의 다음 장소로 이동");
        FrameLayout.LayoutParams rp=new FrameLayout.LayoutParams(-2,-2,Gravity.START|Gravity.BOTTOM);
        rp.setMarginStart(u.dp(12));rp.bottomMargin=u.dp(5);map.addView(roam,rp);roam.setVisibility(View.GONE);
        Runnable defaultAction=()->roam.setVisibility(place.getVisibility()!=View.VISIBLE&&hint.getVisibility()!=View.VISIBLE?View.VISIBLE:View.GONE);
        map.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->defaultAction.run());
        scene.setCameraStateListener(defaultAction);
        close.setOnClickListener(v->{place.setVisibility(View.GONE);defaultAction.run();});
        scene.setOnSelectionCleared(()->{place.setVisibility(View.GONE);defaultAction.run();});
        scene.setInteractionListener((id,label)->{
            hint.setVisibility(View.GONE);roam.setVisibility(View.GONE);
            String kind="flowerbed".equals(id)?"WALK":"starter".equals(id)?"MOOD":"NOTE";
            String what="WALK".equals(kind)?"산책 기록":"MOOD".equals(kind)?"마음 기록":"메모 쓰기";
            String where="starter".equals(id)&&theme==VillageTheme.A?"찻집 문 앞":label;
            destinationName.setText(where);destinationName.setMaxWidth(Math.max(u.dp(96),map.getWidth()-u.dp(100)));
            enter.setText(what+" 열기");enter.setContentDescription(label+"에서 "+what+" 열기");
            u.startIcon(enter,"WALK".equals(kind)?"path":"MOOD".equals(kind)?"heart":"pen",HomeUi.LEAF,16,6);
            enter.setMaxWidth(Math.max(u.dp(120),map.getWidth()-u.dp(78)));
            enter.setOnClickListener(v->{if("WALK".equals(kind))quick("WALK","manual_walk","산책과 햇빛",17);
                else if("MOOD".equals(kind))quick("MOOD","manual_mood","마음 체크인",12);
                else quick("NOTE","manual_note","날짜 메모",12);});
            place.setVisibility(View.VISIBLE);
        });
        if(seenEarned>=0&&state.earned>seenEarned){
            hint.setText("잎사귀 +"+(state.earned-seenEarned));u.startIcon(hint,"leaf",HomeUi.LEAF,15,5);
            hint.setContentDescription("기록이 저장됐어요. "+hint.getText());hint.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            showBriefly(hint,4300,defaultAction);
        }else if(!getSharedPreferences("ui",MODE_PRIVATE).getBoolean("world_hint_seen_v33",false)){
            showBriefly(hint,7500,defaultAction);getSharedPreferences("ui",MODE_PRIVATE).edit().putBoolean("world_hint_seen_v33",true).apply();
        }
        defaultAction.run();seenEarned=state.earned;
    }
    private void showBriefly(View hint,int ms,Runnable onEnd){
        hint.setVisibility(View.VISIBLE);
        if(Build.VERSION.SDK_INT>=29){android.view.accessibility.AccessibilityManager am=getSystemService(android.view.accessibility.AccessibilityManager.class);
            if(am!=null)ms=am.getRecommendedTimeoutMillis(ms,android.view.accessibility.AccessibilityManager.FLAG_CONTENT_TEXT);}
        hint.postDelayed(()->{hint.setVisibility(View.GONE);onEnd.run();},ms);
    }
    /** Two single-tap journal bookmarks, with private, value-neutral save state. */
    private void addShortcut(LinearLayout shelf,String label,String state,String glyph,boolean primary,Runnable run){
        LinearLayout column=u.col();column.setGravity(Gravity.CENTER_VERTICAL);u.pad(column,largeType()?4:7,4);
        column.setMinimumHeight(u.dp(60));u.click(column,Color.TRANSPARENT,8,run);column.setContentDescription(label+", "+state);
        LinearLayout line=u.row();
        FrameLayout stamp=new FrameLayout(this);int stampSize=largeType()?21:25;
        stamp.setBackground(u.bg(primary?theme.accent:HomeUi.SAGE,6,false));
        stamp.addView(u.icon(glyph,primary?HomeUi.CARD:HomeUi.LEAF,16),new FrameLayout.LayoutParams(u.dp(16),u.dp(16),Gravity.CENTER));
        line.addView(stamp,new LinearLayout.LayoutParams(u.dp(stampSize),u.dp(stampSize)));u.space(line,largeType()?4:6);
        TextView title=u.text(label,17,HomeUi.INK,true);title.setIncludeFontPadding(false);title.setLetterSpacing(-.035f);u.weight(line,title);
        if(!largeType())line.addView(u.icon("chevron-right",HomeUi.QUIET,12),new LinearLayout.LayoutParams(u.dp(12),u.dp(12)));
        column.addView(line);u.space(column,3);
        TextView details=u.text(state,12,HomeUi.QUIET,false);details.setIncludeFontPadding(false);
        details.setPadding(u.dp(stampSize+(largeType()?4:6)),0,0,0);column.addView(details);
        // Group semantics: one full cell as a button. The title itself is not a second focus stop.
        line.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);details.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        u.weight(shelf,column);
    }
    private void showFieldGuide(VillageSceneView scene){
        if(scene==null)return;VillageProgress.Snapshot state=VillageProgress.snapshot(this);
        FieldSheet sheet=new FieldSheet("마을 수첩",theme.name+"  ·  "+state.stage+"단계");
        String mode=scene.isCourtyard()?"마을 전체 보기":theme==VillageTheme.A?"찻집 앞 돌아가기":scene.isOverview()?"고양이 가까이 보기":"마을 전체 보기";
        sheet.row("overview",mode,"풍경을 다른 시점으로 봐요.","",true,()->{sheet.dialog.dismiss();scene.toggleOverview();});
        sheet.row("path","다음 장소 둘러보기","고양이가 길을 안내해요.","",true,()->{sheet.dialog.dismiss();scene.exploreNextPlace();});
        sheet.row("water-skip","물수제비 뜨기","물가에서 잠깐 놀아요.","",true,()->{sheet.dialog.dismiss();scene.playByWater();});
        sheet.row("leaf",VillageBreeze.action(theme),"고양이와 함께 풍경을 살펴요.","",true,()->{sheet.dialog.dismiss();scene.followBreeze();});
        sheet.row("cat","고양이에게 인사","고양이를 직접 눌러도 돼요.","",true,()->{sheet.dialog.dismiss();scene.greetCat();});
        sheet.row("flowerbed","마을 꾸미기","모은 잎사귀로 꽃과 등을 놓아요.",state.available+"장",true,()->{sheet.dialog.dismiss();showDecorations();});
        sheet.row("leaf","마을 성장 안내","기록과 마을의 연결을 확인해요.","",true,()->{sheet.dialog.dismiss();showAlmanac();});
        sheet.row("map-fold","풍경 바꾸기",theme.name,"테마",true,()->{sheet.dialog.dismiss();chooseTheme();});
        sheet.open();
    }
    private void chooseTheme(){
        FieldSheet sheet=new FieldSheet("마을 테마","풍경을 바꿔도 기록과 모은 잎사귀는 그대로예요.");
        for(VillageTheme option:VillageTheme.values()){
            LinearLayout row=u.row();row.setMinimumHeight(u.dp(76));u.pad(row,5,6);
            ThemeThumbnail thumb=new ThemeThumbnail(this,option);row.addView(thumb,new LinearLayout.LayoutParams(u.dp(72),u.dp(58)));u.space(row,12);
            LinearLayout copy=u.col();copy.addView(u.text(option.name,16,theme.ink,true));copy.addView(u.text(option.description,13,theme.muted,false));u.weight(row,copy);
            if(option==theme)row.addView(u.icon("check",theme.accent,20),new LinearLayout.LayoutParams(u.dp(23),u.dp(23)));
            u.click(row,Color.TRANSPARENT,8,()->{if(option!=theme)option.choose(this);sheet.dialog.dismiss();draw();});
            row.setSelected(option==theme);row.setContentDescription(option.name+", "+option.description+(option==theme?", 선택됨":""));sheet.list.addView(row);u.divider(sheet.list);
        }
        sheet.open();
    }
    /* Reusable scrollable, bottom-aligned stationery. Large fonts can scroll the sheet instead of
       losing its buttons. No dismiss sound, nudge, keyboard, opaque full-screen interstitial. */
    private final class FieldSheet {
        final Dialog dialog=new Dialog(MainActivity.this);
        final LinearLayout list=u.col();
        FieldSheet(String title,String subtitle){
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout page=u.col();page.setPadding(u.dp(19),u.dp(12),u.dp(19),u.dp(14));
            page.setBackground(u.bg(HomeUi.PAPER,18,false));
            LinearLayout heading=u.row();TextView titleView=u.text(title,22,HomeUi.INK,true);u.heading(titleView);u.weight(heading,titleView);
            TextView close=u.button("닫기",HomeUi.PAPER,HomeUi.LEAF,dialog::dismiss);u.pad(close,6,4);close.setMinWidth(u.dp(48));close.setTextSize(14);heading.addView(close);
            page.addView(heading);TextView intro=u.text(subtitle,14,HomeUi.QUIET,false);page.addView(intro);u.space(page,9);page.addView(list);
            ScrollView scrollSheet=new ScrollView(MainActivity.this);scrollSheet.setBackgroundColor(Color.TRANSPARENT);scrollSheet.setVerticalScrollBarEnabled(false);
            scrollSheet.addView(page);dialog.setContentView(scrollSheet);dialog.setCanceledOnTouchOutside(true);
        }
        void row(String glyph,String label,String details,String right,boolean enabled,Runnable click){
            u.divider(list);LinearLayout row=u.row();u.pad(row,4,8);row.setMinimumHeight(u.dp(60));
            int ink=enabled?HomeUi.LEAF:HomeUi.QUIET;
            FrameLayout patch=new FrameLayout(MainActivity.this);patch.setBackground(u.bg(HomeUi.SAGE,9,false));
            patch.addView(u.icon(glyph,ink,22),new FrameLayout.LayoutParams(u.dp(22),u.dp(22),Gravity.CENTER));
            row.addView(patch,new LinearLayout.LayoutParams(u.dp(36),u.dp(36)));u.space(row,10);
            LinearLayout labels=u.col();labels.addView(u.text(label,16,HomeUi.INK,true));
            if(!details.isEmpty())labels.addView(u.text(details,13,HomeUi.QUIET,false));u.weight(row,labels);
            if(!right.isEmpty()){u.space(row,5);row.addView(u.text(right,14,ink,true));}
            if(enabled){u.click(row,HomeUi.PAPER,5,click);row.setContentDescription(label+", "+details+", "+right);}
            else{row.setFocusable(true);row.setContentDescription(label+", "+details+", "+right);row.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);}
            list.addView(row);
        }
        void open(){
            Window w=dialog.getWindow();if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);
                w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND|WindowManager.LayoutParams.FLAG_SECURE);
                WindowManager.LayoutParams lp=w.getAttributes();lp.dimAmount=.34f;lp.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL;w.setAttributes(lp);}
            dialog.show();if(w!=null)w.setLayout(Math.min(u.dp(470),getResources().getDisplayMetrics().widthPixels-0),-2);
        }
    }
    private void showAlmanac(){
        VillageProgress.Snapshot state=VillageProgress.snapshot(this);
        VillageArt art=VillageArt.load(this,theme);
        FieldSheet sheet=new FieldSheet("마을 성장 수첩",theme.name+" · "+state.stage+"단계");
        sheet.row("leaf","지금까지 모은 잎사귀",state.earned+"장 중 "+state.available+"장을 꾸미기에 쓸 수 있어요.","",false,()->{});
        sheet.row("home","자라는 마을",state.nextThreshold<0?"마을의 모든 풍경이 열렸어요.":"잎사귀를 총 "+state.nextThreshold+"장 모으면 "+art.placeName(state.stage+1)+" 풍경이 생겨요.","",false,()->{});
        TextView note=u.text("복약·마음·수면·산책을 기록하면 하루에 종류별로 한 장씩 남아요. 점수나 복용 여부는 상관없고, 쉬는 날에도 마을은 그대로예요.",14,HomeUi.QUIET,false);
        u.space(sheet.list,10);sheet.list.addView(note);
        sheet.open();
    }
    private void showDecorations(){
        VillageProgress.Snapshot state=VillageProgress.snapshot(this);
        FieldSheet sheet=new FieldSheet("마을 꾸미기","내 잎사귀 "+state.available+"장  ·  한 번 놓은 장식은 계속 남아요.");
        for(VillageProgress.Decoration item:VillageProgress.decorations()){
            boolean owned=state.hasDecoration(item.id),can=!owned&&state.available>=item.cost;
            String description="flowerbed".equals(item.id)?"꽃이 모여 피는 작은 자리":"lantern".equals(item.id)?"길가에 켜지는 따뜻한 빛":"쉬었다 가는 나무 의자";
            sheet.row(item.id,item.name,description,owned?"찾아가기":can?item.cost+"장 · 놓기":item.cost+"장 필요",owned||can,()->{
                if(owned){sheet.dialog.dismiss();visitWhenReady(item.id);return;}
                if(VillageProgress.buy(this,item.id)){sheet.dialog.dismiss();draw();visitWhenReady(item.id);
                    Toast.makeText(this,item.name+" 장식을 마을에 놓았어요.",Toast.LENGTH_SHORT).show();}
                else{sheet.dialog.dismiss();showDecorations();}
            });
        }
        sheet.open();
    }
    private void visitWhenReady(String id){
        final VillageSceneView target=activeScene;if(target==null)return;
        if(target.getWidth()>0&&target.getHeight()>0)target.visitPlace(id);
        else target.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){
            public boolean onPreDraw(){
                if(target.getViewTreeObserver().isAlive())target.getViewTreeObserver().removeOnPreDrawListener(this);
                if(target==activeScene)target.visitPlace(id);return true;
            }
        });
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
        String navTitle=title;
        if(largeType())navTitle="home".equals(glyph)?"마을":"note".equals(glyph)?"기록":"bell".equals(glyph)?"알림":"보고서";
        TextView t=u.button(navTitle,HomeUi.PAPER,tone,action);t.setTextSize(12);u.pad(t,2,5);t.setMinHeight(u.dp(53));
        t.setCompoundDrawables(null,u.glyph(glyph,tone,21),null,null);t.setCompoundDrawablePadding(u.dp(2));
        if(active){t.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));
            t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22385a49),new NavUnderline(this,HomeUi.LEAF),null));}
        t.setSelected(active);t.setContentDescription(title+(active?", 현재 화면":""));u.weight(nav,t);
    }
    private void section(String s){
        u.space(body,17);TextView t=u.title(s,20);u.heading(t);body.addView(t);u.space(body,7);
    }
    private void info(LinearLayout box,String s){box.addView(u.text(s,14,HomeUi.QUIET,false));}
    private void renderDay(){
        final boolean today=date.equals(Store.today());final JSONObject day=Store.getDay(this,date);
        final boolean checked=day.has("mood")||day.has("energy")||day.has("pleasure");
        u.space(body,4);LinearLayout journal=u.row();u.pad(journal,3,0);
        TextView leaf=u.button(LocalDate.parse(date).format(DateTimeFormatter.ofPattern("M월 d일 E요일",Locale.KOREAN)),HomeUi.PAPER,HomeUi.INK,this::pickDate);
        leaf.setTextSize(19);leaf.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);leaf.setContentDescription(date+" 날짜 선택");u.pad(leaf,2,4);
        u.weight(journal,leaf);
        if(!today){TextView home=u.button("오늘",HomeUi.PAPER,HomeUi.LEAF,()->setDate(LocalDate.now()));u.pad(home,4,3);home.setMinWidth(u.dp(48));home.setContentDescription("오늘 날짜로 돌아가기");journal.addView(home);}
        journal.addView(dayArrow(true,true),new LinearLayout.LayoutParams(u.dp(48),u.dp(48)));
        journal.addView(dayArrow(false,!today),new LinearLayout.LayoutParams(u.dp(48),u.dp(48)));body.addView(journal);
        addDateRail(LocalDate.parse(date));
        JSONArray entries=day.optJSONArray("meds");Map<String,JSONObject> meds=new LinkedHashMap<>();
        if(entries!=null)for(int i=0;i<entries.length();i++){JSONObject o=entries.optJSONObject(i);if(o!=null)meds.put(o.optString("scheduleId"),o);}
        List<Schedule> schedules=Store.getSchedules(this);int medCount=0;
        dayDigest(day,meds,schedules);
        if(!today){info(body,"복약 항목은 현재 알림 목록이에요. 기억나는 것만 남겨요.");u.space(body,6);}
        journalRule();
        recordRow("heart","마음",checked?("기분 "+scoreText(day,"mood")+"   에너지 "+scoreText(day,"energy")+"   흥미 "+scoreText(day,"pleasure")):"기분, 에너지, 흥미",checked?"수정":"기록",()->quick("MOOD","manual_mood","마음 체크인",12));
        for(Schedule s:schedules){if(!Schedule.MEDICATION.equals(s.type))continue;
            JSONObject m=meds.remove(s.id);String caption=m==null?s.label:m.optString("label",s.label);
            recordRow("pill",caption,m==null?"복약 기록 없음":medSummary(m),m==null?"기록":"수정",()->quick("MEDICATION",s.id,caption,s.hour));medCount++;}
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
        // On first launch the notification-first path is discoverable; dismissal has no cost.
        if(today&&!notificationsAllowed()&&!getSharedPreferences("ui",MODE_PRIVATE).getBoolean("invite_hidden",false)){
            LinearLayout invite=u.row();u.space(body,16);
            TextView choose=u.button("알림에서 바로 기록하기",HomeUi.PAPER,HomeUi.LEAF,()->showPage(true));choose.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            u.pad(choose,2,2);u.startIcon(choose,"bell",HomeUi.LEAF,17,7);u.weight(invite,choose);
            TextView later=u.button("나중에",HomeUi.PAPER,HomeUi.QUIET,()->{getSharedPreferences("ui",MODE_PRIVATE).edit().putBoolean("invite_hidden",true).apply();redraw();});
            later.setContentDescription("알림 설정 안내 닫기");later.setMinWidth(u.dp(48));u.pad(later,4,3);later.setTextSize(13);invite.addView(later);body.addView(invite);
        }
    }

    /** A rolling spread of real dates. Keep the spread still when a date on it is selected.
     * Leave room for 48dp targets instead of shrinking all seven columns to fit large type. */
    private void addDateRail(LocalDate selected){
        final LocalDate now=LocalDate.now();
        int available=getResources().getConfiguration().screenWidthDp-24;
        final int slots=available>=336&&!largeType()?7:available>=240?5:3;
        long distance=java.time.temporal.ChronoUnit.DAYS.between(selected,now);
        LocalDate end=now.minusDays((Math.max(0,distance)/slots)*slots);
        LinearLayout rail=u.row();
        for(int index=0;index<slots;index++){
            final LocalDate day=end.minusDays(slots-index-1L);
            final boolean current=day.equals(selected),today=day.equals(now);
            JSONObject row=Store.getDay(this,day.toString());
            final boolean recorded=VillageProgress.recordedCategories(row)!=0||!row.optString("note","").trim().isEmpty();
            LinearLayout tab=u.col();tab.setGravity(Gravity.CENTER);tab.setMinimumHeight(u.dp(56));u.pad(tab,1,4);
            u.click(tab,current?HomeUi.LEAF:Color.TRANSPARENT,9,()->{if(!day.toString().equals(date))setDate(day);});
            String dow=day.format(DateTimeFormatter.ofPattern("E",Locale.KOREAN));int ink=current?HomeUi.CARD:HomeUi.INK;
            TextView weekday=u.text(today?"오늘":dow,11,current?HomeUi.CARD:HomeUi.QUIET,false);
            weekday.setIncludeFontPadding(false);weekday.setGravity(Gravity.CENTER);tab.addView(weekday);
            TextView number=u.text(String.valueOf(day.getDayOfMonth()),17,ink,current||recorded);
            number.setIncludeFontPadding(false);number.setFontFeatureSettings("tnum");number.setGravity(Gravity.CENTER);tab.addView(number);
            u.space(tab,2);View mark=new View(this);
            mark.setBackground(u.bg(recorded?ink:Color.TRANSPARENT,2,false));
            tab.addView(mark,new LinearLayout.LayoutParams(u.dp(4),u.dp(4)));
            tab.setSelected(current);
            tab.setContentDescription(day.format(DateTimeFormatter.ofPattern("yyyy년 M월 d일 E요일",Locale.KOREAN))
                    +(today?", 오늘":"")+(recorded?", 기록 있음":", 기록 없음")+(current?", 선택됨":""));
            for(int j=0;j<tab.getChildCount();j++)
                tab.getChildAt(j).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            u.weight(rail,tab);
        }
        body.addView(rail);u.space(body,6);
    }

    /** A factual table of contents, not a daily target. Do not treat an unanswered
     * question as a zero, a blank medication entry as missed, or an optional note as due. */
    private void dayDigest(JSONObject day,Map<String,JSONObject> meds,List<Schedule> schedules){
        List<String> saved=new ArrayList<>(),blank=new ArrayList<>();
        int answers=0;for(String key:new String[]{"mood","energy","pleasure"})if(day.has(key))answers++;
        int observed=0,unentered=0;
        for(JSONObject med:meds.values())if(hasMedRecord(med))observed++;
        for(Schedule s:schedules)if(Schedule.MEDICATION.equals(s.type)&&!hasMedRecord(meds.get(s.id)))unentered++;
        if(answers>0)saved.add(answers<3?"마음 "+answers+"개 응답":"마음");
        if(answers==0)blank.add("마음");
        if(observed>0)saved.add("복약 "+observed+"건");
        if(unentered>0)blank.add(observed==0?"복약":"복약 "+unentered+"항목");
        boolean rest=(VillageProgress.recordedCategories(day)&4)!=0;
        (rest?saved:blank).add("수면");
        if(day.has("walkMinutes")==day.has("sunlightMinutes"))
            (day.has("walkMinutes")?saved:blank).add("산책·햇빛");
        else{
            (day.has("walkMinutes")?saved:blank).add("산책");
            (day.has("sunlightMinutes")?saved:blank).add("햇빛");
        }
        if(!day.optString("note","").trim().isEmpty())saved.add("메모");

        // A single journal margin and two typeset lines, rather than a dashboard of achievement cards.
        LinearLayout digest=u.row();digest.setGravity(Gravity.TOP);digest.setPadding(u.dp(6),u.dp(8),u.dp(3),u.dp(11));
        FrameLayout tab=new FrameLayout(this);tab.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        tab.addView(u.icon("note",HomeUi.LEAF,17),new FrameLayout.LayoutParams(u.dp(17),u.dp(17),Gravity.CENTER));
        digest.addView(tab,new LinearLayout.LayoutParams(u.dp(20),u.dp(23)));u.space(digest,8);
        LinearLayout lines=u.col();u.weight(digest,lines);
        if(saved.isEmpty()){
            lines.addView(u.text("아직 남긴 기록이 없어요.",15,HomeUi.INK,true));
            lines.addView(u.text("기억해 두고 싶은 것만 남겨요.",13,HomeUi.QUIET,false));
        }else{
            digestLine(lines,"남긴 기록",saved,true);
            if(!blank.isEmpty()){u.space(lines,3);digestLine(lines,"아직 없음",blank,false);}
        }
        body.addView(digest);
    }
    private static boolean hasMedRecord(JSONObject entry){
        return entry!=null&&("taken".equals(entry.optString("status"))||"skipped".equals(entry.optString("status")));
    }
    private void digestLine(LinearLayout parent,String heading,List<String> values,boolean primary){
        String wording=heading+"   "+TextUtils.join(" · ",values);
        android.text.SpannableString line=new android.text.SpannableString(wording);
        line.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),0,heading.length(),android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        TextView t=u.text("",primary?15:13,primary?HomeUi.INK:HomeUi.QUIET,false);
        t.setText(line);parent.addView(t);
    }

    private void showHistory(){
        LocalDate now=LocalDate.now();List<JSONObject> days=Store.getDays(this,now.minusDays(89).toString(),now.toString());
        ArrayList<JSONObject> meaningful=new ArrayList<>();
        for(int i=days.size()-1;i>=0;i--){
            JSONObject d=days.get(i);if(VillageProgress.recordedCategories(d)!=0||!d.optString("note","").trim().isEmpty())meaningful.add(d);
        }
        FieldSheet sheet=new FieldSheet("기록 찾기",meaningful.isEmpty()?"최근 90일에는 아직 기록한 날이 없어요.":"최근 90일 동안 기록한 날만 모았어요.");
        sheet.row("calendar","달력에서 날짜 선택","오래된 기록도 날짜로 찾을 수 있어요.","",true,()->{sheet.dialog.dismiss();pickDate();});
        int firstCount=Math.min(12,meaningful.size());
        for(int i=0;i<firstCount;i++)historyDay(sheet,meaningful.get(i));
        if(meaningful.size()>firstCount){
            TextView more=u.button("이전 기록 더 보기",HomeUi.PAPER,HomeUi.LEAF,()->{});
            more.setOnClickListener(v->{sheet.list.removeView(more);for(int i=firstCount;i<meaningful.size();i++)historyDay(sheet,meaningful.get(i));});
            sheet.list.addView(more);
        }
        sheet.open();
    }
    private void historyDay(FieldSheet sheet,JSONObject day){
        final String iso=day.optString("date","");LocalDate when=LocalDate.parse(iso);
        ArrayList<String> kinds=new ArrayList<>();int mask=VillageProgress.recordedCategories(day);
        if((mask&2)!=0)kinds.add("마음");if((mask&1)!=0)kinds.add("복약");if((mask&4)!=0)kinds.add("수면");if((mask&8)!=0)kinds.add("산책");
        if(!day.optString("note","").trim().isEmpty())kinds.add("메모");
        sheet.row("note",when.format(DateTimeFormatter.ofPattern("M월 d일 E요일",Locale.KOREAN)),
            TextUtils.join(" · ",kinds),when.equals(LocalDate.now())?"오늘":"",true,()->{sheet.dialog.dismiss();setDate(when);});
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
        TextView words=u.text(summary,13,HomeUi.QUIET,false);
        // Memos have a reader of their own. Short measured values have none: never
        // hide a waking time or the third mood dimension at increased font sizes.
        if("note".equals(icon)){words.setMaxLines(2);words.setEllipsize(TextUtils.TruncateAt.END);}
        copy.addView(words);u.weight(row,copy);
        u.space(row,5);TextView chip=u.text(action,13,HomeUi.LEAF,true);row.addView(chip);u.space(row,3);
        row.addView(u.icon("chevron-right",HomeUi.LEAF,13),new LinearLayout.LayoutParams(u.dp(13),u.dp(13)));
        // Whole row, not a tiny trailing link, is the touch and TalkBack target.
        row.setContentDescription(title+", "+("note".equals(icon)&&"열기".equals(action)?"저장된 메모":"".equals(summary)?"기록 없음":summary)+", "+action);row.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        u.click(row,HomeUi.PAPER,6,call);body.addView(row);journalRule();
    }
    private void journalRule(){
        View rule=new View(this);rule.setBackgroundColor(HomeUi.LINE);rule.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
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

        List<Schedule> schedules=Store.getSchedules(this);
        int enabled=0;Schedule next=null;java.time.ZonedDateTime nextDue=null,now=java.time.ZonedDateTime.now();
        for(Schedule s:schedules)if(s.enabled&&ReminderScheduler.valid(s)){
            enabled++;java.time.ZonedDateTime due=RhythmTime.next(now,s.hour,s.minute);
            if(nextDue==null||due.isBefore(nextDue)){nextDue=due;next=s;}
        }
        u.space(body,5);
        boolean canNotify=notificationsAllowed();
        // State is legible before the first switch. Scheduling and OS delivery permission
        // are independent; never claim a saved but blocked time is going to notify.
        String headline=enabled==0?"다음 알림 없음":!canNotify?"휴대폰 허용 대기":
                (nextDue.toLocalDate().equals(now.toLocalDate())?"오늘 ":"내일 ")+clock(nextDue.getHour(),nextDue.getMinute())+"  "+next.label;
        LinearLayout dispatch=u.col();dispatch.setPadding(u.dp(12),u.dp(8),u.dp(12),u.dp(9));
        dispatch.setBackground(new HomeJournalMargin(this,enabled==0?HomeUi.CARD:HomeUi.SAGE,HomeUi.LEAF));
        if(enabled>0&&canNotify)dispatch.addView(u.text("다음 알림",12,HomeUi.QUIET,false));
        TextView nextState=u.text(headline,18,HomeUi.INK,true);nextState.setFontFeatureSettings("tnum");dispatch.addView(nextState);
        info(dispatch,enabled==0?"원하는 알림만 켜세요. 직접 기록은 언제든 가능해요.":
                !canNotify?"시간은 저장됐지만 아직 알림이 울리지는 않아요.":"켜 둔 시간 "+enabled+"개 중 가장 가까운 일정이에요.");
        // Share the dispatch slip with its single relevant action instead of a second
        // permission card repeating the same state. A fresh install never gets this prompt.
        if(enabled>0){
        if(canNotify){
            LinearLayout bar=u.row();bar.addView(u.icon("bell",HomeUi.LEAF,19),new LinearLayout.LayoutParams(u.dp(19),u.dp(19)));u.space(bar,7);
            u.weight(bar,u.text("휴대폰 알림 켜짐",15,HomeUi.LEAF,true));
            TextView more=u.button(accessOpen?"접기":"자세히",HomeUi.SAGE,HomeUi.LEAF,()->{accessOpen=!accessOpen;redraw();});u.pad(more,4,4);more.setMinWidth(u.dp(48));bar.addView(more);dispatch.addView(bar);
        }else{
            u.space(dispatch,8);dispatch.addView(u.button("휴대폰 알림 허용",HomeUi.LEAF,Color.WHITE,this::enableNotifications));
        }
        if(accessOpen&&canNotify){
            if(Build.VERSION.SDK_INT>=31&&!ReminderScheduler.hasExactAccess(this)){
                info(dispatch,"절전 상태에서는 알림이 늦을 수 있어요. 원하면 정확한 시각 알림을 허용하세요.");
                dispatch.addView(u.button("정확한 시각 설정",HomeUi.SAGE,HomeUi.LEAF,this::requestExactTime));
            }else info(dispatch,"켜 둔 항목만 정한 시각에 알려요.");
        }
        }
        body.addView(dispatch);
        section("복약 알림");u.divider(body);
        boolean any=false;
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
        String delivery=!s.enabled?"꺼짐":notificationsAllowed()?"매일":"휴대폰 허용 대기";
        TextView timing=u.text(clock(s.hour,s.minute)+"  "+delivery,14,HomeUi.QUIET,false);timing.setFontFeatureSettings("tnum");words.addView(timing);u.weight(edit,words);
        edit.addView(u.icon("chevron-right",HomeUi.QUIET,14),new LinearLayout.LayoutParams(u.dp(15),u.dp(15)));
        u.click(edit,HomeUi.PAPER,7,()->editSchedule(s));edit.setContentDescription(s.label+", "+clock(s.hour,s.minute)+", "+delivery+", 설정 변경");
        u.weight(lane,edit);u.space(lane,10);
        Switch on=new Switch(this);on.setMinHeight(u.dp(48));on.setMinWidth(u.dp(48));on.setContentDescription(s.label+" 알림 사용");
        if(Build.VERSION.SDK_INT>=30)on.setStateDescription(!s.enabled?"꺼짐":notificationsAllowed()?"켜짐":"시간 저장됨, 휴대폰 알림 허용 대기");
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
