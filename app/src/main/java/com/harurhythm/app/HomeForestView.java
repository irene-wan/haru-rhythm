package com.harurhythm.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Album illustration. Uses the packaged original art, never the network; vector sketch if absent. */
final class HomeForestView extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Drawable scene;
    private ValueAnimator hello;private float spark=-1;
    HomeForestView(Context context){
        super(context);String pkg=getResources().getResourcePackageName(R.drawable.ic_haru);
        int hour=java.time.LocalTime.now().getHour();
        int res=(hour<6||hour>=18)?getResources().getIdentifier("haru_cat_dusk","drawable",pkg):0;
        if(res==0)res=getResources().getIdentifier("haru_cat_window","drawable",pkg);
        scene=res==0?null:context.getDrawable(res);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    @Override protected void onMeasure(int w,int h){
        int width=MeasureSpec.getSize(w),want=Math.round(width*.50f);
        setMeasuredDimension(resolveSize(width,w),resolveSize(want,h));
    }
    void greet(){
        if(hello!=null)hello.cancel();
        if(!ValueAnimator.areAnimatorsEnabled())return;
        hello=ValueAnimator.ofFloat(0,1);hello.setDuration(480);
        hello.addUpdateListener(a->{spark=(float)a.getAnimatedValue();invalidate();});hello.start();
    }
    @Override protected void onDetachedFromWindow(){if(hello!=null)hello.cancel();super.onDetachedFromWindow();}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        int w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
        if(scene!=null&&scene.getIntrinsicWidth()>0&&scene.getIntrinsicHeight()>0){
            int iw=scene.getIntrinsicWidth(),ih=scene.getIntrinsicHeight();
            float s=Math.max(w/(float)iw,h/(float)ih);int tw=Math.round(iw*s),th=Math.round(ih*s);
            int l=(w-tw)/2,t=(h-th)/2;scene.setBounds(l,t,l+tw,t+th);scene.draw(c);
        }else{
            c.save();c.scale(w/360f,h/180f);sketch(c);c.restore();
        }
        if(spark>=0&&spark<1){
            c.save();c.scale(w/360f,h/180f);int a=(int)Math.round(190*Math.sin(Math.PI*spark));
            p.setColor(Color.argb(a,93,85,54));p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(1.3f);
            float cy=83-6*spark;
            c.drawLine(302,cy-3.3f,302,cy+3.3f,p);c.drawLine(299,cy,305,cy,p);
            c.drawLine(307,cy+8,310,cy+5,p);c.restore();
        }
    }
    private void fill(int col){p.setColor(col);p.setStyle(Paint.Style.FILL);}
    private void oval(Canvas c,int col,float l,float t,float r,float b){fill(col);c.drawOval(l,t,r,b,p);}
    private void rr(Canvas c,int col,float l,float t,float r,float b,float rad){fill(col);c.drawRoundRect(l,t,r,b,rad,rad,p);}
    private void stroke(Canvas c,int col,float width,float...pts){
        p.setColor(col);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        Path q=new Path();q.moveTo(pts[0],pts[1]);for(int i=2;i+5<pts.length;i+=6)q.cubicTo(pts[i],pts[i+1],pts[i+2],pts[i+3],pts[i+4],pts[i+5]);c.drawPath(q,p);
    }
    private void shape(Canvas c,int col,float...pts){
        Path q=new Path();q.moveTo(pts[0],pts[1]);
        for(int i=2;i+5<pts.length;i+=6)q.cubicTo(pts[i],pts[i+1],pts[i+2],pts[i+3],pts[i+4],pts[i+5]);
        q.close();fill(col);c.drawPath(q,p);
    }
    private void sketch(Canvas c){
        // The window frame visually anchors the Persian, sketchbook and muted lavender cushion.
        int wood=0xffd9c3a3, fur=0xfff9ead6, warm=0xffe4cfb8, dark=0xff594f46;
        c.drawColor(0xfff0e8d9);
        rr(c,0xffd2c1ab,33,10,327,151,42);rr(c,0xffefe4d3,37,14,323,149,39);
        rr(c,0xffd4e1d7,42,18,318,142,34);
        oval(c,0xffffeed0,68,34,100,66);
        shape(c,0xffb7cbb8,42,107,63,86,101,74,134,87,174,100,200,70,238,70,263,72,295,77,318,89,318,110,318,129,318,141,254,141,80,141,42,141);
        shape(c,0xffa4bda5,42,124,83,112,102,104,135,111,167,119,192,100,216,102,252,105,281,115,318,103,318,117,318,134,318,143,209,143,94,143,42,143);
        rr(c,0xffe8ddcb,166,16,173,144,2);rr(c,0xffe8ddcb,41,76,319,81,2);
        rr(c,wood,0,138,360,181,0);rr(c,0xffc2ad8e,0,142,360,145,0);
        oval(c,0xffbbab99,179,145,304,163);oval(c,0xffb9aabb,179,139,304,158);
        // Tucked plume, round chest and a flat baby-doll face, not the old striped kitten.
        stroke(c,warm,14,261,143,291,152,300,137,293,130);
        oval(c,warm,208,94,278,150);oval(c,fur,207,92,275,149);
        shape(c,warm,200,89,197,83,198,61,202,55,204,53,214,62,220,65,226,64,251,63,259,66,265,61,276,53,279,56,283,64,281,82,280,90,284,110,266,121,240,119,217,121,198,113,200,89);
        oval(c,fur,195,62,284,117);oval(c,fur,189,86,226,113);oval(c,fur,255,85,289,113);
        oval(c,0xffe9bfb2,202,62,210,70);oval(c,0xffe9bfb2,270,61,278,70);
        stroke(c,warm,1,205,88,210,85,214,86,217,89);stroke(c,warm,1,258,89,262,86,267,86,270,88);
        oval(c,dark,213,86,219,92);oval(c,dark,257,86,263,92);oval(c,0xffcca099,234.5f,92,241,96);
        stroke(c,dark,.95f,238,95,238,99,233,100,231,98);stroke(c,dark,.95f,238,95,239,99,243,100,245,98);
        stroke(c,0xffd4c3b1,1,194,99,202,97,205,98,209,99);stroke(c,0xffd4c3b1,1,268,98,274,96,280,96,284,97);
        shape(c,0xff96a691,213,111,227,118,249,119,266,111,260,120,250,128,241,132,232,127,222,119,213,111);
        oval(c,fur,208,137,235,151);oval(c,fur,246,137,271,151);
        rr(c,0xffb99578,89,137,144,148,2);rr(c,0xfff4e9d6,91,137,144,145,1);rr(c,0xff91aaa0,85,132,142,137,2);
        stroke(c,0xff9eab91,1.8f,63,131,69,119,61,102,64,88);
        oval(c,0xff9bab91,56,104,64,112);oval(c,0xff91a28a,64,98,72,105);oval(c,0xffa8b39a,57,91,65,98);
        shape(c,0xffa48d79,52,124,57,125,67,125,74,124,73,132,72,141,69,143,65,145,59,144,56,143,53,137,53,129,52,124);
    }
}
