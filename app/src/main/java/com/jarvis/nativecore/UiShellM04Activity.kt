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

class UiShellM04Activity : AppCompatActivity() {

    private val prefsName = "jarvis_m04_prefs"
    private val cmdUrl = "http://127.0.0.1:8765/command"

    private val shells = listOf("ATOMIC_NATIVE", "IOS_MINI_SHELL", "WIN_TILES_SHELL")
    private var shellIdx = 0
    private var layoutCount = 0
    private var tweakCount = 0

    private lateinit var tvStats: TextView
    private lateinit var etTweak: EditText
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_ui_shell_m04)

        tvStats = findViewById(R.id.tvM04Stats)
        etTweak = findViewById(R.id.etUiTweak)
        tvLog = findViewById(R.id.tvM04Log)

        loadState()
        refreshStats()

        findViewById<Button>(R.id.btnCycleShell).setOnClickListener {
            shellIdx = (shellIdx + 1) % shells.size
            saveState()
            refreshStats()
            appendLog("UI shell -> ${shells[shellIdx]}")
        }

        findViewById<Button>(R.id.btnAtomicLayout).setOnClickListener {
            layoutCount += 1
            saveState()
            refreshStats()
            appendLog("Atomic view block #$layoutCount staged in ${shells[shellIdx]}.")
        }

        findViewById<Button>(R.id.btnSaveUiTweak).setOnClickListener {
            val raw = etTweak.text.toString().trim()
            if (raw.isEmpty()) {
                appendLog("Enter an atomic UI block or shell note first.")
                return@setOnClickListener
            }
            etTweak.setText("")
            tweakCount += 1
            val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val existing = prefs.getString("ui_tweaks", "") ?: ""
            val updated = if (existing.isEmpty()) "• [$stamp] $raw" else "$existing\n• [$stamp] $raw"
            prefs.edit().putString("ui_tweaks", updated).apply()
            saveState()
            refreshStats()
            appendLog("Saved UI tweak #$tweakCount: $raw")
        }

        findViewById<Button>(R.id.btnM04BridgeSync).setOnClickListener {
            val shell = shells[shellIdx]
            val payload = """{"module":"M04","shell":"$shell","layouts":$layoutCount,"tweaks":$tweakCount}"""
            appendLog("Syncing M04 UI shell state to 127.0.0.1:8765...")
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
            "Bridge M04 ACK (HTTP $code): $reply"
        } catch (_: Exception) {
            "Bridge M04 sync failed: start bridge.py on 127.0.0.1:8765."
        }
    }

    private fun refreshStats() {
        tvStats.text = "Shell: ${shells[shellIdx]} | Layouts Built: $layoutCount | Tweaks: $tweakCount"
    }

    private fun appendLog(line: String) {
        val prev = tvLog.text.toString()
        tvLog.text = "$prev\n$line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        shellIdx = prefs.getInt("shell_idx", 0).coerceIn(0, shells.lastIndex)
        layoutCount = prefs.getInt("layout_count", 0)
        tweakCount = prefs.getInt("tweak_count", 0)
    }

    private fun saveState() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putInt("shell_idx", shellIdx)
            .putInt("layout_count", layoutCount)
            .putInt("tweak_count", tweakCount)
            .apply()
    }
}
