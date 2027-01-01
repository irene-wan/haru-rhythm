package com.harurhythm.app;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** A single, touch-directed encounter. A leaf from the painted canopy, a canal firefly
 * or a blossom from the island orchard comes down where the resident can investigate.
 * No counters, collectibles, timers to beat, or access to Android storage. */
final class VillageBreeze {
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape=new Path();
    private float fromX,fromY,toX,toY,born,duration,arrival=-1;
    private VillageTheme theme;
    private boolean active;
    static boolean habitat(VillageArt a,float x,float y){
        if(x<0||x>1||y<0||y>1)return false;
        switch(a.theme){
            case A: return a.courtyard?(x<.63f&&y<.135f||x<.16f&&y<.32f)
                                          :(x<.63f&&y<.07f||x<.10f&&y<.20f);
            case C: return y<.29f || (x>.45f&&x<.64f&&y>.31f&&y<.48f);
            case D: float dx=(x-.505f)/.115f,dy=(y-.355f)/.060f;return dx*dx+dy*dy<=1;
            default:return false;
        }
    }
    static String action(VillageTheme t){
        return t==VillageTheme.C?"반딧불 따라가기":t==VillageTheme.D?"꽃잎 따라가기":"나뭇잎 따라가기";
    }
    static String observation(VillageTheme t){
        return t==VillageTheme.C?"반딧불이 코앞에 앉았어.":t==VillageTheme.D?"꽃잎이 발치에 왔네.":"사락, 잎 하나.";
    }
    void cancel(){active=false;arrival=-1;}
    void follow(VillageArt a,float x,float y,float endX,float endY,float now){
        theme=a.theme;active=true;fromX=x;fromY=y;toX=endX;toY=endY;born=now;arrival=-1;
        duration=.82f+Math.min(1.4f,.93f*(float)Math.hypot(endX-x,(endY-y)*a.game.aspect));
    }
    void arrived(float now){if(active&&arrival<0)arrival=Math.max(now,born+duration);}
    private static float clamp(float u){return Math.max(0,Math.min(1,u));}
    private static float ease(float u){u=clamp(u);return u*u*(3-2*u);}
    void draw(Canvas c,VillageCamera cam,float time,boolean still,float density){
        if(!active)return;
        float linger=arrival<0?0:Math.max(0,time-arrival);
        if(!still&&linger>3.1f){active=false;return;}
        float f=still?1:clamp((time-born)/duration),d=ease(f);
        float spread=(float)Math.sin(f*Math.PI),z=(float)Math.sin(f*8.6f);
        float x=cam.x(fromX+(toX-fromX)*d+.047f*z*spread);
        float y=cam.y(fromY+(toY-fromY)*(.63f*d+.37f*f)-(.037f+.015f*z)*spread/cam.map.aspect);
        float size=Math.max(4.3f*density,Math.min(9*density,cam.world.width()*.016f));
        int alpha=still?255:(int)(255*(1-ease((linger-2.15f)/.95f)));
        int save=c.save();c.translate(x,y);c.scale(size,size);
        float turn=(theme==VillageTheme.D?-32:32)+spread*z*36;c.rotate(turn);
        if(theme==VillageTheme.C){
            // A warm core with two paper-thin wings. Not the diffuse dots already
            // hovering over the canal. The wings fold and the light rests at arrival.
            float beat=still?0:Math.abs((float)Math.sin(f*24))*spread;
            color(0xfff9de8b,(int)(alpha*.20f));c.drawCircle(0,0,1.32f,ink);
            color(0xffd4d9b7,alpha);c.drawOval(-.92f,-.60f-beat*.36f,.02f,.02f,ink);
            c.drawOval(-.08f,-.17f,.83f,.28f+beat*.14f,ink);
            color(0xff655b44,alpha);c.drawOval(-.19f,-.35f,.18f,.42f,ink);
            color(0xffffd989,alpha);c.drawCircle(0,.29f,.17f,ink);
        }else{
            // One folded shape; a darker reverse edge makes its rotation read without
            // making the leaf blink off or spawning a cloud of particles.
            c.scale(1,1-.36f*spread*(.5f+.5f*z));
            boolean blossom=theme==VillageTheme.D;
            shape.rewind();shape.moveTo(-1,.10f);
            if(blossom){
                shape.cubicTo(-1.13f,-.62f,-.28f,-.87f,-.02f,-.61f);
                shape.cubicTo(.40f,-.97f,1.16f,-.56f,.85f,.04f);
            }else shape.cubicTo(-.64f,-.61f,.16f,-.77f,.98f,-.11f);
            shape.cubicTo(.62f,.55f,-.34f,.63f,-1,.10f);shape.close();
            color(blossom?0xffefcfa4:0xffb6a961,alpha);c.drawPath(shape,ink);
            ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(.105f);
            ink.setColor(blossom?0xffaa8063:0xff776f48);ink.setAlpha(alpha);c.drawPath(shape,ink);
            shape.rewind();shape.moveTo(-1.12f,.23f);shape.quadTo(-.2f,-.12f,.55f,-.09f);c.drawPath(shape,ink);
        }
        ink.setStyle(Paint.Style.FILL);ink.setAlpha(255);c.restoreToCount(save);
    }
    private void color(int rgb,int a){ink.setColor(rgb);ink.setAlpha(a);ink.setStyle(Paint.Style.FILL);}
}
