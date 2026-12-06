import json
import urllib.request

BASE = "http://127.0.0.1:8765"

def req_json(path: str, payload: dict | None = None, timeout: float = 25.0):
    method = "POST" if payload is not None else "GET"
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    headers = {"Content-Type": "application/json; charset=utf-8"} if payload is not None else {}
    r = urllib.request.Request(f"{BASE}{path}", data=data, headers=headers, method=method)
    with urllib.request.urlopen(r, timeout=timeout) as resp:
        return resp.status, json.loads(resp.read().decode("utf-8", errors="replace"))

print("=== 1. BRIDGE PING ===")
try:
    st, obj = req_json("/ping", None, 5.0)
    print(f"PASS ({st}): {obj.get('reply')}")
except Exception as e:
    print(f"FAIL: {e}")

print("\n=== 2. MODULE SYNC (/module) ===")
try:
    st, obj = req_json("/module", {"module": "M03", "enabled": True}, 5.0)
    print(f"PASS ({st}): {obj.get('reply')}")
except Exception as e:
    print(f"FAIL: {e}")

print("\n=== 3. MULTI-PROVIDER POOL TEST ===")
try:
    st, obj = req_json("/", {"text": "pool:Reply in 3 words: pool check ok"}, 25.0)
    print(f"RESULT ({st}): {obj.get('reply')}")
except Exception as e:
    print(f"FAIL: {e}")

print("\n=== 4. LOCAL 1B (llama3.2:1b) TEST ===")
try:
    st, obj = req_json("/", {"text": "1b:Reply in 3 words: local 1b ok"}, 60.0)
    print(f"RESULT ({st}): {obj.get('reply')}")
except Exception as e:
    print(f"FAIL: {e}")
