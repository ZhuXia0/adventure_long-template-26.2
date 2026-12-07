"""Exactly ten mono Vorbis game assets, reused by pitch/volume at related actions."""
from pathlib import Path
import sys,json,hashlib,re,importlib.util
sys.path.insert(0,'C:/Users/26283/.codex/skills/procedural-sfx/scripts')
from sfxkit import SR,np,reseed,true_peak_db
from analyze import describe
import soundfile as sf
R=Path(__file__).resolve().parents[2];O=Path(__file__).resolve().parent;A=R/'src/main/resources/assets/adventure_long'
spec=importlib.util.spec_from_file_location('pokong_recipes',O/'recipes.py');mod=importlib.util.module_from_spec(spec);spec.loader.exec_module(mod)
# No extra takes. Variations are made by the existing game's pitch and gain controls.
SOUNDS={
'ambient':(.34,'沉重腹腔低鸣','Deep belly rumble'),
'roar':(.62,'低沉厚重吼声','Deep heavy roar'),
'hurt':(.53,'沉闷受击','Muffled heavy hurt'),
'step':(.58,'沉重落步','Massive footfall'),
'attack':(.62,'重拳撞击','Heavy body impact'),
'death':(.62,'沉沉倒下','Mass collapses'),
'charge':(.48,'压力蓄积','Pressure gathers'),
'bounce':(.65,'腹部弹力回震','Heavy belly rebound'),
'rock_throw':(.57,'沉重抛石','Heavy boulder thrown'),
'crash':(.72,'山体砸地','Mountain slams down')}
sounds=json.loads((A/'sounds.json').read_text(encoding='utf-8'));manifest=[];segments=[]
for kind,(gain,zh,en) in SOUNDS.items():
    seed=int.from_bytes(hashlib.sha256(('po-kong/'+kind).encode()).digest()[:4],'little');reseed(seed)
    x=mod.pokong(kind=kind)*gain;peak=true_peak_db(x)
    if peak>-2:x*=10**((-2-peak)/20)
    sf.write(O/(kind+'.wav'),x,SR,subtype='PCM_16');path=A/'sounds'/('po_kong_'+kind+'.ogg');sf.write(path,x,SR,format='OGG',subtype='VORBIS')
    y,sr=sf.read(path);m=describe(y);assert np.isfinite(y).all() and not np.isnan(m['t20']) and true_peak_db(y)<-.5
    manifest.append({'name':kind,'seed':seed,'gain':gain,'seconds':len(x)/SR,'true_peak_db':true_peak_db(y),'centroid_hz':m['centroid'],'rms_db':m['rms'],'t20_ms':m['t20'],'status':'new'})
    sounds['po_kong_'+kind]={'subtitle':'subtitles.adventure_long.po_kong_'+kind,'sounds':[{'name':'adventure_long:po_kong_'+kind,'attenuation_distance':24 if kind in ['roar','crash','death'] else 16}]}
    segments.extend([x,np.zeros(round(SR*.35))]);print(kind,round(len(x)/SR,2),'s,',round(true_peak_db(y),2),'dBTP')
(A/'sounds.json').write_text(json.dumps(sounds,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
for lang,idx in [('zh_cn',1),('en_us',2)]:
    p=A/'lang'/(lang+'.json');d=json.loads(p.read_text(encoding='utf-8'))
    for kind,values in SOUNDS.items():d['subtitles.adventure_long.po_kong_'+kind]=('波刚：' if lang=='zh_cn' else 'Po Kong: ')+values[idx]
    p.write_text(json.dumps(d,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
(O/'manifest.json').write_text(json.dumps(manifest,indent=2)+'\n',encoding='utf-8')
sf.write(O/'po-kong-audition.wav',np.concatenate(segments),SR,subtype='PCM_16')
# One preview for every core sound. All recipes remain new until the user's listening feedback.
events=[];cursor=0
for kind,(gain,zh,en) in SOUNDS.items():
    events.append({'t':round(cursor,3),'type':'pokong','args':{'kind':kind},'name':en,'gain':gain,'bus':'sfx'})
    cursor+=next(x['seconds'] for x in manifest if x['name']==kind)+.35
(O/'events.json').write_text(json.dumps({'dur':round(cursor,3),'events':events},indent=2)+'\n',encoding='utf-8')
lines=['# 波刚十个核心音效','','| 声音 | 配方 | 参数 | 状态 | 试听 |','| --- | --- | --- | --- | --- |']
for kind,(_,zh,en) in SOUNDS.items():lines.append(f'| {zh} | pokong | kind={kind} | new | [试听]({(O/(kind+".wav")).as_posix()}) |')
(O/'audition-table.md').write_text('\n'.join(lines)+'\n',encoding='utf-8')
print('Exactly ten game sound assets; no external API, no added variants.')
