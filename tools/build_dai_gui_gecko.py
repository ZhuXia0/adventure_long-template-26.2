"""Build the articulated GeckoLib model, animations and shared combat timings.

Geometry/UV source: docs/dai_gui.bbmodel (preserves the user's current artwork).
Animation source: the poses below, in Blockbench degrees and model units.
Output docs/dai_gui_geckolib.bbmodel is an editable, animated Blockbench project.
Run from any directory: python tools/build_dai_gui_gecko.py
"""
import copy
import json
import uuid
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / 'src/main/resources/assets/adventure_long'
TRANSITION = 2
# Event times include the controller's two-tick transition into each action.
TIMINGS = dict(SPAWN_LENGTH=32, ALERT_LENGTH=18, RIGHT_LENGTH=28, RIGHT_HIT=12,
               RIGHT_CHAIN=22, LEFT_LENGTH=26, LEFT_HIT=11, LEFT_CHAIN=20,
               HORN_LENGTH=30, HORN_HIT=13, CRACK_WINDUP=20, CRACK_LENGTH=42,
               CRACK_HIT=24, PILLAR_WINDUP=22, PILLAR_LENGTH=42, PILLAR_HIT=26,
               ROCK_WINDUP=26, ROCK_LENGTH=46, ROCK_HIT=30, BURROW_WINDUP=14,
               BURROW_ENTER_LENGTH=14, EMERGE_LENGTH=26, EMERGE_HIT=12,
               STAGGER_LENGTH=20, ENRAGE_LENGTH=36, DEATH_LENGTH=48, DEATH_IMPACT=32)


def identity(name):
    return str(uuid.uuid5(uuid.NAMESPACE_URL, 'adventure_long:dai_gui:' + name))


def build_rig(doc):
    # Origins are absolute, as required by Bedrock/GeckoLib geometry.
    rig = {}

    def bone(name, pivot, parent=None):
        rig[name] = dict(name=name, pivot=pivot, parent=parent, cubes=[])

    bone('root', [0, 0, 0])
    bone('hips', [0, 28, 1], 'root')
    bone('body', [0, 40, 1], 'hips')
    bone('head', [0, 63, -12], 'body')
    bone('jaw', [0, 57, -12], 'head')
    bone('left_horn', [5, 66, -7], 'head')
    bone('right_horn', [-5, 66, -7], 'head')
    bone('skirt', [0, 31, 1], 'hips')
    for side, sign in [('left', 1), ('right', -1)]:
        bone(side + '_arm', [sign * 12, 53, -1], 'body')
        bone(side + '_forearm', [sign * 18, 34, 0], side + '_arm')
        bone(side + '_hand', [sign * 18, 18, -1], side + '_forearm')
        bone(side + '_leg', [sign * 8, 24, 1], 'hips')
        bone(side + '_shin', [sign * 8, 13, 1], side + '_leg')
        bone(side + '_foot', [sign * 8, 5, -2], side + '_shin')
    elements = {e['uuid']: e for e in doc['elements']}
    for group in doc['outliner']:
        for key in group['children']:
            e = elements[key]
            target = group['name']
            cy = (e['from'][1] + e['to'][1]) / 2
            if target.endswith('_arm'):
                side = target.split('_')[0]
                target = side + ('_hand' if cy < 18 else '_forearm' if cy < 35 else '_arm')
            elif target.endswith('_leg'):
                side = target.split('_')[0]
                target = side + ('_foot' if cy < 6 else '_shin' if cy < 14 else '_leg')
            elif target == 'head' and cy < 55 and e['from'][2] < -10:
                target = 'jaw'
            rig[target]['cubes'].append(copy.deepcopy(e))
    return rig


