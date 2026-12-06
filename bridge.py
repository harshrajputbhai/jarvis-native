import json
import re
import urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from api_pool import ask_multi_pool, pool_stats
from manage_keys import load_cfg

HOST = "127.0.0.1"
PORT = 8765
DATA_DIR = Path.home() / "jarvis_native" / "bridge_data"
DATA_DIR.mkdir(parents=True, exist_ok=True)
MEM_FILE = DATA_DIR / "memory.jsonl"
MOD_FILE = DATA_DIR / "modules_state.json"


def load_modules() -> dict:
    if MOD_FILE.exists():
        try:
            return json.loads(MOD_FILE.read_text(encoding="utf-8"))
        except Exception:
            pass
    return {f"M{i:02d}": True for i in range(1, 19)}


def save_modules(state: dict) -> dict:
    cur = load_modules()
    for k, v in state.items():
        if re.match(r"^M(?:0[1-9]|1[0-8])$", str(k).upper()):
            cur[str(k).upper()] = bool(v)
    MOD_FILE.write_text(json.dumps(cur, indent=2), encoding="utf-8")
    return cur


def parse_model_prefix(prompt: str) -> tuple[str | None, str]:
    m = re.match(r"^(?:model:|use\s+model\s+)([^\s]+)\s+([\s\S]*)$", prompt.strip(), flags=re.I)
    if m:
        return m.group(1).strip(), m.group(2).strip()
    return None, prompt.strip()


def ask_local_1b(prompt: str, model_override: str | None = None) -> str:
    cfg = load_cfg()
    base = str(cfg.get("local_url") or "http://127.0.0.1:11434").rstrip("/")
    model = model_override or str(cfg.get("local_1b_model") or "llama3.2:1b")
    payload = json.dumps({
        "model": model,
        "prompt": prompt,
        "stream": False,
    }).encode("utf-8")
    req = urllib.request.Request(
        f"{base}/api/generate",
        data=payload,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=60) as resp:
        data = json.loads(resp.read().decode("utf-8"))
    if data.get("error"):
        raise RuntimeError(str(data["error"]))
    return f"[{model}] {data.get('response') or 'Empty 1B response.'}"


class BridgeHandler(BaseHTTPRequestHandler):
    def _send(self, code: int, obj: dict):
        raw = json.dumps(obj, ensure_ascii=False).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)

    def do_GET(self):
        st = pool_stats()
        mods = load_modules()
        active_cnt = sum(1 for v in mods.values() if v)
        self._send(200, {
            "ok": True,
            "reply": f"Bridge ON (8765) | 1B: {st['local_1b_model']} | Keys: {st['total_keys']} | Modules: {active_cnt}/18",
            "modules": mods,
            "stats": st,
        })

    def do_POST(self):
        n = int(self.headers.get("Content-Length", "0"))
        raw = self.rfile.read(n).decode("utf-8", errors="replace") if n > 0 else "{}"
        data = json.loads(raw) if raw.lstrip().startswith("{") else {"text": raw}

        if self.path.startswith("/module") or ("module" in data and "enabled" in data):
            m_id = str(data.get("module", "")).upper().strip()
            enabled = bool(data.get("enabled", True))
            updated = save_modules({m_id: enabled})
            self._send(200, {"ok": True, "reply": f"{m_id} -> {'ON' if enabled else 'OFF'}", "modules": updated})
            return

        text = str(data.get("text", "")).strip()
        low = text.lower()
        mods = load_modules()

        if low.startswith("1b:") or low.startswith("local:"):
            if not mods.get("M02", True):
                reply = "M02 (Local 1B) is OFF in modules_state.json"
            else:
                body = text.split(":", 1)[1].strip()
                m_name, clean_q = parse_model_prefix(body)
                try:
                    reply = ask_local_1b(clean_q, m_name)
                except Exception as e:
                    reply = f"1B error (ollama serve 11434 check karein): {e}"
        elif low.startswith("api:") or low.startswith("pool:"):
            if not mods.get("M03", True):
                reply = "M03 (Multi-Pool) is OFF in modules_state.json"
            else:
                body = text.split(":", 1)[1].strip()
                m_name, clean_q = parse_model_prefix(body)
                reply = ask_multi_pool(clean_q, custom_model=m_name)
        else:
            reply = f"Saved: {text}"

        with MEM_FILE.open("a", encoding="utf-8") as f:
            f.write(json.dumps({"text": text, "reply": reply}, ensure_ascii=False) + "\n")

        self._send(200, {"ok": True, "reply": reply})


if __name__ == "__main__":
    load_modules()
    print(f"Bridge running on http://{HOST}:{PORT}")
    ThreadingHTTPServer((HOST, PORT), BridgeHandler).serve_forever()
