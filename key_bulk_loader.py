import json
import sys
from pathlib import Path
from manage_keys import load_cfg, CFG_PATH

cfg = load_cfg()
providers = cfg.setdefault("providers", {})

if len(sys.argv) < 3:
    print("Usage:")
    print("  python3 key_bulk_loader.py <provider> --file <keys.txt>")
    print("  python3 key_bulk_loader.py <provider> <key1> [key2...]")
    raise SystemExit(0)

prov = sys.argv[1].strip().lower()
if prov not in providers:
    print(f"Unknown provider '{prov}'. Allowed: {', '.join(providers.keys())}")
    raise SystemExit(1)

incoming: list[str] = []
if sys.argv[2] == "--file" and len(sys.argv) >= 4:
    src = Path(sys.argv[3]).expanduser()
    if not src.exists():
        print(f"File not found: {src}")
        raise SystemExit(1)
    for ln in src.read_text(encoding="utf-8", errors="ignore").splitlines():
        s = ln.strip()
        if s and not s.startswith("#"):
            incoming.append(s)
else:
    for arg in sys.argv[2:]:
        s = arg.strip()
        if s:
            incoming.append(s)

bucket = providers[prov].setdefault("keys", [])
added = 0
for k in incoming:
    if k not in bucket:
        bucket.append(k)
        added += 1

CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
print(f"Loaded {added} new key(s) into '{prov}'. Total '{prov}' keys: {len(bucket)}")
