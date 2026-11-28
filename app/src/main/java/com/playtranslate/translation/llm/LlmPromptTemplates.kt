package com.playtranslate.translation.llm

import androidx.annotation.StringRes
import androidx.annotation.VisibleForTesting
import com.playtranslate.Prefs
import com.playtranslate.PtJson
import com.playtranslate.R
import com.playtranslate.ask.AskPrompts
import java.util.Locale
import kotlinx.serialization.encodeToString

/**
 * A `{token}` a prompt template may contain, plus the localized
 * description shown in the prompt editor's keyword legend.
 */
data class KeywordInfo(val token: String, @param:StringRes val descRes: Int)

/**
 * One problem [LlmPromptTemplates.validate] found in an edited template.
 * Context-free constants (plus the offending token for [ForeignToken]) —
 * the editor Activity maps each to a localized message, so the validator
 * stays pure-JVM testable.
 */
sealed interface PromptIssue {
    // Fatal — the prompt cannot function; Save refuses.
    data object Blank : PromptIssue
    data object MissingText : PromptIssue
    data object MissingStrings : PromptIssue
    data object MissingWord : PromptIssue

    // Advisory — degraded but functional; Save allows a bypass.
    data object MissingSourceRef : PromptIssue
    data object MissingTargetRef : PromptIssue
    data object MissingCount : PromptIssue
    data class ForeignToken(val token: String) : PromptIssue
    data object TooLong : PromptIssue
}

/** Everything [LlmPromptTemplates.validate] found, split by severity. */
data class PromptValidation(
    val fatal: List<PromptIssue>,
    val advisory: List<PromptIssue>,
)

/**
 * The user-editable prompt templates: the three a translation is asked
 * with, and the Ask section's two ([AskPrompts]). Each constant carries its
 * built-in default, the keywords its editor legend documents (also the
 * set the substituter fills for that prompt), and the [Prefs] accessors
 * for its override — kept as lambdas so the enum stays Context-free.
 */
enum class PromptKind(
    val default: String,
    val keywords: List<KeywordInfo>,
    private val readPref: (Prefs) -> String?,
    private val writePref: (Prefs, String?) -> Unit,
) {
    SYSTEM(
        default = LlmPromptTemplates.DEFAULT_SYSTEM,
        keywords = LlmPromptTemplates.LANGUAGE_KEYWORDS,
        readPref = { it.llmSystemPrompt },
        writePref = { p, v -> p.llmSystemPrompt = v },
    ),
    TRANSLATION(
        default = LlmPromptTemplates.DEFAULT_TRANSLATION,
        keywords = LlmPromptTemplates.LANGUAGE_KEYWORDS + listOf(
            KeywordInfo(LlmPromptTemplates.TOKEN_TEXT, R.string.llm_prompt_kw_text_desc),
            // Its own line: here the token also holds a looked-up sentence's
            // screen text, which the batch prompt's never does.
            KeywordInfo(LlmPromptTemplates.TOKEN_CONTEXT, R.string.llm_prompt_kw_context_translation_desc),
        ),
        readPref = { it.llmTranslationPrompt },
        writePref = { p, v -> p.llmTranslationPrompt = v },
    ),
    BATCH(
        default = LlmPromptTemplates.DEFAULT_BATCH,
        keywords = LlmPromptTemplates.LANGUAGE_KEYWORDS + listOf(
            KeywordInfo(LlmPromptTemplates.TOKEN_COUNT, R.string.llm_prompt_kw_count_desc),
            KeywordInfo(LlmPromptTemplates.TOKEN_STRINGS, R.string.llm_prompt_kw_strings_desc),
            KeywordInfo(LlmPromptTemplates.TOKEN_CONTEXT, R.string.llm_prompt_kw_context_desc),
        ),
        readPref = { it.llmBatchPrompt },
        writePref = { p, v -> p.llmBatchPrompt = v },
    ),

    /** The Ask section's system prompt, sent with every question: a saved
     *  one, the user's own words, and a word's. */
    ASK_SYSTEM(
        default = AskPrompts.SYSTEM,
        keywords = LlmPromptTemplates.ASK_LANGUAGE_KEYWORDS,
        readPref = { it.askSystemPrompt },
        writePref = { p, v -> p.askSystemPrompt = v },
    ),

    /** The question a word row's explain button asks about its word. */
    ASK_WORD(
        default = AskPrompts.WORD_IN_SENTENCE,
        keywords = LlmPromptTemplates.ASK_LANGUAGE_KEYWORDS + listOf(
            KeywordInfo(LlmPromptTemplates.TOKEN_WORD, R.string.llm_prompt_kw_word_desc),
        ),
        readPref = { it.askWordPrompt },
        writePref = { p, v -> p.askWordPrompt = v },
    );

    fun read(prefs: Prefs): String? = readPref(prefs)
    fun write(prefs: Prefs, value: String?) = writePref(prefs, value)
}

