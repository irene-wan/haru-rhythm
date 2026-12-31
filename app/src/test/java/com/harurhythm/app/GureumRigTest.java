package com.harurhythm.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/** Verifies actual pixels of the original code-drawn companion. No UI or personal data. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33, manifest=Config.NONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class GureumRigTest {
    // Local source-space bounds at 2 px/unit; local (0,0) is the middle of the planted feet.
    static final int X=146,Y=247,W=324,H=270;
    static Bitmap frame(float t,float hello,boolean still,boolean writing){
        Bitmap b=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);
        Paint p=new Paint();p.setColor(0xffdc4389);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(9);
        Canvas c=new Canvas(b);int checkpoint=c.getSaveCount();
        GureumCatRenderer.draw(c,p,X,Y,2f,t,hello,still,writing);
        assertEquals(checkpoint,c.getSaveCount());assertEquals(0xffdc4389,p.getColor());
        assertEquals(Paint.Style.STROKE,p.getStyle());assertEquals(9,p.getStrokeWidth(),0f);
        return b;
    }
    static int changed(Bitmap a, Bitmap b, int x0,int y0,int x1,int y1){
        int difference=0;
        for(int y=Y+2*y0;y<Y+2*y1;y++)for(int x=X+2*x0;x<X+2*x1;x++){
            if(a.getPixel(x,y)!=b.getPixel(x,y))difference++;
        }
        return difference;
    }
    @Test public void tailAndPenMoveButTheFeetStayPlanted() {
        Bitmap a=frame(.10f,0,false,true),b=frame(1.35f,0,false,true);
        try {
            assertTrue("plume tip",changed(a,b,43,-57,74,-28)>32);
            assertTrue("pencil contact",changed(a,b,-53,-30,-35,-18)>12);
            assertEquals("planted far foot",0,changed(a,b,-28,-4,-16,0));
        } finally {a.recycle();b.recycle();}
    }
    @Test public void waveIsOneGestureAndReducedMotionDoesNotTick() {
        Bitmap base=frame(.75f,0,false,true),wave=frame(.75f,.5f,false,true),
                end=frame(.75f,1,false,true),quiet=frame(0,0,true,true),quietLater=frame(12,.55f,true,true);
        try {
            assertTrue("right paw rises independently",changed(base,wave,24,-64,52,-36)>32);
            assertTrue(base.sameAs(end));
            assertTrue("choosing still mode also suppresses the gesture",quiet.sameAs(quietLater));
        } finally {base.recycle();wave.recycle();end.recycle();quiet.recycle();quietLater.recycle();}
    }
    @Test public void portraitBlinksAndCanWriteAVisualSample() throws Exception {
        Bitmap portrait=Bitmap.createBitmap(150,150,Bitmap.Config.ARGB_8888);
        Bitmap blink=Bitmap.createBitmap(150,150,Bitmap.Config.ARGB_8888);
        try{
            GureumCatRenderer.drawPortrait(new Canvas(portrait),null,75,75,150,1,0,false);
            GureumCatRenderer.drawPortrait(new Canvas(blink),null,75,75,150,2.5f,0,false);
            assertFalse(portrait.sameAs(blink));assertNotEquals(0,portrait.getPixel(75,75));
            // The optional inspection sheet uses no phone records and has no network path.
            String dest=System.getenv("HARU_CAPTURE_DIR");if(dest==null||dest.isBlank())return;
            File dir=new File(dest);assertTrue(dir.isDirectory()||dir.mkdirs());
            Bitmap sheet=Bitmap.createBitmap(W*3,H,Bitmap.Config.ARGB_8888);
            Canvas c=new Canvas(sheet);c.drawColor(0xffc7ceae);
            for(int i=0;i<3;i++){
                Bitmap b=frame(i==1?1.35f:.10f,i==2?.52f:0f,false,true);
                c.drawBitmap(b,(float)i*W,0,null);b.recycle();
            }
            try(FileOutputStream stream=new FileOutputStream(new File(dir,"gureum-rig-poses.png"))){
                assertTrue(sheet.compress(Bitmap.CompressFormat.PNG,100,stream));
            } finally {sheet.recycle();}
        }finally{portrait.recycle();blink.recycle();}
    }
}
