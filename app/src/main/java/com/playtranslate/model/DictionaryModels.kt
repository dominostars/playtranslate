package com.playtranslate.model

import com.playtranslate.language.InflectionForm
import com.playtranslate.language.InflectionTag

/**
 * Generic bilingual-dictionary result model. Originally modelled after the
 * Jisho REST API (which is why the shape still looks like a search response),
 * but now produced locally from the on-device dictionary database — nothing
 * here is parsed from JSON, so the old Gson `@SerializedName` annotations
 * have been dropped.
 *
 * These types are intended to be language-agnostic: a [Headword] can be a
 * Japanese kanji form, a Chinese simplified surface, or a Latin lemma;
 * [Sense.targetDefinitions] holds the glosses in the user's chosen target
 * language (English today).
 */
data class DictionaryResponse(
    val entries: List<DictionaryEntry>,
    /** The conjugation chain between the looked-up word and the [entries]'
     *  dictionary form, dictionary form outward (食べませんでした: -ます,
     *  negative, -た). Set only by the JA pack's deinflection stage
     *  ([com.playtranslate.dictionary.DictionaryManager.lookup]), when the
     *  word itself missed and a candidate resolved; empty for a direct
     *  match, for an entry synthesized from an imported dictionary on a pack
     *  miss, and for every other language's dictionary. */
    val deinflection: List<InflectionTag> = emptyList(),
    /** The built-in dictionary's definitions are NOT shown for this word:
     *  an imported dictionary has it, and the user's TERMS settings leave
     *  the built-in one out (its row is switched off, or one-dictionary
     *  mode picked an imported dictionary;
     *  [com.playtranslate.yomitan.TermMerge.shown]). Set by
     *  [com.playtranslate.language.YomitanEnrichment.mergeImportedTerms],
     *  which also empties every entry's [DictionaryEntry.senses]. Carried,
     *  not re-derived from the empty senses, because the built-in
     *  dictionary has definitions that are not in [DictionaryEntry.senses]:
     *  the target-language pack's senses and a machine-translated headword
     *  come from [com.playtranslate.language.DefinitionResolver], which
     *  reads this and resolves neither. */
    val builtInWithheld: Boolean = false,
)

data class DictionaryEntry(
    val slug: String,
    /** The engine's pack `entry.id` row for entries built from a source pack
     *  (JMdict, Wiktionary, CC-CEDICT, where a merged entry carries its
     *  leading line's id); null for entries synthesized from imported
     *  Yomitan term dictionaries (YomitanEnrichment) — key EntryRef,
     *  hydration and alternative identity on this, never on [slug], which
     *  is display text. */
    val packId: Long? = null,
    val isCommon: Boolean?,
    val tags: List<String>,
    val jlpt: List<String>,
    val headwords: List<Headword>,
    val senses: List<Sense>,
    val freqScore: Int = 0,
    /** Definition groups from imported Yomitan term dictionaries, in the
     *  user's section order. Deliberately SEPARATE from [senses]: these are
     *  final display text (often monolingual) that must never enter the
     *  machine-translation tiers, the per-entry sense cap, or POS
     *  inference. Where [senses] are drawn among them is each group's
     *  [ImportedSenseGroup.belowBuiltIn]: the built-in dictionary has a row
     *  of its own in that order. */
    val importedSenses: List<ImportedSenseGroup> = emptyList(),
    /** Whether the entry's natural display is kana even though a kanji form
     *  exists — [kanaOnlyFrom] over the pack's senses, decided when the entry
     *  is BUILT and carried from then on. Carried rather than re-derived from
     *  [senses] because the senses do not survive to render time on every
     *  path: where the built-in dictionary's definitions are withheld
     *  ([DictionaryResponse.builtInWithheld]: its TERMS row switched off, or
     *  one-dictionary mode with an imported group winning) the merge strips
     *  them off the pack entry (YomitanEnrichment.mergeImportedTerms),
     *  and a derived check saw the empty list, answered false, and left the
     *  lens pill on 其れとも for それとも although the entry's only sense is
     *  uk (Thor, 2026-09-02). `copy` keeps it. Engines without the uk
     *  concept, and sense-less synthesized entries, leave the default. */
    val isKanaOnly: Boolean = false,
    /** Whether the entry is EXPRESSION-class (JMdict exp / phrase / proverb)
     *  rather than an ordinary word or compound — [expressionFrom] over the
     *  source dictionary's POS, decided when the entry is BUILT and carried
     *  from then on, for the same reason as [isKanaOnly]: a withheld
     *  built-in dictionary's senses are stripped off the pack entry
     *  (YomitanEnrichment.mergeImportedTerms), and a
     *  derived check saw the empty list, answered false, and withheld the
     *  member-word split from every fused expression carrying a particle or
     *  a one-character member — 秘密を漏らす showed one body instead of
     *  秘密 and 漏らす (Thor, 2026-09-07). `copy` keeps it. Sense-less
     *  synthesized entries leave the default, having no POS to judge. */
    val isExpression: Boolean = false,
    /** The Wiktionary pack's readings of the looked-up surface as a form of
     *  THIS entry: every `inflection` line whose surface is the key that
     *  matched on the alias tier (hablamos → hablar's first-person plural
     *  present and preterite lines), kaikki tags verbatim. Rendered through
     *  the language's paradigm as the conjugation line in place of the raw
     *  `[inflected]` marker, which is withheld when this is non-empty; the
     *  manager keeps the readings only when the paradigm labels them, so a
     *  form it has no words for keeps the marker. Empty for a lemma or stem
     *  match, for a pack built before the tables, for a language without a
     *  paradigm, and for every other engine. */
    val formReadings: List<InflectionForm> = emptyList(),
)

