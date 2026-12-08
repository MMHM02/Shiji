package com.shiji.app.ui.about

import com.shiji.app.ui.components.feedbackClick

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shiji.app.ui.i18n.t

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit = {}) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("隐私政策", "隱私權政策", "Privacy Policy", "プライバシーポリシー", "Política de privacidad", "Confidentialité"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = feedbackClick(onBack)) { Icon(Icons.Filled.ArrowBack, t("返回", "返回", "Back", "戻る", "Volver", "Retour")) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(t("食记 — 隐私政策", "食記 — 隱私權政策", "ShiJi — Privacy Policy", "食記 — プライバシーポリシー", "ShiJi — Política de privacidad", "ShiJi — Politique de confidentialité"),
                style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(t("最后更新：2026年7月14日", "最後更新：2026年7月14日", "Last updated: July 14, 2026", "最終更新：2026年7月14日", "Última actualización: 14 jul 2026", "Dernière mise à jour : 14 juil. 2026"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)

            Section(t("数据存储", "資料儲存", "Local Data Storage", "データの保存", "Almacenamiento local", "Stockage local")) {
                Text(t("以下记录保存在设备本地，登录账号不会同步这些记录：", "以下紀錄儲存在裝置本機，登入帳號不會同步這些紀錄：", "These records stay locally on your device and are never synced when signed in:", "以下のデータは端末内にのみ保存され、アカウントログイン時も同期されません：", "Estos datos permanecen solo en tu dispositivo sin subirse al iniciar sesión:", "Ces données restent sur votre appareil et ne sont pas synchronisées :"))
                Bullet(t("饮食记录（食物名称、热量、营养素、照片）", "飲食紀錄（食物名稱、熱量、營養素、照片）", "Meal logs (food names, calories, macros, photos)", "食事記録（食品名、カロリー、栄養素、写真）", "Registros de comida (alimentos, calorías, macros, fotos)", "Journal alimentaire (aliments, calories, macros, photos)"))
                Bullet(t("健康指标（体重、运动、水分摄入）", "健康指標（體重、運動、水分攝取）", "Health metrics (weight, exercise, water intake)", "健康指標（体重、運動、水分摂取）", "Métricas de salud (peso, ejercicio, hidratación)", "Indicateurs santé (poids, activité, eau)"))
                Bullet(t("个人资料（昵称、头像、身高、体重目标）", "個人資料（暱稱、頭像、身高、體重目標）", "Profile (nickname, avatar, height, weight goals)", "プロフィール（名前、アバター、身長、目標）", "Perfil (nombre, avatar, estatura, objetivos)", "Profil (pseudo, avatar, taille, objectifs)"))
                Bullet(t("食物库（自定义食物条目）", "食物庫（自訂食物條目）", "Food library (custom foods)", "食品リスト（登録済み食品）", "Biblioteca de alimentos", "Mes aliments enregistrés"))
                Bullet(t("AI 用量统计", "AI 用量統計", "AI usage statistics", "AI 利用統計", "Estadísticas de uso de IA", "Statistiques d'utilisation IA"))
            }

            Section(t("食记账号", "食記帳號", "ShiJi Account", "食記アカウント", "Cuenta ShiJi", "Compte ShiJi")) {
                Text(t("注册和登录时会向账号服务提交用户名、密码和验证码。性别选项保存在账号数据库，可选择不愿透露。服务端保存密码哈希，设备加密保存会话凭证。退出登录后，当前会话失效。", "註冊與登入時會向帳號服務提交使用者名稱、密碼與驗證碼。性別選項儲存在帳號資料庫，可選擇不願透露。伺服器儲存密碼雜湊，裝置加密儲存工作階段憑證。", "Sign up and sign in submit username, password, and verification code to the account service. Password hashes live on the server; session tokens are stored encrypted locally.", "登録・ログイン時はユーザー名、パスワード、認証コードを送信します。サーバー側にはパスワードハッシュのみ保存し、端末側ではセッショントークンを暗号化保存します。", "Al registrarte o iniciar sesión se envían usuario, contraseña y código. Las sesiones se cifran en tu dispositivo y se invalidan al cerrar sesión.", "L'inscription et la connexion envoient identifiant, mot de passe et code. La session est chiffrée localement et révoquée à la déconnexion."))
            }

            Section(t("年度使用报告", "年度使用報告", "Annual Recap", "年間レポート", "Resumen anual", "Bilan annuel")) {
                Text(t("登录并联网时，食记提交账号的使用日期、本机记录过饮食的日期。管理端可查看注册时间、使用概况、去重后的记录天数。统计限于该账号在本机记录的饮食。", "登入並連線時，食記僅上傳帳號使用日期與本機有飲食紀錄的日期。熱量、食物名稱與 API Key 皆不上傳。", "When signed in online, only active dates and dates with logged meals are counted; calorie values, food names, and API keys are never sent.", "ログイン中に送信されるのは利用日と食事記録の有無（日付）のみです。具体的な食事内容やカロリー、API Key は一切送信されません。", "Si inicias sesión, solo se registran fechas activas; nunca tus alimentos, calorías ni claves API.", "Seules les dates d'utilisation sont envoyées si connecté ; ni vos aliments ni vos clés API ne partent."))
                Text(t("元旦打开 App 时，手机根据本机记录生成上一年的卡片。热量、食物名称、最常吃排行、卡片内容和 AI API Key 均不提交到管理后台。退出账号后停止提交统计。", "元旦開啟 App 時，系統僅依據本機紀錄產生年度回顧卡片，任何細節均不上傳後台。", "Annual recap cards are generated locally on device. Signing out stops activity reporting.", "年間カードは端末内のデータからローカル生成され、外部には送信されません。", "La tarjeta de fin de año se genera localmente sin subir tus registros.", "La carte annuelle est générée localement à partir de vos données."))
            }

            Section(t("版本更新与运营统计", "版本更新與營運統計", "Updates & Telemetry", "アップデート確認", "Actualizaciones y telemetría", "Mises à jour")) {
                Text(t("食记使用随机安装标识、应用版本、平台、发布渠道和活跃时间统计软件使用情况。检查更新和读取公告会发送版本、平台和发布渠道。", "食記使用隨機安裝識別碼、應用程式版本、平台與發行管道檢查更新及讀取公告。", "App update checks and basic usage metrics send a random install ID, app version, platform, and release channel.", "アップデート確認と統計にはランダムなインストールID、アプリバージョン、プラットフォーム、配布チャネルのみ使用します。", "Las comprobaciones de versión envían un ID de instalación aleatorio, versión, plataforma y canal.", "Les vérifications envoient un identifiant aléatoire, la version, la plateforme et le canal."))
            }

            Section(t("联系与账号找回", "聯絡與帳號找回", "Contact & Recovery", "お問い合わせ・アカウント復旧", "Contacto y recuperación", "Contact et récupération")) {
                Text(t("联系表单会把用户名、回复方式和问题说明提交到食记用户服务，供管理人员处理。请勿填写密码、API Key 或付款密码。", "聯絡表單會將使用者名稱、回覆方式與問題說明提交至食記用戶服務。請勿填寫密碼、API Key 或付款密碼。", "Contact requests send your username, reply handle, and description to ShiJi support. Never include passwords, API keys, or payment PINs.", "問い合わせフォームにはユーザー名、連絡先、内容のみご記入ください。パスワードや API Key は絶対に記入しないでください。", "El formulario envía tu usuario, contacto y consulta. No incluyas contraseñas ni claves API.", "Le formulaire transmet votre nom, moyen de contact et message. Ne saisissez jamais de mot de passe ou clé API."))
            }

            Section(t("主题色解锁", "主題色解鎖", "Appearance Unlock", "テーマカラー解放", "Desbloqueo de temas", "Déblocage des thèmes")) {
                Text(t("提交到账确认时，服务器保存支付宝交易单号、申请时间和确认时间。交易单号用于核对到账，主题色解锁状态绑定食记账号。", "提交到帳確認時，伺服器僅保存支付寶交易單號與驗證時間以綁定帳號解鎖狀態。", "Payment verification stores the submitted Alipay transaction ID and timestamp to bind theme unlock status to your account.", "支払い確認時には決済番号とタイムスタンプのみを照合し、アカウントにテーマ解放を紐づけます。", "La verificación guarda el ID de transacción para asociar el desbloqueo a tu cuenta.", "La vérification enregistre le numéro de transaction pour lier le déblocage à votre compte."))
            }

            Section("API Key") {
                Text(t("你的 AI API Key 使用 Android Keystore + AES-256 加密存储在设备的 EncryptedSharedPreferences 中。", "你的 AI API Key 使用 Android Keystore + AES-256 加密儲存在裝置的 EncryptedSharedPreferences 中。", "Your AI API Key is encrypted on device using Android Keystore + AES-256.", "API Key は Android Keystore + AES-256 で端末内に暗号化保存されます。", "Tu API Key se cifra en el dispositivo mediante Android Keystore + AES-256.", "Votre clé API est chiffrée localement via Android Keystore + AES-256."))
                Text(t("API Key 仅用于直接向 AI 厂商（如 DeepSeek、OpenAI 等）发送请求，不会经过任何中间服务器。", "API Key 僅用於直接向 AI 廠商（如 DeepSeek、OpenAI 等）發送請求，不經過任何中間伺服器。", "Keys are sent directly from your device to your chosen AI provider with no proxy in between.", "リクエストはお使いの端末から指定プロバイダーへ直接送信され、中継サーバーを経由しません。", "Las peticiones van directo de tu dispositivo al proveedor sin servidores intermedios.", "Les requêtes partent directement de votre appareil vers votre fournisseur IA sans intermédiaire."))
                Text(t("网络请求直接在你的设备和 AI 厂商服务器之间传输，我们无法访问你的 API Key 或请求内容。", "網路請求直接在你的裝置與 AI 廠商伺服器之間傳輸，我們無法存取你的 API Key 或內容。", "We never have access to your API Key or prompts.", "当社があなたのキーやプロンプトを閲覧することは一切ありません。", "Nunca tenemos acceso a tu clave ni al contenido de tus consultas.", "Nous n'avons jamais accès à votre clé ni à vos requêtes."))
            }

            Section(t("照片", "照片", "Photos", "写真", "Fotos", "Photos")) {
                Text(t("拍照识食功能产生的照片仅用于 AI 分析，临时保存在应用私有目录中，最多保留 3 天后自动清理。", "拍照辨識產生的照片僅用於 AI 分析，暫存於私人目錄，最多保留 3 天後自動清理。", "Meal scan photos are stored temporarily in app-private storage for up to 3 days and cleaned automatically.", "食事スキャンの写真はアプリ内専用領域に一時保存され、最大3日後に自動削除されます。", "Las fotos de comidas se guardan en almacenamiento privado como máximo 3 días antes de borrarse.", "Les photos de repas restent temporairement en stockage privé jusqu'à 3 jours."))
                Text(t("照片不会上传到任何服务器。", "照片不會上傳到任何伺服器。", "Photos are never uploaded to our servers.", "写真が運営サーバーにアップロードされることはありません。", "Las fotos nunca se suben a servidores propios.", "Les photos ne sont jamais envoyées sur nos serveurs."))
            }

            Section(t("权限使用", "權限使用", "Permissions", "アクセス権限", "Permisos", "Autorisations")) {
                Bullet(t("相机：仅用于拍摄食物照片", "相機：僅用於拍攝食物照片", "Camera: capture food or lab report photos", "カメラ：食事や検査票の撮影のみに使用", "Cámara: capturar fotos de comidas o análisis", "Caméra : photographier vos repas ou bilans"))
                Bullet(t("网络：用于账号服务和 AI API 调用", "網路：用於帳號服務與 AI API 呼叫", "Network: account sync and direct AI provider requests", "ネットワーク：アカウント機能および AI API 通信", "Red: funciones de cuenta y llamadas directas de IA", "Réseau : compte et requêtes IA directes"))
                Bullet(t("Health Connect：仅用于读取健康数据（可选，未来版本）", "Health Connect：僅用於讀取健康數據（可選，未來版本）", "Health Connect: optional health read integration", "Health Connect：健康データ連携（任意・今後の予定）", "Health Connect: lectura opcional de datos de salud", "Health Connect : lecture optionnelle des données santé"))
            }

            Section(t("开源承诺", "開源承諾", "Open Source", "オープンソース", "Código abierto", "Open Source")) {
                Text(t("食记 100% 开源（Apache 2.0 许可证），所有代码可在 GitHub 上审计。", "食記 100% 開源（Apache 2.0 授權條款），所有程式碼皆可在 GitHub 查閱。", "ShiJi is 100% open source under the Apache 2.0 License on GitHub.", "食記は Apache 2.0 ライセンスのもと GitHub で完全公開されています。", "ShiJi es 100% código abierto bajo licencia Apache 2.0 en GitHub.", "ShiJi est 100 % open source sous licence Apache 2.0 sur GitHub."))
                Text(t("你可以验证：API Key 的存储方式、网络请求的目标地址、数据是否被上传。每行代码都可见，无需信任，只需核实。", "你可以親自驗證金鑰儲存方式、網路請求目標與資料安全。每行程式碼皆公開可查，無需信任，只需核實。", "Every line covering key storage, endpoints, and local-first handling is auditable — don't trust, verify.", "キー管理や通信先などすべてのコードをご自身で検証できます。", "Puedes auditar cómo se cifran tus claves y hacia dónde va cada petición.", "Chaque ligne de code est vérifiable par vous-même."))
            }

            Section(t("联系我们", "聯絡我們", "Contact Us", "お問い合わせ", "Contacto", "Contact")) {
                Text(t("如有隐私问题或建议，请通过 GitHub Issues 联系我们。", "如有隱私問題或建議，請透過 GitHub Issues 聯絡我們。", "Reach out via GitHub Issues for privacy questions or suggestions.", "プライバシーに関するご質問・ご要望は GitHub Issues よりお寄せください。", "Escríbenos mediante GitHub Issues para dudas o sugerencias.", "Contactez-nous via GitHub Issues pour toute question ou suggestion."))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit = {}, onSoftware: () -> Unit = {}) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("关于食记", "關於食記", "About ShiJi", "アプリについて", "Acerca de ShiJi", "À propos de ShiJi"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = { IconButton(onClick = feedbackClick(onBack)) { Icon(Icons.Filled.ArrowBack, t("返回", "返回", "Back", "戻る", "Volver", "Retour")) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
        ) {
            Text("🍽️", style = MaterialTheme.typography.displayLarge)
            Text(t("食记", "食記", "ShiJi", "食記", "ShiJi", "ShiJi"), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(t("AI 驱动的饮食记录 App", "AI 驅動的飲食紀錄 App", "AI-Powered Nutrition & Health Companion", "AI がサポートする食事・健康ログ", "Diario nutricional y de salud con IA", "Compagnon nutrition et santé par IA"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))

            InfoRow(t("版本", "版本", "Version", "バージョン", "Versión", "Version"), "v" + androidx.compose.ui.res.stringResource(com.shiji.app.R.string.softops_version))
            OutlinedButton(onClick = feedbackClick(onSoftware)) {
                Text(t("检查更新与公告", "檢查更新與公告", "Updates & Notices", "更新とニュースを確認", "Buscar actualizaciones", "Mises à jour et annonces"))
            }
            InfoRow(t("平台", "平台", "Platform", "対応環境", "Plataforma", "Plateforme"), "Android 8.0+")
            InfoRow(t("技术栈", "技術架構", "Stack", "技術スタック", "Tecnología", "Technologies"), "Kotlin + Compose + Room + Hilt")
            InfoRow(t("许可证", "授權條款", "License", "ライセンス", "Licencia", "Licence"), "Apache 2.0")
            InfoRow(t("代码仓库", "程式碼庫", "Repository", "リポジトリ", "Repositorio", "Dépôt"), t("GitHub (开源)", "GitHub (開源)", "GitHub (Open Source)", "GitHub (オープンソース)", "GitHub (Código abierto)", "GitHub (Open Source)"))
            InfoRow(t("开发者", "開發者", "Developer", "開発", "Desarrollador", "Développeur"), "MMHM")
            Spacer(Modifier.height(16.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("🔓 ${t("开源承诺", "開源承諾", "Open-Source Commitment", "オープンソースの約束", "Compromiso Open Source", "Engagement Open Source")}",
                        fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        t(
                            "代码 100% 公开可审计。API Key 如何存储、网络请求发往何处、数据是否上传——每一行代码都可以验证，无需信任，只需核实。",
                            "程式碼 100% 公開可審計。API Key 如何儲存、網路請求發往何處、資料是否上傳——每一行程式碼都能驗證，無需信任，只需核實。",
                            "100% open source and auditable. Verify key storage, endpoints, and local-first privacy line by line.",
                            "すべてのソースコードが監査可能です。API Key の暗号化や通信先まで1行単位で検証できます。",
                            "Código 100% auditable. Comprueba línea a línea cómo protegemos tus claves y tus datos.",
                            "Code 100 % vérifiable : contrôlez le stockage des clés et les requêtes réseau ligne par ligne."
                        ),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        content()
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun Bullet(text: String) {
    Row(modifier = Modifier.padding(start = 8.dp, top = 2.dp, bottom = 2.dp)) {
        Text("•  ", style = MaterialTheme.typography.bodyMedium)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
