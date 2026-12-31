package com.harurhythm.app;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.io.InputStream;
import java.io.IOException;

/** Real, downsampled packaged art; opening the picker never decodes three full-sized worlds. */
final class ThemeThumbnail extends View {
    final VillageTheme theme; final Bitmap thumb;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    final RectF dst=new RectF(); final Path mask=new Path();
    ThemeThumbnail(Context c,VillageTheme t){super(c);theme=t;Bitmap b=null;
        for(String ext:new String[]{".webp",".png"})try(InputStream in=c.getAssets().open("villages/"+(t==VillageTheme.A?"a-home":t.id)+"/scene"+ext)){
            BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=8;opts.inScaled=false;b=BitmapFactory.decodeStream(in,null,opts);if(b!=null)break;
        }catch(IOException ignored){}
        thumb=b;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){
        mask.reset();float r=8*getResources().getDisplayMetrics().density;mask.addRoundRect(0,0,w,h,r,r,Path.Direction.CW);
        if(thumb!=null){float z=Math.max(w/(float)thumb.getWidth(),h/(float)thumb.getHeight()),sw=z*thumb.getWidth(),sh=z*thumb.getHeight();
            float focus=theme==VillageTheme.A?.31f:theme==VillageTheme.C?.48f:.31f;
            float top=Math.min(0f,Math.max(h-sh,h*.5f-sh*focus));dst.set((w-sw)/2,top,(w+sw)/2,top+sh);}
    }
    @Override protected void onDraw(Canvas c){int s=c.save();c.clipPath(mask);c.drawColor(theme.wash);if(thumb!=null)c.drawBitmap(thumb,null,dst,p);c.restoreToCount(s);}
}
