package com.shiji.app.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Icon
import android.os.Build
import androidx.core.graphics.drawable.toBitmap
import com.shiji.app.MainActivity
import com.shiji.app.R

internal enum class CustomIconPinResult {
    REQUESTED,
    UPDATED,
    UNSUPPORTED
}

private const val PRESET_SHORTCUT_ID = "shiji-colored-icon"
private const val CUSTOM_SHORTCUT_ID = "shiji-custom-icon"

internal fun customLauncherArtwork(context: Context, hex: String): Bitmap {
    val size = 432
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val color = Color.parseColor(hex)
    canvas.drawColor(color)
    val lightBackground = (.2126 * Color.red(color) + .7152 * Color.green(color) + .0722 * Color.blue(color)) > 170
    checkNotNull(context.getDrawable(R.drawable.ic_launcher_color_foreground)).mutate().apply {
        if (lightBackground) setTint(0xFF17251B.toInt()) else setTintList(null)
        setBounds(0, 0, bitmap.width, bitmap.height)
        draw(canvas)
    }
    return bitmap
}

internal fun hasPinnedCustomLauncherIcon(context: Context): Boolean {
    val manager = context.getSystemService(ShortcutManager::class.java) ?: return false
    val active = activeLauncherComponent(context)
    return manager.pinnedShortcuts.any {
        it.id.startsWith(CUSTOM_SHORTCUT_ID) && it.isEnabled && (active == null || it.activity == active)
    }
}

internal fun pinCustomLauncherIcon(
    context: Context,
    hex: String,
    forceNewPin: Boolean = false
): CustomIconPinResult {
    val manager = context.getSystemService(ShortcutManager::class.java) ?: return CustomIconPinResult.UNSUPPORTED
    val active = activeLauncherComponent(context)
    val icon = Icon.createWithAdaptiveBitmap(customLauncherArtwork(context, hex))
    val activePinned = manager.pinnedShortcuts.filter {
        it.id.startsWith(CUSTOM_SHORTCUT_ID) && it.isEnabled && (active == null || it.activity == active)
    }

    if (!forceNewPin && activePinned.isNotEmpty()) {
        val updatedList = activePinned.map { existing ->
            buildShortcutInfo(context, existing.id, icon, active)
        }
        if (manager.updateShortcuts(updatedList)) {
            return CustomIconPinResult.UPDATED
        }
    }

    if (!manager.isRequestPinShortcutSupported) return CustomIconPinResult.UNSUPPORTED

    val targetId = if (forceNewPin || manager.pinnedShortcuts.any { it.id == CUSTOM_SHORTCUT_ID }) {
        "$CUSTOM_SHORTCUT_ID-${System.currentTimeMillis()}"
    } else {
        CUSTOM_SHORTCUT_ID
    }
    val info = buildShortcutInfo(context, targetId, icon, active)
    return if (manager.requestPinShortcut(info, null)) {
        CustomIconPinResult.REQUESTED
    } else {
        CustomIconPinResult.UNSUPPORTED
    }
}

internal fun presetLauncherIcon(context: Context, color: LauncherColor): Icon {
    val drawable = checkNotNull(context.getDrawable(color.icon)).mutate()
    if (drawable is AdaptiveIconDrawable) {
        val size = 432
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.background?.apply {
            setBounds(0, 0, size, size)
            draw(canvas)
        }
        drawable.foreground?.apply {
            setBounds(0, 0, size, size)
            draw(canvas)
        }
        return Icon.createWithAdaptiveBitmap(bitmap)
    }
    return Icon.createWithBitmap(drawable.toBitmap(432, 432))
}

internal fun pinPresetLauncherIcon(
    context: Context,
    color: LauncherColor,
    forceNewPin: Boolean = false
): CustomIconPinResult {
    val manager = context.getSystemService(ShortcutManager::class.java) ?: return CustomIconPinResult.UNSUPPORTED
    val active = activeLauncherComponent(context)
    val icon = presetLauncherIcon(context, color)
    val activePinned = manager.pinnedShortcuts.filter {
        it.id.startsWith(PRESET_SHORTCUT_ID) && it.isEnabled && (active == null || it.activity == active)
    }
    if (!forceNewPin && activePinned.isNotEmpty()) {
        val updatedList = activePinned.map { existing ->
            buildShortcutInfo(context, existing.id, icon, active)
        }
        if (manager.updateShortcuts(updatedList)) {
            return CustomIconPinResult.UPDATED
        }
    }
    if (!manager.isRequestPinShortcutSupported) return CustomIconPinResult.UNSUPPORTED
    val targetId = if (forceNewPin || manager.pinnedShortcuts.any { it.id == PRESET_SHORTCUT_ID }) {
        "$PRESET_SHORTCUT_ID-${System.currentTimeMillis()}"
    } else {
        PRESET_SHORTCUT_ID
    }
    val info = buildShortcutInfo(context, targetId, icon, active)
    return if (manager.requestPinShortcut(info, null)) {
        CustomIconPinResult.REQUESTED
    } else {
        CustomIconPinResult.UNSUPPORTED
    }
}

internal fun updatePinnedLauncherIcon(context: Context, color: LauncherColor) {
    setPresetLauncherShortcut(context, presetLauncherIcon(context, color))
}

private fun buildShortcutInfo(
    context: Context,
    id: String,
    icon: Icon,
    activity: ComponentName?
): ShortcutInfo {
    val label = context.applicationInfo.loadLabel(context.packageManager)
    val launchIntent = Intent(context, MainActivity::class.java)
        .setAction(Intent.ACTION_VIEW)
        .setPackage(context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    return ShortcutInfo.Builder(context, id)
        .setShortLabel(label)
        .setLongLabel(label)
        .setIcon(icon)
        .setIntent(launchIntent)
        .apply { if (activity != null) setActivity(activity) }
        .build()
}

private fun setPresetLauncherShortcut(context: Context, icon: Icon): Boolean {
    val manager = context.getSystemService(ShortcutManager::class.java) ?: return false
    val active = activeLauncherComponent(context)
    val pinned = manager.pinnedShortcuts.filter {
        it.id.startsWith(PRESET_SHORTCUT_ID) && it.isEnabled
    }
    if (pinned.isEmpty()) return false
    return manager.updateShortcuts(pinned.map { buildShortcutInfo(context, it.id, icon, active) })
}

private fun activeLauncherComponent(context: Context): ComponentName? {
    val query = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .setPackage(context.packageName)
    val resolved = if (Build.VERSION.SDK_INT >= 33) {
        context.packageManager.queryIntentActivities(query, PackageManager.ResolveInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        context.packageManager.queryIntentActivities(query, 0)
    }
    val info = resolved.firstOrNull()?.activityInfo ?: return null
    return ComponentName(info.packageName, info.name)
}
