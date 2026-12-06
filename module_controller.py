import json
import re
import sys
from pathlib import Path

MOD_FILE = Path.home() / "jarvis_native" / "bridge_data" / "modules_state.json"
ALL_IDS = [f"M{i:02d}" for i in range(1, 19)]

def get_state() -> dict:
    base = {m: True for m in ALL_IDS}
    if MOD_FILE.exists():
        try:
            saved = json.loads(MOD_FILE.read_text(encoding="utf-8"))
            for k, v in saved.items():
                ku = str(k).upper()
                if ku in base:
                    base[ku] = bool(v)
        except Exception:
            pass
    return base

def write_state(st: dict) -> None:
    MOD_FILE.parent.mkdir(parents=True, exist_ok=True)
    MOD_FILE.write_text(json.dumps(st, indent=2), encoding="utf-8")

def show_state(st: dict) -> None:
    on_c = sum(1 for v in st.values() if v)
    print(f"=== M01-M18 MODULES ({on_c}/18 ON) ===")
    for m in ALL_IDS:
        mark = "ON " if st.get(m, True) else "OFF"
        print(f"  {m}: [{mark}]", end="\n" if int(m[1:]) % 6 == 0 else "  ")

if __name__ == "__main__":
    st = get_state()
    args = sys.argv[1:]
    if not args:
        show_state(st)
    elif args[0].lower() in ("all-on", "reset"):
        st = {m: True for m in ALL_IDS}
        write_state(st)
        show_state(st)
    elif args[0].lower() == "all-off":
        st = {m: False for m in ALL_IDS}
        write_state(st)
        show_state(st)
    elif len(args) >= 3 and args[0].lower() == "set":
        m = args[1].upper()
        val = args[2].lower() in ("1", "true", "on", "yes", "enable")
        if not re.match(r"^M(?:0[1-9]|1[0-8])$", m):
            print("Invalid module ID. Use M01..M18")
            raise SystemExit(1)
        st[m] = val
        write_state(st)
        print(f"Updated {m} -> {'ON' if val else 'OFF'}")
        show_state(st)
    else:
        print("Usage: python3 module_controller.py [all-on|all-off|reset|set M02 on|set M03 off]")
