package com.shiji.app.ui.profile

import com.shiji.app.ui.components.feedbackClick
import com.shiji.app.ui.i18n.t
import com.shiji.core.common.i18n.tr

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
    var message by remember { mutableStateOf(if (passwordHelp) tr("我忘记了食记账号密码，希望协助找回。", "我忘記了食記帳號密碼，希望協助找回。", "I forgot my ShiJi account password and need help recovering it.", "食記アカウントのパスワードを忘れたため、復旧のサポートをお願いします。", "Olvidé la contraseña de mi cuenta de ShiJi y necesito ayuda para recuperarla.", "J'ai oublié le mot de passe de mon compte ShiJi et j'ai besoin d'aide.") else "") }
    var answer by remember(state.picture?.id) { mutableStateOf("") }
    LaunchedEffect(vm) { vm.openSupport() }
    BackHandler(onBack = back)
    Scaffold(topBar = {
        TopAppBar(title = { Text(t("联系我们", "聯絡我們", "Contact Us", "お問い合わせ", "Contáctanos", "Nous contacter")) }, navigationIcon = {
            IconButton(onClick = feedbackClick(back)) { Icon(Icons.Default.ArrowBack, t("返回", "返回", "Back", "戻る", "Atrás", "Retour")) }
        })
    }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val id = state.supportTicket
            if (id != null) {
                Text(t("已提交 · 编号 $id", "已送出 · 編號 $id", "Submitted · Ref $id", "送信完了 · 受付番号 $id", "Enviado · Ref. $id", "Envoyé · Réf. $id"), style = MaterialTheme.typography.titleLarge)
                Text(t("请留意你填写的回复方式。", "請留意你填寫的回覆方式。", "Please watch the reply channel you provided.", "ご記入いただいた連絡先への返信をご確認ください。", "Revisa el medio de contacto que proporcionaste.", "Surveillez le moyen de réponse indiqué."))
                Button(onClick = feedbackClick(back)) { Text(t("完成", "完成", "Done", "完了", "Listo", "Terminé")) }
                return@Column
            }
            Text(if (passwordHelp) t("找回密码", "找回密碼", "Reset Password", "パスワード再設定", "Recuperar contraseña", "Mot de passe oublié") else t("提交反馈", "提交意見回饋", "Send Feedback", "フィードバックを送信", "Enviar comentarios", "Envoyer un avis"), style = MaterialTheme.typography.headlineSmall)
            Text(t("请勿填写密码、API Key 或付款密码。", "請勿填寫密碼、API Key 或付款密碼。", "Do not include passwords, API keys, or payment PINs.", "パスワード、API キー、決済暗証番号は入力しないでください。", "No incluyas contraseñas, claves API ni PIN de pago.", "N'indiquez jamais de mots de passe, clés API ou codes PIN."), color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(username, { username = it.take(32) }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(if (passwordHelp) t("食记用户名", "食記使用者名稱", "ShiJi Username", "食記ユーザー名", "Usuario de ShiJi", "Nom d'utilisateur ShiJi") else t("食记用户名（选填）", "食記使用者名稱（選填）", "ShiJi Username (optional)", "食記ユーザー名（任意）", "Usuario de ShiJi (opcional)", "Nom d'utilisateur (facultatif)")) })
            OutlinedTextField(contact, { contact = it.take(120) }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(t("回复方式", "回覆方式", "Reply Contact", "返信先", "Medio de contacto", "Coordonnées de réponse")) }, placeholder = { Text(t("邮箱、手机号或其他可联系到你的方式", "Email、手機號碼或其他聯絡方式", "Email, phone, or other contact", "メール、電話番号など", "Correo, teléfono u otro contacto", "E-mail, téléphone ou autre")) })
            OutlinedTextField(message, { message = it.take(1000) }, Modifier.fillMaxWidth(),
                minLines = 3, label = { Text(t("问题说明", "問題說明", "Details", "詳細内容", "Detalles", "Détails")) })
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(answer, { answer = it.take(5) }, Modifier.weight(1f), singleLine = true,
                    label = { Text(t("验证码", "驗證碼", "Captcha", "認証コード", "Código", "Captcha")) })
                Surface(onClick = feedbackClick(vm::refreshPicture), enabled = !state.busy,
                    modifier = Modifier.width(126.dp).height(52.dp), shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant) {
                    val picture = state.picture
                    if (picture != null) Image(picture.bitmap.asImageBitmap(), t("图形验证码，点击换一张", "圖形驗證碼，點擊更換", "Captcha image, tap to refresh", "画像認証コード（タップで更新）", "Captcha, toca para cambiar", "Captcha, appuyer pour changer"))
                    else Box(contentAlignment = Alignment.Center) { Text(if (state.busy) t("请稍候…", "請稍候…", "Wait…", "待機中…", "Espera…", "Patientez…") else t("换一张", "換一張", "Refresh", "更新", "Cambiar", "Changer")) }
                }
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            val validName = (!passwordHelp && username.isBlank()) || username.trim().matches(Regex("[A-Za-z0-9_]{3,32}"))
            Button(onClick = feedbackClick { vm.submitSupport(passwordHelp, username, contact, message, answer) },
                enabled = !state.busy && state.picture != null && validName && contact.trim().length >= 3 &&
                    message.trim().length >= 3 && answer.matches(Regex("[A-Za-z0-9]{5}")),
                modifier = Modifier.fillMaxWidth()) { Text(t("提交诉求", "提交申請", "Submit", "送信", "Enviar", "Envoyer")) }
        }
    }
}
