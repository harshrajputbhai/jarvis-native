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

class StudySuiteActivity : AppCompatActivity() {

    private val prefsName = "jarvis_study_m05_prefs"
    private val cmdUrl = "http://127.0.0.1:8765/command"

    private var focusCount = 0
    private var prepCount = 0
    private var cardCount = 0

    private lateinit var tvStats: TextView
    private lateinit var etCard: EditText
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_study_suite)

        tvStats = findViewById(R.id.tvStudyStats)
        etCard = findViewById(R.id.etFlashcardInput)
        tvLog = findViewById(R.id.tvStudyLog)

        loadState()
        refreshStats()

        findViewById<Button>(R.id.btnFocusBlock).setOnClickListener {
            focusCount += 1
            saveState()
            refreshStats()
            appendLog("Logged 25-min Deep Focus block #$focusCount")
        }

        findViewById<Button>(R.id.btnInterviewDrill).setOnClickListener {
            prepCount += 1
            saveState()
            refreshStats()
            appendLog("Logged 10-min Interview / Speaking drill #$prepCount")
        }

        findViewById<Button>(R.id.btnAddFlashcard).setOnClickListener {
            val text = etCard.text.toString().trim()
            if (text.isEmpty()) {
                appendLog("Enter a flashcard, note, or interview question first.")
                return@setOnClickListener
            }
            etCard.setText("")
            cardCount += 1
            val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val existing = prefs.getString("study_cards", "") ?: ""
            val updated = if (existing.isEmpty()) "• [$stamp] $text" else "$existing\n• [$stamp] $text"
            prefs.edit().putString("study_cards", updated).apply()
            saveState()
            refreshStats()
            appendLog("Card #$cardCount saved: $text")
        }

        findViewById<Button>(R.id.btnStudyBridgeSend).setOnClickListener {
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val cards = prefs.getString("study_cards", "None") ?: "None"
            val payload = """{"module":"M05","focus_blocks":$focusCount,"prep_drills":$prepCount,"cards_count":$cardCount}"""
            appendLog("Syncing M05 study state to 127.0.0.1:8765...\n$cards")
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
            "Bridge M05 ACK (HTTP $code): $reply"
        } catch (_: Exception) {
            "Bridge M05 sync failed: ensure bridge.py is running on 127.0.0.1:8765."
        }
    }

    private fun refreshStats() {
        tvStats.text = "Focus Sessions: $focusCount | Flashcards: $cardCount | Prep Logs: $prepCount"
    }

    private fun appendLog(line: String) {
        val prev = tvLog.text.toString()
        tvLog.text = "$prev\n$line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        focusCount = prefs.getInt("focus_count", 0)
        prepCount = prefs.getInt("prep_count", 0)
        cardCount = prefs.getInt("card_count", 0)
    }

    private fun saveState() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putInt("focus_count", focusCount)
            .putInt("prep_count", prepCount)
            .putInt("card_count", cardCount)
            .apply()
    }
}
