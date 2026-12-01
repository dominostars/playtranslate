package com.playtranslate.translationlog

/**
 * The LLM-context sink: a small in-memory ring of recent gated
 * source→translation pairs. EPHEMERAL BY CONTRACT — never touches disk,
 * cleared on live-session end and on language change — and fully
 * independent of the History store (context can be on while history is
 * off, and vice versa).
 *
 * Thread model: mutations arrive on the main thread (the recorder's
 * seams); [block] is read from translation-backend threads via
 * [com.playtranslate.translation.llm.LlmPromptTemplates.contextProvider],
 * and [sourceLines] from DeepL's, which sends the lines in a field of its
 * request and writes no prompt.
 * State is one @Volatile immutable list swapped under [lock] — readers
 * never lock, never see partial mutations.
 *
 * Read-time caps (all PROVISIONAL, sized against
 * PROMPT_LENGTH_ADVISORY_CHARS=4000 and Luna/Sakura's shipped default of
 * 3 pairs): last [MAX_PAIRS] pairs, [MAX_CHARS] total block chars,
 * [MAX_AGE_MS] recency, same language pair only. A single over-budget
 * pair is skipped outright — one monster line is exactly the prefill
 * latency this cap exists to prevent.
 */
internal class ContextRing {

    data class ContextPair(
        val source: String,
        val translation: String,
        val atMs: Long,
        val normKey: String,
        val sourceLang: String,
        val targetLang: String,
    )

    private val lock = Any()

    @Volatile
    private var pairs: List<ContextPair> = emptyList()

    fun push(pair: ContextPair) = synchronized(lock) {
        pairs = (pairs + pair).takeLast(RING_CAP)
    }

    /** Supersession: the fuller read of [prevKey]'s line replaces it in place. */
    fun replaceByKey(prevKey: String, pair: ContextPair) = synchronized(lock) {
        val i = pairs.indexOfLast { it.normKey == prevKey }
        pairs = if (i >= 0) {
            pairs.toMutableList().also { it[i] = pair }
        } else {
            (pairs + pair).takeLast(RING_CAP)
        }
    }

    fun clear() = synchronized(lock) { pairs = emptyList() }

    /** The `{context}` block: "" when nothing qualifies, else a
     *  "\n\n"-terminated block (the [LlmPromptTemplates.TOKEN_CONTEXT]
     *  contract — empty must render the prompt byte-identical).
     *
     *  [onScreenKey] is the normalized key ([ContextPair.normKey]'s
     *  normalization) of the screen text the same call carries, or null. A
     *  pair that text already holds is skipped: right after a capture the
     *  ring's newest lines ARE that screen, and sending it twice would also
     *  spend the block's [MAX_PAIRS] on it. Skipped BEFORE the last
     *  [MAX_PAIRS] are taken, so those go to the lines from before the
     *  screen. Held means its key occurs in the screen's: a group of the
     *  screen, or a sentence cut from one. */
    fun block(
        sourceLang: String,
        targetLang: String,
        nowMs: Long,
        onScreenKey: String? = null,
    ): String {
        val lines = taken(sourceLang, targetLang, nowMs, onScreenKey, HEADER.length) {
            "- ${it.source} → ${it.translation}\n"
        }
        if (lines.isEmpty()) return ""
        return HEADER + lines.joinToString("") + "\n"
    }

    /** The same recent lines as [block]'s, as their SOURCE texts alone,
     *  oldest first, for a service that takes plain text of the source
     *  language as context and no prompt
     *  ([com.playtranslate.translation.DeepLBackend]). Every rule of the
     *  read is [block]'s ([taken]); the budget counts the lines' own
     *  characters, there being no heading and no translations. */
    fun sourceLines(
        sourceLang: String,
        targetLang: String,
        nowMs: Long,
        onScreenKey: String? = null,
    ): List<String> = taken(sourceLang, targetLang, nowMs, onScreenKey, fixedChars = 0) { it.source }

    /** The one read behind [block] and [sourceLines]: the last [MAX_PAIRS]
     *  pairs of the language pair that are recent enough and not on the
     *  screen, each as [render] writes it, oldest first, within
     *  [MAX_CHARS] together with [fixedChars]. */
    private fun taken(
        sourceLang: String,
        targetLang: String,
        nowMs: Long,
        onScreenKey: String?,
        fixedChars: Int,
        render: (ContextPair) -> String,
    ): List<String> {
        val snapshot = pairs
        val eligible = snapshot.filter {
            it.sourceLang == sourceLang && it.targetLang == targetLang &&
                nowMs - it.atMs <= MAX_AGE_MS &&
                !(onScreenKey != null && it.normKey.isNotEmpty() && it.normKey in onScreenKey)
        }.takeLast(MAX_PAIRS)

        val lines = ArrayList<String>(eligible.size)
        var chars = fixedChars
        // Newest pairs are the most relevant — spend the char budget on
        // them first, then emit in chronological order.
        for (pair in eligible.asReversed()) {
            val line = render(pair)
            if (chars + line.length > MAX_CHARS) continue
            chars += line.length
            lines.add(line)
        }
        lines.reverse()
        return lines
    }

    companion object {
        const val MAX_PAIRS = 3
        const val MAX_CHARS = 600
        const val MAX_AGE_MS = 3L * 60 * 1000
        private const val RING_CAP = 8
        private const val HEADER = "Recent dialogue lines, for context only:\n"
    }
}