def geometry(rig):
    bones = []
    for b in rig.values():
        px, py, pz = b['pivot']
        entry = dict(name=b['name'], pivot=[-px, py, pz])
        if b['parent']:
            entry['parent'] = b['parent']
        if b['cubes']:
            entry['cubes'] = []
            for e in b['cubes']:
                f, t = e['from'], e['to']
                # Per-face UV preserves the exact hand-edited atlas, including the underside.
                uv = {}
                for face, data in e['faces'].items():
                    a, c, d, v = data['uv']
                    uv[face] = {'uv': [a, c], 'uv_size': [d-a, v-c]}
                entry['cubes'].append(dict(origin=[-t[0], f[1], f[2]],
                                          size=[t[i]-f[i] for i in range(3)], uv=uv))
        bones.append(entry)
    return {'format_version': '1.12.0', 'minecraft:geometry': [{
        'description': {'identifier': 'geometry.dai_gui', 'texture_width': 512,
                        'texture_height': 512, 'visible_bounds_width': 10,
                        'visible_bounds_height': 12, 'visible_bounds_offset': [0, 3, 0]},
        'bones': bones}]}


ANIMS = {}


def animation(name, length, poses, loop=False):
    """poses: (server tick, {bone: rotation or {rotation/position/scale: vector}}).

    Long segments ease in/out; short strike segments stay linear and fast.
    Every action writes the whole rig to avoid leaks.
    """
    tracks = {}
    previous_tick=0
    for tick, pose in poses:
        time = round(max(0, tick - (0 if loop else TRANSITION)) / 20, 4)
        for bone, value in pose.items():
            channels = value if isinstance(value, dict) else {'rotation': value}
            for channel, vector in channels.items():
                value = {'vector':vector,'easing':'easeInOutSine'} if tick-previous_tick >= 5 else vector
                tracks.setdefault(bone, {}).setdefault(channel, {})[str(time)] = value
        previous_tick=tick
    ANIMS['animation.dai_gui.' + name] = dict(loop=loop, animation_length=(length if loop else length-TRANSITION)/20,
                                             bones=tracks)


def pose(**bones):
    p = {name: [0, 0, 0] for name in RIG}
    p.update(body=[7, 0, 0], left_arm=[-8, 0, -5], right_arm=[-8, 0, 5],
             left_forearm=[-10, 0, 0], right_forearm=[-10, 0, 0])
    p['root'] = {'rotation': [0, 0, 0], 'position': [0, 0, 0], 'scale': [1, 1, 1]}
    p.update(bones)
    return p


