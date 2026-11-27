"""Original block architecture inspired by Ming tombs' axial gates, halls and spirit way.

Reference: https://en.wikipedia.org/wiki/Ming_tombs (architecture reference only;
no third-party Minecraft schematics, textures or authored builds are bundled).
"""
from pathlib import Path
import json

ROOT=Path(__file__).resolve().parents[1]
ROOMS=[
    ('ancestral_hall',0,-36,27,17,0,'wither_skeleton'),
    ('north_west',-33,-36,19,13,0,'stray'),
    ('north_east',33,-36,19,13,0,'bogged'),
    ('west_hall',-54,0,27,15,3,'skeleton'),
    ('east_hall',54,0,27,15,1,'parched'),
    ('west_north',-54,-32,17,13,3,'zombie'),
    ('east_north',54,-32,17,13,1,'husk'),
    ('west_south',-54,32,17,13,3,'bogged'),
    ('east_south',54,32,17,13,1,'stray'),
    ('south_west',-30,33,21,13,2,'husk'),
    ('south_east',30,33,21,13,2,'zombie'),
    ('west_pavilion',-30,0,15,11,3,'parched'),
    ('east_pavilion',30,0,15,11,1,'skeleton'),
    ('gate_house',0,41,23,11,2,'wither_skeleton'),
]
THEMES={
    'zombie':['rotten_flesh','iron_ingot','carrot','potato'],
    'husk':['sand','gold_ingot','emerald','golden_carrot'],
    'skeleton':['bone','arrow','bow','iron_ingot'],
    'stray':['bone','arrow','packed_ice','snowball'],
    'bogged':['bone','arrow','red_mushroom','brown_mushroom','fermented_spider_eye'],
    'parched':['bone','arrow','sand','copper_ingot','gold_ingot'],
    'wither_skeleton':['bone','coal','nether_wart','gold_ingot','blaze_powder'],
}

