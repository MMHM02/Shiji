package com.shiji.app.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.shiji.core.common.i18n.AppLanguage
import com.shiji.core.common.i18n.AppLocale
import com.shiji.core.common.i18n.EffectiveLanguage
import com.shiji.core.common.i18n.LocalizedText
import com.shiji.core.common.i18n.tr as coreTr

object ComposeLocaleState {
    var language by mutableStateOf(AppLocale.language)
        private set
    var effective by mutableStateOf(AppLocale.effective)
        private set

    init {
        AppLocale.onLocaleChanged = { lang, eff ->
            language = lang
            effective = eff
        }
    }

    fun syncNow() {
        language = AppLocale.language
        effective = AppLocale.effective
    }
}

val LocalAppLanguage = compositionLocalOf { ComposeLocaleState.effective }

@Composable
@ReadOnlyComposable
fun currentLang(): EffectiveLanguage = LocalAppLanguage.current

@Composable
@ReadOnlyComposable
fun currentAppLanguageSelection(): AppLanguage {
    // Subscribe to ComposeLocaleState so selecting SYSTEM vs explicit language always updates UI toggles.
    LocalAppLanguage.current
    return ComposeLocaleState.language
}

@Composable
@ReadOnlyComposable
fun t(
    zh: String,
    tw: String,
    en: String,
    ja: String,
    es: String,
    fr: String
): String = coreTr(zh, tw, en, ja, es, fr, LocalAppLanguage.current)

@Composable
@ReadOnlyComposable
fun LocalizedText.text(): String = resolve(LocalAppLanguage.current)
