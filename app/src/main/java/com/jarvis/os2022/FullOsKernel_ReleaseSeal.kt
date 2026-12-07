package com.jarvis.os2022

import android.content.Context

object FullOsKernel_ReleaseSeal {
    private val sessionStartMs: Long = System.currentTimeMillis()
    @Volatile var commandsExecuted: Int = 0
    @Volatile var releaseSealed: Boolean = false

    fun markExecuted() {
        commandsExecuted += 1
    }

    fun atomValidate(ctx: Context): String {
        val required = mapOf(
            "king.1b.model" to "llama3.2:1b",
            "king.1b.priority" to "PRIMARY",
            "ui.shell" to "STARK_HUD",
            "ui.accent" to "#00F0FF"
        )
        var fixed = 0
        val lines = mutableListOf<String>()
        for ((k, fallback) in required) {
            val cur = AtomConfig.getAtom(ctx, k, "")
            if (cur.isBlank()) {
                AtomConfig.setAtom(ctx, k, fallback)
                fixed++
                lines.add("[FIXED] $k -> '$fallback'")
            } else {
                lines.add("[OK]    $k = '$cur'")
            }
        }
        return "[Atom Validator] checked=${required.size} | repaired=$fixed\n" + lines.joinToString("\n")
    }

    fun planCommand(ctx: Context, rawCmd: String): String {
        val c = rawCmd.trim()
        if (c.isEmpty()) return "Usage: plan <command>"
        val low = c.lowercase()
        val env = EnvMatrixEngine.activeEnv(ctx)
        val pwr = FullOsKernel.getMasterPower(ctx)
        val king1b = AtomConfig.getAtom(ctx, "king.1b.model", "llama3.2:1b")
        val domain = when {
            low.startsWith("king") || low.startsWith("model") -> "Sovereign AI / 1B King ($king1b)"
            low.startsWith("vault") || low.startsWith("voice") || low.startsWith("sec ") -> "Security / Vault / Owner Guard"
            low.startsWith("suit") || low.startsWith("arc ") || low.startsWith("protocol") || low.startsWith("stark ") || low.startsWith("hud ") -> "Iron Man J.A.R.V.I.S. Shell & Protocols"
            low.startsWith("db ") || low.startsWith("wiki ") || low.startsWith("os export_bundle") || low.startsWith("os import_bundle") -> "Storage / SQLite FTS4 / Wiki Drive / Bundle"
            low.startsWith("pipeline ") || low.startsWith("chain ") || low.startsWith("job ") || low.startsWith("cron ") || low.startsWith("rule ") || low.startsWith("retry ") -> "Automation / Orchestration Engine"
            else -> "Core OS Kernel ($env | power=$pwr/100)"
        }
        return """
[Command Execution Plan]
Command : $c
Domain  : $domain
Context : env=$env | power=$pwr/100 | 1B_king=$king1b | zero_hardcoded_keys=1
Result  : Ready to execute without side-effect until run directly.
""".trimIndent()
    }

    fun sessionUptime(ctx: Context): String {
        val elapsedSec = ((System.currentTimeMillis() - sessionStartMs) / 1000L).coerceAtLeast(0L)
        return """
====================================================
   JARVIS 2022 SESSION & RUNTIME TELEMETRY LEDGER
====================================================
Session Uptime : ${elapsedSec}s
Commands Run   : $commandsExecuted
1B King Brain  : ${AtomConfig.getAtom(ctx, "king.1b.model", "llama3.2:1b")} PRIMARY (0 hardcoded keys)
Env & Power    : ${EnvMatrixEngine.activeEnv(ctx)} | master=${FullOsKernel.getMasterPower(ctx)}/100
Release Sealed : $releaseSealed
====================================================
""".trimIndent()
    }

    fun sealRelease(ctx: Context): String {
        val valReport = atomValidate(ctx)
        val fp = FullOsKernel_SovereignPulse.osFingerprint(ctx)
        val wal = FullOsKernelDenseCore.walAppend(ctx, "JARVIS_2022_RELEASE_SEAL_ARMED")
        releaseSealed = true
        return """
====================================================
   JARVIS 2022 RELEASE READINESS SEAL: ARMED
====================================================
$fp
$valReport
$wal
Next Step: Build fresh APK via GitHub Actions, install on device & run 'os max_ready'.
====================================================
""".trimIndent()
    }
}
