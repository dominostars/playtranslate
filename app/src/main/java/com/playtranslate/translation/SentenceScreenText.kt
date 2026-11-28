package com.playtranslate.translation

/**
 * The screen text a sentence translated by itself is translated WITHIN, on
 * the services that take one ([ScreenTextTranslator]).
 *
 * A capture's groups go to the service together, so each is translated with
 * the rest of the screen in view. A sentence cut out of its group (a word's
 * lens, a card's trimmed Original) is translated alone, and the rest of the
 * screen is what tells a model who is speaking and what "it" is.
 *
 * Nothing is kept here. The text is made where a sentence is cut ([around])
 * and from there it is the sentence's own: it rides beside the sentence in
 * whatever carries the sentence (the lens's context, a page's
 * [com.playtranslate.ui.SentenceContext], a card editor's arguments, a
 * sentence result's [com.playtranslate.model.TranslationResult.screenText])
 * to the call that translates it. So a text that reaches a translation any
 * other way (a selection from another app, a History row, an edit of a
 * result) has none, whatever the same words were once cut from: there is no
 * place to look one up.
 */
object SentenceScreenText {

    /** Characters of screen text kept on each side of the sentence.
     *  PROVISIONAL, like the recent lines' caps: a dialogue box and its
     *  neighbours fit whole, a page of text is cut to what stands nearest
     *  the sentence. At most twice this is added to a call, and only to the
     *  call for one sentence, never to a capture's. */
    const val MAX_CHARS_EACH_SIDE = 600

    private const val CUT_MARK = "…"

    /**
     * The text of [groups] (a screen's, in reading order, one to a line)
     * within [MAX_CHARS_EACH_SIDE] characters of [sentence], which was cut
     * from the group at [groupIndex]. Null when that is nothing but the
     * sentence, or when there is no such group.
     */
    fun around(groups: List<String>, groupIndex: Int, sentence: String): String? {
        val own = groups.getOrNull(groupIndex) ?: return null
        val ownStart = groups.take(groupIndex).sumOf { it.length + 1 }
        val at = own.indexOf(sentence)
        // A sentence its group does not hold as written is placed by the
        // whole group: the window is still the text around it.
        val start = ownStart + maxOf(at, 0)
        val end = if (at >= 0) start + sentence.length else ownStart + own.length
        return window(groups.joinToString("\n"), start, end)?.takeUnless { sameText(it, sentence) }
    }

    /**
     * [around] for a screen handed over line by line, as OCR hands it:
     * each line with its group's index and its group's whole text. The
     * groups stand in the order their first lines come, the one numbered
     * [ownGroup] among them; null when no line is of that group.
     */
    fun aroundGroupOf(lines: List<Pair<Int, String>>, ownGroup: Int, sentence: String): String? {
        val groups = lines.distinctBy { it.first }
        return around(groups.map { it.second }, groups.indexOfFirst { it.first == ownGroup }, sentence)
    }

    /**
     * What a card's sentence is translated within, as its Original reads
     * now ([original]); the one rule for every card editor. The card was
     * opened on [launchOriginal], cut from [launchScreenText] where its
     * opener carried one.
     *
     * The launch sentence, untouched, is translated within the screen text
     * it came with, or alone when it came with none. An edited Original is
     * translated within a text only while that text HOLDS it: the launch
     * sentence's screen text, or, for a card opened on a text that was all
     * of its screen (a capture's), that launch text. So a trim keeps the
     * rest of its screen in view, and an Original edited into something
     * that text does not hold (a correction, a rewrite) is translated
     * alone: a screen is sent only with a text that is on it.
     */
    fun ofCardOriginal(original: String, launchOriginal: String?, launchScreenText: String?): String? =
        if (original == launchOriginal) launchScreenText
        else (launchScreenText ?: launchOriginal)?.let { within(it, original) }

    /** [text] around [part], where it holds [part] and more. */
    private fun within(text: String, part: String): String? {
        val at = text.indexOf(part)
        if (at < 0) return null
        return window(text, at, at + part.length)?.takeUnless { sameText(it, part) }
    }

    /** [text] from [MAX_CHARS_EACH_SIDE] characters before [start] to as
     *  many after [end], marked where it was cut. Null when blank. */
    private fun window(text: String, start: Int, end: Int): String? {
        var a = (start - MAX_CHARS_EACH_SIDE).coerceIn(0, text.length)
        var b = (end + MAX_CHARS_EACH_SIDE).coerceIn(a, text.length)
        // Never half of a surrogate pair.
        if (a in 1 until text.length && text[a].isLowSurrogate()) a++
        if (b in 1 until text.length && text[b - 1].isHighSurrogate()) b--
        if (a >= b) return null
        val body = text.substring(a, b).trim()
        if (body.isEmpty()) return null
        return (if (a > 0) CUT_MARK else "") + body + (if (b < text.length) CUT_MARK else "")
    }

    private fun sameText(a: String, b: String): Boolean = a.trim() == b.trim()
}
