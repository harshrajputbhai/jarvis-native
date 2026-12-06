import json
import urllib.request
from pathlib import Path
from manage_keys import load_cfg

BASE = Path.home() / "jarvis_native"
CFG = load_cfg()

def http_check(url: str, timeout: float = 2.5) -> str:
    try:
        with urllib.request.urlopen(url, timeout=timeout) as r:
            return f"OK ({r.status}) -> {r.read().decode('utf-8', errors='replace')[:120]}"
    except Exception as e:
        return f"OFFLINE ({e})"

prov_counts = {k: len(v.get("keys") or []) for k, v in (CFG.get("providers") or {}).items()}
mod_path = BASE / "bridge_data" / "modules_state.json"
mods = json.loads(mod_path.read_text(encoding="utf-8")) if mod_path.exists() else {}
active_mods = sum(1 for v in mods.values() if v)
mem_path = BASE / "bridge_data" / "memory.jsonl"
mem_count = len(mem_path.read_text(encoding="utf-8", errors="ignore").splitlines()) if mem_path.exists() else 0
backup_path = Path.home() / "jarvis_native_src_backup.tar.gz"
dl_apks = sorted((Path.home() / "storage" / "downloads").glob("*.apk"), key=lambda p: p.stat().st_mtime, reverse=True) if (Path.home() / "storage" / "downloads").exists() else []

print("==========================================")
print("       JARVIS NATIVE SYSTEM STATUS        ")
print("==========================================")
print("Bridge (127.0.0.1:8765) :", http_check("http://127.0.0.1:8765/ping"))
print("Ollama (127.0.0.1:11434):", http_check(f"{str(CFG.get('local_url') or 'http://127.0.0.1:11434').rstrip('/')}/api/tags"))
print("1B Target Model         :", CFG.get("local_1b_model", "llama3.2:1b"))
print("API Keys Total          :", sum(prov_counts.values()), prov_counts)
print("Modules Active          :", f"{active_mods}/18" if mods else "default 18/18")
print("Memory Entries          :", mem_count)
print("Backup Archive          :", f"READY ({backup_path.stat().st_size} bytes)" if backup_path.exists() else "NOT CREATED YET")
print("Latest Downloaded APK   :", dl_apks[0].name if dl_apks else "NONE IN DOWNLOADS YET")
print("==========================================")
