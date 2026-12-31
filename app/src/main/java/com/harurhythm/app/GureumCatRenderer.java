package com.harurhythm.app;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/**
 * Gureum, a little field-note keeper. All contours, poses and timing are drawn for Haru Rhythm.
 * Local ground origin is between the feet. Pen contact is roughly (-46,-22); the tail is at
 * camera-right. The rig can be sampled at any time, including from an offscreen bitmap.
 */
final class GureumCatRenderer {
    private GureumCatRenderer() {}
    private static final int INK=0xff695b52, FUR=0xfffff1d9, SHADE=0xffe9d6b9,
            PLUME=0xffeadac0, EYE=0xff51483f, EAR=0xffedc2ab, NOSE=0xffb57568,
            SCARF=0xff8d9b78, STITCH=0xffdae1bc, WOOD=0xffc19467, LEAD=0xff5e5851;
    private static final float TAU=6.2831853f;
    // The same rig is safe to sample in a UI thread and a separate report/preview thread.
    private static final ThreadLocal<Rig> LOCAL=new ThreadLocal<Rig>() {
        @Override protected Rig initialValue(){return new Rig();}
    };

    /** Scale is pixels per drawing unit. helloProgress: 0 (or negative) is idle, 0..1 greets. */
    static void draw(Canvas canvas, Paint callerPaint, float cx, float groundY, float scale,
                     float elapsedSeconds, float helloProgress, boolean reducedMotion, boolean writing) {
        if (!(scale>0)) return;
        Rig g=LOCAL.get();
        float t=reducedMotion?0f:elapsedSeconds, h=reducedMotion?0f:helloProgress;
        int s=canvas.save();
        canvas.translate(cx,groundY); canvas.scale(scale,scale);
        g.cat(canvas,t,h,writing,reducedMotion);
        canvas.restoreToCount(s);
        // Use our own pen; scene painters may have a shader, alpha or blend mode on callerPaint.
    }

    /** Hint-card portrait using exactly the same face drawing. No card, disk or raster icon. */
    static void drawPortrait(Canvas canvas, Paint callerPaint, float cx, float cy, float size,
                             float elapsedSeconds, float helloProgress, boolean reducedMotion) {
        if (!(size>0)) return;
        Rig g=LOCAL.get();
        float t=reducedMotion?0f:elapsedSeconds, h=reducedMotion?0f:helloProgress;
        int s=canvas.save();
        canvas.translate(cx,cy); canvas.scale(size/89f,size/89f);
        float lift=reducedMotion?0f:.52f*sin(t*1.9f);
        canvas.translate(0,lift);
        canvas.rotate(-2.4f*gesture(h));
        g.m(-19,17).c(-15,24,-10,27,-5,29).q(0,34,2,30).q(5,35,8,30)
                .q(12,29,15,25).q(19,25,22,18).z().shape(canvas,FUR,1.45f);
        g.head(canvas,t,h,false,reducedMotion);
        canvas.restoreToCount(s);
    }

    private static float sin(float a){return (float)Math.sin(a);}
    private static float clamp(float x){return Math.max(0f,Math.min(1f,x));}
    private static float ease(float x){x=clamp(x);return x*x*(3f-2f*x);}
    private static float gesture(float h){return h>0f&&h<1f?ease(h/.28f)*(1f-ease((h-.69f)/.31f)):0;}
    private static float gate(float x,float start,float duration){
        if (x<=start || x>=start+duration) return 0;
        float p=(x-start)/duration;return p<.40f?ease(p/.40f):1f-ease((p-.40f)/.60f);
    }

    private static final class Rig {
        final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path=new Path();
        Rig(){pen.setStrokeCap(Paint.Cap.ROUND);pen.setStrokeJoin(Paint.Join.ROUND);}
        Rig m(float x,float y){path.rewind();path.moveTo(x,y);return this;}
        Rig l(float x,float y){path.lineTo(x,y);return this;}
        Rig q(float x,float y,float u,float v){path.quadTo(x,y,u,v);return this;}
        Rig c(float x,float y,float u,float v,float a,float b){path.cubicTo(x,y,u,v,a,b);return this;}
        Rig z(){path.close();return this;}
        void fill(int color){pen.setStyle(Paint.Style.FILL);pen.setColor(color);}
        void line(Canvas c,int color,float width){
            pen.setStyle(Paint.Style.STROKE);pen.setColor(color);pen.setStrokeWidth(width);c.drawPath(path,pen);
        }
        void flat(Canvas c,int color){fill(color);c.drawPath(path,pen);}
        void shape(Canvas c,int color,float width){flat(c,color);line(c,INK,width);}
        void oval(Canvas c,int color,float x,float y,float rx,float ry){
            fill(color);c.drawOval(x-rx,y-ry,x+rx,y+ry,pen);
        }

