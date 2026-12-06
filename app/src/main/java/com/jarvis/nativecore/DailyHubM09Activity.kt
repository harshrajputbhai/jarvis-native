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

class DailyHubM09Activity : AppCompatActivity() {

    private val prefsName = "jarvis_hub_m09_prefs"
    private val cmdUrl = "http://127.0.0.1:8765/command"

    private var blockerEnabled = true
    private var noteCount = 0
    private var voiceReplyCount = 0

    private lateinit var tvStatus: TextView
    private lateinit var etNote: EditText
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_daily_hub_m09)

        tvStatus = findViewById(R.id.tvHubStatus)
        etNote = findViewById(R.id.etQuickHubNote)
        tvLog = findViewById(R.id.tvHubLog)

        loadState()
        refreshStatus()

        findViewById<Button>(R.id.btnBlockerToggle).setOnClickListener {
            blockerEnabled = !blockerEnabled
            saveState()
            refreshStatus()
            appendLog("Reels/Shorts Blocker -> ${if (blockerEnabled) "ON" else "OFF"}")
        }

        findViewById<Button>(R.id.btnVoiceReplyLog).setOnClickListener {
            voiceReplyCount += 1
            saveState()
            refreshStatus()
            appendLog("Voice-reply dispatch #$voiceReplyCount queued in Daily Hub.")
        }

        findViewById<Button>(R.id.btnSaveHubNote).setOnClickListener {
            val raw = etNote.text.toString().trim()
            if (raw.isEmpty()) {
                appendLog("Enter a quick note or prompt first.")
                return@setOnClickListener
            }
            etNote.setText("")
            noteCount += 1
            val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val existing = prefs.getString("hub_notes", "") ?: ""
            val updated = if (existing.isEmpty()) "• [$stamp] $raw" else "$existing\n• [$stamp] $raw"
            prefs.edit().putString("hub_notes", updated).apply()
            saveState()
            refreshStatus()
            appendLog("Saved hub note #$noteCount: $raw")
        }

        findViewById<Button>(R.id.btnHubBridgeSync).setOnClickListener {
            val payload = """{"module":"M09","blocker_on":$blockerEnabled,"notes":$noteCount,"voice_replies":$voiceReplyCount}"""
            appendLog("Syncing M09 Daily Hub state to 127.0.0.1:8765...")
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
            "Bridge M09 ACK (HTTP $code): $reply"
        } catch (_: Exception) {
            "Bridge M09 sync failed: start bridge.py on 127.0.0.1:8765."
        }
    }

    private fun refreshStatus() {
        tvStatus.text = "Reels/Shorts Blocker: ${if (blockerEnabled) "ON" else "OFF"} | Quick Notes: $noteCount | Voice Replies: $voiceReplyCount"
    }

    private fun appendLog(line: String) {
        val prev = tvLog.text.toString()
        tvLog.text = "$prev\n$line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        blockerEnabled = prefs.getBoolean("blocker_enabled", true)
        noteCount = prefs.getInt("note_count", 0)
        voiceReplyCount = prefs.getInt("voice_reply_count", 0)
    }

    private fun saveState() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putBoolean("blocker_enabled", blockerEnabled)
            .putInt("note_count", noteCount)
            .putInt("voice_reply_count", voiceReplyCount)
            .apply()
    }
}
