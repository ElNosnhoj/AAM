import os
import re
import tempfile
import zipfile
import subprocess
from pathlib import Path

src = Path(__file__).resolve().parent
root = src.parents[2]
sdk = Path(os.environ["LOCALAPPDATA"]) / "Android/Sdk"
tools = sdk / "build-tools/34.0.0"
platform = sdk / "platforms/android-33/android.jar"
arsc = root / "tools/lib/ARSCLib-1.3.8.jar"
key = Path(tempfile.gettempdir()) / "aam6-prototype.jks"
out = Path(tempfile.gettempdir()) / "aam6-nuvio-test.apk"


def run(*args):
    subprocess.run(args, check=True)


with tempfile.TemporaryDirectory() as folder:
    w = Path(folder)
    if not key.exists():
        run("keytool", "-genkeypair", "-keystore", key, "-storepass", "android", "-keypass", "android",
            "-alias", "prototype", "-keyalg", "RSA", "-validity", "3650", "-dname", "CN=AAM6 Local Test")
    run("javac", "-cp", arsc, "-d", w, src / "Manifest.java")
    run("javac", "--release", "8", "-cp", platform, "-d", w, src / "Probe.java")
    run("java", "-cp", tools / "lib/d8.jar", "com.android.tools.r8.D8", "--min-api", "24",
        "--lib", platform, "--output", w, *w.glob("dev/aam/diagnostics/*.class"))
    with zipfile.ZipFile(root / "import/nuvio1-1-arm64-v8a-release.apk") as z, zipfile.ZipFile(w / "base.apk", "w") as dest:
        mf = w / "AndroidManifest.xml"
        mf.write_bytes(z.read(mf.name))
        run("java", "-cp", str(arsc) + os.pathsep + str(w), "Manifest", mf)
        assert "classes5.dex" not in z.namelist()
        for entry in z.infolist():
            name = entry.filename
            if re.match(r"META-INF/[^/]+\.(SF|MF|RSA|DSA|EC)$", name, re.I):
                continue
            dest.writestr(entry, mf.read_bytes() if name == mf.name else z.read(entry))
        dest.write(w / "classes.dex", "classes5.dex")
    run(tools / "zipalign.exe", "-p", "4", w / "base.apk", w / "aligned.apk")
    signer = tools / "lib/apksigner.jar"
    run("java", "-jar", signer, "sign", "--ks", key, "--ks-pass", "pass:android",
        "--v4-signing-enabled", "false", "--out", out, w / "aligned.apk")
    run("java", "-jar", signer, "verify", "--verbose", out)
    print(out)
