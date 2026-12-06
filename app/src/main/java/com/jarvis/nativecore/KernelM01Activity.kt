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

class KernelM01Activity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("jarvis_modules_state", Context.MODE_PRIVATE)
        var isOn = prefs.getBoolean("M01", false)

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
            text = "M01 • KERNEL"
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
            text = "Core runtime heartbeat, process guard & native OS hooks"
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 15f
            setPadding(0, 0, 0, 28)
        }

        val toggleBtn = Button(this).apply {
            text = if (isOn) "Turn OFF M01" else "Turn ON M01"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor(if (isOn) "#B91C1C" else "#2563EB"))
            setOnClickListener {
                isOn = !isOn
                prefs.edit().putBoolean("M01", isOn).apply()
                statusView.text = "Status: " + (if (isOn) "ACTIVE (ON)" else "STANDBY (OFF)") + "\nOllama: DISABLED | Wikipedia: DISABLED"
                statusView.setTextColor(Color.parseColor(if (isOn) "#4ADE80" else "#94A3B8"))
                text = if (isOn) "Turn OFF M01" else "Turn ON M01"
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
