package com.playtranslate.ui

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withStarted
import com.playtranslate.CaptureService
import com.playtranslate.Prefs
import com.playtranslate.R
import com.playtranslate.language.DefinitionResult
import com.playtranslate.language.SourceLangId
import com.playtranslate.model.DictionaryEntry
import com.playtranslate.model.FrequencyTag
import com.playtranslate.model.PendingTranslation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

/**
 * "Headless" card-creation helpers — entry points used when the user
 * long-presses any Add-to-Anki button, so a card lands without
 * passing through the review sheet. They layer **preloading awaits**
 * on top of [Context.sendSentenceCard] / [Context.sendWordCard]:
 * either reuse the data the caller hands them, or await the same
 * [LastSentenceCache] entries the review sheet would have observed.
 *
 * `oneTapSendWord` takes the word's sentence for one thing, the card's
 * first example ([WordCardExamples.wordCardSentence]), beside the
 * translation its caller already holds. It starts no translation for it
 * and awaits none: a word hold has no wait and makes no request, and a
 * sentence with none at hand goes on the card alone. The card's SENTENCE /
 * SENTENCE_TRANSLATION fields stay "" (`AnkiCardOutputBuilder.forWord`).
 *
 * These helpers do NOT show progress indicators, dismiss UI, or open
 * the mapping dialog — surface UX stays with the call site. Fragment
 * callers go through [launchOneTapSend]; overlay/service callers launch
 * on [ankiOneTapSendScope] directly and degrade their result UX via
 * [oneTapResultToast] when their surface is gone.
 */

/**
 * Process-lived scope for one-tap sends. A long-press send runs detached
 * from the surface that launched it: the card (and its result toast) must
 * land even when that overlay / sheet / fragment is dismissed mid-send —
 * a lifecycle scope would silently cancel the card. One shared scope so
 * no call site re-derives the lifetime decision.
 */
val ankiOneTapSendScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

/**
 * Runs [send] on [ankiOneTapSendScope] and presents its result on this
 * fragment — with the send's lifetime and the presentation's lifetime
 * deliberately decoupled, because they have opposite requirements: the
 * card must OUTLIVE the fragment, while the result UI must NOT.
 *
 * Rather than guarding the presentation with lifecycle flags (`isAdded`
 * proves only attachment — not that the view exists, nor that dialogs
 * may be shown; each result arm needs a different check, which is how
 * this went wrong the first time), the safety rules are encoded
 * structurally, so there is nothing to check and nothing to race:
 *
 *  - [presentResult] runs in the VIEW-lifecycle scope, deferred by
 *    [withStarted] until the view is at least STARTED. View death
 *    cancels it before it can touch anything; STARTED implies the
 *    fragment is attached and — on minSdk 29, where onStop precedes
 *    onSaveInstanceState — that FragmentManager commits (the
 *    NeedsMapping dialog) are legal. A send that finishes while the
 *    app is backgrounded simply presents when the user returns.
 *  - If the presentation coroutine is CANCELLED before it ran (view
 *    destroyed mid-send, or while parked in [withStarted]), its
 *    completion cause triggers the degraded path: [oneTapResultToast]
 *    on [appCtx] once the send lands. The cancellation cause is the
 *    handoff signal — exactly one path presents, with no shared flag.
 *
 * [resultOf] and [modeOf] extract the [AnkiSendResult] and the
 * [CardMode] actually sent from [send]'s payload for the degraded
 * toast (identity / a static mode for sentence sends; `first` /
 * `second` for the funnel's result+mode pair).
 *
 * [send] is exception-free by design — the whole pipeline models
 * failures as [AnkiSendResult] values (the cache helpers, audio
 * resolution, and AnkiManager all contain their own throws). A bug
 * that escaped anyway would crash the app from a detached coroutine,
 * disconnected from the gesture and possibly after the UI is gone —
 * so the seam contains it: loud log plus a failure toast, exactly
 * once, through whichever presentation path is live.
 */
