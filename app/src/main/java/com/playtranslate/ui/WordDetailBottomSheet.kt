package com.playtranslate.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isGone
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import com.playtranslate.overlay.OwnWindows
import com.playtranslate.AnkiManager
import com.playtranslate.R
import com.playtranslate.applyAccentOverlay
import com.playtranslate.applyDialogEdgeToEdge
import com.playtranslate.ask.Explanation
import com.playtranslate.fullScreenDialogTheme

/**
 * DialogFragment shell for the word-detail page. The page itself —
 * headword/readings/badges, definitions (styled + native), examples,
 * kanji/hanzi breakdown, member words, the Anki pill — lives in
 * [WordDetailBinder], shared with the floating [OverlayWorkspace]'s
 * over-game presentation ([WorkspaceWordDetailPage]). This shell keeps the
 * Fragment work: the full-screen dialog window, insets, the toolbar (hidden
 * when embedded in a host that provides its own), the childFragmentManager
 * stacking (nested details, the Anki review sheet), and the Activity-bound
 * permission request.
 */
class WordDetailBottomSheet : DialogFragment() {

    companion object {
        const val TAG = "WordDetailBottomSheet"
        private const val ARG_WORD            = "word"
        private const val ARG_READING         = "reading"
        private const val ARG_SURFACE         = "surface"
        private const val ARG_SCREENSHOT_PATH = "screenshot_path"
        private const val ARG_SENTENCE_ORIGINAL     = "sentence_original"
        private const val ARG_SENTENCE_TRANSLATION  = "sentence_translation"
        private const val ARG_SENTENCE_PENDING      = "sentence_pending"
        private const val ARG_SENTENCE_SCREEN_TEXT  = "sentence_screen_text"
        private const val ARG_SENTENCE_WORDS        = "sentence_words"
        private const val ARG_SENTENCE_READINGS     = "sentence_readings"
        private const val ARG_SENTENCE_MEANINGS     = "sentence_meanings"
        private const val ARG_SENTENCE_FREQ_SCORES  = "sentence_freq_scores"
        /** When true, this fragment is being embedded inside a host activity
         *  (drag-flow Sentence/Word tab in TranslationResultActivity) and
         *  should hide its own toolbar — the host already provides one. */
        private const val ARG_EMBEDDED        = "embedded"
        /** [WordDetailBinder.Args.lookupForm], always written. */
        private const val ARG_LOOKUP_FORM     = "lookup_form"
        /** [WordDetailBinder.Args.lookupReading], written when non-null. */
        private const val ARG_LOOKUP_READING  = "lookup_reading"
        /** [WordDetailBinder.Args.explanation], written when non-null
         *  ([putExplanation]). */
        private const val ARG_EXPLANATION     = "explanation"
        /** When true, the sheet's sentence is its own arguments' alone: the
         *  host activity's live sentence ([SentenceContextProvider]) is not
         *  this page's. For the page of a word met in another page's
         *  definitions, which is in no sentence, and for every sheet opened
         *  from it. */
        private const val ARG_OWN_SENTENCE    = "own_sentence"

        /** [lookupForm] and [lookupReading] are the key the page resolves
         *  its entry with ([WordDetailBinder.Args.lookupForm]); null for an
         *  opener with no key of its own, whose bundle then carries none and
         *  reads back as [WordDetailBinder.Args] defaults it, under [word]
         *  and [reading], exactly like a bundle from before the key existed.
         *  [explanation] is [WordDetailBinder.Args.explanation].
         *  [sentenceScreenText] is the screen text [sentenceOriginal] was
         *  cut from ([WordDetailBinder.Args.sentenceScreenText]); null,
         *  like [sentencePending], for an opener whose sentence has none.
         *  [ownSentence] keeps the host activity's live sentence out of
         *  the sheet ([ownsSentence]). */
        fun newInstance(
            word: String,
            reading: String? = null,
            surface: String? = null,
            screenshotPath: String? = null,
            sentenceOriginal: String? = null,
            sentenceTranslation: String? = null,
            sentenceWordResults: Map<String, Triple<String, String, Int>>? = null,
            embedded: Boolean = false,
            sentencePending: com.playtranslate.model.PendingTranslation? = null,
            lookupForm: String? = null,
            lookupReading: String? = null,
            explanation: Explanation? = null,
            ownSentence: Boolean = false,
            sentenceScreenText: String? = null,
        ) = WordDetailBottomSheet().apply {
                arguments = Bundle().apply {
                    putString(ARG_WORD, word)
                    if (ownSentence) putBoolean(ARG_OWN_SENTENCE, true)
                    putExplanation(ARG_EXPLANATION, explanation)
                    if (reading != null) putString(ARG_READING, reading)
                    if (lookupForm != null) {
                        putString(ARG_LOOKUP_FORM, lookupForm)
                        if (lookupReading != null) putString(ARG_LOOKUP_READING, lookupReading)
                    }
                    if (surface != null) putString(ARG_SURFACE, surface)
                    if (screenshotPath != null) putString(ARG_SCREENSHOT_PATH, screenshotPath)
                    if (sentenceOriginal != null) {
                        putString(ARG_SENTENCE_ORIGINAL, sentenceOriginal)
                        putString(ARG_SENTENCE_TRANSLATION, sentenceTranslation ?: "")
                        // Only meaningful alongside its own sentenceOriginal,
                        // as the pending below is.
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
                    if (embedded) putBoolean(ARG_EMBEDDED, true)
                }
            }

        /** The page's [WordDetailBinder.Args] from a [newInstance]
         *  [bundle]; null when it carries no word. */
        internal fun argsFrom(bundle: Bundle): WordDetailBinder.Args? {
            val word = bundle.getString(ARG_WORD) ?: return null
            @Suppress("DEPRECATION")
            val sentencePending = bundle.getSerializable(ARG_SENTENCE_PENDING)
                as? com.playtranslate.model.PendingTranslation
            val sentenceWordResults: Map<String, Triple<String, String, Int>>? =
                bundle.getStringArray(ARG_SENTENCE_WORDS)?.let { words ->
                    val readings = bundle.getStringArray(ARG_SENTENCE_READINGS) ?: emptyArray()
                    val meanings = bundle.getStringArray(ARG_SENTENCE_MEANINGS) ?: emptyArray()
                    val freqScores = bundle.getIntArray(ARG_SENTENCE_FREQ_SCORES) ?: IntArray(0)
                    words.mapIndexed { i, w ->
                        w to Triple(
                            readings.getOrElse(i) { "" },
                            meanings.getOrElse(i) { "" },
                            freqScores.getOrElse(i) { 0 }
                        )
                    }.toMap()
                }
            val args = WordDetailBinder.Args(
                word = word,
                reading = bundle.getString(ARG_READING),
                surface = bundle.getString(ARG_SURFACE),
                screenshotPath = bundle.getString(ARG_SCREENSHOT_PATH),
                sentenceOriginal = bundle.getString(ARG_SENTENCE_ORIGINAL),
                sentenceTranslation = bundle.getString(ARG_SENTENCE_TRANSLATION),
                sentenceWordResults = sentenceWordResults,
                sentencePending = sentencePending,
                sentenceScreenText = bundle.getString(ARG_SENTENCE_SCREEN_TEXT),
                embedded = bundle.getBoolean(ARG_EMBEDDED, false),
                explanation = bundle.getExplanation(ARG_EXPLANATION),
            )
            // No key stored (an opener with none, or a bundle from before the
            // key existed): the display is the key, as Args defaults it.
            val lookupForm = bundle.getString(ARG_LOOKUP_FORM) ?: return args
            return args.copy(lookupForm = lookupForm, lookupReading = bundle.getString(ARG_LOOKUP_READING))
        }

        /** Whether a sheet with [bundle] keeps the host activity's live
         *  sentence out ([newInstance]'s `ownSentence`). */
        internal fun ownsSentence(bundle: Bundle?): Boolean =
            bundle?.getBoolean(ARG_OWN_SENTENCE, false) == true

        /** The live sentence a sheet with [bundle] takes from [host], the
         *  activity it is shown in: the activity's own where it gives one
         *  ([SentenceContextProvider]), and none for a sheet that keeps it
         *  out ([ownsSentence]). */
        internal fun hostSentence(bundle: Bundle?, host: Any?): SentenceContext? =
            if (ownsSentence(bundle)) null
            else (host as? SentenceContextProvider)?.currentSentenceContext()

        /** The sheet a Words or Other matches cell of [parent]'s page opens:
         *  a word found inside [parent]'s word, so in the same sentence, with
         *  [parent]'s sentence and screenshot for its Anki card. A host
         *  activity's live provider ([SentenceContextProvider]) still answers
         *  first, as on every sheet it hosts, unless [parent]'s sheet kept
         *  it out ([parentSheet], that sheet's arguments, read by
         *  [ownsSentence]): a word found inside a dictionary word is no
         *  more in the activity's sentence than that word was, however many
         *  sheets deep. [parent]'s explanation stays behind: it is about
         *  [parent]'s word, and this sheet's card is for another. */
        internal fun nestedInstance(
            parent: WordDetailBinder.Args?,
            word: String,
            reading: String?,
            surface: String?,
            lookupForm: String,
            lookupReading: String?,
            parentSheet: Bundle? = null,
        ) = newInstance(
            word = word,
            reading = reading,
            surface = surface,
            screenshotPath = parent?.screenshotPath,
            sentenceOriginal = parent?.sentenceOriginal,
            sentenceScreenText = parent?.sentenceScreenText,
            sentenceTranslation = parent?.sentenceTranslation,
            sentenceWordResults = parent?.sentenceWordResults,
            sentencePending = parent?.sentencePending,
            lookupForm = lookupForm,
            lookupReading = lookupReading,
            ownSentence = ownsSentence(parentSheet),
        )
    }

    private var binder: WordDetailBinder? = null

    /** This sheet's launch inputs, for the sheets its cells open
     *  ([nestedInstance]). */
    private var launchArgs: WordDetailBinder.Args? = null

    override fun getTheme(): Int = fullScreenDialogTheme(requireContext())

    override fun onCreateDialog(savedInstanceState: Bundle?): android.app.Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        applyAccentOverlay(dialog.context.theme, requireContext())
        return dialog
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.bottom_sheet_word_detail, container, false)

