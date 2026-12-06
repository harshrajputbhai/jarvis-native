import json
from manage_keys import load_cfg, CFG_PATH

cfg = load_cfg()
cleaned_total = 0
removed_dupes_or_empty = 0

for prov_name, prov_obj in cfg.get("providers", {}).items():
    raw_keys = prov_obj.get("keys") or []
    seen = set()
    clean_list = []
    for item in raw_keys:
        k = str(item).strip()
        if not k or k.lower().startswith("your_") or k.lower().startswith("paste_"):
            removed_dupes_or_empty += 1
            continue
        if k in seen:
            removed_dupes_or_empty += 1
            continue
        seen.add(k)
        clean_list.append(k)
    prov_obj["keys"] = clean_list
    cleaned_total += len(clean_list)

CFG_PATH.write_text(json.dumps(cfg, indent=2), encoding="utf-8")

print("=== MULTI-PROVIDER KEY POOL REPORT ===")
print(f"Local 1B Target : {cfg.get('local_1b_model', 'llama3.2:1b')} @ {cfg.get('local_url', 'http://127.0.0.1:11434')}")
print(f"Valid Unique Keys: {cleaned_total} | Cleaned/Dupes Removed: {removed_dupes_or_empty}")
for prov_name, prov_obj in cfg.get("providers", {}).items():
    cnt = len(prov_obj.get("keys") or [])
    models = ", ".join((prov_obj.get("models") or [])[:2])
    print(f"  - {prov_name:11s}: {cnt:2d} keys | top models: {models}")
