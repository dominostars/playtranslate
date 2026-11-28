package com.playtranslate.ui

import android.content.Context
import android.util.Log
import com.playtranslate.Prefs
import com.playtranslate.language.isImportCurrent
import com.playtranslate.model.FrequencyTag
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

/**
 * Per-word pitch + frequencies carried alongside the lean word-lookup maps so
 * sentence-mode Anki sends can fill the pitch/frequency fields. One cohesive
 * value object (not two parallel maps) so the two can't skew apart; rides next
 * to [LastSentenceCache.wordResults] / [LastSentenceCache.surfaceForms].
 */
data class WordEnrichment(
    val pitch: List<Int> = emptyList(),
    val frequencies: List<FrequencyTag> = emptyList(),
    /** JMdict-style common-entry flag for the word's resolved entry; drives the
     *  Common pill in the sentence card's word cells. */
    val isCommon: Boolean = false,
    /** Structured senses for the word, captured where the dictionary entries
     *  are still in hand (the same [buildSenseDisplays] rows the lens shows).
     *  Empty when the lookup produced no entry — consumers fall back to the
     *  flattened meaning string. */
    val senses: List<SenseDisplay> = emptyList(),
    // Serializable so the sentence Anki review can carry per-word enrichment as
    // an atomic intent/args snapshot instead of re-reading the global cache
    // fields (which can belong to a different sentence by render time).
) : java.io.Serializable

/**
 * In-memory cache for the most recent sentence's translation + word
 * lookups. The Activity, AccessibilityService, and CaptureService all
 * share one process, so plain object state is safe as long as
 * concurrent field reads/writes are serialized — which is what [lock]
 * is for.
 *
 * Two reasons to go through [awaitOrStartTranslation] /
 * [awaitOrStartWordLookups] instead of touching the fields directly:
 *
 * 1. **Staleness gate.** When the active sentence changes, the cache
 *    atomically clears all derived fields and cancels any pending jobs
 *    keyed to the old sentence. Callers that try to read
 *    [translation]/[wordResults] mid-transition get a consistent
 *    snapshot.
 * 2. **In-flight coalescing.** If a translation/word-lookup is already
 *    in flight for the same sentence, the helper returns the existing
 *    [Deferred] instead of firing a duplicate request. The sheet
 *    re-opening for the same sentence joins the in-flight job rather
 *    than re-hitting the translation backend.
 *
 * The internal [cacheScope] outlives any individual caller, so a
 * caller whose coroutine is cancelled mid-await leaves the underlying
 * Deferred running — the next caller for the same sentence joins it.
 */
object LastSentenceCache {

    private const val TAG = "LastSentenceCache"

    /** Java-monitor lock works in both suspend and non-suspend callers
     *  (kotlinx Mutex would force suspend everywhere, including the
     *  cache reads in [WordAnkiReviewActivity.onCreate] and
     *  [MainActivity]). Sections under the lock are short bookkeeping —
     *  the actual translation / lookup work runs outside. */
    private val lock = Any()

    private val cacheScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // ── Cached fields ────────────────────────────────────────────────
    // All reads and writes go through [lock]. Direct external reads
    // are tolerated as best-effort snapshots — they're only used by
    // callers that already gate on `original == <expected sentence>`.

    var original: String? = null
        private set

    /**
     * [original]'s translation as the cache holds it: its text, the display
     * name of the backend that made it ("Translated by …" on the drag-flow
     * cached path, so the lens → sentence tab transition keeps the same
     * bottom label; null when the writer doesn't track it), and the screen
     * text it was made WITHIN
     * ([com.playtranslate.translation.SentenceScreenText]; null when it was
     * made of the sentence alone, or of a capture's groups together).
     *
     * A translation is of a sentence within a screen text, not of the
     * sentence's words: the same words cut from another screen, or
     * translated alone, are another translation. So there is no reading
     * this without saying which is wanted ([translationFor]), and no
     * writing it without saying which it is.
     */
    private class CachedTranslation(val text: String, val source: String?, val screenText: String?)
    private var cachedTranslation: CachedTranslation? = null
    var wordResults: Map<String, Triple<String, String, Int>>? = null
        private set
    /** Maps display-word → surface form as it appears in the sentence (e.g. 分かる → 分からない). */
    var surfaceForms: Map<String, String>? = null
        private set
    /** Maps display-word → its pitch + per-dictionary frequencies, for
     *  sentence-mode Anki sends. Rides atomically with [wordResults] /
     *  [surfaceForms]. */
    var wordEnrichment: Map<String, WordEnrichment>? = null

