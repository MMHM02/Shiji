package com.shiji.app.ui.textrecord

import com.shiji.app.ui.components.feedbackClick

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shiji.app.ui.components.LoadingState
import com.shiji.app.ui.foodconfirm.FoodConfirmContent
import com.shiji.app.ui.foodconfirm.FoodLogEntryViewModel
import com.shiji.app.ui.i18n.t
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextRecordScreen(
    onBack: () -> Unit = {},
    onSaved: () -> Unit = {},
    selectedDate: LocalDate = LocalDate.now(),
    onNavigateToAiSettings: () -> Unit = {},
    viewModel: FoodLogEntryViewModel = hiltViewModel()
) {
    LaunchedEffect(selectedDate) { viewModel.selectedDate = selectedDate }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var inputText by remember { mutableStateOf("") }

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) { viewModel.reset(); onSaved() }
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.reset() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("文字记录", "文字紀錄", "Text Food Log", "テキスト記録", "Registro de texto", "Saisie texte"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = feedbackClick(onBack)) {
                        Icon(Icons.Filled.ArrowBack, t("返回", "返回", "Back", "戻る", "Volver", "Retour"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        when (val state = uiState.parseState) {
            is FoodLogEntryViewModel.ParseState.Parsing -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(innerPadding).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                        Text(uiState.sourceText, modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyLarge)
                    }
                    Spacer(Modifier.height(16.dp))
                    LoadingState(message = t("AI 正在识别食物...", "AI 正在辨識食物...", "Analyzing meal...", "AI が解析しています...", "Analizando comida...", "Analyse en cours..."))
                    TextButton(onClick = feedbackClick { viewModel.cancelParse() }) {
                        Text(t("取消", "取消", "Cancel", "キャンセル", "Cancelar", "Annuler"))
                    }
                }
            }

            is FoodLogEntryViewModel.ParseState.Parsed,
            is FoodLogEntryViewModel.ParseState.OfflineEstimated -> {
                Column(Modifier.fillMaxSize().padding(innerPadding)) {
                    if (state is FoodLogEntryViewModel.ParseState.OfflineEstimated) {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("📴", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(t("AI 暂不可用，已离线粗略估算", "AI 暫無法使用，已離線粗略估算", "AI offline — using rough estimate", "AI オフライン・簡易見積もりを適用", "IA no disponible — estimación local", "IA hors ligne — estimation locale"),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold)
                                    Text(t("配置 AI 后可获得精准识别", "設定 AI 後可獲得精準辨識", "Configure AI for accurate nutrition breakdown", "AI 設定でより正確な分析が可能になります", "Configura la IA para estimaciones precisas", "Configurez l'IA pour une analyse précise"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TextButton(onClick = feedbackClick(onNavigateToAiSettings)) {
                                    Text(t("去配置", "去設定", "Setup", "設定する", "Configurar", "Configurer"))
                                }
                            }
                        }
                    }
                    FoodConfirmContent(
                        items = uiState.items,
                        selectedMealType = uiState.selectedMealType,
                        onSetMealType = viewModel::setMealType,
                        onUpdateItem = viewModel::updateItem,
                        onRemoveItem = viewModel::removeItem,
                        onAddToLibrary = { viewModel.addToLibrary(it) },
                        onCancel = { viewModel.reset() },
                        onSave = { viewModel.save("TEXT") },
                        cancelLabel = t("重新输入", "重新輸入", "Edit Text", "やり直す", "Editar", "Modifier"),
                        libraryStatus = viewModel.libraryAdded.collectAsStateWithLifecycle().value
                    )
                }
            }

            is FoodLogEntryViewModel.ParseState.Failed -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(innerPadding).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("😵", style = MaterialTheme.typography.displayMedium)
                    Spacer(Modifier.height(16.dp))
                    Text(t("解析失败", "解析失敗", "Parse Failed", "解析できませんでした", "No se pudo analizar", "Échec de l'analyse"),
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text(state.message, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(24.dp))
                    Button(onClick = feedbackClick { viewModel.parse(uiState.sourceText) },
                        shape = RoundedCornerShape(26.dp)) {
                        Text(t("重试", "重試", "Retry", "再試行", "Reintentar", "Réessayer"))
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = feedbackClick { viewModel.reset() }) {
                        Text(t("重新输入", "重新輸入", "Re-enter", "やり直す", "Volver a escribir", "Recommencer"))
                    }
                }
            }

            is FoodLogEntryViewModel.ParseState.Idle -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(8.dp))
                    Text("📝", style = MaterialTheme.typography.displayMedium)
                    Spacer(Modifier.height(12.dp))
                    Text(t("告诉我你吃了什么", "告訴我你吃了什麼", "Tell me what you ate", "食べたものを入力", "Cuéntame qué comiste", "Décrivez votre repas"),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold)
                    Text(t("AI 会自动估算热量和营养素", "AI 會自動估算熱量與營養素", "AI will break down calories & macros for you", "AI がカロリーと栄養素を自動計算します", "La IA calculará calorías y nutrientes", "L'IA estimera calories et macros"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(t(
                                "例如：中午吃了一碗牛肉面，加了卤蛋和豆皮，还喝了一杯豆浆...",
                                "例如：中午吃了一碗牛肉麵，加了滷蛋和豆皮，還喝了一杯豆漿...",
                                "e.g., Had a bowl of chicken rice, two boiled eggs, and an iced Americano...",
                                "例：お昼に牛丼を1杯と味噌汁、ゆで卵1個を食べました…",
                                "Ej.: Un plato de pollo con arroz integral y un café con leche...",
                                "Ex. : Un bol de riz au poulet grillé et un yaourt nature..."
                            ))
                        },
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        minLines = 5
                    )

                    Spacer(Modifier.height(12.dp))

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            if (uiState.aiConfigured)
                                t(
                                    "💡 不需要精确克重，描述吃了什么和大概份量就行，AI 会智能估算。",
                                    "💡 不需要精確克重，描述吃了什麼和大概份量就行，AI 會智慧估算。",
                                    "💡 Exact grams aren't needed — just describe items & rough portions.",
                                    "💡 正確なグラム数は不要です。大まかな量でAIが計算します。",
                                    "💡 No necesitas gramos exactos; describe los alimentos y la cantidad aproximada.",
                                    "💡 Pas besoin de grammes précis : décrivez simplement les portions."
                                )
                            else
                                t(
                                    "💡 未配置 AI，将使用离线粗略估算。配置后可获得精准识别。",
                                    "💡 未設定 AI，將使用離線粗略估算。設定後可獲得精準辨識。",
                                    "💡 AI not configured — offline placeholder will be used until configured.",
                                    "💡 AI未設定のため簡易保存になります。設定すると自動分析が使えます。",
                                    "💡 Sin IA configurada se usará una estimación local.",
                                    "💡 Sans IA configurée, une estimation locale sera utilisée."
                                ),
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Button(
                        onClick = feedbackClick { viewModel.parse(inputText) },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        enabled = inputText.isNotBlank(),
                        shape = RoundedCornerShape(26.dp)
                    ) {
                        Text(
                            if (uiState.aiConfigured) t("确认，让 AI 识别", "確認，讓 AI 辨識", "Analyze with AI", "AI で解析する", "Analizar con IA", "Analyser avec l'IA")
                            else t("离线估算", "離線估算", "Continue Offline", "オフラインで追加", "Seguir sin conexión", "Continuer hors ligne"),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}
