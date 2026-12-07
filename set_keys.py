import json
from pathlib import Path

BASE_URL = ""  # Example: "https://api.groq.com/openai/v1" ya jo endpoint aap use karein
KEYS_LIST = [
    # Yahan apni keys comma ke saath daalein, jaise:
    # "key_1",
    # "key_2",
]

out = Path.home() / "jarvis_native" / ".api_keys.json"
out.write_text(json.dumps({"base_url": BASE_URL, "keys": KEYS_LIST}, indent=2), encoding="utf-8")
print(f"Saved {len(KEYS_LIST)} keys to {out}")
