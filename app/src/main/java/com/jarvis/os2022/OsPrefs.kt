package com.jarvis.os2022

import android.content.Context

object OsPrefs {
    private const val PREF = "jarvis_2022_os"

    fun getPin(ctx: Context): String =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("pin", "") ?: ""

    fun setPin(ctx: Context, pin: String) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("pin", pin.trim()).apply()
    }

    fun getAccent(ctx: Context): String =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("accent", "#00F0FF") ?: "#00F0FF"

    fun setAccent(ctx: Context, hex: String) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString("accent", hex.trim()).apply()
    }

    fun appendLog(ctx: Context, line: String) {
        val sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val old = sp.getString("chat_log", "") ?: ""
        val next = (old + "\n" + line).takeLast(16000)
        sp.edit().putString("chat_log", next).apply()
    }

    fun getLog(ctx: Context): String =
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString("chat_log", "") ?: ""

    fun clearLog(ctx: Context) {
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().remove("chat_log").apply()
    }
}
