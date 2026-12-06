package com.shiji.app.ui.theme

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.Icon
import androidx.core.graphics.drawable.toBitmap
import com.shiji.app.MainActivity
import com.shiji.app.R

internal fun customLauncherArtwork(context: Context, hex: String): Bitmap {
    val bitmap = Bitmap.createBitmap(216, 216, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val color = Color.parseColor(hex)
    canvas.drawColor(color)
    val lightBackground = (.2126 * Color.red(color) + .7152 * Color.green(color) + .0722 * Color.blue(color)) > 170
    checkNotNull(context.getDrawable(R.drawable.ic_launcher_color_foreground)).mutate().apply {
        if (lightBackground) setTint(0xFF17251B.toInt())
        setBounds(0, 0, bitmap.width, bitmap.height)
        draw(canvas)
    }
    return bitmap
}

internal fun pinCustomLauncherIcon(context: Context, hex: String): Boolean {
    return setLauncherShortcut(context, customLauncherArtwork(context, hex), allowPin = true)
}

internal fun updatePinnedLauncherIcon(context: Context, color: LauncherColor) {
    val drawable = checkNotNull(context.getDrawable(color.icon))
    // AdaptiveIconDrawable already applies its mask, so use the rendered artwork as-is.
    val icon = Icon.createWithBitmap(drawable.toBitmap(216, 216))
    setLauncherShortcut(context, icon, allowPin = false)
}

private fun setLauncherShortcut(context: Context, bitmap: Bitmap, allowPin: Boolean): Boolean =
    setLauncherShortcut(context, Icon.createWithAdaptiveBitmap(bitmap), allowPin)

private fun setLauncherShortcut(context: Context, icon: Icon, allowPin: Boolean): Boolean {
    val manager = context.getSystemService(ShortcutManager::class.java)
    val id = "shiji-colored-icon"
    val pinned = manager.pinnedShortcuts.any { it.id == id }
    if (!pinned && (!allowPin || !manager.isRequestPinShortcutSupported)) return false
    val label = context.applicationInfo.loadLabel(context.packageManager)
    val info = ShortcutInfo.Builder(context, id)
        .setShortLabel(label)
        .setIcon(icon)
        .setIntent(Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW))
        .build()
    return if (pinned) manager.updateShortcuts(listOf(info))
    else manager.requestPinShortcut(info, null)
}
