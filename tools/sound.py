"""Makes every sound and the music of the game (assets/sound/*.ogg). Nothing is recorded or taken from elsewhere: rails, brass, bells and an electric piano are worked out here.

python tools/sound.py [name ...]     (needs numpy, scipy and ffmpeg)
"""
import subprocess, sys
from pathlib import Path
import numpy as np
from scipy.signal import butter, sosfilt, fftconvolve
R = 44100; OUT = Path(__file__).resolve().parent.parent / "assets/sound"; rng = np.random.default_rng(3)

def t(s): return np.arange(int(R * s)) / R
def noise(s): return rng.standard_normal(int(R * s))
def band(x, lo, hi, order=2):
    lo = max(lo, 20); hi = min(hi, R / 2 - 200); return sosfilt(butter(order, [lo, hi], "band", fs=R, output="sos"), x)
def low(x, f, order=2): return sosfilt(butter(order, f, "low", fs=R, output="sos"), x)
def high(x, f, order=2): return sosfilt(butter(order, f, "high", fs=R, output="sos"), x)
def decay(s, k, attack=.001): x = t(s); return np.exp(-k * x) * np.minimum(1, x / attack)
def mix(*parts):
    """(when, sound, how loud) laid over one another."""
    n = max(int(R * a) + len(x) for a, x, _ in parts); out = np.zeros(n)
    for a, x, g in parts: i = int(R * a); out[i:i + len(x)] += x * g
    return out
def room(x, s=.5, wet=.25, tone=3500):
    ir = low(noise(s) * np.exp(-6.5 / s * t(s)), tone); ir /= np.sqrt((ir ** 2).sum()); return mix((0, x, 1), (.012, fftconvolve(x, ir), wet))
def grains(s, count, lo, hi, k, shape=lambda u: 1):
    """Many tiny clicks of ice: thick at first, then thinning out."""
    out = np.zeros(int(R * s))
    for _ in range(count):
        u = rng.random() ** 1.8; at = int(u * s * R * .9); f = rng.uniform(lo, hi); d = rng.uniform(.01, .05); g = np.sin(2 * np.pi * f * t(d) + rng.random() * 6) * decay(d, k / d, .0004) * rng.uniform(.3, 1) * shape(u); end = min(len(out), at + len(g)); out[at:end] += g[:end - at]
    return out
def glass(f, s, k=9): x = t(s); return sum(a * np.sin(2 * np.pi * f * m * x + p) * np.exp(-k * q * x) for m, a, q, p in ((1, 1, 1, 0), (2.76, .5, 1.7, 1), (5.4, .28, 2.6, 2), (8.93, .12, 3.6, 3))) * np.minimum(1, x / .0008)
def boom(f0, f1, s, k): x = t(s); f = f1 + (f0 - f1) * np.exp(-x * 14); return np.sin(2 * np.pi * np.cumsum(f) / R) * decay(s, k, .003)
def pluck(f, s, bright=.5, damp=.996):
    """A string, plucked (Karplus and Strong)."""
    n = int(R / f); buf = low(rng.uniform(-1, 1, n), 800 + bright * 7000); out = np.empty(int(R * s)); prev = 0.0
    whole = len(out) // n + 1; line = buf.copy(); parts = []
    for _ in range(whole): parts.append(line); line = damp * .5 * (line + np.roll(line, 1))
    return np.concatenate(parts)[:len(out)] * np.minimum(1, t(s)[:len(out)] / .001)
def bar(f, s, k=7): x = t(s); return (np.sin(2 * np.pi * f * x) * np.exp(-k * x) + .35 * np.sin(2 * np.pi * f * 3.93 * x) * np.exp(-k * 3 * x) + .1 * np.sin(2 * np.pi * f * 9.2 * x) * np.exp(-k * 7 * x)) * np.minimum(1, x / .0015)
def hz(n): return 440 * 2 ** ((n - 69) / 12)

