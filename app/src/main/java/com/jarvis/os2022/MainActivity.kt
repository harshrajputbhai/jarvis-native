package com.jarvis.os2022

import android.graphics.Color
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this).apply {
            text = "JARVIS 2022 - LAUNCH OK"
            setTextColor(Color.parseColor("#00F0FF"))
            textSize = 18f
            setBackgroundColor(Color.parseColor("#05080F"))
            setPadding(32, 80, 32, 32)
        }
        setContentView(tv)
    }
}
