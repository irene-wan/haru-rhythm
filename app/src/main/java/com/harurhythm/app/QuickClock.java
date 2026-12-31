package com.harurhythm.app;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.*;

/** A painted ceramic dial, not a time slider: each number is its own real accessible button. */
final class QuickClock extends ViewGroup {
    interface Pick { void hour(int h); }
    private final QuickPaper u;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int selected;
    private final LinearLayout centerLabel;
    QuickClock(Context c,QuickPaper u,boolean pm,int selected,Pick pick){
        super(c);this.u=u;this.selected=selected;setWillNotDraw(false);setClipChildren(false);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        centerLabel=u.col();centerLabel.setGravity(Gravity.CENTER);
        TextView half=u.text(pm?"오후":"오전",21,QuickPaper.INK,true);
        TextView hint=u.text("기록할 시각",12,QuickPaper.SOFT,false);
        centerLabel.addView(half);centerLabel.addView(hint);
        centerLabel.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        addView(centerLabel);
        for(int n=1;n<=12;n++){final int h=RhythmTime.hour24(n,pm);boolean active=h==selected;
            Button b=u.button(n+"시",active?QuickPaper.MOSS:Color.TRANSPARENT,active?Color.WHITE:QuickPaper.INK,false,()->pick.hour(h));
            b.setSelected(active);b.setSingleLine();b.setTextSize(15);b.setPadding(0,0,0,0);
            b.setBackground(u.ripple(active?QuickPaper.MOSS:Color.TRANSPARENT,28,false));
            b.setContentDescription((pm?"오후 ":"오전 ")+n+"시 복용 기록"+(active?", 이미 선택됨":""));
            addView(b);
        }
    }
    private int face(int width){return Math.min(u.dp(272),width);}
    @Override protected void onMeasure(int wSpec,int hSpec){
        int w=MeasureSpec.getSize(wSpec), h=resolveSize(face(w)+u.dp(4),hSpec);
        setMeasuredDimension(w,h);int b=MeasureSpec.makeMeasureSpec(u.dp(48),MeasureSpec.EXACTLY);
        for(int i=1;i<getChildCount();i++)getChildAt(i).measure(b,b);
        centerLabel.measure(MeasureSpec.makeMeasureSpec(u.dp(100),MeasureSpec.AT_MOST),MeasureSpec.makeMeasureSpec(u.dp(100),MeasureSpec.AT_MOST));
    }
    private float ring(){return (Math.min(face(getWidth()),getHeight()-u.dp(4))*.5f)-u.dp(32);}
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        float cx=(r-l)/2f,cy=(b-t)/2f,rr=ring();putCenter(centerLabel,cx,cy);
        for(int n=1;n<=12;n++){double angle=(n-3)*Math.PI/6;putCenter(getChildAt(n),(float)(cx+Math.cos(angle)*rr),(float)(cy+Math.sin(angle)*rr));}
    }
    private void putCenter(View v,float x,float y){int w=v.getMeasuredWidth(),h=v.getMeasuredHeight(),l=Math.round(x-w/2f),t=Math.round(y-h/2f);v.layout(l,t,l+w,t+h);}
    @Override protected void onDraw(Canvas c){
        float cx=getWidth()/2f,cy=getHeight()/2f,r=ring()+u.dp(30);p.setStyle(Paint.Style.FILL);
        p.setColor(0xffefe8d8);c.drawCircle(cx,cy+u.dp(1),r,p);p.setColor(0xfffaf5e8);c.drawCircle(cx,cy-u.dp(1),r-u.dp(2),p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(u.dp(1));p.setColor(0xffd8cfb9);c.drawCircle(cx,cy,r-u.dp(5),p);
        float rt=r-u.dp(9);p.setStrokeCap(Paint.Cap.ROUND);
        for(int n=0;n<60;n++){double an=(n-15)*Math.PI/30;boolean major=n%5==0;float ri=rt-u.dp(major?4:1.5f);
            p.setColor(major?0xff9c9985:0xffcfc7b3);c.drawLine((float)(cx+Math.cos(an)*ri),(float)(cy+Math.sin(an)*ri),
                    (float)(cx+Math.cos(an)*rt),(float)(cy+Math.sin(an)*rt),p);}
        p.setStyle(Paint.Style.FILL);p.setColor(0xffefe9d9);c.drawCircle(cx,cy,u.dp(36),p);
        // Two small glaze marks, deliberately still; the cat never demands attention.
        p.setColor(0xffc5bfa9);c.drawCircle(cx-u.dp(25),cy+u.dp(31),u.dp(1.4f),p);c.drawCircle(cx+u.dp(25),cy-u.dp(31),u.dp(1.4f),p);
    }
}
