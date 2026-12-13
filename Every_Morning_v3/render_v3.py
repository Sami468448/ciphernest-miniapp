"""
EVERY MORNING v3 — fast sad art edit, 28.6 s, 1920x1080, 24 fps.  Music: Einaudi «Experience» 128.633–157.233 s.

THE STORY (every shot is in its place for a reason):
  1. Farewells of love, one per beat, under the words  WE · THOUGHT · GOODBYE · HAPPENS · ONCE.
     the boy who looks at us (Simberg) · Hayez's kiss (a farewell kiss) · Romeo and Juliet parting at dawn (Dicksee)
     · the knight leaving (God Speed) · Orpheus leading Eurydice by the hand (Corot) — the camera falls into the held hands.
  2. The climax enters: the picture TEARS apart at the hands, the word ONCE. tears with it; Eurydice sinks into the dark.
     (Orpheus is the myth of losing the same person twice.)
  3. Grief comes in cycles, and each cycle starts with MORNING LIGHT through a window (Hammershøi, Friedrich):
     the light arrives first (waking), then the memory strikes.  The mornings get shorter: 1 beat, 1/2 beat, 4 frames,
     then 2-frame flashes between the faces.  The viewer sees "every morning" before reading it.
  4. Burn-out on the boy's eyes (the first face returns) → black on the drop → the same room, the same sunbeam:
     IT · HAPPENS · EVERY · MORNING.  The last word holds the sunrise inside it, then drains to ivory.

TRANSITIONS are motivated by the paintings:
  tear (the hands part)            · luma burn (window light floods in first: waking)
  gaze whip (the doctor looks at the child) · arm whip (the mourner's hand leads to the wreath)
  lift whip (from the dead Christ up to the screaming angels) · ripple (water: drowned girl → drowned girl → the boat)
  triptych that grows into the next shot · 2-frame stutter · burn-out → void · masked last word.
"""
import os, sys, math, subprocess, numpy as np, cv2
from PIL import Image, ImageDraw, ImageFont
Image.MAX_IMAGE_PIXELS = None
HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(HERE, 'paintings')
W, H, FPS = 1920, 1080, 24
DUR = 28.6

# ---------------------------------------------------------------- beats (measured onsets, segment time)
BEATS = [0.0, 0.649, 1.294, 1.949, 2.594, 3.244, 3.888, 4.539, 5.189, 5.839, 6.483, 7.133, 7.784, 8.428, 9.078, 9.728,
         10.373, 11.028, 11.673, 12.323, 12.973, 13.623, 14.268, 14.918, 15.562, 16.218, 16.863, 17.513, 18.157, 18.807,
         19.457, 20.107, 20.752, 21.402, 22.052, 22.702, 23.347, 23.997, 24.682, 25.303, 25.924, 26.603, 27.248, 27.904, 28.606]
def b(x):
    i = int(math.floor(x)); f = x - i
    t = BEATS[i] + f * (BEATS[i + 1] - BEATS[i])
    return math.floor(t * FPS + 1e-6) / FPS - 0.001 if t > 0 else 0.0   # the frame at or before the beat
CLIMAX, DROP = b(5), b(37)
FR = 1 / FPS

# ---------------------------------------------------------------- images
FILES = {'boy': 'm15_simberg_FULL.jpg', 'hayez': 'm01_hayez_kiss.jpg', 'romeo': 'm03_dicksee_romeo_juliet.jpg',
         'godspeed': 'm04_leighton_god_speed.jpg', 'corot': 'm05_corot_orpheus.jpg', 'repin': 'm09_repin_ivan.jpg',
         'mary': 'm10_mary.jpg', 'tear': 'm10_tear.jpg', 'magd': 'm10_magdalene.jpg', 'doctor': 'm06_fildes_doctor.jpg',
         'edel': 'm08_edelfelt_funeral_child.jpg', 'boug': 'm13_bouguereau_day_dead.jpg', 'giotto': 'm11_giotto_FULL.jpg',
         'delar': 'm24_delaroche_young_martyr.jpg', 'ophelia': 'm14_ophelia_FULL.jpg', 'bocklin': 'm16_bocklin_isle_dead.jpg',
         'hamm': 'm18_hammershoi_sunbeams.jpg', 'window': 'm20_friedrich_window.jpg', 'sun': 'm19_friedrich_rising_sun.jpg'}
