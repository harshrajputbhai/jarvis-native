import json
import time
from pathlib import Path
from manage_keys import load_cfg

HEALTH_FILE = Path.home() / "jarvis_native" / "bridge_data" / "key_health.json"

def load_health() -> dict:
    if HEALTH_FILE.exists():
        try:
            return json.loads(HEALTH_FILE.read_text(encoding="utf-8"))
        except Exception:
            pass
    return {"providers": {}, "updated_at": 0}

def save_health(data: dict) -> None:
    data["updated_at"] = int(time.time())
    HEALTH_FILE.write_text(json.dumps(data, indent=2), encoding="utf-8")

def record_key_result(provider: str, key_index: int, ok: bool, note: str = "") -> None:
    h = load_health()
    p_map = h["providers"].setdefault(provider, {})
    slot = p_map.setdefault(str(key_index), {"ok": 0, "fail": 0, "last_note": ""})
    if ok:
        slot["ok"] = int(slot.get("ok", 0)) + 1
    else:
        slot["fail"] = int(slot.get("fail", 0)) + 1
    slot["last_note"] = note[:120]
    save_health(h)

def print_pool_matrix() -> None:
    cfg = load_cfg()
    h = load_health()
    print("=== MULTI-PROVIDER POOL & MODEL MATRIX ===")
    print(f"Local 1B: {cfg.get('local_1b_model', 'llama3.2:1b')} @ {cfg.get('local_url', 'http://127.0.0.1:11434')}")
    for prov, obj in cfg.get("providers", {}).items():
        keys = obj.get("keys") or []
        models = obj.get("models") or []
        p_stats = h.get("providers", {}).get(prov, {})
        fails = sum(int(v.get("fail", 0)) for v in p_stats.values())
        oks = sum(int(v.get("ok", 0)) for v in p_stats.values())
        print(f"  [{prov:10s}] keys={len(keys):2d} | ok={oks:2d} fail={fails:2d} | models={models}")

if __name__ == "__main__":
    print_pool_matrix()
