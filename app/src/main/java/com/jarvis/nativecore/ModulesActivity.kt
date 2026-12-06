package com.jarvis.nativecore

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class ModulesActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("jarvis_modules_state", Context.MODE_PRIVATE)
        val moduleList = listOf(
            Triple("M01", "Kernel", "KernelM01Activity"),
            Triple("M02", "Orchestrator", "OrchestratorM02Activity"),
            Triple("M03", "Hardware", "HardwareM03Activity"),
            Triple("M04", "UI Shell", "UIShellM04Activity"),
            Triple("M05", "Vault", "VaultM05Activity"),
            Triple("M06", "Factory", "FactoryM06Activity"),
            Triple("M07", "Daily Hub", "DailyHubM07Activity"),
            Triple("M08", "Creator", "CreatorM08Activity"),
            Triple("M09", "Radar", "RadarM09Activity"),
            Triple("M10", "Spatial", "SpatialM10Activity"),
            Triple("M11", "Lab", "LabM11Activity"),
            Triple("M12", "Security", "SecurityM12Activity"),
            Triple("M13", "Gaming", "GamingM13Activity"),
            Triple("M14", "Autopilot", "AutopilotM14Activity"),
            Triple("M15", "Health", "HealthM15Activity"),
            Triple("M16", "Finance", "FinanceM16Activity"),
            Triple("M17", "Memory", "MemoryM17Activity"),
            Triple("M18", "Bridge Sync", "BridgeSyncM18Activity")
        )

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#080B12"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 44, 32, 64)
        }

        val title = TextView(this).apply {
            text = "18 MEGA-MODULES • NATIVE MATRIX"
            setTextColor(Color.parseColor("#E6EEFF"))
            textSize = 20f
            setPadding(0, 0, 0, 8)
        }

        val subtitle = TextView(this).apply {
            text = "Toggle ON/OFF or Open module • Ollama & Wikipedia OFF"
            setTextColor(Color.parseColor("#7AA2F7"))
            textSize = 13f
            setPadding(0, 0, 0, 24)
        }

        container.addView(title)
        container.addView(subtitle)

        for ((codeId, name, actClass) in moduleList) {
            val isOn = prefs.getBoolean(codeId, false)

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 0, 0, 16)
                }
                layoutParams = lp
            }

            val toggleBtn = Button(this).apply {
                text = "$codeId • $name [" + (if (isOn) "ON" else "OFF") + "]"
                setTextColor(Color.WHITE)
                textSize = 13f
                setBackgroundColor(Color.parseColor(if (isOn) "#1E40AF" else "#161B26"))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    setMargins(0, 0, 12, 0)
                }
                setOnClickListener {
                    val nextState = !prefs.getBoolean(codeId, false)
                    prefs.edit().putBoolean(codeId, nextState).apply()
                    text = "$codeId • $name [" + (if (nextState) "ON" else "OFF") + "]"
                    setBackgroundColor(Color.parseColor(if (nextState) "#1E40AF" else "#161B26"))
                }
            }

            val openBtn = Button(this).apply {
                text = "Open"
                setTextColor(Color.WHITE)
                textSize = 13f
                setBackgroundColor(Color.parseColor("#2563EB"))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setOnClickListener {
                    val cls = Class.forName("com.jarvis.nativecore.$actClass")
                    startActivity(Intent(this@ModulesActivity, cls))
                }
            }

            row.addView(toggleBtn)
            row.addView(openBtn)
            container.addView(row)
        }

        scroll.addView(container)
        setContentView(scroll)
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
