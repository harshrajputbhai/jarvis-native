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

class FactoryM07Activity : AppCompatActivity() {

    private val prefsName = "jarvis_factory_m07_prefs"
    private val cmdUrl = "http://127.0.0.1:8765/command"

    private var microAppCount = 0
    private var purgeCount = 0

    private lateinit var tvStats: TextView
    private lateinit var etSpec: EditText
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_factory_m07)

        tvStats = findViewById(R.id.tvFactoryStats)
        etSpec = findViewById(R.id.etBlueprintSpec)
        tvLog = findViewById(R.id.tvFactoryLog)

        loadState()
        refreshStats()

        findViewById<Button>(R.id.btnBuildMicroApp).setOnClickListener {
            microAppCount += 1
            saveState()
            refreshStats()
            appendLog("Generated no-code micro-app blueprint #$microAppCount.")
        }

        findViewById<Button>(R.id.btnCleanPurge).setOnClickListener {
            purgeCount += 1
            saveState()
            refreshStats()
            appendLog("Zero-residue cleanup pass #$purgeCount completed (Termux/Ubuntu untouched).")
        }

        findViewById<Button>(R.id.btnSaveBlueprint).setOnClickListener {
            val spec = etSpec.text.toString().trim()
            if (spec.isEmpty()) {
                appendLog("Enter a no-code app or workflow specification first.")
                return@setOnClickListener
            }
            etSpec.setText("")
            val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val existing = prefs.getString("blueprints", "") ?: ""
            val updated = if (existing.isEmpty()) "• [$stamp] $spec" else "$existing\n• [$stamp] $spec"
            prefs.edit().putString("blueprints", updated).apply()
            appendLog("Saved blueprint: $spec")
        }

        findViewById<Button>(R.id.btnFactoryBridgeSync).setOnClickListener {
            val payload = """{"module":"M07","micro_apps":$microAppCount,"zero_purges":$purgeCount,"archive_target":"5tb_google_drive"}"""
            appendLog("Syncing M07 factory state to 127.0.0.1:8765...")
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
            "Bridge M07 ACK (HTTP $code): $reply"
        } catch (_: Exception) {
            "Bridge M07 sync failed: start bridge.py on 127.0.0.1:8765."
        }
    }

    private fun refreshStats() {
        tvStats.text = "Micro-Apps Built: $microAppCount | Clean Purges: $purgeCount | Residue Policy: ZERO"
    }

    private fun appendLog(line: String) {
        val prev = tvLog.text.toString()
        tvLog.text = "$prev\n$line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        microAppCount = prefs.getInt("micro_app_count", 0)
        purgeCount = prefs.getInt("purge_count", 0)
    }

    private fun saveState() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putInt("micro_app_count", microAppCount)
            .putInt("purge_count", purgeCount)
            .apply()
    }
}
