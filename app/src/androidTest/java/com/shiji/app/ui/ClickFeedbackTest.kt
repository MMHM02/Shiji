package com.shiji.app.ui

import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.components.feedbackClickable
import com.shiji.app.ui.components.feedbackToggle
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ClickFeedbackTest {
    @get:Rule val ui = createComposeRule()

    @Test fun pressedAreaVisiblyContractsAndReturns() {
        ui.setContent {
            Box(Modifier.size(120.dp).background(Color.White).testTag("frame")) {
                Box(Modifier.size(120.dp).feedbackClickable {}.background(Color.Black).testTag("target"))
            }
        }
        val frame = ui.onNodeWithTag("frame")
        val target = ui.onNodeWithTag("target")
        fun edgeColor(): Color = frame.captureToImage().toPixelMap().let { it[1, it.height / 2] }
        assertEquals(Color.Black, edgeColor())
        ui.mainClock.autoAdvance = false
        target.performTouchInput { down(center) }
        ui.mainClock.advanceTimeBy(100)
        assertEquals(Color.White, edgeColor())
        target.performTouchInput { up() }
        ui.mainClock.advanceTimeBy(200)
        assertEquals(Color.Black, edgeColor())
    }

    @Test fun onlyCompletedEnabledActionsRequestOneHaptic() {
        var haptics = 0
        var clicks = 0
        val probe = object : FrameLayout(ApplicationProvider.getApplicationContext()) {
            override fun performHapticFeedback(feedbackConstant: Int): Boolean {
                haptics++
                return true
            }
        }
        ui.setContent {
            CompositionLocalProvider(LocalView provides probe) {
                Column {
                    Column(Modifier.feedbackClickable { clicks++ }) {
                    Button(onClick = feedbackClick { clicks++ }) { Text("确认") }
                    Switch(checked = false, onCheckedChange = feedbackToggle { clicks++ },
                        modifier = Modifier.testTag("toggle"))
                }
                Button(onClick = feedbackClick { clicks++ }, enabled = false,
                    modifier = Modifier.testTag("disabled")) { Text("不可用") }
                }
            }
        }
        ui.onNodeWithText("确认").performTouchInput { down(center); cancel() }
        ui.onNodeWithTag("disabled").assertIsNotEnabled().performTouchInput { click() }
        ui.runOnIdle { assertEquals(0, haptics) }
        ui.onNodeWithText("确认").performClick()
        ui.onNodeWithTag("toggle").performClick()
        ui.runOnIdle { assertEquals(2, clicks); assertEquals(2, haptics) }
    }
}
