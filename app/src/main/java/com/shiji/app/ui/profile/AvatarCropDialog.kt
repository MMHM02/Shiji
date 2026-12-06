package com.shiji.app.ui.profile

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.shiji.app.ui.components.feedbackClick
import kotlin.math.roundToInt

private const val MaxAvatarZoom = 6f

// Image bounds in units of the square crop frame's width.
internal class AvatarCrop(private val width: Int, private val height: Int) {
    fun bounds(zoom: Float, offset: Offset): Rect {
        val scale = zoom / minOf(width, height)
        val imageWidth = width * scale
        val imageHeight = height * scale
        val maxX = ((imageWidth - 1f) / 2f).coerceAtLeast(0f)
        val maxY = ((imageHeight - 1f) / 2f).coerceAtLeast(0f)
        val center = Offset(0.5f + offset.x.coerceIn(-maxX, maxX), 0.5f + offset.y.coerceIn(-maxY, maxY))
        return Rect(center - Offset(imageWidth / 2f, imageHeight / 2f), Size(imageWidth, imageHeight))
    }

    fun render(bitmap: Bitmap, zoom: Float, offset: Offset): Bitmap {
        val area = bounds(zoom, offset)
        val edge = (minOf(width, height) / zoom).roundToInt().coerceIn(1, 512)
        val target = Bitmap.createBitmap(edge, edge, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(target).drawBitmap(
            bitmap,
            null,
            RectF(area.left * edge, area.top * edge, area.right * edge, area.bottom * edge),
            Paint(Paint.FILTER_BITMAP_FLAG)
        )
        return target
    }
}

@Composable
internal fun AvatarCropDialog(bitmap: Bitmap, onCrop: (Bitmap) -> Unit, onDismiss: () -> Unit) {
    val crop = remember(bitmap) { AvatarCrop(bitmap.width, bitmap.height) }
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var offsetX by rememberSaveable { mutableFloatStateOf(0f) }
    var offsetY by rememberSaveable { mutableFloatStateOf(0f) }

    fun placeImage(newZoom: Float, offset: Offset) {
        val center = crop.bounds(newZoom, offset).center - Offset(0.5f, 0.5f)
        zoom = newZoom
        offsetX = center.x
        offsetY = center.y
    }

    val frameShape = RoundedCornerShape(12.dp)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("裁剪头像") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("拖动图片选择范围，双指或滑杆可以缩放。", style = MaterialTheme.typography.bodyMedium)
                Canvas(
                    Modifier.fillMaxWidth().aspectRatio(1f)
                        .clip(frameShape).background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, frameShape)
                        .semantics { contentDescription = "头像裁剪预览" }
                        .pointerInput(crop) {
                            detectTransformGestures { centroid, pan, zoomChange, _ ->
                                val edge = size.width.toFloat()
                                val pivot = centroid / edge - Offset(0.5f, 0.5f)
                                val newZoom = (zoom * zoomChange).coerceIn(1f, MaxAvatarZoom)
                                val offset = pivot + (Offset(offsetX, offsetY) - pivot) * (newZoom / zoom)
                                placeImage(newZoom, offset + pan / edge)
                            }
                        }
                ) {
                    val area = crop.bounds(zoom, Offset(offsetX, offsetY))
                    val left = (area.left * size.width).roundToInt()
                    val top = (area.top * size.height).roundToInt()
                    drawImage(
                        image = image,
                        dstOffset = IntOffset(left, top),
                        dstSize = IntSize(
                            (area.right * size.width).roundToInt() - left,
                            (area.bottom * size.height).roundToInt() - top
                        ),
                        filterQuality = FilterQuality.Medium
                    )
                    val shade = Path().apply {
                        fillType = PathFillType.EvenOdd
                        addRect(Rect(Offset.Zero, size))
                        addOval(Rect(Offset.Zero, size))
                    }
                    drawPath(shade, Color.Black.copy(alpha = 0.48f))
                    drawCircle(Color.White.copy(alpha = 0.85f), radius = (size.minDimension - 1.dp.toPx()) / 2f,
                        style = Stroke(width = 1.dp.toPx()))
                }
                Slider(
                    value = zoom,
                    onValueChange = { placeImage(it, Offset(offsetX, offsetY)) },
                    valueRange = 1f..MaxAvatarZoom,
                    modifier = Modifier.semantics { contentDescription = "头像缩放" }
                )
            }
        },
        confirmButton = {
            Button(onClick = feedbackClick { onCrop(crop.render(bitmap, zoom, Offset(offsetX, offsetY))) }) {
                Text("使用头像")
            }
        },
        dismissButton = { TextButton(onClick = feedbackClick(onDismiss)) { Text("取消裁剪") } }
    )
}