def make_animations():
    animation('idle', 60, [(0, pose()), (15, pose(body=[9, 1, 0], head=[-2, -2, 0],
              left_forearm=[-13, 0, 0], right_forearm=[-12, 0, 0])),
              (30, pose()), (45, pose(body=[6, -1, 0], head=[1, 2, 0])), (60, pose())], True)
    walk = []
    for tick, swing in [(0, 0), (7, 1), (14, 0), (21, -1), (28, 0)]:
        walk.append((tick, pose(hips=[0, swing*4, swing*2], body=[10, -swing*5, -swing*2],
             root={'position': [0, -abs(swing)*0.8, 0], 'rotation': [0, 0, 0], 'scale': [1, 1, 1]},
             left_leg=[swing*25, 0, 0], right_leg=[-swing*25, 0, 0],
             left_shin=[max(0, -swing)*22, 0, 0], right_shin=[max(0, swing)*22, 0, 0],
             left_foot=[-swing*10, 0, 0], right_foot=[swing*10, 0, 0],
             left_arm=[-8-swing*13, 0, -5], right_arm=[-8+swing*13, 0, 5],
             skirt=[-swing*4, 0, -swing*3], head=[-3, swing*2, 0])))
    animation('walk', 28, walk, True)
    animation('spawn', 32, [(0, pose(root={'position':[0,-75,0]}, body=[35,0,0], head=[20,0,0],
              left_arm=[-35,0,-15],right_arm=[-35,0,15])),
              (12, pose(root={'position':[0,-24,0]},body=[30,0,0])),
              (20, pose(root={'position':[0,3,0]},body=[-8,0,0],head=[-12,0,0],jaw=[18,0,0])),
              (26, pose(root={'position':[0,-2,0]},body=[14,0,0])),(32,pose())])
    animation('alert',18,[(0,pose()),(7,pose(body=[-8,0,0],head=[-18,0,0],jaw=[22,0,0],
              left_arm=[-18,0,-15],right_arm=[-18,0,15])),(12,pose(body=[-4,0,0],jaw=[12,0,0])),(18,pose())])
    # Right and left punches use opposite torso windups and counterbalanced legs.
    for side, length, hit in [('right',28,12),('left',26,11)]:
        sign = 1 if side == 'right' else -1
        other = 'left' if side == 'right' else 'right'
        wind = pose(body=[-7, -sign*24, -sign*8], hips=[0,sign*8,0], head=[2,sign*12,0],
                    **{side+'_arm':[35,-sign*20,sign*22],side+'_forearm':[-65,0,0],
                       other+'_arm':[-25,0,-sign*12],side+'_leg':[-12,0,0],other+'_leg':[16,0,0]})
        impact = pose(body=[22,sign*32,sign*7], hips=[0,-sign*8,0],head=[-8,-sign*15,0],
                    **{side+'_arm':[-88,sign*30,sign*12],side+'_forearm':[-8,0,0],
                       side+'_hand':[0,sign*10,0],other+'_arm':[12,0,-sign*15],
                       side+'_leg':[14,0,0],other+'_leg':[-10,0,0],'skirt':[-8,-sign*8,0]})
        follow=copy.deepcopy(impact)
        follow['body']=[27,sign*40,sign*9]
        follow[side+'_forearm']=[-20,0,0]
        animation('melee_'+side,length,[(0,pose()),(hit-5,wind),(hit-2,wind),
                  (hit,impact),(hit+3,follow),(length-5,pose(body=[12,sign*12,0])),(length,pose())])
    animation('melee_horn',30,[(0,pose()),(7,pose(body=[30,0,0],head=[25,0,0],
              hips=[-12,0,0],left_leg=[-18,0,0],right_leg=[-18,0,0],
              left_arm=[20,0,-12],right_arm=[20,0,12])),
              (10,pose(body=[35,0,0],head=[30,0,0])),
              (13,pose(body=[-12,0,0],head=[-32,0,0],left_arm=[-35,0,-15],right_arm=[-35,0,15])),
              (17,pose(body=[-18,0,0],head=[-38,0,0])),(24,pose(body=[12,0,0])),(30,pose())])
    overhead=pose(body=[-18,0,0],head=[-8,0,0],left_arm=[-150,0,-18],right_arm=[-150,0,18],
                  left_forearm=[-45,0,0],right_forearm=[-45,0,0],hips=[-8,0,0])
    slam=pose(body=[52,0,0],head=[-15,0,0],left_arm=[-30,0,-12],right_arm=[-30,0,12],
              left_forearm=[-10,0,0],right_forearm=[-10,0,0],hips=[-15,0,0],
              left_leg=[-25,0,0],right_leg=[-25,0,0],left_shin=[40,0,0],right_shin=[40,0,0],
              root={'position':[0,-7,0]},skirt=[-20,0,0])
    animation('crack',42,[(0,pose()),(11,overhead),(20,overhead),(24,slam),
              (27,dict(slam,body=[57,0,0])),(33,dict(slam,body=[38,0,0])),(42,pose())])
    pillar=pose(body=[30,12,6],right_arm=[-20,0,25],right_forearm=[-90,0,0],
                left_arm=[15,0,-20],hips=[-8,0,0],root={'position':[0,-4,0]})
    lift=pose(body=[-20,-18,-5],right_arm=[-150,0,10],right_forearm=[-12,0,0],
              right_hand=[-20,0,0],left_arm=[-20,0,-18],head=[-16,8,0])
    animation('pillar',42,[(0,pose()),(12,pillar),(22,pillar),(26,lift),
              (30,dict(lift,right_forearm=[-30,0,0])),(36,pose(body=[0,-8,0])),(42,pose())])
    rock=pose(body=[-10,-35,-8],hips=[0,12,0],left_arm=[-140,-20,-35],
              left_forearm=[-80,0,0],left_hand=[-15,0,0],right_arm=[-30,0,18],head=[8,25,0])
    thrown=pose(body=[30,38,8],hips=[0,-12,0],left_arm=[-65,30,-12],left_forearm=[-5,0,0],
                left_hand=[25,0,0],right_arm=[25,0,20],head=[-8,-20,0],right_leg=[-18,0,0],left_leg=[18,0,0])
    animation('rock',46,[(0,pose()),(14,rock),(26,rock),(30,thrown),
              (34,dict(thrown,left_arm=[-35,40,-8],body=[36,45,8])),(40,pose(body=[15,12,0])),(46,pose())])
    crouch=pose(body=[48,0,0],head=[24,0,0],hips=[-16,0,0],left_arm=[20,0,-25],right_arm=[20,0,25],
                 left_leg=[-32,0,0],right_leg=[-32,0,0],left_shin=[48,0,0],right_shin=[48,0,0],
                 root={'position':[0,-10,0]},skirt=[-25,0,0])
    animation('burrow',28,[(0,pose()),(10,crouch),(14,crouch),
              (20,dict(crouch,root={'position':[0,-35,4]},left_arm=[-70,0,-12],right_arm=[-70,0,12])),
              (28,dict(crouch,root={'position':[0,-86,6]}))])
    # The whole rig stays underground; a pair of surface horns has its own pivot.
    for n in ['surface_left_horn','surface_right_horn']:
        RIG[n]=dict(name=n,pivot=RIG[n.replace('surface_','')]['pivot'],parent='root',cubes=[])
    # Surface horns are separate geometry; ordinary bones are scaled with hips.
    for side in ['left','right']:
        RIG['surface_'+side+'_horn']['cubes']=copy.deepcopy(RIG[side+'_horn']['cubes'])
    animation('burrow_move',16,[(0,{'root':{'position':[0,0,0],'rotation':[0,0,0],'scale':[1,1,1]},
              'hips':{'scale':[0,0,0]},'surface_left_horn':{'position':[0,-65,0]},
              'surface_right_horn':{'position':[0,-65,0]}}),
              (8,{'hips':{'scale':[0,0,0]},'surface_left_horn':{'position':[0,-64,0]},
              'surface_right_horn':{'position':[0,-64,0]}}),
              (16,{'hips':{'scale':[0,0,0]},'surface_left_horn':{'position':[0,-65,0]},
              'surface_right_horn':{'position':[0,-65,0]}})],True)
    animation('emerge',26,[(0,dict(crouch,root={'position':[0,-78,0]})),
              (8,dict(overhead,root={'position':[0,2,0]})),(12,slam),
              (16,dict(slam,body=[58,0,0])),(26,pose())])
    animation('stagger',20,[(0,pose()),(4,pose(body=[-18,0,-12],head=[-20,0,8],
              left_arm=[-25,0,-25],right_arm=[-15,0,25],left_leg=[20,0,0],right_leg=[-18,0,0])),
              (9,pose(body=[24,0,8],head=[16,0,-5],left_forearm=[-40,0,0])),(20,pose())])
    animation('enrage',36,[(0,pose()),(10,dict(crouch,head=[22,0,0])),
              (16,pose(body=[-18,0,0],head=[-25,0,0],jaw=[28,0,0],
              left_arm=[-35,0,-35],right_arm=[-35,0,35],left_forearm=[-50,0,0],right_forearm=[-50,0,0])),
              (26,pose(body=[-10,0,0],jaw=[20,0,0],left_arm=[-25,0,-22],right_arm=[-25,0,22])),(36,pose())])
    animation('death',48,[(0,pose()),(9,pose(body=[-12,0,-8],head=[-18,0,8],jaw=[18,0,0])),
              (20,dict(crouch,body=[40,0,12],head=[25,0,0],root={'position':[0,-12,0]})),
              (32,dict(crouch,body=[72,0,8],head=[18,0,0],root={'position':[0,-32,0]},
                       left_arm=[-10,0,-30],right_arm=[-15,0,30])),
              (38,dict(crouch,body=[76,0,8],root={'position':[0,-34,0]})),
              (48,dict(crouch,body=[76,0,8],root={'position':[0,-82,0]}))])
    # Hide duplicate horns outside the underground loop, and reset hidden hips on exit.
    for name,a in ANIMS.items():
        if name.endswith('burrow_move'):
            continue
        for b in ['surface_left_horn','surface_right_horn']:
            a['bones'][b]={'scale':{'0.0':[0,0,0]}}
        a['bones']['hips'].setdefault('scale',{'0.0':[1,1,1]})
    ANIMS['animation.dai_gui.look'] = dict(loop=True,animation_length=1,bones={
        'head':{'rotation':['math.clamp(query.head_x_rotation, -25, 25)',
                            'math.clamp(query.head_y_rotation, -35, 35)',0]}})


