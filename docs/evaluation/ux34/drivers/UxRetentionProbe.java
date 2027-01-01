package com.harurhythm.app;
import android.app.*;import android.content.*;import android.os.*;import android.view.*;import android.widget.*;
import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;
import org.robolectric.*;import org.robolectric.android.controller.*;import org.robolectric.annotation.*;import org.robolectric.shadows.ShadowDialog;
import java.util.*;import java.time.*;import java.io.File;
@RunWith(RobolectricTestRunner.class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk=33,qualifiers="ko-rKR-w320dp-h640dp-xhdpi")
public class UxRetentionProbe {
 interface Match{boolean yes(View v);}
 static View find(View v,Match p){if(v==null||v.getVisibility()!=View.VISIBLE)return null;if(p.yes(v))return v;if(v instanceof ViewGroup)for(int j=0;j<((ViewGroup)v).getChildCount();j++){View z=find(((ViewGroup)v).getChildAt(j),p);if(z!=null)return z;}return null;}
 static View r(Activity a){return a.findViewById(android.R.id.content);}
 static View label(View v,String s){return find(v,t->t instanceof TextView&&s.contentEquals(((TextView)t).getText()));}
 static void click(View v){assertNotNull(v);while(!v.isClickable()&&v.getParent() instanceof View)v=(View)v.getParent();assertTrue(v.performClick());}
 static void nav(Activity a,String s){View t=find(r(a),e->e.getContentDescription()!=null&&e.getContentDescription().toString().split(",")[0].equals(s)&&e.isClickable());click(t);}
 static void layout(MainActivity a){View r=r(a);int w=640,h=1280;for(int z=0;z<2;z++){r.measure(View.MeasureSpec.makeMeasureSpec(w,1073741824),View.MeasureSpec.makeMeasureSpec(h,1073741824));r.layout(0,0,w,h);Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(60));}}
 static ScrollView sc(Activity a){return (ScrollView)find(r(a),v->v instanceof ScrollView);}
 static VillageSceneView scene(Activity a){return (VillageSceneView)find(r(a),v->v instanceof VillageSceneView);}
 @Test public void captureCancelCameraAndTwoScrollPositions()throws Exception{
  RuntimeEnvironment.setFontScale(1.4f);Context c=RuntimeEnvironment.getApplication();Store.prefs(c).edit().clear().commit();c.getSharedPreferences("ui",0).edit().clear().putBoolean("scene_motion",false).commit();
  ActivityController<MainActivity> k=Robolectric.buildActivity(MainActivity.class).setup();
  try{MainActivity a=k.get();layout(a);VillageSceneView orig=scene(a);assertTrue(orig.isCourtyard());click(label(r(a),"마을 수첩"));Dialog g=ShadowDialog.getLatestDialog();assertTrue(g.isShowing());click(label(g.getWindow().getDecorView(),"마을 전체 보기"));assertFalse(orig.isCourtyard());boolean beforeCamera=orig.isOverview();float x=orig.actor.x,y=orig.actor.y;
   click(label(r(a),"마음 기록"));Intent i=Shadows.shadowOf(a).getNextStartedActivity();assertNotNull(i);k.pause();ActivityController<QuickLogActivity> q=Robolectric.buildActivity(QuickLogActivity.class,i).setup();View close=find(r(q.get()),e->e.getContentDescription()!=null&&e.getContentDescription().toString().startsWith("저장하지 않고 기록창 닫기"));click(close);assertTrue(q.get().isFinishing());q.pause().stop().destroy();k.resume().visible();layout(a);assertEquals(beforeCamera,scene(a).isOverview());assertEquals(x,scene(a).actor.x,.001f);assertEquals(y,scene(a).actor.y,.001f);assertTrue(Store.getDays(c,Store.today(),Store.today()).isEmpty());
   nav(a,"하루 기록");layout(a);ScrollView day=sc(a);assertNotNull(day);day.scrollTo(0,144);int dy=day.getScrollY();nav(a,"알림 설정");layout(a);ScrollView set=sc(a);assertNotNull(set);set.scrollTo(0,220);int sy=set.getScrollY();nav(a,"하루 기록");layout(a);assertEquals("restore diary separately",dy,sc(a).getScrollY());nav(a,"알림 설정");layout(a);assertEquals("restore settings separately",sy,sc(a).getScrollY());nav(a,"내 마을");layout(a);assertEquals(beforeCamera,scene(a).isOverview());assertEquals(x,scene(a).actor.x,.001f);System.out.println("UX34_REAL_RETENTION originalCamera="+beforeCamera+" realCamera="+scene(a).isOverview()+" diarySavedPixels="+dy+" settingsSavedPixels="+sy+" canceledSheetWroteNothing=true");
  }finally{k.pause().stop().destroy();RuntimeEnvironment.setFontScale(1f);}
 }
}
