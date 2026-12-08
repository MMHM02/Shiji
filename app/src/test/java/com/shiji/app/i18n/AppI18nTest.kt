package com.shiji.app.i18n

import com.shiji.core.ai.api.Prompts
import com.shiji.core.common.i18n.AppLanguage
import com.shiji.core.common.i18n.AppLocale
import com.shiji.core.common.i18n.EffectiveLanguage
import com.shiji.core.common.i18n.I18nFormats
import com.shiji.core.common.i18n.tr
import com.shiji.core.common.util.PortionConverter
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

class AppI18nTest {

    @After
    fun tearDown() {
        AppLocale.setTestOverride(null, Locale.SIMPLIFIED_CHINESE)
    }

    @Test
    fun `fromTag resolves all supported tags and aliases`() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(""))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag("system"))
        assertEquals(AppLanguage.ZH_CN, AppLanguage.fromTag("zh-Hans"))
        assertEquals(AppLanguage.ZH_CN, AppLanguage.fromTag("zh-CN"))
        assertEquals(AppLanguage.ZH_TW, AppLanguage.fromTag("zh-Hant"))
        assertEquals(AppLanguage.ZH_TW, AppLanguage.fromTag("zh-TW"))
        assertEquals(AppLanguage.ZH_TW, AppLanguage.fromTag("zh-HK"))
        assertEquals(AppLanguage.EN, AppLanguage.fromTag("en"))
        assertEquals(AppLanguage.EN, AppLanguage.fromTag("en-US"))
        assertEquals(AppLanguage.JA, AppLanguage.fromTag("ja"))
        assertEquals(AppLanguage.ES, AppLanguage.fromTag("es-MX"))
        assertEquals(AppLanguage.FR, AppLanguage.fromTag("fr-CA"))
    }

    @Test
    fun `system language resolves OS locales with English fallback`() {
        assertEquals(EffectiveLanguage.ZH_CN, AppLanguage.SYSTEM.resolveEffective(Locale.SIMPLIFIED_CHINESE))
        assertEquals(EffectiveLanguage.ZH_TW, AppLanguage.SYSTEM.resolveEffective(Locale.TRADITIONAL_CHINESE))
        assertEquals(EffectiveLanguage.ZH_TW, AppLanguage.SYSTEM.resolveEffective(Locale("zh", "HK")))
        assertEquals(EffectiveLanguage.EN, AppLanguage.SYSTEM.resolveEffective(Locale.US))
        assertEquals(EffectiveLanguage.JA, AppLanguage.SYSTEM.resolveEffective(Locale.JAPAN))
        assertEquals(EffectiveLanguage.ES, AppLanguage.SYSTEM.resolveEffective(Locale("es", "ES")))
        assertEquals(EffectiveLanguage.FR, AppLanguage.SYSTEM.resolveEffective(Locale.FRANCE))
        assertEquals(EffectiveLanguage.EN, AppLanguage.SYSTEM.resolveEffective(Locale.GERMAN))
    }

    @Test
    fun `tr and AI prompts switch dynamically with AppLocale`() {
        val cases = listOf(
            AppLanguage.ZH_CN to "你好",
            AppLanguage.ZH_TW to "哈囉",
            AppLanguage.EN to "Hello",
            AppLanguage.JA to "こんにちは",
            AppLanguage.ES to "Hola",
            AppLanguage.FR to "Bonjour"
        )
        for ((lang, expected) in cases) {
            AppLocale.setTestOverride(lang)
            assertEquals(expected, tr("你好", "哈囉", "Hello", "こんにちは", "Hola", "Bonjour"))
            assertTrue(
                "Prompt should specify ${AppLocale.effective.aiInstructionName}",
                Prompts.FOOD_ANALYSIS_SYSTEM.contains(AppLocale.effective.aiInstructionName)
            )
        }
    }

    @Test
    fun `PortionUnit supports localized display and multilingual aliases`() {
        assertEquals(PortionConverter.PortionUnit.SERVING, PortionConverter.PortionUnit.fromString("serving"))
        assertEquals(PortionConverter.PortionUnit.SERVING, PortionConverter.PortionUnit.fromString("portion"))
        assertEquals(PortionConverter.PortionUnit.SERVING, PortionConverter.PortionUnit.fromString("ración"))
        assertEquals(PortionConverter.PortionUnit.SERVING, PortionConverter.PortionUnit.fromString("一人前"))
        assertEquals(PortionConverter.PortionUnit.BOWL, PortionConverter.PortionUnit.fromString("bol"))
        assertEquals(PortionConverter.PortionUnit.CUP, PortionConverter.PortionUnit.fromString("tasse"))

        AppLocale.setTestOverride(AppLanguage.EN)
        assertEquals("serving", PortionConverter.PortionUnit.SERVING.localizedDisplay())
        AppLocale.setTestOverride(AppLanguage.JA)
        assertEquals("人前", PortionConverter.PortionUnit.SERVING.localizedDisplay())
        AppLocale.setTestOverride(AppLanguage.FR)
        assertEquals("portion", PortionConverter.PortionUnit.SERVING.localizedDisplay())
    }

    @Test
    fun `I18nFormats produces non-blank localized dates across all 6 languages`() {
        val date = LocalDate.of(2026, 12, 7)
        val ym = YearMonth.of(2026, 12)
        for (lang in EffectiveLanguage.entries) {
            assertTrue(I18nFormats.shortDate(date, lang).isNotBlank())
            assertTrue(I18nFormats.monthDay(date, lang).isNotBlank())
            assertTrue(I18nFormats.yearMonth(ym, lang).isNotBlank())
            assertTrue(I18nFormats.todayLabel(lang).isNotBlank())
        }
    }
}
