import json
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from manage_keys import load_cfg
from multi_api_pool import route_pool_query, ask_ollama_1b
from modules_engine import ALL_MODULES, get_modules_state, set_module_state, execute_module_action

DATA = Path.home() / "jarvis_native" / "bridge_data"
DATA.mkdir(parents=True, exist_ok=True)
MEM_FILE = DATA / "memory.jsonl"

def log_mem(text: str, reply: str) -> None:
    try:
        with MEM_FILE.open("a", encoding="utf-8") as f:
            f.write(json.dumps({"ts": int(time.time()), "text": text, "reply": reply}, ensure_ascii=False) + "\n")
    except Exception:
        pass

class Handler(BaseHTTPRequestHandler):
    def _send(self, code: int, obj: dict):
        raw = json.dumps(obj, ensure_ascii=False).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)

    def do_GET(self):
        cfg = load_cfg()
        provs = cfg.get("providers") or {}
        counts = {k: len(v.get("keys") or []) for k, v in provs.items()}
        mods = get_modules_state()
        on_cnt = sum(1 for v in mods.values() if v)
        if self.path.startswith("/modules"):
            self._send(200, {"ok": True, "modules": mods, "titles": ALL_MODULES})
            return
        self._send(200, {
            "ok": True,
            "reply": f"Bridge OK (8765) | 1B: {cfg.get('local_1b_model', 'llama3.2:1b')} | Keys: {sum(counts.values())} | Modules: {on_cnt}/18",
            "modules": mods,
            "stats": {"total_keys": sum(counts.values()), "providers": counts},
        })

    def do_POST(self):
        ln = int(self.headers.get("Content-Length", "0"))
        raw = self.rfile.read(ln).decode("utf-8", errors="replace") if ln > 0 else "{}"
        try:
            data = json.loads(raw)
        except Exception:
            data = {"text": raw}

        if self.path.startswith("/module_action"):
            mod = str(data.get("module") or "M01").upper()
            act = str(data.get("action") or "status")
            pay = str(data.get("payload") or "")
            res = execute_module_action(mod, act, pay)
            log_mem(f"{mod}:{act} {pay}", res)
            self._send(200, {"ok": True, "reply": res})
            return

        if self.path.startswith("/module"):
            mod = str(data.get("module") or "").upper()
            en = bool(data.get("enabled", True))
            mods = set_module_state(mod, en)
            self._send(200, {"ok": True, "reply": f"{mod} -> {'ON' if en else 'OFF'}", "modules": mods})
            return

        text = str(data.get("text") or "").strip()
        cfg = load_cfg()
        low = text.lower()

        if len(text) >= 4 and text[:3].upper() in ALL_MODULES and text[3] == ":":
            head = text[:3].upper()
            rest = text[4:].strip().split(" ", 1)
            rep = execute_module_action(head, rest[0] or "status", rest[1] if len(rest) > 1 else "")
        elif low.startswith(("1b:", "local:")):
            try:
                rep = f"[1B:{cfg.get('local_1b_model', 'llama3.2:1b')}] " + ask_ollama_1b(text.split(":", 1)[1].strip(), cfg)
            except Exception as e:
                rep = f"1B Offline ({e})"
        elif low.startswith(("swarm:", "battle:", "pool:", "api:")):
            mode, q = text.split(":", 1)
            rep = route_pool_query(q.strip(), mode=mode.strip().lower(), cfg=cfg)
        else:
            rep = route_pool_query(text, mode="pool", cfg=cfg)

        log_mem(text, rep)
        self._send(200, {"ok": True, "reply": rep})

    def log_message(self, fmt, *args):
        return

if __name__ == "__main__":
    srv = ThreadingHTTPServer(("127.0.0.1", 8765), Handler)
    print("Bridge listening on 127.0.0.1:8765")
    srv.serve_forever()
