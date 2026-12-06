import subprocess
from pathlib import Path

HOME = Path.home()
BACKUP = HOME / "jarvis_native_src_backup.tar.gz"
PROJ = HOME / "jarvis_native"

print("=== BACKUP & GIT SAFETY CHECK ===")
if BACKUP.exists():
    res = subprocess.run(["tar", "-tzf", str(BACKUP)], capture_output=True, text=True)
    entries = [x for x in (res.stdout or "").splitlines() if x.strip()]
    leaked = any(".api_keys.json" in x for x in entries)
    print(f"Backup tar.gz : {BACKUP.stat().st_size} bytes | valid={res.returncode == 0} | secret_leaked={leaked}")
else:
    print("Backup tar.gz : MISSING")

gi = PROJ / ".gitignore"
gi_txt = gi.read_text(encoding="utf-8", errors="ignore") if gi.exists() else ""
print(f".gitignore    : {'.api_keys.json protected' if '.api_keys.json' in gi_txt else 'MISSING .api_keys.json'}")
