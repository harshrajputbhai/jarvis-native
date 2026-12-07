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
            text = "JARVIS 2022 • Keys & Local 1B Hub"
            setTextColor(Color.parseColor("#00F0FF"))
            textSize = 16f
            setPadding(0, 0, 0, 12)
        }

        val etProvider = EditText(this).apply {
            hint = "Provider (groq / gemini / openrouter / deepseek / nvidia / mistral...)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        val etApiKey = EditText(this).apply {
            hint = "Paste API key here (optional — 1B works without any key)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        val etLocalUrl = EditText(this).apply {
            setText("http://127.0.0.1:11434")
            hint = "Local Ollama URL (default http://127.0.0.1:11434)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        val etLocalModel = EditText(this).apply {
            setText("llama3.2:1b")
            hint = "Local 1B Model (e.g. llama3.2:1b)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }

        val tvStatus = TextView(this).apply {
            text = "Zero keys preloaded. Local 1B works offline & online without API keys."
            setTextColor(Color.parseColor("#F8FAFC"))
            setPadding(0, 14, 0, 14)
        }

        fun postJson(path: String, jsonBody: String) {
            tvStatus.text = "Updating..."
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
                    runOnUiThread { tvStatus.text = "Bridge offline: ${e.message}" }
                }
            }
        }

        val btnAddKey = Button(this).apply {
            text = "Save API Key to Local Vault"
            setOnClickListener {
                val p = etProvider.text.toString().trim().lowercase()
                val k = etApiKey.text.toString().trim()
                if (p.isEmpty() || k.isEmpty()) {
                    tvStatus.text = "Enter both provider name and key."
                    return@setOnClickListener
                }
                etApiKey.setText("")
                postJson(
                    "/save_key",
                    """{"provider":${org.json.JSONObject.quote(p)},"key":${org.json.JSONObject.quote(k)}}"""
                )
            }
        }

        val btnSaveLocal = Button(this).apply {
            text = "Save Local 1B Config (No-API Mode)"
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
            text = "Test Local 1B Now (Offline/Online)"
            setOnClickListener {
                postJson("/chat", """{"text":"1b:Reply in 3 words: JARVIS 1B READY"}""")
            }
        }

        val btnClearKeys = Button(this).apply {
            text = "Reset All Saved API Keys (Keep 1B)"
            setOnClickListener {
                postJson("/clear_keys", "{}")
            }
        }

        root.addView(tvTitle)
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
