package com.harurhythm.app;
import android.graphics.*;
import java.io.*;
import java.util.Locale;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class) @Config(sdk=33)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class BrushTailActingTest {
    private static final String[] ACTIONS={"idle","greet","walk","sniff","sit","rest"};
    static BrushTailActing.Sample s(String action,float t,float dist,boolean still){
        BrushTailActing.Sample s=new BrushTailActing.Sample();BrushTailActing.sample(s,action,t,dist,256,still);return s;
    }
    @Test public void gaitIsDistanceLockedOtherActionsUseRealBreakdownsAndSlowBlink(){
        assertEquals(1,s("walk",99,0,false).cel);
        for(int i=0;i<16;i++)assertEquals(1+(i%8),s("walk",0,18*i,false).cel);
        assertEquals(12,s("greet",.3f,0,false).cel);assertEquals(16,s("greet",.95f,0,false).cel);
        assertEquals(15,s("sniff",.26f,0,false).cel);assertEquals(17,s("sniff",.4f,0,false).cel);assertEquals(9,s("sniff",1,0,false).cel);
        assertEquals(13,s("sit",.25f,0,false).cel);assertEquals(18,s("sit",.34f,0,false).cel);assertEquals(11,s("sit",1,0,false).cel);
        assertEquals(19,s("rest",.68f,0,false).cel);assertEquals(14,s("rest",.77f,0,false).cel);assertEquals(10,s("rest",1.24f,0,false).cel);
        assertEquals(9,s("sniff",0,0,true).cel);assertEquals(12,s("greet",0,0,true).cel);
    }
    @Test public void meshNeverFoldsOverOrTurnsLimbTrianglesInsideOut(){
        float[] v=new float[BrushTailActing.COUNT*2];int n=BrushTailActing.SEG+1;
        for(String a:ACTIONS)for(int i=0;i<150;i++){
            BrushTailActing.mesh(s(a,i/30f,i*2.41f,false),v);
            for(int y=0;y<n-1;y++)for(int x=0;x<n-1;x++){
                int q=(y*n+x)*2;float ax=v[q+2]-v[q],ay=v[q+3]-v[q+1];
                int r=q+2*n;float bx=v[r]-v[q],by=v[r+1]-v[q+1];
                assertTrue(a+" folded at "+x+","+y+" t="+i/30f,ax*by-ay*bx>6);
                int d=r+2;float ex=v[r]-v[d],ey=v[r+1]-v[d+1],fx=v[q+2]-v[d],fy=v[q+3]-v[d+1];
                assertTrue(a+" folded second half at "+x+","+y+" t="+i/30f,ex*fy-ey*fx>6);
            }
        }
    }
    private static Bitmap draw(VillageCatRenderer cat,String a,float t,float stride,boolean left,boolean still){
        Bitmap b=Bitmap.createBitmap(288,280,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
        cat.drawPose(c,144,246,256,a,t,stride,left,still);return b;
    }
    private static Rect bounds(Bitmap b){
        int w=b.getWidth(),h=b.getHeight(),x0=w,y0=h,x1=-1,y1=-1;int[] p=new int[w*h];b.getPixels(p,0,w,0,0,w,h);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)if((p[y*w+x]>>>24)>=172){x0=Math.min(x,x0);y0=Math.min(y,y0);x1=Math.max(x,x1);y1=Math.max(y,y1);}
        return new Rect(x0,y0,x1+1,y1+1);
    }
    @Test public void actualNativePoseAndReducedMotionForEveryClip(){
        VillageCatRenderer cat=VillageCatRenderer.body(RuntimeEnvironment.getApplication());assertTrue(cat.ready());
        for(String a:ACTIONS){
            Bitmap s1=draw(cat,a,.4f,0,false,true),s2=draw(cat,a,5f,200,false,true);
            assertTrue(a+" reduced motion",s1.sameAs(s2));s1.recycle();s2.recycle();
            for(float t:new float[]{0,.09f,.2f,.35f,.5f,.7f,.86f,.96f,1.2f,1.6f}){
                Bitmap b=draw(cat,a,t,t*63,false,false);Rect r=bounds(b);
                assertTrue(a+" not visible: "+r,r.width()>96&&r.height()>51);
                assertTrue(a+" baseline t="+t+" "+r,Math.abs(r.bottom-246)<=6);
                assertTrue(a+" transparent margins: "+r,r.left>0&&r.top>0&&r.right<b.getWidth()&&r.bottom<b.getHeight());
                b.recycle();
            }
        }
    }
    private static void save(Bitmap b,File f)throws Exception{try(FileOutputStream out=new FileOutputStream(f)){assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,out));}}
    @Test public void captureProductionActingOnTheGround() throws Exception{
        String p=System.getenv("HARU_CAPTURE_DIR");org.junit.Assume.assumeTrue(p!=null&&!p.isEmpty());File d=new File(p,"cat-acting");assertTrue(d.isDirectory()||d.mkdirs());
        VillageCatRenderer cat=VillageCatRenderer.body(RuntimeEnvironment.getApplication());
        float[] times={0,.2f,.34f,.48f,.67f,.78f,.96f,1.32f};
        Bitmap proof=Bitmap.createBitmap(times.length*168,5*174,Bitmap.Config.ARGB_8888);Canvas cv=new Canvas(proof);
        Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);pen.setTextSize(13);String[] acts={"greet","walk","sniff","sit","rest"};
        for(int k=0;k<acts.length;k++)for(int j=0;j<times.length;j++){
            int x=168*j,y=174*k;pen.setColor(k%2==0?0xffe2e5cf:0xfff1e8d7);cv.drawRect(x,y,x+168,y+174,pen);
            pen.setColor(0x5555715d);cv.drawLine(x+8,y+151,x+161,y+151,pen);
            pen.setColor(0xff405443);cv.drawText(acts[k]+" · "+String.format(Locale.ROOT,"%.2f",times[j]),x+8,y+15,pen);
            cat.drawPose(cv,x+84,y+151,166,acts[k],times[j],j*13,false,false);
        }
        save(proof,new File(d,"native-action-keys.png"));proof.recycle();
        // A single truthful, continuous camera pass; the hero travels, stops, greets and sniffs.
        if(!"1".equals(System.getenv("HARU_CAT_REEL")))return;
        File reel=new File(d,"frames");assertTrue(reel.isDirectory()||reel.mkdirs());
        Bitmap b=Bitmap.createBitmap(450,240,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
        for(int i=0;i<120;i++){
            float t=i/20f;float dist=Math.min(146,Math.max(0,(t-.3f)*83));
            boolean moving=t>=.3f&&dist<146;String a=moving?"walk":t<.3f?"idle":t<4?"greet":"sniff";
            float age=moving?t-.3f:t<.3f?t:t<4?t-(.3f+146f/83):t-4;
            c.drawColor(0xffe5e8d6);pen.setColor(0xffc7ceb4);c.drawLine(20,207,426,207,pen);
            for(int j=0;j<18;j++)c.drawLine(18+j*24,207,18+j*24,209+(j%3==0?2:0),pen);
            pen.setColor(0x22546a4f);c.drawOval(103+dist,203,188+dist,210,pen);
            cat.drawPose(c,145+dist,207,207,a,Math.max(0,age),dist,false,false);
            save(b,new File(reel,String.format(Locale.ROOT,"%03d.png",i)));
        }b.recycle();
    }
}
