"""The whole game tried by touch on a phone or an emulator.

python3 tools/play.py <debug apk> <release apk> <folder for pictures> [game | release]
The game is one picture, so the debug build says to the log (tag "toegeun") which screen is up ("screen PLAY NONE"), where its buttons are ("places 타기:0.500,0.790|…", in parts of the screen) and what ads and shop do. The release build says nothing: there only pictures and the absence of a crash are looked at.
"game" plays the debug build only, "release" opens the release build only (the two can run at the same time on two emulators); without a word both are done.
"""
import re, subprocess, sys, threading, time
from pathlib import Path
DEBUG, RELEASE, OUT = sys.argv[1], sys.argv[2], Path(sys.argv[3]); PART = sys.argv[4] if len(sys.argv) > 4 else "both"; OUT.mkdir(parents=True, exist_ok=True)
APP = "com.jeiel85.toegeun"; PKG = APP + ".debug"; lines = []; begun = time.time()

def adb(*a, raw=False, wait=120, ok=True):
    r = subprocess.run(["adb", *a], capture_output=True, timeout=wait)
    if ok and r.returncode: raise SystemExit(f"FAILED adb {' '.join(a)[:80]}: {r.stderr.decode(errors='replace')[:300]}")
    return r.stdout if raw else r.stdout.decode("utf-8", "replace")
