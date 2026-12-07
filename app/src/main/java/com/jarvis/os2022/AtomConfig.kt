package com.jarvis.os2022

import android.content.Context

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

    fun inspectAtoms(ctx: Context, prefix: String = ""): String {
        val pfx = prefix.trim().lowercase()
        val all = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).all
        val filtered = all.entries
            .map { it.key.toString() to (it.value?.toString() ?: "") }
            .filter { pfx.isEmpty() || it.first.lowercase().startsWith(pfx) || it.first.lowercase().contains(pfx) }
            .sortedBy { it.first }
        if (filtered.isEmpty()) {
            return if (pfx.isEmpty()) "[Atoms Open Keyspace] Empty — set any atom key freely."
            else "[Atoms Inspect '$pfx'] No matching keys."
        }
        return "[Atoms (${filtered.size})]\n" + filtered.joinToString("\n") { "${it.first} = ${it.second}" }
    }
}
