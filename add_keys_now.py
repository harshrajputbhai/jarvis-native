import json
import sys
from manage_keys import load_cfg, CFG_PATH, summary

cfg = load_cfg()
print("Available providers:", ", ".join(cfg["providers"].keys()))
if len(sys.argv) < 2:
    print("Usage: python3 add_keys_now.py <provider>")
    print("Phir keys paste karein (ek line mein ek key). Khali line ya Ctrl+D se save hoga.")
    raise SystemExit(0)

prov = sys.argv[1].strip().lower()
if prov not in cfg["providers"]:
    print(f"Invalid provider: {prov}")
    raise SystemExit(1)

print(f"Paste keys for '{prov}' (one per line), then press Enter on blank line or Ctrl+D:")
added = 0
arr = cfg["providers"][prov]["keys"]
for line in sys.stdin:
    k = line.strip()
    if not k:
        break
    if k not in arr:
        arr.append(k)
        added += 1

CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
print(f"Saved {added} new key(s) to '{prov}'.")
summary()
