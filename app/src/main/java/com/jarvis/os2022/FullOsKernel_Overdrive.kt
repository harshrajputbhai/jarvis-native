package com.jarvis.os2022

import android.content.Context
import java.io.File

object FullOsKernelOverdrive {
    private fun studioDir(ctx: Context): File {
        val d = File(PowerOsEngine.localWorkspaceDir(ctx), "code_studio")
        if (!d.exists()) d.mkdirs()
        return d
    }

    fun codeWrite(ctx: Context, relName: String, content: String): String {
        val name = relName.trim().removePrefix("/")
        if (name.isEmpty()) return "Usage: code write <filename> | <content>"
        val f = File(studioDir(ctx), name)
        f.parentFile?.mkdirs()
        f.writeText(content + "\n", Charsets.UTF_8)
        return "[Code Studio Saved] ${f.name} (${f.length()} bytes) -> ${f.absolutePath}"
    }

    fun codeRead(ctx: Context, relName: String): String {
        val name = relName.trim().removePrefix("/")
        if (name.isEmpty()) return "Usage: code read <filename>"
        val f = File(studioDir(ctx), name)
        if (!f.exists() || !f.isFile) return "[Code Studio] File not found: $name"
        val txt = runCatching { f.readText(Charsets.UTF_8) }.getOrDefault("")
        return "[Code Studio: ${f.name} (${f.length()} B)]\n${txt.take(3000)}"
    }

    fun codeList(ctx: Context): String {
        val files = studioDir(ctx).walkTopDown().filter { it.isFile }.toList().sortedBy { it.name }
        if (files.isEmpty()) return "[Code Studio] Empty (use: code write <file> | <content>)."
        return "[Code Studio Files (${files.size})]\n" + files.joinToString("\n") { "${it.name} (${it.length()} B)" }
    }

    fun codeGrep(ctx: Context, pattern: String): String {
        val pat = pattern.trim().lowercase()
        if (pat.isEmpty()) return "Usage: code grep <keyword>"
        val ws = PowerOsEngine.localWorkspaceDir(ctx)
        val matches = mutableListOf<String>()
        ws.walkTopDown().filter { it.isFile && it.length() in 1L..262144L }.take(300).forEach { f ->
            val lines = runCatching { f.readLines() }.getOrDefault(emptyList())
            lines.forEachIndexed { idx, line ->
                if (line.lowercase().contains(pat) && matches.size < 40) {
                    matches.add("${f.relativeTo(ws).path}:${idx + 1}: ${line.trim().take(120)}")
                }
            }
        }
        if (matches.isEmpty()) return "[Code Grep '$pattern'] 0 matches across workspace."
        return "[Code Grep '$pattern' (${matches.size} hits)]\n" + matches.joinToString("\n")
    }

    fun osLedger(ctx: Context): String {
        val atomsCount = ctx.getSharedPreferences("jarvis_2022_open_atoms", Context.MODE_PRIVATE).all.size
        val macrosCount = ctx.getSharedPreferences("jarvis_2022_named_macros", Context.MODE_PRIVATE).all.size
        val endpointsCount = ctx.getSharedPreferences("jarvis_2022_dynamic_endpoints", Context.MODE_PRIVATE).all.size
        val feedsCount = ctx.getSharedPreferences("jarvis_2022_live_feeds", Context.MODE_PRIVATE).all.size
        val studioFiles = studioDir(ctx).walkTopDown().filter { it.isFile }.count()
        return """
====================================================
     JARVIS 2022 FULL-OS CAPABILITY LEDGER
====================================================
1B King Brain   : PRIMARY SOVEREIGN (offline & online | 0 hardcoded keys | BYO pool)
Environments    : NON_ROOT | ROOT | PC (Dynamic Gate + 0..100 Authority Scaling)
Data & Storage  : SQLite FTS4 Kernel + WAL Journal + 20GB-30GB+ Byte-Slice + Omni Ingest
Wiki & System   : Wiki Drive Pack + Instant Alert | Quick Settings Tile | Global Share | Shortcuts
Live Counts     : micro_atoms=$atomsCount | macros=$macrosCount | endpoints=$endpointsCount | feeds=$feedsCount | studio_files=$studioFiles
Stability/UI    : SmoothCore Async Pool + Crash Shield (caught=${FullOsKernelStability.uncaughtCount})
====================================================
""".trimIndent()
    }

    fun runOverdrive(ctx: Context): String {
        val bp = FullOsKernelDbKernel.runBlueprint(ctx, "titan")
        val radar = FullOsKernelStarkRadar.radarScan(ctx)
        return "[SOVEREIGN OVERDRIVE ENGAGED]\n$bp\n$radar"
    }
}
