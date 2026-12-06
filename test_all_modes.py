import json
import urllib.request

BRIDGE = "http://127.0.0.1:8765"

def post_msg(text: str) -> str:
    payload = json.dumps({"text": text}).encode("utf-8")
    req = urllib.request.Request(
        BRIDGE,
        data=payload,
        headers={"Content-Type": "application/json; charset=utf-8"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=65) as resp:
        data = json.loads(resp.read().decode("utf-8"))
    return str(data.get("reply", data))

print("=== 1. PING ===")
with urllib.request.urlopen(f"{BRIDGE}/ping", timeout=5) as r:
    print(r.read().decode("utf-8"))

print("\n=== 2. LOCAL 1B TEST ===")
print(post_msg("1b:Reply in 4 words: local 1b bridge active"))

print("\n=== 3. POOL TEST ===")
print(post_msg("pool:Reply in 4 words: api pool working"))
