package com.jarvis.os2022

import android.content.Context

object FullOsKernel_SovereignPulse {
    private val historyBuf = ArrayDeque<String>(100)

    fun recordCmd(cmd: String) {
        val c = cmd.trim()
        if (c.isEmpty() || c.startsWith("history") || c.startsWith("replay ")) return
        if (historyBuf.size >= 100) historyBuf.removeFirst()
        historyBuf.addLast(c)
    }

    fun historyList(): String {
        if (historyBuf.isEmpty()) return "[Command History] Empty."
        return "[Command History (last ${historyBuf.size})]\n" +
            historyBuf.mapIndexed { idx, cmd -> "#${idx + 1}: $cmd" }.joinToString("\n")
    }

    fun getHistoryAt(index1Based: Int): String? {
        val i = index1Based - 1
        if (i < 0 || i >= historyBuf.size) return null
        return historyBuf.elementAt(i)
    }

    fun osFingerprint(ctx: Context): String {
        val atomsN = ctx.getSharedPreferences("jarvis_2022_open_atoms", Context.MODE_PRIVATE).all.size
        val immN = ctx.getSharedPreferences("jarvis_2022_immortal_memory", Context.MODE_PRIVATE).all.size
        val env = EnvMatrixEngine.activeEnv(ctx)
        val pwr = FullOsKernel.getMasterPower(ctx)
        val kingModel = AtomConfig.getAtom(ctx, "king.1b.model", "llama3.2:1b")
        val rawState = "$env|$pwr|$kingModel|$atomsN|$immN|${FullOsKernel_ImmortalHeal.healCyclesCompleted}"
        val digest = FullOsKernel.sha256Hex(rawState)
        return "[OS State Fingerprint] SHA256=$digest | env=$env | power=$pwr/100 | 1B=$kingModel | atoms=$atomsN | immortal=$immN"
    }

    fun watchPulse(ctx: Context): String {
        val h = FullOsKernel_ImmortalHeal.healFull(ctx)
        val sync = FullOsKernelDbKernel.dbSyncWorkspace(ctx)
        val fp = osFingerprint(ctx)
        return "=== JARVIS 2022 AUTONOMOUS WATCHDOG PULSE ===\n$h\n$sync\n$fp"
    }
}
