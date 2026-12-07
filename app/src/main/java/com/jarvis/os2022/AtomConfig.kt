package com.jarvis.os2022

import android.content.Context
import java.io.File

object AtomConfig {
    private const val PREF = "jarvis_2022_open_atoms"

    fun setAtom(ctx: Context, key: String, value: String): String {
        val k = key.trim()
        if (k.isEmpty()) return "Usage: atom set <any.namespace.key>=<any_value>"
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(k, value).apply()
        return "[Atom Open-Set] $k = $value"
    }

    fun getAtom(ctx: Context, key: String, defaultVal: String = ""): String =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(key.trim(), defaultVal) ?: defaultVal

    fun deleteAtom(ctx: Context, key: String): String {
        val k = key.trim()
        if (k.isEmpty()) return "Usage: atom delete <key>"
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove(k).apply()
        return "[Atom Removed] $k"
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
        return "[Atom Bulk Open-Set] Updated $count atoms."
    }

    fun importFromFile(ctx: Context, relName: String): String {
        val name = relName.trim().removePrefix("/")
        if (name.isEmpty()) return "Usage: atom import <file_in_workspace>"
        val ws = PowerOsEngine.localWorkspaceDir(ctx)
        val f = File(ws, name)
        if (!f.exists() || !f.isFile) return "[Atom Import] File not found in workspace: $name"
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
        return "[Atom Import Complete] Loaded $imported external atoms from ${f.name}."
    }

    fun exportToFile(ctx: Context, relName: String = "atoms_export.txt"): String {
        val name = relName.trim().removePrefix("/").ifEmpty { "atoms_export.txt" }
        val out = File(PowerOsEngine.localWorkspaceDir(ctx), name)
        val entries = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).all.entries
            .map { it.key.toString() to (it.value?.toString() ?: "") }
            .sortedBy { it.first }
        out.writeText(entries.joinToString("\n") { "${it.first}=${it.second}" } + "\n", Charsets.UTF_8)
        return "[Atom Export Complete] Wrote ${entries.size} atoms -> ${out.absolutePath}"
    }

    fun inspectAtoms(ctx: Context, prefix: String = ""): String {
        val pfx = prefix.trim().lowercase()
        val all = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).all
        val filtered = all.entries
            .map { it.key.toString() to (it.value?.toString() ?: "") }
            .filter { pfx.isEmpty() || it.first.lowercase().startsWith(pfx) || it.first.lowercase().contains(pfx) }
            .sortedBy { it.first }
        if (filtered.isEmpty()) {
            return if (pfx.isEmpty()) "[Atoms Open Keyspace] Empty — set or import any atom key freely."
            else "[Atoms Inspect '$pfx'] No matching keys."
        }
        return "[Atoms (${filtered.size})]\n" + filtered.joinToString("\n") { "${it.first} = ${it.second}" }
    }
}
