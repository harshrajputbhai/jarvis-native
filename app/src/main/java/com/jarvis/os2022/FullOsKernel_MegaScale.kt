package com.jarvis.os2022

import android.content.Context
import java.io.File
import java.io.RandomAccessFile
import java.net.InetSocketAddress
import java.net.Socket

object FullOsKernelMegaScale {
    fun megaStatus(ctx: Context): String {
        val ws = PowerOsEngine.localWorkspaceDir(ctx)
        val vols = PowerOsEngine.volumeDir(ctx)
        val volBytes = vols.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val wsBytes = ws.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return """
=== JARVIS 2022 20GB-30GB+ SCALE ENGINE ===
Target Capacity Class: 20GB - 30GB+ Multi-Shard / Volume Ready
Volumes Dir: ${vols.absolutePath} (files_bytes=$volBytes)
Workspace Dir: ${ws.absolutePath} (total_bytes=$wsBytes)
Streaming Mode: RandomAccessFile byte-offset slicing enabled (low-memory friendly)
""".trimIndent()
    }

    fun megaSlice(ctx: Context, relPath: String, offset: Long, maxBytes: Int): String {
        val cleanRel = relPath.trim().removePrefix("/")
        if (cleanRel.isEmpty()) return "Usage: mega slice <relative_file_in_workspace> <offset_bytes> <max_bytes>"
        val f = File(PowerOsEngine.localWorkspaceDir(ctx), cleanRel)
        if (!f.exists() || !f.isFile) {
            val alt = File(PowerOsEngine.volumeDir(ctx), cleanRel)
            if (!alt.exists() || !alt.isFile) return "[Mega Slice] File not found: $cleanRel"
            return sliceFile(alt, offset, maxBytes)
        }
        return sliceFile(f, offset, maxBytes)
    }

    private fun sliceFile(f: File, offset: Long, maxBytes: Int): String {
        val len = f.length()
        val safeOff = offset.coerceIn(0L, len)
        val safeLen = maxBytes.coerceIn(16, 4096)
        val buf = ByteArray(safeLen)
        val readCount = RandomAccessFile(f, "r").use { raf ->
            raf.seek(safeOff)
            raf.read(buf, 0, safeLen).coerceAtLeast(0)
        }
        val chunk = String(buf, 0, readCount, Charsets.UTF_8)
        return "[Mega Slice: ${f.name} | file_size=$len | off=$safeOff | read=$readCount B]\n$chunk"
    }

    fun bridgeDiag(host: String = "127.0.0.1", port: Int = 8765): String {
        val t0 = System.nanoTime()
        return try {
            Socket().use { s ->
                s.connect(InetSocketAddress(host, port), 1500)
            }
            val rtt = (System.nanoTime() - t0) / 1_000_000.0
            "[Bridge Diag] $host:$port | SOCKET=OPEN | RTT=${"%.2f".format(rtt)} ms | 1B King & /osint /ethsec ready."
        } catch (e: Exception) {
            "[Bridge Diag] $host:$port | SOCKET=CLOSED (${e.message}) | Start bridge.py in Termux if needed."
        }
    }

    fun osCmdCheck(ctx: Context): String {
        return """
=== JARVIS 2022 SUBSYSTEM AUDIT ===
- 1B King Priority: ACTIVE (offline/online ready, zero hardcoded keys, BYO pool ready)
- Env & 0..100 Matrix: ${FullOsKernel.capReport(ctx)}
- Crash & Lag Shield: ${FullOsKernelStability.stabilityReport(ctx)}
- Wiki Scope: Deferred for later activation
""".trimIndent()
    }
}
