# Defensive Security, Forensics & Authorized OSINT Handbook
## 1. Integrity & Cryptographic Verification
- Always verify downloaded archives, models, and dataset shards via SHA-256 digests (`sec hash <payload>`) before execution or indexing.
- Store sensitive tokens/notes inside sealed base64+checksum vault entries (`vault seal <tag> <secret>`) and enforce the 4-digit PIN lock on startup.

## 2. Local & Public OSINT Correlation
- Offline OSINT (`osint offline <indicator>`): Cross-correlates handles, domains, hashes, and keywords across local `power_os_20gb_ready/` packs and vaults without network exposure.
- Online Public OSINT (`osint online <host>`): Resolves public DNS records and endpoint reachability via the local Python bridge (`127.0.0.1:8765/osint`).
- Posture Auditing (`sec audit` & `sec netinfo`): Continuously verifies PIN status, root binary presence vs forced mode, workspace item counts, and active loopback/network interfaces.
