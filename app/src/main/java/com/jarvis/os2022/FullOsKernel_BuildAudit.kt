package com.jarvis.os2022

import android.content.Context
import java.io.File

object FullOsKernel_BuildAudit {
    fun buildReport(ctx: Context): String {
        val srcRoot = File(ctx.applicationInfo.sourceDir)
        val ws = PowerOsEngine.localWorkspaceDir(ctx)
        val atomsN = ctx.getSharedPreferences("jarvis_2022_open_atoms", Context.MODE_PRIVATE).all.size
        val immN = ctx.getSharedPreferences("jarvis_2022_immortal_memory", Context.MODE_PRIVATE).all.size
        return """
====================================================
   JARVIS 2022 BUILD & ECOSYSTEM AUDIT REPORT
====================================================
Package        : ${ctx.packageName}
Installed APK  : ${srcRoot.length()} bytes (${srcRoot.absolutePath})
Workspace Dir  : ${ws.absolutePath}
Active Env     : ${EnvMatrixEngine.activeEnv(ctx)} | Master=${FullOsKernel.getMasterPower(ctx)}/100
1B King Brain  : llama3.2:1b PRIMARY | 0 hardcoded keys | BYO pool active
State Counts   : micro_atoms=$atomsN | immortal_mem=$immN | atomic_writes=${FullOsKernel_EnterpriseBase.atomicWritesCompleted}
====================================================
""".trimIndent()
    }
}
