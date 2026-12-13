"""
audit.py — check a rendered video with numbers and pictures (you cannot watch it; measure it).

    python3 audit.py video.mp4 [planned_cuts.txt] [music_for_beats]

1. contact sheet: one still every 0.5 s           -> video_sheet.jpg   (LOOK at it)
2. cut detection from the decoded file             -> compares to plan and to measured hits
3. transition strips: 8 frames around every cut    -> video_strips.jpg (what is SEEN, not what was designed)
4. motion: per-frame global motion (phase corr.)   -> dead stillness / jumps
5. loop seam: first vs last frame difference
6. loudness (EBU R128 integrated LUFS + true peak) via ffmpeg
"""
import sys, subprocess, json, re, numpy as np, cv2

def frames(path, w=480):
    cap = cv2.VideoCapture(path); fps = cap.get(cv2.CAP_PROP_FPS); out = []
    while True:
        ok, f = cap.read()
        if not ok: break
        out.append(cv2.resize(f, (w, int(f.shape[0] * w / f.shape[1]))))
    return np.array(out), fps

def sheet(fr, fps, path, every=0.5, cols=8):
    idx = np.arange(0, len(fr), max(1, int(round(every * fps))))
    tiles = []
    for i in idx:
        t = fr[i].copy(); cv2.putText(t, f'{i / fps:.2f}', (6, 22), cv2.FONT_HERSHEY_SIMPLEX, .6, (0, 255, 255), 2); tiles.append(t)
    while len(tiles) % cols: tiles.append(np.zeros_like(tiles[0]))
    rows = [np.hstack(tiles[r:r + cols]) for r in range(0, len(tiles), cols)]
    cv2.imwrite(path, np.vstack(rows), [cv2.IMWRITE_JPEG_QUALITY, 85])

def detect_cuts(fr, fps, thr=0.35):
    """Histogram distance between consecutive frames; a cut = a spike well above its neighbours."""
    h = [cv2.normalize(cv2.calcHist([cv2.cvtColor(f, cv2.COLOR_BGR2HSV)], [0, 1], None, [32, 32], [0, 180, 0, 256]), None).flatten() for f in fr]
    d = np.array([0] + [cv2.compareHist(h[i - 1], h[i], cv2.HISTCMP_BHATTACHARYYA) for i in range(1, len(h))])
    return np.array([i / fps for i in range(1, len(d) - 1) if d[i] > thr and d[i] > 2.5 * max(d[i - 1], d[i + 1], 0.02)]), d

def strips(fr, fps, cuts, path, around=4):
    rows = []
    for c in cuts:
        i = int(round(c * fps)); seg = [fr[min(max(j, 0), len(fr) - 1)] for j in range(i - around, i + around)]
        rows.append(np.hstack([cv2.resize(s, (240, 135)) for s in seg]))
    if rows: cv2.imwrite(path, np.vstack(rows), [cv2.IMWRITE_JPEG_QUALITY, 85])

def motion(fr):
    g = [np.float32(cv2.cvtColor(f, cv2.COLOR_BGR2GRAY)) for f in fr]
    win = cv2.createHanningWindow(g[0].shape[::-1], cv2.CV_32F)
    return np.array([np.hypot(*cv2.phaseCorrelate(g[i - 1], g[i], win)[0]) for i in range(1, len(g))])  # px/frame at w=480

def loudness(path):
    r = subprocess.run(['ffmpeg', '-nostats', '-i', path, '-af', 'ebur128=peak=true', '-f', 'null', '-'], capture_output=True, text=True).stderr
    I = re.findall(r'I:\s+(-?[\d.]+) LUFS', r); TP = re.findall(r'Peak:\s+(-?[\d.]+) dBFS', r)
    return (float(I[-1]) if I else None), (float(TP[-1]) if TP else None)

if __name__ == '__main__':
    v = sys.argv[1]; base = v.rsplit('.', 1)[0]
    fr, fps = frames(v); print(f'{len(fr)} frames @ {fps} fps = {len(fr) / fps:.2f} s')
    sheet(fr, fps, base + '_sheet.jpg')
    cuts, d = detect_cuts(fr, fps); print(f'detected {len(cuts)} cuts:', np.round(cuts, 2).tolist())
    strips(fr, fps, cuts, base + '_strips.jpg')
    if len(sys.argv) > 2:
        plan = np.loadtxt(sys.argv[2])[1:-1]
        miss = [p for p in plan if len(cuts) == 0 or np.min(np.abs(cuts - p)) > 1.5 / fps]
        print(f'planned {len(plan)}, not found in file: {np.round(miss, 2).tolist()}  (a cross/whip is not a hard cut: expected)')
    if len(sys.argv) > 3:
        import librosa
        y, sr = librosa.load(sys.argv[3], sr=22050, duration=len(fr) / fps)
        hits = librosa.onset.onset_detect(y=librosa.effects.percussive(y), sr=sr, units='time')
        err = np.array([(c - hits[np.argmin(np.abs(hits - c))]) * 1000 for c in cuts])
        near = err[np.abs(err) <= 120]                  # cuts that were meant to sit on a hit; others sit on the beat grid
        print(f'cuts near a hit: {len(near)}/{len(err)}; their error vs hit (ms): median {np.median(near):+.0f}, '
              f'late >45 ms: {int(np.sum(near > 45))}  (grid-only cuts: {np.round(cuts[np.abs(err) > 120], 2).tolist()})')
    m = motion(fr) * (1920 / 480)                      # back to 1920-px units
    still = np.convolve(m < 0.05, np.ones(int(fps * 0.5)), 'valid') >= int(fps * 0.5)
    print(f'motion px/frame @1920: median {np.median(m):.2f}, max {m.max():.1f}; dead-still 0.5 s windows: {int(still.sum())}')
    seam = np.mean(np.abs(fr[0].astype(int) - fr[-1].astype(int)))
    print(f'loop seam (mean abs diff first/last, 0-255): {seam:.1f}  (<3 = seamless)')
    I, TP = loudness(v); print(f'loudness: {I} LUFS integrated, true peak {TP} dBTP  (targets: about -14 LUFS, <= -1 dBTP)')