    /** The FULL-depth annotation the current sentence's words were projected
     *  from. Rotates with the sentence like the word maps. */
    var sentenceAnnotation: com.playtranslate.language.SentenceAnnotation? = null
        private set

    // ── In-flight tracking ───────────────────────────────────────────

    private data class Pending<T>(val sentence: String, val job: Deferred<T>)

    /** A translation in flight: of [sentence] within [screenText]
     *  ([CachedTranslation]), which is what a second asker must want to
     *  join it. */
    private class PendingTranslation(
        val sentence: String,
        val screenText: String?,
        val job: Deferred<TranslationOutcome?>,
    ) {
        fun isOf(sentence: String, screenText: String?) =
            this.sentence == sentence && this.screenText == screenText
    }

    private var translationPending: PendingTranslation? = null
    private var wordsPending: Pending<WordsPayload>? = null

    /** Result of a single sentence translation, including which backend
     *  produced it so the "Translated by …" label can be surfaced. */
    data class TranslationOutcome(val text: String, val backendDisplayName: String?)

    /** Bundles the two halves of a word-lookup pass so they can be
     *  written into the cache atomically — and read back atomically via
     *  [snapshotFor]. */
    data class WordsPayload(
        val results: Map<String, Triple<String, String, Int>>,
        val surfaces: Map<String, String>,
        val enrichment: Map<String, WordEnrichment>,
        /** The annotation the words were projected FROM — the single
         *  analysis the Anki renderers consume so card furigana, highlights,
         *  and word rows can never disagree. Null on legacy/empty payloads. */
        val annotation: com.playtranslate.language.SentenceAnnotation? = null,
    ) {
        /** True when this payload may be used WITHOUT re-derivation: its
         *  annotation proves it describes [sentence] under the CURRENT
         *  import generation. A supplier that can't prove freshness (no
         *  annotation, wrong text, stale generation) sends the consumer
         *  back through [awaitOrStartWordLookups], whose own gate refreshes
         *  post-import — otherwise a pre-import snapshot pairs old-dict
         *  rows with the send pipeline's freshly-annotated furigana on one
         *  card. */
        fun isTrustedFor(sentence: String): Boolean =
            results.isNotEmpty() &&
                annotation?.takeIf { it.text == sentence }?.isImportCurrent() == true
    }

    /**
     * Locked, all-or-nothing snapshot of the word maps for [sentence]:
     * results + surfaces + enrichment read in one critical section, or
     * null when the cache belongs to another sentence or has no words
     * yet. The returned maps are the published references — the cache
     * swaps whole maps under [lock] and never mutates one after
     * publication — so the payload stays internally consistent no
     * matter how the global fields rotate afterwards.
     *
     * Use this instead of gated direct field reads whenever several
     * word maps must AGREE with each other, e.g. building intent extras
     * whose meaning slots are blanked against the enrichment shipped
     * beside them ([meaningForTransport]) — a mid-build rotation across
     * separate field reads could otherwise blank a meaning against
     * senses that never cross.
     */
    fun snapshotFor(sentence: String): WordsPayload? = synchronized(lock) {
        val results = wordResults ?: return null
        if (original != sentence || results.isEmpty()) return null
        // A stale-generation annotation is withheld (null), never served:
        // consumers fall back to fresh annotation, so a Yomitan import
        // mid-session can't leak pre-import readings onto a card. The maps
        // still serve — their import staleness is bounded by the words
        // cache-miss refresh in awaitOrStartWordLookups.
        WordsPayload(
            results, surfaceForms.orEmpty(), wordEnrichment.orEmpty(),
            sentenceAnnotation?.takeIf { it.isImportCurrent() },
        )
    }

