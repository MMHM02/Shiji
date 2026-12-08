package com.shiji.app.ui.theme

import android.app.Activity
import android.graphics.drawable.ColorDrawable
import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.ripple
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import java.util.Locale
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.shiji.app.ui.i18n.ComposeLocaleState
import com.shiji.app.ui.i18n.LocalAppLanguage
import com.shiji.core.common.i18n.tr

private val LightColorScheme = lightColorScheme(
    primary = BrandGreen,
    onPrimary = OnBrandGreen,
    primaryContainer = BrandGreenLight,
    onPrimaryContainer = BrandGreenDark,
    secondary = Calories,
    tertiary = Fat,
    background = LightBackground,
    onBackground = LightOnBackground,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFBFBFB),
    surfaceContainer = Color(0xFFF5F5F5),
    surfaceContainerHigh = Color(0xFFF2F2F2),
    surfaceContainerHighest = Color(0xFFEEEEEE),
    secondaryContainer = Color(0xFFE7F1E9),
    onSecondaryContainer = Color(0xFF245638),
    tertiaryContainer = Color(0xFFF0F0F0),
    onTertiaryContainer = Color(0xFF292929),
    outlineVariant = Color(0xFFDADADA),
    surfaceTint = LightSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = Error,
    onError = Color(0xFFFFFFFF)
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkBrandGreen,
    onPrimary = Color(0xFF1C1B1F),
    primaryContainer = DarkBrandGreenLight,
    onPrimaryContainer = DarkBrandGreenDark,
    secondary = Calories,
    tertiary = Fat,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surfaceContainerLowest = Color(0xFF101010),
    surfaceContainerLow = Color(0xFF1B1B1B),
    surfaceContainer = Color(0xFF222222),
    surfaceContainerHigh = Color(0xFF282828),
    surfaceContainerHighest = Color(0xFF303030),
    secondaryContainer = Color(0xFF28432E),
    onSecondaryContainer = Color(0xFFCDEACF),
    tertiaryContainer = Color(0xFF2B2B2B),
    onTertiaryContainer = Color(0xFFE5E5E5),
    outlineVariant = Color(0xFF494949),
    surfaceTint = DarkSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = Error,
    onError = Color(0xFFFFFFFF)
)

internal fun baseShiJiColors(dark: Boolean) = if (dark) DarkColorScheme else LightColorScheme

