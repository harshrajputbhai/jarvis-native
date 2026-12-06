import json
import sys
from pathlib import Path

MEM_FILE = Path.home() / "jarvis_native" / "bridge_data" / "memory.jsonl"

def read_entries() -> list[dict]:
    if not MEM_FILE.exists():
        return []
    out = []
    for ln in MEM_FILE.read_text(encoding="utf-8", errors="ignore").splitlines():
        if ln.strip():
            try:
                out.append(json.loads(ln))
            except Exception:
                out.append({"raw": ln})
    return out

entries = read_entries()
args = sys.argv[1:]

if args and args[0].lower() == "search" and len(args) >= 2:
    q = " ".join(args[1:]).lower()
    hits = [e for e in entries if q in json.dumps(e, ensure_ascii=False).lower()]
    print(f"Search '{q}' -> {len(hits)} match(es)")
    for h in hits[-10:]:
        print(" ", str(h)[:150])
elif args and args[0].lower() == "tail":
    n = int(args[1]) if len(args) >= 2 and args[1].isdigit() else 8
    print(f"=== LAST {n} MEMORY ENTRIES (TOTAL: {len(entries)}) ===")
    for e in entries[-n:]:
        print(f"  Q: {str(e.get('text',''))[:65]} | A: {str(e.get('reply',''))[:85]}")
else:
    print(f"=== MEMORY STORE SUMMARY ===")
    print(f"File: {MEM_FILE} | Total entries: {len(entries)}")
    for e in entries[-5:]:
        print(f"  Q: {str(e.get('text',''))[:65]} | A: {str(e.get('reply',''))[:85]}")