def blockbench(doc):
    bb=copy.deepcopy(doc)
    bb['name']='dai_gui_geckolib'
    bb['meta'].update(model_format='geckolib_model',format='geckolib_model',animated=True)
    groups={}
    bb['elements']=[]
    for name,b in RIG.items():
        groups[name]=dict(name=name,origin=b['pivot'],uuid=identity(name),children=[],export=True)
        for index,e in enumerate(b['cubes']):
            e=copy.deepcopy(e)
            e['uuid']=identity(name+':'+str(index))
            e['origin']=b['pivot']
            groups[name]['children'].append(e['uuid'])
            bb['elements'].append(e)
    bb['outliner']=[]
    for name,b in RIG.items():
        (groups[b['parent']]['children'] if b['parent'] else bb['outliner']).append(groups[name])
    bb['animations']=[]
    for name,a in ANIMS.items():
        anim=dict(name=name,uuid=identity(name),loop='loop' if a['loop'] else 'once',
                  length=a['animation_length'],animators={},snapping=20)
        for bone,channels in a['bones'].items():
            animator=dict(name=bone,type='bone',keyframes=[])
            for channel,keys in channels.items():
                if isinstance(keys,list): keys={'0.0':keys}
                for time,vec in keys.items():
                    easing=vec.get('easing','linear') if isinstance(vec,dict) else 'linear'
                    if isinstance(vec,dict): vec=vec['vector']
                    animator['keyframes'].append(dict(channel=channel,time=float(time),
                         data_points=[dict(zip(['x','y','z'],vec))],interpolation='linear',
                         easing=easing,
                         uuid=identity(name+bone+channel+time)))
            anim['animators'][identity(bone)]=animator
        bb['animations'].append(anim)
    return bb