def save(name, x, peak=.85, loop=False, quality=4):
    x = np.asarray(x, float); x = x / max(1e-9, np.abs(x).max()) * peak
    if not loop: n = min(len(x), 900); x[-n:] *= np.linspace(1, 0, n)
    raw = (np.clip(np.tanh(x * 1.05), -1, 1) * 32000).astype("<i2").tobytes(); path = OUT / f"{name}.ogg"
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "s16le", "-ar", str(R), "-ac", "1", "-i", "-", "-c:a", "libvorbis", "-q:a", str(quality), "-map_metadata", "-1", str(path)], input=raw, check=True)
    print(f"{name:10} {len(x) / R:5.2f} s {path.stat().st_size // 1024:4} KB")

def reed(f, s, vib=5.2):
    """One pipe of a train's whistle."""
    x = t(s); w = 2 * np.pi * np.cumsum(f * (1 + .004 * np.sin(2 * np.pi * vib * x)) * (1 - .04 * np.exp(-x * 9))) / R; env = np.minimum(1, x / .09) * np.minimum(1, (s - x) / .28)
    return (np.sin(w) + .55 * np.sin(2 * w + .4) + .32 * np.sin(3 * w) + .16 * np.sin(4 * w) + .08 * np.sin(5 * w) + .10 * band(noise(s), f * .8, f * 5)) * env
def piano(f, s, soft=.5):
    """An electric piano: a tine that rings, its colour gone sooner than its tone."""
    x = t(s); mod = np.sin(2 * np.pi * f * x) * (1.6 * (1 - soft) + .25) * np.exp(-3.4 * x); return (np.sin(2 * np.pi * f * x + mod) + .16 * np.sin(2 * np.pi * f * 7 * x) * np.exp(-26 * x)) * np.exp(-1.25 * x) * np.minimum(1, x / .004) * np.minimum(1, (s - x) / .08).clip(0)
def bell(f, s, k=3): x = t(s); return sum(a * np.sin(2 * np.pi * f * m * x) * np.exp(-k * q * x) for m, a, q in ((.5, .3, .6), (1, 1, 1), (1.19, .45, 1.3), (1.5, .3, 1.6), (2, .5, 1.5), (2.74, .3, 2.4), (3.76, .18, 3.4))) * np.minimum(1, x / .001)
def coin(f): return glass(f, .28, 11)