/** One imported term dictionary's definitions for a looked-up word.
 *  [source] is the group label (the dictionary's alias when set, else its
 *  title); [senses] are flattened plain-text definitions in the
 *  dictionary's own score order. */
data class ImportedSenseGroup(
    val source: String,
    val senses: List<ImportedSense>,
    /** Per-dictionary accent override (ARGB) for this group's title; null =
     *  the default muted header. */
    val accentColor: Int? = null,
    /** Owning dictionary's id — the styled renderer's key for scoping the
     *  dictionary's CSS to its own glossaries ([data-dictionary]) and resolving
     *  media paths. Empty on legacy/synthetic groups; the flat tier never
     *  reads it. */
    val dictId: String = "",
    /** Whether the user's TERMS order puts this dictionary BELOW the
     *  Built-in dictionary's row, so the group is drawn after the built-in
     *  dictionary's own senses and not before them. Set where the groups
     *  are ordered ([com.playtranslate.yomitan.TermMerge.merge]) and carried
     *  with the group from then on: THE one record of where the built-in
     *  block goes among a word's groups, read through [aroundBuiltIn]. A
     *  flag on the group, not an index beside the list, because a list that
     *  loses a group (a card's curation) would shift an index. In an ordered
     *  list every group above the row comes before every group below it. */
    val belowBuiltIn: Boolean = false,
)

/** A word's imported groups as the ones drawn above the built-in
 *  dictionary's senses and the ones drawn below them
 *  ([ImportedSenseGroup.belowBuiltIn]), each in the list's order. Every
 *  surface that draws both kinds of definition places them by this. */
fun List<ImportedSenseGroup>.aroundBuiltIn(): Pair<List<ImportedSenseGroup>, List<ImportedSenseGroup>> =
    partition { !it.belowBuiltIn }

/** One imported definition. [pos] is the entry's part-of-speech tags
 *  (resolved against the dictionary's tag bank, joined ", "), empty for
 *  dictionaries that don't tag — most monolingual conversions. */
data class ImportedSense(
    val definition: String,
    val pos: String = "",
    /** `term` table rowid when this sense's source entry retained a
     *  structured-content glossary (a `term_sc` row exists to fetch); null =
     *  flat text is all there is. Never serialized — these types stay
     *  in-process on [DictionaryEntry]. */
    val scRowid: Long? = null,
)

