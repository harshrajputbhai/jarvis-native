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

class AutopilotM16Activity : AppCompatActivity() {

    private val prefsName = "jarvis_auto_m16_prefs"
    private val cmdUrl = "http://127.0.0.1:8765/command"

    private var xpPoints = 0
    private var questCount = 0

    private lateinit var tvStats: TextView
    private lateinit var etGoal: EditText
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_autopilot_m16)

        tvStats = findViewById(R.id.tvAutoStats)
        etGoal = findViewById(R.id.etCareerGoal)
        tvLog = findViewById(R.id.tvAutoLog)

        loadState()
        refreshStats()

        findViewById<Button>(R.id.btnGainXp).setOnClickListener {
            xpPoints += 100
            saveState()
            refreshStats()
            appendLog("+100 XP gained -> Total XP: $xpPoints")
        }

        findViewById<Button>(R.id.btnCompleteQuest).setOnClickListener {
            questCount += 1
            xpPoints += 50
            saveState()
            refreshStats()
            appendLog("Quest #$questCount completed (+50 XP)")
        }

        findViewById<Button>(R.id.btnSaveCareerEntry).setOnClickListener {
            val goal = etGoal.text.toString().trim()
            if (goal.isEmpty()) {
                appendLog("Enter a career goal, habit, or routine note first.")
                return@setOnClickListener
            }
            etGoal.setText("")
            val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val existing = prefs.getString("career_log", "") ?: ""
            val updated = if (existing.isEmpty()) "• [$stamp] $goal" else "$existing\n• [$stamp] $goal"
            prefs.edit().putString("career_log", updated).apply()
            appendLog("Saved M16 entry: $goal")
        }

        findViewById<Button>(R.id.btnAutoBridgeSync).setOnClickListener {
            val level = (xpPoints / 250) + 1
            val payload = """{"module":"M16","level":$level,"xp":$xpPoints,"quests":$questCount}"""
            appendLog("Syncing M16 state to 127.0.0.1:8765...")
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
            "Bridge M16 ACK (HTTP $code): $reply"
        } catch (_: Exception) {
            "Bridge M16 sync failed: start bridge.py on 127.0.0.1:8765."
        }
    }

    private fun refreshStats() {
        val level = (xpPoints / 250) + 1
        tvStats.text = "Level: $level | XP: $xpPoints | Autopilot Quests: $questCount"
    }

    private fun appendLog(line: String) {
        val prev = tvLog.text.toString()
        tvLog.text = "$prev\n$line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        xpPoints = prefs.getInt("xp_points", 0)
        questCount = prefs.getInt("quest_count", 0)
    }

    private fun saveState() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putInt("xp_points", xpPoints)
            .putInt("quest_count", questCount)
            .apply()
    }
}
