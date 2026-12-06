import subprocess
from pathlib import Path

HOME = Path.home()
BACKUP = HOME / "jarvis_native_src_backup.tar.gz"

print("=== BACKUP INTEGRITY VERIFIER ===")
if not BACKUP.exists():
    print("Backup missing: ~/jarvis_native_src_backup.tar.gz")
    raise SystemExit(0)

res = subprocess.run(["tar", "-tzf", str(BACKUP)], capture_output=True, text=True)
files = [ln for ln in (res.stdout or "").splitlines() if ln.strip()]
has_keys = any(".api_keys.json" in f for f in files)
print(f"Archive Path : {BACKUP}")
print(f"Size         : {BACKUP.stat().st_size} bytes")
print(f"Tar Valid    : {res.returncode == 0} ({len(files)} entries)")
print(f"Secret Safe  : {not has_keys}")
