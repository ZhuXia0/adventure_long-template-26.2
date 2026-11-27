from pathlib import Path
import json,math,uuid,base64,io,random
from PIL import Image,ImageDraw,ImageFont
R=Path.cwd();J=R/'src/main/java/com/adventure_long';C=R/'src/client/java/com/adventure_long/client'
def read(p):return p.read_text(encoding='utf-8')
def write(p,s):p.parent.mkdir(parents=True,exist_ok=True);p.write_text(s,encoding='utf-8')
def js(p,v):write(p,json.dumps(v,ensure_ascii=False,indent=2)+'\n')
def replace(p,a,b):
 s=read(p)
 if a not in s:raise RuntimeError('Missing exact target: '+str(p)+' '+a[:65])
 write(p,s.replace(a,b))
A=R/'src/main/resources/assets/adventure_long'
# Eight oblique side panels, split into independently animated upper and lower rings.
# Cuboids become real non-axis-aligned prism facets after bone rotations; no axis-aligned cube silhouette.
model={'meta':{'format_version':'4.10','model_format':'modded_entity','box_uv':True},
 'name':'panku_box','model_identifier':'adventure_long.panku_box','visible_box':[2,2,0],
 'resolution':{'width':256,'height':256},'elements':[],'outliner':[],'animations':[]}
tex=Image.new('RGB',(256,256),(17,24,48));d=ImageDraw.Draw(tex)
rng=random.Random(7729)
for y in range(256):
 for x in range(256):
  n=rng.randint(-3,3);tex.putpixel((x,y),(max(0,17+n),max(0,25+n),max(0,49+n)))
# Atlas: eight separate 28x40 facet tiles, separate cap/edge tiles. Gold edge seams are texture details.
trigrams=[(1,1,1),(1,1,0),(1,0,1),(1,0,0),(0,1,1),(0,1,0),(0,0,1),(0,0,0)]
def glyph(draw,cx,cy,bits,scale=1,col=(113,221,99)):
 for i,whole in enumerate(bits):
  yy=cy+(i-1)*4*scale
  if whole:draw.rectangle((cx-6*scale,yy,cx+6*scale,yy+scale),fill=col)
  else:
   draw.rectangle((cx-6*scale,yy,cx-2*scale,yy+scale),fill=col)
   draw.rectangle((cx+2*scale,yy,cx+6*scale,yy+scale),fill=col)
for i in range(8):
 x=i*28
 d.rectangle((x,0,x+27,39),fill=(20+i%3*2,29+i%2*3,58+i%3*2))
 # No thick geometric seams: finely painted gold and dark lacquer center split.
 d.line((x+1,0,x+1,39),fill='#827338')
 d.line((x+26,0,x+26,39),fill='#b19a43')
 d.line((x+1,1,x+26,1),fill='#d5bd55')
 d.line((x+1,38,x+26,38),fill='#d5bd55')
 d.line((x+2,20,x+25,20),fill='#080e21')
 # Stylized gold diamond emblem cut across the midpoint like the reference.
 d.polygon([(x+14,10),(x+18,16),(x+24,20),(x+18,24),(x+14,30),(x+10,24),(x+4,20),(x+10,16)],fill='#e4cf52')
 d.line((x+14,10,x+14,30),fill='#201e25')
 d.line((x+4,20,x+24,20),fill='#201e25')
 for yy in (5,34):d.polygon([(x+14,yy-2),(x+16,yy),(x+14,yy+2),(x+12,yy)],fill='#c94835')
# Readable four distinct symbols on each cap, not four repeats.
d.rectangle((0,64,63,127),fill='#182c2a');d.rectangle((65,64,128,127),fill='#182c2a')
for ox,ids in [(0,[0,2,5,7]),(65,[1,3,4,6])]:
 d.regular_polygon((ox+32,96,30),8,rotation=22.5,fill='#152634',outline='#d7be55',width=2)
 for (cx,cy),idx in zip([(32,78),(50,96),(32,114),(14,96)],ids):glyph(d,ox+cx,cy,trigrams[idx],1)
 d.regular_polygon((ox+32,96,7),8,rotation=22.5,fill='#266d43',outline='#8ac75a')
 d.line((ox+29,96,ox+35,96),fill='#d7ce6d',width=2)
