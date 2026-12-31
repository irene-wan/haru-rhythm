package com.harurhythm.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.accessibility.AccessibilityManager;

/**
 * A small living portrait without a decorative frame.
 * The same pose loop is independent of the answer, and stops when it cannot be seen.
 */
final class BrushTailPortraitView extends View {
    private final VillageCatRenderer resident;
    private final Rect visibleRect=new Rect();
    private final long born=SystemClock.uptimeMillis();
    private final long phase=(born%3100L);
    private boolean tickerOn;
    private ViewTreeObserver observer;
    private final ViewTreeObserver.OnScrollChangedListener scrolled=this::updateTicker;
    private final Runnable tick=new Runnable(){
        @Override public void run(){
            tickerOn=false;
            if(canAnimate()){
                invalidate();
                tickerOn=true;postDelayed(this,nextChange());
            }
        }
    };

    BrushTailPortraitView(Context c){
        super(c);resident=VillageCatRenderer.portrait(c);setFocusable(false);setClickable(false);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        setContentDescription(null);
    }
    // Only two drawn portrait cels. Schedule the next actual blink edge, not a 24 fps ticker.
    private long nextChange(){
        long p=(SystemClock.uptimeMillis()-born+phase)%4250L;
        return p<1900?1900-p:p<2100?2100-p:4250-p+1900;
    }
    private boolean reduceMotion(){
        if(!getContext().getSharedPreferences("ui",Context.MODE_PRIVATE).getBoolean("scene_motion",true)||!ValueAnimator.areAnimatorsEnabled())return true;
        AccessibilityManager manager=getContext().getSystemService(AccessibilityManager.class);
        return manager!=null&&manager.isTouchExplorationEnabled();
    }
    private boolean canAnimate(){
        return isAttachedToWindow()&&getWindowVisibility()==VISIBLE&&isShown()&&hasWindowFocus()
            &&getWidth()>0&&getHeight()>0&&getGlobalVisibleRect(visibleRect)&&!reduceMotion();
    }
    private void stopTicker(){if(tickerOn){removeCallbacks(tick);tickerOn=false;}}
    private void updateTicker(){
        if(canAnimate()){
            if(!tickerOn){tickerOn=true;postDelayed(tick,nextChange());invalidate();}
        }else{stopTicker();invalidate();}
    }
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();observer=getViewTreeObserver();observer.addOnScrollChangedListener(scrolled);updateTicker();
    }
    @Override protected void onDetachedFromWindow(){
        stopTicker();if(observer!=null&&observer.isAlive())observer.removeOnScrollChangedListener(scrolled);
        observer=null;super.onDetachedFromWindow();
    }
    @Override public void onVisibilityAggregated(boolean visible){
        super.onVisibilityAggregated(visible);if(visible)updateTicker();else stopTicker();
    }
    @Override protected void onWindowVisibilityChanged(int visibility){
        super.onWindowVisibilityChanged(visibility);if(visibility==VISIBLE)updateTicker();else stopTicker();
    }
    @Override public void onWindowFocusChanged(boolean focus){
        super.onWindowFocusChanged(focus);if(focus)updateTicker();else stopTicker();
    }
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){
        super.onSizeChanged(w,h,ow,oh);updateTicker();
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        float size=Math.min(getWidth(),getHeight());if(size<=0)return;
        float cx=getWidth()*.5f,cy=getHeight()*.5f;
        boolean still=reduceMotion();float elapsed=still?0f:((SystemClock.uptimeMillis()-born+phase)/1000f);
        resident.drawPortrait(c,cx,cy,size*.96f,elapsed,still);
    }
}
