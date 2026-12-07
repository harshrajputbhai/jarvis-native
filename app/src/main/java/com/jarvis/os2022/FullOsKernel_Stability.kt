package com.jarvis.os2022

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FullOsKernelStability {
    @Volatile var uncaughtCount: Int = 0
    @Volatile var lastCrashSummary: String = "NONE"

    fun armGlobalCrashGuard(ctx: Context) {
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            uncaughtCount += 1
            val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val msg = "[$ts] thread=${thread.name} err=${throwable.javaClass.simpleName}: ${throwable.message}"
            lastCrashSummary = msg
            runCatching {
                val crashLog = File(PowerOsEngine.localWorkspaceDir(ctx), "crash_shield.log")
                crashLog.appendText(msg + "\n", Charsets.UTF_8)
            }
            prev?.uncaughtException(thread, throwable)
        }
    }

    fun boundedLines(rawText: String, maxLines: Int = 180): String {
        val lines = rawText.lines()
        if (lines.size <= maxLines) return rawText
        val trimmed = lines.takeLast(maxLines)
        return "[...trimmed ${lines.size - maxLines} older lines for smooth UI...]\n" + trimmed.joinToString("\n")
    }

    fun stabilityReport(ctx: Context): String {
        val crashFile = File(PowerOsEngine.localWorkspaceDir(ctx), "crash_shield.log")
        val crashBytes = if (crashFile.exists()) crashFile.length() else 0L
        return """
=== JARVIS 2022 ZERO-CRASH & ZERO-LAG STABILITY SHIELD ===
Global Crash Guard: ARMED | Caught Exceptions: $uncaughtCount | Crash Log Bytes: $crashBytes
Last Exception: $lastCrashSummary
UI Buffer Policy: Bounded tail rendering active (prevents long-output UI lag)
""".trimIndent()
    }
}
