package com.harurhythm.app;

import android.content.*;
import android.graphics.*;
import android.view.View;
import android.view.ViewGroup;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import java.io.*;
import static org.junit.Assert.*;

/** Opt-in actual Android View renders (not Samsung-device screenshots); synthetic records only. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=33,qualifiers="ko-rKR-w360dp-h780dp-xhdpi")
public class QuickLetterScreensTest {
    private static Bitmap drawPortrait(View view){
        Bitmap bm=Bitmap.createBitmap(view.getWidth(),view.getHeight(),Bitmap.Config.ARGB_8888);
        view.draw(new Canvas(bm));return bm;
    }
    @Test public void popupPortraitActuallyMovesAndHonorsQuietMotionPreference(){
        Context c=RuntimeEnvironment.getApplication();
        SharedPreferences prefs=c.getSharedPreferences("ui",Context.MODE_PRIVATE);
        prefs.edit().putBoolean("scene_motion",true).commit();
        BrushTailPortraitView portrait=new BrushTailPortraitView(c);
        portrait.measure(View.MeasureSpec.makeMeasureSpec(164,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(164,View.MeasureSpec.EXACTLY));
        portrait.layout(0,0,164,164);
        Bitmap initial=drawPortrait(portrait);boolean motion=false;
        for(int i=0;i<44&&!motion;i++){
            org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMillis(100));
            Bitmap next=drawPortrait(portrait);motion|=!initial.sameAs(next);next.recycle();
        }
        initial.recycle();assertTrue("portrait must visibly animate over time",motion);
        prefs.edit().putBoolean("scene_motion",false).commit();
        Bitmap still=drawPortrait(portrait);
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofSeconds(2));
        Bitmap repeat=drawPortrait(portrait);
        assertTrue("quiet motion must freeze the same character pose",still.sameAs(repeat));still.recycle();repeat.recycle();
    }
    private static View search(View v,java.util.function.Predicate<View> ok){
        if(ok.test(v))return v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){
            View child=search(g.getChildAt(i),ok);if(child!=null)return child;
        }}return null;
    }
    private static void saveView(View v,String filename)throws Exception{
        String dir=System.getenv("HARU_CAPTURE_DIR");if(dir==null||dir.isEmpty())return;
        // View.draw(Canvas) is normally called by its parent with the child's scroll offset applied.
        Bitmap bitmap=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(bitmap);canvas.translate(-v.getScrollX(),-v.getScrollY());v.draw(canvas);
        try(OutputStream out=new FileOutputStream(new File(dir,filename))){assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,out));}
        finally{bitmap.recycle();}
    }
    @Test @Config(qualifiers="ko-rKR-w320dp-h640dp-xhdpi")
    public void largeTextSheetRetainsFiveReadableAnswersAndScrollableActions()throws Exception{
        RuntimeEnvironment.setFontScale(1.6f);
        try{
            Context c=RuntimeEnvironment.getApplication();
            Intent i=new Intent(c,QuickLogActivity.class).putExtra("type","MOOD").putExtra("date",Store.today());
            org.robolectric.android.controller.ActivityController<QuickLogActivity> host=Robolectric.buildActivity(QuickLogActivity.class,i).setup();
            try{
                QuickLogActivity a=host.get();android.widget.ScrollView sc=(android.widget.ScrollView)((ViewGroup)a.findViewById(android.R.id.content)).getChildAt(0);
                float density=sc.getResources().getDisplayMetrics().density;
                int w=Math.round(320*density),h=Math.round(520*density);
                sc.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.AT_MOST));
                sc.layout(0,0,w,sc.getMeasuredHeight());assertTrue(sc.getHeight()<=h);
                android.widget.TextView heading=(android.widget.TextView)search(sc,v->v instanceof android.widget.TextView&&v.getContentDescription()!=null&&v.getContentDescription().toString().startsWith("질문 1 / 3. "));
                assertNotNull(heading);assertEquals("지금 기분은 어때요?",heading.getText().toString());
                android.text.Layout titleLines=heading.getLayout();assertNotNull(titleLines);
                for(int line=1;line<titleLines.getLineCount();line++){
                    int ix=titleLines.getLineStart(line);
                    assertTrue("Korean question word split at "+ix,ix>0&&(Character.isWhitespace(heading.getText().charAt(ix-1))||Character.isWhitespace(heading.getText().charAt(ix))));
                }

                for(int n=1;n<=5;n++){
                    final String score="기분, "+n+"점, ";
                    android.widget.Button b=(android.widget.Button)search(sc,v->v instanceof android.widget.Button&&v.getContentDescription()!=null&&v.getContentDescription().toString().startsWith(score));
                    assertNotNull(b);assertTrue(b.getMeasuredHeight()>=Math.round(48*density));
                    android.text.Layout lines=b.getLayout();assertNotNull(lines);assertTrue(lines.getLineEnd(lines.getLineCount()-1)>=b.getText().length());
                    assertTrue("answer text clips",lines.getHeight()<=b.getHeight()-b.getCompoundPaddingTop()-b.getCompoundPaddingBottom());
                }
                saveView(sc,"letter-mood-320dp-160pct.png");
                android.widget.Button skip=(android.widget.Button)search(sc,v->v instanceof android.widget.Button&&"건너뛰기".contentEquals(((android.widget.Button)v).getText()));
                assertNotNull(skip);sc.fullScroll(View.FOCUS_DOWN);sc.scrollTo(0,sc.getChildAt(0).getHeight());
                Rect r=new Rect(0,0,skip.getWidth(),skip.getHeight());sc.offsetDescendantRectToMyCoords(skip,r);
                assertTrue("skip reachable in same scroll container",r.bottom<=sc.getScrollY()+sc.getHeight()+1);
                assertTrue(skip.getHeight()>=48*density-1);assertFalse(Store.getDay(c,Store.today()).has("mood"));
                saveView(sc,"letter-mood-320dp-160pct-footer.png");
            }finally{host.pause().stop().destroy();}
        }finally{RuntimeEnvironment.setFontScale(1f);}
    }
    @Test public void renderSyntheticLetters()throws Exception{
        String path=System.getenv("HARU_CAPTURE_DIR");Assume.assumeTrue(path!=null&&!path.isEmpty());
        File dir=new File(path);assertTrue(dir.mkdirs()||dir.isDirectory());
        Context context=RuntimeEnvironment.getApplication();
        for(String type:new String[]{"MOOD","MEDICATION","SLEEP","WALK"}){
            Intent i=new Intent(context,QuickLogActivity.class).putExtra("type",type).putExtra("date",Store.today())
                .putExtra("scheduleId","sample-"+type).putExtra("hour",8).putExtra("label","아침 식후");
            QuickLogActivity a=Robolectric.buildActivity(QuickLogActivity.class,i).setup().get();
            assertFalse(a.isFinishing());
            View v=((ViewGroup)a.findViewById(android.R.id.content)).getChildAt(0);float d=a.getResources().getDisplayMetrics().density;
            int width=Math.round(348*d),limit=Math.round(700*d);
            v.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(limit,View.MeasureSpec.AT_MOST));
            v.layout(0,0,width,v.getMeasuredHeight());assertTrue(v.getHeight()>0);
            Bitmap bm=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888);v.draw(new Canvas(bm));
            File out=new File(dir,"letter-"+type.toLowerCase(java.util.Locale.ROOT)+".png");
            try(OutputStream os=new FileOutputStream(out)){assertTrue(bm.compress(Bitmap.CompressFormat.PNG,100,os));}
            bm.recycle();a.finish();
        }
    }
}
