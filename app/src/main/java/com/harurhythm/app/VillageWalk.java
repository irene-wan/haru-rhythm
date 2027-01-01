package com.harurhythm.app;

/** Game-only simulation, with no Context, clock, preferences, or record permissions.
 * Units are fractions of world width. Footfalls follow distance actually covered. */
final class VillageWalk {
    final VillagePaths map;
    float x,y,elapsed,stride,travel,velocity;
    String action="idle",intent="idle";
    boolean left;
    private VillagePaths.Point[] path=new VillagePaths.Point[0];
    private String nextBeat="";
    private int waypoint;private float remaining,arrivalHold,lookAhead,meetAt;
    boolean pendingBeat(){return !nextBeat.isEmpty();}
    boolean anticipating(){return walking()&&lookAhead>0;}
    /** A trip includes its planted turn and, on a short encounter, planted observation
     * at the end of the path. The renderer never plays a walking cycle for either hold. */
    boolean watchingDescent(){return walking()&&meetAt>0&&waypoint>=path.length&&elapsed<meetAt;}
    void timeArrivalTo(float seconds){
        if(!Float.isFinite(seconds)||seconds<=0||!"sniff".equals(intent))return;
        meetAt=seconds;
        if(!walking()){action="walk";elapsed=0;lookAhead=0;waypoint=path.length;}
    }
    VillageWalk(VillagePaths map,int start){
        this.map=map;VillagePaths.Point p=map.p[start];x=p.x;y=p.y;
    }
    boolean walking(){return "walk".equals(action);}
    void greet(boolean faceLeft){
        path=new VillagePaths.Point[0];waypoint=0;nextBeat="";intent="greet";action="greet";elapsed=0;meetAt=0;velocity=0;left=faceLeft;arrivalHold=2f;
    }
    void go(VillagePaths.Snap goal,String arrival,boolean still){go(goal,arrival,"",still);}
    void go(VillagePaths.Snap goal,String arrival,String next,boolean still){
        nextBeat=next;meetAt=0;
        boolean continuing=walking();intent=arrival;
        path=map.route(map.snap(x,y),goal);waypoint=0;remaining=0;
        float u=x,v=y;for(VillagePaths.Point pt:path){remaining+=map.distance(u,v,pt.x,pt.y);u=pt.x;v=pt.y;}
        if(!continuing)velocity=0;
        if(still||path.length==0){
            if(path.length!=0)landOnLastPaw();
            settle();if(still)finishBeat();return;
        }
        action="walk";elapsed=0;lookAhead=continuing?0:.115f;aim();
    }
    private void aim(){if(waypoint<path.length){float dx=path[waypoint].x-x;if(Math.abs(dx)>.002f)left=dx<0;}}
    private void settle(){action=intent;elapsed=0;meetAt=0;waypoint=path.length;remaining=velocity=0;
        arrivalHold=("rest".equals(intent)?9f:"sit".equals(intent)?7f:3.25f);}
    private void finishBeat(){if(!nextBeat.isEmpty()){
        action=nextBeat;nextBeat="";elapsed=0;arrivalHold=6f;
    }}
    private void landOnLastPaw(){
        for(int i=path.length-1;i>=waypoint;i--){
            float prev=i==waypoint?x:path[i-1].x,dx=path[i].x-prev;
            if(Math.abs(dx)>.002f){left=dx<0;break;}
        }
        x=path[path.length-1].x;y=path[path.length-1].y;
    }
    void finishWithoutMotion(){if(walking()){if(path.length!=0)landOnLastPaw();settle();}finishBeat();}
    void advance(float seconds,float scale){
        if(!Float.isFinite(seconds)||seconds<=0)return;
        // When Android misses a frame, integrate in fixed small steps; a background/resume gap is never simulated.
        for(float t=Math.min(seconds,1f);t>.000001f;){float dt=Math.min(1f/60f,t);t-=dt;step(dt,scale);}
    }
    private void step(float dt,float depth){
        elapsed+=dt;
        if(!walking()){
            if(!nextBeat.isEmpty()&&elapsed>=.22f){finishBeat();return;}
            if(!"idle".equals(action)&&elapsed>=arrivalHold){action="idle";elapsed=0;}
            return;
        }
        if(lookAhead>0){lookAhead-=dt;return;}
        if(waypoint>=path.length){if(elapsed>=meetAt)settle();return;}
        // Cubic start is not required for a paw to plant: acceleration here is bounded,
        // and sqrt(2*a*d) brakes in time for the last pawfall. No teleport on short routes.
        final float accel=.58f,speed=.173f*Math.max(.55f,depth);
        float target=Math.min(speed,(float)Math.sqrt(2*accel*Math.max(0,remaining)));
        velocity+=Math.max(-accel*dt,Math.min(accel*dt,target-velocity));
        float available=Math.min(remaining,Math.max(.004f,velocity)*dt);
        while(available>0&&waypoint<path.length){
            VillagePaths.Point p=path[waypoint];float d=map.distance(x,y,p.x,p.y);
            if(d<.000002f){x=p.x;y=p.y;waypoint++;aim();continue;}
            float move=Math.min(d,available);
            x+=(p.x-x)*move/d;y+=(p.y-y)*move/d;
            stride+=move/Math.max(.45f,depth);travel+=move;
            remaining=Math.max(0,remaining-move);available=Math.max(0,available-move);
            if(move>=d-.000001f){x=p.x;y=p.y;waypoint++;aim();}
        }
        if(remaining<.000002f||waypoint>=path.length){
            x=path[path.length-1].x;y=path[path.length-1].y;
            waypoint=path.length;remaining=velocity=0;
            if(elapsed>=meetAt)settle();
        }
    }
}
