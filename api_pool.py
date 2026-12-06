import json
import urllib.request
from manage_keys import load_cfg

_CURSORS = {}

def pool_stats() -> dict:
    cfg = load_cfg()
    counts = {k: len(v.get("keys") or []) for k, v in cfg["providers"].items()}
    return {
        "total_keys": sum(counts.values()),
        "providers": counts,
        "local_1b_model": cfg.get("local_1b_model", "llama3.2:1b"),
    }

def ask_multi_pool(prompt: str, preferred_provider: str | None = None, custom_model: str | None = None) -> str:
    cfg = load_cfg()
    provs = cfg["providers"]
    order = list(provs.keys())
    if preferred_provider and preferred_provider in provs:
        order.remove(preferred_provider)
        order.insert(0, preferred_provider)

    last_err = ""
    for prov_name in order:
        p = provs[prov_name]
        keys = [str(k).strip() for k in (p.get("keys") or []) if str(k).strip()]
        if not keys:
            continue
        base = str(p.get("base_url") or "").strip().rstrip("/")
        models = ([custom_model] if custom_model else []) + list(p.get("models") or [])
        cur = _CURSORS.get(prov_name, 0)

        for m in models:
            for i in range(len(keys)):
                key = keys[(cur + i) % len(keys)]
                _CURSORS[prov_name] = (cur + i + 1) % len(keys)
                try:
                    if prov_name == "gemini" and "generativelanguage.googleapis.com" in base:
                        url = f"{base}/models/{m}:generateContent?key={key}"
                        payload = json.dumps({"contents": [{"parts": [{"text": prompt}]}]}).encode("utf-8")
                        headers = {"Content-Type": "application/json"}
                    else:
                        url = f"{base}/chat/completions"
                        payload = json.dumps({
                            "model": m,
                            "messages": [{"role": "user", "content": prompt}],
                        }).encode("utf-8")
                        headers = {"Content-Type": "application/json", "Authorization": f"Bearer {key}"}

                    req = urllib.request.Request(url, data=payload, headers=headers, method="POST")
                    with urllib.request.urlopen(req, timeout=30) as resp:
                        data = json.loads(resp.read().decode("utf-8"))

                    if "candidates" in data and data["candidates"]:
                        parts = (data["candidates"][0].get("content") or {}).get("parts") or []
                        if parts and parts[0].get("text"):
                            return f"[{prov_name}/{m}] {parts[0]['text']}"
                    choices = data.get("choices") or []
                    if choices:
                        txt = (choices[0].get("message") or {}).get("content")
                        if txt:
                            return f"[{prov_name}/{m}] {txt}"
                except Exception as e:
                    last_err = f"{prov_name}/{m}: {e}"
                    continue

    return f"Pool response nahi mila (keys bharein ya endpoint check karein). {last_err}"
