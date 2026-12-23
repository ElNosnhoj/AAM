"""Exercise only the 720 x 1280 AAM6 emulator, no phone or DHU."""
from pathlib import Path
import os
import re
import subprocess
import time

adb = Path(os.environ["LOCALAPPDATA"]) / "Android/Sdk/platform-tools/adb.exe"


def run(*args):
    return subprocess.check_output([adb, "-s", "emulator-5596", *args], timeout=75).decode().strip()


def shell(cmd):
    return run("shell", cmd)


if shell("getprop ro.boot.qemu.avd_name") != "AAM6" or "720x1280" not in shell("wm size"):
    raise RuntimeError("Expected dedicated AAM6 emulator")
if "CredentialType: None" not in shell("dumpsys lock_settings"):
    raise RuntimeError("Expected unsecured emulator")
apk, = (Path(__file__).parent / "build/outputs/apk/debug").glob("*.apk")
print(run("install", "-r", str(apk)))
shell("input keyevent WAKEUP; wm dismiss-keyguard")
print(shell("am start -S -W -n dev.aam.catalog/.Catalog"))
time.sleep(2)
pid = shell("pidof dev.aam.catalog")
assert pid.isdigit(), shell("logcat -d -s AndroidRuntime:E | tail -24")


def log():
    return shell(f"logcat -d --pid={pid} -s CatalogTest:I AndroidRuntime:E")


def report():
    print(log()[-1100:], flush=True)


shell("input tap 250 210; sleep 1; input text 1; sleep 1; input tap 350 98; sleep 3")
report()
d = int(re.findall(r"moved id=(\d+)", log())[-1])
touch = f"input -d {d}"
shell(f"{touch} swipe 440 350 440 120 550; sleep 2; {touch} tap 360 230; sleep 7")
report()
shell(f"{touch} tap 85 32; sleep 1; input tap 350 98; sleep 2")
report()
