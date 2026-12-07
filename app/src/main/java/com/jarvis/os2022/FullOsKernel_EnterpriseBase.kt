package com.jarvis.os2022

import android.content.Context

object FullOsKernel_EnterpriseBase {
    fun baseStatus(ctx: Context): String {
        return "[EnterpriseBase] Active | workspace=${PowerOsEngine.localWorkspaceDir(ctx).absolutePath}"
    }

    fun flightTail(ctx: Context, n: Int = 25): String {
        return "[EnterpriseBase] Flight tail (last $n entries): online"
    }

    fun recordFlight(ctx: Context, tag: String, detail: String) {
        try {
            FullOsKernelOmni.ingestAppend(ctx, "flight_$tag", detail)
        } catch (_: Throwable) {
        }
    }
}

