"""Deterministic vanilla-block NBT templates. No third-party NBT dependency required."""
from pathlib import Path
import gzip, json, math, struct
ROOT=Path(__file__).resolve().parents[1]
OUT=ROOT/'src/main/resources/data/adventure_long/structure/kun_palace'

def tag(t,v): return (t,v)
def text(s):
    b=s.encode('utf-8');return struct.pack('>H',len(b))+b
def payload(t,v):
    if t==2:return struct.pack('>h',v)
    if t==3:return struct.pack('>i',v)
    if t==8:return text(v)
    if t==9:
        et,items=v;return bytes([et])+struct.pack('>i',len(items))+b''.join(payload(et,x) for x in items)
    if t==10:return b''.join(bytes([a])+text(k)+payload(a,b) for k,(a,b) in v.items())+b'\0'
    raise ValueError(t)
def state(name,**props):
    s={'Name':tag(8,name if ':' in name else 'minecraft:'+name)}
    if props:s['Properties']=tag(10,{k:tag(8,str(v)) for k,v in props.items()})
    return s
LAYERS=[{} for _ in range(8)]
def put(layer,x,y,z,name,**props):
    assert (-18<=x<=18 and -8<=y<=8 and -18<=z<=18) if layer<4 else (-72<=x<=72 and -12<=y<=24 and -52<=z<=52)
    LAYERS[layer][(x,y,z)]=(state(name,**props),None)
for x in range(-18,19):
    for z in range(-18,19):
        d=x*x+z*z
        if d>324:continue
        # Foundation and explicitly cleared combat space. Later sparse layers cannot erase it.
        for y in range(1,9):put(0,x,y,z,'air')
        put(0,x,-8,z,'deepslate_bricks')
        if d<=196:
            put(0,x,-6,z,'deepslate_bricks')
            for y in range(-5,0):put(0,x,y,z,'air')
            put(1,x,0,z,'coarse_dirt')
        else:
            for y in range(-7,0):put(0,x,y,z,'reinforced_deepslate' if d>289 else 'deepslate_bricks')
            put(1,x,0,z,'cracked_stone_bricks' if (x*13+z*7)%9==0 else 'stone_bricks')
        if 169<d<=196:
            for y in range(-5,0):put(0,x,y,z,'reinforced_deepslate')
        if 16<d<=25:put(2,x,0,z,'cracked_deepslate_bricks')
        # Keep suspended rubble above the 5-block-tall Boss collision box.
        if 49<=d<=81 and (x+z)%3==0:put(2,x,7,z,'tuff')
        if d in (100,101,104,145,146,149):put(1,x,0,z,'polished_andesite')
for x in range(-1,2):
    for z in range(-1,2):put(0,x,-7,z,'iron_block')
for y,block,props in [(-6,'beacon',{}),(-5,'green_stained_glass',{}),(-4,'yellow_stained_glass',{}),
        (-3,'light',{'level':15,'waterlogged':'false'}),(-2,'light',{'level':15,'waterlogged':'false'}),
        (-1,'light',{'level':12,'waterlogged':'false'})]:put(0,0,y,0,block,**props)
put(1,0,0,0,'adventure_long:kun_stone')
EXITS=[(10,0),(-10,0),(0,10),(0,-10)]
for x,z in EXITS:
    for dx,dz in [(0,0),(1,0),(-1,0),(0,1),(0,-1)]:put(1,x+dx,0,z+dz,'chiseled_deepslate')
PILLARS=[(0,16),(11,11),(16,0),(11,-11),(0,-16),(-11,-11),(-16,0),(-11,11)]
for i,(x,z) in enumerate(PILLARS):
    for dx in range(-1,2):
        for dz in range(-1,2):
            for y in range(1,2+(i%4)):
                put(3,x+dx,y,z+dz,'polished_andesite' if y==1 else 'andesite')
    put(3,x,0,z,'redstone_lamp',lit='false')
    put(3,x,-1,z,'ochre_froglight',axis='y')
    # Actual vanilla basedrum instrument and air above it.
    nx=x-(1 if x>0 else -1 if x<0 else 0);nz=z-(1 if z>0 else -1 if z<0 else 0)
    put(3,nx,0,nz,'stone');put(3,nx,1,nz,'note_block',instrument='basedrum',note=0,powered='false')
