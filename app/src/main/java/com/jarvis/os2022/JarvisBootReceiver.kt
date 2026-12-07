package com.jarvis.os2022

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class JarvisBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            val autoDaemon = AtomConfig.getAtom(context, "os.boot_daemon", "0") == "1"
            val bootRule = PowerOsEngine.ruleGet(context, "on_boot")
            if (!bootRule.isNullOrBlank()) {
                FullOsKernel.taskAdd(context, bootRule)
            }
            if (autoDaemon) {
                val svc = Intent(context, JarvisDaemonService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(svc)
                } else {
                    context.startService(svc)
                }
            }
        }
    }
}
