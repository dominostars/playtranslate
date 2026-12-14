package com.playtranslate.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Point
import android.graphics.Rect
import android.view.WindowManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.TypedValue
import com.playtranslate.CaptureService
import com.playtranslate.R
import com.playtranslate.ask.WordInSentence
import com.playtranslate.displaySizePx
import com.playtranslate.DisplayGeometry
import com.playtranslate.displayGeometryOf
import com.playtranslate.MainActivity
import com.playtranslate.OcrManager
import com.playtranslate.overlay.OverlayHost
import com.playtranslate.Prefs
import com.playtranslate.translation.ChineseScriptConverter
import com.playtranslate.translation.SentenceScreenText
import com.playtranslate.language.DefinitionResolver
import com.playtranslate.language.DefinitionResult
import com.playtranslate.language.InflectedForm
import com.playtranslate.language.InflectionTag
import com.playtranslate.language.inflection.InflectionParadigms
import com.playtranslate.language.OfflineFallbackTranslators
import com.playtranslate.language.SourceLanguageEngine
import com.playtranslate.language.SourceLanguageEngines
import com.playtranslate.language.memberWordsFor
import com.playtranslate.language.TargetGlossDatabaseProvider
import com.playtranslate.model.DictionaryEntry
import com.playtranslate.model.DictionaryResponse
import com.playtranslate.model.FrequencyTag
import com.playtranslate.yomitan.YomitanDataStore
import com.playtranslate.model.headwordDisplay
import com.playtranslate.model.selectHeadword
import kotlinx.coroutines.*
import kotlin.coroutines.coroutineContext
import kotlin.math.abs

/**
 * Manages the drag-to-lookup workflow:
 * 1. On drag start: screenshot the full screen, read its lines through the reader
 *    seam ([readDragLines]: PlayTranslate Cloud or the device), cache line positions
 * 2. On hold-still: hit-test finger against cached lines, tokenize, dictionary lookup
 * 3. Show/dismiss the WordLookupPopup
 *
 * The screenshot is taken once (when the icon switches to ring mode), not repeatedly.
 * Finger position is checked against cached OCR bounding boxes — essentially free.
 */
