import zipfile
from pathlib import Path

home = Path.home()
proj = home / "jarvis_native"
apk = home / "storage" / "downloads" / "jarvis.apk"
backup = home / "jarvis_native_src_backup.tar.gz"

print("=== APK & BACKUP INTEGRITY AUDIT ===")
if apk.exists():
    print(f"APK file   : {apk} ({apk.stat().st_size} bytes)")
    try:
        with zipfile.ZipFile(apk, "r") as zf:
            names = zf.namelist()
            print(f"APK zip    : VALID ({len(names)} entries) | sample={names[:4]}")
    except Exception as e:
        print(f"APK zip    : CHECK FAILED ({e})")
else:
    print("APK file   : ~/storage/downloads/jarvis.apk not found")

if backup.exists():
    print(f"Backup tar : {backup} ({backup.stat().st_size} bytes)")
else:
    print("Backup tar : ~/jarvis_native_src_backup.tar.gz not found")

kt_count = len(list((proj / "app" / "src").rglob("*.kt"))) if (proj / "app" / "src").exists() else 0
xml_count = len(list((proj / "app" / "src").rglob("*.xml"))) if (proj / "app" / "src").exists() else 0
print(f"App source : {kt_count} .kt files | {xml_count} .xml files")
