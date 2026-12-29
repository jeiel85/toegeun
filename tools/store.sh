#!/bin/bash
# Makes the pictures of the store page in store/: tools/store.sh   (after a change of code: tools/quick.sh all, or ./gradlew :desktop:path)
# The screens are taken from the game itself at 1080x1920, each under a line of words on the painted night sky; the wide picture is the game's own scene too, the icon the painted one.
cd "$(dirname "$0")/.." || exit 1; SIZE=1080x1920 bash tools/shots.sh stand,dusk,choice,desk,lost,snow,wide 7 || exit 1
PYTHONUTF8=1 python - <<'PY'
from pathlib import Path
import glob
from PIL import Image, ImageDraw, ImageFilter, ImageFont
raw = Path("build/shots"); to = Path("store"); font = "assets/fonts/title.ttf"; key = Image.open("art/new/key.png").convert("RGB")
def page(shot, s):
    b = key.crop((0, 0, 330, 587)).resize((1080, 1920), Image.LANCZOS).filter(ImageFilter.GaussianBlur(2)); f = ImageFont.truetype(font, 82); box = f.getbbox(s); assert f.getlength(s) < 980, s
    ImageDraw.Draw(b).text(((1080 - f.getlength(s)) / 2, 150 - (box[1] + box[3]) / 2), s, (251, 243, 224), f); w, h = 940, 1671; m = Image.new("L", (w, h), 0); ImageDraw.Draw(m).rounded_rectangle((0, 0, w - 1, h - 1), 46, fill=255)
    shade = Image.new("L", b.size, 0); shade.paste(m.point(lambda v: v * 150 // 255), (76, 300)); b.paste((6, 10, 20), (0, 0), shade.filter(ImageFilter.GaussianBlur(18))); b.paste(shot.resize((w, h), Image.LANCZOS), (70, 285), m); return b
(to / "screenshots/ko").mkdir(parents=True, exist_ok=True); done = []
for n, (name, s) in enumerate((("stand", "일하는 동안에도 달립니다"), ("choice", "역마다 직장인 한 명"), ("dusk", "하늘은 지금 시각 그대로"), ("snow", "여섯 풍경을 지나는 밤 열차"), ("lost", "급행이 싣고 온 유실물"), ("desk", "업무 화면에서도 달립니다")), 1):
    p = glob.glob(str(raw / f"*-{name}.png"))[0]; im = Image.open(p).convert("RGB"); assert im.size == (1080, 1920); im = page(im, s); im.save(to / f"screenshots/ko/{n}.png", optimize=True); done.append(im)
w = Image.open(glob.glob(str(raw / "*-wide.png"))[0]).convert("RGB"); f = ImageFont.truetype(font, 104); cut = w.crop((0, 640, 1080, 1167)).resize((1024, 500), Image.LANCZOS); d = ImageDraw.Draw(cut, "RGBA"); [d.text((60 + a, 36 + b), "퇴근열차", (13, 21, 38, 90), f) for a in (-3, 0, 3) for b in (-3, 0, 3, 7)]; d.text((60, 36), "퇴근열차", (251, 243, 224, 255), f); cut.save(to / "feature-ko.png", optimize=True)
s = Image.new("RGB", (6 * 304, 540 + 260), (30, 30, 30))
for n, im in enumerate(done): s.paste(im.resize((300, 533), Image.LANCZOS), (n * 304, 0))
s.paste(cut.resize((512, 250)), (0, 545))
if (Path("art/new/icon.png")).exists(): i = Image.open("art/new/icon.png").convert("RGB").resize((512, 512), Image.LANCZOS); i.save(to / "icon-512.png", optimize=True); s.paste(i.resize((240, 240)), (560, 548))
s.save("build/store.jpg", quality=90)
PY
