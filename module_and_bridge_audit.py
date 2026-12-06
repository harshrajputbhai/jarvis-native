import json
import urllib.request
from pathlib import Path
from manage_keys import load_cfg

BASE = Path.home() / "jarvis_native"
CFG = load_cfg()
MOD_FILE = BASE / "bridge_data" / "modules_state.json"
MEM_FILE = BASE / "bridge_data" / "memory.jsonl"

print("=== MODULE & BRIDGE AUDIT ===")
try:
    with urllib.request.urlopen("http://127.0.0.1:8765/ping", timeout=3.0) as r:
        print("Bridge (8765):", r.status, r.read().decode("utf-8", errors="replace")[:140])
except Exception as e:
    print("Bridge (8765): OFFLINE ->", e)

try:
    u = f"{str(CFG.get('local_url') or 'http://127.0.0.1:11434').rstrip('/')}/api/tags"
    with urllib.request.urlopen(u, timeout=3.0) as r:
        print("Ollama (11434):", r.status, "ONLINE")
except Exception as e:
    print("Ollama (11434): OFFLINE ->", e)

print("1B Model Target:", CFG.get("local_1b_model", "llama3.2:1b"))
if MOD_FILE.exists():
    mods = json.loads(MOD_FILE.read_text(encoding="utf-8"))
    print("Active Modules:", f"{sum(1 for v in mods.values() if v)}/{len(mods)}")
else:
    print("Active Modules: 18/18 (default)")

mem_cnt = len(MEM_FILE.read_text(encoding="utf-8", errors="ignore").splitlines()) if MEM_FILE.exists() else 0
print("Memory Entries:", mem_cnt)
