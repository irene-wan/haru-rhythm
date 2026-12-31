package com.harurhythm.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Comparator;
import java.util.ArrayList;

/** Offline, density-neutral scenes. Only one theme's decoded assets are retained in the cache.
 * Both prop geometry and the route use the base plate's coordinate space, irrespective of density. */
final class VillageArt {
    static final class Item {
        final String id; final float x,y,w; final int level,bit; final Bitmap image; final String label;
        Item(String id,JSONObject j,Bitmap b){
            this.id=id;image=b;x=unit(j,"x",.5f);y=unit(j,"y",.65f);w=unit(j,"width",.18f);
            level=id.startsWith("stage")?Integer.parseInt(id.substring(5)):0;
            bit="flowerbed".equals(id)?1:"lantern".equals(id)?2:"bench".equals(id)?4:0;
            label=j.optString("label",level>0?VillageSceneView.PLACES[level]:id);
        }
        boolean shown(int stage,int decorations){return level>0?level<=stage:(bit&decorations)!=0;}
    }
    final VillageTheme theme; final boolean courtyard; final Bitmap originalIdle; final Bitmap scene; final Item[] items;
    final VillageMap game;
    final float left,right,y,width; final float starterX,starterY; final String starterLabel;
    String placeName(int level){if(level==1)return starterLabel;for(Item p:items)if(p.level==level)return p.label;return VillageSceneView.PLACES[level];}
    private static VillageArt cached,homeCache;
    static synchronized VillageArt home(Context c){
        if(homeCache==null)homeCache=new VillageArt(c.getApplicationContext(),VillageTheme.A,true);
        return homeCache;
    }
    static synchronized VillageArt load(Context c,VillageTheme t){
        if(cached==null||cached.theme!=t)cached=new VillageArt(c.getApplicationContext(),t,false);
        return cached;
    }
    private static float unit(JSONObject j,String key,float fallback){
        if(j==null)return fallback;float n=(float)j.optDouble(key,fallback);return Float.isFinite(n)?Math.max(0f,Math.min(1f,n)):fallback;
    }
    private VillageArt(Context c,VillageTheme t,boolean close){
        theme=t;courtyard=close;String path="villages/"+(close?"a-home":t.id)+"/";scene=decode(c,path+"scene",1600);
        originalIdle=close?decode(c,path+"idle",768):null;
        JSONObject root=null;
        try(InputStream in=c.getAssets().open(path+"scene.json");ByteArrayOutputStream b=new ByteArrayOutputStream()){
            byte[] buf=new byte[2048];int n;while((n=in.read(buf))!=-1&&b.size()<65536)b.write(buf,0,n);
            root=new JSONObject(b.toString("UTF-8"));
        }catch(Exception ex){Log.w("VillageArt","Scene placement unavailable for "+t.id,ex);}
        JSONObject cat=root!=null?root.optJSONObject("cat"):null;
        float a=unit(cat,"left",.40f),b=unit(cat,"right",.60f);left=Math.min(a,b);right=Math.max(a,b);
        y=unit(cat,"y",.75f);width=unit(cat,"width",.22f);
        JSONObject starter=root!=null?root.optJSONObject("starter"):null;
        starterLabel=starter==null?t.name:starter.optString("label",t.name);starterX=unit(starter,"x",.53f);starterY=unit(starter,"y",.50f);
        ArrayList<Item> all=new ArrayList<>();JSONArray rows=root==null?null:root.optJSONArray("items");
        if(rows!=null)for(int i=0;i<rows.length();i++){JSONObject obj=rows.optJSONObject(i);if(obj==null)continue;
            String id=obj.optString("id");if(!id.matches("stage[2-7]|flowerbed|lantern|bench"))continue;
            Bitmap im=decode(c,path+id,768);if(im!=null)all.add(new Item(id,obj,im));}
        all.sort(Comparator.comparingDouble(o->o.y));items=all.toArray(new Item[0]);
        game=new VillageMap(root==null?null:root.optJSONObject("game"),this);
    }
    private static Bitmap decode(Context c,String path,int max){
        for(String ext:new String[]{".webp",".png"}){
            try{
                BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
                try(InputStream in=c.getAssets().open(path+ext)){BitmapFactory.decodeStream(in,null,o);}
                o.inJustDecodeBounds=false;o.inScaled=false;o.inPreferredConfig=Bitmap.Config.ARGB_8888;o.inSampleSize=1;
                while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>max*1.35f)o.inSampleSize*=2;
                try(InputStream in=c.getAssets().open(path+ext)){Bitmap b=BitmapFactory.decodeStream(in,null,o);
                    if(b!=null){b.setDensity(Bitmap.DENSITY_NONE);return b;}}
            }catch(IOException ignored){/* Try fallback format; missing art cannot prevent a diary entry. */}
        }
        return null;
    }
}
