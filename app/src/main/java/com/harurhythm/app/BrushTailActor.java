package com.harurhythm.app;

/**
 * A fixed-camera sprite actor. The phase of a walking cycle is a function of distance
 * travelled on the path, not display frame rate. Every other clip has a fixed world-space
 * ground anchor. No store, wall clock, user score or medication event enters this layer.
 */
final class BrushTailActor {
    private BrushTailActor() {}
    static final int STAND=0, WALK_FIRST=1, WALK_COUNT=8, SNIFF=9, SLEEP=10, SIT=11;
    static final float PERIOD=21f, HERO_SIZE=57f, WALK_SECS=1.95f;

    /** Mutable output owned by its View, never shared between actors or frames. */
    static final class Pose {
        float x,y,width; boolean facesLeft; int cel;
    }
    private static float frac(float x) { return x-(float)Math.floor(x); }
    private static float safe(float x){return Float.isFinite(x)&&x>0?x:0;}
    private static float easeEdge(float u){
        // Smooth velocity at the two contacts, but keep the main part of the stroll linear.
        float edge=.16f;
        if(u<edge)return u*u/(2*edge*(1-edge));
        if(u>1-edge){float v=1-u;return 1-v*v/(2*edge*(1-edge));}
        return (u-edge*.5f)/(1-edge);
    }
    static void sample(Pose out,int resident,float seconds,boolean reduced){
        int r=Math.max(0,Math.min(2,resident));
        float t=(safe(seconds)+(r==1?10.7f:r==2?4.8f:0))%PERIOD;
        float left=r==0?157:r==1?201:79, right=r==0?206:r==1?226:101;
        float bottom=r==0?260:r==1?337:346, rise=r==0?3f:1f;
        out.width=r==0?HERO_SIZE:r==1?33:31;
        if(reduced){
            out.x=left;out.y=bottom;out.facesLeft=false;
            out.cel=r==0?STAND:r==1?SIT:SLEEP;
            return;
        }
        boolean outward=t>=1f&&t<1f+WALK_SECS, returning=t>=8f&&t<8f+WALK_SECS;
        float u=outward?(t-1f)/WALK_SECS:returning?(t-8f)/WALK_SECS:0;
        float dist=outward||returning?easeEdge(u):0;
        float pos=outward?dist:returning?1-dist:(t>=1f+WALK_SECS&&t<8f?1:0);
        out.x=left+(right-left)*pos;out.y=bottom+rise*pos;
        out.facesLeft=returning||(t>=7.6f&&t<18.65f);
        if(outward||returning){
            // Calibrated from the packed B paw contacts at full resolution: about 18 atlas
            // px of ground per cel for this 256px cell, or 0.56 cell widths per cycle.
            // Both legs finish on a contact-family pose before settling at a landmark.
            float cycles=1.5f;
            out.cel=WALK_FIRST+Math.min(WALK_COUNT-1,(int)(frac(dist*cycles)*WALK_COUNT));
        }else if(t>=5.15f&&t<7.2f){
            out.cel=SNIFF;
        }else if(t>=7.2f&&t<7.6f){
            out.cel=SIT;
        }else if(t>=12.25f&&t<13.35f||t>=18.15f&&t<19.2f){
            out.cel=SIT;
        }else if(t>=13.35f&&t<18.15f){
            // Turning in for a nap isn't a reward; this little resident rests in every village.
            out.cel=SLEEP;
        }else {
            out.cel=STAND;
        }
    }
}
