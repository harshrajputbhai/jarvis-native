package com.jarvis.os2022

import android.content.Context
import android.os.Environment
import android.os.StatFs
import java.io.File

object PowerOsEngine {
    private const val VAULT_PREF = "jarvis_2022_power_vault"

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

    fun systemStats(): String {
        val dataStat = StatFs(Environment.getDataDirectory().path)
        val freeGb = (dataStat.availableBytes.toDouble()) / (1024.0 * 1024.0 * 1024.0)
        val totalGb = (dataStat.blockCountLong.toDouble() * dataStat.blockSizeLong.toDouble()) / (1024.0 * 1024.0 * 1024.0)
        val rt = Runtime.getRuntime()
        val heapUsedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
        val heapMaxMb = rt.maxMemory() / (1024 * 1024)
        return "[PowerOS Telemetry] Free Storage: ${"%.2f".format(freeGb)} / ${"%.2f".format(totalGb)} GB | App Heap: ${heapUsedMb}MB / ${heapMaxMb}MB"
    }

    fun localWorkspaceDir(ctx: Context): File {
        val dir = File(ctx.filesDir, "power_os_20gb_ready")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }
}
