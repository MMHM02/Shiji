package com.shiji.app

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import com.shiji.core.common.i18n.AppLocale
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.shiji.app.navigation.ShiJiNavGraph
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single Activity host for 食记.
 * All screens are Composable destinations managed by Compose Navigation.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private var requestedTab by mutableStateOf<String?>(null)
    private var requestedImportUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleLaunchAction(intent)
        setContent {
            ShiJiNavGraph(
                requestedTab = requestedTab,
                onTabOpened = { requestedTab = null },
                requestedImportUri = requestedImportUri,
                onImportHandled = { requestedImportUri = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchAction(intent)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        AppLocale.onConfigurationChanged(this, newConfig)
    }

    private fun handleLaunchAction(intent: Intent) {
        if (intent.action == openHealthJournalAction) {
            requestedTab = "health_journal"
            intent.action = Intent.ACTION_MAIN
        } else if (intent.action == Intent.ACTION_VIEW && intent.data != null) {
            requestedImportUri = intent.data
            intent.data = null
            intent.action = Intent.ACTION_MAIN
        }
    }
}

internal const val openHealthJournalAction = "com.shiji.app.OPEN_HEALTH_JOURNAL"
