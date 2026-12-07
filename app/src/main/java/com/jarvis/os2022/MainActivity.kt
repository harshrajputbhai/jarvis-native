package com.jarvis.os2022

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this).apply {
            text = "JARVIS 2022 ALIVE - NO CRASH"
            setTextColor(Color.GREEN)
            textSize = 18f
            setBackgroundColor(Color.BLACK)
        }
        setContentView(tv)
    }
}

