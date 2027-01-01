package com.harurhythm.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/** Appearance gate, separate from path/tap tests. Legacy logical action IDs are not
 * permitted to load the historical vector drawings in the actual world renderer. */
@RunWith(RobolectricTestRunner.class) @Config(sdk=33) @GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class PaintedIdentityTest {
    private static Bitmap draw(VillageCatRenderer cat,int id){
        Bitmap b=Bitmap.createBitmap(384,384,Bitmap.Config.ARGB_8888);
        cat.draw(new Canvas(b),192,342,384,id,false);return b;
    }
    @Test public void everyLogicalPoseResolvesToTheApprovedPaintedAtlas(){
        for(int id=0;id<20;id++)assertTrue(PaintedIdentity.source(id)>=0&&PaintedIdentity.source(id)<=11);
        VillageCatRenderer cat=VillageCatRenderer.body(RuntimeEnvironment.getApplication());
        for(int id=0;id<20;id++){
            if(id==BrushTailActing.BLINK)continue;
            Bitmap a=draw(cat,id),b=draw(cat,PaintedIdentity.source(id));
            assertTrue("logical pose must be exact same painting, not alternate style: "+id,a.sameAs(b));a.recycle();b.recycle();
        }
    }
    @Test public void blinkChangesOnlyTheOriginalEyesNeverFaceOrCoat(){
        VillageCatRenderer cat=VillageCatRenderer.body(RuntimeEnvironment.getApplication());
        Bitmap a=draw(cat,0),b=draw(cat,BrushTailActing.BLINK);int changed=0;
        for(int y=0;y<384;y++)for(int x=0;x<384;x++)if(a.getPixel(x,y)!=b.getPixel(x,y)){
            changed++;assertTrue("unrelated artwork changed at "+x+","+y,x>=279&&x<=309&&y>=137&&y<=157);
            assertEquals(a.getPixel(x,y)>>>24,b.getPixel(x,y)>>>24);
        }
        assertTrue(changed>15);a.recycle();b.recycle();
    }
}