internal class ThemeAccent private constructor(
    val name: String, val label: String, val light: Color, val dark: Color,
    val tint: Color, val darkTint: Color
) {
    companion object {
        val Lemon = ThemeAccent("Lemon", "柠檬黄", Color(0xFF665400), Color(0xFFF6DB73), Color(0xFFFFE997), Color(0xFF4D3E00))
        val TransFlag = ThemeAccent("TransFlag", "晨曦", Color(0xFF215773), Color(0xFF9BE3FD),
            Color(0xFFD9F3FF), Color(0xFF254455))
        val presets = listOf(
            ThemeAccent("Green", "食记绿", Color(0xFF246B40), Color(0xFF9ADDAB), Color(0xFFD5F2DC), Color(0xFF214C32)),
            Lemon,
            ThemeAccent("Ocean", "海盐蓝", Color(0xFF245F8B), Color(0xFF9ECCF5), Color(0xFFD5EAFF), Color(0xFF1B4663)),
            ThemeAccent("Berry", "莓果紫", Color(0xFF724B85), Color(0xFFE5BAF4), Color(0xFFF4D9FD), Color(0xFF50325F)),
            TransFlag
        )

        fun fromStored(value: String?): ThemeAccent? =
            presets.find { it.name == value } ?: value?.let(::custom)

        fun custom(input: String): ThemeAccent? {
            if (input.length != 7 || input[0] != '#' || input.drop(1).any { it !in "0123456789ABCDEFabcdef" }) return null
            val rgb = input.drop(1).toInt(16)
            val color = Color(0xFF000000 or rgb.toLong())
            val tint = lerp(Color.White, color, .18f)
            val darkTint = lerp(DarkSurface, color, .24f)
            return ThemeAccent(String.format(Locale.ROOT, "#%06X", rgb), "自定义",
                color.withContrast(tint, Color.Black), color.withContrast(darkTint, Color.White), tint, darkTint)
        }

        private fun Color.withContrast(surface: Color, endpoint: Color): Color {
            val surfaceLuminance = surface.luminance()
            fun isReadable(color: Color): Boolean {
                val l = color.luminance()
                return (maxOf(l, surfaceLuminance) + .05f) / (minOf(l, surfaceLuminance) + .05f) >= 4.5f &&
                    if (endpoint == Color.Black) l <= .1833f else l >= .203f
            }
            if (isReadable(this)) return this
            var lower = 0f
            var upper = 1f
            repeat(12) {
                val middle = (lower + upper) / 2
                if (isReadable(lerp(this, endpoint, middle))) upper = middle else lower = middle
            }
            return lerp(this, endpoint, upper)
        }
    }

    fun localizedLabel(): String = when (name) {
        "Green" -> tr("食记绿", "食記綠", "Forest Green", "フォレストグリーン", "Verde bosque", "Vert forêt")
        "Lemon" -> tr("柠檬黄", "檸檬黃", "Lemon Gold", "レモンゴールド", "Amarillo limón", "Jaune citron")
        "Ocean" -> tr("海盐蓝", "海鹽藍", "Ocean Blue", "オーシャンブルー", "Azul océano", "Bleu océan")
        "Berry" -> tr("莓果紫", "莓果紫", "Berry Plum", "ベリープラム", "Morado baya", "Prune baie")
        "TransFlag" -> tr("晨曦", "晨曦", "Dawn Sky", "ドーン", "Alba", "Aurore")
        else -> tr("自定义", "自訂", "Custom", "カスタム", "Personalizado", "Personnalisé")
    }

    fun applyTo(scheme: ColorScheme, darkMode: Boolean): ColorScheme {
        val primary = if (darkMode) dark else light
        val applied = scheme.copy(
            primary = primary,
            onPrimary = if (primary.luminance() > .179f) Color.Black else Color.White,
            primaryContainer = if (darkMode) darkTint else tint,
            onPrimaryContainer = if (darkMode) dark else light,
            secondaryContainer = if (darkMode) darkTint else tint,
            onSecondaryContainer = if (darkMode) dark else light,
            inversePrimary = if (darkMode) light else dark,
            surfaceTint = if (darkMode) dark else light
        )
        if (this != TransFlag) return applied
        val pink = checkNotNull(custom("#F5A9B8"))
        val lavender = checkNotNull(custom("#BD98C6"))
        return applied.withAccentRole(AppearanceTone.Secondary, pink, darkMode)
            .withAccentRole(AppearanceTone.Tertiary, lavender, darkMode)
            .copy(
                background = if (darkMode) Color(0xFF151B25) else Color(0xFFFFF9FC),
                surface = if (darkMode) Color(0xFF1D2330) else Color(0xFFFFFCFE),
                surfaceVariant = if (darkMode) Color(0xFF343044) else Color(0xFFF2E7F4),
                surfaceContainerLowest = if (darkMode) Color(0xFF101620) else Color.White,
                surfaceContainerLow = if (darkMode) Color(0xFF202735) else Color(0xFFF7F6FF),
                surfaceContainer = if (darkMode) Color(0xFF272E3E) else Color(0xFFF3EFF9),
                surfaceContainerHigh = if (darkMode) Color(0xFF2F3849) else Color(0xFFF0E8F4),
                surfaceContainerHighest = if (darkMode) Color(0xFF394355) else Color(0xFFECE3F2)
            )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShiJiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accent: ThemeAccent? = null,
    customTones: Map<AppearanceTone, String> = emptyMap(),
    content: @Composable () -> Unit
) {
    val base = baseShiJiColors(darkTheme)
    val colorScheme = remember(accent, customTones, darkTheme) {
        applyAppearanceTones(accent?.applyTo(base, darkTheme) ?: base, customTones, darkTheme)
    }
    val navigationColor = remember(customTones[AppearanceTone.Navigation], darkTheme) {
        customTones[AppearanceTone.Navigation]?.let(ThemeAccent::custom)?.let { if (darkTheme) it.dark else it.light }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val backgroundArgb = colorScheme.background.toArgb()
            window.setBackgroundDrawable(ColorDrawable(backgroundArgb))
            window.statusBarColor = backgroundArgb
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ShiJiTypography,
        shapes = ShiJiShapes
    ) {
        CompositionLocalProvider(
            LocalAppLanguage provides ComposeLocaleState.effective,
            LocalNavigationColor provides navigationColor,
            LocalThemeAccent provides accent,
            LocalIndication provides ripple(),
            LocalRippleConfiguration provides RippleConfiguration(
                rippleAlpha = RippleAlpha(draggedAlpha = .20f, focusedAlpha = .18f,
                    hoveredAlpha = .10f, pressedAlpha = .28f)
            ),
            content = content
        )
    }
}
