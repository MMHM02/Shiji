package com.shiji.app.ui.theme

import com.shiji.app.ui.components.feedbackClick

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shiji.app.R
import com.shiji.app.ui.profile.AccountViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import java.util.Locale
import kotlin.math.roundToInt
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shiji.app.ui.i18n.t

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ThemeSelectionScreen(
    account: AccountViewModel, darkMode: Boolean, support: Boolean = false,
    back: () -> Unit, onSupport: () -> Unit, onLogin: () -> Unit
) {
    val state by account.state.collectAsStateWithLifecycle()
    val unlocked = account.colorsAvailable
    val applied = account.themeAccent?.name
    var preset by rememberSaveable { mutableStateOf(applied?.takeUnless { it.startsWith("#") } ?: ThemeAccent.Lemon.name) }
    var custom by rememberSaveable { mutableStateOf(applied?.startsWith("#") == true) }
    var hex by rememberSaveable { mutableStateOf(applied?.takeIf { it.startsWith("#") } ?: "#4682D6") }
    val chosen = remember(custom, hex, preset) {
        if (custom) ThemeAccent.custom(hex) else ThemeAccent.fromStored(preset)
    }
    LaunchedEffect(state.username) { if (state.username != null) account.refreshTheme() }
    Scaffold(topBar = {
        TopAppBar(title = { Text(if (support) t("支持食记", "支持食記", "Support ShiJi", "食記を支援", "Apoyar a ShiJi", "Soutenir ShiJi") else t("外观配色", "外觀配色", "Appearance", "テーマカラー", "Apariencia", "Apparence")) },
            navigationIcon = { IconButton(onClick = feedbackClick(back)) { Icon(Icons.Default.ArrowBack, t("返回", "返回", "Back", "戻る", "Volver", "Retour")) } })
    }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            val previewTheme = chosen ?: ThemeAccent.Lemon
            val colors = applyAppearanceTones(previewTheme.applyTo(baseShiJiColors(darkMode), darkMode),
                account.appearanceTones, darkMode)
            Surface(shape = RoundedCornerShape(22.dp), color = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (support) Text("🍋🥤", style = MaterialTheme.typography.titleLarge)
                    else if (previewTheme == ThemeAccent.TransFlag) FlagSwatches(
                        Modifier.width(76.dp).height(27.dp)
                    )
                    Text(
                        if (support) t("请作者喝杯柠檬水", "請作者喝杯檸檬水", "Buy the author a lemonade", "開発者にレモネードを贈る", "Invita una limonada", "Offrir une citronnade")
                        else if (custom) t("自定义", "自訂", "Custom", "カスタム", "Personalizado", "Personnalisé")
                        else chosen?.localizedLabel().orEmpty(),
                        style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (support) t("¥4 · 一次付费解锁外观配色", "¥4 · 一次付費解鎖外觀配色", "¥4 · One-time unlock for custom themes", "¥4 · 一度きりでテーマ機能を解放", "¥4 · Pago único para desbloquear temas", "4 ¥ · Déblocage unique des thèmes")
                        else t("预览导航高亮、按钮和卡片的配色", "預覽導覽高亮、按鈕與卡片的配色", "Preview navigation, buttons, and card tones", "ナビ・ボタン・カードの色合いをプレビュー", "Vista previa de navegación, botones y tarjetas", "Aperçu de la navigation, boutons et cartes"),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (!support) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(shape = CircleShape, color = colors.primary, contentColor = colors.onPrimary) {
                                Text(t("主色", "主色", "Primary", "メイン", "Primario", "Principal"), Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                            Surface(shape = CircleShape, color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer) {
                                Text(t("辅助色", "輔助色", "Secondary", "サブ", "Secundario", "Secondaire"), Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                            Surface(shape = CircleShape, color = colors.tertiaryContainer, contentColor = colors.onTertiaryContainer) {
                                Text(t("点缀色", "點綴色", "Tertiary", "アクセント", "Terciario", "Tertiaire"), Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                        }
                    }
                }
            }
            if (support) {
                if (unlocked) Text(t("外观配色已解锁。", "外觀配色已解鎖。", "Appearance customization unlocked.", "テーマカラー機能は解放済みです。", "Temas desbloqueados.", "Apparence débloquée."), style = MaterialTheme.typography.titleMedium)
                else if (state.username == null) {
                    Text(t("登录后付款，主题色将解锁到你的食记账号。", "登入後付款，主題色將解鎖到你的食記帳號。", "Sign in first so your unlock binds to your ShiJi account.", "アカウントに紐づけるため先にログインしてください。", "Inicia sesión para vincular el desbloqueo a tu cuenta.", "Connectez-vous pour lier le déblocage à votre compte."))
                    Button(onClick = feedbackClick(onLogin)) { Text(t("登录食记", "登入食記", "Sign In", "ログイン", "Iniciar sesión", "Se connecter")) }
                } else {
                    AlipayRequest(account, state.username.orEmpty())
                }
            } else {
                ThemeAccent.presets.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { accent ->
                            FilterChip(selected = !custom && preset == accent.name, onClick = feedbackClick {
                                preset = accent.name
                                custom = false
                            },
                                modifier = Modifier.weight(1f), label = { Text(accent.localizedLabel()) },
                                leadingIcon = {
                                    if (accent == ThemeAccent.TransFlag) FlagSwatches(Modifier.width(20.dp).height(14.dp))
                                    else Box(Modifier.size(16.dp).clip(CircleShape)
                                        .background(if (darkMode) accent.dark else accent.light))
                                })
                        }
                    }
                }
                FilterChip(selected = custom, onClick = feedbackClick { custom = !custom },
                    label = { Text(t("自定义", "自訂", "Custom", "カスタム", "Personalizado", "Personnalisé")) })
                if (custom) CustomThemeColor(hex, onColor = { hex = it })
                if (unlocked) {
                    Button(onClick = feedbackClick { account.selectAccent(chosen) }, enabled = chosen != null, modifier = Modifier.fillMaxWidth()) {
                        Text(t("应用主题色", "套用主題色", "Apply Theme", "テーマを適用", "Aplicar tema", "Appliquer le thème"))
                    }
                    TextButton(onClick = feedbackClick { account.selectAccent(null) }) {
                        Text(t("恢复默认主题", "恢復預設主題", "Reset Default", "デフォルトに戻す", "Restablecer", "Réinitialiser"))
                    }
                } else {
                    Button(onClick = feedbackClick(onSupport), modifier = Modifier.fillMaxWidth()) {
                        Text(t("支持作者 · 解锁外观配色", "支持作者 · 解鎖外觀配色", "Support Author · Unlock Themes", "作者を支援してテーマを解放", "Apoyar y desbloquear temas", "Soutenir et débloquer"))
                    }
                }
                PaletteOptions(account, previewTheme, unlocked, darkMode, onSupport)
                AppearanceOptions(account, unlocked, darkMode, onSupport)
            }
        }
    }
}

@Composable
private fun FlagSwatches(modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(5.dp))) {
        transFlagSwatches.forEach { stripe ->
            Box(Modifier.fillMaxWidth().weight(1f).background(stripe))
        }
    }
}

