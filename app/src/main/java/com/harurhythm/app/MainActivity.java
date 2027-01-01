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
    private TextView careEntry,careReceipt;
    private final Runnable hideCareReceipt=()->{if(careReceipt!=null)careReceipt.setVisibility(View.GONE);};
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
            activeScene.setInteractionListener(null);activeScene.setStrokeCompletedListener(null);activeScene.setOnSelectionCleared(null);activeScene.setCameraStateListener(null);
            ViewParent oldParent=activeScene.getParent();if(oldParent instanceof ViewGroup)((ViewGroup)oldParent).removeView(activeScene);
            if(theme!=nextTheme)activeScene=null;
        }
        if(careReceipt!=null)careReceipt.removeCallbacks(hideCareReceipt);
        careEntry=null;careReceipt=null;
        theme=nextTheme;root=u.col();root.setBackgroundColor(village?(theme==VillageTheme.C?theme.accent:theme.paper):HomeUi.PAPER);if(Build.VERSION.SDK_INT>=29)root.setForceDarkAllowed(false);setContentView(root);
        final int flags=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR|View.SYSTEM_UI_FLAG_LAYOUT_STABLE|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        getWindow().getDecorView().setSystemUiVisibility(village&&theme==VillageTheme.C?flags&~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR):flags);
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
        u.divider(root);LinearLayout nav=u.row();u.pad(nav,7,2);nav.setBackgroundColor(village?(theme==VillageTheme.C?theme.accent:theme.paper):HomeUi.CARD);
        addNav(nav,"내 마을","home",village,this::showVillage);addNav(nav,"하루 기록","note",!village&&!settings,()->showPage(false));addNav(nav,"알림 설정","bell",settings,()->showPage(true));addNav(nav,"진료 보고서","report",false,this::openReport);
        root.addView(nav);
    }
    /* The launcher is a playable map, not an illustration inside the diary's scroll view. */
    private static final int FOREST_INK=0xff343f32, TEAL_INK=0xff304d45;

    private void renderVillage(){
        VillageProgress.Snapshot state=VillageProgress.snapshot(this);
        boolean water=theme==VillageTheme.C, tea=theme==VillageTheme.A;
        boolean compact=getResources().getConfiguration().fontScale>1.25f||getResources().getConfiguration().screenWidthDp<340;
        FrameLayout map=new FrameLayout(this);
        LinearLayout head=u.row();head.setGravity(Gravity.CENTER_VERTICAL);u.pad(head,tea?20:14,water?6:4);
        int ink=water?Color.WHITE:theme.ink;
        if(water)head.setBackground(new android.graphics.drawable.GradientDrawable(
            android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xd5254262,0x00254262}));
        else head.setBackgroundColor(theme.paper);
        if(theme==VillageTheme.D&&getResources().getConfiguration().fontScale<=1.2f){
            head.addView(u.icon("sprig",0xff64713a,23),new LinearLayout.LayoutParams(u.dp(23),u.dp(23)));u.space(head,6);
        }
        LinearLayout title=u.col();title.setGravity(Gravity.CENTER_VERTICAL);title.setMinimumHeight(u.dp(tea?58:52));
        TextView name=u.text("하루리듬",water?29:tea?25:20,ink,true);
        if(tea)name.setTypeface(HaruTypography.teaWordmark(this));else name.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));name.setLetterSpacing(tea?-.065f:-.035f);
        name.setIncludeFontPadding(false);
        // A wordmark is one unit, not four stacked glyphs. Reserve the rest of the HUD for controls.
        if(compact){name.setSingleLine(true);name.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP,tea?25:24);}
        title.addView(name);
        TextView level=u.text((tea?"Lv. "+state.stage+"   "+theme.name:water?(compact?theme.name+"\n"+state.stage+"단계":theme.name+" · "+state.stage+"단계"):theme.name+"   |   "+state.stage+"단계"),water?15:11,water?0xffedf5ff:theme.muted,water);
        level.setIncludeFontPadding(false);level.setMaxLines(water&&compact?2:1);level.setEllipsize(water&&compact?null:TextUtils.TruncateAt.END);title.addView(level);
        u.click(title,Color.TRANSPARENT,6,this::showAlmanac);title.setContentDescription(theme.name+", "+state.stage+"단계, 마을 성장 안내");u.weight(head,title);
        TextView leaf=u.button(water?"꾸미기 · "+state.available+"장":compact?"꾸미기":""+state.available+"   꾸미기",Color.TRANSPARENT,ink,this::showDecorations);
        leaf.setTextSize(13);u.pad(leaf,7,4);leaf.setMinWidth(u.dp(48));u.startIcon(leaf,"leaf",water?0xffdce9b3:0xff5e714a,16,3);
        leaf.setContentDescription("마을 꾸미기, 남은 잎사귀 "+state.available+"장");head.addView(leaf);
        if(!water)root.addView(head);
        root.addView(map,new LinearLayout.LayoutParams(-1,0,1));
        VillageSceneView scene=activeScene!=null?activeScene:new VillageSceneView(this,theme);activeScene=scene;scene.setProgress(state);map.addView(scene,new FrameLayout.LayoutParams(-1,-1));
        if(water)map.addView(head,new FrameLayout.LayoutParams(-1,-2,Gravity.TOP));
        LinearLayout rail=u.col();u.pad(rail,tea?20:14,tea?9:10);
        if(tea){rail.setBackgroundColor(theme.paper);LinearLayout cap=u.row();
            u.weight(cap,u.text("오늘의 기록",16,theme.ink,true));
            cap.addView(u.text(LocalDate.now().format(DateTimeFormatter.ofPattern("M월 d일 E요일",Locale.KOREAN)),11,theme.muted,false));
            rail.addView(cap);u.space(rail,6);}
        LinearLayout actions=u.row();actions.setBaselineAligned(false);
        u.weight(actions,fieldAction("복약 기록","pill",false,this::chooseMedication));u.space(actions,8);
        u.weight(actions,fieldAction("마음 기록",water?"heart":"note",true,()->quick("MOOD","manual_mood","마음 체크인",12)));
        rail.addView(actions);if(tea)root.addView(rail);else map.addView(rail,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
        worldTools(map,scene,tea,water,head,rail);
        if(seenEarned>=0&&state.earned>seenEarned){
            TextView receipt=u.text("잎사귀 +"+(state.earned-seenEarned),14,theme.ink,true);
            receipt.setGravity(Gravity.CENTER);u.pad(receipt,12,6);receipt.setBackground(u.bg(theme.paper,12,false));
            receipt.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER_HORIZONTAL|Gravity.BOTTOM);
            cp.bottomMargin=u.dp(tea?14:80);map.addView(receipt,cp);int timeout=3600;
            if(Build.VERSION.SDK_INT>=29){
                android.view.accessibility.AccessibilityManager am=getSystemService(android.view.accessibility.AccessibilityManager.class);
                if(am!=null)timeout=am.getRecommendedTimeoutMillis(timeout,android.view.accessibility.AccessibilityManager.FLAG_CONTENT_TEXT);}
            receipt.postDelayed(()->receipt.setVisibility(View.GONE),timeout);
        }
        seenEarned=state.earned;
    }
    /** The map itself responds to taps; these controls expose the same exploration without precision gestures. */
    private void worldTools(FrameLayout map,VillageSceneView scene,boolean tea,boolean water,LinearLayout head,View rail){
        LinearLayout bar=u.row();bar.setBackground(u.bg(water?0xea273e58:0xedfcfaf0,24,false));
        int ink=water?Color.WHITE:theme.ink;
        if(water){
            careEntry=u.button("고양이",Color.TRANSPARENT,ink,this::showCatCare);
            careEntry.setTextSize(13);careEntry.setMinWidth(u.dp(48));u.pad(careEntry,9,2);
            u.startIcon(careEntry,"cat",0xfffae1bc,17,5);describeCare();bar.addView(careEntry);
            View line=new View(this);line.setBackgroundColor(0x80ffffff);
            bar.addView(line,new LinearLayout.LayoutParams(u.dp(1),u.dp(14)));
        }
        TextView browse=u.button(water?"골목 산책":"둘러보기",Color.TRANSPARENT,ink,scene::exploreNextPlace);browse.setTextSize(12);u.pad(browse,8,2);
        u.startIcon(browse,"path",ink,15,4);browse.setContentDescription("다음 장소 둘러보기");if(!tea)bar.addView(browse);
        View rule=new View(this);rule.setBackgroundColor(water?0x80ffffff:0x553e443b);if(!tea)bar.addView(rule,new LinearLayout.LayoutParams(u.dp(1),u.dp(14)));
        if(tea){
            TextView portal=u.button("",Color.TRANSPARENT,ink,scene::toggleOverview);
            portal.setTextSize(12);u.pad(portal,6,2);portal.setMinWidth(u.dp(48));
            boolean compact=getResources().getConfiguration().fontScale>1.25f||getResources().getConfiguration().screenWidthDp<340;
            if(compact){
                // Keep the large-type wordmark accessible; do not shrink the map switch's label.
                // This row takes layout space, not Canvas pixels, so none of the art is obscured.
                LinearLayout strip=u.row();strip.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);strip.setBackgroundColor(theme.paper);
                u.pad(strip,8,0);strip.addView(portal);root.addView(strip,root.indexOfChild(map),new LinearLayout.LayoutParams(-1,-2));
            }else head.addView(portal,1);
            scene.setCameraStateListener(()->{
                boolean courtyard=scene.isCourtyard();portal.setText(courtyard?"마을 전체":"찻집 앞");
                if(compact)u.startIcon(portal,courtyard?"overview":"nearby",ink,16,3);
                portal.setContentDescription(courtyard?"마을 전체 보기":"찻집 앞 돌아가기");
            });
        }else {
        android.widget.ImageButton camera=new android.widget.ImageButton(this);camera.setScaleType(android.widget.ImageView.ScaleType.CENTER);
        u.click(camera,Color.TRANSPARENT,24,()->{
            scene.toggleOverview();camera.announceForAccessibility(scene.isOverview()?"마을을 넓게 봐요":"가까운 풍경을 봐요");});
        // Gestures, native camera control, and a stage unlock share a single mode signal.
        scene.setCameraStateListener(()->{
            boolean wide=scene.isOverview();camera.setImageDrawable(u.glyph(wide?"nearby":"overview",ink,17));
            camera.setContentDescription(wide?"고양이 가까이 보기":"마을 전체 보기");
        });bar.addView(camera,new LinearLayout.LayoutParams(u.dp(48),u.dp(48)));
        }
        FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);
        bp.setMarginEnd(u.dp(10));bp.topMargin=u.dp(water?78:8);if(!tea)map.addView(bar,bp);
        if(water)head.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{int y=b+u.dp(3);if(bp.topMargin!=y){bp.topMargin=y;bar.setLayoutParams(bp);}});
        // Selection reveals an optional, explicit entry to the diary. Walking and greeting never write a record.
        LinearLayout place=u.row();place.setOrientation(LinearLayout.HORIZONTAL);place.setBackground(u.bg(theme.paper,14,true));
        TextView enter=u.button("",Color.TRANSPARENT,theme.ink,()->{});enter.setTextSize(14);u.pad(enter,12,4);place.addView(enter);
        TextView close=u.button("×",Color.TRANSPARENT,theme.muted,()->place.setVisibility(View.GONE));close.setTextSize(20);close.setMinWidth(u.dp(48));close.setContentDescription("장소 안내 닫기");place.addView(close);
        FrameLayout.LayoutParams pp=new FrameLayout.LayoutParams(-2,-2,Gravity.START|Gravity.BOTTOM);
        pp.setMarginStart(u.dp(12));pp.bottomMargin=u.dp(tea?12:76);map.addView(place,pp);place.setVisibility(View.GONE);
        if(!tea)rail.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{int h=b-t+u.dp(4);if(pp.bottomMargin!=h){pp.bottomMargin=h;place.setLayoutParams(pp);}});
        if(water){
            // A brief keepsake caption lives outside the cat's stage. No modal, sound, or extra visit.
            final TextView hint=u.text("",13,theme.ink,true);careReceipt=hint;u.pad(hint,12,6);
            hint.setBackground(u.bg(theme.paper,10,false));hint.setGravity(Gravity.CENTER);
            hint.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            FrameLayout.LayoutParams hp=new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER_HORIZONTAL|Gravity.BOTTOM);
            hp.bottomMargin=u.dp(76);hp.setMarginStart(u.dp(10));hp.setMarginEnd(u.dp(10));map.addView(hint,hp);hint.setVisibility(View.GONE);
            rail.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{int n=b-t+u.dp(6);if(hp.bottomMargin!=n){hp.bottomMargin=n;hint.setLayoutParams(hp);}});
        }
        scene.setOnSelectionCleared(()->{place.setVisibility(View.GONE);hideCareReceipt.run();});
        scene.setStrokeCompletedListener(()->recordCare("pet",""));
        scene.setInteractionListener((id,title)->{
            hideCareReceipt.run();
            final String kind="flowerbed".equals(id)?"WALK":"starter".equals(id)?"MOOD":"NOTE";
            final String what="WALK".equals(kind)?"산책 기록":"MOOD".equals(kind)?"마음 기록":"메모 쓰기";
            String here=water&&!title.isEmpty()?title:"starter".equals(id)?(tea?"찻집":"섬"):"flowerbed".equals(id)?"꽃밭":"tea_table".equals(id)?"찻상":"이곳";
            enter.setText(here+"에서 "+what+"  ›");enter.setContentDescription(title+"에서 "+what+" 열기");
            enter.setMaxWidth(Math.max(u.dp(120),map.getWidth()-u.dp(78)));
            enter.setOnClickListener(v->{if("WALK".equals(kind))quick("WALK","manual_walk","산책과 햇빛",17);
                else if("MOOD".equals(kind))quick("MOOD","manual_mood","마음 체크인",12);
                else quick("NOTE","manual_note","날짜 메모",12);});
            place.setVisibility(View.VISIBLE);
        });
    }
    private TextView fieldAction(String label,String icon,boolean primary,Runnable action){
        boolean tea=theme==VillageTheme.A,water=theme==VillageTheme.C;
        int ink=tea&&primary?Color.WHITE:theme.ink;
        int fill=tea?(primary?theme.accent:theme.wash):water?(primary?0xffe1edf9:0xfffff5e9):0xfffff2d8;
        TextView v=u.button(label,fill,ink,action);v.setGravity(Gravity.CENTER);v.setTextSize(15);v.setMinHeight(u.dp(50));
        u.startIcon(v,icon,ink,19,6);v.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        // Center icon and label as a group instead of pinning the icon to the outside edge.
        v.addOnLayoutChangeListener((view,l,t,r,b,ol,ot,or,ob)->{
            int group=u.dp(25)+(int)Math.ceil(v.getPaint().measureText(v.getText().toString()));
            int pad=Math.max(u.dp(3),(r-l-group)/2);
            if(v.getPaddingLeft()!=pad)v.setPadding(pad,u.dp(5),pad,u.dp(5));
        });
        if(theme==VillageTheme.D)v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x263c3020),new FieldSign(this),null));
        else v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x263b5344),u.bg(fill,tea?10:8,false),null));
        return v;
    }
    /* Reusable scrollable, bottom-aligned stationery. Large fonts can scroll the sheet instead of
       losing its buttons. No dismiss sound, nudge, keyboard, opaque full-screen interstitial. */
    private final class FieldSheet {
        final Dialog dialog=new Dialog(MainActivity.this);
        final LinearLayout list=u.col();
        FieldSheet(String title,String subtitle){
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout page=u.col();page.setPadding(u.dp(19),u.dp(12),u.dp(19),u.dp(14));
            page.setBackground(u.bg(theme.paper,18,false));
            LinearLayout heading=u.row();TextView titleView=u.text(title,22,theme.ink,true);u.heading(titleView);u.weight(heading,titleView);
            TextView close=u.button("닫기",theme.paper,theme.accent,dialog::dismiss);u.pad(close,6,4);close.setMinWidth(u.dp(48));close.setTextSize(14);heading.addView(close);
            page.addView(heading);TextView intro=u.text(subtitle,14,theme.muted,false);page.addView(intro);u.space(page,9);page.addView(list);
            ScrollView scrollSheet=new ScrollView(MainActivity.this);scrollSheet.setBackgroundColor(Color.TRANSPARENT);scrollSheet.setVerticalScrollBarEnabled(false);
            scrollSheet.addView(page);dialog.setContentView(scrollSheet);dialog.setCanceledOnTouchOutside(true);
        }
        void row(String glyph,String label,String details,String right,boolean enabled,Runnable click){
            u.divider(list);LinearLayout row=u.row();u.pad(row,4,8);row.setMinimumHeight(u.dp(60));
            int ink=enabled?theme.accent:theme.muted;
            FrameLayout patch=new FrameLayout(MainActivity.this);patch.setBackground(u.bg(theme.wash,theme==VillageTheme.D?8:12,false));
            patch.addView(u.icon(glyph,ink,22),new FrameLayout.LayoutParams(u.dp(22),u.dp(22),Gravity.CENTER));
            row.addView(patch,new LinearLayout.LayoutParams(u.dp(36),u.dp(36)));u.space(row,10);
            LinearLayout labels=u.col();labels.addView(u.text(label,16,theme.ink,true));
            if(!details.isEmpty())labels.addView(u.text(details,13,theme.muted,false));u.weight(row,labels);
            if(!right.isEmpty()){u.space(row,5);row.addView(u.text(right,14,ink,true));}
            if(enabled){u.click(row,theme.paper,5,click);row.setContentDescription(label+", "+details+", "+right);}
            else{row.setFocusable(true);row.setContentDescription(label+", "+details+", "+right);row.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);}
            list.addView(row);
        }
        void open(){
            Window w=dialog.getWindow();if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);
                w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND|WindowManager.LayoutParams.FLAG_SECURE);
                WindowManager.LayoutParams lp=w.getAttributes();lp.dimAmount=.34f;lp.gravity=theme==VillageTheme.D?Gravity.CENTER:Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL;w.setAttributes(lp);}
            dialog.show();if(w!=null)w.setLayout(Math.min(u.dp(470),getResources().getDisplayMetrics().widthPixels-u.dp(theme==VillageTheme.D?26:0)),-2);
        }
    }
    private void describeCare(){
        if(careEntry!=null)careEntry.setContentDescription("꼬리붓과 놀기, "+CatCare.read(this).bondLine()+", 간식과 놀이 고르기");
    }
    private void showCatCare(){
        if(activeScene==null)return;
        final CatCare.Snapshot bond=CatCare.read(this);
        FieldSheet sheet=new FieldSheet("꼬리붓과 놀기",bond.bondLine());
        TextView foodTitle=u.text("간식 접시",16,theme.ink,true);u.heading(foodTitle);sheet.list.addView(foodTitle);
        u.space(sheet.list,5);
        // Full labels become stacked rows at large font sizes rather than shrinking to fit.
        boolean stacked=getResources().getConfiguration().fontScale>1.28f||getResources().getConfiguration().screenWidthDp<300;
        LinearLayout tray=stacked?u.col():u.row();tray.setBaselineAligned(false);sheet.list.addView(tray);
        CatCare.Food[] foods=CatCare.foods();
        for(int i=0;i<foods.length;i++){
            final CatCare.Food f=foods[i];
            Runnable offer=()->{sheet.dialog.dismiss();giveCare("feed",f.id);};
            LinearLayout serving=stacked?u.row():u.col();
            serving.setGravity(stacked?Gravity.CENTER_VERTICAL:Gravity.CENTER);
            u.pad(serving,stacked?12:2,stacked?4:8);serving.setMinimumHeight(u.dp(stacked?50:74));
            serving.addView(u.icon(f.id,f.color,stacked?30:32),new LinearLayout.LayoutParams(u.dp(stacked?30:32),u.dp(stacked?30:32)));
            u.space(serving,stacked?12:3);
            LinearLayout words=u.col();words.setGravity(stacked?Gravity.START:Gravity.CENTER);
            TextView label=u.text(f.label,14,theme.ink,true);label.setGravity(stacked?Gravity.START:Gravity.CENTER);words.addView(label);serving.addView(words);

            if(bond.has("feed",f.id)){
                TextView tasted=u.text((bond.knowsFavorite()&&f==CatCare.SALMON)?"좋아하는 맛":"맛본 간식",11,theme.muted,false);tasted.setGravity(stacked?Gravity.START:Gravity.CENTER);words.addView(tasted);
            }else if(stacked)words.addView(u.text(f.hint,12,theme.muted,false));
            u.click(serving,theme.wash,10,offer);serving.setContentDescription(f.label+" 주기, "+f.hint+(bond.has("feed",f.id)?", 맛본 간식":""));
            if(i>0)u.space(tray,stacked?4:6);
            if(stacked)tray.addView(serving);else tray.addView(serving,new LinearLayout.LayoutParams(0,-2,1));
        }
        u.space(sheet.list,12);
        sheet.row("hand","쓰다듬기","고양이 몸을 직접 문질러도 좋아요.","",true,()->{sheet.dialog.dismiss();giveCare("pet","");});
        sheet.row("yarn","실공 굴리기","발앞으로 작은 실공을 굴려요.","",true,()->{sheet.dialog.dismiss();giveCare("play","");});
        if(bond.canRest())sheet.row("moon","나란히 쉬기","물가에 함께 자리를 잡아요.","",true,()->{sheet.dialog.dismiss();giveCare("rest","");});
        sheet.row("postcard","골목 엽서함",bond.cardCount==0?"함께 지낸 장면을 한 장씩 모아요.":"간직한 엽서 "+bond.cardCount+"장","열기",true,()->{sheet.dialog.dismiss();showCatAlbum();});
        u.space(sheet.list,10);
        String hint=bond.canRest()?"쉬었다 돌아와도 친밀도는 그대로예요.":"서로 다른 추억 세 가지가 생기면 나란히 쉴 수 있어요.";
        sheet.list.addView(u.text("함께한 기억 "+bond.count+"개 · "+hint,13,theme.muted,false));
        sheet.open();
    }
    private void showCatAlbum(){
        CatCare.Snapshot bond=CatCare.read(this);FieldSheet sheet=new FieldSheet("골목 엽서함",bond.bondLine()+" · 엽서 "+bond.cardCount+"장");
        for(CatCare.Postcard card:CatCare.postcards())if(bond.has(card)){
            sheet.row(card.icon,card.title,card.story,"",false,()->{});
        }
        for(CatCare.Postcard card:CatCare.postcards())if(!bond.has(card)){
            sheet.row("postcard","다음 장면의 실마리",card.hint,"",false,()->{});break;
        }
        if(bond.knowsFavorite())sheet.row("salmon","꼬리붓의 단골 메뉴","세 가지를 맛본 꼬리붓이 고른 건 연어 한 점이에요.","",false,()->{});
        u.space(sheet.list,8);TextView back=u.button("다시 놀기",theme.wash,theme.ink,()->{sheet.dialog.dismiss();showCatCare();});
        sheet.list.addView(back);sheet.open();
    }
    private void giveCare(String action,String food){
        VillageSceneView scene=activeScene;if(scene==null||!village)return;
        if(!recordCare(action,food))return;
        scene.care(action,food);
    }
    private boolean recordCare(String action,String food){
        CatCare.Change change=CatCare.spendTime(this,action,food);
        if(!change.accepted)return false;
        describeCare();
        if(careReceipt==null)return true;careReceipt.removeCallbacks(hideCareReceipt);
        String line=change.feedback(action,food);
        if(line.isEmpty()){careReceipt.setVisibility(View.GONE);return true;}
        careReceipt.setText(line);careReceipt.setVisibility(View.VISIBLE);
        int ms=4300;
        if(Build.VERSION.SDK_INT>=29){
            android.view.accessibility.AccessibilityManager am=getSystemService(android.view.accessibility.AccessibilityManager.class);
            if(am!=null)ms=am.getRecommendedTimeoutMillis(ms,android.view.accessibility.AccessibilityManager.FLAG_CONTENT_TEXT);
        }
        careReceipt.postDelayed(hideCareReceipt,ms);return true;
    }
    private void showAlmanac(){
        VillageProgress.Snapshot state=VillageProgress.snapshot(this);
        VillageArt art=VillageArt.load(this,theme);
        FieldSheet sheet=new FieldSheet("마을 성장 수첩",theme.name+" · "+state.stage+"단계");
        sheet.row("leaf","지금까지 모은 잎사귀",state.earned+"장 중 "+state.available+"장을 꾸미기에 쓸 수 있어요.","",false,()->{});
        sheet.row("home","자라는 마을",state.nextThreshold<0?"마을의 모든 풍경이 열렸어요.":"잎사귀를 총 "+state.nextThreshold+"장 모으면 "+art.placeName(state.stage+1)+" 풍경이 생겨요.","",false,()->{});
        TextView note=u.text("복약·마음·수면·산책을 기록하면 하루에 종류별로 한 장씩 남아요. 점수나 복용 여부는 상관없고, 쉬는 날에도 마을은 그대로예요.",14,HomeUi.QUIET,false);
        u.space(sheet.list,10);sheet.list.addView(note);
        if(activeScene!=null){
            sheet.row("path","골목 산책","책방과 열려 있는 장소를 한 곳씩 들러요.","산책",true,()->{sheet.dialog.dismiss();if(activeScene!=null)activeScene.exploreNextPlace();});
            u.space(sheet.list,12);sheet.row("cat","꼬리붓에게 인사","고양이를 직접 눌러도 반응해요.","인사",true,()->{sheet.dialog.dismiss();if(activeScene!=null)activeScene.greetCat();});
            sheet.row("overview","처음 시점으로","길을 끌어 둘러본 뒤 제자리로 돌아와요.","돌아가기",true,()->{sheet.dialog.dismiss();if(activeScene!=null)activeScene.resetCamera();});
        }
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
    private void chooseMedication(){chooseMedication(java.time.ZonedDateTime.now());}
    void chooseMedication(java.time.ZonedDateTime now){
        List<Schedule> meds=new ArrayList<>();for(Schedule s:Store.getSchedules(this))if(Schedule.MEDICATION.equals(s.type))meds.add(s);
        String yesterday=now.toLocalDate().minusDays(1).toString();
        List<Schedule> late=new ArrayList<>();
        for(Schedule med:meds)if(RhythmTime.overnight(med.type,med.hour,LocalDate.parse(yesterday),now)
                && !AlarmReceiver.medicationRecorded(this,yesterday,med.id))late.add(med);
        if(meds.size()==1&&late.isEmpty()){Schedule only=meds.get(0);quick("MEDICATION",only.id,only.label,only.hour);return;}
        FieldSheet sheet=new FieldSheet("어떤 복약 기록인가요?",meds.isEmpty()?"나에게 맞는 복약 항목을 먼저 만들어 주세요.":
                late.isEmpty()?"기록할 항목을 고르면 시간 선택창이 열려요.":"어제 저녁 예정 기록도 오늘 새벽 시각으로 남길 수 있어요.");
        for(Schedule med:late){
            sheet.row("pill","어제 · "+med.label,"전날 예정 기록 · 실제 복용일은 오늘","기록",true,
                ()->{sheet.dialog.dismiss();quickForDate("MEDICATION",med.id,med.label,med.hour,yesterday,true,true);});
        }
        if(meds.isEmpty())sheet.row("plus","복약 항목 만들기","","추가",true,()->{sheet.dialog.dismiss();showPage(true);editSchedule(null);});
        else{Map<String,JSONObject> logs=new HashMap<>();JSONArray entries=Store.getDay(this,Store.today()).optJSONArray("meds");
            if(entries!=null)for(int i=0;i<entries.length();i++){JSONObject o=entries.optJSONObject(i);if(o!=null)logs.put(o.optString("scheduleId"),o);}
            for(Schedule med:meds){JSONObject recorded=logs.get(med.id);
                sheet.row("pill",med.label,(late.isEmpty()?"":"오늘 · ")+(recorded!=null?medSummary(recorded,Store.today()):"예정 "+clock(med.hour,med.minute)),recorded!=null?"수정":"선택",true,()->{sheet.dialog.dismiss();quick("MEDICATION",med.id,med.label,med.hour);});}
        }
        sheet.open();
    }
    private void addNav(LinearLayout nav,String title,String glyph,boolean active,Runnable action){
        int tone=village?(theme==VillageTheme.C?(active?Color.WHITE:0xffdae5ef):(active?theme.ink:theme.muted)):(active?HomeUi.LEAF:HomeUi.QUIET);
        int bg=village?(theme==VillageTheme.C?theme.accent:theme.paper):HomeUi.CARD;
        String navTitle=title;
        if(getResources().getConfiguration().fontScale>1.25f||getResources().getConfiguration().screenWidthDp<340)
            navTitle="home".equals(glyph)?"마을":"note".equals(glyph)?"기록":"bell".equals(glyph)?"알림":"보고서";
        TextView t=u.button(navTitle,bg,tone,action);t.setTextSize(12);u.pad(t,3,4);t.setMinHeight(u.dp(52));
        t.setCompoundDrawables(null,u.glyph(glyph,tone,20),null,null);t.setCompoundDrawablePadding(u.dp(1));
        if(active){t.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));
            if(village){int selectedInk=theme==VillageTheme.C?Color.WHITE:theme.accent;t.setTextColor(selectedInk);
                t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x20385a49),new NavUnderline(this,selectedInk),null));}
            else t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x26385a49),u.bg(HomeUi.SAGE,10,false),null));}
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
            recordRow("pill",caption,m==null?(s.enabled?"복약 기록 없음":"복약 기록 없음 · 알림 꺼짐"):medSummary(m,date),m==null?"기록":"수정",()->quick("MEDICATION",s.id,caption,s.hour));medCount++;}
        for(JSONObject m:meds.values()){String n=m.optString("label","복약");recordRow("pill",n,medSummary(m,date),"수정",()->quick("MEDICATION",m.optString("scheduleId"),n,m.optInt("hour",8)));medCount++;}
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
    private String medSummary(JSONObject m,String scheduledDate){
        if("skipped".equals(m.optString("status")))return "미복용으로 기록";
        if(!"taken".equals(m.optString("status"))||!m.has("hour"))return "복약 기록 없음";
        String actual=m.optString("takenDate",scheduledDate),prefix="";
        if(!scheduledDate.equals(actual))try{prefix=LocalDate.parse(actual).format(DateTimeFormatter.ofPattern("M월 d일",Locale.KOREAN))+" ";}catch(java.time.DateTimeException ignored){}
        return prefix+hourText(m.optInt("hour"))+" 복용";
    }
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
        quickForDate(type,id,label,hour,village?Store.today():date,
            RhythmTime.overnightEligible(type,hour));
    }
    private void quickForDate(String type,String id,String label,int hour,String scheduledDate,boolean overnightEligible){
        quickForDate(type,id,label,hour,scheduledDate,overnightEligible,false);
    }
    private void quickForDate(String type,String id,String label,int hour,String scheduledDate,boolean overnightEligible,boolean preferNextDay){
        Intent i=new Intent(this,QuickLogActivity.class);i.putExtra("type",type);i.putExtra("date",scheduledDate);i.putExtra("scheduleId",id);i.putExtra("label",label);i.putExtra("hour",hour);
        i.putExtra("overnightEligible",overnightEligible);i.putExtra("preferNextDay",preferNextDay);startActivity(i);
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
        LinearLayout sounds=u.row();u.pad(sounds,1,7);
        LinearLayout swords=u.col();swords.addView(u.text("고양이 소리",16,HomeUi.INK,true));
        swords.addView(u.text("탭하면 야옹, 쓰다듬으면 골골. 무음 모드에서는 소리를 내지 않아요.",13,HomeUi.QUIET,false));u.weight(sounds,swords);
        Switch audio=new Switch(this);audio.setMinWidth(u.dp(48));audio.setMinHeight(u.dp(48));audio.setContentDescription("고양이 소리");
        audio.setChecked(CatVoice.enabled(this));audio.setOnCheckedChangeListener((button,on)->getSharedPreferences("ui",MODE_PRIVATE).edit().putBoolean("cat_sound",on).apply());
        sounds.addView(audio);body.addView(sounds);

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