fun <T> Fragment.launchOneTapSend(
    appCtx: Context,
    send: suspend () -> T,
    resultOf: (T) -> AnkiSendResult,
    modeOf: (T) -> CardMode,
    presentResult: (T) -> Unit,
) {
    val sendJob = ankiOneTapSendScope.async {
        try {
            Result.success(send())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(ONE_TAP_TAG, "one-tap send escaped an exception", e)
            Result.failure(e)
        }
    }
    val viewLifecycle = viewLifecycleOwner
    val presentation = viewLifecycle.lifecycleScope.launch {
        val payload = sendJob.await().getOrElse {
            oneTapSendFailedToast(appCtx)
            return@launch
        }
        viewLifecycle.lifecycle.withStarted { presentResult(payload) }
    }
    presentation.invokeOnCompletion { cause ->
        if (cause is CancellationException) {
            ankiOneTapSendScope.launch {
                sendJob.await().fold(
                    onSuccess = { oneTapResultToast(appCtx, resultOf(it), modeOf(it)) },
                    onFailure = { oneTapSendFailedToast(appCtx) },
                )
            }
        }
    }
}

/** Failure surface for a send whose exception was contained at the
 *  [launchOneTapSend] boundary: same message the dispatcher uses for a
 *  rejected card, on the app context so it works from any state. */
internal fun oneTapSendFailedToast(appCtx: Context) {
    Toast.makeText(appCtx, R.string.anki_send_failed_message, Toast.LENGTH_LONG).show()
}

/** Mode-named success message for one-tap sends. One-tap applies the
 *  remembered card mode with no UI showing it, so the toast names what
 *  was actually created — a silently-applied WORD default is visible
 *  immediately instead of discovered later in AnkiDroid. */
fun ankiAddedSuccessRes(mode: CardMode): Int = when (mode) {
    CardMode.WORD     -> R.string.anki_added_word_success
    CardMode.SENTENCE -> R.string.anki_added_sentence_success
}

internal const val ONE_TAP_TAG = "AnkiOneTap"

/**
 * Result surfacing for a one-tap send whose launching UI is gone by the
 * time the send finishes: success / failure toasts on the app context.
 * [AnkiSendResult.NeedsMapping] adds nothing here — the dispatcher already
 * toasted the explanation, and the mapping dialog needs UI that no longer
 * exists.
 */
fun oneTapResultToast(appCtx: Context, result: AnkiSendResult, mode: CardMode) {
    when (result) {
        is AnkiSendResult.Success -> Toast.makeText(
            appCtx,
            result.shortfallRes() ?: ankiAddedSuccessRes(mode),
            Toast.LENGTH_SHORT,
        ).show()
        is AnkiSendResult.Failed -> Toast.makeText(
            appCtx,
            result.message ?: appCtx.getString(result.messageRes),
            Toast.LENGTH_LONG,
        ).show()
        is AnkiSendResult.NeedsMapping -> Unit
        // Unreachable on one-tap: no oversizePrompt is passed, so the
        // dispatcher auto-simplifies instead of asking.
        is AnkiSendResult.Declined -> Unit
    }
}

