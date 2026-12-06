package com.jarvis.nativecore

import android.content.Context
import android.content.Intent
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

class MainActivity : AppCompatActivity() {

    private val prefsName = "jarvis_native_prefs"
    private val bridgeUrl = "http://127.0.0.1:8765/health"

    private val profiles = listOf("STARK", "STUDY", "STEALTH")
    private var profileIndex = 0
    private var currentSpace = 1
    private var snapshotCount = 0
    private var stealthActive = false

    private lateinit var tvKernelSub: TextView
    private lateinit var tvBridgeStatus: TextView
    private lateinit var etCommandInput: EditText
    private lateinit var tvConsoleLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        loadState()

        tvKernelSub = findViewById(R.id.tvKernelSub)
        tvBridgeStatus = findViewById(R.id.tvBridgeStatus)
        etCommandInput = findViewById(R.id.etCommandInput)
        tvConsoleLog = findViewById(R.id.tvConsoleLog)

        val btnProfileCycle = findViewById<Button>(R.id.btnProfileCycle)
        val btnSpaceNext = findViewById<Button>(R.id.btnSpaceNext)
        val btnSnapshot = findViewById<Button>(R.id.btnSnapshot)
        val btnBridgePing = findViewById<Button>(R.id.btnBridgePing)
        val btnOpenModules = findViewById<Button>(R.id.btnOpenModules)
        val btnStealthToggle = findViewById<Button>(R.id.btnStealthToggle)
        val btnSendCommand = findViewById<Button>(R.id.btnSendCommand)
        val btnSaveMemory = findViewById<Button>(R.id.btnSaveMemory)

        refreshHeader()

        btnProfileCycle.setOnClickListener {
            profileIndex = (profileIndex + 1) % profiles.size
            stealthActive = profiles[profileIndex] == "STEALTH"
            saveState()
            refreshHeader()
            appendLog("Profile switched -> ${profiles[profileIndex]}")
        }

        btnSpaceNext.setOnClickListener {
            currentSpace = if (currentSpace >= 4) 1 else currentSpace + 1
            saveState()
            refreshHeader()
            appendLog("Active Space -> $currentSpace/4")
        }

        btnSnapshot.setOnClickListener {
            snapshotCount += 1
            val stamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
            saveState()
            appendLog("Snapshot #$snapshotCount saved at $stamp (Profile=${profiles[profileIndex]}, Space=$currentSpace/4)")
        }

        btnBridgePing.setOnClickListener {
            tvBridgeStatus.text = "Bridge (127.0.0.1:8765): Checking..."
            thread {
                val result = checkBridgeHealth()
                runOnUiThread {
                    tvBridgeStatus.text = result
                    appendLog(result)
                }
            }
        }

        btnOpenModules.setOnClickListener {
            startActivity(Intent(this, ModulesActivity::class.java))
        }

        btnStealthToggle.setOnClickListener {
            stealthActive = !stealthActive
            profileIndex = if (stealthActive) 2 else 0
            saveState()
            refreshHeader()
            appendLog("Stealth Mode -> ${if (stealthActive) "ENABLED" else "OFF"}")
        }

        btnSendCommand.setOnClickListener {
            val raw = etCommandInput.text.toString().trim()
            if (raw.isEmpty()) {
                appendLog("Input empty: type a command or note first.")
                return@setOnClickListener
            }
            etCommandInput.setText("")
            handleCommand(raw)
        }

