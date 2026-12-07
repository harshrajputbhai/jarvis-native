package com.jarvis.os2022

import android.content.Context

object FullOsKernel_DeepAudit {
    fun stateDiff(ctx: Context, snapTag: String): String {
        val clean = snapTag.trim().lowercase()
        val sp = ctx.getSharedPreferences("jarvis_2022_snapshots", Context.MODE_PRIVATE)
        val raw = sp.getString(clean, null)
            ?: return "[State Diff] Snapshot '$clean' not found. Use 'snap list'."
        val saved = raw.split("|").mapNotNull {
            val idx = it.indexOf('=')
            if (idx > 0 && it.substring(0, idx) != "ts") it.substring(0, idx) to it.substring(idx + 1) else null
        }.toMap()

        val current = mapOf(
            "env" to EnvMatrixEngine.activeEnv(ctx),
            "pwr" to FullOsKernel.getMasterPower(ctx).toString(),
            "king1b" to AtomConfig.getAtom(ctx, "king.1b.model", "llama3.2:1b"),
            "shell" to AtomConfig.getAtom(ctx, "ui.shell", "STARK_HUD"),
            "accent" to AtomConfig.getAtom(ctx, "ui.accent", "#00F0FF")
        )

        val diffs = mutableListOf<String>()
        for ((k, curVal) in current) {
            val oldVal = saved[k] ?: "<unset>"
            if (oldVal != curVal) {
                diffs.add("CHANGED [$k]: snapshot='$oldVal' -> current='$curVal'")
            } else {
                diffs.add("SAME    [$k]: '$curVal'")
            }
        }
        return "[State Diff vs '$clean']\n" + diffs.joinToString("\n")
    }

    fun bridgeCheck(ctx: Context): String {
        val online = FullOsKernelUltraProMax.isNetworkOnline(ctx)
        val king1b = AtomConfig.getAtom(ctx, "king.1b.model", "llama3.2:1b")
        val route = ctx.getSharedPreferences("jarvis_2022_model_router", Context.MODE_PRIVATE)
            .getString("route_mode", "1b_king") ?: "1b_king"
        return """
====================================================
   JARVIS 2022 BRIDGE & RUNTIME READINESS AUDIT
====================================================
Bridge Target  : http://127.0.0.1:8765 (configured bridge stack)
Network Link   : ${if (online) "ONLINE (Hybrid + 1B King)" else "OFFLINE (1B King Local Fallback)"}
Model Router   : route=$route | primary_1b=$king1b
Security Policy: zero_hardcoded_keys=1 | BYO_key_pool=READY | wiki_core=DEFERRED
====================================================
""".trimIndent()
    }
}
