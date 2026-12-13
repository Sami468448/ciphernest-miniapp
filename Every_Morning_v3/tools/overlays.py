"""Procedural overlays (all on black for SCREEN blend, except grain = mid-gray for OVERLAY blend). 1920x1080 @24fps."""
import numpy as np, cv2, subprocess, os, sys
W,H,FPS=1920,1080,24; OUT=sys.argv[1]; rng=np.random.default_rng(11)
def writer(name,frames_iter,n):
    p=subprocess.Popen(['ffmpeg','-y','-loglevel','error','-f','rawvideo','-pix_fmt','bgr24','-s',f'{W}x{H}','-r',str(FPS),'-i','-',
        '-c:v','libx264','-crf','16','-pix_fmt','yuv420p',os.path.join(OUT,name)],stdin=subprocess.PIPE)
    for i in range(n): p.stdin.write(frames_iter(i).tobytes())
    p.stdin.close(); p.wait(); print('wrote',name)
# 1) film scratches + dust (6s loop)
def scratches(i):
    f=np.zeros((H,W,3),np.uint8)
    for _ in range(rng.integers(2,7)):   # long thin diagonal scratches (signature of the style)
        x=rng.integers(-400,W+400); ang=np.deg2rad(rng.uniform(55,80)*rng.choice([-1,1])); L=rng.integers(400,1600)
        y=rng.integers(-200,H); x2=int(x+L*np.cos(ang)); y2=int(y+L*np.sin(ang)); c=int(rng.integers(90,230))
        cv2.line(f,(x,y),(x2,y2),(c,c,c),1,cv2.LINE_AA)
    if rng.random()<0.35:  # vertical film line
        x=rng.integers(0,W); c=int(rng.integers(60,160)); cv2.line(f,(x,0),(x+rng.integers(-8,8),H),(c,c,c),1,cv2.LINE_AA)
    for _ in range(rng.integers(15,60)):  # dust specks
        cv2.circle(f,(int(rng.integers(0,W)),int(rng.integers(0,H))),int(rng.integers(1,4)),(int(rng.integers(120,255)),)*3,-1,cv2.LINE_AA)
    for _ in range(rng.integers(0,3)):  # hairs
        pts=np.cumsum(rng.normal(0,6,(25,2)),0)+[rng.integers(0,W),rng.integers(0,H)]
        cv2.polylines(f,[pts.astype(np.int32)],False,(200,200,200),1,cv2.LINE_AA)
    return f
writer('scratches_dust_screen.mp4',scratches,FPS*6)
# 2) grain (mid-gray, overlay blend)
def grain(i):
    g=rng.normal(128,22,(H//2,W//2)).astype(np.float32); g=cv2.resize(g,(W,H),interpolation=cv2.INTER_LINEAR)
    return np.repeat(np.clip(g,0,255).astype(np.uint8)[:,:,None],3,2)
writer('grain_overlay.mp4',grain,FPS*4)
# 3) light leaks (warm drifting blobs), 3 variants of 3s
yy,xx=np.mgrid[0:H,0:W].astype(np.float32)
for v,(col,cx0,cy0) in enumerate([((60,140,255),-0.2,0.3),((120,200,255),1.1,0.6),((200,230,255),0.5,-0.2)]):
    def leak(i,col=col,cx0=cx0,cy0=cy0):
        t=i/(FPS*3); a=np.sin(np.pi*t)  # fade in/out
        cx=(cx0+0.6*t)*W; cy=(cy0+0.25*np.sin(t*3))*H; r=W*0.55
        m=np.exp(-(((xx-cx)/r)**2+((yy-cy)/(r*0.6))**2)*2.2)*a
        streak=np.exp(-((xx*0.5+yy*0.866-(cx*0.5+cy*0.866))/(W*0.06))**2)*0.6*a
        m=np.clip(m+streak,0,1)
        return np.clip(m[:,:,None]*np.array(col,np.float32)*1.1,0,255).astype(np.uint8)
    writer(f'light_leak_{v+1}_screen.mp4',leak,FPS*3)
# 4) ink bloom (white ink spreading from center on black), 2s
def fbm(shape,oct=5,seed=0):
    r=np.random.default_rng(seed); out=np.zeros(shape,np.float32); a=1
    for o in range(oct):
        s=2**(o+2); n=r.random((s,s)).astype(np.float32); out+=a*cv2.resize(n,(shape[1],shape[0]),interpolation=cv2.INTER_CUBIC); a*=0.5
    return out/out.max()
N1=fbm((H,W),6,1); N2=fbm((H,W),6,2)
rad=np.sqrt(((xx-W/2)/(H*0.5))**2+((yy-H/2)/(H*0.5))**2)
ang=np.arctan2(yy-H/2,xx-W/2)
petals=0.5+0.5*np.sin(ang*9+N1*6)
def ink(i):
    t=i/(FPS*2)
    R=0.05+0.75*(1-np.exp(-t*3.5))
    d=rad-R*(0.75+0.35*petals)-0.25*(N2-0.5)
    edge=np.exp(-(d/0.035)**2)            # bright rim
    inside=(d<0)*(0.55*N1**2)*(1-t)       # wispy interior fading
    a=np.clip(edge*(0.6+0.8*N1)+inside,0,1)*np.clip(1.6-1.2*t,0,1)
    a=cv2.GaussianBlur(a,(0,0),1.2)
    return np.repeat((a*255).astype(np.uint8)[:,:,None],3,2)
writer('ink_bloom_screen.mp4',ink,FPS*2)
# 5) static: registration grid marks + paper creases (PNG, black bg)
g=np.zeros((H,W,3),np.uint8)
for x in range(80,W,160):
    for y in range(60,H,120): cv2.line(g,(x-4,y),(x+4,y),(150,150,150),1); cv2.line(g,(x,y-4),(x,y+4),(150,150,150),1)
cv2.imwrite(os.path.join(OUT,'grid_marks_screen.png'),g)
c=np.full((H,W,3),128,np.uint8)
for _ in range(7):
    p1=(int(rng.integers(0,W)),0) if rng.random()<.5 else (0,int(rng.integers(0,H))); p2=(int(rng.integers(0,W)),H) if p1[1]==0 else (W,int(rng.integers(0,H)))
    cv2.line(c,p1,p2,(175,175,175),2,cv2.LINE_AA); cv2.line(c,(p1[0]+3,p1[1]+3),(p2[0]+3,p2[1]+3),(85,85,85),2,cv2.LINE_AA)
c=cv2.GaussianBlur(c,(0,0),1.5); cv2.imwrite(os.path.join(OUT,'paper_creases_overlay.png'),c)
print('done')
