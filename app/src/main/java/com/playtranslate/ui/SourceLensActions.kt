package com.playtranslate.ui

import android.content.Context
import android.util.Log
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.playtranslate.AnkiManager
import com.playtranslate.PlayTranslateApplication
import com.playtranslate.Prefs
import com.playtranslate.R
import com.playtranslate.ask.CarriedAnswer
import com.playtranslate.ask.Explanation
import com.playtranslate.capture.CaptureBackendResolver
import com.playtranslate.model.DictionaryEntry
import com.playtranslate.model.FrequencyTag
import com.playtranslate.model.headwordDisplay
import com.playtranslate.model.selectHeadword
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** The looked-up word context the lens actions operate on, snapshotted at
 *  callback time (the lens nulls the source's word/entry state on dismiss). */
data class LensActionContext(
    val word: String?,
    /** The occurrence reading the lens displayed (Sudachi pick, e.g. 明日 → あす);
     *  null when none. Drives the open-detail bold + the Anki card reading. */
    val reading: String?,
    /** The text the word was found as (飲んでいなかった for 飲む), handed to
     *  the detail page so its header draws the lens's conjugation line;
     *  null for a phrase or member section, which is a lemma. */
    val surface: String?,
    val entry: DictionaryEntry?,
    val sentence: String?,
    /** The screen text [sentence] was cut from
     *  ([com.playtranslate.translation.SentenceScreenText]): what a card or
     *  a Sentence page opened from here translates the sentence within.
     *  Null where the sentence was not cut from a screen that held more.
     *  It has no default, so every host that builds a context says what
     *  its sentence's is: the lens's own cut, or the screen text of the
     *  result or page the sentence is read from. */
    val sentenceScreenText: String?,
    val screenshotPath: String?,
    /** Game-audio ring anchor for the Anki flow: when the sentence's capture
     *  was produced ([com.playtranslate.model.TranslationResult.createdAtMs]).
     *  Null when the hosting surface has no capture moment (drag flow). */
    val audioAnchorMs: Long? = null,
    /** Every entry the lookup resolved ([entry] first) — POS-split packs
     *  return several, and the lens's sense rows span all of them, so the
     *  Anki card built from here must too. */
    val entries: List<DictionaryEntry> = listOfNotNull(entry),
    /** The dictionary form the lens resolved [word] under, which the detail
     *  page must resolve with ([WordDetailBinder.Args.lookupForm]). [word]
     *  is the display and can differ: a usually-kana entry resolved under
     *  its kanji form and seen in kana displays as the kana. Null with a
     *  null [word]. */
    val lookupForm: String?,
    /** The reading that narrowed [lookupForm]'s lookup, null when none. */
    val lookupReading: String?,
    /** What the explain question of the row acted on brought, when its
     *  answer stood in the row at the tap ([WordRowList.explanationOf]);
     *  null with none. Its text is the note a card made for [word] starts
     *  with: the editable review's, here or from the detail the action
     *  opens, which is handed the whole answer inside [sentence]'s context
     *  ([SentenceContext.explanations]) and shows it under the word's
     *  definitions. For a lens's row [SourceLensActions] reads it at the
     *  tap, whatever its provider gave; a Words row's opener hands in its
     *  row's. */
    val explanation: Explanation? = null,
) {
    /**
     * The context of the word a link in this row's definitions names
     * ([MagnifierLens.onReferenceTap]): [term], read as [reading] where the
     * link names one, in this row's own sentence, screenshot and capture
     * moment, so the link opens its word exactly as the row opens its own.
     * The linked word was not found in the sentence, so it has no surface
     * there, no entry looked up yet (the page it opens resolves its own
     * under [term] and [reading]) and none of the row's answer, which is
     * about the row's word.
     */
    fun referenced(term: String, reading: String?): LensActionContext = copy(
        word = term,
        reading = reading,
        surface = null,
        entry = null,
        entries = emptyList(),
        lookupForm = term,
        lookupReading = reading,
        explanation = null,
    )
}

/**
 * What the lens's open-detail tap hands the workspace page it presents:
 * the looked-up unit, the sentence it sits in, and the sentence context
 * snapshot (cached translation + words, when the drag flow produced them)
 * that seeds the page's Anki card before its own Sentence tab runs. The
 * answer that stood in the opened row rides in that snapshot, under the
 * word ([SentenceContext.explanations]).
 */
data class LensDetailArgs(
    val word: String,
    /** The occurrence reading the lens displayed (when it adds information;
     *  null when none or equal to the word). */
    val reading: String?,
    /** [LensActionContext.surface], for the detail page's conjugation line. */
    val surface: String?,
    /** The key the detail page resolves [word]'s entry with
     *  ([LensActionContext.lookupForm]). */
    val lookupForm: String,
    /** The reading that narrowed [lookupForm]'s lookup, null when none. */
    val lookupReading: String?,
    val sentence: String,
    val screenshotPath: String?,
    val audioAnchorMs: Long?,
    val sentenceContext: SentenceContext,
    /** The backend that produced [sentenceContext]'s translation, when the
     *  drag flow cached one — the "Translated by …" label the Sentence page
     *  binds beside it. */
    val cachedTranslationSource: String? = null,
)

/** The word page alone, seeded with the snapshot — the default detail
 *  presentation (the capture sheet's lens, nested drill-ins). */
fun WorkspaceWordDetailPage(args: LensDetailArgs): WorkspaceWordDetailPage =
    WorkspaceWordDetailPage(
        word = args.word,
        reading = args.reading,
        surface = args.surface,
        lookupForm = args.lookupForm,
        lookupReading = args.lookupReading,
        screenshotPath = args.screenshotPath,
        audioAnchorMs = args.audioAnchorMs,
        sentenceContext = { args.sentenceContext },
    )

/** The fields of the card a lens row makes of its word ([lensCardFields]). */
internal class LensCardFields(
    val reading: String,
    val pos: String,
    val definition: String,
    val freqScore: Int,
    val pitch: List<Int>,
    val frequencies: List<FrequencyTag>,
    /** The row's [lensRowCardTarget]: the word as an unlisted target for a
     *  row with no entry, null for one with an entry. */
    val target: CardTarget?,
)

/**
 * The card's fields from a lens row's [entry]: the one rule for every lens,
 * whatever sentence its word was found in, or none. A row with no entry, a
 * word no dictionary lists, gives the reading the lens showed and nothing
 * else (no part of speech, definition, frequency or pitch), and names the
 * word as an [CardTarget.unlisted] target.
 */
internal fun lensCardFields(
    context: Context,
    word: String,
    reading: String?,
    surface: String?,
    lookupForm: String,
    lookupReading: String?,
    entry: DictionaryEntry?,
): LensCardFields {
    // Card reading + pitch/freq follow the occurrence reading the lens showed
    // (明日 → あす), falling back to the primary headword when there was none.
    val occHeadword = entry?.selectHeadword(word, word, reading)
    // Take the reading from the SELECTED headword, not the raw reading, so the
    // card's reading stays consistent with its pitch/freq (same occHeadword)
    // and can't persist a reading the entry doesn't list if the occurrence
    // reading ever arrives unvalidated. With no entry the lens's reading is
    // all there is.
    val cardReading = if (entry == null) {
        reading?.takeIf { it != word }.orEmpty()
    } else {
        occHeadword?.reading?.takeIf { it != occHeadword.written } ?: ""
    }
    val headword = entry?.headwordDisplay(occHeadword, word)
    return LensCardFields(
        reading = cardReading,
        pos = entry?.let { context.firstSensePosLabel(it) }.orEmpty(),
        definition = entry?.let { flatCardDefinition(it) }.orEmpty(),
        freqScore = entry?.freqScore ?: 0,
        pitch = headword?.pitch.orEmpty(),
        frequencies = headword?.frequencies.orEmpty(),
        target = lensRowCardTarget(entry, surface, lookupForm, lookupReading),
    )
}

/**
 * Opens the detail of one looked-up unit in its sentence: the workspace
 * detail page over the game when [route] can present it, else
 * [TranslationResultActivity] (the sentence, with its Sentence/Word toggle).
 * The one open path for every place a word is opened from beside its
 * sentence: the lens's open tap ([SourceLensActions]) and a Words row on
 * the over-game capture sheet, so the two cannot route differently.
 */
internal class SentenceDetailOpener(
    private val context: Context,
    private val displayId: Int,
    /** How the open reaches the floating workspace before falling back to
     *  the Activity launch ([SourceLensActions]' route). */
    private val route: WorkspaceRoute,
    /** The page the open presents in the workspace. */
    private val detailPage: (LensDetailArgs) -> WorkspacePage = { WorkspaceWordDetailPage(it) },
    /** When true (the capture sheet), the Activity launch is tagged so
     *  [TranslationResultActivity] can signal a return back to the sheet. */
    private val tagDetailReturn: Boolean = false,
    /** The finished answer the opening surface's Ask section holds about
     *  the sentence it opens words from, read at the open
     *  ([SentenceContext.asked]): the page it presents hands it on to the
     *  screen it opens in the app. The default is a surface with no Ask
     *  section of its own (the drag lens), or one whose page reads a live
     *  model instead ([TranslationResultViewModel.sentenceContext]). */
    private val sentenceAnswer: () -> CarriedAnswer? = { null },
    /** Fired after the detail was presented: as a page of the floating
     *  workspace ([asPage]), or as the Activity. */
    private val onLaunched: (asPage: Boolean) -> Unit = {},
) {
    /** Open [cur]. [beforeLaunch] runs once the sentence cache has been
     *  snapshotted and before anything is presented: the lens dismisses
     *  itself there. A no-op without a sentence. */
    fun open(cur: LensActionContext, beforeLaunch: () -> Unit = {}) {
        val sentence = cur.sentence ?: return
        // Snapshot word context + cached sentence translation/words BEFORE
        // [beforeLaunch]: the lens's dismiss nulls the source's word/entry
        // and (drag flow) resumes live mode, which can race a fresh capture
        // and stomp LastSentenceCache before TranslationResultActivity.onCreate
        // runs.
        val word = cur.word
        // Prefer the occurrence reading the lens displayed (明日 → あす); fall back
        // to the entry's primary headword only when the host supplied none.
        val headword = cur.entry?.headwords?.firstOrNull()
        val reading = cur.reading?.takeIf { it != word }
            ?: headword?.reading?.takeIf { it != headword.written }
        // A translation only as this sentence's own: made within the screen
        // text it was cut from here, not the same words' from another
        // screen ([LastSentenceCache.translationFor]).
        val cached = cachedSentence(sentence, cur.sentenceScreenText)
        val cachedTranslation = cached.translation
        val cachedTranslationSource = cached.translationSource
        val cachedWordResults = cached.wordResults
        // The workspace page's Anki flow wants the ATOMIC words payload
        // (results + surfaces + enrichment) — snapshotted here for the same
        // stomp reason as the fields above.
        val wordsPayload = if (route !is WorkspaceRoute.None) LastSentenceCache.snapshotFor(sentence) else null
        // The opener's Ask answer about the sentence, as it stands at the
        // tap: a question still out has none, and its answer does not join
        // the page later.
        val asked = sentenceAnswer()
        CaptureBackendResolver.activeOverlayUi?.cancelLivePauseObligation()
        beforeLaunch()
        // Single-screen: the detail page opens in the floating workspace over
        // the game instead of leaving it — [detailPage] decides its shape
        // (the word page alone, or the drag flow's Sentence/word lookup
        // page); the sentence context travels either way for the Anki card.
        // A route that can't present (dual-screen coordinator posture) falls
        // through to the Activity launch.
        if (word != null) {
            val lookupForm = cur.lookupForm ?: word
            // The row's answer goes into the sentence's own context, under
            // the word the page is opened on: the page's card reads its
            // note where it reads its sentence.
            val snapshot = SentenceContext(
                original = sentence,
                translation = cachedTranslation,
                wordResults = wordsPayload?.results ?: cachedWordResults,
                surfaceForms = wordsPayload?.surfaces,
                wordEnrichment = wordsPayload?.enrichment,
                screenText = cur.sentenceScreenText,
                asked = asked,
            ).explaining(pageCardTarget(cur.surface, lookupForm, cur.lookupReading), cur.explanation)
            val args = LensDetailArgs(
                word = word,
                reading = reading,
                surface = cur.surface,
                lookupForm = lookupForm,
                lookupReading = cur.lookupReading,
                sentence = sentence,
                screenshotPath = cur.screenshotPath,
                audioAnchorMs = cur.audioAnchorMs,
                sentenceContext = snapshot,
                cachedTranslationSource = cachedTranslationSource,
            )
            val opened = route.present(cur.screenshotPath) { detailPage(args) }
            if (opened) {
                // The capture sheet steps aside for the page, and comes back
                // on the user's close of the workspace.
                onLaunched(true)
                return
            }
        }
        route.prepareActivityLaunch()
        // The Ask answer does not go with this launch: the surface the
        // screen was opened from is what its Back returns to, holding its
        // own answer, and a second one here could come to differ from it.
        launchSentenceDetail(
            context, displayId,
            SentenceDetailLaunch(
                sentence = sentence,
                sentenceScreenText = cur.sentenceScreenText,
                screenshotPath = cur.screenshotPath,
                word = word,
                reading = reading,
                surface = cur.surface,
                lookupForm = cur.lookupForm,
                lookupReading = cur.lookupReading,
                explanation = cur.explanation,
                cached = cached,
                returnsToCaptureSheet = tagDetailReturn,
            ),
        )
        onLaunched(false)
    }
}

/**
 * What the sentence cache holds for one sentence, read in one go
 * ([cachedSentence]): the translation and the service that made it, and the
 * sentence's words. Each is null where the cache has none for that
 * sentence.
 */
internal class CachedSentence(
    val translation: String?,
    val translationSource: String?,
    val wordResults: Map<String, Triple<String, String, Int>>?,
)

/**
 * [LastSentenceCache]'s values for [sentence], for a launch of
 * [TranslationResultActivity] that seeds the screen with them
 * ([launchSentenceDetail]). A translation only as this sentence's own: made
 * within the screen text it was cut from ([screenText]), not the same
 * words' from another screen ([LastSentenceCache.translationFor]). The one
 * read for every caller: the lens's open and the workspace pages' open in
 * the app.
 */
internal fun cachedSentence(sentence: String, screenText: String?): CachedSentence {
    val cached = LastSentenceCache.translationFor(sentence, screenText)
    return CachedSentence(
        translation = cached?.text,
        translationSource = cached?.backendDisplayName,
        wordResults = LastSentenceCache.takeIf { it.original == sentence }
            ?.wordResults?.takeIf { it.isNotEmpty() },
    )
}

/** What [launchSentenceDetail] opens [TranslationResultActivity] on. */
internal class SentenceDetailLaunch(
    val sentence: String,
    /** The screen text [sentence] was cut from; null where it had none. */
    val sentenceScreenText: String?,
    val screenshotPath: String?,
    /** The word the screen is opened on: with one, the activity shows its
     *  Sentence/Word switcher. Null opens the sentence alone. */
    val word: String?,
    val reading: String?,
    val surface: String?,
    /** The key the embedded word page resolves with; [word] when null. */
    val lookupForm: String?,
    val lookupReading: String?,
    /** The answer the opener held about [word] in [sentence]; null with
     *  none. */
    val explanation: Explanation?,
    val cached: CachedSentence,
    /** The over-game capture sheet stepped aside for this screen and comes
     *  back when the user backs out of it
     *  ([TranslationResultActivity.EXTRA_FROM_CAPTURE_OVERLAY]). False for
     *  a launch no sheet waits on: a page opened in the app. */
    val returnsToCaptureSheet: Boolean = false,
    /** The side of the Sentence/Word switcher the screen opens on; null
     *  opens on the saved one ([Prefs.lookupPreferredView]). */
    val initialView: LookupView? = null,
    /** The finished answer the Ask section held about [sentence] where the
     *  screen is opened from, for the screen's own Ask section to show in
     *  its place ([SentenceContext.asked]); null with none. Only a launch
     *  whose opener closes as it opens hands one on (a page opened in the
     *  app): a screen that returns to its opener leaves the answer there. */
    val askAnswer: CarriedAnswer? = null,
)

/**
 * The launch of [TranslationResultActivity] on a sentence, and on a word in
 * it when [launch] names one: what the screen is opened on, with nothing
 * said of where it opens. The one intent of that screen from over a game,
 * for its two openers: the lens's open and a Words row's where the
 * floating workspace cannot present, as a screen by itself
 * ([launchSentenceDetail]), and the workspace header's open-in-full button
 * on a word's page, as a screen of the app ([InAppStack]).
 * [displayId] is the capture sheet's, read only for a launch that returns
 * to it.
 */
internal fun sentenceDetailIntent(context: Context, displayId: Int, launch: SentenceDetailLaunch): Intent =
    Intent(context, TranslationResultActivity::class.java).apply {
        if (launch.returnsToCaptureSheet) {
            // Lets the detail screen call back so the overlay re-shows on return.
            putExtra(TranslationResultActivity.EXTRA_FROM_CAPTURE_OVERLAY, true)
            putExtra(TranslationResultActivity.EXTRA_TARGET_DISPLAY_ID, displayId)
        }
        putExtra(TranslationResultActivity.EXTRA_SENTENCE_TEXT, launch.sentence)
        launch.sentenceScreenText?.let {
            putExtra(TranslationResultActivity.EXTRA_SENTENCE_SCREEN_TEXT, it)
        }
        putExtra(TranslationResultActivity.EXTRA_SCREENSHOT_PATH, launch.screenshotPath)
        // Word context → the activity surfaces the Sentence/Word toggle.
        // The key rides with the word: the embedded word page resolves
        // with it.
        launch.word?.let {
            putExtra(TranslationResultActivity.EXTRA_DRAG_WORD, it)
            putExtra(TranslationResultActivity.EXTRA_DRAG_LOOKUP_FORM, launch.lookupForm ?: it)
            launch.lookupReading?.let { r -> putExtra(TranslationResultActivity.EXTRA_DRAG_LOOKUP_READING, r) }
        }
        if (!launch.reading.isNullOrEmpty()) {
            putExtra(TranslationResultActivity.EXTRA_DRAG_READING, launch.reading)
        }
        launch.surface?.let { putExtra(TranslationResultActivity.EXTRA_DRAG_SURFACE, it) }
        if (launch.word != null) {
            putExtras(
                Bundle().apply {
                    putExplanation(TranslationResultActivity.EXTRA_DRAG_EXPLANATION, launch.explanation)
                },
            )
        }
        launch.initialView?.let {
            putExtra(TranslationResultActivity.EXTRA_DRAG_INITIAL_VIEW, it.name)
        }
        putExtras(
            Bundle().apply { putAskAnswer(TranslationResultActivity.EXTRA_ASK_ANSWER, launch.askAnswer) },
        )
        launch.cached.translation?.let {
            putExtra(TranslationResultActivity.EXTRA_DRAG_SENTENCE_TRANSLATION, it)
        }
        launch.cached.translationSource?.let {
            putExtra(TranslationResultActivity.EXTRA_DRAG_SENTENCE_TRANSLATION_SOURCE, it)
        }
        launch.cached.wordResults?.let { wr ->
            putExtra(TranslationResultActivity.EXTRA_DRAG_SENTENCE_WORDS,
                wr.keys.toTypedArray())
            putExtra(TranslationResultActivity.EXTRA_DRAG_SENTENCE_READINGS,
                wr.values.map { it.first }.toTypedArray())
            putExtra(TranslationResultActivity.EXTRA_DRAG_SENTENCE_MEANINGS,
                wr.values.map { it.second }.toTypedArray())
            putExtra(TranslationResultActivity.EXTRA_DRAG_SENTENCE_FREQ_SCORES,
                wr.values.map { it.third }.toIntArray())
        }
    }

/**
 * Starts [TranslationResultActivity] on [launch] as a screen by itself, in
 * a task of its own, on the display PlayTranslate is in front on, else
 * [displayId]: where the lens's open and a Words row's land when the
 * floating workspace cannot present ([SentenceDetailOpener]). Back from it
 * returns to what was under it, and the screen cannot be found again once
 * left, which is why an earlier one is finished first. A caller with a
 * surface of its own in the way moves it first.
 */
internal fun launchSentenceDetail(context: Context, displayId: Int, launch: SentenceDetailLaunch) {
    // Replace any previously launched TRA (MULTIPLE_TASK otherwise leaves it
    // alive in a hidden task on a possibly-wrong display).
    TranslationResultActivity.finishCurrentIfAny()
    val intent = sentenceDetailIntent(context, displayId, launch)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
    // Prefer any resumed PT activity's display, else the caller's display.
    val targetDisplay = PlayTranslateApplication.foregroundDisplayId() ?: displayId
    val opts = android.app.ActivityOptions.makeBasic()
        .setLaunchDisplayId(targetDisplay)
        .toBundle()
    context.startActivity(intent, opts)
}

/**
 * The magnifying-lens "open detail" tap + a row's Anki button, shared by the
 * floating-icon drag flow ([DragLookupController]) and the over-game capture
 * overlay ([CaptureResultOverlay]). Constructing it wires the lens's
 * onOpenTap / onAnkiTap / onAnkiLongPress; [current] supplies the tapped
 * unit's word/entry/sentence/screenshot and [currentSecondary] a secondary
 * row's at the moment of the tap — read ONCE up front in each handler,
 * before [MagnifierLens.dismiss] nulls the source's word/entry state. The
 * answer standing in the row is read with them ([contextOf]), for the same
 * reason: the dismissal puts the lens's answers away.
 */
class SourceLensActions(
    private val context: Context,
    private val displayId: Int,
    private val lens: MagnifierLens,
    /** Fired after an action put a page or an Activity in front of the user, with
     *  what it was ([LaunchKind]). The capture overlay's sheet steps aside for a
     *  page of the workspace, stashes itself for the detail Activity's Back and
     *  closes for a card's Activity; the drag flow hands it to its owner
     *  ([DragLookupController.onLaunched]): the Definitions card's host steps
     *  aside for a page, and the floating icon's lens leaves it unset (its lens
     *  IS the surface). */
    private val onLaunchedActivity: (LaunchKind) -> Unit = {},
    /** Brackets an action that closes the lens to put a page or an Activity
     *  in front of the user (the open tap, a link's, the Anki button's tap):
     *  true as the action starts, false once it has returned, with
     *  [onLaunchedActivity] fired in between when it put something up. The
     *  lens goes before what replaces it is up, so an owner for whom the
     *  lens's going is an event of its own (the Definitions card, whose end
     *  ends its presentation: [WordLookupSession]) holds that event inside
     *  the bracket until it knows what took the screen. A held one-tap is
     *  outside it: it puts nothing up. */
    private val onLaunching: (Boolean) -> Unit = {},
    /** When true (the capture overlay), the open-detail launch is tagged so
     *  [TranslationResultActivity] can signal a return back to the overlay on back. */
    private val tagDetailReturn: Boolean = false,
    /** How the open-detail tap and the Anki button reach the floating
     *  workspace (single-screen, word context present) before falling back
     *  to their Activity launches: a fresh workspace from a non-workspace
     *  surface, a push from a workspace page's own lens, or never for the
     *  in-activity hosts (camera / import), whose lens actions stay
     *  activity-routed. */
    private val route: WorkspaceRoute,
    /** The page the open-detail tap presents in the workspace. Default: the
     *  word-detail page alone (the capture sheet already shows the sentence;
     *  a page's own lens drills into a nested word). The floating-icon drag
     *  flow substitutes its Sentence/word lookup page. */
    private val detailPage: (LensDetailArgs) -> WorkspacePage = { WorkspaceWordDetailPage(it) },
    /** The finished answer the host's Ask section holds about the sentence
     *  the lens reads words from, for the page the open tap presents
     *  ([SentenceDetailOpener]'s sentenceAnswer). */
    private val sentenceAnswer: () -> CarriedAnswer? = { null },
    /** Context for the lens's split-body SECONDARY sections by index — the
     *  containing phrase (space-delimited surfaces) or a fused expression's
     *  member words (JA) — same sentence/screenshot as [current], with the
     *  secondary unit as the word: what that row's open and its Anki
     *  button act on. Null (the default) leaves
     *  [MagnifierLens.onSecondaryOpenTap] unwired; a wired provider may
     *  itself return null (no such secondary at the moment of the tap) for
     *  a no-op. */
    private val currentSecondary: ((Int) -> LensActionContext?)? = null,
    private val current: () -> LensActionContext,
) {
    /** What an action put in front of the user, so the caller can react
     *  differently. */
    enum class LaunchKind {
        /** A page of the floating workspace over the game: the word's
         *  detail, its card editor, or the Anki page while the chosen Anki
         *  app is not ready. The caller's surface is what the user comes
         *  back to when the workspace is closed, a card saved included. */
        Page,

        /** The word's detail as an Activity, where the workspace cannot
         *  open. */
        Detail,

        /** The word's card editor, or the Anki page, as an Activity: the
         *  user is done with this lookup either way. */
        Anki,
    }

    /** The open-detail tap's path ([SentenceDetailOpener]), with this
     *  lens's route and page. */
    private val detailOpener = SentenceDetailOpener(
        context, displayId, route, detailPage, tagDetailReturn, sentenceAnswer,
        onLaunched = { asPage -> onLaunchedActivity(if (asPage) LaunchKind.Page else LaunchKind.Detail) },
    )

    init {
        // "Open in detail view": the workspace detail page over the game when
        // the route can present it, else TranslationResultActivity (sentence +
        // its Sentence/Word toggle). A row's Anki button: tap opens the
        // editable review; held is the headless one-tap shortcut.
        lens.onOpenTap = { contextOf(null)?.let { openSentenceInApp(it) } }
        lens.onAnkiTap = { secondary -> contextOf(secondary)?.let { openAnkiReviewForLens(it) } }
        lens.onAnkiLongPress = { secondary -> contextOf(secondary)?.let { oneTapFromLens(it) } }
        if (currentSecondary != null) {
            lens.onSecondaryOpenTap = { i -> contextOf(i)?.let { openSentenceInApp(it) } }
        }
        // A link in a row's definitions to another word: that word's detail,
        // by the row's own open path and in the row's own sentence.
        lens.onReferenceTap = { secondary, term, reading ->
            contextOf(secondary)?.let { openSentenceInApp(it.referenced(term, reading)) }
        }
    }

    /** The context of a row: the tapped unit's ([current]), or a
     *  secondary's by index, with the answer standing in that row of the
     *  lens now ([LensActionContext.explanation]); null when there is no
     *  such secondary now. */
    private fun contextOf(secondary: Int?): LensActionContext? =
        (if (secondary == null) current() else currentSecondary?.invoke(secondary))
            ?.copy(explanation = lens.explanationOf(secondary))

    private data class LensAnkiSnapshot(
        val word: String,
        val reading: String,
        val pos: String,
        val definition: String,
        val freqScore: Int,
        val pitch: List<Int>,
        val frequencies: List<FrequencyTag>,
        val screenshotPath: String?,
        val sentence: String?,
        /** [LensActionContext.sentenceScreenText], [sentence]'s. */
        val sentenceScreenText: String?,
        val sentenceTranslation: String?,
        /** The sentence's per-word breakdown, snapshotted with the
         *  translation (and for the same reason — see
         *  [snapshotLensFieldsForAnki]). The workspace editor builds from
         *  this; the Activity route re-reads the cache in its own onCreate. */
        val sentenceWordResults: Map<String, Triple<String, String, Int>>?,
        val sourceLangCode: String,
        val audioAnchorMs: Long?,
        /** The text the editor's Notes boxes start with
         *  ([LensActionContext.explanation]'s); "" with none. */
        val notes: String,
        /** The row's [lensRowCardTarget]: the word as an unlisted target for
         *  a row with no entry, null for one with an entry. */
        val target: CardTarget?,
    )

    /** [action] closes the lens for a page or an Activity: [onLaunching]
     *  around it, the closing bracket whatever it did. */
    private inline fun launching(action: () -> Unit) {
        onLaunching(true)
        try {
            action()
        } finally {
            onLaunching(false)
        }
    }

    private fun openSentenceInApp(cur: LensActionContext) = launching {
        detailOpener.open(cur, beforeLaunch = { lens.dismiss() })
    }

    private fun openAnkiReviewForLens(cur: LensActionContext) = launching { openAnkiReview(cur) }

    private fun openAnkiReview(cur: LensActionContext) {
        val word = cur.word ?: return
        val ready = AnkiManager(context).isReady
        // Read before the lens goes: its dismissal puts the row's state away.
        val snap = if (ready) snapshotLensFieldsForAnki(word, cur.entry, cur) else null
        // The lens steps aside for whatever takes the screen, the card's
        // editor or the Anki page.
        CaptureBackendResolver.activeOverlayUi?.cancelLivePauseObligation()
        lens.dismiss()
        if (snap == null) {
            // The chosen Anki app is not ready: the Anki page, in the
            // editor's place and by the editor's route. The lens's own
            // context reaches the Activity of an in-activity host.
            val asPage = showAnkiSetup(lens.rawCtx, route, displayId, cur.screenshotPath)
            onLaunchedActivity(if (asPage) LaunchKind.Page else LaunchKind.Anki)
            return
        }
        if (openAnkiEditorWorkspace(snap)) return
        launchWordAnkiActivity(snap)
    }

    /** Single-screen: the editor opens as a floating-workspace page over
     *  the game. False (dual-screen, in-activity host) leaves the caller
     *  on the review Activity. */
    private fun openAnkiEditorWorkspace(snap: LensAnkiSnapshot): Boolean {
        val opened = route.present(snap.screenshotPath) {
                AnkiEditorPage(
                    WordAnkiReviewBinder.buildArgs(
                        word = snap.word,
                        reading = snap.reading,
                        pos = snap.pos,
                        definition = snap.definition,
                        screenshotPath = snap.screenshotPath,
                        freqScore = snap.freqScore,
                        sentenceOriginal = snap.sentence,
                        sentenceScreenText = snap.sentenceScreenText,
                        sentenceTranslation = snap.sentenceTranslation,
                        sentenceWordResults = snap.sentenceWordResults,
                        sourceLangId = Prefs(context).sourceLangId,
                        audioAnchorMs = snap.audioAnchorMs,
                        target = snap.target,
                        notes = snap.notes,
                    ),
                )
            }
        // The capture sheet steps aside for the editor's page, and is what
        // a saved card comes back to.
        if (opened) onLaunchedActivity(LaunchKind.Page)
        return opened
    }

    private fun oneTapFromLens(cur: LensActionContext) {
        val word = cur.word ?: return
        if (!AnkiManager(context).isReady) {
            openAnkiReviewForLens(cur)
            return
        }
        val prefs = Prefs(context)
        if (prefs.ankiDeckId < 0L) {
            openAnkiReviewForLens(cur)
            return
        }
        val snap = snapshotLensFieldsForAnki(word, cur.entry, cur)
        val sourceLangId = prefs.sourceLangId
        CaptureBackendResolver.activeOverlayUi?.cancelLivePauseObligation()
        lens.dismiss()
        Toast.makeText(context, R.string.anki_adding_in_progress, Toast.LENGTH_SHORT).show()
        // Run on the PROCESS-lived one-tap scope, not a caller scope — the
        // capture overlay cancels its scope on dismiss, which would silently
        // kill an in-flight send (no card, no result toast). The toast targets
        // the app context, so it still fires after any UI is gone.
        ankiOneTapSendScope.launch {
            // Sentence card (dragged word bolded) vs word card routing — incl.
            // the single-word-sentence rule — is shared via oneTapSend.
            // The pipeline is exception-free by contract; a bug that escapes
            // anyway is contained here the way launchOneTapSend contains it
            // for fragment hosts (loud log + failure toast), instead of
            // crashing the app from a detached coroutine.
            val (result, mode) = try {
                context.oneTapSend(
                    word = snap.word,
                    reading = snap.reading,
                    pos = snap.pos,
                    entry = cur.entry,
                    entries = cur.entries,
                    fallbackDefinition = snap.definition,
                    freqScore = snap.freqScore,
                    pitch = snap.pitch,
                    frequencies = snap.frequencies,
                    sentenceOriginal = snap.sentence,
                    sentenceScreenText = snap.sentenceScreenText,
                    sentenceTranslation = snap.sentenceTranslation,
                    wordsPayload = null,
                    screenshotPath = snap.screenshotPath,
                    sourceLangId = sourceLangId,
                    target = snap.target,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(ONE_TAP_TAG, "lens one-tap send escaped an exception", e)
                oneTapSendFailedToast(context.applicationContext)
                return@launch
            }
            when (result) {
                // The mapping needs UI: the workspace editor when available
                // (its NeedsMapping flow configures the mapping in-window),
                // else the review activity — the lens's existing parity.
                is AnkiSendResult.NeedsMapping ->
                    if (!openAnkiEditorWorkspace(snap)) launchWordAnkiActivity(snap)
                else -> oneTapResultToast(context.applicationContext, result, mode)
            }
        }
    }

    /** The card's fields from the row's [entry] ([lensCardFields]), with
     *  the row's sentence as the cache holds it now. */
    private fun snapshotLensFieldsForAnki(
        word: String, entry: DictionaryEntry?, cur: LensActionContext,
    ): LensAnkiSnapshot {
        val fields = lensCardFields(
            context, word, cur.reading, cur.surface, cur.lookupForm ?: word, cur.lookupReading, entry,
        )
        val sentence = cur.sentence
        val sentenceTranslation = sentence?.let {
            LastSentenceCache.translationFor(it, cur.sentenceScreenText)?.text
        }
        // Word breakdown for the editor's Sentence card, snapshotted BEFORE
        // lens.dismiss() like the translation above: dismiss resumes live
        // mode (drag flow), and a fresh capture can rotate the cache before
        // the editor binds. Null (cache already rotated) leaves the binder's
        // lazy words-fill to recompute — the same fallback the Activity
        // route has when ITS cache read misses.
        val sentenceWordResults = LastSentenceCache
            .takeIf { it.original == sentence }?.wordResults
        return LensAnkiSnapshot(
            word = word,
            reading = fields.reading,
            pos = fields.pos,
            definition = fields.definition,
            freqScore = fields.freqScore,
            pitch = fields.pitch,
            frequencies = fields.frequencies,
            screenshotPath = cur.screenshotPath,
            sentence = sentence,
            sentenceScreenText = cur.sentenceScreenText,
            sentenceTranslation = sentenceTranslation,
            sentenceWordResults = sentenceWordResults,
            sourceLangCode = Prefs(context).sourceLangId.code,
            audioAnchorMs = cur.audioAnchorMs,
            notes = cur.explanation?.text.orEmpty(),
            target = fields.target,
        )
    }

    private fun launchWordAnkiActivity(snap: LensAnkiSnapshot) {
        WordAnkiReviewActivity.finishCurrentIfAny()
        val intent = Intent(context, WordAnkiReviewActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK
            putExtra(WordAnkiReviewActivity.EXTRA_WORD, snap.word)
            putExtra(WordAnkiReviewActivity.EXTRA_READING, snap.reading)
            putExtra(WordAnkiReviewActivity.EXTRA_POS, snap.pos)
            putExtra(WordAnkiReviewActivity.EXTRA_DEFINITION, snap.definition)
            putExtra(WordAnkiReviewActivity.EXTRA_FREQ_SCORE, snap.freqScore)
            snap.screenshotPath?.let {
                putExtra(WordAnkiReviewActivity.EXTRA_SCREENSHOT_PATH, it)
            }
            snap.sentence?.let {
                putExtra(WordAnkiReviewActivity.EXTRA_SENTENCE_ORIGINAL, it)
            }
            snap.sentenceScreenText?.let {
                putExtra(WordAnkiReviewActivity.EXTRA_SENTENCE_SCREEN_TEXT, it)
            }
            snap.sentenceTranslation?.let {
                putExtra(WordAnkiReviewActivity.EXTRA_SENTENCE_TRANSLATION, it)
            }
            putExtra(WordAnkiReviewActivity.EXTRA_SOURCE_LANG, snap.sourceLangCode)
            snap.audioAnchorMs?.let {
                putExtra(WordAnkiReviewActivity.EXTRA_AUDIO_ANCHOR_MS, it)
            }
            putExtras(
                android.os.Bundle().apply {
                    putAnkiNotes(snap.notes)
                    snap.target?.let { putCardTarget(it) }
                },
            )
        }
        val targetDisplay = PlayTranslateApplication.foregroundDisplayId() ?: displayId
        val opts = android.app.ActivityOptions.makeBasic()
            .setLaunchDisplayId(targetDisplay)
            .toBundle()
        route.prepareActivityLaunch()
        context.startActivity(intent, opts)
        onLaunchedActivity(LaunchKind.Anki)
    }

}
