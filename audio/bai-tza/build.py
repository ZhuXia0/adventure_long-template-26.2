"""Bai Tza: original formant-synth siren calls, serpent hiss and physical water magic.
No dialogue, vanilla samples, external recordings or model API calls.
"""
from pathlib import Path
import sys,json
sys.path.insert(0,'E:/MINECRAFT工作区/audio-tools')
import numpy as np
from scipy.signal import butter,sosfilt
import soundfile as sf
R=Path(__file__).resolve().parents[2];O=Path(__file__).resolve().parent
D=R/'src/main/resources/assets/adventure_long/sounds/bai_tza';D.mkdir(parents=True,exist_ok=True)
SR=44100;rng=np.random.default_rng(55014);renders={}
def time(sec):return np.arange(round(sec*SR))/SR
def band(x,low,high):return sosfilt(butter(3,[low,high],fs=SR,btype='bandpass',output='sos'),x)
def envelope(t,attack=.05,power=1.4):return (1-np.exp(-t/attack))*np.maximum(0,1-t/(len(t)/SR))**power
def reverb(x,wet=.2):
 out=np.pad(x,(0,int(SR*.32)))
 for delay,gain in [(.047,.6),(.091,.38),(.153,.26),(.237,.17),(.31,.1)]:
  n=int(delay*SR);out[n:n+len(x)]+=x*wet*gain
 return out
def voice(sec,notes,formants=(650,1250,2700),rough=0):
 t=time(sec);u=t/sec
 pitch=np.interp(u,np.linspace(0,1,len(notes)),notes)*(1+.014*np.sin(2*np.pi*5.2*t))
 phase=2*np.pi*np.cumsum(pitch)/SR;x=np.zeros(len(t))
 for h in range(1,25):
  f=pitch*h;amp=.12/h**1.3
  for center,width,gain in [(formants[0],180,1),(formants[1],230,.55),(formants[2],430,.17)]:amp+=gain*np.exp(-.5*((f-center)/width)**2)/max(h,.5)
  x+=amp*np.sin(phase*h+.14*h)
 x*=.9+.1*np.sin(2*np.pi*3.7*t)
 x+=rough*band(rng.normal(size=len(t)),1500,9000)
 return x*envelope(t,.055,1.2)
def hiss(sec,anger=False):
 t=time(sec);u=t/sec;n=rng.normal(size=len(t))
 breath=band(n,1700,10500)*(1-u)+band(n,500,3200)*u
 pulse=.62+.38*np.maximum(0,np.sin(2*np.pi*(17*t+3*t*t)))
 return breath*pulse*envelope(t,.04 if anger else .08,1.1)
def bubbles(sec,strength=1):
 t=time(sec);x=np.zeros(len(t))
 for start in rng.uniform(.01,max(.02,sec-.08),max(3,int(sec*24))):
  k=int(start*SR);n=min(len(x)-k,int(SR*rng.uniform(.025,.08)));tt=np.arange(n)/SR;f=rng.uniform(350,2000)
  x[k:k+n]+=.17*strength*np.sin(2*np.pi*(f*tt+f*4*tt*tt))*np.exp(-tt*rng.uniform(40,85))
 return x
def water(sec,kind):
 t=time(sec);u=t/sec;n=rng.normal(size=len(t));low=band(n,80,1800);spray=band(n,1800,9500)
 if kind=='launch':
  env=(1-np.exp(-t/.003))*np.exp(-t*7);pressure=np.sin(2*np.pi*(180*t-95*t*t))*np.exp(-t*13)
  return (low*.7+spray*.3)*env+pressure*.28+bubbles(sec,.5)
 if kind=='draw':return (low*(.4+.6*u)+spray*.2)*envelope(t,.14,.6)+bubbles(sec,.6)
 if kind=='sweep':return (low*.65+spray*.35)*(np.sin(np.pi*u)**1.2)+bubbles(sec,.7)
 if kind=='orb':return low*.45*envelope(t,.12,.8)+bubbles(sec,1.8)+.1*np.sin(2*np.pi*(320*t+55*t*t))*envelope(t,.1,2)
 if kind=='feed':return (low*.55+spray*.12)*(np.exp(-((t-.06)/.04)**2)+.5*np.exp(-((t-.24)/.08)**2))+bubbles(sec,1)
 return low*envelope(t,.18,1)+bubbles(sec,.7)
