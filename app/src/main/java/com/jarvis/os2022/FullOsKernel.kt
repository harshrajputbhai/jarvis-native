package com.jarvis.os2022

import android.content.Context
import java.io.File
import java.net.NetworkInterface
import java.security.MessageDigest

object FullOsKernel {
    private const val TASK_PREF = "jarvis_2022_task_queue"
    private const val SNAP_PREF = "jarvis_2022_os_snapshots"
    private const val REG_PREF = "jarvis_2022_os_registry"
    private const val CAP_PREF = "jarvis_2022_manual_caps"
    private const val SCRIPT_PREF = "jarvis_2022_os_scripts"
    private const val PLUGIN_PREF = "jarvis_2022_os_plugins"
    private const val WATCH_PREF = "jarvis_2022_os_watchers"

    fun pluginRegister(ctx: Context, name: String, cmdChain: String): String {
        val k = name.trim().lowercase()
        val v = cmdChain.trim()
        if (k.isEmpty() || v.isEmpty()) return "Usage: plugin register <name>=<cmd1 ;; cmd2>"
        ctx.getSharedPreferences(PLUGIN_PREF, Context.MODE_PRIVATE).edit().putString(k, v).apply()
        return "[Plugin Registered] '$k' -> $v"
    }

    fun pluginGet(ctx: Context, name: String): String? =
        ctx.getSharedPreferences(PLUGIN_PREF, Context.MODE_PRIVATE).getString(name.trim().lowercase(), null)

