package com.playtranslate.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.playtranslate.OneShotOverlayData
import com.playtranslate.Prefs
import com.playtranslate.ask.AskSession
import com.playtranslate.language.InflectedForm
import com.playtranslate.language.TokenSpan
import com.playtranslate.model.FrequencyTag
import com.playtranslate.model.ImportedSenseGroup
import com.playtranslate.model.OcrProvenance
import com.playtranslate.model.PendingTranslation
import com.playtranslate.model.ReadingRow
import com.playtranslate.model.TextSegment
import com.playtranslate.model.TextSegments
import com.playtranslate.model.TranslationResult
import com.playtranslate.refillOneShotOverlayData
import com.playtranslate.translation.TranslationBackend
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Source of truth for the translation-result surface, scoped per
 * activity. Owns:
 *   - the [result] state machine (Idle / Status / Translating /
 *     Ready / Error), which the fragment renders via observation
 *   - the [wordLookups] pipeline in its two tiers (see [WordLookupsState]):
 *     the analysis every result runs, and the dictionary rows only a
 *     visible Words card asks for ([requestWordRows]); both coroutines run
 *     on [viewModelScope] so rotation mid-lookup preserves progress
 *   - the [liveHint] state for live-mode UI hints
 *
 * Activities mutate state through this VM's methods; the fragment
 * is a renderer + event emitter (no public mutator methods of its
 * own). [TranslationResultActivity] also uses VM state to feed the
 * embedded [WordDetailBottomSheet] via [SentenceContextProvider], and the
 * floating workspace's lookup page feeds its word page the same way
 * ([sentenceContext]).
 *
 * Two owners: the Activities get theirs from a ViewModelStore (the no-arg
 * constructor; cleared with the store), and a workspace page constructs its
 * own with the page's scope, so the lookup pipeline dies with the page.
 * Either way [viewModelScope] IS the scope handed to the platform
 * constructor, and it is cancelled when that owner ends.
 */
class TranslationResultViewModel(scope: CoroutineScope) : ViewModel(scope) {

