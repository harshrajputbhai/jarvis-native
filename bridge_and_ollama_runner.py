import json
import subprocess
import time
import urllib.request
from pathlib import Path
from manage_keys import load_cfg

HOME = Path.home()
PROJ = HOME / "jarvis_native"
DATA = PROJ / "bridge_data"
DATA.mkdir(parents=True, exist_ok=True)
BRIDGE_LOG = DATA / "bridge.log"
OLLAMA_LOG = DATA / "ollama.log"
BRIDGE_URL = "http://127.0.0.1:8765"
CFG = load_cfg()
OLLAMA_BASE = str(CFG.get("local_url") or "http://127.0.0.1:11434").rstrip("/")
MODEL_1B = str(CFG.get("local_1b_model") or "llama3.2:1b")

def url_ok(url: str, timeout: float = 2.5) -> tuple[bool, str]:
    try:
        with urllib.request.urlopen(url, timeout=timeout) as r:
            return True, r.read().decode("utf-8", errors="replace")[:160]
    except Exception as e:
        return False, str(e)

print("=== 1. BRIDGE (127.0.0.1:8765) CHECK & ENSURE ===")
b_ok, b_msg = url_ok(f"{BRIDGE_URL}/ping", 2.5)
if not b_ok:
    print(f"Bridge down ({b_msg}). Starting bridge.py...")
    with BRIDGE_LOG.open("ab") as lf:
        subprocess.Popen(["python3", "bridge.py"], cwd=str(PROJ), stdout=lf, stderr=subprocess.STDOUT, start_new_session=True)
    time.sleep(1.2)
    b_ok, b_msg = url_ok(f"{BRIDGE_URL}/ping", 3.5)
print(f"Bridge Status: {'UP' if b_ok else 'DOWN'} -> {b_msg}")

print("\n=== 2. OLLAMA (127.0.0.1:11434) CHECK ===")
o_ok, o_msg = url_ok(f"{OLLAMA_BASE}/api/tags", 2.5)
if not o_ok and subprocess.run(["command", "-v", "ollama"], shell=True, capture_output=True).returncode == 0:
    print("Ollama binary found; starting ollama serve...")
    with OLLAMA_LOG.open("ab") as olf:
        subprocess.Popen(["ollama", "serve"], cwd=str(PROJ), stdout=olf, stderr=subprocess.STDOUT, start_new_session=True)
    time.sleep(2.0)
    o_ok, o_msg = url_ok(f"{OLLAMA_BASE}/api/tags", 3.5)
print(f"Ollama Status: {'UP' if o_ok else 'OFFLINE'} -> {o_msg}")
print(f"Target 1B    : {MODEL_1B}")

if b_ok:
    for tag, prompt, to in [
        ("Pool Mode", "pool:Reply in 3 words: pool ready now", 20.0),
        ("1B Mode  ", f"1b:Reply in 3 words: {MODEL_1B} ready", 45.0),
    ]:
        try:
            req = urllib.request.Request(
                BRIDGE_URL,
                data=json.dumps({"text": prompt}).encode("utf-8"),
                headers={"Content-Type": "application/json; charset=utf-8"},
                method="POST",
            )
            with urllib.request.urlopen(req, timeout=to) as resp:
                data = json.loads(resp.read().decode("utf-8", errors="replace"))
            print(f"  [{tag}] -> {str(data.get('reply'))[:140]}")
        except Exception as e:
            print(f"  [{tag}] ERR -> {e}")