    fun pluginList(ctx: Context): String {
        val map = ctx.getSharedPreferences(PLUGIN_PREF, Context.MODE_PRIVATE).all
        if (map.isEmpty()) return "[Plugin Bus] Ready for future plugins (use: plugin register <name>=<cmd>)."
        return "[Plugin Bus (${map.size})]\n" + map.entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "${it.key} => ${it.value}" }
    }

    fun watchAdd(ctx: Context, key: String, expected: String, actionCmd: String): String {
        val k = key.trim().lowercase()
        val exp = expected.trim()
        val act = actionCmd.trim()
        if (k.isEmpty() || exp.isEmpty() || act.isEmpty()) {
            return "Usage: watch add <key>=<expected>=<command>"
        }
        ctx.getSharedPreferences(WATCH_PREF, Context.MODE_PRIVATE).edit().putString(k, "$exp||$act").apply()
        return "[Watcher Armed] if '$k' == '$exp' -> $act"
    }

    fun watchList(ctx: Context): String {
        val map = ctx.getSharedPreferences(WATCH_PREF, Context.MODE_PRIVATE).all
        if (map.isEmpty()) return "[Watchers] None armed."
        return "[Watchers (${map.size})]\n" + map.entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "${it.key}: ${it.value}" }
    }

    fun watchEvaluate(ctx: Context, key: String, actualVal: String): String? {
        val k = key.trim().lowercase()
        val raw = ctx.getSharedPreferences(WATCH_PREF, Context.MODE_PRIVATE).getString(k, null) ?: return null
        val sep = raw.indexOf("||")
        if (sep <= 0) return null
        val expected = raw.substring(0, sep).trim()
        val cmd = raw.substring(sep + 2).trim()
        return if (actualVal.trim().equals(expected, ignoreCase = true)) cmd else null
    }

    fun shardPlan(ctx: Context, prefix: String, parts: Int): String {
        val pfx = prefix.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").ifEmpty { "os_shard" }
        val n = parts.coerceIn(1, 128)
        val planFile = File(PowerOsEngine.volumeDir(ctx), "${pfx}_shards.plan")
        val entries = (1..n).map { idx -> "${pfx}_part_${"%03d".format(idx)}.bin" }
        planFile.writeText(entries.joinToString("\n") + "\n", Charsets.UTF_8)
        return "[Shard Plan Created] ${planFile.name} ($n shards: ${entries.first()} .. ${entries.last()})"
    }

    fun osManifest(ctx: Context): String {
        return """
=== JARVIS 2022 FULL-OS ARCHITECTURE MANIFEST ===
- Architecture: Native Android Full-OS (Kotlin + XML) + Local Python Bridge (127.0.0.1:8765)
- Environments: NON_ROOT | ROOT | PC with 0..100 atomic scaling & per-subsystem caps
- AI Engine: Zero hardcoded API keys | Multi-provider BYO pool + always-available offline/online 1B (llama3.2:1b) fallback
- Storage & Scale: Unlimited volume/pack engine (power_os_20gb_ready), sharded plans, vaults, snapshots, OS bundle export
- Execution & Extensibility: Macro chains (';;'), repeat loops ('loop'), task queue, event rules, conditional watchers, dynamic plugin bus, OS registry
- Intelligence & Defense: Offline + online public OSINT, SHA-256 forensic hashing, security posture audit, live network diagnostics
- Scope Policy: M01..M18 active (Wikipedia deferred for later)
""".trimIndent()
    }

    fun scriptSave(ctx: Context, name: String, body: String): String {
        val n = name.trim().lowercase()
        if (n.isEmpty() || body.trim().isEmpty()) return "Usage: script save <name> <cmd1 ;; cmd2 ...>"
        ctx.getSharedPreferences(SCRIPT_PREF, Context.MODE_PRIVATE).edit().putString(n, body.trim()).apply()
        return "[OS Script Saved] '$n' -> ${body.trim()}"
    }

    fun scriptGet(ctx: Context, name: String): String? =
        ctx.getSharedPreferences(SCRIPT_PREF, Context.MODE_PRIVATE).getString(name.trim().lowercase(), null)

    fun scriptList(ctx: Context): String {
        val map = ctx.getSharedPreferences(SCRIPT_PREF, Context.MODE_PRIVATE).all
        if (map.isEmpty()) return "[OS Scripts] None saved yet."
        return "[OS Scripts (${map.size})]\n" + map.entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "${it.key} :: ${it.value}" }
    }

    fun exportOsBundle(ctx: Context): String {
        val outFile = File(PowerOsEngine.localWorkspaceDir(ctx), "jarvis_2022_full_os_bundle.txt")
        val content = buildString {
            appendLine("=== JARVIS 2022 FULL-OS STATE BUNDLE ===")
            appendLine(capReport(ctx))
            appendLine(EnvMatrixEngine.statusReport(ctx))
            appendLine(PowerOsEngine.systemStats())
            appendLine(regList(ctx))
            appendLine(snapList(ctx))
            appendLine(scriptList(ctx))
            appendLine(pluginList(ctx))
            appendLine(watchList(ctx))
        }
        outFile.writeText(content, Charsets.UTF_8)
        return "[FullOS Bundle Exported] ${outFile.absolutePath} (${outFile.length()} bytes)"
    }

    fun setMasterPower(ctx: Context, level: Int): String {
        val v = level.coerceIn(0, 100)
        ctx.getSharedPreferences(CAP_PREF, Context.MODE_PRIVATE).edit().putInt("master_power", v).apply()
        return "[JARVIS Manual Power] Master Authority = $v/100"
    }

    fun getMasterPower(ctx: Context): Int =
        ctx.getSharedPreferences(CAP_PREF, Context.MODE_PRIVATE).getInt("master_power", 100).coerceIn(0, 100)

    fun setSubsystemCap(ctx: Context, subsys: String, level: Int): String {
        val key = subsys.trim().lowercase()
        if (key.isEmpty()) return "Usage: jarvis cap <subsystem> <0..100>"
        val v = level.coerceIn(0, 100)
        ctx.getSharedPreferences(CAP_PREF, Context.MODE_PRIVATE).edit().putInt("cap_$key", v).apply()
        return "[JARVIS Capability Cap] $key = $v/100"
    }

    fun getSubsystemCap(ctx: Context, subsys: String): Int {
        val key = subsys.trim().lowercase()
        val master = getMasterPower(ctx)
        val raw = ctx.getSharedPreferences(CAP_PREF, Context.MODE_PRIVATE).getInt("cap_$key", 100).coerceIn(0, 100)
        return ((master * raw) / 100).coerceIn(0, 100)
    }

    fun capReport(ctx: Context): String {
        val master = getMasterPower(ctx)
        val subs = listOf("ai", "automation", "storage", "osint", "env", "ui")
        val lines = subs.map { "$it=${getSubsystemCap(ctx, it)}/100" }
        return "[JARVIS 0..100 Control Matrix] Master=$master/100 | " + lines.joinToString(" | ")
    }

    fun osintOffline(ctx: Context, target: String): String {
        val eff = getSubsystemCap(ctx, "osint")
        if (eff == 0) return "[OSINT Gated] osint effective authority is 0/100."
        val q = target.trim()
        if (q.isEmpty()) return "Usage: osint offline <handle_or_indicator_or_keyword>"
        val low = q.lowercase()
        val hits = mutableListOf<String>()

        val vaultAll = ctx.getSharedPreferences("jarvis_2022_power_vault", Context.MODE_PRIVATE).all
        for ((k, v) in vaultAll) {
            val txt = v?.toString() ?: ""
            if (txt.lowercase().contains(low) || k.toString().lowercase().contains(low)) {
                hits.add("Vault[$k]: ${txt.take(140)}")
            }
        }

        val files = PowerOsEngine.localWorkspaceDir(ctx).listFiles() ?: emptyArray()
        for (f in files) {
            if (!f.isFile) continue
            val lines = runCatching { f.readLines() }.getOrDefault(emptyList())
            lines.forEachIndexed { idx, line ->
                if (line.lowercase().contains(low)) {
                    hits.add("Pack[${f.name}:${idx + 1}]: ${line.take(140)}")
                }
            }
            if (hits.size >= 25) break
        }

        val digest = sha256Hex(q).take(12)
        if (hits.isEmpty()) {
            return "[Offline OSINT @ cap=$eff/100] Target='$q' | RefHash=$digest | No local vault/pack hits yet."
        }
        return "[Offline OSINT @ cap=$eff/100] Target='$q' | RefHash=$digest | Matches=${hits.size}\n" + hits.joinToString("\n")
    }

    fun sha256Hex(input: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun secHash(input: String): String {
        val clean = input.trim()
        if (clean.isEmpty()) return "Usage: sec hash <text_or_token>"
        val full = sha256Hex(clean)
        return "[Cyber/Forensic SHA-256]\nLen=${clean.length} | Short=${full.take(16)} | Full=$full"
    }

    fun secAudit(ctx: Context): String {
        val pinSet = OsPrefs.getPin(ctx).isNotEmpty()
        val env = EnvMatrixEngine.activeEnv(ctx)
        val su = EnvMatrixEngine.hasSuBinary()
        val wsFiles = PowerOsEngine.localWorkspaceDir(ctx).listFiles()?.size ?: 0
        val riskScore = buildList {
            if (!pinSet) add("PIN lock disabled (set 4-digit PIN in Keys & 1B)")
            if (env == "ROOT" && !su) add("ROOT profile forced without su binary")
        }
        val posture = if (riskScore.isEmpty()) "HARDENED / CLEAN" else "ADVISORY (${riskScore.joinToString("; ")})"
        return "[Defensive Security Posture]\nEnv=$env (su=$su) | WorkspaceItems=$wsFiles | Status=$posture"
    }

    fun secNetInfo(): String {
        return try {
            val ifaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            val summary = ifaces.filter { it.isUp }.map { ni ->
                val addrs = ni.inetAddresses.toList().mapNotNull { it.hostAddress }.joinToString(",")
                "${ni.name}[${if (ni.isLoopback) "lo" else "net"}]:$addrs"
            }
            if (summary.isEmpty()) "[Net Diagnostics] No active interfaces reported."
            else "[Net Diagnostics]\n" + summary.joinToString("\n")
        } catch (e: Exception) {
            "[Net Diagnostics] Error: ${e.message}"
        }
    }

    fun jarvisBrief(ctx: Context): String {
        return "[JARVIS 2022 Tactical Briefing]\n" +
            "${capReport(ctx)}\n" +
            "${EnvMatrixEngine.statusReport(ctx)}\n" +
            "${PowerOsEngine.deepTelemetry(ctx)}\n" +
            "${taskList(ctx)}\n" +
            "${PowerOsEngine.vaultList(ctx)}"
    }

    fun osOverview(ctx: Context): String {
        return """
=== JARVIS 2022 FULL-OS MASTER OVERVIEW ===
1. Manual 0..100 Authority: jarvis power <0..100> | jarvis cap <ai|automation|storage|osint|env|ui> <0..100> | jarvis caps | jarvis autopilot <goal>
2. Kernel & Scale: FullOsKernel + PowerOsEngine + AtomConfig + OsPrefs (unlimited scale, 20GB+ ready packs & volumes, shards, snapshots, task queue, rules, watchers, plugins, macro ';;', loops, OS registry, scripts, bundle export).
3. Env Matrix (0..100): NON_ROOT / ROOT / PC auto-detection & per-env 0..100 control scaling via EnvMatrixEngine.
4. AI & Bridge: Zero hardcoded API keys | BYO multi-provider pool | Always-ready offline/online 1B (llama3.2:1b) fallback | Local bridge 127.0.0.1:8765.
5. OSINT & Forensics: osint offline <target> | osint online <host_or_url> | sec hash/audit/netinfo.
6. Modules & Scope: M01..M18 active (Wikipedia deferred for later).
""".trimIndent()
    }

    fun regSet(ctx: Context, key: String, valStr: String): String {
        val k = key.trim()
        if (k.isEmpty()) return "Usage: reg set <key> <value>"
        ctx.getSharedPreferences(REG_PREF, Context.MODE_PRIVATE).edit().putString(k, valStr.trim()).apply()
        return "[OS Registry Set] $k = ${valStr.trim()}"
    }

    fun regGet(ctx: Context, key: String): String {
        val k = key.trim()
        val v = ctx.getSharedPreferences(REG_PREF, Context.MODE_PRIVATE).getString(k, null)
        return "[OS Registry Get] $k = ${v ?: "<not_set>"}"
    }

    fun regList(ctx: Context): String {
        val map = ctx.getSharedPreferences(REG_PREF, Context.MODE_PRIVATE).all
        if (map.isEmpty()) return "[OS Registry] Empty (future-proof keyspace ready)."
        return "[OS Registry (${map.size})]\n" + map.entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "${it.key} -> ${it.value}" }
    }

    fun osDoctor(ctx: Context): String {
        val ws = PowerOsEngine.localWorkspaceDir(ctx)
        val packCount = ws.listFiles()?.size ?: 0
        val pinActive = OsPrefs.getPin(ctx).isNotEmpty()
        val envInfo = EnvMatrixEngine.statusReport(ctx)
        val sysInfo = PowerOsEngine.systemStats()
        return "[JARVIS 2022 OS Doctor]\n${capReport(ctx)}\nPIN Lock: ${if (pinActive) "ARMED" else "OFF"} | Packs Dir: ${ws.absolutePath} (files=$packCount) | Wiki: Deferred\n$envInfo\n$sysInfo"
    }

    fun taskAdd(ctx: Context, cmd: String): String {
        val c = cmd.trim()
        if (c.isEmpty()) return "Usage: task add <command>"
        val sp = ctx.getSharedPreferences(TASK_PREF, Context.MODE_PRIVATE)
        val count = sp.getInt("seq", 0) + 1
        sp.edit().putInt("seq", count).putString("t_$count", c).apply()
        return "[Task #$count Queued] $c"
    }

    fun taskList(ctx: Context): String {
        val sp = ctx.getSharedPreferences(TASK_PREF, Context.MODE_PRIVATE)
        val items = sp.all.entries
            .filter { it.key.startsWith("t_") }
            .sortedBy { it.key.removePrefix("t_").toIntOrNull() ?: 999999 }
            .map { "${it.key}: ${it.value}" }
        if (items.isEmpty()) return "[Task Queue] Empty."
        return "[Task Queue (${items.size})]\n" + items.joinToString("\n")
    }

    fun taskPopAll(ctx: Context): List<Pair<String, String>> {
        val sp = ctx.getSharedPreferences(TASK_PREF, Context.MODE_PRIVATE)
        val entries = sp.all.entries
            .filter { it.key.startsWith("t_") }
            .sortedBy { it.key.removePrefix("t_").toIntOrNull() ?: 999999 }
            .map { it.key to (it.value?.toString() ?: "") }
            .filter { it.second.isNotBlank() }
        if (entries.isNotEmpty()) {
            val ed = sp.edit()
            for ((k, _) in entries) ed.remove(k)
            ed.apply()
        }
        return entries
    }

    fun snapSave(ctx: Context, name: String): String {
        val n = name.trim().ifEmpty { "default" }
        val accent = AtomConfig.getAtom(ctx, "ui.accent", OsPrefs.getAccent(ctx))
        val fontSp = AtomConfig.getAtom(ctx, "ui.font_sp", "13")
        val hudTitle = AtomConfig.getAtom(ctx, "hud.title", "")
        val blob = "accent=$accent|font_sp=$fontSp|hud_title=$hudTitle"
        ctx.getSharedPreferences(SNAP_PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(n, blob)
            .apply()
        val snapFile = File(PowerOsEngine.localWorkspaceDir(ctx), "snap_$n.txt")
        snapFile.writeText(blob + "\n")
        return "[FullOS Snapshot Saved] '$n' -> $blob"
    }

    fun snapList(ctx: Context): String {
        val keys = ctx.getSharedPreferences(SNAP_PREF, Context.MODE_PRIVATE).all.keys
            .map { it.toString() }
            .sorted()
        if (keys.isEmpty()) return "[Snapshots] None saved yet."
        return "[Snapshots (${keys.size})]\n" + keys.joinToString(", ")
    }

    fun snapLoad(ctx: Context, name: String): String? {
        val n = name.trim()
        if (n.isEmpty()) return null
        val blob = ctx.getSharedPreferences(SNAP_PREF, Context.MODE_PRIVATE).getString(n, null) ?: return null
        for (part in blob.split("|")) {
            val idx = part.indexOf('=')
            if (idx > 0) {
                val k = part.substring(0, idx).trim()
                val v = part.substring(idx + 1).trim()
                when (k) {
                    "accent" -> {
                        AtomConfig.setAtom(ctx, "ui.accent", v)
                        OsPrefs.setAccent(ctx, v)
                    }
                    "font_sp" -> AtomConfig.setAtom(ctx, "ui.font_sp", v)
                    "hud_title" -> if (v.isNotEmpty()) AtomConfig.setAtom(ctx, "hud.title", v)
                }
            }
        }
        return blob
    }
}
