"""Original procedural foley: cloth rustle and granular shadow dissolution, no vanilla samples."""
from pathlib import Path
import sys,json
sys.path.insert(0,'E:/MINECRAFT工作区/audio-tools')
import numpy as np
from scipy.signal import butter,sosfilt
import soundfile as sf
R=Path(__file__).resolve().parents[2];O=Path(__file__).resolve().parent
D=R/'src/main/resources/assets/adventure_long/sounds/shadow_ninja';D.mkdir(parents=True,exist_ok=True)
SR=44100
rng=np.random.default_rng(42077)
def band(x,lo,hi):return sosfilt(butter(3,[lo,hi],fs=SR,btype='bandpass',output='sos'),x)
def export(name,x):
 x=np.tanh(x);x=x/(max(abs(x))+.00001)*.64
 # Tiny end fades avoid a click, including at the tail of the last grain.
 fade=min(len(x)//4,441);x[:fade]*=np.linspace(0,1,fade);x[-fade:]*=np.linspace(1,0,fade)
 sf.write(D/(name+'.ogg'),x,SR,format='OGG',subtype='VORBIS')
 sf.write(O/(name+'.wav'),x,SR,subtype='PCM_16')
 decoded,sr=sf.read(D/(name+'.ogg'));assert sr==SR and np.isfinite(decoded).all() and max(abs(decoded))<1
 print(name,'seconds',round(len(x)/SR,2),'peak',round(max(abs(decoded)),3))
for i in range(3):
 t=np.arange(int(SR*.34))/SR
 envelope=(np.exp(-((t-.065)/.044)**2)+.65*np.exp(-((t-.19)/.065)**2))
 x=band(rng.normal(size=len(t)),1300,9500)*envelope*(.7+.3*np.sin(2*np.pi*(37+i*4)*t))
 export('hurt_'+str(i+1),x)
for name,seconds in [('dissolve',1.12),('death',1.9)]:
 t=np.arange(int(SR*seconds))/SR;u=t/seconds
 white=rng.normal(size=len(t));high=band(white,700,7200);low=band(white,90,1100)
 # Air being drawn into a shadow: crisp start becomes darker and increasingly diffuse.
 env=(1-np.exp(-t/.035))*np.maximum(0,1-u)**1.9
 grain=.6+.22*np.sin(2*np.pi*(27*t-5*t*t))+.18*np.sin(2*np.pi*71*t)
 air=(high*(1-u)**1.5+low*(.3+.8*u))*grain
 phase=2*np.pi*(112*t-27*t*t/seconds)
 tone=.07*np.sin(phase)+.025*np.sin(phase*1.39)
 export(name,(air+tone)*env)
p=R/'src/main/resources/assets/adventure_long/sounds.json';data=json.loads(p.read_text(encoding='utf-8'))
for event,files in [('hurt',['hurt_1','hurt_2','hurt_3']),('dissolve',['dissolve']),('death',['death'])]:
 data['shadow_ninja_'+event]={'subtitle':'subtitles.adventure_long.shadow_ninja_'+event,'sounds':[{'name':'adventure_long:shadow_ninja/'+s} for s in files]}
p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
for lang,labels in [('zh_cn',['暗影忍者：沙沙声','暗影忍者：融入暗影','暗影忍者：消散']),('en_us',['Shadow Ninja rustles','Shadow Ninja dissolves','Shadow Ninja fades away'])]:
 p=R/('src/main/resources/assets/adventure_long/lang/'+lang+'.json');data=json.loads(p.read_text(encoding='utf-8'))
 for event,label in zip(['hurt','dissolve','death'],labels):data['subtitles.adventure_long.shadow_ninja_'+event]=label
 p.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
