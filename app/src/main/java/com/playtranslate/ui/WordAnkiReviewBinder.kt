package com.playtranslate.ui

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.net.toUri
import androidx.core.view.isGone
import androidx.core.view.isVisible
import com.playtranslate.AnkiDeckTarget
import com.playtranslate.AnkiManager
import com.playtranslate.Prefs
import com.playtranslate.R
import com.playtranslate.audio.AudioRequest
import com.playtranslate.audio.AudioSelection
import com.playtranslate.dictionary.Deinflector
import com.playtranslate.language.DefinitionResolver
import com.playtranslate.language.DefinitionResult
import com.playtranslate.language.OfflineFallbackTranslators
import com.playtranslate.language.SourceLangId
import com.playtranslate.language.SourceLanguageEngines
import com.playtranslate.language.TargetGlossDatabaseProvider
import com.playtranslate.language.TatoebaClient
import com.playtranslate.model.DictionaryEntry
import com.playtranslate.model.Example
import com.playtranslate.model.headwordDisplay
import com.playtranslate.themeColor
import com.playtranslate.translation.ChineseScriptConverter
import com.playtranslate.translation.SentenceScreenText
import com.playtranslate.tts.ttsTextForWord
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * The word/sentence Anki review editor — headword header, multi-source
 * audio cell, curatable Definitions, the word's own sentence as the card's
 * first example, Tatoeba "More examples", screenshot, the Sentence/Word
 * mode toggle, the deck section, and both send paths — as a host-agnostic
 * binder extracted from [WordAnkiReviewSheet]. The DialogFragment hosts it
 * inside its dialog window; the floating workspace's editor page hosts the
 * SAME binder over the game.
 *
 * The sentence side is a [SentenceAnkiContentView] driven DIRECTLY (the
 * childFragmentManager hop is gone): its launch-state bundle is created
 * here ([contentArgs]) and persisted by the fragment shell across
 * saved-state destroys via [saveState]/the savedInstanceState handed to
 * [bind] — preserving the old child-fragment auto-restore semantics
 * (applied translation/words survive; curation resets, as it always did).
 *
 * [args] is the sheet's launch bundle (the [WordAnkiReviewSheet.newInstance]
 * shape), kept as the mutable carrier for the screenshot pin write-back.
 */
