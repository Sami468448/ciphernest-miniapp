"""
dsp.py — small, transparent audio helpers.

WHY: pedalboard.Limiter (JUCE dsp::Limiter) is NOT transparent below threshold: measured on a -20 dBFS sine it adds
+3.75 dB at threshold 0 dB and +5.25 dB at -1.5 dB (makeup gain ~ -threshold + 3.75). Mixes "limited at -1.5"
come out at 0 dBFS. Use this peak limiter instead, or measure what any limiter does before trusting it.
"""
import re, subprocess, numpy as np
from scipy.ndimage import minimum_filter1d, uniform_filter1d

def peak_limit(x, sr, ceiling_db=-1.5, look_ms=5.0, release_ms=80.0):
    """x: (channels, n) float. Look-ahead gain computer; never raises level; gain recovers with release_ms."""
    c = 10 ** (ceiling_db / 20); peak = np.abs(x).max(0)
    need = np.minimum(1.0, c / np.maximum(peak, 1e-9))
    L = max(1, int(look_ms * 1e-3 * sr))
    g = minimum_filter1d(need, 2 * L + 1)                       # react before the peak arrives
    blk = 32; gb = g[:len(g) // blk * blk].reshape(-1, blk).min(1)  # release on a decimated envelope (fast)
    a = np.exp(-blk / (release_ms * 1e-3 * sr)); out = np.empty_like(gb); cur = 1.0
    for i, v in enumerate(gb):
        cur = v if v < cur else a * cur + (1 - a) * v
        out[i] = cur
    g2 = np.minimum(g, np.repeat(out, blk).tolist() + [1.0] * (len(g) - len(out) * blk))
    g2 = np.minimum(g2, uniform_filter1d(g2, L))                # smooth attack corners, still never above need
    return (x * g2).astype(np.float32)

def gain_db(x, db): return (x * 10 ** (db / 20)).astype(np.float32)

def lufs(path):
    """Integrated loudness (EBU R128 / ITU-R BS.1770) and true peak, via ffmpeg's ebur128 filter."""
    r = subprocess.run(['ffmpeg', '-nostats', '-i', path, '-af', 'ebur128=peak=true', '-f', 'null', '-'],
                       capture_output=True, text=True).stderr
    return float(re.findall(r'I:\s+(-?[\d.]+) LUFS', r)[-1]), float(re.findall(r'Peak:\s+(-?[\d.]+) dBFS', r)[-1])

def master(x, sr, path, target_lufs=-14.0, ceiling_db=-1.5, tries=4):
    """Gain to target loudness, limit, write, measure, repeat. Returns (LUFS, true peak)."""
    import soundfile as sf
    y = peak_limit(x, sr, ceiling_db)
    for _ in range(tries):
        sf.write(path, y.T, sr, subtype='PCM_24'); I, TP = lufs(path)
        if abs(I - target_lufs) < 0.5: break
        y = peak_limit(gain_db(y, target_lufs - I), sr, ceiling_db)
    return I, TP
