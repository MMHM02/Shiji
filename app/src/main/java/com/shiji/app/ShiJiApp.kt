package com.shiji.app

import android.app.Application
import android.content.res.Configuration
import com.shiji.app.ui.i18n.ComposeLocaleState
import com.shiji.app.ui.theme.LauncherColor
import com.shiji.core.common.i18n.AppLocale
import dagger.hilt.android.HiltAndroidApp

/**
 * 食记 / ShiJi Application class.
 * Entry point for Hilt dependency injection.
 */
@HiltAndroidApp
class ShiJiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLocale.init(this)
        ComposeLocaleState.syncNow()
        LauncherColor.syncOnAppStart(this)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        AppLocale.onConfigurationChanged(this, newConfig)
    }
}