_cache = {}
def img(name):
    if name not in _cache:
        im = Image.open(os.path.join(SRC, FILES[name]))
        if max(im.size) > 9000: im.draft('RGB', (im.size[0] // 2, im.size[1] // 2))
        _cache[name] = cv2.cvtColor(np.asarray(im.convert('RGB')), cv2.COLOR_RGB2BGR)
    return _cache[name]

def ease(t, kind='inout'):
    t = min(max(t, 0.0), 1.0)
    if kind == 'out': return 1 - (1 - t) ** 3
    if kind == 'in': return t ** 3
    if kind == 'in2': return t ** 2
    if kind == 'lin': return t
    return t * t * (3 - 2 * t)

def render_crop(name, cx, cy, h, rot=0.0, ow=W, oh=H, shake=(0, 0)):
    src = img(name); sh, sw = src.shape[:2]
    ch = h * sh; cw = ch * ow / oh
    cw = min(cw, sw); ch = cw * oh / ow
    if ch > sh: ch = sh; cw = ch * ow / oh
    x = min(max(cx * sw, cw / 2), sw - cw / 2); y = min(max(cy * sh, ch / 2), sh - ch / 2)
    s = ow / cw
    M = cv2.getRotationMatrix2D((x, y), rot, s)
    M[0, 2] += ow / 2 - x + shake[0]; M[1, 2] += oh / 2 - y + shake[1]
    out = cv2.warpAffine(src, M, (ow, oh), flags=cv2.INTER_AREA if s < 0.7 else cv2.INTER_CUBIC, borderMode=cv2.BORDER_REFLECT)
    if s > 1.6:
        bl = cv2.GaussianBlur(out, (0, 0), 1.3); out = cv2.addWeighted(out, 1.4, bl, -0.4, 0)
    return out

# ---------------------------------------------------------------- grading
yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
VIG = np.clip(1.0 - 0.85 * (((xx - W / 2) / (W * 0.62)) ** 2 + ((yy - H / 2) / (H * 0.62)) ** 2), 0, 1) ** 1.3
FACE = np.clip(1.35 - 1.0 * np.sqrt(((xx - W / 2) / (W * 0.36)) ** 2 + ((yy - H / 2) / (H * 0.62)) ** 2), 0, 1) ** 1.3
def scurve(x, k=6.0): return 1 / (1 + np.exp(-k * (x - 0.5)))
SC0, SC1 = scurve(0.0), scurve(1.0)
TINT = {'sepia': (0.80, 0.97, 1.16, 0.45), 'cold': (1.07, 1.0, 0.90, 0.30), 'bw': (0.97, 1.0, 1.03, 0.0),
        'raw': (0.98, 1.0, 1.02, 0.55), 'morning': (0.82, 0.97, 1.13, 0.62)}
def grade(f, preset, mask=None, exposure=1.0):
    f = f.astype(np.float32) / 255.0
    lum = (0.114 * f[..., 0] + 0.587 * f[..., 1] + 0.299 * f[..., 2])[..., None]
    tb, tg, tr, sat = TINT[preset]
    f = (lum * (1 - sat) + f * sat) * np.array([tb, tg, tr], np.float32) * exposure
    f = (scurve(np.clip(f, 0, 1.2)) - SC0) / (SC1 - SC0)
    f = np.clip(f - 0.035, 0, 1) / 0.965 * 0.94 + 0.012
    return f * (VIG if mask is None else mask)[..., None]

def screen(a, b_, amt=1.0): return 1 - (1 - a) * (1 - b_ * amt)
def zoom_frame(f, sc, blur=0.0, n=5, cx=W / 2, cy=H / 2):
    def z(k):
        M = cv2.getRotationMatrix2D((cx, cy), 0, k)
        return cv2.warpAffine(f, M, (W, H), flags=cv2.INTER_LINEAR, borderMode=cv2.BORDER_REFLECT)
    if blur <= 0.003: return z(sc)
    acc = np.zeros_like(f)
    for j in range(n): acc += z(sc * (1 + blur * j / (n - 1)))
    return acc / n

# ---------------------------------------------------------------- overlays (generated by projects/sacred_scared/tools/overlays.py)
def frames_of(path, n=None, gray=True):
    cap = cv2.VideoCapture(path); fr = []
    while True:
        ok, x = cap.read()
        if not ok or (n and len(fr) >= n): break
        fr.append(cv2.cvtColor(x, cv2.COLOR_BGR2GRAY) if gray else x)
    return fr
OV = os.path.join(HERE, 'overlays')
SCR = frames_of(os.path.join(OV, 'scratches_dust_screen.mp4'))
GRN = frames_of(os.path.join(OV, 'grain_overlay.mp4'), 48)
LEAKS = [frames_of(os.path.join(OV, f'light_leak_{i}_screen.mp4'), gray=False) for i in (1, 2, 3)]

# ---------------------------------------------------------------- shots
ZCAP, PCAP = 0.22, 0.15
def S(name, t0, t1, c0, c1=None, rot=0.0, rot1=None, g='cold', face=False, ease_=None, fx=(), exp=1.0):
    c1 = c1 or c0; rot1 = rot if rot1 is None else rot1; fx = set(fx); dur = t1 - t0
    if dur < 1.0 and 'crash' not in fx:
        sh_, sw_ = img(name).shape[:2]
        zr = abs(math.log(c0[2] / c1[2])) / dur
        pan = math.hypot((c1[0] - c0[0]) * sw_, (c1[1] - c0[1]) * sh_) / (c0[2] * sh_ * W / H) / dur
        k = min(1.0, ZCAP / zr if zr else 1.0, PCAP / pan if pan else 1.0)
        c1 = tuple(a + (bb - a) * k for a, bb in zip(c0, c1)); rot1 = rot + (rot1 - rot) * k
        ease_ = ease_ or 'lin'
    return dict(kind='img', name=name, t0=t0, t1=t1, c0=c0, c1=c1, rot=rot, rot1=rot1, g=g, face=face,
                ease=ease_ or 'out', fx=fx, exp=exp * (1.22 if face else 1.0))

M_WIN = ('hamm', (0.40, 0.31, 0.46), (0.41, 0.31, 0.43))        # Hammershøi: the window
M_BEAM = ('hamm', (0.74, 0.80, 0.30), (0.73, 0.79, 0.28))       # Hammershøi: the sunbeam on the floor
M_FWIN = ('window', (0.50, 0.20, 0.30), (0.50, 0.21, 0.28))     # Friedrich: the open window, morning light
M_FWOM = ('window', (0.48, 0.45, 0.36), (0.48, 0.44, 0.33))     # Friedrich: the woman at the window
def MORNING(m, t0, t1, fx=()): return S(m[0], t0, t1, m[1], m[2], g='morning', fx=fx)

shots = [
    # ---- 1. FAREWELLS (one per beat; the words ride on them) ----------------------------------------
    S('boy', b(0), b(1), (0.800, 0.118, 0.105), (0.800, 0.118, 0.097), g='raw', face=True),
    S('hayez', b(1), b(2), (0.525, 0.335, 0.20), (0.525, 0.335, 0.185), g='sepia'),
    S('romeo', b(2), b(3), (0.50, 0.27, 0.39), (0.47, 0.27, 0.36), g='sepia'),
    S('godspeed', b(3), b(4), (0.62, 0.45, 0.25), (0.63, 0.46, 0.23), g='sepia'),
    S('corot', b(4), b(5), (0.66, 0.62, 0.30), (0.687, 0.722, 0.11), g='sepia', ease_='in2', fx={'crash'}),
    # ---- 2. THE TEAR (b5–b6) is drawn by tear_frame() -------------------------------------------------
    # ---- 3a. the loss ---------------------------------------------------------------------------------
    S('repin', b(6), b(7), (0.494, 0.290, 0.24), (0.494, 0.290, 0.22), g='bw', face=True, fx={'slam'}),
    S('mary', b(7), b(8), (0.42, 0.50, 0.58), (0.42, 0.50, 0.53), face=True),
    S('tear', b(8), b(9), (0.54, 0.41, 0.56), (0.54, 0.41, 0.50), g='bw', fx={'shake'}),
    # ---- MORNING 1 (one beat): the window, then the vigil --------------------------------------------
    MORNING(M_WIN, b(9), b(10)),
    S('doctor', b(10), b(11), (0.40, 0.42, 0.24), (0.41, 0.43, 0.225), g='sepia', fx={'shake', 'kick'}),
    S('doctor', b(11), b(12), (0.56, 0.55, 0.22), (0.56, 0.55, 0.205), g='sepia'),        # (gaze whip into it)
    S('magd', b(12), b(13), (0.56, 0.50, 0.60), (0.56, 0.52, 0.55), g='cold'),
    # ---- MORNING 2 (half a beat): the open window, then the funeral ----------------------------------
    MORNING(M_FWIN, b(13), b(13.5)),
    S('edel', b(13.5), b(14.5), (0.53, 0.46, 0.30), (0.53, 0.46, 0.275), g='cold', fx={'shake', 'kick'}),
    S('edel', b(14.5), b(15), (0.55, 0.56, 0.36), (0.56, 0.56, 0.34), g='bw'),
    S('boug', b(15), b(16), (0.60, 0.26, 0.22), (0.60, 0.26, 0.205), rot=-4, g='cold', face=True),
    S('boug', b(16), b(17), (0.86, 0.56, 0.24), (0.86, 0.56, 0.225), g='bw'),             # (arm whip into it)
    # ---- MORNING 3 (4 frames): the sunbeam, then the Lamentation -------------------------------------
    MORNING(M_BEAM, b(17), b(17) + 4 * FR, fx={'flash_in'}),
    S('giotto', b(17) + 4 * FR, b(18), (0.19, 0.72, 0.15), (0.19, 0.72, 0.14), g='sepia', fx={'shake', 'kick'}),
    S('giotto', b(18), b(19), (0.455, 0.135, 0.11), (0.455, 0.135, 0.10), g='cold'),       # (lift whip into it)
    S('giotto', b(19), b(19.5), (0.615, 0.20, 0.11), None, g='cold', fx={'kick'}),
    S('giotto', b(19.5), b(20), (0.20, 0.22, 0.11), None, g='cold', fx={'kick'}),
    dict(kind='tri', t0=b(20), t1=b(22), parts=[('tear', (0.54, 0.41, 0.62), b(20)), ('boug', (0.60, 0.27, 0.30), b(20.5)),
                                                 ('mary', (0.42, 0.50, 0.70), b(21))]),
    S('mary', b(22), b(23), (0.42, 0.50, 0.70 * 0.92 * 0.75), (0.42, 0.49, 0.42), fx={'shake'}),
    # ---- MORNING 4 (2 frames), then the water -------------------------------------------------------
    MORNING(M_FWOM, b(23), b(23) + 2 * FR, fx={'flash_in'}),
    S('delar', b(23) + 2 * FR, b(25), (0.83, 0.67, 0.17), (0.75, 0.68, 0.185), g='cold'),
    S('ophelia', b(25), b(26), (0.257, 0.604, 0.17), (0.257, 0.604, 0.155), g='cold'),     # (ripple into it)
    S('ophelia', b(26), b(27), (0.46, 0.575, 0.15), (0.46, 0.575, 0.14), g='bw'),          # (whip along her arm)
    S('bocklin', b(27), b(28), (0.42, 0.79, 0.26), (0.42, 0.79, 0.24), g='cold'),          # (ripple into it)
    S('bocklin', b(28), b(29), (0.50, 0.50, 0.97), (0.50, 0.50, 0.92), g='bw'),
    S('boy', b(29), b(30), (0.50, 0.47, 0.98), (0.50, 0.47, 0.93), g='raw', fx={'shake', 'kick'}),
    S('boy', b(30), b(31), (0.45, 0.30, 0.20), (0.45, 0.30, 0.185), g='raw'),
]
# ---- faces on half beats, a 2-frame morning flash on every beat ----------------------------------------
_faces = [('repin', (0.494, 0.29, 0.24), -6, 'bw'), ('mary', (0.42, 0.49, 0.42), 5, 'cold'), ('boug', (0.60, 0.26, 0.19), -4, 'bw'),
          ('tear', (0.54, 0.40, 0.40), 6, 'cold'), ('ophelia', (0.257, 0.60, 0.14), -7, 'bw'), ('magd', (0.555, 0.53, 0.40), 8, 'cold'),
          ('delar', (0.79, 0.67, 0.15), -5, 'bw'), ('mary', (0.42, 0.50, 0.36), 4, 'cold'), ('repin', (0.494, 0.29, 0.20), 0, 'bw'),
          ('boug', (0.60, 0.26, 0.17), -6, 'cold')]
_morns = [M_WIN, M_FWIN, M_BEAM, M_FWOM, M_WIN]
for k, (n_, c_, r_, g_) in enumerate(_faces):
    t0 = b(31 + k / 2); t1 = b(31 + (k + 1) / 2)
    if k % 2 == 0:
        shots.append(MORNING(_morns[k // 2], t0, t0 + 2 * FR)); t0 += 2 * FR
    shots.append(S(n_, t0, t1, c_, None, rot=r_, face=True, g=g_))
_st = [b(36) + 0.001 + k * 2 * FR for k in range(6)]                  # 2-frame stutter
_stf = [('repin', (0.494, 0.29, 0.22), -6, 'bw'), ('mary', (0.42, 0.49, 0.38), 5, 'cold'), ('tear', (0.54, 0.40, 0.36), 7, 'bw'),
        ('boug', (0.60, 0.26, 0.17), -4, 'cold'), ('ophelia', (0.257, 0.60, 0.12), 4, 'bw')]
for (n_, c_, r_, g_), a_, b_ in zip(_stf, _st, _st[1:]):
    shots.append(S(n_, a_, b_, c_, None, rot=r_, face=True, g=g_))
BURN = (_st[-1], DROP)
shots.append(S('boy', _st[-1], DROP, (0.80, 0.12, 0.09), None, g='raw', face=True))
VOID = (DROP, DROP + 0.33)
MORN = DROP + 0.33
shots += [
    S('hamm', MORN, b(40), (0.70, 0.74, 0.46), (0.66, 0.70, 0.43), g='morning', ease_='inout', fx={'light_born'}),
    S('window', b(40), b(41), (0.48, 0.40, 0.62), (0.48, 0.40, 0.57), g='morning', ease_='inout'),
    S('sun', b(41), DUR, (0.49, 0.42, 0.95), (0.49, 0.37, 0.82), g='morning', ease_='inout'),
]

# transitions: (time of the cut, kind, frames before, frames after)
TRANS = [(b(9), 'luma', 4, 4), (b(11), 'whip', 3, 4), (b(13), 'luma', 2, 3), (b(16), 'whip', 3, 3), (b(18), 'whip', 3, 4),
         (b(25), 'ripple', 4, 5), (b(26), 'whip', 3, 3), (b(27), 'ripple', 4, 4), (b(40), 'luma', 5, 6), (b(41), 'luma', 6, 7)]
LEAK_AT = [CLIMAX, b(9), b(13), b(17), MORN]

# ---------------------------------------------------------------- words
FONT = os.path.join(HERE, 'fonts', 'CormorantGaramond[wght].ttf')
_F = {}
def font(size):
    if size not in _F:
        f = ImageFont.truetype(FONT, size)
        try: f.set_variation_by_axes([600])
        except Exception: pass
        _F[size] = f
    return _F[size]
WORDS = [(b(0), b(1), 'WE'), (b(1), b(2), 'THOUGHT'), (b(2), b(3), 'GOODBYE'), (b(3), b(4), 'HAPPENS'), (b(4), CLIMAX, 'ONCE.'),
         (b(38), b(39), 'IT'), (b(39), b(40), 'HAPPENS'), (b(40), b(41), 'EVERY'), (b(41), DUR, 'MORNING.')]
TSIZE = 250
_WM = {}
def word_mask(w, scale=1.0, Y=H / 2):
    key = (w, round(scale, 3), Y)
    if key in _WM: return _WM[key]
    size = int(TSIZE * scale); f = font(size); track = size * 0.10
    widths = [f.getlength(c) for c in w]; total = sum(widths) + track * (len(w) - 1)
    im = Image.new('L', (W, H), 0); d = ImageDraw.Draw(im); x = (W - total) / 2
    for c, cw in zip(w, widths):
        d.text((x, Y), c, font=f, fill=255, anchor='lm'); x += cw + track
    m = np.asarray(im).astype(np.float32) / 255
    if len(_WM) > 60: _WM.clear()
    _WM[key] = m
    return m
IVORY = np.array([0.86, 0.93, 0.97], np.float32)
END_MASK = DUR - 1.05            # the last word becomes a window onto the sunrise
def word_y(a): return int(H * (0.76 if a < CLIMAX else (0.30 if a < b(41) else 0.50)))
def words_layer(f, t):
    for a, b_, w in WORDS:
        if a <= t < b_:
            u = t - a
            pop = 1.0 + 0.045 * max(0, 1 - u / 0.12)
            sc = pop * (1.0 + 0.025 * (u / max(0.3, b_ - a)))
            m = word_mask(w, round(sc, 3), word_y(a))
            if w == 'MORNING.' and t >= END_MASK:
                q = (t - END_MASK)
                out = ease(q / 0.30)                     # the world outside the word goes dark
                drain = max(1 - ease(q / 0.22), ease((q - 0.36) / 0.28))   # ivory → sunrise inside the word → ivory
                fade = 1 - ease((q - 0.62) / 0.40)
                inside = f * (1 - drain) + IVORY * drain
                return (f * (1 - out) * (1 - m[..., None]) + inside * m[..., None] * fade)
            glow = cv2.resize(cv2.GaussianBlur(cv2.resize(m, (W // 4, H // 4)), (0, 0), 4.5), (W, H)) * 0.55
            f = f * (1 - 0.45 * np.clip(glow * 2.2, 0, 1)[..., None])
            f = screen(f, np.clip(m + glow * 0.35, 0, 1)[..., None] * IVORY)
            if u < 2 * FR:
                f[..., 2] = np.maximum(f[..., 2], np.roll(m, 7, 1) * 0.55)
                f[..., 0] = np.maximum(f[..., 0], np.roll(m, -7, 1) * 0.45)
    return f

# ---------------------------------------------------------------- shot renderers
def shot_at(t):
    for s in shots:
        if s['t0'] <= t < s['t1']: return s
    return None

def crop_at(s, t):
    u = (t - s['t0']) / max(1e-6, s['t1'] - s['t0']); e = ease(u, s['ease'])
    return [a + (bb - a) * e for a, bb in zip(s['c0'], s['c1'])], s['rot'] + (s['rot1'] - s['rot']) * e

def render_img(s, t):
    c, rot = crop_at(s, t); du = t - s['t0']; sh = (0, 0)
    if 'shake' in s['fx'] and du < 0.20:
        k = 1 - du / 0.20; r_ = np.random.default_rng(int(t * 1000)); sh = (r_.normal(0, 8 * k), r_.normal(0, 6 * k))
    f = grade(render_crop(s['name'], c[0], c[1], c[2], rot, shake=sh), s['g'], FACE if s['face'] else None, s['exp'])
    if 'flash_in' in s['fx'] and du < 2 * FR: f = f + (0.95 - f) * 0.55
    if 'slam' in s['fx'] and du < 5 * FR:
        q = du / (5 * FR); f = zoom_frame(f, 1 + 0.16 * (1 - ease(q, 'out')), 0.08 * (1 - q))
    if 'kick' in s['fx'] and du < 0.25: f = zoom_frame(f, 1 + 0.035 * math.exp(-4.2 * du / 0.25))
    if 'light_born' in s['fx'] and du < 0.6:     # waking: the sunbeam arrives before the room
        q = ease(du / 0.6); lum = cv2.resize(cv2.GaussianBlur(cv2.resize(f.mean(2), (W // 4, H // 4)), (0, 0), 3), (W, H))
        f = f * np.clip((lum - (1 - 1.35 * q)) * 3, 0, 1)[..., None]
    return f

def render_tri(s, t):
    f = np.zeros((H, W, 3), np.float32); cw = W // 3
    for i, (name, c, ts) in enumerate(s['parts']):
        if t < ts: continue
        k = ease((t - ts) / 0.22, 'out'); u = (t - ts) / (s['t1'] - ts)
        col = render_crop(name, c[0], c[1], c[2] * (1 - 0.08 * u), 0, ow=cw - 8, oh=H)
        g = grade(col, 'bw' if i == 1 else 'cold', np.ones(col.shape[:2], np.float32))
        dy = int((1 - k) * (H * 0.35) * (1 if i % 2 == 0 else -1))
        y0, y1 = max(0, dy), min(H, H + dy)
        f[y0:y1, i * cw + 4:i * cw + 4 + cw - 8] = g[y0 - dy:y1 - dy]
    ex = (t - (s['t1'] - 6 * FR)) / (6 * FR)
    if ex > 0:
        name, c, ts = s['parts'][2]; e = ease(ex, 'inout')
        x0 = int((2 * cw + 4) * (1 - e)); wdt = W - x0 - int(4 * (1 - e))
        col = render_crop(name, c[0], c[1], c[2] * 0.92 * (1 - 0.25 * e), 0, ow=wdt, oh=H)
        f[:, x0:x0 + wdt] = grade(col, 'cold', np.ones(col.shape[:2], np.float32))
    return f * VIG[..., None] ** (0.5 * (1 - max(0, min(1, ex))) + max(0, min(1, ex)))

def render_shot(s, t): return render_tri(s, t) if s['kind'] == 'tri' else render_img(s, t)

_TEAR_SRC = None
def tear_frame(t):
    """The picture (with ONCE.) tears at the held hands. Eurydice's half falls into the dark; Orpheus's half drifts away."""
    global _TEAR_SRC
    if _TEAR_SRC is None:
        corot = shots[4]; t_ = CLIMAX - 1e-3
        _TEAR_SRC = words_layer(render_img(corot, t_), t_)
    u = t - CLIMAX; q = ease(u / 0.42, 'out')
    f = np.zeros((H, W, 3), np.float32); src = _TEAR_SRC
    # torn edge: a jagged vertical line through the hands
    rr = np.random.default_rng(4); edge = (W / 2 + np.cumsum(rr.normal(0, 3.0, H)) * 0.6).astype(np.int32)
    edge = np.clip(edge - int(np.mean(edge) - W / 2), 40, W - 40)
    left_mask = (xx < edge[:, None]).astype(np.float32)
    L = src * left_mask[..., None]; R = src * (1 - left_mask)[..., None]
    dl = -int(W * 0.30 * q); dr = int(W * 0.16 * q)
    ML = np.float32([[1, 0, dl], [0, 1, int(60 * q)]]); MR = np.float32([[1, 0, dr], [0, 1, int(-10 * q)]])
    Lw = cv2.warpAffine(L, ML, (W, H)); Rw = cv2.warpAffine(R, MR, (W, H))
    Lw *= (1 - ease(u / 0.55)) ; Rw *= 1 - 0.45 * ease(u / 0.6)          # she goes dark first
    f = Lw + Rw
    if u < 3 * FR:                                                      # the hit: a brief exposure kick + shake
        f = zoom_frame(f + (0.95 - f) * 0.25 * (1 - u / (3 * FR)), 1.04)
    return f

def _pair(tc):
    return shot_at(tc - 1e-3), shot_at(tc + 1e-3)
def ripple(f, amp, ph):
    dx = (amp * np.sin(yy / 34.0 + ph) + amp * 0.5 * np.sin(yy / 13.0 - ph * 1.7)).astype(np.float32)
    dy = (amp * 0.35 * np.sin(xx / 50.0 + ph * 0.8)).astype(np.float32)
    return cv2.remap(f, xx + dx, yy + dy, cv2.INTER_LINEAR, borderMode=cv2.BORDER_REFLECT)

def transition(t):
    for tc, kind, pre, post in TRANS:
        if not (tc - pre * FR <= t < tc + post * FR): continue
        A, B = _pair(tc); p = (t - (tc - pre * FR)) / ((pre + post) * FR)
        if kind == 'luma':      # the bright parts of the incoming picture burn through first (light arrives)
            fa, fb = render_shot(A, t), render_shot(B, t)
            lum = cv2.resize(cv2.GaussianBlur(cv2.resize(fb.mean(2), (W // 4, H // 4)), (0, 0), 3), (W, H))
            m = np.clip(p * 2.0 - (1 - lum), 0, 1); m = (m * m * (3 - 2 * m))[..., None]
            return fa * (1 - m) + fb * m
        if kind == 'whip':      # same painting: the camera travels from A's framing to B's, motion-blurred
            ca, _ = crop_at(A, tc - 1e-3); cb, _ = crop_at(B, tc + 1e-3); acc = np.zeros((H, W, 3), np.float32)
            for j in range(6):
                qq = ease(min(1, max(0, p + (j - 2.5) * 0.05)))
                c = [x + (y - x) * qq for x, y in zip(ca, cb)]
                acc += render_crop(A['name'], c[0], c[1], c[2], 0).astype(np.float32)
            g_ = A['g'] if p < 0.5 else B['g']
            return grade((acc / 6).astype(np.uint8), g_, None, 1.0)
        if kind == 'ripple':    # water: both pictures ripple, the incoming one rises through the outgoing
            fa, fb = render_shot(A, t), render_shot(B, t); env = math.sin(math.pi * p)
            ph = t * 9.0; fa = ripple(fa, 22 * env, ph); fb = ripple(fb, 22 * env, ph + 1.3)
            m = ease((p - 0.25) / 0.5)
            return fa * (1 - m) + fb * m
    return None

# ---------------------------------------------------------------- compositor
def frame(fi):
    t = fi / FPS
    if CLIMAX <= t < b(6): f = tear_frame(t)
    elif VOID[0] <= t < VOID[1]: f = np.zeros((H, W, 3), np.float32)
    else:
        f = transition(t)
        if f is None:
            s = shot_at(t); f = render_shot(s, t) if s else np.zeros((H, W, 3), np.float32)
    if BURN[0] <= t < BURN[1]:                              # the boy's face burns out into ivory light
        q = (t - BURN[0]) / (BURN[1] - BURN[0])
        f = 1 - np.exp(-f * (1.4 + 9 * q * q)); f = f + (np.array([0.80, 0.90, 0.97], np.float32) - f) * (0.15 + 0.6 * q ** 2)
    for i, lt in enumerate(LEAK_AT):
        if lt - 0.08 <= t < lt + 0.55:
            L = LEAKS[i % 3]; j = int((t - lt + 0.08) / 0.63 * (len(L) - 1))
            f = screen(f, L[min(j, len(L) - 1)].astype(np.float32) / 255.0, 0.55)
    if not (CLIMAX <= t < b(6)): f = words_layer(f, t)
    sc = SCR[fi % len(SCR)].astype(np.float32)[..., None] / 255.0
    f = screen(f, sc, 0.30 if VOID[0] <= t < VOID[1] else 0.50)
    g = GRN[fi % len(GRN)].astype(np.float32)[..., None] / 255.0
    f = np.clip(f + (g - 0.5) * 0.15, 0, 1)
    f *= 0.98 + 0.02 * math.sin(fi * 1.3)
    return (np.clip(f, 0, 1) * 255).astype(np.uint8)

if __name__ == '__main__':
    mode = sys.argv[1]
    if mode == 'sheet':
        ts = [float(x) for x in sys.argv[3].split(',')]; tiles = []
        for t in ts:
            im = cv2.resize(frame(int(round(t * FPS))), (640, 360)); cv2.putText(im, f'{t:.2f}', (8, 26), cv2.FONT_HERSHEY_SIMPLEX, .8, (0, 255, 255), 2); tiles.append(im)
        while len(tiles) % 4: tiles.append(np.zeros_like(tiles[0]))
        cv2.imwrite(sys.argv[2], np.vstack([np.hstack(tiles[r:r + 4]) for r in range(0, len(tiles), 4)]), [cv2.IMWRITE_JPEG_QUALITY, 86])
    elif mode == 'render':
        f0, f1, out = int(sys.argv[2]), int(sys.argv[3]), sys.argv[4]
        p = subprocess.Popen(['ffmpeg', '-y', '-loglevel', 'error', '-f', 'rawvideo', '-pix_fmt', 'bgr24', '-s', f'{W}x{H}', '-r', str(FPS), '-i', '-',
                              '-c:v', 'libx264', '-preset', 'medium', '-crf', '14', '-pix_fmt', 'yuv420p', out], stdin=subprocess.PIPE)
        for fi in range(f0, f1):
            p.stdin.write(frame(fi).tobytes())
            if fi % 48 == 0: print(out, fi, flush=True)
        p.stdin.close(); p.wait()
    elif mode == 'cuts':
        for s in shots: print(f"{s['t0']:.3f}")
