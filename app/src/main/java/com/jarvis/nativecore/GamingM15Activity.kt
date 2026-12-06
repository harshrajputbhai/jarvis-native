package com.jarvis.nativecore

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread

class GamingM15Activity : AppCompatActivity() {

    private val prefsName = "jarvis_game_m15_prefs"
    private val cmdUrl = "http://127.0.0.1:8765/command"

    private var turboEnabled = true
    private var streamSessions = 0
    private var configCount = 0

    private lateinit var tvStats: TextView
    private lateinit var etConfig: EditText
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_gaming_m15)

        tvStats = findViewById(R.id.tvGameStats)
        etConfig = findViewById(R.id.etGameConfig)
        tvLog = findViewById(R.id.tvGameLog)

        loadState()
        refreshStats()

        findViewById<Button>(R.id.btnTurboToggle).setOnClickListener {
            turboEnabled = !turboEnabled
            saveState()
            refreshStats()
            appendLog("Game Turbo -> ${if (turboEnabled) "ON (Performance)" else "OFF (Balanced)"}")
        }

        findViewById<Button>(R.id.btnStreamSession).setOnClickListener {
            streamSessions += 1
            saveState()
            refreshStats()
            appendLog("Logged cloud/stream session #$streamSessions.")
        }

        findViewById<Button>(R.id.btnSaveGameConfig).setOnClickListener {
            val raw = etConfig.text.toString().trim()
            if (raw.isEmpty()) {
                appendLog("Enter a sensitivity or gaming profile note first.")
                return@setOnClickListener
            }
            etConfig.setText("")
            configCount += 1
            val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val existing = prefs.getString("game_configs", "") ?: ""
            val updated = if (existing.isEmpty()) "• [$stamp] $raw" else "$existing\n• [$stamp] $raw"
            prefs.edit().putString("game_configs", updated).apply()
            saveState()
            refreshStats()
            appendLog("Saved gaming profile #$configCount: $raw")
        }

        findViewById<Button>(R.id.btnGameBridgeSync).setOnClickListener {
            val payload = """{"module":"M15","turbo":$turboEnabled,"stream_sessions":$streamSessions,"configs":$configCount}"""
            appendLog("Syncing M15 gaming state to 127.0.0.1:8765...")
            thread {
                val res = postToBridge(payload)
                runOnUiThread { appendLog(res) }
            }
        }
    }

    private fun postToBridge(jsonBody: String): String {
        return try {
            val conn = (URL(cmdUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 2000
                readTimeout = 2000
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val reply = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            "Bridge M15 ACK (HTTP $code): $reply"
        } catch (_: Exception) {
            "Bridge M15 sync failed: start bridge.py on 127.0.0.1:8765."
        }
    }

    private fun refreshStats() {
        tvStats.text = "Game Turbo: ${if (turboEnabled) "ON" else "OFF"} | Stream Sessions: $streamSessions | Configs Saved: $configCount"
    }

    private fun appendLog(line: String) {
        val prev = tvLog.text.toString()
        tvLog.text = "$prev\n$line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        turboEnabled = prefs.getBoolean("turbo_enabled", true)
        streamSessions = prefs.getInt("stream_sessions", 0)
        configCount = prefs.getInt("config_count", 0)
    }

    private fun saveState() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putBoolean("turbo_enabled", turboEnabled)
            .putInt("stream_sessions", streamSessions)
            .putInt("config_count", configCount)
            .apply()
    }
}
