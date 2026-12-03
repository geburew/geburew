package com.secretai.keyboard.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApiMessage(
    val role: String,
    val content: String
)

@Serializable
data class ChatRequest(
    val model: String,
    val messages: List<ApiMessage>,
    val stream: Boolean = false,
    val temperature: Double? = null,
    @SerialName("max_tokens") val maxTokens: Int? = null
)

@Serializable
data class ResponseMessage(
    val role: String? = null,
    val content: String? = null
)

@Serializable
data class ChatChoice(
    val index: Int = 0,
    val message: ResponseMessage? = null,
    @SerialName("finish_reason") val finishReason: String? = null
)

@Serializable
data class ApiError(
    val message: String? = null,
    val type: String? = null,
    val code: String? = null
)

@Serializable
data class ChatResponse(
    val choices: List<ChatChoice> = emptyList(),
    val error: ApiError? = null,
    @SerialName("model") val modelId: String? = null
)

@Serializable
data class ModelInfo(
    val id: String,
    @SerialName("object") val obj: String? = null,
    @SerialName("owned_by") val ownedBy: String? = null
)

@Serializable
data class ModelsResponse(
    val data: List<ModelInfo> = emptyList(),
    val error: ApiError? = null
)
