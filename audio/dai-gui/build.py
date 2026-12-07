"""Render local Dai Gui sound assets and timing-correct auditions from existing server timing constants."""
import sys,re,json,hashlib
from pathlib import Path
SKILL=Path('C:/Users/26283/.codex/skills/procedural-sfx/scripts')
sys.path.insert(0,str(SKILL))
from sfxkit import SR,np,reseed,true_peak,write_wav
from analyze import describe
import importlib.util,soundfile as sf
R=Path(__file__).resolve().parents[2];O=Path(__file__).resolve().parent;A=R/'src/main/resources/assets/adventure_long';D=A/'sounds/dai_gui';D.mkdir(parents=True,exist_ok=True)
spec=importlib.util.spec_from_file_location('dai_gui_recipes',O/'recipes.py');custom=importlib.util.module_from_spec(spec);spec.loader.exec_module(custom)
# event: recipe, variants, export gain, subtitle zh, subtitle en
EVENTS={
'ambient':('stone_stress',3,.36,'岩层低鸣','Stone creaks'),
'spawn':('stone_stress',1,.65,'岩土中现身','Emerges through stone'),
'alert':('stone_stress',1,.56,'岩甲震颤警戒','Stone armor warns'),
'step':('rock',3,.5,'沉重碎石脚步','Heavy gravel step'),
'enrage':('stone_stress',1,.66,'暴怒岩层共振','Enraged stone resonance'),
'stomp':('rock',1,.68,'重踏震地','Earth-shaking stomp'),
'swing':('stone_motion',2,.48,'挥动岩臂','Stone arm swings'),
'melee_hit':('rock',2,.61,'岩拳重击','Stone fist strikes'),
'horn_hit':('rock',1,.65,'岩角撞击','Stone horn strikes'),
'crack_charge':('grind',1,.46,'地裂蓄力','Ground fracture charges'),
'crack':('rock',2,.71,'大地裂开','Earth fractures'),
'pillar_charge':('grind',1,.47,'岩柱隆起蓄力','Stone pillar charges'),
'pillar':('rock',1,.69,'岩柱破土','Stone pillar erupts'),
'rock_lift':('grind',2,.52,'抓起凝聚巨石','Boulder gathers'),
'rock_throw':('stone_motion',2,.6,'甩出巨石','Boulder thrown'),
'rock_impact':('rock',3,.71,'巨石落点崩碎','Boulder shatters'),
'burrow_charge':('grind',1,.46,'钻地前岩土松动','Soil loosens'),
'burrow_enter':('grind',1,.6,'钻入大地','Burrows underground'),
'burrow_move':('grind',3,.48,'地下掘行','Tunnels beneath ground'),
'emerge':('rock',2,.71,'破土冲击','Erupts from the ground'),
'hurt':('stone_stress',3,.53,'岩甲受击裂响','Stone armor cracks'),
'stagger':('stone_stress',1,.45,'岩甲错动硬直','Stone armor staggers'),
'death':('stone_stress',1,.63,'岩躯瓦解','Stone body fractures'),
'death_impact':('rock',1,.72,'倒地崩塌碎石','Stone body collapses')}
manifest=[];sounds=json.loads((A/'sounds.json').read_text(encoding='utf-8'));waves={}
for event,(recipe,count,gain,zh,en) in EVENTS.items():
 files=[]
 for take in range(1,count+1):
  seed=int.from_bytes(hashlib.sha256((event+str(take)).encode()).digest()[:4],'little');reseed(seed)
  name=event+'_'+str(take) if count>1 else event
  x=getattr(custom,recipe)(kind=event)*gain
  peak=true_peak(x).max()
  if peak>.79:x*=.79/peak
  sf.write(O/(name+'.wav'),x,SR,subtype='PCM_16');sf.write(D/(name+'.ogg'),x,SR,format='OGG',subtype='VORBIS')
  y,sr=sf.read(D/(name+'.ogg'));assert sr==SR and np.isfinite(y).all() and true_peak(y).max()<.95
  m=describe(y);assert not np.isnan(m['t20']),(name,'tail remains loud at end')
  manifest.append({'event':event,'file':name,'recipe':recipe,'args':{'kind':event},'status':'new','seed':seed,'gain':gain,'duration':len(x)/SR,'peak_dbfs':float(m['peak']),'rms_dbfs':float(m['rms']),'centroid_hz':float(m['centroid']),'t20_ms':float(m['t20'])})
  files.append({'name':'adventure_long:dai_gui/'+name,'attenuation_distance':24 if event in ['spawn','crack','pillar','emerge','enrage','death_impact'] else 16})
  if take==1:waves[event]=x
 sounds['dai_gui_'+event]={'subtitle':'subtitles.adventure_long.dai_gui_'+event,'sounds':files}
 print(event,count,'file(s)',round(len(x)/SR,2),'s')
