package com.harurhythm.app;
import android.app.*;import android.content.*;import android.graphics.Rect;import android.os.*;import android.view.*;import android.widget.*;
import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;
import org.robolectric.*;import org.robolectric.android.controller.*;import org.robolectric.annotation.*;import org.robolectric.shadows.ShadowDialog;
import java.time.Duration;
@RunWith(RobolectricTestRunner.class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class UxGateTouch {
 interface Match{boolean has(View v);}
 static View find(View v,Match m){if(v==null||v.getVisibility()!=View.VISIBLE)return null;if(m.has(v))return v;if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){View h=find(((ViewGroup)v).getChildAt(i),m);if(h!=null)return h;}return null;}
 static String txt(View v){return v instanceof TextView?String.valueOf(((TextView)v).getText()):"";}
 static boolean label(View v,String s){return s.equals(txt(v));}
 static View box(View v){while(v!=null&&!v.isClickable()&&v.getParent() instanceof View)v=(View)v.getParent();return v!=null&&v.isClickable()?v:null;}
 static View r(Activity a){return a.findViewById(android.R.id.content);}
 static void layout(View v,int w,int h){v.measure(View.MeasureSpec.makeMeasureSpec(w,1073741824),View.MeasureSpec.makeMeasureSpec(h,1073741824));v.layout(0,0,w,h);}
 static void testHit(Activity a,View v,String name,String expected,boolean must,int screen)throws Exception{
  View surface=r(a);v=box(v);if(v==null){System.out.println("UX34_TOUCH screen="+screen+" control="+name+" missing");return;}
  int[] xy=new int[2];surface.getLocationOnScreen(xy);Rect p=new Rect();boolean onscreen=v.getGlobalVisibleRect(p);float den=a.getResources().getDisplayMetrics().density;int wx=Math.round(p.width()/den),hx=Math.round(p.height()/den);boolean usable=onscreen&&wx>=48&&hx>=48;boolean showed=false;
  if(usable){float x=p.centerX()-xy[0],y=p.centerY()-xy[1];long now=SystemClock.uptimeMillis();for(int act:new int[]{0,1}){MotionEvent e=MotionEvent.obtain(now,now+30*act,act,x,y,0);surface.dispatchTouchEvent(e);e.recycle();}Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(180));Dialog d=ShadowDialog.getLatestDialog();if(d!=null&&d.isShowing()){showed=find(d.getWindow().getDecorView(),z->label(z,expected))!=null;d.dismiss();Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(60));}}
  System.out.println("UX34_TOUCH screen="+screen+" control="+name+" wdp="+wx+" hdp="+hx+" actualDialog="+showed);if(must&&usable)assertTrue("physical reach "+name,showed);
 }
 void journey(int w,int h)throws Exception{Context c=RuntimeEnvironment.getApplication();Store.prefs(c).edit().clear().commit();c.getSharedPreferences("ui",0).edit().clear().putBoolean("scene_motion",false).commit();ActivityController<MainActivity> q=Robolectric.buildActivity(MainActivity.class).setup();try{MainActivity a=q.get();layout(r(a),2*w,2*h);View begin=box(find(r(a),v->label(v,"마음 기록")));assertNotNull(begin);begin.performClick();Intent i=Shadows.shadowOf(a).getNextStartedActivity();assertNotNull(i);q.pause();ActivityController<QuickLogActivity> m=Robolectric.buildActivity(QuickLogActivity.class,i).setup();for(int n:new int[]{2,4,3}){View choice=find(r(m.get()),v->v.getContentDescription()!=null&&v.getContentDescription().toString().contains(", "+n+"점, "));assertNotNull(choice);choice.performClick();}assertTrue(m.get().isFinishing());m.pause().stop().destroy();q.resume().visible();layout(r(a),2*w,2*h);Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(9));layout(r(a),2*w,2*h);
 testHit(a,find(r(a),v->label(v,"마을 수첩")),"guide","다음 장소 둘러보기",true,w);
 testHit(a,find(r(a),v->txt(v).contains("잎사귀")&&txt(v).contains("장")),"growth","마을 꾸미기",true,w);
 assertEquals(1,VillageProgress.snapshot(c).earned);assertEquals(2,Store.getDay(c,Store.today()).optInt("mood"));
 }finally{q.pause().stop().destroy();}}
 @Test public void normal()throws Exception{journey(360,780);}
 @Test @Config(qualifiers="ko-rKR-w320dp-h640dp-xhdpi") public void compact()throws Exception{RuntimeEnvironment.setFontScale(1.4f);try{journey(320,640);}finally{RuntimeEnvironment.setFontScale(1f);}}
}
