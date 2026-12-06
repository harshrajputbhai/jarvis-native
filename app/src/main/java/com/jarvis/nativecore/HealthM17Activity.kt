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

class HealthM17Activity : AppCompatActivity() {

    private val prefsName = "jarvis_health_m17_prefs"
    private val cmdUrl = "http://127.0.0.1:8765/command"

    private var waterGlasses = 0
    private var workoutCount = 0
    private val stressLevels = listOf("LOW", "MODERATE", "ELEVATED")
    private var stressIdx = 0

    private lateinit var tvStats: TextView
    private lateinit var etNote: EditText
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_health_m17)

        tvStats = findViewById(R.id.tvHealthStats)
        etNote = findViewById(R.id.etHealthNote)
        tvLog = findViewById(R.id.tvHealthLog)

        loadState()
        refreshStats()

        findViewById<Button>(R.id.btnAddWater).setOnClickListener {
            waterGlasses += 1
            saveState()
            refreshStats()
            appendLog("Hydration +1 glass -> Total today: $waterGlasses")
        }

        findViewById<Button>(R.id.btnLogWorkout).setOnClickListener {
            workoutCount += 1
            stressIdx = (stressIdx + 1) % stressLevels.size
            saveState()
            refreshStats()
            appendLog("Workout #$workoutCount logged -> Stress state: ${stressLevels[stressIdx]}")
        }

        findViewById<Button>(R.id.btnSaveHealthLog).setOnClickListener {
            val raw = etNote.text.toString().trim()
            if (raw.isEmpty()) {
                appendLog("Enter a sleep, energy, or health note first.")
                return@setOnClickListener
            }
            etNote.setText("")
            val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val existing = prefs.getString("health_entries", "") ?: ""
            val updated = if (existing.isEmpty()) "• [$stamp] $raw" else "$existing\n• [$stamp] $raw"
            prefs.edit().putString("health_entries", updated).apply()
            appendLog("Saved M17 health entry: $raw")
        }

        findViewById<Button>(R.id.btnHealthBridgeSync).setOnClickListener {
            val stress = stressLevels[stressIdx]
            val payload = """{"module":"M17","water_glasses":$waterGlasses,"workouts":$workoutCount,"stress":"$stress"}"""
            appendLog("Syncing M17 bio-health state to 127.0.0.1:8765...")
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
            "Bridge M17 ACK (HTTP $code): $reply"
        } catch (_: Exception) {
            "Bridge M17 sync failed: start bridge.py on 127.0.0.1:8765."
        }
    }

    private fun refreshStats() {
        tvStats.text = "Hydration Glasses: $waterGlasses | Workouts: $workoutCount | Stress: ${stressLevels[stressIdx]}"
    }

    private fun appendLog(line: String) {
        val prev = tvLog.text.toString()
        tvLog.text = "$prev\n$line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        waterGlasses = prefs.getInt("water_glasses", 0)
        workoutCount = prefs.getInt("workout_count", 0)
        stressIdx = prefs.getInt("stress_idx", 0).coerceIn(0, stressLevels.lastIndex)
    }

    private fun saveState() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putInt("water_glasses", waterGlasses)
            .putInt("workout_count", workoutCount)
            .putInt("stress_idx", stressIdx)
            .apply()
    }
}