    /** Store-owned: the platform default scope, so a factory-created VM
     *  behaves exactly as before. */
    constructor() : this(CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate))

    private val _result = MutableStateFlow<ResultState>(ResultState.Idle)
    val result: StateFlow<ResultState> = _result.asStateFlow()

    /** Put [state] on show: the one writer of [_result], so that whatever
     *  takes a result's place also ends a picked service's run for that
     *  result ([endPickReplacedBy]) and no writer has to remember it. */
    private fun show(state: ResultState) {
        _result.value = state
        endPickReplacedBy(state)
    }

    /** The on-screen boxes of the state the results page last rendered (two
     *  screens): what a capture's arrival is read against
     *  ([onScreenStep]), and what the page's Show on screen puts back up.
     *  Held here, not in the page, so a page recreated
     *  over the same result (a theme, dark-mode or locale change recreates
     *  the activity, and this model outlives it) replays it as the capture
     *  it already was and puts nothing back up on the game display. */
    var renderedOnScreenBoxes: OnScreenBoxes? = null

    /** The word lookup of the text on show, both tiers
     *  ([WordLookupPipeline]), on [viewModelScope] so a rotation mid-lookup
     *  keeps its progress. Its rows settling is one of the two moments the
     *  sentence cache is written ([writeLastSentenceCache]). */
    private val lookups = WordLookupPipeline(viewModelScope).also {
        it.onRowsSettled = ::writeLastSentenceCache
    }
    val wordLookups: StateFlow<WordLookupsState> get() = lookups.state

    /** The Ask section's question and answer about the sentence on show.
     *  Here, beside the result it is about, so it outlives a rebuilt page
     *  as the result does; the page says which sentence is on show from its
     *  render funnel ([AskSession.bind]), which is what ends a question
     *  when the sentence changes. */
    val ask = AskSession(viewModelScope)

    // ── Dedup architecture (read this before changing displayResult) ────
    //
    // Two layers cooperate to prevent redundant work and UI flicker
    // when the same result is emitted multiple times (sticky StateFlow
    // replay on lifecycle reattach, etc.):
    //
    //   Layer 1 — VM identity dedup (`===`).
    //     [displayResult] / [displayServiceResult] early-return when
    //     handed the same TranslationResult INSTANCE they last
    //     consumed. Skips the lookup pipeline restart. Identity, not
    //     equality, is intentional: a fresh capture of the same source
    //     text under a different backend or dictionary should still
    //     re-trigger lookups. The contract is "fresh capture =
    //     new instance"; CaptureService honours this by constructing
    //     a new TranslationResult per cycle.
    //
    //   Layer 2 — StateFlow equality conflation.
    //     [_result] is a MutableStateFlow, which by contract drops
    //     value assignments equal (`==`) to the current value. With
    //     ResultState.Ready and TranslationResult both being data
    //     classes, a content-equal emission produces no observable
    //     change to the StateFlow's value. This catches what Layer 1
    //     misses (e.g. a `.copy()` round-trip with identical content)
    //     and prevents UI flicker — the lookup may re-run on a Layer 1
    //     miss, but the fragment doesn't re-render.
    //
    // Two trackers, not one. Service-emitted and locally-emitted
    // results have separate dedup state because they participate in
    // different replay scenarios:
    //
    //   - lastSeenResult tracks *anything* shown. Catches any duplicate
    //     `displayResult` call (e.g. rotation mid-Ready).
    //
    //   - lastSeenServiceResult tracks only what the SERVICE emitted
    //     (via [displayServiceResult]). A local update — drag-sentence
    //     calling [displayResult] directly — must NOT advance this
    //     tracker, or the next STOP→START reattach to the service's
    //     panel StateFlow would re-deliver the prior service result
    //     and clobber the local one. This split is the architectural
    //     fix for the drag-sentence-after-live-mode bug; the test
    //     `local displayResult does not poison service-replay dedup`
    //     pins it.
    //
    // See CaptureSession.kt for the surrounding "two channels" model
    // and CaptureService.attachCancellationTerminal for the cancellation
    // story.

    /** See "Dedup architecture" above. Last result instance that was
     *  passed to [displayResult] from any source. */
    private var lastSeenResult: TranslationResult? = null

    /** See "Dedup architecture" above. Last result the service emitted
     *  via [displayServiceResult]. Advanced ONLY from that entry point;
     *  a [displayResult] call from local code (drag-sentence, edit
     *  overlay) must not touch this. */
    private var lastSeenServiceResult: TranslationResult? = null

    /** Display a completed translation result from any source. Used
     *  by both the service collector (via [displayServiceResult]) and
     *  by local code paths that build a result on the activity's own.
     *  No-op if [result] is the same instance already shown — see
     *  "Dedup architecture" above. */
    fun displayResult(
        result: TranslationResult,
        appCtx: Context,
        onScreenBoxes: OnScreenBoxes? = null,
    ) {
        if (result === lastSeenResult) return
        lastSeenResult = result
        // If a Translating placeholder for this same source text is on screen,
        // it already started the identical lookup this capture cycle
        // (showTranslatingPlaceholder → displayResult, one capture). Promote to
        // Ready but DON'T restart the pipeline: re-running cancels the in-flight
        // analysis or rows job and flashes the word list back to Loading
        // (definitions show, vanish, reappear; the tap spans drop with them). A
        // refined/changed source text, or a path with no placeholder (live
        // mode, cached drag result), still re-runs lookups.
        val sameTextPlaceholder =
            (_result.value as? ResultState.Translating)?.originalText == result.originalText
        // Only skip if that placeholder lookup actually covers this text,
        // whichever tier it has reached (analysis in flight, Analyzed with
        // the rows never requested, rows in flight, Settled). A FAILED
        // lookup of either tier is off the record, so it falls through and
        // re-runs — otherwise a transient failure would leave the word list
        // (and, for an analysis failure, the tap spans) empty and the cache
        // unwritten for an otherwise-successful translation.
        val placeholderLookupCoversText = lookups.covers(result.originalText)
        show(ResultState.Ready(result, onScreenBoxes))
        if (!(sameTextPlaceholder && placeholderLookupCoversText)) {
            startWordLookups(result.originalText, appCtx)
        }
        // The translation just landed: cache it now (if non-blank). If the
        // (skipped) placeholder lookup's rows have already settled, this is
        // the second half — write the full cache. If they haven't, the rows'
        // own settle adds the words (if they are ever requested). Either
        // order works.
        writeLastSentenceCache()
    }

    /** Display a result that came from the service's panel state.
     *  Distinct from [displayResult] because it advances
     *  [lastSeenServiceResult] separately from [lastSeenResult] —
     *  this is what keeps a STOP→START reattach to the panel
     *  StateFlow from replaying a stale service result on top of
     *  a local update. See "Dedup architecture" above. */
    fun displayServiceResult(result: TranslationResult, appCtx: Context) {
        if (result === lastSeenServiceResult) return
        lastSeenServiceResult = result
        displayResult(result, appCtx)
    }

    /** Show a status message. Cancels any in-flight lookup. A non-null
     *  [ocrProvenance] (+ [screenshotPath]) marks the "no text detected" status so
     *  the surface shows a tappable OCR-switch gear inline that can re-OCR that exact
     *  capture; both null for every other status. [hint] is a line of the
     *  surface's own under the message ([ResultState.Status.hint]). */
    fun showStatus(
        message: String,
        showHint: Boolean = false,
        ocrProvenance: OcrProvenance? = null,
        screenshotPath: String? = null,
        hint: String? = null,
    ) {
        resetWordLookups()
        show(ResultState.Status(message, showHint, ocrProvenance, screenshotPath, hint))
    }

    /** Show an error. Fragment formats with the status_error string
     *  resource. Cancels any in-flight lookup. */
    fun showError(message: String) {
        resetWordLookups()
        show(ResultState.Error(message))
    }

    /** Put back [state], one this model showed before a capture that never
     *  finished wrote over it (a cancelled capture on a page that stays up,
     *  [CapturePageDriver]). A result comes back with its word lookup, which
     *  the capture's own status reset; [displayResult] cannot do this, since
     *  it takes the instance it showed last for a replay and returns. */
    fun restore(state: ResultState, appCtx: Context) {
        when (state) {
            is ResultState.Ready -> {
                lastSeenResult = state.result
                show(state)
                startWordLookups(state.result.originalText, appCtx)
                writeLastSentenceCache()
            }
            is ResultState.Translating -> {
                show(state)
                startWordLookups(state.originalText, appCtx)
            }
            is ResultState.Status, is ResultState.Error, ResultState.Idle -> {
                resetWordLookups()
                show(state)
            }
        }
    }

    /** Leaving the results: both tiers' jobs cancelled, nothing on record
     *  (so the next result for any text runs its own lookup), state Idle. */
    private fun resetWordLookups() = lookups.reset()

    /** Patch the current Status's [showHint] flag. No-op if not
     *  currently in Status. */
    fun setStatusHintVisibility(visible: Boolean) {
        val cur = _result.value as? ResultState.Status ?: return
        show(cur.copy(showHint = visible))
    }

    /** Show "translating..." placeholder for drag-sentence flows.
     *  Triggers word lookups against the original text in parallel
     *  with the host's translation request. */
    fun showTranslatingPlaceholder(
        originalText: String,
        segments: List<TextSegment>,
        appCtx: Context,
        ocrProvenance: com.playtranslate.model.OcrProvenance? = null,
        onScreenBoxes: OnScreenBoxes? = null,
    ) {
        show(ResultState.Translating(originalText, segments, ocrProvenance, onScreenBoxes))
        startWordLookups(originalText, appCtx)
    }

    /** A box fill landing on the current Translating placeholder: swap in
     *  [onScreenBoxes], the same capture's boxes with more of them translated.
     *  Unlike [showTranslatingPlaceholder] it never restarts word lookups: the
     *  source text is unchanged, and a restart would flash the word list. No-op
     *  in any other state, since only a placeholder still has boxes to fill. */
    fun applyTranslatingBoxes(onScreenBoxes: OnScreenBoxes?) {
        val cur = _result.value as? ResultState.Translating ?: return
        show(cur.copy(onScreenBoxes = onScreenBoxes))
    }

    /** Edit-overlay commit: replace original text on the current
     *  Ready/Translating result, reset translation, re-run lookups.
     *  No-op for non-result states.
     *
     *  Regenerates [segments] from [newText] via the shared [TextSegments]
     *  helper so the fragment's [tvOriginal.setSegments] renders
     *  the edited string. Without this, the OCR-derived segments from
     *  before the edit stay on screen even though originalText,
     *  translation, and lookups all shift to the new value. */
    fun updateOriginalText(newText: String, appCtx: Context) {
        val newSegments = TextSegments.ofText(newText)
        when (val cur = _result.value) {
            is ResultState.Ready -> {
                show(ResultState.Ready(
                    cur.result.copy(
                        originalText = newText,
                        translatedText = "",
                        segments = newSegments,
                        // Edited source is no longer the OCR output — drop provenance
                        // so the "Scanned by …" row + gear hide and re-OCR (which would
                        // discard the edit) is disabled.
                        ocrProvenance = null,
                        // Nor is it the capture's groups: the edited text is
                        // translated, and translated again, as one text.
                        groupTexts = null,
                        // Nor the sentence a lens cut from a screen: the
                        // edit is translated by itself, as every in-place
                        // edit is.
                        screenText = null,
                        // The edit's own re-translate lands via updateTranslation — a
                        // surviving pending would let a later reveal clobber it with
                        // the OLD source's translation.
                        pendingTranslation = null,
                    )
                ))
            }
            is ResultState.Translating -> {
                show(ResultState.Translating(newText, newSegments))
            }
            else -> return
        }
        startWordLookups(newText, appCtx)
    }

    /** Update the translation text on the current Ready result.
     *  Promotes Translating → Ready when the translation lands; the
     *  caller-supplied [translated] becomes the result's translation.
     *  [backendDisplayName] replaces the backend identity so a re-translate
     *  via a different backend doesn't leave the previous "Translated by …"
     *  label glued to the new text. Defaults to null so error-path callers
     *  ("" / "—") naturally clear the stale label that no longer matches. */
    fun updateTranslation(translated: String, backendDisplayName: String? = null, appCtx: Context) {
        when (val cur = _result.value) {
            is ResultState.Ready -> {
                show(ResultState.Ready(
                    cur.result.copy(
                        translatedText = translated,
                        backendDisplayName = backendDisplayName,
                        // A caller-supplied translation supersedes a deferred one.
                        pendingTranslation = null,
                    )
                ))
            }
            is ResultState.Translating -> {
                show(ResultState.Ready(
                    TranslationResult(
                        originalText = cur.originalText,
                        segments = cur.segments,
                        translatedText = translated,
                        timestamp = "",
                        screenshotPath = null,
                        note = null,
                        backendDisplayName = backendDisplayName,
                        langContext = Prefs(appCtx).langContext(),
                    )
                ))
            }
            else -> { /* No-op for Idle/Status/Error */ }
        }
        // Translation (or a re-translate) just landed on a Ready result — refresh
        // the cache so its translation/backend match, pairing with the already
        // settled lookup if there is one. No-op while still pending or non-Ready.
        writeLastSentenceCache()
    }

    /** Deferred-translation completion landing on the current Ready result:
     *  patch translation + note + backend, clear the pending, and swap in the
     *  freshly filled [onScreenBoxes] (null keeps the existing ones). Unlike
     *  [updateTranslation] it carries the note and preserves the boxes; unlike
     *  [displayResult] it never restarts word lookups — the source text is
     *  unchanged, and a restart would flash the settled word list.
     *
     *  [expected] is the pending the async completion was LAUNCHED for, and
     *  the guard is identity against it — not "some pending exists". A newer
     *  deferred result (recapture, fresh lookup) carries a different pending;
     *  a stale completion landing on it would show translation A for source B
     *  and burn B's pending so B never completes. */
    fun applyDeferredTranslation(
        expected: PendingTranslation,
        translated: String,
        note: String?,
        backendDisplayName: String?,
        onScreenBoxes: OnScreenBoxes? = null,
    ) {
        val cur = _result.value as? ResultState.Ready ?: return
        if (cur.result.pendingTranslation != expected) return
        show(ResultState.Ready(
            cur.result.copy(
                translatedText = translated,
                note = note,
                backendDisplayName = backendDisplayName,
                pendingTranslation = null,
            ),
            onScreenBoxes ?: cur.onScreenBoxes,
        ))
        writeLastSentenceCache()
    }

    // ── A service the user picked for the result on show ─────────────────

    /** The run of the result on show through a service the user picked
     *  ([retranslateWith]), null with none. Beside the result, never in it:
     *  the result stays whole while the run is in flight, so nothing that
     *  keeps a result (a state put back after a cancelled capture, a card
     *  made from the page) can take a half-made one. A page draws the run
     *  only while its [PickRun.result] is the very result on show.
     *
     *  All there is to know of a pick is here, its failure included
     *  ([PickRun.failure]): one value with one rule for what ends it
     *  ([endPickReplacedBy]), so a failure cannot outlive the result it is
     *  about. */
    private val _pickRun = MutableStateFlow<PickRun?>(null)
    internal val pickRun: StateFlow<PickRun?> = _pickRun.asStateFlow()

    private var pickJob: Job? = null

    /** How a pick is translated; [ChosenServiceTranslation.run] but in a
     *  test. */
    internal var chosenTranslation:
        suspend (Context, TranslationBackend, TranslationResult) -> ChosenServiceTranslation.Outcome =
        ChosenServiceTranslation::run

    /** Whether [result] is the result on show, the same object: what a run
     *  started for it must still find to land or to report. Identity, not
     *  equality: a result put back by [restore] is the object it was, and
     *  an equal-looking one from another capture is not. */
    private fun isOnShow(result: TranslationResult): Boolean =
        (_result.value as? ResultState.Ready)?.result === result

    /**
     * Run [on], the result the translation service picker was opened for,
     * through [backend], the service the user picked in it: the same texts,
     * translated again by that one service ([ChosenServiceTranslation]). A
     * no-op when [on] is no longer the result on show (another took its
     * place under the open picker). A pick made while another runs replaces
     * it: the earlier run's answer, if one still comes, is dropped.
     *
     * On [viewModelScope], so a page rebuilt meanwhile finds the run still
     * going. It lands only on the result it was started for
     * ([isOnShow]): the translation, the service's name as the credit, no
     * note (the user chose this service, so its answer is not a fallback)
     * and, for a capture with boxes for the game screen, those boxes filled
     * again group by group ([refillOneShotOverlayData]; boxes that cannot
     * be refilled stay as they are). A failure leaves the result as it is
     * and, again only while the result is still on show, becomes the run's
     * own state ([PickRun.failure]) until the page has said so
     * ([pickFailureTold]).
     *
     * Whatever takes the result's place ends the run and calls its request
     * off ([endPickReplacedBy]): another result, new text being translated,
     * an edit, an error. A status does not: it stands over the result while
     * a capture is made, and a capture that is cancelled puts the same
     * result back ([restore]), which then still takes the landing. A run
     * that ends under a status with nothing put back lands nowhere.
     */
    fun retranslateWith(backend: TranslationBackend, on: TranslationResult, appCtx: Context) {
        if (!isOnShow(on)) return
        pickJob?.cancel()
        val run = PickRun(on, backend.displayName)
        _pickRun.value = run
        pickJob = viewModelScope.launch {
            try {
                val outcome = chosenTranslation(appCtx, backend, on)
                // A pick made meanwhile called this run off, and its service
                // can answer all the same: a reply already in hand comes back
                // through steps a cancellation does not interrupt (the
                // release of a switched-off on-device model). It would land
                // on the result both runs are for and turn the newer pick's
                // answer away, so only the run that is still the model's
                // lands or reports, as on the capture sheet.
                if (_pickRun.value !== run) return@launch
                // The request is over, so nothing is left to call off: the
                // landing below takes the result's place, which ends the
                // run as any replacement does.
                pickJob = null
                when (outcome) {
                    is ChosenServiceTranslation.Outcome.Translated -> landPick(on, outcome)
                    is ChosenServiceTranslation.Outcome.Failed ->
                        if (isOnShow(on)) _pickRun.value = PickRun(on, backend.displayName, outcome)
                }
            } finally {
                // Only the run that is still the model's is taken down: a
                // newer pick already put its own up, and a failure to tell
                // stands in this run's place.
                if (_pickRun.value === run) _pickRun.value = null
            }
        }
    }

    /** The page has said that [run] failed, which is the last of it. */
    internal fun pickFailureTold(run: PickRun) {
        if (_pickRun.value === run) _pickRun.value = null
    }

    /** End the picked service's run when [next], now on show, has taken
     *  its result's place: the request is called off, since its answer has
     *  nowhere to land and it would otherwise go on asking the service for
     *  a result nobody sees, and a failure not yet told is dropped, since
     *  it is about a result nobody sees. The run stays under a status, and
     *  under its own result put back. */
    private fun endPickReplacedBy(next: ResultState) {
        val run = _pickRun.value ?: return
        if (next is ResultState.Status || (next as? ResultState.Ready)?.result === run.result) return
        pickJob?.cancel()
        pickJob = null
        _pickRun.value = null
    }

    private fun landPick(on: TranslationResult, outcome: ChosenServiceTranslation.Outcome.Translated) {
        val cur = _result.value as? ResultState.Ready ?: return
        if (cur.result !== on) return
        show(ResultState.Ready(
            on.copy(
                translatedText = outcome.text,
                note = null,
                backendDisplayName = outcome.backendDisplayName,
                // A new translation derived from this result: nothing put
                // off is left to land over it (TranslationResult's rule).
                pendingTranslation = null,
            ),
            cur.onScreenBoxes?.let { boxes ->
                refillOneShotOverlayData(boxes.data, outcome.perUnit)?.let { boxes.copy(data = it) } ?: boxes
            },
        ))
        writeLastSentenceCache()
    }

    /**
     * Write [LastSentenceCache] from the Ready result, by the pipeline's
     * pairing rule ([WordLookupPipeline.writeSentenceCache]): the
     * translation half as soon as a non-blank translation is Ready, the
     * words half once the rows of the same text have settled.
     *
     * Called from both the rows-settle path ([WordLookupPipeline.onRowsSettled])
     * and the Ready transitions, so the two land in either order: rows that
     * outrun the translation write nothing until the Ready transition (no
     * Ready, no write, so the cache never holds a null
     * sentence/translation). A blank translation (a deferred result, or an
     * error-path updateTranslation("")) never writes either half; the
     * eventual real translation re-triggers this write.
     */
    private fun writeLastSentenceCache() {
        val ready = (_result.value as? ResultState.Ready)?.result ?: return
        lookups.writeSentenceCache(
            ready.originalText, ready.translatedText, ready.backendDisplayName, ready.screenText,
        )
    }

    /** Run the analysis tier for [text] ([WordLookupPipeline.start]):
     *  [wordLookups] goes Loading, then Analyzed; the rows follow only
     *  through [requestWordRows]. */
    fun startWordLookups(text: String, appCtx: Context) = lookups.start(text, appCtx)

    /** Build the rows of the current analysis
     *  ([WordLookupPipeline.requestRows]). Called by the Words card whenever
     *  it is visible and may need rows ([WordRowsBinder.onRowsWanted]);
     *  idempotent. On settle the sentence cache is written
     *  ([writeLastSentenceCache]). */
    fun requestWordRows(appCtx: Context) = lookups.requestRows(appCtx)

    /**
     * The sentence context an embedded word surface hands its Anki card:
     * every text field reads the VM first and [fallback] second, so a host
     * whose result hasn't settled yet (the results activity before its
     * pipeline lands, the lookup page before its Sentence tab was ever
     * opened, a result whose hidden Words card never requested its rows)
     * still supplies the launch-time sentence. The settled rows are
     * snapshotted ONCE so the legacy map, the surfaces and the enrichment
     * come from the same emission (a second read could straddle a fresh
     * emission, and the process-global cache rotates under live mode). A
     * fallback has no surfaces: null lets the one-tap helper await the
     * per-sentence cache, which is atomic. The pending rides the VM result
     * only: it is meaningful solely beside its own result's text. So is the
     * screen text the sentence was cut from, with [fallback]'s standing in
     * until there is a result (the same sentence, opened on it): a result's
     * is gone once its source is edited ([updateOriginalText]).
     *
     * The words' explanations are [fallback]'s (this model holds none: a
     * row's answer lives with its row, and is put into the context where
     * the row is opened), and they stand only beside the text they were
     * asked about ([explanationsAbout]): while the result's text is still
     * [fallback]'s they ride along, and once it is another, as after an
     * edit of the sentence, the context carries none.
     *
     * The Ask section's answer ([SentenceContext.asked]) is this model's
     * own while its page has a sentence on show, which is while [ask] is
     * bound to one (the page's render binds it, a placeholder still
     * waiting for its translation included, since a question can be asked
     * and answered over one): the finished answer the session holds now
     * ([AskSession.carried]), and nothing where it holds none, so an
     * answer the user put away here is not brought back from [fallback].
     * Only as an answer about this context's own text: the session's
     * sentence is the one on show, which can be another than [fallback]'s
     * while an edit of it is still being translated. With no sentence on
     * show, [fallback]'s stands in, as its sentence does.
     */
    fun sentenceContext(fallback: SentenceContext?): SentenceContext {
        val ready = _result.value as? ResultState.Ready
        val settledRows = (lookups.state.value as? WordLookupsState.Settled)?.rows
        val original = ready?.result?.originalText ?: fallback?.original
        val asking = ask.sentence
        return SentenceContext(
            original = original,
            translation = ready?.result?.translatedText ?: fallback?.translation,
            wordResults = settledRows?.toLegacyMap() ?: fallback?.wordResults,
            surfaceForms = settledRows?.toSurfaceMap() ?: fallback?.surfaceForms,
            wordEnrichment = settledRows?.toEnrichmentMap() ?: fallback?.wordEnrichment,
            pending = ready?.result?.pendingTranslation,
            explanations = fallback?.explanationsAbout(original).orEmpty(),
            screenText = if (ready != null) ready.result.screenText else fallback?.screenText,
            asked = if (asking != null) ask.carried()?.takeIf { asking.text == original } else fallback?.asked,
        )
    }
}

