import json
import re
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from manage_keys import load_cfg, CFG_PATH
from multi_api_pool import ask_ollama_1b, route_pool_query, pool_health_summary
from modules_engine import run_module, MODULES

BASE = Path(__file__).resolve().parent
DATA_DIR = BASE / "bridge_data"
DATA_DIR.mkdir(parents=True, exist_ok=True)
MOD_RE = re.compile(r"^(M(?:0[1-9]|1[0-8]))(?:\s+([a-zA-Z0-9_-]+))?(?:\s+(.*))?$", re.IGNORECASE)


def _total_keys(cfg: dict) -> int:
    provs = cfg.get("providers") or {}
    return sum(len((v or {}).get("keys") or []) for v in provs.values())


def handle_chat(raw_text: str) -> str:
    txt = (raw_text or "").strip()
    if not txt:
        return "JARVIS 2022 ready. Type a prompt, M01..M18 command, or 1b:<prompt>."

    m = MOD_RE.match(txt)
    if m:
        mod_id = m.group(1).upper()
        act = (m.group(2) or "status").lower()
        pay = (m.group(3) or "").strip()
        return run_module(mod_id, act, pay)

    cfg = load_cfg()
    low = txt.lower()

    if low.startswith("1b:"):
        q = txt[3:].strip()
        try:
            return "[1B Local] " + ask_ollama_1b(q, cfg)
        except Exception as e:
            return f"1B offline/unreachable ({cfg.get('local_url')}): {e}"

    for prefix in ("pool:", "swarm:", "battle:"):
        if low.startswith(prefix):
            mode = prefix[:-1]
            q = txt[len(prefix):].strip()
            return route_pool_query(q, mode=mode, cfg=cfg)

    # Default behavior: agar keys 0 hain toh seedha 1B chalao (no API required)
    if _total_keys(cfg) == 0:
        try:
            return "[1B Auto] " + ask_ollama_1b(txt, cfg)
        except Exception as e:
            return f"No API keys set & 1B offline ({cfg.get('local_url')}): {e}"

    return route_pool_query(txt, mode="pool", cfg=cfg)


class JarvisHandler(BaseHTTPRequestHandler):
    def _send(self, code: int, obj: dict):
        body = json.dumps(obj, ensure_ascii=False).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, fmt, *args):
        return

    def do_GET(self):
        if self.path.startswith("/ping"):
            cfg = load_cfg()
            tot = _total_keys(cfg)
            m1b = cfg.get("local_1b_model") or "llama3.2:1b"
            self._send(200, {
                "ok": True,
                "reply": f"JARVIS 2022 Bridge OK (8765) | 1B: {m1b} | BYO Keys: {tot} | Modules: 18/18",
                "keys": tot,
                "local_1b": m1b,
                "modules": MODULES,
            })
        else:
            self._send(404, {"ok": False, "reply": "Unknown GET path"})

    def do_POST(self):
        ln = int(self.headers.get("Content-Length", "0") or 0)
        raw = self.rfile.read(ln).decode("utf-8", errors="replace") if ln > 0 else "{}"
        try:
            data = json.loads(raw) if raw.strip() else {}
        except Exception:
            data = {}

        if self.path == "/chat":
            ans = handle_chat(str(data.get("text") or ""))
            self._send(200, {"ok": True, "reply": ans})
            return

        if self.path == "/module_action":
            mod = str(data.get("module") or "M01").upper()
            act = str(data.get("action") or "status").lower()
            pay = str(data.get("payload") or "")
            ans = run_module(mod, act, pay)
            self._send(200, {"ok": True, "reply": ans})
            return

        if self.path == "/save_key":
            prov = str(data.get("provider") or "").strip().lower()
            key = str(data.get("key") or "").strip()
            if not prov or not key:
                self._send(400, {"ok": False, "reply": "Provider and key required."})
                return
            cfg = load_cfg()
            provs = cfg.setdefault("providers", {})
            arr = provs.setdefault(prov, {"keys": []}).setdefault("keys", [])
            if key not in arr:
                arr.append(key)
            CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
            self._send(200, {"ok": True, "reply": f"Saved key for {prov}. ({pool_health_summary(cfg)})"})
            return

        if self.path == "/set_local":
            cfg = load_cfg()
            if data.get("local_url"):
                cfg["local_url"] = str(data["local_url"]).strip()
            if data.get("local_1b_model"):
                cfg["local_1b_model"] = str(data["local_1b_model"]).strip()
            CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
            self._send(200, {"ok": True, "reply": f"Local 1B updated: {cfg.get('local_1b_model')} @ {cfg.get('local_url')}"})
            return

        if self.path == "/clear_keys":
            cfg = load_cfg()
            for v in (cfg.get("providers") or {}).values():
                if isinstance(v, dict):
                    v["keys"] = []
            CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
            self._send(200, {"ok": True, "reply": "All BYO API keys cleared. Local 1B active."})
            return

        self._send(404, {"ok": False, "reply": "Unknown POST path"})


if __name__ == "__main__":
    srv = ThreadingHTTPServer(("127.0.0.1", 8765), JarvisHandler)
    srv.serve_forever()
