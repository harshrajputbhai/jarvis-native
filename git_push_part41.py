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
    print(f"Backup updated: {BACKUP} ({BACKUP.stat().st_size} bytes)")

added = [
    "provider_key_sanitizer.py",
    "bridge_latency_bench.py",
    "modules_batch_scheduler.py",
    "memory_json_inspector.py",
    "apk_and_workflow_audit.py",
    "backup_integrity_verifier.py",
    "git_push_part41.py",
    ".gitignore",
]
subprocess.run(["git", "add"] + added, cwd=str(PROJ), check=False)
subprocess.run(["git", "status", "-s"], cwd=str(PROJ), check=False)
cm = subprocess.run(["git", "commit", "-m", "Add Part 41 key sanitizer, latency bench, batch modules, memory inspector, APK audit, backup verifier, and push helper"], cwd=str(PROJ), check=False)
if cm.returncode == 0:
    subprocess.run(["git", "push", "-u", "origin", "main"], cwd=str(PROJ), check=False)
else:
    print("Nothing new to commit.")
