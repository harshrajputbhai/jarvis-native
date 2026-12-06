import json
import time
import urllib.request

BASE = "http://127.0.0.1:8765"

def measure(path: str, payload: dict | None = None, timeout: float = 25.0):
    t0 = time.time()
    method = "POST" if payload is not None else "GET"
    body = json.dumps(payload).encode("utf-8") if payload is not None else None
    hdrs = {"Content-Type": "application/json; charset=utf-8"} if payload is not None else {}
    req = urllib.request.Request(f"{BASE}{path}", data=body, headers=hdrs, method=method)
    with urllib.request.urlopen(req, timeout=timeout) as r:
        data = json.loads(r.read().decode("utf-8", errors="replace"))
    ms = int((time.time() - t0) * 1000)
    return r.status, ms, data

print("=== BRIDGE LATENCY BENCHMARK (8765) ===")
for label, path, body, to in [
    ("Ping       ", "/ping", None, 4.0),
    ("Module Sync", "/module", {"module": "M06", "enabled": True}, 4.0),
    ("Pool Query ", "/", {"text": "pool:Reply in 3 words: pool latency ok"}, 20.0),
    ("1B Query   ", "/", {"text": "1b:Reply in 3 words: local latency ok"}, 45.0),
]:
    try:
        st, ms, out = measure(path, body, to)
        print(f"  [{label}] HTTP {st} | {ms:5d} ms | {str(out.get('reply'))[:110]}")
    except Exception as e:
        print(f"  [{label}] ERR      | timeout/err | {e}")
