package com.secretai.keyboard.ai

import android.content.Context
import com.secretai.keyboard.R
import com.secretai.keyboard.network.NetworkErrors
import com.secretai.keyboard.network.NetworkResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Owns the AI panel state machine (CLOSED / OPEN / LOADING / ERROR).
 *
 * A single controller is created per keyboard service instance, so there is
 * never more than one panel.
 */
class AIController(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val repository = AIRepository(context)

    private val _state = MutableStateFlow(AIUiState())
    val state: StateFlow<AIUiState> = _state.asStateFlow()

    private var currentJob: Job? = null
    private var currentEntryId: String? = null

    /** Keyboard tells us whether AI is allowed for the current field. */
    fun setAllowed(allowed: Boolean) {
        _state.update { it.copy(allowed = allowed) }
        if (!allowed) close()
    }

    fun isOpen(): Boolean = _state.value.status != PanelStatus.CLOSED

    fun isLoading(): Boolean = _state.value.status == PanelStatus.LOADING

    /**
     * A + I toggle. Primary open/close mechanism.
     *
     * - CLOSED  -> open
     * - OPEN    -> close
     * - LOADING -> close (user explicitly requested it; cancels safely)
     * - ERROR   -> close
     */
    fun toggle() {
        val s = _state.value
        if (s.status == PanelStatus.CLOSED) open() else close()
    }

    fun open() {
        if (!_state.value.allowed) return
        val s = _state.value
        if (s.status != PanelStatus.CLOSED) return
        _state.update { it.copy(status = PanelStatus.OPEN) }
    }

    fun close() {
        cancelRequest()
        _state.update { it.copy(status = PanelStatus.CLOSED) }
    }

    /** Stops the in-flight request but keeps the panel and history visible. */
    fun cancelRequest() {
        currentJob?.cancel()
        currentJob = null
        val id = currentEntryId
        currentEntryId = null
        if (id != null) {
            _state.update { state ->
                val updated = state.history.map { entry ->
                    if (entry.id == id && entry.answer == null) {
                        entry.copy(
                            answer = context.getString(R.string.ai_stopped),
                            isError = false
                        )
                    } else entry
                }
                state.copy(status = PanelStatus.OPEN, history = updated)
            }
        }
    }

    fun clear() {
        cancelRequest()
        _state.update {
            it.copy(
                status = PanelStatus.OPEN,
                response = null,
                error = null,
                history = emptyList()
            )
        }
    }

    fun submit(question: String) {
        val trimmed = question.trim()
        if (trimmed.isEmpty()) return
        if (!_state.value.allowed) return
        send(trimmed)
    }

    fun submitAction(action: QuickAction, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        if (!_state.value.allowed) return
        send(action.buildPrompt(trimmed))
    }

    private fun send(message: String) {
        cancelRequest()

        val priorTurns = _state.value.history
        val entry = ChatEntry(question = message, answer = null)
        _state.update {
            it.copy(
                status = PanelStatus.LOADING,
                error = null,
                history = priorTurns + entry
            )
        }

        currentEntryId = entry.id
        currentJob = scope.launch {
            val result = repository.ask(message, priorTurns)
            if (currentEntryId != entry.id) return@launch
            currentEntryId = null

            when (result) {
                is NetworkResult.Success -> {
                    _state.update { state ->
                        state.copy(
                            status = PanelStatus.OPEN,
                            response = result.data,
                            history = state.history.map {
                                if (it.id == entry.id) it.copy(answer = result.data) else it
                            },
                            error = null
                        )
                    }
                }
                is NetworkResult.Error -> {
                    val msg = NetworkErrors.message(context, result.kind)
                    _state.update { state ->
                        state.copy(
                            status = PanelStatus.ERROR,
                            error = msg,
                            history = state.history.map {
                                if (it.id == entry.id) it.copy(answer = msg, isError = true) else it
                            }
                        )
                    }
                }
            }
        }
    }

    fun release() {
        cancelRequest()
        scope.coroutineContext[Job]?.cancel()
    }
}
