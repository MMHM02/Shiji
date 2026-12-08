package com.shiji.core.common.i18n

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.core.os.ConfigurationCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

enum class EffectiveLanguage(
    val tag: String,
    val javaLocale: Locale,
    val nativeName: String,
    val aiInstructionName: String
) {
    ZH_CN("zh-Hans", Locale.SIMPLIFIED_CHINESE, "简体中文", "Simplified Chinese (简体中文)"),
    ZH_TW("zh-Hant", Locale.TRADITIONAL_CHINESE, "繁體中文", "Traditional Chinese (繁體中文)"),
    EN("en", Locale.ENGLISH, "English", "English"),
    JA("ja", Locale.JAPANESE, "日本語", "Japanese (日本語)"),
    ES("es", Locale.forLanguageTag("es"), "Español", "Spanish (Español)"),
    FR("fr", Locale.FRENCH, "Français", "French (Français)");

    companion object {
        fun fromSystemLocale(locale: Locale?): EffectiveLanguage {
            val target = locale ?: Locale.getDefault()
            val lang = target.language.lowercase(Locale.ROOT)
            val script = target.script
            val country = target.country.uppercase(Locale.ROOT)
            return when (lang) {
                "zh" -> if (script.equals("Hant", ignoreCase = true) || country in setOf("TW", "HK", "MO")) {
                    ZH_TW
                } else {
                    ZH_CN
                }
                "ja" -> JA
                "es" -> ES
                "fr" -> FR
                else -> EN
            }
        }
    }
}

enum class AppLanguage(
    val tag: String,
    val bcp47: String,
    val nativeName: String
) {
    SYSTEM("system", "", "跟随系统"),
    ZH_CN("zh-Hans", "zh-CN", "简体中文"),
    ZH_TW("zh-Hant", "zh-TW", "繁體中文"),
    EN("en", "en", "English"),
    JA("ja", "ja", "日本語"),
    ES("es", "es", "Español"),
    FR("fr", "fr", "Français");

    fun resolveEffective(systemLocale: Locale): EffectiveLanguage = when (this) {
        SYSTEM -> EffectiveLanguage.fromSystemLocale(systemLocale)
        ZH_CN -> EffectiveLanguage.ZH_CN
        ZH_TW -> EffectiveLanguage.ZH_TW
        EN -> EffectiveLanguage.EN
        JA -> EffectiveLanguage.JA
        ES -> EffectiveLanguage.ES
        FR -> EffectiveLanguage.FR
    }

    fun localizedLabel(inLang: EffectiveLanguage = AppLocale.effective): String = when (this) {
        SYSTEM -> tr(
            "跟随系统",
            "跟隨系統",
            "Follow system",
            "システム設定に従う",
            "Según el sistema",
            "Selon le système",
            inLang
        )
        ZH_CN -> "简体中文"
        ZH_TW -> "繁體中文"
        EN -> "English"
        JA -> "日本語"
        ES -> "Español"
        FR -> "Français"
    }

    fun localizedSecondary(inLang: EffectiveLanguage = AppLocale.effective, systemLocale: Locale = AppLocale.systemLocale): String = when (this) {
        SYSTEM -> EffectiveLanguage.fromSystemLocale(systemLocale).nativeName
        ZH_CN -> tr("简体中文", "簡體中文", "Simplified Chinese", "簡体字中国語", "Chino simplificado", "Chinois simplifié", inLang)
        ZH_TW -> tr("繁体中文", "繁體中文", "Traditional Chinese", "繁体字中国語", "Chino tradicional", "Chinois traditionnel", inLang)
        EN -> tr("英语", "英語", "English", "英語", "Inglés", "Anglais", inLang)
        JA -> tr("日语", "日語", "Japanese", "日本語", "Japonés", "Japonais", inLang)
        ES -> tr("西班牙语", "西班牙語", "Spanish", "スペイン語", "Español", "Espagnol", inLang)
        FR -> tr("法语", "法語", "French", "フランス語", "Francés", "Français", inLang)
    }

    companion object {
        fun fromTag(tag: String?): AppLanguage {
            val raw = tag?.trim().orEmpty()
            if (raw.isEmpty() || raw.equals("system", ignoreCase = true)) return SYSTEM
            val lower = raw.lowercase(Locale.ROOT)
            return when {
                lower == "zh-hans" || lower == "zh-cn" || lower == "zh_cn" || lower == "zh" -> ZH_CN
                lower == "zh-hant" || lower == "zh-tw" || lower == "zh_tw" || lower == "zh-hk" || lower == "zh-mo" -> ZH_TW
                lower.startsWith("en") -> EN
                lower.startsWith("ja") -> JA
                lower.startsWith("es") -> ES
                lower.startsWith("fr") -> FR
                else -> EN
            }
        }
    }
}

object AppLocale {
    private const val PREFS_NAME = "shiji_locale_prefs"
    private const val KEY_LANGUAGE = "app_language"

    private val _language = MutableStateFlow(AppLanguage.ZH_CN)
    val languageFlow: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _effective = MutableStateFlow(EffectiveLanguage.ZH_CN)
    val effectiveFlow: StateFlow<EffectiveLanguage> = _effective.asStateFlow()

