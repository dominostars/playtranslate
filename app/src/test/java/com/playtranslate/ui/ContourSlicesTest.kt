package com.playtranslate.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [ContourSlices.slices]: the blits that draw a rounded top contour's baked
 * art (the capture sheet's edge shadow, its rail's glow) across a span. What
 * a wrong slice would show on screen is a seam: a column drawn twice, a
 * column left out, or a cap squeezed or stretched. So every case checks the
 * same three things: the slices cover the span and the art's reach either
 * side of it exactly once, each cap is drawn at its own width, and the
 * source columns stay inside the bitmap.
 */
class ContourSlicesTest {

    // Caps 50 wide with the contour's end 20 in: a cap carries 30 of the
    // contour's own columns, and the bitmap is 101 wide.
    private val cap = 50
    private val reach = 20

    private fun slices(left: Int, right: Int) = ContourSlices.slices(left, right, cap, reach)

    /** The slices tile `left - reach` to `right + reach` in x order, with
     *  no gap and no overlap. */
    private fun assertTiles(left: Int, right: Int, slices: List<ContourSlices.Slice>) {
        assertEquals("starts the reach outside the left end", left - reach, slices.first().dstLeft)
        assertEquals("ends the reach outside the right end", right + reach, slices.last().dstRight)
        slices.zipWithNext { a, b -> assertEquals("each slice starts where the last ended", a.dstRight, b.dstLeft) }
        slices.forEach { assertTrue("no empty or reversed slice: $it", it.dstRight > it.dstLeft && it.srcRight > it.srcLeft) }
    }

    /** Every source column is inside the baked bitmap. */
    private fun assertInBitmap(slices: List<ContourSlices.Slice>) {
        val baked = ContourSlices.bakedWidth(cap)
        slices.forEach { assertTrue("$it within 0..$baked", it.srcLeft >= 0 && it.srcRight <= baked) }
    }

    @Test fun `a wide contour is the two caps at their own width and the straight column between them`() {
        val s = slices(0, 1000)
        assertEquals(
            listOf(
                ContourSlices.Slice(0, 50, -20, 30),        // the left cap, whole
                ContourSlices.Slice(50, 51, 30, 970),       // the one column, stretched
                ContourSlices.Slice(51, 101, 970, 1020),    // the right cap, whole
            ),
            s,
        )
        assertTiles(0, 1000, s)
        assertInBitmap(s)
    }

    @Test fun `a contour that starts and ends anywhere is the same three slices, moved`() {
        val s = slices(300, 720)
        assertEquals(
            listOf(
                ContourSlices.Slice(0, 50, 280, 330),
                ContourSlices.Slice(50, 51, 330, 690),
                ContourSlices.Slice(51, 101, 690, 740),
            ),
            s,
        )
        assertTiles(300, 720, s)
    }

    @Test fun `a contour exactly the two caps' runs wide has no middle`() {
        // 60 wide: the two caps' 30 columns of contour meet.
        val s = slices(100, 160)
        assertEquals(
            listOf(ContourSlices.Slice(0, 50, 80, 130), ContourSlices.Slice(51, 101, 130, 180)),
            s,
        )
        assertTiles(100, 160, s)
    }

    @Test fun `a contour narrower than the two caps' runs takes each cap as far as its middle`() {
        // 40 wide: 20 columns of contour from each cap, with its reach.
        val s = slices(100, 140)
        assertEquals(
            listOf(ContourSlices.Slice(0, 40, 80, 120), ContourSlices.Slice(61, 101, 120, 160)),
            s,
        )
        assertTiles(100, 140, s)
        assertInBitmap(s)
        // Each cap at its own width: nothing squeezed.
        s.forEach { assertEquals(it.srcRight - it.srcLeft, it.dstRight - it.dstLeft) }
    }

    @Test fun `an odd narrow width gives the odd column to the right cap`() {
        val s = slices(100, 141)
        assertEquals(
            listOf(ContourSlices.Slice(0, 40, 80, 120), ContourSlices.Slice(60, 101, 120, 161)),
            s,
        )
        assertTiles(100, 141, s)
        assertInBitmap(s)
    }

    @Test fun `every width from nothing to well past the caps tiles its span, each cap at its own width`() {
        for (width in 1..200) {
            val left = 37
            val s = slices(left, left + width)
            assertTiles(left, left + width, s)
            assertInBitmap(s)
            // Only the straight column is ever stretched.
            s.filter { it.srcRight - it.srcLeft != it.dstRight - it.dstLeft }.forEach {
                assertEquals("the stretched slice is the one straight column", ContourSlices.Slice(50, 51, it.dstLeft, it.dstRight), it)
            }
        }
    }

    @Test fun `the sides below the baked rows are the art's reach outside each end, and nothing between`() {
        assertEquals(
            listOf(ContourSlices.Slice(0, 20, 280, 300), ContourSlices.Slice(81, 101, 720, 740)),
            ContourSlices.sideTails(300, 720, cap, reach),
        )
        // A contour as wide as its view: both sides lie off it.
        val full = ContourSlices.sideTails(0, 1000, cap, reach)
        assertEquals(listOf(ContourSlices.Slice(0, 20, -20, 0), ContourSlices.Slice(81, 101, 1000, 1020)), full)
        // The same columns the caps start and end with, at every width.
        for (width in 1..200) {
            val s = slices(37, 37 + width)
            val t = ContourSlices.sideTails(37, 37 + width, cap, reach)
            assertEquals(s.first().srcLeft to s.first().dstLeft, t[0].srcLeft to t[0].dstLeft)
            assertEquals(s.last().srcRight to s.last().dstRight, t[1].srcRight to t[1].dstRight)
        }
    }
}
