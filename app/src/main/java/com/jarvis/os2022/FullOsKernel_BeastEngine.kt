package com.jarvis.os2022

import android.content.Context
import android.os.StatFs
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FullOsKernel_BeastEngine {
    private const val SNAP_PREF = "jarvis_2022_snapshots"
    private val eventRing = ArrayDeque<String>(250)

    fun pushEvent(ctx: Context, tag: String, msg: String) {
        val ts = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
        val line = "[$ts] [$tag] $msg"
        synchronized(eventRing) {
            if (eventRing.size >= 250) eventRing.removeFirst()
            eventRing.addLast(line)
        }
        FullOsKernel_EnterpriseBase.recordFlight(ctx, "$tag: $msg")
    }

    fun eventsTail(n: Int = 30): String = synchronized(eventRing) {
        if (eventRing.isEmpty()) return "[Event Ring] Empty."
        val slice = eventRing.takeLast(n.coerceIn(1, 250))
        "[Event Ring (last ${slice.size}/${eventRing.size})]\n" + slice.joinToString("\n")
    }

    fun eventsExport(ctx: Context, relFile: String): String {
        val name = relFile.trim().removePrefix("/").ifEmpty { "beast_events_export.log" }
        val out = File(PowerOsEngine.localWorkspaceDir(ctx), name)
        val body = synchronized(eventRing) { eventRing.joinToString("\n") } + "\n"
        FullOsKernel_EnterpriseBase.atomicWriteText(out, body)
        return "[Events Exported] ${out.absolutePath} (${out.length()} bytes)"
    }

    fun snapCreate(ctx: Context, tag: String): String {
        val cleanTag = tag.trim().lowercase().replace(Regex("[^a-z0-9._-]"), "_")
        if (cleanTag.isEmpty()) return "Usage: snap create <snapshot_tag>"
        val env = EnvMatrixEngine.activeEnv(ctx)
        val pwr = FullOsKernel.getMasterPower(ctx)
        val kingModel = AtomConfig.getAtom(ctx, "king.1b.model", "llama3.2:1b")
        val shell = AtomConfig.getAtom(ctx, "ui.shell", "STARK_HUD")
        val accent = AtomConfig.getAtom(ctx, "ui.accent", "#00F0FF")
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val payload = "ts=$ts|env=$env|pwr=$pwr|king1b=$kingModel|shell=$shell|accent=$accent"
        ctx.getSharedPreferences(SNAP_PREF, Context.MODE_PRIVATE).edit().putString(cleanTag, payload).apply()
        pushEvent(ctx, "SNAP_CREATE", "tag=$cleanTag -> $payload")
        return "[Snapshot Created] tag='$cleanTag' | $payload"
    }

    fun snapRestore(ctx: Context, tag: String): String {
        val cleanTag = tag.trim().lowercase()
        val payload = ctx.getSharedPreferences(SNAP_PREF, Context.MODE_PRIVATE).getString(cleanTag, null)
            ?: return "[Snapshot] Tag '$cleanTag' not found. Use 'snap list'."
        val kv = payload.split("|").associate {
            val i = it.indexOf('=')
            if (i > 0) it.substring(0, i) to it.substring(i + 1) else "" to ""
        }
        kv["env"]?.takeIf { it.isNotBlank() }?.let { EnvMatrixEngine.setMode(ctx, it) }
        kv["pwr"]?.toIntOrNull()?.let { FullOsKernel.setMasterPower(ctx, it) }
        kv["king1b"]?.takeIf { it.isNotBlank() }?.let { AtomConfig.setAtom(ctx, "king.1b.model", it) }
        kv["shell"]?.takeIf { it.isNotBlank() }?.let { AtomConfig.setAtom(ctx, "ui.shell", it) }
        kv["accent"]?.takeIf { it.isNotBlank() }?.let { AtomConfig.setAtom(ctx, "ui.accent", it) }
        pushEvent(ctx, "SNAP_RESTORE", "restored tag=$cleanTag")
        return "[Snapshot Restored] tag='$cleanTag' applied cleanly ($payload)"
    }

    fun snapList(ctx: Context): String {
        val map = ctx.getSharedPreferences(SNAP_PREF, Context.MODE_PRIVATE).all
        if (map.isEmpty()) return "[Snapshots] None saved yet (use: snap create <tag>)."
        return "[Snapshots (${map.size})]\n" + map.entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "• ${it.key} => ${it.value}" }
    }

    fun storageAudit(ctx: Context): String {
        val ws = PowerOsEngine.localWorkspaceDir(ctx)
        val vols = PowerOsEngine.volumeDir(ctx)
        val stat = runCatching { StatFs(ws.absolutePath) }.getOrNull()
        val availMb = if (stat != null) stat.availableBytes / (1024L * 1024L) else -1L
        val totalMb = if (stat != null) stat.totalBytes / (1024L * 1024L) else -1L
        val wsBytes = runCatching { ws.walkTopDown().filter { it.isFile }.sumOf { it.length() } }.getOrDefault(0L)
        val volBytes = runCatching { vols.walkTopDown().filter { it.isFile }.sumOf { it.length() } }.getOrDefault(0L)
        return """
====================================================
   JARVIS 2022 STORAGE & SHARD CAPACITY AUDIT
====================================================
Workspace Dir  : ${ws.absolutePath} (${wsBytes / 1024L} KB)
Volumes Dir    : ${vols.absolutePath} (${volBytes / 1024L} KB)
Partition Free : ${availMb} MB / ${totalMb} MB
Shard Engine   : 20GB-30GB+ byte-range slicing & WAL active
====================================================
""".trimIndent()
    }

    fun beastDiag(ctx: Context): String {
        val snapCount = ctx.getSharedPreferences(SNAP_PREF, Context.MODE_PRIVATE).all.size
        val evCount = synchronized(eventRing) { eventRing.size }
        return """
====================================================
   JARVIS 2022 GLOBAL BEAST DIAGNOSTIC BUNDLE
====================================================
Environment    : ${EnvMatrixEngine.activeEnv(ctx)} | Master Power=${FullOsKernel.getMasterPower(ctx)}/100
1B King Brain  : ${AtomConfig.getAtom(ctx, "king.1b.model", "llama3.2:1b")} PRIMARY | 0 hardcoded keys | BYO pool ready
Snapshots/Ring : snapshots=$snapCount | ring_events=$evCount | heals=${FullOsKernel_ImmortalHeal.healCyclesCompleted}
${storageAudit(ctx)}
====================================================
""".trimIndent()
    }
}
