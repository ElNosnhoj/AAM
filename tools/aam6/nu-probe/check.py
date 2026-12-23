"""Read-only lifecycle probe after installing the diagnostic APK on AAM6Native."""
import os
import subprocess
import time
import xml.etree.ElementTree as XML
from pathlib import Path

adb = Path(os.environ["LOCALAPPDATA"]) / "Android/Sdk/platform-tools/adb.exe"


def shell(command):
    return subprocess.check_output([adb, "-s", "emulator-5594", "shell", command],
                                   timeout=90).decode(errors="replace").strip()


def ui():
    time.sleep(2)
    shell("uiautomator dump /data/local/tmp/nuvio-test.xml")
    nodes = XML.fromstring(shell("cat /data/local/tmp/nuvio-test.xml"))
    components = [(n.get("class"), n.get("resource-id"), n.get("bounds"))
                  for n in nodes.iter("node") if n.get("package") == "com.nuvio.app"]
    if not components:
        raise RuntimeError("Nuvio is not visible")
    return components


if shell("getprop ro.kernel.qemu.avd_name") != "AAM6Native":
    raise RuntimeError("Expected the dedicated test emulator")
if "com.nuvio.app.aam6probe" not in shell("dumpsys package com.nuvio.app"):
    raise RuntimeError("Diagnostic APK required")
launch = "am start -W -n com.nuvio.app/.launcher.AppIconDefault"
shell("input keyevent WAKEUP; wm dismiss-keyguard")
print(shell(launch))
time.sleep(4)
before = ui()
pid = shell("pidof com.nuvio.app")
assert pid.isdigit()
try:
    shell("input keyevent HOME; sleep 3")
    print(shell(launch))
    print("Home and return, same layout:", before == ui())
    shell("input keyevent SLEEP; sleep 4")
    print(shell("dumpsys power | grep mWakefulness"))
finally:
    shell("input keyevent WAKEUP; wm dismiss-keyguard")
print("Sleep and wake, same layout:", before == ui())
print("Same process:", pid == shell("pidof com.nuvio.app"))
print(shell(f"logcat -d --pid={pid} -s NuvioProbe:I | tail -35"))
