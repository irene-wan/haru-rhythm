package com.harurhythm.app;
import android.content.Context;
import android.graphics.Typeface;
import android.widget.TextView;

/** Local display lettering for the forest journal; body and controls keep Android's legible type. */
final class HaruTypography {
    private HaruTypography(){}
    private static volatile Typeface display;
    static Typeface display(Context context){
        Typeface seen=display;if(seen!=null)return seen;
        synchronized(HaruTypography.class){
            if(display==null){try{display=Typeface.createFromAsset(context.getAssets(),"fonts/Gaegu-Bold.ttf");}
                catch(RuntimeException e){display=Typeface.create("sans-serif-medium",Typeface.NORMAL);}}
            return display;
        }
    }
    static void apply(TextView t,float sp){t.setTypeface(display(t.getContext()));t.setTextSize(sp);t.setLetterSpacing(0f);}
}
