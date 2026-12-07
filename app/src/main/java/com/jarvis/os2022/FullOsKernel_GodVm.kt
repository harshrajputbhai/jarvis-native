package com.jarvis.os2022

import android.content.Context
import java.io.File

object FullOsKernelGodVm {
    private const val VM_PREF = "jarvis_2022_vm_spaces"
    private const val FEED_PREF = "jarvis_2022_live_feeds"

    private fun vmRootDir(ctx: Context): File {
        val d = File(PowerOsEngine.localWorkspaceDir(ctx), "vm_guests")
        if (!d.exists()) d.mkdirs()
        return d
    }

    fun vmCreate(ctx: Context, name: String, guestEnv: String = "AUTO"): String {
        val clean = name.trim().lowercase().replace(Regex("[^a-z0-9._-]"), "_")
        if (clean.isEmpty()) return "Usage: vm create <guest_name> [PC|ROOT|NON_ROOT|AUTO]"
        val envTag = guestEnv.trim().uppercase().ifEmpty { "AUTO" }
        val gDir = File(vmRootDir(ctx), clean)
        if (!gDir.exists()) gDir.mkdirs()
        File(gDir, "guest.meta").writeText("name=$clean\nenv=$envTag\nstatus=CREATED\n", Charsets.UTF_8)
        ctx.getSharedPreferences(VM_PREF, Context.MODE_PRIVATE).edit()
            .putString("guest_$clean", envTag)
            .putString("active_guest", clean)
            .apply()
        return "[Virtual OS Guest Created & Active] name=$clean | env=$envTag | dir=${gDir.absolutePath}"
    }

    fun vmSwitch(ctx: Context, name: String): String {
        val clean = name.trim().lowercase()
        val sp = ctx.getSharedPreferences(VM_PREF, Context.MODE_PRIVATE)
        val envTag = sp.getString("guest_$clean", null)
            ?: return "[VM Switch] Guest '$clean' not found. Use 'vm create $clean' or 'vm list'."
        sp.edit().putString("active_guest", clean).apply()
        when (envTag) {
            "PC", "ROOT", "NON_ROOT", "AUTO" -> EnvMatrixEngine.setMode(ctx, envTag)
        }
        return "[VM Switched -> $clean] env=$envTag | isolated_dir=${File(vmRootDir(ctx), clean).absolutePath}"
    }

    fun vmList(ctx: Context): String {
        val sp = ctx.getSharedPreferences(VM_PREF, Context.MODE_PRIVATE)
        val active = sp.getString("active_guest", "none") ?: "none"
        val guests = sp.all.entries
            .filter { it.key.startsWith("guest_") }
            .map { it.key.removePrefix("guest_") to (it.value?.toString() ?: "AUTO") }
            .sortedBy { it.first }
        if (guests.isEmpty()) return "[Virtual OS Guests] None yet (use: vm create <name> <env>)."
        return "[Virtual OS Guests (active=$active)]\n" + guests.joinToString("\n") { (n, e) ->
            val mark = if (n == active) "*" else " "
            "$mark $n [env=$e]"
        }
    }

    fun vmActiveName(ctx: Context): String =
        ctx.getSharedPreferences(VM_PREF, Context.MODE_PRIVATE).getString("active_guest", "base_host") ?: "base_host"

    fun feedSet(ctx: Context, key: String, urlOrTarget: String): String {
        val k = key.trim().lowercase()
        val u = urlOrTarget.trim()
        if (k.isEmpty() || u.isEmpty()) return "Usage: feed set <feed_key>=<live_url_or_path>"
        ctx.getSharedPreferences(FEED_PREF, Context.MODE_PRIVATE).edit().putString(k, u).apply()
        AtomConfig.setAtom(ctx, "feed.$k", u)
        if (k == "wiki") AtomConfig.setAtom(ctx, "wiki.source.url", u)
        return "[Live Mutable Feed Updated] $k => $u (no stale links; hot-swapped live)"
    }

    fun feedGet(ctx: Context, key: String): String {
        val k = key.trim().lowercase()
        val v = ctx.getSharedPreferences(FEED_PREF, Context.MODE_PRIVATE).getString(k, null)
            ?: AtomConfig.getAtom(ctx, "feed.$k", "")
        return "[Live Feed '$k'] -> ${if (v.isNotBlank()) v else "<not_set>"}"
    }

    fun feedList(ctx: Context): String {
        val map = ctx.getSharedPreferences(FEED_PREF, Context.MODE_PRIVATE).all
        if (map.isEmpty()) return "[Live Mutable Feeds] None set yet (use: feed set <key>=<url>)."
        return "[Live Mutable Feeds (${map.size})]\n" + map.entries.sortedBy { it.key.toString() }
            .joinToString("\n") { "${it.key} => ${it.value}" }
    }

    fun godAdapt(ctx: Context, profile: String): String {
        val p = profile.trim().lowercase().ifEmpty { "auto" }
        return when (p) {
            "pc" -> {
                FullOsKernelGlobalKing.kingCrown(ctx, "PC") + "\n" + AtomConfig.seedMicroAtoms(ctx, "pc")
            }
            "root" -> {
                FullOsKernelGlobalKing.kingCrown(ctx, "ROOT") + "\n" + AtomConfig.seedMicroAtoms(ctx, "stark")
            }
            "stealth" -> {
                FullOsKernel.setMasterPower(ctx, 85)
                AtomConfig.bulkSet(ctx, "ui.shell=STEALTH | ui.accent=#00FF88 | king.1b.priority=PRIMARY")
            }
            else -> {
                FullOsKernelGlobalKing.kingCrown(ctx, "AUTO") + "\n" + AtomConfig.seedMicroAtoms(ctx, "stark")
            }
        }
    }

    fun godStatus(ctx: Context): String {
        return """
====================================================
   JARVIS 2022 GOD-OS ADAPTIVE & VIRTUAL GUEST CORE
====================================================
Active VM Space : ${vmActiveName(ctx)}
Env / 0..100   : ${FullOsKernel.capReport(ctx)} | ${EnvMatrixEngine.statusReport(ctx)}
1B King Brain   : PRIMARY SOVEREIGN (offline/online | 0 hardcoded keys | BYO pool active)
Mutable Feeds   : Hot-swappable via 'feed set <key>=<url>' (stale links never locked)
VM Note         : Isolated guest spaces & env profiles ready; heavy x86/KVM hypervisor not claimed.
====================================================
""".trimIndent()
    }
}
