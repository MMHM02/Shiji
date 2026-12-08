package com.shiji.app.ui.water

import com.shiji.app.ui.components.CustomWaterSheet
import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.i18n.t

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shiji.app.ui.theme.Fat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaterScreen(
    onBack: () -> Unit = {},
    waterMl: Int = 0,
    waterGoalMl: Int = 2000,
    onAddWater: (Int) -> Unit = {},
    onSetWaterGoal: (Int) -> Unit = {}
) {
    var showGoalDialog by remember { mutableStateOf(false) }
    var confirmMl by remember { mutableIntStateOf(0) }
    var showConfirm by remember { mutableStateOf(false) }
    var showCustom by remember { mutableStateOf(false) }
    val progress = (waterMl.toFloat() / waterGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f)
    val quickOptions = listOf(150, 200, 300, 550)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("水分摄入", "水分攝取", "Water Intake", "水分摂取", "Hidratación", "Hydratation"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = feedbackClick(onBack)) { Icon(Icons.Filled.ArrowBack, t("返回", "返回", "Back", "戻る", "Volver", "Retour")) } },
                actions = { IconButton(onClick = feedbackClick { showGoalDialog = true }) { Icon(Icons.Filled.Settings, t("目标", "目標", "Goal", "目標", "Meta", "Objectif")) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Water progress
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Fat),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
                    Column(modifier = Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("💧", style = MaterialTheme.typography.displayLarge)
                        Spacer(Modifier.height(8.dp))
                        Text("$waterMl", fontFamily = FontFamily.Monospace, fontSize = 48.sp,
                            fontWeight = FontWeight.Bold, color = androidx.compose.ui.graphics.Color.White)
                        Text("/ $waterGoalMl ml", color = androidx.compose.ui.graphics.Color.White.copy(0.7f),
                            style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                            color = androidx.compose.ui.graphics.Color.White,
                            trackColor = androidx.compose.ui.graphics.Color.White.copy(0.3f))
                        if (progress >= 1f) {
                            Spacer(Modifier.height(8.dp))
                            Text("✅ ${t("今日目标达成！", "今日目標達成！", "Daily goal reached!", "今日の目標達成！", "¡Meta diaria cumplida!", "Objectif atteint !")}",
                                color = androidx.compose.ui.graphics.Color.White,
                                fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Quick add
            item {
                Text(t("快速加水", "快速加水", "Quick Add", "クイック追加", "Añadir rápido", "Ajout rapide"),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth())
                Text(t("点击水量后确认，避免误触", "點擊水量後確認，避免誤觸", "Tap a preset and confirm to prevent accidental taps", "誤操作を防ぐためタップ後に確認します", "Pulsa un valor y confirma para evitar toques accidentales", "Appuyez et confirmez pour éviter les erreurs"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    quickOptions.forEach { ml ->
                        OutlinedButton(
                            onClick = feedbackClick { confirmMl = ml; showConfirm = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) { Text("${ml}ml", style = MaterialTheme.typography.labelSmall) }
                    }
                    OutlinedButton(
                        onClick = feedbackClick { showCustom = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                    ) { Text(t("自定义", "自訂", "Custom", "カスタム", "Más", "Autre"), style = MaterialTheme.typography.labelSmall) }
                }
            }

            item { HorizontalDivider() }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp)) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("💡", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            t(
                                "每日建议饮水 ${waterGoalMl}ml\n运动后适当增加 500-1000ml",
                                "每日建議飲水 ${waterGoalMl}ml\n運動後適當增加 500-1000ml",
                                "Recommended daily intake: ${waterGoalMl}ml\nAdd 500–1000ml after exercise",
                                "1日の目安: ${waterGoalMl}ml\n運動後は 500〜1000ml 多めに補給しましょう",
                                "Meta recomendada: ${waterGoalMl}ml\nAñade 500–1000ml tras entrenar",
                                "Objectif conseillé : ${waterGoalMl}ml\nAjoutez 500–1000ml après le sport"
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(32.dp)) }
        }
    }

    // Confirm popup
    if (showConfirm && confirmMl > 0) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text(t("确认加水量", "確認加水量", "Confirm Water", "追加量を確認", "Confirmar agua", "Confirmer l'ajout"), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth()) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("${confirmMl}ml", style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold, color = Fat)
                }
            },
            confirmButton = {
                Button(onClick = feedbackClick { onAddWater(confirmMl); showConfirm = false },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    Text(t("确定", "確定", "Confirm", "確定", "Confirmar", "Confirmer"))
                }
            },
            dismissButton = { TextButton(onClick = feedbackClick { showConfirm = false }) { Text(t("取消", "取消", "Cancel", "キャンセル", "Cancelar", "Annuler")) } }
        )
    }

    // Custom amount sliding sheet
    if (showCustom) {
        CustomWaterSheet(
            title = t("自定义水量", "自訂水量", "Custom Amount", "カスタム量", "Cantidad", "Quantité"),
            waterMl = waterMl,
            goalMl = waterGoalMl,
            accentColor = Fat,
            onClose = { showCustom = false },
            onConfirm = { ml ->
                onAddWater(ml)
                showCustom = false
            },
            onEditGoal = {
                showCustom = false
                showGoalDialog = true
            }
        )
    }

    // Goal dialog
    if (showGoalDialog) {
        var goalInput by remember { mutableStateOf(waterGoalMl.toString()) }
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text(t("每日饮水目标", "每日飲水目標", "Daily Water Goal", "1日の水分目標", "Meta diaria de agua", "Objectif hydrique")) },
            text = {
                OutlinedTextField(value = goalInput,
                    onValueChange = { goalInput = it.filter { c -> c.isDigit() } },
                    label = { Text(t("目标 (ml)", "目標 (ml)", "Goal (ml)", "目標 (ml)", "Meta (ml)", "Objectif (ml)")) },
                    singleLine = true, shape = RoundedCornerShape(12.dp))
            },
            confirmButton = { TextButton(onClick = feedbackClick {
                (goalInput.toIntOrNull() ?: waterGoalMl).let { if (it > 0) onSetWaterGoal(it) }; showGoalDialog = false
            }) { Text(t("保存", "儲存", "Save", "保存", "Guardar", "Enregistrer")) } },
            dismissButton = { TextButton(onClick = feedbackClick { showGoalDialog = false }) { Text(t("取消", "取消", "Cancel", "キャンセル", "Cancelar", "Annuler")) } }
        )
    }
}