(A/'sounds.json').write_text(json.dumps(sounds,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
for lang,which in [('zh_cn',3),('en_us',4)]:
 p=A/'lang'/(lang+'.json');data=json.loads(p.read_text(encoding='utf-8'))
 for event,values in EVENTS.items():data['subtitles.adventure_long.dai_gui_'+event]=('地魁：' if lang=='zh_cn' else 'Dai Gui: ')+values[which]
 p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
(O/'manifest.json').write_text(json.dumps(manifest,indent=2)+'\n',encoding='utf-8')
# A compact preview, one representative from each key action, with short gaps.
parts=[]
for event in ['ambient','step','melee_hit','crack_charge','crack','pillar','rock_lift','rock_throw','rock_impact','burrow_enter','burrow_move','emerge','enrage','stomp','hurt','death','death_impact']:
 parts.extend([waves[event],np.zeros(round(SR*.35))])
sf.write(O/'dai-gui-audition.wav',np.concatenate(parts),SR,subtype='PCM_16')
# Scripted timing demonstrations derive impact times from the very same Java tick constants.
timing={name:int(ticks) for name,ticks in re.findall(r'int (\w+) = (\d+);',(R/'src/main/java/com/adventure_long/DaiGuiTimings.java').read_text())}
events=[]
def cue(event,t,name):events.append({'t':round(t,4),'type':EVENTS[event][0],'args':{'kind':event},'gain':EVENTS[event][2],'name':name,'bus':'sfx'})
cue('crack_charge',0,'Crack warning');cue('crack',timing['CRACK_HIT']/20,'Ground fractures')
base=3.3;cue('pillar_charge',base,'Pillar warning');cue('pillar',base+timing['PILLAR_HIT']/20,'Pillar erupts')
base=6.7;cue('rock_lift',base,'Boulder lift');cue('rock_throw',base+timing['ROCK_HIT']/20,'Boulder release');cue('rock_impact',base+timing['ROCK_HIT']/20+8/1.35/20,'Boulder impact at 8 blocks')
base=10.8;cue('burrow_charge',base,'Burrow warning');cue('burrow_enter',base+timing['BURROW_WINDUP']/20,'Entering ground')
travel=base+(timing['BURROW_WINDUP']+timing['BURROW_ENTER_LENGTH'])/20
for i in range(3):cue('burrow_move',travel+i*.5,'Underground movement')
cue('emerge',travel+1.5+timing['EMERGE_HIT']/20,'Emergence impact')
base=16.5;cue('enrage',base,'Enrage');cue('stomp',base+16/20,'Enrage stomp')
base=19;cue('death',base,'Death fractures');cue('death_impact',base+timing['DEATH_IMPACT']/20,'Death collapse')
(O/'events.json').write_text(json.dumps({'dur':22.8,'events':events},indent=2)+'\n',encoding='utf-8')
# Every newly authored recipe needs a listening review; provide the complete asset table.
lines=['# 地魁音效试听表','','所有配方状态为new：已做数值检查，尚未经用户试听确认，不标为tuned。','', '| 声音 | 配方 | 参数 | 状态 | 触发 | 试听文件 |','| --- | --- | --- | --- | --- | --- |']
for event,(recipe,count,gain,zh,en) in EVENTS.items():
 row=next(m for m in manifest if m['event']==event)
 lines.append(f"| {zh} | {recipe} | kind={event} | new | 对应服务端行为点；见events.json的示范时间 | {row['file']}.wav |")
(O/'audition-table.md').write_text('\n'.join(lines)+'\n',encoding='utf-8')
print('Rendered',len(manifest),'assets for',len(EVENTS),'events; no external API or samples.')
