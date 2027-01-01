package com.harurhythm.app;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** A short, interruptible encounter. The saucer and toy are planted in world coordinates,
 * not glued to the cat or the screen. Only the existing graph may move the cat's feet.
 * No timers, random rewards, store or health data. */
final class VillageCompanion {
    enum Beat { NONE, NOTICE, APPROACH, ENGAGE, ROLL, AGAIN, FINISH, SAVOUR, STILL }
    Beat beat=Beat.NONE;
    String kind="",food="";
    private boolean left,favorite;
    private VillagePaths.Snap goal,next;
    private float age,px,py,fromX,fromY,toX,toY,width;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();

    boolean active(){return beat!=Beat.NONE;}
    void clear(){beat=Beat.NONE;kind="";goal=next=null;}
    static boolean known(String k,String f){
        return "pet".equals(k)||"play".equals(k)||"rest".equals(k)||
            ("feed".equals(k)&&("salmon".equals(f)||"chicken".equals(f)||"kibble".equals(f)));
    }
    private boolean feed(){return "feed".equals(kind);}
    private boolean play(){return "play".equals(kind);}
    private String pose(){return feed()?food:play()?"noseTap":"pet".equals(kind)?"nuzzle":"rest";}
    private void phase(Beat b){beat=b;age=0;}
    // A nearby point on one connected dry segment; no shortcut through the canal.
    private VillagePaths.Snap nearby(VillageWalk a,boolean preferLeft,float reach){
        int sign=preferLeft?-1:1;VillagePaths.Snap best=a.map.snap(a.x,a.y);
        float bestScore=-Float.MAX_VALUE;
        VillagePaths.Snap origin=a.map.snap(a.x,a.y);
        for(int dir:new int[]{sign,-sign})for(float slope:new float[]{0f,.42f,-.42f}){
            VillagePaths.Snap s=a.map.snap(a.x+dir*reach,a.y+slope*reach/a.map.aspect);
            float d=a.map.distance(a.x,a.y,s.point.x,s.point.y);
            if(d<.012f||d>reach*1.25f)continue;
            VillagePaths.Point[] r=a.map.route(origin,s);float len=0,x=a.x,y=a.y;
            for(VillagePaths.Point q:r){len+=a.map.distance(x,y,q.x,q.y);x=q.x;y=q.y;}
            if(r.length==0||len>d*1.35f)continue;
            float sc=d-.40f*s.distance+(dir==sign?.45f*reach:0);
            if(sc>bestScore){best=s;bestScore=sc;}
        }
        return best;
    }
    void start(VillageWalk a,String k,String f,boolean still,float scaleWidth,boolean liked){
        clear();kind=k;food=f==null?"":f;width=scaleWidth;left=a.left;favorite=liked;
        boolean prop=feed()||play();
        goal=prop&&!still?nearby(a,left,play()?.115f:.052f):a.map.snap(a.x,a.y);
        if(play()&&!still){
            // Plan the run-out before throwing: at the end of an alley the first contact
            // must not use the last available step, then flip through the cat to chase it.
            next=goal;
            goal=a.map.snap(a.x+.46f*(next.point.x-a.x),a.y+.46f*(next.point.y-a.y));
        }
        if(Math.abs(goal.point.x-a.x)>.003f)left=goal.point.x<a.x;
        place(goal,left);
        if(still){staticResult(a);return;}
        if(!prop){a.hold(pose(),left,"rest".equals(k)?8f:3.25f);phase(Beat.ENGAGE);return;}
        // Notice the object, with a slight ear shift, before starting the first step.
        a.hold("attend",left,1f);phase(Beat.NOTICE);
    }
    private void place(VillagePaths.Snap s,boolean facingLeft){
        px=s.point.x+(facingLeft?-1:1)*width*(play()?.365f:.371f);
        py=s.point.y;
    }
    void staticResult(VillageWalk a){
        left=a.left;goal=a.map.snap(a.x,a.y);place(goal,left);a.hold(pose(),left,9);
        phase(Beat.STILL);
    }
    String opening(){
        if(feed())return "salmon".equals(food)?"연어 향에 귀가 쫑긋.":"chicken".equals(food)?"닭고기 냄새를 맡았어.":"사각, 그릇 소리가 나.";
        return play()?"실공을 따라 시선이 움직여.":"pet".equals(kind)?"손에 살며시 기대네.":"옆에 자리를 잡았어.";
    }
    String result(){
        if(feed()&&favorite&&(beat==Beat.STILL||beat==Beat.SAVOUR))return "다 먹고도 곁에서 눈을 지그시 감네.";
        if(feed())return "salmon".equals(food)?"연어를 조금씩 핥아 먹네.":"chicken".equals(food)?"닭고기를 오물오물.":"바삭, 잠깐 쉬고 한 알 더.";
        return play()?"코끝으로 실공을 톡.":"pet".equals(kind)?"눈을 느리게 깜빡여.":"옆에서 동그랗게 쉬네.";
    }
    /** Cue one line on contact; a discovered favourite can earn an extra slow blink. */
    boolean step(VillageWalk a,float dt){
        if(!active()||beat==Beat.STILL)return false;
        age+=dt;
        switch(beat){
        case NOTICE:
            if(age<.35f)return false;
            a.go(goal,pose(),false);phase(Beat.APPROACH);return false;
        case APPROACH: case AGAIN:
            if(a.walking())return false;
            boolean first=beat==Beat.APPROACH;
            a.hold(pose(),left,6);phase(first?Beat.ENGAGE:Beat.FINISH);return first;
        case ENGAGE:
            if(play()&&age>=.82f){
                boolean direction=Math.abs(next.point.x-a.x)>.003f?next.point.x<a.x:left;
                // At a dead end don't send the ball back through the resident.
                if(direction!=left||a.map.distance(a.x,a.y,next.point.x,next.point.y)<.021f){
                    a.hold("attend",left,.85f);phase(Beat.FINISH);return false;
                }
                fromX=px;fromY=py;place(next,left);toX=px;toY=py;px=fromX;py=fromY;
                a.hold("attend",left,1);phase(Beat.ROLL);
            }else if(age>(feed()?3.15f:"rest".equals(kind)?6.1f:2.85f)){
                // Reverse the same key drawings for release; never dissolve to a double face.
                if(feed())a.hold("riseNose",left,.7f);
                else if("rest".equals(kind))a.hold("riseRest",left,1.18f);
                else a.hold("petRelease",left,.58f);
                phase(Beat.FINISH);
            }return false;
        case ROLL:
            float u=Math.min(1,age/.56f),e=1-(1-u)*(1-u)*(1-u);
            px=fromX+(toX-fromX)*e;py=fromY+(toY-fromY)*e;
            if(u>=1){a.go(next,"noseTap",false);phase(Beat.AGAIN);}return false;
        case FINISH:
            if(age>=(play()?1.35f:"rest".equals(kind)?1.2f:feed()?.75f:.60f)){
                if(feed()&&favorite){a.hold("nuzzle",left,1.55f);phase(Beat.SAVOUR);return true;}
                a.hold("idle",a.left,0);clear();
            }return false;
        case SAVOUR:
            if(age>=1.45f){a.hold("idle",a.left,0);clear();}return false;
        default:return false;
        }
    }
    void drawProp(Canvas c,VillageCamera cam,float worldWidth,boolean still){
        if(!active()||(!feed()&&!play()))return;
        float w=worldWidth*width;if(w<=0)return;
        int save=c.save();c.translate(cam.x(px),cam.y(py));c.scale(w/100f,w/100f);
        // The tiny glaze and thread use the canal's muted blue / ochre paint palette.
        if(play()){
            float hop=(!still&&beat==Beat.ROLL)?(float)Math.sin(Math.PI*Math.min(1,age/.56f))*2.5f:0;
            fill(0x66213542);c.drawOval(-4.6f,-.6f,4.6f,1,p);
            c.translate(0,-3.5f-hop);float spin=beat==Beat.ROLL?(left?-1:1)*Math.min(1,age/.56f)*155:0;c.rotate(spin);
            fill(0xff544953);c.drawCircle(0,0,4.05f,p);fill(0xffd4a377);c.drawCircle(-.08f,-.12f,3.5f,p);
            line(0xff936f68,.63f);c.drawArc(-3.5f,-2.8f,2.4f,2.9f,-63,151,false,p);
            c.drawArc(-4.1f,-2.5f,.7f,3.6f,-48,138,false,p);c.drawArc(-1.6f,-3.4f,4,2.7f,23,107,false,p);
        }else{
            fill(0x55334450);c.drawOval(-7,-.55f,7.3f,1.55f,p);
            fill(0xff425965);path.reset();path.moveTo(-7.4f,-2.9f);path.quadTo(-6.1f,2.8f,0,2.1f);path.quadTo(5.9f,2.45f,7.4f,-2.9f);path.close();c.drawPath(path,p);
            fill(0xffb9d0c9);c.drawOval(-7.4f,-4.95f,7.4f,-.85f,p);fill(0xff6f888a);c.drawOval(-5.93f,-4.17f,5.93f,-1.5f,p);
            float fraction=still?.65f:(beat==Beat.FINISH||beat==Beat.SAVOUR)?0:beat==Beat.ENGAGE?1-BrushTailActing.ease(.88f,2.90f,age):1;
            if(fraction>0){c.save();c.scale(.67f+.33f*fraction,.5f+.5f*fraction,0,-2.65f);
                if("salmon".equals(food)){
                    fill(0xffdb987c);path.reset();path.moveTo(-4.9f,-2.5f);path.lineTo(-1.4f,-5.6f);path.quadTo(1,-6.6f,4.6f,-3.2f);path.quadTo(3.8f,-1.5f,-4.9f,-2.5f);c.drawPath(path,p);
                    line(0xffffd5ab,.65f);c.drawLine(-2,-4.45f,-.5f,-2.85f,p);c.drawLine(.8f,-5.1f,2.4f,-3.1f,p);
                }else if("chicken".equals(food)){
                    fill(0xffe2c797);c.drawRoundRect(-4.3f,-5.4f,.2f,-2.1f,1.3f,1.3f,p);fill(0xffcfa879);c.drawRoundRect(-.35f,-4.6f,4.3f,-1.9f,1.3f,1.3f,p);
                }else{
                    fill(0xffcf9c61);c.drawCircle(-3.6f,-3.4f,1.35f,p);c.drawCircle(.2f,-4.6f,1.3f,p);fill(0xffab784c);c.drawCircle(2.7f,-3.0f,1.38f,p);c.drawCircle(-.9f,-2.65f,1.05f,p);
                }c.restore();
            }
        }
        c.restoreToCount(save);
    }
    private void fill(int color){p.setColor(color);p.setStyle(Paint.Style.FILL);}
    private void line(int color,float weight){p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(weight);p.setStrokeCap(Paint.Cap.ROUND);}
}
