package com.shiji.app.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.shiji.app.R
import com.shiji.core.common.i18n.tr

internal enum class LauncherColor(val label: String, val icon: Int, private val alias: String) {
    Original("经典", R.mipmap.ic_launcher, "LauncherOriginal"),
    Lemon("柠檬黄", R.mipmap.ic_launcher_lemon, "LauncherLemon"),
    Ocean("海盐蓝", R.mipmap.ic_launcher_ocean, "LauncherOcean"),
    Berry("莓果紫", R.mipmap.ic_launcher_berry, "LauncherBerry"),
    Dawn("晨曦", R.mipmap.ic_launcher_dawn_sky, "LauncherDawnSky");

    fun localizedLabel(): String = when (this) {
        Original -> tr("经典", "經典", "Classic", "クラシック", "Clásico", "Classique")
        Lemon -> tr("柠檬黄", "檸檬黃", "Lemon", "レモン", "Limón", "Citron")
        Ocean -> tr("海盐蓝", "海鹽藍", "Ocean", "オーシャン", "Océano", "Océan")
        Berry -> tr("莓果紫", "莓果紫", "Berry", "ベリー", "Baya", "Baie")
        Dawn -> tr("晨曦", "晨曦", "Dawn", "ドーン", "Alba", "Aurore")
    }

    internal fun className(): String = "com.shiji.app.$alias"

    private fun component(context: Context) = ComponentName(context, className())

    fun apply(context: Context) {
        val manager = context.packageManager
        val targetComponents = (listOf(this) + entries.filter { it != this })
            .map { color -> color.component(context) to (color == this) } +
            (legacyDawnComponent(context) to false)
        val changes = targetComponents.mapNotNull { (component, enable) ->
            val state = if (enable) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            val current = manager.getComponentEnabledSetting(component)
            if (current == state) null else component to state
        }
        if (Build.VERSION.SDK_INT >= 33 && changes.isNotEmpty()) {
            manager.setComponentEnabledSettings(changes.map { (component, state) ->
                PackageManager.ComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
            })
        } else {
            changes.forEach { (component, state) ->
                manager.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
            }
        }
        runCatching { updatePinnedLauncherIcon(context, this) }
    }

    companion object {
        private fun legacyDawnComponent(context: Context): ComponentName =
            ComponentName(context, "com.shiji.app.LauncherDawn")

        fun active(context: Context): LauncherColor? {
            val manager = context.packageManager
            return entries.firstOrNull { color ->
                val state = manager.getComponentEnabledSetting(ComponentName(context, color.className()))
                state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                    (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && color == Original) ||
                    (color == Dawn && manager.getComponentEnabledSetting(legacyDawnComponent(context)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
            }
        }

        fun syncOnAppStart(context: Context) {
            val manager = context.packageManager
            val legacyEnabled =
                manager.getComponentEnabledSetting(legacyDawnComponent(context)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            if (legacyEnabled) {
                Dawn.apply(context)
                return
            }
            active(context)?.let { current ->
                runCatching { updatePinnedLauncherIcon(context, current) }
            }
        }
    }
}

internal enum class MetricColor(val label: String, val suggestedHex: String) {
    Calories("热量环", "#2C8B52"),
    Water("水量", "#458BD2"),
    Exercise("运动", "#D86820"),
    Protein("蛋白质", "#BC5270"),
    Carbs("碳水", "#6C60BD"),
    Fat("脂肪", "#C58221");

    fun localizedLabel(): String = when (this) {
        Calories -> tr("热量环", "熱量環", "Calories", "カロリー", "Calorías", "Calories")
        Water -> tr("水量", "水量", "Water", "水分", "Agua", "Eau")
        Exercise -> tr("运动", "運動", "Activity", "運動", "Ejercicio", "Activité")
        Protein -> tr("蛋白质", "蛋白質", "Protein", "たんぱく質", "Proteína", "Protéines")
        Carbs -> tr("碳水", "碳水", "Carbs", "炭水化物", "Carbos", "Glucides")
        Fat -> tr("脂肪", "脂肪", "Fat", "脂質", "Grasas", "Lipides")
    }

    fun resolve(saved: Map<MetricColor, String>, dark: Boolean, theme: ThemeAccent? = null): androidx.compose.ui.graphics.Color? {
        val hex = saved[this] ?: if (theme == ThemeAccent.TransFlag) when (this) {
            Calories -> "#C95482"
            Water -> "#278DB6"
            Exercise -> "#7755A4"
            Protein -> "#A04966"
            Carbs -> "#3E79A5"
            Fat -> "#86598D"
        } else null
        return hex?.let(ThemeAccent::custom)?.let { if (dark) it.dark else it.light }
    }
}
