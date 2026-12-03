package com.playtranslate.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.playtranslate.AnkiManager
import com.playtranslate.PlayTranslateApplication
import com.playtranslate.R
import com.playtranslate.language.SourceLangId
import com.playtranslate.model.PendingTranslation
import kotlinx.coroutines.launch

/**
 * Everything a surface needs to make a sentence card: the sentence, its
 * translation (blank while deferred — [pendingTranslation] then rides so
 * the editor's lazy fill runs the deferred COMPLETION, History rows and
 * all), the capture, and the words as one LOCKED snapshot ([words]) — the
 * blank-meaning transport requires the meaning slots and the enrichment to
 * come from the SAME maps, and the process-global cache can rotate between
 * separate reads.
 */
data class SentenceAnkiArgs(
    val original: String,
    /** The screen text [original] was cut from
     *  ([com.playtranslate.model.TranslationResult.screenText]), which the
     *  editor's translation fills and a one-tap send's lazy translate are
     *  made within; null for a capture's whole text, which has none until
     *  the editor trims it
     *  ([com.playtranslate.translation.SentenceScreenText.ofCardOriginal]). */
    val screenText: String?,
    val translation: String,
    val screenshotPath: String?,
    val sourceLangId: SourceLangId,
    val pendingTranslation: PendingTranslation?,
    /** Game-audio ring anchor: when the sentence's capture happened, so the
     *  trim view opens at the line's own moment. Null without a capture. */
    val audioAnchorMs: Long?,
    val words: LastSentenceCache.WordsPayload?,
    /** The text the editor's Notes box starts with: what was answered about
     *  the sentence on the surface that opens it, its Ask section's answer
     *  and its words' explain answers ([sentenceCardNote]), "" with none.
     *  The editor's alone: a one-tap send has no box to start and sends no
     *  note. */
    val notes: String,
)

/**
 * The card editor's word rows from one lookup pass — every field read from
 * THIS payload, so surfaces and enrichment always belong to the results
 * beside them (reading [LastSentenceCache]'s global fields separately would
 * race a rotation to another sentence). The one mapping behind every lazy
 * words fill of [SentenceAnkiContentView]: the word editor's sentence tab,
 * [AnkiReviewBottomSheet] and [AnkiSentenceEditorPage].
 */
fun LastSentenceCache.WordsPayload.toWordEntries(): List<SentenceAnkiHtmlBuilder.WordEntry> =
    results.map { (w, triple) ->
        SentenceAnkiHtmlBuilder.WordEntry(
            w, triple.first, triple.second, triple.third,
            surfaceForm = surfaces[w].orEmpty(),
            pitch = enrichment[w]?.pitch.orEmpty(),
            frequencies = enrichment[w]?.frequencies.orEmpty(),
            isCommon = enrichment[w]?.isCommon ?: false,
            senses = enrichment[w]?.senses.orEmpty(),
        )
    }

/** What [presentSentenceAnkiReview] put in front of the user. */
enum class SentenceAnkiShown {
    /** The card editor, as a workspace page: the caller's surface stays
     *  up under it. */
    EDITOR_PAGE,

    /** The Anki page, as a workspace page: the chosen Anki app is not
     *  ready, and the card is still to be asked for once it is. */
    SETUP_PAGE,

    /** An Activity (the card's review, or the Anki page), launched after
     *  the route's [WorkspaceRoute.prepareActivityLaunch]. */
    ACTIVITY,
}

/**
 * Present the editable sentence card from an over-game surface — the one
 * entry the capture sheet, the detached window and the workspace's
 * Sentence page share. With a [route] that can present, the editor opens
 * as a floating-workspace page receiving the payload as OBJECTS (the
 * size-gated intent transport below is bypassed entirely); otherwise as
 * [SentenceAnkiReviewActivity], after the route's
 * [WorkspaceRoute.prepareActivityLaunch] (a workspace page tears its window
 * down first, else it would sit above the launched activity).
 *
 * While the chosen Anki app is not ready, the Anki page is presented in
 * the editor's place, the same two ways ([showAnkiSetup]). [ctx] is the
 * caller's own context: a sheet hosted in an Activity pushes that page on
 * the Activity's task through it.
 */
fun presentSentenceAnkiReview(
    ctx: Context,
    displayId: Int,
    route: WorkspaceRoute,
    args: SentenceAnkiArgs,
): SentenceAnkiShown {
    val app = ctx.applicationContext
    if (!AnkiManager(app).isReady) {
        return if (showAnkiSetup(ctx, route, displayId, args.screenshotPath)) {
            SentenceAnkiShown.SETUP_PAGE
        } else {
            SentenceAnkiShown.ACTIVITY
        }
    }
    val opened = route.present(args.screenshotPath) {
        AnkiSentenceEditorPage(
            original = args.original,
            screenText = args.screenText,
            translation = args.translation,
            wordResults = args.words?.results ?: emptyMap(),
            surfaceForms = args.words?.surfaces ?: emptyMap(),
            wordEnrichment = args.words?.enrichment ?: emptyMap(),
            screenshotPath = args.screenshotPath,
            sourceLangId = args.sourceLangId,
            pendingTranslation = args.pendingTranslation,
            audioAnchorMs = args.audioAnchorMs,
            notes = args.notes,
        )
    }
    if (opened) return SentenceAnkiShown.EDITOR_PAGE
    route.prepareActivityLaunch()
    launchSentenceAnkiReview(app, displayId, args)
    return SentenceAnkiShown.ACTIVITY
}