/**
 * One written/spoken variant of a dictionary entry. [written] is the visible
 * headword (kanji surface for JA, hanzi for ZH, lemma for Latin); [reading]
 * is the pronunciation hint (hiragana for JA, pinyin for ZH, null for most
 * others). Either field may be null: pure-kana Japanese entries have no
 * [written], and Latin entries generally have no [reading].
 *
 * [hasPriority] is true when the source dictionary marks this form with a
 * frequency-of-use tag. For JMdict this maps to `ke_pri` being non-empty
 * (ichi1/news1/nf01-48/etc.); other engines leave it false. It is a WORD
 * frequency signal, not a spelling one: JMdict stamps the same tags on the
 * kanji element and the reading element (沢山 and たくさん both carry
 * ichi1,news2,nf43), so it says nothing about whether the kanji is what
 * people actually write. Informational; no display decision reads it (see
 * [kanaOnlyFrom] for the rule that used to, and why that was wrong).
 */
data class Headword(
    val written: String?,
    val reading: String?,
    val hasPriority: Boolean = false,
    /** Pitch-accent downstep variants for this written↔reading pair, in
     *  source order (first = primary). Empty when no pitch dictionary is
     *  installed or the pair has no data; populated post-lookup by the JA
     *  engine's enrichment pass. */
    val pitch: List<Int> = emptyList(),
    /** Per-dictionary frequency data for this written↔reading pair, in the
     *  user's frequency-section order. Empty when no frequency dictionary is
     *  installed or the pair has no data; populated post-lookup by the JA
     *  engine's enrichment pass alongside [pitch]. */
    val frequencies: List<FrequencyTag> = emptyList(),
    /** Per-reading "common use" rank from the pack's `reading.rank_score`
     *  (higher = more common; from JMdict re_pri + re_inf + position). 0 when
     *  the pack predates the column. Orders the reading rows in the word-detail
     *  view; does NOT affect headword order (kept position-ordered). */
    val rankScore: Int = 0,
    /** JMdict `sK`, search-only kanji form: a spelling kept as a lookup key
     *  only, never shown as a headword (JMdict applies it at roughly 5% of
     *  occurrences or below). False on packs predating `headword.ke_inf`
     *  (ja-v4 and older), which is the prior behaviour: every spelling was
     *  display-eligible. */
    val isSearchOnly: Boolean = false,
    /** JMdict `rK` / `iK` / `oK` / `io` / `ik` on the kanji form: a rare,
     *  irregular or outdated spelling (rK: under 3% of the common form's
     *  occurrences). Display-eligible when the user saw it, but last in every
     *  fallback order so a kana lookup lands on the everyday spelling. False
     *  on older packs. */
    val isRareForm: Boolean = false,
    /** Whether a usually-kana sense of the entry covers THIS reading — the
     *  pack's stagr-aware `reading.uk_applicable`. True on packs predating
     *  the column, so the entry-wide [DictionaryEntry.isKanaOnly] verdict
     *  stands alone there, the prior behaviour. */
    val ukApplicable: Boolean = true,
)

/**
 * One frequency dictionary's datum for a headword. [source] is the chip
 * label — the dictionary's user alias when set, else its title, never
 * truncated. [display] is the dictionary's own display form (e.g. "1234",
 * "Top 5k", "1234㋕"); multiple values from one dictionary arrive pre-joined.
 */
data class FrequencyTag(
    val source: String,
    val display: String,
    /** Per-dictionary accent override (ARGB) for the chip's rounded
     *  background; null = the default neutral chip. */
    val accentColor: Int? = null,
    /** The dictionary's sortable numeric value for this headword (rank or
     *  count), null for pure-string data ("common", "Top 5k"). Carried for
     *  frequency-sort aggregation (e.g. the Anki FreqSort harmonic mean);
     *  [display] remains the user-facing form. Trailing + defaulted so the
     *  positional [accentColor]-only construction sites stay valid. */
    val value: Double? = null,
    // Serializable so a per-word [WordEnrichment] map can ride through the Anki
    // review activity's intent extras as an atomic snapshot (see WordEnrichment).
) : java.io.Serializable

