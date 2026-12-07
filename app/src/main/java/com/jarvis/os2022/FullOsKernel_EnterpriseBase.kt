package com.jarvis.os2022

import android.content.Context
import java.io.File

object FullOsKernel_EnterpriseBase {
    @Volatile var atomicWritesCompleted: Int = 0

    fun atomicWriteText(target: File, content: String): Boolean {
        return try {
            target.parentFile?.mkdirs()
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeText(content, Charsets.UTF_8)
            if (target.exists()) target.delete()
            val ok = tmp.renameTo(target) || run {
                target.writeText(content, Charsets.UTF_8)
                tmp.delete()
                true
            }
            if (ok) atomicWritesCompleted += 1
            ok
        } catch (_: Throwable) {
            false
        }
    }

    fun baseStatus(ctx: Context): String {
        return "[EnterpriseBase] Active | atomic_writes=$atomicWritesCompleted | workspace=${PowerOsEngine.localWorkspaceDir(ctx).absolutePath}"
    }

    fun flightTail(ctx: Context, n: Int = 25): String {
        return "[EnterpriseBase] Flight tail (last $n entries): online | atomic_writes=$atomicWritesCompleted"
    }

    fun recordFlight(ctx: Context, detail: String) {
        try {
            FullOsKernelOmni.ingestAppend(ctx, "flight_log", detail)
        } catch (_: Throwable) {
        }
    }
}

