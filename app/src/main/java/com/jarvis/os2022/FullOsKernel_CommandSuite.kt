package com.jarvis.os2022

import android.content.Context

object FullOsKernel_CommandSuite {
    private const val ALIAS_PREF = "jarvis_2022_cmd_aliases"

    private val knownCommands: List<Pair<String, String>> = listOf(
        "king crown <pc|root|non_root|auto>" to "Engage 1B King + 0..100 authority & env matrix",
        "king1b status|model <m>|param <k=v>" to "Inspect, hot-swap or tune 1B model with zero data loss",
        "immortal remember <t> | <f>" to "Lock multi-year memory across models & time",
        "immortal recall [q]" to "Recall preserved immortal memories",
        "immortal shield" to "Inspect self-healing & memory protection shield",
        "heal full | heal atom <k> | heal file <p>" to "Needle-level self-repair across OS, atoms & files",
        "watch pulse" to "Run full self-heal + FTS workspace sync + OS fingerprint",
        "history list | replay <n>" to "View & deterministically replay past commands",
        "os fingerprint | os ledger | os selftest" to "Inspect OS state digest, capability ledger & run self-tests",
        "os build_report | base status | flight tail" to "Inspect APK/base foundation & flight recorder log",
        "ecosystem status" to "6-pillar full ecosystem readiness audit",
        "vault lock|unlock|list" to "AES-256-GCM authenticated encrypted vault",
        "voice enroll|strict|auth|set_phrase|guard|verify" to "Owner voice/command protection & guest-assignment mode",
        "suit <mark42|stealth|overcharge|lab>" to "Switch Iron Man J.A.R.V.I.S. suit protocol",
        "arc route <subystem> <0..100>" to "Route 0..100 arc power allocation",
        "stark sweep | protocol <name>" to "Full tactical sweep or autonomous protocol sequence",
        "radar scan | jarvis brief" to "Live tactical sensor/battery radar & spoken briefing",
        "vm create|switch|list|exec" to "Isolated virtual OS guest spaces",
        "feed set|get|list" to "Hot-swappable live feeds/URLs (never stale)",
        "model route|status" to "Route between 1B King, Ollama & custom endpoints",
        "job add|list|run_next" to "Persistent task queue & sequential runner",
        "db put|search|sync|stats" to "Native SQLite FTS4 full-text search kernel",
        "code write|read|list|grep" to "In-app code & workspace search studio",
        "wiki drive|set_dir|alert|check|update" to "Wiki Drive pack, instant update alert & sync",
        "env detect | env tier | env gate <feat>" to "Environment detection & PC/ROOT/NON_ROOT feature gates",
        "ui smooth | term clear" to "Play-Store-grade smoothness telemetry & instant log clear",
        "alias add <s=cmd>|list|del <s>" to "Create fast custom command shortcuts"
    )

    fun aliasAdd(ctx: Context, shortName: String, fullCmd: String): String {
        val s = shortName.trim().lowercase()
        val f = fullCmd.trim()
        if (s.isEmpty() || f.isEmpty()) return "Usage: alias add <short>=<full_command>"
        ctx.getSharedPreferences(ALIAS_PREF, Context.MODE_PRIVATE).edit().putString(s, f).apply()
        return "[Alias Bound] '$s' => '$f'"
    }

    fun aliasDel(ctx: Context, shortName: String): String {
        val s = shortName.trim().lowercase()
        ctx.getSharedPreferences(ALIAS_PREF, Context.MODE_PRIVATE).edit().remove(s).apply()
        return "[Alias Removed] '$s'"
    }

    fun aliasList(ctx: Context): String {
        val map = ctx.getSharedPreferences(ALIAS_PREF, Context.MODE_PRIVATE).all
        if (map.isEmpty()) return "[Aliases] None set (use: alias add <short>=<full_command>)."
        return "[Aliases (${map.size})]\n" + map.entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "${it.key} => ${it.value}" }
    }

    fun resolveAlias(ctx: Context, rawCmd: String): String {
        val trimmed = rawCmd.trim()
        if (trimmed.isEmpty()) return trimmed
        val firstToken = trimmed.substringBefore(" ").lowercase()
        val rest = if (trimmed.contains(" ")) trimmed.substringAfter(" ") else ""
        val mapped = ctx.getSharedPreferences(ALIAS_PREF, Context.MODE_PRIVATE).getString(firstToken, null)
            ?: return rawCmd
        return if (rest.isNotBlank()) "$mapped $rest" else mapped
    }

    fun searchCommands(keyword: String): String {
        val kw = keyword.trim().lowercase()
        if (kw.isEmpty()) return "Usage: cmd search <keyword>"
        val hits = knownCommands.filter { it.first.lowercase().contains(kw) || it.second.lowercase().contains(kw) }
        if (hits.isEmpty()) return "[Command Search '$kw'] 0 matches."
        return "[Command Search '$kw' (${hits.size}/${knownCommands.size} cataloged)]\n" +
            hits.joinToString("\n") { "• ${it.first} — ${it.second}" }
    }

    fun commandCount(): String =
        "[JARVIS 2022 Command Suite] cataloged_command_groups=${knownCommands.size} | alias_engine=ACTIVE"
}
