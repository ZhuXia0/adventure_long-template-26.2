"""Draw native-resolution fan/loot assets and export a hinged GeckoLib fan."""
import base64
import io
import json
import math
from pathlib import Path
import sys
import uuid
sys.path.insert(0,'C:/Users/26283/.codex/skills/pixel-art-studio/scripts')
from pixelstudio import Sprite
from PIL import Image,ImageDraw

ROOT=Path(__file__).resolve().parents[2]
HERE=Path(__file__).resolve().parent
ASSETS=ROOT/'src/main/resources/assets/adventure_long'
TEX=ASSETS/'textures/item'
P=['#201821','#654534','#ad8555','#fff1c2','#ccb47f','#8b233d','#ce4355','#315a3d','#c28b31','#edc666','#ac88b4','#dcc0ce','#70547f','#424353','#a4c78c','#d9efc2']
def sprite(n):return Sprite(n,n,palette=P)
def save(s,name):
    s.save_png(str(TEX/(name+'.png')));s.save_png(str(HERE/(name+'-preview.png')),scale=4)
    return Image.open(TEX/(name+'.png')).convert('RGBA')

def fan():
    s=sprite(32);cx,cy=15,26
    pts=[(cx,cy)]+[(round(cx+15*math.sin(math.radians(a))),round(cy-22*math.cos(math.radians(a)))) for a in range(-65,66,5)]
    s.polygon(pts,P[0]);inner=[(cx,cy-1)]+[(round(cx+13.5*math.sin(math.radians(a))),round(cy-20.5*math.cos(math.radians(a)))) for a in range(-63,64,5)]
    s.polygon(inner,P[3]);s.polygon([(15,24),(27,16),(29,15),(15,27),(2,16),(3,15)],P[1])
    for a in range(-60,61,15):
        r=math.radians(a);x=round(cx+13*math.sin(r));y=round(cy-20*math.cos(r))
        s.line(cx,cy,x,y,P[4]);s.line(cx,cy,round(cx+6*math.sin(r)),round(cy-9*math.cos(r)),P[1])
    s.line(21,17,21,11,P[7]);s.line(21,16,24,14,P[7]);s.polygon([(20,15),(17,13),(17,15),(20,17)],P[7])
    s.polygon([(19,10),(21,8),(24,9),(25,12),(23,14),(20,13)],P[0])
    s.polygon([(20,10),(22,9),(24,11),(23,13),(20,12)],P[5]);s.line(21,10,23,11,P[6])
    s.ellipse(13,25,18,30,P[0]);s.ellipse(14,26,17,29,P[8]);s.px(15,26,P[9])
    return s

def hide():
    s=sprite(128)
    outline=[(18,19),(39,12),(59,17),(79,9),(107,22),(101,43),(115,61),(104,84),(110,103),(82,113),(62,108),(38,117),(16,102),(23,80),(11,57),(24,40)]
    s.polygon(outline,P[0]);s.polygon([(x+(3 if x<64 else -3),y+(3 if y<64 else -3)) for x,y in outline],P[12])
    s.polygon([(24,24),(43,18),(62,23),(80,16),(100,25),(95,46),(105,62),(96,83),(102,99),(81,105),(63,99),(40,108),(24,98),(30,79),(20,58),(31,41)],P[10])
    s.polygon([(27,26),(44,22),(61,26),(78,21),(94,28),(88,42),(96,58),(85,73),(65,81),(46,95),(31,90),(35,73),(26,57),(36,42)],P[11])
    for pts in [[(34,39),(46,48),(48,64),(41,80)],[(61,30),(57,46),(62,61),(60,88)],[(85,43),(77,59),(83,79),(78,96)]]:
        for a,b in zip(pts,pts[1:]):s.line(*a,*b,P[12]);s.line(a[0]+2,a[1],b[0]+2,b[1],P[10])
    for x,y in [(25,58),(35,29),(46,96),(98,59),(89,93)]:s.rect(x,y,x+3,y+3,P[12],fill=True)
    for x,y in [(35,30),(37,31),(39,32),(31,51),(32,54),(42,92),(45,93)]:s.rect(x,y,x+2,y+1,P[11],fill=True)
    return s

def core():
    s=sprite(128)
    s.polygon([(64,7),(87,19),(107,44),(111,72),(96,100),(71,119),(43,111),(20,90),(15,61),(29,29)],P[0])
    s.polygon([(64,12),(86,24),(102,45),(105,71),(92,96),(70,112),(45,104),(26,86),(22,61),(34,33)],P[12])
    s.polygon([(61,17),(81,28),(94,47),(95,67),(81,86),(59,99),(37,85),(29,60),(39,35)],P[10])
    s.polygon([(53,22),(65,20),(81,32),(82,47),(68,62),(49,62),(37,51),(39,36)],P[11])
    # Wind spiral cut into the core; red central demon eye.
    points=[]
    for i in range(140):
        t=i/139*math.pi*3.3;r=39-32*i/139
        points.append((round(64+r*math.cos(t)),round(64+r*math.sin(t))))
    for a,b in zip(points,points[1:]):
        for dx in [-1,0,1]:s.line(a[0]+dx,a[1],b[0]+dx,b[1],P[13])
    s.polygon([(50,63),(61,52),(75,58),(80,68),(66,77),(54,72)],P[5]);s.polygon([(55,62),(62,56),(74,61),(75,67),(64,72),(57,68)],P[6])
    s.rect(63,58,66,70,P[0],fill=True);s.rect(58,59,60,61,P[11],fill=True)
    s.line(38,32,48,25,P[11]);s.line(31,43,29,54,P[11]);s.line(81,98,91,87,P[12])
    return s

