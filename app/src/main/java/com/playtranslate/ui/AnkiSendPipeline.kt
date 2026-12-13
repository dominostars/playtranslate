package com.playtranslate.ui

import android.content.Context
import android.util.Log
import androidx.fragment.app.Fragment
import com.google.gson.JsonArray
import com.playtranslate.AnkiDeckTarget
import com.playtranslate.R
import com.playtranslate.audio.Attribution
import com.playtranslate.audio.AudioRequest
import com.playtranslate.audio.AudioSelection
import com.playtranslate.vocab.HiddenWordsStore
import com.playtranslate.audio.AudioSelections
import com.playtranslate.audio.ResolvedAudio
import com.playtranslate.language.ReadingOverride
import com.playtranslate.language.SourceLangId
import com.playtranslate.language.SourceLanguageEngines
import com.playtranslate.model.FrequencyTag
import com.playtranslate.yomitan.TermGlossary
import com.playtranslate.yomitan.YomitanDataStore
import java.io.File

/**
 * Shared "synthesize audio → dispatch → clean up" envelope. Both the
 * review sheets and the one-tap helpers call into this file so the
 * audio handling and temp-file lifecycle live in one place.
 *
 * The pipeline does NOT own:
 *  - **Preloading** (waiting for in-flight translation or word lookups
 *    to land). Sheets preload eagerly on view-create; one-tap helpers
 *    await the same caches before building the input.
 *  - **Result-handling UX** (toast, dismiss, fragment-result, button
 *    restore). Each caller maps [AnkiSendResult] onto its own surface.
 */

/**
 * True when [sentenceOriginal] adds nothing over the headword [word] — it's
 * absent, or equals the word once whitespace is stripped (a single-word lookup
 * whose "sentence" is just the word). The Anki flow uses this as the **one**
 * shared rule for "is there a real sentence here?", so every entry point treats
 * such a case as a plain word card instead of a degenerate Sentence card that
 * merely repeats the headword.
 *
 * Whitespace-stripped comparison mirrors
 * [TranslationResultViewModel.WordLookupsState.Settled.singleWordRow]; punctuation
 * stays significant (a trailing 。 means there is genuinely more than the bare word).
 */
fun sentenceIsJustTheWord(sentenceOriginal: String?, word: String): Boolean {
    if (sentenceOriginal == null) return true
    fun bare(s: String) = s.filterNot(Char::isWhitespace)
    return bare(sentenceOriginal) == bare(word)
}

/** Inputs needed to send a sentence card. Mirrors the fields of
 *  [SentenceAnkiContentView.CardData] plus the audio-toggle state
 *  the sheet keeps separately. One-tap callers build this directly
 *  from their available context. */
data class SentenceSendInput(
    val original: String,
    val translation: String,
    val words: List<SentenceAnkiHtmlBuilder.WordEntry>,
    val selectedWords: Set<String>,
    val sourceLangId: SourceLangId,
    /** The screenshot to attach, with the crop the send applies to it;
     *  null = none. */
    val screenshot: ScreenshotAttachment?,
    val includeSentenceAudio: Boolean,
    /** The note the user typed for this card on the sheet, raw. Required
     *  (not defaulted) so every construction site says what it sends: a
     *  sheet its Notes box, one-tap "" (it has no sheet to type in). */
    val notes: String,
    /** Words whose per-target audio is enabled. Empty in one-tap (the
     *  sheet's per-word toggle isn't surfaced). */
    val targetWordAudioWords: Set<String> = emptySet(),
    /** Multi-source audio selection for the sentence cell. [AudioSelection.Auto]
     *  (the default, and what one-tap sends) is the registry's Commons-first →
     *  TTS resolution with the user's saved voice — a fresh sheet's behavior. */
    val sentenceSelection: AudioSelection = AudioSelection.Auto,
    /** Per-target-word audio selections. Missing entry = [AudioSelection.Auto]. */
    val wordSelections: Map<String, AudioSelection> = emptyMap(),
    /** Pre-built Tatoeba "more examples" block for the structured
     *  path's EXAMPLE_SENTENCES content source. The word-tab's
     *  sentence flow has examples; the result-screen sentence flow
     *  passes empty. */
    val examplesHtml: String = "",
    /** How the card reads the stretch of [original] its own word was found
     *  as, where the sentence's analysis chose another word there
     *  ([withCardTarget]): its furigana, word wrappers and sentence audio
     *  all follow it. Null = the analysis as it is. */
    val readingOverride: ReadingOverride? = null,
)