/** A run of [result] through a service the user picked for it, named
 *  [serviceName] ([TranslationResultViewModel.retranslateWith]). [result]
 *  is the object that was on show when it started; a page draws the run
 *  while that same object is on show.
 *
 *  [failure] is null while the service is being asked ([running]). A run
 *  that failed stays, holding what the service answered, until the page
 *  has said so ([TranslationResultViewModel.pickFailureTold]); one that
 *  translated is over the moment it lands. */
internal class PickRun(
    val result: TranslationResult,
    val serviceName: String,
    val failure: ChosenServiceTranslation.Outcome.Failed? = null,
) {
    /** The service is still being asked: the page shows the translation
     *  it has dimmed, under "Translating…", only then. */
    val running: Boolean get() = failure == null
}

/**
 * Paintable "show on screen" boxes for the current in-app result (the
 * dual-screen counterpart of the capture panel's header toggle): the one-shot
 * pipeline's overlay geometry plus the display the capture came from. Carried
 * ONLY by the one-shot capture collector's Translating (skeletons, filling in as
 * the translations arrive) / Ready (translated) writes, and kept, filled again,
 * by the two writes that give the same capture a translation: the deferred
 * completion ([TranslationResultViewModel.applyDeferredTranslation]) and a
 * service the user picked for it ([TranslationResultViewModel.retranslateWith]).
 * Every other write path defaults it to null, which is what makes "any new
 * content dismisses the on-screen boxes" enforceable in the fragment's single
 * render funnel instead of at N call sites.
 */
