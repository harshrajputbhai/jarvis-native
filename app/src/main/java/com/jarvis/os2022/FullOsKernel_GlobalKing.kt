package com.jarvis.os2022

import android.content.Context
import java.io.File

object FullOsKernelGlobalKing {
    private val commandIndex: List<Pair<String, String>> = listOf(
        "1b King" to "1b:<prompt> | king 1b <goal> | king crown <pc|root|non_root|auto>",
        "0..100 & Beast" to "jarvis power <0..100> | jarvis cap <sub> <0..100> | beast <0..100> | suit <mark42|stealth|overcharge|lab> | arc status | arc route <sub> <0..100>",
        "Micro-Atoms" to "atom set k=v | atom bulk k1=v1|k2=v2 | atom tree [pfx] | atom clone <src> <dst> | atom query <pat> | atom count [pfx] | atom import <file> | atom export [file] | ui mode <pc|stark>",
        "20GB-30GB+ & Scale" to "mega status | mega slice <rel_file> <offset> <len> | ingest <slot> <data> | ingest list | ingest show <slot> | os capacity | vol create/info | shard plan",
        "EthSec & OSINT" to "ethsec headers <url> | ethsec dns <domain> | ethsec jwt <tok> | ethsec encode/decode b64 <txt> | ethsec hex <txt> | osint offline/online <tgt> | sec audit/hash/netinfo",
        "State, Flow & OS" to "os finale | os matrix | os beastdump | os pulse | os verify | os heal | os stability | os stats | os find <kw> | os bundle export/import [file] | wal append/tail | ckpt save/resume/list | bm add/get/list | pkg bootstrap/install/run/list | mod list/info/exec | omni <query> | ask <intent> | policy show/set/export | daemon start/stop/status | pc ping <ip> | net probe <host> [port] | clip push/pop/list | hw probe | sched run <n> <ms> <cmd> | pipe <op> <data> | snap diff <a> <b> | replay <n>"
    )

    fun kingCrown(ctx: Context, targetEnv: String): String {
        val norm = targetEnv.trim().uppercase()
        val mapped = when (norm) {
            "PC" -> "PC"
            "ROOT" -> "ROOT"
            "NON_ROOT", "NONROOT", "ANDROID" -> "NON_ROOT"
            "AUTO" -> "AUTO"
            else -> return "Usage: king crown <pc|root|non_root|auto>"
        }
        val envMsg = EnvMatrixEngine.setMode(ctx, mapped)
        FullOsKernel.setMasterPower(ctx, 100)
        listOf("ai", "automation", "storage", "osint", "env", "ui").forEach {
            FullOsKernel.setSubsystemCap(ctx, it, 100)
        }
        AtomConfig.bulkSet(ctx, "king.domain=$mapped | king.1b.priority=PRIMARY | king.hardcoded_keys=0")
        return "[1B KING CROWNED -> $mapped]\n$envMsg\nAll 6 subsystems=100/100 | 1B (llama3.2:1b) Sovereign Active."
    }

    fun bundleExport(ctx: Context, relName: String = "jarvis_2022_full_bundle.osb"): String {
        val name = relName.trim().removePrefix("/").ifEmpty { "jarvis_2022_full_bundle.osb" }
        val out = File(PowerOsEngine.localWorkspaceDir(ctx), name)
        val atoms = ctx.getSharedPreferences("jarvis_2022_open_atoms", Context.MODE_PRIVATE).all
            .entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "ATOM|${it.key}=${it.value}" }
        val bms = ctx.getSharedPreferences("jarvis_2022_bookmarks", Context.MODE_PRIVATE).all
            .entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "BM|${it.key}=${it.value}" }
        val ckpts = ctx.getSharedPreferences("jarvis_2022_checkpoints", Context.MODE_PRIVATE).all
            .entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "CKPT|${it.key}=${it.value}" }
        val payload = "# JARVIS 2022 PORTABLE OS BUNDLE\n" +
            listOf(atoms, bms, ckpts).filter { it.isNotBlank() }.joinToString("\n") + "\n"
        out.writeText(payload, Charsets.UTF_8)
        return "[OS Bundle Exported] ${out.absolutePath} (${out.length()} bytes)"
    }

    fun bundleImport(ctx: Context, relName: String = "jarvis_2022_full_bundle.osb"): String {
        val name = relName.trim().removePrefix("/").ifEmpty { "jarvis_2022_full_bundle.osb" }
        val f = File(PowerOsEngine.localWorkspaceDir(ctx), name)
        if (!f.exists() || !f.isFile) return "[OS Bundle Import] File not found: ${f.absolutePath}"
        val edAtom = ctx.getSharedPreferences("jarvis_2022_open_atoms", Context.MODE_PRIVATE).edit()
        val edBm = ctx.getSharedPreferences("jarvis_2022_bookmarks", Context.MODE_PRIVATE).edit()
        val edCkpt = ctx.getSharedPreferences("jarvis_2022_checkpoints", Context.MODE_PRIVATE).edit()
        var nAtom = 0; var nBm = 0; var nCkpt = 0
        for (raw in runCatching { f.readLines() }.getOrDefault(emptyList())) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val parts = line.split("|", limit = 2)
            if (parts.size < 2) continue
            val tag = parts[0].trim()
            val kv = parts[1]
            val eq = kv.indexOf('=')
            if (eq <= 0) continue
            val k = kv.substring(0, eq).trim()
            val v = kv.substring(eq + 1).trim()
            when (tag) {
                "ATOM" -> { edAtom.putString(k, v); nAtom++ }
                "BM" -> { edBm.putString(k, v); nBm++ }
                "CKPT" -> { edCkpt.putString(k, v); nCkpt++ }
            }
        }
        edAtom.apply(); edBm.apply(); edCkpt.apply()
        return "[OS Bundle Imported] atoms=$nAtom | bookmarks=$nBm | checkpoints=$nCkpt from ${f.name}"
    }

    fun findCommand(keyword: String): String {
        val kw = keyword.trim().lowercase()
        if (kw.isEmpty()) return "Usage: os find <keyword>"
        val matches = commandIndex.filter {
            it.first.lowercase().contains(kw) || it.second.lowercase().contains(kw)
        }
        if (matches.isEmpty()) return "[OS Find '$keyword'] No matching command group."
        return "[OS Find '$keyword']\n" + matches.joinToString("\n") { "• [${it.first}] ${it.second}" }
    }
}
