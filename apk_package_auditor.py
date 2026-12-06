import re
import zipfile
from pathlib import Path

HOME = Path.home()
PROJ = HOME / "jarvis_native"
SRC = PROJ / "app" / "src"
APK = HOME / "storage" / "downloads" / "jarvis.apk"

print("=== APK & KOTLIN/XML PACKAGE AUDITOR ===")
if SRC.exists():
    kt_list = list(SRC.rglob("*.kt"))
    xml_list = list(SRC.rglob("*.xml"))
    combined = "\n".join(p.read_text(encoding="utf-8", errors="ignore") for p in (kt_list + xml_list))
    found_mods = sorted(set(re.findall(r"\bM(?:0[1-9]|1[0-8])\b", combined)))
    print(f"Kotlin/XML   : {len(kt_list)} .kt | {len(xml_list)} .xml")
    print(f"Mega Modules : {len(found_mods)}/18")
    print(f"Endpoints/Fns: callBridge={'callBridge' in combined} | syncModuleState={'syncModuleState' in combined}")
else:
    print("app/src folder missing")

if APK.exists():
    print(f"APK File     : {APK} ({APK.stat().st_size} bytes)")
    try:
        with zipfile.ZipFile(APK, "r") as zf:
            names = zf.namelist()
            dex_files = [n for n in names if n.startswith("classes") and n.endswith(".dex")]
            print(f"APK Zip      : VALID ({len(names)} entries, {len(dex_files)} dex file(s))")
    except Exception as e:
        print(f"APK Zip      : ERROR ({e})")
else:
    print("APK File     : ~/storage/downloads/jarvis.apk not found")
