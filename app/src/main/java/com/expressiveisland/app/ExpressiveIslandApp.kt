package com.expressiveisland.app

import android.app.Application
import com.expressiveisland.app.data.PreferencesRepository
import com.expressiveisland.app.util.PauseNotificationManager

class ExpressiveIslandApp : Application() {
    lateinit var preferencesRepository: PreferencesRepository
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PreferencesRepository(this)
        PauseNotificationManager.ensureChannel(this)
    }
}
