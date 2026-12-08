package com.shiji.app.ui.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.shiji.core.common.i18n.tr
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shiji.app.BuildConfig
import com.shiji.app.R
import com.shiji.app.ui.theme.AppearanceTone
import com.shiji.app.ui.theme.ThemeAccent
import com.shiji.app.ui.theme.MetricColor
import com.shiji.app.ui.theme.LauncherColor
import com.shiji.app.ui.theme.updatePinnedLauncherIcon
import com.shiji.core.common.security.EncryptedKeyStore
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.UUID
import org.json.JSONArray
import com.shiji.core.data.dao.FoodRecordDao
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withTimeoutOrNull
import com.shiji.core.data.dao.DietReportRow
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class Picture(val id: String, val bitmap: Bitmap)
data class AccountState(
    val username: String? = null,
    val gender: String? = null,
    val busy: Boolean = true,
    val error: String? = null,
    val picture: Picture? = null,
    val supportTicket: Int? = null
)

private class AccountFailure(val status: Int, message: String) : IOException(message)

internal const val AccountAppearancePreferences = "account_appearance"
internal const val AccountAppearanceVariant = "overview_variant"
internal const val AccountAppearanceVariantCount = 3

@HiltViewModel
class AccountViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: EncryptedKeyStore,
    private val foodDao: FoodRecordDao,
    client: OkHttpClient
) : ViewModel() {
    private val endpoint = context.getString(R.string.account_endpoint)
    private val http = client.newBuilder().followRedirects(false).retryOnConnectionFailure(false)
        .apply {
            if (android.net.Uri.parse(endpoint).host == "10.0.2.2") proxy(java.net.Proxy.NO_PROXY)
        }.build()
    private val mutableState = MutableStateFlow(AccountState())
    val state = mutableState.asStateFlow()
    private var token: String? = null
    private var expiry: Job? = null

    fun refreshPicture() {
        if (!mutableState.value.busy) runRequest { fetchPicture() }
    }

    private suspend fun fetchPicture() {
        mutableState.value = mutableState.value.copy(picture = null)
        val json = call("captcha")
        val bytes = Base64.decode(json.getString("image_png"), Base64.DEFAULT)
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw IOException(tr("验证码图片无效", "驗證碼圖片無效", "Invalid captcha image", "認証コード画像が無効です", "Imagen de verificación no válida", "Image de vérification invalide"))
        mutableState.value = mutableState.value.copy(picture = Picture(json.getString("captcha_id"), bitmap))
    }

    fun authenticate(username: String, password: String, answer: String, register: Boolean, gender: String?) {
        val picture = mutableState.value.picture ?: return
        if (mutableState.value.busy) return
        runRequest {
            val data = JSONObject().put("username", username.trim()).put("password", password)
                .put("captcha_id", picture.id).put("captcha_answer", answer.trim())
            mutableState.value = mutableState.value.copy(picture = null)
            if (register) data.put("gender", gender)
            val session = try {
                call(if (register) "register" else "login", data)
            } catch (error: IOException) {
                fetchPicture()
                throw error
            }
            session.put("expires_at", System.currentTimeMillis() + session.getLong("expires_in") * 1000L)
            store.setAccountSession(session.toString())
            val appearance = context.getSharedPreferences(AccountAppearancePreferences, Context.MODE_PRIVATE)
            val variant = (appearance.getInt(AccountAppearanceVariant, 0) + 1) % AccountAppearanceVariantCount
            appearance.edit().putInt(AccountAppearanceVariant, variant).apply()
            restore(session)
        }
    }

    fun saveGender(gender: String) {
        if (mutableState.value.busy || token == null) return
        runRequest {
            val profile = call("me", JSONObject().put("gender", gender), method = "PATCH")
            cacheGender(profile)
        }
    }

    private fun cacheGender(profile: JSONObject) {
        val gender = profile.optString("gender").takeUnless { profile.isNull("gender") }
        store.accountSession()?.let {
            store.setAccountSession(JSONObject(it).put("gender", gender).toString())
        }
        mutableState.value = mutableState.value.copy(gender = gender)
    }

    fun openSupport() {
        mutableState.value = mutableState.value.copy(supportTicket = null, error = null)
        refreshPicture()
    }

    fun submitSupport(passwordHelp: Boolean, username: String, contact: String, message: String, answer: String) {
        if (mutableState.value.busy) return
        val picture = mutableState.value.picture ?: return
        runRequest {
            val data = JSONObject().put("category", if (passwordHelp) "password" else "general")
                .put("contact", contact.trim()).put("message", message.trim())
                .put("captcha_id", picture.id).put("captcha_answer", answer)
            if (username.isNotBlank()) data.put("username", username.trim())
            mutableState.value = mutableState.value.copy(picture = null)
            try {
                val id = call("support", data, accountRoot = true).getInt("id")
                mutableState.value = mutableState.value.copy(supportTicket = id)
            } catch (e: IOException) {
                try { fetchPicture() } catch (_: IOException) { }
                throw e
            }
        }
    }

    fun logout() {
        if (mutableState.value.busy) return
        runRequest {
            call("logout", JSONObject())
            clear()
        }
    }

    private var recordedDay: Pair<String, LocalDate>? = null

    suspend fun recordUsageDay() {
        val username = state.value.username ?: return
        val today = LocalDate.now(ZoneId.of("Asia/Shanghai"))
        val key = username to today
        if (recordedDay == key) return
        call("activity", JSONObject(), reports = true)
        recordedDay = key
    }

    private val reportPrefs = context.getSharedPreferences("shiji_card_delivery", Context.MODE_PRIVATE)
    private val source = reportPrefs.getString("source", null) ?: UUID.randomUUID().toString().also {
        reportPrefs.edit().putString("source", it).apply()
    }
    private val sent = mutableMapOf<Pair<String, Int>, String>()
    private val mutableCard = MutableStateFlow<DietCard?>(null)
    val card = mutableCard.asStateFlow()

    suspend fun observeDelivery() {
        val owner = state.value.username ?: return
        withTimeoutOrNull(15 * 60_000L) {
            foodDao.reportRows(owner, "2000-01-01", "2100-12-31").distinctUntilChanged().collect { rows ->
                if (state.value.username == owner) {
                    updateLocalCard(owner, LocalDate.now(ZoneId.of("Asia/Shanghai")), rows)
                    recordUsageDay()
                    uploadOverview(owner, rows)
                }
            }
        }
    }

    private fun updateLocalCard(owner: String, today: LocalDate, rows: List<DietReportRow>) {
        val year = today.year - 1
        mutableCard.value = if (today.dayOfYear == 1 && !reportPrefs.getBoolean("seen:$owner:$year", false)) {
            localDietCard(year, rows)
        } else null
    }

    private suspend fun uploadOverview(owner: String, rows: List<DietReportRow>) {
        val byYear = rows.groupBy { it.day.take(4).toInt() }
        val key = "years:$owner"
        val previous = reportPrefs.getStringSet(key, emptySet()).orEmpty()
        for (year in byYear.keys + previous.map(String::toInt)) {
            if (state.value.username != owner) return
            val records = byYear[year].orEmpty()
            val body = JSONObject().put("version", 3)
                .put("days", JSONArray(records.map { it.day }.distinct()))
            val fingerprint = body.toString()
            if (sent[owner to year] != fingerprint) {
                // Remember the year before sending, so even an interrupted response can be reconciled.
                reportPrefs.edit().putStringSet(key, previous + byYear.keys.map(Int::toString)).apply()
                call("diet/$year/$source", body, reports = true, method = "PUT")
                sent[owner to year] = fingerprint
            }
        }
        reportPrefs.edit().putStringSet(key, byYear.keys.map(Int::toString).toSet()).apply()
    }

    fun closeCard() {
        val card = mutableCard.value ?: return
        val owner = state.value.username ?: return
        reportPrefs.edit().putBoolean("seen:$owner:${card.year}", true).apply()
        mutableCard.value = null
    }

    internal var themeStatus by androidx.compose.runtime.mutableStateOf("locked")
        private set
    private val guestAppearanceOwner =
        if (BuildConfig.DEBUG || BuildConfig.UNLOCK_APPEARANCE) ":debug-guest:" else null
    internal val colorsAvailable get() = guestAppearanceOwner != null || themeStatus == "unlocked"
    private val appearanceOwner get() = state.value.username ?: guestAppearanceOwner

    internal var themeAccent by androidx.compose.runtime.mutableStateOf<ThemeAccent?>(null)
        private set
    internal var metricColors by androidx.compose.runtime.mutableStateOf<Map<MetricColor, String>>(emptyMap())
        private set
    internal var appearanceTones by androidx.compose.runtime.mutableStateOf<Map<AppearanceTone, String>>(emptyMap())
        private set
    internal var launcherColor by androidx.compose.runtime.mutableStateOf(LauncherColor.Original)
        private set
    internal var themeError by androidx.compose.runtime.mutableStateOf<String?>(null)
        private set
    internal var themeBusy by androidx.compose.runtime.mutableStateOf(false)
        private set

    internal fun selectAccent(accent: ThemeAccent?) {
        val username = appearanceOwner ?: return
        if (!colorsAvailable) return
        if (accent == ThemeAccent.TransFlag) selectLauncherColor(LauncherColor.Dawn)
        else if (themeAccent == ThemeAccent.TransFlag && launcherColor == LauncherColor.Dawn) {
            selectLauncherColor(LauncherColor.Original)
        }
        reportPrefs.edit().putString("theme:$username", accent?.name).apply()
        themeAccent = accent
    }

    internal fun selectMetricColor(metric: MetricColor, hex: String?) {
        val username = appearanceOwner ?: return
        if (!colorsAvailable || (hex != null && ThemeAccent.custom(hex) == null)) return
        reportPrefs.edit().putString("metric:$username:${metric.name}", hex).apply()
        metricColors = if (hex == null) metricColors - metric else metricColors + (metric to hex)
    }

    internal fun selectAppearanceTone(tone: AppearanceTone, hex: String?) {
        val username = appearanceOwner ?: return
        if (!colorsAvailable || (hex != null && ThemeAccent.custom(hex) == null)) return
        reportPrefs.edit().putString("tone:$username:${tone.name}", hex).apply()
        appearanceTones = if (hex == null) appearanceTones - tone else appearanceTones + (tone to hex)
    }

    internal fun selectLauncherColor(color: LauncherColor) {
        val username = appearanceOwner ?: return
        if (!colorsAvailable) return
        color.apply(context)
        runCatching { updatePinnedLauncherIcon(context, color) }
        launcherColor = color
        reportPrefs.edit().putString("launcher:$username", color.name).apply()
    }

    internal fun refreshTheme(receipt: String? = null) {
        if (BuildConfig.UNLOCK_APPEARANCE) return
        val username = state.value.username ?: return
        val session = token ?: return
        if (themeBusy) return
        themeBusy = true
        themeError = null
        viewModelScope.launch {
            try {
                val body = receipt?.let { JSONObject().put("receipt", it) }
                val result = call(if (body == null) "theme" else "theme/request", body, accountRoot = true)
                if (state.value.username != username || token != session) return@launch
                themeStatus = result.optString("status", "locked")
                if (themeStatus == "unlocked") {
                    reportPrefs.edit().putBoolean("unlocked:$username", true).apply()
                    restoreAccent(username)
                } else {
                    reportPrefs.edit().remove("unlocked:$username").apply()
                    if (colorsAvailable) restoreAccent(username) else resetAppearance()
                }
            } catch (e: AccountFailure) {
                if (token == session) themeError = e.message
            } catch (_: IOException) {
                if (token == session) themeError = tr(
                    "暂时无法连接账号服务，请稍后重试。",
                    "暫時無法連線帳號服務，請稍後重試。",
                    "Unable to reach the account service. Please try again later.",
                    "アカウントサービスに接続できません。しばらくしてからもう一度お試しください。",
                    "No se puede conectar con el servicio de cuentas. Inténtalo más tarde.",
                    "Impossible de joindre le service de compte. Veuillez réessayer plus tard."
                )
            } finally {
                themeBusy = false
            }
        }
    }

    private fun restoreAccent(username: String) {
        themeAccent = ThemeAccent.fromStored(reportPrefs.getString("theme:$username", null))
        metricColors = MetricColor.entries.mapNotNull { metric ->
            reportPrefs.getString("metric:$username:${metric.name}", null)?.let { metric to it }
        }.toMap()
        appearanceTones = AppearanceTone.entries.mapNotNull { tone ->
            reportPrefs.getString("tone:$username:${tone.name}", null)?.let { tone to it }
        }.toMap()
        val icon = reportPrefs.getString("launcher:$username", null)
        launcherColor = LauncherColor.entries.find { it.name == icon }
            ?: if (themeAccent == ThemeAccent.TransFlag) LauncherColor.Dawn else LauncherColor.Original
        launcherColor.apply(context)
    }

    private fun resetAppearance() {
        themeAccent = null
        metricColors = emptyMap()
        appearanceTones = emptyMap()
        launcherColor = LauncherColor.Original
        launcherColor.apply(context)
    }

    fun dismissError() { mutableState.value = mutableState.value.copy(error = null) }

    internal fun reloadAppearance() {
        val owner = appearanceOwner ?: return
        if (colorsAvailable) restoreAccent(owner)
    }

    private fun restore(session: JSONObject) {
        token = session.getString("access_token")
        val username = session.getString("username")
        mutableState.value = mutableState.value.copy(username = username, gender = session.optString("gender").takeUnless { session.isNull("gender") })
        themeStatus = if (reportPrefs.getBoolean("unlocked:$username", false)) "unlocked" else "locked"
        if (colorsAvailable) restoreAccent(username) else resetAppearance()
        expiry?.cancel()
        expiry = viewModelScope.launch {
            delay((session.getLong("expires_at") - System.currentTimeMillis()).coerceAtLeast(0))
            clear()
        }
    }

    private fun clear() {
        expiry?.cancel()
        mutableCard.value = null
        themeStatus = "locked"
        if (guestAppearanceOwner != null) restoreAccent(guestAppearanceOwner) else resetAppearance()
        themeError = null
        token = null
        store.setAccountSession(null)
        mutableState.value = mutableState.value.copy(username = null, gender = null)
    }

    private fun runRequest(action: suspend () -> Unit) {
        mutableState.value = mutableState.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: AccountFailure) {
                if (e.status == 401 && token != null) clear()
                mutableState.value = mutableState.value.copy(error = e.message)
            } catch (_: IOException) {
                mutableState.value = mutableState.value.copy(
                    error = tr(
                        "暂时连不上账号服务，请检查网络后重试。",
                        "暫時連不上帳號服務，請檢查網路後重試。",
                        "Unable to reach the account service. Check your connection and try again.",
                        "アカウントサービスに接続できません。ネットワークを確認して再試行してください。",
                        "No se puede conectar con el servicio de cuentas. Revisa tu conexión e inténtalo de nuevo.",
                        "Impossible de joindre le service de compte. Vérifiez votre connexion et réessayez."
                    )
                )
            } finally {
                mutableState.value = mutableState.value.copy(busy = false)
            }
        }
    }

    private suspend fun call(path: String, body: JSONObject? = null, reports: Boolean = false, method: String = "POST", accountRoot: Boolean = false): JSONObject {
        val base = when {
            reports -> endpoint.removeSuffix("/auth") + "/reports"
            accountRoot -> endpoint.removeSuffix("/auth")
            else -> endpoint
        }
        val request = Request.Builder().url("$base/$path")
        token?.let { request.header("Authorization", "Bearer $it") }
        body?.let { request.method(method, it.toString().toRequestBody("application/json".toMediaType())) }
        return withContext(Dispatchers.IO) {
            http.newCall(request.build()).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                val json = if (raw.isBlank()) JSONObject() else runCatching { JSONObject(raw) }
                    .getOrElse {
                        throw IOException(tr(
                            "账号服务响应无效",
                            "帳號服務回應無效",
                            "Invalid response from account service",
                            "アカウントサービスからの応答が無効です",
                            "Respuesta no válida del servicio de cuentas",
                            "Réponse invalide du service de compte"
                        ))
                    }
                if (!response.isSuccessful) throw AccountFailure(response.code,
                    json.optString("message", tr(
                        "请求失败（HTTP ${response.code}），请稍后重试。",
                        "請求失敗（HTTP ${response.code}），請稍後重試。",
                        "Request failed (HTTP ${response.code}). Please try again later.",
                        "リクエストに失敗しました（HTTP ${response.code}）。しばらくしてからもう一度お試しください。",
                        "Error en la solicitud (HTTP ${response.code}). Inténtalo más tarde.",
                        "Échec de la requête (HTTP ${response.code}). Veuillez réessayer plus tard."
                    )))
                json
            }
        }
    }

    init {
        runRequest {
            val saved = store.accountSession()?.let { JSONObject(it) }
            if (saved != null && saved.getLong("expires_at") > System.currentTimeMillis()) {
                restore(saved)
                cacheGender(call("me"))
            } else clear()
        }
    }
}
