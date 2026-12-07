"""Project recipes: stone transients, heavy bodies, granular tails. All are new / not ear-tuned."""
import sys
from pathlib import Path
sys.path.insert(0,str(Path('C:/Users/26283/.codex/skills/procedural-sfx/scripts')))
from sfxkit import *

def _finish(x,v):
    attack=min(n_(.002),len(x)//4);tail=min(n_(.07),len(x)//3);x=x.copy();x[:attack]*=np.linspace(0,1,attack);x[-tail:]*=np.linspace(1,0,tail)**2
    return norm(hp(x,28))*v

def _chips(d,count=16,size=1):
    x=np.zeros(n_(d))
    for _ in range(count):
        at=uniform(.015,max(.02,d*.8));length=min(uniform(.015,.065),d-at);k=n_(at);tt=t_(length)
        fragment=(bp(noise(length),650*size,6500)*.7+np.sin(2*np.pi*uniform(450,2100)*tt)*.12)*env_exp(length,uniform(.003,.014))
        end=min(len(x),k+len(fragment));x[k:end]+=fragment[:end-k]*uniform(.12,.5)*(1-at/d)
    return x

def _impact(d,size=1,grit=1):
    tt=t_(d);pitch=uniform(.91,1.09)
    attack=bp(noise(d),1700,8500)*env_ad(d,.0007,.008)*.42*grit
    body=(sweep(105/size*pitch,48/size*pitch,d)*.48+lp(noise(d),480)*.8)*env_ad(d,.0025,.095*size)
    resonance=np.zeros(len(tt))
    for f in [260,470,830]:resonance+=np.sin(2*np.pi*f*pitch/size*tt)*np.exp(-tt/(.035*size))*.07
    tail=bp(noise(d),190,2600)*env_ad(d,.015,.16*size)*.11
    return attack+body+resonance+tail+_chips(d,int(12*grit),1/size)*.45

def rock(v=1.0,kind='crack'):
    """Dry rock fractures with heavy low bodies and short granular debris, distinct per action."""
    durations={'step':.32,'melee_hit':.4,'horn_hit':.5,'crack':.9,'pillar':1.0,'rock_impact':.9,'emerge':1.05,'stomp':.72,'death_impact':1.15}
    d=durations[kind];tt=t_(d)
    if kind=='step':x=_impact(d,.65,.45)*.65+bp(noise(d),350,3200)*env_ad(d,.003,.045)*.2
    elif kind=='melee_hit':x=_impact(d,.9,.65)
    elif kind=='horn_hit':x=_impact(d,1.05,1.3)+bp(noise(d),800,2800)*env_exp(d,.035)*.18
    elif kind=='crack':
        x=_impact(d,1.2,1.6)
        for at in [.055,.12,.215]:
            tail=_impact(d-at,.85,1.5)*uniform(.18,.32);k=n_(at);x[k:k+len(tail)]+=tail
    elif kind=='pillar':x=_impact(d,1.3,.8)+lp(brown(d),250)*env_ad(d,.075,.2)*.6+_chips(d,32)*.65
    elif kind=='rock_impact':x=_impact(d,1.4,1.8)+_chips(d,26)*.6
    elif kind=='emerge':x=_impact(d,1.65,1.6)+lp(brown(d),210)*env_ad(d,.02,.26)*.65+_chips(d,35)*.6
    elif kind=='stomp':x=_impact(d,1.7,.7)+sweep(75,38,d)*env_ad(d,.006,.2)*.45
    else:x=_impact(d,1.8,1.7)+_chips(d,52)*.7+lp(brown(d),200)*env_ad(d,.025,.27)*.55
    return _finish(x,v)

def grind(v=1.0,kind='crack_charge'):
    """Layered stone stress or soil grinding, with different envelopes for lifting and burrowing."""
    durations={'crack_charge':.92,'pillar_charge':1.04,'rock_lift':1.24,'burrow_charge':.64,'burrow_enter':.66,'burrow_move':.43}
    d=durations[kind];tt=t_(d);u=tt/d
    slow=lp(brown(d),210);friction=bp(noise(d),190,2400);pulse=.55+.45*np.sin(2*np.pi*uniform(16,32)*tt)**2
    if kind in ['crack_charge','pillar_charge','burrow_charge']:
        env=np.minimum(1,tt/.09)*(1-u)**.6
        rise=.35+.65*u
        x=(slow*.65+friction*pulse*.18)*env*rise
        x+=sweep(uniform(48,60),84 if kind=='pillar_charge' else 65,d)*env*.09
        x+=_chips(d,6)*.13
    elif kind=='rock_lift':
        env=np.sin(np.pi*u)**.65
        x=(slow*.6+friction*pulse*.3)*env+_chips(d,36)*.55
    else:
        env=np.sin(np.pi*u)**(.7 if kind=='burrow_enter' else 1.2)
        x=(slow*.7+friction*pulse*.32)*env+_chips(d,14)*.2
        if kind=='burrow_enter':x+=_impact(d,1.1,.6)*.35
    return _finish(x,v)

def stone_motion(v=1.0,kind='swing'):
    """Heavy air displacement plus loose stone grit: short fist sweep or heavier thrown boulder."""
    d=.22 if kind=='swing' else .46;tt=t_(d);u=tt/d
    x=(bp(noise(d),350,3400)*(1-u)+bp(noise(d),100,1200)*u)*np.sin(np.pi*u)**1.5
    if kind=='rock_throw':x=x*.7+_chips(d,9)*.3+sweep(155,65,d)*env_ad(d,.03,.1)*.15
    return _finish(x,v)

def stone_stress(v=1.0,kind='ambient'):
    """Nonverbal earth demon: geological creaks, low stone resonance and falling grit, no animal samples."""
    durations={'ambient':1.55,'spawn':1.45,'alert':.8,'enrage':.78,'hurt':.34,'stagger':.44,'death':1.4}
    d=durations[kind];tt=t_(d);u=tt/d
    stress=bp(noise(d),170,1250)*(.55+.45*np.sin(2*np.pi*uniform(22,38)*tt)**2)
    low=lp(brown(d),180);tone=sweep(uniform(65,85),40 if kind=='death' else 90,d)
    if kind=='ambient':x=(stress*.1+low*.38+tone*.035)*np.sin(np.pi*u)**1.5+_chips(d,6)*.1
    elif kind=='spawn':x=(low*.6+stress*.22)*np.sin(np.pi*u)**.8+_chips(d,35)*.45+_impact(d,1.3,.7)*.4
    elif kind=='alert':x=(stress*.6+low*.45+tone*.09)*env_ad(d,.07,.17)+_chips(d,9)*.15
    elif kind=='enrage':x=(stress*.5+low*.7+tone*.14)*np.sin(np.pi*u)**.65+_chips(d,18)*.3
    elif kind=='hurt':x=_impact(d,.65,1.1)*.75+stress*env_ad(d,.004,.055)*.3
    elif kind=='stagger':x=stress*env_ad(d,.006,.08)*.55+_chips(d,12)*.5
    else:x=(low*.6+stress*.35+tone*.13)*np.sin(np.pi*u)**.9+_chips(d,35)*.45
    return _finish(x,v)
