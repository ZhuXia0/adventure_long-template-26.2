"""Build a square-ended Pan Ku Box. Four upper + four lower trapezoids, not eight around."""
from pathlib import Path
import json,uuid,math,base64,io
from PIL import Image,ImageDraw,ImageFont
R=Path.cwd();A=R/'src/main/resources/assets/adventure_long';C=R/'src/client/java/com/adventure_long/client'
def wr(p,s):p.parent.mkdir(parents=True,exist_ok=True);p.write_text(s,encoding='utf-8')
def js(p,o):wr(p,json.dumps(o,ensure_ascii=False,indent=2)+'\n')
def uid():return str(uuid.uuid4())
# Source atlas is separate from the packed native Java box-UV atlas.
N=512;tex=Image.new('RGB',(N,N),'#141b36');draw=ImageDraw.Draw(tex)
bits=[(1,1,1),(1,1,0),(1,0,1),(1,0,0),(0,1,1),(0,1,0),(0,0,1),(0,0,0)]
def trigram(cx,cy,b,sz=1):
 for i,whole in enumerate(b):
  yy=cy+(i-1)*10*sz
  if whole:draw.rectangle((cx-18*sz,yy,cx+18*sz,yy+3*sz),fill='#84cd62')
  else:
   draw.rectangle((cx-18*sz,yy,cx-5*sz,yy+3*sz),fill='#84cd62')
   draw.rectangle((cx+5*sz,yy,cx+18*sz,yy+3*sz),fill='#84cd62')
# Four continuous side designs, shared across matching upper/lower halves.
for k in range(4):
 x=k*128
 draw.rectangle((x,0,x+127,127),fill='#182447')
 draw.line((x+2,0,x+2,127),fill='#bdab55',width=2)
 draw.line((x+125,0,x+125,127),fill='#bdab55',width=2)
 draw.line((x,2,x+127,2),fill='#e5cb60',width=3)
 draw.line((x,125,x+127,125),fill='#e5cb60',width=3)
 draw.polygon([(x+64,30),(x+75,47),(x+96,57),(x+108,64),(x+91,74),(x+76,82),(x+64,98),(x+52,82),(x+35,74),(x+20,64),(x+36,55),(x+52,47)],fill='#e8d658')
 draw.line((x+64,30,x+64,98),fill='#12172b',width=2)
 draw.line((x+16,64,x+111,64),fill='#11182d',width=2)
 for yy in (14,113):
  draw.polygon([(x+64,yy-5),(x+69,yy),(x+64,yy+5),(x+59,yy)],fill='#c63d3a')
 draw.line((x+64,0,x+64,127),fill='#11182d',width=1)
# Both ends are solid SQUARES with four symbols each. The octagonal cap is gone.
for ox,ids in [(0,[0,2,5,7]),(256,[1,3,4,6])]:
 draw.rectangle((ox,256,ox+255,511),fill='#152b35')
 draw.rectangle((ox+3,259,ox+252,508),outline='#d3bc55',width=5)
 draw.line((ox+128,263,ox+128,504),fill='#8d874b',width=2)
 draw.line((ox+7,384,ox+248,384),fill='#8d874b',width=2)
 for (dx,dy),i in zip([(64,320),(192,320),(64,448),(192,448)],ids):trigram(ox+dx,dy,bits[i],2)
 draw.rectangle((ox+116,372,ox+140,396),fill='#40894b',outline='#d6c66c',width=2)
draw.rectangle((0,144,511,159),fill='#c4ac52')
draw.rectangle((0,176,511,191),fill='#10182c')
texdir=A/'textures/block';texdir.mkdir(parents=True,exist_ok=True);tex.save(texdir/'panku_box_source.png')
doc={'meta':{'format':'modded_entity','format_version':'4.10','model_format':'modded_entity','box_uv':False},
 'name':'panku_box_square_ends','model_identifier':'adventure_long:panku_box','visible_box':[2,2,0],
 'resolution':{'width':512,'height':512},'elements':[],'outliner':[],'textures':[],'animations':[]}