@Composable
private fun PaletteOptions(
    account: AccountViewModel, theme: ThemeAccent, unlocked: Boolean, darkMode: Boolean, onSupport: () -> Unit
) {
    var tone by rememberSaveable { mutableStateOf(AppearanceTone.Secondary) }
    var draft by rememberSaveable(tone, account.appearanceTones[tone]) {
        mutableStateOf(account.appearanceTones[tone] ?: tone.suggestedHex)
    }
    val candidate = remember(draft) { ThemeAccent.custom(draft) }
    val live = remember(theme, tone, draft, darkMode, account.appearanceTones) {
        applyAppearanceTones(theme.applyTo(baseShiJiColors(darkMode), darkMode),
            account.appearanceTones + (tone to draft), darkMode)
    }
    HorizontalDivider()
    Text(t("自定义配色", "自訂配色", "Custom Palette", "カスタムカラー", "Paleta personalizada", "Palette personnalisée"),
        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppearanceTone.entries.forEach { option ->
            FilterChip(selected = tone == option, onClick = feedbackClick { tone = option }, label = { Text(option.localizedLabel()) })
        }
    }
    val previewFill = when (tone) {
        AppearanceTone.Secondary -> live.secondaryContainer
        AppearanceTone.Tertiary -> live.tertiaryContainer
        AppearanceTone.Background -> live.background
        AppearanceTone.Surface -> live.surface
        AppearanceTone.Navigation -> candidate?.let { if (darkMode) it.darkTint else it.tint } ?: live.primaryContainer
    }
    val previewInk = when (tone) {
        AppearanceTone.Secondary -> live.onSecondaryContainer
        AppearanceTone.Tertiary -> live.onTertiaryContainer
        AppearanceTone.Background -> live.onBackground
        AppearanceTone.Surface -> live.onSurface
        AppearanceTone.Navigation -> candidate?.let { if (darkMode) it.dark else it.light } ?: live.onPrimaryContainer
    }
    val previewShape = RoundedCornerShape(16.dp)
    Surface(Modifier.fillMaxWidth().border(1.dp, live.outlineVariant.copy(alpha = .55f), previewShape),
        shape = previewShape, color = previewFill, contentColor = previewInk) {
        Text("${tone.localizedLabel()} ${t("预览", "預覽", "Preview", "プレビュー", "Vista previa", "Aperçu")}",
            Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
    CustomThemeColor(draft) { draft = it }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = feedbackClick {
            if (unlocked) account.selectAppearanceTone(tone, draft) else onSupport()
        }, enabled = candidate != null) {
            Text(if (unlocked) t("应用配色", "套用配色", "Apply Color", "色を適用", "Aplicar color", "Appliquer")
            else t("赞助解锁", "贊助解鎖", "Unlock", "解放する", "Desbloquear", "Débloquer"))
        }
        if (unlocked && tone in account.appearanceTones) {
            TextButton(onClick = feedbackClick { account.selectAppearanceTone(tone, null) }) {
                Text(t("恢复主题配色", "恢復主題配色", "Reset Tone", "デフォルトに戻す", "Restablecer", "Réinitialiser"))
            }
        }
    }
}

