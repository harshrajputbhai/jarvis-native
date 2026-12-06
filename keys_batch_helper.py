import json
import sys
from manage_keys import load_cfg, CFG_PATH

cfg = load_cfg()
providers = cfg.get("providers") or {}

if len(sys.argv) < 2 or sys.argv[1] in ("status", "list"):
    print("=== KEYS STATUS BY PROVIDER ===")
    total = 0
    for name, obj in providers.items():
        cnt = len(obj.get("keys") or [])
        total += cnt
        print(f"  {name:11s}: {cnt:2d} key(s)")
    print(f"Total keys : {total}")
    raise SystemExit(0)

cmd = sys.argv[1].lower()
if cmd == "add" and len(sys.argv) >= 4:
    prov = sys.argv[2].strip().lower()
    if prov not in providers:
        print(f"Unknown provider: {prov}")
        raise SystemExit(1)
    arr = providers[prov]["keys"]
    added = 0
    for k in sys.argv[3:]:
        ks = k.strip()
        if ks and ks not in arr:
            arr.append(ks)
            added += 1
    CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
    print(f"Added {added} key(s) to {prov}. Now total: {len(arr)}")
elif cmd == "set-1b" and len(sys.argv) >= 3:
    cfg["local_1b_model"] = sys.argv[2].strip()
    CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
    print(f"Updated local_1b_model -> {cfg['local_1b_model']}")
else:
    print("Usage:")
    print("  python3 keys_batch_helper.py status")
    print("  python3 keys_batch_helper.py add <provider> <key1> [key2...]")
    print("  python3 keys_batch_helper.py set-1b <model_name>")
