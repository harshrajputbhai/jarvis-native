import json
import sys
from manage_keys import load_cfg, CFG_PATH

cfg = load_cfg()
provs = cfg.get("providers") or {}

if len(sys.argv) < 2 or sys.argv[1] in ("info", "status"):
    print("=== QUICK KEY WIZARD STATUS ===")
    print(f"Local 1B : {cfg.get('local_1b_model', 'llama3.2:1b')} @ {cfg.get('local_url', 'http://127.0.0.1:11434')}")
    total = 0
    for p, obj in provs.items():
        c = len(obj.get("keys") or [])
        total += c
        print(f"  - {p:11s}: {c:2d} key(s)")
    print(f"Total Keys: {total}")
    raise SystemExit(0)

mode = sys.argv[1].lower()
if mode == "put" and len(sys.argv) >= 4:
    p = sys.argv[2].strip().lower()
    if p not in provs:
        print(f"Unknown provider '{p}'. Choose from: {', '.join(provs.keys())}")
        raise SystemExit(1)
    arr = provs[p]["keys"]
    added = 0
    for k in sys.argv[3:]:
        ks = k.strip()
        if ks and ks not in arr:
            arr.append(ks)
            added += 1
    CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
    print(f"Added {added} key(s) to '{p}'. Total '{p}' keys: {len(arr)}")
else:
    print("Usage:")
    print("  python3 quick_key_wizard.py info")
    print("  python3 quick_key_wizard.py put <provider> <key1> [key2...]")