S = {}
S["tap"] = lambda: (mix((0, bar(hz(79), .16, 22), .7), (0, band(noise(.03), 1200, 5000) * decay(.03, 120), .35)), .5)
S["coin"] = lambda: (mix((0, coin(2350), .5), (.035, coin(3140), .6)), .5)
S["button"] = lambda: (mix((0, bar(hz(67), .1, 34), .8), (0, band(noise(.03), 700, 3200) * decay(.03, 140), .5)), .45)
S["build"] = lambda: (mix((0, bar(hz(62), .16, 22), .8), (0, glass(1480, .14, 34), .25), (0, boom(240, 130, .07, 40), .7), (.06, bar(hz(69), .18, 18), .7)), .6)
S["mark"] = lambda: (room(mix(*[(i * .07, piano(hz(n), 1.3, .3), .5) for i, n in enumerate((65, 69, 72, 76, 81))], *[(i * .07, bar(hz(n + 12), .5, 8), .25) for i, n in enumerate((65, 69, 72, 76, 81))], (.28, bell(hz(93), 1.2, 4), .22)), .9, .3), .85)
S["couple"] = lambda: (room(mix((0, boom(150, 48, .34, 12), 1.4), (0, high(noise(.05), 1500) * decay(.05, 80, .0003), .8), (.012, glass(610, .5, 9), .5), (.09, boom(120, 60, .2, 18), .7), (.09, glass(840, .3, 14), .3), (.35, band(noise(.5), 1800, 7000) * decay(.5, 7, .04), .22)), .6, .25), .9)
S["horn"] = lambda: (room(low(mix(*[(d, reed(hz(n), 1.75), g) for d, n, g in ((0, 60, .8), (.012, 63, .7), (.02, 67, .7), (.03, 70, .55), (.036, 72, .4))]), 4200), 1.8, .45, 2600), .85)
S["bell"] = lambda: (room(mix((0, bell(hz(81), 1.7, 2.6), .6), (.32, bell(hz(81), 1.7, 2.6), .6), (.64, bell(hz(81), 1.7, 2.6), .5)), .8, .2), .55)
S["door"] = lambda: (mix((0, band(noise(.5), 500, 3000) * np.sin(np.pi * t(.5) / .5) ** .7, .4), (.44, boom(150, 70, .16, 24), 1), (.44, low(noise(.1), 1500) * decay(.1, 40), .5)), .55)
S["board"] = lambda: (room(mix(*[(i * .09, piano(hz(n), .9, .4), .6) for i, n in enumerate((72, 76, 79))], (.0, boom(140, 80, .1, 30), .5)), .5, .2), .7)
S["slide"] = lambda: (mix((0, band(noise(.09), 700, 3600) * np.sin(np.pi * t(.09) / .09) ** 1.4, .6), (.05, boom(300, 220, .05, 60), .4)), .35)
S["no"] = lambda: (mix((0, boom(170, 130, .1, 24), .8), (.09, boom(140, 105, .12, 22), .8)), .45)
S["wish"] = lambda: (room(mix(*[(i * .055, glass(hz(n), .5, 8), .3) for i, n in enumerate((100, 98, 96, 93, 91, 88, 86, 84))]), 1.2, .5, 6000), .4)
S["star"] = lambda: (room(mix(*[(i * .05, glass(hz(n), .9, 5), .4) for i, n in enumerate((81, 84, 88, 91, 96))], (0, piano(hz(69), 1.2, .5), .5)), 1.0, .4, 6000), .8)
S["unpack"] = lambda: (room(mix((0, band(noise(.07), 900, 4200) * decay(.07, 40), .8), (.05, boom(190, 90, .12, 26), .9), (.12, band(noise(.22), 700, 3400) * decay(.22, 14, .02), .4), *[(.4 + i * .45, bar(hz(n), .6, 7), .5) for i, n in enumerate((76, 79, 84))]), .5, .2), .7)
S["stamp"] = lambda: (room(mix((0, boom(170, 60, .2, 20), 1.4), (0, low(noise(.08), 2200) * decay(.08, 50), 1), (.12, band(noise(.06), 1000, 4000) * decay(.06, 50, .01), .25)), .3, .15), .8)
S["ticket"] = lambda: (mix((0, high(noise(.03), 2500) * decay(.03, 130, .0003), .7), (.05, boom(500, 300, .04, 60), .4), (.07, high(noise(.03), 2500) * decay(.03, 130, .0003), .5), *[(.12 + i * .07, piano(hz(n), .8, .4), .5) for i, n in enumerate((76, 83))]), .6)
S["paper"] = lambda: (mix((0, band(noise(.16), 1600, 7500) * np.sin(np.pi * t(.16) / .16) ** 1.5 * (.6 + .4 * np.sin(2 * np.pi * 31 * t(.16))), .5)), .3)
S["ready"] = lambda: (room(mix(*[(i * .08, piano(hz(n), 1.1, .35), .55) for i, n in enumerate((65, 72, 76, 79))], (.24, bar(hz(91), .5, 8), .35)), .6, .25), .75)
def chuff(): 
    parts = []; at = 0; gap = .52
    for k in range(9): parts.append((at, band(noise(.3), 250, 2600) * decay(.3, 13, .012), .9 * (1 - k / 14))); parts.append((at, boom(90, 48, .2, 18), .8)); at += gap; gap = max(.17, gap * .84)
    return parts
S["depart"] = lambda: (room(mix((0, reed(hz(67), .5) + .8 * reed(hz(70), .5) + .6 * reed(hz(75), .5), .30), (.62, reed(hz(67), 1.1) + .8 * reed(hz(70), 1.1) + .6 * reed(hz(75), 1.1), .30), *[(.9 + a, x, g) for a, x, g in chuff()]), 1.2, .3), .85)

