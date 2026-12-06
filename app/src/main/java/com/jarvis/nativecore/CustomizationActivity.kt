package com.jarvis.nativecore

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class CustomizationActivity : AppCompatActivity() {

    private val prefsName = "jarvis_custom_prefs"

    private var preset = "STARK"
    private var accent = "Cyan"
    private var textSp = 15
    private var blurPercent = 0

    private val blurSteps = listOf(0, 25, 50)
    private var blurIdx = 0

    private lateinit var tvSummary: TextView
    private lateinit var tvDump: TextView
    private lateinit var etCustomRule: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_customization)

        tvSummary = findViewById(R.id.tvCustActiveSummary)
        tvDump = findViewById(R.id.tvCustDump)
        etCustomRule = findViewById(R.id.etCustomRule)

        loadState()
        refreshUI()

        findViewById<Button>(R.id.btnPresetStark).setOnClickListener {
            preset = "STARK"; accent = "Cyan"; textSp = 15; blurIdx = 0; blurPercent = 0
            saveAndRefresh("Applied STARK preset")
        }
        findViewById<Button>(R.id.btnPresetStudy).setOnClickListener {
            preset = "STUDY"; accent = "Emerald"; textSp = 16; blurIdx = 0; blurPercent = 0
            saveAndRefresh("Applied STUDY preset")
        }
        findViewById<Button>(R.id.btnPresetStealth).setOnClickListener {
            preset = "STEALTH"; accent = "Amber"; textSp = 14; blurIdx = 0; blurPercent = 0
            saveAndRefresh("Applied STEALTH preset")
        }
        findViewById<Button>(R.id.btnPresetCustom).setOnClickListener {
            preset = "CUSTOM"
            saveAndRefresh("Switched to CUSTOM preset")
        }

        findViewById<Button>(R.id.btnAccentCyan).setOnClickListener {
            accent = "Cyan"; preset = "CUSTOM"; saveAndRefresh("Accent -> Cyan")
        }
        findViewById<Button>(R.id.btnAccentIndigo).setOnClickListener {
            accent = "Indigo"; preset = "CUSTOM"; saveAndRefresh("Accent -> Indigo")
        }
        findViewById<Button>(R.id.btnAccentEmerald).setOnClickListener {
            accent = "Emerald"; preset = "CUSTOM"; saveAndRefresh("Accent -> Emerald")
        }
        findViewById<Button>(R.id.btnAccentAmber).setOnClickListener {
            accent = "Amber"; preset = "CUSTOM"; saveAndRefresh("Accent -> Amber")
        }

        findViewById<Button>(R.id.btnTextSmaller).setOnClickListener {
            textSp = (textSp - 1).coerceIn(12, 22)
            preset = "CUSTOM"
            saveAndRefresh("Text scale -> ${textSp}sp")
        }
        findViewById<Button>(R.id.btnTextLarger).setOnClickListener {
            textSp = (textSp + 1).coerceIn(12, 22)
            preset = "CUSTOM"
            saveAndRefresh("Text scale -> ${textSp}sp")
        }
        findViewById<Button>(R.id.btnBlurCycle).setOnClickListener {
            blurIdx = (blurIdx + 1) % blurSteps.size
            blurPercent = blurSteps[blurIdx]
            preset = "CUSTOM"
            saveAndRefresh("Blur -> $blurPercent% (low-lag capped)")
        }

        findViewById<Button>(R.id.btnSaveRule).setOnClickListener {
            val rule = etCustomRule.text.toString().trim()
            if (rule.isEmpty()) {
                appendDump("Enter a custom rule first (e.g. m05.pomodoro=25).")
                return@setOnClickListener
            }
            etCustomRule.setText("")
            preset = "CUSTOM"
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val existing = prefs.getString("custom_rules", "") ?: ""
            val updated = if (existing.isEmpty()) "• $rule" else "$existing\n• $rule"
            prefs.edit().putString("custom_rules", updated).apply()
            saveAndRefresh("Saved rule: $rule")
        }

        findViewById<Button>(R.id.btnResetCustom).setOnClickListener {
            preset = "STARK"; accent = "Cyan"; textSp = 15; blurIdx = 0; blurPercent = 0
            getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit().clear().apply()
            saveAndRefresh("All customizations reset to default STARK")
        }
    }

    private fun saveAndRefresh(msg: String) {
        saveState()
        refreshUI()
        appendDump(msg)
    }

    private fun refreshUI() {
        tvSummary.text = "Preset: $preset | Accent: $accent | Scale: ${textSp}sp | Blur: $blurPercent%"
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val rules = prefs.getString("custom_rules", "No custom rules added yet.") ?: "None"
        tvDump.text = "Active State -> Preset=$preset, Accent=$accent, Text=${textSp}sp, Blur=$blurPercent%\n\n--- CUSTOM RULES ---\n$rules"
    }

    private fun appendDump(line: String) {
        val current = tvDump.text.toString()
        tvDump.text = "$current\n[LOG] $line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        preset = prefs.getString("preset", "STARK") ?: "STARK"
        accent = prefs.getString("accent", "Cyan") ?: "Cyan"
        textSp = prefs.getInt("text_sp", 15).coerceIn(12, 22)
        blurPercent = prefs.getInt("blur_percent", 0)
        blurIdx = blurSteps.indexOf(blurPercent).takeIf { it >= 0 } ?: 0
    }

    private fun saveState() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putString("preset", preset)
            .putString("accent", accent)
            .putInt("text_sp", textSp)
            .putInt("blur_percent", blurPercent)
            .apply()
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
