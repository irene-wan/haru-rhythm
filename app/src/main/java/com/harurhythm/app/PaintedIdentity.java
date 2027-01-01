package com.harurhythm.app;

/** Registered transitions between four paintings from the SAME selected brush-tail atlas.
 * No flat-vector replacement character is ever shown. Anchors are measured in the
 * same 768px enlarged inspection raster; the renderer uses a 256-unit cell. */
final class PaintedIdentity {
    private static final int N=BrushTailActing.SEG+1;
    private static final float[] STAND={245,204,124,300,214,420,295,388,420,401,494,378,506,363,575,416,592,295,650,313,468,225,537,205,476,337,538,493,422,511,280,498,478,678,515,675,153,678,309,677,467,567,520,580,177,581,269,597};
    private static final float[] SNIFF={186,312,64,389,222,491,323,375,457,452,514,460,550,477,543,595,661,604,698,643,565,447,645,459,534,549,422,511,369,556,320,514,505,675,493,675,185,675,330,674,446,603,495,603,181,590,291,594};
    private static final float[] SIT={330,654,216,637,244,604,299,461,354,424,404,396,406,356,493,422,488,289,549,287,369,215,431,194,376,322,460,453,395,515,303,532,453,657,477,647,374,653,384,650,424,567,454,576,294,602,354,613};
    private static final float[] REST={446,658,198,637,217,606,294,431,383,425,416,478,415,559,507,627,478,584,549,620,426,453,562,447,399,555,469,608,383,603,266,523,512,648,537,644,353,644,371,644,469,625,514,625,280,604,350,615};
    static final Transition TO_SNIFF=new Transition(0,9,STAND,SNIFF),TO_SIT=new Transition(0,11,STAND,SIT),TO_REST=new Transition(11,10,SIT,REST);
    static final class Transition {
        final int a,b;final float[] forward,reverse;
        Transition(int a,int b,float[] src,float[] dst){this.a=a;this.b=b;forward=field(src,dst);reverse=field(dst,src);}
    }
    // Moving landmarks use localized interpolation. The foot plane is fixed independently;
    // mesh folds are limited before drawing, including in transparent margins.
    private static float[] field(float[] src,float[] dst){
        float[] out=new float[N*N*2];int p=0;
        for(int j=0;j<N;j++)for(int i=0;i<N;i++){
            float x=256f*i/(N-1),y=256f*j/(N-1),dx=0,dy=0,total=0;
            for(int k=0;k<src.length;k+=2){
                float sx=src[k]/3f,sy=src[k+1]/3f,ux=x-sx,uy=y-sy;
                float d=1f/(5f+ux*ux+uy*uy);float w=d*d;
                total+=w;dx+=w*(dst[k]-src[k])/3f;dy+=w*(dst[k+1]-src[k+1])/3f;
            }
            float rest=Math.max(0,Math.min(1,(256-y)/30f));
            out[p++]=dx/total;out[p++]=dy/total*rest;
        }return out;
    }
    static void vertices(float[] field,float u,float[] out){
        float cell=256f/(N-1),f=u;
        for(int trial=0;trial<9;trial++){
            int q=0;for(int j=0;j<N;j++)for(int i=0;i<N;i++){
                out[q]=i*cell+field[q]*f;q++;out[q]=j*cell+field[q]*f;q++;
            }
            if(safe(out,cell))return;
            f*=.81f;
        }
        int q=0;for(int j=0;j<N;j++)for(int i=0;i<N;i++){out[q++]=i*cell;out[q++]=j*cell;}
    }
    private static boolean safe(float[] v,float cell){
        float minimum=cell*cell*.20f;
        for(int j=0;j<N-1;j++)for(int i=0;i<N-1;i++){
            int a=2*(j*N+i),b=a+2,c=a+2*N,d=c+2;
            if(area(v,a,b,c)<minimum||area(v,d,c,b)<minimum)return false;
        }return true;
    }
    private static float area(float[] v,int a,int b,int c){return (v[b]-v[a])*(v[c+1]-v[a+1])-(v[b+1]-v[a+1])*(v[c]-v[a]);}
    static int source(int logical){
        if(logical<=11)return Math.max(0,logical);
        if(logical==BrushTailActing.GREET||logical==BrushTailActing.BLINK)return 0;
        if(logical==BrushTailActing.LEAN||logical==BrushTailActing.LOW_NOSE)return 9;
        if(logical==BrushTailActing.SINK||logical==BrushTailActing.TUCK)return 11;
        return 10;
    }
}