@Composable
private fun AppearanceOptions(account: AccountViewModel, unlocked: Boolean, darkMode: Boolean, onSupport: () -> Unit) {
    var metric by rememberSaveable { mutableStateOf(MetricColor.Calories) }
    var draft by rememberSaveable(metric, account.metricColors[metric]) {
        mutableStateOf(account.metricColors[metric] ?: metric.suggestedHex)
    }
    var icon by rememberSaveable(account.launcherColor) { mutableStateOf(account.launcherColor) }
    val preview = remember(draft, darkMode) {
        ThemeAccent.custom(draft)?.let { if (darkMode) it.dark else it.light }
    }
    HorizontalDivider()
    Text(t("指标颜色", "指標顏色", "Metric Colors", "指標カラー", "Colores de métricas", "Couleurs des métriques"),
        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    MetricColor.entries.chunked(3).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { item ->
                FilterChip(selected = metric == item, onClick = feedbackClick { metric = item },
                    label = { Text(item.localizedLabel(), maxLines = 1) }, modifier = Modifier.weight(1f))
            }
        }
    }
    if (preview != null) {
        LinearProgressIndicator(progress = { .68f }, modifier = Modifier.fillMaxWidth(), color = preview)
    }
    CustomThemeColor(draft) { draft = it }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = feedbackClick {
            if (unlocked) account.selectMetricColor(metric, draft) else onSupport()
        }, enabled = preview != null) {
            Text(if (unlocked) "${t("应用", "套用", "Apply", "適用:", "Aplicar", "Appliquer")} ${metric.localizedLabel()}"
            else t("赞助解锁", "贊助解鎖", "Unlock", "解放する", "Desbloquear", "Débloquer"))
        }
        if (unlocked && account.metricColors.containsKey(metric)) {
            TextButton(onClick = feedbackClick { account.selectMetricColor(metric, null) }) {
                Text(t("恢复默认", "恢復預設", "Reset", "リセット", "Restablecer", "Réinitialiser"))
            }
        }
    }
    HorizontalDivider()
    Text(t("桌面图标", "桌面圖示", "App Icon", "アプリアイコン", "Icono de app", "Icône de l'app"),
        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    val context = LocalContext.current
    var presetIconMessage by remember { mutableStateOf<String?>(null) }
    LauncherColor.entries.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { option ->
                val preview = remember(option, context) {
                    checkNotNull(context.getDrawable(option.icon)).toBitmap(144, 144).asImageBitmap()
                }
                FilterChip(selected = icon == option, onClick = feedbackClick { icon = option; presetIconMessage = null },
                    label = { Text(option.localizedLabel()) }, modifier = Modifier.weight(1f),
                    leadingIcon = { Image(preview, null, Modifier.size(30.dp)) })
            }
        }
    }
    val iconSwitchedMsg = t(
        "已切换为「${icon.localizedLabel()}」图标。部分手机桌面会缓存旧图标，可点下方直接添加新图标到桌面。",
        "已切換為「${icon.localizedLabel()}」圖示。部分手機桌面會快取舊圖示，可點下方直接新增新圖示到桌面。",
        "Switched icon to \"${icon.localizedLabel()}\". If your launcher caches old icons, tap below to add a shortcut.",
        "「${icon.localizedLabel()}」アイコンに切り替えました。反映されない場合は下からショートカットを追加してください。",
        "Icono cambiado a «${icon.localizedLabel()}». Si no cambia, añade un acceso directo abajo.",
        "Icône changée en « ${icon.localizedLabel()} ». Ajoutez un raccourci ci-dessous si besoin."
    )
    val iconRequestedMsg = t(
        "已请求切换「${icon.localizedLabel()}」图标，如桌面未刷新可点下方直接添加到桌面。",
        "已請求切換「${icon.localizedLabel()}」圖示，如桌面未重新整理可點下方直接新增到桌面。",
        "Requested \"${icon.localizedLabel()}\" icon. You can also pin it directly below.",
        "「${icon.localizedLabel()}」への切り替えをリクエストしました。",
        "Se solicitó cambiar el icono a «${icon.localizedLabel()}».",
        "Changement vers « ${icon.localizedLabel()} » demandé."
    )
    val iconFailedMsg = t("桌面图标切换失败，请重试。", "桌面圖示切換失敗，請重試。", "Failed to switch app icon.", "アイコン切り替えに失敗しました。", "No se pudo cambiar el icono.", "Échec du changement d'icône.")
    val pinReqMsg = t("已提交「${icon.localizedLabel()}」到桌面，请在系统弹窗确认（若未弹出请在系统设置允许桌面快捷方式）。", "已提交「${icon.localizedLabel()}」到桌面，請在系統彈窗確認。", "Requested shortcut for \"${icon.localizedLabel()}\". Confirm in the system prompt if shown.", "ホーム画面への追加をリクエストしました。", "Acceso directo solicitado para «${icon.localizedLabel()}».", "Raccourci demandé pour « ${icon.localizedLabel()} ».")
    val pinUpdatedMsg = t("已更新桌面上的「${icon.localizedLabel()}」图标。", "已更新桌面上的「${icon.localizedLabel()}」圖示。", "Updated pinned icon for \"${icon.localizedLabel()}\".", "ホーム画面のアイコンを更新しました。", "Icono fijado actualizado para «${icon.localizedLabel()}».", "Icône épinglée mise à jour pour « ${icon.localizedLabel()} ».")
    val pinUnsupportedMsg = t("已切换应用图标，但当前桌面不支持固定快捷方式，可从应用抽屉重新拖出。", "已切換應用圖示，但目前桌面不支援釘選捷徑。", "App icon switched; this launcher doesn't support pinning shortcuts automatically.", "アイコンは変更されましたが、現在のランチャーはショートカット追加非対応です。", "Icono cambiado; tu lanzador no admite accesos directos fijados.", "Icône modifiée ; ce lanceur ne gère pas l'épinglage automatique.")
    Button(onClick = feedbackClick {
        if (unlocked) {
            presetIconMessage = runCatching {
                account.selectLauncherColor(icon)
                LauncherColor.active(context)
            }.fold(
                onSuccess = { active -> if (active == icon) iconSwitchedMsg else iconRequestedMsg },
                onFailure = { iconFailedMsg }
            )
        } else onSupport()
    }, modifier = Modifier.fillMaxWidth()) {
        Text(if (unlocked) t("应用桌面图标", "套用桌面圖示", "Apply App Icon", "アイコンを適用", "Aplicar icono", "Appliquer l'icône")
        else t("赞助解锁", "贊助解鎖", "Unlock", "解放する", "Desbloquear", "Débloquer"))
    }
    if (unlocked) {
        OutlinedButton(onClick = feedbackClick {
            runCatching { account.selectLauncherColor(icon) }
            val pinResult = runCatching { pinPresetLauncherIcon(context, icon) }
                .getOrDefault(CustomIconPinResult.UNSUPPORTED)
            presetIconMessage = when (pinResult) {
                CustomIconPinResult.REQUESTED -> pinReqMsg
                CustomIconPinResult.UPDATED -> pinUpdatedMsg
                CustomIconPinResult.UNSUPPORTED -> pinUnsupportedMsg
            }
        }, modifier = Modifier.fillMaxWidth()) {
            Text(t("发送「${icon.localizedLabel()}」图标到桌面", "傳送「${icon.localizedLabel()}」圖示到桌面", "Add \"${icon.localizedLabel()}\" to Home Screen", "「${icon.localizedLabel()}」をホームに追加", "Añadir «${icon.localizedLabel()}» al inicio", "Ajouter « ${icon.localizedLabel()} » à l'accueil"))
        }
    }
    presetIconMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    var customizingIcon by rememberSaveable { mutableStateOf(false) }
    var iconHex by rememberSaveable {
        mutableStateOf(context.getSharedPreferences("launcher_appearance", android.content.Context.MODE_PRIVATE)
            .getString("custom_hex", "#559846") ?: "#559846")
    }
    var iconMessage by remember { mutableStateOf<String?>(null) }
    var showAppSettingsButton by remember { mutableStateOf(false) }
    var pinnedCustom by remember(context) { mutableStateOf(hasPinnedCustomLauncherIcon(context)) }
    TextButton(onClick = feedbackClick {
        if (unlocked) customizingIcon = !customizingIcon else onSupport()
    }) { Text(t("自定义图标颜色", "自訂圖示顏色", "Custom Icon Color", "カスタムアイコン色", "Color de icono propio", "Icône couleur personnalisée")) }
    if (customizingIcon && unlocked) {
        Text(t("自定义颜色会通过系统快捷方式放到桌面。", "自訂顏色會透過系統捷徑放到桌面。", "Custom colors are placed on your home screen as a shortcut.", "カスタム色はシステムショートカットとしてホーム画面に追加されます。", "Los colores personalizados se añaden como acceso directo.", "La couleur personnalisée est ajoutée via un raccourci."),
            style = MaterialTheme.typography.bodySmall)
        val valid = ThemeAccent.custom(iconHex) != null
        if (valid) {
            val artwork = remember(context, iconHex) { customLauncherArtwork(context, iconHex).asImageBitmap() }
            Image(artwork, t("自定义食记图标", "自訂食記圖示", "Custom icon", "カスタムアイコン", "Icono personalizado", "Icône personnalisée"),
                Modifier.size(58.dp).clip(RoundedCornerShape(16.dp)))
        }
        CustomThemeColor(iconHex) { iconHex = it; iconMessage = null; showAppSettingsButton = false }
        val customPinReq = t("已提交桌面图标，请在系统弹窗中确认。若未弹出，请确认系统允许「桌面快捷方式」权限。", "已提交桌面圖示，請在系統彈窗確認。", "Shortcut submitted — confirm in system dialog if prompted.", "ショートカットを追加しました。システムダイアログで確認してください。", "Acceso directo enviado; confirma en el diálogo del sistema.", "Raccourci soumis ; confirmez si le système le demande.")
        val customPinUpdated = t("已更新桌面上的自定义图标。若桌面未变化或已删除，可点右侧重新添加。", "已更新桌面上的自訂圖示。", "Updated custom shortcut icon on home screen.", "カスタムアイコンを更新しました。", "Icono personalizado actualizado.", "Icône personnalisée mise à jour.")
        val customPinUnsupported = t("当前桌面无法添加自定义图标，请在系统设置中开启「桌面快捷方式」权限。", "目前桌面無法新增自訂圖示，請在系統設定開啟捷徑權限。", "Unable to pin shortcut — enable Home screen shortcuts in App Info.", "追加できません。設定からホーム画面へのショートカット権限を許可してください。", "No se pudo fijar el icono; activa el permiso en Ajustes.", "Impossible d'épingler ; activez les raccourcis dans les paramètres.")
        val rePinReq = t("已发起重新添加到桌面，请在系统弹窗中确认。", "已發起重新新增到桌面，請確認。", "Re-pin request sent — confirm in system prompt.", "再追加をリクエストしました。", "Solicitud de re-anclaje enviada.", "Nouvel épinglage demandé.")
        val rePinUpdated = t("已更新桌面上的自定义图标。", "已更新桌面上的自訂圖示。", "Custom icon updated.", "カスタムアイコンを更新しました。", "Icono personalizado actualizado.", "Icône personnalisée mise à jour.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = valid, onClick = feedbackClick {
                val result = runCatching { pinCustomLauncherIcon(context, iconHex) }
                    .getOrDefault(CustomIconPinResult.UNSUPPORTED)
                if (result != CustomIconPinResult.UNSUPPORTED) {
                    context.getSharedPreferences("launcher_appearance", android.content.Context.MODE_PRIVATE)
                        .edit().putString("custom_hex", iconHex).apply()
                }
                pinnedCustom = hasPinnedCustomLauncherIcon(context)
                showAppSettingsButton = result == CustomIconPinResult.UNSUPPORTED
                iconMessage = when (result) {
                    CustomIconPinResult.REQUESTED -> customPinReq
                    CustomIconPinResult.UPDATED -> customPinUpdated
                    CustomIconPinResult.UNSUPPORTED -> customPinUnsupported
                }
            }) { Text(t("添加或更新桌面图标", "新增或更新桌面圖示", "Pin / Update Icon", "追加・更新する", "Fijar / Actualizar", "Épingler / Mettre à jour")) }
            if (pinnedCustom) {
                OutlinedButton(enabled = valid, onClick = feedbackClick {
                    val result = runCatching { pinCustomLauncherIcon(context, iconHex, forceNewPin = true) }
                        .getOrDefault(CustomIconPinResult.UNSUPPORTED)
                    if (result != CustomIconPinResult.UNSUPPORTED) {
                        context.getSharedPreferences("launcher_appearance", android.content.Context.MODE_PRIVATE)
                            .edit().putString("custom_hex", iconHex).apply()
                    }
                    pinnedCustom = hasPinnedCustomLauncherIcon(context)
                    showAppSettingsButton = result == CustomIconPinResult.UNSUPPORTED
                    iconMessage = when (result) {
                        CustomIconPinResult.REQUESTED -> rePinReq
                        CustomIconPinResult.UPDATED -> rePinUpdated
                        CustomIconPinResult.UNSUPPORTED -> customPinUnsupported
                    }
                }) { Text(t("重新添加", "重新新增", "Re-add", "再追加", "Re-añadir", "Réajouter")) }
            }
        }
        iconMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        if (showAppSettingsButton) {
            TextButton(onClick = feedbackClick {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                    )
                }
            }) { Text(t("打开应用权限设置", "開啟應用權限設定", "Open App Settings", "アプリ設定を開く", "Abrir ajustes de app", "Ouvrir paramètres")) }
        }
    }

}