/**
 * Sentence one-tap. Awaits any in-flight translation / word-lookup
 * the caller didn't already have, then sends the card with the
 * user's saved audio prefs.
 *
 * Defaults mirror the review sheet exactly:
 *  - With a [targetWord] in the resolved lookup, that one word is
 *    the selected target and (if [Prefs.ankiWordAudioEnabled] is on)
 *    gets per-target-word audio. The lens / popup paths use this.
 *  - Without a [targetWord], NO words are selected — the card has
 *    the sentence + translation but no bolded target, matching what
 *    a freshly-opened sheet looks like on the result-screen flow
 *    before the user picks targets manually. No per-word audio is
 *    synthesized either.
 *
 * @param translation   pre-resolved sentence translation; null OR BLANK
 *   awaits via [resolveAnkiTranslation] — blank is the deferred results'
 *   "never ran" sentinel, and callers reading `translatedText` straight
 *   off a result (the word-detail context chain) pass it through
 *   un-normalized, so the sink must treat both spellings as unresolved
 * @param screenText    the screen text [original] was cut from
 *   ([com.playtranslate.translation.SentenceScreenText]), as the launching
 *   surface carried it beside the sentence; null where it has none. What
 *   the lazy translate is made within. No default: every caller says which
 * @param pendingTranslation the result's deferred-translation payload, when
 *   the launching surface had one — routes the lazy translate through the
 *   deferred completion (see [ankiTranslationFor]) so the capture's History
 *   rows fill instead of a bare translateOnce leaving them null
 * @param wordsPayload  pre-resolved words + surface forms,
 *   snapshotted atomically (e.g. from a single
 *   [TranslationResultViewModel.WordLookupsState.Settled] read), or
 *   null to await via [LastSentenceCache.awaitOrStartWordLookups].
 *   The pair-shape matters: reading
 *   [LastSentenceCache.surfaceForms] separately races against
 *   live-mode rotating the cache between sentences, so callers
 *   MUST NOT split the read across two field accesses.
 * @param targetWord    when non-null and present in the lookup, the
 *   sole selected target on the card (drag-lens / word-popup)
 * @param target        [targetWord] as the opener found it in [original]
 *   (the word detail page keys one): placed into the lookup's rows with
 *   [withCardTarget] first, so the card is for that word even where the
 *   sentence's analysis chose another there
 */
suspend fun Context.oneTapSendSentence(
    original: String,
    screenText: String?,
    translation: String?,
    wordsPayload: LastSentenceCache.WordsPayload?,
    screenshotPath: String?,
    sourceLangId: SourceLangId,
    targetWord: String? = null,
    pendingTranslation: PendingTranslation? = null,
    target: CardTarget? = null,
): AnkiSendResult {
    val ctx = this
    val prefs = Prefs(ctx)
    // The app and its deck as they are at the hold, read before anything
    // below waits: a pending translation can take seconds, with nothing on
    // screen to keep the user from choosing another app meanwhile, and the
    // card goes to what was chosen when it was asked for.
    val deck = prefs.ankiDeckTarget

    // Blank-aware, not just null-aware: deferred results carry "" as their
    // translatedText, and not every caller normalizes it to null before
    // passing it here. A blank slipping through as "the translation" would
    // send an empty card AND skip the deferred completion the pending
    // exists for.
    val resolvedTranslation: String = translation?.takeIf { it.isNotBlank() } ?: run {
        // If the service isn't alive we have no way to translate, so fall
        // back to the empty string — the card will land without a
        // translation field rather than failing the send (the null outcome
        // is resolveAnkiTranslation's contained-failure signal).
        val outcome = resolveAnkiTranslation(pendingTranslation, original, screenText)
        outcome?.text.orEmpty()
    }

    val resolvedWords: Map<String, Triple<String, String, Int>>
    val resolvedSurfaces: Map<String, String>
    val resolvedEnrichment: Map<String, WordEnrichment>
    if (wordsPayload != null && wordsPayload.isTrustedFor(original)) {
        // Use the caller's atomic snapshot — words, surfaces, and
        // enrichment are guaranteed to be from the same lookup pass, and
        // isTrustedFor proved (via the carried annotation) that the pass
        // ran against the CURRENT import generation for THIS sentence.
        resolvedWords = wordsPayload.results
        resolvedSurfaces = wordsPayload.surfaces
        resolvedEnrichment = wordsPayload.enrichment
    } else {
        // No supplied snapshot, or one that can't prove freshness (a
        // Yomitan mutation after the rows settled, a hand-built payload
        // with no annotation): re-derive through the cache, whose own
        // generation gate refreshes stale words — an instant hit when the
        // cache is fresh.
        val payload = LastSentenceCache.awaitOrStartWordLookups(ctx, original)
        resolvedWords = payload.results
        resolvedSurfaces = payload.surfaces
        resolvedEnrichment = payload.enrichment
    }
    val lookupEntries: List<SentenceAnkiHtmlBuilder.WordEntry> =
        resolvedWords.map { (w, triple) ->
            SentenceAnkiHtmlBuilder.WordEntry(
                w,
                triple.first,
                triple.second,
                triple.third,
                surfaceForm = resolvedSurfaces[w] ?: "",
                pitch = resolvedEnrichment[w]?.pitch.orEmpty(),
                frequencies = resolvedEnrichment[w]?.frequencies.orEmpty(),
                isCommon = resolvedEnrichment[w]?.isCommon ?: false,
                senses = resolvedEnrichment[w]?.senses.orEmpty(),
            )
        }
    // The card's own word placed as the review sheet places it, with the
    // reading override that comes with it.
    val cardWords = withCardTarget(
        lookupEntries,
        if (target != null && targetWord != null) resolveCardTarget(ctx, sourceLangId, targetWord, target) else null,
        original,
    )
    val wordEntries = cardWords.words

    // Match the sheet's defaults exactly:
    //  - With a target word (lens / popup path), select only that
    //    word. SentenceAnkiContentView.handleAudioPick does the same.
    //  - Without a target word (translation-result path), start with
    //    NO words selected. The sheet leaves selectedWords empty and
    //    relies on the user toggling targets via the per-word rows;
    //    one-tap honors that by sending a target-free sentence card.
    //    AnkiCardOutputBuilder.forSentence handles the no-highlight
    //    case by falling EXPRESSION back to the sentence text.
    val selectedWordsSet: Set<String> =
        if (targetWord != null && wordEntries.any { it.word == targetWord })
            setOf(targetWord)
        else
            emptySet()
    // Per-target-word audio: the sheet seeds each target's audio
    // toggle from prefs.ankiWordAudioEnabled (SentenceAnkiContentView.wordAudio).
    // Mirror that — every selected target gets word audio when the
    // pref is on. With selectedWords empty (path A), this is empty
    // too; no extra TTS synthesis.
    val targetWordAudio: Set<String> =
        if (prefs.ankiWordAudioEnabled) selectedWordsSet else emptySet()
    val input = SentenceSendInput(
        original = original,
        translation = resolvedTranslation,
        words = wordEntries,
        selectedWords = selectedWordsSet,
        sourceLangId = sourceLangId,
        // No editor decides a one-tap card's crop: the send cuts the frame to
        // the game picture it finds in it, the whole frame where it finds none.
        screenshot = screenshotPath?.let { ScreenshotAttachment(it, findGamePicture = true) },
        includeSentenceAudio = prefs.ankiSentenceAudioEnabled,
        // One-tap has no sheet, so there is no note to type.
        notes = "",
        // Audio selections stay at their Auto defaults — the registry's
        // Commons-first → TTS resolution with the user's saved voice,
        // exactly what a freshly-opened sheet sends. (One-tap used to
        // bypass the registry and synthesize with the engine-default
        // voice, silently ignoring the picked voice.)
        targetWordAudioWords = targetWordAudio,
        examplesHtml = "",
        readingOverride = cardWords.readingOverride,
    )
    return ctx.sendSentenceCard(input, deck)
}

