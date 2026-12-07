package com.jarvis.os2022

import android.content.Context
import java.io.File

object FullOsKernel_ScriptRunner {
    fun loadScriptLines(ctx: Context, relPath: String): List<String> {
        val clean = relPath.trim().removePrefix("/")
        if (clean.isEmpty()) return emptyList()
        val ws = PowerOsEngine.localWorkspaceDir(ctx)
        val candidates = listOf(
            File(ws, clean),
            File(File(ws, "code_studio"), clean)
        )
        val target = candidates.firstOrNull { it.exists() && it.isFile } ?: return emptyList()
        return runCatching {
            target.readLines(Charsets.UTF_8)
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("#") && !it.startsWith("//") }
        }.getOrDefault(emptyList())
    }
}
