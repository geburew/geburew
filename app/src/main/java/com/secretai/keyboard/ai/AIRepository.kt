package com.secretai.keyboard.ai

import android.content.Context
import com.secretai.keyboard.BuildConfig
import com.secretai.keyboard.network.ApiMessage
import com.secretai.keyboard.network.EnraiApi
import com.secretai.keyboard.network.ErrorKind
import com.secretai.keyboard.network.ModelInfo
import com.secretai.keyboard.network.NetworkResult
import com.secretai.keyboard.security.SecureStorage
import com.secretai.keyboard.store.SettingsRepository

/**
 * Bridges the UI to the Enrai network layer. Enrai is the only AI provider.
 */
class AIRepository(private val context: Context) {

    private val api = EnraiApi()
    private val settings = SettingsRepository(context)
    private val secure = SecureStorage(context)

    /**
     * Resolves the API key to use.
     *
     * Priority: the key the user entered in the app (Keystore-encrypted) wins.
     * A local development default from `.env` via [BuildConfig] is used only as a
     * fallback, and it is empty in normal builds — the app never ships a key.
     */
    private fun resolveApiKey(): String? {
        val userKey = secure.getApiKey()?.takeIf { it.isNotBlank() }
        if (userKey != null) return userKey
        return BuildConfig.ENRAI_API_KEY.takeIf { it.isNotBlank() }
    }

    suspend fun fetchModels(): NetworkResult<List<ModelInfo>> {
        val apiKey = resolveApiKey()
            ?: return NetworkResult.Error(ErrorKind.HTTP_401)
        return api.fetchModels(apiKey)
    }

    /** Tests connectivity with a specific key (used by the settings screen). */
    suspend fun fetchModelsWith(apiKey: String): NetworkResult<List<ModelInfo>> =
        api.fetchModels(apiKey)

    suspend fun ask(
        question: String,
        priorTurns: List<ChatEntry>
    ): NetworkResult<String> {
        val apiKey = resolveApiKey()
            ?: return NetworkResult.Error(ErrorKind.HTTP_401)
        val model = settings.selectedModel()
            ?: return NetworkResult.Error(ErrorKind.UNKNOWN_MODEL)

        val messages = buildList {
            add(ApiMessage("system", SYSTEM_PROMPT))
            // Keep the tail of the conversation so long chats stay within limits.
            priorTurns.takeLast(MAX_CONTEXT_TURNS).forEach { turn ->
                add(ApiMessage("user", turn.question))
                turn.answer?.takeIf { !turn.isError }?.let {
                    add(ApiMessage("assistant", it))
                }
            }
            add(ApiMessage("user", question))
        }

        return api.chat(
            apiKey = apiKey,
            model = model,
            messages = messages,
            temperatureTenths = settings.temperatureTenths(),
            maxTokens = settings.maxTokens(),
            timeoutMs = settings.requestTimeoutMs().toLong()
        )
    }

    companion object {
        /** Bounded context window: older turns are dropped to protect the token budget. */
        private const val MAX_CONTEXT_TURNS = 12

        private const val SYSTEM_PROMPT =
            "Kamu adalah Secret AI, asisten di dalam keyboard Android. " +
                "Jawab ringkas, jelas, dan langsung pada inti. Gunakan bahasa Indonesia " +
                "kecuali pengguna meminta bahasa lain. Jangan mengarang fakta; bila tidak " +
                "yakin, katakan demikian."
    }
}
