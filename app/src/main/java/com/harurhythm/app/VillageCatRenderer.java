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
        Bitmap closedStand;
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
    private VillageCatRenderer(Context c,boolean portrait){face=portrait;app=c.getApplicationContext();atlas=CACHE.page(app,portrait?1:0);}
    static VillageCatRenderer body(Context c){return new VillageCatRenderer(c,false);}
    static VillageCatRenderer portrait(Context c){return new VillageCatRenderer(c,true);}
    boolean ready(){return atlas!=null;}
    /** Action time is local seconds; stride is travelled screen pixels, not elapsed time. */
    void drawPose(Canvas c,float cx,float floor,float width,String name,float seconds,float stride,boolean left,boolean reduced){
        if(face||atlas==null||c==null||!(width>0)||!Float.isFinite(width))return;
        BrushTailActing.sample(action,name,seconds,stride,width,reduced);
        int logical=action.cel;
        if(reduced){draw(c,cx,floor,width,logical,left);return;}
        float t=BrushTailActing.safe(seconds);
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
