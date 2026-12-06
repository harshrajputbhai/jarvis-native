import http.server
import json
import os
import socketserver
from datetime import datetime

HOST = "127.0.0.1"
PORT = 8765
LOG_DIR = os.path.expanduser("~/jarvis_native/bridge_logs")
os.makedirs(LOG_DIR, exist_ok=True)
LOG_FILE = os.path.join(LOG_DIR, "bridge_events.jsonl")


def write_event(event_type: str, payload: dict):
    record = {
        "timestamp": datetime.now().isoformat(),
        "event": event_type,
        "data": payload,
    }
    with open(LOG_FILE, "a", encoding="utf-8") as f:
        f.write(json.dumps(record, ensure_ascii=False) + "\n")


class JarvisBridgeHandler(http.server.BaseHTTPRequestHandler):
    def _send_json(self, code: int, body: dict):
        raw = json.dumps(body, ensure_ascii=False).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(raw)))
        self.end_headers()
        self.wfile.write(raw)

    def do_GET(self):
        if self.path == "/health":
            write_event("health_ping", {"status": "ok"})
            self._send_json(200, {
                "status": "online",
                "bridge": "JARVIS Native Bridge",
                "host": HOST,
                "port": PORT,
                "storage_policy": "local_light_5tb_drive_archive",
                "excluded": ["wikipedia", "ollama"],
            })
        else:
            self._send_json(404, {"status": "error", "message": "Endpoint not found"})

    def do_POST(self):
        length = int(self.headers.get("Content-Length", "0"))
        raw_body = self.rfile.read(length).decode("utf-8") if length > 0 else "{}"
        try:
            parsed = json.loads(raw_body)
        except json.JSONDecodeError:
            parsed = {"raw": raw_body}

        if self.path == "/command":
            write_event("command", parsed)
            self._send_json(200, {
                "status": "accepted",
                "received": parsed,
            })
        else:
            self._send_json(404, {"status": "error", "message": "Endpoint not found"})

    def log_message(self, format, *args):
        return


class ReusableTCPServer(socketserver.TCPServer):
    allow_reuse_address = True


if __name__ == "__main__":
    write_event("bridge_start", {"host": HOST, "port": PORT})
    print(f"JARVIS Native Bridge running at http://{HOST}:{PORT}/health")
    with ReusableTCPServer((HOST, PORT), JarvisBridgeHandler) as httpd:
        httpd.serve_forever()
