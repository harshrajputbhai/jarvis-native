package com.jarvis.os2022

import android.content.Context
import java.io.File

object AtomConfig {
    private const val PREF = "jarvis_2022_open_atoms"

    fun setAtom(ctx: Context, key: String, value: String): String {
        val k = key.trim()
        if (k.isEmpty()) return "Usage: atom set <any.deep.micro.key>=<any_value>"
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(k, value).apply()
        return "[Micro-Atom Set] $k = $value"
    }

    fun getAtom(ctx: Context, key: String, defaultVal: String = ""): String =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(key.trim(), defaultVal) ?: defaultVal

    fun deleteAtom(ctx: Context, key: String): String {
        val k = key.trim()
        if (k.isEmpty()) return "Usage: atom delete <key>"
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove(k).apply()
        return "[Micro-Atom Removed] $k"
    }

    fun bulkSet(ctx: Context, batchSpec: String): String {
        val pairs = batchSpec.split("|").map { it.trim() }.filter { it.isNotEmpty() }
        if (pairs.isEmpty()) return "Usage: atom bulk k1=v1 | k2=v2 | ..."
        val ed = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
        var count = 0
        for (item in pairs) {
            val eq = item.indexOf('=')
            if (eq > 0) {
                val k = item.substring(0, eq).trim()
                val v = item.substring(eq + 1).trim()
                if (k.isNotEmpty()) {
                    ed.putString(k, v)
                    count++
                }
            }
        }
        ed.apply()
        return "[Micro-Atom Bulk] Updated $count atoms."
    }

    fun cloneBranch(ctx: Context, srcPrefix: String, dstPrefix: String): String {
        val s = srcPrefix.trim().trimEnd('.')
        val d = dstPrefix.trim().trimEnd('.')
        if (s.isEmpty() || d.isEmpty()) return "Usage: atom clone <src.branch> <dst.branch>"
        val sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val ed = sp.edit()
        var count = 0
        for ((k, v) in sp.all) {
            val ks = k.toString()
            if (ks == s || ks.startsWith("$s.")) {
                val suffix = ks.removePrefix(s)
                ed.putString("$d$suffix", v?.toString() ?: "")
                count++
            }
        }
        ed.apply()
        return "[Micro-Atom Clone] Cloned $count atoms from '$s.*' -> '$d.*'"
    }

    fun atomTree(ctx: Context, prefix: String = ""): String {
        val pfx = prefix.trim().lowercase()
        val entries = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).all.entries
            .map { it.key.toString() to (it.value?.toString() ?: "") }
            .filter { pfx.isEmpty() || it.first.lowercase().startsWith(pfx) }
            .sortedBy { it.first }
        if (entries.isEmpty()) return "[Micro-Atom Tree] Empty (seed via 'atom seed pc' or 'atom set a.b.c=val')."
        val sb = StringBuilder("[Micro-Atom Tree (${entries.size} atoms)]\n")
        for ((k, v) in entries) {
            val depth = k.count { it == '.' }
            val indent = "  ".repeat(depth.coerceAtMost(6))
            sb.append("$indent├─ $k = $v\n")
        }
        return sb.toString().trimEnd()
    }

    fun seedMicroAtoms(ctx: Context, preset: String): String {
        return when (preset.trim().lowercase()) {
            "pc", "workstation" -> {
                bulkSet(
                    ctx,
                    "ui.shell=PC_WORKSTATION | ui.accent=#00FF66 | ui.bg=#050807 | ui.font_sp=13 | " +
                    "ui.border.width_dp=1 | ui.border.radius_dp=2 | ui.padding.h_dp=8 | ui.padding.v_dp=6 | " +
                    "hud.title=JARVIS OS 2022 [PC-KERNEL WORKSTATION] | hud.prompt=root@jarvis2022:~# | " +
                    "hud.status_bar=1 | hud.clock_sec=1 | term.cursor=BLOCK | term.line_spacing=1.15 | " +
                    "kernel.1b_king=1 | kernel.zero_hardcoded_keys=1 | kernel.wiki_deferred=1"
                )
            }
            "stark" -> {
                bulkSet(
                    ctx,
                    "ui.shell=STARK_HUD | ui.accent=#00F0FF | ui.bg=#040B14 | ui.font_sp=14 | " +
                    "ui.border.width_dp=2 | ui.border.radius_dp=12 | ui.padding.h_dp=12 | ui.padding.v_dp=10 | " +
                    "hud.title=J.A.R.V.I.S. MK-XLII FULL OS | hud.prompt=stark@arc-core:~$ | " +
                    "hud.status_bar=1 | hud.clock_sec=1 | term.cursor=BAR | term.line_spacing=1.25 | " +
                    "kernel.1b_king=1 | kernel.zero_hardcoded_keys=1 | kernel.wiki_deferred=1"
                )
            }
            else -> "Usage: atom seed <pc|stark>"
        }
    }

    private fun resolveExternalOrWorkspaceFile(ctx: Context, pathSpec: String): File {
        val clean = pathSpec.trim()
        val direct = File(clean)
        if (clean.startsWith("/") && direct.parentFile != null) return direct
        return File(PowerOsEngine.localWorkspaceDir(ctx), clean.removePrefix("/"))
    }

    fun importFromFile(ctx: Context, pathSpec: String): String {
        if (pathSpec.trim().isEmpty()) return "Usage: atom import <workspace_file_or_/sdcard/path.atoms>"
        val f = resolveExternalOrWorkspaceFile(ctx, pathSpec)
        if (!f.exists() || !f.isFile) return "[Micro-Atom Import] File not found: ${f.absolutePath}"
        val lines = runCatching { f.readLines() }.getOrDefault(emptyList())
        val ed = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
        var imported = 0
        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("//")) continue
            val eq = line.indexOf('=')
            if (eq > 0) {
                val k = line.substring(0, eq).trim()
                val v = line.substring(eq + 1).trim()
                if (k.isNotEmpty()) {
                    ed.putString(k, v)
                    imported++
                }
            }
        }
        ed.apply()
        return "[Micro-Atom External Import] Injected $imported atoms from ${f.absolutePath}"
    }

    fun exportToFile(ctx: Context, pathSpec: String = "atoms_export.txt"): String {
        val target = pathSpec.trim().ifEmpty { "atoms_export.txt" }
        val out = resolveExternalOrWorkspaceFile(ctx, target)
        out.parentFile?.mkdirs()
        val entries = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).all.entries
            .map { it.key.toString() to (it.value?.toString() ?: "") }
            .sortedBy { it.first }
        out.writeText(entries.joinToString("\n") { "${it.first}=${it.second}" } + "\n", Charsets.UTF_8)
        return "[Micro-Atom External Export] Exported ${entries.size} atoms -> ${out.absolutePath}"
    }

    fun inspectAtoms(ctx: Context, prefix: String = ""): String {
        val pfx = prefix.trim().lowercase()
        val all = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).all
        val filtered = all.entries
            .map { it.key.toString() to (it.value?.toString() ?: "") }
            .filter { pfx.isEmpty() || it.first.lowercase().startsWith(pfx) || it.first.lowercase().contains(pfx) }
            .sortedBy { it.first }
        if (filtered.isEmpty()) {
            return if (pfx.isEmpty()) "[Micro-Atoms Open Keyspace] Empty — set, seed, or import any atom key freely."
            else "[Micro-Atoms Inspect '$pfx'] No matching keys."
        }
        return "[Micro-Atoms (${filtered.size})]\n" + filtered.joinToString("\n") { "${it.first} = ${it.second}" }
    }
}
