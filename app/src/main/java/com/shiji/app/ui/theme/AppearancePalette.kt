package com.shiji.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.shiji.core.common.i18n.tr

internal enum class AppearanceTone(val label: String, val suggestedHex: String) {
    Secondary("辅助色", "#F5A9B8"),
    Tertiary("点缀色", "#BD98C6"),
    Background("页面底色", "#DCEFFF"),
    Surface("卡片底色", "#FAE3EE"),
    Navigation("导航高亮", "#5BCEFA");

    fun localizedLabel(): String = when (this) {
        Secondary -> tr("辅助色", "輔助色", "Secondary", "サブカラー", "Secundario", "Secondaire")
        Tertiary -> tr("点缀色", "點綴色", "Tertiary", "アクセント", "Terciario", "Tertiaire")
        Background -> tr("页面底色", "頁面底色", "Background", "背景色", "Fondo", "Arrière-plan")
        Surface -> tr("卡片底色", "卡片底色", "Surface", "カード背景", "Tarjeta", "Surface")
        Navigation -> tr("导航高亮", "導覽高亮", "Nav Tint", "ナビ強調", "Navegación", "Navigation")
    }
}

internal val LocalNavigationColor = staticCompositionLocalOf<Color?> { null }
internal val LocalThemeAccent = staticCompositionLocalOf<ThemeAccent?> { null }

internal val transFlagSwatches = listOf(
    Color(0xFF5BCEFA), Color(0xFFF5A9B8), Color.White, Color(0xFFF5A9B8), Color(0xFF5BCEFA)
)

internal fun applyAppearanceTones(
    scheme: ColorScheme, saved: Map<AppearanceTone, String>, dark: Boolean
): ColorScheme = saved.entries.fold(scheme) { colors, (role, hex) ->
    ThemeAccent.custom(hex)?.let { colors.withAccentRole(role, it, dark) } ?: colors
}

internal fun ColorScheme.withAccentRole(role: AppearanceTone, accent: ThemeAccent, dark: Boolean): ColorScheme {
    val ink = if (dark) accent.dark else accent.light
    val tint = if (dark) accent.darkTint else accent.tint
    val onInk = if (ink.luminance() > .179f) Color.Black else Color.White
    return when (role) {
        AppearanceTone.Secondary -> copy(secondary = ink, onSecondary = onInk,
            secondaryContainer = tint, onSecondaryContainer = ink)
        AppearanceTone.Tertiary -> copy(tertiary = ink, onTertiary = onInk,
            tertiaryContainer = tint, onTertiaryContainer = ink)
        AppearanceTone.Background -> copy(background = lerp(background, tint, .78f))
        AppearanceTone.Surface -> copy(
            surface = lerp(surface, tint, .74f),
            surfaceVariant = lerp(surfaceVariant, tint, .60f),
            surfaceContainerLowest = lerp(surfaceContainerLowest, tint, .47f),
            surfaceContainerLow = lerp(surfaceContainerLow, tint, .58f),
            surfaceContainer = lerp(surfaceContainer, tint, .65f),
            surfaceContainerHigh = lerp(surfaceContainerHigh, tint, .65f),
            surfaceContainerHighest = lerp(surfaceContainerHighest, tint, .65f)
        )
        AppearanceTone.Navigation -> this
    }
}