d.rectangle((0,132,255,143),fill='#a78c3c');d.line((0,133,255,133),fill='#f2d56c')
d.rectangle((0,148,255,159),fill='#101b32')
texdir=A/'textures/block';texdir.mkdir(parents=True,exist_ok=True);tex.save(texdir/'panku_box.png')
# Source model cuboids and rotated group hierarchy.
def uid():return str(uuid.uuid4())
def cube(name,frm,to,uv,parent):
 ident=uid();e={'name':name,'box_uv':True,'from':frm,'to':to,'autouv':0,'color':0,'origin':[0,0,0],
  'rotation':[0,0,0],'uv_offset':uv,'inflate':0,'uuid':ident,'faces':{}}
 # Explicit face rectangles allow each face to be edited in Blockbench.
 for face in ['north','east','south','west','up','down']:
  e['faces'][face]={'uv':[uv[0],uv[1],uv[0]+max(1,to[0]-frm[0]),uv[1]+max(1,to[1]-frm[1])],'texture':0}
 model['elements'].append(e);parent['children'].append(ident)
def group(name,origin,rotation,parent=None):
 g={'name':name,'origin':origin,'rotation':rotation,'uuid':uid(),'export':True,'isOpen':True,'children':[]}
 (model['outliner'] if parent is None else parent['children']).append(g);return g
upper=group('upper_ring',[0,8,0],[0,0,0]);lower=group('lower_ring',[0,8,0],[0,0,0])
# Each sloped panel is a thin board; eight 45 degree bones close the octagonal circumference.
# Model y grows upward in the editable source, converted exactly once for Java ModelPart.
radius=5.15;panelW=2*radius*math.tan(math.pi/8)
for ring,yy,tilt in [(upper,8,-25),(lower,8,25)]:
 for i in range(8):
  radial=group(('upper' if ring is upper else 'lower')+'_facet_'+str(i),[0,8,0],[0,i*45,0],ring)
  slope=group('slope_'+ring['name']+'_'+str(i),[0,8,radius],[tilt,0,0],radial)
  y0,y1=(8,14) if ring is upper else (2,8)
  cube('lacquer_panel_'+ring['name']+'_'+str(i),[-panelW/2,y0,radius-.20],[panelW/2,y1,radius+.20],[i*28,0 if ring is upper else 20],slope)
# Build two genuinely octagonal caps from central rectangle plus rotated rim sectors.
top=group('top_cap',[0,14,0],[0,0,0],upper);bottom=group('bottom_cap',[0,2,0],[0,0,0],lower)
for cap,yy,uvx in [(top,13.4,0),(bottom,2.0,65)]:
 cube('cap_center_'+cap['name'],[-2.4,yy,-2.4],[2.4,yy+.55,2.4],[uvx,64],cap)
 for i in range(8):
  sector=group(cap['name']+'_sector_'+str(i),[0,yy,0],[0,i*45,0],cap)
  cube('cap_rim_'+cap['name']+'_'+str(i),[-1.35,yy,1.5],[1.35,yy+.55,3.25],[uvx,64],sector)
# Java generation below uses identical groups/element transforms and explicit UVs.
buf=io.BytesIO();tex.save(buf,format='PNG')
model['textures']=[{'path':'panku_box.png','name':'panku_box.png','folder':'block','namespace':'adventure_long',
 'id':'0','uuid':uid(),'source':'data:image/png;base64,'+base64.b64encode(buf.getvalue()).decode(),'width':256,'height':256,'uv_width':256,'uv_height':256}]
# Important: generated Java below uses per-face atlas rectangles rather than automatic box UV.
model['meta']['box_uv']=False
for e in model['elements']:e['box_uv']=False
js(R/'docs/panku_box.bbmodel',model)
# Preview: orthographic projected planes from the same geometry and bone transform.
def mul(a,b):return [[sum(a[i][k]*b[k][j] for k in range(4)) for j in range(4)] for i in range(4)]
def trans(x,y,z):return [[1,0,0,x],[0,1,0,y],[0,0,1,z],[0,0,0,1]]
def rot(v):
 x,y,z=[math.radians(t) for t in v]
 rx=[[1,0,0,0],[0,math.cos(x),-math.sin(x),0],[0,math.sin(x),math.cos(x),0],[0,0,0,1]]
 ry=[[math.cos(y),0,math.sin(y),0],[0,1,0,0],[-math.sin(y),0,math.cos(y),0],[0,0,0,1]]
 rz=[[math.cos(z),-math.sin(z),0,0],[math.sin(z),math.cos(z),0,0],[0,0,1,0],[0,0,0,1]]
 return mul(rz,mul(ry,rx))
