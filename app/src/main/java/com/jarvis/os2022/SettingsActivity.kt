package com.jarvis.os2022

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class SettingsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#05080F"))
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }

        val tvTitle = TextView(this).apply {
            text = "JARVIS 2022 • Security, Theme, 1B & BYO Keys"
            setTextColor(Color.parseColor(OsPrefs.getAccent(this@SettingsActivity)))
            textSize = 16f
            setPadding(0, 0, 0, 12)
        }

        val etPin = EditText(this).apply {
            setText(OsPrefs.getPin(this@SettingsActivity))
            hint = "Set 4-digit PIN (leave blank to disable lock)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        val etAccent = EditText(this).apply {
            setText(OsPrefs.getAccent(this@SettingsActivity))
            hint = "Accent HEX (e.g. #00F0FF, #0A84FF, #10B981)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        val etProvider = EditText(this).apply {
            hint = "BYO Provider (groq / gemini / openrouter / deepseek / nvidia / mistral...)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        val etApiKey = EditText(this).apply {
            hint = "Paste API key (optional — 1B works offline & online without keys)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        val etLocalUrl = EditText(this).apply {
            setText("http://127.0.0.1:11434")
            hint = "Local 1B Endpoint (http://127.0.0.1:11434)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        val etLocalModel = EditText(this).apply {
            setText("llama3.2:1b")
            hint = "Local 1B Model (llama3.2:1b)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }

        val tvStatus = TextView(this).apply {
            val curPin = OsPrefs.getPin(this@SettingsActivity)
            val lockTxt = if (curPin.isEmpty()) "PIN: OFF" else "PIN: ON"
            text = "$lockTxt | Accent: ${OsPrefs.getAccent(this@SettingsActivity)} | Local 1B ready without API keys."
            setTextColor(Color.parseColor("#F8FAFC"))
            setPadding(0, 14, 0, 14)
        }

        fun postJson(path: String, jsonBody: String) {
            tvStatus.text = "Syncing..."
            thread {
                try {
                    val conn = (URL("http://127.0.0.1:8765$path").openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        doOutput = true
                        connectTimeout = 3000
                        readTimeout = 15000
                        setRequestProperty("Content-Type", "application/json")
                    }
                    OutputStreamWriter(conn.outputStream).use {
                        it.write(jsonBody)
                        it.flush()
                    }
                    val raw = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                    val msg = org.json.JSONObject(raw).optString("reply", raw)
                    runOnUiThread { tvStatus.text = msg }
                } catch (e: Exception) {
                    runOnUiThread { tvStatus.text = "Bridge standby: ${e.message}" }
                }
            }
        }

        val btnSaveOs = Button(this).apply {
            text = "Save PIN Lock & Accent Theme"
            setOnClickListener {
                val p = etPin.text.toString().trim()
                val rawHex = etAccent.text.toString().trim().ifEmpty { "#00F0FF" }
                val validHex = if (rawHex.startsWith("#")) rawHex else "#$rawHex"
                try {
                    Color.parseColor(validHex)
                    OsPrefs.setPin(this@SettingsActivity, p)
                    OsPrefs.setAccent(this@SettingsActivity, validHex)
                    tvTitle.setTextColor(Color.parseColor(validHex))
                    tvStatus.text = if (p.isEmpty()) {
                        "Saved. PIN Lock OFF | Accent: $validHex"
                    } else {
                        "Saved. PIN Lock ON | Accent: $validHex"
                    }
                } catch (_: Exception) {
                    tvStatus.text = "Invalid HEX color (use e.g. #00F0FF)."
                }
            }
        }

        val btnClearLog = Button(this).apply {
            text = "Clear Saved Chat History"
            setOnClickListener {
                OsPrefs.clearLog(this@SettingsActivity)
                tvStatus.text = "Chat history cleared."
            }
        }

        val btnAddKey = Button(this).apply {
            text = "Save BYO API Key"
            setOnClickListener {
                val prov = etProvider.text.toString().trim().lowercase()
                val key = etApiKey.text.toString().trim()
                if (prov.isEmpty() || key.isEmpty()) {
                    tvStatus.text = "Enter provider & key."
                    return@setOnClickListener
                }
                etApiKey.setText("")
                postJson(
                    "/save_key",
                    """{"provider":${org.json.JSONObject.quote(prov)},"key":${org.json.JSONObject.quote(key)}}"""
                )
            }
        }

        val btnSaveLocal = Button(this).apply {
            text = "Save Local 1B Config"
            setOnClickListener {
                val u = etLocalUrl.text.toString().trim().ifEmpty { "http://127.0.0.1:11434" }
                val m = etLocalModel.text.toString().trim().ifEmpty { "llama3.2:1b" }
                postJson(
                    "/set_local",
                    """{"local_url":${org.json.JSONObject.quote(u)},"local_1b_model":${org.json.JSONObject.quote(m)}}"""
                )
            }
        }

        val btnTest1B = Button(this).apply {
            text = "Test Local 1B (No API Needed)"
            setOnClickListener {
                postJson("/chat", """{"text":"1b:Reply in 3 words: JARVIS 1B READY"}""")
            }
        }

        val btnClearKeys = Button(this).apply {
            text = "Clear All BYO Keys (Keep 1B)"
            setOnClickListener {
                postJson("/clear_keys", "{}")
            }
        }

        root.addView(tvTitle)
        root.addView(etPin)
        root.addView(etAccent)
        root.addView(btnSaveOs)
        root.addView(btnClearLog)
        root.addView(etProvider)
        root.addView(etApiKey)
        root.addView(btnAddKey)
        root.addView(etLocalUrl)
        root.addView(etLocalModel)
        root.addView(btnSaveLocal)
        root.addView(btnTest1B)
        root.addView(btnClearKeys)
        root.addView(tvStatus)

        scroll.addView(root)
        setContentView(scroll)
    }
}
