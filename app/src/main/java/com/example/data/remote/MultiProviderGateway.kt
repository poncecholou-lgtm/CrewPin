package com.example.data.remote

import com.example.data.local.ApiProvider
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

// ---- OpenRouter / OpenAI-Compatible DTOs ----

@JsonClass(generateAdapter = true)
data class OpenRouterMessage(
    val role: String,
    val content: String
)

@JsonClass(generateAdapter = true)
data class OpenRouterRequest(
    val model: String,
    val messages: List<OpenRouterMessage>,
    @Json(name = "max_tokens") val maxTokens: Int = 2048
)

@JsonClass(generateAdapter = true)
data class OpenRouterChoice(
    val message: OpenRouterMessage? = null
)

@JsonClass(generateAdapter = true)
data class OpenRouterUsage(
    @Json(name = "prompt_tokens") val promptTokens: Int = 0,
    @Json(name = "completion_tokens") val completionTokens: Int = 0
)

@JsonClass(generateAdapter = true)
data class OpenRouterResponse(
    val model: String? = null,
    val choices: List<OpenRouterChoice>? = null,
    val usage: OpenRouterUsage? = null
)

// ---- Google Gemini REST DTOs ----

@JsonClass(generateAdapter = true)
data class GeminiPart(val text: String)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    val role: String? = null,
    val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    val maxOutputTokens: Int = 2048
)

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<GeminiContent>,
    val systemInstruction: GeminiContent? = null,
    val generationConfig: GeminiGenerationConfig = GeminiGenerationConfig()
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    val content: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiUsageMetadata(
    val promptTokenCount: Int = 0,
    val candidatesTokenCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    val candidates: List<GeminiCandidate>? = null,
    val usageMetadata: GeminiUsageMetadata? = null
)

// ---- Multi-Provider Error Helper ----

@JsonClass(generateAdapter = true)
data class GenericErrorDetail(
    val message: String? = null,
    val status: String? = null
)

@JsonClass(generateAdapter = true)
data class GenericErrorEnvelope(
    val error: GenericErrorDetail? = null
)