/**
 * Single source of truth for the user-editable LLM prompt *content*:
 * built-in defaults, `{token}` substitution, override resolution, and
 * Save-time validation. The per-model chat templates
 * ([com.playtranslate.translation.qwen.QwenChatTemplate],
 * [com.playtranslate.translation.gemma.GemmaE2BChatTemplate],
 * [LlmBatchPrompt]) delegate their prose to this object and keep only
 * their envelope logic (role markers, `<bos>`, `<think>` suffixes).
 * [com.playtranslate.translation.hymt.HyMtChatTemplate] is deliberately
 * NOT wired here — Hunyuan-MT is a task-fine-tuned model whose model-card
 * prompt format must not be user-edited.
 *
 * Defaults are Kotlin constants, not string resources, so they can never
 * be localized by accident — the models are instruction-tuned in English
 * (see [languageDisplayName]).
 */
object LlmPromptTemplates {

    const val TOKEN_SOURCE = "{source}"
    const val TOKEN_TARGET = "{target}"
    const val TOKEN_SOURCE_CODE = "{source_code}"
    const val TOKEN_TARGET_CODE = "{target_code}"
    const val TOKEN_TEXT = "{text}"
    const val TOKEN_COUNT = "{N}"
    const val TOKEN_STRINGS = "{strings}"

    /** The user's own question, in the Ask section's prompts
     *  ([com.playtranslate.ask.AskPrompts]); no translation template gives
     *  it a value, so there it passes through as written. */
    const val TOKEN_QUESTION = "{question}"

    /** The word a question is about, as its wording names it, in the Ask
     *  prompt for one word of a sentence
     *  ([com.playtranslate.ask.AskPrompts.WORD_IN_SENTENCE]); like
     *  [TOKEN_QUESTION], no translation template gives it a value. */
    const val TOKEN_WORD = "{word}"

    /** What the text is translated in view of, or "" when there is none or
     *  the consumer is on-device ([onlineContext]). Two blocks, each
     *  self-contained and ENDING IN "\n\n", so the default template renders
     *  byte-identical to the pre-context prompt whenever both are absent:
     *
     *  - the recent source→translation pairs ([contextProvider]), while the
     *    user's switch is on;
     *  - the screen text a sentence was cut from
     *    ([com.playtranslate.translation.SentenceScreenText]), whatever the
     *    switch says, on a call for that one sentence. A batch has none: a
     *    capture's groups already travel together.
     *
     *  **ONLINE ONLY — a latency invariant, not a preference.** The block lands
     *  in the USER turn, and the user turn is re-prefilled on every call:
     *  [com.playtranslate.translation.mnn.MnnTranslator] caches the SYSTEM block
     *  only. A server prefills the extra tokens for free; Thor (SD 8 Gen 2)
     *  prefills at ~110 tok/s, i.e. ~9 ms per token, so a median 3-pair block
     *  (~68 tokens) adds ~600 ms to EVERY on-device translation — roughly
     *  doubling Qwen3.5-2B's 502 ms median. (Measured on the mnn-spike corpus:
     *  reuse-vs-noreuse A/B, byte-identical output 500/500, 689 ms for the
     *  77-token system block.)
     *
     *  That is why `includeContext` is a REQUIRED, un-defaulted parameter on
     *  every builder below: a new backend must state which side of the line it
     *  is on, so it can neither silently inherit a cost it cannot afford nor
     *  silently lose the context it should have. */
    const val TOKEN_CONTEXT = "{context}"

