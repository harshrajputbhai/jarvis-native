package com.jarvis.mini

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.speech.RecognizerIntent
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
    private val reqVoice = 701
    private var modePrefix = "pool:"
    private var activeProfile = "iOS"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val root = findViewById<LinearLayout>(R.id.rootLayout)
        val island = findViewById<TextView>(R.id.tvDynamicIsland)
        val out = findViewById<TextView>(R.id.tvOutput)
        val input = findViewById<EditText>(R.id.etPrompt)

        fun runQuick(mod: String, act: String, pay: String) {
            out.text = "Running $mod:$act..."
            val body = """{"module":${org.json.JSONObject.quote(mod)},"action":${org.json.JSONObject.quote(act)},"payload":${org.json.JSONObject.quote(pay)}}"""
            postJson("/module_action", body) { r -> runOnUiThread { out.text = r } }
        }

        fun applyProfile(name: String, bgHex: String, accentHex: Int) {
            activeProfile = name
            root.setBackgroundColor(Color.parseColor(bgHex))
            island.setTextColor(accentHex)
            island.text = "iOS HUD • Profile: $activeProfile • Mode: ${modePrefix.dropLast(1).uppercase()}"
            runQuick("M04", "set", "$activeProfile 85")
        }

        findViewById<Button>(R.id.btnProfileIos).setOnClickListener {
            applyProfile("iOS", "#080B12", Color.parseColor("#38BDF8"))
        }
        findViewById<Button>(R.id.btnProfileStark).setOnClickListener {
            applyProfile("StarkHUD", "#040A14", Color.parseColor("#00F0FF"))
        }
        findViewById<Button>(R.id.btnProfileStudy).setOnClickListener {
            applyProfile("Study", "#0B111E", Color.parseColor("#A78BFA"))
        }
        findViewById<Button>(R.id.btnModules).setOnClickListener {
            startActivity(Intent(this, ModulesActivity::class.java))
        }
        findViewById<Button>(R.id.btnPool).setOnClickListener {
            modePrefix = "pool:"
            island.text = "iOS HUD • Profile: $activeProfile • Mode: POOL 57+"
            runQuick("M01", "briefing", "")
        }
        findViewById<Button>(R.id.btnSwarm).setOnClickListener {
            modePrefix = "swarm:"
            island.text = "iOS HUD • Profile: $activeProfile • Mode: SWARM"
            runQuick("M16", "xp", "25")
        }
        findViewById<Button>(R.id.btn1B).setOnClickListener {
            modePrefix = "1b:"
            island.text = "iOS HUD • Profile: $activeProfile • Mode: LOCAL 1B"
            runQuick("M09", "calc", "12*12")
        }
        findViewById<Button>(R.id.btnVoice).setOnClickListener {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            }
            try { startActivityForResult(intent, reqVoice) } catch (_: Exception) { out.text = "Voice STT unavailable" }
        }
        findViewById<Button>(R.id.btnSend).setOnClickListener {
            val q = input.text.toString().trim()
            if (q.isEmpty()) return@setOnClickListener
            val payloadText = if (q.contains(":") || q.startsWith("M", ignoreCase = true)) q else "$modePrefix$q"
            out.text = "Processing..."
            postJson("/chat", """{"text":${org.json.JSONObject.quote(payloadText)}}""") { r ->
                runOnUiThread { out.text = r }
            }
        }

        getPing { r -> runOnUiThread { out.text = r } }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == reqVoice && resultCode == RESULT_OK) {
            val hit = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return
            findViewById<EditText>(R.id.etPrompt).setText(hit)
            findViewById<Button>(R.id.btnSend).performClick()
        }
    }

    private fun getPing(cb: (String) -> Unit) = thread {
        try {
            val conn = (URL("http://127.0.0.1:8765/ping").openConnection() as HttpURLConnection).apply { connectTimeout = 2500; readTimeout = 3500 }
            val txt = BufferedReader(InputStreamReader(conn.inputStream)).readText()
            cb(org.json.JSONObject(txt).optString("reply", txt))
        } catch (e: Exception) { cb("Bridge offline: ${e.message}") }
    }

    private fun postJson(path: String, body: String, cb: (String) -> Unit) = thread {
        try {
            val conn = (URL("http://127.0.0.1:8765$path").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 3000
                readTimeout = 25000
                setRequestProperty("Content-Type", "application/json")
            }
            OutputStreamWriter(conn.outputStream).use { it.write(body); it.flush() }
            val txt = BufferedReader(InputStreamReader(conn.inputStream)).readText()
            cb(org.json.JSONObject(txt).optString("reply", txt))
        } catch (e: Exception) { cb("Error: ${e.message}") }
    }
}