@Composable
private fun CustomThemeColor(hex: String, onColor: (String) -> Unit) {
    val rgb = hex.removePrefix("#").takeIf { it.length == 6 }?.toIntOrNull(16)
    OutlinedTextField(hex, { input ->
        onColor("#" + input.filter { it in "0123456789abcdefABCDEF" }.take(6).uppercase(Locale.ROOT))
    }, label = { Text(t("HEX 色值", "HEX 色碼", "HEX Color", "HEX カラー", "Color HEX", "Couleur HEX")) }, singleLine = true, isError = rgb == null,
        supportingText = {
            Text(
                if (rgb == null) t("输入 6 位十六进制字符", "輸入 6 位十六進位字元", "Enter 6 hex digits", "6桁の16進数を入力", "Introduce 6 caracteres hex", "Saisissez 6 chiffres hexa")
                else t("滑动色条或输入色值", "滑動色條或輸入色碼", "Use sliders or enter hex", "スライダーまたはコードで調整", "Ajusta con barras o código", "Glissez ou saisissez le code")
            )
        },
        modifier = Modifier.fillMaxWidth())
    val sliderRgb = rgb ?: 0x4682D6
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(16.dp).clip(CircleShape).background(Color(0xFF000000 or sliderRgb.toLong())))
        Text(t("原始色值", "原始色碼", "Preview", "プレビュー", "Vista previa", "Aperçu"))
    }
    listOf(
        t("红", "紅", "R", "赤", "R", "R") to 16,
        t("绿", "綠", "G", "緑", "V", "V") to 8,
        t("蓝", "藍", "B", "青", "A", "B") to 0
    ).forEach { (channel, shift) ->
        val value = (sliderRgb shr shift) and 0xFF
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(channel, modifier = Modifier.width(24.dp))
            Slider(value = value.toFloat(), onValueChange = { component ->
                val updated = (sliderRgb and (0xFF shl shift).inv()) or (component.roundToInt() shl shift)
                onColor(String.format(Locale.ROOT, "#%06X", updated))
            }, valueRange = 0f..255f, modifier = Modifier.weight(1f))
            Text(value.toString(), modifier = Modifier.width(32.dp))
        }
    }
}

