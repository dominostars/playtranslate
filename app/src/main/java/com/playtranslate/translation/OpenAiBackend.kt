package com.playtranslate.translation

import android.util.Log
import androidx.annotation.StringRes
import com.playtranslate.PtJson
import com.playtranslate.R
import com.playtranslate.net.PtHttp
import com.playtranslate.translation.llm.LlmBatchPrompt
import com.playtranslate.translation.llm.cleanLlmOutput
import com.playtranslate.translation.llm.stripCodeFence
import com.playtranslate.translation.qwen.QwenChatTemplate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Thrown when OpenAI rejects the API key (HTTP 401). */
class OpenAiAuthException : IOException("Invalid OpenAI API key"), ClassifiedFailure {
    override val failure = BackendFailure(BackendFailureKind.AUTH, 401)
}

/** Thrown when an OpenAI-compatible endpoint answers 429. Like
 *  [DeepLQuotaExceededException], this falls through to the next backend;
 *  [failure] tells OpenAI's `insufficient_quota` (billing) from a plain
 *  rate limit (see [OpenAiBackend.recordOpenAi429]). */
class OpenAiRateLimitException(override val failure: BackendFailure) :
    IOException("OpenAI rate limit exceeded"), ClassifiedFailure

/**
 * OpenAI chat-completions backend. Doubles as a generic OpenAI-compatible
 * client: the base URL is configurable via [baseUrlProvider], so OpenRouter,
 * DeepSeek, LM Studio, and similar services that speak the same JSON schema
 * work without per-provider code.
 *
 * Prompts come from [QwenChatTemplate]'s system/user helpers — the same
 * instruction text the on-device Qwen / MNN translators feed their engines.
 * Reusing the helper means a future prompt tweak lands once and propagates
 * to every LLM-backed tier.
 *
 * Known limitation: some OpenAI-compatible endpoints (older LM Studio builds,
 * some proxies) reject the `system` role and require everything inlined as
 * `user`. v1 doesn't handle that — users hitting it will see a 4xx and the
 * waterfall will fall through to DeepL/Lingva.
 *
 * Streaming note: both OpenAI and OpenAI-compatible endpoints support SSE
 * via `stream: true`, but [TranslationBackend.translate] returns a full
 * String. Adding streaming would require a `Flow<String>` overload across
 * the interface; deferred.
 *
 * Every chat call (a translation, a batch, a free-form answer) is one
 * round trip through [exchange], which owns the request, the reading of
 * the reply's status and all cooldown and usage bookkeeping; the three
 * differ only in the few ways [ChatCall] names.
 */
