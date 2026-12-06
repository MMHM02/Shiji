package com.shiji.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.shiji.app.ui.home.HabitWidgetContent
import com.shiji.core.data.datastore.HabitPlan
import com.shiji.core.data.datastore.UserPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

class HabitWidgetTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun completedHabitLeavesCardAndNextPendingHabitMovesUp() {
        val date = LocalDate.now()
        val names = listOf("一号习惯", "二号习惯", "三号习惯", "四号习惯")
        val habits = mutableStateOf(names.mapIndexed { index, name ->
            HabitPlan(index.toString(), name, date, 2)
        } + HabitPlan("future", "明天的习惯", date.plusDays(1), 1))
        compose.setContent {
            Column {
                HabitWidgetContent(habits.value, date) { id ->
                    habits.value = habits.value.map { if (it.id == id) it.copy(completedDates = setOf(date)) else it }
                }
            }
        }
        compose.onNodeWithText("四号习惯").assertDoesNotExist()
        names.forEach { name ->
            compose.onNodeWithContentDescription("完成 $name").performClick()
            compose.waitUntil(3_000) { compose.onAllNodesWithText(name).fetchSemanticsNodes().isEmpty() }
        }
        compose.onNodeWithText("明天的习惯").assertDoesNotExist()
        compose.onNodeWithText("全部完成").assertIsDisplayed()
    }

    @Test
    fun completedSectionOpensAndShowsAccumulatedDays() {
        val today = LocalDate.now()
        val plan = HabitPlan("walk", "晨间散步", today.minusDays(3), null, setOf(today.minusDays(1)))
        val habits = mutableStateOf(listOf(plan))
        compose.setContent {
            com.shiji.app.ui.home.HabitScreen(habits.value, today, onBack = {}, onSave = {}, onDelete = {},
                onSetDone = { _, done ->
                    habits.value = listOf(plan.copy(completedDates =
                        if (done) plan.completedDates + today else plan.completedDates))
                })
        }
        compose.onNodeWithContentDescription("完成 晨间散步").performClick()
        compose.waitUntil(3_000) { compose.onAllNodesWithText("已完成（1）").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("已完成（1）").performClick()
        compose.onNodeWithText("累计完成 2 天").assertIsDisplayed()
        compose.onNodeWithContentDescription("撤销 晨间散步").performClick()
        compose.waitUntil(3_000) { compose.onAllNodesWithText("已完成（0）").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("累计完成 1 天").assertIsDisplayed()
    }

    @Test
    fun pointsInTimePersistSeparatelyAndEditingKeepsCompletions() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val preference = UserPreferences(context)
        val owner = "habit-test-${UUID.randomUUID()}"
        val today = LocalDate.now()
        val plan = HabitPlan("walk", "散步", today.minusDays(1), 2)
        try {
            preference.saveHabit(owner, plan)
            preference.setHabitCompleted(owner, plan.id, today, true)
            preference.setHabitCompleted(owner, plan.id, today.plusDays(1), true)
            preference.saveHabit(owner, plan.copy(name = "每天散步"))
            val saved = UserPreferences(context).habits(owner).first().single()
            assertEquals("每天散步", saved.name)
            assertEquals(setOf(today), saved.completedDates)
            preference.saveHabit(owner, saved.copy(durationDays = 1))
            val shortened = preference.habits(owner).first().single()
            org.junit.Assert.assertFalse(shortened.includes(today))
            assertEquals(setOf(today), shortened.completedDates)
            preference.saveHabit(owner, shortened.copy(durationDays = null))
            val permanent = preference.habits(owner).first().single()
            assertEquals(null, permanent.endDate)
            org.junit.Assert.assertTrue(permanent.includes(today.plusYears(10)))
            assertEquals(setOf(today), permanent.completedDates)
        } finally {
            preference.deleteHabit(owner, plan.id)
        }
    }
}
