import json
import urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from api_pool import ask_pool, load_keys

HOST = "127.0.0.1"
PORT = 8765
OLLAMA_URL = "http://127.0.0.1:11434/api/generate"
DEFAULT_1B_MODEL = "llama3.2:1b"
MEM_FILE = Path.home() / "jarvis_native" / "bridge_data" / "memory.jsonl"
MEM_FILE.parent.mkdir(parents=True, exist_ok=True)


def ask_local_1b(prompt: str, model: str = DEFAULT_1B_MODEL) -> str:
    payload = json.dumps({
        "model": model,
        "prompt": prompt,
        "stream": False,
    }).encode("utf-8")
    req = urllib.request.Request(
        OLLAMA_URL,
        data=payload,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=60) as resp:
        data = json.loads(resp.read().decode("utf-8"))
    return data.get("response") or "Empty 1B response."


class BridgeHandler(BaseHTTPRequestHandler):
    def _send(self, code: int, obj: dict):
        raw = json.dumps(obj, ensure_ascii=False).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)

    def do_GET(self):
        _, keys = load_keys()
        self._send(200, {
            "ok": True,
            "reply": f"Bridge ON (8765) | 1B: {DEFAULT_1B_MODEL} | Keys: {len(keys)}",
        })

    def do_POST(self):
        n = int(self.headers.get("Content-Length", "0"))
        raw = self.rfile.read(n).decode("utf-8", errors="replace") if n > 0 else "{}"
        data = json.loads(raw) if raw.lstrip().startswith("{") else {"text": raw}
        text = str(data.get("text", "")).strip()
        low = text.lower()

        if low.startswith("1b:") or low.startswith("local:"):
            prompt = text.split(":", 1)[1].strip()
            try:
                reply = f"[{DEFAULT_1B_MODEL}] {ask_local_1b(prompt)}"
            except Exception as e:
                reply = f"1B error (11434 check karein): {e}"
        elif low.startswith("api:") or low.startswith("pool:"):
            prompt = text.split(":", 1)[1].strip()
            reply = ask_pool(prompt)
        else:
            reply = f"Saved: {text}"

        with MEM_FILE.open("a", encoding="utf-8") as f:
            f.write(json.dumps({"text": text, "reply": reply}, ensure_ascii=False) + "\n")

        self._send(200, {"ok": True, "reply": reply})


if __name__ == "__main__":
    print(f"Bridge running on http://{HOST}:{PORT}")
    ThreadingHTTPServer((HOST, PORT), BridgeHandler).serve_forever()
