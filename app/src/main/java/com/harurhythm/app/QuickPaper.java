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

/** A pocket field journal. The scene changes with the village, the writing surface stays familiar. */
final class QuickPaper {
    static final int INK=0xff28392f, SOFT=0xff526257, PAPER=0xfffaf7ed, MILK=0xfffffdf7,
            EDGE=0xffd9dace, INSET=0xfff0eee3, MOSS=0xff355445, SAGE=0xffe6eddf,
            LILAC=0xffebe5f0, MAUVE=0xff62516c, STRAW=0xfff5e8c9, RUST=0xff894b36;
    final Activity a; final VillageTheme theme; final int tint;
    QuickPaper(Activity a){this.a=a;theme=VillageTheme.current(a); tint=theme==VillageTheme.C?0xffe4eced:theme==VillageTheme.D?0xffeee6d6:0xffe7eddf;}
    int dp(float n){return Math.round(n*a.getResources().getDisplayMetrics().density);}
    boolean large(){return a.getResources().getConfiguration().fontScale>1.35f;}
    boolean narrow(){return a.getResources().getConfiguration().screenWidthDp<340;}
    TextView text(String s,float size,int color,boolean medium){
        return style(new TextView(a),s,size,color,medium);
    }
    private TextView style(TextView t,String s,float size,int color,boolean medium){
        t.setText(s);t.setTextColor(color);t.setTextSize(size);
        t.setTypeface(Typeface.create(medium?"sans-serif-medium":"sans-serif",Typeface.NORMAL));
        t.setBreakStrategy(Layout.BREAK_STRATEGY_HIGH_QUALITY);
        if(android.os.Build.VERSION.SDK_INT>=33)t.setLineBreakWordStyle(android.graphics.text.LineBreakConfig.LINE_BREAK_WORD_STYLE_PHRASE);
        t.setIncludeFontPadding(true);t.setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE);return t;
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
        return prepareButton(new Button(a),title,bg,fg,border,onTap);
    }
    private Button prepareButton(Button b,String title,int bg,int fg,boolean border,Runnable onTap){
        b.setAllCaps(false);b.setLetterSpacing(0);b.setText(title);b.setTextColor(fg);b.setTextSize(15);
        b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setIncludeFontPadding(true);
        b.setGravity(Gravity.CENTER);b.setTransformationMethod(null);b.setMinWidth(dp(48));b.setMinimumWidth(dp(48));
        b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setMaxLines(Integer.MAX_VALUE);b.setStateListAnimator(null);
        b.setBackground(ripple(bg,10,border));pad(b,8,5);b.setOnClickListener(v->onTap.run());return b;
    }
    Button base(String s,Runnable r){return button(s,MILK,INK,true,r);}
    Button primary(String s,Runnable r){return button(s,MOSS,Color.WHITE,false,r);}
    Button quiet(String s,Runnable r){
        if((large()||narrow())&&s.indexOf(' ')>=0)return prepareButton(new TrailTab(a,s),s,Color.TRANSPARENT,SOFT,false,r);
        return button(s,Color.TRANSPARENT,SOFT,false,r);
    }
    // The illustration is a character, not a button or a painted version of the UI.
    TextView heading(String s,int size){
        TextView t=large()||narrow()?style(new PhraseTitle(a,s),s,size,INK,true):text(s,size,INK,true);
        t.setContentDescription(s);
        t.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));t.setLetterSpacing(-.035f);
        if(android.os.Build.VERSION.SDK_INT>=28)t.setAccessibilityHeading(true);
        return t;
    }
    /** Android can wrap Hangul at any syllable. Keep ordinary short words intact in large type
     * without reducing the user's font or hard-coding a phone width. Very long tokens still wrap. */
    private static final class PhraseTitle extends TextView{
        private final String phrase; private int previousWidth=-1; private float previousSize=-1;
        PhraseTitle(Activity a,String s){super(a);phrase=s;}
        @Override protected void onMeasure(int w,int h){
            int width=View.MeasureSpec.getSize(w)-getCompoundPaddingLeft()-getCompoundPaddingRight();
            if(MeasureSpec.getMode(w)!=MeasureSpec.UNSPECIFIED&&width>0&&(previousWidth!=width||previousSize!=getTextSize())){
                previousWidth=width;previousSize=getTextSize();
                setText(markWords(phrase,getPaint(),width));
            }
            super.onMeasure(w,h);
        }
    }
    private static CharSequence markWords(String words,Paint paint,int width){
        android.text.SpannableString marked=new android.text.SpannableString(words);
        int i=0;while(i<words.length()){
            while(i<words.length()&&Character.isWhitespace(words.charAt(i)))i++;
            int e=i;while(e<words.length()&&!Character.isWhitespace(words.charAt(e)))e++;
            if(e>i&&Math.ceil(paint.measureText(words,i,e))<=width)
                marked.setSpan(new WholeWord(),i,e,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            i=e;
        }return marked;
    }
    private static final class TrailTab extends Button{
        private final String words;private int previousWidth=-1;private float previousSize=-1;
        TrailTab(Activity a,String s){super(a);words=s;}
        @Override protected void onMeasure(int w,int h){
            int width=MeasureSpec.getSize(w)-getCompoundPaddingLeft()-getCompoundPaddingRight();
            if(MeasureSpec.getMode(w)!=MeasureSpec.UNSPECIFIED&&width>0&&(width!=previousWidth||getTextSize()!=previousSize)){
                previousWidth=width;previousSize=getTextSize();setText(markWords(words,getPaint(),width));
            }super.onMeasure(w,h);
        }
    }
    private static final class WholeWord extends android.text.style.ReplacementSpan{
        @Override public int getSize(Paint p,CharSequence text,int s,int e,Paint.FontMetricsInt out){
            if(out!=null)p.getFontMetricsInt(out);
            return (int)Math.ceil(p.measureText(text,s,e));
        }
        @Override public void draw(Canvas c,CharSequence t,int s,int e,float x,int top,int baseline,int bottom,Paint p){
            c.drawText(t,s,e,x,baseline,p);
        }
    }
    void hero(LinearLayout parent,String question,String subtitle){
        add(parent,heading(question,24),4);
        if(subtitle!=null&&!subtitle.isEmpty())add(parent,text(subtitle,15,SOFT,false),5);
    }
    TextView moodHero(LinearLayout page,String question,int step){
        LinearLayout head=row();head.setBaselineAligned(false);
        TextView q=heading(question,24);
        weighted(head,q,0);
        // Keep the words first, even on a small phone, or when the user enlarges system text.
        if(!large()&&!narrow())head.addView(new TeaCompanion(a),new LinearLayout.LayoutParams(dp(82),dp(47)));
        add(page,head,10);
        add(page,text(step==2?"고르면 바로 저장돼요.":"마지막 답에서 저장해요.",14,SOFT,false),2);
        return q;
    }
    void moodMast(LinearLayout mast,int step,String date){
        LinearLayout words=col();
        words.addView(text("마음 기록",15,INK,true));
        // An old day's diary should not be mistaken for today's notification.
        words.addView(text(date.equals(Store.today())?"오늘":LocalDate.parse(date).format(DateTimeFormatter.ofPattern("M월 d일",Locale.KOREAN)),12,SOFT,false));
        weighted(mast,words,0);
        TextView number=text((step+1)+" / 3",13,SOFT,true);
        number.setContentDescription("질문 "+(step+1)+" / 3");mast.addView(number);
    }
    /**
     * A little three-line index, like the tabs on an open field notebook.
     * Past answers are readable in words and can be reopened, but looking at
     * the index (or moving back through it) never commits a health record.
     */
    View chapters(LinearLayout page,int step,String[] trail,java.util.function.IntConsumer revisit){
        String[] names={"기분","에너지",large()||narrow()?"흥미":"흥미와 즐거움"};
        LinearLayout parts=row();parts.setGravity(Gravity.TOP);
        parts.setBaselineAligned(false);
        View active=null;
        for(int i=0;i<3;i++){
            final int chapter=i;
            LinearLayout slot=col();
            View rule=new View(a);rule.setBackground(surface(i==step?MOSS:i<step?0xffa0b5a3:EDGE,2,false));if(i==step)active=rule;
            rule.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);slot.addView(rule,new LinearLayout.LayoutParams(-1,dp(i==step?3:2)));
            if(i<step){
                // The entire two-line tab is a native 48dp+ target, not a tiny underlined link.
                String words=names[i]+" 수정\n"+trail[i];
                Button previous=prepareButton(new TrailTab(a,words),words,Color.TRANSPARENT,SOFT,false,()->revisit.accept(chapter));
                previous.setTextSize(13);previous.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
                pad(previous,3,3);previous.setTextColor(INK);
                previous.setContentDescription(names[i]+" 답 다시 보기: "+trail[i]);
                add(slot,previous,1);
            }else{
                String labelText=(step>0&&i==step?"지금 · ":"")+names[i];
                TextView label=large()||narrow()?style(new PhraseTitle(a,labelText),labelText,13,i==step?INK:SOFT,i==step)
                    :text(labelText,13,i==step?INK:SOFT,i==step);
                label.setContentDescription((i==step?"지금 질문: ":"다음 질문: ")+names[i]);
                add(slot,label,4);
            }
            weighted(parts,slot,i==0?0:6);
        }
        add(page,parts,8);return active;
    }
    /** Ruler-like answer index: five equal, neutral choices, no faux radio or value judgement. */
    Button answerLine(String label,int value,boolean active,Runnable choose){
        Button b=button(label,active?tint:Color.TRANSPARENT,INK,false,choose);
        b.setTextSize(17);b.setTypeface(Typeface.create(active?"sans-serif-medium":"sans-serif",Typeface.NORMAL));
        b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);b.setSelected(active);
        b.setMinHeight(dp(52));b.setMinimumHeight(dp(52));
        b.setPadding(dp(6),dp(6),dp(6),dp(6));
        b.setBackground(ripple(active?tint:Color.TRANSPARENT,7,false));
        b.setCompoundDrawablePadding(dp(12));
        b.setCompoundDrawablesRelative(new AnswerIndex(a,value,active),null,new HomeGlyph("chevron-right",SOFT,dp(15)),null);
        return b;
    }
    static final class AnswerIndex extends Drawable{
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String label;private final boolean selected;private final float scale;
        AnswerIndex(Activity a,int n,boolean selected){
            this.selected=selected;label=String.valueOf(n);scale=a.getResources().getDisplayMetrics().density;
            int size=Math.round(24*scale);setBounds(0,0,size,size);
            p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));p.setTextAlign(Paint.Align.CENTER);
        }
        @Override public void draw(Canvas c){
            Rect b=getBounds();float x=b.exactCenterX(),y=b.exactCenterY();
            if(selected){p.setColor(MOSS);c.drawCircle(x,y,11*scale,p);}
            p.setColor(selected?Color.WHITE:SOFT);p.setTextSize(13*scale);
            c.drawText(label,x,y-(p.ascent()+p.descent())/2,p);
        }
        @Override public void setAlpha(int alpha){p.setAlpha(alpha);}
        @Override public void setColorFilter(ColorFilter filter){p.setColorFilter(filter);}
        @Override public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
    }
    TextView stamp(String date,String section){
        String ds=LocalDate.parse(date).format(DateTimeFormatter.ofPattern("M월 d일 E요일",Locale.KOREAN));
        return text(section+"  ·  "+ds,13,SOFT,true);
    }
    void mildTransition(View v){
        if(v==null)return;
        AccessibilityManager am=a.getSystemService(AccessibilityManager.class);
        if(a.getSharedPreferences("ui",android.content.Context.MODE_PRIVATE).getBoolean("scene_motion",true)&&ValueAnimator.areAnimatorsEnabled()&&(am==null||!am.isTouchExplorationEnabled())){
            // Never dim the answers, including while navigating quickly in large type.
            v.setPivotX(0);v.setScaleX(.72f);v.animate().scaleX(1f).setDuration(125).start();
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
