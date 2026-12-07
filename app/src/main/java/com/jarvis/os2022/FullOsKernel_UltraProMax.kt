package com.jarvis.os2022

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

object FullOsKernelUltraProMax {
    private const val MACRO_PREF = "jarvis_2022_named_macros"

    fun isNetworkOnline(ctx: Context): Boolean {
        return runCatching {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    fun modeStatus(ctx: Context): String {
        val online = isNetworkOnline(ctx)
        val offlineLock = AtomConfig.getAtom(ctx, "net.offline_lock", "0") == "1"
        val effective = if (offlineLock) "OFFLINE_LOCKED (1B KING + LOCAL KERNEL)" else if (online) "HYBRID_ONLINE_PLUS_1B_KING" else "OFFLINE_AUTONOMOUS_1B_KING"
        return """
=== JARVIS 2022 ULTRA PRO MAX CONTINUITY ENGINE ===
Effective Mode : $effective
Network Link   : ${if (online) "ONLINE" else "OFFLINE"} | Offline Lock Atom: ${if (offlineLock) "ON" else "OFF"}
1B King Brain  : ACTIVE (offline & online ready | zero hardcoded keys | BYO pool ready)
Local Engines  : SQLite FTS4 + WAL Journal + Micro-Atom Tree + 20GB-30GB+ Stream Slice
""".trimIndent()
    }

    fun setMode(ctx: Context, modeSpec: String): String {
        return when (modeSpec.trim().lowercase()) {
            "offline", "offline_lock", "lock" -> {
                AtomConfig.setAtom(ctx, "net.offline_lock", "1")
                "[Continuity Mode] OFFLINE_LOCKED=ON — 100% local 1B King + local DB/OSINT/WAL active."
            }
            "hybrid", "hybrid_auto", "auto", "online" -> {
                AtomConfig.setAtom(ctx, "net.offline_lock", "0")
                "[Continuity Mode] HYBRID_AUTO=ON — uses online bridge/endpoints when reachable + instant local 1B fallback."
            }
            else -> "Usage: mode <status|offline|hybrid>"
        }
    }

    fun macroSave(ctx: Context, name: String, chainSpec: String): String {
        val k = name.trim().lowercase()
        val v = chainSpec.trim()
        if (k.isEmpty() || v.isEmpty()) return "Usage: macro save <name>=<cmd1 ;; cmd2 ...>"
        ctx.getSharedPreferences(MACRO_PREF, Context.MODE_PRIVATE).edit().putString(k, v).apply()
        return "[Macro Saved] '$k' => $v"
    }

    fun macroGet(ctx: Context, name: String): String? =
        ctx.getSharedPreferences(MACRO_PREF, Context.MODE_PRIVATE).getString(name.trim().lowercase(), null)

    fun macroList(ctx: Context): String {
        val map = ctx.getSharedPreferences(MACRO_PREF, Context.MODE_PRIVATE).all
        if (map.isEmpty()) return "[Named Macros] None saved yet (use: macro save <name>=<cmd1 ;; cmd2>)."
        return "[Named Macros (${map.size})]\n" + map.entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "${it.key} -> ${it.value}" }
    }

    fun fusionQuery(ctx: Context, query: String): String {
        val q = query.trim()
        if (q.isEmpty()) return "Usage: fusion <query>"
        val netState = if (isNetworkOnline(ctx)) "ONLINE" else "OFFLINE"
        val ftsHits = FullOsKernelDbKernel.dbSearch(ctx, q)
        val kbHits = PowerOsEngine.offlineKbAsk(ctx, q)
        val osintHits = FullOsKernel.osintOffline(ctx, q)
        return """
====================================================
   JARVIS 2022 ULTRA PRO MAX UNIFIED FUSION ($netState)
====================================================
Query   : $q | King: 1B (llama3.2:1b) | Env: ${EnvMatrixEngine.activeEnv(ctx)}
[SQLite FTS4]
$ftsHits
[Local KB]
$kbHits
[Offline OSINT]
$osintHits
====================================================
""".trimIndent()
    }
}
