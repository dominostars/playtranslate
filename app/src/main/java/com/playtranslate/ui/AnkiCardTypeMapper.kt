package com.playtranslate.ui

import android.util.Log
import com.playtranslate.AnkiManager
import java.util.Locale

private const val TAG = "CardTypeMapper"

/**
 * Maps a freshly-picked AnkiDroid note type to a starter field-mapping
 * for known templates (Lapis, JPMN, Anki Basic). Detection is
 * intentionally conservative — name first, field-schema fingerprint
 * second — and unknown templates return empty so the user wires them up
 * explicitly via [AnkiFieldMappingDialog]. Pure logic, no Android imports
 * beyond [AnkiManager.ModelInfo].
 */
object AnkiCardTypeMapper {

    /**
     * Lapis (donkuri/lapis). Per the canonical README, Lapis uses an
     * Expression/MainDefinition/Glossary schema (NOT Word/Glossary like
     * older docs sometimes claim). `ExpressionAudio` / `SentenceAudio`
     * carry PT-synthesized TTS.
     *
     * Lapis is a note type made for Yomitan: its card script and its CSS
     * read Yomitan's own markup (`.yomitan-glossary`,
     * `li[data-dictionary="<title>"]`). So its two definition fields take
     * the Yomitan-format sources, split the way its README maps them:
     * `MainDefinition` is one dictionary (GLOSSARY_PRIMARY, the first in
     * the user's order that has the word) and `Glossary` is all of them
     * (GLOSSARY); Lapis pages between the two and hides the main
     * dictionary on the second page. Our own panel (DEFINITION) in either
     * field gives it nothing to read (checked 2026-11-11 against its back
     * script).
     *
     * `MiscInfo` takes the user's typed note (2026-11-11): Lapis has no
     * notes field, shows MiscInfo in its collapsed "Misc. info" block, and
     * we fill it with nothing else.
     *
     * Flag wiring: `IsWordAndSentenceCard` fires for PT word sends
     * (the closest Lapis variant — word on front, sentence below as
     * hint, matching PT's word-flow data shape). `IsSentenceCard`
     * fires for PT sentence sends. Lapis recommends "only one
     * selector at a time", which the mode-aware sources guarantee:
     * exactly one of the two flag fields is non-empty per send.
     */
    private val LAPIS_DEFAULTS: Map<String, ContentSource> = mapOf(
        // Lapis splits both Expression and Sentence into plain +
        // furigana variants. `Expression` and `Sentence` are rendered
        // raw via `{{Expression}}` / `{{kanji:Sentence}}` (the latter
        // strips brackets but plain works too); the `*Furigana` fields
        // are rendered with `{{furigana:}}` and need the bracketed
        // payload to produce ruby.
        "Expression"            to ContentSource.EXPRESSION,
        "ExpressionFurigana"    to ContentSource.EXPRESSION_FURIGANA,
        "ExpressionReading"     to ContentSource.READING,
        "MainDefinition"        to ContentSource.GLOSSARY_PRIMARY,
        "Glossary"              to ContentSource.GLOSSARY,
        "MiscInfo"              to ContentSource.NOTES,
        "Sentence"              to ContentSource.SENTENCE,
        "SentenceFurigana"      to ContentSource.SENTENCE_FURIGANA,
        "Picture"               to ContentSource.PICTURE,
        "ExpressionAudio"       to ContentSource.WORD_AUDIO,
        "SentenceAudio"         to ContentSource.SENTENCE_AUDIO,
        // `Frequency` holds the per-dictionary value list (+ ★ rating)
        // rendered as a <ul>, not the bare stars — Lapis's card JS turns this
        // into the frequency list. `PitchPosition` takes the comma-separated
        // downsteps (the card draws the graph from them); `FreqSort` is the
        // numeric harmonic-mean sort key.
        "Frequency"             to ContentSource.FREQUENCY_VALUES,
        "PitchPosition"         to ContentSource.PITCH_POSITION,
        "FreqSort"              to ContentSource.FREQUENCY_HARMONIC,
        "IsWordAndSentenceCard" to ContentSource.VOCABULARY_CARD_FLAG,
        "IsSentenceCard"        to ContentSource.SENTENCE_CARD_FLAG,
    )

