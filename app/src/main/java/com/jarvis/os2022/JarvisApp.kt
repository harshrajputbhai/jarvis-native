package com.jarvis.os2022

import android.app.Application
import android.util.Log

class JarvisApp : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            PowerOsEngine.localWorkspaceDir(this)
        } catch (e: Throwable) {
            Log.w("JARVIS2022", "JarvisApp init notice: ${e.message}")
        }
    }
}