/**
 * Word one-tap. No preloading: the caller already has the resolved
 * [entry], or null for a word no dictionary lists (a lens row that showed
 * no definitions still offers Anki), whose card goes with the Definition
 * [fallbackDefinition] gives it, empty from the lens.
 * The Definition field is the same one the review sheet would send for an
 * unedited entry: [WordCardDefinition] rendered by the pipeline, imported
 * groups styled through their structured glossaries when the dictionary
 * carries them. [defResult] is the surface's target-language tier when it
 * resolved one (the detail page); null keeps the pack's own glosses, and
 * [fallbackDefinition] is the flat text used only when the entry has no
 * renderable senses. [entries] is every entry the lookup returned
 * ([entry] first): the surfaces' sense rows flatten across POS-split
 * entries, and the card must match what they showed. [sentence] is the
 * sentence the word came with, the card's one example (one-tap has no
 * "More examples" list); null for none.
 */
suspend fun Context.oneTapSendWord(
    word: String,
    reading: String,
    pos: String,
    entry: DictionaryEntry?,
    entries: List<DictionaryEntry>,
    defResult: DefinitionResult?,
    fallbackDefinition: String,
    freqScore: Int,
    pitch: List<Int>,
    frequencies: List<FrequencyTag>,
    screenshotPath: String?,
    sourceLangId: SourceLangId,
    sentence: CardExample?,
): AnkiSendResult {
    val ctx = this
    val prefs = Prefs(ctx)
    // At the hold, as the sentence one-tap reads it: see oneTapSendSentence.
    val deck = prefs.ankiDeckTarget
    val input = WordSendInput(
        word = word,
        reading = reading,
        pos = pos,
        freqScore = freqScore,
        pitch = pitch,
        frequencies = frequencies,
        sourceLangId = sourceLangId,
        // No editor decides a one-tap card's crop: the send cuts the frame to
        // the game picture it finds in it, the whole frame where it finds none.
        screenshot = screenshotPath?.let { ScreenshotAttachment(it, findGamePicture = true) },
        includeWordAudio = prefs.ankiWordAudioEnabled,
        // One-tap has no sheet, so there is no note to type.
        notes = "",
        // wordSelection stays Auto — saved-voice TTS (Commons-first when
        // enabled), matching the sheet's default cell.
        definition = WordCardDefinition(
            fallback = fallbackDefinition,
            entry = entry,
            entries = entries,
            defResult = defResult,
            targetLang = prefs.targetLang,
        ),
        examples = listOfNotNull(sentence),
    )
    return ctx.sendWordCard(input, deck)
}

