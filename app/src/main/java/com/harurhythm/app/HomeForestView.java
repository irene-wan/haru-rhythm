package com.harurhythm.app;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Original illustration: a striped woodland kitten sitting by a tea cup. No bitmap or external asset. */
final class HomeForestView extends View {
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); final Path path=new Path();
    Canvas cv;
    HomeForestView(Context c){super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
    void fill(int color){p.setStyle(Paint.Style.FILL);p.setColor(color);}
    void ellipse(float l,float t,float r,float b,int color){fill(color);cv.drawOval(l,t,r,b,p);}
    void dot(float x,float y,float r,int color){fill(color);cv.drawCircle(x,y,r,p);}
    void shape(int color,float... pts){path.reset();path.moveTo(pts[0],pts[1]);for(int i=2;i<pts.length;i+=2)path.lineTo(pts[i],pts[i+1]);path.close();fill(color);cv.drawPath(path,p);}
    void curve(int color,float w,float x,float y,float cx,float cy,float ex,float ey){
        path.reset();path.moveTo(x,y);path.quadTo(cx,cy,ex,ey);p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w);p.setStrokeCap(Paint.Cap.ROUND);p.setColor(color);cv.drawPath(path,p);p.setStyle(Paint.Style.FILL);
    }
    void sprig(float x,float y,int color,float tilt){
        cv.save();cv.rotate(tilt,x,y);curve(color,1.4f,x,y,x+1,y-12,x,y-23);
        for(int i=0;i<3;i++){ellipse(x-6,y-8-i*5,x,y-4-i*5,color);ellipse(x,y-11-i*5,x+6,y-7-i*5,color);}cv.restore();
    }
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);cv=canvas;float scale=Math.min(getWidth()/132f,getHeight()/104f);
        cv.save();cv.translate((getWidth()-132*scale)/2,(getHeight()-104*scale)/2);cv.scale(scale,scale);
        final int pine=0xff93af94,sand=0xffe9bf85, stripe=0xffbd8958, dark=0xff4c5448;
        dot(98,19,10,0xffffe7b3);
        for(int i=0;i<3;i++){float x=10+i*11,y=62-i*6;shape(0xffbdcfb8,x-8,y,x,y-24,x+8,y);shape(0xffbdcfb8,x-10,y+8,x,y-12,x+10,y+8);}
        shape(pine,105,66,115,34,125,66);shape(pine,101,76,115,48,129,76);
        ellipse(4,72,128,95,0xffc2d4b5);ellipse(15,79,114,95,0xffadc3a2);
        sprig(12,81,0xff718e75,-19);sprig(121,83,0xff718e75,20);
        // A round kitten, with a curved tail and a piebald patch on one ear.
        curve(stripe,9,76,83,106,85,93,64);curve(sand,6,76,83,103,85,93,64);
        ellipse(47,53,84,88,sand);ellipse(53,62,76,87,0xfffae3b9);
        shape(sand,41,47,40,25,55,37);shape(stripe,67,35,82,24,82,48);
        shape(0xffd69a85,43,40,43,30,51,37);shape(0xffe0a58a,72,37,79,29,79,40);
        ellipse(39,34,84,66,sand);ellipse(43,50,80,66,0xfff3d7a2);
        curve(stripe,2,57,36,58,39,58,41);curve(stripe,2,62,35,62,39,61,41);
        curve(dark,1.6f,48,49,50,52,53,49);curve(dark,1.6f,67,49,70,52,73,49);
        shape(dark,58,52,63,52,60.5f,55);curve(dark,1,60.5f,55,60,58,57,57);curve(dark,1,60.5f,55,62,58,64,56);
        ellipse(43,53,49,56,0xffe7ae90);ellipse(72,53,78,56,0xffe7ae90);
        ellipse(46,82,61,90,sand);ellipse(67,82,83,90,sand);
        // Tiny enamel mug, on a saucer.
        ellipse(24,85,46,89,0xff8da99a);curve(0xff648b7a,2.4f,39,77,49,75,41,83);
        fill(0xffeef1d7);cv.drawRoundRect(26,75,42,86,3,3,p);ellipse(26,73,42,78,0xffaac0a7);ellipse(28,74,40,77,0xffb78863);
        curve(0xfff8f2df,1.8f,32,69,28,65,32,60);curve(0xfff8f2df,1.3f,36,69,39,65,36,62);
        dot(10,94,1,0xffa4b79d);dot(111,94,1.3f,0xffa4b79d);cv.restore();
    }
}
