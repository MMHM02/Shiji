package com.shiji.feature.diet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.shiji.core.common.i18n.tr

/**
 * Diet feature main screen — skeleton for Phase 0.
 * Full implementation in Phase 2.
 */
@Composable
fun DietScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = tr("饮食记录", "飲食紀錄", "Food Log", "食事記録", "Registro de comidas", "Journal alimentaire"),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
