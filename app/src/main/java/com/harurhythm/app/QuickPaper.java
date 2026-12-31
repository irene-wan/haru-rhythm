package com.harurhythm.app;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.Layout;
import android.view.*;
import android.view.accessibility.AccessibilityManager;
import android.widget.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** The little letter beneath the notification. No decorative image is a control. */
final class QuickPaper {
    static final int INK=0xff303b33, SOFT=0xff605e55, PAPER=0xfffbf9f2, MILK=0xfffffdf8,
            EDGE=0xffd9d1bf, INSET=0xfff2ecdd, MOSS=0xff385a49, SAGE=0xffe6eddf,
            LILAC=0xffebe5f0, MAUVE=0xff62516c, STRAW=0xfff5e8c9, RUST=0xff894b36;
    final Activity a; final VillageTheme theme;
    QuickPaper(Activity a){this.a=a;theme=VillageTheme.current(a);}
    int dp(float n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
    boolean large(){return a.getResources().getConfiguration().fontScale>1.35f;}
    boolean narrow(){return a.getResources().getConfiguration().screenWidthDp<340;}
    TextView text(String s,float size,int color,boolean medium){
        TextView t=new TextView(a);t.setText(s);t.setTextColor(color);t.setTextSize(size);
        t.setTypeface(Typeface.create(medium?"sans-serif-medium":"sans-serif",Typeface.NORMAL));
        t.setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED);t.setIncludeFontPadding(true);return t;
    }
    GradientDrawable surface(int color,int radius,boolean border){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));
        if(border)g.setStroke(dp(1),EDGE);return g;
    }
    RippleDrawable ripple(int color,int r,boolean border){return new RippleDrawable(
        ColorStateList.valueOf(0x24415b4b),surface(color,r,border),null);}
    LinearLayout col(){LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(a);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    void add(LinearLayout parent,View v,int gap){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(gap);parent.addView(v,p);}
    void weighted(LinearLayout parent,View child,int gap){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMarginStart(dp(gap));parent.addView(child,p);}
    void separator(LinearLayout parent,int gap){View line=new View(a);line.setBackgroundColor(EDGE);line.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(1));p.topMargin=dp(gap);parent.addView(line,p);}
    Button button(String title,int bg,int fg,boolean border,Runnable onTap){
        Button b=new Button(a);b.setAllCaps(false);b.setLetterSpacing(0);b.setText(title);b.setTextColor(fg);b.setTextSize(15);
        b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setIncludeFontPadding(true);
        b.setGravity(Gravity.CENTER);b.setTransformationMethod(null);b.setMinWidth(dp(48));b.setMinimumWidth(dp(48));
        b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setMaxLines(Integer.MAX_VALUE);b.setStateListAnimator(null);
        b.setBackground(ripple(bg,10,border));pad(b,8,5);b.setOnClickListener(v->onTap.run());return b;
    }
    Button base(String s,Runnable r){return button(s,MILK,INK,true,r);}
    Button primary(String s,Runnable r){return button(s,theme.accent,Color.WHITE,false,r);}
    Button quiet(String s,Runnable r){return button(s,Color.TRANSPARENT,theme.muted,false,r);}
    void hero(LinearLayout parent,String topic,String question,String subtitle,int tone){
        LinearLayout pair=row();pair.setGravity(Gravity.CENTER_VERTICAL);pair.setBaselineAligned(false);
        pad(pair,0,3);
        BrushTailPortraitView portrait=new BrushTailPortraitView(a);
        int side=large()||narrow()?46:theme==VillageTheme.D?54:68;
        boolean trailing=theme==VillageTheme.A;
        if(!trailing)pair.addView(portrait,new LinearLayout.LayoutParams(dp(side),dp(side)));
        LinearLayout words=col();TextView small=text(topic,12,theme.muted,true);words.addView(small);
        TextView title=text(question,large()?20:23,theme.ink,true);title.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));title.setLetterSpacing(-.028f);
        if(android.os.Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);
        words.addView(title);weighted(pair,words,trailing?0:9);
        if(trailing)pair.addView(portrait,new LinearLayout.LayoutParams(dp(side),dp(side)));
        add(parent,pair,0);
        if(subtitle!=null&&!subtitle.isEmpty())add(parent,text(subtitle,14,theme.muted,false),6);
    }
    void moodHero(LinearLayout page,String question,int step){
        boolean tea=theme==VillageTheme.A,water=theme==VillageTheme.C;
        if(tea){
            LinearLayout art=row();art.setGravity(Gravity.CENTER_VERTICAL);art.setBaselineAligned(false);
            View dash=new View(a);dash.setBackground(surface(0xff496154,2,false));art.addView(dash,new LinearLayout.LayoutParams(dp(20),dp(3)));
            TextView number=text((step+1)+" / 3",12,theme.muted,false);pad(number,6,0);weighted(art,number,0);
            int width=large()||narrow()?126:164,height=large()||narrow()?66:83;
            art.addView(new TeaCompanion(a),new LinearLayout.LayoutParams(dp(width),dp(height)));
            add(page,art,0);TextView q=moodQuestion(question,23);add(page,q,3);
        }else if(water){
            LinearLayout line=row();int side=narrow()||large()?66:97;
            line.addView(new BrushTailPortraitView(a),new LinearLayout.LayoutParams(dp(side),dp(side)));
            int split=question.lastIndexOf(' ');String twoLines=split>0?question.substring(0,split)+"\n"+question.substring(split+1):question;
            weighted(line,moodQuestion(twoLines,25),8);add(page,line,3);
        }else{
            TextView q=moodQuestion(question,21);q.setGravity(Gravity.CENTER);add(page,q,0);
        }
    }
    private TextView moodQuestion(String s,int size){
        TextView q=text(s,size,theme.ink,true);q.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));q.setLetterSpacing(-.045f);
        if(android.os.Build.VERSION.SDK_INT>=28)q.setAccessibilityHeading(true);return q;
    }
    void moodMast(LinearLayout mast,int step,String date){
        if(theme==VillageTheme.D){
            mast.addView(new BrushTailPortraitView(a),new LinearLayout.LayoutParams(dp(38),dp(38)));
        }
        LinearLayout words=col();TextView name=text(theme==VillageTheme.D?"꼬리붓":"마음 기록",14,theme.ink,true);words.addView(name);
        if(!date.equals(Store.today()))words.addView(text(date.replace('-','.'),12,theme.muted,false));
        weighted(mast,words,theme==VillageTheme.D?5:0);
        if(theme!=VillageTheme.A){TextView n=text((step+1)+" / 3",12,theme.muted,true);mast.addView(n);}
    }
    TextView stamp(String date,String section){
        String ds=LocalDate.parse(date).format(DateTimeFormatter.ofPattern("M월 d일 E요일",Locale.KOREAN));
        return text(section+"  ·  "+ds,13,theme.muted,true);
    }
    void mildTransition(View v){
        AccessibilityManager am=a.getSystemService(AccessibilityManager.class);
        if(a.getSharedPreferences("ui",android.content.Context.MODE_PRIVATE).getBoolean("scene_motion",true)&&ValueAnimator.areAnimatorsEnabled()&&(am==null||!am.isTouchExplorationEnabled())){
            v.setAlpha(.78f);v.animate().alpha(1f).setDuration(125).start();
        }
    }
}


