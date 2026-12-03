package com.secretai.keyboard.network

import com.secretai.keyboard.BuildConfig
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object EnraiClient {

    /**
     * Base URL for Enrai. Defaults to the public endpoint; a local `.env`
     * override (via BuildConfig) is used only during development.
     */
    val BASE_URL: String = BuildConfig.ENRAI_BASE_URL.ifBlank {
        "https://enrai.web.id/v1"
    }

    fun create(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()
}
