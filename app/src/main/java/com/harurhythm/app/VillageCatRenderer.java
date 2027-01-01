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
    private static final String[] PATHS={BODY,FACE,"cats/brush_greeting.webp","cats/brush_breakdowns.webp","cats/brush_greeting_blink.webp"};
    private static final int[] PAGE_WIDTH={1536,512,512,2304,512},PAGE_HEIGHT={1152,256,512,384,512};
    private static final class Cache {
        final Bitmap[] page=new Bitmap[5],tile=new Bitmap[20];final boolean[] tried=new boolean[5];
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
            int p=id<=11?0:id==12?2:id==16?4:3;Bitmap b=page(c,p);if(b==null)return null;
            int side=p==0||p==3?384:512;
            int col=p==0?id%4:p==3?(id<=15?id-13:id-14):0, row=p==0?id/4:0;
            Bitmap t=Bitmap.createBitmap(b,side*col,side*row,side,side);t.setDensity(Bitmap.DENSITY_NONE);
            return tile[id]=t;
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
        if(reduced){draw(c,cx,floor,width,action.cel,left);return;}
        Bitmap art=CACHE.tile(app,action.cel);
        if(art==null){draw(c,cx,floor,width,0,left);return;}
        BrushTailActing.mesh(action,vertices);
        int save=c.save();
        c.translate(cx,floor);c.scale((left?-1:1)*width/CELL,width/CELL);
        c.translate(-CELL*.5f,-GROUND);
        c.drawBitmapMesh(art,BrushTailActing.SEG,BrushTailActing.SEG,vertices,0,null,0,ink);
        c.restoreToCount(save);
    }
    // The balloon follows the top/front of the registered *painted head*, not the
    // empty top of a 256x256 transparent atlas cell or the raised tail behind it.
    // Anchors measured from the alpha contours of the original 20 cels (normalised).
    private static final float[] FACE_X={.714f,.770f,.768f,.769f,.773f,.773f,.769f,.768f,.771f,.677f,
        .626f,.607f,.620f,.623f,.645f,.731f,.620f,.722f,.607f,.637f};
    private static final float[] EAR_Y={.299f,.354f,.354f,.354f,.357f,.352f,.354f,.355f,.357f,.544f,
        .576f,.273f,.240f,.336f,.471f,.396f,.240f,.492f,.326f,.417f};
    void paintedHead(PointF out,float cx,float floor,float width,boolean left){
        int i=Math.max(0,Math.min(19,action.cel));
        out.set(cx+(left?-1:1)*(FACE_X[i]-.5f)*width,floor+(EAR_Y[i]-GROUND/(float)CELL)*width);
    }
    void draw(Canvas c,float cx,float floor,float width,int cel,boolean left){
        if(face||atlas==null||c==null||!(width>0)||!Float.isFinite(width))return;
        cel=Math.max(0,Math.min(19,cel));Bitmap art=atlas;
        if(cel<=11){
            int side=384,x=(cel%COLS)*side,y=(cel/COLS)*side;source.set(x,y,x+side,y+side);
        }else {
            Bitmap t=CACHE.tile(app,cel);
            if(t==null){source.set(0,0,384,384);}else{art=t;source.set(0,0,t.getWidth(),t.getHeight());}
        }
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
