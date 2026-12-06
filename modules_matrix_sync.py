import json
import sys
import urllib.request
from pathlib import Path

MOD_FILE = Path.home() / "jarvis_native" / "bridge_data" / "modules_state.json"
ALL_MODS = [f"M{i:02d}" for i in range(1, 19)]

def load_state() -> dict:
    st = {m: True for m in ALL_MODS}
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

def save_state(st: dict) -> None:
    MOD_FILE.parent.mkdir(parents=True, exist_ok=True)
    MOD_FILE.write_text(json.dumps(st, indent=2), encoding="utf-8")

def push_to_bridge(mod_id: str, enabled: bool) -> None:
    try:
        body = json.dumps({"module": mod_id, "enabled": enabled}).encode("utf-8")
        req = urllib.request.Request(
            "http://127.0.0.1:8765/module",
            data=body,
            headers={"Content-Type": "application/json"},
            method="POST",
        )
        with urllib.request.urlopen(req, timeout=2.5):
            pass
    except Exception:
        pass

def print_matrix(st: dict) -> None:
    on_cnt = sum(1 for v in st.values() if v)
    print(f"=== M01-M18 MATRIX ({on_cnt}/18 ACTIVE) ===")
    for idx, m in enumerate(ALL_MODS, 1):
        flag = "ON " if st.get(m, True) else "OFF"
        end_ch = "\n" if idx % 6 == 0 else " | "
        print(f"{m}:{flag}", end=end_ch)

state = load_state()
args = sys.argv[1:]
if not args or args[0] == "show":
    print_matrix(state)
elif args[0] in ("all-on", "all-off"):
    target = args[0] == "all-on"
    for m in ALL_MODS:
        state[m] = target
        push_to_bridge(m, target)
    save_state(state)
    print_matrix(state)
elif args[0] == "range" and len(args) >= 4:
    start_m = args[1].upper()
    end_m = args[2].upper()
    val = args[3].lower() in ("1", "true", "on", "yes", "enable")
    if start_m in ALL_MODS and end_m in ALL_MODS:
        i0, i1 = ALL_MODS.index(start_m), ALL_MODS.index(end_m)
        if i0 > i1:
            i0, i1 = i1, i0
        for m in ALL_MODS[i0:i1 + 1]:
            state[m] = val
            push_to_bridge(m, val)
        save_state(state)
        print(f"Updated {ALL_MODS[i0]}..{ALL_MODS[i1]} -> {val}")
        print_matrix(state)
else:
    print("Usage: python3 modules_matrix_sync.py [show|all-on|all-off|range M01 M06 on|off]")
