#!/usr/bin/env python3
"""Bake registered head transitions from the original painted standing+portrait.
Requires Pillow, NumPy, SciPy, and contourpy only for development.
The alpha silhouette follows paired contour landmarks; texture is inverse-warped
into the same shape and blended premultiplied. Eyelids close during the turn.
No source artwork is modified. Re-run after changing source registration only.
"""
from PIL import Image, ImageDraw
from pathlib import Path
import numpy as np
from scipy.interpolate import RBFInterpolator
from scipy.ndimage import map_coordinates
r=Path(__file__).resolve().parents[1]/'app/src/main/assets/cats'
stand=np.asarray(Image.open(r/'brush_tail_hd.webp').convert('RGBA').crop((0,0,384,384))).copy()
def attention(blink=False):
    portrait=Image.open(r/'brush_tail_portrait.png').convert('RGBA').crop((256*blink,0,256*(1+blink),256)).resize((179,154),Image.Resampling.BILINEAR)
    face=Image.new('RGBA',(384,384)); face.paste(portrait,(176,88)); src=np.asarray(face)
    out=stand.copy()
    for y in range(197):
        xs=np.arange(200,384)
        def ease(a,b,x):
            t=np.clip((x-a)/(b-a),0,1);return t*t*(3-2*t)
        fit=ease(177,195,y);s=np.where(src[y,200:,3]>=128)[0]+200; b=np.where(out[y,200:,3]>=128)[0]+200
        if len(s)<2 or len(b)<2: fit=0
        if fit:
            s0,s1=s[0],s[-1];b0,b1=b[0],b[-1]
            x0=s0+(b0-s0)*fit;x1=s1+(b1-s1)*fit
            sx=s0+(xs-x0)*(s1-s0)/max(1,x1-x0)
        else:sx=xs
        t=ease(185,197,y)
        data=np.stack([np.interp(sx,np.arange(384),src[y,:,ch],left=0,right=0) for ch in range(4)],axis=1)
        a=data[:,3:4]*(1-t);b=out[y,200:,3:4]*t; alpha=a+b
        out[y,200:,:3]=np.clip((data[:,:3]*a+out[y,200:,:3]*b)/np.maximum(1e-6,alpha),0,255)
        out[y,200:,3:4]=alpha
    return out
front=attention(False)

X,Y=np.meshgrid(np.arange(200,384),np.arange(68,197));query=np.column_stack([X.ravel(),Y.ravel()])
def pre(im):
    q=im.astype(np.float32)/255;q[:,:,:3]*=q[:,:,3:4];return q
src=pre(stand);dst=pre(front)
import contourpy
def contour(im):
 a=im[68:197,200:384,3]
 return max(contourpy.contour_generator(z=np.pad(a,1),line_type="Separate").lines(128),key=len)[:-1]+[199,67]
ca,cb=contour(stand),contour(front)
# Landmark arcs: pink tip, valley, brown tip, brown root, right silhouette,
# chin, pinned neck contacts and cheek back up to the pink ear.
indicesA=[380,419,len(ca),len(ca)+39,len(ca)+60,len(ca)+100,len(ca)+120,len(ca)+140,len(ca)+160,len(ca)+180,len(ca)+190,len(ca)+240,len(ca)+260,len(ca)+275,len(ca)+300,len(ca)+320,len(ca)+340,len(ca)+360,len(ca)+380]
indicesB=[0,78,126,190,200,209,221,240,248,260,270,320,340,350,378,411,438,462,len(cb)]
def getpt(v,t):
 t=t%len(v);i=int(t); u=t-i
 return v[i]*(1-u)+v[(i+1)%len(v)]*u
def paired():
 aa,bb=[],[]
 for i in range(len(indicesA)-1):
  n=max(3,int(max(indicesA[i+1]-indicesA[i],indicesB[i+1]-indicesB[i])/4))
  for t in np.linspace(0,1,n,endpoint=False):
   aa.append(getpt(ca,(1-t)*indicesA[i]+t*indicesA[i+1]))
   bb.append(getpt(cb,(1-t)*indicesB[i]+t*indicesB[i+1]))
 return np.asarray(aa),np.asarray(bb)
