package com.harurhythm.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityManager;
import android.view.accessibility.AccessibilityNodeInfo;

/** A small offline walkable world. Health records never enter touch handling or animation.
 * World points are normalized to the same painted plate used by every camera size. */
public final class VillageSceneView extends View {
    static final String[] PLACES={"꼬리붓","찻집 터","들꽃밭","우편 오두막","나무다리","유리 온실","연못 독서터","마을 장터"};
    private static final int ACTION_BASE=0x014d7200,FRAME_MS=33;
    private static final String[] PLACE_IDS={"cat","starter","stage2","stage3","stage4","stage5","stage6","stage7","flowerbed","lantern","bench","tea_table"};
    public interface InteractionListener { void onPlaceSelected(String id,String title); }
    private InteractionListener listener;
    private Runnable clearSelection,cameraChanged;private boolean publishedOverview;
    VillageArt art;
    VillageWalk actor;
    VillageCamera camera;
    private final VillageCatRenderer cats;
    private final VillageFieldPlay play=new VillageFieldPlay();
    private final VillageBreeze breeze=new VillageBreeze();
    private String quietPlace="";
    private final Rect visible=new Rect();
    private final RectF dest=new RectF();
    private final PointF captionAnchor=new PointF();
    private final RectF unitPlate=new RectF(0,0,1,1);
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final VillageAtmosphere ink;
    private final SharedPreferences prefs;
    private final AccessibilityManager access;
    private final float density,slop;
    private float seconds,idleAfter=8,noticeUntil=0,markUntil=0,markX,markY,landmarkX,landmarkY,placeAt=-20;
    private float downX,downY,lastX,lastY,span,midX,midY;
    private boolean gesture,drag,pinched,ready,running,follow;
    private String selected="",notice="",arrival="";
    private int stage=1,decos,walkCount,cycle;
    private long last;
    private final Runnable clearStatic=()->{notice="";markUntil=0;play.cancel();invalidate();};
    private final Runnable tick=new Runnable(){public void run(){
        if(!running)return;if(!eligible()){stop();return;}
        long now=SystemClock.uptimeMillis();float dt=Math.max(0,Math.min(120,now-last))*.001f;last=now;
        advance(dt);invalidate();postDelayed(this,FRAME_MS);
    }};
    private final SharedPreferences.OnSharedPreferenceChangeListener watcher=(s,k)->{if("scene_motion".equals(k)){refresh();invalidate();}};
    private final AccessibilityManager.TouchExplorationStateChangeListener accessWatcher=enabled->{refresh();invalidate();};
    public VillageSceneView(Context c){this(c,VillageTheme.current(c));}
    VillageSceneView(Context c,VillageTheme theme){
        super(c);prefs=c.getSharedPreferences("ui",Context.MODE_PRIVATE);access=c.getSystemService(AccessibilityManager.class);
        density=getResources().getDisplayMetrics().density;slop=ViewConfiguration.get(c).getScaledTouchSlop();
        cats=VillageCatRenderer.body(c);
        enterPlate(theme==VillageTheme.A?VillageArt.home(c):VillageArt.load(c,theme),false);ink=new VillageAtmosphere(getResources(),art.theme);
        setClickable(true);setFocusable(true);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setProgress(VillageProgress.snapshot(c));ready=true;
    }
    private void enterPlate(VillageArt next,boolean wide){
        art=next;camera=new VillageCamera(art.game);camera.update(getWidth(),getHeight());
        if(wide)camera.showAll();
        actor=new VillageWalk(art.game.makeGraph(),art.game.start);actor.map.stage=stage;
        actor.left=art.courtyard;
        follow=false;gesture=false;drag=false;pinched=false;selected="";arrival="";notice="";
        play.reset();breeze.cancel();quietPlace="";markUntil=0;noticeUntil=0;placeAt=-20;idleAfter=seconds+8;walkCount=0;
        clearChip();
    }
    boolean isCourtyard(){return art.courtyard;}
    private void enterWorld(){
        if(!art.courtyard)return;
        enterPlate(VillageArt.load(getContext(),VillageTheme.A),true);describe();updateMode();invalidate();
    }
    private void enterCourtyard(){
        enterPlate(VillageArt.home(getContext()),false);describe();updateMode();invalidate();
    }
    public void setCameraStateListener(Runnable r){cameraChanged=r;publishedOverview=isOverview();if(r!=null)r.run();}
    private void updateMode(){if(publishedOverview!=isOverview()){publishedOverview=isOverview();if(cameraChanged!=null)cameraChanged.run();}}
    public void setOnSelectionCleared(Runnable r){clearSelection=r;}
    private void clearChip(){if(clearSelection!=null)clearSelection.run();}
    public void setInteractionListener(InteractionListener l){listener=l;}
    public void setProgress(VillageProgress.Snapshot s){
        if(s==null)return;int old=stage;stage=Math.min(7,Math.max(1,s.stage));actor.map.stage=stage;
        decos=(s.hasDecoration("flowerbed")?1:0)|(s.hasDecoration("lantern")?2:0)|(s.hasDecoration("bench")?4:0);
        if(ready&&stage>old&&camera.width>0){
            if(art.courtyard)enterWorld();else camera.showAll();follow=false;updateMode();
        }
        describe();invalidate();
    }
    private void describe(){
        setContentDescription(art.theme.name+(art.courtyard?", 찻집 앞마당":"")+", "+stage+"단계. "+art.placeName(stage)+
            ((decos&1)!=0?", 꽃 화단":"")+((decos&2)!=0?", 등불":"")+((decos&4)!=0?", 벤치":"")+
            ". 두 번 탭해 고양이에게 인사하거나 동작 메뉴에서 장소를 골라 보세요.");
    }
    private boolean reduced(){return !prefs.getBoolean("scene_motion",true)||!ValueAnimator.areAnimatorsEnabled()||(access!=null&&access.isTouchExplorationEnabled());}
    private boolean eligible(){return ready&&isAttachedToWindow()&&getWindowVisibility()==VISIBLE&&isShown()&&hasWindowFocus()&&!reduced()&&getGlobalVisibleRect(visible)&&!visible.isEmpty();}
    private void stop(){running=false;removeCallbacks(tick);}
    private void refresh(){if(!ready)return;
        if(reduced()&&"breeze".equals(selected))breeze.finishWithoutMotion(seconds);
        if(reduced()&&(actor.walking()||actor.pendingBeat())){
            actor.finishWithoutMotion();
            if(inspecting()||"water".equals(selected)||"breeze".equals(selected)||!quietPlace.isEmpty())faceLandmark();
            if("breeze".equals(selected))breeze.arrived(seconds);
            if(!arrival.isEmpty()){play.event(selected,seconds);speak(arrival,false);arrival="";}
            else if(!quietPlace.isEmpty()){play.event(quietPlace,seconds);quietPlace="";}
            else if("water".equals(selected)){removeCallbacks(clearStatic);postDelayed(clearStatic,2200);}
            if(follow&&!gesture)camera.track(actor.x,actor.y,3f,heroWidth());
            follow=false;invalidate();
        }
        if(!eligible())stop();else if(!running){running=true;last=SystemClock.uptimeMillis();postDelayed(tick,FRAME_MS);invalidate();}
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();prefs.registerOnSharedPreferenceChangeListener(watcher);
        if(access!=null)access.addTouchExplorationStateChangeListener(accessWatcher);post(this::refresh);}
    @Override protected void onDetachedFromWindow(){stop();removeCallbacks(clearStatic);prefs.unregisterOnSharedPreferenceChangeListener(watcher);
        if(access!=null)access.removeTouchExplorationStateChangeListener(accessWatcher);
        super.onDetachedFromWindow();}
    @Override public void onVisibilityAggregated(boolean v){super.onVisibilityAggregated(v);if(ready){if(v)refresh();else stop();}}
    @Override protected void onWindowVisibilityChanged(int v){super.onWindowVisibilityChanged(v);refresh();}
    @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);refresh();}
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){super.onSizeChanged(w,h,ow,oh);if(ready){camera.update(w,h);post(this::refresh);}}
    public void toggleOverview(){
        if(art.theme==VillageTheme.A){if(art.courtyard)enterWorld();else enterCourtyard();return;}
        follow=false;if(camera.overview)resetCamera();else camera.showAll();updateMode();invalidate();
    }
    public void resetCamera(){
        if(art.theme==VillageTheme.A&&!art.courtyard){enterCourtyard();return;}
        follow=false;camera.reset();if(!art.courtyard)camera.track(actor.x,actor.y,3f,heroWidth());updateMode();invalidate();
    }
    public boolean isOverview(){return art.theme==VillageTheme.A?!art.courtyard:camera.overview;}
    public void zoomBy(float factor){follow=false;camera.zoomAt(factor,getWidth()*.5f,getHeight()*.5f);updateMode();invalidate();}
    private void speak(String text,boolean announce){
        notice=text;noticeUntil=seconds+3.3f;
        if(announce)announceForAccessibility(text);
        removeCallbacks(clearStatic);if(reduced())postDelayed(clearStatic,3700);invalidate();
    }
    private void pauseRoam(){idleAfter=seconds+16;}
    public void greet(){greetCat();}
    public void greetCat(){camera.track(actor.x,actor.y,3f,heroWidth());greetToward(!actor.left);}
    private void greetToward(boolean left){
        clearChip();play.cancel();quietPlace="";pauseRoam();selected="cat";arrival="";markUntil=0;actor.greet(left);
        String[] greetings={"왔구나.","여기, 옆에 앉아.","같이 좀 걸을까?"};
        speak(greetings[(cycle++)%greetings.length],true);
    }
    private boolean available(String id){
        if("starter".equals(id))return true;
        if("tea_table".equals(id))return art.courtyard;
        for(VillageArt.Item p:art.items)if(p.id.equals(id))return p.shown(stage,decos);
        return false;
    }
    public void exploreNextPlace(){
        int at=0;for(int i=0;i<PLACE_IDS.length;i++)if(PLACE_IDS[i].equals(selected))at=i;
        for(int k=1;k<PLACE_IDS.length+1;k++){String id=PLACE_IDS[(at+k)%PLACE_IDS.length];
            if(available(id)){visit(id);return;}}
    }
    private String title(String id){if(id.equals("tea_table"))return "찻상";if(id.equals("starter"))return art.starterLabel;
        for(VillageArt.Item item:art.items)if(item.id.equals(id))return item.label;return "";}
    private String pose(String id){
        switch(id){
            case "tea_table": return "sniff";
            case "bench":case "stage6": return "rest";
            case "flowerbed":case "stage2":case "stage5": return "sniff";
            case "stage3":case "stage7": return "greet";
            case "stage4":return "idle";
            case "starter":return art.theme==VillageTheme.A?"sniff":"sit";
            default:return "sit";
        }
    }
    private String line(String id){
        switch(id){
            case "tea_table":return "찻잔에서 유자 향이 나.";
            case "starter":return art.theme==VillageTheme.C?"책방 불빛이 따뜻해.":art.theme==VillageTheme.A?"찻집 앞은 따뜻해.":"여긴 바람이 잘 들어.";
            case "flowerbed": case "stage2":return "킁킁. 이 꽃은 무슨 향이지?";
            case "stage3":return "편지 한 장이 도착했네.";
            case "stage4":return "다리 밑 물소리, 들려?";
            case "stage5":return "새 잎이 고개를 내밀었어.";
            case "stage6":return "한 페이지 읽다가 … 꾸벅.";
            case "stage7":return "마을 장터에 마실 왔어.";
            case "lantern":return "여기는 불빛이 포근해.";
            case "bench":return "잠깐 눈을 붙일래.";
            default:return "잠깐 쉬어 갈까?";
        }
    }
    private VillagePaths.Snap approach(String id){
        Integer node=art.game.targets.get(id);
        if(node!=null&&actor.map.minStage[node]<=stage)return actor.map.node(node);
        if(node!=null)return actor.map.snap(actor.map.p[node].x,actor.map.p[node].y);
        for(VillageArt.Item p:art.items)if(p.id.equals(id))return actor.map.snap(p.x,p.y+.025f);
        return actor.map.snap(art.starterX,art.starterY);
    }
    public boolean visitPlace(String id){
        if(id==null)return false;
        if(art.courtyard&&!available(id)){
            VillageArt world=VillageArt.load(getContext(),VillageTheme.A);
            boolean unlocked=false;for(VillageArt.Item p:world.items)if(p.id.equals(id)&&p.shown(stage,decos))unlocked=true;
            if(!unlocked)return false;
            enterWorld();
        }
        if(!available(id))return false;visit(id);return true;
    }
    private void visit(String id){
        if(!available(id))return;
        String title=title(id);VillagePaths.Snap goal=approach(id);
        pauseRoam();play.cancel();quietPlace="";play.event(id,seconds);selected=id;markX=goal.point.x;markY=goal.point.y;markUntil=seconds+4;
        landmarkX=art.starterX;landmarkY=art.starterY;placeAt=seconds;
        RectF hit=art.game.hotspots.get(id);
        if(art.courtyard&&hit!=null){landmarkX=hit.centerX();landmarkY=hit.centerY();}
        for(VillageArt.Item p:art.items)if(p.id.equals(id)){landmarkX=p.x;landmarkY=p.y-p.w*.15f;break;}
        boolean still=reduced();actor.go(goal,pose(id),art.courtyard&&"starter".equals(id)?"listen":"",still);
        if(!actor.walking())faceLandmark();follow=!still;arrival=actor.walking()?line(id):"";
        if(still)camera.track(actor.x,actor.y,2f,heroWidth());
        if(actor.walking()){
            // The destination ring and planted turn already acknowledge the tap. Do
            // not put competing travel text over the thing someone just asked to see.
            notice="";noticeUntil=0;removeCallbacks(clearStatic);announceForAccessibility(title+"에 가요.");invalidate();
        }else speak(line(id),true);
        if(listener!=null)listener.onPlaceSelected(id,title);
    }
    private void faceLandmark(){if(Math.abs(landmarkX-actor.x)>.01f)actor.left=landmarkX<actor.x;}
    private void ground(VillagePaths.Snap goal){
        clearChip();pauseRoam();play.cancel();quietPlace="";selected="ground";markX=goal.point.x;markY=goal.point.y;markUntil=seconds+3;
        boolean still=reduced();actor.go(goal,"idle",still);follow=!still;arrival="";
        notice="";if(still){camera.track(actor.x,actor.y,2f,heroWidth());postDelayed(clearStatic,1400);}invalidate();
    }
    /** Tiny repeatable game, not a journal entry. A menu/TalkBack action has exactly the same outcome. */
    public void playByWater(){
        VillageMap.Wisp w=VillageFieldPlay.nearestWater(art.game,actor.x,actor.y,false);if(w==null)return;
        float tx=camera.x(w.x),ty=camera.y(w.y);
        if(tx<0||tx>getWidth()||ty<0||ty>getHeight()){camera.showAll();updateMode();}
        playByWater(w);
    }
    /** A scalar alternative to accurately tapping a branch (including TalkBack/Switch
     * Access). A repeat tap restarts a single encounter; nothing is collected or saved. */
    public void followBreeze(){
        float x=art.theme==VillageTheme.D?.50f:art.theme==VillageTheme.C?.55f:.22f;
        float y=art.theme==VillageTheme.D?.35f:art.theme==VillageTheme.C?.38f:.06f;
        if(camera.x(x)<0||camera.x(x)>getWidth()||camera.y(y)<0||camera.y(y)>getHeight()){
            if(art.courtyard)camera.reset();else camera.showAll();updateMode();
        }
        followBreeze(x,y);
    }
    private void followBreeze(float x,float y){
        clearChip();removeCallbacks(clearStatic);play.cancel();quietPlace="";pauseRoam();
        notice="";noticeUntil=0;markUntil=0;selected="breeze";
        // The object can travel in the air; the resident *always* chooses a dry path.
        // Pick a short excursion near the player, not a long route to the tree's trunk.
        float dx=VillageMap.clip((x-actor.x)*.56f,-.24f,.24f);
        if(Math.abs(dx)<.08f)dx=actor.x>.54f?-.10f:.10f;
        float desireX=actor.x+dx,desireY=actor.y+.027f;
        VillagePaths.Snap goal=actor.map.snap(desireX,desireY);
        if(actor.map.distance(actor.x,actor.y,goal.point.x,goal.point.y)<.05f){
            // At the island orchard the branch is beyond a bend. Projecting toward the
            // canopy alone would leave the resident standing still on her starting node.
            float score=Float.POSITIVE_INFINITY;
            for(int i=0;i<8;i++){
                float a=i*(float)Math.PI/4;
                VillagePaths.Snap q=actor.map.snap(actor.x+.15f*(float)Math.cos(a),actor.y+.15f*(float)Math.sin(a)/art.game.aspect);
                float length=actor.map.distance(actor.x,actor.y,q.point.x,q.point.y);
                if(length<.052f)continue;
                float cost=actor.map.distance(desireX,desireY,q.point.x,q.point.y)+Math.abs(.13f-length);
                if(cost<score){goal=q;score=cost;}
            }
        }
        float reach=art.width*art.game.scale(goal.point.y);
        float side=x<goal.point.x?-1:1;
        if(goal.point.x+side*reach*.34f<.02f||goal.point.x+side*reach*.34f>.98f)side=-side;
        landmarkX=goal.point.x+side*reach*.34f;
        landmarkY=goal.point.y-reach*(art.theme==VillageTheme.C?.14f:.045f)/art.game.aspect;
        breeze.follow(art,x,y,landmarkX,landmarkY,seconds);
        boolean still=reduced();actor.go(goal,"sniff",still);
        if(still)breeze.finishWithoutMotion(seconds);
        if(!still)actor.timeArrivalTo(breeze.flightSeconds()+.06f);
        follow=!still;arrival="";
        if(!actor.walking()){
            faceLandmark();breeze.arrived(seconds);
            if(still)camera.track(actor.x,actor.y,3f,heroWidth());
            speak(VillageBreeze.observation(art.theme),true);
        }else{
            arrival=VillageBreeze.observation(art.theme);
            announceForAccessibility(VillageBreeze.action(art.theme));invalidate();
        }
    }
    private void playByWater(VillageMap.Wisp w){
        clearChip();pauseRoam();quietPlace="";selected="water";arrival="";notice="";follow=false;
        landmarkX=w.x;landmarkY=w.y;placeAt=-20;markUntil=0;
        play.skip(art,w.x,w.y,seconds);
        Integer lookout=art.game.targets.get("water_edge");
        VillagePaths.Snap shore=lookout!=null?actor.map.node(lookout):actor.map.snap(w.x,w.y);
        actor.go(shore,"sit",reduced());if(!actor.walking())faceLandmark();
        if(reduced()){removeCallbacks(clearStatic);postDelayed(clearStatic,2200);}
        announceForAccessibility("물수제비가 번져요. 꼬리붓은 물가에서 바라봐요.");invalidate();
    }
    private boolean inspecting(){return !selected.isEmpty()&&available(selected);}
    /** Idle choreography, not random jitter: visit a real object, pause, then rest.
     * Never dismiss a selected place (someone might be reading its action slowly), write
     * a record, move someone’s camera, or take the visible cat on a long offscreen trip. */
    private void wander(){
        final String[][] stops=art.courtyard?COURT_BEATS:WORLD_BEATS;
        String[] beat=null;VillagePaths.Snap target=null;
        for(int k=0;k<stops.length;k++){
            String[] candidate=stops[(walkCount++)%stops.length];
            if(!"home".equals(candidate[0])&&!available(candidate[0]))continue;
            VillagePaths.Snap landing="home".equals(candidate[0])?actor.map.node(art.game.start):approach(candidate[0]);
            float sx=camera.x(landing.point.x),sy=camera.y(landing.point.y),distance=actor.map.distance(actor.x,actor.y,landing.point.x,landing.point.y);
            if(distance<.028f||distance>.70f||sx<getWidth()*.07f||sx>getWidth()*.94f||sy<getHeight()*.13f||sy>getHeight()*.99f)continue;
            beat=candidate;target=landing;break;
        }
        if(target!=null){
            selected="";quietPlace=beat[0];actor.go(target,beat[1],false);
            if("tea_table".equals(quietPlace)||"starter".equals(quietPlace)){
                RectF r=art.game.hotspots.get(quietPlace);landmarkX=r==null?art.starterX:r.centerX();landmarkY=r==null?art.starterY:r.centerY();
            }else{landmarkX=target.point.x-.025f;landmarkY=target.point.y;}
        }
        idleAfter=seconds+12;follow=false;
    }
    private static final String[][] COURT_BEATS={{"tea_table","sniff"},{"starter","sit"},{"home","rest"},{"tea_table","sniff"},{"home","idle"}};
    private static final String[][] WORLD_BEATS={{"stage2","sniff"},{"starter","sit"},{"bench","rest"},{"home","rest"},{"stage3","greet"},{"home","idle"}};
    void advance(float dt){
        if(reduced())return;
        seconds+=dt;boolean walking=actor.walking();float fromX=actor.x,fromY=actor.y;actor.advance(dt,art.game.scale(actor.y));
        if(walking)play.step(actor,fromX,fromY,art.game,seconds);
        if(actor.watchingDescent())faceLandmark();
        if(walking&&!actor.walking()){
            if("breeze".equals(selected))breeze.arrived(seconds);
            if(!arrival.isEmpty()){faceLandmark();play.event(selected,seconds);speak(arrival,false);arrival="";pauseRoam();}
            else if(!quietPlace.isEmpty()){faceLandmark();play.event(quietPlace,seconds);quietPlace="";idleAfter=seconds+10;}
            else if("water".equals(selected))faceLandmark();
        }
        if(follow)camera.track(actor.x,actor.y,dt,heroWidth());
        if(!actor.walking()&&seconds>idleAfter&&!gesture&&!inspecting())wander();
    }
    private void itemBounds(VillageArt.Item p){
        float w=p.w*camera.world.width(),h=w*p.image.getHeight()/p.image.getWidth(),cx=camera.x(p.x),bottom=camera.y(p.y);
        dest.set(cx-w*.5f,bottom-h,cx+w*.5f,bottom);
    }
    private float heroWidth(){return art.width*camera.world.width()*art.game.scale(actor.y);}
    private void item(Canvas c,VillageArt.Item p){itemBounds(p);pen.setColor(0xffffffff);c.drawBitmap(p.image,null,dest,pen);}
    private void resident(Canvas c,boolean still){
        float x=camera.x(actor.x),y=camera.y(actor.y),w=heroWidth();
        pen.setColor(art.theme==VillageTheme.C?0x4c293648:0x373f3529);
        if(!art.courtyard||!"idle".equals(actor.action))c.drawOval(x-w*.21f,y-w*.023f,x+w*.21f,y+w*.032f,pen);
        if(art.courtyard&&art.originalIdle!=null&&("idle".equals(actor.action)||actor.anticipating())){
            // The idle is the approved drawing itself. Foot registration is independent of
            // the padding in the travelling cels; geometry stays fixed in the no-motion mode.
            originalResident(c,x,y,w,still);
        }else cats.drawPose(c,x,y,w,actor.watchingDescent()?"watch":actor.anticipating()?"idle":actor.action,
            actor.elapsed,actor.stride*camera.world.width()*art.game.scale(actor.y),actor.left,still);
        if(!still&&!actor.walking()&&actor.elapsed<3.25f&&!selected.isEmpty()){
            float side=actor.left?-1:1;String fx=null;
            switch(selected){
            case "starter":fx=art.theme==VillageTheme.C?"firefly":"petal";break;
            case "stage2":case "stage5":case "flowerbed": fx="petal";break;
            case "stage4":fx="ripple";break;
            case "stage3":fx="letter";break;
            case "lantern":fx="firefly";break;
            default:break;
            }
            if(fx!=null)ink.wisp(c,fx,x+side*w*.30f,y-(fx.equals("ripple")?.02f:.43f)*w,w*.86f,actor.elapsed,0);
        }
    }
    private void originalResident(Canvas c,float x,float y,float w,boolean still){
        Bitmap b=art.originalIdle;
        // Original alpha region and foot pivot are in source-plate pixels, not screen pixels.
        // Native alpha crop (432,543)-(741,855), anchor (586.5,855); visible paws touch y=851.
        float k=camera.world.width()/780f*art.game.scale(actor.y)/art.game.scale(art.game.p[art.game.start].y);
        float ww=b.getWidth()*k,hh=b.getHeight()*k;
        int save=c.save();if(!actor.left)c.scale(-1,1,x,y);
        // A tiny held-paw breath. Keep the touching hind and front paws planted.
        float breathe=still?1:1+.0028f*(float)Math.sin(actor.elapsed*1.74f);
        c.scale(1,breathe,x,y);dest.set(x-ww*.5f,y-hh,x+ww*.5f,y);pen.setColor(0xffffffff);
        c.drawBitmap(b,null,dest,pen);c.restoreToCount(save);
    }
    /** Restore only the painted foreground contour over the occupied actor rectangle.
     * Whole-plate repainting would incorrectly cover unlocked props and the rest of the scene. */
    private void drawOcclusion(Canvas c){
        if(art.game.foreground.length==0||art.scene==null)return;
        float w=heroWidth(),px=camera.x(actor.x),py=camera.y(actor.y),nx=w/camera.world.width(),ny=w/camera.world.height();
        for(VillageMap.Foreground fg:art.game.foreground){
            if(actor.y>=fg.frontY||actor.x+nx*.54f<fg.bounds.left||actor.x-nx*.54f>fg.bounds.right||
               actor.y+ny*.1f<fg.bounds.top||actor.y-ny>fg.bounds.bottom)continue;
            int restore=c.save();c.clipRect(px-w*.54f,py-w,px+w*.54f,py+w*.1f);
            c.translate(camera.world.left,camera.world.top);c.scale(camera.world.width(),camera.world.height());
            c.clipPath(fg.outline);pen.setColor(0xffffffff);c.drawBitmap(art.scene,null,unitPlate,pen);c.restoreToCount(restore);
        }
    }
    @Override protected void onDraw(Canvas c){super.onDraw(c);drawWorld(c,seconds,reduced());}
    /** Public capture hook uses exactly the runtime scene. Test captures may step the same clock. */
    public void renderFrame(Canvas c,float t,boolean still){
        if(!still&&t>seconds&&!running){for(float left=Math.min(t-seconds,40);left>.0001f;){float d=Math.min(.1f,left);advance(d);left-=d;}}
        drawWorld(c,t,still);
    }
    private void drawWorld(Canvas c,float t,boolean still){
        int w=getWidth()>0?getWidth():c.getWidth(),h=getHeight()>0?getHeight():c.getHeight();if(w<1||h<1)return;
        camera.update(w,h);int save=c.save();c.clipRect(0,0,w,h);c.drawColor(art.theme==VillageTheme.C?0xff263e56:art.theme.paper);
        c.clipRect(camera.world);pen.setColor(0xffffffff);
        if(art.scene!=null)c.drawBitmap(art.scene,null,camera.world,pen);
        play.courtyard(c,art,camera,stage,t,still);
        play.water(c,camera,t,still,density);play.tracks(c,camera,t,still,density);
        if(!still)for(int i=0;i<art.game.ambient.length;i++){
            VillageMap.Wisp fx=art.game.ambient[i];ink.wisp(c,fx.type,camera.x(fx.x),camera.y(fx.y),camera.world.width()*.14f,t,i);
        }
        if((actor.walking()||seconds<markUntil)&&!selected.isEmpty()&&!"cat".equals(selected)&&!"water".equals(selected)&&!"breeze".equals(selected)){
            ink.destination(c,camera.x(markX),camera.y(markY),density,t,still);
        }
        String below=art.game.underFeet(actor.x,actor.y);
        if(below!=null)for(VillageArt.Item p:art.items)if(p.id.equals(below)&&p.shown(stage,decos))item(c,p);
        boolean drawn=false;
        for(VillageArt.Item p:art.items)if(p.shown(stage,decos)&&!p.id.equals(below)){
            if(!drawn&&p.y>actor.y){resident(c,still);drawOcclusion(c);drawn=true;}item(c,p);
        }
        if(!drawn){resident(c,still);drawOcclusion(c);}
        if("breeze".equals(selected))breeze.draw(c,camera,t,still,density);
        if(!selected.isEmpty()&&available(selected)&&seconds-placeAt<1.1f)
            ink.selection(c,camera.x(landmarkX),camera.y(landmarkY),density,seconds-placeAt,still);
        c.restoreToCount(save);
        if(seconds<noticeUntil&&!notice.isEmpty()){
            float x=camera.x(actor.x),y=camera.y(actor.y),width=heroWidth();
            if(art.courtyard&&art.originalIdle!=null&&("idle".equals(actor.action)||actor.anticipating())){
                float k=camera.world.width()/780f*art.game.scale(actor.y)/art.game.scale(art.game.p[art.game.start].y);
                captionAnchor.set(x+(actor.left?-67:67)*k,y-274*k);
            }else cats.paintedHead(captionAnchor,x,y,width,actor.left);
            ink.speech(c,notice,w,h,captionAnchor.x,captionAnchor.y-7*density);
        }
    }
    private boolean hitBox(String id,float u,float v){
        RectF r=art.game.hotspots.get(id);return r!=null&&r.contains(u,v);
    }
    private boolean pickProp(float sx,float sy,float u,float v,boolean front,String underFeet){
        for(int i=art.items.length-1;i>=0;i--){
            VillageArt.Item p=art.items[i];if(!p.shown(stage,decos))continue;
            boolean overCat=p.y>actor.y&&!p.id.equals(underFeet);if(overCat!=front)continue;
            if(hitBox(p.id,u,v)){visit(p.id);return true;}
            itemBounds(p);if(!dest.contains(sx,sy))continue;
            int px=Math.min(p.image.getWidth()-1,Math.max(0,(int)((sx-dest.left)*p.image.getWidth()/dest.width())));
            int py=Math.min(p.image.getHeight()-1,Math.max(0,(int)((sy-dest.top)*p.image.getHeight()/dest.height())));
            if((p.image.getPixel(px,py)>>>24)>30){visit(p.id);return true;}
        }return false;
    }
    private boolean visibleResidentPixel(float sx,float sy,float x,float y,float w){
        if(art.originalIdle==null||!"idle".equals(actor.action))
            return Math.abs(sx-x)<w*.28f&&sy>y-w*.65f&&sy<y-w*.08f;
        Bitmap b=art.originalIdle;float k=camera.world.width()/780f*art.game.scale(actor.y)/art.game.scale(art.game.p[art.game.start].y);
        float u=(sx-x)*(actor.left?1:-1)/k+b.getWidth()*.5f,v=(sy-y)/k+b.getHeight();
        return u>=0&&u<b.getWidth()&&v>=0&&v<b.getHeight()&&(b.getPixel((int)u,(int)v)>>>24)>34;
    }
    private void tap(float sx,float sy){
        camera.update(getWidth(),getHeight());if(camera.world.isEmpty()||sx<0||sy<0||sx>getWidth()||sy>getHeight())return;
        float u=camera.u(sx),v=camera.v(sy),x=camera.x(actor.x),y=camera.y(actor.y),w=heroWidth();
        String deck=art.game.underFeet(actor.x,actor.y);if(pickProp(sx,sy,u,v,true,deck))return;
        float pad=24*density;
        boolean catBox=Math.abs(sx-x)<=Math.max(w*.52f,pad)&&sy>=Math.min(y-w*.90f,y-w*.36f-pad)&&sy<=Math.max(y+w*.04f,y-w*.36f+pad);
        // A courtyard resident can stand in front of the cups or doorway. Do not let
        // the large transparent corners of her padded sprite steal an actual prop tap.
        boolean shared=art.courtyard&&(hitBox("starter",u,v)||hitBox("tea_table",u,v));
        if(catBox&&(!shared||visibleResidentPixel(sx,sy,x,y,w))){
            greetToward(sx<x);return;
        }
        if(pickProp(sx,sy,u,v,false,deck))return;
        boolean starter=art.game.hotspots.containsKey("starter")?hitBox("starter",u,v):
            Math.abs(u-art.starterX)<.19f&&Math.abs(v-art.starterY)<.13f;
        if(starter){visit("starter");return;}
        if(art.courtyard&&hitBox("tea_table",u,v)){visit("tea_table");return;}
        if(!camera.world.contains(sx,sy))return;
        VillageMap.Wisp wet=VillageFieldPlay.waterAt(art,u,v);
        VillagePaths.Snap near=actor.map.snap(u,v);
        // A bridge or dry path wins near its actual painted centerline; taps well into
        // the water become play inputs rather than an "unreachable" dead end.
        if(wet!=null&&near.distance>.037f){playByWater(wet);return;}
        if(near.distance>.038f&&VillageBreeze.habitat(art,u,v)){followBreeze(u,v);return;}
        if(near.distance<=Math.max(.095f,26*density/camera.world.width())){ground(near);return;}
        // An unreachable pond is not a navigation target. A visible cue explains that the path is walkable.
        pauseRoam();speak("발밑의 길을 톡 눌러 봐.",false);
    }
    @Override public boolean performClick(){super.performClick();greetCat();return true;}
    @Override public boolean onTouchEvent(MotionEvent e){
        if(!isEnabled())return false;
        int a=e.getActionMasked();float x=e.getX(),y=e.getY();
        switch(a){
        case MotionEvent.ACTION_DOWN:
            gesture=true;drag=false;pinched=false;downX=lastX=x;downY=lastY=y;
            if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(true);return true;
        case MotionEvent.ACTION_POINTER_DOWN:
            if(e.getPointerCount()>=2){pinched=drag=true;follow=false;span=span(e);midX=(x+e.getX(1))*.5f;midY=(y+e.getY(1))*.5f;}return true;
        case MotionEvent.ACTION_MOVE:
            if(!gesture)return false;
            if(e.getPointerCount()>=2){
                float sp=span(e),mx=(x+e.getX(1))*.5f,my=(y+e.getY(1))*.5f;
                if(span>1&&sp>1){camera.zoomAt(sp/span,midX,midY);camera.pan(mx-midX,my-midY);}
                span=sp;midX=mx;midY=my;updateMode();invalidate();
            }else if(!pinched){
                if(!drag&&Math.hypot(x-downX,y-downY)>slop){drag=true;follow=false;}
                if(drag){camera.pan(x-lastX,y-lastY);invalidate();}
                lastX=x;lastY=y;
            }return true;
        case MotionEvent.ACTION_POINTER_UP:pinched=drag=true;return true;
        case MotionEvent.ACTION_UP:
            if(gesture&&!drag&&!pinched&&Math.hypot(x-downX,y-downY)<=slop){super.performClick();tap(x,y);}
            // fall through
        case MotionEvent.ACTION_CANCEL:
            gesture=false;if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);return true;
        default:return true;}
    }
    private static float span(MotionEvent e){return (float)Math.hypot(e.getX(1)-e.getX(),e.getY(1)-e.getY());}
    @Override public AccessibilityNodeInfo createAccessibilityNodeInfo(){
        AccessibilityNodeInfo info=super.createAccessibilityNodeInfo();
        for(int i=1;i<PLACE_IDS.length;i++)if(available(PLACE_IDS[i]))
            info.addAction(new AccessibilityNodeInfo.AccessibilityAction(ACTION_BASE+i,title(PLACE_IDS[i])+" 살펴보기"));
        info.addAction(new AccessibilityNodeInfo.AccessibilityAction(ACTION_BASE+21,"물수제비 뜨기"));
        info.addAction(new AccessibilityNodeInfo.AccessibilityAction(ACTION_BASE+22,VillageBreeze.action(art.theme)));
        info.addAction(new AccessibilityNodeInfo.AccessibilityAction(ACTION_BASE+20,"마을 전체와 가까이 보기 전환"));return info;
    }
    @Override public boolean performAccessibilityAction(int action,Bundle b){
        int i=action-ACTION_BASE;if(i>=1&&i<PLACE_IDS.length&&available(PLACE_IDS[i])){visit(PLACE_IDS[i]);return true;}
        if(i==21){playByWater();return true;}
        if(i==22){followBreeze();return true;}
        if(i==20){toggleOverview();return true;}
        return super.performAccessibilityAction(action,b);
    }
}
