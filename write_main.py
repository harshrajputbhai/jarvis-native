from pathlib import Path

code = """package com.jarvis.os2022

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.text.InputType
import android.util.Log
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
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

    private lateinit var rootLayout: LinearLayout
    private lateinit var islandView: TextView
    private lateinit var feedView: TextView
    private lateinit var feedScroll: ScrollView
    private lateinit var cmdInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildProgrammaticUi()

        try {
            PowerOsEngine.localWorkspaceDir(this)
            FullOsKernelStability.armGlobalCrashGuard(this)
            handleIncomingSystemIntent(intent)
        } catch (e: Throwable) {
            Log.e("JARVIS2022", "Init guard notice", e)
            logLine("[Init notice: ${e.javaClass.simpleName}: ${e.message}]")
        }

        try {
            tts = TextToSpeech(this) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.US
                }
            }
        } catch (_: Throwable) {
        }

        try {
            val savedHistory = OsPrefs.getLog(this)
            if (savedHistory.isNotBlank()) {
                feedView.text = savedHistory.trim()
            }
            applyAtoms()
            checkPinGate()
        } catch (e: Throwable) {
            logLine("[Prefs/Atoms notice: ${e.javaClass.simpleName}: ${e.message}]")
        }

        thread {
            try {
                val conn = (URL("http://127.0.0.1:8765/ping").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 2500
                    readTimeout = 3500
                }
                val raw = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                val pong = JSONObject(raw).optString("reply", raw)
                runOnUiThread { logLine("\\n$pong") }
            } catch (_: Exception) {
                runOnUiThread { logLine("\\nBridge standby — Full OS kernel, 1B & modules active.") }
            }
        }
    }

    private fun buildProgrammaticUi() {
        val pad = (12 * resources.displayMetrics.density).toInt()

        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#05080F"))
            setPadding(pad, pad, pad, pad)
        }

        islandView = TextView(this).apply {
            text = "JARVIS 2022 • iOS • Full OS #1 (1B+BYO)"
            setTextColor(Color.parseColor("#00F0FF"))
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(8, 8, 8, 12)
        }
        rootLayout.addView(islandView)

        val profileBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val btnIos = Button(this).apply {
            text = "iOS"
            setOnClickListener { switchProfile("iOS", "#05080F", "#38BDF8") }
        }
        val btnStark = Button(this).apply {
            text = "StarkHUD"
            setOnClickListener { switchProfile("StarkHUD", "#030914", "#00F0FF") }
        }
        val btnStudy = Button(this).apply {
            text = "Study"
            setOnClickListener { switchProfile("Study", "#0A1020", "#A78BFA") }
        }
        profileBar.addView(btnIos)
        profileBar.addView(btnStark)
        profileBar.addView(btnStudy)
        rootLayout.addView(profileBar)

        val actionBarScroll = HorizontalScrollView(this)
        val actionBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val btnVoice = Button(this).apply {
            text = "Voice"
            setOnClickListener {
                val sttIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                }
                try {
                    startActivityForResult(sttIntent, reqVoice)
                } catch (_: Exception) {
                    logLine("Voice STT unavailable on this device.")
                }
            }
        }
        val btnModules = Button(this).apply {
            text = "Modules"
            setOnClickListener {
                try {
                    startActivity(Intent(this@MainActivity, ModuleWorkspaceActivity::class.java))
                } catch (e: Exception) {
                    logLine("ModuleWorkspaceActivity error: ${e.message}")
                }
            }
        }
        val btnSettings = Button(this).apply {
            text = "Keys/Settings"
            setOnClickListener {
                try {
                    startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
                } catch (e: Exception) {
                    logLine("SettingsActivity error: ${e.message}")
                }
            }
        }
        actionBar.addView(btnVoice)
        actionBar.addView(btnModules)
        actionBar.addView(btnSettings)
        actionBarScroll.addView(actionBar)
        rootLayout.addView(actionBarScroll)

        feedView = TextView(this).apply {
            text = "JARVIS 2022 Console Ready."
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 13f
            setPadding(8, 8, 8, 8)
        }
        feedScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            addView(feedView)
        }
        rootLayout.addView(feedScroll)

        val inputRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        cmdInput = EditText(this).apply {
            hint = "Enter JARVIS command..."
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val btnExec = Button(this).apply {
            text = "Exec"
            setOnClickListener {
                val q = cmdInput.text.toString().trim()
                if (q.isEmpty()) return@setOnClickListener
                cmdInput.setText("")
                runCommandInput(q)
            }
        }
        inputRow.addView(cmdInput)
        inputRow.addView(btnExec)
        rootLayout.addView(inputRow)

        setContentView(rootLayout)
    }

    override fun onDestroy() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) {
        }
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        try {
            val accent = AtomConfig.getAtom(this, "ui.accent", OsPrefs.getAccent(this))
            islandView.setTextColor(Color.parseColor(accent))
        } catch (_: Throwable) {
        }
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
            cmdInput.setText(spoken)
            runCommandInput(spoken)
        }
    }

    private fun applyAtoms() {
        val accent = AtomConfig.getAtom(this, "ui.accent", OsPrefs.getAccent(this))
        val fontSp = AtomConfig.getAtom(this, "ui.font_sp", "13").toFloatOrNull()?.coerceIn(10f, 24f) ?: 13f
        val hudBanner = AtomConfig.getAtom(this, "hud.title", "JARVIS 2022 • $currentProfile • Full OS #1 (1B+BYO)")
        try {
            islandView.setTextColor(Color.parseColor(accent))
        } catch (_: Exception) {
            islandView.setTextColor(Color.parseColor("#00F0FF"))
        }
        feedView.textSize = fontSp
        islandView.text = hudBanner
    }

    private fun speakOut(msg: String) {
        if (voiceEnabled && msg.isNotBlank()) {
            tts?.speak(msg.take(280), TextToSpeech.QUEUE_FLUSH, null, "jarvis_utt")
        }
    }

    private fun logLine(text: String) {
        if (!::feedView.isInitialized) return
        feedView.append("\\n$text")
        try {
            OsPrefs.appendLog(this, text)
        } catch (_: Throwable) {
        }
        if (::feedScroll.isInitialized) {
            feedScroll.post { feedScroll.fullScroll(ScrollView.FOCUS_DOWN) }
        }
    }

    private fun postBridge(path: String, jsonBody: String, onDone: (String) -> Unit) = thread {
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
            val reply = JSONObject(raw).optString("reply", raw)
            runOnUiThread { onDone(reply) }
        } catch (e: Exception) {
            runOnUiThread { onDone("Bridge notice: ${e.message}") }
        }
    }

    private fun getBridge(path: String, onResult: (String) -> Unit) {
        FullOsKernelSmoothCore.runAsync(
            task = {
                try {
                    val pClean = if (path.startsWith("/")) path else "/$path"
                    val conn = URL("http://127.0.0.1:8765$pClean").openConnection() as HttpURLConnection
                    conn.connectTimeout = 1500
                    conn.readTimeout = 2000
                    val code = conn.responseCode
                    val resp = try {
                        conn.inputStream.bufferedReader().use { it.readText() }
                    } catch (_: Exception) {
                        ""
                    }
                    conn.disconnect()
                    "[Bridge $pClean -> HTTP $code] ${resp.take(180)}"
                } catch (e: Exception) {
                    "[Bridge Offline $path] ${e.message ?: "unreachable"} (1B King offline/local fallback active)"
                }
            },
            onDone = onResult
        )
    }

    private fun runCommandInput(rawQ: String) {
        val q = rawQ.trim()
        if (q.isEmpty()) return
        logLine("\\n> $q")
        if (q.contains(";;")) {
            val parts = q.split(";;").map { it.trim() }.filter { it.isNotEmpty() }
            for (step in parts) {
                executeSingleCommand(step)
            }
        } else {
            executeSingleCommand(q)
        }
    }

    private fun switchProfile(name: String, bgHex: String, accentHex: String) {
        currentProfile = name
        rootLayout.setBackgroundColor(Color.parseColor(bgHex))
        AtomConfig.setAtom(this, "ui.accent", accentHex)
        OsPrefs.setAccent(this, accentHex)
        applyAtoms()
        val body = """{"module":"M04","action":"set","payload":${JSONObject.quote("$currentProfile 100")}}"""
        postBridge("/module_action", body) { res ->
            logLine("\\n[$currentProfile] $res")
        }
        val bound = PowerOsEngine.ruleGet(this, "on_${name.lowercase()}")
        if (!bound.isNullOrBlank()) {
            for (step in bound.split(";;").map { it.trim() }.filter { it.isNotEmpty() }) {
                executeSingleCommand(step)
            }
        }
    }

    private fun handleIncomingSystemIntent(intent: Intent?) {
        if (intent == null) return
        val bootCmd = intent.getStringExtra("jarvis_boot_cmd")?.trim().orEmpty()
        if (bootCmd.isNotEmpty()) {
            Log.i("JARVIS2022", "[System Tile/Shortcut Trigger] $bootCmd")
            try {
                FullOsKernelOmni.ingestAppend(this, "boot_cmd", bootCmd)
                executeSingleCommand(bootCmd)
            } catch (_: Exception) {
            }
        }
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
            if (shared.isNotEmpty()) {
                try {
                    FullOsKernelOmni.ingestAppend(this, "share_intake", shared)
                    FullOsKernelDbKernel.dbPut(this, "shared", shared.take(400), shared)
                } catch (_: Exception) {
                }
                Log.i("JARVIS2022", "[OS Global Share Intake] captured ${shared.length} chars")
            }
        }
    }

    private fun executeSingleCommand(q: String) {
        val low = q.lowercase()
        when {
            low == "atom list" -> {
                logLine("[Atoms]\\n${getSharedPreferences("jarvis_2022_open_atoms", Context.MODE_PRIVATE).all}")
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
            low == "model status" || low == "model" -> {
                logLine(FullOsKernel_GlobalNo1.modelStatus(this))
                return
            }
            low == "bridge ping" -> {
                getBridge("/ping") { res -> logLine(res) }
                return
            }
            low == "help" || low == "?" -> {
                logLine(FullOsKernelExt.fullCommandHelp())
                return
            }
        }
        val body = """{"text":${JSONObject.quote(q)}}"""
        postBridge("/chat", body) { res ->
            logLine(res)
        }
    }
}
"""

target = Path("app/src/main/java/com/jarvis/os2022/MainActivity.kt")
target.parent.mkdir(parents=True, exist_ok=True)
target.write_text(code.strip() + "\n", encoding="utf-8")
print("WROTE CLEAN MainActivity.kt ->", target)
