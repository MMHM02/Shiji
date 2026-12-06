package com.shiji.app.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import com.shiji.app.ui.widgets.FeatureWidget
import com.shiji.app.ui.widgets.WidgetDesktop
import com.shiji.app.ui.widgets.WidgetSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.SemanticsProperties
import com.shiji.app.ui.components.CaloriesRing
import com.shiji.app.ui.components.RecordCalendar
import java.time.LocalDate
import org.junit.Assert.assertEquals
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.shiji.app.ui.home.HomeScreen
import com.shiji.app.ui.home.RepeatFoodSheet
import com.shiji.app.ui.home.frequentFoods
import com.shiji.core.data.entity.FoodRecordEntity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun repeatFoodUsesTheLatestPortionAndSavesAsANewEntry() {
        val date = LocalDate.of(2026, 12, 1)
        val original = FoodRecordEntity(id = 9, mealType = "LUNCH", recordDate = "2026-11-30", recordTime = "12:00",
            foodName = "燕麦", portion = 40.0, portionUnit = "g", calories = 150.0, proteinGrams = 5.0,
            carbsGrams = 27.0, fatGrams = 3.0, fiberGrams = 4.0, source = "MANUAL")
        val latest = original.copy(id = 10, recordTime = "13:00", portion = 60.0, calories = 225.0)
        assertEquals(latest, frequentFoods(listOf(original, latest)).single())
        var saved: FoodRecordEntity? = null
        composeTestRule.setContent { RepeatFoodSheet(latest, date, close = {}, save = { saved = it }) }
        composeTestRule.onNode(hasSetTextAction()).performTextReplacement("30")
        composeTestRule.onNodeWithText("确认记录").performScrollTo().performClick()
        composeTestRule.runOnIdle {
            assertEquals(date.toString(), saved?.recordDate)
            assertEquals(0L, saved?.id)
            assertEquals(112.5, saved?.calories)
            assertEquals(2.0, saved?.fiberGrams)
        }
    }

    @Test
    fun glassRingRetainsRoundedProgressTip() {
        composeTestRule.setContent {
            CaloriesRing(500f, 2000f, size = 160.dp, modifier = Modifier.testTag("glassRing"),
                customColor = Color(0xFF1567C4))
        }
        val pixels = composeTestRule.onNodeWithTag("glassRing").captureToImage().toPixelMap()
        val y = (pixels.height * .534f).toInt()
        val tip = pixels[(pixels.width * .95f).toInt(), y]
        val corner = pixels[(pixels.width * .991f).toInt(), y]
        org.junit.Assert.assertTrue("The colored end crosses the circular center line", tip.blue - tip.red > .2f)
        org.junit.Assert.assertTrue("The rounded edge cuts away the outer corner", corner.blue - corner.red < .08f)
    }

    @Test
    fun exerciseDeductionCanBeReversedWithoutChangingRecordedIntake() {
        val meal = com.shiji.core.data.entity.FoodRecordEntity(mealType = "LUNCH",
            recordDate = "2026-12-01", recordTime = "12:00", foodName = "午餐", portion = 1.0,
            portionUnit = "份", calories = 1800.0, proteinGrams = 0.0, carbsGrams = 0.0,
            fatGrams = 0.0, source = "MANUAL")
        val session = com.shiji.core.data.entity.HealthMetricEntity(metricType = "EXERCISE_KCAL",
            value = 300.0, unit = "kcal", recordDate = meal.recordDate, recordTime = "14:00")
        composeTestRule.setContent { HomeScreen(todayRecords = listOf(meal), exercises = listOf(session)) }
        composeTestRule.onNodeWithText("1,800").assertIsDisplayed()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.onNodeWithContentDescription("查看运动抵扣").performClick()
        composeTestRule.mainClock.advanceTimeBy(1500)
        val numbers = composeTestRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .fetchSemanticsNodes().flatMap { it.config[SemanticsProperties.Text] }
            .mapNotNull { it.text.replace(",", "").toIntOrNull() }
        val remaining = numbers.single { it in 130..175 }
        org.junit.Assert.assertTrue(1500 + remaining in numbers)
        composeTestRule.mainClock.advanceTimeBy(1650)
        composeTestRule.onNodeWithText("1,500").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("查看原始摄入").performClick()
        composeTestRule.mainClock.advanceTimeBy(500)
        composeTestRule.onNodeWithText("1,800").assertIsDisplayed()
        composeTestRule.onNodeWithText("300").assertIsDisplayed()
    }

    @Test
    fun annualCardShowsDietMetricsAndCanBeDismissed() {
        val visible = mutableStateOf(true)
        composeTestRule.setContent {
            if (visible.value) com.shiji.app.ui.profile.AnnualCard(
                com.shiji.app.ui.profile.DietCard(2026, 42, "米饭", 28, 16350)
            ) { visible.value = false }
        }
        composeTestRule.onNodeWithText("这一年，你记录了 42 天饮食").assertIsDisplayed()
        composeTestRule.onNodeWithText("米饭 · 28 次").assertIsDisplayed()
        composeTestRule.onNodeWithText("16350 kcal").assertIsDisplayed()
        composeTestRule.onNodeWithText("看完了").performClick()
        composeTestRule.onNodeWithText("看完了").assertDoesNotExist()
    }

    @Test
    fun ringReplaysOnEachVisitAndRetargetsWhileHomeIsVisible() {
        val visit = mutableStateOf(1L)
        val total = mutableStateOf(400f)
        composeTestRule.setContent {
            CaloriesRing(total.value, 2000f, visit = visit.value)
        }
        composeTestRule.onNodeWithText("400").assertIsDisplayed()
        composeTestRule.mainClock.autoAdvance = false
        repeat(2) {
            composeTestRule.runOnIdle { visit.value++ }
            composeTestRule.mainClock.advanceTimeBy(180)
            assertIntermediateAmount(1..399)
            composeTestRule.mainClock.advanceTimeBy(850)
            composeTestRule.onNodeWithText("400").assertIsDisplayed()
        }
        composeTestRule.runOnIdle { total.value = 800f }
        composeTestRule.mainClock.advanceTimeBy(180)
        assertIntermediateAmount(401..799)
        composeTestRule.mainClock.advanceTimeBy(700)
        composeTestRule.onNodeWithText("800").assertIsDisplayed()
        composeTestRule.onNodeWithText("40%").assertIsDisplayed()
    }

    @Test
    fun waterReplaysEvenWhenAmountIsUnchanged() {
        val visit = mutableStateOf(1L)
        composeTestRule.setContent {
            com.shiji.app.ui.components.WaterProgressBar(650, 2000, {}, {}, visit = visit.value)
        }
        composeTestRule.onNodeWithText("650").assertIsDisplayed()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.runOnIdle { visit.value++ }
        composeTestRule.mainClock.advanceTimeBy(200)
        assertIntermediateAmount(1..649)
        composeTestRule.mainClock.advanceTimeBy(800)
        composeTestRule.onNodeWithText("650").assertIsDisplayed()
    }

    private fun assertIntermediateAmount(expected: IntRange) {
        val nodes = composeTestRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .fetchSemanticsNodes()
        val amount = nodes.flatMap { it.config[SemanticsProperties.Text] }
            .mapNotNull { it.text.toIntOrNull() }.single()
        org.junit.Assert.assertTrue("Expected $expected, got $amount", amount in expected)
    }

    @Test
    fun calendarSelectsPreviousYearOnlyAfterDayTap() {
        val january = LocalDate.of(2026, 1, 1)
        val selected = mutableStateOf(january)
        composeTestRule.setContent {
            RecordCalendar(selected.value, emptySet(), { selected.value = it })
        }
        composeTestRule.onNodeWithContentDescription("上个月").performClick()
        composeTestRule.onNodeWithText("2025年12月").assertIsDisplayed()
        composeTestRule.runOnIdle { assertEquals(january, selected.value) }
        composeTestRule.onNodeWithContentDescription("下个月").performClick()
        composeTestRule.onNodeWithText("2026年1月").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("上个月").performClick()
        composeTestRule.onNodeWithText("31").performClick()
        composeTestRule.runOnIdle { assertEquals(january.minusDays(1), selected.value) }
    }

    @Test
    fun homeScreenShowsTodayLabel() {
        composeTestRule.setContent {
            androidx.compose.material3.MaterialTheme {
                HomeScreen()
            }
        }
        composeTestRule.onNodeWithText("今天").assertExists()
    }

    @Test
    fun homeScreenShowsQuickEntryButtons() {
        composeTestRule.setContent {
            androidx.compose.material3.MaterialTheme {
                HomeScreen(storedLayout = "")
            }
        }
        composeTestRule.onNodeWithContentDescription("拍照识食").assertHasClickAction()
        composeTestRule.onNodeWithContentDescription("文字记录").assertHasClickAction()
        composeTestRule.onNodeWithContentDescription("手动记录").assertHasClickAction()
    }

    @Test
    fun homeScreenShowsTodayDietSection() {
        composeTestRule.setContent {
            androidx.compose.material3.MaterialTheme {
                HomeScreen()
            }
        }
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToKey("meals")
        composeTestRule.onNodeWithText("今日饮食").assertExists()
        composeTestRule.onNodeWithTag("widget-meals").assertHasClickAction()
    }

    @Test
    fun homeScreenShowsMealGroups() {
        val records = listOf(
            com.shiji.core.data.entity.FoodRecordEntity(
                id = 1, mealType = "LUNCH", recordDate = "2026-07-25", recordTime = "12:00",
                foodName = "宫保鸡丁盖饭", portion = 1.0, portionUnit = "份",
                calories = 650.0, proteinGrams = 25.0, carbsGrams = 70.0, fatGrams = 20.0,
                source = "CAMERA"
            ),
            com.shiji.core.data.entity.FoodRecordEntity(
                id = 2, mealType = "LUNCH", recordDate = "2026-07-25", recordTime = "12:05",
                foodName = "紫菜汤", portion = 1.0, portionUnit = "碗",
                calories = 45.0, proteinGrams = 3.0, carbsGrams = 5.0, fatGrams = 1.0,
                source = "CAMERA"
            )
        )
        composeTestRule.setContent {
            androidx.compose.material3.MaterialTheme {
                HomeScreen(todayRecords = records)
            }
        }
        val list = composeTestRule.onNode(hasScrollToIndexAction())
        list.performScrollToNode(hasText("宫保鸡丁盖饭"))
        composeTestRule.onNodeWithText("宫保鸡丁盖饭").assertIsDisplayed()
        list.performScrollToNode(hasText("紫菜汤"))
        composeTestRule.onNodeWithText("紫菜汤").assertIsDisplayed()
    }

    @Test
    fun libraryCanAddAndRemoveWidgets() {
        val stored = mutableStateOf("nutrition")
        composeTestRule.setContent { HomeScreen(storedLayout = stored.value, saveLayout = { stored.value = it }) }
        composeTestRule.onNodeWithTag("home-fixed-ring").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home-fixed-record").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("添加组件").performClick()
        composeTestRule.onNodeWithContentDescription("移除 今日总览").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("添加 热量环").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("添加 饮水").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("添加 拍照识食").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("移除 快速记录").assertDoesNotExist()
        composeTestRule.onNodeWithContentDescription("移除 营养目标").performClick()
        composeTestRule.waitUntil { stored.value.isEmpty() }
        composeTestRule.onNodeWithContentDescription("添加 营养目标").performClick()
        composeTestRule.waitUntil { stored.value == "nutrition" }
    }

    @Test
    fun longPressMovesWidgetDirectlyAcrossColumnsWithoutOpeningIt() {
        val stored = mutableStateOf("nutrition,meals")
        var opened = false
        composeTestRule.setContent { HomeScreen(storedLayout = stored.value, saveLayout = { stored.value = it },
            onNavigateToGoals = { opened = true }) }
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToKey("nutrition")
        val nutrition = composeTestRule.onNodeWithTag("widget-nutrition")
        val distance = composeTestRule.onNodeWithTag("widget-meals").getUnclippedBoundsInRoot().left -
            nutrition.getUnclippedBoundsInRoot().left
        val other = composeTestRule.onNodeWithTag("widget-meals")
        val otherLeft = other.getUnclippedBoundsInRoot().left
        with(composeTestRule.density) {
            nutrition.performTouchInput {
                down(Offset(20f, center.y))
                advanceEventTime(700)
                moveBy(Offset(distance.toPx(), 0f), 200)
            }
        }
        composeTestRule.waitUntil {
            other.getUnclippedBoundsInRoot().left < otherLeft - distance / 2
        }
        composeTestRule.runOnIdle { assertEquals("nutrition,meals", stored.value) }
        other.performTouchInput { up() }
        composeTestRule.waitUntil { stored.value == "meals,nutrition" }
        composeTestRule.runOnIdle { assertEquals(false, opened) }
        composeTestRule.onNodeWithContentDescription("从桌面移除 今日饮食").performClick()
        composeTestRule.waitUntil { stored.value == "nutrition" }
        composeTestRule.onNodeWithTag("widget-meals").assertDoesNotExist()
        composeTestRule.onNodeWithText("完成编辑").performClick()
        nutrition.performClick()
        composeTestRule.runOnIdle { assertEquals(true, opened) }
    }
    @Test
    fun fourShortcutsShareARowAndTrendSpansFourByTwoWithGutters() {
        composeTestRule.setContent {
            val shortcuts = (1..4).map {
                FeatureWidget("shortcut-$it", "$it", Icons.Default.Add, Color.Blue,
                    size = WidgetSize.Shortcut, initial = true, open = {}) {}
            }
            val trend = FeatureWidget("trend", "趋势", Icons.Default.Add, Color.Blue,
                size = WidgetSize.Trend, initial = true, open = {}) {}
            WidgetDesktop(shortcuts + trend, null, {}, false, {})
        }
        val shortcuts = (1..4).map {
            composeTestRule.onNodeWithTag("widget-shortcut-$it").getUnclippedBoundsInRoot()
        }
        val trend = composeTestRule.onNodeWithTag("widget-trend").getUnclippedBoundsInRoot()
        val first = shortcuts.first()
        val gap = shortcuts[1].left - first.right
        assertEquals(1, shortcuts.map { it.top }.distinct().size)
        org.junit.Assert.assertTrue(gap > 0.dp)
        assertEquals(first.left, trend.left)
        assertEquals(shortcuts.last().right, trend.right)
        assertEquals(((first.bottom - first.top) * 2 + gap).value, (trend.bottom - trend.top).value, 2f)
    }

    @Test
    fun weightRulerStartsAtFiftyAndSavesAnAccessibleSelection() {
        var saved: Double? = null
        composeTestRule.setContent {
            com.shiji.app.ui.weight.WeightRecordSheet(onClose = {}, onSave = { saved = it })
        }
        composeTestRule.onNodeWithText("50.0 kg").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("体重（kg）")
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.SetProgress) { it(62.3f) }
        composeTestRule.onNodeWithText("62.3 kg").assertIsDisplayed()
        composeTestRule.onNodeWithText("保存").performClick()
        composeTestRule.runOnIdle { assertEquals(62.3, saved) }
    }

}
