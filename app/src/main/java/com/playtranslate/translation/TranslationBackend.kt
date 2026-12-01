package com.playtranslate.translation

typealias BackendId = String

/** Half-star resolution rating (0.0 .. 5.0) for the Settings row's
 *  line-1 subtitle. The renderer paints 5 star slots, filled / half /
 *  outlined based on the value, and tinted by tone. Values outside
 *  [0.0, 5.0] are clamped. Subjective by nature; intended as a rough
 *  hint to help the user decide which backend to enable. */
typealias StarRating = Float

/**
 * A pluggable translation source. Implementations are pair-agnostic
 * singletons — pair-specific state (e.g. ML Kit's per-pair Translator
 * client) is owned internally by the implementation.
 *
 * The waterfall in [TranslationBackendRegistry.translate] iterates the
 * registry in priority order and picks the first backend whose
 * [isUsable] returns true and whose [translate] does not throw. A
 * thrown exception falls through to the next backend in the chain.
 *
 * Capability extensions (e.g. [QuotaAware]) are declared on side
 * interfaces so the base contract stays small. Future capabilities
 * (downloadable resources, quota readout, etc.) follow the same
 * pattern — see Capabilities.kt.
 */
interface TranslationBackend {
    /** Stable identifier used for cache keys, logs, and ordering overrides. */
    val id: BackendId

    /** Human-readable label shown in Settings. Distinct from [id]: `id`
     *  is a stable internal token (used by the cache, logs, ordering
     *  overrides), while `displayName` is the user-facing brand. */
    val displayName: String

    /** Lower = earlier in the waterfall. Resolved against [BackendId]
     *  ascending as the tiebreaker for determinism. */
    val priority: Int

    /** Whether the backend needs network connectivity to function. */
    val requiresInternet: Boolean

    /** 0.0-5.0 quality rating rendered in Settings as half-step stars.
     *  Subjective. Default 4.0 for safety — implementations should
     *  override with a deliberate value (see existing backends for
     *  calibrated examples). */
    val qualityStars: StarRating get() = 4.0f

    /** 0.0-5.0 speed rating rendered in Settings as half-step stars.
     *  Null = no speed indicator (online backends, where speed is
     *  dominated by network conditions rather than the backend itself,
     *  leave it null). */
    val speedStars: StarRating? get() = null

    /** True for backends whose translations are signalled to the user as
     *  lower-quality / "degraded" (currently only the on-device ML Kit
     *  fallback). When this backend wins the waterfall, the calling code
     *  surfaces a degraded-state badge and skips caching the result so
     *  online backends can reclaim the slot when they recover. */
    val isDegradedFallback: Boolean

    /** Opt-in marker for "the opaque offline fallback" — the engine a word-tap /
     *  definition lookup uses for both the headword (source→target) and the short
     *  English-definition glosses (en→target) when it can't reach the native target
     *  pack. The fallback waterfalls over the backends with this flag in priority
     *  order. Only the fast offline tier qualifies — the on-device LLMs (priority
     *  25–27) are far too slow for the many short strings one lookup emits, and the
     *  online backends aren't appropriate for per-tap translation. Currently true for
     *  Bergamot ("Firefox Translations", the preferred NMT tier) and the ML Kit
     *  fallback (the priority-30 floor); default false for every other backend.
     *  The selection policy itself lives in
     *  [com.playtranslate.language.OfflineFallbackTranslators]. */
    val usableAsOfflineFallback: Boolean get() = false

    /** True for online LLM backends whose prompts carry the recent-dialogue
     *  context ring ([com.playtranslate.translation.llm.LlmPromptTemplates]'s
     *  `{context}` block — Gemini and OpenAI, which pass `includeContext =
     *  true`). The short-text offline route bypasses itself for these when the
     *  user has LLM context enabled: shorts ride the LLM batch so
     *  context-sensitive one-worders (dialogue choices) keep their context.
     *  On-device LLMs stay false — their templates hardcode context OFF for
     *  prefill latency. DeepL stays false too, though it sends the same
     *  recent lines in its request's `context`: the bypass was decided for
     *  the LLMs, and nobody has decided it for DeepL. */
    val providesLlmContext: Boolean get() = false

    /** Synchronous gate that excludes a backend from the waterfall when
     *  configuration or pair compatibility precludes it. Network
     *  reachability is intentionally NOT checked here — try-and-catch is
     *  the source of truth for online failure modes. */
    fun isUsable(source: String, target: String): Boolean

    /** Whether the backend could translate the pair if asked now, whatever
     *  its switch says: it is set up (a key where it takes one, its model
     *  on the device) and takes the pair. What [isUsable] is without the
     *  switch, so a backend with one states this and derives [isUsable]
     *  from it; the default is for a backend with no switch of its own.
     *  The gate of a run the user asked this one service for
     *  ([TranslationBackendRegistry.translateWith]) and of the list they
     *  pick it from ([TranslationBackendRegistry.setUpFor]). A cooldown has
     *  no say here either. */
    fun isSetUpFor(source: String, target: String): Boolean = isUsable(source, target)

    /** Translate [text] from [source] to [target]. Throws on any failure;
     *  the waterfall falls through to the next backend on exception. */
    suspend fun translate(text: String, source: String, target: String): String

    /** Release any held resources. Called from the registry's [close]
     *  during app teardown. Default no-op for stateless backends. */
    fun close() {}

    /** Synchronous snapshot of the backend's secondary-subtitle state in
     *  Settings. May return [BackendStatus.Loading] when a refresh is in
     *  flight; the UI then awaits [refreshStatus]. Read-only and idempotent
     *  — must not block. Default [BackendStatus.Hidden] (no status line). */
    val status: BackendStatus get() = BackendStatus.Hidden

    /** Refresh dynamic state (e.g. quota fetch) and return the fresh
     *  snapshot. Implementations cache the result and expose it via
     *  [status]. Default no-op returns the current [status]. Safe to call
     *  repeatedly; implementations should single-flight if appropriate. */
    suspend fun refreshStatus(): BackendStatus = status
}
