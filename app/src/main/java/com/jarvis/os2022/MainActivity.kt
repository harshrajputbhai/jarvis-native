package com.jarvis.os2022
import com.jarvis.os2022.R
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.concurrent.thread
class MainActivity : Activity() {
    private val reqVoice = 702
    private var currentProfile = "iOS"
    private var unlocked = false
    private var tts: TextToSpeech? = null
    private var voiceEnabled = false
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        PowerOsEngine.localWorkspaceDir(this)
        FullOsKernelStability.armGlobalCrashGuard(this)
        handleIncomingSystemIntent(intent)
        tts = TextToSpeech(this) { status -> if (status == TextToSpeech.SUCCESS) { tts?.language = Locale.US } }
        val root = findViewById<LinearLayout>(R.id.rootJarvis)
        val island = findViewById<TextView>(R.id.tvIsland)
        val feed = findViewById<TextView>(R.id.tvFeed)
        val cmdInput = findViewById<EditText>(R.id.etCommand)
        val savedHistory = OsPrefs.getLog(this)
        if (savedHistory.isNotBlank()) {
            feed.text = savedHistory.trim()
        }
        fun applyAtoms() {
            val accent = AtomConfig.getAtom(this, "ui.accent", OsPrefs.getAccent(this))
            val fontSp = AtomConfig.getAtom(this, "ui.font_sp", "13").toFloatOrNull()?.coerceIn(10f, 24f) ?: 13f
            val hudBanner = AtomConfig.getAtom(this, "hud.title", "JARVIS 2022 • $currentProfile • Full OS #1 (1B+BYO)")
            try {
                island.setTextColor(Color.parseColor(accent))
            } catch (_: Exception) {
                island.setTextColor(Color.parseColor("#00F0FF"))
            }
            feed.textSize = fontSp
            island.text = hudBanner
        }
        applyAtoms()
        fun speakOut(msg: String) {
            if (voiceEnabled && msg.isNotBlank()) {
                tts?.speak(msg.take(280), TextToSpeech.QUEUE_FLUSH, null, "jarvis_utt")
            }
        }
        fun logLine(text: String) {
            feed.append("\n$text")
            OsPrefs.appendLog(this, text)
        }
        fun postBridge(path: String, jsonBody: String, onDone: (String) -> Unit) = thread {
            try {
                val conn = (URL("http://127.0.0.1:8765$path").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 3000
                    readTimeout = 25000
                    setRequestProperty("Content-Type", "application/json")
                }
                OutputStreamWriter(conn.outputStream).use {
                    it.write(jsonBody)
                    it.flush()
                }
                val raw = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                val reply = org.json.JSONObject(raw).optString("reply", raw)
                runOnUiThread { onDone(reply) }
            } catch (e: Exception) {
                runOnUiThread { onDone("Bridge notice: ${e.message}") }
            }
        }
        fun executeSingleCommand(q: String) {
            val low = q.lowercase()
            when {
                low == "atom list" -> {
                    logLine("[Atoms]\n${this.getSharedPreferences("jarvis_2022_open_atoms", android.content.Context.MODE_PRIVATE).all}")
                    return
                }
                low.startsWith("atom set ") -> {
                    val rest = q.substring(9).trim()
                    val eq = rest.indexOf('=')
                    if (eq > 0) {
                        val k = rest.substring(0, eq).trim()
                        val v = rest.substring(eq + 1).trim()
                        AtomConfig.setAtom(this, k, v)
                        if (k == "ui.accent") OsPrefs.setAccent(this, v)
                        applyAtoms()
                        logLine("[Atom Set] $k = $v")
                    } else {
                        logLine("Usage: atom set key=value")
                    }
                    return
                }
                low.startsWith("atom get ") -> {
                    val k = q.substring(9).trim()
                    logLine("[Atom Get] $k = ${AtomConfig.getAtom(this, k, "<unset>")}")
                    return
                }
                low.startsWith("voice enroll ") -> {
                    val rest = q.substring(13)
                    val bar = rest.indexOf('|')
                    if (bar > 0) {
                        logLine(FullOsKernel_IronManMax.voiceEnroll(this, rest.substring(0, bar), rest.substring(bar + 1)))
                    } else {
                        logLine("Usage: voice enroll <owner_name> | <voice_passphrase>")
                    }
                    return
                }
                low.startsWith("voice strict ") -> {
                    logLine(FullOsKernel_IronManMax.voiceStrictMode(this, q.substring(13)))
                    return
                }
                low.startsWith("voice auth ") -> {
                    logLine(FullOsKernel_IronManMax.voiceAuthCommand(this, q.substring(11)))
                    return
                }
                low.startsWith("suit ") -> {
                    logLine(FullOsKernel_IronManMax.setSuitProtocol(this, q.substring(5)))
                    applyAtoms()
                    return
                }
                low.startsWith("arc route ") -> {
                    val parts = q.substring(10).trim().split(Regex("\\s+"))
                    if (parts.size >= 2) {
                        val capVal = parts[1].toIntOrNull() ?: 100
                        logLine(FullOsKernel_IronManMax.arcRoute(this, parts[0], capVal))
                    } else {
                        logLine("Usage: arc route <subsystem> <0..100>")
                    }
                    return
                }
                low == "stark sweep" -> {
                    FullOsKernelSmoothCore.runAsync(
                        task = { FullOsKernel_IronManMax.starkSweep(this) },
                        onDone = { out ->
                            applyAtoms()
                            logLine(out)
                        }
                    )
                    return
                }
                low.startsWith("protocol ") -> {
                    FullOsKernelSmoothCore.runAsync(
                        task = { FullOsKernel_IronManMax.runProtocol(this, q.substring(9)) },
                        onDone = { out ->
                            applyAtoms()
                            logLine(out)
                        }
                    )
                    return
                }
                low == "model status" || low == "model" -> {
                    logLine(FullOsKernel_GlobalNo1.modelStatus(this))
                    return
                }
                low.startsWith("model route ") -> {
                    val rest = q.substring(12).trim()
                    val spIdx = rest.indexOf(' ')
                    val rMode = if (spIdx > 0) rest.substring(0, spIdx) else rest
                    val rTarget = if (spIdx > 0) rest.substring(spIdx + 1).trim() else ""
                    logLine(FullOsKernel_GlobalNo1.modelRouteSet(this, rMode, rTarget))
                    return
                }
                low == "job list" -> {
                    logLine(FullOsKernel_GlobalNo1.jobList(this))
                    return
                }
                low.startsWith("job add ") -> {
                    val rest = q.substring(8)
                    val bar = rest.indexOf('|')
                    if (bar > 0) {
                        logLine(FullOsKernel_GlobalNo1.jobAdd(this, rest.substring(0, bar), rest.substring(bar + 1)))
                    } else {
                        logLine("Usage: job add <job_name> | <command>")
                    }
                    return
                }
                low == "job run_next" || low == "job next" -> {
                    val popped = FullOsKernel_GlobalNo1.jobPopNext(this)
                    if (popped != null) {
                        logLine("[Job Execute ${popped.first}] -> ${popped.second}")
                        executeSingleCommand(popped.second)
                    } else {
                        logLine("[Job Queue] No QUEUED jobs pending.")
                    }
                    return
                }
                low == "os build_report" || low == "build report" -> {
                    logLine(FullOsKernel_BuildAudit.buildReport(this))
                    return
                }
                low == "base status" || low == "base" -> {
                    logLine(FullOsKernel_EnterpriseBase.baseStatus(this))
                    return
                }
                low.startsWith("flight tail") -> {
                    val n = if (q.length > 11) q.substring(11).trim().toIntOrNull() ?: 25 else 25
                    logLine(FullOsKernel_EnterpriseBase.flightTail(this, n))
                    return
                }
                low == "os selftest" || low == "selftest" -> {
                    FullOsKernelSmoothCore.runAsync(
                        task = { FullOsKernel_GlobalNo1.runSelfTest(this) },
                        onDone = { out -> logLine(out) }
                    )
                    return
                }
                low == "vault list" -> {
                    logLine(PowerOsEngine.vaultList(this))
                    return
                }
                low.startsWith("vault read ") -> {
                    logLine(PowerOsEngine.vaultRead(this, q.substring(11).trim()))
                    return
                }
                low.startsWith("vault save ") -> {
                    val rest = q.substring(11).trim()
                    val sp = rest.indexOf(' ')
                    if (sp > 0) {
                        logLine(PowerOsEngine.vaultSave(this, rest.substring(0, sp).trim(), rest.substring(sp + 1).trim()))
                    } else {
                        logLine("Usage: vault save <tag> <text>")
                    }
                    return
                }
                low == "pack list" -> {
                    logLine(PowerOsEngine.packList(this))
                    return
                }
                low.startsWith("pack search ") -> {
                    logLine(PowerOsEngine.packSearch(this, q.substring(12).trim()))
                    return
                }
                low.startsWith("pack write ") || low.startsWith("pack append ") -> {
                    val isAppend = low.startsWith("pack append ")
                    val rest = q.substring(if (isAppend) 12 else 11).trim()
                    val sp = rest.indexOf(' ')
                    if (sp > 0) {
                        logLine(PowerOsEngine.packWrite(this, rest.substring(0, sp).trim(), rest.substring(sp + 1).trim(), isAppend))
                    } else {
                        logLine("Usage: pack write|append <name> <text>")
                    }
                    return
                }
                low == "rule list" -> {
                    logLine(PowerOsEngine.ruleList(this))
                    return
                }
                low.startsWith("rule add ") -> {
                    val rest = q.substring(9).trim()
                    val eq = rest.indexOf('=')
                    if (eq > 0) {
                        logLine(PowerOsEngine.ruleAdd(this, rest.substring(0, eq), rest.substring(eq + 1)))
                    } else {
                        logLine("Usage: rule add <event>=<command>")
                    }
                    return
                }
                low.startsWith("rule fire ") -> {
                    val ev = q.substring(10).trim()
                    val bound = PowerOsEngine.ruleGet(this, ev)
                    if (bound != null) {
                        logLine("[Rule Fired:$ev] -> $bound")
                        for (step in bound.split(";;").map { it.trim() }.filter { it.isNotEmpty() }) {
                            executeSingleCommand(step)
                        }
                    } else {
                        logLine("[Rule] No rule bound to '$ev'")
                    }
                    return
                }
                low == "task list" -> {
                    logLine(FullOsKernel.taskList(this))
                    return
                }
                low.startsWith("task add ") -> {
                    logLine(FullOsKernel.taskAdd(this, q.substring(9)))
                    return
                }
                low == "task run" -> {
                    val batch = FullOsKernel.taskPopAll(this)
                    if (batch.isEmpty()) {
                        logLine("[Task Runner] Queue empty.")
                    } else {
                        logLine("[Task Runner] Running ${batch.size} queued tasks...")
                        for ((tid, step) in batch) {
                            logLine("[$tid] $step")
                            executeSingleCommand(step)
                        }
                    }
                    return
                }
                low == "drift scan" -> {
                    logLine(FullOsKernel_Singularity.driftScan(this))
                    return
                }
                low == "lockdown arm" -> {
                    logLine(FullOsKernel_Singularity.lockdownArm(this))
                    return
                }
                low == "lockdown status" -> {
                    logLine(FullOsKernel_Singularity.lockdownStatus(this))
                    return
                }
                low.startsWith("broadcast ") -> {
                    val items = q.substring(10).split(";").map { it.trim() }.filter { it.isNotEmpty() }
                    if (items.isEmpty()) {
                        logLine("Usage: broadcast <cmd1 ; cmd2 ; ...>")
                    } else {
                        logLine("[Broadcast Dispatch] fanning out ${items.size} command(s)...")
                        for (it in items) {
                            executeSingleCommand(it)
                        }
                    }
                    return
                }
                low == "apex singularity" || low == "singularity" -> {
                    FullOsKernelSmoothCore.runAsync(
                        task = { FullOsKernel_Singularity.singularityReport(this) },
                        onDone = { out -> logLine(out) }
                    )
                    return
                }
                low == "atom validate" -> {
                    logLine(FullOsKernel_ReleaseSeal.atomValidate(this))
                    applyAtoms()
                    return
                }
                low.startsWith("plan ") -> {
                    logLine(FullOsKernel_ReleaseSeal.planCommand(this, q.substring(5)))
                    return
                }
                low == "session uptime" || low == "uptime" -> {
                    logLine(FullOsKernel_ReleaseSeal.sessionUptime(this))
                    return
                }
                low == "os seal_release" || low == "seal release" -> {
                    FullOsKernelSmoothCore.runAsync(
                        task = { FullOsKernel_ReleaseSeal.sealRelease(this) },
                        onDone = { out ->
                            applyAtoms()
                            logLine(out)
                        }
                    )
                    return
                }
                low.startsWith("hud preset ") -> {
                    logLine(FullOsKernel_ApexV2.hudPreset(this, q.substring(11)))
                    applyAtoms()
                    return
                }
                low == "sec audit" -> {
                    logLine(FullOsKernel_ApexV2.secAudit(this))
                    return
                }
                low == "os index" || low == "cmd index" -> {
                    logLine(FullOsKernel_ApexV2.masterIndex())
                    return
                }
                low.startsWith("retry ") -> {
                    val rest = q.substring(6)
                    val bar = rest.indexOf('|')
                    if (bar > 0) {
                        val tries = rest.substring(0, bar).trim().toIntOrNull()?.coerceIn(1, 5) ?: 2
                        val targetCmd = rest.substring(bar + 1).trim()
                        logLine("[Retry Engine] executing '$targetCmd' up to $tries attempt(s)...")
                        for (attempt in 1..tries) {
                            logLine("[Attempt $attempt/$tries] -> $targetCmd")
                            executeSingleCommand(targetCmd)
                        }
                    } else {
                        logLine("Usage: retry <1..5> | <command>")
                    }
                    return
                }
                low == "sys telemetry" || low == "telemetry" -> {
                    logLine(FullOsKernel_OmegaCore.liveTelemetry(this))
                    return
                }
                low.startsWith("os export_bundle") -> {
                    val fn = if (q.length > 16) q.substring(16).trim() else "jarvis_2022_portable_state.bundle"
                    logLine(FullOsKernel_OmegaCore.exportPortableBundle(this, fn))
                    return
                }
                low.startsWith("os import_bundle ") -> {
                    logLine(FullOsKernel_OmegaCore.importPortableBundle(this, q.substring(17)))
                    applyAtoms()
                    return
                }
                low.startsWith("cron every ") -> {
                    val rest = q.substring(11)
                    val bar = rest.indexOf('|')
                    if (bar > 0) {
                        val sec = rest.substring(0, bar).trim().toIntOrNull() ?: 30
                        val cCmd = rest.substring(bar + 1).trim()
                        logLine(FullOsKernel_OmegaCore.cronStart(this, sec, cCmd) { step ->
                            executeSingleCommand(step)
                        })
                    } else {
                        logLine("Usage: cron every <sec_5..3600> | <command>")
                    }
                    return
                }
                low == "cron status" -> {
                    logLine(FullOsKernel_OmegaCore.cronStatus())
                    return
                }
                low == "cron stop" -> {
                    logLine(FullOsKernel_OmegaCore.cronStop())
                    return
                }
                low == "jarvis god_mode" || low == "god mode" -> {
                    FullOsKernelSmoothCore.runAsync(
                        task = { FullOsKernel_OmegaCore.godModeEngage(this) },
                        onDone = { out ->
                            applyAtoms()
                            logLine(out)
                        }
                    )
                    return
                }
                low.startsWith("chaos drill ") -> {
                    logLine(FullOsKernel_DeadlyApex.chaosDrill(this, q.substring(12)))
                    applyAtoms()
                    return
                }
                low == "rule list" -> {
                    logLine(FullOsKernel_DeadlyApex.ruleList(this))
                    return
                }
                low.startsWith("rule add ") -> {
                    val parts = q.substring(9).split("|", limit = 3)
                    if (parts.size >= 3) {
                        logLine(FullOsKernel_DeadlyApex.ruleAdd(this, parts[0], parts[1], parts[2]))
                    } else {
                        logLine("Usage: rule add <id> | <condition> | <action_cmd>")
                    }
                    return
                }
                low == "rule eval" -> {
                    val hits = FullOsKernel_DeadlyApex.ruleEvaluate(this)
                    if (hits.isEmpty()) {
                        logLine("[Rule Eval] 0 rules matched current state.")
                    } else {
                        logLine("[Rule Eval] ${hits.size} rule(s) matched — executing...")
                        for ((rId, rCmd) in hits) {
                            logLine("[Rule Triggered: $rId] -> $rCmd")
                            executeSingleCommand(rCmd)
                        }
                    }
                    return
                }
                low == "apex correlate" -> {
                    logLine(FullOsKernel_DeadlyApex.correlateApex(this))
                    return
                }
                low == "apex strike" -> {
                    FullOsKernelSmoothCore.runAsync(
                        task = { FullOsKernel_DeadlyApex.apexStrike(this) },
                        onDone = { out ->
                            applyAtoms()
                            logLine(out)
                        }
                    )
                    return
                }
                low == "pipeline list" -> {
                    logLine(FullOsKernel_Pipelines.pipelineList(this))
                    return
                }
                low.startsWith("pipeline save ") -> {
                    val rest = q.substring(14)
                    val bar = rest.indexOf('|')
                    if (bar > 0) {
                        logLine(FullOsKernel_Pipelines.pipelineSave(this, rest.substring(0, bar), rest.substring(bar + 1)))
                    } else {
                        logLine("Usage: pipeline save <name> | <cmd1 ; cmd2 ; ...>")
                    }
                    return
                }
                low.startsWith("pipeline run ") -> {
                    val pName = q.substring(13).trim()
                    val steps = FullOsKernel_Pipelines.pipelineGetSteps(this, pName)
                    if (steps.isEmpty()) {
                        logLine("[Pipeline] '$pName' not found or empty.")
                    } else {
                        logLine("[Pipeline Run: $pName] executing ${steps.size} steps...")
                        for (st in steps) {
                            executeSingleCommand(st)
                        }
                    }
                    return
                }
                low.startsWith("chain ") -> {
                    val parts = q.substring(6).split(";").map { it.trim() }.filter { it.isNotEmpty() }
                    if (parts.isEmpty()) {
                        logLine("Usage: chain <cmd1 ; cmd2 ; ...>")
                    } else {
                        logLine("[Chain Run] executing ${parts.size} commands...")
                        for (c in parts) {
                            executeSingleCommand(c)
                        }
                    }
                    return
                }
                low == "os max_ready" || low == "max ready" -> {
                    FullOsKernelSmoothCore.runAsync(
                        task = { FullOsKernel_MaxReady.maxReadyReport(this) },
                        onDone = { out ->
                            applyAtoms()
                            logLine(out)
                        }
                    )
                    return
                }
                low.startsWith("state diff ") -> {
                    logLine(FullOsKernel_DeepAudit.stateDiff(this, q.substring(11)))
                    return
                }
                low == "bridge check" -> {
                    logLine(FullOsKernel_DeepAudit.bridgeCheck(this))
                    return
                }
                low == "snap list" -> {
                    logLine(FullOsKernel.snapList(this))
                    return
                }
                low.startsWith("snap save ") -> {
                    logLine(FullOsKernel.snapSave(this, q.substring(10)))
                    return
                }
                low.startsWith("snap load ") -> {
                    val sName = q.substring(10).trim()
                    val loaded = FullOsKernel.snapLoad(this, sName)
                    if (loaded != null) {
                        applyAtoms()
                        logLine("[Snapshot Loaded '$sName'] $loaded")
                    } else {
                        logLine("[Snapshot] '$sName' not found.")
                    }
                    return
                }
                low.startsWith("event emit ") -> {
                    val evName = q.substring(11).trim().lowercase()
                    logLine("[Event Emitted] $evName")
                    val bound = PowerOsEngine.ruleGet(this, evName)
                    if (!bound.isNullOrBlank()) {
                        for (step in bound.split(";;").map { it.trim() }.filter { it.isNotEmpty() }) {
                            executeSingleCommand(step)
                        }
                    }
                    return
                }
                low == "env status" -> {
                    logLine(EnvMatrixEngine.statusReport(this))
                    return
                }
                low.startsWith("env mode ") -> {
                    logLine(EnvMatrixEngine.setMode(this, q.substring(9)))
                    applyAtoms()
                    return
                }
                low.startsWith("env level ") -> {
                    val parts = q.substring(10).trim().split(Regex("\\s+"))
                    if (parts.size >= 2) {
                        val lvl = parts[1].toIntOrNull() ?: 100
                        logLine(EnvMatrixEngine.setLevel(this, parts[0], lvl))
                    } else {
                        logLine("Usage: env level <non_root|root|pc> <0..100>")
                    }
                    return
                }
                low.startsWith("env atom ") -> {
                    val rest = q.substring(9).trim()
                    val eq = rest.indexOf('=')
                    if (eq > 0) {
                        logLine(EnvMatrixEngine.dispatchEnvAtom(this, rest.substring(0, eq), rest.substring(eq + 1)))
                    } else {
                        logLine("Usage: env atom <name>=<value>")
                    }
                    return
                }
                low == "jarvis caps" -> {
                    logLine(FullOsKernel.capReport(this))
                    return
                }
                low.startsWith("jarvis power ") -> {
                    val v = q.substring(13).trim().toIntOrNull() ?: 100
                    logLine(FullOsKernel.setMasterPower(this, v))
                    return
                }
                low.startsWith("jarvis cap ") -> {
                    val parts = q.substring(11).trim().split(Regex("\\s+"))
                    if (parts.size >= 2) {
                        val v = parts[1].toIntOrNull() ?: 100
                        logLine(FullOsKernel.setSubsystemCap(this, parts[0], v))
                    } else {
                        logLine("Usage: jarvis cap <subsystem> <0..100>")
                    }
                    return
                }
                low.startsWith("jarvis autopilot ") -> {
                    val goal = q.substring(17).trim()
                    val pwr = FullOsKernel.getMasterPower(this)
                    val env = EnvMatrixEngine.activeEnv(this)
                    logLine("[JARVIS Autopilot @ power=$pwr/100 | env=$env] Goal='$goal'")
                    logLine(FullOsKernel.taskAdd(this, "jarvis brief"))
                    logLine(FullOsKernel.taskAdd(this, "osint offline $goal"))
                    logLine(FullOsKernel.taskAdd(this, "kb ask $goal"))
                    logLine("Run 'task run' to execute autopilot plan.")
                    return
                }
                low.startsWith("osint offline ") -> {
                    logLine(FullOsKernel.osintOffline(this, q.substring(14)))
                    return
                }
                low.startsWith("osint online ") -> {
                    val eff = FullOsKernel.getSubsystemCap(this, "osint")
                    if (eff == 0) {
                        logLine("[OSINT Gated] osint authority is 0/100.")
                        return
                    }
                    val tgt = q.substring(13).trim()
                    val payload = """{"target":${org.json.JSONObject.quote(tgt)}}"""
                    postBridge("/osint", payload) { res ->
                        logLine(res)
                    }
                    return
                }
                low == "jarvis brief" -> {
                    logLine(FullOsKernel.jarvisBrief(this))
                    return
                }
                low == "help" || low == "?" -> {
                    logLine(FullOsKernelExt.fullCommandHelp())
                    return
                }
                low == "os bench" -> {
                    val res = FullOsKernelExt.runOsBenchmark(this)
                    logLine(res)
                    speakOut(res)
                    return
                }
                low == "voice on" -> {
                    voiceEnabled = true
                    logLine("[JARVIS Voice TTS] ENABLED")
                    speakOut("JARVIS voice synthesis online.")
                    return
                }
                low == "voice off" -> {
                    voiceEnabled = false
                    tts?.stop()
                    logLine("[JARVIS Voice TTS] MUTED")
                    return
                }
                low.startsWith("say ") -> {
                    val msg = q.substring(4).trim()
                    logLine("[JARVIS Say] $msg")
                    tts?.speak(msg.take(280), TextToSpeech.QUEUE_FLUSH, null, "jarvis_say")
                    return
                }
                low.startsWith("vault seal ") -> {
                    val rest = q.substring(11).trim()
                    val sp = rest.indexOf(' ')
                    if (sp > 0) {
                        logLine(FullOsKernelExt.vaultSeal(this, rest.substring(0, sp), rest.substring(sp + 1)))
                    } else {
                        logLine("Usage: vault seal <tag> <secret>")
                    }
                    return
                }
                low.startsWith("vault unseal ") -> {
                    logLine(FullOsKernelExt.vaultUnseal(this, q.substring(13)))
                    return
                }
                low.startsWith("atom tree") -> {
                    val pfx = if (q.length > 9) q.substring(9).trim() else ""
                    logLine(AtomConfig.atomTree(this, pfx))
                    return
                }
                low.startsWith("atom clone ") -> {
                    val parts = q.substring(11).trim().split(Regex("\\s+"))
                    if (parts.size >= 2) {
                        logLine(AtomConfig.cloneBranch(this, parts[0], parts[1]))
                        applyAtoms()
                    } else {
                        logLine("Usage: atom clone <src.branch> <dst.branch>")
                    }
                    return
                }
                low.startsWith("atom seed ") -> {
                    logLine(AtomConfig.seedMicroAtoms(this, q.substring(10)))
                    applyAtoms()
                    return
                }
                low.startsWith("ui mode ") -> {
                    logLine(AtomConfig.seedMicroAtoms(this, q.substring(8)))
                    applyAtoms()
                    return
                }
                low.startsWith("atom import ") -> {
                    logLine(AtomConfig.importFromFile(this, q.substring(12)))
                    applyAtoms()
                    return
                }
                low.startsWith("atom export") -> {
                    val fn = if (q.length > 11) q.substring(11).trim() else "atoms_export.txt"
                    logLine(AtomConfig.exportToFile(this, fn))
                    return
                }
                low.startsWith("atom bulk ") -> {
                    logLine(AtomConfig.bulkSet(this, q.substring(10)))
                    applyAtoms()
                    return
                }
                low.startsWith("atom inspect") -> {
                    val pfx = if (q.length > 12) q.substring(12).trim() else ""
                    logLine(AtomConfig.inspectAtoms(this, pfx))
                    return
                }
                low.startsWith("atom delete ") -> {
                    logLine(AtomConfig.deleteAtom(this, q.substring(12)))
                    applyAtoms()
                    return
                }
                low == "ckpt list" -> {
                    logLine(FullOsKernelExt.ckptList(this))
                    return
                }
                low.startsWith("ckpt save ") -> {
                    val rest = q.substring(10).trim()
                    val sp = rest.indexOf(' ')
                    if (sp > 0) {
                        logLine(FullOsKernelExt.ckptSave(this, rest.substring(0, sp), rest.substring(sp + 1)))
                    } else {
                        logLine("Usage: ckpt save <job> <pointer>")
                    }
                    return
                }
                low.startsWith("ckpt resume ") -> {
                    val job = q.substring(12).trim()
                    val ptr = FullOsKernelExt.ckptGet(this, job)
                    if (!ptr.isNullOrBlank()) {
                        logLine("[Checkpoint Resume:$job] -> $ptr")
                        for (step in ptr.split(";;").map { it.trim() }.filter { it.isNotEmpty() }) {
                            executeSingleCommand(step)
                        }
                    } else {
                        logLine("[Checkpoint] '$job' not found.")
                    }
                    return
                }
                low == "bm list" -> {
                    logLine(FullOsKernelExt.bmList(this))
                    return
                }
                low.startsWith("bm add ") -> {
                    val rest = q.substring(7).trim()
                    val sp = rest.indexOf(' ')
                    if (sp > 0) {
                        logLine(FullOsKernelExt.bmAdd(this, rest.substring(0, sp), rest.substring(sp + 1)))
                    } else {
                        logLine("Usage: bm add <tag> <note>")
                    }
                    return
                }
                low.startsWith("bm get ") -> {
                    logLine(FullOsKernelExt.bmGet(this, q.substring(7)))
                    return
                }
                low.startsWith("preset apply ") -> {
                    logLine(FullOsKernelExt.applyPreset(this, q.substring(13)))
                    applyAtoms()
                    return
                }
                low == "pkg bootstrap" -> {
                    logLine(FullOsKernelEthSecPkg.pkgBootstrap(this))
                    return
                }
                low == "pkg list" -> {
                    logLine(FullOsKernelEthSecPkg.pkgList(this))
                    return
                }
                low.startsWith("pkg install ") -> {
                    val rest = q.substring(12).trim()
                    val eq = rest.indexOf('=')
                    if (eq > 0) {
                        logLine(FullOsKernelEthSecPkg.pkgInstall(this, rest.substring(0, eq), rest.substring(eq + 1)))
                    } else {
                        logLine("Usage: pkg install <name>=<command>")
                    }
                    return
                }
                low.startsWith("pkg remove ") -> {
                    logLine(FullOsKernelEthSecPkg.pkgRemove(this, q.substring(11)))
                    return
                }
                low.startsWith("pkg run ") -> {
                    val pName = q.substring(8).trim()
                    val body = FullOsKernelEthSecPkg.pkgGet(this, pName)
                    if (!body.isNullOrBlank()) {
                        logLine("[OS Package Run:$pName] -> $body")
                        for (step in body.split(";;").map { it.trim() }.filter { it.isNotEmpty() }) {
                            executeSingleCommand(step)
                        }
                    } else {
                        logLine("[OS Package] '$pName' not installed.")
                    }
                    return
                }
                low.startsWith("ethsec encode b64 ") -> {
                    logLine(FullOsKernelEthSecPkg.encodeB64(q.substring(18)))
                    return
                }
                low.startsWith("ethsec decode b64 ") -> {
                    logLine(FullOsKernelEthSecPkg.decodeB64(q.substring(18)))
                    return
                }
                low.startsWith("ethsec hex ") -> {
                    logLine(FullOsKernelEthSecPkg.toHex(q.substring(11)))
                    return
                }
                low.startsWith("ethsec jwt ") -> {
                    logLine(FullOsKernelEthSecPkg.inspectJwt(q.substring(11)))
                    return
                }
                low.startsWith("ethsec headers ") -> {
                    val tgt = q.substring(15).trim()
                    val payload = """{"mode":"headers","target":${org.json.JSONObject.quote(tgt)}}"""
                    postBridge("/ethsec", payload) { res -> logLine(res) }
                    return
                }
                low.startsWith("ethsec dns ") -> {
                    val tgt = q.substring(11).trim()
                    val payload = """{"mode":"dns","target":${org.json.JSONObject.quote(tgt)}}"""
                    postBridge("/ethsec", payload) { res -> logLine(res) }
                    return
                }
                low == "os matrix" -> {
                    logLine(FullOsKernelDenseCore.osMatrix(this))
                    return
                }
                low.startsWith("wal append ") -> {
                    logLine(FullOsKernelDenseCore.walAppend(this, q.substring(11)))
                    return
                }
                low.startsWith("wal tail") -> {
                    val n = if (q.length > 8) q.substring(8).trim().toIntOrNull() ?: 25 else 25
                    logLine(FullOsKernelDenseCore.walTail(this, n))
                    return
                }
                low.startsWith("atom count") -> {
                    val pfx = if (q.length > 10) q.substring(10).trim() else ""
                    logLine(FullOsKernelDenseCore.atomCount(this, pfx))
                    return
                }
                low.startsWith("atom query ") -> {
                    logLine(FullOsKernelDenseCore.atomQuery(this, q.substring(11)))
                    return
                }
                low == "mode status" || low == "mode" -> {
                    logLine(FullOsKernelUltraProMax.modeStatus(this))
                    return
                }
                low.startsWith("mode ") -> {
                    logLine(FullOsKernelUltraProMax.setMode(this, q.substring(5)))
                    return
                }
                low == "macro list" -> {
                    logLine(FullOsKernelUltraProMax.macroList(this))
                    return
                }
                low.startsWith("macro save ") -> {
                    val rest = q.substring(11).trim()
                    val eq = rest.indexOf('=')
                    if (eq > 0) {
                        logLine(FullOsKernelUltraProMax.macroSave(this, rest.substring(0, eq), rest.substring(eq + 1)))
                    } else {
                        logLine("Usage: macro save <name>=<cmd1 ;; cmd2>")
                    }
                    return
                }
                low.startsWith("macro run ") -> {
                    val mName = q.substring(10).trim()
                    val body = FullOsKernelUltraProMax.macroGet(this, mName)
                    if (!body.isNullOrBlank()) {
                        logLine("[Macro Run:$mName] -> $body")
                        for (step in body.split(";;").map { it.trim() }.filter { it.isNotEmpty() }) {
                            executeSingleCommand(step)
                        }
                    } else {
                        logLine("[Macro] '$mName' not found.")
                    }
                    return
                }
                low.startsWith("fusion ") -> {
                    logLine(FullOsKernelUltraProMax.fusionQuery(this, q.substring(7)))
                    return
                }
                low == "wiki drive" || low == "wiki status" -> {
                    logLine(FullOsKernelWikiDrive.driveStatus(this))
                    return
                }
                low.startsWith("wiki drive set_dir ") -> {
                    logLine(FullOsKernelWikiDrive.setDrivePath(this, q.substring(19)))
                    return
                }
                low.startsWith("wiki alert ") -> {
                    logLine(FullOsKernelWikiDrive.setAlert(this, q.substring(11)))
                    return
                }
                low == "wiki check" -> {
                    Thread {
                        val res = FullOsKernelWikiDrive.checkForUpdate(this)
                        runOnUiThread {
                            logLine(res)
                            if (res.contains("ALERT", ignoreCase = true)) {
                                speakOut("Wiki update available. Ready to update in Drive.")
                            }
                        }
                    }.start()
                    return
                }
                low.startsWith("wiki update") -> {
                    val lbl = if (q.length > 11) q.substring(11).replace("now", "", ignoreCase = true).trim() else "wiki_full_pack"
                    Thread {
                        val res = FullOsKernelWikiDrive.updateNowInDrive(this, lbl)
                        runOnUiThread {
                            logLine(res)
                            speakOut("Wiki updated in Drive.")
                        }
                    }.start()
                    return
                }
                low == "os doctor_full" -> {
                    logLine(FullOsKernelFutureProof.doctorFull(this))
                    return
                }
                low == "bridge list" -> {
                    logLine(FullOsKernelFutureProof.bridgeList(this))
                    return
                }
                low.startsWith("bridge register ") -> {
                    val rest = q.substring(16).trim()
                    val eq = rest.indexOf('=')
                    if (eq > 0) {
                        logLine(FullOsKernelFutureProof.bridgeRegister(this, rest.substring(0, eq), rest.substring(eq + 1)))
                    } else {
                        logLine("Usage: bridge register <name>=<http://...>")
                    }
                    return
                }
                low.startsWith("bridge call ") -> {
                    val rest = q.substring(12).trim()
                    val sp = rest.indexOf(' ')
                    val epName = if (sp > 0) rest.substring(0, sp) else rest
                    val body = if (sp > 0) rest.substring(sp + 1) else ""
                    Thread {
                        val res = FullOsKernelFutureProof.bridgeCall(this, epName, body)
                        runOnUiThread { logLine(res) }
                    }.start()
                    return
                }
                low.startsWith("integrity seal ") -> {
                    logLine(FullOsKernelFutureProof.integritySeal(this, q.substring(15)))
                    return
                }
                low.startsWith("integrity verify ") -> {
                    logLine(FullOsKernelFutureProof.integrityVerify(this, q.substring(17)))
                    return
                }
                low == "sys top" -> {
                    logLine(FullOsKernelDbKernel.sysTop(this))
                    return
                }
                low == "db stats" -> {
                    logLine(FullOsKernelDbKernel.dbStats(this))
                    return
                }
                low == "db sync" -> {
                    Thread {
                        val res = FullOsKernelDbKernel.dbSyncWorkspace(this)
                        runOnUiThread { logLine(res) }
                    }.start()
                    return
                }
                low.startsWith("db put ") -> {
                    val parts = q.substring(7).split("|", limit = 3)
                    if (parts.size >= 3) {
                        logLine(FullOsKernelDbKernel.dbPut(this, parts[0], parts[1], parts[2]))
                    } else {
                        logLine("Usage: db put <tag> | <title> | <body>")
                    }
                    return
                }
                low.startsWith("db search ") -> {
                    logLine(FullOsKernelDbKernel.dbSearch(this, q.substring(10)))
                    return
                }
                low.startsWith("blueprint ") -> {
                    logLine(FullOsKernelDbKernel.runBlueprint(this, q.substring(10)))
                    applyAtoms()
                    return
                }
                low.startsWith("king crown ") -> {
                    logLine(FullOsKernelGlobalKing.kingCrown(this, q.substring(11)))
                    applyAtoms()
                    return
                }
                low.startsWith("os bundle export") -> {
                    val fn = if (q.length > 16) q.substring(16).trim() else "jarvis_2022_full_bundle.osb"
                    logLine(FullOsKernelGlobalKing.bundleExport(this, fn))
                    return
                }
                low.startsWith("os bundle import") -> {
                    val fn = if (q.length > 16) q.substring(16).trim() else "jarvis_2022_full_bundle.osb"
                    logLine(FullOsKernelGlobalKing.bundleImport(this, fn))
                    applyAtoms()
                    return
                }
                low.startsWith("os find ") -> {
                    logLine(FullOsKernelGlobalKing.findCommand(q.substring(8)))
                    return
                }
                low == "watch pulse" -> {
                    FullOsKernelSmoothCore.runAsync(
                        task = { FullOsKernel_SovereignPulse.watchPulse(this) },
                        onDone = { out ->
                            applyAtoms()
                            logLine(out)
                        }
                    )
                    return
                }
                low == "history list" || low == "history" -> {
                    logLine(FullOsKernel_SovereignPulse.historyList())
                    return
                }
                low.startsWith("replay ") -> {
                    val idx = q.substring(7).trim().toIntOrNull() ?: -1
                    val targetCmd = FullOsKernel_SovereignPulse.getHistoryAt(idx)
                    if (!targetCmd.isNullOrBlank()) {
                        logLine("[Replay #$idx] -> $targetCmd")
                        executeSingleCommand(targetCmd)
                    } else {
                        logLine("Usage: replay <1..N> (check 'history list')")
                    }
                    return
                }
                low == "ecosystem status" || low == "ecosystem" -> {
                    logLine(FullOsKernel_Ecosystem.ecosystemStatus(this))
                    return
                }
                low == "os fingerprint" -> {
                    logLine(FullOsKernel_SovereignPulse.osFingerprint(this))
                    return
                }
                low == "heal full" || low == "heal" -> {
                    logLine(FullOsKernel_ImmortalHeal.healFull(this))
                    applyAtoms()
                    return
                }
                low.startsWith("heal atom ") -> {
                    logLine(FullOsKernel_ImmortalHeal.healAtom(this, q.substring(10)))
                    applyAtoms()
                    return
                }
                low.startsWith("heal file ") -> {
                    logLine(FullOsKernel_ImmortalHeal.healFile(this, q.substring(10)))
                    return
                }
                low == "immortal shield" -> {
                    logLine(FullOsKernel_ImmortalHeal.immortalShield(this))
                    return
                }
                low == "king1b status" -> {
                    logLine(FullOsKernelImmortal1B.king1bStatus(this))
                    return
                }
                low.startsWith("king1b model ") -> {
                    logLine(FullOsKernelImmortal1B.king1bSetModel(this, q.substring(13)))
                    return
                }
                low.startsWith("king1b param ") -> {
                    val rest = q.substring(13).trim()
                    val eq = rest.indexOf('=')
                    if (eq > 0) {
                        logLine(FullOsKernelImmortal1B.king1bSetParam(this, rest.substring(0, eq), rest.substring(eq + 1)))
                    } else {
                        logLine("Usage: king1b param <key>=<value>")
                    }
                    return
                }
                low.startsWith("immortal remember ") -> {
                    val rest = q.substring(18)
                    val bar = rest.indexOf('|')
                    if (bar > 0) {
                        logLine(FullOsKernelImmortal1B.rememberImmortal(this, rest.substring(0, bar), rest.substring(bar + 1)))
                    } else {
                        logLine("Usage: immortal remember <topic> | <fact>")
                    }
                    return
                }
                low.startsWith("immortal recall") -> {
                    val kw = if (q.length > 15) q.substring(15).trim() else ""
                    logLine(FullOsKernelImmortal1B.recallImmortal(this, kw))
                    return
                }
                low == "overdrive" -> {
                    Thread {
                        val res = FullOsKernelOverdrive.runOverdrive(this)
                        runOnUiThread {
                            applyAtoms()
                            logLine(res)
                            speakOut("Sovereign overdrive engaged. All systems at one hundred percent.")
                        }
                    }.start()
                    return
                }
                low == "os ledger" -> {
                    logLine(FullOsKernelOverdrive.osLedger(this))
                    return
                }
                low == "code list" -> {
                    logLine(FullOsKernelOverdrive.codeList(this))
                    return
                }
                low.startsWith("code read ") -> {
                    logLine(FullOsKernelOverdrive.codeRead(this, q.substring(10)))
                    return
                }
                low.startsWith("code grep ") -> {
                    logLine(FullOsKernelOverdrive.codeGrep(this, q.substring(10)))
                    return
                }
                low.startsWith("code write ") -> {
                    val rest = q.substring(11)
                    val bar = rest.indexOf('|')
                    if (bar > 0) {
                        logLine(FullOsKernelOverdrive.codeWrite(this, rest.substring(0, bar), rest.substring(bar + 1)))
                    } else {
                        logLine("Usage: code write <filename> | <content>")
                    }
                    return
                }
                low == "radar scan" || low == "radar" -> {
                    logLine(FullOsKernelStarkRadar.radarScan(this))
                    return
                }
                low == "jarvis brief" || low == "voice pulse" -> {
                    val radar = FullOsKernelStarkRadar.radarScan(this)
                    val line = FullOsKernelStarkRadar.buildSpokenBrief(this)
                    logLine("$radar\n[JARVIS Voice Brief] $line")
                    speakOut(line)
                    return
                }
                low == "vm list" -> {
                    logLine(FullOsKernelGodVm.vmList(this))
                    return
                }
                low.startsWith("vm create ") -> {
                    val parts = q.substring(10).trim().split(Regex("\\s+"))
                    val gName = parts.getOrElse(0) { "" }
                    val gEnv = parts.getOrElse(1) { "AUTO" }
                    logLine(FullOsKernelGodVm.vmCreate(this, gName, gEnv))
                    return
                }
                low.startsWith("vm switch ") -> {
                    logLine(FullOsKernelGodVm.vmSwitch(this, q.substring(10)))
                    applyAtoms()
                    return
                }
                low.startsWith("vm exec ") -> {
                    val rest = q.substring(8).trim()
                    val sp = rest.indexOf(' ')
                    if (sp > 0) {
                        val gName = rest.substring(0, sp)
                        val inner = rest.substring(sp + 1).trim()
                        logLine(FullOsKernelGodVm.vmSwitch(this, gName))
                        for (step in inner.split(";;").map { it.trim() }.filter { it.isNotEmpty() }) {
                            executeSingleCommand(step)
                        }
                    } else {
                        logLine("Usage: vm exec <guest_name> <command>")
                    }
                    return
                }
                low == "feed list" -> {
                    logLine(FullOsKernelGodVm.feedList(this))
                    return
                }
                low.startsWith("feed set ") -> {
                    val rest = q.substring(9).trim()
                    val eq = rest.indexOf('=')
                    if (eq > 0) {
                        logLine(FullOsKernelGodVm.feedSet(this, rest.substring(0, eq), rest.substring(eq + 1)))
                    } else {
                        logLine("Usage: feed set <key>=<url_or_path>")
                    }
                    return
                }
                low.startsWith("feed get ") -> {
                    logLine(FullOsKernelGodVm.feedGet(this, q.substring(9)))
                    return
                }
                low == "god status" -> {
                    logLine(FullOsKernelGodVm.godStatus(this))
                    return
                }
                low.startsWith("god adapt ") -> {
                    logLine(FullOsKernelGodVm.godAdapt(this, q.substring(10)))
                    applyAtoms()
                    return
                }
                low == "ui smooth" -> {
                    logLine(FullOsKernelSmoothCore.smoothReport(this))
                    return
                }
                low == "term clear" -> {
                                        logLine("[Terminal Cleared — Zero-Lag Fresh Buffer]")
                    return
                }
                low == "env detect" -> {
                    logLine(FullOsKernelEnvGate.detectEnv(this))
                    return
                }
                low == "env tier" -> {
                    logLine(FullOsKernelEnvGate.envTier(this))
                    return
                }
                low.startsWith("env gate ") -> {
                    logLine(FullOsKernelEnvGate.envGateCheck(this, q.substring(9)))
                    return
                }
                low == "os finale" -> {
                    logLine(FullOsKernelFinale.osFinale(this))
                    return
                }
                low == "os beastdump" -> {
                    logLine(FullOsKernelBeastMax.beastDump(this))
                    return
                }
                low == "policy show" -> {
                    logLine(FullOsKernelBeastMax.policyShow(this))
                    return
                }
                low == "policy export" -> {
                    logLine(FullOsKernelBeastMax.policyExport(this))
                    return
                }
                low.startsWith("policy set ") -> {
                    val rest = q.substring(11).trim()
                    val eq = rest.indexOf('=')
                    if (eq > 0) {
                        logLine(FullOsKernelBeastMax.policySet(this, rest.substring(0, eq), rest.substring(eq + 1)))
                    } else {
                        logLine("Usage: policy set <section>=<text>")
                    }
                    return
                }
                low.startsWith("beast ") -> {
                    val v = q.substring(6).trim().toIntOrNull() ?: 100
                    logLine(FullOsKernelBeastMax.setBeastPower(this, v))
                    return
                }
                low.startsWith("ask ") -> {
                    logLine(FullOsKernelBeastMax.humanIntentResolve(this, q.substring(4)))
                    return
                }
                low == "hw probe" -> {
                    logLine(FullOsKernelRich.hwProbe(this))
                    return
                }
                low == "os stats" -> {
                    logLine(FullOsKernelRich.osStats(this))
                    return
                }
                low == "clip list" -> {
                    logLine(FullOsKernelRich.clipList())
                    return
                }
                low == "clip pop" -> {
                    logLine(FullOsKernelRich.clipPop(this))
                    return
                }
                low.startsWith("clip push ") -> {
                    logLine(FullOsKernelRich.clipPush(this, q.substring(10)))
                    return
                }
                low == "mega status" -> {
                    logLine(FullOsKernelMegaScale.megaStatus(this))
                    return
                }
                low.startsWith("mega slice ") -> {
                    val parts = q.substring(11).trim().split(Regex("\\s+"))
                    val rel = parts.getOrElse(0) { "" }
                    val off = parts.getOrElse(1) { "0" }.toLongOrNull() ?: 0L
                    val sz = parts.getOrElse(2) { "512" }.toIntOrNull() ?: 512
                    logLine(FullOsKernelMegaScale.megaSlice(this, rel, off, sz))
                    return
                }
                low == "bridge diag" -> {
                    Thread {
                        val res = FullOsKernelMegaScale.bridgeDiag("127.0.0.1", 8765)
                        runOnUiThread { logLine(res) }
                    }.start()
                    return
                }
                low == "os cmdcheck" -> {
                    logLine(FullOsKernelMegaScale.osCmdCheck(this))
                    return
                }
                low == "os pulse" -> {
                    logLine(FullOsKernelEverythingHub.osPulse(this))
                    return
                }
                low == "mod list" -> {
                    logLine(FullOsKernelEverythingHub.modList())
                    return
                }
                low.startsWith("mod info ") -> {
                    logLine(FullOsKernelEverythingHub.modInfo(q.substring(9)))
                    return
                }
                low.startsWith("mod exec ") -> {
                    val rest = q.substring(9).trim()
                    val sp = rest.indexOf(' ')
                    if (sp > 0) {
                        val mCode = rest.substring(0, sp)
                        val innerCmd = rest.substring(sp + 1).trim()
                        logLine(FullOsKernelEverythingHub.modExec(this, mCode, innerCmd))
                        for (step in innerCmd.split(";;").map { it.trim() }.filter { it.isNotEmpty() }) {
                            executeSingleCommand(step)
                        }
                    } else {
                        logLine("Usage: mod exec <M01..M18> <command>")
                    }
                    return
                }
                low.startsWith("omni ") -> {
                    logLine(FullOsKernelEverythingHub.omniEverything(this, q.substring(5)))
                    return
                }
                low == "os stability" -> {
                    logLine(FullOsKernelStability.stabilityReport(this))
                    return
                }
                low == "os capacity" -> {
                    logLine(FullOsKernelOmni.osCapacity(this))
                    return
                }
                low == "bridge ping" -> {
                    getBridge("/ping") { res -> logLine(res) }
                    return
                }
                low == "ingest list" -> {
                    logLine(FullOsKernelOmni.ingestList(this))
                    return
                }
                low.startsWith("ingest show ") -> {
                    logLine(FullOsKernelOmni.ingestShow(this, q.substring(12)))
                    return
                }
                low.startsWith("ingest ") -> {
                    val rest = q.substring(7).trim()
                    val sp = rest.indexOf(' ')
                    if (sp > 0) {
                        logLine(FullOsKernelOmni.ingestAppend(this, rest.substring(0, sp), rest.substring(sp + 1)))
                    } else {
                        logLine("Usage: ingest <slot> <data>")
                    }
                    return
                }
                low == "os verify" -> {
                    logLine(FullOsKernelAllIn.osVerify(this))
                    return
                }
                low.startsWith("pipe ") -> {
                    logLine(FullOsKernelAllIn.pipeTransform(q.substring(5)))
                    return
                }
                low.startsWith("sched run ") -> {
                    val parts = q.substring(10).trim().split(Regex("\\s+"), limit = 3)
                    if (parts.size >= 3) {
                        val times = (parts[0].toIntOrNull() ?: 1).coerceIn(1, 20)
                        val delayMs = (parts[1].toLongOrNull() ?: 100L).coerceIn(0L, 5000L)
                        val cmd = parts[2].trim()
                        Thread {
                            for (i in 1..times) {
                                runOnUiThread {
                                    logLine("[Sched $i/$times @ ${delayMs}ms] $cmd")
                                    for (step in cmd.split(";;").map { it.trim() }.filter { it.isNotEmpty() }) {
                                        executeSingleCommand(step)
                                    }
                                }
                                if (i < times && delayMs > 0L) {
                                    try { Thread.sleep(delayMs) } catch (_: InterruptedException) {}
                                }
                            }
                        }.start()
                    } else {
                        logLine("Usage: sched run <count> <delay_ms> <command>")
                    }
                    return
                }
                low == "chrono timeline" -> {
                    logLine(FullOsKernelHyper2.chronoTimeline(this))
                    return
                }
                low.startsWith("chrono mark ") -> {
                    val rest = q.substring(12).trim()
                    val sp = rest.indexOf(' ')
                    if (sp > 0) {
                        logLine(FullOsKernelHyper2.chronoMark(this, rest.substring(0, sp), rest.substring(sp + 1)))
                    } else {
                        logLine("Usage: chrono mark <label> <note>")
                    }
                    return
                }
                low == "kv list" -> {
                    logLine(FullOsKernelHyper2.kvList(this))
                    return
                }
                low.startsWith("kv set ") -> {
                    val rest = q.substring(7).trim()
                    val eq = rest.indexOf('=')
                    if (eq > 0) {
                        logLine(FullOsKernelHyper2.kvSet(this, rest.substring(0, eq), rest.substring(eq + 1)))
                    } else {
                        logLine("Usage: kv set <key>=<value>")
                    }
                    return
                }
                low.startsWith("kv get ") -> {
                    logLine(FullOsKernelHyper2.kvGet(this, q.substring(7)))
                    return
                }
                low.startsWith("kv grep ") -> {
                    logLine(FullOsKernelHyper2.kvGrep(this, q.substring(8)))
                    return
                }
                low.startsWith("net probe ") -> {
                    val parts = q.substring(10).trim().split(Regex("\\s+"))
                    val host = parts.getOrElse(0) { "" }
                    val port = parts.getOrElse(1) { "443" }.toIntOrNull() ?: 443
                    Thread {
                        val res = FullOsKernelHyper2.netProbe(host, port)
                        runOnUiThread { logLine(res) }
                    }.start()
                    return
                }
                low == "arc status" -> {
                    logLine(FullOsKernelStark.arcStatus(this))
                    return
                }
                low.startsWith("arc route ") -> {
                    val parts = q.substring(10).trim().split(Regex("\\s+"))
                    if (parts.size >= 2) {
                        val lvl = parts[1].toIntOrNull() ?: 100
                        logLine(FullOsKernelStark.arcRoute(this, parts[0], lvl))
                    } else {
                        logLine("Usage: arc route <subsystem> <0..100>")
                    }
                    return
                }
                low.startsWith("suit ") -> {
                    val res = FullOsKernelStark.suitEngage(this, q.substring(5))
                    logLine(res)
                    applyAtoms()
                    speakOut(res)
                    return
                }
                low.startsWith("jarvis ") && !low.startsWith("jarvis brief") && !low.startsWith("jarvis caps") && !low.startsWith("jarvis power ") && !low.startsWith("jarvis cap ") && !low.startsWith("jarvis autopilot ") -> {
                    val res = FullOsKernelStark.jarvisDirective(this, q.substring(7))
                    logLine(res)
                    speakOut("Directive acknowledged.")
                    return
                }
                low == "os heal" -> {
                    logLine(FullOsKernelHyper.osHeal(this))
                    return
                }
                low.startsWith("snap diff ") -> {
                    val parts = q.substring(10).trim().split(Regex("\\s+"))
                    if (parts.size >= 2) {
                        logLine(FullOsKernelHyper.snapDiff(this, parts[0], parts[1]))
                    } else {
                        logLine("Usage: snap diff <snap1> <snap2>")
                    }
                    return
                }
                low.startsWith("replay ") -> {
                    val idx = (q.substring(7).trim().toIntOrNull() ?: 0) - 1
                    val histText = FullOsKernelExt.showHistory()
                    val lines = histText.lines().drop(1)
                    if (idx in lines.indices) {
                        val rawLine = lines[idx].replaceFirst(Regex("^\\d+\\.\\s*"), "").trim()
                        logLine("[Replay #${idx + 1}] $rawLine")
                        executeSingleCommand(rawLine)
                    } else {
                        logLine("Usage: replay <1..N> (check 'os history')")
                    }
                    return
                }
                low == "os dump" -> {
                    logLine(FullOsKernelDaemon.osDump(this))
                    return
                }
                low.startsWith("king 1b ") -> {
                    logLine(FullOsKernelDaemon.king1bPlan(this, q.substring(8)))
                    return
                }
                low == "daemon start" -> {
                    logLine(FullOsKernelDaemon.daemonStart(this))
                    return
                }
                low == "daemon stop" -> {
                    logLine(FullOsKernelDaemon.daemonStop(this))
                    return
                }
                low == "daemon status" -> {
                    logLine(FullOsKernelDaemon.daemonStatus(this))
                    return
                }
                low == "pack index" -> {
                    logLine(FullOsKernelDaemon.packIndex(this))
                    return
                }
                low.startsWith("pc ping ") -> {
                    val parts = q.substring(8).trim().split(Regex("\\s+"))
                    val ip = parts.getOrElse(0) { "" }
                    val port = parts.getOrElse(1) { "8765" }.toIntOrNull() ?: 8765
                    Thread {
                        val res = FullOsKernelDaemon.pcPing(ip, port)
                        runOnUiThread { logLine(res) }
                    }.start()
                    return
                }
                low == "job list" -> {
                    logLine(FullOsKernelScale.jobList(this))
                    return
                }
                low.startsWith("job add ") -> {
                    val rest = q.substring(8).trim()
                    val sp = rest.indexOf(' ')
                    if (sp > 0) {
                        logLine(FullOsKernelScale.jobAdd(this, rest.substring(0, sp), rest.substring(sp + 1)))
                    } else {
                        logLine("Usage: job add <name> <spec>")
                    }
                    return
                }
                low.startsWith("tune profile ") -> {
                    logLine(FullOsKernelScale.tuneProfile(this, q.substring(13)))
                    applyAtoms()
                    return
                }
                low.startsWith("batch ") -> {
                    val pipeline = q.substring(6).trim()
                    for (stage in pipeline.split("|").map { it.trim() }.filter { it.isNotEmpty() }) {
                        executeSingleCommand(stage)
                    }
                    return
                }
                low == "os history" -> {
                    logLine(FullOsKernelExt.showHistory())
                    return
                }
                low == "os score" -> {
                    logLine(FullOsKernel_HealthTune.computeScore(this))
                    return
                }
                low == "os tune" -> {
                    FullOsKernelSmoothCore.runAsync(
                        task = { FullOsKernel_HealthTune.autoTune(this) },
                        onDone = { out ->
                            applyAtoms()
                            logLine(out)
                        }
                    )
                    return
                }
                low == "profile list" -> {
                    logLine(FullOsKernel_Profiles.profileList(this))
                    return
                }
                low.startsWith("profile save ") -> {
                    logLine(FullOsKernel_Profiles.profileSave(this, q.substring(13)))
                    return
                }
                low.startsWith("profile load ") -> {
                    logLine(FullOsKernel_Profiles.profileLoad(this, q.substring(13)))
                    applyAtoms()
                    return
                }
                low == "alias list" -> {
                    logLine(FullOsKernelExt.aliasList(this))
                    return
                }
                low.startsWith("alias set ") -> {
                    val rest = q.substring(10).trim()
                    val eq = rest.indexOf('=')
                    if (eq > 0) {
                        logLine(FullOsKernelExt.aliasSet(this, rest.substring(0, eq), rest.substring(eq + 1)))
                    } else {
                        logLine("Usage: alias set <name>=<command>")
                    }
                    return
                }
                low.startsWith("alias run ") -> {
                    val aName = q.substring(10).trim()
                    val cmd = FullOsKernelExt.aliasGet(this, aName)
                    if (!cmd.isNullOrBlank()) {
                        for (step in cmd.split(";;").map { it.trim() }.filter { it.isNotEmpty() }) {
                            executeSingleCommand(step)
                        }
                    } else {
                        logLine("[Alias] '$aName' not found.")
                    }
                    return
                }
                low == "os manifest" -> {
                    logLine(FullOsKernel.osManifest(this))
                    return
                }
                low == "plugin list" -> {
                    logLine(FullOsKernel.pluginList(this))
                    return
                }
                low.startsWith("plugin register ") -> {
                    val rest = q.substring(16).trim()
                    val eq = rest.indexOf('=')
                    if (eq > 0) {
                        logLine(FullOsKernel.pluginRegister(this, rest.substring(0, eq), rest.substring(eq + 1)))
                    } else {
                        logLine("Usage: plugin register <name>=<command>")
                    }
                    return
                }
                low.startsWith("plugin run ") -> {
                    val pname = q.substring(11).trim()
                    val cmd = FullOsKernel.pluginGet(this, pname)
                    if (!cmd.isNullOrBlank()) {
                        logLine("[Plugin Run:$pname] -> $cmd")
                        for (step in cmd.split(";;").map { it.trim() }.filter { it.isNotEmpty() }) {
                            executeSingleCommand(step)
                        }
                    } else {
                        logLine("[Plugin] '$pname' not registered.")
                    }
                    return
                }
                low == "watch list" -> {
                    logLine(FullOsKernel.watchList(this))
                    return
                }
                low.startsWith("watch add ") -> {
                    val rest = q.substring(10).trim()
                    val parts = rest.split("=")
                    if (parts.size >= 3) {
                        val k = parts[0]
                        val exp = parts[1]
                        val act = parts.drop(2).joinToString("=")
                        logLine(FullOsKernel.watchAdd(this, k, exp, act))
                    } else {
                        logLine("Usage: watch add <key>=<expected>=<command>")
                    }
                    return
                }
                low.startsWith("watch check ") -> {
                    val rest = q.substring(12).trim()
                    val eq = rest.indexOf('=')
                    if (eq > 0) {
                        val k = rest.substring(0, eq)
                        val actual = rest.substring(eq + 1)
                        val triggered = FullOsKernel.watchEvaluate(this, k, actual)
                        if (!triggered.isNullOrBlank()) {
                            logLine("[Watcher Triggered:$k==$actual] -> $triggered")
                            for (step in triggered.split(";;").map { it.trim() }.filter { it.isNotEmpty() }) {
                                executeSingleCommand(step)
                            }
                        } else {
                            logLine("[Watcher] Condition not met for $k=$actual")
                        }
                    } else {
                        logLine("Usage: watch check <key>=<actual>")
                    }
                    return
                }
                low.startsWith("shard plan ") -> {
                    val parts = q.substring(11).trim().split(Regex("\\s+"))
                    val pfx = parts.getOrElse(0) { "os_shard" }
                    val n = parts.getOrElse(1) { "4" }.toIntOrNull() ?: 4
                    logLine(FullOsKernel.shardPlan(this, pfx, n))
                    return
                }
                low == "os export" -> {
                    logLine(FullOsKernel.exportOsBundle(this))
                    return
                }
                low == "script list" -> {
                    logLine(FullOsKernel.scriptList(this))
                    return
                }
                low.startsWith("script save ") -> {
                    val rest = q.substring(12).trim()
                    val sp = rest.indexOf(' ')
                    if (sp > 0) {
                        logLine(FullOsKernel.scriptSave(this, rest.substring(0, sp), rest.substring(sp + 1)))
                    } else {
                        logLine("Usage: script save <name> <cmd1 ;; cmd2>")
                    }
                    return
                }
                low.startsWith("script run ") -> {
                    val sName = q.substring(11).trim()
                    val body = FullOsKernel.scriptGet(this, sName)
                    if (!body.isNullOrBlank()) {
                        logLine("[Script Run:$sName] -> $body")
                        for (step in body.split(";;").map { it.trim() }.filter { it.isNotEmpty() }) {
                            executeSingleCommand(step)
                        }
                    } else {
                        logLine("[Script] '$sName' not found.")
                    }
                    return
                }
                low == "os overview" -> {
                    logLine(FullOsKernel.osOverview(this))
                    return
                }
                low == "sec audit" -> {
                    logLine(FullOsKernel.secAudit(this))
                    return
                }
                low == "sec netinfo" -> {
                    logLine(FullOsKernel.secNetInfo())
                    return
                }
                low.startsWith("sec hash ") -> {
                    logLine(FullOsKernel.secHash(q.substring(9)))
                    return
                }
                low == "os doctor" -> {
                    logLine(FullOsKernel.osDoctor(this))
                    return
                }
                low == "reg list" -> {
                    logLine(FullOsKernel.regList(this))
                    return
                }
                low.startsWith("reg get ") -> {
                    logLine(FullOsKernel.regGet(this, q.substring(8)))
                    return
                }
                low.startsWith("reg set ") -> {
                    val rest = q.substring(8).trim()
                    val sp = rest.indexOf(' ')
                    if (sp > 0) {
                        logLine(FullOsKernel.regSet(this, rest.substring(0, sp), rest.substring(sp + 1)))
                    } else {
                        logLine("Usage: reg set <key> <value>")
                    }
                    return
                }
                low == "vol info" -> {
                    logLine(PowerOsEngine.volInfo(this))
                    return
                }
                low.startsWith("vol create ") -> {
                    val rest = q.substring(11).trim()
                    val sp = rest.indexOf(' ')
                    if (sp > 0) {
                        logLine(PowerOsEngine.volCreate(this, rest.substring(0, sp), rest.substring(sp + 1)))
                    } else {
                        logLine(PowerOsEngine.volCreate(this, rest, "UNLIMITED_BEAST_VOL"))
                    }
                    return
                }
                low.startsWith("kb ask ") -> {
                    logLine(PowerOsEngine.offlineKbAsk(this, q.substring(7)))
                    return
                }
                low.startsWith("loop ") -> {
                    val rest = q.substring(5).trim()
                    val sp = rest.indexOf(' ')
                    if (sp > 0) {
                        val n = (rest.substring(0, sp).toIntOrNull() ?: 1).coerceIn(1, 25)
                        val inner = rest.substring(sp + 1).trim()
                        for (i in 1..n) {
                            logLine("[Loop $i/$n] $inner")
                            for (step in inner.split(";;").map { it.trim() }.filter { it.isNotEmpty() }) {
                                executeSingleCommand(step)
                            }
                        }
                    } else {
                        logLine("Usage: loop <count> <command>")
                    }
                    return
                }
                low == "sys stats" -> {
                    logLine(PowerOsEngine.systemStats())
                    return
                }
                low == "sys deep" -> {
                    logLine(PowerOsEngine.deepTelemetry(this))
                    return
                }
            }
            val body = """{"text":${org.json.JSONObject.quote(q)}}"""
            postBridge("/chat", body) { res ->
                logLine(res)
            }
        }
        fun runCommandInput(rawQ: String) {
            val q = rawQ.trim()
            if (q.isEmpty()) return
            logLine("\n> $q")
            if (q.contains(";;")) {
                val parts = q.split(";;").map { it.trim() }.filter { it.isNotEmpty() }
                for (step in parts) {
                    executeSingleCommand(step)
                }
            } else {
                executeSingleCommand(q)
            }
        }
        fun switchProfile(name: String, bgHex: String, accentHex: String) {
            currentProfile = name
            root.setBackgroundColor(Color.parseColor(bgHex))
            AtomConfig.setAtom(this, "ui.accent", accentHex)
            OsPrefs.setAccent(this, accentHex)
            applyAtoms()
            val body = """{"module":"M04","action":"set","payload":${org.json.JSONObject.quote("$currentProfile 100")}}"""
            postBridge("/module_action", body) { res ->
                logLine("\n[$currentProfile] $res")
            }
            val bound = PowerOsEngine.ruleGet(this, "on_${name.lowercase()}")
            if (!bound.isNullOrBlank()) {
                for (step in bound.split(";;").map { it.trim() }.filter { it.isNotEmpty() }) {
                    executeSingleCommand(step)
                }
            }
        }
        findViewById<Button>(R.id.btnProfIos).setOnClickListener {
            switchProfile("iOS", "#05080F", "#38BDF8")
        }
        findViewById<Button>(R.id.btnProfStark).setOnClickListener {
            switchProfile("StarkHUD", "#030914", "#00F0FF")
        }
        findViewById<Button>(R.id.btnProfStudy).setOnClickListener {
            switchProfile("Study", "#0A1020", "#A78BFA")
        }
        findViewById<Button>(R.id.btnVoiceStt).setOnClickListener {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            }
            try {
                startActivityForResult(intent, reqVoice)
            } catch (_: Exception) {
                logLine("Voice STT unavailable on this device.")
            }
        }
        findViewById<Button>(R.id.btnExec).setOnClickListener {
            val q = cmdInput.text.toString().trim()
            if (q.isEmpty()) return@setOnClickListener
            cmdInput.setText("")
            runCommandInput(q)
        }
        findViewById<Button>(R.id.btnOpenModules).setOnClickListener {
            startActivity(Intent(this, ModuleWorkspaceActivity::class.java))
        }
        findViewById<Button>(R.id.btnOpenKeysSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        checkPinGate()
        thread {
            try {
                val conn = (URL("http://127.0.0.1:8765/ping").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 2500
                    readTimeout = 3500
                }
                val raw = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                val pong = org.json.JSONObject(raw).optString("reply", raw)
                runOnUiThread { logLine("\n$pong") }
            } catch (_: Exception) {
                runOnUiThread { logLine("\nBridge standby — Full OS kernel, 1B & modules active.") }
            }
        }
    }
    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
    override fun onResume() {
        super.onResume()
        val accent = AtomConfig.getAtom(this, "ui.accent", OsPrefs.getAccent(this))
        try {
            findViewById<TextView>(R.id.tvIsland).setTextColor(Color.parseColor(accent))
        } catch (_: Exception) {}
    }
    private fun checkPinGate() {
        val savedPin = OsPrefs.getPin(this)
        if (savedPin.isEmpty() || unlocked) return
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "Enter 4-digit PIN"
        }
        AlertDialog.Builder(this)
            .setTitle("JARVIS 2022 Security Lock")
            .setView(input)
            .setCancelable(false)
            .setPositiveButton("Unlock") { _, _ ->
                if (input.text.toString().trim() == savedPin) {
                    unlocked = true
                } else {
                    checkPinGate()
                }
            }
            .show()
    }
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == reqVoice && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return
            findViewById<EditText>(R.id.etCommand).setText(spoken)
            findViewById<Button>(R.id.btnExec).performClick()
    }
    }

    private fun getBridge(path: String, onResult: (String) -> Unit) {
        FullOsKernelSmoothCore.runAsync(
            task = {
                try {
                    val pClean = if (path.startsWith("/")) path else "/$path"
                    val conn = java.net.URL("http://127.0.0.1:8765$pClean").openConnection() as java.net.HttpURLConnection
                    conn.connectTimeout = 1500
                    conn.readTimeout = 2000
                    val code = conn.responseCode
                    val resp = try { conn.inputStream.bufferedReader().use { it.readText() } } catch (_: Exception) { "" }
                    conn.disconnect()
                    "[Bridge $pClean -> HTTP $code] ${resp.take(180)}"
                } catch (e: Exception) {
                    "[Bridge Offline $path] ${e.message ?: "unreachable"} (1B King offline/local fallback active)"
                }
            },
            onDone = onResult
        )
}
}
private fun MainActivity.handleIncomingSystemIntent(intent: android.content.Intent?) {
    if (intent == null) return
    val bootCmd = intent.getStringExtra("jarvis_boot_cmd")?.trim().orEmpty()
    if (bootCmd.isNotEmpty()) {
        android.util.Log.i("JARVIS2022", "[System Tile/Shortcut Trigger] $bootCmd")
        try {
            FullOsKernelOmni.ingestAppend(this, "boot_cmd", bootCmd)
        } catch (_: Exception) {}
    }
    if (intent.action == android.content.Intent.ACTION_SEND && intent.type == "text/plain") {
        val shared = intent.getStringExtra(android.content.Intent.EXTRA_TEXT)?.trim().orEmpty()
        if (shared.isNotEmpty()) {
            try {
                FullOsKernelOmni.ingestAppend(this, "share_intake", shared)
                FullOsKernelOmni.dbPut(this, "shared", shared.take(400), shared)
            } catch (_: Exception) {}
            android.util.Log.i("JARVIS2022", "[OS Global Share Intake] captured ${shared.length} chars")
        }
    }
}
// JARVIS 2022 Step 107 clean remake
