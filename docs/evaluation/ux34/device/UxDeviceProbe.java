package haru.ux.audit;

import android.app.Activity;
import android.app.Dialog;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.util.*;
import org.json.*;

/** Disposable emulator-only external instrumentation. No patient data, no network, no chooser.
 * seed refuses existing records; verification obtains only this synthetic fixture's preview PDFs. */
public final class UxDeviceProbe extends Instrumentation {
 private static final String TARGET="com.harurhythm.app.next",MARK="haru-rhythm-ux34-disposable-2026-01-12", NOTE="HARU34_PRIVATE_NOTE_48ZX",END="2026-01-12";
 private Bundle args;private Context target;private Class<?> store;private SharedPreferences prefs;
 @Override public void onCreate(Bundle a){super.onCreate(a);args=a==null?new Bundle():a;start();}
 private void need(boolean v,String why){if(!v)throw new AssertionError(why);}
 private static String sha(byte[] b)throws Exception{StringBuilder s=new StringBuilder();for(byte x:MessageDigest.getInstance("SHA-256").digest(b))s.append(String.format(Locale.ROOT,"%02x",x&255));return s.toString();}
 private Object call(String m,Class<?>[] types,Object... args)throws Exception{return store.getMethod(m,types).invoke(null,args);}
 private void guard()throws Exception{target=getTargetContext();need(TARGET.equals(target.getPackageName()),"wrong target (refusing)");need(Build.VERSION.SDK_INT==28&&("goldfish".equals(Build.HARDWARE)||"ranchu".equals(Build.HARDWARE)),"requires disposable AOSP API28 software emulator, refusing");need("YES".equals(args.getString("syntheticOnly")),"requires explicit syntheticOnly YES");prefs=target.getSharedPreferences("haru_diary_v1",0);store=Class.forName("com.harurhythm.app.Store",false,target.getClassLoader());}
 private void checkMarker(){need(MARK.equals(target.getSharedPreferences("UX34_REPORT_TEST_ONLY",0).getString("probe","")),"no test fixture marker");}
 private void seed()throws Exception{
  if(MARK.equals(target.getSharedPreferences("UX34_REPORT_TEST_ONLY",0).getString("probe",""))){validate();return;}
  for(String k:prefs.getAll().keySet())need(!k.startsWith("day:"),"existing diary; refusing to seed, never clear real records");
  List<?> schedules=(List<?>)call("getSchedules",new Class<?>[]{Context.class},target);
  need(schedules.size()==5,"non-default setup; refusing");boolean found=false;
  for(Object s:schedules){Class<?> cls=s.getClass();if("mood-noon".equals(cls.getField("id").get(s))){cls.getField("enabled").setBoolean(s,true);cls.getField("hour").setInt(s,13);cls.getField("minute").setInt(s,7);found=true;}}
  need(found,"expected synthetic schedule");call("saveSchedules",new Class<?>[]{Context.class,List.class},target,schedules);
  LocalDate e=LocalDate.parse(END);Class<?>[] write={Context.class,String.class,JSONObject.class}, dose={Context.class,String.class,String.class,String.class,int.class,String.class};
  for(int i=0;i<7;i++){if(i==2||i==5)continue;String day=e.minusDays(6-i).toString();call("updateDay",write,target,day,new JSONObject().put("mood",(i+2)%5+1).put("energy",(i+1)%5+1).put("pleasure",(i+3)%5+1).put("sleepMinutes",300+i*30).put("walkMinutes",i==0?0:15*i).put("sunlightMinutes",20*i));call("saveMedication",dose,target,day,"sample","아침 식후",8,"taken");}
  call("updateDay",write,target,END,new JSONObject().put("mood",2).put("energy",4).put("pleasure",3));call("saveMedication",dose,target,END,"sample-evening","저녁 식후",-1,"skipped");call("appendNote",new Class<?>[]{Context.class,String.class,String.class},target,END,NOTE);
  need(target.getSharedPreferences("UX34_REPORT_TEST_ONLY",0).edit().putString("probe",MARK).commit(),"marker commit");validate();
 }
 private void validate()throws Exception{
  checkMarker();LocalDate e=LocalDate.parse(END);int days=0;for(String k:prefs.getAll().keySet())if(k.startsWith("day:"))days++;need(days==5,"unexpected days count; refusing PDF of unrelated records");for(int i=0;i<7;i++){
   String s=e.minusDays(6-i).toString();JSONObject j=(JSONObject)call("getDay",new Class<?>[]{Context.class,String.class},target,s);
   if(i==2||i==5){need(j.length()==1,"missing days changed");continue;}
   need(j.optInt("mood")==((i==6)?2:(i+2)%5+1)&&j.optInt("energy")==((i==6)?4:(i+1)%5+1)&&j.optInt("sleepMinutes")==300+i*30&&j.optInt("walkMinutes")==15*i,"record mismatch");
   need(j.optInt("pleasure")==((i==6)?3:(i+3)%5+1)&&j.optInt("sunlightMinutes")==20*i,"score or sunlight mismatch");
   JSONArray meds=j.getJSONArray("meds");need(meds.length()==(i==6?2:1),"dose count");boolean morning=false,skip=false;for(int z=0;z<meds.length();z++){JSONObject m=meds.getJSONObject(z);if("sample".equals(m.getString("scheduleId")))morning="taken".equals(m.optString("status"))&&m.optInt("hour")==8;if("sample-evening".equals(m.getString("scheduleId")))skip="skipped".equals(m.optString("status"))&&!m.has("hour");}need(morning&&(i!=6||skip),"dose+hour or deliberate skip changed");need(i==6?NOTE.equals(j.optString("note")):!j.has("note"),"unexpected synthetic memo");
  }
  int enabled=0;for(Object o:(List<?>)call("getSchedules",new Class<?>[]{Context.class},target)){Class<?> k=o.getClass();if(k.getField("enabled").getBoolean(o)){enabled++;need("mood-noon".equals(k.getField("id").get(o))&&k.getField("hour").getInt(o)==13&&k.getField("minute").getInt(o)==7,"custom schedule changed");}}
  need(enabled==1,"enabled schedule count");
 }
 private static Object field(Object obj,String key)throws Exception{Field f=obj.getClass().getDeclaredField(key);f.setAccessible(true);return f.get(obj);}
 private interface Ui<T>{T run()throws Exception;}
 private <T>T ui(Ui<T> f)throws Exception{Object[] val=new Object[1];Throwable[] err=new Throwable[1];runOnMainSync(()->{try{val[0]=f.run();}catch(Throwable x){err[0]=x;}});if(err[0]!=null)throw new RuntimeException(err[0]);return (T)val[0];}
 private static View find(View v,String name){if(v==null||v.getVisibility()!=View.VISIBLE)return null;if(v instanceof TextView&&name.contentEquals(((TextView)v).getText()))return v;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View r=find(g.getChildAt(i),name);if(r!=null)return r;}}return null;}
 private Uri ready(Dialog dlg,Uri prior)throws Exception{long until=SystemClock.elapsedRealtime()+120000;while(SystemClock.elapsedRealtime()<until){
   Uri u=ui(()->{View send=find(dlg.getWindow().getDecorView(),"이 PDF 공유하기");if(send==null||!send.isEnabled())return null;return (Uri)field(dlg,"owned");});if(u!=null&&!u.equals(prior))return u;SystemClock.sleep(200);
  }throw new IOException("timeout waiting for native PDF preview");}
 private static byte[] bytes(InputStream in)throws IOException{try(InputStream src=in;ByteArrayOutputStream dst=new ByteArrayOutputStream()){byte[] b=new byte[8192];int r;while((r=src.read(b))!=-1)dst.write(b,0,r);return dst.toByteArray();}}
 private String capture(Uri u,File folder,String title)throws Exception{need((TARGET+".reports").equals(u.getAuthority()),"wrong report authority");int n;try(ParcelFileDescriptor fd=target.getContentResolver().openFileDescriptor(u,"r");PdfRenderer dr=new PdfRenderer(fd)){n=dr.getPageCount();}need(n>0,"empty PDF");byte[] b=bytes(target.getContentResolver().openInputStream(u));need(b.length>1000&&new String(b,0,5,StandardCharsets.US_ASCII).equals("%PDF-"),"invalid report");try(FileOutputStream os=new FileOutputStream(new File(folder,title+".pdf"))){os.write(b);}return title+" pages="+n+" sha256="+sha(b)+" bytes="+b.length;}
 private String verify()throws Exception{validate();
  File output=new File(target.getExternalFilesDir(null),"ux34-synthetic-proof");need(output.isDirectory()||output.mkdirs(),"proof directory");
  Intent report=new Intent();report.setClassName(TARGET,"com.harurhythm.app.ReportActivity");report.putExtra("endDate",END);report.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);
  Activity a=startActivitySync(report);Dialog dlg=null;try{
   dlg=ui(()->{View review=find(a.getWindow().getDecorView(),"진료용 PDF 미리보기");need(review!=null&&review.isEnabled(),"visible enabled preview button");need(review.performClick(),"open preview");return (Dialog)field(a,"preview");});final Dialog modal=dlg;
   need(modal!=null&&ui(()->modal.isShowing()),"real preview not shown");CheckBox box=ui(()->(CheckBox)find(modal.getWindow().getDecorView(),"개인 메모도 PDF에 포함"));need(box!=null&&!ui(()->box.isChecked()),"private notes not default excluded");
   Uri u0=ready(modal,null);String a0=capture(u0,output,"default");ui(()->{need(box.performClick()&&box.isChecked(),"actual memo opt-in click failed");return null;});Uri u1=ready(modal,u0);String a1=capture(u1,output,"optin");validate();return "fixture=5/7; exact 2/4/3, 0 vs missing, 8h dose+skip, custom 13:07 retained; approved preview opened, defaultUnchecked=true, real user-equivalent checkbox click=true; "+a0+"; "+a1+"; no share chooser opened; output="+output;
  }finally{Dialog finalDialog=dlg;ui(()->{if(finalDialog!=null)finalDialog.dismiss();a.finish();return null;});}}
 @Override public void onStart(){Bundle result=new Bundle();try{guard();String mode=args.getString("mode","verify");String msg;if("seed".equals(mode)){seed();msg="seeded five synthetic days and one customized schedule";}else if("inspect".equals(mode)){validate();msg="five synthetic records/dose/note/settings still match";}else{need("verify".equals(mode),"unknown mode");msg=verify();}result.putString("stream","\nUX34_DEVICE_OK "+mode+" "+msg+"\n");finish(Activity.RESULT_OK,result);}
 catch(Throwable t){java.io.StringWriter s=new java.io.StringWriter();t.printStackTrace(new java.io.PrintWriter(s));result.putString("stream","\nUX34_DEVICE_FAILURE "+s+"\n");finish(Activity.RESULT_CANCELED,result);}}
}
