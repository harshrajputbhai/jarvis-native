package com.jarvis.os2022

import android.content.Context

object FullOsKernel_IronManMax {
    private const val STARK_PREF = "jarvis_2022_ironman_protocols"

    fun voiceEnroll(ctx: Context, ownerName: String, passphrase: String): String {
        val name = ownerName.trim().ifEmpty { "Owner" }
        val phrase = passphrase.trim()
        if (phrase.length < 3) return "Usage: voice enroll <owner_name> | <voice_passphrase>"
        val hash = FullOsKernel.sha256Hex("jarvis_owner_voice:$phrase")
        ctx.getSharedPreferences(STARK_PREF, Context.MODE_PRIVATE).edit()
            .putString("owner_name", name)
            .putString("owner_voice_hash", hash)
            .putString("voice_strict", "1")
            .putString("owner_verified", "1")
            .apply()
        return "[J.A.R.V.I.S. Voice Lock Enrolled] Owner='$name' | strict_owner_mode=ON | others treated as GUEST_ASSIGNMENT."
    }

    fun voiceStrictMode(ctx: Context, mode: String): String {
        val on = mode.trim().lowercase() in listOf("on", "1", "true", "strict")
        val sp = ctx.getSharedPreferences(STARK_PREF, Context.MODE_PRIVATE)
        sp.edit()
            .putString("voice_strict", if (on) "1" else "0")
            .putString("owner_verified", if (on) "0" else "1")
            .apply()
        val owner = sp.getString("owner_name", "Owner") ?: "Owner"
        return if (on) {
            "[Voice Strict Mode ON] Only '$owner' verified voice/passphrase commands execute; others are flagged as GUEST_ASSIGNMENT."
        } else {
            "[Voice Strict Mode OFF] Direct command execution enabled."
        }
    }

    fun voiceAuthCommand(ctx: Context, spokenPassphrase: String): String {
        val sp = ctx.getSharedPreferences(STARK_PREF, Context.MODE_PRIVATE)
        val expected = sp.getString("owner_voice_hash", "") ?: ""
        val owner = sp.getString("owner_name", "Owner") ?: "Owner"
        if (expected.isEmpty()) return "[Voice Auth] No owner voice passphrase enrolled yet (use: voice enroll <name> | <phrase>)."
        val actual = FullOsKernel.sha256Hex("jarvis_owner_voice:${spokenPassphrase.trim()}")
        return if (actual == expected) {
            sp.edit().putString("owner_verified", "1").apply()
            "[Voice Verified: Welcome back, $owner] J.A.R.V.I.S. full authority unlocked."
        } else {
            FullOsKernelDenseCore.walAppend(ctx, "GUEST_ASSIGNMENT_REJECTED input_hash=${FullOsKernel.sha256Hex(spokenPassphrase).take(12)}")
            "[GUEST_ASSIGNMENT MODE] Voice/passphrase does not match '$owner'. Treated as external assignment task — core OS commands restricted."
        }
    }

    fun isStrictBlocking(ctx: Context, lowCmd: String): Boolean {
        if (lowCmd.startsWith("voice ")) return false
        val sp = ctx.getSharedPreferences(STARK_PREF, Context.MODE_PRIVATE)
        val strict = sp.getString("voice_strict", "0") == "1"
        val verified = sp.getString("owner_verified", "1") == "1"
        return strict && !verified
    }

    fun setSuitProtocol(ctx: Context, suitName: String): String {
        val s = suitName.trim().uppercase()
        val (pwr, accent, desc) = when (s) {
            "MARK42", "MK42", "MK-XLII" -> Triple(100, "#00F0FF", "Autonomous Mark-XLII protocol engaged; full HUD & 1B King link active.")
            "STEALTH", "MARK15" -> Triple(80, "#22C55E", "Stealth signature profile active; low-noise diagnostics & local guard armed.")
            "OVERCHARGE", "TITAN" -> Triple(100, "#F59E0B", "Maximum arc output & overdrive routing enabled across subsystems.")
            "LAB", "WORKBENCH" -> Triple(95, "#38BDF8", "Diagnostic & code-studio workbench protocol active.")
            else -> return "Usage: suit <mark42|stealth|overcharge|lab>"
        }
        FullOsKernel.setMasterPower(ctx, pwr)
        AtomConfig.bulkSet(ctx, "suit.mode=$s | ui.accent=$accent | king.1b.priority=PRIMARY")
        FullOsKernelDenseCore.walAppend(ctx, "SUIT_PROTOCOL $s power=$pwr")
        return "[J.A.R.V.I.S. Suit Protocol: $s] $desc (Master Power=$pwr/100)"
    }

    fun arcRoute(ctx: Context, subsystem: String, allocation0To100: Int): String {
        val sub = subsystem.trim().lowercase()
        if (sub.isEmpty()) return "Usage: arc route <subsystem> <0..100>"
        val valClamped = allocation0To100.coerceIn(0, 100)
        FullOsKernel.setSubsystemCap(ctx, sub, valClamped)
        AtomConfig.setAtom(ctx, "arc.alloc.$sub", "$valClamped")
        return "[Arc Reactor Power Routing] $sub allocated to $valClamped/100"
    }

    fun starkSweep(ctx: Context): String {
        val heal = FullOsKernel_ImmortalHeal.healFull(ctx)
        val radar = FullOsKernelStarkRadar.radarScan(ctx)
        val fp = FullOsKernel_SovereignPulse.osFingerprint(ctx)
        return """
====================================================
   J.A.R.V.I.S. FULL TACTICAL SWEEP & DIAGNOSTICS
====================================================
$radar
$fp
$heal
====================================================
""".trimIndent()
    }

    fun runProtocol(ctx: Context, protoName: String): String {
        return when (protoName.trim().lowercase()) {
            "sentry" -> {
                val s = setSuitProtocol(ctx, "STEALTH")
                val g = voiceStrictMode(ctx, "on")
                "[PROTOCOL: SENTRY]\n$s\n$g"
            }
            "house_party", "overdrive" -> {
                val s = setSuitProtocol(ctx, "OVERCHARGE")
                val r = FullOsKernelOverdrive.runOverdrive(ctx)
                "[PROTOCOL: HOUSE_PARTY / OVERDRIVE]\n$s\n$r"
            }
            "clean_slate" -> {
                val h = FullOsKernel_ImmortalHeal.healFull(ctx)
                val db = FullOsKernelDbKernel.dbSyncWorkspace(ctx)
                "[PROTOCOL: CLEAN_SLATE]\n$h\n$db"
            }
            else -> "Usage: protocol <sentry|house_party|clean_slate>"
        }
    }
}
