package com.playtranslate.ui

import android.app.Activity
import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import com.playtranslate.AnkiDeckTarget
import com.playtranslate.Prefs
import com.playtranslate.R
import com.playtranslate.applyAccentOverlay
import com.playtranslate.applyDialogEdgeToEdge
import com.playtranslate.audio.AudioSelection
import com.playtranslate.fullScreenDialogTheme
import com.playtranslate.language.SourceLangId
import com.playtranslate.translation.SentenceScreenText
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Sentence-only Anki review sheet (the in-app results page's card-level
 * "Add to Anki"). The card editor itself is a directly-hosted
 * [SentenceAnkiContentView] — shared with [WordAnkiReviewBinder]'s sentence
 * tab and the floating workspace's editor page; this DialogFragment keeps
 * the dialog window, the deck section, the screenshot pin, the lazy
 * translation and words fills (re-run for the new sentence when the user
 * commits an edited Original, as the word editor does), and the send.
 */
class AnkiReviewBottomSheet : DialogFragment() {

    private var deckSubtitleView: TextView? = null

    /** Controller for the Save button's idle ↔ loading swap. */
    private var sendButton: AnkiSendButton? = null

    private var contentView: SentenceAnkiContentView? = null

    /** The latest words fill (the lazy one at open, or the refill after an
     *  Original edit), while it runs — [sendToAnki] waits for it. */
    private var wordsFillJob: Job? = null

    /** The content's launch-state bundle — fresh at first creation, the
     *  persisted bundle on a saved-state recreation (applied translation
     *  survives; the old child-fragment auto-restore semantics). */
    private var contentArgs: Bundle? = null

