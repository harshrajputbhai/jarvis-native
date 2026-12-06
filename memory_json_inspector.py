import json
import sys
from pathlib import Path

MEM = Path.home() / "jarvis_native" / "bridge_data" / "memory.jsonl"
BAK = Path.home() / "jarvis_native" / "bridge_data" / "memory_clean_backup.jsonl"

if not MEM.exists():
    print("Memory file abhi nahi bani hai.")
    raise SystemExit(0)

valid = []
corrupt = 0
for ln in MEM.read_text(encoding="utf-8", errors="ignore").splitlines():
    if not ln.strip():
        continue
    try:
        valid.append(json.loads(ln))
    except Exception:
        corrupt += 1

args = sys.argv[1:]
if args and args[0] == "backup":
    BAK.write_text("\n".join(json.dumps(r, ensure_ascii=False) for r in valid) + ("\n" if valid else ""), encoding="utf-8")
    print(f"Saved {len(valid)} clean JSON entry(s) -> {BAK}")
else:
    print("=== MEMORY JSON INSPECTOR ===")
    print(f"File         : {MEM}")
    print(f"Valid entries: {len(valid)} | Corrupt lines: {corrupt}")
    for r in valid[-5:]:
        print(f"  Q: {str(r.get('text',''))[:60]} -> A: {str(r.get('reply',''))[:80]}")