/**
 * One-tap funnel: routes to a word or sentence card so the long-press call
 * sites don't each re-decide. Absent / just-the-word sentence
 * ([sentenceIsJustTheWord]) forces a word card; when a real surrounding
 * sentence exists, the remembered default ([Prefs.ankiPreferredCardMode] —
 * written by the review sheet's Sentence/Word toggle) picks the shape, so
 * a long-press creates the same card the sheet would open on. A word-routed
 * send keeps the sentence as the card's first example, with
 * [sentenceTranslation] where the caller holds one, and translates nothing
 * (see the file doc above): a deferred [pendingTranslation] completes on
 * its usual reveal trigger instead of this send.
 *
 * Returns the send result plus the [CardMode] actually used — callers
 * surface mode-specific recovery (the review-sheet NeedsMapping dialog)
 * and the mode-named success toast from it. [target] is [word] as the
 * opener found it in the sentence ([oneTapSendSentence]'s); a word card
 * has no use for it. A null [entry] is a word no dictionary lists: its
 * word card has the Definition [fallbackDefinition] gives it, and its
 * sentence card marks it through an [CardTarget.unlisted] [target].
 * [sentenceScreenText] is the screen text [sentenceOriginal] was cut from
 * ([oneTapSendSentence]'s), null where the caller has none.
 */
suspend fun Context.oneTapSend(
    word: String,
    reading: String,
    pos: String,
    entry: DictionaryEntry?,
    entries: List<DictionaryEntry>,
    fallbackDefinition: String,
    freqScore: Int,
    pitch: List<Int>,
    frequencies: List<FrequencyTag>,
    sentenceOriginal: String?,
    sentenceScreenText: String?,
    sentenceTranslation: String?,
    wordsPayload: LastSentenceCache.WordsPayload?,
    screenshotPath: String?,
    sourceLangId: SourceLangId,
    pendingTranslation: PendingTranslation? = null,
    defResult: DefinitionResult? = null,
    target: CardTarget? = null,
): Pair<AnkiSendResult, CardMode> =
    if (sentenceIsJustTheWord(sentenceOriginal, word) ||
        Prefs(this).ankiPreferredCardMode == CardMode.WORD) {
        oneTapSendWord(
            word = word,
            reading = reading,
            pos = pos,
            entry = entry,
            entries = entries,
            defResult = defResult,
            fallbackDefinition = fallbackDefinition,
            freqScore = freqScore,
            pitch = pitch,
            frequencies = frequencies,
            screenshotPath = screenshotPath,
            sourceLangId = sourceLangId,
            sentence = WordCardExamples.wordCardSentence(sentenceOriginal, sentenceTranslation, word),
        ) to CardMode.WORD
    } else {
        oneTapSendSentence(
            original = sentenceOriginal!!,
            screenText = sentenceScreenText,
            translation = sentenceTranslation,
            wordsPayload = wordsPayload,
            screenshotPath = screenshotPath,
            sourceLangId = sourceLangId,
            targetWord = word,
            // Word routed to a sentence card: the sentence half is the
            // deferred result's — its pending must ride, or the sentence
            // branch would translate without completing (null rows).
            pendingTranslation = pendingTranslation,
            target = target,
        ) to CardMode.SENTENCE
    }

