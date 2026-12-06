import json
import sys
from manage_keys import load_cfg, CFG_PATH

cfg = load_cfg()
providers = cfg.setdefault("providers", {})

def mask(k: str) -> str:
    s = str(k).strip()
    return "*" * len(s) if len(s) <= 8 else f"{s[:4]}...{s[-4:]}"

def sanitize_all() -> int:
    total = 0
    for prov, obj in providers.items():
        seen = set()
        clean = []
        for raw in (obj.get("keys") or []):
            s = str(raw).strip()
            if s and s not in seen:
                seen.add(s)
                clean.append(s)
        obj["keys"] = clean
        total += len(clean)
    CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
    return total

args = sys.argv[1:]
if len(args) >= 3 and args[0].lower() == "add":
    prov = args[1].strip().lower()
    if prov not in providers:
        print(f"Unknown provider '{prov}'. Allowed: {', '.join(providers.keys())}")
        raise SystemExit(1)
    arr = providers[prov].setdefault("keys", [])
    for k in args[2:]:
        ks = k.strip()
        if ks:
            arr.append(ks)
    total = sanitize_all()
    print(f"Updated '{prov}' (now {len(providers[prov]['keys'])} unique key(s)). Total pool: {total}")
else:
    total = sanitize_all()
    print("=== PROVIDER KEY SANITIZER REPORT ===")
    print(f"1B Model  : {cfg.get('local_1b_model', 'llama3.2:1b')} @ {cfg.get('local_url', 'http://127.0.0.1:11434')}")
    for prov, obj in providers.items():
        ks = obj.get("keys") or []
        prev = ", ".join(mask(x) for x in ks[:2]) if ks else "empty"
        print(f"  {prov:11s}: {len(ks):2d} key(s) | [{prev}]")
    print(f"Total unique keys: {total}")