lookup={}
def group(name,origin,rotation,parent=None):
 g={'name':name,'origin':origin,'rotation':rotation,'uuid':uid(),'children':[],'export':True,'is_open':True,'mirror_uv':False}
 (doc['outliner'] if parent is None else parent['children']).append(g);return g
def cube(name,a,b,faces,parent,uv=(0,0)):
 e={'name':name,'type':'cube','uuid':uid(),'from':a,'to':b,'origin':[0,8,0],'rotation':[0,0,0],
    'uv_offset':list(uv),'box_uv':False,'autouv':0,'inflate':0,'rescale':False,'faces':faces}
 doc['elements'].append(e);lookup[e['uuid']]=e;parent['children'].append(e['uuid']);return e
def face(u1,v1,u2,v2):return {'uv':[u1,v1,u2,v2],'texture':0}
def allfaces(rect):return {f:face(*rect) for f in ['north','south','east','west','up','down']}
upper=group('upper_ring',[0,8,0],[0,0,0]);lower=group('lower_ring',[0,8,0],[0,0,0])
MID=5.4;H=6;TILT=25;D=H/math.cos(math.radians(TILT));END=MID-H*math.tan(math.radians(TILT));SLICES=32
# Modded Entity supports cuboids rather than arbitrary trapezoid meshes.
# Closely fitted, thin strips are under a fifth of a model unit each, forming each trapezoid.
# All coordinates are global editor coordinates; bone transforms are applied once by the hierarchy.
for half,parent,tilt in [('upper',upper,-TILT),('lower',lower,TILT)]:
 for side in range(4):
  radial=group(half+'_side_'+str(side),[0,8,0],[0,90*side,0],parent)
  slope=group(half+'_slope_'+str(side),[0,8,MID],[tilt,0,0],radial)
  for j in range(SLICES):
   t0=j/SLICES;t1=(j+1)/SLICES
   # Expand a strip by 1/1000 unit to prevent raster cracks; never add visible gold cuboid seams.
   if half=='upper':
    lo=8+D*t0;hi=8+D*t1+.001;rad=MID-(MID-END)*(t0+t1)/2
    v0=64*(1-t1);v1=64*(1-t0)
   else:
    lo=8-D*t1-.001;hi=8-D*t0;rad=MID-(MID-END)*(t0+t1)/2
    v0=64+64*t0;v1=64+64*t1
   u0=side*128+64-rad/MID*62;u1=side*128+64+rad/MID*62
   rect=[u0,v0,u1,v1]
   cube(half+'_panel_'+str(side)+'_'+str(j),[-rad,lo,MID-.028],[rad,hi,MID+.028],allfaces(rect),slope,(int(u0),int(v0)))
# Flat square end caps with full-cap UVs and fine edge bands.
for name,y,ox,parent in [('top_cap',14,0,upper),('bottom_cap',1.8,256,lower)]:
 g=group(name,[0,y,0],[0,0,0],parent)
 fs=allfaces([0,144,64,158])
 fs['up']=face(ox,256,ox+256,512);fs['down']=face(ox,256,ox+256,512)
 cube(name,[-END,y,-END],[END,y+.2,END],fs,g,(ox,256))
# A fine dark waist line reads as a rotatable division; no protruding slabs.
for name,parent,yy in [('upper_waist',upper,7.99),('lower_waist',lower,7.94)]:
 g=group(name,[0,8,0],[0,0,0],parent)
 cube(name,[-MID,yy,-MID],[MID,yy+.035,MID],allfaces([0,176,128,190]),g,(0,176))
buf=io.BytesIO();tex.save(buf,format='PNG')
doc['textures']=[{'path':'','name':'panku_box_source.png','folder':'block','namespace':'adventure_long','id':'0',
 'width':512,'height':512,'uv_width':512,'uv_height':512,'mode':'bitmap','uuid':uid(),'source':'data:image/png;base64,'+base64.b64encode(buf.getvalue()).decode()}]
