package com.expressiveisland.app.service

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.expressiveisland.app.ExpressiveIslandApp
import com.expressiveisland.app.util.PauseNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class IslandTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onStartListening() {
        super.onStartListening()
        scope.launch {
            val repo = (application as ExpressiveIslandApp).preferencesRepository
            val settings = repo.settingsFlow.first()
            applyTileState(isActive = settings.masterEnabled && !settings.islandPaused, isPaused = settings.islandPaused)
        }
    }

    override fun onClick() {
        super.onClick()
        scope.launch {
            val repo = (application as ExpressiveIslandApp).preferencesRepository
            val settings = repo.settingsFlow.first()
            val newPaused = !settings.islandPaused
            repo.setIslandPaused(paused = newPaused, shortcutPackage = null)

            if (newPaused) {
                PauseNotificationManager.showPausedNotification(this@IslandTileService)
            } else {
                PauseNotificationManager.cancelPausedNotification(this@IslandTileService)
            }

            applyTileState(isActive = settings.masterEnabled && !newPaused, isPaused = newPaused)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun applyTileState(isActive: Boolean, isPaused: Boolean) {
        val tile = qsTile ?: return
        tile.label = "Expressive Island"
        tile.state = if (isActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                isPaused -> "Paused"
                isActive -> "Active"
                else -> "Disabled"
            }
        }
        tile.updateTile()
    }
}
