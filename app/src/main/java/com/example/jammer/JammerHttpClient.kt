package com.example.jammer

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class JammerHttpClient(
    private val baseUrl: String = HttpConfig.BASE_URL
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(HttpConfig.CONNECT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .readTimeout(HttpConfig.READ_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .writeTimeout(HttpConfig.READ_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .build()

    private val scanClient = client.newBuilder()
        .readTimeout(HttpConfig.SCAN_READ_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .build()

    suspend fun get(
        path: String,
        queryParams: Map<String, String> = emptyMap(),
        longTimeout: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val cleanBase = baseUrl.trimEnd('/')
            val cleanPath = if (path.startsWith('/')) path else "/$path"
            val urlBuilder = "$cleanBase$cleanPath".toHttpUrl().newBuilder()
            queryParams.forEach { (key, value) ->
                urlBuilder.addQueryParameter(key, value)
            }

            val request = Request.Builder()
                .url(urlBuilder.build())
                .get()
                .build()

            val activeClient = if (longTimeout) scanClient else client
            activeClient.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    Result.failure(IOException("HTTP ${response.code}: $bodyString"))
                } else {
                    Result.success(bodyString)
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun close() {
        client.dispatcher.executorService.shutdown()
        scanClient.dispatcher.executorService.shutdown()
    }
}