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

class FinanceM18Activity : AppCompatActivity() {

    private val prefsName = "jarvis_fin_m18_prefs"
    private val cmdUrl = "http://127.0.0.1:8765/command"

    private var expenseCount = 0
    private var paperCapital = 1000000L
    private var tradeCount = 0

    private lateinit var tvSummary: TextView
    private lateinit var etExpense: EditText
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_finance_m18)

        tvSummary = findViewById(R.id.tvFinSummary)
        etExpense = findViewById(R.id.etExpenseInput)
        tvLog = findViewById(R.id.tvFinLog)

        loadState()
        refreshSummary()

        findViewById<Button>(R.id.btnPaperBuy).setOnClickListener {
            paperCapital += 25000L
            tradeCount += 1
            saveState()
            refreshSummary()
            appendLog("Paper trade #$tradeCount (+₹25,000) -> Capital ₹$paperCapital")
        }

        findViewById<Button>(R.id.btnPaperSell).setOnClickListener {
            paperCapital = (paperCapital - 25000L).coerceAtLeast(0L)
            tradeCount += 1
            saveState()
            refreshSummary()
            appendLog("Paper trade #$tradeCount (-₹25,000) -> Capital ₹$paperCapital")
        }

        findViewById<Button>(R.id.btnAddExpense).setOnClickListener {
            val raw = etExpense.text.toString().trim()
            if (raw.isEmpty()) {
                appendLog("Enter an expense or note first.")
                return@setOnClickListener
            }
            etExpense.setText("")
            expenseCount += 1
            val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
            val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val existing = prefs.getString("expense_log", "") ?: ""
            val updated = if (existing.isEmpty()) "• [$stamp] $raw" else "$existing\n• [$stamp] $raw"
            prefs.edit().putString("expense_log", updated).apply()
            saveState()
            refreshSummary()
            appendLog("Expense #$expenseCount logged: $raw")
        }

        findViewById<Button>(R.id.btnFinBridgeSync).setOnClickListener {
            val payload = """{"module":"M18","expenses":$expenseCount,"paper_capital":$paperCapital,"trades":$tradeCount}"""
            appendLog("Syncing M18 finance state to 127.0.0.1:8765...")
            thread {
                val res = postToBridge(payload)
                runOnUiThread { appendLog(res) }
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
            conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val reply = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            "Bridge M18 ACK (HTTP $code): $reply"
        } catch (_: Exception) {
            "Bridge M18 sync failed: start bridge.py on 127.0.0.1:8765."
        }
    }

    private fun refreshSummary() {
        tvSummary.text = "Expenses: $expenseCount | Paper Capital: ₹$paperCapital | Trades: $tradeCount"
    }

    private fun appendLog(line: String) {
        val prev = tvLog.text.toString()
        tvLog.text = "$prev\n$line"
    }

    private fun loadState() {
        val prefs = getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        expenseCount = prefs.getInt("expense_count", 0)
        paperCapital = prefs.getLong("paper_capital", 1000000L)
        tradeCount = prefs.getInt("trade_count", 0)
    }

    private fun saveState() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putInt("expense_count", expenseCount)
            .putLong("paper_capital", paperCapital)
            .putInt("trade_count", tradeCount)
            .apply()
    }
}