ca2,cb2=paired()
# interior registration: near eye, left ear inside marks, brown tip and base,
# forehead and chin. The outline is exact and the lower edge is pinned.
insideA=np.array([(245,130),(248,146),(268,116),(276,121),(267,139),(290,146),(297,146),(303,151),(282,160),(297,169),(266,175),(270,188)])
insideB=np.array([(247,114),(247,131),(314,125),(318,142),(267,139),(270,156),(282,154),(291,158),(271,167),(281,177),(264,180),(270,188)])
outer=np.array([(200,68),(250,68),(300,68),(350,68),(383,68),(200,100),(383,100),(200,150),(383,150),(200,180),(383,180),(200,196),(220,196),(320,196),(350,196),(383,196)])
a2=np.vstack([ca2,insideA,outer])
b2=np.vstack([cb2,insideB,outer])
# actual same standing closed-eye patch (matches native renderer).
def close_profile():
 im=Image.fromarray(stand.copy()); patch=im.crop((270,158,306,181)).resize((35,23))
 veil=Image.new('L',(35,23),0); ImageDraw.Draw(veil).rounded_rectangle((1,1,33,21),radius=5,fill=255)
 from PIL import ImageFilter
 veil=veil.filter(ImageFilter.GaussianBlur(.6))
 im.paste(patch,(276,135),veil)
 # original quadratic eyelid, use supersampling.
 q=Image.new('RGBA',(384*4,384*4));dr=ImageDraw.Draw(q)
 t=np.linspace(0,1,30)
 xy=(1-t[:,None])**2*np.array([284,149])+2*(1-t[:,None])*t[:,None]*np.array([294,141])+t[:,None]**2*np.array([303,147])
 dr.line([tuple(x*4) for x in xy],fill=(120,87,63,255),width=7,joint='curve')
 im.alpha_composite(q.resize(im.size,Image.Resampling.LANCZOS));return np.asarray(im)
# Register the actual closed lid endpoints rather than the open pupil center.
# Both painted lid lines occupy one interpolated arc through the turn.
for i,(x,y) in enumerate(a2):
 if (x,y)==(290,146):a2[i]=[284,149];b2[i]=[264,161]
 if (x,y)==(297,146):a2[i]=[294,145];b2[i]=[278,159]
 if (x,y)==(303,151):a2[i]=[303,147];b2[i]=[291,159]
closedA=pre(close_profile())
closedB=pre(attention(True))
def smooth(a,b,x):
 u=np.clip((x-a)/(b-a),0,1);return u*u*(3-2*u)
def mixpose(openp,closedp,q):
 return openp*(1-q)+closedp*q
def morph3(u):
 if u==0:return stand.copy()
 if u==1:return front.copy()
 m=a2+(b2-a2)*u
 def sample(im,to):
    mapp=RBFInterpolator(m,to,kernel='thin_plate_spline',smoothing=.15)(query)
    return np.stack([map_coordinates(im[:,:,i],[mapp[:,1],mapp[:,0]],order=1,mode='constant',cval=0) for i in range(4)],axis=1).reshape(X.shape+(4,))
 # eyelids close before the nose changes sides; reopen as the face settles.
 qA=smooth(0,.18,u); qB=1-smooth(.82,1,u)
 sa,sb=sample(mixpose(src,closedA,qA),a2),sample(mixpose(dst,closedB,qB),b2)
 alpha=(1-u)*sa[:,:,3]+u*sb[:,:,3]
 mix=(1-u)*sa+u*sb
 mix[:,:,:3]/=np.maximum(mix[:,:,3:4],1/255)
 poly=ca2+(cb2-ca2)*u
 mask=Image.new('L',(184*4,129*4),0)
 ImageDraw.Draw(mask).polygon([((x-200)*4,(y-68)*4) for x,y in poly],fill=255)
 ma=np.asarray(mask.resize((184,129),Image.Resampling.LANCZOS)).astype(float)/255
 from scipy.ndimage import distance_transform_edt
 valid=alpha>.25
 inds=distance_transform_edt(~valid,return_distances=False,return_indices=True)
 rgb=mix[:,:,:3].copy(); rgb[~valid]=rgb[tuple(inds[:,~valid])]
 finalAlpha=np.maximum(ma,np.minimum(alpha,.18)*(1-ma))
 mix[:,:,:3]=rgb; mix[:,:,3]=finalAlpha
 # Blend only to original neck at the seam; outside it all pixels same.
 base=src[68:197,200:384].copy()
 blend=smooth(184,196,Y)[...,None]
 mixed=mix.copy();mixed[:,:,:3]*=mixed[:,:,3:4]
 final=(1-blend)*mixed+blend*base
 final[:,:,:3]/=np.maximum(final[:,:,3:4],1/255)
 out=stand.copy();out[68:197,200:384]=np.clip(final*255+.5,0,255).astype('uint8')
 return out

# 33 turn samples, plus nine front slow-blink samples. The atlas contains only the
# changed head patch; the original body/feet remain untouched. No hand-authored
# appearance-changing cels or optical-flow generated animal are used.
def blink(q):
    opened=pre(front);sealed=closedB
    out=(1-q)*opened+q*sealed
    out[:,:,:3]/=np.maximum(out[:,:,3:4],1/255)
    return np.clip(out*255+.5,0,255).astype('uint8')

if __name__=='__main__':
    atlas=Image.new('RGBA',(184*7,129*6))
    for i in range(42):
        raw=morph3(i/32) if i<=32 else blink((i-33)/8)
        patch=Image.fromarray(raw[68:197,200:384]);atlas.paste(patch,(i%7*184,i//7*129))
    atlas.save(r/'brush_tail_turn.webp',lossless=True,quality=100,method=6)
