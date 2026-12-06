import json
import sys
import urllib.request
from pathlib import Path

MOD_FILE = Path.home() / "jarvis_native" / "bridge_data" / "modules_state.json"
ALL_IDS = [f"M{i:02d}" for i in range(1, 19)]

def read_mods() -> dict:
    st = {m: True for m in ALL_IDS}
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

def write_mods(st: dict) -> None:
    MOD_FILE.parent.mkdir(parents=True, exist_ok=True)
    MOD_FILE.write_text(json.dumps(st, indent=2), encoding="utf-8")

def sync_bridge(m: str, enabled: bool) -> None:
    try:
        req = urllib.request.Request(
            "http://127.0.0.1:8765/module",
            data=json.dumps({"module": m, "enabled": enabled}).encode("utf-8"),
            headers={"Content-Type": "application/json"},
            method="POST",
        )
        with urllib.request.urlopen(req, timeout=2.0):
            pass
    except Exception:
        pass

def print_grid(st: dict) -> None:
    cnt = sum(1 for v in st.values() if v)
    print(f"=== M01-M18 PRESET STATE ({cnt}/18 ON) ===")
    for idx, m in enumerate(ALL_IDS, 1):
        tag = "ON " if st.get(m, True) else "OFF"
        end_c = "\n" if idx % 6 == 0 else "  |  "
        print(f"{m}:{tag}", end=end_c)

st = read_mods()
args = sys.argv[1:]
if not args or args[0] == "status":
    print_grid(st)
elif args[0] == "all-on":
    for m in ALL_IDS:
        st[m] = True
        sync_bridge(m, True)
    write_mods(st)
    print_grid(st)
elif args[0] == "all-off":
    for m in ALL_IDS:
        st[m] = False
        sync_bridge(m, False)
    write_mods(st)
    print_grid(st)
elif args[0] == "core-only":
    for m in ALL_IDS:
        val = int(m[1:]) <= 6
        st[m] = val
        sync_bridge(m, val)
    write_mods(st)
    print_grid(st)
elif args[0] == "set" and len(args) >= 3:
    m = args[1].upper()
    val = args[2].lower() in ("1", "true", "on", "yes", "enable")
    if m in st:
        st[m] = val
        sync_bridge(m, val)
        write_mods(st)
        print(f"Set {m} -> {val}")
    print_grid(st)
else:
    print("Usage: python3 modules_preset_controller.py [status|all-on|all-off|core-only|set M01 on|off]")