def rune():
    s=sprite(128)
    s.polygon([(61,6),(94,20),(114,49),(103,87),(76,119),(35,112),(14,82),(18,39)],P[0])
    s.polygon([(61,12),(89,25),(106,51),(96,83),(73,111),(40,104),(22,80),(26,42)],P[13])
    s.polygon([(61,17),(84,29),(96,51),(87,78),(69,98),(44,96),(29,77),(32,44)],P[14])
    s.polygon([(61,19),(83,32),(85,47),(70,67),(48,75),(34,69),(37,43)],P[15])
    # Xun trigram: top unbroken, middle and bottom broken.
    for y in [43,61,79]:
        s.rect(36,y+2,89,y+9,P[13],fill=True)
        if y==43:s.rect(34,y,87,y+5,P[15],fill=True)
        else:
            s.rect(34,y,54,y+5,P[15],fill=True);s.rect(67,y,87,y+5,P[15],fill=True);s.rect(55,y,66,y+9,P[14],fill=True)
    s.line(95,29,85,39,P[12]);s.line(30,89,39,85,P[12])
    return s

def dump(path,value):path.parent.mkdir(parents=True,exist_ok=True);path.write_text(json.dumps(value,ensure_ascii=False,indent=2),encoding='utf-8')
def ident(name):return str(uuid.uuid5(uuid.NAMESPACE_URL,'fan_demon_chi/'+name))

