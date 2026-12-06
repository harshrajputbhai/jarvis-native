import subprocess
from pathlib import Path

HOME = Path.home()
PROJ = HOME / "jarvis_native"
BACKUP = HOME / "jarvis_native_src_backup.tar.gz"

subprocess.run([
    "tar",
    "--exclude=.git",
    "--exclude=.api_keys.json",
    "--exclude=bridge_data/memory.jsonl",
    "--exclude=app/build",
    "--exclude=.gradle",
    "-czf",
    str(BACKUP),
    "-C",
    str(HOME),
    "jarvis_native",
], check=False)
if BACKUP.exists():
    print(f"Backup refreshed: {BACKUP} ({BACKUP.stat().st_size} bytes)")

scripts = [
    "key_pool_readiness.py",
    "bridge_health_watchdog.py",
    "m18_toggle_matrix.py",
    "memory_snapshot_helper.py",
    "apk_launch_helper.py",
    "backup_safety_check.py",
    "part42_backup_and_push.py",
    ".gitignore",
]
subprocess.run(["git", "add"] + scripts, cwd=str(PROJ), check=False)
subprocess.run(["git", "status", "-s"], cwd=str(PROJ), check=False)
cm = subprocess.run(["git", "commit", "-m", "Add Part 42 key pool readiness, bridge watchdog, M18 matrix, memory snap, APK helper, and backup sync"], cwd=str(PROJ), check=False)
if cm.returncode == 0:
    subprocess.run(["git", "push", "-u", "origin", "main"], cwd=str(PROJ), check=False)
else:
    print("Nothing new to commit.")
