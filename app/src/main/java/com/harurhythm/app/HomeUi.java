package com.harurhythm.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.Layout;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Type, ink and small line drawings for the window journal. No remote fonts or image services. */
final class HomeUi {
    static final int PAPER=0xfffbf9f2, CARD=0xfffffdf8, INK=0xff303b33, QUIET=0xff566257,
            LEAF=0xff385a49, SAGE=0xffe3ebde, HONEY=0xfff4e8ce, ROSE=0xfff0e2da,
            LINE=0xffd9dcd0, SKY=0xffe3eceb, LILAC=0xffebe5f0, PLUM=0xff62516c;
    final Context c;
    HomeUi(Context context){c=context;}
    int dp(float n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
    GradientDrawable bg(int color,int radius,boolean edge){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));
        if(edge)d.setStroke(dp(1),LINE);return d;
    }
    void click(View v,int color,int radius,Runnable run){
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x24385a49),bg(color,radius,false),null));
        v.setFocusable(true);v.setOnClickListener(x->run.run());
        v.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View host,AccessibilityNodeInfo node){
                super.onInitializeAccessibilityNodeInfo(host,node);node.setClassName(android.widget.Button.class.getName());
            }
        });
    }
    LinearLayout col(){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    TextView text(String s,float size,int color,boolean heavy){
        TextView t=new TextView(c); t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setTextLocale(java.util.Locale.KOREAN);t.setIncludeFontPadding(true);t.setBreakStrategy(Layout.BREAK_STRATEGY_HIGH_QUALITY);
        t.setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE);
        t.setTypeface(Typeface.create(heavy?"sans-serif-medium":"sans-serif",Typeface.NORMAL));
        return t;
    }
    TextView title(String s,int size){
        TextView t=text(s,size,INK,true);t.setLetterSpacing(-.025f);t.setLineSpacing(dp(1),1f);return t;
    }
    TextView button(String s,int fill,int ink,Runnable run){
        TextView t=text(s,15,ink,true);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));pad(t,12,6);
        click(t,fill,14,run);return t;
    }
    HomeGlyph glyph(String kind,int ink,int size){return new HomeGlyph(kind,ink,dp(size));}
    View icon(String kind,int ink,int size){
        android.widget.ImageView i=new android.widget.ImageView(c);i.setImageDrawable(glyph(kind,ink,size));i.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);return i;
    }
    void startIcon(TextView t,String k,int color,int size,int gap){t.setCompoundDrawablesRelative(glyph(k,color,size),null,null,null);t.setCompoundDrawablePadding(dp(gap));}
    void space(LinearLayout l,int n){
        View v=new View(c);v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        if(l.getOrientation()==LinearLayout.VERTICAL)l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));
        else l.addView(v,new LinearLayout.LayoutParams(dp(n),1));
    }
    void weight(LinearLayout row,View view){row.addView(view,new LinearLayout.LayoutParams(0,-2,1));}
    void divider(LinearLayout box){
        View line=new View(c);line.setBackgroundColor(LINE);line.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        box.addView(line,new LinearLayout.LayoutParams(-1,dp(1)));
    }
    void heading(TextView t){if(android.os.Build.VERSION.SDK_INT>=28)t.setAccessibilityHeading(true);}
}

