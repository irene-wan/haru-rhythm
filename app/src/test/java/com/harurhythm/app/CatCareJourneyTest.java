package com.harurhythm.app;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class CatCareJourneyTest {
    private final Context ctx=RuntimeEnvironment.getApplication();
    private static View label(View v,String s){
        if(v instanceof TextView&&s.contentEquals(((TextView)v).getText()))return v;
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){
            View hit=label(((ViewGroup)v).getChildAt(i),s);if(hit!=null)return hit;
        }
        return null;
    }
    private static View button(View root,String s){
        View hit=label(root,s);assertNotNull(s,hit);
        while(!hit.isClickable()&&hit.getParent() instanceof View)hit=(View)hit.getParent();
        assertTrue(s,hit.isClickable());return hit;
    }
    private static View dialogView(){
        Dialog d=ShadowDialog.getLatestDialog();assertNotNull(d);assertTrue(d.isShowing());
        return d.getWindow().getDecorView();
    }
    private static void choose(View root,String s){
        assertTrue(button(root,"고양이").performClick());View sheet=dialogView();assertTrue(button(sheet,s).performClick());
        assertFalse(ShadowDialog.getLatestDialog().isShowing());
    }
    private static void layoutAndSave(View v,int dpWidth,int dpHeight,boolean fit,String filename)throws Exception{
        float density=v.getResources().getDisplayMetrics().density;int w=Math.round(dpWidth*density),h=Math.round(dpHeight*density);
        v.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,fit?View.MeasureSpec.AT_MOST:View.MeasureSpec.EXACTLY));
        v.layout(0,0,w,v.getMeasuredHeight());String dir=System.getenv("HARU_CAPTURE_DIR");
        if(dir==null||dir.isEmpty())return;
        File folder=new File(dir);assertTrue(folder.isDirectory()||folder.mkdirs());
        Bitmap b=Bitmap.createBitmap(w,v.getHeight(),Bitmap.Config.ARGB_8888);
        try(FileOutputStream os=new FileOutputStream(new File(folder,filename))){v.draw(new Canvas(b));assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,os));}finally{b.recycle();}
    }
    @Test public void freeRepeatsNeverFarmBondOrWriteToClinicalLedger()throws Exception{
        String d=Store.today();Store.updateDay(ctx,d,new JSONObject().put("mood",2).put("note","합성 기록"));
        String before=Store.getDay(ctx,d).toString();int leaves=VillageProgress.snapshot(ctx).earned;
        assertFalse(CatCare.spendTime(ctx,"rest","").accepted);assertFalse(CatCare.spendTime(ctx,"feed","other").accepted);
        assertFalse(CatCare.spendTime(ctx,"unknown","").accepted);assertEquals(0,CatCare.read(ctx).count);
        for(int i=0;i<20;i++)assertTrue(CatCare.spendTime(ctx,"feed","chicken").accepted);
        assertEquals(1,CatCare.read(ctx).count);assertEquals(0,CatCare.read(ctx).cardCount);
        assertFalse(CatCare.read(ctx).canRest());assertEquals(before,Store.getDay(ctx,d).toString());assertEquals(leaves,VillageProgress.snapshot(ctx).earned);
    }
    @Test public void affectionUnlocksRestAndFavoriteStoryIsNotAwardedEarly(){
        CatCare.spendTime(ctx,"feed","salmon");CatCare.spendTime(ctx,"pet","");
        assertFalse(CatCare.read(ctx).has(CatCare.PURR));assertFalse(CatCare.favorite(ctx,"salmon"));
        CatCare.spendTime(ctx,"feed","kibble");assertTrue(CatCare.read(ctx).canRest());assertFalse(CatCare.read(ctx).knowsFavorite());
        CatCare.spendTime(ctx,"play","");CatCare.spendTime(ctx,"feed","chicken");
        assertTrue(CatCare.read(ctx).has(CatCare.PICNIC));assertTrue(CatCare.favorite(ctx,"salmon"));assertFalse(CatCare.favorite(ctx,"kibble"));
        CatCare.spendTime(ctx,"feed","salmon");CatCare.spendTime(ctx,"pet","");assertTrue(CatCare.read(ctx).has(CatCare.PURR));
        CatCare.spendTime(ctx,"rest","");assertTrue(CatCare.read(ctx).has(CatCare.NAP));assertEquals(3,CatCare.read(ctx).cardCount);assertEquals(3,CatCare.read(ctx).level);
    }
    @Test public void homeSheetTastesAndPostcardsPersistAcrossActivityRecreation()throws Exception{
        ActivityController<MainActivity> ctl=Robolectric.buildActivity(MainActivity.class).setup();
        try{
            View root=ctl.get().findViewById(android.R.id.content);layoutAndSave(root,360,780,false,"companion-home.png");
            String d=Store.today(),before=Store.getDay(ctx,d).toString();int leaves=VillageProgress.snapshot(ctx).earned;
            button(root,"고양이").performClick();View sheet=dialogView();layoutAndSave(sheet,360,780,true,"companion-menu.png");
            assertNull(label(sheet,"나란히 쉬기"));
            float px=sheet.getResources().getDisplayMetrics().density;
            for(String s:new String[]{"연어 한 점","닭고기 한입","바삭한 사료"}){
                View tile=button(sheet,s);
                assertTrue("default-size food tile is really tappable: "+s,tile.getHeight()>=48*px-1&&tile.getWidth()>=48*px-1);
            }
            button(sheet,"연어 한 점").performClick();choose(root,"실공 굴리기");choose(root,"닭고기 한입");choose(root,"쓰다듬기");choose(root,"나란히 쉬기");
            assertTrue(CatCare.read(ctx).has(CatCare.PICNIC));assertTrue(CatCare.read(ctx).has(CatCare.NAP));
            ctl.recreate();root=ctl.get().findViewById(android.R.id.content);button(root,"고양이").performClick();
            sheet=dialogView();assertNotNull(label(sheet,"나란히 쉬기"));button(sheet,"골목 엽서함").performClick();
            sheet=dialogView();assertNotNull(label(sheet,"실공 옆 도시락"));assertNotNull(label(sheet,"물소리 낮잠"));
            layoutAndSave(sheet,360,780,true,"companion-postcards.png");button(sheet,"닫기").performClick();
            assertEquals(before,Store.getDay(ctx,d).toString());assertEquals(leaves,VillageProgress.snapshot(ctx).earned);
            assertNull(Shadows.shadowOf(ctl.get()).getNextStartedActivity());assertNotNull(button(root,"복약 기록"));assertNotNull(button(root,"마음 기록"));
        }finally{ctl.pause().stop().destroy();}
    }
    @Test @Config(qualifiers="ko-rKR-w320dp-h640dp-xhdpi")
    public void largeTypeMenuKeepsIndependentFoodAndClinicalTargets()throws Exception{
        RuntimeEnvironment.setFontScale(1.6f);
        ActivityController<MainActivity> ctl=Robolectric.buildActivity(MainActivity.class).setup();
        try{
            View root=ctl.get().findViewById(android.R.id.content);layoutAndSave(root,320,640,false,"companion-home-large.png");
            float density=root.getResources().getDisplayMetrics().density;int[] origin=new int[2];root.getLocationInWindow(origin);
            for(String s:new String[]{"고양이","골목 산책","복약 기록","마음 기록"}){
                View b=button(root,s);int[] at=new int[2];b.getLocationInWindow(at);
                assertTrue(s+" x",at[0]>=origin[0]&&at[0]+b.getWidth()<=origin[0]+root.getWidth()+1);
                assertTrue(s+" tap target",b.getHeight()>=Math.round(48*density)-1);
            }
            button(root,"고양이").performClick();View sheet=dialogView();layoutAndSave(sheet,320,640,true,"companion-menu-large.png");
            View previous=null;
            for(String s:new String[]{"연어 한 점","닭고기 한입","바삭한 사료"}){
                View b=button(sheet,s);assertTrue(b.getHeight()>=Math.round(48*density)-1);assertTrue(b.getWidth()<=sheet.getWidth());
                if(previous!=null)assertTrue("large type uses separate rows",b.getTop()>=previous.getBottom());previous=b;
            }
            assertTrue(button(sheet,"바삭한 사료").performClick());assertTrue(CatCare.read(ctx).has("feed","kibble"));
        }finally{ctl.pause().stop().destroy();RuntimeEnvironment.setFontScale(1f);}
    }
}