        void cat(Canvas c,float t,float h,boolean writing,boolean still) {
            float lift=gesture(h), breath=still?0f:sin(t*1.78f-.35f);
            tail(c,t,lift,still);
            // Hind paws stay planted as the chest expands; the haunch stays at the same point.
            m(-15,-13).c(-24,-13,-28,-9,-27,-5).q(-26,-1,-19,-1.7f)
                    .q(-11,0,-7,-4).l(-6,-10).z().shape(c,SHADE,1.75f);
            int b=c.save();
            c.scale(1f-.006f*breath,1f+.009f*breath,2f,-6f);
            m(-18,-63).q(-30,-49,-25,-37).q(-30,-38,-26,-31)
                    .q(-29,-30,-24,-26).c(-24,-16,-21,-8,-12,-6)
                    .c(-4,-3,6,-5,15,-4).q(26,-5,29,-14)
                    .c(35,-30,26,-52,17,-61).q(0,-75,-18,-63).z().shape(c,FUR,2.05f);
            m(14,-26).q(23,-28,26,-20).q(30,-10,23,-7).q(18,-5,13,-6)
                    .q(19,-9,18,-12).q(9,-10,8,-11).q(16,-16,14,-26).z().flat(c,SHADE);
            m(6,-12).q(9,-14,12,-13).line(c,0xffbaa990,1.15f);
            m(5,-11).c(3,-8,1,-7,-1,-6).c(-6,-2,-.5f,.2f,5,-1.6f)
                    .q(11,0,16,-2.1f).q(22,-2,23.5f,-5.2f).q(24,-9,21,-10);
            path.close();flat(c,FUR);
            m(5,-11).c(3,-8,1,-7,-1,-6).c(-6,-2,-.5f,.2f,5,-1.6f)
                    .q(11,0,16,-2.1f).q(22,-2,23.5f,-5.2f).q(24,-9,21,-10).line(c,INK,1.7f);
            m(6,-2).q(6.9f,-4,8,-4.5f).line(c,0xffaa9984,1.05f);
            m(13,-2.6f).q(14,-4,15.4f,-4.3f).line(c,0xffaa9984,1.05f);
            // Folded linen neckerchief; unequal ends keep the turned silhouette readable.
            m(-23,-55).q(-5,-51,20,-58).q(25,-59,24,-55)
                    .q(16,-48,3,-43).q(-2,-40,-5,-43).q(-12,-49,-23,-52)
                    .q(-25,-54,-23,-55).z().shape(c,SCARF,1.45f);
            m(-4,-45).q(3,-44,11,-50).line(c,STITCH,1.05f);
            c.restoreToCount(b);

            // A soft left-facing nod follows each nib stroke rather than moving the whole cat.
            float phase=t%3.12f;
            float attend=writing && !still ? (1f-ease((phase-1.90f)/.43f)+ease((phase-2.75f)/.37f)):0;
            float nod=writing?1.4f+1.8f*attend:0;
            int k=c.save();
            c.translate(-5.5f-.55f*attend, -75.3f-.65f*breath-.45f*lift);
            c.rotate(-3.0f-nod+5.2f*lift,1,17);
            head(c,t,h,writing,still);
            c.restoreToCount(k);
            if (writing) writeArm(c,t,still);
            else restArm(c);
            if(lift>0) waveArm(c,lift,h);
            else restRightPaw(c);
        }

        void tail(Canvas c,float t,float lift,boolean still) {
            // Plume root anchored, end follows the body on two slightly delayed arcs.
            float a=still?0f:sin(t*1.18f), b=still?0f:sin(t*1.18f-.67f);
            float tx=4.5f*b+1.9f*lift, ty=-5.0f*a-2.5f*lift;
            m(16,-15).c(31,-14,39,-15,44,-23)
                    .c(49+a,-30,43+b,-39,48+tx,-44+ty)
                    .q(55+tx,-52+ty,62+tx,-47+ty)
                    .q(67+tx,-46+ty,67+tx,-41+ty)
                    .q(61+tx,-44+ty,62+tx,-40+ty)
                    .c(70+tx,-29+ty,69+b,-17,59+b,-10)
                    .q(62+b,-8,62+b,-7).q(52,-5,48,-7)
                    .q(43,-3,35,-5).q(39,-2,38,-2)
                    .c(29,-1,20,-4,16,-7).q(12,-12,16,-15).z().shape(c,PLUME,1.9f);
            m(51+tx,-42+ty).q(56+tx,-48+ty,62+tx,-44+ty).q(58+tx,-44+ty,57+tx,-39+ty)
                    .q(63+tx,-42+ty,65+tx,-34+ty).q(59+tx,-38+ty,53+tx,-33+ty)
                    .q(53+tx,-36+ty,54+tx,-37+ty).q(50+tx,-36+ty,49+tx,-33+ty)
                    .q(48+tx,-39+ty,51+tx,-42+ty).z().flat(c,FUR);
            m(51+b,-15).q(56+b,-18,57+b,-22).line(c,0xffb6a78d,1.18f);
        }

