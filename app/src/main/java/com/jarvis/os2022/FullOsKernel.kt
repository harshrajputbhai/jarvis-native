package com.jarvis.os2022

import android.content.Context
import java.io.File

object FullOsKernel {
    private const val TASK_PREF = "jarvis_2022_task_queue"
    private const val SNAP_PREF = "jarvis_2022_os_snapshots"

    fun taskAdd(ctx: Context, cmd: String): String {
        val c = cmd.trim()
        if (c.isEmpty()) return "Usage: task add <command>"
        val sp = ctx.getSharedPreferences(TASK_PREF, Context.MODE_PRIVATE)
        val count = sp.getInt("seq", 0) + 1
        sp.edit().putInt("seq", count).putString("t_$count", c).apply()
        return "[Task #$count Queued] $c"
    }

    fun taskList(ctx: Context): String {
        val sp = ctx.getSharedPreferences(TASK_PREF, Context.MODE_PRIVATE)
        val items = sp.all.entries
            .filter { it.key.startsWith("t_") }
            .sortedBy { it.key.removePrefix("t_").toIntOrNull() ?: 999999 }
            .map { "${it.key}: ${it.value}" }
        if (items.isEmpty()) return "[Task Queue] Empty."
        return "[Task Queue (${items.size})]\n" + items.joinToString("\n")
    }

    fun taskPopAll(ctx: Context): List<Pair<String, String>> {
        val sp = ctx.getSharedPreferences(TASK_PREF, Context.MODE_PRIVATE)
        val entries = sp.all.entries
            .filter { it.key.startsWith("t_") }
            .sortedBy { it.key.removePrefix("t_").toIntOrNull() ?: 999999 }
            .map { it.key to (it.value?.toString() ?: "") }
            .filter { it.second.isNotBlank() }
        if (entries.isNotEmpty()) {
            val ed = sp.edit()
            for ((k, _) in entries) ed.remove(k)
            ed.apply()
        }
        return entries
    }

    fun snapSave(ctx: Context, name: String): String {
        val n = name.trim().ifEmpty { "default" }
        val accent = AtomConfig.getAtom(ctx, "ui.accent", OsPrefs.getAccent(ctx))
        val fontSp = AtomConfig.getAtom(ctx, "ui.font_sp", "13")
        val hudTitle = AtomConfig.getAtom(ctx, "hud.title", "")
        val blob = "accent=$accent|font_sp=$fontSp|hud_title=$hudTitle"
        ctx.getSharedPreferences(SNAP_PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(n, blob)
            .apply()
        val snapFile = File(PowerOsEngine.localWorkspaceDir(ctx), "snap_$n.txt")
        snapFile.writeText(blob + "\n")
        return "[FullOS Snapshot Saved] '$n' -> $blob"
    }

    fun snapList(ctx: Context): String {
        val keys = ctx.getSharedPreferences(SNAP_PREF, Context.MODE_PRIVATE).all.keys
            .map { it.toString() }
            .sorted()
        if (keys.isEmpty()) return "[Snapshots] None saved yet."
        return "[Snapshots (${keys.size})]\n" + keys.joinToString(", ")
    }

    fun snapLoad(ctx: Context, name: String): String? {
        val n = name.trim()
        if (n.isEmpty()) return null
        val blob = ctx.getSharedPreferences(SNAP_PREF, Context.MODE_PRIVATE).getString(n, null) ?: return null
        for (part in blob.split("|")) {
            val idx = part.indexOf('=')
            if (idx > 0) {
                val k = part.substring(0, idx).trim()
                val v = part.substring(idx + 1).trim()
                when (k) {
                    "accent" -> {
                        AtomConfig.setAtom(ctx, "ui.accent", v)
                        OsPrefs.setAccent(ctx, v)
                    }
                    "font_sp" -> AtomConfig.setAtom(ctx, "ui.font_sp", v)
                    "hud_title" -> if (v.isNotEmpty()) AtomConfig.setAtom(ctx, "hud.title", v)
                }
            }
        }
        return blob
    }
}
