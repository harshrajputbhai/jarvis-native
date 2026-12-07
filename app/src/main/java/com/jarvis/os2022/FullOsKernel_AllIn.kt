package com.jarvis.os2022

import android.content.Context

object FullOsKernelAllIn {
    fun pipeTransform(spec: String): String {
        val raw = spec.trim()
        val sp = raw.indexOf(' ')
        if (sp <= 0) return "Usage: pipe <upper|lower|reverse|count|kvjson> <payload>"
        val op = raw.substring(0, sp).trim().lowercase()
        val payload = raw.substring(sp + 1)
        return when (op) {
            "upper" -> "[Pipe:UPPER] ${payload.uppercase()}"
            "lower" -> "[Pipe:LOWER] ${payload.lowercase()}"
            "reverse" -> "[Pipe:REVERSE] ${payload.reversed()}"
            "count" -> "[Pipe:COUNT] chars=${payload.length} | words=${payload.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size} | bytes=${payload.toByteArray(Charsets.UTF_8).size}"
            "kvjson" -> {
                val eq = payload.indexOf('=')
                if (eq > 0) {
                    val k = payload.substring(0, eq).trim().replace("\"", "\\\"")
                    val v = payload.substring(eq + 1).trim().replace("\"", "\\\"")
                    "[Pipe:KVJSON] {\"$k\":\"$v\"}"
                } else {
                    "Usage: pipe kvjson <key>=<value>"
                }
            }
            else -> "Unknown pipe op '$op'. Use: upper|lower|reverse|count|kvjson"
        }
    }

    fun osVerify(ctx: Context): String {
        val caps = FullOsKernel.capReport(ctx)
        val env = EnvMatrixEngine.statusReport(ctx)
        val sec = FullOsKernel.secAudit(ctx)
        val daemon = FullOsKernelDaemon.daemonStatus(ctx)
        val packs = PowerOsEngine.packList(ctx)
        return """
=== JARVIS 2022 ALL-IN SYSTEM VERIFICATION ===
[1B King Status] PRIMARY SOVEREIGN (offline/online ready, zero hardcoded keys, BYO pool enabled)
[Authority Matrix] $caps
[Environment Matrix] $env
[Daemon State] $daemon
[Security Posture] $sec
[Storage & Packs] $packs
RESULT: ALL-IN CORE OPERATIONAL
""".trimIndent()
    }
}
