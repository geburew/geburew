package com.secretai.keyboard.network

import android.content.Context
import com.secretai.keyboard.R

enum class ErrorKind {
    NO_INTERNET,
    DNS,
    TIMEOUT,
    HTTP_400,
    HTTP_401,
    HTTP_403,
    HTTP_404,
    HTTP_429,
    HTTP_500,
    INVALID_JSON,
    EMPTY_RESPONSE,
    UNKNOWN_MODEL,
    GENERIC
}

sealed class NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>()
    data class Error(val kind: ErrorKind, val httpCode: Int? = null) : NetworkResult<Nothing>()

    val isSuccess: Boolean get() = this is Success
}

/** Maps [ErrorKind] to a user-facing Indonesian message (never contains the API key). */
object NetworkErrors {
    fun message(context: Context, kind: ErrorKind): String {
        val res = context.resources
        return when (kind) {
            ErrorKind.NO_INTERNET -> res.getString(R.string.err_no_internet)
            ErrorKind.DNS -> res.getString(R.string.err_dns)
            ErrorKind.TIMEOUT -> res.getString(R.string.err_timeout)
            ErrorKind.HTTP_400 -> res.getString(R.string.err_http_400)
            ErrorKind.HTTP_401 -> res.getString(R.string.err_http_401)
            ErrorKind.HTTP_403 -> res.getString(R.string.err_http_403)
            ErrorKind.HTTP_404 -> res.getString(R.string.err_http_404)
            ErrorKind.HTTP_429 -> res.getString(R.string.err_http_429)
            ErrorKind.HTTP_500 -> res.getString(R.string.err_http_500)
            ErrorKind.INVALID_JSON -> res.getString(R.string.err_invalid_json)
            ErrorKind.EMPTY_RESPONSE -> res.getString(R.string.err_empty_response)
            ErrorKind.UNKNOWN_MODEL -> res.getString(R.string.err_unknown_model)
            ErrorKind.GENERIC -> res.getString(R.string.err_generic)
        }
    }
}
