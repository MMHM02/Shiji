package com.shiji.app.ui.export

import com.shiji.app.ui.components.feedbackClick
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataExportScreen(
    onBack: () -> Unit = {},
    viewModel: DataExportViewModel = hiltViewModel()
) {
    val screenState by viewModel.state.collectAsStateWithLifecycle()
    val uiState = screenState.uiState
    var showExportConfirm by rememberSaveable { mutableStateOf(false) }
    var showImportConfirm by rememberSaveable { mutableStateOf(false) }
    var selectedUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var selectedName by remember { mutableStateOf<String?>(null) }
    val hasBackup = screenState.existingBackup != null
    val importFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            selectedUri = uri
            selectedName = null
            showImportConfirm = true
        }
    }
    val exportFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        uri?.let(viewModel::exportData)
    }
    LaunchedEffect(selectedUri) { selectedName = selectedUri?.let { viewModel.backupName(it) } }

    // Dismiss dialogs when state changes
    LaunchedEffect(uiState) {
        if (uiState is DataExportViewModel.UiState.ExportDone ||
            uiState is DataExportViewModel.UiState.Error ||
            uiState is DataExportViewModel.UiState.ImportDone) {
            showExportConfirm = false
            showImportConfirm = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("数据管理", fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = feedbackClick(onBack)) { Icon(Icons.Filled.ArrowBack, "返回") } },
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
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Upload, "导出", tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("📤 导出数据", fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleMedium)
                            Text("将饮食、健康记录、食物库和目标导出为 .fitness 文件", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = feedbackClick { showExportConfirm = true },
                        enabled = !screenState.busy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (uiState is DataExportViewModel.UiState.Exporting) "导出中..." else "导出 .fitness 文件")
                    }
                    when (uiState) {
                        is DataExportViewModel.UiState.ExportDone -> {
                            Spacer(Modifier.height(8.dp))
                            Text("✅ 已导出 ${uiState.recordCount} 条记录",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Text(uiState.filePath, style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Download, "导入", tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("📥 导入数据", fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleMedium)
                            Text("用备份替换饮食、健康记录、食物库和目标",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (hasBackup) {
                        Spacer(Modifier.height(8.dp))
                        Text("📁 已有备份: ${screenState.existingBackup!!.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = feedbackClick { importFile.launch(arrayOf("*/*")) },
                        enabled = !screenState.busy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (uiState is DataExportViewModel.UiState.Importing) "导入中..." else "选择 .fitness 文件")
                    }
                    if (hasBackup) {
                        TextButton(enabled = !screenState.busy, onClick = feedbackClick {
                            selectedUri = null
                            viewModel.refreshBackupList()
                            showImportConfirm = true
                        }) { Text("使用应用内的旧备份") }
                    }
                    when (uiState) {
                        is DataExportViewModel.UiState.ImportDone -> {
                            Spacer(Modifier.height(8.dp))
                            Text("✅ 已恢复 ${uiState.recordCount} 条记录",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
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
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("📋 规则说明", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text("• 可以把备份保存在「下载」等目录。换手机后，在数据管理里直接选择文件。",
                        style = MaterialTheme.typography.bodySmall)
                    Text("• .fitness 文件是标准 JSON，不含照片，人可阅读",
                        style = MaterialTheme.typography.bodySmall)
                    Text("• 用药计划和 HRT 记录可在健康设置里单独导出加密备份。",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    // Export confirm
    if (showExportConfirm) {
        AlertDialog(
            onDismissRequest = { showExportConfirm = false },
            title = { Text("确认导出") },
            text = { Text("将导出饮食记录、健康记录、食物库和目标。请选择备份文件的保存位置。") },
            confirmButton = {
                Button(onClick = feedbackClick {
                    showExportConfirm = false
                    val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
                    exportFile.launch("shiji_backup_$stamp.fitness")
                }) { Text("选择保存位置") }
            },
            dismissButton = { TextButton(onClick = feedbackClick { showExportConfirm = false }) { Text("取消") } }
        )
    }

    // Import confirm
    if (showImportConfirm) {
        val uri = selectedUri
        val backup = screenState.existingBackup.takeIf { uri == null }
        val name = if (uri != null) selectedName ?: "所选文件" else backup?.name
        AlertDialog(
            onDismissRequest = { showImportConfirm = false },
            title = { Text("确认导入") },
            text = {
                if (name != null) {
                    Text("将用「$name」替换当前饮食、健康记录、食物库和目标。备份之后新增的这些数据会被移除，需要保留时请先另存。")
                } else {
                    Text("未找到 .fitness 文件。\n\n请确保备份文件已放入：\n${screenState.backupFolder}\n\n且文件扩展名为 .fitness")
                }
            },
            confirmButton = {
                Button(
                    onClick = feedbackClick {
                        showImportConfirm = false
                        if (uri != null) viewModel.importData(uri) else backup?.let(viewModel::importData)
                    },
                    enabled = name != null
                ) { Text(if (name != null) "导入" else "无备份文件") }
            },
            dismissButton = { TextButton(onClick = feedbackClick { showImportConfirm = false }) { Text("取消") } }
        )
    }
}
