package com.shiji.app.ui.softops

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shiji.app.R
import com.shiji.core.common.i18n.tr
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.Proxy
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject

data class SoftwareUpdate(val version: String, val notes: String, val url: String?, val required: Boolean)
private data class VersionCheck(val update: SoftwareUpdate?, val published: Boolean)

data class SoftwareNotice(val title: String, val content: String)
data class SoftwareState(
    val loading: Boolean = false,
    val checked: Boolean = false,
    val published: Boolean = false,
    val update: SoftwareUpdate? = null,
    val notices: List<SoftwareNotice>? = null,
    val error: String? = null
)

@HiltViewModel
class SoftwareViewModel @Inject constructor(@ApplicationContext context: Context) : ViewModel() {
    val version = context.getString(R.string.softops_version)
    private val appKey = context.getString(R.string.softops_app_key)
    private val channel = context.getString(R.string.softops_channel)
    private val api = context.getString(R.string.account_endpoint).removeSuffix("/shiji/auth").toHttpUrl()
    private val http = OkHttpClient.Builder().callTimeout(8, TimeUnit.SECONDS)
        .followRedirects(false)
        .apply { if (api.host == "10.0.2.2") proxy(Proxy.NO_PROXY) }
        .build()
    private val prefs = context.getSharedPreferences("softops", Context.MODE_PRIVATE)
    private val mutableState = MutableStateFlow(SoftwareState())
    val state = mutableState.asStateFlow()

    suspend fun reportActive() {
        // Debug installs must not inflate production analytics.
        if (channel == "debug" && api.host != "10.0.2.2") return
        val today = LocalDate.now(ZoneId.of("Asia/Shanghai")).toString()
        if (prefs.getString("last_day", null) == today) return
        val installation = prefs.getString("installation", null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString("installation", it).apply()
        }
        val id = UUID.nameUUIDFromBytes("$installation:$today".toByteArray()).toString()
        val event = JSONObject().put("event_id", id).put("event_name", "app_active")
            .put("client_time", System.currentTimeMillis())
        val batch = JSONObject().put("installation_id", installation).put("version", version)
            .put("platform", "android").put("channel", channel).put("events", JSONArray().put(event))
        try {
            val result = JSONObject(call("ingest/events", body = batch))
            if (result.optInt("accepted") + result.optInt("duplicated") > 0) {
                prefs.edit().putString("last_day", today).apply()
            }
        } catch (_: IOException) {
            // A later foreground check retries with the same event ID.
        } catch (_: JSONException) {
            // An invalid response is never acknowledged.
        }
    }

    fun refresh() {
        if (state.value.loading) return
        mutableState.value = SoftwareState(loading = true)
        viewModelScope.launch {
            val versionCheck = requestResult {
                val result = JSONObject(call("client/version/check", "current_version"))
                val latest = result.optJSONObject("latest")
                val update = if (!result.optBoolean("has_update") || latest == null) null
                else SoftwareUpdate(latest.getString("version"), latest.optString("changelog"),
                    latest.optString("download_url").toHttpUrlOrNullHttps(), result.optBoolean("force_update"))
                VersionCheck(update, result.optString("reason") != "no_published_version")
            }
            val announcements = requestResult {
                val result = JSONArray(call("client/announcements", "version"))
                List(result.length()) { index ->
                    val notice = result.getJSONObject(index)
                    SoftwareNotice(notice.getString("title"), notice.getString("content"))
                }
            }
            mutableState.value = SoftwareState(checked = versionCheck.isSuccess, update = versionCheck.getOrNull()?.update,
                published = versionCheck.getOrNull()?.published == true,
                notices = announcements.getOrNull(), error = if (versionCheck.isFailure || announcements.isFailure)
                    tr("部分内容暂时无法获取，请稍后重试。", "部分內容暫時無法取得，請稍後重試。", "Some info couldn't be loaded — try again later.", "一部の情報を取得できませんでした。後ほど再試行してください。", "No se pudo cargar parte del contenido; inténtalo luego.", "Contenu partiellement indisponible, réessayez plus tard.") else null)
        }
    }

    private suspend fun <T> requestResult(action: suspend () -> T): Result<T> = try {
        Result.success(action())
    } catch (e: IOException) {
        Result.failure(e)
    } catch (e: JSONException) {
        Result.failure(e)
    }

    private suspend fun call(path: String, versionParam: String? = null, body: JSONObject? = null): String =
        withContext(Dispatchers.IO) {
            val url = api.newBuilder().addPathSegments(path).apply {
                if (versionParam != null) {
                    addQueryParameter(versionParam, version)
                    addQueryParameter("platform", "android")
                    addQueryParameter("channel", channel)
                }
            }.build()
            val builder = Request.Builder().url(url).header("X-App-Key", appKey)
            body?.let { builder.post(it.toString().toRequestBody("application/json".toMediaType())) }
            http.newCall(builder.build()).execute().use { response ->
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                response.body?.string().orEmpty()
            }
        }

    private fun String.toHttpUrlOrNullHttps(): String? =
        runCatching { toHttpUrl() }.getOrNull()?.takeIf { it.isHttps && it.username.isEmpty() && it.password.isEmpty() }
            ?.toString()
}
