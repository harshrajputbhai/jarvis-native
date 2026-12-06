import json
import sys
from manage_keys import load_cfg, CFG_PATH

cfg = load_cfg()
provs = cfg.get("providers") or {}

if len(sys.argv) < 2 or sys.argv[1] in ("status", "list"):
    print("=== PROVIDER KEY POOL COUNTS ===")
    total = 0
    for p, obj in provs.items():
        cnt = len(obj.get("keys") or [])
        total += cnt
        print(f"  {p:11s}: {cnt:2d} key(s)")
    print(f"Total keys : {total}")
    raise SystemExit(0)

if sys.argv[1].lower() == "add" and len(sys.argv) >= 4:
    p = sys.argv[2].strip().lower()
    if p not in provs:
        print(f"Invalid provider '{p}'. Choose from: {', '.join(provs.keys())}")
        raise SystemExit(1)
    arr = provs[p]["keys"]
    added = 0
    for k in sys.argv[3:]:
        ks = k.strip()
        if ks and ks not in arr:
            arr.append(ks)
            added += 1
    CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
    print(f"Added {added} new key(s) to '{p}'. Total '{p}' keys: {len(arr)}")
else:
    print("Usage:")
    print("  python3 provider_key_importer.py status")
    print("  python3 provider_key_importer.py add <provider> <key1> [key2...]")
