package com.jarvis.nativecore

import android.content.Context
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
            "M01 • Kernel",
            "M02 • Orchestrator",
            "M03 • Hardware",
            "M04 • UI Shell",
            "M05 • Vault",
            "M06 • Factory",
            "M07 • Daily Hub",
            "M08 • Creator",
            "M09 • Radar",
            "M10 • Spatial",
            "M11 • Lab",
            "M12 • Security",
            "M13 • Gaming",
            "M14 • Autopilot",
            "M15 • Health",
            "M16 • Finance",
            "M17 • Memory",
            "M18 • Bridge Sync"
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
            setPadding(36, 48, 36, 64)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val title = TextView(this).apply {
            text = "18 MEGA-MODULES • NATIVE ON/OFF MATRIX"
            setTextColor(Color.parseColor("#E6EEFF"))
            textSize = 20f
            setPadding(0, 0, 0, 12)
        }

        val subtitle = TextView(this).apply {
            text = "Tap any module to toggle ON/OFF (Saved locally)"
            setTextColor(Color.parseColor("#7AA2F7"))
            textSize = 14f
            setPadding(0, 0, 0, 28)
        }

        container.addView(title)
        container.addView(subtitle)

        for (item in moduleList) {
            val codeName = item.substringBefore(" • ")
            val isOn = prefs.getBoolean(codeName, false)

            val btn = Button(this).apply {
                text = "$item  [" + (if (isOn) "ON" else "OFF") + "]"
                setTextColor(Color.WHITE)
                textSize = 15f
                setBackgroundColor(
                    Color.parseColor(if (isOn) "#1E40AF" else "#161B26")
                )
                val lp = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 0, 0, 18)
                }
                layoutParams = lp
                setOnClickListener {
                    val nextState = !prefs.getBoolean(codeName, false)
                    prefs.edit().putBoolean(codeName, nextState).apply()
                    text = "$item  [" + (if (nextState) "ON" else "OFF") + "]"
                    setBackgroundColor(
                        Color.parseColor(if (nextState) "#1E40AF" else "#161B26")
                    )
                }
            }
            container.addView(btn)
        }

        scroll.addView(container)
        setContentView(scroll)
    }
}