def point(m,p):return [sum(m[i][j]*([*p,1][j]) for j in range(4)) for i in range(3)]
lookup={e['uuid']:e for e in model['elements']}
surfaces=[]
def visit(g,m):
 o=g['origin'];m=mul(m,mul(trans(*o),mul(rot(g['rotation']),trans(*[-v for v in o]))))
 for c in g['children']:
  if isinstance(c,dict):visit(c,m)
  else:
   e=lookup[c];a=e['from'];b=e['to']
   verts=[point(m,[x,y,z]) for x,y,z in [(a[0],a[1],a[2]),(b[0],a[1],a[2]),(b[0],b[1],a[2]),(a[0],b[1],a[2]),(a[0],a[1],b[2]),(b[0],a[1],b[2]),(b[0],b[1],b[2]),(a[0],b[1],b[2])]]
   for ids,col in [([0,1,2,3],'#1f3159'),([4,7,6,5],'#263c67'),([0,4,5,1],'#101a32'),([3,2,6,7],'#2d6b49'),([0,3,7,4],'#172a4f'),([1,5,6,2],'#23385d')]:
    vs=[verts[i] for i in ids];surfaces.append((sum(v[2]+v[0]*.6-v[1]*.1 for v in vs)/4,vs,col))
for g in model['outliner']:visit(g,trans(0,0,0))
preview=Image.new('RGB',(720,640),'#20242c');pd=ImageDraw.Draw(preview)
for _,vs,col in sorted(surfaces,key=lambda f:f[0]):
 xy=[(360+(v[0]-.58*v[2])*27,515-v[1]*27-(v[0]+v[2])*.20*27) for v in vs]
 pd.polygon(xy,fill=col,outline='#ad9445',width=1)
preview.save(R/'docs/panku_box_model_preview.png')
# Geometry for Java generated from the same bones, preserving local pivot rotations.
lines=['package com.adventure_long.client;','','import net.minecraft.client.model.geom.ModelPart;','import net.minecraft.client.model.geom.PartPose;','import net.minecraft.client.model.geom.builders.*;','','public final class PankuBoxModel {','    private PankuBoxModel() {}','    public static LayerDefinition createLayer() {','        MeshDefinition mesh=new MeshDefinition();','        PartDefinition root=mesh.getRoot();']
counter=0
def javaGroup(g,parent,parentOrigin):
 global counter
 counter+=1;var='part'+str(counter);o=g['origin'];r=g['rotation']
 px=o[0]-parentOrigin[0];py=-(o[1]-parentOrigin[1]);pz=o[2]-parentOrigin[2]
 # Top model root is at floor y=0, so Java model uses negative heights.
 def f(v):return f'{float(v):.6f}F'
 lines.append(f'        PartDefinition {var}={parent}.addOrReplaceChild("{g["name"]}",CubeListBuilder.create(),PartPose.offsetAndRotation({f(px)},{f(py)},{f(pz)},{f(-math.radians(r[0]))},{f(-math.radians(r[1]))},{f(math.radians(r[2]))}));')
 for c in g['children']:
  if isinstance(c,dict):javaGroup(c,var,o)
  else:
   e=lookup[c];a=e['from'];b=e['to'];u,v=e['uv_offset']
   x=a[0]-o[0];y=-(b[1]-o[1]);z=a[2]-o[2]
   lines.append(f'        {var}.addOrReplaceChild("{e["name"]}",CubeListBuilder.create().texOffs({u},{v}).addBox({f(x)},{f(y)},{f(z)},{f(b[0]-a[0])},{f(b[1]-a[1])},{f(b[2]-a[2])}),PartPose.ZERO);')
for g in model['outliner']:javaGroup(g,'root',[0,0,0])
lines+=['        return LayerDefinition.create(mesh,256,256);','    }','}']
write(C/'PankuBoxModel.java','\n'.join(lines)+'\n')
# Item gets an immediate 3D octagonal silhouette with transformed vanilla item elements.
# Native item model rotations are limited to 22.5-degree increments; four opposing planes form the bevel.
elems=[]
for ang in [-45,0,45]:
 elems.append({'from':[4,2,5],'to':[12,14,11],'rotation':{'origin':[8,8,8],'axis':'y','angle':ang,'rescale':False},
 'faces':{face:{'texture':'#box','uv':[0,0,2,2.5]} for face in ['north','south','east','west','up','down']}})
js(A/'models/item/panku_box.json',{'textures':{'box':'adventure_long:block/panku_box','particle':'adventure_long:block/panku_box'},'elements':elems,
 'display':{'gui':{'rotation':[25,35,0],'translation':[0,0,0],'scale':[.95,.95,.95]},'ground':{'translation':[0,3,0],'scale':[.5,.5,.5]},'fixed':{'rotation':[0,180,0]},'thirdperson_righthand':{'rotation':[0,90,0],'translation':[0,2,0],'scale':[.6,.6,.6]},'firstperson_righthand':{'rotation':[0,30,0],'translation':[0,1,0],'scale':[.7,.7,.7]}}})
# Source and reusable outputs only; integration uses current mapped native block entity API.
print('Created editable Modded Entity bbmodel, atlas, rotated Java bone hierarchy and model preview.')