js(R/'docs/panku_box.bbmodel',doc)
# Native Java export: pack each cube's explicit six faces into its own conventional box UV island.
# Scale model coordinates 16x and apply 1/16 at render, retaining 16 pixels per model unit.
# This keeps Java rendering faithful to the per-face Blockbench UVs, including all four cap glyphs.
SCALE=16;ATLAS=2048
atlas=Image.new('RGB',(ATLAS,ATLAS),'#10182d');shelfX=2;shelfY=2;shelfH=0
def sample(rect,w,h):
 a,b,c,d=rect;flipx=c<a;flipy=d<b
 tile=tex.crop((min(a,c),min(b,d),max(a,c),max(b,d))).resize((max(1,w),max(1,h)),Image.Resampling.NEAREST)
 if flipx:tile=tile.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
 if flipy:tile=tile.transpose(Image.Transpose.FLIP_TOP_BOTTOM)
 return tile
def pack(e):
 global shelfX,shelfY,shelfH
 a=e['from'];b=e['to'];w=(b[0]-a[0])*SCALE;h=(b[1]-a[1])*SCALE;d=(b[2]-a[2])*SCALE
 cw=math.ceil(2*w+2*d)+4;ch=math.ceil(h+2*d)+4
 if shelfX+cw>=ATLAS:shelfX=2;shelfY+=shelfH+2;shelfH=0
 if shelfY+ch>=ATLAS:raise RuntimeError('Packed atlas overflow')
 u,v=shelfX,shelfY;shelfX+=cw+2;shelfH=max(shelfH,ch)
 uv={'north':(u+d,v+d,u+d+w,v+d+h),'east':(u+d+w,v+d,u+2*d+w,v+d+h),
 'south':(u+2*d+w,v+d,u+2*d+2*w,v+d+h),'west':(u,v+d,u+d,v+d+h),
 'up':(u+d,v,u+d+w,v+d),'down':(u+d+w,v+d,u+d+2*w,v)}
 # Correct Java conventional boxUV: down occupies the second horizontal rectangle in the lid strip.
 uv['down']=(u+d+w,v,u+d+2*w,v+d)
 for f,rect in uv.items():
  x0,y0,x1,y1=rect
  ix,iy=int(math.floor(min(x0,x1))),int(math.floor(min(y0,y1)))
  ex,ey=int(math.ceil(max(x0,x1))),int(math.ceil(max(y0,y1)))
  patch=sample(e['faces'][f]['uv'],ex-ix,ey-iy)
  atlas.paste(patch,(ix,iy))
 return u,v
nativeUV={e['uuid']:pack(e) for e in doc['elements']}
atlas.save(texdir/'panku_box.png')
lines=['package com.adventure_long.client;','import net.minecraft.client.model.geom.PartPose;','import net.minecraft.client.model.geom.builders.*;',
 '/** Generated from square-ended docs/panku_box.bbmodel with per-face UV baking. */','public final class PankuBoxModel {',
 '    public static LayerDefinition createLayer(){','        MeshDefinition mesh=new MeshDefinition();','        PartDefinition root=mesh.getRoot();']
counter=0
def f(v):return f'{v:.6f}F'
def jgroup(g,parent,po):
 global counter
 counter+=1;var='p'+str(counter);o=g['origin'];r=g['rotation']
 xyz=[(o[0]-po[0])*SCALE,-(o[1]-po[1])*SCALE,(o[2]-po[2])*SCALE]
 lines.append(f'        PartDefinition {var}={parent}.addOrReplaceChild("{g["name"]}",CubeListBuilder.create(),PartPose.offsetAndRotation({f(xyz[0])},{f(xyz[1])},{f(xyz[2])},{f(-math.radians(r[0]))},{f(-math.radians(r[1]))},{f(math.radians(r[2]))}));')
 for c in g['children']:
  if isinstance(c,dict):jgroup(c,var,o)
  else:
   e=lookup[c];a=e['from'];b=e['to'];u,v=nativeUV[c]
   vals=[(a[0]-o[0])*SCALE,-(b[1]-o[1])*SCALE,(a[2]-o[2])*SCALE,(b[0]-a[0])*SCALE,(b[1]-a[1])*SCALE,(b[2]-a[2])*SCALE]
   lines.append(f'        {var}.addOrReplaceChild("{e["name"]}",CubeListBuilder.create().texOffs({u},{v}).addBox('+','.join(f(vv) for vv in vals)+'),PartPose.ZERO);')
