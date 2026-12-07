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

class ModuleWorkspaceActivity : Activity() {
    private val modules = listOf(
        "M01" to "Kernel, Voice & Living Brain",
        "M02" to "Multi-Model Hub & BYO Pool",
        "M03" to "Hardware L1/L2/L3 & Ghost",
        "M04" to "Pure iOS Mini-OS & HUD",
        "M05" to "Deep Study & Interview Suite",
        "M06" to "Vault & Snapshot (Wiki Later)",
        "M07" to "App Store & No-Code Factory",
        "M08" to "Multi-Device Swarm & GPU",
        "M09" to "Daily Hub & Social Dock",
        "M10" to "Creator & Media Studio",
        "M11" to "Web Swarm & 24/7 Radar",
        "M12" to "3D Spatial OS & Sensors",
        "M13" to "Hacking, Linux & Crypto Lab",
        "M14" to "Security, Vault & Anti-Theft",
        "M15" to "Game Turbo & PC Stream",
        "M16" to "RPG XP/Level & Career OS",
        "M17" to "Bio-Health & Fitness OS",
        "M18" to "Expense & Paper-Trading"
    )

    private var selectedMod = "M01"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#05080F"))
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }

        val tvHeader = TextView(this).apply {
            text = "JARVIS 2022 • Selected: M01"
            setTextColor(Color.parseColor("#00F0FF"))
            textSize = 16f
            setPadding(0, 0, 0, 12)
        }

        val etAction = EditText(this).apply {
            hint = "Custom action (e.g. briefing, calc, hash, xp, expense, set)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        val etPayload = EditText(this).apply {
            hint = "Custom payload (limitless text / numbers / command)"
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }
        val tvResult = TextView(this).apply {
            text = "Choose any M01..M18 module below and run."
            setTextColor(Color.parseColor("#F8FAFC"))
            setPadding(0, 14, 0, 14)
        }

        fun runModule(modId: String, act: String, pay: String) {
            selectedMod = modId
            tvHeader.text = "JARVIS 2022 • Selected: $modId"
            tvResult.text = "Executing $modId:$act..."
            val body = """{"module":${org.json.JSONObject.quote(modId)},"action":${org.json.JSONObject.quote(act)},"payload":${org.json.JSONObject.quote(pay)}}"""
            thread {
                try {
                    val conn = (URL("http://127.0.0.1:8765/module_action").openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        doOutput = true
                        connectTimeout = 3000
                        readTimeout = 20000
                        setRequestProperty("Content-Type", "application/json")
                    }
                    OutputStreamWriter(conn.outputStream).use {
                        it.write(body)
                        it.flush()
                    }
                    val raw = BufferedReader(InputStreamReader(conn.inputStream)).readText()
                    val ans = org.json.JSONObject(raw).optString("reply", raw)
                    runOnUiThread { tvResult.text = ans }
                } catch (e: Exception) {
                    runOnUiThread { tvResult.text = "Notice: ${e.message}" }
                }
            }
        }

        val btnCustom = Button(this).apply {
            text = "Run Custom Action on Selected Module"
            setOnClickListener {
                runModule(
                    selectedMod,
                    etAction.text.toString().trim().ifEmpty { "status" },
                    etPayload.text.toString().trim()
                )
            }
        }

        val btnPreset = Button(this).apply {
            text = "Run Quick Preset for Selected Module"
            setOnClickListener {
                val (a, p) = when (selectedMod) {
                    "M01" -> "briefing" to ""
                    "M02" -> "pin" to "JARVIS 2022 BYO hub active"
                    "M03" -> "battery" to ""
                    "M04" -> "set" to "StarkHUD 100"
                    "M05" -> "flashcard" to "Database Kernel | Storage & execution engine"
                    "M06" -> "snapshot" to ""
                    "M09" -> "calc" to "128*64"
                    "M13" -> "hash" to "jarvis-2022-limitless"
                    "M14" -> "store" to "Limitless vault entry"
                    "M16" -> "xp" to "100"
                    "M18" -> "expense" to "200 jarvis-2022"
                    else -> "status" to "limitless"
                }
                runModule(selectedMod, a, p)
            }
        }

        root.addView(tvHeader)
        root.addView(etAction)
        root.addView(etPayload)
        root.addView(btnCustom)
        root.addView(btnPreset)
        root.addView(tvResult)

        for ((id, title) in modules) {
            val b = Button(this).apply {
                text = "$id • $title"
                setBackgroundColor(Color.parseColor("#162038"))
                setTextColor(Color.parseColor("#F8FAFC"))
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                lp.setMargins(0, 0, 0, 8)
                layoutParams = lp
                setOnClickListener {
                    selectedMod = id
                    tvHeader.text = "JARVIS 2022 • Selected: $id • $title"
                    tvResult.text = "$id selected. Tap Run Quick Preset or enter custom action/payload."
                }
            }
            root.addView(b)
        }

        scroll.addView(root)
        setContentView(scroll)
    }
}
