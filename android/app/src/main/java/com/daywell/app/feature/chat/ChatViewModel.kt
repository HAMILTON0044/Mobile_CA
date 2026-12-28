package com.daywell.app.feature.chat

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daywell.app.R
import com.daywell.app.core.network.apiError
import com.google.gson.JsonParseException
import kotlinx.coroutines.launch
import retrofit2.Response
import retrofit2.http.*
import java.io.IOException
import java.util.UUID

/** @author lycalyc */
internal interface ChatApi {
    @GET("chat/sessions") suspend fun sessions(): Response<List<Conversation>>
    @GET("chat/sessions/{id}") suspend fun history(@Path("id") id: String): Response<List<StoredTurn>>
    @DELETE("chat/sessions/{id}") suspend fun delete(@Path("id") id: String): Response<Unit>
    @POST("chat/messages") suspend fun ask(@Body question: Question): Response<Answer>
}

/** @author lycalyc */
internal data class Conversation(val sessionId: String, val title: String, val lastId: Long)
/** @author lycalyc */
internal data class Question(val message: String, val sessionId: String? = null,
    val requestId: String? = null, val lastId: Long? = null)
/** @author lycalyc */
internal data class Answer(val reply: String?, val sessionId: String?, val id: Long)
/** @author lycalyc */
internal data class StoredTurn(val id: Long, val question: String, val answer: String)
/** @author lycalyc */
internal data class Turn(val question: String, val answer: String? = null, val error: Int? = null,
    val request: Question? = null)

/** Only the signed-in API can load conversations. Never persist chat text in shared preferences. @author lycalyc */
internal class ChatViewModel(private val api: ChatApi) : ViewModel() {
    var draft by mutableStateOf("")
        private set
    var turns by mutableStateOf<List<Turn>>(emptyList())
        private set
    var sessions by mutableStateOf<List<Conversation>>(emptyList())
        private set
    var active by mutableStateOf<Conversation?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var historyError by mutableStateOf(false)
        private set

    init { reload() }

    fun edit(text: String) { if (text.length <= 1000) draft = text }

    private fun runTask(onError: () -> Unit = { historyError = true }, work: suspend () -> Unit) {
        if (busy) return
        busy = true
        historyError = false
        viewModelScope.launch {
            try { work() }
            catch (_: IOException) { onError() }
            catch (_: JsonParseException) { onError() }
            finally { busy = false }
        }
    }

    fun reload() = runTask {
        sessions = api.sessions().body() ?: throw IOException()
        val previous = active?.sessionId
        load(sessions.firstOrNull { it.sessionId == previous } ?: sessions.firstOrNull())
    }

    fun open(chat: Conversation?) = runTask { load(chat) }

    private suspend fun load(chat: Conversation?) {
        val rows = if (chat == null) emptyList() else api.history(chat.sessionId).body() ?: throw IOException()
        active = chat?.copy(lastId = rows.lastOrNull()?.id ?: chat.lastId)
        turns = rows.map { Turn(it.question, it.answer) }
        draft = ""
    }

    fun deleteCurrent() = runTask {
        val chat = active ?: return@runTask
        val result = api.delete(chat.sessionId)
        if (!result.isSuccessful && result.code() != 404) throw IOException()
        sessions = sessions.filterNot { it.sessionId == chat.sessionId }
        load(null)
    }

    fun send() {
        val text = draft.trim()
        if (busy || historyError || text.isEmpty()) return
        draft = ""
        // A failed turn is never context. Sending a new question abandons its retry.
        turns = turns.filter { it.answer != null }
        val request = Question(text, active?.sessionId, UUID.randomUUID().toString(), active?.lastId ?: 0)
        turns = turns + Turn(text, request = request)
        ask(request)
    }

    fun retry(index: Int) {
        if (busy || historyError) return
        val turn = turns.getOrNull(index) ?: return
        if (turn.error != null) turn.request?.let { ask(it) }
    }

    private fun ask(request: Question) {
        val previous = turns.dropLast(1)
        val pending = Turn(request.message, request = request)
        turns = previous + pending
        fun fail(error: Int) { turns = previous + pending.copy(error = error) }
        runTask(onError = { fail(R.string.chat_error) }) {
            val result = api.ask(request)
            val answer = result.body()
            if (answer?.sessionId != null && !answer.reply.isNullOrBlank() && answer.id > 0) {
                val chat = Conversation(answer.sessionId, active?.title ?: request.message.take(60), answer.id)
                active = chat
                sessions = listOf(chat) + sessions.filterNot { it.sessionId == chat.sessionId }
                turns = previous + Turn(request.message, answer.reply)
            } else {
                fail(when (result.apiError()?.code) {
                    "ai_not_configured", "ai_access" -> R.string.chat_config
                    "ai_limit", "rate_limited" -> R.string.chat_limit
                    "ai_timeout" -> R.string.chat_timeout
                    "chat_missing", "chat_changed" -> {
                        historyError = true
                        R.string.chat_changed
                    }
                    else -> R.string.chat_error
                })
            }
        }
    }
}
