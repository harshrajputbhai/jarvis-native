import re
import subprocess
from pathlib import Path

root = Path.home() / "jarvis_native"
pkgs = set()
for gf in root.rglob("build.gradle*"):
    txt = gf.read_text(encoding="utf-8", errors="ignore")
    for m in re.findall(r'applicationId\s*[\"=]\s*[\"\']([^\"\']+)[\"\']', txt):
        pkgs.add(m.strip())

pkg = sorted(pkgs)[0] if pkgs else "com.jarvis.nativecore"
print(f"Detected package: {pkg}")

if subprocess.run(["command", "-v", "am"], shell=True, capture_output=True).returncode == 0:
    subprocess.run(["am", "start", "-n", f"{pkg}/.MainActivity"], check=False)
    print("Sent launch intent (am start). Showing recent logcat...")
    subprocess.run(["logcat", "-d", "-t", "35"], check=False)
else:
    print("ADB/Shizuku shell nahi hai; phone launcher se APK open karke test karein.")
