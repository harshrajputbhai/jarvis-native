package com.jarvis.os2022

import android.content.Context

object FullOsKernel_Profiles {
    private const val PROF_PREF = "jarvis_2022_os_profiles"

    fun profileSave(ctx: Context, name: String): String {
        val k = name.trim().lowercase().replace(Regex("[^a-z0-9._-]"), "_")
        if (k.isEmpty()) return "Usage: profile save <profile_name>"
        val env = EnvMatrixEngine.activeEnv(ctx)
        val pwr = FullOsKernel.getMasterPower(ctx)
        val king1b = AtomConfig.getAtom(ctx, "king.1b.model", "llama3.2:1b")
        val shell = AtomConfig.getAtom(ctx, "ui.shell", "STARK_HUD")
        val snapshot = "env=$env|pwr=$pwr|king1b=$king1b|shell=$shell"
        ctx.getSharedPreferences(PROF_PREF, Context.MODE_PRIVATE).edit().putString(k, snapshot).apply()
        return "[OS Profile Saved] '$k' -> $snapshot"
    }

    fun profileLoad(ctx: Context, name: String): String {
        val k = name.trim().lowercase()
        val snap = ctx.getSharedPreferences(PROF_PREF, Context.MODE_PRIVATE).getString(k, null)
            ?: return "[OS Profile] '$k' not found. Use 'profile list'."
        val parts = snap.split("|").associate {
            val idx = it.indexOf('=')
            if (idx > 0) it.substring(0, idx) to it.substring(idx + 1) else "" to ""
        }
        parts["env"]?.takeIf { it.isNotBlank() }?.let { EnvMatrixEngine.setMode(ctx, it) }
        parts["pwr"]?.toIntOrNull()?.let { FullOsKernel.setMasterPower(ctx, it) }
        parts["king1b"]?.takeIf { it.isNotBlank() }?.let { AtomConfig.setAtom(ctx, "king.1b.model", it) }
        parts["shell"]?.takeIf { it.isNotBlank() }?.let { AtomConfig.setAtom(ctx, "ui.shell", it) }
        return "[OS Profile Loaded] '$k' restored ($snap)"
    }

    fun profileList(ctx: Context): String {
        val map = ctx.getSharedPreferences(PROF_PREF, Context.MODE_PRIVATE).all
        if (map.isEmpty()) return "[OS Profiles] None saved yet (use: profile save <name>)."
        return "[OS Profiles (${map.size})]\n" + map.entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "${it.key} => ${it.value}" }
    }
}
