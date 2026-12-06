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

class HardwareM03Activity : AppCompatActivity() {

    private val prefsName = "jarvis_m03_prefs"
    private val cmdUrl = "http://127.0.0.1:8765/command"

    private val hwLevels = listOf("L1_NATIVE_SAFE", "L2_ADB_SHIZUKU", "L3_BRIDGE_DAEMON")
    private var hwIdx = 0
    private var ghostOps = 0
    private var macroCount = 0

    private lateinit var tvStats: TextView
    private lateinit var etMacro: EditText
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_hardware_m03)

        tvStats = findViewById(R.id.tvM03Stats)
        etMacro = findViewById(R.id.etGhostMacro)
        tvLog = findViewById(R.id.tvM03Log)

        loadState()
        refreshStats()

        findViewById<Button>(R.id.btnCycleHwLevel).setOnClickListener {
            hwIdx = (hwIdx + 1) % hwLevels.size
            saveState()
            refreshStats()
            appendLog("Hardware tier -> ${hwLevels[hwIdx]}")
        }

        findViewById<Button>(R.id.btnGhostOpRun).setOnClickListener {
            ghostOps += 1
            saveState()
            refreshStats()
            appendLog("Ghost operator pass #$ghostOps executed in ${hwLevels[hwIdx]}.")
        }

        findViewById<Button>(R.id.btnSaveGhostMacro).setOnClickListener {
            val raw = etMacro.text.toString().trim()
            if (raw.isEmpty()) {
                appendLog("Enter a ghost macro or hardware note first.")
                return@setOnClickListener
            }
            etMacro.setText("")
            macroCount += 1
            val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val existing = prefs.getString("ghost_macros", "") ?: ""
            val updated = if (existing.isEmpty()) "• [$stamp] $raw" else "$existing\n• [$stamp] $raw"
            prefs.edit().putString("ghost_macros", updated).apply()
            saveState()
            refreshStats()
            appendLog("Saved ghost macro #$macroCount: $raw")
        }

        findViewById<Button>(R.id.btnM03BridgeSync).setOnClickListener {
            val level = hwLevels[hwIdx]
            val payload = """{"module":"M03","hw_level":"$level","ghost_ops":$ghostOps,"macros":$macroCount}"""
            appendLog("Syncing M03 hardware state to 127.0.0.1:8765...")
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
            "Bridge M03 ACK (HTTP $code): $reply"
        } catch (_: Exception) {
            "Bridge M03 sync failed: start bridge.py on 127.0.0.1:8765."
        }
    }

    private fun refreshStats() {
        tvStats.text = "Level: ${hwLevels[hwIdx]} | Ghost Ops: $ghostOps | Macros: $macroCount"
    }

    private fun appendLog(line: String) {
        val prev = tvLog.text.toString()
        tvLog.text = "$prev\n$line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        hwIdx = prefs.getInt("hw_idx", 0).coerceIn(0, hwLevels.lastIndex)
        ghostOps = prefs.getInt("ghost_ops", 0)
        macroCount = prefs.getInt("macro_count", 0)
    }

    private fun saveState() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putInt("hw_idx", hwIdx)
            .putInt("ghost_ops", ghostOps)
            .putInt("macro_count", macroCount)
            .apply()
    }
}
