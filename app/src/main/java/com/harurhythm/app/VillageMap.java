package com.harurhythm.app;

import android.graphics.RectF;
import android.graphics.Path;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** Art direction belongs to the plate: the focus, shore, bridge and doorstep do not move
 * when the device changes size. Bitmaps, props, touch targets and routes share one camera. */
final class VillageMap {
    static final class Wisp {
        final String type;final float x,y;
        Wisp(String type,float x,float y){this.type=type;this.x=x;this.y=y;}
    }
    final float focusX,focusY,zoom,visibleWidth,aspect,topY,bottomY,topScale,bottomScale;
    final int start;final String[] onTop; final boolean fitComposition;
    final VillagePaths.Point[] p;final boolean[][] edge;final int[] min;
    final Map<String,Integer> targets=new HashMap<>();
    final Map<String,RectF> hotspots=new HashMap<>();
    final Wisp[] ambient;
    static final class Foreground{
        final float frontY;final Path outline=new Path();final RectF bounds=new RectF();
        Foreground(JSONObject obj){
            frontY=v(obj,"frontY",0,0,1);JSONArray points=obj==null?null:obj.optJSONArray("outline");
            if(points!=null)for(int i=0,n=Math.min(points.length(),1024);i<n;i++){
                JSONArray q=points.optJSONArray(i);if(q==null||q.length()<2)continue;
                float x=(float)q.optDouble(0,0),y=(float)q.optDouble(1,0);
                if(i==0)outline.moveTo(x,y);else outline.lineTo(x,y);
            }
            outline.close();outline.computeBounds(bounds,true);
        }
    }
    final Foreground[] foreground;
    static float clip(float n,float a,float b){return Math.max(a,Math.min(b,n));}
    static float v(JSONObject j,String k,float d,float lo,float hi){
        float n=j!=null?(float)j.optDouble(k,d):d;return Float.isFinite(n)?clip(n,lo,hi):d;
    }
    VillageMap(JSONObject game,VillageArt art){
        fitComposition=art.courtyard;aspect=art.scene==null?1.5f:art.scene.getHeight()/(float)art.scene.getWidth();
        JSONObject c=game==null?null:game.optJSONObject("camera");
        focusX=v(c,"x",.49f,0,1);focusY=v(c,"y",Math.max(.44f,art.y-.13f),0,1);
        zoom=v(c,"zoom",1.37f,1f,3f);visibleWidth=v(c,"visibleWidth",0,0,1);
        JSONObject depth=game==null?null:game.optJSONObject("perspective");
        topY=v(depth,"topY",.30f,0,1);bottomY=Math.max(topY+.001f,v(depth,"bottomY",.80f,0,1));
        topScale=v(depth,"topScale",.88f,.35f,1.35f);bottomScale=v(depth,"bottomScale",1f,.35f,1.35f);
        JSONArray nodes=game==null?null:game.optJSONArray("nodes");
        int n=nodes==null?0:nodes.length();
        if(n<2||n>128){
            p=new VillagePaths.Point[]{new VillagePaths.Point(art.left,art.y),new VillagePaths.Point((art.left+art.right)/2,art.y),new VillagePaths.Point(art.right,art.y)};
            min=new int[3];onTop=new String[3];edge=new boolean[][]{{false,true,false},{true,false,true},{false,true,false}};start=1;
        }else{
            p=new VillagePaths.Point[n];min=new int[n];onTop=new String[n];edge=new boolean[n][n];
            for(int i=0;i<n;i++){
                JSONObject j=nodes.optJSONObject(i);
                p[i]=new VillagePaths.Point(v(j,"x",.5f,0,1),v(j,"y",.75f,0,1));min[i]=j==null?1:Math.max(1,Math.min(7,j.optInt("minStage",1)));
                onTop[i]=j==null?null:j.optString("onTop",null);
                JSONArray links=j==null?null:j.optJSONArray("links");
                if(links!=null)for(int k=0;k<links.length();k++){int to=links.optInt(k,-1);if(to>=0&&to<n&&to!=i)edge[i][to]=edge[to][i]=true;}
            }
            int s=game.optInt("start",0);start=s>=0&&s<n?s:0;
        }
        JSONObject t=game==null?null:game.optJSONObject("targets"),h=game==null?null:game.optJSONObject("hotspots");
        if(t!=null){java.util.Iterator<String> keys=t.keys();while(keys.hasNext()){
            String key=keys.next();int i=t.optInt(key,-1);if(i>=0&&i<p.length)targets.put(key,i);
        }}
        if(h!=null){java.util.Iterator<String> keys=h.keys();while(keys.hasNext()){
            String key=keys.next();JSONArray r=h.optJSONArray(key);
            if(r!=null&&r.length()==4){
                float a=(float)r.optDouble(0),b=(float)r.optDouble(1),d=(float)r.optDouble(2),e=(float)r.optDouble(3);
                if(Float.isFinite(a+b+d+e)&&a<d&&b<e)hotspots.put(key,new RectF(a,b,d,e));
            }
        }}
        JSONArray over=game==null?null:game.optJSONArray("foreground");
        foreground=new Foreground[over==null?0:Math.min(12,over.length())];
        for(int i=0;i<foreground.length;i++)foreground[i]=new Foreground(over.optJSONObject(i));
        JSONArray wisps=game==null?null:game.optJSONArray("ambient");int count=wisps==null?0:Math.min(20,wisps.length());
        ambient=new Wisp[count];
        for(int i=0;i<count;i++){JSONObject w=wisps.optJSONObject(i);ambient[i]=new Wisp(w==null?"":w.optString("type"),v(w,"x",.5f,0,1),v(w,"y",.5f,0,1));}
    }
    /** Return painted bridge below feet, only while on its actual deck. No allocation per frame. */
    String underFeet(float x,float y){
        for(int i=0;i<p.length;i++){
            String tag=onTop[i];if(tag==null||tag.isEmpty())continue;
            float dx=x-p[i].x,dy=(y-p[i].y)*aspect;if(dx*dx+dy*dy<.0008f)return tag;
            for(int j=i+1;j<p.length;j++)if(edge[i][j]&&tag.equals(onTop[j])){
                float vx=p[j].x-p[i].x,vy=(p[j].y-p[i].y)*aspect;
                float t=clip((dx*vx+dy*vy)/Math.max(.000001f,vx*vx+vy*vy),0,1);
                float ex=dx-t*vx,ey=dy-t*vy;if(ex*ex+ey*ey<.0008f)return tag;
            }
        }return null;
    }
    float scale(float y){return topScale+(bottomScale-topScale)*clip((y-topY)/(bottomY-topY),0,1);}
    VillagePaths makeGraph(){
        VillagePaths graph=new VillagePaths(p,edge,aspect);System.arraycopy(min,0,graph.minStage,0,min.length);return graph;
    }
}
