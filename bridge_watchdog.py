import json
import subprocess
import time
import urllib.request
from pathlib import Path

BASE_DIR = Path.home() / "jarvis_native"
DATA_DIR = BASE_DIR / "bridge_data"
DATA_DIR.mkdir(parents=True, exist_ok=True)
LOG_FILE = DATA_DIR / "bridge.log"
MEM_FILE = DATA_DIR / "memory.jsonl"
MOD_FILE = DATA_DIR / "modules_state.json"
BRIDGE_URL = "http://127.0.0.1:8765"

def ping_bridge() -> tuple[bool, str]:
    try:
        with urllib.request.urlopen(f"{BRIDGE_URL}/ping", timeout=2.5) as r:
            return True, r.read().decode("utf-8", errors="replace")
    except Exception as e:
        return False, str(e)

ok, info = ping_bridge()
if not ok:
    print(f"Bridge offline ({info}). Restarting cleanly...")
    subprocess.run(["pkill", "-f", "python3 bridge.py"], check=False)
    with LOG_FILE.open("ab") as lf:
        subprocess.Popen(
            ["python3", "bridge.py"],
            cwd=str(BASE_DIR),
            stdout=lf,
            stderr=subprocess.STDOUT,
            start_new_session=True,
        )
    time.sleep(1.2)
    ok, info = ping_bridge()

print("=== BRIDGE WATCHDOG STATUS ===")
print(f"Reachable (8765): {ok} -> {info[:180]}")

if MOD_FILE.exists():
    mods = json.loads(MOD_FILE.read_text(encoding="utf-8"))
    on_cnt = sum(1 for v in mods.values() if v)
    print(f"Modules State   : {on_cnt}/{len(mods)} ON")
else:
    print("Modules State   : not initialized yet")

mem_lines = MEM_FILE.read_text(encoding="utf-8", errors="ignore").splitlines() if MEM_FILE.exists() else []
print(f"Memory Entries  : {len(mem_lines)} lines")

if LOG_FILE.exists():
    print("\n--- Recent bridge.log ---")
    for ln in LOG_FILE.read_text(encoding="utf-8", errors="ignore").splitlines()[-6:]:
        print(" ", ln)