data class OnScreenBoxes(
    val data: OneShotOverlayData,
    val displayId: Int,
    /** The language the capture was read in, for the presentations built
     *  from its groups (the reading hint, the word lookups); null falls
     *  back to the source language setting. */
    val sourceLangId: com.playtranslate.language.SourceLangId? = null,
    /** The frame the capture read, for Definitions' cards (the sentence
     *  screenshot): its saved path and capture time, null and 0 until the
     *  result lands. */
    val screenshotPath: String? = null,
    val capturedAtMs: Long = 0L,
    /** The overlay mode this capture was asked for ahead of the remembered
     *  one (tap-to-lookup is a capture in Definitions); null reads the
     *  capture surface's setting. Never written to the setting. */
    val modeOverride: com.playtranslate.OverlayMode? = null,
    /** The capture these boxes are from, as it started on the game display
     *  ([com.playtranslate.OverlayUiController.beginAppCapture]): put up as
     *  it lands, they go up only while the game screen is still its own.
     *  Null for boxes the user asks to see (the page's Show on screen). */
    val captureId: Long? = null,
)

sealed class ResultState {
    object Idle : ResultState()
    /** Waiting / informational message; [showHint] toggles the
     *  "press X to start" hint line under the message. */
    data class Status(
        val message: String,
        val showHint: Boolean = false,
        /** OCR provenance + screenshot for the "no text detected" status, so the
         *  inline OCR-switch gear can re-OCR THAT exact capture. Both null for
         *  idle/error/searching/etc. (no gear). */
        val ocrProvenance: OcrProvenance? = null,
        val screenshotPath: String? = null,
        /** A line of the surface's own under the message, in place of the
         *  [showHint] one (the detached window's idle page says how the
         *  window is moved and where its actions are); null for none. */
        val hint: String? = null,
    ) : ResultState()
    /** Drag-sentence placeholder: original text is set, translation
     *  is in flight ("Translating..." in the UI). */
    data class Translating(
        val originalText: String,
        val segments: List<TextSegment>,
        /** OCR provenance when this placeholder came from a capture (drives the
         *  source "Scanned by …" row during translation); null for drag/sentence/edit. */
        val ocrProvenance: com.playtranslate.model.OcrProvenance? = null,
        /** The capture's boxes for the dual-screen "show on screen" toggle (see
         *  [OnScreenBoxes]): skeletons, filling in as the translations arrive
         *  ([TranslationResultViewModel.applyTranslatingBoxes]). Null for
         *  drag/sentence/edit placeholders. */
        val onScreenBoxes: OnScreenBoxes? = null,
    ) : ResultState()
    data class Ready(
        val result: TranslationResult,
        /** Translated boxes for the dual-screen "show on screen" toggle — see
         *  [OnScreenBoxes]. Null for every non-one-shot-capture source. */
        val onScreenBoxes: OnScreenBoxes? = null,
    ) : ResultState()
    /** Translation/capture error; fragment formats with
     *  [com.playtranslate.R.string.status_error]. */
    data class Error(val message: String) : ResultState()
}


