import json
import urllib.request

BASE = "http://127.0.0.1:8765"

def req(path: str, payload: dict | None = None, timeout: float = 25.0):
    method = "POST" if payload is not None else "GET"
    body = json.dumps(payload).encode("utf-8") if payload is not None else None
    hdrs = {"Content-Type": "application/json; charset=utf-8"} if payload is not None else {}
    r = urllib.request.Request(f"{BASE}{path}", data=body, headers=hdrs, method=method)
    with urllib.request.urlopen(r, timeout=timeout) as resp:
        return resp.status, json.loads(resp.read().decode("utf-8", errors="replace"))

print("=== BRIDGE LIVE PROBE (8765) ===")
try:
    s, d = req("/ping")
    print(f"PING   [{s}]: {d.get('reply')}")
except Exception as e:
    print(f"PING   [ERR]: {e}")

try:
    s, d = req("/module", {"module": "M01", "enabled": True})
    print(f"MODULE [{s}]: {d.get('reply')}")
except Exception as e:
    print(f"MODULE [ERR]: {e}")

try:
    s, d = req("/", {"text": "pool:Reply in 2 words: live ok"}, 20.0)
    print(f"POOL   [{s}]: {str(d.get('reply'))[:120]}")
except Exception as e:
    print(f"POOL   [ERR]: {e}")

try:
    s, d = req("/", {"text": "1b:Reply in 2 words: local ok"}, 50.0)
    print(f"1B     [{s}]: {str(d.get('reply'))[:120]}")
except Exception as e:
    print(f"1B     [ERR]: {e}")
