package com.playtranslate.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The example sentences of a word card ([WordCardExamples]): which sentence
 * a word's card takes as its first example, and the markup of the two
 * places examples are drawn in. The block's markup is the one the "More
 * examples" rows already had on cards, read by a note type's stylesheet
 * that is never rewritten, so it is pinned whole.
 */
class WordCardExamplesTest {

    private val pairs = listOf(
        CardExample("猫が好きだ。", "I like cats."),
        CardExample("猫は寝ている。", ""),
    )

    // Mutations: the first row keeps its hairline; a blank translation
    // draws an empty translation line; the header is left out.
    @Test
    fun `the block is a header and one row an example, the first with no hairline`() {
        assertEquals(
            "<div class=\"gl-section\">More examples</div>" +
                "<div class=\"gl-rows\">" +
                "<div class=\"gl-row\" style=\"border-top:0;\">猫が好きだ。" +
                "<div class=\"gl-ex-tr\">I like cats.</div></div>" +
                "<div class=\"gl-row\">猫は寝ている。</div>" +
                "</div>",
            WordCardExamples.blockHtml(pairs, classStyler, "More examples"),
        )
    }

    @Test
    fun `the headerless rows are one example each`() {
        assertEquals(
            "<div class=\"gl-ex\">猫が好きだ。<div class=\"gl-ex-tr\">I like cats.</div></div>" +
                "<div class=\"gl-ex\">猫は寝ている。</div>",
            WordCardExamples.rowsHtml(pairs, classStyler),
        )
    }

    // Mutation: an empty list still draws its header, and an empty
    // Examples field shows a "More examples" title over nothing.
    @Test
    fun `no examples draw nothing, the header included`() {
        assertEquals("", WordCardExamples.blockHtml(emptyList(), classStyler, "More examples"))
        assertEquals("", WordCardExamples.rowsHtml(emptyList(), classStyler))
    }

    // A game sentence can span lines, which a Tatoeba one never does.
    // Mutations: the breaks are dropped; the text is not escaped.
    @Test
    fun `a sentence of several lines keeps its line breaks, and its text is escaped`() {
        val example = CardExample("一行目\n二行目 <b>", "line one\r\n\r\nline two & more")

        assertEquals(
            "<div class=\"gl-ex\">一行目<br>二行目 &lt;b&gt;" +
                "<div class=\"gl-ex-tr\">line one<br>line two &amp; more</div></div>",
            WordCardExamples.rowsHtml(listOf(example), classStyler),
        )
    }

    // Mutations: the just-the-word rule is not asked; a blank sentence
    // gives an empty row; a missing translation gives no example at all.
    @Test
    fun `a word's card takes the sentence the word came with, and none that is just the word`() {
        val word = "弾く"

        assertNull("no sentence", WordCardExamples.wordCardSentence(null, "to play", word))
        assertNull("a blank one", WordCardExamples.wordCardSentence("  \n", "to play", word))
        assertNull("the word alone", WordCardExamples.wordCardSentence("弾く", "to play", word))
        assertNull("the word alone, spaced", WordCardExamples.wordCardSentence(" 弾 く\n", "to play", word))
        assertEquals(
            "punctuation makes it more than the word",
            CardExample("弾く。", ""),
            WordCardExamples.wordCardSentence("弾く。", null, word),
        )
        assertEquals(
            "no translation at hand: the sentence alone",
            CardExample("一番うまく弾けた！", ""),
            WordCardExamples.wordCardSentence("一番うまく弾けた！", " ", word),
        )
        assertEquals(
            CardExample("一番うまく弾けた！", "I played it the best!"),
            WordCardExamples.wordCardSentence("  一番うまく弾けた！\n", " I played it the best!\n", word),
        )
    }
}
