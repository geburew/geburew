package com.secretai.keyboard.network

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Thin client for the Enrai OpenAI-compatible API.
 *
 * Only Enrai is used as an AI provider. No other provider is wired in.
 */
class EnraiApi(
    private val client: OkHttpClient = EnraiClient.create(),
    private val json: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        encodeDefaults = true
    },
    private val baseUrl: String = EnraiClient.BASE_URL
) {

    suspend fun fetchModels(apiKey: String): NetworkResult<List<ModelInfo>> =
        execute {
            Request.Builder()
                .url("$baseUrl/models")
                .header("Authorization", "Bearer $apiKey")
                .get()
                .build()
        }.flatMapBody { body ->
            runCatching { json.decodeFromString<ModelsResponse>(body) }
                .fold(
                    onSuccess = { parsed ->
                        if (parsed.error != null) {
                            NetworkResult.Error(classifyApiError(parsed.error))
                        } else if (parsed.data.isEmpty()) {
                            NetworkResult.Error(ErrorKind.EMPTY_RESPONSE)
                        } else {
                            NetworkResult.Success(parsed.data)
                        }
                    },
                    onFailure = { NetworkResult.Error(ErrorKind.INVALID_JSON) }
                )
        }

    suspend fun chat(
        apiKey: String,
        model: String,
        messages: List<ApiMessage>,
        temperatureTenths: Int,
        maxTokens: Int,
        timeoutMs: Long
    ): NetworkResult<String> {
        val request = ChatRequest(
            model = model,
            messages = messages,
            temperature = if (temperatureTenths >= 0) temperatureTenths / 10.0 else null,
            maxTokens = if (maxTokens > 0) maxTokens else null
        )
        val payload = json.encodeToString(ChatRequest.serializer(), request)
        return execute(timeoutMs) {
            Request.Builder()
                .url("$baseUrl/chat/completions")
                .header("Authorization", "Bearer $apiKey")
                .header("Content-Type", "application/json")
                .post(payload.toRequestBody("application/json".toMediaType()))
                .build()
        }.flatMapBody { body ->
            runCatching { json.decodeFromString<ChatResponse>(body) }
                .fold(
                    onSuccess = { parsed ->
                        when {
                            parsed.error != null -> NetworkResult.Error(classifyApiError(parsed.error))
                            parsed.choices.isEmpty() -> NetworkResult.Error(ErrorKind.EMPTY_RESPONSE)
                            else -> {
                                val content = parsed.choices.firstOrNull()?.message?.content
                                if (content.isNullOrBlank()) {
                                    NetworkResult.Error(ErrorKind.EMPTY_RESPONSE)
                                } else {
                                    NetworkResult.Success(content)
                                }
                            }
                        }
                    },
                    onFailure = { NetworkResult.Error(ErrorKind.INVALID_JSON) }
                )
        }
    }

    /** Runs a blocking call off the main thread and cancels it on coroutine cancellation. */
    private suspend fun execute(
        timeoutMs: Long = 60_000,
        buildRequest: () -> Request
    ): NetworkResult<String> = suspendCancellableCoroutine { cont ->
        val request = try {
            buildRequest()
        } catch (e: Exception) {
            cont.resume(NetworkResult.Error(ErrorKind.GENERIC))
            return@suspendCancellableCoroutine
        }

        val call = client.newCall(request)
        cont.invokeOnCancellation { runCatching { call.cancel() } }

        call.enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) {
                if (cont.isCancelled) return
                cont.resume(NetworkResult.Error(classify(e)))
            }

            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                if (cont.isCancelled) return
                response.use {
                    val code = it.code
                    val body = it.body?.string().orEmpty()
                    if (code !in 200..299) {
                        cont.resume(NetworkResult.Error(classifyHttp(code), code))
                    } else if (body.isBlank()) {
                        cont.resume(NetworkResult.Error(ErrorKind.EMPTY_RESPONSE))
                    } else {
                        cont.resume(NetworkResult.Success(body))
                    }
                }
            }
        })
    }

    private fun <T> NetworkResult<String>.flatMapBody(
        parse: (String) -> NetworkResult<T>
    ): NetworkResult<T> = when (this) {
        is NetworkResult.Error -> this
        is NetworkResult.Success -> parse(data)
    }

    private fun classifyHttp(code: Int): ErrorKind = when (code) {
        400 -> ErrorKind.HTTP_400
        401 -> ErrorKind.HTTP_401
        403 -> ErrorKind.HTTP_403
        404 -> ErrorKind.HTTP_404
        429 -> ErrorKind.HTTP_429
        in 500..599 -> ErrorKind.HTTP_500
        else -> ErrorKind.GENERIC
    }

    private fun classifyApiError(error: ApiError): ErrorKind {
        val code = error.code?.lowercase() ?: return ErrorKind.GENERIC
        return when {
            "model" in code || "model" in (error.message?.lowercase() ?: "") -> ErrorKind.UNKNOWN_MODEL
            "rate" in code || "rate" in (error.message?.lowercase() ?: "") -> ErrorKind.HTTP_429
            "auth" in code || "key" in code -> ErrorKind.HTTP_401
            else -> ErrorKind.GENERIC
        }
    }

    private fun classify(e: IOException): ErrorKind {
        var cause: Throwable = e
        while (cause.cause != null && cause.cause != cause) cause = cause.cause!!
        return when (cause) {
            is UnknownHostException -> ErrorKind.DNS
            is ConnectException -> ErrorKind.NO_INTERNET
            is SocketTimeoutException -> ErrorKind.TIMEOUT
            else -> ErrorKind.GENERIC
        }
    }
}
