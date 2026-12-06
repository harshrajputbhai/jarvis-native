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

class LabM13Activity : AppCompatActivity() {

    private val prefsName = "jarvis_lab_m13_prefs"
    private val cmdUrl = "http://127.0.0.1:8765/command"

    private var scopeMode = "LOCAL_LAB"
    private var vmSnapshots = 0
    private var labNotesCount = 0

    private lateinit var tvStats: TextView
    private lateinit var etNote: EditText
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lab_m13)

        tvStats = findViewById(R.id.tvLabStats)
        etNote = findViewById(R.id.etLabNote)
        tvLog = findViewById(R.id.tvLabLog)

        loadState()
        refreshStats()

        findViewById<Button>(R.id.btnVmSnapshot).setOnClickListener {
            vmSnapshots += 1
            saveState()
            refreshStats()
            appendLog("Created VM / Ubuntu lab snapshot #$vmSnapshots (archive target: 5 TB Drive).")
        }

        findViewById<Button>(R.id.btnSandboxMode).setOnClickListener {
            scopeMode = if (scopeMode == "LOCAL_LAB") "UBUNTU_VM_SANDBOX" else "LOCAL_LAB"
            saveState()
            refreshStats()
            appendLog("Lab scope -> $scopeMode")
        }

        findViewById<Button>(R.id.btnSaveLabNote).setOnClickListener {
            val raw = etNote.text.toString().trim()
            if (raw.isEmpty()) {
                appendLog("Enter an authorized lab note or VM task first.")
                return@setOnClickListener
            }
            etNote.setText("")
            labNotesCount += 1
            val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val existing = prefs.getString("lab_entries", "") ?: ""
            val updated = if (existing.isEmpty()) "• [$stamp] $raw" else "$existing\n• [$stamp] $raw"
            prefs.edit().putString("lab_entries", updated).apply()
            saveState()
            refreshStats()
            appendLog("Saved lab entry #$labNotesCount: $raw")
        }

        findViewById<Button>(R.id.btnLabBridgeSync).setOnClickListener {
            val payload = """{"module":"M13","scope":"$scopeMode","vm_snapshots":$vmSnapshots,"notes":$labNotesCount}"""
            appendLog("Syncing M13 lab state to 127.0.0.1:8765...")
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
            "Bridge M13 ACK (HTTP $code): $reply"
        } catch (_: Exception) {
            "Bridge M13 sync failed: start bridge.py on 127.0.0.1:8765."
        }
    }

    private fun refreshStats() {
        tvStats.text = "Scope: $scopeMode | VM Snapshots: $vmSnapshots | Lab Notes: $labNotesCount"
    }

    private fun appendLog(line: String) {
        val prev = tvLog.text.toString()
        tvLog.text = "$prev\n$line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        scopeMode = prefs.getString("scope_mode", "LOCAL_LAB") ?: "LOCAL_LAB"
        vmSnapshots = prefs.getInt("vm_snapshots", 0)
        labNotesCount = prefs.getInt("lab_notes_count", 0)
    }

    private fun saveState() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putString("scope_mode", scopeMode)
            .putInt("vm_snapshots", vmSnapshots)
            .putInt("lab_notes_count", labNotesCount)
            .apply()
    }
}
