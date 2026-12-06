import json
import urllib.request
import zipfile
from pathlib import Path
from manage_keys import load_cfg

home = Path.home()
proj = home / "jarvis_native"
cfg = load_cfg()

def check_http(url: str, timeout: float = 2.5) -> str:
    try:
        with urllib.request.urlopen(url, timeout=timeout) as r:
            return f"ONLINE ({r.status})"
    except Exception as e:
        return f"OFFLINE ({e})"

provs = cfg.get("providers") or {}
key_counts = {k: len(v.get("keys") or []) for k, v in provs.items()}
mod_file = proj / "bridge_data" / "modules_state.json"
mods = json.loads(mod_file.read_text(encoding="utf-8")) if mod_file.exists() else {}
active_mods = sum(1 for v in mods.values() if v)
mem_file = proj / "bridge_data" / "memory.jsonl"
mem_rows = len(mem_file.read_text(encoding="utf-8", errors="ignore").splitlines()) if mem_file.exists() else 0
apk_file = home / "storage" / "downloads" / "jarvis.apk"
backup_file = home / "jarvis_native_src_backup.tar.gz"

apk_status = "MISSING"
if apk_file.exists():
    try:
        with zipfile.ZipFile(apk_file, "r") as zf:
            apk_status = f"VALID ZIP ({len(zf.namelist())} entries, {apk_file.stat().st_size}B)"
    except Exception as e:
        apk_status = f"CHECK WARN ({apk_file.stat().st_size}B, {e})"

print("====================================================")
print("          JARVIS NATIVE FINAL READINESS REPORT       ")
print("====================================================")
print("Bridge (127.0.0.1:8765) :", check_http("http://127.0.0.1:8765/ping"))
print("Ollama (127.0.0.1:11434):", check_http(f"{str(cfg.get('local_url') or 'http://127.0.0.1:11434').rstrip('/')}/api/tags"))
print("1B Model Target         :", cfg.get("local_1b_model", "llama3.2:1b"))
print("Total API Keys          :", sum(key_counts.values()), key_counts)
print("Modules ON (M01-M18)    :", f"{active_mods}/18" if mods else "18/18 (default)")
print("Memory Entries          :", mem_rows)
print("Downloaded APK          :", apk_status)
print("Backup Archive          :", f"{backup_file.stat().st_size} bytes" if backup_file.exists() else "MISSING")
print("====================================================")
