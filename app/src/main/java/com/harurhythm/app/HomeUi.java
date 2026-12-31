package com.harurhythm.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Lightweight native components, shared only by the diary and reminder-settings screens. */
final class HomeUi {
    static final int PAPER = 0xfff8f4e9, CARD = 0xfffffcf4, INK = 0xff32463c, QUIET = 0xff526257,
            SAGE = 0xffdce9d5, LEAF = 0xff47624f, HONEY = 0xfff5e2bb, ROSE = 0xfff3dfd5,
            LINE = 0xffd8dbcb, SKY = 0xffe0e9e9;
    final Context c;
    HomeUi(Context c){this.c=c;}
    int dp(float value){return Math.round(c.getResources().getDisplayMetrics().density * value);}
    GradientDrawable bg(int color, int radius, boolean border){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));
        if(border)d.setStroke(dp(1),LINE);return d;
    }
    void click(View v, int color, int radius, Runnable action){
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x3036543e),bg(color,radius,false),null));
        v.setClickable(true);v.setFocusable(true);v.setOnClickListener(x->action.run());
    }
    LinearLayout col(){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.VERTICAL);return l;}
    LinearLayout row(){LinearLayout l=new LinearLayout(c);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    TextView text(String s,float size,int color,boolean bold){
        TextView t=new TextView(c);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setIncludeFontPadding(true); t.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY);
        t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",Typeface.NORMAL));return t;
    }
    TextView button(String s,int color,int ink,Runnable action){
        TextView t=text(s,15,ink,true); t.setGravity(Gravity.CENTER);t.setMinHeight(dp(48));pad(t,12,6);
        click(t,color,14,action);t.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View host,android.view.accessibility.AccessibilityNodeInfo info){
                super.onInitializeAccessibilityNodeInfo(host,info);info.setClassName(android.widget.Button.class.getName());
            }
        });return t;
    }
    void space(LinearLayout l,int n){
        View v=new View(c);v.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        if(l.getOrientation()==LinearLayout.VERTICAL)l.addView(v,new LinearLayout.LayoutParams(1,dp(n)));
        else l.addView(v,new LinearLayout.LayoutParams(dp(n),1));
    }
    void weight(LinearLayout row,View v){row.addView(v,new LinearLayout.LayoutParams(0,LinearLayout.LayoutParams.WRAP_CONTENT,1));}
    void divider(LinearLayout col){View v=new View(c);v.setBackgroundColor(LINE);col.addView(v,new LinearLayout.LayoutParams(-1,dp(1)));}
}