for g in doc['outliner']:jgroup(g,'root',[0,0,0])
lines+=['        return LayerDefinition.create(mesh,2048,2048);','    }','}']
wr(C/'PankuBoxModel.java','\n'.join(lines)+'\n')
# Vanilla item model: tightly fitted square cross-sections, square end faces and the same per-face source UVs.
els=[]
for k in range(48):
 y0=2+k/4;y1=y0+.25
 yy=(y0+y1)/2
 rad=MID-(MID-END)*abs(yy-8)/6
 fs={}
 for faceName,side in [('north',0),('east',1),('south',2),('west',3)]:
  vv0=(14-y1)/12*128;vv1=(14-y0)/12*128
  fs[faceName]={'texture':'#source','uv':[(side*128+64-rad/MID*62)/32,vv0/32,(side*128+64+rad/MID*62)/32,vv1/32]}
 fs['up']={'texture':'#source','uv':[0,8,8,16]};fs['down']={'texture':'#source','uv':[8,8,16,16]}
 els.append({'from':[8-rad,y0,8-rad],'to':[8+rad,y1,8+rad],'faces':fs})
js(A/'models/item/panku_box.json',{'textures':{'source':'adventure_long:block/panku_box_source','particle':'adventure_long:block/panku_box_source'},'elements':els,
 'display':{'gui':{'rotation':[25,35,0],'scale':[1.1,1.1,1.1]},'ground':{'translation':[0,2,0],'scale':[.5,.5,.5]},
 'firstperson_righthand':{'rotation':[0,30,0],'scale':[.7,.7,.7]},'thirdperson_righthand':{'rotation':[0,90,0],'scale':[.6,.6,.6]}}})
# Render a textured software preview from exactly the same nested source transforms.
def mul(a,b):return [[sum(a[i][k]*b[k][j] for k in range(4)) for j in range(4)] for i in range(4)]
def tr(x,y,z):return [[1,0,0,x],[0,1,0,y],[0,0,1,z],[0,0,0,1]]
def rotation(v):
 x,y,z=[math.radians(t) for t in v]
 rx=[[1,0,0,0],[0,math.cos(x),-math.sin(x),0],[0,math.sin(x),math.cos(x),0],[0,0,0,1]]
 ry=[[math.cos(y),0,math.sin(y),0],[0,1,0,0],[-math.sin(y),0,math.cos(y),0],[0,0,0,1]]
 rz=[[math.cos(z),-math.sin(z),0,0],[math.sin(z),math.cos(z),0,0],[0,0,1,0],[0,0,0,1]]
 return mul(rz,mul(ry,rx))
def pos(m,p):return [sum(m[i][j]*[*p,1][j] for j in range(4)) for i in range(3)]
allquads=[];cameraRot=rotation([18,-32,0])
def walk(g,m):
 o=g['origin'];m=mul(m,mul(tr(*o),mul(rotation(g['rotation']),tr(*[-q for q in o]))))
 for child in g['children']:
  if isinstance(child,dict):walk(child,m)
  else:
   e=lookup[child];a=e['from'];b=e['to']
   vv=[pos(cameraRot,pos(m,p)) for p in [(a[0],a[1],a[2]),(b[0],a[1],a[2]),(b[0],b[1],a[2]),(a[0],b[1],a[2]),(a[0],a[1],b[2]),(b[0],a[1],b[2]),(b[0],b[1],b[2]),(a[0],b[1],b[2])]]
   for faceName,ids in [('north',[1,0,3,2]),('south',[4,5,6,7]),('west',[0,4,7,3]),('east',[5,1,2,6]),('up',[3,7,6,2]),('down',[0,1,5,4])]:
    vs=[vv[i] for i in ids];allquads.append((sum(q[2] for q in vs)/4,vs,e['faces'][faceName]['uv']))
