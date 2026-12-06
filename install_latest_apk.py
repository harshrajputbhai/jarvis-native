import subprocess
from pathlib import Path

dl = Path.home() / "storage" / "downloads"
if not dl.exists():
    print("~/storage/downloads nahi mila. Pehle 'termux-setup-storage' chalayein.")
    raise SystemExit(1)

apks = sorted(dl.glob("*.apk"), key=lambda p: p.stat().st_mtime, reverse=True)
if not apks:
    print("Downloads mein koi .apk file nahi mili. GitHub Actions se APK download karein.")
    raise SystemExit(0)

latest = apks[0]
print("Found APKs:")
for p in apks[:5]:
    print(f"  - {p.name} ({p.stat().st_size} bytes)")

print(f"\nOpening installer for latest APK: {latest.name}")
subprocess.run(["termux-open", str(latest)], check=False)
