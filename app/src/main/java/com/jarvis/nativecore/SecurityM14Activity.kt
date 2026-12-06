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

class SecurityM14Activity : AppCompatActivity() {

    private val prefsName = "jarvis_sec_m14_prefs"
    private val cmdUrl = "http://127.0.0.1:8765/command"

    private var shieldArmed = true
    private var disguiseMode = "NORMAL"
    private var alertCount = 0

    private lateinit var tvStatus: TextView
    private lateinit var etNote: EditText
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_security_m14)

        tvStatus = findViewById(R.id.tvSecStatus)
        etNote = findViewById(R.id.etSecNote)
        tvLog = findViewById(R.id.tvSecLog)

        loadState()
        refreshStatus()

        findViewById<Button>(R.id.btnShieldToggle).setOnClickListener {
            shieldArmed = !shieldArmed
            saveState()
            refreshStatus()
            appendLog("Shield Mode -> ${if (shieldArmed) "ARMED" else "STANDBY"}")
        }

        findViewById<Button>(R.id.btnCamouflageToggle).setOnClickListener {
            disguiseMode = if (disguiseMode == "NORMAL") "CALCULATOR_DECOY" else "NORMAL"
            saveState()
            refreshStatus()
            appendLog("Camouflage -> $disguiseMode")
        }

        findViewById<Button>(R.id.btnPanicDrill).setOnClickListener {
            alertCount += 1
            saveState()
            refreshStatus()
            appendLog("SOS / Anti-Theft alert #$alertCount logged (safe local trigger).")
        }

        findViewById<Button>(R.id.btnSaveSecLog).setOnClickListener {
            val note = etNote.text.toString().trim()
            if (note.isEmpty()) {
                appendLog("Enter a security note or rule first.")
                return@setOnClickListener
            }
            etNote.setText("")
            val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val existing = prefs.getString("sec_events", "") ?: ""
            val updated = if (existing.isEmpty()) "• [$stamp] $note" else "$existing\n• [$stamp] $note"
            prefs.edit().putString("sec_events", updated).apply()
            appendLog("Security event saved: $note")
        }

        findViewById<Button>(R.id.btnSecBridgeSync).setOnClickListener {
            val payload = """{"module":"M14","shield_armed":$shieldArmed,"disguise":"$disguiseMode","alerts":$alertCount}"""
            appendLog("Syncing M14 security state to 127.0.0.1:8765...")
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
            "Bridge M14 ACK (HTTP $code): $reply"
        } catch (_: Exception) {
            "Bridge M14 sync failed: start bridge.py on 127.0.0.1:8765."
        }
    }

    private fun refreshStatus() {
        tvStatus.text = "Shield: ${if (shieldArmed) "ARMED" else "STANDBY"} | Camouflage: $disguiseMode | Alerts: $alertCount"
    }

    private fun appendLog(line: String) {
        val prev = tvLog.text.toString()
        tvLog.text = "$prev\n$line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        shieldArmed = prefs.getBoolean("shield_armed", true)
        disguiseMode = prefs.getString("disguise_mode", "NORMAL") ?: "NORMAL"
        alertCount = prefs.getInt("alert_count", 0)
    }

    private fun saveState() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putBoolean("shield_armed", shieldArmed)
            .putString("disguise_mode", disguiseMode)
            .putInt("alert_count", alertCount)
            .apply()
    }
}