/** Inputs needed to send a word card. The Definition field arrives as
 *  DATA ([definition]) — the pipeline fetches its structured-glossary
 *  payload and renders both the default model's class-styled HTML and the
 *  structured path's inline-styled HTML, so the sheet and one-tap cannot
 *  drift (see [WordCardDefinition]). */
data class WordSendInput(
    val word: String,
    val reading: String,
    val pos: String,
    val freqScore: Int,
    /** Pitch downsteps + per-dictionary frequencies for the word (from
     *  `entry.headwordDisplay(word)`), feeding the structured path's
     *  PITCH_POSITION / FREQUENCY_* sources. Required (not defaulted) so a
     *  word-send construction site that forgets to thread them is a compile
     *  error rather than a silently-blank field. */
    val pitch: List<Int>,
    val frequencies: List<FrequencyTag>,
    val sourceLangId: SourceLangId,
    /** The screenshot to attach, with the crop the send applies to it;
     *  null = none. */
    val screenshot: ScreenshotAttachment?,
    val includeWordAudio: Boolean,
    /** The note the user typed for this card on the sheet, raw; required
     *  for the reason [SentenceSendInput.notes] is. */
    val notes: String,
    /** Multi-source audio selection for the headword (Commons-first → TTS).
     *  [AudioSelection.Auto] (the default, and what one-tap sends) resolves
     *  the user's saved voice — see [SentenceSendInput.sentenceSelection]. */
    val wordSelection: AudioSelection = AudioSelection.Auto,
    /** What the Definition field renders: the resolved entry plus the
     *  sheet's curation (one-tap: the bare entry). [sendWordCard] turns it
     *  into rows once ([WordCardDefinition.glossary]) and draws them with
     *  [classStyler] for the default model and [inlineStyler] for the
     *  structured path. */
    val definition: WordCardDefinition,
    /** The card's example sentences in the order it shows them: the word's
     *  own sentence first where it came with one
     *  ([WordCardExamples.wordCardSentence]), then the sheet's "More
     *  examples" list as curated (one-tap has no such list). Data, as
     *  [definition] is: [sendWordCard] draws the three places they go
     *  ([WordCardExamples]), the default model's Examples field under its
     *  localized header, the same block after the panel of the structured
     *  path's DEFINITION source, and the headerless rows of its
     *  EXAMPLE_SENTENCES source. Required (not defaulted) so every
     *  construction site says what it sends. */
    val examples: List<CardExample>,
)

/**
 * Sentence-card send pipeline. Synthesizes sentence + per-target-word
 * audio, dispatches the card, and cleans up temp WAVs in a finally.
 * The dispatcher's resolved-model UX (NeedsMapping) propagates back
 * via [AnkiSendResult] for the caller to handle.
 */
