package com.example.data.remote

import com.example.data.local.ApiProvider
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import java.time.Instant
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class ClaudeApiMessage(
    val role: String,
    val content: String
)

@JsonClass(generateAdapter = true)
data class ClaudeMessageRequest(
    val model: String,
    @Json(name = "max_tokens") val maxTokens: Int = 2048,
    val system: String? = null,
    val messages: List<ClaudeApiMessage>
)

@JsonClass(generateAdapter = true)
data class ClaudeContentBlock(
    val type: String,
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class ClaudeUsage(
    @Json(name = "input_tokens") val inputTokens: Int = 0,
    @Json(name = "output_tokens") val outputTokens: Int = 0
)

@JsonClass(generateAdapter = true)
data class ClaudeMessageResponse(
    val id: String? = null,
    val model: String? = null,
    val content: List<ClaudeContentBlock>? = null,
    val usage: ClaudeUsage? = null
)

@JsonClass(generateAdapter = true)
data class ClaudeErrorBody(
    val type: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class ClaudeErrorEnvelope(
    val type: String? = null,
    val error: ClaudeErrorBody? = null
)

data class RateLimitTelemetry(
    val tokensLimit: Long? = null,
    val tokensRemaining: Long? = null,
    val requestsRemaining: Int? = null,
    val resetEpochMs: Long? = null,
    val retryAfterSeconds: Long? = null
)

sealed class ClaudeCallResult {
    data class Success(
        val text: String,
        val inputTokens: Int,
        val outputTokens: Int,
        val modelUsed: String,
        val telemetry: RateLimitTelemetry
    ) : ClaudeCallResult()

    data class Exhausted(
        val httpCode: Int,
        val reason: String,
        val telemetry: RateLimitTelemetry
    ) : ClaudeCallResult()

    data class InvalidKey(
        val httpCode: Int,
        val reason: String
    ) : ClaudeCallResult()

    data class Failure(
        val message: String
    ) : ClaudeCallResult()
}

interface AnthropicRetrofitApi {
    @POST("v1/messages")
    suspend fun createMessage(
        @Header("x-api-key") apiKey: String,
        @Header("anthropic-version") anthropicVersion: String = "2023-06-01",
        @Body request: ClaudeMessageRequest
    ): Response<ClaudeMessageResponse>
}

interface ClaudeGateway {
    suspend fun sendMessage(apiKey: String, request: ClaudeMessageRequest): ClaudeCallResult

    suspend fun sendMessageForProvider(
        provider: ApiProvider,
        apiKey: String,
        request: ClaudeMessageRequest
    ): ClaudeCallResult = sendMessage(apiKey, request)
}

class AnthropicClaudeGateway(
    baseUrl: String = "https://api.anthropic.com/"
) : ClaudeGateway {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val errorAdapter = moshi.adapter(ClaudeErrorEnvelope::class.java)

    private val api: AnthropicRetrofitApi = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(
            OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(90, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .addInterceptor(
                    HttpLoggingInterceptor().apply {
                        level = HttpLoggingInterceptor.Level.BASIC
                    }
                )
                .build()
        )
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(AnthropicRetrofitApi::class.java)

    override suspend fun sendMessage(
        apiKey: String,
        request: ClaudeMessageRequest
    ): ClaudeCallResult {
        return try {
            val response = api.createMessage(apiKey = apiKey.trim(), request = request)
            val telemetry = parseTelemetry(response)

            if (response.isSuccessful) {
                val body = response.body()
                val text = body?.content
                    ?.filter { it.type == "text" && !it.text.isNullOrBlank() }
                    ?.joinToString("\n") { it.text.orEmpty() }
                    ?.ifBlank { "(Empty response from Claude)" }
                    ?: "(Empty response from Claude)"
                ClaudeCallResult.Success(
                    text = text,
                    inputTokens = body?.usage?.inputTokens ?: 0,
                    outputTokens = body?.usage?.outputTokens ?: 0,
                    modelUsed = body?.model ?: request.model,
                    telemetry = telemetry
                )
            } else {
                val rawError = response.errorBody()?.string().orEmpty()
                val parsed = runCatching { errorAdapter.fromJson(rawError) }.getOrNull()
                val errorType = parsed?.error?.type.orEmpty()
                val errorMessage = parsed?.error?.message?.ifBlank { null }
                    ?: rawError.take(180).ifBlank { "HTTP ${response.code()}" }

                when {
                    response.code() == 401 || response.code() == 403 -> {
                        ClaudeCallResult.InvalidKey(
                            httpCode = response.code(),
                            reason = "Authentication failed (${response.code()}): $errorMessage"
                        )
                    }

                    isExhaustionError(response.code(), errorType, errorMessage) -> {
                        ClaudeCallResult.Exhausted(
                            httpCode = response.code(),
                            reason = "HTTP ${response.code()}: $errorMessage",
                            telemetry = telemetry
                        )
                    }

                    else -> {
                        ClaudeCallResult.Failure("HTTP ${response.code()}: $errorMessage")
                    }
                }
            }
        } catch (t: Throwable) {
            ClaudeCallResult.Failure(t.localizedMessage ?: "Network error contacting Anthropic API")
        }
    }

    private fun isExhaustionError(code: Int, errorType: String, message: String): Boolean {
        if (code == 429 || code == 402 || code == 529) return true
        val combined = "$errorType $message".lowercase()
        return combined.contains("rate_limit") ||
            combined.contains("credit") ||
            combined.contains("balance") ||
            combined.contains("quota") ||
            combined.contains("token") && combined.contains("limit") ||
            combined.contains("exceeded") ||
            combined.contains("overloaded")
    }

    private fun parseTelemetry(response: Response<*>): RateLimitTelemetry {
        val headers = response.headers()
        val tokensLimit = headers["anthropic-ratelimit-tokens-limit"]?.toLongOrNull()
        val tokensRemaining = headers["anthropic-ratelimit-tokens-remaining"]?.toLongOrNull()
        val requestsRemaining = headers["anthropic-ratelimit-requests-remaining"]?.toIntOrNull()
        val retryAfter = headers["retry-after"]?.toLongOrNull()
        val resetRaw = headers["anthropic-ratelimit-tokens-reset"]
            ?: headers["anthropic-ratelimit-requests-reset"]
        val resetMs = resetRaw?.let {
            runCatching { Instant.parse(it).toEpochMilli() }.getOrNull()
        } ?: retryAfter?.let { System.currentTimeMillis() + (it * 1000L) }

        return RateLimitTelemetry(
            tokensLimit = tokensLimit,
            tokensRemaining = tokensRemaining,
            requestsRemaining = requestsRemaining,
            resetEpochMs = resetMs,
            retryAfterSeconds = retryAfter
        )
    }
}
