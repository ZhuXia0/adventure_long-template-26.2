"""32px drum icon, independent 3D drum/mallet, GeckoLib beat and recipe data."""
from pathlib import Path
import json, math, base64, uuid
from PIL import Image,ImageDraw
ROOT=Path(__file__).resolve().parents[2];A=ROOT/'src/main/resources/assets/adventure_long';D=ROOT/'src/main/resources/data/adventure_long'
ART=Path(__file__).resolve().parent
def write(p,x):
    p.parent.mkdir(parents=True,exist_ok=True);p.write_text(json.dumps(x,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
def main():
    im=Image.new('RGBA',(32,32));d=ImageDraw.Draw(im)
    ink='#151f1c';green='#104c37';shadow='#0a3027';light='#23614a';tan='#ebe0a8';gold='#b6ac80';dark='#625d48'
    d.polygon([(8,5),(25,5),(28,8),(28,26),(24,30),(8,28),(6,24),(6,9)],fill=ink)
    d.polygon([(8,10),(26,10),(26,25),(23,28),(8,26)],fill=green)
    d.polygon([(21,10),(26,10),(26,25),(23,28),(21,26)],fill=shadow)
    d.rectangle((8,11,10,24),fill=light)
    d.line([(9,11),(14,18),(23,24)],fill=gold,width=2)
    d.line([(24,11),(18,18),(9,25)],fill=tan,width=2)
    d.line([(10,12),(15,18),(23,23)],fill=tan,width=1)
    d.ellipse((6,3,28,12),fill=dark);d.ellipse((7,3,27,10),fill=gold);d.ellipse((9,4,25,8),fill=tan)
    d.line((12,4,23,4),fill='#f7edc3',width=1)
    d.polygon([(6,24),(10,26),(24,27),(28,24),(28,27),(24,30),(10,29),(6,27)],fill=gold)
    d.line([(8,25),(12,27),(24,28)],fill=tan,width=1)
    for x,y in ((8,9),(26,9),(9,27),(24,28)):d.point((x,y),fill='#5b5948')
    d.point((18,19),fill='#faf0ca')
    # Visible single drumstick beside the drum.
    d.line((3,8,3,27),fill='#30261e',width=3);d.line((3,9,3,25),fill='#806044',width=1)
    d.ellipse((0,2,6,9),fill='#211d18');d.rectangle((2,3,4,7),fill='#49382a')
    im.save(A/'textures/item/drum_demon_chi.png');im.save(ART/'drum_demon_chi.png')
    im.resize((256,256),Image.Resampling.NEAREST).save(ART/'preview.png')
    # 32px material atlas: a laced green side panel, skin and rim swatches.
    atlas=Image.new('RGBA',(32,32),green);p=ImageDraw.Draw(atlas)
    p.rectangle((0,0,15,15),fill=green)
    p.line([(1,1),(7,8),(14,14)],fill=gold,width=2);p.line([(14,1),(8,8),(1,14)],fill=tan,width=2)
    p.line((0,0,15,0),fill=shadow,width=1);p.line((0,15,15,15),fill=shadow,width=1)
    p.rectangle((16,0,31,15),fill=tan);p.rectangle((16,13,31,15),fill=gold)
    p.rectangle((0,16,7,31),fill=dark);p.rectangle((8,16,15,31),fill='#60422b')
    p.rectangle((16,16,23,31),fill='#33271d');p.rectangle((24,16,31,31),fill=gold)
    atlas.save(A/'textures/item/drum_demon_chi_model.png')
    def uv(material):
        u,v,w,h={'side':(0,0,16,16),'skin':(16,0,16,13),'rim':(24,16,8,16),'wood':(8,16,8,16),'mallet':(16,16,8,16)}[material]
        return {face:{'uv':[u,v],'uv_size':[w,h]} for face in ('north','south','east','west','up','down')}
    bones=[{'name':'root','pivot':[0,0,0]},{'name':'drum','parent':'root','pivot':[0,5,0],'cubes':[]},
           {'name':'mallet','parent':'root','pivot':[7,4,0],'cubes':[]}]
    def cube(bone,origin,size,mat,pivot=None,rotation=None):
        c={'origin':origin,'size':size,'uv':uv(mat)}
        if pivot is not None:c['pivot']=pivot;c['rotation']=rotation
        bones[bone]['cubes'].append(c)
    # Eight real side panels form an octagonal barrel with separate end caps.
    radius=4.5;side=2*radius*math.tan(math.pi/8)
    for i in range(8):
        angle=i*45
        cube(1,[-side/2,1,radius-.35],[side,8,.7],'side',[0,5,0],[0,angle,0])
    for yy in (0,9):
        for i in range(8):cube(1,[-side/2,yy,radius-.5],[side,1,1],'rim',[0,yy+.5,0],[0,i*45,0])
        cube(1,[-3.5,yy+.1,-3.5],[7,.8,7],'skin')
        cube(1,[-4.3,yy+.1,-2],[8.6,.8,4],'skin')
        cube(1,[-2,yy+.1,-4.3],[4,.8,8.6],'skin')
    cube(2,[6.4,2,-.55],[1.2,9,1.1],'wood')
    cube(2,[5.8,10,-1.15],[2.4,2.5,2.3],'mallet')
    geo={'format_version':'1.12.0','minecraft:geometry':[{'description':{'identifier':'geometry.drum_demon_chi',
        'texture_width':32,'texture_height':32,'visible_bounds_width':3,'visible_bounds_height':3,'visible_bounds_offset':[0,.5,0]},'bones':bones}]}
    write(A/'geckolib/models/item/drum_demon_chi.geo.json',geo)
    animation={'loop':False,'animation_length':1,'bones':{
        'mallet':{'rotation':{'0.0':[0,0,-12],'0.12':[0,0,-40],'0.3':[0,0,58],'0.45':[0,0,-35],
            '0.6':[0,0,58],'0.75':[0,0,-38],'0.9':[0,0,58],'1.0':[0,0,-12]}},
        'drum':{'scale':{'0.0':[1,1,1],'0.3':[1.03,.95,1.03],'0.45':[1,1,1],
            '0.6':[1.03,.95,1.03],'0.75':[1,1,1],'0.9':[1.03,.95,1.03],'1.0':[1,1,1]}}}}
    write(A/'geckolib/animations/item/drum_demon_chi.animation.json',{'format_version':'1.8.0','animations':{'animation.drum_demon_chi.beat':animation}})
    icon={'type':'minecraft:model','model':'adventure_long:item/drum_demon_chi'}
    write(A/'models/item/drum_demon_chi.json',{'parent':'minecraft:item/generated','textures':{'layer0':'adventure_long:item/drum_demon_chi'}})
    display={k:{'rotation':[10,0,0],'translation':[0,1,0],'scale':[.65,.65,.65]} for k in ('firstperson_righthand','firstperson_lefthand')}
    display.update({k:{'rotation':[0,0,0],'translation':[0,2,0],'scale':[.7,.7,.7]} for k in ('thirdperson_righthand','thirdperson_lefthand')})
    write(A/'models/item/drum_demon_chi_held.json',{'parent':'minecraft:item/handheld',
        'textures':{'layer0':'adventure_long:item/drum_demon_chi'},'display':display})
    write(A/'items/drum_demon_chi.json',{'model':{'type':'minecraft:select','property':'minecraft:display_context',
        'cases':[{'when':['gui','ground','fixed'],'model':icon}],
        'fallback':{'type':'minecraft:special','base':'adventure_long:item/drum_demon_chi_held','model':{'type':'geckolib:geckolib'}}}})
    write(D/'recipe/drum_demon_chi.json',{'type':'minecraft:crafting_shaped','category':'equipment','pattern':['SLS','RCR','SLS'],
        'key':{'S':'adventure_long:po_kong_mountain_shard','L':'minecraft:leather','R':'adventure_long:gen_stone_shard','C':'adventure_long:po_kong_core'},
        'result':{'id':'adventure_long:drum_demon_chi','count':1}})
    write(D/'advancement/recipes/equipment/drum_demon_chi.json',{'parent':'minecraft:recipes/root','criteria':{
        'has_core':{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'items':'adventure_long:po_kong_core'}]}}},
        'rewards':{'recipes':['adventure_long:drum_demon_chi']}})
    write(D/'tags/entity_type/immune_to_confusion.json',{'replace':False,'values':[
        'minecraft:ender_dragon','minecraft:wither','adventure_long:dai_gui','adventure_long:po_kong']})
    # Status icon at the vanilla status-effect sprite size.
    status=Image.new('RGBA',(18,18));s=ImageDraw.Draw(status)
    s.arc((2,2,15,15),10,330,fill='#a38ac8',width=2);s.arc((5,5,12,12),180,520,fill='#d1b4ed',width=2)
    s.rectangle((8,8,10,10),fill='#efe0ff')
    (A/'textures/mob_effect').mkdir(exist_ok=True);status.save(A/'textures/mob_effect/confusion.png')
    for language in ('zh_cn','en_us'):
        path=A/f'lang/{language}.json';data=json.loads(path.read_text(encoding='utf-8'))
        data.update({'item.adventure_long.drum_demon_chi':'鼓之魔气' if language=='zh_cn' else 'Drum Demon Chi',
            'effect.adventure_long.confusion':'混乱' if language=='zh_cn' else 'Confusion',
            'tooltip.adventure_long.drum_demon_chi':('右键敲鼓：使20格内敌对生物混乱20秒；攻击+50%，速度+30%；Boss免疫；冷却30秒。' if language=='zh_cn' else
                'Right-click to beat the drum: confuse hostile mobs within 20 blocks for 20s. +50% attack, +30% speed. Bosses are immune. Cooldown: 30s.')})
        write(path,data)
    # Editable Blockbench project for the exact runtime drum and mallet.
    elements=[];outliner=[]
    def uid(name):return str(uuid.uuid5(uuid.NAMESPACE_URL,'adventure_long:drum:'+name))
    group={b['name']:{'name':b['name'],'origin':[-b['pivot'][0],b['pivot'][1],b['pivot'][2]],'uuid':uid(b['name']),'children':[]} for b in bones}
    for b in bones:
        for i,c in enumerate(b.get('cubes',[])):
            x,y,z=c['origin'];w,h,dz=c['size'];name=b['name']+'_'+str(i)
            el={'name':name,'uuid':uid(name),'type':'cube','from':[-x-w,y,z],'to':[-x,y+h,z+dz],'box_uv':False,'uv_offset':[0,0],
                'origin':group[b['name']]['origin'],'faces':{f:{'uv':[v['uv'][0],v['uv'][1],v['uv'][0]+v['uv_size'][0],v['uv'][1]+v['uv_size'][1]],'texture':0} for f,v in c['uv'].items()}}
            if 'rotation' in c:el['origin']=[-c['pivot'][0],c['pivot'][1],c['pivot'][2]];el['rotation']=[-c['rotation'][0],-c['rotation'][1],c['rotation'][2]]
            elements.append(el);group[b['name']]['children'].append(el['uuid'])
        (group[b['parent']]['children'] if 'parent' in b else outliner).append(group[b['name']])
    animators={}
    for bone,channels in animation['bones'].items():
        frames=[]
        for channel,keys in channels.items():
            for time,values in keys.items():frames.append({'channel':channel,'time':float(time),'interpolation':'linear',
                'uuid':uid(bone+channel+time),'data_points':[dict(zip('xyz',values))]})
        animators[uid(bone)]={'name':bone,'type':'bone','keyframes':frames}
    write(ROOT/'docs/drum_demon_chi.bbmodel',{'meta':{'format_version':'4.10','model_format':'geckolib_model','box_uv':False},'name':'drum_demon_chi',
        'animations':[{'name':'beat','uuid':uid('beat'),'loop':'once','length':1,'snapping':20,'animators':animators}],
        'resolution':{'width':32,'height':32},'elements':elements,'outliner':outliner,'textures':[{'name':'drum_demon_chi_model.png','id':'0','uuid':uid('texture'),
        'source':'data:image/png;base64,'+base64.b64encode((A/'textures/item/drum_demon_chi_model.png').read_bytes()).decode()}]})
    print('Generated 32px drum icon, animated octagonal drum/mallet, confusion icon and recipe resources.')
if __name__=='__main__':main()
