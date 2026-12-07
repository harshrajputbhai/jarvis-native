package com.jarvis.os2022

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FullOsKernelImmortal1B {
    private const val KING_PREF = "jarvis_2022_king_1b_config"
    private const val IMMORTAL_PREF = "jarvis_2022_immortal_memory"

    private fun ensureKingDefaults(ctx: Context) {
        val sp = ctx.getSharedPreferences(KING_PREF, Context.MODE_PRIVATE)
        if (!sp.contains("model")) {
            sp.edit()
                .putString("model", "llama3.2:1b")
                .putString("role", "SOVEREIGN_1B_KING")
                .putString("ctx_window", "32768")
                .putString("temp", "0.3")
                .putString("memory_retention", "MULTI_YEAR_IMMORTAL_NO_WIPE")
                .apply()
        }
    }

    fun king1bStatus(ctx: Context): String {
        ensureKingDefaults(ctx)
        val map = ctx.getSharedPreferences(KING_PREF, Context.MODE_PRIVATE).all
        val memCount = ctx.getSharedPreferences(IMMORTAL_PREF, Context.MODE_PRIVATE).all.size
        return "=== JARVIS 2022 1B KING SOVEREIGN ENGINE ===\n" +
            map.entries.sortedBy { it.key.toString() }.joinToString("\n") { "${it.key} = ${it.value}" } +
            "\nimmortal_memories_preserved = $memCount | zero_hardcoded_keys = 1"
    }

    fun king1bSetModel(ctx: Context, newModel: String): String {
        ensureKingDefaults(ctx)
        val m = newModel.trim()
        if (m.isEmpty()) return "Usage: king1b model <model_name_e.g._llama3.2:1b>"
        val prev = ctx.getSharedPreferences(KING_PREF, Context.MODE_PRIVATE).getString("model", "llama3.2:1b")
        ctx.getSharedPreferences(KING_PREF, Context.MODE_PRIVATE).edit()
            .putString("model", m)
            .putString("previous_model", prev ?: "llama3.2:1b")
            .apply()
        AtomConfig.setAtom(ctx, "king.1b.model", m)
        FullOsKernelDenseCore.walAppend(ctx, "KING1B_HOTSWAP: $prev -> $m (0 data loss)")
        return "[1B King Hot-Swapped] $prev -> $m | Immortal memory & WAL preserved with ZERO data loss."
    }

    fun king1bSetParam(ctx: Context, key: String, value: String): String {
        ensureKingDefaults(ctx)
        val k = key.trim().lowercase()
        val v = value.trim()
        if (k.isEmpty() || v.isEmpty()) return "Usage: king1b param <key>=<value>"
        ctx.getSharedPreferences(KING_PREF, Context.MODE_PRIVATE).edit().putString(k, v).apply()
        AtomConfig.setAtom(ctx, "king.1b.$k", v)
        return "[1B King Limitless Param] king.1b.$k = $v"
    }

    fun rememberImmortal(ctx: Context, topic: String, fact: String): String {
        val t = topic.trim().ifEmpty { "general" }
        val f = fact.trim()
        if (f.isEmpty()) return "Usage: immortal remember <topic> | <fact_to_keep_forever>"
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val key = "mem_${System.currentTimeMillis()}_${FullOsKernel.sha256Hex("$t|$f").take(8)}"
        val entry = "[$ts] [$t] $f"
        ctx.getSharedPreferences(IMMORTAL_PREF, Context.MODE_PRIVATE).edit().putString(key, entry).apply()
        FullOsKernelDbKernel.dbPut(ctx, "immortal:$t", key, entry)
        FullOsKernelDenseCore.walAppend(ctx, "IMMORTAL_SAVE: $entry")
        val mirror = File(PowerOsEngine.localWorkspaceDir(ctx), "immortal_memory_vault.log")
        mirror.appendText(entry + "\n", Charsets.UTF_8)
        return "[Immortal Memory Locked] id=$key | saved to Prefs + SQLite FTS4 + WAL + Vault Log."
    }

    fun recallImmortal(ctx: Context, query: String): String {
        val q = query.trim().lowercase()
        val all = ctx.getSharedPreferences(IMMORTAL_PREF, Context.MODE_PRIVATE).all
            .map { it.key.toString() to (it.value?.toString() ?: "") }
            .filter { q.isEmpty() || it.second.lowercase().contains(q) }
            .sortedBy { it.first }
        if (all.isEmpty()) return "[Immortal Memory] No matching multi-year memories${if (q.isNotEmpty()) " for '$query'" else ""}."
        return "[Immortal Memory (${all.size} entries — survives model swaps & years)]\n" +
            all.takeLast(40).joinToString("\n") { "• ${it.second}" }
    }
}
