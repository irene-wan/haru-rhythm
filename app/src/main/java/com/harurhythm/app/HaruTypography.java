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
            if(display==null){try{display=Typeface.createFromAsset(context.getAssets(),"fonts/HaruJournalHeadings-Bold.ttf");}
                catch(RuntimeException e){display=Typeface.create("sans-serif-medium",Typeface.NORMAL);}}
            return display;
        }
    }
    private static Typeface tea;
    static synchronized Typeface teaWordmark(Context context){
        if(tea==null){try{tea=Typeface.createFromAsset(context.getAssets(),"fonts/HaruTeaWordmark.otf");}
            catch(RuntimeException ex){tea=Typeface.create("serif",Typeface.BOLD);}}
        return tea;
    }
    static void apply(TextView t,float sp){t.setTypeface(display(t.getContext()));t.setTextSize(sp);t.setLetterSpacing(0f);}
}
