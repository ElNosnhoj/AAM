"""Run after installing the test APK on the isolated AAM6 emulator."""
import os
import re
import subprocess
import time
from pathlib import Path

adb = Path(os.environ["LOCALAPPDATA"]) / "Android/Sdk/platform-tools/adb.exe"


def shell(cmd):
    return subprocess.check_output([adb, "-s", "emulator-5596", "shell", cmd],
                                   timeout=60).decode().strip()


def logs():
    return shell("logcat -d -s AAM6Probe:I | tail -100")


if shell("getprop ro.boot.qemu.avd_name") != "AAM6":
    raise RuntimeError("Expected the AAM6 emulator")
shell("input keyevent WAKEUP; wm dismiss-keyguard")
print(shell("am start -S -W -n dev.aam.compare/.Probe"), flush=True)
time.sleep(4)
pid = shell("pidof dev.aam.compare")
assert pid.isdigit()
lines = [line for line in logs().splitlines() if pid in line.split()[2:4]]
a, b = [int(re.findall(k + r" id=(\d+)", "\n".join(lines))[-1]) for k in "AB"]
print("Displays", a, b, flush=True)
print(shell(f"am start -W --display {a} -f 0x18000000 -n 'dev.aam.compare/.Probe$Target'"), flush=True)
taps = f"input -d {a} tap 400 200; input -d {b} tap 400 200"
try:
    shell("sleep 4; " + taps + "; sleep 3; input keyevent SLEEP; sleep 5")
    print(shell("dumpsys power | grep mWakefulness; dumpsys display | grep 'DisplayDeviceInfo.*AAM6-' | cut -c1-140"), flush=True)
    print(shell(taps + "; sleep 5; dumpsys power | grep mWakefulness"), flush=True)
finally:
    shell("input keyevent WAKEUP; wm dismiss-keyguard")
time.sleep(5)
for line in logs().splitlines():
    if pid in line.split()[2:4]:
        print(line.split()[1], line.split("AAM6Probe:")[-1])