/**
 * One row of the winning imported kanji dictionary for a character (no
 * per-field mixing across imports). A kanji dictionary holds one row a
 * character, its whole entry; a Chinese character dictionary may hold one
 * for each reading, and the lookup hands back all of them in the
 * dictionary's order. Readings may be empty (some dictionaries ship
 * meanings only); [meaningsLang] is the dictionary's declared target
 * language, defaulted to "en" upstream so the character-breakdown MT
 * fallback behaves like the built-in data.
 *
 * Dictionaries that never populate the onyomi field across their whole
 * bank (JPDB Kanji ships one usage-ranked list instead of the on/kun
 * split) deliver their readings in [combinedReadings] with the split
 * fields empty — the labels would be lies otherwise. The two shapes are
 * mutually exclusive.
 */
data class ImportedKanji(
    val meanings: List<String>,
    val onReadings: List<String>,
    val kunReadings: List<String>,
    val meaningsLang: String,
    val combinedReadings: List<String> = emptyList(),
)

data class Sense(
    val targetDefinitions: List<String>,
    val partsOfSpeech: List<String>,
    val tags: List<String>,
    val restrictions: List<String>,
    val info: List<String>,
    val misc: List<String> = emptyList(),
    val examples: List<Example> = emptyList(),
)

/**
 * One usage example attached to a [Sense]. [translation] is the English
 * rendering when the source provides one (Wiktionary frequently ships
 * bilingual examples); empty string otherwise.
 */
data class Example(
    val text: String,
    val translation: String,
)

/**
 * Character-level dictionary result. Sealed because each source language's
 * character metadata is intrinsic to its script — JA ships KANJIDIC2
 * (on/kun readings, JLPT, school grade, stroke count), while ZH reuses the
 * single-character CC-CEDICT entries already in its pack (pinyin, meanings,
 * frequency).
 *
 * [meaningsLang] is the BCP-47 code of the language the meanings are currently
 * expressed in. For Japanese this can be one of the languages KANJIDIC2 ships
 * natively (en/fr/es/pt); for Chinese it's "en" (CC-CEDICT source) unless an
 * imported dictionary's meanings won. Callers compare against the user's
 * target language to decide whether the UI needs to run the meanings through
 * machine translation. The meanings themselves are each kind's own: a kanji
 * has one list, a hanzi one per dictionary entry ([HanziDetail.entries]).
 */
sealed interface CharacterDetail {
    val literal: Char
    val meaningsLang: String
}

/**
 * Per-kanji detail from KANJIDIC2.
 * [jlpt] uses new N-levels: 5=N5 (easiest) … 2=N2, 0=not in JLPT.
 * [grade] is school grade 1-6, 8=secondary school, 0=ungraded.
 */
data class KanjiDetail(
    override val literal: Char,
    val meanings: List<String>,
    override val meaningsLang: String,
    val onReadings: List<String>,
    val kunReadings: List<String>,
    val jlpt: Int,
    val grade: Int,
    val strokeCount: Int,
    /** Per-dictionary frequency chips from imported Yomitan kanji-frequency
     *  dictionaries, in the user's section order. */
    val frequencies: List<FrequencyTag> = emptyList(),
    /** Readings from an imported dictionary that doesn't split on/kun
     *  (see [ImportedKanji.combinedReadings]). When non-empty, [onReadings]
     *  and [kunReadings] are empty and the UI renders one neutrally
     *  labelled line instead of the ON/KUN pair. */
    val combinedReadings: List<String> = emptyList(),
) : CharacterDetail

/**
 * One block of a hanzi's row: meanings and the pinyin they are read with,
 * tone-marked, a proper noun's capital kept ("shā", "Shā"). A pack entry has
 * one reading. An imported character dictionary that lists the character
 * by reading (its rows carry readings written in Latin letters or Zhuyin,
 * one row or several) gives a block for each of its readings, under the
 * reading its rows carry. One whose rows carry a kanji dictionary's kana,
 * or no reading, does not divide the character by reading, so its one
 * block, the first row's meanings, carries every reading the pack has, or
 * none when the pack does not list the character.
 */
data class HanziEntry(
    val readings: List<String>,
    val meanings: List<String>,
)

