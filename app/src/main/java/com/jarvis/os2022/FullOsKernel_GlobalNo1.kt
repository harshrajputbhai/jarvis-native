package com.jarvis.os2022

import android.content.Context
import java.io.File

object FullOsKernel_GlobalNo1 {
    private const val MODEL_PREF = "jarvis_2022_model_router"
    private const val JOB_PREF = "jarvis_2022_job_queue"

    fun modelRouteSet(ctx: Context, routeMode: String, endpointOrTag: String = ""): String {
        val mode = routeMode.trim().lowercase()
        if (mode.isEmpty()) return "Usage: model route <1b_king|ollama|custom> [url_or_model]"
        val sp = ctx.getSharedPreferences(MODEL_PREF, Context.MODE_PRIVATE)
        val ed = sp.edit().putString("route_mode", mode)
        if (endpointOrTag.isNotBlank()) {
            ed.putString("target", endpointOrTag.trim())
            if (mode == "1b_king") {
                FullOsKernelImmortal1B.king1bSetModel(ctx, endpointOrTag.trim())
            } else {
                AtomConfig.setAtom(ctx, "model.route.target", endpointOrTag.trim())
            }
        }
        ed.apply()
        AtomConfig.setAtom(ctx, "model.route.mode", mode)
        return "[Model Router Updated] mode=$mode | target=${endpointOrTag.ifBlank { sp.getString("target", "llama3.2:1b") }} | 1B King & zero-key fallback active."
    }

    fun modelStatus(ctx: Context): String {
        val sp = ctx.getSharedPreferences(MODEL_PREF, Context.MODE_PRIVATE)
        val mode = sp.getString("route_mode", "1b_king") ?: "1b_king"
        val target = sp.getString("target", "llama3.2:1b") ?: "llama3.2:1b"
        val king1b = AtomConfig.getAtom(ctx, "king.1b.model", "llama3.2:1b")
        return """
=== JARVIS 2022 GLOBAL MODEL ROUTER ===
Active Route   : $mode (target=$target)
1B King Sovereign: $king1b (offline & online ready | 0 hardcoded keys | BYO pool ready)
Fallback Chain : Active Route -> 1B King -> Local SQLite FTS4/KB Offline Engine
""".trimIndent()
    }

    fun jobAdd(ctx: Context, name: String, cmd: String): String {
        val n = name.trim().ifEmpty { "job_${System.currentTimeMillis() % 10000}" }
        val c = cmd.trim()
        if (c.isEmpty()) return "Usage: job add <job_name> | <command>"
        val sp = ctx.getSharedPreferences(JOB_PREF, Context.MODE_PRIVATE)
        val seq = (sp.getInt("seq", 0) + 1)
        val key = "j_${"%04d".format(seq)}_$n"
        sp.edit().putInt("seq", seq).putString(key, "QUEUED|$c").apply()
        return "[Job Queued #$seq] key=$key | cmd=$c"
    }

    fun jobList(ctx: Context): String {
        val all = ctx.getSharedPreferences(JOB_PREF, Context.MODE_PRIVATE).all
            .filter { it.key.startsWith("j_") }
            .map { it.key to (it.value?.toString() ?: "") }
            .sortedBy { it.first }
        if (all.isEmpty()) return "[Job Queue] Empty (use: job add <name> | <cmd>)."
        return "[Job Queue (${all.size})]\n" + all.joinToString("\n") { (k, v) ->
            val st = v.substringBefore("|")
            val cm = v.substringAfter("|", "")
            "[$st] $k -> $cm"
        }
    }

    fun jobPopNext(ctx: Context): Pair<String, String>? {
        val sp = ctx.getSharedPreferences(JOB_PREF, Context.MODE_PRIVATE)
        val nextEntry = sp.all.entries
            .filter { it.key.startsWith("j_") && (it.value?.toString()?.startsWith("QUEUED|") == true) }
            .sortedBy { it.key }
            .firstOrNull() ?: return null
        val raw = nextEntry.value.toString()
        val cmd = raw.substringAfter("|", "")
        sp.edit().putString(nextEntry.key, "DONE|$cmd").apply()
        return nextEntry.key to cmd
    }

    fun runSelfTest(ctx: Context): String {
        val sb = StringBuilder("=== JARVIS 2022 AUTOMATED OS SELF-TEST ===\n")
        var pass = 0; var fail = 0

        fun check(label: String, ok: Boolean, detail: String) {
            if (ok) {
                pass++
                sb.append("[PASS] $label: $detail\n")
            } else {
                fail++
                sb.append("[FAIL] $label: $detail\n")
            }
        }

        AtomConfig.setAtom(ctx, "selftest.probe", "OK")
        check("Micro-Atom Engine", AtomConfig.getAtom(ctx, "selftest.probe", "") == "OK", "set/get verified")

        val ws = PowerOsEngine.localWorkspaceDir(ctx)
        if (!ws.exists()) ws.mkdirs()
        check("Workspace Storage", ws.exists() && ws.isDirectory, ws.absolutePath)

        val dbStats = runCatching { FullOsKernelDbKernel.dbStats(ctx) }.getOrDefault("")
        check("SQLite FTS4 Kernel", dbStats.isNotBlank(), dbStats.lineSequence().firstOrNull() ?: "ready")

        val walMsg = runCatching { FullOsKernelDenseCore.walAppend(ctx, "SELFTEST_PING") }.getOrDefault("")
        check("WAL Journal", walMsg.contains("OS WAL"), walMsg)

        val kingStatus = runCatching { FullOsKernelImmortal1B.king1bStatus(ctx) }.getOrDefault("")
        check("1B King & Zero Hardcoded Keys", kingStatus.contains("zero_hardcoded_keys = 1"), "llama3.2:1b sovereign")

        val pwr = runCatching { FullOsKernel.getMasterPower(ctx) }.getOrDefault(-1)
        check("0..100 Authority Matrix", pwr in 0..100, "master=$pwr/100 | env=${EnvMatrixEngine.activeEnv(ctx)}")

        sb.append("--------------------------------------------\nSummary: PASSED=$pass | FAILED=$fail\n")
        return sb.toString().trimEnd()
    }
}