def write(path,data):
    path.parent.mkdir(parents=True,exist_ok=True)
    path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')


if __name__=='__main__':
    source=json.loads((ROOT/'docs/dai_gui.bbmodel').read_text(encoding='utf-8'))
    RIG=build_rig(source)
    make_animations()
    write(ASSETS/'geckolib/models/entity/dai_gui.geo.json',geometry(RIG))
    write(ASSETS/'geckolib/animations/entity/dai_gui.animation.json',{'format_version':'1.8.0','animations':ANIMS})
    write(ROOT/'docs/dai_gui_geckolib.bbmodel',blockbench(source))
    write(ROOT/'docs/dai_gui_timing.json',dict(transition_ticks=TRANSITION,**TIMINGS))
    java='package com.adventure_long;\n\n/** Generated by tools/build_dai_gui_gecko.py; times are server ticks. */\npublic final class DaiGuiTimings {\n    private DaiGuiTimings() {}\n'
    java+=f'    public static final int TRANSITION = {TRANSITION};\n'
    java+=''.join(f'    public static final int {k} = {v};\n' for k,v in TIMINGS.items())+'}\n'
    (ROOT/'src/main/java/com/adventure_long/DaiGuiTimings.java').write_text(java,encoding='utf-8')
    print(f'Built {len(RIG)} bones, {sum(len(b["cubes"]) for b in RIG.values())} cubes, {len(ANIMS)} animations.')
