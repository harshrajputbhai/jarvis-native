package com.jarvis.os2022

import android.content.Context
import android.os.SystemClock
import java.net.InetSocketAddress
import java.net.Socket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FullOsKernelHyper2 {
    private const val CHRONO_PREF = "jarvis_2022_chrono_log"
    private const val KV_PREF = "jarvis_2022_kv_store"

    private fun nowStamp(): String {
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val upSec = SystemClock.elapsedRealtime() / 1000L
        return "$ts (+${upSec}s)"
    }

    fun chronoMark(ctx: Context, label: String, note: String): String {
        val lbl = label.trim().ifEmpty { "mark" }
        val txt = note.trim()
        if (txt.isEmpty()) return "Usage: chrono mark <label> <note>"
        val sp = ctx.getSharedPreferences(CHRONO_PREF, Context.MODE_PRIVATE)
        val seq = sp.getInt("seq", 0) + 1
        val entry = "[#${seq} | ${nowStamp()}] <$lbl> $txt"
        sp.edit().putInt("seq", seq).putString("c_$seq", entry).apply()
        return "[Chrono Recorded] $entry"
    }

    fun chronoTimeline(ctx: Context): String {
        val sp = ctx.getSharedPreferences(CHRONO_PREF, Context.MODE_PRIVATE)
        val items = sp.all.entries
            .filter { it.key.startsWith("c_") }
            .sortedBy { it.key.removePrefix("c_").toIntOrNull() ?: 999999 }
            .mapNotNull { it.value?.toString() }
        if (items.isEmpty()) return "[Chrono Timeline] Empty."
        return "[Chrono Timeline (${items.size})]\n" + items.takeLast(25).joinToString("\n")
    }

    fun kvSet(ctx: Context, key: String, value: String): String {
        val k = key.trim()
        if (k.isEmpty()) return "Usage: kv set <key>=<value>"
        ctx.getSharedPreferences(KV_PREF, Context.MODE_PRIVATE).edit().putString(k, value).apply()
        return "[KV Set] $k = $value"
    }

    fun kvGet(ctx: Context, key: String): String {
        val k = key.trim()
        val v = ctx.getSharedPreferences(KV_PREF, Context.MODE_PRIVATE).getString(k, null)
        return "[KV Get] $k -> ${v ?: "<not_found>"}"
    }

    fun kvGrep(ctx: Context, term: String): String {
        val q = term.trim().lowercase()
        if (q.isEmpty()) return "Usage: kv grep <search_term>"
        val hits = ctx.getSharedPreferences(KV_PREF, Context.MODE_PRIVATE).all.entries
            .map { it.key.toString() to (it.value?.toString() ?: "") }
            .filter { it.first.lowercase().contains(q) || it.second.lowercase().contains(q) }
            .sortedBy { it.first }
        if (hits.isEmpty()) return "[KV Grep '$term'] No matches."
        return "[KV Grep '$term' (${hits.size})]\n" + hits.joinToString("\n") { "${it.first} = ${it.second}" }
    }

    fun kvList(ctx: Context): String {
        val entries = ctx.getSharedPreferences(KV_PREF, Context.MODE_PRIVATE).all.entries
            .sortedBy { it.key.toString() }
        if (entries.isEmpty()) return "[KV Store] Empty."
        return "[KV Store (${entries.size})]\n" + entries.joinToString("\n") { "${it.key} = ${it.value}" }
    }

    fun netProbe(host: String, port: Int = 443): String {
        val cleanHost = host.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore(":")
        if (cleanHost.isEmpty()) return "Usage: net probe <host_or_domain> [port]"
        val t0 = SystemClock.elapsedRealtimeNanos()
        return try {
            Socket().use { sock ->
                sock.connect(InetSocketAddress(cleanHost, port), 2500)
            }
            val rttMs = (SystemClock.elapsedRealtimeNanos() - t0) / 1_000_000.0
            "[Net Probe] $cleanHost:$port | TCP_CONNECT=OK | RTT=${"%.2f".format(rttMs)} ms"
        } catch (e: Exception) {
            val rttMs = (SystemClock.elapsedRealtimeNanos() - t0) / 1_000_000.0
            "[Net Probe] $cleanHost:$port | TCP_CONNECT=FAIL (${e.message}) | Elapsed=${"%.2f".format(rttMs)} ms"
        }
    }
}