suspend fun Context.sendSentenceCard(
    raw: SentenceSendInput,
    /** The app and deck read at the Save tap (or the hold), kept to the
     *  insert: nothing below reads either again. */
    deck: AnkiDeckTarget,
    /** Consent hook for an over-budget card (see
     *  [Context.dispatchSendToAnki]): the review sheets pass an
     *  [awaitOversizeConsent] alert; one-tap callers leave it null and
     *  auto-consent to the simplified card. */
    oversizePrompt: (suspend () -> Boolean)? = null,
    /** Consent hook for a typed note the card type cannot hold (see
     *  [Context.dispatchSendToAnki]): the review sheets pass an
     *  [awaitNotesDropConsent] alert; one-tap callers, which never carry a
     *  note, leave it null. */
    notesPrompt: (suspend () -> Boolean)? = null,
): AnkiSendResult {
    val ctx = this
    // Everything that makes a file sits INSIDE one cleanup scope: the
    // screenshot pin, the audio synthesis, the annotation fetch and the
    // dispatch are all suspend points that can throw or be cancelled (a
    // sheet's send dies with its view), and the finally below releases the
    // pin and deletes ephemeral audio on EVERY path once they exist.
    var pinnedScreenshotPath: String? = null
    var sentenceResolved: ResolvedAudio? = null
    var wordResolved: Map<String, ResolvedAudio> = emptyMap()
    var audioFile: File? = null
    var wordAudioFiles: Map<String, File> = emptyMap()
    var hidden: Set<String> = emptySet()
    var input: SentenceSendInput = raw
    val result = try {
        // The freeze comes first, ahead of the hidden-word load, the send's
        // first suspension: the capture surfaces overwrite fixed cache
        // filenames (a one-tap send carries one), and the seconds spent on
        // audio + binder are exactly when a rapid re-capture would swap the
        // frame under the upload. The card must attach what the user was
        // looking at when they sent it. The pin is where the card's crop
        // becomes a file; null with a crop that could not be written.
        pinnedScreenshotPath = AnkiScreenshotPin.pinForSend(ctx, raw.screenshot)
        // Hidden words never reach a sentence card unless highlighted. This is
        // the ONE place every sentence send passes through (review sheet,
        // workspace editor page, the word card's sentence tab, one-tap), so the
        // filter lives here and nowhere else: the sheets hand over ALL their
        // words, including the minimized ones. A highlighted target is exempt —
        // the user is making a card FOR it — and is un-hidden below once the
        // send lands. Above the audio synthesis so no TTS is paid for a word
        // that is about to be dropped, and above toCardData so the card front's
        // tooltips and highlights (derived from the word list) drop too.
        hidden = HiddenWordsStore.loaded(ctx, raw.sourceLangId)
        input = raw.withoutHidden(hidden)
        // Sentence audio: multi-source resolution, Commons-first → TTS floor with
        // the user's saved voice. Every caller — sheet and one-tap — goes through
        // the registry; the TTS floor speaks SpokenText's kana pronunciation, so
        // compound readings (初夏 → はつか) aren't re-guessed by the engine, and
        // reads the card's own word the way the card's furigana below does.
        sentenceResolved = if (input.includeSentenceAudio) {
            AudioSelections.toFile(
                ctx, input.sentenceSelection,
                AudioRequest.sentence(input.original, input.sourceLangId, input.readingOverride),
            )
        } else null
        audioFile = sentenceResolved?.file
        // Per-target-word audio. Words whose synth/fetch returns null are skipped —
        // the rest of the card still lands. Keyed by the same WordEntry.word the
        // media files are stored under.
        val readingByWord = input.words.associate { it.word to it.reading }
        wordResolved = buildMap {
            for (word in input.targetWordAudioWords) {
                val resolved = AudioSelections.toFile(
                    ctx, input.wordSelections[word] ?: AudioSelection.Auto,
                    AudioRequest.word(word, readingByWord[word]?.ifBlank { null }, input.sourceLangId),
                )
                if (resolved != null) put(word, resolved)
            }
        }
        wordAudioFiles = wordResolved.mapValues { it.value.file }
        // CC attribution for Commons clips, kept separate per audio field so the
        // credit travels even when the card type maps only one of the audio fields.
        // The legacy single-field back uses the aggregate.
        val sentenceCredit: String? =
            sentenceResolved?.attribution?.let { Attribution.creditBlock(listOf(it)) }
        val wordCredit: String? = wordResolved.values.mapNotNull { it.attribution }
            .takeIf { it.isNotEmpty() }?.let { Attribution.creditBlock(it) }
        val audioCredit: String? = run {
            val all = listOfNotNull(sentenceResolved?.attribution) +
                wordResolved.values.mapNotNull { it.attribution }
            if (all.isEmpty()) null else Attribution.creditBlock(all)
        }
        val cardData = input.toCardData()
        // ONE analysis for the card: reuse the cached annotation when it
        // still matches the (possibly edited) sentence text, else
        // re-annotate the final text. snapshotFor only returns
        // import-generation-CURRENT annotations, so a Yomitan install
        // mid-session can never leak pre-import readings onto a card. The
        // renderers draw this annotation — card furigana, highlights, and
        // wrappers must describe the text actually being sent, and must
        // match what the result screen displayed and TTS spoke. The one
        // exception is the card's own word where the analysis chose another
        // there: the card reads that stretch as its word ([readingOverride]),
        // as its sentence audio above does.
        val engine by lazy { SourceLanguageEngines.get(ctx.applicationContext, cardData.sourceLangId) }
        val analysis = LastSentenceCache.snapshotFor(cardData.source)?.annotation
            ?.takeIf { it.text == cardData.source }
            ?: engine.annotate(cardData.source)
        val annotation = input.readingOverride?.let { engine.withReading(analysis, it) } ?: analysis
        // Styled payload for the words table: fetched ONCE here so both
        // the sheet path and one-tap (which funnel through this function)
        // render imported senses as real structure on the card, with each
        // dictionary's CSS scoped inline (Tier 2). Null (flat dicts,
        // styling off) = today's flat rows.
        val styledPayload = fetchStyledForSenses(
            ctx.applicationContext,
            cardData.sourceLangId.yomitanConsumingLang(),
            cardData.words.flatMap { it.senses },
        )
        val structuredGlossaries = styledPayload?.structured.orEmpty()
        val cardDictStyles = styledPayload?.dictStyles.orEmpty()
        // Each imported dictionary's own title, the value a definition's
        // data-dictionary carries on the card. Read apart from the styled
        // payload: a flat definition is tagged too, in Yomitan's markup.
        val dictTitles = fetchDictionaryTitles(
            ctx.applicationContext,
            cardData.sourceLangId.yomitanConsumingLang(),
            cardData.words.flatMap { w -> w.senses.mapNotNull { it.dictId } },
        )
        // Simplified tier: re-flatten each sense's retained glossary to
        // spaced plain text instead of dropping down to the sense's STORED
        // flat text — that string was flattened at import time, possibly
        // before TermGlossary's junction-spacing rule, and glues sibling
        // tag chips together ("nounsuruintransitiveno-adj"). Encoded as a
        // bare-strings glossary array so the structured render path emits
        // tiny text-only markup; dictStyles stays empty, so no CSS.
        // Senses whose JSON fails to re-flatten drop out of the map and
        // keep the stored flat text. Lazy: only an over-budget send
        // (probe's simplified pass, on Dispatchers.Default) computes it.
        val simplifiedGlossaries: Map<Long, String> by lazy {
            buildMap {
                for (w in cardData.words) for (s in w.senses) {
                    val rowid = s.scRowid ?: continue
                    val json = structuredGlossaries[rowid] ?: continue
                    simplifiedGlossaryJson(json, w.word, w.reading, cardData.sourceLangId)
                        ?.let { put(rowid, it) }
                }
            }
        }
        ctx.dispatchSendToAnki(
            deck = deck,
            mode = CardMode.SENTENCE,
            screenshotPath = pinnedScreenshotPath,
            screenshotRequested = input.screenshot != null,
            audioPath = audioFile?.absolutePath,
            wordAudioPaths = wordAudioFiles.mapValues { it.value.absolutePath },
            oversizePrompt = oversizePrompt,
            hasNotes = input.notes.isNotBlank(),
            notesPrompt = notesPrompt,
            // `simplified` (the dispatcher's over-budget fallback) drops the
            // structured glossaries and their per-dictionary CSS from both
            // shapes — the words table / definition body degrade to the
            // flat sense text, which is what blows the binder budget on
            // function-word-dense sentences (dozens of styled senses per
            // word plus a ~100K-char stylesheet).
            ptNote = { imageFilename, audioFilename, wordAudioFilenames, simplified, dictImages ->
                PtNoteBuilder.forSentence(
                    cardData = cardData,
                    annotation = annotation,
                    imageFilename = imageFilename,
                    audioFilename = audioFilename,
                    wordAudioFilenames = wordAudioFilenames,
                    // Aggregate credit (sentence + per-word) — the default
                    // model has one AudioCredit field.
                    audioCredit = audioCredit,
                    wordsSectionHeader = ctx.getString(R.string.card_words_in_sentence),
                    commonLabel = ctx.getString(R.string.word_detail_common),
                    localizePos = ctx::localizePos,
                    renderMisc = ctx::renderMiscText,
                    structuredGlossaries =
                        if (simplified) simplifiedGlossaries else structuredGlossaries,
                    dictStyles = if (simplified) emptyMap() else cardDictStyles,
                    dictTitles = dictTitles,
                    dictImages = dictImages,
                )
            },
            structured = { imageFilename, audioFilename, wordAudioFilenames, simplified, dictImages ->
                AnkiCardOutputBuilder.forSentence(
                    cardData = cardData,
                    annotation = annotation,
                    imageFilename = imageFilename,
                    examplesHtml = input.examplesHtml,
                    audioFilename = audioFilename,
                    wordAudioFilenames = wordAudioFilenames,
                    sentenceAudioCredit = sentenceCredit,
                    wordAudioCredit = wordCredit,
                    commonLabel = ctx.getString(R.string.word_detail_common),
                    localizePos = ctx::localizePos,
                    renderMisc = ctx::renderMiscText,
                    definitionsHeader = ctx.getString(R.string.anki_group_definitions),
                    structuredGlossaries =
                        if (simplified) simplifiedGlossaries else structuredGlossaries,
                    dictStyles = if (simplified) emptyMap() else cardDictStyles,
                    dictTitles = dictTitles,
                    dictImages = dictImages,
                )
            },
            dictImageBytes = dictImageReader(ctx, cardData.sourceLangId),
        )
    } finally {
        // Only delete ephemeral TTS temp files; cached Commons clips stay in
        // the audio cache for reuse.
        if (sentenceResolved?.ephemeral != false) audioFile?.delete()
        wordResolved.values.forEach { if (it.ephemeral) it.file.delete() }
        // The upload (or its failure) is behind us — the pin's job is done.
        AnkiScreenshotPin.release(ctx, pinnedScreenshotPath)
    }
    // The dispatcher only knows about UPLOAD failures (audioPath was
    // non-null but addMediaFromFile dropped it). Resolution failures
    // (AudioSelections.toFile returned null — synth error, dead pick,
    // blown budget) never reach it because we pass null audioPath in
    // that case. Fold them in here so callers can read a single
    // "audio requested but missing" flag. A crop the pin could not write
    // is the image's local failure, and it DOES reach the dispatcher
    // (screenshotRequested), whose verdict carries the picture-field gate.
    // A highlighted word rode onto the card on purpose: it is not a hidden
    // word any more. Only on a landed send — never when an editor opens, so
    // cancelling one leaves the store alone. A failed un-hide is logged by
    // the store; the card is already in Anki either way.
    if (result is AnkiSendResult.Success) {
        for (word in raw.selectedWords) {
            if (word in hidden) HiddenWordsStore.unhideForCard(ctx, raw.sourceLangId, word)
        }
    }
    return result.foldInLocalAudioMisses(
        sentenceMissing = input.includeSentenceAudio && audioFile == null,
        wordAudioMissing = input.targetWordAudioWords.isNotEmpty() &&
            wordAudioFiles.size < input.targetWordAudioWords.size,
        voiceFellBack = sentenceResolved?.fellBack == true || wordResolved.values.any { it.fellBack },
    )
}

