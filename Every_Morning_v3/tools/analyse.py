import sys, numpy as np, librosa
p=sys.argv[1]
y,sr=librosa.load(p,sr=22050,mono=True)
perc=librosa.effects.percussive(y)
env=librosa.onset.onset_strength(y=perc,sr=sr)
tempo,beats=librosa.beat.beat_track(onset_envelope=env,sr=sr,units='time')
rms=librosa.feature.rms(y=y,hop_length=2205)[0]  # 0.1 s
db=20*np.log10(rms+1e-9); t=np.arange(len(rms))*0.1
print(f"{p}: {len(y)/sr:.1f}s tempo {float(np.atleast_1d(tempo)[0]):.1f} beats {len(beats)}")
# RMS per 5 s block
blk=50
line=[]
for i in range(0,len(db),blk):
    line.append(f"{i/10:5.0f}s {np.mean(db[i:i+blk]):6.1f}")
print(" | ".join(line))
# silences > 0.4s below -45 dB rel max
thr=db.max()-40; s=db<thr; runs=[];st=None
for i,v in enumerate(s):
    if v and st is None: st=i
    if not v and st is not None:
        if i-st>=4: runs.append((st/10,i/10))
        st=None
print("silences:",runs[:20])
# onset density per 5s (percussive)
hits=librosa.onset.onset_detect(onset_envelope=env,sr=sr,units='time')
h=np.histogram(hits,bins=np.arange(0,len(y)/sr+5,5))[0]
print("onsets/5s:",h.tolist())
# chroma key estimate
ch=librosa.feature.chroma_cqt(y=y,sr=sr).mean(1); names='C C# D D# E F F# G G# A A# B'.split()
print("chroma top:",[names[i] for i in np.argsort(ch)[::-1][:4]])