    @Volatile
    private var testOverride: AppLanguage? = null

    @Volatile
    private var lastSystemLocale: Locale = Locale.SIMPLIFIED_CHINESE

    @Volatile
    private var persistedLanguage: AppLanguage = AppLanguage.SYSTEM

    @Volatile
    var onLocaleChanged: ((AppLanguage, EffectiveLanguage) -> Unit)? = null

    val language: AppLanguage
        get() = testOverride ?: _language.value

    val effective: EffectiveLanguage
        get() = _effective.value

    val systemLocale: Locale
        get() = lastSystemLocale

    fun init(context: Context) {
        val sys = readTrueSystemLocale(context)
        lastSystemLocale = sys
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_LANGUAGE, null)
        val resolved = when {
            saved != null -> AppLanguage.fromTag(saved)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
                if (locales != null && !locales.isEmpty) {
                    AppLanguage.fromTag(locales[0]?.toLanguageTag())
                } else {
                    AppLanguage.SYSTEM
                }
            }
            else -> AppLanguage.SYSTEM
        }
        persistedLanguage = resolved
        applyInternal(resolved, sys)
    }

    fun setLanguage(context: Context, language: AppLanguage) {
        val sys = readTrueSystemLocale(context)
        lastSystemLocale = sys
        persistedLanguage = language
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, language.tag)
            .apply()
        applyInternal(language, sys)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val manager = context.getSystemService(LocaleManager::class.java)
                val desired = if (language == AppLanguage.SYSTEM) {
                    LocaleList.getEmptyLocaleList()
                } else {
                    LocaleList.forLanguageTags(language.bcp47)
                }
                if (manager != null && manager.applicationLocales != desired) {
                    manager.applicationLocales = desired
                }
            }
        }
    }

    fun syncFromStoredPreference(context: Context, tag: String?) {
        val resolved = AppLanguage.fromTag(tag)
        if (resolved != _language.value) {
            setLanguage(context, resolved)
        }
    }

    fun onConfigurationChanged(context: Context, config: Configuration) {
        val sys = readTrueSystemLocale(config)
        lastSystemLocale = sys
        if (testOverride == null) {
            if (_language.value == AppLanguage.SYSTEM) {
                applyInternal(AppLanguage.SYSTEM, sys)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val manager = context.getSystemService(LocaleManager::class.java)
                val appLocales = manager?.applicationLocales
                val external = if (appLocales == null || appLocales.isEmpty) {
                    null
                } else {
                    AppLanguage.fromTag(appLocales[0]?.toLanguageTag())
                }
                if (external != null && external != _language.value) {
                    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .putString(KEY_LANGUAGE, external.tag)
                        .apply()
                    persistedLanguage = external
                    applyInternal(external, sys)
                }
            }
        }
    }

    fun setTestOverride(language: AppLanguage?, systemLocale: Locale = Locale.SIMPLIFIED_CHINESE) {
        testOverride = language
        lastSystemLocale = systemLocale
        applyInternal(language ?: persistedLanguage, systemLocale)
    }

    private fun applyInternal(target: AppLanguage, systemLocale: Locale) {
        val active = testOverride ?: target
        _language.value = active
        val resolved = active.resolveEffective(systemLocale)
        _effective.value = resolved
        if (testOverride == null) {
            runCatching { Locale.setDefault(resolved.javaLocale) }
        }
        onLocaleChanged?.invoke(active, resolved)
    }

    private fun readTrueSystemLocale(context: Context): Locale =
        readTrueSystemLocale(Resources.getSystem().configuration)
            .takeIf { it.language.isNotBlank() }
            ?: ConfigurationCompat.getLocales(context.resources.configuration)[0]
            ?: Locale.getDefault()

    private fun readTrueSystemLocale(config: Configuration): Locale =
        ConfigurationCompat.getLocales(Resources.getSystem().configuration)[0]
            ?: ConfigurationCompat.getLocales(config)[0]
            ?: Locale.getDefault()
}

data class LocalizedText(
    val zh: String,
    val tw: String,
    val en: String,
    val ja: String,
    val es: String,
    val fr: String
) {
    fun resolve(lang: EffectiveLanguage = AppLocale.effective): String = when (lang) {
        EffectiveLanguage.ZH_CN -> zh
        EffectiveLanguage.ZH_TW -> tw
        EffectiveLanguage.EN -> en
        EffectiveLanguage.JA -> ja
        EffectiveLanguage.ES -> es
        EffectiveLanguage.FR -> fr
    }

    override fun toString(): String = resolve()
}

fun tr(
    zh: String,
    tw: String,
    en: String,
    ja: String,
    es: String,
    fr: String,
    lang: EffectiveLanguage = AppLocale.effective
): String = when (lang) {
    EffectiveLanguage.ZH_CN -> zh
    EffectiveLanguage.ZH_TW -> tw
    EffectiveLanguage.EN -> en
    EffectiveLanguage.JA -> ja
    EffectiveLanguage.ES -> es
    EffectiveLanguage.FR -> fr
}

