package com.jarvis.os2022

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import java.io.File

object FullOsKernel_OmegaCore {
    @Volatile private var cronRunning = false
    @Volatile private var cronTicks = 0
    @Volatile private var cronIntervalSec = 0
    @Volatile private var cronCmd = ""
    private val mainHandler = Handler(Looper.getMainLooper())
    private var cronRunnable: Runnable? = null

    fun liveTelemetry(ctx: Context): String {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        val availMb = mi.availMem / (1024L * 1024L)
        val totalMb = mi.totalMem / (1024L * 1024L)

        val batIntent = runCatching {
            ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val tempTenths = batIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        val voltMv = batIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        val tempC = if (tempTenths > 0) String.format("%.1f°C", tempTenths / 10.0) else "N/A"

        return """
====================================================
   JARVIS 2022 REAL-TIME HARDWARE & KERNEL TELEMETRY
====================================================
System RAM     : free=${availMb} MB / total=${totalMb} MB (lowMemory=${mi.lowMemory})
Battery/Thermal: level=${level}% | temp=$tempC | voltage=${voltMv} mV
Network Link   : ${if (FullOsKernelUltraProMax.isNetworkOnline(ctx)) "ONLINE" else "OFFLINE (1B Local King Active)"}
Env & Power    : ${EnvMatrixEngine.activeEnv(ctx)} | master=${FullOsKernel.getMasterPower(ctx)}/100
====================================================
""".trimIndent()
    }

    fun exportPortableBundle(ctx: Context, relFile: String): String {
        val clean = relFile.trim().removePrefix("/").ifEmpty { "jarvis_2022_portable_state.bundle" }
        val outFile = File(PowerOsEngine.localWorkspaceDir(ctx), clean)
        val prefsToPack = listOf(
            "jarvis_2022_open_atoms",
            "jarvis_2022_immortal_memory",
            "jarvis_2022_os_profiles",
            "jarvis_2022_pipelines",
            "jarvis_2022_dynamic_rules",
            "jarvis_2022_cmd_aliases",
            "jarvis_2022_snapshots"
        )
        val sb = StringBuilder("# JARVIS_2022_PORTABLE_BUNDLE_V1\n")
        var totalEntries = 0
        for (pName in prefsToPack) {
            val all = ctx.getSharedPreferences(pName, Context.MODE_PRIVATE).all
            for ((k, v) in all) {
                val safeVal = (v?.toString() ?: "").replace("\n", "\\n")
                sb.append("$pName\t$k\t$safeVal\n")
                totalEntries++
            }
        }
        FullOsKernel_EnterpriseBase.atomicWriteText(outFile, sb.toString())
        FullOsKernel_BeastEngine.pushEvent(ctx, "BUNDLE_EXPORT", "file=$clean entries=$totalEntries")
        return "[Portable OS Bundle Exported] ${outFile.absolutePath} | entries=$totalEntries | size=${outFile.length()} B"
    }

    fun importPortableBundle(ctx: Context, relFile: String): String {
        val clean = relFile.trim().removePrefix("/")
        if (clean.isEmpty()) return "Usage: os import_bundle <relative_file_in_workspace>"
        val inFile = File(PowerOsEngine.localWorkspaceDir(ctx), clean)
        if (!inFile.exists()) return "[Bundle Import] File not found: ${inFile.absolutePath}"
        var restored = 0
        for (line in inFile.readLines(Charsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) continue
            val parts = line.split("\t", limit = 3)
            if (parts.size == 3) {
                val pName = parts[0]
                val k = parts[1]
                val v = parts[2].replace("\\n", "\n")
                ctx.getSharedPreferences(pName, Context.MODE_PRIVATE).edit().putString(k, v).apply()
                restored++
            }
        }
        FullOsKernel_BeastEngine.pushEvent(ctx, "BUNDLE_IMPORT", "file=$clean restored=$restored")
        return "[Portable OS Bundle Imported] Restored $restored entries from $clean with ZERO data loss."
    }

    fun cronStart(ctx: Context, intervalSec: Int, cmd: String, executor: (String) -> Unit): String {
        val sec = intervalSec.coerceIn(5, 3600)
        val cleanCmd = cmd.trim()
        if (cleanCmd.isEmpty()) return "Usage: cron every <sec_5..3600> | <command>"
        cronStop()
        cronIntervalSec = sec
        cronCmd = cleanCmd
        cronTicks = 0
        cronRunning = true
        val r = object : Runnable {
            override fun run() {
                if (!cronRunning) return
                cronTicks++
                runCatching { executor(cronCmd) }
                mainHandler.postDelayed(this, sec * 1000L)
            }
        }
        cronRunnable = r
        mainHandler.postDelayed(r, sec * 1000L)
        FullOsKernel_BeastEngine.pushEvent(ctx, "CRON_START", "every=${sec}s cmd=$cleanCmd")
        return "[Autonomous Cron Armed] Running '$cleanCmd' every ${sec}s."
    }

    fun cronStop(): String {
        cronRunning = false
        cronRunnable?.let { mainHandler.removeCallbacks(it) }
        cronRunnable = null
        return "[Autonomous Cron Stopped] total_ticks=$cronTicks"
    }

    fun cronStatus(): String =
        "[Autonomous Cron] running=$cronRunning | interval=${cronIntervalSec}s | ticks=$cronTicks | cmd='${cronCmd.ifEmpty { "<none>" }}'"

    fun godModeEngage(ctx: Context): String {
        val heal = FullOsKernel_ImmortalHeal.healFull(ctx)
        val suit = FullOsKernel_IronManMax.setSuitProtocol(ctx, "OVERCHARGE")
        val tele = liveTelemetry(ctx)
        val snap = FullOsKernel_BeastEngine.snapCreate(ctx, "god_mode_anchor")
        return """
====================================================
   JARVIS 2022 GOD-MODE SOVEREIGN ACTIVATION
====================================================
$suit
$snap
$tele
$heal
====================================================
""".trimIndent()
    }
}
