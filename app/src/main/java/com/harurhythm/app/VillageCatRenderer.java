package com.harurhythm.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.Log;
import java.io.IOException;
import java.io.InputStream;

/**
 * Renders original transparent cels without warping the body, separating the limbs, or
 * changing the world-space anchor when a frame's silhouette changes. Atlas bitmaps are
 * decoded once per process, independent of density. No Activity or patient data is retained.
 */
final class VillageCatRenderer {
    static final int CELL=256, GROUND=228, COLS=4;
    static final String BODY="cats/brush_tail.png", FACE="cats/brush_tail_portrait.png";
    private static final class Cache {
        private Bitmap body,face;
        private boolean triedBody,triedFace;
        synchronized Bitmap get(Context c,boolean portrait){
            if(portrait?triedFace:triedBody)return portrait?face:body;
            if(portrait)triedFace=true;else triedBody=true;
            String asset=portrait?FACE:BODY;
            try(InputStream stream=c.getAssets().open(asset)){
                BitmapFactory.Options o=new BitmapFactory.Options();
                o.inScaled=false;o.inPreferredConfig=Bitmap.Config.ARGB_8888;
                Bitmap b=BitmapFactory.decodeStream(stream,null,o);
                int width=portrait?CELL*2:CELL*COLS,height=portrait?CELL:CELL*3;
                if(b==null||b.getWidth()!=width||b.getHeight()!=height)throw new IOException("Unexpected atlas size");
                b.setDensity(Bitmap.DENSITY_NONE);
                if(portrait)face=b;else body=b;
                return b;
            }catch(IOException e){
                // Losing a cosmetic asset must never prevent someone recording from an alert.
                Log.w("VillageArt","Could not load packaged sprite "+asset,e);
                return null;
            }
        }
    }
    private static final Cache CACHE=new Cache();
    private final Bitmap atlas;
    private final Paint ink=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG);
    private final Rect source=new Rect();
    private final RectF dest=new RectF();
    private final boolean face;
    private VillageCatRenderer(Context c,boolean portrait){face=portrait;atlas=CACHE.get(c,portrait);}
    static VillageCatRenderer body(Context c){return new VillageCatRenderer(c,false);}
    static VillageCatRenderer portrait(Context c){return new VillageCatRenderer(c,true);}
    boolean ready(){return atlas!=null;}
    void draw(Canvas c,float cx,float floor,float width,int cel,boolean left){
        if(face||atlas==null||c==null||!(width>0)||!Float.isFinite(width))return;
        cel=Math.max(0,Math.min(11,cel));
        int x=(cel%COLS)*CELL,y=(cel/COLS)*CELL;
        source.set(x,y,x+CELL,y+CELL);
        float top=floor-width*GROUND/CELL;
        dest.set(cx-width*.5f,top,cx+width*.5f,top+width);
        int save=c.save();if(left)c.scale(-1,1,cx,floor);
        c.drawBitmap(atlas,source,dest,ink);c.restoreToCount(save);
    }
    /** Time is local to the sheet; it never tracks a score or a person's actions. */
    static int portraitCel(float seconds,boolean reduced){
        if(reduced||!Float.isFinite(seconds))return 0;
        float p=Math.max(0f,seconds)%4.25f;
        return p>=1.90f&&p<2.10f?1:0;
    }
    void drawPortrait(Canvas c,float x,float y,float width,float seconds,boolean reduced){
        if(!face||atlas==null||c==null||!(width>0)||!Float.isFinite(width))return;
        int i=portraitCel(seconds,reduced);
        // The print sheet has a 4px transparent guard around each portrait. Trim this
        // packing margin (identically in both cels), not the ears or fine whiskers.
        int g=4;source.set(i*CELL+g,g,(i+1)*CELL-g,CELL-g);
        dest.set(x-width*.5f,y-width*.5f,x+width*.5f,y+width*.5f);
        c.drawBitmap(atlas,source,dest,ink);
    }
}
