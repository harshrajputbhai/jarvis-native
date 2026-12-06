import json
import sys
import urllib.request
from pathlib import Path

MOD_FILE = Path.home() / "jarvis_native" / "bridge_data" / "modules_state.json"
ALL = [f"M{i:02d}" for i in range(1, 19)]

def load_m() -> dict:
    st = {m: True for m in ALL}
    if MOD_FILE.exists():
        try:
            saved = json.loads(MOD_FILE.read_text(encoding="utf-8"))
            for k, v in saved.items():
                ku = str(k).upper()
                if ku in st:
                    st[ku] = bool(v)
        except Exception:
            pass
    return st

def save_m(st: dict) -> None:
    MOD_FILE.parent.mkdir(parents=True, exist_ok=True)
    MOD_FILE.write_text(json.dumps(st, indent=2), encoding="utf-8")

def send_m(m: str, val: bool) -> None:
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
    cnt = sum(1 for v in st.values() if v)
    print(f"=== M01-M18 MATRIX ({cnt}/18 ON) ===")
    for idx, m in enumerate(ALL, 1):
        tag = "ON " if st.get(m, True) else "OFF"
        end_c = "\n" if idx % 6 == 0 else "  |  "
        print(f"{m}:{tag}", end=end_c)

st = load_m()
args = sys.argv[1:]
if not args or args[0] == "status":
    show_m(st)
elif args[0] in ("all-on", "all-off"):
    target = args[0] == "all-on"
    for m in ALL:
        st[m] = target
        send_m(m, target)
    save_m(st)
    show_m(st)
elif args[0] == "set" and len(args) >= 3:
    m = args[1].upper()
    val = args[2].lower() in ("1", "true", "on", "yes", "enable")
    if m in st:
        st[m] = val
        send_m(m, val)
        save_m(st)
        print(f"Updated {m} -> {val}")
    show_m(st)
else:
    print("Usage: python3 m18_toggle_matrix.py [status|all-on|all-off|set M01 on|off]")