    /** Optional listener called when this sheet is dismissed (used by
     *  [SentenceAnkiReviewActivity] to finish the host activity). */
    var onDismissListener: DialogInterface.OnDismissListener? = null

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        onDismissListener?.onDismiss(dialog)
    }

    override fun getTheme(): Int = fullScreenDialogTheme(requireContext())

    override fun onCreateDialog(savedInstanceState: Bundle?): android.app.Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        applyAccentOverlay(dialog.context.theme, requireContext())
        return dialog
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.bottom_sheet_anki_review, container, false)

    /** The card's screenshot (the pin, the crop, the removal), opened from
     *  the arguments at view creation and released with the teardown's
     *  finality verdict. */
    private var screenshot: AnkiScreenshotState? = null

    override fun onResume() {
        super.onResume()
        contentView?.onHostResumed()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        contentArgs?.let { outState.putBundle(STATE_CONTENT_ARGS, it) }
        contentView?.saveState(outState)
    }

    override fun onDestroyView() {
        deckSubtitleView = null
        sendButton = null
        val finalTeardown = isFinalMediaTeardown()
        context?.let { screenshot?.release(it, final = finalTeardown) }
        screenshot = null
        contentView?.release(deleteSnapshotFile = finalTeardown)
        contentView = null
        super.onDestroyView()
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setWindowAnimations(R.style.AnimSlideRight)
            applyDialogEdgeToEdge(this, requireContext())
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val sys = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(sys.left, sys.top, sys.right, maxOf(sys.bottom, ime.bottom))
            WindowInsetsCompat.CONSUMED
        }
        view.findViewById<View>(R.id.btnBackReview).setOnClickListener { dismiss() }

        val args = arguments ?: return
        val original       = args.getString(ARG_ORIGINAL) ?: ""
        val translation    = args.getString(ARG_TRANSLATION) ?: ""
        // The screenshot from args: a fresh open pins the fixed cache
        // filename (capture-d{id}.jpg) any capture taken while this sheet
        // is open overwrites and writes the pin back into args, so a
        // restored instance adopts the pin (and the crop written back with
        // it, or the removal) and releases it on final teardown instead of
        // leaving it for the stale sweep.
        screenshot = AnkiScreenshotState.open(requireContext(), args)
        val restoredContentArgs = savedInstanceState?.getBundle(STATE_CONTENT_ARGS)

        val words = mutableListOf<SentenceAnkiHtmlBuilder.WordEntry>()
        val wordArr    = args.getStringArray(ARG_WORDS) ?: emptyArray()
        val readingArr = args.getStringArray(ARG_READINGS) ?: emptyArray()
        val meaningArr = args.getStringArray(ARG_MEANINGS) ?: emptyArray()
        val freqArr    = args.getIntArray(ARG_FREQ_SCORES) ?: IntArray(0)
        // Surfaces (parallel to ARG_WORDS) + enrichment (keyed map) come from the
        // atomic snapshot the caller passed — never the live LastSentenceCache,
        // whose global fields may have rotated to another sentence by now (see
        // newInstance / LastSentenceCache.awaitOrStartWordLookups docs).
        val surfaceArr = args.getStringArray(ARG_SURFACES) ?: emptyArray()
        @Suppress("DEPRECATION", "UNCHECKED_CAST")
        val enrich = (args.getSerializable(ARG_ENRICHMENT) as? HashMap<String, WordEnrichment>)
            ?: hashMapOf()
        wordArr.forEachIndexed { i, w ->
            words.add(SentenceAnkiHtmlBuilder.WordEntry(
                w, readingArr.getOrElse(i) { "" },
                // Blank slot = sense-bearing word; the flat text re-derives
                // from the senses that crossed in ARG_ENRICHMENT.
                meaningFromTransport(meaningArr.getOrElse(i) { "" }, enrich[w]),
                freqArr.getOrElse(i) { 0 },
                surfaceForm = surfaceArr.getOrElse(i) { "" },
                pitch = enrich[w]?.pitch.orEmpty(),
                frequencies = enrich[w]?.frequencies.orEmpty(),
                isCommon = enrich[w]?.isCommon ?: false,
                senses = enrich[w]?.senses.orEmpty(),
            ))
        }

        val sourceLangId = SourceLangId.fromCode(args.getString(ARG_SOURCE_LANG)) ?: SourceLangId.JA

        val deckHost = view.findViewById<LinearLayout>(R.id.sentenceAnkiDeckHost)
        deckSubtitleView = view.findViewById(R.id.tvAnkiSendSubtitle)
        addAnkiSection(
            parent = deckHost,
            mode = CardMode.SENTENCE,
            onDeckChanged = { refreshDeckSubtitle() },
            onCardTypeChanged = { /* no visible affordance reflects card type */ },
        )
        refreshDeckSubtitle()

        // The sentence the card shows: the launch one, or on a restore an
        // Original edit committed over it, which the restored args carry.
        val shown = restoredContentArgs?.let { SentenceAnkiContentView.originalOf(it) } ?: original
        val shownTranslation =
            restoredContentArgs?.let { SentenceAnkiContentView.translationOf(it) } ?: translation

        // Handed no words for a real sentence: the launching result's word
        // lookups were deferred (its words card hidden) or are still
        // running, so the lazy words fill below supplies them. On restore
        // the restored args are the truth, and when they say a fill is owed
        // (saved mid-fill), the restore resumes it for the sentence they
        // show; Save's join covers the resumed job too.
        val fillWords = shown.isNotBlank() && (
            if (restoredContentArgs == null) words.isEmpty()
            else SentenceAnkiContentView.wordsFillOwed(restoredContentArgs)
        )

        // The card editor, hosted directly (the child-fragment hop is gone).
        val cArgs = restoredContentArgs ?: SentenceAnkiContentView.buildArgs(
            original, translation, words, sourceLangId = sourceLangId,
            // "Looking up words…" until applyWords, not a zero-word card.
            wordsLoading = fillWords,
            audioAnchorMs = args.takeIf { it.containsKey(ARG_AUDIO_ANCHOR_MS) }
                ?.getLong(ARG_AUDIO_ANCHOR_MS),
            notes = args.getAnkiNotes(),
        )
        contentArgs = cArgs
        val host = view.findViewById<ViewGroup>(R.id.sentenceAnkiFragmentHost)
        val contentRoot = LayoutInflater.from(requireContext())
            .inflate(R.layout.fragment_sentence_anki_content, host, false) as LinearLayout
        val content = SentenceAnkiContentView(
            requireContext(), viewLifecycleOwner.lifecycleScope, cArgs, ContentHost(),
            // Fresh bind: hand the rich entries (built from this sheet's own
            // atomic args) past buildArgs' flattening. On restore the
            // restored arrays are the truth — an edited sentence's rows may
            // have replaced these — so the build falls back to them plus the
            // sentence-gated cache read.
            initialWords = words.takeIf { restoredContentArgs == null },
            screenshot = screenshot,
        )
        contentView = content
        host.addView(contentRoot)
        content.buildInto(contentRoot, savedInstanceState)
        content.onOriginalCommitted = { newOriginal ->
            // Edited text is NOT the deferred capture's text — never pass
            // the pending here (resolveAnkiTranslation's caller contract).
            launchTranslationFill(newOriginal, pending = null)
            launchWordsFill(newOriginal)
        }

        val sendBtn = view.findViewById<FrameLayout>(R.id.btnSendToAnki)
        sendButton = AnkiSendButton(sendBtn)
        sendBtn.setOnClickListener {
            // The app and its deck as they are at this tap: what the card
            // goes to, whatever is chosen while it is being made.
            val deck = Prefs(requireContext()).ankiDeckTarget
            if (!deck.hasDeck) {
                Toast.makeText(requireContext(), getString(R.string.anki_no_deck_selected), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            sendButton?.setLoading(true)
            viewLifecycleOwner.lifecycleScope.launch {
                sendToAnki(deck)
            }
        }

        // A deferred capture's pending rides the args (see newInstance). It
        // is the launch sentence's, so only the launch-time fill gets it.
        @Suppress("DEPRECATION")
        val pending = args.getSerializable(ARG_PENDING_TRANSLATION)
            as? com.playtranslate.model.PendingTranslation

        // Lazy translation fill (mirror of the word editor's): a blank
        // incoming translation means the sheet was opened from a result whose
        // translation never ran — the hidden-section deferral — or hasn't
        // landed yet; a blank restored one, that it still hadn't, or that an
        // edit cleared it. Safe after restore too: applyTranslation guards on
        // the visible original and on user-touched state. An edited sentence
        // is not the capture's, so its fill carries no pending.
        if (shownTranslation.isBlank() && shown.isNotBlank()) {
            launchTranslationFill(shown, pending.takeIf { shown == original })
        }

        // Lazy words fill (mirror of the word editor's), owed per fillWords
        // above.
        if (fillWords) launchWordsFill(shown)
    }

    /** Fetch [sentence]'s translation and push it into the content, via
     *  [resolveAnkiTranslation]: a deferred capture's [pending] routes
     *  through the deferred completion (History rows fill, idempotently);
     *  null keeps [LastSentenceCache.awaitOrStartTranslation]'s coalescing.
     *  Failures are contained (null → applyTranslation renders the error
     *  variant without clobbering user edits), and applyTranslation drops
     *  a result for a sentence the user has since edited. The sentence is
     *  translated within what the card's Original, as it reads now, was
     *  cut from ([SentenceScreenText.ofCardOriginal]): the launch
     *  sentence's screen text, as the arguments carry it. */
    private fun launchTranslationFill(
        sentence: String,
        pending: com.playtranslate.model.PendingTranslation?,
    ) {
        val args = requireArguments()
        val screenText = SentenceScreenText.ofCardOriginal(
            sentence, args.getString(ARG_ORIGINAL), args.getString(ARG_SCREEN_TEXT),
        )
        viewLifecycleOwner.lifecycleScope.launch {
            val outcome = resolveAnkiTranslation(pending, sentence, screenText)
            contentView?.applyTranslation(sentence, outcome?.text)
        }
    }

    /** Fetch [sentence]'s word breakdown and push it into the content: joins
     *  the lookup already in flight or cached for this sentence, else starts
     *  one, and the rows come from that one payload (never the cache's
     *  separate global fields, which may have rotated). A failed lookup
     *  lands as an empty payload, which applyWords renders as a definitive
     *  zero-word card. The job replaces [wordsFillJob], so Save waits for
     *  the latest fill; an earlier one is left to finish, and applyWords,
     *  which guards on the visible original, drops its rows. */
    private fun launchWordsFill(sentence: String) {
        val appCtx = requireContext().applicationContext
        wordsFillJob = viewLifecycleOwner.lifecycleScope.launch {
            val payload = LastSentenceCache.awaitOrStartWordLookups(appCtx, sentence)
            contentView?.applyWords(sentence, payload.toWordEntries(), targetWord = null)
        }
    }

    // ── Audio picker (the content's cells, via the shared Host seam) ─────

    private var pendingPickerCallback: ((AudioSelection) -> Unit)? = null

    private val audioPickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val cb = pendingPickerCallback.also { pendingPickerCallback = null }
            ?: return@registerForActivityResult
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        cb(SentenceAnkiContentView.parsePickerResult(result.data))
    }

    private inner class ContentHost : SentenceAnkiContentView.Host {
        override val isAlive: Boolean get() = isAdded

        override fun openAudioPicker(intent: Intent, onPicked: (AudioSelection) -> Unit) {
            pendingPickerCallback = onPicked
            audioPickerLauncher.launch(intent)
        }
        override fun openScreenshotCrop(state: AnkiScreenshotState) = showScreenshotCropDialog(state)
    }

    /** Updates the save button's "Deck: <name>" subtitle whenever the
     *  user picks a different deck. Renders as plain `?attr/ptAccentOn`
     *  text so the deck name reads against the button's accent fill —
     *  spannable accent highlighting would vanish into the bg. */
    private fun refreshDeckSubtitle() {
        val sub = deckSubtitleView ?: return
        val ctx = requireContext()
        val deckName = Prefs(ctx).ankiDeckName.ifBlank { ctx.getString(R.string.anki_deck_row_empty) }
        sub.text = ctx.getString(R.string.anki_deck_label_format, deckName)
    }

    private suspend fun sendToAnki(deck: AnkiDeckTarget) {
        val content = contentView ?: run { sendButton?.setLoading(false); return }
        // Untrimmed game audio resolves here (the review nudge fires once);
        // false = the nudge held this Save — abort the send.
        if (!content.resolveGameAudioForSend()) {
            sendButton?.setLoading(false)
            return
        }
        // A card saved mid-fill used to ship without its words table.
        wordsFillJob?.join()
        // Nor without its starting crop: a Save tapped before the screenshot
        // has shown comes while the frame's search still runs.
        screenshot?.awaitStartingCrop()
        val input = content.getCardData().toSendInput(content.sentenceAudioEnabled)
        // Fragment receiver so NeedsMapping opens the mapping dialog
        // (Context.sendSentenceCard would skip it).
        val result = sendSentenceCard(
            input, deck,
            oversizePrompt = {
                awaitOversizeConsent(requireContext()) { it.showInDialog(requireDialog()) }
            },
            notesPrompt = {
                awaitNotesDropConsent(requireContext()) { it.showInDialog(requireDialog()) }
            },
        )
        // The pipeline folds local synth failures into Success.audioDropped
        // / wordAudioDropped, so one resolver covers synth-fail, audio
        // upload-fail, and a screenshot AnkiDroid wouldn't take. Null =
        // the card landed whole, and the sheet stays silent.
        val shortfallRes = (result as? AnkiSendResult.Success)?.shortfallRes()
        applyAnkiSendResult(
            result,
            onSuccess = {
                shortfallRes?.let {
                    Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
                }
                parentFragmentManager.setFragmentResult(RESULT_ANKI_ADDED, bundleOf())
                dismiss()
            },
            onRestore = { sendButton?.setLoading(false) },
        )
    }

    companion object {
        const val RESULT_ANKI_ADDED = "anki_added"
        const val TAG = "AnkiReviewBottomSheet"
        private const val STATE_CONTENT_ARGS = "sentence_content_args"

        private const val ARG_ORIGINAL        = "original"
        /** The screen text [ARG_ORIGINAL] was cut from; absent with none. */
        internal const val ARG_SCREEN_TEXT    = "screen_text"
        private const val ARG_TRANSLATION     = "translation"
        private const val ARG_WORDS           = "words"
        private const val ARG_READINGS        = "readings"
        private const val ARG_MEANINGS        = "meanings"
        private const val ARG_FREQ_SCORES     = "freq_scores"
        private const val ARG_SURFACES        = "surfaces"
        private const val ARG_ENRICHMENT      = "enrichment"
        private const val ARG_SCREENSHOT_PATH = AnkiScreenshotState.ARG_SCREENSHOT_PATH
        private const val ARG_SOURCE_LANG     = "source_lang"
        private const val ARG_PENDING_TRANSLATION = "pending_translation"
        private const val ARG_AUDIO_ANCHOR_MS = "audio_anchor_ms"

        /**
         * [surfaceForms] (display-word → surface in the sentence) and
         * [wordEnrichment] (display-word → pitch + frequencies) travel as an
         * atomic snapshot in the args — they are deliberately NOT re-read from
         * [LastSentenceCache] at render time. The global cache fields can rotate
         * to a different sentence before this sheet renders (a new capture
         * landing while the review Activity starts), which would pair
         * one sentence's words with another's enrichment. Callers pass the same
         * snapshot their word rows came from.
         *
         * [screenText] is the screen text [original] was cut from
         * ([SentenceAnkiArgs.screenText]); null, like [pendingTranslation],
         * for an opener whose sentence has none.
         */
        fun newInstance(
            original: String,
            translation: String,
            wordResults: Map<String, Triple<String, String, Int>>,
            surfaceForms: Map<String, String>,
            wordEnrichment: Map<String, WordEnrichment>,
            screenshotPath: String?,
            sourceLangId: SourceLangId = SourceLangId.JA,
            pendingTranslation: com.playtranslate.model.PendingTranslation? = null,
            audioAnchorMs: Long? = null,
            /** The text the Notes box starts with ([putAnkiNotes]): what
             *  was answered about the sentence where the sheet is opened
             *  from ([sentenceCardNote]), "" with none. */
            notes: String = "",
            screenText: String? = null,
        ): AnkiReviewBottomSheet {
            return AnkiReviewBottomSheet().apply {
                val wordKeys = wordResults.keys.toTypedArray()
                val transport = transportPayloadFor(wordKeys, wordResults, wordEnrichment)
                arguments = Bundle().apply {
                    putAnkiNotes(notes)
                    putString(ARG_ORIGINAL, original)
                    if (screenText != null) putString(ARG_SCREEN_TEXT, screenText)
                    putString(ARG_TRANSLATION, translation)
                    // The launching result's deferred payload — the lazy fill
                    // completes it (rows + card in one batch) instead of
                    // translating alongside it.
                    if (pendingTranslation != null) {
                        putSerializable(ARG_PENDING_TRANSLATION, pendingTranslation)
                    }
                    putStringArray(ARG_WORDS,    wordKeys)
                    putStringArray(ARG_READINGS, wordResults.values.map { it.first }.toTypedArray())
                    // Size-gated pair: normally senses ride ARG_ENRICHMENT and
                    // sense-bearing meaning slots are blanked (definition text
                    // crosses once; meaningFromTransport re-derives). An
                    // oversized senses payload ships stripped enrichment +
                    // real flat meanings instead — see transportPayloadFor.
                    putStringArray(ARG_MEANINGS, transport.meanings)
                    putIntArray(ARG_FREQ_SCORES, wordResults.values.map { it.third }.toIntArray())
                    // Surfaces ride parallel to ARG_WORDS; enrichment as one
                    // Serializable map keyed by display word.
                    putStringArray(ARG_SURFACES, wordKeys.map { surfaceForms[it] ?: "" }.toTypedArray())
                    putSerializable(ARG_ENRICHMENT, transport.enrichment)
                    if (screenshotPath != null) putString(ARG_SCREENSHOT_PATH, screenshotPath)
                    putString(ARG_SOURCE_LANG, sourceLangId.code)
                    if (audioAnchorMs != null) putLong(ARG_AUDIO_ANCHOR_MS, audioAnchorMs)
                }
            }
        }
    }
}
