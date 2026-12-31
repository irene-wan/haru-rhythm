package com.harurhythm.app;
import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Identical affordance for every scale value; a mark means selected, never "good". */
final class ScoreMark extends Drawable {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); private final boolean checked;
    ScoreMark(int color,int px,boolean checked){this.checked=checked;p.setColor(color);setBounds(0,0,px,px);}
    @Override public void draw(Canvas c){Rect b=getBounds();float r=b.width()*.33f;
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1f,b.width()*.064f));c.drawCircle(b.exactCenterX(),b.exactCenterY(),r,p);
        if(checked){p.setStyle(Paint.Style.FILL);c.drawCircle(b.exactCenterX(),b.exactCenterY(),r*.53f,p);}
    }
    @Override public void setAlpha(int a){p.setAlpha(a);}
    @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
