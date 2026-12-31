package com.harurhythm.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import android.view.accessibility.AccessibilityNodeInfo;

/** A small living stage: one camera, independent unlocked props, and a cel-animated resident.
 * Placement is authored per world. No scores, medication choices, notes or schedule data enter here. */
public final class VillageSceneView extends View {
    static final String[] PLACES={"꼬리붓","찻집 터","들꽃밭","우편 오두막","나무다리","유리 온실","연못 독서터","마을 장터"};
    private static final int ACTION_BASE=0x014d7200,FRAME_MS=42;
    private static final float HELLO_SECONDS=1.1f;
    private final VillageArt art;
    private final VillageCatRenderer cats;
    private final BrushTailActor.Pose hero=new BrushTailActor.Pose();
    private final Rect visible=new Rect();
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF dest=new RectF(),scene=new RectF();
    private final SharedPreferences prefs;
    private final AccessibilityManager access;
    private float seconds,helloAt=-5,heroTimeAtHello;
    private int stage=1,decos,selected=-1;
    private boolean ready,running,fromTouch;
    private float tx,ty;
    private long last;
    private final Runnable tick=new Runnable(){public void run(){
        if(!running)return;if(!eligible()){stop();return;}
        long now=SystemClock.uptimeMillis();seconds+=Math.max(0,Math.min(100,now-last))*.001f;
        last=now;invalidate();postDelayed(this,FRAME_MS);
    }};
    private final Runnable dismissLabel=()->{selected=-1;invalidate();};
    private final SharedPreferences.OnSharedPreferenceChangeListener watcher=(s,k)->{if("scene_motion".equals(k)){refresh();invalidate();}};
    public VillageSceneView(Context c){this(c,VillageTheme.current(c));}
    VillageSceneView(Context c,VillageTheme theme){
        super(c);prefs=c.getSharedPreferences("ui",Context.MODE_PRIVATE);access=c.getSystemService(AccessibilityManager.class);
        art=VillageArt.load(c,theme);cats=VillageCatRenderer.body(c);
        setClickable(true);setFocusable(true);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setProgress(VillageProgress.snapshot(c));ready=true;
    }
    private String place(int index){
        return index==0?PLACES[0]:art.placeName(index);
    }
    public void setProgress(VillageProgress.Snapshot s){
        if(s==null)return;stage=Math.min(7,Math.max(1,s.stage));
        decos=(s.hasDecoration("flowerbed")?1:0)|(s.hasDecoration("lantern")?2:0)|(s.hasDecoration("bench")?4:0);
        setContentDescription(art.theme.name+", "+stage+"단계. "+place(stage)+
            ((decos&1)!=0?", 꽃 화단":"")+((decos&2)!=0?", 등불":"")+((decos&4)!=0?", 벤치":"")+". 고양이에게 인사하기");
        invalidate();
    }
    private float heroTime(float t){return helloAt<0||t<helloAt?t:heroTimeAtHello+Math.max(0,t-helloAt-HELLO_SECONDS);}
    public void greet(){if(!reduced()&&(helloAt<0||seconds-helloAt>=HELLO_SECONDS)){
        heroTimeAtHello=heroTime(seconds);helloAt=seconds;}invalidate();}
    private boolean reduced(){return !prefs.getBoolean("scene_motion",true)||!ValueAnimator.areAnimatorsEnabled()||(access!=null&&access.isTouchExplorationEnabled());}
    private boolean eligible(){return ready&&isAttachedToWindow()&&getWindowVisibility()==VISIBLE&&isShown()&&hasWindowFocus()&&!reduced()&&getGlobalVisibleRect(visible)&&!visible.isEmpty();}
    private void stop(){running=false;removeCallbacks(tick);}
    private void refresh(){if(!ready)return;if(!eligible())stop();else if(!running){running=true;last=SystemClock.uptimeMillis();postDelayed(tick,FRAME_MS);invalidate();}}
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();prefs.registerOnSharedPreferenceChangeListener(watcher);post(this::refresh);}
    @Override protected void onDetachedFromWindow(){stop();removeCallbacks(dismissLabel);prefs.unregisterOnSharedPreferenceChangeListener(watcher);super.onDetachedFromWindow();}
    @Override public void onVisibilityAggregated(boolean v){super.onVisibilityAggregated(v);if(ready){if(v)refresh();else stop();}}
    @Override protected void onWindowVisibilityChanged(int v){super.onWindowVisibilityChanged(v);refresh();}
    @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);refresh();}
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){super.onSizeChanged(w,h,ow,oh);if(ready)post(this::refresh);}
    private void camera(float w,float h){
        float ratio=art.scene!=null?art.scene.getWidth()/(float)art.scene.getHeight():.64f;
        // Crop at most 6% of a side; on tablets/landscape keep the complete play field instead of zooming.
        float width=Math.min(Math.max(w,h*ratio),Math.min(w*1.12f,h*ratio*1.12f));
        float height=width/ratio;float top=(h-height)*.5f;
        if(top>0&&art.theme!=VillageTheme.C)top=0; // Do not put a blank band between the header and the art.
        scene.set((w-width)*.5f,top,(w+width)*.5f,top+height);
    }
    private float x(float u){return scene.left+u*scene.width();}
    private float y(float v){return scene.top+v*scene.height();}
    private void position(float t,boolean still){
        float at=heroTime(t);
        BrushTailActor.sample(hero,0,at,still);
        float step=Math.max(0,Math.min(1,(hero.x-157f)/49f));float w=art.width*scene.width();
        float range=(art.right-art.left)*scene.width();
        if(hero.cel>=BrushTailActor.WALK_FIRST&&hero.cel<BrushTailActor.WALK_FIRST+BrushTailActor.WALK_COUNT){
            float distance=(hero.facesLeft?1f-step:step)*range;
            int phase=(int)Math.floor(distance/Math.max(1f,w*.07f));hero.cel=1+(phase%8);
        }
        hero.x=x(art.left+step*(art.right-art.left));hero.y=y(art.y);
        hero.width=w;if(!still&&helloAt>=0&&t>=helloAt&&t-helloAt<HELLO_SECONDS)hero.cel=BrushTailActor.STAND;
    }
    private void itemBounds(VillageArt.Item p){
        float w=p.w*scene.width(),h=w*p.image.getHeight()/p.image.getWidth(),cx=x(p.x),bottom=y(p.y);
        dest.set(cx-w*.5f,bottom-h,cx+w*.5f,bottom);
    }
    private void item(Canvas c,VillageArt.Item p){itemBounds(p);pen.setColor(0xffffffff);c.drawBitmap(p.image,null,dest,pen);}
    private void resident(Canvas c){
        float x=hero.x,y=hero.y,w=hero.width;
        pen.setColor(art.theme==VillageTheme.C?0x47343c58:0x373f3529);
        c.drawOval(x-w*.21f,y-w*.023f,x+w*.21f,y+w*.032f,pen);cats.draw(c,x,y,w,hero.cel,hero.facesLeft);
    }
    @Override protected void onDraw(Canvas c){super.onDraw(c);renderFrame(c,seconds,reduced());}
    public void renderFrame(Canvas c,float t,boolean still){
        int w=getWidth()>0?getWidth():c.getWidth(),h=getHeight()>0?getHeight():c.getHeight();if(w<1||h<1)return;
        camera(w,h);int save=c.save();c.clipRect(0,0,w,h);c.drawColor(art.theme==VillageTheme.C?0xff273e55:art.theme.paper);
        c.clipRect(scene);pen.setColor(0xffffffff);if(art.scene!=null)c.drawBitmap(art.scene,null,scene,pen);
        position(still?0:t,still);boolean drawn=false;
        for(VillageArt.Item p:art.items)if(p.shown(stage,decos)){
            if(!drawn&&y(p.y)>hero.y){resident(c);drawn=true;}item(c,p);
        }
        if(!drawn)resident(c);
        c.restoreToCount(save);
        if(selected>=0){
            float cx=hero.x,base=hero.y-hero.width*.88f;
            if(selected==1){cx=x(art.starterX);base=y(art.starterY);}
            for(VillageArt.Item p:art.items)if(selected>=2&&p.level==selected){itemBounds(p);cx=dest.centerX();base=dest.top;}
            float dp=getResources().getDisplayMetrics().density;
            pen.setTypeface(Typeface.create("sans-serif-medium",0));pen.setTextSize(13*getResources().getDisplayMetrics().scaledDensity);
            String label=place(selected);float sw=Math.min(w-8*dp,pen.measureText(label)+22*dp);
            cx=Math.max(sw*.5f+4*dp,Math.min(w-sw*.5f-4*dp,cx));base=Math.max(33*dp,Math.min(h,base));
            pen.setColor(art.theme.paper);c.drawRoundRect(cx-sw*.5f,base-29*dp,cx+sw*.5f,base,12*dp,12*dp,pen);
            pen.setColor(art.theme.ink);pen.setTextAlign(Paint.Align.CENTER);c.drawText(label,cx,base-9*dp,pen);pen.setTextAlign(Paint.Align.LEFT);
        }
    }
    private void inspect(int i){selected=i;if(i==0)greet();announceForAccessibility(place(i));
        removeCallbacks(dismissLabel);postDelayed(dismissLabel,2500);invalidate();}
    @Override public AccessibilityNodeInfo createAccessibilityNodeInfo(){
        AccessibilityNodeInfo info=super.createAccessibilityNodeInfo();
        for(int i=1;i<=stage;i++)info.addAction(new AccessibilityNodeInfo.AccessibilityAction(ACTION_BASE+i,place(i)+" 살펴보기"));return info;
    }
    @Override public boolean performAccessibilityAction(int action,Bundle b){
        int i=action-ACTION_BASE;if(i>=1&&i<=stage){inspect(i);return true;}return super.performAccessibilityAction(action,b);
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(e.getActionMasked()==MotionEvent.ACTION_UP){fromTouch=true;tx=e.getX();ty=e.getY();}
        else if(e.getActionMasked()==MotionEvent.ACTION_CANCEL)fromTouch=false;return super.onTouchEvent(e);
    }
    @Override public boolean performClick(){
        int hit=0;if(fromTouch){fromTouch=false;camera(getWidth(),getHeight());position(seconds,reduced());
            if(Math.abs(tx-hero.x)>hero.width*.52f||ty<hero.y-hero.width||ty>hero.y+hero.width*.12f){
                hit=-1;for(VillageArt.Item p:art.items)if(p.level>0&&p.shown(stage,decos)){itemBounds(p);if(dest.contains(tx,ty))hit=p.level;}
                if(hit<0&&Math.abs(tx-x(art.starterX))<scene.width()*.19f&&Math.abs(ty-y(art.starterY))<scene.height()*.12f)hit=1;
                if(hit<0)return false;}}
        super.performClick();inspect(hit);return true;
    }
}
