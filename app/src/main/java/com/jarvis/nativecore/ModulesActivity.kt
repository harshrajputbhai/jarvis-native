package com.jarvis.mini

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class ModulesActivity : Activity() {
    private val moduleList = listOf(
        "M01" to "Kernel, Voice & Living Brain",
        "M02" to "Sabka Malik AI & 50+ Pool",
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scroll = ScrollView(this).apply { setBackgroundColor(Color.parseColor("#080B12")) }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }
        val title = TextView(this).apply {
            text = "18 Mega-Modules (Tap to Open Workspace)"
            setTextColor(Color.parseColor("#00F0FF"))
            textSize = 16f
            setPadding(0, 0, 0, 16)
        }
        box.addView(title)

        for ((id, label) in moduleList) {
            val btn = Button(this).apply {
                text = "$id • $label"
                setBackgroundColor(Color.parseColor("#1A2336"))
                setTextColor(Color.parseColor("#F8FAFC"))
                val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                lp.setMargins(0, 0, 0, 10)
                layoutParams = lp
                setOnClickListener {
                    startActivity(Intent(this@ModulesActivity, ModuleWorkspaceActivity::class.java).apply {
                        putExtra("MOD_ID", id)
                        putExtra("MOD_TITLE", label)
                    })
                }
            }
            box.addView(btn)
        }
        scroll.addView(box)
        setContentView(scroll)
    }
}
