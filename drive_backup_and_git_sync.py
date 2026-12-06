import subprocess
from pathlib import Path

HOME = Path.home()
PROJ = HOME / "jarvis_native"
BACKUP = HOME / "jarvis_native_src_backup.tar.gz"

print("=== 1. REFRESH BACKUP ARCHIVE (NO SECRETS / NO .GIT) ===")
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
    print(f"Backup ready: {BACKUP} ({BACKUP.stat().st_size} bytes)")

print("\n=== 2. STAGE, COMMIT & PUSH TO GITHUB (MAIN) ===")
files = [
    "provider_pool_inspector.py",
    "key_bulk_loader.py",
    "bridge_e2e_suite.py",
    "modules_preset_controller.py",
    "memory_log_auditor.py",
    "apk_and_source_checker.py",
    "drive_backup_and_git_sync.py",
    ".gitignore",
]
subprocess.run(["git", "add"] + files, cwd=str(PROJ), check=False)
subprocess.run(["git", "status", "-s"], cwd=str(PROJ), check=False)
cm = subprocess.run(["git", "commit", "-m", "Add 7x pool inspector, bulk key loader, E2E suite, module presets, memory auditor, and APK/backup sync"], cwd=str(PROJ), check=False)
if cm.returncode == 0:
    subprocess.run(["git", "push", "-u", "origin", "main"], cwd=str(PROJ), check=False)
else:
    print("Nothing new to commit.")
