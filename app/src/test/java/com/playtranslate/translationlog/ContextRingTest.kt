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
}