/**
 * The result's word lookup, in two tiers with different costs and different
 * readers:
 *  - the ANALYSIS (tokenize + phrase detection, one engine call cached per
 *    text) runs for every result: the source text's tap spans need only it,
 *    and the tap-a-word lens resolves its own word on tap;
 *  - the dictionary ROWS (a parallel dictionary lookup per unique word, the
 *    machine-translation fallback tiers for a non-English target, the
 *    styled payload, then one Words cell per row with its deck query) are
 *    built only when the Words card asks for them
 *    ([TranslationResultViewModel.requestWordRows]). The card can be hidden
 *    (the user's eye, or live mode's auto-hide), and in dual-screen live mode
 *    a result lands on every panel emission, so paying the rows for a list
 *    nobody reads was most of the lookup's cost.
 *
 * One text moves Loading → [Analyzed] → (only if the rows are requested)
 * [Settled]. An analysis failure goes straight to an empty [Settled].
 */
sealed class WordLookupsState {
    object Idle : WordLookupsState()
    object Loading : WordLookupsState()
    /** The analysis settled and the rows were NOT built: the tap spans are
     *  derivable ([tokenSpans] + [phrases]; each span's reading is the
     *  token's own lookup hint ([TokenSpan.reading]), which the lens passes
     *  to its resolve as the reading hint; the rows' resolved readings
     *  replace it when [Settled] lands), the Words card is not. Same field
     *  semantics as the matching [Settled] fields. */
    data class Analyzed(
        val tokenSpans: List<TokenSpan>,
        val annotation: com.playtranslate.language.SentenceAnnotation,
        val phrases: List<com.playtranslate.language.PhraseOccurrence>,
    ) : WordLookupsState()
    /** Final lookup results. [tokenSpans] carries the tokenizer's
     *  per-occurrence info so the fragment can compute character
     *  ranges in the displayed text (which may have OCR newlines
     *  inserted) for furigana + word-tap popup positioning.
     *  [lookupToReading] maps both the lookupForm and the surface
     *  form to the resolved reading, so conjugated forms get furigana
     *  too. */
    data class Settled(
        val rows: List<RowState>,
        val tokenSpans: List<TokenSpan>,
        val lookupToReading: Map<String, String>,
        /** The analysis the rows were projected from; rides into hand-built
         *  one-tap WordsPayloads so isTrustedFor can prove freshness. */
        val annotation: com.playtranslate.language.SentenceAnnotation? = null,
        /** Detected multi-word expression occurrences — the fragment's span
         *  computation anchors single-letter phrase members' tap targets on
         *  these ([SourceWordLookup.computeTapSpans]). */
        val phrases: List<com.playtranslate.language.PhraseOccurrence> = emptyList(),
        /** The dictionary store's language key the rows were looked up
         *  under ([com.playtranslate.language.SourceLangId.yomitanConsumingLang]
         *  of the analysis's own snapshot). The Words card's document fetches
         *  each row's structured content with it, later and in pieces, so it
         *  must be the lookup's language and never a fresh read of the
         *  settings. Blank only on the empty results of a failed lookup. */
        val definitionLang: String = "",
        /** The text the rows are the words of, and the pair it was analysed
         *  under (the analysis's own snapshot, like [definitionLang]), as a
         *  question about one of those words takes them
         *  ([com.playtranslate.ask.WordInSentence]): what gives a Words row
         *  its explain button. It travels with the rows it belongs to, so a
         *  row can never be asked about under another text. Null where no
         *  rows settled (a failed lookup), and then no row has the button. */
        val sentence: com.playtranslate.ask.AskSentence? = null,
    ) : WordLookupsState()
}