/**
 * Per-hanzi detail reconstituted from the Chinese pack's single-character
 * CC-CEDICT entries, optionally enriched by an imported zh-source Yomitan
 * kanji dictionary. [entries] is never empty and holds every dictionary
 * entry of the character in the order its row shows them: the readings the
 * word on the page uses, the character's other readings as a lookup orders
 * them, proper nouns (surnames) last
 * ([com.playtranslate.language.ChineseEntryGroups.characterGroups]); an
 * imported dictionary's several rows stand in that order too
 * ([com.playtranslate.language.ChineseEntryGroups.hanziDetail]).
 * [isCommon] and [freqScore] (the 0-5 star scale of
 * [DictionaryEntry.freqScore]) are the character's own, not one reading's.
 * [meaningsLang] is "en" for the CC-CEDICT (Chinese↔English) glosses but
 * carries an imported dictionary's declared language when its meanings win,
 * so the breakdown's MT fallback behaves correctly; non-English UIs without
 * a match rely on MT fallback.
 */
data class HanziDetail(
    override val literal: Char,
    val entries: List<HanziEntry>,
    val isCommon: Boolean,
    val freqScore: Int,
    override val meaningsLang: String = "en",
    /** Per-dictionary frequency chips from imported Yomitan kanji-frequency
     *  dictionaries, in the user's section order. Empty without imports. */
    val frequencies: List<FrequencyTag> = emptyList(),
) : CharacterDetail

/**
 * The entry's display anchor among these headwords: the first that is
 * neither search-only nor rare, else the first that is not search-only, else
 * the first. Every fallback that used to take `headwords.firstOrNull()` goes
 * through here, so a JMdict entry that lists a search-only or rare spelling
 * first (141 and 361 common entries respectively, 2026-09-02 census: 居らっしゃる
 * before いらっしゃる, 彼処 before あそこ) anchors on its everyday spelling. On
 * packs without `headword.ke_inf` every flag is false and this IS
 * `firstOrNull()`.
 */
fun List<Headword>.preferDisplayable(): Headword? =
    firstOrNull { !it.isSearchOnly && !it.isRareForm }
        ?: firstOrNull { !it.isSearchOnly }
        ?: firstOrNull()

/**
 * Returns the headword whose [Headword.written] or [Headword.reading]
 * exactly matches [query], or null when none match. Use when rendering an
 * entry that the user reached by clicking a specific surface — JMdict
 * frequently groups variant kanji under one entry (e.g. 無下 / 無気 share
 * entry 2863328 because they're pronounced the same way and mean the same
 * thing), so the entry's primary headword is often NOT the form the user
 * actually saw.
 *
 * Strict (null on miss) instead of falling back to the primary headword so
 * callers can chain alternatives — typically `headwordFor(surface)
 * ?: headwordFor(lookupForm) ?: headwords.firstOrNull()` — and so an
 * inflected surface that doesn't match any headword surfaces (出逢って vs
 * stored 出逢う) correctly falls through to the next branch instead of
 * silently latching onto the entry's primary form.
 *
 * A [query] that IS a written form wins as that form, search-only or rare
 * included: the user saw that spelling on screen, and hiding it would show a
 * headword that is not what they pointed at (10ten shows such matches with
 * a note). A [query] that matches only by reading — the kana lookups — takes
 * the [preferDisplayable] headword among the matches, so 其れから's kana
 * lands on the everyday spelling rather than the search-only or rare form
 * JMdict happens to list first.
 */
fun DictionaryEntry.headwordFor(query: String?): Headword? {
    if (query.isNullOrEmpty()) return null
    val matches = headwords.filter { it.written == query || it.reading == query }
    return matches.firstOrNull { it.written == query } ?: matches.preferDisplayable()
}

/**
 * The headword whose written form is [surface] AND whose reading is [reading] —
 * the occurrence-validated pick. Lets a caller honour the tokenizer's
 * per-occurrence reading for polyphonic kanji (明日 read あす in context vs the
 * entry's primary あした) WITHOUT trusting a reading the dictionary doesn't list:
 * a non-match returns null so [selectHeadword] falls back to the written-form
 * pick. Strict on BOTH fields by design — matching the reading alone could
 * surface a sibling written form the user never saw.
 */
fun DictionaryEntry.headwordForReading(surface: String?, reading: String?): Headword? {
    if (reading.isNullOrEmpty()) return null
    return headwords.firstOrNull { it.written == surface && it.reading == reading }
}

