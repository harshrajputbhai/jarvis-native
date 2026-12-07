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
            hint = "Action (e.g. briefing, calc, hash, pin, xp, expense)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        val etPay = EditText(this).apply {
            hint = "Payload (e.g. 25*48, jarvis, 150 activity)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        val tvRes = TextView(this).apply {
            text = "Ready to execute $modId on 127.0.0.1:8765"
            setTextColor(Color.parseColor("#F8FAFC"))
            setPadding(0, 16, 0, 16)
        }
        val btnRun = Button(this).apply {
            text = "Run $modId Action"
            setOnClickListener {
                val act = etAct.text.toString().trim().ifEmpty { "status" }
                val pay = etPay.text.toString().trim()
                val body = """{"module":${org.json.JSONObject.quote(modId)},"action":${org.json.JSONObject.quote(act)},"payload":${org.json.JSONObject.quote(pay)}}"""
                tvRes.text = "Running..."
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
        }
        root.addView(hdr); root.addView(etAct); root.addView(etPay); root.addView(btnRun); root.addView(tvRes)
        setContentView(root)
    }
}