/** Per-row data the fragment needs to render a word row + the
 *  embedded sheet needs to construct an Anki card. */
data class RowState(
    val displayWord: String,
    val reading: String,
    /** Flattened, newline-joined definition string. Kept for the Anki field
     *  builders consumed via [toLegacyMap]. */
    val meaning: String,
    /** Structured senses (pos + gloss) driving the word cell's numbered,
     *  POS-grouped definitions. */
    val senses: List<SenseDisplay>,
    /** The imported Yomitan groups BEHIND this row's flattened imported
     *  senses — the structured form the styled (WebView) renderer needs.
     *  Carried so a host that renders styled cells doesn't have to re-look-up
     *  the entry; the flat hosts ignore it. In-process only, like
     *  [WordDefinitionData.importedGroups]. */
    val importedGroups: List<ImportedSenseGroup> = emptyList(),
    val freqScore: Int,
    val isCommon: Boolean,
    val surface: String,
    /** Promoted part-of-speech for the word's Anki card (first sense's POS),
     *  so the cell can build the card without re-resolving the entry. */
    val ankiPos: String = "",
    /** Pitch-accent downstep variants for the displayed headword (empty
     *  when unknown); rides from HeadwordDisplay into the word cell. */
    val pitch: List<Int> = emptyList(),
    /** Per-dictionary frequency chips for the displayed headword; rides
     *  from HeadwordDisplay into the word cell like [pitch]. */
    val frequencies: List<FrequencyTag> = emptyList(),
    /** Distinct inflected forms this lemma appeared as in the source, each with
     *  its conjugation tags (e.g. 食べたい·Desiderative, 食べられない·Passive/Neg).
     *  Empty for uninflected words / non-Japanese sources. */
    val inflectedForms: List<InflectedForm> = emptyList(),
    /** Every reading of the entry in common-use order — the SAME source the word
     *  detail page uses ([DictionaryEntry.orderedReadingRows]) — with the
     *  occurrence reading flagged bolded. The cell lists these below the title
     *  when there's more than one or the inline reading won't fit. Empty for
     *  non-JA / no-reading rows. */
    val readingRows: List<ReadingRow> = emptyList(),
    /** The dictionary form the row was resolved under, which the word-detail
     *  page must resolve with ([WordDetailBinder.Args.lookupForm]). It can
     *  differ from [displayWord]: a usually-kana entry resolved under its
     *  kanji form and seen in kana displays as the kana. The default is for
     *  rows built without one. */
    val lookupForm: String = displayWord,
    /** The reading that narrowed [lookupForm]'s lookup, null when none
     *  ([WordDetailBinder.Args.lookupReading]). */
    val lookupReading: String? = null,
)