    /**
     * JPMN — jp-mining-note (Aquafina-water-bottle). Per the actual
     * apkg's template references, JPMN has THREE word fields and TWO
     * sentence fields with distinct semantics:
     *
     *  - `Word`                = plain kanji form (e.g. `偽者`),
     *                            rendered raw via `{{Word}}` and
     *                            `{{text:Word}}`
     *  - `WordReading`         = bracketed furigana form
     *                            (e.g. `偽者[にせもの]`), rendered via
     *                            `{{furigana:WordReading}}` on the back
     *  - `WordReadingHiragana` = pure hiragana (e.g. `にせもの`), used
     *                            for sorting and the kana-only display
     *
     *  - `Sentence`        = plain text with `<b>` highlight
     *                        (e.g. `…<b>偽者</b>だな！`), rendered raw
     *                        via `{{Sentence}}` on every card type
     *  - `SentenceReading` = bracketed furigana form with `<b>`
     *                        (e.g. `…<b> 偽者[にせもの]</b>だな！`),
     *                        rendered via `{{furigana:SentenceReading}}`
     *
     * `WordAudio` / `SentenceAudio` carry PT-synthesized TTS.
     * `AdditionalNotes` takes the user's typed note.
     *
     * `PrimaryDefinition` stays on our panel: JPMN reads its OWN markup
     * (`li[data-details]`, `dict-group__*` from its Yomitan templates), not
     * Yomitan's default, so the Yomitan-format sources would give it no
     * more than the panel does.
     */
    private val JPMN_DEFAULTS: Map<String, ContentSource> = mapOf(
        "Word"                    to ContentSource.EXPRESSION,
        "WordReading"             to ContentSource.EXPRESSION_FURIGANA,
        "WordReadingHiragana"     to ContentSource.READING,
        "PrimaryDefinition"       to ContentSource.DEFINITION,
        "AdditionalNotes"         to ContentSource.NOTES,
        "Sentence"                to ContentSource.SENTENCE,
        "SentenceReading"         to ContentSource.SENTENCE_FURIGANA,
        "Picture"                 to ContentSource.PICTURE,
        "WordAudio"                to ContentSource.WORD_AUDIO,
        "SentenceAudio"            to ContentSource.SENTENCE_AUDIO,
        // Yomitan pitch/frequency. `PAOverride` (not `PAPositions`) carries the
        // raw comma-separated downsteps: it accepts a raw number list and wins
        // JPMN's pitch display priority, whereas `PAPositions` expects Yomitan
        // HTML and its raw fallback reads only the first digit (dropping a 2nd
        // accent). `FrequenciesStylized` needs JPMN's own frequencies__group
        // markup; `FrequencySort` is the raw numeric sort field. (`PAGraphs`
        // needs a rendered SVG → left unmapped; pitch still shows via PAOverride.)
        "PAOverride"              to ContentSource.PITCH_POSITION,
        "FrequenciesStylized"     to ContentSource.FREQUENCY_STYLIZED,
        "FrequencySort"           to ContentSource.FREQUENCY_HARMONIC,
        // JPMN's vocab variant is the no-flag default; we only fire the
        // sentence + targeted-sentence flags. IsTargetedSentenceCard
        // combines with IsSentenceCard per JPMN's compound-flag rules:
        // sentence sends with bolded words → "Targeted Sentence Card"
        // (sentence on front, bolded word is the test target).
        "IsSentenceCard"          to ContentSource.SENTENCE_CARD_FLAG,
        "IsTargetedSentenceCard"  to ContentSource.TARGETED_SENTENCE_CARD_FLAG,
    )