    override fun onDestroyView() {
        binder?.release()
        binder = null
        super.onDestroyView()
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setWindowAnimations(R.style.AnimSlideBottom)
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
        // Embedded mode (Sentence/Word tab in TranslationResultActivity)
        // hides the internal toolbar — the host activity already shows
        // a back button + segmented pill. Standalone (dialog) mode keeps
        // its own toolbar with the close button.
        val embedded = arguments?.getBoolean(ARG_EMBEDDED, false) == true
        val toolbar = view.findViewById<View>(R.id.wordDetailToolbar)
        if (embedded) {
            toolbar.isGone = true
        } else {
            view.findViewById<View>(R.id.btnBackDetail).setOnClickListener { dismiss() }
        }

        val args = arguments?.let { argsFrom(it) } ?: run {
            if (!embedded) dismiss()
            return
        }
        launchArgs = args

        val b = WordDetailBinder(requireContext(), viewLifecycleOwner.lifecycleScope, FragmentUi())
        binder = b
        b.bind(view, args)
    }

    /** The DialogFragment host's side of the binder seam. */
    private inner class FragmentUi : WordDetailBinder.Ui {
        override val isAlive: Boolean get() = isAdded

        // Embedded mode: the host activity implements [SentenceContextProvider]
        // and supplies live sentence context (VM-driven); the binder falls
        // back to launch-time args when there is none. A sheet that owns its
        // sentence takes none of the activity's.
        override fun sentenceContext(): SentenceContext? = hostSentence(arguments, activity)

        /** The lens stands over this sheet: added through the sheet's own
         *  window where it has one (a panel added through the activity's
         *  would be under the dialog), through the activity's where the
         *  sheet is embedded in it. */
        override fun wordLens(): WordLensHost? {
            val activity = activity ?: return null
            return WordLensHost(
                wm = dialog?.window?.let { OwnWindows.managerOf(it) } ?: OwnWindows.managerOf(activity),
                displayId = android.view.Display.DEFAULT_DISPLAY,
                overlayHost = null,
                ttsAlertTarget = TtsAlertTarget.InActivity(activity),
                screenSize = {
                    val dm = resources.displayMetrics
                    android.graphics.Point(dm.widthPixels, dm.heightPixels)
                },
            )
        }

        override fun openDictionaryWord(
            word: String,
            reading: String?,
            surface: String?,
            lookupForm: String,
            lookupReading: String?,
        ) {
            newInstance(
                word = word, reading = reading, surface = surface,
                lookupForm = lookupForm, lookupReading = lookupReading,
                ownSentence = true,
            ).show(childFragmentManager, TAG)
        }

        override fun openWordDetail(
            word: String,
            reading: String?,
            surface: String?,
            lookupForm: String,
            lookupReading: String?,
        ) {
            nestedInstance(
                launchArgs, word, reading, surface, lookupForm, lookupReading,
                parentSheet = arguments,
            ).show(childFragmentManager, TAG)
        }

        override fun openAnkiReview(args: WordDetailBinder.WordAnkiArgs) {
            if (!AnkiManager(requireContext()).hasPermission()) {
                showAnkiPermissionRationaleDialog(requireActivity()) {
                    androidx.core.app.ActivityCompat.requestPermissions(
                        requireActivity(),
                        arrayOf(AnkiManager.PERMISSION), 0
                    )
                }
                return
            }
            WordAnkiReviewSheet.newInstance(
                args.word, args.reading, args.pos, args.definition, args.screenshotPath,
                freqScore = args.freqScore,
                isCommon = args.isCommon,
                sentenceOriginal = args.sentenceOriginal,
                sentenceScreenText = args.sentenceScreenText,
                sentenceTranslation = args.sentenceTranslation,
                sentenceWordResults = args.sentenceWordResults,
                sourceLangId = args.sourceLangId,
                sentencePending = args.sentencePending,
                target = args.target,
                notes = args.notes,
            ).show(childFragmentManager, WordAnkiReviewSheet.TAG)
        }

        override fun showAnkiNotInstalled() {
            showAnkiNotInstalledDialog(requireActivity())
        }

        override fun openFieldMapping(
            result: AnkiSendResult.NeedsMapping,
            mode: CardMode,
            fallback: WordDetailBinder.WordAnkiArgs,
        ) {
            // Dispatcher already toasted; open the mapping dialog.
            showAnkiCardTypeMappingDialog(result.model, mode) { _, _ -> }
        }

        override fun present(builder: OverlayAlert.Builder) {
            builder.show()
        }

        /** Above the sheet, as the results page's own alert shows; its button
         *  opens Translation services from the activity, where the sheet stays
         *  behind it. */
        override fun onAskNeedsLlm() {
            val activity = requireActivity()
            present(
                OverlayAlert.Builder(activity).askNeedsLlm(activity) {
                    activity.startActivity(Intent(activity, TranslationServicesActivity::class.java))
                },
            )
        }

        override fun launchOneTap(
            send: suspend () -> Pair<AnkiSendResult, CardMode>,
            presentResult: (Pair<AnkiSendResult, CardMode>) -> Unit,
        ) {
            // launchOneTapSend: dismissing the sheet mid-send must not cancel
            // the card; result handling runs only while the sheet's view is
            // STARTED, else degrades to an app-context toast.
            launchOneTapSend(
                appCtx = requireContext().applicationContext,
                send = send,
                resultOf = { it.first },
                modeOf = { it.second },
                presentResult = presentResult,
            )
        }
    }
}
