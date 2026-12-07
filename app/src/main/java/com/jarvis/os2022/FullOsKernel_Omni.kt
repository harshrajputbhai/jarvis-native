package com.jarvis.os2022

import android.content.Context
import java.io.File

object FullOsKernelOmni {
    private fun ingestDir(ctx: Context): File {
        val d = File(PowerOsEngine.localWorkspaceDir(ctx), "omni_ingest")
        if (!d.exists()) d.mkdirs()
        return d
    }

    fun ingestAppend(ctx: Context, slot: String, data: String): String {
        val cap = FullOsKernel.getSubsystemCap(ctx, "storage")
        if (cap == 0) return "[Ingest Gated] storage authority is 0/100."
        val s = slot.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifEmpty { "omni_main" }
        if (data.isEmpty()) return "Usage: ingest <slot> <payload_or_notes>"
        val f = File(ingestDir(ctx), "$s.log")
        f.appendText(data + "\n", Charsets.UTF_8)
        return "[Omni Ingested @ storage=$cap/100] slot=$s | total_bytes=${f.length()}"
    }

    fun ingestShow(ctx: Context, slot: String): String {
        val s = slot.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifEmpty { "omni_main" }
        val f = File(ingestDir(ctx), "$s.log")
        if (!f.exists()) return "[Omni Slot '$s'] Empty / not created yet."
        val lines = runCatching { f.readLines() }.getOrDefault(emptyList())
        return "[Omni Slot '$s' (${lines.size} lines, ${f.length()} B)]\n" + lines.takeLast(20).joinToString("\n")
    }

    fun ingestList(ctx: Context): String {
        val files = ingestDir(ctx).listFiles()?.filter { it.isFile }?.sortedBy { it.name } ?: emptyList()
        if (files.isEmpty()) return "[Omni Ingest Slots] None yet (use: ingest <slot> <text>)."
        val sumB = files.sumOf { it.length() }
        return "[Omni Ingest Slots (${files.size}, ${sumB} B)]\n" + files.joinToString("\n") { "${it.name} (${it.length()} B)" }
    }

    fun osCapacity(ctx: Context): String {
        val ws = PowerOsEngine.localWorkspaceDir(ctx)
        val totalFiles = ws.walkTopDown().filter { it.isFile }.count()
        val totalBytes = ws.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return "[JARVIS 2022 Capacity & Scale Report]\n" +
            "${PowerOsEngine.deepTelemetry(ctx)}\n" +
            "WorkspaceFiles=$totalFiles | WorkspaceBytes=$totalBytes | UnlimitedVols=READY | Shards=READY"
    }
}