/** The launch of [SentenceAnkiReviewActivity] on a sentence card: the
 *  payload as size-gated intent extras (see [transportPayloadFor]), with
 *  nothing said of where the screen opens. One intent for its two
 *  openers: a screen by itself over a game ([launchSentenceAnkiReview]),
 *  and a screen of the app for a workspace editor opened there
 *  ([InAppStack]). */
fun sentenceAnkiReviewIntent(app: Context, args: SentenceAnkiArgs): Intent =
    Intent(app, SentenceAnkiReviewActivity::class.java).apply {
        putExtra(SentenceAnkiReviewActivity.EXTRA_SENTENCE, args.original)
        args.screenText?.let { putExtra(SentenceAnkiReviewActivity.EXTRA_SCREEN_TEXT, it) }
        putExtra(SentenceAnkiReviewActivity.EXTRA_TRANSLATION, args.translation)
        // A deferred result's translation is blank — carry the pending so
        // the sheet's lazy fill runs the deferred COMPLETION (History rows
        // fill too). The launching surface goes away with its own funnel,
        // so the sheet is the completion's only carrier.
        args.pendingTranslation?.let {
            putExtra(SentenceAnkiReviewActivity.EXTRA_PENDING_TRANSLATION, it)
        }
        args.screenshotPath?.let { putExtra(SentenceAnkiReviewActivity.EXTRA_SCREENSHOT_PATH, it) }
        putExtra(SentenceAnkiReviewActivity.EXTRA_SOURCE_LANG, args.sourceLangId.code)
        args.audioAnchorMs?.let {
            putExtra(SentenceAnkiReviewActivity.EXTRA_AUDIO_ANCHOR_MS, it)
        }
        putExtras(Bundle().apply { putAnkiNotes(args.notes) })
        args.words?.let { snap ->
            val keys = snap.results.keys.toTypedArray()
            // Size-gated pair: normally senses ride EXTRA_ENRICHMENT and
            // sense-bearing meaning slots are blanked (definition text
            // crosses the binder once; meaningFromTransport re-derives on
            // the sheet's read side). An oversized senses payload ships
            // stripped enrichment + real flat meanings instead — see
            // transportPayloadFor. Safe ONLY because every extra reads
            // the same [snap]: a blank slot's senses are the senses that
            // cross.
            val transport = transportPayloadFor(keys, snap.results, snap.enrichment)
            putExtra(SentenceAnkiReviewActivity.EXTRA_WORDS, keys)
            putExtra(SentenceAnkiReviewActivity.EXTRA_READINGS,
                snap.results.values.map { it.first }.toTypedArray())
            putExtra(SentenceAnkiReviewActivity.EXTRA_MEANINGS, transport.meanings)
            putExtra(SentenceAnkiReviewActivity.EXTRA_FREQ_SCORES,
                snap.results.values.map { it.third }.toIntArray())
            putExtra(SentenceAnkiReviewActivity.EXTRA_SURFACES,
                keys.map { snap.surfaces[it] ?: "" }.toTypedArray())
            putExtra(SentenceAnkiReviewActivity.EXTRA_ENRICHMENT, transport.enrichment)
        }
    }

/** The Activity route for a sentence card from over a game:
 *  [SentenceAnkiReviewActivity] as a screen by itself, in a task of its
 *  own, which is why an earlier one is finished first. Lands on the
 *  foreground PT display when there is one, else [displayId]. The chosen
 *  Anki app being ready is the caller's ([presentSentenceAnkiReview]). */
fun launchSentenceAnkiReview(app: Context, displayId: Int, args: SentenceAnkiArgs) {
    SentenceAnkiReviewActivity.finishCurrentIfAny()
    val intent = sentenceAnkiReviewIntent(app, args)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
    val targetDisplay = PlayTranslateApplication.foregroundDisplayId() ?: displayId
    val opts = android.app.ActivityOptions.makeBasic().setLaunchDisplayId(targetDisplay).toBundle()
    app.startActivity(intent, opts)
}

/**
 * Headless one-tap send of a sentence card from an over-game surface.
 * Runs on the PROCESS-lived one-tap scope, not the surface's: a surface
 * that dismisses on the gesture would otherwise silently kill an in-flight
 * send (no card, no result toast). Every outcome is reported by Toast on
 * the app context, so nothing is lost by the surface being gone when the
 * send lands. [onNeedsMapping] runs on Main when the mapping needs UI —
 * the caller reopens its review only while it is still on screen. The
 * gates (AnkiDroid installed, permission, a deck picked) are the caller's;
 * it falls back to the review on any of them.
 */
fun launchSentenceOneTap(app: Context, args: SentenceAnkiArgs, onNeedsMapping: () -> Unit) {
    Toast.makeText(app, R.string.anki_adding_in_progress, Toast.LENGTH_SHORT).show()
    ankiOneTapSendScope.launch {
        val sendResult = app.oneTapSendSentence(
            original = args.original,
            screenText = args.screenText,
            translation = args.translation.takeIf { it.isNotEmpty() },
            wordsPayload = args.words,
            screenshotPath = args.screenshotPath,
            sourceLangId = args.sourceLangId,
            // Deferred result: the lazy translate runs the deferred
            // COMPLETION (History rows fill too). This scope outlives the
            // surface, so the attach survives a dismissal mid-send.
            pendingTranslation = args.pendingTranslation,
        )
        when (sendResult) {
            is AnkiSendResult.NeedsMapping -> onNeedsMapping()
            else -> oneTapResultToast(app, sendResult, CardMode.SENTENCE)
        }
    }
}
