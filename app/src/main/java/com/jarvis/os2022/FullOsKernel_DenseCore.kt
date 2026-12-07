package com.jarvis.os2022

import android.content.Context
import java.io.File

object FullOsKernelDenseCore {
    private fun walFile(ctx: Context): File {
        val f = File(PowerOsEngine.localWorkspaceDir(ctx), "jarvis_2022_os_wal.log")
        if (!f.parentFile!!.exists()) f.parentFile!!.mkdirs()
        return f
    }

    fun walAppend(ctx: Context, entry: String): String {
        val clean = entry.trim()
        if (clean.isEmpty()) return "Usage: wal append <command_or_state_event>"
        val f = walFile(ctx)
        val seq = if (f.exists()) runCatching { f.readLines().size }.getOrDefault(0) + 1 else 1
        val digest = FullOsKernel.sha256Hex("$seq|$clean").take(16)
        val line = "SEQ=$seq | SHA256_16=$digest | $clean"
        f.appendText(line + "\n", Charsets.UTF_8)
        return "[OS WAL #$seq] hash=$digest | bytes=${f.length()}"
    }

    fun walTail(ctx: Context, maxLines: Int = 25): String {
        val f = walFile(ctx)
        if (!f.exists()) return "[OS WAL] Empty."
        val n = maxLines.coerceIn(1, 100)
        val lines = runCatching { f.readLines() }.getOrDefault(emptyList())
        return "[OS WAL Tail (${lines.takeLast(n).size}/${lines.size} total, ${f.length()} B)]\n" +
            lines.takeLast(n).joinToString("\n")
    }

    fun atomCount(ctx: Context, prefix: String = ""): String {
        val pfx = prefix.trim().lowercase()
        val sp = ctx.getSharedPreferences("jarvis_2022_open_atoms", Context.MODE_PRIVATE)
        val count = sp.all.keys.count { k ->
            val ks = k.toString().lowercase()
            pfx.isEmpty() || ks.startsWith(pfx) || ks.contains(pfx)
        }
        return "[Micro-Atom Count${if (pfx.isNotEmpty()) " filter='$pfx'" else ""}] $count atoms"
    }

    fun atomQuery(ctx: Context, pattern: String): String {
        val pat = pattern.trim().lowercase()
        if (pat.isEmpty()) return "Usage: atom query <substring_or_prefix>"
        val sp = ctx.getSharedPreferences("jarvis_2022_open_atoms", Context.MODE_PRIVATE)
        val hits = sp.all.entries
            .map { it.key.toString() to (it.value?.toString() ?: "") }
            .filter { it.first.lowercase().contains(pat) || it.second.lowercase().contains(pat) }
            .sortedBy { it.first }
        if (hits.isEmpty()) return "[Atom Query '$pat'] 0 matches."
        return "[Atom Query '$pat' (${hits.size} hits)]\n" +
            hits.take(60).joinToString("\n") { "${it.first}=${it.second}" }
    }

    fun osMatrix(ctx: Context): String {
        val pwr = FullOsKernel.getMasterPower(ctx)
        val env = EnvMatrixEngine.activeEnv(ctx)
        val suit = AtomConfig.getAtom(ctx, "suit.mode", "STANDARD")
        val atomsN = ctx.getSharedPreferences("jarvis_2022_open_atoms", Context.MODE_PRIVATE).all.size
        val walBytes = walFile(ctx).let { if (it.exists()) it.length() else 0L }
        val daemonState = if (JarvisDaemonService.isRunning) "UP" else "STANDBY"
        return """
[JARVIS 2022 DENSE OS MATRIX]
KING_1B  : ACTIVE (llama3.2:1b offline/online | 0 hardcoded keys | BYO ready)
ENV_0_100: env=$env | master=$pwr/100 | suit=$suit | daemon=$daemonState
STORE_WAL: micro_atoms=$atomsN | wal_bytes=$walBytes | wiki=DEFERRED
SHIELD   : uncaught=${FullOsKernelStability.uncaughtCount} | cmds=${FullOsKernelRich.totalCommandsExecuted}
""".trimIndent()
    }
}
