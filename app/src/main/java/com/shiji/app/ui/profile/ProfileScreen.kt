package com.shiji.app.ui.profile

import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.components.feedbackToggle
import com.shiji.app.ui.i18n.LanguagePickerSheet
import com.shiji.app.ui.i18n.currentAppLanguageSelection
import com.shiji.app.ui.i18n.currentLang
import com.shiji.app.ui.i18n.t
import com.shiji.core.common.i18n.AppLanguage
import com.shiji.core.common.i18n.AppLocale

import androidx.compose.foundation.layout.*
import com.shiji.app.navigation.TabBarClearance
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shiji.core.ai.usage.AiUsageTracker
import com.shiji.app.ui.theme.BrandGreenLight

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    userName: String = "Shawn",
    userAvatar: String = "👤",
    isDarkTheme: Boolean = false,
    appLanguage: AppLanguage = AppLocale.language,
    aiUsage: AiUsageTracker.UsageSummary = AiUsageTracker.UsageSummary(0, 0, 0, 0, emptyMap()),
    themeUnlocked: Boolean = false,
    accountContent: @Composable () -> Unit = {},
    onEditProfile: (name: String, avatar: String) -> Unit = { _, _ -> },
    onToggleDarkTheme: (Boolean) -> Unit = {},
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onNavigateToGoal: () -> Unit = {},
    onNavigateToAiSettings: () -> Unit = {},
    onNavigateToAIChat: () -> Unit = {},
    onNavigateToFoodLibrary: () -> Unit = {},
    onNavigateToDataExport: () -> Unit = {},
    onNavigateToWeight: () -> Unit = {},
    onNavigateToWater: () -> Unit = {},
    onNavigateToPrivacy: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {},
    onContact: () -> Unit = {},
    onNavigateToThemes: (support: Boolean) -> Unit = {}
) {
    var showEditDialog by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var showLanguagePicker by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val activeLang = currentLang()
    val effectiveSelection = currentAppLanguageSelection().takeIf { appLanguage == AppLocale.language } ?: appLanguage

    if (showEditDialog) {
        EditProfileDialog(
            currentName = userName,
            currentAvatar = userAvatar,
            onSave = { name, avatar -> onEditProfile(name, avatar); showEditDialog = false },
            onDismiss = { showEditDialog = false }
        )
    }

    if (showLanguagePicker) {
        LanguagePickerSheet(
            selected = effectiveSelection,
            onSelect = onSelectLanguage,
            onDismiss = { showLanguagePicker = false }
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        t("我的", "我的", "Profile", "マイページ", "Perfil", "Profil"),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()).padding(bottom = TabBarClearance),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Profile card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                onClick = feedbackClick { showEditDialog = true },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(modifier = Modifier.size(64.dp), shape = CircleShape, color = BrandGreenLight) {
                            Box(contentAlignment = Alignment.Center) {
                                AvatarContent(userAvatar)
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(userName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                t("点击编辑资料", "點擊編輯資料", "Tap to edit profile", "タップしてプロフィール編集", "Toca para editar el perfil", "Appuyer pour modifier le profil"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text("✏️", style = MaterialTheme.typography.bodySmall)
                    }

                }
            }

            Spacer(Modifier.height(24.dp))

            accountContent()
            Spacer(Modifier.height(16.dp))

            // AI
            SectionDivider(t("AI 助手", "AI 助手", "AI Assistant", "AI アシスタント", "Asistente IA", "Assistant IA"))
            SettingsItem("🤖", t("AI 营养顾问", "AI 營養顧問", "AI Nutritionist", "AI 栄養アドバイザー", "Asesor nutricional IA", "Conseiller nutrition IA"), onClick = onNavigateToAIChat)

            Spacer(Modifier.height(8.dp))

            // Health
            SectionDivider(t("健康", "健康", "Health", "ヘルスケア", "Salud", "Santé"))
            SettingsItem("⚖️", t("体重追踪", "體重追蹤", "Weight Tracker", "体重管理", "Control de peso", "Suivi du poids"), onClick = onNavigateToWeight)
            SettingsItem("💧", t("水分摄入", "水分攝取", "Water Intake", "水分摂取", "Hidratación", "Hydratation"), onClick = onNavigateToWater)

            Spacer(Modifier.height(8.dp))

            // Settings
            SectionDivider(t("设置", "設定", "Settings", "設定", "Ajustes", "Paramètres"))
            SettingsItem("🎯", t("目标设定", "目標設定", "Daily Goals", "目標設定", "Objetivos diarios", "Objectifs"), onClick = onNavigateToGoal)
            SettingsItem("🔑", t("AI 模型配置", "AI 模型設定", "AI Models", "AI モデル設定", "Modelos IA", "Modèles IA"), onClick = onNavigateToAiSettings)
            SettingsItem("📦", t("个人食物库", "個人食物庫", "Food Library", "マイ食品リスト", "Biblioteca de alimentos", "Mes aliments"), onClick = onNavigateToFoodLibrary)
            SettingsItem("🌙", t("深色模式", "深色模式", "Dark Mode", "ダークモード", "Modo oscuro", "Mode sombre"), onClick = { onToggleDarkTheme(!isDarkTheme) }, trailing = {
                Switch(checked = isDarkTheme, onCheckedChange = feedbackToggle(onToggleDarkTheme))
            })
            SettingsItem("🎨", t("外观配色", "外觀配色", "Appearance", "テーマカラー", "Apariencia", "Apparence"), onClick = { onNavigateToThemes(false) })
            SettingsItem(
                "🌐",
                t("语言", "語言", "Language", "言語", "Idioma", "Langue"),
                onClick = { showLanguagePicker = true },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (effectiveSelection == AppLanguage.SYSTEM) {
                                "${effectiveSelection.localizedLabel(activeLang)} · ${activeLang.nativeName}"
                            } else {
                                effectiveSelection.localizedLabel(activeLang)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text("›", color = MaterialTheme.colorScheme.outline)
                    }
                }
            )
            SettingsItem("📤", t("数据管理", "數據管理", "Data & Backup", "データ管理", "Datos y copias", "Données & sauvegarde"), onClick = onNavigateToDataExport)
            SettingsItem("📄", t("隐私政策", "隱私權政策", "Privacy Policy", "プライバシーポリシー", "Política de privacidad", "Confidentialité"), onClick = onNavigateToPrivacy)
            SettingsItem("💬", t("联系我们", "聯絡我們", "Contact Us", "お問い合わせ", "Contacto", "Nous contacter"), onClick = onContact)
            SettingsItem("ℹ️", t("关于食记", "關於食記", "About ShiJi", "アプリについて", "Acerca de ShiJi", "À propos de ShiJi"), onClick = onNavigateToAbout)

            Spacer(Modifier.height(24.dp))

            // Stats — live from AiUsageTracker
            SectionDivider(t("统计", "統計", "Statistics", "統計", "Estadísticas", "Statistiques"))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "📊 ${t("AI 用量统计", "AI 用量統計", "AI Usage Stats", "AI 利用統計", "Uso de IA", "Utilisation IA")}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    val callsUnit = t("次", "次", "calls", "回", "veces", "appels")
                    UsageRow(t("本月调用", "本月呼叫", "This Month", "今月の利用", "Este mes", "Ce mois"), "${aiUsage.totalCalls} $callsUnit")
                    UsageRow(t("成功", "成功", "Successful", "成功", "Exitosas", "Réussis"), "${aiUsage.successCalls} $callsUnit")
                    UsageRow(t("Token 消耗", "Token 消耗", "Tokens Used", "消費トークン", "Tokens usados", "Jetons utilisés"), formatTokens(aiUsage.inputTokens + aiUsage.outputTokens))
                }
            }
            if (!themeUnlocked) {
                Spacer(Modifier.height(24.dp))
                Surface(onClick = feedbackClick { onNavigateToThemes(true) }, shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("🍋🥤", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                t("请作者喝杯柠檬水", "請作者喝杯檸檬水", "Buy the author a lemonade", "開発者にレモネードを贈る", "Invita una limonada", "Offrir une citronnade"),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                t("¥4 · 解锁外观配色", "¥4 · 解鎖外觀配色", "¥4 · Unlock custom themes", "¥4 · テーマカラーを解放", "¥4 · Desbloquear temas", "4 ¥ · Débloquer les thèmes"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text("›", color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable private fun SectionDivider(title: String) {
    Text(title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
}

@Composable
private fun SettingsItem(icon: String, label: String, onClick: () -> Unit, trailing: @Composable (() -> Unit)? = null) {
    Surface(onClick = feedbackClick(onClick), color = MaterialTheme.colorScheme.background) {
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Surface(modifier = Modifier.size(40.dp), shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant) {
                Box(contentAlignment = Alignment.Center) { Text(icon) }
            }
            Spacer(Modifier.width(16.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f))
            if (trailing != null) trailing() else Text("›", color = MaterialTheme.colorScheme.outline)
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
}

@Composable
private fun UsageRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold)
    }
}

private fun formatTokens(tokens: Long): String = when {
    tokens >= 1_000_000 -> "%.1fM".format(tokens / 1_000_000.0)
    tokens >= 1_000 -> "%.1fK".format(tokens / 1_000.0)
    else -> tokens.toString()
}
