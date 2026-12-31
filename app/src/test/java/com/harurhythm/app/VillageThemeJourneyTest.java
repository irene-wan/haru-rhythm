package com.harurhythm.app;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.time.LocalDate;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;
import static org.junit.Assert.*;

/** Tests actual native Views. Only synthetic, local records; user data never enters capture artifacts. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class VillageThemeJourneyTest {
    private final Context c=RuntimeEnvironment.getApplication();
    private VillageTheme[] cases(){String id=System.getenv("HARU_CAPTURE_THEME");
        if(id!=null)for(VillageTheme t:VillageTheme.values())if(t.id.equals(id))return new VillageTheme[]{t};
        return VillageTheme.values();
    }
    private View find(View v,String text){
        if(v instanceof TextView&&text.contentEquals(((TextView)v).getText()))return v;
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){
            View hit=find(((ViewGroup)v).getChildAt(i),text);if(hit!=null)return hit;
        }return null;
    }
    private Dialog picker(MainActivity a){
        View trigger=find(a.getWindow().getDecorView(),"테마");assertNotNull(trigger);assertTrue(trigger.performClick());
        Dialog d=ShadowDialog.getLatestDialog();assertNotNull(d);assertTrue(d.isShowing());return d;
    }
    private void choose(MainActivity a,VillageTheme t){
        Dialog d=picker(a);View choice=find(d.getWindow().getDecorView(),t.name);assertNotNull(choice);
        while(!choice.isClickable())choice=(View)choice.getParent();
        assertTrue(choice.performClick());assertFalse(d.isShowing());assertEquals(t,VillageTheme.current(c));
    }
    private void save(View v,String file,boolean shrink,float width)throws Exception {save(v,file,shrink,width,780);}
    private void save(View v,String file,boolean shrink,float width,int height)throws Exception{
        int w=(int)(width*v.getResources().getDisplayMetrics().density),h=(int)(height*v.getResources().getDisplayMetrics().density);
        int exact=View.MeasureSpec.EXACTLY;
        v.measure(View.MeasureSpec.makeMeasureSpec(w,exact),View.MeasureSpec.makeMeasureSpec(h,shrink?View.MeasureSpec.AT_MOST:exact));
        v.layout(0,0,w,v.getMeasuredHeight());assertTrue(v.getHeight()>0);
        String dir=System.getenv("HARU_CAPTURE_DIR");if(dir==null||dir.isEmpty())return;
        Bitmap b=Bitmap.createBitmap(w,v.getHeight(),Bitmap.Config.ARGB_8888);
        try(FileOutputStream out=new FileOutputStream(new File(dir,file))){v.draw(new Canvas(b));assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,out));}finally{b.recycle();}
    }
    private View desc(View v,String s){
        if(s.contentEquals(v.getContentDescription()==null?"":v.getContentDescription()))return v;
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){
            View r=desc(((ViewGroup)v).getChildAt(i),s);if(r!=null)return r;
        }return null;
    }
    @Test public void accessibleWorldControlsVisitWithoutRecordingAndOnlyOpenChosenSheet()throws Exception{
        for(VillageTheme t:cases()){
            Store.prefs(c).edit().clear().commit();t.choose(c);
            c.getSharedPreferences("ui",0).edit().putBoolean("scene_motion",false).commit();
            ActivityController<MainActivity> h=Robolectric.buildActivity(MainActivity.class).setup();
            try{
                MainActivity activity=h.get();ViewGroup home=activity.findViewById(android.R.id.content);
                save(home,"home-"+t.id+"-ready.png",false,360);
                String before=Store.getDay(c,Store.today()).toString();
                View overview=desc(home,"마을 전체 보기");assertNotNull(overview);assertTrue(overview.performClick());
                save(home,"home-"+t.id+"-overview.png",false,360);
                View back=desc(home,t==VillageTheme.A?"찻집 앞 돌아가기":"고양이 가까이 보기");assertNotNull(back);assertTrue(back.performClick());
                View explore;
                if(t==VillageTheme.A){
                    View guide=desc(home,t.name+", 1단계, 마을 성장 안내");assertTrue(guide.performClick());
                    Dialog menu=ShadowDialog.getLatestDialog();explore=find(menu.getWindow().getDecorView(),"다음 장소 둘러보기");
                    assertNotNull(explore);while(!explore.isClickable())explore=(View)explore.getParent();
                }else explore=desc(home,"다음 장소 둘러보기");
                assertNotNull(explore);assertTrue(explore.performClick());
                View entry=desc(home,VillageArt.load(c,t).starterLabel+"에서 마음 기록 열기");assertNotNull(entry);assertTrue(entry.isShown());
                assertEquals(before,Store.getDay(c,Store.today()).toString());assertEquals(0,VillageProgress.snapshot(c).earned);
                assertNull("exploring must not force the diary open",Shadows.shadowOf(activity).getNextStartedActivity());
                save(home,"home-"+t.id+"-explored.png",false,360);
                assertTrue(entry.performClick());Intent route=Shadows.shadowOf(activity).getNextStartedActivity();assertNotNull(route);
                assertEquals("MOOD",route.getStringExtra("type"));assertEquals(Store.today(),route.getStringExtra("date"));
                assertEquals(before,Store.getDay(c,Store.today()).toString());
            }finally{h.pause().stop().destroy();}
        }
    }
    private VillageSceneView findWorld(View v){
        if(v instanceof VillageSceneView)return (VillageSceneView)v;
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){
            VillageSceneView r=findWorld(((ViewGroup)v).getChildAt(i));if(r!=null)return r;
        }return null;
    }
    @Test public void returnFromQuickRecordKeepsTheSameWorldAndRevealsNewStage() throws Exception{
        Store.prefs(c).edit().clear().commit();VillageTheme.A.choose(c);
        ActivityController<MainActivity> h=Robolectric.buildActivity(MainActivity.class).setup();
        try{
            MainActivity a=h.get();ViewGroup initial=a.findViewById(android.R.id.content);
            save(initial,"before-record.png",false,360);VillageSceneView first=findWorld(initial);assertNotNull(first);assertFalse(first.isOverview());
            h.pause();Store.updateDay(c,Store.today(),new JSONObject().put("mood",2).put("sleepMinutes",410));h.resume();
            ViewGroup returned=a.findViewById(android.R.id.content);VillageSceneView after=findWorld(returned);assertSame(first,after);
            assertEquals(2,VillageProgress.snapshot(c).stage);assertTrue("show the newly unlocked world after recording",after.isOverview());
            assertNotNull(desc(returned,"찻집 앞 돌아가기"));assertNotNull(find(returned,"잎사귀 +2"));
            save(returned,"after-record-growth.png",false,360);
        }finally{h.pause().stop().destroy();}
    }
    @Test @Config(qualifiers="ko-rKR-w320dp-h640dp-xhdpi")
    public void narrowHomeAndQuickClockStayUsableAtLargeSystemType() throws Exception {
        RuntimeEnvironment.setFontScale(1.6f);
        try {
            for(VillageTheme t:cases()){
                t.choose(c);ActivityController<MainActivity> h=Robolectric.buildActivity(MainActivity.class).setup();
                ViewGroup home=h.get().findViewById(android.R.id.content);
                float density=home.getResources().getDisplayMetrics().density;
                int w=Math.round(320*density),height=Math.round(640*density);
                home.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));home.layout(0,0,w,height);
                TextView brand=(TextView)find(home,"하루리듬");assertNotNull(brand);assertEquals("wordmark must not stack syllables in the game HUD",1,brand.getLineCount());
                for(String label:new String[]{"테마","복약 기록","마음 기록"}){
                    View v=find(home,label);assertNotNull(label,v);assertTrue(v.getMeasuredHeight()>=48*density-1);assertTrue(v.getMeasuredWidth()>=48*density-1);
                    int[] offset=new int[2];v.getLocationInWindow(offset);int[] origin=new int[2];home.getLocationInWindow(origin);
                    int x=offset[0]-origin[0];assertTrue("control clipped: "+t.name+label,x>=-1&&x+v.getMeasuredWidth()<=w+1);}
                save(home,"home-"+t.id+"-320dp-160pct.png",false,320,640);
                h.pause().stop().destroy();
                Intent req=new Intent(c,QuickLogActivity.class).putExtra("type","MEDICATION").putExtra("date",Store.today()).putExtra("scheduleId","med-morning").putExtra("label","아침 식후").putExtra("hour",8);
                ActivityController<QuickLogActivity> q=Robolectric.buildActivity(QuickLogActivity.class,req).setup();
                try{ViewGroup panel=q.get().findViewById(android.R.id.content);
                    for(int i=1;i<=12;i++)assertNotNull("accessible hour picker "+i,find(panel,i+"시"));
                    assertNotNull(find(panel,"미복용 기록"));assertNotNull(find(panel,"메모 추가"));
                }finally{q.pause().stop().destroy();}
            }
        }finally{RuntimeEnvironment.setFontScale(1f);}
    }
    @Test public void chooseThemeWithoutChangingGrowthOrEntriesAcrossRecreation()throws Exception {
        Store.prefs(c).edit().clear().commit();c.getSharedPreferences("ui",0).edit().clear().putBoolean("scene_motion",false).commit();
        assertEquals(VillageTheme.A,VillageTheme.current(c));ActivityController<MainActivity> controller=Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity a=controller.get();String today=Store.today();
        try{
            for(VillageTheme t:cases()){
                choose(a,t);assertEquals(1,VillageProgress.snapshot(c).stage);assertEquals(0,VillageProgress.snapshot(c).earned);
                VillageArt art=VillageArt.load(c,t);assertNotNull("runtime base scene missing: "+t.id,art.scene);
                assertEquals("all six stages and three decor sprites needed: "+t.id,9,art.items.length);
                save(a.findViewById(android.R.id.content),"theme-"+t.id+"-stage1.png",false,360);
                View open=find(a.getWindow().getDecorView(),"마음 기록");assertTrue(open.performClick());Intent req=Shadows.shadowOf(a).getNextStartedActivity();
                assertEquals("MOOD",req.getStringExtra("type"));ActivityController<QuickLogActivity> quick=Robolectric.buildActivity(QuickLogActivity.class,req).setup();
                try{ViewGroup slot=quick.get().findViewById(android.R.id.content);save(slot.getChildAt(0),"theme-"+t.id+"-mood.png",true,t==VillageTheme.D?268:360);
                    assertNotNull(find(slot,"메모 추가"));assertNotNull(find(slot,"건너뛰기"));}finally{quick.pause().stop().destroy();}
                View medication=find(a.getWindow().getDecorView(),"복약 기록");assertTrue(medication.performClick());
                Dialog medPicker=ShadowDialog.getLatestDialog();assertTrue(medPicker.isShowing());
                View morning=find(medPicker.getWindow().getDecorView(),"아침 식후");assertNotNull(morning);while(!morning.isClickable())morning=(View)morning.getParent();
                assertTrue(morning.performClick());Intent medReq=Shadows.shadowOf(a).getNextStartedActivity();
                assertEquals("MEDICATION",medReq.getStringExtra("type"));ActivityController<QuickLogActivity> med=Robolectric.buildActivity(QuickLogActivity.class,medReq).setup();
                try{ViewGroup slot=med.get().findViewById(android.R.id.content);save(slot.getChildAt(0),"theme-"+t.id+"-med.png",true,t==VillageTheme.D?338:360);
                    assertNotNull(find(slot,"지금 복용했어요"));}finally{med.pause().stop().destroy();}
                assertEquals("opening a sheet never logs an answer",0,VillageProgress.snapshot(c).earned);
            }
            Dialog d=picker(a);ViewGroup content=d.findViewById(android.R.id.content);save(content.getChildAt(0),"theme-picker.png",true,360);d.dismiss();
            LocalDate day=LocalDate.parse(today);for(int i=0;i<50;i++)Store.updateDay(c,day.minusDays(i).toString(),new JSONObject().put("mood",1+i%5));
            assertTrue(VillageProgress.buy(c,"bench"));assertTrue(VillageProgress.buy(c,"lantern"));assertTrue(VillageProgress.buy(c,"flowerbed"));
            int balance=VillageProgress.snapshot(c).available;String original=Store.getDay(c,today).toString();
            for(VillageTheme t:cases()){
                choose(a,t);a=controller.recreate().get();assertEquals(t,VillageTheme.current(c));assertEquals(7,VillageProgress.snapshot(c).stage);
                assertEquals(50,VillageProgress.snapshot(c).earned);assertEquals(balance,VillageProgress.snapshot(c).available);
                assertTrue(VillageProgress.snapshot(c).hasDecoration("bench"));assertEquals(original,Store.getDay(c,today).toString());
                save(a.findViewById(android.R.id.content),"theme-"+t.id+"-stage7.png",false,360);
            }
        }finally{controller.pause().stop().destroy();}
    }
}
