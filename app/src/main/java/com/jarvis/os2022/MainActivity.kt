package com.jarvis.os2022

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {
    private lateinit var feedView: TextView
    private lateinit var feedScroll: ScrollView
    private lateinit var cmdInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Thread.setDefaultUncaughtExceptionHandler { _, e ->
            runOnUiThread {
                if (::feedView.isInitialized) {
                    feedView.append("\n[CAUGHT ERROR] ${e.javaClass.simpleName}: ${e.message}")
                }
            }
        }

        val pad = (12 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#05080F"))
            setPadding(pad, pad, pad, pad)
        }

        val header = TextView(this).apply {
            text = "JARVIS 2022 • LIVE CONSOLE"
            setTextColor(Color.parseColor("#00F0FF"))
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(8, 8, 8, 12)
        }
        root.addView(header)

        feedView = TextView(this).apply {
            text = "JARVIS 2022 Booted Cleanly."
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 13f
            setPadding(8, 8, 8, 8)
        }
        feedScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
            addView(feedView)
        }
        root.addView(feedScroll)

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        cmdInput = EditText(this).apply {
            hint = "Enter command (e.g. help, bridge ping)..."
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val btn = Button(this).apply {
            text = "Send"
            setOnClickListener {
                val q = cmdInput.text.toString().trim()
                if (q.isEmpty()) return@setOnClickListener
                cmdInput.setText("")
                logLine("\n> $q")
                runCmd(q)
            }
        }
        row.addView(cmdInput)
        row.addView(btn)
        root.addView(row)

        setContentView(root)

        thread {
            val msg = pingBridge()
            runOnUiThread { logLine("\n$msg") }
        }
    }

    private fun logLine(s: String) {
        feedView.append("\n$s")
        feedScroll.post { feedScroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    private fun pingBridge(): String {
        return try {
            val conn = (URL("http://127.0.0.1:8765/ping").openConnection() as HttpURLConnection).apply {
                connectTimeout = 2000
                readTimeout = 2500
            }
            val raw = BufferedReader(InputStreamReader(conn.inputStream)).readText()
            conn.disconnect()
            JSONObject(raw).optString("reply", raw)
        } catch (e: Exception) {
            "Bridge standby (127.0.0.1:8765 offline): ${e.message ?: "start bridge.py in Termux"}"
        }
    }

    private fun runCmd(q: String) {
        val low = q.lowercase()
        if (low == "bridge ping") {
            thread {
                val r = pingBridge()
                runOnUiThread { logLine(r) }
            }
            return
        }
        if (low == "help" || low == "?") {
            try {
                logLine(FullOsKernelExt.fullCommandHelp())
            } catch (e: Throwable) {
                logLine("Help error: ${e.message}")
            }
            return
        }
        thread {
            val reply = try {
                val conn = (URL("http://127.0.0.1:8765/chat").openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 2500
                    readTimeout = 20000
                    setRequestProperty("Content-Type", "application/json")
                }
                val body = "{\"text\":" + JSONObject.quote(q) + "}"
                OutputStreamWriter(conn.outputStream).use { it.write(body); it.flush() }
                val raw = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                conn.disconnect()
                JSONObject(raw).optString("reply", raw)
            } catch (e: Exception) {
                "Local fallback: ${e.message ?: "bridge unreachable"}"
            }
            runOnUiThread { logLine(reply) }
        }
    }
}

