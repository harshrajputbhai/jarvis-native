import shutil
import subprocess
from pathlib import Path

home = Path.home()
proj = home / "jarvis_native"
backup = home / "jarvis_native_src_backup.tar.gz"
dl_dir = home / "storage" / "downloads"

print("=== RUNTIME & ENV DOCTOR ===")
usage = shutil.disk_usage(str(home))
print(f"Storage free  : {usage.free // (1024*1024)} MB / {usage.total // (1024*1024)} MB")
print(f"Downloads link: {'OK' if dl_dir.exists() else 'MISSING (run termux-setup-storage)'}")

gi = proj / ".gitignore"
gi_txt = gi.read_text(encoding="utf-8", errors="ignore") if gi.exists() else ""
print(f".gitignore    : {'OK' if '.api_keys.json' in gi_txt else 'CHECK .api_keys.json RULE'}")

if backup.exists():
    t_chk = subprocess.run(["tar", "-tzf", str(backup)], capture_output=True, text=True)
    has_secret = ".api_keys.json" in (t_chk.stdout or "")
    print(f"Backup tar.gz : {backup.stat().st_size} bytes | tar_valid={t_chk.returncode == 0} | secret_leaked={has_secret}")
else:
    print("Backup tar.gz : MISSING")