    /**
     * Migaku — the modern Migaku Browser Extension note type. Field
     * names use spaces (e.g. `Target Word`) — opposite of Lapis/JPMN.
     * Importantly, `Is Vocabulary Card` and `Is Audio Card` are STATE
     * FLAGS: any non-empty content flips Migaku's card rendering.
     * Those MUST stay NONE.
     *
     * `Word Audio` / `Sentence Audio` carry PT-synthesized TTS — a word
     * send fills the former, a sentence send the latter. `Example
     * Sentences` is filled on the word flow, from the sentence the word
     * came with and the Tatoeba pairs ([WordCardExamples]). `Images`
     * is a secondary media slot; we put screenshots in `Screenshot`,
     * the canonical PT-side equivalent.
     */
    private val MIGAKU_DEFAULTS: Map<String, ContentSource> = mapOf(
        // Migaku's `Sentence` and `Target Word` both render with
        // furigana — Migaku's support.html parses the bracket syntax
        // for ruby + the tap-popup. Both map to bracketed variants.
        "Sentence"           to ContentSource.SENTENCE_FURIGANA,
        "Translation"        to ContentSource.SENTENCE_TRANSLATION,
        "Target Word"        to ContentSource.EXPRESSION_FURIGANA,
        "Definitions"        to ContentSource.DEFINITION,
        "Screenshot"         to ContentSource.PICTURE,
        "Word Audio"         to ContentSource.WORD_AUDIO,
        "Sentence Audio"     to ContentSource.SENTENCE_AUDIO,
        // Migaku is the only template among the four we recognize with
        // a dedicated example-sentences slot. A word card fills it with
        // the sentence the word came with, then the Tatoeba pairs of
        // WordAnkiReviewSheet (which carries the word-lookup context); a
        // sentence card from that sheet with the pairs alone; empty
        // otherwise.
        "Example Sentences"  to ContentSource.EXAMPLE_SENTENCES,
        // Is Vocabulary Card fires "x" for word sends only (matches
        // Migaku's own addon: "x" toggles vocab variant; empty leaves
        // the default sentence-card layout). Is Audio Card stays
        // unmapped — it's a state flag, not a content slot; the audio
        // itself rides in Word Audio / Sentence Audio above.
        "Is Vocabulary Card" to ContentSource.VOCABULARY_CARD_FLAG,
    )

    /**
     * Every audio field PT auto-maps across the recognised mining
     * templates, as one field-name → source table. Derived from the
     * per-template defaults, so an audio slot added to [LAPIS_DEFAULTS],
     * [JPMN_DEFAULTS], or [MIGAKU_DEFAULTS] later is reflected here for
     * free.
     *
     * The field names are unambiguous across templates — each resolves
     * to a single audio source, with no name colliding on a different
     * source — so a name-keyed lookup needs no template re-detection.
     *
     * Consumed by [com.playtranslate.Prefs.migrateLegacyPrefs] to
     * back-fill mappings configured before v2.2.0: until
     * [ContentSource.WORD_AUDIO] / [ContentSource.SENTENCE_AUDIO]
     * existed, these fields had no source to map to and the field-
     * mapping dialog persisted them as [ContentSource.NONE].
     */
    val AUDIO_FIELD_DEFAULTS: Map<String, ContentSource> =
        (LAPIS_DEFAULTS + JPMN_DEFAULTS + MIGAKU_DEFAULTS).filterValues {
            it == ContentSource.WORD_AUDIO || it == ContentSource.SENTENCE_AUDIO
        }

