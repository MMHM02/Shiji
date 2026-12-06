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
import android.graphics.BitmapFactory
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
        TopAppBar(title = { Text(if (support) "支持食记" else "外观配色") },
            navigationIcon = { IconButton(onClick = feedbackClick(back)) { Icon(Icons.Default.ArrowBack, "返回") } })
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
                    Text(if (support) "请作者喝杯柠檬水" else if (custom) "自定义" else chosen?.label.orEmpty(),
                        style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(if (support) "¥4 · 一次付费解锁外观配色" else "预览导航高亮、按钮和卡片的配色",
                        style = MaterialTheme.typography.bodyMedium)
                    if (!support) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(shape = CircleShape, color = colors.primary, contentColor = colors.onPrimary) {
                                Text("主色", Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                            Surface(shape = CircleShape, color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer) {
                                Text("辅助色", Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                            Surface(shape = CircleShape, color = colors.tertiaryContainer, contentColor = colors.onTertiaryContainer) {
                                Text("点缀色", Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                            }
                        }
                    }
                }
            }
            if (support) {
                if (unlocked) Text("外观配色已解锁。", style = MaterialTheme.typography.titleMedium)
                else if (state.username == null) {
                    Text("登录后付款，主题色将解锁到你的食记账号。")
                    Button(onClick = feedbackClick(onLogin)) { Text("登录食记") }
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
                                modifier = Modifier.weight(1f), label = { Text(accent.label) },
                                leadingIcon = {
                                    if (accent == ThemeAccent.TransFlag) FlagSwatches(Modifier.width(20.dp).height(14.dp))
                                    else Box(Modifier.size(16.dp).clip(CircleShape)
                                        .background(if (darkMode) accent.dark else accent.light))
                                })
                        }
                    }
                }
                FilterChip(selected = custom, onClick = feedbackClick { custom = !custom }, label = { Text("自定义") })
                if (custom) CustomThemeColor(hex, onColor = { hex = it })
                if (unlocked) {
                    Button(onClick = feedbackClick { account.selectAccent(chosen) }, enabled = chosen != null, modifier = Modifier.fillMaxWidth()) { Text("应用主题色") }
                    TextButton(onClick = feedbackClick { account.selectAccent(null) }) { Text("恢复默认主题") }
                } else {
                    Button(onClick = feedbackClick(onSupport), modifier = Modifier.fillMaxWidth()) { Text("支持作者 · 解锁外观配色") }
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
    Text("自定义配色", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AppearanceTone.entries.forEach { option ->
            FilterChip(selected = tone == option, onClick = feedbackClick { tone = option }, label = { Text(option.label) })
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
        Text("${tone.label}预览", Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
    CustomThemeColor(draft) { draft = it }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = feedbackClick {
            if (unlocked) account.selectAppearanceTone(tone, draft) else onSupport()
        }, enabled = candidate != null) { Text(if (unlocked) "应用配色" else "赞助解锁") }
        if (unlocked && tone in account.appearanceTones) {
            TextButton(onClick = feedbackClick { account.selectAppearanceTone(tone, null) }) { Text("恢复主题配色") }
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
    Text("指标颜色", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    MetricColor.entries.chunked(3).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { item ->
                FilterChip(selected = metric == item, onClick = feedbackClick { metric = item },
                    label = { Text(item.label, maxLines = 1) }, modifier = Modifier.weight(1f))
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
            Text(if (unlocked) "应用${metric.label}配色" else "赞助解锁")
        }
        if (unlocked && account.metricColors.containsKey(metric)) {
            TextButton(onClick = feedbackClick { account.selectMetricColor(metric, null) }) { Text("恢复默认") }
        }
    }
    HorizontalDivider()
    Text("桌面图标", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    val context = LocalContext.current
    var presetIconMessage by remember { mutableStateOf<String?>(null) }
    LauncherColor.entries.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { option ->
                val preview = remember(option, context) {
                    checkNotNull(context.getDrawable(option.icon)).toBitmap(144, 144).asImageBitmap()
                }
                FilterChip(selected = icon == option, onClick = feedbackClick { icon = option; presetIconMessage = null },
                    label = { Text(option.label) }, modifier = Modifier.weight(1f),
                    leadingIcon = { Image(preview, null, Modifier.size(30.dp)) })
            }
        }
    }
    Button(onClick = feedbackClick {
        if (unlocked) {
            presetIconMessage = runCatching { account.selectLauncherColor(icon) }.fold(
                onSuccess = { "已应用到应用列表。部分桌面上的旧图标需要重新拖到桌面。" },
                onFailure = { "桌面图标切换失败，请重试。" }
            )
        } else onSupport()
    }, modifier = Modifier.fillMaxWidth()) {
        Text(if (unlocked) "应用桌面图标" else "赞助解锁")
    }
    presetIconMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    var customizingIcon by rememberSaveable { mutableStateOf(false) }
    var iconHex by rememberSaveable {
        mutableStateOf(context.getSharedPreferences("launcher_appearance", android.content.Context.MODE_PRIVATE)
            .getString("custom_hex", "#559846") ?: "#559846")
    }
    var iconMessage by remember { mutableStateOf<String?>(null) }
    TextButton(onClick = feedbackClick {
        if (unlocked) customizingIcon = !customizingIcon else onSupport()
    }) { Text("自定义图标颜色") }
    if (customizingIcon && unlocked) {
        Text("自定义颜色会通过系统快捷方式放到桌面。", style = MaterialTheme.typography.bodySmall)
        val valid = ThemeAccent.custom(iconHex) != null
        if (valid) {
            val artwork = remember(context, iconHex) { customLauncherArtwork(context, iconHex).asImageBitmap() }
            Image(artwork, "自定义食记图标", Modifier.size(58.dp).clip(RoundedCornerShape(16.dp)))
        }
        CustomThemeColor(iconHex) { iconHex = it; iconMessage = null }
        Button(enabled = valid, onClick = feedbackClick {
            val requested = runCatching { pinCustomLauncherIcon(context, iconHex) }.getOrDefault(false)
            if (requested) context.getSharedPreferences("launcher_appearance", android.content.Context.MODE_PRIVATE)
                .edit().putString("custom_hex", iconHex).apply()
            iconMessage = if (requested) "已提交桌面图标，请按系统提示确认。" else "当前桌面无法添加自定义图标。"
        }) { Text("添加或更新桌面图标") }
        iconMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    }

}

@Composable
private fun CustomThemeColor(hex: String, onColor: (String) -> Unit) {
    val rgb = hex.removePrefix("#").takeIf { it.length == 6 }?.toIntOrNull(16)
    OutlinedTextField(hex, { input ->
        onColor("#" + input.filter { it in "0123456789abcdefABCDEF" }.take(6).uppercase(Locale.ROOT))
    }, label = { Text("HEX 色值") }, singleLine = true, isError = rgb == null,
        supportingText = { Text(if (rgb == null) "输入 6 位十六进制字符" else "滑动色条或输入色值") },
        modifier = Modifier.fillMaxWidth())
    val sliderRgb = rgb ?: 0x4682D6
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(16.dp).clip(CircleShape).background(Color(0xFF000000 or sliderRgb.toLong())))
        Text("原始色值")
    }
    listOf("红" to 16, "绿" to 8, "蓝" to 0).forEach { (channel, shift) ->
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
    val qrResource = remember(context) {
        context.resources.getIdentifier("lemonade_alipay", "raw", context.packageName)
    }
    val saveImage = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        if (uri != null && qrResource != 0) scope.launch {
            exportStatus = withContext(Dispatchers.IO) {
                try {
                    val output = context.contentResolver.openOutputStream(uri) ?: throw IOException()
                    output.use { stream ->
                        context.resources.openRawResource(qrResource).use { it.copyTo(stream) }
                    }
                    "已保存，可以在支付宝扫一扫中从相册选图。"
                } catch (_: IOException) { "保存失败，请重试。" }
            }
        }
    }
    if (account.themeStatus == "pending" && !editingReceipt) {
        Text("已提交，预计 1–3 个工作日内审核。", style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = feedbackClick { account.refreshTheme() }, enabled = !account.themeBusy) { Text("刷新解锁状态") }
        TextButton(onClick = feedbackClick { editingReceipt = true }, enabled = !account.themeBusy) { Text("更正交易单号") }
    } else {
        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
            Text("付款后需人工核对，预计 1–3 个工作日解锁。", Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
        if (qrResource != 0) {
            Text("本次解锁账号：$username。扫码支付 ¥4，付款备注填写此食记用户名。付款后，从支付宝账单详情复制交易单号并在下方提交。")
            val qrCode = remember(context) {
                context.resources.openRawResource(qrResource).use {
                    BitmapFactory.decodeStream(it).asImageBitmap()
                }
            }
            Image(qrCode, "支付宝柠檬水收钱码",
                modifier = Modifier.fillMaxWidth().heightIn(max = 330.dp))
            TextButton(onClick = feedbackClick { saveImage.launch("食记柠檬水收钱码.png") }) { Text("保存收钱码") }
            exportStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        } else {
            Text("当前构建未配置收款码。已经付款时，可提交支付宝交易单号进行人工核对。")
        }
        OutlinedTextField(receipt, { receipt = it.filter { c -> c in '0'..'9' }.take(64) },
            label = { Text("支付宝交易单号") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Button(onClick = feedbackClick { account.refreshTheme(receipt); editingReceipt = false }, enabled = !account.themeBusy && receipt.length >= 8,
            modifier = Modifier.fillMaxWidth()) { Text("提交到账确认") }
    }
    account.themeError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}