        void head(Canvas c,float t,float h,boolean working,boolean still) {
            float blink=still?0:Math.max(Math.max(gate(t%12.7f,2.42f,.205f),
                    gate(t%12.7f,7.46f,.19f)),gate(t%12.7f,11.03f,.235f));
            float flick=still?0:gate(t%8.7f,5.71f,.35f);
            float hello=gesture(h);
            float e=-3.3f*flick+1.6f*hello, back=1.15f*flick-2.1f*hello;
            // One continuous contour through the two ears and three differently sized cheek tufts.
            m(-28,-12).c(-30,-18,-31+e,-29,-28+e,-32)
                    .q(-26+e,-35,-14,-22).q(-8,-25,-3,-24)
                    .q(-1,-28,2,-27).q(2,-25,4,-24)
                    .q(10,-28,12,-26).q(12,-24,12,-23)
                    .q(16,-22,19,-20).q(27+back,-31,31+back,-29)
                    .q(35+back,-27,32,-12).q(31,-7,32,-5)
                    .q(33,1,36,4).q(37,6,32,7)
                    .q(36,12,35,13).q(32,15,28,13)
                    .q(28,19,26,19).q(24,20,21,18)
                    .c(14,25,5,26,-6,24).q(-15,23,-21,19)
                    .q(-25,21,-26,18).q(-27,17,-26,15)
                    .q(-33,17,-34,14).q(-34,12,-31,9)
                    .q(-37,9,-36,6).q(-33,3,-32,0).q(-31,-7,-28,-12).z().shape(c,FUR,1.95f);
            // A single darker folded ear, a shorter asymmetric terracotta ear.
            m(-26,-17).q(-28+e,-26,-26.5f+e,-29).q(-22+e,-26,-18,-21)
                    .q(-23,-20,-26,-17).z().flat(c,EAR);
            m(22,-19).q(27+back,-25,29+back,-25).q(30+back,-21,28.4f,-16)
                    .q(25,-18,22,-19).z().flat(c,EAR);
            m(24,10).q(26,11,28,8.7f).line(c,0xffd8c6a8,1.2f);
            m(-29,11).q(-25,10,-24,10.7f).line(c,0xffd8c6a8,1.15f);
            // A little cream forelock that does not change into a mood-dependent expression.
            m(6,-20).q(3,-18,3,-16).line(c,0xffd7c4a5,1.1f);
            m(9,-19).q(8,-17,8,-16).line(c,0xffd7c4a5,1.1f);
            float gaze=working?1.25f*(1f-hello):0f, left=working?-1.25f*(1f-hello):0;
            eye(c,-15.7f+left,-1.8f+gaze,blink);
            eye(c,7.1f+left,-1.3f+gaze,blink);
            m(-6.8f,3.0f).q(-6.2f,1.7f,-3.1f,2.2f).q(-1.2f,2.4f,-2.1f,3.8f)
                    .q(-3.8f,5.9f,-4.8f,5.4f).q(-6.9f,4.0f,-6.8f,3.0f).z().flat(c,NOSE);
            m(-4.4f,5.25f).q(-4.5f,8.9f,-7.9f,7.7f).line(c,INK,1.15f);
            m(-4.35f,5.25f).q(-3.5f,8.6f,-.3f,7.4f).line(c,INK,1.15f);
            // Short whiskers leave the eyes legible at notification-preview sizes.
            m(-23.7f,4.7f).q(-27,4.5f,-30,3.9f).line(c,0xffac967f,1f);
            m(17.4f,6.8f).q(21,6.4f,24.2f,5.4f).line(c,0xffac967f,1f);
        }
        void eye(Canvas c,float x,float y,float blink){
            if(blink>.80f) m(x-2,y+.4f).q(x,y+1.3f,x+2,y+.25f).line(c,EYE,1.45f);
            else oval(c,EYE,x,y+blink*.6f,1.62f+blink*.4f,2.32f*(1f-blink)+.32f);
        }
        void writeArm(Canvas c,float t,boolean still) {
            // Two groups of cursive strokes, a pen-lift, and an eased return before the next line.
            float ph=still?0.85f:t%3.12f;
            float forward=ease(ph/1.87f), reset=ease((ph-2.36f)/.65f), px=-49+8.5f*(forward-reset);
            float nibLift=gate(ph,1.84f,1.16f);
            float stroke=sin(TAU*ph*2.1f)*.85f*(1f-ease((ph-1.64f)/.2f));
            float py=-22f-4.8f*nibLift+stroke;
            // The pen is rigid; paw and elbow share its contact point.
            int s=c.save();c.translate(px,py);
            c.rotate(-2+3.6f*stroke-7*nibLift);
            m(0,0).l(1,-5.4f).l(14.2f,-28.3f).q(15.3f,-30.1f,17.4f,-28.6f)
                    .q(18.4f,-27.8f,17.7f,-26.7f).l(4.6f,-3.9f).z().shape(c,WOOD,1.28f);
            m(0,0).l(1.2f,-3.6f).l(2.9f,-2.4f).z().flat(c,LEAD);
            m(14.4f,-26.9f).l(17.2f,-25.2f).line(c,0xff936d56,1.18f);
            c.restoreToCount(s);
            float wx=px+9.8f,wy=py-15.5f;
            m(-17,-43).q(-20,-43,wx+8,wy-2).q(wx+4,wy-6,wx,wy-4)
                    .q(wx-5,wy-4,wx-5.8f,wy-.6f).q(wx-8,wy+2,wx-5,wy+4)
                    .q(wx-3,wy+7,wx+1,wy+5).c(wx+7,wy+9,-15,-33,-11,-36);
            // Only the shoulder edge stays open, so this reads as a limb, not a detached sleeve.
            path.close();flat(c,FUR);
            m(-18,-43).q(-21,-43,wx+8,wy-2).q(wx+4,wy-6,wx,wy-4)
                    .q(wx-5,wy-4,wx-5.8f,wy-.6f).q(wx-8,wy+2,wx-5,wy+4)
                    .q(wx-3,wy+7,wx+1,wy+5).c(wx+7,wy+9,-15,-33,-11,-36).line(c,INK,1.62f);
            m(wx-4,wy+3.5f).q(wx-3,wy+1.5f,wx-1,wy+1.4f).line(c,0xffbaa38d,1.05f);
        }
        void restArm(Canvas c) {
            m(-15,-42).c(-18,-41,-23,-35,-25,-32).q(-29,-27,-25,-25)
                    .q(-21,-22,-17,-26).q(-10,-32,-8,-35);
            path.close();flat(c,FUR);
            m(-15,-42).c(-18,-41,-23,-35,-25,-32).q(-29,-27,-25,-25)
                    .q(-21,-22,-17,-26).q(-10,-32,-8,-35).line(c,INK,1.65f);
        }
        void restRightPaw(Canvas c) {
            m(15,-40).q(10,-36,9,-31).q(8,-27,11,-26).q(14,-24,17,-28)
                    .q(20,-32,21,-36).line(c,INK,1.45f);
            m(10,-27.7f).q(11,-29.7f,12.7f,-30).line(c,0xffbaa38d,1.0f);
        }
        void waveArm(Canvas c,float lift,float h) {
            float sway=sin((h-.18f)*TAU*1.95f)*lift;
            float x=12+22*lift+3.4f*sway,y=-27-33*lift;
            m(14,-40).q(21,-44,x-5,y+4).q(x-9,y-1,x-5,y-5)
                    .q(x-2,y-9,x+1,y-7).q(x+5,y-8,x+6,y-4)
                    .q(x+10,y-1,x+6,y+4).q(x+6,y+9,21,-34);
            path.close();flat(c,FUR);
            m(14,-40).q(21,-44,x-5,y+4).q(x-9,y-1,x-5,y-5)
                    .q(x-2,y-9,x+1,y-7).q(x+5,y-8,x+6,y-4)
                    .q(x+10,y-1,x+6,y+4).q(x+6,y+9,21,-34).line(c,INK,1.65f);
            if(lift>.37f) {
                oval(c,EAR,x+.3f,y+1.2f,2.4f,2.05f);
                oval(c,EAR,x-2.9f,y-2.2f,1.02f,1.08f);
                oval(c,EAR,x+.5f,y-3.3f,1.02f,1.12f);
                oval(c,EAR,x+3.8f,y-2.3f,.91f,1.0f);
            }
        }
    }
}
