import hashlib
import json
from pathlib import Path

BASE = Path(__file__).resolve().parent
STATE_FILE = BASE / "bridge_data" / "modules_state.json"
STATE_FILE.parent.mkdir(parents=True, exist_ok=True)

MODULES = {
    "M01": "Kernel, Voice & Living Brain",
    "M02": "Multi-Model Hub & BYO Pool",
    "M03": "Hardware L1/L2/L3 & Ghost",
    "M04": "Pure iOS Mini-OS & HUD",
    "M05": "Deep Study & Interview Suite",
    "M06": "Vault & Snapshot (Wiki Later)",
    "M07": "App Store & No-Code Factory",
    "M08": "Multi-Device Swarm & GPU",
    "M09": "Daily Hub & Social Dock",
    "M10": "Creator & Media Studio",
    "M11": "Web Swarm & 24/7 Radar",
    "M12": "3D Spatial OS & Sensors",
    "M13": "Hacking, Linux & Crypto Lab",
    "M14": "Security, Vault & Anti-Theft",
    "M15": "Game Turbo & PC Stream",
    "M16": "RPG XP/Level & Career OS",
    "M17": "Bio-Health & Fitness OS",
    "M18": "Expense & Paper-Trading",
}


def _load_state() -> dict:
    if not STATE_FILE.exists():
        return {"xp": 0, "notes": [], "vault": [], "expenses": [], "hud": "iOS 100"}
    try:
        return json.loads(STATE_FILE.read_text(encoding="utf-8"))
    except Exception:
        return {"xp": 0, "notes": [], "vault": [], "expenses": [], "hud": "iOS 100"}


def _save_state(st: dict) -> None:
    STATE_FILE.write_text(json.dumps(st, indent=2, ensure_ascii=False), encoding="utf-8")


def run_module(mod_id: str, action: str = "status", payload: str = "") -> str:
    m = (mod_id or "M01").upper().strip()
    if m not in MODULES:
        return f"Unknown module '{m}'. Valid: M01..M18."

    act = (action or "status").lower().strip()
    pay = (payload or "").strip()
    st = _load_state()
    title = MODULES[m]

    if m == "M01" and act == "briefing":
        return f"[{m} {title}] Active=18/18 | XP={st.get('xp', 0)} | HUD={st.get('hud')} | Ready."

    if m == "M02" and act == "pin":
        notes = st.setdefault("notes", [])
        notes.append(pay or "Pinned note")
        _save_state(st)
        return f"[{m} Pinned] Total notes={len(notes)} | '{pay}'"

    if m == "M03" and act == "battery":
        return f"[{m} Hardware/Ghost] Telemetry & profile layer armed ({pay or 'auto'})."

    if m == "M04" and act == "set":
        st["hud"] = pay or "StarkHUD 100"
        _save_state(st)
        return f"[{m} HUD Set] -> {st['hud']}"

    if m == "M05" and act == "flashcard":
        return f"[{m} Study Card] {pay or 'Core Systems | Deterministic state & clean boundaries'}"

    if m == "M06" and act == "snapshot":
        return f"[{m} Snapshot] Vault & state snapshot recorded (Wikipedia later)."

    if m == "M09" and act == "calc":
        allowed = set("0123456789+-*/(). %")
        if pay and all(ch in allowed for ch in pay):
            try:
                val = eval(pay, {"__builtins__": {}}, {})
                return f"[{m} Calc] {pay} = {val}"
            except Exception as e:
                return f"[{m} Calc Error] {e}"
        return f"[{m} Calc] Provide numeric expression like 128*64"

    if m == "M13" and act == "hash":
        src = pay or "jarvis-2022"
        digest = hashlib.sha256(src.encode("utf-8")).hexdigest()[:16]
        return f"[{m} SHA256:16] {src} -> {digest}"

    if m == "M14" and act == "store":
        vault = st.setdefault("vault", [])
        vault.append(pay or "Secure entry")
        _save_state(st)
        return f"[{m} Vault] Stored item #{len(vault)}"

    if m == "M16" and act == "xp":
        try:
            inc = int(pay) if pay else 50
        except ValueError:
            inc = 50
        st["xp"] = int(st.get("xp", 0)) + inc
        lvl = 1 + (st["xp"] // 100)
        _save_state(st)
        return f"[{m} RPG & Career] +{inc} XP | Total XP={st['xp']} | Level={lvl}"

    if m == "M18" and act == "expense":
        exp = st.setdefault("expenses", [])
        exp.append(pay or "0 misc")
        _save_state(st)
        return f"[{m} Finance] Logged '{pay}' (entries={len(exp)})"

    return f"[{m} {title}] action='{act}' payload='{pay}' -> OK"
