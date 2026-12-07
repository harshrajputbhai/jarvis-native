package com.jarvis.os2022

import android.content.Context
import android.content.Intent
import android.os.Build
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket

object FullOsKernelDaemon {
    fun daemonStart(ctx: Context): String {
        val svc = Intent(ctx, JarvisDaemonService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ctx.startForegroundService(svc)
        } else {
            ctx.startService(svc)
        }
        return "[OS Daemon] Foreground Kernel Service STARTED (persistent background guardian)."
    }

    fun daemonStop(ctx: Context): String {
        ctx.stopService(Intent(ctx, JarvisDaemonService::class.java))
        return "[OS Daemon] Foreground Kernel Service STOPPED."
    }

    fun daemonStatus(ctx: Context): String {
        val bootFlag = AtomConfig.getAtom(ctx, "os.boot_daemon", "0")
        return "[OS Daemon] running=${JarvisDaemonService.isRunning} | boot_autostart=$bootFlag (toggle: atom set os.boot_daemon=1)"
    }

    fun pcPing(host: String, port: Int = 8765): String {
        val h = host.trim()
        if (h.isEmpty()) return "Usage: pc ping <pc_lan_or_tailscale_ip> [port]"
        return try {
            Socket().use { s ->
                s.connect(InetSocketAddress(h, port), 1500)
            }
            "[PC Companion] $h:$port REACHABLE (ready for multi-device sync)."
        } catch (e: Exception) {
            "[PC Companion] $h:$port unreachable (${e.message})."
        }
    }

    fun packIndex(ctx: Context): String {
        val ws = PowerOsEngine.localWorkspaceDir(ctx)
        val allFiles = ws.walkTopDown().filter { it.isFile }.toList()
        val totalBytes = allFiles.sumOf { it.length() }
        val idxFile = File(ws, "master_pack_index.idx")
        val lines = allFiles.map { f ->
            val rel = f.relativeTo(ws).path
            "$rel|bytes=${f.length()}"
        }
        idxFile.writeText(lines.joinToString("\n") + "\n", Charsets.UTF_8)
        return "[Pack Indexer] Indexed ${allFiles.size} files (${totalBytes} bytes) -> ${idxFile.name}"
    }
}