/**
 * The headword to display for a looked-up occurrence, in priority order:
 *  1. the occurrence [reading] matched against the seen [surface]
 *     ([headwordForReading]) — wins only when the entry lists that exact
 *     written↔reading pair, so a tokenizer misreading can't be injected;
 *  2. the seen [surface] (inflected or not) as a written/reading form;
 *  3. the [lookupForm] (lemma) as a written/reading form;
 *  4. the entry's primary headword.
 * Steps 2–4 reproduce the prior selection, so an empty/unmatched [reading]
 * leaves behaviour unchanged. Feed the result to [headwordDisplay].
 */
fun DictionaryEntry.selectHeadword(
    surface: String?,
    lookupForm: String?,
    reading: String?,
): Headword? =
    headwordForReading(surface, reading)
        ?: headwordFor(surface)
        ?: headwordFor(lookupForm)
        ?: headwords.preferDisplayable()

/**
 * The kana-only verdict carried as [DictionaryEntry.isKanaOnly], from the
 * pack's senses in JMdict order: true when the FIRST sense carries JMdict's
 * "usually written using kana alone" (uk) tag, surfaced as the friendly
 * "Kana only" string by build_jmdict.py's MISC_ABBREV map. Evaluated once,
 * where the entry is built (DictionaryManager.buildEntry); the property's
 * doc says why it is carried instead of re-derived at render time.
 *
 * Why the first sense, and why nothing about the kanji form (decided
 * 2026-09-02; counts are a census of that day's JMdict_e, entries with a
 * kanji form):
 *  - `uk` is the editors' per-sense verdict on spelling, derived from n-gram
 *    counts, and sense order is JMdict's commonness order, so sense 1 is the
 *    meaning a reader most likely met. 8,949 entries are uk on every sense
 *    and 378 more on the first sense only (だめ, なんて, まもなく, たいてい);
 *    both display as kana. 264 entries are uk only on a LATER sense (決まる:
 *    six everyday senses written in kanji, one slang sense in kana) and
 *    display as kanji. An `any { uk }` rule collapsed that last class.
 *  - The kanji form's priority tag ([Headword.hasPriority]) is NOT a veto.
 *    The previous rule refused kana whenever a kanji form carried `ke_pri`,
 *    reading it as "this spelling is common". It is word frequency stamped
 *    on both elements, and 686 all-senses-uk words carry it on the kanji:
 *    たくさん, つまり, いつも, ため, うち, ください all rendered, and were
 *    Anki-saved, as 沢山, 詰まり, 何時も, 為, 家, 下さる. No JMdict consumer
 *    surveyed (yomitan-import, Jitendex, 10ten) treats priority presence
 *    as a kanji signal; Jitendex strips priority tags off rare forms as a
 *    data-integrity fix.
 *  - The seen surface still wins in [headwordDisplay]: an OCR'd 沢山 shows
 *    沢山 with たくさん beneath. This verdict only answers the case where
 *    no kanji was seen.
 *
 * Reading scope: `stagr` can confine a uk sense to particular readings (89 of
 * 11,791 uk senses; 6 entries leave a visible reading uncovered: 梓 し, 何がし
 * なにぼう, 山鳥 さんちょう, 樺桜 かにわざくら, 新 あら/にい, 螺 つび/つみ). This
 * verdict is entry-wide; [headwordDisplay] narrows it to the selected reading
 * through [Headword.ukApplicable], the pack's stagr-aware `reading.uk_applicable`,
 * so にい keeps 新 while さら collapses. `stagk` (11 entries) is not consulted:
 * [selectHeadword] takes the first headword carrying the seen reading, which
 * in every such entry is a form the uk sense covers.
 */
fun kanaOnlyFrom(senses: List<Sense>): Boolean =
    senses.firstOrNull()?.misc?.any {
        MiscVocabulary.canonical(it) == MiscVocabulary.MiscCode.KANA_ONLY
    } == true

/**
 * Headword display fields for a dictionary entry, with kana-only suppression
 * already applied. [queriedWord] is the surface the user clicked, used to
 * pick the matching variant (entry 2863328 groups 無下 + 無気; clicking 無気
 * must show 無気). Falls back to the entry's first headword when no variant
 * matches.
 *
 * When [DictionaryEntry.isKanaOnly] is true and the resolved variant has a
 * reading, the kanji is suppressed: [written] becomes the kana reading and
 * [reading] is null (since duplicating it on the muted reading line would
 * just repeat the headword).
 */
