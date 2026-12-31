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
 * Live character, rendered as an actual small 2D ink-and-paper postage stamp.
 * The same pose loop is independent of the answer, and stops when it cannot be seen.
 */
final class BrushTailPortraitView extends View {
    private final Paint framePaint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final VillageCatRenderer resident;
    private final Rect visibleRect=new Rect();
    private final RectF frameRect=new RectF();
    private final Path stamp=new Path();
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
    private float density(){return getResources().getDisplayMetrics().density;}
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
        float cx=getWidth()*.5f,cy=getHeight()*.5f,half=size*.48f,unit=density();
        float l=cx-half,t=cy-half,r=cx+half,b=cy+half;
        // Tiny perforations along the stamp perimeter, not a bitmap sticker.
        float tooth=Math.min(size*.044f,3.1f*unit);
        stamp.reset();stamp.moveTo(l+tooth,t);
        int cols=9;
        for(int i=1;i<=cols;i++){float x=l+tooth+(r-l-2*tooth)*i/cols;
            stamp.lineTo(x-tooth*.66f,t);
            stamp.quadTo(x-tooth*.22f,t+tooth,x,t);
        }
        stamp.lineTo(r,t+tooth);
        for(int i=1;i<=cols;i++){float y=t+tooth+(b-t-2*tooth)*i/cols;
            stamp.lineTo(r,y-tooth*.66f);stamp.quadTo(r-tooth,y-tooth*.22f,r,y);
        }
        stamp.lineTo(r-tooth,b);
        for(int i=1;i<=cols;i++){float x=r-tooth-(r-l-2*tooth)*i/cols;
            stamp.lineTo(x+tooth*.66f,b);stamp.quadTo(x+tooth*.22f,b-tooth,x,b);
        }
        stamp.lineTo(l,b-tooth);
        for(int i=1;i<=cols;i++){float y=b-tooth-(b-t-2*tooth)*i/cols;
            stamp.lineTo(l,y+tooth*.66f);stamp.quadTo(l+tooth,y+tooth*.22f,l,y);
        }
        stamp.close();
        framePaint.setStyle(Paint.Style.FILL);framePaint.setColor(0xfffffcf3);c.drawPath(stamp,framePaint);
        framePaint.setStyle(Paint.Style.STROKE);framePaint.setStrokeWidth(.8f*unit);framePaint.setStrokeJoin(Paint.Join.ROUND);
        framePaint.setColor(0xffb7b099);c.drawPath(stamp,framePaint);
        float pad=size*.10f;
        frameRect.set(l+pad,t+pad,r-pad,b-pad);
        framePaint.setColor(0xffddd7be);c.drawRoundRect(frameRect,tooth,tooth,framePaint);
        // The same B portrait is used on the sheet and in Android notifications.
        boolean still=reduceMotion();float elapsed=still?0f:((SystemClock.uptimeMillis()-born+phase)/1000f);
        resident.drawPortrait(c,cx,cy,size*.78f,elapsed,still);
    }
}
