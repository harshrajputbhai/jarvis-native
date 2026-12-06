from manage_keys import load_cfg

cfg = load_cfg()
providers = cfg.get("providers") or {}

def mask(k: str) -> str:
    s = str(k).strip()
    if len(s) <= 8:
        return "*" * len(s)
    return f"{s[:4]}...{s[-4:]}"

print("==========================================================")
print("            PROVIDER POOL & 1B CONFIGURATION              ")
print("==========================================================")
print(f"1B Model   : {cfg.get('local_1b_model', 'llama3.2:1b')}")
print(f"Local URL  : {cfg.get('local_url', 'http://127.0.0.1:11434')}")
total = 0
for prov, obj in providers.items():
    keys = obj.get("keys") or []
    models = obj.get("models") or []
    total += len(keys)
    previews = ", ".join(mask(x) for x in keys[:2]) if keys else "none"
    print(f"  [{prov:10s}] keys={len(keys):2d} | preview=[{previews}] | models={models[:2]}")
print(f"Total Keys : {total}")
