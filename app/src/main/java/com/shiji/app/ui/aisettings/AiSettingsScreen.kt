package com.shiji.app.ui.aisettings

import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.components.feedbackClickable

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shiji.app.ui.i18n.t
import com.shiji.core.ai.api.ProviderCatalog
import com.shiji.core.data.entity.AiProviderEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiSettingsScreen(
    onBack: () -> Unit = {},
    viewModel: AiSettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var configTarget by remember { mutableStateOf<ProviderCatalog.ProviderSpec?>(null) }
    var deleteTarget by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("AI 模型配置", "AI 模型設定", "AI Models", "AI モデル設定", "Modelos IA", "Modèles IA"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = feedbackClick(onBack)) { Icon(Icons.Filled.ArrowBack, t("返回", "返回", "Back", "戻る", "Volver", "Retour")) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            // Status card
            item {
                StatusCard(
                    chatLabel = uiState.chatProviderId?.let {
                        "${viewModel.providerName(it)} · ${uiState.chatModel}"
                    },
                    visionLabel = uiState.visionProviderId?.let {
                        "${viewModel.providerName(it)} · ${uiState.visionModel}"
                    }
                )
            }

            // Tabs
            item {
                Text(t("选择模型", "選擇模型", "Select Models", "モデルを選択", "Elegir modelos", "Choisir les modèles"),
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(
                    t("为文本和视觉分别选择模型，可以用同一个也可以不同。", "為文字和視覺分別選擇模型，可以用同一個也可以不同。", "Assign chat and vision models separately or share one.", "テキスト用と画像認識用のモデルを個別に割り当てできます。", "Elige modelos distintos o el mismo para texto y visión.", "Assignez un modèle texte et un modèle vision, identiques ou non."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))

                TabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = feedbackClick { selectedTab = 0 },
                        text = { Text("💬 ${t("文本模型", "文字模型", "Chat Model", "テキストモデル", "Texto", "Modèle texte")}") })
                    Tab(selected = selectedTab == 1, onClick = feedbackClick { selectedTab = 1 },
                        text = { Text("👁️ ${t("视觉模型", "視覺模型", "Vision Model", "画像モデル", "Visión", "Modèle vision")}") })
                }
                Spacer(Modifier.height(4.dp))
            }

            // Tab content: pick a provider for the current slot
            val slotProviderId = if (selectedTab == 0) uiState.chatProviderId else uiState.visionProviderId
            val slotModel = if (selectedTab == 0) uiState.chatModel else uiState.visionModel

            if (uiState.configuredProviders.isEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Column(modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("🔑", style = MaterialTheme.typography.headlineMedium)
                            Spacer(Modifier.height(8.dp))
                            Text(t("还没有配置 AI 提供商", "還沒有設定 AI 供應商", "No AI providers configured yet", "AI プロバイダーが未設定です", "Sin proveedores de IA configurados", "Aucun fournisseur IA configuré"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(t("在下方选择一个厂商并输入 API Key", "在下方選擇一個廠商並輸入 API Key", "Pick a provider below and add your API Key", "下からサービスを選んで API Key を入力してください", "Elige un proveedor abajo e introduce tu API Key", "Choisissez un fournisseur ci-dessous avec votre clé API"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            } else {
                items(uiState.configuredProviders, key = { it.id }) { provider ->
                    val isSelected = provider.id == slotProviderId
                    val spec = ProviderCatalog.byId(provider.id)
                    val effectiveVisionModel = provider.defaultVisionModel?.takeIf { it.isNotBlank() }
                        ?: spec?.defaultVisionModel
                    val hasVision = effectiveVisionModel != null
                    val isUsable = selectedTab == 0 || hasVision
                    Card(
                        modifier = Modifier.fillMaxWidth().feedbackClickable(enabled = isUsable) {
                            if (selectedTab == 0) {
                                viewModel.setChatSlot(provider.id, provider.defaultChatModel ?: return@feedbackClickable)
                            } else {
                                viewModel.setVisionSlot(provider.id, effectiveVisionModel ?: return@feedbackClickable)
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surface
                        ),
                        border = if (isSelected) CardDefaults.outlinedCardBorder() else null,
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = isSelected,
                                onClick = feedbackClick {
                                    if (selectedTab == 0) {
                                        viewModel.setChatSlot(provider.id, provider.defaultChatModel ?: return@feedbackClick)
                                    } else {
                                        viewModel.setVisionSlot(provider.id, effectiveVisionModel ?: return@feedbackClick)
                                    }
                                },
                                enabled = isUsable
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(spec?.localizedName() ?: provider.displayName, fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (selectedTab == 0) provider.defaultChatModel ?: ""
                                    else effectiveVisionModel ?: t("该厂商无视觉模型", "該廠商無視覺模型", "No vision model set", "画像モデルなし", "Sin modelo visual", "Aucun modèle vision"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!isUsable) {
                                Text(t("无视觉", "無視覺", "No vision", "非対応", "Sin visión", "Sans vision"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error)
                            } else if (isSelected) {
                                SlotChip(t("当前使用", "目前使用", "Active", "使用中", "Activo", "Actif"))
                            }
                        }
                    }
                }
            }

            // Providers catalog
            item {
                Spacer(Modifier.height(8.dp))
                Text(t("添加提供商", "新增供應商", "Providers", "プロバイダーを追加", "Proveedores", "Fournisseurs"),
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(t("使用你自己的 API Key，Key 加密存储在本机。", "使用你自己的 API Key，金鑰加密儲存在本機。", "Use your own API Key — stored encrypted on this device.", "ご自身の API Key を暗号化して端末内にのみ保存します。", "Usa tu propia API Key, cifrada localmente.", "Utilisez votre clé API, chiffrée sur l'appareil."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            items(viewModel.catalog) { spec ->
                val configured = uiState.configuredProviders.any { it.id == spec.id }
                Card(
                    modifier = Modifier.fillMaxWidth().feedbackClickable { configTarget = spec },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = if (configured) CardDefaults.outlinedCardBorder() else null,
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(modifier = Modifier.size(44.dp), shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(spec.emoji, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(spec.localizedName(), fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyLarge)
                            Text(spec.localizedDesc(), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (configured) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Check, t("已配置", "已設定", "Configured", "設定済み", "Configurado", "Configuré"),
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            IconButton(onClick = feedbackClick {
                                val entity = uiState.configuredProviders.firstOrNull { it.id == spec.id }
                                if (entity != null) deleteTarget = entity.id
                            }) {
                                Icon(Icons.Filled.DeleteOutline, t("删除", "刪除", "Delete", "削除", "Eliminar", "Supprimer"),
                                    tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                            }
                        } else {
                            Icon(Icons.Filled.ChevronRight, t("配置", "設定", "Configure", "設定", "Configurar", "Configurer"), tint = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }

            // Usage
            uiState.usage?.let { usage ->
                item {
                    Spacer(Modifier.height(8.dp))
                    UsageCard(usage)
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    // Dialogs
    configTarget?.let { spec ->
        val existing = uiState.configuredProviders.firstOrNull { it.id == spec.id }
        ConfigureProviderDialog(spec = spec, existing = existing, viewModel = viewModel,
            onDismiss = { configTarget = null })
    }
    deleteTarget?.let { id ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(t("删除该配置？", "刪除此設定？", "Remove this provider?", "この設定を削除しますか？", "¿Eliminar proveedor?", "Supprimer ce fournisseur ?")) },
            text = { Text(t("将同时删除本机加密保存的 API Key，删除后相关 AI 功能不可用。", "將同時刪除本機加密儲存的 API Key，刪除後相關 AI 功能將無法使用。", "The encrypted API Key will be removed from this device and AI features using it will stop working.", "暗号化保存された API Key も端末から削除されます。", "Se eliminará la API Key cifrada de este dispositivo.", "La clé API chiffrée sera supprimée de l'appareil.")) },
            confirmButton = {
                TextButton(onClick = feedbackClick { viewModel.deleteProvider(id); deleteTarget = null }) {
                    Text(t("删除", "刪除", "Delete", "削除", "Eliminar", "Supprimer"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = feedbackClick { deleteTarget = null }) { Text(t("取消", "取消", "Cancel", "キャンセル", "Cancelar", "Annuler")) } }
        )
    }
}

// ==================== components ====================

@Composable
private fun StatusCard(chatLabel: String?, visionLabel: String?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(t("当前 AI 配置", "目前 AI 設定", "Active AI Setup", "現在の AI 設定", "Configuración activa", "Configuration active"),
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.height(10.dp))
            StatusRow("💬", t("文本模型", "文字模型", "Chat", "テキスト", "Texto", "Texte"),
                chatLabel ?: t("未配置 — AI 顾问/文字识别不可用", "未設定 — AI 顧問/文字辨識不可用", "Not set — AI chat & text parser disabled", "未設定 — AIチャット/テキスト入力不可", "Sin configurar — chat/texto inactivos", "Non défini — chat et texte inactifs"))
            Spacer(Modifier.height(6.dp))
            StatusRow("👁️", t("视觉模型", "視覺模型", "Vision", "画像認識", "Visión", "Vision"),
                visionLabel ?: t("未配置 — 拍照识食不可用", "未設定 — 拍照辨識不可用", "Not set — photo meal scan disabled", "未設定 — 写真スキャン不可", "Sin configurar — escaneo inactivo", "Non défini — scan photo inactif"))
        }
    }
}

@Composable
private fun StatusRow(emoji: String, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(emoji)
        Spacer(Modifier.width(8.dp))
        Text("$label: ", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
private fun SlotChip(label: String) {
    Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)) {
        Text(label, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun UsageCard(usage: com.shiji.core.ai.usage.AiUsageTracker.UsageSummary) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
        Column(Modifier.padding(16.dp)) {
            Text("📊 ${t("本月用量", "本月用量", "Monthly Usage", "今月の利用量", "Uso mensual", "Utilisation du mois")}",
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                UsageStat("${usage.totalCalls}", t("调用次数", "呼叫次數", "Calls", "回数", "Llamadas", "Appels"))
                UsageStat(if (usage.totalCalls > 0) "${usage.successCalls * 100 / usage.totalCalls}%" else "—", t("成功率", "成功率", "Success", "成功率", "Éxito", "Succès"))
                UsageStat(formatTokens(usage.inputTokens + usage.outputTokens), t("Token 消耗", "Token 消耗", "Tokens", "トークン", "Tokens", "Jetons"))
            }
        }
    }
}

@Composable
private fun UsageStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun formatTokens(tokens: Long): String = when {
    tokens >= 1_000_000 -> "%.1fM".format(tokens / 1_000_000.0)
    tokens >= 1_000 -> "%.1fK".format(tokens / 1_000.0)
    else -> tokens.toString()
}

// ==================== configure dialog ====================

@Composable
private fun ConfigureProviderDialog(
    spec: ProviderCatalog.ProviderSpec,
    existing: AiProviderEntity?,
    viewModel: AiSettingsViewModel,
    onDismiss: () -> Unit
) {
    var apiKey by remember(spec, existing) { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var baseUrl by remember(spec, existing) { mutableStateOf(existing?.baseUrl?.ifBlank { spec.baseUrl } ?: spec.baseUrl) }
    var chatModel by remember(spec, existing) { mutableStateOf(existing?.defaultChatModel?.ifBlank { spec.defaultChatModel } ?: spec.defaultChatModel) }
    var visionModel by remember(spec, existing) {
        mutableStateOf(existing?.defaultVisionModel?.ifBlank { spec.defaultVisionModel ?: "" } ?: (spec.defaultVisionModel ?: ""))
    }
    val testState by viewModel.testState.collectAsStateWithLifecycle()
    val hasKey = existing != null || apiKey.isNotBlank()

    AlertDialog(
        onDismissRequest = { viewModel.resetTestState(); onDismiss() },
        title = { Text("${t("配置", "設定", "Configure", "設定:", "Configurar", "Configurer")} ${spec.localizedName()}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = apiKey, onValueChange = { apiKey = it; viewModel.resetTestState() },
                    label = {
                        Text(
                            if (existing != null) t("API Key（留空保留原 Key）", "API Key（留空保留原金鑰）", "API Key (leave blank to keep)", "API Key（空欄で現在のまま）", "API Key (vacío para conservar)", "Clé API (vide = conserver)")
                            else "API Key"
                        )
                    },
                    placeholder = {
                        Text(
                            if (existing != null) t("已保存，如需更换请输入新 Key", "已儲存，如需更換請輸入新金鑰", "Saved — enter a new key to replace", "保存済み・変更する場合は新しいキーを入力", "Guardada — escribe otra para cambiar", "Enregistrée — saisir pour remplacer")
                            else spec.keyHint
                        )
                    },
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = feedbackClick { showKey = !showKey }) {
                            Icon(if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, t("显示/隐藏", "顯示/隱藏", "Show/Hide", "表示切替", "Mostrar/Ocultar", "Afficher/Masquer"))
                        }
                    },
                    singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))

                if (spec.isCustom) {
                    OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it; viewModel.resetTestState() },
                        label = { Text(t("接口地址 (Base URL)", "介面位址 (Base URL)", "Base URL", "エンドポイント URL", "URL base", "URL de base")) },
                        placeholder = { Text("https://api.openai.com/v1") },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))
                }

                OutlinedTextField(value = chatModel, onValueChange = { chatModel = it },
                    label = { Text(t("文本模型", "文字模型", "Chat Model", "テキストモデル", "Modelo de texto", "Modèle texte")) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))

                OutlinedTextField(value = visionModel, onValueChange = { visionModel = it },
                    label = { Text(t("视觉模型（拍照识图用，留空不启用）", "視覺模型（拍照辨識用，留空不啟用）", "Vision Model (optional, for photos)", "画像認識モデル（任意・空欄で無効）", "Modelo visual (opcional, para fotos)", "Modèle vision (optionnel, pour photos)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = feedbackClick {
                        viewModel.testConnection(
                            providerId = spec.id,
                            baseUrl = if (spec.isCustom) baseUrl else spec.baseUrl,
                            apiKey = apiKey,
                            model = chatModel.ifBlank { spec.defaultChatModel })
                    },
                        enabled = hasKey && (!spec.isCustom || baseUrl.isNotBlank())
                                && testState !is AiSettingsViewModel.TestState.Testing,
                        shape = RoundedCornerShape(12.dp)) {
                        Text(
                            if (testState is AiSettingsViewModel.TestState.Testing) t("测试中...", "測試中...", "Testing...", "テスト中...", "Probando...", "Test...")
                            else "🔌 ${t("测试连接", "測試連線", "Test Connection", "接続テスト", "Probar conexión", "Tester")}"
                        )
                    }
                    when (val s = testState) {
                        is AiSettingsViewModel.TestState.Success ->
                            Text("✅ ${t("连接成功", "連線成功", "Connected", "接続成功", "Conectado", "Connecté")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary)
                        is AiSettingsViewModel.TestState.Failed ->
                            Text("❌ ${s.message.take(90)}", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error)
                        else -> Unit
                    }
                }

                Text(t("Key 仅加密存储在本机，不会上传到任何服务器。", "金鑰僅加密儲存在本機，不會上傳到任何伺服器。", "Keys are encrypted locally and never uploaded to our servers.", "キーは端末内に暗号化保存され、外部サーバーへは送信されません。", "Tu clave se cifra en tu dispositivo y nunca se sube a servidores externos.", "Votre clé reste chiffrée localement et n'est jamais envoyée ailleurs."),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
        },
        confirmButton = {
            Button(onClick = feedbackClick {
                viewModel.saveProvider(spec = spec, apiKey = apiKey, baseUrl = baseUrl,
                    chatModel = chatModel, visionModel = visionModel.ifBlank { null },
                    onDone = { viewModel.resetTestState(); onDismiss() })
            }, enabled = hasKey && (!spec.isCustom || baseUrl.isNotBlank())) {
                Text(t("保存", "儲存", "Save", "保存", "Guardar", "Enregistrer"))
            }
        },
        dismissButton = {
            TextButton(onClick = feedbackClick { viewModel.resetTestState(); onDismiss() }) {
                Text(t("取消", "取消", "Cancel", "キャンセル", "Cancelar", "Annuler"))
            }
        }
    )
}