/** Convert the row list into the legacy `Map<String, Triple<...>>`
 *  shape that [WordDetailBottomSheet] / [WordAnkiReviewSheet]
 *  consume for Anki field building. */
fun List<RowState>.toLegacyMap(): Map<String, Triple<String, String, Int>> =
    associate { it.displayWord to Triple(it.reading, it.meaning, it.freqScore) }

/** A freshly rendered words list's order: visible words first, hidden words
 *  after, each group in lookup order (stable sort). Applied only when a list
 *  is rendered anew; a hide/show toggle re-stubs its cell in place and never
 *  moves it. The same instance when nothing in the list is hidden. */
fun List<RowState>.hiddenLast(hidden: Set<String>): List<RowState> =
    if (hidden.isEmpty() || none { it.displayWord in hidden }) this
    else sortedBy { it.displayWord in hidden }

/** Surface-form map paired with [toLegacyMap]. Both extensions read
 *  the same in-memory [RowState] list, so callers that snapshot both
 *  in a single pass keep word→surface alignment intact — important
 *  for one-tap card sends, which can't rely on reading
 *  `LastSentenceCache.surfaceForms` separately (the cache is
 *  process-global and may have rotated to a different sentence by
 *  the time a downstream consumer reads it). */
fun List<RowState>.toSurfaceMap(): Map<String, String> =
    associate { it.displayWord to it.surface }

