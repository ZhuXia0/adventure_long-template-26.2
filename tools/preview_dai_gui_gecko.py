"""Offline pose QA for the exported rig; does not simulate Minecraft lighting/physics."""
import json
import math
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw
from build_dai_gui_model import _basis, _dot, _paste_quad, _font

ROOT=Path(__file__).resolve().parents[1]
ASSETS=ROOT/'src/main/resources/assets/adventure_long'
GEO=json.loads((ASSETS/'geckolib/models/entity/dai_gui.geo.json').read_text())['minecraft:geometry'][0]
ANIMS=json.loads((ASSETS/'geckolib/animations/entity/dai_gui.animation.json').read_text())['animations']
ATLAS=Image.open(ASSETS/'textures/entity/dai_gui.png')


def value(keys,time,default):
    if keys is None: return default
    if isinstance(keys,list): return keys
    rows=sorted((float(t),v) for t,v in keys.items())
    before=rows[0]
    after=rows[-1]
    for row in rows:
        if row[0]<=time: before=row
        if row[0]>=time:
            after=row
            break
    a,b=before[1],after[1]
    easing=b.get('easing','linear') if isinstance(b,dict) else 'linear'
    a=a['vector'] if isinstance(a,dict) else a
    b=b['vector'] if isinstance(b,dict) else b
    weight=0 if after[0]==before[0] else max(0,min(1,(time-before[0])/(after[0]-before[0])))
    if easing=='easeInOutSine': weight=(1-math.cos(math.pi*weight))/2
    return [x+(y-x)*weight for x,y in zip(a,b)]


def translate(v):
    m=np.eye(4);m[:3,3]=v;return m


def matrices(animation,time):
    bones=animation['bones'];result={}
    for b in GEO['bones']:
        name=b['name'];track=bones.get(name,{})
        r=value(track.get('rotation'),time,[0,0,0])
        p=value(track.get('position'),time,[0,0,0])
        s=value(track.get('scale'),time,[1,1,1])
        # Convert back to Blockbench's right-handed coordinates for offline viewing.
        pivot=np.array([-b['pivot'][0],b['pivot'][1],b['pivot'][2]])
        x,y,z=map(math.radians,[-r[0],-r[1],r[2]])
        rx=np.array([[1,0,0],[0,math.cos(x),-math.sin(x)],[0,math.sin(x),math.cos(x)]])
        ry=np.array([[math.cos(y),0,math.sin(y)],[0,1,0],[-math.sin(y),0,math.cos(y)]])
        rz=np.array([[math.cos(z),-math.sin(z),0],[math.sin(z),math.cos(z),0],[0,0,1]])
        m=np.eye(4);m[:3,:3]=rz@ry@rx@np.diag(s)
        parent=result.get(b.get('parent'),np.eye(4))
        result[name]=parent@translate(pivot+np.array(p))@m@translate(-pivot)
        assert np.isfinite(result[name]).all(), (name,time)
    return result


def frame(name,tick,size=(430,460)):
    a=ANIMS['animation.dai_gui.'+name]
    time=max(0,tick-(0 if a['loop'] else 2))/20
    transforms=matrices(a,time)
    img=Image.new('RGB',size,(238,232,216));draw=ImageDraw.Draw(img)
    cam,right,up=_basis((0.65,0.18,-1))
    scale=3.7 if size[0]>400 else 3
    cx,cy=size[0]/2,size[1]-45
    project=lambda p:(cx+scale*_dot(p,right),cy-scale*_dot(p,up))
    draw.ellipse((cx-95,cy-10,cx+95,cy+20),fill=(208,199,178))
    faces=[]
    for b in GEO['bones']:
        m=transforms[b['name']]
        if abs(np.linalg.det(m[:3,:3]))<1e-5: continue
        for c in b.get('cubes',[]):
            ox,oy,oz=c['origin'];w,h,d=c['size']
            x0,x1=-ox-w,-ox;y0,y1=oy,oy+h;z0,z1=oz,oz+d
            quads={
                'north':[(x0,y1,z0),(x1,y1,z0),(x1,y0,z0),(x0,y0,z0)],
                'south':[(x1,y1,z1),(x0,y1,z1),(x0,y0,z1),(x1,y0,z1)],
                'west':[(x0,y1,z1),(x0,y1,z0),(x0,y0,z0),(x0,y0,z1)],
                'east':[(x1,y1,z0),(x1,y1,z1),(x1,y0,z1),(x1,y0,z0)],
                'up':[(x0,y1,z0),(x1,y1,z0),(x1,y1,z1),(x0,y1,z1)],
                'down':[(x0,y0,z0),(x0,y0,z1),(x1,y0,z1),(x1,y0,z0)]}
            for face,quad in quads.items():
                pts=[(m@np.array([*p,1]))[:3] for p in quad]
                normal=np.cross(pts[1]-pts[0],pts[2]-pts[0])
                if _dot(normal,cam)<=0: continue
                depth=_dot(sum(pts)/4,cam)
                uv=c['uv'][face];u,v=uv['uv'];du,dv=uv['uv_size']
                light=0.6+0.4*max(0,_dot(normal/np.linalg.norm(normal),(-0.3,0.8,-0.5)))
                faces.append((depth,pts,(u,v,u+du,v+dv),light))
    for _,pts,uv,light in sorted(faces,key=lambda f:f[0]):
        _paste_quad(img,ATLAS,[project(p) for p in pts],uv,light)
    draw.text((15,12),f'{name} / tick {tick}',font=_font(17),fill=(50,43,34))
    return img


if __name__=='__main__':
    # Check every action frame for invalid transforms, including the hidden-bone loop.
    for name,a in ANIMS.items():
        if name.endswith('.look'): continue
        for t in range(math.ceil(a['animation_length']*20)+1): matrices(a,t/20)
    panels=[('idle',0),('walk',7),('spawn',20),('alert',7),('melee_right',7),('melee_right',12),
            ('melee_left',11),('melee_horn',13),('crack',20),('crack',24),('pillar',26),('rock',30),
            ('burrow',22),('burrow_move',8),('emerge',12),('stagger',4),('enrage',16),('death',32)]
    sheet=Image.new('RGB',(430*6,460*3),(238,232,216))
    for i,(name,t) in enumerate(panels):sheet.paste(frame(name,t),(i%6*430,i//6*460))
    sheet.save(ROOT/'docs/dai_gui_animation_poses.png')
    frames=[]
    for name,start,end in [('melee_right',0,22),('melee_left',0,20),('crack',0,42)]:
        frames.extend(frame(name,t) for t in range(start,end,2))
    frames[0].save(ROOT/'docs/dai_gui_combo.gif',save_all=True,append_images=frames[1:],duration=100,loop=0)
    print('Verified finite transforms for all action frames; rendered pose sheet and combo GIF.')
