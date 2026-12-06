import json
import sys
from pathlib import Path

MEM = Path.home() / "jarvis_native" / "bridge_data" / "memory.jsonl"
SNAP = Path.home() / "jarvis_native" / "bridge_data" / "memory_snap_42.jsonl"

rows = []
if MEM.exists():
    for ln in MEM.read_text(encoding="utf-8", errors="ignore").splitlines():
        if ln.strip():
            try:
                rows.append(json.loads(ln))
            except Exception:
                rows.append({"text": "", "reply": ln})

args = sys.argv[1:]
if args and args[0] == "snap":
    SNAP.write_text("\n".join(json.dumps(r, ensure_ascii=False) for r in rows) + ("\n" if rows else ""), encoding="utf-8")
    print(f"Saved snapshot of {len(rows)} entry(s) -> {SNAP}")
else:
    print("=== MEMORY SNAPSHOT HELPER ===")
    print(f"File        : {MEM}")
    print(f"Total rows  : {len(rows)}")
    for r in rows[-4:]:
        print(f"  Q: {str(r.get('text',''))[:60]} -> A: {str(r.get('reply',''))[:80]}")
