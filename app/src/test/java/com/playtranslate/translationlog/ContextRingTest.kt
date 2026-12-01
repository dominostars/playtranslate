package com.playtranslate.translationlog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [ContextRing.block]'s skip of the lines a call's screen text already
 * holds. The recorder's tests cover the ring through its seams (what is
 * pushed, when it is cleared); this pins the one rule that is the ring's
 * own. Keys here are plain strings: the ring compares them, it does not
 * make them.
 */
class ContextRingTest {

    private val now = 10_000L

    private fun ring(vararg keys: String) = ContextRing().apply {
        for (key in keys) push(ContextRing.ContextPair("src-$key", "tr-$key", now, key, "ja", "en"))
    }

    private fun ContextRing.shown(onScreenKey: String?) = block("ja", "en", now, onScreenKey)

    @Test fun `a line the screen text holds is left out, and the others stay`() {
        val block = ring("aaa", "bbb").shown(onScreenKey = "xx-bbb-xx")
        assertTrue(block, block.contains("src-aaa → tr-aaa"))
        assertFalse(block, block.contains("src-bbb"))
    }

    @Test fun `the block's lines go to what came before the screen`() {
        // Five lines, the newest three of them the screen itself: without the
        // skip those three are the whole block, and the two before them never
        // reach it.
        val ring = ring("one", "two", "sc1", "sc2", "sc3")
        val plain = ring.shown(onScreenKey = null)
        assertFalse(plain, plain.contains("src-one") || plain.contains("src-two"))

        val block = ring.shown(onScreenKey = "sc1 sc2 sc3")
        assertTrue(block, block.contains("src-one") && block.contains("src-two"))
        assertFalse(block, block.contains("src-sc"))
    }

    @Test fun `with every line on the screen there is no block`() {
        assertEquals("", ring("aaa", "bbb").shown(onScreenKey = "aaa bbb"))
    }

    @Test fun `no screen text skips nothing`() {
        val ring = ring("aaa", "bbb")
        assertEquals(ring.block("ja", "en", now), ring.shown(onScreenKey = null))
        assertTrue(ring.shown(onScreenKey = null).contains("src-bbb"))
    }

    @Test fun `a line with no key is never skipped`() {
        // An empty key is inside every string; it must not read as held.
        val block = ring("").shown(onScreenKey = "anything")
        assertTrue(block, block.contains("src- → tr-"))
        assertTrue(ring("").shown(onScreenKey = "").isNotEmpty())
    }

    // ── [ContextRing.sourceLines]: the same read, the sources alone ──────

    @Test fun `the source lines are the block's lines without their translations, oldest first`() {
        val ring = ring("aaa", "bbb")
        assertEquals(listOf("src-aaa", "src-bbb"), ring.sourceLines("ja", "en", now))
        val block = ring.shown(onScreenKey = null)
        assertTrue(block, block.indexOf("src-aaa") in 0 until block.indexOf("src-bbb"))
    }

    @Test fun `the source lines skip what the screen holds and go to what came before it`() {
        val ring = ring("one", "two", "sc1", "sc2", "sc3")
        assertEquals(listOf("src-sc1", "src-sc2", "src-sc3"), ring.sourceLines("ja", "en", now))
        assertEquals(
            listOf("src-one", "src-two"),
            ring.sourceLines("ja", "en", now, onScreenKey = "sc1 sc2 sc3"),
        )
        assertEquals(emptyList<String>(), ring("aaa").sourceLines("ja", "en", now, onScreenKey = "aaa"))
    }

    @Test fun `the source lines are of the same pair and no older than the block's`() {
        val ring = ring("aaa")
        assertEquals(emptyList<String>(), ring.sourceLines("ja", "fr", now))
        assertEquals(emptyList<String>(), ring.sourceLines("zh", "en", now))
        assertEquals(listOf("src-aaa"), ring.sourceLines("ja", "en", now + ContextRing.MAX_AGE_MS))
        assertEquals(emptyList<String>(), ring.sourceLines("ja", "en", now + ContextRing.MAX_AGE_MS + 1))
        assertEquals("", ring.block("ja", "en", now + ContextRing.MAX_AGE_MS + 1))
    }

    @Test fun `a source line over the budget is left out, and the lines within it stay`() {
        val ring = ContextRing().apply {
            push(ContextRing.ContextPair("short", "tr", now, "k1", "ja", "en"))
            push(ContextRing.ContextPair("x".repeat(ContextRing.MAX_CHARS + 1), "tr", now, "k2", "ja", "en"))
        }
        assertEquals(listOf("short"), ring.sourceLines("ja", "en", now))
    }
}