private const val WORD_SEND_TAG = "AnkiWordSend"

/**
 * Word-card send pipeline. Renders the Definition field from
 * [WordSendInput.definition] (structured-glossary fetch included),
 * synthesizes word audio, dispatches the card, and cleans up the temp WAV
 * in a finally.
 */
suspend fun Context.sendWordCard(
    input: WordSendInput,
    /** See [Context.sendSentenceCard]. */
    deck: AnkiDeckTarget,
    /** Consent hook for an over-budget card — see [Context.sendSentenceCard]. */
    oversizePrompt: (suspend () -> Boolean)? = null,
    /** Consent hook for a typed note the card type cannot hold — see
     *  [Context.sendSentenceCard]. */
    notesPrompt: (suspend () -> Boolean)? = null,
): AnkiSendResult {
    val ctx = this
    // One cleanup scope for everything that makes a file; the pin first —
    // see sendSentenceCard.
    var pinnedScreenshotPath: String? = null
    var wordResolved: ResolvedAudio? = null
    var audioFile: File? = null
    val result = try {
        pinnedScreenshotPath = AnkiScreenshotPin.pinForSend(ctx, input.screenshot)
        // Headword audio: multi-source resolution (Commons-first → TTS floor with
        // the user's saved voice), same registry walk for sheet and one-tap.
        wordResolved = if (input.includeWordAudio) {
            AudioSelections.toFile(
                ctx, input.wordSelection,
                AudioRequest.word(input.word, input.reading.ifBlank { null }, input.sourceLangId),
            )
        } else null
        audioFile = wordResolved?.file
        // CC credit for a Commons clip, co-located with the word audio field so the
        // attribution travels with redistributed cards. Null for plain TTS audio.
        val audioCredit: String? =
            wordResolved?.attribution?.let { Attribution.creditBlock(listOf(it)) }
        // The Definition field renders HERE, for every caller: structured
        // glossaries for the entry's imported groups (null = flat text
        // throughout) and their dictionaries' titles, then every layout
        // from the one set of rows ([WordCardDefinition.glossary]).
        val definition = input.definition
        val styled = fetchYomitanStyledData(
            ctx.applicationContext,
            input.sourceLangId.yomitanConsumingLang(),
            definition.importedGroups,
        )
        val dictTitles = fetchDictionaryTitles(
            ctx.applicationContext,
            input.sourceLangId.yomitanConsumingLang(),
            definition.importedGroups.map { it.dictId },
        )
        Log.i(
            WORD_SEND_TAG,
            "word card: groups=${definition.importedGroups.size} " +
                "styled=${styled?.structured?.size ?: 0}",
        )
        val definitionsHeader = ctx.getString(R.string.anki_group_definitions)
        val examplesHeader = ctx.getString(R.string.word_detail_more_examples)
        val renderMisc: (List<String>) -> String? = ctx::renderMiscText
        // Two fidelity tiers: the dispatcher's size probe may ask for the
        // full build and (only when over budget) the simplified one, then
        // the final build asks again. The simplified tier re-flattens each
        // retained glossary to spaced plain text (see the sentence
        // pipeline's simplifiedGlossaries comment: the stored flat text
        // glues sibling tag chips) and ships no dictionary CSS; when
        // nothing re-flattens, the null payload falls back to the stored
        // flat sense text. That payload is made once; the rows are made
        // for each build ([glossaryFor]).
        val simplifiedStyled: YomitanStyledData? by lazy {
            styled?.let { s ->
                val flat = buildMap {
                    for ((rowid, json) in s.structured) {
                        simplifiedGlossaryJson(json, input.word, input.reading, input.sourceLangId)
                            ?.let { put(rowid, it) }
                    }
                }
                if (flat.isEmpty()) null
                else YomitanStyledData(
                    structured = flat,
                    dictStyles = emptyMap(),
                )
            }
        }
        // Part-of-speech labels as the app shows them, the labels the
        // sentence card's words table carries.
        val localizePos: (List<String>) -> String = ctx::localizePos
        // The rows of one build. Never kept from one build to the next:
        // they hold the names their dictionary images are drawn under,
        // which are stand-ins in the probe and the Anki app's own in the
        // card that is sent.
        fun glossaryFor(simplified: Boolean, dictImages: CardDictImages): CardGlossary =
            definition.glossary(
                if (simplified) simplifiedStyled else styled,
                dictTitles, localizePos, renderMisc, dictImages,
            )
        ctx.dispatchSendToAnki(
            deck = deck,
            mode = CardMode.WORD,
            screenshotPath = pinnedScreenshotPath,
            screenshotRequested = input.screenshot != null,
            audioPath = audioFile?.absolutePath,
            oversizePrompt = oversizePrompt,
            hasNotes = input.notes.isNotBlank(),
            notesPrompt = notesPrompt,
            ptNote = { imageFilename, audioFilename, _, simplified, dictImages ->
                // Word cards have no per-target-word audio — drop the
                // third arg.
                PtNoteBuilder.forWord(
                    word = input.word,
                    reading = input.reading,
                    pos = input.pos,
                    definitionHtml = glossaryFor(simplified, dictImages)
                        .panelHtml(classStyler, definitionsHeader),
                    examplesHtml = WordCardExamples.blockHtml(input.examples, classStyler, examplesHeader),
                    freqScore = input.freqScore,
                    pitch = input.pitch,
                    frequencies = input.frequencies,
                    imageFilename = imageFilename,
                    audioFilename = audioFilename,
                    audioCredit = audioCredit,
                    notes = input.notes,
                )
            },
            structured = { imageFilename, audioFilename, _, simplified, dictImages ->
                val glossary = glossaryFor(simplified, dictImages)
                AnkiCardOutputBuilder.forWord(
                    word = input.word,
                    reading = input.reading,
                    pos = input.pos,
                    // The "More examples" block rides after OUR panel only:
                    // the Yomitan-format sources are dictionaries alone.
                    definitionHtml = glossary.panelHtml(inlineStyler, definitionsHeader) +
                        WordCardExamples.blockHtml(input.examples, inlineStyler, examplesHeader),
                    freqScore = input.freqScore,
                    pitch = input.pitch,
                    frequencies = input.frequencies,
                    imageFilename = imageFilename,
                    examplesHtml = WordCardExamples.rowsHtml(input.examples, inlineStyler),
                    sourceLangId = input.sourceLangId,
                    audioFilename = audioFilename,
                    audioCredit = audioCredit,
                    glossaryHtml = glossary.yomitanHtml(primaryOnly = false),
                    glossaryPrimaryHtml = glossary.yomitanHtml(primaryOnly = true),
                    notes = input.notes,
                )
            },
            dictImageBytes = dictImageReader(ctx, input.sourceLangId),
        )
    } finally {
        // Only delete an ephemeral TTS temp file; a cached Commons clip stays
        // in the audio cache for reuse.
        if (wordResolved?.ephemeral != false) audioFile?.delete()
        AnkiScreenshotPin.release(ctx, pinnedScreenshotPath)
    }
    // A word card landed for this word: not a hidden word any more (see the
    // sentence funnel's note; same rule, same commit point).
    if (result is AnkiSendResult.Success) {
        HiddenWordsStore.unhideForCard(ctx, input.sourceLangId, input.word)
    }
    return result.foldInLocalAudioMisses(
        sentenceMissing = input.includeWordAudio && audioFile == null,
        wordAudioMissing = false,
        voiceFellBack = wordResolved?.fellBack == true,
    )
}

