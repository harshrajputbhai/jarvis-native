package com.jarvis.nativecore

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread

class Vault5TbActivity : AppCompatActivity() {

    private val prefsName = "jarvis_vault_5tb_prefs"
    private val cmdUrl = "http://127.0.0.1:8765/command"

    private var pocketNasActive = false
    private var syncQueueCount = 0

    private lateinit var etVaultItem: EditText
    private lateinit var tvVaultLog: TextView
    private lateinit var btnPocketNas: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_vault_5tb)

        etVaultItem = findViewById(R.id.etVaultItem)
        tvVaultLog = findViewById(R.id.tvVaultLog)
        btnPocketNas = findViewById(R.id.btnPocketServerToggle)

        loadState()
        refreshPocketBtn()

        findViewById<Button>(R.id.btnVaultCheck).setOnClickListener {
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val entries = prefs.getString("archive_entries", "No 5TB archive entries recorded yet.") ?: "Empty"
            appendLog("Vault Check -> PocketNAS=$pocketNasActive, QueuedSyncs=$syncQueueCount\n$entries")
        }

        findViewById<Button>(R.id.btnDriveSyncQueue).setOnClickListener {
            syncQueueCount += 1
            saveState()
            appendLog("Queued 5 TB Google Drive sync job #$syncQueueCount (local 128GB kept light).")
        }

        btnPocketNas.setOnClickListener {
            pocketNasActive = !pocketNasActive
            saveState()
            refreshPocketBtn()
            appendLog("Pocket NAS / Cloud server -> ${if (pocketNasActive) "ACTIVE" else "OFF"}")
        }

        findViewById<Button>(R.id.btnAddArchiveEntry).setOnClickListener {
            val item = etVaultItem.text.toString().trim()
            if (item.isEmpty()) {
                appendLog("Enter an archive label or 5 TB Google Drive path first.")
                return@setOnClickListener
            }
            etVaultItem.setText("")
            val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val existing = prefs.getString("archive_entries", "") ?: ""
            val updated = if (existing.isEmpty()) "• [$stamp] $item" else "$existing\n• [$stamp] $item"
            prefs.edit().putString("archive_entries", updated).apply()
            appendLog("Recorded 5TB Drive entry: $item")
        }

        findViewById<Button>(R.id.btnBridgeDispatch).setOnClickListener {
            val payload = """{"module":"M06","target":"5tb_google_drive","pocket_nas":$pocketNasActive,"queued_syncs":$syncQueueCount}"""
            appendLog("Dispatching M06 payload to 127.0.0.1:8765...")
            thread {
                val resp = postToBridge(payload)
                runOnUiThread {
                    appendLog(resp)
                }
            }
        }
    }

    private fun postToBridge(jsonBody: String): String {
        return try {
            val conn = (URL(cmdUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 2000
                readTimeout = 2000
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
            conn.outputStream.use { os ->
                os.write(jsonBody.toByteArray(Charsets.UTF_8))
            }
            val code = conn.responseCode
            val reply = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            "Bridge M06 ACK (HTTP $code): $reply"
        } catch (_: Exception) {
            "Bridge M06 dispatch failed: start bridge.py first (127.0.0.1:8765)."
        }
    }

    private fun refreshPocketBtn() {
        btnPocketNas.text = if (pocketNasActive) "Pocket NAS: ON" else "Pocket NAS: OFF"
    }

    private fun appendLog(line: String) {
        val prev = tvVaultLog.text.toString()
        tvVaultLog.text = "$prev\n$line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        pocketNasActive = prefs.getBoolean("pocket_nas_active", false)
        syncQueueCount = prefs.getInt("sync_queue_count", 0)
    }

    private fun saveState() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putBoolean("pocket_nas_active", pocketNasActive)
            .putInt("sync_queue_count", syncQueueCount)
            .apply()
    }
}
