package com.jarvis.os2022

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build

object FullOsKernelRich {
    @Volatile var totalCommandsExecuted: Int = 0
    private val clipStack = ArrayDeque<String>(30)

    fun onCmdExecuted() {
        totalCommandsExecuted += 1
    }

    fun clipPush(ctx: Context, text: String): String {
        val t = text.trim()
        if (t.isEmpty()) return "Usage: clip push <text>"
        if (clipStack.size >= 30) clipStack.removeFirst()
        clipStack.addLast(t)
        runCatching {
            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("JARVIS_2022", t))
        }
        return "[Clip Pushed -> Android Clipboard + Stack #${clipStack.size}] ${t.take(120)}"
    }

    fun clipPop(ctx: Context): String {
        if (clipStack.isEmpty()) {
            val sysClip = runCatching {
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString()
            }.getOrNull().orEmpty()
            return if (sysClip.isNotBlank()) "[Clip System Read] ${sysClip.take(240)}" else "[Clip Stack] Empty."
        }
        val item = clipStack.removeLast()
        return "[Clip Popped] $item"
    }

    fun clipList(): String {
        if (clipStack.isEmpty()) return "[Clip Stack] Empty."
        return "[Clip Stack (${clipStack.size})]\n" + clipStack.mapIndexed { i, v -> "${i + 1}. ${v.take(100)}" }.joinToString("\n")
    }

    fun hwProbe(ctx: Context): String {
        val rt = Runtime.getRuntime()
        val maxMb = rt.maxMemory() / (1024 * 1024)
        val freeMb = rt.freeMemory() / (1024 * 1024)
        val cores = rt.availableProcessors()
        val sdk = Build.VERSION.SDK_INT
        val model = Build.MODEL ?: "AndroidDevice"
        return """
=== JARVIS 2022 HARDWARE & RUNTIME PROBE ===
Device: $model | Android SDK: $sdk | CPU Cores: $cores
JVM Heap: free=${freeMb}MB / max=${maxMb}MB
Env Matrix: ${EnvMatrixEngine.statusReport(ctx)}
0..100 Caps: ${FullOsKernel.capReport(ctx)}
""".trimIndent()
    }

    fun osStats(ctx: Context): String {
        val suit = AtomConfig.getAtom(ctx, "suit.mode", "STANDARD")
        val pwr = FullOsKernel.getMasterPower(ctx)
        return """
=== JARVIS 2022 LIVE OS STATS ===
Commands Executed: $totalCommandsExecuted | Master Power: $pwr/100 | Suit: $suit
1B King Brain: ACTIVE (offline/online ready, zero hardcoded keys, BYO pool ready)
Crash Guard: ${FullOsKernelStability.uncaughtCount} uncaught | Wiki: Deferred
""".trimIndent()
    }
}
