import subprocess
import zipfile
from pathlib import Path

apk = Path.home() / "storage" / "downloads" / "jarvis.apk"
print("=== APK INSTALL CHECK ===")
if not apk.exists():
    print("jarvis.apk ~/storage/downloads mein nahi mila.")
    raise SystemExit(0)

size = apk.stat().st_size
print(f"Path: {apk} | Size: {size} bytes")
if size < 5000:
    print("Warning: File ka size bahut chhota hai; GitHub Actions se fresh APK artifact check karein.")
else:
    try:
        with zipfile.ZipFile(apk, "r") as zf:
            print(f"Archive valid: {len(zf.namelist())} entries found.")
    except Exception as e:
        print(f"Archive warning: {e}")

subprocess.run(["termux-open", str(apk)], check=False)
