package com.jarvis.os2022

import android.content.Context
import java.io.File

object FullOsKernelBeastMax {
    private const val POLICY_PREF = "jarvis_2022_editable_policy"

    private fun ensureDefaults(ctx: Context) {
        val sp = ctx.getSharedPreferences(POLICY_PREF, Context.MODE_PRIVATE)
        if (!sp.contains("privacy")) {
            sp.edit()
                .putString("privacy", "User-owned local workspace & vault; zero hardcoded API keys; user-editable charter.")
                .putString("keys", "Zero hardcoded keys; BYO key pool active; 1B (llama3.2:1b) King offline/online ready.")
                .putString("scope", "Modules M01..M18 active across NON_ROOT, ROOT & PC (0..100); Wikipedia deferred for later.")
                .putString("authority", "Full 0..100 manual & subsystem authority controlled by user.")
                .apply()
        }
    }

    fun policySet(ctx: Context, section: String, text: String): String {
        ensureDefaults(ctx)
        val sec = section.trim().lowercase()
        val body = text.trim()
        if (sec.isEmpty() || body.isEmpty()) return "Usage: policy set <privacy|keys|scope|authority|custom> <text>"
        ctx.getSharedPreferences(POLICY_PREF, Context.MODE_PRIVATE).edit().putString(sec, body).apply()
        return "[Live OS Policy Updated] [$sec] -> $body"
    }

    fun policyShow(ctx: Context): String {
        ensureDefaults(ctx)
        val map = ctx.getSharedPreferences(POLICY_PREF, Context.MODE_PRIVATE).all
        return "=== JARVIS 2022 EDITABLE LIVE POLICY CHARTER ===\n" +
            map.entries.sortedBy { it.key.toString() }
                .joinToString("\n") { "[${it.key}] ${it.value}" }
    }

    fun policyExport(ctx: Context): String {
        val out = File(PowerOsEngine.localWorkspaceDir(ctx), "jarvis_2022_policy_charter.txt")
        out.writeText(policyShow(ctx) + "\n", Charsets.UTF_8)
        return "[Policy Charter Exported] ${out.absolutePath} (${out.length()} bytes)"
    }

    fun setBeastPower(ctx: Context, level: Int): String {
        val v = level.coerceIn(0, 100)
        FullOsKernel.setMasterPower(ctx, v)
        listOf("ai", "automation", "storage", "osint", "env", "ui").forEach {
            FullOsKernel.setSubsystemCap(ctx, it, v)
        }
        return "[BEAST 0..100 OVERRIDE] Master & all 6 subsystems set to $v/100."
    }

    fun humanIntentResolve(ctx: Context, rawIntent: String): String {
        val intent = rawIntent.trim()
        if (intent.isEmpty()) return "Usage: ask <what you want to do in natural language>"
        val low = intent.lowercase()
        val pwr = FullOsKernel.getMasterPower(ctx)
        val env = EnvMatrixEngine.activeEnv(ctx)
        val routeHint = when {
            low.contains("osint") || low.contains("trace") || low.contains("lookup") || low.contains("search") ->
                "osint offline $intent"
            low.contains("sec") || low.contains("audit") || low.contains("hash") || low.contains("safe") ->
                "sec audit"
            low.contains("pack") || low.contains("storage") || low.contains("20gb") || low.contains("30gb") || low.contains("size") ->
                "mega status"
            low.contains("power") || low.contains("100") || low.contains("beast") || low.contains("suit") ->
                "jarvis caps"
            else ->
                "1b:$intent"
        }
        val kbHit = PowerOsEngine.offlineKbAsk(ctx, intent)
        return """
[JARVIS HUMAN INTENT ENGINE • env=$env • power=$pwr/100 • 1B King=PRIMARY]
Intent: $intent
Recommended Command: $routeHint
Local Knowledge Match:
$kbHit
""".trimIndent()
    }

    fun beastDump(ctx: Context): String {
        return """
=== JARVIS 2022 BEAST FULL-SYSTEM DUMP ===
${setBeastPowerPreview(ctx)}
${EnvMatrixEngine.statusReport(ctx)}
${FullOsKernelDaemon.daemonStatus(ctx)}
${policyShow(ctx)}
""".trimIndent()
    }

    private fun setBeastPowerPreview(ctx: Context): String = FullOsKernel.capReport(ctx)
}

object FullOsKernelFinale {
    fun osFinale(ctx: Context): String {
        return """
====================================================
       JARVIS 2022 FULL OS — MASTER FINALE SEAL
====================================================
App Identity : JARVIS 2022 (Native Android + Bridge 127.0.0.1:8765)
1B King Brain: PRIMARY SOVEREIGN (offline/online ready, zero hardcoded keys, BYO pool enabled)
Environments : NON_ROOT | ROOT | PC (0..100 authority & per-subsystem caps)
Modules      : M01..M18 ACTIVE | Wikipedia: Deferred for later
Power/Scale  : Unlimited volumes/shards, byte-offset streaming, multi-slot ingest, snapshots, policy charter
Defense/OSINT: Offline/online OSINT, SHA-256, JWT/Base64/Hex, HTTP headers & DNS audit, crash shield
Daemon/Flow  : Foreground service, boot receiver, tasks, jobs, scripts, plugins, watchers, rules, aliases, pipes
STATUS       : LOCKED & READY
====================================================
""".trimIndent()
    }
}