@Composable
private fun AlipayRequest(account: AccountViewModel, username: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var receipt by remember { mutableStateOf("") }
    var editingReceipt by remember { mutableStateOf(false) }
    var exportStatus by remember { mutableStateOf<String?>(null) }
    val qrSavedMsg = t("已保存，可以在支付宝扫一扫中从相册选图。", "已儲存，可在支付寶掃一掃從相簿選圖。", "Saved — select this QR code in Alipay Scan from Gallery.", "保存しました。Alipay で読み取れます。", "Guardado — puedes escanearlo en Alipay.", "Enregistré — scannez-le dans Alipay.")
    val qrFailedMsg = t("保存失败，请重试。", "儲存失敗，請重試。", "Save failed — retry.", "保存に失敗しました。", "Error al guardar.", "Échec de sauvegarde.")
    val saveImage = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null) scope.launch {
            exportStatus = withContext(Dispatchers.IO) {
                try {
                    val output = context.contentResolver.openOutputStream(uri) ?: throw IOException()
                    output.use { stream ->
                        context.resources.openRawResource(R.raw.lemonade_alipay).use { it.copyTo(stream) }
                    }
                    qrSavedMsg
                } catch (_: IOException) { qrFailedMsg }
            }
        }
    }
    if (account.themeStatus == "pending" && !editingReceipt) {
        Text(t("已提交，预计 1–3 个工作日内审核。", "已提交，預計 1–3 個工作天內審核。", "Submitted — review takes 1–3 business days.", "申請済みです（通常 1〜3 営業日で確認）。", "Enviado — revisión en 1–3 días hábiles.", "Soumis — vérification sous 1 à 3 jours."),
            style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = feedbackClick { account.refreshTheme() }, enabled = !account.themeBusy) {
            Text(t("刷新解锁状态", "重新整理狀態", "Refresh Status", "状態を確認", "Actualizar estado", "Actualiser"))
        }
        TextButton(onClick = feedbackClick { editingReceipt = true }, enabled = !account.themeBusy) {
            Text(t("更正交易单号", "更正交易單號", "Edit Transaction ID", "取引番号を修正", "Corregir número", "Modifier le numéro"))
        }
    } else {
        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
            Text(t("付款后需人工核对，预计 1–3 个工作日解锁。", "付款後需人工核對，預計 1–3 個工作天解鎖。", "Manual verification takes 1–3 business days after payment.", "お支払い後、目視確認を経て1〜3営業日で解放されます。", "La verificación manual tarda 1–3 días hábiles.", "Validation manuelle sous 1 à 3 jours ouvrés."),
                Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        Text(t(
            "本次解锁账号：$username。扫码支付 ¥4，付款备注填写此食记用户名。付款后，从支付宝账单详情复制交易单号并在下方提交。",
            "本次解鎖帳號：$username。掃碼支付 ¥4，付款備註填寫此食記使用者名稱，再於下方提交支付寶交易單號。",
            "Unlocking account: $username. Pay ¥4 via Alipay, put \"$username\" in the payment note, then paste the transaction ID below.",
            "対象アカウント: $username。Alipay で ¥4 を支払い（メモにユーザー名を記入）、取引番号を下に入力してください。",
            "Cuenta: $username. Paga ¥4 con Alipay indicando tu usuario y pega el ID de transacción abajo.",
            "Compte : $username. Payez 4 ¥ par Alipay avec votre identifiant en note, puis collez le n° de transaction."
        ))
        val qrCode = remember(context) {
            context.resources.openRawResource(R.raw.lemonade_alipay).use {
                BitmapFactory.decodeStream(it).asImageBitmap()
            }
        }
        Image(qrCode, t("支付宝柠檬水收钱码", "支付寶檸檬水收款碼", "Alipay QR Code", "Alipay QRコード", "Código QR Alipay", "QR Code Alipay"),
            modifier = Modifier.fillMaxWidth().heightIn(max = 330.dp))
        TextButton(onClick = feedbackClick { saveImage.launch("shiji_lemonade_qr.png") }) {
            Text(t("保存收钱码", "儲存收款碼", "Save QR Code", "QRコードを保存", "Guardar código QR", "Enregistrer QR"))
        }
        exportStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        OutlinedTextField(receipt, { receipt = it.filter { c -> c in '0'..'9' }.take(64) },
            label = { Text(t("支付宝交易单号", "支付寶交易單號", "Alipay Transaction ID", "Alipay 取引番号", "ID de transacción Alipay", "N° de transaction Alipay")) },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Button(onClick = feedbackClick { account.refreshTheme(receipt); editingReceipt = false }, enabled = !account.themeBusy && receipt.length >= 8,
            modifier = Modifier.fillMaxWidth()) {
            Text(t("提交到账确认", "提交到帳確認", "Submit for Verification", "確認をリクエスト", "Enviar comprobante", "Soumettre"))
        }
    }
    account.themeError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}