def sh(c, **k): return adb("shell", c, **k)
def shot(name): (OUT / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p", raw=True)); say(f"shot {name}")
def say(s): print(f"{time.time() - begun:6.1f} {s}", flush=True)
def fail(s): shot("failed"); say("FAILED " + s); print(sh("dumpsys window | grep -E 'mCurrentFocus|mFocusedApp'", ok=False), [(w, b) for w, b in nodes()][:12]); print("\n".join(lines[-40:])); print("crashed:", (crashed() or [None])[0], "\n" + sh(f"dumpsys activity exit-info {PKG} | head -16; pidof {PKG}", ok=False)); raise SystemExit(1)
def nodes():
    """Words and places of what the system shows (the game itself is one picture without words)."""
    xml = sh("uiautomator dump /data/local/tmp/u.xml >/dev/null 2>&1; cat /data/local/tmp/u.xml", ok=False)
    return [(w, tuple(map(int, b))) for n in re.findall(r"<node [^>]*>", xml) for w in re.findall(r'(?:text|content-desc)="([^"]+)"', n) for b in re.findall(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n)]
def middle(b): sh(f"input tap {(b[0] + b[2]) // 2} {(b[1] + b[3]) // 2}")
def clear():
    """Closes what the system lays over a game at first: the note about the full screen, and a slow emulator's "isn't responding"."""
    for _ in range(4):
        b = next((b for w, b in nodes() if w in ("Got it", "Wait", "확인", "대기")), None)
        if b is None: return
        say("closed a note of the system"); middle(b); time.sleep(1)
def listen():
    p = subprocess.Popen(["adb", "logcat", "-v", "raw", "-s", "toegeun:D"], stdout=subprocess.PIPE)
    for l in p.stdout: lines.append(l.decode("utf-8", "replace").rstrip())
def last(head): return next((l for l in reversed(lines) if l.startswith(head)), "")
def until(what, test, wait=25):
    end = time.time() + wait
    while time.time() < end:
        if test(): return
        time.sleep(.1)
    fail(f"waited {wait} s for {what}; screen: {last('screen')!r}, places: {last('places')!r}")
def screen(want, wait=25): until(f"screen {want}", lambda: last("screen") == f"screen {want}", wait); time.sleep(.25)
def places(): return {n: (float(x), float(y)) for n, x, y in re.findall(r"([^|:]+):([\d.]+),([\d.]+)", last("places").removeprefix("places "))}
def touches(): return sum(l.startswith("touch ") for l in list(lines))
def press(name):
    if APP not in sh("dumpsys window | grep mCurrentFocus", ok=False): clear()
    until(f"the button {name}", lambda: name in places(), 12); x, y = places()[name]
    # (Cards slide in: a finger goes for one when it has come to rest, not for where it was a moment ago.)
    still = time.time(); end = still + 6
    while time.time() < end and time.time() - still < .7:
        time.sleep(.1); now = places().get(name, (x, y))
        if now != (x, y): x, y = now; still = time.time()
    # (The game writes down every touch it gets. While windows change places a slow emulator may give one to nobody: only then the button is pressed again.)
    for _ in range(4):
        n = touches(); sh(f"input tap {round(x * W)} {round(y * H)}"); end = time.time() + 5
        while time.time() < end:
            if touches() > n: return
            time.sleep(.05)
        say(f"no touch reached the game for {name}")
    fail(f"the game gets no touches (for the button {name})")
def kept(name): m = re.search(rf'name="{name}">([^<]*)<', sh(f"run-as {PKG} cat shared_prefs/railway.xml", ok=False)); return m and m[1]
def crashed(): return re.search(r"FATAL EXCEPTION.*|signal \d+ \(SIG.*|ANR in com\.jeiel85.*", adb("logcat", "-d", "-b", "main,crash,system", "-t", "3000"))
def start(*extra): sh(f"am start -W -n {PKG}/{APP}.MainActivity " + " ".join(extra))

adb("logcat", "-c"); threading.Thread(target=listen, daemon=True).start()
sh("settings put secure immersive_mode_confirmations confirmed", ok=False)
# (A slow emulator's launcher likes to stop answering, and says so over the game. What happens to the game itself is read from the log: crashed().)
sh("settings put global hide_error_dialogs 1", ok=False)
# (An emulator that draws without a graphics card is slow: with fewer points the same screen goes several times as fast. A phone is left as it is.)
if "sdk" in sh("getprop ro.product.model").lower(): sh("wm size 720x1600; wm density 280"); time.sleep(3)
size = re.findall(r"(\d+)x(\d+)", sh("wm size"))[-1]; W, H = map(int, size)
adb("uninstall", PKG, ok=False); adb("install", "-r", "-g", DEBUG, wait=240); start()
screen("TITLE NONE", 60); clear(); shot("title")

def saved():
    """What the game has written down, as names and values."""
    return dict(l.split("=", 1) for l in (kept("save") or "").replace("&#10;", "\n").splitlines() if "=" in l)
def watch_ad():
    until("the ad", lambda: last("ads reward shown") or last("ads reward closed"), 20); say("an ad is up"); time.sleep(4); shot("ad"); end = time.time() + 75
    while time.time() < end and not last("ads reward closed"):
        if last("ads reward earned"):
            b = next((b for w, b in nodes() if re.search("close|skip|닫기|dismiss", w, re.I)), None)
            if b: middle(b)
            else: sh("input keyevent 4")
        time.sleep(2)
    until("the ad to be closed", lambda: last("ads reward closed"), 5); say(last("ads reward closed"))

def game():
    press("설정"); screen("TITLE SETTINGS"); shot("settings"); press("소리"); until("sound off", lambda: kept("sound") == "off", 8); press("소리"); until("sound on", lambda: kept("sound") == "on", 8)
    press("하는 법"); screen("TITLE HOW"); shot("how"); sh("input keyevent 4"); screen("TITLE SETTINGS"); sh("input keyevent 4"); screen("TITLE NONE"); say("pages and the back key work")
    press("타기"); screen("PLAY NONE"); time.sleep(1.5); shot("first")
    for _ in range(14): sh(f"input tap {W // 2} {round(H * .46)}"); time.sleep(.12)
    until("money for the first work", lambda: "개조" in places(), 20); press("개조"); shot("built")
    # The first station comes after about 45 seconds; the second carriage about then.
    until("a station", lambda: "승객0" in places(), 100); time.sleep(3.2); shot("station"); press("승객1"); until("the train to go on", lambda: "승객0" not in places(), 10); time.sleep(3)
    for _ in range(3):
        if "개조" in places(): press("개조"); time.sleep(.3)
    until("the second carriage", lambda: "새 칸" in places(), 200); press("새 칸"); time.sleep(2); shot("coupled"); say("a passenger is aboard and a second carriage is coupled on")
    press("기적"); time.sleep(.5); shot("whistle")
    for name, over in (("급행", "EXPRESS"), ("공방", "CRAFT"), ("유실물", "LOST"), ("상점", "SHOP")): press(name); screen(f"PLAY {over}"); time.sleep(.5); shot(over.lower())
    say(last("shop")); until("an answer of the ads", lambda: last("ads reward"), 40); say(last("ads reward"))
    if last("ads reward") == "ads reward loaded":
        press("두 배 받기"); watch_ad(); screen("PLAY SHOP", 15); time.sleep(1); n = int(saved()["ads"]); assert (n == 1) == last("ads reward closed").endswith("true"), n; shot("double")
    press("급행"); screen("PLAY EXPRESS"); press("점심 급행"); time.sleep(1); shot("sent"); assert saved()["express"] == "LUNCH", saved(); sh("input keyevent 4"); screen("PLAY NONE")
    press("업무 화면"); screen("DESK NONE"); time.sleep(.5); shot("desk"); sh("input keyevent 4"); screen("PLAY NONE"); press("풍경"); time.sleep(2.5); shot("view"); sh("input keyevent 4"); time.sleep(1)
    # Left for more than a minute: what came in meanwhile is shown.
    sh("input keyevent 3"); time.sleep(66); start(); screen("PLAY BACK", 20); time.sleep(1.2); shot("back"); press("받기"); screen("PLAY NONE"); say("leaving and coming back pays")
    sh("input keyevent 3"); time.sleep(2); was = saved(); sh(f"am force-stop {PKG}"); start(); screen("TITLE NONE", 60); press("타기"); screen("PLAY NONE", 20); now = saved()
    for k in ("level", "train", "aboard", "tally", "express"): assert was[k] == now[k], (k, was[k], now[k])
    say("everything is there after a restart"); shot("again")
    if (c := crashed()): fail(c[0])
    notices(); sh(f"am force-stop {PKG}")

def alarms(): return re.findall(r"window=(\S+)", "\n".join(b for b in sh(f"dumpsys alarm | grep -A3 'type 0 .*{PKG}'", ok=False).split("--") if f"{PKG}/{APP}.Reminder" in b))
def alarm(): return bool(alarms())
def notices():
    """The express gives notice only if the device lets it. Taken away behind the game's back, that is seen, and asked for again."""
    assert kept("notice") == "on", kept("notice"); sh("input keyevent 3"); until("a notice to be planned", alarm, 10); say(f"planned within {alarms()}"); assert len(alarms()) == 2 and "+10m0s0ms" in alarms(), alarms()
    sh(f"pm revoke {PKG} android.permission.POST_NOTIFICATIONS"); time.sleep(2); start(); screen("TITLE NONE", 60); sh("input keyevent 3"); time.sleep(3); assert not alarm(), "a notice is planned that the device would not show"
    start(); screen("TITLE NONE", 30); press("설정"); screen("TITLE SETTINGS"); press("알림"); time.sleep(2); shot("ask"); b = next((b for w, b in nodes() if w in ("Allow", "허용")), None); assert b, "nobody asked whether notices may come"
    middle(b); time.sleep(2); assert "granted=true" in sh(f"dumpsys package {PKG} | grep 'POST_NOTIFICATIONS: granted'"); assert kept("notice") == "on"; shot("allowed")
    sh("input keyevent 3"); until("a notice to be planned again", alarm, 10); say("notices follow what the device lets through")

def release():
    spot = places()["타기"][1]; sh(f"am force-stop {PKG}"); adb("uninstall", APP, ok=False); adb("install", "-r", RELEASE, wait=240); sh(f"am start -W -n {APP}/.MainActivity"); time.sleep(12); clear(); shot("release-title")
    sh(f"input tap {W // 2} {round(spot * H)}"); time.sleep(3); shot("release-play")
    a, b = ((OUT / f"release-{n}.png").stat().st_size for n in ("title", "play")); assert min(a, b) > 300_000, f"pictures of the release build are nearly empty: {a}, {b}"
    assert APP in sh("dumpsys activity activities | grep -m1 ResumedActivity"), "the release build is not in front"
    if (c := crashed()): fail(c[0])

if PART != "release": game()
if PART != "game": release()
say("everything passed")
