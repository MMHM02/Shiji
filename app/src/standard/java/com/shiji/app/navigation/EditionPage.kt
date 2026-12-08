package com.shiji.app.navigation

import androidx.compose.runtime.Composable
import com.shiji.app.ui.home.HomeCard

internal val editionTabs = emptyList<BottomNavTab>()

@Composable
internal fun EditionPage(
    active: Boolean,
    storedLayout: String? = null,
    saveLayout: suspend (String) -> Unit = {},
    homeSection: HomeCard? = null,
    onOpened: () -> Unit = {},
    onNavigateToAiSettings: () -> Unit = {}
) = Unit
