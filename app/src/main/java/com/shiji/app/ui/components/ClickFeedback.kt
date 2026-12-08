package com.shiji.app.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private fun View.clickHaptic() {
    val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackConstants.CONFIRM
    } else {
        HapticFeedbackConstants.VIRTUAL_KEY
    }
    performHapticFeedback(effect)
}

@Composable
internal fun feedbackClick(onClick: () -> Unit): () -> Unit {
    val view = LocalView.current
    return {
        view.clickHaptic()
        onClick()
    }
}

@Composable
internal fun feedbackToggle(onChange: (Boolean) -> Unit): (Boolean) -> Unit {
    val view = LocalView.current
    return { checked ->
        view.clickHaptic()
        onChange(checked)
    }
}

@Composable
internal fun Modifier.pressScale(source: MutableInteractionSource): Modifier {
    val pressed = source.collectIsPressedAsState()
    val scale = animateFloatAsState(if (pressed.value) .96f else 1f,
        animationSpec = tween(if (pressed.value) 55 else 150), label = "pressFeedback")
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

private fun Modifier.applyPressDecoration(
    clipShape: Shape?,
    shadowElevation: Dp,
    ambientColor: Color,
    spotColor: Color
): Modifier {
    val withShadow = if (clipShape != null && shadowElevation > 0.dp) {
        shadow(shadowElevation, clipShape, ambientColor = ambientColor, spotColor = spotColor)
    } else this
    return if (clipShape != null) withShadow.clip(clipShape) else withShadow
}

@Composable
internal fun Modifier.feedbackClickable(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return pressScale(source).clickable(interactionSource = source, indication = androidx.compose.foundation.LocalIndication.current,
        enabled = enabled, onClick = feedbackClick(onClick))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun Modifier.feedbackSurfaceClickable(
    enabled: Boolean = true,
    clipShape: Shape,
    shadowElevation: Dp = 0.dp,
    ambientColor: Color = Color.Black,
    spotColor: Color = Color.Black,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier {
    val source = remember { MutableInteractionSource() }
    val view = LocalView.current
    val base = pressScale(source).applyPressDecoration(clipShape, shadowElevation, ambientColor, spotColor)
    val indication = androidx.compose.foundation.LocalIndication.current
    return if (onLongClick != null) {
        base.combinedClickable(
            interactionSource = source,
            indication = indication,
            enabled = enabled,
            onLongClick = {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                onLongClick()
            },
            onClick = feedbackClick(onClick)
        )
    } else {
        base.clickable(interactionSource = source, indication = indication, enabled = enabled, onClick = feedbackClick(onClick))
    }
}
