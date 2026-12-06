package com.shiji.app.ui

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.provider.MediaStore
import androidx.compose.ui.geometry.Offset
import androidx.test.core.app.ApplicationProvider
import androidx.test.filters.SdkSuppress
import com.shiji.app.ui.profile.importAvatar
import com.shiji.app.ui.profile.AvatarCrop
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AvatarImportTest {
    @Test
    fun movedAndZoomedCropExportsOnlySelectedArea() {
        val bitmap = Bitmap.createBitmap(1200, 600, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(bitmap).apply {
            drawColor(Color.BLUE)
            drawRect(0f, 0f, 600f, 600f, android.graphics.Paint().apply { color = Color.RED })
        }
        val crop = AvatarCrop(bitmap.width, bitmap.height)
        val left = crop.render(bitmap, zoom = 1f, offset = Offset(10f, 0f))
        val right = crop.render(bitmap, zoom = 2f, offset = Offset(-10f, 10f))
        assertEquals(512, left.width)
        assertEquals(left.width, left.height)
        assertEquals(Color.RED, left.getPixel(left.width / 2, left.height / 2))
        assertEquals(300, right.width)
        assertEquals(right.width, right.height)
        assertEquals(Color.BLUE, right.getPixel(0, 0))
        assertEquals(Color.BLUE, right.getPixel(right.width - 1, right.height - 1))
    }

    @Test
    @SdkSuppress(minSdkVersion = 29)
    fun imageFromProviderRemainsReadableAfterSourceIsRemoved() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = context.contentResolver
        val uri = requireNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "shiji-test-avatar.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        }))
        var removed = false
        try {
            requireNotNull(resolver.openOutputStream(uri)).use {
                Bitmap.createBitmap(1600, 900, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 80, it)
            }
            val avatar = importAvatar(context, uri)
            try {
                removed = resolver.delete(uri, null, null) == 1
                assertTrue(removed)
                val bitmap = requireNotNull(BitmapFactory.decodeFile(avatar.absolutePath))
                assertTrue("Avatar dimensions " + bitmap.width + "x" + bitmap.height, bitmap.width in 1..512 && bitmap.height in 1..512)
            } finally { avatar.delete() }
        } finally { if (!removed) resolver.delete(uri, null, null) }
        Unit
    }
}
