import json
import subprocess
import time
import urllib.request
from pathlib import Path

BASE = Path.home() / "jarvis_native"
DATA = BASE / "bridge_data"
DATA.mkdir(parents=True, exist_ok=True)
LOG_FILE = DATA / "bridge.log"
URL = "http://127.0.0.1:8765"

def http_req(path: str, payload: dict | None = None, timeout: float = 25.0):
    method = "POST" if payload is not None else "GET"
    body = json.dumps(payload).encode("utf-8") if payload is not None else None
    hdrs = {"Content-Type": "application/json; charset=utf-8"} if payload is not None else {}
    req = urllib.request.Request(f"{URL}{path}", data=body, headers=hdrs, method=method)
    with urllib.request.urlopen(req, timeout=timeout) as r:
        return r.status, json.loads(r.read().decode("utf-8", errors="replace"))

print("=== BRIDGE SUPERVISOR (127.0.0.1:8765) ===")
try:
    st, d = http_req("/ping", None, 3.0)
    print(f"Ping OK ({st}): {str(d.get('reply'))[:120]}")
except Exception as e:
    print(f"Ping failed ({e}). Restarting bridge.py...")
    subprocess.run(["pkill", "-f", "python3 bridge.py"], check=False)
    with LOG_FILE.open("ab") as lf:
        subprocess.Popen(["python3", "bridge.py"], cwd=str(BASE), stdout=lf, stderr=subprocess.STDOUT, start_new_session=True)
    time.sleep(1.2)
    st, d = http_req("/ping", None, 4.0)
    print(f"Post-restart Ping ({st}): {str(d.get('reply'))[:120]}")

for label, path, body, to in [
    ("Module Sync", "/module", {"module": "M04", "enabled": True}, 5.0),
    ("Pool Mode  ", "/", {"text": "pool:Reply in 3 words: pool check ok"}, 20.0),
    ("Local 1B   ", "/", {"text": "1b:Reply in 3 words: local 1b ok"}, 50.0),
]:
    try:
        s, res = http_req(path, body, to)
        print(f"  [{label}] ({s}) -> {str(res.get('reply'))[:120]}")
    except Exception as e:
        print(f"  [{label}] ERR  -> {e}")

if LOG_FILE.exists():
    print("\n--- Last 5 bridge.log lines ---")
    for ln in LOG_FILE.read_text(encoding="utf-8", errors="ignore").splitlines()[-5:]:
        print(" ", ln)
