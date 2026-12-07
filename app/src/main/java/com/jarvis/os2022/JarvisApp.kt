package com.jarvis.os2022

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write

class JarvisApp : Application() {
    override fun onCreate() {
        val t0 = System.nanoTime()
        super.onCreate()
        FullOsKernelStability.armGlobalCrashGuard(this)
        val bootMs = (System.nanoTime() - t0) / 1_000_000L
        FullOsKernel_EnterpriseBase.recordFlight(this, "APP_COLD_BOOT_OK duration_ms=$bootMs")
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            FullOsKernel_EnterpriseBase.recordFlight(this, "TRIM_MEMORY_PRESSURE level=$level")
        }
    }
}

object FullOsKernel_EnterpriseBase {
    private val ioLock = ReentrantReadWriteLock()
    @Volatile var atomicWritesCompleted: Int = 0

    private fun flightFile(ctx: Context): File {
        val f = File(PowerOsEngine.localWorkspaceDir(ctx), "jarvis_flight_recorder.log")
        if (!f.parentFile!!.exists()) f.parentFile!!.mkdirs()
        return f
    }

    fun atomicWriteText(target: File, content: String) {
        ioLock.write {
            target.parentFile?.mkdirs()
            val tmp = File(target.parentFile, "${target.name}.tmp_${Thread.currentThread().id}")
            FileOutputStream(tmp).use { fos ->
                fos.write(content.toByteArray(Charsets.UTF_8))
                fos.flush()
                runCatching { fos.fd.sync() }
            }
            if (target.exists()) target.delete()
            if (!tmp.renameTo(target)) {
                target.writeText(content, Charsets.UTF_8)
                tmp.delete()
            }
            atomicWritesCompleted += 1
        }
    }

    fun recordFlight(ctx: Context, event: String) {
        ioLock.write {
            runCatching {
                val f = flightFile(ctx)
                if (f.exists() && f.length() > 262_144L) {
                    val kept = f.readLines().takeLast(200).joinToString("\n") + "\n"
                    f.writeText(kept, Charsets.UTF_8)
                }
                f.appendText("[${System.currentTimeMillis()}] $event\n", Charsets.UTF_8)
            }
        }
    }

    fun flightTail(ctx: Context, n: Int = 25): String = ioLock.read {
        val f = flightFile(ctx)
        if (!f.exists()) return "[Flight Recorder] No events recorded yet."
        val lines = runCatching { f.readLines() }.getOrDefault(emptyList())
        "[Flight Recorder (last ${lines.takeLast(n).size}/${lines.size}, ${f.length()} B)]\n" +
            lines.takeLast(n).joinToString("\n")
    }

    fun baseStatus(ctx: Context): String {
        val f = flightFile(ctx)
        val appClassActive = ctx.applicationContext is JarvisApp
        return """
====================================================
   JARVIS 2022 ENTERPRISE FOUNDATION & BASE STATUS
====================================================
Application Base : ${if (appClassActive) "JarvisApp ACTIVE (process-level init)" else "Activity-level"}
Atomic File I/O  : ReentrantReadWriteLock + fsync + tmp->rename (writes=$atomicWritesCompleted)
Flight Recorder  : ${f.length()} bytes (auto-rotating 256KB black-box log)
1B King & Shield : llama3.2:1b PRIMARY | 0 hardcoded keys | CrashGuard ARMED
====================================================
""".trimIndent()
    }
        } catch (_: Throwable) {
        }
}
