package com.jarvis.os2022

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import java.io.File

object PowerOsEngine {
    private const val VAULT_PREF = "jarvis_2022_power_vault"
    private const val RULE_PREF = "jarvis_2022_power_rules"

    fun vaultSave(ctx: Context, tag: String, content: String): String {
        val k = tag.trim()
        if (k.isEmpty()) return "Usage: vault save <tag> <text>"
        ctx.getSharedPreferences(VAULT_PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(k, content)
            .apply()
        return "[Vault Saved] '$k' (${content.length} chars)"
    }

    fun vaultRead(ctx: Context, tag: String): String {
        val k = tag.trim()
        if (k.isEmpty()) return "Usage: vault read <tag>"
        val v = ctx.getSharedPreferences(VAULT_PREF, Context.MODE_PRIVATE).getString(k, null)
            ?: return "[Vault] Tag '$k' not found."
        return "[Vault:$k]\n$v"
    }

    fun vaultList(ctx: Context): String {
        val keys = ctx.getSharedPreferences(VAULT_PREF, Context.MODE_PRIVATE).all.keys
            .map { it.toString() }
            .sorted()
        if (keys.isEmpty()) return "[Vault] Empty — ready for 20GB+ scale packs & notes."
        return "[Vault Tags (${keys.size})]\n" + keys.joinToString(", ")
    }

    fun localWorkspaceDir(ctx: Context): File {
        val dir = File(ctx.filesDir, "power_os_20gb_ready")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun safePackFile(ctx: Context, name: String): File? {
        val clean = name.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_")
        if (clean.isEmpty()) return null
        val targetName = if (clean.endsWith(".txt") || clean.endsWith(".log")) clean else "$clean.txt"
        return File(localWorkspaceDir(ctx), targetName)
    }

    fun packWrite(ctx: Context, name: String, text: String, append: Boolean): String {
        val f = safePackFile(ctx, name) ?: return "Usage: pack write|append <name> <text>"
        if (append) f.appendText(text + "\n") else f.writeText(text + "\n")
        return "[Pack ${if (append) "Append" else "Write"}] ${f.name} (${f.length()} bytes)"
    }

    fun packList(ctx: Context): String {
        val files = localWorkspaceDir(ctx).listFiles()?.sortedBy { it.name } ?: emptyList()
        if (files.isEmpty()) return "[Packs] No packs yet in power_os_20gb_ready/"
        val totalBytes = files.sumOf { it.length() }
        val lines = files.map { "${it.name} (${it.length()} B)" }
        return "[Packs (${files.size}, ${totalBytes} B total)]\n" + lines.joinToString("\n")
    }

    fun packSearch(ctx: Context, query: String): String {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return "Usage: pack search <keyword>"
        val files = localWorkspaceDir(ctx).listFiles() ?: emptyArray()
        val hits = mutableListOf<String>()
        for (f in files) {
            if (!f.isFile) continue
            val lines = runCatching { f.readLines() }.getOrDefault(emptyList())
            lines.forEachIndexed { idx, line ->
                if (line.lowercase().contains(q)) {
                    hits.add("${f.name}:${idx + 1}: ${line.take(120)}")
                }
            }
            if (hits.size >= 20) break
        }
        if (hits.isEmpty()) return "[Pack Search] No matches for '$query'"
        return "[Pack Search '$query' (${hits.size})]\n" + hits.joinToString("\n")
    }

    fun ruleAdd(ctx: Context, eventName: String, cmdChain: String): String {
        val ev = eventName.trim().lowercase()
        val cmd = cmdChain.trim()
        if (ev.isEmpty() || cmd.isEmpty()) return "Usage: rule add <event>=<command>"
        ctx.getSharedPreferences(RULE_PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(ev, cmd)
            .apply()
        return "[Rule Armed] on '$ev' -> $cmd"
    }

    fun ruleGet(ctx: Context, eventName: String): String? {
        val ev = eventName.trim().lowercase()
        return ctx.getSharedPreferences(RULE_PREF, Context.MODE_PRIVATE).getString(ev, null)
    }

    fun ruleList(ctx: Context): String {
        val map = ctx.getSharedPreferences(RULE_PREF, Context.MODE_PRIVATE).all
        if (map.isEmpty()) return "[Rules] None configured yet."
        return "[Rules (${map.size})]\n" + map.entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "on ${it.key} -> ${it.value}" }
    }

    fun systemStats(): String {
        val dataStat = StatFs(Environment.getDataDirectory().path)
        val freeGb = (dataStat.availableBytes.toDouble()) / (1024.0 * 1024.0 * 1024.0)
        val totalGb = (dataStat.blockCountLong.toDouble() * dataStat.blockSizeLong.toDouble()) / (1024.0 * 1024.0 * 1024.0)
        val rt = Runtime.getRuntime()
        val heapUsedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
        val heapMaxMb = rt.maxMemory() / (1024 * 1024)
        return "[PowerOS Telemetry] Free Storage: ${"%.2f".format(freeGb)} / ${"%.2f".format(totalGb)} GB | App Heap: ${heapUsedMb}MB / ${heapMaxMb}MB"
    }

    fun deepTelemetry(ctx: Context): String {
        val batIntent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val statusCode = batIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val chargeState = when (statusCode) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            else -> "Discharging/Idle"
        }
        val cores = Runtime.getRuntime().availableProcessors()
        return "${systemStats()}\n[Device] Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) | Cores: $cores | Battery: ${pct}% ($chargeState)"
    }
}
