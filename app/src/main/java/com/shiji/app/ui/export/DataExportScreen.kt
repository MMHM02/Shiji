package com.shiji.app.ui.export

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shiji.app.ui.i18n.t
import com.shiji.core.common.i18n.tr
import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.components.feedbackToggle
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataExportScreen(
    onBack: () -> Unit = {},
    incomingImportUri: Uri? = null,
    onIncomingImportConsumed: () -> Unit = {},
    onAppearanceRestored: () -> Unit = {},
    viewModel: DataExportViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val screenState by viewModel.state.collectAsStateWithLifecycle()
    val uiState = screenState.uiState
    var showExportDialog by rememberSaveable { mutableStateOf(false) }
    var includeHealthInExport by rememberSaveable { mutableStateOf(false) }
    var exportPassword by remember { mutableStateOf("") }
    var exportPasswordConfirm by remember { mutableStateOf("") }
    var pendingExportPassword by remember { mutableStateOf<CharArray?>(null) }
    var importPassword by remember { mutableStateOf("") }

    val importFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importPassword = ""
            viewModel.stageImportFromUri(uri)
        }
    }
    val exportFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val pwd = pendingExportPassword
        pendingExportPassword = null
        if (uri != null) {
            viewModel.exportData(destination = uri, healthPassword = pwd)
        } else {
            pwd?.fill('\u0000')
        }
    }

    LaunchedEffect(incomingImportUri) {
        if (incomingImportUri != null) {
            importPassword = ""
            viewModel.stageImportFromUri(incomingImportUri)
            onIncomingImportConsumed()
        }
    }

    DisposableEffect(Unit) {
        onDispose { pendingExportPassword?.fill('\u0000') }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("数据管理", "資料管理", "Data Management", "データ管理", "Gestión de datos", "Gestion des données"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = feedbackClick(onBack)) { Icon(Icons.Filled.ArrowBack, t("返回", "返回", "Back", "戻る", "Atrás", "Retour")) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── Export ──
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Upload, t("导出", "匯出", "Export", "エクスポート", "Exportar", "Exporter"), tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t("📤 导出完整备份", "📤 匯出完整備份", "📤 Export Full Backup", "📤 完全バックアップを書き出す", "📤 Exportar copia completa", "📤 Exporter la sauvegarde complète"), fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (screenState.supportsHealthJournal) {
                                    t(
                                        "完整导出饮食、体征、食物库、目标、头像昵称、习惯与天数、桌面布局、外观，以及全部健康记录（药物、药物组、计划、库存、化验、体感）",
                                        "完整匯出飲食、體徵、食物庫、目標、頭像暱稱、習慣與天數、桌面版面、外觀，以及全部健康紀錄（藥物、藥物組、計畫、庫存、檢驗、體感）",
                                        "Export all meals, body metrics, food library, goals, profile, habits & streak days, home layout, appearance, and complete health logs (meds, groups, plans, stock, labs, feelings)",
                                        "食事、体格指標、食品ライブラリ、目標、プロフィール、習慣・継続日数、ホーム配置、外観、およびすべての健康記録（服薬・グループ・計画・在庫・検査・体調）を完全書き出し",
                                        "Exporta comidas, métricas, biblioteca, objetivos, perfil, hábitos, diseño, apariencia y todos los registros de salud (medicación, pautas, stock, análisis y bienestar)",
                                        "Exporte repas, mesures, bibliothèque, objectifs, profil, habitudes, disposition, apparence et tout le suivi santé (traitements, bilans, ressentis)"
                                    )
                                } else {
                                    t(
                                        "完整导出饮食、体征、食物库、目标、头像昵称、习惯与天数、桌面布局和外观",
                                        "完整匯出飲食、體徵、食物庫、目標、頭像暱稱、習慣與天數、桌面版面與外觀",
                                        "Export all meals, body metrics, food library, goals, profile, habits & streak days, home layout, and appearance",
                                        "食事、体格指標、食品ライブラリ、目標、プロフィール、習慣・継続日数、ホーム配置、外観を完全に書き出します",
                                        "Exporta comidas, métricas, biblioteca de alimentos, objetivos, perfil, hábitos, diseño y apariencia",
                                        "Exporte repas, mesures, bibliothèque alimentaire, objectifs, profil, habitudes, disposition et apparence"
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = feedbackClick {
                            includeHealthInExport = false
                            exportPassword = ""
                            exportPasswordConfirm = ""
                            showExportDialog = true
                        },
                        enabled = !screenState.busy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (uiState is DataExportViewModel.UiState.Exporting) t("导出中...", "匯出中...", "Exporting…", "書き出し中…", "Exportando…", "Exportation…") else t("导出 .fitness 备份", "匯出 .fitness 備份", "Export .fitness Backup", ".fitness バックアップを書き出す", "Exportar copia .fitness", "Exporter en .fitness"))
                    }
                    when (uiState) {
                        is DataExportViewModel.UiState.ExportDone -> {
                            Spacer(Modifier.height(10.dp))
                            val healthSuffix = if (uiState.includesHealthJournal) t("（含加密健康日记）", "（含加密健康日記）", " (incl. encrypted health journal)", "（暗号化健康記録を含む）", " (con diario de salud cifrado)", " (avec journal de santé chiffré)") else ""
                            Text(
                                t(
                                    "✅ 已导出 ${uiState.recordCount} 条饮食记录",
                                    "✅ 已匯出 ${uiState.recordCount} 筆飲食紀錄",
                                    "✅ Exported ${uiState.recordCount} meal records",
                                    "✅ ${uiState.recordCount} 件の食事記録を書き出しました",
                                    "✅ Se exportaron ${uiState.recordCount} registros de comida",
                                    "✅ ${uiState.recordCount} repas exportés"
                                ) + healthSuffix,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                uiState.locationLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            uiState.shareUri?.let { uri ->
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = feedbackClick {
                                        runCatching {
                                            context.startActivity(
                                                Intent.createChooser(viewModel.shareIntentFor(uri), tr("分享食记备份", "分享食記備份", "Share ShiJi Backup", "食記バックアップを共有", "Compartir copia de ShiJi", "Partager la sauvegarde ShiJi"))
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.Share, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(t("分享备份文件（发微信 / 存电脑）", "分享備份檔案（傳給好友 / 存電腦）", "Share backup file (AirDrop / PC / chat)", "バックアップファイルを共有", "Compartir copia (enviar / guardar en PC)", "Partager le fichier (messagerie / PC)"))
                                }
                            }
                        }
                        is DataExportViewModel.UiState.Error -> {
                            Spacer(Modifier.height(8.dp))
                            Text("❌ ${uiState.message}", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error)
                        }
                        else -> {}
                    }
                }
            }

            // ── Import ──
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Download, t("导入", "匯入", "Import", "インポート", "Importar", "Importer"), tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t("📥 导入数据", "📥 匯入資料", "📥 Import Data", "📥 データを読み込む", "📥 Importar datos", "📥 Importer des données"), fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleMedium)
                            Text(t("支持从「下载」、微信/QQ保存目录或手机任意位置选文件，也可点备份文件直接「用食记打开」", "支援從「下載」或手機任意資料夾選取檔案，也可點擊備份檔直接「用食記開啟」", "Pick a file from Downloads or anywhere on your device, or tap a backup file and Open with ShiJi.", "ダウンロードや端末内の任意のフォルダからファイルを選択するか、バックアップを食記で開きます。", "Elige un archivo desde Descargas o cualquier carpeta, o ábrelo directamente con ShiJi.", "Sélectionnez un fichier depuis Téléchargements ou ouvrez directement la sauvegarde avec ShiJi."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = feedbackClick { importFile.launch(arrayOf("*/*")) },
                        enabled = !screenState.busy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (uiState is DataExportViewModel.UiState.Importing) t("导入中...", "匯入中...", "Importing…", "読み込み中…", "Importando…", "Importation…") else t("选择 .fitness 备份文件", "選擇 .fitness 備份檔案", "Select .fitness Backup File", ".fitness バックアップを選択", "Elegir archivo .fitness", "Choisir un fichier .fitness"))
                    }
                    screenState.existingBackup?.let { oldBackup ->
                        TextButton(
                            enabled = !screenState.busy,
                            onClick = feedbackClick {
                                importPassword = ""
                                viewModel.stageImportFromFile(oldBackup)
                            }
                        ) {
                            Text(t("使用应用内旧备份 (${oldBackup.name})", "使用應用程式內舊備份 (${oldBackup.name})", "Use local legacy backup (${oldBackup.name})", "アプリ内の旧バックアップを使用 (${oldBackup.name})", "Usar copia interna anterior (${oldBackup.name})", "Utiliser l'ancienne sauvegarde (${oldBackup.name})"))
                        }
                    }
                    when (uiState) {
                        is DataExportViewModel.UiState.ImportDone -> {
                            Spacer(Modifier.height(8.dp))
                            val mealDetailLabel = t("${uiState.recordCount} 条饮食记录", "${uiState.recordCount} 筆飲食紀錄", "${uiState.recordCount} meal records", "${uiState.recordCount} 件の食事記録", "${uiState.recordCount} comidas", "${uiState.recordCount} repas")
                            val prefsLabel = t("习惯/布局/外观", "習慣/版面/外觀", "habits/layout/appearance", "習慣・配置・外観", "hábitos/diseño/apariencia", "habitudes/disposition/apparence")
                            val journalLabel = t("健康日记", "健康日記", "health journal", "健康記録", "diario de salud", "journal de santé")
                            val fallbackLabel = t("备份数据", "備份資料", "backup data", "バックアップデータ", "datos de respaldo", "données de sauvegarde")
                            val sep = t("、", "、", ", ", "・", ", ", ", ")
                            val details = buildList {
                                if (uiState.recordCount > 0) add(mealDetailLabel)
                                if (uiState.includesAppPrefs) add(prefsLabel)
                                if (uiState.includesHealthJournal) add(journalLabel)
                            }.joinToString(sep).ifBlank { fallbackLabel }
                            Text(
                                t(
                                    "✅ 已写入本机应用数据库（$details）。之后删除原备份文件也不会影响当前记录。",
                                    "✅ 已寫入本機資料庫（$details）。之後刪除原備份檔也不影響目前紀錄。",
                                    "✅ Restored into local database ($details). Deleting the source file later will not affect your data.",
                                    "✅ 端末データベースへ復元しました（$details）。元のファイルを削除しても記録は残ります。",
                                    "✅ Restaurado en la base local ($details). Puedes borrar el archivo original sin perder tus datos.",
                                    "✅ Restauré dans la base locale ($details). Supprimer le fichier source n'affectera pas vos données."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        is DataExportViewModel.UiState.Error -> {
                            Spacer(Modifier.height(8.dp))
                            Text("❌ ${uiState.message}", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error)
                        }
                        else -> {}
                    }
                }
            }

            // ── Rules ──
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(t("📋 迁移与安全说明", "📋 遷移與安全說明", "📋 Migration & Security Notes", "📋 移行とセキュリティについて", "📋 Notas de migración y seguridad", "📋 Notes de migration et sécurité"), fontWeight = FontWeight.SemiBold)
                    Text(t("• 无需把备份拖进 Android/data 目录，直接保存在「下载/ShiJi」或任意文件夹即可选取。", "• 無需將備份拖進 Android/data 目錄，直接保存在「下載/ShiJi」或任意資料夾即可選取。", "• No need to place backups inside Android/data; save in Downloads/ShiJi or any folder you prefer.", "• Android/data へ手動移動する必要はありません。「ダウンロード/ShiJi」など任意のフォルダから選択できます。", "• No necesitas mover copias a Android/data; guárdalas en Descargas/ShiJi o cualquier carpeta.", "• Inutile de déplacer les sauvegardes dans Android/data ; utilisez Téléchargements/ShiJi ou tout autre dossier."),
                        style = MaterialTheme.typography.bodySmall)
                    Text(t("• 导入时会将记录完整写入食记内部数据库，导入完成后可安全删除原备份文件，并随时重新导出。", "• 匯入時會將紀錄完整寫入食記內部資料庫，匯入後可安全刪除原備份檔，並隨時重新匯出。", "• Importing copies all data into ShiJi's internal database. You can safely delete the file afterward or re-export anytime.", "• インポート後は食記の内部データベースに保存されるため、元ファイルを削除しても問題ありません。", "• Al importar todo se guarda en la base interna de ShiJi; luego podrás borrar el archivo con seguridad.", "• L'importation copie tout dans la base interne de ShiJi ; le fichier source peut ensuite être supprimé."),
                        style = MaterialTheme.typography.bodySmall)
                    Text(t("• 换机或换签名重装前，先点一次导出；API Key 出于安全考虑不包含在备份中。", "• 換機或重裝前建議先匯出一次；為確保安全，API Key 不會包含在備份中。", "• Always export before switching devices or reinstalling. For security, API keys are excluded from backups.", "• 機種変更や再インストール前に必ずエクスポートしてください。APIキーは安全のため含まれません。", "• Exporta antes de cambiar de dispositivo o reinstalar. Por seguridad, las claves API no se incluyen.", "• Exportez avant de changer d'appareil ou de réinstaller. Par sécurité, les clés API sont exclues."),
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    // Export options dialog
    if (showExportDialog) {
        val needsPassword = includeHealthInExport && screenState.supportsHealthJournal && screenState.hasHealthJournalData
        val passwordReady = !needsPassword || (exportPassword.length >= 10 && exportPassword == exportPasswordConfirm)
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text(t("导出 .fitness 备份", "匯出 .fitness 備份", "Export .fitness Backup", ".fitness バックアップを書き出す", "Exportar copia .fitness", "Exporter en .fitness")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (screenState.supportsHealthJournal) {
                            t(
                                "本次将导出全部数据（含头像昵称、习惯与天数、桌面布局，以及用药记录、计划、药物组、药品库存、化验、体感和 HRT 天数）。可直接保存到「下载/ShiJi」。",
                                "本次將匯出全部資料（含頭像暱稱、習慣與天數、桌面版面，以及用藥紀錄、計畫、藥物組、藥品庫存、檢驗、體感與 HRT 天數）。可直接儲存至「下載/ShiJi」。",
                                "This exports all data (profile, habits & streaks, home layout, plus medications, schedules, groups, stock, labs, feelings, and HRT days). Saves directly to Downloads/ShiJi.",
                                "全データ（プロフィール・習慣・ホーム配置・服薬・計画・グループ・在庫・検査・体調・HRT日数）を書き出します。ダウンロード/ShiJi に直接保存できます。",
                                "Exportará todos los datos (perfil, hábitos, diseño, medicación, pautas, stock, análisis, bienestar y días HRT). Se guarda directo en Descargas/ShiJi.",
                                "Exporte toutes les données (profil, habitudes, disposition, traitements, bilans, stock, ressentis et jours THS) directement dans Téléchargements/ShiJi."
                            )
                        } else {
                            t(
                                "本次将导出全部数据（含头像昵称、习惯与天数、桌面布局与外观）。可直接保存到「下载/ShiJi」。",
                                "本次將匯出全部資料（含頭像暱稱、習慣與天數、桌面版面與外觀）。可直接儲存至「下載/ShiJi」。",
                                "This exports all data (profile, habits & streaks, home layout, and appearance). Saves directly to Downloads/ShiJi.",
                                "全データ（プロフィール・習慣・ホーム配置・外観）を書き出します。ダウンロード/ShiJi に直接保存できます。",
                                "Exportará todos los datos (perfil, hábitos, diseño y apariencia) directamente en Descargas/ShiJi.",
                                "Exporte toutes les données (profil, habitudes, disposition et apparence) directement dans Téléchargements/ShiJi."
                            )
                        }
                    )
                    if (screenState.supportsHealthJournal && screenState.hasHealthJournalData) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(t("额外为健康部分设密码（可选）", "額外為健康資料設定密碼（選填）", "Password-protect health section (optional)", "健康データにパスワードを設定（任意）", "Proteger sección de salud con contraseña (opcional)", "Protéger la section santé par mot de passe (facultatif)"), Modifier.weight(1f))
                            Switch(
                                checked = includeHealthInExport,
                                onCheckedChange = feedbackToggle { includeHealthInExport = it }
                            )
                        }
                        if (needsPassword) {
                            OutlinedTextField(
                                value = exportPassword,
                                onValueChange = { exportPassword = it.take(128) },
                                label = { Text(t("健康记录加密密码（至少 10 位）", "健康紀錄加密密碼（至少 10 碼）", "Health encryption password (min 10 chars)", "健康記録の暗号化パスワード（10文字以上）", "Contraseña de salud (mín. 10 caracteres)", "Mot de passe santé (10 caractères min.)")) },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = exportPasswordConfirm,
                                onValueChange = { exportPasswordConfirm = it.take(128) },
                                label = { Text(t("再次输入密码", "再次輸入密碼", "Confirm password", "パスワードを再入力", "Confirmar contraseña", "Confirmer le mot de passe")) },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        enabled = passwordReady,
                        onClick = feedbackClick {
                            showExportDialog = false
                            val pwd = if (needsPassword) exportPassword.toCharArray() else null
                            exportPassword = ""
                            exportPasswordConfirm = ""
                            pendingExportPassword = pwd
                            val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
                            exportFile.launch("shiji_backup_$stamp.fitness")
                        }
                    ) { Text(t("另存为…", "另存為…", "Save As…", "名前を付けて保存…", "Guardar como…", "Enregistrer sous…")) }
                    Button(
                        enabled = passwordReady,
                        onClick = feedbackClick {
                            showExportDialog = false
                            val pwd = if (needsPassword) exportPassword.toCharArray() else null
                            exportPassword = ""
                            exportPasswordConfirm = ""
                            viewModel.exportToDownloads(pwd)
                        }
                    ) { Text(t("保存到下载", "儲存至下載", "Save to Downloads", "ダウンロードに保存", "Guardar en Descargas", "Téléchargements")) }
                }
            },
            dismissButton = {
                TextButton(onClick = feedbackClick {
                    showExportDialog = false
                    exportPassword = ""
                    exportPasswordConfirm = ""
                }) { Text(t("取消", "取消", "Cancel", "キャンセル", "Cancelar", "Annuler")) }
            }
        )
    }

    // Import confirm dialog
    screenState.stagedBackup?.let { staged ->
        val needsHealthPassword = when (staged) {
            is DataExportViewModel.StagedBackup.StandaloneHealth -> true
            is DataExportViewModel.StagedBackup.Fitness ->
                staged.hasEncryptedHealthJournal && !staged.hasPlainHealthJournal && screenState.supportsHealthJournal
        }
        val canConfirm = when (staged) {
            is DataExportViewModel.StagedBackup.StandaloneHealth -> importPassword.isNotEmpty()
            is DataExportViewModel.StagedBackup.Fitness -> true
        }
        AlertDialog(
            onDismissRequest = {
                importPassword = ""
                viewModel.dismissStagedImport()
            },
            title = { Text(t("确认导入备份", "確認匯入備份", "Confirm Backup Import", "バックアップの読み込み確認", "Confirmar importación", "Confirmer l'importation")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (staged) {
                        is DataExportViewModel.StagedBackup.StandaloneHealth -> {
                            Text(t("文件「${staged.displayName}」是独立健康加密备份（.shjh），将合并恢复到本机健康日记。", "檔案「${staged.displayName}」為獨立健康加密備份（.shjh），將合併還原至本機健康日記。", "File \"${staged.displayName}\" is an encrypted standalone health backup (.shjh) and will be merged into your local health journal.", "ファイル「${staged.displayName}」は暗号化された健康記録バックアップ（.shjh）です。端末内の健康日記に統合されます。", "El archivo «${staged.displayName}» es una copia de salud cifrada (.shjh) y se combinará con tu diario local.", "Le fichier « ${staged.displayName} » est une sauvegarde santé chiffrée (.shjh) qui sera fusionnée dans votre journal local."))
                        }
                        is DataExportViewModel.StagedBackup.Fitness -> {
                            val d = staged.data
                            val healthPart = when {
                                staged.hasPlainHealthJournal && screenState.supportsHealthJournal ->
                                    t("、全部健康日记（药物/药物组/计划/化验/HRT天数）", "、全部健康日記（藥物/藥物組/計畫/檢驗/HRT天數）", ", full health journal (meds/groups/plans/labs/HRT days)", "・すべての健康記録（服薬・計画・検査・HRT日数）", ", diario de salud completo (medicación/pautas/análisis/HRT)", ", journal de santé complet (traitements/bilans/jours THS)")
                                staged.hasEncryptedHealthJournal && screenState.supportsHealthJournal ->
                                    t("、加密健康日记", "、加密健康日記", ", encrypted health journal", "・暗号化健康記録", ", diario de salud cifrado", ", journal de santé chiffré")
                                else -> ""
                            }
                            val prefsPart = if (d.appState != null) t("、头像昵称/习惯天数/桌面布局", "、頭像暱稱/習慣天數/桌面版面", ", profile/habits/layout", "・プロフィール・習慣・ホーム配置", ", perfil/hábitos/diseño", ", profil/habitudes/disposition") else ""
                            Text(
                                t(
                                    "文件「${staged.displayName}」包含 ${d.foodRecords.size} 条饮食记录、${d.healthMetrics.size} 条体征记录、${d.cachedFoods.size} 项食物库$prefsPart$healthPart。\n导入将写入本机应用数据库（导入后删除原文件不影响记录）。",
                                    "檔案「${staged.displayName}」包含 ${d.foodRecords.size} 筆飲食紀錄、${d.healthMetrics.size} 筆體徵紀錄、${d.cachedFoods.size} 項食物庫$prefsPart$healthPart。\n匯入將寫入本機資料庫（匯入後刪除原檔不影響紀錄）。",
                                    "\"${staged.displayName}\" contains ${d.foodRecords.size} meal records, ${d.healthMetrics.size} body metrics, and ${d.cachedFoods.size} library foods$prefsPart$healthPart.\nImporting writes directly into the local database.",
                                    "「${staged.displayName}」には食事 ${d.foodRecords.size} 件・体格指標 ${d.healthMetrics.size} 件・食品 ${d.cachedFoods.size} 件$prefsPart$healthPart が含まれます。\n端末内のデータベースへ復元されます。",
                                    "«${staged.displayName}» contiene ${d.foodRecords.size} comidas, ${d.healthMetrics.size} métricas y ${d.cachedFoods.size} alimentos$prefsPart$healthPart.\nLa importación guardará los datos en tu base local.",
                                    "« ${staged.displayName} » contient ${d.foodRecords.size} repas, ${d.healthMetrics.size} mesures et ${d.cachedFoods.size} aliments$prefsPart$healthPart.\nL'importation écrit directement dans votre base locale."
                                )
                            )
                            if (staged.hasEncryptedHealthJournal && !staged.hasPlainHealthJournal && screenState.supportsHealthJournal) {
                                Text(
                                    t(
                                        "此备份的健康部分已加密；填写密码将一并恢复，留空则仅恢复饮食与日常配置。",
                                        "此備份的健康資料已加密；輸入密碼將一併還原，留空則僅還原飲食與一般設定。",
                                        "The health section in this backup is encrypted. Enter the password to restore it, or leave blank to restore meals and preferences only.",
                                        "健康データ部分は暗号化されています。すべて復元するにはパスワードを入力してください（空欄の場合は食事と設定のみ復元）。",
                                        "La sección de salud está cifrada. Introduce la contraseña para restaurarla o déjala vacía para restaurar solo comidas y ajustes.",
                                        "La section santé est chiffrée. Saisissez le mot de passe pour la restaurer, ou laissez vide pour ne restaurer que repas et préférences."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (needsHealthPassword) {
                        OutlinedTextField(
                            value = importPassword,
                            onValueChange = { importPassword = it.take(128) },
                            label = { Text(t("健康记录解密密码", "健康紀錄解密密碼", "Health decryption password", "健康記録の復号パスワード", "Contraseña de salud", "Mot de passe santé")) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = canConfirm && !screenState.busy,
                    onClick = feedbackClick {
                        val pwd = importPassword.takeIf { it.isNotEmpty() }?.toCharArray()
                        importPassword = ""
                        viewModel.confirmStagedImport(pwd, onAppearanceRestored)
                    }
                ) { Text(t("确认导入", "確認匯入", "Import", "読み込む", "Importar", "Importer")) }
            },
            dismissButton = {
                TextButton(onClick = feedbackClick {
                    importPassword = ""
                    viewModel.dismissStagedImport()
                }) { Text(t("取消", "取消", "Cancel", "キャンセル", "Cancelar", "Annuler")) }
            }
        )
    }
}