    /**
     * Field-name → (old auto-default, new source) rewrites for the
     * pitch/frequency slots that became fillable with the Yomitan integration.
     * Consumed by [com.playtranslate.Prefs.migrateAnkiPitchFreqFieldMappings]
     * to back-fill mappings configured before those sources existed — the same
     * shape of fix as [AUDIO_FIELD_DEFAULTS], but each field's "old value"
     * differs.
     *
     * `PitchPosition`/`FreqSort` (Lapis) and `PAOverride`/`FrequencySort`/
     * `FrequenciesStylized` (JPMN) had NO source before, so the field-mapping
     * dialog persisted them as `NONE`. Lapis's `Frequency` was already
     * auto-mapped to the ★ stars ([ContentSource.FREQUENCY]) and upgrades to
     * the value list. The migration rewrites only a field still sitting at its
     * OLD auto-default; a deliberately different choice — including a
     * user-cleared `NONE` on `Frequency` — is left untouched.
     *
     * Field names are unique across the templates we recognise, so the
     * name-keyed rewrite needs no template re-detection (like
     * [AUDIO_FIELD_DEFAULTS]).
     */
    val PITCH_FREQ_FIELD_MIGRATION: List<Triple<String, ContentSource, ContentSource>> = listOf(
        // Lapis
        Triple("PitchPosition", ContentSource.NONE, ContentSource.PITCH_POSITION),
        Triple("FreqSort", ContentSource.NONE, ContentSource.FREQUENCY_HARMONIC),
        Triple("Frequency", ContentSource.FREQUENCY, ContentSource.FREQUENCY_VALUES),
        // JPMN
        Triple("PAOverride", ContentSource.NONE, ContentSource.PITCH_POSITION),
        Triple("FrequencySort", ContentSource.NONE, ContentSource.FREQUENCY_HARMONIC),
        Triple("FrequenciesStylized", ContentSource.NONE, ContentSource.FREQUENCY_STYLIZED),
    )

    /**
     * One saved mapping brought up to the Yomitan-format definition
     * sources and the Notes source (2026-11): what
     * [com.playtranslate.Prefs.migrateAnkiGlossaryNotesFieldMappings] applies
     * to every card type configured before they existed. Returns
     * [mapping] itself when nothing applies.
     *
     * A saved mapping is authoritative once it exists, so without this a
     * Lapis user keeps our panel in MainDefinition for good. Unlike the
     * audio and pitch back-fills, these field names are not distinctive on
     * their own ("Glossary" and "MiscInfo" are ordinary names for a field),
     * so each rewrite is gated on its template's fingerprint, the same
     * field pairs [defaultsForModel] recognises a renamed model by.
     *
     * Lapis's two definition fields move TOGETHER and only from the old
     * automatic state, `MainDefinition` on DEFINITION with `Glossary`
     * unmapped. Any other combination is the user's own arrangement and is
     * left: rewriting one field alone can leave a card with Yomitan's
     * markup on its first page and our panel as its second, worse than
     * either.
     *
     * The limit it shares with the earlier back-fills: a field the user
     * left on NONE on purpose cannot be told from one that was never
     * mappable, so a deliberately empty Lapis `Glossary`, `MiscInfo` or
     * JPMN `AdditionalNotes` is filled. They clear it again in the mapping
     * dialog.
     */
    fun withGlossaryAndNotesSources(
        mapping: Map<String, ContentSource>,
    ): Map<String, ContentSource> {
        val out = mapping.toMutableMap()
        if ("MainDefinition" in mapping && "Expression" in mapping) {
            if (mapping["MainDefinition"] == ContentSource.DEFINITION &&
                mapping["Glossary"] == ContentSource.NONE
            ) {
                out["MainDefinition"] = ContentSource.GLOSSARY_PRIMARY
                out["Glossary"] = ContentSource.GLOSSARY
            }
            if (mapping["MiscInfo"] == ContentSource.NONE) out["MiscInfo"] = ContentSource.NOTES
        }
        if ("PrimaryDefinition" in mapping && "Word" in mapping) {
            if (mapping["AdditionalNotes"] == ContentSource.NONE) out["AdditionalNotes"] = ContentSource.NOTES
        }
        return if (out == mapping) mapping else out
    }

    /**
     * Anki Basic-shape templates skip the per-field mapping system
     * entirely. Their schema is too simple to make a meaningful
     * mapping decision (Front = the question, Back = the answer),
     * and storing a mapping would force a mode commitment at picker
     * time — picking Basic in sentence mode and then toggling to
     * word mode would silently send Word/Definition into the
     * sentence-mode template. Instead, Basic sends are assembled at
     * dispatch time from the current mode via [assembleBasicNote].
     *
     * Trade-off: power users can't customise Basic mappings
     * (e.g. put `READING` on the Front of a Basic card). Anyone
     * who wants that customisation should pick a mining template or
     * a custom card type, both of which go through the normal
     * mapping flow.
     */
    fun isBasicShape(fieldNames: Collection<String>): Boolean {
        val fields = fieldNames.toSet()
        return fields == setOf("Front", "Back") ||
               fields == setOf("Front", "Back", "Picture")
    }