/**
 * A card's reader of its dictionary images ([Context.dispatchSendToAnki]):
 * an image's bytes out of the imported dictionaries of [sourceLangId], as
 * the app's own definitions page is served them.
 */
private fun dictImageReader(ctx: Context, sourceLangId: SourceLangId): suspend (DictImage) -> ByteArray? {
    val app = ctx.applicationContext
    val language = sourceLangId.yomitanConsumingLang()
    return { YomitanDataStore.mediaBlob(app, language, it.dictId, it.path) }
}

/**
 * Rebuilds one sense's retained glossary JSON as a bare-strings glossary
 * array carrying today's flatten of the same content — the simplified
 * tier's replacement for the sense's STORED flat text, which was
 * flattened at import time (possibly before [TermGlossary]'s junction
 * spacing) and fuses sibling tag chips ("nounsuruintransitiveno-adj").
 * Routing the text back through the structured-glossary plumbing (rather
 * than a new flat-text override channel) keeps the builders untouched:
 * [YomitanContentHtml.glossaryHtml] renders a bare string as escaped
 * text in a plain wrapper, and with dictStyles empty no CSS rides along.
 *
 * JA parity: import strips monolingual headword echoes
 * ([TermGlossary.stripHeadwordEcho], JA-gated in resolveTermDefs), so the
 * re-flatten does too — otherwise a simplified JA card would regrow the
 * 「ねこ【猫】」 line its stored text lost. Null (unparseable JSON, or
 * nothing left) means the caller keeps the stored flat text.
 */
