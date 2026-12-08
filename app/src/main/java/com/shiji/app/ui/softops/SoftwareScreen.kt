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
import com.shiji.app.ui.i18n.t

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoftwareScreen(vm: SoftwareViewModel, back: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val browser = LocalUriHandler.current
    var linkError by remember { mutableStateOf(false) }
    LaunchedEffect(vm) { vm.refresh() }

    Scaffold(topBar = {
        TopAppBar(title = { Text(t("更新与公告", "更新與公告", "Updates & Notices", "アップデート・お知らせ", "Novedades", "Mises à jour")) }, navigationIcon = {
            IconButton(onClick = feedbackClick(back)) { Icon(Icons.Default.ArrowBack, t("返回", "返回", "Back", "戻る", "Volver", "Retour")) }
        })
    }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("${t("当前版本", "目前版本", "Current Version", "現在のバージョン", "Versión actual", "Version actuelle")} ${vm.version}", style = MaterialTheme.typography.titleLarge)
            OutlinedButton(onClick = feedbackClick(vm::refresh), enabled = !state.loading) {
                Text(if (state.loading) t("正在检查…", "正在檢查…", "Checking…", "確認中…", "Comprobando…", "Vérification…") else t("检查更新", "檢查更新", "Check Updates", "更新を確認", "Buscar actualizaciones", "Vérifier"))
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            state.update?.let { update ->
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${t("新版本", "新版本", "New Version", "新バージョン", "Nueva versión", "Nouvelle version")} ${update.version}", style = MaterialTheme.typography.titleMedium)
                        if (update.required) Text(t("请更新至最新版本。", "請更新至最新版本。", "Please update to the latest version.", "最新バージョンへ更新してください。", "Actualiza a la última versión.", "Veuillez mettre à jour."))
                        if (update.notes.isNotBlank()) Text(update.notes)
                        val url = update.url
                        if (url != null) Button(onClick = feedbackClick {
                            try { browser.openUri(url) } catch (_: IllegalArgumentException) { linkError = true }
                            catch (_: ActivityNotFoundException) { linkError = true }
                        }) { Text(t("前往下载", "前往下載", "Download", "ダウンロード", "Descargar", "Télécharger")) }
                        if (url == null || linkError) Text(t("暂时无法打开下载链接。", "暫時無法開啟下載連結。", "Unable to open download link.", "ダウンロードリンクを開けません。", "No se puede abrir el enlace.", "Lien indisponible."))
                    }
                }
            } ?: run {
                if (state.checked) Text(
                    if (state.published) t("当前已是最新版本。", "目前已是最新版本。", "You're up to date.", "最新バージョンです。", "Ya tienes la última versión.", "Vous êtes à jour.")
                    else t("当前渠道暂无发布版本。", "目前通路暫無發布版本。", "No release published for this channel yet.", "このチャネルの公開版はまだありません。", "Sin lanzamientos para este canal.", "Aucune version publiée sur ce canal.")
                )
            }
            Text(t("公告", "公告", "Announcements", "お知らせ", "Anuncios", "Annonces"), style = MaterialTheme.typography.titleLarge)
            state.notices?.let { notices ->
                if (notices.isEmpty()) Text(t("暂无公告", "暫無公告", "No announcements", "お知らせはありません", "Sin anuncios", "Aucune annonce"))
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
