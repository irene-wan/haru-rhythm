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
        Bitmap a=frame(.10f,0,false,true),b=frame(.79f,0,false,true);
        try {
            assertTrue("plume tip",changed(a,b,43,-57,74,-28)>32);
            assertTrue("pencil rolls along the page",changed(a,b,-58,-29,-39,-19)>12);
            assertEquals("planted forepaw",0,changed(a,b,-18,-8,-2,0));
        } finally {a.recycle();b.recycle();}
    }
    @Test public void tapReleasesOnePawAndNodsWithoutWaving() {
        Bitmap base=frame(.75f,0,false,true),hello=frame(.75f,.5f,false,true),
                end=frame(.75f,1,false,true),quiet=frame(0,0,true,true),quietLater=frame(12,.55f,true,true);
        try {
            assertTrue("weight comes off the page",changed(base,hello,-38,-38,-23,-25)>32);
            assertTrue("face turns toward visitor",changed(base,hello,-29,-88,12,-65)>40);
            assertEquals("the pencil stays on the book",0,changed(base,hello,-58,-29,-39,-19));
            assertEquals("supporting front foot does not lift",0,changed(base,hello,-18,-8,-2,0));
            for(int y=-64;y< -50;y++)for(int x=35;x<45;x++)
                assertEquals("no hand projected past the shoulder",0,hello.getPixel(X+2*x,Y+2*y)>>>24);
            assertTrue("tap has a defined end pose",base.sameAs(end));
            assertTrue("still mode suppresses the whole gesture",quiet.sameAs(quietLater));
        } finally {base.recycle();hello.recycle();end.recycle();quiet.recycle();quietLater.recycle();}
    }
    @Test public void restingForepawDoesNotLeaveAFloatingSleeveOutline() {
        for(float time:new float[]{.1f,.79f,1.5f,2.85f,14f}){
            Bitmap b=frame(time,0,false,time<13);
            try {
                for(int y=-37;y<=-28;y++)for(int x=6;x<=19;x++)
                    assertEquals("chest remains one continuous mass",0xfffff1d9,b.getPixel(X+2*x,Y+2*y));
                assertTrue("pencil remains on the open page even between strokes",
                        hasOpaquePixel(b,-56,-29,-43,-20));
            } finally {b.recycle();}
        }
    }
    private static boolean hasOpaquePixel(Bitmap b,int x0,int y0,int x1,int y1){
        for(int y=Y+2*y0;y<Y+2*y1;y++)for(int x=X+2*x0;x<X+2*x1;x++)
            if((b.getPixel(x,y)>>>24)>200)return true;
        return false;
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
            Bitmap sheet=Bitmap.createBitmap(W*4,H,Bitmap.Config.ARGB_8888);
            Canvas c=new Canvas(sheet);c.drawColor(0xffc7ceae);
            for(int i=0;i<4;i++){
                Bitmap b=frame(i==1?.79f:i==3?14f:.10f,i==2?.52f:0f,false,i!=3);
                c.drawBitmap(b,(float)i*W,0,null);b.recycle();
            }
            try(FileOutputStream stream=new FileOutputStream(new File(dir,"gureum-rig-poses.png"))){
                assertTrue(sheet.compress(Bitmap.CompressFormat.PNG,100,stream));
            } finally {sheet.recycle();}
        }finally{portrait.recycle();blink.recycle();}
    }
}