/** Small bespoke line-mark set; each glyph shares a 24-unit ink grid. */
final class HomeGlyph extends Drawable {
    private final String kind;private final int size;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    HomeGlyph(String kind,int color,int size){this.kind=kind;this.size=size;p.setColor(color);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeWidth(1.65f);p.setStyle(Paint.Style.STROKE);setBounds(0,0,size,size);}
    @Override public int getIntrinsicWidth(){return size;} @Override public int getIntrinsicHeight(){return size;}
    @Override public void setAlpha(int a){p.setAlpha(a);invalidateSelf();} @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    private void line(Canvas c,float...xy){Path q=new Path();q.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)q.lineTo(xy[i],xy[i+1]);c.drawPath(q,p);}
    private void dot(Canvas c,float x,float y,float r){p.setStyle(Paint.Style.FILL);c.drawCircle(x,y,r,p);p.setStyle(Paint.Style.STROKE);}
    @Override public void draw(Canvas g){
        Rect b=getBounds();g.save();g.translate(b.left,b.top);g.scale(b.width()/24f,b.height()/24f);
        Path q=new Path();
        switch(kind){
            case "salmon":
                q.moveTo(3,11);q.cubicTo(5,9,8.5f,4,11.8f,4.6f);q.lineTo(20.6f,8.1f);
                q.quadTo(23,9.8f,20.8f,12);q.lineTo(12.6f,18.2f);q.quadTo(11,19.5f,8.7f,18.2f);
                q.lineTo(3.5f,15.7f);q.quadTo(1.5f,14,3,11);g.drawPath(q,p);
                line(g,3.4f,11.6f,10.4f,15.2f,20.5f,8.8f);line(g,8.5f,7.7f,13.4f,11);line(g,11.5f,5.4f,16.9f,8.8f);break;
            case "chicken":
                q.moveTo(3.3f,13);q.cubicTo(5.1f,8.4f,10,4,14,4.7f);q.cubicTo(17.7f,5.4f,19.2f,8.4f,17.5f,11);
                q.quadTo(14,14.7f,8,16.5f);q.cubicTo(4.7f,18.1f,1.5f,16.4f,3.3f,13);g.drawPath(q,p);
                line(g,6.2f,13.6f,13.3f,8.5f);q.reset();q.moveTo(12.3f,17.2f);q.quadTo(15,16,18.2f,12.7f);
                q.quadTo(23.6f,12.3f,20.1f,16.2f);q.lineTo(15,19.5f);q.quadTo(11.9f,20.5f,12.3f,17.2f);g.drawPath(q,p);break;
            case "kibble":
                g.drawArc(3,7,21,19,7,166,false,p);g.drawOval(3,9.5f,21,15,p);
                g.drawRoundRect(5,7.8f,9,11.4f,1,1,p);g.drawRoundRect(10,5.9f,14.3f,10.1f,1.2f,1.2f,p);
                g.drawRoundRect(15.1f,8,19,11.3f,1,1,p);break;
            case "hand":
                q.moveTo(7,20.5f);q.lineTo(3,15.1f);q.quadTo(2.2f,12.6f,4.2f,12.8f);q.lineTo(7,15);
                q.lineTo(7,7);q.quadTo(8.4f,4.7f,9.5f,7);q.lineTo(9.5f,11);
                q.lineTo(9.7f,4.8f);q.quadTo(11.4f,2.5f,12.4f,5);q.lineTo(12.4f,10);
                q.lineTo(12.6f,5.8f);q.quadTo(14.5f,3.6f,15.5f,6.1f);q.lineTo(15.5f,11);
                q.lineTo(16,8);q.quadTo(17.8f,6.6f,18.2f,9);q.lineTo(18.3f,14.3f);
                q.quadTo(18.2f,17.3f,16.1f,20.5f);g.drawPath(q,p);break;
            case "yarn":
                g.drawCircle(10.6f,10.6f,6.6f,p);g.drawArc(4.3f,4,16.3f,15.8f,204,113,false,p);
                line(g,5.7f,9.7f,13.3f,15.6f);line(g,5.4f,12.2f,10.3f,16.3f);
                q.moveTo(14.9f,14.4f);q.cubicTo(16.4f,21.7f,22,13.7f,21,19.8f);g.drawPath(q,p);break;
            case "postcard":
                g.drawRoundRect(2.8f,5.1f,21.2f,18.8f,1.6f,1.6f,p);line(g,12.5f,7.8f,12.5f,16);
                g.drawRect(15.8f,7.5f,18.9f,10.6f,p);line(g,14.6f,13.3f,19,13.3f);line(g,14.6f,15.8f,17.8f,15.8f);
                line(g,5.2f,14.6f,7.3f,10.7f,10.1f,14.6f);break;
            case "path":
                g.drawCircle(5,18,2,p);g.drawCircle(18,5.5f,2,p);q.moveTo(8,18);q.cubicTo(25,18,1,7,15,6.2f);g.drawPath(q,p);break;
            case "overview":
                line(g,3,9,3,3,9,3);line(g,15,3,21,3,21,9);line(g,21,15,21,21,15,21);line(g,9,21,3,21,3,15);
                dot(g,12,12,1.5f);break;
            case "nearby":
                g.drawCircle(10,10,6.3f,p);line(g,15,15,21,21);line(g,7.4f,10,12.6f,10);line(g,10,7.4f,10,12.6f);break;
            case "sprig":
                q.moveTo(11,21);q.quadTo(11,14,18,5);g.drawPath(q,p);q.reset();p.setStyle(Paint.Style.FILL);
                q.moveTo(12,13);q.quadTo(10,5,21,2);q.quadTo(21,10,12,13);g.drawPath(q,p);
                q.reset();q.moveTo(10.8f,18);q.quadTo(2,17,2,8);q.quadTo(10,9,10.8f,18);g.drawPath(q,p);p.setStyle(Paint.Style.STROKE);break;
            case "pen":
                line(g,4,20,5.5f,14.3f,15.6f,4,20,8.2f,10,18.4f,4,20);line(g,13.7f,6.1f,18.1f,10.2f);break;
            case "heart":
                q.moveTo(12,20);q.cubicTo(10,18,3,13.8f,3,8.7f);q.cubicTo(3,3.7f,9,2.9f,12,7);q.cubicTo(15,2.9f,21,3.9f,21,8.7f);q.cubicTo(21,13.7f,14,18,12,20);g.drawPath(q,p);break;
            case "flowerbed":
                g.drawCircle(10.8f,7.5f,3.2f,p);g.drawCircle(15,8.8f,2,p);line(g,12,10.6f,12,15,15.8f,12.7f);line(g,4,16.2f,20,16.2f,18.4f,21,5.6f,21,4,16.2f);break;
            case "lantern":
                line(g,6,7,9,4.5f,15,4.5f,18,7,6,7);line(g,7.5f,8,9,16,15,16,16.5f,8);line(g,8,19,16,19);line(g,12,9.5f,12,14);g.drawArc(10,2,14,7,180,180,false,p);break;
            case "bench":
                g.drawRoundRect(4,5,20,10,1,1,p);line(g,6,11,6,15,18,15,18,11);line(g,4,15,20,15);line(g,7,16,6,20);line(g,17,16,18,20);break;
            case "cat":
                q.moveTo(3.5f,12);q.lineTo(3.8f,4.3f);q.quadTo(4,3.5f,4.8f,4);q.lineTo(9,7);q.quadTo(12,6,15,7);q.lineTo(19.3f,4);q.quadTo(20.2f,3.5f,20.3f,4.5f);q.lineTo(20.5f,12);q.cubicTo(24,20,15,21.2f,12,21);q.cubicTo(6,21.2f,.6f,17.5f,3.5f,12);g.drawPath(q,p);dot(g,8,13,1);dot(g,16,13,1);line(g,11,15,12,16,13,15);break;
            case "home":
                q.moveTo(3,11);q.lineTo(12,3.8f);q.lineTo(21,11);q.moveTo(5.6f,10);q.lineTo(5.6f,19);q.quadTo(5.6f,20.5f,7,20.5f);q.lineTo(17,20.5f);q.quadTo(18.4f,20.5f,18.4f,19);q.lineTo(18.4f,10);g.drawPath(q,p);g.drawRoundRect(10,14,14,20.5f,1,1,p);break;
            case "bell":
                q.moveTo(4,17);q.cubicTo(6.5f,15,6,12,6.3f,10);q.cubicTo(6.8f,3.4f,17.2f,3.4f,17.7f,10);q.quadTo(17.8f,15,20,17);q.lineTo(4,17);g.drawPath(q,p);g.drawArc(9.7f,17,14.4f,21,5,170,false,p);line(g,12,3.3f,12,4.7f);break;
            case "report":
                g.drawRoundRect(4,3,20,21.2f,2.4f,2.4f,p);line(g,7.5f,15.5f,10.5f,12,13,13,16.5f,8.5f);line(g,7.5f,18,16,18);break;
            case "pill":
                g.save();g.rotate(40,12,12);g.drawRoundRect(7.3f,2.8f,16.7f,21.2f,4.7f,4.7f,p);line(g,7.4f,12,16.6f,12);g.restore();break;
            case "moon":
                q.moveTo(18.8f,15.9f);q.cubicTo(11,17.1f,7.3f,11.5f,9.5f,4);q.cubicTo(.8f,7.4f,3,18.9f,11,20);q.quadTo(16,20.6f,18.8f,15.9f);g.drawPath(q,p);line(g,16.5f,5,16.5f,8.5f);line(g,14.8f,6.75f,18.2f,6.75f);break;
            case "sun":
                g.drawCircle(12,12,4.2f,p);for(int i=0;i<8;i++){g.save();g.rotate(45*i,12,12);line(g,12,2.8f,12,5.2f);g.restore();}break;
            case "note":
                g.drawRoundRect(4,3.5f,19.2f,20.5f,2,2,p);line(g,8,8.5f,15.5f,8.5f);line(g,8,12,14,12);line(g,8,15.5f,12,15.5f);break;
            case "calendar":
                g.drawRoundRect(3.5f,5.5f,20.5f,20.5f,2.2f,2.2f,p);line(g,4,10.2f,20,10.2f);line(g,7.5f,3,7.5f,7.5f);line(g,16.5f,3,16.5f,7.5f);dot(g,8,14.7f,1);dot(g,12,14.7f,1);break;
            case "leaf":
                q.moveTo(4,18.7f);q.cubicTo(3,9,8,4.5f,20,4.3f);q.cubicTo(20,15,14,19.5f,6,18.3f);g.drawPath(q,p);line(g,3.2f,21,15.2f,9);break;
            case "chevron-left":line(g,14.8f,5,7.7f,12,14.8f,19);break;
            case "chevron-right":line(g,9.2f,5,16.3f,12,9.2f,19);break;
            case "down":line(g,5.5f,9.1f,12,15,18.5f,9.1f);break;
            case "plus":line(g,12,4,12,20);line(g,4,12,20,12);break;
            case "check":line(g,4,12.2f,9.7f,17.5f,20,6.7f);break;
            case "lock":g.drawRoundRect(5,10,19,20.8f,2,2,p);g.drawArc(8,3,16,16,180,180,false,p);dot(g,12,15.5f,1.1f);break;
        }g.restore();
    }
}


