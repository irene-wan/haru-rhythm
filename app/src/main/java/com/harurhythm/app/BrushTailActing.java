package com.harurhythm.app;

/** Time-based acting clips for the *same* approved cat. Coordinates are in a 256x256
 * model square. Only the path controller moves its root; nothing below reads the diary.
 * Interpolated deformations guide an existing drawing: no detached limbs or score rewards. */
final class BrushTailActing {
    static final int STAND=0, SNIFF=9, SLEEP=10, SIT=11, GREET=12, SINK=13, LOAF=14, LEAN=15, BLINK=16, LOW_NOSE=17, TUCK=18, BOW=19;
    static final int SEG=24, COUNT=(SEG+1)*(SEG+1);
    static final float PAW_TRAVEL_PER_CEL=18f;
    private static final float PI=(float)Math.PI, RAD=PI/180f;
    static float sat(float x){return Math.max(0,Math.min(1,x));}
    static float ease(float a,float b,float x){float u=sat((x-a)/(b-a));return u*u*(3-2*u);}
    static float sin(float x){return (float)Math.sin(x);}
    static float clip(float n,float cap){return Math.max(-cap,Math.min(cap,n));}
    static float safe(float n){return Float.isFinite(n)?Math.max(0,n):0;}
    static final class Sample {
        int cel;float head,tail,counter,ear,breath,load,paw,roll,slide,adjacent,yaw; int gaitOther;
        void clear(){cel=STAND;gaitOther=0;head=tail=counter=ear=breath=load=paw=roll=slide=adjacent=yaw=0;}
    }
    static void sample(Sample p,String a,float seconds,float stride,float width,boolean reduced){
        p.clear();float t=safe(seconds);
        // Each meeting reuses the approved whole-body ink drawings. Small head/tail
        // accents are anchored to the painted neck and tail hinges, never scaled body parts.
        if("salmon".equals(a)||"chicken".equals(a)||"kibble".equals(a)||"noseTap".equals(a)){
            sample(p,"sniff",t,stride,width,reduced);
            if(!reduced&&t>.54f){
                float q=t-.54f, freq="salmon".equals(a)?4.9f:"chicken".equals(a)?7.1f:9.4f;
                float pulse="noseTap".equals(a)?sin(Math.min(q/.36f,1)*PI):
                    sin(q*freq)*(.28f+.72f*(1-ease(.67f,1.06f,q%1.38f)));
                p.head+=("noseTap".equals(a)?5.4f:3.4f)*pulse*RAD;p.roll+=.70f*pulse;
                p.tail*=.7f;
            }
            return;
        }
        if("stroke".equals(a)){
            sample(p,"idle",t,stride,width,reduced);
            float q=ease(0,.42f,t);
            p.cel=reduced||t>.34f&&((t-.34f)%2.8f)<2.0f?BLINK:GREET;
            if(!reduced){p.head-=5*q*RAD;p.tail+=3*q*sin(t*1.8f)*RAD;p.roll+=1.4f*q;p.ear*=.45f;}
            return;
        }
        if("nuzzle".equals(a)||"petRelease".equals(a)){
            float q="petRelease".equals(a)?1-ease(0,.50f,t):ease(.06f,.65f,t)*(1-.25f*ease(1.4f,2.5f,t));
            sample(p,"greet",t+.18f,stride,width,reduced);
            if(reduced){p.cel=BLINK;return;}
            p.cel="nuzzle".equals(a)&&((t>.51f&&t<1.22f)||(t>1.95f&&t<2.34f))?BLINK:GREET;
            p.head+=-6*q*RAD;p.tail+=4*q*RAD;p.roll+=1.1f*q;p.ear*=.55f;return;
        }
        if("riseNose".equals(a)||"riseRest".equals(a)){
            boolean bed="riseRest".equals(a);
            sample(p,bed?"rest":"sniff",Math.max(0,(bed?1.15f:.68f)-t),stride,width,reduced);return;
        }
        if("attend".equals(a)){
            sample(p,"idle",t,stride,width,reduced);if(!reduced){
                float w=ease(0,.18f,t);p.head-=3.4f*RAD*w;p.ear+=1.6f*w;p.tail+=3.1f*RAD*w;
            }return;
        }
        boolean walk="walk".equals(a), sniff="sniff".equals(a), greet="greet".equals(a), sit="sit".equals(a);
        boolean nap="rest".equals(a)||"nap".equals(a)||"sleep".equals(a);
        if(reduced){p.cel=greet?GREET:sniff?SNIFF:sit?SIT:nap?SLEEP:STAND;return;}
        // Breathing, weight and tail-tip arcs have different clocks: never a whole-card bounce.
        p.breath=-1.25f*sin(t*1.86f);
        p.head=(1.5f*sin(t*1.42f)+.85f*sin(t*.51f))*RAD;
        p.tail=(4.6f*sin(t*1.65f)+2f*sin(t*.73f))*RAD;
        p.counter=5f*sin(t*1.65f-.9f)*RAD;
        float flick=t%5.4f;
        p.ear=flick>2.06f&&flick<2.38f?2.1f*sin((flick-2.06f)/.32f*PI):0f;
        if(walk){
            float q=(safe(stride)/Math.max(.01f,width))*256/PAW_TRAVEL_PER_CEL%8;
            int near=(int)Math.floor(q+.5f);float f=q-near;
            p.cel=1+(near&7);p.gaitOther=1+((near+(f<0?-1:1))&7);p.adjacent=Math.abs(f);
            // Only small finishing overlap on painted legs. The drive comes from distance.
            p.breath=0;p.head=1.3f*sin(q*PI*.5f)*RAD;
            p.tail=(2.8f*sin(q*PI*.5f-.35f))*RAD;
            p.counter=3.8f*sin(q*PI*.5f-1.2f)*RAD;
        }else if(greet){
            float beat=ease(0,.27f,t), release=ease(.38f,1.2f,t);
            p.cel=GREET;float b=t%4.65f;
            // A slow blink to the visitor, not a change in the recorded feeling.
            if((b>=.86f&&b<1.08f)||(b>3.55f&&b<3.68f))p.cel=BLINK;
            p.head+=(-8*beat+5.5f*release)*RAD;
            p.ear+=1.5f*(1-ease(.16f,.50f,t));
            p.tail+=(8*beat-5*release)*RAD;
            p.counter+=-9f*sin(Math.min(1,t/.78f)*PI)*RAD;
            p.paw=7.5f*(1-beat)-1.9f*sin(t*2f);
        }else if(sniff){
            // A distinct half-down drawing bridges the ninety-pixel nose travel.
            if(t<.14f){p.cel=STAND;p.head+=ease(0,.14f,t)*12*RAD;p.roll=2.5f*ease(0,.14f,t);}
            else if(t<.32f){p.cel=LEAN;float u=ease(.14f,.32f,t);p.head+=(-9+18*u)*RAD;p.roll=-2+5*u;}
            else if(t<.54f){p.cel=LOW_NOSE;float u=ease(.32f,.54f,t);p.head+=(-8+17*u)*RAD;p.roll=-2+5*u;}
            else {p.cel=SNIFF;float settle=1-ease(.54f,.80f,t);p.head+=(-12*settle-3+2.8f*sin(t*4.4f)+1.1f*sin(t*8.1f))*RAD;p.roll=-4*settle;}
            p.counter*=.60f;
        }else if(sit||nap){
            if(t<.12f){p.cel=STAND;p.load=6*ease(0,.12f,t);}
            else if(t<.27f){p.cel=SINK;float u=ease(.12f,.27f,t);p.load=-4.5f+12*u;p.head+=(-3+7*u)*RAD;}
            else if(t<.43f){p.cel=TUCK;float u=ease(.27f,.43f,t);p.load=-2+4*u;p.head+=(-2+3*u)*RAD;}
            else if(!nap||t<.59f){p.cel=SIT;float u=ease(.43f,.62f,t);p.load=-4.5f+4.5f*u;p.head+=3*(1-u)*RAD;p.tail*=.2f;}
            else if(t<.76f){p.cel=BOW;float u=ease(.59f,.76f,t);p.load=-3+6*u;p.head+=(-7+14*u)*RAD;}
            else if(t<.96f){p.cel=LOAF;float u=ease(.76f,.96f,t);p.load=-4+8*u;p.head+=(4+16*u)*RAD;p.tail*=.1f;}
            else {p.cel=SLEEP;float u=ease(.96f,1.28f,t);p.head=(-5*(1-u)+.9f*sin(t*1.12f))*RAD;p.breath=-1.75f*sin(t*1.32f);p.tail*=.15f;p.ear*=.3f;}
        }
    }

