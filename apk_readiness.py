import re
from pathlib import Path

root = Path.home() / "jarvis_native"
wf = root / ".github" / "workflows" / "build-apk.yml"
src = root / "app" / "src"
dl = Path.home() / "storage" / "downloads"

print("=== APK BUILD & ANDROID READINESS ===")
print("Workflow (build-apk.yml):", "EXISTS" if wf.exists() else "MISSING")

if src.exists():
    kt_files = list(src.rglob("*.kt"))
    xml_files = list(src.rglob("*.xml"))
    all_txt = "\n".join(p.read_text(encoding="utf-8", errors="ignore") for p in (kt_files + xml_files))
    mods = sorted(set(re.findall(r"\bM(?:0[1-9]|1[0-8])\b", all_txt)))
    has_bridge = "8765" in all_txt or "callBridge" in all_txt
    has_mod_sync = "syncModuleState" in all_txt or "/module" in all_txt
    print(f"Kotlin/XML files       : {len(kt_files)} .kt | {len(xml_files)} .xml")
    print(f"Mega-Modules detected  : {len(mods)}/18 ({', '.join(mods[:6])}{'...' if len(mods) > 6 else ''})")
    print(f"Bridge (8765) wired    : {has_bridge}")
    print(f"Module sync wired      : {has_mod_sync}")
else:
    print("app/src directory missing")

if dl.exists():
    apks = sorted(dl.glob("*.apk"), key=lambda p: p.stat().st_mtime, reverse=True)
    print(f"Downloads APKs found   : {len(apks)}")
    for p in apks[:3]:
        print(f"  - {p.name} ({p.stat().st_size} bytes)")
else:
    print("Downloads APKs found   : ~/storage/downloads not linked yet")
