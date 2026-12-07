package com.jarvis.os2022

import android.content.Context
import java.io.File

object FullOsKernelEnvGate {
    fun detectEnv(ctx: Context): String {
        val hasSu = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/data/local/bin/su")
            .any { runCatching { File(it).exists() }.getOrDefault(false) }
        val current = EnvMatrixEngine.activeEnv(ctx).uppercase()
        val detected = when {
            current == "PC" -> "PC"
            hasSu -> "ROOT"
            else -> "NON_ROOT"
        }
        return "[Env Auto-Detect] detected=$detected | active_matrix=$current | su_present=$hasSu"
    }

    fun envTier(ctx: Context): String {
        val env = EnvMatrixEngine.activeEnv(ctx).uppercase()
        val pwr = FullOsKernel.getMasterPower(ctx)
        val rootUnlocked = (env == "ROOT")
        val pcUnlocked = (env == "PC")
        return """
=== JARVIS 2022 A-TO-Z ENVIRONMENT CAPABILITY TIERS ===
Active Env   : $env | Master Power: $pwr/100 | 1B King: ACTIVE (0 hardcoded keys)
[A-Z Core (ALL ENVS)] : 1B King, 0..100 Matrix, Micro-Atom Tree, SQLite FTS4, WAL, Mega Slice, Wiki Drive, Share/Tile/Shortcuts
[ROOT Tier Profile]   : ${if (rootUnlocked) "UNLOCKED (Root-tier profile active)" else "LOCKED (Switch via 'king crown root' when on rooted target)"}
[PC Tier Profile]     : ${if (pcUnlocked) "UNLOCKED (PC/Workstation & Bridge tier active)" else "LOCKED (Switch via 'king crown pc' when on PC/bridge host)"}
""".trimIndent()
    }

    fun envGateCheck(ctx: Context, feature: String): String {
        val f = feature.trim().lowercase()
        if (f.isEmpty()) return "Usage: env gate <root_profile|pc_bridge|wiki_drive|fts_db|omni_ingest|share_tile>"
        val env = EnvMatrixEngine.activeEnv(ctx).uppercase()
        val status = when (f) {
            "root_profile", "root" ->
                if (env == "ROOT") "UNLOCKED @ $env" else "STANDBY_SAFE (Active=$env; use 'king crown root' to engage ROOT tier)"
            "pc_bridge", "pc" ->
                if (env == "PC" || env == "AUTO") "UNLOCKED @ $env (Bridge 127.0.0.1:8765 supported)" else "LIMITED_NON_ROOT (Use 'king crown pc' or Termux bridge)"
            "wiki_drive", "wiki" ->
                "UNLOCKED @ $env (Drive pack & instant update alert active)"
            "fts_db", "db" ->
                "UNLOCKED @ $env (SQLite FTS4 kernel active)"
            "omni_ingest", "ingest" ->
                "UNLOCKED @ $env (Multi-slot ingest & 20GB-30GB+ slice active)"
            "share_tile", "tile", "share" ->
                "UNLOCKED @ $env (Quick Tile, Share-Sheet & Shortcuts registered)"
            else ->
                "UNLOCKED_A_TO_Z @ $env (Feature '$f' governed by ${FullOsKernel.getMasterPower(ctx)}/100 power)"
        }
        return "[Env Gate: $f] -> $status"
    }
}
