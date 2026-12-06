import json
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

HOST = "127.0.0.1"
PORT = 8765
DATA_DIR = Path.home() / "jarvis_native" / "bridge_data"
DATA_DIR.mkdir(parents=True, exist_ok=True)
MEM_FILE = DATA_DIR / "memory.jsonl"

DISABLED_PROVIDERS = {"ollama", "wikipedia"}


class JarvisBridgeHandler(BaseHTTPRequestHandler):
    def _send_json(self, code: int, payload: dict):
        raw = json.dumps(payload).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)

    def do_GET(self):
        if self.path in ("/", "/ping", "/status"):
            self._send_json(200, {
                "ok": True,
                "service": "jarvis-bridge",
                "host": HOST,
                "port": PORT,
                "ollama_enabled": False,
                "wikipedia_enabled": False,
            })
            return
        self._send_json(404, {"ok": False, "error": "Not found"})

    def do_POST(self):
        length = int(self.headers.get("Content-Length", "0"))
        body_raw = self.rfile.read(length).decode("utf-8", errors="replace") if length > 0 else "{}"
        try:
            data = json.loads(body_raw)
        except json.JSONDecodeError:
            data = {"text": body_raw}

        text = str(data.get("text", "")).strip()
        lower = text.lower()
        for blocked in DISABLED_PROVIDERS:
            if blocked in lower:
                self._send_json(200, {
                    "ok": False,
                    "blocked": blocked,
                    "reply": f"{blocked.capitalize()} is disabled by policy.",
                })
                return

        with MEM_FILE.open("a", encoding="utf-8") as f:
            f.write(json.dumps({"path": self.path, "data": data}, ensure_ascii=False) + "\n")

        self._send_json(200, {
            "ok": True,
            "path": self.path,
            "echo": text,
            "saved_to": str(MEM_FILE),
        })


def main():
    server = ThreadingHTTPServer((HOST, PORT), JarvisBridgeHandler)
    print(f"JARVIS Bridge listening on http://{HOST}:{PORT} (Ollama=OFF, Wikipedia=OFF)")
    server.serve_forever()


if __name__ == "__main__":
    main()
