package com.shiji.app.ui.weight

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.i18n.t
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MinTenths = 200
private const val MaxTenths = 3500
private const val InitialTenths = 500

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WeightRecordSheet(onClose: () -> Unit, onSave: (Double) -> Unit) {
    val ruler = rememberLazyListState(InitialTenths - MinTenths)
    val scope = rememberCoroutineScope()
    val tenths by remember {
        derivedStateOf {
            val info = ruler.layoutInfo
            val center = (info.viewportEndOffset + info.viewportStartOffset) / 2
            info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - center) }
                ?.let { it.index + MinTenths } ?: InitialTenths
        }
    }
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(t("记录体重", "記錄體重", "Log Weight", "体重を記録", "Registrar peso", "Noter le poids"),
                style = MaterialTheme.typography.headlineSmall, modifier = Modifier.align(Alignment.Start))
            Text("${tenths / 10}.${tenths % 10} kg", style = MaterialTheme.typography.displaySmall, color = colors.primary)
            val weightSemanticsLabel = t("体重（kg）", "體重（kg）", "Weight (kg)", "体重 (kg)", "Peso (kg)", "Poids (kg)")
            BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                val tickWidth = 10.dp
                LazyRow(state = ruler, flingBehavior = rememberSnapFlingBehavior(ruler),
                    contentPadding = PaddingValues(horizontal = ((maxWidth - tickWidth) / 2).coerceAtLeast(0.dp)),
                    modifier = Modifier.fillMaxWidth().semantics {
                        contentDescription = weightSemanticsLabel
                        progressBarRangeInfo = ProgressBarRangeInfo(tenths / 10f, 20f..350f, 3299)
                        setProgress { value ->
                            scope.launch { ruler.scrollToItem((value * 10).roundToInt().coerceIn(MinTenths, MaxTenths) - MinTenths) }
                            true
                        }
                    }) {
                    items(MaxTenths - MinTenths + 1) { index ->
                        val value = index + MinTenths
                        Box(Modifier.width(tickWidth).height(52.dp), contentAlignment = Alignment.TopCenter) {
                            Spacer(Modifier.padding(top = 9.dp).width(1.dp)
                                .height(if (value % 10 == 0) 31.dp else if (value % 5 == 0) 21.dp else 13.dp)
                                .background(colors.onSurfaceVariant.copy(alpha = .45f)))
                        }
                    }
                }
                Spacer(Modifier.width(3.dp).height(45.dp).background(colors.primary, RoundedCornerShape(2.dp)))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                TextButton(onClick = feedbackClick(onClose)) { Text(t("取消", "取消", "Cancel", "キャンセル", "Cancelar", "Annuler")) }
                Button(onClick = feedbackClick { onSave(tenths / 10.0) }, enabled = !ruler.isScrollInProgress) {
                    Text(t("保存", "儲存", "Save", "保存", "Guardar", "Enregistrer"))
                }
            }
        }
    }
}
