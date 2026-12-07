# JARVIS 2022 Full-OS Specification & Subsystems
- Multi-environment scaling: NON_ROOT, ROOT, PC with 0..100 control granularity and per-subsystem authority caps.
- AI execution: Zero hardcoded API keys; BYO key pool + offline/online 1B (llama3.2:1b) fallback via local bridge 127.0.0.1:8765.
- Scale & persistence: Unlimited packs/volumes, sharded plans, vaults, sealed vault items, checkpoints, bookmarks, aliases, scripts, plugins, watchers, rules, task queue, job ledger, and OS state bundle export.
- OSINT & defense: Offline local pack/vault correlation + online public endpoint lookup + SHA-256 forensic digest + security posture audit + network diagnostics.
- Scope policy: Modules M01..M18 active; Wikipedia/Kiwix deferred for later activation.
