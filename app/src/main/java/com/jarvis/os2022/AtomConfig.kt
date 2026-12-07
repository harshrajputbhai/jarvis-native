package com.jarvis.os2022

import android.content.Context

object AtomConfig {
    private const val PREF = "jarvis_2022_atoms"

    fun setAtom(ctx: Context, key: String, value: String) {
        val k = key.trim()
        if (k.isEmpty()) return
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(k, value.trim()).apply()
    }

    fun getAtom(ctx: Context, key: String, defaultVal: String = ""): String {
        val k = key.trim()
        if (k.isEmpty()) return defaultVal
        return ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(k, defaultVal) ?: defaultVal
    }

    fun allAtoms(ctx: Context): String {
        val map = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).all
        if (map.isEmpty()) return "No custom atoms set yet (defaults active)."
        return map.entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "${it.key} = ${it.value}" }
    }
}
