import json
import re
import urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from api_pool import ask_multi_pool, pool_stats
from manage_keys import load_cfg

HOST = "127.0.0.1"
PORT = 8765
MEM_FILE = Path.home() / "jarvis_native" / "bridge_data" / "memory.jsonl"
MEM_FILE.parent.mkdir(parents=True, exist_ok=True)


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
        self._send(200, {
            "ok": True,
            "reply": f"Bridge ON (8765) | 1B: {st['local_1b_model']} | Total Keys: {st['total_keys']}",
            "stats": st,
        })

    def do_POST(self):
        n = int(self.headers.get("Content-Length", "0"))
        raw = self.rfile.read(n).decode("utf-8", errors="replace") if n > 0 else "{}"
        data = json.loads(raw) if raw.lstrip().startswith("{") else {"text": raw}
        text = str(data.get("text", "")).strip()
        low = text.lower()

        if low.startswith("1b:") or low.startswith("local:"):
            body = text.split(":", 1)[1].strip()
            m_name, clean_q = parse_model_prefix(body)
            try:
                reply = ask_local_1b(clean_q, m_name)
            except Exception as e:
                reply = f"1B error (ollama serve 11434 check karein): {e}"
        elif low.startswith("api:") or low.startswith("pool:"):
            body = text.split(":", 1)[1].strip()
            m_name, clean_q = parse_model_prefix(body)
            reply = ask_multi_pool(clean_q, custom_model=m_name)
        else:
            reply = f"Saved: {text}"

        with MEM_FILE.open("a", encoding="utf-8") as f:
            f.write(json.dumps({"text": text, "reply": reply}, ensure_ascii=False) + "\n")

        self._send(200, {"ok": True, "reply": reply})


if __name__ == "__main__":
    print(f"Bridge running on http://{HOST}:{PORT}")
    ThreadingHTTPServer((HOST, PORT), BridgeHandler).serve_forever()
