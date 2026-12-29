"""Turns the painted pictures in art/new/ into the game's pictures in assets/gfx/.

python tools/art.py [name of a painted picture ...]   (without names: all that are there)
Things are painted on flat magenta: that is taken away, with its tint in the soft edges. In the carriages the window panes are magenta: there the land outside is seen.
"""
import sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageFilter
from scipy.ndimage import binary_erosion, distance_transform_edt, gaussian_filter, label
ROOT = Path(__file__).resolve().parent.parent; ART = ROOT / "art/new"; OUT = ROOT / "assets/gfx"; OUT.mkdir(parents=True, exist_ok=True); made = []
TOUCHING = {"folk4"}  # sheets on which two things touch
want = set(sys.argv[1:])
def have(n): return (ART / f"{n}.png").exists() and (not want or n in want)

def clear(name):
    rgb = np.asarray(Image.open(ART / f"{name}.png").convert("RGB")).astype(np.float32); ground = np.array([255., 0., 255.], np.float32)
    pink = np.clip((np.minimum(rgb[..., 0], rgb[..., 2]) - rgb[..., 1]) / 250, 0, 1); a = 1 - np.clip((pink - .06) / .72, 0, 1)
    out = np.clip((rgb - (1 - a[..., None]) * ground) / np.maximum(a[..., None], .08), 0, 255)
    spill = np.maximum(0, np.minimum(out[..., 0], out[..., 2]) - out[..., 1]); out[..., 0] -= spill; out[..., 2] -= spill; a[a < .05] = 0
    # Empty places take the colour of what is nearest, or it would be seen at the edges of a picture made smaller.
    near = distance_transform_edt(a < .6, return_distances=False, return_indices=True); empty = a < .6
    if not empty.all(): out[empty] = out[near[0][empty], near[1][empty]]
    return np.dstack([out, a * 255]).astype(np.uint8)
def cool(p):
    """What is bluish violet at the edges of thin things becomes blue."""
    r, g, b = (p[..., k].astype(np.float32) for k in range(3)); v = (b > g) & (b > r); p[..., 0] = np.where(v, np.minimum(r, g * .78), r).astype(p.dtype); return p
