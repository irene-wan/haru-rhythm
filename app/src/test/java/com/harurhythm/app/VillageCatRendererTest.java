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

/** Real native raster checks; synthetic scenes only. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33, manifest=Config.NONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class VillageCatRendererTest {
    private static final int W=236,H=153,CX=118,G=137;
    private static Bitmap frame(float t,int coat,boolean moving,boolean still){
        Bitmap b=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);
        Canvas c=new Canvas(b);int save=c.getSaveCount();Paint brush=new Paint();
        brush.setColor(0xff664488);brush.setStyle(Paint.Style.STROKE);brush.setStrokeWidth(11);
        VillageCatRenderer.draw(c,brush,CX,G,200,t,coat,moving,still);
        assertEquals(save,c.getSaveCount());assertEquals(0xff664488,brush.getColor());
        assertEquals(Paint.Style.STROKE,brush.getStyle());assertEquals(11,brush.getStrokeWidth(),0);
        return b;
    }
    private static int changed(Bitmap a,Bitmap b,int x0,int y0,int x1,int y1){
        int n=0;for(int y=G+y0*2;y<G+y1*2;y++)for(int x=CX+x0*2;x<CX+x1*2;x++)
            if(a.getPixel(x,y)!=b.getPixel(x,y))n++;return n;
    }
    @Test public void anatomyStaysLowAndConnectedInEveryPose(){
        for(int i=0;i<10;i++){Bitmap b=frame(i<8?i*.14f:18f,0,i<8,false);
            int minX=W,minY=H,maxX=0,maxY=0;
            for(int y=0;y<H;y++)for(int x=0;x<W;x++)if((b.getPixel(x,y)>>>24)>220){
                minX=Math.min(minX,x);maxX=Math.max(maxX,x);
                minY=Math.min(minY,y);maxY=Math.max(maxY,y);
            }
            assertTrue(maxX-minX>172 && maxX-minX<210);
            assertTrue("low horizontal outline",maxY-minY <(maxX-minX)*.73);
            assertTrue("feet stay at ground",maxY>=G-5 && maxY<=G+1);
            // No separate/unattached bit of art, including the ears, tail or either row of paws.
            int[] cells=new int[W*H];b.getPixels(cells,0,W,0,0,W,H);
            int[] queue=new int[W*H];boolean[] seen=new boolean[W*H];int components=0;
            for(int a=0;a<cells.length;a++){
                if(seen[a]||(cells[a]>>>24)<80)continue;
                components++;int h=0,l=0;seen[a]=true;queue[l++]=a;
                while(h<l){int idx=queue[h++],x=idx%W,y=idx/W;
                    for(int yy=Math.max(0,y-1);yy<=Math.min(H-1,y+1);yy++)
                        for(int xx=Math.max(0,x-1);xx<=Math.min(W-1,x+1);xx++){
                            int q=yy*W+xx;if(seen[q]||(cells[q]>>>24)<80)continue;
                            seen[q]=true;queue[l++]=q;
                        }
                }
            }assertEquals("all four paws belong to one grounded cat",1,components);b.recycle();
        }
    }
    @Test public void feetWalkWithoutSlidingInIdleAndNoTimeMovesInReducedMode(){
        Bitmap a=frame(0,0,true,false),b=frame(.42f,0,true,false);
        assertTrue(changed(a,b,-31,-7,-10,1)>35);assertTrue(changed(a,b,10,-7,32,1)>35);
        Bitmap c=frame(0,0,false,false),d=frame(.6f,0,false,false);
        assertEquals("bottom of the near feet during idle",0,changed(c,d,-31,-3,27,1));
        assertTrue(changed(c,d,-51,-40,-35,-20)>20);
        Bitmap e=frame(0,0,false,true),f=frame(19,0,true,true),g=frame(19,1,true,true);
        assertTrue(e.sameAs(f));assertFalse(e.sameAs(g));
        for(Bitmap i:new Bitmap[]{a,b,c,d,e,f,g})i.recycle();
    }
    @Test public void portraitBlinksWithoutMovingItsOutlineAndMotionIsInspectable() throws Exception {
        Bitmap r=Bitmap.createBitmap(150,150,Bitmap.Config.ARGB_8888),s=r.copy(Bitmap.Config.ARGB_8888,true);
        VillageCatRenderer.drawPortrait(new Canvas(r),null,75,75,150,0,false);
        VillageCatRenderer.drawPortrait(new Canvas(s),null,75,75,150,2.9f,false);
        int differences=0;for(int y=0;y<150;y++)for(int x=0;x<150;x++)if(r.getPixel(x,y)!=s.getPixel(x,y)){
            assertTrue("blink and gaze are local, not a warped face, x="+x+" y="+y,x>57&&x<124&&y>64&&y<100);differences++;
        }assertTrue(differences>30);
        String dir=System.getenv("HARU_CAPTURE_DIR");
        if(dir!=null&&!dir.isBlank()){
            File d=new File(dir);assertTrue(d.isDirectory()||d.mkdirs());
            Bitmap board=Bitmap.createBitmap(W*3,H*2,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(board);
            canvas.drawColor(0xffd0d8b9);
            for(int i=0;i<6;i++){
                Bitmap f=frame(new float[]{.1f,.28f,.68f,2.9f,19f,.42f}[i],i==5?1:0,i==1||i==2||i==5,false);
                canvas.drawBitmap(f,(i%3)*W,(i/3)*H,null);f.recycle();
            }
            try(FileOutputStream out=new FileOutputStream(new File(d,"village-resident-poses.png"))){assertTrue(board.compress(Bitmap.CompressFormat.PNG,100,out));}
            board.recycle();
        }r.recycle();s.recycle();
    }
}
