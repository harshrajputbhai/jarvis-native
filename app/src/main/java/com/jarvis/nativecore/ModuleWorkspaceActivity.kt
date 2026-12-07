package com.jarvis.mini

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class ModuleWorkspaceActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val modId = intent.getStringExtra("MOD_ID") ?: "M01"
        val modTitle = intent.getStringExtra("MOD_TITLE") ?: "Module"

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#080B12"))
            setPadding(24, 24, 24, 24)
        }
        val hdr = TextView(this).apply {
            text = "$modId • $modTitle"
            setTextColor(Color.parseColor("#00F0FF"))
            textSize = 16f
        }
        val etAct = EditText(this).apply {
            hint = "Action (briefing, calc, hash, pin, xp, expense, snapshot)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        val etPay = EditText(this).apply {
            hint = "Payload (e.g. 25*48, jarvis, 50 xp, 100 food)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        val tvRes = TextView(this).apply {
            text = "Ready to execute $modId on 127.0.0.1:8765"
            setTextColor(Color.parseColor("#F8FAFC"))
            setPadding(0, 14, 0, 14)
        }

        fun sendAction(act: String, pay: String) {
            val body = """{"module":${org.json.JSONObject.quote(modId)},"action":${org.json.JSONObject.quote(act)},"payload":${org.json.JSONObject.quote(pay)}}"""
            tvRes.text = "Running $modId:$act..."
            thread {
                try {
                    val conn = (URL("http://127.0.0.1:8765/module_action").openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        doOutput = true
                        connectTimeout = 3000
                        readTimeout = 20000
                        setRequestProperty("Content-Type", "application/json")
                    }
                    OutputStreamWriter(conn.outputStream).use { it.write(body); it.flush() }
                    val raw = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                    val ans = org.json.JSONObject(raw).optString("reply", raw)
                    runOnUiThread { tvRes.text = ans }
                } catch (e: Exception) {
                    runOnUiThread { tvRes.text = "Error: ${e.message}" }
                }
            }
        }

        val btnRun = Button(this).apply {
            text = "Run Custom Action"
            setOnClickListener {
                sendAction(etAct.text.toString().trim().ifEmpty { "status" }, etPay.text.toString().trim())
            }
        }
        val btnQuick = Button(this).apply {
            text = "Quick Default Action"
            setOnClickListener {
                val (a, p) = when (modId) {
                    "M01" -> "briefing" to ""
                    "M02" -> "pin" to "Mini-OS active note"
                    "M03" -> "battery" to ""
                    "M04" -> "set" to "StarkHUD 90"
                    "M05" -> "flashcard" to "Kernel | Core execution engine"
                    "M06" -> "snapshot" to ""
                    "M09" -> "calc" to "64*16"
                    "M13" -> "hash" to "jarvis-mini-os"
                    "M14" -> "store" to "Safe vault note"
                    "M16" -> "xp" to "50"
                    "M18" -> "expense" to "120 workspace"
                    else -> "status" to "quick"
                }
                sendAction(a, p)
            }
        }

        root.addView(hdr); root.addView(etAct); root.addView(etPay); root.addView(btnRun); root.addView(btnQuick); root.addView(tvRes)
        setContentView(root)
    }
}
