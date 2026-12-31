package com.harurhythm.app;

import android.graphics.RectF;

/** The editor, renderer, picking and gesture conversion all share this single transform. */
final class VillageCamera {
    final VillageMap map;
    final RectF world=new RectF();
    int width,height;
    float cx,cy,factor;
    boolean overview;
    VillageCamera(VillageMap map){this.map=map;reset();}
    void reset(){cx=map.focusX;cy=map.focusY;factor=map.fitComposition?1f:width>0&&map.visibleWidth>0?VillageMap.clip(width/map.visibleWidth/cover(),1,3.5f):map.zoom;overview=false;update(width,height);}
    private float cover(){return map.fitComposition?Math.min(width,height/map.aspect):Math.max(width,height/map.aspect);}
    void update(int w,int h){
        boolean first=width==0; width=w;height=h;if(w<=0||h<=0)return;
        if(first&&!overview&&!map.fitComposition&&map.visibleWidth>0)factor=VillageMap.clip(w/map.visibleWidth/cover(),1,3.5f);
        float sw=overview?Math.min(width,height/map.aspect):cover()*factor,sh=sw*map.aspect;
        if(overview){cx=.5f;cy=.5f;}
        float halfX=.5f*width/sw,halfY=.5f*height/sh;
        cx=halfX>=.5f?.5f:VillageMap.clip(cx,halfX,1-halfX);
        cy=halfY>=.5f?.5f:VillageMap.clip(cy,halfY,1-halfY);
        float l=width*.5f-cx*sw,t=height*.5f-cy*sh;world.set(l,t,l+sw,t+sh);
    }
    void showAll(){overview=true;update(width,height);}
    float x(float v){return world.left+world.width()*v;}
    float y(float v){return world.top+world.height()*v;}
    float u(float x){return (x-world.left)/world.width();}
    float v(float y){return (y-world.top)/world.height();}
    void pan(float dx,float dy){if(overview||width<=0)return;cx-=dx/world.width();cy-=dy/world.height();update(width,height);}
    void zoomAt(float s,float x,float y){
        if(!Float.isFinite(s)||s<=0||width<=0)return;
        float u=u(x),v=v(y),newWidth=world.width()*s;
        float fit=Math.min(width,height/map.aspect);
        if(newWidth<=fit*1.004f){if(map.fitComposition)reset();else showAll();return;}
        overview=false;factor=VillageMap.clip(newWidth/cover(),fit/cover(),3.5f);float sw=cover()*factor,sh=sw*map.aspect;
        cx=u-(x-width*.5f)/sw;cy=v-(y-height*.5f)/sh;update(width,height);
    }
    void track(float x,float y,float dt,float catWidth){
        // A paw target is at the feet, not at the center of the sprite. Keep its silhouette
        // and the space above its ears on screen as well as the ground contact point.
        if(overview||width<=0)return;
        float ax=x(x),ay=y(y);
        float padX=Math.min(width*.39f,Math.max(width*.17f,catWidth*.49f+width*.025f));
        float padY=Math.min(height*.64f,Math.max(height*.34f,catWidth*.89f+height*.045f));
        float tx=VillageMap.clip(ax,padX,width-padX),ty=VillageMap.clip(ay,padY,height*.78f);
        float a=1-(float)Math.exp(-dt*5f);
        pan((tx-ax)*a,(ty-ay)*a);
    }
}
