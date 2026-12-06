import json
import sys
from manage_keys import load_cfg, CFG_PATH

cfg = load_cfg()
providers = cfg.setdefault("providers", {})

def mask_key(k: str) -> str:
    s = str(k).strip()
    if len(s) <= 8:
        return "*" * len(s)
    return f"{s[:4]}...{s[-4:]}"

def show_status():
    print("=== KEY POOL PRO STATUS ===")
    print(f"1B Model  : {cfg.get('local_1b_model', 'llama3.2:1b')}")
    print(f"Local URL : {cfg.get('local_url', 'http://127.0.0.1:11434')}")
    total = 0
    for name, obj in providers.items():
        keys = obj.get("keys") or []
        enabled = obj.get("enabled", True)
        total += len(keys)
        previews = ", ".join(mask_key(x) for x in keys[:2])
        print(f"  - {name:11s} | enabled={str(enabled):5s} | count={len(keys):2d} | sample=[{previews}]")
    print(f"Total keys stored: {total}")

args = sys.argv[1:]
if not args or args[0] in ("status", "list"):
    show_status()
elif args[0] == "add" and len(args) >= 3:
    prov = args[1].strip().lower()
    if prov not in providers:
        print(f"Unknown provider '{prov}'. Options: {', '.join(providers.keys())}")
        raise SystemExit(1)
    arr = providers[prov].setdefault("keys", [])
    added = 0
    for raw in args[2:]:
        k = raw.strip()
        if k and k not in arr:
            arr.append(k)
            added += 1
    CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
    print(f"Added {added} key(s) to '{prov}' (total={len(arr)}).")
elif args[0] == "toggle-prov" and len(args) >= 3:
    prov = args[1].strip().lower()
    if prov not in providers:
        print(f"Unknown provider '{prov}'.")
        raise SystemExit(1)
    val = args[2].strip().lower() in ("1", "true", "on", "yes", "enable")
    providers[prov]["enabled"] = val
    CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
    print(f"Provider '{prov}' enabled -> {val}")
elif args[0] == "set-1b" and len(args) >= 2:
    cfg["local_1b_model"] = args[1].strip()
    CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
    print(f"Local 1B model -> {cfg['local_1b_model']}")
else:
    print("Usage:")
    print("  python3 key_pool_manager_pro.py status")
    print("  python3 key_pool_manager_pro.py add <provider> <key1> [key2...]")
    print("  python3 key_pool_manager_pro.py toggle-prov <provider> <on|off>")
    print("  python3 key_pool_manager_pro.py set-1b <model_name>")