object I18nFormats {
    fun shortMonthDay(date: LocalDate, lang: EffectiveLanguage = AppLocale.effective): String = when (lang) {
        EffectiveLanguage.ZH_CN, EffectiveLanguage.ZH_TW, EffectiveLanguage.JA ->
            date.format(DateTimeFormatter.ofPattern("M/d", lang.javaLocale))
        EffectiveLanguage.EN ->
            date.format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH))
        EffectiveLanguage.ES, EffectiveLanguage.FR ->
            date.format(DateTimeFormatter.ofPattern("d MMM", lang.javaLocale))
    }

    fun readableMonthDay(date: LocalDate, lang: EffectiveLanguage = AppLocale.effective): String = when (lang) {
        EffectiveLanguage.ZH_CN, EffectiveLanguage.ZH_TW, EffectiveLanguage.JA ->
            date.format(DateTimeFormatter.ofPattern("M月d日", lang.javaLocale))
        EffectiveLanguage.EN ->
            date.format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH))
        EffectiveLanguage.ES ->
            date.format(DateTimeFormatter.ofPattern("d 'de' MMM", lang.javaLocale))
        EffectiveLanguage.FR ->
            date.format(DateTimeFormatter.ofPattern("d MMM", lang.javaLocale))
    }

    fun yearMonth(ym: YearMonth, lang: EffectiveLanguage = AppLocale.effective): String = when (lang) {
        EffectiveLanguage.ZH_CN, EffectiveLanguage.ZH_TW, EffectiveLanguage.JA ->
            ym.format(DateTimeFormatter.ofPattern("yyyy年M月", lang.javaLocale))
        EffectiveLanguage.EN, EffectiveLanguage.ES, EffectiveLanguage.FR ->
            ym.format(DateTimeFormatter.ofPattern("MMM yyyy", lang.javaLocale))
    }

    fun fullDate(date: LocalDate, lang: EffectiveLanguage = AppLocale.effective): String = when (lang) {
        EffectiveLanguage.ZH_CN, EffectiveLanguage.ZH_TW, EffectiveLanguage.JA ->
            date.format(DateTimeFormatter.ofPattern("yyyy年M月d日", lang.javaLocale))
        EffectiveLanguage.EN ->
            date.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH))
        EffectiveLanguage.ES ->
            date.format(DateTimeFormatter.ofPattern("d 'de' MMM, yyyy", lang.javaLocale))
        EffectiveLanguage.FR ->
            date.format(DateTimeFormatter.ofPattern("d MMM yyyy", lang.javaLocale))
    }

    fun monthDay(date: LocalDate, lang: EffectiveLanguage = AppLocale.effective): String =
        readableMonthDay(date, lang)

    fun shortDate(date: LocalDate, lang: EffectiveLanguage = AppLocale.effective): String =
        fullDate(date, lang)

    fun dateTimeShort(time: LocalDateTime, lang: EffectiveLanguage = AppLocale.effective): String =
        "${shortMonthDay(time.toLocalDate(), lang)} ${time.format(DateTimeFormatter.ofPattern("HH:mm"))}"

    fun weekdayShort(dayOfWeek: DayOfWeek, lang: EffectiveLanguage = AppLocale.effective): String = when (lang) {
        EffectiveLanguage.ZH_CN -> when (dayOfWeek) {
            DayOfWeek.MONDAY -> "周一"; DayOfWeek.TUESDAY -> "周二"; DayOfWeek.WEDNESDAY -> "周三"
            DayOfWeek.THURSDAY -> "周四"; DayOfWeek.FRIDAY -> "周五"; DayOfWeek.SATURDAY -> "周六"
            DayOfWeek.SUNDAY -> "周日"
        }
        EffectiveLanguage.ZH_TW -> when (dayOfWeek) {
            DayOfWeek.MONDAY -> "週一"; DayOfWeek.TUESDAY -> "週二"; DayOfWeek.WEDNESDAY -> "週三"
            DayOfWeek.THURSDAY -> "週四"; DayOfWeek.FRIDAY -> "週五"; DayOfWeek.SATURDAY -> "週六"
            DayOfWeek.SUNDAY -> "週日"
        }
        EffectiveLanguage.JA -> dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.JAPANESE)
        EffectiveLanguage.EN, EffectiveLanguage.ES, EffectiveLanguage.FR ->
            dayOfWeek.getDisplayName(TextStyle.SHORT, lang.javaLocale)
    }

    fun todayLabel(lang: EffectiveLanguage = AppLocale.effective): String =
        tr("今天", "今天", "Today", "今日", "Hoy", "Aujourd'hui", lang)

    fun yesterdayLabel(lang: EffectiveLanguage = AppLocale.effective): String =
        tr("昨天", "昨天", "Yesterday", "昨日", "Ayer", "Hier", lang)

    fun dayBeforeYesterdayLabel(lang: EffectiveLanguage = AppLocale.effective): String =
        tr("前天", "前天", "2 days ago", "一昨日", "Anteayer", "Avant-hier", lang)
}