internal fun simplifiedGlossaryJson(
    glossaryJson: String,
    term: String,
    reading: String,
    sourceLangId: SourceLangId,
): String? {
    val lines = TermGlossary.flattenRetainedGlossary(glossaryJson) ?: return null
    val resolved = if (sourceLangId == SourceLangId.JA) {
        lines.mapNotNull { TermGlossary.stripHeadwordEcho(it, term, reading) }
    } else {
        lines
    }
    if (resolved.isEmpty()) return null
    return JsonArray().apply { resolved.forEach(::add) }.toString()
}

/**
 * Merges local synthesis failures into the dispatcher's
 * [AnkiSendResult.Success.audioDropped] / [wordAudioDropped] flags so
 * callers see a unified "requested-but-missing" signal regardless of
 * whether synth or upload failed. Non-Success results pass through. The
 * image has no local fold: its one local failure (a crop the pin could not
 * write) goes to the dispatcher as a request with no file, where the
 * picture-field gate applies ([imageDroppedVerdict]).
 *
 * [voiceFellBack] rides the same fold: it too is known only here, where
 * the audio was resolved ([com.playtranslate.audio.ResolvedAudio.fellBack]).
 */
internal fun AnkiSendResult.foldInLocalAudioMisses(
    sentenceMissing: Boolean,
    wordAudioMissing: Boolean,
    voiceFellBack: Boolean,
): AnkiSendResult = when (this) {
    is AnkiSendResult.Success -> copy(
        audioDropped = audioDropped || sentenceMissing,
        wordAudioDropped = wordAudioDropped || wordAudioMissing,
        voiceFellBack = voiceFellBack,
    )
    else -> this
}

