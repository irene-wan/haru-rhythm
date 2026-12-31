package com.harurhythm.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Picture;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.View;
import android.view.accessibility.AccessibilityManager;
import java.util.Calendar;

/**
 * Lantern Brook. The ground, not an illustration in a card, is the home screen.
 * The brook runs through every stage; houses perch on either bank at different heights.
 * Effects animate on a separate pass from the cached landscape. No record values enter this view.
 */
public final class VillageSceneView extends View {
    private static final int W = 360, H = 500, FRAME_MS = 42;
    private static final int INK=0xff5f5046, BARK=0xff88765d, TWIG=0xff6a7955,
        CREAM=0xfff9e7bc, STRAW=0xffefd6a0, SHADE=0xffcdb384, BRICK=0xffb66d56,
        STONE=0xffb3b192, SLATE=0xff78877a, GOLD=0xffe8b967, MOSS=0xff719467;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.DITHER_FLAG);
    private final Path q=new Path();
    private final Rect visible=new Rect();
    private final VillageCatRenderer cats;
    private final BrushTailActor.Pose hero=new BrushTailActor.Pose(),other=new BrushTailActor.Pose();
    private float heroTimeAtHello;
    private AccessibilityManager accessibility;
    private SharedPreferences prefs;
    private boolean ready,running,dusk;
    private int stage=1,decos;
    private float seconds,helloAt=-5;
    private long lastTick,timeCheck;
    private Picture ground;
    // A fixed seed, never derived from dates or tracking information. It keeps the same meadow.
    private static float random(int n){int v=n*374761393+668265263;v=(v^(v>>>13))*1274126177;return (v&65535)/65535f;}
    private static float wave(float x){return (float)Math.sin(x);}
    private static float unit(float x){return x-(float)Math.floor(x);}
    private final Runnable tick=new Runnable(){public void run(){
        if(!running)return;
        if(!eligible()){stop();return;}
        long now=SystemClock.uptimeMillis();seconds+=Math.min(100L,Math.max(0L,now-lastTick))*.001f;
        lastTick=now;if(now-timeCheck>60000){checkLight();timeCheck=now;} invalidate();postDelayed(this,FRAME_MS);
    }};
    private final SharedPreferences.OnSharedPreferenceChangeListener motionWatcher=(s,k)->{if("scene_motion".equals(k)){refresh();invalidate();}};
    public VillageSceneView(Context context){
        super(context);
        cats=VillageCatRenderer.body(context);
        prefs=context.getSharedPreferences("ui",Context.MODE_PRIVATE);
        accessibility=context.getSystemService(AccessibilityManager.class);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        setClickable(true);
        setFocusable(true);
        checkLight();
        setProgress(VillageProgress.snapshot(context));ready=true;
    }
    public void setProgress(VillageProgress.Snapshot s){
        if(s==null)return;
        int next=Math.min(7,Math.max(1,s.stage));
        int d=(s.hasDecoration("flowerbed")?1:0)|(s.hasDecoration("lantern")?2:0)|(s.hasDecoration("bench")?4:0);
        if(stage!=next||decos!=d){stage=next;decos=d;ground=null;}
        String[] labels={"찻집 터","들꽃밭","우편 오두막","나무다리","유리 온실","연못 독서터","마을 장터"};
        setContentDescription("시냇가 고양이 마을, "+stage+"단계. "+labels[stage-1]+
            ((d&1)!=0?", 꽃 화단":"")+((d&2)!=0?", 등불":"")+((d&4)!=0?", 벤치":"")+". 고양이에게 인사하기");
        invalidate();
    }
    public void greet(){
        if(!reducing() && (helloAt<0||seconds-helloAt>=HELLO_SECONDS)){
            heroTimeAtHello=heroTime(seconds);helloAt=seconds;
        }
        invalidate();
    }
    private static final float HELLO_SECONDS=1.1f;
    // Freeze the resident on its actual tile for the greeting. On return the actor clock
    // continues from that tile rather than teleporting to catch up with the scenery.
    private float heroTime(float t){
        return helloAt<0 || t<helloAt ? t : heroTimeAtHello+Math.max(0,t-helloAt-HELLO_SECONDS);
    }
    private boolean reducing(){
        return !prefs.getBoolean("scene_motion",true)||!ValueAnimator.areAnimatorsEnabled()
            ||(accessibility!=null&&accessibility.isTouchExplorationEnabled());
    }
    private void checkLight(){
        int hour=Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        boolean dim=hour<6||hour>=18;
        if(dusk!=dim){dusk=dim;ground=null;}
    }
    private boolean eligible(){return ready&&isAttachedToWindow()&&getWindowVisibility()==VISIBLE&&isShown()&&
        hasWindowFocus()&&!reducing()&&getGlobalVisibleRect(visible)&&!visible.isEmpty();}
    private void stop(){running=false;removeCallbacks(tick);}
    private void refresh(){if(!ready)return;if(!eligible()){stop();return;}if(!running){
        running=true;lastTick=SystemClock.uptimeMillis();checkLight();postDelayed(tick,FRAME_MS);invalidate();
    }}
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();prefs.registerOnSharedPreferenceChangeListener(motionWatcher);post(this::refresh);}
    @Override protected void onDetachedFromWindow(){stop();prefs.unregisterOnSharedPreferenceChangeListener(motionWatcher);super.onDetachedFromWindow();}
    @Override public void onVisibilityAggregated(boolean vis){super.onVisibilityAggregated(vis);if(ready){if(vis)refresh();else stop();}}
    @Override protected void onWindowVisibilityChanged(int v){super.onWindowVisibilityChanged(v);refresh();}
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);refresh();}
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){super.onSizeChanged(w,h,oldW,oldH);if(ready)post(this::refresh);}
    @Override protected void onDraw(Canvas c){super.onDraw(c);renderFrame(c,seconds,reducing());}
    private int tint(int day,int night){return dusk?night:day;}
    private void fill(int color){p.setShader(null);p.setColorFilter(null);p.setPathEffect(null);p.setColor(color);p.setStyle(Paint.Style.FILL);}
    private void stroke(int color,float width){fill(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);}
    private void finish(Canvas c,int color,int edge,float width){if(color!=0){fill(color);c.drawPath(q,p);}if(width>0){stroke(edge,width);c.drawPath(q,p);}}
    private void poly(Canvas c,int color,int edge,float w,float...v){q.rewind();q.moveTo(v[0],v[1]);for(int i=2;i<v.length;i+=2)q.lineTo(v[i],v[i+1]);q.close();finish(c,color,edge,w);}
    private void line(Canvas c,int col,float width,float...v){q.rewind();q.moveTo(v[0],v[1]);for(int i=2;i<v.length;i+=2)q.lineTo(v[i],v[i+1]);finish(c,0,col,width);}
    private void curve(Canvas c,int color,int edge,float w,boolean close,float x,float y,float...v){
        q.rewind();q.moveTo(x,y);for(int i=0;i+5<v.length;i+=6)q.cubicTo(v[i],v[i+1],v[i+2],v[i+3],v[i+4],v[i+5]);
        if(close)q.close();finish(c,color,edge,w);
    }
    private void oval(Canvas c,int col,float x,float y,float rx,float ry){fill(col);c.drawOval(x-rx,y-ry,x+rx,y+ry,p);}
    private void ring(Canvas c,int col,int edge,float w,float x,float y,float rx,float ry){oval(c,col,x,y,rx,ry);stroke(edge,w);c.drawOval(x-rx,y-ry,x+rx,y+ry,p);}
    private void s(Canvas c,float x,float y,float scale){c.save();c.translate(x,y);c.scale(scale,scale);}
    private void shadow(Canvas c,float x,float y,float rx,float ry){oval(c,tint(0x2983955a,0x30647d72),x+rx*.09f,y+1,rx,ry);}
    private void layer(Canvas c){
        int grass=tint(0xffbacb90,0xffa9bd94),pale=tint(0xffcad79f,0xffb7c99c),dark=tint(0xffa1bb85,0xff97ad89);
        c.drawColor(tint(0xffe0ead5,0xffbabfc9));
        // Long neighboring hills emerge from the far bank; the camera is above the tea garden.
        curve(c,tint(0xffadcbb5,0xffa2b7ae),0,0,true,-120,69,-58,21,9,53,64,41,114,29,158,63,209,43,275,20,322,17,396,43,455,61,485,34,505,51,510,104,-120,114,-120,69);
        curve(c,tint(0xff92b89d,0xff8ba99e),0,0,true,-140,90,-60,91,-8,53,50,66,110,82,150,35,218,58,271,76,337,37,425,49,490,50,520,82,530,102,460,136,-100,146,-140,90);
        curve(c,dark,0,0,true,-150,126,-49,123,11,62,68,81,116,100,178,74,213,80,285,95,342,43,481,72,512,167,515,370,530,610,365,615,-50,610,-130,578,-140,390,-145,220,-150,126);
        curve(c,grass,0,0,true,-130,174,-32,131,29,129,67,113,97,101,131,99,172,109,222,125,277,98,318,94,362,92,411,104,502,91,531,273,521,428,520,601,374,609,11,604,-126,599,-136,409,-133,299,-130,174);
        // Moss islands are low-contrast and asymmetrical. Blank ground is part of the scene.
        curve(c,pale,0,0,true,-22,268,34,242,38,188,102,177,151,172,147,153,196,152,229,153,262,159,265,191,272,216,247,232,256,255,263,285,250,318,209,330,161,352,136,362,89,358,42,349,36,312,-22,312,-42,293,-36,279,-22,268);
        curve(c,tint(0xffadbf85,0xff9bb28b),0,0,true,-44,373,4,373,33,350,61,355,88,361,121,348,126,380,131,401,185,390,180,420,168,457,90,458,40,484,-31,466,-49,426,-44,373);
        // Fine grass/pebble accents are distributed in small islands, not repeating screen wallpaper.
        for(int i=0;i<184;i++){float x=15+330*random(i+14),y=112+338*random(i+632);
            if(random(i+960)>.47f)grass(c,x,y,.44f+random(i+1233)*.38f,0);
            else{float rr=.55f+random(i+405)*.8f;oval(c,tint(0xffaabe86,0xff95aa88),x,y,rr,rr*.46f);}}
        brook(c);
        // Dry footpath from the garden gate past the main door and out toward the ford.
        int path=tint(0xffd7cba1,0xffc8c3a2);
        curve(c,path,0,0,true,49,539,52,459,107,410,124,377,141,345,130,314,137,291,144,267,163,263,162,239,162,225,149,210,140,201,145,196,155,195,162,201,178,222,188,238,174,258,163,279,155,281,151,298,147,316,160,346,145,380,132,409,85,451,83,513,76,537,61,554,49,539);
        curve(c,path,0,0,true,159,259,190,247,217,259,246,269,259,273,269,273,282,274,283,279,278,282,274,283,245,283,216,267,196,266,181,265,169,270,154,278,152,273,157,267,159,259);
        for(int i=0;i<8;i++){float k=i/7f,x=151+12*wave(k*3),y=204+k*43;flagstone(c,x+(i%2==0?2:-2),y,4+random(i)*2.1f,2.0f);}
        // Far/canopy trees, painted back to front, with uneven leaf groups.
        for(int i=0;i<32;i++){float x=-91+i*17.4f,y=90-11*wave(i*.36f)+random(i+5)*5;
            pine(c,x,y,.29f+.18f*random(i+85),0);}
        int[][] trees={{-2,145,74},{19,122,61},{46,109,45},{69,112,42},{91,110,44},{117,105,36},{138,102,37},{163,105,33},{204,102,34},{230,109,37},{261,91,39},{296,94,47},{327,98,54},{354,115,60},{382,126,69},{-19,184,88},{12,171,63},{37,146,43},{349,150,58},{373,165,81},{-14,221,62},{362,196,64}};
        for(int i=0;i<trees.length;i++){int[] a=trees[i];if(i%4==1)roundTree(c,a[0],a[1],a[2]/73f,i);else pine(c,a[0],a[1],a[2]/70f,1+i%3);}
        // Pebbled brook banks, not enclosing walls.
        reeds(c,245,128,.55f);reeds(c,301,208,.68f);reeds(c,273,247,.75f);reeds(c,296,333,.8f);
        reeds(c,211,377,.8f);reeds(c,249,405,.65f);reeds(c,353,399,.86f);
        stones(c,75,174,.76f);stones(c,249,229,.75f);stones(c,290,341,.92f);stones(c,42,335,.78f);stones(c,205,408,.88f);
        if(stage>=3){s(c,233,143,.78f);mailHut(c);c.restore();}
        if(stage>=5){s(c,83,160,.80f);glassHouse(c);c.restore();}
        // The tea lodge, always present even if a user never logs.
        s(c,145,204,1.0f);lodge(c);c.restore();
        teaSpot(c,204,218,.94f);
        if(stage>=2){meadow(c,82,248,.92f);meadow(c,66,262,.75f);}
        if(stage>=4){
            // East abutment continues into a footpath, behind the near grove; the west touches the main trail.
            curve(c,path,0,0,true,340,275,347,274,349,269,360,266,365,264,372,266,375,270,361,271,355,275,350,280,345,282,343,283,340,282,339,280,339,277,340,275);
            bridge(c,312,277,1f);
        }
        else{flagstone(c,298,277,4.8f,2.5f);flagstone(c,312,280,4,2.1f);flagstone(c,326,277,4.5f,2.4f);}
        if(stage>=6){s(c,205,327,.94f);readingNook(c);c.restore();}
        if(stage>=7){s(c,85,331,.89f);market(c);c.restore();}
        // Front framing comes in only from the edges to keep quiet touch space in the center.
        roundTree(c,-10,307,1.12f,4);pine(c,13,277,.72f,2);pine(c,365,307,1.1f,3);
        pine(c,343,329,.76f,2);roundTree(c,-6,393,1.27f,3);pine(c,23,411,.91f,3);
        pine(c,364,445,1.27f,3);roundTree(c,342,465,.95f,2);
        hillFront(c);
    }
    private void brook(Canvas c){
        int shore=tint(0xff8da575,0xff80998a),sand=tint(0xffd6cea1,0xffbec5a3),deep=tint(0xff86b9ad,0xff86aaa3),green=tint(0xff9cc6b7,0xff98b9b0);
        curve(c,shore,0,0,true,273,89,246,106,226,117,248,135,261,149,320,156,314,181,303,211,276,211,273,236,265,260,299,270,280,289,265,306,223,317,229,344,232,365,188,380,196,408,204,449,298,454,293,524,328,551,391,541,418,517,373,461,250,427,252,402,254,382,290,383,281,357,272,339,295,332,313,321,348,302,355,280,326,253,307,231,337,220,351,192,365,154,304,140,274,127,251,116,280,98,287,88,282,85,277,87,273,89);
        curve(c,sand,0,0,true,277,90,251,110,232,117,251,133,268,147,327,156,319,182,309,211,280,218,278,235,273,257,305,271,286,293,264,316,226,318,234,343,239,367,193,386,202,408,214,447,293,454,299,527,341,542,380,545,412,520,355,447,243,426,248,400,247,379,288,381,276,356,266,334,300,329,315,315,346,294,344,275,321,251,299,227,338,215,346,188,359,154,294,140,270,127,251,115,274,100,282,90,280,90,278,88,277,90);
        curve(c,green,0,0,true,277,92,252,112,236,118,254,132,276,148,333,153,322,183,314,210,286,216,282,236,277,257,312,271,289,296,271,314,234,321,238,343,245,367,199,387,206,408,221,447,303,458,304,530,340,553,380,540,410,521,341,444,238,426,243,399,242,380,282,377,272,355,263,333,298,326,312,313,341,294,339,275,317,251,299,229,333,215,343,187,353,155,292,141,266,126,249,116,273,100,280,92,279,91,278,91,277,92);
        curve(c,deep,0,0,true,247,329,265,307,299,305,309,280,315,263,299,254,299,242,302,256,331,269,319,293,305,317,257,323,247,342,244,341,245,334,247,329);
        for(int i=0;i<6;i++){float x=232+8*i,y=413+5*i;curve(c,0,0x80e2eacf,1,false,x,y,x+2,y+1,x+5,y+2,x+9,y+2);}
    }
    private void grass(Canvas c,float x,float y,float s,float bend){
        int col=tint(0xff8da77a,0xff889e83);
        line(c,col,.7f,x-2.5f*s,y-1.5f*s,x,y,x+(.8f+bend)*s,y-3.4f*s);
        line(c,col,.65f,x+1.3f*s,y,x+(3.5f+bend)*s,y-1.7f*s);
    }
    private void flagstone(Canvas c,float x,float y,float rx,float ry){
        poly(c,0xffc3bea0,0xff9a9c80,.64f,x-rx,y,x-rx*.5f,y-ry,x+rx*.6f,y-ry*.8f,x+rx,y+ry*.24f,x+rx*.35f,y+ry,x-rx*.63f,y+ry*.75f);
    }
    private void stones(Canvas c,float x,float y,float sz){
        s(c,x,y,sz);poly(c,STONE,SLATE,1,-6,0,-4,-4,1,-6,5,-3,6,0,2,2,-4,2);
        line(c,0xffd1d0aa,.85f,-3,-3,0,-4,3,-3.4f);flagstone(c,8,2,2.7f,1.4f);grass(c,-8,1,.88f,0);c.restore();
    }
    private void reeds(Canvas c,float x,float y,float k){
        s(c,x,y,k);int green=tint(0xff718b67,0xff6f8571);
        curve(c,0,green,1.15f,false,0,0,-2,-3,-3,-8,-3,-14);line(c,green,.9f,1,0,4,-6,7,-9);
        curve(c,0,green,1,false,-2,0,-4,-4,-6,-8,-10,-9);line(c,green,1,2,0,3,-8,2,-16);
        line(c,0xff986e51,2.1f,-3.2f,-12,-3.7f,-17);line(c,0xff986e51,1.8f,2,-15,1.4f,-19);
        c.restore();
    }
    private void pine(Canvas c,float x,float y,float scale,int layer){
        s(c,x,y,scale);
        int leaf=layer==0?tint(0xff8eaf93,0xff8ca79b):layer==1?tint(0xff88a87b,0xff829c85):layer==2?tint(0xff789c74,0xff75917e):tint(0xff658a68,0xff698b7b);
        int forest=layer==0?leaf:layer==1?0xff78956b:layer==2?0xff6c8c67:0xff5c7e62;
        if(layer!=0){shadow(c,2,-1,14,3.4f);poly(c,BARK,TWIG,.85f,-1.7f,-1,-1.3f,-24,2.3f,-25,2.1f,-.6f);}
        curve(c,leaf,forest,layer==0?0:.85f,true,-.4f,-64,-3,-54,-7,-48,-10,-44,-8,-44,-6,-44,-5,-46,-8,-36,-12,-32,-15,-29,-11,-29,-9,-30,-7,-31,-11,-21,-17,-17,-21,-14,-16,-12,-12,-14,-10,-15,-12,-11,-15,-8,-17,-6,-7,-7,-5,-9,-3,-10,-3,-6,-6,-5,-7,-4,-2,-3,1,-6,3,-6,8,-4,13,-5,17,-6,13,-9,11,-11,10,-14,15,-12,18,-12,20,-13,13,-18,10,-23,8,-28,12,-26,14,-26,15,-26,9,-33,7,-37,5,-43,7,-41,9,-42,10,-42,6,-48,3,-54,-.4f,-64);
        if(layer!=0){curve(c,0,forest,.8f,false,-11,-18,-7,-18,-4,-23,-4,-25);curve(c,0,forest,.8f,false,3,-32,4,-29,6,-27,9,-26);
            line(c,tint(0xff9bb182,0xff95a68c),.7f,-4,-37,-2,-39,-1,-42);}
        c.restore();
    }
    private void roundTree(Canvas c,float x,float y,float scale,int seed){
        s(c,x,y,scale);shadow(c,3,0,20,4);int g=tint(0xff86a979,0xff819984),e=tint(0xff738e68,0xff748b76);
        curve(c,BARK,0xff7b7055,1.1f,true,-3,0,-1,-13,-3,-24,-4,-36,-.6f,-37,1,-36,2,-36,2,-25,2,-12,4,.5f,1,1,-1,2,-3,0);
        line(c,0xff81735a,2.2f,-1,-18,-6,-23,-10,-26);
        curve(c,g,e,.9f,true,-17,-23,-25,-23,-27,-28,-23,-32,-32,-35,-28,-44,-24,-45,-26,-52,-21,-57,-17,-58,-17,-66,-7,-68,-3,-65,2,-72,11,-68,12,-63,19,-65,25,-59,24,-53,31,-49,30,-42,26,-39,30,-31,23,-26,19,-26,17,-19,11,-18,6,-21,-1,-16,-6,-20,-7,-22,-10,-22,-14,-20,-17,-23);
        curve(c,0,e,1,false,-22,-34,-19,-36,-17,-31,-13,-33);curve(c,0,e,.9f,false,6,-26,10,-24,13,-28,13,-30);
        for(int i=0;i<5;i++){float xx=-17+random(seed*13+i)*33,yy=-52+random(seed*5+i)*15;
            curve(c,0,0xffa2ba8d,1,false,xx,yy,xx+1,yy-2,xx+3,yy-3,xx+4,yy-2);}
        c.restore();
    }
    private void hillFront(Canvas c){
        curve(c,tint(0xff96ac7e,0xff8ea587),0,0,true,-36,465,12,464,26,432,53,448,68,452,67,463,84,458,94,454,109,469,117,476,144,485,144,505,180,516,240,508,287,494,329,480,359,467,379,444,406,447,429,493,450,541,440,579,303,615,20,619,-49,590,-61,546,-37,483,-36,465);
        int[][] forest={{-8,479,115},{22,498,97},{48,489,75},{85,511,68},{289,511,63},{318,490,82},{349,488,100},{376,478,114}};
        for(int i=0;i<forest.length;i++){int[] a=forest[i];if(i==1||i==6)roundTree(c,a[0],a[1],a[2]/74f,7+i);else pine(c,a[0],a[1],a[2]/70f,3);}
        for(int i=0;i<58;i++){float x=360*random(i+741),y=477+37*random(i+888);grass(c,x,y,.60f+random(i)*.4f,0);}
    }
    // The little kiln-roof tea house is built like a pop-up picture-book prop:
    // separate eaves, plaster, crooked boards, glazed cup sign and twelve individual scallops.
    private void lodge(Canvas c){
        shadow(c,0,0,46,10);
        poly(c,0xffc4b29a,INK,1.25f,-43,-9,14,-1,44,-12,1,-23);
        poly(c,0xffe1c8a1,INK,1.35f,-36,-44,16,-38,15,-5,-35,-12);
        poly(c,0xfff0d9ae,INK,1.35f,16,-38,33,-57,41,-44,40,-15,15,-5);
        // masonry beneath the plaster
        poly(c,0xffa99f85,INK,.9f,-36,-17,15,-10,40,-20,40,-14,15,-4,-36,-11);
        for(int i=0;i<5;i++)line(c,0xff858c76,.6f,-31+i*9,-15+i*1.20f,-30+i*9,-11+i*1.18f);
        line(c,0xff9b8266,1.4f,-33,-40,-33,-18);line(c,0xff9b8266,1.4f,12,-35,12,-12);
        // Chimney appears behind the high roof. Offset cap and masonry joint keep it grounded.
        poly(c,0xffc3aa8d,INK,1.15f,-26,-57,-26,-73,-19,-75,-13,-73,-13,-55);
        poly(c,SHADE,INK,1,-28,-74,-20,-77,-11,-74,-12,-71,-20,-71,-28,-71);
        line(c,0xff8c7964,.75f,-25,-65,-19,-65,-17,-67);
        // Long bowed roof (a tile roof, not a triangle tacked onto a rectangle).
        curve(c,0xffa66855,INK,1.4f,true,-43,-43,-38,-52,-35,-67,-28,-73,-12,-73,11,-68,25,-67,22,-50,17,-38,15,-33,-6,-33,-29,-39,-43,-43);
        curve(c,0xffca886a,INK,1.3f,true,-45,-45,-36,-53,-34,-66,-27,-74,-14,-74,11,-69,29,-68,23,-57,21,-43,15,-36,-3,-34,-26,-42,-45,-45);
        // Odd, broken rows of scalloped terracotta shingles.
        for(int j=0;j<3;j++){
            float yy=-66+j*8f,xx=-28-j*3;
            for(int i=0;i<6;i++){float xx1=xx+i*8.0f,yy1=yy+i*.96f;
                curve(c,0,0xffac725f,.8f,false,xx1,yy1,xx1+1,yy1+2.6f,xx1+5.5f,yy1+3,xx1+7.3f,yy1+.9f);
            }
        }
        curve(c,0xffe6b18c,INK,1.25f,true,-28,-74,-12,-77,12,-71,28,-70,31,-69,31,-67,29,-65,8,-69,-11,-71,-29,-71,-29,-72,-30,-73,-28,-74);
        poly(c,0xffd69a78,INK,1.3f,14,-37,28,-70,45,-45,40,-45,29,-62,19,-36);
        line(c,0xffe8b393,1.05f,-40,-44,-18,-39,13,-36);
        // Multipane window, shutters, a small bowl of herbs and a slab on the threshold.
        poly(c,0xffb09676,INK,1.1f,-28,-34,-6,-31,-6,-17,-28,-20);
        poly(c,tint(0xffb8cebb,0xffedd6a0),INK,.84f,-25,-31,-9,-29,-9,-20,-25,-22);
        line(c,0xff8b775d,.9f,-17,-30,-17,-21);line(c,0xff8b775d,.75f,-25,-26,-9,-24);
        poly(c,0xffb39370,INK,.76f,-30,-19,-6,-16,-7,-14,-30,-17);
        line(c,0xffac8c6d,1,-3,-27,5,-26);line(c,0xffac8c6d,.8f,-4,-23,1,-22);
        curve(c,0xff82937a,INK,1.1f,true,23,-10,23,-16,22,-23,24,-28,26,-33,32,-34,34,-31,36,-24,35,-20,35,-15,32,-12,27,-11,23,-10);
        line(c,0xffa0aa85,.8f,26,-13,26,-27);oval(c,0xffdfc780,32,-22,1.15f,1.15f);
        poly(c,0xffc8bda1,0xff897d67,.8f,21,-9,37,-16,41,-14,24,-6);
        line(c,INK,1.2f,40,-39,48,-37,48,-32);line(c,BARK,.8f,44,-35,43,-31);
        ring(c,0xffe9c98d,INK,.9f,45,-25,7.6f,6.7f);
        curve(c,0xff81946d,0,0,true,41,-23,42,-28,46,-29,49,-28,48,-25,46,-22,41,-23);
        // Vine/crocks by the lodge: homely scale cues.
        pot(c,-34,-8,.75f,0xffa97c63);leaves(c,-34,-13,.55f);
        pot(c,-25,-7,.48f,0xffb78e6b);
    }
    private void pot(Canvas c,float x,float y,float k,int col){
        s(c,x,y,k);curve(c,col,INK,1.15f,true,-4,-9,-5,-6,-8,-4,-7,-1,-5,3,5,3,7,-1,8,-5,5,-7,4,-9,2,-10,-3,-10,-4,-9);
        ring(c,0xff807363,INK,.8f,0,-9,4.7f,1.55f);line(c,0xffd9b48a,.85f,-5,-2,-4,0,-3,0);c.restore();
    }
    private void leaves(Canvas c,float x,float y,float k){
        s(c,x,y,k);
        for(int i=0;i<5;i++){c.save();c.rotate(-66+i*29);curve(c,i%2==0?0xff78986b:0xff97aa78,0xff69865d,.57f,true,0,1,-4,-3,-4,-8,-2,-12,1,-12,4,-5,0,1);c.restore();}
        c.restore();
    }
    private void teaSpot(Canvas c,float x,float y,float k){
        s(c,x,y,k);shadow(c,0,2,22,6);
        // Woven outdoor cloth and a low tripod tea table.
        poly(c,0xffdbbd91,0xff998668,.85f,-21,-1,-1,-9,24,-4,3,6);
        for(int i=0;i<4;i++)line(c,0xffbc9e78,.65f,-18+i*4,-1-i*1.63f,4+i*4,4-i*1.7f);
        for(int i=0;i<6;i++)line(c,0xffb89c77,.73f,-17+i*4,1+i*.79f,-18+i*4,2.5f+i*.79f);
        line(c,BARK,2.55f,-11,-9,-11,0);line(c,BARK,2.55f,10,-9,10,0);
        ring(c,0xffc09c73,INK,1.1f,0,-10,15,4.7f);
        curve(c,0xff86a397,INK,1.0f,true,-8,-15,-12,-14,-13,-12,-10,-10,-7,-8,-3,-10,-3,-12,-3,-14,-6,-16,-8,-15);
        line(c,INK,1.5f,-10,-14,-13,-16);curve(c,0,INK,.85f,false,-4,-15,-1,-18,1,-14,-2,-13);
        ring(c,0xff91ab9d,INK,.7f,-7,-15.1f,3.1f,1);oval(c,INK,-7,-16.5f,.62f,.7f);
        ring(c,CREAM,INK,.65f,5,-11,2.15f,1.45f);oval(c,0xff98745c,5,-11.5f,1.4f,.6f);
        c.restore();
    }
    private void flower(Canvas c,float x,float y,float k,int petals){
        s(c,x,y,k);curve(c,0,0xff759362,.85f,false,0,0,-.3f,-1,1,-3,1,-5);
        oval(c,0xff87a476,-.9f,-1,1.2f,.57f);
        for(int i=0;i<4;i++){double a=i*1.5708+.39;oval(c,petals,1+(float)Math.cos(a)*1.15f,-5+(float)Math.sin(a)*1.1f,1.2f,.95f);}
        oval(c,0xffccaa59,1,-5,.7f,.75f);c.restore();
    }
    private void meadow(Canvas c,float x,float y,float k){
        s(c,x,y,k);
        curve(c,tint(0xffa4bd80,0xff9fb28a),0,0,true,-23,0,-26,-5,-19,-9,-13,-8,-8,-18,2,-13,8,-13,17,-17,24,-8,26,-5,28,2,20,8,13,8,3,13,-5,8,-12,9,-17,8,-23,5,-23,0);
        for(int i=0;i<31;i++){float xx=(random(8+i)-.5f)*39,yy=(random(61+i)-.5f)*12;
            flower(c,xx,yy,.62f+random(97+i)*.65f,i%4==0?0xffdca899:i%3==0?0xffdfc692:0xfff0e5bb);}
        c.restore();
    }
    private void mailHut(Canvas c){
        shadow(c,0,1,31,7);
        poly(c,0xffcdb48f,INK,1.2f,-24,-23,7,-19,7,0,-24,-5);
        poly(c,0xffeed3a4,INK,1.25f,7,-20,20,-39,28,-21,27,-8,7,0);
        curve(c,0xff8c9e8d,INK,1.3f,true,-29,-24,-22,-28,-21,-40,-16,-46,-4,-48,9,-43,20,-42,16,-34,15,-26,9,-18,-3,-17,-19,-22,-29,-24);
        poly(c,0xffb2b59b,INK,1.1f,8,-17,19,-44,32,-23,28,-22,20,-36,11,-17);
        for(int i=0;i<4;i++)line(c,0xff6d857e,.75f,-17+i*7,-42+i*.8f,-20+i*7,-34+i*.8f,-22+i*7,-28+i*.9f);
        poly(c,0xff9b8464,INK,.85f,13,-4,14,-17,20,-20,20,-7);
        poly(c,0xffe2ba77,INK,.85f,-18,-19,-4,-17,-4,-10,-18,-12);
        line(c,0xff8f735b,.8f,-17,-18,-12,-14,-6,-15);
        // Compact postbox has a slim foot, curved metal roof and collection slot.
        line(c,BARK,2.4f,33,-7,33,3);curve(c,0xffa76e5e,INK,1,true,27,-9,27,-18,31,-20,37,-19,40,-19,41,-16,41,-10,37,-8,32,-8,27,-9);
        line(c,0xffe1ba94,1.0f,30,-14,36,-15);
    }
    private void glassHouse(Canvas c){
        shadow(c,0,0,30,7);
        poly(c,0xffbdd2ba,0xff6d8274,1.3f,-24,-24,2,-19,22,-28,22,-5,2,3,-24,-4);
        poly(c,0xffa0bbaa,0xff728578,1.2f,-25,-24,-13,-42,12,-37,0,-18);
        poly(c,0xffd3dfc4,0xff728578,1.2f,0,-18,12,-37,24,-27,24,-6,0,3);
        for(int i=0;i<4;i++){float x=-24+i*7.5f;line(c,0xff799489,.95f,x,-22+i*1.5f,x,-5+i*1.55f);line(c,0xff799489,.95f,x,-24+i*1.5f,x+10,-40+i*1.55f);}
        for(int i=0;i<3;i++){float x=3+i*8;line(c,0xff7d9584,1,x,-21-i*3,x,-.2f-i*3);}
        poly(c,0xffadc2a7,0xff778978,.95f,6,0,6,-14,16,-18,16,-4);
        line(c,0xfff3e9cc,1.1f,-14,-26,-11,-30);line(c,0xfff3e9cc,.8f,-12,-26,-9,-30);
        poly(c,0xffaa9a78,INK,.8f,-25,-7,0,0,25,-9,25,-5,0,4,-25,-3);
        pot(c,-20,1,.48f,0xffbf9671);leaves(c,-20,-3,.4f);
    }
    private void bridge(Canvas c,float x,float y,float k){
        s(c,x,y,k);c.scale(1.43f,1f);shadow(c,2,4,24,4);
        // Slight rise at center, near and far rails with individual joints.
        line(c,0xff8e8266,2,-21,-8,-11,-11,3,-12,16,-11,24,-9);
        for(int i=0;i<8;i++){float x0=-23+i*5.7f,dy=(float)Math.abs(i-3.4f)*.84f;
            poly(c,i%3==0?0xffdbc097:0xffcaaa7f,INK,.72f,x0,-5+dy,x0+5.4f,-5+dy,x0+6.7f,3.2f+dy,x0+1,3.4f+dy);}
        for(int i=0;i<4;i++){float xx=-22+i*15,dy=Math.abs(i-1.5f)*1.45f;
            line(c,BARK,2.5f,xx,-4+dy,xx,-13+dy);line(c,BARK,2.6f,xx+2,6+dy,xx+2,-3+dy);}
        curve(c,0,INK,1.15f,false,-20,-1,-7,-3,7,-4,25,-1);
        c.restore();
    }
    private void readingNook(Canvas c){
        shadow(c,0,0,22,5);
        // Reading pavilion: open-front bookcase and one low cushion.
        poly(c,0xffa98d71,INK,1,-18,-30,8,-27,8,-4,-18,-7);
        poly(c,0xffccb48b,INK,1,8,-26,16,-31,16,-9,8,-4);
        poly(c,0xffa0a9ba,INK,1.2f,-22,-30,-12,-38,18,-34,9,-26);
        poly(c,0xffb2bbbe,INK,.95f,9,-26,18,-34,21,-29,14,-25);
        for(int row=0;row<2;row++)for(int i=0;i<6;i++){
            int[] cs={0xffced2ae,0xffa2b2aa,0xffd3a789,0xffd3bc86};
            float xx=-15+i*3.45f,yy=-24+row*9+i*.43f+random(i+row)*1.5f;
            poly(c,cs[(row+i)%4],0xff7f7468,.55f,xx,yy,xx+2.3f,yy+.3f,xx+2.1f,yy+6,xx,yy+5.7f);}
        line(c,INK,.9f,-17,-18,7,-15);line(c,INK,.9f,-17,-9,6,-6);
        ring(c,0xffbc9a95,INK,.8f,4,2,9,3.8f);
        poly(c,0xffefdfb0,0xff95836e,.7f,-3,0,1,-1,5,0,9,-2,11,-1,5,2,0,1);
    }
    private void market(Canvas c){
        shadow(c,0,1,25,6);
        line(c,BARK,1.7f,-18,-2,-18,-24);line(c,BARK,2,18,0,18,-26);
        poly(c,0xffcfb691,INK,1.1f,-22,-14,0,-20,24,-16,3,-8);
        poly(c,0xffa98c70,INK,1,-22,-14,3,-8,3,1,-21,-5);
        poly(c,0xffc8a77c,INK,1,3,-8,24,-16,23,-8,3,1);
        // A rhythm of three cloth stripes, not a generic icon glyph.
        for(int i=0;i<5;i++){float xx=-25+i*9;
            poly(c,i%2==0?0xffa87976:0xffdfc89f,INK,.85f,xx+6,-37+i*.45f,xx+15,-37+(i+1)*.45f,xx+8,-24+(i+1)*.6f,xx,-24+i*.6f);
            curve(c,i%2==0?0xffb4847d:0xffecd4a8,INK,.8f,true,xx,-24+i*.6f,xx,-22+i*.6f,xx,-19+i*.6f,xx+4,-19+i*.6f,xx+8,-19+i*.6f,xx+8,-21+i*.6f,xx+8,-23+i*.6f,xx+6,-24+i*.6f,xx+2,-24+i*.6f,xx,-24+i*.6f);}
        for(int i=0;i<4;i++){ring(c,i%2==0?GOLD:0xffb7896e,0xff92755b,.6f,-12+i*4,-14+i*.45f,2.7f,1.9f);}
    }
    private void flowerbox(Canvas c,float x,float y){
        s(c,x,y,1);shadow(c,0,0,15,4);poly(c,0xffb69471,INK,.9f,-13,-5,4,-1,14,-5,14,-1,4,4,-13,-.3f);
        poly(c,0xff7c8c60,INK,.8f,-13,-5,-4,-9,14,-5,4,-1);
        for(int i=0;i<14;i++){float xx=-10+random(51+i)*21,yy=-5+random(93+i)*2;flower(c,xx,yy,.65f+random(i)*.45f,i%2==0?0xffe4a095:0xffe7d294);}c.restore();
    }
    private void lantern(Canvas c,float x,float y,float k){
        s(c,x,y,k);shadow(c,1,1,5,1.8f);poly(c,BARK,INK,1,-1.6f,0,-2,-28,0,-30,1.5f,0);
        line(c,INK,1.9f,-1,-27,8,-28,9,-25);line(c,INK,.8f,8,-27,8,-23);
        poly(c,0xffaaa993,INK,.9f,4,-21,8,-24,12,-21);
        poly(c,0xfff2cf86,INK,.95f,4,-21,12,-21,11,-14,8,-12,5,-14);
        line(c,0xffe6b26d,.8f,7,-19,7,-15);c.restore();
    }
    private void bench(Canvas c,float x,float y,float k){
        s(c,x,y,k);shadow(c,0,0,17,4);line(c,INK,2,-12,-9,-12,-1);line(c,INK,2,10,-5,10,3);
        poly(c,0xffc9a37c,INK,.88f,-14,-13,12,-9,12,-5,-14,-9);
        poly(c,0xffd0ad85,INK,.9f,-15,-6,9,-2,15,-5,-10,-9);
        line(c,0xff9e7d65,.75f,-13,-5,10,-2);c.restore();
    }
    private float zoom(int w,int h){return Math.min(w/(float)W,h/385f);}
    private float left(int w,float zoom){return (w-W*zoom)/2f;}
    private float top(int h,float zoom){return h*.50f-242f*zoom;}
    private static final String[] PLACES={"꼬리붓","시냇가 찻집","들꽃밭","우편 오두막","나무다리","유리 온실","연못 독서터","마을 장터"};
    // Native accessibility custom actions mirror the small physical scene locations; no tiny controls are required.
    private static final int ACTION_BASE=0x014d7200;
    private static final float[] PLACE_X={0,145,77,233,312,83,205,85}, PLACE_Y={0,174,244,128,275,144,314,319};
    private int selected=-1;
    private long labelUntil;
    private float tapX,tapY;
    private boolean touchActivation;
    private void inspect(int index){
        selected=index;labelUntil=SystemClock.uptimeMillis()+2500;
        if(index==0)greet();
        announceForAccessibility(PLACES[index]+(index==0?", 가만히 인사했어요.":""));
        invalidate();removeCallbacks(expireLabel);postDelayed(expireLabel,2500);
    }
    private final Runnable expireLabel=()->{selected=-1;invalidate();};
    @Override public android.view.accessibility.AccessibilityNodeInfo createAccessibilityNodeInfo(){
        android.view.accessibility.AccessibilityNodeInfo info=super.createAccessibilityNodeInfo();
        for(int i=1;i<=stage;i++)info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(ACTION_BASE+i,PLACES[i]+" 살펴보기"));
        return info;
    }
    @Override public boolean performAccessibilityAction(int action,android.os.Bundle args){
        int i=action-ACTION_BASE;
        if(i>=1&&i<=stage){inspect(i);return true;}
        return super.performAccessibilityAction(action,args);
    }
    @Override public boolean onTouchEvent(android.view.MotionEvent ev){
        if(ev.getActionMasked()==android.view.MotionEvent.ACTION_UP){
            float z=zoom(getWidth(),getHeight());
            if(z>0){tapX=(ev.getX()-left(getWidth(),z))/z;tapY=(ev.getY()-top(getHeight(),z))/z;touchActivation=true;}
        }
        if(ev.getActionMasked()==android.view.MotionEvent.ACTION_CANCEL)touchActivation=false;
        return super.onTouchEvent(ev);
    }
    @Override public boolean performClick(){
        int chosen=0;
        if(touchActivation){touchActivation=false;float nearest=Float.MAX_VALUE,t=reducing()?0:seconds;
            BrushTailActor.sample(hero,0,heroTime(t),reducing());
            for(int i=0;i<=stage;i++){float x=i==0?hero.x:PLACE_X[i],y=i==0?hero.y-14:PLACE_Y[i];
                float ax=i==1?46:i==0?32:25,ay=i==1?35:i==0?27:23;
                float dx=(tapX-x)/ax,dy=(tapY-y)/ay,dist=dx*dx+dy*dy;
                if(dist<=1&&dist<nearest){nearest=dist;chosen=i;}}
            // Grass outside a location isn't an invisible button that opens a health form.
            if(nearest==Float.MAX_VALUE)return false;
        }
        // Exactly one click event; the default accessibility action greets the cat.
        super.performClick();inspect(chosen);return true;
    }
    /** Frame time is seconds on a local, pauseable clock. It never derives light or weather from records. */
    public void renderFrame(Canvas c,float elapsed,boolean reducedMotion){
        int w=getWidth()>0?getWidth():c.getWidth(),h=getHeight()>0?getHeight():c.getHeight();
        if(w<=0||h<=0)return;
        if(ground==null){ground=new Picture();Canvas gc=ground.beginRecording(660,710);gc.translate(150,105);layer(gc);ground.endRecording();}
        float z=zoom(w,h),ox=left(w,z),oy=top(h,z);
        float t=reducedMotion?0:Math.max(0,elapsed);
        c.save();c.clipRect(0,0,w,h);c.drawColor(tint(0xffa1b98c,0xff91a98d));
        c.translate(ox,oy);c.scale(z,z);
        // Extend both edges of the clearing on wide displays instead of stretching or clipping residents.
        float l=-ox/z,r=(w-ox)/z,b=(h-oy)/z,u=-oy/z;
        fill(tint(0xffe0ead5,0xffbabfc9));c.drawRect(l,u,r,65,p);
        for(int i=0;l< -130-i*40||r>490+i*40;i++){
            pine(c,-135-i*40,120+6*wave(i),1f,2);pine(c,498+i*40,120-5*wave(i),1f,2);
            pine(c,-146-i*40,326,.9f,2);pine(c,503+i*40,338,1.1f,2);}
        c.save();c.translate(-150,-105);c.drawPicture(ground);c.restore();
        atmosphere(c,t);
        BrushTailActor.sample(hero,0,heroTime(t),reducedMotion);
        float px=hero.x,py=hero.y;
        boolean greet=!reducedMotion&&helloAt>=0&&t>=helloAt&&t-helloAt<HELLO_SECONDS;
        if(greet)hero.cel=BrushTailActor.STAND;
        // Fixed-camera painter order uses ground contact Y, not top of head/tail.
        // Props with no intersecting resident path stay in the cached scenery.
        if((decos&2)!=0)lantern(c,240,238,1);
        if((decos&4)!=0)bench(c,211,246,.8f);
        if((decos&1)!=0 && py>263)flowerbox(c,123,263);
        resident(c,hero);
        if((decos&1)!=0 && py<=263)flowerbox(c,123,263);
        if(stage>=6){BrushTailActor.sample(other,1,t,reducedMotion);resident(c,other);}
        if(stage>=7){BrushTailActor.sample(other,2,t,reducedMotion);resident(c,other);}
        if(greet){float direction=hero.facesLeft?-1:1;float pulse=wave((elapsed-helloAt)*2.85f);
            line(c,0xffa68458,1.12f,px+direction*21,py-31,px+direction*(23+pulse),py-33-pulse);
            line(c,0xffa68458,.95f,px+direction*23,py-28,px+direction*(26+pulse),py-29);}
        // The extra land beyond the foreground at very tall heights belongs to the same grove.
        if(b>500){for(int i=0;i<9;i++){float yy=511+(i%2)*13;pine(c,-18+i*54,yy,.70f+.3f*random(i+20),2);}
            for(int j=0;505+j*38<b;j++)for(int i=0;i<8;i++)grass(c,i*51+13*wave(i+j),526+j*38,.8f,0);}
        if(selected>=0&&SystemClock.uptimeMillis()<labelUntil){
            float x=selected==0?px:PLACE_X[selected],y=selected==0?py-48:PLACE_Y[selected]-32;
            String txt=PLACES[selected];
            p.setTypeface(android.graphics.Typeface.create("sans-serif-medium",0));p.setTextSize(9.5f);
            float width=p.measureText(txt)+17;
            fill(0xfff9e8bd);c.drawRoundRect(x-width/2,y-12,x+width/2,y+4,6,6,p);stroke(INK,.95f);c.drawRoundRect(x-width/2,y-12,x+width/2,y+4,6,6,p);
            fill(INK);p.setTextAlign(Paint.Align.CENTER);c.drawText(txt,x,y-.2f,p);p.setTextAlign(Paint.Align.LEFT);
        }
        c.restore();
    }
    private void resident(Canvas c,BrushTailActor.Pose a){
        // One understated contact shadow on the ground, not baked into each cel's bounds.
        float rx=a.width*(a.cel==BrushTailActor.SLEEP?.26f:.23f);
        oval(c,tint(0x38708050,0x38667359),a.x,a.y+.6f,rx,Math.max(1.2f,a.width*.043f));
        cats.draw(c,a.x,a.y,a.width,a.cel,a.facesLeft);
    }
    private static final float[] WATER_X={315,290,307,255,223}, WATER_Y={185,236,285,325,399}, TUFT_X={53,103,253,302,109}, TUFT_Y={205,347,191,317,282};
    private void atmosphere(Canvas c,float t){
        // Soft clouds drift slowly behind the ridge. A few pencil strokes ripple on the water.
        float a=unit(t/130f)*21;
        cloud(c,71+a,31,.70f);cloud(c,252+a*.55f,24,.49f);
        for(int i=0;i<5;i++){
            float[] xx=WATER_X, yy=WATER_Y;
            float d=wave(t*.63f+i);
            curve(c,0,tint(0xffc3d9c4,0xffbdd0bd),.85f,false,xx[i]+d*1.5f,yy[i],xx[i]+4+d,yy[i]+1,xx[i]+6+d,yy[i]+.8f,xx[i]+10+d,yy[i]-.5f);
        }
        // Warm curling vapor ties the tiny cup and lodge to the live world; never a blinking particle.
        for(int i=0;i<2;i++){float u=unit(t*.17f+.48f*i),strength=wave((u*.8f+.12f)*3.14159f);
            int al=(int)(strength*115);int smoke=Color.argb(al,251,245,220);
            float x=125+u*4,yy=128-u*15;
            curve(c,0,smoke,1.4f,false,x,yy,x-3,yy-3,x+3.5f,yy-4,x+.7f,yy-7);
        }
        for(int i=0;i<5;i++){float[] xx=TUFT_X,yy=TUFT_Y;
            grass(c,xx[i],yy[i],1.25f,wave(t*.74f+i)*.95f);}
        if(dusk){for(int i=0;i<3;i++){
            float fx=(i==0?69:i==1?223:308)+5*wave(t*.36f+i),
                fy=(i==0?214:i==1?292:235)+2.8f*wave(t*.48f+i);
            oval(c,0x52efe4ad,fx,fy,2,1.7f);oval(c,0xffefe3b1,fx,fy,.76f,.66f);
        }}else{
            // One floating samara, a real seed shape rather than sparkles everywhere.
            float k=unit(t*.055f);float fx=40+24*k+2*wave(k*16),fy=150+32*k;
            c.save();c.rotate(19*wave(t*.8f),fx,fy);
            curve(c,0xffa6b07d,0,0,true,fx,fy,fx+1,fy-3,fx+4,fy-3,fx+6,fy-3,fx+5,fy-1,fx+2,fy+1,fx,fy);c.restore();
        }
    }
    private void cloud(Canvas c,float x,float y,float scale){
        s(c,x,y,scale);
        curve(c,tint(0xffeff0da,0xffd2cecd),0,0,true,-17,1,-16,-1,-12,-2,-9,-1,-6,-9,1,-8,4,-4,9,-7,13,-5,16,-2,18,-2,21,-1,22,.8f,13,2,-10,3,-17,1);c.restore();
    }
}
