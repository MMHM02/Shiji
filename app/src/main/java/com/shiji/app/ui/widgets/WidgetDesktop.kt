package com.shiji.app.ui.widgets

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import android.os.Build
import android.view.HapticFeedbackConstants
import com.shiji.app.ui.i18n.t
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.shiji.app.navigation.TabBarClearance
import com.shiji.app.ui.components.progressGlass
import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.components.feedbackClickable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.roundToInt

internal const val WidgetDesktopColumns = 4
private val WidgetGap = 14.dp
private val DesktopMargin = 20.dp

internal enum class WidgetSize(val columns: Int) {
    Shortcut(1), Compact(2), Trend(WidgetDesktopColumns)
}

internal class FeatureWidget(
    val id: String, val title: String, val icon: ImageVector, val tint: Color,
    val size: WidgetSize = WidgetSize.Compact, val initial: Boolean = false,
    val open: () -> Unit, val fixedRows: Boolean = false, val glass: Boolean = false, val inlineHeader: Boolean = false,
    val content: @Composable ColumnScope.() -> Unit
)

@Composable
internal fun WidgetValue(value: String, caption: String) {
    Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
    Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WidgetDesktop(
    catalog: List<FeatureWidget>, stored: String?, save: suspend (String) -> Unit,
    library: Boolean, closeLibrary: () -> Unit, modifier: Modifier = Modifier,
    top: androidx.compose.ui.unit.Dp = 0.dp, visit: Long? = null,
    fixedContent: LazyGridScope.(androidx.compose.ui.unit.Dp) -> Unit = {}
) {
    val byId = catalog.associateBy { it.id }
    val defaults = catalog.filter { it.initial }.map { it.id }
    val savedOrder = stored?.split(',')?.filter { it in byId }?.distinct() ?: defaults
    var pending by remember(stored) { mutableStateOf<List<String>?>(null) }
    val order = pending ?: savedOrder
    val grid = rememberLazyGridState()
    LaunchedEffect(visit) { if (visit != null) grid.scrollToItem(0) }
    val view = LocalView.current
    val density = LocalDensity.current
    val reflowDistance = with(density) { 14.dp.toPx() }
    val pushDistance = with(density) { 11.dp.toPx() }
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val commit: (List<String>) -> Unit = { next ->
        if (!busy && order != next) {
            busy = true
            pending = next
            scope.launch {
                try { save(next.joinToString(",")) }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { pending = null; error = true }
                finally { busy = false }
            }
        }
    }
    val latestCommit by rememberUpdatedState(commit)
    var editing by remember { mutableStateOf(false) }
    var dragged by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf<List<String>?>(null) }
    var finger by remember { mutableStateOf(Offset.Zero) }
    var grip by remember { mutableStateOf(Offset.Zero) }
    var draggedSize by remember { mutableStateOf(Offset.Zero) }
    var reflowPoint by remember { mutableStateOf(Offset.Zero) }
    var scrollSinceReflow by remember { mutableFloatStateOf(0f) }
    val displayedOrder = draft ?: order
    val floatingOutsideGrid by remember(grid) {
        derivedStateOf {
            val id = dragged
            id != null && grid.layoutInfo.visibleItemsInfo.none { it.key == id }
        }
    }

    fun bounds(item: LazyGridItemInfo): Rect {
        val x = item.offset.x.toFloat()
        val y = (item.offset.y + grid.layoutInfo.beforeContentPadding).toFloat()
        return Rect(x, y, x + item.size.width, y + item.size.height)
    }

    fun floatingBounds(): Rect {
        val origin = finger - grip
        val maxLeft = (grid.layoutInfo.viewportSize.width - draggedSize.x).coerceAtLeast(0f)
        val x = origin.x.coerceIn(0f, maxLeft)
        return Rect(x, origin.y, x + draggedSize.x, origin.y + draggedSize.y)
    }

    fun reflow() {
        val source = dragged ?: return
        val current = draft ?: return
        val floating = floatingBounds()
        val movement = floating.topLeft - reflowPoint + Offset(0f, scrollSinceReflow)
        if (movement.getDistance() < reflowDistance) return
        val leading = floating.center
        val destination = grid.layoutInfo.visibleItemsInfo.asSequence()
            .filter { it.key != source && it.key in current }
            .map { it to bounds(it) }
            .filter { (_, slot) ->
                val overlap = floating.intersect(slot)
                val width = minOf(floating.width, slot.width)
                val height = minOf(floating.height, slot.height)
                overlap.width > width * .56f && overlap.height > height * .56f
            }
            .minByOrNull { (_, slot) -> (slot.center - leading).getDistanceSquared() }
            ?.first?.key ?: return
        val to = current.indexOf(destination)
        draft = current.toMutableList().apply { remove(source); add(to, source) }
        reflowPoint = floating.topLeft
        scrollSinceReflow = 0f
    }

    fun stopDrag(keepOrder: Boolean) {
        val next = draft
        dragged = null
        draft = null
        if (keepOrder && next != null) latestCommit(next)
    }

    BackHandler(enabled = editing) {
        stopDrag(keepOrder = false)
        editing = false
    }
    LaunchedEffect(dragged) {
        if (dragged == null) return@LaunchedEffect
        snapshotFlow {
            val height = grid.layoutInfo.viewportSize.height
            val edge = height * .12f
            when {
                edge <= 0 -> 0f
                finger.y < edge && grid.canScrollBackward -> (finger.y - edge) / edge
                finger.y > height - edge && grid.canScrollForward -> (finger.y - height + edge) / edge
                else -> 0f
            }.coerceIn(-1f, 1f) * height * .014f
        }.collectLatest { speed ->
            if (speed != 0f) while (true) {
                withFrameNanos { }
                val scrolled = grid.scrollBy(speed)
                if (scrolled == 0f) break
                scrollSinceReflow += scrolled
                reflow()
            }
        }
    }
    BoxWithConstraints(modifier) {
        val cell = (maxWidth - DesktopMargin * 2 - WidgetGap * (WidgetDesktopColumns - 1)) / WidgetDesktopColumns
        val twoRows = cell * 2 + WidgetGap
        LazyVerticalGrid(GridCells.Fixed(WidgetDesktopColumns), state = grid, modifier = Modifier.fillMaxSize()
            .testTag("widgetDesktop")
            .padding(horizontal = DesktopMargin).pointerInput(order, busy) {
                if (!busy) detectDragGesturesAfterLongPress(
                    onDragStart = { point ->
                        val item = grid.layoutInfo.visibleItemsInfo.firstOrNull {
                            it.key in order && bounds(it).contains(point)
                        }
                        if (item != null) {
                            val slot = bounds(item)
                            grip = point - slot.topLeft
                            draggedSize = Offset(slot.width, slot.height)
                            finger = point
                            reflowPoint = slot.topLeft
                            scrollSinceReflow = 0f
                            draft = order
                            dragged = item.key as String
                            editing = true
                            view.performHapticFeedback(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R)
                                HapticFeedbackConstants.GESTURE_START else HapticFeedbackConstants.CLOCK_TICK)
                        }
                    },
                    onDrag = { change, _ ->
                        if (dragged != null) {
                            change.consume()
                            finger = change.position
                            reflow()
                        }
                    },
                    onDragCancel = { stopDrag(keepOrder = false) },
                    onDragEnd = { stopDrag(keepOrder = true) })
            },
            horizontalArrangement = Arrangement.spacedBy(WidgetGap), verticalArrangement = Arrangement.spacedBy(WidgetGap),
            contentPadding = PaddingValues(top = top, bottom = TabBarClearance + if (editing && dragged == null) 54.dp else 0.dp)) {
            fixedContent(twoRows)
            items(displayedOrder, key = { it }, span = { GridItemSpan(byId.getValue(it).size.columns) }) { id ->
                val widget = byId.getValue(id)
                val colors = MaterialTheme.colorScheme
                val shape = RoundedCornerShape(if (widget.size == WidgetSize.Shortcut) 18.dp else 24.dp)
                val sizeModifier = when (widget.size) {
                    WidgetSize.Shortcut -> Modifier.height(cell.coerceAtLeast(62.dp))
                    WidgetSize.Trend -> Modifier.height(twoRows)
                    WidgetSize.Compact -> if (widget.fixedRows) Modifier.height(twoRows) else Modifier.heightIn(min = twoRows)
                }
                val lifted = dragged == id
                val editMode = editing
                Surface(modifier = Modifier.zIndex(if (lifted) 1f else 0f)
                    .animateItem(placementSpec = if (lifted) null else spring(stiffness = Spring.StiffnessMediumLow))
                    .graphicsLayer {
                        clip = true
                        this.shape = shape
                        val moving = dragged
                        if (moving != null) {
                            val item = grid.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id }
                            if (item != null) {
                                val slot = bounds(item)
                                val floating = floatingBounds()
                                val shift = if (moving == id) {
                                    floating.topLeft - slot.topLeft
                                } else {
                                    val direction = slot.center - floating.center
                                    val distance = direction.getDistance()
                                    val reach = (slot.width + floating.width + slot.height + floating.height) * .24f
                                    if (distance in 1f..<reach) {
                                        val strength = 1f - distance / reach
                                        direction / distance * (pushDistance * strength * strength)
                                    } else Offset.Zero
                                }
                                translationX = shift.x
                                translationY = shift.y
                            }
                        }
                    }.fillMaxWidth().testTag("widget-" + id).semantics {
                        val editActionLabel = com.shiji.core.common.i18n.tr("编辑组件", "編輯小工具", "Edit Widgets", "ウィジェットを編集", "Editar widgets", "Modifier les widgets")
                        val moveForwardLabel = com.shiji.core.common.i18n.tr("前移", "前移", "Move Earlier", "前へ移動", "Mover antes", "Avancer")
                        val moveBackLabel = com.shiji.core.common.i18n.tr("后移", "後移", "Move Later", "後ろへ移動", "Mover después", "Reculer")
                        customActions = if (busy) emptyList() else
                            listOf(CustomAccessibilityAction(editActionLabel) { editing = true; true }) +
                                listOf(-1 to moveForwardLabel, 1 to moveBackLabel).mapNotNull { (step, label) ->
                                    val destination = order.indexOf(id) + step
                                    if (destination !in order.indices) null else CustomAccessibilityAction(label) {
                                        commit(order.toMutableList().apply { remove(id); add(destination, id) })
                                        true
                                    }
                                }
                    }.feedbackClickable(enabled = !editMode, onClick = widget.open),
                    shape = shape, color = when {
                        lifted -> lerp(colors.surface, widget.tint, .08f)
                        widget.glass -> Color.Transparent
                        else -> lerp(colors.surface, widget.tint, .035f)
                    },
                    border = BorderStroke(1.dp, if (lifted) colors.primary else colors.outlineVariant.copy(alpha = .45f))) {
                    Box {
                        if (widget.glass) {
                            val glass = if (dragged == null) Modifier.progressGlass(corners = 24.dp) else Modifier
                            Box(Modifier.matchParentSize().then(glass)
                                .background(androidx.compose.ui.graphics.Brush.linearGradient(
                                listOf(Color.White.copy(alpha = if (colors.surface.luminance() < .35f) .09f else .29f),
                                    widget.tint.copy(alpha = .025f), widget.tint.copy(alpha = .11f))), shape))
                        }
                        val shortcut = widget.size == WidgetSize.Shortcut
                        Column(Modifier.fillMaxWidth().then(sizeModifier).padding(if (shortcut) 5.dp else 12.dp),
                            horizontalAlignment = if (shortcut) Alignment.CenterHorizontally else Alignment.Start,
                            verticalArrangement = if (shortcut) Arrangement.Center else Arrangement.spacedBy(5.dp)) {
                            if (widget.size == WidgetSize.Trend || widget.inlineHeader) {
                                Row(verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WidgetIcon(widget)
                                    Text(widget.title, style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            } else {
                                WidgetIcon(widget)
                                Text(widget.title, style = if (shortcut) MaterialTheme.typography.labelSmall else MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold, maxLines = if (shortcut) 1 else 2,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            }
                            widget.content(this)
                        }
                        if (editMode) {
                            Box(Modifier.matchParentSize().pointerInput(Unit) {
                                detectTapGestures { }
                            })
                            if (!lifted) IconButton(
                                onClick = feedbackClick { commit(order - id) },
                                enabled = !busy && dragged == null,
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Icon(
                                    Icons.Filled.RemoveCircle,
                                    t("从桌面移除", "從桌面移除", "Remove", "削除", "Quitar", "Retirer") + " " + widget.title,
                                    tint = colors.error
                                )
                            }
                        }
                    }
                }
            }
        }
        dragged?.takeIf { floatingOutsideGrid }?.let { byId[it] }?.let { widget ->
            val bounds = floatingBounds()
            Surface(Modifier.offset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                .width(with(density) { bounds.width.toDp() }), shape = RoundedCornerShape(16.dp),
                shadowElevation = 5.dp, color = MaterialTheme.colorScheme.primaryContainer) {
                Text(widget.title, Modifier.padding(12.dp))
            }
        }
        if (editing && dragged == null) {
            FilledTonalButton(onClick = feedbackClick { editing = false },
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = TabBarClearance)) {
                Text(t("完成编辑", "完成編輯", "Done", "完了", "Listo", "Terminé"))
            }
        }
    }
    if (library) ModalBottomSheet(onDismissRequest = closeLibrary) {
        Text(t("组件仓库", "小工具庫", "Widgets", "ウィジェット", "Widgets", "Widgets"),
            Modifier.padding(horizontal = 22.dp), style = MaterialTheme.typography.headlineSmall)
        Text(
            t(
                "点加号添加，长按桌面卡片拖动排序。",
                "點加號新增，長按桌面卡片拖曳排序。",
                "Tap + to add, press and drag cards on home to reorder.",
                "+で追加、カードを長押しドラッグで並べ替えできます。",
                "Toca + para añadir y mantén pulsado para reordenar.",
                "Appuyez sur + pour ajouter, maintenez pour réorganiser."
            ),
            Modifier.padding(horizontal = 22.dp, vertical = 6.dp),
            style = MaterialTheme.typography.bodySmall
        )
        LazyColumn(modifier = Modifier.testTag("widgetLibraryList"),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)) {
            items(catalog, key = { it.id }) { widget ->
                val present = widget.id in order
                ListItem(headlineContent = { Text(widget.title) }, leadingContent = { Icon(widget.icon, null, tint = widget.tint) },
                    trailingContent = { IconButton(enabled = !busy, onClick = feedbackClick {
                        commit(if (present) order - widget.id else order + widget.id)
                    }) { Icon(if (present) Icons.Default.RemoveCircleOutline else Icons.Default.AddCircleOutline,
                        (if (present) t("移除", "移除", "Remove", "削除", "Quitar", "Retirer")
                        else t("添加", "新增", "Add", "追加", "Añadir", "Ajouter")) + " " + widget.title) } })
            }
        }
    }
    if (error) AlertDialog(onDismissRequest = { error = false },
        text = { Text(t("布局保存失败，请重试", "版面儲存失敗，請重試", "Failed to save layout — retry", "レイアウトの保存に失敗しました", "Error al guardar diseño", "Échec de sauvegarde")) },
        confirmButton = { TextButton(onClick = { error = false }) { Text(t("知道了", "知道了", "OK", "OK", "Entendido", "OK")) } })
}


@Composable
private fun WidgetIcon(widget: FeatureWidget) {
    Box(Modifier.size(30.dp).background(widget.tint.copy(alpha = .15f), CircleShape),
        contentAlignment = Alignment.Center) {
        Icon(widget.icon, null, Modifier.size(18.dp), tint = widget.tint)
    }
}