# Kun trigram: three broken horizontal lines near the north approach.
for z in [-5,-7,-9]:
    for x in [-3,-2,2,3]:put(1,x,0,z,'smooth_stone')
markers=[('core',0,1,0),('boss_spawn',0,7,0),('light_column',0,-8,0),('arena_bound',16,-1,0)]
markers += [(f'exit_{i}',x,1,z) for i,(x,z) in enumerate(EXITS)]
for name,x,y,z in markers:
    LAYERS[3][(x,y,z)]=(state('structure_block',mode='data'),{
        'id':tag(8,'minecraft:structure_block'),'mode':tag(8,'DATA'),
        'metadata':tag(8,'kun:'+name)})
# light_column marker must not erase the base of the beacon pyramid (it is at -8).
from kun_palace_complex import build_complex
complex_info=build_complex(put,LAYERS,state,tag)
NAMES=['00_void','01_ground','02_core','03_ruins','04_courtyard','05_halls','06_gate','07_walls']
OUT.mkdir(parents=True,exist_ok=True)
summary={}
for index,(name,layer) in enumerate(zip(NAMES,LAYERS)):
    ox,oy,oz=(18,8,18) if index<4 else (72,12,52)
    size=[37,17,37] if index<4 else [145,37,105]
    palette=[];lookup={};blocks=[]
    for (x,y,z),(s,nbt) in sorted(layer.items()):
        key=json.dumps(s,sort_keys=True)
        if key not in lookup:lookup[key]=len(palette);palette.append(s)
        b={'pos':tag(9,(3,[x+ox,y+oy,z+oz])),'state':tag(3,lookup[key])}
        if nbt:b['nbt']=tag(10,nbt)
        blocks.append(b)
    root={'DataVersion':tag(3,0),'size':tag(9,(3,size)),
          'palette':tag(9,(10,palette)),'blocks':tag(9,(10,blocks)),'entities':tag(9,(10,[]))}
    # A current DataVersion is filled from the installed game's version metadata.
    import zipfile
    with zipfile.ZipFile(ROOT.parent/'.gradle-local/caches/fabric-loom/26.2/minecraft-common.jar') as game:
        root['DataVersion']=tag(3,json.loads(game.read('version.json'))['world_version'])
    with (OUT/(name+'.nbt')).open('wb') as f:
        with gzip.GzipFile(fileobj=f,mode='wb',mtime=0) as gz:gz.write(b'\x0a\0\0'+payload(10,root))
    summary[name]={'blocks':len(blocks),'palette':len(palette)}
assert sum(x*x+z*z<=196 for x in range(-14,15) for z in range(-14,15))==613
(ROOT/'docs/kun_palace_templates.json').write_text(json.dumps(summary,indent=2)+'\n')
(ROOT/'docs/kun_palace_complex.json').write_text(json.dumps(complex_info,indent=2,ensure_ascii=False)+'\n',encoding='utf-8')
print(summary)
# Large empty, isolated GameTest space; this resource is never included in the release jar.
test=ROOT/'src/gametest/resources/data/adventure_long_test/structure/arena.nbt'
test.parent.mkdir(parents=True,exist_ok=True)
with test.open('wb') as f:
    with gzip.GzipFile(fileobj=f,mode='wb',mtime=0) as gz:
        gz.write(b'\x0a\0\0'+payload(10,{'DataVersion':root['DataVersion'],'size':tag(9,(3,[176,48,176])),
            'palette':tag(9,(10,[state('air')])),'blocks':tag(9,(10,[
                {'pos':tag(9,(3,[0,0,0])),'state':tag(3,0)},
                {'pos':tag(9,(3,[175,47,175])),'state':tag(3,0)}])), 'entities':tag(9,(10,[]))}))
