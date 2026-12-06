import shutil
import subprocess
from pathlib import Path

HOME = Path.home()
PROJ = HOME / "jarvis_native"
BACKUP = HOME / "jarvis_native_src_backup.tar.gz"
DL = HOME / "storage" / "downloads"

print("=== STORAGE & BACKUP GUARD ===")
du = shutil.disk_usage(str(HOME))
print(f"Disk Free    : {du.free // (1024*1024)} MB / {du.total // (1024*1024)} MB")
print(f"Downloads    : {'LINKED' if DL.exists() else 'NOT LINKED'}")

gi_path = PROJ / ".gitignore"
gi_data = gi_path.read_text(encoding="utf-8", errors="ignore") if gi_path.exists() else ""
print(f"Secret Guard : {'.api_keys.json ignored' if '.api_keys.json' in gi_data else 'WARNING: add .api_keys.json to .gitignore'}")

if BACKUP.exists():
    chk = subprocess.run(["tar", "-tzf", str(BACKUP)], capture_output=True, text=True)
    leaked = ".api_keys.json" in (chk.stdout or "")
    print(f"Backup Archive: {BACKUP} ({BACKUP.stat().st_size} bytes) | valid={chk.returncode == 0} | secret_inside={leaked}")
else:
    print("Backup Archive: MISSING")
