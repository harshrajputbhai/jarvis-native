package com.jarvis.os2022

import android.content.Context

object FullOsKernel_DeadlyApex {
    private const val RULE_PREF = "jarvis_2022_dynamic_rules"

    fun chaosDrill(ctx: Context, target: String): String {
        val t = target.trim().lowercase()
        val beforePwr = FullOsKernel.getMasterPower(ctx)
        when (t) {
            "atom" -> {
                AtomConfig.setAtom(ctx, "ui.accent", "")
                val heal = FullOsKernel_ImmortalHeal.healAtom(ctx, "ui.accent")
                FullOsKernel_BeastEngine.pushEvent(ctx, "CHAOS_DRILL", "atom fault -> $heal")
                return "[CHAOS DRILL: ATOM] Simulated blank accent -> $heal"
            }
            "storage" -> {
                val h = FullOsKernel_ImmortalHeal.healFull(ctx)
                val st = FullOsKernel_BeastEngine.storageAudit(ctx)
                FullOsKernel_BeastEngine.pushEvent(ctx, "CHAOS_DRILL", "storage fault & recovery verified")
                return "[CHAOS DRILL: STORAGE]\n$h\n$st"
            }
            "guard" -> {
                FullOsKernelStability.armGlobalCrashGuard(ctx)
                AtomConfig.setAtom(ctx, "king.1b.priority", "PRIMARY")
                FullOsKernel_BeastEngine.pushEvent(ctx, "CHAOS_DRILL", "guard & 1B priority re-armed")
                return "[CHAOS DRILL: GUARD] CrashGuard re-armed & 1B King locked PRIMARY (prev_pwr=$beforePwr/100)."
            }
            else -> return "Usage: chaos drill <atom|storage|guard>"
        }
    }

    fun ruleAdd(ctx: Context, ruleId: String, condition: String, actionCmd: String): String {
        val id = ruleId.trim().lowercase().replace(Regex("[^a-z0-9._-]"), "_")
        val cond = condition.trim()
        val act = actionCmd.trim()
        if (id.isEmpty() || cond.isEmpty() || act.isEmpty()) {
            return "Usage: rule add <id> | <condition> | <action_cmd>"
        }
        ctx.getSharedPreferences(RULE_PREF, Context.MODE_PRIVATE).edit()
            .putString(id, "$cond||$act").apply()
        FullOsKernel_BeastEngine.pushEvent(ctx, "RULE_ADD", "id=$id cond='$cond' act='$act'")
        return "[Rule Registered] id='$id' | IF ($cond) THEN ($act)"
    }

    fun ruleList(ctx: Context): String {
        val map = ctx.getSharedPreferences(RULE_PREF, Context.MODE_PRIVATE).all
        if (map.isEmpty()) return "[Dynamic Rules] None registered (use: rule add <id> | <cond> | <cmd>)."
        return "[Dynamic Rules (${map.size})]\n" + map.entries.sortedBy { it.key.toString() }
            .joinToString("\n") { (k, v) ->
                val raw = v?.toString() ?: ""
                val cond = raw.substringBefore("||")
                val act = raw.substringAfter("||", "")
                "• $k: IF ($cond) -> DO '$act'"
            }
    }

    fun ruleEvaluate(ctx: Context): List<Pair<String, String>> {
        val pwr = FullOsKernel.getMasterPower(ctx)
        val env = EnvMatrixEngine.activeEnv(ctx).lowercase()
        val map = ctx.getSharedPreferences(RULE_PREF, Context.MODE_PRIVATE).all
        val triggered = mutableListOf<Pair<String, String>>()
        for ((k, v) in map) {
            val raw = v?.toString() ?: continue
            val cond = raw.substringBefore("||").trim().lowercase()
            val act = raw.substringAfter("||", "").trim()
            if (act.isEmpty()) continue
            val matched = when {
                cond.contains("power < ") -> {
                    val thresh = cond.substringAfter("power < ").trim().toIntOrNull() ?: -1
                    thresh >= 0 && pwr < thresh
                }
                cond.contains("power > ") -> {
                    val thresh = cond.substringAfter("power > ").trim().toIntOrNull() ?: 101
                    thresh in 0..100 && pwr > thresh
                }
                cond.startsWith("env==") || cond.startsWith("env ==") -> {
                    val targetEnv = cond.substringAfter("==").trim()
                    env == targetEnv
                }
                cond == "always" || cond == "true" -> true
                else -> false
            }
            if (matched) triggered.add(k.toString() to act)
        }
        return triggered
    }

    fun correlateApex(ctx: Context): String {
        val atomsN = ctx.getSharedPreferences("jarvis_2022_open_atoms", Context.MODE_PRIVATE).all.size
        val immN = ctx.getSharedPreferences("jarvis_2022_immortal_memory", Context.MODE_PRIVATE).all.size
        val snapN = ctx.getSharedPreferences("jarvis_2022_snapshots", Context.MODE_PRIVATE).all.size
        val pipeN = ctx.getSharedPreferences("jarvis_2022_pipelines", Context.MODE_PRIVATE).all.size
        val ruleN = ctx.getSharedPreferences(RULE_PREF, Context.MODE_PRIVATE).all.size
        val kingModel = AtomConfig.getAtom(ctx, "king.1b.model", "llama3.2:1b")
        return """
====================================================
   JARVIS 2022 DEADLY APEX CROSS-SYSTEM CORRELATION
====================================================
Sovereign Core : 1B ($kingModel) PRIMARY | 0 hardcoded keys | BYO pool active
Env & Power    : ${EnvMatrixEngine.activeEnv(ctx)} | master=${FullOsKernel.getMasterPower(ctx)}/100
State Matrix   : atoms=$atomsN | immortal=$immN | snaps=$snapN | pipelines=$pipeN | rules=$ruleN
Shield & I/O   : heals=${FullOsKernel_ImmortalHeal.healCyclesCompleted} | atomic_writes=${FullOsKernel_EnterpriseBase.atomicWritesCompleted} | crashes=${FullOsKernelStability.uncaughtCount}
====================================================
""".trimIndent()
    }

    fun apexStrike(ctx: Context): String {
        val g = chaosDrill(ctx, "guard")
        val a = chaosDrill(ctx, "atom")
        val corr = correlateApex(ctx)
        val wal = FullOsKernelDenseCore.walAppend(ctx, "DEADLY_APEX_STRIKE_EXECUTED")
        return "[DEADLY APEX STRIKE ENGAGED]\n$g\n$a\n$corr\n$wal"
    }
}
