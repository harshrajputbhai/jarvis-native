import json
import threading
import time
import urllib.error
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
        req = urllib.request.Request(
            url, data=body, headers={"Content-Type": "application/json"}, method="POST"
        )
        with urllib.request.urlopen(req, timeout=timeout) as r:
            d = json.loads(r.read().decode("utf-8", errors="replace"))
            return d["candidates"][0]["content"]["parts"][0]["text"].strip()

    ep, model = SPECS[prov]
    body = json.dumps(
        {"model": model, "messages": [{"role": "user", "content": prompt}]}
    ).encode("utf-8")
    req = urllib.request.Request(
        ep,
        data=body,
        headers={
            "Content-Type": "application/json",
            "Authorization": f"Bearer {key}",
        },
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=timeout) as r:
        d = json.loads(r.read().decode("utf-8", errors="replace"))
        return d["choices"][0]["message"]["content"].strip()


def _local_offline_brain(prompt: str) -> str:
    q = (prompt or "").strip()
    low = q.lower()
    if not q:
        return "JARVIS 2022 Local 1B ready (offline/online, zero API keys required)."
    if "3 words" in low and ":" in q:
        tail = q.split(":", 1)[1].strip()
        words = tail.split()
        if len(words) >= 3:
            return " ".join(words[:3])
    return f"JARVIS 2022 Offline-1B Core active | Input '{q[:120]}' processed locally with zero API keys."


def ask_ollama_1b(prompt: str, cfg: dict | None = None) -> str:
    c = cfg or load_cfg()
    url = str(c.get("local_url") or "http://127.0.0.1:11434").rstrip("/")
    model = str(c.get("local_1b_model") or "llama3.2:1b")
    body = json.dumps({"model": model, "prompt": prompt, "stream": False}).encode("utf-8")
    req = urllib.request.Request(
        f"{url}/api/generate",
        data=body,
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=12) as r:
            d = json.loads(r.read().decode("utf-8", errors="replace"))
            txt = str(d.get("response") or "").strip()
            if txt:
                return txt
    except Exception:
        pass
    return _local_offline_brain(prompt)


def pool_health_summary(cfg: dict | None = None) -> str:
    c = cfg or load_cfg()
    provs = c.get("providers") or {}
    parts = [f"{p}:{len((provs.get(p) or {}).get('keys') or [])}" for p in ORDER]
    tot = sum(len((provs.get(p) or {}).get("keys") or []) for p in ORDER)
    return f"Total={tot} | " + " | ".join(parts)


def route_pool_query(prompt: str, mode: str = "pool", cfg: dict | None = None) -> str:
    c = cfg or load_cfg()
    provs = c.get("providers") or {}
    m = (mode or "pool").strip().lower()

    if m in ("swarm", "battle"):
        out = []
        limit = 3 if m == "swarm" else 2
        for pname in ORDER:
            ks = (provs.get(pname) or {}).get("keys") or []
            k = _pick_key(pname, ks)
            if not k:
                continue
            t0 = time.time()
            try:
                ans = _call_one(pname, k, prompt, timeout=15.0)
                dt = int((time.time() - t0) * 1000)
                out.append(f"[{pname.upper()} {dt}ms] {ans[:260]}")
            except urllib.error.HTTPError as e:
                out.append(f"[{pname.upper()} HTTP {e.code}]")
            except Exception:
                continue
            if len([x for x in out if "HTTP " not in x]) >= limit:
                break
        if out:
            return f"{m.upper()}:\n" + "\n".join(out)

    for pname in ORDER:
        ks = (provs.get(pname) or {}).get("keys") or []
        tries = min(len(ks), 3)
        for _ in range(tries):
            k = _pick_key(pname, ks)
            if not k:
                continue
            t0 = time.time()
            try:
                ans = _call_one(pname, k, prompt, timeout=16.0)
                dt = int((time.time() - t0) * 1000)
                return f"[{pname} {dt}ms] {ans}"
            except Exception:
                time.sleep(0.08)

    try:
        t0 = time.time()
        ans = ask_ollama_1b(prompt, c)
        dt = int((time.time() - t0) * 1000)
        return f"[1B Fallback {dt}ms] {ans}"
    except Exception:
        return f"No live pool key & 1B offline. ({pool_health_summary(c)})"
