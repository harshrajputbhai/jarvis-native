import json
import sys
from manage_keys import load_cfg, CFG_PATH

cfg = load_cfg()
providers = cfg.setdefault("providers", {})

def mask_key(k: str) -> str:
    s = str(k).strip()
    return "*" * len(s) if len(s) <= 8 else f"{s[:4]}...{s[-4:]}"

def show_summary():
    print("=== KEY POOL READINESS ===")
    print(f"1B Model  : {cfg.get('local_1b_model', 'llama3.2:1b')}")
    print(f"Local URL : {cfg.get('local_url', 'http://127.0.0.1:11434')}")
    total = 0
    for prov, obj in providers.items():
        ks = obj.get("keys") or []
        total += len(ks)
        prev = ", ".join(mask_key(x) for x in ks[:2]) if ks else "empty"
        print(f"  {prov:11s}: {len(ks):2d} key(s) | [{prev}]")
    print(f"Total keys: {total}")

args = sys.argv[1:]
if not args or args[0] == "summary":
    show_summary()
elif args[0] == "add" and len(args) >= 3:
    prov = args[1].strip().lower()
    if prov not in providers:
        print(f"Unknown provider '{prov}'. Allowed: {', '.join(providers.keys())}")
        raise SystemExit(1)
    arr = providers[prov].setdefault("keys", [])
    added = 0
    for raw in args[2:]:
        k = raw.strip()
        if k and k not in arr:
            arr.append(k)
            added += 1
    CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
    print(f"Added {added} key(s) to '{prov}' (now {len(arr)}).")
else:
    print("Usage:")
    print("  python3 key_pool_readiness.py summary")
    print("  python3 key_pool_readiness.py add <provider> <key1> [key2...]")
