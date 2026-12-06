import json
import sys
from manage_keys import load_cfg, CFG_PATH

cfg = load_cfg()
providers = cfg.setdefault("providers", {})

def mask_secret(val: str) -> str:
    s = str(val).strip()
    if len(s) <= 8:
        return "*" * len(s)
    return f"{s[:4]}...{s[-4:]}"

def print_overview():
    print("==========================================")
    print("        MULTI-PROVIDER KEY VAULT          ")
    print("==========================================")
    print(f"Local 1B Model : {cfg.get('local_1b_model', 'llama3.2:1b')}")
    print(f"Local Endpoint : {cfg.get('local_url', 'http://127.0.0.1:11434')}")
    grand_total = 0
    for prov, obj in providers.items():
        keys = obj.get("keys") or []
        enabled = obj.get("enabled", True)
        grand_total += len(keys)
        sample = ", ".join(mask_secret(k) for k in keys[:2]) if keys else "empty"
        print(f"  {prov:11s} | enabled={str(enabled):5s} | keys={len(keys):2d} | preview=[{sample}]")
    print(f"Grand Total Keys: {grand_total}")

args = sys.argv[1:]
if not args or args[0] in ("overview", "status", "list"):
    print_overview()
elif args[0] == "add" and len(args) >= 3:
    prov = args[1].strip().lower()
    if prov not in providers:
        print(f"Invalid provider '{prov}'. Allowed: {', '.join(providers.keys())}")
        raise SystemExit(1)
    bucket = providers[prov].setdefault("keys", [])
    added = 0
    for raw in args[2:]:
        k = raw.strip()
        if k and k not in bucket:
            bucket.append(k)
            added += 1
    CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
    print(f"Added {added} new key(s) to '{prov}' (total={len(bucket)}).")
elif args[0] == "remove" and len(args) >= 3:
    prov = args[1].strip().lower()
    target = args[2].strip()
    if prov in providers:
        before = len(providers[prov].get("keys") or [])
        providers[prov]["keys"] = [k for k in (providers[prov].get("keys") or []) if k != target]
        after = len(providers[prov]["keys"])
        CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
        print(f"Removed {before - after} matching key(s) from '{prov}'.")
elif args[0] == "set-1b" and len(args) >= 2:
    cfg["local_1b_model"] = args[1].strip()
    CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
    print(f"Updated local_1b_model -> {cfg['local_1b_model']}")
else:
    print("Usage:")
    print("  python3 key_vault_suite.py overview")
    print("  python3 key_vault_suite.py add <provider> <key1> [key2...]")
    print("  python3 key_vault_suite.py remove <provider> <exact_key>")
    print("  python3 key_vault_suite.py set-1b <model_name>")
