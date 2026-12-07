import subprocess
import time
import urllib.request
from pathlib import Path

BASE = Path(__file__).resolve().parent
LOG_DIR = BASE / "bridge_data"
LOG_DIR.mkdir(parents=True, exist_ok=True)
LOG_FILE = LOG_DIR / "bridge.log"


def is_alive() -> bool:
    try:
        with urllib.request.urlopen("http://127.0.0.1:8765/ping", timeout=2.5) as r:
            return r.status == 200
    except Exception:
        return False


def ensure_started():
    if is_alive():
        return
    subprocess.Popen(
        ["python3", str(BASE / "bridge.py")],
        stdout=open(LOG_FILE, "a", encoding="utf-8"),
        stderr=subprocess.STDOUT,
        start_new_session=True,
    )
    time.sleep(1.2)


if __name__ == "__main__":
    ensure_started()
    print("Watchdog check complete | Alive:", is_alive())