        btnSaveMemory.setOnClickListener {
            val note = etCommandInput.text.toString().trim()
            if (note.isEmpty()) {
                appendLog("Nothing to save in memory.")
                return@setOnClickListener
            }
            etCommandInput.setText("")
            saveMemoryEntry(note)
        }
    }

    private fun handleCommand(cmd: String) {
        when {
            cmd.equals("status", ignoreCase = true) -> {
                appendLog("Status -> Profile=${profiles[profileIndex]}, Space=$currentSpace/4, Stealth=$stealthActive, Snapshots=$snapshotCount")
            }
            cmd.equals("memory", ignoreCase = true) -> {
                val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
                val mem = prefs.getString("memory_log", "No memories saved yet.") ?: "Empty"
                appendLog("--- MEMORY LOG ---\n$mem")
            }
            cmd.startsWith("space ", ignoreCase = true) -> {
                val num = cmd.removePrefix("space ").trim().toIntOrNull()
                if (num != null && num in 1..4) {
                    currentSpace = num
                    saveState()
                    refreshHeader()
                    appendLog("Switched to Space $currentSpace/4")
                } else {
                    appendLog("Use: space 1 / space 2 / space 3 / space 4")
                }
            }
            else -> {
                appendLog("CMD [$cmd] queued in fast native core.")
            }
        }
    }

    private fun saveMemoryEntry(note: String) {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
        val existing = prefs.getString("memory_log", "") ?: ""
        val updated = if (existing.isEmpty()) "• [$stamp] $note" else "$existing\n• [$stamp] $note"
        prefs.edit().putString("memory_log", updated).apply()
        appendLog("Memory saved: $note")
    }

    private fun checkBridgeHealth(): String {
        return try {
            val conn = (URL(bridgeUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 1800
                readTimeout = 1800
            }
            val code = conn.responseCode
            conn.disconnect()
            "Bridge (127.0.0.1:8765): ONLINE (HTTP $code)"
        } catch (_: Exception) {
            "Bridge (127.0.0.1:8765): OFFLINE (start bridge.py in Part N5)"
        }
    }

    private fun refreshHeader() {
        val stealthTag = if (stealthActive) " • STEALTH ON" else ""
        tvKernelSub.text = "Kotlin Native • Profile: ${profiles[profileIndex]} • Space: $currentSpace/4$stealthTag"
    }

    private fun appendLog(line: String) {
        val prev = tvConsoleLog.text.toString()
        tvConsoleLog.text = "$prev\n$line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        profileIndex = prefs.getInt("profile_index", 0).coerceIn(0, profiles.lastIndex)
        currentSpace = prefs.getInt("current_space", 1).coerceIn(1, 4)
        snapshotCount = prefs.getInt("snapshot_count", 0)
        stealthActive = prefs.getBoolean("stealth_active", false)
    }

    private fun saveState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt("profile_index", profileIndex)
            .putInt("current_space", currentSpace)
            .putInt("snapshot_count", snapshotCount)
            .putBoolean("stealth_active", stealthActive)
            .apply()
    }

    private fun appendOutput(msg: String) {
        runOnUiThread {
            try {
                val tvField = this.javaClass.declaredFields.firstOrNull {
                    android.widget.TextView::class.java.isAssignableFrom(it.type)
                }
                if (tvField != null) {
                    tvField.isAccessible = true
                    val tv = tvField.get(this) as? android.widget.TextView
                    if (tv != null) {
                        val cur = tv.text?.toString().orEmpty()
                        tv.text = if (cur.isBlank()) msg else "$cur\n$msg"
                    }
                }
            } catch (_: Exception) {}
        }
    }

    private fun callBridge(path: String, payloadJson: String?, onDone: (Boolean, String) -> Unit) {
        Thread {
            try {
                val conn = (java.net.URL("http://127.0.0.1:8765$path").openConnection() as java.net.HttpURLConnection).apply {
                    requestMethod = if (payloadJson != null) "POST" else "GET"
                    connectTimeout = 3000
                    readTimeout = 60000
                    if (payloadJson != null) {
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json; charset=utf-8")
                        outputStream.use { it.write(payloadJson.toByteArray(Charsets.UTF_8)) }
                    }
                }
                val ok = conn.responseCode in 200..299
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val reply = try { org.json.JSONObject(body).optString("reply", body) } catch (_: Exception) { body }
                runOnUiThread { onDone(ok, reply) }
            } catch (e: Exception) {
                runOnUiThread { onDone(false, "Bridge offline (8765): ${e.message}") }
            }
        }.start()
    }

    private fun syncModuleState(moduleId: String, enabled: Boolean) {
        Thread {
            try {
                val payload = "{\"module\":\"$moduleId\",\"enabled\":$enabled}"
                val conn = (java.net.URL("http://127.0.0.1:8765/module").openConnection() as java.net.HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 2500
                    readTimeout = 5000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
                }
                conn.responseCode
                conn.disconnect()
            } catch (_: Exception) {}
        }.start()
    }
}
