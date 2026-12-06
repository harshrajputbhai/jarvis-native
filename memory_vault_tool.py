import json
import sys
from pathlib import Path

MEM_FILE = Path.home() / "jarvis_native" / "bridge_data" / "memory.jsonl"
SNAP_FILE = Path.home() / "jarvis_native" / "bridge_data" / "memory_snapshot.jsonl"

def load_rows() -> list[dict]:
    if not MEM_FILE.exists():
        return []
    rows = []
    for ln in MEM_FILE.read_text(encoding="utf-8", errors="ignore").splitlines():
        if ln.strip():
            try:
                rows.append(json.loads(ln))
            except Exception:
                rows.append({"text": "", "reply": ln})
    return rows

rows = load_rows()
args = sys.argv[1:]

if not args or args[0] == "stats":
    c_1b = sum(1 for r in rows if str(r.get("text", "")).strip().lower().startswith(("1b:", "local:")))
    c_pool = sum(1 for r in rows if str(r.get("text", "")).strip().lower().startswith(("pool:", "api:")))
    print("=== MEMORY VAULT STATS ===")
    print(f"File Path   : {MEM_FILE}")
    print(f"Total Rows  : {len(rows)} | 1B queries: {c_1b} | Pool queries: {c_pool}")
    for r in rows[-4:]:
        print(f"  - Q: {str(r.get('text',''))[:60]} -> A: {str(r.get('reply',''))[:80]}")
elif args[0] == "search" and len(args) >= 2:
    q = " ".join(args[1:]).lower()
    hits = [r for r in rows if q in json.dumps(r, ensure_ascii=False).lower()]
    print(f"Search '{q}' -> {len(hits)} hit(s)")
    for h in hits[-8:]:
        print(" ", str(h)[:140])
elif args[0] == "snapshot":
    SNAP_FILE.write_text("\n".join(json.dumps(r, ensure_ascii=False) for r in rows) + ("\n" if rows else ""), encoding="utf-8")
    print(f"Snapshot saved -> {SNAP_FILE} ({len(rows)} row(s))")
else:
    print("Usage: python3 memory_vault_tool.py [stats|search <term>|snapshot]")
