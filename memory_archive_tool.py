import json
import sys
from pathlib import Path

MEM = Path.home() / "jarvis_native" / "bridge_data" / "memory.jsonl"
ARC = Path.home() / "jarvis_native" / "bridge_data" / "memory_backup.jsonl"

def load_items() -> list[dict]:
    if not MEM.exists():
        return []
    out = []
    for ln in MEM.read_text(encoding="utf-8", errors="ignore").splitlines():
        if ln.strip():
            try:
                out.append(json.loads(ln))
            except Exception:
                out.append({"text": "", "reply": ln})
    return out

items = load_items()
args = sys.argv[1:]

if not args or args[0] == "summary":
    print("=== MEMORY ARCHIVE SUMMARY ===")
    print(f"Source File : {MEM}")
    print(f"Total Lines : {len(items)}")
    for row in items[-5:]:
        print(f"  Q: {str(row.get('text',''))[:60]} -> A: {str(row.get('reply',''))[:80]}")
elif args[0] == "find" and len(args) >= 2:
    needle = " ".join(args[1:]).lower()
    matches = [r for r in items if needle in json.dumps(r, ensure_ascii=False).lower()]
    print(f"Matches for '{needle}': {len(matches)}")
    for m in matches[-10:]:
        print(" ", str(m)[:140])
elif args[0] == "backup":
    ARC.write_text("\n".join(json.dumps(r, ensure_ascii=False) for r in items) + ("\n" if items else ""), encoding="utf-8")
    print(f"Backed up {len(items)} record(s) to {ARC}")
else:
    print("Usage: python3 memory_archive_tool.py [summary|find <keyword>|backup]")
