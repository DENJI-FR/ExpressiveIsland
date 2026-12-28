package com.expressiveisland.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.expressiveisland.app.ExpressiveIslandApp
import com.expressiveisland.app.util.PauseNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class RestoreIslandReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != PauseNotificationManager.ACTION_RESTORE_ISLAND) return
        val pendingResult = goAsync()
        val app = context.applicationContext as? ExpressiveIslandApp ?: run {
            pendingResult.finish()
            return
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                app.preferencesRepository.setIslandPaused(paused = false, shortcutPackage = null)
                PauseNotificationManager.cancelPausedNotification(context)
                IslandAccessibilityService.requestTileRefresh(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
