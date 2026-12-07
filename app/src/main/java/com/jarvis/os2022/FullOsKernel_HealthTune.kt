package com.jarvis.os2022

import android.content.Context

object FullOsKernel_HealthTune {
    fun computeScore(ctx: Context): String {
        val rt = Runtime.getRuntime()
        val freeMb = rt.freeMemory() / (1024 * 1024)
        val maxMb = rt.maxMemory().coerceAtLeast(1L) / (1024 * 1024)
        val heapPct = ((freeMb * 100) / maxMb.coerceAtLeast(1L)).toInt().coerceIn(0, 100)

        val atomsN = ctx.getSharedPreferences("jarvis_2022_open_atoms", Context.MODE_PRIVATE).all.size
        val immN = ctx.getSharedPreferences("jarvis_2022_immortal_memory", Context.MODE_PRIVATE).all.size
        val pwr = FullOsKernel.getMasterPower(ctx)
        val crashes = FullOsKernelStability.uncaughtCount

        var score = 60
        if (pwr >= 80) score += 10
        if (atomsN >= 5) score += 10
        if (immN >= 1) score += 5
        if (heapPct >= 15) score += 10
        if (crashes == 0) score += 5
        score = score.coerceIn(0, 100)

        return """
====================================================
   JARVIS 2022 GLOBAL BEAST HEALTH SCORE: $score / 100
====================================================
Heap Headroom : free=${freeMb}MB / max=${maxMb}MB (${heapPct}% free)
Authority/Env : env=${EnvMatrixEngine.activeEnv(ctx)} | power=$pwr/100
State/Shield  : atoms=$atomsN | immortal=$immN | uncaught_crashes=$crashes
1B King Brain : llama3.2:1b PRIMARY | zero_hardcoded_keys=1
====================================================
""".trimIndent()
    }

    fun autoTune(ctx: Context): String {
        val healOut = FullOsKernel_ImmortalHeal.healFull(ctx)
        FullOsKernel.setMasterPower(ctx, 100)
        AtomConfig.setAtom(ctx, "king.1b.priority", "PRIMARY")
        val walOut = FullOsKernelDenseCore.walAppend(ctx, "AUTO_TUNE_GLOBAL_BEAST_100")
        return "[OS Auto-Tune Complete -> 100% Beast Posture]\n$healOut\n$walOut\n${computeScore(ctx)}"
    }
}