/** Single hand-lettered enamel wayfinding sign. The edge and nail marks scale with density,
 * never with the length of the translated text. */
final class FieldSign extends Drawable {
    private final float d;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path sign=new Path();
    FieldSign(Context c){d=c.getResources().getDisplayMetrics().density;}
    private void sign(float left,float top,float right,float bottom,float r){
        sign.reset();sign.moveTo(left+r*2,top);sign.lineTo(right-r*2,top);
        sign.quadTo(right-r*1.7f,top+r*1.2f,right,top+r*1.5f);sign.lineTo(right,bottom-r*1.5f);
        sign.quadTo(right-r*1.7f,bottom-r*1.2f,right-r*2,bottom);sign.lineTo(left+r*2,bottom);
        sign.quadTo(left+r*1.7f,bottom-r*1.2f,left,bottom-r*1.5f);sign.lineTo(left,top+r*1.5f);
        sign.quadTo(left+r*1.7f,top+r*1.2f,left+r*2,top);sign.close();
    }
    public void draw(Canvas c){Rect b=getBounds();float l=b.left+1.5f*d,t=b.top+2*d,r=b.right-1.5f*d,z=b.bottom-2*d;
        sign(l,t+d,r,z+d,3*d);p.setStyle(Paint.Style.FILL);p.setColor(0xff976e45);c.drawPath(sign,p);
        sign(l,t,r,z,3*d);p.setColor(0xfffff1d6);c.drawPath(sign,p);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(d);p.setColor(0xff765a3d);c.drawPath(sign,p);
        sign(l+3*d,t+3*d,r-3*d,z-3*d,2.5f*d);p.setStrokeWidth(.7f*d);p.setColor(0xffc6a57a);c.drawPath(sign,p);
        p.setStyle(Paint.Style.FILL);p.setColor(0xff8d6e4e);c.drawCircle(l+6*d,(t+z)/2,1*d,p);c.drawCircle(r-6*d,(t+z)/2,1*d,p);
    }
    public void setAlpha(int a){}public void setColorFilter(ColorFilter f){}public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}

final class NavUnderline extends Drawable {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);private final float dp;
    NavUnderline(Context c,int color){p.setColor(color);dp=c.getResources().getDisplayMetrics().density;}
    public void draw(Canvas c){Rect b=getBounds();float y=b.bottom-2*dp;c.drawRoundRect(b.exactCenterX()-9*dp,y,b.exactCenterX()+9*dp,y+1.5f*dp,dp,dp,p);}
    public void setAlpha(int a){p.setAlpha(a);}public void setColorFilter(ColorFilter f){p.setColorFilter(f);}public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
