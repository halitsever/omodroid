"""Tracks rpm through the M4 clip (inline six, so order 3 is the firing line) and writes PCM, an index and a check image."""
import sys, wave, numpy as np
from PIL import Image, ImageDraw

src, out_pcm, out_index, out_png = sys.argv[1:5]
w = wave.open(src)
fr = w.getframerate()
x = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).astype(float) / 32768
N, HOP = 8192, 441
ORDERS = np.array([3.0, 6.0, 9.0])

def track(t0, t1, lo, hi, start):
    cands = np.arange(lo, hi, 0.1)
    out, prev = [], start
    for c in range(int(t0 * fr), int(t1 * fr), HOP):
        i = max(0, c - N // 2)
        seg = x[i:i + N]
        if len(seg) < N:
            seg = np.pad(seg, (0, N - len(seg)))
        sp = np.abs(np.fft.rfft(seg * np.hanning(N), n=4 * N))
        df = fr / (4 * N)
        lsp = np.log(sp + 1e-9)
        base = np.median(lsp)
        idx = np.round(np.outer(cands, ORDERS) / df).astype(int)
        v = np.maximum(np.maximum(lsp[idx - 1], lsp[idx]), lsp[idx + 1]) - base
        sc = (v * np.array([1.0, 0.6, 0.4])).sum(axis=1) - 0.4 * np.abs(cands - prev)
        prev = cands[int(np.argmax(sc))]
        out.append([c, prev * 60])
    a = np.array(out)
    r = a[:, 1]
    pad = np.pad(r, 4, mode='edge')
    a[:, 1] = np.array([np.median(pad[k:k + 9]) for k in range(len(r))])
    return a

# kind, start s, end s, lowest and highest order-1 Hz, order-1 Hz at the start
segments = [
    ('idle', 0.05, 0.40, 11, 19, 14),
    ('load', 0.15, 3.55, 11, 64, 14),
    ('load', 4.30, 5.25, 52, 72, 58),
    ('load', 5.50, 8.10, 36, 68, 40),
    ('load', 8.35, 11.95, 40, 64, 44.5),
    ('load', 12.20, 15.55, 42, 58, 46),
    ('load', 15.80, 16.55, 38, 48, 43),
    ('overrun', 16.75, 19.05, 32, 46, 41),
    ('overrun', 19.50, 21.15, 32, 44, 38),
    ('overrun', 21.60, 22.30, 34, 44, 39),
]
lines = ['rate %d' % fr]
tracks = []
for kind, t0, t1, lo, hi, start in segments:
    a = track(t0, t1, lo, hi, start)
    tracks.append(a)
    lines.append('table %s %d' % (kind, len(a)))
    lines += ['%d %.0f' % (p, r) for p, r in a]
    print(kind, '%.2f-%.2f s' % (t0, t1), 'rpm %.0f..%.0f' % (a[:, 1].min(), a[:, 1].max()))

env = np.sqrt(np.convolve(x ** 2, np.ones(4410) / 4410, mode='same')) + 1e-4
i0, i1 = int(0.05 * fr), int(0.4 * fr)
y = x.copy()
# The video fades in over the idle, so it is lifted to about a third of the full-throttle level, like the RS6's idle.
target = np.median(env[int(5.5 * fr):int(8.0 * fr)]) * 0.35
y[:i1] = x[:i1] * np.clip(target / env[:i1], 0.5, 40)
print('idle gain median %.1f' % np.median(np.clip(target / env[i0:i1], 0.5, 40)))
y = y / np.max(np.abs(y)) * 0.9
open(out_pcm, 'wb').write((y * 32767).astype('<i2').tobytes())
open(out_index, 'w').write('\n'.join(lines) + '\n')

frames = [np.abs(np.fft.rfft(x[i:i + N] * np.hanning(N))) for i in range(0, len(x) - N, HOP)]
S = np.array(frames).T
f = np.fft.rfftfreq(N, 1 / fr)
fmax = 700
S = 20 * np.log10(S[f <= fmax] + 1e-6)
S -= S.max()
S = np.clip((S + 70) / 70, 0, 1)
im = Image.fromarray((S[::-1] * 255).astype(np.uint8)).convert('RGB').resize((1400, 700))
d = ImageDraw.Draw(im)
T = len(x) / fr
for a in tracks:
    pts = [(p / fr / T * 1400, 700 - (r / 60 * 3) / fmax * 700) for p, r in a]
    d.line(pts, fill=(255, 60, 60), width=2)
im.save(out_png)
