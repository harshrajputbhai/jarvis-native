package com.jarvis.os2022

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
    private val reqVoice = 702
    private var currentProfile = "iOS"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val root = findViewById<LinearLayout>(R.id.rootJarvis)
        val island = findViewById<TextView>(R.id.tvIsland)
        val feed = findViewById<TextView>(R.id.tvFeed)
        val cmdInput = findViewById<EditText>(R.id.etCommand)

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

        fun switchProfile(name: String, bgHex: String, accentHex: Int) {
            currentProfile = name
            root.setBackgroundColor(Color.parseColor(bgHex))
            island.setTextColor(accentHex)
            island.text = "JARVIS 2022 • $currentProfile • Limitless BYO Mode"
            val body = """{"module":"M04","action":"set","payload":${org.json.JSONObject.quote("$currentProfile 95")}}"""
            postBridge("/module_action", body) { res ->
                feed.append("\n\n[$currentProfile] $res")
            }
        }

        findViewById<Button>(R.id.btnProfIos).setOnClickListener {
            switchProfile("iOS", "#05080F", Color.parseColor("#38BDF8"))
        }
        findViewById<Button>(R.id.btnProfStark).setOnClickListener {
            switchProfile("StarkHUD", "#030914", Color.parseColor("#00F0FF"))
        }
        findViewById<Button>(R.id.btnProfStudy).setOnClickListener {
            switchProfile("Study", "#0A1020", Color.parseColor("#A78BFA"))
        }
        findViewById<Button>(R.id.btnVoiceStt).setOnClickListener {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            }
            try {
                startActivityForResult(intent, reqVoice)
            } catch (_: Exception) {
                feed.append("\nVoice STT not available on this device.")
            }
        }

        findViewById<Button>(R.id.btnExec).setOnClickListener {
            val q = cmdInput.text.toString().trim()
            if (q.isEmpty()) return@setOnClickListener
            feed.append("\n\n> $q")
            cmdInput.setText("")
            val body = """{"text":${org.json.JSONObject.quote(q)}}"""
            postBridge("/chat", body) { res ->
                feed.append("\n$res")
            }
        }

        findViewById<Button>(R.id.btnOpenModules).setOnClickListener {
            startActivity(Intent(this, ModuleWorkspaceActivity::class.java))
        }
        findViewById<Button>(R.id.btnOpenKeysSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        thread {
            try {
                val conn = (URL("http://127.0.0.1:8765/ping").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 2500
                    readTimeout = 3500
                }
                val raw = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                val pong = org.json.JSONObject(raw).optString("reply", raw)
                runOnUiThread { feed.append("\n\n$pong") }
            } catch (_: Exception) {
                runOnUiThread {
                    feed.append("\n\nLocal bridge 127.0.0.1:8765 standby — UI & local tools ready.")
                }
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == reqVoice && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: return
            findViewById<EditText>(R.id.etCommand).setText(spoken)
            findViewById<Button>(R.id.btnExec).performClick()
        }
    }
}
