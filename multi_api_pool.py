import json
import threading
import time
import urllib.request
from pathlib import Path
from manage_keys import load_cfg, CFG_PATH

SPECS = {
    "groq": ("https://api.groq.com/openai/v1/chat/completions", "llama-3.3-70b-versatile"),
    "openrouter": ("https://openrouter.ai/api/v1/chat/completions", "meta-llama/llama-3.3-70b-instruct:free"),
    "deepseek": ("https://api.deepseek.com/chat/completions", "deepseek-chat"),
    "nvidia": ("https://integrate.api.nvidia.com/v1/chat/completions", "meta/llama-3.1-70b-instruct"),
    "sambanova": ("https://api.sambanova.ai/v1/chat/completions", "Meta-Llama-3.3-70B-Instruct"),
    "cerebras": ("https://api.cerebras.ai/v1/chat/completions", "llama3.1-8b"),
    "mistral": ("https://api.mistral.ai/v1/chat/completions", "mistral-small-latest"),
}
ORDER = ["groq", "gemini", "openrouter", "deepseek", "nvidia", "sambanova", "cerebras", "mistral"]
_LOCK = threading.Lock()
_IDX = {}

def import_keys_from_txt(txt_path: str) -> dict:
    p = Path(txt_path).expanduser()
    if not p.exists():
        return {"ok": False, "error": f"Missing: {p}"}
    cfg = load_cfg()
    provs = cfg.setdefault("providers", {})
    added = 0
    for line in p.read_text(encoding="utf-8", errors="ignore").splitlines():
        s = line.strip()
        if not s or s.startswith("#") or ":" not in s:
            continue
        prov, key = [x.strip() for x in s.split(":", 1)]
        if prov.lower() in provs and key:
            arr = provs[prov.lower()].setdefault("keys", [])
            if key not in arr:
                arr.append(key)
                added += 1
    CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")
    return {"ok": True, "added": added}

def _pick_key(prov: str, keys: list) -> str | None:
    if not keys:
        return None
    with _LOCK:
        i = _IDX.get(prov, 0) % len(keys)
        _IDX[prov] = (i + 1) % len(keys)
        return str(keys[i]).strip()

def _call_one(prov: str, key: str, prompt: str, timeout: float = 16.0) -> str:
    if prov == "gemini":
        url = f"https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key={key}"
        body = json.dumps({"contents": [{"parts": [{"text": prompt}]}]}).encode("utf-8")
        req = urllib.request.Request(url, data=body, headers={"Content-Type": "application/json"}, method="POST")
        with urllib.request.urlopen(req, timeout=timeout) as r:
            d = json.loads(r.read().decode("utf-8", errors="replace"))
            return d["candidates"][0]["content"]["parts"][0]["text"].strip()
    ep, model = SPECS[prov]
    body = json.dumps({"model": model, "messages": [{"role": "user", "content": prompt}]}).encode("utf-8")
    req = urllib.request.Request(
        ep, data=body,
        headers={"Content-Type": "application/json", "Authorization": f"Bearer {key}"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=timeout) as r:
        d = json.loads(r.read().decode("utf-8", errors="replace"))
        return d["choices"][0]["message"]["content"].strip()

def ask_ollama_1b(prompt: str, cfg: dict | None = None) -> str:
    c = cfg or load_cfg()
    url = str(c.get("local_url") or "http://127.0.0.1:11434").rstrip("/")
    model = str(c.get("local_1b_model") or "llama3.2:1b")
    body = json.dumps({"model": model, "prompt": prompt, "stream": False}).encode("utf-8")
    req = urllib.request.Request(f"{url}/api/generate", data=body, headers={"Content-Type": "application/json"}, method="POST")
    with urllib.request.urlopen(req, timeout=50) as r:
        d = json.loads(r.read().decode("utf-8", errors="replace"))
        return str(d.get("response") or "").strip() or "(Empty 1B)"

def route_pool_query(prompt: str, mode: str = "pool", cfg: dict | None = None) -> str:
    c = cfg or load_cfg()
    provs = c.get("providers") or {}
    if mode in ("swarm", "battle"):
        out = []
        limit = 3 if mode == "swarm" else 2
        for pname in ORDER:
            ks = (provs.get(pname) or {}).get("keys") or []
            k = _pick_key(pname, ks)
            if not k:
                continue
            try:
                ans = _call_one(pname, k, prompt, timeout=15.0)
                out.append(f"[{pname.upper()}] {ans[:260]}")
            except Exception:
                continue
            if len(out) >= limit:
                break
        if out:
            return f"{mode.upper()}:\n" + "\n".join(out)

    for pname in ORDER:
        ks = (provs.get(pname) or {}).get("keys") or []
        for _ in range(min(len(ks), 3)):
            k = _pick_key(pname, ks)
            if not k:
                continue
            try:
                return f"[{pname}] " + _call_one(pname, k, prompt, timeout=16.0)
            except Exception:
                time.sleep(0.08)
    try:
        return "[1B Fallback] " + ask_ollama_1b(prompt, c)
    except Exception:
        return "Pool mein active key nahi mili aur 1B offline hai."
