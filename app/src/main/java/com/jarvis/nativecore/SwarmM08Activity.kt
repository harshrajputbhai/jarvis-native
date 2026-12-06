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

class SwarmM08Activity : AppCompatActivity() {

    private val prefsName = "jarvis_m08_prefs"
    private val cmdUrl = "http://127.0.0.1:8765/command"

    private val meshModes = listOf("LOCAL_MESH", "TERMUX_UBUNTU_LINK", "DRIVE_5TB_RELAY")
    private var meshIdx = 0
    private var activeNodes = 1
    private var syncCount = 0

    private lateinit var tvStats: TextView
    private lateinit var etTask: EditText
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_swarm_m08)

        tvStats = findViewById(R.id.tvM08Stats)
        etTask = findViewById(R.id.etSwarmTask)
        tvLog = findViewById(R.id.tvM08Log)

        loadState()
        refreshStats()

        findViewById<Button>(R.id.btnAddSwarmNode).setOnClickListener {
            activeNodes += 1
            saveState()
            refreshStats()
            appendLog("Registered swarm node #$activeNodes in ${meshModes[meshIdx]}.")
        }

        findViewById<Button>(R.id.btnCycleMeshMode).setOnClickListener {
            meshIdx = (meshIdx + 1) % meshModes.size
            saveState()
            refreshStats()
            appendLog("Swarm topology -> ${meshModes[meshIdx]}")
        }

        findViewById<Button>(R.id.btnSaveSwarmTask).setOnClickListener {
            val raw = etTask.text.toString().trim()
            if (raw.isEmpty()) {
                appendLog("Enter a cross-platform task or node note first.")
                return@setOnClickListener
            }
            etTask.setText("")
            val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val existing = prefs.getString("swarm_tasks", "") ?: ""
            val updated = if (existing.isEmpty()) "• [$stamp] $raw" else "$existing\n• [$stamp] $raw"
            prefs.edit().putString("swarm_tasks", updated).apply()
            appendLog("Saved swarm task: $raw")
        }

        findViewById<Button>(R.id.btnM08BridgeSync).setOnClickListener {
            syncCount += 1
            saveState()
            refreshStats()
            val mode = meshModes[meshIdx]
            val payload = """{"module":"M08","mesh":"$mode","nodes":$activeNodes,"syncs":$syncCount}"""
            appendLog("Syncing M08 swarm state to 127.0.0.1:8765...")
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
            "Bridge M08 ACK (HTTP $code): $reply"
        } catch (_: Exception) {
            "Bridge M08 sync failed: start bridge.py on 127.0.0.1:8765."
        }
    }

    private fun refreshStats() {
        tvStats.text = "Swarm Topology: ${meshModes[meshIdx]} | Active Nodes: $activeNodes | Syncs: $syncCount"
    }

    private fun appendLog(line: String) {
        val prev = tvLog.text.toString()
        tvLog.text = "$prev\n$line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        meshIdx = prefs.getInt("mesh_idx", 0).coerceIn(0, meshModes.lastIndex)
        activeNodes = prefs.getInt("active_nodes", 1).coerceAtLeast(1)
        syncCount = prefs.getInt("sync_count", 0)
    }

    private fun saveState() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putInt("mesh_idx", meshIdx)
            .putInt("active_nodes", activeNodes)
            .putInt("sync_count", syncCount)
            .apply()
    }
}
