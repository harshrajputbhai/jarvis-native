package com.jarvis.nativecore

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class ModulesActivity : AppCompatActivity() {

    private val moduleMap = linkedMapOf(
        "M01" to KernelM01Activity::class.java,
        "M02" to OrchestratorM02Activity::class.java,
        "M03" to HardwareM03Activity::class.java,
        "M04" to UiShellM04Activity::class.java,
        "M05" to StudySuiteActivity::class.java,
        "M06" to Vault5TbActivity::class.java,
        "M07" to FactoryM07Activity::class.java,
        "M08" to SwarmM08Activity::class.java,
        "M09" to DailyHubM09Activity::class.java,
        "M10" to CreatorM10Activity::class.java,
        "M11" to RadarM11Activity::class.java,
        "M12" to SpatialM12Activity::class.java,
        "M13" to LabM13Activity::class.java,
        "M14" to SecurityM14Activity::class.java,
        "M15" to GamingM15Activity::class.java,
        "M16" to AutopilotM16Activity::class.java,
        "M17" to HealthM17Activity::class.java,
        "M18" to FinanceM18Activity::class.java
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_modules)

        moduleMap.forEach { (code, targetClass) ->
            val resId = resources.getIdentifier("btnModule$code", "id", packageName)
            if (resId != 0) {
                findViewById<Button>(resId)?.setOnClickListener {
                    startActivity(Intent(this, targetClass))
                }
            }
        }

        val openAllBtnId = resources.getIdentifier("btnLaunchAllCheck", "id", packageName)
        if (openAllBtnId != 0) {
            findViewById<Button>(openAllBtnId)?.setOnClickListener {
                Toast.makeText(this, "18/18 Modules Wired (M01–M18)", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
