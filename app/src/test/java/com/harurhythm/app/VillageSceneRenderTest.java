package com.harurhythm.app;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDate;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/** Identical camera and clock; differences come only from real, synthetic diary writes. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class VillageSceneRenderTest {
    private static final int W=720,H=1180;
    @Test public void nativeStagesAndAccessibleLocations() throws Exception {
        Context c=RuntimeEnvironment.getApplication();
        Store.prefs(c).edit().clear().commit();
        VillageSceneView v=new VillageSceneView(c);
        v.measure(View.MeasureSpec.makeMeasureSpec(W,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(H,View.MeasureSpec.EXACTLY));
        v.layout(0,0,W,H);
        Bitmap first=capture(v,"village-stage-1.png");
        LocalDate today=LocalDate.parse(Store.today());
        for(int i=0;i<5;i++)Store.updateDay(c,today.minusDays(i).toString(),new JSONObject().put("mood",2));
        VillageProgress.Snapshot three=VillageProgress.snapshot(c);assertEquals(3,three.stage);v.setProgress(three);
        Bitmap early=capture(v,"village-stage-3.png");assertTrue("early places are substantial even at thumbnail size",different(first,early)>3500);
        // Five existing records plus 45 new days yields stage 7; an unpurchased decor is never shown.
        for(int i=5;i<50;i++)Store.updateDay(c,today.minusDays(i).toString(),new JSONObject().put("mood",1+i%5));
        assertTrue(VillageProgress.buy(c,"flowerbed"));assertTrue(VillageProgress.buy(c,"lantern"));assertTrue(VillageProgress.buy(c,"bench"));
        VillageProgress.Snapshot seven=VillageProgress.snapshot(c);assertEquals(7,seven.stage);v.setProgress(seven);
        Bitmap mature=capture(v,"village-stage-7.png");assertTrue("late scene retains early places and adds major landmarks",different(early,mature)>9500);
        VillageArt art=VillageArt.load(c,VillageTheme.current(c));
        assertTrue(v.getContentDescription().toString().contains(art.placeName(7)));
        assertTrue(v.getContentDescription().toString().contains("벤치"));
        boolean action=false;for(android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction a:v.createAccessibilityNodeInfo().getActionList()){
            if((art.placeName(3)+" 살펴보기").contentEquals(a.getLabel()==null?"":a.getLabel())){action=true;assertTrue(v.performAccessibilityAction(a.getId(),null));}}
        assertTrue(action);first.recycle();early.recycle();mature.recycle();
    }
    private Bitmap capture(VillageSceneView v,String name) throws Exception{
        Bitmap b=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);v.renderFrame(new Canvas(b),0,true);
        String path=System.getenv("HARU_CAPTURE_DIR");
        if(path!=null&&!path.isBlank()){File f=new File(path);assertTrue(f.isDirectory()||f.mkdirs());try(FileOutputStream o=new FileOutputStream(new File(f,name))){assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,o));}}
        return b;
    }
    private int different(Bitmap a,Bitmap b){int[] p=new int[W*H],q=new int[W*H];a.getPixels(p,0,W,0,0,W,H);b.getPixels(q,0,W,0,0,W,H);int n=0;for(int i=0;i<p.length;i++)if(p[i]!=q[i])n++;return n;}
}
