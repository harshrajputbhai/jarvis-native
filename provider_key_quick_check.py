from manage_keys import load_cfg

cfg = load_cfg()

def mask(k: str) -> str:
    s = str(k).strip()
    if len(s) <= 8:
        return "*" * len(s)
    return f"{s[:4]}...{s[-4:]}"

print("=== MASKED PROVIDER KEY CONFIG ===")
for prov, obj in (cfg.get("providers") or {}).items():
    keys = obj.get("keys") or []
    masked = ", ".join(mask(x) for x in keys) if keys else "(none)"
    print(f"  {prov:11s} [{len(keys):2d}]: {masked}")