def build_complex(put,layers,state,tag):
    # Continuous 141x101 paved podium: 14241 columns, >10 times the original 37x37.
    for x in range(-70,71):
        for z in range(-50,51):
            if x*x+z*z<=324:continue
            for y in range(-12,0):
                put(4,x,y,z,'cut_sandstone' if y>=-2 else 'sandstone')
            for y in range(1,13):put(4,x,y,z,'air')
            block='smooth_sandstone'
            if abs(x)%12==0 or abs(z)%12==0:block='polished_andesite'
            if abs(x)<=4 or abs(z)<=3:block='stone_bricks' if (x+z)%5 else 'cracked_stone_bricks'
            if abs(x)>=68 or abs(z)>=48:block='deepslate_tiles'
            put(4,x,0,z,block)

    def rotate(x,z,q):
        for _ in range(q):x,z=-z,x
        return x,z

    rooms=[]
    for name,cx,cz,width,depth,turn,mob in ROOMS:
        layer=6 if name=='gate_house' else 5
        def local(x,y,z,block,**props):
            dx,dz=rotate(x,z,turn)
            if 'facing' in props:
                facings=['north','east','south','west']
                props['facing']=facings[(facings.index(props['facing'])+turn)%4]
            put(layer,cx+dx,y,cz+dz,block,**props)
        w,d=width//2,depth//2
        # Platform and enclosed, dark, walkable interiors. All rooms have one entrance.
        for x in range(-w,w+1):
            for z in range(-d,d+1):
                local(x,0,z,'polished_deepslate')
                for y in range(1,7):local(x,y,z,'air')
        for x in range(-w,w+1):
            for z in range(-d,d+1):
                if abs(x)!=w and abs(z)!=d:continue
                for y in range(1,7):
                    if (z==d or (name=='gate_house' and z==-d)) and abs(x)<=2 and y<=4:continue
                    pillar=(x in (-w,0,w) and abs(z)==d) or (abs(x)==w and z==0)
                    block='red_terracotta' if pillar else 'white_terracotta'
                    if y==1:block='deepslate_bricks'
                    if y==5:block='stripped_dark_oak_log'
                    if not pillar and y in (2,3) and (x+z)%4 in (0,1):block='dark_oak_fence'
                    local(x,y,z,block)
        # Solid ceiling keeps the spawner room dark and prevents daylight burning.
        for x in range(-w,w+1):
            for z in range(-d,d+1):local(x,6,z,'dark_oak_planks')
        # Green tiled gabled roof, deep overhangs and raised corner ornaments.
        for x in range(-w-2,w+3):
            for z in range(-d-2,d+3):
                y=7+(d+2-abs(z))//2
                facing='north' if z<0 else 'south'
                tile='dark_prismarine_stairs' if abs(x)<w+2 else 'deepslate_tile_stairs'
                local(x,y,z,tile,facing=facing,half='bottom',shape='straight',waterlogged='false')
                if abs(z)==d+2 and abs(x)>=w:
                    local(x,y+1,z,'dark_prismarine_slab',type='bottom',waterlogged='false')
        ridge=8+(d+2)//2
        for x in range(-w-2,w+3):local(x,ridge,0,'polished_blackstone_brick_wall')
        for x in (-w-2,w+2):
            local(x,ridge+1,0,'chiseled_sandstone')
            local(x,ridge+2,0,'cut_sandstone_slab',type='bottom',waterlogged='false')
        # Altar behind spawner, with an accessible treasure chest off the center line.
        for x in range(-2,3):local(x,1,-d+1,'chiseled_deepslate')
        sx,sz=rotate(0,-1,turn);spawner=(cx+sx,1,cz+sz)
        bx,bz=rotate(w-2,-d+2,turn);chest=(cx+bx,1,cz+bz)
        local(0,1,-1,'spawner')
        light={'min_inclusive':tag(3,0),'max_inclusive':tag(3,7)}
        sky={'min_inclusive':tag(3,0),'max_inclusive':tag(3,15)}
        layers[layer][spawner]=(state('spawner'),{
            'id':tag(8,'minecraft:mob_spawner'),
            'Delay':tag(2,100),'MinSpawnDelay':tag(2,200),'MaxSpawnDelay':tag(2,400),
            'SpawnCount':tag(2,2),'MaxNearbyEntities':tag(2,6),
            'RequiredPlayerRange':tag(2,16),'SpawnRange':tag(2,3),
            'SpawnData':tag(10,{'entity':tag(10,{'id':tag(8,'minecraft:'+mob)}),
                'custom_spawn_rules':tag(10,{'block_light_limit':tag(10,light),'sky_light_limit':tag(10,sky)})})})
        local(w-2,1,-d+2,'chest',facing='south',type='single',waterlogged='false')
        chest_state=layers[layer][chest][0]
        layers[layer][chest]=(chest_state,{'id':tag(8,'minecraft:chest'),
            'LootTable':tag(8,'adventure_long:chests/kun_palace/'+mob)})
        rooms.append({'name':name,'center':[cx,0,cz],'rotation':turn,'mob':mob,
            'spawner':list(spawner),'chest':list(chest),'width':width,'depth':depth})

    # Perimeter wall and tiled wall cap; broad south entrance.
    for x in range(-70,71):
        for z in (-50,50):
            if z>0 and abs(x)<=8:continue
            for y in range(1,5):put(7,x,y,z,'stone_bricks' if y==1 else 'white_terracotta')
            put(7,x,5,z,'deepslate_tile_slab',type='bottom',waterlogged='false')
    for z in range(-50,51):
        for x in (-70,70):
            for y in range(1,5):put(7,x,y,z,'stone_bricks' if y==1 else 'white_terracotta')
            put(7,x,5,z,'deepslate_tile_slab',type='bottom',waterlogged='false')
    # Ceremonial three-bay stone arch on the south spirit way.
    for x in (-9,-4,4,9):
        for y in range(1,8):put(6,x,y,22,'chiseled_sandstone' if y in (1,7) else 'cut_sandstone')
    for x in range(-11,12):
        put(6,x,8,22,'chiseled_sandstone')
        for z in range(20,25):put(6,x,9+(2-abs(z-22))//2,z,'dark_prismarine_slab',type='bottom',waterlogged='false')
    # Paired stone guardians and steles along the processional path.
    for z in (29,35):
        for x in (-8,8):
            for dx in (-1,0,1):
                for dz in (-1,0,1):put(6,x+dx,1,z+dz,'polished_andesite')
            for y in (2,3):put(6,x,y,z,'chiseled_stone_bricks')
            put(6,x,4,z,'stone_brick_stairs',facing='south',half='bottom',shape='straight',waterlogged='false')
    # Lanterns stay outdoors, beyond each dark room's spawning radius.
    for x in (-44,-18,18,44):
        for z in (-21,21):
            put(7,x,1,z,'stone_brick_wall');put(7,x,2,z,'stone_brick_wall')
            put(7,x,3,z,'lantern',hanging='false',waterlogged='false')

    for mob,items in THEMES.items():
        def entry(item,weight,count=None):
            e={'type':'minecraft:item','name':'minecraft:'+item,'weight':weight}
            if count:e['functions']=[{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':1,'max':count}}]
            return e
        themed=[entry(item,6 if item in ('bone','arrow','rotten_flesh','sand','coal') else 2,
                      1 if item in ('bow','emerald','golden_carrot') else 5) for item in items]
        table={'type':'minecraft:chest','pools':[
            {'rolls':{'type':'minecraft:uniform','min':4,'max':7},'entries':themed},
            {'rolls':{'type':'minecraft:uniform','min':2,'max':4},'entries':[
                entry('bread',8,4),entry('torch',8,8),entry('iron_ingot',6,3),entry('gold_ingot',3,2),
                entry('emerald',2,2),entry('diamond',1)]}]}
        from kun_palace_loot import premium_reward_pool
        table['pools'].append(premium_reward_pool())
        target=ROOT/'src/main/resources/data/adventure_long/loot_table/chests/kun_palace'/f'{mob}.json'
        target.parent.mkdir(parents=True,exist_ok=True)
        target.write_text(json.dumps(table,indent=2)+'\n',encoding='utf-8')
    assert len(rooms)==14 and len({tuple(r['spawner']) for r in rooms})==14
    assert 141*101 >=10*37*37
    return {'reference':'https://en.wikipedia.org/wiki/Ming_tombs','original_build':True,
        'outer_size':[145,105],'paved_size':[141,101],'paved_area':141*101,
        'area_ratio_to_original_square':141*101/(37*37),'rooms':rooms}
