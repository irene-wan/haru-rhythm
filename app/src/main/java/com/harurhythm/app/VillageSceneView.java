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
    private static final int ACTION_BASE=0x014d7200;
    private static final String[] PLACE_IDS={"cat","starter","stage2","stage3","stage4","stage5","stage6","stage7","flowerbed","lantern","bench","tea_table"};
    public interface InteractionListener { void onPlaceSelected(String id,String title); }
    private InteractionListener listener;
    private Runnable clearSelection,cameraChanged;private boolean publishedOverview;
    VillageArt art;
    VillageWalk actor;
    VillageCamera camera;
    private final VillageCatRenderer cats;
    private final CatVoice voice;
    private final VillageCompanion companion=new VillageCompanion();
    private final Runnable clearStillCare=()->{
        if(companion.beat==VillageCompanion.Beat.STILL){companion.clear();actor.hold("idle",actor.left,0);invalidate();}
    };
    private final Rect visible=new Rect();
    private final RectF dest=new RectF();
    private final RectF unitPlate=new RectF(0,0,1,1);
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final VillageAtmosphere ink;
    private final SharedPreferences prefs;
    private final AccessibilityManager access;
    private final float density,slop;
    private float seconds,idleAfter=8,markUntil=0,markX,markY,landmarkX,landmarkY,placeAt=-20;
    private float downX,downY,lastX,lastY,span,midX,midY;
    private boolean gesture,drag,pinched,ready,running,follow;
    private boolean touchCat,stroking,strokeConsumed;private float strokeDistance;
    private Runnable strokeCompleted;
    private String selected="",arrival="";
    private int stage=1,decos,walkCount;
    private boolean waterReply;private float waterX,waterY,waterAt;
    private final Runnable clearWater=()->{waterReply=false;invalidate();};
    private final Runnable greetPurr=()->{if(actor!=null&&"cat".equals(selected)&&"greet".equals(actor.action))sound(true);};
    private void resetWater(){removeCallbacks(clearWater);waterReply=false;}
    private void cancelCare(){removeCallbacks(clearStillCare);removeCallbacks(greetPurr);companion.clear();}
    private long last,lastHello=-10_000;
    private int frameCount;
    /** Display-aligned frame divisor. Use every vsync at 60/90Hz during an action;
     * use every second at 120Hz. Quiet scenery stays around 30Hz. Unlike delay
     * thresholds, integer divisors avoid irregular 16/33ms intervals. */
    static int frameDivisor(float hz,boolean moving){
        if(!Float.isFinite(hz)||hz<30)hz=60;
        if(moving)return hz>=100?Math.max(1,Math.round(hz/60f)):1;
        return Math.max(1,Math.round(hz/30f));
    }
    private final Runnable tick=new Runnable(){public void run(){
        if(!running)return;if(!eligible()){stop();return;}
        boolean moving=actor.walking()||companion.active()||"greet".equals(actor.action)||"stroke".equals(actor.action)||"petRelease".equals(actor.action)||waterReply;
        android.view.Display display=getDisplay();float hz=display==null?60f:display.getRefreshRate();
        if(++frameCount>=frameDivisor(hz,moving)){
            frameCount=0;long now=SystemClock.uptimeMillis(),elapsed=now-last;last=now;
            advance(Math.max(0,Math.min(96,elapsed))*.001f);invalidate();
        }
        // Align both paths with vsync. A 1-ms idle scheduling guard yields to other
        // queued UI work without the old 14-ms idle polling delay.
        if(moving)postOnAnimation(this);else postOnAnimationDelayed(this,1);
    }};
    private final SharedPreferences.OnSharedPreferenceChangeListener watcher=(s,k)->{if("scene_motion".equals(k)){resetWater();refresh();invalidate();}else if("cat_sound".equals(k)&&!CatVoice.enabled(getContext()))stopVoice();};
    private final AccessibilityManager.TouchExplorationStateChangeListener accessWatcher=enabled->{resetWater();refresh();invalidate();};
    public VillageSceneView(Context c){this(c,VillageTheme.current(c));}
    VillageSceneView(Context c,VillageTheme theme){
        super(c);prefs=c.getSharedPreferences("ui",Context.MODE_PRIVATE);access=c.getSystemService(AccessibilityManager.class);
        density=getResources().getDisplayMetrics().density;slop=ViewConfiguration.get(c).getScaledTouchSlop();
        cats=VillageCatRenderer.body(c);voice=new CatVoice(c);
        enterPlate(theme==VillageTheme.A?VillageArt.home(c):VillageArt.load(c,theme),false);ink=new VillageAtmosphere(getResources(),art.theme);
        setClickable(true);setFocusable(true);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setProgress(VillageProgress.snapshot(c));ready=true;
    }
    private void enterPlate(VillageArt next,boolean wide){
        finishStroke(false);cancelCare();art=next;camera=new VillageCamera(art.game);camera.update(getWidth(),getHeight());
        if(wide)camera.showAll();
        actor=new VillageWalk(art.game.makeGraph(),art.game.start);actor.map.stage=stage;
        actor.left=art.courtyard;
        follow=false;gesture=false;drag=false;pinched=false;selected="";arrival="";
        markUntil=0;placeAt=-20;idleAfter=seconds+10;walkCount=0;resetWater();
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
            ". 고양이를 탭해 인사하거나 몸 위를 부드럽게 문질러 보세요. 동작 메뉴에서 장소도 고를 수 있어요.");
    }
    private boolean reduced(){return !prefs.getBoolean("scene_motion",true)||!ValueAnimator.areAnimatorsEnabled()||(access!=null&&access.isTouchExplorationEnabled());}
    private boolean eligible(){return ready&&isAttachedToWindow()&&getWindowVisibility()==VISIBLE&&isShown()&&hasWindowFocus()&&!reduced()&&getGlobalVisibleRect(visible)&&!visible.isEmpty();}
    private void stop(){running=false;removeCallbacks(tick);}
    private void refresh(){if(!ready)return;
        if(reduced()&&companion.active()&&companion.beat!=VillageCompanion.Beat.STILL){
            companion.staticResult(actor);removeCallbacks(clearStillCare);postDelayed(clearStillCare,3900);
        }else if(reduced()&&actor.walking()){actor.finishWithoutMotion();if(!arrival.isEmpty()){arrival="";}}
        if(!eligible())stop();else if(!running){running=true;frameCount=0;last=SystemClock.uptimeMillis();postOnAnimation(tick);invalidate();}
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();voice.attach();prefs.registerOnSharedPreferenceChangeListener(watcher);
        if(access!=null)access.addTouchExplorationStateChangeListener(accessWatcher);post(this::refresh);}
    @Override protected void onDetachedFromWindow(){stop();voice.release();finishStroke(false);
        if(companion.active())actor.hold("idle",actor.left,0);
        cancelCare();resetWater();prefs.unregisterOnSharedPreferenceChangeListener(watcher);
        if(access!=null)access.removeTouchExplorationStateChangeListener(accessWatcher);
        super.onDetachedFromWindow();}
    @Override public void onVisibilityAggregated(boolean v){super.onVisibilityAggregated(v);if(ready){if(v)refresh();else {stop();stopVoice();}}}
    @Override protected void onWindowVisibilityChanged(int v){super.onWindowVisibilityChanged(v);if(v!=VISIBLE)stopVoice();refresh();}
    @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(!f){stopVoice();finishStroke(false);}refresh();}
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
    // No in-world speech; accessibility announcements describe actions rather than dialogue.
    private void reply(String text){announceForAccessibility(text);invalidate();}
    private void stopVoice(){removeCallbacks(greetPurr);if(voice!=null)voice.stop();}
    private void sound(boolean contented){if(isAttachedToWindow()&&isShown()&&hasWindowFocus()&&getWindowVisibility()==VISIBLE)voice.play(contented);}
    public void setStrokeCompletedListener(Runnable r){strokeCompleted=r;}
    private void pauseRoam(){idleAfter=seconds+16;}
    /** Game-only response. Entered from the care sheet, never the medication reminder. */
    public void care(String action,String food){
        if(!VillageCompanion.known(action,food))return;
        cancelCare();clearChip();resetWater();pauseRoam();selected="cat";arrival="";markUntil=0;
        boolean still=reduced();
        companion.start(actor,action,food,still,art.width*art.game.scale(actor.y),"feed".equals(action)&&CatCare.favorite(getContext(),food));follow=!still;
        if(still)camera.track(actor.x,actor.y,3,heroWidth());
        reply("feed".equals(action)?"먹이 주기":"pet".equals(action)?"쓰다듬기":"play".equals(action)?"실공 놀이":"나란히 쉬기");
        if("pet".equals(action))sound(true);
        if(still)postDelayed(clearStillCare,3900);
    }
    public void greet(){greetCat();}
    public void greetCat(){camera.track(actor.x,actor.y,3f,heroWidth());greetToward(actor.left);}
    private void greetToward(boolean left){
        // First touch is a hello. A second deliberate touch during that greeting
        // gets a lean and slow blink. Rapid touches never restart the same clip.
        long now=SystemClock.uptimeMillis(),since=now-lastHello;
        if("cat".equals(selected)&&since>=0&&since<2800){
            if("nuzzle".equals(actor.action))return;
            if("greet".equals(actor.action)){
                if(since<170&&actor.elapsed<.17f)return;
                lastHello=now;care("pet","");return;
            }
        }
        lastHello=now;
        cancelCare();clearChip();pauseRoam();selected="cat";arrival="";markUntil=0;actor.greet(left);
        reply("고양이가 바라보고 골골거려요.");sound(false);postDelayed(greetPurr,700);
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
        cancelCare();String title=title(id);VillagePaths.Snap goal=approach(id);
        pauseRoam();selected=id;markX=goal.point.x;markY=goal.point.y;markUntil=seconds+4;
        landmarkX=art.starterX;landmarkY=art.starterY;placeAt=seconds;
        RectF hit=art.game.hotspots.get(id);
        if(art.courtyard&&hit!=null){landmarkX=hit.centerX();landmarkY=hit.centerY();}
        for(VillageArt.Item p:art.items)if(p.id.equals(id)){landmarkX=p.x;landmarkY=p.y-p.w*.15f;break;}
        boolean still=reduced();actor.go(goal,pose(id),still);
        if(!actor.walking())faceLandmark();follow=!still;arrival=actor.walking()?title:"";
        if(still)camera.track(actor.x,actor.y,2f,heroWidth());
        reply(title+" 살펴보기");
        if(listener!=null)listener.onPlaceSelected(id,title);
    }
    private void faceLandmark(){if(Math.abs(landmarkX-actor.x)>.01f)actor.left=landmarkX<actor.x;}
    private void ground(VillagePaths.Snap goal){
        cancelCare();clearChip();pauseRoam();selected="ground";markX=goal.point.x;markY=goal.point.y;markUntil=seconds+3;
        boolean still=reduced();actor.go(goal,"idle",still);follow=!still;arrival="";
        invalidate();
    }
    /** Bounded drift only on connected painted ground, and not while someone is inspecting a place. */
    private void wander(){
        VillagePaths.Snap s=actor.map.snap(actor.x,actor.y);
        int node=(walkCount++%2==0)?s.a:s.b;
        int[] choices=new int[actor.map.p.length];int n=0;
        for(int i=0;i<choices.length;i++)if(actor.map.edge[node][i]&&actor.map.minStage[i]<=stage)choices[n++]=i;
        if(n>0){
            VillagePaths.Point b=actor.map.p[choices[(walkCount/2)%n]],a=actor.map.p[node];
            float f=VillageMap.clip(.14f/Math.max(.01f,actor.map.distance(a,b)),.16f,.85f);
            VillagePaths.Snap target=actor.map.snap(a.x+(b.x-a.x)*f,a.y+(b.y-a.y)*f);
            String after=walkCount%5==0?"rest":walkCount%3==0?"sit":"sniff";
            actor.go(target,after,false);
        }
        idleAfter=seconds+10+(walkCount*7%9);if(!selected.isEmpty())clearChip();selected="";follow=false;
    }
    void advance(float dt){
        seconds+=dt;boolean walking=actor.walking();actor.advance(dt,art.game.scale(actor.y));
        if(companion.active()&&companion.step(actor,dt)){if(companion.beat==VillageCompanion.Beat.SAVOUR)sound(true);}
        if(walking&&!actor.walking()&&!arrival.isEmpty()){faceLandmark();arrival="";pauseRoam();}
        if(follow)camera.track(actor.x,actor.y,dt,heroWidth());
        if(!companion.active()&&!actor.walking()&&seconds>idleAfter&&!gesture){wander();}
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
        if(art.courtyard&&art.originalIdle!=null&&"idle".equals(actor.action)){
            // The idle is the approved drawing itself. Foot registration is independent of
            // the padding in the travelling cels; geometry stays fixed in the no-motion mode.
            originalResident(c,x,y,w,still);
        }else cats.drawPose(c,x,y,w,actor.action,actor.poseTime(),actor.stride*camera.world.width()*art.game.scale(actor.y),actor.left,still);
        if(companion.active())companion.drawProp(c,camera,camera.world.width(),still);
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
        if(!still)for(int i=0;i<art.game.ambient.length;i++){
            VillageMap.Wisp fx=art.game.ambient[i];ink.wisp(c,fx.type,camera.x(fx.x),camera.y(fx.y),camera.world.width()*.14f,t,i);
        }
        if(waterReply&&art.theme==VillageTheme.C)ink.touchedWater(c,camera.x(waterX),camera.y(waterY),Math.max(0,seconds-waterAt),still);
        if((actor.walking()||seconds<markUntil)&&!selected.isEmpty()&&!"cat".equals(selected)){
            ink.destination(c,camera.x(markX),camera.y(markY),density,t,still);
        }
        String below=art.game.underFeet(actor.x,actor.y);
        if(below!=null)for(VillageArt.Item p:art.items)if(p.id.equals(below)&&p.shown(stage,decos))item(c,p);
        boolean drawn=false;
        for(VillageArt.Item p:art.items)if(p.shown(stage,decos)&&!p.id.equals(below)){
            if(!drawn&&p.y>actor.y){resident(c,still);drawOcclusion(c);drawn=true;}item(c,p);
        }
        if(!drawn){resident(c,still);drawOcclusion(c);}
        if(!selected.isEmpty()&&available(selected)&&seconds-placeAt<1.1f)
            ink.selection(c,camera.x(landmarkX),camera.y(landmarkY),density,seconds-placeAt,still);
        c.restoreToCount(save);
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
    /** The authored ripple anchors mark actual painted canal water. Reply locally
     * without moving the cat, visiting a facility, or changing any journal state. */
    private boolean waterTap(float u,float v){
        if(art.theme!=VillageTheme.C)return false;
        for(VillageMap.Wisp w:art.game.ambient){
            if(!"ripple".equals(w.type))continue;
            float x=(u-w.x)/.055f,y=(v-w.y)/.040f;
            if(x*x+y*y>1f)continue;
            resetWater();waterReply=true;waterX=u;waterY=v;waterAt=seconds;pauseRoam();
            postDelayed(clearWater,950);invalidate();announceForAccessibility("물결이 퍼져요.");return true;
        }
        return false;
    }
    private void tap(float sx,float sy){
        camera.update(getWidth(),getHeight());if(camera.world.isEmpty()||sx<0||sy<0||sx>getWidth()||sy>getHeight())return;
        float u=camera.u(sx),v=camera.v(sy),x=camera.x(actor.x),y=camera.y(actor.y),w=heroWidth();
        String deck=art.game.underFeet(actor.x,actor.y);if(pickProp(sx,sy,u,v,true,deck))return;
        if(!bodyContact(sx,sy)&&companion.tapToy(actor,u,v,Math.min(w*.15f,18*density)/camera.world.width())){invalidate();return;}
        float pad=24*density;
        boolean catBox=Math.abs(sx-x)<=Math.max(w*.52f,pad)&&sy>=Math.min(y-w*.90f,y-w*.36f-pad)&&sy<=Math.max(y+w*.04f,y-w*.36f+pad);
        // A courtyard resident can stand in front of the cups or doorway. Do not let
        // the large transparent corners of her padded sprite steal an actual prop tap.
        boolean shared=art.courtyard&&(hitBox("starter",u,v)||hitBox("tea_table",u,v));
        if(catBox&&(!shared||visibleResidentPixel(sx,sy,x,y,w))){
            greetToward(actor.left);return;
        }
        if(pickProp(sx,sy,u,v,false,deck))return;
        boolean starter=art.game.hotspots.containsKey("starter")?hitBox("starter",u,v):
            Math.abs(u-art.starterX)<.19f&&Math.abs(v-art.starterY)<.13f;
        if(starter){visit("starter");return;}
        if(art.courtyard&&hitBox("tea_table",u,v)){visit("tea_table");return;}
        if(!camera.world.contains(sx,sy))return;
        if(waterTap(u,v))return;
        VillagePaths.Snap near=actor.map.snap(u,v);
        if(near.distance<=Math.max(.095f,26*density/camera.world.width())){ground(near);return;}
        // An unreachable pond is not a navigation target. A visible cue explains that the path is walkable.
        pauseRoam();invalidate();
    }
    private boolean bodyContact(float x,float y){
        float cx=camera.x(actor.x),floor=camera.y(actor.y),w=heroWidth();
        if(w<=0)return false;
        // A close, body-sized touch region for strokes, separate from the generous tap target.
        return Math.abs(x-cx)<w*.40f&&y>floor-w*.77f&&y<floor-w*.10f;
    }
    private void beginStroke(){
        cancelCare();clearChip();resetWater();pauseRoam();
        selected="cat";arrival="";markUntil=0;follow=false;
        stroking=true;strokeConsumed=true;actor.hold("stroke",actor.left,60f);sound(true);invalidate();
    }
    private void finishStroke(boolean save){
        if(stroking){
            actor.hold(reduced()?"idle":"petRelease",actor.left,.58f);pauseRoam();
            if(save&&strokeCompleted!=null)strokeCompleted.run();
            invalidate();
        }
        touchCat=stroking=false;strokeDistance=0;
    }
    @Override public boolean performClick(){super.performClick();greetCat();return true;}
    @Override public boolean onTouchEvent(MotionEvent e){
        if(!isEnabled())return false;
        int a=e.getActionMasked();float x=e.getX(),y=e.getY();
        switch(a){
        case MotionEvent.ACTION_DOWN:
            gesture=true;drag=false;pinched=false;downX=lastX=x;downY=lastY=y;
            touchCat=bodyContact(x,y);stroking=false;strokeConsumed=false;strokeDistance=0;
            if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(true);return true;
        case MotionEvent.ACTION_POINTER_DOWN:
            if(e.getPointerCount()>=2){finishStroke(false);pinched=drag=true;follow=false;span=span(e);midX=(x+e.getX(1))*.5f;midY=(y+e.getY(1))*.5f;}return true;
        case MotionEvent.ACTION_MOVE:
            if(!gesture)return false;
            if(e.getPointerCount()>=2){
                float sp=span(e),mx=(x+e.getX(1))*.5f,my=(y+e.getY(1))*.5f;
                if(span>1&&sp>1){camera.zoomAt(sp/span,midX,midY);camera.pan(mx-midX,my-midY);}
                span=sp;midX=mx;midY=my;updateMode();invalidate();
            }else if(!pinched){
                if(strokeConsumed&&!stroking)return true;
                if(touchCat){
                    float delta=(float)Math.hypot(x-lastX,y-lastY);
                    if(bodyContact(x,y))strokeDistance+=Math.min(delta,24*density);
                    if(!stroking&&strokeDistance>Math.max(slop*1.2f,9*density))beginStroke();
                    if(stroking){
                        if(!bodyContact(x,y)){finishStroke(true);drag=true;touchCat=false;}
                        lastX=x;lastY=y;invalidate();return true;}
                    if(!bodyContact(x,y)&&Math.hypot(x-downX,y-downY)>slop)touchCat=false;
                    else {lastX=x;lastY=y;return true;}
                }
                if(!drag&&Math.hypot(x-downX,y-downY)>slop){drag=true;follow=false;}
                if(drag){camera.pan(x-lastX,y-lastY);invalidate();}
                lastX=x;lastY=y;
            }return true;
        case MotionEvent.ACTION_POINTER_UP:pinched=drag=true;return true;
        case MotionEvent.ACTION_UP:
            if(stroking){finishStroke(true);}
            else if(gesture&&!strokeConsumed&&!drag&&!pinched&&Math.hypot(x-downX,y-downY)<=slop){super.performClick();tap(x,y);}
            // fall through
        case MotionEvent.ACTION_CANCEL:
            finishStroke(false);gesture=false;if(getParent()!=null)getParent().requestDisallowInterceptTouchEvent(false);return true;
        default:return true;}
    }
    private static float span(MotionEvent e){return (float)Math.hypot(e.getX(1)-e.getX(),e.getY(1)-e.getY());}
    @Override public AccessibilityNodeInfo createAccessibilityNodeInfo(){
        AccessibilityNodeInfo info=super.createAccessibilityNodeInfo();
        for(int i=1;i<PLACE_IDS.length;i++)if(available(PLACE_IDS[i]))
            info.addAction(new AccessibilityNodeInfo.AccessibilityAction(ACTION_BASE+i,title(PLACE_IDS[i])+" 살펴보기"));
        info.addAction(new AccessibilityNodeInfo.AccessibilityAction(ACTION_BASE+20,"마을 전체와 가까이 보기 전환"));return info;
    }
    @Override public boolean performAccessibilityAction(int action,Bundle b){
        int i=action-ACTION_BASE;if(i>=1&&i<PLACE_IDS.length&&available(PLACE_IDS[i])){visit(PLACE_IDS[i]);return true;}
        if(i==20){toggleOverview();return true;}
        return super.performAccessibilityAction(action,b);
    }
}
