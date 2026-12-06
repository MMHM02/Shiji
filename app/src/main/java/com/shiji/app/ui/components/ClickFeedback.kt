package com.shiji.app.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView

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
        animationSpec = tween(if (pressed.value) 55 else 150), label = "按压反馈")
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

@Composable
internal fun Modifier.feedbackClickable(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return pressScale(source).clickable(interactionSource = source, indication = androidx.compose.foundation.LocalIndication.current,
        enabled = enabled, onClick = feedbackClick(onClick))
}