/** A companion with four feet planted next to a glazed cup. Unlike a framed avatar,
 * it shares the same face, silhouette, feet and cel as the cat out in the tea garden. */
final class TeaCompanion extends View{
    private final VillageCatRenderer cat;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape=new Path();private final boolean motion;
    private final long since=android.os.SystemClock.uptimeMillis();
    TeaCompanion(Activity a){super(a);cat=VillageCatRenderer.body(a);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        AccessibilityManager am=a.getSystemService(AccessibilityManager.class);
        motion=a.getSharedPreferences("ui",0).getBoolean("scene_motion",true)&&ValueAnimator.areAnimatorsEnabled()&&(am==null||!am.isTouchExplorationEnabled());}
    private void fill(int c){p.setStyle(Paint.Style.FILL);p.setColor(c);}
    private void edge(int c,float w){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(w);p.setColor(c);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
    @Override public void onWindowFocusChanged(boolean hasFocus){super.onWindowFocusChanged(hasFocus);if(hasFocus)invalidate();}
    @Override protected void onDraw(Canvas c){super.onDraw(c);
        float k=Math.min(getWidth()/170f,getHeight()/85f);int sc=c.save();c.translate((getWidth()-k*170)/2,(getHeight()-k*85)/2);c.scale(k,k);
        boolean live=motion&&isShown()&&hasWindowFocus()&&getWindowVisibility()==VISIBLE;
        float time=live?(android.os.SystemClock.uptimeMillis()-since)/1000f:0f;
        cat.drawPose(c,68,77,154,"sniff",.88f+time,0,false,!live);
        fill(0xffdbdacf);c.drawOval(131,74.6f,160,79,p);edge(0xff8d8778,.9f);c.drawOval(131,74,160,78,p);
        edge(0xff70685a,1.3f);c.drawOval(153,66,160,72,p);
        shape.reset();shape.moveTo(135,66);shape.cubicTo(136,80,151,80,155,66);shape.close();fill(0xff99afb2);c.drawPath(shape,p);edge(0xff70685a,1);c.drawPath(shape,p);
        fill(0xffd2a566);c.drawOval(135,64.4f,155,68.2f,p);edge(0xff776853,1f);c.drawOval(135,64.4f,155,68.2f,p);
        for(int i=0;i<2;i++){
            float phase=(time*.46f+i*.5f)%1f;float x=141+i*6,y=62-phase*11;
            edge(0xff8b9c9c,1);p.setAlpha((int)(100*Math.sin(phase*Math.PI)));
            shape.reset();shape.moveTo(x,y);shape.cubicTo(x+3,y-1,x-1,y-4,x+.8f,y-6);c.drawPath(shape,p);
        }p.setAlpha(255);c.restoreToCount(sc);if(live)postInvalidateDelayed(70);
    }
}
