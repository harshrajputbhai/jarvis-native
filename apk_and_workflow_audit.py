import re
import zipfile
from pathlib import Path

HOME = Path.home()
PROJ = HOME / "jarvis_native"
SRC = PROJ / "app" / "src"
WF = PROJ / ".github" / "workflows" / "build-apk.yml"
APK = HOME / "storage" / "downloads" / "jarvis.apk"

print("=== APK & WORKFLOW AUDIT ===")
print("Workflow (.github/workflows/build-apk.yml):", "OK" if WF.exists() else "MISSING")

if SRC.exists():
    kts = list(SRC.rglob("*.kt"))
    xmls = list(SRC.rglob("*.xml"))
    txt = "\n".join(p.read_text(encoding="utf-8", errors="ignore") for p in (kts + xmls))
    mods = sorted(set(re.findall(r"\bM(?:0[1-9]|1[0-8])\b", txt)))
    print(f"App Source   : {len(kts)} .kt | {len(xmls)} .xml | Modules={len(mods)}/18")
else:
    print("App Source   : app/src missing")

if APK.exists():
    print(f"APK File     : {APK} ({APK.stat().st_size} bytes)")
    try:
        with zipfile.ZipFile(APK, "r") as zf:
            print(f"APK Entries  : {len(zf.namelist())} entries")
    except Exception as e:
        print(f"APK Warning  : {e}")
else:
    print("APK File     : ~/storage/downloads/jarvis.apk missing")
