import json
import time
import urllib.request

BASE = "http://127.0.0.1:8765"

def call_ep(path: str, payload: dict | None = None, timeout: float = 25.0):
    t0 = time.time()
    method = "POST" if payload is not None else "GET"
    body = json.dumps(payload).encode("utf-8") if payload is not None else None
    hdrs = {"Content-Type": "application/json; charset=utf-8"} if payload is not None else {}
    req = urllib.request.Request(f"{BASE}{path}", data=body, headers=hdrs, method=method)
    with urllib.request.urlopen(req, timeout=timeout) as r:
        data = json.loads(r.read().decode("utf-8", errors="replace"))
    return r.status, round(time.time() - t0, 2), data

print("=== BRIDGE E2E SUITE (127.0.0.1:8765) ===")
for name, path, body, to in [
    ("Ping", "/ping", None, 4.0),
    ("Module Sync", "/module", {"module": "M01", "enabled": True}, 4.0),
    ("Pool Mode", "/", {"text": "pool:Reply in 3 words: pool check pass"}, 20.0),
    ("Local 1B", "/", {"text": "1b:Reply in 3 words: local 1b pass"}, 45.0),
]:
    try:
        st, dt, out = call_ep(path, body, to)
        print(f"  [{name:11s}] status={st} time={dt}s -> {str(out.get('reply'))[:120]}")
    except Exception as e:
        print(f"  [{name:11s}] ERR -> {e}")
