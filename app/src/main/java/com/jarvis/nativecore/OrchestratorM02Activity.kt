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

class OrchestratorM02Activity : AppCompatActivity() {

    private val prefsName = "jarvis_m02_prefs"
    private val cmdUrl = "http://127.0.0.1:8765/command"

    private val routerModes = listOf("FAST_NATIVE", "DEEP_CONTEXT", "BRIDGE_PRIORITY")
    private var routerIdx = 0
    private var pinnedCount = 0
    private var recallCount = 0

    private lateinit var tvStats: TextView
    private lateinit var etPin: EditText
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_orchestrator_m02)

        tvStats = findViewById(R.id.tvM02Stats)
        etPin = findViewById(R.id.etMemoryPin)
        tvLog = findViewById(R.id.tvM02Log)

        loadState()
        refreshStats()

        findViewById<Button>(R.id.btnCycleRouter).setOnClickListener {
            routerIdx = (routerIdx + 1) % routerModes.size
            saveState()
            refreshStats()
            appendLog("Router mode -> ${routerModes[routerIdx]}")
        }

        findViewById<Button>(R.id.btnRecallMemory).setOnClickListener {
            recallCount += 1
            saveState()
            refreshStats()
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val mems = prefs.getString("pinned_memories", "No pinned memories yet.") ?: "None"
            appendLog("Memory Recall #$recallCount:\n$mems")
        }

        findViewById<Button>(R.id.btnPinMemory).setOnClickListener {
            val raw = etPin.text.toString().trim()
            if (raw.isEmpty()) {
                appendLog("Enter a memory note or context rule first.")
                return@setOnClickListener
            }
            etPin.setText("")
            pinnedCount += 1
            val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val existing = prefs.getString("pinned_memories", "") ?: ""
            val updated = if (existing.isEmpty()) "• [$stamp] $raw" else "$existing\n• [$stamp] $raw"
            prefs.edit().putString("pinned_memories", updated).apply()
            saveState()
            refreshStats()
            appendLog("Pinned memory #$pinnedCount: $raw")
        }

        findViewById<Button>(R.id.btnM02BridgeSync).setOnClickListener {
            val mode = routerModes[routerIdx]
            val payload = """{"module":"M02","router":"$mode","pinned":$pinnedCount,"recalls":$recallCount}"""
            appendLog("Syncing M02 orchestrator state to 127.0.0.1:8765...")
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
            "Bridge M02 ACK (HTTP $code): $reply"
        } catch (_: Exception) {
            "Bridge M02 sync failed: start bridge.py on 127.0.0.1:8765."
        }
    }

    private fun refreshStats() {
        tvStats.text = "Router: ${routerModes[routerIdx]} | Pinned Memories: $pinnedCount | Recalls: $recallCount"
    }

    private fun appendLog(line: String) {
        val prev = tvLog.text.toString()
        tvLog.text = "$prev\n$line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        routerIdx = prefs.getInt("router_idx", 0).coerceIn(0, routerModes.lastIndex)
        pinnedCount = prefs.getInt("pinned_count", 0)
        recallCount = prefs.getInt("recall_count", 0)
    }

    private fun saveState() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putInt("router_idx", routerIdx)
            .putInt("pinned_count", pinnedCount)
            .putInt("recall_count", recallCount)
            .apply()
    }
}
