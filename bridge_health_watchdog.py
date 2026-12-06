import json
import subprocess
import time
import urllib.request
from pathlib import Path

BASE = Path.home() / "jarvis_native"
DATA = BASE / "bridge_data"
DATA.mkdir(parents=True, exist_ok=True)
LOG = DATA / "bridge.log"
URL = "http://127.0.0.1:8765"

def check_ping() -> tuple[bool, str]:
    try:
        with urllib.request.urlopen(f"{URL}/ping", timeout=2.5) as r:
            return True, r.read().decode("utf-8", errors="replace")[:160]
    except Exception as e:
        return False, str(e)

ok, info = check_ping()
if not ok:
    print(f"Bridge offline ({info}). Restarting...")
    subprocess.run(["pkill", "-f", "python3 bridge.py"], check=False)
    with LOG.open("ab") as lf:
        subprocess.Popen(["python3", "bridge.py"], cwd=str(BASE), stdout=lf, stderr=subprocess.STDOUT, start_new_session=True)
    time.sleep(1.2)
    ok, info = check_ping()

print("=== BRIDGE HEALTH WATCHDOG ===")
print(f"8765 Status: {'UP' if ok else 'DOWN'} -> {info}")

for name, payload, to in [
    ("Module M07", {"module": "M07", "enabled": True}, 4.0),
    ("Pool Mode ", {"text": "pool:Reply in 3 words: pool alive"}, 18.0),
    ("1B Mode   ", {"text": "1b:Reply in 3 words: 1b alive"}, 45.0),
]:
    try:
        ep = "/module" if "module" in payload else "/"
        req = urllib.request.Request(
            f"{URL}{ep}",
            data=json.dumps(payload).encode("utf-8"),
            headers={"Content-Type": "application/json; charset=utf-8"},
            method="POST",
        )
        with urllib.request.urlopen(req, timeout=to) as r:
            res = json.loads(r.read().decode("utf-8", errors="replace"))
        print(f"  [{name}] -> {str(res.get('reply'))[:120]}")
    except Exception as e:
        print(f"  [{name}] ERR -> {e}")