    private const val SCREEN_TEXT_HEADER =
        "The text to translate appears on screen within the following text, " +
            "which is for context only:\n"

    /** Advisory threshold — a template this long risks slowing (or
     *  overflowing the context of) the on-device models at prefill. */
    const val PROMPT_LENGTH_ADVISORY_CHARS = 4_000

    /** The persona/quality portion of the default system prompt — the part
     *  that is also safe to reuse on the batch path. */
    private const val DEFAULT_SYSTEM_PERSONA =
        "You are a professional {source} ({source_code}) to {target} ({target_code}) translator. " +
            "Your goal is to accurately convey the meaning and nuances of the original {source} text " +
            "while adhering to {target} grammar, vocabulary, and cultural sensitivities."

    /** The single-text output instruction. Kept OUT of [DEFAULT_SYSTEM_PERSONA]
     *  because it directly contradicts [BATCH_JSON_CONTRACT]'s respond-with-JSON
     *  requirement — [batchSystemPrompt] must never combine the two. */
    private const val DEFAULT_SYSTEM_OUTPUT =
        "Produce only the {target} translation, without any additional explanations or commentary."

    const val DEFAULT_SYSTEM = DEFAULT_SYSTEM_PERSONA + "\n\n" + DEFAULT_SYSTEM_OUTPUT

    const val DEFAULT_TRANSLATION =
        "{context}Please translate the following {source} text into {target}:\n\n{text}"

    // {context} prefixes the batch default for the same reason as the
    // single-text default: the user's context toggle must alter every ONLINE
    // LLM path it claims to (a cloud multi-group live cycle batches), and an
    // empty provider renders byte-identical to the pre-context prompt.
    const val DEFAULT_BATCH = "{context}Translate each of these {N} strings:\n{strings}"

    /**
     * The batch response contract, appended verbatim (substituted, never
     * user-editable) after the persona on the cloud batch path. It carries
     * ALL of the machine-shape language — input framing, the per-string
     * translate instruction, and the output schema — because the backends'
     * response parsers depend on the `{"translations": [...]}` shape; only
     * persona/style is editable.
     */
    private const val BATCH_JSON_CONTRACT =
        "You will be given a JSON array of {source} strings. " +
            "Translate each string into {target}, preserving meaning and nuance. " +
            "Respond only with a JSON object of the form {\"translations\": [...]} containing " +
            "exactly one {target} string per input, in the same order. " +
            "Do not add commentary, prefixes, or notes."

    val LANGUAGE_KEYWORDS = listOf(
        KeywordInfo(TOKEN_SOURCE, R.string.llm_prompt_kw_source_desc),
        KeywordInfo(TOKEN_SOURCE_CODE, R.string.llm_prompt_kw_source_code_desc),
        KeywordInfo(TOKEN_TARGET, R.string.llm_prompt_kw_target_desc),
        KeywordInfo(TOKEN_TARGET_CODE, R.string.llm_prompt_kw_target_code_desc),
    )

    /** The language keywords as the Ask prompts fill them: [TOKEN_TARGET]
     *  there is the answer's language named in full
     *  ([AskPrompts.answerLanguage]), which its legend line says. */
    val ASK_LANGUAGE_KEYWORDS = listOf(
        KeywordInfo(TOKEN_SOURCE, R.string.llm_prompt_kw_source_desc),
        KeywordInfo(TOKEN_SOURCE_CODE, R.string.llm_prompt_kw_source_code_desc),
        KeywordInfo(TOKEN_TARGET, R.string.llm_prompt_kw_answer_language_desc),
        KeywordInfo(TOKEN_TARGET_CODE, R.string.llm_prompt_kw_target_code_desc),
    )

