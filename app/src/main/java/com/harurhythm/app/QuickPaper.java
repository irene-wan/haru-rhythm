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
