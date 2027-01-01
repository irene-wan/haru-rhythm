package com.harurhythm.app;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Locale;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/** Identical native-render audit can run on the previous source and on the candidate. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class GazeFrameAuditTest {
    private static final int FPS=60,FRAMES=132;
    private final Context ctx=RuntimeEnvironment.getApplication();
    private static final int BACKGROUND=0xff8ea99d;
    private static final int X=200,Y=68,W=184,H=129;
    private void save(Bitmap b,File dest)throws Exception{try(FileOutputStream f=new FileOutputStream(dest)){assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,f));}}
    private void event(VillageSceneView v,int code,float x,float y){
        long time=SystemClock.uptimeMillis();MotionEvent e=MotionEvent.obtain(time,time,code,x,y,0);
        try{assertTrue(v.dispatchTouchEvent(e));}finally{e.recycle();}
    }
    @Test public void nativeHeadSequenceConsecutiveFramesAndActualTap()throws Exception{
        String root=System.getenv("HARU_CAPTURE_DIR");
        File directory=root==null||root.isEmpty()?null:new File(root,"gaze-60fps");
        if(directory!=null)assertTrue(directory.isDirectory()||directory.mkdirs());
        VillageCatRenderer cat=VillageCatRenderer.body(ctx);
        Bitmap nativePose=Bitmap.createBitmap(384,384,Bitmap.Config.ARGB_8888);
        int[] prev=new int[W*H],curr=new int[W*H];
        double worst=0,total=0;int at=-1;
        for(int f=0;f<FRAMES;f++){
            nativePose.eraseColor(BACKGROUND);
            cat.drawPose(new Canvas(nativePose),192,342,384,"greet",f/(float)FPS,0,false,false);
            nativePose.getPixels(curr,0,W,X,Y,W,H);
            if(f>0){
                long diff=0;
                for(int i=0;i<curr.length;i++){
                    int a=curr[i],b=prev[i];
                    diff+=Math.abs(Color.red(a)-Color.red(b))+Math.abs(Color.green(a)-Color.green(b))+Math.abs(Color.blue(a)-Color.blue(b));
                }
                double mean=diff/(3d*curr.length);
                if(mean>worst){worst=mean;at=f;}
                total+=mean;
            }
            int[] swap=prev;prev=curr;curr=swap;
        }
        System.out.printf(Locale.ROOT,"GAZE_AUDIT 60 independently rendered poses; samples=%d worstRgbMean=%.4f frame=%d total=%.4f%n",FRAMES,worst,at,total);
        assertTrue("nonempty actual head motion",total>1);
        nativePose.recycle();
        // Drive actual scene through a real tap. One draw+1/60 advance per frame,
        // not duplicated or output-video interpolation. Retain world position.
        ctx.getSharedPreferences("ui",0).edit().putBoolean("scene_motion",true).commit();
        VillageSceneView v=new VillageSceneView(ctx,VillageTheme.C);
        v.measure(View.MeasureSpec.makeMeasureSpec(540,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(800,View.MeasureSpec.EXACTLY));v.layout(0,0,540,800);
        float width=v.art.width*v.camera.world.width()*v.art.game.scale(v.actor.y);
        float x=v.camera.x(v.actor.x),y=v.camera.y(v.actor.y)-width*.4f,rootX=v.actor.x,rootY=v.actor.y;
        String diary=Store.getDay(ctx,Store.today()).toString();
        event(v,MotionEvent.ACTION_DOWN,x,y);event(v,MotionEvent.ACTION_UP,x,y);
        assertEquals("greet",v.actor.action);
        Bitmap screen=Bitmap.createBitmap(540,800,Bitmap.Config.ARGB_8888);
        // Static crop containing the cat at its actual display scale. No resampling.
        int left=Math.max(0,Math.min(540-220,Math.round(x)-110));
        int top=Math.max(0,Math.min(800-200,Math.round(y)-80));
        for(int f=0;f<FRAMES;f++){
            screen.eraseColor(Color.TRANSPARENT);v.draw(new Canvas(screen));
            if(directory!=null){
                Bitmap crop=Bitmap.createBitmap(screen,left,top,220,200);save(crop,new File(directory,String.format(Locale.ROOT,"%03d.png",f)));crop.recycle();
                if(f==0||f==20||f==57)save(screen,new File(directory,String.format(Locale.ROOT,"full-%03d.png",f)));
            }
            v.advance(1f/FPS);
        }
        screen.recycle();
        assertEquals(rootX,v.actor.x,0f);assertEquals(rootY,v.actor.y,0f);assertEquals(diary,Store.getDay(ctx,Store.today()).toString());
    }
}