    /**
     * The translation the cache holds of [sentence] within [screenText]
     * (null: of the sentence alone); null when it holds none, or one of
     * another sentence, or one of this sentence made within another screen
     * text or within none ([CachedTranslation]). The one way to read the
     * cached translation, for the callers that seed a page or a card with
     * it instead of translating.
     */
    fun translationFor(sentence: String, screenText: String?): TranslationOutcome? = synchronized(lock) {
        cachedTranslation?.takeIf { original == sentence && it.screenText == screenText }
            ?.let { TranslationOutcome(it.text, it.source) }
    }

    fun clear() {
        synchronized(lock) {
            original = null
            cachedTranslation = null
            wordResults = null
            surfaceForms = null
            wordEnrichment = null
            sentenceAnnotation = null
            translationPending?.job?.cancel()
            wordsPending?.job?.cancel()
            translationPending = null
            wordsPending = null
        }
    }

    /**
     * Atomic multi-field write used by [TranslationResultViewModel]
     * after a full capture → translate → tokenize pass completes. Keeps
     * the five fields in sync without going through the
     * await-or-start helpers (which are wired for the on-demand path).
     * [screenText] is what [translation] was made within
     * ([com.playtranslate.model.TranslationResult.screenText]): null for a
     * capture's.
     */
    fun setFromTranslationResult(
        original: String?,
        translation: String?,
        translationSource: String?,
        screenText: String?,
        wordResults: Map<String, Triple<String, String, Int>>?,
        surfaceForms: Map<String, String>?,
        wordEnrichment: Map<String, WordEnrichment>?,
        annotation: com.playtranslate.language.SentenceAnnotation? = null,
    ) {
        synchronized(lock) {
            if (this.original != original) {
                evictPendingForOtherSentence(original)
            }
            this.original = original
            this.cachedTranslation = translation?.let { CachedTranslation(it, translationSource, screenText) }
            this.wordResults = wordResults
            this.surfaceForms = surfaceForms
            this.wordEnrichment = wordEnrichment
            this.sentenceAnnotation = annotation?.takeIf { it.text == original }
        }
    }

    /**
     * Translation-only write, for a result whose word rows have not settled
     * (the rows are lazy, so a hidden Words card never settles them). For
     * the cached sentence it replaces [translation] / [translationSource]
     * and keeps the word maps, annotation and pending jobs (an Anki fill's
     * [awaitOrStartWordLookups] may have written the maps); for another
     * sentence it rotates the cache first, as the await-or-start helpers
     * do, so the word maps clear. A later [setFromTranslationResult]
     * replaces the whole snapshot.
     *
     * Callers must never pass a blank [translation]: [awaitOrStartTranslation]
     * treats any cached translation as a hit, so a cached "" would be served
     * instead of translating. [screenText] is what [translation] was made
     * within, as in [setFromTranslationResult].
     */
    fun setTranslation(original: String, translation: String, translationSource: String?, screenText: String?) {
        synchronized(lock) {
            ensureSentenceLocked(original)
            cachedTranslation = CachedTranslation(translation, translationSource, screenText)
        }
    }

    // ── Public helpers ───────────────────────────────────────────────