class WordAnkiReviewBinder(
    private val ctx: Context,
    private val scope: CoroutineScope,
    private val args: Bundle,
    private val host: Host,
) {
    /** The host seam. */
    interface Host {
        val isAlive: Boolean

        /** Present the audio-source picker; deliver the parsed selection
         *  (never called back on cancel). One seam for the word tab AND the
         *  sentence content's cells. */
        fun openAudioPicker(intent: Intent, onPicked: (AudioSelection) -> Unit)

        /** Present the screenshot crop editor for [state] (a dialog window
         *  over the sheet, a workspace page); it writes to the state, which
         *  both tabs' Screenshot groups follow. */
        fun openScreenshotCrop(state: AnkiScreenshotState)

        /** Present the deck / card-type pickers (dialogs, or workspace
         *  pushes). Both no-op silently when AnkiDroid is absent or the
         *  permission is missing — the fragment helpers' contract. */
        fun openDeckPicker(onPicked: (deckId: Long, deckName: String) -> Unit)
        fun openCardTypePicker(onPicked: (modelId: Long, modelName: String) -> Unit)

        /** A send came back NeedsMapping — present the field-mapping editor
         *  (the dispatcher already toasted the explanation). */
        fun openFieldMapping(model: AnkiManager.ModelInfo, mode: CardMode)

        /** Terminal for the send-failed alert. */
        fun presentAlert(builder: OverlayAlert.Builder)

        /** A sentence card landed — the sheet host raises its fragment
         *  result so the results page refreshes; the workspace no-ops. */
        fun onSentenceCardAdded() {}

        /** Hold point before the resolve's completion bind — the workspace
         *  suspends until its enter animation settles so the definitions
         *  rebuild (and the page it loads) can't drop entrance frames; the
         *  sheet host holds nothing. Callers re-check [isAlive] after. */
        suspend fun awaitEnterSettled() {}

        /** Close the hosting surface (a card was sent, or back). */
        fun dismiss()

        /** A control of either tab took itself off the screen as it was
         *  pressed ([SentenceAnkiContentView.Host.onControlGone], which the
         *  sentence tab's content reaches through here too). */
        fun onControlGone(next: View) {}
    }

    private var isSentenceMode = false

    private lateinit var rootView: View
    private lateinit var titleView: TextView
    private lateinit var toggleHost: FrameLayout
    private var deckSubtitleView: TextView? = null

    /** Controller for the Save button's idle ↔ loading swap. Bound in
     *  [bind], cleared in [release]. */
    private var sendButton: AnkiSendButton? = null

    /** The editor's screenshot (the pin, the crop, the removal), opened
     *  from [args] at bind and shared with the sentence content, so both
     *  tabs render one truth and the Send handlers read it at click time.
     *  Released with the host's finality verdict ([release]). */
    private var screenshot: AnkiScreenshotState? = null

    private lateinit var sentenceContainer: FrameLayout
    private lateinit var wordContainer: LinearLayout
    private var definitionsCard: LinearLayout? = null

    /** The word tab's Notes box ([addAnkiNotesSection]); its text is read at
     *  send time. The sentence tab's is its content view's own. */
    private var wordNotesField: EditText? = null

    /** Handle to the word-tab Audio card. The switch state is read at
     *  send time; the pill label is refreshed after a picker pick. */
    private var wordAudioHandle: AnkiAudioToggleHandle? = null

    /** Multi-source audio selection for the word-tab headword cell. */
    private var wordSelection: AudioSelection = AudioSelection.Auto

    /** The directly-hosted sentence content (null for word-only sheets). */
    private var contentView: SentenceAnkiContentView? = null

    /** The content's launch-state bundle — created fresh at first bind,
     *  restored from the shell's saved state on recreation so applied
     *  translation/words survive (the old child-fragment semantics). */
    private var contentArgs: Bundle? = null

    /** The card's own word ([CardTarget] in [args], keyed by the word detail
     *  page) resolved for the sentence content, started once at bind; null
     *  when the opener keyed none or the sheet has no sentence. Every list of
     *  rows the content shows gets it placed ([withCardTarget]). */
    private var cardTarget: Deferred<ResolvedCardTarget?>? = null

    /** The latest words fill or target placement while it runs — the
     *  sentence send waits for it, as the sentence-only editors wait for
     *  theirs, so a quick Save can't ship rows without the card's word. */
    private var wordsFillJob: Job? = null

    private fun launchWordAudioPicker(word: String, reading: String) {
        val lang = SourceLangId.fromCode(args.getString(ARG_SOURCE_LANG))
            ?: SourceLangId.JA
        host.openAudioPicker(
            AudioSourcePickerActivity.intent(
                ctx, lang, word, reading.ifBlank { null }, isWord = true, current = wordSelection,
            ),
        ) { selection ->
            wordSelection = selection
            wordAudioHandle?.refreshPillLabel(scope, lang, wordSelection)
        }
    }

    /** The Screenshot group inside [wordContainer]. Tracked so the lazy
     *  More examples group can be inserted immediately above it rather
     *  than appended to the bottom. Null when the entry has no screenshot;
     *  it leaves [wordContainer] on its own when the screenshot is removed. */
    private var screenshotGroup: AnkiScreenshotGroup? = null
    /** The Word tab's Sentence group (header + card): the sentence the word
     *  came with, which a word card carries as its first example
     *  ([sentenceExample]). Built with the tab, gone until
     *  [refreshSentenceExample] has a sentence to show in it. */
    private var sentenceExampleGroup: LinearLayout? = null
    /** The Sentence group's card, holding its one row. */
    private var sentenceExampleCard: LinearLayout? = null
    /** The Sentence group's × was tapped: the word card goes without its
     *  sentence. This editor only, as the other curation is. */
    private var sentenceExampleRemoved = false
    /** Outer wrapper of the More examples group (header + card). */
    private var moreExamplesGroup: LinearLayout? = null
    /** Inner sentences container inside the More examples card. */
    private var moreExamplesBody: LinearLayout? = null
    private var moreExamplesSourceLang: String = ""
    private var moreExamplesTargetLang: String = ""
    /** Word-tab reading line — re-rendered with its pitch contour once
     *  [resolvedEntry] lands. Null in sentence mode. */
    private var wordReadingView: TextView? = null
    /** Cached resolved primary entry from the in-sheet dictionary lookup. */
    private var resolvedEntry: DictionaryEntry? = null
    /** Every entry the lookup returned (multi-POS Wiktionary packs). */
    private var resolvedEntries: List<DictionaryEntry> = emptyList()
    /** Flat sense list across every entry the lookup returned.
     *  removedSenses / removedExamples key off positions in this list. */
    private var resolvedFlatSenses: List<com.playtranslate.model.Sense> = emptyList()
    private var resolvedDefResult: DefinitionResult? = null

    /** Structured glossaries + dict ids for the card's Definition field. */
    private var resolvedStyled: YomitanStyledData? = null

    /** The on-screen Definitions card: ONE definitions document, kept
     *  across [rebuildDefinitions] passes (a ✕ is a patch or a new row set
     *  of the same page), released in [release]. */
    private var definitionsDoc: DefinitionDocument? = null

    /** The line that stands in the card while there is nothing to draw
     *  (the lookup is running, or it found no definition). */
    private var definitionsPlaceholder: View? = null

    /** The in-sheet lookup finished and found no entry (a word no
     *  dictionary lists): the placeholder then says so in place of the
     *  running lookup's line ([placeholderText]). */
    private var lookupMissed = false

    /** Sense ords the user has removed via the row × — they're skipped
     *  in both the rendered Definitions card and the Anki HTML payload. */
    private val removedSenses = mutableSetOf<Int>()
    /** Imported rows removed via their ×, keyed as
     *  [WordCardDefinition.removedImported] and the panel's `data-imp` are:
     *  the row's flat index across the entry's imported senses in group
     *  order. */
    private val removedImported = mutableSetOf<Int>()
    /** Whether the last rebuild offered a ×, i.e. more than one row was
     *  visible across imported and pack rows together. Re-read when a ×
     *  lands, because every tap crosses the page's bridge asynchronously. */
    private var rowRemovalAllowed = false
    /** (sense ord, example index) pairs removed via the per-example ×. */
    private val removedExamples = mutableSetOf<Pair<Int, Int>>()
    /** Tatoeba pairs removed via the More examples ×. */
    private val removedTatoebaIdx = mutableSetOf<Int>()
    /** Per-sense per-example translation cache — async ML-Kit results
     *  land here so re-renders after ×-driven removals keep them. */
    private val exampleTranslationCache = mutableMapOf<Pair<Int, Int>, String>()
    /** Tatoeba "More examples" pairs (set after [TatoebaClient.fetch]
     *  resolves). Null = not yet fetched / unsupported / fetch failed. */
    private var tatoebaPairs: List<TatoebaClient.SentencePair>? = null

    /** Number of sentence-translation fetches currently in flight — a
     *  counter (edits can overlap two coroutines). Drives the Save
     *  button's left "fields loading" indicator. */
    private var translationFillCount: Int = 0

    /** Number of word-lookup fetches currently in flight. */
    private var wordsFillCount: Int = 0

    /** Host-view teardown. [releasePin] is the host's finality decision for
     *  the screenshot pin (the same clause as the game-audio snapshot;
     *  see [WordAnkiReviewSheet]'s onDestroyView). The content view's own
     *  release runs with the same verdict. */
    fun release(releasePin: Boolean) {
        definitionsDoc?.release()
        definitionsDoc = null
        definitionsPlaceholder = null
        definitionsCard = null
        wordNotesField = null
        sentenceExampleGroup = null
        sentenceExampleCard = null
        moreExamplesGroup = null
        moreExamplesBody = null
        wordReadingView = null
        screenshotGroup?.release()
        screenshotGroup = null
        deckSubtitleView = null
        sendButton = null
        screenshot?.release(ctx, final = releasePin)
        screenshot = null
        wordAudioHandle?.release()
        wordAudioHandle = null
        contentView?.release(deleteSnapshotFile = releasePin)
        contentView = null
    }

    /** The host is foregrounded again (picker round-trips) — forward to
     *  the sentence content's snapshot re-activation. */
    fun onHostResumed() {
        contentView?.onHostResumed()
    }

    /** Persist the content's launch-state bundle + game-audio cell for a
     *  saved-state destroy (fragment hosting; the workspace never calls). */
    fun saveState(outState: Bundle) {
        contentArgs?.let { outState.putBundle(STATE_CONTENT_ARGS, it) }
        contentView?.saveState(outState)
    }

    fun bind(root: View, savedInstanceState: Bundle?) {
        rootView = root
        val word           = args.getString(ARG_WORD) ?: return
        val reading        = args.getString(ARG_READING) ?: ""
        val pos            = args.getString(ARG_POS) ?: ""
        val fallbackDefinition = args.getString(ARG_DEFINITION) ?: ""
        val freqScore      = args.getInt(ARG_FREQ_SCORE, 0)
        val isCommon       = args.getBoolean(ARG_IS_COMMON, false)
        // The screenshot from args, every bind: a fresh open pins the fixed
        // cache filename a capture during this editor's lifetime would
        // overwrite and writes the pin back; a saved-state recreation adopts
        // the pin and the crop written back with it, or finds the removal.
        screenshot = AnkiScreenshotState.open(ctx, args)

        val sentenceOriginal    = args.getString(ARG_SENTENCE_ORIGINAL)
        val sentenceTranslation = args.getString(ARG_SENTENCE_TRANSLATION) ?: ""
        // The single shared gate every review-editor entry point funnels
        // through. A "sentence" that is just the headword adds nothing over
        // the word card, so treat it as no-sentence: word-only, no toggle.
        val meaningfulSentence  = sentenceOriginal?.takeUnless { sentenceIsJustTheWord(it, word) }
        val hasSentenceData     = meaningfulSentence != null

        val sourceLangId = SourceLangId.fromCode(args.getString(ARG_SOURCE_LANG)) ?: SourceLangId.JA

        // Curation sets always start empty — a rebuild is a new editor
        // instance (the old sheet's per-instance semantics).
        removedSenses.clear()
        removedImported.clear()
        removedExamples.clear()
        removedTatoebaIdx.clear()
        sentenceExampleRemoved = false
        // Both modes possible → seed from the remembered preference (the
        // toggle below writes it back); word-only editors stay word and
        // never touch the preference.
        isSentenceMode = hasSentenceData &&
            Prefs(ctx).ankiPreferredCardMode == CardMode.SENTENCE

        titleView = root.findViewById(R.id.tvWordAnkiSheetTitle)
        toggleHost = root.findViewById(R.id.wordAnkiToolbarToggle)

        if (hasSentenceData) {
            titleView.isGone = true
            toggleHost.isVisible = true
            buildAnkiModeToggle(
                container = toggleHost,
                leftLabel = ctx.getString(R.string.anki_mode_sentence),
                rightLabel = ctx.getString(R.string.anki_mode_word),
                leftActive = isSentenceMode,
            ) { leftSelected ->
                setMode(sentenceMode = leftSelected)
                // An explicit flip is the user's new default — for this
                // editor's next open AND the one-tap long-press route.
                Prefs(ctx).ankiPreferredCardMode =
                    if (leftSelected) CardMode.SENTENCE else CardMode.WORD
            }
        }

        val deckHost = root.findViewById<LinearLayout>(R.id.wordAnkiDeckHost)
        sentenceContainer = root.findViewById(R.id.wordAnkiSentenceHost)
        wordContainer = root.findViewById(R.id.wordAnkiWordHost)
        sentenceContainer.visibility = if (isSentenceMode) View.VISIBLE else View.GONE
        wordContainer.visibility = if (isSentenceMode) View.GONE else View.VISIBLE

        deckSubtitleView = root.findViewById(R.id.tvWordAnkiSendSubtitle)
        addAnkiSection(
            ctx, scope,
            parent = deckHost,
            openDeckPicker = host::openDeckPicker,
            openCardTypePicker = host::openCardTypePicker,
            onDeckChanged = { refreshDeckSubtitle() },
            onCardTypeChanged = { /* no visible affordance reflects card type */ },
        )
        refreshDeckSubtitle()

        buildWordContent(wordContainer, word, reading, pos, fallbackDefinition,
            freqScore, isCommon, sourceLangId)

        if (hasSentenceData) {
            // The card's own word, when its opener keyed one: resolved once,
            // then placed into every list of rows the content shows, so a
            // card made for a word the sentence's analysis read as another
            // (弾く in 弾けた, read as 弾ける) is still for that word.
            cardTarget = args.getCardTarget()?.let { target ->
                scope.async { resolveCardTarget(ctx, sourceLangId, word, target) }
            }
            // The content's launch state: fresh at first bind, the persisted
            // bundle (carrying applied translation/words + the pinned
            // screenshot) on a saved-state recreation.
            val restoredArgs = savedInstanceState?.getBundle(STATE_CONTENT_ARGS)
            val cArgs = restoredArgs ?: run {
                val sentenceWords = buildWordEntries(args)
                SentenceAnkiContentView.buildArgs(
                    meaningfulSentence, sentenceTranslation, sentenceWords,
                    targetWord = word, sourceLangId = sourceLangId,
                    // wordsLoading = true tells the content "we'll call
                    // applyWords later" so the empty list renders as
                    // "Looking up words…" instead of zero rows.
                    wordsLoading = sentenceWords.isEmpty(),
                    audioAnchorMs = args.takeIf { it.containsKey(ARG_AUDIO_ANCHOR_MS) }
                        ?.getLong(ARG_AUDIO_ANCHOR_MS),
                    // The opener's note is about this card's word, so the
                    // sentence card for the word starts with it as the
                    // word card does.
                    notes = args.getAnkiNotes(),
                )
            }
            contentArgs = cArgs
            // What a fill translates the card's sentence within, as its
            // Original reads at the fill: the launch sentence's screen text
            // as the opener carried it, by the one rule for a card's edits.
            val launchScreenText = args.getString(ARG_SENTENCE_SCREEN_TEXT)
            fun screenTextOf(sentence: String): String? =
                SentenceScreenText.ofCardOriginal(sentence, meaningfulSentence, launchScreenText)
            val contentRoot = LayoutInflater.from(ctx)
                .inflate(R.layout.fragment_sentence_anki_content, sentenceContainer, false)
                    as LinearLayout
            val content = SentenceAnkiContentView(ctx, scope, cArgs, ContentHost(), screenshot = screenshot)
            contentView = content
            sentenceContainer.addView(contentRoot)
            content.buildInto(contentRoot, savedInstanceState)
            // The Word tab's Sentence group reads this content, which now
            // holds its sentence.
            refreshSentenceExample()
            content.onOriginalCommitted = { newOriginal ->
                // The word tab's note is the same answer the sentence tab
                // just let go of, about the word in the sentence edited
                // away: it follows the one rule, on this tab's box and
                // this binder's args.
                dropNoteOfEditedSentence(args, wordNotesField)
                // Edited text is NOT the deferred capture's text — never pass
                // the pending here (resolveAnkiTranslation's caller contract).
                launchTranslationFill(newOriginal, screenTextOf(newOriginal))
                launchWordsFill(newOriginal, "")
            }

            // The launcher's deferred pending (if any) rides the args — a
            // fill for the launch sentence then COMPLETES the deferred
            // capture (History rows fill too) instead of translating around it.
            @Suppress("DEPRECATION")
            val launchPending = args.getSerializable(ARG_SENTENCE_PENDING)
                as? com.playtranslate.model.PendingTranslation

            // Fill in any missing pieces asynchronously (fresh binds — a
            // restored bundle carries whatever was applied, and resumes only
            // the fills it was saved in the middle of, for the sentence it
            // shows).
            if (restoredArgs == null) {
                if (sentenceTranslation.isBlank()) {
                    launchTranslationFill(meaningfulSentence, screenTextOf(meaningfulSentence), launchPending)
                }
                if (args.getStringArray(ARG_SENTENCE_WORDS).isNullOrEmpty()) {
                    launchWordsFill(meaningfulSentence, word)
                } else {
                    placeCardTarget(meaningfulSentence, word)
                }
            } else {
                // The sentence the restored content shows: the launch one, or
                // an Original edit committed over it, whose fills carry no
                // pending and select no target, as the edit's own refill does.
                val shown = SentenceAnkiContentView.originalOf(restoredArgs)
                val edited = shown != meaningfulSentence
                val shownTarget = if (edited) "" else word
                if (SentenceAnkiContentView.translationOf(restoredArgs).isBlank()) {
                    launchTranslationFill(shown, screenTextOf(shown), if (edited) null else launchPending)
                }
                if (SentenceAnkiContentView.wordsFillOwed(restoredArgs)) {
                    // Saved mid-fill: the restored args owe the words, so resume.
                    launchWordsFill(shown, shownTarget)
                } else {
                    // Restored rows keep the card's word but not the text it
                    // was found as, nor its senses (the args carry neither):
                    // the placement swaps the resolved row back in. Rows saved
                    // before a placement landed get their first one here.
                    placeCardTarget(shown, shownTarget)
                }
            }
        }

        // Kick off the same dictionary lookup the Word Detail page does.
        // Once it lands we replace the loading placeholder in the
        // Definitions card with per-sense rows. The flat ARG_DEFINITION
        // string remains a fallback for failure / offline / miss paths.
        scope.launch {
            runDictionaryLookup(word, reading.takeIf { it.isNotBlank() }, sourceLangId)
        }

        val sendBtn = root.findViewById<FrameLayout>(R.id.btnWordAnkiSend)
        sendButton = AnkiSendButton(sendBtn)
        // launchTranslationFill / launchWordsFill above incremented
        // the in-flight counters before sendButton existed; apply them
        // now so the left indicator reflects current state.
        refreshFillingPendingIndicator()
        sendBtn.setOnClickListener {
            // The app and its deck as they are at this tap: what the card
            // goes to, whatever is chosen while it is being made.
            val deck = Prefs(ctx).ankiDeckTarget
            if (!deck.hasDeck) {
                Toast.makeText(ctx, ctx.getString(R.string.anki_no_deck_selected), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            sendButton?.setLoading(true)
            scope.launch {
                if (isSentenceMode) {
                    sendSentenceToAnki(deck)
                } else {
                    sendWordToAnki(word, reading, pos,
                        fallbackDefinition, freqScore, deck, sourceLangId)
                }
            }
        }
    }

    /** The sentence content's side of this binder. */
    private inner class ContentHost : SentenceAnkiContentView.Host {
        override val isAlive: Boolean get() = host.isAlive

        override suspend fun awaitEnterSettled() = host.awaitEnterSettled()

        override fun openAudioPicker(intent: Intent, onPicked: (AudioSelection) -> Unit) =
            host.openAudioPicker(intent, onPicked)

        override fun openScreenshotCrop(state: AnkiScreenshotState) =
            host.openScreenshotCrop(state)

        override fun onControlGone(next: View) = host.onControlGone(next)
    }

    private fun setMode(sentenceMode: Boolean) {
        isSentenceMode = sentenceMode
        sentenceContainer.visibility = if (sentenceMode) View.VISIBLE else View.GONE
        wordContainer.visibility = if (sentenceMode) View.GONE else View.VISIBLE
        // The Sentence tab may have changed the sentence the Word tab's
        // group shows.
        if (!sentenceMode) refreshSentenceExample()
    }

    // ── Headword + Definitions + Screenshot (Word mode) ─────────────────

    private fun buildWordContent(
        parent: LinearLayout,
        word: String,
        reading: String,
        pos: String,
        fallbackDefinition: String,
        freqScore: Int,
        isCommon: Boolean,
        sourceLangId: SourceLangId,
    ) {
        val density = ctx.resources.displayMetrics.density

        // ── Headword block (no group card). ──────────────────────────
        val header = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((4 * density).toInt(), (12 * density).toInt(),
                (4 * density).toInt(), (12 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }
        val headwordFace = if (sourceLangId == SourceLangId.JA)
            Typeface.SERIF
        else
            Typeface.create("sans-serif-medium", Typeface.NORMAL)
        header.addView(TextView(ctx).apply {
            text = word
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 32f)
            setTextColor(ctx.themeColor(R.attr.ptText))
            setTypeface(headwordFace, Typeface.BOLD)
            letterSpacing = -0.02f
            // A long press on the title copies the word, as on the word's
            // page ([WordDetailBinder]).
            setOnLongClickListener {
                copyToClipboard(ctx, word)
                true
            }
        })
        // Reading line — plain at first, then re-rendered with its pitch-accent
        // contour once the async lookup resolves the entry.
        val readingView = TextView(ctx).apply {
            text = reading
            textSize = 16f
            setTextColor(ctx.themeColor(R.attr.ptTextMuted))
            isVisible = reading.isNotBlank() && reading != word
            // A long press copies the kana the line shows, without the
            // accent's numbers: the reading, or the word itself where a
            // kana word's accent is drawn on it ([applyWordReadingPitch]).
            setOnLongClickListener {
                copyToClipboard(ctx, reading.ifBlank { word })
                true
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).also { it.topMargin = (8 * density).toInt() }
        }
        wordReadingView = readingView
        header.addView(readingView)
        // Apply now in case the entry already resolved (rebuilds); a no-op on
        // first build, where the async lookup calls it again once it lands.
        applyWordReadingPitch(word, reading)
        if (isCommon || freqScore > 0) {
            val badgeRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).also { it.topMargin = (12 * density).toInt() }
            }
            if (isCommon) {
                badgeRow.addView(TextView(ctx).apply {
                    text = ctx.getString(R.string.word_detail_common)
                    textSize = 11f
                    setTextColor(ctx.themeColor(R.attr.ptAccent))
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                    setBackgroundResource(R.drawable.bg_word_common_pill)
                    setPadding((10 * density).toInt(), (3 * density).toInt(),
                        (10 * density).toInt(), (3 * density).toInt())
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).also { it.marginEnd = (6 * density).toInt() }
                })
            }
            if (freqScore > 0) {
                val accent = ctx.themeColor(R.attr.ptAccent)
                val outline = ctx.themeColor(R.attr.ptOutline)
                val starsRow = LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val filled = freqScore.coerceIn(0, 5)
                for (i in 0 until 5) {
                    val isFilled = i < filled
                    starsRow.addView(TextView(ctx).apply {
                        text = if (isFilled) "★" else "☆"
                        textSize = 13f
                        setTextColor(if (isFilled) accent else outline)
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                        ).also { it.marginEnd = (1 * density).toInt() }
                    })
                }
                badgeRow.addView(starsRow)
            }
            header.addView(badgeRow)
        }
        if (pos.isNotBlank()) {
            header.addView(TextView(ctx).apply {
                text = pos.uppercase(Locale.ROOT)
                textSize = 10f
                isAllCaps = true
                letterSpacing = 0.12f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(ctx.themeColor(R.attr.ptTextMuted))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).also { it.topMargin = (10 * density).toInt() }
            })
        }
        parent.addView(header)

        // ── Audio group: the headword's pronunciation, attached as [sound:].
        //    Multi-source (Commons recordings → TTS) via the same picker the
        //    sentence tab uses; the preview chip plays the cell's selection. ──
        wordAudioHandle = addAnkiAudioSection(
            ctx, scope,
            parent = parent,
            lang = sourceLangId,
            rowLabel = word,
            // Preview text feeds the legacy TTS-only chip path; in selection
            // mode the resolver does its own text prep. Kept so the audition
            // matches the card's audio for the kana reading (JA; see ttsTextForWord).
            previewText = { ttsTextForWord(word, reading.ifBlank { null }, sourceLangId) },
            initialChecked = Prefs(ctx).ankiWordAudioEnabled,
            onCheckedChange = { Prefs(ctx).ankiWordAudioEnabled = it },
            selection = { wordSelection },
            audioRequest = { AudioRequest.word(word, reading.ifBlank { null }, sourceLangId) },
            onVoicePillTap = { launchWordAudioPicker(word, reading) },
        )

        // ── Definitions group. The resolve and this card build race in
        //    BOTH orders — a card built AFTER the resolve must render
        //    immediately, or the placeholder stands forever.
        ankiGroupHeader(parent, ctx.getString(R.string.anki_group_definitions))
        val defCard = ankiGroupCard(parent)
        definitionsCard = defCard
        if (resolvedEntry != null) {
            rebuildDefinitions()
        } else {
            definitionsPlaceholder = buildLoadingDefinitionsRow(fallbackDefinition).also { defCard.addView(it) }
        }

        // ── Notes, under the definitions: the user's own note for this
        //    card, starting with what the opener had to say of the word
        //    ([putAnkiNotes]). "More examples" arrives later and inserts
        //    itself above the screenshot group, so the tab reads
        //    Definitions, Notes, Sentence, More examples, Screenshot.
        wordNotesField = addAnkiNotesSection(parent, R.id.etAnkiWordNotes, args.getAnkiNotes(), host::onControlGone)

        // ── Sentence group: the sentence the word came with, the card's
        //    first example. Its place is made here; the sentence content
        //    it reads is built after this tab ([refreshSentenceExample]),
        //    and an editor with no sentence leaves it gone.
        sentenceExampleGroup = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
            isGone = true
        }.also { group ->
            ankiGroupHeader(group, ctx.getString(R.string.anki_group_sentence))
            sentenceExampleCard = ankiGroupCard(group)
            parent.addView(group)
        }

        // ── Screenshot group (when present): follows the shared state. ──
        screenshot?.let { s ->
            screenshotGroup = addAnkiScreenshotGroup(parent, ctx, scope, s) { host.openScreenshotCrop(s) }
        }
    }

    /**
     * Re-renders the word-tab reading line with its pitch-accent contour,
     * reusing the word-detail header's display ([buildPitchAnnotatedReading]).
     * Reads pitch from the same resolved headword the generated card uses, so
     * the screen and the card agree. Kana-only headwords carry no separate
     * reading but may still have pitch, so the kana is repeated as the contour
     * surface. No-op in sentence mode (the view is null) or with no pitch data
     * (the plain reading built in [buildWordContent] stands).
     */
    private fun applyWordReadingPitch(word: String, reading: String) {
        val view = wordReadingView ?: return
        val pitch = resolvedEntry?.headwordDisplay(word)?.pitch.orEmpty()
        if (pitch.isEmpty()) return
        val pitchKana = reading.takeIf { it.isNotBlank() }
            ?: word.takeIf { word.all(Deinflector::isKana) }
            ?: return
        val density = view.resources.displayMetrics.density
        view.text = buildPitchAnnotatedReading(pitchKana, pitch)
        // Headroom for the overline band — PitchAccentSpan leaves FontMetrics
        // alone by contract; the vertical header absorbs it as top padding.
        view.setPadding(0, (8 * density).toInt(), 0, 0)
        view.isVisible = true
    }

    /** Placeholder row shown in the Definitions card while the async
     *  dictionary lookup is in flight. Falls back to the flat
     *  ARG_DEFINITION string so the user always sees *something* without
     *  waiting on the resolver. */
    private fun buildLoadingDefinitionsRow(fallback: String): View {
        val density = ctx.resources.displayMetrics.density
        return TextView(ctx).apply {
            text = placeholderText(fallback)
            textSize = 14f
            setTextColor(ctx.themeColor(R.attr.ptTextMuted))
            setLineSpacing(0f, 1.4f)
            setPadding((16 * density).toInt(), (12 * density).toInt(),
                (16 * density).toInt(), (12 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }
    }

    /** The placeholder's line: [fallback] when the opener handed one in,
     *  else that the lookup is running, or once it found no entry
     *  ([lookupMissed]) that there are no definitions. */
    private fun placeholderText(fallback: String): String = fallback.ifBlank {
        ctx.getString(if (lookupMissed) R.string.word_detail_no_definitions else R.string.words_loading)
    }

    // ── Dictionary lookup + per-sense rendering ─────────────────────────

    private suspend fun runDictionaryLookup(
        word: String,
        readingHint: String?,
        sourceLangId: SourceLangId,
    ) {
        val appCtx = ctx.applicationContext
        val prefs = Prefs(appCtx)
        val targetLangCode = prefs.targetLang
        moreExamplesSourceLang = sourceLangId.code
        moreExamplesTargetLang = targetLangCode
        val engine = SourceLanguageEngines.get(appCtx, sourceLangId)
        val targetGlossDb = TargetGlossDatabaseProvider.get(appCtx, targetLangCode)
        val enToTargetWrapper = OfflineFallbackTranslators.forTarget(targetLangCode)
        val charConverter = ChineseScriptConverter.forTarget(targetLangCode, prefs.targetChineseVariant)
        val resolver = DefinitionResolver(
            engine, targetGlossDb,
            OfflineFallbackTranslators.forPair(engine.profile.translationCode, targetLangCode),
            targetLangCode,
            enToTargetWrapper,
            charConverter,
        )
        android.util.Log.i(LOOKUP_TAG, "lookup start: '$word' reading=$readingHint lang=$sourceLangId")
        val defResult = withContext(Dispatchers.IO) { resolver.lookup(word, readingHint) }
        // Everything below touches the view tree (pitch line, definitions
        // rebuild, the definitions page) — hold it out of the entrance window.
        host.awaitEnterSettled()
        val response = defResult?.response
        val entries = response?.entries.orEmpty()
        val entry = entries.firstOrNull()
        if (!host.isAlive || entry == null) {
            // Field-trace: the exact outcome must name its cause in the log.
            android.util.Log.i(
                LOOKUP_TAG,
                "lookup DEAD-END: '$word' isAlive=${host.isAlive} entries=${entries.size} " +
                    "result=${defResult?.javaClass?.simpleName}",
            )
            // No entry for the word (one no dictionary lists, whose card
            // goes with no definition): the placeholder stops saying the
            // lookup is running, and so does one built after this.
            if (host.isAlive) {
                lookupMissed = true
                (definitionsPlaceholder as? TextView)?.text =
                    placeholderText(args.getString(ARG_DEFINITION).orEmpty())
            }
            return
        }
        resolvedEntry = entry
        resolvedEntries = entries
        resolvedFlatSenses = entries.flatMap { it.senses }
        resolvedDefResult = defResult
        // Structured-glossary payload for the CARD html (v005): fetched in
        // the same resolve, so the synchronous send-time builders can use
        // it. Null (flat dicts, styling off) leaves the flat text path.
        resolvedStyled = fetchYomitanStyledData(
            appCtx,
            (SourceLangId.fromCode(args.getString(ARG_SOURCE_LANG)) ?: SourceLangId.JA)
                .yomitanConsumingLang(),
            entry.importedSenses,
        )
        // Now that the headword resolved, light up the reading's pitch contour.
        applyWordReadingPitch(word, readingHint.orEmpty())

        // Seed the translation cache with stored pack translations for
        // target=en; ML-Kit fallback fills the rest in below. Indexed by
        // flat sense position so it lines up with the renderer.
        if (targetLangCode == "en") {
            resolvedFlatSenses.forEachIndexed { sIdx, s ->
                s.examples.forEachIndexed { eIdx, ex ->
                    if (ex.translation.isNotBlank()) {
                        exampleTranslationCache[sIdx to eIdx] = ex.translation
                    }
                }
            }
        }
        android.util.Log.i(
            LOOKUP_TAG,
            "lookup done: '$word' senses=${resolvedFlatSenses.size} " +
                "imported=${entry.importedSenses.sumOf { it.senses.size }} " +
                "styled=${resolvedStyled?.structured?.size ?: 0} -> rebuild",
        )
        rebuildDefinitions()

        if (targetLangCode != "en") {
            scope.launch {
                val translated = runCatching {
                    withContext(Dispatchers.IO) { resolver.translateExamples(response!!) }
                }.getOrNull() ?: return@launch
                if (!host.isAlive) return@launch
                translated.forEachIndexed { sIdx, perSense ->
                    perSense.forEachIndexed { eIdx, tr ->
                        if (tr.isBlank()) return@forEachIndexed
                        exampleTranslationCache[sIdx to eIdx] = tr
                    }
                }
                rebuildDefinitions()
            }
        }

        // Tatoeba "More examples" — only when the API supports the pair.
        if (TatoebaClient.supports(moreExamplesSourceLang, moreExamplesTargetLang)) {
            ensureMoreExamplesPlaceholder()
            scope.launch {
                val lookupWord = entry.headwords.firstOrNull()?.written ?: entry.slug
                val pairs = TatoebaClient.fetch(
                    word = lookupWord,
                    sourceLang = moreExamplesSourceLang,
                    targetLang = moreExamplesTargetLang,
                )
                if (!host.isAlive) return@launch
                // When Tatoeba returns nothing (no results / network), fall
                // back to the entry's per-sense examples. Wiktionary stores
                // translations in English; for target≠en we ML-translate
                // them in parallel before showing.
                val effective = if (!pairs.isNullOrEmpty()) pairs
                else {
                    val raw = entries
                        .flatMap { it.senses }
                        .flatMap { it.examples }
                        .filter { it.text.isNotBlank() }
                    when {
                        raw.isEmpty() -> null
                        targetLangCode == "en" || enToTargetWrapper == null ->
                            raw.map { TatoebaClient.SentencePair(it.text, it.translation) }
                        else -> withContext(Dispatchers.IO) {
                            raw.map { ex ->
                                async {
                                    val translated = if (ex.translation.isBlank()) ""
                                    else try {
                                        enToTargetWrapper.translate(ex.translation)
                                    } catch (e: kotlin.coroutines.cancellation.CancellationException) {
                                        throw e
                                    } catch (_: Exception) {
                                        ex.translation
                                    }
                                    TatoebaClient.SentencePair(ex.text, translated)
                                }
                            }.awaitAll()
                        }
                    }
                }
                // Localize Tatoeba / fallback example targets to the chosen
                // Traditional variant (this path bypasses DefinitionResolver).
                val localized = charConverter?.let { c ->
                    effective?.map { it.copy(target = c.convert(it.target)) }
                } ?: effective
                tatoebaPairs = localized
                applyMoreExamples(localized)
            }
        }
    }

    /**
     * Redraws the Definitions card from the resolved entry, the current
     * removal sets and the latest cached example translations. Called both
     * on initial paint and after every × tap so the visible state stays
     * in sync. The card is one definitions document: a change that keeps
     * the same rows (an example gone, a translation landed) patches them,
     * a sense gone is a new row set of the same page.
     */
    private fun rebuildDefinitions() {
        val entry = resolvedEntry ?: return
        val card = definitionsCard ?: return
        val rows = definitionRows(entry)
        val language = (SourceLangId.fromCode(args.getString(ARG_SOURCE_LANG)) ?: SourceLangId.JA)
            .yomitanConsumingLang()
        definitionsPlaceholder?.let { card.removeView(it) }
        definitionsPlaceholder = null
        if (rows.isEmpty()) {
            // The word has no definition to show. (An imported-only word
            // HAS definitions and never lands here.)
            definitionsDoc?.setRows(emptyList(), language)
            definitionsPlaceholder = buildLoadingDefinitionsRow("").also { card.addView(it) }
            return
        }
        val doc = definitionsDoc ?: DefinitionDocument(
            ctx, card, scope,
            theme = { cardDocTheme(ctx, DEFINITIONS_BASE_PX) },
            onAction = ::onDefinitionAction,
        ).also { definitionsDoc = it }
        doc.setRows(rows, language)
    }

    /**
     * The card's rows as they stand, in the user's dictionary order: the
     * imported dictionaries above the built-in one as a block, a row per
     * kept sense, the imported dictionaries below it as a second block
     * ([importedRowsAround]). Sets [rowRemovalAllowed], the one count over
     * imported and pack rows together that decides whether any × is drawn:
     * the last row standing, of either kind, can never be removed, so the
     * card never goes empty.
     */
    private fun definitionRows(entry: DictionaryEntry): List<DefRow> {
        val flatSenses = resolvedFlatSenses
        val defResult = resolvedDefResult
        val translatedDefs = when (defResult) {
            is DefinitionResult.MachineTranslated -> defResult.translatedDefinitions
            is DefinitionResult.EnglishFallback -> defResult.translatedDefinitions
            else -> null
        }

        // Target-driven render path mirrors the word-detail page — for
        // non-English targets with a Native pack hit, iterate the target
        // pack's senses directly. removedSenses keys on the target sense
        // index in this mode; a binder instance never switches modes
        // mid-session, so the two index spaces don't collide.
        val nativeTargetSenses = (defResult as? DefinitionResult.Native)
            ?.targetSenses
            ?.sortedBy { it.senseOrd }
            ?.takeIf { it.isNotEmpty() }
        val isTargetDriven = moreExamplesTargetLang != "en" && nativeTargetSenses != null
        val visibleTarget = nativeTargetSenses.orEmpty().withIndex()
            .filter { (idx, _) -> idx !in removedSenses }

        val targetByOrd = if (defResult is DefinitionResult.Native)
            defResult.targetSenses.associateBy { it.senseOrd } else null
        val visibleSenses = flatSenses.withIndex().filter { (idx, s) ->
            s.targetDefinitions.isNotEmpty() && idx !in removedSenses
        }

        val importedTotal = entry.importedSenses.sumOf { it.senses.size }
        val visibleImported = (0 until importedTotal).count { it !in removedImported }
        val visiblePack = if (isTargetDriven) visibleTarget.size else visibleSenses.size
        rowRemovalAllowed = visibleImported + visiblePack > 1

        val rows = mutableListOf<DefRow>()
        // Imported term-dictionary definitions stand around the built-in
        // dictionary's senses, in the user's dictionary order, mirroring the
        // detail page and what WordCardDefinition puts on the card. They
        // curate like pack senses, keyed by their flat index across ALL the
        // groups ([removedImported]), which the block below the built-in
        // senses continues from its base.
        val (importedAbove, importedBelow) = importedRowsAround(
            entry.importedSenses, IMPORTED_ROW_ID, IMPORTED_BELOW_ROW_ID,
        ) { id, groups, base ->
            DefRow.Imported(
                id, groups, DefRow.SenseLook.SHEET,
                DefRow.Curation(removedImported.toSet(), rowRemovalAllowed, base),
            )
        }
        // A block whose every definition was taken off draws nothing.
        fun DefRow.Imported.hasKept(): Boolean {
            val base = curation?.base ?: 0
            return (base until base + groups.sumOf { it.senses.size }).any { it !in removedImported }
        }
        importedAbove?.takeIf { it.hasKept() }?.let { rows += it }

        /** [senseIndex] is the sense's index in its own space (see above):
         *  what its ✕ removes and what its examples are keyed under. */
        fun senseRow(
            senseIndex: Int,
            number: Int?,
            posLabels: List<String>,
            glosses: List<String>,
            misc: String?,
            examples: List<Example>,
        ) = DefRow.Sense(
            id = SENSE_ROW_PREFIX + senseIndex,
            number = number,
            pos = if (posLabels.isEmpty()) "" else ctx.localizePos(posLabels).uppercase(Locale.ROOT),
            gloss = glosses.joinToString("; "),
            misc = misc,
            examples = examples.withIndex()
                .filter { (eIdx, _) -> (senseIndex to eIdx) !in removedExamples }
                .map { (eIdx, ex) ->
                    DefRow.Example(
                        ex.text,
                        // Prefer the ML-Kit-translated text when present;
                        // otherwise fall back to the example's stored
                        // translation. Target-driven mode has no cache entry
                        // and relies on the stored target-pack
                        // Example.translation; entry-driven mode uses the
                        // cache once translateExamples lands.
                        exampleTranslationCache[senseIndex to eIdx] ?: ex.translation,
                        italic = false,
                        removeIndex = eIdx,
                    )
                },
            look = DefRow.SenseLook.SHEET,
            removable = rowRemovalAllowed,
        )

        if (isTargetDriven) {
            val fallbackPos = com.playtranslate.model.unambiguousFallbackPos(resolvedEntries)
            visibleTarget.forEachIndexed { displayIdx, (idx, target) ->
                rows += senseRow(
                    senseIndex = idx,
                    number = if (visibleTarget.size > 1) displayIdx + 1 else null,
                    posLabels = target.pos.filter { it.isNotBlank() }.takeIf { it.isNotEmpty() }
                        ?: fallbackPos,
                    glosses = target.glosses,
                    misc = ctx.renderMiscText(target.misc),
                    examples = target.examples,
                )
            }
        } else {
            visibleSenses.forEachIndexed { displayIdx, (flatIdx, sense) ->
                val target = targetByOrd?.get(flatIdx)
                rows += senseRow(
                    senseIndex = flatIdx,
                    number = if (visibleSenses.size > 1) displayIdx + 1 else null,
                    posLabels = (target?.pos ?: sense.partsOfSpeech).filter { it.isNotBlank() },
                    glosses = target?.glosses
                        ?: translatedDefs?.getOrNull(flatIdx)?.let { listOf(it) }
                        ?: sense.targetDefinitions,
                    misc = ctx.renderMiscText(sense.misc),
                    examples = sense.examples,
                )
            }
        }
        importedBelow?.takeIf { it.hasKept() }?.let { rows += it }
        return rows
    }

    /**
     * A × in the Definitions card. Every one arrives after the tap (it
     * crosses the page's bridge and a post), so two fast taps on different
     * rows can both be drawn against the state before either redraw: a row
     * removal re-checks [rowRemovalAllowed] here, or the second could take
     * the card's last row. The sets make a repeated tap a no-op.
     */
    private fun onDefinitionAction(row: DefRow, action: String) {
        val item = DefAction.removedItem(action)
        val changed = when (row) {
            is DefRow.Imported -> item != null && rowRemovalAllowed && removedImported.add(item)
            is DefRow.Sense -> {
                val senseIndex = row.id.removePrefix(SENSE_ROW_PREFIX).toIntOrNull() ?: return
                when {
                    item != null -> removedExamples.add(senseIndex to item)
                    action == DefAction.REMOVE -> rowRemovalAllowed && removedSenses.add(senseIndex)
                    else -> false
                }
            }
            else -> false
        }
        if (changed) rebuildDefinitions()
    }

    /** Plain "✕" of a More examples row. Pads to keep the hit target
     *  reasonable; no background of its own, so it stays subordinate to
     *  the content. */
    private fun buildPlainRemoveGlyph(
        ctx: Context,
        leadingMargin: Int = 0,
        onRemove: () -> Unit,
    ): TextView {
        val density = ctx.resources.displayMetrics.density
        return TextView(ctx).apply {
            text = "✕"
            textSize = 14f
            setTextColor(ctx.themeColor(R.attr.ptTextMuted))
            isClickable = true
            isFocusable = true
            contentDescription = ctx.getString(R.string.anki_word_remove_content_description)
            setPadding((10 * density).toInt(), (4 * density).toInt(),
                (10 * density).toInt(), (4 * density).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).also { it.marginStart = (leadingMargin * density).toInt() }
            setOnClickListener { onRemove() }
        }
    }

    // ── Tatoeba "More examples" ─────────────────────────────────────────

    /** Adds the More examples group (header + card with placeholder +
     *  attribution) to the word container if it isn't already there.
     *  Calling more than once is a no-op so we can lazily create it on
     *  first paint and re-use the same body on subsequent rebuilds. */
    private fun ensureMoreExamplesPlaceholder() {
        if (moreExamplesGroup != null) return
        val density = ctx.resources.displayMetrics.density
        val group = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }
        ankiGroupHeader(
            group,
            ctx.getString(R.string.word_detail_more_examples),
            ctx.getString(R.string.word_detail_group_tatoeba),
        )
        val card = ankiGroupCard(group)
        val body = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                (16 * density).toInt(), (14 * density).toInt(),
                (16 * density).toInt(), (14 * density).toInt(),
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }
        body.addView(TextView(ctx).apply {
            text = ctx.getString(R.string.word_detail_more_examples_loading)
            textSize = 13f
            setTextColor(ctx.themeColor(R.attr.ptTextMuted))
            setTypeface(null, Typeface.ITALIC)
        })
        card.addView(body)
        card.addView(buildTatoebaAttributionFooter())
        // Park the group just above the Screenshot group when one's
        // present; otherwise append to the bottom — the natural reading
        // order: Definitions → More examples → Screenshot.
        val anchor = screenshotGroup?.view?.takeIf { it.parent === wordContainer }
        if (anchor != null) {
            val anchorIdx = wordContainer.indexOfChild(anchor).coerceAtLeast(0)
            wordContainer.addView(group, anchorIdx)
        } else {
            wordContainer.addView(group)
        }
        moreExamplesGroup = group
        moreExamplesBody = body
    }

    private fun buildTatoebaAttributionFooter(): View {
        val density = ctx.resources.displayMetrics.density
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundResource(R.drawable.bg_word_tatoeba_attribution)
            setPadding(
                (16 * density).toInt(), (10 * density).toInt(),
                (16 * density).toInt(), (10 * density).toInt(),
            )
            isClickable = true
            isFocusable = true
            setOnClickListener {
                // NEW_TASK: the workspace host's context is no Activity.
                runCatching {
                    ctx.startActivity(
                        Intent(Intent.ACTION_VIEW, "https://tatoeba.org/".toUri())
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }
        row.addView(ImageView(ctx).apply {
            setImageResource(R.drawable.ic_open_in_new)
            setColorFilter(ctx.themeColor(R.attr.ptTextHint))
            layoutParams = LinearLayout.LayoutParams(
                (12 * density).toInt(), (12 * density).toInt(),
            ).also { it.marginEnd = (6 * density).toInt() }
        })
        row.addView(TextView(ctx).apply {
            text = ctx.getString(R.string.word_detail_tatoeba_attribution)
            textSize = 11f
            setTextColor(ctx.themeColor(R.attr.ptTextHint))
        })
        return row
    }

    /** Replaces the placeholder body with the supplied [pairs] (or an
     *  error/empty state). Each rendered row carries a × that drops just
     *  that example from the card without taking down the whole group. */
    private fun applyMoreExamples(pairs: List<TatoebaClient.SentencePair>?) {
        val body = moreExamplesBody ?: return
        val group = moreExamplesGroup ?: return
        val density = ctx.resources.displayMetrics.density
        body.removeAllViews()
        body.setPadding(0, 0, 0, 0)

        when {
            pairs == null -> {
                body.setPadding(
                    (16 * density).toInt(), (14 * density).toInt(),
                    (16 * density).toInt(), (14 * density).toInt(),
                )
                body.addView(TextView(ctx).apply {
                    text = ctx.getString(R.string.word_detail_more_examples_error)
                    textSize = 13f
                    setTextColor(ctx.themeColor(R.attr.ptTextHint))
                })
            }
            pairs.isEmpty() -> {
                group.isGone = true
            }
            else -> {
                val visible = pairs.withIndex()
                    .filter { (idx, _) -> idx !in removedTatoebaIdx }
                if (visible.isEmpty()) {
                    group.isGone = true
                    return
                }
                visible.forEachIndexed { displayIdx, indexed ->
                    val origIdx = indexed.index
                    val pair = indexed.value
                    if (displayIdx > 0) ankiInsetDivider(body, indentDp = 16)
                    body.addView(buildExampleRow(pair.source, pair.target) {
                        removedTatoebaIdx.add(origIdx)
                        applyMoreExamples(tatoebaPairs)
                    })
                }
            }
        }
    }

    /** The "More examples" rows the card carries: the fetched pairs less
     *  the ones removed by their ×. Empty until the fetch has landed. */
    private fun moreExamples(): List<CardExample> =
        tatoebaPairs.orEmpty()
            .filterIndexed { idx, _ -> idx !in removedTatoebaIdx }
            .map { CardExample(it.source, it.target) }

    // ── The word's own sentence ─────────────────────────────────────────

    /** The sentence a word card from this editor carries as its first
     *  example: what the Sentence tab holds now, its edits included, by
     *  the one rule ([WordCardExamples.wordCardSentence]). Null with no
     *  sentence content, or once its × was tapped. */
    private fun sentenceExample(): CardExample? {
        if (sentenceExampleRemoved) return null
        val data = contentView?.getCardData() ?: return null
        return WordCardExamples.wordCardSentence(
            data.source, data.target, args.getString(ARG_WORD).orEmpty(),
        )
    }

    /** Redraws the Word tab's Sentence group from [sentenceExample]: its
     *  one row, or the group gone with nothing to show. While the
     *  sentence's translation is still being fetched the row says so where
     *  the translation will stand. Called when what it reads may have
     *  changed: the content built, a translation fill started or landed,
     *  the tab shown again, the × tapped. */
    private fun refreshSentenceExample() {
        val group = sentenceExampleGroup ?: return
        val card = sentenceExampleCard ?: return
        card.removeAllViews()
        val example = sentenceExample()
        group.isGone = example == null
        if (example == null) return
        val translating = example.target.isEmpty() && translationFillCount > 0
        card.addView(
            buildExampleRow(
                source = example.source,
                target = when {
                    translating -> ctx.getString(R.string.status_translating)
                    else -> example.target.ifEmpty { null }
                },
                targetIsStatus = translating,
            ) {
                sentenceExampleRemoved = true
                refreshSentenceExample()
            },
        )
    }

    /** One example row of the Word tab: the sentence, its translation
     *  under it ([target], null for no line) and the × that takes the row
     *  off the card. [targetIsStatus] draws [target] as a status line
     *  rather than as text of the card. */
    private fun buildExampleRow(
        source: String,
        target: String?,
        targetIsStatus: Boolean = false,
        onRemove: () -> Unit,
    ): View {
        val density = ctx.resources.displayMetrics.density
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                (16 * density).toInt(), (12 * density).toInt(),
                (12 * density).toInt(), (12 * density).toInt(),
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f,
            )
        }
        col.addView(TextView(ctx).apply {
            text = source
            textSize = 15f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(ctx.themeColor(R.attr.ptText))
        })
        if (target != null) {
            col.addView(TextView(ctx).apply {
                text = target
                textSize = 13f
                setTextColor(ctx.themeColor(R.attr.ptTextMuted))
                if (targetIsStatus) setTypeface(null, Typeface.ITALIC)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).also { it.topMargin = (3 * density).toInt() }
            })
        }
        row.addView(col)
        row.addView(buildPlainRemoveGlyph(ctx, leadingMargin = 4, onRemove))
        return row
    }

    // ── Deck group ───────────────────────────────────────────────────────

    /** Updates the save button's "Deck: <name>" subtitle whenever the
     *  user picks a different deck. Plain `?attr/ptAccentOn` text — the
     *  button's accent background would swallow an accent-tinted span. */
    private fun refreshDeckSubtitle() {
        val sub = deckSubtitleView ?: return
        val deckName = Prefs(ctx).ankiDeckName.ifBlank { ctx.getString(R.string.anki_deck_row_empty) }
        sub.text = ctx.getString(R.string.anki_deck_label_format, deckName)
    }

    /** Fetch a sentence translation and push the result into the sentence
     *  content, via [resolveAnkiTranslation]: a deferred capture's
     *  [pending] runs the deferred completion (History rows fill,
     *  idempotently); everything else keeps
     *  [LastSentenceCache.awaitOrStartTranslation]'s coalescing. A null
     *  outcome surfaces the "Couldn't translate" placeholder. [screenText]
     *  is what [sentence] is translated within
     *  ([SentenceScreenText.ofCardOriginal]), null with none. */
    private fun launchTranslationFill(
        sentence: String,
        screenText: String?,
        pending: com.playtranslate.model.PendingTranslation? = null,
    ) {
        translationFillCount++
        refreshFillingPendingIndicator()
        // The Word tab's Sentence group shows the fill running, then what
        // it brought.
        refreshSentenceExample()
        scope.launch {
            try {
                val outcome = resolveAnkiTranslation(pending, sentence, screenText)
                contentView?.applyTranslation(sentence, outcome?.text)
            } finally {
                translationFillCount--
                refreshFillingPendingIndicator()
                refreshSentenceExample()
            }
        }
    }

    /** Fetch the sentence's per-word breakdown and push it into the
     *  sentence content, with the card's own word placed ([cardTarget]).
     *  Joins any in-flight word-lookup started by the drag controller's
     *  prefetch. The payload's surfaces map is paired with its results at
     *  the point the deferred completed — reading
     *  [LastSentenceCache.surfaceForms] separately would race live mode
     *  rotating the cache to a different sentence. The job replaces
     *  [wordsFillJob]; an earlier one is left to finish, and applyWords,
     *  which guards on the visible original, drops its rows. */
    private fun launchWordsFill(sentence: String, targetWord: String) {
        wordsFillCount++
        refreshFillingPendingIndicator()
        wordsFillJob = scope.launch {
            try {
                val payload = LastSentenceCache.awaitOrStartWordLookups(
                    ctx.applicationContext,
                    sentence,
                )
                val placed = withCardTarget(payload.toWordEntries(), cardTarget?.await(), sentence)
                contentView?.applyWords(sentence, placed.words, targetWord, placed.readingOverride)
            } finally {
                wordsFillCount--
                refreshFillingPendingIndicator()
            }
        }
    }

    /** Place the card's own word ([cardTarget]) into the rows the content
     *  shows without a fill (handed by the opener, or restored), when they
     *  lack it as found ([withCardTarget]); nothing when they carry it or the
     *  opener keyed no word. Replaces [wordsFillJob] as a fill does, so Save
     *  waits for it. */
    private fun placeCardTarget(sentence: String, targetWord: String) {
        val target = cardTarget ?: return
        wordsFillCount++
        refreshFillingPendingIndicator()
        wordsFillJob = scope.launch {
            try {
                val resolved = target.await()
                val content = contentView ?: return@launch
                val shown = content.wordEntries()
                val placed = withCardTarget(shown, resolved, sentence)
                if (placed.words != shown) {
                    content.applyWords(sentence, placed.words, targetWord, placed.readingOverride)
                }
            } finally {
                wordsFillCount--
                refreshFillingPendingIndicator()
            }
        }
    }

    /** Drives the small left spinner on the Save button. Visible whenever
     *  either of the async sentence-fill jobs is still running. Safe
     *  post-teardown — [sendButton] is null and the call no-ops. */
    private fun refreshFillingPendingIndicator() {
        sendButton?.setFillingPending(translationFillCount > 0 || wordsFillCount > 0)
    }

    /** Flat entries from the launch args (which carry no enrichment).
     *  Deliberately NOT enriched from [LastSentenceCache] here: these are
     *  flattened by [SentenceAnkiContentView.buildArgs] anyway, and the
     *  content's build supplies surfaces/pitch/senses from a
     *  sentence-GATED cache read — the ungated read this used to do could
     *  misattribute a rotated cache's data to this sentence. */
    private fun buildWordEntries(args: Bundle): List<SentenceAnkiHtmlBuilder.WordEntry> {
        val wordArr    = args.getStringArray(ARG_SENTENCE_WORDS) ?: return emptyList()
        val readingArr = args.getStringArray(ARG_SENTENCE_READINGS) ?: emptyArray()
        val meaningArr = args.getStringArray(ARG_SENTENCE_MEANINGS) ?: emptyArray()
        val freqArr    = args.getIntArray(ARG_SENTENCE_FREQ_SCORES) ?: IntArray(0)
        return wordArr.mapIndexed { i, w ->
            SentenceAnkiHtmlBuilder.WordEntry(
                w,
                readingArr.getOrElse(i) { "" },
                meaningArr.getOrElse(i) { "" },
                freqArr.getOrElse(i) { 0 },
            )
        }
    }

    // ── Send: word mode ──────────────────────────────────────────────────

    private suspend fun sendWordToAnki(
        word: String, reading: String, pos: String, fallbackDefinition: String,
        freqScore: Int, deck: AnkiDeckTarget, sourceLangId: SourceLangId,
    ) {
        // The screenshot's starting crop first: a Save tapped before the
        // screenshot has shown comes while the frame's search still runs,
        // and the attachment is read below at click time.
        screenshot?.awaitStartingCrop()
        // The Definition field is described as data and rendered by the
        // pipeline (WordCardDefinition) — the same builder one-tap uses,
        // fed here with the editor's curation. The examples go the same
        // way, as data ([WordSendInput.examples]): the sentence the word
        // came with, then the "More examples" rows left on the card.
        val definition = WordCardDefinition(
            fallback = args.getString(ARG_DEFINITION) ?: "",
            entry = resolvedEntry,
            entries = resolvedEntries,
            defResult = resolvedDefResult,
            targetLang = moreExamplesTargetLang,
            removedSenses = removedSenses.toSet(),
            removedImported = removedImported.toSet(),
            removedExamples = removedExamples.toSet(),
            exampleTranslations = exampleTranslationCache.toMap(),
        )
        // Pitch + per-dictionary frequencies for the structured path's
        // PITCH_POSITION / FREQUENCY_* sources, from the resolved entry's
        // headword matching this word (empty when no entry / no Yomitan data).
        val headword = resolvedEntry?.headwordDisplay(word)
        val input = WordSendInput(
            word = word,
            reading = reading,
            pos = pos,
            freqScore = freqScore,
            pitch = headword?.pitch.orEmpty(),
            frequencies = headword?.frequencies.orEmpty(),
            sourceLangId = sourceLangId,
            // Read at click time: a removal or a crop made since the editor
            // opened is what ships.
            screenshot = screenshot?.attachment,
            includeWordAudio = wordAudioHandle?.switch?.isChecked == true,
            notes = wordNotesField?.text?.toString().orEmpty(),
            // Multi-source selection (Commons-first → TTS) for the headword,
            // mirroring the sentence cell. Auto unless the user pinned a pick.
            wordSelection = wordSelection,
            definition = definition,
            // Read at click time, as the Sentence tab's own Save reads its
            // fields: an edit made there, or a translation that has landed
            // since, is what ships.
            examples = wordCardExamples(),
        )
        val result = ctx.sendWordCard(
            input, deck,
            oversizePrompt = { awaitOversizeConsent(ctx, host::presentAlert) },
            notesPrompt = { awaitNotesDropConsent(ctx, host::presentAlert) },
        )
        // NeedsMapping presentation is the host's (the Fragment wrapper's
        // mapping dialog / the workspace's mapping page).
        if (result is AnkiSendResult.NeedsMapping) {
            host.openFieldMapping(result.model, CardMode.WORD)
        }
        val shortfallRes = (result as? AnkiSendResult.Success)?.shortfallRes()
        applyAnkiSendResult(
            ctx, result,
            presentAlert = host::presentAlert,
            onSuccess = {
                shortfallRes?.let {
                    Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show()
                }
                host.dismiss()
            },
            onRestore = { sendButton?.setLoading(false) },
        )
    }

    /** The examples of a word card from this editor, in the card's order:
     *  the sentence the word came with ([sentenceExample]), then the "More
     *  examples" rows ([moreExamples]), each less what its × removed. */
    internal fun wordCardExamples(): List<CardExample> =
        listOfNotNull(sentenceExample()) + moreExamples()

    // ── Send: sentence mode ──────────────────────────────────────────────

    private suspend fun sendSentenceToAnki(deck: AnkiDeckTarget) {
        val content = contentView ?: run { sendButton?.setLoading(false); return }
        // Untrimmed game audio resolves here (the review nudge fires once);
        // false = the nudge held this Save — abort the send.
        if (!content.resolveGameAudioForSend()) {
            sendButton?.setLoading(false)
            return
        }
        // A card saved mid-fill would ship without its words table, or
        // without its own word placed.
        wordsFillJob?.join()
        // Nor without its starting crop: a Save tapped before the screenshot
        // has shown comes while the frame's search still runs.
        screenshot?.awaitStartingCrop()
        val input = content.getCardData().toSendInput(
            includeSentenceAudio = content.sentenceAudioEnabled,
            // The word editor's sentence tab carries the "More examples"
            // rows for the structured path, and not the sentence, which is
            // the card itself here. Built with inlineStyler since the
            // structured outputs have no surrounding <style> block.
            examplesHtml = WordCardExamples.rowsHtml(moreExamples(), inlineStyler),
        )
        val result = ctx.sendSentenceCard(
            input, deck,
            oversizePrompt = { awaitOversizeConsent(ctx, host::presentAlert) },
            notesPrompt = { awaitNotesDropConsent(ctx, host::presentAlert) },
        )
        if (result is AnkiSendResult.NeedsMapping) {
            host.openFieldMapping(result.model, CardMode.SENTENCE)
        }
        val shortfallRes = (result as? AnkiSendResult.Success)?.shortfallRes()
        applyAnkiSendResult(
            ctx, result,
            presentAlert = host::presentAlert,
            onSuccess = {
                shortfallRes?.let {
                    Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show()
                }
                host.onSentenceCardAdded()
                host.dismiss()
            },
            onRestore = { sendButton?.setLoading(false) },
        )
    }

    companion object {
        /** Field-trace tag for the definitions resolve — the loading
         *  placeholder's replacement rides this coroutine, and every way
         *  it can fail is otherwise silent. */
        private const val LOOKUP_TAG = "WordSheetLookup"

        /** The imported block's body text in the Definitions card, in sp;
         *  the sense rows carry their own sizes. */
        private const val DEFINITIONS_BASE_PX = 15f
        private const val IMPORTED_ROW_ID = "imported"

        /** The imported dictionaries the user's order puts below the
         *  built-in dictionary's senses ([importedRowsAround]). */
        private const val IMPORTED_BELOW_ROW_ID = "imported-below"

        /** A sense row's id is this and the sense's index in its own space
         *  (the target sense's in target-driven mode, the flat one's
         *  otherwise): what [onDefinitionAction] reads back. */
        private const val SENSE_ROW_PREFIX = "s"

        private const val STATE_CONTENT_ARGS = "word_anki_content_args"

        internal const val ARG_WORD            = "word"
        internal const val ARG_READING         = "reading"
        internal const val ARG_POS             = "pos"
        internal const val ARG_DEFINITION      = "definition"
        internal const val ARG_SCREENSHOT_PATH = AnkiScreenshotState.ARG_SCREENSHOT_PATH
        internal const val ARG_FREQ_SCORE      = "freq_score"
        internal const val ARG_IS_COMMON       = "is_common"
        internal const val ARG_SENTENCE_ORIGINAL     = "sentence_original"
        /** The screen text [ARG_SENTENCE_ORIGINAL] was cut from
         *  ([SentenceScreenText]); absent where the opener has none. */
        internal const val ARG_SENTENCE_SCREEN_TEXT  = "sentence_screen_text"
        internal const val ARG_SENTENCE_TRANSLATION  = "sentence_translation"
        internal const val ARG_SENTENCE_PENDING      = "sentence_pending"
        internal const val ARG_SENTENCE_WORDS        = "sentence_words"
        internal const val ARG_SENTENCE_READINGS     = "sentence_readings"
        internal const val ARG_SENTENCE_MEANINGS     = "sentence_meanings"
        internal const val ARG_SENTENCE_FREQ_SCORES  = "sentence_freq_scores"
        internal const val ARG_SOURCE_LANG     = "source_lang"
        internal const val ARG_AUDIO_ANCHOR_MS = "audio_anchor_ms"

        /** The launch-state bundle both hosts build (the old
         *  [WordAnkiReviewSheet.newInstance] shape). [target] is the card's
         *  own word as its opener found it in the sentence ([CardTarget]),
         *  read only alongside a sentence; null when the opener keys none.
         *  [notes] is the text both tabs' Notes boxes start with
         *  ([putAnkiNotes]): what the opener's explain question about the
         *  word brought, "" with none. [sentenceScreenText] is the screen
         *  text [sentenceOriginal] was cut from ([SentenceScreenText]),
         *  which the card's translation fills are made within; null, like
         *  [sentencePending], for an opener whose sentence has none. */
        fun buildArgs(
            word: String,
            reading: String,
            pos: String,
            definition: String,
            screenshotPath: String?,
            freqScore: Int = 0,
            isCommon: Boolean = false,
            sentenceOriginal: String? = null,
            sentenceTranslation: String? = null,
            sentenceWordResults: Map<String, Triple<String, String, Int>>? = null,
            sourceLangId: SourceLangId = SourceLangId.JA,
            sentencePending: com.playtranslate.model.PendingTranslation? = null,
            audioAnchorMs: Long? = null,
            target: CardTarget? = null,
            notes: String = "",
            sentenceScreenText: String? = null,
        ): Bundle = Bundle().apply {
            if (target != null) putCardTarget(target)
            putAnkiNotes(notes)
            putString(ARG_WORD, word)
            putString(ARG_READING, reading)
            putString(ARG_POS, pos)
            putString(ARG_DEFINITION, definition)
            putInt(ARG_FREQ_SCORE, freqScore)
            putBoolean(ARG_IS_COMMON, isCommon)
            if (screenshotPath != null) putString(ARG_SCREENSHOT_PATH, screenshotPath)
            if (sentenceOriginal != null) {
                putString(ARG_SENTENCE_ORIGINAL, sentenceOriginal)
                putString(ARG_SENTENCE_TRANSLATION, sentenceTranslation ?: "")
                // Only meaningful alongside its own sentenceOriginal, as
                // the pending below is.
                if (sentenceScreenText != null) {
                    putString(ARG_SENTENCE_SCREEN_TEXT, sentenceScreenText)
                }
                // Only meaningful alongside its own sentenceOriginal
                // (resolveAnkiTranslation's caller contract).
                if (sentencePending != null) {
                    putSerializable(ARG_SENTENCE_PENDING, sentencePending)
                }
                if (sentenceWordResults != null) {
                    putStringArray(ARG_SENTENCE_WORDS, sentenceWordResults.keys.toTypedArray())
                    putStringArray(ARG_SENTENCE_READINGS, sentenceWordResults.values.map { it.first }.toTypedArray())
                    putStringArray(ARG_SENTENCE_MEANINGS, sentenceWordResults.values.map { it.second }.toTypedArray())
                    putIntArray(ARG_SENTENCE_FREQ_SCORES, sentenceWordResults.values.map { it.third }.toIntArray())
                }
            }
            putString(ARG_SOURCE_LANG, sourceLangId.code)
            // Meaningful only alongside a sentence (the game-audio cell lives
            // in the sentence content), but stored unconditionally — the read
            // side gates on the content's presence.
            if (audioAnchorMs != null) putLong(ARG_AUDIO_ANCHOR_MS, audioAnchorMs)
        }
    }
}
