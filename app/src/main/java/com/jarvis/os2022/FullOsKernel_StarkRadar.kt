package com.jarvis.os2022

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager

object FullOsKernelStarkRadar {
    fun radarScan(ctx: Context): String {
        val bm = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = bm?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = bm?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val tempTenths = bm?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = tempTenths / 10.0
        val status = bm?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val online = FullOsKernelUltraProMax.isNetworkOnline(ctx)
        val env = EnvMatrixEngine.activeEnv(ctx)
        val pwr = FullOsKernel.getMasterPower(ctx)
        val vm = FullOsKernelGodVm.vmActiveName(ctx)
        val suit = AtomConfig.getAtom(ctx, "suit.mode", "MARK_XLII")
        return """
====================================================
       J.A.R.V.I.S. 2022 TACTICAL RADAR SCAN
====================================================
Arc Cell    : ${if (pct >= 0) "$pct%" else "N/A"} (${if (charging) "CHARGING" else "BATTERY"}) | Thermal: ${"%.1f".format(tempC)}°C
Link Status : ${if (online) "ONLINE (Hybrid + 1B King)" else "OFFLINE (1B King Autonomous)"}
OS Posture  : Env=$env | Master=$pwr/100 | Suit=$suit | VM=$vm
Daemon/Guard: Daemon=${if (JarvisDaemonService.isRunning) "ACTIVE" else "STANDBY"} | CrashShield=${FullOsKernelStability.uncaughtCount}
====================================================
""".trimIndent()
    }

    fun buildSpokenBrief(ctx: Context): String {
        val env = EnvMatrixEngine.activeEnv(ctx)
        val pwr = FullOsKernel.getMasterPower(ctx)
        val online = if (FullOsKernelUltraProMax.isNetworkOnline(ctx)) "online" else "offline"
        val atoms = ctx.getSharedPreferences("jarvis_2022_open_atoms", Context.MODE_PRIVATE).all.size
        return "Sir, JARVIS 2022 systems are nominal. Environment is $env at $pwr percent authority, network is $online, 1B King brain is primary, and $atoms micro-atoms are active."
    }
}
