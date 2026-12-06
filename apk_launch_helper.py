import subprocess
import zipfile
from pathlib import Path

APK = Path.home() / "storage" / "downloads" / "jarvis.apk"
print("=== APK LAUNCH & ARCHIVE HELPER ===")
if not APK.exists():
    print("jarvis.apk ~/storage/downloads mein nahi mila.")
    raise SystemExit(0)

print(f"APK File : {APK} ({APK.stat().st_size} bytes)")
try:
    with zipfile.ZipFile(APK, "r") as zf:
        print(f"Zip Check: OK ({len(zf.namelist())} entries)")
except Exception as e:
    print(f"Zip Check: WARN ({e})")

if "--open" in __import__("sys").argv:
    subprocess.run(["termux-open", str(APK)], check=False)
else:
    print("Installer trigger karne ke liye chalayein: python3 apk_launch_helper.py --open")