def export(name,x,peak=.63):
 x=reverb(x,.18 if 'ambient' in name or name in ['spawn','death','ritual'] else .07)
 x=np.tanh(x);x*=peak/(np.max(np.abs(x))+1e-9)
 ramp=min(int(.012*SR),len(x)//4);x[:ramp]*=np.linspace(0,1,ramp);x[-ramp:]*=np.linspace(1,0,ramp)
 sf.write(D/(name+'.ogg'),x,SR,format='OGG',subtype='VORBIS');sf.write(O/(name+'.wav'),x,SR,subtype='PCM_16')
 decoded,sr=sf.read(D/(name+'.ogg'));assert sr==SR and np.isfinite(decoded).all() and max(abs(decoded))<.96
 renders[name]=x;print(name,round(len(x)/SR,2),'sec, peak',round(max(abs(decoded)),3))
for i,notes in enumerate([(310,370,415,350,295),(350,415,465,390,330),(280,350,390,330,277)],1):export('ambient_'+str(i),voice(2.1,notes)+.08*hiss(2.1),.4)
export('spawn',voice(2.8,[210,280,370,440,330])+.22*water(2.8,'draw'),.65)
export('alert',voice(.8,[310,560,470],rough=.09),.57)
export('enrage',voice(2.4,[310,520,690,410,210],rough=.12)+.55*hiss(2.4,True),.72)
export('charge',water(.75,'draw')+.23*voice(.75,[260,430,520]),.5)
export('draw',water(.7,'draw')+.15*hiss(.7),.57)
export('tether',water(.6,'sweep')+.12*voice(.6,[570,310,230]),.61)
export('surge',water(.65,'launch'),.72)
export('liquefy',water(.85,'sweep')+.12*hiss(.85),.61)
export('orb',water(1.25,'orb')+.16*voice(1.25,[320,440,490,330]),.6)
export('ritual',voice(2.4,[220,277,330,415,277])+.27*water(2.4,'draw'),.6)
export('ritual_pulse',water(.85,'orb')+.09*voice(.85,[190,240,190]),.46)
export('feed',water(.48,'feed'),.54)
for i in range(1,4):export('hurt_'+str(i),voice(.43,[490+i*16,350,280],rough=.12)+.18*hiss(.43),.57)
export('death',voice(2.7,[600,470,350,240,130],rough=.06)+.3*water(2.7,'draw'),.69)
# Event alternatives are variations, never simultaneous layers. Quiet original water ambience may remain in vanilla swimming.
events={'ambient':['ambient_1','ambient_2','ambient_3'],'hurt':['hurt_1','hurt_2','hurt_3']}
for key in ['spawn','alert','enrage','charge','draw','tether','surge','liquefy','orb','ritual','ritual_pulse','feed','death']:events[key]=[key]
p=R/'src/main/resources/assets/adventure_long/sounds.json';data=json.loads(p.read_text(encoding='utf-8'))
for key,names in events.items():data['bai_tza_'+key]={'subtitle':'subtitles.adventure_long.bai_tza_'+key,'sounds':[{'name':'adventure_long:bai_tza/'+name,'attenuation_distance':24 if key in ['enrage','spawn','death','ritual'] else 16} for name in names]}
p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
zh=['空灵低吟','受伤尖嘶','自深水现身','警戒尖鸣','暴怒蛇嘶','水魔力汇聚','潮水吸引','水鞭缠绕','高压水弹释放','液化掠游','水牢凝结','塞壬唤潮','潮汐脉动','吞食水生生物','哀鸣溶散']
en=['Siren hums','Hisses in pain','Emerges from the depths','Siren warns','Enraged serpent hiss','Water magic gathers','Tide draws inward','Water tether lashes','Pressurized water bursts','Liquid rush','Water cage forms','Siren calls the tide','Tide pulses','Aquatic prey devoured','Siren fades away']
keys=['ambient','hurt','spawn','alert','enrage','charge','draw','tether','surge','liquefy','orb','ritual','ritual_pulse','feed','death']
for lang,labels in [('zh_cn',zh),('en_us',en)]:
 p=R/('src/main/resources/assets/adventure_long/lang/'+lang+'.json');data=json.loads(p.read_text(encoding='utf-8'))
 for key,label in zip(keys,labels):data['subtitles.adventure_long.bai_tza_'+key]=('芭莎：' if lang=='zh_cn' else 'Bai Tza: ')+label
 p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
# A short, ordered audition reel: quiet siren / warning / hiss / charge / cast / cage / liquid / death.
parts=[]
for name in ['ambient_1','alert','enrage','charge','surge','tether','orb','liquefy','feed','death']:
 parts.extend([renders[name],np.zeros(int(SR*.5))])
sf.write(O/'bai-tza-audition.wav',np.concatenate(parts),SR,subtype='PCM_16')
(O/'manifest.json').write_text(json.dumps({k:{'seconds':round(len(v)/SR,3),'sample_rate':SR,'channels':1,'source':'original procedural synthesis'} for k,v in renders.items()},indent=2)+'\n',encoding='utf-8')
