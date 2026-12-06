package com.shiji.app.ui.softops

import com.shiji.app.ui.components.feedbackClick

import android.content.ActivityNotFoundException
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoftwareScreen(vm: SoftwareViewModel, back: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val browser = LocalUriHandler.current
    var linkError by remember { mutableStateOf(false) }
    LaunchedEffect(vm) { vm.refresh() }

    Scaffold(topBar = {
        TopAppBar(title = { Text("更新与公告") }, navigationIcon = {
            IconButton(onClick = feedbackClick(back)) { Icon(Icons.Default.ArrowBack, "返回") }
        })
    }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("当前版本 ${vm.version}", style = MaterialTheme.typography.titleLarge)
            OutlinedButton(onClick = feedbackClick(vm::refresh), enabled = !state.loading) {
                Text(if (state.loading) "正在检查…" else "检查更新")
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            state.update?.let { update ->
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("新版本 ${update.version}", style = MaterialTheme.typography.titleMedium)
                        if (update.required) Text("请更新至最新版本。")
                        if (update.notes.isNotBlank()) Text(update.notes)
                        val url = update.url
                        if (url != null) Button(onClick = feedbackClick {
                            try { browser.openUri(url) } catch (_: IllegalArgumentException) { linkError = true }
                            catch (_: ActivityNotFoundException) { linkError = true }
                        }) { Text("前往下载") }
                        if (url == null || linkError) Text("暂时无法打开下载链接。")
                    }
                }
            } ?: run { if (state.checked) Text(if (state.published) "当前已是最新版本。" else "当前渠道暂无发布版本。") }
            Text("公告", style = MaterialTheme.typography.titleLarge)
            state.notices?.let { notices ->
                if (notices.isEmpty()) Text("暂无公告")
                notices.forEach { notice ->
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(notice.title, style = MaterialTheme.typography.titleMedium)
                            Text(notice.content)
                        }
                    }
                }
            }
        }
    }
}
