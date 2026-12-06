import sys
from manage_keys import load_cfg, CFG_PATH, summary

if len(sys.argv) < 3:
    print("Usage: python3 add_provider_keys.py <provider> <key1> [key2 ...]")
    print("Providers: gemini, groq, openrouter, deepseek, nvidia, sambanova, cerebras, mistral")
    summary()
    sys.exit(0)

prov = sys.argv[1].strip().lower()
keys_in = [k.strip() for k in sys.argv[2:] if k.strip()]
cfg = load_cfg()
if prov not in cfg["providers"]:
    print(f"Invalid provider '{prov}'. Choose from: {', '.join(cfg['providers'])}")
    sys.exit(1)

arr = cfg["providers"][prov]["keys"]
added = 0
for k in keys_in:
    if k not in arr:
        arr.append(k)
        added += 1

CFG_PATH.write_text(__import__("json").dumps(cfg, indent=2), encoding="utf-8")
print(f"Added {added} new key(s) to '{prov}'. Total '{prov}' keys: {len(arr)}")
