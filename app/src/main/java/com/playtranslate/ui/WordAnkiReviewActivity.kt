package com.playtranslate.ui

import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.playtranslate.Prefs
import com.playtranslate.language.SourceLangId

/**
 * Opaque activity that hosts [WordAnkiReviewSheet]. Separate from
 * MainActivity so that pressing back finishes only this activity — without
 * affecting the floating icon.
 *
 * Its launchers start it only with the chosen Anki app ready
 * ([com.playtranslate.AnkiManager.isReady]; the Anki page comes in its
 * place otherwise, [showAnkiSetup]) — so this activity just builds the
 * review sheet from the launch intent.
 */
class WordAnkiReviewActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        applyTheme()
        super.onCreate(savedInstanceState)

        // Register before any early-return so [finishCurrentIfAny] can
        // reach this instance even after a saved-state restore. Not a
        // screen on the app's own stack: the user comes back to that one,
        // so a later launch does not finish it ([InAppStack.holds]).
        if (!InAppStack.holds(intent)) tracker.bind(this)

        if (savedInstanceState != null) {
            // Sheet is already restored by the FragmentManager — attach dismiss listener
            val existing = supportFragmentManager.findFragmentByTag(WordAnkiReviewSheet.TAG)
            (existing as? WordAnkiReviewSheet)?.onDismissListener = DialogInterface.OnDismissListener { finish() }
            return
        }

        // An editor opened in the app from the floating workspace's own
        // ([intent]): its arguments, whole, are this sheet's.
        intent.getBundleExtra(EXTRA_EDITOR_ARGS)?.let { editorArgs ->
            // The bundle arrived inside the intent's own, which reads its
            // values with the framework's class loader until told of ours
            // (the sentence's pending translation is a Serializable of
            // this app's).
            editorArgs.classLoader = javaClass.classLoader
            val sheet = WordAnkiReviewSheet().apply { arguments = editorArgs }
            sheet.onDismissListener = DialogInterface.OnDismissListener { finish() }
            sheet.show(supportFragmentManager, WordAnkiReviewSheet.TAG)
            return
        }

        val word = intent.getStringExtra(EXTRA_WORD) ?: run { finish(); return }
        val reading = intent.getStringExtra(EXTRA_READING) ?: ""
        val pos = intent.getStringExtra(EXTRA_POS) ?: ""
        val definition = intent.getStringExtra(EXTRA_DEFINITION) ?: ""
        val freqScore = intent.getIntExtra(EXTRA_FREQ_SCORE, 0)
        val screenshotPath = intent.getStringExtra(EXTRA_SCREENSHOT_PATH)
        val sentenceOriginal = intent.getStringExtra(EXTRA_SENTENCE_ORIGINAL)
        val sentenceScreenText = intent.getStringExtra(EXTRA_SENTENCE_SCREEN_TEXT)
        val sentenceTranslation = intent.getStringExtra(EXTRA_SENTENCE_TRANSLATION)
        @Suppress("DEPRECATION")
        val sentencePending = intent.getSerializableExtra(EXTRA_SENTENCE_PENDING)
            as? com.playtranslate.model.PendingTranslation
        val sourceLangId = SourceLangId.fromCode(intent.getStringExtra(EXTRA_SOURCE_LANG))
            ?: Prefs(applicationContext).sourceLangId
        val audioAnchorMs = intent.getLongExtra(EXTRA_AUDIO_ANCHOR_MS, 0L).takeIf { it > 0 }

        // Read word results from cache if sentence context matches
        val cachedWordResults = if (sentenceOriginal != null
            && LastSentenceCache.original == sentenceOriginal
        ) LastSentenceCache.wordResults else null

        showReviewSheet(word, reading, pos, definition, freqScore, screenshotPath,
            sentenceOriginal, sentenceScreenText, sentenceTranslation, cachedWordResults, sourceLangId,
            sentencePending, audioAnchorMs,
            // The card's own word, when the opener keyed one ([putCardTarget]
            // on the launch extras), and the note it starts with
            // ([putAnkiNotes] on the same).
            intent.extras?.getCardTarget(),
            intent.extras?.getAnkiNotes().orEmpty())
    }

    private fun showReviewSheet(
        word: String, reading: String, pos: String,
        definition: String, freqScore: Int, screenshotPath: String?,
        sentenceOriginal: String?, sentenceScreenText: String?, sentenceTranslation: String?,
        sentenceWordResults: Map<String, Triple<String, String, Int>>? = null,
        sourceLangId: SourceLangId = SourceLangId.JA,
        sentencePending: com.playtranslate.model.PendingTranslation? = null,
        audioAnchorMs: Long? = null,
        target: CardTarget? = null,
        notes: String = "",
    ) {
        val sheet = WordAnkiReviewSheet.newInstance(
            word, reading, pos, definition, screenshotPath,
            freqScore = freqScore,
            sentenceOriginal = sentenceOriginal,
            sentenceScreenText = sentenceScreenText,
            sentenceTranslation = sentenceTranslation,
            sentenceWordResults = sentenceWordResults,
            sourceLangId = sourceLangId,
            sentencePending = sentencePending,
            audioAnchorMs = audioAnchorMs,
            target = target,
            notes = notes,
        )
        sheet.onDismissListener = DialogInterface.OnDismissListener { finish() }
        sheet.show(supportFragmentManager, WordAnkiReviewSheet.TAG)
    }

    override fun onDestroy() {
        tracker.unbind(this)
        super.onDestroy()
    }

    private fun applyTheme() {
        com.playtranslate.applyTheme(this)
    }

    companion object {
        /** See [CurrentActivityTracker] — the drag-flow launch path calls
         *  [finishCurrentIfAny] to dismiss the previous sheet before
         *  starting a new one, so MULTIPLE_TASK doesn't leave the old
         *  sheet orphaned in a hidden task. */
        private val tracker = CurrentActivityTracker<WordAnkiReviewActivity>()
        fun finishCurrentIfAny() = tracker.finishCurrent()

        /** A whole editor's arguments ([WordAnkiReviewBinder.buildArgs]'s
         *  bundle, as an editor already open holds it, its screenshot's pin
         *  and crop included): the launch of an editor that was open over
         *  the game and is opened in the app ([intent]). With it, none of
         *  the extras below is read. */
        internal const val EXTRA_EDITOR_ARGS = "extra_editor_args"

        /**
         * The launch of this screen on [editorArgs], the arguments of a
         * word editor of the floating workspace
         * ([AnkiEditorPage]), which the sheet here takes as its own: both
         * hosts build that one bundle ([WordAnkiReviewBinder.buildArgs]).
         * Where the screen opens is the caller's: that editor puts it on
         * the app's own stack of screens ([InAppStack]).
         */
        fun intent(context: Context, editorArgs: Bundle): Intent =
            Intent(context, WordAnkiReviewActivity::class.java)
                .putExtra(EXTRA_EDITOR_ARGS, editorArgs)

        const val EXTRA_WORD = "extra_word"
        const val EXTRA_READING = "extra_reading"
        const val EXTRA_POS = "extra_pos"
        const val EXTRA_DEFINITION = "extra_definition"
        const val EXTRA_SCREENSHOT_PATH = "extra_screenshot_path"
        const val EXTRA_FREQ_SCORE = "extra_freq_score"
        const val EXTRA_SENTENCE_ORIGINAL = "extra_sentence_original"
        /** The screen text [EXTRA_SENTENCE_ORIGINAL] was cut from
         *  ([com.playtranslate.translation.SentenceScreenText]); absent
         *  where the launcher's sentence has none. */
        const val EXTRA_SENTENCE_SCREEN_TEXT = "extra_sentence_screen_text"
        const val EXTRA_SENTENCE_TRANSLATION = "extra_sentence_translation"
        const val EXTRA_SENTENCE_PENDING = "extra_sentence_pending"
        const val EXTRA_SOURCE_LANG = "extra_source_lang"

        /** Epoch ms of the sentence's capture moment — the game-audio ring
         *  anchor the sentence cell's trim view seeds from (see
         *  [SentenceAnkiReviewActivity.EXTRA_AUDIO_ANCHOR_MS]). */
        const val EXTRA_AUDIO_ANCHOR_MS = "extra_audio_anchor_ms"
    }
}
