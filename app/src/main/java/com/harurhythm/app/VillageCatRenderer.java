package com.harurhythm.app;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/**
 * A small, four-footed orchard mouser. Coordinates are planted at the middle of the
 * paws, facing right. A caller may mirror its canvas for a leftward journey.
 * Motion is a function of scene time only, never of a person's scores or medication.
 */
final class VillageCatRenderer {
    private VillageCatRenderer() {}
    private static final float TAU = 6.2831853f;
    private static final int INK=0xff604f49, EYE=0xff403a38, EAR=0xffe5a9a0;
    // Coat, sun-warmed shadow, markings. One identifying spot crosses the left ear.
    private static final int[][] COATS = {
        {0xffffefd7,0xffd8c5aa,0xffce916d},
        {0xffdedee6,0xffb9b7c5,0xff92919f},
        {0xffedbd89,0xffc09b7d,0xffad714e}
    };
    private static final class Pen {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path=new Path();
        Pen(){p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
        Path start(float x,float y){path.rewind();path.moveTo(x,y);return path;}
        void fill(Canvas c,int color){
            p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawPath(path,p);
        }
        void line(Canvas c,int color,float width){
            p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);c.drawPath(path,p);
        }
        void shape(Canvas c,int color,float width){path.close();fill(c,color);line(c,INK,width);}
        void dot(Canvas c,int color,float x,float y,float rx,float ry){
            p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawOval(x-rx,y-ry,x+rx,y+ry,p);
        }
    }
    private static final ThreadLocal<Pen> PENS = new ThreadLocal<Pen>(){
        @Override protected Pen initialValue(){return new Pen();}
    };
    private static float sin(float x){return (float)Math.sin(x);}
    private static float smooth(float x){x=Math.max(0,Math.min(1,x));return x*x*(3-2*x);}
    private static float nap(float t){
        float cycle=t%27f;return smooth((cycle-16f)/1.7f)*(1f-smooth((cycle-23f)/1.5f));
    }
    // A sparrow catches the near ear briefly. Only the pinna moves, not the entire head.
    private static float listen(float t){
        float phase=t%13.2f;
        return smooth((phase-5.6f)/.25f)*(1-smooth((phase-6.0f)/.5f));
    }
    private static float blink(float t){
        float pulse=Math.abs((t+.2f)%4.47f-3.1f);
        return 1f-smooth((pulse-.045f)/.09f);
    }
    // Offset along ground and lift of one short paw. Planted half of the stride stays down.
    private static float stride(float phase){return sin(phase)*3.25f;}
    private static float lift(float phase){return Math.max(0, sin(phase+1.5707963f))*3.4f;}
    static void draw(Canvas c,Paint ignored,float cx,float groundY,float size,float elapsed,
                     int variation,boolean moving,boolean reducedMotion){
        if(c==null || !(size>0) || !Float.isFinite(size))return;
        float t=reducedMotion||!Float.isFinite(elapsed)?0:Math.max(0,elapsed);
        int[] coat=COATS[Math.floorMod(variation,COATS.length)];
        boolean walk=moving&&!reducedMotion;
        float offset=(Math.floorMod(variation,3))*1.9f;
        float sleep=walk||reducedMotion?0:nap(t+offset);
        float step=TAU*((t%1.12f)/1.12f);
        float breath=reducedMotion?0:.68f*sin(t*2.1f+offset);
        float rock=walk?.60f*sin(2*step):0;
        float bob=breath+rock+sleep*6.2f;
        float flick=reducedMotion?0:sin(t*1.7f+offset)*(walk?2.1f:1.7f);
        Pen pen=PENS.get();
        int save=c.save(); c.translate(cx,groundY);c.scale(size/100f,size/100f);

        // The tail rises out of the rear hip and is always behind it. A single rounded tip.
        Path p=pen.start(-24,-14+bob);
        p.cubicTo(-38,-12+bob,-50+flick,-18,-48+flick,-30-sleep);
        p.cubicTo(-47+flick,-37-sleep,-41+flick,-36,-40+flick,-30);
        p.cubicTo(-38,-23,-33,-24+bob,-26,-26+bob);
        p.quadTo(-19,-21+bob,-24,-14+bob);pen.shape(c,coat[2],1.65f);
        p=pen.start(-45+flick,-32);p.quadTo(-43+flick,-32,-42+flick,-30);pen.line(c,coat[0],1.8f);

        float hr=walk?stride(step):0, hrl=walk?lift(step):0;
        float fr=walk?stride(step+3.6f):0, frl=walk?lift(step+3.6f):0;
        farPaw(c,pen,coat[1],-13,bob,walk?stride(step+3.14f):0,walk?lift(step+3.14f):0);
        // The far foreleg lives under the chest. In particular its upper segment
        // cannot project out from under the muzzle like a fifth dangling limb.
        farPaw(c,pen,coat[1],17,bob,walk?stride(step+.46f):0,walk?lift(step+.46f):0);

        // Rump, near hind leg, belly and near foreleg form ONE outline. No pasted-on feet.
        p=pen.start(23,-31+bob);p.cubicTo(16,-40+bob,4,-42+bob,-9,-41+bob);
        p.cubicTo(-22,-41+bob,-34,-35+bob,-35,-22+bob);
        p.cubicTo(-36,-15+bob,-33,-9+bob,-29+hr,-6-hrl);
        p.quadTo(-30+hr,-1.2f-hrl,-26+hr,-1.1f-hrl);
        p.quadTo(-20+hr,0-hrl,-17.8f+hr,-2.1f-hrl);
        p.quadTo(-16.4f+hr,-3.8f-hrl,-17+hr,-5.1f-hrl);
        p.quadTo(-19+hr,-7.4f-hrl,-15+hr*.4f,-8.8f+bob);
        p.cubicTo(-8,-7.2f+bob,3,-6.8f+bob,11,-9.1f+bob);
        p.quadTo(12+fr,-7.0f-frl,12.3f+fr,-4-frl);
        p.quadTo(11.6f+fr,-1.5f-frl,15.3f+fr,-1.0f-frl);
        p.quadTo(22+fr,-.3f-frl,23.6f+fr,-2.4f-frl);
        p.quadTo(24.3f+fr,-4.5f-frl,22+fr,-5.8f-frl);
        p.quadTo(19+fr*.4f,-8+bob,23,-15+bob);
        p.quadTo(33,-23+bob,23,-31+bob);pen.shape(c,coat[0],1.7f);

        // Two small saddle markings, not a tattoo of stripes drawn over the contour.
        p=pen.start(-25.5f,-33.5f+bob);p.quadTo(-22,-35.4f+bob,-20,-35.7f+bob);
        p.quadTo(-19.1f,-31.2f+bob,-22.8f,-28.0f+bob);p.quadTo(-24.6f,-27.7f+bob,-24.4f,-29.6f+bob);
        p.quadTo(-24.4f,-32.3f+bob,-25.5f,-33.5f+bob);p.close();pen.fill(c,coat[2]);
        p=pen.start(-17.3f,-36.8f+bob);p.quadTo(-15.2f,-37.5f+bob,-13.1f,-37.8f+bob);
        p.quadTo(-13.4f,-34.2f+bob,-15.3f,-32.4f+bob);
        p.quadTo(-17.1f,-31.3f+bob,-16.8f,-34.0f+bob);p.close();pen.fill(c,coat[2]);

        float glance=reducedMotion?0:(smooth(((t+offset)%11f-5.6f)/.65f)*
            (1-smooth(((t+offset)%11f-7.6f)/.7f)));
        float hX=25f+(walk?.65f*sin(step):0)-sleep*3.1f;
        float hY=-34.5f+bob+sleep*6.7f+(walk?.45f*sin(step-.6f):0);
        int head=c.save();c.translate(hX,hY);
        drawHead(c,pen,coat,Math.max(sleep,reducedMotion?0:blink(t+offset)),glance,
            walk||reducedMotion?0:listen(t+offset)*(1-sleep));
        c.restoreToCount(head);c.restoreToCount(save);
    }
    private static void farPaw(Canvas c,Pen pen,int color,float x,float bob,float dx,float up){
        Path p=pen.start(x-6,-19+bob);
        p.quadTo(x+5,-17+bob,x+2+dx,-7.5f-up);
        p.quadTo(x+5+dx,-5.4f-up,x+3.4f+dx,-3.4f-up);
        p.quadTo(x+1+dx,-2.0f-up,x-4.8f+dx,-3.5f-up);
        p.quadTo(x-6+dx,-4.5f-up,x-6.3f+dx,-6.7f-up);
        p.quadTo(x-7,-12+bob,x-6,-19+bob);pen.shape(c,color,1.35f);
    }
    // A low broad face, not a detached bobblehead. The back ear is smaller in perspective.
    private static void drawHead(Canvas c,Pen pen,int[] coat,float closed,float glance,float listen){
        float earX=-3.9f*listen,earY=3.0f*listen;
        Path p=pen.start(-16,-6);p.quadTo(-20+earX*.6f,-14,-19+earX,-23+earY);
        p.quadTo(-18.5f+earX,-26+earY,-16+earX,-24.8f+earY);p.quadTo(-10,-22,-5.9f,-17.8f);
        p.quadTo(.6f,-19.6f,5.3f,-17.8f);p.quadTo(10.8f,-24.5f,15.4f,-25.9f);
        p.quadTo(18,-26.4f,18.5f,-23.3f);p.quadTo(20,-18,18.0f,-10.7f);
        p.quadTo(22.8f,-4.6f,22.5f,.8f);p.quadTo(22.8f,5.6f,19.3f,7.7f);
        p.quadTo(15.8f,13.0f,7.6f,14.0f);p.quadTo(-2.5f,16.1f,-11.8f,10.2f);
        p.quadTo(-18,6.1f,-19,1.0f);p.quadTo(-20.2f,-3.3f,-16,-6);pen.shape(c,coat[0],1.7f);
        p=pen.start(-17.4f+earX,-22.9f+earY);p.quadTo(-13+earX*.45f,-21.8f+earY*.45f,-7.1f,-16.4f);
        p.quadTo(-5.4f,-13.7f,-8.2f,-11.7f);p.quadTo(-12.5f,-9.3f,-15.8f,-6.1f);
        p.quadTo(-13.7f,-10.1f,-16,-13.2f);p.quadTo(-18+earX*.55f,-18.2f+earY*.45f,-17.4f+earX,-22.9f+earY);p.close();pen.fill(c,coat[2]);
        p=pen.start(11.4f,-17.2f);p.quadTo(13.6f,-21.2f,16,-22f);
        p.quadTo(17.2f,-18.3f,16.4f,-14.6f);p.close();pen.fill(c,EAR);
        // Cheek shifts slightly when the resident looks up; body scale never changes.
        float turn=glance*1.25f;
        eye(c,pen,-.7f-turn,-3.2f,1.55f,closed);
        eye(c,pen,14.3f-turn*.57f,-3.8f,1.25f,closed);
        float nose=9.5f-turn;
        p=pen.start(nose-1.5f,.3f);p.quadTo(nose,.05f,nose+1.5f,.2f);
        p.quadTo(nose+1.8f,1.1f,nose+.3f,2.1f);p.quadTo(nose-.25f,2.4f,nose-1.45f,.95f);
        p.close();pen.fill(c,INK);
        p=pen.start(-8.3f,2.1f);p.quadTo(-11,1.5f,-13.5f,1.9f);pen.line(c,INK,.9f);
        p=pen.start(-8.2f,4.3f);p.quadTo(-10.5f,4.8f,-12.1f,5.8f);pen.line(c,INK,.85f);
    }
    private static void eye(Canvas c,Pen pen,float x,float y,float w,float closed){
        if(closed<.82f)pen.dot(c,EYE,x,y,w,Math.max(.48f,2.2f*(1-closed)));
        else {Path p=pen.start(x-w-.5f,y+.1f);p.quadTo(x,y+1.5f,x+w+.5f,y-.1f);pen.line(c,EYE,1.2f);}
    }
    /** Same original resident, drawn as a readable close-up for the stamp and notification. */
    static void drawPortrait(Canvas c,Paint ignored,float cx,float cy,float size,float elapsed,boolean reducedMotion){
        if(c==null || !(size>0) || !Float.isFinite(size))return;
        float t=reducedMotion||!Float.isFinite(elapsed)?0:Math.max(0,elapsed);
        int save=c.save();c.translate(cx-size*.022f,cy+size*.09f);
        c.scale(size/55f,size/55f);
        // The stamp does not bob as a whole. A gentle gaze shift lives inside its face.
        float glance=reducedMotion?0:.32f*(1f-(float)Math.cos(t*.99f));
        drawHead(c,PENS.get(),COATS[0],reducedMotion?0:blink(t),glance,reducedMotion?0:listen(t));
        c.restoreToCount(save);
    }
}
