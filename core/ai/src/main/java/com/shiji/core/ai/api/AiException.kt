package com.shiji.core.ai.api

import com.shiji.core.common.i18n.tr
import kotlinx.serialization.json.Json
import com.shiji.core.common.i18n.tr
import kotlinx.serialization.json.JsonObject
import com.shiji.core.common.i18n.tr
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException

/**
 * Classified AI errors — drives friendly Chinese messages + fallback strategies.
 * Mapping from HTTP status / network exceptions happens in the adapter layer.
 */
sealed class AiException(
    override val message: String,
    cause: Throwable? = null
) : Exception(message, cause) {

    /** No provider configured at all / slot empty. */
    class NotConfigured(
        override val message: String = tr(
            "请先配置 AI API Key",
            "請先設定 AI API Key",
            "Please configure an AI API Key first",
            "先に AI の API Key を設定してください",
            "Configura primero tu API Key de IA",
            "Veuillez d'abord configurer votre clé API IA"
        )
    ) : AiException(message)

    /** 401 / 403 — key invalid, expired or lacking permission. */
    class Unauthorized(
        override val message: String = tr(
            "API Key 无效或已过期，请检查后重新配置",
            "API Key 無效或已過期，請檢查後重新設定",
            "Invalid or expired API Key — please check your settings",
            "API Key が無効または期限切れです。設定を確認してください",
            "API Key inválida o caducada; revisa tu configuración",
            "Clé API invalide ou expirée, veuillez vérifier vos paramètres"
        ),
        cause: Throwable? = null
    ) : AiException(message, cause)

    /** 429 — rate limit or quota exhausted. */
    class QuotaExceeded(
        override val message: String = tr(
            "API 调用次数受限或额度不足，请稍后再试",
            "API 呼叫次數受限或額度不足，請稍後再試",
            "Rate limit or quota exceeded — please try again later",
            "API の利用上限に達しました。しばらくしてからお試しください",
            "Límite o cuota de API excedida; inténtalo más tarde",
            "Quota ou limite d'appels API dépassée, réessayez plus tard"
        ),
        cause: Throwable? = null
    ) : AiException(message, cause)

    /** 400 — the request itself was rejected (bad params, model name, limits). */
    class BadRequest(
        override val message: String = tr(
            "请求参数有误，请检查模型名称等配置",
            "請求參數有誤，請檢查模型名稱等設定",
            "Invalid request parameters — check model name and endpoint",
            "リクエストパラメーターが不正です。モデル名等を確認してください",
            "Parámetros incorrectos; verifica el nombre del modelo",
            "Paramètres invalides, vérifiez le nom du modèle"
        ),
        cause: Throwable? = null
    ) : AiException(message, cause)

    /** 404 — usually wrong baseUrl or model name. */
    class NotFound(
        override val message: String = tr(
            "接口地址或模型不存在，请检查配置",
            "介面位址或模型不存在，請檢查設定",
            "Endpoint URL or model not found — verify configuration",
            "エンドポイント URL またはモデルが見つかりません",
            "URL o modelo no encontrado; revisa la configuración",
            "URL ou modèle introuvable, vérifiez la configuration"
        ),
        cause: Throwable? = null
    ) : AiException(message, cause)

    /** 5xx from the provider. */
    class ServerError(
        override val message: String = tr(
            "AI 服务暂时不可用，请稍后再试",
            "AI 服務暫時無法使用，請稍後再試",
            "AI service is temporarily unavailable — please retry later",
            "AI サービスが一時的に利用できません。後ほど再試行してください",
            "Servicio de IA temporalmente no disponible",
            "Service IA temporairement indisponible"
        ),
        cause: Throwable? = null
    ) : AiException(message, cause)

    /** Socket timeout / connect timeout. */
    class Timeout(
        override val message: String = tr(
            "请求超时，请检查网络后重试",
            "請求逾時，請檢查網路後重試",
            "Request timed out — check your connection and retry",
            "タイムアウトしました。ネットワークを確認して再試行してください",
            "Tiempo de espera agotado; comprueba tu conexión",
            "Délai dépassé, vérifiez votre connexion"
        ),
        cause: Throwable? = null
    ) : AiException(message, cause)

    /** No connectivity / DNS / TLS failures. */
    class Network(
        override val message: String = tr(
            "网络连接失败，请检查网络设置",
            "網路連線失敗，請檢查網路設定",
            "Network connection failed — please check your internet settings",
            "ネットワーク接続に失敗しました。通信環境をご確認ください",
            "Error de conexión de red; revisa tus ajustes",
            "Échec de connexion réseau, vérifiez vos paramètres"
        ),
        cause: Throwable? = null
    ) : AiException(message, cause)

    /** Model does not support the requested capability (e.g. vision). */
    class FeatureNotSupported(
        override val message: String = tr(
            "当前模型不支持该功能",
            "目前模型不支援此功能",
            "The selected model does not support this feature",
            "現在のモデルはこの機能に対応していません",
            "El modelo actual no admite esta función",
            "Le modèle actuel ne prend pas en charge cette fonction"
        )
    ) : AiException(message)

    /** AI output could not be parsed into the expected structure. */
    class ParseError(
        override val message: String = tr(
            "AI 返回格式异常，请重试",
            "AI 回傳格式異常，請重試",
            "Unexpected AI response format — please try again",
            "AI の応答形式を解析できませんでした。再試行してください",
            "Formato de respuesta de IA inesperado; inténtalo de nuevo",
            "Format de réponse IA inattendu, veuillez réessayer"
        ),
        cause: Throwable? = null
    ) : AiException(message, cause)

    /** Anything else. */
    class Unknown(
        override val message: String = tr(
            "AI 调用失败，请重试",
            "AI 呼叫失敗，請重試",
            "AI request failed — please retry",
            "AI リクエストに失敗しました。再試行してください",
            "Error al consultar la IA; inténtalo de nuevo",
            "Échec de la requête IA, veuillez réessayer"
        ),
        cause: Throwable? = null
    ) : AiException(message, cause)

    companion object {
        /** Map an HTTP error code + body to a classified exception. */
        fun fromHttpCode(code: Int, body: String): AiException {
            val detail = extractProviderMessage(body)
            return when (code) {
                400 -> BadRequest(
                    message = detail?.let {
                        "${tr("请求被拒绝：", "請求被拒絕：", "Request rejected: ", "リクエストが拒否されました: ", "Solicitud rechazada: ", "Requête rejetée : ")}$it"
                    } ?: BadRequest().message,
                    cause = IOException("HTTP 400: ${body.take(120)}")
                )
                401, 403 -> Unauthorized(
                    message = detail?.let {
                        "${tr("API Key 验证失败：", "API Key 驗證失敗：", "API Key verification failed: ", "API Key の認証に失敗しました: ", "Error de API Key: ", "Échec clé API : ")}$it"
                    } ?: Unauthorized().message,
                    cause = IOException("HTTP $code")
                )
                404 -> NotFound(
                    message = detail?.let {
                        "${tr("接口或模型不存在：", "介面或模型不存在：", "Endpoint or model not found: ", "API またはモデルが見つかりません: ", "No encontrado: ", "Introuvable : ")}$it"
                    } ?: NotFound().message,
                    cause = IOException("HTTP $code")
                )
                429 -> QuotaExceeded(cause = IOException("HTTP $code: $detail"))
                in 500..599 -> ServerError(cause = IOException("HTTP $code: $detail"))
                else -> Unknown(
                    message = tr(
                        "请求失败 (HTTP $code)${detail?.let { "：$it" } ?: ""}，请重试",
                        "請求失敗 (HTTP $code)${detail?.let { "：$it" } ?: ""}，請重試",
                        "Request failed (HTTP $code)${detail?.let { ": $it" } ?: ""} — please retry",
                        "リクエスト失敗 (HTTP $code)${detail?.let { ": $it" } ?: ""}。再試行してください",
                        "Error (HTTP $code)${detail?.let { ": $it" } ?: ""}; inténtalo de nuevo",
                        "Échec (HTTP $code)${detail?.let { " : $it" } ?: ""}, veuillez réessayer"
                    ),
                    cause = IOException(body.take(120))
                )
            }
        }

        /**
         * Pull the provider's own error message out of the standard
         * OpenAI-style error envelope: {"error": {"message": "..."}}.
         * This is what users need to see (e.g. "max_tokens 参数必须在 1 到 4095 之间").
         */
        private fun extractProviderMessage(body: String): String? =
            runCatching {
                val root = Json.parseToJsonElement(body).jsonObject
                when (val error = root["error"]) {
                    is JsonObject -> error["message"]?.jsonPrimitive?.content
                    is JsonPrimitive -> error.content
                    else -> root["message"]?.jsonPrimitive?.content
                }
            }.getOrNull()?.take(100)
    }
}