    /**
     * Returns starter defaults for a recognised template, or empty map
     * if [model] doesn't match a known shape (or is a Basic shape —
     * see [isBasicShape] / [assembleBasicNote] for why Basic skips
     * the mapping system). Detection layered:
     *
     * 1. Model name substring (case-insensitive) — catches renamed
     *    models whose schema may have drifted.
     * 2. Field-schema fingerprint — catches recognisable mining-note
     *    layouts even when the user renamed the model.
     * 3. Otherwise empty — the user wires it up manually.
     *
     * [mode] currently has no effect — mining-note templates have
     * mode-stable schemas (mode is carried via the card-type FLAG
     * fields at send time, not via different mappings). It's kept on
     * the signature for forward-compatibility with future
     * mode-aware mining defaults.
     */
    @Suppress("UNUSED_PARAMETER")
    fun defaultsForModel(
        model: AnkiManager.ModelInfo,
        mode: CardMode,
    ): Map<String, ContentSource> {
        val fields = model.fieldNames.toSet()
        val nameLower = model.name.lowercase(Locale.ROOT)
        Log.d(TAG, "defaultsForModel: name='${model.name}' " +
            "mode=$mode fieldCount=${model.fieldNames.size}")
        Log.d(TAG, "  fields=${model.fieldNames}")

        // Migaku (modern Browser Extension schema). Name match catches
        // the canonical "Migaku Japanese" model; the field fingerprint
        // `Is Vocabulary Card` is distinctive because (a) Lapis uses
        // `IsAudioCard` / `IsSentenceCard` *without* spaces, and (b) no
        // other mining template uses a "Vocabulary Card" state flag.
        // Checked first so a "Migaku JPMN" combo name routes via the
        // Migaku schema (whose field names are completely different).
        if ("migaku" in nameLower) {
            val out = MIGAKU_DEFAULTS.filterKeys { it in fields }
            Log.d(TAG, "  matched: Migaku (name); applied=$out")
            return out
        }
        if ("Is Vocabulary Card" in fields || "Is Audio Card" in fields) {
            val out = MIGAKU_DEFAULTS.filterKeys { it in fields }
            Log.d(TAG, "  matched: Migaku (state-flag fingerprint); applied=$out")
            return out
        }

        // Lapis: name OR characteristic field-set. `MainDefinition` is
        // unique to Lapis among the templates we know (JPMN uses
        // `PrimaryDefinition`), so its presence alongside `Expression`
        // is a strong fingerprint.
        if ("lapis" in nameLower) {
            val out = LAPIS_DEFAULTS.filterKeys { it in fields }
            Log.d(TAG, "  matched: Lapis (name); applied=$out")
            return out
        }
        if ("MainDefinition" in fields && "Expression" in fields) {
            val out = LAPIS_DEFAULTS.filterKeys { it in fields }
            Log.d(TAG, "  matched: Lapis (fingerprint); applied=$out")
            return out
        }

        // JPMN: name (Aquafina canonical "Japanese Mining Note" / common
        // "JPMN" abbreviation) OR characteristic field-set. JPMN uses
        // `Word`/`PrimaryDefinition` (NOT `Expression`/`MainDefinition`
        // — that's Lapis), so the fingerprint targets `PrimaryDefinition`
        // alongside `Word`.
        if ("japanese mining note" in nameLower || "jpmn" in nameLower) {
            val out = JPMN_DEFAULTS.filterKeys { it in fields }
            Log.d(TAG, "  matched: JPMN (name); applied=$out")
            return out
        }
        if ("PrimaryDefinition" in fields && "Word" in fields) {
            val out = JPMN_DEFAULTS.filterKeys { it in fields }
            Log.d(TAG, "  matched: JPMN (fingerprint); applied=$out")
            return out
        }

        // Anki Basic shape is handled outside the mapping system —
        // see isBasicShape / assembleBasicNote.
        if (isBasicShape(model.fieldNames)) {
            Log.d(TAG, "  matched: Basic shape — handled via assembleBasicNote, no mapping")
            return emptyMap()
        }

        Log.d(TAG, "  no template match — mapping will start blank")
        return emptyMap()
    }

