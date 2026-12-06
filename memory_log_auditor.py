import json
import sys
from pathlib import Path

MEM = Path.home() / "jarvis_native" / "bridge_data" / "memory.jsonl"
ARC = Path.home() / "jarvis_native" / "bridge_data" / "memory_archive_latest.jsonl"

def load_mem() -> list[dict]:
    if not MEM.exists():
        return []
    rows = []
    for ln in MEM.read_text(encoding="utf-8", errors="ignore").splitlines():
        if ln.strip():
            try:
                rows.append(json.loads(ln))
            except Exception:
                rows.append({"text": "", "reply": ln})
    return rows

rows = load_mem()
args = sys.argv[1:]

if not args or args[0] == "audit":
    print("=== MEMORY LOG AUDITOR ===")
    print(f"Path        : {MEM}")
    print(f"Total Rows  : {len(rows)}")
    for r in rows[-5:]:
        print(f"  Q: {str(r.get('text',''))[:60]} -> A: {str(r.get('reply',''))[:80]}")
elif args[0] == "search" and len(args) >= 2:
    q = " ".join(args[1:]).lower()
    hits = [r for r in rows if q in json.dumps(r, ensure_ascii=False).lower()]
    print(f"Search '{q}': {len(hits)} hit(s)")
    for h in hits[-8:]:
        print(" ", str(h)[:140])
elif args[0] == "archive":
    ARC.write_text("\n".join(json.dumps(r, ensure_ascii=False) for r in rows) + ("\n" if rows else ""), encoding="utf-8")
    print(f"Archived {len(rows)} row(s) -> {ARC}")
else:
    print("Usage: python3 memory_log_auditor.py [audit|search <term>|archive]")
