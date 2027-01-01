package com.harurhythm.app;

import android.content.Context;
import android.graphics.*;
import android.util.Log;
import java.io.IOException;
import java.io.InputStream;

/** Density-neutral whole-character cels. All share the same foot-plane, preserve the
 * chosen face, and are never split into independently bobbing disconnected limbs. */
final class VillageCatRenderer {
    static final int CELL=256, GROUND=228, COLS=4;
    static final String BODY="cats/brush_tail_hd.webp",FACE="cats/brush_tail_portrait.png";
    private static final String[] PATHS={BODY,FACE};
    private static final int[] PAGE_WIDTH={1536,512},PAGE_HEIGHT={1152,256};
    private static final class Cache {
        final Bitmap[] page=new Bitmap[2],tile=new Bitmap[12];final boolean[] tried=new boolean[2];
        Bitmap closedStand;final Bitmap[] attention=new Bitmap[2];
        private Bitmap turnAtlas;private boolean turnTried;
        private final Bitmap[] turnFrames=new Bitmap[42];
        synchronized Bitmap page(Context c,int id){
            if(tried[id])return page[id];tried[id]=true;
            try(InputStream in=c.getAssets().open(PATHS[id])){
                BitmapFactory.Options o=new BitmapFactory.Options();o.inScaled=false;o.inPreferredConfig=Bitmap.Config.ARGB_8888;
                Bitmap b=BitmapFactory.decodeStream(in,null,o);
                if(b==null||b.getWidth()!=PAGE_WIDTH[id]||b.getHeight()!=PAGE_HEIGHT[id])throw new IOException("Unexpected packaged atlas size");
                b.setDensity(Bitmap.DENSITY_NONE);return page[id]=b;
            }catch(IOException e){Log.w("VillageArt","Could not load "+PATHS[id],e);return null;}
        }
        synchronized Bitmap tile(Context c,int id){
            if(tile[id]!=null)return tile[id];
            Bitmap b=page(c,0);if(b==null)return null;
            int side=384,col=id%4,row=id/4;
            Bitmap t=Bitmap.createBitmap(b,side*col,side*row,side,side);t.setDensity(Bitmap.DENSITY_NONE);
            return tile[id]=t;
        }
        /**
         * Whole-body attention cel from the approved standing painting and its own
         * open/closed portrait painting. Both arrived in the original Brush Tail art.
         * Pin the lower neck to standing coordinates and blend only fur across the
         * seam (never two heads/pairs of ears). Outside the head patch pixels are
         * unchanged, including the actual paws, coat and brush-shaped tail.
         */
        synchronized Bitmap attention(Context c,boolean blink){
            int slot=blink?1:0;if(attention[slot]!=null)return attention[slot];
            Bitmap body=tile(c,0),portrait=page(c,1);if(body==null||portrait==null)return null;
            final int size=384,left=200;
            Bitmap face=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(face);Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG);
            // Registered in original 384 px atlas coordinates, not at display size.
            // Neck, ear tips and coat colour follow the original standing model.
            canvas.drawBitmap(portrait,new Rect(slot*256,0,(slot+1)*256,256),new RectF(176,88,355,242),paint);
            int[] out=new int[size*size],src=new int[size*size];
            body.getPixels(out,0,size,0,0,size,size);face.getPixels(src,0,size,0,0,size,size);face.recycle();
            for(int y=0;y<197;y++){
                int row=y*size;
                int s0=left,s1=size-1,b0=left,b1=size-1;
                // Interpolate the narrow neck silhouette before blending the seam.
                // The whiskers/face remain untouched; only the neck is registered.
                float fit=BrushTailActing.ease(177,195,y);
                if(fit>0f){
                    while(s0<s1&&(src[row+s0]>>>24)<128)s0++;
                    while(s1>s0&&(src[row+s1]>>>24)<128)s1--;
                    while(b0<b1&&(out[row+b0]>>>24)<128)b0++;
                    while(b1>b0&&(out[row+b1]>>>24)<128)b1--;
                    if(s1<=s0||b1<=b0)fit=0;
                }
                float x0=s0+(b0-s0)*fit,x1=s1+(b1-s1)*fit;
                float keepBody=BrushTailActing.ease(185,197,y);
                for(int x=left;x<size;x++){
                    float sample=fit==0?x:s0+(x-x0)*(s1-s0)/Math.max(1,x1-x0);
                    int px=(int)Math.floor(sample);float f=sample-px;
                    int a=px>=0&&px<size?src[row+px]:0,b=px+1>=0&&px+1<size?src[row+px+1]:0;
                    out[row+x]=mix(mix(a,b,f),out[row+x],keepBody);
                }
            }
            Bitmap built=Bitmap.createBitmap(out,size,size,Bitmap.Config.ARGB_8888);
            built.setDensity(Bitmap.DENSITY_NONE);attention[slot]=built;return built;
        }
        // Interpolate premultiplied colours so translucent silhouette edges stay inked.
        private static int mix(int a,int b,float q){
            if(q<=0)return a;if(q>=1)return b;
            float aa=(a>>>24)*(1-q),bb=(b>>>24)*q,alpha=aa+bb;if(alpha<.5f)return 0;
            int r=Math.round((((a>>16)&255)*aa+((b>>16)&255)*bb)/alpha);
            int g=Math.round((((a>>8)&255)*aa+((b>>8)&255)*bb)/alpha);
            int v=Math.round(((a&255)*aa+(b&255)*bb)/alpha);
            return (Math.round(alpha)<<24)|(r<<16)|(g<<8)|v;
        }
        /** Reuse a single body texture for each contour-registered head sample.
         * Decode and prepare on scene construction, not in the first tap frame.
         * The compact atlas stores only the changed rectangle of the standing cel. */
        synchronized Bitmap turn(Context c,int n){
            n=Math.max(0,Math.min(41,n));
            if(n==0)return tile(c,0);
            if(turnFrames[n]!=null)return turnFrames[n];
            if(!turnTried){turnTried=true;
                try(InputStream in=c.getAssets().open("cats/brush_tail_turn.webp")){
                    BitmapFactory.Options o=new BitmapFactory.Options();o.inScaled=false;o.inPreferredConfig=Bitmap.Config.ARGB_8888;
                    Bitmap b=BitmapFactory.decodeStream(in,null,o);
                    if(b==null||b.getWidth()!=184*7||b.getHeight()!=129*6)throw new IOException("Unexpected registered head atlas size");
                    b.setDensity(Bitmap.DENSITY_NONE);turnAtlas=b;
                }catch(IOException e){Log.w("VillageArt","Could not load head turn",e);}
            }
            Bitmap body=tile(c,0);if(body==null||turnAtlas==null)return null;
            Bitmap out=body.copy(Bitmap.Config.ARGB_8888,true);out.setDensity(Bitmap.DENSITY_NONE);
            Canvas cv=new Canvas(out);Paint p=new Paint(Paint.FILTER_BITMAP_FLAG);p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC));
            int x=n%7*184,y=n/7*129;
            cv.drawBitmap(turnAtlas,new Rect(x,y,x+184,y+129),new Rect(200,68,384,197),p);
            turnFrames[n]=out;return out;
        }
        synchronized void warmTurn(Context c){
            // Small immutable cached cels, no per-frame raster allocation or decoding.
            // Prepare GPU texture uploads ahead of touch where the backend supports it.
            if(turnFrames[41]!=null)return;
            for(int i=1;i<42;i++){Bitmap b=turn(c,i);if(b!=null)b.prepareToDraw();}
            Bitmap stand=tile(c,0);if(stand!=null)stand.prepareToDraw();
        }
        synchronized Bitmap closed(Context c){
            if(closedStand!=null)return closedStand;Bitmap stand=tile(c,0);if(stand==null)return null;
            Bitmap b=stand.copy(Bitmap.Config.ARGB_8888,true);Canvas cv=new Canvas(b);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
            // Copy nearby cheek fur, not a second head; only the existing eye receives an eyelid.
            Path oval=new Path();oval.addOval(280,138,307,155,Path.Direction.CW);cv.save();cv.clipPath(oval);
            cv.drawBitmap(stand,new Rect(275,156,302,173),new RectF(280,138,307,155),p);cv.restore();
            p.setColor(0xff78573f);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);p.setStrokeCap(Paint.Cap.ROUND);
            Path eyelid=new Path();eyelid.moveTo(284,149);eyelid.quadTo(294,141,303,147);cv.drawPath(eyelid,p);
            closedStand=b;return b;
        }
    }
    private static final Cache CACHE=new Cache();
    private final Context app;private final Bitmap atlas;private final boolean face;
    private final Paint ink=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG);
    private final Rect source=new Rect();private final RectF dest=new RectF();
    private final BrushTailActing.Sample action=new BrushTailActing.Sample();
    private final float[] vertices=new float[BrushTailActing.COUNT*2];
    private VillageCatRenderer(Context c,boolean portrait){face=portrait;app=c.getApplicationContext();atlas=CACHE.page(app,portrait?1:0);if(!portrait&&atlas!=null)CACHE.warmTurn(app);}
    static VillageCatRenderer body(Context c){return new VillageCatRenderer(c,false);}
    static VillageCatRenderer portrait(Context c){return new VillageCatRenderer(c,true);}
    boolean ready(){return atlas!=null;}
    /** Action time is local seconds; stride is travelled screen pixels, not elapsed time. */
    void drawPose(Canvas c,float cx,float floor,float width,String name,float seconds,float stride,boolean left,boolean reduced){
        if(face||atlas==null||c==null||!(width>0)||!Float.isFinite(width))return;
        BrushTailActing.sample(action,name,seconds,stride,width,reduced);
        int logical=action.cel;
        float t=BrushTailActing.safe(seconds);
        float gaze=BrushTailActing.renderGaze(name,t,reduced);
        if(gaze>0f){
            boolean closed=BrushTailActing.gazeClosed(name,t,gaze,reduced);
            Bitmap art;
            if(reduced)art=CACHE.attention(app,true);
            else if(gaze>=1f)art=CACHE.turn(app,33+Math.round(8*BrushTailActing.renderBlink(name,t)));
            else art=CACHE.turn(app,Math.round(gaze*32));
            if(art==null)art=gaze>=.5f?CACHE.attention(app,closed):closed?CACHE.closed(app):CACHE.tile(app,0);
            if(art!=null){
                if(reduced){drawAttention(c,art,cx,floor,width,left);return;}
                int save=c.save();c.translate(cx,floor);c.scale((left?-1:1)*width/CELL,width/CELL);c.translate(-CELL*.5f,-GROUND);
                action.cel=0;action.paw=0;action.head*=.6f;action.roll*=.5f;
                action.yaw=0; // continuous registered head cels carry the turn; never jump yaw at 1/2.
                BrushTailActing.mesh(action,vertices);
                c.drawBitmapMesh(art,BrushTailActing.SEG,BrushTailActing.SEG,vertices,0,null,0,ink);
                c.restoreToCount(save);return;
            }
        }
        if(reduced){draw(c,cx,floor,width,logical,left);return;}
        if("riseNose".equals(name))t=Math.max(0,.68f-t);
        if("riseRest".equals(name))t=Math.max(0,1.15f-t);
        PaintedIdentity.Transition moving=null;float u=1;
        if(logical==BrushTailActing.LEAN||logical==BrushTailActing.LOW_NOSE||logical==BrushTailActing.SNIFF&&t<.65f||logical==0&&("sniff".equals(name)||"salmon".equals(name)||"chicken".equals(name)||"kibble".equals(name)||"noseTap".equals(name)||"riseNose".equals(name))){
            moving=PaintedIdentity.TO_SNIFF;u=BrushTailActing.ease(0,.60f,t);
        }else if(logical==BrushTailActing.SINK||logical==BrushTailActing.TUCK){moving=PaintedIdentity.TO_SIT;u=BrushTailActing.ease(.03f,.46f,t);}
        else if(logical==BrushTailActing.BOW||logical==BrushTailActing.LOAF){moving=PaintedIdentity.TO_REST;u=BrushTailActing.ease(.54f,.97f,t);}
        int save=c.save();c.translate(cx,floor);c.scale((left?-1:1)*width/CELL,width/CELL);c.translate(-CELL*.5f,-GROUND);
        if(moving!=null&&u>0&&u<1){
            // Each sample has exactly one rendered cat, never a doubled or faded-out
            // face. Move the outgoing/incoming artwork toward the same joint positions.
            boolean first=u<.5f;
            Bitmap art=CACHE.tile(app,first?moving.a:moving.b);
            PaintedIdentity.vertices(first?moving.forward:moving.reverse,first?u:1-u,vertices);
            if(art!=null)c.drawBitmapMesh(art,BrushTailActing.SEG,BrushTailActing.SEG,vertices,0,null,0,ink);
        }else{
            int painted=PaintedIdentity.source(logical);
            if(moving!=null)painted=u<=0?moving.a:moving.b;
            boolean greeting=logical==BrushTailActing.GREET||logical==BrushTailActing.BLINK;
            action.cel=painted;if(greeting){action.paw=0;action.head*=.6f;action.roll*=.5f;}
            Bitmap art=logical==BrushTailActing.BLINK?CACHE.closed(app):CACHE.tile(app,painted);
            if(art!=null){BrushTailActing.mesh(action,vertices);c.drawBitmapMesh(art,BrushTailActing.SEG,BrushTailActing.SEG,vertices,0,null,0,ink);}
        }
        c.restoreToCount(save);
    }
    private void drawAttention(Canvas c,Bitmap art,float cx,float floor,float width,boolean left){
        float top=floor-width*GROUND/CELL;dest.set(cx-width*.5f,top,cx+width*.5f,top+width);
        int save=c.save();if(left)c.scale(-1,1,cx,floor);c.drawBitmap(art,null,dest,ink);c.restoreToCount(save);
    }
    void draw(Canvas c,float cx,float floor,float width,int cel,boolean left){
        if(face||atlas==null||c==null||!(width>0)||!Float.isFinite(width))return;
        int logical=cel;cel=PaintedIdentity.source(cel);Bitmap art=atlas;
        if(logical==BrushTailActing.BLINK){art=CACHE.closed(app);source.set(0,0,384,384);}
        else {int side=384,x=(cel%COLS)*side,y=(cel/COLS)*side;source.set(x,y,x+side,y+side);}
        float top=floor-width*GROUND/CELL;dest.set(cx-width*.5f,top,cx+width*.5f,top+width);
        int save=c.save();if(left)c.scale(-1,1,cx,floor);
        c.drawBitmap(art,source,dest,ink);c.restoreToCount(save);
    }
    static int portraitCel(float seconds,boolean reduced){
        if(reduced||!Float.isFinite(seconds))return 0;float p=Math.max(0f,seconds)%4.25f;
        return p>=1.90f&&p<2.10f?1:0;
    }
    void drawPortrait(Canvas c,float x,float y,float width,float seconds,boolean reduced){
        if(!face||atlas==null||c==null||!(width>0)||!Float.isFinite(width))return;
        int i=portraitCel(seconds,reduced),g=4;source.set(i*CELL+g,g,(i+1)*CELL-g,CELL-g);
        dest.set(x-width*.5f,y-width*.5f,x+width*.5f,y+width*.5f);c.drawBitmap(atlas,source,dest,ink);
    }
}
