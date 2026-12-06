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

class RadarM11Activity : AppCompatActivity() {

    private val prefsName = "jarvis_radar_m11_prefs"
    private val cmdUrl = "http://127.0.0.1:8765/command"

    private var scanCount = 0
    private var signalCount = 0
    private val radarModes = listOf("TARGETED_RADAR", "OPPORTUNITY_WATCH", "DIGEST_QUEUE")
    private var modeIdx = 0

    private lateinit var tvStats: TextView
    private lateinit var etQuery: EditText
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_radar_m11)

        tvStats = findViewById(R.id.tvRadarStats)
        etQuery = findViewById(R.id.etRadarQuery)
        tvLog = findViewById(R.id.tvRadarLog)

        loadState()
        refreshStats()

        findViewById<Button>(R.id.btnTriggerScan).setOnClickListener {
            scanCount += 1
            saveState()
            refreshStats()
            appendLog("Radar scan #$scanCount executed in ${radarModes[modeIdx]} mode.")
        }

        findViewById<Button>(R.id.btnRadarMode).setOnClickListener {
            modeIdx = (modeIdx + 1) % radarModes.size
            saveState()
            refreshStats()
            appendLog("Radar mode -> ${radarModes[modeIdx]}")
        }

        findViewById<Button>(R.id.btnSaveRadarSignal).setOnClickListener {
            val raw = etQuery.text.toString().trim()
            if (raw.isEmpty()) {
                appendLog("Enter a research topic or opportunity signal first.")
                return@setOnClickListener
            }
            etQuery.setText("")
            signalCount += 1
            val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val existing = prefs.getString("radar_signals", "") ?: ""
            val updated = if (existing.isEmpty()) "• [$stamp] $raw" else "$existing\n• [$stamp] $raw"
            prefs.edit().putString("radar_signals", updated).apply()
            saveState()
            refreshStats()
            appendLog("Saved signal #$signalCount: $raw")
        }

        findViewById<Button>(R.id.btnRadarBridgeSync).setOnClickListener {
            val mode = radarModes[modeIdx]
            val payload = """{"module":"M11","scans":$scanCount,"signals":$signalCount,"mode":"$mode"}"""
            appendLog("Syncing M11 radar state to 127.0.0.1:8765...")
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
            "Bridge M11 ACK (HTTP $code): $reply"
        } catch (_: Exception) {
            "Bridge M11 sync failed: start bridge.py on 127.0.0.1:8765."
        }
    }

    private fun refreshStats() {
        tvStats.text = "Radar Scans: $scanCount | Signals Saved: $signalCount | Mode: ${radarModes[modeIdx]}"
    }

    private fun appendLog(line: String) {
        val prev = tvLog.text.toString()
        tvLog.text = "$prev\n$line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        scanCount = prefs.getInt("scan_count", 0)
        signalCount = prefs.getInt("signal_count", 0)
        modeIdx = prefs.getInt("mode_idx", 0).coerceIn(0, radarModes.lastIndex)
    }

    private fun saveState() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putInt("scan_count", scanCount)
            .putInt("signal_count", signalCount)
            .putInt("mode_idx", modeIdx)
            .apply()
    }
}