    /**
     * All recognized tokens, longer alternatives first (defensive hygiene —
     * no current token is a prefix of another, but `{source_code}` before
     * `{source}` keeps that true if one ever becomes so).
     */
    private val TOKEN_REGEX = Regex(
        listOf(
            TOKEN_SOURCE_CODE, TOKEN_TARGET_CODE, TOKEN_STRINGS,
            TOKEN_SOURCE, TOKEN_TARGET, TOKEN_TEXT, TOKEN_COUNT,
            TOKEN_CONTEXT, TOKEN_QUESTION, TOKEN_WORD,
        ).joinToString("|") { Regex.escape(it) }
    )

    /**
     * Where the app installs the Prefs-backed override lookup — the one
     * composition-root hook, set once from
     * [com.playtranslate.PlayTranslateApplication.onCreate]. NOTE: this is
     * a deliberate static seam, not the codebase's usual constructor
     * injection — the consumers are stateless `object` templates and the
     * MnnTranslator singleton, where threading a constructor dependency
     * through would churn the riskiest file in the module. The `{ null }`
     * default means pure-JVM tests (and any pre-onCreate caller) resolve
     * to the built-in defaults.
     */
    @Volatile
    var overrideProvider: (PromptKind) -> String? = { null }

    /** Composition-root hook for the recent-lines half of `{context}`
     *  (recent source→translation pairs), same static-seam rationale as
     *  [overrideProvider]. Reached ONLY through [onlineContext] — i.e. from
     *  the online backends; the on-device paths never call it at all (see
     *  [TOKEN_CONTEXT]). Re-read on every such call, from cloud-backend IO
     *  threads — implementations must be thread-safe. Must return "" (never
     *  null) when nothing qualifies, and a "\n\n"-terminated block otherwise.
     *
     *  `screenText` is the screen text the same call carries, or null: a
     *  recent line that text already holds is left out of the block, so the
     *  screen is not sent twice and the block's few lines go to what came
     *  before this screen. */
    @Volatile
    var contextProvider: (source: String, target: String, screenText: String?) -> String =
        { _, _, _ -> "" }

    @VisibleForTesting
    fun resetOverrides() {
        overrideProvider = { null }
        contextProvider = { _, _, _ -> "" }
    }

    /** The raw template for [kind] — the user's override if saved, else the
     *  built-in default. Tokens NOT substituted; this is what the editor shows. */
    fun effectiveTemplate(kind: PromptKind): String =
        overrideProvider(kind) ?: kind.default

    /** The system-role prose for a single translation (also the persona
     *  portion of [batchSystemPrompt]). */
    fun systemPrompt(source: String, target: String): String =
        substitute(effectiveTemplate(PromptKind.SYSTEM), languageValues(source, target))

    /** The user-turn prose wrapped around one text to translate. `{context}`
     *  resolves through [onlineContext] when [includeContext] is true and to
     *  "" otherwise; [includeContext] is un-defaulted on purpose (see
     *  [TOKEN_CONTEXT]) — the caller is the only thing that knows whether it can
     *  afford the prefill. [screenText] is the screen text [text] was cut
     *  from, where it was cut from one; it rides only an online call, as the
     *  rest of `{context}` does. */
    fun translationUserMessage(
        text: String,
        source: String,
        target: String,
        includeContext: Boolean,
        screenText: String? = null,
    ): String =
        substitute(
            effectiveTemplate(PromptKind.TRANSLATION),
            languageValues(source, target) + mapOf(
                TOKEN_TEXT to text,
                TOKEN_CONTEXT to contextBlock(source, target, includeContext, screenText),
            ),
        )

