"""Build cuboid skeletons and preview model poses with NumPy and Pillow."""

import math
import numpy as np
from PIL import Image, ImageDraw

FACE_NAMES = ('north', 'south', 'east', 'west', 'up', 'down')

class Model:
    def __init__(self): self.bones=[]; self.materials={}; self.counter=0
    def bone(self, name, pivot, parent=None):
        b={'name':name,'pivot':list(pivot),'cubes':[]}
        if parent: b['parent']=parent
        self.bones.append(b); return name
    def box(self, name, origin, size, material, rotation=None, pivot=None):
        b=next(b for b in self.bones if b['name']==name)
        c={'origin':[round(float(v),5) for v in origin], 'size':[round(float(v),5) for v in size]}
        if rotation is not None: c.update(rotation=list(rotation),pivot=list(pivot))
        b['cubes'].append(c); self.materials[id(c)]=material; self.counter+=1
        return c
    def oval(self, bone, center, radius, material, layers=10, columns=7):
        """Contiguous stepped ellipsoid, shared faces avoid internal gaps."""
        cx,cy,cz=center; rx,ry,rz=radius
        for iy in range(layers):
            ya=-1+2*iy/layers; yb=-1+2*(iy+1)/layers; ym=(ya+yb)/2
            ring=math.sqrt(max(.01,1-ym*ym))
            for ix in range(columns):
                xa=-1+2*ix/columns; xb=-1+2*(ix+1)/columns; xm=(xa+xb)/2
                depth=rz*ring*math.sqrt(max(.015,1-xm*xm))
                self.box(bone,[cx+rx*ring*xa,cy+ry*ya,cz-depth],
                    [rx*ring*(xb-xa),ry*(yb-ya),depth*2],material)
    def segment(self,bone,a,b,width,depth,material):
        a=np.array(a,dtype=float); b=np.array(b,dtype=float); v=b-a; length=np.linalg.norm(v)
        if length<.001: return
        # Vertical cuboid rotated toward the segment, no freeform mesh required.
        rz=-math.degrees(math.atan2(v[0],math.hypot(v[1],v[2])))
        rx=math.degrees(math.atan2(v[2],v[1]))
        self.box(bone,[a[0]-width/2,a[1],a[2]-depth/2],[width,float(length),depth],material,[rx,0,rz],a.tolist())
    def spike(self,bone,a,b,width,depth,material,steps=5):
        a=np.array(a,dtype=float); b=np.array(b,dtype=float)
        for i in range(steps):
            p=a+(b-a)*i/steps; q=a+(b-a)*(i+1)/steps
            k=1-i/steps
            self.segment(bone,p,q,max(.18,width*k),max(.2,depth*k),material)
    def path(self,bone,points,width,depth,material):
        for a,b in zip(points,points[1:]): self.segment(bone,a,b,width,depth,material)


def sample(track,t,default):
    if track is None:return np.array(default,dtype=float)
    if isinstance(track,list):return np.array(track,dtype=float)
    times=sorted((float(k),v) for k,v in track.items())
    if t<=times[0][0]:return np.array(times[0][1],dtype=float)
    for (a,v),(b,w) in zip(times,times[1:]):
        if t<=b:return np.array(v)+(np.array(w)-v)*(t-a)/(b-a)
    return np.array(times[-1][1],dtype=float)

def translation(v):
    mat=np.eye(4);mat[:3,3]=v;return mat

def rotation(v):
    x,y,z=np.radians(v);cx,sx=math.cos(x),math.sin(x);cy,sy=math.cos(y),math.sin(y);cz,sz=math.cos(z),math.sin(z)
    rx=np.array([[1,0,0],[0,cx,-sx],[0,sx,cx]])
    ry=np.array([[cy,0,sy],[0,1,0],[-sy,0,cy]])
    rz=np.array([[cz,-sz,0],[sz,cz,0],[0,0,1]])
    mat=np.eye(4);mat[:3,:3]=rz@ry@rx;return mat