/**
 * The Anki flows' lazy sentence translation. A deferred CAPTURE result
 * routes through [CaptureService.completeDeferredTranslation] — one backend
 * batch that also fills the capture's null History rows and feeds the
 * context ring under its capture-time eligibility, idempotently — instead
 * of a bare translateOnce that would leave those rows null forever (the
 * launching surface may already be dismissed, so no funnel of its own will
 * run). Everything else (no pending; a sentence-shape pending, whose
 * deliberate-row attach rules live in the launching activity's funnel)
 * keeps the plain on-demand translate, within [screenText] where the
 * sentence was cut from a screen that held more
 * ([com.playtranslate.translation.SentenceScreenText]). A capture's
 * completion takes none: its groups are sent together.
 *
 * Throws when no service is alive or the completion produced nothing —
 * [resolveAnkiTranslation] contains the throw as a null outcome (the
 * sheet's "couldn't translate" hint / the one-tap's empty field).
 */
internal suspend fun ankiTranslationFor(
    pending: PendingTranslation?,
    text: String,
    screenText: String?,
): LastSentenceCache.TranslationOutcome {
    val svc = CaptureService.instance ?: error("CaptureService unavailable")
    if (pending != null && pending.isCapture) {
        val perGroup = svc.completeDeferredTranslation(pending)
        val joined = perGroup.joinToString("\n\n") { it.text }
        if (joined.isBlank()) error("deferred completion produced no translation")
        return LastSentenceCache.TranslationOutcome(
            joined, perGroup.mapNotNull { it.backendDisplayName }.firstOrNull(),
        )
    }
    val gt = svc.translateOnce(text, screenText)
    return LastSentenceCache.TranslationOutcome(gt.text, gt.backendDisplayName)
}

/**
 * Resolve the Anki flows' lazy sentence translation. A capture pending
 * NEVER goes through the sentence-text cache gate: [LastSentenceCache] is
 * keyed by what was translated, not by who asked, so a warm entry written by a non-attaching path (the
 * word sheet's fill, an earlier same-text lookup) would return before the
 * lambda runs — skipping [CaptureService.completeDeferredTranslation] and
 * leaving the capture's null History rows exactly as this routing exists to
 * fill. The completion is idempotent and cache-served at the group layer,
 * so bypassing the gate costs at most one cache-hit batch. Everything else
 * keeps the cache's await-or-start coalescing. Null = translation isn't
 * possible right now (no service, completion produced nothing).
 *
 * CALLER CONTRACT: pass [pending] only alongside its own result's full
 * original text — a capture completion translates the pending's group
 * texts, so pairing it with any other [text] (an edited sentence, a
 * different line) would return content that doesn't match.
 *
 * [screenText] is the screen text [text] is translated within, where the
 * caller's sentence has one (a sentence a lens cut from a screen, a card's
 * Original by [com.playtranslate.translation.SentenceScreenText.ofCardOriginal]);
 * null otherwise. It has no default, so that no caller translates a
 * looked-up sentence alone by leaving it out. The cache answers for the
 * two together: a translation it holds of [text] is served only when it
 * was made within this same screen text
 * ([LastSentenceCache.awaitOrStartTranslation]).
 */
internal suspend fun resolveAnkiTranslation(
    pending: PendingTranslation?,
    text: String,
    screenText: String?,
): LastSentenceCache.TranslationOutcome? {
    return if (pending != null && pending.isCapture) {
        try {
            ankiTranslationFor(pending, text, screenText)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("AnkiOneTapDispatch", "deferred Anki translation failed: ${e.message}")
            null
        }
    } else {
        LastSentenceCache.awaitOrStartTranslation(text, screenText) { ankiTranslationFor(pending, it, screenText) }
    }
}
