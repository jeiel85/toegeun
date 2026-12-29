#!/bin/bash
# tools/shots.sh <what,what,...> [columns]: pictures of the game, one beside the other in build/shots/sheet.jpg. What there is to ask for: Desktop.kt. (After a change of code: tools/quick.sh all, or ./gradlew :desktop:path.)
cd "$(dirname "$0")/../assets" || exit 1; rm -rf ../build/shots; mkdir -p ../build/shots
if [ -f ../build/quick/cp ]; then CP=$(cat ../build/quick/cp); else CP=$(cat ../desktop/build/classpath.txt); fi
java -Xmx500m -Dfile.encoding=UTF-8 -cp "$CP" com.jeiel85.toegeun.DesktopKt shots ../build/shots "$1" || exit 1
COLS=${2:-5} PYTHONUTF8=1 python - <<'PY'
import glob,os
from PIL import Image
f=sorted(glob.glob("../build/shots/*.png")); n=len(f); c=min(int(os.environ["COLS"]),n); a=Image.open(f[0]); w=min(a.width,540); h=a.height*w//a.width; s=Image.new("RGB",(c*(w+6),((n+c-1)//c)*(h+6)))
for i,p in enumerate(f): s.paste(Image.open(p).convert("RGB").resize((w,h),Image.LANCZOS),((i%c)*(w+6),(i//c)*(h+6)))
s.save("../build/shots/sheet.jpg",quality=90)
PY
