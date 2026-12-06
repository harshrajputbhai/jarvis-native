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

class KernelM01Activity : AppCompatActivity() {

    private val prefsName = "jarvis_kernel_m01_prefs"
    private val cmdUrl = "http://127.0.0.1:8765/command"

    private val brainStates = listOf("LIVING_CORE", "VOICE_STANDBY", "HIGH_FOCUS")
    private var stateIdx = 0
    private var pulseCount = 0
    private var voiceCount = 0

    private lateinit var tvStats: TextView
    private lateinit var etDirective: EditText
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_kernel_m01)

        tvStats = findViewById(R.id.tvKernelM01Stats)
        etDirective = findViewById(R.id.etKernelDirective)
        tvLog = findViewById(R.id.tvKernelM01Log)

        loadState()
        refreshStats()

        findViewById<Button>(R.id.btnBrainPulse).setOnClickListener {
            pulseCount += 1
            stateIdx = (stateIdx + 1) % brainStates.size
            saveState()
            refreshStats()
            appendLog("Brain pulse #$pulseCount -> State: ${brainStates[stateIdx]}")
        }

        findViewById<Button>(R.id.btnVoiceTrigger).setOnClickListener {
            voiceCount += 1
            saveState()
            refreshStats()
            appendLog("Voice dispatch #$voiceCount queued in M01 kernel.")
        }

        findViewById<Button>(R.id.btnSaveKernelDirective).setOnClickListener {
            val raw = etDirective.text.toString().trim()
            if (raw.isEmpty()) {
                appendLog("Enter a kernel directive or voice note first.")
                return@setOnClickListener
            }
            etDirective.setText("")
            val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val existing = prefs.getString("directives", "") ?: ""
            val updated = if (existing.isEmpty()) "• [$stamp] $raw" else "$existing\n• [$stamp] $raw"
            prefs.edit().putString("directives", updated).apply()
            appendLog("Saved M01 directive: $raw")
        }

        findViewById<Button>(R.id.btnKernelM01BridgeSync).setOnClickListener {
            val state = brainStates[stateIdx]
            val payload = """{"module":"M01","state":"$state","pulses":$pulseCount,"voice_dispatches":$voiceCount}"""
            appendLog("Syncing M01 kernel state to 127.0.0.1:8765...")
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
            "Bridge M01 ACK (HTTP $code): $reply"
        } catch (_: Exception) {
            "Bridge M01 sync failed: start bridge.py on 127.0.0.1:8765."
        }
    }

    private fun refreshStats() {
        tvStats.text = "Brain State: ${brainStates[stateIdx]} | Pulses: $pulseCount | Voice Dispatches: $voiceCount"
    }

    private fun appendLog(line: String) {
        val prev = tvLog.text.toString()
        tvLog.text = "$prev\n$line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        stateIdx = prefs.getInt("state_idx", 0).coerceIn(0, brainStates.lastIndex)
        pulseCount = prefs.getInt("pulse_count", 0)
        voiceCount = prefs.getInt("voice_count", 0)
    }

    private fun saveState() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putInt("state_idx", stateIdx)
            .putInt("pulse_count", pulseCount)
            .putInt("voice_count", voiceCount)
            .apply()
    }
}