    /**
     * Returns the translation of [sentence] within [screenText] (null: of
     * the sentence alone), either from the cache or by invoking
     * [translate], which must translate it within that same text.
     * Coalesces with any in-flight request for the same sentence within
     * the same screen text. Returns null if [translate] throws.
     *
     * A translation the cache holds of the same sentence within another
     * screen text, or within none, is not this one ([CachedTranslation]):
     * it is a miss, and the new translation takes its place. One in flight
     * for another screen text is left to finish for whoever awaits it. The
     * word maps are the sentence's whatever it is translated within, and
     * stay.
     *
     * Caller scope is not used — the work runs on [cacheScope] so
     * caller cancellation cancels its `.await()` without killing the
     * underlying job.
     */
    suspend fun awaitOrStartTranslation(
        sentence: String,
        screenText: String?,
        translate: suspend (String) -> TranslationOutcome,
    ): TranslationOutcome? {
        val deferred: Deferred<TranslationOutcome?> = synchronized(lock) {
            ensureSentenceLocked(sentence)
            translationPending?.takeIf { it.isOf(sentence, screenText) }?.let {
                Log.d(TAG, "joining in-flight translation for '${sentence.preview()}'")
                return@synchronized it.job
            }
            cachedTranslation?.takeIf { it.screenText == screenText }?.let { cached ->
                Log.d(TAG, "cache hit translation for '${sentence.preview()}'")
                return@synchronized CompletableDeferred(
                    TranslationOutcome(cached.text, cached.source)
                )
            }
            Log.d(TAG, "starting translation for '${sentence.preview()}'")
            val job = cacheScope.async<TranslationOutcome?> {
                val outcome = try {
                    translate(sentence)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (t: Throwable) {
                    Log.w(TAG, "translation failed for '${sentence.preview()}': ${t.message}")
                    null
                }
                synchronized(lock) {
                    if (original == sentence && outcome != null) {
                        cachedTranslation = CachedTranslation(outcome.text, outcome.backendDisplayName, screenText)
                        Log.d(TAG, "cache write translation for '${sentence.preview()}'")
                    } else if (original != sentence) {
                        Log.d(TAG, "stale-discard translation for '${sentence.preview()}'")
                    }
                    // Only this request's own slot: a request for the same
                    // sentence within another screen text may hold it now.
                    if (translationPending?.isOf(sentence, screenText) == true) {
                        translationPending = null
                    }
                }
                outcome
            }
            translationPending = PendingTranslation(sentence, screenText, job)
            job
        }
        return try {
            deferred.await()
        } catch (e: kotlinx.coroutines.CancellationException) {
            // Distinguish "the caller's coroutine got cancelled" (must
            // propagate) from "a fresh sentence cancelled THIS sentence's
            // Deferred out from under us" (treat as a benign failure so
            // the sheet can swap its placeholder for the error variant).
            coroutineContext.ensureActive()
            null
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Returns the per-word lookups for [sentence], either from the
     * cache or by running [lookupWords]. Coalesces with any in-flight
     * request for the same sentence.
     *
     * Returns the full [WordsPayload] (results + surfaces) so the caller
     * can render entries from the same atomic snapshot. Reading
     * [surfaceForms] separately after the await would race with
     * [setFromTranslationResult] / a fresh helper invocation for a
     * different sentence — the global field can belong to *another*
     * sentence by the time we look at it, even though our deferred
     * carried matching surfaces all along.
     */
    suspend fun awaitOrStartWordLookups(
        context: Context,
        sentence: String,
    ): WordsPayload {
        val appCtx = context.applicationContext
        val deferred: Deferred<WordsPayload> = synchronized(lock) {
            ensureSentenceLocked(sentence)
            wordsPending?.takeIf { it.sentence == sentence }?.let {
                Log.d(TAG, "joining in-flight words for '${sentence.preview()}'")
                return@synchronized it.job
            }
            // A stale-generation annotation makes the whole cached words
            // pass a MISS, not a hit with old data: Yomitan imports change
            // row content (imported senses, synthesized entries) as well as
            // readings, and the pre-refactor behavior — every render
            // re-looked-up, so imports applied instantly — must survive the
            // cache. Null annotation (legacy write) stays a hit; only a
            // present-but-outdated one forces the refresh.
            val cachedAnnotation = sentenceAnnotation
            if (cachedAnnotation == null || cachedAnnotation.isImportCurrent()) {
                wordResults?.let { cached ->
                    Log.d(TAG, "cache hit words for '${sentence.preview()}'")
                    return@synchronized CompletableDeferred(
                        WordsPayload(cached, surfaceForms.orEmpty(), wordEnrichment.orEmpty(), cachedAnnotation)
                    )
                }
            }
            Log.d(TAG, "starting words for '${sentence.preview()}'")
            val job = cacheScope.async {
                val payload = try {
                    lookupWords(appCtx, sentence)
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (t: Throwable) {
                    Log.w(TAG, "word lookup failed for '${sentence.preview()}': ${t.message}")
                    WordsPayload(emptyMap(), emptyMap(), emptyMap())
                }
                synchronized(lock) {
                    if (original == sentence) {
                        wordResults = payload.results
                        surfaceForms = payload.surfaces
                        wordEnrichment = payload.enrichment
                        sentenceAnnotation = payload.annotation
                        Log.d(TAG, "cache write words for '${sentence.preview()}'")
                    } else {
                        Log.d(TAG, "stale-discard words for '${sentence.preview()}'")
                    }
                    if (wordsPending?.sentence == sentence) {
                        wordsPending = null
                    }
                }
                payload
            }
            wordsPending = Pending(sentence, job)
            job
        }
        return try {
            deferred.await()
        } catch (e: kotlinx.coroutines.CancellationException) {
            // See [awaitOrStartTranslation] for the rationale — if our
            // own scope is fine, the Deferred was cancelled externally
            // (only happens via [clear] now), so don't infect the
            // caller with the cancellation: return empty and let the
            // UI render its "no words" placeholder.
            coroutineContext.ensureActive()
            WordsPayload(emptyMap(), emptyMap(), emptyMap())
        } catch (_: Throwable) {
            WordsPayload(emptyMap(), emptyMap(), emptyMap())
        }
    }

    // ── Internals ────────────────────────────────────────────────────

    /** Must be called under [lock]. If [sentence] differs from the
     *  current [original], evicts any pending jobs that no longer
     *  apply, clears the derived fields, and flips [original] to the
     *  new value. */
    private fun ensureSentenceLocked(sentence: String) {
        if (original == sentence) return
        val prev = original
        evictPendingForOtherSentence(sentence)
        cachedTranslation = null
        wordResults = null
        surfaceForms = null
        wordEnrichment = null
        sentenceAnnotation = null
        original = sentence
        Log.d(TAG, "cache cleared: '${prev?.preview()}' → '${sentence.preview()}'")
    }

    /** Releases the [translationPending] / [wordsPending] slots when the
     *  active sentence changes. The underlying [Deferred]s are deliberately
     *  NOT cancelled — any caller already awaiting them (e.g., an open
     *  Anki sheet that opened for the old sentence) gets the result for
     *  the sentence they asked for. The on-completion staleness gate in
     *  each helper discards the result from the cache fields if [original]
     *  has since moved on, so leaving the work running doesn't pollute.
     *
     *  Cancelling here was a bug: when live mode rotated the cache to a
     *  new sentence behind an open Anki sheet, the sheet's await threw
     *  CancellationException and the catch block returned an empty result
     *  — indistinguishable from "no words found" — silently producing
     *  zero-word Anki cards. */
    private fun evictPendingForOtherSentence(keepSentence: String?) {
        translationPending?.let { p ->
            if (p.sentence != keepSentence) {
                translationPending = null
            }
        }
        wordsPending?.let { p ->
            if (p.sentence != keepSentence) {
                wordsPending = null
            }
        }
    }

    /**
     * Tokenizes [sentence] and looks up each token in the dictionary.
     * Returns ([WordsPayload]) — the caller (i.e. [awaitOrStartWordLookups])
     * is responsible for writing the results into the cache atomically
     * with the staleness gate.
     */
    suspend fun lookupWords(
        context: Context,
        sentence: String,
    ): WordsPayload = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val prefs = Prefs(appCtx)
        val engine = com.playtranslate.language.SourceLanguageEngines.get(appCtx, prefs.sourceLangId)
        // ONE analysis (readings-only resolution) + ONE senses-bearing lookup
        // per word, through the SAME row core the result screen uses
        // (resolveWordRows) — the legacy maps are projections of those rows,
        // so the Anki words table and the on-screen words panel can never
        // disagree on content OR policy again. Row hydration reuses each
        // span's own lookup hint, so a row can never land on a different
        // entry than the annotation resolved.
        val annotation = engine.annotate(sentence)
        // Phrase-aware row tokens from the SHARED producer (the result VM
        // builds from the same one) — multi-word expression rows must
        // appear in cache-produced Anki payloads exactly as they do on the
        // result screen's words panel.
        val tokens = phraseAwareRowTokens(engine, sentence, annotation).rowTokens
        val lookupCtx = WordLookupContext(engine, prefs.targetLang, prefs.targetChineseVariant)
        val data = resolveWordRows(appCtx, lookupCtx, tokens)
        WordsPayload(
            results = data.rows.toLegacyMap(),
            surfaces = data.surfaces,
            enrichment = data.rows.toEnrichmentMap(),
            annotation = annotation,
        )
    }

    private fun String.preview(): String =
        if (length <= 24) this else substring(0, 24) + "…"
}
