package com.harurhythm.app;

import java.util.ArrayList;
import java.util.Arrays;

/** A painted path is an undirected metric graph. A tap or a moving resident can fall
 * between nodes. Both ends of the trip are split into the graph before finding a route:
 * changing direction mid-stride can never send the animal across water or through a wall. */
final class VillagePaths {
    static final class Point {
        final float x,y;
        Point(float x,float y){this.x=x;this.y=y;}
    }
    static final class Snap {
        final Point point; final int a,b; final float distance;
        Snap(Point p,int a,int b,float d){point=p;this.a=a;this.b=b;distance=d;}
    }
    final Point[] p; final boolean[][] edge; final float aspect; final int[] minStage; int stage=1;
    VillagePaths(Point[] p,boolean[][] edge,float heightOverWidth){
        this.p=p;this.edge=edge;minStage=new int[p.length];aspect=Math.max(.1f,heightOverWidth);
    }
    float distance(Point a,Point b){return distance(a.x,a.y,b.x,b.y);}
    float distance(float ax,float ay,float bx,float by){return (float)Math.hypot(ax-bx,(ay-by)*aspect);}
    Snap node(int i){return new Snap(p[i],i,i,0);}
    Snap snap(float x,float y){
        float best=Float.POSITIVE_INFINITY,px=p[0].x,py=p[0].y;int a=0,b=0;
        for(int i=0;i<p.length;i++)for(int j=i+1;j<p.length;j++)if(edge[i][j]&&minStage[i]<=stage&&minStage[j]<=stage){
            float dx=p[j].x-p[i].x,dy=(p[j].y-p[i].y)*aspect;
            float t=((x-p[i].x)*dx+(y-p[i].y)*aspect*dy)/Math.max(1e-9f,dx*dx+dy*dy);
            t=Math.max(0,Math.min(1,t));
            float nx=p[i].x+dx*t,ny=p[i].y+(p[j].y-p[i].y)*t,d=distance(x,y,nx,ny);
            if(d<best){best=d;px=nx;py=ny;a=i;b=j;}
        }
        return new Snap(new Point(px,py),a,b,best);
    }
    /** Route excludes origin; includes exact projected destination (not just nearest endpoint). */
    Point[] route(Snap from,Snap to){
        int n=p.length,src=n,dst=n+1,total=n+2;
        Point[] all=Arrays.copyOf(p,total);all[src]=from.point;all[dst]=to.point;
        int[] prev=new int[total];Arrays.fill(prev,-1);
        float[] cost=new float[total];Arrays.fill(cost,Float.POSITIVE_INFINITY);cost[src]=0;
        boolean[] done=new boolean[total];
        for(int k=0;k<total;k++){
            int u=-1;for(int i=0;i<total;i++)if(!done[i]&&(u<0||cost[i]<cost[u]))u=i;
            if(u<0||!Float.isFinite(cost[u])||u==dst)break;done[u]=true;
            for(int v=0;v<total;v++){
                if(done[v]||v==u)continue;
                boolean allowed;
                if(u==src&&v==dst)allowed=(from.a==to.a&&from.b==to.b)||(from.a==to.b&&from.b==to.a);
                else if(u==src)allowed=v==from.a||v==from.b;
                else if(v==dst)allowed=u==to.a||u==to.b;
                else allowed=u<n&&v<n&&minStage[u]<=stage&&minStage[v]<=stage&&edge[u][v];
                if(!allowed)continue;
                float alt=cost[u]+distance(all[u],all[v]);
                if(alt<cost[v]){cost[v]=alt;prev[v]=u;}
            }
        }
        if(prev[dst]<0)return new Point[0];
        ArrayList<Point> path=new ArrayList<>();
        for(int at=dst;at!=src;at=prev[at])path.add(all[at]);
        ArrayList<Point> clean=new ArrayList<>();Point last=from.point;
        for(int i=path.size()-1;i>=0;i--){Point q=path.get(i);if(distance(last,q)>.00001f){clean.add(q);last=q;}}
        return clean.toArray(new Point[0]);
    }
}
