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
    final Activity a;
    QuickPaper(Activity a){this.a=a;}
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
        b.setBackground(ripple(bg,14,border));pad(b,8,5);b.setOnClickListener(v->onTap.run());return b;
    }
    Button base(String s,Runnable r){return button(s,MILK,INK,true,r);}
    Button primary(String s,Runnable r){return button(s,MOSS,Color.WHITE,false,r);}
    Button quiet(String s,Runnable r){return button(s,PAPER,SOFT,false,r);}
    void hero(LinearLayout parent,String topic,String question,String subtitle,int tone){
        LinearLayout pair=row();pair.setGravity(Gravity.CENTER_VERTICAL);pair.setBaselineAligned(false);
        pair.setBackground(new LetterBorder(tone,18,true));pad(pair,10,8);
        BrushTailPortraitView portrait=new BrushTailPortraitView(a);
        int side=large()||narrow()?52:82;
        pair.addView(portrait,new LinearLayout.LayoutParams(dp(side),dp(side)));
        LinearLayout words=col();TextView small=text(topic,12,tone==LILAC?MAUVE:MOSS,true);words.addView(small);
        TextView title=text(question,large()?18:21,INK,true);HaruTypography.apply(title,large()?21:24);title.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        if(android.os.Build.VERSION.SDK_INT>=28)title.setAccessibilityHeading(true);
        words.addView(title);weighted(pair,words,9);add(parent,pair,0);
        if(subtitle!=null&&!subtitle.isEmpty())add(parent,text(subtitle,14,SOFT,false),8);
    }
    void stepTrack(LinearLayout parent,int current){
        LinearLayout track=row();track.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        String[] names={"기분","에너지","즐거움"};
        for(int i=0;i<3;i++){
            int tone=i==current?LILAC:i<current?INSET:PAPER;
            TextView tab=text((i+1)+"  "+names[i],13,i==current?MAUVE:SOFT,i<=current);
            tab.setGravity(Gravity.CENTER);tab.setBackground(new LetterBorder(tone,8,i==current));pad(tab,2,5);
            weighted(track,tab,i==0?0:4);
        }
        add(parent,track,10);
    }
    TextView stamp(String date,String section){
        String ds=LocalDate.parse(date).format(DateTimeFormatter.ofPattern("M월 d일 E요일",Locale.KOREAN));
        return text(ds+"  ·  "+section,13,MOSS,true);
    }
    /** Quiet comic-letter border: flat ink, generous corners, short stamp detailing. */
    private final class LetterBorder extends Drawable {
        final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF outer=new RectF();
        final int fill,radius;
        final boolean strong;
        LetterBorder(int fill,int radius,boolean strong){this.fill=fill;this.radius=radius;this.strong=strong;}
        @Override public void draw(Canvas c){
            outer.set(getBounds());outer.inset(dp(1),dp(1));
            float rad=dp(radius);
            pen.setStyle(Paint.Style.FILL);pen.setColor(fill);c.drawRoundRect(outer,rad,rad,pen);
            pen.setStyle(Paint.Style.STROKE);pen.setStrokeJoin(Paint.Join.ROUND);pen.setStrokeWidth(dp(1));
            pen.setColor(strong?0xffb8b09b:EDGE);
            c.drawRoundRect(outer,rad,rad,pen);
            // Postage-fold detail sits in the top trailing margin; no semantic meaning.
            if(strong&&radius>=18){
                pen.setColor(0xffc5bbab);pen.setStrokeCap(Paint.Cap.ROUND);
                float x=outer.right-dp(12), y=outer.top+dp(8);
                c.drawLine(x-dp(4),y,x+dp(2),y+dp(3),pen);
                c.drawLine(x-dp(6),y+dp(3),x,y+dp(6),pen);
            }
        }
        @Override public void setAlpha(int alpha){pen.setAlpha(alpha);}
        @Override public void setColorFilter(ColorFilter filter){pen.setColorFilter(filter);}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    void mildTransition(View v){
        AccessibilityManager am=a.getSystemService(AccessibilityManager.class);
        if(a.getSharedPreferences("ui",android.content.Context.MODE_PRIVATE).getBoolean("scene_motion",true)&&ValueAnimator.areAnimatorsEnabled()&&(am==null||!am.isTouchExplorationEnabled())){
            v.setAlpha(.78f);v.animate().alpha(1f).setDuration(125).start();
        }
    }
}