def save(im, name): im.save(OUT / f"{name}.png", optimize=True); made.append((name, im.size, (OUT / f"{name}.png").stat().st_size // 1024))
def bounds(a): ys, xs = np.where(a); return xs.min(), ys.min(), xs.max() + 1, ys.max() + 1
def small(im, longest): f = longest / max(im.size); return im if f >= 1 else im.resize((max(1, round(im.width * f)), max(1, round(im.height * f))), Image.LANCZOS)

def sheet(name, cols, rows, names, longest, same=False):
    """The things of a sheet, each cut to itself. With `same`, all are made smaller by one measure."""
    if not have(name): return
    px = clear(name); px = cool(px) if name == "near_reeds" else px; h, w = px.shape[:2]; solid = px[..., 3] > 40; marks, n = label(binary_erosion(solid, iterations=6) if name in TOUCHING else solid); sizes = np.bincount(marks.ravel()); cut = []; cell = {}
    if name in TOUCHING: near = distance_transform_edt(marks == 0, return_distances=False, return_indices=True); marks = np.where(solid, marks[near[0], near[1]], 0); sizes = np.bincount(marks.ravel(), minlength=n + 1)
    ys, xs = np.indices(solid.shape); sx = np.bincount(marks.ravel(), xs.ravel(), n + 1); sy = np.bincount(marks.ravel(), ys.ravel(), n + 1)
    for m in range(1, n + 1):
        if sizes[m] > 60: cell.setdefault((int(sy[m] / sizes[m] * rows / h) * cols + int(sx[m] / sizes[m] * cols / w)), []).append(m)
    for k in range(cols * rows):
        keep = np.isin(marks, cell.get(k, [])) & solid; assert keep.any(), f"{name}: nothing in place {k}"; q = px.copy(); q[..., 3][~keep] = 0; x0, y0, x1, y1 = bounds(keep); cut.append(Image.fromarray(q, "RGBA").crop((x0 - 2, y0 - 2, x1 + 2, y1 + 2)))
    one = longest / max(max(c.size) for c in cut)
    for c, s in zip(cut, names): f = min(1, one if same else longest / max(c.size)); save(c.resize((max(1, round(c.width * f)), max(1, round(c.height * f))), Image.LANCZOS), s)

# The train in other colours: only what is red is painted over.
COATS = {1: (46, 104, 78), 2: (214, 216, 208), 3: (38, 52, 96)}
def coated(im, k):
    p = np.asarray(im).astype(np.float32).copy(); r, g, b = p[..., 0], p[..., 1], p[..., 2]; red = np.clip((r - np.maximum(g, b)) / np.maximum(r, 1) / .5 - .55, 0, 1) * np.clip((r * .47 - g) / 12, 0, 1)
    v = (r * .6 + g * .4 + b * .2) / 150; new = np.stack([np.clip(c * v, 0, 255) for c in COATS[k]], -1); p[..., :3] = p[..., :3] * (1 - red[..., None]) + new * red[..., None]; return Image.fromarray(p.astype(np.uint8), "RGBA")

for name, to, longest in (("shell2", "shell", 1000), ("loco", "loco", 1400)):
    if have(name):
        p = clear(name); x0, y0, x1, y1 = bounds(p[..., 3] > 128); im = Image.fromarray(p, "RGBA").crop((x0, y0, x1, y1))
        if name == "shell2":
            a = np.asarray(im)[..., 3] < 60; my, mx = a[a.shape[0] // 2], a[:, a.shape[1] // 2]; xs = np.where(my)[0]; ys = np.where(mx[int(len(mx) * .1):int(len(mx) * .85)])[0] + int(len(mx) * .1)
            print("the opening: x %.3f-%.3f, y from below %.3f-%.3f; as wide as high x %.3f" % (xs.min() / im.width, xs.max() / im.width, 1 - ys.max() / im.height, 1 - ys.min() / im.height, im.width / im.height))
        im = small(im, longest); save(im, to)
        for k in COATS: save(coated(im, k), f"{to}{k}")

for car in ("commute", "snack", "library", "arcade", "mail", "bath", "sleep", "garden", "karaoke", "cats", "diner", "star"):
    if have(f"car_{car}"): im = Image.fromarray(clear(f"car_{car}"), "RGBA"); top = round(im.height * .025); high = round(im.width / 1.617); save(im.crop((0, top, im.width, min(im.height, top + high))).resize((1000, 618), Image.LANCZOS), f"car_{car}")

for land in ("city", "paddy", "sea", "snow", "blossom", "salt"):
    for kind in ("far", "near"):
        n = f"{kind}_{land}"
        if not have(n): continue
        p = cool(clear(n)).astype(np.float32); a = p[..., 3] / 255; full = np.where((a > .5).mean(axis=1) > (.5 if kind == "far" else .25))[0]; low = full.max() + 1; top = np.where((a > .3).sum(axis=1) > 2)[0].min(); p = p[max(0, top - 4):low - 1]
        # Its right end is laid over its left one, so that it can be repeated.
        a = p[..., 3:] / 255; q = np.dstack([p[..., :3] * a, a]); m = 180; w = q.shape[1]; f = np.linspace(0, 1, m)[None, :, None]; f = f * f * (3 - 2 * f); head = q[:, :m] * f + q[:, w - m:] * (1 - f); q = np.concatenate([head, q[:, m:w - m]], 1)
        a = q[..., 3:]; rgb = q[..., :3] / np.maximum(a, .02); im = np.dstack([np.clip(rgb, 0, 255), a * 255]).astype(np.uint8); save(Image.fromarray(im, "RGBA"), n)
        r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]; warm = np.clip((r - b - 70) / 60, 0, 1) * np.clip((r - 185) / 40, 0, 1) * np.clip((g - 110) / 30, 0, 1) * a[..., 0]; glow = np.clip(warm * .8 + gaussian_filter(warm, 7, mode=("constant", "wrap")) * 2.2, 0, 1)
        l = np.dstack([np.full_like(glow, 255), np.full_like(glow, 190), np.full_like(glow, 100), glow * 255]).astype(np.uint8); save(Image.fromarray(l, "RGBA").resize((l.shape[1] // 2, l.shape[0] // 2), Image.LANCZOS), n + "_l")

if have("key"):
    key = np.asarray(Image.open(ART / "key.png").convert("RGB")).astype(np.float32); lum = key @ np.array([.3, .59, .11], np.float32)
    m = lum[130:220, 770:856]; a = np.clip((m - 70) / 90, 0, 1); save(Image.fromarray(np.dstack([key[130:220, 770:856], a * 255]).astype(np.uint8), "RGBA"), "moon")
    s = lum[215:625]; base = np.percentile(s, 12, axis=1)[:, None]; a = np.clip((s - gaussian_filter(base, (12, 0))) / 62, 0, 1) ** 1.15; t = np.linspace(0, 1, a.shape[0])[:, None]; a *= np.clip(t / .15, 0, 1) * np.clip((1 - t) / .30, 0, 1)
    save(Image.fromarray(np.dstack([np.full(a.shape + (3,), 255), a * 255]).astype(np.uint8), "RGBA"), "clouds")
if have("platform"):
    p = clear("platform"); x0, y0, x1, y1 = bounds(p[..., 3] > 128); save(small(Image.fromarray(p, "RGBA").crop((x0, y0, x1, y1)), 1500), "platform")
if have("icon"): Image.open(ART / "icon.png").convert("RGB").resize((432, 432), Image.LANCZOS).save(ROOT / "app/src/main/res/drawable-nodpi/ic_art.webp", quality=92)
for n in range(4): sheet(f"folk{n + 1}", 4, 1, [f"folk{n * 4 + k}" for k in range(4)], 460, same=True)
for n in range(3): sheet(f"lost{n + 1}", 4, 2, [f"lost{n * 8 + k}" for k in range(8)], 260)
sheet("parts", 3, 2, ["wheel0", "wheel1", "bellows", "lantern", "pipe", "clock"], 360)
sheet("near_reeds", 3, 2, [f"reed{k}" for k in range(6)], 380)
sheet("cats", 3, 2, [f"cat{k}" for k in range(6)], 260)
sheet("icons1", 4, 2, ["i_train", "i_express", "i_craft", "i_lost", "i_shop", "star", "stamp", "whistle"], 220)
sheet("icons2", 4, 2, ["i_gear", "i_sheet", "i_far", "i_lock", "i_ad", "i_bell", "i_ticket", "i_cash"], 220)
print("\n".join(f"{n} {s} {k} KB" for n, s, k in made)); print(sum(k for _, _, k in made), "KB in all")