/**
 * Fragment-flavored wrapper that delegates to [Context.sendSentenceCard]
 * and opens the field-mapping dialog when the dispatcher returns
 * [AnkiSendResult.NeedsMapping]. Sheet callers use this so a user
 * with an unmapped custom card type can still configure it without
 * leaving the review sheet.
 *
 * Overlay-context callers (PR 2's paths C and D) keep calling the
 * Context version directly and handle [NeedsMapping] their own way
 * (re-launching the review activity so the sheet's dialog is
 * reachable).
 */
suspend fun Fragment.sendSentenceCard(
    input: SentenceSendInput,
    deck: AnkiDeckTarget,
    oversizePrompt: (suspend () -> Boolean)? = null,
    notesPrompt: (suspend () -> Boolean)? = null,
): AnkiSendResult {
    val result = requireContext().sendSentenceCard(input, deck, oversizePrompt, notesPrompt)
    if (result is AnkiSendResult.NeedsMapping) {
        showAnkiCardTypeMappingDialog(result.model, CardMode.SENTENCE) { _, _ -> }
    }
    return result
}

/**
 * Fragment-flavored wrapper around [Context.sendWordCard] — see
 * [Fragment.sendSentenceCard] for rationale.
 */
suspend fun Fragment.sendWordCard(
    input: WordSendInput,
    deck: AnkiDeckTarget,
    oversizePrompt: (suspend () -> Boolean)? = null,
    notesPrompt: (suspend () -> Boolean)? = null,
): AnkiSendResult {
    val result = requireContext().sendWordCard(input, deck, oversizePrompt, notesPrompt)
    if (result is AnkiSendResult.NeedsMapping) {
        showAnkiCardTypeMappingDialog(result.model, CardMode.WORD) { _, _ -> }
    }
    return result
}