data class HeadwordDisplay(
    val written: String,
    val reading: String?,
    /** Pitch downsteps carried from the chosen [Headword] — survives the
     *  kana-only collapse (where the kana is promoted into [written] and
     *  [reading] is nulled) so pitch renderers still fire. */
    val pitch: List<Int> = emptyList(),
    /** Frequency chips carried from the chosen [Headword]; survives the
     *  kana-only collapse like [pitch]. */
    val frequencies: List<FrequencyTag> = emptyList(),
)

/**
 * [surface] is the text the user actually saw — the OCR'd / clicked
 * source. When it shares an ideographic character with one of the entry's
 * kanji headwords, the kana-only override is suppressed: the user engaged
 * with the kanji form (何故 in the wild), so the UI shows that with the
 * kana as a reading instead of collapsing to the bare kana (なぜ). The
 * check is char-level rather than exact-match so inflected verb / adjective
 * surfaces (e.g. 決まっている for headword 決まる) still recognise that the
 * source had kanji. Pass null when no surface context is available (e.g.
 * drag-flow lens fallbacks); the override then fires as before.
 */
fun DictionaryEntry.headwordDisplay(
    form: Headword?,
    surface: String? = null,
): HeadwordDisplay {
    val surfaceIsKanji = surface != null && headwords.any { hw ->
        hw.written?.any { c ->
            Character.isIdeographic(c.code) && surface.contains(c)
        } == true
    }
    if (isKanaOnly && !surfaceIsKanji) {
        // Track which headword supplied the kana so its pitch rides along.
        val kanaHw = form?.takeIf { it.reading?.isNotBlank() == true }
            ?: headwords.firstOrNull { it.reading?.isNotBlank() == true }
        val kana = kanaHw?.reading
        // The entry-wide verdict narrowed to THIS reading: a uk sense JMdict
        // scopes to other readings (stagr: 新 is さら in kana but にい in kanji)
        // leaves this occurrence in kanji. Packs without the column answer
        // true, the entry-wide behaviour.
        if (kana != null && kanaHw.ukApplicable) {
            return HeadwordDisplay(
                written = kana,
                reading = null,
                pitch = kanaHw.pitch,
                frequencies = kanaHw.frequencies,
            )
        }
    }
    val written = form?.written?.takeIf { it.isNotBlank() }
        ?: form?.reading?.takeIf { it.isNotBlank() }
        ?: slug
    val reading = form?.reading?.takeIf { it.isNotBlank() && it != written }
    return HeadwordDisplay(
        written = written,
        reading = reading,
        pitch = form?.pitch ?: emptyList(),
        frequencies = form?.frequencies ?: emptyList(),
    )
}

fun DictionaryEntry.headwordDisplay(queriedWord: String? = null): HeadwordDisplay =
    headwordDisplay(
        form = headwordFor(queriedWord) ?: headwords.preferDisplayable(),
        surface = queriedWord,
    )

/**
 * Returns a POS label suitable for blank-`pos` target rows (PanLex,
 * which doesn't carry POS metadata). When every sense across every
 * returned entry shares the same POS list — JMdict entries that are
 * uniformly verb/noun, Wiktionary single-POS entries — that shared list
 * is used. When senses disagree (Wiktionary multi-POS lookups like
 * "surprise" → noun/verb/intj, OR a JMdict entry that mixes noun and
 * verb senses under one headword), there's no way to align blank-pos
 * target senses to a specific source sense, so we return an empty list
 * and let the renderer suppress the label rather than mislabel rows as
 * the first sense's POS.
 */
fun unambiguousFallbackPos(entries: List<DictionaryEntry>): List<String> {
    val perSense = entries
        .flatMap { it.senses }
        .map { s -> s.partsOfSpeech.filter { it.isNotBlank() } }
        .filter { it.isNotEmpty() }
        .distinct()
    return if (perSense.size == 1) perSense.first() else emptyList()
}
