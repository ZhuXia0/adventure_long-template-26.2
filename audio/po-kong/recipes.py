"""Ten new local Po Kong sounds: heavy, low, rounded mass with a damped belly rebound."""
import sys
from pathlib import Path
sys.path.insert(0,'C:/Users/26283/.codex/skills/procedural-sfx/scripts')
from sfxkit import *

def _finish(x,v):
    a=min(n_(.004),len(x)//4);f=min(n_(.09),len(x)//3);x=x.copy();x[:a]*=np.linspace(0,1,a);x[-f:]*=np.linspace(1,0,f)**2
    return norm(hp(x,30))*v

def _mass(d,f=60):
    t=t_(d)
    bass=sweep(f,f*.62,d)*env_ad(d,.007,.19)*.7
    # The 120/200Hz body carries the weight on speakers that cannot reproduce deep bass.
    body=(np.sin(2*np.pi*f*2*t)*.5+np.sin(2*np.pi*f*3.2*t)*.3)*env_ad(d,.006,.11)
    return bass+body+lp(noise(d),520)*env_ad(d,.006,.09)*.7

def pokong(v=1.0,kind='step'):
    """Heavy soft mass, deep breathing and pressure; a low damped rebound instead of a thin metal spring."""
    durations={'ambient':1.7,'roar':1.35,'hurt':.44,'step':.62,'attack':.5,'death':1.35,'charge':1.4,'bounce':.7,'rock_throw':.58,'crash':1.15}
    d=durations[kind];t=t_(d);u=t/d
    if kind=='ambient':
        x=(lp(brown(d),180)*.6+bp(noise(d),170,650)*.1+np.sin(2*np.pi*67*t)*.06)*np.sin(np.pi*u)**1.3
    elif kind=='roar':
        growl=bp(noise(d),95,1150)*(.65+.35*np.sin(2*np.pi*29*t)**2)
        pitch=68-22*u+3*np.sin(2*np.pi*4*t);phase=2*np.pi*np.cumsum(pitch)/SR
        voiced=np.sin(phase)*.18+np.sin(phase*2)*.12+np.sin(phase*3)*.06
        x=(growl*.55+voiced+lp(brown(d),180)*.5)*env_ad(d,.06,.31)
    elif kind=='hurt':
        x=_mass(d,78)*.8+bp(noise(d),160,850)*env_ad(d,.01,.08)*.35
    elif kind=='step':
        x=_mass(d,57)+bp(noise(d),320,2100)*env_ad(d,.008,.06)*.14+lp(brown(d),180)*env_ad(d,.03,.17)*.22
    elif kind=='attack':
        x=_mass(d,78)*.9+bp(noise(d),450,2800)*env_ad(d,.002,.025)*.23
    elif kind=='death':
        x=(lp(brown(d),230)*.65+bp(noise(d),120,850)*.2+sweep(98,40,d)*.13)*np.sin(np.pi*u)**.8
    elif kind=='charge':
        # Broad pressure and low body strain, shaped to resolve before the existing hit frame.
        env=np.sin(np.pi*u)**.8
        x=(lp(brown(d),220)*.65+bp(noise(d),130,1200)*.16+sweep(65,100,d)*.1)*env
    elif kind=='bounce':
        f=104-42*u+22*np.sin(2*np.pi*5.8*t)*np.exp(-t*3.5)
        phase=2*np.pi*np.cumsum(f)/SR
        rebound=(np.sin(phase)*.6+np.sin(phase*2.02)*.26+np.sin(phase*3)*.13)*env_ad(d,.012,.21)
        x=rebound+_mass(d,58)*.45+bp(noise(d),180,1100)*env_ad(d,.006,.05)*.18
    elif kind=='rock_throw':
        x=(bp(noise(d),160,1900)*.6+lp(brown(d),200)*.35)*np.sin(np.pi*u)**1.3+sweep(160,65,d)*env_ad(d,.03,.1)*.12
    else:
        x=_mass(d,49)*1.1+lp(brown(d),210)*env_ad(d,.02,.23)*.6
        for at in [.1,.17,.29]:
            length=d-at;k=n_(at);x[k:]+=bp(noise(length),400,2500)*env_ad(length,.002,.03)*.13
    return _finish(x,v)
