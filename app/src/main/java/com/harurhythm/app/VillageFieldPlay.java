package com.harurhythm.app;

import android.graphics.*;

/**
 * Small things that happen *in* the painting. Nothing here owns a Context, a preference,
 * a reward, a timer or a health field. Coordinates stay in the same world as the dry graph.
 */
final class VillageFieldPlay {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Path stroke=new Path();
    private final RectF rect=new RectF();
    private final int[] petals=new int[58*43];
    private Bitmap bloom;
    private boolean prepared;
    private static final float[] HOP={.07f,.42f,.70f,.91f};
    private float waterX,waterY,waterDX=1,waterDY,waterLength=1,waterAt=-30;
    private String moment="";
    private float momentAt=-30;
    private final float[] px=new float[8],py=new float[8],pa=new float[8],pt=new float[8];
    private int prints,head; private float lastTravel;
    VillageFieldPlay(){p.setStrokeCap(Paint.Cap.ROUND);}
    void reset(){waterAt=momentAt=-30;moment="";prints=head=0;lastTravel=0;}
    void event(String what,float time){moment=what;momentAt=time;}
    void cancel(){moment="";waterAt=-30;}
    private static final float[][] ANGLES={{-.70f,.71f},{.70f,.71f},{-.98f,.18f},{.98f,.18f},
        {-.23f,.97f},{.23f,.97f},{-.70f,-.71f},{.70f,-.71f},{0,-1}};
    private static boolean surface(VillageArt a,float x,float y){
        if(a.scene==null||x<.003f||x>.997f||y<.003f||y>.997f)return false;
        if(a.courtyard&&(x<.66f||y<.865f))return false;
        if(!a.courtyard&&a.theme==VillageTheme.A&&(x<.54f||y<.515f))return false;
        if(a.theme==VillageTheme.C&&(x<.586f||y<.404f||y>.875f))return false;
        int w=a.scene.getWidth(),h=a.scene.getHeight(),ix=(int)(w*x),iy=(int)(h*y);
        // Check the *painted* water. Small neighbouring samples admit white glints
        // without accepting blue roofs, grey paving, or the cream shore.
        int hits=0;
        for(int j=-1;j<=1;j++)for(int i=-1;i<=1;i++){
            int q=a.scene.getPixel(Math.max(0,Math.min(w-1,ix+i*3)),Math.max(0,Math.min(h-1,iy+j*3)));
            int r=Color.red(q),g=Color.green(q),b=Color.blue(q);
            boolean ok=a.courtyard?g-r>3&&b-r>1:
                a.theme==VillageTheme.A?g-r>22&&b-r>18:g-r>36&&b-g>12&&b-r>69;
            if(ok)hits++;
        }
        return hits>=3;
    }
    static VillageMap.Wisp waterAt(VillageArt art,float x,float y){
        return surface(art,x,y)?new VillageMap.Wisp("ripple",x,y):null;
    }
    void skip(VillageArt art,float x,float y,float now){
        waterX=x;waterY=y;waterAt=now;moment="";int best=-1;
        // Choose a short run along the waterway from the actual tap, instead of
        // emitting the rings on the nearest distant landmark (or on the bank).
        for(float[] d:ANGLES){
            int n=0;for(int k=1;k<=8;k++){
                if(!surface(art,x+k*d[0]*.011f,y+k*d[1]*.011f/art.game.aspect))break;
                n=k;
            }
            if(n>best){waterDX=d[0];waterDY=d[1];best=n;}
            if(n==8)break;
        }
        waterLength=Math.max(.13f,best/8f);
    }
    boolean waterAlive(float now){return now>=waterAt&&now-waterAt<2.25f;}
    static VillageMap.Wisp nearestWater(VillageMap m,float x,float y,boolean requireHit){
        VillageMap.Wisp nearest=null;float best=Float.MAX_VALUE;
        for(VillageMap.Wisp a:m.ambient)if("ripple".equals(a.type)){
            float dx=x-a.x,dy=(y-a.y)*m.aspect,dist=dx*dx+dy*dy;
            if((!requireHit||dist<.082f*.082f)&&dist<best){best=dist;nearest=a;}
        }
        return nearest;
    }
    void step(VillageWalk cat,float fromX,float fromY,VillageMap m,float now){
        float d=cat.travel-lastTravel;
        if(d<.042f*m.scale(cat.y)||Math.abs(cat.x-fromX)+Math.abs(cat.y-fromY)<.000005f)return;
        lastTravel=cat.travel;
        float dx=cat.x-fromX,dy=(cat.y-fromY)*m.aspect,len=(float)Math.hypot(dx,dy);
        float side=(head%2==0?1:-1)*.008f*m.scale(cat.y);
        int i=head++%px.length;prints=Math.min(prints+1,px.length);
        px[i]=cat.x-dy/len*side;py[i]=cat.y+dx/len*side/m.aspect;
        pa[i]=(float)Math.toDegrees(Math.atan2(dy,dx))+90;pt[i]=now;
    }
    void tracks(Canvas c,VillageCamera cam,float now,boolean still,float density){
        if(still)return;
        for(int i=0;i<prints;i++){
            float life=1-(now-pt[i])/1.65f;if(life<=0||life>1)continue;
            int z=c.save();c.translate(cam.x(px[i]),cam.y(py[i]));c.rotate(pa[i]);
            float s=Math.min(2.75f*density,Math.max(1.15f*density,cam.world.width()*.0041f));
            c.scale(s,s);p.setStyle(Paint.Style.FILL);p.setColor(0xff665844);p.setAlpha((int)(72*life));
            c.drawOval(-.75f,-.23f,.75f,.65f,p);
            c.drawOval(-.85f,-.84f,-.28f,-.30f,p);c.drawOval(-.25f,-1.02f,.28f,-.48f,p);c.drawOval(.30f,-.82f,.86f,-.28f,p);c.restoreToCount(z);
        }
        p.setAlpha(255);
    }
    void water(Canvas c,VillageCamera camera,float time,boolean still,float density){
        if(!waterAlive(time))return;
        float t=still?.98f:time-waterAt,W=camera.world.width(),cx=camera.x(waterX),cy=camera.y(waterY);
        float size=Math.min(63*density,W*.11f),sx=cx,sy=cy,run=size*waterLength;
        // Three little kisses on the surface, then a widening ring. Elbows and controls never move.
        for(int i=0;i<HOP.length;i++){
            float f=(t-HOP[i])/(.76f+i*.14f);if(f<0||f>=1)continue;
            float x=sx+waterDX*run*(i*.254f),y=sy+waterDY*run*(i*.254f);
            float r=size*(.052f+(.12f+.035f*i)*f);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(density*.78f,size*.017f));
            p.setColor(0xfff7faf0);p.setAlpha((int)(208*(1-f)));
            c.drawArc(x-r,y-r*.34f,x+r,y+r*.34f,7,155,false,p);
            c.drawArc(x-r*.91f,y-r*.31f,x+r*.91f,y+r*.31f,195,129,false,p);
        }
        if(!still&&t<HOP[3]){
            int i=t<HOP[1]?0:t<HOP[2]?1:2;float span=HOP[i+1]-HOP[i];
            float f=Math.max(0,Math.min(1,(t-HOP[i])/span));
            float x=sx+waterDX*run*(i+f)*.254f,y=sy+waterDY*run*(i+f)*.254f-(float)Math.sin(f*Math.PI)*size*(.24f-i*.064f);
            p.setStyle(Paint.Style.FILL);p.setColor(0xff67665a);c.drawOval(x-size*.042f,y-size*.020f,x+size*.042f,y+size*.020f,p);
            p.setColor(0xffeddcc0);c.drawLine(x-size*.020f,y-size*.012f,x+size*.018f,y-size*.014f,p);
        }
        p.setStyle(Paint.Style.FILL);p.setAlpha(255);
    }
    private void prepareFlower(Bitmap original){
        if(prepared)return;prepared=true;
        // Isolate the original daisy from directly below the original tea table.
        // Chroma soft-matte keeps its watercolour tooth, not the square of grass behind it.
        if(original==null||original.getWidth()!=780||original.getHeight()!=1118)return;
        int w=58,h=43;original.getPixels(petals,0,w,128,740,w,h);
        for(int y=0,i=0;y<h;y++)for(int x=0;x<w;x++,i++){
            int rgb=petals[i],r=Color.red(rgb),g=Color.green(rgb),b=Color.blue(rgb);
            float u=(x-28)/28.5f,v=(y-21.5f)/21f,rr=u*u+v*v;
            // Core is ochre; cream petals are distinguished from the olive-green paper.
            float core=Math.max(0,Math.min(1,(.145f-rr)*30));
            float petalsOnly=Math.min((r-g-3)/12f,(b-113)/40f);
            float keep=Math.min(1,Math.max(0,Math.max(core,petalsOnly)))*Math.min(1,Math.max(0,(1.02f-rr)*13));
            petals[i]=(Math.round(255*keep)<<24)|(rgb&0xffffff);
        }
        bloom=Bitmap.createBitmap(petals,w,h,Bitmap.Config.ARGB_8888);bloom.setDensity(Bitmap.DENSITY_NONE);
    }
    private void stem(Canvas c,float mouthX,float mouthY,float flowerX,float flowerY,float size){
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.1f);p.setColor(0xff777c45);stroke.rewind();
        stroke.moveTo(mouthX,mouthY);stroke.quadTo(mouthX+2,flowerY+8,flowerX,flowerY+2);c.drawPath(stroke,p);
        p.setStyle(Paint.Style.FILL);p.setColor(0xffffffff);
        rect.set(flowerX-size*.5f,flowerY-size*.37f,flowerX+size*.5f,flowerY+size*.37f);
        if(bloom!=null)c.drawBitmap(bloom,null,rect,p);
    }
    void courtyard(Canvas c,VillageArt art,VillageCamera cam,int stage,float now,boolean still){
        if(!art.courtyard)return;
        int z=c.save();c.translate(cam.world.left,cam.world.top);c.scale(cam.world.width()/780f,cam.world.height()/1118f);
        if(stage>=2){
            prepareFlower(art.scene);
            // Wildflowers from the meadow, in the cup that was already on this table.
            float sway=still?0:(float)Math.sin(now*.96f)*.55f;
            if(stage>=3)stem(c,129,650,144+sway,616,30);
            if(stage>=4)stem(c,128,650,111-sway,625,25);
            stem(c,128,650,125+sway,608,37);
        }
        float elapsed=now-momentAt;
        if(elapsed>=0&&elapsed<4.8f){
            float fade=still?.85f:Math.min(1,elapsed*5+.18f)*Math.min(1,(4.8f-elapsed)*1.4f);
            if("starter".equals(moment)){
                // Raise the light in the existing lantern paper, not over the whole illustration.
                float x=314,y=398;
                p.setStyle(Paint.Style.FILL);p.setColor(0xffffcc71);
                for(int i=7;i>=1;i--){p.setAlpha((int)(fade*(9-i)*1.65f));c.drawOval(x-i*6,y-i*6,x+i*6,y+i*6,p);}
                p.setColor(0xffffe5a1);p.setAlpha((int)(110*fade));c.drawRoundRect(307,377,315,412,2,2,p);c.drawRoundRect(320,374,331,408,2,2,p);
            }else if("tea_table".equals(moment)){
                for(int i=0;i<3;i++){
                    float f=still?.55f:VillageAtmosphere.frac(elapsed*.49f+i*.34f),x=190+(i-1)*7,y=639-32*f;
                    float a=(float)Math.sin(f*Math.PI)*fade;
                    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.65f);p.setColor(0xfffff5dc);p.setAlpha((int)(190*a));
                    stroke.rewind();stroke.moveTo(x,y);stroke.cubicTo(x-14,y-7,x+9,y-14,x-2,y-25);c.drawPath(stroke,p);
                }
            }
        }
        p.setAlpha(255);p.setStyle(Paint.Style.FILL);c.restoreToCount(z);
    }
}
