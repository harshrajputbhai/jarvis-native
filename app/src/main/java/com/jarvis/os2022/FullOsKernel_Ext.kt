package com.jarvis.os2022

import android.content.Context
import android.util.Base64
import kotlin.system.measureNanoTime

object FullOsKernelExt {
    private const val ALIAS_PREF = "jarvis_2022_os_aliases"
    private const val CKPT_PREF = "jarvis_2022_checkpoints"
    private const val BM_PREF = "jarvis_2022_bookmarks"
    private val historyBuf = ArrayDeque<String>(60)

    fun ckptSave(ctx: Context, job: String, pointer: String): String {
        val j = job.trim().lowercase()
        val p = pointer.trim()
        if (j.isEmpty() || p.isEmpty()) return "Usage: ckpt save <job_name> <resume_pointer_or_offset>"
        ctx.getSharedPreferences(CKPT_PREF, Context.MODE_PRIVATE).edit().putString(j, p).apply()
        return "[Checkpoint Saved] '$j' @ '$p'"
    }

    fun ckptGet(ctx: Context, job: String): String? =
        ctx.getSharedPreferences(CKPT_PREF, Context.MODE_PRIVATE).getString(job.trim().lowercase(), null)

    fun ckptList(ctx: Context): String {
        val map = ctx.getSharedPreferences(CKPT_PREF, Context.MODE_PRIVATE).all
        if (map.isEmpty()) return "[Checkpoints] None saved yet."
        return "[Checkpoints (${map.size})]\n" + map.entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "${it.key} -> ${it.value}" }
    }

    fun bmAdd(ctx: Context, tag: String, note: String): String {
        val k = tag.trim().lowercase()
        val v = note.trim()
        if (k.isEmpty() || v.isEmpty()) return "Usage: bm add <tag> <note_or_ref>"
        ctx.getSharedPreferences(BM_PREF, Context.MODE_PRIVATE).edit().putString(k, v).apply()
        return "[Bookmark Saved] '$k' => $v"
    }

    fun bmGet(ctx: Context, tag: String): String {
        val k = tag.trim().lowercase()
        val v = ctx.getSharedPreferences(BM_PREF, Context.MODE_PRIVATE).getString(k, null)
            ?: return "[Bookmark] '$k' not found."
        return "[Bookmark:$k] $v"
    }

    fun bmList(ctx: Context): String {
        val map = ctx.getSharedPreferences(BM_PREF, Context.MODE_PRIVATE).all
        if (map.isEmpty()) return "[Bookmarks] Empty."
        return "[Bookmarks (${map.size})]\n" + map.entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "${it.key} => ${it.value}" }
    }

    fun applyPreset(ctx: Context, name: String): String {
        return when (name.trim().lowercase()) {
            "gaming" -> {
                FullOsKernel.setMasterPower(ctx, 100)
                FullOsKernel.setSubsystemCap(ctx, "automation", 100)
                FullOsKernel.setSubsystemCap(ctx, "ui", 100)
                AtomConfig.setAtom(ctx, "hud.title", "JARVIS 2022 • GAMING BEAST")
                "[Preset Applied: GAMING] Master=100/100 | HUD=GAMING BEAST"
            }
            "study" -> {
                FullOsKernel.setMasterPower(ctx, 85)
                FullOsKernel.setSubsystemCap(ctx, "storage", 100)
                AtomConfig.setAtom(ctx, "hud.title", "JARVIS 2022 • STUDY & SYSTEMS LAB")
                "[Preset Applied: STUDY] Master=85/100 | HUD=STUDY & SYSTEMS LAB"
            }
            "stark" -> {
                FullOsKernel.setMasterPower(ctx, 100)
                AtomConfig.setAtom(ctx, "ui.accent", "#FF1E42")
                OsPrefs.setAccent(ctx, "#FF1E42")
                AtomConfig.setAtom(ctx, "hud.title", "JARVIS 2022 • STARK PROTOCOL")
                "[Preset Applied: STARK] Accent=#FF1E42 | HUD=STARK PROTOCOL"
            }
            "osint" -> {
                FullOsKernel.setMasterPower(ctx, 95)
                FullOsKernel.setSubsystemCap(ctx, "osint", 100)
                AtomConfig.setAtom(ctx, "hud.title", "JARVIS 2022 • OSINT & FORENSICS")
                "[Preset Applied: OSINT] osint=100/100 | HUD=OSINT & FORENSICS"
            }
            else -> "Usage: preset apply <gaming|study|stark|osint>"
        }
    }

    fun recordHistory(cmd: String) {
        val c = cmd.trim()
        if (c.isEmpty()) return
        if (historyBuf.size >= 60) historyBuf.removeFirst()
        historyBuf.addLast(c)
    }

    fun showHistory(): String {
        if (historyBuf.isEmpty()) return "[Session History] Empty."
        return "[Session History (${historyBuf.size})]\n" + historyBuf.mapIndexed { idx, item -> "${idx + 1}. $item" }.joinToString("\n")
    }

    fun aliasSet(ctx: Context, name: String, cmd: String): String {
        val k = name.trim().lowercase()
        val v = cmd.trim()
        if (k.isEmpty() || v.isEmpty()) return "Usage: alias set <short_name>=<command_or_chain>"
        ctx.getSharedPreferences(ALIAS_PREF, Context.MODE_PRIVATE).edit().putString(k, v).apply()
        return "[Alias Set] '$k' => $v"
    }

    fun aliasGet(ctx: Context, name: String): String? =
        ctx.getSharedPreferences(ALIAS_PREF, Context.MODE_PRIVATE).getString(name.trim().lowercase(), null)

    fun aliasList(ctx: Context): String {
        val map = ctx.getSharedPreferences(ALIAS_PREF, Context.MODE_PRIVATE).all
        if (map.isEmpty()) return "[Aliases] None set yet (use: alias set <name>=<cmd>)."
        return "[Aliases (${map.size})]\n" + map.entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "${it.key} => ${it.value}" }
    }

    fun runOsBenchmark(ctx: Context): String {
        var acc = 0L
        val cpuNs = measureNanoTime {
            for (i in 1..250_000) {
                acc = (acc * 31 + i) xor (i shl 3).toLong()
            }
        }
        val hashNs = measureNanoTime {
            repeat(200) {
                FullOsKernel.sha256Hex("jarvis_2022_bench_$it")
            }
        }
        val cpuMs = cpuNs / 1_000_000.0
        val hashMs = hashNs / 1_000_000.0
        val env = EnvMatrixEngine.activeEnv(ctx)
        val pwr = FullOsKernel.getMasterPower(ctx)
        return "[JARVIS 2022 Compute Benchmark]\n" +
            "Env=$env | Power=$pwr/100 | 250K ALU Ops=${"%.2f".format(cpuMs)} ms | 200x SHA-256=${"%.2f".format(hashMs)} ms | Checksum=${acc and 0xFFFF}"
    }

    fun vaultSeal(ctx: Context, tag: String, secretText: String): String {
        val k = tag.trim()
        if (k.isEmpty() || secretText.isEmpty()) return "Usage: vault seal <tag> <secret_text>"
        val encoded = Base64.encodeToString(secretText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val sig = FullOsKernel.sha256Hex(secretText).take(12)
        return PowerOsEngine.vaultSave(ctx, "sealed_$k", "B64:$sig:$encoded")
    }

    fun vaultUnseal(ctx: Context, tag: String): String {
        val k = tag.trim()
        if (k.isEmpty()) return "Usage: vault unseal <tag>"
        val raw = ctx.getSharedPreferences("jarvis_2022_power_vault", Context.MODE_PRIVATE)
            .getString("sealed_$k", null) ?: return "[Sealed Vault] '$k' not found."
        val parts = raw.split(":", limit = 3)
        if (parts.size < 3 || parts[0] != "B64") return "[Sealed Vault] Corrupted format."
        val decoded = String(Base64.decode(parts[2], Base64.DEFAULT), Charsets.UTF_8)
        return "[Unsealed:$k | sig=${parts[1]}]\n$decoded"
    }

    fun fullCommandHelp(): String {
        return """
=== JARVIS 2022 COMPLETE COMMAND DICTIONARY ===
[OS & Overview]  os overview | os manifest | os doctor | os bench | os export | os history | jarvis brief
[0..100 Control] jarvis power <0..100> | jarvis cap <subsys> <0..100> | jarvis caps | jarvis autopilot <goal> | preset apply <gaming|study|stark|osint>
[Env Matrix]     env status | env mode <AUTO|NON_ROOT|ROOT|PC> | env level <non_root|root|pc> <0..100> | env atom k=v
[Voice & HUD]    voice on | voice off | say <text> | atom set k=v | atom list | snap save/load/list
[Storage 20GB+]  vol create/info | shard plan <pfx> <N> | pack write/append/search/list | kb ask <q>
[Vault & Cyber]  vault save/read/list | vault seal/unseal <tag> | sec hash/audit/netinfo
[OSINT]          osint offline <target> | osint online <host_or_url>
[State & Flow]   ckpt save/resume/list | bm add/get/list | alias set/run/list | task add/run/list | script save/run/list | plugin register/run/list | watch add/check/list | rule add/fire/list | loop <N> <cmd> | cmd1 ;; cmd2
[AI & Modules]   1b:<prompt> | M01..M18 <action> <payload>
""".trimIndent()
    }
}
