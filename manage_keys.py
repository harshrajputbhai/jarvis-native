import json
import sys
from pathlib import Path

CFG_PATH = Path.home() / "jarvis_native" / ".api_keys.json"

DEFAULT_CFG = {
    "local_url": "http://127.0.0.1:11434",
    "local_1b_model": "llama3.2:1b",
    "providers": {
        "gemini": {"base_url": "https://generativelanguage.googleapis.com/v1beta", "models": ["gemini-1.5-flash", "gemini-1.5-pro"], "keys": []},
        "groq": {"base_url": "https://api.groq.com/openai/v1", "models": ["llama-3.3-70b-versatile", "llama-3.1-8b-instant"], "keys": []},
        "openrouter": {"base_url": "https://openrouter.ai/api/v1", "models": ["meta-llama/llama-3.3-70b-instruct:free", "qwen/qwen-2.5-coder-32b-instruct:free"], "keys": []},
        "deepseek": {"base_url": "https://api.deepseek.com", "models": ["deepseek-chat", "deepseek-reasoner"], "keys": []},
        "nvidia": {"base_url": "https://integrate.api.nvidia.com/v1", "models": ["meta/llama-3.1-70b-instruct", "mistralai/mixtral-8x7b-instruct-v0.1"], "keys": []},
        "sambanova": {"base_url": "https://api.sambanova.ai/v1", "models": ["Meta-Llama-3.3-70B-Instruct", "Meta-Llama-3.1-8B-Instruct"], "keys": []},
        "cerebras": {"base_url": "https://api.cerebras.ai/v1", "models": ["llama3.1-8b", "llama-3.3-70b"], "keys": []},
        "mistral": {"base_url": "https://api.mistral.ai/v1", "models": ["mistral-small-latest", "codestral-latest"], "keys": []},
    },
}

def load_cfg():
    if not CFG_PATH.exists():
        CFG_PATH.write_text(json.dumps(DEFAULT_CFG, indent=2), encoding="utf-8")
    data = json.loads(CFG_PATH.read_text(encoding="utf-8"))
    if "providers" not in data:
        old_keys = data.get("keys") or []
        old_base = data.get("base_url") or ""
        merged = json.loads(json.dumps(DEFAULT_CFG))
        if old_keys and old_base:
            merged["providers"]["groq"]["base_url"] = old_base
            merged["providers"]["groq"]["keys"] = old_keys
        data = merged
    data.setdefault("local_url", "http://127.0.0.1:11434")
    data.setdefault("local_1b_model", "llama3.2:1b")
    return data

def summary():
    cfg = load_cfg()
    total = 0
    print(f"Local 1B: {cfg['local_1b_model']} @ {cfg['local_url']}")
    for name, p in cfg["providers"].items():
        cnt = len(p.get("keys") or [])
        total += cnt
        print(f"  - {name:10s}: {cnt:2d} keys | models={p.get('models')}")
    print(f"Total keys configured: {total}")

if __name__ == "__main__":
    if len(sys.argv) >= 4 and sys.argv[1] == "add":
        prov = sys.argv[2].strip().lower()
        new_keys = [k.strip() for k in sys.argv[3:] if k.strip()]
        cfg = load_cfg()
        if prov not in cfg["providers"]:
            print(f"Unknown provider '{prov}'. Available: {', '.join(cfg['providers'])}")
            sys.exit(1)
        existing = cfg["providers"][prov]["keys"]
        for k in new_keys:
            if k not in existing:
                existing.append(k)
        CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
        print(f"Added {len(new_keys)} key(s) to {prov}. Total {prov} keys: {len(existing)}")
    else:
        summary()
