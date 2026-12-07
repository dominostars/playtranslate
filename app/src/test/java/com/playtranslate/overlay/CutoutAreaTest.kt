package com.playtranslate.overlay

import android.graphics.Insets
import android.graphics.Rect
import android.view.DisplayCutout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * [CutoutArea] from the rectangles a platform [DisplayCutout] reports for
 * the two side edges, each in its own edge's terms. A 1604x720 phone in
 * landscape whose camera is a 72 px stretch of one side edge, 84 px deep.
 */
@RunWith(RobolectricTestRunner::class)
class CutoutAreaTest {

    private val width = 1604

    @Test fun `a cutout on the left edge is its stretch of that edge and its depth from it`() {
        val cutout = DisplayCutout(Insets.of(84, 0, 0, 0), Rect(0, 324, 84, 396), null, null, null)
        assertEquals(CutoutArea(top = 324, bottom = 396, depth = 84), CutoutArea.onLeft(cutout.boundingRectLeft))
        assertNull("none on the other edge", CutoutArea.onRight(cutout.boundingRectRight, width))
    }

    @Test fun `a cutout on the right edge reads the same, its depth counted in from that edge`() {
        val cutout = DisplayCutout(Insets.of(0, 0, 84, 0), null, null, Rect(width - 84, 324, width, 396), null)
        assertEquals(CutoutArea(top = 324, bottom = 396, depth = 84), CutoutArea.onRight(cutout.boundingRectRight, width))
        assertNull("none on the other edge", CutoutArea.onLeft(cutout.boundingRectLeft))
    }

    @Test fun `a cutout set back from its edge counts from the edge`() {
        assertEquals(CutoutArea(324, 396, depth = 84), CutoutArea.onLeft(Rect(12, 324, 84, 396)))
        assertEquals(CutoutArea(324, 396, depth = 84), CutoutArea.onRight(Rect(width - 84, 324, width - 12, 396), width))
    }

    @Test fun `a cutout on the top edge is on neither side`() {
        val portrait = DisplayCutout(Insets.of(0, 84, 0, 0), null, Rect(324, 0, 396, 84), null, null)
        assertNull(CutoutArea.onLeft(portrait.boundingRectLeft))
        assertNull(CutoutArea.onRight(portrait.boundingRectRight, 720))
    }
}
