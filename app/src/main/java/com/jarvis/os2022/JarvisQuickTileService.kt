package com.jarvis.os2022

import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi

@RequiresApi(Build.VERSION_CODES.N)
class JarvisQuickTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        val active = JarvisDaemonService.isRunning || FullOsKernel.getMasterPower(this) > 0
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = AtomConfig.getAtom(this, "tile.label", "JARVIS 2022").ifBlank { "JARVIS 2022" }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = "1B King • ${FullOsKernel.getMasterPower(this)}%"
        }
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        val tile = qsTile
        if (!JarvisDaemonService.isRunning) {
            FullOsKernelDaemon.daemonStart(this)
            FullOsKernel.setMasterPower(this, 100)
            tile?.state = Tile.STATE_ACTIVE
        } else {
            val launch = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra("jarvis_boot_cmd", AtomConfig.getAtom(this@JarvisQuickTileService, "tile.cmd", "os matrix"))
            }
            startActivityAndCollapse(launch)
        }
        tile?.updateTile()
    }
}