    /** A tap turns the same cat's head toward the visitor; the body never flips for attention.
     * Blinking through the brief head turn masks the visibility change of the far eye.
     * A still-scene preference gets a single relaxed pose, with no time-dependent transition. */
    static float gaze(String action,float seconds,boolean reduced){
        float t=safe(seconds);
        if("greet".equals(action))return reduced?1f:ease(0,.25f,t)*(1-ease(1.66f,1.99f,t));
        if("stroke".equals(action))return reduced?1f:ease(0,.22f,t);
        if("nuzzle".equals(action))return 1f;
        if("petRelease".equals(action))return reduced?1f:1-ease(.08f,.56f,t);
        return 0f;
    }
    static boolean gazeClosed(String action,float seconds,float facing,boolean reduced){
        float t=safe(seconds);
        if(reduced)return true;
        if(facing>0f&&facing<1f)return true;
        if("greet".equals(action))return t>=.64f&&t<1.28f;
        if("stroke".equals(action))return t>.32f&&((t-.32f)%2.8f)<2.0f;
        if("nuzzle".equals(action))return (t>=.32f&&t<1.44f)||(t>=1.88f&&t<2.54f);
        return "petRelease".equals(action);
    }

    /** Render timing is sampled in seconds, separately from the logical action state.
     * Give the registered turning silhouette room to travel while the eyes close. */
    static float renderGaze(String action,float seconds,boolean reduced){
        float t=safe(seconds);
        if("greet".equals(action))return reduced?1f:ease(0,.34f,t)*(1-ease(1.55f,1.99f,t));
        if("stroke".equals(action))return reduced?1f:ease(0,.34f,t);
        if("petRelease".equals(action))return reduced?1f:1-ease(.14f,.58f,t);
        return gaze(action,t,reduced);
    }
    static float renderBlink(String action,float seconds){
        float t=safe(seconds);
        if("greet".equals(action))return ease(.58f,.79f,t)*(1-ease(1.18f,1.39f,t));
        if("stroke".equals(action)){float p=(t-.32f)%2.8f;return t<.32f?0f:ease(0,.20f,p)*(1-ease(1.80f,2.00f,p));}
        if("nuzzle".equals(action))return Math.max(ease(.28f,.49f,t)*(1-ease(1.24f,1.44f,t)),ease(1.83f,2.04f,t)*(1-ease(2.35f,2.54f,t)));
        if("petRelease".equals(action))return 1-ease(0,.14f,t);
        return 0;
    }