def model():
    # Native 32px atlas shared by the thin fan leaves and brown ribs.
    atlas=Image.new('RGBA',(32,32));d=ImageDraw.Draw(atlas)
    for i,col in enumerate(P):d.rectangle((i%4*8,i//4*8,i%4*8+7,i//4*8+7),fill=col)
    atlas.save(TEX/'fan_demon_chi_model.png')
    bones=[{'name':'root','pivot':[0,0,0]}]
    def box(o,sz,mat):
        uv={f:{'uv':[mat%4*8,mat//4*8],'uv_size':[8,8]} for f in ['north','south','east','west','up','down']}
        return {'origin':o,'size':sz,'uv':uv}
    bones.append({'name':'handle','parent':'root','pivot':[0,0,0],'cubes':[box([-.6,-1,-.4],[1.2,3,.8],1),box([-.45,-.8,-.5],[.9,.9,1],8)]})
    for i in range(11):
        z=(i-5)*.025
        cubes=[box([-.12,1,-.24+z],[.24,14,.48],1)]
        for j in range(10):
            y=5+j;w=(y+1)*.235
            cubes.append(box([-w/2,y,-.10+z],[w,1.04,.2],3))
        cubes.append(box([-1.76,14.7,-.16+z],[3.52,.25,.32],0))
        bones.append({'name':f'leaf_{i}','parent':'root','pivot':[0,1,0],'cubes':cubes})
    bones.append({'name':'rose','parent':'leaf_2','pivot':[0,11,0],'cubes':[
        box([-.09,8.1,-.35],[.18,2.9,.12],7),box([-.9,8.8,-.36],[.85,.4,.12],7),
        box([.05,9.4,-.36],[.8,.4,.12],7),box([-.85,10.2,-.39],[1.7,2.2,.13],0),
        box([-1.2,10.6,-.4],[2.4,1.4,.13],0),box([-.8,10.4,-.54],[1.6,1.8,.14],5),
        box([-1,10.8,-.54],[2,1,.14],5),box([-.6,11.5,-.7],[1,.35,.14],6),
        box([.2,10.7,-.7],[.35,.9,.14],6),box([-.25,10.9,-.72],[.5,.6,.14],0)]})
    animations={}
    for state in ['open','closed']:
        animations['animation.fan_demon_chi.'+state]={'loop':True,'animation_length':1,'bones':{
            f'leaf_{i}':{'rotation':[0,0,-65+i*13 if state=='open' else (i-5)*.65]} for i in range(11)}}
        animations['animation.fan_demon_chi.'+state]['bones']['rose']={'scale':[1,1,1] if state=='open' else [.001,.001,.001]}
    geo={'format_version':'1.12.0','minecraft:geometry':[{'description':{'identifier':'geometry.fan_demon_chi',
        'texture_width':32,'texture_height':32,'visible_bounds_width':3,'visible_bounds_height':3,'visible_bounds_offset':[0,.7,0]},'bones':bones}]}
    dump(ASSETS/'geckolib/models/item/fan_demon_chi.geo.json',geo)
    dump(ASSETS/'geckolib/animations/item/fan_demon_chi.animation.json',{'format_version':'1.8.0','animations':animations})
    # Editable project with inline bitmap and actual standard animation tracks.
    groups={b['name']:{'name':b['name'],'origin':b['pivot'],'uuid':ident(b['name']),'children':[]} for b in bones};elements=[]
    for b in bones:
        if 'parent'in b:groups[b['parent']]['children'].append(groups[b['name']])
        for j,c in enumerate(b.get('cubes',[])):
            uid=ident(b['name']+str(j));groups[b['name']]['children'].append(uid)
            faces={f:{'uv':u['uv']+[u['uv'][0]+8,u['uv'][1]+8],'texture':0} for f,u in c['uv'].items()}
            elements.append({'uuid':uid,'name':b['name']+str(j),'type':'cube','box_uv':False,'from':c['origin'],
                'to':[c['origin'][k]+c['size'][k] for k in range(3)],'origin':b['pivot'],'faces':faces})
    ba=[]
    for mode in ['open','close']:
        tracks={}
        for i in range(11):
            op=-65+i*13;cl=(i-5)*.65
            values=[cl,op] if mode=='open' else [op,cl]
            tracks[ident(f'leaf_{i}') ]={'name':f'leaf_{i}','type':'bone','keyframes':[
                {'channel':'rotation','time':t,'data_points':[{'x':0,'y':0,'z':z}],'interpolation':'linear','uuid':ident(mode+str(i)+str(t))} for t,z in zip([0,.4],values)]}
        scales=[.001,1] if mode=='open' else [1,.001]
        tracks[ident('rose')]={'name':'rose','type':'bone','keyframes':[
            {'channel':'scale','time':t,'data_points':[{'x':v,'y':v,'z':v}],'interpolation':'linear','uuid':ident(mode+'rose'+str(t))}
            for t,v in zip([0,.4],scales)]}
        ba.append({'name':mode,'uuid':ident(mode),'length':.4,'loop':'hold','animators':tracks})
    buf=io.BytesIO();atlas.save(buf,format='PNG')
    dump(ROOT/'docs/fan_demon_chi.bbmodel',{'meta':{'format_version':'4.10','model_format':'geckolib_model','box_uv':False},
        'name':'fan_demon_chi','resolution':{'width':32,'height':32},'elements':elements,'outliner':[groups['root']],
        'textures':[{'name':'fan_demon_chi_model.png','id':'0','uuid':ident('texture'),'source':'data:image/png;base64,'+base64.b64encode(buf.getvalue()).decode()}],
        'animations':ba})
    dump(ASSETS/'models/item/fan_demon_chi.json',{'parent':'minecraft:item/generated','textures':{'layer0':'adventure_long:item/fan_demon_chi'}})
    held=json.loads((ASSETS/'models/item/drum_demon_chi_held.json').read_text());held['textures']['layer0']='adventure_long:item/fan_demon_chi'
    dump(ASSETS/'models/item/fan_demon_chi_held.json',held)
    entry=json.loads((ASSETS/'items/drum_demon_chi.json').read_text());entry=json.loads(json.dumps(entry).replace('drum_demon_chi','fan_demon_chi'))
    dump(ASSETS/'items/fan_demon_chi.json',entry)

def main():
    TEX.mkdir(parents=True,exist_ok=True)
    pictures=[save(fan(),'fan_demon_chi'),save(hide(),'xiao_fung_wind_hide'),save(core(),'xiao_fung_core'),save(rune(),'xun_stone_shard')]
    sheet=Image.new('RGBA',(640,180),(52,49,62,255))
    for i,im in enumerate(pictures):sheet.alpha_composite(im.resize((128,128),Image.Resampling.NEAREST),(16+i*160,16))
    sheet.save(HERE/'preview.png');model()
    sys.path.insert(0,str(ROOT/'tools'))
    from boss_model import Model, render
    palette = {}
    geometry=json.loads((ASSETS/'geckolib/models/item/fan_demon_chi.geo.json').read_text())
    animations=json.loads((ASSETS/'geckolib/animations/item/fan_demon_chi.animation.json').read_text())['animations']
    m=Model();m.bones=geometry['minecraft:geometry'][0]['bones']
    for bone in m.bones:
        bone.setdefault('cubes',[])
        for cube in bone.get('cubes',[]):
            uv=cube['uv']['north']['uv'];i=uv[0]//8+uv[1]//8*4;key='fan_'+str(i)
            palette[key]=tuple(bytes.fromhex(P[i][1:]));m.materials[id(cube)]=key
    sheet=Image.new('RGB',(1000,540),(235,234,240));d=ImageDraw.Draw(sheet)
    for j,state in enumerate(['open','closed']):
        img,_=render(m,palette,animations['animation.fan_demon_chi.'+state],0,0,width=500,height=540,ppu=17,ground=410)
        ImageDraw.Draw(img).text((20,20),state.upper(),fill=(40,34,55));sheet.paste(img,(j*500,0))
    sheet.save(HERE/'model-preview.png')
    print('Fan: 32x32 icon + 32x32 model atlas. Xiao Fung drops: native 128x128.')
if __name__=='__main__':main()
