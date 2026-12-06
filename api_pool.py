import json
import urllib.request
from pathlib import Path

KEYS_FILE = Path.home() / "jarvis_native" / ".api_keys.json"
_CURSOR = 0


def load_keys() -> tuple[str, list[str]]:
    if not KEYS_FILE.exists():
        return "", []
    try:
        data = json.loads(KEYS_FILE.read_text(encoding="utf-8"))
        base = str(data.get("base_url") or "").strip().rstrip("/")
        keys = [str(k).strip() for k in (data.get("keys") or []) if str(k).strip()]
        return base, keys
    except Exception:
        return "", []


def ask_pool(prompt: str, model: str = "gpt-4o-mini") -> str:
    global _CURSOR
    base, keys = load_keys()
    if not keys:
        return "API pool khali hai (.api_keys.json mein keys add karein)."
    if not base:
        return f"Keys loaded ({len(keys)}), par base_url set nahi hai."

    total = len(keys)
    last_err = ""
    for _ in range(total):
        idx = _CURSOR % total
        _CURSOR += 1
        key = keys[idx]
        try:
            body = json.dumps({
                "model": model,
                "messages": [{"role": "user", "content": prompt}],
            }).encode("utf-8")
            req = urllib.request.Request(
                f"{base}/chat/completions",
                data=body,
                headers={
                    "Content-Type": "application/json",
                    "Authorization": f"Bearer {key}",
                },
                method="POST",
            )
            with urllib.request.urlopen(req, timeout=30) as resp:
                res = json.loads(resp.read().decode("utf-8"))
            choices = res.get("choices") or []
            if choices:
                txt = (choices[0].get("message") or {}).get("content")
                if txt:
                    return f"[Key #{idx+1}/{total}] {txt}"
        except Exception as e:
            last_err = f"Key #{idx+1}: {e}"
            continue
    return f"Sab keys fail hui. {last_err}"
