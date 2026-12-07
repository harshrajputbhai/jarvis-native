package com.jarvis.os2022

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object FullOsKernelFutureProof {
    private const val ENDPOINT_PREF = "jarvis_2022_dynamic_endpoints"
    private const val INTEGRITY_PREF = "jarvis_2022_integrity_seals"

    fun bridgeRegister(ctx: Context, name: String, url: String): String {
        val k = name.trim().lowercase()
        val u = url.trim()
        if (k.isEmpty() || (!u.startsWith("http://") && !u.startsWith("https://"))) {
            return "Usage: bridge register <name>=<http://host:port/path>"
        }
        ctx.getSharedPreferences(ENDPOINT_PREF, Context.MODE_PRIVATE).edit().putString(k, u).apply()
        return "[Future-Proof Endpoint Registered] '$k' -> $u"
    }

    fun bridgeList(ctx: Context): String {
        val map = ctx.getSharedPreferences(ENDPOINT_PREF, Context.MODE_PRIVATE).all
        if (map.isEmpty()) return "[Dynamic Endpoints] None registered (use: bridge register <name>=<http://...>)."
        return "[Dynamic Endpoints (${map.size})]\n" + map.entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "${it.key} -> ${it.value}" }
    }

    fun bridgeCall(ctx: Context, name: String, jsonPayload: String): String {
        val k = name.trim().lowercase()
        val targetUrl = ctx.getSharedPreferences(ENDPOINT_PREF, Context.MODE_PRIVATE).getString(k, null)
            ?: return "[Dynamic Endpoint] '$k' not found."
        val body = jsonPayload.trim().ifEmpty { """{"query":"ping","king":"1b"}""" }
        return try {
            val conn = (URL(targetUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 3000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val resp = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            "[Endpoint '$k' HTTP $code]\n${resp.take(1500)}"
        } catch (e: Exception) {
            "[Endpoint '$k' Error] ${e.message}"
        }
    }

    private fun sha256File(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().use { inp ->
            val buf = ByteArray(8192)
            while (true) {
                val r = inp.read(buf)
                if (r <= 0) break
                md.update(buf, 0, r)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    fun integritySeal(ctx: Context, relPath: String): String {
        val clean = relPath.trim().removePrefix("/")
        if (clean.isEmpty()) return "Usage: integrity seal <relative_file_in_workspace>"
        val f = File(PowerOsEngine.localWorkspaceDir(ctx), clean)
        if (!f.exists() || !f.isFile) return "[Integrity Seal] File not found: $clean"
        val hash = sha256File(f)
        ctx.getSharedPreferences(INTEGRITY_PREF, Context.MODE_PRIVATE).edit()
            .putString(clean, "$hash|${f.length()}")
            .apply()
        return "[Integrity Sealed] $clean | bytes=${f.length()} | SHA256=$hash"
    }

    fun integrityVerify(ctx: Context, relPath: String): String {
        val clean = relPath.trim().removePrefix("/")
        if (clean.isEmpty()) return "Usage: integrity verify <relative_file_in_workspace>"
        val saved = ctx.getSharedPreferences(INTEGRITY_PREF, Context.MODE_PRIVATE).getString(clean, null)
            ?: return "[Integrity Verify] No baseline seal found for '$clean'."
        val f = File(PowerOsEngine.localWorkspaceDir(ctx), clean)
        if (!f.exists() || !f.isFile) return "[Integrity TAMPER/MISSING] '$clean' is missing!"
        val nowHash = sha256File(f)
        val expectedHash = saved.substringBefore("|")
        return if (nowHash == expectedHash) {
            "[Integrity VERIFIED OK] $clean | bytes=${f.length()} | SHA256 matches."
        } else {
            "[Integrity MISMATCH] $clean | expected=$expectedHash | actual=$nowHash"
        }
    }

    fun doctorFull(ctx: Context): String {
        return """
====================================================
     JARVIS 2022 FUTURE-PROOF DEEP DIAGNOSTIC
====================================================
${FullOsKernelDenseCore.osMatrix(ctx)}
${FullOsKernelDbKernel.dbStats(ctx)}
${FullOsKernelStability.stabilityReport(ctx)}
${FullOsKernelMegaScale.megaStatus(ctx)}
====================================================
""".trimIndent()
    }
}
