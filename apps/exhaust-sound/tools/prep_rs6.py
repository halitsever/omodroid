"""Tracks rpm through the RS6 clip and writes the mono PCM and an index of tables for the app's sampler."""
import sys, wave, numpy as np

src, out_pcm, out_index = sys.argv[1], sys.argv[2], sys.argv[3]
w = wave.open(src)
fr = w.getframerate()
x = np.frombuffer(w.readframes(w.getnframes()), dtype=np.int16).astype(float) / 32768
N = 8192
HOP = 441
ORDERS = np.arange(1, 17) / 2.0


def track(t0, t1, lo, hi, start):
    cands = np.arange(lo, hi, 0.25)
    out = []
    prev = start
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
        sc = v.mean(axis=1) - 0.05 * np.abs(cands - prev)
        f1 = cands[int(np.argmax(sc))]
        prev = f1
        out.append([c, f1 * 60])
    a = np.array(out)
    # Median over 9 frames removes single-frame octave slips.
    r = a[:, 1]
    pad = np.pad(r, 4, mode='edge')
    a[:, 1] = np.array([np.median(pad[k:k + 9]) for k in range(len(r))])
    return a


segments = [
    ('load', 0.75, 3.30, 15, 35, 20),
    ('load', 3.40, 8.18, 50, 115, 58),
    ('overrun', 8.30, 13.60, 60, 115, 108),
    ('idle', 13.75, 16.90, 10, 24, 14),
]
lines = ['rate %d' % fr]
for kind, t0, t1, lo, hi, start in segments:
    a = track(t0, t1, lo, hi, start)
    lines.append('table %s %d' % (kind, len(a)))
    lines += ['%d %.0f' % (p, r) for p, r in a]
    print(kind, '%.2f-%.2f s' % (t0, t1), 'rpm %.0f..%.0f median %.0f' % (a[:, 1].min(), a[:, 1].max(), np.median(a[:, 1])))

# The video fades out at the end, so the idle part is brought to a steady level.
env = np.sqrt(np.convolve(x ** 2, np.ones(4410) / 4410, mode='same')) + 1e-4
i0, i1 = int(13.75 * fr), int(16.9 * fr)
target = np.median(env[i0:i1])
y = x.copy()
y[i0:i1] = x[i0:i1] * np.clip(target / env[i0:i1], 0.5, 3)
peak = np.max(np.abs(y))
y = y / peak * 0.9
open(out_pcm, 'wb').write((y * 32767).astype('<i2').tobytes())
open(out_index, 'w').write('\n'.join(lines) + '\n')
print('pcm samples', len(y), 'peak scale', 0.9 / peak)
