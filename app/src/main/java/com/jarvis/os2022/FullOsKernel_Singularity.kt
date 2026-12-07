package com.jarvis.os2022

import android.content.Context

object FullOsKernel_Singularity {
    private const val LOCK_PREF = "jarvis_2022_lockdown_state"

    fun driftScan(ctx: Context): String {
        val kingModel = AtomConfig.getAtom(ctx, "king.1b.model", "")
        val kingPrio = AtomConfig.getAtom(ctx, "king.1b.priority", "")
        val pwr = FullOsKernel.getMasterPower(ctx)
        val env = EnvMatrixEngine.activeEnv(ctx)

        val findings = mutableListOf<String>()
        if (kingModel.isBlank()) findings.add("DRIFT_ALERT: king.1b.model blank -> fallback llama3.2:1b")
        if (kingPrio != "PRIMARY") findings.add("DRIFT_WARN: king.1b.priority='$kingPrio' (expected PRIMARY)")
        if (pwr < 50) findings.add("DRIFT_WARN: master power low ($pwr/100) in env=$env")
        if (findings.isEmpty()) findings.add("ZERO_DRIFT: 1B King, 0..100 authority & core atoms aligned.")

        return "[Drift Scan | env=$env | pwr=$pwr/100]\n" + findings.joinToString("\n")
    }

    fun lockdownArm(ctx: Context): String {
        val strictMsg = FullOsKernel_IronManMax.voiceStrictMode(ctx, "on")
        AtomConfig.setAtom(ctx, "king.1b.priority", "PRIMARY")
        ctx.getSharedPreferences(LOCK_PREF, Context.MODE_PRIVATE).edit()
            .putString("armed", "1")
            .putLong("armed_at_ms", System.currentTimeMillis())
            .apply()
        val wal = FullOsKernelDenseCore.walAppend(ctx, "LOCKDOWN_PROTOCOL_ARMED")
        FullOsKernel_BeastEngine.pushEvent(ctx, "LOCKDOWN_ARM", "strict owner mode + 1B lock engaged")
        return "[LOCKDOWN PROTOCOL ARMED]\n$strictMsg\n$wal"
    }

    fun lockdownStatus(ctx: Context): String {
        val sp = ctx.getSharedPreferences(LOCK_PREF, Context.MODE_PRIVATE)
        val armed = sp.getString("armed", "0") == "1"
        val ts = sp.getLong("armed_at_ms", 0L)
        return "[Lockdown Status] armed=$armed | armed_at_ms=$ts"
    }

    fun singularityReport(ctx: Context): String {
        val atomsN = ctx.getSharedPreferences("jarvis_2022_open_atoms", Context.MODE_PRIVATE).all.size
        val immN = ctx.getSharedPreferences("jarvis_2022_immortal_memory", Context.MODE_PRIVATE).all.size
        val snapN = ctx.getSharedPreferences("jarvis_2022_snapshots", Context.MODE_PRIVATE).all.size
        val pipeN = ctx.getSharedPreferences("jarvis_2022_pipelines", Context.MODE_PRIVATE).all.size
        val ruleN = ctx.getSharedPreferences("jarvis_2022_dynamic_rules", Context.MODE_PRIVATE).all.size
        val drift = driftScan(ctx)
        return """
====================================================
   JARVIS 2022 APEX SINGULARITY BENCHMARK (STEP 87-90)
====================================================
Sovereign 1B   : ${AtomConfig.getAtom(ctx, "king.1b.model", "llama3.2:1b")} PRIMARY | 0 hardcoded keys | BYO pool
Env & Power    : ${EnvMatrixEngine.activeEnv(ctx)} | master=${FullOsKernel.getMasterPower(ctx)}/100
State Graph    : atoms=$atomsN | immortal=$immN | snaps=$snapN | pipes=$pipeN | rules=$ruleN
Kernel Counters: heals=${FullOsKernel_ImmortalHeal.healCyclesCompleted} | atomic_writes=${FullOsKernel_EnterpriseBase.atomicWritesCompleted} | cmds_run=${FullOsKernel_ReleaseSeal.commandsExecuted}
$drift
====================================================
""".trimIndent()
    }
}