    /**
     * Fill a caller's OWN [template]: the language tokens for [source] and
     * [target], plus the caller's [values]. For prompts that are not
     * translation prompts (the Ask section's), which share this object's
     * token vocabulary and its substitution's guarantees (a literal,
     * single pass: nothing a value contains is read as a token) and none of
     * its editable templates.
     */
    fun fill(
        template: String,
        source: String,
        target: String,
        values: Map<String, String> = emptyMap(),
    ): String = substitute(template, languageValues(source, target) + values)

    /**
     * The `{context}` value for a consumer: the provider's block when the
     * consumer is online, "" when it is not. The single place the online-only
     * rule is enforced.
     *
     * Resolving to **""** rather than leaving the token unmapped is
     * load-bearing: [substitute] passes tokens it has no value for through
     * *literally*, and [DEFAULT_TRANSLATION] / [DEFAULT_BATCH] both open with
     * `{context}` — so an omitted mapping would ship the characters "{context}"
     * to the head of every on-device prompt. "" also preserves the
     * renders-byte-identical-to-the-pre-context-prompt contract, which is what
     * makes the on-device prompts bit-for-bit what they were before the feature
     * existed (and what the MnnTranslator system-block cache is keyed on).
     */
    private fun contextBlock(
        source: String,
        target: String,
        includeContext: Boolean,
        screenText: String? = null,
    ): String = if (includeContext) onlineContext(source, target, screenText) else ""

    /**
     * The whole `{context}` value of an online call: the recent lines (the
     * user's switch; [contextProvider]), then the screen text the call's one
     * sentence was cut from ([screenText], no switch). In that order, so the
     * text nearest the sentence stands nearest the instruction. "" when there
     * is neither, and each block ends in a blank line, which keeps
     * [TOKEN_CONTEXT]'s contract for both.
     *
     * Public for the one online backend that sends the value as a field of
     * its own instead of in a prompt it writes
     * ([com.playtranslate.cloud.PtCloudBackend]).
     */
    fun onlineContext(source: String, target: String, screenText: String? = null): String =
        contextProvider(source, target, screenText) + screenTextBlock(screenText)

    /** The on-screen half of `{context}`. The sentence to translate is part
     *  of [screenText], so the heading says what the rest is for. Fixed
     *  wording, as the recent lines' heading is: only the prompt around the
     *  token is the user's to edit. */
    private fun screenTextBlock(screenText: String?): String =
        if (screenText.isNullOrBlank()) "" else "$SCREEN_TEXT_HEADER$screenText\n\n"

    /**
     * The cloud batch system message: editable persona + fixed contract.
     * When the System prompt is unedited, only [DEFAULT_SYSTEM_PERSONA] is
     * used — NOT the full [DEFAULT_SYSTEM] — because its "produce only the
     * translation" output instruction contradicts the contract's
     * respond-with-JSON requirement, and non-schema-enforcing endpoints
     * (OpenAI-compatible servers without strict mode) can follow the wrong
     * one and break the batch parser. A user override is used verbatim —
     * their wording, their risk — with the contract appended last, which
     * models weight heaviest.
     */
    fun batchSystemPrompt(source: String, target: String): String {
        val values = languageValues(source, target)
        val persona = overrideProvider(PromptKind.SYSTEM) ?: DEFAULT_SYSTEM_PERSONA
        return substitute(persona, values) + "\n\n" + substitute(BATCH_JSON_CONTRACT, values)
    }

    /** The cloud batch user message; [texts] ride along as a JSON array.
     *  `{context}` resolves here to the recent lines alone — the JSON
     *  contract's "exactly one string per input" keeps context lines out of
     *  the response array — and never to a screen text: a batch is a
     *  capture's groups, each already sent with the rest of its screen.
     *  [includeContext] is parameterized even
     *  though the batch path is cloud-only today ([LlmBatchPrompt]), so that an
     *  on-device batch path could not silently inherit the prefill cost. */
    fun batchUserMessage(
        texts: List<String>,
        source: String,
        target: String,
        includeContext: Boolean,
    ): String =
        substitute(
            effectiveTemplate(PromptKind.BATCH),
            languageValues(source, target) + mapOf(
                TOKEN_COUNT to texts.size.toString(),
                TOKEN_STRINGS to PtJson.lenient.encodeToString(texts),
                TOKEN_CONTEXT to contextBlock(source, target, includeContext),
            ),
        )