def ride():
    """The way home: electric piano, bass, brushes, and the joints of the rails for a drum; 32 slow bars that begin again without a seam."""
    global rng; rng = np.random.default_rng(8); bpm = 76; beat = 60 / bpm; bars = 32; total = int(R * beat * 4 * bars); out = np.zeros(total + R * 5); dry = np.zeros(total + R * 5)
    def at(b, x, g, to=out): i = max(0, int(b * beat * R)); to[i:i + len(x)] += x[:len(to) - i] * g
    swing = lambda k: k * .5 + (.09 if k % 2 else 0)
    A = [(41, (57, 60, 64, 67)), (40, (55, 59, 62, 66)), (38, (53, 57, 60, 64)), (43, (53, 57, 59, 64)), (48, (52, 55, 59, 62)), (45, (52, 55, 60, 62)), (38, (53, 57, 60, 64)), (43, (53, 58, 60, 64))]
    B = [(45, (55, 60, 62, 64)), (44, (54, 59, 62, 64)), (43, (53, 58, 62, 64)), (42, (52, 57, 60, 64)), (41, (55, 57, 60, 64)), (40, (55, 58, 62, 64)), (38, (53, 57, 60, 64)), (43, (53, 57, 58, 63))]
    tune = {1.5: (76, 1), 2.5: (79, .5), 3: (81, 2), 6.5: (79, .5), 7: (76, 1.5), 9: (77, 1), 10.5: (76, .5), 11: (74, 1), 13: (71, 1), 14: (74, 2), 17.5: (72, .5), 18: (74, .5), 18.5: (76, 2), 22: (72, 1), 23: (69, 2), 26: (72, .5), 26.5: (74, .5), 27: (77, 1.5), 29: (76, .5), 29.5: (74, 2)}
    late = {0.5: (84, .5), 1: (83, .5), 1.5: (79, 2), 5: (76, .5), 5.5: (78, 2), 9.5: (77, .5), 10: (79, .5), 10.5: (82, 2), 14: (81, 1), 15: (76, 1), 17: (79, .5), 17.5: (81, 2), 21.5: (82, .5), 22: (79, 1), 23: (76, 1), 25: (77, 1), 26: (76, 1), 27: (72, 1), 29: (74, .5), 29.5: (75, .5), 30: (71, 2)}
    for b in range(bars):
        part = b // 8; root, notes = (B if part == 2 else A)[b % 8]; o = b * 4
        for k, n in enumerate(notes): at(o + k * .018 + rng.uniform(0, .012), piano(hz(n), 3.0, .72), .20); at(o + 2.59 + k * .015, piano(hz(n), 1.1, .8), .10 if b % 2 else .06)
        at(o, low(piano(hz(root), 1.5, .8), 600), .62); at(o + 2.59, low(piano(hz(root + (7 if b % 2 else 12)), .9, .8), 600), .36)
        if b % 4 == 3: at(o + 3.59, low(piano(hz(root + 5), .5, .8), 600), .3)
        for k in range(8): at(o + swing(k), high(noise(.07), 5200) * decay(.07, 55, .006), (.045 if k % 2 else .028) * rng.uniform(.8, 1.1), dry)
        for k in (1, 3): at(o + k, band(noise(.22), 900, 5200) * decay(.22, 20, .012), .10, dry)
        at(o, boom(82, 46, .28, 13), .42, dry); at(o + 2.59, boom(82, 46, .24, 15), .28, dry)
        # The wheels over a joint of the rails: two and two.
        for k, g in ((0, 1), (.17, .8), (.62, .55), (.79, .45)): at(o + 1 + k * .8, mix((0, boom(130, 70, .09, 38), .8), (0, band(noise(.05), 300, 1700) * decay(.05, 75), .6)), .17 * g, dry)
        if part in (1, 2, 3):
            for q, (n, d) in (late if part == 2 else tune).items():
                if int(q // 4) == b % 8 and not (part == 3 and q > 24): at(part * 32 + q + (.09 if q % 1 == .5 else 0), bar(hz(n), 1.8, 2.6) * (1 + .18 * np.sin(2 * np.pi * 4.6 * t(1.8))), .15)
    out = low(out, 5200); ir = low(noise(1.8) * np.exp(-3.2 * t(1.8)), 2400); ir /= np.sqrt((ir ** 2).sum()); out = out + fftconvolve(out, ir)[:len(out)] * .22 + dry
    hush = band(noise(total / R + 5), 120, 900)[:len(out)] * .010; out = out + hush; loop = out[:total].copy(); tail = out[total:]; loop[:len(tail)] += tail; return loop
S["ride"] = lambda: (ride(), .62, True, 3)

if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name in sys.argv[1:] or S: x, peak, *more = S[name](); save(name, x, peak, *more)
