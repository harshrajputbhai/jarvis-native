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

class CreatorM10Activity : AppCompatActivity() {

    private val prefsName = "jarvis_creator_m10_prefs"
    private val cmdUrl = "http://127.0.0.1:8765/command"

    private var mediaJobs = 0
    private var editPasses = 0

    private lateinit var tvStats: TextView
    private lateinit var etTask: EditText
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_creator_m10)

        tvStats = findViewById(R.id.tvCreatorStats)
        etTask = findViewById(R.id.etCreatorTask)
        tvLog = findViewById(R.id.tvCreatorLog)

        loadState()
        refreshStats()

        findViewById<Button>(R.id.btnQueueMediaJob).setOnClickListener {
            mediaJobs += 1
            saveState()
            refreshStats()
            appendLog("Queued media/download job #$mediaJobs -> 5 TB Drive archive ready.")
        }

        findViewById<Button>(R.id.btnCaptionPass).setOnClickListener {
            editPasses += 1
            saveState()
            refreshStats()
            appendLog("Queued caption/ffmpeg conversion pass #$editPasses.")
        }

        findViewById<Button>(R.id.btnSaveCreatorTask).setOnClickListener {
            val raw = etTask.text.toString().trim()
            if (raw.isEmpty()) {
                appendLog("Enter a studio task, prompt, or conversion note first.")
                return@setOnClickListener
            }
            etTask.setText("")
            val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val existing = prefs.getString("studio_tasks", "") ?: ""
            val updated = if (existing.isEmpty()) "• [$stamp] $raw" else "$existing\n• [$stamp] $raw"
            prefs.edit().putString("studio_tasks", updated).apply()
            appendLog("Saved studio task: $raw")
        }

        findViewById<Button>(R.id.btnCreatorBridgeSync).setOnClickListener {
            val payload = """{"module":"M10","media_jobs":$mediaJobs,"edit_passes":$editPasses,"archive_target":"5tb_google_drive"}"""
            appendLog("Syncing M10 studio state to 127.0.0.1:8765...")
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
            "Bridge M10 ACK (HTTP $code): $reply"
        } catch (_: Exception) {
            "Bridge M10 sync failed: start bridge.py on 127.0.0.1:8765."
        }
    }

    private fun refreshStats() {
        tvStats.text = "Media Jobs: $mediaJobs | Captions/Edits: $editPasses | 5TB Archive Target: Ready"
    }

    private fun appendLog(line: String) {
        val prev = tvLog.text.toString()
        tvLog.text = "$prev\n$line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        mediaJobs = prefs.getInt("media_jobs", 0)
        editPasses = prefs.getInt("edit_passes", 0)
    }

    private fun saveState() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putInt("media_jobs", mediaJobs)
            .putInt("edit_passes", editPasses)
            .apply()
    }
}
