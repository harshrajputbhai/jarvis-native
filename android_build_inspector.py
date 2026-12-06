import re
import zipfile
from pathlib import Path

home = Path.home()
proj = home / "jarvis_native"
src = proj / "app" / "src"
wf = proj / ".github" / "workflows" / "build-apk.yml"
apk = home / "storage" / "downloads" / "jarvis.apk"

print("=== ANDROID BUILD & SOURCE INSPECTOR ===")
print("Workflow file :", "FOUND" if wf.exists() else "MISSING")

if src.exists():
    kts = list(src.rglob("*.kt"))
    xmls = list(src.rglob("*.xml"))
    blob = "\n".join(p.read_text(encoding="utf-8", errors="ignore") for p in (kts + xmls))
    mods = sorted(set(re.findall(r"\bM(?:0[1-9]|1[0-8])\b", blob)))
    print(f"Source files  : {len(kts)} .kt | {len(xmls)} .xml")
    print(f"M01-M18 found : {len(mods)}/18")
    print(f"callBridge    : {'YES' if 'callBridge' in blob else 'NO'} | syncModuleState: {'YES' if 'syncModuleState' in blob else 'NO'}")
else:
    print("Source files  : app/src directory not present")

if apk.exists():
    print(f"Downloaded APK: {apk} ({apk.stat().st_size} bytes)")
    try:
        with zipfile.ZipFile(apk, "r") as zf:
            entries = zf.namelist()
            has_dex = any(e.startswith("classes") and e.endswith(".dex") for e in entries)
            has_manifest = "AndroidManifest.xml" in entries
            print(f"APK zip check : OK ({len(entries)} entries) | dex={has_dex} | manifest={has_manifest}")
    except Exception as e:
        print(f"APK zip check : WARN ({e})")
else:
    print("Downloaded APK: ~/storage/downloads/jarvis.apk not found")