def surfaces(m, palette, animation=None, t=0):
    transforms={};faces=[];all_vertices=[]
    corners=np.array([[0,0,0,1],[1,0,0,1],[1,1,0,1],[0,1,0,1],[0,0,1,1],[1,0,1,1],[1,1,1,1],[0,1,1,1]],dtype=float)
    indices=[[0,3,2,1],[4,5,6,7],[1,2,6,5],[0,4,7,3],[3,7,6,2],[0,1,5,4]]
    tracks=(animation or {}).get('bones',{})
    for b in m.bones:
        tr=tracks.get(b['name'],{});pivot=np.array(b['pivot']);scale=sample(tr.get('scale'),t,[1,1,1])
        sm=np.diag(list(scale)+[1]);pos=sample(tr.get('position'),t,[0,0,0]);rot=sample(tr.get('rotation'),t,[0,0,0])
        mat=translation(pos)@translation(pivot)@rotation(rot)@sm@translation(-pivot)
        if 'parent' in b:mat=transforms[b['parent']]@mat
        transforms[b['name']]=mat
        for c in b['cubes']:
            cm=np.eye(4)
            if 'rotation' in c:cm=translation(c['pivot'])@rotation(c['rotation'])@translation(-np.array(c['pivot']))
            verts=corners.copy();verts[:,:3]=verts[:,:3]*c['size']+c['origin'];verts=(mat@cm@verts.T).T[:,:3]
            if max(scale)<.01:continue
            all_vertices.extend(verts.tolist())
            for face,idx in zip(FACE_NAMES,indices):faces.append((verts[idx],palette[m.materials[id(c)]],face))
    return faces,np.array(all_vertices)

def render(m, palette, animation=None, t=0, yaw=0, pitch=0, width=560, height=660, ppu=10, ground=600):
    image=Image.new('RGB',(width,height),(235,234,240));d=ImageDraw.Draw(image)
    view=rotation([pitch,yaw,0])[:3,:3];faces,vertices=surfaces(m, palette, animation, t);polys=[]
    light=np.array([-.35,.7,-.6]);light/=np.linalg.norm(light)
    for verts,col,face in faces:
        vv=verts@view.T;n=np.cross(vv[1]-vv[0],vv[2]-vv[0]);norm=np.linalg.norm(n)
        if norm<1e-9:continue
        n/=norm
        if n[2]>=0:continue
        shade=.66+.34*max(0,n.dot(light));rgb=tuple(int(c*shade) for c in col)
        points=[(width/2+x*ppu,ground-y*ppu) for x,y,z in vv]
        polys.append((vv,points,rgb))
    # Ground and a 16-unit scale grid use the same projection scale as geometry.
    for y in range(0,97,16):
        yy=ground-y*ppu
        if yy>=0:d.line((20,yy,width-20,yy),fill=(210,208,219),width=1)
    d.ellipse((width/2-150,ground-12,width/2+150,ground+12),fill=(204,201,211))
    pixels=np.array(image);depth=np.full((height,width),np.inf)
    for vv,points,rgb in polys:
        p=np.array(points)
        for ids in [(0,1,2),(0,2,3)]:
            tri=p[list(ids)];zz=vv[list(ids),2]
            xmin=max(0,int(np.floor(tri[:,0].min())));xmax=min(width-1,int(np.ceil(tri[:,0].max())))
            ymin=max(0,int(np.floor(tri[:,1].min())));ymax=min(height-1,int(np.ceil(tri[:,1].max())))
            if xmin>xmax or ymin>ymax:continue
            xx,yy=np.meshgrid(np.arange(xmin,xmax+1)+.5,np.arange(ymin,ymax+1)+.5)
            (x0,y0),(x1,y1),(x2,y2)=tri
            den=(y1-y2)*(x0-x2)+(x2-x1)*(y0-y2)
            if abs(den)<1e-9:continue
            a=((y1-y2)*(xx-x2)+(x2-x1)*(yy-y2))/den
            b=((y2-y0)*(xx-x2)+(x0-x2)*(yy-y2))/den;c=1-a-b
            z=a*zz[0]+b*zz[1]+c*zz[2];region=depth[ymin:ymax+1,xmin:xmax+1]
            mask=(a>=-1e-7)&(b>=-1e-7)&(c>=-1e-7)&(z<region)
            region[mask]=z[mask];pixels[ymin:ymax+1,xmin:xmax+1][mask]=rgb
    return Image.fromarray(pixels),vertices
