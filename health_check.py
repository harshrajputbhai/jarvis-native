import json
import urllib.request
from pathlib import Path
from manage_keys import load_cfg

def check_url(url: str, timeout: float = 2.5) -> str:
    try:
        with urllib.request.urlopen(url, timeout=timeout) as resp:
            return f"UP ({resp.status}) -> {resp.read().decode('utf-8', errors='ignore')[:140]}"
    except Exception as e:
        return f"DOWN -> {e}"

cfg = load_cfg()
prov_counts = {k: len(v.get("keys") or []) for k, v in cfg["providers"].items()}
total_keys = sum(prov_counts.values())

print("=== JARVIS NATIVE HEALTH CHECK ===")
print("Bridge (8765) :", check_url("http://127.0.0.1:8765/ping"))
print("Ollama (11434):", check_url(f"{str(cfg.get('local_url') or 'http://127.0.0.1:11434').rstrip('/')}/api/tags"))
print(f"1B Model      : {cfg.get('local_1b_model', 'llama3.2:1b')}")
print(f"Total Keys    : {total_keys} | {prov_counts}")
print("Memory file   :", Path("bridge_data/memory.jsonl").exists())
print("Modules file  :", Path("bridge_data/modules_state.json").exists())
