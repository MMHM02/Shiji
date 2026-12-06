package com.shiji.app.ui.profile

import com.shiji.app.ui.components.feedbackClick

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ContactScreen(vm: AccountViewModel, passwordHelp: Boolean, back: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    var username by rememberSaveable { mutableStateOf(state.username.orEmpty()) }
    var contact by remember { mutableStateOf("") }
    var message by remember { mutableStateOf(if (passwordHelp) "我忘记了食记账号密码，希望协助找回。" else "") }
    var answer by remember(state.picture?.id) { mutableStateOf("") }
    LaunchedEffect(vm) { vm.openSupport() }
    BackHandler(onBack = back)
    Scaffold(topBar = {
        TopAppBar(title = { Text("联系我们") }, navigationIcon = {
            IconButton(onClick = feedbackClick(back)) { Icon(Icons.Default.ArrowBack, "返回") }
        })
    }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val id = state.supportTicket
            if (id != null) {
                Text("已提交 · 编号 $id", style = MaterialTheme.typography.titleLarge)
                Text("请留意你填写的回复方式。")
                Button(onClick = feedbackClick(back)) { Text("完成") }
                return@Column
            }
            Text(if (passwordHelp) "找回密码" else "提交反馈", style = MaterialTheme.typography.headlineSmall)
            Text("请勿填写密码、API Key 或付款密码。", color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(username, { username = it.take(32) }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(if (passwordHelp) "食记用户名" else "食记用户名（选填）") })
            OutlinedTextField(contact, { contact = it.take(120) }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("回复方式") }, placeholder = { Text("邮箱、手机号或其他可联系到你的方式") })
            OutlinedTextField(message, { message = it.take(1000) }, Modifier.fillMaxWidth(),
                minLines = 3, label = { Text("问题说明") })
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(answer, { answer = it.take(5) }, Modifier.weight(1f), singleLine = true,
                    label = { Text("验证码") })
                Surface(onClick = feedbackClick(vm::refreshPicture), enabled = !state.busy,
                    modifier = Modifier.width(126.dp).height(52.dp), shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant) {
                    val picture = state.picture
                    if (picture != null) Image(picture.bitmap.asImageBitmap(), "图形验证码，点击换一张")
                    else Box(contentAlignment = Alignment.Center) { Text(if (state.busy) "请稍候…" else "换一张") }
                }
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            val validName = (!passwordHelp && username.isBlank()) || username.trim().matches(Regex("[A-Za-z0-9_]{3,32}"))
            Button(onClick = feedbackClick { vm.submitSupport(passwordHelp, username, contact, message, answer) },
                enabled = !state.busy && state.picture != null && validName && contact.trim().length >= 3 &&
                    message.trim().length >= 3 && answer.matches(Regex("[A-Za-z0-9]{5}")),
                modifier = Modifier.fillMaxWidth()) { Text("提交诉求") }
        }
    }
}