    // Each cel is assigned a physical neck, nose band, tail root and tip hinge.
    // The coordinates are on the model's canonical registration, not image guesses
    // at draw time. Planted feet have zero torso/chest influence.
    private static final float[][] P={
        {169,128,70,143,45,89,119,155}, // standing
        {183,142,89,146,63,93,123,156}, {183,142,89,146,63,93,123,156},
        {183,142,87,148,63,93,123,156}, {183,142,89,145,63,95,123,156},
        {183,142,89,146,63,93,123,156}, {183,142,89,146,63,93,123,156},
        {183,142,88,146,63,94,123,156}, {183,142,89,146,63,93,123,156},
        {183,173,79,160,40,116,122,157}, // scent
        {151,191,93,203,132,217,106,182}, // curled
        {138,123,87,199,100,216,111,163}, // sitting
        {151,124,87,149,59,93,123,154}, // greeting/slow blink
        {153,135,90,167,46,129,119,167}, // sitting breakdown
        {149,169,77,201,115,219,110,188}, // sleepy breakdown
        {174,147,89,141,46,90,122,156}, // halfway to scent
        {151,124,87,149,59,93,123,154},
        {182,166,88,143,47,88,123,157}, // lower scent anticipation
        {141,129,84,187,72,205,114,176}, // tail folds in around hips
        {147,155,80,201,109,220,112,176}  // chin bows over kneeling forelegs
    };
    // Near/far hind/front toes, read against actual painted contact drawings.
    private static final float[][] FEET={
        {41,222,122,223,228,218,155,224}, {50,213,111,224,194,224,151,205},
        {82,224,111,211,173,224,184,207}, {48,220,110,224,211,205,159,224},
        {45,222,125,224,226,220,147,219}, {56,217,115,224,204,205,155,224},
        {65,224,121,224,186,212,170,224}, {46,222,112,224,222,224,143,222}
    };
    private static float sq(float x){return x*x;}
    private static final class Skin {
        final float[] head=new float[COUNT],ear=new float[COUNT],tail=new float[COUNT],tip=new float[COUNT],
            chest=new float[COUNT],rump=new float[COUNT],paw=new float[COUNT],fore=new float[COUNT];
        final float[] feet=new float[COUNT*4];
        Skin(int cel){
            float[] k=P[cel];boolean lying=cel==SLEEP||cel==LOAF||cel==BOW, folded=lying||cel==SIT||cel==TUCK;
            int n=0;
            for(int j=0;j<=SEG;j++)for(int i=0;i<=SEG;i++,n++){
                float x=256f*i/SEG,y=256f*j/SEG,ground=1-ease(189,225,y);
                float right=ease(k[0]-31,k[0]+4,x);
                head[n]=right*(1-ease(k[1]-9,k[1]+21,y));
                ear[n]=head[n]*(1-ease(k[1]-42,k[1]-25,y));
                float c=1-ease(48,87,Math.abs(x-k[6]));
                chest[n]=ground*c*(1-.65f*head[n]);
                rump[n]=ground*(1-ease(31,90,Math.abs(x-(k[6]-26))));
                fore[n]=ground*ease(105,170,x);
                if(folded){tail[n]=ease(195,218,y)*(1-ease(6,27,Math.abs(x-k[4])))*.42f;tip[n]=tail[n];}
                else{
                    tail[n]=(1-ease(k[2]-16,k[2]+25,x))*(1-ease(k[3]-12,k[3]+9,y));
                    tip[n]=tail[n]*(1-ease(k[5]+6,k[5]+38,y));
                }
                paw[n]=(cel==GREET||cel==BLINK)?(1-ease(6,23,Math.abs(x-179)))*ease(159,184,y)*(1-ease(187,210,y)):0;
                if(cel>=1&&cel<=8&&y>168){
                    float[] g=FEET[cel-1];float sum=0;
                    for(int h=0;h<4;h++){
                        float u=sat((y-166)/Math.max(1,g[h*2+1]-166));
                        float root=h<2?101:169, mid=h<2?g[2*h]+7:g[2*h]-2;
                        float hx=(1-u)*(1-u)*root+2*(1-u)*u*mid+u*u*g[2*h];
                        float d=sq((x-hx)/11f);float f=1f/(1+d*d);feet[n*4+h]=f;sum+=f;
                    }
                    for(int h=0;h<4;h++)feet[n*4+h]=feet[n*4+h]/Math.max(.25f,sum)*ease(169,220,y);
                }
            }
        }
    }
    private static final Skin[] SKINS=new Skin[20];
    private static synchronized Skin skin(int cel){if(SKINS[cel]==null)SKINS[cel]=new Skin(cel);return SKINS[cel];}
    static void mesh(Sample s,float[] out){
        int cel=s.cel;Skin k=skin(cel);float[] p=P[cel];
        float co=(float)Math.cos(s.head)-1,si=sin(s.head),ct=(float)Math.cos(s.tail)-1,st=sin(s.tail),
            cf=(float)Math.cos(s.counter)-1,sf=sin(s.counter);
        int n=0;
        for(int j=0;j<=SEG;j++)for(int i=0;i<=SEG;i++,n++){
            float x=256f*i/SEG,y=256f*j/SEG,w=k.head[n],vx=x-p[0],vy=y-p[1];
            vx=clip(vx,47f);vy=clip(vy,58f);
            float dx=w*(co*vx-si*vy),dy=w*(si*vx+co*vy);
            // Signed local head yaw is damped at the neck; only the head silhouette
            // moves in the short turn, while the selected atlas cel remains intact.
            dx-=s.yaw*w*(10f+.22f*vx);
            dy+=s.yaw*w*2f;
            dx+=s.ear*k.ear[n];dy-=.38f*s.ear*k.ear[n];
            w=k.tail[n];vx=clip(x-p[2],62f);vy=clip(y-p[3],96f);dx+=w*(ct*vx-st*vy);dy+=w*(st*vx+ct*vy);
            w=k.tip[n];vx=clip(x-p[4],38f);vy=clip(y-p[5],43f);dx+=w*(cf*vx-sf*vy);dy+=w*(sf*vx+cf*vy);
            dy+=s.breath*k.chest[n]+s.load*k.rump[n]+s.roll*k.fore[n]+s.paw*k.paw[n];
            dx-=.24f*s.paw*k.paw[n];
            if(s.adjacent>0&&s.gaitOther>0){
                float[] a=FEET[cel-1],b=FEET[s.gaitOther-1];
                for(int h=0;h<4;h++){float z=s.adjacent*k.feet[n*4+h];
                    dx+=z*clip(b[h*2]-a[h*2],23f);dy+=z*clip(b[h*2+1]-a[h*2+1],12f);}
            }
            out[n*2]=x+dx;out[n*2+1]=y+dy;
        }
        preventFold(out);
    }
    /** Smoothly limit the effect before any textured triangle loses more than 68% of
     * its area. Guard the transparent margin too; numerical clamping is continuous,
     * never a fallback to a different painted limb. Distinct action keys do the acting. */
    private static void preventFold(float[] v){
        int cols=SEG+1;float cell=256f/SEG,start=cell*cell,minimum=.32f*start,scale=1;
        for(int j=0;j<SEG;j++)for(int i=0;i<SEG;i++){
            int a=2*(j*cols+i),b=a+2,c=a+2*cols,d=c+2;
            scale=Math.min(scale,triangleLimit(v,a,b,c,cell,start,minimum));
            scale=Math.min(scale,triangleLimit(v,d,c,b,-cell,start,minimum));
        }
        if(scale<.99999f){
            for(int j=0,n=0;j<=SEG;j++)for(int i=0;i<=SEG;i++,n+=2){
                float x=cell*i,y=cell*j;v[n]=x+(v[n]-x)*scale;v[n+1]=y+(v[n+1]-y)*scale;
            }
        }
    }
    private static float triangleLimit(float[] v,int a,int b,int c,float step,float start,float minimum){
        float ux=v[b]-v[a],uy=v[b+1]-v[a+1],vx=v[c]-v[a],vy=v[c+1]-v[a+1];
        if(ux*vy-uy*vx>=minimum)return 1;
        float linear=step*(ux+vy)-2*start,quad=(ux-step)*(vy-step)-uy*vx;
        float lo=0,hi=1;for(int n=0;n<9;n++){
            float m=(lo+hi)*.5f;
            if(start+(linear+quad*m)*m>=minimum)lo=m;else hi=m;
        }
        return lo;
    }
    private BrushTailActing(){}
}
