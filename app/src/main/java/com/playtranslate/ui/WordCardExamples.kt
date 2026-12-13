package com.playtranslate.ui

/**
 * One example sentence of a word card: its text and the translation under
 * it, "" for none.
 */
data class CardExample(val source: String, val target: String)

/**
 * The example sentences of a word card, as every sender of one describes
 * and draws them: the word's own sentence first ([wordCardSentence]), then
 * the "More examples" list (Tatoeba pairs, or the entry's examples where
 * Tatoeba has none). The editor and one-tap hand [WordSendInput.examples]
 * as data and [Context.sendWordCard] draws it here, so the two cannot
 * differ in what a row looks like.
 */
internal object WordCardExamples {

    /**
     * The sentence a word card carries as its first example: the sentence
     * the word came with, beside the translation the sender holds of it.
     * Null where there is none to add: no sentence, a blank one, or one
     * that is just the word ([sentenceIsJustTheWord], the one rule for "is
     * there a real sentence here"). A missing or blank [translation] gives
     * a row with no translation line.
     */
    fun wordCardSentence(sentence: String?, translation: String?, word: String): CardExample? {
        val source = sentence?.trim().orEmpty()
        if (source.isEmpty() || sentenceIsJustTheWord(source, word)) return null
        return CardExample(source, translation?.trim().orEmpty())
    }

    /**
     * The "More examples" block: the localized [header] as a `.gl-section`,
     * then one `.gl-row` an example. What our own note type's Examples
     * field holds ([classStyler]) and what follows the panel in another
     * type's Definition source ([inlineStyler]). "" for no examples, so an
     * empty field stays free of the header.
     *
     * `.gl-rows`: hairline-separated rows, no panel fill, since this
     * section is reference, not answer. Row 0 suppresses its hairline
     * inline on both paths (the inline path has no `:first-child`).
     */
    fun blockHtml(examples: List<CardExample>, styler: HtmlStyler, header: String): String {
        if (examples.isEmpty()) return ""
        return buildString {
            append("<div ${styler("gl-section", "")}>")
            append(header)
            append("</div>")
            append("<div ${styler("gl-rows", "")}>")
            examples.forEachIndexed { i, example ->
                append("<div ${styler("gl-row", if (i == 0) "border-top:0;" else "")}>")
                appendExample(example, styler)
                append("</div>")
            }
            append("</div>")
        }
    }

    /**
     * The same examples with no header, one `.gl-ex` each: the
     * [ContentSource.EXAMPLE_SENTENCES] source, whose receiving field has a
     * label of its own in its template. "" for no examples.
     */
    fun rowsHtml(examples: List<CardExample>, styler: HtmlStyler): String = buildString {
        examples.forEach { example ->
            append("<div ${styler("gl-ex", "")}>")
            appendExample(example, styler)
            append("</div>")
        }
    }

    private fun StringBuilder.appendExample(example: CardExample, styler: HtmlStyler) {
        append(lines(example.source))
        if (example.target.isNotBlank()) {
            append("<div ${styler("gl-ex-tr", "")}>")
            append(lines(example.target))
            append("</div>")
        }
    }

    /** Escaped text with its line breaks kept: a game sentence can span
     *  lines, as a sentence card's Translation field draws them. */
    private fun lines(text: String): String =
        htmlEscape(text).replace(LINE_BREAKS, "<br>")

    private val LINE_BREAKS = Regex("[\\n\\r]+")
}
