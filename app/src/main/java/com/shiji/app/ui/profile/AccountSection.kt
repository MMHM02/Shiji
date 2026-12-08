package com.shiji.app.ui.profile

import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.i18n.t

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
    ListItem(headlineContent = { Text(state.username ?: t("食记账号", "食記帳號", "ShiJi Account", "食記アカウント", "Cuenta ShiJi", "Compte ShiJi")) },
        trailingContent = {
            TextButton(enabled = !state.busy, onClick = feedbackClick(if (state.username == null || state.gender == null) onLogin else vm::logout)) {
                Text(if (state.username == null) t("登录", "登入", "Sign In", "ログイン", "Iniciar sesión", "Connexion") else if (state.gender == null) t("完善资料", "完善資料", "Complete Profile", "プロフィール設定", "Completar perfil", "Compléter le profil") else t("退出账号", "登出帳號", "Sign Out", "ログアウト", "Cerrar sesión", "Déconnexion"))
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
                IconButton(onClick = feedbackClick(back)) { Icon(Icons.Default.ArrowBack, t("返回", "返回", "Back", "戻る", "Atrás", "Retour")) }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = feedbackClick(privacy)) { Text(t("隐私条款", "隱私條款", "Privacy", "プライバシー", "Privacidad", "Confidentialité")) }
            }
            Column(Modifier.widthIn(max = 440.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Spacer(Modifier.height(6.dp))
                if (register) GenderOptions(gender) { gender = it }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = RoundedCornerShape(13.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Icon(Icons.Default.Restaurant, null, Modifier.padding(10.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                    Text(t("食记", "食記", "ShiJi", "食記", "ShiJi", "ShiJi"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
                if (signedIn) {
                    Text(t("完善账号资料", "完善帳號資料", "Complete Account Profile", "アカウント情報を完成させる", "Completar perfil", "Compléter le profil"), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    GenderOptions(gender) { gender = it }
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(onClick = feedbackClick { gender?.let(vm::saveGender) }, enabled = gender != null && !state.busy,
                        modifier = Modifier.fillMaxWidth()) { Text(t("保存并继续", "儲存並繼續", "Save & Continue", "保存して続行", "Guardar y continuar", "Enregistrer et continuer")) }
                    return@Column
                }
                Text(if (register) t("创建食记账号", "建立食記帳號", "Create ShiJi Account", "アカウントを作成", "Crear cuenta", "Créer un compte") else t("登录食记", "登入食記", "Sign In to ShiJi", "食記にログイン", "Iniciar sesión", "Connexion à ShiJi"), style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.surfaceVariant).padding(4.dp)) {
                    listOf(
                        t("登录", "登入", "Sign In", "ログイン", "Iniciar sesión", "Connexion"),
                        t("注册", "註冊", "Sign Up", "新規登録", "Registrarse", "Inscription")
                    ).forEachIndexed { i, title ->
                        val selected = register == (i == 1)
                        Surface(onClick = feedbackClick { register = i == 1; vm.dismissError() }, enabled = !state.busy,
                            modifier = Modifier.weight(1f), shape = RoundedCornerShape(11.dp),
                            color = if (selected) MaterialTheme.colorScheme.surface else androidx.compose.ui.graphics.Color.Transparent) {
                            Box(Modifier.padding(10.dp), contentAlignment = Alignment.Center) { Text(title) }
                        }
                    }
                }
                OutlinedTextField(username, { username = it }, Modifier.fillMaxWidth(), singleLine = true, shape = shape,
                    label = { Text(t("用户名", "使用者名稱", "Username", "ユーザー名", "Usuario", "Nom d'utilisateur")) }, supportingText = if (register) ({ Text(t("3–32 位字母、数字或下划线", "3–32 位英數字或底線", "3–32 letters, digits, or underscores", "半角英数字・アンダースコア 3〜32 文字", "3–32 letras, números o guion bajo", "3–32 lettres, chiffres ou tiret bas")) }) else null)
                OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), singleLine = true, shape = shape,
                    label = { Text(t("密码", "密碼", "Password", "パスワード", "Contraseña", "Mot de passe")) }, visualTransformation = PasswordVisualTransformation(),
                    supportingText = if (register) ({ Text(t("至少 8 个字符，最多 72 字节", "至少 8 個字元，最多 72 位元組", "At least 8 characters, up to 72 bytes", "8文字以上、最大72バイト", "Al menos 8 caracteres, máx. 72 bytes", "Au moins 8 caractères, 72 octets max.")) }) else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                if (register) GenderOptions(gender) { gender = it }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(answer, { answer = it.take(5) }, Modifier.weight(1f), singleLine = true,
                        shape = shape, label = { Text(t("验证码", "驗證碼", "Captcha", "認証コード", "Código", "Captcha")) })
                    Surface(onClick = feedbackClick(vm::refreshPicture), enabled = !state.busy, shape = shape,
                        color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.width(126.dp).height(52.dp)) {
                        val pic = state.picture
                        if (pic != null) Image(pic.bitmap.asImageBitmap(), t("图形验证码，点击换一张", "圖形驗證碼，點擊更換", "Captcha image, tap to refresh", "画像認証コード（タップで更新）", "Captcha, toca para cambiar", "Captcha, appuyer pour changer"))
                        else Box(contentAlignment = Alignment.Center) { Text(if (state.busy) t("加载中…", "載入中…", "Loading…", "読み込み中…", "Cargando…", "Chargement…") else t("获取验证码", "取得驗證碼", "Get Captcha", "コード取得", "Obtener", "Obtenir")) }
                    }
                }
                Text(t("输入图中 5 位字符，点图片可换一张。", "輸入圖中 5 位字元，點圖片可更換。", "Enter the 5 characters shown; tap image to refresh.", "画像の5文字を入力してください（タップで更新）。", "Ingresa los 5 caracteres; toca la imagen para cambiar.", "Saisissez les 5 caractères ; appuyez sur l'image pour changer."), style = MaterialTheme.typography.bodySmall)
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(onClick = feedbackClick { vm.authenticate(username, password, answer, register, gender) }, enabled = valid && (!register || gender != null) && !state.busy,
                    modifier = Modifier.fillMaxWidth().height(52.dp), shape = shape) {
                    Text(if (state.busy) t("请稍候…", "請稍候…", "Please wait…", "お待ちください…", "Espera…", "Patientez…") else if (register) t("注册并登录", "註冊並登入", "Sign Up & Sign In", "登録してログイン", "Registrarse y entrar", "S'inscrire et se connecter") else t("登录", "登入", "Sign In", "ログイン", "Iniciar sesión", "Se connecter"))
                }
                if (!register) TextButton(onClick = feedbackClick(forgot), enabled = !state.busy) { Text(t("忘记密码？", "忘記密碼？", "Forgot password?", "パスワードをお忘れですか？", "¿Olvidaste tu contraseña?", "Mot de passe oublié ?")) }
                Text(t("登录后同步使用日期和饮食记录日期。报告在本机生成，后台不采集 API Key。", "登入後同步使用天數與飲食記錄日期。報告於本機產生，後台不收集 API Key。", "Syncs usage days and meal log dates when signed in. Reports are generated locally; API keys are never collected.", "ログインすると利用日数と食事記録日が同期されます。レポートは端末内で生成され、APIキーは収集しません。", "Al iniciar sesión se sincronizan tus días de uso. Los informes son locales; nunca recopilamos tu clave API.", "Synchronise vos jours d'utilisation. Les rapports sont locaux et aucune clé API n'est collectée."),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun GenderOptions(selected: String?, onSelect: (String) -> Unit) {
    Text(t("性别", "性別", "Gender", "性別", "Género", "Genre"), style = MaterialTheme.typography.labelLarge)
    listOf(
        "female" to t("女", "女", "Female", "女性", "Mujer", "Femme"),
        "male" to t("男", "男", "Male", "男性", "Hombre", "Homme"),
        "other" to t("其他", "其他", "Other", "その他", "Otro", "Autre"),
        "prefer_not_to_say" to t("不愿透露", "不願透露", "Prefer not to say", "回答しない", "Prefiero no decir", "Ne pas préciser")
    )
        .chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (value, label) ->
                    FilterChip(selected = selected == value, onClick = feedbackClick { onSelect(value) },
                        label = { Text(label) }, modifier = Modifier.weight(1f))
                }
            }
        }
}