    /**
     * Save-time validation of a raw edited [text] for [kind]. Literal
     * substring checks — matching what [substitute] will actually replace.
     */
    fun validate(kind: PromptKind, text: String): PromptValidation {
        if (text.isBlank()) return PromptValidation(listOf(PromptIssue.Blank), emptyList())

        val fatal = mutableListOf<PromptIssue>()
        val advisory = mutableListOf<PromptIssue>()
        when (kind) {
            PromptKind.SYSTEM, PromptKind.ASK_SYSTEM -> Unit
            PromptKind.TRANSLATION -> if (TOKEN_TEXT !in text) fatal += PromptIssue.MissingText
            PromptKind.BATCH -> if (TOKEN_STRINGS !in text) fatal += PromptIssue.MissingStrings
            // Without it the model is never told which word is asked about.
            PromptKind.ASK_WORD -> if (TOKEN_WORD !in text) fatal += PromptIssue.MissingWord
        }
        // Source/target refs are advised on SYSTEM and TRANSLATION only —
        // the batch user message legitimately omits them (its own default
        // does; the languages are named by the batch *system* message), and
        // an Ask message says the answer's language whatever its prompts
        // say ([AskPrompts.build] ends every one with it).
        if (kind == PromptKind.SYSTEM || kind == PromptKind.TRANSLATION) {
            if (TOKEN_SOURCE !in text && TOKEN_SOURCE_CODE !in text) advisory += PromptIssue.MissingSourceRef
            if (TOKEN_TARGET !in text && TOKEN_TARGET_CODE !in text) advisory += PromptIssue.MissingTargetRef
        }
        if (kind == PromptKind.BATCH && TOKEN_COUNT !in text) advisory += PromptIssue.MissingCount
        // Recognized tokens that this prompt never fills — they'd be sent
        // as literal braces, the likeliest silent user confusion.
        val available = kind.keywords.map { it.token }
        val allTokens = PromptKind.entries.flatMap { k -> k.keywords.map { it.token } }.distinct()
        for (token in allTokens - available.toSet()) {
            if (token in text) advisory += PromptIssue.ForeignToken(token)
        }
        if (text.length > PROMPT_LENGTH_ADVISORY_CHARS) advisory += PromptIssue.TooLong
        return PromptValidation(fatal, advisory)
    }

    /** What to persist for an accepted edit: trimmed text, or null when it
     *  equals the built-in default so future default improvements flow. */
    fun normalize(kind: PromptKind, text: String): String? =
        text.trim().takeIf { it != kind.default }

    private fun languageValues(source: String, target: String): Map<String, String> {
        val src = source.lowercase(Locale.ROOT)
        val tgt = target.lowercase(Locale.ROOT)
        return mapOf(
            TOKEN_SOURCE to languageDisplayName(src),
            TOKEN_TARGET to languageDisplayName(tgt),
            TOKEN_SOURCE_CODE to src,
            TOKEN_TARGET_CODE to tgt,
        )
    }

    /**
     * Single-pass token replacement. The function-transform overload of
     * [Regex.replace] inserts replacements *literally* — load-bearing,
     * because the `{strings}` JSON payload routinely contains `\"`/`\n`
     * escapes and user `{text}` may contain `$`, which the String-overload
     * would reinterpret as group references. Single-pass also means
     * injected values are never re-scanned for tokens, and tokens absent
     * from [values] (foreign to this prompt) pass through untouched.
     */
    private fun substitute(template: String, values: Map<String, String>): String =
        TOKEN_REGEX.replace(template) { match -> values[match.value] ?: match.value }
}