walkM=tr(0,0,0)
for g in doc['outliner']:walk(g,walkM)
preview=Image.new('RGB',(960,720),'#282c32')
# Textured affine mapping of each visible face, painter sorted; planar parallelograms allow exact affine UV.
for depth,vs,uv in sorted(allquads,key=lambda q:q[0]):
 xy=[(430+q[0]*29,590-q[1]*29) for q in vs]
 # Back-facing quads can be skipped after projection.
 area=sum(xy[i][0]*xy[(i+1)%4][1]-xy[(i+1)%4][0]*xy[i][1] for i in range(4))
 if area>=0:continue
 u0,v0,u1,v1=uv
 tile=sample(uv,128,128).convert('RGBA')
 p0,p1,p2,p3=xy
 ax=(p1[0]-p0[0])/128;ay=(p1[1]-p0[1])/128
 bx=(p3[0]-p0[0])/128;by=(p3[1]-p0[1])/128
 det=ax*by-ay*bx
 if abs(det)<1e-8:continue
 ia,ib=by/det,-bx/det;id_,ie=-ay/det,ax/det
 coeff=(ia,ib,-ia*p0[0]-ib*p0[1],id_,ie,-id_*p0[0]-ie*p0[1])
 mapped=tile.transform(preview.size,Image.Transform.AFFINE,coeff,Image.Resampling.BILINEAR)
 mask=Image.new('L',preview.size);ImageDraw.Draw(mask).polygon(xy,fill=255)
 preview.paste(mapped.convert('RGB'),(0,0),mask)
pd=ImageDraw.Draw(preview)
font=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',23)
pd.text((28,20),'潘库宝盒：正方形上下底 / 上四面＋下四面',font=font,fill='#e2d6b0')
pd.text((28,55),'按实际骨骼与贴图绘制的模型预览，非游戏截图',font=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',16),fill='#b7babc')
# Flat cap inset proves four glyphs per square end.
preview.paste(tex.crop((0,256,256,512)).resize((170,170),Image.Resampling.NEAREST),(755,130))
preview.paste(tex.crop((256,256,512,512)).resize((170,170),Image.Resampling.NEAREST),(755,365))
pd.text((785,310),'正方形上底',font=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',17),fill='#dccb8e')
pd.text((785,545),'正方形下底',font=ImageFont.truetype('C:/Windows/Fonts/msyh.ttc',17),fill='#dccb8e')
preview.save(R/'docs/panku_box_model_preview.png')
# Geometric invariants and editor compatibility checks.
assert all(e['type']=='cube' and 'uv_offset' in e for e in doc['elements'])
assert len([g for top in doc['outliner'] for g in top['children'] if isinstance(g,dict) and '_side_' in g['name']])==8
for cap in ('top_cap','bottom_cap'):
 e=next(e for e in doc['elements'] if e['name']==cap)
 assert abs((e['to'][0]-e['from'][0])-(e['to'][2]-e['from'][2]))<1e-6
assert .4<END/MID<.6
js(R/'docs/panku_model_validation.json',{'end_shape':'square','sides':{'upper':4,'lower':4},'end_trigrams':{'top':4,'bottom':4},
 'mid_width':MID*2,'end_width':END*2,'slope_degrees':TILT,'cubes':len(doc['elements']),'native_atlas':[2048,2048]})
print('Square-ended model rebuilt:',len(doc['elements']),'cubes, eight sloping face groups, four symbols per end.')

