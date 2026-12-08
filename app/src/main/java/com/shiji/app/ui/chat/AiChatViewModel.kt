package com.shiji.app.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shiji.app.domain.ai.AdvisorContextBuilder
import com.shiji.core.ai.api.AiException
import com.shiji.core.ai.api.ChatMessage
import com.shiji.core.ai.api.ChatRole
import com.shiji.core.ai.api.Prompts
import com.shiji.core.ai.manager.AiServiceManager
import com.shiji.core.common.i18n.AppLocale
import com.shiji.core.common.i18n.EffectiveLanguage
import com.shiji.core.common.i18n.tr
import com.shiji.core.common.result.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class AiChatViewModel @Inject constructor(
    private val aiServiceManager: AiServiceManager,
    private val contextBuilder: AdvisorContextBuilder
) : ViewModel() {

    data class ChatMessageUi(
        val id: String = UUID.randomUUID().toString(),
        val role: ChatRole,
        val content: String,
        val timestamp: Long = System.currentTimeMillis(),
        val isStreaming: Boolean = false,
        val isError: Boolean = false
    )

    data class ChatUiState(
        val messages: List<ChatMessageUi> = emptyList(),
        val isAiTyping: Boolean = false,
        val aiConfigured: Boolean = true,   // assume true until checked; avoids flicker
        val modelLabel: String = "",
        val userName: String = "Shawn"
    )

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var streamJob: Job? = null

    init {
        viewModelScope.launch {
            aiServiceManager.clients.collect { clients ->
                _uiState.update {
                    it.copy(aiConfigured = clients.hasChat, modelLabel = clients.chatLabel)
                }
            }
        }
    }

    val suggestedQueries: List<String>
        get() = when (AppLocale.effective) {
            EffectiveLanguage.ZH_CN -> listOf(
                "分析我今天的饮食",
                "本周饮食有什么可以改进的？",
                "推荐一份高蛋白晚餐",
                "减脂期能吃米饭吗？"
            )
            EffectiveLanguage.ZH_TW -> listOf(
                "分析我今天的飲食",
                "本週飲食有什麼可以改進的？",
                "推薦一份高蛋白晚餐",
                "減脂期能吃白飯嗎？"
            )
            EffectiveLanguage.EN -> listOf(
                "Analyze what I ate today",
                "What can I improve this week?",
                "Suggest a high-protein dinner",
                "Can I eat rice while losing fat?"
            )
            EffectiveLanguage.JA -> listOf(
                "今日の食事を分析して",
                "今週の食生活で改善点は？",
                "高たんぱくな夕食を提案して",
                "減量中でもご飯を食べていい？"
            )
            EffectiveLanguage.ES -> listOf(
                "Analiza lo que comí hoy",
                "¿Qué puedo mejorar esta semana?",
                "Sugiere una cena alta en proteínas",
                "¿Puedo comer arroz definiendo?"
            )
            EffectiveLanguage.FR -> listOf(
                "Analyse mes repas d'aujourd'hui",
                "Que puis-je améliorer cette semaine ?",
                "Propose un dîner riche en protéines",
                "Puis-je manger du riz en sèche ?"
            )
        }

    fun sendMessage(text: String, userName: String = _uiState.value.userName) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _uiState.value.isAiTyping) return

        val userMsg = ChatMessageUi(role = ChatRole.USER, content = trimmed)
        val aiPlaceholder = ChatMessageUi(role = ChatRole.ASSISTANT, content = "", isStreaming = true)
        _uiState.update {
            it.copy(messages = it.messages + userMsg + aiPlaceholder, isAiTyping = true)
        }

        streamJob = viewModelScope.launch {
            val hasData = contextBuilder.hasAnyData()
            val systemPrompt = if (hasData) {
                Prompts.buildAdvisorSystemPrompt(contextBuilder.build(userName))
            } else {
                Prompts.ADVISOR_FALLBACK_SYSTEM
            }

            // Rolling window: last 10 exchanges keep context without blowing up tokens.
            val history = _uiState.value.messages
                .filter { !it.isStreaming && !it.isError }
                .dropLast(1) // exclude the placeholder we just added
                .takeLast(20)
                .map { ChatMessage(role = it.role, content = it.content) }

            aiServiceManager.chatStream(history, systemPrompt)
                .catch { e -> markStreamFailed(e) }
                .collect { chunk -> appendToStream(chunk) }
            finalizeStream()
        }
    }

    fun retryLast(userName: String = _uiState.value.userName) {
        val lastUser = _uiState.value.messages.lastOrNull { it.role == ChatRole.USER } ?: return
        // Drop the failed/last AI bubble, then resend.
        _uiState.update { state ->
            val msgs = state.messages.toMutableList()
            while (msgs.isNotEmpty() && msgs.last().role == ChatRole.ASSISTANT) msgs.removeAt(msgs.lastIndex)
            state.copy(messages = msgs, isAiTyping = false)
        }
        sendMessage(lastUser.content, userName)
    }

    fun stopGenerating() {
        streamJob?.cancel()
        finalizeStream()
    }

    fun clearHistory() {
        streamJob?.cancel()
        _uiState.update { it.copy(messages = emptyList(), isAiTyping = false) }
    }

    // ==================== stream helpers ====================

    private fun appendToStream(chunk: String) {
        _uiState.update { state ->
            val msgs = state.messages.toMutableList()
            val last = msgs.lastOrNull() ?: return@update state
            if (last.role != ChatRole.ASSISTANT || !last.isStreaming) return@update state
            msgs[msgs.lastIndex] = last.copy(content = last.content + chunk)
            state.copy(messages = msgs)
        }
    }

    private fun finalizeStream() {
        _uiState.update { state ->
            val msgs = state.messages.toMutableList()
            val last = msgs.lastOrNull()
            if (last != null && last.isStreaming) {
                msgs[msgs.lastIndex] = if (last.content.isBlank()) {
                    last.copy(
                        content = tr("（回复为空，请重试）", "（回覆為空，請重試）", "(Empty response — please retry)", "（応答が空でした。再試行してください）", "(Respuesta vacía; reintenta)", "(Réponse vide, réessayez)"),
                        isStreaming = false,
                        isError = true
                    )
                } else {
                    last.copy(isStreaming = false)
                }
            }
            state.copy(messages = msgs, isAiTyping = false)
        }
    }

    private fun markStreamFailed(e: Throwable) {
        val msg = when (e) {
            is AiException -> e.message
            else -> AiException.Unknown(cause = e).message
        } ?: tr("AI 调用失败，请重试", "AI 呼叫失敗，請重試", "AI request failed — please retry", "AI リクエストに失敗しました", "Error de IA; reintenta", "Échec de l'IA, réessayez")
        _uiState.update { state ->
            val msgs = state.messages.toMutableList()
            val last = msgs.lastOrNull()
            if (last != null && last.isStreaming) {
                msgs[msgs.lastIndex] = last.copy(content = "❌ $msg", isStreaming = false, isError = true)
            }
            state.copy(messages = msgs, isAiTyping = false)
        }
    }
}
