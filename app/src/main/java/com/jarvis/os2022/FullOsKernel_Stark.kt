package com.jarvis.os2022

import android.content.Context

object FullOsKernelStark {
    fun suitEngage(ctx: Context, protocol: String): String {
        return when (protocol.trim().lowercase()) {
            "mark42", "mk42" -> {
                FullOsKernel.setMasterPower(ctx, 100)
                AtomConfig.bulkSet(
                    ctx,
                    "hud.title=MARK XLII • AUTONOMOUS JARVIS OS | ui.accent=#FFD700 | ui.font_sp=14 | suit.mode=MARK_42"
                )
                OsPrefs.setAccent(ctx, "#FFD700")
                "[MARK XLII PROTOCOL ONLINE] Gold-Titanium HUD armed | Master=100/100 | 1B King ready."
            }
            "stealth", "ghost" -> {
                FullOsKernel.setMasterPower(ctx, 80)
                FullOsKernel.setSubsystemCap(ctx, "ui", 40)
                AtomConfig.bulkSet(
                    ctx,
                    "hud.title=STEALTH PROTOCOL • LOW-SIGNATURE HUD | ui.accent=#00FF88 | ui.font_sp=13 | suit.mode=STEALTH"
                )
                OsPrefs.setAccent(ctx, "#00FF88")
                "[STEALTH PROTOCOL ONLINE] Low-signature green HUD | ui=40/100 | Silent operation."
            }
            "overcharge", "overload" -> {
                FullOsKernel.setMasterPower(ctx, 100)
                listOf("ai", "automation", "storage", "osint", "env", "ui").forEach {
                    FullOsKernel.setSubsystemCap(ctx, it, 100)
                }
                AtomConfig.bulkSet(
                    ctx,
                    "hud.title=OVERCHARGE CORE • UNLIMITED JARVIS BEAST | ui.accent=#00F0FF | ui.font_sp=14 | suit.mode=OVERCHARGE"
                )
                OsPrefs.setAccent(ctx, "#00F0FF")
                "[OVERCHARGE PROTOCOL ENGAGED] All subsystems 100/100 | Cyan Arc HUD overloaded."
            }
            "lab", "diagnostics" -> {
                FullOsKernel.setMasterPower(ctx, 90)
                FullOsKernel.setSubsystemCap(ctx, "osint", 100)
                AtomConfig.bulkSet(
                    ctx,
                    "hud.title=STARK LAB • FORENSICS & OSINT CORE | ui.accent=#FF3B30 | ui.font_sp=13 | suit.mode=LAB"
                )
                OsPrefs.setAccent(ctx, "#FF3B30")
                "[STARK LAB PROTOCOL ONLINE] OSINT=100/100 | Crimson HUD armed."
            }
            else -> "Usage: suit <mark42|stealth|overcharge|lab>"
        }
    }

    fun arcStatus(ctx: Context): String {
        val master = FullOsKernel.getMasterPower(ctx)
        val env = EnvMatrixEngine.activeEnv(ctx)
        val suit = AtomConfig.getAtom(ctx, "suit.mode", "STANDARD")
        return "[ARC REACTOR TELEMETRY]\nOutput=$master% | Env=$env | SuitProtocol=$suit | ${PowerOsEngine.systemStats()}"
    }

    fun arcRoute(ctx: Context, target: String, level: Int): String {
        val sub = target.trim().lowercase()
        val v = level.coerceIn(0, 100)
        if (sub.isEmpty()) return "Usage: arc route <ai|automation|storage|osint|env|ui> <0..100>"
        val capMsg = FullOsKernel.setSubsystemCap(ctx, sub, v)
        return "[ARC POWER ROUTED] $capMsg"
    }

    fun jarvisDirective(ctx: Context, directive: String): String {
        val d = directive.trim()
        if (d.isEmpty()) return "Usage: jarvis <directive>"
        val pwr = FullOsKernel.getMasterPower(ctx)
        val suit = AtomConfig.getAtom(ctx, "suit.mode", "STANDARD")
        val kb = PowerOsEngine.offlineKbAsk(ctx, d)
        return """
[JARVIS DIRECTIVE ACK • Suit=$suit • Power=$pwr/100]
Directive: $d
Local Memory & Pack Correlation:
$kb
""".trimIndent()
    }
}
