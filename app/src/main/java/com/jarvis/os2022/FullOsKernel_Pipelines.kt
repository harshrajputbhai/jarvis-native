package com.jarvis.os2022

import android.content.Context

object FullOsKernel_Pipelines {
    private const val PIPE_PREF = "jarvis_2022_pipelines"

    fun pipelineSave(ctx: Context, name: String, stepsSpec: String): String {
        val k = name.trim().lowercase().replace(Regex("[^a-z0-9._-]"), "_")
        val steps = stepsSpec.trim()
        if (k.isEmpty() || steps.isEmpty()) return "Usage: pipeline save <name> | <cmd1 ; cmd2 ; ...>"
        ctx.getSharedPreferences(PIPE_PREF, Context.MODE_PRIVATE).edit().putString(k, steps).apply()
        return "[Pipeline Saved] '$k' => $steps"
    }

    fun pipelineGetSteps(ctx: Context, name: String): List<String> {
        val k = name.trim().lowercase()
        val raw = ctx.getSharedPreferences(PIPE_PREF, Context.MODE_PRIVATE).getString(k, null) ?: return emptyList()
        return raw.split(";").map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun pipelineList(ctx: Context): String {
        val map = ctx.getSharedPreferences(PIPE_PREF, Context.MODE_PRIVATE).all
        if (map.isEmpty()) return "[Pipelines] None saved yet (use: pipeline save <name> | <cmd1 ; cmd2>)."
        return "[Pipelines (${map.size})]\n" + map.entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "• ${it.key} => ${it.value}" }
    }
}
