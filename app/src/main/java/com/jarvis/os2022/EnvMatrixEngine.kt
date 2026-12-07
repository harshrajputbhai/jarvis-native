package com.jarvis.os2022

import android.content.Context
import android.os.Build
import java.io.File

object EnvMatrixEngine {
    private const val PREF = "jarvis_2022_env_matrix"

    fun hasSuBinary(): Boolean {
        val paths = listOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/data/local/bin/su", "/data/local/xbin/su")
        return paths.any { File(it).exists() }
    }

    fun isEmulatorOrPcHost(): Boolean {
        val fp = Build.FINGERPRINT.lowercase()
        val model = Build.MODEL.lowercase()
        val prod = Build.PRODUCT.lowercase()
        return fp.contains("generic") || fp.contains("emulator") || model.contains("sdk") ||
            model.contains("pc") || prod.contains("sdk") || prod.contains("wsl")
    }

    fun detectLiveEnv(): String {
        if (isEmulatorOrPcHost()) return "PC"
        if (hasSuBinary()) return "ROOT"
        return "NON_ROOT"
    }

    // Mode: AUTO (strictly adapts to environment), or explicit NON_ROOT / ROOT / PC
    fun setMode(ctx: Context, mode: String): String {
        val m = mode.trim().uppercase()
        if (m !in listOf("AUTO", "NON_ROOT", "ROOT", "PC")) {
            return "Usage: env mode <AUTO|NON_ROOT|ROOT|PC>"
        }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("mode", m).apply()
        return "[Env Mode Set] $m (Detected: ${detectLiveEnv()})"
    }

    fun getMode(ctx: Context): String =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("mode", "AUTO") ?: "AUTO"

    fun activeEnv(ctx: Context): String {
        val mode = getMode(ctx)
        return if (mode == "AUTO") detectLiveEnv() else mode
    }

    // Set 0..100 atomic level for a target environment (non_root, root, pc)
    fun setLevel(ctx: Context, envTarget: String, level: Int): String {
        val t = envTarget.trim().lowercase()
        if (t !in listOf("non_root", "root", "pc")) {
            return "Usage: env level <non_root|root|pc> <0..100>"
        }
        val clamped = level.coerceIn(0, 100)
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putInt("lvl_$t", clamped).apply()
        return "[Env Atom Level] $t = $clamped/100"
    }

    fun getLevel(ctx: Context, envTarget: String): Int {
        val t = envTarget.trim().lowercase()
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getInt("lvl_$t", when (t) {
            "non_root" -> 100
            "root" -> 85
            "pc" -> 100
            else -> 100
        }).coerceIn(0, 100)
    }

    // Executes atom strictly according to current environment capabilities
    fun dispatchEnvAtom(ctx: Context, atomName: String, rawValue: String): String {
        val env = activeEnv(ctx)
        val lvl = getLevel(ctx, env.lowercase())

        if (lvl == 0) {
            return "[Env Guard:$env lvl=0] Atom '$atomName' gated at 0/100."
        }

        return when (env) {
            "NON_ROOT" -> {
                // Full non-root app/vault/UI/1B execution (no root required)
                AtomConfig.setAtom(ctx, "non_root.$atomName", rawValue)
                "[NON_ROOT $lvl/100] Executed safe user-space atom '$atomName' = '$rawValue'"
            }
            "ROOT" -> {
                val rootReady = hasSuBinary()
                AtomConfig.setAtom(ctx, "root.$atomName", rawValue)
                if (rootReady) {
                    "[ROOT BEAST $lvl/100] Root-tier atom '$atomName' = '$rawValue' armed (su present)"
                } else {
                    "[ROOT-PROFILE $lvl/100] Root profile active; no su binary here — ran safe fallback '$atomName' = '$rawValue'"
                }
            }
            "PC" -> {
                AtomConfig.setAtom(ctx, "pc.$atomName", rawValue)
                "[PC DANAV $lvl/100] High-power PC/desktop atom '$atomName' = '$rawValue' engaged"
            }
            else -> "[Env] Unknown"
        }
    }

    fun statusReport(ctx: Context): String {
        val mode = getMode(ctx)
        val active = activeEnv(ctx)
        val nr = getLevel(ctx, "non_root")
        val rt = getLevel(ctx, "root")
        val pc = getLevel(ctx, "pc")
        return "[EnvMatrix] Mode=$mode | Active=$active | Detected=${detectLiveEnv()} | su=${hasSuBinary()} | Levels: NON_ROOT=$nr/100, ROOT=$rt/100, PC=$pc/100"
    }
}
