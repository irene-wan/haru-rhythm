package com.harurhythm.app;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.time.*;
import java.util.*;
import org.json.*;
import org.junit.*;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowDialog;

/** External observation-only companion to the immutable 3.3 native capture driver. Synthetic data only. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class Ux34JourneyProbe {
 Context c; File out; String d; TimeZone tz;
 @Before public void fresh(){c=RuntimeEnvironment.getApplication();String p=System.getenv("HARU_CAPTURE_DIR");assertNotNull(p);out=new File(p,"ux34");assertTrue(out.isDirectory()||out.mkdirs());tz=TimeZone.getDefault();int o=Math.floorMod(12-LocalTime.now(ZoneOffset.UTC).getHour()+12,24)-12;TimeZone.setDefault(TimeZone.getTimeZone(ZoneOffset.ofHours(o)));d=Store.today();Store.prefs(c).edit().clear().commit();c.getSharedPreferences("ui",0).edit().clear().putBoolean("scene_motion",false).commit();Store.ensureDefaults(c);}
 @After public void after(){TimeZone.setDefault(tz);RuntimeEnvironment.setFontScale(1f);}
 private static View root(Activity a){return a.findViewById(android.R.id.content);}
 private static ViewGroup content(Activity a){return a.findViewById(android.R.id.content);}
 private static int ex(int n){return View.MeasureSpec.makeMeasureSpec(n,View.MeasureSpec.EXACTLY);}
 private static void pump(long ms){Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(ms));}
 private static void size(View v,int w,int h,boolean sheet){v.measure(ex(w),View.MeasureSpec.makeMeasureSpec(h,sheet?View.MeasureSpec.AT_MOST:View.MeasureSpec.EXACTLY));v.layout(0,0,w,v.getMeasuredHeight());}
 private static JSONArray nodes(View v)throws Exception{JSONArray list=new JSONArray();tree(v,list);return list;}
 private static void tree(View v,JSONArray arr)throws Exception{if(v.getVisibility()!=View.VISIBLE)return;String text=v instanceof TextView?String.valueOf(((TextView)v).getText()):"";String desc=v.getContentDescription()==null?"":v.getContentDescription().toString();if(!text.isEmpty()||!desc.isEmpty()){Rect r=new Rect();boolean visible=v.getGlobalVisibleRect(r);JSONObject jo=new JSONObject().put("text",text).put("desc",desc).put("enabled",v.isEnabled()).put("selected",v.isSelected()).put("visibleRect",visible?r.toShortString():"offscreen");arr.put(jo);}if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)tree(g.getChildAt(i),arr);}}
 private void record(String n,String s)throws Exception{try(java.io.Writer w=new OutputStreamWriter(new FileOutputStream(new File(out,n+".txt")),java.nio.charset.StandardCharsets.UTF_8)){w.write(s);}}
 private void capture(Activity a,String n,int wd,int hd,boolean sheet)throws Exception{View v=sheet?content(a).getChildAt(0):root(a);float den=a.getResources().getDisplayMetrics().density;int w=Math.round(wd*den),h=Math.round(hd*den);size(v,w,h,sheet);Bitmap b=Bitmap.createBitmap(w,v.getHeight(),Bitmap.Config.ARGB_8888);try(FileOutputStream f=new FileOutputStream(new File(out,n+".png"))){Canvas cv=new Canvas(b);cv.drawColor(0xfffaf9f3);v.draw(cv);assertTrue(b.compress(Bitmap.CompressFormat.PNG,100,f));}finally{b.recycle();}record(n,nodes(v).toString(1));}
 interface Predicate{boolean ok(View v);}
 private static View find(View v,Predicate pred){if(v==null||v.getVisibility()!=View.VISIBLE)return null;if(pred.ok(v))return v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View x=find(g.getChildAt(i),pred);if(x!=null)return x;}}return null;}
 private static View text(View r,String s){return find(r,v->v instanceof TextView&&s.contentEquals(((TextView)v).getText()));}
 private static View desc(View r,String s){return find(r,v->v.getContentDescription()!=null&&v.getContentDescription().toString().contains(s));}
 private static void click(View v){assertNotNull("visible semantic action",v);while(!v.isClickable()&&v.getParent() instanceof View)v=(View)v.getParent();assertTrue("action enabled",v.isEnabled());assertTrue("action handled",v.performClick());}
 private static void score(Activity a,int n){click(desc(root(a),", "+n+"점, "));}
 private ActivityController<MainActivity> home(String page){Bundle s=new Bundle();s.putBoolean("village","village".equals(page));s.putBoolean("settings","settings".equals(page));return Robolectric.buildActivity(MainActivity.class).create(s).start().restoreInstanceState(s).postCreate(s).resume().visible();}
 private ActivityController<QuickLogActivity> quick(String typ,String id,String label,int hour){return Robolectric.buildActivity(QuickLogActivity.class,new Intent(c,QuickLogActivity.class).putExtra("type",typ).putExtra("date",d).putExtra("scheduleId",id).putExtra("label",label).putExtra("hour",hour)).setup();}
 private static <T extends Activity> void close(ActivityController<T> a){a.pause().stop().destroy();}
 private void touch(View r,VillageSceneView world,float nx,float ny){int[] a=new int[2],z=new int[2];r.getLocationInWindow(a);world.getLocationInWindow(z);float x=z[0]-a[0]+world.camera.x(nx),y=z[1]-a[1]+world.camera.y(ny);assertTrue("within touch surface",x>=0&&x<r.getWidth()&&y>=0&&y<r.getHeight());long ms=SystemClock.uptimeMillis();for(int act:new int[]{0,1}){MotionEvent e=MotionEvent.obtain(ms,ms+25*act,act,x,y,0);try{assertTrue("real root receives tap",r.dispatchTouchEvent(e));}finally{e.recycle();}}}
 @Test public void homeFreshAfterHintAndSelection()throws Exception{ActivityController<MainActivity> q=home("village");try{MainActivity a=q.get();capture(a,"01-first",360,780,false);pump(9000);capture(a,"02-returning",360,780,false);VillageSceneView v=(VillageSceneView)find(root(a),x->x instanceof VillageSceneView);assertNotNull(v);RectF p=v.art.game.hotspots.get("starter");touch(root(a),v,p.centerX(),p.centerY());capture(a,"03-place",360,780,false);record("03-data",Store.getDay(c,d).toString());assertTrue(Store.getDays(c,d,d).isEmpty());}finally{close(q);}}
 @Test @Config(qualifiers="ko-rKR-w320dp-h640dp-xhdpi") public void compactAfterHint()throws Exception{RuntimeEnvironment.setFontScale(1.4f);ActivityController<MainActivity> q=home("village");try{capture(q.get(),"04-compact-first",320,640,false);pump(9000);capture(q.get(),"05-compact-returning",320,640,false);}finally{close(q);}}
 @Test public void moodReturnAndGuide()throws Exception{ActivityController<MainActivity> q=home("village");MainActivity a=q.get();ActivityController<QuickLogActivity> z=null;try{capture(a,"06-before-save",360,780,false);click(text(root(a),"마음 기록"));Intent i=Shadows.shadowOf(a).getNextStartedActivity();assertNotNull("launch to mood",i);q.pause();z=Robolectric.buildActivity(QuickLogActivity.class,i).setup();QuickLogActivity m=z.get();score(m,2);capture(m,"07-mood-step2",348,700,true);score(m,4);capture(m,"08-mood-step3",348,700,true);score(m,3);assertTrue(m.isFinishing());JSONObject s=Store.getDay(c,d);assertEquals(2,s.getInt("mood"));assertEquals(4,s.getInt("energy"));assertEquals(3,s.getInt("pleasure"));close(z);z=null;q.resume().visible();capture(a,"09-home-post-save",360,780,false);pump(9000);capture(a,"10-home-late",360,780,false);View guide=text(root(a),"마을 수첩");if(guide!=null){click(guide);Dialog g=ShadowDialog.getLatestDialog();assertNotNull(g);record("11-guide",nodes(g.getWindow().getDecorView()).toString(1));View option=text(g.getWindow().getDecorView(),"마을 꾸미기");if(option!=null){click(option);Dialog de=ShadowDialog.getLatestDialog();assertNotNull(de);record("12-decorate",nodes(de.getWindow().getDecorView()).toString(1));de.dismiss();}else g.dismiss();}
 }finally{if(z!=null)close(z);close(q);}}
 @Test public void mixedDiaryAndReminder()throws Exception{Store.updateDay(c,d,new JSONObject().put("mood",2).put("energy",4).put("pleasure",3).put("sleepMinutes",420));Store.saveMedication(c,d,"med-morning","아침 식후",9,"taken");ActivityController<MainActivity> q=home("day");try{capture(q.get(),"13-mixed-diary",360,780,false);View prev=desc(root(q.get()),"이전 날짜");if(prev==null)prev=desc(root(q.get()),"전날");if(prev!=null){click(prev);capture(q.get(),"14-previous-day",360,780,false);View t=text(root(q.get()),"오늘");if(t!=null)click(t);}assertEquals(420,Store.getDay(c,d).getInt("sleepMinutes"));}finally{close(q);}q=home("settings");try{capture(q.get(),"15-reminders-off",360,780,false);}finally{close(q);}List<Schedule>s=Store.getSchedules(c);for(Schedule i:s)if(i.id.equals("med-evening"))i.enabled=true;Store.saveSchedules(c,s);q=home("settings");try{capture(q.get(),"16-reminders-enabled-without-permission",360,780,false);}finally{close(q);}}
 @Test public void bothMedicationNotificationsSpecificActualHour()throws Exception{android.app.Application app=RuntimeEnvironment.getApplication();Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS);List<Schedule> cs=Store.getSchedules(c);for(Schedule s:cs)if(s.type.equals(Schedule.MEDICATION))s.enabled=true;Store.saveSchedules(c,cs);for(String id:new String[]{"med-morning","med-evening"}){boolean pm=id.equals("med-evening");assertTrue(ReminderScheduler.showNow(c,id));android.app.Notification n=Shadows.shadowOf(c.getSystemService(NotificationManager.class)).getNotification(id+"@"+d,1);assertNotNull(n);Intent i=Shadows.shadowOf(n.contentIntent).getSavedIntent();ActivityController<QuickLogActivity> m=Robolectric.buildActivity(QuickLogActivity.class,i).setup();try{capture(m.get(),pm?"18-pm":"17-am",348,700,true);click(desc(root(m.get()),(pm?"오후 ":"오전 ")+"9시 복용 기록"));assertTrue(m.get().isFinishing());}finally{close(m);}}
 JSONArray entries=Store.getDay(c,d).getJSONArray("meds");assertEquals(2,entries.length());boolean am=false,pm=false;for(int j=0;j<entries.length();j++){JSONObject r=entries.getJSONObject(j);if("med-morning".equals(r.getString("scheduleId")))am=r.getInt("hour")==9;if("med-evening".equals(r.getString("scheduleId")))pm=r.getInt("hour")==21;}assertTrue(am&&pm);record("18-dose-data",entries.toString());ActivityController<QuickLogActivity> m=quick("MEDICATION","med-evening","저녁 식후",19);try{capture(m.get(),"19-existing-dose",348,700,true);}finally{close(m);}}
}
