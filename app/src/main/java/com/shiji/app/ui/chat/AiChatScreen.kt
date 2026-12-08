package com.shiji.app.ui.chat

import com.shiji.app.ui.components.MarkdownText
import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.components.feedbackClickable

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shiji.app.ui.i18n.t
import com.shiji.core.ai.api.ChatRole
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatScreen(
    initialPrompt: String = "",
    userName: String = "Shawn",
    onBack: () -> Unit = {},
    onNavigateToAiSettings: () -> Unit = {},
    viewModel: AiChatViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var showClearDialog by remember { mutableStateOf(false) }

    // Auto-send the initial prompt exactly once.
    LaunchedEffect(initialPrompt) {
        if (initialPrompt.isNotBlank()) viewModel.sendMessage(initialPrompt, userName)
    }

    // Keep the list pinned to the latest content while streaming.
    LaunchedEffect(uiState.messages.lastOrNull()?.content?.length, uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(t("AI 营养顾问", "AI 營養顧問", "AI Nutritionist", "AI 栄養アドバイザー", "Asesor IA", "Conseiller IA"), fontWeight = FontWeight.SemiBold)
                        if (uiState.aiConfigured) {
                            Text(uiState.modelLabel, style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                navigationIcon = { IconButton(onClick = feedbackClick(onBack)) { Icon(Icons.Filled.ArrowBack, t("返回", "返回", "Back", "戻る", "Volver", "Retour")) } },
                actions = {
                    if (uiState.messages.isNotEmpty()) {
                        IconButton(onClick = feedbackClick { showClearDialog = true }) {
                            Icon(Icons.Filled.DeleteOutline, t("清空对话", "清空對話", "Clear chat", "履歴を消去", "Vaciar chat", "Effacer"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {

            if (!uiState.aiConfigured) {
                AiNotConfiguredCard(onNavigateToAiSettings)
            }

            LazyColumn(
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                if (uiState.messages.isEmpty()) {
                    item {
                        WelcomeCard(
                            suggestions = viewModel.suggestedQueries,
                            enabled = uiState.aiConfigured && !uiState.isAiTyping,
                            onPick = { viewModel.sendMessage(it, userName) }
                        )
                    }
                }

                items(uiState.messages, key = { it.id }) { msg ->
                    ChatBubbleRow(
                        msg = msg,
                        onCopy = { clipboard.setText(AnnotatedString(msg.content)) },
                        onRetry = { viewModel.retryLast(userName) }
                    )
                }
            }

            // Input bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                if (uiState.aiConfigured) t("输入你的问题...", "輸入你的問題...", "Ask a question...", "質問を入力...", "Escribe tu duda...", "Posez votre question...")
                                else t("配置 AI 后即可提问", "設定 AI 後即可提問", "Configure AI to ask questions", "AI 設定後に質問できます", "Configura la IA para preguntar", "Configurez l'IA pour discuter")
                            )
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 4,
                        enabled = uiState.aiConfigured && !uiState.isAiTyping,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            viewModel.sendMessage(inputText, userName); inputText = ""
                        })
                    )
                    Spacer(Modifier.width(8.dp))
                    if (uiState.isAiTyping) {
                        FilledIconButton(
                            onClick = feedbackClick { viewModel.stopGenerating() },
                            modifier = Modifier.size(48.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        ) { Icon(Icons.Filled.Stop, t("停止生成", "停止生成", "Stop", "停止", "Detener", "Arrêter")) }
                    } else {
                        FilledIconButton(
                            onClick = feedbackClick { viewModel.sendMessage(inputText, userName); inputText = "" },
                            enabled = inputText.isNotBlank() && uiState.aiConfigured,
                            modifier = Modifier.size(48.dp)
                        ) { Icon(Icons.AutoMirrored.Filled.Send, t("发送", "傳送", "Send", "送信", "Enviar", "Envoyer")) }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(t("清空对话记录？", "清空對話紀錄？", "Clear chat history?", "会話履歴を消去しますか？", "¿Borrar historial?", "Effacer la discussion ?")) },
            text = { Text(t("当前对话内容将被清除，此操作不可撤销。", "目前對話內容將被清除，此操作無法復原。", "Current messages will be deleted permanently.", "現在の会話内容がすべて消去されます。", "Los mensajes actuales se borrarán de forma permanente.", "Les messages actuels seront définitivement supprimés.")) },
            confirmButton = {
                TextButton(onClick = feedbackClick { viewModel.clearHistory(); showClearDialog = false }) {
                    Text(t("清空", "清空", "Clear", "消去", "Borrar", "Effacer"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = feedbackClick { showClearDialog = false }) { Text(t("取消", "取消", "Cancel", "キャンセル", "Cancelar", "Annuler")) } }
        )
    }
}

// ==================== pieces ====================

@Composable
private fun AiNotConfiguredCard(onNavigateToAiSettings: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("🔑", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t("尚未配置 AI 模型", "尚未設定 AI 模型", "AI Model Not Set", "AI モデルが未設定です", "Modelo IA sin configurar", "Modèle IA non configuré"), fontWeight = FontWeight.SemiBold)
                Text(t("配置你自己的 API Key，即可拥有私人 AI 营养顾问", "設定你自己的 API Key，即可擁有私人 AI 營養顧問", "Add your own API Key to start chatting with your advisor", "API Key を設定すると専属アドバイザーが利用できます", "Añade tu propia API Key para activar tu asesor personal", "Ajoutez votre clé API pour discuter avec votre conseiller"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = feedbackClick(onNavigateToAiSettings)) { Text(t("去配置", "去設定", "Setup", "設定", "Configurar", "Configurer")) }
        }
    }
}

@Composable
private fun WelcomeCard(
    suggestions: List<String>,
    enabled: Boolean,
    onPick: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("🤖", style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(12.dp))
        Text(t("我是你的私人营养顾问", "我是你的私人營養顧問", "Your Personal Nutrition Advisor", "パーソナル栄養アドバイザー", "Tu asesor nutricional IA", "Votre conseiller nutrition IA"),
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(t("我会结合你的饮食记录和目标来回答", "我會結合你的飲食紀錄和目標來回答", "I tailor answers to your actual meals and targets", "あなたの食事記録と目標に合わせて回答します", "Respondo basándome en tus comidas y objetivos reales", "Mes réponses s'appuient sur vos repas et objectifs"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        suggestions.forEach { q ->
            SuggestionChip(
                onClick = feedbackClick { onPick(q) },
                label = { Text(q) },
                enabled = enabled,
                modifier = Modifier.padding(vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun ChatBubbleRow(
    msg: AiChatViewModel.ChatMessageUi,
    onCopy: () -> Unit,
    onRetry: () -> Unit
) {
    val isUser = msg.role == ChatRole.USER
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            Surface(modifier = Modifier.size(32.dp), shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer) {
                Box(contentAlignment = Alignment.Center) { Text("🤖", style = MaterialTheme.typography.bodySmall) }
            }
            Spacer(Modifier.width(8.dp))
        }

        Column(horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
            Surface(
                modifier = Modifier.widthIn(max = 316.dp),
                shape = if (isUser) RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp)
                        else RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp),
                color = when {
                    msg.isError -> MaterialTheme.colorScheme.errorContainer
                    isUser -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
            ) {
                val ink = when {
                    msg.isError -> MaterialTheme.colorScheme.onErrorContainer
                    isUser -> MaterialTheme.colorScheme.onPrimary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isUser || msg.isError) {
                        Text(
                            msg.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ink
                        )
                    } else if (msg.content.isNotBlank()) {
                        MarkdownText(
                            markdown = msg.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ink
                        )
                    }
                    if (msg.isStreaming) StreamingCursor()
                }
            }

            // Actions under AI bubbles
            if (!isUser && !msg.isStreaming) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.alpha(0.75f)
                ) {
                    if (msg.isError) {
                        TextButton(onClick = feedbackClick(onRetry), contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(t("重试", "重試", "Retry", "再試行", "Reintentar", "Réessayer"), style = MaterialTheme.typography.labelSmall)
                        }
                    } else {
                        Text(
                            t("复制", "複製", "Copy", "コピー", "Copiar", "Copier"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .feedbackClickable(onClick = onCopy)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        if (isUser) {
            Spacer(Modifier.width(8.dp))
            Surface(modifier = Modifier.size(32.dp), shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.secondaryContainer) {
                Box(contentAlignment = Alignment.Center) { Text("👤", style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}

@Composable
private fun StreamingCursor() {
    val infinite = rememberInfiniteTransition(label = "cursor")
    val alpha by infinite.animateFloat(
        initialValue = 0.2f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
        label = "cursorAlpha"
    )
    Text(" ▍", color = MaterialTheme.colorScheme.primary.copy(alpha = alpha),
        style = MaterialTheme.typography.bodyMedium)
}
