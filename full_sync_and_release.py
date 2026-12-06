import subprocess
from pathlib import Path

HOME = Path.home()
PROJ = HOME / "jarvis_native"
BACKUP = HOME / "jarvis_native_src_backup.tar.gz"

print("=== 1. CREATE FRESH SOURCE BACKUP FOR DRIVE/LOCAL SAFETY ===")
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
    print(f"Updated: {BACKUP} ({BACKUP.stat().st_size} bytes)")

print("\n=== 2. STAGE, COMMIT & PUSH NEW SCRIPTS TO GITHUB (MAIN) ===")
scripts = [
    "key_vault_suite.py",
    "bridge_and_ollama_runner.py",
    "mega_modules_matrix.py",
    "memory_archive_tool.py",
    "apk_package_auditor.py",
    "storage_and_backup_guard.py",
    "full_sync_and_release.py",
    ".gitignore",
]
subprocess.run(["git", "add"] + scripts, cwd=str(PROJ), check=False)
subprocess.run(["git", "status", "-s"], cwd=str(PROJ), check=False)
res = subprocess.run(["git", "commit", "-m", "Add 7x key vault, bridge/1B runner, module matrix, memory archive, APK auditor, and backup guard"], cwd=str(PROJ), check=False)
if res.returncode == 0:
    subprocess.run(["git", "push", "-u", "origin", "main"], cwd=str(PROJ), check=False)
else:
    print("No new changes to commit.")
