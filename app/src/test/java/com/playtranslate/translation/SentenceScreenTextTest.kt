package com.playtranslate.translation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [SentenceScreenText]: the screen text around a cut sentence
 * ([SentenceScreenText.around]) and what a card's sentence is translated
 * within as its Original is edited ([SentenceScreenText.ofCardOriginal]).
 * Pure JUnit.
 */
class SentenceScreenTextTest {

    private val max = SentenceScreenText.MAX_CHARS_EACH_SIDE

    // ── The text around a sentence ──────────────────────────────────────

    @Test fun `a sentence's screen text is its group and the screen's other groups, in order`() {
        assertEquals(
            "名前\n昨日のこと。彼は来た。\nメニュー",
            SentenceScreenText.around(listOf("名前", "昨日のこと。彼は来た。", "メニュー"), 1, "彼は来た。"),
        )
    }

    @Test fun `a sentence that is all its screen holds has none`() {
        assertNull(SentenceScreenText.around(listOf("彼は来た。"), 0, "彼は来た。"))
        // Whitespace around it is not text.
        assertNull(SentenceScreenText.around(listOf(" 彼は来た。\n"), 0, "彼は来た。"))
    }

    @Test fun `text far from the sentence is cut, on each side by itself`() {
        val before = "x".repeat(max * 3)
        val after = "y".repeat(max * 3)
        val text = SentenceScreenText.around(listOf(before, "S。", after), 1, "S。")!!

        assertTrue(text, text.contains("S。"))
        assertTrue("cut marks at both ends", text.startsWith("…") && text.endsWith("…"))
        val xs = text.count { it == 'x' }
        val ys = text.count { it == 'y' }
        assertTrue("before: $xs", xs in (max - 2)..max)
        assertTrue("after: $ys", ys in (max - 2)..max)
    }

    @Test fun `a short side is kept whole and the long side is still cut`() {
        val after = "y".repeat(max * 3)
        val text = SentenceScreenText.around(listOf("前。S。", after), 0, "S。")!!
        assertTrue(text, text.startsWith("前。S。"))
        assertTrue(text.endsWith("…"))
    }

    @Test fun `the window stands on the sentence's own group, not an earlier text that reads the same`() {
        val far = "x".repeat(max * 3)
        val text = SentenceScreenText.around(listOf("S。", far, "pre S。 post"), 2, "S。")!!
        assertTrue(text, text.endsWith("pre S。 post"))
        assertTrue("the first group is out of reach", text.startsWith("…"))
    }

    @Test fun `a sentence its group does not hold as written is placed by the group`() {
        assertEquals("a\nOWN\nb", SentenceScreenText.around(listOf("a", "OWN", "b"), 1, "ZZZ"))
    }

    @Test fun `no such group, no text`() {
        assertNull(SentenceScreenText.around(listOf("a", "b"), -1, "a"))
        assertNull(SentenceScreenText.around(listOf("a", "b"), 2, "a"))
        assertNull(SentenceScreenText.around(emptyList(), 0, "a"))
    }

    @Test fun `a cut never splits a surrogate pair`() {
        // An emoji is two chars and a side of the window is `max` chars: with
        // one char before a run of them the cut before the sentence lands
        // inside an emoji, and with the run right after the sentence the cut
        // after it does.
        val emoji = "😀"
        val before = SentenceScreenText.around(listOf("a" + emoji.repeat(max), "S。"), 1, "S。")!!
        val after = SentenceScreenText.around(listOf("S。", emoji.repeat(max) + "a"), 0, "S。")!!
        assertTrue(before.startsWith("…") && after.endsWith("…"))
        assertTrue(wellFormed(before))
        assertTrue(wellFormed(after))
    }

    /** No surrogate without its other half. */
    private fun wellFormed(s: String): Boolean {
        var i = 0
        while (i < s.length) {
            when {
                s[i].isHighSurrogate() -> {
                    if (i + 1 >= s.length || !s[i + 1].isLowSurrogate()) return false
                    i += 2
                }
                s[i].isLowSurrogate() -> return false
                else -> i++
            }
        }
        return true
    }

