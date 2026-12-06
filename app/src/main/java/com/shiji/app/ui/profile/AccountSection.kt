package com.shiji.app.ui.profile

import com.shiji.app.ui.components.feedbackClick

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
internal fun AccountSection(vm: AccountViewModel, onLogin: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    ListItem(headlineContent = { Text(state.username ?: "食记账号") },
        trailingContent = {
            TextButton(enabled = !state.busy, onClick = feedbackClick(if (state.username == null || state.gender == null) onLogin else vm::logout)) {
                Text(if (state.username == null) "登录" else if (state.gender == null) "完善资料" else "退出账号")
            }
        })
    state.error?.let { if (state.username != null) Text(it, color = MaterialTheme.colorScheme.error) }
}

@Composable
internal fun AccountScreen(vm: AccountViewModel, back: () -> Unit, privacy: () -> Unit, forgot: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    var register by rememberSaveable { mutableStateOf(false) }
    var username by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var answer by remember(state.picture?.id) { mutableStateOf("") }
    var gender by rememberSaveable { mutableStateOf<String?>(null) }
    val signedIn = state.username != null
    LaunchedEffect(state.username, state.gender) { if (signedIn && state.gender != null) back() }
    val valid = state.picture != null && answer.matches(Regex("[A-Za-z0-9]{5}")) &&
        username.trim().matches(Regex("[A-Za-z0-9_]{3,32}")) && password.length >= 8 && password.toByteArray().size <= 72
    val shape = RoundedCornerShape(14.dp)
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = feedbackClick(back)) { Icon(Icons.Default.ArrowBack, "返回") }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = feedbackClick(privacy)) { Text("隐私条款") }
            }
            Column(Modifier.widthIn(max = 440.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Spacer(Modifier.height(6.dp))
                if (register) GenderOptions(gender) { gender = it }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(13.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Icon(Icons.Default.Restaurant, null, Modifier.padding(10.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                    Text("食记", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
                if (signedIn) {
                    Text("完善账号资料", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    GenderOptions(gender) { gender = it }
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(onClick = feedbackClick { gender?.let(vm::saveGender) }, enabled = gender != null && !state.busy,
                        modifier = Modifier.fillMaxWidth()) { Text("保存并继续") }
                    return@Column
                }
                Text(if (register) "创建食记账号" else "登录食记", style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceVariant).padding(4.dp)) {
                    listOf("登录", "注册").forEachIndexed { i, title ->
                        val selected = register == (i == 1)
                        Surface(onClick = feedbackClick { register = i == 1; vm.dismissError() }, enabled = !state.busy,
                            modifier = Modifier.weight(1f), shape = RoundedCornerShape(11.dp),
                            color = if (selected) MaterialTheme.colorScheme.surface else androidx.compose.ui.graphics.Color.Transparent) {
                            Box(Modifier.padding(10.dp), contentAlignment = Alignment.Center) { Text(title) }
                        }
                    }
                }
                OutlinedTextField(username, { username = it }, Modifier.fillMaxWidth(), singleLine = true, shape = shape,
                    label = { Text("用户名") }, supportingText = if (register) ({ Text("3–32 位字母、数字或下划线") }) else null)
                OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), singleLine = true, shape = shape,
                    label = { Text("密码") }, visualTransformation = PasswordVisualTransformation(),
                    supportingText = if (register) ({ Text("至少 8 个字符，最多 72 字节") }) else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                if (register) GenderOptions(gender) { gender = it }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(answer, { answer = it.take(5) }, Modifier.weight(1f), singleLine = true,
                        shape = shape, label = { Text("验证码") })
                    Surface(onClick = feedbackClick(vm::refreshPicture), enabled = !state.busy, shape = shape,
                        color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.width(126.dp).height(52.dp)) {
                        val pic = state.picture
                        if (pic != null) Image(pic.bitmap.asImageBitmap(), "图形验证码，点击换一张")
                        else Box(contentAlignment = Alignment.Center) { Text(if (state.busy) "加载中…" else "获取验证码") }
                    }
                }
                Text("输入图中 5 位字符，点图片可换一张。", style = MaterialTheme.typography.bodySmall)
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(onClick = feedbackClick { vm.authenticate(username, password, answer, register, gender) }, enabled = valid && (!register || gender != null) && !state.busy,
                    modifier = Modifier.fillMaxWidth().height(52.dp), shape = shape) {
                    Text(if (state.busy) "请稍候…" else if (register) "注册并登录" else "登录")
                }
                if (!register) TextButton(onClick = feedbackClick(forgot), enabled = !state.busy) { Text("忘记密码？") }
                Text("登录后同步使用日期和饮食记录日期。报告在本机生成，后台不采集 API Key。",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun GenderOptions(selected: String?, onSelect: (String) -> Unit) {
    Text("性别", style = MaterialTheme.typography.labelLarge)
    listOf("female" to "女", "male" to "男", "other" to "其他", "prefer_not_to_say" to "不愿透露")
        .chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (value, label) ->
                    FilterChip(selected = selected == value, onClick = feedbackClick { onSelect(value) },
                        label = { Text(label) }, modifier = Modifier.weight(1f))
                }
            }
        }
}
