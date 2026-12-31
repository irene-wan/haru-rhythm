package com.harurhythm.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.accessibility.AccessibilityManager;
import java.time.LocalTime;

/**
 * A tiny original 2D field-notebook clearing, drawn entirely from native paths.
 * Scenery is recorded as scalable vector drawing commands; the paper, steam, grass, and
 * articulated Persian are separate actors. There are no staged bitmap frames or network assets.
 */
final class HomeForestView extends View {
    private static final int W=400,H=278,FRAME_MS=42;
    private static final float CAT_X=239f,GROUND=207f,CAT_SIZE=.86f;
    private static final int INK=0xff554e40,WOOD_LINE=0xff716044;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path q=new Path();
    private final Rect visible=new Rect();
    private final AccessibilityManager accessibility;
    private Picture scenery, near;
    private boolean dusk,ready,live;
    private long previousMillis;
    private float seconds,helloStart=-5f;
    private final ViewTreeObserver.OnScrollChangedListener scrollWatcher=this::refresh;
    private final Runnable refreshWhenLaidOut=this::refresh;
    private final Runnable tick=new Runnable(){
        @Override public void run(){
            if(!live)return;
            if(!eligible()){stopLoop();invalidate();return;}
            long now=SystemClock.uptimeMillis();
            // Never jump ahead after another app or an off-screen interval.
            seconds+=Math.max(0L,Math.min(now-previousMillis,100L))*.001f;previousMillis=now;
            invalidate();postDelayed(this,FRAME_MS);
        }
    };
    HomeForestView(Context c){
        super(c);accessibility=c.getSystemService(AccessibilityManager.class);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        rebuildIfNeeded(true);ready=true;
    }
    private boolean reducing(){
        return !getContext().getSharedPreferences("ui",Context.MODE_PRIVATE).getBoolean("scene_motion",true)
                ||!ValueAnimator.areAnimatorsEnabled()
                ||(accessibility!=null&&accessibility.isTouchExplorationEnabled());
    }
    private boolean eligible(){
        return ready&&isAttachedToWindow()&&getWindowVisibility()==VISIBLE&&isShown()&&hasWindowFocus()
                &&!reducing()&&getGlobalVisibleRect(visible)&&visible.width()>0&&visible.height()>0;
    }
    private void stopLoop(){live=false;removeCallbacks(tick);}
    private void refresh(){
        if(!ready)return;
        boolean should=eligible();
        if(should&&!live){rebuildIfNeeded(false);live=true;previousMillis=SystemClock.uptimeMillis();postDelayed(tick,FRAME_MS);invalidate();}
        else if(!should&&live)stopLoop();
    }
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();getViewTreeObserver().addOnScrollChangedListener(scrollWatcher);
        post(refreshWhenLaidOut);
    }
    @Override protected void onDetachedFromWindow(){
        stopLoop();removeCallbacks(refreshWhenLaidOut);
        ViewTreeObserver o=getViewTreeObserver();if(o.isAlive())o.removeOnScrollChangedListener(scrollWatcher);
        super.onDetachedFromWindow();
    }
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(ready){if(focus)rebuildIfNeeded(false);refresh();}}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(ready)refresh();}
    @Override public void onVisibilityAggregated(boolean visible){super.onVisibilityAggregated(visible);if(ready){if(!visible)stopLoop();else refresh();}}
    @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){super.onSizeChanged(w,h,oldw,oldh);if(ready)post(refreshWhenLaidOut);}
    @Override protected void onMeasure(int w,int h){
        int width=MeasureSpec.getSize(w);float d=getResources().getDisplayMetrics().density;
        boolean wide=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        int height=wide?(int)(170*d):(int)Math.max(240*d,Math.min(295*d,width*.70f));
        setMeasuredDimension(resolveSize(width,w),resolveSize(height,h));
    }
    void greet(){
        if(reducing())return;
        helloStart=seconds;refresh();invalidate();
    }
    private void rebuildIfNeeded(boolean force){
        int hour=LocalTime.now().getHour();boolean dark=hour<6||hour>=18;
        if(!force&&dark==dusk&&scenery!=null)return;
        dusk=dark;scenery=new Picture();Canvas low=scenery.beginRecording(W,H);paintScenery(low);scenery.endRecording();
        near=new Picture();Canvas top=near.beginRecording(W,H);paintNear(top);near.endRecording();invalidate();
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);boolean quiet=reducing();
        float wave=quiet?0:(seconds-helloStart)/.80f;
        renderFrame(c,quiet?0:seconds,(wave>0&&wave<1)?wave:0,quiet);
    }
    /** The same frame entry point used by live animation and the synthetic motion QA snapshots. */
    void renderFrame(Canvas c,float t,float hello,boolean reduced){
        if(getWidth()<=0||getHeight()<=0)return;
        c.save();
        // Keep the animal's silhouette intact on landscape, split-screen and large tablets.
        float scale=Math.min(getWidth()/(float)W,getHeight()/(float)H);
        float dx=(getWidth()-W*scale)/2f,dy=(getHeight()-H*scale)/2f;
        c.translate(dx,dy);c.scale(scale,scale);
        c.drawColor(color(0xffdbe7ce,0xff9daeb6));
        float extend=dx/scale,extraY=dy/scale;
        if(extend>0||extraY>0){
            fill(color(0xffa3bc96,0xff849b90));c.drawRect(-extend,67,W+extend,H+extraY,p);
            fill(color(0xffc2cba1,0xff9fae94));c.drawRect(-extend,105,W+extend,H+extraY,p);
            for(int j=1;j*32<extend+20;j++){
                float xx=j*32;pine(c,-xx,96-(j%3)*3,15+(j%4)*3,color(0xff91ac87,0xff81998d),0);
                pine(c,W+xx,96-(j%4)*2,15+(j%4)*3,color(0xff91ac87,0xff81998d),0);
                grassMark(c,-xx,117+(j*37)%126,1,color(0xff9bab81,0xff849982));
                grassMark(c,W+xx,121+(j*53)%126,1,color(0xff9bab81,0xff849982));
            }
        }
        sky(c,reduced?0:t);
        c.drawPicture(scenery);
        float time=reduced?0:t;
        float work=time%18.8f;boolean writing=work<13f||reduced;
        float tip=(!reduced&&work>12.1f&&work<13.65f)?(float)Math.sin((work-12.1f)/1.55f*Math.PI):0;
        // The book is just under the nib; its turned corner rises and settles at the end of a page.
        book(c,tip);
        smoke(c,time,reduced);
        oval(c,color(0xff929a75,0xff77877b),202,201,294,216);
        GureumCatRenderer.draw(c,p,CAT_X,GROUND,CAT_SIZE,time,hello,reduced,writing);
        // Dried grasses at the field's edge bend at their stems, never the whole landscape.
        windTuft(c,30,201,1.12f,time,.23f);windTuft(c,329,172,.75f,time,1.7f);
        windTuft(c,69,247,.92f,time,2.8f);windTuft(c,359,252,1.07f,time,4.7f);
        if(!reduced)driftingLeaf(c,t);
        c.drawPicture(near);c.restore();
    }
    private int color(int day,int night){return dusk?night:day;}
    private void fill(int color){p.setStyle(Paint.Style.FILL);p.setColor(color);p.setShader(null);p.setColorFilter(null);p.setPathEffect(null);}
    private void ink(int color,float width){fill(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);}
    private void oval(Canvas c,int color,float l,float t,float r,float b){fill(color);c.drawOval(l,t,r,b,p);}
    private void line(Canvas c,int col,float w,float...v){ink(col,w);q.rewind();q.moveTo(v[0],v[1]);for(int i=2;i<v.length;i+=2)q.lineTo(v[i],v[i+1]);c.drawPath(q,p);}
    private void bez(Canvas c,int color,float w,float x,float y,float...v){
        q.rewind();q.moveTo(x,y);for(int i=0;i+5<v.length;i+=6)q.cubicTo(v[i],v[i+1],v[i+2],v[i+3],v[i+4],v[i+5]);ink(color,w);c.drawPath(q,p);
    }
    private void blob(Canvas c,int shade,int edge,float width,float x,float y,float...v){
        q.rewind();q.moveTo(x,y);for(int i=0;i+5<v.length;i+=6)q.cubicTo(v[i],v[i+1],v[i+2],v[i+3],v[i+4],v[i+5]);q.close();
        fill(shade);c.drawPath(q,p);if(width>0){ink(edge,width);c.drawPath(q,p);}
    }
    private void poly(Canvas c,int shade,int edge,float width,float...v){
        q.rewind();q.moveTo(v[0],v[1]);for(int i=2;i<v.length;i+=2)q.lineTo(v[i],v[i+1]);q.close();
        fill(shade);c.drawPath(q,p);if(width>0){ink(edge,width);c.drawPath(q,p);}
    }
    private void twig(Canvas c,int col,float w,float x,float y,float dx,float dy){line(c,col,w,x,y,x+dx*.4f,y+dy*.6f,x+dx,y+dy);}
    private void sky(Canvas c,float t){
        int cloud=color(0xffeef0da,0xffb7c3bf);float shift=(float)Math.sin(t*.075f)*6f;
        oval(c,color(0xffffebaf,0xfff1e7be),292,10,314,32);
        if(dusk){oval(c,0xff9daeb6,285,5,307,27);for(int i=0;i<5;i++)oval(c,0xffe0ddbd,144+i*29,10+(i%3)*8,145.2f+i*29,11.2f+(i%3)*8);}
        cloud(c,87+shift,22,.64f,cloud);cloud(c,242-shift*.7f,29,.46f,cloud);
    }
    private void cloud(Canvas c,float x,float y,float s,int shade){
        c.save();c.translate(x,y);c.scale(s,s);
        blob(c,shade,0,0,0,3,4,-5,11,-7,18,-5,23,-16,38,-15,43,-7,51,-10,57,-5,62,-2,68,-4,75,0,74,3,66,6,13,7,0,3);c.restore();
    }
    private void paintScenery(Canvas c){
        // Mist-soft ridge and treeline. Each silhouette recedes in both value and detail.
        blob(c,color(0xffb8cbaa,0xff91a5a3),0,0,-8,63,22,53,49,43,81,47,104,49,124,58,153,51,182,40,212,27,240,35,272,42,284,59,318,51,349,38,381,38,412,47,417,80,417,120,410,132,199,134,36,126,-8,126);
        int distant=color(0xffa3bc96,0xff849b90);
        for(int i=0;i<23;i++)pine(c,-3+i*19,83-(i%4)*4,19+(i*17%16),distant,0);
        blob(c,color(0xffabc29c,0xff889f91),0,0,-6,75,38,67,79,65,117,68,152,71,182,67,218,66,276,68,322,58,368,56,391,56,403,59,414,58,420,148,418,193,410,198,235,196,80,203,-7,193);
        // A couple of finely drawn trees at the forest's middle edge leave an airy opening at centre.
        middleOak(c,62,106,.56f);middleOak(c,339,98,.62f);middleOak(c,375,111,.75f);
        int lawn=color(0xffc2cba1,0xff9fae94);
        blob(c,lawn,0,0,-12,113,27,105,62,102,104,101,146,100,174,99,210,96,271,91,338,82,412,90,424,140,412,227,414,288,297,292,94,292,-11,289);
        // Traced meadow edge and two dusty paths, with irregular widths, not blurred gradients.
        bez(c,color(0xffa1b48b,0xff91a38e),1,-6,115,31,104,68,105,100,105);
        blob(c,color(0xffd4d0a9,0xffafba9d),0,0,157,97,172,102,207,105,231,108,259,112,265,119,246,128,232,135,211,141,197,145,224,139,250,132,264,125,286,113,254,107,232,104,208,101,183,98,171,95);
        blob(c,color(0xffd2c89f,0xffafb59b),0,0,90,279,116,261,127,247,163,232,186,224,203,216,219,208,235,199,250,194,274,187,261,196,249,205,236,213,208,230,194,237,173,252,158,262,149,272,145,283);
        // Short pencil marks form grass rather than speckled noise. Confine them to open ground.
        for(int i=0;i<74;i++){int x=(i*79+17)%402,y=103+(i*31)%171;
            if(x>108&&x<303&&y>130&&y<218)continue;
            float size=(y-60)/125f;grassMark(c,x,y,size,color(0xff9bab81,0xff849982));}
        // Gathering of trees frames the little working spot, not a pasted-in character card.
        bigTree(c,7,141,1.01f,false);bigTree(c,397,153,.95f,true);
        stone(c,47,144,7.2f);stone(c,368,169,8.2f);stone(c,110,236,5.6f);
        fern(c,12,148,.9f,false);fern(c,383,159,1.04f,true);fern(c,345,104,.51f,false);
        bedroll(c);awning(c);trunkStool(c);table(c);teacup(c);
        flowers(c,93,171,.65f);flowers(c,300,190,.61f);
    }
    private void pine(Canvas c,float x,float y,float h,int col,int outline){
        float a=h*.27f;
        poly(c,col,outline,outline==0?0:.75f,x,y-h,x+a*.62f,y-h*.66f,x+a*.40f,y-h*.68f,x+a*.86f,y-h*.39f,x+a*.57f,y-h*.4f,x+a,y-h*.12f,x+a*.18f,y-h*.08f,x,y,x-a*.12f,y-h*.07f,x-a,y-h*.1f,x-a*.58f,y-h*.39f,x-a*.83f,y-h*.36f,x-a*.34f,y-h*.67f,x-a*.61f,y-h*.65f);
    }
    private void middleOak(Canvas c,float x,float y,float s){
        c.save();c.translate(x,y);c.scale(s,s);
        int trunk=color(0xff8d9e7c,0xff778e82),can=color(0xff91ae87,0xff7e998b);
        poly(c,trunk,0,0,-4,0,0,-40,4,-36,5,0);
        blob(c,can,0,0,-24,-31,-35,-35,-30,-47,-23,-49,-29,-58,-20,-64,-14,-62,-14,-73,-2,-75,3,-69,12,-77,24,-70,23,-62,40,-61,43,-47,32,-40,37,-32,26,-26,15,-28,7,-23,0,-29,-5,-27,-13,-22,-22,-25,-24,-31);
        twig(c,trunk,1.4f,2,-28,-11,-11);twig(c,trunk,1.4f,2,-22,12,-15);c.restore();
    }
    private void bigTree(Canvas c,float x,float y,float s,boolean flip){
        c.save();c.translate(x,y);c.scale(flip?-s:s,s);
        int bark=color(0xff9f997b,0xff858c7e),shade=color(0xff8d8b70,0xff79857a);
        int leaf=color(0xff829d79,0xff6c867c),leaf2=color(0xff95ad85,0xff819785);
        oval(c,color(0xffabb791,0xff93a28a),-20,-3,23,3);
        poly(c,bark,shade,1.3f,-14,0,-9,-36,-14,-62,-6,-82,4,-74,5,-41,12,-57,27,-66,21,-56,10,-46,5,-22,7,-2,14,1,4,3,-4,1,-15,4);
        line(c,shade,1.1f,-4,-46,-2,-24,-5,-3);line(c,shade,1.1f,-9,-57,-6,-47);line(c,shade,1.2f,1,-71,1,-61);
        blob(c,leaf,0,0,-34,-55,-41,-69,-37,-83,-28,-88,-40,-102,-34,-118,-21,-120,-22,-134,-7,-143,6,-137,22,-145,38,-134,35,-119,46,-120,57,-109,49,-98,63,-91,60,-74,48,-72,50,-61,35,-55,24,-60,19,-51,5,-48,-4,-54,-15,-47,-30,-47,-34,-55);
        blob(c,leaf2,0,0,-28,-95,-36,-107,-30,-120,-15,-118,-15,-134,-2,-139,8,-134,21,-139,32,-130,32,-118,43,-118,47,-109,43,-101,39,-96,31,-96,24,-99,22,-92,11,-88,3,-93,-6,-85,-19,-87,-28,-95);
        bez(c,color(0xff708d6d,0xff657f75),1.2f,13,-66,18,-64,23,-65,25,-69,28,-65,34,-65,36,-67);c.restore();
    }
    private void grassMark(Canvas c,float x,float y,float s,int col){
        line(c,col,.8f,x-3*s,y,x-1.4f*s,y+1*s,x,y-1.8f*s);line(c,col,.75f,x+2*s,y+.2f*s,x+3.2f*s,y-.7f*s);
    }
    private void stone(Canvas c,float x,float y,float s){
        c.save();c.translate(x,y);c.scale(s/8,s/8);
        blob(c,color(0xffa8ae97,0xff8d9d94),color(0xff8d9782,0xff788c82),.9f,-8,0,-8,-3,-5,-6,-2,-6,2,-7,7,-3,8,-1,6,2,-5,3,-8,0);
        bez(c,color(0xffc6c7b2,0xffb0bbb0),.8f,-4,-3,-2,-4,0,-4,2,-4);c.restore();
    }
    private void fern(Canvas c,float x,float y,float s,boolean flip){
        c.save();c.translate(x,y);c.scale(flip?-s:s,s);int col=color(0xff78966f,0xff698577),stem=color(0xff647c60,0xff5d786d);
        for(int i=0;i<4;i++){c.save();c.rotate(-57+i*25);bez(c,stem,1.2f,0,1,0,-6,2,-16,7,-23);
            for(int j=0;j<3;j++){float yy=-4-j*5;blob(c,col,0,0,1,yy,0,yy-3,-4,yy-5,-6,yy-5,-4,yy-1,-1,yy+1,1,yy);
                blob(c,col,0,0,2,yy-1,4,yy-3,8,yy-3,10,yy-3,7,yy,4,yy+1,2,yy-1);}c.restore();}c.restore();
    }
    private void bedroll(Canvas c){
        int rug=color(0xffb7ad98,0xffa7a398),line=color(0xff948877,0xff85877d);
        blob(c,color(0xffabb58d,0xff8c9e88),0,0,104,213,110,197,166,183,210,179,232,174,280,177,311,184,327,195,317,205,293,213,270,222,229,225,192,226,155,228,99,224,104,213);
        // A woven field mat, cut on a diagonal, with a small band of lavender thread at either end.
        poly(c,rug,line,1,154,191,258,177,284,204,179,221);
        for(int i=0;i<9;i++){float at=i*3.2f;line(c,line,.9f,153+at*.83f,191+at,148+at*.83f,192+at);}
        poly(c,color(0xffb1a6b5,0xff9998aa),0,0,161,190,167,189,193,218,186,219);
        line(c,line,.7f,172,189,198,216);line(c,line,.7f,254,181,276,203);
    }
    private void awning(Canvas c){
        int post=color(0xffa8926e,0xff968575),shade=color(0xff887a61,0xff7f776a);
        // The poles do not intersect Gureum's face or writing paw.
        poly(c,post,WOOD_LINE,1.5f,125,188,130,97,134,96,130,187,127,190);
        poly(c,post,WOOD_LINE,1.5f,292,169,287,73,291,73,297,169,295,172);
        line(c,shade,.85f,128,173,130,131);line(c,shade,.8f,293,115,295,152);
        // Asymmetrical pitched linen sunshade. A visible fold and a three-lobed valance.
        int cloth=color(0xffe3d8b3,0xffcec7ae),cut=color(0xffb7ad91,0xffaba795),thread=color(0xff9e947d,0xff989385);
        blob(c,cloth,WOOD_LINE,1.55f,113,89,139,83,163,77,177,71,207,72,258,64,295,57,289,74,281,89,276,98,220,107,167,114,116,117,114,109,113,99,113,89);
        blob(c,color(0xffc7c8aa,0xffb6bba8),0,0,175,71,175,86,173,99,174,110,160,113,148,114,136,115,138,100,141,88,146,80,158,78,166,74,175,71);
        blob(c,color(0xffc7c8aa,0xffb6bba8),0,0,247,65,241,78,235,93,232,105,221,106,213,108,203,109,207,93,213,83,216,69,229,68,238,67,247,65);
        blob(c,cut,WOOD_LINE,1.2f,115,115,159,111,228,104,277,97,276,101,274,106,270,107,254,109,247,111,242,106,233,111,214,116,203,112,184,118,168,120,158,117,142,123,126,125,117,121,115,119,115,117,115,115);
        bez(c,thread,.8f,119,91,136,86,158,83,170,78);
        // A leaf-shaped bookmark swinging string is fixed to a pole, not suspended from the cat.
        bez(c,WOOD_LINE,.9f,114,92,102,102,96,110,91,124);line(c,WOOD_LINE,1.7f,87,128,94,126);
        line(c,WOOD_LINE,1,293,60,308,80,320,93);
    }
    private void trunkStool(Canvas c){
        int body=color(0xffac9676,0xffa0927e);int top=color(0xffcdb68d,0xffbcae95);
        blob(c,body,WOOD_LINE,1.4f,100,177,102,178,111,176,117,175,118,180,118,186,116,190,110,194,101,193,98,191,100,187,101,183,100,177);
        oval(c,top,99,173.6f,117.4f,179.8f);ink(WOOD_LINE,1.1f);c.drawOval(99,173.6f,117.4f,179.8f,p);
        bez(c,WOOD_LINE,.8f,103,177,106,175.5f,112,176,112,177);line(c,WOOD_LINE,.7f,101,184,101,188);line(c,WOOD_LINE,.8f,113,181,112,187);
        // Field bag behind the desk, with stitched pocket and a narrow handle.
        int leather=color(0xffb48665,0xffa28571);
        bez(c,WOOD_LINE,2,111,167,110,156,119,155,121,165);
        blob(c,leather,WOOD_LINE,1.3f,106,166,111,164,119,162,124,163,127,167,128,173,127,178,121,181,112,181,105,180,104,174,104,170,106,166);
        poly(c,color(0xffc49978,0xffb59a84),WOOD_LINE,.85f,105,168,124,164,125,169,114,174,105,172);
        line(c,WOOD_LINE,1.2f,115,172,115,175);
    }
    private void table(Canvas c){
        int leg=color(0xffa79170,0xff958874),wood=color(0xffd1b98e,0xffbdad91);
        poly(c,leg,WOOD_LINE,1.4f,145,191,150,191,147,212,143,214,142,212);
        poly(c,leg,WOOD_LINE,1.4f,202,188,208,187,209,204,205,207,204,207);
        poly(c,leg,WOOD_LINE,1.2f,162,180,167,180,166,198,162,199);
        poly(c,wood,WOOD_LINE,1.5f,134,185,193,174,220,182,216,190,153,201,133,193);
        poly(c,color(0xffad9673,0xff9b907b),WOOD_LINE,1.25f,134,190,155,196,218,185,216,190,153,201,133,193);
        line(c,WOOD_LINE,.7f,138,187,148,189,155,189);line(c,WOOD_LINE,.8f,157,196,185,191);
    }
    private void book(Canvas c,float tip){
        int edge=color(0xff94836a,0xff938775),paper=color(0xfff5ebcc,0xffe2ddc6);
        poly(c,color(0xff99899b,0xff928797),edge,1.1f,167,186,188,180,195,182,208,176,218,180,215,188,194,194,177,193,165,190);
        blob(c,paper,edge,.85f,167,186,173,182,182,182,191,180,193,181,195,182,196,183,199,179,206,178,212,177,214,179,216,181,216,184,210,187,201,189,194,191,189,188,183,190,177,191,175,189,172,189,167,189);
        bez(c,edge,.7f,194,191,194,187,195,185,196,183);
        bez(c,0xffb7b19b,.6f,174,186,177,185,183,184,187,183);bez(c,0xffb7b19b,.6f,177,188,181,186,185,186,189,185);
        if(tip>.03f)blob(c,paper,edge,.9f,194,191,199,186,207,183-tip*5,213,181-tip*6,211,184,204,189,194,191);
    }
    private void teacup(Canvas c){
        int ceramic=color(0xff94aea1,0xff91a59e);
        oval(c,color(0xffaaa888,0xff929e8b),142,183,165,188);
        bez(c,WOOD_LINE,2.0f,156,177,164,171,167,181,157,182);
        blob(c,ceramic,WOOD_LINE,1.25f,142,174,147,175,153,174,158,173,159,179,158,184,154,185,149,187,145,186,143,182,142,180,142,176,142,174);
        oval(c,color(0xffd6d8ba,0xffc4cebf),141.8f,171.7f,158,176.4f);ink(WOOD_LINE,1.0f);c.drawOval(141.8f,171.7f,158,176.4f,p);
        oval(c,0xff947a56,144.5f,173,156.4f,175.2f);
    }
    private void smoke(Canvas c,float t,boolean still){
        for(int k=0;k<2;k++){float a=still?.32f+k*.34f:((t*.20f+k*.45f)%1f);
            float y=169-a*13,drift=(float)Math.sin(a*5+k)*2.3f;
            int alpha=(int)(26+83*Math.sin(Math.PI*a));int col=Color.argb(alpha,251,247,217);
            bez(c,col,1.5f,149+k*3+drift,y,145+k*3+drift,y-3,154+k*3+drift,y-6,151+k*3+drift,y-9);}
    }
    private void flowers(Canvas c,float x,float y,float s){
        c.save();c.translate(x,y);c.scale(s,s);int stem=color(0xff81946e,0xff708873),petal=color(0xfff4e9cf,0xffd9d9c6);
        for(int i=0;i<3;i++){float xx=i*5-4,yy=-6-(i%2)*5;
            bez(c,stem,.9f,0,1,xx*.4f,-2,xx*.5f,yy+2,xx,yy);for(int j=0;j<4;j++){
                double angle=j*Math.PI/2;float sx=xx+(float)Math.cos(angle)*1.65f,sy=yy+(float)Math.sin(angle)*1.65f;
                oval(c,petal,sx-1.45f,sy-1.3f,sx+1.45f,sy+1.3f);}oval(c,0xffc8a76f,xx-.9f,yy-.9f,xx+.9f,yy+.9f);}
        c.restore();
    }
    private void windTuft(Canvas c,float x,float y,float scale,float time,float phase){
        c.save();c.translate(x,y);c.scale(scale,scale);c.rotate((float)Math.sin(time*.95+phase)*3);
        int a=color(0xff809775,0xff6f897a),b=color(0xffa3b086,0xff8d9f86);
        blob(c,a,0,0,0,1,-3,-2,-6,-8,-8,-15,-4,-11,-1,-5,1,0);
        blob(c,b,0,0,1,1,0,-6,2,-15,5,-19,5,-11,4,-4,1,1);
        blob(c,a,0,0,2,1,4,-4,8,-8,12,-10,10,-5,7,-1,2,1);c.restore();
    }
    private void driftingLeaf(Canvas c,float t){
        float a=(t%14f)/14f;
        if(a<.30f||a>.73f)return;
        float u=(a-.3f)/.43f;
        float x=302-u*38+(float)Math.sin(u*9)*3,y=99+u*30;
        c.save();c.translate(x,y);c.rotate(-30+u*135);
        blob(c,color(0xff9baf7b,0xff91a78b),0,0,-2.6f,0,-1.5f,-2,1.2f,-2,3,-.7f,2,1.3f,-.3f,1.9f,-2.6f,0);c.restore();
    }
    private void paintNear(Canvas c){
        int edgeGrass=color(0xffb3bf90,0xff93a78e);
        blob(c,edgeGrass,0,0,-8,243,12,236,34,241,45,249,52,249,56,250,61,253,75,251,100,264,105,278,67,288,20,288,-8,287);
        blob(c,edgeGrass,0,0,309,279,325,268,341,263,352,264,369,249,388,250,407,243,415,254,415,270,408,284,365,285,334,283,309,279);
        fern(c,10,274,1.52f,false);fern(c,390,271,1.42f,true);flowers(c,43,264,.85f);flowers(c,335,265,.71f);
        grassMark(c,176,253,1.3f,color(0xffa1aa81,0xff879a83));grassMark(c,279,235,1.05f,color(0xffa1aa81,0xff879a83));
    }
}
