package com.shiji.app

import android.content.Intent
import android.os.Bundle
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleLaunchAction(intent)
        setContent {
            ShiJiNavGraph(requestedTab) { requestedTab = null }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchAction(intent)
    }

    private fun handleLaunchAction(intent: Intent) {
        if (intent.action == openHealthJournalAction) {
            requestedTab = "health_journal"
            intent.action = Intent.ACTION_MAIN
        }
    }
}

internal const val openHealthJournalAction = "com.shiji.app.OPEN_HEALTH_JOURNAL"
