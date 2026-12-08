package com.shiji.feature.health

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.shiji.core.common.i18n.tr

/**
 * Health tracking feature screen — skeleton for Phase 0.
 * Full implementation in Phase 4.
 */
@Composable
fun HealthScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = tr("健康追踪", "健康追蹤", "Health", "ヘルスケア", "Salud", "Santé"),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}