class DragLookupController(
    private val context: Context,
    private val displayId: Int,
    private val popup: WordLookupPopup,
    private val magnifier: MagnifierLens,
    private val overlayHost: OverlayHost,
    /** In-activity hosts (the camera snapshot's frozen-frame lookup) route
     *  TTS alerts through activity surfaces — the overlay-window default
     *  needs a permission an activity flow may not hold. Null = the
     *  over-game default. */
    private val ttsAlertTarget: TtsAlertTarget? = null,
    /** How the lens's open/Anki actions reach the floating workspace (see
     *  [SourceLensActions]): a fresh workspace over the game by default;
     *  [WorkspaceRoute.None] keeps in-activity hosts (the camera's
     *  frozen-frame lookup) on their Activity routing. */
    private val route: WorkspaceRoute = WorkspaceRoute.OpenNew(displayId),
) {
    /** Fires once per drag, on the main thread, when no popup will surface
     *  from this drag (release with no OCR / no hit / async lookup miss) or
     *  when an existing popup is dismissed post-drag. The service uses this
     *  to restore the region indicator + resume live mode. The release path
     *  that launches a lookup defers the signal — popup.onDismiss fires it
     *  later when the user closes the popup. */
    var onSettled: (() -> Unit)? = null

    /** An action of the lens is closing it to put a page or an Activity in
     *  front of the user (true), and has returned (false):
     *  [SourceLensActions]' bracket. [onSettled] fires inside it, the lens
     *  going first, and [onLaunched] after that when something was put up.
     *  For an owner whose presentation ends with its card
     *  ([WordLookupSession]); the drag flow sets neither, its lens being
     *  the whole surface. */
    var onLaunching: ((Boolean) -> Unit)? = null

    /** What an action of the lens put in front of the user
     *  ([SourceLensActions.LaunchKind]). A held one-tap's editor, opened
     *  late for a card type that needs mapping, reports here outside
     *  [onLaunching]'s bracket. */
    var onLaunched: ((SourceLensActions.LaunchKind) -> Unit)? = null

    /** Fires when the lens comes up at the finger after the drag's clean
     *  screenshot ([revealLensAfterCapture]), with the finger's screen
     *  position. The floating icon brings its own drag visuals up on this
     *  (window to the finger, ring), never earlier: see
     *  [FloatingOverlayIcon.dragVisualsRevealed]. Null for hosts without an
     *  icon (the camera's frozen-frame lookup). */
    var onLensRevealed: ((rawX: Float, rawY: Float) -> Unit)? = null

    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(
        Dispatchers.Main + SupervisorJob() +
            CoroutineExceptionHandler { _, e -> Log.e(TAG, "Uncaught", e) }
    )
    private val ocrManager get() = com.playtranslate.OcrManager.instance

    /** Cached OCR lines from the initial screenshot. */
    private var ocrLines: List<OcrManager.OcrLine>? = null
    private var ocrJob: Job? = null
    private var lookupJob: Job? = null
    /** Wires the lens's rows' Speak buttons to the TTS engine. Created in [init]. */
    private var speech: LensSpeech? = null
    private var lastWord: String? = null
    /** The text [lastWord] was dragged on (the matched token's surface),
     *  handed to the detail page for its conjugation line. */
    private var lastSurface: String? = null
    /** The key [lastWord] was resolved under ([PopupData.lookupForm]), which
     *  the detail page resolves with. */
    private var lastLookupForm: String? = null
    /** The reading that narrowed [lastLookupForm]'s lookup, null when none. */
    private var lastLookupReading: String? = null
    /** Current dictionary entry shown in the popup. */
    private var currentEntry: DictionaryEntry? = null
    /** Every entry the release lookup resolved (POS-split packs return
     *  several) — the Anki card's pack senses span all of them, like the
     *  popup's sense rows. */
    private var currentEntries: List<DictionaryEntry> = emptyList()
    /** Reading shown in the lens for [lastWord] — the occurrence reading
     *  (明日 → あす), stored so its row's Speak button pronounces what's displayed
     *  rather than re-deriving the entry's primary headword reading (あした). */
    private var lastReading: String? = null
    /** Path to the screenshot captured at drag start. */
    private var screenshotPath: String? = null
    /** When the drag's frame was captured (epoch ms) — the game-audio ring
     *  anchor for Anki launches from this lens: the text (and its voice
     *  line's neighborhood) was on screen at this moment, however long the
     *  user then dwells in the lens/detail before adding a card. Set with
     *  [screenshotPath] and, like it, deliberately not cleared on lens
     *  dismissal — each new drag overwrites it. */
    private var dragCapturedAtMs: Long? = null
    /** The sentence the lens is on, as [resolveToken] cut it, with the
     *  screen text around it ([SentenceScreenText.around]). One value, so
     *  that what a card or a Sentence page is handed as the sentence's
     *  screen text is never another cut's. */
    private class CutSentence(val text: String, val screenText: String?)
    private var currentSentence: CutSentence? = null
    private var lastSentSentence: String? = null
    private var wordLookupJob: Job? = null

    /** The related units' popup data for the current lens, as the release
     *  lookup resolved them ([LookupResolution.secondaries]: the containing
     *  multi-word expression on Latin scripts, or a fused expression's
     *  member words and the word's alternative entries on JA), driving the
     *  split secondary sections' open actions by index. Overwritten by
     *  every release lookup (empty when the released word has no resolved
     *  related units) and by a finished [loadSecondaries], which places
     *  the sections it resolved in section order. */
    private var currentSecondaryPopups: List<PopupData> = emptyList()

    // The sticky lens's body state, read by [publishCurrent]: set by the
    // release lookup in [onDragEnd], updated by [loadSecondaries], cleared
    // by [clearSecondaryLoad] on a new drag, a dismiss and the lens's own
    // dismissal.
    /** The resolution the sticky lens shows; [loadSecondaries] replaces it
     *  with the filled one. */
    private var currentResolution: LookupResolution? = null
    /** True while [loadSecondaries] resolves the pending sections. */
    private var secondaryLoading = false
    private var secondaryLoadJob: Job? = null

    /** Where this lens's alerts show (a row's Speak with no engine, its
     *  explain button with no AI model): the host's own surface when it
     *  gave one (an activity's), else an overlay over the game. */
    private val alertTarget: TtsAlertTarget =
        ttsAlertTarget ?: TtsAlertTarget.Overlay(magnifier.rawCtx, overlayHost, magnifier.wm, displayId)

    /** Open-detail + Anki button actions, shared with the capture overlay. Reads
     *  this controller's live word/entry/sentence/screenshot at tap time. */
    private val lensActions = SourceLensActions(
        context, displayId, magnifier,
        onLaunchedActivity = { onLaunched?.invoke(it) },
        onLaunching = { onLaunching?.invoke(it) },
        route = route,
        // The drag flow's detail is the Sentence/word lookup page: over the
        // game, nothing else shows the sentence the word came from (the
        // capture sheet's lens keeps the word page alone — its sheet already
        // does).
        detailPage = { WorkspaceLookupPage(it) },
        // Secondary-section drill-in: same open-sentence route with the
        // related unit as the word context. An out-of-range index (stale
        // lens) is a no-op.
        currentSecondary = { i ->
            currentSecondaryPopups.getOrNull(i)?.let { p ->
                val cut = currentSentence
                LensActionContext(
                    p.word, p.reading, p.surface, p.entry,
                    sentence = cut?.text,
                    sentenceScreenText = cut?.screenText,
                    screenshotPath = screenshotPath,
                    audioAnchorMs = dragCapturedAtMs,
                    entries = p.entries,
                    lookupForm = p.lookupForm,
                    lookupReading = p.lookupReading,
                )
            }
        },
    ) {
        val cut = currentSentence
        LensActionContext(
            lastWord, lastReading, lastSurface, currentEntry,
            sentence = cut?.text,
            sentenceScreenText = cut?.screenText,
            screenshotPath = screenshotPath,
            audioAnchorMs = dragCapturedAtMs,
            entries = currentEntries,
            lookupForm = lastLookupForm,
            lookupReading = lastLookupReading,
        )
    }

    /** Screenshot bitmap captured at drag start, kept alive for the magnifier
     *  through the entire drag. Recycled on drag end (or when superseded by a
     *  new drag). Originally [captureAndOcr] recycled it inline in a `finally`
     *  block; the magnifier needs it to outlive OCR. */
    private var dragBitmap: Bitmap? = null
    /** True between [onDragStart] and [onDragEnd]/[cancelDrag]. The
     *  popup-dismiss handler reads this to distinguish a dismissal triggered
     *  by a new drag starting (skip onSettled — drag2 wants the paused state)
     *  from a normal post-drag dismissal (fire onSettled). */
    private var dragInProgress = false
    /** The display geometry the session was started against: its
     *  screenshot, its OCR lines and the finger coordinates they are
     *  hit-tested with all belong to that layout, and the lens window is
     *  built for that size. Recorded at the drag's start, compared on a
     *  display change ([onDisplayChanged]) and by the capture against the
     *  display as it is when the frame returns, cleared when the session
     *  ends ([lensDismissed] with no drag under way; a lens lost mid-drag
     *  is not the session's end). The capture panel keeps the same record
     *  ([OverlayUiController.dismissCaptureResultPanelIfReconfigured]). */
    private var sessionGeometry: DisplayGeometry? = null
    /** Most recent finger position seen by [onDragMove]. The release point
     *  is read from these in [onDragEnd] for the lift-time lookup. */
    private var lastX = 0f
    private var lastY = 0f
    /** Capture-before-reveal gate. False until the drag's clean screenshot
     *  has been taken; [onDragStart]/[onDragMove] keep the lens off-screen
     *  while it's false so the lens can't appear in the captured frame.
     *  [revealLensAfterCapture] flips it true and brings the lens up once
     *  the capture returns. Reset on every drag-end path. */
    private var lensRevealed = false

    /** Cached per-line token info for the magnifier label readout. We store
     *  the visible surface (hit-testing AND the label text: the pill shows
     *  what is under the finger, exactly as OCR read it), the dictionary
     *  form (lookup identity only; it replaces the label once the
     *  definitions land), the reading (the occurrence reading, shown above
     *  the surface only when it adds information), and the token's
     *  character offset within the line text — the offset disambiguates
     *  duplicate surfaces in the same line, which can resolve to different
     *  lemmas in context. Filled on the OCR coroutine after recognition
     *  completes because [engine.tokenize] is suspend; per-frame label
     *  detection then reads this map synchronously. Built by
     *  [labelTokenFrom]. */
    internal data class LabelToken(
        val surface: String,
        val lookupForm: String,
        val reading: String?,
        val charOffset: Int,
    )
    /** A line + the LabelToken under the finger, returned from
     *  [detectLabelTokenAt]. The (line.text, token.charOffset) pair is the
     *  identity used by the dwell logic to detect "different word, same
     *  position" cases and to key cached lookup results. */
    private data class TokenHit(val line: OcrManager.OcrLine, val token: LabelToken)
    /** Result of [detectWordAt]. */
    private data class WordReadout(val word: String, val reading: String?)
    /** Cache key for the dwell-triggered lookup result so a release at the
     *  same word can reuse it instead of re-running tokenize + dictionary. */
    private data class DwellKey(val lineText: String, val charOffset: Int)
    private var lineTokensCache: Map<String, List<LabelToken>>? = null

    // Dwell-preview state. Drives the 1-second hold timer that fires
    // [runDwellLookup] when the finger is still over a word, plus the
    // cached result so [onDragEnd] can transition to the sticky lens
    // without re-running the lookup.
    private val dwellRunnable = Runnable { runDwellLookup() }
    private var dwellAnchorX = 0f
    private var dwellAnchorY = 0f
    private var dwellAnchorToken: TokenHit? = null
    private var dwellScheduled = false
    private var dwellLookupJob: Job? = null
    private var dwellResult: Pair<DwellKey, LookupResolution>? = null
    private val dwellTolerancePx = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        DWELL_TOLERANCE_DP,
        popup.ctx.resources.displayMetrics,
    )

    init {
        // Lens absorbs the popup's role in the drag flow (see plan
        // "Lens-Replaces-Popup"). The popup constructor parameter stays
        // for non-drag consumers (TranslationResultFragment) and as a
        // context fallback below; drag-flow callbacks live on the lens.
        // The lens's open-detail tap + its rows' Anki buttons are wired by
        // [lensActions] (shared with the capture overlay).
        // A row's Speak button pronounces that row's headword: the
        // looked-up word's, or a related unit's by its index.
        speech = LensSpeech(magnifier, alertTarget) { secondary ->
            val lang = Prefs(popup.ctx).sourceLangId
            if (secondary == null) {
                // Speak the displayed kana reading (JA) so audio matches the
                // lens — the resolved occurrence reading, not the primary.
                lastWord?.let { word -> SpeakRequest(word, lang, reading = lastReading) }
            } else {
                currentSecondaryPopups.getOrNull(secondary)?.let { SpeakRequest(it.word, lang, reading = it.reading) }
            }
        }
        // Lens dismissal post-drag fires [onSettled] so the service can
        // restore region indicator + live mode. If a new drag starts and
        // tears down a sticky lens, dragInProgress is true at that moment
        // and onSettled is suppressed — the new drag will fire its own
        // settle when its lens is eventually dismissed.
        magnifier.onDismiss = { lensDismissed() }
        // The "Load more (n)" row under the sticky lens's sections.
        magnifier.onLoadMoreTap = { loadSecondaries() }
        // A row's explain button with no AI model set up. No Ask section
        // stands behind this lens, so the alert is raised here, where the
        // lens's other alerts show; the lens has dismissed itself first.
        magnifier.onExplainNeedsModel = { showAskNeedsLlm(alertTarget) }
    }

    /** True when the lens is in sticky-definitions mode (drag has ended,
     *  user is reading the result). Callers use this to decide whether
     *  game-input or live-mode toggles should dismiss it first. Property
     *  name kept as `isPopupShowing` for compat with callers wired during
     *  the popup-era; semantically it now means "is the drag-flow lookup
     *  surface attached and interactive". Reads directly from the lens —
     *  the lens is the single source of truth for its own mode. */
    val isPopupShowing: Boolean get() = magnifier.isInteractive

    /** Whether the sticky lens holds window focus for controller navigation —
     *  see [MagnifierLens.isConsumingController]. */
    val isPopupConsumingController: Boolean get() = magnifier.isConsumingController

    companion object {
        private const val TAG = "DragLookup"
        /** The drag's screenshot in the screenshots cache
         *  ([LookupCapture.saveScreenshot]). */
        private const val DRAG_SCREENSHOT_FILE = "drag.jpg"
        /** Hold time before dwell triggers definitions. */
        private const val DWELL_MS = 1000L
        /** Movement (px equivalent of dp) tolerance during dwell — finger
         *  jitter under this threshold doesn't reset the timer or revert
         *  the lens from DEFINITIONS back to ZOOM. */
        private const val DWELL_TOLERANCE_DP = 8f
        /** Machine-translated label rendered above the senses, mirroring
         *  the popup's same-named warning. */
        private const val MACHINE_TRANSLATED_LABEL = "⚠ Machine translated"
        /** True if [s] contains any CJK ideograph (kanji / hanzi). Used as
         *  the gate for whether a reading is worth showing — for fully
         *  kana / hangul / Latin words a phonetic readout is redundant.
         *  The popup's dict-headword path rarely hits this case because
         *  JMdict stores written/reading consistently, but kuromoji's
         *  tokenize output can return a katakana reading for a hiragana
         *  word (or vice versa), which would otherwise show up as a
         *  redundant furigana in the lens. */
        private fun hasKanji(s: String): Boolean = s.any { c ->
            val code = c.code
            code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF
        }

        /** True when [reading] adds information beyond [word] — non-blank,
         *  not redundant, and the word actually contains kanji that the
         *  reading clarifies. Mirrors the popup's intent (`reading != word`
         *  on the TextView side) and the cache's hasKanji gate so both
         *  paths converge on the same display rule. */
        internal fun readingAddsInfo(word: String, reading: String): Boolean =
            reading.isNotBlank() && reading != word && hasKanji(word)

        /** The drag label for one annotated span, or null when the span is
         *  not a content word (no lemma and no resolved word) or carries no
         *  offset (lexical-tier spans).
         *
         *  The LABEL is the span's SURFACE — the text as OCR read it — with
         *  the occurrence reading beneath when [readingAddsInfo] says it
         *  helps. It is deliberately NOT the dictionary form the annotation
         *  resolved: that form is canonical JMdict spelling with no kana
         *  collapse (the annotation resolves through the senses-less
         *  readings-only path, so it cannot know a word is usually kana),
         *  and labelling with it showed 其れとも for an on-screen それとも
         *  until the definitions replaced the pill (Thor, 2026-09-02). The
         *  surface is what the user is pointing at, is already in hand, and
         *  costs nothing; the dictionary form still rides along as
         *  [LabelToken.lookupForm] for lookup identity and takes over the
         *  pill when the definitions land. A kana surface therefore labels
         *  as kana with no reading line, and an inflected kanji surface
         *  (食べていた) labels as written with its own reading (たべていた),
         *  flipping to the lemma (食べる) on release — the same flip the
         *  pill already made for readings. Non-JA languages follow: a Latin
         *  surface previews inflected; ZH surface and lemma coincide. */
        internal fun labelTokenFrom(span: com.playtranslate.language.AnnotatedSpan): LabelToken? {
            if (span.start < 0) return null
            val form = span.word ?: span.lookupForm ?: return null
            return LabelToken(
                surface = span.surface,
                lookupForm = form,
                reading = span.reading?.takeIf { readingAddsInfo(span.surface, it) },
                charOffset = span.start,
            )
        }

        /** Expansion around the line bounds for hit-testing (3 tiers, tight
         *  to looser). Sized for the crosshair-magnifier feedback loop —
         *  the user sees exactly where the finger is via the lens, so we
         *  only need a tiny amount of slack for ML Kit bounds being snug
         *  to the glyphs and for finger jitter. The previous values were
         *  ~5× larger and tuned for blind dragging without visual feedback. */
        private const val HIT_EXPAND_X_PX_1 = 16
        private const val HIT_EXPAND_Y_PX_1 = 6
        private const val HIT_EXPAND_X_PX_2 = 40
        private const val HIT_EXPAND_Y_PX_2 = 16
        private const val HIT_EXPAND_X_PX_3 = 80
        private const val HIT_EXPAND_Y_PX_3 = 30

        /** Sentence-ending punctuation for extracting sentences from group text. */
        private val SENTENCE_END_PUNCTUATION = setOf(
            '.', '!', '?', '\u2026',   // Latin / general (… = \u2026)
            '\u3002', '\uFF01', '\uFF1F' // 。！？ CJK fullwidth
        )

        /**
         * Finds the token at [fingerX] in [lineText]. Uses [symbols] (per-
         * character bounds from ML Kit) when available — correct for non-
         * monospaced fonts like Latin. Falls back to `fallbackLineLeft +
         * idx * fallbackCharWidth` math when symbols are absent or
         * misaligned with [lineText], preserving the pre-Phase-3 CJK path.
         *
         * Preference order:
         *  1. Symbol-aware precise hit — finger within [left, right] of a token
         *  2. charWidth fallback precise hit
         *  3. Nearest-center (covers gaps between tokens)
         *
         * `internal` so the unit test in `FindClosestTokenTest` can exercise
         * it without needing an instance of the enclosing class.
         */
        /**
         * Finds the token closest to the finger position along the text flow axis.
         *
         * @param fingerPos The finger coordinate along the text flow axis:
         *   X for horizontal text, Y for vertical text.
         * @param vertical When true, token extents come from symbol top/bottom
         *   and fallback uses character height instead of width.
         */
        /** Finger position along a SLANTED line's baseline (u, measured from
         *  the AABB center; clockwise-positive y-down rotation). Pairs with
         *  [uSpaceSymbols] so extents and finger share one axis. */
        internal fun flowU(line: OcrManager.OcrLine, x: Int, y: Int): Float {
            val rad = Math.toRadians(line.angleDeg.toDouble())
            val c = kotlin.math.cos(rad).toFloat()
            val s = kotlin.math.sin(rad).toFloat()
            val dx = x - line.bounds.exactCenterX()
            val dy = y - line.bounds.exactCenterY()
            return dx * c + dy * s
        }

        /** A slanted line's symbols mapped onto its baseline axis: each cell
         *  (an upright rect riding the baseline) becomes a u-extent about its
         *  center's projection, so [findClosestToken] runs its horizontal math
         *  unchanged with u-space inputs. */
        internal fun uSpaceSymbols(line: OcrManager.OcrLine): List<OcrManager.SymbolBox> =
            line.symbols.map { s ->
                val u = flowU(line, s.bounds.centerX(), s.bounds.centerY())
                val half = s.bounds.width() / 2f
                s.copy(bounds = Rect((u - half).toInt(), 0, (u + half).toInt(), s.bounds.height()))
            }

        internal fun findClosestToken(
            lineText: String,
            tokens: List<String>,
            fingerPos: Int,
            symbols: List<OcrManager.SymbolBox>,
            fallbackLineStart: Int,
            fallbackCharExtent: Float,
            vertical: Boolean = false,
        ): Pair<String, Int>? = closestPlacedToken(
            positionTokens(lineText, tokens, symbols, fallbackLineStart, fallbackCharExtent, vertical),
            fingerPos,
        )?.let { it.surface to it.charOffset }

        /** One token of a line placed along the line's flow axis: its
         *  [surface], its [charOffset] in the line text, its index in the
         *  token list it was placed from ([tokenIndex]), and its extent
         *  [start]..[end] on that axis ([positionTokens]). */
        internal data class PlacedToken(
            val surface: String,
            val charOffset: Int,
            val tokenIndex: Int,
            val start: Float,
            val end: Float,
        )

        /** Where each of [tokens] (surfaces, in line order) sits along the
         *  line's flow axis: found by `indexOf` from the end of the token
         *  placed before it, its extent taken from the [symbols] in its
         *  offset range when there are any, else from [fallbackLineStart] +
         *  offset × [fallbackCharExtent]. A token not found in [lineText] is
         *  skipped. The one placement the drag's finger match
         *  ([findClosestToken]) and a capture's Definitions boxes
         *  ([TapLookupGeometry.wordBoxes]) read, so a box drawn for a token
         *  is the extent a finger is matched against. */
        internal fun positionTokens(
            lineText: String,
            tokens: List<String>,
            symbols: List<OcrManager.SymbolBox>,
            fallbackLineStart: Int,
            fallbackCharExtent: Float,
            vertical: Boolean = false,
        ): List<PlacedToken> {
            val placed = mutableListOf<PlacedToken>()
            var pos = 0
            for ((tokenIndex, token) in tokens.withIndex()) {
                val idx = lineText.indexOf(token, pos)
                if (idx < 0) continue
                val endIdx = idx + token.length
                val tokenSymbols = symbols.filter { it.charOffset in idx until endIdx }
                val start: Float
                val end: Float
                if (tokenSymbols.isNotEmpty()) {
                    if (vertical) {
                        start = tokenSymbols.minOf { it.bounds.top }.toFloat()
                        end = tokenSymbols.maxOf { it.bounds.bottom }.toFloat()
                    } else {
                        start = tokenSymbols.minOf { it.bounds.left }.toFloat()
                        end = tokenSymbols.maxOf { it.bounds.right }.toFloat()
                    }
                } else {
                    start = fallbackLineStart + idx * fallbackCharExtent
                    end = fallbackLineStart + endIdx * fallbackCharExtent
                }
                placed += PlacedToken(token, idx, tokenIndex, start, end)
                pos = endIdx
            }
            return placed
        }

        /** The placed token whose extent contains [fingerPos], else the one
         *  whose centre is nearest; null when [placed] is empty. */
        internal fun closestPlacedToken(placed: List<PlacedToken>, fingerPos: Int): PlacedToken? {
            // Prefer exact hit (finger within token span).
            placed.firstOrNull { fingerPos >= it.start && fingerPos <= it.end }?.let { return it }
            // Fallback: nearest center.
            return placed.minByOrNull {
                val center = (it.start + it.end) / 2f
                abs(fingerPos - center)
            }
        }

        /** [tokens] (surfaces, in line order) placed on [line]'s own flow
         *  axis ([positionTokens]): x for an upright horizontal line, y for a
         *  vertical one, the baseline u (centre-anchored, [flowU]) for a
         *  slanted one, whose symbols ride that axis ([uSpaceSymbols]). The
         *  char-extent fallback divides the line's extent on that axis by its
         *  length. Empty for an empty line. */
        internal fun placeTokensOnLine(line: OcrManager.OcrLine, tokens: List<String>): List<PlacedToken> {
            val lineText = line.text
            if (lineText.isEmpty()) return emptyList()
            val isVertical = line.orientation == com.playtranslate.language.TextOrientation.VERTICAL
            val rotated = line.angleDeg != 0f
            val lineExtent = when {
                rotated -> line.orientedWidth
                isVertical -> line.bounds.height().toFloat()
                else -> line.bounds.width().toFloat()
            }
            return positionTokens(
                lineText = lineText,
                tokens = tokens,
                symbols = if (rotated) uSpaceSymbols(line) else line.symbols,
                fallbackLineStart = when {
                    rotated -> Math.round(-line.orientedWidth / 2f)
                    isVertical -> line.bounds.top
                    else -> line.bounds.left
                },
                fallbackCharExtent = lineExtent / lineText.length,
                vertical = isVertical,
            )
        }

        /** The screen point ([x], [y]) on [line]'s flow axis, the space
         *  [placeTokensOnLine] places tokens in. */
        internal fun flowPosition(line: OcrManager.OcrLine, x: Int, y: Int): Int = when {
            line.angleDeg != 0f -> Math.round(flowU(line, x, y))
            line.orientation == com.playtranslate.language.TextOrientation.VERTICAL -> y
            else -> x
        }
    }

    private fun queryScreenSize(): Point = popup.ctx.displaySizePx()

    // ── Public API (called from FloatingOverlayIcon callbacks) ───────────

    /**
     * Called once when the icon transitions to drag mode. Takes a screenshot
     * and runs full-screen OCR. If [existingScreenshotPath] is provided
     * (e.g. from a hold-to-preview capture), OCR runs on that file instead
     * of taking a new screenshot — avoids OS rate-limit failures.
     *
     * No popup surfaces during the drag — only the magnifier is live. The
     * popup is committed at release ([onDragEnd]).
     */
    fun onDragStart(existingScreenshotPath: String? = null) {
        // A drag is a lookup under way: load the lens's definitions page
        // while the user moves toward a word, so the first definition does
        // not wait for it.
        magnifier.prepareDefinitions()
        // Tear down everything left over from the previous drag. Previous
        // drag's lift-time lookupJob may still be in flight; cancel it so it
        // doesn't transition the lens after this drag has started. Hand the
        // previous drag's bitmap off to its (now-cancelled) OCR job —
        // Job.cancel() is cooperative and ML Kit text recognition is non-
        // cancellable at the native layer, so the worker keeps the bitmap
        // alive until it returns; handOffDragBitmap waits via
        // invokeOnCompletion.
        handOffDragBitmap()
        ocrJob?.cancel()
        lookupJob?.cancel()
        clearSecondaryLoad()
        handler.removeCallbacks(dwellRunnable)
        dwellLookupJob?.cancel()
        dwellScheduled = false
        dwellResult = null
        dwellAnchorToken = null
        // dragInProgress=true BEFORE any lens mutation that could fire
        // onDismiss — the suppression check in the onDismiss handler
        // depends on it.
        dragInProgress = true
        sessionGeometry = context.displayGeometryOf(displayId)
        // A sticky lens from the previous drag carries focusable+touchable
        // flags + populated definitions panel + outside-touch listener —
        // none of which are correct for a fresh ZOOM-mode drag. Reset the
        // existing window in place rather than dismiss + re-add: the
        // dismiss + addOverlayWindow cycle races with in-flight clean
        // captures (the new window lands at alpha=1 after
        // prepareForCleanCapture's snapshot, then takeScreenshot picks
        // it up before restoreAfterCapture runs). resetToZoom mutates
        // the same registered handle, so its alpha state under capture
        // stays consistent.
        magnifier.resetToZoom()
        // Capture-before-reveal: keep the lens off-screen until the clean
        // screenshot has been taken — [revealLensAfterCapture] brings it up
        // once requestClean returns. The old code showed the lens here and
        // relied on the capture pipeline blanking every overlay during the
        // grab, but on the MediaProjection backend the mirror frame can lag
        // that blank, so the lens — even its blank placeholder — landed in
        // the screenshot and masked the very text under the finger. hide()
        // also takes down any sticky lens left from the previous drag so it
        // isn't in the frame either. The floating icon follows the same rule
        // (FloatingOverlayIcon.dragVisualsRevealed): it paints nothing and
        // commits no layout until onLensRevealed, so no window of ours
        // produces a visible commit between the capture's freshness anchor
        // and its grab.
        lensRevealed = false
        magnifier.hide()
        ocrLines = null
        lastSentSentence = null
        lineTokensCache = null
        val thisJob = scope.launch {
            try {
                if (existingScreenshotPath != null) {
                    ocrFromFile(existingScreenshotPath)
                } else {
                    captureAndOcr()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "OCR failed", e)
            }
        }
        ocrJob = thisJob
        // Safety net for paths that don't reach the inline clear in
        // [ocrFromFile] / [captureAndOcr]: bitmap-null / lines-null
        // early returns, exceptions, and cancellation. On success the
        // inline clear has already fired and this is a no-op (the
        // setPillLoading guard makes it idempotent). invokeOnCompletion
        // fires on an arbitrary thread; post to main. The identity
        // guard protects against a stale cancelled job's late completion
        // clearing the new drag's spinner — ML Kit text recognition is
        // non-cancellable at the native layer, so a previous-drag job
        // can complete after the next onDragStart has armed its spinner.
        thisJob.invokeOnCompletion {
            handler.post {
                if (ocrJob === thisJob) magnifier.setPillLoading(false)
            }
        }
    }

    /**
     * Drag start for a PRE-CAPTURED scene (the camera's frozen snapshot):
     * the caller supplies the screen-space bitmap and its OCR [lines]
     * instead of this controller capturing and recognising. Ownership of
     * [bitmap] transfers here — the usual hand-off machinery recycles it.
     * The lens stays hidden until [revealLens]: the caller decides when the
     * gesture became a drag/hold rather than a tap, and a tap goes straight
     * to [onDragEnd]'s release lookup with the lens surfacing directly in
     * its loading/definitions presentation.
     */
    fun onDragStartWithScene(
        bitmap: Bitmap,
        savedPath: String?,
        lines: List<OcrManager.OcrLine>,
    ) {
        handOffDragBitmap()
        ocrJob?.cancel()
        lookupJob?.cancel()
        clearSecondaryLoad()
        handler.removeCallbacks(dwellRunnable)
        dwellLookupJob?.cancel()
        dwellScheduled = false
        dwellResult = null
        dwellAnchorToken = null
        dragInProgress = true
        sessionGeometry = context.displayGeometryOf(displayId)
        magnifier.resetToZoom()
        lensRevealed = false
        magnifier.hide()
        lastSentSentence = null
        lineTokensCache = null
        onScreenshotCaptured(bitmap, savedPath)
        // Publish before pretokenizing, same as the capture paths — the
        // release lookup only needs the lines; the tokens cache merely
        // refines the hover readout. The job doubles as the bitmap's
        // recycle anchor in handOffDragBitmap.
        ocrLines = lines
        ocrJob = scope.launch { pretokenizeLines(lines) }
    }

    /** Scene-mode reveal: bring the hidden lens up at the current finger
     *  position. The lines are already in hand, so no loading spinner. */
    fun revealLens() {
        revealLensAfterCapture()
        magnifier.setPillLoading(false)
    }

    /** Capture-before-reveal: bring the lens on screen at the finger's
     *  current position once the clean screenshot is in hand, and tell the
     *  host ([onLensRevealed]) so the floating icon's drag visuals come up in
     *  the same step. Until this runs, [onDragStart]/[onDragMove] keep the
     *  lens hidden and the icon paints nothing, so neither can appear in the
     *  captured frame. Idempotent, and a no-op if the drag already ended
     *  (user lifted before the capture finished) — [onDragEnd]'s dismiss
     *  path owns that case. Runs on the main thread (the OCR coroutine is
     *  Main-dispatched). */
    private fun revealLensAfterCapture() {
        if (lensRevealed || !dragInProgress) return
        lensRevealed = true
        val screen = queryScreenSize()
        magnifier.show(lastX.toInt(), lastY.toInt(), screen.x, screen.y)
        // Arm the spinner skin before the first setLabel so the first paint
        // of the pill is the loading look, not the magnifying-glass icon.
        magnifier.setPillLoading(true)
        magnifier.setLabel(null, null)
        onLensRevealed?.invoke(lastX, lastY)
    }

    private suspend fun ocrFromFile(path: String) {
        val bitmap = withContext(Dispatchers.IO) {
            android.graphics.BitmapFactory.decodeFile(path)
        }
        if (bitmap == null) {
            Log.w(TAG, "Could not load screenshot from $path, falling back to capture")
            captureAndOcr()
            return
        }
        // Source bitmap loaded — reveal the lens (capture-before-reveal). The
        // file was captured clean upstream, so nothing leaked into it. Job-
        // identity guard: a stale drag's late job must not reveal into a newer
        // drag's capture window.
        // Same self-check as captureAndOcr: the file predates the gesture,
        // and the display may have turned since.
        if (ocrJob === coroutineContext[Job] &&
            context.displayGeometryOf(displayId) != sessionGeometry
        ) {
            Log.w(TAG, "Display changed under the drag capture; ending the session")
            bitmap.recycle()
            dismiss()
            return
        }
        if (ocrJob === coroutineContext[Job]) revealLensAfterCapture()
        onScreenshotCaptured(bitmap, path)
        val lines = readDragLines(bitmap)
        if (lines == null) {
            Log.d(TAG, "No text found in saved screenshot")
            return
        }
        Log.d(TAG, "OCR from file found ${lines.size} lines")
        // Publish ocrLines BEFORE pretokenizing — the release-time lookup
        // does its own [engine.tokenize] in performLookupInner and only
        // needs the recognized lines. Pretokenization fills the live-label
        // cache, which is purely for the magnifier's word readout; gating
        // ocrLines on it would drop release-time lookups during the ~50-
        // 300 ms pretokenize window.
        ocrLines = lines
        // The pill spinner tracks "release-time lookup is blocked" — clear
        // it here, not when the OCR coroutine ends. pretokenizeLines below
        // only refines the hover-time label readout; gating the spinner
        // on full job completion would keep "Processing…" up while the
        // user can already lift to look up a word. Identity-guarded
        // against a stale cancelled job's late return: ML Kit text
        // recognition is non-cancellable at the native layer.
        if (ocrJob === coroutineContext[Job]) {
            magnifier.setPillLoading(false)
        }
        pretokenizeLines(lines)
    }

    /**
     * Called on every ACTION_MOVE during a drag. Magnifier follows the
     * finger, shows a small readout of the word currently under the
     * finger, and schedules the 1-second dwell timer that triggers the
     * inline definitions preview when the finger holds still over a word.
     */
    fun onDragMove(rawX: Float, rawY: Float) {
        lastX = rawX
        lastY = rawY
        // Capture-before-reveal: while the clean screenshot is being taken the
        // lens stays off-screen so it can't contaminate the frame. Keep
        // tracking the finger ([revealLensAfterCapture] shows the lens at the
        // latest position once the capture returns); moves after that fall
        // through here normally.
        if (!lensRevealed) return
        val screen = queryScreenSize()
        magnifier.show(rawX.toInt(), rawY.toInt(), screen.x, screen.y)
        refreshLabelAndDwell()
    }

    /** Re-evaluate the token under the finger at the current [lastX]/[lastY],
     *  refresh the lens label, and (re-)arm the dwell timer.
     *
     *  Called from [onDragMove] for every ACTION_MOVE event AND from
     *  [pretokenizeLines] each time the cache is republished. The second
     *  call site is what keeps the dwell preview working when OCR / cache
     *  state lands AFTER the user has already stopped moving — without
     *  it, the last onDragMove ran with `currentHit == null`, no timer
     *  was scheduled, and the user holds still forever waiting for the
     *  inline definitions to appear.
     *
     *  No-op when the drag has ended; pretokenizeLines may continue to
     *  publish briefly between cancellation request and the coroutine
     *  actually exiting at its next suspension point. */
    private fun refreshLabelAndDwell() {
        if (!dragInProgress) return
        val currentHit = detectLabelTokenAt(lastX.toInt(), lastY.toInt())
        magnifier.setLabel(currentHit?.token?.surface, currentHit?.token?.reading)

        // Dwell tracking: reset on movement past tolerance OR when the
        // token under the finger changes (rare — different word at the
        // same physical position, e.g. when scrolling text). When called
        // from pretokenize after the finger stopped moving, dx/dy are 0
        // and the reset is driven entirely by anchorKey != currentKey:
        // anchor was null pre-cache, becomes non-null post-cache, so we
        // arm the timer for the first time.
        val dx = lastX - dwellAnchorX
        val dy = lastY - dwellAnchorY
        val movedFar = (dx * dx + dy * dy) > dwellTolerancePx * dwellTolerancePx
        val anchorKey = dwellAnchorToken?.let { it.line.text to it.token.charOffset }
        val currentKey = currentHit?.let { it.line.text to it.token.charOffset }
        if (movedFar || anchorKey != currentKey) {
            handler.removeCallbacks(dwellRunnable)
            dwellLookupJob?.cancel()
            dwellLookupJob = null
            dwellResult = null
            dwellScheduled = false
            // Definitions panel was visible if dwell already fired; revert
            // the lens to ZOOM mode for the new anchor.
            magnifier.setDefinitions(null)
            dwellAnchorX = lastX
            dwellAnchorY = lastY
            dwellAnchorToken = currentHit
        }
        // Schedule the dwell timer only when we're over a word and not
        // already counting down. If a previous dwell fired and the lens
        // is in DEFINITIONS mode, dwellResult is still set — don't re-
        // schedule until movement clears it.
        if (currentHit != null && !dwellScheduled && dwellResult == null) {
            handler.postDelayed(dwellRunnable, DWELL_MS)
            dwellScheduled = true
        }
    }

    /** Runs on the main thread when the dwell timer fires. Re-resolves the
     *  token at the dwell anchor, runs the dictionary lookup, and feeds
     *  the result into the lens's definitions panel. The result is also
     *  cached in [dwellResult] so a release at the same word can reuse it
     *  without re-fetching. */
    private fun runDwellLookup() {
        dwellScheduled = false
        val anchor = dwellAnchorToken ?: return
        val lines = ocrLines ?: return
        val anchorX = dwellAnchorX.toInt()
        val anchorY = dwellAnchorY.toInt()
        val key = DwellKey(anchor.line.text, anchor.token.charOffset)
        Log.d(TAG, "Dwell fired at ($anchorX, $anchorY) over '${anchor.token.lookupForm}'")
        dwellLookupJob = scope.launch {
            try {
                val resolved = resolveLookupData(anchorX, anchorY, lines, isDwell = true)
                    ?: return@launch
                withContext(Dispatchers.Main) {
                    // Anchor may have changed while the lookup was in-
                    // flight; only publish if the user is still hovering
                    // the same word and the drag is still active.
                    val stillHere = dragInProgress && dwellAnchorToken?.let {
                        it.line.text == anchor.line.text &&
                            it.token.charOffset == anchor.token.charOffset
                    } == true
                    if (!stillHere) return@withContext
                    dwellResult = key to resolved
                    publishLensDefinitions(resolved)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Dwell lookup failed: ${e.message}")
            }
        }
    }

    /** Synchronous "what token is under the finger right now" — line
     *  hit-test against [ocrLines] + lookup against the pre-tokenized
     *  [lineTokensCache] + nearest-token. Returns the matched line + token,
     *  or null if no text is targeted or the cache hasn't been populated
     *  yet. Disambiguates duplicate surfaces on the same line via
     *  charOffset, which is also the dwell logic's identity key. */
    private fun detectLabelTokenAt(rawX: Int, rawY: Int): TokenHit? {
        val lines = ocrLines ?: return null
        val cache = lineTokensCache ?: return null
        val hitLine = findLineAt(rawX, rawY, lines) ?: return null
        val lineText = hitLine.text
        if (lineText.isEmpty()) return null
        val tokens = cache[lineText] ?: return null
        if (tokens.isEmpty()) return null
        // Slanted lines run the same horizontal math on the baseline axis:
        // finger and symbol extents both projected to u (center-anchored).
        val match = closestPlacedToken(
            placeTokensOnLine(hitLine, tokens.map { it.surface }),
            flowPosition(hitLine, rawX, rawY),
        ) ?: return null
        val matched = tokens.firstOrNull { it.charOffset == match.charOffset }
            ?: return null
        return TokenHit(hitLine, matched)
    }

    /** Thin wrapper around [detectLabelTokenAt] for callers that only need
     *  the lookup form + reading for the lens label. */
    private fun detectWordAt(rawX: Int, rawY: Int): WordReadout? =
        detectLabelTokenAt(rawX, rawY)?.let { WordReadout(it.token.lookupForm, it.token.reading) }

    /** Pre-tokenize every OCR line so [detectLabelTokenAt] can run
     *  synchronously during onDragMove. Called from the OCR coroutine
     *  after recognition completes.
     *
     *  One FULL-depth annotation per line (the same single analysis every
     *  other reading surface projects from): spans arrive with their
     *  surfaces, occurrence-validated readings, lookup forms and real
     *  offsets, so labels are correct at first paint — the old two-phase
     *  tokenize-then-patch pass (and its mid-drag label upgrades) is gone.
     *  The label shows the surface, not the resolved dictionary form; see
     *  [labelTokenFrom] for why.
     *  Homograph disambiguation rides the annotator's per-occurrence
     *  resolution (人 → ひと vs にん by context hint), and the engine's
     *  annotation LRU makes repeat drags over an unchanged screen
     *  near-free.
     *
     *  Re-throws [CancellationException] before the generic catch so a
     *  cancelled drag's coroutine actually exits without overwriting
     *  [lineTokensCache] with stale data — without the explicit re-throw,
     *  the catch (Exception) at the bottom would swallow cancellation
     *  silently, the loop would run to completion, and the assignment at
     *  the end would clobber the next drag's reset. */
    private suspend fun pretokenizeLines(lines: List<OcrManager.OcrLine>) {
        val engine = SourceLanguageEngines.get(context, Prefs(context).sourceLangId)
        val cache = mutableMapOf<String, List<LabelToken>>()

        // One FULL-depth annotation per line: spans arrive with surfaces,
        // occurrence-validated readings and lookup forms already resolved,
        // so the label is correct at FIRST paint — no patch-in-place upgrade
        // pass, no mid-drag label flicker. The engine's annotation LRU makes
        // repeat drags over the same screen near-free. Offsets come from the
        // spans themselves — no indexOf re-finding.
        for (line in lines) {
            if (line.text.isEmpty() || cache.containsKey(line.text)) continue
            try {
                val ann = engine.annotate(line.text)
                val labels = mutableListOf<LabelToken>()
                for (s in ann.spans) {
                    labels += labelTokenFrom(s) ?: continue
                }
                cache[line.text] = labels
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "pretokenize failed for line: ${e.message}")
            }
            // Publish progressively so labels for earlier lines become
            // hit-testable without waiting for the rest. Both reader
            // (onDragMove) and writer run on the controller's Main scope,
            // so the shared mutable map is safe to share by reference.
            lineTokensCache = cache
            // Re-evaluate at the finger's last position. If the user
            // stopped moving before this line's cache landed, this is
            // what arms the dwell timer that onDragMove couldn't.
            refreshLabelAndDwell()
        }
    }

    /** Called on ACTION_UP. Returns true if the icon should restore to its
     *  saved position (the lens is about to settle into sticky mode with
     *  definitions). Returns false when the drag ended cleanly with no
     *  word target (lens torn down, icon snaps to edge).
     *
     *  Release-commit: instead of opening a separate popup window, the
     *  lens stays up and is promoted to sticky mode (focusable, touchable,
     *  outside-watch) with the definitions panel rendered in place of the
     *  zoom. If the lookup misses, the lens dismisses and its onDismiss
     *  fires [onSettled] so the service can restore live mode. */
    fun onDragEnd(): Boolean {
        dragInProgress = false
        lensRevealed = false
        handler.removeCallbacks(dwellRunnable)
        dwellLookupJob?.cancel()
        dwellLookupJob = null
        dwellScheduled = false
        // NOTE: do NOT end the session unconditionally here: the lens
        // may transition to STICKY mode below if the release is over a
        // word with a successful lookup.
        ocrJob?.cancel()
        lookupJob?.cancel()
        // handOffDragBitmap is deferred until the lens settles (definitions
        // shown OR dismissed). Calling it here would clear the lens's
        // bitmap immediately, causing a transparent flash in the zoom
        // region during the lookup gap (~100 ms). Keeping the screenshot
        // visible until the definitions panel renders is purely cosmetic
        // — the bitmap will still be recycled on every exit path below.

        val lines = ocrLines ?: run {
            // OCR didn't finish in time. Drag yielded nothing — lens
            // dismissal fires onSettled via onDismiss.
            endSession()
            handOffDragBitmap()
            return false
        }
        val hitLine = findLineAt(lastX.toInt(), lastY.toInt(), lines) ?: run {
            // Released somewhere with no text under the finger.
            endSession()
            handOffDragBitmap()
            return false
        }

        // Reuse a still-fresh dwell result if the release happens on the
        // same token we already looked up — saves an entire tokenize +
        // dictionary round-trip.
        val releaseHit = detectLabelTokenAt(lastX.toInt(), lastY.toInt())
        val cachedKey = dwellResult?.first
        val releaseKey = releaseHit?.let { DwellKey(it.line.text, it.token.charOffset) }
        val cachedData = if (cachedKey != null && cachedKey == releaseKey) dwellResult?.second else null

        // Cache miss → the dictionary lookup is about to run async (~100–
        // 300 ms). Flip the lens to LOADING so the user sees an immediate
        // "lookup is running" cue (filled panel + spinner) instead of the
        // unchanged zoom view. Cache hits skip this — the `setDefinitions`
        // call inside the launch resolves on the next main-thread tick, so
        // a flash of LOADING would be visually noisy.
        if (cachedData == null) {
            magnifier.setLoading(
                releaseHit?.token?.surface,
                releaseHit?.token?.reading,
            )
        }

        Log.d(TAG, "Lift-time lookup at (${lastX.toInt()}, ${lastY.toInt()}), " +
            "line: ${hitLine.text}, cached=${cachedData != null}")
        lookupJob = scope.launch {
            try {
                val resolved = cachedData
                    ?: resolveLookupData(lastX.toInt(), lastY.toInt(), lines, isDwell = false)
                if (resolved == null) {
                    withContext(Dispatchers.Main) {
                        endSession()
                        handOffDragBitmap()
                    }
                    return@launch
                }
                presentResolution(resolved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Lift-time lookup failed", e)
                withContext(Dispatchers.Main) {
                    endSession()
                    handOffDragBitmap()
                }
            }
        }
        return true
    }

    /**
     * Show [resolved] as the sticky lens, inside the caller's [lookupJob]:
     * the release's side effects (the word state the chips read, the
     * sentence recorded in Text History and, with [sendsLineToApp], sent to
     * the app's page on dual-screen), then in one main-thread step [place],
     * which puts the lens where it will show (false: nowhere, and the
     * session ends), the bind and the promotion to sticky. (The "already in
     * Anki" deck pill is the lens's own list's to fill, after the rows are
     * up.) The drag's release and the tap on a word's box ([lookUpWord])
     * share it.
     */
    private suspend fun presentResolution(
        resolved: LookupResolution,
        /** The drag's own scene goes to the app's page on dual-screen. A
         *  scene the caller presents ([lookUpWord]: a capture whose result
         *  that page already shows) stays there: sending the line would
         *  replace the result, and with it the capture's presentation. */
        sendsLineToApp: Boolean = true,
        /** The lookup was the controller's: the sticky lens's cursor starts
         *  on its first row ([MagnifierLens.focusForController]). */
        fromController: Boolean = false,
        place: () -> Boolean = { true },
    ) {
        val popupData = resolved.word
        // Release-only side effects (only when lookup succeeded).
        lastWord = popupData.word
        lastSurface = popupData.surface
        lastLookupForm = popupData.lookupForm
        lastLookupReading = popupData.lookupReading
        currentEntry = popupData.entry
        currentEntries = popupData.entries
        lastReading = popupData.reading
        currentSecondaryPopups = resolved.secondaries()
        // The sticky lens's body state; its pending sections wait
        // behind the "Load more" row for [loadSecondaries].
        currentResolution = resolved
        secondaryLoading = false
        var sentenceToRecord: String? = null
        currentSentence?.let { cut ->
            val sent = cut.text
            if (sent != lastSentSentence) {
                lastSentSentence = sent
                sentenceToRecord = sent
                if (sendsLineToApp) sendLineToMainApp(cut)
            }
        }
        val shown = withContext(Dispatchers.Main) {
            sentenceToRecord?.let { recordLookupSentence(it) }
            if (!place()) {
                endSession()
                handOffDragBitmap()
                return@withContext false
            }
            publishCurrent(LensScroll.Top)
            val interactive = magnifier.makeInteractive()
            if (!interactive) {
                // No lens to show them in (its window was refused):
                // the session ends here, settled.
                endSession()
            } else if (fromController) {
                magnifier.focusForController()
            }
            // Lens is now in DEFINITIONS mode — the zoom no longer
            // renders, so the bitmap can be released.
            handOffDragBitmap()
            interactive
        }
        if (!shown) return
    }

    /**
     * The frame of the scene a capture's Definitions presentation
     * ([WordLookupSession]) looks its words up in: its screenshot at
     * [screenshotPath], taken at [capturedAtMs], which a card's pages and
     * its Anki note read at tap time ([lensActions]). The session gives it
     * with its lines and again when it arrives after them (a capture whose
     * result lands after its boxes went up), so a card already up cites it
     * from then on. This controller is the frame's one holder.
     */
    internal fun setFrame(screenshotPath: String?, capturedAtMs: Long) {
        this.screenshotPath = screenshotPath
        dragCapturedAtMs = capturedAtMs
    }

    /**
     * The tap on a word's box (a capture's Definitions presentation,
     * [WordLookupSession]): look up exactly [at], the token the box was drawn
     * for, in the scene the caller captured ([lines], its frame as
     * [setFrame] last gave it), and show the sticky lens
     * anchored on [anchor], the box's screen rect, as the result sheet's
     * word lens anchors on its word ([SourceTextLens]). The scene is the
     * caller's to present: the word's sentence is recorded but not sent to
     * the app's page, as a drag's is ([presentResolution]).
     *
     * It resolves first and shows second, so the lens window only ever
     * comes up interactive here, never in its zoom state: on the
     * MediaProjection backend that state is a full-screen touchable window
     * that is not yet interactive, and it would swallow every tap while the
     * lookup runs. A card already up for another word is reset in place
     * ([MagnifierLens.resetToZoom]: the same window and no dismissal, so no
     * [onSettled]) and re-anchored in the same step. A newer call cancels an
     * older one still resolving, with its secondary load and its speech.
     * [fromController] (the A of the boxes' cursor) starts the lens's own
     * cursor on its first row, so the next A opens it, as the sheet's word
     * lens does for its cursor's word ([SourceTextLens]); a tap leaves the
     * cursor to the first controller press.
     */
    internal fun lookUpWord(
        lines: List<OcrManager.OcrLine>,
        at: TokenAt,
        anchor: Rect,
        fromController: Boolean,
    ) {
        lookupJob?.cancel()
        clearSecondaryLoad()
        speech?.release()
        dragInProgress = false
        lensRevealed = false
        ocrLines = lines
        sessionGeometry = context.displayGeometryOf(displayId)
        lookupJob = scope.launch {
            try {
                val resolved = resolveToken(at)
                if (resolved == null) {
                    endSession()
                    return@launch
                }
                presentResolution(resolved, sendsLineToApp = false, fromController = fromController) {
                    if (magnifier.isInteractive) magnifier.resetToZoom()
                    val screen = queryScreenSize()
                    magnifier.show(
                        anchor.centerX(), anchor.top, screen.x, screen.y, anchorHeight = anchor.height(),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Word lookup failed", e)
                endSession()
            }
        }
    }

    /**
     * Tear everything down: OCR / lookup jobs, dwell timer, magnifier
     * (the drag-flow surface). Used both by [cancelDrag] (system gesture
     * cancellation) and by external callers (e.g. game button press
     * dismissing an open lens). [endSession] fires [onSettled], through the
     * lens's dismiss callback or directly when no lens is up, so this
     * method does NOT call onSettled itself. Clears dragInProgress *before*
     * the end so the settle takes the post-drag branch.
     */
    fun dismiss() {
        dragInProgress = false
        lensRevealed = false
        ocrJob?.cancel()
        lookupJob?.cancel()
        clearSecondaryLoad()
        handler.removeCallbacks(dwellRunnable)
        dwellLookupJob?.cancel()
        dwellScheduled = false
        endSession()
        handOffDragBitmap()
        // Popup is not the drag-flow surface anymore, but other callers
        // (TranslationResultFragment) might have it up — leave them alone
        // unless this controller's destroy specifically tears down.
        ocrLines = null
    }

    /** Called on ACTION_CANCEL while a drag was active. Same teardown as
     *  [dismiss]; the name signals intent for the icon's wiring. */
    fun cancelDrag() = dismiss()

    /** The lens is gone, by the user's dismissal or because its window was
     *  lost ([MagnifierLens.onDismiss]), or the session is ending with no
     *  lens to dismiss ([endSession]): drop the sticky lens's state and,
     *  unless a drag is under way, end the session: its geometry clears and
     *  [onSettled] fires. A drag under way keeps its session. Its lens's
     *  loss is the one way here with a drag in flight: a rebuild for a
     *  changed screen size whose window the platform refused
     *  ([MagnifierLens.show]). The drag carries on, its next move rebuilds
     *  the window, and the display event behind the size change ends the
     *  session ([onDisplayChanged]) by comparing its geometry, which it
     *  could not while the loss cleared that geometry with the lens's own
     *  state (Codex review, 2026-10-11). The host's settle is idempotent
     *  (its pause flags clear on the first), so a settle with nothing
     *  paused is a no-op. */
    private fun lensDismissed() {
        lastWord = null
        lastSurface = null
        lastLookupForm = null
        lastLookupReading = null
        currentEntry = null
        currentEntries = emptyList()
        lastReading = null
        clearSecondaryLoad()
        // Cancel a pending speak and stop any in-progress speech when
        // the lens goes away.
        speech?.release()
        if (!dragInProgress) {
            sessionGeometry = null
            onSettled?.invoke()
        }
    }

    /** End the drag session: dismiss the lens if one is up, which reaches
     *  [lensDismissed] through its callback, or run [lensDismissed] directly
     *  when none is, so the session settles either way. A session reaches
     *  its end with no lens more often than it looks: a release or a cancel
     *  before the clean capture returned (the window is created at the
     *  reveal and removed by every dismissal, so a quick flick of the icon
     *  is this case), a window the platform refused, a rebuild that lost
     *  one. Those releases used to call a dismiss that did nothing, and
     *  live mode and the region indicator stayed paused until a later
     *  drag's lens closed (Codex adversarial review, 2026-10-10). */
    private fun endSession() {
        if (!magnifier.dismiss()) lensDismissed()
    }

    /** The display this controller serves changed. A session's screenshot,
     *  OCR lines and finger coordinates belong to the layout it started on,
     *  and its lens window is built for that size ([sessionGeometry]), so a
     *  change of size or rotation ends the session, as the capture panel and
     *  the workspace end theirs
     *  ([OverlayUiController.dismissCaptureResultPanelIfReconfigured]): a
     *  sticky lens closes and settles; a drag in flight is torn down as a
     *  cancel would be, its capture cancelled with it, and its release then
     *  finds no lines, settles again (the host's settle is idempotent) and
     *  snaps the icon to its edge. Size AND rotation, so a 180 degree flip
     *  counts, and from the drag's start, before any lens exists (Codex
     *  adversarial review, 2026-10-11: the first cut compared the lens
     *  window's size, which exists only from the reveal and cannot see a
     *  flip). A display event with no geometry change behind it (a
     *  refresh-rate switch, common under games) is nothing, and so is one
     *  with no session. */
    fun onDisplayChanged() {
        val built = sessionGeometry ?: return
        val now = context.displayGeometryOf(displayId) ?: return
        if (now != built) dismiss()
    }

    /** Teardown, the controller's end. It clears its session and reports
     *  nothing: no [onSettled], because the host tearing it down owns the
     *  fate of what the session paused (live mode, the region indicator),
     *  and that depends on why the host is tearing it down, which the
     *  controller cannot know: a recreate restores them, an end of capture
     *  drops them ([OverlayUiController.hideFloatingIconForDisplay]). Until
     *  2026-10-11 this settled like a release, and on a backend swap, which
     *  destroys the projection controller, then the icons, then flips the
     *  backend, a live start resumed from here landed on the backend being
     *  torn down (Codex adversarial review). */
    fun destroy() {
        onSettled = null
        onLaunching = null
        onLaunched = null
        dragInProgress = false
        lensRevealed = false
        ocrJob?.cancel()
        lookupJob?.cancel()
        handler.removeCallbacks(dwellRunnable)
        dwellLookupJob?.cancel()
        dwellScheduled = false
        endSession()
        handOffDragBitmap()
        // Best-effort dismiss for any non-drag popup still attached
        // (TranslationResultFragment owns those). Benign no-op otherwise.
        popup.dismiss()
        ocrLines = null
        scope.cancel()
    }

    private fun attachDragBitmap(bitmap: Bitmap, path: String?) {
        // No prior bitmap should exist by this point — onDragStart handed
        // off the previous drag's bitmap before launching a new OCR job —
        // but defend against the unlikely case rather than leak the prior.
        handOffDragBitmap()
        dragBitmap = bitmap
        screenshotPath = path
        dragCapturedAtMs = System.currentTimeMillis()
        magnifier.setBitmap(bitmap)
        if (!dragInProgress) {
            // Drag ended between screenshot capture and this callback (user
            // released before OCR even produced a bitmap). Hand off again so
            // the bitmap is recycled when ocrJob exits — ML Kit may still be
            // reading the local `bitmap` reference, but invokeOnCompletion
            // only fires after the worker actually returns. Without this,
            // dragBitmap leaks until the next drag or controller destroy.
            handOffDragBitmap()
        }
    }

    /** Detach the current bitmap from the magnifier and schedule its recycle
     *  for when the OCR job that may still be reading it completes.
     *
     *  ML Kit text recognition runs on a worker thread and is not cancellable
     *  at the native layer — `Job.cancel()` only marks the coroutine, but
     *  ML Kit keeps the bitmap in use until its `process` call returns and
     *  the coroutine body finally exits. invokeOnCompletion fires at that
     *  exit point (whether normal completion or post-cancellation), so the
     *  recycle is safely serialized after the worker is done. */
    private fun handOffDragBitmap() {
        val bitmap = dragBitmap ?: return
        val job = ocrJob
        dragBitmap = null
        magnifier.setBitmap(null)
        if (job == null || job.isCompleted) {
            if (!bitmap.isRecycled) bitmap.recycle()
            return
        }
        job.invokeOnCompletion {
            handler.post { if (!bitmap.isRecycled) bitmap.recycle() }
        }
    }

    // ── Internals ────────────────────────────────────────────────────────

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun captureAndOcr() {
        Log.d(TAG, "Taking screenshot for full-screen OCR...")

        // The lookup's clean frame, our own windows' real pixels included,
        // with PlayTranslate Cloud warmed for readDragLines' read below
        // ([LookupCapture.cleanFrame]). Live mode is already stopped for the
        // drag (OverlayUiController's onDragStart).
        val bitmap = LookupCapture.cleanFrame(context, displayId)
        // The clean frame was captured with the lens off-screen — now it's
        // safe to bring the lens up (capture-before-reveal). Reveal even on
        // failure so the drag still gets its UI, matching the old placeholder
        // behaviour (there's just no bitmap to zoom). Job-identity guard (same
        // as the spinner clears below): a previous drag's late-returning
        // capture must not reveal the lens into THIS drag's in-flight clean
        // capture.
        // The frame validates itself against the display as it is NOW, as the
        // capture panel's does: a rotation or resize while the capture was
        // out leaves a frame, OCR lines and a lens size of the old layout,
        // and the display event that ends the session ([onDisplayChanged])
        // can land before or after this resume. Self-contained, so a stale
        // frame is neither revealed nor recognised whatever the ordering.
        if (ocrJob === coroutineContext[Job] &&
            context.displayGeometryOf(displayId) != sessionGeometry
        ) {
            Log.w(TAG, "Display changed under the drag capture; ending the session")
            bitmap?.recycle()
            dismiss()
            return
        }
        if (ocrJob === coroutineContext[Job]) revealLensAfterCapture()
        if (bitmap == null) {
            Log.w(TAG, "Screenshot failed or timed out")
            return
        }

        val savedPath = withContext(Dispatchers.IO) {
            LookupCapture.saveScreenshot(context, bitmap, DRAG_SCREENSHOT_FILE)
        }
        onScreenshotCaptured(bitmap, savedPath)

        val lines = readDragLines(bitmap)
        if (lines == null) {
            Log.d(TAG, "No text found on screen")
            return
        }
        Log.d(TAG, "OCR found ${lines.size} lines")
        // See ocrFromFile — publish ocrLines first so a quick release
        // doesn't get gated on the per-line pretokenization pass.
        ocrLines = lines
        // Same spinner boundary as ocrFromFile — see comment there.
        if (ocrJob === coroutineContext[Job]) {
            magnifier.setPillLoading(false)
        }
        pretokenizeLines(lines)
    }

    /** The drag's lines ([LookupCapture.readLines]). Called directly in the
     *  OCR job, never inside a scoped builder, since a cloud read's later
     *  work is a child of the calling job. */
    private suspend fun readDragLines(bitmap: Bitmap): List<OcrManager.OcrLine>? =
        LookupCapture.readLines(context, bitmap, "drag-d$displayId")

    /** Run on the main thread once the drag-start bitmap is in hand. The
     *  magnifier window already exists (shown immediately at drag start);
     *  attaching the bitmap swaps it from a placeholder to the zoomed view. */
    private fun onScreenshotCaptured(bitmap: Bitmap, savedPath: String?) {
        attachDragBitmap(bitmap, savedPath)
    }

    /**
     * Tokenizes the line under (fingerX, fingerY), runs the dictionary
     * lookup, and returns a [LookupResolution] ready to feed into the lens
     * — or null if no word can be resolved.
     *
     * Idempotent side effects (`prefetchWordLookups`, `currentSentence`
     * write) run in both dwell and release branches. Release-only side
     * effects (`lastWord`, `currentEntry`, `currentPhrasePopup`,
     * `sendLineToMainApp`) live in the [onDragEnd] caller, NOT here —
     * running them on dwell would push sentence intents to MainActivity
     * before the user committed by releasing.
     */
    private suspend fun resolveLookupData(
        fingerX: Int,
        fingerY: Int,
        lines: List<OcrManager.OcrLine>,
        @Suppress("UNUSED_PARAMETER") isDwell: Boolean,
    ): LookupResolution? = locateToken(fingerX, fingerY, lines)?.let { resolveToken(it) }

    /** A token of one OCR line, as the lookup resolves it: the [line], the
     *  matched [token] of the line's tokenization, its [charOffset] in the
     *  line text and its [surface] as found there. The drag finds one under
     *  the finger ([locateToken]); a capture's Definitions boxes hand over
     *  the one a box was drawn for ([lookUpWord]). */
    internal data class TokenAt(
        val line: OcrManager.OcrLine,
        val token: com.playtranslate.language.TokenSpan,
        val charOffset: Int,
        val surface: String,
    )

    /** The token under the finger at ([fingerX], [fingerY]): the line there
     *  ([findLineAt]), tokenized, and the token whose extent on the line's
     *  flow axis is under the finger, else the nearest ([closestPlacedToken]
     *  over [placeTokensOnLine]). The placement's token index picks the
     *  [com.playtranslate.language.TokenSpan], which disambiguates lines
     *  where the same surface appears more than once with different
     *  context-dependent lemmas. Null with no line, no tokens or no match. */
    private suspend fun locateToken(
        fingerX: Int,
        fingerY: Int,
        lines: List<OcrManager.OcrLine>,
    ): TokenAt? {
        // Find the line the finger is over
        val hitLine = findLineAt(fingerX, fingerY, lines)

        if (hitLine == null) {
            Log.d(TAG, "No line near ($fingerX, $fingerY)")
            return null
        }

        Log.d(TAG, "Hit line: \"${hitLine.text}\" at ($fingerX, $fingerY)")

        // Tokenize the line (surface spans for position mapping, lookup forms for dictionary)
        val engine = SourceLanguageEngines.get(context, Prefs(context).sourceLangId)
        val tokenResults = engine.tokenize(hitLine.text)

        if (tokenResults.isEmpty()) return null

        // Find the token whose screen position is closest to the finger.
        // For vertical text, match along the Y axis; for horizontal, along X.
        val placed = closestPlacedToken(
            placeTokensOnLine(hitLine, tokenResults.map { it.surface }),
            flowPosition(hitLine, fingerX, fingerY),
        ) ?: return null
        return TokenAt(hitLine, tokenResults[placed.tokenIndex], placed.charOffset, placed.surface)
    }

    /** Resolve [at] into the lens's data: its dictionary lookup, the
     *  sentence it sits in, and its related units. Everything after the
     *  finger match, shared by the drag ([locateToken]) and the tap on a
     *  word's box ([lookUpWord]). */
    private suspend fun resolveToken(at: TokenAt): LookupResolution? {
        val hitLine = at.line
        val lineText = hitLine.text
        val engine = SourceLanguageEngines.get(context, Prefs(context).sourceLangId)
        val matchedSurface = at.surface
        val matchedIdx = at.charOffset
        val matchedToken = at.token
        // Phrase-aware, word-first: the popup's identity is the dragged
        // word; the longest dictionary expression CONTAINING it rides along
        // as the lens's phrase section — the same split the tap surfaces
        // get via [SourceWordLookup.resolveAt]. [matchedIdx] is the matched
        // surface's char offset in [lineText].
        val phraseKey = withContext(Dispatchers.IO) { engine.longestPhraseAt(lineText, matchedIdx) }
        val lookupForm = matchedToken.lookupForm
        val readingHint = matchedToken.reading

        // Dictionary lookup using the base/dictionary form + reading hint
        val prefs = Prefs(context)
        val resolver = newResolver(engine, prefs)
        val defResult = withContext(Dispatchers.IO) { resolver.lookup(lookupForm, readingHint) }
        val response = defResult?.response
        val entries = response?.entries.orEmpty()
        val entry = entries.firstOrNull()

        // Build popup data. The sense rows come from the shared tier
        // cascade every definitions surface uses ([buildSenseDisplays]:
        // imported rows around the built-in dictionary's, in the user's
        // dictionary order, those from the Native target-driven / MT /
        // English-fallback branching, flattened across every entry so
        // Wiktionary's per-POS entry split doesn't lose senses). This
        // replaced a hand-rolled copy of that cascade — the last one
        // outside the shared builder.
        val reading = readingHint
        val displaySurface = matchedSurface
        // The dragged form's conjugation line: the lookup's own deinflection
        // chain, then the matched token's (both dictionary form outward).
        val inflectedForms = InflectionChain.lines(
            matchedSurface, response?.deinflection.orEmpty(), matchedToken.inflections,
            InflectionParadigms.readingsOf(Prefs(context).sourceLangId, entries, entry?.slug),
        )
        val popupData: PopupData = if (entry != null && defResult != null) {
            val display = entry.headwordDisplay(
                entry.selectHeadword(displaySurface, lookupForm, readingHint),
                displaySurface,
            )
            PopupData(
                word = display.written,
                reading = display.reading,
                surface = matchedSurface,
                lookupForm = lookupForm,
                lookupReading = readingHint,
                inflectedForms = inflectedForms,
                senses = buildSenseDisplays(defResult, entries, prefs.targetLang),
                freqScore = entry.freqScore,
                isCommon = entry.isCommon == true,
                entry = entry,
                entries = entries,
                // The MT badge marks tiers whose TEXT came through a
                // translator: all of MachineTranslated, and EnglishFallback
                // only when it carries translated definitions — the same
                // rule the old per-branch flags encoded.
                machineTranslated = defResult is DefinitionResult.MachineTranslated ||
                    (defResult is DefinitionResult.EnglishFallback &&
                        defResult.translatedDefinitions != null),
                pitch = display.pitch,
                frequencies = display.frequencies,
                importedGroups = entry.importedSenses,
                definitionLang = prefs.sourceLangId.yomitanConsumingLang(),
            )
        } else {
            // No dictionary entry. Keep the lens up with an empty sense
            // list: the lens's row draws its "No definitions found."
            // placeholder. (The genuine "no token
            // under the finger" cases already returned null above.)
            PopupData(
                word = lookupForm,
                reading = reading,
                surface = matchedSurface,
                lookupForm = lookupForm,
                lookupReading = readingHint,
                inflectedForms = inflectedForms,
                senses = emptyList(),
                freqScore = 0,
                isCommon = false,
                entry = null,
            )
        }

        Log.d(TAG, "Found: $matchedSurface ($lookupForm) → ${entry?.slug ?: "(fallback)"}")

        // Sentence + cache prefetch — idempotent on dwell, so safe to run
        // here. The release-only side effects (lastWord, currentEntry,
        // sendLineToMainApp) live in onDragEnd, NOT here.
        val groupText = hitLine.groupText
        val sentence = extractSentence(groupText, hitLine.text, matchedSurface, matchedIdx)
        // The cut leaves the rest of the screen behind, and a sentence
        // translated by itself (its card, its Sentence page) reads worse
        // for it: the text around it goes with the sentence from here.
        currentSentence = CutSentence(sentence, screenTextAround(sentence, hitLine))
        prefetchWordLookups(sentence)

        // The secondary sections: the multi-word expression containing the
        // dragged word (Latin) alone; else, on JA, the member words of the
        // fused expression the dragged token is, entry or not (the engine's
        // policy sets how strictly, [memberWordsFor]: 気になる offers 気,
        // 図書館 stays whole, an unlisted fused phrase offers its parts) and
        // the other dictionary entries the dragged token could be, each under
        // its own key on the dragged surface. [collectSecondaryKeys] decides
        // them; the ones that need no machine translation resolve before the
        // lens shows, the rest wait in [LookupResolution.pending] behind the
        // lens's "Load more" row ([loadSecondaries]).
        val memberSpans = if (phraseKey == null) {
            withContext(Dispatchers.IO) { engine.memberWordsFor(popupData.word, popupData.reading, entry) }
        } else {
            emptyList()
        }
        val primaryIds = entries.mapNotNullTo(mutableSetOf()) { it.packId }
        val alternativeSpans = if (phraseKey == null) {
            withContext(Dispatchers.IO) { engine.alternativesOf(matchedToken, primaryIds) }
        } else {
            emptyList()
        }
        val keys = collectSecondaryKeys(
            engine, resolver, entries, popupData.word, phraseKey, memberSpans, alternativeSpans,
        )

        val slots = keys.all.map { if (it.needsMt) null else popupFor(it, resolver, prefs.targetLang) }
        return LookupResolution(word = popupData, phrase = null).withSections(keys.all, slots, pending = keys.pending)
    }

    /** The definition resolver for [engine] under [prefs]: the target gloss
     *  pack, offline translators and Chinese script converter they select. */
    private fun newResolver(engine: SourceLanguageEngine, prefs: Prefs): DefinitionResolver =
        DefinitionResolver(
            engine, TargetGlossDatabaseProvider.get(context, prefs.targetLang),
            OfflineFallbackTranslators.forPair(engine.profile.translationCode, prefs.targetLang), prefs.targetLang,
            OfflineFallbackTranslators.forTarget(prefs.targetLang),
            ChineseScriptConverter.forTarget(prefs.targetLang, prefs.targetChineseVariant),
        )

    /** This resolution with [keys]' sections: [slots], index-parallel to
     *  [keys], placed by kind in [keys]' order ([sectionsByKind]), and
     *  [pending] the keys still to resolve, whose slots are null. A null
     *  slot whose key is not [pending] is a key whose [popupFor] came back
     *  null, which cannot happen ([collectSecondaryKeys] keeps only keys
     *  whose response has an entry, and only an entry-less response gives
     *  null): that key is left out of [LookupResolution.keys] as if never
     *  collected, so the sections stay the keys minus [pending] by kind,
     *  the shape [placeLoaded] needs. */
    private fun LookupResolution.withSections(
        keys: List<SecondaryKey>,
        slots: List<PopupData?>,
        pending: List<SecondaryKey>,
    ): LookupResolution {
        val sections = sectionsByKind(keys, slots)
        return copy(
            phrase = sections.phrase,
            members = sections.members,
            alternatives = sections.alternatives,
            keys = keys.filterIndexed { i, key -> slots[i] != null || pending.any { it === key } },
            pending = pending,
        )
    }

    /** [key]'s section, resolved on the response it carries: a phrase under
     *  its own key; a member under its span, its surface picking the
     *  displayed headword; an alternative under its key with the dragged
     *  surface and its chain to that surface. */
    private suspend fun popupFor(
        key: SecondaryKey,
        resolver: DefinitionResolver,
        targetLang: String,
    ): PopupData? {
        val span = key.span
        return when (key.kind) {
            SecondaryKind.PHRASE -> relatedPopupData(
                resolver, targetLang, span.lookupForm, span.lookupForm, null, response = key.response,
            )
            SecondaryKind.MEMBER -> relatedPopupData(
                resolver, targetLang, span.lookupForm, span.surface, span.reading, response = key.response,
            )
            SecondaryKind.ALTERNATIVE -> relatedPopupData(
                resolver, targetLang, span.lookupForm, span.lookupForm, span.reading,
                foundAs = span.surface, foundTags = span.inflections, response = key.response,
            )
        }
    }

    /** Resolve one related-unit key (phrase, member or alternative) into the
     *  section shape [resolveLookupData] returns, running the tier chain on
     *  [response], the dictionary response [collectSecondaryKeys] looked up
     *  for it (which also decided the key is not the dragged word's own):
     *  null when [response] has no entry. [surface] picks the displayed
     *  headword. An alternative passes [foundAs], the dragged surface it is
     *  offered for, and [foundTags], its chain from [lookupForm] to that
     *  surface: they become its surface and its conjugation line. */
    private suspend fun relatedPopupData(
        resolver: DefinitionResolver,
        targetLang: String,
        lookupForm: String,
        surface: String,
        readingHint: String?,
        foundAs: String? = null,
        foundTags: List<InflectionTag> = emptyList(),
        response: DictionaryResponse,
    ): PopupData? {
        val result = withContext(Dispatchers.IO) { resolver.resolve(response, lookupForm, readingHint) }
        val entries = result.response.entries
        val entry = entries.firstOrNull() ?: return null
        val display = entry.headwordDisplay(
            entry.selectHeadword(surface, lookupForm, readingHint), surface,
        )
        return PopupData(
            word = display.written,
            reading = display.reading,
            // A phrase or member is a lemma (no [foundAs]): no surface, no
            // conjugation line. An alternative keeps the dragged surface.
            surface = foundAs,
            lookupForm = lookupForm,
            lookupReading = readingHint,
            inflectedForms = foundAs?.let {
                InflectionChain.lines(
                    it, result.response.deinflection, foundTags,
                    InflectionParadigms.readingsOf(Prefs(context).sourceLangId, entries, entry.slug),
                )
            }.orEmpty(),
            senses = buildSenseDisplays(result, entries, targetLang),
            freqScore = entry.freqScore,
            isCommon = entry.isCommon == true,
            entry = entry,
            entries = entries,
            machineTranslated = result is DefinitionResult.MachineTranslated ||
                (result is DefinitionResult.EnglishFallback &&
                    result.translatedDefinitions != null),
            pitch = display.pitch,
            frequencies = display.frequencies,
            importedGroups = entry.importedSenses,
            definitionLang = Prefs(context).sourceLangId.yomitanConsumingLang(),
        )
    }

    /** [resolveLookupData]'s result: the word under the finger, plus its
     *  related units for the lens's split secondary sections: the
     *  containing multi-word expression ([phrase], Latin), or else a fused
     *  expression's member words ([members], JA) and the word's other
     *  dictionary entries ([alternatives]). With a [phrase], the other two
     *  are empty. The sections are always in [keys]' order within each
     *  kind, before and after [loadSecondaries]: a held-back section takes
     *  its key's place among the ones already shown. */
    private data class LookupResolution(
        val word: PopupData,
        val phrase: PopupData?,
        val members: List<PopupData> = emptyList(),
        val alternatives: List<PopupData> = emptyList(),
        /** The secondary keys in section order ([SecondaryKeys.all]),
         *  resolved or [pending], less a key whose popup came back null
         *  ([withSections]): the order [loadSecondaries] places loaded
         *  sections by. */
        val keys: List<SecondaryKey> = emptyList(),
        /** The [keys] held back from this resolution because their
         *  definitions would be machine-translated ([SecondaryKeys.pending],
         *  in section order): the lens counts them on its "Load more" row
         *  and [loadSecondaries] resolves them. Empty when everything is
         *  resolved. */
        val pending: List<SecondaryKey> = emptyList(),
    ) {
        /** The secondary sections in list order, the shape of
         *  [SourceWordLookup.ResolvedAt.secondaries]: [phrase] alone, else
         *  [members] then [alternatives]. */
        fun secondaries(): List<PopupData> = phrase?.let { listOf(it) } ?: (members + alternatives)
    }

    /** Bind [res] into the lens: the split body when related units resolved
     *  or some wait in [LookupResolution.pending] (phrase above the word on
     *  Latin scripts; member words and then alternative entries below the
     *  word on JA; last, a "Load more (n)" row counting the pending ones,
     *  in its loading state while [loadMoreLoading]), the single-unit body
     *  otherwise. A row offers Add to Anki when its unit has an entry to
     *  make a card from. The sticky lens binds only through
     *  [publishCurrent] (the release, a finished load), so neither can drop
     *  what the other added; the dwell preview binds here directly, with the default
     *  [scroll], its row untappable until the release makes the lens
     *  interactive. [scroll] places the split body's viewport
     *  ([LensScroll]); the single-unit body takes no policy and binds at
     *  its top. */
    private fun publishLensDefinitions(
        res: LookupResolution,
        loadMoreLoading: Boolean = false,
        scroll: LensScroll = LensScroll.Top,
    ) {
        // What a row's explain question is about: the sentence this lookup
        // cut out of the line's group, under the pair it resolved with (the
        // settings', read as [resolveToken] reads them), and each unit's own
        // word, reading and the form it was found as.
        val sentence = currentSentence?.let { askSentence(it.text, Prefs(context).langContext()) }
        // Every row offers Anki, the word with no entry too: its card goes
        // with no definition ([SourceLensActions]).
        fun section(p: PopupData) = LensSection(
            p.toLensData(), p.machineTranslatedLabel(), opens = true, anki = true,
            explain = sentence?.let { WordInSentence(it, p.word, p.reading, listOfNotNull(p.surface)) },
        )
        val secondaries = res.secondaries()
        val loadMore = res.pending.takeIf { it.isNotEmpty() }?.let { LensLoadMore(it.size, loadMoreLoading) }
        if (secondaries.isNotEmpty() || loadMore != null) {
            magnifier.setSplitDefinitions(
                section(res.word),
                secondaries.map(::section),
                secondariesOnTop = res.phrase != null,
                loadMore = loadMore,
                scroll = scroll,
            )
        } else {
            magnifier.setDefinitions(section(res.word))
        }
    }

    /** Bind the sticky lens's body from its state fields, its viewport
     *  placed by [scroll]: Top for the release, a Reveal of the first
     *  loaded section for [loadSecondaries]. No-op without a
     *  [currentResolution]. */
    private fun publishCurrent(scroll: LensScroll) {
        currentResolution?.let { publishLensDefinitions(it, secondaryLoading, scroll) }
    }

    /** Resolves the sections held back behind the "Load more" row for the
     *  sticky lens's current word and re-publishes with each in its key's
     *  place in [LookupResolution.keys] ([placeLoaded]): a held-back member
     *  lands before the members whose keys follow it, an alternative
     *  likewise, so the lens reads in section order as it would have with
     *  nothing held back, and nothing is left pending; the viewport lands
     *  on the first loaded section ([firstLoadedIndex]). The row reads
     *  "Looking up…" meanwhile and a failure restores it so the tap can be
     *  retried. No-op while a load runs, with nothing pending, or before
     *  the lens is interactive. A newer drag or a dismiss cancels the job
     *  ([clearSecondaryLoad]) and makes a late result moot (the identity
     *  guard). */
    private fun loadSecondaries() {
        val res = currentResolution ?: return
        if (secondaryLoading || res.pending.isEmpty() || !magnifier.isInteractive) return
        secondaryLoading = true
        magnifier.setLoadMoreLoading(true)
        secondaryLoadJob = scope.launch {
            try {
                val prefs = Prefs(context)
                val engine = SourceLanguageEngines.get(context, prefs.sourceLangId)
                val resolver = newResolver(engine, prefs)
                val loaded = res.pending.map { popupFor(it, resolver, prefs.targetLang) }
                val slots = placeLoaded(
                    res.keys, Sections(res.phrase, res.members, res.alternatives), res.pending, loaded,
                )
                val filled = res.withSections(res.keys, slots, pending = emptyList())
                withContext(Dispatchers.Main) {
                    if (currentResolution !== res) return@withContext
                    currentResolution = filled
                    // Before the rebind, so a drill-in into a loaded
                    // section indexes the filled list.
                    currentSecondaryPopups = filled.secondaries()
                    secondaryLoading = false
                    val firstLoaded = firstLoadedIndex(filled.keys, res.pending)
                    publishCurrent(firstLoaded?.let(LensScroll::Reveal) ?: LensScroll.Keep)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Load more failed: ${e.message}")
                withContext(Dispatchers.Main) {
                    if (currentResolution === res) {
                        secondaryLoading = false
                        magnifier.setLoadMoreLoading(false)
                    }
                }
            }
        }
    }

    /** Forgets the sticky lens's body state and cancels a running
     *  [loadSecondaries]: on a new drag, a dismiss and the lens's own
     *  dismissal. */
    private fun clearSecondaryLoad() {
        secondaryLoadJob?.cancel()
        secondaryLoadJob = null
        currentResolution = null
        secondaryLoading = false
    }

    /** Convert the controller's popup-shaped data into the lens's data
     *  class. The lens doesn't carry `entry` or `machineTranslated`; the
     *  latter becomes the [machineTranslatedLabel]. The reading is run
     *  through the same [readingAddsInfo] gate the cache uses so the
     *  lens shows or hides furigana consistently across drag (cache-fed)
     *  and dwell/release (lookup-fed) paths. */
    private fun PopupData.toLensData(): WordDefinitionData =
        WordDefinitionData(
            word = word,
            reading = reading?.takeIf { readingAddsInfo(word, it) },
            senses = senses,
            freqScore = freqScore,
            isCommon = isCommon,
            pitch = pitch,
            frequencies = frequencies,
            importedGroups = importedGroups,
            definitionLang = definitionLang,
            inflectedForms = inflectedForms,
        )

    private fun PopupData.machineTranslatedLabel(): String? =
        if (machineTranslated) MACHINE_TRANSLATED_LABEL else null

    /** Resolved data for a single showPopup call — either a real JMdict entry
     *  or a reading-only fallback for tokens missing from the dictionary. */
    private data class PopupData(
        val word: String,
        val reading: String?,
        /** The matched token's text under the finger, for the word and its
         *  alternatives; null for a phrase or member, which is a lemma. */
        val surface: String?,
        /** The key this section was resolved under, which a drill-in opens
         *  the detail page with ([WordDetailBinder.Args.lookupForm]); [word]
         *  is the display and can differ (a usually-kana entry resolved
         *  under its kanji form and seen in kana displays as the kana). */
        val lookupForm: String,
        /** The reading that narrowed [lookupForm]'s lookup, null when none. */
        val lookupReading: String?,
        /** The lens's conjugation line ([WordDefinitionData.inflectedForms]):
         *  the dragged form's from the word's or an alternative's own
         *  dictionary form, empty for a phrase or member. */
        val inflectedForms: List<InflectedForm>,
        val senses: List<SenseDisplay>,
        val freqScore: Int,
        val isCommon: Boolean,
        val entry: DictionaryEntry?,
        /** Every entry the lookup returned ([entry] first); the sense rows
         *  flatten across them, and so must an Anki card built from here. */
        val entries: List<DictionaryEntry> = listOfNotNull(entry),
        val machineTranslated: Boolean = false,
        /** Pitch-accent downsteps from the displayed headword, for the pill. */
        val pitch: List<Int> = emptyList(),
        /** Per-dictionary frequency chips from the displayed headword. */
        val frequencies: List<FrequencyTag> = emptyList(),
        /** The imported groups and the language they were looked up
         *  under: see [WordDefinitionData.importedGroups] and
         *  [WordDefinitionData.definitionLang]. */
        val importedGroups: List<com.playtranslate.model.ImportedSenseGroup> = emptyList(),
        val definitionLang: String = "",
    )

    private fun findLineAt(x: Int, y: Int, lines: List<OcrManager.OcrLine>): OcrManager.OcrLine? {
        // Try progressively wider search areas
        val tiers = arrayOf(
            intArrayOf(HIT_EXPAND_X_PX_1, HIT_EXPAND_Y_PX_1),
            intArrayOf(HIT_EXPAND_X_PX_2, HIT_EXPAND_Y_PX_2),
            intArrayOf(HIT_EXPAND_X_PX_3, HIT_EXPAND_Y_PX_3)
        )
        for ((expandX, expandY) in tiers) {
            var bestLine: OcrManager.OcrLine? = null
            var bestDist = Long.MAX_VALUE
            for (line in lines) {
                if (line.angleDeg != 0f) {
                    // Slanted line (always horizontal flow): un-rotate the
                    // finger into the line's frame and test the ORIENTED rect
                    // with the same expansion — the inflated AABB would claim
                    // touches on the empty corners. Cross-baseline distance
                    // weighted 3× like the upright horizontal path.
                    val rad = Math.toRadians(line.angleDeg.toDouble())
                    val c = kotlin.math.cos(rad).toFloat()
                    val s = kotlin.math.sin(rad).toFloat()
                    val dx = x - line.bounds.exactCenterX()
                    val dy = y - line.bounds.exactCenterY()
                    val u = dx * c + dy * s
                    val v = -dx * s + dy * c
                    if (kotlin.math.abs(u) > line.orientedWidth / 2f + expandX ||
                        kotlin.math.abs(v) > line.orientedHeight / 2f + expandY
                    ) continue
                    val dist = (u * u + v * v * 9).toLong()
                    if (dist < bestDist) {
                        bestDist = dist
                        bestLine = line
                    }
                    continue
                }
                val expanded = Rect(line.bounds).apply {
                    top -= expandY
                    bottom += expandY
                    left -= expandX
                    right += expandX
                }
                if (!expanded.contains(x, y)) continue
                val cx = line.bounds.centerX()
                val cy = line.bounds.centerY()
                val dx = (x - cx).toLong()
                val dy = (y - cy).toLong()
                // Weight the cross-axis distance 3× to prefer the line/column
                // the finger is on. For horizontal text, weight vertical; for
                // vertical columns, weight horizontal.
                val isVertical = line.orientation == com.playtranslate.language.TextOrientation.VERTICAL
                val dist = if (isVertical) dx * dx * 9 + dy * dy
                           else dx * dx + dy * dy * 9
                if (dist < bestDist) {
                    bestDist = dist
                    bestLine = line
                }
            }
            if (bestLine != null) return bestLine
        }
        return null
    }


    /**
     * Extracts the sentence containing [word] from the combined [groupText].
     * Splits on sentence-ending punctuation (.!?…。！？) and finds the sentence
     * that contains the word at its position within [lineText] at [wordIdxInLine].
     */
    private fun extractSentence(
        groupText: String,
        lineText: String,
        word: String,
        wordIdxInLine: Int
    ): String {
        // Find where the line text appears in the group text
        val lineStart = groupText.indexOf(lineText)
        if (lineStart < 0) return groupText  // fallback: return full group

        // Absolute position of the word in the group text
        val wordPos = lineStart + wordIdxInLine

        // Find sentence boundaries by scanning for sentence-ending punctuation
        var sentenceStart = 0
        for (i in wordPos - 1 downTo 0) {
            if (groupText[i] in SENTENCE_END_PUNCTUATION) {
                sentenceStart = i + 1
                break
            }
        }

        var sentenceEnd = groupText.length
        for (i in wordPos until groupText.length) {
            if (groupText[i] in SENTENCE_END_PUNCTUATION) {
                sentenceEnd = i + 1  // include the punctuation
                break
            }
        }

        return groupText.substring(sentenceStart, sentenceEnd).trim()
    }

    /**
     * The text of the screen [sentence] was just cut from, around it
     * ([SentenceScreenText.aroundGroupOf]): the groups of [ocrLines] in
     * reading order (each line carries its group's index and whole text),
     * [hitLine]'s among them. Null when the sentence is all the screen
     * holds. Pure, so idempotent on dwell, as the prefetch beside it is.
     */
    private fun screenTextAround(sentence: String, hitLine: OcrManager.OcrLine): String? =
        SentenceScreenText.aroundGroupOf(
            (ocrLines ?: return null).map { it.groupIndex to it.groupText }, hitLine.groupIndex, sentence,
        )

    private fun prefetchWordLookups(sentence: String) {
        // Fire-and-forget; the cache owns the in-flight Deferred and
        // the staleness gate. Cancelling the previous job is no longer
        // our concern — LastSentenceCache.awaitOrStartWordLookups flips
        // its own `original` and cancels stale pending jobs when the
        // sentence changes.
        wordLookupJob?.cancel()
        wordLookupJob = scope.launch {
            LastSentenceCache.awaitOrStartWordLookups(context, sentence)
        }
    }

    /** Recording backend (Text History): the sentence the user looked up,
     *  recorded AT THE LOOKUP, unconditionally — every downstream pipeline
     *  is conditional (dual-screen translation needs MainActivity foreground
     *  on the app display; single-screen has no sentence translation at
     *  all), so this is the only seam that sees every lookup. The entry
     *  starts translation-less; when the dual-screen flow does produce a
     *  translation, it ATTACHES to this entry via
     *  [TranslationLogRecorder.onDeliberateTranslation] instead of racing
     *  it into the dedupe gate. Main thread (caller hops). */
    private fun recordLookupSentence(sentence: String) {
        val prefs = Prefs(context)
        CaptureService.instance?.translationLogRecorder?.onShownDeliberate(
            sentence, null, null,
            prefs.sourceLangId,
            prefs.targetLang,
            com.playtranslate.translationlog.TranslationHistoryStore.PROVENANCE_LOOKUP,
        )
    }

    private fun sendLineToMainApp(cut: CutSentence) {
        if (Prefs.isSingleScreen(context)) return  // only in dual-screen mode
        if (!MainActivity.isInForeground) return    // don't foreground the app
        val intent = Intent(context, MainActivity::class.java).apply {
            action = MainActivity.ACTION_DRAG_SENTENCE
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_DRAG_LINE_TEXT, cut.text)
            // The app translates the sentence: within the screen it is on.
            putExtra(MainActivity.EXTRA_DRAG_SCREEN_TEXT, cut.screenText)
            putExtra(MainActivity.EXTRA_DRAG_SCREENSHOT_PATH, screenshotPath)
        }
        context.startActivity(intent)
    }


}
