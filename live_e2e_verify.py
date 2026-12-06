import json
import urllib.request
from pathlib import Path
from manage_keys import load_cfg

BRIDGE = "http://127.0.0.1:8765"
CFG = load_cfg()

def call_json(path: str, payload: dict | None = None, timeout: float = 30.0):
    method = "POST" if payload is not None else "GET"
    body = json.dumps(payload).encode("utf-8") if payload is not None else None
    hdrs = {"Content-Type": "application/json; charset=utf-8"} if payload is not None else {}
    req = urllib.request.Request(f"{BRIDGE}{path}", data=body, headers=hdrs, method=method)
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        return resp.status, json.loads(resp.read().decode("utf-8", errors="replace"))

print("==========================================")
print("       LIVE END-TO-END BRIDGE VERIFY      ")
print("==========================================")

try:
    st, d = call_json("/ping", None, 4.0)
    print(f"[1/4] Ping ({st})       : {d.get('reply')}")
except Exception as e:
    print(f"[1/4] Ping FAILED     : {e}")

try:
    st, d = call_json("/module", {"module": "M02", "enabled": True}, 4.0)
    print(f"[2/4] Module Sync ({st}): {d.get('reply')}")
except Exception as e:
    print(f"[2/4] Module Sync FAIL: {e}")

try:
    st, d = call_json("/", {"text": "pool:Say ready in 3 words"}, 25.0)
    print(f"[3/4] Pool Test ({st})  : {str(d.get('reply'))[:140]}")
except Exception as e:
    print(f"[3/4] Pool Test FAIL  : {e}")

try:
    st, d = call_json("/", {"text": "1b:Say ready in 3 words"}, 60.0)
    print(f"[4/4] Local 1B ({st}) : {str(d.get('reply'))[:140]}")
except Exception as e:
    print(f"[4/4] Local 1B FAIL   : {e}")

mem = Path.home() / "jarvis_native" / "bridge_data" / "memory.jsonl"
lines = mem.read_text(encoding="utf-8", errors="ignore").splitlines() if mem.exists() else []
print(f"\nMemory log count: {len(lines)} lines")
