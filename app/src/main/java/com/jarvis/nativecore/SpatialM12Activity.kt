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

class SpatialM12Activity : AppCompatActivity() {

    private val prefsName = "jarvis_spatial_m12_prefs"
    private val cmdUrl = "http://127.0.0.1:8765/command"

    private val hudModes = listOf("ARC_GRID", "HOLO_WIREFRAME", "SENSOR_TELEMETRY")
    private var hudIdx = 0
    private var calibrations = 0
    private var anchorCount = 0

    private lateinit var tvStats: TextView
    private lateinit var etAnchor: EditText
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_spatial_m12)

        tvStats = findViewById(R.id.tvSpatialStats)
        etAnchor = findViewById(R.id.etSpatialAnchor)
        tvLog = findViewById(R.id.tvSpatialLog)

        loadState()
        refreshStats()

        findViewById<Button>(R.id.btnCalibrateSensors).setOnClickListener {
            calibrations += 1
            saveState()
            refreshStats()
            appendLog("Sensor calibration pass #$calibrations completed (gyro/accel/compass ready).")
        }

        findViewById<Button>(R.id.btnCycleHudMode).setOnClickListener {
            hudIdx = (hudIdx + 1) % hudModes.size
            saveState()
            refreshStats()
            appendLog("Spatial HUD mode -> ${hudModes[hudIdx]}")
        }

        findViewById<Button>(R.id.btnSaveSpatialAnchor).setOnClickListener {
            val raw = etAnchor.text.toString().trim()
            if (raw.isEmpty()) {
                appendLog("Enter a spatial anchor or sensor note first.")
                return@setOnClickListener
            }
            etAnchor.setText("")
            anchorCount += 1
            val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val existing = prefs.getString("spatial_anchors", "") ?: ""
            val updated = if (existing.isEmpty()) "• [$stamp] $raw" else "$existing\n• [$stamp] $raw"
            prefs.edit().putString("spatial_anchors", updated).apply()
            saveState()
            refreshStats()
            appendLog("Saved spatial anchor #$anchorCount: $raw")
        }

        findViewById<Button>(R.id.btnSpatialBridgeSync).setOnClickListener {
            val mode = hudModes[hudIdx]
            val payload = """{"module":"M12","hud_mode":"$mode","calibrations":$calibrations,"anchors":$anchorCount}"""
            appendLog("Syncing M12 spatial state to 127.0.0.1:8765...")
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
            "Bridge M12 ACK (HTTP $code): $reply"
        } catch (_: Exception) {
            "Bridge M12 sync failed: start bridge.py on 127.0.0.1:8765."
        }
    }

    private fun refreshStats() {
        tvStats.text = "HUD Mode: ${hudModes[hudIdx]} | Calibrations: $calibrations | Anchors: $anchorCount"
    }

    private fun appendLog(line: String) {
        val prev = tvLog.text.toString()
        tvLog.text = "$prev\n$line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        hudIdx = prefs.getInt("hud_idx", 0).coerceIn(0, hudModes.lastIndex)
        calibrations = prefs.getInt("calibrations", 0)
        anchorCount = prefs.getInt("anchor_count", 0)
    }

    private fun saveState() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putInt("hud_idx", hudIdx)
            .putInt("calibrations", calibrations)
            .putInt("anchor_count", anchorCount)
            .apply()
    }
}
