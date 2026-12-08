package com.shiji.core.ai.api

import com.shiji.core.common.i18n.tr

/**
 * Catalog of supported AI providers (multimodal models + custom endpoint).
 * Single source of truth — used by the settings UI and the service manager.
 */
object ProviderCatalog {

    data class ProviderSpec(
        val id: String,                    // stable key: "deepseek", "kimi", ...
        val displayName: String,
        val baseUrl: String,               // empty for custom (user must fill)
        val defaultChatModel: String,
        val defaultVisionModel: String?,   // null = no vision support
        val isVisionCapable: Boolean,
        val description: String,
        val emoji: String,
        val keyHint: String = "sk-..."
    ) {
        val isCustom: Boolean get() = id == CUSTOM_ID

        fun localizedName(): String = when (id) {
            "qwen" -> tr("通义千问 (Qwen)", "通義千問 (Qwen)", "Qwen (Alibaba)", "Qwen (通義千問)", "Qwen (Alibaba)", "Qwen (Alibaba)")
            "glm" -> tr("智谱 GLM", "智譜 GLM", "Zhipu GLM", "Zhipu GLM", "Zhipu GLM", "Zhipu GLM")
            CUSTOM_ID -> tr("自定义端点", "自訂端點", "Custom Endpoint", "カスタムエンドポイント", "Endpoint personalizado", "Endpoint personnalisé")
            else -> displayName
        }

        fun localizedDesc(): String = when (id) {
            "deepseek" -> tr(
                "文本对话 + 视觉识图（deepseek-v4-flash 等）",
                "文字對話 + 視覺辨識（deepseek-v4-flash 等）",
                "Chat & Vision multimodal (deepseek-v4-flash, etc.)",
                "テキスト対話＋画像認識（deepseek-v4-flash 等）",
                "Texto + Visión multimodal (deepseek-v4-flash, etc.)",
                "Texte + Vision multimodale (deepseek-v4-flash, etc.)"
            )
            "kimi" -> tr(
                "文本 + 视觉多模态（kimi-k2.6 / moonshot-v1 等）",
                "文字 + 視覺多模態（kimi-k2.6 / moonshot-v1 等）",
                "Text + Vision multimodal (kimi-k2.6 / moonshot-v1)",
                "テキスト＋画像認識（kimi-k2.6 / moonshot-v1 等）",
                "Texto + Visión multimodal (kimi-k2.6 / moonshot-v1)",
                "Texte + Vision multimodale (kimi-k2.6 / moonshot-v1)"
            )
            "qwen" -> tr(
                "文本 + 视觉多模态（qwen-plus / qwen-vl-plus 等）",
                "文字 + 視覺多模態（qwen-plus / qwen-vl-plus 等）",
                "Text + Vision multimodal (qwen-plus / qwen-vl-plus)",
                "テキスト＋画像認識（qwen-plus / qwen-vl-plus 等）",
                "Texto + Visión multimodal (qwen-plus / qwen-vl-plus)",
                "Texte + Vision multimodale (qwen-plus / qwen-vl-plus)"
            )
            "glm" -> tr(
                "文本 + 视觉多模态（glm-4v-flash / glm-4v 等）",
                "文字 + 視覺多模態（glm-4v-flash / glm-4v 等）",
                "Text + Vision multimodal (glm-4v-flash / glm-4v)",
                "テキスト＋画像認識（glm-4v-flash / glm-4v 等）",
                "Texto + Visión multimodal (glm-4v-flash / glm-4v)",
                "Texte + Vision multimodale (glm-4v-flash / glm-4v)"
            )
            else -> tr(
                "OpenAI 兼容 API（多模态 / 中转 / 自部署）",
                "OpenAI 相容 API（多模態 / 中繼 / 自部署）",
                "OpenAI-compatible API (OpenAI / Proxy / Self-hosted)",
                "OpenAI 互換 API（OpenAI / プロキシ / セルフホスト）",
                "API compatible con OpenAI (OpenAI / Proxy / Propia)",
                "API compatible OpenAI (OpenAI / Proxy / Auto-hébergée)"
            )
        }
    }

    const val CUSTOM_ID = "custom"

    val all: List<ProviderSpec> = listOf(
        ProviderSpec(
            id = "deepseek",
            displayName = "DeepSeek",
            baseUrl = "https://api.deepseek.com/v1",
            defaultChatModel = "deepseek-v4-flash",
            defaultVisionModel = "deepseek-v4-flash",
            isVisionCapable = true,
            description = "文本对话 + 视觉识图（deepseek-v4-flash 等）",
            emoji = "🦈"
        ),
        ProviderSpec(
            id = "kimi",
            displayName = "Kimi (Moonshot)",
            baseUrl = "https://api.moonshot.cn/v1",
            defaultChatModel = "kimi-k2.6",
            defaultVisionModel = "kimi-k2.6",
            isVisionCapable = true,
            description = "文本 + 视觉多模态（kimi-k2.6 / moonshot-v1 等）",
            emoji = "🌙"
        ),
        ProviderSpec(
            id = "qwen",
            displayName = "通义千问 (Qwen)",
            baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
            defaultChatModel = "qwen-plus",
            defaultVisionModel = "qwen-vl-plus",
            isVisionCapable = true,
            description = "文本 + 视觉多模态（qwen-plus / qwen-vl-plus 等）",
            emoji = "☁️"
        ),
        ProviderSpec(
            id = "glm",
            displayName = "智谱 GLM",
            baseUrl = "https://open.bigmodel.cn/api/paas/v4",
            defaultChatModel = "glm-4-flash",
            defaultVisionModel = "glm-4v-flash",
            isVisionCapable = true,
            description = "文本 + 视觉多模态（glm-4v-flash / glm-4v 等）",
            emoji = "🧠"
        ),
        ProviderSpec(
            id = CUSTOM_ID,
            displayName = "自定义端点",
            baseUrl = "",
            defaultChatModel = "gpt-4o-mini",
            defaultVisionModel = "gpt-4o",
            isVisionCapable = true,
            description = "OpenAI 兼容 API（多模态 / 中转 / 自部署）",
            emoji = "🔌"
        )
    )

    fun byId(id: String): ProviderSpec? = all.firstOrNull { it.id == id }
}
