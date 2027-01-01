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
    private View touchTarget;
    private final LinearLayout centerLabel;
    QuickClock(Context c,QuickPaper u,boolean pm,int selected,Pick pick){
        super(c);this.u=u;setWillNotDraw(false);setClipChildren(false);
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        centerLabel=u.col();centerLabel.setGravity(Gravity.CENTER);
        TextView half=u.text(pm?"오후":"오전",21,QuickPaper.INK,true);
        TextView hint=u.text("숫자로 기록",12,QuickPaper.SOFT,false);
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
    // Only the nearest clock number can receive a touch. This also disambiguates the
    // corners where two 48dp rectangular hit boxes can meet on a compact circular ring.
    @Override public boolean dispatchTouchEvent(MotionEvent event){
        int act=event.getActionMasked();
        if(act==MotionEvent.ACTION_DOWN){
            touchTarget=null;double best=Double.POSITIVE_INFINITY;
            for(int index=1;index<getChildCount();index++){View b=getChildAt(index);float x=event.getX(),y=event.getY();
                if(x<b.getLeft()||x>=b.getRight()||y<b.getTop()||y>=b.getBottom())continue;
                double dx=x-(b.getLeft()+b.getRight())/2.0,dy=y-(b.getTop()+b.getBottom())/2.0,dist=dx*dx+dy*dy;
                if(dist<best){touchTarget=b;best=dist;}
            }
        }
        if(touchTarget==null)return false;View target=touchTarget;
        MotionEvent local=MotionEvent.obtain(event);local.offsetLocation(-target.getLeft(),-target.getTop());
        if(act==MotionEvent.ACTION_POINTER_DOWN)local.setAction(MotionEvent.ACTION_CANCEL);
        boolean handled=target.dispatchTouchEvent(local);local.recycle();
        if(act==MotionEvent.ACTION_UP||act==MotionEvent.ACTION_CANCEL||act==MotionEvent.ACTION_POINTER_DOWN)touchTarget=null;
        return handled;
    }
    private void putCenter(View v,float x,float y){int w=v.getMeasuredWidth(),h=v.getMeasuredHeight(),l=Math.round(x-w/2f),t=Math.round(y-h/2f);v.layout(l,t,l+w,t+h);}
    @Override protected void onDraw(Canvas c){
        float cx=getWidth()/2f,cy=getHeight()/2f,r=ring()+u.dp(30);p.setStyle(Paint.Style.FILL);
        p.setColor(u.tint);c.drawCircle(cx,cy,r-u.dp(2),p);
        p.setColor(QuickPaper.PAPER);c.drawCircle(cx,cy,r-u.dp(4),p);
        // Only hour marks: minutes are deliberately not a choice in the medication record.
        p.setColor(QuickPaper.SOFT);p.setStrokeWidth(u.dp(1));p.setStrokeCap(Paint.Cap.ROUND);
        float outer=r-u.dp(9);
        for(int n=0;n<12;n++){double theta=(n-3)*Math.PI/6;
            float dx=(float)Math.cos(theta),dy=(float)Math.sin(theta);
            c.drawLine(cx+dx*(outer-u.dp(4)),cy+dy*(outer-u.dp(4)),cx+dx*outer,cy+dy*outer,p);}
        p.setColor(u.tint);c.drawCircle(cx,cy,u.dp(35),p);
    }
}
