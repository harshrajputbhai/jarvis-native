import re
import zipfile
from pathlib import Path

HOME = Path.home()
PROJ = HOME / "jarvis_native"
SRC = PROJ / "app" / "src"
APK = HOME / "storage" / "downloads" / "jarvis.apk"
WF = PROJ / ".github" / "workflows" / "build-apk.yml"

print("=== APK & ANDROID SOURCE CHECKER ===")
print("Workflow (.github/workflows/build-apk.yml):", "PRESENT" if WF.exists() else "MISSING")

if SRC.exists():
    kts = list(SRC.rglob("*.kt"))
    xmls = list(SRC.rglob("*.xml"))
    txt = "\n".join(p.read_text(encoding="utf-8", errors="ignore") for p in (kts + xmls))
    mods = sorted(set(re.findall(r"\bM(?:0[1-9]|1[0-8])\b", txt)))
    print(f"Files         : {len(kts)} .kt | {len(xmls)} .xml")
    print(f"Modules found : {len(mods)}/18")
    print(f"Hooks         : callBridge={'callBridge' in txt} | syncModuleState={'syncModuleState' in txt}")
else:
    print("app/src folder not found")

if APK.exists():
    print(f"APK Path      : {APK} ({APK.stat().st_size} bytes)")
    try:
        with zipfile.ZipFile(APK, "r") as zf:
            names = zf.namelist()
            print(f"APK Archive   : VALID ({len(names)} entries)")
    except Exception as e:
        print(f"APK Archive   : WARN ({e})")
else:
    print("APK Path      : ~/storage/downloads/jarvis.apk missing")
