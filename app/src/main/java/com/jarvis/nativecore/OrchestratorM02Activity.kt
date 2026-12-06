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

class OrchestratorM02Activity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("jarvis_modules_state", Context.MODE_PRIVATE)
        var isOn = prefs.getBoolean("M02", false)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#080B12"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 52, 36, 64)
        }

        val header = TextView(this).apply {
            text = "M02 • ORCHESTRATOR"
            setTextColor(Color.parseColor("#E6EEFF"))
            textSize = 22f
            setPadding(0, 0, 0, 14)
        }

        val statusView = TextView(this).apply {
            text = "Status: " + (if (isOn) "ACTIVE (ON)" else "STANDBY (OFF)") + "\nOllama: DISABLED | Wikipedia: DISABLED"
            setTextColor(Color.parseColor(if (isOn) "#4ADE80" else "#94A3B8"))
            textSize = 15f
            setPadding(0, 0, 0, 20)
        }

        val infoView = TextView(this).apply {
            text = "Task routing, command queue & module dispatch"
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 15f
            setPadding(0, 0, 0, 28)
        }

        val toggleBtn = Button(this).apply {
            text = if (isOn) "Turn OFF M02" else "Turn ON M02"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor(if (isOn) "#B91C1C" else "#2563EB"))
            setOnClickListener {
                isOn = !isOn
                prefs.edit().putBoolean("M02", isOn).apply()
                statusView.text = "Status: " + (if (isOn) "ACTIVE (ON)" else "STANDBY (OFF)") + "\nOllama: DISABLED | Wikipedia: DISABLED"
                statusView.setTextColor(Color.parseColor(if (isOn) "#4ADE80" else "#94A3B8"))
                text = if (isOn) "Turn OFF M02" else "Turn ON M02"
                setBackgroundColor(Color.parseColor(if (isOn) "#B91C1C" else "#2563EB"))
            }
        }

        box.addView(header)
        box.addView(statusView)
        box.addView(infoView)
        box.addView(toggleBtn)
        scroll.addView(box)
        setContentView(scroll)
    }
}
