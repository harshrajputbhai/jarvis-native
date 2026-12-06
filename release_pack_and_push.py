import subprocess
from pathlib import Path

home = Path.home()
proj = home / "jarvis_native"
backup = home / "jarvis_native_src_backup.tar.gz"

print("=== 1. REFRESH BACKUP ARCHIVE (EXCLUDING SECRETS & .GIT) ===")
subprocess.run([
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
], check=False)
if backup.exists():
    print(f"Backup ready: {backup} ({backup.stat().st_size} bytes)")

print("\n=== 2. STAGE, COMMIT & PUSH TO GITHUB (MAIN) ===")
new_files = [
    "key_pool_manager_pro.py",
    "bridge_supervisor.py",
    "modules_matrix_sync.py",
    "memory_vault_tool.py",
    "android_build_inspector.py",
    "runtime_env_doctor.py",
    "release_pack_and_push.py",
    ".gitignore",
]
subprocess.run(["git", "add"] + new_files, cwd=str(proj), check=False)
subprocess.run(["git", "status", "-s"], cwd=str(proj), check=False)
cm = subprocess.run(["git", "commit", "-m", "Add 7x pro key manager, bridge supervisor, module matrix, memory vault, and audits"], cwd=str(proj), check=False)
if cm.returncode == 0:
    subprocess.run(["git", "push", "-u", "origin", "main"], cwd=str(proj), check=False)
else:
    print("Nothing new to commit.")
