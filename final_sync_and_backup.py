import subprocess
from pathlib import Path

home = Path.home()
proj = home / "jarvis_native"
backup = home / "jarvis_native_src_backup.tar.gz"

print("=== 1. REFRESH BACKUP ARCHIVE ===")
cmd_tar = [
    "tar",
    "--exclude=.git",
    "--exclude=.api_keys.json",
    "--exclude=bridge_data/memory.jsonl",
    "--exclude=app/build",
    "--exclude=.gradle",
    "-czf",
    str(backup),
    "-C",
    str(home),
    "jarvis_native",
]
subprocess.run(cmd_tar, check=False)
if backup.exists():
    print(f"Backup updated: {backup} ({backup.stat().st_size} bytes)")

print("\n=== 2. GIT STAGE, COMMIT & PUSH ===")
subprocess.run(["git", "add", "live_e2e_verify.py", "keys_batch_helper.py", "apk_install_guide.py", "final_sync_and_backup.py", ".gitignore"], cwd=str(proj), check=False)
subprocess.run(["git", "status", "-s"], cwd=str(proj), check=False)
c_res = subprocess.run(["git", "commit", "-m", "Add live E2E verifier, batch key helper, APK guide, and backup sync"], cwd=str(proj), check=False)
if c_res.returncode == 0:
    subprocess.run(["git", "push", "-u", "origin", "main"], cwd=str(proj), check=False)
else:
    print("Nothing new to commit.")
