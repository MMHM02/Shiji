package com.shiji.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.shiji.app.ui.i18n.ComposeLocaleState
import com.shiji.app.ui.i18n.LanguagePickerSheet
import com.shiji.app.ui.i18n.t
import com.shiji.app.ui.onboarding.OnboardingScreen
import com.shiji.app.ui.theme.ShiJiTheme
import com.shiji.core.common.i18n.AppLanguage
import com.shiji.core.common.i18n.AppLocale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.Locale

class LanguageAndOnboardingTest {

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun setUp() {
        AppLocale.setTestOverride(AppLanguage.EN, Locale.US)
        ComposeLocaleState.syncNow()
    }

    @After
    fun tearDown() {
        AppLocale.setTestOverride(null, Locale.SIMPLIFIED_CHINESE)
        ComposeLocaleState.syncNow()
    }

    @Test
    fun onboardingSwitchesLanguagesLiveAndCompletesAllFourSteps() {
        var step by mutableIntStateOf(1)
        var selected by mutableStateOf(AppLanguage.EN)
        var completed = false

        compose.setContent {
            ShiJiTheme {
                OnboardingScreen(
                    step = step,
                    onStepChange = { step = it },
                    appLanguage = selected,
                    onSelectLanguage = { lang ->
                        selected = lang
                        AppLocale.setTestOverride(lang, Locale.US)
                        ComposeLocaleState.syncNow()
                    },
                    onComplete = { _, _, _, _, _, _, _ -> completed = true }
                )
            }
        }

        // Starts in English
        compose.onNodeWithText("Welcome to ShiJi").assertIsDisplayed()

        // Switch to Japanese live
        compose.onNodeWithText("日本語").performScrollTo().performClick()
        compose.onNodeWithText("食記へようこそ").assertIsDisplayed()

        // Switch to Spanish live
        compose.onNodeWithText("Español").performScrollTo().performClick()
        compose.onNodeWithText("Bienvenido a ShiJi").assertIsDisplayed()

        // Switch to French live
        compose.onNodeWithText("Français").performScrollTo().performClick()
        compose.onNodeWithText("Bienvenue dans ShiJi").assertIsDisplayed()

        // Switch to Traditional Chinese live
        compose.onNodeWithText("繁體中文").performScrollTo().performClick()
        compose.onNodeWithText("歡迎使用食記").assertIsDisplayed()

        // Switch to Simplified Chinese live
        compose.onNodeWithText("简体中文").performScrollTo().performClick()
        compose.onNodeWithText("欢迎使用食记").assertIsDisplayed()

        // Step 1 -> 2 -> 3 -> 4 -> complete
        compose.onNodeWithText("继续").performClick()
        compose.runOnIdle { assertEquals(2, step) }
        compose.onNodeWithText("下一步").performClick()
        compose.runOnIdle { assertEquals(3, step) }
        compose.onNodeWithText("下一步").performClick()
        compose.runOnIdle { assertEquals(4, step) }
        compose.onNodeWithText("开始使用").performClick()
        compose.runOnIdle { assertTrue(completed) }
    }

    @Test
    fun languagePickerSheetSwitchesActiveLocaleLive() {
        var selected by mutableStateOf(AppLanguage.ZH_CN)
        AppLocale.setTestOverride(AppLanguage.ZH_CN, Locale.SIMPLIFIED_CHINESE)
        ComposeLocaleState.syncNow()

        compose.setContent {
            ShiJiTheme {
                Column {
                    Text(t("简体标签", "繁體標籤", "English Label", "日本語ラベル", "Etiqueta ES", "Libellé FR"))
                    LanguagePickerSheet(
                        selected = selected,
                        onSelect = { lang ->
                            selected = lang
                            AppLocale.setTestOverride(lang, Locale.SIMPLIFIED_CHINESE)
                            ComposeLocaleState.syncNow()
                        },
                        onDismiss = {}
                    )
                }
            }
        }

        compose.onNodeWithText("选择语言").assertIsDisplayed()
        compose.onNodeWithText("English").performScrollTo().performClick()
        compose.onNodeWithText("Language").assertIsDisplayed()
        compose.onNodeWithText("English Label").assertExists()

        compose.onNodeWithText("Français").performScrollTo().performClick()
        compose.onNodeWithText("Langue").assertIsDisplayed()
        compose.onNodeWithText("Libellé FR").assertExists()
    }
}
