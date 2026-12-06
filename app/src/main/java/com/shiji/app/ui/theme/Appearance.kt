package com.shiji.app.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.shiji.app.R

internal enum class LauncherColor(val label: String, val icon: Int, private val alias: String) {
    Original("经典", R.mipmap.ic_launcher, "LauncherOriginal"),
    Lemon("柠檬黄", R.mipmap.ic_launcher_lemon, "LauncherLemon"),
    Ocean("海盐蓝", R.mipmap.ic_launcher_ocean, "LauncherOcean"),
    Berry("莓果紫", R.mipmap.ic_launcher_berry, "LauncherBerry"),
    Dawn("晨曦", R.mipmap.ic_launcher_dawn, "LauncherDawn");

    private fun component(context: Context) = ComponentName(context, "com.shiji.app.$alias")

    fun apply(context: Context) {
        val manager = context.packageManager
        val changes = (listOf(this) + entries.filter { it != this }).mapNotNull { color ->
            val component = color.component(context)
            val state = if (color == this) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            val current = manager.getComponentEnabledSetting(component)
            val alreadySetByDefault = current == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT &&
                ((color == Original) == (color == this))
            if (current == state || alreadySetByDefault) null else component to state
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
    }
}

internal enum class MetricColor(val label: String, val suggestedHex: String) {
    Calories("热量环", "#2C8B52"),
    Water("水量", "#458BD2"),
    Exercise("运动", "#D86820"),
    Protein("蛋白质", "#BC5270"),
    Carbs("碳水", "#6C60BD"),
    Fat("脂肪", "#C58221");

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
