import json
import sys
import urllib.request
from pathlib import Path

MOD_PATH = Path.home() / "jarvis_native" / "bridge_data" / "modules_state.json"
ALL_M = [f"M{i:02d}" for i in range(1, 19)]

def load_mods() -> dict:
    st = {m: True for m in ALL_M}
    if MOD_PATH.exists():
        try:
            raw = json.loads(MOD_PATH.read_text(encoding="utf-8"))
            for k, v in raw.items():
                ku = str(k).upper()
                if ku in st:
                    st[ku] = bool(v)
        except Exception:
            pass
    return st

def save_mods(st: dict) -> None:
    MOD_PATH.parent.mkdir(parents=True, exist_ok=True)
    MOD_PATH.write_text(json.dumps(st, indent=2), encoding="utf-8")

def sync_one(m: str, val: bool) -> None:
    try:
        req = urllib.request.Request(
            "http://127.0.0.1:8765/module",
            data=json.dumps({"module": m, "enabled": val}).encode("utf-8"),
            headers={"Content-Type": "application/json"},
            method="POST",
        )
        with urllib.request.urlopen(req, timeout=2.0):
            pass
    except Exception:
        pass

def render(st: dict) -> None:
    on_n = sum(1 for v in st.values() if v)
    print(f"=== MEGA MODULES M01-M18 ({on_n}/18 ENABLED) ===")
    for idx, m in enumerate(ALL_M, 1):
        state_str = "ON " if st.get(m, True) else "OFF"
        sep = "\n" if idx % 6 == 0 else "  |  "
        print(f"{m}:{state_str}", end=sep)

st = load_mods()
args = sys.argv[1:]
if not args or args[0] == "status":
    render(st)
elif args[0] in ("on-all", "off-all"):
    target = args[0] == "on-all"
    for m in ALL_M:
        st[m] = target
        sync_one(m, target)
    save_mods(st)
    render(st)
elif args[0] == "toggle" and len(args) >= 3:
    m = args[1].upper()
    val = args[2].lower() in ("1", "true", "on", "yes", "enable")
    if m in st:
        st[m] = val
        sync_one(m, val)
        save_mods(st)
        print(f"Set {m} -> {val}")
    render(st)
else:
    print("Usage: python3 mega_modules_matrix.py [status|on-all|off-all|toggle M01 on|off]")
