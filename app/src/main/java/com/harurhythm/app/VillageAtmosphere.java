package com.harurhythm.app;

import android.content.res.Resources;
import android.graphics.*;

/** Small, local marks rather than an overlay particle system. Their origin is authored on
 * the cup, the water, or a tree in the plate; they never float in front of a toolbar. */
final class VillageAtmosphere {
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path=new Path();
    final float dp,sp;
    final VillageTheme theme;
    VillageAtmosphere(Resources r,VillageTheme theme){
        dp=r.getDisplayMetrics().density;sp=r.getDisplayMetrics().scaledDensity;this.theme=theme;
        paint.setStrokeCap(Paint.Cap.ROUND);paint.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
    }
    static float frac(float n){return n-(float)Math.floor(n);}
    private void color(int rgb,float alpha){paint.setColor(rgb);paint.setAlpha(Math.max(0,Math.min(255,(int)alpha)));}
    void wisp(Canvas c,String type,float x,float y,float s,float t,int i){
        float f=frac(t*.28f+i*.37f),a=(float)Math.sin(Math.PI*f),w=s*.15f;
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(.6f*dp,s*.009f));
        switch(type){
        case "steam":{
            float ox=x+(float)Math.sin(f*3+i)*w*.15f,oy=y-f*s*.22f;
            color(0xfffaf5d9,117*a);path.rewind();path.moveTo(ox,oy);path.cubicTo(ox-w*.42f,oy-w*.45f,ox+w*.5f,oy-w*.65f,ox,oy-w);c.drawPath(path,paint);break;
        }
        case "ripple":{
            float rx=w*(.35f+f*.95f),ry=rx*.18f;color(0xffd5ebed,90*a);
            c.drawArc(x-rx,y-ry,x+rx,y+ry,10,139,false,paint);
            c.drawArc(x-rx*.7f,y-ry*.6f,x+rx*.7f,y+ry*.6f,191,100,false,paint);break;
        }
        case "letter":{
            float yy=y-s*.12f*f,ww=s*.10f,hh=ww*.65f;
            int z=c.save();c.rotate(-9+5*f,x,yy);paint.setStyle(Paint.Style.FILL);color(0xfffaf3d9,238*a);
            c.drawRoundRect(x-ww,yy-hh,x+ww,yy+hh,ww*.15f,ww*.15f,paint);
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(Math.max(.7f*dp,s*.004f));color(0xff735e50,208*a);
            c.drawLine(x-ww,yy-hh,x,yy+hh*.15f,paint);c.drawLine(x,yy+hh*.15f,x+ww,yy-hh,paint);
            c.restoreToCount(z);break;
        }
        case "petal":{
            float dx=(float)Math.sin(f*4f+i)*s*.115f,dy=f*s*.32f;
            paint.setStyle(Paint.Style.FILL);color(0xffe4ca7a,144*a);
            int z=c.save();c.rotate(30+f*54,x+dx,y+dy);
            c.drawOval(x+dx-w*.26f,y+dy-w*.09f,x+dx+w*.26f,y+dy+w*.09f,paint);c.restoreToCount(z);break;
        }
        case "firefly":{
            paint.setStyle(Paint.Style.FILL);color(0xfff4d996,28*a);
            float dx=(float)Math.sin(t*.78+i)*w*.34f,dy=(float)Math.cos(t*.64+i)*w*.22f;
            c.drawCircle(x+dx,y+dy,w*.55f,paint);color(0xffffe8a1,196*a);c.drawCircle(x+dx,y+dy,Math.max(dp*.65f,w*.09f),paint);break;
        }}
        paint.setAlpha(255);paint.setStyle(Paint.Style.FILL);
    }
    /** A brief rippling touch response in the canal, separate from the resident pose. */
    void touchedWater(Canvas c,float x,float y,float elapsed,boolean still){
        float t=still?.42f:Math.max(0,Math.min(1f,elapsed/.85f));
        float eased=1-(1-t)*(1-t),r=(7+16*eased)*dp;
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.25f*dp);
        color(0xffd5ebed,still?180:220*(1-t));
        c.drawArc(x-r,y-r*.23f,x+r,y+r*.23f,7,162,false,paint);
        c.drawArc(x-r*.76f,y-r*.16f,x+r*.76f,y+r*.16f,188,138,false,paint);
        paint.setAlpha(255);paint.setStyle(Paint.Style.FILL);
    }
    void selection(Canvas c,float x,float y,float dp,float t,boolean still){
        float f=still?.42f:Math.min(1,t/1.1f),r=(6+8*f)*dp;
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.6f*dp);color(0xfffff2b7,235*(1-f));
        for(int i=0;i<4;i++){float ax=(float)Math.cos(i*1.5708),ay=(float)Math.sin(i*1.5708);
            c.drawLine(x+ax*r*.55f,y+ay*r*.55f,x+ax*r,y+ay*r,paint);}
        paint.setStyle(Paint.Style.FILL);
    }
    void destination(Canvas c,float x,float y,float density,float t,boolean still){
        float f=still?.5f:frac(t*.93f),w=(9+5*f)*density,h=w*.41f;
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.4f*density);
        color(0xfff9f6de,211-99*f);c.drawOval(x-w,y-h,x+w,y+h,paint);
        paint.setStyle(Paint.Style.FILL);paint.setColor(0xfffcf5d5);c.drawCircle(x,y,1.65f*density,paint);
    }
    void speech(Canvas c,String text,int width,int height,float actorX,float actorY){
        if(width<20*dp||height<30*dp)return;
        paint.setStyle(Paint.Style.FILL);paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(Math.min(14*sp,18*dp));float full=paint.measureText(text),max=width-20*dp;
        if(full+22*dp>max)paint.setTextSize(paint.getTextSize()*Math.max(.45f,(max-22*dp)/full));
        float bubble=Math.min(max,paint.measureText(text)+24*dp),half=bubble*.5f;
        float h=Math.max(29*dp,paint.getTextSize()*1.8f);
        float cx=VillageMap.clip(actorX,half+8*dp,width-half-8*dp),base=VillageMap.clip(actorY-4*dp,h+8*dp,height-12*dp);
        float tip=VillageMap.clip(actorX,cx-half+9*dp,cx+half-9*dp);
        paint.setColor(0x2528120a);c.drawRoundRect(cx-half,base-h+1.5f*dp,cx+half,base+2*dp,12*dp,12*dp,paint);
        paint.setColor(0xfffdfaf0);path.rewind();path.moveTo(tip-5*dp,base-dp);path.lineTo(tip,base+4*dp);path.lineTo(tip+5*dp,base-dp);path.close();c.drawPath(path,paint);
        c.drawRoundRect(cx-half,base-h,cx+half,base,12*dp,12*dp,paint);
        paint.setColor(theme.ink);c.drawText(text,cx,base-h*.5f-(paint.ascent()+paint.descent())*.5f,paint);
    }
}