/** The input with every word in [hidden] — except the highlighted targets in
 *  [SentenceSendInput.selectedWords], which are the card's point — removed
 *  from the word list, the word-audio set and the per-word audio selections.
 *  Identity (the same instance) when nothing is dropped. Pure, so the
 *  funnel's one rule is pinned by a plain JVM test. */
internal fun SentenceSendInput.withoutHidden(hidden: Set<String>): SentenceSendInput {
    if (hidden.isEmpty()) return this
    val drop = hidden - selectedWords
    if (drop.isEmpty()) return this
    val touches = words.any { it.word in drop } ||
        targetWordAudioWords.any { it in drop } || wordSelections.keys.any { it in drop }
    if (!touches) return this
    return copy(
        words = words.filterNot { it.word in drop },
        targetWordAudioWords = targetWordAudioWords - drop,
        wordSelections = wordSelections.filterKeys { it !in drop },
    )
}

/**
 * A review sheet's card as the pipeline's input: the ONE place the sheet's
 * state is copied into a send, for all three hosts of the sentence editor
 * (the review sheet, the word sheet's sentence tab, the workspace page), so
 * a field the sheet gains (the user's note was the last) is carried by
 * every host or by none. [includeSentenceAudio] is the sheet's audio toggle,
 * which lives outside the card data; [examplesHtml] is the word sheet's
 * Tatoeba block, which only its sentence tab has.
 */
internal fun SentenceAnkiContentView.CardData.toSendInput(
    includeSentenceAudio: Boolean,
    examplesHtml: String = "",
): SentenceSendInput = SentenceSendInput(
    original = source,
    translation = target,
    words = words,
    selectedWords = selectedWords,
    sourceLangId = sourceLangId,
    screenshot = screenshot,
    includeSentenceAudio = includeSentenceAudio,
    notes = notes,
    targetWordAudioWords = targetWordAudioWords,
    sentenceSelection = sentenceSelection,
    wordSelections = wordSelections,
    examplesHtml = examplesHtml,
    readingOverride = readingOverride,
)

/** Reconstitutes a [SentenceAnkiContentView.CardData] from the pipeline
 *  input for the two note builders ([PtNoteBuilder.forSentence],
 *  [AnkiCardOutputBuilder.forSentence]), which take that type. It carries
 *  what a builder DRAWS, the user's note included; the audio selections
 *  and the reading override are the pipeline's own and stay behind. */
internal fun SentenceSendInput.toCardData(): SentenceAnkiContentView.CardData =
    SentenceAnkiContentView.CardData(
        source = original,
        target = translation,
        words = words,
        selectedWords = selectedWords,
        screenshot = screenshot,
        sourceLangId = sourceLangId,
        targetWordAudioWords = targetWordAudioWords,
        notes = notes,
    )
