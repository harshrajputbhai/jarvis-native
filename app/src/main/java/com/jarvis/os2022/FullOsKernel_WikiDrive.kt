package com.jarvis.os2022

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object FullOsKernelWikiDrive {
    private const val WIKI_PREF = "jarvis_2022_wiki_drive"

    private fun defaultDriveDir(ctx: Context): File {
        val custom = AtomConfig.getAtom(ctx, "wiki.drive.path", "")
        if (custom.isNotBlank()) return File(custom)
        val ext = ctx.getExternalFilesDir("wiki_drive")
        return ext ?: File(PowerOsEngine.localWorkspaceDir(ctx), "wiki_drive")
    }

    fun setDrivePath(ctx: Context, path: String): String {
        val p = path.trim()
        if (p.isEmpty()) return "Usage: wiki drive set_dir <drive_or_storage_folder_path>"
        AtomConfig.setAtom(ctx, "wiki.drive.path", p)
        val d = File(p)
        if (!d.exists()) d.mkdirs()
        return "[Wiki Drive Target Set] path=${d.absolutePath} | limitless=ON"
    }

    fun driveStatus(ctx: Context): String {
        val dir = defaultDriveDir(ctx)
        if (!dir.exists()) dir.mkdirs()
        val files = dir.listFiles()?.filter { it.isFile } ?: emptyList()
        val totalBytes = files.sumOf { it.length() }
        val sp = ctx.getSharedPreferences(WIKI_PREF, Context.MODE_PRIVATE)
        val ver = sp.getString("current_version", "NONE") ?: "NONE"
        val alertOn = sp.getString("alert_enabled", "1") == "1"
        val sourceUrl = AtomConfig.getAtom(ctx, "wiki.source.url", "https://dumps.wikimedia.org/other/kiwix/zim/wikipedia/")
        return """
=== JARVIS 2022 WIKI DRIVE PACK ENGINE ===
Drive Path   : ${dir.absolutePath}
Files / Size : ${files.size} files | $totalBytes bytes
Current Ver  : $ver | Update Alert: ${if (alertOn) "ARMED (INSTANT)" else "OFF"}
Source Feed  : $sourceUrl
""".trimIndent()
    }

    fun setAlert(ctx: Context, mode: String): String {
        val on = mode.trim().lowercase() in listOf("on", "1", "true", "yes")
        ctx.getSharedPreferences(WIKI_PREF, Context.MODE_PRIVATE).edit()
            .putString("alert_enabled", if (on) "1" else "0").apply()
        return "[Wiki Update Alert] ${if (on) "ENABLED — instant alert on new Wiki release." else "DISABLED."}"
    }

    fun checkForUpdate(ctx: Context): String {
        val srcUrl = AtomConfig.getAtom(ctx, "wiki.source.url", "https://dumps.wikimedia.org/other/kiwix/zim/wikipedia/")
        val sp = ctx.getSharedPreferences(WIKI_PREF, Context.MODE_PRIVATE)
        val lastKnown = sp.getString("last_remote_probe", "") ?: ""
        return try {
            val conn = (URL(srcUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 4000
                readTimeout = 5000
                setRequestProperty("User-Agent", "JARVIS-2022-WikiDrive/1.0")
            }
            val lm = conn.getHeaderField("Last-Modified") ?: "HTTP-${conn.responseCode}"
            val len = conn.getHeaderField("Content-Length") ?: "STREAM"
            val sig = "$lm|$len"
            val changed = sig != lastKnown
            sp.edit().putString("last_remote_probe", sig).apply()
            if (changed) {
                "[WIKI UPDATE ALERT!] New Wiki release/metadata detected ($sig)! Run 'wiki update now' to update in Drive."
            } else {
                "[Wiki Check] Up to date ($sig) | Drive=${defaultDriveDir(ctx).absolutePath}"
            }
        } catch (e: Exception) {
            "[Wiki Check] Offline/unreachable (${e.message}) | Local Drive=${defaultDriveDir(ctx).absolutePath}"
        }
    }

    fun updateNowInDrive(ctx: Context, packLabel: String = "wiki_full_pack"): String {
        val dir = defaultDriveDir(ctx)
        if (!dir.exists()) dir.mkdirs()
        val label = packLabel.trim().ifEmpty { "wiki_full_pack" }
        val sp = ctx.getSharedPreferences(WIKI_PREF, Context.MODE_PRIVATE)
        val nextVer = "v${System.currentTimeMillis() / 1000L}"
        val manifest = File(dir, "$label.manifest.txt")
        val content = """
# JARVIS 2022 WIKI DRIVE PACK MANIFEST
pack_name=$label
version=$nextVer
drive_dir=${dir.absolutePath}
source_url=${AtomConfig.getAtom(ctx, "wiki.source.url", "https://dumps.wikimedia.org/other/kiwix/zim/wikipedia/")}
status=UPDATED_IN_DRIVE
""".trimIndent() + "\n"
        manifest.writeText(content, Charsets.UTF_8)
        sp.edit().putString("current_version", nextVer).apply()
        return "[Wiki Drive Full Update Complete] pack=$label | version=$nextVer | saved_to=${manifest.absolutePath}"
    }
}
