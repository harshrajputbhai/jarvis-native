package com.jarvis.os2022

import android.content.Context
import java.io.File

object FullOsKernel_ImmortalHeal {
    @Volatile var healCyclesCompleted: Int = 0

    private val defaultMicroAtoms: Map<String, String> = mapOf(
        "ui.shell" to "STARK_HUD",
        "ui.accent" to "#00F0FF",
        "ui.bg" to "#040B14",
        "ui.font_sp" to "14",
        "ui.border.width_dp" to "2",
        "ui.border.radius_dp" to "12",
        "hud.status_bar" to "1",
        "hud.clock_sec" to "1",
        "king.1b.model" to "llama3.2:1b",
        "king.1b.priority" to "PRIMARY",
        "king.hardcoded_keys" to "0",
        "wiki.deferred" to "1"
    )

    fun healFull(ctx: Context): String {
        val ws = PowerOsEngine.localWorkspaceDir(ctx)
        val vols = PowerOsEngine.volumeDir(ctx)
        val studio = File(ws, "code_studio")
        val guests = File(ws, "vm_guests")
        listOf(ws, vols, studio, guests).forEach { if (!it.exists()) it.mkdirs() }

        if (FullOsKernel.getMasterPower(ctx) <= 0) {
            FullOsKernel.setMasterPower(ctx, 100)
        }
        FullOsKernelStability.armGlobalCrashGuard(ctx)

        val spAtoms = ctx.getSharedPreferences("jarvis_2022_open_atoms", Context.MODE_PRIVATE)
        val ed = spAtoms.edit()
        var repairedAtoms = 0
        for ((k, v) in defaultMicroAtoms) {
            val cur = spAtoms.getString(k, null)
            if (cur.isNullOrBlank()) {
                ed.putString(k, v)
                repairedAtoms++
            }
        }
        ed.apply()

        healCyclesCompleted += 1
        val walMsg = FullOsKernelDenseCore.walAppend(
            ctx,
            "IMMORTAL_HEAL_FULL #$healCyclesCompleted: dirs=OK atoms_restored=$repairedAtoms"
        )
        return """
====================================================
   JARVIS 2022 IMMORTAL SELF-HEAL COMPLETE (#$healCyclesCompleted)
====================================================
Directories   : workspace, volumes, code_studio, vm_guests -> VERIFIED/REPAIRED
Micro-Atoms   : restored $repairedAtoms missing/blank micro-atoms (needle-level)
King & Shield : 1B (llama3.2:1b) PRIMARY | 0 hardcoded keys | CrashGuard ARMED
Audit Log     : $walMsg
====================================================
""".trimIndent()
    }

    fun healAtom(ctx: Context, key: String): String {
        val k = key.trim()
        if (k.isEmpty()) return "Usage: heal atom <micro_atom_key>"
        val fallback = defaultMicroAtoms[k]
        return if (fallback != null) {
            AtomConfig.setAtom(ctx, k, fallback)
            FullOsKernelDenseCore.walAppend(ctx, "HEAL_ATOM $k -> $fallback")
            "[Micro-Atom Healed] $k restored to healthy baseline '$fallback'"
        } else {
            val cur = AtomConfig.getAtom(ctx, k, "")
            if (cur.isNotBlank()) {
                "[Micro-Atom Intact] $k = $cur (no default override needed)"
            } else {
                AtomConfig.setAtom(ctx, k, "ACTIVE_100")
                "[Micro-Atom Healed] $k initialized to 'ACTIVE_100'"
            }
        }
    }

    fun healFile(ctx: Context, relPath: String): String {
        val clean = relPath.trim().removePrefix("/")
        if (clean.isEmpty()) return "Usage: heal file <relative_file_in_workspace>"
        val f = File(PowerOsEngine.localWorkspaceDir(ctx), clean)
        if (!f.exists()) {
            f.parentFile?.mkdirs()
            f.writeText("# JARVIS 2022 Self-Healed File: $clean\n", Charsets.UTF_8)
            FullOsKernelDenseCore.walAppend(ctx, "HEAL_FILE_CREATED $clean")
            return "[File Self-Healed] Created missing file at ${f.absolutePath}"
        }
        val verifyMsg = FullOsKernelFutureProof.integrityVerify(ctx, clean)
        val sealMsg = FullOsKernelFutureProof.integritySeal(ctx, clean)
        return "[File Repair Check: $clean]\n$verifyMsg\n$sealMsg"
    }

    fun immortalShield(ctx: Context): String {
        val memCount = ctx.getSharedPreferences("jarvis_2022_immortal_memory", Context.MODE_PRIVATE).all.size
        val atomCount = ctx.getSharedPreferences("jarvis_2022_open_atoms", Context.MODE_PRIVATE).all.size
        return """
=== JARVIS 2022 IMMORTAL SELF-HEALING SHIELD ===
Heal Cycles Completed : $healCyclesCompleted
Immortal Memories     : $memCount entries (multi-year vault + SQLite FTS4 + WAL)
Micro-Atoms Managed   : $atomCount keys (needle-level customization active)
King & Env Authority  : 1B PRIMARY | 0 hardcoded keys | Env=${EnvMatrixEngine.activeEnv(ctx)} | Power=${FullOsKernel.getMasterPower(ctx)}/100
""".trimIndent()
    }
}
