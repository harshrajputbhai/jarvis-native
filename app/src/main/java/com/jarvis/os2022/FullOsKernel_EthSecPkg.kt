package com.jarvis.os2022

import android.content.Context
import android.util.Base64
import java.io.File

object FullOsKernelEthSecPkg {
    private const val PKG_PREF = "jarvis_2022_os_packages"

    fun pkgInstall(ctx: Context, name: String, spec: String): String {
        val k = name.trim().lowercase()
        val v = spec.trim()
        if (k.isEmpty() || v.isEmpty()) return "Usage: pkg install <pkg_name>=<cmd1 ;; cmd2>"
        ctx.getSharedPreferences(PKG_PREF, Context.MODE_PRIVATE).edit().putString(k, v).apply()
        val pkgDir = File(PowerOsEngine.localWorkspaceDir(ctx), "installed_pkgs")
        if (!pkgDir.exists()) pkgDir.mkdirs()
        File(pkgDir, "$k.pkg").writeText("name=$k\nexec=$v\nstatus=INSTALLED\n", Charsets.UTF_8)
        return "[OS Package Installed] '$k' => $v"
    }

    fun pkgGet(ctx: Context, name: String): String? =
        ctx.getSharedPreferences(PKG_PREF, Context.MODE_PRIVATE).getString(name.trim().lowercase(), null)

    fun pkgRemove(ctx: Context, name: String): String {
        val k = name.trim().lowercase()
        if (k.isEmpty()) return "Usage: pkg remove <pkg_name>"
        ctx.getSharedPreferences(PKG_PREF, Context.MODE_PRIVATE).edit().remove(k).apply()
        File(File(PowerOsEngine.localWorkspaceDir(ctx), "installed_pkgs"), "$k.pkg").delete()
        return "[OS Package Removed] '$k'"
    }

    fun pkgList(ctx: Context): String {
        val map = ctx.getSharedPreferences(PKG_PREF, Context.MODE_PRIVATE).all
        if (map.isEmpty()) return "[OS Packages] None installed yet (run 'pkg bootstrap' or 'pkg install <name>=<cmd>')."
        return "[Installed OS Packages (${map.size})]\n" + map.entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "${it.key} -> ${it.value}" }
    }

    fun pkgBootstrap(ctx: Context): String {
        pkgInstall(ctx, "sec-recon-core", "sec audit ;; sec netinfo ;; jarvis caps")
        pkgInstall(ctx, "forensic-digest", "os bench ;; pack index ;; os export")
        pkgInstall(ctx, "king-1b-suite", "tune profile max_os ;; env status ;; jarvis brief")
        return "[OS Package Bootstrap] Installed 3 core suites: sec-recon-core, forensic-digest, king-1b-suite."
    }

    fun encodeB64(text: String): String {
        val enc = Base64.encodeToString(text.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        return "[EthSec Base64 Encode]\n$enc"
    }

    fun decodeB64(b64: String): String {
        return try {
            val dec = String(Base64.decode(b64.trim(), Base64.DEFAULT), Charsets.UTF_8)
            "[EthSec Base64 Decode]\n$dec"
        } catch (e: Exception) {
            "[EthSec Base64 Error] ${e.message}"
        }
    }

    fun toHex(text: String): String {
        val hex = text.toByteArray(Charsets.UTF_8).joinToString("") { "%02x".format(it) }
        return "[EthSec Hex Dump (${text.length} bytes)]\n$hex"
    }

    fun inspectJwt(token: String): String {
        val parts = token.trim().split(".")
        if (parts.size < 2) return "Usage: ethsec jwt <header.payload.sig>"
        return try {
            val hdr = String(Base64.decode(parts[0], Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING), Charsets.UTF_8)
            val pay = String(Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING), Charsets.UTF_8)
            "[EthSec Offline JWT Inspector]\nHeader: $hdr\nPayload: $pay\nSignature Present: ${parts.size >= 3 && parts[2].isNotEmpty()}"
        } catch (e: Exception) {
            "[EthSec JWT Error] ${e.message}"
        }
    }
}