/** Pitch + per-dictionary frequencies map paired with [toLegacyMap] /
 *  [toSurfaceMap] (same atomic-snapshot rationale — read together, not via the
 *  process-global cache, to keep word→data aligned). Feeds the sentence-card
 *  pitch/frequency Anki fields via [WordEnrichment]. */
fun List<RowState>.toEnrichmentMap(): Map<String, WordEnrichment> =
    associate {
        it.displayWord to WordEnrichment(it.pitch, it.frequencies, it.isCommon, it.senses)
    }

/** The sole resolved word when [sourceText] is exactly one token
 *  (whitespace-insensitive), else null. Drives the single-word Anki
 *  shortcut: a one-word result opens the word card directly instead of
 *  the sentence sheet. Compares the row's [RowState.surface] (the form
 *  as it appeared in the text) rather than [RowState.displayWord], so a
 *  lone inflected word (surface 使わない / lemma 使う) still matches while a
 *  word + particle (猫 in 猫は) or a repeat (猫 in 猫猫) does not. */
fun WordLookupsState.Settled.singleWordRow(sourceText: String): RowState? {
    val row = rows.singleOrNull() ?: return null
    if (row.surface.isBlank()) return null
    fun bare(s: String) = s.filterNot(Char::isWhitespace)
    return row.takeIf { bare(it.surface) == bare(sourceText) }
}
