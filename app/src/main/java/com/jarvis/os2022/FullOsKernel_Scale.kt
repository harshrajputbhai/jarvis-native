package com.jarvis.os2022

import android.content.Context

object FullOsKernelScale {
    private const val JOB_PREF = "jarvis_2022_job_ledger"

    fun jobAdd(ctx: Context, title: String, spec: String): String {
        val t = title.trim()
        val s = spec.trim()
        if (t.isEmpty() || s.isEmpty()) return "Usage: job add <job_name> <command_or_note>"
        val sp = ctx.getSharedPreferences(JOB_PREF, Context.MODE_PRIVATE)
        val n = sp.getInt("count", 0) + 1
        sp.edit().putInt("count", n).putString("job_$n", "$t :: $s").apply()
        return "[Job Ledger #$n] $t :: $s"
    }

    fun jobList(ctx: Context): String {
        val sp = ctx.getSharedPreferences(JOB_PREF, Context.MODE_PRIVATE)
        val rows = sp.all.entries
            .filter { it.key.startsWith("job_") }
            .sortedBy { it.key.removePrefix("job_").toIntOrNull() ?: 999999 }
            .map { "${it.key} -> ${it.value}" }
        if (rows.isEmpty()) return "[Job Ledger] Empty."
        return "[Job Ledger (${rows.size})]\n" + rows.joinToString("\n")
    }

    fun tuneProfile(ctx: Context, profile: String): String {
        return when (profile.trim().lowercase()) {
            "max_os" -> {
                FullOsKernel.setMasterPower(ctx, 100)
                listOf("ai", "automation", "storage", "osint", "env", "ui").forEach {
                    FullOsKernel.setSubsystemCap(ctx, it, 100)
                }
                AtomConfig.bulkSet(ctx, "hud.title=JARVIS 2022 • MAX OS 100 | ui.font_sp=14 | os.tier=BEAST_200K")
                "[Tune: max_os] All subsystems 100/100 + MAX OS HUD engaged."
            }
            "low_batt" -> {
                FullOsKernel.setMasterPower(ctx, 60)
                FullOsKernel.setSubsystemCap(ctx, "ui", 50)
                AtomConfig.bulkSet(ctx, "hud.title=JARVIS 2022 • ECO BATTERY | ui.font_sp=13 | os.tier=ECO")
                "[Tune: low_batt] Power=60/100 | ui=50/100 | ECO mode active."
            }
            "study_focus" -> {
                FullOsKernel.setMasterPower(ctx, 85)
                FullOsKernel.setSubsystemCap(ctx, "storage", 100)
                AtomConfig.bulkSet(ctx, "hud.title=JARVIS 2022 • DEEP STUDY | ui.font_sp=15 | os.tier=STUDY")
                "[Tune: study_focus] Power=85/100 | storage=100/100 | Deep study HUD active."
            }
            "osint_deep" -> {
                FullOsKernel.setMasterPower(ctx, 95)
                FullOsKernel.setSubsystemCap(ctx, "osint", 100)
                AtomConfig.bulkSet(ctx, "hud.title=JARVIS 2022 • OSINT MATRIX | ui.font_sp=13 | os.tier=OSINT")
                "[Tune: osint_deep] Power=95/100 | osint=100/100 | OSINT matrix active."
            }
            else -> "Usage: tune profile <max_os|low_batt|study_focus|osint_deep>"
        }
    }
}

object FullOsKernelHyper {
    fun osHeal(ctx: android.content.Context): String {
        PowerOsEngine.localWorkspaceDir(ctx)
        PowerOsEngine.volumeDir(ctx)
        val idxReport = FullOsKernelDaemon.packIndex(ctx)
        val auditReport = FullOsKernel.secAudit(ctx)
        val capReport = FullOsKernel.capReport(ctx)
        return "[JARVIS 2022 OS Self-Heal Complete]\n$capReport\n$idxReport\n$auditReport"
    }

    fun snapDiff(ctx: android.content.Context, a: String, b: String): String {
        val sp = ctx.getSharedPreferences("jarvis_2022_os_snapshots", android.content.Context.MODE_PRIVATE)
        val va = sp.getString(a.trim(), null) ?: return "[Snap Diff] Snapshot '$a' not found."
        val vb = sp.getString(b.trim(), null) ?: return "[Snap Diff] Snapshot '$b' not found."
        val mapA = va.split("|").mapNotNull {
            val i = it.indexOf('='); if (i > 0) it.substring(0, i) to it.substring(i + 1) else null
        }.toMap()
        val mapB = vb.split("|").mapNotNull {
            val i = it.indexOf('='); if (i > 0) it.substring(0, i) to it.substring(i + 1) else null
        }.toMap()
        val keys = (mapA.keys + mapB.keys).toSortedSet()
        val diffs = keys.mapNotNull { k ->
            val x = mapA[k] ?: "<none>"
            val y = mapB[k] ?: "<none>"
            if (x != y) "$k: '$x' -> '$y'" else null
        }
        return if (diffs.isEmpty()) "[Snap Diff '$a' vs '$b'] Identical state."
        else "[Snap Diff '$a' vs '$b']\n" + diffs.joinToString("\n")
    }
}