class MultiProviderGateway(
    private val anthropicGateway: AnthropicClaudeGateway = AnthropicClaudeGateway()
) : ClaudeGateway {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val errorAdapter = moshi.adapter(GenericErrorEnvelope::class.java)

    override suspend fun sendMessage(
        apiKey: String,
        request: ClaudeMessageRequest
    ): ClaudeCallResult = anthropicGateway.sendMessage(apiKey, request)

    override suspend fun sendMessageForProvider(
        provider: ApiProvider,
        apiKey: String,
        request: ClaudeMessageRequest
    ): ClaudeCallResult {
        return when (provider) {
            ApiProvider.ANTHROPIC -> anthropicGateway.sendMessage(apiKey, request)
            ApiProvider.OPENROUTER -> sendOpenRouter(apiKey, request)
            ApiProvider.GEMINI -> sendGemini(apiKey, request)
        }
    }

    private suspend fun sendOpenRouter(
        apiKey: String,
        request: ClaudeMessageRequest
    ): ClaudeCallResult = withContext(Dispatchers.IO) {
        try {
            val messages = buildList {
                if (!request.system.isNullOrBlank()) {
                    add(OpenRouterMessage(role = "system", content = request.system))
                }
                request.messages.forEach {
                    add(OpenRouterMessage(role = it.role, content = it.content))
                }
            }
            val model = request.model.ifBlank { ApiProvider.OPENROUTER.defaultModel }
            val payload = moshi.adapter(OpenRouterRequest::class.java).toJson(
                OpenRouterRequest(
                    model = model,
                    messages = messages,
                    maxTokens = request.maxTokens
                )
            )
            val httpReq = Request.Builder()
                .url("https://openrouter.ai/api/v1/chat/completions")
                .header("Authorization", "Bearer ${apiKey.trim()}")
                .header("Content-Type", "application/json")
                .header("X-Title", "RelayKey")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(httpReq).execute().use { resp ->
                val rawBody = resp.body?.string().orEmpty()
                val retryAfter = resp.header("retry-after")?.toLongOrNull()
                val telemetry = RateLimitTelemetry(
                    retryAfterSeconds = retryAfter,
                    resetEpochMs = retryAfter?.let { System.currentTimeMillis() + (it * 1000L) }
                )

                if (resp.isSuccessful) {
                    val parsed = moshi.adapter(OpenRouterResponse::class.java).fromJson(rawBody)
                    val text = parsed?.choices?.firstOrNull()?.message?.content
                        ?.ifBlank { "(Empty response)" }
                        ?: "(Empty response)"
                    ClaudeCallResult.Success(
                        text = text,
                        inputTokens = parsed?.usage?.promptTokens ?: 0,
                        outputTokens = parsed?.usage?.completionTokens ?: 0,
                        modelUsed = parsed?.model ?: model,
                        telemetry = telemetry
                    )
                } else {
                    classifyHttpError(resp.code, rawBody, telemetry)
                }
            }
        } catch (t: Throwable) {
            ClaudeCallResult.Failure(t.localizedMessage ?: "Network error contacting OpenRouter")
        }
    }

    private suspend fun sendGemini(
        apiKey: String,
        request: ClaudeMessageRequest
    ): ClaudeCallResult = withContext(Dispatchers.IO) {
        try {
            val model = request.model.ifBlank { ApiProvider.GEMINI.defaultModel }
            val contents = request.messages.map { msg ->
                GeminiContent(
                    role = if (msg.role == "assistant") "model" else "user",
                    parts = listOf(GeminiPart(text = msg.content))
                )
            }
            val systemInst = if (!request.system.isNullOrBlank()) {
                GeminiContent(parts = listOf(GeminiPart(text = request.system)))
            } else null

            val payload = moshi.adapter(GeminiRequest::class.java).toJson(
                GeminiRequest(
                    contents = contents,
                    systemInstruction = systemInst,
                    generationConfig = GeminiGenerationConfig(maxOutputTokens = request.maxTokens)
                )
            )
            val httpReq = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent")
                .header("x-goog-api-key", apiKey.trim())
                .header("Content-Type", "application/json")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(httpReq).execute().use { resp ->
                val rawBody = resp.body?.string().orEmpty()
                val retryAfter = resp.header("retry-after")?.toLongOrNull()
                val telemetry = RateLimitTelemetry(
                    retryAfterSeconds = retryAfter,
                    resetEpochMs = retryAfter?.let { System.currentTimeMillis() + (it * 1000L) }
                )

                if (resp.isSuccessful) {
                    val parsed = moshi.adapter(GeminiResponse::class.java).fromJson(rawBody)
                    val text = parsed?.candidates?.firstOrNull()?.content?.parts
                        ?.joinToString("\n") { it.text }
                        ?.ifBlank { "(Empty response)" }
                        ?: "(Empty response)"
                    ClaudeCallResult.Success(
                        text = text,
                        inputTokens = parsed?.usageMetadata?.promptTokenCount ?: 0,
                        outputTokens = parsed?.usageMetadata?.candidatesTokenCount ?: 0,
                        modelUsed = model,
                        telemetry = telemetry
                    )
                } else {
                    classifyHttpError(resp.code, rawBody, telemetry)
                }
            }
        } catch (t: Throwable) {
            ClaudeCallResult.Failure(t.localizedMessage ?: "Network error contacting Gemini API")
        }
    }

    private fun classifyHttpError(
        code: Int,
        rawBody: String,
        telemetry: RateLimitTelemetry
    ): ClaudeCallResult {
        val parsed = runCatching { errorAdapter.fromJson(rawBody) }.getOrNull()
        val msg = parsed?.error?.message?.ifBlank { null }
            ?: rawBody.take(180).ifBlank { "HTTP $code" }
        val status = parsed?.error?.status.orEmpty()
        val lower = "$status $msg".lowercase()

        return when {
            code == 401 || code == 403 || lower.contains("api_key_invalid") || lower.contains("invalid api key") -> {
                ClaudeCallResult.InvalidKey(
                    httpCode = code,
                    reason = "Invalid API key ($code): $msg"
                )
            }
            code == 429 || code == 402 || code == 503 || code == 529 ||
                lower.contains("resource_exhausted") ||
                lower.contains("rate_limit") ||
                lower.contains("rate limit") ||
                lower.contains("quota") ||
                lower.contains("credit") ||
                lower.contains("exceeded") -> {
                ClaudeCallResult.Exhausted(
                    httpCode = code,
                    reason = "Limit reached ($code): $msg",
                    telemetry = telemetry
                )
            }
            else -> ClaudeCallResult.Failure("HTTP $code: $msg")
        }
    }
}