class OpenAiBackend(
    override val id: BackendId,
    override val displayName: String,
    override val priority: Int,
    private val keyProvider: () -> String?,
    private val enabledProvider: () -> Boolean,
    private val modelProvider: () -> String,
    private val baseUrlProvider: () -> String,
    /** URL prefix for `/models` (validateKey + listModels). Defaults to
     *  [baseUrlProvider] for providers (OpenAI, OpenRouter, LM Studio)
     *  whose chat-completions and models endpoints share a prefix.
     *  DeepSeek requires `https://api.deepseek.com` here while
     *  [baseUrlProvider] stays `https://api.deepseek.com/v1` for
     *  `/chat/completions` — their /models endpoint sits at the root,
     *  not under /v1, and pointing /models at /v1/models returns an
     *  HTTP 200 with an empty body that listModels then rejects. */
    private val modelsUrlProvider: () -> String = baseUrlProvider,
    /** Builds, from a base URL, the endpoint whose 401 proves a key bad
     *  ([validateKey]). Defaults to `{base}/models`, which every provider
     *  authenticates — except OpenRouter, which serves its catalog publicly
     *  and needs `{base}/key` instead. Takes the base as a parameter rather
     *  than reading [baseUrlProvider] because the settings page validates a
     *  URL the user has typed but not yet saved. */
    private val keyProbeUrlProvider: (String) -> String = { "${it.trimEnd('/')}/models" },
    /** Headers that carry the key on the catalog calls ([validateKey]'s
     *  probe and [listModels]). Bearer for every OpenAI-compatible provider;
     *  Claude's /models is Anthropic's native endpoint and wants `x-api-key`
     *  (see [OnlineBackendFactory.modelsAuthHeadersFor]). The chat endpoint
     *  takes Bearer everywhere, so translate() never consults this. A
     *  keyless provider ([account]) sends no auth header on either. */
    private val modelsAuthHeaders: (String) -> Map<String, String> = { mapOf("Authorization" to "Bearer $it") },
    /** True when the endpoint is a known provider (every preset but CUSTOM):
     *  its catalog endpoint exists and authenticates, so a 400 from the key
     *  probe is a rejection, not a shrug. False for a user-typed endpoint,
     *  where a 400 may only mean "no such route" and the probe stays
     *  lenient ([validateKey]). */
    private val pinnedEndpoint: () -> Boolean = { false },
    /** What the provider costs to start, and so whether it takes a key
     *  ([AccountRequirement.requiresKey]). The factory passes the instance's
     *  own ([OnlineServiceInstance.account]); the default is the OpenAI row's.
     *  Read only through [credential]: a keyless provider (INDEX_TRANSLATE)
     *  sends no Authorization at all, as its own client doesn't, and a blank
     *  stored key does not make it unconfigured. */
    private val account: () -> AccountRequirement = { ServiceType.OPENAI.account },
    /** Extra top-level fields for the chat-completions body, chosen per
     *  model: the instance's thinking pick as its preset's
     *  [ReasoningControls] entry sends it, or nothing
     *  ([OnlineBackendFactory.requestExtrasFor]). */
    private val requestExtras: (String) -> Map<String, JsonElement> = { emptyMap() },
    /** Where the provider's catalog states a model's thinking options
     *  ([ThinkingCatalog.forPreset]), or null where it publishes none, which
     *  makes [reportedThinking] answer null. */
    private val thinkingCatalog: () -> ThinkingCatalog? = { null },
    private val usageTracker: UsageTracker,
    /** Returns true when [listModels] should apply OpenAI's first-party
     *  `owned_by` filter (strips fine-tunes / user-uploaded models on
     *  platform.openai.com). A lambda, not a constant, because the OpenAI
     *  instance flips it per request off the live base URL: the filter
     *  applies only on the canonical endpoint. DeepSeek and custom user
     *  URLs tag models with their own org name, so this returns false
     *  there or the picker comes back empty. */
    private val applyOwnedByFilter: () -> Boolean,
    /** Null for backends that should NOT participate in the waterfall
     *  cooldown system (currently DeepSeek — its 10-minute TCP-hold
     *  behavior makes SocketTimeoutException categorisation too
     *  ambiguous for v1). When null, the [Cooldownable] methods all
     *  return null/no-op and the registry's skip check never fires. */
    private val cooldownState: CooldownState? = null,
    private val client: OkHttpClient = defaultClient(),
) : TranslationBackend, BatchTranslator, ScreenTextTranslator, PromptCompleter, ModelLister, KeyValidator,
    Cooldownable, ThinkingReporter {

    override val requiresInternet: Boolean = true
    override val isDegradedFallback: Boolean = false
    override val providesLlmContext: Boolean = true
    override val qualityStars: StarRating = 4.5f

    /** What a call authenticates with: nothing for a keyless provider, the
     *  stored key otherwise. */
    private sealed interface Credential {
        data object Keyless : Credential
        data class Key(val value: String) : Credential
    }

    /** The one key gate. Read by [isUsable], [status], [translate],
     *  [translateBatch] and [listModels]: [Credential.Keyless] when the
     *  provider takes no key, the stored key when it does, null when it does
     *  and none is stored. [validateKey] tests a key the user typed, and the
     *  config page never runs it for a keyless provider. */
    private fun credential(): Credential? =
        if (!account().requiresKey) Credential.Keyless
        else keyProvider()?.takeIf { it.isNotBlank() }?.let { Credential.Key(it) }

    /** The chat-completions auth header: Bearer wherever a key exists. */
    private fun Credential.chatAuthHeaders(): Map<String, String> = when (this) {
        Credential.Keyless -> emptyMap()
        is Credential.Key -> mapOf("Authorization" to "Bearer $value")
    }

    /** The catalog's auth headers, in the provider's dialect ([modelsAuthHeaders]). */
    private fun Credential.catalogAuthHeaders(): Map<String, String> = when (this) {
        Credential.Keyless -> emptyMap()
        is Credential.Key -> modelsAuthHeaders(value)
    }

    /** A keyless provider's 401 or 403 can't mean "fix your credentials":
     *  there are none ([isKeylessRefusal]). Cool down on its Retry-After the
     *  way Lingva does and fail as a rate limit, never as a bad key. Runs
     *  before the status `when` on both chat paths, so the keyed 401 branch
     *  and the 403 REJECTED path below never see a keyless refusal. */
    private fun throwIfKeylessRefusal(credential: Credential, response: Response) {
        if (credential !is Credential.Keyless || !isKeylessRefusal(response.code)) return
        val retryAfter = response.header("Retry-After")
        Log.w(TAG, "keyless refusal code=${response.code} retryAfter=$retryAfter")
        cooldownState?.recordRetryAfterFailure(retryAfter, "Rate limited")
        throw OpenAiRateLimitException(BackendFailure(BackendFailureKind.RATE_LIMITED, response.code))
    }

    override val status: BackendStatus
        get() {
            if (credential() !is Credential.Key) {
                // No key to meter: either one is required and none is stored
                // ("Account required" until the user adds one), or the
                // provider takes none ("No account required", permanently,
                // as Lingva's line reads). Both are the instance's own
                // requirement, never the OpenAI row's blanket one.
                return BackendStatus.Account(account())
            }
            val total = usageTracker.todayTotal()
            return if (total == 0L) {
                BackendStatus.Info(R.string.tr_service_status_no_usage_today, italic = true)
            } else {
                BackendStatus.Info(
                    R.string.tr_service_status_usage_today_fmt,
                    listOf(usageTracker.todayString()),
                )
            }
        }

    override fun unavailableUntil(): Long? {
        clearCooldownIfCredentialsChanged()
        return cooldownState?.unavailableUntil()
    }
    override fun unavailableDescription(): String? = cooldownState?.unavailableDescription()
    override fun unavailableCause(): CooldownCause? = cooldownState?.unavailableCause()
    override fun recordSuccess(attemptStartedAtMs: Long) {
        cooldownState?.recordSuccess(attemptStartedAtMs)
    }
    override fun onConnectivityRestored(): Boolean =
        cooldownState?.onConnectivityRestored() ?: false
    override fun resetCooldown() {
        cooldownState?.resetCooldown()
    }

    /** Last-seen `(key | model | baseUrl)` fingerprint. When it changes
     *  (user swaps in a new key, picks a different model, etc.), any
     *  persisted cooldown is cleared — it belonged to the prior
     *  credentials. No-op when [cooldownState] is null (DeepSeek). */
    @Volatile private var lastCredentialsFingerprint: String? = null

    private fun clearCooldownIfCredentialsChanged() {
        val current = "${keyProvider() ?: ""}|${modelProvider()}|${baseUrlProvider()}"
        val prev = lastCredentialsFingerprint
        lastCredentialsFingerprint = current
        if (prev != null && prev != current) {
            cooldownState?.resetCooldown()
        }
    }

    override fun isUsable(source: String, target: String): Boolean =
        // A future client-side daily cap could gate here too, but v1 lets
        // the meter be informational only.
        enabledProvider() && isSetUpFor(source, target)

    override fun isSetUpFor(source: String, target: String): Boolean = credential() != null

    override suspend fun translate(text: String, source: String, target: String): String =
        translateText(text, source, target, screenText = null)

    /** [ScreenTextTranslator]: [text] in view of the screen text it was cut
     *  from, which joins the recent lines in the prompt's `{context}`. */
    override suspend fun translate(text: String, source: String, target: String, screenText: String): String =
        translateText(text, source, target, screenText)

    private suspend fun translateText(text: String, source: String, target: String, screenText: String?): String {
        val system = QwenChatTemplate.systemPrompt(source, target)
        // Online backend: {context} is affordable here (server-side prefill)
        // and is gated off for the on-device tiers. See TOKEN_CONTEXT.
        val user = QwenChatTemplate.userMessage(text, source, target, includeContext = true, screenText = screenText)
        return cleanLlmOutput(exchange(system, user, textCall))
    }

    override suspend fun translateBatch(
        texts: List<String>,
        source: String,
        target: String,
    ): List<String> {
        val system = LlmBatchPrompt.systemPrompt(source, target)
        val user = LlmBatchPrompt.userMessage(texts, source, target, includeContext = true)
        val rawJson = exchange(system, user, batchCall)
        // Anthropic's compatibility layer IGNORES response_format
        // (documented), so there the JSON shape rests on the prompt's own
        // contract, and the parse unwraps a code fence first rather than
        // letting a fenced reply trip the per-text retry.
        val wrapper = try {
            PtJson.lenient.decodeFromString<BatchTranslationsWrapper>(stripCodeFence(rawJson))
        } catch (e: SerializationException) {
            throw BatchParseException("OpenAI batch: response JSON parse failed", e)
        }
        val arr = wrapper.translations
            ?: throw BatchParseException("OpenAI batch: missing translations[]")
        if (arr.size != texts.size) {
            throw BatchParseException(
                "OpenAI batch: returned ${arr.size} translations for ${texts.size} inputs"
            )
        }
        return arr.map { cleanLlmOutput(it) }
    }

    override fun canComplete(): Boolean = enabledProvider() && isSetUpToComplete()

    override fun isSetUpToComplete(): Boolean = credential() != null

    override suspend fun complete(system: String, user: String): String =
        exchange(system, user, answerCall)

    /** How one kind of chat call differs from the others; everything else
     *  about the round trip is [exchange]'s. */
    private class ChatCall(
        /** Names the call in the log. */
        val label: String,
        /** Body fields beside the model, the messages and [requestExtras]. */
        val bodyExtras: JsonObjectBuilder.() -> Unit = {},
        /** What a 400 that is not a billing refusal means, from its body. */
        val on400: (body: String) -> IOException,
        /** What a reply with no message in it means. */
        val onEmptyReply: () -> IOException,
        /** An answer to a free-form prompt ([PromptCompleter]), not a
         *  translation. Three things follow, all in [exchange]: it goes out
         *  on [answerClient] (an answer's wait), it is cancelled with its
         *  coroutine, and a failure of the transport is not counted against
         *  the service. */
        val isAnswer: Boolean = false,
    )

    private val textCall = ChatCall(
        label = "translate",
        on400 = { body ->
            StructuralFailureException(
                "OpenAI error 400: ${body.take(300).replace('\n', ' ')}", httpStatusFailure(400),
            )
        },
        onEmptyReply = {
            StructuralFailureException("No translation in OpenAI response", BackendFailure.BAD_RESPONSE)
        },
    )

    private val batchCall = ChatCall(
        label = "translate batch",
        // OpenAI strict mode: requires additionalProperties:false +
        // required[] + strict:true together. Some OpenAI-compatible
        // endpoints (older models, some proxies) reject strict mode
        // with HTTP 400, which [on400] turns into a per-text retry.
        bodyExtras = {
            putJsonObject("response_format") {
                put("type", "json_schema")
                putJsonObject("json_schema") {
                    put("name", "translations")
                    put("strict", true)
                    putJsonObject("schema") {
                        put("type", "object")
                        put("additionalProperties", false)
                        putJsonObject("properties") {
                            putJsonObject("translations") {
                                put("type", "array")
                                putJsonObject("items") { put("type", "string") }
                            }
                        }
                        putJsonArray("required") { add("translations") }
                    }
                }
            }
        },
        // A 400 on the batch path is most often "this endpoint doesn't
        // support strict json_schema" — common on OpenAI-compatible
        // endpoints (older OpenRouter / LM Studio / non-`o` model
        // families). Surface as BatchParseException so the registry
        // retries this same backend's per-text translate() (which doesn't
        // send response_format) before skipping to a degraded fallback.
        // (A billing 400 never gets here: [exchange] cools down on it
        // first, or the per-text retry would pay one more rejected call
        // per string for it, every frame.)
        on400 = { body ->
            Log.w(TAG, "batch 400 body=${body.take(500)} — retrying per-text on same backend")
            BatchParseException("OpenAI batch 400: ${body.take(500)}")
        },
        onEmptyReply = { BatchParseException("OpenAI batch: empty message content") },
    )

    private val answerCall = ChatCall(
        label = "complete",
        on400 = { body ->
            StructuralFailureException(
                "OpenAI error 400: ${body.take(300).replace('\n', ' ')}", httpStatusFailure(400),
            )
        },
        onEmptyReply = {
            StructuralFailureException("No answer in OpenAI response", BackendFailure.BAD_RESPONSE)
        },
        isAnswer = true,
    )

    /** The client an answer goes out on: this backend's own (its pool, its
     *  endpoint policy) with an answer's wait for the reply
     *  ([PromptCompleter.ANSWER_TIMEOUT_SECONDS]). */
    private val answerClient: OkHttpClient by lazy {
        client.newBuilder()
            .readTimeout(PromptCompleter.ANSWER_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    /**
     * One chat-completions round trip: [system] and [user] out, the reply's
     * text back. The ONE place a chat request is built, its status read and
     * the service's standing recorded, for every kind of call ([ChatCall]):
     *  - 401 is the key; a keyless provider's 401/403 is a block
     *    ([throwIfKeylessRefusal]).
     *  - 429 records a cooldown from whatever the reply says about when to
     *    come back ([recordOpenAi429]).
     *  - A 400 that says the account cannot pay is a billing cooldown
     *    (Anthropic reports a dead balance as a 400); any other 400 is the
     *    call's own to interpret ([ChatCall.on400]).
     *  - A 5xx climbs the rate-limit ladder.
     *  - A failure of the transport (no connection, a timeout) climbs the
     *    network ladder, except for an answer ([ChatCall.isAnswer]). Every
     *    exception thrown on purpose here is a [ClassifiedFailure] and has
     *    done its own bookkeeping, so that is the test, never the catch
     *    order (they are all IOExceptions).
     */
    private suspend fun exchange(system: String, user: String, call: ChatCall): String =
        withContext(Dispatchers.IO) {
            clearCooldownIfCredentialsChanged()
            val credential = credential()
                ?: throw StructuralFailureException(
                    "OpenAI API key not configured", BackendFailure(BackendFailureKind.AUTH),
                )
            val baseUrl = baseUrlProvider().trim().trimEnd('/')
            val model = modelProvider()
            val startNs = System.nanoTime()
            Log.i(TAG, "${call.label} begin model=$model inLen=${user.length}")

            val bodyJson = buildJsonObject {
                put("model", model)
                putJsonArray("messages") {
                    addJsonObject { put("role", "system"); put("content", system) }
                    addJsonObject { put("role", "user"); put("content", user) }
                }
                call.bodyExtras(this)
                requestExtras(model).forEach { (name, value) -> put(name, value) }
            }.toString()

            val request = Request.Builder()
                .url("$baseUrl/chat/completions")
                .apply { credential.chatAuthHeaders().forEach { (name, value) -> addHeader(name, value) } }
                .addHeader("Content-Type", "application/json")
                .post(bodyJson.toRequestBody("application/json".toMediaType()))
                .build()

            try {
                val http = (if (call.isAnswer) answerClient else client).newCall(request)
                // An answer is long and its user may put it away, so its
                // coroutine's cancel cancels the call wherever the exchange
                // stands, the reply's body included ([blockingOn] over
                // [executeToEnd]); a translation is short and runs to its
                // end.
                val reply = if (call.isAnswer) blockingOn(http) { http.executeToEnd() } else http.execute()
                reply.use { response ->
                    throwIfKeylessRefusal(credential, response)
                    when (response.code) {
                        401 -> throw OpenAiAuthException()
                        429 -> {
                            val hints = RateLimitHints.from(response)
                            val body = response.body.string()
                            Log.w(TAG, "429 $hints body=${body.take(500)}")
                            throw OpenAiRateLimitException(recordOpenAi429(body, hints))
                        }
                        else -> if (!response.isSuccessful) {
                            val fullBody = response.body.string()
                            val errBody = fullBody.take(300).replace('\n', ' ')
                            Log.w(TAG, "${call.label} error code=${response.code} body=$errBody")
                            if (response.code == 400) {
                                if (isBillingExhausted(fullBody)) {
                                    recordBillingExhausted()
                                    throw StructuralFailureException(
                                        "OpenAI error 400: $errBody",
                                        BackendFailure(BackendFailureKind.BILLING, 400),
                                    )
                                }
                                throw call.on400(fullBody)
                            }
                            if (response.code >= 500) {
                                cooldownState?.recordLadderFailure(
                                    CooldownLadder.RateLimit, "Server error",
                                    CooldownCause.SERVER_ERROR,
                                )
                            }
                            throw StructuralFailureException(
                                "OpenAI error ${response.code}: $errBody",
                                httpStatusFailure(response.code),
                            )
                        }
                    }
                    val parsed = PtJson.lenient.decodeFromString<OpenAiChatResponse>(response.body.string())
                    val text = parsed.choices.firstOrNull()?.message?.text ?: throw call.onEmptyReply()
                    parsed.usage?.let { usageTracker.addTokens(it.prompt_tokens, it.completion_tokens) }
                    val totalMs = (System.nanoTime() - startNs) / 1_000_000
                    Log.i(TAG, "${call.label} ok totalMs=$totalMs outLen=${text.length}")
                    text
                }
            } catch (e: IOException) {
                if (e !is ClassifiedFailure && !call.isAnswer) {
                    cooldownState?.recordNetworkFailure("Connection failed")
                }
                throw e
            }
        }

    /**
     * Verify the API key by hitting `/models` on the configured endpoint.
     * The OpenAI instance now exposes a user-settable base URL (the
     * ADVANCED settings section), so endpoints are no longer all
     * first-party-vetted: a custom OpenAI-compatible server may not
     * support `/models` or may use a different key shape. Validation is
     * therefore best-effort — a definitive 401/403 is [KeyStatus.Invalid],
     * and so is a 400 from a pinned provider ([pinnedEndpoint]); anything
     * else (incl. a missing `/models` on a custom endpoint) is
     * [KeyStatus.Unreachable], which the save path treats as "save anyway".
     *
     * [overrideKey] / [overrideBaseUrl] let the settings-save path validate
     * a key + URL the user just typed but hasn't persisted yet. Both fall
     * back to the registered providers when null.
     */
    override suspend fun validateKey(overrideKey: String?, overrideBaseUrl: String?): KeyStatus = withContext(Dispatchers.IO) {
        val apiKey = (overrideKey ?: keyProvider())?.takeIf { it.isNotBlank() }
            ?: return@withContext KeyStatus.Invalid("API key blank")
        val probeUrl = keyProbeUrlProvider((overrideBaseUrl ?: modelsUrlProvider()).trim())
        try {
            val keyed = probe(probeUrl, apiKey)
            when (keyed.code) {
                in 200..299 -> {
                    // A 2xx only means "the key was accepted" if the endpoint
                    // would have REFUSED us without one. Several OpenAI-
                    // compatible hosts serve /models publicly (OpenRouter,
                    // NVIDIA, DeepInfra, the HF router …), and there the same
                    // 2xx comes back for a key of pure gibberish. Ask the
                    // endpoint what it does with no key at all: if it still
                    // says 2xx, this probe cannot see keys, and reporting Ok
                    // would be a verification we never performed.
                    if (probe(probeUrl, apiKey = null).code in 200..299) {
                        Log.w(TAG, "key probe endpoint is unauthenticated, cannot verify: $probeUrl")
                        KeyStatus.Unreachable
                    } else {
                        KeyStatus.Ok
                    }
                }
                401, 403 -> KeyStatus.Invalid("HTTP ${keyed.code}")
                400 -> if (pinnedEndpoint()) {
                    // A known provider's catalog endpoint answering 400 to a
                    // keyed GET is talking about the key. Anthropic does so
                    // for a key not scoped to a workspace: on the Thor
                    // (2026-09-06) the shrug below let that key save, and
                    // every translate then failed with the same 400. Only a
                    // user-typed endpoint keeps the shrug — there a 400 may
                    // mean no more than "no such route".
                    Log.w(TAG, "key probe 400 body=${keyed.body.take(300).replace('\n', ' ')}")
                    KeyStatus.Invalid("HTTP 400", explanationRes = keyRejectionExplanation(keyed.body))
                } else {
                    KeyStatus.Unreachable
                }
                else -> KeyStatus.Unreachable
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            KeyStatus.Unreachable
        }
    }

    /** What the key probe saw: the status code, plus the body on a 4xx
     *  (a 400's explanation is what [keyRejectionExplanation] reads). */
    private data class ProbeResult(val code: Int, val body: String)

    /** GET [url], with the catalog headers when [apiKey] is non-null.
     *  Code -1 when the control probe itself fails, which reads as "not a
     *  2xx" and so leaves a keyed 2xx standing — a flaky second request
     *  must never turn a good key into a rejected one. */
    private fun probe(url: String, apiKey: String?): ProbeResult {
        val request = Request.Builder()
            .url(url)
            .apply {
                apiKey?.let { key ->
                    modelsAuthHeaders(key).forEach { (name, value) -> addHeader(name, value) }
                }
            }
            .build()
        fun execute(): ProbeResult = client.newCall(request).execute().use { response ->
            ProbeResult(
                code = response.code,
                body = if (response.code in 400..499) response.body.string() else "",
            )
        }
        return if (apiKey != null) {
            execute()
        } else {
            try {
                execute()
            } catch (e: IOException) {
                ProbeResult(-1, "")
            }
        }
    }

    /** A condition-specific alert body for a rejected key, when the
     *  provider's 400 names a condition the generic "double-check it at the
     *  console" advice would send the user in circles over. Anthropic: a
     *  key not scoped to a workspace is a VALID key this app cannot use (it
     *  would need the `anthropic-workspace-id` header on every call), and
     *  the fix is a different key, created inside a workspace. */
    @StringRes
    private fun keyRejectionExplanation(body: String): Int? = when {
        body.contains("anthropic-workspace-id") -> R.string.llm_backend_key_needs_workspace_scope
        else -> null
    }

    /**
     * Fetches the list of models the configured key can call.
     * Honours the user-configured base URL so OpenAI-compatible
     * providers (OpenRouter, DeepSeek, LM Studio, etc.) return their
     * own catalog. The OpenAI /v1/models endpoint also returns
     * non-chat assets (embeddings, TTS, image, transcription, etc.) —
     * filter those out with a conservative regex so the picker only
     * shows chat-capable ids. The "Custom…" entry in the picker
     * remains as the escape hatch when a user wants a model the
     * filter excludes.
     *
     * Throws [IOException] on any network / parse / auth failure.
     */
    override suspend fun listModels(): List<String> = withContext(Dispatchers.IO) {
        val credential = credential()
            ?: throw IOException("OpenAI API key not configured")
        val modelsUrl = modelsUrlProvider().trim().trimEnd('/')
        val request = Request.Builder()
            .url("$modelsUrl/models")
            .apply { credential.catalogAuthHeaders().forEach { (name, value) -> addHeader(name, value) } }
            .build()
        client.newCall(request).execute().use { response ->
            when (response.code) {
                401 -> throw OpenAiAuthException()
                else -> if (!response.isSuccessful) {
                    throw IOException("OpenAI /models error ${response.code}")
                }
            }
            val body = response.body.string()
            if (body.isBlank()) throw IOException("Blank /models response")
            // Gson can return null on malformed/unrecognized JSON.
            // Defends against provider quirks like DeepSeek's old
            // /v1/models = 200 + empty body behaviour (now avoided by
            // pointing modelsUrlProvider at the root) and similar
            // misconfigurations on future OpenAI-compatible providers.
            val parsed = try {
                PtJson.lenient.decodeFromString<OpenAiModelsResponse>(body)
            } catch (e: SerializationException) {
                throw IOException("Malformed /models response", e)
            }
            val sorted = parsed.data
                .asSequence()
                // Drop fine-tunes and user-owned models for canonical
                // OpenAI (where owned_by ∈ {system, openai, openai-internal}).
                // DeepSeek and custom user base URLs populate owned_by with
                // their own org name, so [applyOwnedByFilter] returns false
                // there and keeps the picker from coming back empty on those
                // endpoints.
                .filter { entry ->
                    !applyOwnedByFilter() ||
                        entry.owned_by.isBlank() ||
                        entry.owned_by == "system" ||
                        entry.owned_by == "openai" ||
                        entry.owned_by == "openai-internal"
                }
                .filter { it.id.isNotBlank() }
                .filterNot { NON_CHAT_MODEL_PATTERN.containsMatchIn(it.id) }
                // Drop dated snapshots ("gpt-4o-2024-05-13") so the
                // picker shows only the canonical aliases. Users can
                // still type a dated id via "Custom…" if they want to
                // pin to a specific snapshot.
                .filterNot { DATED_SNAPSHOT_PATTERN.containsMatchIn(it.id) }
                // Newest aliases at the top — sort by creation timestamp
                // descending. OpenAI's catalog has many legacy entries
                // (gpt-3.5, davinci, etc.) that fall to the bottom this
                // way.
                .sortedByDescending { it.created }
                .map { it.id }
                .toList()
            Log.i(TAG, "listModels returned ${sorted.size} entries (sorted newest → oldest):")
            sorted.forEachIndexed { i, m -> Log.i(TAG, "  [$i] $m") }
            sorted
        }
    }

    /**
     * What the provider's catalog says about [model]'s thinking
     * ([ThinkingCatalog.facts]), through the same catalog endpoint and
     * headers as [listModels]. Null where the provider publishes none or
     * the answer says nothing about the model.
     *
     * Throws [IOException] on any network / auth / parse failure.
     */
    override suspend fun reportedThinking(model: String): JsonObject? = withContext(Dispatchers.IO) {
        val catalog = thinkingCatalog() ?: return@withContext null
        val credential = credential()
            ?: throw IOException("OpenAI API key not configured")
        val request = Request.Builder()
            .url(catalog.url(modelsUrlProvider().trim(), model))
            .apply { credential.catalogAuthHeaders().forEach { (name, value) -> addHeader(name, value) } }
            .build()
        client.newCall(request).execute().use { response ->
            when (response.code) {
                401 -> throw OpenAiAuthException()
                else -> if (!response.isSuccessful) {
                    throw IOException("$catalog catalog error ${response.code}")
                }
            }
            val body = try {
                PtJson.lenient.parseToJsonElement(response.body.string())
            } catch (e: SerializationException) {
                throw IOException("Malformed $catalog catalog response", e)
            }
            catalog.facts(body, model)
        }
    }

    override fun close() {
        // Daemon thread because evictAll() can write TLS close-notify on the
        // calling thread; see the equivalent note in DeepLBackend.close().
        val c = client
        Thread {
            c.dispatcher.executorService.shutdown()
            c.connectionPool.evictAll()
        }.apply { isDaemon = true; name = "OpenAiBackend-close" }.start()
    }

    @Serializable
    private data class OpenAiChatResponse(
        val choices: List<Choice> = emptyList(),
        val usage: Usage? = null,
    ) {
        @Serializable
        data class Choice(val message: Message? = null)
        @Serializable
        data class Message(val content: JsonElement? = null) {
            /** The reply's text. Every provider answers with a string,
             *  except Mistral with reasoning on, whose content is a list of
             *  chunks: the `text` chunks are the answer and the `thinking`
             *  chunks the reasoning, which is dropped. A missing or null
             *  content reads as empty, as it did when this was a String. */
            val text: String
                get() = when (content) {
                    is JsonPrimitive -> content.contentOrNull.orEmpty()
                    is JsonArray -> content.filterIsInstance<JsonObject>()
                        .filter { (it["type"] as? JsonPrimitive)?.contentOrNull == "text" }
                        .joinToString("") { (it["text"] as? JsonPrimitive)?.contentOrNull.orEmpty() }
                    else -> ""
                }
        }
        @Serializable
        data class Usage(
            val prompt_tokens: Long = 0,
            val completion_tokens: Long = 0,
        )
    }

    @Serializable
    private data class BatchTranslationsWrapper(
        val translations: List<String>? = null,
    )

    /**
     * The "come back later" hints a 429 can carry. Every OpenAI-compatible
     * provider expresses the same idea in its own header dialect, and the
     * response is the only place it is ever stated, so we read them all and
     * let [recordOpenAi429] take the longest wait any of them names.
     *
     *  - OpenAI and Groq: `retry-after` (integer seconds) plus Go-duration
     *    `x-ratelimit-reset-requests` / `-tokens`.
     *  - OpenRouter: `retry-after`, but only when an upstream provider gave
     *    it one; often absent.
     *  - Mistral: none of the above. Its limits are token-denominated (it
     *    has no request-count header at all) and it reports the window in
     *    `ratelimitbysize-reset`, integer seconds. Note that Mistral's own
     *    docs tell you to read `X-RateLimit-Remaining`, a header it does not
     *    send — don't "fix" this by trusting them over the wire.
     *  - DeepSeek: never gets here; it holds the connection instead of
     *    429ing, which is why it has no [cooldownState] at all.
     */
    private data class RateLimitHints(
        /** Integer seconds. */
        val retryAfter: String?,
        /** Go-style duration ("1s", "6m0s", "4m12.172s"). */
        val resetRequests: String?,
        /** Go-style duration. */
        val resetTokens: String?,
        /** Integer seconds (Mistral). */
        val resetBySize: String?,
    ) {
        companion object {
            fun from(response: Response) = RateLimitHints(
                retryAfter = response.header("retry-after"),
                resetRequests = response.header("x-ratelimit-reset-requests"),
                resetTokens = response.header("x-ratelimit-reset-tokens"),
                resetBySize = response.header("ratelimitbysize-reset"),
            )
        }
    }

    /**
     * Parse a 429 response to decide what kind of cooldown to record. The
     * decision tree is:
     *
     *  1. `error.code == "insufficient_quota"` → billing dead, not a
     *     timer-based rate limit. Fixed 5 min cooldown surfaced as
     *     "Billing exhausted" so the row stays visible long enough for
     *     the user to notice and short enough that fixing billing
     *     doesn't leave them waiting. (OpenAI-only in practice: Mistral's
     *     429 body is a bare `{"message": ...}` with no code to read.)
     *  2. Otherwise take the longest wait any [RateLimitHints] header names.
     *     Azure and the new Responses API have been returning `-1` / `0` for
     *     these in 2025-2026; the sanity guard drops any value ≤ 0 ms so a
     *     spurious 0 doesn't translate to "ready right now."
     *  3. Nothing usable → fall through to the rate-limit ladder, which
     *     guesses an exponential backoff. Every header we learn to read is
     *     one provider that no longer has to be guessed at.
     *
     * Returns what the 429 was (billing or a rate limit) for the exception
     * that reports it. Records no cooldown when [cooldownState] is null
     * (DeepSeek path), but still classifies.
     */
    private fun recordOpenAi429(body: String, hints: RateLimitHints): BackendFailure {
        val errorCode = try {
            PtJson.lenient.decodeFromString<OpenAiErrorEnvelope>(body).error?.code
        } catch (e: SerializationException) {
            null
        }
        if (errorCode == "insufficient_quota") {
            recordBillingExhausted()
            return BackendFailure(BackendFailureKind.BILLING, 429)
        }
        val rateLimited = BackendFailure(BackendFailureKind.RATE_LIMITED, 429)
        val state = cooldownState ?: return rateLimited
        fun seconds(raw: String?): Long? = raw?.trim()?.toLongOrNull()?.let { it * 1000 }
        val maxMs = listOfNotNull(
            seconds(hints.retryAfter),
            GoDuration.parse(hints.resetRequests)?.inWholeMilliseconds,
            GoDuration.parse(hints.resetTokens)?.inWholeMilliseconds,
            seconds(hints.resetBySize),
        ).filter { it > 0 }.maxOrNull()
        if (maxMs != null) {
            state.recordParsedFailure(
                retryAt = System.currentTimeMillis() + maxMs,
                description = "Rate limited",
            )
        } else {
            state.recordLadderFailure(CooldownLadder.RateLimit, "Rate limited")
        }
        return rateLimited
    }

    /** Fixed [INSUFFICIENT_QUOTA_MS] BILLING cooldown, shared by OpenAI's
     *  429 `insufficient_quota` ([recordOpenAi429]) and Anthropic's 400s
     *  ([isBillingExhausted]). No-op when [cooldownState] is null. */
    private fun recordBillingExhausted() {
        cooldownState?.recordParsedFailure(
            retryAt = System.currentTimeMillis() + INSUFFICIENT_QUOTA_MS,
            description = "Billing exhausted",
            cause = CooldownCause.BILLING,
        )
    }

    /**
     * Anthropic's "can't pay" answers are 400s carrying the generic
     * `invalid_request_error` code, so the message is the only signal:
     * "Your credit balance is too low to access the Anthropic API" (seen on
     * the Thor 2026-09-06 on every frame, each batch then retried per-text
     * against the same dead account) and the self-set spend limit's "You
     * have reached your specified API usage limits" (rate-limits doc, with
     * a "workspace" variant). OpenAI says the same thing as a 429 with
     * `insufficient_quota` ([recordOpenAi429]); both land in the same
     * BILLING cooldown.
     */
    private fun isBillingExhausted(body: String): Boolean {
        val message = try {
            PtJson.lenient.decodeFromString<OpenAiErrorEnvelope>(body).error?.message
        } catch (e: SerializationException) {
            null
        } ?: return false
        return BILLING_EXHAUSTED_MESSAGES.any { message.contains(it, ignoreCase = true) }
    }

    @Serializable
    private data class OpenAiErrorEnvelope(val error: OpenAiErrorBody? = null) {
        @Serializable
        data class OpenAiErrorBody(val code: String? = null, val message: String? = null)
    }

    @Serializable
    private data class OpenAiModelsResponse(
        val data: List<ModelEntry> = emptyList(),
    ) {
        @Serializable
        data class ModelEntry(
            val id: String = "",
            val created: Long = 0,
            val owned_by: String = "",
        )
    }

    companion object {
        private const val TAG = "OpenAI"

        /** Excludes non-chat asset ids from /v1/models responses so the
         *  picker isn't cluttered with embeddings, TTS, image, audio,
         *  transcription, moderation, and similar entries. Conservative
         *  — the user can still type the exact id via "Custom…" if they
         *  need one of these for some reason. */
        private val NON_CHAT_MODEL_PATTERN = Regex(
            "(audio|tts|transcribe|whisper|realtime|embedding|dall-e|moderation|image|babbage|davinci|ada|curie|search-preview|computer-use)",
            RegexOption.IGNORE_CASE,
        )

        /** Pattern matching dated snapshot suffixes like
         *  "gpt-4o-2024-05-13" or "gpt-4.1-2025-04-14". We filter
         *  these so the picker shows only the canonical aliases. */
        private val DATED_SNAPSHOT_PATTERN = Regex("""-\d{4}-\d{2}-\d{2}$""")

        /** Cooldown duration for `insufficient_quota` (billing dead).
         *  Short enough that fixing billing doesn't leave the user
         *  waiting; long enough not to spam the API. */
        private const val INSUFFICIENT_QUOTA_MS = 5L * 60 * 1000

        /** Message fragments that mark an Anthropic 400 as billing-dead
         *  ([isBillingExhausted]); matched case-insensitively. */
        private val BILLING_EXHAUSTED_MESSAGES = listOf(
            "credit balance is too low",
            "reached your specified API usage limits",
            "reached your specified workspace API usage limits",
        )

        // 30s timeouts: gpt-4o on long passages can take 15-20s; OkHttp's
        // default 10s read timeout would spuriously fail those calls.
        // customEndpointBuilder: OpenAI is the ONE backend allowed to reach a
        // user-configured http endpoint (a self-hosted LAN LLM server). Its
        // client enforces CustomEndpointPolicy at the request boundary (https
        // anywhere, or http only to loopback/LAN) and disables scheme-changing
        // redirects — so the Bearer key can't go cleartext to a public host no
        // matter how the saved base URL got there, not just when the UI saves.
        private fun defaultClient(): OkHttpClient = PtHttp.customEndpointBuilder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            // Happy Eyeballs — see [GeminiBackend] for rationale.
            .fastFallback(true)
            // Logs per-phase latency (DNS, connect, TLS, ttfb, total) so
            // the "cold first call is slow" question is diagnosable from
            // logcat without an HTTP proxy.
            .eventListenerFactory(HttpTimingLogger.factory(TAG))
            .build()
    }
}
