"""Smoke test for the dedicated 720x1280 AAM6 Android 13 emulator only."""
import os
import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

adb = Path(os.environ["LOCALAPPDATA"]) / "Android/Sdk/platform-tools/adb.exe"
apk = Path(__file__).resolve().parents[2] / "export/AAM6-View-Test.apk"


def run(*args):
    return subprocess.check_output([adb, "-s", "emulator-5596", *args], timeout=45).decode().strip()


def shell(command):
    return run("shell", command)


def screen():
    time.sleep(0.7)
    shell("uiautomator dump /data/local/tmp/aam6.xml")
    tree = ET.fromstring(shell("cat /data/local/tmp/aam6.xml"))
    texts = {n.get("text"): list(map(int, re.findall(r"\d+", n.get("bounds"))))
             for n in tree.iter("node") if n.get("text")}
    print(list(texts)[:5], flush=True)
    return texts


def tap(bounds):
    x, y, right, bottom = bounds
    shell(f"input tap {(x + right)//2} {(y + bottom)//2}")


if shell("getprop ro.boot.qemu.avd_name") != "AAM6":
    raise RuntimeError("Expected dedicated AAM6 emulator")
print(run("install", "-r", str(apk)), flush=True)
shell("input keyevent WAKEUP; wm dismiss-keyguard")
print(shell("am start -S -W -n dev.aam.wrapper/.Sample"), flush=True)
views = screen()
assert "AAM6    /    Sample" in views
tap(views["Playlist name"])
shell("input text Evening")
time.sleep(1)
if "mInputShown=true" in shell("dumpsys input_method"):
    shell("input keyevent BACK")
assert "Evening" in screen()
shell("input swipe 370 1000 370 330 750")
views = screen()
assert "Track 1" not in views
track = next(t for t, bounds in views.items() if t.startswith("Track ") and 300 < bounds[1] < 800)
tap(views[track])
detail = screen()
assert "AAM6    /    Detail" in detail and track + " / Evening" in detail
shell("input keyevent BACK")
assert screen()[track] == views[track]
shell("input keyevent SLEEP")
time.sleep(2)
print(shell("logcat -d -s AAM6:I")[-650:], flush=True)
shell("input keyevent WAKEUP; wm dismiss-keyguard")
assert screen()[track] == views[track]
shell("input swipe 370 310 370 1100 180")
assert "Evening" in screen()
print("PASS: input, scrolling, detail, return, sleep/wake and retained text")