    /**
     * Builds the field array for AnkiDroid. Walks [modelFieldNames] in
     * declaration order and writes [outputs].valueFor(mapping[fieldName] ?: NONE)
     * for each. The user's saved mapping is authoritative — no
     * heuristics, no collisions — with one scoped exception: the
     * first-field identity fallback.
     *
     * First-field fallback: Anki identifies a note by its FIRST field
     * (duplicate csum + browser row), so it must be non-empty on every
     * card. Migaku's schema puts `Sentence` first, and word-mode sends
     * have no sentence — the mapped source legitimately assembles to
     * "" and the send would die in the dispatcher's first-field guard.
     * When the first field's sentence-family value is empty, fall back
     * to the word: SENTENCE → expression (plain, for raw-rendered
     * fields), SENTENCE_FURIGANA → expressionFurigana (bracketed, for
     * furigana-filtered fields — Migaku's case). Scoped to index 0
     * ONLY: sentence-mapped fields elsewhere must stay empty on word
     * sends because custom templates hide their sentence sections
     * behind `{{#Sentence}}` conditionals.
     */
    fun assembleNote(
        modelFieldNames: List<String>,
        mapping: Map<String, ContentSource>,
        outputs: CardOutputs,
    ): List<String> = modelFieldNames.mapIndexed { index, fieldName ->
        val source = mapping[fieldName] ?: ContentSource.NONE
        var value = outputs.valueFor(source)
        if (index == 0 && value.isEmpty()) {
            val fallback = when (source) {
                ContentSource.SENTENCE          -> outputs.expression
                ContentSource.SENTENCE_FURIGANA -> outputs.expressionFurigana
                else                            -> ""
            }
            if (fallback.isNotEmpty()) {
                Log.d(TAG, "assembleNote: first-field fallback " +
                    "'$fieldName' <- $source was empty, using expression variant")
                value = fallback
            }
        }
        // Ground truth of every field handed to AnkiDroid: the field name,
        // the resolved ContentSource, and the value LENGTH only. Enough to
        // bisect a card-render bug into "what PT sent" vs "what the note
        // type's template did with it" — a wrong source mapped, or an empty
        // field — without writing user mining/study content (expressions,
        // sentences, definitions) to logcat. Log.d is NOT stripped from
        // release builds, so the literal value must never be logged here.
        Log.d(TAG, "assembleNote: '$fieldName' <- $source (${value.length} chars)")
        value
    }

    /**
     * Assembles a Basic-shape note (`Front` + `Back`, optional
     * `Picture`) directly from the current send mode. Bypasses the
     * per-field mapping system because Basic's two-field schema
     * doesn't carry enough state to disambiguate word from sentence
     * sends, and storing a mapping per model id would force a mode
     * commitment at picker time — see [isBasicShape] for the full
     * rationale.
     *
     * The user's typed note goes under the Back's content, after a blank
     * line. Basic is the one note type where a note shares a field: it has
     * two fields and no mapping, so there is nowhere else, and the
     * alternative is asking on every Basic card with a note
     * (2026-11-11; a mapped note type never mixes the note into a
     * definition field).
     */
    fun assembleBasicNote(
        modelFieldNames: List<String>,
        mode: CardMode,
        outputs: CardOutputs,
    ): List<String> = modelFieldNames.map { fieldName ->
        when (fieldName) {
            "Front" -> when (mode) {
                CardMode.WORD     -> outputs.expression
                CardMode.SENTENCE -> outputs.sentence
            }
            "Back" -> {
                val back = when (mode) {
                    CardMode.WORD     -> outputs.definition
                    CardMode.SENTENCE -> outputs.sentenceTranslation
                }
                when {
                    outputs.notes.isEmpty() -> back
                    back.isEmpty() -> outputs.notes
                    else -> back + "<br><br>" + outputs.notes
                }
            }
            "Picture" -> outputs.picture
            else -> ""
        }
    }
}
