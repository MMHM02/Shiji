package com.shiji.app.ui.profile

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Scale
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
internal fun AvatarContent(value: String) {
    val model = when {
        value.startsWith("/") -> File(value)
        value.startsWith("content://") || value.startsWith("file://") -> Uri.parse(value)
        else -> null
    }
    if (model == null) {
        Text(value, style = MaterialTheme.typography.headlineLarge)
    } else {
        AsyncImage(model = model, contentDescription = "头像",
            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

internal suspend fun loadAvatarImage(context: Context, uri: Uri, maxSize: Int = 2048): Bitmap = withContext(Dispatchers.IO) {
    val request = ImageRequest.Builder(context).data(uri).size(maxSize, maxSize)
        .scale(Scale.FIT).allowHardware(false).build()
    val result = context.imageLoader.execute(request) as? SuccessResult
        ?: throw java.io.IOException("无法读取图片")
    result.image.toBitmap()
}

internal suspend fun importAvatar(context: Context, uri: Uri): File =
    saveAvatar(context, loadAvatarImage(context, uri, 512))

internal suspend fun saveAvatar(context: Context, bitmap: Bitmap): File = withContext(Dispatchers.IO) {
    val file = File.createTempFile("avatar-", ".png", context.filesDir)
    try {
        file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        file
    } catch (failure: Exception) {
        file.delete()
        throw failure
    }
}
