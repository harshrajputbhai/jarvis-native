import json
import sys
import urllib.request
from pathlib import Path

MOD_FILE = Path.home() / "jarvis_native" / "bridge_data" / "modules_state.json"
ALL_MODS = [f"M{i:02d}" for i in range(1, 19)]

def load_m() -> dict:
    st = {m: True for m in ALL_MODS}
    if MOD_FILE.exists():
        try:
            raw = json.loads(MOD_FILE.read_text(encoding="utf-8"))
            for k, v in raw.items():
                ku = str(k).upper()
                if ku in st:
                    st[ku] = bool(v)
        except Exception:
            pass
    return st

def save_m(st: dict) -> None:
    MOD_FILE.parent.mkdir(parents=True, exist_ok=True)
    MOD_FILE.write_text(json.dumps(st, indent=2), encoding="utf-8")

def push_m(m: str, val: bool) -> None:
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

def show_m(st: dict) -> None:
    on_c = sum(1 for v in st.values() if v)
    print(f"=== M01-M18 BATCH STATE ({on_c}/18 ON) ===")
    for idx, m in enumerate(ALL_MODS, 1):
        tag = "ON " if st.get(m, True) else "OFF"
        end_c = "\n" if idx % 6 == 0 else "  |  "
        print(f"{m}:{tag}", end=end_c)

st = load_m()
args = sys.argv[1:]
if not args or args[0] == "status":
    show_m(st)
elif args[0] == "all-on":
    for m in ALL_MODS:
        st[m] = True
        push_m(m, True)
    save_m(st)
    show_m(st)
elif args[0] == "all-off":
    for m in ALL_MODS:
        st[m] = False
        push_m(m, False)
    save_m(st)
    show_m(st)
elif args[0] == "set" and len(args) >= 3:
    m = args[1].upper()
    val = args[2].lower() in ("1", "true", "on", "yes", "enable")
    if m in st:
        st[m] = val
        push_m(m, val)
        save_m(st)
        print(f"Set {m} -> {val}")
    show_m(st)
else:
    print("Usage: python3 modules_batch_scheduler.py [status|all-on|all-off|set M01 on|off]")