    // ── A screen handed over line by line ───────────────────────────────

    @Test fun `a screen's lines are its groups once each, in the order their first lines come`() {
        // Two lines of the dialogue box (group 4), a name plate before it
        // and a menu after: the indices are OCR's, not positions.
        val lines = listOf(7 to "名前", 4 to "昨日のこと。彼は来た。", 4 to "昨日のこと。彼は来た。", 9 to "メニュー")
        assertEquals("名前\n昨日のこと。彼は来た。\nメニュー", SentenceScreenText.aroundGroupOf(lines, 4, "彼は来た。"))
    }

    @Test fun `a sentence of a group no line is of has none`() {
        assertNull(SentenceScreenText.aroundGroupOf(listOf(0 to "a", 1 to "b"), 5, "a"))
        assertNull(SentenceScreenText.aroundGroupOf(emptyList(), 0, "a"))
    }

    // ── A card's sentence, as its Original reads now ────────────────────

    private val screen = "名前\n昨日のこと。彼は来た。また明日。"

    @Test fun `a card opened on a cut sentence is translated within that sentence's screen text`() {
        assertEquals(screen, SentenceScreenText.ofCardOriginal("彼は来た。", "彼は来た。", screen))
    }

    @Test fun `an edited Original keeps that screen text while the screen text holds it`() {
        // Trimmed to a part of the sentence, or set to another line of the
        // same screen: a text that is on that screen.
        assertEquals(screen, SentenceScreenText.ofCardOriginal("来た。", "彼は来た。", screen))
        assertEquals(screen, SentenceScreenText.ofCardOriginal("また明日。", "彼は来た。", screen))
    }

    @Test fun `an Original edited into something its screen text does not hold is translated alone`() {
        // A correction, a rewrite: the screen is sent only with a text
        // that is on it.
        assertNull(SentenceScreenText.ofCardOriginal("彼は釆た。", "彼は来た。", screen))
        assertNull(SentenceScreenText.ofCardOriginal("別の文。", "彼は来た。", screen))
    }

    @Test fun `edited back to the launch sentence, it has its screen text again`() {
        assertEquals(screen, SentenceScreenText.ofCardOriginal("彼は来た。", "彼は来た。", screen))
    }

    @Test fun `an Original edited to all of its screen text has none`() {
        assertNull(SentenceScreenText.ofCardOriginal(" $screen ", "彼は来た。", screen))
    }

    @Test fun `a card opened on a text that was all of its screen has none`() {
        val capture = "昨日のこと。彼は来た。また明日。"
        assertNull(SentenceScreenText.ofCardOriginal(capture, capture, null))
    }

    @Test fun `trimmed to a part of that text, it is translated within the text`() {
        val capture = "昨日のこと。彼は来た。また明日。"
        assertEquals(capture, SentenceScreenText.ofCardOriginal("彼は来た。", capture, null))
    }

    @Test fun `a long text is cut to what stands around the part`() {
        val capture = "x".repeat(max * 3) + "彼は来た。" + "y".repeat(max * 3)
        val text = SentenceScreenText.ofCardOriginal("彼は来た。", capture, null)!!
        assertTrue(text.contains("彼は来た。"))
        assertTrue(text.startsWith("…") && text.endsWith("…"))
        assertTrue(text.length <= 2 * max + "彼は来た。".length + 2)
    }

    @Test fun `an Original edited into something the launch text does not hold has none`() {
        // A correction of the whole text, a rewrite: the only text there is
        // to send is the same text before the edit.
        val capture = "昨日のこと。彼は釆た。また明日。"
        assertNull(SentenceScreenText.ofCardOriginal("昨日のこと。彼は来た。また明日。", capture, null))
        assertNull(SentenceScreenText.ofCardOriginal("別の文。", capture, null))
    }

    @Test fun `a card with no sentence at launch has none`() {
        assertNull(SentenceScreenText.ofCardOriginal("彼は来た。", null, null))
    }
}
